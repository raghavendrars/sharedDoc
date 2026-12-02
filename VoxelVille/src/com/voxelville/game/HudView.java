package com.voxelville.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** On-screen controls: move joystick (left), drag to look (right), action buttons and a block hotbar. */
final class HudView extends View {
    private static final class Btn {
        float x, y, r;
        String label;
        int pointer = -1;
        boolean visible = true;

        Btn(String label) { this.label = label; }

        boolean hit(float px, float py) {
            return visible && Math.hypot(px - x, py - y) <= r * 1.15f;
        }
    }

    private final Input in;
    private final Bitmap atlas;
    private final float dp;
    private final Runnable onMenu;

    private final Btn jump = new Btn("Jump"), down = new Btn("Down"), brk = new Btn("Break"),
            place = new Btn("Place"), fly = new Btn("Fly"), menu = new Btn("II");
    private final Btn[] buttons = {jump, down, brk, place, fly, menu};
    private final RectF[] slots = new RectF[Blocks.HOTBAR.length];

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), stroke = new Paint(Paint.ANTI_ALIAS_FLAG),
            text = new Paint(Paint.ANTI_ALIAS_FLAG), pixel = new Paint();
    private final Rect src = new Rect();

    private int joyId = -1, lookId = -1;
    private float joyR, joyHomeX, joyHomeY, joyCX, joyCY, knobX, knobY, lastLX, lastLY;
    private String info = "";
    private boolean flying;

    HudView(Context c, Input in, Bitmap atlas, Runnable onMenu) {
        super(c);
        this.in = in;
        this.atlas = atlas;
        this.onMenu = onMenu;
        dp = c.getResources().getDisplayMetrics().density;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(2 * dp);
        text.setColor(Color.WHITE);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        text.setShadowLayer(3 * dp, 0, 1 * dp, 0xAA000000);
        pixel.setFilterBitmap(false);
        for (int i = 0; i < slots.length; i++) slots[i] = new RectF();
    }

    void setInfo(String s, boolean flyingNow) {
        if (!s.equals(info) || flyingNow != flying) {
            info = s;
            flying = flyingNow;
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float r = Math.min(w, h) * 0.085f;
        joyR = Math.min(w, h) * 0.15f;
        joyHomeX = joyR * 1.5f;
        joyHomeY = h - joyR * 1.5f;
        set(jump, w - 1.5f * r, h - 1.5f * r, r);
        set(down, w - 1.5f * r, h - 4.0f * r, r * 0.8f);
        set(place, w - 4.0f * r, h - 1.5f * r, r);
        set(brk, w - 4.0f * r, h - 4.0f * r, r);
        set(fly, w - 1.2f * r, 2.4f * r, r * 0.6f);
        set(menu, 1.2f * r, 1.2f * r, r * 0.6f);
        float s = Math.min(r * 1.25f, (w * 0.46f) / slots.length);
        float left = (w - s * slots.length) / 2f, top = h - s - 8 * dp;
        for (int i = 0; i < slots.length; i++) slots[i].set(left + i * s, top, left + (i + 1) * s, top + s);
    }

    private static void set(Btn b, float x, float y, float r) {
        b.x = x;
        b.y = y;
        b.r = r;
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        down.visible = flying;
        fly.label = flying ? "Walk" : "Fly";

        // Crosshair.
        stroke.setColor(0xDDFFFFFF);
        float ch = 10 * dp;
        c.drawLine(w / 2f - ch, h / 2f, w / 2f + ch, h / 2f, stroke);
        c.drawLine(w / 2f, h / 2f - ch, w / 2f, h / 2f + ch, stroke);

        // Joystick.
        float bx = joyId >= 0 ? joyCX : joyHomeX, by = joyId >= 0 ? joyCY : joyHomeY;
        fill.setColor(0x33FFFFFF);
        c.drawCircle(bx, by, joyR, fill);
        stroke.setColor(0x88FFFFFF);
        c.drawCircle(bx, by, joyR, stroke);
        fill.setColor(0x99FFFFFF);
        c.drawCircle(joyId >= 0 ? knobX : bx, joyId >= 0 ? knobY : by, joyR * 0.42f, fill);

        // Buttons.
        for (Btn b : buttons) {
            if (!b.visible) continue;
            fill.setColor(b.pointer >= 0 ? 0x88FFFFFF : 0x44000000);
            c.drawCircle(b.x, b.y, b.r, fill);
            stroke.setColor(0xAAFFFFFF);
            c.drawCircle(b.x, b.y, b.r, stroke);
            text.setTextSize(b.r * 0.42f);
            c.drawText(b.label, b.x, b.y + b.r * 0.15f, text);
        }

        // Hotbar.
        int sel = in.selected;
        for (int i = 0; i < slots.length; i++) {
            RectF s = slots[i];
            fill.setColor(0x66000000);
            c.drawRect(s, fill);
            int tile = Blocks.tile(Blocks.HOTBAR[i], 2);
            int tx = (tile % TextureAtlas.COLS) * TextureAtlas.TILE, ty = (tile / TextureAtlas.COLS) * TextureAtlas.TILE;
            src.set(tx, ty, tx + TextureAtlas.TILE, ty + TextureAtlas.TILE);
            float pad = s.width() * 0.16f;
            c.drawBitmap(atlas, src, new RectF(s.left + pad, s.top + pad, s.right - pad, s.bottom - pad), pixel);
            stroke.setColor(i == sel ? Color.WHITE : 0x66FFFFFF);
            stroke.setStrokeWidth((i == sel ? 4 : 1.5f) * dp);
            c.drawRect(s, stroke);
            stroke.setStrokeWidth(2 * dp);
        }
        text.setTextSize(13 * dp);
        c.drawText(Blocks.name(Blocks.HOTBAR[sel]), w / 2f, slots[0].top - 6 * dp, text);

        // Time / status text.
        if (info.length() > 0) {
            text.setTextSize(16 * dp);
            float tw = text.measureText(info);
            fill.setColor(0x66000000);
            c.drawRoundRect(new RectF(w / 2f - tw / 2 - 12 * dp, 8 * dp, w / 2f + tw / 2 + 12 * dp, 36 * dp),
                    10 * dp, 10 * dp, fill);
            c.drawText(info, w / 2f, 28 * dp, text);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int i = e.getActionIndex();
                down(e.getPointerId(i), e.getX(i), e.getY(i));
                break;
            }
            case MotionEvent.ACTION_MOVE:
                for (int i = 0; i < e.getPointerCount(); i++) move(e.getPointerId(i), e.getX(i), e.getY(i));
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                up(e.getPointerId(e.getActionIndex()));
                break;
            case MotionEvent.ACTION_CANCEL:
                releaseAll();
                break;
            default:
                break;
        }
        invalidate();
        return true;
    }

    void releaseAll() {
        joyId = lookId = -1;
        for (Btn b : buttons) b.pointer = -1;
        in.releaseAll();
        invalidate();
    }

    private void down(int id, float x, float y) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i].contains(x, y)) {
                in.selected = i;
                return;
            }
        }
        for (Btn b : buttons) {
            if (b.pointer < 0 && b.hit(x, y)) {
                b.pointer = id;
                if (b == jump) in.jump = true;
                else if (b == down) in.down = true;
                else if (b == brk) { in.breakHeld = true; in.pressBreak(); }
                else if (b == place) { in.placeHeld = true; in.pressPlace(); }
                else if (b == fly) in.toggleFly();
                else if (b == menu) onMenu.run();
                return;
            }
        }
        if (x < getWidth() * 0.4f && joyId < 0) {
            joyId = id;
            joyCX = knobX = x;
            joyCY = knobY = y;
            in.moveX = in.moveY = 0;
        } else if (lookId < 0) {
            lookId = id;
            lastLX = x;
            lastLY = y;
        }
    }

    private void move(int id, float x, float y) {
        if (id == joyId) {
            float dx = x - joyCX, dy = y - joyCY;
            float len = (float) Math.hypot(dx, dy);
            if (len > joyR) {
                dx *= joyR / len;
                dy *= joyR / len;
            }
            knobX = joyCX + dx;
            knobY = joyCY + dy;
            in.moveX = dx / joyR;
            in.moveY = -dy / joyR;
        } else if (id == lookId) {
            in.addLook((x - lastLX) / dp, (y - lastLY) / dp);
            lastLX = x;
            lastLY = y;
        }
    }

    private void up(int id) {
        if (id == joyId) {
            joyId = -1;
            in.moveX = in.moveY = 0;
        }
        if (id == lookId) lookId = -1;
        for (Btn b : buttons) {
            if (b.pointer != id) continue;
            b.pointer = -1;
            if (b == jump) in.jump = false;
            else if (b == down) in.down = false;
            else if (b == brk) in.breakHeld = false;
            else if (b == place) in.placeHeld = false;
        }
    }
}
