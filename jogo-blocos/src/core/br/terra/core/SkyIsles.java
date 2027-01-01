package br.terra.core;

/** 4.5: arquipelago do ceu: tres ilhas grandes ligadas por pontes, com o farol no meio. */
final class SkyIsles {
    private SkyIsles() {}

    static final String NAME = "Arquipélago do Céu";
    static final int Y = Lands.ISLE_Y, R0 = 17, R1 = 11, FAR = 37, REACH = 50;

    /** Centros: {x, z, raio} da ilha do farol, do jardim de cristal e da casa. */
    static int[][] isles(int[] s) {
        int a = s[2] - 1; // 0..3: para que lado ficam as outras duas
        int[][] d = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        int[] p = d[a], q = d[(a + 1) & 3];
        return new int[][]{{s[0], s[1], R0}, {s[0] + p[0] * FAR, s[1] + p[1] * FAR, R1}, {s[0] + q[0] * FAR, s[1] + q[1] * FAR, R1}};
    }

    private static double edge(int[] i, double dx, double dz) { return i[2] + Math.sin(Math.atan2(dz, dx) * 3 + i[0]) * 1.3; }

    static void build(Chunk c, long seed, int[] s) {
        int[][] is = isles(s);
        int X = c.cx * 16, Z = c.cz * 16;
        for (int lz = 0; lz < 16; lz++) for (int lx = 0; lx < 16; lx++) {
            int x = X + lx, z = Z + lz, in = -1;
            double d = 0, r = 0;
            for (int i = 0; i < 3; i++) {
                double dx = x - is[i][0], dz = z - is[i][1], q = Math.sqrt(dx * dx + dz * dz), e = edge(is[i], dx, dz);
                if (q < e) { in = i; d = q; r = e; }
                else if (q < e + 2 && Noise.hash2(seed ^ 0x25E4L, x >> 1, z >> 1) < 0.5) c.set(lx, Y - 2, lz, Blocks.CLOUD);
            }
            if (in >= 0) {
                int deep = (int) Math.min(11, (r - d) * 0.9 + 1 + Noise.hash2(seed ^ 0x25E1L, x >> 1, z >> 1) * 2);
                for (int y = Y - deep; y <= Y; y++)
                    c.set(lx, y, lz, y == Y ? Blocks.GRASS : y >= Y - 2 ? Blocks.DIRT : Noise.hash3(seed ^ 0x25E2L, x, y, z) < 0.05 ? (in == 1 ? Blocks.CRYSTAL_V : Blocks.CRYSTAL_B) : Blocks.STONE);
                double f = Noise.hash2(seed ^ 0x25E3L, x, z);
                if (d > 6 && f < 0.24) c.set(lx, Y + 1, lz, f < 0.06 ? Blocks.DAISY : f < 0.1 ? Blocks.FLOWER_BLUE : f < 0.13 ? Blocks.FLOWER_YELLOW : Blocks.TALL_GRASS);
            }
        }
        // pontes: tabuas com cerca e luz, da ilha do farol para as outras
        for (int i = 1; i < 3; i++) {
            int dx = Integer.signum(is[i][0] - is[0][0]), dz = Integer.signum(is[i][1] - is[0][1]);
            for (int t = R0 - 3; t <= FAR - R1 + 3; t++) for (int w = -2; w <= 2; w++) {
                int x = is[0][0] + dx * t + dz * w, z = is[0][1] + dz * t + dx * w;
                if (x >> 4 != c.cx || z >> 4 != c.cz) continue;
                int lx = x - X, lz = z - Z;
                boolean land = c.get(lx, Y, lz) == Blocks.GRASS;
                c.set(lx, Y, lz, Blocks.PLANKS);
                c.set(lx, Y + 1, lz, Blocks.AIR);
                if (land || Math.abs(w) < 2) continue;
                c.set(lx, Y + 1, lz, Blocks.FENCE);
                if (t % 5 == 0) c.set(lx, Y + 2, lz, Blocks.TORCH);
            }
        }
        // farol: praca de pedra, quatro colunas e a luz no alto de tres degraus
        for (int dz = -5; dz <= 5; dz++) for (int dx = -5; dx <= 5; dx++) {
            int m = Math.max(Math.abs(dx), Math.abs(dz));
            put(c, s[0] + dx, Y, s[1] + dz, m == 5 ? Blocks.STONE_BRICK : (dx + dz & 1) == 0 ? Blocks.SANDSTONE : Blocks.STONE_BRICK);
            put(c, s[0] + dx, Y + 1, s[1] + dz, m <= 1 ? Blocks.STONE_BRICK : Blocks.AIR);
            if (Math.abs(dx) == 4 && Math.abs(dz) == 4) for (int y = 1; y <= 4; y++) put(c, s[0] + dx, Y + y, s[1] + dz, y == 4 ? Blocks.LAMP : Blocks.STONE_BRICK);
        }
        put(c, s[0], Y + 2, s[1], Blocks.SKY_LIGHT);
        int[][] trees = {{10, 9}, {-11, 8}, {9, -10}, {-9, -11}};
        for (int[] t : trees) tree(c, s[0] + t[0], s[1] + t[1]);
        // jardim de cristal
        int ax = is[1][0], az = is[1][1];
        for (int k = 0; k < 8; k++) {
            int x = ax + (int) Math.round(Math.cos((k + 0.5) * Math.PI / 4) * 5), z = az + (int) Math.round(Math.sin((k + 0.5) * Math.PI / 4) * 5);
            for (int y = 1; y <= 1 + k % 3; y++) put(c, x, Y + y, z, (k & 1) == 0 ? Blocks.CRYSTAL_V : Blocks.CRYSTAL_B);
        }
        put(c, ax, Y + 1, az, Blocks.CHEST, WorldGen.LOOT_META);
        // casinha
        int hx = is[2][0], hz = is[2][1];
        for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) {
            int m = Math.max(Math.abs(dx), Math.abs(dz));
            put(c, hx + dx, Y, hz + dz, Blocks.PLANKS);
            for (int y = 1; y <= 4; y++) {
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3, door = dx == 0 && Math.abs(dz) == 3 && y <= 2 || dz == 0 && Math.abs(dx) == 3 && y <= 2;
                boolean window = y == 2 && !door && (Math.abs(dx) == 2 || Math.abs(dz) == 2);
                put(c, hx + dx, Y + y, hz + dz, m < 3 || door ? y == 4 ? Blocks.PLANKS : Blocks.AIR : y == 4 ? Blocks.BIRCH_LOG : corner ? Blocks.BIRCH_LOG : window ? Blocks.GLASS : Blocks.PLANKS);
            }
            if (m < 3) put(c, hx + dx, Y + 5, hz + dz, Blocks.PLANKS);
        }
        put(c, hx - 2, Y + 1, hz - 2, Blocks.CHEST, WorldGen.LOOT_META);
        put(c, hx + 2, Y + 1, hz + 2, Blocks.LAMP);
        put(c, hx + 2, Y + 1, hz - 2, Blocks.BOOKSHELF);
        tree(c, hx + 6, hz + 6);
    }

    private static void tree(Chunk c, int x, int z) {
        for (int y = 3; y <= 6; y++) for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++)
            if (Math.abs(dx) + Math.abs(dz) <= (y >= 5 ? 1 : 3)) put(c, x + dx, Y + y, z + dz, Blocks.LEAVES);
        for (int y = 1; y <= 4; y++) put(c, x, Y + y, z, Blocks.BIRCH_LOG);
    }

    private static void put(Chunk c, int x, int y, int z, int b) { put(c, x, y, z, b, 0); }

    private static void put(Chunk c, int x, int y, int z, int b, int m) {
        if (x >> 4 == c.cx && z >> 4 == c.cz && y < Chunk.H) c.set(x & 15, y, z & 15, b, m);
    }
}
