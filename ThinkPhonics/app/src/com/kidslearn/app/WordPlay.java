package com.kidslearn.app;

import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Word play: quick letter, sound and grammar games. Sound pop (hear a sound, pop the letter), Sound bingo (hear a word
 * sounded out, find it on the board), big & small letters, ABC order, sorting games (vowel or consonant, real or silly
 * word, naming / doing / describing words, one or many), capital letters & end marks, and word endings (-s, -ing, -ed).
 * Also holds the two small engines other screens reuse: {@link Choice} (pick the right answer) and {@link Sort}.
 */
final class WordPlay {
    static final int COLOR = 0xFF00838F;

    private WordPlay() {
    }

    static Runnable open(final MainActivity a) {
        return HomeScreen.menu(a, "🧩 Word play", COLOR,
                new String[]{"🫧  Sound pop  ·  hear it, pop the letter", "🎯  Sound bingo  ·  hear it, find the word",
                        "🔠  Big & small letters  ·  A a", "🔤  ABC order", "🅰️  Vowel or consonant?", "👽  Real or silly word?",
                        "🧩  Naming, doing & describing words", "1️⃣  One or many?", "✏️  Capital letters & full stops",
                        "➕  Add an ending  ·  -s -ing -ed"},
                new Runnable[]{() -> a.show(new SoundPop(a).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new Bingo(a).make(), false, COLOR, MainActivity.QUIZ),
                        PairGame.open(a, "Big & small letters", "en", "en", PairGame.fixed(CASES)),
                        () -> a.show(new Abc(a).make(), false, COLOR, MainActivity.QUIZ),
                        sort(a, "Vowel or consonant?", new String[]{"🅰️ Vowel", "🅱️ Consonant"}, vowelItems(), "Vowels are a, e, i, o, u"),
                        sort(a, "Real or silly word?", new String[]{"✅ Real word", "👽 Silly word"}, realSilly(a), "Sound it out. Is it a real word?"),
                        sort(a, "Naming, doing or describing?", new String[]{"🧸 Naming", "🏃 Doing", "🌈 Describing"}, grammarItems(),
                                "Naming word = a thing · Doing word = an action · Describing word = what it is like"),
                        sort(a, "One or many?", new String[]{"☝️ One", "🖐️ Many"}, pluralItems(), "Many: cats, boxes, men, feet…"),
                        choice(a, "Capitals & full stops", 10, WordPlay::capitalQ),
                        choice(a, "Add an ending", 10, WordPlay::endingQ)},
                new int[]{0, 0, 0, 0, 0, 1, 1, 0, 1, 2});
    }

    // ---- data ----

    private static final String[][] CASES;

    static {
        CASES = new String[26][];
        for (int i = 0; i < 26; i++) CASES[i] = new String[]{String.valueOf((char) ('A' + i)), String.valueOf((char) ('a' + i))};
    }

    private static final String SILLY = "zop vup jeg mip tud lig nup keb wab yot gox pem baz hib vot zid jup fep lom rux";

    private static final String[][] GRAMMAR = {
            {"cat 🐱", "0"}, {"book 📕", "0"}, {"tree 🌳", "0"}, {"ball ⚽", "0"}, {"school 🏫", "0"}, {"mango 🥭", "0"}, {"bus 🚌", "0"},
            {"girl 👧", "0"}, {"run 🏃", "1"}, {"jump 🦘", "1"}, {"eat 🍽️", "1"}, {"sing 🎤", "1"}, {"read 📖", "1"}, {"swim 🏊", "1"},
            {"write ✍️", "1"}, {"clap 👏", "1"}, {"big 🐘", "2"}, {"red 🔴", "2"}, {"happy 😊", "2"}, {"tall 🦒", "2"}, {"soft 🧸", "2"},
            {"hot 🔥", "2"}, {"tiny 🐜", "2"}, {"fast 🐆", "2"}};

    private static final String[][] PLURAL = {{"cat", "cats"}, {"dog", "dogs"}, {"box", "boxes"}, {"bus", "buses"}, {"hen", "hens"},
            {"cup", "cups"}, {"fox", "foxes"}, {"pen", "pens"}, {"ball", "balls"}, {"child", "children"}, {"man", "men"},
            {"foot", "feet"}, {"mouse", "mice"}, {"tooth", "teeth"}, {"leaf", "leaves"}, {"baby", "babies"}};

    private static final String[] SENTENCES = {"The dog ran to the gate.", "I like sweet mangoes.", "Ravi has a red ball.",
            "We went to the park.", "Sita can swim fast.", "Is it raining today?", "Where is my school bag?", "My cat sleeps on the mat.",
            "Can you hop on one leg?", "Meena and I play chess.", "What a big elephant!", "Today is Monday."};
    private static final String[] NAMES = {"Ravi", "Sita", "Meena", "Monday"};

    /** verb, the rest of the sentence, picture. Regular verbs only (jump → jumps, jumping, jumped). */
    private static final String[][] VERBS = {{"jump", "over the log", "🦘"}, {"play", "with my friend", "⚽"}, {"kick", "the ball", "🥅"},
            {"help", "my mother", "🤝"}, {"walk", "to school", "🚶"}, {"cook", "rice", "🍚"}, {"paint", "a picture", "🎨"},
            {"look", "at the stars", "🌟"}, {"climb", "the tree", "🌳"}, {"pull", "the rope", "🪢"}, {"clean", "my room", "🧹"},
            {"plant", "a seed", "🌱"}};

    private static List<String[]> vowelItems() {
        List<String[]> out = new ArrayList<>();
        for (char c = 'a'; c <= 'z'; c++) {
            String l = String.valueOf(c);
            out.add(new String[]{l, l + ". " + CvcGames.snd(l), "aeiou".indexOf(c) >= 0 ? "0" : "1"});
        }
        // vowels are only 5 of 26: add them twice so they come up often enough
        for (String v : new String[]{"a", "e", "i", "o", "u"}) out.add(new String[]{v, v + ". " + CvcGames.snd(v), "0"});
        return out;
    }

    private static String soundOut(String w) {
        StringBuilder sb = new StringBuilder();
        for (String g : CvcGames.parts(w)) sb.append(CvcGames.snd(g)).append(", ");
        return sb.append(w).append(".").toString();
    }

    private static List<String[]> realSilly(MainActivity a) {
        List<String[]> out = new ArrayList<>();
        for (String[] w : CvcGames.picWords(a)) out.add(new String[]{w[0], soundOut(w[0]), "0"});
        Collections.shuffle(out, a.rnd);
        out = new ArrayList<>(out.subList(0, 20));
        for (String s : SILLY.split(" ")) out.add(new String[]{s, soundOut(s), "1"});
        return out;
    }

    private static List<String[]> grammarItems() {
        List<String[]> out = new ArrayList<>();
        for (String[] g : GRAMMAR) out.add(new String[]{g[0], g[0].substring(0, g[0].indexOf(' ')), g[1]});
        return out;
    }

    private static List<String[]> pluralItems() {
        List<String[]> out = new ArrayList<>();
        for (String[] p : PLURAL) {
            out.add(new String[]{p[0], p[0], "0"});
            out.add(new String[]{p[1], p[1], "1"});
        }
        return out;
    }

    private static Q capitalQ(Random rnd, int n) {
        String s = SENTENCES[rnd.nextInt(SENTENCES.length)];
        char end = s.charAt(s.length() - 1);
        String body = s.substring(0, s.length() - 1);
        List<String> wrong = new ArrayList<>();
        wrong.add(Character.toLowerCase(s.charAt(0)) + s.substring(1));
        wrong.add(body);
        wrong.add(body + (end == '?' ? "." : "?"));
        if (s.contains(" I ")) wrong.add(s.replace(" I ", " i "));
        for (String name : NAMES) if (s.contains(name)) wrong.add(s.replace(name, name.toLowerCase()));
        Collections.shuffle(wrong, rnd);
        Q q = new Q();
        q.prompt = "Which one is written correctly?";
        q.say = "Which sentence is written correctly?";
        q.answer = s;
        q.options = new String[]{s, wrong.get(0), wrong.get(1)};
        q.why = "It starts with a capital letter and ends with " + (end == '?' ? "a question mark." : end == '!' ? "an exclamation mark." : "a full stop.")
                + (s.contains(" I ") ? " And I is always a capital." : "");
        return q;
    }

    private static Q endingQ(Random rnd, int n) {
        String[] v = VERBS[rnd.nextInt(VERBS.length)];
        int t = rnd.nextInt(3);
        String[] start = {"Yesterday I", "Now I am", "Every day she"};
        String[] form = {v[0] + "ed", v[0] + "ing", v[0] + "s"};
        Q q = new Q();
        q.visual = v[2];
        q.prompt = start[t] + " ____ " + v[1] + ".";
        q.say = start[t] + ", blank, " + v[1] + ".";
        q.answer = form[t];
        q.options = form.clone();
        q.why = start[t] + " " + form[t] + " " + v[1] + ".";
        return q;
    }

    // ---- engine: pick the right answer ----

    static final class Q {
        String prompt, visual, say, answer, why;
        String[] options;
    }

    interface Maker {
        Q make(Random rnd, int n);
    }

    static Runnable choice(final MainActivity a, final String title, final int rounds, final Maker maker) {
        return () -> a.show(new Choice(a, title, COLOR, rounds, maker).make(), false, COLOR, MainActivity.QUIZ);
    }

    static final class Choice {
        private final MainActivity a;
        private final String title;
        private final int color, rounds;
        private final Maker maker;
        /** Run once when the last question is answered, before the result screen (e.g. to mark a daily practice done). */
        Runnable onFinish;
        private int n, won;
        private boolean first, locked;
        private Q q;
        private TextView prog, visual, prompt;
        private LinearLayout opts;

        Choice(MainActivity a, String title, int color, int rounds, Maker maker) {
            this.a = a;
            this.title = title;
            this.color = color;
            this.rounds = rounds;
            this.maker = maker;
        }

        View make() {
            LinearLayout page = page(a, title, color);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 14);
            box.setPadding(p, 0, p, p);
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 24)));
            card.setPadding(p, p, p, p);
            visual = Ui.text(a, "", 64, Ui.INK, false);
            card.addView(visual);
            prompt = Ui.text(a, "", 24, Ui.INK, true);
            Ui.click(prompt, this::say);
            card.addView(prompt);
            TextView hear = Ui.text(a, "🔊 hear it", 15, 0xFF78909C, false);
            Ui.click(hear, this::say);
            card.addView(hear);
            box.addView(card);
            opts = new LinearLayout(a);
            opts.setOrientation(LinearLayout.VERTICAL);
            box.addView(opts);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void say() {
            if (q != null) a.speaker.say(q.say != null ? q.say : q.prompt);
        }

        private void next() {
            if (n >= rounds) {
                if (onFinish != null) onFinish.run();
                QuizScreen.result(a, title, won, rounds, color, () -> a.show(new Choice(a, title, color, rounds, maker).make(), false, color, MainActivity.QUIZ));
                return;
            }
            q = maker.make(a.rnd, n);
            first = true;
            locked = false;
            prog.setText(title + "  ·  " + (n + 1) + " of " + rounds);
            visual.setText(q.visual == null ? "" : q.visual);
            // a single picture is big; rows of pictures (arrays, ten-frames, piles) shrink to fit the width
            int longest = 1;
            if (q.visual != null) for (String line : q.visual.split("\n")) longest = Math.max(longest, emojiCount(line));
            visual.setTextSize(longest <= 2 ? 64 : Math.max(20, Math.min(44, 220 / longest)));
            visual.setVisibility(q.visual == null ? View.GONE : View.VISIBLE);
            prompt.setText(q.prompt);
            opts.removeAllViews();
            List<String> list = new ArrayList<>(Arrays.asList(q.options));
            Collections.shuffle(list, a.rnd);
            for (final String o : list) {
                final TextView b = Ui.button(a, o, Color.WHITE, Ui.INK, () -> {
                });
                b.setTextSize(o.length() > 22 ? 19 : 22);
                b.setOnClickListener(v -> pick(b, o));
                LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
                lp.topMargin = Ui.dp(a, 12);
                opts.addView(b, lp);
            }
            say();
        }

        private void pick(TextView b, String o) {
            if (locked) return;
            Ui.bounce(b);
            if (o.equals(q.answer)) {
                locked = true;
                b.setBackground(Ui.tile(a, 0xFF66BB6A, 22));
                a.speaker.good();
                a.speaker.say(QuizScreen.PRAISE[a.rnd.nextInt(QuizScreen.PRAISE.length)] + (q.why != null ? " " + q.why : ""));
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(q.why != null && q.why.length() > 40 ? 3200 : 1800, this::next);
            } else {
                first = false;
                b.setBackground(Ui.tile(a, 0xFFEF9A9A, 22));
                Ui.shake(b);
                a.speaker.bad();
            }
        }
    }

    // ---- engine: sort each item into the right box ----

    static Runnable sort(final MainActivity a, final String title, final String[] bins, final List<String[]> items, final String hint) {
        return () -> a.show(new Sort(a, title, COLOR, bins, items, hint).make(), false, COLOR, MainActivity.QUIZ);
    }

    /** items: {shown, spoken, bin index}. */
    static final class Sort {
        private static final int ROUNDS = 10;
        private static final int[] BIN_COLORS = {0xFF1E88E5, 0xFF8E24AA, 0xFF43A047};
        private final MainActivity a;
        private final String title, hint;
        private final int color;
        private final String[] bins;
        private final List<String[]> pool;
        private int n, won;
        private boolean first, locked;
        private String[] item;
        private TextView prog, shown;

        Sort(MainActivity a, String title, int color, String[] bins, List<String[]> items, String hint) {
            this.a = a;
            this.title = title;
            this.color = color;
            this.bins = bins;
            this.hint = hint;
            this.pool = new ArrayList<>(items);
            Collections.shuffle(pool, a.rnd);
        }

        View make() {
            LinearLayout page = page(a, title, color);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 26)));
            shown = Ui.text(a, "", 56, Ui.INK, true);
            Ui.click(shown, this::say);
            card.addView(shown);
            card.addView(Ui.text(a, "🔊 tap to hear", 15, 0xFF78909C, false));
            LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, 0, 1);
            clp.setMargins(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 8));
            page.addView(card, clp);
            TextView h = Ui.text(a, hint, 15, Color.WHITE, false);
            h.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 6));
            page.addView(h);
            LinearLayout row = new LinearLayout(a);
            row.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 14));
            for (int i = 0; i < bins.length; i++) {
                final int k = i;
                final TextView b = Ui.text(a, bins[i].replace(" ", "\n"), bins.length > 2 ? 17 : 20, Color.WHITE, true);
                b.setBackground(Ui.tile(a, BIN_COLORS[i % BIN_COLORS.length], 20));
                b.setPadding(Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 20));
                b.setOnClickListener(v -> pick(b, k));
                row.addView(b, Ui.lp(a, 0, Ui.WRAP, 1, 4));
            }
            page.addView(row);
            page.post(this::next);
            return page;
        }

        private void say() {
            if (item != null) a.speaker.say(item[1]);
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, title, won, ROUNDS, color,
                        () -> a.show(new Sort(a, title, color, bins, pool, hint).make(), false, color, MainActivity.QUIZ));
                return;
            }
            item = pool.get(n % pool.size());
            first = true;
            locked = false;
            shown.setText(item[0]);
            shown.setTextSize(item[0].length() > 8 ? 40 : 56);
            shown.setTextColor(Ui.INK);
            Ui.popIn(shown, 0);
            prog.setText("Tap the right box  ·  " + (n + 1) + " of " + ROUNDS);
            say();
        }

        private void pick(TextView b, int k) {
            Ui.bounce(b);
            if (locked || item == null) return;
            if (String.valueOf(k).equals(item[2])) {
                locked = true;
                shown.setTextColor(0xFF2E7D32);
                a.speaker.good();
                a.speaker.say(QuizScreen.PRAISE[a.rnd.nextInt(QuizScreen.PRAISE.length)]);
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(1300, this::next);
            } else {
                first = false;
                Ui.shake(shown);
                a.speaker.bad();
                a.speaker.say("Try the other box.");
            }
        }
    }

    // ---- sound pop: hear a letter sound, pop the balloon with that letter ----

    private static final String ORDER = "satpinmdgockeurhbflj vwxyz".replace(" ", "");

    private static final class SoundPop {
        private static final int ROUNDS = 10;
        private final MainActivity a;
        private int n, won;
        private boolean first, locked;
        private String target;
        private TextView prog;
        private CvcGames.Sky sky;

        SoundPop(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = page(a, "🫧 Sound pop", COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            TextView ear = Ui.circleButton(a, "👂", 32, this::say);
            ear.setContentDescription("Hear the sound again");
            LinearLayout top = new LinearLayout(a);
            top.setGravity(Gravity.CENTER);
            top.addView(ear, new LinearLayout.LayoutParams(Ui.dp(a, 70), Ui.dp(a, 70)));
            TextView t = Ui.text(a, "Pop the letter that makes this sound", 17, Color.WHITE, true);
            t.setPadding(Ui.dp(a, 10), 0, 0, 0);
            top.addView(t, Ui.lp(0, Ui.WRAP, 1));
            top.setPadding(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), 0);
            page.addView(top);
            sky = new CvcGames.Sky(a);
            sky.cb = this::pop;
            page.addView(sky, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void say() {
            if (target != null) a.speaker.say(CvcGames.snd(target) + ". " + CvcGames.snd(target) + ".");
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "Sound pop", won, ROUNDS, COLOR, () -> a.show(new SoundPop(a).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            String pool = a.grade() == 0 ? ORDER.substring(0, 12) : ORDER;
            List<String> all = new ArrayList<>();
            for (char c : pool.toCharArray()) all.add(String.valueOf(c));
            Collections.shuffle(all, a.rnd);
            target = all.get(0);
            List<String> letters = new ArrayList<>();
            for (String l : all) {
                // c and k make the same sound: never show both
                if (letters.size() == 4) break;
                boolean twin = (l.equals("c") || l.equals("k")) && (letters.contains("c") || letters.contains("k"));
                if (!twin) letters.add(l);
            }
            Collections.shuffle(letters, a.rnd);
            first = true;
            locked = false;
            sky.set(letters);
            prog.setText("Sound " + (n + 1) + " of " + ROUNDS);
            say();
        }

        private boolean pop(String l) {
            if (locked) return false;
            if (l.equals(target)) {
                locked = true;
                a.speaker.good();
                a.speaker.say(l + " says " + CvcGames.snd(l) + "!");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(1600, this::next);
                return true;
            }
            first = false;
            a.speaker.say("That one says " + CvcGames.snd(l) + ". Listen: " + CvcGames.snd(target) + ".");
            return false;
        }
    }

    // ---- sound bingo: hear a word sounded out, find it on the board ----

    private static final class Bingo {
        private static final int[][] LINES = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};
        private final MainActivity a;
        private final List<String[]> board = new ArrayList<>();
        private final List<Integer> calls = new ArrayList<>();
        private final boolean[] marked = new boolean[9];
        private final TextView[] cells = new TextView[9];
        private int call, won, made;
        private boolean first, done;
        private TextView info;

        Bingo(MainActivity a) {
            this.a = a;
            List<String[]> words = CvcGames.picWords(a);
            board.addAll(words.subList(0, 9));
            for (int i = 0; i < 9; i++) calls.add(i);
            Collections.shuffle(calls, a.rnd);
        }

        View make() {
            LinearLayout page = page(a, "🎯 Sound bingo", COLOR);
            info = Ui.text(a, "Listen to the sounds. Find the word. Get 3 in a row!", 17, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(info);
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            for (int r = 0; r < 3; r++) {
                LinearLayout row = new LinearLayout(a);
                for (int c = 0; c < 3; c++) {
                    final int i = r * 3 + c;
                    TextView t = Ui.text(a, board.get(i)[0], 34, Ui.INK, true);
                    t.setBackground(Ui.tile(a, Color.WHITE, 18));
                    t.setOnClickListener(v -> tap(i));
                    cells[i] = t;
                    row.addView(t, Ui.lp(a, 0, Ui.MATCH, 1, 5));
                }
                grid.addView(row, Ui.lp(Ui.MATCH, 0, 1));
            }
            LinearLayout.LayoutParams glp = Ui.lp(Ui.MATCH, 0, 1);
            glp.setMargins(Ui.dp(a, 10), 0, Ui.dp(a, 10), Ui.dp(a, 6));
            page.addView(grid, glp);
            LinearLayout tools = new LinearLayout(a);
            tools.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 14));
            tools.addView(PhonicsCourse.tool(a, "🔊 Again", this::say), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            tools.addView(PhonicsCourse.tool(a, "💡 Say the word", () -> {
                first = false;
                a.speaker.say(board.get(calls.get(call))[0]);
            }), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            page.addView(tools);
            page.post(() -> {
                first = true;
                say();
            });
            return page;
        }

        private void say() {
            if (done || call >= calls.size()) return;
            String w = board.get(calls.get(call))[0];
            List<String> lines = new ArrayList<>();
            for (String g : CvcGames.parts(w)) lines.add(CvcGames.snd(g));
            a.speaker.sayLines(lines, "en", 380);
        }

        private void tap(int i) {
            if (done || marked[i]) return;
            Ui.bounce(cells[i]);
            int want = calls.get(call);
            if (i != want) {
                first = false;
                Ui.shake(cells[i]);
                a.speaker.say("That is " + board.get(i)[0] + ". Listen again.");
                a.later(1500, this::say);
                return;
            }
            marked[i] = true;
            made++;
            if (first) {
                won++;
                a.addStars(1);
            }
            cells[i].setText(board.get(i)[1] + "\n" + board.get(i)[0]);
            cells[i].setTextSize(24);
            cells[i].setBackground(Ui.tile(a, 0xFFA5D6A7, 18));
            a.speaker.good();
            a.speaker.say(board.get(i)[0] + "!");
            for (int[] line : LINES) {
                if (marked[line[0]] && marked[line[1]] && marked[line[2]]) {
                    done = true;
                    for (int k : line) cells[k].setBackground(Ui.tile(a, 0xFFFFD54F, 18));
                    info.setText("🎉 BINGO!");
                    a.confetti();
                    a.later(900, () -> a.speaker.say("Bingo!"));
                    a.later(2600, () -> QuizScreen.result(a, "Sound bingo", won, made, COLOR,
                            () -> a.show(new Bingo(a).make(), false, COLOR, MainActivity.QUIZ)));
                    return;
                }
            }
            call++;
            first = true;
            a.later(1300, this::say);
        }
    }

    // ---- ABC order: tap the letters (or words) in alphabet order ----

    private static final String[] ABC_WORDS = {"ant", "bat", "cat", "dog", "egg", "fox", "goat", "hat", "ink", "jam", "kite", "lion",
            "mango", "nest", "owl", "pig", "queen", "rat", "sun", "tree", "umbrella", "van", "web", "yak", "zebra"};

    private static final class Abc {
        private static final int ROUNDS = 8;
        private final MainActivity a;
        private final boolean words;
        private int n, won, at;
        private boolean first;
        private List<String> order;
        private LinearLayout slots;
        private FlowLayout tray;
        private TextView prog;

        Abc(MainActivity a) {
            this.a = a;
            this.words = a.grade() >= 2;
        }

        View make() {
            LinearLayout page = page(a, words ? "🔤 ABC order · words" : "🔤 ABC order", COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            page.addView(Ui.text(a, words ? "Tap the words in ABC order (look at the first letter)" : "Tap the letters in ABC order", 17, Color.WHITE, true));
            slots = new LinearLayout(a);
            slots.setOrientation(LinearLayout.VERTICAL);
            slots.setGravity(Gravity.CENTER_HORIZONTAL);
            slots.setBackground(Ui.round(0x33FFFFFF, Ui.dp(a, 20)));
            slots.setPadding(Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
            LinearLayout.LayoutParams slp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            slp.setMargins(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
            page.addView(slots, slp);
            tray = new FlowLayout(a);
            tray.setPadding(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 8));
            ScrollView sv = new ScrollView(a);
            sv.addView(tray);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "ABC order", won, ROUNDS, COLOR, () -> a.show(new Abc(a).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            List<String> pool = new ArrayList<>();
            if (words) pool.addAll(Arrays.asList(ABC_WORDS));
            else for (char c = 'a'; c <= 'z'; c++) pool.add(String.valueOf(c));
            int count = words ? 4 : a.grade() == 0 ? 4 : 5;
            if (!words && a.grade() == 0) {
                // little ones: a short run of neighbours, like d e f g
                int s = a.rnd.nextInt(26 - count);
                pool = new ArrayList<>(pool.subList(s, s + count));
            } else {
                Collections.shuffle(pool, a.rnd);
                pool = new ArrayList<>(pool.subList(0, count));
            }
            order = new ArrayList<>(pool);
            Collections.sort(order);
            at = 0;
            first = true;
            slots.removeAllViews();
            slots.addView(Ui.text(a, "…", 26, Color.WHITE, true));
            // room for every answer from the start, so the tiles below never jump while the child taps
            slots.setMinimumHeight(Ui.dp(a, (words ? 36 : 44) * count + 20));
            tray.removeAllViews();
            Collections.shuffle(pool, a.rnd);
            for (int i = 0; i < pool.size(); i++) {
                final String s = pool.get(i);
                final TextView t = Ui.text(a, s, words ? 28 : 40, Color.WHITE, true);
                t.setBackground(Ui.tile(a, Data.BRIGHT[(i + n) % Data.BRIGHT.length], 16));
                t.setPadding(Ui.dp(a, 18), Ui.dp(a, 6), Ui.dp(a, 18), Ui.dp(a, 12));
                t.setMinWidth(Ui.dp(a, 64));
                t.setOnClickListener(v -> tap(t, s));
                tray.addView(t);
            }
            prog.setText("Round " + (n + 1) + " of " + ROUNDS);
            a.speaker.say(words ? "Put the words in ABC order." : "Put the letters in ABC order.");
        }

        private void tap(TextView t, String s) {
            Ui.bounce(t);
            if (at >= order.size()) return;
            if (!s.equals(order.get(at))) {
                first = false;
                Ui.shake(t);
                a.speaker.bad();
                a.speaker.say("Not yet. Which comes first?");
                return;
            }
            if (at == 0) slots.removeAllViews();
            at++;
            t.setVisibility(View.GONE);
            TextView done = Ui.text(a, at + ".  " + s, words ? 24 : 30, Color.WHITE, true);
            slots.addView(done);
            Ui.popIn(done, 0);
            a.speaker.say(s);
            if (at == order.size()) {
                a.speaker.good();
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(900, () -> a.speaker.say(String.join(", ", order)));
                a.later(2600, this::next);
            }
        }
    }

    /** Rough count of the pictures or letters in a line (emoji with joiners count once). */
    static int emojiCount(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == 0x200D || cp == 0xFE0F || (cp >= 0x1F3FB && cp <= 0x1F3FF)) continue;
            n++;
        }
        return n;
    }

    static LinearLayout page(MainActivity a, String title, int color) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(color);
        page.addView(Ui.topBar(a, title));
        return page;
    }
}
