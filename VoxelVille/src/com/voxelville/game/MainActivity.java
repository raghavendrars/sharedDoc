package com.voxelville.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/** Main menu: play, new world and the PIN-protected parental controls. */
public final class MainActivity extends Activity {
    private ParentalControl pc;
    private TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pc = new ParentalControl(this);
        if (getActionBar() != null) getActionBar().hide();

        LinearLayout col = Ui.column(this, 28);
        col.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView title = Ui.text(this, "VoxelVille", 44, Color.WHITE, true);
        title.setShadowLayer(8, 0, 4, 0x88000000);
        title.setGravity(Gravity.CENTER);
        col.addView(title);
        TextView sub = Ui.text(this, "Build, explore and create!", 18, 0xFFEFF6FF, false);
        sub.setGravity(Gravity.CENTER);
        col.addView(sub);

        status = Ui.text(this, "", 16, Color.WHITE, true);
        status.setGravity(Gravity.CENTER);
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(0x44000000);
        pill.setCornerRadius(Ui.dp(this, 14));
        status.setBackground(pill);
        int p = Ui.dp(this, 12);
        status.setPadding(p, p, p, p);
        col.addView(status, Ui.matchWidth(this, 24));

        Button play = Ui.button(this, "Play", Ui.GREEN);
        play.setTextSize(24);
        play.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, GameActivity.class));
            }
        });
        col.addView(play, Ui.matchWidth(this, 24));

        Button fresh = Ui.button(this, "New World", Ui.BLUE);
        fresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmNewWorld();
            }
        });
        col.addView(fresh, Ui.matchWidth(this, 12));

        Button parent = Ui.button(this, "Parental Controls  🔒", Ui.ORANGE);
        parent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ParentActivity.class));
            }
        });
        col.addView(parent, Ui.matchWidth(this, 12));

        TextView help = Ui.text(this,
                "How to play: drag on the left to walk, drag on the right to look around. "
                        + "Tap Break / Place to dig or build, and pick blocks from the bar at the bottom.",
                14, 0xFFEFF6FF, false);
        help.setGravity(Gravity.CENTER);
        col.addView(help, Ui.matchWidth(this, 24));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        GradientDrawable sky = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF5AA9E6, 0xFF8FD0F5, 0xFF7CC45A});
        scroll.setBackground(sky);
        LinearLayout centre = new LinearLayout(this);
        centre.setGravity(Gravity.CENTER);
        centre.addView(col, new LinearLayout.LayoutParams(Ui.dp(this, 420), LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.addView(centre);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!pc.isSetUp()) {
            startActivity(new Intent(this, SetupActivity.class));
            return;
        }
        refreshStatus();
    }

    private void refreshStatus() {
        ParentalControl.Status s = pc.status();
        if (s == ParentalControl.Status.OUTSIDE_HOURS) {
            status.setText("Play time is " + TimeRules.clock(pc.hoursStart()) + " - "
                    + TimeRules.clock(pc.hoursEnd()) + ".\nAsk a parent to unlock.");
        } else if (s == ParentalControl.Status.TIME_UP) {
            status.setText("No play time left today.\nAsk a parent for more time.");
        } else {
            long left = pc.remainingMs();
            status.setText(left >= TimeRules.UNLIMITED / 2 ? "Play time today: unlimited"
                    : "Play time left today: " + TimeRules.format(left));
        }
    }

    private void confirmNewWorld() {
        new AlertDialog.Builder(this)
                .setTitle("Start a new world?")
                .setMessage("Your current world will be replaced. This cannot be undone.")
                .setPositiveButton("New world", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        File f = GameActivity.worldFile(MainActivity.this);
                        if (!f.exists() || f.delete()) {
                            Toast.makeText(MainActivity.this, "A new world will be made when you play",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
