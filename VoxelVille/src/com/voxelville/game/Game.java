package com.voxelville.game;

/** Game rules: applies input to the player and handles breaking/placing blocks. Runs on the GL thread. */
final class Game {
    static final double REACH = 6;
    /** Look sensitivity in radians per dp dragged. */
    static final float LOOK_SENS = 0.0065f;

    final World world;
    final Player player;
    final Input input;
    volatile boolean paused;
    volatile boolean flying;

    boolean hasTarget;
    final int[] target = new int[6]; // hit x,y,z then face normal x,y,z

    private final float[] look = new float[2];
    private float breakTimer, placeTimer;

    Game(World world, Player player, Input input) {
        this.world = world;
        this.player = player;
        this.input = input;
        this.flying = player.flying;
    }

    void update(float dt) {
        input.consumeLook(look);
        if (paused) {
            input.consumeBreak();
            input.consumePlace();
            input.consumeFlyToggle();
            return;
        }
        player.yaw += look[0] * LOOK_SENS;
        player.pitch -= look[1] * LOOK_SENS;
        float lim = (float) Math.toRadians(89);
        if (player.pitch > lim) player.pitch = lim;
        if (player.pitch < -lim) player.pitch = -lim;
        if (input.consumeFlyToggle()) {
            player.flying = !player.flying;
            player.vy = 0;
        }
        flying = player.flying;

        player.update(dt, world, input.moveX, input.moveY, input.jump, input.down);

        double cp = Math.cos(player.pitch);
        hasTarget = raycast(world, player.x, player.y + Player.EYE, player.z,
                cp * Math.sin(player.yaw), Math.sin(player.pitch), -cp * Math.cos(player.yaw), REACH, target);

        breakTimer -= dt;
        placeTimer -= dt;
        boolean breakNow = input.consumeBreak() || (input.breakHeld && breakTimer <= 0);
        boolean placeNow = input.consumePlace() || (input.placeHeld && placeTimer <= 0);
        if (breakNow) {
            breakTimer = 0.3f;
            if (hasTarget) breakTarget();
        }
        if (placeNow) {
            placeTimer = 0.3f;
            if (hasTarget) placeAtTarget(Blocks.HOTBAR[Math.max(0, Math.min(Blocks.HOTBAR.length - 1, input.selected))]);
        }
    }

    void breakTarget() {
        int x = target[0], y = target[1], z = target[2];
        if (world.get(x, y, z) == Blocks.BEDROCK) return;
        world.set(x, y, z, Blocks.AIR);
    }

    boolean placeAtTarget(byte block) {
        int x = target[0] + target[3], y = target[1] + target[4], z = target[2] + target[5];
        if (!World.inBounds(x, y, z)) return false;
        byte existing = world.get(x, y, z);
        if (existing != Blocks.AIR && existing != Blocks.WATER) return false;
        if (player.intersectsBlock(x, y, z)) return false;
        world.set(x, y, z, block);
        return true;
    }

    /** Voxel DDA ray cast. Fills out[0..2] with the hit block and out[3..5] with the hit face normal. */
    static boolean raycast(World w, double ox, double oy, double oz, double dx, double dy, double dz,
                           double max, int[] out) {
        int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz);
        int stepX = dx > 0 ? 1 : -1, stepY = dy > 0 ? 1 : -1, stepZ = dz > 0 ? 1 : -1;
        double inf = Double.POSITIVE_INFINITY;
        double tDeltaX = dx != 0 ? Math.abs(1 / dx) : inf;
        double tDeltaY = dy != 0 ? Math.abs(1 / dy) : inf;
        double tDeltaZ = dz != 0 ? Math.abs(1 / dz) : inf;
        double tMaxX = dx != 0 ? (dx > 0 ? (x + 1 - ox) : (ox - x)) * tDeltaX : inf;
        double tMaxY = dy != 0 ? (dy > 0 ? (y + 1 - oy) : (oy - y)) * tDeltaY : inf;
        double tMaxZ = dz != 0 ? (dz > 0 ? (z + 1 - oz) : (oz - z)) * tDeltaZ : inf;
        int nx = 0, ny = 0, nz = 0;
        double t = 0;
        while (t <= max) {
            if (Blocks.isTargetable(w.get(x, y, z)) && World.inBounds(x, y, z)) {
                out[0] = x; out[1] = y; out[2] = z;
                out[3] = nx; out[4] = ny; out[5] = nz;
                return true;
            }
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX; t = tMaxX; tMaxX += tDeltaX; nx = -stepX; ny = 0; nz = 0;
            } else if (tMaxY < tMaxZ) {
                y += stepY; t = tMaxY; tMaxY += tDeltaY; nx = 0; ny = -stepY; nz = 0;
            } else {
                z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ; nx = 0; ny = 0; nz = -stepZ;
            }
        }
        return false;
    }
}
