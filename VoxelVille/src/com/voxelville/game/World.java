package com.voxelville.game;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Random;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** A fixed-size voxel world split into 16x16 column chunks for meshing. */
final class World {
    static final int SX = 128, SY = 64, SZ = 128, CS = 16;
    static final int NCX = SX / CS, NCZ = SZ / CS;
    static final int WATER_LEVEL = 22;
    private static final int MAGIC = 0x56584C31; // "VXL1"

    final byte[] blocks = new byte[SX * SY * SZ];
    /** Chunks whose mesh must be rebuilt. Only touched on the GL thread once the game runs. */
    final boolean[] dirty = new boolean[NCX * NCZ];
    long seed;

    static int idx(int x, int y, int z) {
        return (x * SZ + z) * SY + y;
    }

    static boolean inBounds(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < SX && y < SY && z < SZ;
    }

    byte get(int x, int y, int z) {
        if (y < 0) return Blocks.BEDROCK;
        if (!inBounds(x, y, z)) return Blocks.AIR;
        return blocks[idx(x, y, z)];
    }

    /** The world edges and floor act as invisible walls. */
    boolean isSolidForPhysics(int x, int y, int z) {
        if (x < 0 || z < 0 || x >= SX || z >= SZ || y < 0) return true;
        if (y >= SY) return false;
        return Blocks.isSolid(blocks[idx(x, y, z)]);
    }

    void set(int x, int y, int z, byte b) {
        if (!inBounds(x, y, z)) return;
        blocks[idx(x, y, z)] = b;
        int cx = x / CS, cz = z / CS;
        markDirty(cx, cz);
        if (x % CS == 0) markDirty(cx - 1, cz);
        if (x % CS == CS - 1) markDirty(cx + 1, cz);
        if (z % CS == 0) markDirty(cx, cz - 1);
        if (z % CS == CS - 1) markDirty(cx, cz + 1);
    }

    void markDirty(int cx, int cz) {
        if (cx >= 0 && cz >= 0 && cx < NCX && cz < NCZ) dirty[cx * NCZ + cz] = true;
    }

    void markAllDirty() {
        for (int i = 0; i < dirty.length; i++) dirty[i] = true;
    }

    /** Highest non-air block in a column, or -1. */
    int topY(int x, int z) {
        for (int y = SY - 1; y >= 0; y--) if (blocks[idx(x, y, z)] != Blocks.AIR) return y;
        return -1;
    }

    void generate(long seed) {
        this.seed = seed;
        java.util.Arrays.fill(blocks, Blocks.AIR);
        Noise hills = new Noise(seed), shape = new Noise(seed * 31 + 7);
        Random rnd = new Random(seed);
        int[] heights = new int[SX * SZ];
        for (int x = 0; x < SX; x++) {
            for (int z = 0; z < SZ; z++) {
                double h = hills.fractal(x / 40.0, z / 40.0, 4);
                double m = shape.fractal(x / 90.0, z / 90.0, 2);
                int height = (int) (8 + h * 26 + (m - 0.5) * 14);
                height = Math.max(4, Math.min(SY - 10, height));
                heights[x * SZ + z] = height;
                boolean beach = height <= WATER_LEVEL + 1;
                for (int y = 0; y <= height; y++) {
                    byte b;
                    if (y == 0) b = Blocks.BEDROCK;
                    else if (y < height - 3) b = Blocks.STONE;
                    else if (beach) b = Blocks.SAND;
                    else if (y < height) b = Blocks.DIRT;
                    else b = Blocks.GRASS;
                    blocks[idx(x, y, z)] = b;
                }
                for (int y = height + 1; y <= WATER_LEVEL; y++) blocks[idx(x, y, z)] = Blocks.WATER;
            }
        }
        int trees = SX * SZ / 110;
        for (int i = 0; i < trees; i++) {
            int x = 3 + rnd.nextInt(SX - 6), z = 3 + rnd.nextInt(SZ - 6);
            int h = heights[x * SZ + z];
            if (blocks[idx(x, h, z)] == Blocks.GRASS) growTree(x, h + 1, z, rnd);
        }
        markAllDirty();
    }

    private void growTree(int x, int y, int z, Random rnd) {
        int trunk = 4 + rnd.nextInt(2);
        if (y + trunk + 2 >= SY) return;
        for (int dy = -2; dy <= 1; dy++) {
            int r = dy < 0 ? 2 : 1;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                    if (corner && (dy == 1 || rnd.nextInt(2) == 0)) continue;
                    int lx = x + dx, ly = y + trunk + dy, lz = z + dz;
                    if (inBounds(lx, ly, lz) && blocks[idx(lx, ly, lz)] == Blocks.AIR) {
                        blocks[idx(lx, ly, lz)] = Blocks.LEAVES;
                    }
                }
            }
        }
        for (int i = 0; i < trunk; i++) blocks[idx(x, y + i, z)] = Blocks.LOG;
        blocks[idx(x, y - 1, z)] = Blocks.DIRT;
    }

    // ---- Persistence -------------------------------------------------------------------------

    void save(File file, Player p) throws IOException {
        File tmp = new File(file.getPath() + ".tmp");
        DataOutputStream out = new DataOutputStream(new BufferedOutputStream(
                new GZIPOutputStream(new FileOutputStream(tmp)), 1 << 16));
        try {
            out.writeInt(MAGIC);
            out.writeLong(seed);
            out.writeDouble(p.x);
            out.writeDouble(p.y);
            out.writeDouble(p.z);
            out.writeFloat(p.yaw);
            out.writeFloat(p.pitch);
            out.writeBoolean(p.flying);
            out.write(blocks);
        } finally {
            out.close();
        }
        if (!tmp.renameTo(file)) throw new IOException("Could not save world");
    }

    /** Loads into this world and the player. Returns false if the file is missing or invalid. */
    boolean load(File file, Player p) {
        if (!file.exists()) return false;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new BufferedInputStream(
                    new GZIPInputStream(new FileInputStream(file)), 1 << 16));
            if (in.readInt() != MAGIC) return false;
            seed = in.readLong();
            p.x = in.readDouble();
            p.y = in.readDouble();
            p.z = in.readDouble();
            p.yaw = in.readFloat();
            p.pitch = in.readFloat();
            p.flying = in.readBoolean();
            in.readFully(blocks);
            markAllDirty();
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) {}
        }
    }
}
