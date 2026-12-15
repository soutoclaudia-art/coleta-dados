package br.terra.core;

/** Gerador de terreno deterministico a partir da semente. */
public final class WorldGen {
    public static final int SEA = 24;
    public final long seed;
    private final Noise n1, n2, n3;

    public WorldGen(long seed) {
        this.seed = seed;
        n1 = new Noise(seed);
        n2 = new Noise(seed * 31 + 7);
        n3 = new Noise(seed * 17 + 3);
    }

    public int height(int x, int z) {
        double a = n1.fbm(x * 0.0075, z * 0.0075, 4);
        double b = n2.fbm(x * 0.03, z * 0.03, 2);
        double m = n3.fbm(x * 0.004, z * 0.004, 3);
        double h = 26 + a * 14 + b * 3;
        if (m > 0.08) h += (m - 0.08) * (m - 0.08) * 110;
        int hi = (int) Math.floor(h);
        if (hi < 3) hi = 3;
        if (hi > 58) hi = 58;
        return hi;
    }

    /** Altura do tronco se houver arvore nesta coluna, senao 0. */
    public int treeAt(int x, int z, int h) {
        if (h <= SEA + 1 || h >= 44) return 0;
        double r = Noise.hash2(seed ^ 0x5EEDL, x, z);
        if (r >= 0.014) return 0;
        // evita arvores coladas: so a de menor hash na vizinhanca 3x3
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++) {
                if (dx == 0 && dz == 0) continue;
                if (Noise.hash2(seed ^ 0x5EEDL, x + dx, z + dz) < r) return 0;
            }
        return 4 + (int) (Noise.hash2(seed ^ 0x7EE5L, x, z) * 3);
    }

    public void generate(Chunk c) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        int[] hm = new int[20 * 20];
        for (int dz = 0; dz < 20; dz++)
            for (int dx = 0; dx < 20; dx++) hm[dz * 20 + dx] = height(x0 + dx - 2, z0 + dz - 2);

        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int wx = x0 + lx, wz = z0 + lz;
                int h = hm[(lz + 2) * 20 + lx + 2];
                int top, fill;
                if (h < SEA) {
                    top = Noise.hash2(seed ^ 0x6A7EL, wx >> 2, wz >> 2) < 0.3 ? Blocks.GRAVEL : Blocks.SAND;
                    fill = Blocks.DIRT;
                } else if (h <= SEA + 1) {
                    top = Blocks.SAND;
                    fill = Blocks.SAND;
                } else if (h >= 46) {
                    top = Blocks.SNOW;
                    fill = Blocks.STONE;
                } else {
                    top = Blocks.GRASS;
                    fill = Blocks.DIRT;
                }
                for (int y = 0; y <= h; y++) {
                    int id;
                    if (y == 0) id = Blocks.BEDROCK;
                    else if (y <= 2 && Noise.hash3(seed, wx, y, wz) < 0.45) id = Blocks.BEDROCK;
                    else if (y == h) id = top;
                    else if (y >= h - 3) id = fill;
                    else id = ore(wx, y, wz, h);
                    c.set(lx, y, lz, id);
                }
                for (int y = h + 1; y <= SEA; y++) c.set(lx, y, lz, Blocks.WATER);
            }

        // arvores (inclui as das colunas vizinhas cujas folhas entram neste chunk)
        for (int dz = 0; dz < 20; dz++)
            for (int dx = 0; dx < 20; dx++) {
                int h = hm[dz * 20 + dx];
                int wx = x0 + dx - 2, wz = z0 + dz - 2;
                int t = treeAt(wx, wz, h);
                if (t == 0) continue;
                int lx = dx - 2, lz = dz - 2;
                for (int ly = t - 2; ly <= t + 1; ly++) {
                    int r = ly >= t ? 1 : 2;
                    for (int oz = -r; oz <= r; oz++)
                        for (int ox = -r; ox <= r; ox++) {
                            if (Math.abs(ox) == r && Math.abs(oz) == r
                                    && (r == 2 || ly == t + 1)
                                    && Noise.hash3(seed, wx + ox, ly, wz + oz) < 0.6) continue;
                            int px = lx + ox, pz = lz + oz, py = h + ly;
                            if (px < 0 || pz < 0 || px >= 16 || pz >= 16 || py >= Chunk.H) continue;
                            if (c.get(px, py, pz) == Blocks.AIR) c.set(px, py, pz, Blocks.LEAVES);
                        }
                }
                if (lx >= 0 && lz >= 0 && lx < 16 && lz < 16) {
                    c.set(lx, h, lz, Blocks.DIRT);
                    for (int ly = 1; ly <= t; ly++)
                        if (h + ly < Chunk.H) c.set(lx, h + ly, lz, Blocks.LOG);
                }
            }
        c.recomputeMaxY();
    }

    private int ore(int x, int y, int z, int h) {
        if (y < h - 4) {
            if (Noise.hash3(seed ^ 0xC0A1L, x >> 1, y >> 1, z >> 1) < 0.035
                    && Noise.hash3(seed ^ 0xC0A2L, x, y, z) < 0.6) return Blocks.COAL_ORE;
            if (y < 36 && Noise.hash3(seed ^ 0xF0E1L, x >> 1, y >> 1, z >> 1) < 0.02
                    && Noise.hash3(seed ^ 0xF0E2L, x, y, z) < 0.55) return Blocks.IRON_ORE;
        }
        return Blocks.STONE;
    }

    /** Procura um ponto de nascimento em terra firme, longe de arvores. */
    public int[] findSpawn() {
        for (int r = 0; r < 400; r += 4) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
                int h = height(x, z);
                if (h <= SEA + 1 || h >= 44) continue;
                boolean ok = true;
                for (int dz = -3; dz <= 3 && ok; dz++)
                    for (int dx = -3; dx <= 3 && ok; dx++)
                        if (treeAt(x + dx, z + dz, height(x + dx, z + dz)) > 0) ok = false;
                if (ok) return new int[]{x, h + 1, z};
                if (r == 0) break;
            }
        }
        return new int[]{0, height(0, 0) + 1, 0};
    }
}
