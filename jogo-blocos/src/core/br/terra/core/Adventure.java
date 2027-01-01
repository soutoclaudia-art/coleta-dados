package br.terra.core;

import java.util.HashSet;
import java.util.Set;

/** 4.1: Torre dos Ventos (5 andares), Altar das Dunas e os dois chefes. */
public final class Adventure {
    /** Canto da escada que sai do andar k (andares pares: 13,13; impares: 2,2). */
    private static int corner(int k) { return (k & 1) == 0 ? 13 : 2; }

    private static final String[] MAZE = {
            ".#L........#", ".###.#.#####", "...#.#.....#", "##.#.#####.#", "L#.#L#...#.#", ".#.###.#.#.#",
            ".#.....#...#", ".#########.#", ".....#.....#", ".#####.#####", "............", "##########.."};
    private static final int[][] LEVER = {{4, 4}, {2, 0}, {0, 4}};
    static final String TOWER = "Torre dos Ventos", ALTAR = "Altar das Dunas";
    private static final String[] FLOOR = {
            "1º andar: suba pulando de pilar em pilar", "2º andar: ache a alavanca certa no labirinto",
            "3º andar: vença os monstros", "4º andar: atravesse sem tocar no redemoinho",
            "5º andar: use o Coração da Torre para acordar o Colosso"};

    private final Game g;
    private final Set<Long> seen = new HashSet<Long>();
    private final int[] lastFloor = {-1, -1};
    private float spotTimer, awayT, hintCd;
    private long waveKey = Long.MIN_VALUE;
    private int wave;

    Adventure(Game g) { this.g = g; }

    // ---------------------------------------------------------------- construcao (na geracao do mundo)
    private static void ladder(Chunk c, int k, int y0, int y1) {
        int q = corner(k);
        for (int y = y0; y <= y1; y++) c.set(q, y, q, Blocks.LADDER, q == 13 ? 2 : 0);
    }

    private static void block(Chunk c, int x, int z, int y0, int y1) {
        for (int y = y0; y <= y1; y++) for (int dz = 0; dz < 2; dz++) for (int dx = 0; dx < 2; dx++) c.set(x + dx, y, z + dz, Blocks.WIND_BRICK);
    }

    static void buildTower(Chunk c, int b) {
        int wb = Blocks.WIND_BRICK, wl = Blocks.WIND_LAMP;
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            boolean in = x >= 1 && x <= 14 && z >= 1 && z <= 14, wall = in && (x == 1 || x == 14 || z == 1 || z == 14);
            for (int y = b + 1; y < Chunk.H; y++) c.set(x, y, z, Blocks.AIR);
            if (!in) {
                if (z == 0 && x >= 6 && x <= 9) for (int y = b - 3; y <= b; y++) c.set(x, y, z, wb);
                continue;
            }
            for (int y = Math.max(3, b - 5); y <= b; y++) c.set(x, y, z, wb);
            if (wall) {
                for (int y = b + 1; y <= b + 30; y++) c.set(x, y, z, wb);
                if ((x + z) % 2 == 0) c.set(x, b + 31, z, wb);
            } else for (int k = 1; k <= 5; k++) c.set(x, b + 6 * k, z, wb);
        }
        // frestas e luzes
        for (int k = 0; k < 5; k++) {
            int y = b + 6 * k + 3;
            for (int q = 5; q <= 10; q += 5) {
                c.set(q, y, 14, Blocks.AIR); c.set(1, y, q, Blocks.AIR); c.set(14, y, q, Blocks.AIR);
                if (k > 0) c.set(q, y, 1, Blocks.AIR);
            }
        }
        int[] four = {6, 9};
        for (int k = 1; k <= 5; k++) {
            if (k == 2 || k == 3) continue;
            for (int x : four) for (int z : four) c.set(x, b + 6 * k, z, wl);
        }
        // luzes embutidas nas paredes
        for (int k = 0; k < 5; k++) for (int q = 3; q <= 12; q += 3) {
            int y = b + 6 * k + 2;
            c.set(q, y, 14, wl); c.set(1, y, q, wl); c.set(14, y, q, wl);
            if (k > 0 || q == 3 || q == 12) c.set(q, y, 1, wl);
        }
        // terreo: porta e pilares
        for (int y = b + 1; y <= b + 3; y++) { c.set(7, y, 1, Blocks.AIR); c.set(8, y, 1, Blocks.AIR); }
        c.set(7, b + 4, 1, wl); c.set(8, b + 4, 1, wl);
        block(c, 3, 4, b + 1, b + 1);
        block(c, 3, 7, b + 1, b + 2);
        block(c, 3, 10, b + 1, b + 2);
        block(c, 7, 10, b + 1, b + 2);
        block(c, 10, 11, b + 1, b + 2);
        block(c, 11, 11, b + 1, b + 2);
        block(c, 12, 12, b + 1, b + 2);
        ladder(c, 0, b + 3, b + 5);
        // labirinto
        for (int j = 0; j < 12; j++) for (int i = 0; i < 12; i++) {
            char q = MAZE[j].charAt(i);
            if (q == '#') for (int y = b + 7; y <= b + 11; y++) c.set(i + 2, y, j + 2, wb);
            else if ((i + j) % 3 == 0) c.set(i + 2, b + 12, j + 2, wl);
        }
        for (int[] l : LEVER) {
            c.set(l[0] + 2, b + 7, l[1] + 2, Blocks.WIND_LEVER);
            c.set(l[0] + 2, b + 12, l[1] + 2, wl);
        }
        ladder(c, 1, b + 7, b + 11);
        // sala dos monstros: quatro colunas
        for (int x = 5; x <= 10; x += 5) for (int z = 5; z <= 10; z += 5) for (int y = b + 13; y <= b + 17; y++) c.set(x, y, z, wb);
        ladder(c, 2, b + 13, b + 17);
        // travessia sobre o redemoinho
        for (int z = 2; z <= 13; z++) for (int x = 2; x <= 13; x++)
            if (!(x >= 12 && z >= 12) && !(x <= 3 && z <= 3)) c.set(x, b + 18, z, Blocks.WIND_VOID);
        int[][] st = {{12, 9, 1}, {12, 5, 1}, {8, 5, 1}, {8, 8, 2}, {4, 8, 2}, {2, 5, 1}};
        for (int[] q : st) {
            block(c, q[0], q[1], b + 19, b + 18 + q[2]);
            c.set(q[0], b + 18, q[1], wl);
            c.set(q[0], b + 24, q[1], wl);
        }
        ladder(c, 3, b + 19, b + 23);
        // arena
        c.set(8, b + 25, 8, Blocks.WIND_CORE);
        ladder(c, 4, b + 25, b + 29);
        for (int k = 0; k < 5; k++) c.set(corner(k), b + 6 * (k + 1), corner(k), Blocks.WIND_SEAL);
    }

    static void buildAltar(Chunk c, int b) {
        for (int z = 4; z <= 12; z++) for (int x = 4; x <= 12; x++) {
            int d = Math.max(Math.abs(x - 8), Math.abs(z - 8));
            for (int y = b - 3; y <= b; y++) c.set(x, y, z, Blocks.SANDSTONE);
            for (int y = b + 1; y <= Math.min(Chunk.H - 1, b + 8); y++) c.set(x, y, z, Blocks.AIR);
            if (d <= 1) c.set(x, b + 1, z, Blocks.SANDSTONE);
        }
        for (int k = 0; k < 4; k++) {
            int x = (k & 1) == 0 ? 4 : 12, z = k < 2 ? 4 : 12;
            for (int y = b + 1; y <= b + 4 - k % 3; y++) c.set(x, y, z, Blocks.SANDSTONE);
            if (k % 3 == 0) c.set(x, b + 5, z, Blocks.TORCH);
        }
        c.set(8, b + 2, 8, Blocks.SAND_ALTAR);
    }

    // ---------------------------------------------------------------- torre em jogo
    /** Base da torre neste chunk, ou -1 (mundos antigos podem ter o chunk ja construido sem ela). */
    private int tower(int cx, int cz) {
        if (g.parkour || !g.world.gen.hasTower(cx, cz)) return -1;
        int b = g.world.gen.structBase(cx, cz);
        return g.world.get(cx * 16 + 1, b + 2, cz * 16 + 2) == Blocks.WIND_BRICK ? b : -1;
    }

    private static int floorOf(double y, int b) {
        if (y < b + 0.5 || y >= b + 30) return -1;
        return Math.min(4, (int) ((y - b - 0.5) / 6));
    }

    private int curCx() { return (int) Math.floor(g.p.x) >> 4; }

    private int curCz() { return (int) Math.floor(g.p.z) >> 4; }

    /** Andar do jogador ligado agora (-1 = fora da torre). */
    int floorNow() {
        int cx = curCx(), cz = curCz(), b = tower(cx, cz);
        if (b < 0) return -1;
        double lx = g.p.x - cx * 16, lz = g.p.z - cz * 16;
        return lx < 1.9 || lz < 1.9 || lx > 14.1 || lz > 14.1 ? -1 : floorOf(g.p.y, b);
    }

    boolean inTower(Entity e) {
        int cx = (int) Math.floor(e.x) >> 4, cz = (int) Math.floor(e.z) >> 4, b = tower(cx, cz);
        double lx = e.x - cx * 16, lz = e.z - cz * 16;
        return b >= 0 && lx >= 1.9 && lz >= 1.9 && lx <= 14.1 && lz <= 14.1 && floorOf(e.y, b) >= 0;
    }

    private boolean open(int cx, int cz, int b, int k) {
        int q = corner(k);
        return g.world.get(cx * 16 + q, b + 6 * (k + 1), cz * 16 + q) != Blocks.WIND_SEAL;
    }

    private void unseal(int cx, int cz, int b, int k) {
        if (open(cx, cz, b, k)) return;
        int q = corner(k), x = cx * 16 + q, z = cz * 16 + q, y = b + 6 * (k + 1);
        g.world.set(x, y, z, Blocks.LADDER, q == 13 ? 2 : 0);
        g.burst(x + 0.5, y - 0.3, z + 0.5, Tex.C_YELLOW, 18, 3);
        g.sfx(Audio.LEVEL_UP);
        g.sayAll(k < 4 ? "O selo se abriu! Suba a escada" : "O alto da torre está aberto!");
    }

    /** Onde comeca o andar k. */
    private double[] startOf(int cx, int cz, int b, int k) {
        double q = k == 0 ? 0 : corner(k - 1) == 13 ? 12.5 : 3.5;
        return new double[]{cx * 16 + (k == 0 ? 8 : q), b + 6 * k + 1.02, cz * 16 + (k == 0 ? 2.6 : q)};
    }

    private void toStart(double[] a) {
        g.p.x = a[0]; g.p.y = a[1]; g.p.z = a[2];
        g.p.vx = g.p.vy = g.p.vz = 0;
        g.resetFall();
    }

    /** Quem desmaia na torre volta ao comeco do andar. */
    double[] respawnAt() {
        int k = floorNow();
        if (k < 0) return null;
        return startOf(curCx(), curCz(), tower(curCx(), curCz()), k);
    }

    /** Um passo para o jogador ligado. */
    void tick(float dt) {
        Entity p = g.p;
        if (p.staffCd > 0) p.staffCd -= dt;
        if (p.hornCd > 0) p.hornCd -= dt;
        if (p.windT > 0) {
            p.windT -= dt;
            g.resetFall();
            if (p.onGround && p.windT < 3.6f || p.inWater) p.windT = 0;
        }
        if (g.cur == 0 && hintCd > 0) hintCd -= dt;
        if (g.parkour || g.inAbyss()) return;
        spotTimer -= dt;
        if (spotTimer <= 0) {
            spotTimer = 1;
            spot();
        }
        int k = floorNow();
        if (k != lastFloor[g.cur]) {
            lastFloor[g.cur] = k;
            if (k >= 0) g.say(open(curCx(), curCz(), tower(curCx(), curCz()), k) ? (k + 1) + "º andar: já vencido, pode subir" : FLOOR[k]);
        }
        if (k < 0 || g.playerDead(g.cur)) return;
        int cx = curCx(), cz = curCz(), b = tower(cx, cz);
        double lx = p.x - cx * 16, lz = p.z - cz * 16;
        if (k == 0 && lx >= 9.7 && lz >= 10 && p.y >= b + 2.9) unseal(cx, cz, b, 0);
        if (k == 2 && !open(cx, cz, b, 2)) waves(cx, cz, b);
        if (k == 3) {
            if (p.onGround && !p.onLadder && g.world.get((int) Math.floor(p.x), (int) Math.floor(p.y - 0.1), (int) Math.floor(p.z)) == Blocks.WIND_VOID) {
                g.burst(p.x, p.y + 0.5, p.z, Tex.WIND_VOID, 14, 3);
                toStart(startOf(cx, cz, b, 3));
                g.sfx(Audio.SPLASH);
                g.say("O vento te levou de volta. Tente outra vez!");
            } else if (lx < 4 && lz < 4 && p.y > b + 18.5) unseal(cx, cz, b, 3);
        }
        // a luta foi interrompida: o coracao volta ao lugar
        if (k == 4 && !open(cx, cz, b, 4) && boss(Mob.COLOSSUS) == null) {
            int x = cx * 16 + 8, z = cz * 16 + 8;
            if (g.world.get(x, b + 25, z) != Blocks.WIND_CORE) g.world.set(x, b + 25, z, Blocks.WIND_CORE);
        }
    }

    private void waves(int cx, int cz, int b) {
        if (g.creative || g.difficulty == 0) {
            unseal(cx, cz, b, 2);
            return;
        }
        long key = Chunk.key(cx, cz);
        if (key != waveKey) {
            waveKey = key;
            wave = 0;
        }
        for (int i = 0; i < g.mobs.size(); i++) if (g.mobs.get(i).tower) return;
        if (wave == 2) {
            wave = 0;
            unseal(cx, cz, b, 2);
            return;
        }
        int n = 2 + wave + (g.players > 1 ? 1 : 0) + (g.difficulty == 2 ? 1 : 0);
        int[][] at = {{12, 12}, {12, 3}, {3, 12}, {7, 12}, {12, 7}};
        for (int i = 0; i < n; i++) {
            Mob m = new Mob(wave == 1 && i % 2 == 1 ? Mob.ARCHER : Mob.SHADOW, cx * 16 + at[i][0] + 0.5, b + 13.02, cz * 16 + at[i][1] + 0.5);
            m.tower = true;
            g.mobs.add(m);
            g.burst(m.x, m.y + 1, m.z, Tex.SMOKE, 8, 2);
        }
        wave++;
        g.sfx(Audio.SHADOW);
        g.say("Onda " + wave + " de 2!");
    }

    // ---------------------------------------------------------------- blocos de usar
    public void useTest(int x, int y, int z) { use(g.world.get(x, y, z), x, y, z); }

    void use(int b, int x, int y, int z) {
        int cx = x >> 4, cz = z >> 4;
        if (b == Blocks.SAND_ALTAR) {
            altar(x, y, z);
            return;
        }
        int base = tower(cx, cz);
        if (base < 0) return;
        if (b == Blocks.WIND_LEVER) {
            boolean on = (g.world.meta(x, y, z) & 1) != 0;
            if (on) return;
            g.world.setMeta(x, y, z, 1);
            g.sfx(Audio.CLICK);
            int[] r = LEVER[(int) (Noise.hash2(g.world.gen.seed ^ 0x1E7EL, cx, cz) * 3) % 3];
            if ((x & 15) == r[0] + 2 && (z & 15) == r[1] + 2) unseal(cx, cz, base, 1);
            else {
                g.burst(x + 0.5, y + 0.6, z + 0.5, Tex.SMOKE, 10, 1.5f);
                g.say("Só saiu fumaça... procure outra alavanca");
            }
            return;
        }
        // coracao da torre
        if (g.creative) {
            g.say("O Colosso só acorda no modo Sobrevivência");
            return;
        }
        if (boss(Mob.COLOSSUS) != null) return;
        g.world.set(x, y, z, Blocks.AIR);
        Mob m = new Mob(Mob.COLOSSUS, x + 0.5, y + 0.02, z + 0.5);
        prepare(m);
        m.homeX = cx;
        m.homeY = base;
        m.homeZ = cz;
        m.phase = 2;
        m.phaseT = 2;
        awayT = 0;
        g.mobs.add(m);
        g.sfx(Audio.BOSS);
        g.sayAll("O Colosso dos Ventos acordou! Pule quando ele bater no chão");
    }

    void prepare(Mob m) {
        m.health = m.maxHealth = m.maxHealth * new float[]{0.6f, 1f, 1.4f}[g.difficulty] * (g.players > 1 ? 1.5f : 1f);
    }

    float power() { return new float[]{0.5f, 1f, 1.4f}[g.difficulty]; }

    private void altar(int x, int y, int z) {
        if (g.creative) {
            g.say("A Serpente só aparece no modo Sobrevivência");
            return;
        }
        if (boss(Mob.SERPENT) != null) return;
        if (g.selectedItem() != Items.GOLD_BAR) {
            g.say("O altar pede uma oferenda: use uma barra de ouro nele");
            return;
        }
        g.inv.takeOne(g.selected);
        Mob m = new Mob(Mob.SERPENT, x + 0.5, y, z + 8.5);
        prepare(m);
        m.homeX = x + 0.5;
        m.homeZ = z + 0.5;
        m.phaseT = 3;
        awayT = 0;
        g.mobs.add(m);
        g.sfx(Audio.BOSS);
        g.sayAll("A Serpente das Dunas despertou! Fuja da areia que treme");
    }

    Mob boss(int type) {
        for (int i = 0; i < g.mobs.size(); i++) if (g.mobs.get(i).type == type) return g.mobs.get(i);
        return null;
    }

    static String bossName(Mob m) {
        return m.type == Mob.MAGMA ? "Titã de Magma" : m.type == Mob.COLOSSUS ? "Colosso dos Ventos" : m.type == Mob.SERPENT ? "Serpente das Dunas" : "Guardião das Sombras";
    }

    static int bossColor(Mob m) { return m.type == Mob.MAGMA ? 0xFFFF6A28 : m.type == Mob.COLOSSUS ? 0xFF50C8D8 : m.type == Mob.SERPENT ? 0xFFE0A040 : 0xFFB03CE0; }

    // ---------------------------------------------------------------- chefes
    /** Dano que passa: cada chefe tem um ponto fraco. (px, pz) = quem bateu. */
    float bossDamage(Mob m, float dmg, double px, double pz) {
        if (m.type == Mob.MAGMA) return g.lands.bossDamage(m, dmg);
        if (m.type == Mob.COLOSSUS) {
            double dx = px - m.x, dz = pz - m.z, l = Math.sqrt(dx * dx + dz * dz) + 1e-6;
            double front = (-Math.sin(m.yaw) * dx - Math.cos(m.yaw) * dz) / l;
            if (front < -0.25) {
                g.burst(m.x + Math.sin(m.yaw), m.y + 2.4, m.z + Math.cos(m.yaw), Tex.WIND_CRYSTAL, 10, 3);
                return dmg * 1.5f;
            }
            hint("A pedra é dura demais... e aquele cristal nas costas?");
            return dmg * 0.15f;
        }
        if (m.rise < 0.3f) return 0;
        if (m.phase == 3) return dmg * 1.6f;
        hint("As escamas seguram o golpe... espere ela abrir a boca!");
        return dmg * 0.3f;
    }

    private void hint(String t) {
        if (hintCd > 0) return;
        hintCd = 5;
        g.say(t);
    }

    /** Devolve true quando o chefe vai embora sem ser vencido. O jogador mais perto ja esta ligado. */
    boolean bossTick(Mob m, float dt) {
        if (g.creative) return true;
        if (m.hurtTime > 0) m.hurtTime -= dt;
        if (m.type == Mob.MAGMA) return g.lands.bossTick(m, dt);
        m.phaseT -= dt;
        boolean near = false;
        for (int j = 0; j < g.players; j++) {
            if (g.playerDead(j)) continue;
            Entity e = g.ps[j].e;
            if (m.type == Mob.COLOSSUS) {
                double lx = e.x - m.homeX * 16, lz = e.z - m.homeZ * 16;
                near |= lx > 1 && lx < 15 && lz > 1 && lz < 15 && e.y > m.homeY + 23 && e.y < m.homeY + 31;
            } else near |= Math.hypot(e.x - m.homeX, e.z - m.homeZ) < 44;
        }
        awayT = near ? 0 : awayT + dt;
        if (awayT > 4) {
            g.sayAll(m.type == Mob.COLOSSUS ? "O Colosso voltou a dormir" : "A Serpente voltou para as dunas");
            return true;
        }
        // mira em alguem de pe
        for (int j = 0; j < g.players && g.playerDead(g.cur); j++) if (!g.playerDead(j)) g.bind(j);
        if (m.type == Mob.COLOSSUS) colossus(m, dt);
        else serpent(m, dt);
        return false;
    }

    private void colossus(Mob m, float dt) {
        double dx = g.p.x - m.x, dz = g.p.z - m.z, dist = Math.sqrt(dx * dx + dz * dz);
        m.walking = false;
        if (m.phase == 0) {
            float diff = (float) Math.atan2(-dx, -dz) - m.yaw;
            while (diff > Math.PI) diff -= 2 * Math.PI;
            while (diff < -Math.PI) diff += 2 * Math.PI;
            float turn = (g.difficulty == 2 ? 1.6f : 1.2f) * dt;
            m.yaw += Math.max(-turn, Math.min(turn, diff));
            m.walking = dist > 2.4 && Math.abs(diff) < 1;
            if (dist < 3.8 && Math.abs(diff) < 1.2 && m.phaseT <= 0) {
                m.phase = 1;
                m.phaseT = 1.1f;
                g.sfx(Audio.BOSS);
            }
        } else if (m.phaseT <= 0) {
            if (m.phase == 1) {
                g.sfx(Audio.EXPLODE);
                g.burst(m.x, m.y + 0.2, m.z, Tex.WIND_BRICK, 26, 6);
                eachPlayer(m, 5.5, true, 5, 9, 7);
                m.phase = 2;
                m.phaseT = g.difficulty == 2 ? 2.3f : 3.2f;
            } else if (m.phase == 2 && m.health < m.maxHealth / 2) {
                m.phase = 3;
                m.phaseT = 0.9f;
                g.sfx(Audio.SPLASH);
                eachPlayer(m, 12, false, 0, 13, 5);
            } else {
                m.phase = 0;
                m.phaseT = 0.8f;
            }
        }
        if (m.phase == 3) g.burst(m.x, m.y + 1.5, m.z, Tex.WIND_CRYSTAL, 2, 7);
        double sp = m.walking ? 1.7 : 0;
        m.vx = -Math.sin(m.yaw) * sp;
        m.vz = -Math.cos(m.yaw) * sp;
        m.vy -= 26 * dt;
        m.move(g.world, m.vx * dt, m.vy * dt, m.vz * dt);
        if (m.walking) m.walkAnim += dt * 4;
    }

    /** Pancada em volta do chefe; se jumpable, quem esta no ar escapa. */
    void eachPlayer(Mob m, double r, boolean jumpable, float dmg, double push, double up) {
        int was = g.cur;
        for (int j = 0; j < g.players; j++) {
            g.bind(j);
            double dx = g.p.x - m.x, dz = g.p.z - m.z, d = Math.sqrt(dx * dx + dz * dz) + 1e-6;
            if (g.playerDead(j) || d > r || Math.abs(g.p.y - m.y) > 4 || jumpable && !g.p.onGround) continue;
            if (dmg > 0) g.mobDamage(dmg * power());
            g.push(dx / d * push, up, dz / d * push);
        }
        g.bind(was);
    }

    private void serpent(Mob m, float dt) {
        double dx = g.p.x - m.x, dz = g.p.z - m.z, dist = Math.sqrt(dx * dx + dz * dz) + 1e-6;
        int bx = (int) Math.floor(m.x), bz = (int) Math.floor(m.z), top = g.world.top(bx, bz);
        if (top >= 0) m.y = top + 1;
        m.vx = m.vy = m.vz = 0;
        float want = m.phase == 2 || m.phase == 3 ? 1 : 0;
        m.rise += Math.max(-dt * 2.4f, Math.min(dt * 5, want - m.rise));
        m.h = 0.2f + 3.1f * m.rise;
        if (m.phase >= 2) {
            float diff = (float) Math.atan2(-dx, -dz) - m.yaw;
            while (diff > Math.PI) diff -= 2 * Math.PI;
            while (diff < -Math.PI) diff += 2 * Math.PI;
            m.yaw += diff * Math.min(1, dt * 4);
        }
        if (m.phase < 2 && g.random() < dt * (m.phase == 1 ? 40 : 14)) g.burst(m.x, m.y + 0.1, m.z, Tex.SAND, m.phase == 1 ? 5 : 3, m.phase == 1 ? 4 : 2);
        if (m.phase == 0) {
            double sp = Math.min(dist, 5.2 * dt), nx = m.x + dx / dist * sp, nz = m.z + dz / dist * sp;
            if (Math.hypot(nx - m.homeX, nz - m.homeZ) < 34) {
                m.x = nx;
                m.z = nz;
            }
        }
        if (m.phase == 2 && m.shots > 0 && m.phaseT < 0.4f + m.shots * 1.0f) {
            m.shots--;
            double ey = m.y + 2.6, ty = g.p.y + 1.1 - ey, d = Math.sqrt(dist * dist + ty * ty) + 1e-6, sp = 17;
            Arrow a = new Arrow(m.x + dx / dist * 0.9, ey, m.z + dz / dist * 0.9, dx / d * sp, ty / d * sp + dist * 0.55, dz / d * sp);
            a.hostile = true;
            a.kind = 5;
            g.arrows.add(a);
            g.sfx(Audio.BOW);
        }
        if (m.phaseT > 0) return;
        switch (m.phase) {
            case 0: m.phase = 1; m.phaseT = g.difficulty == 2 ? 0.8f : 1.1f; g.sfx(Audio.FUSE); break;
            case 1:
                m.phase = 2;
                m.phaseT = 3.2f;
                m.shots = 2;
                g.sfx(Audio.EXPLODE);
                g.burst(m.x, m.y + 0.4, m.z, Tex.SAND, 30, 6);
                eachPlayer(m, 2, false, 4, 7, 10);
                break;
            case 2: m.phase = 3; m.phaseT = g.difficulty == 2 ? 2.2f : 3f; g.sfx(Audio.BOSS); break;
            case 3: m.phase = 4; m.phaseT = 0.6f; break;
            default: m.phase = 0; m.phaseT = 2.2f + (float) g.random(); break;
        }
    }

    /** Premio do chefe vencido (chamado uma vez). */
    void defeated(Mob m) {
        g.addXp(100);
        g.sfx(Audio.FINISH);
        g.skills.gain(Skills.FIGHTER, 20);
        if (m.type == Mob.MAGMA) {
            for (int i = 0; i < 4; i++) g.launchFirework(m.homeX, m.homeY + 24, m.homeZ, i);
            g.lands.defeated(m);
            return;
        }
        for (int i = 0; i < 4; i++) g.launchFirework(m.x + (i % 2) * 2 - 1, m.type == Mob.COLOSSUS ? m.homeY + 32 : m.y + 1, m.z + (i / 2) * 2 - 1, i);
        g.sayAll(m.type == Mob.COLOSSUS ? "Você venceu o Colosso dos Ventos!" : "Você venceu a Serpente das Dunas!");
        int was = g.cur;
        for (int j = 0; j < g.players; j++) {
            g.bind(j);
            g.unlock(m.type == Mob.COLOSSUS ? Game.ACH_TOWER : Game.ACH_SERPENT);
        }
        g.bind(was);
        if (m.type == Mob.SERPENT) {
            g.spawnDrop(Blocks.TROPHY_SAND, 1, 0, m.x, m.y + 1, m.z);
            g.spawnDrop(Items.DUNE_HORN, 1, 0, m.x, m.y + 1, m.z);
            g.spawnDrop(Items.EMERALD, 8, 0, m.x, m.y + 1, m.z);
            g.spawnDrop(Items.DIAMOND, 2, 0, m.x, m.y + 1, m.z);
            g.spawnDrop(Items.GOLDEN_APPLE, g.players, 0, m.x, m.y + 1, m.z);
            return;
        }
        int cx = (int) m.homeX, cz = (int) m.homeZ, b = (int) m.homeY, x = cx * 16 + 8, y = b + 25, z = cz * 16 + 8;
        g.world.set(x, y, z, Blocks.CHEST, 0);
        Container ct = new Container(Blocks.CHEST, x, y, z);
        g.fillLoot(ct);
        ct.inv.add(Blocks.TROPHY_WIND, 1);
        ct.inv.add(Items.WIND_STAFF, 1);
        ct.inv.add(Items.DIAMOND, 3);
        ct.inv.add(Items.EMERALD, 6);
        ct.inv.add(Items.GOLDEN_APPLE, g.players);
        g.containers.put(Game.key(x, y, z), ct);
        unseal(cx, cz, b, 4);
        g.sayAll("Colosso vencido! O baú do tesouro apareceu no centro");
    }

    // ---------------------------------------------------------------- tesouros
    /** Cajado: impulso para o alto sem dano de queda. Trompa: empurra os monstros. */
    boolean useItem(int held) {
        Entity p = g.p;
        if (held == Items.WIND_STAFF) {
            if (p.staffCd > 0) {
                g.say("O cajado está juntando vento... " + (int) Math.ceil(p.staffCd) + " s");
                return true;
            }
            p.staffCd = 5;
            p.windT = 4;
            p.vy = 15;
            p.onGround = false;
            g.burst(p.x, p.y + 0.2, p.z, Tex.WIND_CRYSTAL, 16, 4);
            g.sfx(Audio.SPLASH);
            return true;
        }
        if (held != Items.DUNE_HORN) return false;
        if (p.hornCd > 0) {
            g.say("Recupere o fôlego... " + (int) Math.ceil(p.hornCd) + " s");
            return true;
        }
        p.hornCd = 8;
        g.sfx(Audio.BOSS);
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            if (!m.hostile() || m.type == Mob.BOSS || m.bigBoss()) continue;
            double dx = m.x - p.x, dz = m.z - p.z, d = Math.sqrt(dx * dx + dz * dz) + 1e-6;
            if (d > 11 || Math.abs(m.y - p.y) > 6) continue;
            m.vx = dx / d * 20;
            m.vz = dz / d * 20;
            m.vy = 6;
            m.attackCd = 2;
            g.burst(m.x, m.y + 1, m.z, Tex.SAND, 6, 3);
        }
        return true;
    }

    // ---------------------------------------------------------------- achar no mapa
    private static final int K_TOWER = 0, K_ALTAR = 1, K_TWIN = 2, K_ISLE = 3, K_RUIN = 4, K_VOLC = 5, K_SKY = 6;
    private static final String[] PLACE = {TOWER, ALTAR, TwinTemple.NAME, Lands.ISLE, Lands.RUIN, Lands.VOLCANO, SkyIsles.NAME};
    private static final String[] FOUND = {"Uma torre enorme! Procure a porta", "Um altar antigo no deserto...", "Um templo de dois sóis! Desça pela escada",
            "Uma ilha no céu! Vá de balão", "Há ruínas no fundo do mar! Vá de submarino", "Um vulcão! Procure o túnel na encosta",
            "Ilhas enormes no céu, com um farol! Vá de balão"};

    private boolean exists(int cx, int cz, int kind) {
        WorldGen w = g.world.gen;
        if (kind == K_SKY) {
            if (!w.hasSky(cx, cz)) return false;
            int q = g.world.peek(cx * 16 + 8, SkyIsles.Y + 2, cz * 16 + 8);
            return q < 0 || q == Blocks.SKY_LIGHT;
        }
        if (kind >= K_ISLE) {
            int[] v = kind == K_VOLC ? w.volcanoNear(cx * 16 + 8, cz * 16 + 8) : null;
            if (!(kind == K_ISLE ? w.hasIsle(cx, cz) : kind == K_RUIN ? w.hasSeaRuin(cx, cz) : w.hasVolcano(cx, cz))) return false;
            int q = kind == K_ISLE ? g.world.peek(cx * 16 + 8, Lands.ISLE_Y - 1, cz * 16 + 9) : kind == K_RUIN ? g.world.peek(cx * 16 + 5, w.structBase(cx, cz), cz * 16 + 5)
                    : g.world.peek(v[0] + 7, v[2] - 1, v[1]);
            return q < 0 || q == (kind == K_ISLE ? Blocks.DIRT : kind == K_RUIN ? Blocks.RUIN_BRICK : Blocks.BASALT) || kind == K_ISLE && q == Blocks.STONE;
        }
        boolean altar = kind == K_ALTAR;
        if (!(altar ? w.hasAltar(cx, cz) : kind == K_TWIN ? w.hasTwin(cx, cz) : w.hasTower(cx, cz))) return false;
        if (kind == K_TWIN) {
            int q = g.world.peek(cx * 16 + 1, w.structBase(cx, cz) - 3, cz * 16 + 2);
            return q < 0 || q == Blocks.TWIN_BRICK;
        }
        int b = w.structBase(cx, cz);
        int now = altar ? g.world.peek(cx * 16 + 8, b + 2, cz * 16 + 8) : g.world.peek(cx * 16 + 1, b + 2, cz * 16 + 2);
        return now < 0 || now == (altar ? Blocks.SAND_ALTAR : Blocks.WIND_BRICK);
    }

    private boolean marked(int x, int z) {
        for (Game.Mark m : g.marks) if (m.x == x && m.z == z) return true;
        return false;
    }

    private boolean mark(int cx, int cz, int kind) {
        int x = cx * 16 + 8, z = cz * 16 + 8;
        if (marked(x, z)) return true;
        if (g.marks.size() >= Game.MAX_MARKS) return false;
        Game.Mark m = new Game.Mark();
        m.name = PLACE[kind];
        m.x = x;
        m.y = kind == K_ISLE || kind == K_SKY ? Lands.ISLE_Y + 1 : g.world.gen.structBase(cx, cz) + 1;
        m.z = z;
        if (kind == K_VOLC) {
            // a seta leva para a boca do tunel
            m.y = g.world.gen.volcanoNear(x, z)[2] + 1;
            m.z = z + Lands.VR + 4;
        }
        g.marks.add(m);
        g.saveMarks();
        return true;
    }

    /** 4.5: marca o ponto de mar fundo mais perto (onde a baleia pode nadar). */
    public String findDeep() {
        if (g.inAbyss()) return "Procure na superfície, fora do Abismo";
        if (g.marks.size() >= Game.MAX_MARKS) return "Apague um lugar da lista para marcar outro";
        WorldGen w = g.world.gen;
        int x0 = (int) Math.floor(g.p.x), z0 = (int) Math.floor(g.p.z), top = WorldGen.SEA - 4;
        for (int r = 0; r < 75; r++) for (int i = -r; i <= r; i++) for (int k = 0; k < (r == 0 ? 1 : 4); k++) {
            int x = x0 + 14 * (k == 0 ? i : k == 1 ? -i : k == 2 ? r : -r), z = z0 + 14 * (k == 0 ? -r : k == 1 ? r : i);
            if (w.height(x, z) > top || w.height(x + 6, z) > top + 1 || w.height(x - 6, z) > top + 1 || w.height(x, z + 6) > top + 1 || w.height(x, z - 6) > top + 1
                    || w.hasIsle(x >> 4, z >> 4) || w.isAbyss(x) || w.biome(x, z) == WorldGen.SNOWY || marked(x, z)) continue;
            g.addMark("Mar fundo");
            Game.Mark m = g.marks.get(g.marks.size() - 1);
            m.x = x;
            m.y = WorldGen.SEA;
            m.z = z;
            g.saveMarks();
            return "Mar fundo a " + (int) Math.hypot(x - x0, z - z0) + " blocos. Espere um pouco na água: a baleia aparece";
        }
        return "Nada por perto. Explore mais longe e procure de novo";
    }

    public String find(boolean altar) { return find(altar ? K_ALTAR : K_TOWER); }

    /** Marca a torre (0), o altar (1) ou o templo gemeo (2) mais perto que ainda nao esta na lista. */
    public String find(int altar) {
        if (g.inAbyss()) return "Procure na superfície, fora do Abismo";
        if (g.marks.size() >= Game.MAX_MARKS) return "Apague um lugar da lista para marcar outro";
        int px = curCx(), pz = curCz(), bx = 0, bz = 0;
        double best = 1e18;
        for (int r = 0; r <= 80 && r * r <= best; r++)
            for (int dz = -r; dz <= r; dz++)
                for (int dx = -r; dx <= r; dx += Math.abs(dz) == r ? 1 : Math.max(1, 2 * r)) {
                    double d = dx * dx + dz * dz;
                    if (d >= best || !exists(px + dx, pz + dz, altar) || marked((px + dx) * 16 + 8, (pz + dz) * 16 + 8)) continue;
                    best = d;
                    bx = px + dx;
                    bz = pz + dz;
                }
        if (best > 1e17 && altar >= K_ISLE) return "Nada por perto. Explore mais longe e procure de novo";
        if (best > 1e17) return altar == K_ALTAR ? "Nenhum altar por perto. Procure um deserto" : (altar == K_TWIN ? "Nenhum templo" : "Nenhuma torre") + " por perto. Explore mais longe";
        mark(bx, bz, altar);
        seen.add(Chunk.key(bx, bz));
        return PLACE[altar] + " a " + (int) (Math.sqrt(best) * 16) + " blocos: siga a seta";
    }

    private void spot() {
        int px = curCx(), pz = curCz();
        for (int dz = -3; dz <= 3; dz++) for (int dx = -3; dx <= 3; dx++) {
            int cx = px + dx, cz = pz + dz;
            if (seen.contains(Chunk.key(cx, cz)) || !g.world.loaded(cx * 16, cz * 16)) continue;
            int kind = -1;
            for (int i = 0; i < PLACE.length && kind < 0; i++) if (exists(cx, cz, i)) kind = i;
            if (kind < 0) continue;
            seen.add(Chunk.key(cx, cz));
            if (marked(cx * 16 + 8, cz * 16 + 8)) continue;
            // ilhas e ruinas sao comuns: so a primeira entra sozinha na lista
            boolean again = false;
            if (kind == K_ISLE || kind == K_RUIN) for (Game.Mark m : g.marks) again |= m.name.equals(PLACE[kind]);
            if (again) continue;
            boolean ok = mark(cx, cz, kind);
            g.say(FOUND[kind] + (ok ? " (marcado nos seus lugares)" : ""));
        }
    }
}
