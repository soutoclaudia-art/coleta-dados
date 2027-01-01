package br.terra.core;

/** 4.4: ilhas do ceu, ruinas do fundo do mar e o vulcao com seu chefe (Tita de Magma). */
public final class Lands {
    static final String ISLE = "Ilha do Céu", RUIN = "Ruína do Mar", VOLCANO = "Vulcão";
    /** Altura do chao das ilhas; raio do vulcao e altura do cone. */
    static final int ISLE_Y = 54, VR = 30, VH = 26;

    private final Game g;
    private float spawnT;
    /** Recarga de cada cristal de gelo e quando foi usado. */
    public final float[] gemCd = new float[2];
    private float hintCd, awayT;
    /** 4.5: quanto ja seguiu a baleia (0..1), por jogador. */
    public final float[] whale = new float[2];
    static final float WHALE_TIME = 25;

    Lands(Game g) { this.g = g; }

    // ---------------------------------------------------------------- construcao
    static void isle(Chunk c, long seed) {
        int kind = (int) (Noise.hash2(seed ^ 0x15E1L, c.cx, c.cz) * 3);
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            double a = Math.atan2(z - 7.5, x - 7.5), d = Math.hypot(x - 7.5, z - 7.5), r = 6.2 + Math.sin(a * 3 + c.cx) * 0.9;
            if (d < r) {
                int deep = (int) ((r - d) * 1.1) + 1;
                for (int y = ISLE_Y - Math.min(6, deep); y <= ISLE_Y; y++)
                    c.set(x, y, z, y == ISLE_Y ? Blocks.GRASS : y >= ISLE_Y - 1 ? Blocks.DIRT
                            : Noise.hash3(seed ^ 0x15E2L, c.cx * 16 + x, y, c.cz * 16 + z) < 0.06 ? Blocks.CRYSTAL_B : Blocks.STONE);
                double f = Noise.hash2(seed ^ 0x15E3L, c.cx * 16 + x, c.cz * 16 + z);
                if (d > 2 && f < 0.28) c.set(x, ISLE_Y + 1, z, f < 0.08 ? Blocks.DAISY : f < 0.14 ? Blocks.FLOWER_BLUE : Blocks.TALL_GRASS);
            } else if (d < r + 1.6 && Noise.hash2(seed ^ 0x15E4L, (c.cx * 16 + x) >> 1, (c.cz * 16 + z) >> 1) < 0.55) c.set(x, ISLE_Y - 2, z, Blocks.CLOUD);
        }
        // arvore da ilha
        int tx = 4, tz = 8;
        for (int y = 1; y <= 4; y++) c.set(tx, ISLE_Y + y, tz, Blocks.BIRCH_LOG);
        for (int y = 3; y <= 6; y++) for (int z = -2; z <= 2; z++) for (int x = -2; x <= 2; x++) {
            int q = Math.abs(x) + Math.abs(z);
            if (q > (y >= 5 ? 1 : 3) || tx + x < 0) continue;
            if (c.get(tx + x, ISLE_Y + y, tz + z) == Blocks.AIR) c.set(tx + x, ISLE_Y + y, tz + z, Blocks.LEAVES);
        }
        c.set(9, ISLE_Y + 1, 8, Blocks.CHEST, WorldGen.LOOT_META);
        if (kind == 1) {
            // laguinho
            for (int z = 10; z <= 11; z++) for (int x = 7; x <= 9; x++) {
                c.set(x, ISLE_Y, z, Blocks.WATER);
                c.set(x, ISLE_Y - 1, z, Blocks.STONE);
                c.set(x, ISLE_Y + 1, z, Blocks.AIR);
            }
        } else if (kind == 2) for (int k = 0; k < 4; k++) c.set(7 + (k & 1) * 4, ISLE_Y + 1, 6 + (k >> 1) * 4, Blocks.CRYSTAL_V);
    }

    static void seaRuin(Chunk c, long seed, int b) {
        int rb = Blocks.RUIN_BRICK;
        for (int z = 1; z <= 14; z++) for (int x = 1; x <= 14; x++) {
            double d = Math.hypot(x - 7.5, z - 7.5);
            if (d > 6.9) continue;
            double q = Noise.hash2(seed ^ 0x5EAL, c.cx * 16 + x, c.cz * 16 + z);
            for (int y = b - 2; y <= b; y++) c.set(x, y, z, rb);
            for (int y = b + 1; y <= Math.min(WorldGen.SEA, b + 7); y++) c.set(x, y, z, Blocks.WATER);
            if (d > 5.8 && q < 0.75) for (int y = b + 1; y <= b + 1 + (int) (q * 5); y++) if (y < WorldGen.SEA - 1) c.set(x, y, z, rb);
            // cupula quebrada
            double h = Math.sqrt(Math.max(0, 46 - d * d));
            if (d > 2.5 && d < 5.9 && q > 0.35 && b + h < WorldGen.SEA - 1) c.set(x, b + (int) h, z, rb);
        }
        for (int k = 0; k < 6; k++) {
            int x = (int) Math.round(7.5 + Math.cos(k * Math.PI / 3) * 4.4), z = (int) Math.round(7.5 + Math.sin(k * Math.PI / 3) * 4.4);
            int top = b + (k % 2 == 0 ? 4 : 3);
            for (int y = b + 1; y <= top; y++) if (y < WorldGen.SEA - 1) c.set(x, y, z, y == top ? Blocks.RUIN_LAMP : rb);
        }
        c.set(7, b + 1, 7, Blocks.CHEST, WorldGen.LOOT_META);
        c.set(9, b + 1, 9, Blocks.CHEST, WorldGen.LOOT_META);
        c.set(6, b + 1, 9, Blocks.ANEMONE);
        c.set(9, b + 1, 6, Blocks.ANEMONE);
        c.set(8, b, 8, Blocks.FOSSIL);
        c.set(7, b, 9, Blocks.FOSSIL);
    }

    /** Parte do vulcao de centro (vx, vz) e chao b que cai neste chunk. */
    static void volcano(Chunk c, long seed, int vx, int vz, int b) {
        for (int lz = 0; lz < 16; lz++) for (int lx = 0; lx < 16; lx++) {
            int wx = c.cx * 16 + lx, wz = c.cz * 16 + lz, dx = wx - vx, dz = wz - vz;
            double d = Math.hypot(dx, dz), ang = Math.atan2(dz, dx);
            boolean path = Math.abs(dx) <= 2 && dz > 0 && dz <= VR + 6;
            if (d > VR + 1 && !path) continue;
            int old = 0;
            for (int y = Chunk.H - 1; y > 0; y--) {
                int q = c.get(lx, y, lz);
                if (Blocks.OPAQUE[q] && q != Blocks.LOG && q != Blocks.BIRCH_LOG && q != Blocks.LEAVES && q != Blocks.MUSH_STEM && q != Blocks.MUSH_CAP) { old = y; break; }
            }
            double wob = Math.sin(ang * 5 + vx) * 1.1 + Math.sin(ang * 9 + vz) * 0.6;
            int top = d > VR ? 0 : b + (int) Math.round(VH * (1 - d / VR) + (d > 7 ? wob * Math.min(1, (VR - d) / 8) : 0));
            if (d <= 5.5) top = b + 20;
            if (top > old) {
                for (int y = Math.max(1, Math.min(old, b - 3)); y <= top; y++) c.set(lx, y, lz, Blocks.BASALT);
                for (int y = top + 1; y < Math.min(Chunk.H, top + 14); y++) c.set(lx, y, lz, Blocks.AIR);
                double n = Noise.hash2(seed ^ 0xA54L, wx >> 1, wz >> 1);
                if (d > 9 && n < 0.3) c.set(lx, top, lz, Blocks.ASH);
                // rios de lava na encosta (nunca sobre a entrada)
                double s = Math.abs(Math.sin(ang * 2.5 + vx * 0.7 + Math.sin(d * 0.35) * 0.25));
                if (d > 5.5 && d < 24 && s < 0.055 + 0.6 / (d + 1) * 0.5 && !(Math.abs(dx) < 6 && dz > 0)) c.set(lx, top, lz, Blocks.LAVA);
            }
            if (d <= 5) for (int y = b + 18; y <= b + 20; y++) c.set(lx, y, lz, Blocks.LAVA);
            // salao do chefe
            for (int y = b + 1; y <= b + 13; y++) {
                double e = (d / 13) * (d / 13) + ((y - b - 1) / 12.0) * ((y - b - 1) / 12.0);
                if (e < 1) c.set(lx, y, lz, Blocks.AIR);
            }
            if (d < 13.5) {
                c.set(lx, b, lz, Blocks.BASALT);
                c.set(lx, b - 1, lz, Blocks.BASALT);
                if (d >= 10.6 && d < 12.3 && Math.abs(dx) > 2 && Math.abs(dz) > 2) c.set(lx, b, lz, Blocks.LAVA);
            }
            // chao de cinza clara e luminarias, para ver bem onde se pisa
            if (d < 10.6) c.set(lx, b, lz, (dx + dz & 3) == 0 || (dx - dz & 3) == 0 ? Blocks.STONE_BRICK : Blocks.ASH);
            int la = Math.abs(dx), lb = Math.abs(dz);
            if (la == 6 && lb == 6 || la == 9 && lb == 3 || la == 3 && lb == 9 || la == 4 && lb == 4) c.set(lx, b, lz, Blocks.LAMP);
            if (path && dz >= 9) {
                for (int y = b - 2; y <= b; y++) c.set(lx, y, lz, Blocks.BASALT);
                for (int y = b + 1; y <= b + (Math.abs(dx) == 2 ? 3 : 4); y++) c.set(lx, y, lz, Blocks.AIR);
                if (dz >= VR - 8) for (int y = b + 5; y <= b + 9; y++) if (c.get(lx, y, lz) != Blocks.BASALT) c.set(lx, y, lz, Blocks.AIR);
                if (Math.abs(dx) == 2 && dz % 5 == 0) c.set(lx, b, lz, Blocks.CRYSTAL_V);
            }
            // salas de cristal dos dois lados
            for (int sd = -1; sd <= 1; sd += 2) {
                double qx = dx - sd * 19, q2 = qx * qx + dz * dz;
                if (Math.abs(dz) <= 1 && dx * sd >= 11 && dx * sd <= 17) {
                    c.set(lx, b, lz, Blocks.BASALT);
                    for (int y = b + 1; y <= b + 3; y++) c.set(lx, y, lz, Blocks.AIR);
                }
                if (q2 > 36) continue;
                for (int y = b; y <= b + 8; y++) {
                    double r = Math.sqrt(q2 + (y - b - 2.5) * (y - b - 2.5));
                    boolean door = Math.abs(dz) <= 1 && qx * sd < 0 && y > b && y <= b + 3;
                    if (y > b && r < 4.4) c.set(lx, y, lz, Blocks.AIR);
                    else if (r < 5.4 && !door && c.get(lx, y, lz) != Blocks.AIR) {
                        double n = Noise.hash3(seed ^ 0xC21L, wx, y, wz);
                        if (n < 0.34) c.set(lx, y, lz, sd < 0 ? Blocks.CRYSTAL_V : Blocks.CRYSTAL_B);
                        else if (n < 0.38) c.set(lx, y, lz, Blocks.FOSSIL);
                    }
                }
                if (dx == sd * 21 && dz == 0) c.set(lx, b + 1, lz, Blocks.CHEST, WorldGen.LOOT_META);
            }
            if (d > 8 && d < 13.5) for (int y = b + 3; y <= b + 9; y++)
                if (c.get(lx, y, lz) == Blocks.BASALT && Noise.hash3(seed ^ 0xC22L, wx, y, wz) < 0.05) c.set(lx, y, lz, Blocks.CRYSTAL_V);
            if (dx == 0 && dz == 0) c.set(lx, b + 1, lz, Blocks.VOLC_CORE);
            if (Math.abs(dx) == 6 && dz == -7) c.set(lx, b + 1, lz, Blocks.VOLC_GEM);
        }
    }

    // ---------------------------------------------------------------- em jogo
    /** Tesouro especial destes lugares; null se o bau e de outro tipo. */
    String loot(Container ct, int x, int y, int z) {
        WorldGen w = g.world.gen;
        int cx = x >> 4, cz = z >> 4;
        if (y > ISLE_Y && w.hasIsle(cx, cz)) {
            ct.inv.add(Items.SKY_FEATHER, 2);
            ct.inv.add(Items.EMERALD, 3);
            ct.inv.add(Items.GOLDEN_APPLE, 1);
            return "Tesouro da ilha do céu!";
        }
        int[] sky = w.skyNear(x, z);
        if (y > ISLE_Y && sky != null) {
            ct.inv.add(Items.DIAMOND, 3);
            ct.inv.add(Items.EMERALD, 6);
            ct.inv.add(Items.SKY_FEATHER, 2);
            ct.inv.add(Blocks.COASTER_POST, 16);
            return "Tesouro do arquipélago!";
        }
        if (w.hasSeaRuin(cx, cz)) {
            ct.inv.add(Items.FOSSIL + (int) (g.random() * 9) % 9, 1);
            ct.inv.add(Items.DIAMOND, 2);
            ct.inv.add(Items.GOLD_BAR, 3);
            return "Tesouro da ruína do mar!";
        }
        int[] v = w.volcanoNear(x, z);
        if (v != null && g.world.get(x, y - 1, z) != Blocks.GRASS) {
            ct.inv.add(Items.FOSSIL + (int) (g.random() * 9) % 9, 1);
            ct.inv.add(Items.DIAMOND, 2);
            ct.inv.add(Blocks.CRYSTAL_V, 4);
            return "Tesouro do vulcão!";
        }
        return null;
    }

    /** Seguir a baleia de perto por um tempo: ela mostra onde ha uma ruina. */
    private void whales(float dt) {
        for (int j = 0; j < 2; j++) {
            boolean near = false;
            if (j < g.players) for (int i = 0; i < g.mobs.size(); i++) {
                Mob m = g.mobs.get(i);
                if (m.type != Mob.WHALE) continue;
                m.health = m.maxHealth; // protegida: ninguem machuca a baleia
                if (m.tamed) continue;
                Entity e = g.ps[j].e;
                double dx = e.x - m.x, dy = e.y - m.y, dz = e.z - m.z;
                if (dx * dx + dy * dy + dz * dz > 14 * 14 || e.y > WorldGen.SEA + 1.5) continue;
                near = true;
                whale[j] += dt / WHALE_TIME;
                if (whale[j] < 1) break;
                whale[0] = whale[1] = 0;
                m.tamed = true;
                int was = g.cur;
                g.bind(j);
                g.giveAll(Items.EMERALD, 5);
                String s = g.adv.find(4);
                g.sayAll("A baleia cantou para vocês! +5 esmeraldas. " + (s.startsWith(RUIN) ? s : "Boa viagem!"));
                g.sfx(Audio.ACHIEVE);
                g.bind(was);
                return;
            }
            if (!near) whale[j] = Math.max(0, whale[j] - dt / 20);
        }
    }

    public String whaleText(int j) { return whale[j] <= 0.02f ? null : "Siga a baleia   ·   " + (int) (whale[j] * 100) + "%"; }

    void tick(float dt) {
        for (int i = 0; i < 2; i++) if (gemCd[i] > 0) gemCd[i] -= dt;
        if (hintCd > 0) hintCd -= dt;
        whales(dt);
        spawnT += dt;
        if (spawnT < 3 || g.inAbyss()) return;
        spawnT = 0;
        int n = 0;
        for (int i = 0; i < g.mobs.size(); i++) if (g.mobs.get(i).type == Mob.SKYLING) n++;
        if (n >= 4) return;
        for (int j = 0; j < g.players; j++) {
            int px = (int) Math.floor(g.ps[j].e.x) >> 4, pz = (int) Math.floor(g.ps[j].e.z) >> 4;
            int[] sky = g.world.gen.skyNear((int) Math.floor(g.ps[j].e.x), (int) Math.floor(g.ps[j].e.z));
            if (sky != null) {
                int[] q = SkyIsles.isles(sky)[(int) (g.random() * 3) % 3];
                if (g.world.loaded(q[0], q[1])) {
                    Mob m = new Mob(Mob.SKYLING, q[0] + 6.5, ISLE_Y + 4, q[1] + 2.5);
                    if (m.boxFree(g.world, m.x, m.y, m.z)) {
                        m.homeX = q[0] + 6; m.homeY = ISLE_Y + 2; m.homeZ = q[1] + 2;
                        g.mobs.add(m);
                        return;
                    }
                }
            }
            for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) {
                int cx = px + dx, cz = pz + dz;
                if (!g.world.gen.hasIsle(cx, cz) || !g.world.loaded(cx * 16, cz * 16)) continue;
                double x = cx * 16 + 8, z = cz * 16 + 8;
                int here = 0;
                for (int i = 0; i < g.mobs.size(); i++) {
                    Mob m = g.mobs.get(i);
                    if (m.type == Mob.SKYLING && Math.hypot(m.homeX - x, m.homeZ - z) < 4) here++;
                }
                if (here >= 2) continue;
                Mob m = new Mob(Mob.SKYLING, x + here * 2 - 1, ISLE_Y + 3.5, z + 4);
                if (!m.boxFree(g.world, m.x, m.y, m.z)) continue;
                m.homeX = x; m.homeY = ISLE_Y + 2; m.homeZ = z;
                g.mobs.add(m);
                return;
            }
        }
    }

    /** Carinho de comida na nuvelina: ela da uma pena (uma vez a cada 3 minutos). */
    boolean feed(Mob m) {
        if (m.regrow > 0) {
            g.say("A nuvelina está satisfeita. Volte mais tarde");
            return true;
        }
        int h = g.selectedItem();
        if (h != Items.APPLE && h != Items.CARROT && h != Items.MELON_SLICE) {
            g.say("A nuvelina gosta de maçã, cenoura e melancia");
            return true;
        }
        if (!g.creative) g.inv.takeOne(g.selected);
        m.regrow = 180;
        g.spawnDrop(Items.SKY_FEATHER, 1, 0, m.x, m.y, m.z);
        g.hearts(m);
        g.sfx(Audio.PICKUP);
        g.say("A nuvelina adorou e soltou uma pena do céu!");
        g.skills.gain(Skills.CARER, 3);
        return true;
    }

    boolean useItem(int held) {
        Entity p = g.p;
        if (held == Items.SKY_FEATHER) {
            if (p.featherT > 1) {
                g.say("A pena ainda está valendo: " + (int) Math.ceil(p.featherT) + " s");
                return true;
            }
            p.featherT = 25;
            p.jumpBoost = Math.max(p.jumpBoost, 25);
            if (!g.creative) g.inv.takeOne(g.selected);
            g.burst(p.x, p.y + 0.6, p.z, Tex.CLOUD_T, 14, 2);
            g.sfx(Audio.ENCHANT);
            g.say("Leve como uma pena! Pulo alto e queda sem dano por 25 s");
            return true;
        }
        if (held != Items.EMBER_ROD) return false;
        if (p.rodCd > 0) return true;
        p.rodCd = 0.7f;
        double cp = Math.cos(g.pitch), dx = -Math.sin(p.yaw) * cp, dy = Math.sin(g.pitch), dz = -Math.cos(p.yaw) * cp;
        Arrow a = new Arrow(p.x + dx * 0.6, g.eyeY() - 0.15, p.z + dz * 0.6, dx * 22, dy * 22 + 2, dz * 22);
        a.kind = 6;
        a.owner = g.cur;
        g.arrows.add(a);
        g.sfx(Audio.FUSE);
        return true;
    }

    // ---------------------------------------------------------------- Tita de Magma
    void use(int b, int x, int y, int z) {
        if (b == Blocks.VOLC_GEM) {
            Mob m = g.adv.boss(Mob.MAGMA);
            if (m == null) {
                g.say("Um cristal gelado. Ele deve servir contra algo muito quente...");
                return;
            }
            int i = x < m.homeX ? 0 : 1;
            if (gemCd[i] > 0) {
                g.say("O cristal está juntando frio: " + (int) Math.ceil(gemCd[i]) + " s");
                return;
            }
            boolean both = gemCd[1 - i] > 9;
            gemCd[i] = 12;
            m.rise = both ? 9 : 5;
            m.phase = 0;
            m.phaseT = m.rise + 0.5f;
            g.burst(m.x, m.y + 2, m.z, Tex.CRYST_B, 26, 5);
            g.burst(x + 0.5, y + 0.8, z + 0.5, Tex.CRYST_B, 12, 3);
            g.sfx(Audio.BREAK_GLASS);
            g.sayAll(both ? "Os dois cristais! O Titã congelou: ataquem!" : "O Titã esfriou! Ataque agora!");
            return;
        }
        if (g.creative) {
            g.say("O Titã só acorda no modo Sobrevivência");
            return;
        }
        if (g.difficulty == 0) {
            g.say("No Pacífico o Titã continua dormindo");
            return;
        }
        if (g.adv.boss(Mob.MAGMA) != null) return;
        g.world.set(x, y, z, Blocks.AIR);
        Mob m = new Mob(Mob.MAGMA, x + 0.5, y + 0.02, z + 0.5);
        g.adv.prepare(m);
        m.homeX = x; m.homeY = y - 1; m.homeZ = z;
        m.phaseT = 2.5f;
        gemCd[0] = gemCd[1] = 0;
        awayT = 0;
        g.mobs.add(m);
        g.sfx(Audio.BOSS);
        g.sayAll("O Titã de Magma acordou! Use os cristais gelados para esfriá-lo");
    }

    float bossDamage(Mob m, float dmg) {
        if (m.rise > 0) {
            g.burst(m.x, m.y + 2, m.z, Tex.BASALT_SIDE, 8, 3);
            return dmg * 1.5f;
        }
        if (hintCd <= 0) {
            hintCd = 5;
            g.say("Quente demais! Use um dos cristais gelados do salão");
        }
        return dmg * 0.1f;
    }

    boolean bossTick(Mob m, float dt) {
        m.phaseT -= dt;
        boolean near = false;
        for (int j = 0; j < g.players; j++) {
            Entity e = g.ps[j].e;
            near |= !g.playerDead(j) && Math.hypot(e.x - m.homeX, e.z - m.homeZ) < 17 && Math.abs(e.y - m.homeY) < 14;
        }
        awayT = near ? 0 : awayT + dt;
        if (awayT > 5) {
            g.world.set((int) m.homeX, (int) m.homeY + 1, (int) m.homeZ, Blocks.VOLC_CORE);
            g.sayAll("O Titã voltou a dormir no vulcão");
            return true;
        }
        for (int j = 0; j < g.players && g.playerDead(g.cur); j++) if (!g.playerDead(j)) g.bind(j);
        double dx = g.p.x - m.x, dz = g.p.z - m.z, dist = Math.sqrt(dx * dx + dz * dz) + 1e-6;
        m.walking = false;
        if (m.rise > 0) m.rise = Math.max(0, m.rise - dt);
        else {
            float diff = (float) Math.atan2(-dx, -dz) - m.yaw;
            while (diff > Math.PI) diff -= 2 * Math.PI;
            while (diff < -Math.PI) diff += 2 * Math.PI;
            m.yaw += diff * Math.min(1, dt * 3);
            if (m.phase == 0) {
                m.walking = dist > 2.6;
                if (m.phaseT <= 0) {
                    m.phase = dist < 5 && m.shots >= 0 && g.random() < 0.65 ? 1 : 2; // nunca dois socos seguidos
                    m.phaseT = m.phase == 1 ? 1.1f : 0.9f;
                    m.shots = g.difficulty == 2 ? 5 : 3;
                    g.sfx(m.phase == 1 ? Audio.BOSS : Audio.FUSE);
                }
            } else if (m.phase == 1 && m.phaseT <= 0) {
                g.sfx(Audio.EXPLODE);
                g.burst(m.x, m.y + 0.2, m.z, Tex.LAVA, 30, 7);
                g.adv.eachPlayer(m, 5.5, true, 5, 9, 7);
                m.phase = 0;
                m.shots = -1;
                m.phaseT = 2.6f;
            } else if (m.phase == 2 && m.phaseT <= 0) {
                fireball(m, dx, dz, dist);
                m.phaseT = 0.55f;
                if (--m.shots <= 0) {
                    m.phase = 0;
                    m.phaseT = 2.4f;
                }
            }
        }
        double sp = m.walking ? 1.9 : 0;
        m.vx = -Math.sin(m.yaw) * sp;
        m.vz = -Math.cos(m.yaw) * sp;
        // nao sai do meio do salao
        if (Math.hypot(m.x + m.vx * 0.3 - m.homeX, m.z + m.vz * 0.3 - m.homeZ) > 8.5) m.vx = m.vz = 0;
        m.vy -= 26 * dt;
        m.move(g.world, m.vx * dt, m.vy * dt, m.vz * dt);
        if (m.walking) m.walkAnim += dt * 4;
        if (m.rise <= 0 && g.random() < dt * 8) g.burst(m.x, m.y + 2.6, m.z, Tex.LAVA, 1, 3);
        return false;
    }

    private void fireball(Mob m, double dx, double dz, double dist) {
        double ey = m.y + 3, sp = 11, t = dist / sp;
        Arrow a = new Arrow(m.x + dx / dist * 1.2, ey, m.z + dz / dist * 1.2, dx / dist * sp, (g.p.y + 0.9 - ey) / t + 10 * t, dz / dist * sp);
        a.hostile = true;
        a.kind = 6;
        g.arrows.add(a);
        g.sfx(Audio.BOW);
    }

    void defeated(Mob m) {
        int x = (int) m.homeX, y = (int) m.homeY + 1, z = (int) m.homeZ;
        g.world.set(x, y, z, Blocks.CHEST, 0);
        Container ct = new Container(Blocks.CHEST, x, y, z);
        g.fillLoot(ct);
        ct.inv.add(Blocks.TROPHY_VOLC, 1);
        ct.inv.add(Items.EMBER_ROD, 1);
        ct.inv.add(Items.DIAMOND, 4);
        ct.inv.add(Items.EMERALD, 8);
        ct.inv.add(Items.GOLDEN_APPLE, g.players);
        g.containers.put(Game.key(x, y, z), ct);
        g.sayAll("Titã vencido! O baú do tesouro apareceu no centro do salão");
    }
}
