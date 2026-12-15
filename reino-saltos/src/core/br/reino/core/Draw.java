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

    public static void background(Batch b, int theme, float camX, float camY, float t) {
        b.grad(0, 0, b.vw, Batch.VH, SKY_TOP[theme], SKY_BOT[theme]);
        float vy = camY * 0.15f;
        switch (theme) {
            case 0:
                layer(b, Art.CLOUD_BG, camX + t * 6, 0.08f, 120, 30 - vy, 0xFFFFFFFF, 6);
                layer(b, Art.HILL, camX, 0.25f, 150, 150 - vy, Art.rgb(120, 206, 120), 0);
                layer(b, Art.HILL, camX, 0.4f, 190, 168 - vy, Art.rgb(84, 176, 92), 0);
                layer(b, Art.BUSH, camX, 0.6f, 110, 192 - vy, Art.rgb(70, 160, 70), 0);
                break;
            case 1:
                layer(b, Art.CLOUD_BG, camX + t * 10, 0.06f, 140, 26, 0xFFFFF0E6, 8);
                layer(b, Art.MOUNTAIN, camX, 0.15f, 120, 120, Art.rgb(186, 150, 140), 0);
                layer(b, Art.HILL, camX, 0.35f, 160, 160, Art.rgb(206, 190, 96), 0);
                layer(b, Art.BUSH, camX, 0.6f, 130, 192, Art.rgb(170, 160, 70), 0);
                break;
            case 2:
                layer(b, Art.STALACTITE, camX, 0.3f, 90, 28, Art.rgb(70, 66, 110), 0);
                layer(b, Art.PILLAR, camX, 0.2f, 160, 140, Art.rgb(50, 46, 80), 0);
                // cristais brilhando ao fundo
                for (int i = 0; i < 6; i++) {
                    float x = mod(i * 97 - camX * 0.25f, b.vw + 60) - 30;
                    float a = 0.5f + 0.5f * (float) Math.sin(t * 2 + i);
                    b.draw(Art.SPARKLE, Math.round(x), 70 + (i * 41) % 90, false, Art.argb((int) (120 + 120 * a), 140, 220, 255));
                }
                break;
            case 3:
                layer(b, Art.CLOUD_BG, camX + t * 4, 0.1f, 90, 40, 0xFFFFFFFF, 10);
                layer(b, Art.CLOUD_BG, camX + t * 8, 0.25f, 120, 120, 0xFFF4F0FF, 14);
                layer(b, Art.CLOUD_BG, camX, 0.45f, 100, 190, 0xFFFFFFFF, 8);
                break;
            case 4:
                layer(b, Art.TREE, camX, 0.2f, 60, 120, Art.rgb(96, 170, 110), 4);
                layer(b, Art.TREE, camX, 0.4f, 80, 140, Art.rgb(56, 130, 70), 4);
                layer(b, Art.BUSH, camX, 0.65f, 90, 192, Art.rgb(40, 110, 50), 0);
                break;
            case 5:
                layer(b, Art.TREE, camX, 0.2f, 70, 130, Art.rgb(56, 74, 60), 4);
                layer(b, Art.REED, camX, 0.5f, 40, 180, Art.rgb(90, 110, 70), 3);
                break;
            case 6:
                layer(b, Art.ICEPEAK, camX, 0.12f, 110, 70 - vy * 0.3f, Art.rgb(226, 238, 255), 0);
                layer(b, Art.MOUNTAIN, camX, 0.3f, 150, 150 - vy * 0.6f, Art.rgb(200, 220, 246), 0);
                // neve caindo
                for (int i = 0; i < 40; i++) {
                    float x = mod(i * 53 + t * 10 + (float) Math.sin(t + i) * 8 - camX * 0.5f, b.vw);
                    float y = mod(i * 31 + t * 25 - camY * 0.5f, Batch.VH);
                    b.rect(Math.round(x), Math.round(y), 1, 1, 0xDDFFFFFF);
                }
                break;
            case 7:
                layer(b, Art.PILLAR, camX, 0.35f, 110, 64, Art.rgb(70, 50, 76), 0);
                layer(b, Art.PILLAR, camX, 0.35f, 110, 128, Art.rgb(70, 50, 76), 0);
                b.grad(0, Batch.VH - 60, b.vw, 60, 0x00FF6020, 0x60FF6020);
                break;
        }
    }

    public static void world(Batch b, World w) {
        Level lv = w.lv;
        float t = w.t;
        float sx = w.shake > 0 ? (float) Math.sin(t * 90) * 2 : 0;
        float cx = Math.round(w.camX + sx), cy = Math.round(w.camY);
        background(b, lv.theme, cx, cy, t);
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
                    case 'o': id = Art.coin[((int) (t * 8 + x)) % 4]; break;
                    case 'E': py += (float) Math.sin(t * 3 + x) * 2; id = Art.STARCOIN; break;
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
                id = Art.shell[e.state == 1 ? ((int) (e.t * 14)) % 2 : 0];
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
                b.draw(Art.CROW_FEATHER, Math.round(ex - 8), Math.round(ey - 8), e.vx < 0, 0xFFFFFFFF);
                return;
            default: {
                int f = e.dead || e.invuln > 0.6f ? 2 : (!e.ground ? 1 : (((int) (e.t * 2.5f)) % 2));
                if (e.invuln > 0 && ((int) (t * 20)) % 2 == 0) col = 0xFFFF8080;
                b.draw(Art.crow[f], Math.round(ex - 16), Math.round(ey - 32), e.dir < 0, flipY, col);
                return;
            }
        }
        b.draw(id, Math.round(ex - 8), Math.round(ey - 16), flip, flipY, col);
    }

    static int palIndex(int power) { return power == 2 ? 1 : power == 3 ? 2 : 0; }

    public static int playerSprite(int who, int power, int pose) {
        return power == 0 ? Art.small[who][pose] : Art.big[who][palIndex(power)][pose];
    }

    private static void player(Batch b, World w, World.Player p, float cx, float cy, float t) {
        if (p.dead && p.y - p.h > w.camY + Batch.VH + 40) return;
        if (!p.dead && p.invuln > 0 && p.transform <= 0 && ((int) (t * 18)) % 2 == 0) return;
        int pose = p.dead ? Art.P_DIE : p.pose;
        if (p.throwT > 0 && !p.dead) pose = Art.P_SKID;
        int power = p.power;
        if (p.transform > 0 && ((int) (p.transform * 16)) % 2 == 0) power = power == 0 ? 1 : 0;
        int id = playerSprite(p.who, power, pose);
        int h = Art.rh[id];
        float px = Math.round(p.x - 8 - cx), py = Math.round(p.y - h - cy);
        b.draw(id, px, py, p.left && !p.dead, 0xFFFFFFFF);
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
