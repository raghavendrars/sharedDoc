package com.kidslearn.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Glow doodle: neon, rainbow and sparkle brushes on a dark canvas, mirror and kaleidoscope drawing, undo, and Replay,
 * which draws the whole picture again stroke by stroke like a little film.
 */
final class GlowDoodle {
    static final int COLOR = 0xFF1A237E;
    private static final int[] NEON = {0xFFFF1744, 0xFFFF9100, 0xFFFFEA00, 0xFF00E676, 0xFF00E5FF, 0xFF2979FF, 0xFFD500F9, 0xFFFFFFFF};
    private static final String[] BRUSH = {"💡 Neon", "🌈 Rainbow", "✨ Sparkle"};
    private static final String[] MIRROR = {"🪞 No mirror", "🦋 Mirror", "❄️ Kaleido"};

    private GlowDoodle() {
    }

    static Runnable open(final MainActivity a) {
        return () -> a.show(build(a), false, COLOR, MainActivity.LEARN);
    }

    private static View build(final MainActivity a) {
        LinearLayout page = WordPlay.page(a, "✨ Glow doodle", COLOR);
        final Canvas2 art = new Canvas2(a);
        LinearLayout.LayoutParams alp = Ui.lp(Ui.MATCH, 0, 1);
        alp.setMargins(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 6));
        page.addView(art, alp);

        LinearLayout colors = new LinearLayout(a);
        colors.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 4));
        final List<View> dots = new ArrayList<>();
        for (int i = 0; i < NEON.length; i++) {
            final int k = i;
            final View d = new View(a);
            d.setBackground(Ui.round(NEON[i], Ui.dp(a, 20)));
            Ui.click(d, () -> {
                art.color = NEON[k];
                for (View x : dots) x.setAlpha(x == d ? 1f : 0.45f);
            });
            d.setAlpha(i == 0 ? 1f : 0.45f);
            d.setContentDescription("colour " + (i + 1));
            dots.add(d);
            colors.addView(d, new LinearLayout.LayoutParams(0, Ui.dp(a, 36), 1));
            ((LinearLayout.LayoutParams) d.getLayoutParams()).setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
        }
        page.addView(colors);

        LinearLayout tools = new LinearLayout(a);
        tools.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 4));
        final TextView brush = chip(a, BRUSH[0]);
        Ui.click(brush, () -> {
            art.brush = (art.brush + 1) % BRUSH.length;
            brush.setText(BRUSH[art.brush]);
        });
        final TextView mirror = chip(a, MIRROR[0]);
        Ui.click(mirror, () -> {
            art.mirror = (art.mirror + 1) % MIRROR.length;
            mirror.setText(MIRROR[art.mirror]);
            art.invalidate();
        });
        TextView thick = chip(a, "〰️ Size");
        Ui.click(thick, () -> art.size = art.size >= 3 ? 1 : art.size + 1);
        TextView undo = chip(a, "↩️ Undo");
        Ui.click(undo, art::undo);
        TextView replay = chip(a, "▶ Replay");
        Ui.click(replay, art::replay);
        TextView clear = chip(a, "🗑 Clear");
        Ui.click(clear, art::clear);
        for (TextView t : new TextView[]{brush, mirror, thick, undo, replay, clear}) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.WRAP, Ui.WRAP);
            lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
            tools.addView(t, lp);
        }
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(tools);
        LinearLayout.LayoutParams hlp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
        hlp.bottomMargin = Ui.dp(a, 12);
        page.addView(hs, hlp);
        return page;
    }

    private static TextView chip(MainActivity a, String s) {
        TextView t = Ui.text(a, s, 16, Ui.INK, true);
        t.setBackground(Ui.round(Color.WHITE, Ui.dp(a, 16)));
        t.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        return t;
    }

    private static final class Stroke {
        final int color, brush, mirror;
        final float width;
        final List<float[]> pts = new ArrayList<>();

        Stroke(int color, int brush, int mirror, float width) {
            this.color = color;
            this.brush = brush;
            this.mirror = mirror;
            this.width = width;
        }
    }

    private static final class Canvas2 extends View {
        private final List<Stroke> strokes = new ArrayList<>();
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] hsv = {0, 1, 1};
        private Stroke cur;
        private ValueAnimator anim;
        private int shown = -1; // during replay: how many points to draw in total
        int color = NEON[0], brush, mirror, size = 2;

        Canvas2(Context c) {
            super(c);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            setContentDescription("Drawing area");
        }

        void undo() {
            if (anim != null && anim.isRunning()) return;
            if (!strokes.isEmpty()) strokes.remove(strokes.size() - 1);
            invalidate();
        }

        void clear() {
            if (anim != null) anim.cancel();
            shown = -1;
            strokes.clear();
            invalidate();
        }

        void replay() {
            int total = 0;
            for (Stroke s : strokes) total += s.pts.size();
            if (total == 0) return;
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofInt(0, total);
            anim.setDuration(Math.min(12000, Math.max(1500, total * 12L)));
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(v -> {
                shown = (int) v.getAnimatedValue();
                invalidate();
            });
            anim.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    shown = -1;
                    invalidate();
                }
            });
            anim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (anim != null) anim.cancel();
            super.onDetachedFromWindow();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (shown >= 0) return true;
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    cur = new Stroke(color, brush, mirror, getResources().getDisplayMetrics().density * (3 + size * 3));
                    cur.pts.add(new float[]{x, y});
                    strokes.add(cur);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (cur != null) for (int h = 0; h < e.getHistorySize(); h++) cur.pts.add(new float[]{e.getHistoricalX(h), e.getHistoricalY(h)});
                    if (cur != null) cur.pts.add(new float[]{x, y});
                    break;
                case MotionEvent.ACTION_UP:
                    cur = null;
                    performClick();
                    break;
                default:
                    cur = null;
            }
            invalidate();
            return true;
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawColor(0xFF0B0B1E);
            int budget = shown < 0 ? Integer.MAX_VALUE : shown;
            for (Stroke s : strokes) {
                if (budget <= 0) break;
                int n = Math.min(s.pts.size(), budget);
                budget -= s.pts.size();
                int copies = s.mirror == 0 ? 1 : s.mirror == 1 ? 2 : 4;
                for (int m = 0; m < copies; m++) draw(c, s, n, m);
            }
        }

        private float mx(float x, int m) {
            return (m == 1 || m == 3) ? getWidth() - x : x;
        }

        private float my(float y, int m) {
            return (m == 2 || m == 3) ? getHeight() - y : y;
        }

        private void draw(Canvas c, Stroke s, int n, int m) {
            if (s.brush == 2) {
                // sparkle: little glowing dots and crosses along the line
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < n; i += 3) {
                    float[] q = s.pts.get(i);
                    float x = mx(q[0], m), y = my(q[1], m), r = s.width * (0.3f + ((i * 37) % 10) / 14f);
                    p.setColor(s.color);
                    p.setAlpha(60);
                    c.drawCircle(x, y, r * 2.2f, p);
                    p.setAlpha(255);
                    p.setColor(Color.WHITE);
                    c.drawCircle(x, y, r * 0.5f, p);
                }
                p.setStyle(Paint.Style.STROKE);
                return;
            }
            // neon / rainbow: a wide faint glow, a middle glow, then a bright core
            float[] widths = {s.width * 3.2f, s.width * 1.7f, s.width * 0.6f};
            int[] alphas = {45, 110, 255};
            for (int layer = 0; layer < 3; layer++) {
                p.setStrokeWidth(widths[layer]);
                for (int i = 1; i < n; i++) {
                    float[] a = s.pts.get(i - 1), b = s.pts.get(i);
                    int col = s.color;
                    if (s.brush == 1) {
                        hsv[0] = (i * 4) % 360;
                        col = Color.HSVToColor(hsv);
                    }
                    p.setColor(layer == 2 ? blend(col) : col);
                    p.setAlpha(alphas[layer]);
                    c.drawLine(mx(a[0], m), my(a[1], m), mx(b[0], m), my(b[1], m), p);
                }
                if (n == 1) {
                    float[] q = s.pts.get(0);
                    p.setColor(layer == 2 ? blend(s.color) : s.color);
                    p.setAlpha(alphas[layer]);
                    c.drawPoint(mx(q[0], m), my(q[1], m), p);
                }
            }
        }

        /** The bright centre of a neon line: the colour mixed with white. */
        private static int blend(int c) {
            return Color.rgb((Color.red(c) + 255 * 2) / 3, (Color.green(c) + 255 * 2) / 3, (Color.blue(c) + 255 * 2) / 3);
        }
    }
}
