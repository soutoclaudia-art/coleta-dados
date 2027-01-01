package br.terra.core;

/** 4.0: minijogos para dois no proprio mundo: corrida a cavalo, caca ao tesouro e guerra de neve. */
public final class MiniGames {
    public static final int NONE = 0, RACE = 1, TREASURE = 2, SNOW = 3, HIDE = 4, FLAG = 5, PETS = 6, BUILD = 7;
    public static final String[] NAME = {"", "Corrida de cavalo", "Caça ao tesouro", "Guerra de neve",
            "Esconde-esconde", "Pega-bandeira", "Corrida de bichos", "Concurso de construção"};
    public static final int SNOW_GOAL = 10, LAPS = 7, CHESTS = 7;

    private final Game g;
    public int kind;
    /** Contagem regressiva, tempo de jogo, pontos da partida e vitorias acumuladas. */
    public float count, time;
    private float total;
    public final int[] score = new int[2], wins = new int[2];
    /** Pontos {x, y, z}: portoes da corrida ou tesouros escondidos. */
    public double[][] pts;
    public boolean[] found;
    private final Mob[] horse = new Mob[2];
    private final double[][] start = new double[2][3];
    private final float[] throwCd = new float[2];

    final MiniExtra extra;

    MiniGames(Game g) {
        this.g = g;
        extra = new MiniExtra(g, this);
    }

    public float markerTest(int j) { return extra.marker(j); }

    double[] startPos(int j) { return start[j]; }

    public boolean on() { return kind != NONE; }

    public boolean running() { return kind != NONE && count <= 0; }

    /** Comeca; devolve o motivo se nao der. */
    public String start(int k) {
        if (g.players < 2) return "Precisa de 2 jogadores";
        if (g.playerDead(0) || g.playerDead(1)) return "Espere os dois estarem de pé";
        stop();
        int was = g.cur;
        g.bind(0);
        if (g.inAbyss()) {
            g.bind(was);
            return "Jogue na superfície, fora do Abismo";
        }
        double cx = g.p.x, cz = g.p.z;
        if (k == RACE && !track(cx, cz)) {
            g.bind(was);
            return "Muita água por perto: procure um lugar mais aberto";
        }
        if (k == TREASURE) hide(cx, cz);
        String no = k >= HIDE ? extra.prepare(k, cx, cz) : null;
        if (no != null) {
            pts = null;
            g.bind(was);
            return no;
        }
        for (int j = 0; j < 2; j++) {
            g.bind(j);
            if (g.ridingBoat() != null) g.leaveMount();
            double sx = cx + (j == 0 ? -1.3 : 1.3), sz = cz;
            int top = g.world.top((int) Math.floor(sx), (int) Math.floor(sz));
            start[j][0] = sx;
            start[j][1] = Math.max(1, top + 1);
            start[j][2] = sz;
            if (k >= HIDE) start[j] = extra.startOf(k, j, cx, cz);
            put(j);
            score[j] = 0;
            throwCd[j] = 0;
            g.p.emoteT = 0;
            if (k >= HIDE) extra.begin(k, j);
            if (k == RACE) {
                Mob m = new Mob(Mob.HORSE, sx, start[j][1] + 0.05, sz);
                m.tamed = m.saddled = true;
                m.owner = j;
                m.color = j * 2;
                m.mini = true;
                horse[j] = m;
                g.mobs.add(m);
                g.p.yaw = (float) Math.atan2(-(pts[0][0] - sx), -(pts[0][2] - sz));
                g.mountUp(m);
            }
        }
        g.bind(was);
        kind = k;
        count = 3.99f;
        time = k >= HIDE ? extra.timeOf(k) : k == SNOW ? 150 : k == TREASURE ? 240 : 300;
        total = time;
        return null;
    }

    private void put(int j) {
        Entity e = g.ps[j].e;
        e.x = start[j][0];
        e.y = start[j][1];
        e.z = start[j][2];
        e.vx = e.vy = e.vz = 0;
        g.resetFall();
    }

    private int ground(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int t = g.world.top(bx, bz);
        return t < 0 ? g.world.gen.height(bx, bz) : t;
    }

    /** Volta de 7 portoes que comeca e termina no jogador; escolhe o lado com menos agua. */
    private boolean track(double cx, double cz) {
        double[][] best = null;
        int bestWater = 99;
        for (int a = 0; a < 12; a++) {
            double ang = a * Math.PI / 6, r = 24;
            double ox = cx + Math.cos(ang) * r, oz = cz + Math.sin(ang) * r;
            double[][] q = new double[LAPS][];
            int water = 0;
            for (int i = 0; i < LAPS; i++) {
                double t = ang + Math.PI + (i + 1) * 2 * Math.PI / LAPS;
                double x = Math.floor(ox + Math.cos(t) * r) + 0.5, z = Math.floor(oz + Math.sin(t) * r) + 0.5;
                int y = ground(x, z);
                if (Blocks.liquid(g.world.get((int) Math.floor(x), y, (int) Math.floor(z))) || y <= WorldGen.SEA) water++;
                q[i] = new double[]{x, y + 1, z};
            }
            if (water < bestWater) {
                bestWater = water;
                best = q;
            }
        }
        pts = best;
        found = null;
        return bestWater <= 2;
    }

    private void hide(double cx, double cz) {
        pts = new double[CHESTS][];
        found = new boolean[CHESTS];
        for (int i = 0; i < CHESTS; i++)
            for (int k = 0; k < 40; k++) {
                double a = g.random() * Math.PI * 2, r = 10 + g.random() * 24;
                double x = Math.floor(cx + Math.cos(a) * r) + 0.5, z = Math.floor(cz + Math.sin(a) * r) + 0.5;
                int y = ground(x, z);
                pts[i] = new double[]{x, y + 1, z};
                if (!Blocks.wet(g.world.get((int) Math.floor(x), y, (int) Math.floor(z)))) break;
            }
    }

    void tick(float dt, Controls[] c) {
        if (kind == NONE) return;
        if (g.players < 2 || g.playerDead(0) || g.playerDead(1)) {
            stop();
            g.sayAll("Minijogo interrompido");
            return;
        }
        if (count > 0) {
            int before = (int) count;
            count -= dt;
            if ((int) count != before) g.sfx(count > 0 ? Audio.CLICK : Audio.CHECKPOINT);
            int was = g.cur;
            for (int j = 0; j < 2; j++) {
                g.bind(j);
                g.p.x = start[j][0];
                g.p.z = start[j][2];
                g.p.vx = g.p.vz = 0;
                if (horse[j] != null) {
                    horse[j].x = start[j][0];
                    horse[j].z = start[j][2];
                    horse[j].vx = horse[j].vz = 0;
                }
            }
            g.bind(was);
            if (kind == PETS) extra.ride(dt);
            return;
        }
        time -= dt;
        if (kind >= HIDE) {
            extra.tick(dt);
            return;
        }
        for (int j = 0; j < 2 && kind != NONE; j++) {
            Entity e = g.ps[j].e;
            throwCd[j] -= dt;
            if (kind == RACE) {
                double[] q = pts[score[j]];
                if (sq(e.x - q[0]) + sq(e.z - q[2]) < 3.4 * 3.4) {
                    score[j]++;
                    g.sfx(Audio.CHECKPOINT);
                    if (score[j] >= pts.length) finish(j);
                }
            } else if (kind == TREASURE) {
                for (int i = 0; i < pts.length; i++) {
                    if (found[i] || sq(e.x - pts[i][0]) + sq(e.z - pts[i][2]) > 1.7 * 1.7 || Math.abs(e.y - pts[i][1]) > 3) continue;
                    found[i] = true;
                    score[j]++;
                    g.sfx(Audio.PICKUP);
                    g.sfx(Audio.XP);
                    g.burst(pts[i][0], pts[i][1] + 0.6, pts[i][2], Tex.C_YELLOW, 16, 3);
                    if (score[j] > pts.length / 2) finish(j);
                    break;
                }
            }
        }
        if (kind != NONE && time <= 0) finish(score[0] == score[1] ? -1 : score[0] > score[1] ? 0 : 1);
    }

    /** Na guerra de neve, os botoes de usar e de golpear jogam bolas sem gastar nada. */
    boolean snowControls(Controls c) {
        if (kind != SNOW) return false;
        boolean fire = c.secondaryPresses > 0 || c.primary;
        c.secondaryPresses = 0;
        c.primary = false;
        c.useHold = false;
        if (fire && running() && throwCd[g.cur] <= 0) {
            throwCd[g.cur] = 0.35f;
            g.freeSnowball();
        }
        return true;
    }

    void hit(int by, int who) {
        if (kind != SNOW || !running() || by < 0 || by > 1 || by == who) return;
        score[by]++;
        if (score[by] >= SNOW_GOAL) finish(by);
    }

    void finish(int winner) {
        String t = NAME[kind];
        int a = score[0], b = score[1];
        boolean race = kind == RACE;
        String extraText = extra.result();
        int rec = kind == RACE ? Records.HORSE : kind == TREASURE ? Records.CHESTS : kind == SNOW ? Records.SNOW : kind == PETS ? Records.PETS : -1;
        if (winner >= 0 && rec >= 0 && time > 0) g.records.submit(rec, winner, total - time);
        if (winner >= 0) {
            wins[winner]++;
            Entity e = g.ps[winner].e;
            for (int i = 0; i < 3; i++) g.launchFirework(e.x + (i - 1) * 2.5, e.y + 1, e.z, (winner == 0 ? 1 : 0) + i);
            g.ps[winner].e.emote = 2;
            g.ps[winner].e.emoteT = 3;
        }
        stop();
        g.sfx(Audio.FINISH);
        g.sayAll(t + ": " + (winner < 0 ? "empate!" : Records.PLAYER[winner] + " venceu!") + (race ? "" : extraText != null && !extraText.isEmpty() ? "  " + extraText : "  " + a + " x " + b)
                + "   ·   Vitórias: " + wins[0] + " x " + wins[1]);
    }

    public void stop() {
        if (kind == NONE) return;
        kind = NONE;
        extra.end();
        int was = g.cur;
        for (int j = 0; j < 2; j++) {
            if (horse[j] == null) continue;
            if (horse[j].rider >= 0 && horse[j].rider < g.players) {
                g.bind(horse[j].rider);
                g.leaveMount();
            }
            g.mobs.remove(horse[j]);
            horse[j] = null;
        }
        g.bind(was);
        pts = null;
        found = null;
        count = 0;
    }

    /** Ponto para onde a seta do jogador aponta; null se nao ha (cacada: so "quente ou frio"). */
    public double[] target(int j) { return kind >= HIDE ? extra.target(j) : kind == RACE && score[j] < pts.length ? pts[score[j]] : null; }

    /** Linha do placar deste jogador. */
    public String status(int j) {
        int s = (int) Math.max(0, time);
        String t = s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
        if (kind >= HIDE) return extra.status(j, t);
        if (kind == RACE) return "Portão " + Math.min(LAPS, score[j] + 1) + " de " + LAPS + "   ·   amigo: " + Math.min(LAPS, score[1 - j] + 1);
        if (kind == SNOW) return score[j] + " x " + score[1 - j] + "   ·   até " + SNOW_GOAL + "   ·   " + t;
        double best = 1e9;
        Entity e = g.ps[j].e;
        for (int i = 0; i < pts.length; i++) if (!found[i]) best = Math.min(best, Math.sqrt(sq(e.x - pts[i][0]) + sq(e.z - pts[i][2])));
        String h = best < 5 ? "FERVENDO!" : best < 10 ? "Quente" : best < 18 ? "Morno" : "Frio";
        return score[j] + " x " + score[1 - j] + "   ·   " + h + "   ·   " + t;
    }

    private static double sq(double v) { return v * v; }
}
