package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * The "glass" look: screens get a soft, colourful backdrop and buttons and tiles become see-through glass with a
 * shine on top. On Android 12 and newer the backdrop is made with real blur (RenderEffect); older phones get the same
 * look drawn with soft gradients. A parent can switch between Glass and Classic.
 */
final class Glass {
    /** Android 12 (API 31) added the blur used for the backdrop. */
    static final boolean REAL_BLUR = Build.VERSION.SDK_INT >= 31;
    static boolean on;

    private Glass() {
    }

    /** Default: on where the phone can blur, off on older phones (they can still turn it on). */
    static void init(MainActivity a) {
        on = a.prefs.getBoolean("glass", REAL_BLUR);
    }

    /** Called for every new screen: swaps a plain page colour for the glass backdrop. */
    static void dress(FrameLayout root, View page) {
        if (!on || !(page.getBackground() instanceof ColorDrawable)) return;
        int color = ((ColorDrawable) page.getBackground()).getColor();
        if (Color.alpha(color) != 255) return;
        if (REAL_BLUR) {
            View blobs = new View(page.getContext());
            blobs.setBackground(new Backdrop(page.getContext(), color, true));
            float r = Ui.dp(page.getContext(), 48);
            blobs.setRenderEffect(RenderEffect.createBlurEffect(r, r, Shader.TileMode.MIRROR));
            View base = new View(page.getContext());
            base.setBackgroundColor(color);
            root.addView(base, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            root.addView(blobs, 1, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            page.setBackground(null);
        } else {
            page.setBackground(new Backdrop(page.getContext(), color, false));
        }
    }

    static Drawable tile(Context c, int color, float radiusDp) {
        return new Pane(c, color, Ui.dp(c, radiusDp), Ui.dp(c, 4));
    }

    /** A glass bar (no corners, no lip), for the home header. */
    static Drawable bar(Context c, int color) {
        return new Pane(c, color, 0, 0);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    static int mix(int a, int b, float t) {
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * t);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * t);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t);
        return Color.rgb(r, g, bl);
    }

    private static int hueShift(int color, float deg, float satMul, float valMul) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hsv[0] = (hsv[0] + deg + 360) % 360;
        hsv[1] = Math.min(1f, hsv[1] * satMul);
        hsv[2] = Math.min(1f, hsv[2] * valMul);
        return Color.HSVToColor(hsv);
    }

    /** A see-through glass face: tinted body, a darker lip below, a shine on the top half and a bright rim. */
    private static final class Pane extends Drawable {
        private final int color;
        private final float radius, lip, rim;
        private final boolean frosted;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), shine = new Paint(Paint.ANTI_ALIAS_FLAG),
                edge = new Paint(Paint.ANTI_ALIAS_FLAG), under = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF all = new RectF(), body = new RectF();
        private final Path clip = new Path();
        private int alpha = 255;

        Pane(Context c, int color, float radius, float lip) {
            this.color = color;
            this.radius = radius;
            this.lip = lip;
            this.rim = Ui.dp(c, 1.4f);
            // white (and near-white) faces become frosted glass; coloured faces stay mostly solid so labels read well
            frosted = Color.red(color) > 230 && Color.green(color) > 230 && Color.blue(color) > 230;
            edge.setStyle(Paint.Style.STROKE);
            edge.setStrokeWidth(rim);
            under.setColor(withAlpha(frosted ? 0xFF90A4AE : Ui.darker(color), frosted ? 0x70 : 0xD0));
        }

        @Override
        protected void onBoundsChange(Rect b) {
            all.set(b);
            body.set(b.left, b.top, b.right, b.bottom - lip);
            int top = withAlpha(mix(color, Color.WHITE, frosted ? 0f : 0.22f), frosted ? 0xC8 : 0xEC);
            int bottom = withAlpha(color, frosted ? 0x9C : 0xD4);
            fill.setShader(new LinearGradient(0, body.top, 0, body.bottom, top, bottom, Shader.TileMode.CLAMP));
            shine.setShader(new LinearGradient(0, body.top, 0, body.top + body.height() * 0.55f,
                    0x70FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            edge.setShader(new LinearGradient(0, body.top, 0, body.bottom, 0xE6FFFFFF, 0x33FFFFFF, Shader.TileMode.CLAMP));
            clip.reset();
            clip.addRoundRect(body, radius, radius, Path.Direction.CW);
        }

        @Override
        public void draw(Canvas c) {
            int save = c.saveLayerAlpha(all, alpha);
            if (lip > 0) c.drawRoundRect(all, radius, radius, under);
            c.drawRoundRect(body, radius, radius, fill);
            c.save();
            c.clipPath(clip);
            c.drawRect(body.left, body.top, body.right, body.top + body.height() * 0.55f, shine);
            c.restore();
            float h = rim / 2;
            c.drawRoundRect(body.left + h, body.top + h, body.right - h, body.bottom - h, Math.max(0, radius - h), Math.max(0, radius - h), edge);
            c.restoreToCount(save);
        }

        @Override
        public void setAlpha(int a) {
            alpha = a;
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
            fill.setColorFilter(cf);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** The backdrop: the page colour with big soft colour blobs (solid circles when the view will be blurred). */
    private static final class Backdrop extends Drawable {
        private static final float[][] SPOTS = {{0.12f, 0.08f, 0.55f}, {0.92f, 0.28f, 0.5f}, {0.18f, 0.6f, 0.5f}, {0.88f, 0.86f, 0.55f}, {0.55f, 0.42f, 0.32f}};
        private final int base;
        private final int[] colors;
        private final boolean sharp;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), bg = new Paint();
        private final float minR;

        Backdrop(Context c, int base, boolean sharp) {
            this.base = base;
            this.sharp = sharp;
            this.minR = Ui.dp(c, 120);
            float[] hsv = new float[3];
            Color.colorToHSV(base, hsv);
            if (hsv[2] > 0.9f && hsv[1] < 0.2f) // very light page (home): a pastel rainbow
                colors = new int[]{0xFFD1C4E9, 0xFFB3E5FC, 0xFFC8E6C9, 0xFFFFCCBC, 0xFFF8BBD0};
            else
                colors = new int[]{hueShift(base, 35, 0.9f, 1.25f), hueShift(base, -35, 1f, 1.1f), mix(base, Color.WHITE, 0.45f),
                        hueShift(base, 160, 0.55f, 1.2f), hueShift(base, 0, 0.6f, 1.35f)};
        }

        @Override
        public void draw(Canvas c) {
            Rect b = getBounds();
            if (!sharp) {
                bg.setShader(new LinearGradient(0, b.top, 0, b.bottom, mix(base, Color.WHITE, 0.12f), mix(base, Color.BLACK, 0.06f), Shader.TileMode.CLAMP));
                c.drawRect(b, bg);
            }
            float w = b.width(), h = b.height(), size = Math.max(minR, Math.min(w, h));
            for (int i = 0; i < SPOTS.length; i++) {
                float x = b.left + SPOTS[i][0] * w, y = b.top + SPOTS[i][1] * h, r = SPOTS[i][2] * size;
                if (sharp) {
                    paint.setShader(null);
                    paint.setColor(withAlpha(colors[i], 0xB4));
                } else {
                    paint.setShader(new RadialGradient(x, y, r, withAlpha(colors[i], 0xB0), withAlpha(colors[i], 0), Shader.TileMode.CLAMP));
                }
                c.drawCircle(x, y, r, paint);
            }
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return sharp ? PixelFormat.TRANSLUCENT : PixelFormat.OPAQUE;
        }
    }
}
