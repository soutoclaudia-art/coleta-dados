package br.terra.core;

import java.util.HashMap;
import java.util.Map;

/**
 * 4.3: Templo Gemeo, uma masmorra para dois. Quatro salas, uma embaixo da outra, cada uma com um lado esquerdo e um direito:
 * portoes que so um abre para o outro, alavancas juntas, um caminho que um ve e o outro anda, e os guardioes do tesouro.
 * Sozinho tambem da: as placas e alavancas ficam ligadas por mais tempo.
 */
public final class TwinTemple {
    static final String NAME = "Templo Gêmeo";
    private static final int ROOMS = 4;
    /** Segundos que placa, alavanca e mapa ficam ligados depois que o jogador sai (em dupla / sozinho). */
    private static final float PLATE2 = 0.5f, PLATE1 = 14, LEVER2 = 4, LEVER1 = 22, MAP2 = 0.5f, MAP1 = 12;
    private static final String[] PAIR = {
            "Sala 1: fique na placa para abrir o portão do seu amigo", "Sala 2: cada um de um lado, puxem as alavancas juntos",
            "Sala 3: na placa da esquerda aparece o caminho. Guie seu amigo!", "Sala 4: protejam-se! Os guardiões do tesouro"};
    private static final String[] SOLO = {
            "Sala 1: a placa segura o portão aberto por alguns segundos", "Sala 2: puxe as duas alavancas antes que a primeira volte",
            "Sala 3: pise na placa da esquerda e decore o caminho", "Sala 4: vença os guardiões do tesouro"};

    private final Game g;
    private final Map<Long, Float> on = new HashMap<Long, Float>();
    private final int[] lastRoom = {-1, -1};
    private long waveKey = Long.MIN_VALUE;
    private int wave;

    TwinTemple(Game g) { this.g = g; }

    // ---------------------------------------------------------------- medidas
    /** Altura do piso da sala k, com o chao de fora em b. */
    private static int floor(int b, int k) { return b - 6 - 5 * k; }

    /** Distancia da entrada (2..13) para a coordenada z: as salas alternam de lado. */
    private static int z(int k, int t) { return (k & 1) == 0 ? t : 15 - t; }

    private static int turn(int z) { return z == 13 ? 2 : 0; }

    /** Colunas (0..4) do caminho seguro: na fileira r vale tudo entre c[r] e c[r + 1]. */
    static int[] path(long seed, int cx, int cz) {
        int[] c = new int[6];
        for (int i = 0; i < 6; i++) c[i] = (int) (Noise.hash3(seed ^ 0x9A7EL, cx, i, cz) * 5) % 5;
        for (int i = 1; i < 6; i++) if (c[i] == c[i - 1]) c[i] = (c[i] + 2) % 5;
        return c;
    }

    static boolean safe(int[] c, int row, int col) { return col >= Math.min(c[row], c[row + 1]) && col <= Math.max(c[row], c[row + 1]); }

    // ---------------------------------------------------------------- construcao (na geracao do mundo)
    static void build(Chunk c, int b) {
        int br = Blocks.TWIN_BRICK, lamp = Blocks.TWIN_LAMP;
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            for (int y = b + 1; y <= Math.min(Chunk.H - 1, b + 9); y++) c.set(x, y, z, Blocks.AIR);
            if (x == 0 || z == 0 || x == 15 || z == 15) {
                c.set(x, b, z, br);
                continue;
            }
            boolean wall = x == 1 || x == 14 || z == 1 || z == 14;
            for (int y = floor(b, ROOMS - 1) - 1; y <= b; y++) c.set(x, y, z, br);
            if (!wall) for (int k = 0; k < ROOMS; k++) for (int y = 1; y <= 4; y++) c.set(x, floor(b, k) + y, z, Blocks.AIR);
        }
        for (int k = 0; k < ROOMS; k++) {
            int f = floor(b, k);
            for (int q = 3; q <= 12; q += 3) {
                c.set(1, f + 3, q, lamp); c.set(14, f + 3, q, lamp);
                c.set(q, f + 3, 1, lamp); c.set(q, f + 3, 14, lamp);
            }
            // parede do meio, com janelas para um ver o outro
            if (k < 3) for (int t = 5; t <= 13; t++) for (int x = 7; x <= 8; x++) for (int y = 1; y <= 4; y++)
                c.set(x, f + y, z(k, t), y == 2 && t % 2 == 1 ? Blocks.AIR : y == 3 && t % 4 == 0 ? lamp : br);
            // luzes no teto (na ultima sala, no meio: em cima dela ficam o mapa e o piso falso)
            for (int t = 4; t <= 12; t += 4) for (int x = k < 3 ? 4 : 7; x <= 11; x += k < 3 ? 7 : 9) c.set(x, f + 5, z(k, t), lamp);
            // escadas que descem para esta sala
            int e = z(k, 2);
            for (int x = 3; x <= 12; x += 9) {
                for (int y = f + 1; y < f + 5; y++) c.set(x, y, e, Blocks.LADDER, turn(e));
                if (k > 0) c.set(x, f + 5, e, Blocks.TWIN_SEAL);
            }
        }
        for (int x = 3; x <= 12; x += 9) for (int y = b - 1; y <= b; y++) c.set(x, y, 2, Blocks.LADDER, 0);
        // sala 1: dois portoes e tres placas
        int f = floor(b, 0);
        for (int x = 2; x <= 13; x++) if (x != 7 && x != 8) for (int y = 1; y <= 4; y++)
            c.set(x, f + y, 6, (x == 4 || x == 11) && y <= 2 ? Blocks.TWIN_GATE : br);
        c.set(4, f + 1, 4, Blocks.TWIN_PLATE);
        c.set(11, f + 1, 9, Blocks.TWIN_PLATE);
        c.set(4, f + 1, 9, Blocks.TWIN_PLATE);
        // sala 2: zigue-zague ate as alavancas
        f = floor(b, 1);
        for (int i = 0; i < 3; i++) for (int q = 0; q < 5; q++) if (q != (i == 1 ? 0 : 4)) for (int y = 1; y <= 4; y++) {
            c.set(2 + q, f + y, z(1, 6 + 2 * i), br);
            c.set(13 - q, f + y, z(1, 6 + 2 * i), br);
        }
        c.set(5, f + 1, z(1, 12), Blocks.TWIN_LEVER);
        c.set(10, f + 1, z(1, 12), Blocks.TWIN_LEVER);
        // sala 3: placa que mostra o caminho a esquerda, piso falso a direita
        f = floor(b, 2);
        c.set(4, f + 1, z(2, 6), Blocks.TWIN_PLATE);
        for (int r = 0; r < 5; r++) for (int x = 9; x <= 13; x++) c.set(x, f, z(2, 6 + r), Blocks.TWIN_TILE);
        // sala 4: colunas e o cofre
        f = floor(b, 3);
        for (int x = 5; x <= 10; x += 5) for (int zz = 5; zz <= 10; zz += 5) for (int y = 1; y <= 4; y++) c.set(x, f + y, zz, y == 2 ? lamp : br);
        c.set(8, f + 1, 8, Blocks.TWIN_CORE);
        // do lado de fora: duas estatuas iguais, uma diante da outra, e um arco
        for (int x = 2; x <= 13; x += 11) for (int y = 1; y <= 4; y++) c.set(x, b + y, 8, y == 3 ? lamp : br);
        for (int s = 0; s < 2; s++) {
            int x = s == 0 ? 5 : 10;
            for (int y = 1; y <= 6; y++) c.set(x, b + y, 11, br);
            c.set(x + (s == 0 ? -1 : 1), b + 4, 11, br);
            c.set(x + (s == 0 ? 1 : -1), b + 4, 11, br);
            c.set(x, b + 5, 11, lamp);
        }
        for (int x = 5; x <= 10; x++) c.set(x, b + 7, 11, x == 7 || x == 8 ? lamp : br);
    }

    // ---------------------------------------------------------------- em jogo
    /** Altura do chao de fora se ha um templo neste chunk, ou -1. */
    private int base(int cx, int cz) {
        if (g.parkour || !g.world.gen.hasTwin(cx, cz)) return -1;
        int b = g.world.gen.structBase(cx, cz);
        return g.world.get(cx * 16 + 1, b - 3, cz * 16 + 2) == Blocks.TWIN_BRICK ? b : -1;
    }

    private static int room(Entity e, int b) {
        double lx = e.x - (((int) Math.floor(e.x) >> 4) << 4), lz = e.z - (((int) Math.floor(e.z) >> 4) << 4);
        if (lx < 1.9 || lz < 1.9 || lx > 14.1 || lz > 14.1) return -1;
        for (int k = 0; k < ROOMS; k++) if (e.y >= floor(b, k) + 0.5 && e.y < floor(b, k) + 5.5) return k;
        return -1;
    }

    /** Sala do jogador ligado agora (-1 = fora). */
    int roomNow() {
        int b = base(cx(g.p), cz(g.p));
        return b < 0 ? -1 : room(g.p, b);
    }

    public int roomTest() { return roomNow(); }

    private static int cx(Entity e) { return (int) Math.floor(e.x) >> 4; }

    private static int cz(Entity e) { return (int) Math.floor(e.z) >> 4; }

    private static double[] startOf(int cx, int cz, int b, int k, boolean right) {
        return new double[]{cx * 16 + (right ? 11.5 : 4.5), floor(b, k) + 1.02, cz * 16 + z(k, 3) + 0.5};
    }

    /** Quem desmaia no templo volta ao comeco da sala. */
    double[] respawnAt() {
        int k = roomNow();
        return k < 0 ? null : startOf(cx(g.p), cz(g.p), base(cx(g.p), cz(g.p)), k, g.p.x - cx(g.p) * 16 >= 8);
    }

    private boolean solved(int cx, int cz, int b, int k) {
        return k >= ROOMS - 1 || g.world.get(cx * 16 + 3, floor(b, k), cz * 16 + z(k, 13)) != Blocks.TWIN_SEAL;
    }

    private void solve(int cx, int cz, int b, int k) {
        if (solved(cx, cz, b, k)) return;
        int zz = z(k, 13), y = floor(b, k);
        for (int x = 3; x <= 12; x += 9) {
            g.world.set(cx * 16 + x, y, cz * 16 + zz, Blocks.LADDER, turn(zz));
            g.burst(cx * 16 + x + 0.5, y + 1.3, cz * 16 + zz + 0.5, Tex.C_YELLOW, 16, 3);
        }
        g.sfx(Audio.LEVEL_UP);
        g.sayAll(k < 2 ? "Conseguiram! O chão se abriu: desçam a escada do fundo" : "O caminho está livre! Falta só a última sala");
    }

    /** Placa: ligada enquanto alguem esta em cima (e mais um pouco). */
    private boolean plate(int cx, int cz, int x, int y, int zz, float hold, float dt) {
        int wx = cx * 16 + x, wz = cz * 16 + zz;
        boolean step = false;
        for (int i = 0; i < g.players; i++) {
            Entity e = g.playerEntity(i);
            step |= !g.playerDead(i) && Math.floor(e.x) == wx && Math.floor(e.z) == wz && e.y > y - 0.1 && e.y < y + 0.7;
        }
        return timer(wx, y, wz, step ? hold : -1, dt);
    }

    /** Relogio de um mecanismo: set >= 0 liga de novo; devolve se ainda esta ligado. */
    private boolean timer(int x, int y, int z, float set, float dt) {
        long k = Game.key(x, y, z);
        Float v = on.get(k);
        float t = set >= 0 ? set : v == null ? 0 : v - dt;
        if (t > 0) on.put(k, t);
        else on.remove(k);
        if (g.world.meta(x, y, z) != (t > 0 ? 1 : 0)) {
            g.world.setMeta(x, y, z, t > 0 ? 1 : 0);
            g.sfx(Audio.CLICK);
        }
        return t > 0;
    }

    private void gate(int cx, int cz, int x, int y, int zz, boolean open) {
        int wx = cx * 16 + x, wz = cz * 16 + zz;
        boolean now = g.world.get(wx, y, wz) != Blocks.TWIN_GATE;
        if (now == open) return;
        if (!open) for (int i = 0; i < g.players; i++) { // nunca fecha em cima de alguem
            Entity e = g.playerEntity(i);
            if (Math.abs(e.x - wx - 0.5) < 0.85 && Math.abs(e.z - wz - 0.5) < 0.85) return;
        }
        for (int h = 0; h < 2; h++) if (open || g.world.get(wx, y + h, wz) == Blocks.AIR) g.world.set(wx, y + h, wz, open ? Blocks.AIR : Blocks.TWIN_GATE);
        g.sfx(Audio.DOOR);
    }

    /** Um passo para o jogador ligado; os mecanismos de cada templo andam uma vez por quadro. */
    void tick(float dt) {
        Entity p = g.p;
        if (p.amuletCd > 0) p.amuletCd -= dt;
        if (g.parkour || g.inAbyss()) return;
        int cx = cx(p), cz = cz(p), b = base(cx, cz), k = b < 0 ? -1 : room(p, b);
        if (k != lastRoom[g.cur]) {
            lastRoom[g.cur] = k;
            if (k >= 0) g.say(k < 3 && solved(cx, cz, b, k) ? "Sala " + (k + 1) + ": já vencida, pode descer" : (g.players > 1 ? PAIR : SOLO)[k]);
        }
        if (k < 0) return;
        g.resetFall();
        if (g.playerDead(g.cur)) return;
        if (k == 2) falseFloor(cx, cz, b);
        for (int i = 0; i < g.cur; i++) {
            Entity e = g.playerEntity(i);
            if (cx(e) == cx && cz(e) == cz && room(e, b) >= 0 && !g.playerDead(i)) return; // o outro ja cuidou deste templo
        }
        boolean solo = g.players < 2;
        if (!solved(cx, cz, b, 0)) {
            int f = floor(b, 0) + 1;
            float hold = solo ? PLATE1 : PLATE2;
            boolean a = plate(cx, cz, 4, f, 4, hold, dt), r = plate(cx, cz, 11, f, 9, hold, dt), l = plate(cx, cz, 4, f, 9, hold, dt);
            gate(cx, cz, 11, f, 6, a || r);
            gate(cx, cz, 4, f, 6, r || l);
            if (r && l) {
                gate(cx, cz, 11, f, 6, true);
                gate(cx, cz, 4, f, 6, true);
                solve(cx, cz, b, 0);
            }
        }
        if (!solved(cx, cz, b, 1)) {
            int f = floor(b, 1) + 1, zz = z(1, 12);
            boolean l = timer(cx * 16 + 5, f, cz * 16 + zz, -1, dt), r = timer(cx * 16 + 10, f, cz * 16 + zz, -1, dt);
            if (l && r) solve(cx, cz, b, 1);
        }
        if (!solved(cx, cz, b, 2)) map(cx, cz, b, plate(cx, cz, 4, floor(b, 2) + 1, z(2, 6), solo ? MAP1 : MAP2, dt));
        if (k == 3 || roomOfOther(cx, cz, b) == 3) guards(cx, cz, b);
    }

    private int roomOfOther(int cx, int cz, int b) {
        if (g.players < 2) return -1;
        Entity e = g.playerEntity(1 - g.cur);
        return cx(e) == cx && cz(e) == cz ? room(e, b) : -1;
    }

    /** Acende no chao da esquerda o desenho do caminho da direita. */
    private void map(int cx, int cz, int b, boolean show) {
        int[] c = path(g.world.gen.seed, cx, cz);
        int f = floor(b, 2);
        for (int r = 0; r < 5; r++) for (int q = 0; q < 5; q++) {
            if (!safe(c, r, q)) continue;
            int x = cx * 16 + 2 + q, zz = cz * 16 + z(2, 8 + r), want = show ? Blocks.TWIN_MARK : Blocks.TWIN_BRICK;
            if (g.world.get(x, f, zz) != want) g.world.set(x, f, zz, want);
        }
    }

    private void falseFloor(int cx, int cz, int b) {
        Entity p = g.p;
        int f = floor(b, 2), x = (int) Math.floor(p.x) - cx * 16, t = (int) Math.floor(p.z) - cz * 16;
        if (x < 9 || solved(cx, cz, b, 2)) return;
        if (t >= 11 && p.y < f + 2.5) {
            solve(cx, cz, b, 2);
            return;
        }
        int r = t - 6;
        if (r < 0 || r > 4 || p.y > f + 1.1 || !p.onGround || safe(path(g.world.gen.seed, cx, cz), r, x - 9)) return;
        g.burst(p.x, p.y + 0.4, p.z, Tex.SMOKE, 14, 2.5f);
        double[] a = startOf(cx, cz, b, 2, true);
        p.x = a[0]; p.y = a[1]; p.z = a[2];
        p.vx = p.vy = p.vz = 0;
        g.resetFall();
        g.sfx(Audio.SPLASH);
        g.say("Piso falso! Você voltou ao começo da sala");
    }

    private void guards(int cx, int cz, int b) {
        int x = cx * 16 + 8, y = floor(b, 3) + 1, zz = cz * 16 + 8;
        if (g.world.get(x, y, zz) != Blocks.TWIN_CORE) return;
        long key = Chunk.key(cx, cz);
        if (key != waveKey) {
            waveKey = key;
            wave = 0;
        }
        for (int i = 0; i < g.mobs.size(); i++) if (g.mobs.get(i).tower) return;
        if (wave == 2 || g.creative || g.difficulty == 0) {
            wave = 0;
            treasure(x, y, zz);
            return;
        }
        int n = 2 + wave + (g.players > 1 ? 1 : 0) + (g.difficulty == 2 ? 1 : 0);
        int[][] at = {{3, 3}, {12, 3}, {12, 12}, {3, 12}, {7, 3}};
        for (int i = 0; i < n; i++) {
            Mob m = new Mob(wave == 1 && i % 2 == 1 ? Mob.ARCHER : Mob.SHADOW, cx * 16 + at[i][0] + 0.5, y + 0.02, cz * 16 + at[i][1] + 0.5);
            m.tower = true;
            g.mobs.add(m);
            g.burst(m.x, m.y + 1, m.z, Tex.SMOKE, 8, 2);
        }
        wave++;
        g.sfx(Audio.SHADOW);
        g.sayAll("Guardiões! Onda " + wave + " de 2");
    }

    private void treasure(int x, int y, int z) {
        g.world.set(x, y, z, Blocks.CHEST, 0);
        Container ct = new Container(Blocks.CHEST, x, y, z);
        g.fillLoot(ct);
        ct.inv.add(Items.TWIN_AMULET, 1);
        ct.inv.add(Items.TWIN_AMULET, 1);
        ct.inv.add(Items.DIAMOND, 4);
        ct.inv.add(Items.EMERALD, 8);
        ct.inv.add(Items.GOLDEN_APPLE, 2);
        g.containers.put(Game.key(x, y, z), ct);
        int was = g.cur;
        for (int i = 0; i < g.players; i++) {
            g.bind(i);
            g.unlock(Game.ACH_TWIN);
        }
        g.bind(was);
        g.burst(x + 0.5, y + 1, z + 0.5, Tex.C_YELLOW, 24, 4);
        g.sfx(Audio.ACHIEVE);
        g.sayAll("O cofre se abriu! O tesouro é de vocês");
    }

    /** Alavanca do templo. */
    void use(int x, int y, int z) {
        int cx = x >> 4, cz = z >> 4, b = base(cx, cz);
        if (b < 0 || solved(cx, cz, b, 1)) return;
        timer(x, y, z, g.players < 2 ? LEVER1 : LEVER2, 0);
        int ox = cx * 16 + ((x & 15) == 5 ? 10 : 5);
        if (g.world.meta(ox, y, z) == 0) g.sayAll(g.players > 1 ? "Uma alavanca puxada! Puxem a outra, rápido" : "Agora a outra, antes que esta volte!");
    }

    // ---------------------------------------------------------------- amuleto
    /** Leva ate o amigo; sozinho, leva para casa. */
    boolean useItem(int held) {
        if (held != Items.TWIN_AMULET) return false;
        Entity p = g.p;
        if (p.amuletCd > 0) {
            g.say("O amuleto está recarregando... " + (int) Math.ceil(p.amuletCd) + " s");
            return true;
        }
        if (g.adv.floorNow() >= 0 || roomNow() >= 0) {
            g.say("O amuleto não funciona aqui dentro");
            return true;
        }
        boolean pair = g.players > 1;
        double x = 0, y = 0, z = 0;
        if (pair) {
            int o = 1 - g.cur;
            Entity e = g.playerEntity(o);
            if (g.playerDead(o)) {
                g.say("Espere seu amigo voltar");
                return true;
            }
            if (g.world.gen.isAbyss((int) Math.floor(e.x)) != g.inAbyss()) {
                g.say("Seu amigo está em outra dimensão");
                return true;
            }
            int b = base(cx(e), cz(e));
            if (b >= 0 && room(e, b) >= 0 || g.adv.inTower(e)) {
                g.say("Seu amigo está num lugar protegido: vá a pé");
                return true;
            }
            x = e.x; y = e.y; z = e.z;
            if (p.boxFree(g.world, x + 0.7, y, z)) x += 0.7;
            else if (p.boxFree(g.world, x - 0.7, y, z)) x -= 0.7;
        } else if (g.inAbyss()) {
            g.say("Aqui o amuleto não acha o caminho de casa");
            return true;
        }
        g.leaveVehicle();
        g.burst(p.x, p.y + 1, p.z, Tex.TWIN_LAMP, 16, 3);
        if (pair) {
            p.x = x; p.y = y; p.z = z;
            p.vx = p.vy = p.vz = 0;
        } else g.goHome();
        g.resetFall();
        p.amuletCd = 15;
        g.burst(p.x, p.y + 1, p.z, Tex.TWIN_LAMP, 16, 3);
        g.sfx(Audio.LEVEL_UP);
        g.say(pair ? "Você está com o seu amigo" : "De volta para casa");
        return true;
    }
}
