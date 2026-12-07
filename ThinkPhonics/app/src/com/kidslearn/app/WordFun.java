package com.kidslearn.app;

import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Word fun: vocabulary games on the word bank (pictures, Kannada, Hindi) and the offline dictionary.
 * Meaning quiz, Balloon word (guess the letters), Unscramble and Odd one out.
 */
final class WordFun {
    static final int COLOR = 0xFFAD1457;

    private WordFun() {
    }

    static Runnable menu(final MainActivity a) {
        return HomeScreen.menu(a, "🎈 Word fun", COLOR,
                new String[]{"🎯  Meaning quiz", "🎈  Balloon word", "🔀  Unscramble", "🧺  Odd one out"},
                new Runnable[]{() -> new MeaningQuiz(a).start(), () -> new Balloon(a).start(), () -> new Unscramble(a).start(),
                        () -> new OddOne(a).start()});
    }

    /** Word-bank words with a picture, short enough for the child's class. */
    static List<WordsData.Word> words(MainActivity a, int maxLen) {
        List<WordsData.Word> out = new ArrayList<>();
        for (WordsData.Word w : WordsData.bank(a))
            if (!w.pic.isEmpty() && w.en.matches("[a-z]{3," + maxLen + "}")) out.add(w);
        return out;
    }

    static int maxLen(MainActivity a) {
        int g = a.grade();
        return g <= 0 ? 4 : g == 1 ? 5 : g == 2 ? 6 : g <= 3 ? 7 : 9;
    }

    static TextView option(MainActivity a, String s, float sp) {
        TextView t = Ui.text(a, s, sp, Ui.INK, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 18)));
        int p = Ui.dp(a, 10);
        t.setPadding(p, p, p, p);
        return t;
    }

    // ---- Meaning quiz: read the meaning, pick the word ----

    static final class MeaningQuiz extends MemoryGames.Game {
        private List<WordsData.Word> pool;
        private boolean locked;

        MeaningQuiz(MainActivity a) {
            super(a, "meaningquiz", "🎯 Meaning quiz", Dictionary.COLOR);
        }

        @Override
        void setup() {
            lives = 3;
            score = 0;
            pool = Dictionary.kidWords(a);
        }

        @Override
        void round() {
            if (pool.size() < 4) {
                over("No words yet");
                return;
            }
            WordsData.Word ans = null;
            Dictionary.Sense sense = null;
            for (int tries = 0; tries < 30 && sense == null; tries++) {
                ans = pool.get(rnd.nextInt(pool.size()));
                Dictionary.Sense s = Dictionary.mainSense(ans.en, Dictionary.senses(Dictionary.line(a, ans.en)));
                if (s != null && s.meaning.length() < 160) sense = s;
            }
            if (sense == null) {
                over("You got " + score + "!");
                return;
            }
            locked = false;
            final WordsData.Word answer = ans;
            List<WordsData.Word> opts = new ArrayList<>();
            opts.add(answer);
            while (opts.size() < 4) {
                WordsData.Word o = pool.get(rnd.nextInt(pool.size()));
                boolean dup = false;
                for (WordsData.Word x : opts) dup |= x.en.equals(o.en);
                if (!dup) opts.add(o);
            }
            Collections.shuffle(opts, rnd);
            status.setText("Which word means this?  " + hearts());
            LinearLayout col = column();
            TextView m = Ui.text(a, Dictionary.capital(sense.meaning.replaceAll("(?i)\\b" + answer.en + "\\b", "___")) + ".", 21, Ui.INK, false);
            m.setBackground(Ui.round(0xFFFFF8E1, Ui.dp(a, 18)));
            int p = Ui.dp(a, 16);
            m.setPadding(p, p, p, p);
            col.addView(m, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            final String said = sense.meaning;
            Ui.click(m, () -> a.speaker.say(said));
            a.speaker.say(said);
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            grid.setPadding(0, Ui.dp(a, 16), 0, 0);
            for (int r = 0; r < 2; r++) {
                LinearLayout row = new LinearLayout(a);
                for (int c = 0; c < 2; c++) {
                    final WordsData.Word o = opts.get(r * 2 + c);
                    final TextView b = option(a, o.pic + "\n" + o.en, 22);
                    Ui.click(b, () -> {
                        if (locked) return;
                        locked = true;
                        if (o == answer) {
                            a.speaker.good();
                            Ui.bounce(b);
                            b.setBackground(Ui.round(0xFFA5D6A7, Ui.dp(a, 18)));
                            score++;
                            a.speaker.say(answer.en);
                            a.later(1100, this::round);
                        } else {
                            a.speaker.bad();
                            Ui.shake(b);
                            lives--;
                            status.setText("It was " + answer.pic + " " + answer.en + "  " + hearts());
                            a.later(1500, () -> {
                                if (lives <= 0) over("You knew " + score + " words!");
                                else round();
                            });
                        }
                    });
                    row.addView(b, Ui.lp(a, 0, Ui.dp(a, 110), 1, 5));
                }
                grid.addView(row);
            }
            col.addView(grid, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            fill(col);
        }
    }

    // ---- Balloon word: guess the letters before the balloons pop ----

    static final class Balloon extends MemoryGames.Game {
        private WordsData.Word word;
        private final List<Character> tried = new ArrayList<>();
        private int balloons;
        private boolean finished;
        private TextView blanks, sky;
        private LinearLayout keys;

        Balloon(MainActivity a) {
            super(a, "balloon", "🎈 Balloon word", COLOR);
        }

        @Override
        void setup() {
            score = 0;
            lives = 3;
        }

        @Override
        void round() {
            List<WordsData.Word> pool = words(a, maxLen(a));
            word = pool.get(rnd.nextInt(pool.size()));
            tried.clear();
            balloons = 6;
            finished = false;
            LinearLayout col = column();
            sky = Ui.text(a, "", 34, Color.WHITE, false);
            col.addView(sky);
            TextView pic = Ui.text(a, word.pic, 64, Color.WHITE, false);
            Ui.click(pic, () -> a.speaker.say(word.en));
            col.addView(pic);
            TextView hint = Ui.text(a, "Hint: it is in “" + word.cat + "”", 15, 0xEEFFFFFF, false);
            col.addView(hint);
            blanks = Ui.text(a, "", 36, Color.WHITE, true);
            blanks.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));
            col.addView(blanks);
            keys = new LinearLayout(a);
            keys.setOrientation(LinearLayout.VERTICAL);
            col.addView(keys, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            String[] rows = {"abcdefg", "hijklmn", "opqrstu", "vwxyz"};
            for (String r : rows) {
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER);
                for (final char ch : r.toCharArray()) {
                    final TextView k = Ui.text(a, String.valueOf(ch), 22, Ui.INK, true);
                    k.setGravity(Gravity.CENTER);
                    k.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 10)));
                    Ui.click(k, () -> guess(ch, k));
                    row.addView(k, Ui.lp(a, Ui.dp(a, 42), Ui.dp(a, 48), 0, 3));
                }
                keys.addView(row);
            }
            fill(col);
            status.setText("Guess the word!  " + hearts());
            a.speaker.say("Guess the word. Pick a letter.");
            draw();
        }

        private void draw() {
            StringBuilder b = new StringBuilder();
            boolean done = true;
            for (char ch : word.en.toCharArray()) {
                boolean shown = tried.contains(ch);
                done &= shown;
                b.append(shown ? Character.toUpperCase(ch) : '_').append(' ');
            }
            blanks.setText(b.toString().trim());
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < 6; i++) s.append(i < balloons ? "🎈" : "💥");
            sky.setText(s.toString());
            if (done) {
                a.speaker.good();
                score++;
                a.speaker.say("Yes! " + word.en);
                status.setText("You got it! " + word.pic + " " + word.en);
                Ui.bounce(blanks);
                finished = true;
                a.later(1800, this::round);
            }
        }

        private void guess(char ch, TextView k) {
            if (finished || tried.contains(ch) || balloons <= 0) return;
            tried.add(ch);
            if (word.en.indexOf(ch) >= 0) {
                k.setBackground(Ui.round(0xFFA5D6A7, Ui.dp(a, 10)));
                a.speaker.good();
            } else {
                k.setBackground(Ui.round(0xFFEF9A9A, Ui.dp(a, 10)));
                a.speaker.bad();
                balloons--;
                Ui.shake(sky);
                if (balloons <= 0) {
                    finished = true;
                    lives--;
                    for (char c : word.en.toCharArray()) if (!tried.contains(c)) tried.add(c);
                    StringBuilder b = new StringBuilder();
                    for (char c : word.en.toCharArray()) b.append(Character.toUpperCase(c)).append(' ');
                    blanks.setText(b.toString().trim());
                    status.setText("It was " + word.en + "  " + hearts());
                    a.speaker.say("It was " + word.en);
                    a.later(2000, () -> {
                        if (lives <= 0) over("You found " + score + " words!");
                        else round();
                    });
                    return;
                }
            }
            draw();
        }
    }

    // ---- Unscramble: put the letters in order ----

    static final class Unscramble extends MemoryGames.Game {
        private WordsData.Word word;
        private final StringBuilder built = new StringBuilder();
        private final List<TextView> used = new ArrayList<>();
        private TextView answer;

        Unscramble(MainActivity a) {
            super(a, "unscramble", "🔀 Unscramble", 0xFF6A1B9A);
        }

        @Override
        void setup() {
            score = 0;
            lives = 3;
        }

        @Override
        void round() {
            List<WordsData.Word> pool = words(a, maxLen(a));
            word = pool.get(rnd.nextInt(pool.size()));
            built.setLength(0);
            used.clear();
            List<Character> letters = new ArrayList<>();
            for (char c : word.en.toCharArray()) letters.add(c);
            String mixed;
            do {
                Collections.shuffle(letters, rnd);
                StringBuilder b = new StringBuilder();
                for (char c : letters) b.append(c);
                mixed = b.toString();
            } while (mixed.equals(word.en) && word.en.length() > 1);
            LinearLayout col = column();
            TextView pic = Ui.text(a, word.pic, 70, Color.WHITE, false);
            Ui.click(pic, () -> a.speaker.say(word.en));
            col.addView(pic);
            answer = Ui.text(a, "", 34, Color.WHITE, true);
            answer.setBackground(Ui.round(0x33FFFFFF, Ui.dp(a, 16)));
            answer.setMinHeight(Ui.dp(a, 64));
            answer.setGravity(Gravity.CENTER);
            col.addView(answer, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            FlowLayout tiles = new FlowLayout(a);
            tiles.setPadding(0, Ui.dp(a, 18), 0, Ui.dp(a, 10));
            for (final char ch : mixed.toCharArray()) {
                final TextView t = Ui.text(a, String.valueOf(Character.toUpperCase(ch)), 30, Ui.INK, true);
                t.setGravity(Gravity.CENTER);
                t.setBackground(Ui.round(0xFFFFE082, Ui.dp(a, 14)));
                t.setMinWidth(Ui.dp(a, 56));
                t.setMinHeight(Ui.dp(a, 60));
                Ui.click(t, () -> {
                    if (t.getAlpha() < 1f) return;
                    t.setAlpha(0.25f);
                    used.add(t);
                    built.append(ch);
                    answer.setText(built.toString().toUpperCase(Locale.ROOT));
                    if (built.length() == word.en.length()) check();
                });
                tiles.addView(t);
            }
            col.addView(tiles);
            LinearLayout row = new LinearLayout(a);
            row.addView(Ui.button(a, "↩ Undo", Color.WHITE, Ui.INK, () -> {
                if (used.isEmpty()) return;
                used.remove(used.size() - 1).setAlpha(1f);
                built.setLength(built.length() - 1);
                answer.setText(built.toString().toUpperCase(Locale.ROOT));
            }), Ui.lp(a, 0, Ui.WRAP, 1, 4));
            row.addView(Ui.button(a, "🔊 Hear it", Color.WHITE, Ui.INK, () -> a.speaker.say(word.en)), Ui.lp(a, 0, Ui.WRAP, 1, 4));
            col.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            fill(col);
            status.setText("Make the word!  " + hearts());
        }

        private void check() {
            if (built.toString().equals(word.en)) {
                a.speaker.good();
                score++;
                Ui.bounce(answer);
                answer.setBackground(Ui.round(0xFF66BB6A, Ui.dp(a, 16)));
                a.speaker.say(word.en);
                a.later(1300, this::round);
            } else {
                a.speaker.bad();
                Ui.shake(answer);
                lives--;
                status.setText("It was " + word.en.toUpperCase(Locale.ROOT) + "  " + hearts());
                a.later(1600, () -> {
                    if (lives <= 0) over("You made " + score + " words!");
                    else round();
                });
            }
        }
    }

    // ---- Odd one out: three belong together ----

    static final class OddOne extends MemoryGames.Game {
        private boolean locked;

        OddOne(MainActivity a) {
            super(a, "oddone", "🧺 Odd one out", 0xFF00838F);
        }

        /**
         * Clear groups a child can name, built from word-bank words. "@Category" takes the whole category;
         * other entries are single words, so loose categories (roads in Travel, songs in Music) stay out.
         */
        private static final String[][] GROUPS = {
                {"animals", "@Animals", "@Wild animals"},
                {"birds", "bird", "crow", "parrot", "peacock", "hen", "duck", "owl"},
                {"insects", "ant", "bee", "butterfly", "mosquito", "fly"},
                {"fruits", "@Fruits"},
                {"vegetables", "@Vegetables"},
                {"parts of the body", "@Body"},
                {"colours", "@Colours"},
                {"clothes", "shirt", "cap", "shoe", "socks", "saree"},
                {"vehicles", "bus", "car", "train", "aeroplane", "boat", "bicycle", "ship"},
                {"musical instruments", "drum", "flute", "veena", "guitar", "piano", "trumpet", "violin"},
                {"toys", "doll", "teddy bear", "balloon", "spinning top", "toy car", "marbles", "blocks", "robot"},
                {"helpers", "@Helpers"},
                {"shapes", "@Shapes"},
                {"tools", "hammer", "scissors", "ladder", "rope", "torch", "needle", "saw", "screw", "magnet"},
                {"kitchen things", "pot", "stove", "pan", "bowl", "jug", "fridge"},
                {"flowers", "rose", "lotus", "jasmine", "sunflower", "marigold"},
        };
        /** Groups that overlap, so one is never the odd one out among the other. */
        private static final Set<String> CLASH = new HashSet<>(Arrays.asList(
                pair("animals", "birds"), pair("animals", "insects"), pair("birds", "insects"),
                pair("fruits", "vegetables"), pair("tools", "kitchen things"), pair("toys", "vehicles")));

        private static String pair(String x, String y) {
            return x.compareTo(y) < 0 ? x + "|" + y : y + "|" + x;
        }

        private Map<String, List<WordsData.Word>> groups() {
            Map<String, WordsData.Word> byWord = new HashMap<>();
            Map<String, List<WordsData.Word>> byCat = new HashMap<>();
            for (WordsData.Word w : WordsData.bank(a)) {
                if (w.pic.isEmpty()) continue;
                byWord.put(w.en, w);
                byCat.computeIfAbsent(w.cat, k -> new ArrayList<>()).add(w);
            }
            Map<String, List<WordsData.Word>> out = new HashMap<>();
            for (String[] g : GROUPS) {
                List<WordsData.Word> list = new ArrayList<>();
                for (int i = 1; i < g.length; i++) {
                    if (g[i].startsWith("@")) {
                        List<WordsData.Word> c = byCat.get(g[i].substring(1));
                        if (c != null) list.addAll(c);
                    } else if (byWord.containsKey(g[i])) list.add(byWord.get(g[i]));
                }
                out.put(g[0], list);
            }
            return out;
        }

        @Override
        void setup() {
            score = 0;
            lives = 3;
        }

        @Override
        void round() {
            locked = false;
            Map<String, List<WordsData.Word>> byCat = groups();
            List<String> cats = new ArrayList<>();
            for (Map.Entry<String, List<WordsData.Word>> e : byCat.entrySet()) if (e.getValue().size() >= 4) cats.add(e.getKey());
            Collections.shuffle(cats, rnd);
            final String same = cats.get(0);
            String other = cats.get(1);
            // never set a puzzle with two right answers (a bird is an animal too, a knife is also a tool)
            for (int i = 2; i < cats.size() && CLASH.contains(pair(same, other)); i++) other = cats.get(i);
            List<WordsData.Word> group = new ArrayList<>(byCat.get(same));
            Collections.shuffle(group, rnd);
            final List<WordsData.Word> show = new ArrayList<>(group.subList(0, 3));
            List<WordsData.Word> odds = new ArrayList<>(byCat.get(other));
            final WordsData.Word odd = odds.get(rnd.nextInt(odds.size()));
            show.add(odd);
            Collections.shuffle(show, rnd);
            status.setText("Which one does not belong?  " + hearts());
            a.speaker.say("Which one does not belong?");
            LinearLayout col = column();
            for (int r = 0; r < 2; r++) {
                LinearLayout row = new LinearLayout(a);
                for (int c = 0; c < 2; c++) {
                    final WordsData.Word w = show.get(r * 2 + c);
                    final TextView b = option(a, w.pic + "\n" + w.en, 22);
                    Ui.click(b, () -> {
                        if (locked) return;
                        locked = true;
                        if (w == odd) {
                            a.speaker.good();
                            Ui.bounce(b);
                            score++;
                            status.setText("Yes! The others are all " + same.toLowerCase(Locale.ROOT) + ".");
                            a.speaker.say("Yes! The others are all " + same);
                            a.later(1800, this::round);
                        } else {
                            a.speaker.bad();
                            Ui.shake(b);
                            lives--;
                            status.setText(odd.en + " was the odd one: the others are " + same.toLowerCase(Locale.ROOT) + "  " + hearts());
                            a.later(2200, () -> {
                                if (lives <= 0) over("You spotted " + score + "!");
                                else round();
                            });
                        }
                    });
                    row.addView(b, Ui.lp(a, 0, Ui.dp(a, 130), 1, 6));
                }
                col.addView(row, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            }
            fill(col);
        }
    }
}
