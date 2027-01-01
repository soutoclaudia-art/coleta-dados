package br.terra.core;

import java.util.ArrayList;

/** 4.4: parque de diversoes: trampolim, escorregador, tirolesa e roda-gigante. */
public final class Park {
    public static final double WHEEL_R = 4.6, WHEEL_UP = 6.2;
    public static final int SEATS = 8, MAX_ZIP = 60;

    /** Cabo entre dois postes. */
    public static final class Zip { public int x1, y1, z1, x2, y2, z2; }

    private final Game g;
    public final ArrayList<Zip> zips = new ArrayList<Zip>();
    public final ArrayList<int[]> wheels = new ArrayList<int[]>();
    /** Poste escolhido esperando o outro, por jogador. */
    private final int[][] first = new int[2][];
    /** Passeio de cada jogador: 0 nenhum, 1 tirolesa, 2 roda. */
    public final int[] ride = new int[2];
    private final Zip[] zip = new Zip[2];
    private final boolean[] back = new boolean[2];
    private final double[] along = new double[2], jumpY = new double[2];
    private final boolean[] bouncing = new boolean[2];
    private final int[][] wheel = new int[2][];
    private final int[] seat = new int[2];
    private final float[] lock = new float[2];
    public double angle;

    Park(Game g) { this.g = g; }

    void load() {
        zips.clear();
        wheels.clear();
        for (String s : g.extra.get("cabos").split(";")) {
            int[] v = Extras.ints(s, 6);
            if (v == null) continue;
            Zip z = new Zip();
            z.x1 = v[0]; z.y1 = v[1]; z.z1 = v[2]; z.x2 = v[3]; z.y2 = v[4]; z.z2 = v[5];
            zips.add(z);
        }
        for (String s : g.extra.get("rodas").split(";")) {
            int[] v = Extras.ints(s, 4);
            if (v != null) wheels.add(v);
        }
    }

    void store() {
        StringBuilder a = new StringBuilder(), b = new StringBuilder();
        for (Zip z : zips) a.append(z.x1).append(',').append(z.y1).append(',').append(z.z1).append(',').append(z.x2).append(',').append(z.y2).append(',').append(z.z2).append(';');
        for (int[] w : wheels) b.append(w[0]).append(',').append(w[1]).append(',').append(w[2]).append(',').append(w[3]).append(';');
        g.extra.put("cabos", a.toString());
        g.extra.put("rodas", b.toString());
    }

    void tick(float dt) {
        angle += dt * 0.32;
        for (int i = 0; i < 2; i++) if (lock[i] > 0) lock[i] -= dt;
    }

    // ---------------------------------------------------------------- blocos
    void placed(int b, int x, int y, int z, int f) {
        if (b == Blocks.WHEEL) {
            wheels.add(new int[]{x, y, z, f & 3});
            g.say("Roda-gigante montada! Deixe espaço em volta e aperte usar para subir");
        } else if (b == Blocks.ZIP_POST) g.say("Aperte usar neste poste e depois no outro para esticar o cabo");
        else if (b == Blocks.TRAMPOLINE) g.say("Pule em cima! Segure pular para ir mais alto");
    }

    void removed(int b, int x, int y, int z) {
        if (b == Blocks.WHEEL) for (int i = wheels.size() - 1; i >= 0; i--) {
            int[] w = wheels.get(i);
            if (w[0] != x || w[1] != y || w[2] != z) continue;
            wheels.remove(i);
            for (int j = 0; j < 2; j++) if (wheel[j] == w) ride[j] = 0;
        }
        if (b == Blocks.ZIP_POST) for (int i = zips.size() - 1; i >= 0; i--) {
            Zip q = zips.get(i);
            if (!(q.x1 == x && q.y1 == y && q.z1 == z || q.x2 == x && q.y2 == y && q.z2 == z)) continue;
            zips.remove(i);
            for (int j = 0; j < 2; j++) if (zip[j] == q) ride[j] = 0;
        }
    }

    /** Solta do brinquedo (ao desmaiar, renascer ou sair). */
    void off(int j) {
        g.fair.off(j);
        ride[j] = 0;
        bouncing[j] = false;
    }

    void usePost(int x, int y, int z) {
        int j = g.cur;
        int[] a = first[j];
        if (a != null && g.world.get(a[0], a[1], a[2]) != Blocks.ZIP_POST) a = first[j] = null;
        if (a != null && (a[0] != x || a[1] != y || a[2] != z)) {
            double d = Math.sqrt((x - a[0]) * (double) (x - a[0]) + (y - a[1]) * (y - a[1]) + (z - a[2]) * (double) (z - a[2]));
            first[j] = null;
            if (d > MAX_ZIP) {
                g.say("Muito longe: o cabo alcança até " + MAX_ZIP + " blocos");
                return;
            }
            if (d < 4) {
                g.say("Muito perto: afaste mais os postes");
                return;
            }
            Zip q = new Zip();
            q.x1 = a[0]; q.y1 = a[1]; q.z1 = a[2]; q.x2 = x; q.y2 = y; q.z2 = z;
            zips.add(q);
            g.sfx(Audio.BOW);
            g.say("Cabo esticado! Aperte usar num dos postes para deslizar");
            g.skills.gain(Skills.BUILDER, 3);
            return;
        }
        for (Zip q : zips) {
            boolean s = q.x1 == x && q.y1 == y && q.z1 == z, e = q.x2 == x && q.y2 == y && q.z2 == z;
            if (!s && !e) continue;
            ride[j] = 1;
            zip[j] = q;
            back[j] = e;
            along[j] = 0;
            lock[j] = 0.4f;
            g.sfx(Audio.BOW);
            g.say("Segure firme! Agachar solta");
            return;
        }
        first[j] = new int[]{x, y, z};
        g.say("Poste escolhido. Agora use o outro poste (até " + MAX_ZIP + " blocos)");
        g.sfx(Audio.CLICK);
    }

    void useWheel(int x, int y, int z) {
        for (int[] w : wheels) {
            if (w[0] != x || w[1] != y || w[2] != z) continue;
            int best = -1;
            double low = 1e9;
            for (int k = 0; k < SEATS; k++) {
                double h = Math.sin(angle + k * Math.PI * 2 / SEATS);
                int o = 1 - g.cur;
                if (h < low && !(g.players > 1 && ride[o] == 2 && wheel[o] == w && seat[o] == k)) {
                    low = h;
                    best = k;
                }
            }
            ride[g.cur] = 2;
            wheel[g.cur] = w;
            seat[g.cur] = best;
            lock[g.cur] = 0.4f;
            g.sfx(Audio.PLACE_WOOD);
            g.say("Aproveite a vista! Agachar desce da roda");
            return;
        }
        placed(Blocks.WHEEL, x, y, z, g.world.meta(x, y, z));
    }

    /** Lugar da cadeira k: {x, y, z} dos pes. */
    public double[] seatPos(int[] w, int k) {
        double a = angle + k * Math.PI * 2 / SEATS, r = Math.cos(a) * WHEEL_R;
        boolean alongX = (w[3] & 1) == 0;
        return new double[]{w[0] + 0.5 + (alongX ? r : 0), w[1] + WHEEL_UP + Math.sin(a) * WHEEL_R - 1.5, w[2] + 0.5 + (alongX ? 0 : r)};
    }

    /** Conduz o jogador ligado; true se ele esta num brinquedo. */
    boolean control(float dt, Controls c) {
        int j = g.cur;
        if (ride[j] == 0) return false;
        Entity p = g.p;
        p.vx = p.vy = p.vz = 0;
        p.sneaking = p.sprinting = false;
        boolean out = c.down && lock[j] <= 0;
        if (ride[j] == 2) {
            double[] q = seatPos(wheel[j], seat[j]);
            p.x = q[0]; p.y = q[1]; p.z = q[2];
            p.onGround = true;
            g.resetFall();
            if (out) {
                int[] w = wheel[j];
                boolean ax = (w[3] & 1) == 0;
                ride[j] = 0;
                for (int k = 1; k <= 3; k++) for (int s = -1; s <= 1; s += 2) {
                    double nx = w[0] + 0.5 + (ax ? 0 : s * k), nz = w[2] + 0.5 + (ax ? s * k : 0);
                    if (ride[j] != 0 || !p.boxFree(g.world, nx, w[1] + 0.02, nz)) continue;
                    p.x = nx; p.y = w[1] + 0.02; p.z = nz;
                    g.resetFall();
                    return true;
                }
                p.y = w[1] + 1.1;
                p.x = w[0] + 0.5;
                p.z = w[2] + 0.5;
            }
            return true;
        }
        Zip q = zip[j];
        double dx = q.x2 - q.x1, dy = q.y2 - q.y1, dz = q.z2 - q.z1, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double slope = (back[j] ? 1 : -1) * dy / len;
        along[j] += Math.max(5, 9 + slope * 9) * dt;
        double t = Math.min(1, along[j] / len);
        if (back[j]) t = 1 - t;
        double nx = q.x1 + 0.5 + dx * t, ny = q.y1 + 0.35 + dy * t - Math.sin(t * Math.PI) * len * 0.02, nz = q.z1 + 0.5 + dz * t;
        boolean end = along[j] >= len;
        // encolhe as pernas para passar por cima da plataforma de saida
        for (double up = 0.25; up <= 1.5 && !p.boxFree(g.world, nx, ny, nz); up += 0.25) if (p.boxFree(g.world, nx, ny + up, nz)) ny += up;
        // nas pontas o corpo fica ao lado do poste
        if (!end && along[j] > 1.3 && along[j] < len - 1.3 && !p.boxFree(g.world, nx, ny, nz)) {
            g.say("Tem um bloco no caminho do cabo");
            out = true;
        } else {
            p.x = nx; p.y = ny; p.z = nz;
        }
        g.resetFall();
        if (end) {
            g.records.submit(Records.ZIP, g.cur, (float) len);
            double ux = (back[j] ? -dx : dx) / len, uz = (back[j] ? -dz : dz) / len;
            int ex = back[j] ? q.x1 : q.x2, ey = back[j] ? q.y1 : q.y2, ez = back[j] ? q.z1 : q.z2;
            double[][] spot = {{ux, uz}, {-uz, ux}, {uz, -ux}, {-ux, -uz}, {0, 0}};
            for (double[] s : spot) {
                double sx = ex + 0.5 + s[0] * 1.1, sz = ez + 0.5 + s[1] * 1.1, sy = ey + (s[0] == 0 && s[1] == 0 ? 2.6 : 0.05);
                if (!p.boxFree(g.world, sx, sy, sz)) continue;
                p.x = sx; p.y = sy; p.z = sz;
                break;
            }
            ride[j] = 0;
            g.resetFall();
            g.sfx(Audio.LAND);
        } else if (out) ride[j] = 0;
        return true;
    }

    // ---------------------------------------------------------------- trampolim e escorregador
    /** Chamado logo depois do movimento; vy = velocidade com que chegou no chao. */
    void feet(boolean landed, double vy, boolean jump, boolean sneak) {
        Entity p = g.p;
        int j = g.cur, x = (int) Math.floor(p.x), y = (int) Math.floor(p.y - 0.05), z = (int) Math.floor(p.z);
        int b = g.world.get(x, y, z);
        if (p.onGround && b == Blocks.SLIDE) {
            int f = g.world.meta(x, y, z) & 3;
            g.slide(-Game.BED_DX[f] * 7.5, -Game.BED_DZ[f] * 7.5);
            g.resetFall();
        }
        if (bouncing[j] && p.vy <= 0 && !p.onGround && jumpY[j] > -1e6) {
            float h = (float) (p.y - jumpY[j]);
            if (h > 3) g.records.submit(Records.BOUNCE, j, Math.round(h * 10) / 10f);
            jumpY[j] = -1e9;
        }
        if (!p.onGround) return;
        if (b != Blocks.TRAMPOLINE) {
            bouncing[j] = false;
            return;
        }
        g.resetFall();
        if (sneak || !landed && !jump) return;
        double v = jump ? Math.min(20, Math.max(11, -vy * 0.96 + 2)) : -vy * 0.75;
        if (v < 3) return;
        p.vy = v;
        p.onGround = false;
        bouncing[j] = true;
        jumpY[j] = p.y;
        g.burst(p.x, p.y + 0.1, p.z, Tex.C_BLUE, 5, 2);
        g.sfx(Audio.JUMP);
    }
}
