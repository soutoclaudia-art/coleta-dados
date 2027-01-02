package br.terra.core;

/** 4.6: desafios para 1 ou 2 jogadores: corrida de balao pelas argolas e defesa do cristal em ondas. */
public final class Trials {
    public static final int NONE = 0, RINGS = 1, DEFENCE = 2;
    public static final String[] NAME = {"", "Corrida de balão", "Defesa do cristal"};
    public static final int COUNT = 12, WAVES = 8, CRYSTAL = 100;
    public static final double RING_R = 3.2;
    private static final float RING_TIME = 180;

    private final Game g;
    public int kind;
    /** Contagem para comecar e tempo que passou na corrida. */
    public float count, time;
    // corrida
    public double[][] pts;
    public final int[] next = new int[2];
    private final Mob[] balloon = new Mob[2];
    private final double[][] home = new double[2][3];
    // defesa
    public double cx, cy, cz;
    public float hp, pause, hitT;
    public int wave, left;
    private int toSpawn;
    private float spawnT, awayT, stuckT;

    Trials(Game g) { this.g = g; }

    public boolean on() { return kind != NONE; }

    public boolean locked() { return kind == RINGS && count > 0; }

    /** Comeca; devolve o motivo se nao der. */
    public String start(int k) {
        for (int j = 0; j < g.players; j++) if (g.playerOut(j)) return "Espere ficar de pé";
        if (g.mini.on()) g.mini.stop();
        stop();
        int was = g.cur;
        g.bind(0);
        String err = g.inAbyss() ? "Jogue na superfície, fora do Abismo" : k == RINGS ? rings() : defence();
        g.bind(was);
        if (err == null) {
            kind = k;
            count = k == RINGS ? 3.99f : 0;
            time = 0;
        }
        return err;
    }

    // ---------------------------------------------------------------- argolas
    private String rings() {
        double x0 = g.p.x, z0 = g.p.z;
        int top = 0;
        for (int x = -36; x <= 36; x += 3) for (int z = -36; z <= 36; z += 3) top = Math.max(top, g.world.top((int) x0 + x, (int) z0 + z));
        double base = Math.min(74, Math.max(40, top + 7)), a0 = Math.atan2(-Math.cos(g.p.yaw), -Math.sin(g.p.yaw));
        pts = new double[COUNT][];
        for (int i = 0; i < COUNT; i++) {
            double a = a0 + i * 0.85, r = 20 + i % 3 * 6;
            pts[i] = new double[]{x0 + Math.cos(a) * r, base + 4 + 4 * Math.sin(i * 1.3), z0 + Math.sin(a) * r};
        }
        for (int j = 0; j < g.players; j++) {
            g.bind(j);
            g.leaveMount();
            home[j][0] = g.p.x; home[j][1] = g.p.y; home[j][2] = g.p.z;
            double side = g.players > 1 ? j == 0 ? -2.5 : 2.5 : 0;
            Mob b = new Mob(Mob.BALLOON, x0 - Math.sin(a0) * side, base, z0 + Math.cos(a0) * side);
            b.mini = true;
            b.yaw = g.p.yaw = (float) Math.atan2(-(pts[0][0] - b.x), -(pts[0][2] - b.z));
            g.pitch = 0;
            g.flying = false;
            g.p.gliding = false;
            balloon[j] = b;
            next[j] = 0;
            g.mobs.add(b);
            g.boardQuiet(b);
        }
        return null;
    }

    private void ringTick(float dt) {
        for (int j = 0; j < 2; j++) if (balloon[j] != null && (j >= g.players || balloon[j].rider != j || g.playerOut(j))) {
            stop();
            g.sayAll("Corrida interrompida");
            return;
        }
        if (count > 0) {
            int was = (int) count;
            count -= dt;
            if ((int) count != was) g.sfx(count > 0 ? Audio.CLICK : Audio.CHECKPOINT);
            return;
        }
        time += dt;
        for (int j = 0; j < g.players; j++) {
            Entity e = g.ps[j].e;
            double[] q = pts[next[j]];
            double dx = e.x - q[0], dy = e.y + 1.2 - q[1], dz = e.z - q[2];
            if (dx * dx + dy * dy + dz * dz > RING_R * RING_R) continue;
            g.burst(q[0], q[1], q[2], Tex.C_YELLOW, 18, 4);
            g.sfx(Audio.CHECKPOINT);
            if (++next[j] < COUNT) continue;
            float t = time;
            boolean two = g.players > 1;
            if (two) g.mini.wins[j]++;
            stop();
            g.sfx(Audio.FINISH);
            for (int i = 0; i < 3; i++) g.launchFirework(home[j][0] + (i - 1) * 2.5, home[j][1] + 1, home[j][2], i);
            g.sayAll((two ? Records.PLAYER[j] + " venceu! " : "Chegou! ") + Records.text(Records.RINGS, t));
            g.records.submit(Records.RINGS, j, t);
            return;
        }
        if (time > RING_TIME) {
            stop();
            g.sayAll("O tempo acabou. Tente de novo!");
        }
    }

    // ---------------------------------------------------------------- defesa
    private String defence() {
        if (g.creative) return "A defesa é só no modo Sobrevivência";
        if (g.difficulty == 0) return "No Pacífico não há monstros: mude a dificuldade para jogar";
        cx = Math.floor(g.p.x) + 0.5;
        cz = Math.floor(g.p.z) + 0.5;
        cy = Math.floor(g.p.y + 0.01);
        int ok = 0;
        for (int i = 0; i < 24; i++) if (spot(i * Math.PI / 12, 15) != null) ok++;
        if (ok < 8) return "Precisa de um lugar mais aberto e plano em volta";
        hp = CRYSTAL;
        wave = 0;
        pause = 8;
        left = toSpawn = 0;
        awayT = hitT = 0;
        return null;
    }

    private double[] spot(double a, double r) {
        int x = (int) Math.floor(cx + Math.cos(a) * r), z = (int) Math.floor(cz + Math.sin(a) * r);
        if (!g.world.loaded(x, z)) return null;
        int y = g.world.top(x, z);
        if (y < 1 || Math.abs(y + 1 - cy) > 6 || Blocks.liquid(g.world.get(x, y, z)) || Blocks.wet(g.world.get(x, y, z))) return null;
        return new double[]{x + 0.5, y + 1.02, z + 0.5};
    }

    /** Quantos monstros vem na onda: cresce devagar, e mais com dois jogadores ou no Dificil. */
    int size(int w) { return (int) ((2 + w) * (g.players > 1 ? 1.5f : 1f)) + (g.difficulty == 2 ? 1 : 0); }

    private void spawnOne() {
        double[] s = null;
        for (int i = 0; i < 30 && s == null; i++) s = spot(g.random() * Math.PI * 2, 13 + g.random() * 5);
        if (s == null) return; // tenta de novo no proximo passo
        double r = g.random();
        // sem Estourao: a defesa nunca quebra a casa de ninguem
        int type = wave >= 3 && r < 0.25 ? Mob.ARCHER : wave >= 2 && r < 0.5 ? Mob.SPIDER : Mob.SHADOW;
        Mob m = new Mob(type, s[0], s[1], s[2]);
        if (!m.boxFree(g.world, m.x, m.y, m.z)) return;
        m.siege = true;
        if (wave >= 5) g.giveArmor(m);
        g.mobs.add(m);
        g.burst(s[0], s[1] + 0.8, s[2], Tex.SMOKE, 8, 2);
        toSpawn--;
    }

    /** Um monstro bateu no cristal. */
    void hurt(float d) {
        if (kind != DEFENCE) return;
        hp -= d;
        hitT = 0.3f;
        g.sfx(Audio.HIT);
    }

    private void defenceTick(float dt) {
        if (hitT > 0) hitT -= dt;
        boolean alive = false, near = false;
        for (int j = 0; j < g.players; j++) {
            Entity e = g.ps[j].e;
            alive |= !g.playerOut(j);
            near |= Math.hypot(e.x - cx, e.z - cz) < 45;
        }
        if (!alive || g.creative || g.difficulty == 0) { end("A defesa parou"); return; }
        if (hp <= 0) {
            g.burst(cx, cy + 1.2, cz, Tex.SKY_BAND + 4, 30, 5);
            g.sfx(Audio.EXPLODE);
            end("O cristal quebrou");
            return;
        }
        awayT = near ? 0 : awayT + dt;
        if (awayT > 12) { end("Você saiu de perto do cristal"); return; }
        left = toSpawn;
        int out = 0;
        Mob far = null;
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            if (!m.siege || m.health <= 0) continue;
            out++;
            if (Math.hypot(m.x - cx, m.z - cz) > 28 || Math.abs(m.y - cy) > 11) far = m;
        }
        left += out;
        if (pause > 0) {
            int was = (int) pause;
            pause -= dt;
            if (pause < 4 && (int) pause != was) g.sfx(Audio.CLICK);
            if (pause > 0) return;
            wave++;
            toSpawn = left = size(wave);
            spawnT = stuckT = 0;
            g.sayAll("Onda " + wave + " de " + WAVES + "!");
            g.sfx(Audio.SHADOW);
            return;
        }
        // quem se perdeu ou ficou preso volta a surgir em volta
        stuckT += dt;
        if (far == null && stuckT > 60) {
            stuckT = 30;
            for (int i = 0; i < g.mobs.size() && far == null; i++) if (g.mobs.get(i).siege && Math.hypot(g.mobs.get(i).x - cx, g.mobs.get(i).z - cz) > 6) far = g.mobs.get(i);
        }
        if (far != null) {
            g.mobs.remove(far);
            toSpawn++;
        }
        spawnT -= dt;
        if (toSpawn > 0 && spawnT <= 0 && out < 10) {
            spawnT = 0.9f;
            spawnOne();
        }
        if (left > 0) return;
        hp = Math.min(CRYSTAL, hp + 20);
        prize();
        if (wave >= WAVES) {
            for (int i = 0; i < 5; i++) g.launchFirework(cx + (i - 2) * 2, cy + 2, cz, i);
            g.sfx(Audio.FINISH);
            end("Vitória! O cristal está salvo");
            return;
        }
        pause = 12;
        g.sfx(Audio.ACHIEVE);
        g.sayAll("Onda " + wave + " vencida! O cristal se recuperou um pouco");
    }

    /** Premio nas ondas 3, 5 e 8; cada um vale uma vez por dia do jogo. */
    private void prize() {
        int k = wave == 3 ? 1 : wave == 5 ? 2 : wave == WAVES ? 4 : 0;
        if (k == 0) return;
        int[] v = Extras.ints(g.extra.get("defesa"), 2);
        int got = v != null && v[0] == g.day() ? v[1] : 0;
        if ((got & k) != 0) return;
        g.extra.put("defesa", g.day() + "," + (got | k));
        int n = g.players;
        double y = cy + 2.2;
        g.spawnDrop(Items.EMERALD, (k == 4 ? 5 : k + 1) * n, 0, cx, y, cz);
        if (k >= 2) g.spawnDrop(Items.IRON_BAR, 3 * n, 0, cx, y, cz);
        if (k == 4) g.spawnDrop(Items.DIAMOND, 2 * n, 0, cx, y, cz);
    }

    private void end(String why) {
        int done = wave - (left > 0 && pause <= 0 || hp <= 0 ? 1 : 0);
        if (done < 0) done = 0;
        stop();
        g.sayAll(why + "   ·   " + Records.text(Records.DEFENCE, done) + (done == 1 ? " vencida" : " vencidas"));
        for (int j = 0; j < g.players; j++) g.records.submit(Records.DEFENCE, j, done);
    }

    // ---------------------------------------------------------------- comum
    void tick(float dt) {
        if (kind == RINGS) ringTick(dt);
        else if (kind == DEFENCE) defenceTick(dt);
    }

    public void stop() {
        int k = kind, was = g.cur;
        kind = NONE;
        count = 0;
        if (k == DEFENCE) for (int i = g.mobs.size() - 1; i >= 0; i--) if (g.mobs.get(i).siege) {
            Mob m = g.mobs.remove(i);
            g.burst(m.x, m.y + 0.8, m.z, Tex.SMOKE, 6, 1.5f);
        }
        if (k != RINGS) return;
        for (int j = 0; j < 2; j++) {
            Mob b = balloon[j];
            balloon[j] = null;
            if (b == null) continue;
            b.rider = b.rider2 = -1;
            g.mobs.remove(b);
            if (j >= g.players || g.playerDead(j)) continue;
            g.bind(j);
            g.p.x = home[j][0]; g.p.y = home[j][1]; g.p.z = home[j][2];
            g.p.vx = g.p.vy = g.p.vz = 0;
            g.resetFall();
        }
        g.bind(was);
        pts = null;
    }

    /** Para onde a seta deste jogador aponta. */
    public double[] target(int j) { return kind == RINGS ? pts[Math.min(COUNT - 1, next[j])] : kind == DEFENCE ? new double[]{cx, cy, cz} : null; }

    public String status(int j) {
        if (kind == RINGS) {
            double d = pts[Math.min(COUNT - 1, next[j])][1] - g.ps[j].e.y - 1.2;
            return "Argola " + Math.min(COUNT, next[j] + 1) + " de " + COUNT + (g.players > 1 ? "   (amigo: " + Math.min(COUNT, next[1 - j] + 1) + ")" : "")
                    + "   ·   " + (int) time + " s   ·   " + (d > 1.5 ? "▲ suba " + Math.round(d) : d < -1.5 ? "▼ desça " + Math.round(-d) : "altura boa");
        }
        if (kind != DEFENCE) return null;
        String c = "Cristal " + Math.max(0, (int) Math.ceil(hp)) + "%";
        return pause > 0 ? c + "   ·   onda " + (wave + 1) + " em " + (int) Math.ceil(pause) + " s"
                : "Onda " + wave + " de " + WAVES + "   ·   faltam " + left + "   ·   " + c;
    }
}
