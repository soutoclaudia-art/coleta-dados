package br.terra.core;

import java.util.Random;

/** Atlas de texturas 256x256 (16x16 blocos de 16px) gerado proceduralmente. */
public final class Tex {
    public static final int SIZE = 256, TILE = 16, PER_ROW = 16;

    public static final int GRASS_TOP = 0, GRASS_SIDE = 1, DIRT = 2, STONE = 3, COBBLE = 4, SAND = 5,
            GRAVEL = 6, LOG_SIDE = 7, LOG_TOP = 8, LEAVES = 9, PLANKS = 10, GLASS = 11, WATER = 12,
            COAL_ORE = 13, IRON_ORE = 14, BEDROCK = 15, BRICK = 16, SNOW = 17, STONE_BRICK = 18,
            C_RED = 19, C_BLUE = 20, C_YELLOW = 21, C_WHITE = 22, C_BLACK = 23, C_GREEN = 24, LAMP = 25;
    public static final int I_STICK = 32, I_PICK = 33, I_AXE = 36, I_SWORD = 39, I_COAL = 42, I_IRON_BAR = 43,
            I_MEAT_RAW = 44, I_MEAT_COOKED = 45, I_APPLE = 46;
    public static final int CAPY_FUR = 48, CAPY_FACE = 49, SHADOW_BODY = 50, SHADOW_FACE = 51;
    public static final int HEART_FULL = 56, HEART_HALF = 57, HEART_EMPTY = 58, FOOD_FULL = 59, FOOD_HALF = 60,
            FOOD_EMPTY = 61, WHITE = 63;

    private final int[] px = new int[SIZE * SIZE];
    private final Random rnd = new Random(1234);

    public static int[] build() {
        Tex t = new Tex();
        t.generate();
        return t.px;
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
        if (x < 0 || y < 0 || x >= TILE || y >= TILE) return;
        int tx = (tile % PER_ROW) * TILE, ty = (tile / PER_ROW) * TILE;
        px[(ty + y) * SIZE + tx + x] = c;
    }

    private int get(int tile, int x, int y) {
        int tx = (tile % PER_ROW) * TILE, ty = (tile / PER_ROW) * TILE;
        return px[(ty + y) * SIZE + tx + x];
    }

    private void noise(int tile, int base, float var) {
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++)
                set(tile, x, y, shade(base, 1f - var + rnd.nextFloat() * var * 2));
    }

    private void copy(int from, int to) {
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) set(to, x, y, get(from, x, y));
    }

    private void specks(int tile, int color, int count, int size) {
        for (int i = 0; i < count; i++) {
            int cx = rnd.nextInt(TILE), cy = rnd.nextInt(TILE);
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
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
                float dx = (x + 0.5f - cx) / rx, dy = (y + 0.5f - cy) / ry;
                if (dx * dx + dy * dy <= 1f) set(tile, x, y, shade(c, 1f - var + rnd.nextFloat() * var * 2));
            }
    }

    /** Contorno escuro em volta dos pixels opacos (estilo icone). */
    private void outline(int tile, int c) {
        boolean[] op = new boolean[TILE * TILE];
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) op[y * TILE + x] = (get(tile, x, y) >>> 24) != 0;
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
                if (op[y * TILE + x]) continue;
                boolean n = (x > 0 && op[y * TILE + x - 1]) || (x < 15 && op[y * TILE + x + 1])
                        || (y > 0 && op[(y - 1) * TILE + x]) || (y < 15 && op[(y + 1) * TILE + x]);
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
        for (int x = 0; x < TILE; x++) {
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
        for (int x = 0; x < TILE; x += 3 + rnd.nextInt(2))
            for (int y = 0; y < TILE; y++)
                if (rnd.nextFloat() < 0.85f) set(LOG_SIDE, x, y, shade(bark, 0.7f));

        int wood = rgb(214, 170, 100);
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
                float dx = x - 7.5f, dy = y - 7.5f;
                float d = Math.max(Math.abs(dx), Math.abs(dy));
                int c = d > 6.5f ? bark : (((int) d) % 2 == 0 ? wood : shade(wood, 0.85f));
                set(LOG_TOP, x, y, shade(c, 0.95f + rnd.nextFloat() * 0.1f));
            }

        noise(LEAVES, rgb(58, 160, 62), 0.16f);
        specks(LEAVES, rgb(40, 120, 45), 14, 3);
        specks(LEAVES, rgb(110, 205, 95), 8, 1);

        int plank = rgb(205, 160, 96);
        for (int y = 0; y < TILE; y++) {
            int row = y / 4;
            for (int x = 0; x < TILE; x++) {
                int c = shade(plank, 0.93f + rnd.nextFloat() * 0.12f);
                if (y % 4 == 3) c = shade(plank, 0.62f);
                if ((x + row * 5) % 16 == 0 && y % 4 != 3) c = shade(plank, 0.7f);
                set(PLANKS, x, y, c);
            }
        }

        // vidro: moldura opaca, centro transparente (descartado no shader)
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(GLASS, x, y, edge ? rgb(200, 235, 250) : 0);
            }
        line(GLASS, 3, 6, 6, 3, 1, rgb(235, 250, 255));
        line(GLASS, 4, 9, 9, 4, 1, rgb(235, 250, 255));

        noise(WATER, rgb(50, 120, 230), 0.08f);
        for (int i = 0; i < 6; i++) {
            int y = rnd.nextInt(TILE), x = rnd.nextInt(10);
            for (int k = 0; k < 5; k++) set(WATER, x + k, y, rgb(110, 175, 250));
        }

        copy(STONE, COAL_ORE);
        specks(COAL_ORE, rgb(35, 35, 40), 6, 5);
        copy(STONE, IRON_ORE);
        specks(IRON_ORE, rgb(225, 170, 125), 6, 5);

        noise(BEDROCK, rgb(55, 55, 60), 0.25f);
        specks(BEDROCK, rgb(20, 20, 22), 10, 4);

        int brick = rgb(196, 78, 60), mortar = rgb(205, 200, 190);
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
                int row = y / 4;
                boolean m = y % 4 == 3 || (x + (row % 2) * 4) % 8 == 7;
                set(BRICK, x, y, m ? mortar : shade(brick, 0.9f + rnd.nextFloat() * 0.18f));
            }

        noise(SNOW, rgb(244, 250, 255), 0.04f);
        specks(SNOW, rgb(215, 232, 248), 8, 2);

        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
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

        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
                boolean frame = x <= 1 || y <= 1 || x >= 14 || y >= 14;
                float d = (float) Math.sqrt((x - 7.5f) * (x - 7.5f) + (y - 7.5f) * (y - 7.5f));
                int glow = rgb(255, (int) (245 - d * 9), (int) (170 - d * 16));
                set(LAMP, x, y, frame ? rgb(90, 62, 40) : glow);
            }

        // itens ----------------------------------------------------------
        int handle = rgb(140, 95, 50);
        int[] mat = {rgb(196, 150, 90), rgb(150, 150, 158), rgb(225, 228, 235)};
        clear(I_STICK);
        line(I_STICK, 3, 13, 12, 3, 1.5f, handle);
        outline(I_STICK, rgb(50, 32, 18));
        for (int t = 0; t < 3; t++) {
            int p = I_PICK + t;
            clear(p);
            line(p, 2, 14, 10, 5, 1.5f, handle);
            for (float s = -1f; s <= 1f; s += 0.05f) {
                float hx = 9.5f + s * 5.2f, hy = 5.5f + s * 5.2f;
                hx -= s * s * 2.2f;
                hy += s * s * 2.2f;
                hx -= 0; // curva para tras
                set(p, Math.round(hx), Math.round(hy - 1), mat[t]);
                set(p, Math.round(hx + 0.6f), Math.round(hy - 1.6f), mat[t]);
            }
            outline(p, rgb(40, 40, 45));

            int a = I_AXE + t;
            clear(a);
            line(a, 3, 14, 11, 4, 1.5f, handle);
            for (int y = 0; y < TILE; y++)
                for (int x = 0; x < TILE; x++) {
                    float dx = x - 7f, dy = y - 4.5f;
                    if (dx * dx + dy * dy < 13f && (x + y) < 13) set(a, x, y, mat[t]);
                }
            outline(a, rgb(40, 40, 45));

            int sw = I_SWORD + t;
            clear(sw);
            line(sw, 5.5f, 10.5f, 13, 3, 1.5f, mat[t]);
            line(sw, 3, 8, 8, 13, 1f, rgb(90, 60, 35));
            line(sw, 2, 14, 5, 11, 1f, handle);
            outline(sw, rgb(40, 40, 45));
        }
        clear(I_COAL);
        disc(I_COAL, 8, 8.5f, 5.5f, 4.5f, rgb(45, 45, 50), 0.25f);
        outline(I_COAL, rgb(15, 15, 15));
        clear(I_IRON_BAR);
        for (int y = 6; y <= 11; y++)
            for (int x = 2 + (11 - y) / 2; x <= 13 - (11 - y) / 2; x++)
                set(I_IRON_BAR, x, y, y == 6 ? rgb(245, 245, 250) : rgb(200, 202, 210));
        outline(I_IRON_BAR, rgb(70, 70, 80));
        clear(I_MEAT_RAW);
        disc(I_MEAT_RAW, 8, 8, 6, 4.2f, rgb(225, 85, 95), 0.08f);
        line(I_MEAT_RAW, 5, 7, 11, 9, 0.5f, rgb(250, 190, 190));
        outline(I_MEAT_RAW, rgb(110, 30, 35));
        clear(I_MEAT_COOKED);
        disc(I_MEAT_COOKED, 8, 8, 6, 4.2f, rgb(160, 92, 45), 0.1f);
        line(I_MEAT_COOKED, 5, 7, 11, 9, 0.5f, rgb(110, 60, 30));
        outline(I_MEAT_COOKED, rgb(70, 35, 15));
        clear(I_APPLE);
        disc(I_APPLE, 8, 9.5f, 5.2f, 5f, rgb(225, 40, 50), 0.08f);
        set(I_APPLE, 6, 7, rgb(255, 150, 150));
        line(I_APPLE, 8, 4, 8.5f, 2, 0.5f, rgb(110, 70, 30));
        set(I_APPLE, 9, 3, rgb(70, 180, 60));
        set(I_APPLE, 10, 3, rgb(70, 180, 60));
        outline(I_APPLE, rgb(90, 15, 20));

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

        // interface ------------------------------------------------------
        heart(HEART_FULL, rgb(235, 40, 50), 16);
        heart(HEART_HALF, rgb(235, 40, 50), 8);
        heart(HEART_EMPTY, rgb(235, 40, 50), 0);
        drumstick(FOOD_FULL, 16);
        drumstick(FOOD_HALF, 8);
        drumstick(FOOD_EMPTY, 0);

        for (int y = 0; y < TILE; y++) for (int x = 0; x < TILE; x++) set(WHITE, x, y, 0xFFFFFFFF);
    }

    private void clear(int tile) {
        for (int y = 0; y < TILE; y++) for (int x = 0; x < TILE; x++) set(tile, x, y, 0);
    }

    private void colorBlock(int tile, int c) {
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(tile, x, y, edge ? shade(c, 0.78f) : shade(c, 0.96f + rnd.nextFloat() * 0.08f));
            }
        for (int i = 1; i < 5; i++) set(tile, i, 1, shade(c, 1.15f));
        set(tile, 1, 2, shade(c, 1.15f));
    }

    private void heart(int tile, int c, int fillCols) {
        clear(tile);
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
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
        for (int y = 0; y < TILE; y++)
            for (int x = 0; x < TILE; x++) {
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
