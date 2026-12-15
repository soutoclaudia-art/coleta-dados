package br.terra.core;

import java.util.Random;

/** Tipos de bloco e suas propriedades. IDs de bloco tambem sao IDs de item. */
public final class Blocks {
    public static final int AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, COBBLE = 4, SAND = 5, GRAVEL = 6,
            LOG = 7, LEAVES = 8, PLANKS = 9, GLASS = 10, WATER = 11, COAL_ORE = 12, IRON_ORE = 13,
            BEDROCK = 14, BRICK = 15, SNOW = 16, STONE_BRICK = 17, RED = 18, BLUE = 19, YELLOW = 20,
            WHITE = 21, BLACK = 22, GREEN = 23, LAMP = 24;
    public static final int COUNT = 25;

    public static final int TOOL_NONE = 0, TOOL_PICK = 1, TOOL_AXE = 2, TOOL_SWORD = 3;

    public static final String[] NAME = new String[COUNT];
    public static final int[] TOP = new int[COUNT], SIDE = new int[COUNT], BOTTOM = new int[COUNT];
    public static final float[] HARD = new float[COUNT];
    public static final int[] TOOL = new int[COUNT];
    /** 0 = qualquer coisa coleta; 1 = picareta de madeira ou melhor; 2 = pedra ou melhor; -1 = inquebravel. */
    public static final int[] MIN_TIER = new int[COUNT];
    public static final boolean[] OPAQUE = new boolean[COUNT];
    public static final boolean[] SOLID = new boolean[COUNT];

    private static void def(int id, String name, int top, int side, int bottom, float hard, int tool, int tier) {
        NAME[id] = name;
        TOP[id] = top;
        SIDE[id] = side;
        BOTTOM[id] = bottom;
        HARD[id] = hard;
        TOOL[id] = tool;
        MIN_TIER[id] = tier;
        OPAQUE[id] = true;
        SOLID[id] = true;
    }

    private static void def(int id, String name, int tile, float hard, int tool, int tier) {
        def(id, name, tile, tile, tile, hard, tool, tier);
    }

    static {
        NAME[AIR] = "Ar";
        def(GRASS, "Grama", Tex.GRASS_TOP, Tex.GRASS_SIDE, Tex.DIRT, 0.6f, TOOL_NONE, 0);
        def(DIRT, "Terra", Tex.DIRT, 0.5f, TOOL_NONE, 0);
        def(STONE, "Pedra", Tex.STONE, 1.5f, TOOL_PICK, 1);
        def(COBBLE, "Pedregulho", Tex.COBBLE, 2f, TOOL_PICK, 1);
        def(SAND, "Areia", Tex.SAND, 0.5f, TOOL_NONE, 0);
        def(GRAVEL, "Cascalho", Tex.GRAVEL, 0.6f, TOOL_NONE, 0);
        def(LOG, "Tronco", Tex.LOG_TOP, Tex.LOG_SIDE, Tex.LOG_TOP, 2f, TOOL_AXE, 0);
        def(LEAVES, "Folhas", Tex.LEAVES, 0.2f, TOOL_NONE, 0);
        def(PLANKS, "Tábuas", Tex.PLANKS, 2f, TOOL_AXE, 0);
        def(GLASS, "Vidro", Tex.GLASS, 0.3f, TOOL_NONE, 0);
        OPAQUE[GLASS] = false;
        def(WATER, "Água", Tex.WATER, -1f, TOOL_NONE, -1);
        OPAQUE[WATER] = false;
        SOLID[WATER] = false;
        def(COAL_ORE, "Minério de carvão", Tex.COAL_ORE, 3f, TOOL_PICK, 1);
        def(IRON_ORE, "Minério de ferro", Tex.IRON_ORE, 3f, TOOL_PICK, 2);
        def(BEDROCK, "Rocha-mãe", Tex.BEDROCK, -1f, TOOL_PICK, -1);
        def(BRICK, "Tijolos", Tex.BRICK, 2f, TOOL_PICK, 1);
        def(SNOW, "Neve", Tex.SNOW, 0.3f, TOOL_NONE, 0);
        def(STONE_BRICK, "Tijolos de pedra", Tex.STONE_BRICK, 1.5f, TOOL_PICK, 1);
        def(RED, "Bloco vermelho", Tex.C_RED, 0.8f, TOOL_NONE, 0);
        def(BLUE, "Bloco azul", Tex.C_BLUE, 0.8f, TOOL_NONE, 0);
        def(YELLOW, "Bloco amarelo", Tex.C_YELLOW, 0.8f, TOOL_NONE, 0);
        def(WHITE, "Bloco branco", Tex.C_WHITE, 0.8f, TOOL_NONE, 0);
        def(BLACK, "Bloco preto", Tex.C_BLACK, 0.8f, TOOL_NONE, 0);
        def(GREEN, "Bloco verde", Tex.C_GREEN, 0.8f, TOOL_NONE, 0);
        def(LAMP, "Lampião", Tex.LAMP, 0.4f, TOOL_NONE, 0);
    }

    public static boolean emissive(int id) { return id == LAMP; }

    /** O que o bloco deixa ao ser quebrado (0 = nada). */
    public static int drop(int b, Random r) {
        switch (b) {
            case GRASS: return DIRT;
            case STONE: return COBBLE;
            case COAL_ORE: return Items.COAL;
            case LEAVES: return r.nextFloat() < 0.10f ? Items.APPLE : (r.nextFloat() < 0.15f ? Items.STICK : 0);
            case GLASS: return 0;
            case BEDROCK: return 0;
            case WATER: return 0;
            default: return b;
        }
    }

    private Blocks() {}
}
