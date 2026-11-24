package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Telling the time (read a clock, set a clock) and money in rupees (count coins and notes, pay at a pretend shop). */
final class TimeMoney {
    static final int CLOCK_COLOR = 0xFF3949AB;
    static final int MONEY_COLOR = 0xFF00897B;

    private TimeMoney() {
    }

    // ================= time =================

    static Runnable clock(final MainActivity a) {
        return HomeScreen.menu(a, "🕒 Tell the time", CLOCK_COLOR,
                new String[]{"🕒  What time is it?", "✋  Set the clock"},
                new Runnable[]{() -> a.show(new ReadClock(a).make(), false, CLOCK_COLOR, MainActivity.QUIZ),
                        () -> a.show(new SetClock(a).make(), false, CLOCK_COLOR, MainActivity.QUIZ)});
    }

    /** Minutes step for the child's class: o'clock & half past, then quarters, then every 5 minutes. */
    private static int step(MainActivity a) {
        return a.grade() <= 1 ? 30 : a.grade() == 2 ? 15 : 5;
    }

    private static int randomTime(MainActivity a) {
        int s = step(a);
        return a.rnd.nextInt(12) * 60 + a.rnd.nextInt(60 / s) * s;
    }

    static String digital(int total) {
        int h = total / 60 % 12, m = total % 60;
        return (h == 0 ? 12 : h) + ":" + (m < 10 ? "0" : "") + m;
    }

    static String words(int total) {
        int h = total / 60 % 12, m = total % 60;
        int hh = h == 0 ? 12 : h, next = hh % 12 + 1;
        if (m == 0) return hh + " o'clock";
        if (m == 30) return "half past " + hh;
        if (m == 15) return "quarter past " + hh;
        if (m == 45) return "quarter to " + next;
        if (m < 30) return m + " past " + hh;
        return (60 - m) + " to " + next;
    }

    /** An analogue clock. In set mode the child drags the minute hand and the hour hand follows. */
    static final class ClockView extends View {
        int total;
        boolean draggable;
        Runnable onChange;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        ClockView(Context c) {
            super(c);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onMeasure(int w, int h) {
            int size = Math.min(MeasureSpec.getSize(w), MeasureSpec.getSize(h));
            if (MeasureSpec.getMode(h) == MeasureSpec.UNSPECIFIED) size = MeasureSpec.getSize(w);
            setMeasuredDimension(MeasureSpec.getSize(w), size);
        }

        @Override
        protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) - Ui.dp(getContext(), 8);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.WHITE);
            c.drawCircle(cx, cy, r, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * 0.05f);
            p.setColor(0xFFFFB300);
            c.drawCircle(cx, cy, r, p);
            for (int i = 0; i < 60; i++) {
                double ang = Math.toRadians(i * 6);
                float r1 = i % 5 == 0 ? r * 0.86f : r * 0.91f;
                p.setStrokeWidth(i % 5 == 0 ? r * 0.025f : r * 0.01f);
                p.setColor(0xFF90A4AE);
                c.drawLine(cx + (float) Math.sin(ang) * r1, cy - (float) Math.cos(ang) * r1,
                        cx + (float) Math.sin(ang) * r * 0.95f, cy - (float) Math.cos(ang) * r * 0.95f, p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(Ui.INK);
            p.setTextSize(r * 0.17f);
            for (int n = 1; n <= 12; n++) {
                double ang = Math.toRadians(n * 30);
                c.drawText(String.valueOf(n), cx + (float) Math.sin(ang) * r * 0.72f, cy - (float) Math.cos(ang) * r * 0.72f + r * 0.06f, p);
            }
            float hourAng = (total % 720) / 720f * 360f, minAng = (total % 60) / 60f * 360f;
            hand(c, cx, cy, hourAng, r * 0.48f, r * 0.07f, 0xFF37474F);
            hand(c, cx, cy, minAng, r * 0.74f, r * 0.045f, 0xFFE53935);
            p.setColor(0xFF37474F);
            c.drawCircle(cx, cy, r * 0.06f, p);
        }

        private void hand(Canvas c, float cx, float cy, float deg, float len, float width, int color) {
            double ang = Math.toRadians(deg);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(width);
            p.setColor(color);
            c.drawLine(cx, cy, cx + (float) Math.sin(ang) * len, cy - (float) Math.cos(ang) * len, p);
            p.setStyle(Paint.Style.FILL);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (!draggable) return false;
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN || e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                double ang = Math.toDegrees(Math.atan2(e.getX() - getWidth() / 2f, -(e.getY() - getHeight() / 2f)));
                if (ang < 0) ang += 360;
                int min = (int) Math.round(ang / 30.0) * 5 % 60;
                int diff = min - total % 60;
                if (diff > 30) diff -= 60;
                if (diff < -30) diff += 60;
                if (diff != 0) {
                    total = ((total + diff) % 720 + 720) % 720;
                    invalidate();
                    if (onChange != null) onChange.run();
                }
            }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) performClick();
            return true;
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }

    private static final class ReadClock {
        private static final int ROUNDS = 8;
        private final MainActivity a;
        private int n, won, time;
        private boolean first, locked;
        private TextView prog;
        private ClockView clockView;
        private LinearLayout opts;

        ReadClock(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🕒 What time is it?", CLOCK_COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 14);
            box.setPadding(p, 0, p, p);
            clockView = new ClockView(a);
            box.addView(clockView, new LinearLayout.LayoutParams(Ui.MATCH, Ui.dp(a, 270)));
            box.addView(Ui.text(a, "The short hand shows the hour. The long red hand shows the minutes.", 15, Color.WHITE, false));
            opts = new LinearLayout(a);
            opts.setOrientation(LinearLayout.VERTICAL);
            box.addView(opts);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "Tell the time", won, ROUNDS, CLOCK_COLOR, () -> a.show(new ReadClock(a).make(), false, CLOCK_COLOR, MainActivity.QUIZ));
                return;
            }
            time = randomTime(a);
            List<Integer> choices = new ArrayList<>();
            choices.add(time);
            // tricky wrong answers: hands swapped, an hour off, half an hour off
            int[] near = {time + 60, time - 60, time + 30, time - 30, (time % 60) / 5 * 60 + (time / 60 % 12) * 5, time + 120};
            for (int c : near) {
                int v = ((c % 720) + 720) % 720;
                if (v % step(a) != 0 || choices.contains(v)) continue;
                choices.add(v);
                if (choices.size() == 4) break;
            }
            while (choices.size() < 4) {
                int v = randomTime(a);
                if (!choices.contains(v)) choices.add(v);
            }
            Collections.shuffle(choices, a.rnd);
            first = true;
            locked = false;
            clockView.total = time;
            clockView.invalidate();
            Ui.popIn(clockView, 0);
            prog.setText("Look at the clock  ·  " + (n + 1) + " of " + ROUNDS);
            opts.removeAllViews();
            for (int i = 0; i < 4; i += 2) {
                LinearLayout row = new LinearLayout(a);
                for (int k = i; k < i + 2; k++) {
                    final int v = choices.get(k);
                    final TextView b = Ui.button(a, digital(v) + "\n" + words(v), Color.WHITE, Ui.INK, () -> {
                    });
                    b.setTextSize(19);
                    b.setOnClickListener(x -> pick(b, v));
                    row.addView(b, Ui.lp(a, 0, Ui.WRAP, 1, 5));
                }
                opts.addView(row);
            }
            a.speaker.say("What time is it?");
        }

        private void pick(TextView b, int v) {
            Ui.bounce(b);
            if (locked) return;
            if (v == time) {
                locked = true;
                b.setBackground(Ui.tile(a, 0xFF66BB6A, 22));
                a.speaker.good();
                a.speaker.say("Yes! It is " + words(time) + ".");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(2000, this::next);
            } else {
                first = false;
                b.setBackground(Ui.tile(a, 0xFFEF9A9A, 22));
                Ui.shake(b);
                a.speaker.say("Not that one. Look at the short hand first.");
            }
        }
    }

    private static final class SetClock {
        private static final int ROUNDS = 8;
        private final MainActivity a;
        private int n, won, target;
        private boolean first;
        private TextView prog, ask, now;
        private ClockView clockView;

        SetClock(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "✋ Set the clock", CLOCK_COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            ask = Ui.text(a, "", 30, Color.WHITE, true);
            page.addView(ask);
            clockView = new ClockView(a);
            clockView.draggable = true;
            clockView.onChange = this::show;
            LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, 0, 1);
            clp.setMargins(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), 0);
            page.addView(clockView, clp);
            now = Ui.text(a, "", 18, Color.WHITE, true);
            page.addView(now);
            page.addView(Ui.text(a, "Drag the long red hand around. Use the buttons to move the hour.", 14, 0xDDFFFFFF, false));
            LinearLayout row = new LinearLayout(a);
            row.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 14));
            row.addView(PhonicsCourse.tool(a, "◀ hour", () -> move(-60)), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            row.addView(PhonicsCourse.tool(a, "hour ▶", () -> move(60)), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            TextView check = PhonicsCourse.tool(a, "✅ Check", this::check);
            check.setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 14)));
            row.addView(check, Ui.lp(a, 0, Ui.dp(a, 52), 1.2f, 3));
            page.addView(row);
            page.post(this::next);
            return page;
        }

        private void move(int d) {
            clockView.total = ((clockView.total + d) % 720 + 720) % 720;
            clockView.invalidate();
            show();
        }

        private void show() {
            now.setText("Your clock: " + digital(clockView.total));
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "Set the clock", won, ROUNDS, CLOCK_COLOR, () -> a.show(new SetClock(a).make(), false, CLOCK_COLOR, MainActivity.QUIZ));
                return;
            }
            target = randomTime(a);
            clockView.total = target == 0 ? 6 * 60 : 0;
            clockView.invalidate();
            first = true;
            ask.setText(digital(target) + "  ·  " + words(target));
            prog.setText("Make the clock show  ·  " + (n + 1) + " of " + ROUNDS);
            show();
            a.speaker.say("Make the clock show " + words(target) + ".");
        }

        private void check() {
            if (clockView.total == target) {
                a.speaker.good();
                a.speaker.say("Yes! " + words(target) + ".");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(1800, this::next);
            } else {
                first = false;
                Ui.shake(clockView);
                boolean hourOk = clockView.total / 60 == target / 60, minOk = clockView.total % 60 == target % 60;
                a.speaker.say(minOk ? "The long hand is right. Now move the hour." : hourOk ? "The hour is right. Now move the long hand."
                        : "Not yet. Move the long hand first.");
            }
        }
    }

    // ================= money (Indian rupees) =================

    static Runnable money(final MainActivity a) {
        return HomeScreen.menu(a, "💰 Money", MONEY_COLOR,
                new String[]{"🪙  Count the money", "🛒  Shop: pay the right amount"},
                new Runnable[]{() -> a.show(new Count(a).make(), false, MONEY_COLOR, MainActivity.QUIZ),
                        () -> a.show(new Shop(a).make(), false, MONEY_COLOR, MainActivity.QUIZ)});
    }

    /** Coins and notes the child may use, by class. */
    private static int[] purse(MainActivity a) {
        if (a.grade() == 0) return new int[]{1, 2, 5};
        if (a.grade() == 1) return new int[]{1, 2, 5, 10};
        if (a.grade() == 2) return new int[]{1, 2, 5, 10, 20, 50};
        return new int[]{1, 2, 5, 10, 20, 50, 100};
    }

    private static int maxTotal(MainActivity a) {
        return a.grade() == 0 ? 10 : a.grade() == 1 ? 30 : a.grade() == 2 ? 100 : 200;
    }

    /** ₹1, ₹2, ₹5 and ₹10 are coins; ₹20 and up are notes (₹20 is also a coin, but children see the note more). */
    static TextView piece(MainActivity a, int v) {
        TextView t = Ui.text(a, "₹" + v, v >= 20 ? 20 : v >= 10 ? 18 : 17, Ui.INK, true);
        GradientDrawable g = new GradientDrawable();
        if (v >= 20) {
            g.setColor(v == 20 ? 0xFFDCE775 : v == 50 ? 0xFF80DEEA : 0xFFB39DDB);
            g.setCornerRadius(Ui.dp(a, 6));
            g.setStroke(Ui.dp(a, 2), 0x55000000);
            t.setMinWidth(Ui.dp(a, 92));
            t.setMinHeight(Ui.dp(a, 48));
        } else {
            g.setShape(GradientDrawable.OVAL);
            g.setColor(v == 5 ? 0xFFFFCA28 : v == 10 ? 0xFFFFE082 : 0xFFCFD8DC);
            g.setStroke(Ui.dp(a, v == 10 ? 5 : 2), v == 10 ? 0xFFB0BEC5 : 0x55000000);
            int s = Ui.dp(a, v == 1 ? 52 : v == 2 ? 56 : v == 5 ? 58 : 62);
            t.setMinWidth(s);
            t.setMinHeight(s);
            t.setWidth(s);
            t.setHeight(s);
        }
        t.setBackground(g);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private static String say(int v) {
        return v + (v == 1 ? " rupee" : " rupees");
    }

    private static final class Count {
        private static final int ROUNDS = 8;
        private final MainActivity a;
        private int n, won, total;
        private boolean first, locked;
        private TextView prog;
        private FlowLayout table;
        private LinearLayout opts;

        Count(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🪙 Count the money", MONEY_COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 14);
            box.setPadding(p, 0, p, p);
            table = new FlowLayout(a);
            table.setPadding(p, p, p, p);
            table.setBackground(Ui.round(0xFF6D4C41, Ui.dp(a, 22)));
            table.setMinimumHeight(Ui.dp(a, 150));
            box.addView(table);
            box.addView(Ui.text(a, "How much money is this?", 20, Color.WHITE, true));
            opts = new LinearLayout(a);
            opts.setOrientation(LinearLayout.VERTICAL);
            box.addView(opts);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "Count the money", won, ROUNDS, MONEY_COLOR, () -> a.show(new Count(a).make(), false, MONEY_COLOR, MainActivity.QUIZ));
                return;
            }
            int[] kinds = purse(a);
            int max = maxTotal(a), pieces = 2 + a.rnd.nextInt(a.grade() == 0 ? 2 : 4);
            List<Integer> got = new ArrayList<>();
            total = 0;
            for (int i = 0; i < pieces; i++) {
                int v = kinds[a.rnd.nextInt(kinds.length)];
                if (total + v > max) continue;
                got.add(v);
                total += v;
            }
            if (got.isEmpty()) {
                got.add(kinds[0]);
                total = kinds[0];
            }
            Collections.sort(got, Collections.reverseOrder());
            table.removeAllViews();
            for (int k = 0; k < got.size(); k++) {
                TextView t = piece(a, got.get(k));
                table.addView(t);
                Ui.popIn(t, 80L * k);
            }
            List<Integer> choices = new ArrayList<>();
            choices.add(total);
            int[] near = {total + 1, total - 1, total + 2, total + 5, total - 5, total + 10, total - 10};
            List<Integer> nearList = new ArrayList<>();
            for (int v : near) nearList.add(v);
            Collections.shuffle(nearList, a.rnd);
            for (int v : nearList) {
                if (v > 0 && !choices.contains(v)) choices.add(v);
                if (choices.size() == 4) break;
            }
            Collections.shuffle(choices, a.rnd);
            first = true;
            locked = false;
            prog.setText("Add up the coins and notes  ·  " + (n + 1) + " of " + ROUNDS);
            opts.removeAllViews();
            LinearLayout row = new LinearLayout(a);
            for (final int v : choices) {
                final TextView b = Ui.button(a, "₹" + v, Color.WHITE, Ui.INK, () -> {
                });
                b.setOnClickListener(x -> pick(b, v));
                row.addView(b, Ui.lp(a, 0, Ui.WRAP, 1, 4));
            }
            opts.addView(row);
            a.speaker.say("How much money is this?");
        }

        private void pick(TextView b, int v) {
            Ui.bounce(b);
            if (locked) return;
            if (v == total) {
                locked = true;
                b.setBackground(Ui.tile(a, 0xFF66BB6A, 22));
                a.speaker.good();
                a.speaker.say("Yes! " + say(total) + ".");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(1700, this::next);
            } else {
                first = false;
                b.setBackground(Ui.tile(a, 0xFFEF9A9A, 22));
                Ui.shake(b);
                a.speaker.say("Count again. Start with the biggest one.");
            }
        }
    }

    private static final String[][] SHOP = {{"🍌", "a banana"}, {"🍎", "an apple"}, {"🥛", "milk"}, {"✏️", "a pencil"}, {"📒", "a notebook"},
            {"🎈", "a balloon"}, {"🍦", "an ice cream"}, {"🧃", "a juice"}, {"🍪", "biscuits"}, {"🧸", "a teddy"}, {"⚽", "a ball"}, {"🪁", "a kite"}};

    private static final class Shop {
        private static final int ROUNDS = 6;
        private final MainActivity a;
        private final List<Integer> paid = new ArrayList<>();
        private int n, won, price;
        private boolean first;
        private TextView prog, item, sum;
        private FlowLayout tray;

        Shop(MainActivity a) {
            this.a = a;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🛒 Shop", MONEY_COLOR);
            prog = Ui.text(a, "", 16, Color.WHITE, true);
            page.addView(prog);
            LinearLayout box = new LinearLayout(a);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(a, 14);
            box.setPadding(p, 0, p, p);
            item = Ui.text(a, "", 30, Ui.INK, true);
            item.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 22)));
            item.setPadding(p, p, p, p);
            box.addView(item);
            box.addView(Ui.text(a, "Tap coins and notes to pay. Then tap Pay.", 16, Color.WHITE, true));
            tray = new FlowLayout(a);
            tray.setPadding(p, p, p, p);
            tray.setBackground(Ui.round(0xFF6D4C41, Ui.dp(a, 22)));
            tray.setMinimumHeight(Ui.dp(a, 90));
            LinearLayout.LayoutParams tlp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            tlp.topMargin = Ui.dp(a, 8);
            box.addView(tray, tlp);
            sum = Ui.text(a, "", 24, Color.WHITE, true);
            box.addView(sum);
            box.addView(Ui.text(a, "Your purse", 15, 0xDDFFFFFF, false));
            FlowLayout purse = new FlowLayout(a);
            purse.setPadding(p, Ui.dp(a, 6), p, p);
            for (final int v : purse(a)) {
                TextView t = piece(a, v);
                Ui.click(t, () -> add(v));
                purse.addView(t);
            }
            box.addView(purse);
            LinearLayout row = new LinearLayout(a);
            row.addView(PhonicsCourse.tool(a, "⌫ Take back", () -> {
                if (!paid.isEmpty()) paid.remove(paid.size() - 1);
                render();
            }), Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            TextView pay = PhonicsCourse.tool(a, "✅ Pay", this::pay);
            pay.setBackground(Ui.round(0xFFFFD54F, Ui.dp(a, 14)));
            row.addView(pay, Ui.lp(a, 0, Ui.dp(a, 52), 1, 3));
            box.addView(row);
            ScrollView sv = new ScrollView(a);
            sv.addView(box);
            page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
            page.post(this::next);
            return page;
        }

        private void add(int v) {
            if (paid.size() >= 20) return;
            paid.add(v);
            a.speaker.say(say(v));
            render();
        }

        private int paidTotal() {
            int s = 0;
            for (int v : paid) s += v;
            return s;
        }

        private void render() {
            tray.removeAllViews();
            for (int v : paid) tray.addView(piece(a, v));
            sum.setText("You gave ₹" + paidTotal() + "  ·  price ₹" + price);
        }

        private void next() {
            if (n >= ROUNDS) {
                QuizScreen.result(a, "Shop", won, ROUNDS, MONEY_COLOR, () -> a.show(new Shop(a).make(), false, MONEY_COLOR, MainActivity.QUIZ));
                return;
            }
            String[] it = SHOP[a.rnd.nextInt(SHOP.length)];
            int max = maxTotal(a);
            price = a.grade() == 0 ? 1 + a.rnd.nextInt(max) : 2 + a.rnd.nextInt(max - 1);
            paid.clear();
            first = true;
            item.setText(it[0] + "  " + it[1].replaceFirst("^(a|an) ", "") + "\n₹" + price);
            Ui.popIn(item, 0);
            prog.setText("Customer " + (n + 1) + " of " + ROUNDS);
            render();
            a.speaker.say(it[1] + " costs " + say(price) + ". Pay " + say(price) + ".");
        }

        private void pay() {
            int s = paidTotal();
            if (s == price) {
                a.speaker.good();
                a.speaker.say("Thank you! That is exactly " + say(price) + ".");
                if (first) {
                    won++;
                    a.addStars(1);
                }
                a.confetti();
                n++;
                a.later(1900, this::next);
            } else {
                first = false;
                Ui.shake(tray);
                a.speaker.say(s < price ? "Not enough. You need " + say(price - s) + " more." : "Too much! Take back " + say(s - price) + ".");
            }
        }
    }
}
