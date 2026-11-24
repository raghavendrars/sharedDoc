package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Word search: find the hidden words by dragging across them. Across and down; older children also get diagonals. */
final class WordSearch {
    static final int COLOR = 0xFF6A1B9A;

    /** theme, then word|picture. */
    private static final String[][] THEMES = {
            {"🐾 Animals", "cat|🐱", "dog|🐶", "pig|🐷", "hen|🐔", "cow|🐄", "fox|🦊", "bat|🦇", "owl|🦉", "ant|🐜", "bee|🐝", "duck|🦆",
                    "frog|🐸", "lion|🦁", "goat|🐐", "bear|🐻", "fish|🐟"},
            {"🍎 Food", "egg|🥚", "jam|🍯", "pie|🥧", "tea|🍵", "rice|🍚", "milk|🥛", "cake|🎂", "corn|🌽", "pear|🍐", "nut|🥜",
                    "bread|🍞", "mango|🥭", "apple|🍎"},
            {"🎨 Colours", "red|🔴", "blue|🔵", "green|🟢", "black|⚫", "white|⚪", "brown|🟤", "orange|🟠", "yellow|🟡", "purple|🟣"},
            {"🧍 Body", "arm|💪", "leg|🦵", "eye|👁️", "ear|👂", "nose|👃", "hand|✋", "foot|🦶", "lip|👄", "hair|💇", "tooth|🦷"},
            {"👀 Sight words", "the|", "and|", "was|", "you|", "said|", "are|", "they|", "have|", "come|", "like|", "she|", "all|", "one|",
                    "what|"}};

    private WordSearch() {
    }

    static Runnable open(final MainActivity a) {
        String[] labels = new String[THEMES.length];
        Runnable[] go = new Runnable[THEMES.length];
        for (int i = 0; i < THEMES.length; i++) {
            final int t = i;
            labels[i] = THEMES[i][0];
            go[i] = () -> a.show(new Game(a, t).make(), false, COLOR, MainActivity.LEARN);
        }
        return HomeScreen.menu(a, "🔎 Word search", COLOR, labels, go);
    }

    private static final class Game {
        private final MainActivity a;
        private final int theme, size;
        private final boolean diagonal;
        private final List<String[]> words = new ArrayList<>();
        private final List<String> found = new ArrayList<>();
        private char[][] grid;
        private final List<int[]> placed = new ArrayList<>(); // x, y, dx, dy, length
        private LinearLayout list;
        private TextView info;
        private Grid view;

        Game(MainActivity a, int theme) {
            this.a = a;
            this.theme = theme;
            this.size = a.grade() <= 1 ? 6 : a.grade() == 2 ? 7 : 8;
            this.diagonal = a.grade() >= 3;
            build();
        }

        private void build() {
            Random r = a.rnd;
            for (int attempt = 0; attempt < 50; attempt++) {
                List<String[]> pool = new ArrayList<>();
                for (int i = 1; i < THEMES[theme].length; i++) {
                    String[] w = THEMES[theme][i].split("\\|", -1);
                    if (w[0].length() <= size) pool.add(w);
                }
                Collections.shuffle(pool, r);
                int want = size <= 6 ? 4 : size == 7 ? 5 : 6;
                grid = new char[size][size];
                words.clear();
                placed.clear();
                for (String[] w : pool) {
                    if (words.size() == want) break;
                    if (place(w[0], r)) words.add(w);
                }
                if (words.size() == want) break;
            }
            String fill = "abcdefghijklmnoprstuwy";
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++)
                    if (grid[y][x] == 0) grid[y][x] = fill.charAt(r.nextInt(fill.length()));
        }

        private boolean place(String w, Random r) {
            int[][] dirs = diagonal ? new int[][]{{1, 0}, {0, 1}, {1, 1}} : new int[][]{{1, 0}, {0, 1}};
            for (int t = 0; t < 60; t++) {
                int[] d = dirs[r.nextInt(dirs.length)];
                int maxX = size - (d[0] == 1 ? w.length() : 1), maxY = size - (d[1] == 1 ? w.length() : 1);
                if (maxX < 0 || maxY < 0) continue;
                int x = r.nextInt(maxX + 1), y = r.nextInt(maxY + 1);
                boolean ok = true;
                for (int i = 0; i < w.length() && ok; i++) {
                    char c = grid[y + d[1] * i][x + d[0] * i];
                    if (c != 0 && c != w.charAt(i)) ok = false;
                }
                if (!ok) continue;
                for (int i = 0; i < w.length(); i++) grid[y + d[1] * i][x + d[0] * i] = w.charAt(i);
                return true;
            }
            return false;
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🔎 " + THEMES[theme][0].substring(THEMES[theme][0].indexOf(' ') + 1), COLOR);
            info = Ui.text(a, "Drag across a word to circle it", 16, Color.WHITE, true);
            page.addView(info);
            list = new LinearLayout(a);
            list.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4));
            page.addView(list);
            view = new Grid(a, this);
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, 0, 1);
            lp.setMargins(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 14));
            page.addView(view, lp);
            page.post(() -> {
                renderList();
                a.speaker.say("Find " + words.size() + " words.");
            });
            return page;
        }

        private void renderList() {
            list.removeAllViews();
            for (final String[] w : words) {
                boolean got = found.contains(w[0]);
                TextView t = Ui.text(a, (w[1].isEmpty() ? "" : w[1] + "\n") + (got ? "✅ " : "") + w[0], 16, got ? 0xFF2E7D32 : Ui.INK, true);
                t.setBackground(Ui.round(got ? 0xFFC8E6C9 : Color.WHITE, Ui.dp(a, 12)));
                t.setPadding(Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4), Ui.dp(a, 4));
                Ui.click(t, () -> a.speaker.say(w[0]));
                list.addView(t, Ui.lp(a, 0, Ui.WRAP, 1, 3));
            }
        }

        /** The child dragged from (x0,y0) to (x1,y1). */
        void tried(int x0, int y0, int x1, int y1) {
            int dx = Integer.signum(x1 - x0), dy = Integer.signum(y1 - y0);
            int len = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) + 1;
            if (len < 2) return;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < len; i++) sb.append(grid[y0 + dy * i][x0 + dx * i]);
            String s = sb.toString(), back = sb.reverse().toString();
            for (String[] w : words) {
                if (found.contains(w[0]) || !(w[0].equals(s) || w[0].equals(back))) continue;
                found.add(w[0]);
                view.keep(x0, y0, x1, y1);
                a.speaker.good();
                a.speaker.say(w[0] + "!");
                a.addStars(1);
                renderList();
                if (found.size() == words.size()) {
                    info.setText("🎉 You found them all!");
                    a.confetti();
                    a.later(1200, () -> a.speaker.say("You found them all!"));
                    a.later(3200, () -> a.show(new Game(a, theme).make(), false, COLOR, MainActivity.LEARN));
                } else info.setText("Found " + found.size() + " of " + words.size());
                return;
            }
            a.speaker.bad();
        }
    }

    private static final class Grid extends View {
        private static final int[] KEEP = {0x66E53935, 0x661E88E5, 0x6643A047, 0x66FB8C00, 0x668E24AA, 0x66EC407A};
        private final Game g;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), band = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<int[]> kept = new ArrayList<>();
        private final RectF rect = new RectF();
        private int sx = -1, sy, ex, ey;

        Grid(Context c, Game g) {
            super(c);
            this.g = g;
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            band.setStrokeCap(Paint.Cap.ROUND);
            band.setStyle(Paint.Style.STROKE);
            setContentDescription("Word search grid");
        }

        void keep(int x0, int y0, int x1, int y1) {
            kept.add(new int[]{x0, y0, x1, y1});
            invalidate();
        }

        private float cell() {
            return Math.min(getWidth(), getHeight()) / (float) g.size;
        }

        private float ox() {
            return (getWidth() - cell() * g.size) / 2f;
        }

        private float oy() {
            return (getHeight() - cell() * g.size) / 2f;
        }

        @Override
        protected void onDraw(Canvas c) {
            float cell = cell(), ox = ox(), oy = oy();
            p.setColor(Color.WHITE);
            rect.set(ox, oy, ox + cell * g.size, oy + cell * g.size);
            c.drawRoundRect(rect, cell * 0.3f, cell * 0.3f, p);
            band.setStrokeWidth(cell * 0.78f);
            for (int i = 0; i < kept.size(); i++) {
                int[] k = kept.get(i);
                band.setColor(KEEP[i % KEEP.length]);
                c.drawLine(ox + (k[0] + .5f) * cell, oy + (k[1] + .5f) * cell, ox + (k[2] + .5f) * cell, oy + (k[3] + .5f) * cell, band);
            }
            if (sx >= 0) {
                band.setColor(0x88FFD54F);
                c.drawLine(ox + (sx + .5f) * cell, oy + (sy + .5f) * cell, ox + (ex + .5f) * cell, oy + (ey + .5f) * cell, band);
            }
            p.setColor(Ui.INK);
            p.setTextSize(cell * 0.55f);
            for (int y = 0; y < g.size; y++)
                for (int x = 0; x < g.size; x++)
                    c.drawText(String.valueOf(g.grid[y][x]), ox + (x + .5f) * cell, oy + (y + .5f) * cell + cell * 0.19f, p);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float cell = cell();
            int x = (int) Math.floor((e.getX() - ox()) / cell), y = (int) Math.floor((e.getY() - oy()) / cell);
            x = Math.max(0, Math.min(g.size - 1, x));
            y = Math.max(0, Math.min(g.size - 1, y));
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    sx = ex = x;
                    sy = ey = y;
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (sx < 0) break;
                    int dx = x - sx, dy = y - sy;
                    // snap to a straight line: across, down, or (for older children) diagonal
                    if (g.diagonal && Math.abs(Math.abs(dx) - Math.abs(dy)) <= 1 && Math.abs(dx) > 0 && Math.abs(dy) > 0) {
                        int m = Math.min(Math.abs(dx), Math.abs(dy));
                        dx = Integer.signum(dx) * m;
                        dy = Integer.signum(dy) * m;
                    } else if (Math.abs(dx) >= Math.abs(dy)) dy = 0;
                    else dx = 0;
                    ex = sx + dx;
                    ey = sy + dy;
                    break;
                case MotionEvent.ACTION_UP:
                    if (sx >= 0) g.tried(sx, sy, ex, ey);
                    sx = -1;
                    performClick();
                    break;
                default:
                    sx = -1;
            }
            invalidate();
            return true;
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }
}
