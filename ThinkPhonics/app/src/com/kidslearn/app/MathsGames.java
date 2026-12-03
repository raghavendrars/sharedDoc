package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Hands-on maths: frog hops on a number line (adding and taking away), arrays of fruit (times), sharing sweets
 * between friends (dividing) and ten-frames (number bonds to 10).
 */
final class MathsGames {
    static final int COLOR = 0xFF00838F;

    private MathsGames() {
    }

    static Runnable open(final MainActivity a) {
        return HomeScreen.menu(a, "🧮 Maths games", COLOR,
                new String[]{"🐸  Frog hops  ·  add and take away", "🍎  Array maker  ·  times", "🍬  Share the sweets  ·  divide",
                        "🔟  Make 10  ·  number bonds"},
                new Runnable[]{() -> a.show(new Hops(a).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new WordPlay.Choice(a, "Array maker", COLOR, 8, (r, n) -> arrayQ(a, r)).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new Share(a).make(), false, COLOR, MainActivity.QUIZ),
                        () -> a.show(new WordPlay.Choice(a, "Make 10", COLOR, 10, (r, n) -> tenQ(r)).make(), false, COLOR, MainActivity.QUIZ)},
                new int[]{0, 1, 1, 0});
    }

    // ---- frog hops on a number line ----

    private static final class Hops {
        private static final int ROUNDS = 8;
        private final MainActivity a;
        private final int max;
        private int n, won, start, step, answer;
        private boolean first, busy;
        private TextView prog, sum;
        private Line line;

        Hops(MainActivity a) {
            this.a = a;
            this.max = a.grade() <= 1 ? 10 : 20;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🐸 Frog hops", COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            sum = Ui.text(a, "", 44, Color.WHITE, true);
            page.addView(sum);
            page.addView(Ui.text(a, "Tap the number where the frog will land", 16, Color.WHITE, false));
            line = new Line(a, max, this::tapped);
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, 0, 1);
            lp.setMargins(Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 20));
            page.addView(line, lp);
            page.post(this::next);
            return page;
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "Frog hops", won, ROUNDS, COLOR, () -> a.show(new Hops(a).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            boolean add = a.rnd.nextBoolean();
            int hop = 1 + a.rnd.nextInt(Math.min(9, max / 2));
            if (add) {
                start = a.rnd.nextInt(max - hop + 1);
                step = hop;
            } else {
                start = hop + a.rnd.nextInt(max - hop + 1);
                step = -hop;
            }
            answer = start + step;
            first = true;
            busy = false;
            line.frog = start;
            line.trail = -1;
            line.invalidate();
            sum.setText(start + (add ? " + " : " − ") + hop + " = ?");
            prog.setText("Hop " + (n + 1) + " of " + ROUNDS);
            a.speaker.say("The frog is on " + start + ". " + (add ? "Hop forward " : "Hop back ") + hop + ". Where will it land?");
        }

        private void tapped(final int target) {
            if (busy) return;
            busy = true;
            final int dir = target >= line.frog ? 1 : -1, hops = Math.abs(target - start);
            line.frog = start;
            line.trail = start;
            for (int k = 1; k <= hops; k++) {
                final int pos = start + dir * k, count = k;
                a.later(420L * k, () -> {
                    line.frog = pos;
                    line.invalidate();
                    a.speaker.say(String.valueOf(count));
                });
            }
            a.later(420L * hops + 500, () -> {
                if (target == answer) {
                    a.speaker.good();
                    a.speaker.say("Yes! " + sum.getText().toString().replace("?", String.valueOf(answer)).replace("−", "minus"));
                    sum.setText(sum.getText().toString().replace("?", String.valueOf(answer)));
                    if (first) {
                        won++;
                        a.addStars(1);
                    }
                    a.confetti();
                    n++;
                    a.later(2200, this::next);
                } else {
                    first = false;
                    a.speaker.say("That was " + hops + " hops. We need " + Math.abs(step) + " hops " + (step > 0 ? "forward" : "back") + ". Try again!");
                    a.later(2600, () -> {
                        line.frog = start;
                        line.trail = -1;
                        line.invalidate();
                        busy = false;
                    });
                }
            });
        }
    }

    interface Tap {
        void on(int number);
    }

    /** A number line 0..max with a frog; tap a number to send the frog there. */
    private static final class Line extends View {
        private final int max;
        private final Tap tap;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int frog, trail = -1;

        Line(Context c, int max, Tap tap) {
            super(c);
            this.max = max;
            this.tap = tap;
            p.setTextAlign(Paint.Align.CENTER);
            setContentDescription("Number line");
        }

        private float xOf(int v) {
            float pad = getWidth() * 0.05f;
            return pad + (getWidth() - 2 * pad) * v / max;
        }

        @Override
        protected void onDraw(Canvas c) {
            float y = getHeight() * 0.62f, d = getResources().getDisplayMetrics().density;
            p.setColor(Color.WHITE);
            p.setStrokeWidth(4 * d);
            c.drawLine(xOf(0), y, xOf(max), y, p);
            float cell = (xOf(1) - xOf(0));
            p.setTextSize(Math.min(cell * 0.75f, 20 * d));
            for (int v = 0; v <= max; v++) {
                float x = xOf(v);
                p.setStrokeWidth(2 * d);
                c.drawLine(x, y - 8 * d, x, y + 8 * d, p);
                p.setColor(v == frog ? 0xFFFFEB3B : Color.WHITE);
                c.drawText(String.valueOf(v), x, y + 30 * d, p);
                p.setColor(Color.WHITE);
            }
            if (trail >= 0 && trail != frog) {
                // hop arcs from where the frog started
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xFFFFEB3B);
                int dir = frog > trail ? 1 : -1;
                for (int v = trail; v != frog; v += dir) {
                    float x1 = xOf(v), x2 = xOf(v + dir);
                    c.drawArc(Math.min(x1, x2), y - cell * 0.8f, Math.max(x1, x2), y + cell * 0.8f, 180, 180, false, p);
                }
                p.setStyle(Paint.Style.FILL);
            }
            p.setTextSize(Math.max(cell * 1.2f, 26 * d));
            c.drawText("🐸", xOf(frog), y - 12 * d, p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                int v = Math.round((e.getX() - xOf(0)) / (xOf(1) - xOf(0)));
                if (v >= 0 && v <= max) tap.on(v);
                performClick();
            }
            return true;
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }

    // ---- arrays: rows of fruit for times ----

    private static final String[] FRUIT = {"🍎", "🍊", "🍓", "🍌", "🍇", "🍐"};

    private static WordPlay.Q arrayQ(MainActivity a, Random r) {
        int big = a.grade() <= 2 ? 5 : 8;
        int rows = 2 + r.nextInt(big - 1), cols = 2 + r.nextInt(Math.min(6, big - 1));
        String f = FRUIT[r.nextInt(FRUIT.length)];
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) sb.append(f);
            if (i < rows - 1) sb.append('\n');
        }
        int ans = rows * cols;
        WordPlay.Q q = new WordPlay.Q();
        q.visual = sb.toString();
        q.prompt = rows + " rows of " + cols + "  ·  " + rows + " × " + cols + " = ?";
        q.say = rows + " rows of " + cols + ". How many altogether?";
        List<String> opts = new ArrayList<>();
        opts.add(String.valueOf(ans));
        int[] near = {ans + cols, ans - cols, ans + rows, ans - rows, ans + 1, ans - 1, rows + cols};
        for (int v : near) if (v > 0 && !opts.contains(String.valueOf(v)) && opts.size() < 3) opts.add(String.valueOf(v));
        q.options = opts.toArray(new String[0]);
        q.answer = String.valueOf(ans);
        StringBuilder skip = new StringBuilder();
        for (int i = 1; i <= rows; i++) skip.append(i * cols).append(i < rows ? ", " : "");
        q.why = "Count in " + cols + "s: " + skip + ". " + rows + " times " + cols + " is " + ans + ".";
        return q;
    }

    // ---- sharing sweets: dividing ----

    private static final String[] FRIENDS = {"🐻", "🐰", "🐱", "🐶", "🐼"};

    private static final class Share {
        private static final int ROUNDS = 5;
        private final MainActivity a;
        private int n, won, friends, each, left, turn;
        private boolean first;
        private TextView prog, jar, ask;
        private LinearLayout plates, opts;
        private final List<TextView> plateText = new ArrayList<>();
        private int[] got;

        Share(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🍬 Share the sweets", COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 14);
            box.setPadding(p, 0, p, p);
            ask = Ui.text(a, "", 20, Color.WHITE, true);
            box.addView(ask);
            jar = Ui.text(a, "", 30, Ui.INK, false);
            jar.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 22)));
            jar.setPadding(p, p, p, p);
            Ui.click(jar, this::deal);
            LinearLayout.LayoutParams jlp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            jlp.topMargin = Ui.dp(a, 8);
            box.addView(jar, jlp);
            plates = new LinearLayout(a);
            LinearLayout.LayoutParams plp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            plp.topMargin = Ui.dp(a, 12);
            box.addView(plates, plp);
            opts = new LinearLayout(a);
            LinearLayout.LayoutParams olp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            olp.topMargin = Ui.dp(a, 12);
            box.addView(opts, olp);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "Share the sweets", won, ROUNDS, COLOR, () -> a.show(new Share(a).make(), false, COLOR, MainActivity.QUIZ));
                return;
            }
            friends = 2 + a.rnd.nextInt(a.grade() <= 2 ? 2 : 4);
            each = 1 + a.rnd.nextInt(a.grade() <= 2 ? 4 : 6);
            left = friends * each;
            got = new int[friends];
            turn = 0;
            first = true;
            prog.setText("Round " + (n + 1) + " of " + ROUNDS);
            ask.setText(left + " sweets ÷ " + friends + " friends. Tap the jar to give out one sweet at a time!");
            plates.removeAllViews();
            plateText.clear();
            for (int i = 0; i < friends; i++) {
                LinearLayout pl = new LinearLayout(a);
                pl.setOrientation(LinearLayout.VERTICAL);
                pl.setGravity(Gravity.CENTER_HORIZONTAL);
                pl.setBackground(Ui.round(0x33FFFFFF, Ui.dp(a, 16)));
                pl.setPadding(Ui.dp(a, 4), Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 6));
                pl.addView(Ui.text(a, FRIENDS[i], 34, Color.WHITE, false));
                TextView t = Ui.text(a, "", 16, Color.WHITE, false);
                t.setMinLines(3);
                pl.addView(t);
                plateText.add(t);
                plates.addView(pl, Ui.lp(a, 0, Ui.WRAP, 1, 3));
            }
            opts.removeAllViews();
            render();
            a.speaker.say("Share " + left + " sweets between " + friends + " friends.");
        }

        private void render() {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < left; i++) s.append("🍬");
            jar.setText(left == 0 ? "🫙 empty!" : "🫙 " + s);
            for (int i = 0; i < friends; i++) {
                StringBuilder g = new StringBuilder();
                for (int k = 0; k < got[i]; k++) g.append("🍬");
                plateText.get(i).setText(g.toString());
            }
        }

        private void deal() {
            if (left <= 0) return;
            got[turn]++;
            left--;
            turn = (turn + 1) % friends;
            render();
            a.speaker.say(String.valueOf(got[(turn + friends - 1) % friends]));
            if (left == 0) askAnswer();
        }

        private void askAnswer() {
            ask.setText("Everyone has the same! How many sweets does each friend get?");
            a.speaker.say("How many sweets does each friend get?");
            List<Integer> c = new ArrayList<>();
            c.add(each);
            for (int v : new int[]{each + 1, each - 1, each + 2, friends}) if (v > 0 && !c.contains(v) && c.size() < 4) c.add(v);
            Collections.shuffle(c, a.rnd);
            for (final int v : c) {
                final TextView b = Ui.button(a, String.valueOf(v), Color.WHITE, Ui.INK, () -> {
                });
                b.setOnClickListener(x -> pick(b, v));
                opts.addView(b, Ui.lp(a, 0, Ui.WRAP, 1, 4));
            }
        }

        private void pick(TextView b, int v) {
            Ui.bounce(b);
            if (v == each) {
                b.setBackground(Ui.tile(a, 0xFF66BB6A, 22));
                a.speaker.good();
                a.speaker.say(friends * each + " divided by " + friends + " is " + each + ".");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(2400, this::next);
            } else {
                first = false;
                b.setBackground(Ui.tile(a, 0xFFEF9A9A, 22));
                Ui.shake(b);
                a.speaker.say("Count the sweets on one plate.");
            }
        }
    }

    // ---- make 10: ten-frames ----

    private static WordPlay.Q tenQ(Random r) {
        int have = 1 + r.nextInt(9);
        boolean take = r.nextInt(3) == 0;
        WordPlay.Q q = new WordPlay.Q();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            sb.append(i < have ? "🔴" : "⚪");
            if (i == 4) sb.append('\n');
        }
        q.visual = sb.toString();
        int ans;
        if (take) {
            ans = 10 - have;
            q.prompt = "10 − ? = " + have;
            q.say = "Ten take away how many leaves " + have + "?";
        } else {
            ans = 10 - have;
            q.prompt = have + " + ? = 10";
            q.say = have + " and how many make ten?";
        }
        List<String> o = new ArrayList<>();
        o.add(String.valueOf(ans));
        for (int v : new int[]{ans + 1, ans - 1, ans + 2, have}) if (v >= 0 && v <= 10 && !o.contains(String.valueOf(v)) && o.size() < 3) o.add(String.valueOf(v));
        q.options = o.toArray(new String[0]);
        q.answer = String.valueOf(ans);
        q.why = have + " and " + ans + " make 10. Count the white circles!";
        return q;
    }
}
