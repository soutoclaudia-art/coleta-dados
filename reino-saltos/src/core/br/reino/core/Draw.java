package br.reino.core;

/** Desenha uma fase: cenario em camadas, blocos, itens, inimigos, jogadores e efeitos. */
public final class Draw {
    private Draw() {}

    static final int[] SKY_TOP = {
        Art.rgb(92, 170, 252), Art.rgb(110, 150, 230), Art.rgb(22, 20, 40), Art.rgb(90, 150, 250),
        Art.rgb(110, 196, 170), Art.rgb(60, 80, 74), Art.rgb(140, 190, 250), Art.rgb(36, 16, 36)
    };
    static final int[] SKY_BOT = {
        Art.rgb(200, 236, 255), Art.rgb(250, 214, 170), Art.rgb(58, 46, 86), Art.rgb(255, 236, 250),
        Art.rgb(220, 250, 200), Art.rgb(136, 150, 108), Art.rgb(232, 246, 255), Art.rgb(120, 40, 46)
    };

    private static float mod(float a, float m) {
        float r = a % m;
        return r < 0 ? r + m : r;
    }

    /** Camada repetida de um sprite de cenario. */
    private static void layer(Batch b, int id, float camX, float par, float spacing, float y, int color, float jitter) {
        float off = mod(camX * par, spacing);
        int first = (int) Math.floor(camX * par / spacing);
        for (int i = -1; i * spacing - off < b.vw + spacing; i++) {
            int k = first + i;
            float jy = jitter == 0 ? 0 : ((k * 37 % 5) - 2) * jitter;
            b.draw(id, Math.round(i * spacing - off + ((k * 53) % 7) * 3), Math.round(y + jy), false, color);
        }
    }

    /** Faixa continua (256 px) repetida; opcionalmente preenche ate o chao da tela com a cor do corpo. */
    private static void band(Batch b, int id, float camX, float par, float y, int color, boolean fill) {
        int w = Art.rw[id], h = Art.rh[id];
        float off = mod(camX * par, w);
        int yy = Math.round(y);
        for (float x = -off; x < b.vw; x += w) b.draw(id, Math.round(x), yy, false, color);
        if (fill && yy + h < Batch.VH) b.rect(0, yy + h, b.vw, Batch.VH - yy - h, Art.shadeColor(color, Art.BODY / 255f));
    }

    /** Neblina: degrade da cor do ceu por cima das camadas distantes (profundidade). */
    private static void haze(Batch b, float y, float h, int sky, int alpha) {
        b.grad(0, Math.round(y), b.vw, Math.round(h), sky & 0x00FFFFFF, (alpha << 24) | (sky & 0x00FFFFFF));
    }

    public static void glowAt(Batch b, float x, float y, float r, int argb) { glow(b, x, y, r, argb); }

    private static void glow(Batch b, float x, float y, float r, int argb) {
        b.drawScaled(Art.GLOW, x - r, y - r, r * 2, r * 2, false, false, argb);
    }

    public static void background(Batch b, int theme, float camX, float camY, float t) {
        b.grad(0, 0, b.vw, Batch.VH, SKY_TOP[theme], SKY_BOT[theme]);
        float vy = camY * 0.15f;
        int skyB = SKY_BOT[theme];
        switch (theme) {
            case 0: // campo: sol, montanhas azuladas, colinas, arbustos
                glow(b, b.vw - 70, 46, 60, Art.argb(120, 255, 250, 210));
                glow(b, b.vw - 70, 46, 16, Art.argb(255, 255, 255, 230));
                layer(b, Art.CLOUD_BG, camX + t * 4, 0.05f, 150, 22 - vy, 0xE6FFFFFF, 8);
                band(b, Art.RIDGE_FAR, camX, 0.08f, 104 - vy, Art.rgb(150, 190, 215), true);
                haze(b, 104 - vy, 60, skyB, 150);
                layer(b, Art.CLOUD_BG, camX + t * 9, 0.12f, 110, 70 - vy, 0xFFFFFFFF, 10);
                band(b, Art.RIDGE_MID, camX, 0.22f, 146 - vy, Art.rgb(120, 200, 120), true);
                haze(b, 150 - vy, 30, skyB, 80);
                layer(b, Art.HILL, camX, 0.38f, 170, 160 - vy, Art.rgb(96, 186, 100), 0);
                layer(b, Art.BUSH, camX, 0.6f, 110, 192 - vy, Art.rgb(70, 160, 70), 0);
                break;
            case 1: // colinas ao entardecer
                glow(b, b.vw * 0.3f, 128 - vy, 90, Art.argb(140, 255, 190, 120));
                glow(b, b.vw * 0.3f, 128 - vy, 20, Art.argb(255, 255, 230, 170));
                layer(b, Art.CLOUD_BG, camX + t * 10, 0.06f, 140, 26, 0xD0FFE0D0, 8);
                band(b, Art.RIDGE_FAR, camX, 0.07f, 100 - vy, Art.rgb(190, 140, 170), true);
                haze(b, 100 - vy, 70, skyB, 160);
                layer(b, Art.MOUNTAIN, camX, 0.15f, 120, 120 - vy, Art.rgb(186, 150, 140), 0);
                band(b, Art.RIDGE_MID, camX, 0.3f, 158 - vy, Art.rgb(206, 186, 96), true);
                layer(b, Art.BUSH, camX, 0.6f, 130, 192 - vy, Art.rgb(170, 160, 70), 0);
                break;
            case 2: { // caverna: rochas em camadas e cristais que brilham
                band(b, Art.CAVE_TOP, camX, 0.1f, -4 - vy * 0.5f, Art.rgb(40, 36, 66), false);
                band(b, Art.CAVE_BOT, camX, 0.1f, 150 - vy * 0.5f, Art.rgb(40, 36, 66), true);
                for (int i = 0; i < 7; i++) {
                    float x = mod(i * 97 - camX * 0.25f, b.vw + 60) - 30;
                    float y = 60 + (i * 41) % 100;
                    float a = 0.5f + 0.5f * (float) Math.sin(t * 2 + i);
                    int col = i % 2 == 0 ? Art.argb((int) (60 + 60 * a), 120, 200, 255) : Art.argb((int) (60 + 60 * a), 200, 140, 255);
                    glow(b, x, y, 18, col);
                    b.draw(Art.SPARKLE, Math.round(x - 4), Math.round(y - 4), false, Art.argb((int) (140 + 110 * a), 220, 240, 255));
                }
                band(b, Art.CAVE_TOP, camX, 0.3f, 6 - vy, Art.rgb(62, 58, 96), false);
                layer(b, Art.PILLAR, camX, 0.3f, 170, 140 - vy, Art.rgb(56, 52, 90), 0);
                band(b, Art.CAVE_BOT, camX, 0.3f, 176 - vy, Art.rgb(62, 58, 96), true);
                // poeira flutuando
                for (int i = 0; i < 16; i++) {
                    float x = mod(i * 61 + t * 6 - camX * 0.4f, b.vw), y = mod(i * 37 - t * 4, Batch.VH);
                    b.rect(Math.round(x), Math.round(y), 1, 1, 0x60C0D0FF);
                }
                break;
            }
            case 3: // ceu: mar de nuvens em camadas
                glow(b, 80, 40, 70, Art.argb(110, 255, 255, 220));
                layer(b, Art.CLOUD_BG, camX + t * 4, 0.06f, 90, 30, 0xC8FFFFFF, 10);
                band(b, Art.CLOUDBANK, camX + t * 3, 0.08f, 140 - vy, 0xFFE8E4FF, true);
                layer(b, Art.CLOUD_BG, camX + t * 8, 0.2f, 120, 100 - vy, 0xFFF4F0FF, 14);
                band(b, Art.CLOUDBANK, camX + t * 6, 0.22f, 178 - vy, 0xFFFFFFFF, true);
                break;
            case 4: { // floresta: fileiras de arvores, raios de sol, polen
                band(b, Art.FORESTLINE, camX, 0.1f, 92 - vy, Art.rgb(150, 210, 170), true);
                haze(b, 92 - vy, 70, skyB, 170);
                band(b, Art.FORESTLINE, camX, 0.22f, 116 - vy, Art.rgb(96, 170, 110), true);
                haze(b, 130 - vy, 40, skyB, 90);
                layer(b, Art.TREE, camX, 0.4f, 80, 136 - vy, Art.rgb(56, 130, 70), 4);
                for (int i = 0; i < 4; i++) {
                    float x = mod(i * 120 - camX * 0.3f, b.vw + 80) - 40;
                    b.grad(Math.round(x), 0, 18, Batch.VH, 0x30FFFFE0, 0x00FFFFE0);
                }
                layer(b, Art.BUSH, camX, 0.65f, 90, 192 - vy, Art.rgb(40, 110, 50), 0);
                for (int i = 0; i < 14; i++) {
                    float x = mod(i * 71 + (float) Math.sin(t + i) * 10 - camX * 0.5f, b.vw), y = mod(i * 43 + t * 5, Batch.VH);
                    b.rect(Math.round(x), Math.round(y), 1, 1, 0xB0FFF8C0);
                }
                break;
            }
            case 5: { // pantano: arvores escuras, nevoa que passa, vaga-lumes
                band(b, Art.FORESTLINE, camX, 0.1f, 100 - vy, Art.rgb(80, 100, 86), true);
                haze(b, 100 - vy, 80, skyB, 170);
                layer(b, Art.TREE, camX, 0.25f, 70, 130 - vy, Art.rgb(50, 66, 54), 4);
                for (int i = 0; i < 4; i++) {
                    float x = mod(i * 160 + t * (8 + i * 3) - camX * 0.3f, b.vw + 240) - 120;
                    b.drawScaled(Art.GLOW, x, 150 + i * 14 - vy, 240, 40, false, false, Art.argb(70, 200, 220, 190));
                }
                layer(b, Art.REED, camX, 0.5f, 40, 180 - vy, Art.rgb(90, 110, 70), 3);
                for (int i = 0; i < 10; i++) {
                    float a = 0.5f + 0.5f * (float) Math.sin(t * 3 + i * 1.7f);
                    float x = mod(i * 83 + (float) Math.sin(t * 0.7f + i) * 20 - camX * 0.6f, b.vw);
                    float y = 120 + (i * 29) % 70 + (float) Math.cos(t + i) * 6;
                    glow(b, x, y, 6, Art.argb((int) (160 * a), 230, 255, 120));
                }
                break;
            }
            case 6: { // torre de gelo: aurora, picos nevados, neve
                for (int k = 0; k < 2; k++)
                    for (int x = 0; x < b.vw; x += 3) {
                        float y = 30 + k * 26 + 12 * (float) Math.sin(x * 0.02f + t * 0.4f + k * 2) + 6 * (float) Math.sin(x * 0.05f - t * 0.7f) - vy * 0.2f;
                        int col = k == 0 ? Art.argb(90, 120, 255, 180) : Art.argb(70, 160, 140, 255);
                        b.grad(x, Math.round(y), 3, 34, col, col & 0x00FFFFFF);
                    }
                layer(b, Art.ICEPEAK, camX, 0.12f, 110, 70 - vy * 0.3f, Art.rgb(226, 238, 255), 0);
                band(b, Art.RIDGE_FAR, camX, 0.18f, 130 - vy * 0.45f, Art.rgb(200, 220, 246), true);
                haze(b, 130 - vy * 0.45f, 40, skyB, 120);
                layer(b, Art.MOUNTAIN, camX, 0.3f, 150, 150 - vy * 0.6f, Art.rgb(186, 210, 240), 0);
                for (int i = 0; i < 40; i++) {
                    float x = mod(i * 53 + t * 10 + (float) Math.sin(t + i) * 8 - camX * 0.5f, b.vw);
                    float y = mod(i * 31 + t * 25 - camY * 0.5f, Batch.VH);
                    b.rect(Math.round(x), Math.round(y), i % 3 == 0 ? 2 : 1, i % 3 == 0 ? 2 : 1, 0xDDFFFFFF);
                }
                break;
            }
            case 7: { // castelo: parede de pedra, janelas acesas, colunas, brasas
                float wx = mod(camX * 0.45f, 64), wy = mod(camY * 0.45f, 64);
                for (float y = -wy; y < Batch.VH; y += 64)
                    for (float x = -wx; x < b.vw; x += 64) b.draw(Art.CASTLE_WALL, Math.round(x), Math.round(y), false, Art.rgb(74, 52, 76));
                float ox2 = mod(camX * 0.45f, 128);
                for (float x = -ox2 + 40; x < b.vw + 20; x += 128) {
                    float fl = 0.8f + 0.2f * (float) Math.sin(t * 5 + x);
                    glow(b, x + 8, 70, 30 * fl, Art.argb(70, 255, 170, 80));
                    b.draw(Art.WINDOW_GLOW, Math.round(x), 50);
                }
                b.grad(0, 0, b.vw, Batch.VH, 0x30000000, 0x00000000);
                layer(b, Art.PILLAR, camX, 0.6f, 150, 72, Art.rgb(60, 44, 68), 0);
                layer(b, Art.PILLAR, camX, 0.6f, 150, 136, Art.rgb(60, 44, 68), 0);
                b.grad(0, Batch.VH - 70, b.vw, 70, 0x00FF6020, 0x70FF6020);
                for (int i = 0; i < 14; i++) {
                    float x = mod(i * 67 + (float) Math.sin(t * 1.3f + i) * 8 - camX * 0.7f, b.vw);
                    float y = Batch.VH - mod(i * 41 + t * 30, Batch.VH);
                    b.rect(Math.round(x), Math.round(y), 1, 1, Art.argb((int) (200 * y / Batch.VH), 255, 160, 60));
                }
                break;
            }
        }
    }

    public static void world(Batch b, World w) {
        Level lv = w.lv;
        float t = w.t;
        float sx = w.shake > 0 ? (float) Math.sin(t * 90) * 2 : 0;
        float cx = Math.round(w.camX + sx), cy = Math.round(w.camY);
        background(b, lv.theme, cx, cy, t);
        // buracos escurecem para baixo (nao parecem chao)
        if (lv.theme != 6) {
            float pitY = (lv.h - 2) * 16 - cy;
            b.grad(0, Math.round(pitY - 8), b.vw, 40, 0x00000000, 0xC0101018);
        }
        // itens saindo dos blocos ficam atras deles
        for (World.Item it : w.items) if (it.emerge > 0) item(b, it, cx, cy, t);
        int x0 = (int) Math.floor(cx / 16), x1 = (int) Math.floor((cx + b.vw) / 16);
        int y0 = (int) Math.floor(cy / 16), y1 = (int) Math.floor((cy + Batch.VH) / 16);
        int crys = ((int) (t * 7)) % 8;
        int crystalFrame = crys < 4 ? 0 : crys - 4;
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) {
                char c = lv.at(x, y);
                if (c == '.' || c == '~' || y < 0 || y >= lv.h || x < 0 || x >= lv.w) continue;
                float bo = lv.bump[y * lv.w + x];
                float by = bo > 0 ? -(float) Math.sin(Math.PI * (1 - bo / 0.16f)) * 5 : 0;
                float px = x * 16 - cx, py = y * 16 - cy + by;
                int id = -1;
                switch (c) {
                    case '#': {
                        boolean top = lv.at(x, y - 1) != '#' && y > 0;
                        if (top) {
                            boolean l = lv.at(x - 1, y) == '#' || x == 0, r = lv.at(x + 1, y) == '#' || x == lv.w - 1;
                            id = !l ? Art.groundTopL[lv.theme] : !r ? Art.groundTopR[lv.theme] : Art.groundTop[lv.theme];
                        } else id = Art.ground[lv.theme];
                        break;
                    }
                    case 'S': id = Art.STONE; break;
                    case 'B': case 'N': id = Art.BRICK; break;
                    case '?': case 'M': case 'F': case 'L': id = Art.crystal[crystalFrame]; break;
                    case 'u': id = Art.USED; break;
                    case '=': {
                        boolean l = lv.at(x - 1, y) == '=', r = lv.at(x + 1, y) == '=';
                        id = !l ? Art.SEMI_L : !r ? Art.SEMI_R : Art.SEMI;
                        break;
                    }
                    case 'c': id = Art.CLOUD; break;
                    case 'I': id = Art.ICE; break;
                    case 'C': id = Art.CASTLE; break;
                    case '^': id = Art.SPIKES; break;
                    case 'J': id = Art.spring[bo > 0 ? 1 : 0]; py = y * 16 - cy; break;
                    case 'o':
                        glow(b, px + 8, py + 8, 11, Art.argb(55, 255, 230, 120));
                        id = Art.coin[((int) (t * 8 + x)) % 4];
                        break;
                    case 'E':
                        py += (float) Math.sin(t * 3 + x) * 2;
                        glow(b, px + 8, py + 8, 20 + 3 * (float) Math.sin(t * 4), Art.argb(80, 255, 240, 150));
                        id = Art.STARCOIN;
                        break;
                    case 'K': {
                        b.draw(Art.CHECK_POLE, px, py);
                        b.draw(Art.CHECK_POLE, px, py - 16);
                        b.draw(Art.CHECK_POLE, px, py - 32);
                        id = w.checkReached ? Art.CHECK_FLAG_UP : Art.CHECK_FLAG_DOWN;
                        py -= 48;
                        break;
                    }
                }
                if (id >= 0) b.draw(id, Math.round(px), Math.round(py));
            }
        decorations(b, lv, x0, x1, y0, y1, cx, cy, t);
        // portal de chegada
        if (w.goalX >= 0) {
            float gx = w.goalX * 16 - cx, gb = (w.goalY + 1) * 16 - cy;
            for (int k = 0; k < 8; k++) {
                b.draw(Art.GOAL_POST, gx, gb - 16 - k * 16);
                b.draw(Art.GOAL_POST, gx + 48, gb - 16 - k * 16);
            }
            b.draw(Art.GOAL_TOP, gx, gb - 9 * 16);
            b.draw(Art.GOAL_TOP, gx + 48, gb - 9 * 16);
            if (w.state != World.CLEAR) {
                float bar = gb - 8 * 16 + (0.5f + 0.5f * (float) Math.sin(t * 2.2f)) * (7 * 16);
                for (int k = 0; k < 3; k++) b.draw(Art.GOAL_BAR, gx + 8 + k * 16, Math.round(bar));
            }
        }
        for (World.Platform p : w.plats)
            for (int k = 0; k < 3; k++) b.draw(Art.PLATFORM, Math.round(p.x - cx + k * 16), Math.round(p.y - cy));
        for (World.Item it : w.items) if (it.emerge <= 0) item(b, it, cx, cy, t);
        for (World.Enemy e : w.enemies) enemy(b, e, cx, cy, t);
        for (World.Spark s : w.sparks) b.draw(Art.spark[((int) (t * 14)) % 2], Math.round(s.x - 4 - cx), Math.round(s.y - 8 - cy));
        for (int i = w.pl.length - 1; i >= 0; i--) if (w.pl[i] != null) player(b, w, w.pl[i], cx, cy, t);
        // liquidos por cima
        int lf = ((int) (t * 3)) % 2;
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) {
                if (lv.at(x, y) != '~') continue;
                boolean surf = lv.at(x, y - 1) != '~';
                int id = lv.theme == 5 ? (surf ? Art.poison[lf] : Art.poisonIn[lf]) : (surf ? Art.lava[lf] : Art.lavaIn[lf]);
                b.draw(id, x * 16 - cx, y * 16 - cy);
                if (surf) {
                    // luz da lava/lama e reflexos que correm na superficie
                    if (x % 2 == 0) glow(b, x * 16 - cx + 8, y * 16 - cy + 4, 22, lv.theme == 5 ? Art.argb(40, 150, 255, 100) : Art.argb(70, 255, 140, 40));
                    int shx = (int) ((t * 14 + x * 7) % 16);
                    b.rect(Math.round(x * 16 - cx + shx), Math.round(y * 16 - cy + 4), 3, 1, 0x90FFFFFF);
                }
            }
        particles(b, w, cx, cy, t);
    }

    private static void item(Batch b, World.Item it, float cx, float cy, float t) {
        int id;
        switch (it.type) {
            case World.Item.APPLE: id = Art.APPLE; break;
            case World.Item.FLOWER: id = Art.FLOWER; break;
            case World.Item.FEATHER: id = Art.FEATHER; break;
            case World.Item.HEART: id = Art.HEART; break;
            default: id = Art.CROWN;
        }
        float bob = it.type == World.Item.CROWN ? (float) Math.sin(t * 4) * 2 : 0;
        if (it.type == World.Item.CROWN)
            for (int k = 0; k < 3; k++) {
                float a = t * 3 + k * 2.1f;
                b.draw(Art.SPARKLE, Math.round(it.x - 4 + (float) Math.cos(a) * 14 - cx), Math.round(it.y - 12 + (float) Math.sin(a) * 10 - cy));
            }
        if (it.emerge <= 0) glow(b, it.x - cx, it.y - 8 - cy + bob, 16 + 2 * (float) Math.sin(t * 5), it.type == World.Item.FLOWER ? Art.argb(70, 255, 160, 80) : Art.argb(60, 255, 250, 200));
        b.draw(id, Math.round(it.x - 8 - cx), Math.round(it.y - 16 - cy + bob), it.type == World.Item.FEATHER && Math.cos(it.t * 2.2) < 0, 0xFFFFFFFF);
    }

    private static void enemy(Batch b, World.Enemy e, float cx, float cy, float t) {
        int id;
        boolean flip = false, flipY = e.dead && !e.squashed;
        float ex = e.x - cx, ey = e.y - cy;
        int col = 0xFFFFFFFF;
        switch (e.type) {
            case World.Enemy.ACORN:
                id = e.squashed ? Art.acorn[2] : Art.acorn[((int) (e.t * 6)) % 2];
                flip = e.dir > 0;
                break;
            case World.Enemy.SNAIL:
                id = Art.snail[((int) (e.t * 4)) % 2];
                flip = e.dir < 0;
                break;
            case World.Enemy.SHELL:
                id = Art.shell[e.state == 1 ? ((int) (e.t * 20)) % 4 : 0];
                if (e.state == 0 && e.t > 5.5f) ex += (float) Math.sin(t * 40);
                break;
            case World.Enemy.BEE:
                id = Art.bee[((int) (t * 14)) % 2];
                flip = e.dir < 0;
                break;
            case World.Enemy.SPIKY:
                id = Art.spiky[((int) (e.t * 5)) % 2];
                flip = e.dir < 0;
                break;
            case World.Enemy.BAT:
                id = e.state == 0 ? Art.bat[2] : Art.bat[((int) (t * 10)) % 2];
                break;
            case World.Enemy.FEATHER_SHOT:
                b.draw(Art.CROW_FEATHER, Math.round(ex - Art.dw(Art.CROW_FEATHER) / 2f), Math.round(ey - 8), e.vx < 0, 0xFFFFFFFF);
                return;
            default: {
                int f = e.dead || e.invuln > 0.6f ? 2 : (!e.ground ? 1 : (((int) (e.t * 2.5f)) % 2));
                boolean flash = e.invuln > 0 && !e.dead && ((int) (t * 20)) % 2 == 0;
                int cid = flash ? Art.crowWhite[f] : Art.crow[f];
                b.draw(cid, Math.round(ex - Art.dw(cid) / 2f), Math.round(ey - Art.dh(cid) + 1), e.dir < 0, flipY, col);
                return;
            }
        }
        b.draw(id, Math.round(ex - Art.dw(id) / 2f), Math.round(ey - Art.dh(id) + 1), flip, flipY, col);
    }

    static int palIndex(int power) { return power == 2 ? 1 : power == 3 ? 2 : 0; }

    private static int hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7FFFFFFF;
    }

    /** Enfeites que nao colidem: grama, flores, cogumelos, cristais, tochas, estandartes... */
    private static void decorations(Batch b, Level lv, int x0, int x1, int y0, int y1, float cx, float cy, float t) {
        int th = lv.theme;
        for (int y = Math.max(0, y0); y <= Math.min(lv.h - 1, y1 + 1); y++)
            for (int x = Math.max(0, x0 - 1); x <= Math.min(lv.w - 1, x1 + 1); x++) {
                char c = lv.at(x, y);
                int h = hash(x, y);
                float px = x * 16 - cx, py = y * 16 - cy;
                // no chao (bloco de terra com ar em cima)
                if (c == '#' && lv.at(x, y - 1) == '.') {
                    int id = -1, dy = 0, dx = 0;
                    int r = h % 20;
                    switch (th) {
                        case 0: case 4:
                            if (r < 5) id = Art.grassTuft[h % 2];
                            else if (r < 8) { id = Art.flowerDeco[h % 3]; dx = 4 + (h >> 5) % 5; }
                            else if (r == 8 && h % 3 == 0) id = Art.MUSHROOM;
                            else if (r == 10) id = Art.BUSH_SMALL;
                            break;
                        case 1:
                            if (r < 5) id = Art.grassTuft[h % 2];
                            else if (r < 7) { id = Art.flowerDeco[h % 3]; dx = 4 + (h >> 5) % 5; }
                            else if (r == 7) id = Art.ROCK;
                            else if (r == 8 && lv.at(x + 1, y) == '#' && lv.at(x + 1, y - 1) == '.') id = Art.FENCE;
                            break;
                        case 2:
                            if (r < 3) id = Art.crystalDeco[h % 2];
                            else if (r < 5) id = Art.ROCK;
                            break;
                        case 5:
                            if (r < 4) id = Art.REED_DECO;
                            else if (r == 4) id = Art.MUSHROOM;
                            else if (r < 7) id = Art.grassTuft[h % 2];
                            break;
                        case 6:
                            if (r < 3) id = Art.SNOWBUSH;
                            else if (r == 3) id = Art.ROCK;
                            break;
                    }
                    if (x == 3 && th <= 1) { id = Art.SIGN; dx = 0; }
                    if (id >= 0) {
                        int hh = Art.dh(id);
                        b.draw(id, Math.round(px + dx), Math.round(py - hh + dy));
                    }
                }
                // pendurados no teto
                if ((th == 2 || th == 6 || th == 7) && (c == '#' || c == 'S' || c == 'C' || c == 'I') && lv.at(x, y + 1) == '.' && h % 4 == 0) {
                    int id = th == 6 ? Art.ICICLE : th == 2 ? Art.STALAC_DECO : Art.CHAIN;
                    if (th != 7 || lv.at(x, y + 2) == '.') b.draw(id, Math.round(px + (th == 7 ? 4 : 0)), Math.round(py + 16));
                }
                // vitoria-regia no pantano
                if (th == 5 && c == '~' && lv.at(x, y - 1) == '.' && h % 3 == 0)
                    b.draw(Art.LILY, Math.round(px), Math.round(py - 3 + (float) Math.sin(t * 2 + x) * 1));
                // castelo: tochas, estandartes e janelas na parede de fundo
                if (th == 7 && c == '#' && lv.at(x, y - 1) == '.' && lv.at(x, y - 2) == '.' && lv.at(x, y - 3) == '.') {
                    if (x % 9 == 2) {
                        float fx = px + 4, fy = py - 40;
                        float fl = 0.85f + 0.15f * (float) Math.sin(t * 13 + x);
                        b.drawScaled(Art.GLOW, fx - 20 * fl + 4, fy - 20 * fl + 4, 40 * fl, 40 * fl, false, false, Art.argb(90, 255, 160, 60));
                        b.draw(Art.torch[((int) (t * 10 + x)) % 3], Math.round(fx), Math.round(fy));
                    } else if (x % 9 == 6 && lv.at(x, y - 4) == '.') {
                        b.draw(Art.BANNER, Math.round(px), Math.round(py - 64));
                    }
                }
            }
    }

    public static int playerSprite(int who, int power, int pose) {
        return power == 0 ? Art.small[who][pose] : Art.big[who][palIndex(power)][pose];
    }

    private static void player(Batch b, World w, World.Player p, float cx, float cy, float t) {
        if (p.dead && p.y - p.h > w.camY + Batch.VH + 40) return;
        if (!p.dead && p.invuln > 0 && p.transform <= 0 && ((int) (t * 18)) % 2 == 0) return;
        int pose = p.dead ? Art.P_DIE : p.pose;
        if (p.throwT > 0 && !p.dead && !p.spinning) pose = Art.P_KICK;
        // pisca os olhos de vez em quando (cada jogador num ritmo)
        if (pose == Art.P_STAND && ((t + p.idx * 1.7f) % 3.4f) < 0.14f) pose = Art.P_BLINK;
        int power = p.power;
        if (p.transform > 0 && ((int) (p.transform * 16)) % 2 == 0) power = power == 0 ? 1 : 0;
        int id = playerSprite(p.who, power, pose);
        int h = Art.dh(id), wd = Art.dw(id);
        float px = Math.round(p.x - wd / 2f - cx), py = Math.round(p.y - h - cy);
        b.draw(id, px, py, (p.left ^ p.poseFlip) && !p.dead, 0xFFFFFFFF);
        if (p.bubble > 0) b.draw(Art.BUBBLE, Math.round(p.x - 16 - cx), Math.round(p.y - p.h / 2 - 16 - cy));
        if (w.pl[1] != null && !p.dead && w.state == World.PLAY) {
            // etiqueta J1 / J2 em cima da cabeca
            String tag = p.idx == 0 ? "1" : "2";
            int c = p.idx == 0 ? Art.rgb(255, 230, 90) : Art.rgb(120, 220, 255);
            b.draw(Art.ARROW, Math.round(p.x - 4 - cx), Math.round(p.y - h - 9 - cy), false, false, c);
            b.text(tag, Math.round(p.x - 3 - cx), Math.round(p.y - h - 20 - cy), 1, c);
        }
    }

    private static void particles(Batch b, World w, float cx, float cy, float t) {
        for (World.Particle p : w.parts) {
            float x = p.x - cx, y = p.y - cy;
            switch (p.type) {
                case World.Particle.DEBRIS:
                    b.draw(Art.DEBRIS, Math.round(x - 4), Math.round(y - 4), ((int) (p.life * 10)) % 2 == 0, ((int) (p.life * 7)) % 2 == 0, 0xFFFFFFFF);
                    break;
                case World.Particle.COIN:
                    b.draw(Art.coin[((int) (t * 20)) % 4], Math.round(x - 8), Math.round(y - 8));
                    break;
                case World.Particle.PUFF: {
                    float s = 0.6f + (0.3f - p.life) * 2;
                    int a = (int) (255 * Math.min(1, p.life / 0.3f));
                    b.drawScaled(Art.PUFF, Math.round(x - 8 * s), Math.round(y - 8 * s), 16 * s, 16 * s, false, false, Art.argb(a, 255, 255, 255));
                    break;
                }
                case World.Particle.DUST: {
                    int a = (int) (200 * Math.min(1, p.life / 0.3f));
                    b.drawScaled(Art.PUFF, Math.round(x - 4), Math.round(y - 4), 8, 8, false, false, Art.argb(a, 230, 220, 200));
                    break;
                }
                case World.Particle.SPARKLE:
                    b.draw(Art.SPARKLE, Math.round(x - 4), Math.round(y - 4), false, false, Art.argb((int) (255 * Math.min(1, p.life / 0.2f)), 255, 250, 200));
                    break;
                case World.Particle.TEXT:
                    b.textShadow(p.text, Math.round(x - Batch.textWidth(p.text, 1) / 2), Math.round(y - 10), 1, 0xFFFFFFFF);
                    break;
            }
        }
    }
}
