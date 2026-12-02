package com.voxelville.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;

/** The 3D game. Counts play time and locks itself when the parent's limits are reached. */
public final class GameActivity extends Activity {
    private ParentalControl pc;
    private World world;
    private Player player;
    private Game game;
    private Input input;
    private GLSurfaceView glView;
    private HudView hud;
    private LinearLayout lockView;
    private TextView lockTitle, lockMessage;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastTick, sessionPlayMs, nextBreakMs;
    private long lastRemaining = Long.MAX_VALUE;
    private boolean locked, breakShowing;

    static File worldFile(Context c) {
        return new File(c.getFilesDir(), "world.dat");
    }

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            tick();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        pc = new ParentalControl(this);

        world = new World();
        player = new Player();
        if (!world.load(worldFile(this), player)) {
            world.generate(System.nanoTime());
            player.spawn(world);
        }
        input = new Input();
        game = new Game(world, player, input);
        Bitmap atlas = TextureAtlas.create();

        glView = new GLSurfaceView(this);
        glView.setEGLContextClientVersion(2);
        glView.setPreserveEGLContextOnPause(true);
        glView.setRenderer(new GameRenderer(game, atlas));

        hud = new HudView(this, input, atlas, new Runnable() {
            @Override
            public void run() {
                finish();
            }
        });

        FrameLayout root = new FrameLayout(this);
        root.addView(glView);
        root.addView(hud);
        root.addView(buildLockView());
        setContentView(root);

        int every = pc.breakEvery();
        nextBreakMs = every > 0 ? every * 60000L : Long.MAX_VALUE;
    }

    private View buildLockView() {
        lockView = new LinearLayout(this);
        lockView.setOrientation(LinearLayout.VERTICAL);
        lockView.setGravity(Gravity.CENTER);
        lockView.setBackgroundColor(0xE6102030);
        lockView.setClickable(true); // swallow touches so the game cannot be played underneath
        lockView.setVisibility(View.GONE);
        int pad = Ui.dp(this, 24);
        lockView.setPadding(pad, pad, pad, pad);

        lockTitle = Ui.text(this, "", 32, Color.WHITE, true);
        lockTitle.setGravity(Gravity.CENTER);
        lockMessage = Ui.text(this, "", 18, 0xFFDDE6F0, false);
        lockMessage.setGravity(Gravity.CENTER);
        lockView.addView(lockTitle);
        lockView.addView(lockMessage, Ui.matchWidth(this, 12));

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER);
        Button unlock = Ui.button(this, "Parent: add time", Ui.ORANGE);
        Button exit = Ui.button(this, "Back to menu", Ui.GREY);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(this, 8), Ui.dp(this, 24), Ui.dp(this, 8), 0);
        buttons.addView(unlock, lp);
        buttons.addView(exit, lp);
        lockView.addView(buttons);

        unlock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                parentUnlock();
            }
        });
        exit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        return lockView;
    }

    @Override
    protected void onResume() {
        super.onResume();
        glView.onResume();
        lastTick = SystemClock.elapsedRealtime();
        tick();
        handler.postDelayed(ticker, 1000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
        tick();
        hud.releaseAll();
        glView.onPause(); // waits for the GL thread, so the world is safe to save below
        try {
            world.save(worldFile(this), player);
        } catch (IOException e) {
            Toast.makeText(this, "Could not save the world", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    /** Called every second: counts play time and enforces the limits. */
    private void tick() {
        long now = SystemClock.elapsedRealtime();
        long delta = now - lastTick;
        lastTick = now;
        if (!locked && !breakShowing) {
            pc.addUsedMs(delta);
            sessionPlayMs += Math.min(delta, 5000);
        }

        ParentalControl.Status s = pc.status();
        if (s != ParentalControl.Status.OK) {
            showLock(s);
            return;
        }
        if (locked) hideLock();

        long left = pc.remainingMs();
        boolean unlimited = left >= TimeRules.UNLIMITED / 2;
        hud.setInfo(unlimited ? "" : "Time left " + TimeRules.format(left), game.flying);
        if (!unlimited) {
            if (lastRemaining > 5 * 60000 && left <= 5 * 60000) toast("5 minutes of play time left");
            else if (lastRemaining > 60000 && left <= 60000) toast("1 minute left - time to save your build!");
        }
        lastRemaining = left;

        if (sessionPlayMs >= nextBreakMs && !breakShowing) showBreakReminder();
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }

    private void showLock(ParentalControl.Status s) {
        if (s == ParentalControl.Status.OUTSIDE_HOURS) {
            lockTitle.setText("It's not play time");
            lockMessage.setText("You can play between " + TimeRules.clock(pc.hoursStart()) + " and "
                    + TimeRules.clock(pc.hoursEnd()) + ".\nYour world has been saved.");
        } else {
            lockTitle.setText("Time's up!");
            lockMessage.setText("You've used today's play time.\nGreat building! Your world has been saved.");
        }
        if (!locked) {
            locked = true;
            game.paused = true;
            hud.releaseAll();
            lockView.setVisibility(View.VISIBLE);
            lockView.bringToFront();
            saveQuietly();
        }
    }

    private void hideLock() {
        locked = false;
        game.paused = false;
        lockView.setVisibility(View.GONE);
        lastRemaining = Long.MAX_VALUE;
    }

    private void saveQuietly() {
        glView.queueEvent(new Runnable() {
            @Override
            public void run() {
                try {
                    world.save(worldFile(GameActivity.this), player);
                } catch (IOException ignored) {
                }
            }
        });
    }

    private void parentUnlock() {
        PinDialog.ask(this, pc, "Parent unlock", new PinDialog.Callback() {
            @Override
            public void onResult(boolean ok) {
                if (ok) chooseExtraTime();
            }
        });
    }

    private void chooseExtraTime() {
        final int[] minutes = {15, 30, 60};
        final ParentalControl.Status s = pc.status();
        String[] labels = {"15 minutes", "30 minutes", "1 hour"};
        new AlertDialog.Builder(this)
                .setTitle(s == ParentalControl.Status.OUTSIDE_HOURS ? "Allow play for" : "Add play time")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        int m = minutes[which];
                        if (s == ParentalControl.Status.OUTSIDE_HOURS) {
                            pc.allowOutsideHours(m);
                            if (pc.limitOn() && pc.limitRemainingMs() < m * 60000L) pc.addBonusMinutes(m);
                        } else {
                            pc.addBonusMinutes(m);
                        }
                        tick();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showBreakReminder() {
        breakShowing = true;
        game.paused = true;
        hud.releaseAll();
        new AlertDialog.Builder(this)
                .setTitle("Time for a break!")
                .setMessage("You've been playing for a while. Look away from the screen, stretch, "
                        + "and have a drink of water.")
                .setCancelable(false)
                .setPositiveButton("OK", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        breakShowing = false;
                        if (!locked) game.paused = false;
                        int every = pc.breakEvery();
                        nextBreakMs = every > 0 ? sessionPlayMs + every * 60000L : Long.MAX_VALUE;
                        lastTick = SystemClock.elapsedRealtime();
                    }
                })
                .show();
    }
}
