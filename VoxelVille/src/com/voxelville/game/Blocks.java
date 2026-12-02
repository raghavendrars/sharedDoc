package com.voxelville.game;

/** Block ids, their properties and which atlas tile each face uses. */
final class Blocks {
    static final byte AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, SAND = 4, WATER = 5, LOG = 6,
            LEAVES = 7, PLANKS = 8, COBBLE = 9, BRICK = 10, GLASS = 11, BEDROCK = 12;

    /** Blocks the player can choose from the hotbar. */
    static final byte[] HOTBAR = {GRASS, DIRT, STONE, COBBLE, PLANKS, LOG, BRICK, GLASS, SAND};

    // Atlas tile ids (see TextureAtlas).
    static final int T_GRASS_TOP = 0, T_GRASS_SIDE = 1, T_DIRT = 2, T_STONE = 3, T_SAND = 4,
            T_WATER = 5, T_LOG_SIDE = 6, T_LOG_TOP = 7, T_LEAVES = 8, T_PLANKS = 9, T_COBBLE = 10,
            T_BRICK = 11, T_GLASS = 12, T_BEDROCK = 13;

    private Blocks() {}

    /** Blocks the player collides with. */
    static boolean isSolid(byte b) {
        return b != AIR && b != WATER;
    }

    /** Blocks that completely hide the faces behind them. */
    static boolean isOpaque(byte b) {
        return b != AIR && b != WATER && b != LEAVES && b != GLASS;
    }

    /** Blocks the crosshair can select. */
    static boolean isTargetable(byte b) {
        return b != AIR && b != WATER;
    }

    /** @param face 0 = top, 1 = bottom, 2..5 = sides */
    static int tile(byte b, int face) {
        switch (b) {
            case GRASS: return face == 0 ? T_GRASS_TOP : face == 1 ? T_DIRT : T_GRASS_SIDE;
            case DIRT: return T_DIRT;
            case STONE: return T_STONE;
            case SAND: return T_SAND;
            case WATER: return T_WATER;
            case LOG: return face <= 1 ? T_LOG_TOP : T_LOG_SIDE;
            case LEAVES: return T_LEAVES;
            case PLANKS: return T_PLANKS;
            case COBBLE: return T_COBBLE;
            case BRICK: return T_BRICK;
            case GLASS: return T_GLASS;
            default: return T_BEDROCK;
        }
    }

    static String name(byte b) {
        switch (b) {
            case GRASS: return "Grass";
            case DIRT: return "Dirt";
            case STONE: return "Stone";
            case SAND: return "Sand";
            case WATER: return "Water";
            case LOG: return "Log";
            case LEAVES: return "Leaves";
            case PLANKS: return "Planks";
            case COBBLE: return "Cobblestone";
            case BRICK: return "Bricks";
            case GLASS: return "Glass";
            case BEDROCK: return "Bedrock";
            default: return "Air";
        }
    }
}
