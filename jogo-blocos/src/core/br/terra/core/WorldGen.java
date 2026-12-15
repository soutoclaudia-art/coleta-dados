package br.terra.core;

/** Gerador de terreno deterministico a partir da semente. */
public final class WorldGen {
    public static final int SEA = 24;
    public final long seed;
    private final Noise n1, n2, n3, c1, c2, c3, bt, bw;
    public static final int PLAINS = 0, DESERT = 1, SNOWY = 2, SWAMP = 3;
    public static final String[] BIOME_NAME = {"Campos", "Deserto", "Neve", "Pântano"};
    /** Meta do bau de ruina: o conteudo e sorteado na primeira vez que for aberto. */
    public static final int LOOT_META = 8;

    /** Mundo do modo Parkour: vazio, so o percurso. */
    public final Parkour parkour;

    public WorldGen(long seed) { this(seed, false); }

    public WorldGen(long seed, boolean parkourMode) {
        this.seed = seed;
        parkour = parkourMode ? new Parkour(seed) : null;
        n1 = new Noise(seed);
        n2 = new Noise(seed * 31 + 7);
        n3 = new Noise(seed * 17 + 3);
        c1 = new Noise(seed * 13 + 101);
        c2 = new Noise(seed * 29 + 202);
        c3 = new Noise(seed * 41 + 303);
        bt = new Noise(seed * 53 + 404);
        bw = new Noise(seed * 59 + 505);
    }

    /** Temperatura e umidade suaves (faixa aproximada -1..1). */
    public double temp(int x, int z) { return bt.fbm(x * 0.0022 + 300, z * 0.0022 - 300, 2) * 1.6; }

    public double wet(int x, int z) { return bw.fbm(x * 0.0026 - 900, z * 0.0026 + 900, 2) * 1.6; }

    public int biome(int x, int z) {
        if (parkour != null) return PLAINS;
        double t = temp(x, z), w = wet(x, z);
        if (t > 0.3 && w < 0.1) return DESERT;
        if (t < -0.3) return SNOWY;
        if (w > 0.35) return SWAMP;
        return PLAINS;
    }

    private static double clamp01(double v) { return v < 0 ? 0 : (v > 1 ? 1 : v); }

    /** Valor de caverna nos pontos da grade grossa (a cada 4 blocos). */
    private double caveRaw(int x, int y, int z) {
        double a = c1.noise3(x * 0.045, y * 0.07, z * 0.045);
        double b = c2.noise3(x * 0.045 + 50, y * 0.07, z * 0.045 - 50);
        double t = Math.max(Math.abs(a), Math.abs(b)); // tuneis onde os dois estao perto de zero
        double big = c3.noise3(x * 0.03, y * 0.05, z * 0.03);
        if (big > 0.55) t = Math.min(t, 0.12 - (big - 0.55)); // saloes
        return t;
    }

    private final double[] cave = new double[5 * 17 * 5];

    private void caveGrid(int x0, int z0) {
        for (int gy = 0; gy < 17; gy++)
            for (int gz = 0; gz < 5; gz++)
                for (int gx = 0; gx < 5; gx++)
                    cave[(gy * 5 + gz) * 5 + gx] = caveRaw(x0 + gx * 4, gy * 4, z0 + gz * 4);
    }

    private boolean isCave(int lx, int y, int lz) {
        int gx = lx >> 2, gy = y >> 2, gz = lz >> 2;
        double fx = (lx & 3) / 4.0, fy = (y & 3) / 4.0, fz = (lz & 3) / 4.0;
        double c000 = cave[(gy * 5 + gz) * 5 + gx], c100 = cave[(gy * 5 + gz) * 5 + gx + 1];
        double c010 = cave[((gy + 1) * 5 + gz) * 5 + gx], c110 = cave[((gy + 1) * 5 + gz) * 5 + gx + 1];
        double c001 = cave[(gy * 5 + gz + 1) * 5 + gx], c101 = cave[(gy * 5 + gz + 1) * 5 + gx + 1];
        double c011 = cave[((gy + 1) * 5 + gz + 1) * 5 + gx], c111 = cave[((gy + 1) * 5 + gz + 1) * 5 + gx + 1];
        double a = c000 + (c100 - c000) * fx, b = c010 + (c110 - c010) * fx;
        double c = c001 + (c101 - c001) * fx, d = c011 + (c111 - c011) * fx;
        double e = a + (b - a) * fy, f = c + (d - c) * fy;
        return e + (f - e) * fz < 0.085;
    }

    public int height(int x, int z) {
        double a = n1.fbm(x * 0.0075, z * 0.0075, 4);
        double b = n2.fbm(x * 0.03, z * 0.03, 2);
        double m = n3.fbm(x * 0.004, z * 0.004, 3);
        double h = 26 + a * 14 + b * 3;
        if (m > 0.08) h += (m - 0.08) * (m - 0.08) * 110;
        // pantano: achata o terreno perto do nivel do mar (transicao suave pela umidade)
        double t = temp(x, z), w = wet(x, z);
        double sw = clamp01((w - 0.25) / 0.2) * clamp01((t + 0.3) / 0.15);
        if (sw > 0) h = h + (SEA + 0.6 + b * 1.5 - h) * sw;
        int hi = (int) Math.floor(h);
        if (hi < 3) hi = 3;
        if (hi > 58) hi = 58;
        return hi;
    }

    /** Altura do tronco se houver arvore nesta coluna, senao 0. */
    public int treeAt(int x, int z, int h) {
        if (h <= SEA + 1 || h >= 44) return 0;
        double r = Noise.hash2(seed ^ 0x5EEDL, x, z);
        int bi = biome(x, z);
        double chance = bi == DESERT ? 0 : bi == SWAMP ? 0.022 : bi == SNOWY ? 0.008 : 0.014;
        if (r >= chance) return 0;
        // evita arvores coladas: so a de menor hash na vizinhanca 3x3
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++) {
                if (dx == 0 && dz == 0) continue;
                if (Noise.hash2(seed ^ 0x5EEDL, x + dx, z + dz) < r) return 0;
            }
        return 4 + (int) (Noise.hash2(seed ^ 0x7EE5L, x, z) * 3);
    }

    public void generate(Chunk c) {
        if (parkour != null) {
            parkour.generate(c);
            return;
        }
        int x0 = c.cx * 16, z0 = c.cz * 16;
        caveGrid(x0, z0);
        int[] hm = new int[20 * 20];
        for (int dz = 0; dz < 20; dz++)
            for (int dx = 0; dx < 20; dx++) hm[dz * 20 + dx] = height(x0 + dx - 2, z0 + dz - 2);

        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int wx = x0 + lx, wz = z0 + lz;
                int h = hm[(lz + 2) * 20 + lx + 2];
                int top, fill;
                int bi = biome(wx, wz);
                if (h < SEA && bi == SWAMP) {
                    top = Blocks.DIRT;
                    fill = Blocks.DIRT;
                } else if (h < SEA) {
                    top = Noise.hash2(seed ^ 0x6A7EL, wx >> 2, wz >> 2) < 0.3 ? Blocks.GRAVEL : Blocks.SAND;
                    fill = Blocks.DIRT;
                } else if (h <= SEA + 1) {
                    top = Blocks.SAND;
                    fill = Blocks.SAND;
                } else if (h >= 46) {
                    top = Blocks.SNOW;
                    fill = Blocks.STONE;
                } else if (bi == DESERT) {
                    top = Blocks.SAND;
                    fill = Blocks.SAND;
                } else if (bi == SNOWY) {
                    top = Blocks.SNOW_GRASS;
                    fill = Blocks.DIRT;
                } else if (bi == SWAMP) {
                    top = Blocks.SWAMP_GRASS;
                    fill = Blocks.DIRT;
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
                    // cavernas: nao abrem embaixo d'agua nem perto da praia
                    if (y >= 3 && id != Blocks.BEDROCK && (h > SEA + 2 ? true : y < h - 6) && isCave(lx, y, lz)) id = Blocks.AIR;
                    c.set(lx, y, lz, id);
                }
                for (int y = h + 1; y <= SEA; y++) c.set(lx, y, lz, Blocks.WATER);
                if (h < SEA && bi == SNOWY) c.set(lx, SEA, lz, Blocks.ICE);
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
        // capim e flores
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int wx = x0 + lx, wz = z0 + lz;
                int h = hm[(lz + 2) * 20 + lx + 2];
                if (h + 1 >= Chunk.H || c.get(lx, h + 1, lz) != Blocks.AIR) continue;
                int g = c.get(lx, h, lz);
                double r = Noise.hash2(seed ^ 0xF10EL, wx, wz);
                if (g == Blocks.SAND && h > SEA + 1 && biome(wx, wz) == DESERT) {
                    if (r < 0.006) {
                        int ch = 1 + (int) (Noise.hash2(seed ^ 0xCAC7L, wx, wz) * 3);
                        for (int k = 1; k <= ch && h + k < Chunk.H; k++) c.set(lx, h + k, lz, Blocks.CACTUS);
                    } else if (r < 0.016) c.set(lx, h + 1, lz, Blocks.DEAD_BUSH);
                    continue;
                }
                if (g == Blocks.SWAMP_GRASS) {
                    if (r < 0.12) c.set(lx, h + 1, lz, Blocks.TALL_GRASS);
                    continue;
                }
                if (g == Blocks.SNOW_GRASS) {
                    if (r < 0.02) c.set(lx, h + 1, lz, Blocks.TALL_GRASS);
                    continue;
                }
                if (g != Blocks.GRASS) continue;
                if (r < 0.006) c.set(lx, h + 1, lz, Blocks.FLOWER_RED);
                else if (r < 0.012) c.set(lx, h + 1, lz, Blocks.FLOWER_YELLOW);
                else if (r < 0.09) c.set(lx, h + 1, lz, Blocks.TALL_GRASS);
            }
        ruin(c, hm);
        c.recomputeMaxY();
    }

    /** Ha uma ruina com bau neste chunk? (centro do chunk, terreno firme). */
    public boolean hasRuin(int cx, int cz) {
        if (parkour != null) return false;
        if (Noise.hash2(seed ^ 0x2B1AL, cx, cz) >= 0.045) return false;
        int h = height(cx * 16 + 8, cz * 16 + 8);
        return h > SEA + 1 && h < 44;
    }

    /** Ruina de pedra 7x7 meio desabada, com um bau de tesouro dentro. */
    private void ruin(Chunk c, int[] hm) {
        if (!hasRuin(c.cx, c.cz)) return;
        int base = hm[(8 + 2) * 20 + 8 + 2];
        long hs = seed ^ (c.cx * 341873128712L + c.cz * 132897987541L);
        for (int lz = 5; lz <= 11; lz++)
            for (int lx = 5; lx <= 11; lx++) {
                boolean wall = lx == 5 || lx == 11 || lz == 5 || lz == 11;
                // piso
                c.set(lx, base, lz, Noise.hash3(hs, lx, 0, lz) < 0.3 ? Blocks.MOSSY_COBBLE : Blocks.STONE_BRICK);
                for (int y = base + 1; y <= base + 4 && y < Chunk.H; y++) c.set(lx, y, lz, Blocks.AIR);
                if (!wall) continue;
                boolean door = lz == 5 && lx == 8;
                int hgt = 1 + (int) (Noise.hash3(hs, lx, 1, lz) * 3.2);
                for (int k = 1; k <= hgt && !door; k++)
                    c.set(lx, base + k, lz, Noise.hash3(hs, lx, k, lz) < 0.35 ? Blocks.MOSSY_COBBLE : Blocks.STONE_BRICK);
            }
        c.set(8, base + 1, 10, Blocks.CHEST, LOOT_META);
        c.set(6, base + 1, 6, Blocks.TORCH);
        c.set(10, base + 1, 6, Blocks.TORCH);
    }

    private int ore(int x, int y, int z, int h) {
        if (y < h - 4) {
            if (Noise.hash3(seed ^ 0xC0A1L, x >> 1, y >> 1, z >> 1) < 0.035
                    && Noise.hash3(seed ^ 0xC0A2L, x, y, z) < 0.6) return Blocks.COAL_ORE;
            if (y < 36 && Noise.hash3(seed ^ 0xF0E1L, x >> 1, y >> 1, z >> 1) < 0.02
                    && Noise.hash3(seed ^ 0xF0E2L, x, y, z) < 0.55) return Blocks.IRON_ORE;
            if (y < 28 && Noise.hash3(seed ^ 0x601DL, x >> 1, y >> 1, z >> 1) < 0.008
                    && Noise.hash3(seed ^ 0x601EL, x, y, z) < 0.5) return Blocks.GOLD_ORE;
            if (y < 14 && Noise.hash3(seed ^ 0xD1A3L, x >> 1, y >> 1, z >> 1) < 0.006
                    && Noise.hash3(seed ^ 0xD1A4L, x, y, z) < 0.5) return Blocks.DIAMOND_ORE;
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
                if (h <= SEA + 1 || h >= 44 || biome(x, z) != PLAINS) continue;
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
