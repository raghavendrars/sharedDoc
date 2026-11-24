package com.kidslearn.app;

import android.animation.TimeAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * CVC word games (consonant-vowel-consonant words like cat, hen, pig, dog, sun). Every game uses letter sounds, not
 * letter names:
 * Sound mixer (push separate sounds together into a word), Sound it out (hear the sounds, pick the picture),
 * First sound + rest (onset and rime), Balloon pop (first, middle or last sound), Middle vowel (hear the short vowel),
 * Word builder (letters arrive in the s-a-t-p-i-n order; make any real word), Word family wheel (-at, -en, -ig…) and
 * short-vowel stories where any word can be tapped to hear it sounded out.
 */
final class CvcGames {
    static final int COLOR = 0xFFEF6C00;

    /** word | picture. Three-letter words with one letter per sound and a clear picture. */
    private static final String[] PICS = {
            "cat|🐱", "hat|🎩", "bat|🦇", "rat|🐀", "map|🗺️", "cap|🧢", "van|🚐", "pan|🍳", "bag|👜", "can|🥫", "jam|🍯", "dad|👨",
            "bed|🛏️", "hen|🐔", "pen|🖊️", "net|🥅", "ten|🔟", "jet|✈️", "web|🕸️", "leg|🦵", "red|🔴",
            "pig|🐷", "pin|📍", "bin|🗑️", "lip|👄", "zip|🤐", "six|6️⃣", "kid|🧒", "dig|⛏️",
            "dog|🐶", "pot|🍲", "fox|🦊", "box|📦", "log|🪵", "rod|🎣",
            "sun|☀️", "cup|☕", "bus|🚌", "bug|🐛", "nut|🥜", "hut|🛖", "tub|🛁", "cub|🐻", "run|🏃"};

    /** More pictures, only shown on the word family wheel. */
    private static final String EXTRA_PICS = "hug|🤗 fog|🌫️ win|🏆 sit|🪑 fun|🎉 jog|🏃 nap|😴 man|👨 tag|🏷️ pet|🐕 tap|🚰 cut|✂️ "
            + "hog|🐗 hot|🔥 not|🚫 sip|🥤 mug|☕ men|👬 hop|🐇 tin|🥫 wet|💧 fig|🍈";

    /** Words a child can only say, not sound out (in the stories). */
    private static final Set<String> TRICKY = new HashSet<>(Arrays.asList(("the a is his has as was to of i he she we me be no go so my "
            + "you said are all they her put into do like have some come one little what there were").split(" ")));

    private CvcGames() {
    }

    // ---- shared helpers ----

    static String pic(String w) {
        for (String p : PICS) if (p.startsWith(w + "|")) return p.substring(w.length() + 1);
        for (String p : EXTRA_PICS.split(" ")) if (p.startsWith(w + "|")) return p.substring(w.length() + 1);
        return "";
    }

    private static boolean isPicWord(String w) {
        for (String p : PICS) if (p.startsWith(w + "|")) return true;
        return false;
    }

    /** {word, picture} for every picture word, shuffled. */
    static List<String[]> picWords(MainActivity a) {
        List<String[]> out = new ArrayList<>();
        for (String p : PICS) out.add(p.split("\\|", -1));
        Collections.shuffle(out, a.rnd);
        return out;
    }

    /** How a sound spelling sounds, e.g. "c" → "kuh". */
    static String snd(String g) {
        return PhonicsCourse.sound(g)[1];
    }

    /** The sound spellings of a word (d-u-ck), or its letters when it can't be split. */
    static List<String> parts(String w) {
        List<String> p = PhonicsCourse.split(w);
        if (p != null) return p;
        p = new ArrayList<>();
        for (char c : w.toCharArray()) p.add(String.valueOf(c));
        return p;
    }

    private static List<String> soundsOf(String w) {
        List<String> out = new ArrayList<>();
        for (String g : parts(w)) out.add(snd(g));
        return out;
    }

    /** A spelling the voice reads as the rime sound rather than as letter names. */
    private static String rimeSay(String r) {
        switch (r) {
            case "ad": return "add";
            case "ag": return "agg";
            case "ap": return "app";
            case "eg": return "egg";
            case "eb": return "ebb";
            case "ig": return "igg";
            case "ip": return "ipp";
            case "ix": return "icks";
            case "og": return "ogg";
            case "op": return "opp";
            case "ot": return "ott";
            case "ub": return "ubb";
            case "ud": return "udd";
            case "ug": return "ugg";
            case "ut": return "utt";
            default: return r;
        }
    }

    private static LinearLayout page(MainActivity a, String title) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(COLOR);
        page.addView(Ui.topBar(a, title));
        return page;
    }

    private static LinearLayout.LayoutParams margins(MainActivity a, int w, int h, float weight, int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = Ui.lp(w, h, weight);
        lp.setMargins(Ui.dp(a, l), Ui.dp(a, t), Ui.dp(a, r), Ui.dp(a, b));
        return lp;
    }

    private static void listenFor(final MainActivity a, final String word, final TextView info) {
        a.listen(a.enTag(), "Read the word aloud", res -> {
            boolean ok = false;
            for (String x : res) if (x.toLowerCase().contains(word)) ok = true;
            if (ok) {
                info.setText("✅ Yes! You read “" + word + "”");
                a.speaker.good();
                a.addStars(1);
                a.confetti();
            } else {
                info.setText("I heard “" + res.get(0) + "”. Sound it out and try again!");
                a.speaker.bad();
            }
        });
    }

    // ---- menus ----

    static Runnable open(final MainActivity a) {
        return HomeScreen.menu(a, "🎈 CVC word games", COLOR,
                new String[]{"🌀  Sound mixer  ·  push the sounds together", "👂  Sound it out  ·  pick the picture",
                        "🧲  First sound + rest  ·  c + at", "🎈  Balloon pop  ·  missing sound", "🅰️  Middle vowel  ·  a e i o u",
                        "🧱  Word builder  ·  s a t p i n …", "🎡  Word family wheel  ·  -at -en -ig", "📚  Short-vowel stories"},
                new Runnable[]{() -> a.show(new Mixer(a).make(), false, COLOR, MainActivity.LEARN),
                        () -> a.show(new Ears(a, false).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new Ears(a, true).make(), false, COLOR, MainActivity.QUIZ),
                        HomeScreen.menu(a, "🎈 Balloon pop", COLOR,
                                new String[]{"1️⃣  First sound  ·  ? a t", "2️⃣  Middle sound  ·  c ? t", "3️⃣  Last sound  ·  c a ?", "🔀  Mixed"},
                                new Runnable[]{balloon(a, 0), balloon(a, 1), balloon(a, 2), balloon(a, -1)}),
                        () -> a.show(new Vowel(a).make(), false, COLOR, MainActivity.QUIZ),
                        () -> builders(a),
                        () -> a.show(new Wheel(a).make(), false, COLOR, MainActivity.LEARN),
                        stories(a)});
    }

    private static Runnable balloon(final MainActivity a, final int mode) {
        return () -> a.show(new Balloon(a, mode).make(), false, COLOR, MainActivity.QUIZ);
    }

    // ---- sound mixer: hear the separate sounds, push them closer until they make a word ----

    private static final class Mixer {
        private static final int TW = 72, TH = 86;
        private final MainActivity a;
        private final List<String[]> words;
        private final List<TextView> tiles = new ArrayList<>();
        private int idx, level, run;
        private boolean rewarded;
        private FrameLayout track;
        private TextView pic, info, push;

        Mixer(MainActivity a) {
            this.a = a;
            this.words = picWords(a);
        }

        View make() {
            LinearLayout page = page(a, "🌀 Sound mixer");
            info = Ui.text(a, "", 17, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
            page.addView(info);
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 26)));
            pic = Ui.text(a, "", 84, Ui.INK, false);
            card.addView(pic);
            track = new FrameLayout(a);
            card.addView(track, Ui.lp(Ui.MATCH, Ui.dp(a, TH + 16), 0));
            card.addView(Ui.text(a, "Tap a sound to hear it", 15, 0xFF78909C, false));
            page.addView(card, margins(a, Ui.MATCH, 0, 1, 14, 8, 14, 8));
            push = Ui.button(a, "", 0xFFFFD54F, Ui.INK, this::push);
            page.addView(push, margins(a, Ui.MATCH, Ui.WRAP, 0, 16, 0, 16, 6));
            LinearLayout row = new LinearLayout(a);
            row.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 14));
            row.addView(PhonicsCourse.tool(a, "🔊 Again", this::play), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            row.addView(PhonicsCourse.tool(a, "🎤 Say it", () -> listenFor(a, words.get(idx)[0], info)), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            row.addView(PhonicsCourse.tool(a, "Skip ▶", () -> go(idx + 1)), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            page.addView(row);
            page.post(() -> go(0));
            return page;
        }

        private void go(int i) {
            idx = i % words.size();
            level = 0;
            run++;
            rewarded = false;
            track.removeAllViews();
            tiles.clear();
            List<String> ps = parts(words.get(idx)[0]);
            for (int k = 0; k < ps.size(); k++) {
                final String g = ps.get(k);
                TextView t = PhonicsCourse.tile(a, g, Data.BRIGHT[k % Data.BRIGHT.length]);
                Ui.click(t, () -> a.speaker.say(snd(g)));
                track.addView(t, new FrameLayout.LayoutParams(Ui.dp(a, TW), Ui.dp(a, TH), Gravity.CENTER_VERTICAL));
                tiles.add(t);
            }
            pic.setText("❓");
            push.setText("👉  Push together  👈");
            info.setText("Word " + (idx + 1) + " of " + words.size() + "  ·  push the sounds together");
            track.post(() -> {
                place(false);
                play();
            });
        }

        /** Spreads the tiles out: wide apart at level 0, touching at level 3. */
        private void place(final boolean animate) {
            int w = track.getWidth();
            if (w == 0) {
                track.post(() -> place(animate));
                return;
            }
            int tw = Ui.dp(a, TW), n = tiles.size();
            float[] spread = {0.17f, 0.085f, 0.02f, 0f};
            float gap = w * spread[Math.min(level, 3)];
            if (n * tw + (n - 1) * gap > w) gap = Math.max(0, (w - n * tw) / (float) Math.max(1, n - 1));
            float x0 = (w - (n * tw + (n - 1) * gap)) / 2f;
            for (int k = 0; k < n; k++) {
                float x = x0 + k * (tw + gap);
                TextView t = tiles.get(k);
                if (animate) t.animate().x(x).setDuration(480).setInterpolator(new OvershootInterpolator(1.4f)).start();
                else t.setX(x);
            }
        }

        private void push() {
            if (level >= 3) {
                go(idx + 1);
                return;
            }
            level++;
            run++;
            a.speaker.stop();
            place(true);
            a.later(540, this::play);
        }

        private void play() {
            final int r = ++run;
            final String[] w = words.get(idx);
            if (level >= 3) {
                done(w);
                return;
            }
            int gap = new int[]{900, 420, 60}[level];
            a.speaker.sayLines(soundsOf(w[0]), "en", gap);
            int n = tiles.size();
            for (int k = 0; k <= n; k++) {
                final int kk = k < n ? k : -1;
                a.later(k * (450L + gap), () -> {
                    if (r == run) light(kk);
                });
            }
            if (level == 0) info.setText("Hear them? Now push them closer!");
            else if (level == 1) info.setText("Closer… push again!");
            else info.setText("Almost a word! One more push!");
        }

        private void light(int k) {
            for (int j = 0; j < tiles.size(); j++)
                tiles.get(j).setBackground(Ui.tile(a, j == k ? 0xFFFDD835 : Data.BRIGHT[j % Data.BRIGHT.length], 14));
            if (k >= 0) Ui.bounce(tiles.get(k));
        }

        private void done(String[] w) {
            for (TextView t : tiles) t.setBackground(Ui.tile(a, 0xFF43A047, 14));
            pic.setText(w[1]);
            Ui.popIn(pic, 0);
            info.setText(String.join(" - ", parts(w[0])) + "  →  " + w[0]);
            a.speaker.say(w[0] + "! " + w[0] + ".");
            push.setText("Next word  ▶");
            if (!rewarded) {
                rewarded = true;
                a.addStars(1);
                a.confetti();
            }
        }
    }

    // ---- sound it out / first sound + rest: hear the parts, pick the picture ----

    private static final class Ears {
        private static final int ROUNDS = 8;
        private final MainActivity a;
        private final boolean onset;
        private final List<String[]> pool;
        private int n, won;
        private boolean first, locked;
        private String[] right;
        private LinearLayout body;
        private TextView prog, letters;

        Ears(MainActivity a, boolean onset) {
            this.a = a;
            this.onset = onset;
            this.pool = picWords(a);
        }

        View make() {
            LinearLayout page = page(a, onset ? "🧲 First sound + rest" : "👂 Sound it out");
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            prog.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
            page.addView(prog);
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER);
            TextView ear = Ui.circleButton(a, "👂", 34, this::play);
            ear.setContentDescription("Listen again");
            top.addView(ear, new LinearLayout.LayoutParams(Ui.dp(a, 76), Ui.dp(a, 76)));
            letters = Ui.text(a, "", 34, Color.WHITE, true);
            letters.setPadding(Ui.dp(a, 16), 0, 0, 0);
            top.addView(letters);
            page.addView(top, margins(a, Ui.MATCH, Ui.WRAP, 0, 0, 6, 0, 6));
            body = new LinearLayout(a);
            body.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 12);
            body.setPadding(p, 0, p, 0);
            page.addView(body, Ui.lp(Ui.MATCH, 0, 1));
            TextView peek = PhonicsCourse.tool(a, "🔤 Show the letters", () -> {
                if (right != null) letters.setText(shown(right[0]));
            });
            page.addView(peek, margins(a, Ui.MATCH, Ui.dp(a, 50), 0, 16, 6, 16, 14));
            page.post(this::next);
            return page;
        }

        private String shown(String w) {
            return onset ? w.substring(0, 1) + " + " + w.substring(1) : String.join(" ", parts(w));
        }

        private void play() {
            if (right == null) return;
            String w = right[0];
            List<String> lines = new ArrayList<>();
            if (onset) {
                lines.add(snd(w.substring(0, 1)));
                lines.add(rimeSay(w.substring(1)));
            } else lines.addAll(soundsOf(w));
            if (!a.speaker.sayLines(lines, "en", onset ? 600 : 450)) prog.setText("No voice on this phone. Tap 🔤 to see the letters.");
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, onset ? "CVC first sound + rest" : "CVC sound it out", won, ROUNDS, COLOR,
                        () -> a.show(new Ears(a, onset).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            right = pool.get(n % pool.size());
            // distractors with the same vowel first, so the child has to listen to every sound
            List<String[]> same = new ArrayList<>(), other = new ArrayList<>();
            for (String[] w : pool) {
                if (w == right) continue;
                (w[0].charAt(1) == right[0].charAt(1) ? same : other).add(w);
            }
            Collections.shuffle(same, a.rnd);
            Collections.shuffle(other, a.rnd);
            same.addAll(other);
            List<String[]> opts = new ArrayList<>();
            opts.add(right);
            opts.add(same.get(0));
            opts.add(same.get(1));
            Collections.shuffle(opts, a.rnd);
            first = true;
            locked = false;
            letters.setText("");
            prog.setText((onset ? "Listen: first sound, then the rest" : "Listen to the sounds, then tap the picture") + "  ·  " + (n + 1) + " of " + ROUNDS);
            body.removeAllViews();
            for (final String[] o : opts) {
                final TextView t = Ui.text(a, o[1], 64, Ui.INK, false);
                t.setBackground(Ui.tile(a, Color.WHITE, 22));
                t.setContentDescription(o[0]);
                t.setOnClickListener(v -> {
                    if (locked) return;
                    if (o == right) {
                        locked = true;
                        t.setBackground(Ui.tile(a, 0xFF66BB6A, 22));
                        letters.setText(shown(right[0]));
                        a.speaker.good();
                        a.speaker.say(right[0] + "! " + right[0] + ".");
                        if (first) {
                            won++;
                            a.addStars(1);
                        }
                        a.confetti();
                        n++;
                        a.later(1600, this::next);
                    } else {
                        first = false;
                        t.setBackground(Ui.tile(a, 0xFFEF9A9A, 22));
                        Ui.shake(t);
                        a.speaker.say("That is " + o[0] + ". Listen again.");
                        a.later(1700, this::play);
                    }
                });
                body.addView(t, Ui.lp(a, Ui.MATCH, 0, 1, 6));
            }
            a.later(400, this::play);
        }
    }

    // ---- balloon pop: pop the balloon with the missing first, middle or last sound ----

    private static final class Balloon {
        private static final int ROUNDS = 8;
        private static final String[] WHERE = {"first", "middle", "last"};
        private final MainActivity a;
        private final int mode;
        private final List<String[]> pool;
        private int n, won, at;
        private boolean first, locked;
        private String[] w;
        private TextView prog, pic;
        private LinearLayout boxes;
        private Sky sky;

        Balloon(MainActivity a, int mode) {
            this.a = a;
            this.mode = mode;
            this.pool = picWords(a);
        }

        View make() {
            String[] titles = {"🎈 Pop the first sound", "🎈 Pop the middle sound", "🎈 Pop the last sound"};
            LinearLayout page = page(a, mode < 0 ? "🎈 Balloon pop" : titles[mode]);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout card = new LinearLayout(a);
            card.setGravity(Gravity.CENTER);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 24)));
            card.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
            pic = Ui.text(a, "", 58, Ui.INK, false);
            Ui.click(pic, this::prompt);
            card.addView(pic);
            boxes = new LinearLayout(a);
            boxes.setGravity(Gravity.CENTER);
            card.addView(boxes, Ui.lp(0, Ui.WRAP, 1));
            page.addView(card, margins(a, Ui.MATCH, Ui.WRAP, 0, 14, 6, 14, 0));
            sky = new Sky(a);
            sky.cb = this::pop;
            page.addView(sky, Ui.lp(Ui.MATCH, 0, 1));
            TextView hear = PhonicsCourse.tool(a, "🔊 Hear the word", this::prompt);
            page.addView(hear, margins(a, Ui.MATCH, Ui.dp(a, 50), 0, 16, 0, 16, 14));
            page.post(this::next);
            return page;
        }

        private void prompt() {
            if (w != null) a.speaker.say("Pop the " + WHERE[at] + " sound in " + w[0] + ". " + w[0] + ".");
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "CVC balloon pop", won, ROUNDS, COLOR, () -> a.show(new Balloon(a, mode).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            w = pool.get(n % pool.size());
            at = mode < 0 ? a.rnd.nextInt(3) : mode;
            first = true;
            locked = false;
            String right = w[0].substring(at, at + 1);
            List<String> cand = new ArrayList<>(Arrays.asList((at == 1 ? "a e i o u" : "b c d f g h j l m n p r s t v w z").split(" ")));
            cand.remove(right);
            Collections.shuffle(cand, a.rnd);
            // prefer letters that don't make another real word, so only one balloon fits
            List<String> picks = new ArrayList<>(), later = new ArrayList<>();
            for (String c : cand) {
                String made = w[0].substring(0, at) + c + w[0].substring(at + 1);
                (known(made) || isPicWord(made) ? later : picks).add(c);
            }
            picks.addAll(later);
            List<String> letters = new ArrayList<>(picks.subList(0, 3));
            letters.add(right);
            Collections.shuffle(letters, a.rnd);
            sky.set(letters);
            pic.setText(w[1]);
            Ui.popIn(pic, 0);
            render(false);
            prog.setText("Pop the " + WHERE[at] + " sound  ·  " + (n + 1) + " of " + ROUNDS);
            prompt();
        }

        private void render(boolean filled) {
            boxes.removeAllViews();
            for (int i = 0; i < 3; i++) {
                boolean blank = i == at && !filled;
                TextView t = Ui.text(a, blank ? "?" : w[0].substring(i, i + 1), 34, Ui.INK, true);
                t.setBackground(Ui.round(blank ? 0xFFFFE082 : i == at ? 0xFFA5D6A7 : 0xFFECEFF1, Ui.dp(a, 12)));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 54), Ui.dp(a, 60));
                lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
                boxes.addView(t, lp);
                if (filled && i == at) Ui.popIn(t, 0);
            }
        }

        private boolean pop(String letter) {
            if (locked) return false;
            if (letter.equals(w[0].substring(at, at + 1))) {
                locked = true;
                render(true);
                a.speaker.good();
                a.speaker.say(snd(letter) + ". " + w[0] + "!");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(1800, this::next);
                return true;
            }
            first = false;
            a.speaker.say("That says " + snd(letter) + ". Try again.");
            return false;
        }
    }

    /** Balloons with letters floating up. A tap on a balloon asks cb; true pops it, false makes it wobble. */
    static final class Sky extends View {
        interface Pop {
            boolean on(String letter);
        }

        private static final int[] COLORS = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFF8E24AA, 0xFF3949AB, 0xFFEC407A, 0xFF00ACC1};

        private static final class B {
            String letter;
            int color;
            float x, y, f, speed, wob, phase, popT = -1;
            boolean placed;
        }

        private final List<B> bs = new ArrayList<>();
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), ink = new Paint(Paint.ANTI_ALIAS_FLAG),
                line = new Paint(Paint.ANTI_ALIAS_FLAG), shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();
        private final Random rnd = new Random();
        private final float r, textSize, sway;
        private TimeAnimator anim;
        private float time;
        Pop cb;

        Sky(Context c) {
            super(c);
            r = Ui.dp(c, 36);
            sway = Ui.dp(c, 6);
            textSize = Ui.dp(c, 34);
            ink.setColor(Color.WHITE);
            ink.setTextAlign(Paint.Align.CENTER);
            ink.setTypeface(Typeface.DEFAULT_BOLD);
            line.setColor(Color.WHITE);
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(Ui.dp(c, 1.5f));
            shine.setColor(Color.WHITE);
            setContentDescription("Balloons with letters. Tap the right one.");
        }

        void set(List<String> letters) {
            bs.clear();
            int n = letters.size();
            List<Integer> lanes = new ArrayList<>(), heights = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                lanes.add(i);
                heights.add(i);
            }
            Collections.shuffle(lanes, rnd);
            Collections.shuffle(heights, rnd);
            int c0 = rnd.nextInt(COLORS.length);
            for (int i = 0; i < n; i++) {
                B b = new B();
                b.letter = letters.get(i);
                b.color = COLORS[(c0 + i) % COLORS.length];
                b.x = (lanes.get(i) + 0.5f) / n;
                b.f = 0.3f + 0.6f * heights.get(i) / Math.max(1, n - 1);
                b.speed = Ui.dp(getContext(), 44 + rnd.nextInt(24));
                b.phase = rnd.nextFloat() * 6.28f;
                bs.add(b);
            }
            invalidate();
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            anim = new TimeAnimator();
            anim.setTimeListener((an, total, dt) -> step(Math.min(dt, 50) / 1000f));
            anim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (anim != null) anim.cancel();
            super.onDetachedFromWindow();
        }

        private void step(float dt) {
            time += dt;
            int h = getHeight();
            if (h == 0) return;
            for (B b : bs) {
                if (!b.placed) {
                    b.y = h * b.f;
                    b.placed = true;
                }
                if (b.popT >= 0) {
                    b.popT += dt;
                    continue;
                }
                b.y -= b.speed * dt;
                if (b.y < -r * 3) b.y = h + r * 1.2f;
                if (b.wob > 0) b.wob = Math.max(0, b.wob - dt * 1.6f);
            }
            invalidate();
        }

        private float cx(B b) {
            return b.x * getWidth() + (float) Math.sin(time * 1.3f + b.phase) * sway + (float) Math.sin(b.wob * 25) * b.wob * sway * 2;
        }

        @Override
        protected void onDraw(Canvas c) {
            for (B b : bs) {
                if (!b.placed) continue;
                float s = 1f, al = 1f;
                if (b.popT >= 0) {
                    if (b.popT > 0.35f) continue;
                    s = 1 + b.popT * 2.5f;
                    al = 1 - b.popT / 0.35f;
                }
                float x = cx(b), y = b.y;
                line.setAlpha((int) (150 * al));
                c.drawLine(x, y + r * 1.1f * s, x + (float) Math.sin(time * 2 + b.phase) * r * 0.3f, y + r * 2.6f, line);
                fill.setColor(b.color);
                fill.setAlpha((int) (255 * al));
                oval.set(x - r * 0.88f * s, y - r * s, x + r * 0.88f * s, y + r * 1.1f * s);
                c.drawOval(oval, fill);
                c.drawCircle(x, y + r * 1.12f * s, r * 0.12f, fill);
                shine.setAlpha((int) (80 * al));
                oval.set(x - r * 0.58f * s, y - r * 0.75f * s, x - r * 0.22f * s, y - r * 0.2f * s);
                c.drawOval(oval, shine);
                ink.setAlpha((int) (255 * al));
                ink.setTextSize(textSize * s);
                c.drawText(b.letter, x, y + r * 0.05f * s + textSize * s * 0.35f, ink);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return true;
            B best = null;
            float bd = r * 1.5f;
            for (B b : bs) {
                if (b.popT >= 0 || !b.placed) continue;
                float d = (float) Math.hypot(e.getX() - cx(b), e.getY() - (b.y + r * 0.05f));
                if (d < bd) {
                    bd = d;
                    best = b;
                }
            }
            if (best != null && cb != null) {
                if (cb.on(best.letter)) best.popT = 0;
                else best.wob = 1;
            }
            performClick();
            return true;
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }

    // ---- middle vowel: hear the word, pick its short vowel ----

    private static final class Vowel {
        private static final int ROUNDS = 10;
        private static final String[][] KEYS = {{"a", "🍎"}, {"e", "🥚"}, {"i", "🖋️"}, {"o", "🐙"}, {"u", "☂️"}};
        private final MainActivity a;
        private final List<String[]> pool;
        private int n, won;
        private boolean first, locked;
        private String[] w;
        private TextView prog, pic, word;
        private LinearLayout keys;

        Vowel(MainActivity a) {
            this.a = a;
            this.pool = picWords(a);
        }

        View make() {
            LinearLayout page = page(a, "🅰️ Middle vowel");
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 26)));
            pic = Ui.text(a, "", 90, Ui.INK, false);
            Ui.click(pic, this::say);
            card.addView(pic);
            word = Ui.text(a, "", 46, Ui.INK, true);
            card.addView(word);
            card.addView(Ui.text(a, "Which sound is in the middle?", 16, 0xFF78909C, false));
            page.addView(card, margins(a, Ui.MATCH, 0, 1, 14, 8, 14, 8));
            keys = new LinearLayout(a);
            keys.setPadding(Ui.dp(a, 6), 0, Ui.dp(a, 6), 0);
            for (int i = 0; i < KEYS.length; i++) {
                final String v = KEYS[i][0];
                LinearLayout k = new LinearLayout(a);
                k.setOrientation(LinearLayout.VERTICAL);
                k.setGravity(Gravity.CENTER);
                k.setBackground(Ui.tile(a, new int[]{0xFFE53935, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A}[i], 18));
                k.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 10));
                k.addView(Ui.text(a, v, 34, Color.WHITE, true));
                k.addView(Ui.text(a, KEYS[i][1], 20, Color.WHITE, false));
                k.setContentDescription(v);
                k.setOnClickListener(x -> pick(v, x));
                keys.addView(k, Ui.lp(a, 0, Ui.WRAP, 1, 4));
            }
            page.addView(keys);
            TextView hear = PhonicsCourse.tool(a, "🔊 Hear the word", this::say);
            page.addView(hear, margins(a, Ui.MATCH, Ui.dp(a, 50), 0, 16, 6, 16, 14));
            page.post(this::next);
            return page;
        }

        private void say() {
            if (w != null) a.speaker.say(w[0] + ". " + w[0] + ". What sound is in the middle?");
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "CVC middle vowel", won, ROUNDS, COLOR, () -> a.show(new Vowel(a).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            w = pool.get(n % pool.size());
            first = true;
            locked = false;
            word.setText(w[0].charAt(0) + " _ " + w[0].charAt(2));
            word.setTextColor(Ui.INK);
            pic.setText(w[1]);
            Ui.popIn(pic, 0);
            prog.setText("Listen for the middle sound  ·  " + (n + 1) + " of " + ROUNDS);
            say();
        }

        private void pick(String v, View k) {
            Ui.bounce(k);
            if (locked || w == null) return;
            if (v.equals(w[0].substring(1, 2))) {
                locked = true;
                word.setText(w[0].charAt(0) + " " + v + " " + w[0].charAt(2));
                word.setTextColor(0xFF2E7D32);
                Ui.popIn(word, 0);
                a.speaker.good();
                a.speaker.say(snd(v) + ". " + w[0] + "!");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(1700, this::next);
            } else {
                first = false;
                Ui.shake(word);
                a.speaker.say(snd(v) + "? Not that one. Listen: " + w[0] + ".");
            }
        }
    }

    // ---- word builder: letters arrive in the s a t p i n order; make any real word ----

    private static final String[] SETS = {"s a t p i n", "m d g o", "c k e u r", "h b f l j v w x y z"};
    private static final int NEED = 8;

    /** Real words a child can make from the letter tiles. Each word belongs to the first level whose letters can make it. */
    private static final String DICT = "at an in it is as sat pat tap sap nap pan tan ant pin tin sit pit tip sip nip spin snip spit snap span "
            + "spat pant past tint ants pans pins tips taps naps sits "
            + "am on mat map man mad dad sad pad tag nag sag gap dam dim dig pig mid did dip dog dot got pot not top pop mop nod pod "
            + "and mint dots stop spot dogs maps pigs mist damp pond mom "
            + "cat can cap cot cup cut kid kit red rat ran rag rip rid rug run rot rod ten pen net pet get men met set peg den end egg "
            + "sun nut gum mud mug dug tug pup up us drum drip trip trap crop tent dent sent nest rest test must dust rust duck sock "
            + "kick pick sick neck deck tuck pack sack rock dock kept step camp "
            + "hat hen hop hot hut hit him hug hum ham hip hog bat bag bed bet big bin bit bud bug bun bus but box bib fan fat fit fin "
            + "fig fun fox fed lap leg lid lip lit log lot jam jet jog jug job van vet web wet wig win wax yes yum zip zap six fix mix "
            + "ox hill bell doll well fell puff off buzz fizz flag frog flip club sled belt help milk lamp jump wind hand sand band "
            + "bend lift gift soft left flat flap slip slug plug plum glad swim twin film his has ship shop shut fish dish wish chip "
            + "chop chin chat much rich thin then that this with bath moth ring sing song king long";

    private static Set<String> dictionary;

    static boolean known(String w) {
        if (dictionary == null) dictionary = new HashSet<>(Arrays.asList(DICT.split("\\s+")));
        return dictionary.contains(w);
    }

    private static String letters(int upTo) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i <= upTo; i++) sb.append(SETS[i].replace(" ", ""));
        return sb.toString();
    }

    static List<String> levelWords(int level) {
        String allowed = letters(level), fresh = SETS[level].replace(" ", "");
        Set<String> out = new LinkedHashSet<>();
        for (String w : DICT.split("\\s+")) {
            boolean ok = true, has = level == 0;
            for (char c : w.toCharArray()) {
                if (allowed.indexOf(c) < 0) ok = false;
                if (fresh.indexOf(c) >= 0) has = true;
            }
            if (ok && has) out.add(w);
        }
        return new ArrayList<>(out);
    }

    private static int need(int level) {
        return Math.min(NEED, levelWords(level).size());
    }

    private static Set<String> found(MainActivity a, int level) {
        Set<String> out = new LinkedHashSet<>();
        for (String w : a.prefs.getString("cvc_found_" + level, "").split(",")) if (!w.isEmpty()) out.add(w);
        return out;
    }

    private static int builderOpen(MainActivity a) {
        if (a.grade() >= 2) return SETS.length - 1;
        return Math.max(0, Math.min(SETS.length - 1, a.prefs.getInt("cvc_build_level", 0)));
    }

    private static void builders(final MainActivity a) {
        int open = builderOpen(a);
        String[] labels = new String[SETS.length];
        Runnable[] go = new Runnable[SETS.length];
        for (int i = 0; i < SETS.length; i++) {
            final int s = i;
            int f = found(a, i).size();
            labels[i] = (i <= open ? (f >= need(i) ? "⭐ " : "🔓 ") : "🔒 ") + "Level " + (i + 1) + "  ·  " + (i == 0 ? "" : "+ ") + SETS[i]
                    + "   (" + f + "/" + levelWords(i).size() + ")";
            go[i] = i <= open ? () -> a.show(new Builder(a, s).make(), false, COLOR, MainActivity.LEARN) : () -> {
                a.speaker.say("Find " + need(s - 1) + " words in level " + s + " first.");
                Toast.makeText(a, "Find " + need(s - 1) + " words in Level " + s + " to open this level", Toast.LENGTH_LONG).show();
            };
        }
        HomeScreen.menu(a, "🧱 Word builder", COLOR, labels, go).run();
    }

    private static final class Builder {
        private static final int MAX = 5;
        private final MainActivity a;
        private final int level;
        private final List<String> targets;
        private final Set<String> got;
        private final List<String> line = new ArrayList<>();
        private LinearLayout slots;
        private FlowLayout foundFlow;
        private TextView info, pic, count;

        Builder(MainActivity a, int level) {
            this.a = a;
            this.level = level;
            this.targets = levelWords(level);
            this.got = found(a, level);
        }

        View make() {
            LinearLayout page = page(a, "🧱 Word builder · Level " + (level + 1));
            info = Ui.text(a, "Tap sounds to make a word, then tap ✅", 16, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 4));
            page.addView(info);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 12);
            box.setPadding(p, 0, p, p);

            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 24)));
            card.setPadding(p, p, p, p);
            pic = Ui.text(a, "🧱", 46, Ui.INK, false);
            card.addView(pic);
            slots = new LinearLayout(a);
            slots.setGravity(Gravity.CENTER);
            card.addView(slots, Ui.lp(Ui.MATCH, Ui.dp(a, 70), 0));
            LinearLayout row = new LinearLayout(a);
            TextView blendBtn = PhonicsCourse.tool(a, "▶ Blend", this::blend);
            blendBtn.setBackground(Ui.round(0xFFECEFF1, Ui.dp(a, 14)));
            row.addView(blendBtn, Ui.lp(a, 0, Ui.dp(a, 50), 1, 3));
            TextView check = PhonicsCourse.tool(a, "✅ Is it a word?", this::check);
            check.setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 14)));
            row.addView(check, Ui.lp(a, 0, Ui.dp(a, 50), 1.4f, 3));
            card.addView(row);
            LinearLayout row2 = new LinearLayout(a);
            for (TextView t : new TextView[]{PhonicsCourse.tool(a, "⌫ Undo", this::undo), PhonicsCourse.tool(a, "🗑 Clear", this::clear),
                    PhonicsCourse.tool(a, "💡 Hint", this::hint)}) {
                t.setBackground(Ui.round(0xFFECEFF1, Ui.dp(a, 14)));
                row2.addView(t, Ui.lp(a, 0, Ui.dp(a, 46), 1, 3));
            }
            card.addView(row2);
            box.addView(card);

            FlowLayout tray = new FlowLayout(a);
            tray.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 4));
            String fresh = SETS[level].replace(" ", "");
            String all = letters(level);
            for (int i = 0; i < all.length(); i++) {
                final String g = all.substring(i, i + 1);
                boolean isNew = level > 0 && fresh.contains(g);
                LinearLayout t = new LinearLayout(a);
                t.setOrientation(LinearLayout.VERTICAL);
                t.setGravity(Gravity.CENTER);
                t.setBackground(Ui.tile(a, isNew ? 0xFF6A1B9A : Data.BRIGHT[i % Data.BRIGHT.length], 14));
                t.setMinimumWidth(Ui.dp(a, 54));
                t.setPadding(Ui.dp(a, 8), Ui.dp(a, 2), Ui.dp(a, 8), Ui.dp(a, 8));
                t.addView(Ui.text(a, g, 30, Color.WHITE, true));
                t.addView(Ui.text(a, (isNew ? "★ " : "") + snd(g), 11, Color.WHITE, false));
                t.setContentDescription(g);
                Ui.click(t, () -> add(g));
                tray.addView(t);
            }
            box.addView(tray);

            count = Ui.text(a, "", 17, Color.WHITE, true);
            count.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 4));
            box.addView(count);
            foundFlow = new FlowLayout(a);
            for (String w : got) foundFlow.addView(chip(w));
            box.addView(foundFlow);

            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(() -> {
                render(0);
                counts();
                a.speaker.say(level == 0 ? "Make words with these sounds. Tap the sounds, then tap: is it a word?"
                        : "New sounds: " + String.join(", ", soundsOf(fresh)) + ". Make some words!");
            });
            return page;
        }

        private TextView chip(final String w) {
            TextView c = Ui.text(a, (pic(w).isEmpty() ? "" : pic(w) + " ") + w, 18, Ui.INK, true);
            c.setBackground(Ui.round(0xFFFFF59D, Ui.dp(a, 14)));
            c.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
            Ui.click(c, () -> a.speaker.say(w));
            return c;
        }

        private void counts() {
            int need = need(level);
            String s = "⭐ Words found: " + got.size() + " of " + targets.size();
            if (level + 1 < SETS.length && got.size() < need && a.grade() < 2) s += "  ·  find " + need + " to open level " + (level + 2);
            count.setText(s);
        }

        private void add(String g) {
            if (line.size() >= MAX) {
                a.speaker.say("That is long! Tap check, or undo.");
                return;
            }
            line.add(g);
            a.speaker.say(snd(g));
            render(0);
        }

        private void undo() {
            if (line.isEmpty()) return;
            line.remove(line.size() - 1);
            render(0);
        }

        private void clear() {
            line.clear();
            render(0);
        }

        private void render(int bg) {
            slots.removeAllViews();
            int n = Math.max(3, line.size());
            for (int i = 0; i < n; i++) {
                boolean has = i < line.size();
                TextView t = Ui.text(a, has ? line.get(i) : "", 32, Ui.INK, true);
                t.setBackground(Ui.round(has ? (bg != 0 ? bg : 0xFFE3F2FD) : 0xFFF5F5F5, Ui.dp(a, 12)));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 56), Ui.dp(a, 62));
                lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
                slots.addView(t, lp);
            }
        }

        private String word() {
            return String.join("", line);
        }

        private void blend() {
            if (line.isEmpty()) {
                a.speaker.say("Tap some sounds first.");
                return;
            }
            List<String> lines = soundsOf(word());
            lines.add(word());
            a.speaker.sayLines(lines, "en", 300);
        }

        private void check() {
            final String w = word();
            if (w.length() < 2) {
                a.speaker.say("Add more sounds.");
                return;
            }
            List<String> lines = soundsOf(w);
            if (targets.contains(w) || known(w)) {
                if (got.contains(w)) {
                    lines.add(w + ". You found " + w + " already! Try a new word.");
                    a.speaker.sayLines(lines, "en", 250);
                    info.setText("You already found “" + w + "”");
                    clear();
                    return;
                }
                got.add(w);
                a.prefs.edit().putString("cvc_found_" + level, String.join(",", got)).apply();
                lines.add(w + "! That is a word!");
                a.speaker.good();
                a.speaker.sayLines(lines, "en", 250);
                info.setText("✅ " + String.join("-", parts(w)) + "  →  " + w);
                String pp = pic(w);
                pic.setText(pp.isEmpty() ? "✅" : pp);
                Ui.popIn(pic, 0);
                TextView c = chip(w);
                foundFlow.addView(c);
                Ui.popIn(c, 0);
                a.addStars(1);
                a.confetti();
                clear();
                counts();
                maybeUnlock();
            } else {
                render(0xFFFFCDD2);
                Ui.shake(slots);
                lines.add(w + "? Hmm, I don't know that word. Change a sound and try again.");
                a.speaker.sayLines(lines, "en", 250);
                info.setText("“" + w + "” isn't a word I know. Change a sound!");
            }
        }

        private void maybeUnlock() {
            if (level + 1 >= SETS.length || got.size() < need(level) || a.prefs.getInt("cvc_build_level", 0) > level) return;
            a.prefs.edit().putInt("cvc_build_level", level + 1).apply();
            if (a.grade() >= 2) return;
            Toast.makeText(a, "🎉 Level " + (level + 2) + " is open: new sounds " + SETS[level + 1], Toast.LENGTH_LONG).show();
        }

        private void hint() {
            List<String> left = new ArrayList<>();
            for (String w : targets) if (!got.contains(w)) left.add(w);
            if (left.isEmpty()) {
                info.setText("🏆 You found every word in this level!");
                a.speaker.say("You found every word in this level!");
                return;
            }
            String w = left.get(a.rnd.nextInt(left.size()));
            String g = parts(w).get(0);
            info.setText("💡 Try a " + w.length() + "-letter word that starts with “" + g + "”");
            a.speaker.say("Try a word that starts with " + snd(g) + ". It has " + w.length() + " letters.");
        }
    }

    // ---- word family wheel: change the first sound, keep the rest ----

    private static final String[] FAMILIES = {"at:b c f h m p r s", "an:c f m p r t v", "ap:c g l m n t", "ag:b r t w", "en:h m p t",
            "et:j n p s v w", "ig:b d f p w", "in:b f p t w", "ip:d h l r s t z", "it:b f h k p s", "og:d f h j l", "op:h m p t",
            "ot:c d h n p r", "ug:b h j m r t", "un:b f r s", "ut:c h n"};

    private static final class Wheel {
        private final MainActivity a;
        private final Set<String> seen = new HashSet<>();
        private final List<TextView> chips = new ArrayList<>();
        private int on;
        private String rime;
        private String[] onsets;
        private TextView onTile, rimeTile, pic, word, info;

        Wheel(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = page(a, "🎡 Word family wheel");
            info = Ui.text(a, "Spin the first sound. The rest stays the same!", 16, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 4));
            page.addView(info);
            LinearLayout row = new LinearLayout(a);
            row.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 4));
            for (int i = 0; i < FAMILIES.length; i++) {
                final int k = i;
                TextView c = Ui.text(a, "-" + FAMILIES[i].substring(0, 2), 18, Ui.INK, true);
                c.setPadding(Ui.dp(a, 14), Ui.dp(a, 6), Ui.dp(a, 14), Ui.dp(a, 6));
                Ui.click(c, () -> setFam(k, true));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
                lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
                row.addView(c, lp);
                chips.add(c);
            }
            HorizontalScrollView hs = new HorizontalScrollView(a);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(row);
            page.addView(hs);

            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 26)));
            pic = Ui.text(a, "", 76, Ui.INK, false);
            card.addView(pic);
            LinearLayout pair = new LinearLayout(a);
            pair.setGravity(Gravity.CENTER);
            onTile = PhonicsCourse.tile(a, "", 0xFFE53935);
            onTile.setGravity(Gravity.CENTER);
            Ui.click(onTile, () -> a.speaker.say(snd(onsets[on])));
            pair.addView(onTile, new LinearLayout.LayoutParams(Ui.dp(a, 78), Ui.dp(a, 88)));
            pair.addView(Ui.text(a, "+", 34, 0xFF90A4AE, true), new LinearLayout.LayoutParams(Ui.dp(a, 34), Ui.WRAP));
            rimeTile = PhonicsCourse.tile(a, "", 0xFF1E88E5);
            rimeTile.setGravity(Gravity.CENTER);
            Ui.click(rimeTile, () -> a.speaker.say(rimeSay(rime)));
            pair.addView(rimeTile, new LinearLayout.LayoutParams(Ui.dp(a, 110), Ui.dp(a, 88)));
            card.addView(pair);
            word = Ui.text(a, "", 40, Ui.INK, true);
            Ui.click(word, this::speak);
            card.addView(word);
            page.addView(card, margins(a, Ui.MATCH, 0, 1, 14, 8, 14, 8));

            LinearLayout nav = new LinearLayout(a);
            nav.setGravity(Gravity.CENTER);
            TextView prev = Ui.circleButton(a, "◀", 26, () -> spin(-1));
            TextView hear = Ui.circleButton(a, "🔊", 26, this::speak);
            TextView next = Ui.circleButton(a, "▶", 26, () -> spin(1));
            prev.setContentDescription("Previous first sound");
            next.setContentDescription("Next first sound");
            for (TextView b : new TextView[]{prev, hear, next}) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 66), Ui.dp(a, 66));
                lp.setMargins(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
                nav.addView(b, lp);
            }
            page.addView(nav);
            TextView all = Ui.button(a, "▶ Read the whole family", 0xFFFFD54F, Ui.INK, this::readAll);
            page.addView(all, margins(a, Ui.MATCH, Ui.WRAP, 0, 20, 10, 20, 14));
            page.post(() -> setFam(0, false));
            return page;
        }

        private void setFam(int i, boolean speak) {
            String[] f = FAMILIES[i].split(":");
            rime = f[0];
            onsets = f[1].split(" ");
            on = 0;
            seen.clear();
            for (int k = 0; k < chips.size(); k++)
                chips.get(k).setBackground(Ui.round(k == i ? 0xFFFFD54F : Color.WHITE, Ui.dp(a, 14)));
            rimeTile.setText(rime);
            Ui.popIn(rimeTile, 0);
            show();
            if (speak) a.speaker.say("The " + rimeSay(rime) + " family. " + rimeSay(rime) + ".");
            else a.later(300, this::speak);
        }

        private void spin(int d) {
            on = (on + d + onsets.length) % onsets.length;
            onTile.animate().cancel();
            onTile.animate().rotationX(90).setDuration(140).withEndAction(() -> {
                onTile.setRotationX(-90);
                show();
                onTile.animate().rotationX(0).setDuration(160).start();
                speak();
            }).start();
        }

        private void show() {
            String w = onsets[on] + rime;
            onTile.setText(onsets[on]);
            pic.setText(pic(w).isEmpty() ? " " : pic(w));
            word.setText(w);
            seen.add(w);
            info.setText("-" + rime + " family  ·  " + seen.size() + " of " + onsets.length + " words read");
            if (seen.size() == onsets.length && !a.prefs.getBoolean("cvc_fam_" + rime, false)) {
                a.prefs.edit().putBoolean("cvc_fam_" + rime, true).apply();
                a.addStars(1);
                a.confetti();
                info.setText("⭐ You read every -" + rime + " word!");
            }
        }

        private void speak() {
            String w = onsets[on] + rime;
            List<String> lines = new ArrayList<>();
            lines.add(snd(onsets[on]));
            lines.add(rimeSay(rime));
            lines.add(w);
            a.speaker.sayLines(lines, "en", 350);
        }

        private void readAll() {
            List<String> lines = new ArrayList<>();
            for (String o : onsets) lines.add(o + rime);
            for (String o : onsets) seen.add(o + rime);
            show();
            a.speaker.sayLines(lines, "en", 500);
        }
    }

    // ---- short-vowel stories: tap any word to hear it sounded out ----

    /** picture | title | text. Each story leans on one short vowel. */
    private static final String[][] STORIES = {
            {"🐱", "Sam and the Cat", "Sam has a cat. The cat is fat. The fat cat sat on a map. Tap, tap, tap! It is Dad. "
                    + "Dad has a hat and a bag. The cat ran to the bag. The cat had a nap in the bag!"},
            {"🐔", "Ten Red Hens", "Ten red hens sat in a pen. The hens got wet. Meg had a net and a bed. "
                    + "Meg set the ten hens on the bed. The hens slept. Yes! Ten red hens and ten eggs!"},
            {"🐷", "Pip Can Dig", "Pip is a big pig. Pip can dig. Dig, dig, dig! Pip digs a pit. In the pit is a tin. "
                    + "In the tin is a fig. Pip did a jig!"},
            {"🦊", "Fox on a Log", "A fox sat on a log. A dog got on the log. The log can rock. Rock, rock, rock! Plop! "
                    + "The fox and the dog drop in the pond. It is not hot. The fox and the dog hop on top of the log."},
            {"🐛", "Bug in the Sun", "A bug sat in the sun. The bug had fun. Up, up, up! The bug got in a cup. A pup ran up. "
                    + "Hush, pup! The bug hid in the rug. The bug is snug in the rug."}};

    private static Runnable stories(final MainActivity a) {
        String[] labels = new String[STORIES.length];
        Runnable[] go = new Runnable[STORIES.length];
        for (int i = 0; i < STORIES.length; i++) {
            final int s = i;
            labels[i] = STORIES[i][0] + "  " + STORIES[i][1];
            go[i] = () -> a.show(new Story(a, s).make(), false, COLOR, MainActivity.LEARN);
        }
        return HomeScreen.menu(a, "📚 Short-vowel stories", COLOR, labels, go);
    }

    private static final class Story {
        private final MainActivity a;
        private final int s;
        private final List<String> raws = new ArrayList<>(), cleans = new ArrayList<>();
        private final List<Integer> starts = new ArrayList<>();
        private final List<TextView> chips = new ArrayList<>();
        private String speaking;
        private int run;
        private TextView info;

        Story(MainActivity a, int s) {
            this.a = a;
            this.s = s;
        }

        View make() {
            LinearLayout page = page(a, STORIES[s][0] + " " + STORIES[s][1]);
            info = Ui.text(a, "Tap a word to sound it out. Red words are tricky words.", 16, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
            page.addView(info);
            FlowLayout flow = new FlowLayout(a);
            int p = Ui.dp(a, 16);
            flow.setPadding(p, p, p, p);
            flow.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 24)));
            TextView big = Ui.text(a, STORIES[s][0], 64, Ui.INK, false);
            StringBuilder sb = new StringBuilder();
            for (String raw : STORIES[s][2].split(" ")) {
                final String clean = raw.replaceAll("[^A-Za-z]", "");
                final int i = chips.size();
                starts.add(sb.length());
                sb.append(raw).append(' ');
                raws.add(raw);
                cleans.add(clean);
                TextView t = Ui.text(a, raw, 30, TRICKY.contains(clean.toLowerCase()) ? 0xFFE53935 : Ui.INK, true);
                t.setPadding(Ui.dp(a, 5), Ui.dp(a, 2), Ui.dp(a, 5), Ui.dp(a, 2));
                Ui.click(t, () -> tap(i));
                chips.add(t);
                flow.addView(t);
            }
            final String text = sb.toString().trim();
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(big);
            box.addView(flow);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, margins(a, Ui.MATCH, 0, 1, 14, 8, 14, 8));
            TextView read = Ui.button(a, "▶ Read it to me", 0xFFFFD54F, Ui.INK, () -> readAll(text));
            page.addView(read, margins(a, Ui.MATCH, Ui.WRAP, 0, 20, 0, 20, 14));
            a.speaker.track = new Speaker.Track() {
                @Override
                public void range(String id, int start, int end) {
                    if (!id.equals(speaking)) return;
                    int k = 0;
                    for (int i = 0; i < starts.size(); i++) if (starts.get(i) <= start) k = i;
                    highlight(k);
                }

                @Override
                public void done(String id) {
                    if (!id.equals(speaking)) return;
                    speaking = null;
                    highlight(-1);
                    finished();
                }
            };
            return page;
        }

        private void highlight(int k) {
            for (int j = 0; j < chips.size(); j++) chips.get(j).setBackground(j == k ? Ui.round(0xFFFFF59D, Ui.dp(a, 10)) : null);
        }

        private void readAll(String text) {
            final int r = ++run;
            for (int i = 0; i < chips.size(); i++) chips.get(i).setText(raws.get(i));
            speaking = a.speaker.sayTracked(text);
            if (speaking != null) return;
            // no voice: light the words up at reading speed
            for (int i = 0; i <= chips.size(); i++) {
                final int k = i < chips.size() ? i : -1;
                a.later(i * 450L, () -> {
                    if (r != run) return;
                    highlight(k);
                    if (k < 0) finished();
                });
            }
        }

        private void finished() {
            info.setText("⭐ Well read!");
            if (!a.prefs.getBoolean("cvc_story_" + s, false)) {
                a.prefs.edit().putBoolean("cvc_story_" + s, true).apply();
                a.addStars(1);
            }
        }

        /** Sounds a word out one sound at a time, lighting each part, then says the whole word. */
        private void tap(final int i) {
            final int r = ++run;
            speaking = null;
            a.speaker.stop();
            highlight(-1);
            final String raw = raws.get(i), clean = cleans.get(i), lower = clean.toLowerCase();
            final TextView t = chips.get(i);
            t.setText(raw);
            if (clean.isEmpty()) return;
            if (TRICKY.contains(lower) || PhonicsCourse.split(lower) == null) {
                t.setBackground(Ui.round(0xFFFFCDD2, Ui.dp(a, 10)));
                a.speaker.say(clean);
                info.setText("“" + clean + "” is a tricky word: say it, don't sound it out");
                a.later(1000, () -> {
                    if (r == run) t.setBackground(null);
                });
                return;
            }
            final List<String> ps = parts(lower);
            final int base = raw.indexOf(clean);
            int off = 0;
            for (int k = 0; k < ps.size(); k++) {
                final int from = base + off, to = from + ps.get(k).length();
                final String g = ps.get(k);
                off += g.length();
                a.later(k * 650L, () -> {
                    if (r != run) return;
                    SpannableString sp = new SpannableString(raw);
                    sp.setSpan(new BackgroundColorSpan(0xFFFFE082), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    t.setText(sp);
                    a.speaker.say(snd(g));
                });
            }
            a.later(ps.size() * 650L + 150, () -> {
                if (r != run) return;
                t.setText(raw);
                t.setBackground(Ui.round(0xFFC8E6C9, Ui.dp(a, 10)));
                a.speaker.say(clean);
                info.setText(String.join(" - ", ps) + "  →  " + clean);
            });
            a.later(ps.size() * 650L + 1500, () -> {
                if (r == run) t.setBackground(null);
            });
        }
    }
}
