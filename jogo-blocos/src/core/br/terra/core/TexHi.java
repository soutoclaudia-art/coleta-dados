package br.terra.core;

import java.util.Random;

/**
 * Atlas final em 32px por bloco. Amplia o desenho base de 16px e redesenha em 32px
 * os blocos que mais aparecem na tela (terreno, madeira, minerios, tijolos, agua).
 */
final class TexHi {
    private static final int T = Tex.TILE, S = Tex.SIZE, N = Tex.PER_ROW;
    private final int[] px = new int[S * S];
    private final Random rnd = new Random(4242);

    /** 3.7: 0 primavera, 1 verao (cores normais), 2 outono, 3 inverno. */
    public static volatile int season = 1;

    /** Muda so os pixels verdes do gramado, das folhas e do capim. */
    private void seasonTint() {
        int se = season;
        if (se == 1) return;
        int[] tiles = {Tex.GRASS_TOP, Tex.GRASS_SIDE, Tex.LEAVES, Tex.TALL_GRASS, Tex.LEAF};
        for (int t : tiles) {
            boolean leaf = t == Tex.LEAVES || t == Tex.LEAF;
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) {
                    int c = get(t, x, y), r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                    if ((c >>> 24) == 0 || g <= r || g <= b) continue;
                    float lum = g / 178f, v = vnoise(x, y, 8, 77);
                    if (se == 0) {
                        if (leaf && hash(x / 2, y / 2, 91) < 0.10f) c = shade(rgb(250, 176, 206), 0.8f + v * 0.3f);
                        else c = mix(c, shade(rgb(132, 214, 84), lum), 0.35f);
                    } else if (se == 2) {
                        int a = v < 0.36f ? rgb(206, 84, 34) : v < 0.62f ? rgb(226, 138, 40) : rgb(214, 176, 58);
                        c = leaf ? mix(c, shade(a, lum * 1.25f), 0.88f) : mix(c, shade(rgb(178, 160, 72), lum), 0.6f);
                    } else c = leaf ? mix(c, shade(rgb(206, 220, 226), lum * 1.15f), 0.6f) : mix(c, shade(rgb(176, 196, 176), lum), 0.6f);
                    set(t, x, y, c);
                }
        }
    }

    static int[] build(int[] lo) {
        TexHi h = new TexHi();
        h.upscale(lo);
        h.draw();
        h.seasonTint();
        return h.px;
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

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return rgb(r, g, bl);
    }

    private void set(int tile, int x, int y, int c) {
        x = ((x % T) + T) % T;
        y = ((y % T) + T) % T;
        px[((tile / N) * T + y) * S + (tile % N) * T + x] = c;
    }

    private int get(int tile, int x, int y) {
        x = ((x % T) + T) % T;
        y = ((y % T) + T) % T;
        return px[((tile / N) * T + y) * S + (tile % N) * T + x];
    }

    private static float hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    /** Ruido de valor que repete a cada T pixels (o bloco emenda sem costura). cells divide T. */
    private static float vnoise(float x, float y, int cells, int seed) {
        float gx = x * cells / T, gy = y * cells / T;
        int x0 = (int) Math.floor(gx), y0 = (int) Math.floor(gy);
        float fx = gx - x0, fy = gy - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        int ax = ((x0 % cells) + cells) % cells, ay = ((y0 % cells) + cells) % cells;
        int bx = (ax + 1) % cells, by = (ay + 1) % cells;
        float a = hash(ax, ay, seed), b = hash(bx, ay, seed), c = hash(ax, by, seed), d = hash(bx, by, seed);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy;
    }

    private static float fbm(float x, float y, int seed) {
        return vnoise(x, y, 4, seed) * 0.5f + vnoise(x, y, 8, seed + 7) * 0.3f + vnoise(x, y, 16, seed + 13) * 0.2f;
    }

    private float jitter(float amt) { return 1f - amt + rnd.nextFloat() * amt * 2; }

    // ---------------------------------------------------------------- ampliacao
    private void upscale(int[] lo) {
        int L = Tex.LS;
        for (int y = 0; y < S; y++)
            for (int x = 0; x < S; x++) px[y * S + x] = lo[(y / 2) * L + x / 2];
        // detalhe fino nos blocos ampliados (nao nos icones, que ficam nitidos)
        for (int tile = 0; tile < 60; tile++) {
            for (int y = 0; y < T; y++)
                for (int x = 0; x < T; x++) {
                    int c = get(tile, x, y);
                    if ((c >>> 24) == 0) continue;
                    set(tile, x, y, shade(c, 0.96f + hash(x, y, tile) * 0.08f));
                }
        }
    }

    // ---------------------------------------------------------------- blocos em 32px
    private void draw() {
        dirt(Tex.DIRT, 0);
        grassTop(Tex.GRASS_TOP);
        grassSide(Tex.GRASS_SIDE);
        stone(Tex.STONE, 11);
        cobble(Tex.COBBLE);
        sand(Tex.SAND);
        gravel(Tex.GRAVEL);
        logSide(Tex.LOG_SIDE);
        logTop(Tex.LOG_TOP);
        planks(Tex.PLANKS);
        leaves(Tex.LEAVES);
        water(Tex.WATER);
        ore(Tex.COAL_ORE, rgb(38, 38, 44), rgb(70, 70, 78), 1);
        ore(Tex.IRON_ORE, rgb(216, 160, 120), rgb(240, 200, 165), 2);
        ore(Tex.GOLD_ORE, rgb(245, 200, 45), rgb(255, 240, 140), 3);
        ore(Tex.DIAMOND_ORE, rgb(70, 220, 215), rgb(200, 255, 250), 4);
        ore(Tex.COPPER_ORE, rgb(214, 120, 72), rgb(245, 170, 120), 5);
        bricks(Tex.BRICK);
        stoneBricks(Tex.STONE_BRICK);
        snow(Tex.SNOW);
        bedrock(Tex.BEDROCK);
        sun(Tex.SUN);
        moon(Tex.MOON);
        for (int p = 0; p < 8; p++) moonPhase(Tex.MOON_PH + p, p);
        smoke(Tex.SMOKE);
        if (contrast) {
            mark(Tex.COAL_ORE, rgb(10, 10, 10), 0);
            mark(Tex.IRON_ORE, rgb(255, 255, 255), 1);
            mark(Tex.GOLD_ORE, rgb(255, 230, 0), 2);
            mark(Tex.DIAMOND_ORE, rgb(0, 230, 255), 3);
            mark(Tex.COPPER_ORE, rgb(255, 120, 0), 4);
            mark(Tex.EMERALD_ORE, rgb(0, 200, 60), 5);
        }
    }

    /** 3.3: minerios em alto contraste (daltonismo): simbolo com forma propria e contorno preto. */
    public static boolean contrast;

    private boolean markShape(int shape, int x, int y) {
        float dx = x + 0.5f - T / 2f, dy = y + 0.5f - T / 2f, ax = Math.abs(dx), ay = Math.abs(dy);
        switch (shape) {
            case 0: return ax < 6 && ay < 6;                                   // quadrado
            case 1: return (ax < 2.5f && ay < 8) || (ay < 2.5f && ax < 8);     // cruz
            case 2: return dy > -7 && dy < 6 && ax < (dy + 7) * 0.62f;         // triangulo
            case 3: return ax + ay < 8.5f;                                     // losango
            case 4: return Math.abs(ax - ay) < 2.2f && ax < 8;                 // xis
            default: { float r = (float) Math.sqrt(dx * dx + dy * dy); return r < 8 && r > 4; } // anel
        }
    }

    private void mark(int tile, int color, int shape) {
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                if (markShape(shape, x, y)) set(tile, x, y, color);
                else if (markShape(shape, x - 1, y) || markShape(shape, x + 1, y) || markShape(shape, x, y - 1) || markShape(shape, x, y + 1))
                    set(tile, x, y, 0xFF000000);
            }
    }

    /** Lua com a parte escura conforme a fase: 1-3 minguando, 4 nova, 5-7 crescendo. */
    private void moonPhase(int tile, int p) {
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) set(tile, x, y, get(Tex.MOON, x, y));
        if (p == 0) return;
        float lit = p <= 4 ? 1f - p / 4f : (p - 4) / 4f; // fracao iluminada
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                if ((get(tile, x, y) >>> 24) == 0) continue;
                float u = (x + 0.5f - 8) / 16f; // 0..1 dentro da lua
                boolean dark = p < 4 ? u < 1f - lit : (p == 4 || u > lit);
                if (dark) set(tile, x, y, 0x50303850);
            }
    }

    private void clearTile(int tile) {
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) set(tile, x, y, 0);
    }

    private void sun(int tile) {
        clearTile(tile);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float dx = Math.abs(x + 0.5f - T / 2f), dy = Math.abs(y + 0.5f - T / 2f);
                float d = Math.max(dx, dy); // sol quadrado, estilo blocos
                if (d < 9) set(tile, x, y, mix(rgb(255, 252, 220), rgb(255, 236, 140), d / 9f));
                else if (d < 13 && ((x + y) & 1) == 0) set(tile, x, y, rgb(255, 214, 90));
            }
    }

    private void moon(int tile) {
        clearTile(tile);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float dx = Math.abs(x + 0.5f - T / 2f), dy = Math.abs(y + 0.5f - T / 2f);
                if (Math.max(dx, dy) >= 8) continue;
                float v = fbm(x, y, 1400);
                int c = shade(rgb(226, 230, 240), 0.86f + v * 0.18f);
                set(tile, x, y, c);
            }
        int[][] craters = {{12, 13, 2}, {19, 18, 2}, {15, 20, 1}, {20, 12, 1}};
        for (int[] cr : craters)
            for (int y = -cr[2]; y <= cr[2]; y++)
                for (int x = -cr[2]; x <= cr[2]; x++) set(tile, cr[0] + x, cr[1] + y, rgb(170, 176, 192));
    }

    private void smoke(int tile) {
        clearTile(tile);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float dx = x + 0.5f - T / 2f, dy = y + 0.5f - T / 2f;
                float d = (float) Math.sqrt(dx * dx + dy * dy) / (T / 2f) + (fbm(x, y, 1500) - 0.5f) * 0.5f;
                if (d < 0.8f) set(tile, x, y, shade(rgb(170, 170, 176), 1.05f - d * 0.3f));
            }
    }

    private void dirt(int tile, int seed) {
        int base = rgb(140, 94, 58);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float v = fbm(x, y, 100 + seed);
                set(tile, x, y, shade(base, 0.78f + v * 0.38f + (hash(x, y, 5) - 0.5f) * 0.06f));
            }
        // pedrinhas e torroes
        for (int i = 0; i < 14; i++) {
            int cx = rnd.nextInt(T), cy = rnd.nextInt(T);
            boolean light = rnd.nextBoolean();
            int c = light ? rgb(176, 128, 86) : rgb(98, 64, 38);
            set(tile, cx, cy, c);
            if (rnd.nextFloat() < 0.6f) set(tile, cx + 1, cy, shade(c, 0.92f));
            if (rnd.nextFloat() < 0.4f) set(tile, cx, cy + 1, shade(c, 0.85f));
        }
    }

    private void grassTop(int tile) {
        int base = rgb(92, 178, 66);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float v = fbm(x, y, 200);
                set(tile, x, y, shade(base, 0.8f + v * 0.34f));
            }
        // folhinhas: tracos curtos claros e escuros
        for (int i = 0; i < 140; i++) {
            int cx = rnd.nextInt(T), cy = rnd.nextInt(T), len = 2 + rnd.nextInt(3);
            int c = rnd.nextFloat() < 0.5f ? rgb(126, 212, 92) : rgb(62, 140, 50);
            int dx = rnd.nextInt(3) - 1;
            for (int k = 0; k < len; k++) set(tile, cx + (k * dx) / 2, cy - k, shade(c, jitter(0.06f)));
        }
    }

    private void grassSide(int tile) {
        dirt(tile, 3);
        int grass = rgb(92, 178, 66);
        for (int x = 0; x < T; x++) {
            int h = 6 + (int) (vnoise(x, 0, 8, 300) * 5) + (hash(x, 1, 301) < 0.18f ? 2 + (int) (hash(x, 2, 302) * 4) : 0);
            for (int y = 0; y < h; y++) {
                float v = fbm(x, y, 310);
                int c = shade(grass, 0.78f + v * 0.34f);
                if (y == h - 1) c = shade(grass, 0.68f); // borda inferior mais escura
                set(tile, x, y, c);
            }
            set(tile, x, h, shade(get(tile, x, h), 0.8f)); // sombra da grama na terra
        }
    }

    private void stone(int tile, int seed) {
        int base = rgb(128, 131, 138);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float v = fbm(x, y, 400 + seed);
                float v2 = vnoise(x, y, 16, 450 + seed);
                set(tile, x, y, shade(base, 0.82f + v * 0.3f + (v2 - 0.5f) * 0.08f));
            }
        // rachaduras
        for (int i = 0; i < 5; i++) {
            int x = rnd.nextInt(T), y = rnd.nextInt(T), len = 4 + rnd.nextInt(7);
            int dx = rnd.nextBoolean() ? 1 : -1;
            for (int k = 0; k < len; k++) {
                set(tile, x, y, shade(get(tile, x, y), 0.72f));
                set(tile, x, y - 1, shade(get(tile, x, y - 1), 1.08f));
                if (rnd.nextFloat() < 0.6f) x += dx;
                else y += rnd.nextBoolean() ? 1 : -1;
            }
        }
        for (int i = 0; i < 10; i++) set(tile, rnd.nextInt(T), rnd.nextInt(T), rgb(168, 172, 180));
    }

    private void cobble(int tile) {
        int n = 10;
        float[] cx = new float[n], cy = new float[n], tone = new float[n];
        for (int i = 0; i < n; i++) {
            cx[i] = rnd.nextFloat() * T;
            cy[i] = rnd.nextFloat() * T;
            tone[i] = 0.88f + rnd.nextFloat() * 0.22f;
        }
        int base = rgb(150, 152, 158), mortar = rgb(92, 94, 100);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float d1 = 1e9f, d2 = 1e9f;
                int best = 0;
                for (int i = 0; i < n; i++)
                    for (int oy = -1; oy <= 1; oy++)
                        for (int ox = -1; ox <= 1; ox++) {
                            float dx = x + 0.5f - (cx[i] + ox * T), dy = y + 0.5f - (cy[i] + oy * T);
                            float d = (float) Math.sqrt(dx * dx + dy * dy);
                            if (d < d1) {
                                d2 = d1;
                                d1 = d;
                                best = i;
                            } else if (d < d2) d2 = d;
                        }
                float edge = d2 - d1;
                int c;
                if (edge < 1.1f) c = shade(mortar, jitter(0.1f));
                else {
                    // pedra arredondada: mais clara no alto/esquerda
                    float dx = x + 0.5f - cx[best], dy = y + 0.5f - cy[best];
                    while (dx > T / 2f) dx -= T;
                    while (dx < -T / 2f) dx += T;
                    while (dy > T / 2f) dy -= T;
                    while (dy < -T / 2f) dy += T;
                    float lit = 1.04f - (dx + dy) * 0.01f - (edge < 2.2f ? 0.08f : 0);
                    c = shade(base, tone[best] * lit * (0.94f + fbm(x, y, 500) * 0.12f));
                }
                set(tile, x, y, c);
            }
    }

    private void sand(int tile) {
        int base = rgb(234, 216, 152);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float v = fbm(x, y, 600);
                float rip = (float) Math.sin((y + v * 6) * 0.78f) * 0.025f;
                set(tile, x, y, shade(base, 0.9f + v * 0.12f + rip + (hash(x, y, 601) - 0.5f) * 0.07f));
            }
    }

    private void gravel(int tile) {
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) set(tile, x, y, shade(rgb(96, 90, 86), jitter(0.08f)));
        for (int i = 0; i < 46; i++) {
            float cx = rnd.nextFloat() * T, cy = rnd.nextFloat() * T, r = 1.6f + rnd.nextFloat() * 2.6f;
            int[] tones = {rgb(150, 144, 138), rgb(124, 116, 110), rgb(170, 160, 150), rgb(110, 104, 100), rgb(140, 128, 112)};
            int c = tones[rnd.nextInt(tones.length)];
            for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++)
                for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
                    float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
                    if (dx * dx + dy * dy > r * r) continue;
                    float lit = 1.08f - (dx + dy) / r * 0.12f;
                    set(tile, x, y, shade(c, lit * jitter(0.04f)));
                }
        }
    }

    private void logSide(int tile) {
        int bark = rgb(112, 76, 46);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float col = vnoise(x, 0, 8, 700);
                float streak = vnoise(x, y, 4, 701) * 0.5f + vnoise(x * 2, y * 0.5f, 8, 702) * 0.5f;
                float groove = ((x + col * 6) % 6) / 6f;
                float f = 0.82f + streak * 0.25f;
                if (groove < 0.22f) f *= 0.66f;
                else if (groove < 0.34f) f *= 0.84f;
                set(tile, x, y, shade(bark, f * jitter(0.03f)));
            }
    }

    private void logTop(int tile) {
        int wood = rgb(212, 168, 100), bark = rgb(112, 76, 46);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float dx = x + 0.5f - T / 2f, dy = y + 0.5f - T / 2f;
                float edge = Math.max(Math.abs(dx), Math.abs(dy));
                if (edge > T / 2f - 2.5f) {
                    set(tile, x, y, shade(bark, jitter(0.08f)));
                    continue;
                }
                float d = (float) Math.sqrt(dx * dx + dy * dy) + fbm(x, y, 710) * 1.4f;
                float ring = (float) Math.sin(d * 1.45f) * 0.5f + 0.5f;
                set(tile, x, y, shade(wood, 0.8f + ring * 0.18f + (hash(x, y, 711) - 0.5f) * 0.05f));
            }
    }

    private void planks(int tile) {
        int plank = rgb(200, 156, 94);
        for (int y = 0; y < T; y++) {
            int board = y / 8, yy = y % 8;
            float tone = 0.9f + hash(board, 0, 800) * 0.16f;
            int joint = (int) (hash(board, 1, 801) * T);
            for (int x = 0; x < T; x++) {
                float grain = (float) Math.sin((x + fbm(x, y, 802) * 9) * 0.45f + board * 2.3f) * 0.05f;
                float f = tone + grain + (hash(x, y, 803) - 0.5f) * 0.04f;
                if (yy == 7) f = 0.58f;
                else if (yy == 0) f *= 1.08f;
                else if (yy == 6) f *= 0.88f;
                int dxj = ((x - joint) % T + T) % T;
                if (dxj == 0 && yy != 7) f = 0.62f;
                else if (dxj == 1 && yy != 7) f *= 1.06f;
                set(tile, x, y, shade(plank, f));
            }
            // pregos perto da emenda
            if (yy == 3) {
                set(tile, joint + 2, y, rgb(90, 70, 50));
                set(tile, joint - 2, y, rgb(90, 70, 50));
            }
        }
    }

    private void leaves(int tile) {
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) set(tile, x, y, shade(rgb(36, 100, 38), jitter(0.12f)));
        for (int i = 0; i < 90; i++) {
            float cx = rnd.nextFloat() * T, cy = rnd.nextFloat() * T;
            float rx = 1.4f + rnd.nextFloat() * 1.6f, ry = 1f + rnd.nextFloat() * 1.2f;
            int[] tones = {rgb(66, 160, 62), rgb(80, 178, 70), rgb(52, 138, 52), rgb(104, 196, 86)};
            int c = tones[rnd.nextInt(tones.length)];
            for (int y = (int) (cy - ry - 1); y <= cy + ry + 1; y++)
                for (int x = (int) (cx - rx - 1); x <= cx + rx + 1; x++) {
                    float dx = (x + 0.5f - cx) / rx, dy = (y + 0.5f - cy) / ry;
                    if (dx * dx + dy * dy > 1) continue;
                    set(tile, x, y, shade(c, (1.08f - dy * 0.12f) * jitter(0.04f)));
                }
        }
    }

    private void water(int tile) {
        int base = rgb(44, 110, 222);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float v = fbm(x, y, 900);
                float w = (float) Math.sin((x * 0.4f + y * 0.2f) + v * 5f);
                float f = 0.88f + v * 0.16f + (w > 0.8f ? 0.22f : 0);
                set(tile, x, y, shade(base, f));
            }
    }

    private void ore(int tile, int c, int hi, int seed) {
        stone(tile, seed * 31);
        int clusters = 5;
        for (int k = 0; k < clusters; k++) {
            int cx = 3 + rnd.nextInt(T - 6), cy = 3 + rnd.nextInt(T - 6);
            int n = 4 + rnd.nextInt(5);
            int x = cx, y = cy;
            for (int i = 0; i < n; i++) {
                set(tile, x - 1, y + 1, shade(get(tile, x - 1, y + 1), 0.7f)); // sombra
                set(tile, x, y, shade(c, jitter(0.08f)));
                set(tile, x + 1, y, shade(c, 0.85f));
                if (rnd.nextFloat() < 0.5f) set(tile, x, y - 1, hi);
                x += rnd.nextInt(3) - 1;
                y += rnd.nextInt(3) - 1;
            }
        }
    }

    private void bricks(int tile) {
        int brick = rgb(186, 76, 58), mortar = rgb(196, 190, 180);
        for (int y = 0; y < T; y++) {
            int row = y / 8, yy = y % 8;
            for (int x = 0; x < T; x++) {
                int xx = (x + (row % 2) * 8) % 16;
                int c;
                if (yy >= 6 || xx >= 15) c = shade(mortar, jitter(0.05f));
                else {
                    int id = ((x + (row % 2) * 8) / 16) + row * 4;
                    float f = 0.86f + hash(id, 0, 1000) * 0.22f + (hash(x, y, 1001) - 0.5f) * 0.07f;
                    if (yy == 0) f *= 1.08f;
                    if (yy == 5) f *= 0.86f;
                    c = shade(brick, f);
                }
                set(tile, x, y, c);
            }
        }
    }

    private void stoneBricks(int tile) {
        int stoneC = rgb(132, 135, 142), mortar = rgb(80, 83, 90);
        for (int y = 0; y < T; y++) {
            int row = y / 16, yy = y % 16;
            for (int x = 0; x < T; x++) {
                int xx = (x + row * 16) % 32;
                int c;
                if (yy >= 15 || xx == 31) c = mortar;
                else {
                    float f = 0.9f + fbm(x, y, 1100) * 0.16f;
                    if (yy == 0 || xx == 0) f *= 1.1f;
                    if (yy == 14 || xx == 30) f *= 0.82f;
                    c = shade(stoneC, f);
                }
                set(tile, x, y, c);
            }
        }
    }

    private void snow(int tile) {
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float v = fbm(x, y, 1200);
                set(tile, x, y, mix(rgb(250, 252, 255), rgb(208, 226, 246), v * 0.6f));
            }
    }

    private void bedrock(int tile) {
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float v = fbm(x, y, 1300);
                set(tile, x, y, shade(rgb(70, 70, 76), 0.5f + v * 0.8f + (hash(x, y, 1301) - 0.5f) * 0.2f));
            }
    }

    /** Ponto de extensao para blocos futuros; mantem a ordem do gerador estavel. */
    private void snowSideless() { }

    // ---------------------------------------------------------------- mipmaps
    /**
     * Niveis menores do atlas, reduzidos bloco a bloco (sem misturar blocos vizinhos) ate 1px por bloco;
     * dai para baixo, o atlas inteiro. Pixels transparentes ficam fora da media de cor.
     */
    static int[][] mipmaps(int[] base) {
        java.util.ArrayList<int[]> levels = new java.util.ArrayList<int[]>();
        levels.add(base);
        int size = S;
        int[] cur = base;
        while (size > 1) {
            int ns = size / 2;
            int[] nx = new int[ns * ns];
            for (int y = 0; y < ns; y++)
                for (int x = 0; x < ns; x++) {
                    int r = 0, g = 0, b = 0, n = 0;
                    for (int k = 0; k < 4; k++) {
                        int c = cur[(y * 2 + k / 2) * size + x * 2 + (k % 2)];
                        if ((c >>> 24) < 128) continue;
                        r += (c >> 16) & 255;
                        g += (c >> 8) & 255;
                        b += c & 255;
                        n++;
                    }
                    nx[y * ns + x] = n >= 2 ? (0xFF000000 | (r / n) << 16 | (g / n) << 8 | (b / n)) : 0;
                }
            levels.add(nx);
            cur = nx;
            size = ns;
        }
        return levels.toArray(new int[0][]);
    }
}
