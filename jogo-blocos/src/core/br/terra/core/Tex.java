package br.terra.core;

import java.util.Random;

/** Atlas de texturas 256x256 (16x16 blocos de 16px) gerado proceduralmente. */
public final class Tex {
    /** Atlas final: 512x512, 16x16 blocos de 32px. */
    public static final int SIZE = 512, TILE = 32, PER_ROW = 16;
    /** Desenho base em 16px (itens e icones), ampliado para 32px no fim. */
    private static final int LS = 256, LT = 16;

    public static final int GRASS_TOP = 0, GRASS_SIDE = 1, DIRT = 2, STONE = 3, COBBLE = 4, SAND = 5,
            GRAVEL = 6, LOG_SIDE = 7, LOG_TOP = 8, LEAVES = 9, PLANKS = 10, GLASS = 11, WATER = 12,
            COAL_ORE = 13, IRON_ORE = 14, BEDROCK = 15;
    public static final int BRICK = 16, SNOW = 17, STONE_BRICK = 18, C_RED = 19, C_BLUE = 20, C_YELLOW = 21,
            C_WHITE = 22, C_BLACK = 23, C_GREEN = 24, LAMP = 25, GOLD_ORE = 26, DIAMOND_ORE = 27,
            GOLD_BLOCK = 28, DIAMOND_BLOCK = 29, TORCH = 30, LADDER = 31;
    public static final int TABLE_TOP = 32, TABLE_SIDE = 33, TABLE_FRONT = 34, FURNACE_SIDE = 35,
            FURNACE_FRONT = 36, FURNACE_LIT = 37, FURNACE_TOP = 38, CHEST_TOP = 39, CHEST_SIDE = 40,
            CHEST_FRONT = 41, BED_TOP = 42, BED_SIDE = 43, DOOR_BOTTOM = 44, DOOR_TOP = 45, FARMLAND = 46,
            TALL_GRASS = 47;
    public static final int WHEAT0 = 48, FLOWER_RED = 52, FLOWER_YELLOW = 53, CHECKPOINT = 54, GOAL = 55,
            CAPY_FUR = 56, CAPY_FACE = 57, SHADOW_BODY = 58, SHADOW_FACE = 59, HEART_FULL = 60,
            HEART_HALF = 61, HEART_EMPTY = 62, WHITE = 63;
    public static final int FOOD_FULL = 64, FOOD_HALF = 65, FOOD_EMPTY = 66, ARMOR_ICON = 67, I_STICK = 68,
            I_COAL = 69, I_IRON_BAR = 70, I_GOLD_BAR = 71, I_DIAMOND = 72, I_FLINT = 73, I_LEATHER = 74,
            I_SEEDS = 75, I_WHEAT = 76, I_BREAD = 77, I_MEAT_RAW = 78, I_MEAT_COOKED = 79;
    public static final int I_APPLE = 80, I_GOLDEN_APPLE = 81, I_BOW = 82, I_ARROW = 83, I_HOE = 84,
            I_DOOR = 85, I_BED = 86, PANTS = 87, BREAK0 = 88;
    /** Boneco dos jogadores (tela dividida). */
    public static final int SKIN = 124, FACE = 125, SHIRT1 = 126, SHIRT2 = 127;
    /** Ceu e efeitos (desenhados em 32px no TexHi). */
    public static final int SUN = 128, MOON = 129, SMOKE = 130;
    /** Conteudo da 2.5 (o atlas 132..163 e dos personagens). */
    public static final int I_FEATHER = 164, I_ROD = 165, I_FISH_RAW = 166, I_FISH_COOKED = 167,
            ARCHER_BODY = 168, ARCHER_FACE = 169, BOOMER_BODY = 170, BOOMER_FACE = 171,
            CHICKEN_BODY = 172, CHICKEN_FACE = 173, CACTUS_SIDE = 174, CACTUS_TOP = 175, ICE = 176,
            SWAMP_TOP = 177, SWAMP_SIDE = 178, DEAD_BUSH = 179, SNOW_SIDE = 180, RAIN = 181, SNOWFLAKE = 182,
            MOSSY = 183, XP_ORB = 184;
    /** Ferramentas: I_TOOLS + tipo*4 + (nivel-1). */
    public static final int I_TOOLS = 96;
    /** Armaduras: I_ARMOR + material*4 + peca. */
    public static final int I_ARMOR = 112;

    private final int[] px = new int[LS * LS];
    private final Random rnd = new Random(1234);

    public static int[] build() {
        Tex t = new Tex();
        t.generate();
        return TexHi.build(t.px);
    }

    // ---------------------------------------------------------------- utilidades
    private static int rgb(int r, int g, int b) {
        r = r < 0 ? 0 : (r > 255 ? 255 : r);
        g = g < 0 ? 0 : (g > 255 ? 255 : g);
        b = b < 0 ? 0 : (b > 255 ? 255 : b);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int shade(int c, float f) {
        return rgb((int) (((c >> 16) & 255) * f), (int) (((c >> 8) & 255) * f), (int) ((c & 255) * f));
    }

    private void set(int tile, int x, int y, int c) {
        if (x < 0 || y < 0 || x >= LT || y >= LT) return;
        int tx = (tile % PER_ROW) * LT, ty = (tile / PER_ROW) * LT;
        px[(ty + y) * LS + tx + x] = c;
    }

    private int get(int tile, int x, int y) {
        int tx = (tile % PER_ROW) * LT, ty = (tile / PER_ROW) * LT;
        return px[(ty + y) * LS + tx + x];
    }

    private void noise(int tile, int base, float var) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++)
                set(tile, x, y, shade(base, 1f - var + rnd.nextFloat() * var * 2));
    }

    private void copy(int from, int to) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) set(to, x, y, get(from, x, y));
    }

    private void specks(int tile, int color, int count, int size) {
        for (int i = 0; i < count; i++) {
            int cx = rnd.nextInt(LT), cy = rnd.nextInt(LT);
            for (int j = 0; j < size; j++) {
                set(tile, cx, cy, shade(color, 0.85f + rnd.nextFloat() * 0.3f));
                cx += rnd.nextInt(3) - 1;
                cy += rnd.nextInt(3) - 1;
            }
        }
    }

    private void line(int tile, float x0, float y0, float x1, float y1, float th, int c) {
        int steps = (int) (Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * 3) + 1;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            float x = x0 + (x1 - x0) * t, y = y0 + (y1 - y0) * t;
            for (float dy = -th / 2; dy <= th / 2 + 0.01f; dy += 0.5f)
                for (float dx = -th / 2; dx <= th / 2 + 0.01f; dx += 0.5f)
                    set(tile, Math.round(x + dx), Math.round(y + dy), c);
        }
    }

    private void disc(int tile, float cx, float cy, float rx, float ry, int c, float var) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float dx = (x + 0.5f - cx) / rx, dy = (y + 0.5f - cy) / ry;
                if (dx * dx + dy * dy <= 1f) set(tile, x, y, shade(c, 1f - var + rnd.nextFloat() * var * 2));
            }
    }

    /** Contorno escuro em volta dos pixels opacos (estilo icone). */
    private void outline(int tile, int c) {
        boolean[] op = new boolean[LT * LT];
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) op[y * LT + x] = (get(tile, x, y) >>> 24) != 0;
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                if (op[y * LT + x]) continue;
                boolean n = (x > 0 && op[y * LT + x - 1]) || (x < 15 && op[y * LT + x + 1])
                        || (y > 0 && op[(y - 1) * LT + x]) || (y < 15 && op[(y + 1) * LT + x]);
                if (n) set(tile, x, y, c);
            }
    }

    // ---------------------------------------------------------------- geracao
    private void generate() {
        int grass = rgb(88, 190, 70), dirt = rgb(150, 98, 58), stone = rgb(132, 136, 145);

        noise(DIRT, dirt, 0.12f);
        specks(DIRT, rgb(110, 70, 40), 10, 2);
        specks(DIRT, rgb(180, 130, 85), 6, 1);

        noise(GRASS_TOP, grass, 0.12f);
        specks(GRASS_TOP, rgb(120, 220, 90), 12, 2);
        specks(GRASS_TOP, rgb(60, 150, 55), 8, 2);

        copy(DIRT, GRASS_SIDE);
        for (int x = 0; x < LT; x++) {
            int h = 3 + rnd.nextInt(3);
            for (int y = 0; y < h; y++) set(GRASS_SIDE, x, y, shade(grass, 0.88f + rnd.nextFloat() * 0.24f));
        }

        noise(STONE, stone, 0.08f);
        specks(STONE, rgb(108, 112, 122), 9, 4);
        specks(STONE, rgb(160, 164, 172), 5, 2);

        // pedregulho: pedras arredondadas com rejunte
        noise(COBBLE, rgb(95, 98, 106), 0.05f);
        int[][] stones = {{3, 3, 3}, {10, 2, 3}, {6, 8, 3}, {13, 9, 3}, {2, 12, 3}, {9, 13, 3}, {14, 15, 2}, {0, 7, 2}};
        for (int[] s : stones) disc(COBBLE, s[0] + 0.5f, s[1] + 0.5f, s[2] + 0.4f, s[2], rgb(150, 154, 162), 0.1f);

        noise(SAND, rgb(240, 222, 150), 0.06f);
        specks(SAND, rgb(222, 200, 128), 10, 1);

        noise(GRAVEL, rgb(130, 122, 118), 0.1f);
        specks(GRAVEL, rgb(90, 86, 84), 14, 2);
        specks(GRAVEL, rgb(170, 160, 150), 10, 2);

        int bark = rgb(118, 80, 48);
        noise(LOG_SIDE, bark, 0.08f);
        for (int x = 0; x < LT; x += 3 + rnd.nextInt(2))
            for (int y = 0; y < LT; y++)
                if (rnd.nextFloat() < 0.85f) set(LOG_SIDE, x, y, shade(bark, 0.7f));

        int wood = rgb(214, 170, 100);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float dx = x - 7.5f, dy = y - 7.5f;
                float d = Math.max(Math.abs(dx), Math.abs(dy));
                int c = d > 6.5f ? bark : (((int) d) % 2 == 0 ? wood : shade(wood, 0.85f));
                set(LOG_TOP, x, y, shade(c, 0.95f + rnd.nextFloat() * 0.1f));
            }

        noise(LEAVES, rgb(58, 160, 62), 0.16f);
        specks(LEAVES, rgb(40, 120, 45), 14, 3);
        specks(LEAVES, rgb(110, 205, 95), 8, 1);

        int plank = rgb(205, 160, 96);
        for (int y = 0; y < LT; y++) {
            int row = y / 4;
            for (int x = 0; x < LT; x++) {
                int c = shade(plank, 0.93f + rnd.nextFloat() * 0.12f);
                if (y % 4 == 3) c = shade(plank, 0.62f);
                if ((x + row * 5) % 16 == 0 && y % 4 != 3) c = shade(plank, 0.7f);
                set(PLANKS, x, y, c);
            }
        }

        // vidro: moldura opaca, centro transparente (descartado no shader)
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(GLASS, x, y, edge ? rgb(200, 235, 250) : 0);
            }
        line(GLASS, 3, 6, 6, 3, 1, rgb(235, 250, 255));
        line(GLASS, 4, 9, 9, 4, 1, rgb(235, 250, 255));

        noise(WATER, rgb(50, 120, 230), 0.08f);
        for (int i = 0; i < 6; i++) {
            int y = rnd.nextInt(LT), x = rnd.nextInt(10);
            for (int k = 0; k < 5; k++) set(WATER, x + k, y, rgb(110, 175, 250));
        }

        copy(STONE, COAL_ORE);
        specks(COAL_ORE, rgb(35, 35, 40), 6, 5);
        copy(STONE, IRON_ORE);
        specks(IRON_ORE, rgb(225, 170, 125), 6, 5);

        noise(BEDROCK, rgb(55, 55, 60), 0.25f);
        specks(BEDROCK, rgb(20, 20, 22), 10, 4);

        int brick = rgb(196, 78, 60), mortar = rgb(205, 200, 190);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                int row = y / 4;
                boolean m = y % 4 == 3 || (x + (row % 2) * 4) % 8 == 7;
                set(BRICK, x, y, m ? mortar : shade(brick, 0.9f + rnd.nextFloat() * 0.18f));
            }

        noise(SNOW, rgb(244, 250, 255), 0.04f);
        specks(SNOW, rgb(215, 232, 248), 8, 2);

        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                int row = y / 8;
                boolean m = y % 8 == 7 || (x + row * 8) % 16 == 15;
                set(STONE_BRICK, x, y, m ? rgb(85, 88, 95) : shade(stone, 0.95f + rnd.nextFloat() * 0.12f));
            }

        colorBlock(C_RED, rgb(232, 58, 64));
        colorBlock(C_BLUE, rgb(52, 120, 240));
        colorBlock(C_YELLOW, rgb(252, 206, 48));
        colorBlock(C_WHITE, rgb(245, 245, 245));
        colorBlock(C_BLACK, rgb(40, 40, 46));
        colorBlock(C_GREEN, rgb(70, 200, 90));

        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean frame = x <= 1 || y <= 1 || x >= 14 || y >= 14;
                float d = (float) Math.sqrt((x - 7.5f) * (x - 7.5f) + (y - 7.5f) * (y - 7.5f));
                int glow = rgb(255, (int) (245 - d * 9), (int) (170 - d * 16));
                set(LAMP, x, y, frame ? rgb(90, 62, 40) : glow);
            }

        // minerios e blocos nobres -------------------------------------
        copy(STONE, GOLD_ORE);
        specks(GOLD_ORE, rgb(250, 215, 60), 6, 5);
        copy(STONE, DIAMOND_ORE);
        specks(DIAMOND_ORE, rgb(90, 235, 230), 6, 4);
        metalBlock(GOLD_BLOCK, rgb(250, 205, 50));
        metalBlock(DIAMOND_BLOCK, rgb(95, 225, 220));

        // tocha: cabo nas colunas 7-8, chama nas linhas 6-8 (o mesher usa UV pelo recorte da caixa)
        clear(TORCH);
        for (int y = 9; y < 16; y++) {
            set(TORCH, 7, y, rgb(140, 95, 50));
            set(TORCH, 8, y, rgb(110, 72, 38));
        }
        set(TORCH, 7, 6, rgb(255, 250, 200));
        set(TORCH, 8, 6, rgb(255, 230, 120));
        set(TORCH, 7, 7, rgb(255, 210, 80));
        set(TORCH, 8, 7, rgb(255, 180, 40));
        set(TORCH, 7, 8, rgb(240, 130, 30));
        set(TORCH, 8, 8, rgb(220, 110, 20));

        // escada de mao: transparente com trilhos e degraus
        clear(LADDER);
        int lw = rgb(170, 125, 70), ld = rgb(115, 80, 42);
        for (int y = 0; y < 16; y++) {
            set(LADDER, 2, y, ld);
            set(LADDER, 3, y, lw);
            set(LADDER, 12, y, lw);
            set(LADDER, 13, y, ld);
        }
        for (int y = 1; y < 16; y += 4)
            for (int x = 4; x < 12; x++) {
                set(LADDER, x, y, lw);
                set(LADDER, x, y + 1, ld);
            }

        // bancada
        copy(PLANKS, TABLE_SIDE);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 3; y++) set(TABLE_SIDE, x, y, shade(rgb(150, 105, 60), 0.9f + rnd.nextFloat() * 0.15f));
        copy(TABLE_SIDE, TABLE_FRONT);
        for (int y = 5; y < 14; y++) {
            set(TABLE_FRONT, 3, y, rgb(90, 90, 98));
            set(TABLE_FRONT, 4, y, rgb(150, 150, 160));
            set(TABLE_FRONT, 11, y, rgb(110, 70, 38));
        }
        for (int x = 9; x < 14; x++) set(TABLE_FRONT, x, 5, rgb(150, 150, 160));
        noise(TABLE_TOP, rgb(170, 120, 70), 0.06f);
        for (int i = 0; i < 16; i++) {
            set(TABLE_TOP, i, 0, rgb(95, 62, 32));
            set(TABLE_TOP, i, 15, rgb(95, 62, 32));
            set(TABLE_TOP, 0, i, rgb(95, 62, 32));
            set(TABLE_TOP, 15, i, rgb(95, 62, 32));
            set(TABLE_TOP, 5, i, rgb(120, 80, 45));
            set(TABLE_TOP, 10, i, rgb(120, 80, 45));
            set(TABLE_TOP, i, 5, rgb(120, 80, 45));
            set(TABLE_TOP, i, 10, rgb(120, 80, 45));
        }

        // fornalha
        noise(FURNACE_SIDE, rgb(118, 120, 126), 0.08f);
        specks(FURNACE_SIDE, rgb(90, 92, 98), 8, 3);
        copy(FURNACE_SIDE, FURNACE_TOP);
        for (int i = 2; i < 14; i++) {
            set(FURNACE_TOP, i, 2, rgb(80, 80, 86));
            set(FURNACE_TOP, i, 13, rgb(80, 80, 86));
            set(FURNACE_TOP, 2, i, rgb(80, 80, 86));
            set(FURNACE_TOP, 13, i, rgb(80, 80, 86));
        }
        copy(FURNACE_SIDE, FURNACE_FRONT);
        for (int y = 8; y < 14; y++) for (int x = 3; x < 13; x++) set(FURNACE_FRONT, x, y, rgb(30, 28, 28));
        for (int x = 3; x < 13; x++) set(FURNACE_FRONT, x, 7, rgb(75, 75, 80));
        copy(FURNACE_FRONT, FURNACE_LIT);
        for (int y = 9; y < 14; y++)
            for (int x = 4; x < 12; x++)
                if (rnd.nextFloat() < 0.75f) set(FURNACE_LIT, x, y, y > 11 ? rgb(255, 200, 60) : rgb(255, 120, 30));

        // bau
        int cw = rgb(170, 115, 55), cd = rgb(100, 65, 30);
        noise(CHEST_SIDE, cw, 0.08f);
        for (int i = 0; i < 16; i++) {
            set(CHEST_SIDE, i, 0, cd);
            set(CHEST_SIDE, i, 15, cd);
            set(CHEST_SIDE, 0, i, cd);
            set(CHEST_SIDE, 15, i, cd);
            set(CHEST_SIDE, i, 5, cd);
        }
        copy(CHEST_SIDE, CHEST_FRONT);
        for (int y = 4; y < 8; y++) for (int x = 7; x < 9; x++) set(CHEST_FRONT, x, y, rgb(210, 210, 220));
        noise(CHEST_TOP, cw, 0.08f);
        for (int i = 0; i < 16; i++) {
            set(CHEST_TOP, i, 0, cd);
            set(CHEST_TOP, i, 15, cd);
            set(CHEST_TOP, 0, i, cd);
            set(CHEST_TOP, 15, i, cd);
        }

        // cama
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                int c = y < 5 ? rgb(240, 240, 245) : rgb(200, 45, 55);
                if (y == 5) c = rgb(150, 30, 40);
                set(BED_TOP, x, y, shade(c, 0.94f + rnd.nextFloat() * 0.08f));
            }
        copy(PLANKS, BED_SIDE);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                if (y >= 7 && y < 11) set(BED_SIDE, x, y, shade(rgb(200, 45, 55), 0.9f + rnd.nextFloat() * 0.1f));
                else if (y < 7) set(BED_SIDE, x, y, 0);

        // porta
        for (int t = 0; t < 2; t++) {
            int tile = t == 0 ? DOOR_BOTTOM : DOOR_TOP;
            for (int y = 0; y < 16; y++)
                for (int x = 0; x < 16; x++) {
                    int c = shade(rgb(180, 130, 75), 0.92f + rnd.nextFloat() * 0.12f);
                    if (x == 0 || x == 15 || y == 0 || y == 15 || x == 7) c = rgb(120, 82, 45);
                    set(tile, x, y, c);
                }
        }
        for (int y = 3; y < 12; y++)
            for (int x = 2; x < 14; x++)
                if (x != 7) set(DOOR_TOP, x, y, 0); // janela
        set(DOOR_BOTTOM, 12, 2, rgb(60, 60, 66));
        set(DOOR_BOTTOM, 12, 3, rgb(60, 60, 66));

        // terra arada
        noise(FARMLAND, rgb(105, 66, 38), 0.1f);
        for (int y = 1; y < 16; y += 4) for (int x = 0; x < 16; x++) set(FARMLAND, x, y, rgb(75, 46, 26));

        // capim, trigo, flores (pixels transparentes sao descartados)
        clear(TALL_GRASS);
        for (int i = 0; i < 9; i++) {
            float x0 = 1.5f + i * 1.6f, h = 6 + rnd.nextInt(8);
            line(TALL_GRASS, x0, 15, x0 + rnd.nextFloat() * 2 - 1, 15 - h, 0.5f, shade(rgb(90, 185, 70), 0.8f + rnd.nextFloat() * 0.35f));
        }
        for (int st = 0; st < 4; st++) {
            int tile = WHEAT0 + st;
            clear(tile);
            int h = 4 + st * 3;
            int stem = st == 3 ? rgb(200, 170, 70) : rgb(90, 170 - st * 15, 60);
            for (int i = 0; i < 5; i++) {
                float x0 = 2.5f + i * 2.7f;
                line(tile, x0, 15, x0, 15 - h, 0.5f, stem);
                if (st >= 2) {
                    int head = st == 3 ? rgb(230, 195, 80) : rgb(150, 185, 75);
                    for (int k = 0; k < 3; k++) set(tile, Math.round(x0), 15 - h + k, head);
                    set(tile, Math.round(x0) + 1, 16 - h, head);
                }
            }
        }
        flower(FLOWER_RED, rgb(230, 45, 50));
        flower(FLOWER_YELLOW, rgb(250, 215, 50));

        // parkour
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                boolean edge = x <= 1 || y <= 1 || x >= 14 || y >= 14;
                set(CHECKPOINT, x, y, edge ? rgb(30, 170, 120) : shade(rgb(90, 250, 190), 0.92f + rnd.nextFloat() * 0.1f));
                boolean ch = ((x / 4) + (y / 4)) % 2 == 0;
                set(GOAL, x, y, ch ? rgb(255, 215, 60) : rgb(255, 250, 235));
            }
        line(CHECKPOINT, 4, 8, 7, 11, 1, rgb(255, 255, 255));
        line(CHECKPOINT, 7, 11, 12, 4, 1, rgb(255, 255, 255));

        // rachaduras ao quebrar
        for (int st = 0; st < 4; st++) {
            int tile = BREAK0 + st;
            clear(tile);
            Random cr = new Random(77);
            int cracks = 2 + st * 2;
            for (int i = 0; i < cracks; i++) {
                float x = 8, y = 8, a = cr.nextFloat() * 6.283f;
                int len = 3 + st * 2 + cr.nextInt(3);
                for (int k = 0; k < len; k++) {
                    set(tile, Math.round(x), Math.round(y), 0xB0000000);
                    a += cr.nextFloat() - 0.5f;
                    x += (float) Math.cos(a);
                    y += (float) Math.sin(a);
                }
            }
        }

        // itens ----------------------------------------------------------
        int handle = rgb(140, 95, 50);
        clear(I_STICK);
        line(I_STICK, 3, 13, 12, 3, 1.5f, handle);
        outline(I_STICK, rgb(50, 32, 18));
        int[] mat = {rgb(196, 150, 90), rgb(150, 150, 158), rgb(225, 228, 235), rgb(90, 230, 225)};
        for (int t = 0; t < 4; t++) {
            int p = I_TOOLS + t; // picareta
            clear(p);
            line(p, 2, 14, 10, 5, 1.5f, handle);
            for (float s = -1f; s <= 1f; s += 0.05f) {
                float hx = 9.5f + s * 5.2f - s * s * 2.2f, hy = 5.5f + s * 5.2f + s * s * 2.2f;
                set(p, Math.round(hx), Math.round(hy - 1), mat[t]);
                set(p, Math.round(hx + 0.6f), Math.round(hy - 1.6f), mat[t]);
            }
            outline(p, rgb(40, 40, 45));

            int a = I_TOOLS + 4 + t; // machado
            clear(a);
            line(a, 3, 14, 11, 4, 1.5f, handle);
            for (int y = 0; y < LT; y++)
                for (int x = 0; x < LT; x++) {
                    float dx = x - 7f, dy = y - 4.5f;
                    if (dx * dx + dy * dy < 13f && (x + y) < 13) set(a, x, y, mat[t]);
                }
            outline(a, rgb(40, 40, 45));

            int sw = I_TOOLS + 8 + t; // espada
            clear(sw);
            line(sw, 5.5f, 10.5f, 13, 3, 1.5f, mat[t]);
            line(sw, 3, 8, 8, 13, 1f, rgb(90, 60, 35));
            line(sw, 2, 14, 5, 11, 1f, handle);
            outline(sw, rgb(40, 40, 45));

            int sh = I_TOOLS + 12 + t; // pa
            clear(sh);
            line(sh, 3, 13, 9, 7, 1.2f, handle);
            disc(sh, 11, 5, 3f, 3f, mat[t], 0.05f);
            outline(sh, rgb(40, 40, 45));
        }
        clear(I_HOE);
        line(I_HOE, 3, 14, 11, 4, 1.2f, handle);
        line(I_HOE, 8, 3, 13, 3, 1.2f, mat[1]);
        line(I_HOE, 13, 3, 13, 6, 1.2f, mat[1]);
        outline(I_HOE, rgb(40, 40, 45));

        clear(I_COAL);
        disc(I_COAL, 8, 8.5f, 5.5f, 4.5f, rgb(45, 45, 50), 0.25f);
        outline(I_COAL, rgb(15, 15, 15));
        bar(I_IRON_BAR, rgb(200, 202, 210), rgb(245, 245, 250), rgb(70, 70, 80));
        bar(I_GOLD_BAR, rgb(240, 195, 50), rgb(255, 240, 150), rgb(120, 85, 15));
        clear(I_DIAMOND);
        for (int y = 3; y < 14; y++)
            for (int x = 2; x < 14; x++) {
                float w = y < 6 ? 6 : 6 - (y - 6) * 0.8f;
                if (Math.abs(x + 0.5f - 8) <= w) set(I_DIAMOND, x, y, y < 6 ? rgb(170, 250, 245) : rgb(80, 220, 215));
            }
        outline(I_DIAMOND, rgb(20, 90, 95));
        clear(I_FLINT);
        disc(I_FLINT, 8, 9, 4.5f, 5.5f, rgb(60, 60, 66), 0.2f);
        outline(I_FLINT, rgb(20, 20, 24));
        clear(I_LEATHER);
        disc(I_LEATHER, 8, 8, 6, 5.5f, rgb(160, 95, 50), 0.08f);
        outline(I_LEATHER, rgb(70, 40, 20));
        clear(I_SEEDS);
        for (int i = 0; i < 7; i++) {
            int x = 4 + rnd.nextInt(8), y = 4 + rnd.nextInt(8);
            set(I_SEEDS, x, y, rgb(120, 175, 70));
            set(I_SEEDS, x + 1, y, rgb(90, 140, 50));
        }
        outline(I_SEEDS, rgb(40, 60, 20));
        clear(I_WHEAT);
        for (int i = 0; i < 4; i++) {
            float tx = 4.5f + i * 2.3f;
            line(I_WHEAT, 8, 15, tx, 6, 0.4f, rgb(190, 160, 60));
            disc(I_WHEAT, tx, 4.5f, 1.3f, 2.8f, rgb(235, 200, 85), 0.08f);
        }
        line(I_WHEAT, 5, 11, 11, 11, 0.5f, rgb(150, 110, 40));
        outline(I_WHEAT, rgb(110, 80, 20));
        clear(I_BREAD);
        disc(I_BREAD, 8, 9, 6.5f, 3.8f, rgb(200, 135, 60), 0.06f);
        line(I_BREAD, 5, 8, 6, 10, 0.5f, rgb(240, 200, 120));
        line(I_BREAD, 9, 8, 10, 10, 0.5f, rgb(240, 200, 120));
        outline(I_BREAD, rgb(90, 50, 20));
        clear(I_MEAT_RAW);
        disc(I_MEAT_RAW, 8, 8, 6, 4.2f, rgb(225, 85, 95), 0.08f);
        line(I_MEAT_RAW, 5, 7, 11, 9, 0.5f, rgb(250, 190, 190));
        outline(I_MEAT_RAW, rgb(110, 30, 35));
        clear(I_MEAT_COOKED);
        disc(I_MEAT_COOKED, 8, 8, 6, 4.2f, rgb(160, 92, 45), 0.1f);
        line(I_MEAT_COOKED, 5, 7, 11, 9, 0.5f, rgb(110, 60, 30));
        outline(I_MEAT_COOKED, rgb(70, 35, 15));
        apple(I_APPLE, rgb(225, 40, 50), rgb(255, 150, 150));
        apple(I_GOLDEN_APPLE, rgb(245, 200, 40), rgb(255, 250, 190));
        clear(I_BOW);
        for (float a = -1.2f; a <= 1.2f; a += 0.04f)
            set(I_BOW, Math.round(5 + (float) Math.cos(a) * 7), Math.round(8 + (float) Math.sin(a) * 6.5f), rgb(150, 100, 50));
        line(I_BOW, 7.5f, 1.5f, 7.5f, 14.5f, 0.2f, rgb(230, 230, 230));
        outline(I_BOW, rgb(60, 38, 18));
        clear(I_ARROW);
        line(I_ARROW, 3, 13, 12, 4, 0.6f, rgb(150, 110, 70));
        line(I_ARROW, 12, 4, 13, 3, 1f, rgb(90, 90, 96));
        line(I_ARROW, 2, 12, 4, 14, 0.6f, rgb(240, 240, 240));
        outline(I_ARROW, rgb(40, 40, 45));
        clear(I_DOOR);
        for (int y = 1; y < 15; y++)
            for (int x = 4; x < 12; x++) set(I_DOOR, x, y, (x == 4 || x == 11 || y == 1 || y == 14 || y == 8) ? rgb(120, 82, 45) : rgb(180, 130, 75));
        for (int y = 3; y < 7; y++) for (int x = 6; x < 10; x++) set(I_DOOR, x, y, rgb(150, 210, 240));
        outline(I_DOOR, rgb(60, 40, 20));
        clear(I_BED);
        for (int y = 6; y < 12; y++)
            for (int x = 1; x < 15; x++) set(I_BED, x, y, y < 9 ? (x < 5 ? rgb(240, 240, 245) : rgb(200, 45, 55)) : rgb(170, 120, 70));
        set(I_BED, 1, 12, rgb(120, 80, 45));
        set(I_BED, 14, 12, rgb(120, 80, 45));
        outline(I_BED, rgb(60, 30, 25));

        // armaduras: 3 materiais x 4 pecas
        int[] am = {rgb(165, 100, 55), rgb(205, 208, 215), rgb(90, 230, 225)};
        for (int m = 0; m < 3; m++) {
            for (int p = 0; p < 4; p++) {
                int tile = I_ARMOR + m * 4 + p;
                clear(tile);
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++) {
                        boolean in;
                        if (p == 0) in = y >= 3 && y <= 10 && x >= 3 && x <= 12 && !(y >= 7 && x >= 5 && x <= 10);
                        else if (p == 1) in = y >= 2 && y <= 14 && x >= 2 && x <= 13 && !(y <= 4 && x >= 6 && x <= 9) && !(y >= 6 && (x <= 3 || x >= 12));
                        else if (p == 2) in = y >= 2 && y <= 14 && x >= 3 && x <= 12 && !(y >= 6 && x >= 7 && x <= 8);
                        else in = y >= 7 && y <= 13 && ((x >= 2 && x <= 6) || (x >= 9 && x <= 13)) && !(y <= 9 && (x == 2 || x == 13));
                        if (in) set(tile, x, y, shade(am[m], 0.9f + rnd.nextFloat() * 0.15f));
                    }
                outline(tile, shade(am[m], 0.4f));
            }
        }
        // icone de armadura do HUD
        clear(ARMOR_ICON);
        for (int y = 2; y <= 14; y++)
            for (int x = 2; x <= 13; x++)
                if (!(y <= 4 && x >= 6 && x <= 9) && !(y >= 6 && (x <= 3 || x >= 12))) set(ARMOR_ICON, x, y, rgb(205, 208, 215));
        outline(ARMOR_ICON, rgb(40, 40, 45));

        // criaturas ------------------------------------------------------
        int fur = rgb(160, 112, 70);
        noise(CAPY_FUR, fur, 0.12f);
        copy(CAPY_FUR, CAPY_FACE);
        for (int x = 3; x <= 12; x++) for (int y = 9; y <= 14; y++) set(CAPY_FACE, x, y, shade(fur, 0.75f));
        set(CAPY_FACE, 4, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 5, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 10, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 11, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 6, 11, rgb(40, 25, 15));
        set(CAPY_FACE, 9, 11, rgb(40, 25, 15));

        noise(SHADOW_BODY, rgb(58, 34, 92), 0.2f);
        specks(SHADOW_BODY, rgb(25, 12, 45), 10, 3);
        copy(SHADOW_BODY, SHADOW_FACE);
        for (int x = 3; x <= 5; x++) for (int y = 5; y <= 7; y++) set(SHADOW_FACE, x, y, rgb(80, 255, 230));
        for (int x = 10; x <= 12; x++) for (int y = 5; y <= 7; y++) set(SHADOW_FACE, x, y, rgb(80, 255, 230));
        for (int x = 5; x <= 10; x++) set(SHADOW_FACE, x, 11, rgb(15, 5, 25));

        // jogadores (tela dividida) ---------------------------------------
        int skin = rgb(214, 160, 120), hair = rgb(70, 45, 25);
        noise(SKIN, skin, 0.05f);
        copy(SKIN, FACE);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 4; y++) set(FACE, x, y, shade(hair, 0.9f + (x * 7 + y * 3) % 5 * 0.04f));
        for (int y = 4; y < 7; y++) { set(FACE, 0, y, hair); set(FACE, 15, y, hair); }
        for (int x = 3; x <= 5; x++) for (int y = 7; y <= 8; y++) set(FACE, x, y, x == 3 ? rgb(255, 255, 255) : rgb(40, 60, 140));
        for (int x = 10; x <= 12; x++) for (int y = 7; y <= 8; y++) set(FACE, x, y, x == 12 ? rgb(255, 255, 255) : rgb(40, 60, 140));
        for (int x = 6; x <= 9; x++) set(FACE, x, 12, rgb(150, 80, 70));
        noise(SHIRT1, rgb(40, 160, 200), 0.08f);
        noise(SHIRT2, rgb(240, 138, 36), 0.08f);
        noise(PANTS, rgb(45, 55, 110), 0.1f);

        // 2.5: criaturas novas ------------------------------------------
        // Arqueiro Sombrio: capa com capuz cor de musgo escuro, rosto na sombra com olhos acesos
        int cloak = rgb(52, 70, 58);
        noise(ARCHER_BODY, cloak, 0.1f);
        for (int y = 0; y < 16; y++) {
            set(ARCHER_BODY, 7, y, shade(cloak, 0.7f));
            if (y % 5 == 2) for (int x = 2; x <= 13; x++) set(ARCHER_BODY, x, y, shade(cloak, 0.82f));
        }
        for (int x = 0; x < 16; x++) set(ARCHER_BODY, x, 15, rgb(150, 120, 60));
        noise(ARCHER_FACE, cloak, 0.08f);
        for (int x = 3; x <= 12; x++) for (int y = 4; y <= 13; y++) set(ARCHER_FACE, x, y, rgb(14, 12, 18));
        for (int x = 4; x <= 6; x++) set(ARCHER_FACE, x, 8, rgb(255, 150, 40));
        for (int x = 9; x <= 11; x++) set(ARCHER_FACE, x, 8, rgb(255, 150, 40));
        set(ARCHER_FACE, 5, 7, rgb(255, 210, 120));
        set(ARCHER_FACE, 10, 7, rgb(255, 210, 120));
        // Estourao: cabaca laranja com gomos e rosto entalhado
        int gourd = rgb(226, 120, 36);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                float f = 0.92f + rnd.nextFloat() * 0.1f;
                if (x % 5 == 0) f *= 0.72f;
                set(BOOMER_BODY, x, y, shade(gourd, f));
            }
        copy(BOOMER_BODY, BOOMER_FACE);
        int glow = rgb(255, 236, 90);
        for (int k = 0; k < 3; k++) {
            for (int x = 3 + k; x <= 5 - k + 2; x++) set(BOOMER_FACE, x, 5 + k, glow);
            for (int x = 9 + k; x <= 11 - k + 2; x++) set(BOOMER_FACE, x, 5 + k, glow);
        }
        for (int x = 3; x <= 12; x++) set(BOOMER_FACE, x, 11, glow);
        for (int x = 4; x <= 11; x += 2) set(BOOMER_FACE, x, 12, glow);
        for (int x = 5; x <= 11; x += 2) set(BOOMER_FACE, x, 10, glow);
        noise(CHICKEN_BODY, rgb(245, 245, 240), 0.05f);
        copy(CHICKEN_BODY, CHICKEN_FACE);
        set(CHICKEN_FACE, 4, 5, rgb(15, 15, 15));
        set(CHICKEN_FACE, 11, 5, rgb(15, 15, 15));
        for (int x = 6; x <= 9; x++) for (int y = 7; y <= 9; y++) set(CHICKEN_FACE, x, y, rgb(240, 170, 40));
        for (int x = 7; x <= 8; x++) for (int y = 10; y <= 12; y++) set(CHICKEN_FACE, x, y, rgb(210, 40, 40));

        // 2.5: biomas ------------------------------------------------------
        noise(CACTUS_SIDE, rgb(70, 140, 55), 0.08f);
        for (int y = 0; y < 16; y++) {
            set(CACTUS_SIDE, 0, y, rgb(45, 100, 35));
            set(CACTUS_SIDE, 15, y, rgb(45, 100, 35));
            if (y % 4 == 1) { set(CACTUS_SIDE, 4, y, rgb(230, 230, 190)); set(CACTUS_SIDE, 11, y + 2 > 15 ? y : y + 2, rgb(230, 230, 190)); }
            set(CACTUS_SIDE, 7, y, rgb(60, 125, 48));
        }
        noise(CACTUS_TOP, rgb(80, 155, 62), 0.08f);
        disc(CACTUS_TOP, 7.5f, 7.5f, 2.5f, 2.5f, rgb(110, 185, 80), 0.05f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            set(ICE, x, y, shade(rgb(150, 195, 240), 0.93f + rnd.nextFloat() * 0.1f));
        line(ICE, 2, 12, 8, 6, 0.4f, rgb(210, 235, 255));
        line(ICE, 9, 14, 14, 9, 0.4f, rgb(210, 235, 255));
        noise(SWAMP_TOP, rgb(80, 110, 50), 0.14f);
        copy(DIRT, SWAMP_SIDE);
        for (int x = 0; x < 16; x++) {
            int d = 3 + (x * 7) % 3;
            for (int y = 0; y < d; y++) set(SWAMP_SIDE, x, y, shade(rgb(80, 110, 50), 0.9f + rnd.nextFloat() * 0.15f));
        }
        clear(DEAD_BUSH);
        int bush = rgb(140, 100, 55);
        line(DEAD_BUSH, 8, 15, 8, 8, 0.5f, bush);
        line(DEAD_BUSH, 8, 10, 4, 5, 0.4f, bush);
        line(DEAD_BUSH, 8, 9, 12, 4, 0.4f, bush);
        line(DEAD_BUSH, 6, 8, 3, 9, 0.3f, bush);
        line(DEAD_BUSH, 10, 7, 13, 8, 0.3f, bush);
        copy(DIRT, SNOW_SIDE);
        for (int x = 0; x < 16; x++) {
            int d = 3 + (x * 5) % 3;
            for (int y = 0; y < d; y++) set(SNOW_SIDE, x, y, shade(rgb(240, 245, 250), 0.95f + rnd.nextFloat() * 0.05f));
        }
        clear(RAIN);
        for (int i = 0; i < 6; i++) {
            int x = 1 + i * 3 % 15, y = (i * 7) % 10;
            line(RAIN, x, y, x, y + 5, 0.3f, 0xB0B4C8FF);
        }
        clear(SNOWFLAKE);
        for (int i = 0; i < 7; i++) {
            int x = (i * 5 + 2) % 15, y = (i * 9 + 1) % 15;
            set(SNOWFLAKE, x, y, 0xF0FFFFFF);
            set(SNOWFLAKE, x + 1, y, 0xC0FFFFFF);
        }
        copy(COBBLE, MOSSY);
        specks(MOSSY, rgb(70, 120, 50), 18, 2);
        clear(XP_ORB);
        disc(XP_ORB, 7.5f, 7.5f, 5f, 5f, rgb(170, 240, 60), 0.1f);
        disc(XP_ORB, 6.5f, 6.5f, 2f, 2f, rgb(240, 255, 170), 0.05f);
        outline(XP_ORB, rgb(60, 110, 20));

        // 2.5: itens ---------------------------------------------------------
        clear(I_FEATHER);
        line(I_FEATHER, 4, 13, 12, 3, 0.4f, rgb(200, 200, 190));
        for (int i = 0; i < 7; i++) {
            float t = 4 + i * 1.1f;
            line(I_FEATHER, t + 1, 13 - i * 1.4f - 1, t + 3.5f, 13 - i * 1.4f - 3, 0.5f, rgb(250, 250, 245));
            line(I_FEATHER, t - 1, 13 - i * 1.4f - 2, t + 0.5f, 13 - i * 1.4f - 4.5f, 0.5f, rgb(235, 235, 230));
        }
        outline(I_FEATHER, rgb(90, 90, 85));
        clear(I_ROD);
        line(I_ROD, 3, 14, 13, 2, 0.6f, rgb(120, 80, 40));
        line(I_ROD, 13, 2, 13, 11, 0.25f, rgb(220, 220, 220));
        set(I_ROD, 13, 12, rgb(200, 40, 40));
        outline(I_ROD, rgb(40, 30, 20));
        int[] fish = {rgb(120, 150, 175), rgb(200, 140, 80)};
        int[] fishT = {I_FISH_RAW, I_FISH_COOKED};
        for (int k = 0; k < 2; k++) {
            int t = fishT[k];
            clear(t);
            disc(t, 7, 8, 5f, 3f, fish[k], 0.08f);
            for (int y = 5; y <= 11; y++) for (int x = 12; x <= 14; x++) if (Math.abs(y - 8) <= x - 11) set(t, x, y, shade(fish[k], 0.85f));
            set(t, 4, 7, rgb(20, 20, 20));
            outline(t, shade(fish[k], 0.4f));
        }

        // interface ------------------------------------------------------
        heart(HEART_FULL, rgb(235, 40, 50), 16);
        heart(HEART_HALF, rgb(235, 40, 50), 8);
        heart(HEART_EMPTY, rgb(235, 40, 50), 0);
        drumstick(FOOD_FULL, 16);
        drumstick(FOOD_HALF, 8);
        drumstick(FOOD_EMPTY, 0);

        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) set(WHITE, x, y, 0xFFFFFFFF);
    }

    private void metalBlock(int tile, int c) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(tile, x, y, edge ? shade(c, 0.7f) : shade(c, 0.95f + rnd.nextFloat() * 0.1f));
            }
        line(tile, 3, 5, 5, 3, 0.5f, shade(c, 1.25f));
        line(tile, 3, 9, 9, 3, 0.5f, shade(c, 1.2f));
    }

    private void flower(int tile, int c) {
        clear(tile);
        line(tile, 8, 15, 8, 7, 0.5f, rgb(60, 150, 50));
        set(tile, 7, 11, rgb(80, 175, 60));
        set(tile, 9, 12, rgb(80, 175, 60));
        disc(tile, 8, 5.5f, 3f, 3f, c, 0.08f);
        set(tile, 8, 5, rgb(255, 240, 160));
    }

    private void bar(int tile, int body, int top, int edge) {
        clear(tile);
        for (int y = 6; y <= 11; y++)
            for (int x = 2 + (11 - y) / 2; x <= 13 - (11 - y) / 2; x++) set(tile, x, y, y == 6 ? top : body);
        outline(tile, edge);
    }

    private void apple(int tile, int c, int hi) {
        clear(tile);
        disc(tile, 8, 9.5f, 5.2f, 5f, c, 0.08f);
        set(tile, 6, 7, hi);
        line(tile, 8, 4, 8.5f, 2, 0.5f, rgb(110, 70, 30));
        set(tile, 9, 3, rgb(70, 180, 60));
        set(tile, 10, 3, rgb(70, 180, 60));
        outline(tile, shade(c, 0.4f));
    }

    private void clear(int tile) {
        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) set(tile, x, y, 0);
    }

    private void colorBlock(int tile, int c) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(tile, x, y, edge ? shade(c, 0.78f) : shade(c, 0.96f + rnd.nextFloat() * 0.08f));
            }
        for (int i = 1; i < 5; i++) set(tile, i, 1, shade(c, 1.15f));
        set(tile, 1, 2, shade(c, 1.15f));
    }

    private void heart(int tile, int c, int fillCols) {
        clear(tile);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float fx = x + 0.5f, fy = y + 0.5f;
                boolean in = (sq(fx - 5) + sq(fy - 6) <= 10) || (sq(fx - 11) + sq(fy - 6) <= 10)
                        || (fy >= 6 && fy <= 14 && Math.abs(fx - 8) <= (14 - fy) * 0.95f);
                if (!in) continue;
                set(tile, x, y, x < fillCols ? c : rgb(70, 30, 34));
            }
        if (fillCols > 4) set(tile, 4, 5, rgb(255, 170, 170));
        outline(tile, rgb(25, 10, 12));
    }

    private void drumstick(int tile, int fillCols) {
        clear(tile);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float dx = x + 0.5f - 9.5f, dy = y + 0.5f - 6.5f;
                boolean meat = dx * dx + dy * dy <= 22;
                boolean bone = Math.abs((x - y) - (-1)) <= 1 && x >= 2 && x <= 7 && y >= 7 && y <= 13;
                if (meat) set(tile, x, y, x < fillCols ? rgb(185, 105, 50) : rgb(60, 45, 35));
                else if (bone) set(tile, x, y, x < fillCols ? rgb(240, 235, 220) : rgb(80, 78, 74));
            }
        outline(tile, rgb(30, 18, 10));
    }

    private static float sq(float v) { return v * v; }

    /** Converte o atlas ARGB para RGBA em bytes (para upload OpenGL). */
    public static int[][] mipmaps(int[] atlas) { return TexHi.mipmaps(atlas); }

    public static byte[] toRgba(int[] argb) {
        byte[] out = new byte[argb.length * 4];
        for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            out[i * 4] = (byte) (c >> 16);
            out[i * 4 + 1] = (byte) (c >> 8);
            out[i * 4 + 2] = (byte) c;
            out[i * 4 + 3] = (byte) (c >>> 24);
        }
        return out;
    }

    private Tex() {}
}
