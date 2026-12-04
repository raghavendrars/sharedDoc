package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Memory gym (what's missing, colour sequence, number span, where was it, shopping list, what changed) and
 * the Puzzle box (slide puzzle, tower of Hanoi, lights out, maze). Each memory game gets harder as the child
 * succeeds and remembers the best level reached.
 */
final class MemoryGames {
    static final int COLOR = 0xFF5E35B1, PCOLOR = 0xFF00838F;
    static final String[] PICS = {"🍎", "🐶", "🚗", "⭐", "🎈", "🐟", "🌸", "🍌", "⚽", "🐱", "🚀", "🍦", "🦋", "🎁", "🍕",
            "🐘", "🌈", "🔔", "🍇", "🦁", "🚲", "🧸", "🌙", "🍓", "🐸", "🎸", "🌵", "🍩", "🐢", "☂️"};
    /** Things for the shopping list: picture and name. */
    static final String[][] SHOP = {{"🍎", "apples"}, {"🥛", "milk"}, {"🍞", "bread"}, {"🥚", "eggs"}, {"🍌", "bananas"},
            {"🧀", "cheese"}, {"🥕", "carrots"}, {"🍅", "tomatoes"}, {"🍚", "rice"}, {"🧈", "butter"}, {"🍪", "biscuits"},
            {"🍊", "oranges"}, {"🥔", "potatoes"}, {"🍯", "honey"}, {"🧂", "salt"}, {"🍇", "grapes"}, {"🥒", "cucumber"}, {"🍋", "lemons"}};

    private MemoryGames() {
    }

    static Runnable memoryMenu(final MainActivity a) {
        return HomeScreen.menu(a, "🧠 Memory gym", COLOR,
                new String[]{"🔍  What's missing?", "🎵  Colour sequence", "🔢  Number span", "🟦  Where was it?",
                        "🛒  Shopping list", "🔄  What changed?"},
                new Runnable[]{() -> new Missing(a).start(), () -> new Simon(a).start(), () -> new Span(a).start(),
                        () -> new Spots(a).start(), () -> new Shopping(a).start(), () -> new Changed(a).start()});
    }

    static Runnable puzzleMenu(final MainActivity a) {
        return HomeScreen.menu(a, "🧩 Puzzle box", PCOLOR,
                new String[]{"🔢  Slide puzzle 3×3", "🔢  Slide puzzle 4×4", "🗼  Tower of Hanoi", "💡  Lights out", "🌀  Maze"},
                new Runnable[]{() -> new Slide(a, 3).start(), () -> new Slide(a, 4).start(), () -> new Hanoi(a).start(),
                        () -> new Lights(a).start(), () -> new Maze(a).start()});
    }

    // ---- shared bits ----

    /** A page with a status line and a body that each round fills. */
    abstract static class Game {
        final MainActivity a;
        final Random rnd = new Random();
        final String key, title;
        final int color;
        LinearLayout page;
        TextView status;
        FrameLayout body;
        int level, lives = 3, score;

        Game(MainActivity a, String key, String title, int color) {
            this.a = a;
            this.key = key;
            this.title = title;
            this.color = color;
        }

        void start() {
            page = WordPlay.page(a, title, color);
            status = Ui.text(a, "", 18, Color.WHITE, true);
            status.setGravity(Gravity.CENTER);
            status.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 8));
            page.addView(status);
            body = new FrameLayout(a);
            page.addView(body, Ui.lp(Ui.MATCH, 0, 1));
            setup();
            a.show(page, false, color, MainActivity.LEARN);
            page.post(this::round);
        }

        void setup() {
        }

        abstract void round();

        int best() {
            return a.prefs.getInt("mg_" + key, 0);
        }

        void saveBest(int v) {
            if (v > best()) a.prefs.edit().putInt("mg_" + key, v).apply();
        }

        void fill(View v) {
            body.removeAllViews();
            body.addView(v, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        }

        LinearLayout column() {
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            int p = Ui.dp(a, 12);
            col.setPadding(p, p, p, p);
            return col;
        }

        /** A square cell for grids. */
        TextView cell(String s, int bg, float sp) {
            TextView t = Ui.text(a, s, sp, Ui.INK, true);
            t.setGravity(Gravity.CENTER);
            t.setBackground(Ui.round(bg, Ui.dp(a, 14)));
            return t;
        }

        LinearLayout grid(List<? extends View> cells, int cols, int sizeDp) {
            LinearLayout g = new LinearLayout(a);
            g.setOrientation(LinearLayout.VERTICAL);
            g.setGravity(Gravity.CENTER_HORIZONTAL);
            LinearLayout row = null;
            for (int i = 0; i < cells.size(); i++) {
                if (i % cols == 0) {
                    row = new LinearLayout(a);
                    row.setGravity(Gravity.CENTER);
                    g.addView(row);
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, sizeDp), Ui.dp(a, sizeDp));
                int m = Ui.dp(a, 4);
                lp.setMargins(m, m, m, m);
                row.addView(cells.get(i), lp);
            }
            return g;
        }

        /** The end screen: score, best, play again. */
        void over(String line) {
            saveBest(score);
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER);
            col.addView(Ui.text(a, score >= Math.max(1, best()) ? "🏆" : "🌟", 72, Color.WHITE, false));
            col.addView(Ui.text(a, line, 22, Color.WHITE, true));
            col.addView(Ui.text(a, "Best: " + best(), 18, 0xFFFFF59D, true));
            TextView again = Ui.button(a, "🔁 Play again", 0xFFFFD54F, Ui.INK, this::start);
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            lp.topMargin = Ui.dp(a, 24);
            col.addView(again, lp);
            fill(col);
            status.setText("");
            a.speaker.say(line);
            if (score > 0) a.addStars(Math.min(5, 1 + score / 3));
            if (score >= 5) a.confetti();
        }

        String hearts() {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < 3; i++) b.append(i < lives ? "❤️" : "🤍");
            return b.toString();
        }

        List<String> pick(String[] from, int n) {
            List<String> all = new ArrayList<>();
            Collections.addAll(all, from);
            Collections.shuffle(all, rnd);
            return new ArrayList<>(all.subList(0, n));
        }
    }

    // ---- What's missing? ----

    static final class Missing extends Game {
        Missing(MainActivity a) {
            super(a, "missing", "🔍 What's missing?", COLOR);
        }

        @Override
        void setup() {
            level = Math.min(3, a.grade());
            lives = 3;
            score = 0;
        }

        @Override
        void round() {
            final int n = Math.min(9, 3 + level);
            final List<String> shown = pick(PICS, n);
            status.setText("Look carefully!  " + hearts());
            a.speaker.say("Look carefully at these " + n + " things.");
            List<TextView> cells = new ArrayList<>();
            for (String s : shown) cells.add(cell(s, Color.WHITE, 34));
            LinearLayout col = column();
            col.addView(grid(cells, 3, 84));
            fill(col);
            a.later(2500 + n * 500L, () -> ask(shown));
        }

        private void ask(List<String> shown) {
            final String gone = shown.get(rnd.nextInt(shown.size()));
            List<String> left = new ArrayList<>(shown);
            left.remove(gone);
            if (level >= 3) Collections.shuffle(left, rnd); // harder: the rest move about too
            status.setText("Which one has gone?  " + hearts());
            a.speaker.say("Which one is missing?");
            List<TextView> cells = new ArrayList<>();
            for (String s : left) cells.add(cell(s, 0xFFEDE7F6, 34));
            LinearLayout col = column();
            col.addView(grid(cells, 3, 84));
            List<String> opts = new ArrayList<>();
            opts.add(gone);
            for (String s : pick(PICS, PICS.length)) {
                if (opts.size() == 4) break;
                if (!shown.contains(s)) opts.add(s);
            }
            if (level >= 2) opts.set(1, left.get(0)); // a picture still there, to make them check
            Collections.shuffle(opts, rnd);
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER);
            row.setPadding(0, Ui.dp(a, 20), 0, 0);
            for (final String o : opts) {
                final TextView b = cell(o, 0xFFFFE082, 36);
                Ui.click(b, () -> {
                    if (o.equals(gone)) {
                        a.speaker.good();
                        Ui.bounce(b);
                        score++;
                        level++;
                        a.later(700, this::round);
                    } else {
                        a.speaker.bad();
                        Ui.shake(b);
                        lives--;
                        status.setText("It was " + gone + "  " + hearts());
                        a.later(1300, () -> {
                            if (lives <= 0) over("You found " + score + "!");
                            else round();
                        });
                    }
                });
                row.addView(b, Ui.lp(a, Ui.dp(a, 70), Ui.dp(a, 70), 0, 5));
            }
            col.addView(row);
            fill(col);
        }
    }

    // ---- Colour sequence ----

    static final class Simon extends Game {
        private final int[] colors = {0xFFE53935, 0xFF43A047, 0xFF1E88E5, 0xFFFDD835};
        private final int[] tones = {0, 2, 4, 7};
        private final TextView[] pads = new TextView[4];
        private final List<Integer> seq = new ArrayList<>();
        private MusicStudio.Bank bank;
        private int pos;
        private boolean input;

        Simon(MainActivity a) {
            super(a, "simon", "🎵 Colour sequence", COLOR);
        }

        @Override
        void setup() {
            seq.clear();
            score = 0;
            bank = new MusicStudio.Bank(a);
            bank.ensure();
            final MusicStudio.Bank b = bank;
            a.onLeave(b::release);
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER);
            List<TextView> cells = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                final int k = i;
                pads[i] = cell("", colors[i], 20);
                pads[i].setAlpha(0.45f);
                Ui.click(pads[i], () -> press(k));
                cells.add(pads[i]);
            }
            col.addView(grid(cells, 2, 140));
            fill(col);
        }

        @Override
        void round() {
            seq.add(rnd.nextInt(4));
            input = false;
            status.setText("Watch and listen…  (" + seq.size() + ")");
            for (int i = 0; i < seq.size(); i++) {
                final int k = seq.get(i);
                a.later(700 + i * 650L, () -> flash(k));
            }
            a.later(700 + seq.size() * 650L, () -> {
                input = true;
                pos = 0;
                status.setText("Your turn!  (" + seq.size() + ")");
            });
        }

        private void flash(int k) {
            bank.note(0, tones[k]);
            pads[k].setAlpha(1f);
            final TextView p = pads[k];
            p.postDelayed(() -> p.setAlpha(0.45f), 380);
        }

        private void press(int k) {
            if (!input) return;
            flash(k);
            if (seq.get(pos) != k) {
                input = false;
                a.speaker.bad();
                score = seq.size() - 1;
                a.later(600, () -> over("You remembered " + score + (score == 1 ? " colour" : " colours") + "!"));
                return;
            }
            if (++pos == seq.size()) {
                input = false;
                status.setText("Well done! ✅");
                a.later(900, this::round);
            }
        }

        @Override
        void over(String line) {
            super.over(line);
        }
    }

    // ---- Number span ----

    static final class Span extends Game {
        private String digits;
        private final StringBuilder typed = new StringBuilder();
        private TextView shown;

        Span(MainActivity a) {
            super(a, "span", "🔢 Number span", COLOR);
        }

        @Override
        void setup() {
            level = 3;
            lives = 2;
            score = 0;
        }

        @Override
        void round() {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < level; i++) b.append(rnd.nextInt(10));
            digits = b.toString();
            status.setText("Remember " + level + " numbers  " + (lives == 2 ? "❤️❤️" : "❤️🤍"));
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER);
            final TextView big = Ui.text(a, "", 96, Color.WHITE, true);
            big.setGravity(Gravity.CENTER);
            col.addView(big);
            fill(col);
            for (int i = 0; i < level; i++) {
                final String d = String.valueOf(digits.charAt(i));
                a.later(800 + i * 1000L, () -> {
                    big.setText(d);
                    Ui.popIn(big, 0);
                    a.speaker.say(d);
                });
                a.later(800 + i * 1000L + 750, () -> big.setText(""));
            }
            a.later(800 + level * 1000L, this::ask);
        }

        private void ask() {
            typed.setLength(0);
            status.setText("Type them in the same order");
            LinearLayout col = column();
            shown = Ui.text(a, "_", 40, Ui.INK, true);
            shown.setGravity(Gravity.CENTER);
            shown.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 16)));
            shown.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
            col.addView(shown, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            List<TextView> keys = new ArrayList<>();
            String[] labels = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "⌫", "0", "✓"};
            for (final String k : labels) {
                TextView t = cell(k, k.equals("✓") ? 0xFFA5D6A7 : k.equals("⌫") ? 0xFFFFCC80 : Color.WHITE, 30);
                Ui.click(t, () -> key(k));
                keys.add(t);
            }
            LinearLayout g = grid(keys, 3, 80);
            g.setPadding(0, Ui.dp(a, 14), 0, 0);
            col.addView(g);
            fill(col);
        }

        private void key(String k) {
            if (k.equals("⌫")) {
                if (typed.length() > 0) typed.setLength(typed.length() - 1);
            } else if (k.equals("✓")) {
                check();
                return;
            } else if (typed.length() < digits.length()) typed.append(k);
            shown.setText(typed.length() == 0 ? "_" : typed.toString());
            if (typed.length() == digits.length()) a.later(250, this::check);
        }

        private void check() {
            if (shown == null) return;
            TextView s = shown;
            shown = null;
            if (typed.toString().equals(digits)) {
                a.speaker.good();
                score = level;
                level++;
                s.setText("✅ " + digits);
                a.later(900, this::round);
            } else {
                a.speaker.bad();
                lives--;
                s.setText("It was " + digits);
                a.later(1600, () -> {
                    if (lives <= 0) over("You remembered " + score + " numbers!");
                    else round();
                });
            }
        }
    }

    // ---- Where was it? ----

    static final class Spots extends Game {
        private final List<Integer> lit = new ArrayList<>();
        private final List<Integer> found = new ArrayList<>();
        private final List<TextView> cells = new ArrayList<>();
        private boolean input;

        Spots(MainActivity a) {
            super(a, "spots", "🟦 Where was it?", COLOR);
        }

        @Override
        void setup() {
            level = 2;
            lives = 3;
            score = 0;
        }

        @Override
        void round() {
            int side = level < 5 ? 4 : 5;
            lit.clear();
            found.clear();
            cells.clear();
            input = false;
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < side * side; i++) all.add(i);
            Collections.shuffle(all, rnd);
            lit.addAll(all.subList(0, Math.min(level + 1, side * side - 2)));
            for (int i = 0; i < side * side; i++) {
                final int k = i;
                TextView t = cell("", lit.contains(i) ? 0xFFFFD54F : 0xFF7E57C2, 20);
                Ui.click(t, () -> tap(k));
                cells.add(t);
            }
            status.setText("Remember the yellow squares  " + hearts());
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER);
            col.addView(grid(cells, side, side == 4 ? 70 : 58));
            fill(col);
            a.later(1500 + lit.size() * 250L, () -> {
                for (TextView t : cells) t.setBackground(Ui.round(0xFF7E57C2, Ui.dp(a, 14)));
                status.setText("Tap the " + lit.size() + " squares  " + hearts());
                input = true;
            });
        }

        private void tap(int k) {
            if (!input || found.contains(k)) return;
            if (lit.contains(k)) {
                found.add(k);
                cells.get(k).setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 14)));
                Ui.bounce(cells.get(k));
                if (found.size() == lit.size()) {
                    input = false;
                    a.speaker.good();
                    score = lit.size();
                    level++;
                    a.later(800, this::round);
                }
            } else {
                input = false;
                a.speaker.bad();
                cells.get(k).setText("✖");
                lives--;
                for (int i : lit) if (!found.contains(i)) cells.get(i).setText("⭐");
                a.later(1400, () -> {
                    if (lives <= 0) over("Best: " + score + " squares at once!");
                    else round();
                });
            }
        }
    }

    // ---- Shopping list ----

    static final class Shopping extends Game {
        private final List<String[]> list = new ArrayList<>();
        private final List<String[]> chosen = new ArrayList<>();
        private int replays;

        Shopping(MainActivity a) {
            super(a, "shop", "🛒 Shopping list", COLOR);
        }

        @Override
        void setup() {
            level = 2;
            lives = 3;
            score = 0;
        }

        @Override
        void round() {
            List<String[]> all = new ArrayList<>();
            Collections.addAll(all, SHOP);
            Collections.shuffle(all, rnd);
            list.clear();
            chosen.clear();
            replays = 1;
            list.addAll(all.subList(0, Math.min(level, 7)));
            final List<String[]> board = new ArrayList<>(all.subList(0, 9));
            Collections.shuffle(board, rnd);
            status.setText("Listen: what must we buy?  " + hearts());
            LinearLayout col = column();
            final TextView hear = Ui.button(a, "🔊 Hear the list again (1)", 0xFFFFD54F, Ui.INK, null);
            Ui.click(hear, () -> {
                if (replays <= 0) return;
                replays--;
                hear.setText("🔊 No more replays");
                say();
            });
            col.addView(hear, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            List<TextView> cells = new ArrayList<>();
            for (final String[] it : board) {
                final TextView t = cell(it[0] + "\n" + it[1], Color.WHITE, 18);
                Ui.click(t, () -> {
                    if (chosen.contains(it)) {
                        chosen.remove(it);
                        t.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 14)));
                    } else {
                        chosen.add(it);
                        t.setBackground(Ui.round(0xFFA5D6A7, Ui.dp(a, 14)));
                        a.speaker.say(it[1]);
                    }
                });
                cells.add(t);
            }
            LinearLayout g = grid(cells, 3, 96);
            g.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 12));
            col.addView(g);
            col.addView(Ui.button(a, "🧺 Done shopping", 0xFF81C784, Ui.INK, this::check), Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            fill(col);
            a.later(400, this::say);
        }

        private void say() {
            StringBuilder b = new StringBuilder("Please buy ");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) b.append(i == list.size() - 1 ? ", and " : ", ");
                b.append(list.get(i)[1]);
            }
            a.speaker.say(b.append(".").toString());
        }

        private void check() {
            boolean ok = chosen.size() == list.size() && chosen.containsAll(list);
            if (ok) {
                a.speaker.good();
                score = list.size();
                level++;
                status.setText("All correct! ✅");
                a.later(900, this::round);
            } else {
                a.speaker.bad();
                lives--;
                StringBuilder b = new StringBuilder("The list was: ");
                for (String[] it : list) b.append(it[0]);
                status.setText(b.toString());
                a.later(2200, () -> {
                    if (lives <= 0) over("You remembered " + score + " things!");
                    else round();
                });
            }
        }
    }

    // ---- What changed? ----

    static final class Changed extends Game {
        Changed(MainActivity a) {
            super(a, "changed", "🔄 What changed?", COLOR);
        }

        @Override
        void setup() {
            level = 0;
            lives = 3;
            score = 0;
        }

        @Override
        void round() {
            final int n = Math.min(12, 4 + level);
            final List<String> pics = pick(PICS, n + 1);
            final String spare = pics.remove(n);
            status.setText("Remember where each one is  " + hearts());
            List<TextView> cells = new ArrayList<>();
            for (String s : pics) cells.add(cell(s, Color.WHITE, 32));
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER);
            col.addView(grid(cells, n <= 6 ? 3 : 4, 76));
            fill(col);
            a.later(3000 + n * 400L, () -> {
                final List<TextView> now = new ArrayList<>();
                final int changed = rnd.nextInt(n);
                for (int i = 0; i < n; i++) now.add(cell(i == changed ? spare : pics.get(i), 0xFFEDE7F6, 32));
                status.setText("One picture changed. Tap it!  " + hearts());
                a.speaker.say("One picture changed. Which one?");
                for (int i = 0; i < n; i++) {
                    final int k = i;
                    Ui.click(now.get(i), () -> {
                        if (k == changed) {
                            a.speaker.good();
                            Ui.bounce(now.get(k));
                            score++;
                            level++;
                            a.later(700, this::round);
                        } else {
                            a.speaker.bad();
                            lives--;
                            now.get(changed).setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 14)));
                            status.setText("It was " + pics.get(changed) + " → " + spare);
                            a.later(1600, () -> {
                                if (lives <= 0) over("You spotted " + score + " changes!");
                                else round();
                            });
                        }
                    });
                }
                LinearLayout c2 = column();
                c2.setGravity(Gravity.CENTER);
                c2.addView(grid(now, n <= 6 ? 3 : 4, 76));
                fill(c2);
            });
        }
    }

    // ---- Slide puzzle ----

    static final class Slide extends Game {
        private final int n;
        private int[] board;
        private int moves;
        private final List<TextView> cells = new ArrayList<>();

        Slide(MainActivity a, int n) {
            super(a, "slide" + n, "🔢 Slide puzzle " + n + "×" + n, PCOLOR);
            this.n = n;
        }

        @Override
        void round() {
            board = new int[n * n];
            for (int i = 0; i < n * n; i++) board[i] = (i + 1) % (n * n);
            int blank = n * n - 1, last = -1;
            for (int s = 0; s < n * n * 25; s++) { // random legal moves keep it solvable
                List<Integer> nb = neighbours(blank);
                nb.remove(Integer.valueOf(last));
                int t = nb.get(rnd.nextInt(nb.size()));
                board[blank] = board[t];
                board[t] = 0;
                last = blank;
                blank = t;
            }
            moves = 0;
            cells.clear();
            for (int i = 0; i < n * n; i++) {
                final int k = i;
                TextView t = cell("", Color.WHITE, n == 3 ? 34 : 26);
                Ui.click(t, () -> tap(k));
                cells.add(t);
            }
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER);
            col.addView(grid(cells, n, n == 3 ? 100 : 78));
            col.addView(Ui.text(a, "Tap a tile next to the gap to slide it. Put 1 to " + (n * n - 1) + " in order.", 15, Color.WHITE, false));
            fill(col);
            draw();
        }

        private List<Integer> neighbours(int i) {
            List<Integer> out = new ArrayList<>();
            int r = i / n, c = i % n;
            if (r > 0) out.add(i - n);
            if (r < n - 1) out.add(i + n);
            if (c > 0) out.add(i - 1);
            if (c < n - 1) out.add(i + 1);
            return out;
        }

        private void tap(int k) {
            for (int nb : neighbours(k)) {
                if (board[nb] == 0) {
                    board[nb] = board[k];
                    board[k] = 0;
                    moves++;
                    draw();
                    if (solved()) {
                        score = Math.max(1, 200 / Math.max(1, moves));
                        a.speaker.good();
                        int b = best();
                        if (b == 0 || moves < b) a.prefs.edit().putInt("mg_" + key, moves).apply();
                        a.addStars(n == 3 ? 2 : 4);
                        a.confetti();
                        status.setText("Solved in " + moves + " moves! 🎉  Best: " + a.prefs.getInt("mg_" + key, moves));
                        a.speaker.say("You solved it in " + moves + " moves!");
                        LinearLayout col = (LinearLayout) body.getChildAt(0);
                        col.addView(Ui.button(a, "🔁 New puzzle", 0xFFFFD54F, Ui.INK, this::round), Ui.lp(Ui.MATCH, Ui.WRAP, 0));
                    }
                    return;
                }
            }
        }

        private boolean solved() {
            for (int i = 0; i < n * n - 1; i++) if (board[i] != i + 1) return false;
            return true;
        }

        private void draw() {
            for (int i = 0; i < n * n; i++) {
                TextView t = cells.get(i);
                t.setText(board[i] == 0 ? "" : String.valueOf(board[i]));
                boolean home = board[i] == i + 1;
                t.setBackground(Ui.round(board[i] == 0 ? 0x33FFFFFF : home ? 0xFFB2EBF2 : Color.WHITE, Ui.dp(a, 14)));
            }
            if (!solved()) status.setText("Moves: " + moves);
        }
    }

    // ---- Tower of Hanoi ----

    static final class Hanoi extends Game {
        private int discs = 3, moves, held = -1;
        private final List<List<Integer>> pegs = new ArrayList<>();
        private HanoiView view;

        Hanoi(MainActivity a) {
            super(a, "hanoi", "🗼 Tower of Hanoi", PCOLOR);
        }

        @Override
        void round() {
            pegs.clear();
            for (int i = 0; i < 3; i++) pegs.add(new ArrayList<>());
            for (int d = discs; d >= 1; d--) pegs.get(0).add(d);
            moves = 0;
            held = -1;
            LinearLayout col = column();
            LinearLayout sizes = new LinearLayout(a);
            sizes.setGravity(Gravity.CENTER);
            for (int k = 3; k <= 6; k++) {
                final int d = k;
                TextView b = Ui.button(a, k + " 🟠", d == discs ? 0xFFFFD54F : Color.WHITE, Ui.INK, () -> {
                    discs = d;
                    round();
                });
                b.setPadding(Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 18));
                sizes.addView(b, Ui.lp(a, 0, Ui.WRAP, 1, 3));
            }
            col.addView(sizes, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            view = new HanoiView(a);
            col.addView(view, Ui.lp(Ui.MATCH, 0, 1));
            col.addView(Ui.text(a, "Move the whole tower to the last peg. Tap a peg to lift its top disc, then tap where to put it. A big disc can never go on a small one.",
                    14, Color.WHITE, false));
            fill(col);
            update();
        }

        private void tapPeg(int p) {
            if (held < 0) {
                if (pegs.get(p).isEmpty()) return;
                held = p;
            } else {
                List<Integer> from = pegs.get(held), to = pegs.get(p);
                int disc = from.get(from.size() - 1);
                if (p != held) {
                    if (!to.isEmpty() && to.get(to.size() - 1) < disc) {
                        a.speaker.bad();
                        a.speaker.say("A big disc can't go on a small one.");
                    } else {
                        from.remove(from.size() - 1);
                        to.add(disc);
                        moves++;
                    }
                }
                held = -1;
            }
            update();
            if (pegs.get(2).size() == discs) {
                int least = (1 << discs) - 1;
                a.speaker.say(moves == least ? "Perfect! The fewest moves possible!" : "You did it in " + moves + " moves!");
                a.addStars(moves == least ? discs : 2);
                a.confetti();
                status.setText("Done in " + moves + " moves (best possible " + least + ") 🎉");
            }
        }

        private void update() {
            status.setText("Moves: " + moves + "   ·   fewest possible: " + ((1 << discs) - 1));
            view.invalidate();
        }

        final class HanoiView extends View {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final int[] colors = {0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF1E88E5, 0xFF8E24AA};

            HanoiView(Context c) {
                super(c);
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_UP) tapPeg(Math.min(2, (int) (e.getX() * 3 / getWidth())));
                return true;
            }

            @Override
            protected void onDraw(Canvas c) {
                float w = getWidth(), h = getHeight(), pw = w / 3f, base = h * 0.85f;
                float dh = Math.min(h * 0.6f / 7f, Ui.dp(getContext(), 30));
                for (int i = 0; i < 3; i++) {
                    float cx = pw * i + pw / 2;
                    p.setColor(held == i ? 0xFFFFF59D : 0xFF6D4C41);
                    c.drawRoundRect(new RectF(cx - 7, base - dh * 7.5f, cx + 7, base), 7, 7, p);
                    List<Integer> peg = pegs.get(i);
                    for (int k = 0; k < peg.size(); k++) {
                        int d = peg.get(k);
                        float half = pw * 0.12f + (pw * 0.36f) * d / 6f;
                        float lift = held == i && k == peg.size() - 1 ? dh * 1.4f : 0;
                        float top = base - dh * (k + 1) - lift;
                        p.setColor(colors[(d - 1) % colors.length]);
                        c.drawRoundRect(new RectF(cx - half, top + 2, cx + half, top + dh - 2), dh / 2, dh / 2, p);
                    }
                }
                p.setColor(0xFF4E342E);
                c.drawRoundRect(new RectF(8, base, w - 8, base + 16), 8, 8, p);
            }
        }
    }

    // ---- Lights out ----

    static final class Lights extends Game {
        private int n = 4, moves;
        private boolean[] on;
        private final List<TextView> cells = new ArrayList<>();

        Lights(MainActivity a) {
            super(a, "lights", "💡 Lights out", PCOLOR);
        }

        @Override
        void round() {
            on = new boolean[n * n];
            for (int s = 0; s < n + 2 + rnd.nextInt(n); s++) toggle(rnd.nextInt(n * n)); // made from taps, so always solvable
            boolean any = false;
            for (boolean b : on) any |= b;
            if (!any) toggle(rnd.nextInt(n * n));
            moves = 0;
            cells.clear();
            for (int i = 0; i < n * n; i++) {
                final int k = i;
                TextView t = cell("", Color.WHITE, 24);
                Ui.click(t, () -> tap(k));
                cells.add(t);
            }
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER);
            LinearLayout sizes = new LinearLayout(a);
            for (int k = 3; k <= 5; k++) {
                final int s = k;
                sizes.addView(Ui.button(a, k + "×" + k, s == n ? 0xFFFFD54F : Color.WHITE, Ui.INK, () -> {
                    n = s;
                    round();
                }), Ui.lp(a, 0, Ui.WRAP, 1, 3));
            }
            col.addView(sizes, Ui.lp(Ui.MATCH, Ui.WRAP, 0));
            LinearLayout g = grid(cells, n, n == 5 ? 60 : n == 4 ? 72 : 90);
            g.setPadding(0, Ui.dp(a, 16), 0, Ui.dp(a, 10));
            col.addView(g);
            col.addView(Ui.text(a, "Tapping a light switches it and its neighbours. Turn every light off!", 15, Color.WHITE, false));
            fill(col);
            draw();
        }

        private void toggle(int i) {
            int r = i / n, c = i % n;
            on[i] = !on[i];
            if (r > 0) on[i - n] = !on[i - n];
            if (r < n - 1) on[i + n] = !on[i + n];
            if (c > 0) on[i - 1] = !on[i - 1];
            if (c < n - 1) on[i + 1] = !on[i + 1];
        }

        private void tap(int k) {
            toggle(k);
            moves++;
            draw();
            for (boolean b : on) if (b) return;
            a.speaker.say("All the lights are off! " + moves + " moves.");
            a.addStars(n - 1);
            a.confetti();
            status.setText("Solved in " + moves + " moves! 🎉");
            a.later(2500, this::round);
        }

        private void draw() {
            for (int i = 0; i < n * n; i++) {
                cells.get(i).setText(on[i] ? "💡" : "");
                cells.get(i).setBackground(Ui.round(on[i] ? 0xFFFFEB3B : 0xFF37474F, Ui.dp(a, 14)));
            }
            status.setText("Moves: " + moves);
        }
    }

    // ---- Maze ----

    static final class Maze extends Game {
        private int w, h, px, py;
        /** walls[cell] bits: 1 north, 2 east, 4 south, 8 west. */
        private int[] walls;
        private MazeView view;

        Maze(MainActivity a) {
            super(a, "maze", "🌀 Maze", PCOLOR);
        }

        @Override
        void setup() {
            level = 0;
        }

        @Override
        void round() {
            w = Math.min(14, 6 + level);
            h = Math.min(20, 9 + level * 3 / 2);
            walls = new int[w * h];
            for (int i = 0; i < walls.length; i++) walls[i] = 15;
            boolean[] seen = new boolean[w * h];
            List<Integer> stack = new ArrayList<>();
            stack.add(0);
            seen[0] = true;
            int[] dx = {0, 1, 0, -1}, dy = {-1, 0, 1, 0}, bit = {1, 2, 4, 8}, opp = {4, 8, 1, 2};
            while (!stack.isEmpty()) { // depth-first carving: one path between any two cells
                int cur = stack.get(stack.size() - 1), cx = cur % w, cy = cur / w;
                List<Integer> dirs = new ArrayList<>();
                for (int d = 0; d < 4; d++) {
                    int nx = cx + dx[d], ny = cy + dy[d];
                    if (nx >= 0 && ny >= 0 && nx < w && ny < h && !seen[ny * w + nx]) dirs.add(d);
                }
                if (dirs.isEmpty()) {
                    stack.remove(stack.size() - 1);
                    continue;
                }
                int d = dirs.get(rnd.nextInt(dirs.size())), nxt = (cy + dy[d]) * w + cx + dx[d];
                walls[cur] &= ~bit[d];
                walls[nxt] &= ~opp[d];
                seen[nxt] = true;
                stack.add(nxt);
            }
            px = 0;
            py = 0;
            status.setText("Level " + (level + 1) + " · swipe to move the 🐭 to the 🧀");
            view = new MazeView(a);
            fill(view);
        }

        /** Runs along a corridor until a turning or a wall. */
        private void move(int d) {
            int[] dx = {0, 1, 0, -1}, dy = {-1, 0, 1, 0}, bit = {1, 2, 4, 8};
            int steps = 0;
            while ((walls[py * w + px] & bit[d]) == 0) {
                px += dx[d];
                py += dy[d];
                steps++;
                if (px == w - 1 && py == h - 1) break;
                int open = 0;
                for (int k = 0; k < 4; k++) if ((walls[py * w + px] & bit[k]) == 0) open++;
                if (open != 2 || (walls[py * w + px] & bit[d]) != 0) break;
            }
            if (steps == 0) return;
            view.invalidate();
            if (px == w - 1 && py == h - 1) {
                a.speaker.good();
                a.addStars(1 + level / 2);
                a.confetti();
                level++;
                status.setText("Yum! 🧀 Next maze…");
                a.later(1500, this::round);
            }
        }

        final class MazeView extends View {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            private float sx, sy;

            MazeView(Context c) {
                super(c);
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    sx = e.getX();
                    sy = e.getY();
                } else if (e.getAction() == MotionEvent.ACTION_UP) {
                    float ddx = e.getX() - sx, ddy = e.getY() - sy;
                    if (Math.max(Math.abs(ddx), Math.abs(ddy)) < Ui.dp(getContext(), 18)) return true;
                    if (Math.abs(ddx) > Math.abs(ddy)) move(ddx > 0 ? 1 : 3);
                    else move(ddy > 0 ? 2 : 0);
                }
                return true;
            }

            @Override
            protected void onDraw(Canvas c) {
                float pad = Ui.dp(getContext(), 12);
                float cs = Math.min((getWidth() - 2 * pad) / w, (getHeight() - 2 * pad) / h);
                float ox = (getWidth() - cs * w) / 2, oy = (getHeight() - cs * h) / 2;
                p.setColor(0xFFE0F7FA);
                c.drawRect(ox, oy, ox + cs * w, oy + cs * h, p);
                p.setColor(0xFF004D40);
                p.setStrokeWidth(Math.max(4, cs / 8));
                p.setStrokeCap(Paint.Cap.ROUND);
                for (int y = 0; y < h; y++)
                    for (int x = 0; x < w; x++) {
                        int v = walls[y * w + x];
                        float l = ox + x * cs, t = oy + y * cs;
                        if ((v & 1) != 0) c.drawLine(l, t, l + cs, t, p);
                        if ((v & 2) != 0) c.drawLine(l + cs, t, l + cs, t + cs, p);
                        if ((v & 4) != 0) c.drawLine(l, t + cs, l + cs, t + cs, p);
                        if ((v & 8) != 0) c.drawLine(l, t, l, t + cs, p);
                    }
                p.setTextSize(cs * 0.75f);
                p.setTextAlign(Paint.Align.CENTER);
                c.drawText("🧀", ox + (w - 0.5f) * cs, oy + (h - 0.5f) * cs + cs * 0.27f, p);
                c.drawText("🐭", ox + (px + 0.5f) * cs, oy + (py + 0.5f) * cs + cs * 0.27f, p);
            }
        }
    }
}
