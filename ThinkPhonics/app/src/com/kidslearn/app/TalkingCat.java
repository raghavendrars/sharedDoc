package com.kidslearn.app;

import android.Manifest;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mimi the talking cat. Talk to her and she says it back in a squeaky cat voice (the child's own recording,
 * played faster and higher, all on the phone, nothing is kept). Stroke her head to make her purr, poke her tummy,
 * tap her nose or tail, feed her, throw a ball, make her dance or put her to bed.
 */
final class TalkingCat {
    static final int COLOR = 0xFFFF8A65;
    private static final int RATE = 22050;

    private final MainActivity a;
    private final Random rnd = new Random();
    private CatView cat;
    private TextView talk, mood;
    private volatile boolean listening, alive = true;
    private Thread worker;
    private AudioTrack track;
    private int hunger = 60, happy = 70, energy = 80;

    private TalkingCat(MainActivity a) {
        this.a = a;
    }

    static Runnable open(final MainActivity a) {
        return () -> new TalkingCat(a).show();
    }

    private void show() {
        LinearLayout page = WordPlay.page(a, "🐱 Mimi the talking cat", COLOR);
        mood = Ui.text(a, "", 16, Color.WHITE, true);
        mood.setGravity(Gravity.CENTER);
        page.addView(mood);
        cat = new CatView(a);
        page.addView(cat, Ui.lp(Ui.MATCH, 0, 1));

        LinearLayout row = new LinearLayout(a);
        row.setPadding(Ui.dp(a, 6), 0, Ui.dp(a, 6), 0);
        String[] labels = {"🐟", "🥛", "⚽", "💃", "😴"};
        Runnable[] acts = {() -> feed(true), () -> feed(false), this::ball, this::dance, this::sleep};
        for (int i = 0; i < labels.length; i++) {
            TextView b = Ui.button(a, labels[i], Color.WHITE, Ui.INK, acts[i]);
            b.setTextSize(26);
            row.addView(b, Ui.lp(a, 0, Ui.WRAP, 1, 4));
        }
        page.addView(row);
        talk = Ui.button(a, "🎤 Talk to Mimi", 0xFFFFD54F, Ui.INK, this::toggleTalk);
        talk.setTextSize(22);
        LinearLayout.LayoutParams lp = Ui.lp(a, Ui.MATCH, Ui.WRAP, 0, 8);
        page.addView(talk, lp);
        a.onLeave(this::stopAll);
        a.show(page, false, COLOR, MainActivity.GAME);
        updateMood();
        a.resumeHook = () -> alive = true;
        a.later(500, () -> catSay("Hello! I'm Mimi. Tap the microphone and talk to me!"));
    }

    // ---- moods ----

    private void updateMood() {
        mood.setText("🍗 " + bar(hunger) + "   😊 " + bar(happy) + "   ⚡ " + bar(energy));
    }

    private static String bar(int v) {
        int n = Math.max(0, Math.min(5, (v + 10) / 20));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 5; i++) b.append(i < n ? "●" : "○");
        return b.toString();
    }

    private void change(int h, int hp, int e) {
        hunger = clamp(hunger + h);
        happy = clamp(happy + hp);
        energy = clamp(energy + e);
        updateMood();
        if (happy >= 100 && rnd.nextInt(3) == 0) a.addStars(1);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    /** The cat's own lines: a high, quick voice, mouth moving while it speaks. */
    private void catSay(String s) {
        if (cat == null) return;
        float normal = a.prefs.getFloat("pitch", 1.1f);
        a.speaker.setPitch(1.75f);
        a.speaker.say(s);
        a.speaker.setPitch(normal); // the line above was already queued with the cat's pitch
        cat.talkFor(Math.min(4000, 300 + s.length() * 55L));
    }

    // ---- actions ----

    private void feed(boolean fish) {
        if (cat.sleeping) wake();
        cat.food = fish ? "🐟" : "🥛";
        cat.foodT = SystemClock.uptimeMillis();
        if (hunger >= 95) {
            catSay("I'm so full! Maybe later.");
            return;
        }
        change(fish ? 35 : 20, 8, 5);
        a.later(900, () -> catSay(fish ? "Yum yum! Fish is my favourite!" : "Slurp! Lovely milk."));
    }

    private void ball() {
        if (cat.sleeping) wake();
        if (energy < 15) {
            catSay("I'm too tired to play. Can I sleep?");
            return;
        }
        cat.ballT = SystemClock.uptimeMillis();
        change(-5, 12, -12);
        a.later(1400, () -> catSay(rnd.nextBoolean() ? "Got it! Throw it again!" : "Wheee! I caught the ball!"));
    }

    private void dance() {
        if (cat.sleeping) wake();
        cat.danceUntil = SystemClock.uptimeMillis() + 5000;
        change(-5, 10, -8);
        final MusicStudio.Bank bank = new MusicStudio.Bank(a);
        int[] tune = {0, 2, 4, 0, 4, 5, 7, 7, 5, 4, 2, 0};
        for (int i = 0; i < tune.length; i++) {
            final int n = tune[i];
            a.later(i * 380L, () -> {
                bank.note(1, n);
                if (n == 0) bank.drum(0);
            });
        }
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(bank::release, tune.length * 380L + 800);
    }

    private void sleep() {
        if (cat.sleeping) {
            wake();
            return;
        }
        stopListening();
        cat.sleeping = true;
        catSay("Good night! Yawn…");
        a.later(4000, () -> change(0, 0, 40));
    }

    private void wake() {
        cat.sleeping = false;
        catSay("Oh! I'm awake!");
    }

    void touched(String where) {
        if (cat.sleeping && !where.equals("pet")) {
            wake();
            return;
        }
        switch (where) {
            case "pet":
                cat.purrUntil = SystemClock.uptimeMillis() + 1500;
                change(0, 3, 0);
                break;
            case "nose":
                catSay("Ah… ah… achoo!");
                change(0, 2, 0);
                break;
            case "belly":
                catSay(rnd.nextBoolean() ? "Hee hee hee! That tickles!" : "Ha ha! Stop it!");
                change(0, 6, -2);
                break;
            case "tail":
                cat.crossUntil = SystemClock.uptimeMillis() + 1500;
                catSay("Meow! Not my tail!");
                change(0, -6, 0);
                break;
            case "paw":
                catSay("High five!");
                change(0, 5, 0);
                break;
            default:
                break;
        }
    }

    // ---- talk: record, then play back higher and faster ----

    private void toggleTalk() {
        if (listening) {
            stopListening();
            return;
        }
        a.withPermission(Manifest.permission.RECORD_AUDIO, () -> {
            if (cat.sleeping) cat.sleeping = false;
            startListening();
        });
    }

    private void startListening() {
        if (listening || !alive) return;
        listening = true;
        a.speaker.stop();
        talk.setText("👂 Mimi is listening… (tap to stop)");
        cat.ears = true;
        worker = new Thread(this::recordLoop, "cat-rec");
        worker.start();
    }

    private void stopListening() {
        listening = false;
        if (talk != null) talk.setText("🎤 Talk to Mimi");
        if (cat != null) cat.ears = false;
    }

    private void stopAll() {
        alive = false;
        listening = false;
        AudioTrack t = track;
        if (t != null) {
            try {
                t.stop();
            } catch (RuntimeException ignored) {
            }
            t.release();
            track = null;
        }
    }

    /** Waits for a voice, records until a short silence, plays it back, then listens again. */
    private void recordLoop() {
        int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        AudioRecord rec;
        try {
            rec = new AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min, RATE));
            if (rec.getState() != AudioRecord.STATE_INITIALIZED) throw new IllegalStateException();
            rec.startRecording();
        } catch (Exception e) {
            cat.post(() -> {
                stopListening();
                catSay("I can't hear you. The microphone is busy.");
            });
            return;
        }
        short[] buf = new short[RATE / 20]; // 50 ms pieces
        while (listening && alive) {
            List<short[]> clip = new ArrayList<>();
            boolean heard = false;
            int quiet = 0;
            long start = 0;
            while (listening && alive) {
                int n = rec.read(buf, 0, buf.length);
                if (n <= 0) continue;
                double sum = 0;
                for (int i = 0; i < n; i++) sum += buf[i] * (double) buf[i];
                double rms = Math.sqrt(sum / n);
                short[] piece = new short[n];
                System.arraycopy(buf, 0, piece, 0, n);
                if (!heard) {
                    clip.add(piece);
                    if (clip.size() > 4) clip.remove(0); // keep a little before the voice starts
                    if (rms > 1200) {
                        heard = true;
                        start = SystemClock.uptimeMillis();
                        cat.level = 1f;
                    }
                } else {
                    clip.add(piece);
                    quiet = rms < 700 ? quiet + 1 : 0;
                    if (quiet >= 15 || SystemClock.uptimeMillis() - start > 7000) break; // 0.75 s quiet, or 7 s
                }
            }
            if (!heard || !listening || !alive) break;
            int total = 0;
            for (short[] p : clip) total += p.length;
            short[] all = new short[total];
            int at = 0;
            for (short[] p : clip) {
                System.arraycopy(p, 0, all, at, p.length);
                at += p.length;
            }
            rec.stop();
            play(all);
            if (!listening || !alive) break;
            try {
                rec.startRecording();
            } catch (Exception e) {
                break;
            }
        }
        try {
            rec.stop();
        } catch (Exception ignored) {
        }
        rec.release();
        cat.post(this::stopListening);
    }

    /** Plays the clip 1.6 times faster (a higher, squeakier voice) and moves the mouth with its loudness. */
    private void play(short[] pcm) {
        int outRate = (int) (RATE * 1.6f);
        final float[] env = new float[pcm.length / 512 + 1];
        float peak = 1;
        for (int i = 0; i < env.length; i++) {
            double s = 0;
            int n = 0;
            for (int k = i * 512; k < Math.min(pcm.length, (i + 1) * 512); k++, n++) s += Math.abs(pcm[k]);
            env[i] = n == 0 ? 0 : (float) (s / n);
            peak = Math.max(peak, env[i]);
        }
        for (int i = 0; i < env.length; i++) env[i] = Math.min(1f, env[i] / peak * 1.3f);
        AudioTrack t;
        try {
            t = new AudioTrack(android.media.AudioManager.STREAM_MUSIC, outRate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, pcm.length * 2, AudioTrack.MODE_STATIC);
            t.write(pcm, 0, pcm.length);
            track = t;
            t.play();
        } catch (Exception e) {
            return;
        }
        cat.post(() -> {
            cat.talkFor(pcm.length * 1000L / outRate);
            if (rnd.nextInt(4) == 0) change(0, 4, 0);
        });
        long end = SystemClock.uptimeMillis() + pcm.length * 1000L / outRate + 150;
        while (alive && SystemClock.uptimeMillis() < end) {
            try {
                int pos = t.getPlaybackHeadPosition();
                cat.level = env[Math.min(env.length - 1, pos / 512)];
                Thread.sleep(40);
            } catch (Exception e) {
                break;
            }
        }
        cat.level = 0;
        try {
            t.stop();
        } catch (RuntimeException ignored) {
        }
        t.release();
        if (track == t) track = null;
    }

    // ---- drawing ----

    final class CatView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        volatile float level;
        boolean sleeping, ears;
        long talkUntil, purrUntil, crossUntil, danceUntil, ballT, foodT;
        String food;
        private long blinkAt = SystemClock.uptimeMillis() + 2000;
        private float lookX, lookY, petX = -1;
        private float cx, headY, headR, bodyY;

        CatView(Context c) {
            super(c);
        }

        void talkFor(long ms) {
            talkUntil = SystemClock.uptimeMillis() + ms;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            lookX = (x - cx) / getWidth();
            lookY = (y - headY) / getHeight();
            boolean onHead = Math.hypot(x - cx, y - headY) < headR;
            if (e.getAction() == MotionEvent.ACTION_MOVE && onHead && y < headY) {
                if (petX >= 0 && Math.abs(x - petX) > headR * 0.25f) {
                    touched("pet");
                    petX = x;
                }
                return true;
            }
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                petX = onHead ? x : -1;
                return true;
            }
            if (e.getAction() != MotionEvent.ACTION_UP) return true;
            if (onHead && Math.hypot(x - cx, y - (headY + headR * 0.15f)) < headR * 0.25f) touched("nose");
            else if (Math.hypot(x - cx, y - bodyY) < headR * 0.8f) touched("belly");
            else if (x > cx + headR * 0.9f && y > bodyY - headR * 0.4f) touched("tail");
            else if (y > bodyY + headR * 0.6f) touched("paw");
            else if (onHead && y < headY) touched("pet");
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float w = getWidth(), h = getHeight();
            float u = Math.min(w, h * 0.72f);
            cx = w / 2;
            float dance = now < danceUntil ? (float) Math.sin(now / 120.0) : 0;
            float bob = (float) Math.sin(now / 600.0) * u * 0.006f + Math.abs(dance) * u * 0.04f;
            headR = u * 0.24f;
            bodyY = h * 0.66f - bob;
            headY = bodyY - u * 0.36f;
            float lean = dance * u * 0.05f;
            // background: room and floor
            c.drawColor(sleeping ? 0xFF283593 : 0xFFFFE0B2);
            p.setColor(sleeping ? 0xFF1A237E : 0xFFD7A86E);
            c.drawRect(0, h * 0.8f, w, h, p);
            if (sleeping) {
                p.setColor(0xFFFFF59D);
                c.drawCircle(w * 0.83f, h * 0.12f, u * 0.06f, p);
            }
            // shadow
            p.setColor(0x33000000);
            c.drawOval(new RectF(cx - u * 0.3f, h * 0.8f - u * 0.03f, cx + u * 0.3f, h * 0.8f + u * 0.04f), p);
            int fur = 0xFFFFA040, dark = 0xFFE07B20, light = 0xFFFFE0B2;
            // tail
            float swish = (float) Math.sin(now / (now < crossUntil ? 90.0 : 500.0)) * u * 0.08f;
            path.reset();
            path.moveTo(cx + u * 0.18f, bodyY + u * 0.12f);
            path.cubicTo(cx + u * 0.45f, bodyY + u * 0.15f, cx + u * 0.38f + swish, bodyY - u * 0.25f, cx + u * 0.32f + swish * 1.5f, bodyY - u * 0.32f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(u * 0.07f);
            p.setColor(dark);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            // body
            c.save();
            c.rotate(dance * 6, cx, bodyY + u * 0.25f);
            p.setColor(fur);
            c.drawOval(new RectF(cx - u * 0.24f + lean, bodyY - u * 0.22f, cx + u * 0.24f + lean, bodyY + u * 0.26f), p);
            p.setColor(light);
            c.drawOval(new RectF(cx - u * 0.14f + lean, bodyY - u * 0.12f, cx + u * 0.14f + lean, bodyY + u * 0.22f), p);
            // feet
            p.setColor(fur);
            float lift = now < danceUntil ? Math.max(0, dance) * u * 0.05f : 0;
            c.drawOval(new RectF(cx - u * 0.2f, bodyY + u * 0.18f - lift, cx - u * 0.06f, bodyY + u * 0.3f - lift), p);
            c.drawOval(new RectF(cx + u * 0.06f, bodyY + u * 0.18f, cx + u * 0.2f, bodyY + u * 0.3f), p);
            // arms
            boolean wave = now < danceUntil || (ballT > 0 && now - ballT < 1600);
            float armUp = wave ? u * 0.18f * (0.5f + 0.5f * (float) Math.sin(now / 150.0)) : 0;
            c.drawOval(new RectF(cx - u * 0.27f + lean, bodyY - u * 0.08f - armUp, cx - u * 0.15f + lean, bodyY + u * 0.1f - armUp), p);
            c.drawOval(new RectF(cx + u * 0.15f + lean, bodyY - u * 0.08f - armUp * 0.6f, cx + u * 0.27f + lean, bodyY + u * 0.1f - armUp * 0.6f), p);
            c.restore();
            // head
            float hx = cx + lean * 1.4f;
            float earUp = ears ? u * 0.03f : 0;
            p.setColor(fur);
            ear(c, hx - headR * 0.75f, headY - headR * 0.55f - earUp, -1, u);
            ear(c, hx + headR * 0.75f, headY - headR * 0.55f - earUp, 1, u);
            p.setColor(fur);
            c.drawOval(new RectF(hx - headR * 1.08f, headY - headR * 0.92f, hx + headR * 1.08f, headY + headR * 0.85f), p);
            // stripes
            p.setColor(dark);
            for (int i = -1; i <= 1; i++)
                c.drawRoundRect(new RectF(hx + i * headR * 0.22f - headR * 0.05f, headY - headR * 0.9f, hx + i * headR * 0.22f + headR * 0.05f, headY - headR * 0.55f), 20, 20, p);
            // muzzle
            p.setColor(light);
            c.drawOval(new RectF(hx - headR * 0.5f, headY + headR * 0.02f, hx + headR * 0.5f, headY + headR * 0.62f), p);
            // eyes
            boolean closed = sleeping || now < purrUntil;
            boolean blink = now > blinkAt && now < blinkAt + 140;
            if (now > blinkAt + 140) blinkAt = now + 2000 + rnd.nextInt(3000);
            float ex = headR * 0.42f, ey = headY - headR * 0.18f, er = headR * 0.24f;
            for (int s = -1; s <= 1; s += 2) {
                float x = hx + s * ex;
                if (closed || blink) {
                    p.setColor(0xFF3E2723);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(u * 0.012f);
                    c.drawArc(new RectF(x - er, ey - er * 0.5f, x + er, ey + er * 0.7f), 10, 160, false, p);
                    p.setStyle(Paint.Style.FILL);
                } else {
                    p.setColor(Color.WHITE);
                    c.drawOval(new RectF(x - er, ey - er * 1.15f, x + er, ey + er * 1.15f), p);
                    p.setColor(now < crossUntil ? 0xFFD84315 : 0xFF2E7D32);
                    float lx = Math.max(-0.4f, Math.min(0.4f, lookX)) * er, ly = Math.max(-0.4f, Math.min(0.4f, lookY)) * er;
                    c.drawCircle(x + lx, ey + ly, er * 0.62f, p);
                    p.setColor(Color.BLACK);
                    c.drawOval(new RectF(x + lx - er * 0.2f, ey + ly - er * 0.5f, x + lx + er * 0.2f, ey + ly + er * 0.5f), p);
                    p.setColor(Color.WHITE);
                    c.drawCircle(x + lx - er * 0.2f, ey + ly - er * 0.3f, er * 0.16f, p);
                }
            }
            if (now < crossUntil) { // cross eyebrows
                p.setColor(0xFF3E2723);
                p.setStrokeWidth(u * 0.014f);
                c.drawLine(hx - ex - er, ey - er * 1.5f, hx - ex + er, ey - er * 1.1f, p);
                c.drawLine(hx + ex + er, ey - er * 1.5f, hx + ex - er, ey - er * 1.1f, p);
            }
            // cheeks
            if (happy > 60 || now < purrUntil) {
                p.setColor(0x55FF5252);
                c.drawCircle(hx - headR * 0.62f, headY + headR * 0.2f, headR * 0.13f, p);
                c.drawCircle(hx + headR * 0.62f, headY + headR * 0.2f, headR * 0.13f, p);
            }
            // nose
            p.setColor(0xFFF06292);
            path.reset();
            float ny = headY + headR * 0.12f;
            path.moveTo(hx - headR * 0.09f, ny);
            path.lineTo(hx + headR * 0.09f, ny);
            path.lineTo(hx, ny + headR * 0.09f);
            path.close();
            c.drawPath(path, p);
            // mouth: open with the voice level, or a little "w"
            float open = level > 0.05f ? level : now < talkUntil ? (float) (0.3 + 0.35 * Math.abs(Math.sin(now / 70.0))) : 0;
            if (foodT > 0 && now - foodT < 1500) open = (float) (0.3 + 0.3 * Math.abs(Math.sin(now / 90.0)));
            float my = ny + headR * 0.14f;
            if (open > 0.05f) {
                p.setColor(0xFF4E1A1A);
                c.drawOval(new RectF(hx - headR * 0.17f, my, hx + headR * 0.17f, my + headR * 0.38f * open + headR * 0.04f), p);
                p.setColor(0xFFF48FB1);
                c.drawOval(new RectF(hx - headR * 0.1f, my + headR * 0.3f * open - headR * 0.02f, hx + headR * 0.1f, my + headR * 0.38f * open + headR * 0.04f), p);
            } else {
                p.setColor(0xFF3E2723);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(u * 0.009f);
                c.drawArc(new RectF(hx - headR * 0.18f, my - headR * 0.1f, hx, my + headR * 0.08f), 0, 180, false, p);
                c.drawArc(new RectF(hx, my - headR * 0.1f, hx + headR * 0.18f, my + headR * 0.08f), 0, 180, false, p);
                p.setStyle(Paint.Style.FILL);
            }
            // whiskers
            p.setColor(0xFF5D4037);
            p.setStrokeWidth(u * 0.005f);
            for (int s = -1; s <= 1; s += 2)
                for (int k = -1; k <= 1; k++)
                    c.drawLine(hx + s * headR * 0.35f, ny + headR * 0.1f + k * headR * 0.06f, hx + s * headR * 1.05f, ny + headR * 0.05f + k * headR * 0.16f, p);
            // extras: food bowl, ball, zzz, hearts, notes
            p.setTextAlign(Paint.Align.CENTER);
            if (food != null && now - foodT < 1800) {
                p.setTextSize(u * 0.14f);
                float t = (now - foodT) / 1800f;
                c.drawText(food, cx - u * 0.05f, bodyY - u * 0.1f + (1 - t) * u * 0.25f, p);
            }
            if (ballT > 0 && now - ballT < 1600) {
                float t = (now - ballT) / 1600f;
                float bx = w * 0.05f + t * (cx - w * 0.05f), by = h * 0.75f - (float) Math.sin(t * Math.PI) * h * 0.45f;
                p.setTextSize(u * 0.12f);
                c.drawText("⚽", bx, by, p);
            }
            if (sleeping) {
                p.setTextSize(u * 0.09f);
                p.setColor(Color.WHITE);
                float z = (now % 2000) / 2000f;
                c.drawText("Z", hx + headR * (1.1f + z * 0.5f), headY - headR * (0.8f + z), p);
                c.drawText("z", hx + headR * (1.5f + z * 0.4f), headY - headR * (1.4f + z), p);
            }
            if (now < purrUntil) {
                p.setTextSize(u * 0.08f);
                c.drawText("❤️", hx - headR * 1.2f, headY - headR * (0.9f + (purrUntil - now) / 1500f * 0.4f), p);
                c.drawText("purr…", hx + headR * 1.35f, headY - headR * 0.9f, p);
            }
            if (now < danceUntil) {
                p.setTextSize(u * 0.08f);
                c.drawText("🎵", w * 0.15f, h * 0.25f + dance * u * 0.05f, p);
                c.drawText("🎶", w * 0.85f, h * 0.3f - dance * u * 0.05f, p);
            }
            if (ears) {
                p.setTextSize(u * 0.07f);
                c.drawText("👂", hx - headR * 1.35f, headY - headR * 0.6f, p);
            }
            postInvalidateOnAnimation();
        }

        private void ear(Canvas c, float x, float y, int side, float u) {
            path.reset();
            path.moveTo(x - u * 0.09f, y + u * 0.08f);
            path.lineTo(x + side * u * 0.03f, y - u * 0.12f);
            path.lineTo(x + u * 0.09f, y + u * 0.08f);
            path.close();
            c.drawPath(path, p);
            int keep = p.getColor();
            p.setColor(0xFFF8BBD0);
            path.reset();
            path.moveTo(x - u * 0.05f, y + u * 0.06f);
            path.lineTo(x + side * u * 0.025f, y - u * 0.07f);
            path.lineTo(x + u * 0.05f, y + u * 0.06f);
            path.close();
            c.drawPath(path, p);
            p.setColor(keep);
        }
    }
}
