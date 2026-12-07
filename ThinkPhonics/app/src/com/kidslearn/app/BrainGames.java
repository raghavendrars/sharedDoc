package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Brain boost: quick thinking games. Colour trap (ink, not the word), What comes next? (patterns), Shadow match,
 * Balance puzzles (weights), Quick count (how many dots) and Word links (cat → kitten, dog → ?).
 */
final class BrainGames {
    static final int COLOR = 0xFF283593;

    private BrainGames() {
    }

    static Runnable menu(final MainActivity a) {
        return HomeScreen.menu(a, "⚡ Brain boost", COLOR,
                new String[]{"🎨  Colour trap", "🔮  What comes next?", "👤  Shadow match", "⚖️  Balance puzzles", "✨  Quick count",
                        "🔗  Word links"},
                new Runnable[]{() -> new ColourTrap(a).start(), () -> new NextOne(a).start(), () -> new Shadow(a).start(),
                        () -> new Balance(a).start(), () -> new QuickCount(a).start(), () -> new Links(a).start()},
                new int[]{1, 0, 0, 1, 0, 1});
    }

    static final String[] PICS = {"🍎", "🍌", "🍇", "🍓", "🍉", "🥕", "🌽", "🐶", "🐱", "🐰", "🐸", "🐢", "🐘", "🦒", "🦋", "🐟", "⭐",
            "🌙", "☀️", "🌈", "⚽", "🎈", "🚗", "🚲", "✈️", "🚀", "🏠", "🌳", "🌸", "🍄", "🎸", "🔑"};

    /** A row of answer buttons; the right one calls good, the others bad. */
    static abstract class Quiz extends MemoryGames.Game {
        Quiz(MainActivity a, String key, String title, int color) {
            super(a, key, title, color);
        }

        @Override
        void setup() {
            score = 0;
            lives = 3;
            level = 0;
        }

        private boolean locked;

        LinearLayout answers(List<String> opts, final String right, float sp, final String explain) {
            locked = false;
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER);
            row.setPadding(0, Ui.dp(a, 18), 0, 0);
            for (final String o : opts) {
                final TextView b = WordFun.option(a, o, sp);
                Ui.click(b, () -> {
                    if (locked) return;
                    locked = true;
                    if (o.equals(right)) {
                        a.speaker.good();
                        Ui.bounce(b);
                        b.setBackground(Ui.round(0xFFA5D6A7, Ui.dp(a, 18)));
                        score++;
                        level++;
                        a.later(800, this::round);
                    } else wrong(b, explain);
                });
                row.addView(b, Ui.lp(a, 0, Ui.dp(a, 76), 1, 4));
            }
            return row;
        }

        void wrong(View b, String explain) {
            a.speaker.bad();
            if (b != null) Ui.shake(b);
            lives--;
            status.setText(explain + "  " + hearts());
            a.later(1700, () -> {
                if (lives <= 0) over("Score: " + score);
                else round();
            });
        }

        List<String> withRight(String right, List<String> wrong) {
            List<String> o = new ArrayList<>();
            o.add(right);
            for (String w : wrong) if (o.size() < 4 && !o.contains(w)) o.add(w);
            Collections.shuffle(o, rnd);
            return o;
        }
    }

    // ---- Colour trap: the colour of the ink, not the word ----

    static final class ColourTrap extends Quiz {
        private static final String[] NAMES = {"RED", "BLUE", "GREEN", "BLACK", "PURPLE", "ORANGE"};
        private static final int[] INK = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFF212121, 0xFF8E24AA, 0xFFFB8C00};
        private int token;

        ColourTrap(MainActivity a) {
            super(a, "colourtrap", "🎨 Colour trap", 0xFF37474F);
        }

        @Override
        void round() {
            final int my = ++token;
            int n = Math.min(6, 4 + level / 6);
            int word = rnd.nextInt(n), ink = rnd.nextInt(n);
            if (rnd.nextInt(4) > 0) while (ink == word) ink = rnd.nextInt(n); // mostly a trap
            final int right = ink;
            status.setText("Tap the colour of the INK  " + hearts() + "  ⭐" + score);
            LinearLayout col = column();
            TextView w = Ui.text(a, NAMES[word], 54, INK[ink], true);
            w.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 22)));
            w.setPadding(Ui.dp(a, 20), Ui.dp(a, 26), Ui.dp(a, 20), Ui.dp(a, 26));
            col.addView(w, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            LinearLayout grid = new LinearLayout(a);
            grid.setOrientation(LinearLayout.VERTICAL);
            grid.setPadding(0, Ui.dp(a, 22), 0, 0);
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < n; i++) order.add(i);
            Collections.shuffle(order, rnd);
            LinearLayout row = null;
            for (int k = 0; k < n; k++) {
                if (k % 3 == 0) {
                    row = new LinearLayout(a);
                    grid.addView(row);
                }
                final int c = order.get(k);
                final TextView b = new TextView(a);
                b.setBackground(Ui.round(INK[c], Ui.dp(a, 40)));
                Ui.click(b, () -> {
                    if (my != token) return;
                    token++;
                    if (c == right) {
                        a.speaker.good();
                        Ui.bounce(b);
                        score++;
                        level++;
                        a.later(350, this::round);
                    } else wrong(b, "The ink was " + NAMES[right].toLowerCase() + "!");
                });
                row.addView(b, Ui.lp(a, 0, Ui.dp(a, 80), 1, 8));
            }
            col.addView(grid, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            fill(col);
            if (level == 0) a.speaker.say("Tap the colour of the ink, not the word!");
            long time = Math.max(1600, 4500 - level * 150L);
            a.later(time, () -> {
                if (my != token) return;
                token++;
                wrong(null, "Too slow! The ink was " + NAMES[right].toLowerCase() + ".");
            });
        }
    }

    // ---- What comes next? ----

    static final class NextOne extends Quiz {
        NextOne(MainActivity a) {
            super(a, "nextone", "🔮 What comes next?", 0xFF6A1B9A);
        }

        @Override
        void round() {
            List<String> seq = new ArrayList<>();
            String right;
            List<String> wrongs = new ArrayList<>();
            int kind = rnd.nextInt(level < 3 ? 2 : level < 7 ? 4 : 6);
            if (kind <= 2) { // picture patterns: AB, AAB, ABC, ABB, AABB
                String[][] shapes = {{"A", "B"}, {"A", "A", "B"}, {"A", "B", "C"}, {"A", "B", "B"}, {"A", "A", "B", "B"}};
                String[] shape = shapes[Math.min(shapes.length - 1, rnd.nextInt(2 + Math.min(3, level / 2)))];
                List<String> pics = new ArrayList<>();
                Collections.addAll(pics, PICS);
                Collections.shuffle(pics, rnd);
                int len = shape.length * 2 + rnd.nextInt(shape.length);
                for (int i = 0; i < len; i++) seq.add(pics.get(shape[i % shape.length].charAt(0) - 'A'));
                right = pics.get(shape[len % shape.length].charAt(0) - 'A');
                wrongs.addAll(pics.subList(0, 3));
                wrongs.add(pics.get(4));
            } else { // number patterns
                int start = 1 + rnd.nextInt(10), step = 2 + rnd.nextInt(level < 10 ? 4 : 8);
                boolean times = kind == 5 && rnd.nextBoolean();
                boolean down = kind == 4;
                int v = times ? 1 + rnd.nextInt(3) : down ? start + step * 6 : start;
                for (int i = 0; i < 5; i++) {
                    seq.add(String.valueOf(v));
                    v = times ? v * 2 : down ? v - step : v + step;
                }
                right = String.valueOf(v);
                wrongs.add(String.valueOf(v + 1));
                wrongs.add(String.valueOf(v - 1));
                wrongs.add(String.valueOf(times ? v + v / 2 : down ? v - step : v + step));
                wrongs.add(String.valueOf(v + 2));
            }
            status.setText("What comes next?  " + hearts() + "  ⭐" + score);
            LinearLayout col = column();
            FlowLayout f = new FlowLayout(a);
            for (String s : seq) {
                TextView t = Ui.text(a, s, 30, Ui.INK, true);
                t.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 12)));
                t.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4));
                f.addView(t);
            }
            TextView q = Ui.text(a, "❓", 30, Ui.INK, true);
            q.setBackground(Ui.round(0xFFFFE082, Ui.dp(a, 12)));
            q.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4));
            f.addView(q);
            col.addView(f);
            col.addView(answers(withRight(right, wrongs), right, 28, "It was " + right + "."));
            fill(col);
            if (level == 0) a.speaker.say("What comes next?");
        }
    }

    // ---- Shadow match ----

    /** Draws a picture as a dark shadow. */
    static final class Silhouette extends View {
        private final String pic;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Silhouette(Context c, String pic) {
            super(c);
            this.pic = pic;
            p.setTextAlign(Paint.Align.CENTER);
            p.setColorFilter(new PorterDuffColorFilter(0xFF263238, PorterDuff.Mode.SRC_IN));
        }

        @Override
        protected void onDraw(Canvas c) {
            float size = Math.min(getWidth(), getHeight()) * 0.8f;
            p.setTextSize(size);
            Paint.FontMetrics fm = p.getFontMetrics();
            c.drawText(pic, getWidth() / 2f, getHeight() / 2f - (fm.ascent + fm.descent) / 2f, p);
        }
    }

    static final class Shadow extends Quiz {
        Shadow(MainActivity a) {
            super(a, "shadow", "👤 Shadow match", 0xFF455A64);
        }

        @Override
        void round() {
            List<String> pics = new ArrayList<>();
            Collections.addAll(pics, PICS);
            Collections.shuffle(pics, rnd);
            String right = pics.get(0);
            status.setText("Whose shadow is this?  " + hearts() + "  ⭐" + score);
            LinearLayout col = column();
            Silhouette s = new Silhouette(a, right);
            s.setBackground(Ui.round(0xFFECEFF1, Ui.dp(a, 24)));
            col.addView(s, new LinearLayout.LayoutParams(Ui.dp(a, 220), Ui.dp(a, 220)));
            col.addView(answers(withRight(right, pics.subList(1, 4)), right, 36, "It was " + right + "."));
            fill(col);
            if (level == 0) a.speaker.say("Whose shadow is this?");
        }
    }

    // ---- Balance puzzles ----

    static final class Balance extends Quiz {
        private static final String[][] SETS = {{"🍉", "🍎", "🍓"}, {"🐘", "🐶", "🐭"}, {"🎃", "🍊", "🍒"}, {"🚚", "🚗", "🚲"}};

        Balance(MainActivity a) {
            super(a, "balance", "⚖️ Balance puzzles", 0xFF00695C);
        }

        private TextView fact(String left, String right) {
            TextView t = Ui.text(a, left + "  ⚖️  " + right, 28, Ui.INK, false);
            t.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 16)));
            t.setPadding(Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10), Ui.dp(a, 10));
            return t;
        }

        private static String times(String s, int n) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < n; i++) b.append(s);
            return b.toString();
        }

        @Override
        void round() {
            String[] set = SETS[rnd.nextInt(SETS.length)];
            LinearLayout col = column();
            int answer;
            String question;
            if (level < 4) { // 1 big = k small; n big = ? small
                int k = 2 + rnd.nextInt(2), n = 2 + rnd.nextInt(2);
                col.addView(fact(set[1], times(set[2], k)), Ui.lp(Ui.MATCH, Ui.WRAP, 0));
                answer = k * n;
                question = times(set[1], n) + "  ⚖️  ❓ " + set[2];
            } else { // chain: 1 big = a middle, 1 middle = b small; 1 big = ? small
                int x = 2 + rnd.nextInt(2), y = 2 + rnd.nextInt(level < 8 ? 2 : 3);
                col.addView(fact(set[0], times(set[1], x)), Ui.lp(Ui.MATCH, Ui.WRAP, 0));
                LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
                lp.topMargin = Ui.dp(a, 10);
                col.addView(fact(set[1], times(set[2], y)), lp);
                answer = x * y;
                question = set[0] + "  ⚖️  ❓ " + set[2];
            }
            TextView q = Ui.text(a, question, 30, Ui.INK, true);
            q.setBackground(Ui.round(0xFFFFE082, Ui.dp(a, 16)));
            q.setPadding(Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12));
            LinearLayout.LayoutParams ql = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            ql.topMargin = Ui.dp(a, 18);
            col.addView(q, ql);
            List<String> wrongs = new ArrayList<>();
            wrongs.add(String.valueOf(answer + 1));
            wrongs.add(String.valueOf(Math.max(1, answer - 2)));
            wrongs.add(String.valueOf(answer + 3));
            wrongs.add(String.valueOf(Math.max(1, answer - 1)));
            String right = String.valueOf(answer);
            col.addView(answers(withRight(right, wrongs), right, 30, "It was " + answer + "."));
            status.setText("How many balance it?  " + hearts() + "  ⭐" + score);
            fill(col);
            if (level == 0) a.speaker.say("The scales are balanced. How many do you need?");
        }
    }

    // ---- Quick count ----

    static final class QuickCount extends Quiz {
        QuickCount(MainActivity a) {
            super(a, "quickcount", "✨ Quick count", 0xFF4527A0);
        }

        @Override
        void round() {
            final int n = 3 + rnd.nextInt(Math.min(8, 3 + level / 2));
            final String pic = PICS[rnd.nextInt(PICS.length)];
            status.setText("Look quickly!  " + hearts() + "  ⭐" + score);
            final FrameLayout box = new FrameLayout(a);
            box.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 24)));
            int size = Ui.dp(a, 300), cell = size / 4;
            List<Integer> spots = new ArrayList<>();
            for (int i = 0; i < 16; i++) spots.add(i);
            Collections.shuffle(spots, rnd);
            for (int i = 0; i < n; i++) {
                int s = spots.get(i);
                TextView t = Ui.text(a, pic, 30, Ui.INK, false);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(cell, cell);
                lp.leftMargin = (s % 4) * cell + rnd.nextInt(Ui.dp(a, 10));
                lp.topMargin = (s / 4) * cell + rnd.nextInt(Ui.dp(a, 10));
                box.addView(t, lp);
            }
            final LinearLayout col = column();
            col.addView(box, new LinearLayout.LayoutParams(size, size));
            fill(col);
            long show = Math.max(700, 2000 - level * 100L);
            a.later(show, () -> {
                box.removeAllViews();
                TextView q = Ui.text(a, "How many " + pic + " ?", 30, Ui.INK, true);
                box.addView(q, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
                q.setGravity(Gravity.CENTER);
                String right = String.valueOf(n);
                List<String> wrongs = new ArrayList<>();
                wrongs.add(String.valueOf(n + 1));
                wrongs.add(String.valueOf(n - 1));
                wrongs.add(String.valueOf(n + 2));
                wrongs.add(String.valueOf(Math.max(1, n - 2)));
                status.setText("How many did you see?  " + hearts() + "  ⭐" + score);
                col.addView(answers(withRight(right, wrongs), right, 30, "There were " + n + "."));
            });
            if (level == 0) a.speaker.say("Look quickly, then count!");
        }
    }

    // ---- Word links: cat → kitten, dog → ? ----

    static final class Links extends Quiz {
        /** Groups of pairs that are linked the same way; the first word says how. */
        private static final String[][] GROUPS = {
                {"baby", "🐱 cat", "kitten", "🐶 dog", "puppy", "🐄 cow", "calf", "🐔 hen", "chick", "🐑 sheep", "lamb", "🐸 frog", "tadpole",
                        "🐴 horse", "foal", "🦁 lion", "cub", "🦆 duck", "duckling"},
                {"sound", "🐶 dog", "bark", "🐱 cat", "meow", "🐄 cow", "moo", "🦁 lion", "roar", "🦆 duck", "quack", "🐍 snake", "hiss",
                        "🐴 horse", "neigh", "🐑 sheep", "baa", "🐝 bee", "buzz"},
                {"colour", "🍌 banana", "yellow", "🌿 grass", "green", "🌤️ sky", "blue", "🍓 strawberry", "red", "🥛 milk", "white",
                        "🥕 carrot", "orange", "🍆 brinjal", "purple", "🪨 coal", "black"},
                {"opposite", "hot", "cold", "big", "small", "up", "down", "day", "night", "happy", "sad", "fast", "slow", "open", "shut",
                        "full", "empty", "wet", "dry"},
                {"home", "🐦 bird", "nest", "🐝 bee", "hive", "🕷️ spider", "web", "🐴 horse", "stable", "🦁 lion", "den", "🐰 rabbit",
                        "burrow", "🐄 cow", "shed", "🐟 fish", "pond"},
                {"tool", "👩‍⚕️ doctor", "stethoscope", "🧑‍🌾 farmer", "plough", "🧵 tailor", "needle", "🎨 painter", "brush",
                        "🧑‍🍳 cook", "pan", "🪚 carpenter", "saw", "✍️ writer", "pen", "🧑‍🚒 firefighter", "hose"},
                {"part", "hand", "finger", "flower", "petal", "tree", "leaf", "book", "page", "car", "wheel", "house", "roof", "foot",
                        "toe", "face", "nose"}};

        Links(MainActivity a) {
            super(a, "links", "🔗 Word links", 0xFF00838F);
        }

        @Override
        void round() {
            int maxGroup = a.grade() <= 1 && level < 6 ? 4 : GROUPS.length;
            String[] g = GROUPS[rnd.nextInt(maxGroup)];
            int pairs = (g.length - 1) / 2;
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < pairs; i++) idx.add(i);
            Collections.shuffle(idx, rnd);
            String a1 = g[1 + idx.get(0) * 2], b1 = g[2 + idx.get(0) * 2];
            String a2 = g[1 + idx.get(1) * 2], right = g[2 + idx.get(1) * 2];
            List<String> wrongs = new ArrayList<>();
            for (int k = 2; k < pairs && wrongs.size() < 2; k++) wrongs.add(g[2 + idx.get(k) * 2]);
            // a word from another kind of link, to make them think about how the words are linked
            String[] other = GROUPS[(java.util.Arrays.asList(GROUPS).indexOf(g) + 1 + rnd.nextInt(GROUPS.length - 1)) % GROUPS.length];
            wrongs.add(other[2 + rnd.nextInt((other.length - 1) / 2) * 2]);
            status.setText("How are they linked?  " + hearts() + "  ⭐" + score);
            LinearLayout col = column();
            TextView l1 = Ui.text(a, a1 + "  ➜  " + b1, 28, Ui.INK, true);
            l1.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 16)));
            l1.setPadding(Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14));
            col.addView(l1, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            TextView l2 = Ui.text(a, a2 + "  ➜  ❓", 28, Ui.INK, true);
            l2.setBackground(Ui.round(0xFFFFE082, Ui.dp(a, 16)));
            l2.setPadding(Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14));
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            lp.topMargin = Ui.dp(a, 12);
            col.addView(l2, lp);
            LinearLayout ans = answers(withRight(right, wrongs), right, 20, a2.replaceAll("^[^a-z]+", "") + " ➜ " + right + " (" + g[0] + ").");
            ans.setOrientation(LinearLayout.VERTICAL);
            for (int i = 0; i < ans.getChildCount(); i++) ans.getChildAt(i).setLayoutParams(Ui.lp(a, Ui.MATCH, Ui.dp(a, 58), 0, 4));
            col.addView(ans, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            fill(col);
            a.speaker.say(a1.replaceAll("^[^a-z]+", "") + " goes with " + b1 + ". " + a2.replaceAll("^[^a-z]+", "") + " goes with what?");
        }
    }
}
