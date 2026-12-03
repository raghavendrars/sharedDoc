package com.kidslearn.app;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

import java.util.Random;

/**
 * Turbo Circuit Mini race: a top-down view that turns with the player's car, three computer drivers, three laps.
 * The track shapes and car numbers follow the Turbo Circuit PC game, scaled down for small hands.
 */
final class RaceView extends View {
    interface Done {
        void on(int place, float time);
    }

    static final int LAPS = 3;
    private static final float SPEED_SCALE = 0.7f, ACC_SCALE = 0.8f;

    static final class Car {
        int model, col;
        String name;
        boolean player, finished, braking, boosting;
        float maxV, acc, grip, brake, skill, lane, tankCap = 2.5f;
        float x, y, vx, vy, h, steer, lat, finishT, tank, stuck, spin;
        int idx, lap = -1;

        float speed() {
            return (float) Math.hypot(vx, vy);
        }
    }

    private final MainActivity a;
    private final int track;
    private final Done done;
    // track centre line
    private int n;
    private float[] px, py, nx, ny, curv;
    private float hw, wallDist, minX, minY, maxX, maxY;
    // scenery
    private float[] propX, propY, propS;
    private int[] propKind, propCol;
    // cars
    final Car[] cars = new Car[6];
    final Car me;
    volatile boolean left, right, brake, boost;
    private float countdown = 3.6f, clock, scale = 20f, camH, endWait = -1;
    private boolean running = true, finishedSaid;
    final boolean steerHelp;
    private int lastLapSaid = -1;
    private long last;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path mini = new Path();
    private final RectF rf = new RectF();
    private int[] vis = new int[0];
    private int miniSize;
    /** true: the PC game's 3D chase camera; false: the flat map view (lighter for slow phones). */
    volatile boolean view3d;
    private final Engine engine = new Engine();

    RaceView(MainActivity a, int track, int playerCar, Done done) {
        super(a);
        this.a = a;
        this.track = track;
        this.done = done;
        build(RaceGame.TRACK_PTS[track], RaceGame.TRACK_HW[track]);
        props(track * 7919 + 13);
        // grid of six, as in the PC game: two computer cars in front, the player in the second row, three behind
        float kid = a.grade() <= 1 ? 0.86f : a.grade() <= 3 ? 0.91f : 0.96f;
        steerHelp = a.grade() <= 2;
        view3d = a.prefs.getBoolean("tc_3d", true);
        int[] colors = {0xFFF5C828, 0xFF3CBE5A, 0xFFF08228, 0xFF8E24AA, 0xFF00ACC1};
        String[] names = {"Rex", "Nova", "Blaze", "Zip", "Luna"};
        int[] gridIdx = {n - 3, n - 3, n - 8, n - 8, n - 13, n - 13};
        float[] gridLat = {2.6f, -2.6f, 2.6f, -2.6f, 2.6f, -2.6f};
        int[] playerParts = RaceGame.parts(a, playerCar);
        int ai = 0;
        Car player = null;
        for (int k = 0; k < cars.length; k++) {
            Car c = new Car();
            int[] pt;
            if (k == 2) {
                c.player = true;
                c.model = playerCar;
                c.col = 0xFFE53935;
                c.name = "You";
                player = c;
                pt = playerParts;
            } else {
                c.model = Math.max(0, RaceGame.TRACK_AI_CAR[track] - ai / 2);
                c.col = colors[ai];
                c.name = names[ai];
                c.skill = (RaceGame.TRACK_AI_SKILL[track] - 0.02f * ai) * kid;
                pt = new int[RaceGame.PART_NAME.length];
                java.util.Arrays.fill(pt, RaceGame.TRACK_AI_PARTS[track]);
                ai++;
            }
            // car numbers with its garage parts (same formulas as the PC game)
            c.maxV = RaceGame.CAR_MAXV[c.model] * SPEED_SCALE * (1 + 0.04f * pt[0]) * (1 + 0.04f * pt[2]);
            c.acc = RaceGame.CAR_ACC[c.model] * ACC_SCALE * (1 + 0.06f * pt[0]) * (1 + 0.08f * pt[1]);
            c.grip = RaceGame.CAR_GRIP[c.model] * (1 + 0.07f * pt[3]);
            c.brake = RaceGame.CAR_BRAKE[c.model] * (1 + 0.12f * pt[4]);
            c.tankCap = 2.5f + pt[5];
            c.tank = c.tankCap;
            c.lane = gridLat[k] * 0.6f;
            place(c, gridIdx[k], gridLat[k]);
            c.lap = -1;
            cars[k] = c;
        }
        me = player;
        camH = me.h;
    }

    void stop() {
        running = false;
        engine.alive = false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (a.speaker.on && running) engine.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        engine.alive = false;
        super.onDetachedFromWindow();
    }

    // ---- track ----

    private static float cr(float a, float b, float c, float d, float t) {
        float t2 = t * t, t3 = t2 * t;
        return 0.5f * (2f * b + (c - a) * t + (2f * a - 5f * b + 4f * c - d) * t2 + (3f * b - a - 3f * c + d) * t3);
    }

    private void build(float[] pts, float halfWidth) {
        int m = pts.length / 2;
        int cnt = m * 24;
        float[] dx = new float[cnt], dy = new float[cnt];
        for (int i = 0; i < m; i++)
            for (int s = 0; s < 24; s++) {
                int i0 = (i - 1 + m) % m, i2 = (i + 1) % m, i3 = (i + 2) % m;
                dx[i * 24 + s] = cr(pts[i0 * 2], pts[i * 2], pts[i2 * 2], pts[i3 * 2], s / 24f);
                dy[i * 24 + s] = cr(pts[i0 * 2 + 1], pts[i * 2 + 1], pts[i2 * 2 + 1], pts[i3 * 2 + 1], s / 24f);
            }
        float[] cum = new float[cnt + 1];
        for (int i = 0; i < cnt; i++) cum[i + 1] = cum[i] + (float) Math.hypot(dx[(i + 1) % cnt] - dx[i], dy[(i + 1) % cnt] - dy[i]);
        float length = cum[cnt];
        n = Math.round(length / 4f);
        float spacing = length / n;
        hw = halfWidth;
        wallDist = hw + 5f;
        px = new float[n];
        py = new float[n];
        nx = new float[n];
        ny = new float[n];
        curv = new float[n];
        int seg = 0;
        for (int k = 0; k < n; k++) {
            float d = (50f + k * spacing) % length;
            seg = 0;
            int lo = 0, hi = cnt - 1;
            while (lo <= hi) { // last cum[seg] <= d
                int mid = (lo + hi) >>> 1;
                if (cum[mid] <= d) {
                    seg = mid;
                    lo = mid + 1;
                } else hi = mid - 1;
            }
            float segLen = cum[seg + 1] - cum[seg];
            float f = segLen > 1e-5f ? (d - cum[seg]) / segLen : 0;
            px[k] = dx[seg] + (dx[(seg + 1) % cnt] - dx[seg]) * f;
            py[k] = dy[seg] + (dy[(seg + 1) % cnt] - dy[seg]) * f;
        }
        float[] tx = new float[n], ty = new float[n];
        for (int i = 0; i < n; i++) {
            float ex = px[(i + 1) % n] - px[(i - 1 + n) % n], ey = py[(i + 1) % n] - py[(i - 1 + n) % n];
            float l = (float) Math.hypot(ex, ey);
            tx[i] = ex / l;
            ty[i] = ey / l;
            nx[i] = ty[i];
            ny[i] = -tx[i];
        }
        float[] raw = new float[n];
        for (int i = 0; i < n; i++) {
            float ax = tx[(i - 1 + n) % n], ay = ty[(i - 1 + n) % n], bx = tx[(i + 1) % n], by = ty[(i + 1) % n];
            raw[i] = (float) Math.abs(Math.atan2(ax * by - ay * bx, ax * bx + ay * by)) / (2 * spacing);
        }
        for (int i = 0; i < n; i++) {
            float s = 0;
            for (int k = -2; k <= 2; k++) s += raw[(i + k + n) % n];
            curv[i] = s / 5f;
        }
        minX = minY = Float.MAX_VALUE;
        maxX = maxY = -Float.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            minX = Math.min(minX, px[i]);
            maxX = Math.max(maxX, px[i]);
            minY = Math.min(minY, py[i]);
            maxY = Math.max(maxY, py[i]);
        }
    }

    private void props(int seed) {
        Random r = new Random(seed);
        int want = track == 3 ? 110 : 200;
        float[] xs = new float[want], ys = new float[want], ss = new float[want];
        int[] ks = new int[want], cs = new int[want];
        int got = 0;
        float clear = wallDist + (track == 3 ? 9f : 3f);
        for (int tries = 0; tries < 4000 && got < want; tries++) {
            float x = minX - 70 + r.nextFloat() * (maxX - minX + 140), y = minY - 70 + r.nextFloat() * (maxY - minY + 140);
            float best = Float.MAX_VALUE;
            for (int i = 0; i < n; i += 2) best = Math.min(best, (px[i] - x) * (px[i] - x) + (py[i] - y) * (py[i] - y));
            best = (float) Math.sqrt(best);
            float size = track == 3 ? 4 + r.nextFloat() * 5 : 1.6f + r.nextFloat() * 2.2f;
            if (best < clear + size || best > clear + 55) continue;
            xs[got] = x;
            ys[got] = y;
            ss[got] = size;
            ks[got] = r.nextInt(4);
            int[] neon = {0xFF00E5FF, 0xFFFF4081, 0xFFFFEA00, 0xFF76FF03};
            cs[got] = neon[r.nextInt(neon.length)];
            got++;
        }
        propX = java.util.Arrays.copyOf(xs, got);
        propY = java.util.Arrays.copyOf(ys, got);
        propS = java.util.Arrays.copyOf(ss, got);
        propKind = java.util.Arrays.copyOf(ks, got);
        propCol = java.util.Arrays.copyOf(cs, got);
    }

    private void place(Car c, int idx, float lat) {
        idx = ((idx % n) + n) % n;
        c.idx = idx;
        c.x = px[idx] + nx[idx] * lat;
        c.y = py[idx] + ny[idx] * lat;
        c.h = (float) Math.atan2(-ny[idx], nx[idx]); // heading along the track: forward = (sin h, cos h) = tangent
        c.vx = c.vy = 0;
        c.lat = lat;
        c.steer = 0;
        c.stuck = 0;
    }

    private static float wrap(float x) {
        while (x > Math.PI) x -= 2 * Math.PI;
        while (x < -Math.PI) x += 2 * Math.PI;
        return x;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }

    private void locate(Car c) {
        int best = c.idx;
        float bd = Float.MAX_VALUE;
        for (int k = -4; k <= 8; k++) {
            int i = ((c.idx + k) % n + n) % n;
            float d = (px[i] - c.x) * (px[i] - c.x) + (py[i] - c.y) * (py[i] - c.y);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        if (c.idx > n * 3 / 4 && best < n / 4) c.lap++;
        else if (c.idx < n / 4 && best > n * 3 / 4) c.lap--;
        c.idx = best;
    }

    float progress(Car c) {
        return c.lap * n + c.idx;
    }

    // ---- physics (after Car.Update in the PC game) ----

    private void drive(Car c, float dt, float thr, float steerIn, boolean boostIn) {
        c.steer += (steerIn - c.steer) * Math.min(1, dt * 8);
        float fx = (float) Math.sin(c.h), fy = (float) Math.cos(c.h);
        float vF0 = c.vx * fx + c.vy * fy;
        boolean off = Math.abs(c.lat) > hw + 1.2f;
        float grip = c.grip * (off ? 0.55f : 1f);
        float maxYaw = Math.min(2.2f, grip / Math.max(Math.abs(vF0), 4f));
        c.h = wrap(c.h + c.steer * maxYaw * dt * clamp(vF0 / 4f, -1f, 1f));
        fx = (float) Math.sin(c.h);
        fy = (float) Math.cos(c.h);
        float lx = (float) Math.cos(c.h), ly = (float) -Math.sin(c.h);
        float vF = c.vx * fx + c.vy * fy, vL = c.vx * lx + c.vy * ly;

        c.boosting = boostIn && c.tank > 0 && thr > 0;
        if (c.boosting) c.tank = Math.max(0, c.tank - dt);
        else c.tank = Math.min(c.tankCap, c.tank + dt * 0.12f);
        float maxV = c.maxV * (c.boosting ? 1.22f : 1f), acc = c.acc * (c.boosting ? 1.7f : 1f);
        c.braking = false;
        if (thr > 0) {
            float r = vF / maxV;
            vF += acc * thr * Math.max(0, 1 - r * r) * dt;
        } else if (thr < 0) {
            if (vF > 1f) {
                vF = Math.max(0, vF + c.brake * thr * dt);
                c.braking = true;
            } else vF = Math.max(-7f, vF + acc * 0.6f * thr * dt);
        } else {
            float dec = (1.5f + 0.03f * Math.abs(vF)) * dt;
            vF = Math.abs(vF) <= dec ? 0 : vF - Math.signum(vF) * dec;
        }
        if (vF > maxV) vF -= (vF - maxV) * Math.min(1, 1.5f * dt);
        if (off && Math.abs(vF) > 10f) vF -= Math.signum(vF) * (Math.abs(vF) - 10f) * Math.min(1, 2.2f * dt);
        vL *= (float) Math.exp(-7f * dt);
        c.vx = fx * vF + lx * vL;
        c.vy = fy * vF + ly * vL;
        c.x += c.vx * dt;
        c.y += c.vy * dt;
        c.spin += vF * dt;

        locate(c);
        float nnx = nx[c.idx], nny = ny[c.idx];
        c.lat = (c.x - px[c.idx]) * nnx + (c.y - py[c.idx]) * nny;
        float lim = wallDist - 1.0f;
        if (Math.abs(c.lat) > lim) {
            float s = Math.signum(c.lat), over = Math.abs(c.lat) - lim;
            c.x -= nnx * s * over;
            c.y -= nny * s * over;
            float vn = (c.vx * nnx + c.vy * nny) * s;
            if (vn > 0) {
                c.vx -= nnx * s * vn * 1.3f;
                c.vy -= nny * s * vn * 1.3f;
                c.vx *= 0.93f;
                c.vy *= 0.93f;
            }
            c.lat = s * lim;
        }
    }

    /** Steering (-1..1) that points the car at the road a little ahead, in the given lane. */
    private float follow(Car c, float lane, float sp) {
        int look = (c.idx + 3 + (int) (sp * 0.35f / 4f)) % n;
        float tx = px[look] + nx[look] * lane, ty = py[look] + ny[look] * lane;
        float want = (float) Math.atan2(tx - c.x, ty - c.y);
        return clamp(wrap(want - c.h) * 2.5f, -1, 1);
    }

    private void ai(Car c, float dt) {
        float sp = c.speed();
        float steer = follow(c, c.lane, sp);
        float k = 0;
        int ahead = 6 + (int) (sp * 1.5f / 4f);
        for (int i = 0; i < ahead; i++) k = Math.max(k, curv[(c.idx + i) % n]);
        float vt = Math.min(c.maxV * c.skill, (float) Math.sqrt(c.grip * 0.8f / Math.max(k, 1e-4f)) * c.skill + 2f);
        float thr = sp < vt ? 1 : sp > vt + 2 ? -1 : 0;
        // unstick after a crash
        c.stuck = sp < 1.5f ? c.stuck + dt : 0;
        if (c.stuck > 2.5f) place(c, c.idx + 1, 0);
        drive(c, dt, thr, steer, false);
    }

    private void bump() {
        for (int i = 0; i < cars.length; i++)
            for (int j = i + 1; j < cars.length; j++) {
                Car c1 = cars[i], c2 = cars[j];
                float dx = c2.x - c1.x, dy = c2.y - c1.y, d = (float) Math.hypot(dx, dy);
                if (d >= 2.3f || d < 1e-3f) continue;
                float ux = dx / d, uy = dy / d, push = (2.3f - d) / 2;
                c1.x -= ux * push;
                c1.y -= uy * push;
                c2.x += ux * push;
                c2.y += uy * push;
                float rel = (c2.vx - c1.vx) * ux + (c2.vy - c1.vy) * uy;
                if (rel < 0) {
                    c1.vx += ux * rel * 0.5f;
                    c1.vy += uy * rel * 0.5f;
                    c2.vx -= ux * rel * 0.5f;
                    c2.vy -= uy * rel * 0.5f;
                }
            }
    }

    private void step(float dt) {
        if (countdown > 0) {
            float before = countdown;
            countdown -= dt;
            if ((int) Math.ceil(before) != (int) Math.ceil(countdown)) {
                int s = (int) Math.ceil(countdown);
                a.speaker.say(s > 0 ? String.valueOf(s) : "Go!");
            }
            return;
        }
        if (countdown > -1f) countdown -= dt; // keeps "GO!" on screen for a moment, then hides it
        clock += dt;
        for (Car c : cars) {
            if (c.finished) {
                drive(c, dt, 0, 0, false); // roll to a stop after the line
                continue;
            }
            if (c.player) {
                float steer = (left ? 1 : 0) - (right ? 1 : 0);
                // steering help for small children: with no arrow held the car follows the road in its own lane
                if (steer == 0 && steerHelp) steer = follow(c, clamp(c.lat, -hw + 2.5f, hw - 2.5f) * 0.85f, c.speed()) * 0.8f;
                drive(c, dt, brake ? -1 : 1, steer, boost);
            }
            else ai(c, dt);
            if (c.lap >= LAPS) {
                c.finished = true;
                c.finishT = clock;
            }
        }
        bump();
        engine.rpm = Math.min(1.2f, me.speed() / me.maxV);
        engine.boost = me.boosting;
        if (me.lap == LAPS - 1 && lastLapSaid != me.lap && !me.finished) {
            lastLapSaid = me.lap;
            a.speaker.say("Final lap!");
        }
        if (me.finished && !finishedSaid) {
            finishedSaid = true;
            endWait = 1.6f;
        }
        if (endWait > 0) {
            endWait -= dt;
            if (endWait <= 0) {
                running = false;
                int place = 1;
                for (Car c : cars) if (c != me && c.finished && c.finishT < me.finishT) place++;
                final int pl = place;
                post(() -> done.on(pl, me.finishT)); // not in the middle of drawing
            }
        }
    }

    int place() {
        int place = 1;
        for (Car c : cars) {
            if (c == me) continue;
            if (me.finished ? c.finished && c.finishT < me.finishT : c.finished || progress(c) > progress(me)) place++;
        }
        return place;
    }

    // ---- drawing ----

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        miniSize = Ui.dp(a, 104);
        float span = Math.max(maxX - minX, maxY - minY), s = (miniSize - 12) / span;
        mini.reset();
        for (int i = 0; i <= n; i++) {
            float x = 6 + (px[i % n] - minX) * s, y = 6 + (py[i % n] - minY) * s;
            if (i == 0) mini.moveTo(x, y);
            else mini.lineTo(x, y);
        }
    }

    private float miniX(float x) {
        return 6 + (x - minX) * (miniSize - 12) / Math.max(maxX - minX, maxY - minY);
    }

    private float miniY(float y) {
        return 6 + (y - minY) * (miniSize - 12) / Math.max(maxX - minX, maxY - minY);
    }

    private static int shade(int c, float f) {
        return Color.argb(Color.alpha(c), (int) Math.min(255, Color.red(c) * f), (int) Math.min(255, Color.green(c) * f), (int) Math.min(255, Color.blue(c) * f));
    }

    @Override
    protected void onDraw(Canvas cv) {
        long now = SystemClock.uptimeMillis();
        float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1000f);
        last = now;
        if (running) {
            step(dt / 2);
            if (running) step(dt / 2);
        }
        int w = getWidth(), h = getHeight();
        int ground = RaceGame.TRACK_GROUND[track], road = RaceGame.TRACK_ROAD[track];
        camH += wrap(me.h - camH) * Math.min(1, dt * 5);
        if (view3d) {
            draw3d(cv, w, h, dt);
            hud(cv, w, h);
            if (running) postInvalidateOnAnimation();
            return;
        }
        cv.drawColor(ground);

        float target = w / (34f + me.speed() * 0.7f);
        scale += (target - scale) * Math.min(1, dt * 2);
        float lookX = me.x + (float) Math.sin(camH) * (h * 0.16f / scale), lookY = me.y + (float) Math.cos(camH) * (h * 0.16f / scale);
        float radius = (float) Math.hypot(w, h) / scale * 0.6f + 12;

        cv.save();
        cv.translate(w / 2f, h * 0.66f);
        cv.rotate((float) Math.toDegrees(camH) - 180f);
        cv.scale(scale, scale);
        cv.translate(-me.x, -me.y);

        // visible track points
        if (vis.length < n) vis = new int[n];
        int nv = 0;
        for (int i = 0; i < n; i++) {
            float dx = px[i] - lookX, dy = py[i] - lookY;
            if (dx * dx + dy * dy < radius * radius) vis[nv++] = i;
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        boolean neon = track == 3;
        // run-off area
        p.setColor(shade(ground, neon ? 1.25f : 0.9f));
        p.setStrokeWidth(wallDist * 2);
        for (int k = 0; k < nv; k++) seg(cv, vis[k], 0);
        // tyre walls
        p.setStrokeWidth(0.9f);
        p.setStrokeCap(Paint.Cap.BUTT);
        for (int k = 0; k < nv; k++) {
            int i = vis[k];
            p.setColor(neon ? (i % 2 == 0 ? 0xFF00E5FF : 0xFFFF4081) : (i % 2 == 0 ? 0xFFECEFF1 : 0xFFD32F2F));
            seg(cv, i, wallDist);
            seg(cv, i, -wallDist);
        }
        // kerbs, road, centre dashes
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth((hw + 1.2f) * 2);
        for (int k = 0; k < nv; k++) {
            int i = vis[k];
            p.setColor(neon ? (i % 2 == 0 ? 0xFFFFEA00 : 0xFF263238) : (i % 2 == 0 ? 0xFFE53935 : 0xFFFAFAFA));
            seg(cv, i, 0);
        }
        p.setColor(road);
        p.setStrokeWidth(hw * 2);
        for (int k = 0; k < nv; k++) seg(cv, vis[k], 0);
        p.setColor(0xCCFFFFFF);
        p.setStrokeWidth(0.35f);
        p.setStrokeCap(Paint.Cap.BUTT);
        for (int k = 0; k < nv; k++) if (vis[k] % 3 == 0) seg(cv, vis[k], 0);
        p.setStyle(Paint.Style.FILL);
        startLine(cv);
        drawProps(cv, lookX, lookY, radius);
        for (Car c : cars) {
            cv.save();
            cv.translate(c.x, c.y);
            cv.rotate((float) -Math.toDegrees(c.h));
            drawCar(cv, p, c.model, c.col, c.braking, c.boosting, c.spin);
            cv.restore();
        }
        cv.restore();
        hud(cv, w, h);
        if (running) postInvalidateOnAnimation();
    }

    /** One segment of the centre line from point i to i+1, shifted sideways by off metres. */
    private void seg(Canvas cv, int i, float off) {
        int j = (i + 1) % n;
        cv.drawLine(px[i] + nx[i] * off, py[i] + ny[i] * off, px[j] + nx[j] * off, py[j] + ny[j] * off, p);
    }

    private void startLine(Canvas cv) {
        cv.save();
        cv.translate(px[0], py[0]);
        cv.rotate((float) -Math.toDegrees(Math.atan2(-ny[0], nx[0])));
        int cells = (int) (hw * 2 / 1.6f);
        float cw = hw * 2 / cells;
        for (int r = 0; r < 2; r++)
            for (int c = 0; c < cells; c++) {
                p.setColor((r + c) % 2 == 0 ? Color.WHITE : 0xFF212121);
                cv.drawRect(-hw + c * cw, r * cw, -hw + (c + 1) * cw, (r + 1) * cw, p);
            }
        cv.restore();
    }

    private void drawProps(Canvas cv, float lx, float ly, float radius) {
        for (int i = 0; i < propX.length; i++) {
            float x = propX[i], y = propY[i], s = propS[i];
            if ((x - lx) * (x - lx) + (y - ly) * (y - ly) > (radius + s) * (radius + s)) continue;
            int k = propKind[i];
            switch (track) {
                case 1: // desert: cactus or rock
                    if (k < 2) {
                        p.setColor(0xFF558B2F);
                        cv.drawCircle(x, y, s * 0.55f, p);
                        p.setColor(0xFF7CB342);
                        cv.drawCircle(x - s * 0.15f, y - s * 0.15f, s * 0.3f, p);
                    } else {
                        p.setColor(0xFFA1887F);
                        cv.drawCircle(x, y, s * 0.7f, p);
                        p.setColor(0xFFBCAAA4);
                        cv.drawCircle(x - s * 0.2f, y - s * 0.2f, s * 0.35f, p);
                    }
                    break;
                case 2: // snow: pines with white tops
                    p.setColor(k == 3 ? 0xFF90A4AE : 0xFF2E7D32);
                    cv.drawCircle(x, y, s, p);
                    p.setColor(Color.WHITE);
                    cv.drawCircle(x - s * 0.2f, y - s * 0.2f, s * 0.45f, p);
                    break;
                case 3: // city: buildings with neon edges
                    p.setColor(0xFF1A1C2C);
                    cv.drawRect(x - s, y - s, x + s, y + s, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(0.4f);
                    p.setColor(propCol[i]);
                    cv.drawRect(x - s, y - s, x + s, y + s, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x99FFF59D);
                    for (int wx = 0; wx < 3; wx++)
                        for (int wy = 0; wy < 3; wy++)
                            if ((wx + wy + k) % 3 != 0) cv.drawRect(x - s * 0.7f + wx * s * 0.5f, y - s * 0.7f + wy * s * 0.5f,
                                    x - s * 0.5f + wx * s * 0.5f, y - s * 0.5f + wy * s * 0.5f, p);
                    break;
                case 4: // sunset: autumn trees
                    p.setColor(k % 2 == 0 ? 0xFFEF6C00 : 0xFF827717);
                    cv.drawCircle(x, y, s, p);
                    p.setColor(k % 2 == 0 ? 0xFFFFA726 : 0xFFAFB42B);
                    cv.drawCircle(x - s * 0.25f, y - s * 0.25f, s * 0.5f, p);
                    break;
                default: // meadow: trees and flower bushes
                    p.setColor(k == 3 ? 0xFF66BB6A : 0xFF2E7D32);
                    cv.drawCircle(x, y, s, p);
                    p.setColor(k == 3 ? 0xFFF06292 : 0xFF43A047);
                    cv.drawCircle(x - s * 0.25f, y - s * 0.25f, s * (k == 3 ? 0.3f : 0.55f), p);
            }
        }
    }

    /** A car seen from above in metres, nose towards +y. */
    static void drawCar(Canvas cv, Paint p, int model, int col, boolean braking, boolean boosting, float spin) {
        float L = RaceGame.CAR_LEN[model], W = RaceGame.CAR_WID[model];
        RectF r = new RectF();
        p.setStyle(Paint.Style.FILL);
        if (boosting) {
            float fl = 1.0f + 0.6f * (float) Math.abs(Math.sin(spin * 3));
            p.setColor(0xFF50BEFF);
            cv.drawRect(-0.55f, -L / 2 - fl, -0.15f, -L / 2, p);
            cv.drawRect(0.15f, -L / 2 - fl, 0.55f, -L / 2, p);
            p.setColor(Color.WHITE);
            cv.drawRect(-0.45f, -L / 2 - fl * 0.55f, -0.25f, -L / 2, p);
            cv.drawRect(0.25f, -L / 2 - fl * 0.55f, 0.45f, -L / 2, p);
        }
        // shadow and wheels
        p.setColor(0x40000000);
        r.set(-W / 2 + 0.15f, -L / 2 + 0.25f, W / 2 + 0.25f, L / 2 + 0.05f);
        cv.drawRoundRect(r, 0.5f, 0.5f, p);
        p.setColor(0xFF161618);
        for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2) {
                float cx = sx * (W / 2 - 0.05f), cy = sz * L * 0.31f;
                cv.drawRect(cx - 0.17f, cy - 0.36f, cx + 0.17f, cy + 0.36f, p);
            }
        // body
        p.setColor(col);
        r.set(-W / 2 + 0.08f, -L / 2, W / 2 - 0.08f, L / 2);
        cv.drawRoundRect(r, 0.55f, 0.55f, p);
        // bonnet stripe
        p.setColor(shade(col, 1.35f));
        cv.drawRect(-W * 0.11f, L * 0.05f, W * 0.11f, L * 0.45f, p);
        // cabin glass
        float cab = RaceGame.CAR_CABLEN[model], off = RaceGame.CAR_CABOFF[model];
        p.setColor(0xFF1E283A);
        r.set(-W * 0.4f, off - cab / 2, W * 0.4f, off + cab / 2);
        cv.drawRoundRect(r, 0.3f, 0.3f, p);
        p.setColor(shade(col, 0.85f));
        r.set(-W * 0.36f, off - cab * 0.32f, W * 0.36f, off + cab * 0.28f);
        cv.drawRoundRect(r, 0.2f, 0.2f, p);
        // lights
        p.setColor(0xFFFFF5BE);
        cv.drawRect(-W * 0.42f, L / 2 - 0.12f, -W * 0.22f, L / 2, p);
        cv.drawRect(W * 0.22f, L / 2 - 0.12f, W * 0.42f, L / 2, p);
        p.setColor(braking ? 0xFFFF2828 : 0xFF781010);
        cv.drawRect(-W * 0.44f, -L / 2, -W * 0.22f, -L / 2 + 0.12f, p);
        cv.drawRect(W * 0.22f, -L / 2, W * 0.44f, -L / 2 + 0.12f, p);
        if (RaceGame.CAR_SPOILER[model]) {
            p.setColor(0xFF18181C);
            cv.drawRect(-W * 0.51f, -L * 0.47f, W * 0.51f, -L * 0.40f, p);
        }
    }

    // ---- 3D chase view (camera as in the PC game: 8.5 m behind, 3.4 m up, looking 5 m ahead) ----

    private static final float NEAR = 0.35f, FAR = 170f;
    private float ex, ey, ez, rX, rZ, uX, uY, uZ, fX, fY, fZ, foc, halfW, halfH, fov = 60f;
    private final float[] ix = new float[8], iy = new float[8], iz = new float[8];
    private final float[] ox = new float[16], oy = new float[16], oz = new float[16];
    private final float[] bx = new float[8], byy = new float[8], bz = new float[8];
    private final Path poly = new Path();
    private long[] order = new long[0];
    private android.graphics.LinearGradient sky;
    private int skyH = -1;

    private void camera(int w, int h, float dt) {
        float dx = (float) Math.sin(camH), dz = (float) Math.cos(camH);
        ex = me.x - dx * 8.5f;
        ez = me.y - dz * 8.5f;
        ey = 3.4f;
        float tx = me.x + dx * 5f, tz = me.y + dz * 5f, ty = 1.2f;
        fX = tx - ex;
        fY = ty - ey;
        fZ = tz - ez;
        float l = (float) Math.sqrt(fX * fX + fY * fY + fZ * fZ);
        fX /= l;
        fY /= l;
        fZ /= l;
        // right = forward × up, up = right × forward
        float rl = (float) Math.hypot(fX, fZ);
        rX = -fZ / rl;
        rZ = fX / rl;
        uX = -rZ * fY;
        uY = rZ * fX - rX * fZ;
        uZ = rX * fY;
        float want = 58f + 12f * Math.min(1f, me.speed() / (90f * SPEED_SCALE)) + (me.boosting ? 6f : 0f);
        fov += (want - fov) * Math.min(1, dt * 3);
        halfW = w / 2f;
        halfH = h / 2f;
        foc = halfH / (float) Math.tan(Math.toRadians(fov / 2));
    }

    /** Puts world point (x on the ground, height y, z on the ground) into slot k of the polygon, in camera space. */
    private void cam(int k, float x, float y, float z) {
        float dx = x - ex, dy = y - ey, dz = z - ez;
        ix[k] = dx * rX + dz * rZ;
        iy[k] = dx * uX + dy * uY + dz * uZ;
        iz[k] = dx * fX + dy * fY + dz * fZ;
    }

    private float depth(float x, float y, float z) {
        return (x - ex) * fX + (y - ey) * fY + (z - ez) * fZ;
    }

    /** Clips the polygon in slots 0..count-1 to the near plane, projects it and fills it. */
    private void fill(Canvas cv, int count, int color) {
        int m = 0;
        for (int k = 0; k < count; k++) {
            int j = (k + 1) % count;
            boolean inK = iz[k] >= NEAR, inJ = iz[j] >= NEAR;
            if (inK) {
                ox[m] = ix[k];
                oy[m] = iy[k];
                oz[m] = iz[k];
                m++;
            }
            if (inK != inJ) {
                float t = (NEAR - iz[k]) / (iz[j] - iz[k]);
                ox[m] = ix[k] + (ix[j] - ix[k]) * t;
                oy[m] = iy[k] + (iy[j] - iy[k]) * t;
                oz[m] = NEAR;
                m++;
            }
        }
        if (m < 3) return;
        poly.rewind();
        for (int k = 0; k < m; k++) {
            float sx = halfW + ox[k] / oz[k] * foc, sy = halfH - oy[k] / oz[k] * foc;
            if (k == 0) poly.moveTo(sx, sy);
            else poly.lineTo(sx, sy);
        }
        poly.close();
        p.setColor(color);
        cv.drawPath(poly, p);
    }

    /** A flat strip on the ground along segment i→i+1, between sideways offsets a and b (metres). */
    private void strip(Canvas cv, int i, float a, float b, int color) {
        int j = (i + 1) % n;
        cam(0, px[i] + nx[i] * a, 0, py[i] + ny[i] * a);
        cam(1, px[j] + nx[j] * a, 0, py[j] + ny[j] * a);
        cam(2, px[j] + nx[j] * b, 0, py[j] + ny[j] * b);
        cam(3, px[i] + nx[i] * b, 0, py[i] + ny[i] * b);
        fill(cv, 4, color);
    }

    /** A tyre wall: an upright strip along segment i→i+1 at sideways offset off. */
    private void wall(Canvas cv, int i, float off, int color) {
        int j = (i + 1) % n;
        float x1 = px[i] + nx[i] * off, z1 = py[i] + ny[i] * off, x2 = px[j] + nx[j] * off, z2 = py[j] + ny[j] * off;
        cam(0, x1, 0, z1);
        cam(1, x2, 0, z2);
        cam(2, x2, 0.9f, z2);
        cam(3, x1, 0.9f, z1);
        fill(cv, 4, color);
    }

    /**
     * A box turned to heading h at ground point (cx, cz): centre (lx sideways, ly up, lz forward) and size (sx, sy, sz) in
     * the box's own frame. Only the faces turned towards the camera are drawn, shaded by a fixed sun.
     */
    private void box(Canvas cv, float cx, float cz, float h, float lx, float ly, float lz, float sx, float sy, float sz, int color) {
        float ch = (float) Math.cos(h), sh = (float) Math.sin(h);
        for (int k = 0; k < 8; k++) {
            float ax = lx + ((k & 1) == 0 ? -sx : sx) / 2, ay = ly + ((k & 2) == 0 ? -sy : sy) / 2, az = lz + ((k & 4) == 0 ? -sz : sz) / 2;
            bx[k] = cx + ax * ch + az * sh;
            byy[k] = ay;
            bz[k] = cz - ax * sh + az * ch;
        }
        // faces: corner lists and the outward normal in the box frame
        face(cv, 1, 3, 7, 5, ch, -sh, 0, color, 0.78f);   // +x side
        face(cv, 0, 4, 6, 2, -ch, sh, 0, color, 0.72f);   // -x side
        face(cv, 4, 5, 7, 6, sh, ch, 0, color, 0.92f);    // +z front
        face(cv, 0, 2, 3, 1, -sh, -ch, 0, color, 0.85f);  // -z back
        face(cv, 2, 6, 7, 3, 0, 0, 1, color, 1.12f);      // top
    }

    private void face(Canvas cv, int a, int b, int c, int d, float nxw, float nzw, float ny, int color, float light) {
        float mx = (bx[a] + bx[c]) / 2, my = (byy[a] + byy[c]) / 2, mz = (bz[a] + bz[c]) / 2;
        float toCam = (ex - mx) * nxw + (ey - my) * ny + (ez - mz) * nzw;
        if (toCam <= 0) return;
        cam(0, bx[a], byy[a], bz[a]);
        cam(1, bx[b], byy[b], bz[b]);
        cam(2, bx[c], byy[c], bz[c]);
        cam(3, bx[d], byy[d], bz[d]);
        fill(cv, 4, shade(color, light));
    }

    private void draw3d(Canvas cv, int w, int h, float dt) {
        camera(w, h, dt);
        boolean neon = track == 3;
        int ground = RaceGame.TRACK_GROUND[track], road = RaceGame.TRACK_ROAD[track];
        // sky down to the horizon, then the ground
        float horizon = halfH - (uY == 0 ? 0 : 0);
        {
            float hzx = (float) Math.sin(camH) * 1000f, hzz = (float) Math.cos(camH) * 1000f;
            cam(0, ex + hzx, ey, ez + hzz);
            horizon = halfH - iy[0] / iz[0] * foc;
        }
        if (sky == null || skyH != (int) horizon) {
            skyH = (int) horizon;
            sky = new android.graphics.LinearGradient(0, 0, 0, Math.max(1, horizon), RaceGame.TRACK_SKY[track],
                    RaceGame.TRACK_SKY_LOW[track], android.graphics.Shader.TileMode.CLAMP);
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(sky);
        cv.drawRect(0, 0, w, horizon + 1, p);
        p.setShader(null);
        p.setColor(ground);
        cv.drawRect(0, horizon, w, h, p);

        // track segments near the camera and not behind it, far ones first
        if (order.length < n + propX.length + cars.length + 8) order = new long[n + propX.length + cars.length + 8];
        int cnt = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float mx = (px[i] + px[j]) / 2, mz = (py[i] + py[j]) / 2;
            float d = depth(mx, 0, mz);
            if (d < -wallDist - 4 || d > FAR) continue;
            if (Math.abs((mx - ex) * rX + (mz - ez) * rZ) > d * 1.6f + wallDist + 8) continue; // off to the side, out of view
            order[cnt++] = key(d, i);
        }
        java.util.Arrays.sort(order, 0, cnt);
        int runOff = shade(ground, neon ? 1.25f : 0.9f);
        for (int k = cnt - 1; k >= 0; k--) strip(cv, idx(order[k]), -wallDist, wallDist, runOff);
        for (int k = cnt - 1; k >= 0; k--) {
            int i = idx(order[k]);
            int kc = neon ? (i % 2 == 0 ? 0xFFFFEA00 : 0xFF263238) : (i % 2 == 0 ? 0xFFE53935 : 0xFFFAFAFA);
            strip(cv, i, hw, hw + 1.2f, kc);
            strip(cv, i, -hw - 1.2f, -hw, kc);
        }
        for (int k = cnt - 1; k >= 0; k--) strip(cv, idx(order[k]), -hw, hw, road);
        for (int k = cnt - 1; k >= 0; k--) {
            int i = idx(order[k]);
            if (i % 3 == 0) strip(cv, i, -0.18f, 0.18f, 0xCCFFFFFF);
        }
        startGrid3d(cv);

        // upright things: tyre walls (type 0), scenery (1) and cars (2), far ones first
        int segs = cnt, m = 0;
        long[] up = new long[segs + propX.length + cars.length];
        for (int k = 0; k < segs; k++) up[m++] = order[k];
        for (int i = 0; i < propX.length; i++) {
            float d = depth(propX[i], 0, propY[i]);
            if (d > NEAR && d < FAR) up[m++] = key(d, (1 << 24) | i);
        }
        for (int i = 0; i < cars.length; i++) {
            float d = depth(cars[i].x, 0, cars[i].y);
            if (d > -3 && d < FAR) up[m++] = key(Math.max(0.01f, d), (2 << 24) | i);
        }
        java.util.Arrays.sort(up, 0, m);
        for (int k = m - 1; k >= 0; k--) {
            int code = idx(up[k]), type = code >>> 24, i = code & 0xFFFFFF;
            if (type == 0) {
                int wc = neon ? (i % 2 == 0 ? 0xFF00E5FF : 0xFFFF4081) : (i % 2 == 0 ? 0xFFECEFF1 : 0xFFD32F2F);
                wall(cv, i, wallDist, wc);
                wall(cv, i, -wallDist, wc);
            } else if (type == 1) prop3d(cv, i);
            else car3d(cv, cars[i]);
        }
    }

    private static long key(float depth, int code) {
        return ((long) Float.floatToIntBits(Math.max(0f, depth + 20f)) << 32) | (code & 0xFFFFFFFFL);
    }

    private static int idx(long key) {
        return (int) key;
    }

    private void startGrid3d(Canvas cv) {
        float d = depth(px[0], 0, py[0]);
        if (d < -2 || d > FAR) return;
        float tx = -ny[0], tz = nx[0]; // along the track
        int cells = (int) (hw * 2 / 1.6f);
        float cw = hw * 2 / cells;
        for (int r = 0; r < 2; r++)
            for (int c = 0; c < cells; c++) {
                float a0 = -hw + c * cw, a1 = a0 + cw, f0 = r * cw, f1 = f0 + cw;
                cam(0, px[0] + nx[0] * a0 + tx * f0, 0.01f, py[0] + ny[0] * a0 + tz * f0);
                cam(1, px[0] + nx[0] * a1 + tx * f0, 0.01f, py[0] + ny[0] * a1 + tz * f0);
                cam(2, px[0] + nx[0] * a1 + tx * f1, 0.01f, py[0] + ny[0] * a1 + tz * f1);
                cam(3, px[0] + nx[0] * a0 + tx * f1, 0.01f, py[0] + ny[0] * a0 + tz * f1);
                fill(cv, 4, (r + c) % 2 == 0 ? Color.WHITE : 0xFF212121);
            }
    }

    /** Scenery as simple solids: trees, cacti and rocks, snowy pines, city blocks, autumn trees. */
    private void prop3d(Canvas cv, int i) {
        float x = propX[i], z = propY[i], s = propS[i];
        int k = propKind[i];
        switch (track) {
            case 1:
                if (k < 2) {
                    box(cv, x, z, k, 0, s * 0.9f, 0, s * 0.45f, s * 1.8f, s * 0.45f, 0xFF558B2F);
                    box(cv, x, z, k, s * 0.35f, s * 1.0f, 0, s * 0.3f, s * 0.8f, s * 0.3f, 0xFF7CB342);
                } else box(cv, x, z, k, 0, s * 0.3f, 0, s * 1.3f, s * 0.6f, s * 1.1f, 0xFFA1887F);
                break;
            case 2:
                box(cv, x, z, 0, 0, s * 0.4f, 0, s * 0.3f, s * 0.8f, s * 0.3f, 0xFF6D4C41);
                cone(cv, x, z, s * 0.8f, s * 2.6f, s * 0.95f, k == 3 ? 0xFF90A4AE : 0xFF2E7D32, Color.WHITE);
                break;
            case 3: {
                float hgt = s * (2f + (k % 3));
                box(cv, x, z, 0, 0, hgt / 2, 0, s * 2, hgt, s * 2, 0xFF1A1C2C);
                // neon roof line
                cam(0, x - s, hgt, z - s);
                cam(1, x + s, hgt, z - s);
                cam(2, x + s, hgt, z + s);
                cam(3, x - s, hgt, z + s);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.5f, foc / Math.max(1, depth(x, hgt, z)) * 0.15f));
                fill(cv, 4, propCol[i]);
                p.setStyle(Paint.Style.FILL);
                break;
            }
            case 4:
                box(cv, x, z, 0, 0, s * 0.5f, 0, s * 0.3f, s * 1.0f, s * 0.3f, 0xFF5D4037);
                ball(cv, x, s * 1.5f, z, s * 0.95f, k % 2 == 0 ? 0xFFEF6C00 : 0xFF827717);
                break;
            default:
                box(cv, x, z, 0, 0, s * 0.5f, 0, s * 0.3f, s * 1.0f, s * 0.3f, 0xFF6D4C41);
                ball(cv, x, s * 1.5f, z, s * 0.95f, k == 3 ? 0xFF66BB6A : 0xFF2E7D32);
                if (k == 3) ball(cv, x, s * 1.7f, z, s * 0.35f, 0xFFF06292);
        }
    }

    /** A round tree top seen from the side: a shaded circle. */
    private void ball(Canvas cv, float x, float y, float z, float r, int color) {
        cam(0, x, y, z);
        if (iz[0] < NEAR + r) return;
        float sx = halfW + ix[0] / iz[0] * foc, sy = halfH - iy[0] / iz[0] * foc, sr = r / iz[0] * foc;
        p.setColor(color);
        cv.drawCircle(sx, sy, sr, p);
        p.setColor(shade(color, 1.25f));
        cv.drawCircle(sx - sr * 0.3f, sy - sr * 0.3f, sr * 0.45f, p);
    }

    /** A pine: a triangle facing the camera, with a snowy tip. */
    private void cone(Canvas cv, float x, float z, float y0, float hgt, float r, int color, int tip) {
        cam(0, x, y0, z);
        cam(1, x, y0 + hgt, z);
        if (iz[0] < NEAR + r) return;
        float bxs = halfW + ix[0] / iz[0] * foc, bys = halfH - iy[0] / iz[0] * foc;
        float txs = halfW + ix[1] / iz[1] * foc, tys = halfH - iy[1] / iz[1] * foc, sr = r / iz[0] * foc;
        poly.rewind();
        poly.moveTo(bxs - sr, bys);
        poly.lineTo(bxs + sr, bys);
        poly.lineTo(txs, tys);
        poly.close();
        p.setColor(color);
        cv.drawPath(poly, p);
        poly.rewind();
        poly.moveTo(txs + (bxs - sr - txs) * 0.3f, tys + (bys - tys) * 0.3f);
        poly.lineTo(txs + (bxs + sr - txs) * 0.3f, tys + (bys - tys) * 0.3f);
        poly.lineTo(txs, tys);
        poly.close();
        p.setColor(tip);
        cv.drawPath(poly, p);
    }

    /** A car built from boxes, like the PC game's model, with its shadow, brake lights and nitro flames. */
    private void car3d(Canvas cv, Car c) {
        int mdl = c.model;
        float L = RaceGame.CAR_LEN[mdl], W = RaceGame.CAR_WID[mdl], bodyH = RaceGame.CAR_BODYH[mdl], cabH = RaceGame.CAR_CABH[mdl];
        float cabL = RaceGame.CAR_CABLEN[mdl], cabOff = RaceGame.CAR_CABOFF[mdl], wr = RaceGame.CAR_WHEELR[mdl], by = wr * 0.75f;
        float x = c.x, z = c.y, h = c.h;
        boolean far = depth(x, 0, z) > 60;
        // shadow on the ground
        float fx = (float) Math.sin(h) * (L / 2 + 0.2f), fz = (float) Math.cos(h) * (L / 2 + 0.2f);
        float lx = (float) Math.cos(h) * (W / 2 + 0.2f), lz = (float) -Math.sin(h) * (W / 2 + 0.2f);
        cam(0, x + fx + lx, 0.02f, z + fz + lz);
        cam(1, x + fx - lx, 0.02f, z + fz - lz);
        cam(2, x - fx - lx, 0.02f, z - fz - lz);
        cam(3, x - fx + lx, 0.02f, z - fz + lz);
        fill(cv, 4, 0x5A000000);
        int col = c.col, trim = 0xFF18181C;
        if (!far) for (int sx = -1; sx <= 1; sx += 2)
            for (int sz = -1; sz <= 1; sz += 2)
                box(cv, x, z, h, sx * (W / 2 - 0.05f), wr, sz * L * 0.31f, 0.26f, wr * 2, wr * 2, 0xFF161618);
        if (c.boosting) {
            float fl = 0.6f + 0.4f * (float) Math.abs(Math.sin(c.spin * 3));
            box(cv, x, z, h, -0.35f, by + 0.3f, -L / 2 - fl / 2, 0.22f, 0.22f, fl, 0xFF50BEFF);
            box(cv, x, z, h, 0.35f, by + 0.3f, -L / 2 - fl / 2, 0.22f, 0.22f, fl, 0xFF50BEFF);
        }
        box(cv, x, z, h, 0, by + 0.09f, 0, W * 0.98f, 0.18f, L * 0.98f, trim);
        box(cv, x, z, h, 0, by + bodyH / 2 + 0.1f, 0, W, bodyH - 0.1f, L * 0.8f, col);
        box(cv, x, z, h, 0, by + bodyH * 0.40f + 0.1f, L * 0.42f, W * 0.94f, bodyH * 0.72f, L * 0.16f, shade(col, 0.9f));
        box(cv, x, z, h, 0, by + bodyH * 0.45f + 0.1f, -L * 0.43f, W * 0.96f, bodyH * 0.8f, L * 0.14f, shade(col, 0.82f));
        if (!far) {
            int tail = c.braking ? 0xFFFF2828 : 0xFF781010;
            for (int s = -1; s <= 1; s += 2) {
                box(cv, x, z, h, s * W * 0.33f, by + bodyH * 0.55f, L * 0.5f, 0.34f, 0.14f, 0.06f, 0xFFFFF5BE);
                box(cv, x, z, h, s * W * 0.33f, by + bodyH * 0.62f, -L * 0.5f, 0.38f, 0.13f, 0.06f, tail);
            }
        }
        float cy = by + bodyH + cabH / 2;
        box(cv, x, z, h, 0, cy, cabOff, W * 0.84f, cabH, cabL, 0xFF1E283A);
        box(cv, x, z, h, 0, cy + cabH / 2 + 0.03f, cabOff, W * 0.8f, 0.07f, cabL * 0.78f, col);
        if (RaceGame.CAR_SPOILER[mdl] && !far) {
            float sy = by + bodyH + 0.42f;
            box(cv, x, z, h, W * 0.36f, sy - 0.2f, -L * 0.45f, 0.07f, 0.4f, 0.2f, trim);
            box(cv, x, z, h, -W * 0.36f, sy - 0.2f, -L * 0.45f, 0.07f, 0.4f, 0.2f, trim);
            box(cv, x, z, h, 0, sy, -L * 0.45f, W * 1.02f, 0.06f, 0.42f, trim);
        }
    }

    // ---- engine sound: made in code, pitch follows the player's speed, a rush of air on nitro ----

    static final class Engine implements Runnable {
        volatile float rpm;
        volatile boolean boost, alive = true;
        private boolean started;

        void start() {
            if (started) return;
            started = true;
            Thread t = new Thread(this, "engine");
            t.setDaemon(true);
            t.start();
        }

        @Override
        public void run() {
            final int rate = 22050;
            android.media.AudioTrack at;
            try {
                int min = android.media.AudioTrack.getMinBufferSize(rate, android.media.AudioFormat.CHANNEL_OUT_MONO,
                        android.media.AudioFormat.ENCODING_PCM_16BIT);
                at = new android.media.AudioTrack.Builder()
                        .setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_GAME)
                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                        .setAudioFormat(new android.media.AudioFormat.Builder().setSampleRate(rate)
                                .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                                .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(Math.max(min, 4096)).setTransferMode(android.media.AudioTrack.MODE_STREAM).build();
                at.play();
            } catch (RuntimeException e) {
                return;
            }
            short[] buf = new short[512];
            double ph = 0, sub = 0, tau = 2 * Math.PI;
            float f = 40, vol = 0, noise = 0;
            Random r = new Random();
            try {
                while (alive) {
                    float wantF = 38f + 105f * rpm + (boost ? 16f : 0f), wantV = 0.10f + 0.12f * Math.min(1f, rpm);
                    boolean b = boost;
                    for (int i = 0; i < buf.length; i++) {
                        f += (wantF - f) * 0.0015f;
                        vol += (wantV - vol) * 0.002f;
                        ph += tau * f / rate;
                        if (ph > tau) ph -= tau;
                        sub += tau * f * 0.5 / rate;
                        if (sub > tau) sub -= tau;
                        double v = Math.sin(ph) + 0.55 * Math.sin(2 * ph + 0.3) + 0.3 * Math.sin(3 * ph) + 0.4 * Math.sin(sub);
                        v = Math.tanh(v * 0.8);
                        if (b) {
                            noise = noise * 0.86f + (r.nextFloat() * 2 - 1) * 0.14f;
                            v += noise * 1.6;
                        }
                        buf[i] = (short) Math.max(-32767, Math.min(32767, v * vol * 32767 * 0.55));
                    }
                    at.write(buf, 0, buf.length);
                }
            } catch (RuntimeException ignored) {
            } finally {
                try {
                    at.stop();
                } catch (RuntimeException ignored) {
                }
                at.release();
            }
        }
    }

    private void hud(Canvas cv, int w, int h) {
        float d = getResources().getDisplayMetrics().density;
        tp.setColor(Color.WHITE);
        tp.setFakeBoldText(true);
        tp.setShadowLayer(4 * d, 0, d, 0xAA000000);
        tp.setTextAlign(Paint.Align.LEFT);
        tp.setTextSize(22 * d);
        float x = 14 * d, y = 34 * d;
        cv.drawText("Lap " + Math.max(1, Math.min(LAPS, me.lap + 1)) + "/" + LAPS, x, y, tp);
        tp.setTextSize(30 * d);
        cv.drawText(RaceGame.ORD[place()] + " of " + cars.length, x, y + 36 * d, tp);
        tp.setTextSize(17 * d);
        cv.drawText(RaceGame.time(me.finished ? me.finishT : clock) + "   " + Math.round(me.speed() * 3.6f / SPEED_SCALE) + " km/h", x, y + 64 * d, tp);
        // boost tank
        float bx = x, by = y + 78 * d, bw = 110 * d, bh = 9 * d;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x66000000);
        rf.set(bx, by, bx + bw, by + bh);
        cv.drawRoundRect(rf, bh / 2, bh / 2, p);
        p.setColor(me.boosting ? 0xFFFFFFFF : 0xFF50BEFF);
        rf.set(bx, by, bx + bw * me.tank / me.tankCap, by + bh);
        cv.drawRoundRect(rf, bh / 2, bh / 2, p);
        tp.setTextSize(12 * d);
        cv.drawText(me.tankCap > 2.5f ? "🚀 nitro" : "🚀 boost", bx + bw + 6 * d, by + bh, tp);
        // minimap
        cv.save();
        cv.translate(w - miniSize - 10 * d, 10 * d);
        p.setColor(0x55000000);
        rf.set(0, 0, miniSize, miniSize);
        cv.drawRoundRect(rf, 12 * d, 12 * d, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4 * d);
        p.setColor(0xDDFFFFFF);
        cv.drawPath(mini, p);
        p.setStyle(Paint.Style.FILL);
        for (Car c : cars) {
            if (c == me) continue;
            p.setColor(c.col);
            cv.drawCircle(miniX(c.x), miniY(c.y), 4 * d, p);
        }
        p.setColor(Color.WHITE);
        cv.drawCircle(miniX(me.x), miniY(me.y), 6.5f * d, p);
        p.setColor(me.col);
        cv.drawCircle(miniX(me.x), miniY(me.y), 4.5f * d, p);
        cv.restore();
        // countdown
        if (countdown > -0.8f) {
            String s = countdown > 0 ? String.valueOf((int) Math.ceil(countdown)) : "GO!";
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(110 * d);
            tp.setColor(countdown > 0 ? 0xFFFFEB3B : 0xFF76FF03);
            cv.drawText(s, w / 2f, h * 0.42f, tp);
        }
        if (me.finished) {
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(52 * d);
            tp.setColor(0xFFFFEB3B);
            cv.drawText("FINISH! 🏁", w / 2f, h * 0.42f, tp);
        }
        tp.setShadowLayer(0, 0, 0, 0);
    }
}
