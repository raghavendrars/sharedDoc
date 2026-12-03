package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Music studio: an 8-key piano (note names and Sa Re Ga Ma) with three sounds, a beat maker whose melody rows use only
 * notes that always sound good together, and simple traditional songs to learn by following the lit-up keys.
 * Every sound is made in code and cached as a small WAV file, so the app carries no audio.
 */
final class MusicStudio {
    static final int COLOR = 0xFF5E35B1;
    private static final int RATE = 22050;
    private static final double[] FREQ = {261.63, 293.66, 329.63, 349.23, 392.00, 440.00, 493.88, 523.25};
    private static final String[] NOTE = {"C", "D", "E", "F", "G", "A", "B", "C"};
    private static final String[] SARGAM = {"Sa", "Re", "Ga", "Ma", "Pa", "Dha", "Ni", "Sa"};
    private static final int[] KEY = {0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A};
    private static final String[] INSTR = {"🎹 Piano", "🔔 Bells", "🎶 Flute"};

    /** title, notes (0–7), words for each note. Traditional songs. */
    private static final String[][] SONGS = {
            {"⭐ Twinkle twinkle", "0 0 4 4 5 5 4 3 3 2 2 1 1 0 4 4 3 3 2 2 1 4 4 3 3 2 2 1 0 0 4 4 5 5 4 3 3 2 2 1 1 0",
                    "Twin kle twin kle lit tle star, how I won der what you are! Up a bove the world so high, like a dia mond in the sky. "
                            + "Twin kle twin kle lit tle star, how I won der what you are!"},
            {"🐑 Mary had a little lamb", "2 1 0 1 2 2 2 1 1 1 2 4 4 2 1 0 1 2 2 2 2 1 1 2 1 0",
                    "Ma ry had a lit tle lamb, lit tle lamb, lit tle lamb. Ma ry had a lit tle lamb, its fleece was white as snow."},
            {"🍞 Hot cross buns", "2 1 0 2 1 0 0 0 0 0 1 1 1 1 2 1 0",
                    "Hot cross buns! Hot cross buns! One a pen ny, two a pen ny, hot cross buns!"},
            {"🎼 Sa Re Ga Ma", "0 1 2 3 4 5 6 7 7 6 5 4 3 2 1 0", "Sa Re Ga Ma Pa Dha Ni Sa Sa Ni Dha Pa Ma Ga Re Sa"}};

    private MusicStudio() {
    }

    static Runnable open(final MainActivity a) {
        return () -> a.show(new Studio(a).make(), false, COLOR, MainActivity.LEARN);
    }

    // ---- sounds ----

    /** Loads the notes and drums into a SoundPool. Released when the child leaves; made again on the next tap. */
    static final class Bank {
        private final Context c;
        private SoundPool pool;
        private final int[][] notes = new int[3][8];
        private final int[] drums = new int[3];

        Bank(Context c) {
            this.c = c.getApplicationContext();
        }

        void ensure() {
            if (pool != null) return;
            AudioAttributes at = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
            pool = new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(at).build();
            for (int k = 0; k < 3; k++) for (int i = 0; i < 8; i++) notes[k][i] = pool.load(file("n" + k + "_" + i, k, i).getPath(), 1);
            for (int d = 0; d < 3; d++) drums[d] = pool.load(file("d" + d, 3 + d, 0).getPath(), 1);
        }

        void note(int inst, int i) {
            ensure();
            pool.play(notes[inst][i], 0.9f, 0.9f, 1, 0, 1f);
        }

        void drum(int d) {
            ensure();
            pool.play(drums[d], 1f, 1f, 1, 0, 1f);
        }

        /** Quieter playing, for background music under the voice (vol 0..1). */
        void note(int inst, int i, float vol) {
            ensure();
            pool.play(notes[inst][i], vol, vol, 1, 0, 1f);
        }

        void drum(int d, float vol) {
            ensure();
            pool.play(drums[d], vol, vol, 1, 0, 1f);
        }

        void release() {
            if (pool != null) {
                pool.release();
                pool = null;
            }
        }

        private File file(String name, int kind, int i) {
            File f = new File(c.getCacheDir(), "snd_v1_" + name + ".wav");
            if (!f.exists()) {
                try {
                    writeWav(f, synth(kind, i));
                } catch (IOException ignored) {
                }
            }
            return f;
        }
    }

    /** kind 0 piano, 1 bells, 2 flute, 3 kick drum, 4 snare, 5 hi-hat. */
    static short[] synth(int kind, int i) {
        double f = kind < 3 ? FREQ[i] : 0;
        double dur = kind == 0 ? 1.4 : kind == 1 ? 1.0 : kind == 2 ? 0.9 : kind == 3 ? 0.45 : kind == 4 ? 0.3 : 0.12;
        int n = (int) (RATE * dur);
        double[] s = new double[n];
        Random r = new Random(7);
        double phase = 0, last = 0, tp = 2 * Math.PI;
        for (int k = 0; k < n; k++) {
            double t = (double) k / RATE, v;
            switch (kind) {
                case 0: {
                    double[] amp = {1, 0.45, 0.22, 0.1};
                    v = 0;
                    for (int h = 0; h < 4; h++) v += amp[h] * Math.sin(tp * f * (h + 1) * t) * Math.exp(-t * (2.2 + h * 1.5));
                    v *= Math.min(1, t / 0.004);
                    break;
                }
                case 1: {
                    double f2 = f * 2;
                    v = Math.sin(tp * f2 * t) * Math.exp(-t * 6) + 0.3 * Math.sin(tp * f2 * 4 * t) * Math.exp(-t * 16);
                    v *= Math.min(1, t / 0.002);
                    break;
                }
                case 2: {
                    phase += tp * f * (1 + 0.004 * Math.sin(tp * 5 * t)) / RATE;
                    v = Math.sin(phase) + 0.12 * Math.sin(2 * phase) + 0.02 * (r.nextDouble() - 0.5);
                    v *= Math.min(1, t / 0.06) * Math.min(1, (dur - t) / 0.2);
                    break;
                }
                case 3:
                    phase += tp * (45 + 110 * Math.exp(-t * 28)) / RATE;
                    v = Math.sin(phase) * Math.exp(-t * 8);
                    break;
                case 4:
                    v = (r.nextDouble() * 2 - 1) * Math.exp(-t * 20) * 0.8 + Math.sin(tp * 185 * t) * Math.exp(-t * 25) * 0.5;
                    break;
                default: {
                    double w = r.nextDouble() * 2 - 1;
                    v = (w - last) * Math.exp(-t * 50);
                    last = w;
                }
            }
            s[k] = v;
        }
        double peak = 1e-9;
        for (double v : s) peak = Math.max(peak, Math.abs(v));
        short[] out = new short[n];
        for (int k = 0; k < n; k++) out[k] = (short) (s[k] / peak * 0.85 * 32767);
        return out;
    }

    private static void writeWav(File f, short[] pcm) throws IOException {
        int data = pcm.length * 2;
        byte[] b = new byte[44 + data];
        put(b, 0, "RIFF");
        le(b, 4, 36 + data, 4);
        put(b, 8, "WAVEfmt ");
        le(b, 16, 16, 4);
        le(b, 20, 1, 2);
        le(b, 22, 1, 2);
        le(b, 24, RATE, 4);
        le(b, 28, RATE * 2, 4);
        le(b, 32, 2, 2);
        le(b, 34, 16, 2);
        put(b, 36, "data");
        le(b, 40, data, 4);
        for (int k = 0; k < pcm.length; k++) le(b, 44 + k * 2, pcm[k], 2);
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) {
            o.write(b);
        }
        if (!tmp.renameTo(f)) throw new IOException("rename");
    }

    private static void put(byte[] b, int at, String s) {
        for (int i = 0; i < s.length(); i++) b[at + i] = (byte) s.charAt(i);
    }

    private static void le(byte[] b, int at, int v, int bytes) {
        for (int i = 0; i < bytes; i++) b[at + i] = (byte) (v >> (8 * i));
    }

    // ---- the screen ----

    private static final class Studio {
        private final MainActivity a;
        private final Bank bank;
        private FrameLayout body;
        private final List<TextView> tabs = new ArrayList<>();
        private int inst;
        private Beat beat;
        // song mode
        private int song = -1, at;
        private String[] songNotes, songWords;
        private TextView[] keys;
        private TextView lyric;

        Studio(MainActivity a) {
            this.a = a;
            this.bank = new Bank(a);
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🎹 Music studio", COLOR);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER);
            String[] names = {"🎹 Play", "🥁 Beat maker", "🎵 Learn a song"};
            for (int i = 0; i < names.length; i++) {
                final int k = i;
                TextView t = chip(names[i], () -> tab(k));
                row.addView(t, chipLp());
                tabs.add(t);
            }
            page.addView(row);
            body = new FrameLayout(a);
            page.addView(body, Ui.lp(Ui.MATCH, 0, 1));
            bank.ensure();
            a.onLeave(() -> {
                if (beat != null) beat.stop();
                bank.release();
            });
            page.post(() -> tab(0));
            return page;
        }

        private TextView chip(String label, Runnable r) {
            TextView t = Ui.text(a, label, 16, Ui.INK, true);
            t.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 16)));
            t.setPadding(Ui.dp(a, 12), Ui.dp(a, 7), Ui.dp(a, 12), Ui.dp(a, 7));
            Ui.click(t, r);
            return t;
        }

        private LinearLayout.LayoutParams chipLp() {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            lp.setMargins(Ui.dp(a, 4), 0, Ui.dp(a, 4), Ui.dp(a, 8));
            return lp;
        }

        private void tab(int k) {
            for (int i = 0; i < tabs.size(); i++) tabs.get(i).setBackground(Ui.round(i == k ? 0xFFFFD54F : Color.WHITE, Ui.dp(a, 16)));
            if (beat != null) beat.stop();
            beat = null;
            song = -1;
            body.removeAllViews();
            body.addView(k == 0 ? piano() : k == 1 ? beats() : songs());
        }

        // -- piano --

        private View piano() {
            LinearLayout v = new LinearLayout(a);
            v.setOrientation(LinearLayout.VERTICAL);
            LinearLayout ins = new LinearLayout(a);
            ins.setGravity(Gravity.CENTER);
            final List<TextView> chips = new ArrayList<>();
            for (int i = 0; i < INSTR.length; i++) {
                final int k = i;
                final TextView t = chip(INSTR[i], () -> {
                    inst = k;
                    for (int j = 0; j < chips.size(); j++) chips.get(j).setBackground(Ui.round(j == k ? 0xFFB39DDB : Color.WHITE, Ui.dp(a, 16)));
                    bank.note(inst, 0);
                });
                t.setBackground(Ui.round(i == inst ? 0xFFB39DDB : Color.WHITE, Ui.dp(a, 16)));
                chips.add(t);
                ins.addView(t, chipLp());
            }
            v.addView(ins);
            lyric = Ui.text(a, "Tap the keys to play. Sa Re Ga Ma Pa Dha Ni Sa!", 18, Color.WHITE, true);
            lyric.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            v.addView(lyric);
            v.addView(keyboard(), margins(Ui.MATCH, 0, 1, 8, 0, 8, 14));
            return v;
        }

        private LinearLayout.LayoutParams margins(int w, int h, float weight, int l, int t, int r, int b) {
            LinearLayout.LayoutParams lp = Ui.lp(w, h, weight);
            lp.setMargins(Ui.dp(a, l), Ui.dp(a, t), Ui.dp(a, r), Ui.dp(a, b));
            return lp;
        }

        private LinearLayout keyboard() {
            LinearLayout kb = new LinearLayout(a);
            keys = new TextView[8];
            for (int i = 0; i < 8; i++) {
                final int k = i;
                final TextView t = Ui.text(a, NOTE[i] + "\n\n" + SARGAM[i], 20, Color.WHITE, true);
                t.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
                t.setPadding(0, 0, 0, Ui.dp(a, 22));
                t.setBackground(Ui.tile(a, KEY[i], 12));
                t.setContentDescription(NOTE[i] + " " + SARGAM[i]);
                t.setOnTouchListener((view, e) -> {
                    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        bank.note(inst, k);
                        view.setTranslationY(Ui.dp(a, 4));
                        key(k);
                    } else if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                        view.setTranslationY(0);
                        if (e.getActionMasked() == MotionEvent.ACTION_UP) view.performClick();
                    }
                    return true;
                });
                keys[i] = t;
                kb.addView(t, Ui.lp(a, 0, Ui.MATCH, 1, 2));
            }
            return kb;
        }

        private void key(int k) {
            if (song < 0 || songNotes == null || at >= songNotes.length) return;
            if (Integer.parseInt(songNotes[at]) != k) return;
            at++;
            if (at >= songNotes.length) {
                lyric.setText("🎉 You played the whole song!");
                a.addStars(2);
                a.confetti();
                a.later(1500, () -> a.speaker.say("Wonderful! You played the whole song!"));
                at = 0;
                a.later(3500, this::showSong);
                return;
            }
            showSong();
        }

        // -- songs --

        private View songs() {
            LinearLayout v = new LinearLayout(a);
            v.setOrientation(LinearLayout.VERTICAL);
            LinearLayout list = new LinearLayout(a);
            list.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), 0);
            final List<TextView> chips = new ArrayList<>();
            for (int i = 0; i < SONGS.length; i++) {
                final int k = i;
                TextView t = chip(SONGS[i][0], () -> {
                    for (int j = 0; j < chips.size(); j++) chips.get(j).setBackground(Ui.round(j == k ? 0xFFB39DDB : Color.WHITE, Ui.dp(a, 16)));
                    startSong(k);
                });
                chips.add(t);
                list.addView(t, chipLp());
            }
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(list);
            v.addView(hs);
            lyric = Ui.text(a, "", 22, Color.WHITE, true);
            lyric.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 8));
            lyric.setMinLines(3);
            v.addView(lyric);
            v.addView(keyboard(), margins(Ui.MATCH, 0, 1, 8, 0, 8, 14));
            chips.get(0).setBackground(Ui.round(0xFFB39DDB, Ui.dp(a, 16)));
            startSong(0);
            return v;
        }

        private void startSong(int k) {
            song = k;
            at = 0;
            songNotes = SONGS[k][1].split(" ");
            songWords = SONGS[k][2].split(" ");
            showSong();
            a.speaker.say("Play the key that lights up.");
        }

        private void showSong() {
            if (song < 0) return;
            int next = Integer.parseInt(songNotes[at]);
            for (int i = 0; i < 8; i++) {
                keys[i].setBackground(Ui.tile(a, i == next ? KEY[i] : Ui.darker(Ui.darker(KEY[i])), 12));
                keys[i].setAlpha(i == next ? 1f : 0.55f);
            }
            Ui.bounce(keys[next]);
            StringBuilder sb = new StringBuilder();
            int from = Math.max(0, at - 3), to = Math.min(songWords.length, at + 5);
            for (int i = from; i < to; i++) sb.append(i == at ? "【" + songWords[i] + "】" : songWords[i]).append(' ');
            lyric.setText(sb.toString().trim() + "\n" + (at + 1) + " / " + songNotes.length + "   ·   play " + NOTE[next] + " (" + SARGAM[next] + ")");
        }

        // -- beat maker --

        private View beats() {
            LinearLayout v = new LinearLayout(a);
            v.setOrientation(LinearLayout.VERTICAL);
            v.addView(Ui.text(a, "Tap the squares, then press play. Every note fits!", 16, Color.WHITE, true));
            beat = new Beat(a, bank);
            v.addView(beat, margins(Ui.MATCH, 0, 1, 8, 6, 8, 6));
            LinearLayout row = new LinearLayout(a);
            row.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 14));
            final TextView play = PhonicsCourse.tool(a, "▶ Play", () -> {
            });
            play.setOnClickListener(x -> {
                Ui.bounce(play);
                if (beat.running) beat.stop();
                else beat.start();
                play.setText(beat.running ? "⏸ Stop" : "▶ Play");
            });
            play.setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 14)));
            row.addView(play, Ui.lp(a, 0, Ui.dp(a, 52), 1.2f, 3));
            row.addView(PhonicsCourse.tool(a, "🎲 Surprise", () -> beat.surprise()), Ui.lp(a, 0, Ui.dp(a, 52), 1.2f, 3));
            final TextView speed = PhonicsCourse.tool(a, "🐇", () -> {
            });
            speed.setOnClickListener(x -> {
                Ui.bounce(speed);
                beat.tempo = beat.tempo == 280 ? 200 : beat.tempo == 200 ? 380 : 280;
                speed.setText(beat.tempo == 200 ? "🐆" : beat.tempo == 380 ? "🐢" : "🐇");
            });
            row.addView(speed, Ui.lp(a, 0, Ui.dp(a, 52), 0.6f, 3));
            row.addView(PhonicsCourse.tool(a, "🗑", () -> beat.clear()), Ui.lp(a, 0, Ui.dp(a, 52), 0.6f, 3));
            v.addView(row);
            return v;
        }
    }

    /** 8 steps × 8 rows: five notes of the pentatonic scale (C D E G A, always in tune) and three drums. */
    private static final class Beat extends View {
        private static final int STEPS = 8, ROWS = 8;
        private static final int[] ROW_NOTE = {7, 5, 4, 2, 1};
        private static final String[] LABEL = {"C", "A", "G", "E", "D", "🥁", "👏", "✨"};
        private static final int[] ROW_COLOR = {0xFFEC407A, 0xFF1E88E5, 0xFF00ACC1, 0xFFFDD835, 0xFFFB8C00, 0xFF8D6E63, 0xFF78909C, 0xFFB0BEC5};
        private final boolean[][] on = new boolean[ROWS][STEPS];
        private final Bank bank;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private int playing = -1;
        private boolean paint;
        private int lastCell = -1;
        boolean running;
        int tempo = 280;
        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!running) return;
                playing = (playing + 1) % STEPS;
                for (int r = 0; r < ROWS; r++) {
                    if (!on[r][playing]) continue;
                    if (r < 5) bank.note(1, ROW_NOTE[r]);
                    else bank.drum(r - 5);
                }
                invalidate();
                postDelayed(this, tempo);
            }
        };

        Beat(Context c, Bank bank) {
            super(c);
            this.bank = bank;
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            setContentDescription("Beat maker grid");
            // a friendly starting beat
            on[5][0] = on[5][4] = on[6][2] = on[6][6] = true;
            on[0][0] = on[2][2] = on[3][4] = on[1][6] = true;
        }

        void start() {
            running = true;
            removeCallbacks(tick);
            post(tick);
        }

        void stop() {
            running = false;
            playing = -1;
            removeCallbacks(tick);
            invalidate();
        }

        void clear() {
            for (boolean[] row : on) java.util.Arrays.fill(row, false);
            invalidate();
        }

        void surprise() {
            Random r = new Random();
            clear();
            for (int s = 0; s < STEPS; s++) {
                on[5][s] = s % 4 == 0 || (s == 7 && r.nextBoolean());
                on[6][s] = s % 4 == 2;
                on[7][s] = s % 2 == 1 || r.nextInt(4) == 0;
                if (s % 2 == 0 || r.nextInt(3) == 0) on[r.nextInt(5)][s] = true;
            }
            invalidate();
        }

        @Override
        protected void onDetachedFromWindow() {
            stop();
            super.onDetachedFromWindow();
        }

        private float labelW() {
            return getWidth() * 0.12f;
        }

        @Override
        protected void onDraw(Canvas c) {
            float lw = labelW(), cw = (getWidth() - lw) / STEPS, ch = getHeight() / (float) ROWS, pad = Math.min(cw, ch) * 0.1f;
            if (playing >= 0) {
                p.setColor(0x33FFFFFF);
                rect.set(lw + playing * cw, 0, lw + (playing + 1) * cw, getHeight());
                c.drawRoundRect(rect, pad * 2, pad * 2, p);
            }
            p.setTextSize(Math.min(ch, lw) * 0.5f);
            for (int r = 0; r < ROWS; r++) {
                p.setColor(Color.WHITE);
                c.drawText(LABEL[r], lw / 2, r * ch + ch / 2 + p.getTextSize() * 0.35f, p);
                for (int s = 0; s < STEPS; s++) {
                    rect.set(lw + s * cw + pad, r * ch + pad, lw + (s + 1) * cw - pad, (r + 1) * ch - pad);
                    boolean lit = on[r][s];
                    p.setColor(lit ? ROW_COLOR[r] : (s / 4 % 2 == 0 ? 0x40FFFFFF : 0x2CFFFFFF));
                    if (lit && s == playing) p.setColor(Color.WHITE);
                    c.drawRoundRect(rect, pad * 1.5f, pad * 1.5f, p);
                }
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float lw = labelW(), cw = (getWidth() - lw) / STEPS, ch = getHeight() / (float) ROWS;
            int s = (int) ((e.getX() - lw) / cw), r = (int) (e.getY() / ch);
            boolean inside = e.getX() >= lw && s >= 0 && s < STEPS && r >= 0 && r < ROWS;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    if (!inside) return true;
                    paint = !on[r][s];
                    set(r, s);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (inside && r * STEPS + s != lastCell) set(r, s);
                    return true;
                case MotionEvent.ACTION_UP:
                    lastCell = -1;
                    performClick();
                    return true;
                default:
                    lastCell = -1;
                    return true;
            }
        }

        private void set(int r, int s) {
            lastCell = r * STEPS + s;
            if (on[r][s] == paint) return;
            on[r][s] = paint;
            if (paint) {
                if (r < 5) bank.note(1, ROW_NOTE[r]);
                else bank.drum(r - 5);
            }
            invalidate();
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }
}
