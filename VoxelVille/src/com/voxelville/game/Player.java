package com.voxelville.game;

/** First-person player with simple AABB physics against the voxel grid. */
final class Player {
    static final double HW = 0.3, H = 1.8, EYE = 1.62;
    private static final double GRAVITY = 26, JUMP_V = 8.4;

    double x, y, z, vx, vy, vz;
    /** Radians. yaw 0 looks toward -Z; pitch positive looks up. */
    float yaw, pitch;
    boolean onGround, flying, inWater;
    private boolean wasOnGround, wantsMove;

    void spawn(World w) {
        int sx = World.SX / 2, sz = World.SZ / 2;
        x = sx + 0.5;
        z = sz + 0.5;
        y = w.topY(sx, sz) + 1;
        vx = vy = vz = 0;
        yaw = 0;
        pitch = 0;
    }

    void update(float dt, World w, float mx, float my, boolean jump, boolean down) {
        double len = Math.hypot(mx, my);
        if (len > 1) {
            mx /= len;
            my /= len;
        }
        wantsMove = len > 0.05;
        double sy = Math.sin(yaw), cy = Math.cos(yaw);
        double fx = sy, fz = -cy, rx = cy, rz = sy;
        inWater = w.get((int) Math.floor(x), (int) Math.floor(y + 0.4), (int) Math.floor(z)) == Blocks.WATER;
        double speed = flying ? 9 : (inWater ? 2.6 : 4.4);
        vx = (fx * my + rx * mx) * speed;
        vz = (fz * my + rz * mx) * speed;
        if (flying) {
            vy = jump ? 7 : down ? -7 : 0;
        } else if (inWater) {
            vy -= 8 * dt;
            if (jump) vy = 3.2;
            if (vy < -3) vy = -3;
        } else {
            vy -= GRAVITY * dt;
            if (jump && onGround) vy = JUMP_V;
            if (vy < -45) vy = -45;
        }
        wasOnGround = onGround || inWater;
        onGround = false;
        double dx = vx * dt, dy = vy * dt, dz = vz * dt;
        int steps = (int) Math.ceil(Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) / 0.4);
        if (steps < 1) steps = 1;
        for (int i = 0; i < steps; i++) {
            moveY(w, dy / steps);
            moveX(w, dx / steps);
            moveZ(w, dz / steps);
        }
        if (y > World.SY + 20) y = World.SY + 20;
    }

    boolean collides(World w, double px, double py, double pz) {
        int x0 = (int) Math.floor(px - HW), x1 = (int) Math.floor(px + HW);
        int y0 = (int) Math.floor(py), y1 = (int) Math.floor(py + H);
        int z0 = (int) Math.floor(pz - HW), z1 = (int) Math.floor(pz + HW);
        for (int i = x0; i <= x1; i++)
            for (int j = y0; j <= y1; j++)
                for (int k = z0; k <= z1; k++)
                    if (w.isSolidForPhysics(i, j, k)) return true;
        return false;
    }

    /** True if the block cell overlaps the player's body (used to stop placing blocks inside yourself). */
    boolean intersectsBlock(int bx, int by, int bz) {
        return bx + 1 > x - HW && bx < x + HW && by + 1 > y && by < y + H && bz + 1 > z - HW && bz < z + HW;
    }

    private void moveY(World w, double d) {
        if (d == 0) return;
        double ny = y + d;
        if (!collides(w, x, ny, z)) {
            y = ny;
            return;
        }
        double old = y;
        if (d < 0) {
            y = Math.floor(ny) + 1;
            onGround = true;
        } else {
            y = Math.floor(ny + H) - H - 1e-4;
        }
        if (collides(w, x, y, z)) y = old;
        vy = 0;
    }

    private void tryAutoJump(World w, double nx, double nz) {
        if (!flying && wantsMove && wasOnGround && vy <= 0
                && !collides(w, nx, y + 1.05, nz) && !collides(w, x, y + 1.05, z)) {
            vy = inWater ? 4.5 : JUMP_V;
        }
    }

    private void moveX(World w, double d) {
        if (d == 0) return;
        double nx = x + d;
        if (!collides(w, nx, y, z)) {
            x = nx;
            return;
        }
        tryAutoJump(w, nx, z);
        double old = x;
        x = d > 0 ? Math.floor(nx + HW) - HW - 1e-4 : Math.floor(nx - HW) + 1 + HW + 1e-4;
        if (collides(w, x, y, z)) x = old;
    }

    private void moveZ(World w, double d) {
        if (d == 0) return;
        double nz = z + d;
        if (!collides(w, x, y, nz)) {
            z = nz;
            return;
        }
        tryAutoJump(w, x, nz);
        double old = z;
        z = d > 0 ? Math.floor(nz + HW) - HW - 1e-4 : Math.floor(nz - HW) + 1 + HW + 1e-4;
        if (collides(w, x, y, z)) z = old;
    }
}
