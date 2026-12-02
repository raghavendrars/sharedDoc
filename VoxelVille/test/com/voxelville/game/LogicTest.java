package com.voxelville.game;

import java.io.File;

/** Plain-JVM checks for the Android-free game and play-time logic. Run with tools/test.sh. */
public final class LogicTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS " : "FAIL ") + what);
        if (!ok) failures++;
    }

    public static void main(String[] args) throws Exception {
        // ---- Play-time rules ----
        long h = 3600_000L, m = 60_000L;
        check(TimeRules.withinWindow(8 * h, 7 * 60, 20 * 60), "8:00 inside 07-20");
        check(!TimeRules.withinWindow(21 * h, 7 * 60, 20 * 60), "21:00 outside 07-20");
        check(!TimeRules.withinWindow(20 * h, 7 * 60, 20 * 60), "20:00 is the end (exclusive)");
        check(TimeRules.withinWindow(23 * h, 22 * 60, 2 * 60), "23:00 inside overnight 22-02");
        check(TimeRules.withinWindow(1 * h, 22 * 60, 2 * 60), "01:00 inside overnight 22-02");
        check(!TimeRules.withinWindow(3 * h, 22 * 60, 2 * 60), "03:00 outside overnight 22-02");
        check(TimeRules.windowRemaining(19 * h + 30 * m, 7 * 60, 20 * 60) == 30 * m, "30 min left before 20:00");
        check(TimeRules.windowRemaining(23 * h, 22 * 60, 2 * 60) == 3 * h, "3 h left overnight");
        check(TimeRules.windowRemaining(21 * h, 7 * 60, 20 * 60) == 0, "nothing left outside window");
        check(TimeRules.limitRemaining(60, 0, 45 * m) == 15 * m, "60 min limit, 45 used -> 15 left");
        check(TimeRules.limitRemaining(60, 15, 70 * m) == 5 * m, "bonus minutes extend the limit");
        check(TimeRules.limitRemaining(30, 0, 40 * m) == 0, "never negative");
        check(TimeRules.format(65_000).equals("1:05"), "format 1:05");
        check(TimeRules.format(3 * h + 7 * m + 9000).equals("3:07:09"), "format 3:07:09");
        check(TimeRules.clock(7 * 60 + 5).equals("07:05"), "clock 07:05");

        // ---- World generation ----
        World w = new World();
        long t0 = System.nanoTime();
        w.generate(12345);
        System.out.println("     generate took " + (System.nanoTime() - t0) / 1_000_000 + " ms");
        int counts[] = new int[16];
        for (byte b : w.blocks) counts[b]++;
        check(counts[Blocks.GRASS] > 2000, "grass exists (" + counts[Blocks.GRASS] + ")");
        check(counts[Blocks.WATER] > 0, "water exists (" + counts[Blocks.WATER] + ")");
        check(counts[Blocks.LOG] > 50 && counts[Blocks.LEAVES] > 500, "trees exist");
        check(counts[Blocks.BEDROCK] == World.SX * World.SZ, "bedrock floor complete");

        // ---- Player physics ----
        Player p = new Player();
        p.spawn(w);
        Input in = new Input();
        Game g = new Game(w, p, in);
        int sx = (int) p.x, sz = (int) p.z;
        for (int i = 0; i < 120; i++) g.update(1 / 60f);
        int top = w.topY(sx, sz);
        boolean standing = p.onGround || p.inWater;
        check(standing && !p.collides(w, p.x, p.y, p.z), "player settles without clipping (y=" + p.y + ", top=" + top + ")");

        // Flat test arena for deterministic movement checks.
        World flat = new World();
        for (int x = 0; x < World.SX; x++)
            for (int z = 0; z < World.SZ; z++)
                for (int y = 0; y <= 10; y++) flat.blocks[World.idx(x, y, z)] = y == 0 ? Blocks.BEDROCK : Blocks.STONE;
        Player q = new Player();
        q.x = 64.5; q.z = 64.5; q.y = 15;
        Input qi = new Input();
        Game qg = new Game(flat, q, qi);
        for (int i = 0; i < 120; i++) qg.update(1 / 60f);
        check(q.onGround && Math.abs(q.y - 11) < 1e-6, "falls and lands exactly on y=11 (" + q.y + ")");

        double startZ = q.z;
        qi.moveY = 1; // walk forward (-Z)
        for (int i = 0; i < 60; i++) qg.update(1 / 60f);
        qi.moveY = 0;
        check(q.z < startZ - 3.5 && q.z > startZ - 5, "walks ~4.4 blocks in 1 s (" + (startZ - q.z) + ")");

        // Wall: player must stop at it.
        for (int y = 11; y <= 13; y++) for (int x = 0; x < World.SX; x++) flat.blocks[World.idx(x, y, 55)] = Blocks.STONE;
        qi.moveY = 1;
        for (int i = 0; i < 240; i++) qg.update(1 / 60f);
        qi.moveY = 0;
        check(q.z - Player.HW >= 56 - 1e-3 && q.z < 56.5, "stops at a 3-high wall (z=" + q.z + ")");

        // Step: one-block step triggers auto-jump.
        for (int x = 0; x < World.SX; x++) for (int z = 40; z < 50; z++) flat.blocks[World.idx(x, 11, z)] = Blocks.STONE;
        q.x = 64.5; q.z = 52.5; q.y = 11; q.vy = 0;
        for (int y = 11; y <= 13; y++) for (int x = 0; x < World.SX; x++) flat.blocks[World.idx(x, y, 55)] = Blocks.AIR;
        qi.moveY = 1;
        for (int i = 0; i < 90; i++) qg.update(1 / 60f);
        qi.moveY = 0;
        for (int i = 0; i < 60; i++) qg.update(1 / 60f);
        check(Math.abs(q.y - 12) < 1e-6 && q.z < 50, "auto-jumps up a 1-block step (y=" + q.y + ", z=" + q.z + ")");

        // Jump height.
        double base = q.y, peak = q.y;
        qi.jump = true;
        qg.update(1 / 60f);
        qi.jump = false;
        for (int i = 0; i < 80; i++) { qg.update(1 / 60f); peak = Math.max(peak, q.y); }
        check(peak - base > 1.1 && peak - base < 1.6, "jump height ~1.3 blocks (" + (peak - base) + ")");

        // ---- Raycast / break / place ----
        q.x = 64.5; q.y = 12; q.z = 45.5; q.pitch = (float) Math.toRadians(-89); q.yaw = 0;
        qg.update(1 / 60f);
        check(qg.hasTarget && qg.target[1] == 11 && qg.target[4] == 1, "looking down targets block under feet, top face");
        q.pitch = 0;
        for (int y = 12; y <= 14; y++) flat.blocks[World.idx(64, y, 42)] = Blocks.STONE;
        qg.update(1 / 60f);
        check(qg.hasTarget && qg.target[2] == 42 && qg.target[5] == 1, "looking ahead targets wall at z=42, +Z face");
        qi.selected = 6; // bricks
        qi.pressPlace();
        qg.update(1 / 60f);
        check(flat.get(64, 13, 43) == Blocks.BRICK, "place puts a brick in front of the wall");
        qi.pressBreak();
        qg.update(1 / 60f);
        check(flat.get(64, 13, 43) == Blocks.AIR, "break removes it again");
        q.pitch = (float) Math.toRadians(-89);
        qg.update(1 / 60f);
        qi.pressPlace();
        for (int i = 0; i < 20; i++) qg.update(1 / 60f);
        check(flat.get(64, 12, 45) == Blocks.AIR, "cannot place a block inside yourself");

        // ---- Save / load ----
        File f = File.createTempFile("world", ".dat");
        w.set(10, 40, 10, Blocks.GLASS);
        w.save(f, p);
        World w2 = new World();
        Player p2 = new Player();
        check(w2.load(f, p2), "world loads");
        check(java.util.Arrays.equals(w.blocks, w2.blocks) && p2.x == p.x && p2.y == p.y && w2.seed == 12345,
                "save/load round-trips blocks and player (" + f.length() / 1024 + " KB)");
        f.delete();

        System.out.println(failures == 0 ? "\nAll tests passed" : "\n" + failures + " FAILED");
        System.exit(failures == 0 ? 0 : 1);
    }
}
