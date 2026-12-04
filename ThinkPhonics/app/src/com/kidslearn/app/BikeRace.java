package com.kidslearn.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;

/**
 * Bike race: a side-view motocross race over hills and jumps against three rival riders.
 * Right pedal = throttle (in the air it tips the bike back), left pedal = brake (in the air it tips it forward).
 * Land on your wheels; flips in the air earn bonus stars. Four tracks, the Moon one with low gravity.
 */
final class BikeRace {
    static final int COLOR = 0xFFE65100;
    static final String TITLE = "Bike race";
    static final String[] TRACK = {"Green Hills", "Desert Dunes", "Snow Peaks", "Moon Base"};
    static final String[] BLURB = {"Gentle bumps to learn on", "Big sandy jumps", "Steep icy climbs", "Low gravity, huge jumps!"};
    static final int[] SKY = {0xFF64B5F6, 0xFFFFB74D, 0xFF90A4AE, 0xFF0D1B2A};
    static final int[] SKY2 = {0xFFE3F2FD, 0xFFFFF3E0, 0xFFECEFF1, 0xFF1B263B};
    static final int[] GROUND = {0xFF6D4C41, 0xFFD7A75F, 0xFFB0BEC5, 0xFF757575};
    static final int[] TOP = {0xFF43A047, 0xFFFFCC80, 0xFFFFFFFF, 0xFFBDBDBD};
    static final float[] GRAV = {9.8f, 9.8f, 9.8f, 2.4f};
    static final float LENGTH = 700f;
    static final String[] RIVAL = {"Zippy", "Rocket Rani", "Turbo Tom"};
    static final int[] RIVAL_COL = {0xFF8E24AA, 0xFF00897B, 0xFFFDD835};

    private BikeRace() {
    }

    static Runnable open(final MainActivity a) {
        return GameTime.open(a, TITLE, COLOR, () -> menu(a));
    }

    private static View menu(final MainActivity a) {
        LinearLayout page = WordPlay.page(a, "🏍️ " + TITLE, COLOR);
        final TextView timer = Ui.text(a, "", 14, 0xFFFFE0B2, true);
        timer.setGravity(Gravity.CENTER);
        page.addView(timer);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(a, 14);
        list.setPadding(p, p, p, p);
        list.addView(Ui.text(a, "Right pedal: go faster. Left pedal: brake.\nIn the air, the pedals tip the bike back and forward. Land on both wheels!",
                15, Color.WHITE, false));
        int open = a.prefs.getInt("bike_open", 0);
        for (int i = 0; i < TRACK.length; i++) {
            final int t = i;
            boolean locked = i > open;
            int best = a.prefs.getInt("bike_best_" + i, 0);
            String medal = best == 1 ? "🥇" : best == 2 ? "🥈" : best == 3 ? "🥉" : "";
            TextView b = Ui.button(a, (locked ? "🔒 " : "🏁 ") + TRACK[i] + "  " + medal + "\n" + (locked ? "Finish in the top 3 on " + TRACK[i - 1] + " to open" : BLURB[i]),
                    locked ? 0xFFBDBDBD : Color.WHITE, Ui.INK, () -> {
                        if (t <= a.prefs.getInt("bike_open", 0)) a.show(race(a, t), false, COLOR, MainActivity.GAME);
                        else a.speaker.say("Finish in the top three on " + TRACK[t - 1] + " to open this track.");
                    });
            LinearLayout.LayoutParams lp = Ui.lp(Ui.MATCH, Ui.WRAP, 0);
            lp.topMargin = Ui.dp(a, 12);
            list.addView(b, lp);
        }
        ScrollView sv = new ScrollView(a);
        sv.addView(list);
        page.addView(sv, Ui.lp(Ui.MATCH, 0, 1));
        page.post(() -> GameTime.watch(a, timer, null, TITLE, COLOR, () -> menu(a)));
        return page;
    }

    private static View race(final MainActivity a, int track) {
        FrameLayout frame = new FrameLayout(a);
        final Track v = new Track(a, track);
        frame.addView(v, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        LinearLayout bar = Ui.topBar(a, "🏍️ " + TRACK[track]);
        bar.setBackgroundColor(0x55000000);
        frame.addView(bar, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP, Gravity.TOP));
        final TextView timer = Ui.text(a, "", 13, Color.WHITE, true);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(Ui.WRAP, Ui.WRAP, Gravity.TOP | Gravity.END);
        tlp.topMargin = Ui.dp(a, 64);
        tlp.rightMargin = Ui.dp(a, 10);
        frame.addView(timer, tlp);
        a.onLeave(v::stop);
        frame.post(() -> a.resumeHook = v::resume);
        frame.post(() -> GameTime.watch(a, timer, v::stop, TITLE, COLOR, () -> menu(a)));
        return frame;
    }

    /** The race itself, drawn and simulated on a Canvas. */
    static final class Track extends View {
        private final MainActivity a;
        private final int t;
        private final Random rnd;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private RaceView.Engine engine = new RaceView.Engine();
        // terrain: one height every metre
        private final float[] hgt;
        private final float[] coins;
        private final boolean[] got;
        // player
        private float x = 2, y, vx, vy, ang, spin, speed, airRot, crashT, bestFinish;
        private boolean air, gas, brake, done, crashed;
        private int flips, coinCount, place;
        // rivals
        private final float[] rx = new float[3], rv = new float[3], rmax = new float[3];
        private float time, countdown = 3.5f, camX;
        private long last;
        private String banner;
        private float bannerT;
        private boolean running = true;

        Track(MainActivity a, int track) {
            super(a);
            this.a = a;
            this.t = track;
            rnd = new Random(1234 + track * 77L);
            int n = (int) LENGTH + 80;
            hgt = new float[n];
            float amp = 1.5f + track * 0.9f;
            for (int i = 0; i < n; i++) {
                float k = i;
                float h = (float) (amp * Math.sin(k / 23.0) + amp * 0.6 * Math.sin(k / 9.0 + 1) + 0.5 * Math.sin(k / 4.3));
                if (i < 25 || i > LENGTH + 10) h = 0; // flat start and finish
                else if (i < 45) h *= (i - 25) / 20f;
                hgt[i] = h;
            }
            // ramps: a rise then a sudden drop, for jumps
            for (int r = 80; r < LENGTH - 40; r += 60 + rnd.nextInt(40)) {
                float tall = 2.2f + rnd.nextFloat() * (1.5f + track);
                for (int i = 0; i < 12; i++) hgt[r + i] += tall * i / 12f; // then the ground drops away: a jump
            }
            for (int i = 1; i < n - 1; i++) if (Math.abs(hgt[i] - hgt[i - 1]) > 1.6f && hgt[i] > hgt[i - 1]) hgt[i] = hgt[i - 1] + 1.6f;
            coins = new float[(int) (LENGTH / 25)];
            got = new boolean[coins.length];
            for (int i = 0; i < coins.length; i++) coins[i] = 40 + i * 25 + rnd.nextInt(10);
            for (int i = 0; i < 3; i++) {
                rx[i] = 2 - (i + 1) * 0.0f;
                rmax[i] = 10.5f + track * 1.2f + i * 1.0f + rnd.nextFloat();
            }
            y = ground(x);
            engine.start();
            last = SystemClock.uptimeMillis();
        }

        void stop() {
            running = false;
            engine.alive = false;
        }

        /** After the phone was paused: a fresh engine sound and the race carries on. */
        void resume() {
            if (running) return;
            engine = new RaceView.Engine();
            engine.start();
            running = true;
            last = SystemClock.uptimeMillis();
            invalidate();
        }

        float ground(float gx) {
            if (gx <= 0) return hgt[0];
            int i = (int) gx;
            if (i >= hgt.length - 1) return hgt[hgt.length - 1];
            float f = gx - i;
            return hgt[i] * (1 - f) + hgt[i + 1] * f;
        }

        float slope(float gx) {
            return (float) Math.atan2(ground(gx + 0.6f) - ground(gx - 0.6f), 1.2f);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            gas = brake = false;
            int act = e.getActionMasked();
            for (int i = 0; i < e.getPointerCount(); i++) {
                if ((act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_POINTER_UP) && i == e.getActionIndex()) continue;
                if (e.getY(i) < getHeight() * 0.35f) continue;
                if (e.getX(i) > getWidth() / 2f) gas = true;
                else brake = true;
            }
            if (done && act == MotionEvent.ACTION_UP && e.getY() > getHeight() * 0.35f) {
                a.show(race(a, t), false, COLOR, MainActivity.GAME);
            }
            return true;
        }

        private void step(float dt) {
            float g = GRAV[t];
            if (countdown > 0) {
                countdown -= dt;
                if (countdown <= 0) say("Go!");
                return;
            }
            if (!done) time += dt;
            // rivals: ride the ground at their own pace, a bit slower uphill
            for (int i = 0; i < 3; i++) {
                if (rx[i] >= LENGTH) continue;
                float s = slope(rx[i]);
                float want = rmax[i] * (1f - 0.35f * Math.max(0, (float) Math.sin(s)));
                rv[i] += (want - rv[i]) * Math.min(1, dt * 0.8f);
                rx[i] += rv[i] * (float) Math.cos(s) * dt;
            }
            if (crashed) {
                crashT -= dt;
                if (crashT <= 0) { // back on the bike a little behind
                    crashed = false;
                    x = Math.max(2, x - 4);
                    y = ground(x);
                    ang = slope(x);
                    speed = 0;
                    air = false;
                }
                return;
            }
            float maxV = 20f + t * 1.2f;
            if (!air) {
                float s = slope(x);
                float acc = (done ? 0 : gas ? 9f + t * 0.8f : 0) - (brake ? 14f : 0) * Math.signum(speed) - g * (float) Math.sin(s) - 0.028f * speed * Math.abs(speed);
                speed += acc * dt;
                if (!gas && !brake && Math.abs(speed) < 0.3f) speed = 0;
                speed = Math.max(-4f, Math.min(maxV, speed));
                float nvx = speed * (float) Math.cos(s), nvy = speed * (float) Math.sin(s);
                float nx = x + nvx * dt;
                // leave the ground if it falls away faster than we would fall
                float ballisticY = y + nvy * dt - 0.5f * g * dt * dt;
                if (ballisticY > ground(nx) + 0.06f && speed > 6) {
                    air = true;
                    vx = nvx;
                    vy = nvy;
                    airRot = 0;
                    spin = 0;
                } else {
                    x = Math.max(0.5f, nx);
                    y = ground(x);
                    ang += (s - ang) * Math.min(1, dt * 14);
                }
            }
            if (air) {
                vy -= g * dt;
                x += vx * dt;
                y += vy * dt;
                float want = gas ? 3.0f : brake ? -3.0f : 0f;
                // near upright the bike gently levels itself, so short jumps are safe; lean far enough and it flips
                if (Math.abs(ang) < 1.3f) want -= 2.0f * ang;
                spin += (want - spin) * Math.min(1, dt * 5);
                ang += spin * dt;
                airRot += spin * dt;
                float gy = ground(x);
                if (y <= gy) {
                    float s = slope(x);
                    float diff = (float) Math.atan2(Math.sin(ang - s), Math.cos(ang - s));
                    y = gy;
                    air = false;
                    if (Math.abs(diff) > 1.25f) {
                        crash();
                    } else {
                        speed = vx * (float) Math.cos(s) + vy * (float) Math.sin(s);
                        ang = s;
                        int f = (int) Math.floor(Math.abs(airRot) / (2 * Math.PI - 0.6));
                        if (f > 0) {
                            flips += f;
                            a.addStars(f);
                            banner((airRot > 0 ? "Backflip" : "Front flip") + (f > 1 ? " ×" + f : "") + "! ⭐");
                            a.speaker.good();
                        } else if (vy < -12) banner("Big jump!");
                    }
                }
            }
            for (int i = 0; i < coins.length; i++)
                if (!got[i] && Math.abs(coins[i] - x) < 1.2f && Math.abs(ground(coins[i]) + 1.6f - (y + 0.9f)) < 1.6f) {
                    got[i] = true;
                    coinCount++;
                    if (coinCount % 5 == 0) a.addStars(1);
                }
            if (!done && x >= LENGTH) finish();
            engine.rpm = Math.min(1.2f, Math.abs(speed) / maxV + (gas ? 0.15f : 0)) * (air && gas ? 1.15f : 1f);
        }

        private void crash() {
            crashed = true;
            crashT = 1.4f;
            speed = 0;
            banner("Oops! Crash! 💥");
            a.speaker.bad();
        }

        private void finish() {
            done = true;
            place = 1;
            for (float r : rx) if (r >= LENGTH) place++;
            int best = a.prefs.getInt("bike_best_" + t, 0);
            android.content.SharedPreferences.Editor ed = a.prefs.edit();
            if (best == 0 || place < best) ed.putInt("bike_best_" + t, place);
            if (place <= 3 && t + 1 > a.prefs.getInt("bike_open", 0) && t + 1 < TRACK.length) {
                ed.putInt("bike_open", t + 1);
                banner = "New track open: " + TRACK[t + 1] + "!";
            }
            ed.apply();
            int stars = place == 1 ? 5 : place == 2 ? 3 : place == 3 ? 2 : 1;
            a.addStars(stars);
            if (place == 1) a.confetti();
            a.speaker.say(place == 1 ? "You won the race!" : "You came " + RaceGame.ORD[place] + ".");
            bannerT = 99;
            if (banner == null || !banner.startsWith("New")) banner = RaceGame.ORD[place] + " place! ⭐ +" + stars;
        }

        private void banner(String s) {
            banner = s;
            bannerT = 1.6f;
        }

        private void say(String s) {
            a.speaker.say(s);
        }

        @Override
        protected void onDraw(Canvas c) {
            long now = SystemClock.uptimeMillis();
            float dt = Math.min(0.05f, (now - last) / 1000f);
            last = now;
            if (running) {
                // two small steps per frame keep the landing checks steady
                step(dt / 2);
                step(dt / 2);
            }
            if (bannerT > 0 && bannerT < 90) bannerT -= dt;
            float w = getWidth(), h = getHeight();
            float scale = w / 26f; // pixels per metre
            camX += (x + 6 - camX) * Math.min(1, dt * 4);
            float camY = ground(camX) * 0.6f + y * 0.4f;
            float baseY = h * 0.62f;
            // sky
            p.setShader(new LinearGradient(0, 0, 0, h, SKY[t], SKY2[t], Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            if (t == 3) { // stars and the Earth
                p.setColor(Color.WHITE);
                Random sr = new Random(7);
                for (int i = 0; i < 60; i++) c.drawCircle(sr.nextFloat() * w, sr.nextFloat() * h * 0.5f, 2, p);
                p.setTextSize(w * 0.1f);
                c.drawText("🌍", w * 0.75f, h * 0.18f, p);
            } else {
                p.setColor(t == 1 ? 0xFFFFF59D : 0xFFFFEB3B);
                c.drawCircle(w * 0.82f, h * 0.14f, w * 0.06f, p);
            }
            // far hills (parallax)
            p.setColor(t == 3 ? 0x33FFFFFF : 0x40FFFFFF);
            path.reset();
            path.moveTo(0, h);
            for (int sx = 0; sx <= w; sx += 20) path.lineTo(sx, h * 0.5f - (float) (Math.sin((sx + camX * scale * 0.3) / 140.0) * h * 0.06));
            path.lineTo(w, h);
            path.close();
            c.drawPath(path, p);
            // ground
            path.reset();
            float x0 = camX - w / scale / 2 - 1, x1 = camX + w / scale / 2 + 1;
            path.moveTo(sx(x0, scale, w), h);
            for (float gx = x0; gx <= x1; gx += 0.5f) path.lineTo(sx(gx, scale, w), sy(ground(gx), camY, scale, baseY));
            path.lineTo(sx(x1, scale, w), h);
            path.close();
            p.setColor(GROUND[t]);
            c.drawPath(path, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(scale * 0.35f);
            p.setColor(TOP[t]);
            path.reset();
            for (float gx = x0; gx <= x1; gx += 0.5f) {
                float px = sx(gx, scale, w), py = sy(ground(gx), camY, scale, baseY);
                if (gx == x0) path.moveTo(px, py);
                else path.lineTo(px, py);
            }
            c.drawPath(path, p);
            p.setStyle(Paint.Style.FILL);
            // finish line
            float fx = sx(LENGTH, scale, w), fy = sy(ground(LENGTH), camY, scale, baseY);
            for (int k = 0; k < 8; k++) {
                p.setColor(k % 2 == 0 ? Color.BLACK : Color.WHITE);
                c.drawRect(fx - scale * 0.3f, fy - scale * (k + 1) * 0.5f, fx + scale * 0.3f, fy - scale * k * 0.5f, p);
            }
            p.setTextSize(scale * 1.6f);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText("🏁", fx, fy - scale * 4.4f, p);
            // coins
            p.setTextSize(scale * 1.1f);
            for (int i = 0; i < coins.length; i++)
                if (!got[i] && coins[i] > x0 && coins[i] < x1)
                    c.drawText("🪙", sx(coins[i], scale, w), sy(ground(coins[i]) + 1.6f, camY, scale, baseY), p);
            // rivals then the player
            for (int i = 0; i < 3; i++)
                if (rx[i] > x0 - 3 && rx[i] < x1 + 3)
                    bike(c, sx(rx[i], scale, w), sy(ground(rx[i]), camY, scale, baseY), slope(rx[i]), scale, RIVAL_COL[i], 0.75f, false);
            bike(c, sx(x, scale, w), sy(y, camY, scale, baseY), ang, scale, 0xFFE53935, 1f, crashed);
            // pedals
            p.setTextAlign(Paint.Align.CENTER);
            pedal(c, w * 0.16f, h * 0.88f, w * 0.13f, "🛑", brake);
            pedal(c, w * 0.84f, h * 0.88f, w * 0.13f, "⚡", gas);
            // HUD
            int pos = 1;
            for (float r : rx) if (r > x) pos++;
            p.setColor(Color.WHITE);
            p.setTextSize(w * 0.055f);
            p.setTextAlign(Paint.Align.LEFT);
            p.setShadowLayer(4, 0, 2, 0x88000000);
            c.drawText((done ? RaceGame.ORD[place] : RaceGame.ORD[pos]) + " / 4    🪙 " + coinCount + "    🔄 " + flips, w * 0.04f, h * 0.15f, p);
            c.drawText(String.format(java.util.Locale.ROOT, "⏱ %.1f s", time), w * 0.04f, h * 0.2f, p);
            p.setShadowLayer(0, 0, 0, 0);
            // progress bar with everyone on it
            float bx = w * 0.06f, bw = w * 0.88f, by = h * 0.235f;
            p.setColor(0x66FFFFFF);
            c.drawRoundRect(new RectF(bx, by, bx + bw, by + 10), 5, 5, p);
            for (int i = 0; i < 3; i++) {
                p.setColor(RIVAL_COL[i]);
                c.drawCircle(bx + bw * Math.min(1, rx[i] / LENGTH), by + 5, 10, p);
            }
            p.setColor(0xFFE53935);
            c.drawCircle(bx + bw * Math.min(1, x / LENGTH), by + 5, 13, p);
            // countdown / banners
            p.setTextAlign(Paint.Align.CENTER);
            if (countdown > 0) {
                p.setTextSize(w * 0.25f);
                p.setColor(Color.WHITE);
                p.setShadowLayer(8, 0, 4, 0x88000000);
                c.drawText(countdown > 3 ? "Ready" : String.valueOf((int) Math.ceil(countdown)), w / 2, h * 0.42f, p);
                p.setShadowLayer(0, 0, 0, 0);
            }
            if (bannerT > 0 && banner != null) {
                p.setTextSize(w * 0.075f);
                p.setColor(0xFFFFEB3B);
                p.setShadowLayer(6, 0, 3, 0xAA000000);
                c.drawText(banner, w / 2, h * 0.33f, p);
                if (done) {
                    p.setTextSize(w * 0.05f);
                    p.setColor(Color.WHITE);
                    c.drawText("Tap a pedal to race again", w / 2, h * 0.39f, p);
                }
                p.setShadowLayer(0, 0, 0, 0);
            }
            if (running) postInvalidateOnAnimation();
        }

        private float sx(float gx, float scale, float w) {
            return w / 2 + (gx - camX) * scale;
        }

        private float sy(float gy, float camY, float scale, float baseY) {
            return baseY - (gy - camY) * scale;
        }

        private void pedal(Canvas c, float cx, float cy, float r, String icon, boolean down) {
            p.setColor(down ? 0xCCFFFFFF : 0x66FFFFFF);
            c.drawCircle(cx, cy, r, p);
            p.setTextSize(r);
            c.drawText(icon, cx, cy + r * 0.35f, p);
        }

        /** A motorbike with its rider, tilted by angle (radians, uphill positive). */
        private void bike(Canvas c, float bx, float by, float angle, float s, int col, float alpha, boolean fallen) {
            c.save();
            c.translate(bx, by);
            c.rotate((float) -Math.toDegrees(angle) + (fallen ? 70 : 0));
            p.setAlpha((int) (255 * alpha));
            float wr = s * 0.55f;
            // wheels
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.22f);
            p.setColor(0xFF212121);
            c.drawCircle(-s * 0.9f, -wr, wr, p);
            c.drawCircle(s * 0.9f, -wr, wr, p);
            p.setStrokeWidth(s * 0.06f);
            p.setColor(0xFF9E9E9E);
            c.drawCircle(-s * 0.9f, -wr, wr * 0.35f, p);
            c.drawCircle(s * 0.9f, -wr, wr * 0.35f, p);
            // frame and body
            p.setStrokeWidth(s * 0.14f);
            p.setColor(0xFF424242);
            c.drawLine(-s * 0.9f, -wr, -s * 0.1f, -s * 1.05f, p);
            c.drawLine(s * 0.9f, -wr, s * 0.55f, -s * 1.45f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(col);
            path.reset();
            path.moveTo(-s * 0.8f, -s * 1.05f);
            path.lineTo(s * 0.55f, -s * 1.3f);
            path.lineTo(s * 0.35f, -s * 0.75f);
            path.lineTo(-s * 0.4f, -s * 0.7f);
            path.close();
            c.drawPath(path, p);
            // rider
            if (!fallen) {
                p.setColor(0xFF1A237E);
                p.setStrokeWidth(s * 0.24f);
                p.setStyle(Paint.Style.STROKE);
                c.drawLine(-s * 0.25f, -s * 1.2f, s * 0.05f, -s * 2.0f, p); // body
                c.drawLine(s * 0.05f, -s * 1.85f, s * 0.5f, -s * 1.45f, p); // arm
                c.drawLine(-s * 0.25f, -s * 1.2f, s * 0.1f, -s * 0.8f, p); // leg
                p.setStyle(Paint.Style.FILL);
                p.setColor(col);
                c.drawCircle(s * 0.12f, -s * 2.3f, s * 0.32f, p); // helmet
                p.setColor(0xCC90CAF9);
                c.drawRect(s * 0.2f, -s * 2.38f, s * 0.44f, -s * 2.2f, p);
            }
            p.setAlpha(255);
            p.setStyle(Paint.Style.FILL);
            c.restore();
        }
    }
}
