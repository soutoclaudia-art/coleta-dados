package br.terra.core;

/** Gerador de terreno deterministico a partir da semente. */
public final class WorldGen {
    public static final int SEA = 24;
    public final long seed;
    private final Noise n1, n2, n3, c1, c2, c3, bt, bw;
    public static final int PLAINS = 0, DESERT = 1, SNOWY = 2, SWAMP = 3, ABYSS = 4, BIRCH = 5, SAVANNA = 6, MUSHROOM = 7;
    public static final String[] BIOME_NAME = {"Campos", "Deserto", "Neve", "Pântano", "Abismo de Brasa",
            "Bosque de bétulas", "Savana", "Campo de cogumelos"};
    /** 3.5: o Abismo de Brasa fica numa faixa distante do mesmo mundo (x >= ABYSS_X). */
    public static final int ABYSS_X = 4000000, ABYSS_LAVA = 14;

    public static boolean isAbyss(int x) { return x >= ABYSS_X - 4096; }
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

    public static double MUSH_T = 0.65;

    /** Ruido proprio do campo de cogumelos (manchas de ~150 blocos). */
    public double mushroomK(int x, int z) { return bw.fbm(x * 0.006 + 5000, z * 0.006 - 5000, 2) * 1.6; }

    public double wet(int x, int z) { return bw.fbm(x * 0.0026 - 900, z * 0.0026 + 900, 2) * 1.6; }

    public int biome(int x, int z) {
        if (parkour != null) return PLAINS;
        if (isAbyss(x)) return ABYSS;
        double t = temp(x, z), w = wet(x, z);
        if (t > 0.3 && w < 0.1) return DESERT;
        if (t < -0.3) return SNOWY;
        if (mushroomK(x, z) > MUSH_T) return MUSHROOM;    // manchas redondas e raras, em clima ameno
        if (t > 0.18 && w < 0.22) return SAVANNA;       // quente e meio seco, entre deserto e campo
        if (w > 0.35) return SWAMP;
        if (w > 0.2 && t < 0.05 && t > -0.2) return BIRCH; // fresco e umido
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
        double chance = bi == DESERT ? 0 : bi == SWAMP ? 0.022 : bi == SNOWY ? 0.008 : bi == BIRCH ? 0.04
                : bi == SAVANNA ? 0.004 : bi == MUSHROOM ? 0.01 : 0.014;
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
        if (isAbyss(x0)) {
            abyss(c);
            c.recomputeMaxY();
            return;
        }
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
                if (h < SEA && Noise.hash2(seed ^ 0xC1A7L, wx >> 2, wz >> 2) < 0.14) {
                    // 3.0: manchas de argila no fundo de rios, lagos e pantanos
                    top = Blocks.CLAY;
                    fill = Blocks.CLAY;
                } else if (h < SEA && bi == SWAMP) {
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
                } else if (bi == SAVANNA) {
                    top = Blocks.DRY_GRASS;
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
                    else if (bi == DESERT && y >= h - 7) id = Blocks.SANDSTONE;
                    else id = ore(wx, y, wz, h);
                    // cavernas: nao abrem embaixo d'agua nem perto da praia
                    if (y >= 3 && id != Blocks.BEDROCK && (h > SEA + 2 ? true : y < h - 6) && isCave(lx, y, lz))
                        id = y <= LAVA_LEVEL ? Blocks.LAVA : Blocks.AIR; // lagos de lava no fundo das cavernas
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
                int tb = biome(wx, wz);
                if (tb == MUSHROOM) {
                    giantMushroom(c, lx, lz, h, t + 1);
                    continue;
                }
                if (tb == SAVANNA) {
                    flatTree(c, lx, lz, h, t);
                    continue;
                }
                int logId = tb == BIRCH ? Blocks.BIRCH_LOG : Blocks.LOG;
                if (tb == BIRCH) t += 1; // betulas mais altas e finas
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
                        if (h + ly < Chunk.H) c.set(lx, h + ly, lz, logId);
                }
                // colmeia presa ao tronco, embaixo da copa (so nos campos)
                if (hasHive(wx, wz) && lx >= 0 && lx < 16 && lz + 1 >= 0 && lz + 1 < 16 && h + t - 3 < Chunk.H
                        && c.get(lx, h + t - 3, lz + 1) == Blocks.AIR)
                    c.set(lx, h + t - 3, lz + 1, Blocks.BEEHIVE);
            }
        // 3.6: cogumelos luminosos em grupos no chao das cavernas
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int wx = x0 + lx, wz = z0 + lz, h = hm[(lz + 2) * 20 + lx + 2];
                if (Noise.hash2(seed ^ 0x6105L, wx >> 3, wz >> 3) > 0.3) continue;
                for (int y = LAVA_LEVEL + 1; y < Math.min(h - 5, 46); y++)
                    if (c.get(lx, y, lz) == Blocks.AIR && c.get(lx, y - 1, lz) == Blocks.STONE
                            && Noise.hash3(seed ^ 0x610L, wx, y, wz) < 0.09)
                        c.set(lx, y, lz, Blocks.GLOW_SHROOM);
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
                int fb = biome(wx, wz);
                if (fb == BIRCH && r < 0.05) {
                    // bosque de betulas: tapete de margaridas
                    c.set(lx, h + 1, lz, r < 0.035 ? Blocks.DAISY : Blocks.FLOWER_BLUE);
                    continue;
                }
                if (fb == MUSHROOM && r < 0.04) {
                    c.set(lx, h + 1, lz, Blocks.TALL_GRASS);
                    continue;
                }
                if (r < 0.006) c.set(lx, h + 1, lz, Blocks.FLOWER_RED);
                else if (r < 0.012) c.set(lx, h + 1, lz, Blocks.FLOWER_YELLOW);
                else if (r < 0.016) c.set(lx, h + 1, lz, Blocks.FLOWER_BLUE);
                else if (r < 0.09) c.set(lx, h + 1, lz, Blocks.TALL_GRASS);
            }
        seabed(c, hm);
        wreck(c, hm);
        grotto(c, hm);
        waterfall(c, hm);
        ruin(c, hm);
        temple(c, hm);
        igloo(c, hm);
        swampHut(c, hm);
        house(c, hm);
        dungeon(c);
        mine(c);
        if (hasTower(c.cx, c.cz)) Adventure.buildTower(c, structBase(c.cx, c.cz));
        else if (hasTwin(c.cx, c.cz)) TwinTemple.build(c, structBase(c.cx, c.cz));
        else if (hasAltar(c.cx, c.cz)) Adventure.buildAltar(c, structBase(c.cx, c.cz));
        int[] v = volcanoNear(x0 + 8, z0 + 8);
        if (v != null) Lands.volcano(c, seed, v[0], v[1], v[2]);
        else if (hasIsle(c.cx, c.cz)) Lands.isle(c, seed);
        int[] sky = skyNear(x0 + 8, z0 + 8);
        if (sky != null) SkyIsles.build(c, seed, sky);
        if (hasSeaRuin(c.cx, c.cz)) Lands.seaRuin(c, seed, structBase(c.cx, c.cz));
        c.recomputeMaxY();
    }

    /** Cogumelo gigante: talo e chapeu largo e achatado. */
    private void giantMushroom(Chunk c, int lx, int lz, int h, int t) {
        if (lx >= 0 && lz >= 0 && lx < 16 && lz < 16)
            for (int ly = 1; ly <= t; ly++) if (h + ly < Chunk.H) c.set(lx, h + ly, lz, Blocks.MUSH_STEM);
        int top = h + t + 1;
        for (int oz = -2; oz <= 2; oz++)
            for (int ox = -2; ox <= 2; ox++) {
                boolean corner = Math.abs(ox) == 2 && Math.abs(oz) == 2;
                int px = lx + ox, pz = lz + oz;
                if (px < 0 || pz < 0 || px >= 16 || pz >= 16) continue;
                if (!corner && top < Chunk.H && c.get(px, top, pz) == Blocks.AIR) c.set(px, top, pz, Blocks.MUSH_CAP);
                // aba caindo nas bordas
                if ((Math.abs(ox) == 2 || Math.abs(oz) == 2) && !corner && top - 1 < Chunk.H && c.get(px, top - 1, pz) == Blocks.AIR)
                    c.set(px, top - 1, pz, Blocks.MUSH_CAP);
            }
    }

    /** Arvore da savana: tronco baixo e copa larga e chata. */
    private void flatTree(Chunk c, int lx, int lz, int h, int t) {
        if (lx >= 0 && lz >= 0 && lx < 16 && lz < 16) {
            c.set(lx, h, lz, Blocks.DIRT);
            for (int ly = 1; ly <= t; ly++) if (h + ly < Chunk.H) c.set(lx, h + ly, lz, Blocks.LOG);
        }
        int top = h + t + 1;
        for (int oz = -3; oz <= 3; oz++)
            for (int ox = -3; ox <= 3; ox++) {
                if (ox * ox + oz * oz > 10) continue;
                int px = lx + ox, pz = lz + oz;
                if (px < 0 || pz < 0 || px >= 16 || pz >= 16 || top >= Chunk.H) continue;
                if (c.get(px, top, pz) == Blocks.AIR) c.set(px, top, pz, Blocks.LEAVES);
                if (ox * ox + oz * oz <= 2 && top + 1 < Chunk.H && c.get(px, top + 1, pz) == Blocks.AIR)
                    c.set(px, top + 1, pz, Blocks.LEAVES);
            }
    }

    /** Altura maxima da lava nas cavernas. */
    public static final int LAVA_LEVEL = 7;

    // ---------------------------------------------------------------- vilas
    /** A regiao de 4x4 chunks tem uma vila? */
    public boolean isVillage(int vx, int vz) {
        if (parkour != null) return false;
        if (Noise.hash2(seed ^ 0x51A6EL, vx, vz) >= 0.22) return false;
        int x = vx * 64 + 32, z = vz * 64 + 32;
        return biome(x, z) == PLAINS && height(x, z) > SEA + 1 && height(x, z) < 42;
    }

    /** Ha uma casa da vila neste chunk? */
    public boolean hasHouse(int cx, int cz) {
        if (parkour != null) return false;
        if (!isVillage(cx >> 2, cz >> 2)) return false;
        if (Noise.hash2(seed ^ 0x40B5EL, cx, cz) >= 0.6 || hasRuin(cx, cz)) return false;
        int h = height(cx * 16 + 7, cz * 16 + 7);
        if (h <= SEA + 1 || h >= 44) return false;
        // terreno razoavelmente plano
        int a = height(cx * 16 + 4, cz * 16 + 4), b = height(cx * 16 + 10, cz * 16 + 10);
        int d = height(cx * 16 + 4, cz * 16 + 10), e = height(cx * 16 + 10, cz * 16 + 4);
        int mx = Math.max(Math.max(a, b), Math.max(d, e)), mn = Math.min(Math.min(a, b), Math.min(d, e));
        return mx - mn <= 3;
    }

    /** Altura do piso da casa. */
    public int houseBase(int cx, int cz) { return height(cx * 16 + 7, cz * 16 + 7); }

    /** Casa de madeira 7x7 com porta, janelas, cama, bancada e as vezes um bau. */
    private void house(Chunk c, int[] hm) {
        if (!hasHouse(c.cx, c.cz)) return;
        int base = houseBase(c.cx, c.cz);
        long hs = seed ^ (c.cx * 73856093L + c.cz * 19349663L);
        int x0 = 4, x1 = 10, z0 = 5, z1 = 11, top = base + 4;
        for (int lz = z0 - 1; lz <= z1 + 1; lz++)
            for (int lx = x0 - 1; lx <= x1 + 1; lx++) {
                int gh = hm[(lz + 2) * 20 + lx + 2];
                boolean in = lx >= x0 && lx <= x1 && lz >= z0 && lz <= z1;
                // fundacao e limpeza
                for (int y = Math.min(gh, base) + 1; y < base; y++) c.set(lx, y, lz, in ? Blocks.COBBLE : Blocks.DIRT);
                if (!in) {
                    // caminho de terra na frente e grama em volta
                    c.set(lx, base, lz, lz == z0 - 1 && lx == 7 ? Blocks.GRAVEL : Blocks.GRASS);
                    for (int y = base + 1; y <= top + 2 && y < Chunk.H; y++) c.set(lx, y, lz, Blocks.AIR);
                    continue;
                }
                c.set(lx, base, lz, Blocks.PLANKS);
                boolean wall = lx == x0 || lx == x1 || lz == z0 || lz == z1;
                boolean corner = (lx == x0 || lx == x1) && (lz == z0 || lz == z1);
                for (int y = base + 1; y <= top + 2 && y < Chunk.H; y++) {
                    int id = Blocks.AIR;
                    if (y < top && wall) {
                        id = corner ? Blocks.LOG : Blocks.PLANKS;
                        boolean window = y == base + 2 && !corner && ((lz == (z0 + z1) / 2 && (lx == x0 || lx == x1)) || (lx == 9 && lz == z1));
                        if (window) id = Blocks.GLASS;
                    } else if (y == top) id = Blocks.COBBLE;
                    else if (y == top + 1 && lx > x0 && lx < x1 && lz > z0 && lz < z1) id = Blocks.SLAB_WOOD;
                    c.set(lx, y, lz, id);
                }
            }
        // porta na frente (z0), virada para fora
        c.set(7, base + 1, z0, Blocks.DOOR, 0);
        c.set(7, base + 2, z0, Blocks.DOOR, 8);
        c.set(6, base + 3, z0 + 1, Blocks.TORCH);
        // cama de 2 blocos: pe em z1-2, cabeceira encostada na parede do fundo
        c.set(8, base + 1, z1 - 2, Blocks.BED, 0);
        c.set(8, base + 1, z1 - 1, Blocks.BED, 4);
        c.set(5, base + 1, z1 - 1, Blocks.TABLE);
        if (Noise.hash2(hs, 3, 7) < 0.5) c.set(9, base + 1, z0 + 1, Blocks.CHEST, LOOT_META);
        else c.set(9, base + 1, z0 + 1, Blocks.FURNACE, 0);
        c.set(x0 + 1, base + 1, z0 + 1, Blocks.TORCH);
        // 3.2: algumas casas tem um sino na frente
        if (Noise.hash2(hs, 5, 9) < 0.35) c.set(4, base + 1, z0 - 1, Blocks.BELL);
    }

    // ---------------------------------------------------------------- masmorras
    /** Posicao do gerador da masmorra deste chunk (ou null). */
    public int[] dungeonSpawner(int cx, int cz) {
        if (parkour != null) return null;
        if (Noise.hash2(seed ^ 0xD0D6EL, cx, cz) >= 0.035 || hasRuin(cx, cz) || hasHouse(cx, cz)) return null;
        int surface = height(cx * 16 + 8, cz * 16 + 8);
        int y = 10 + (int) (Noise.hash2(seed ^ 0xD0D7EL, cx, cz) * 14);
        if (y > surface - 9) y = surface - 9;
        if (y < LAVA_LEVEL + 2) return null;
        return new int[]{cx * 16 + 8, y + 1, cz * 16 + 8};
    }

    /** Sala subterranea de pedregulho com musgo, gerador de monstros e baus de tesouro. */
    private void dungeon(Chunk c) {
        int[] s = dungeonSpawner(c.cx, c.cz);
        if (s == null) return;
        int floor = s[1] - 1;
        long hs = seed ^ (c.cx * 83492791L + c.cz * 2971215073L);
        for (int y = floor; y <= floor + 5; y++)
            for (int lz = 4; lz <= 12; lz++)
                for (int lx = 4; lx <= 12; lx++) {
                    boolean shell = y == floor || y == floor + 5 || lx == 4 || lx == 12 || lz == 4 || lz == 12;
                    if (shell) c.set(lx, y, lz, Noise.hash3(hs, lx, y, lz) < 0.45 ? Blocks.MOSSY_COBBLE : Blocks.COBBLE);
                    else c.set(lx, y, lz, Blocks.AIR);
                }
        c.set(8, floor + 1, 8, Blocks.SPAWNER);
        c.set(5, floor + 1, 8, Blocks.CHEST, LOOT_META);
        if (Noise.hash2(hs, 1, 2) < 0.5) c.set(11, floor + 1, 6, Blocks.CHEST, LOOT_META);
    }

    /** Arvore dos campos com colmeia (abelhas surgem perto). */
    public boolean hasHive(int x, int z) {
        return biome(x, z) == PLAINS && Noise.hash2(seed ^ 0xB0EEL, x, z) < 0.12;
    }

    /** Templo do deserto: piramide de arenito com bau de tesouro. */
    /** 3.7: algas, corais e anemonas no fundo do mar e dos lagos fundos. */
    private void seabed(Chunk c, int[] hm) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int h = hm[(lz + 2) * 20 + lx + 2], depth = SEA - h;
                if (depth < 2 || c.get(lx, h + 1, lz) != Blocks.WATER || !Blocks.OPAQUE[c.get(lx, h, lz)]) continue;
                int wx = x0 + lx, wz = z0 + lz;
                int bi = biome(wx, wz);
                double r = Noise.hash2(seed ^ 0x5EA6L, wx, wz);
                double reef = n2.fbm(wx * 0.05 + 300, wz * 0.05 - 300, 2);
                if (bi == SNOWY || bi == SWAMP) {
                    if (r < 0.05) c.set(lx, h + 1, lz, Blocks.SEAGRASS);
                    continue;
                }
                if (depth >= 3 && reef > 0.12) {
                    // recife: manchas coloridas
                    int col = (int) (Noise.hash2(seed ^ 0xC0A1L, wx >> 2, wz >> 2) * 3);
                    if (r < 0.16) {
                        c.set(lx, h + 1, lz, Blocks.CORAL_BLOCK + col);
                        if (depth >= 4 && r < 0.10) c.set(lx, h + 2, lz, Blocks.CORAL + col);
                    } else if (r < 0.34) c.set(lx, h + 1, lz, Blocks.CORAL + (int) (r * 1000) % 3);
                    else if (r < 0.37) c.set(lx, h + 1, lz, Blocks.ANEMONE);
                    else if (r < 0.46) c.set(lx, h + 1, lz, Blocks.SEAGRASS);
                } else if (depth >= 4 && reef < -0.08 && r < 0.13) {
                    int k = 2 + (int) (Noise.hash2(seed ^ 0x4E1FL, wx, wz) * (depth - 2));
                    for (int y = 1; y <= Math.min(k, depth - 1); y++) c.set(lx, h + y, lz, Blocks.KELP);
                } else if (r < 0.14) c.set(lx, h + 1, lz, Blocks.SEAGRASS);
                else if (r > 0.995) c.set(lx, h + 1, lz, Blocks.ANEMONE);
            }
    }

    /** 3.9: gruta submersa: sala redonda embaixo do fundo do mar, com bolsao de ar e tesouro. */
    public boolean hasGrotto(int cx, int cz) {
        if (parkour != null || isAbyss(cx * 16) || Noise.hash2(seed ^ 0x6707L, cx, cz) >= 0.16 || hasWreck(cx, cz)) return false;
        for (int z = 0; z < 16; z += 5)
            for (int x = 0; x < 16; x += 5) {
                int h = height(cx * 16 + x, cz * 16 + z);
                if (h < 14 || h > SEA - 3) return false;
            }
        return true;
    }

    /** Altura do chao do bolsao de ar (nivel da agua dentro da gruta). */
    public static final int GROTTO_WATER = 8;

    private void grotto(Chunk c, int[] hm) {
        if (!hasGrotto(c.cx, c.cz)) return;
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx <= 12; lx++)
                for (int y = 2; y <= 12; y++) {
                    double dx = (lx - 6) / 5.4, dz = (lz - 8) / 5.4, dy = (y - 7) / 4.6;
                    double r = dx * dx + dy * dy + dz * dz;
                    if (r > 1.75) continue;
                    int top = hm[(lz + 2) * 20 + lx + 2];
                    if (r > 1) {
                        // casca de pedra: separa a gruta do mar e de outras cavernas
                        if (y < top - 1 && c.get(lx, y, lz) != Blocks.BEDROCK) c.set(lx, y, lz, Blocks.STONE);
                    } else c.set(lx, y, lz, y <= GROTTO_WATER ? Blocks.WATER : Blocks.AIR);
                }
        // poco de entrada do fundo do mar ate embaixo da agua da sala
        for (int lz = 6; lz <= 9; lz++)
            for (int lx = 12; lx <= 15; lx++) {
                boolean in = (lx == 13 || lx == 14) && (lz == 7 || lz == 8);
                int top = hm[(lz + 2) * 20 + lx + 2];
                for (int y = 4; y <= (in ? SEA : top - 1); y++)
                    if (c.get(lx, y, lz) != Blocks.BEDROCK) c.set(lx, y, lz, in && y >= 5 ? Blocks.WATER : Blocks.STONE);
            }
        for (int lx = 10; lx <= 13; lx++)
            for (int lz = 7; lz <= 8; lz++)
                for (int y = 5; y <= 6; y++) c.set(lx, y, lz, Blocks.WATER);
        // ilha com o bau e luz dentro do bolsao de ar
        for (int lz = 7; lz <= 10; lz++)
            for (int lx = 2; lx <= 4; lx++)
                for (int y = 3; y <= GROTTO_WATER; y++) c.set(lx, y, lz, y == GROTTO_WATER ? Blocks.MOSSY_COBBLE : Blocks.STONE);
        c.set(3, GROTTO_WATER + 1, 8, Blocks.CHEST, LOOT_META | 1);
        c.set(3, GROTTO_WATER + 1, 9, Blocks.GLOW_SHROOM);
        c.set(1, GROTTO_WATER + 2, 8, Blocks.GLOW_CRYSTAL);
        c.set(6, 12, 8, Blocks.GLOW_CRYSTAL);
        c.set(8, 3, 6, Blocks.GLOW_CRYSTAL);
        c.set(4, GROTTO_WATER + 1, 7, Blocks.GLOW_SHROOM);
        // anemonas marcam a boca do poco (e dao ar)
        int[][] a = {{12, 7}, {15, 8}, {13, 9}, {14, 6}};
        for (int[] p : a) {
            int h = hm[(p[1] + 2) * 20 + p[0] + 2];
            if (h + 1 < SEA && Blocks.OPAQUE[c.get(p[0], h, p[1])]) c.set(p[0], h + 1, p[1], Blocks.ANEMONE);
        }
    }

    /** 3.9: rochedo com nascente no alto, queda d'agua e pocinho embaixo. */
    private void waterfall(Chunk c, int[] hm) {
        if (parkour != null || Noise.hash2(seed ^ 0xCA5CL, c.cx, c.cz) >= 0.035) return;
        int bi = biome(c.cx * 16 + 8, c.cz * 16 + 8);
        if (bi == DESERT || bi == SNOWY || isAbyss(c.cx * 16)) return;
        int lo = 99, hi = 0, pool = 99;
        for (int lz = 2; lz <= 14; lz++)
            for (int lx = 1; lx <= 14; lx++) {
                int h = hm[(lz + 2) * 20 + lx + 2];
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
                if (lx >= 7 && lx <= 13 && lz >= 5 && lz <= 11) pool = Math.min(pool, h);
            }
        if (lo <= SEA + 1 || hi - lo > 3 || hi > Chunk.H - 18) return;
        int top = hi + 7;
        // limpa o que cresceu na area e ergue o rochedo
        for (int lz = 2; lz <= 14; lz++)
            for (int lx = 1; lx <= 14; lx++) {
                int h = hm[(lz + 2) * 20 + lx + 2];
                double d = Math.sqrt((lx - 5) * (lx - 5) * 1.1 + (lz - 8) * (lz - 8) * 0.7);
                int up = lx > 7 ? h : (int) Math.min(top, Math.round(top + 3 - d * 2.1 + Noise.hash2(seed ^ 77, c.cx * 16 + lx, c.cz * 16 + lz) * 1.6));
                if (d > 7 && lx <= 7) continue;
                for (int y = h + 1; y < Math.min(Chunk.H, top + 8); y++) {
                    int b = c.get(lx, y, lz);
                    if (y <= up) c.set(lx, y, lz, y == up && y < top - 1 ? Blocks.GRASS : (lx + y + lz) % 4 == 0 ? Blocks.MOSSY_COBBLE : Blocks.STONE);
                    else if (b != Blocks.AIR && y <= top + 1) c.set(lx, y, lz, Blocks.AIR);
                }
            }
        // borda que segura a nascente
        for (int lz = 7; lz <= 9; lz++)
            for (int lx = 5; lx <= 7; lx++)
                for (int y = lo; y <= top; y++) c.set(lx, y, lz, Blocks.STONE);
        c.set(6, top, 8, Blocks.WATER);
        c.set(7, top, 8, Blocks.WATER);
        // pocinho cavado no ponto mais baixo, com margem inteira
        for (int lz = 7; lz <= 9; lz++)
            for (int lx = 8; lx <= 11; lx++) {
                c.set(lx, pool, lz, Blocks.WATER);
                c.set(lx, pool - 1, lz, Blocks.GRAVEL);
                for (int y = pool + 1; y <= hi; y++) c.set(lx, y, lz, Blocks.AIR);
            }
        for (int y = pool + 1; y <= top; y++) c.set(8, y, 8, Blocks.FLOW, 8);
    }

    public boolean hasWreck(int cx, int cz) {
        if (parkour != null || isAbyss(cx * 16) || Noise.hash2(seed ^ 0x3A71L, cx, cz) >= 0.10) return false;
        int x = cx * 16 + 8, z = cz * 16 + 8;
        return height(x, z) <= SEA - 5 && height(x - 5, z) <= SEA - 4 && height(x + 5, z) <= SEA - 4 && biome(x, z) != SNOWY;
    }

    /** Navio naufragado: casco de tabuas gastas no fundo, mastro quebrado e bau. */
    private void wreck(Chunk c, int[] hm) {
        if (!hasWreck(c.cx, c.cz)) return;
        long hs = seed ^ (c.cx * 7919L + c.cz * 104729L);
        int base = hm[(8 + 2) * 20 + 8 + 2];
        for (int lx = 1; lx <= 14; lx++) {
            int half = lx <= 2 || lx >= 13 ? 1 : lx <= 4 || lx >= 12 ? 2 : 3;
            for (int lz = 8 - half; lz <= 8 + half; lz++) {
                boolean side = lz == 8 - half || lz == 8 + half || lx == 1 || lx == 14;
                for (int y = base + 1; y <= SEA; y++) c.set(lx, y, lz, Blocks.WATER);
                c.set(lx, base, lz, Blocks.PLANKS);
                int wall = lx <= 3 || lx >= 12 ? 3 : 2;
                if (side) for (int y = 1; y <= wall && base + y < SEA; y++)
                    if (Noise.hash3(hs, lx, y, lz) > (y == 1 ? 0.08 : 0.3)) c.set(lx, base + y, lz, Blocks.PLANKS);
            }
        }
        for (int y = 1; y <= Math.min(5, SEA - 1 - base); y++) c.set(7, base + y, 8, Blocks.LOG);
        c.set(11, base + 1, 8, Blocks.CHEST, LOOT_META);
        c.set(10, base + 1, 7, Blocks.ANEMONE);
        c.set(4, base + 1, 9, Blocks.SEAGRASS);
    }

    /** 4.1: altura do chao das construcoes que ocupam o centro do chunk. */
    public int structBase(int cx, int cz) { return height(cx * 16 + 8, cz * 16 + 8); }

    // ---------------------------------------------------------------- 4.4: ilhas do ceu, ruinas do mar e vulcoes
    public boolean hasIsle(int cx, int cz) {
        if (parkour != null || Noise.hash2(seed ^ 0x151EL, cx, cz) >= 0.014 || isAbyss(cx * 16)) return false;
        for (int k = 0; k < 5; k++) if (height(cx * 16 + (k == 4 ? 8 : (k & 1) * 15), cz * 16 + (k == 4 ? 8 : (k >> 1) * 15)) > 38) return false;
        return !hasTower(cx, cz) && volcanoNear(cx * 16 + 8, cz * 16 + 8) == null;
    }

    public boolean hasSeaRuin(int cx, int cz) {
        if (parkour != null || Noise.hash2(seed ^ 0x5EA1L, cx, cz) >= 0.5 || isAbyss(cx * 16) || structBase(cx, cz) > SEA - 6) return false;
        for (int k = 0; k < 4; k++) if (height(cx * 16 + 2 + (k & 1) * 11, cz * 16 + 2 + (k >> 1) * 11) > SEA - 3) return false;
        return biome(cx * 16 + 8, cz * 16 + 8) != SNOWY && !hasWreck(cx, cz) && !hasGrotto(cx, cz)
                && volcanoNear(cx * 16 + 8, cz * 16 + 8) == null;
    }

    /** No maximo um vulcao por quadrado de 24x24 chunks; guarda o ultimo quadrado consultado. */
    private static final int VC = 24;
    private volatile int[] vLast;
    /** Quadrados sem vulcao: mundos de antes da 4.4 com construcoes por perto. */
    private final java.util.HashSet<Long> vOff = new java.util.HashSet<Long>();

    /** Le a lista guardada, ou a cria a partir dos trechos ja mexidos de um mundo antigo. */
    String keepOff(String saved, String[] chunkFiles) {
        if (chunkFiles != null) {
            java.util.HashSet<String> q = new java.util.HashSet<String>();
            for (String f : chunkFiles) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("(-?\\d+)[_.,](-?\\d+)").matcher(f);
                if (!m.find()) continue;
                int cx = Integer.parseInt(m.group(1)), cz = Integer.parseInt(m.group(2));
                int[] v = volcanoCell(Chunk.floorDiv(cx, VC), Chunk.floorDiv(cz, VC));
                for (int dz = -6; dz <= 6; dz += 6) for (int dx = -6; dx <= 6; dx += 6) {
                    int qx = Chunk.floorDiv(cx + dx, VC), qz = Chunk.floorDiv(cz + dz, VC);
                    if (qx != v[3] || qz != v[4]) v = volcanoCell(qx, qz);
                    if (v[2] > 0 && Math.abs((v[0] >> 4) - cx) <= 6 && Math.abs((v[1] >> 4) - cz) <= 6) q.add(qx + "," + qz);
                }
            }
            StringBuilder b = new StringBuilder();
            for (String s : q) b.append(s).append(';');
            saved = b.toString();
        }
        for (String s : saved.split(";")) {
            int[] v = Extras.ints(s, 2);
            if (v != null) vOff.add(Chunk.key(v[0], v[1]));
        }
        vLast = null;
        return saved;
    }

    // ---- 4.5: arquipelago do ceu, no maximo um por quadrado de 40x40 chunks
    private static final int SC = 40;
    private final java.util.concurrent.ConcurrentHashMap<Long, int[]> skyCells = new java.util.concurrent.ConcurrentHashMap<Long, int[]>();
    private final java.util.HashSet<Long> skyOff = new java.util.HashSet<Long>();

    /** {x, z da ilha do farol, 1 + lado, quadrado x, z}; lado 0 = nao ha. */
    private int[] skyCell(int qx, int qz) {
        Long k = Chunk.key(qx, qz);
        int[] v = skyCells.get(k);
        if (v == null) skyCells.put(k, v = skyFind(qx, qz));
        return v;
    }

    private int[] skyFind(int qx, int qz) {
        if (parkour == null && !skyOff.contains(Chunk.key(qx, qz))) for (int k = 0; k < 6; k++) {
            int cx = qx * SC + 5 + (int) (Noise.hash3(seed ^ 0x5C1L, qx, k, qz) * (SC - 10)), cz = qz * SC + 5 + (int) (Noise.hash3(seed ^ 0x5C2L, qx, k, qz) * (SC - 10));
            int x = cx * 16 + 8, z = cz * 16 + 8;
            if (Math.hypot(x, z) < 360 || isAbyss(x + 80)) continue;
            boolean ok = true;
            for (int dz = -4; dz <= 4 && ok; dz++) for (int dx = -4; dx <= 4 && ok; dx++)
                ok = !hasIsle(cx + dx, cz + dz) && !hasTower(cx + dx, cz + dz) && height(x + dx * 16, z + dz * 16) <= 36 && volcanoNear(x + dx * 16, z + dz * 16) == null;
            if (ok) return new int[]{x, z, 1 + (int) (Noise.hash3(seed ^ 0x5C3L, qx, k, qz) * 4), qx, qz};
        }
        return new int[]{0, 0, 0, qx, qz};
    }

    /** O arquipelago que alcanca este ponto, ou null. */
    public int[] skyNear(int x, int z) {
        if (parkour != null || isAbyss(x)) return null;
        int[] v = skyCell(Chunk.floorDiv(x >> 4, SC), Chunk.floorDiv(z >> 4, SC));
        return v[2] > 0 && Math.abs(v[0] - x) < 64 && Math.abs(v[1] - z) < 64 ? v : null;
    }

    public boolean hasSky(int cx, int cz) {
        int[] v = skyNear(cx * 16 + 8, cz * 16 + 8);
        return v != null && v[0] >> 4 == cx && v[1] >> 4 == cz;
    }

    /** Mundos de antes da 4.5: nada de arquipelago em cima do que ja foi mexido. */
    String keepSkyOff(String saved, String[] chunkFiles) {
        if (chunkFiles != null) {
            java.util.HashSet<String> q = new java.util.HashSet<String>();
            for (String f : chunkFiles) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("(-?\\d+)[_.,](-?\\d+)").matcher(f);
                if (!m.find()) continue;
                int cx = Integer.parseInt(m.group(1)), cz = Integer.parseInt(m.group(2));
                for (int dz = -6; dz <= 6; dz += 6) for (int dx = -6; dx <= 6; dx += 6) {
                    int[] v = skyCell(Chunk.floorDiv(cx + dx, SC), Chunk.floorDiv(cz + dz, SC));
                    if (v[2] > 0 && Math.abs((v[0] >> 4) - cx) <= 6 && Math.abs((v[1] >> 4) - cz) <= 6) q.add(v[3] + "," + v[4]);
                }
            }
            StringBuilder b = new StringBuilder();
            for (String s : q) b.append(s).append(';');
            saved = b.toString();
        }
        for (String s : saved.split(";")) {
            int[] v = Extras.ints(s, 2);
            if (v != null) skyOff.add(Chunk.key(v[0], v[1]));
        }
        skyCells.clear();
        return saved;
    }

    /** {x, z do centro, chao} do vulcao que alcanca este ponto, ou null. */
    public int[] volcanoNear(int x, int z) {
        if (parkour != null || isAbyss(x)) return null;
        int qx = Chunk.floorDiv(x >> 4, VC), qz = Chunk.floorDiv(z >> 4, VC);
        int[] v = vLast;
        if (v == null || v[3] != qx || v[4] != qz) vLast = v = volcanoCell(qx, qz);
        return v[2] > 0 && Math.abs(v[0] - x) < 48 && Math.abs(v[1] - z) < 48 ? v : null;
    }

    /** Este chunk e o do centro do vulcao? */
    public boolean hasVolcano(int cx, int cz) {
        int[] v = volcanoNear(cx * 16 + 8, cz * 16 + 8);
        return v != null && v[0] >> 4 == cx && v[1] >> 4 == cz;
    }

    private int[] volcanoCell(int qx, int qz) {
        int cx = qx * VC + 4 + (int) (Noise.hash2(seed ^ 0x701CL, qx, qz) * (VC - 8)), cz = qz * VC + 4 + (int) (Noise.hash2(seed ^ 0x701DL, qx, qz) * (VC - 8));
        int x = cx * 16 + 8, z = cz * 16 + 8;
        int[] no = {x, z, 0, qx, qz};
        if (vOff.contains(Chunk.key(qx, qz)) || Math.hypot(x, z) < 320) return no;
        int e = height(x, z + Lands.VR + 6), b = Math.max(SEA + 3, Math.min(34, e));
        if (Math.abs(e - b) > 4 || height(x, z) > b + 12) return no;
        for (int k = 0; k < 8; k++) if (height(x + (int) (Math.cos(k * Math.PI / 4) * 24), z + (int) (Math.sin(k * Math.PI / 4) * 24)) > b + 12) return no;
        for (int dz = -3; dz <= 3; dz += 3) for (int dx = -3; dx <= 3; dx += 3) if (isVillage(cx + dx >> 2, cz + dz >> 2)) return no;
        return new int[]{x, z, b, qx, qz};
    }

    /** Torre dos Ventos: rara, em terreno quase plano e baixo o bastante para caber. */
    public boolean hasTower(int cx, int cz) {
        if (parkour != null || Noise.hash2(seed ^ 0x70E5L, cx, cz) >= 0.02 || isAbyss(cx * 16) || volcanoNear(cx * 16 + 8, cz * 16 + 8) != null) return false;
        int x = cx * 16, z = cz * 16, b = structBase(cx, cz);
        if (b < SEA + 2 || b > SEA + 8) return false;
        for (int k = 0; k < 4; k++) if (Math.abs(height(x + (k & 1) * 13 + 1, z + (k >> 1) * 13 + 1) - b) > 3) return false;
        if (Math.abs(height(x + 8, z - 1) - b) > 1) return false;
        return !(hasRuin(cx, cz) || hasTemple(cx, cz) || hasIgloo(cx, cz) || hasSwampHut(cx, cz) || hasHouse(cx, cz));
    }

    /** 4.3: Templo Gemeo, em terreno plano e alto o bastante para as quatro salas caberem embaixo. */
    public boolean hasTwin(int cx, int cz) {
        if (parkour != null || Noise.hash2(seed ^ 0x2717L, cx, cz) >= 0.02 || isAbyss(cx * 16) || volcanoNear(cx * 16 + 8, cz * 16 + 8) != null) return false;
        int x = cx * 16, z = cz * 16, b = structBase(cx, cz);
        if (b < SEA + 3 || b > SEA + 16) return false;
        for (int k = 0; k < 4; k++) if (Math.abs(height(x + (k & 1) * 15, z + (k >> 1) * 15) - b) > 2) return false;
        return !(hasTower(cx, cz) || hasRuin(cx, cz) || hasTemple(cx, cz) || hasIgloo(cx, cz) || hasSwampHut(cx, cz) || hasHouse(cx, cz));
    }

    public boolean hasAltar(int cx, int cz) {
        if (parkour != null || Noise.hash2(seed ^ 0xA17AL, cx, cz) >= 0.04 || isAbyss(cx * 16) || volcanoNear(cx * 16 + 8, cz * 16 + 8) != null) return false;
        int x = cx * 16 + 8, z = cz * 16 + 8, h = height(x, z);
        return h > SEA + 1 && h < 44 && biome(x, z) == DESERT && !hasTemple(cx, cz) && !hasRuin(cx, cz) && !hasTower(cx, cz) && !hasTwin(cx, cz) && !hasHouse(cx, cz);
    }

    public boolean hasTemple(int cx, int cz) {
        if (parkour != null || hasRuin(cx, cz)) return false;
        if (Noise.hash2(seed ^ 0x7E3BL, cx, cz) >= 0.05) return false;
        int x = cx * 16 + 8, z = cz * 16 + 8;
        int h = height(x, z);
        return biome(x, z) == DESERT && h > SEA + 1 && h < 44;
    }

    /** Iglu na neve, com bau, fornalha e bancada. */
    public boolean hasIgloo(int cx, int cz) {
        if (parkour != null || hasRuin(cx, cz) || hasTemple(cx, cz)) return false;
        if (Noise.hash2(seed ^ 0x1610L, cx, cz) >= 0.06) return false;
        int x = cx * 16 + 8, z = cz * 16 + 8;
        int h = height(x, z);
        return biome(x, z) == SNOWY && h > SEA + 1 && h < 44;
    }

    private void temple(Chunk c, int[] hm) {
        if (!hasTemple(c.cx, c.cz)) return;
        int base = hm[(8 + 2) * 20 + 8 + 2];
        for (int lz = 3; lz <= 13; lz++)
            for (int lx = 3; lx <= 13; lx++) {
                int d = Math.max(Math.abs(lx - 8), Math.abs(lz - 8)); // 0..5
                for (int y = base - 2; y <= base; y++) c.set(lx, y, lz, Blocks.SANDSTONE);
                for (int y = base + 1; y <= base + 8 && y < Chunk.H; y++) c.set(lx, y, lz, Blocks.AIR);
                // paredes ate 4 de altura e telhado em degraus
                if (d == 5) for (int y = base + 1; y <= base + 4; y++) c.set(lx, y, lz, Blocks.SANDSTONE);
                int roof = d == 0 ? base + 7 : base + 5 + (5 - d) / 2;
                for (int y = base + 5; y <= roof && y < Chunk.H; y++) c.set(lx, y, lz, Blocks.SANDSTONE);
            }
        // entrada e janelas
        for (int y = base + 1; y <= base + 3; y++) { c.set(8, y, 3, Blocks.AIR); c.set(7, y, 3, Blocks.AIR); }
        c.set(3, base + 3, 8, Blocks.GLASS);
        c.set(13, base + 3, 8, Blocks.GLASS);
        // pilares e detalhes coloridos
        c.set(8, base + 1, 11, Blocks.CHEST, LOOT_META);
        c.set(6, base + 1, 11, Blocks.TORCH);
        c.set(10, base + 1, 11, Blocks.TORCH);
        c.set(8, base, 8, Blocks.GOLD_BLOCK);
    }

    private void igloo(Chunk c, int[] hm) {
        if (!hasIgloo(c.cx, c.cz)) return;
        int base = hm[(8 + 2) * 20 + 8 + 2];
        for (int lz = 3; lz <= 13; lz++)
            for (int lx = 3; lx <= 13; lx++) {
                double dx = lx - 8, dz = lz - 8;
                for (int y = 0; y <= 5 && base + y < Chunk.H; y++) {
                    double r = Math.sqrt(dx * dx + dz * dz + (y * 1.3) * (y * 1.3));
                    if (y == 0) {
                        if (dx * dx + dz * dz <= 16) c.set(lx, base, lz, Blocks.SNOW);
                    } else if (r <= 4.3) c.set(lx, base + y, lz, r > 3.3 ? Blocks.SNOW : Blocks.AIR);
                }
            }
        c.set(8, base + 1, 4, Blocks.AIR);
        c.set(8, base + 2, 4, Blocks.AIR);
        c.set(8, base + 1, 5, Blocks.AIR);
        c.set(8, base + 2, 5, Blocks.AIR);
        c.set(6, base + 1, 10, Blocks.CHEST, LOOT_META);
        c.set(10, base + 1, 10, Blocks.FURNACE);
        c.set(10, base + 1, 7, Blocks.TABLE);
        c.set(6, base + 1, 7, Blocks.TORCH);
    }

    // ---------------------------------------------------------------- 3.5: Abismo de Brasa
    /** Altura do chao do Abismo: planaltos e vales com mar de lava. */
    public int abyssHeight(int x, int z) {
        double a = n1.fbm(x * 0.018 + 77, z * 0.018 - 31, 3), b = n2.fbm(x * 0.06, z * 0.06, 2);
        return 22 + (int) (a * 14 + b * 4);
    }

    private void abyss(Chunk c) {
        int x0 = c.cx * 16, z0 = c.cz * 16;
        for (int lz = 0; lz < 16; lz++)
            for (int lx = 0; lx < 16; lx++) {
                int x = x0 + lx, z = z0 + lz;
                int h = Math.max(4, Math.min(Chunk.H - 8, abyssHeight(x, z)));
                c.set(lx, 0, lz, Blocks.BEDROCK);
                for (int y = 1; y <= h; y++) {
                    int b = Blocks.EMBERSTONE;
                    double r = Noise.hash3(seed ^ 0xAB5L, x, y, z);
                    if (r < 0.014) b = Blocks.EMBER_ORE;
                    else if (r < 0.018 && y < 20) b = Blocks.GOLD_ORE;
                    else if (n3.noise3(x * 0.07, y * 0.1, z * 0.07) > 0.55) b = Blocks.BASALT;
                    c.set(lx, y, lz, b);
                }
                // cavernas por dentro
                for (int y = 6; y < h - 2; y++)
                    if (c1.noise3(x * 0.06, y * 0.09, z * 0.06) > 0.42) c.set(lx, y, lz, y <= ABYSS_LAVA - 4 ? Blocks.LAVA : Blocks.AIR);
                // mar de lava
                for (int y = h + 1; y <= ABYSS_LAVA; y++) c.set(lx, y, lz, Blocks.LAVA);
                if (h > ABYSS_LAVA && c.get(lx, h, lz) == Blocks.EMBERSTONE && bw.fbm(x * 0.05, z * 0.05, 2) > 0.25)
                    c.set(lx, h, lz, Blocks.ASH);
                // colunas de basalto com cristal luminoso no alto
                if (h > ABYSS_LAVA && Noise.hash2(seed ^ 0xBA5AL, x, z) < 0.006) {
                    int top = Math.min(Chunk.H - 3, h + 6 + (int) (Noise.hash2(seed ^ 0xBA5BL, x, z) * 14));
                    for (int y = h + 1; y <= top; y++) c.set(lx, y, lz, Blocks.BASALT);
                    c.set(lx, top + 1, lz, Blocks.GLOW_CRYSTAL);
                } else if (h > ABYSS_LAVA && Noise.hash2(seed ^ 0xC1A5L, x, z) < 0.004)
                    c.set(lx, h + 1, lz, Blocks.GLOW_CRYSTAL);
            }
    }

    // ---------------------------------------------------------------- 3.4: mina abandonada e cabana do pantano
    /** Altura do tunel da mina que passa por este chunk (ao longo de X), ou -1. */
    public int mineY(int cx, int cz) {
        if (parkour != null) return -1;
        int gx = cx >> 2;
        if (Noise.hash2(seed ^ 0x313EL, gx, cz) >= 0.09) return -1;
        if (dungeonSpawner(cx, cz) != null) return -1;
        int y = 14 + (int) (Noise.hash2(seed ^ 0x313FL, gx, cz) * 10);
        int surface = height(cx * 16 + 8, cz * 16 + 8);
        if (y > surface - 7 || y < LAVA_LEVEL + 3) return -1;
        return y;
    }

    private void mine(Chunk c) {
        int y = mineY(c.cx, c.cz);
        if (y < 0) return;
        long hs = seed ^ (c.cx * 73856093L + c.cz * 19349663L);
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 7; lz <= 9; lz++)
                for (int dy = 0; dy <= 2; dy++) c.set(lx, y + dy, lz, Blocks.AIR);
            // chao firme e trilho no meio (alguns faltando)
            for (int lz = 7; lz <= 9; lz++) if (!Blocks.SOLID[c.get(lx, y - 1, lz)]) c.set(lx, y - 1, lz, Blocks.PLANKS);
            if (Noise.hash2(hs, lx, 3) < 0.85) c.set(lx, y, 8, Blocks.RAIL, 1);
            // escoras de madeira a cada 4 blocos
            if ((c.cx * 16 + lx) % 4 == 0) {
                c.set(lx, y, 7, Blocks.FENCE);
                c.set(lx, y + 1, 7, Blocks.FENCE);
                c.set(lx, y, 9, Blocks.FENCE);
                c.set(lx, y + 1, 9, Blocks.FENCE);
                for (int lz = 7; lz <= 9; lz++) c.set(lx, y + 2, lz, Blocks.PLANKS);
                if (Noise.hash2(hs, lx, 5) < 0.4) c.set(lx, y + 1, 8, Blocks.TORCH);
            }
        }
        // bau de tesouro num nicho, em parte dos trechos
        if (Noise.hash2(hs, 9, 9) < 0.45) {
            c.set(6, y, 10, Blocks.AIR);
            c.set(6, y + 1, 10, Blocks.AIR);
            c.set(6, y, 10, Blocks.CHEST, LOOT_META);
        }
    }

    public boolean hasSwampHut(int cx, int cz) {
        if (parkour != null || hasRuin(cx, cz) || hasTemple(cx, cz) || hasIgloo(cx, cz)) return false;
        if (Noise.hash2(seed ^ 0x5A4BL, cx, cz) >= 0.08) return false;
        int x = cx * 16 + 8, z = cz * 16 + 8;
        int h = height(x, z);
        return biome(x, z) == SWAMP && h < 44;
    }

    /** Cabana de madeira sobre palafitas no pantano, com bau. */
    private void swampHut(Chunk c, int[] hm) {
        if (!hasSwampHut(c.cx, c.cz)) return;
        int base = Math.max(hm[(8 + 2) * 20 + 8 + 2], SEA) + 3;
        if (base + 5 >= Chunk.H) return;
        // palafitas ate o fundo
        int[][] st = {{5, 5}, {11, 5}, {5, 11}, {11, 11}};
        for (int[] s : st)
            for (int y = base - 1; y > 1 && (y >= base - 1 || !Blocks.SOLID[c.get(s[0], y, s[1])]); y--) c.set(s[0], y, s[1], Blocks.LOG);
        for (int lz = 5; lz <= 11; lz++)
            for (int lx = 5; lx <= 11; lx++) {
                c.set(lx, base, lz, Blocks.PLANKS);
                boolean wall = lx == 5 || lx == 11 || lz == 5 || lz == 11;
                for (int y = base + 1; y <= base + 3; y++) c.set(lx, y, lz, wall ? Blocks.PLANKS : Blocks.AIR);
                c.set(lx, base + 4, lz, Blocks.LOG);
            }
        // porta, janelas, varanda e escada de madeira (degraus de tabua)
        c.set(8, base + 1, 5, Blocks.AIR);
        c.set(8, base + 2, 5, Blocks.AIR);
        c.set(5, base + 2, 8, Blocks.GLASS);
        c.set(11, base + 2, 8, Blocks.GLASS);
        for (int lx = 6; lx <= 10; lx++) c.set(lx, base, 4, Blocks.PLANKS);
        for (int i = 1; i <= 3; i++) if (base - i > 1) c.set(8, base - i, 4 - i, Blocks.PLANKS);
        c.set(9, base + 1, 10, Blocks.CHEST, LOOT_META);
        c.set(7, base + 1, 10, Blocks.TABLE);
        c.set(10, base + 3, 7, Blocks.LANTERN);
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
            if (y < 32 && Noise.hash3(seed ^ 0xE3E1L, x, y, z) < 0.0025) return Blocks.EMERALD_ORE;
            if (y > 7 && y < 44 && Noise.hash3(seed ^ 0xF055L, x, y, z) < 0.0016) return Blocks.FOSSIL;
            if (y < 50 && Noise.hash3(seed ^ 0xC0F1L, x >> 1, y >> 1, z >> 1) < 0.026
                    && Noise.hash3(seed ^ 0xC0F2L, x, y, z) < 0.6) return Blocks.COPPER_ORE;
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
