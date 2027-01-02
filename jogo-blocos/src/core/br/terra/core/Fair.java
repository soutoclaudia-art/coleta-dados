package br.terra.core;

import java.util.ArrayList;

/** 4.5: montanha-russa, bate-bate e tiro ao alvo. */
public final class Fair {
    static final double GAP = 1.5;
    public static final int MAX_GAP = 18, MAX_POSTS = 60, ARENA = 7, TARGETS = 5;

    /** Montanha-russa: estacao, pontos (topo de cada poste) e o trilho ja calculado. */
    public static final class Track {
        public int x, y, z, f;
        public final ArrayList<int[]> pts = new ArrayList<int[]>();
        public boolean closed;
        /** Amostras do trilho: x, y, z e distancia acumulada. */
        public double[] sx = new double[0], sy, sz, sd;
        public double len;
        /** Trem: posicao, velocidade, espera e quem esta nele. */
        public double at, v;
        public float wait;
        public boolean running;
        public final int[] rider = {-1, -1};
        /** Malha pronta (Renderer) e quando foi feita. */
        float[] mesh;
        float meshT;

        double pos(double[] a, double d) {
            d %= len;
            if (d < 0) d += len;
            int lo = 0, hi = sd.length - 1;
            while (hi - lo > 1) {
                int m = (lo + hi) >> 1;
                if (sd[m] <= d) lo = m; else hi = m;
            }
            double k = (d - sd[lo]) / Math.max(1e-6, sd[hi] - sd[lo]);
            return a[lo] + (a[hi] - a[lo]) * k;
        }

        public double px(double d) { return pos(sx, d); }
        public double py(double d) { return pos(sy, d); }
        public double pz(double d) { return pos(sz, d); }
        public double yaw(double d) { return Math.atan2(-(px(d + 0.6) - px(d - 0.6)), -(pz(d + 0.6) - pz(d - 0.6))); }
        public double slope(double d) { return (py(d + 0.6) - py(d - 0.6)) / 1.2; }
    }

    public static final class Car {
        public double x, z, vx, vz;
        public float yaw, cd, think;
        public int score, foe;
    }

    public static final class Ball { public double x, y, z, vx, vy, vz; public float life; int who; }

    private final Game g;
    public final ArrayList<Track> tracks = new ArrayList<Track>();
    /** Brinquedo de cada jogador: 0 nenhum, 1 montanha-russa, 2 bate-bate, 3 tiro ao alvo. */
    public final int[] ride = new int[2];
    private final float[] lock = new float[2];
    /** 4.6: camera calma: vira devagar e mantem o horizonte parado. */
    public static boolean calm;
    private final double[] pend = new double[2];
    // bate-bate
    public int[] arena;
    public double ax, az;
    public Car[] cars = new Car[0];
    public float bumpT, count;
    // tiro ao alvo
    public int[] stand;
    public float shootT, shootCount;
    public final float[] down = new float[TARGETS];
    public final ArrayList<Ball> balls = new ArrayList<Ball>();
    public final int[] score = new int[2];
    private final float[] ballCd = new float[2];
    private final int[] prizeDay = {-1, -1};
    public float clock;

    Fair(Game g) { this.g = g; }

    // ---------------------------------------------------------------- guardar
    void load() {
        tracks.clear();
        for (String s : g.extra.get("trilhas").split(";")) {
            String[] q = s.split(":");
            int[] h = Extras.ints(q[0], 5);
            if (h == null) continue;
            Track t = new Track();
            t.x = h[0]; t.y = h[1]; t.z = h[2]; t.f = h[3]; t.closed = h[4] != 0;
            for (int i = 1; i < q.length; i++) {
                int[] v = Extras.ints(q[i], 3);
                if (v != null) t.pts.add(v);
            }
            tracks.add(t);
            build(t);
        }
    }

    void store() {
        StringBuilder b = new StringBuilder();
        for (Track t : tracks) {
            b.append(t.x).append(',').append(t.y).append(',').append(t.z).append(',').append(t.f).append(',').append(t.closed ? 1 : 0);
            for (int[] p : t.pts) b.append(':').append(p[0]).append(',').append(p[1]).append(',').append(p[2]);
            b.append(';');
        }
        g.extra.put("trilhas", b.toString());
    }

    // ---------------------------------------------------------------- montanha-russa
    /** Curva suave que passa pela estacao e por todos os postes. */
    private void build(Track t) {
        t.mesh = null;
        int n = t.pts.size() + 1;
        double[][] p = new double[n][];
        p[0] = new double[]{t.x + 0.5, t.y + 0.9, t.z + 0.5};
        for (int i = 1; i < n; i++) {
            int[] q = t.pts.get(i - 1);
            p[i] = new double[]{q[0] + 0.5, q[1] + 1.25, q[2] + 0.5};
        }
        int seg = t.closed ? n : n - 1, per = 12, c = seg * per + 1;
        t.sx = new double[c]; t.sy = new double[c]; t.sz = new double[c]; t.sd = new double[c];
        for (int i = 0; i < c; i++) {
            int s = Math.min(Math.max(0, seg - 1), i / per);
            double u = seg == 0 ? 0 : i / (double) per - s;
            double[] a = at(p, s - 1, t.closed), b = at(p, s, t.closed), d = at(p, s + 1, t.closed), e = at(p, s + 2, t.closed);
            t.sx[i] = spline(a[0], b[0], d[0], e[0], u);
            t.sy[i] = spline(a[1], b[1], d[1], e[1], u);
            t.sz[i] = spline(a[2], b[2], d[2], e[2], u);
            if (i > 0) {
                double dx = t.sx[i] - t.sx[i - 1], dy = t.sy[i] - t.sy[i - 1], dz = t.sz[i] - t.sz[i - 1];
                t.sd[i] = t.sd[i - 1] + Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
        }
        t.len = t.sd[c - 1];
    }

    private static double[] at(double[][] p, int i, boolean loop) {
        int n = p.length;
        return loop ? p[((i % n) + n) % n] : p[Math.max(0, Math.min(n - 1, i))];
    }

    private static double spline(double a, double b, double c, double d, double u) {
        return 0.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (3 * b - a - 3 * c + d) * u * u * u);
    }

    private Track trackAt(int x, int y, int z) {
        for (Track t : tracks) if (t.x == x && t.y == y && t.z == z) return t;
        return null;
    }

    private static double gap(int[] a, int x, int y, int z) {
        double dx = a[0] - x, dy = a[1] - y, dz = a[2] - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static int[] last(Track t) { return t.pts.isEmpty() ? new int[]{t.x, t.y, t.z} : t.pts.get(t.pts.size() - 1); }

    /** Poste colocado: aumenta a coluna ou vira o proximo ponto do trilho aberto mais perto. */
    private void post(int x, int y, int z) {
        for (Track t : tracks) for (int[] p : t.pts) if (p[0] == x && p[1] == y - 1 && p[2] == z) {
            p[1] = y;
            if (!t.running) build(t); else stop(t);
            return;
        }
        Track best = null;
        double bd = MAX_GAP + 0.01;
        for (Track t : tracks) {
            if (t.closed || t.pts.size() >= MAX_POSTS) continue;
            double d = gap(last(t), x, y, z);
            if (d < bd) {
                bd = d;
                best = t;
            }
        }
        if (best == null) {
            g.say(tracks.isEmpty() ? "Coloque primeiro a estação da montanha-russa" : "Muito longe do último poste (até " + MAX_GAP + " blocos) ou a volta já está fechada");
            return;
        }
        best.pts.add(new int[]{x, y, z});
        build(best);
        g.say("Poste " + best.pts.size() + " ligado! Empilhe para subir. Para fechar a volta, use a estação");
    }

    void usePost(int x, int y, int z) {
        while (g.world.get(x, y + 1, z) == Blocks.COASTER_POST) y++;
        for (Track t : tracks) for (int[] p : t.pts) if (p[0] == x && p[1] == y && p[2] == z) {
            g.say(t.closed ? "Este poste faz parte da volta" : "Este poste já está ligado");
            return;
        }
        post(x, y, z);
    }

    public void useStation(int x, int y, int z) {
        Track t = trackAt(x, y, z);
        if (t == null) {
            placed(Blocks.COASTER, x, y, z, g.world.meta(x, y, z));
            return;
        }
        if (t.pts.isEmpty()) {
            if (g.p.sneaking || g.creative) ready(t);
            else g.say("Coloque postes em volta (até " + MAX_GAP + " blocos um do outro) ou agache e use para montar uma pronta");
            return;
        }
        if (!t.closed) {
            if (t.pts.size() < 3) {
                g.say("Faltam postes: uma volta precisa de pelo menos 3");
                return;
            }
            if (gap(last(t), x, y, z) > MAX_GAP) {
                g.say("O último poste está longe. Traga o trilho até perto da estação");
                return;
            }
            t.closed = true;
            build(t);
            g.sayAll("Montanha-russa pronta: " + Math.round(t.len) + " blocos de trilho! Use a estação para embarcar");
            g.sfx(Audio.ACHIEVE);
            g.skills.gain(Skills.BUILDER, 6);
            return;
        }
        if (t.running && t.at > 1) {
            g.say("O carrinho está na volta. Espere ele chegar");
            return;
        }
        int seat = t.rider[0] < 0 ? 0 : t.rider[1] < 0 ? 1 : -1;
        if (seat < 0) return;
        g.leaveMount();
        t.rider[seat] = g.cur;
        if (seat == 0) {
            t.at = 0;
            t.v = 3;
            t.running = true;
            t.wait = g.players > 1 ? 4 : 1.5f;
        } else t.wait = Math.min(t.wait, 1);
        ride[g.cur] = 1;
        lock[g.cur] = 0.5f;
        g.p.yaw = (float) t.yaw(0);
        g.pitch = 0;
        g.flying = false;
        g.sfx(Audio.PLACE_WOOD);
        g.say(g.players > 1 && seat == 0 ? "Partida em 4 segundos. Cabem os dois!" : "Segure firme!");
    }

    /** Volta pronta em volta da estacao; no Sobrevivencia gasta os postes da mochila. */
    private void ready(Track t) {
        int[] up = {2, 6, 12, 14, 7, 4, 9, 4, 3, 1};
        ArrayList<int[]> cols = new ArrayList<int[]>();
        int n = up.length, need = 0, bx = Game.BED_DX[t.f], bz = Game.BED_DZ[t.f];
        for (int i = 0; i < n; i++) {
            double a = (i + 1) * Math.PI * 2 / (n + 1), side = Math.sin(a) * 13, back = (1 - Math.cos(a)) * 9;
            int x = t.x + (int) Math.round(bx * back - bz * side), z = t.z + (int) Math.round(bz * back + bx * side);
            if (!g.world.loaded(x, z)) {
                g.say("Espere o cenário carregar e tente de novo");
                return;
            }
            int y = Math.min(Chunk.H - 6, t.y + up[i]), y0 = y;
            while (Blocks.SOLID[g.world.get(x, y, z)] && y < Chunk.H - 5) y++;
            y0 = y;
            while (y0 > 1 && y - y0 < 24 && !Blocks.SOLID[g.world.get(x, y0 - 1, z)]) y0--;
            for (int k = y + 1; k <= y + 4; k++) if (Blocks.SOLID[g.world.get(x, k, z)]) {
                g.say("Tem coisa no caminho. Escolha um lugar mais aberto");
                return;
            }
            cols.add(new int[]{x, y, z, y0});
            need += y - y0 + 1;
        }
        if (!g.creative && g.inv.total(Blocks.COASTER_POST) < need) {
            g.say("A volta pronta gasta " + need + " postes (você tem " + g.inv.total(Blocks.COASTER_POST) + ")");
            return;
        }
        if (!g.creative) g.inv.remove(Blocks.COASTER_POST, need);
        for (int[] c : cols) {
            for (int y = c[3]; y <= c[1]; y++) g.world.set(c[0], y, c[2], Blocks.COASTER_POST);
            t.pts.add(new int[]{c[0], c[1], c[2]});
        }
        t.closed = true;
        build(t);
        g.sayAll("Montanha-russa montada! Use a estação para embarcar");
        g.sfx(Audio.ACHIEVE);
    }

    private void stop(Track t) {
        for (int k = 0; k < 2; k++) {
            int j = t.rider[k];
            t.rider[k] = -1;
            if (j < 0 || ride[j] != 1) continue;
            ride[j] = 0;
            Entity e = g.ps[j].e;
            int f = t.f;
            for (int q = 0; q < 8; q++) {
                // lados da estacao, depois frente e costas
                int s = (q & 1) * 2 - 1, d = 1 + q / 4;
                boolean side = q % 4 < 2;
                double x = t.x + 0.5 + (side ? Game.BED_DZ[f] : Game.BED_DX[f]) * s * (d + 0.3), z = t.z + 0.5 + (side ? Game.BED_DX[f] : Game.BED_DZ[f]) * s * (d + 0.3);
                if (!e.boxFree(g.world, x, t.y + 0.02, z)) continue;
                e.x = x; e.y = t.y + 0.02; e.z = z;
                break;
            }
            if (e.y > t.y + 1.5 || Math.abs(e.x - t.x) > 4 || Math.abs(e.z - t.z) > 4) { e.x = t.x + 0.5; e.y = t.y + 1.1; e.z = t.z + 0.5; }
            e.vx = e.vy = e.vz = 0;
            int was = g.cur;
            g.bind(j);
            g.resetFall();
            g.bind(was);
        }
        t.running = false;
        t.at = 0;
        build(t);
    }

    private void trackTick(Track t, float dt) {
        if (!t.running) return;
        if (t.rider[0] < 0 && t.rider[1] < 0) {
            stop(t);
            return;
        }
        if (t.wait > 0) {
            t.wait -= dt;
            return;
        }
        double s = t.slope(t.at), old = t.at;
        t.v += -s * 15 * dt - t.v * 0.03 * dt;
        t.v = Math.max(4.5, Math.min(24, t.v)); // a corrente puxa na subida
        if (t.len - t.at < 6) t.v = Math.min(t.v, 3 + (t.len - t.at));
        t.at += t.v * dt;
        if ((int) (old / 2) != (int) (t.at / 2) && s > 0.15) g.sfx(Audio.CLICK);
        if (t.at >= t.len) {
            for (int k = 0; k < 2; k++) if (t.rider[k] >= 0) g.records.submit(Records.COASTER, t.rider[k], Math.round(t.len));
            g.sayAll("Chegamos! Use a estação para ir de novo");
            g.sfx(Audio.CHECKPOINT);
            stop(t);
        }
    }

    // ---------------------------------------------------------------- blocos
    void placed(int b, int x, int y, int z, int f) {
        if (b == Blocks.COASTER) {
            Track t = new Track();
            t.x = x; t.y = y; t.z = z; t.f = f & 3;
            tracks.add(t);
            build(t);
            g.say("Estação pronta! Coloque postes, ou agache e use para montar uma volta pronta");
        } else if (b == Blocks.COASTER_POST) post(x, y, z);
        else if (b == Blocks.BUMPER_BOX) g.say("Precisa de um chão plano de 15 x 15 atrás dela. Aperte usar para começar");
        else if (b == Blocks.TARGET_STAND) g.say("Deixe 12 blocos livres atrás dela. Aperte usar para jogar");
        else if (b == Blocks.DONATION) g.say("Os visitantes do museu deixam esmeraldas aqui. Junte esqueletos e quadros por perto");
    }

    void removed(int b, int x, int y, int z) {
        if (b == Blocks.COASTER) {
            Track t = trackAt(x, y, z);
            if (t != null) {
                stop(t);
                tracks.remove(t);
            }
        } else if (b == Blocks.COASTER_POST) {
            for (Track t : tracks) for (int i = 0; i < t.pts.size(); i++) {
                int[] p = t.pts.get(i);
                if (p[0] != x || p[1] != y || p[2] != z) continue;
                if (g.world.get(x, y - 1, z) == Blocks.COASTER_POST) p[1]--;
                else t.pts.remove(i);
                if (t.pts.size() < 3) t.closed = false;
                int[] a = new int[]{t.x, t.y, t.z};
                for (int[] q : t.pts) {
                    if (gap(a, q[0], q[1], q[2]) > MAX_GAP * 2) t.closed = false;
                    a = q;
                }
                stop(t);
                return;
            }
        } else if (b == Blocks.BUMPER_BOX && arena != null && arena[0] == x && arena[1] == y && arena[2] == z) endBump(false);
        else if (b == Blocks.TARGET_STAND && stand != null && stand[0] == x && stand[1] == y && stand[2] == z) endShoot(false);
    }

    /** Sai do brinquedo (desmaio, montaria, fim do minijogo). */
    void off(int j) {
        if (ride[j] == 1) for (Track t : tracks) for (int k = 0; k < 2; k++) if (t.rider[k] == j) t.rider[k] = -1;
        if (ride[j] == 2) leaveArena(j);
        ride[j] = 0;
    }

    // ---------------------------------------------------------------- bate-bate
    void useBumper(int x, int y, int z) {
        int j = g.cur;
        if (arena != null) {
            if (arena[0] != x || arena[1] != y || arena[2] != z) {
                g.say("Já tem um bate-bate funcionando");
                return;
            }
            seat(j);
            return;
        }
        int f = g.world.meta(x, y, z) & 3, cx = x + Game.BED_DX[f] * (ARENA + 2), cz = z + Game.BED_DZ[f] * (ARENA + 2), bad = 0;
        for (int dz = -ARENA; dz <= ARENA; dz++) for (int dx = -ARENA; dx <= ARENA; dx++) {
            if (dx * dx + dz * dz > ARENA * ARENA) continue;
            if (!Blocks.SOLID[g.world.get(cx + dx, y - 1, cz + dz)] || Blocks.SOLID[g.world.get(cx + dx, y, cz + dz)] || Blocks.SOLID[g.world.get(cx + dx, y + 1, cz + dz)]
                    || Blocks.liquid(g.world.get(cx + dx, y, cz + dz))) bad++;
        }
        if (bad > 2) {
            g.say("Precisa de um chão plano e livre de 15 x 15 atrás da bilheteria");
            return;
        }
        arena = new int[]{x, y, z, f};
        ax = cx + 0.5;
        az = cz + 0.5;
        cars = new Car[4];
        for (int i = 0; i < 4; i++) {
            Car c = cars[i] = new Car();
            double a = i * Math.PI / 2 + 0.4;
            c.x = ax + Math.cos(a) * 4.5;
            c.z = az + Math.sin(a) * 4.5;
            c.yaw = (float) Math.atan2(c.x - ax, c.z - az);
        }
        bumpT = 60;
        count = g.players > 1 ? 5 : 3;
        g.sayAll(g.players > 1 ? "Bate-bate! O outro jogador pode entrar pela bilheteria" : "Bate-bate! Bata de frente para marcar pontos");
        seat(j);
    }

    private void seat(int j) {
        g.leaveMount();
        ride[j] = 2;
        lock[j] = 0.5f;
        g.flying = false;
        g.p.yaw = cars[j].yaw;
        g.pitch = -0.15f;
        g.sfx(Audio.PLACE_WOOD);
    }

    private void leaveArena(int j) {
        if (arena == null) return;
        Entity e = g.ps[j].e;
        e.x = arena[0] + 0.5 - Game.BED_DX[arena[3]] * 1.3 + (j == 0 ? 0 : Game.BED_DZ[arena[3]]);
        e.z = arena[2] + 0.5 - Game.BED_DZ[arena[3]] * 1.3 + (j == 0 ? 0 : Game.BED_DX[arena[3]]);
        e.y = arena[1] + 0.02;
        if (!e.boxFree(g.world, e.x, e.y, e.z)) { e.x = arena[0] + 0.5; e.y = arena[1] + 1.3; e.z = arena[2] + 0.5; }
        e.vx = e.vy = e.vz = 0;
    }

    private void endBump(boolean full) {
        boolean any = false;
        String r = "";
        for (int j = 0; j < 2; j++) if (ride[j] == 2) {
            any = true;
            r += (r.isEmpty() ? "" : "  ·  ") + Records.PLAYER[j] + ": " + cars[j].score;
            leaveArena(j);
            ride[j] = 0;
            if (full) g.records.submit(Records.BUMPER, j, cars[j].score);
        }
        arena = null;
        cars = new Car[0];
        if (full && any) {
            g.sayAll("Fim do bate-bate!  " + r);
            g.sfx(Audio.FINISH);
        }
    }

    private void bumpTick(float dt) {
        if (arena == null) return;
        if (ride[0] != 2 && ride[1] != 2) {
            endBump(false);
            return;
        }
        if (count > 0) {
            count -= dt;
            return;
        }
        bumpT -= dt;
        if (bumpT <= 0) {
            endBump(true);
            return;
        }
        for (int i = 0; i < cars.length; i++) {
            Car c = cars[i];
            if (c.cd > 0) c.cd -= dt;
            if (!(i < 2 && ride[i] == 2)) {
                // robo: escolhe alguem e acelera
                c.think -= dt;
                if (c.think <= 0) {
                    c.think = 1.5f + (float) g.random() * 2.5f;
                    c.foe = (i + 1 + (int) (g.random() * 3)) % 4;
                }
                double dx = cars[c.foe].x - c.x, dz = cars[c.foe].z - c.z, d = Math.sqrt(dx * dx + dz * dz) + 1e-6;
                push(c, dx / d, dz / d, 5.5, dt);
            }
            double k = Math.max(0, 1 - 0.9 * dt);
            c.vx *= k;
            c.vz *= k;
            double nx = c.x + c.vx * dt, nz = c.z + c.vz * dt;
            if (wall(nx, c.z)) { c.vx = -c.vx * 0.7; nx = c.x; }
            if (wall(nx, nz)) { c.vz = -c.vz * 0.7; nz = c.z; }
            c.x = nx;
            c.z = nz;
            double rx = c.x - ax, rz = c.z - az, r = Math.sqrt(rx * rx + rz * rz), lim = ARENA - 0.7;
            if (r > lim) {
                rx /= r;
                rz /= r;
                double out = c.vx * rx + c.vz * rz;
                if (out > 0) {
                    c.vx -= rx * out * 1.7;
                    c.vz -= rz * out * 1.7;
                }
                c.x = ax + rx * lim;
                c.z = az + rz * lim;
            }
        }
        for (int i = 0; i < cars.length; i++) for (int k = i + 1; k < cars.length; k++) {
            Car a = cars[i], b = cars[k];
            double nx = b.x - a.x, nz = b.z - a.z, d = Math.sqrt(nx * nx + nz * nz);
            if (d >= 1.5 || d < 1e-6) continue;
            nx /= d;
            nz /= d;
            double va = a.vx * nx + a.vz * nz, vb = b.vx * nx + b.vz * nz, close = va - vb, fix = (1.5 - d) / 2;
            a.x -= nx * fix; a.z -= nz * fix;
            b.x += nx * fix; b.z += nz * fix;
            if (close <= 0) continue;
            a.vx -= nx * (close + 1.2); a.vz -= nz * (close + 1.2);
            b.vx += nx * (close + 1.2); b.vz += nz * (close + 1.2);
            if (close < 2 || a.cd > 0 || b.cd > 0) continue;
            a.cd = b.cd = 0.5f;
            (va > -vb ? a : b).score++; // ponto de quem veio mais rapido
            g.sfx(Audio.BLOCK);
            g.burst(a.x + nx * 0.75, arena[1] + 0.6, a.z + nz * 0.75, Tex.C_YELLOW, 8, 3);
        }
    }

    private boolean wall(double x, double z) { return Blocks.SOLID[g.world.get((int) Math.floor(x), arena[1], (int) Math.floor(z))]; }

    private static void push(Car c, double dx, double dz, double max, float dt) {
        c.vx += dx * 11 * dt;
        c.vz += dz * 11 * dt;
        double v = Math.sqrt(c.vx * c.vx + c.vz * c.vz);
        if (v > max) {
            c.vx *= max / v;
            c.vz *= max / v;
        }
        float want = (float) Math.atan2(-dx, -dz), q = want - c.yaw;
        while (q > Math.PI) q -= 2 * Math.PI;
        while (q < -Math.PI) q += 2 * Math.PI;
        c.yaw += q * Math.min(1, dt * 7);
    }

    // ---------------------------------------------------------------- tiro ao alvo
    void useStand(int x, int y, int z) {
        int j = g.cur;
        if (stand != null && (stand[0] != x || stand[1] != y || stand[2] != z)) {
            g.say("A outra barraca está em uso");
            return;
        }
        if (stand == null) {
            int f = g.world.meta(x, y, z) & 3, bad = 0;
            for (int d = 2; d <= 11; d++) for (int s = -3; s <= 3; s++) for (int h = 0; h < 4; h++)
                if (Blocks.SOLID[g.world.get(x + Game.BED_DX[f] * d + Game.BED_DZ[f] * s, y + h, z + Game.BED_DZ[f] * d + Game.BED_DX[f] * s)]) bad++;
            if (bad > 12) {
                g.say("Tem coisa na frente dos alvos. Deixe 12 blocos livres atrás da barraca");
                return;
            }
            stand = new int[]{x, y, z, f};
            shootT = 45;
            shootCount = g.players > 1 ? 4 : 2.5f;
            score[0] = score[1] = 0;
            balls.clear();
            for (int i = 0; i < TARGETS; i++) down[i] = 0;
        }
        g.leaveMount();
        ride[j] = 3;
        lock[j] = 0.5f;
        g.flying = false;
        g.p.yaw = (float) Math.atan2(-Game.BED_DX[stand[3]], -Game.BED_DZ[stand[3]]);
        g.pitch = 0;
        g.sfx(Audio.CLICK);
        g.say("Mire nos alvos e jogue as bolas. Os de trás valem mais");
    }

    /** Centro do alvo i: {x, y, z}. */
    public double[] target(int i) {
        int f = stand[3];
        double d = 5.5 + i * 1.3, s = Math.sin(clock * (0.8 + i * 0.16) + i * 2.1) * 2.7, h = 1.1 + (i % 3) * 0.85;
        return new double[]{stand[0] + 0.5 + Game.BED_DX[f] * d + Game.BED_DZ[f] * s, stand[1] + h, stand[2] + 0.5 + Game.BED_DZ[f] * d + Game.BED_DX[f] * s};
    }

    public static int worth(int i) { return i < 2 ? 1 : i < 4 ? 2 : 3; }

    private void endShoot(boolean full) {
        String r = "";
        for (int j = 0; j < 2; j++) if (ride[j] == 3) {
            ride[j] = 0;
            r += (r.isEmpty() ? "" : "  ·  ") + Records.PLAYER[j] + ": " + score[j];
            if (!full) continue;
            g.records.submit(Records.TARGET, j, score[j]);
            if (score[j] >= 20 && prizeDay[j] != g.day()) {
                prizeDay[j] = g.day();
                int was = g.cur;
                g.bind(j);
                if (!g.creative) g.giveOrDrop(Blocks.PLUSH, 1);
                r += " (ganhou uma pelúcia!)";
                g.bind(was);
            }
        }
        stand = null;
        balls.clear();
        if (full) {
            g.sayAll("Fim do tiro ao alvo!  " + r);
            g.sfx(Audio.FINISH);
        }
    }

    private void shootTick(float dt) {
        if (stand == null) return;
        if (ride[0] != 3 && ride[1] != 3) {
            endShoot(false);
            return;
        }
        if (shootCount > 0) {
            shootCount -= dt;
            return;
        }
        shootT -= dt;
        if (shootT <= 0) {
            endShoot(true);
            return;
        }
        for (int i = 0; i < TARGETS; i++) if (down[i] > 0) down[i] -= dt;
        for (int i = balls.size() - 1; i >= 0; i--) {
            Ball b = balls.get(i);
            b.life -= dt;
            boolean gone = b.life <= 0;
            for (int q = 0; q < 4 && !gone; q++) {
                float h = dt / 4;
                b.vy -= 9 * h;
                b.x += b.vx * h; b.y += b.vy * h; b.z += b.vz * h;
                int w = g.world.get((int) Math.floor(b.x), (int) Math.floor(b.y), (int) Math.floor(b.z));
                if (Blocks.SOLID[w] && w != Blocks.TARGET_STAND) gone = true;
                for (int k = 0; k < TARGETS && !gone; k++) {
                    if (down[k] > 0) continue;
                    double[] t = target(k);
                    double dx = t[0] - b.x, dy = t[1] - b.y, dz = t[2] - b.z;
                    if (dx * dx + dy * dy + dz * dz > 0.62 * 0.62) continue;
                    down[k] = 1.3f;
                    score[b.who] += worth(k);
                    g.sfx(Audio.PICKUP);
                    g.burst(t[0], t[1], t[2], Tex.C_YELLOW, 10, 3);
                    gone = true;
                }
            }
            if (gone) balls.remove(i);
        }
    }

    // ---------------------------------------------------------------- jogo
    void tick(float dt) {
        clock += dt;
        for (int j = 0; j < 2; j++) {
            if (lock[j] > 0) lock[j] -= dt;
            if (ballCd[j] > 0) ballCd[j] -= dt;
            if (j >= g.players && ride[j] != 0) off(j);
        }
        for (int i = 0; i < tracks.size(); i++) trackTick(tracks.get(i), dt);
        bumpTick(dt);
        shootTick(dt);
    }

    public boolean busy() { return ride[g.cur] != 0; }

    /** Conduz o jogador ligado; true se ele esta num brinquedo. */
    boolean control(float dt, Controls c) {
        int j = g.cur;
        if (ride[j] == 0) return false;
        Entity p = g.p;
        p.vx = p.vy = p.vz = 0;
        p.sneaking = p.sprinting = false;
        p.onGround = true;
        boolean out = c.down && lock[j] <= 0;
        if (ride[j] == 1) {
            Track t = null;
            int seat = 0;
            for (Track q : tracks) for (int k = 0; k < 2; k++) if (q.rider[k] == j) {
                t = q;
                seat = k;
            }
            if (t == null) {
                ride[j] = 0;
                return false;
            }
            if (out && t.wait > 0) {
                boolean alone = t.rider[1 - seat] < 0;
                if (alone) stop(t);
                else g.say("Agora só no fim da volta!");
                return true;
            }
            double d = t.at - seat * GAP, old = p.turn;
            p.x = t.px(d); p.y = t.py(d) - 0.4 + seat * 0.55; // sentado; o de tras fica mais alto para ver
            p.z = t.pz(d);
            // a camera acompanha as curvas, e o jogador ainda pode olhar em volta
            double y = t.yaw(d), q = y - old;
            while (q > Math.PI) q -= 2 * Math.PI;
            while (q < -Math.PI) q += 2 * Math.PI;
            if (calm) {
                if (t.at > 0.01 && Math.abs(q) < 1.5) pend[j] += q;
                if (t.wait > 0) pend[j] = 0;
                double go = pend[j] * Math.min(1, dt * 1.3);
                pend[j] -= go;
                p.yaw += go;
            } else if (t.at > 0.01 && Math.abs(q) < 1.5) p.yaw += q;
            p.turn = y;
            double lean = Math.atan(t.slope(d));
            lean = lean > 0 ? lean * 0.4 : lean * 0.8 - 0.12;
            if (t.wait <= 0 && !calm) g.pitch += (float) ((lean - g.pitch) * Math.min(1, dt * 2.5));
            g.resetFall();
            return true;
        }
        if (ride[j] == 2) {
            if (arena == null) {
                ride[j] = 0;
                return false;
            }
            if (out) {
                off(j);
                g.resetFall();
                return true;
            }
            Car k = cars[j];
            double fx = -Math.sin(p.yaw), fz = -Math.cos(p.yaw);
            double dx = fx * c.moveF + Math.cos(p.yaw) * c.moveS, dz = fz * c.moveF - Math.sin(p.yaw) * c.moveS, d = Math.sqrt(dx * dx + dz * dz);
            if (count <= 0 && d > 0.15) push(k, dx / Math.max(1, d), dz / Math.max(1, d), 6.5, dt);
            p.x = k.x; p.y = arena[1] + 0.2; p.z = k.z;
            g.resetFall();
            return true;
        }
        if (stand == null) {
            ride[j] = 0;
            return false;
        }
        if (out) {
            ride[j] = 0;
            return true;
        }
        int f = stand[3];
        double side = g.players > 1 && ride[1 - j] == 3 ? (j == 0 ? -0.6 : 0.6) : 0;
        p.x = stand[0] + 0.5 - Game.BED_DX[f] * 1.2 + Game.BED_DZ[f] * side;
        p.z = stand[2] + 0.5 - Game.BED_DZ[f] * 1.2 + Game.BED_DX[f] * side;
        p.y = stand[1] + 0.02;
        g.resetFall();
        boolean fire = c.primary || c.useHold || c.secondaryPresses > 0;
        c.secondaryPresses = 0;
        if (fire && shootCount <= 0 && ballCd[j] <= 0 && lock[j] <= 0) {
            ballCd[j] = 0.32f;
            Ball b = new Ball();
            b.who = j;
            b.life = 2;
            b.x = p.x; b.y = g.eyeY() - 0.05; b.z = p.z;
            b.vx = g.lookX() * 19; b.vy = g.lookY() * 19 + 1.4; b.vz = g.lookZ() * 19;
            balls.add(b);
            g.sfx(Audio.BOW);
        }
        return true;
    }

    /** Texto do placar de cima; null se nao esta brincando. */
    public String status(int j) {
        if (ride[j] == 2 && arena != null) {
            if (count > 0) return "Bate-bate   ·   começa em " + (int) Math.ceil(count);
            return "Bate-bate   ·   " + (int) Math.ceil(bumpT) + " s   ·   " + cars[j].score + " batidas" + (ride[1 - j] == 2 ? "   (amigo: " + cars[1 - j].score + ")" : "");
        }
        if (ride[j] == 3 && stand != null) {
            if (shootCount > 0) return "Tiro ao alvo   ·   começa em " + (int) Math.ceil(shootCount);
            return "Tiro ao alvo   ·   " + (int) Math.ceil(shootT) + " s   ·   " + score[j] + " pontos" + (ride[1 - j] == 3 ? "   (amigo: " + score[1 - j] + ")" : "");
        }
        if (ride[j] == 1) for (Track t : tracks) if (t.rider[0] == j || t.rider[1] == j)
            return t.wait > 0 ? "Montanha-russa   ·   partida em " + (int) Math.ceil(t.wait) : "Montanha-russa   ·   " + Math.round(t.v * 3.6) + " km/h";
        return null;
    }
}
