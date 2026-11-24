package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Code the robot: put arrow blocks in order, press Run, and the robot follows them to collect every star without
 * bumping into rocks. Tapping a block in the program repeats it (×2 … ×5) — a first taste of loops. Later levels
 * allow only a few blocks, so repeats are needed.
 */
final class CodeRobot {
    static final int COLOR = 0xFF455A64;

    /** First line: most blocks allowed. Then a 6×6 map: R robot, * star, # rock, . empty. */
    private static final String[][] LEVELS = {
            {"3", "......", "......", "R..*..", "......", "......", "......"},
            {"3", "..R...", "......", "......", "..*...", "......", "......"},
            {"4", "R.....", "......", "......", "...*..", "......", "......"},
            {"4", "......", "R.#.*.", "......", "......", "......", "......"},
            {"5", "R.....", ".#....", "...*..", "......", "...*..", "......"},
            {"5", "......", ".R.#*.", ".#.#..", "......", "......", "......"},
            {"6", "R#....", ".#.##.", ".#..#.", "...#*.", "##....", "......"},
            {"2", "......", "......", "R....*", "......", "......", "......"},
            {"2", "R.....", "......", "......", "......", "......", ".....*"},
            {"4", "......", "*##..R", "..#...", "......", "......", "......"},
            {"4", "R..*..", "####..", "......", "......", ".*....", "......"},
            {"7", "R....#", "####.#", "*.#..#", ".##.##", "....*.", "......"}};

    private static final String[] ARROWS = {"⬆️", "➡️", "⬇️", "⬅️"};
    private static final int[] DX = {0, 1, 0, -1}, DY = {-1, 0, 1, 0};

    private CodeRobot() {
    }

    static Runnable open(final MainActivity a) {
        return () -> a.show(new Game(a, Math.min(LEVELS.length - 1, a.prefs.getInt("code_level", 0))).make(), false, COLOR, MainActivity.LEARN);
    }

    private static final class Game {
        private final MainActivity a;
        private final int level, max;
        private final char[][] map = new char[6][6];
        private final List<int[]> prog = new ArrayList<>(); // {direction, repeat}
        private int sx, sy, run;
        private boolean busy;
        private Board board;
        private FlowLayout code;
        private TextView info;

        Game(MainActivity a, int level) {
            this.a = a;
            this.level = level;
            this.max = Integer.parseInt(LEVELS[level][0]);
            reset();
        }

        private void reset() {
            for (int y = 0; y < 6; y++)
                for (int x = 0; x < 6; x++) {
                    char ch = LEVELS[level][y + 1].charAt(x);
                    if (ch == 'R') {
                        sx = x;
                        sy = y;
                        ch = '.';
                    }
                    map[y][x] = ch;
                }
        }

        View make() {
            LinearLayout page = WordPlay.page(a, "🤖 Code the robot · " + (level + 1), COLOR);
            info = Ui.text(a, "", 16, Color.WHITE, true);
            info.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 4));
            page.addView(info);
            board = new Board(a, this);
            LinearLayout.LayoutParams blp = Ui.lp(Ui.MATCH, 0, 1);
            blp.setMargins(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(board, blp);

            code = new FlowLayout(a);
            code.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
            code.setBackground(Ui.round(0x33FFFFFF, Ui.dp(a, 16)));
            code.setMinimumHeight(Ui.dp(a, 64));
            LinearLayout.LayoutParams clp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            clp.setMargins(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 6));
            page.addView(code, clp);

            LinearLayout pal = new LinearLayout(a);
            pal.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), 0);
            for (int d = 0; d < 4; d++) {
                final int dir = d;
                TextView t = Ui.text(a, ARROWS[d], 30, Ui.INK, false);
                t.setBackground(Ui.tile(a, 0xFFFFD54F, 14));
                t.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 12));
                t.setContentDescription(new String[]{"up", "right", "down", "left"}[d]);
                Ui.click(t, () -> add(dir));
                pal.addView(t, Ui.lp(a, 0, Ui.WRAP, 1, 3));
            }
            page.addView(pal);
            LinearLayout row = new LinearLayout(a);
            row.setPadding(Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 14));
            TextView go = PhonicsCourse.tool(a, "▶ Run", this::runCode);
            go.setBackground(Ui.round(0xFF66BB6A, Ui.dp(a, 14)));
            row.addView(go, Ui.lp(a, 0, Ui.dp(a, 52), 1.4f, 3));
            row.addView(PhonicsCourse.tool(a, "⌫", () -> {
                if (!busy && !prog.isEmpty()) prog.remove(prog.size() - 1);
                render();
            }), Ui.lp(a, 0, Ui.dp(a, 52), 0.7f, 3));
            row.addView(PhonicsCourse.tool(a, "🗑", () -> {
                if (busy) return;
                prog.clear();
                render();
            }), Ui.lp(a, 0, Ui.dp(a, 52), 0.7f, 3));
            row.addView(PhonicsCourse.tool(a, "📋 Levels", this::levels), Ui.lp(a, 0, Ui.dp(a, 52), 1.2f, 3));
            page.addView(row);
            page.post(() -> {
                render();
                a.speaker.say(level == 0 ? "Help the robot get the star. Tap the arrows to make a program, then press run."
                        : max <= 2 ? "Only " + max + " blocks! Tap a block to make it repeat." : "Collect all the stars!");
            });
            return page;
        }

        private void add(int dir) {
            if (busy) return;
            if (prog.size() >= max) {
                a.speaker.say("Only " + max + " blocks. Tap a block to repeat it.");
                Ui.shake(code);
                return;
            }
            prog.add(new int[]{dir, 1});
            render();
        }

        private void render() {
            code.removeAllViews();
            for (int i = 0; i < prog.size(); i++) {
                final int[] b = prog.get(i);
                TextView t = Ui.text(a, ARROWS[b[0]] + (b[1] > 1 ? " ×" + b[1] : ""), 24, Ui.INK, true);
                t.setBackground(Ui.tile(a, b[1] > 1 ? 0xFFFFB74D : 0xFFFFD54F, 12));
                t.setPadding(Ui.dp(a, 10), Ui.dp(a, 4), Ui.dp(a, 10), Ui.dp(a, 10));
                Ui.click(t, () -> {
                    if (busy) return;
                    b[1] = b[1] % 5 + 1;
                    render();
                    a.speaker.say(b[1] == 1 ? "once" : "repeat " + b[1] + " times");
                });
                code.addView(t);
            }
            if (prog.isEmpty()) code.addView(Ui.text(a, "Your program goes here", 15, 0xCCFFFFFF, false));
            info.setText("Blocks " + prog.size() + " / " + max + "   ·   tap a block to repeat it");
        }

        private void runCode() {
            if (busy || prog.isEmpty()) return;
            busy = true;
            final int r = ++run;
            reset();
            board.rx = sx;
            board.ry = sy;
            board.invalidate();
            final List<Integer> steps = new ArrayList<>();
            for (int[] b : prog) for (int k = 0; k < b[1]; k++) steps.add(b[0]);
            for (int i = 0; i <= steps.size(); i++) {
                final int k = i;
                a.later(380L * (i + 1), () -> {
                    if (r != run || !busy) return;
                    if (k == steps.size()) {
                        finish();
                        return;
                    }
                    int d = steps.get(k);
                    int nx = board.rx + DX[d], ny = board.ry + DY[d];
                    if (nx < 0 || ny < 0 || nx > 5 || ny > 5 || map[ny][nx] == '#') {
                        busy = false;
                        Ui.shake(board);
                        a.speaker.bad();
                        a.speaker.say("Bump! Fix your program and try again.");
                        info.setText("💥 Bump! Change a block and press Run again");
                        return;
                    }
                    board.rx = nx;
                    board.ry = ny;
                    if (map[ny][nx] == '*') {
                        map[ny][nx] = '.';
                        a.speaker.good();
                    }
                    board.invalidate();
                });
            }
        }

        private void finish() {
            busy = false;
            for (char[] row : map) for (char ch : row) if (ch == '*') {
                a.speaker.say("Not all the stars yet. Add more blocks!");
                info.setText("Some stars are left. Try again!");
                return;
            }
            a.confetti();
            a.addStars(2);
            if (a.prefs.getInt("code_level", 0) <= level) a.prefs.edit().putInt("code_level", Math.min(LEVELS.length - 1, level + 1)).apply();
            if (level + 1 < LEVELS.length) {
                a.speaker.say("You did it! Next level.");
                info.setText("🎉 You did it!");
                a.later(2200, () -> a.show(new Game(a, level + 1).make(), false, COLOR, MainActivity.LEARN));
            } else {
                a.speaker.say("Amazing! You finished every level!");
                info.setText("🏆 You finished every level!");
            }
        }

        private void levels() {
            int open = a.prefs.getInt("code_level", 0);
            String[] labels = new String[LEVELS.length];
            Runnable[] go = new Runnable[LEVELS.length];
            for (int i = 0; i < LEVELS.length; i++) {
                final int k = i;
                labels[i] = (i <= open ? (i < open ? "⭐ " : "🔓 ") : "🔒 ") + "Level " + (i + 1) + "  ·  up to " + LEVELS[i][0] + " blocks";
                go[i] = i <= open ? () -> a.show(new Game(a, k).make(), false, COLOR, MainActivity.LEARN)
                        : () -> Toast.makeText(a, "Finish level " + k + " first", Toast.LENGTH_SHORT).show();
            }
            HomeScreen.menu(a, "🤖 Robot levels", COLOR, labels, go).run();
        }
    }

    private static final class Board extends View {
        private final Game g;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        int rx, ry;

        Board(Context c, Game g) {
            super(c);
            this.g = g;
            rx = g.sx;
            ry = g.sy;
            p.setTextAlign(Paint.Align.CENTER);
            setContentDescription("Robot map");
        }

        @Override
        protected void onDraw(Canvas c) {
            float size = Math.min(getWidth(), getHeight()), cell = size / 6f;
            float ox = (getWidth() - size) / 2f, oy = (getHeight() - size) / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setTextSize(cell * 0.62f);
            for (int y = 0; y < 6; y++)
                for (int x = 0; x < 6; x++) {
                    rect.set(ox + x * cell + 2, oy + y * cell + 2, ox + (x + 1) * cell - 2, oy + (y + 1) * cell - 2);
                    p.setColor((x + y) % 2 == 0 ? 0xFFC5E1A5 : 0xFFAED581);
                    c.drawRoundRect(rect, cell * 0.12f, cell * 0.12f, p);
                    char ch = g.map[y][x];
                    String s = ch == '#' ? "🪨" : ch == '*' ? "⭐" : null;
                    if (s != null) c.drawText(s, rect.centerX(), rect.centerY() + cell * 0.22f, p);
                }
            float cx = ox + rx * cell + cell / 2, cy = oy + ry * cell + cell / 2;
            p.setColor(Color.WHITE);
            c.drawText("🤖", cx, cy + cell * 0.22f, p);
        }
    }
}
