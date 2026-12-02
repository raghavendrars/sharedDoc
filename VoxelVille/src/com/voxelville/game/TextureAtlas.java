package com.voxelville.game;

import android.graphics.Bitmap;

import java.util.Random;

/** Paints all block textures procedurally into a 4x4 atlas of 16px tiles. */
final class TextureAtlas {
    static final int TILE = 16, COLS = 4, SIZE = TILE * COLS;
    private static final float EPS = 1f / 1024f;

    private TextureAtlas() {}

    static float u0(int tile) { return (tile % COLS) / (float) COLS + EPS; }
    static float v0(int tile) { return (tile / COLS) / (float) COLS + EPS; }
    static float span() { return 1f / COLS - 2 * EPS; }

    static Bitmap create() {
        int[] px = new int[SIZE * SIZE];
        Random r = new Random(1234);
        for (int t = 0; t <= Blocks.T_BEDROCK; t++) {
            int ox = (t % COLS) * TILE, oy = (t / COLS) * TILE;
            for (int y = 0; y < TILE; y++)
                for (int x = 0; x < TILE; x++)
                    px[(oy + y) * SIZE + ox + x] = paint(t, x, y, r);
        }
        return Bitmap.createBitmap(px, SIZE, SIZE, Bitmap.Config.ARGB_8888);
    }

    private static int argb(int a, int r, int g, int b) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : v > 255 ? 255 : v;
    }

    private static int shade(Random rnd, int r, int g, int b, int amt) {
        int d = rnd.nextInt(amt * 2 + 1) - amt;
        return argb(255, r + d, g + d, b + d);
    }

    private static int paint(int tile, int x, int y, Random rnd) {
        switch (tile) {
            case Blocks.T_GRASS_TOP:
                return shade(rnd, 96, 164, 56, 18);
            case Blocks.T_GRASS_SIDE: {
                int edge = 3 + ((x * 7 + 3) % 5 == 0 ? 1 : 0) + ((x * 3) % 4 == 0 ? 1 : 0);
                return y < edge ? shade(rnd, 90, 156, 52, 16) : shade(rnd, 134, 96, 67, 16);
            }
            case Blocks.T_DIRT:
                return shade(rnd, 134, 96, 67, 18);
            case Blocks.T_STONE: {
                int c = shade(rnd, 128, 128, 128, 14);
                return rnd.nextInt(9) == 0 ? shade(rnd, 100, 100, 104, 8) : c;
            }
            case Blocks.T_SAND:
                return shade(rnd, 222, 210, 160, 10);
            case Blocks.T_WATER: {
                boolean wave = ((x + y * 2) % 7 == 0);
                int d = rnd.nextInt(11) - 5;
                return wave ? argb(170, 90 + d, 150 + d, 235) : argb(165, 40 + d, 96 + d, 210 + d);
            }
            case Blocks.T_LOG_SIDE: {
                boolean stripe = x % 4 == 1 || (x % 5 == 3 && y % 3 != 0);
                return stripe ? shade(rnd, 80, 62, 38, 6) : shade(rnd, 108, 84, 52, 10);
            }
            case Blocks.T_LOG_TOP: {
                double d = Math.hypot(x - 7.5, y - 7.5);
                if (d > 6.8) return shade(rnd, 96, 74, 46, 8);
                return ((int) d) % 2 == 0 ? shade(rnd, 176, 140, 88, 8) : shade(rnd, 150, 116, 70, 8);
            }
            case Blocks.T_LEAVES:
                if (rnd.nextInt(5) == 0) return 0;
                return shade(rnd, 58, 134, 42, 22);
            case Blocks.T_PLANKS: {
                int row = y / 4;
                int seam = (row % 2 == 0) ? 5 : 12;
                if (y % 4 == 3 || x == seam) return shade(rnd, 120, 92, 54, 6);
                return shade(rnd, 168, 134, 82, 10);
            }
            case Blocks.T_COBBLE: {
                // Cheap cellular pattern: distance to scattered stone centres.
                int[][] c = {{3, 3}, {11, 2}, {7, 8}, {2, 12}, {13, 10}, {8, 14}, {15, 15}, {0, 7}};
                double best = 99, second = 99;
                int id = 0;
                for (int i = 0; i < c.length; i++) {
                    double dx = Math.min(Math.abs(x - c[i][0]), 16 - Math.abs(x - c[i][0]));
                    double dy = Math.min(Math.abs(y - c[i][1]), 16 - Math.abs(y - c[i][1]));
                    double dd = Math.hypot(dx, dy);
                    if (dd < best) { second = best; best = dd; id = i; } else if (dd < second) second = dd;
                }
                if (second - best < 1.2) return shade(rnd, 70, 70, 72, 6);
                int base = 110 + (id * 23) % 50;
                return shade(rnd, base, base, base + 2, 8);
            }
            case Blocks.T_BRICK: {
                int row = y / 4;
                boolean mortar = y % 4 == 3 || ((x + (row % 2 == 0 ? 0 : 4)) % 8 == 7);
                return mortar ? shade(rnd, 196, 190, 178, 6) : shade(rnd, 156, 66, 48, 14);
            }
            case Blocks.T_GLASS: {
                boolean border = x == 0 || y == 0 || x == 15 || y == 15;
                boolean glint = (x - y == 3 || x - y == 4) && x > 4 && x < 13;
                if (border) return argb(255, 210, 230, 240);
                if (glint) return argb(255, 245, 250, 255);
                return 0;
            }
            default:
                return shade(rnd, 60, 60, 62, 30);
        }
    }
}
