package br.terra.core;

/** 4.1: esconde-esconde, pega-bandeira, corrida de bichos e concurso de construcao. */
final class MiniExtra {
    static final int HIDE = 4, FLAG = 5, PETS = 6, BUILD = 7;
    static final int FLAG_GOAL = 3, HIDE_TIME = 25, SEEK_TIME = 90, PET_LEN = 45, BUILD_TIME = 300, PLOT = 5;
    static final String[] THEME = {"uma casa para um bicho", "um castelo", "um foguete", "um barco", "um robô", "um jardim",
            "uma ponte", "um animal gigante", "uma sorveteria", "um farol", "uma nave espacial", "um parque de diversões"};
    private static final int[] RACERS = {Mob.CAPY, Mob.PIG, Mob.CHICKEN, Mob.RABBIT, Mob.GOAT, Mob.SHEEP};

    private final Game g;
    private final MiniGames mg;
    // esconde-esconde: 0 J2 se esconde, 1 J1 procura, 2 J1 se esconde, 3 J2 procura
    int phase;
    private final float[] took = new float[2];
    // bandeira
    final boolean[] carry = new boolean[2];
    // corrida de bichos
    final Mob[] pet = new Mob[2];
    private final double[] prog = new double[2], speed = new double[2];
    private double dirX, dirZ;
    private final int[] hitMark = new int[2];
    // concurso
    String theme = "";
    boolean voting;
    final int[] stars = {3, 3};
    final boolean[] sure = new boolean[2];
    private short[][] before;
    private int[] plotY;
    private boolean[] primWas = new boolean[2];
    private String result;

    MiniExtra(Game g, MiniGames mg) {
        this.g = g;
        this.mg = mg;
    }

    /** Prepara; devolve o motivo se nao der. Quem chama ja parou o jogo anterior. */
    String prepare(int k, double cx, double cz) {
        result = null;
        voting = false;
        phase = 0;
        for (int j = 0; j < 2; j++) {
            carry[j] = sure[j] = false;
            primWas[j] = true;
            stars[j] = 3;
            prog[j] = 0;
            speed[j] = 1.6;
            took[j] = SEEK_TIME;
            hitMark[j] = 0;
        }
        if (k == FLAG || k == BUILD) {
            double r = k == FLAG ? 14 : 8;
            double[][] q = side(cx, cz, r);
            if (q == null) return "Muita água por perto: procure um lugar mais aberto";
            mg.pts = q;
            if (k == BUILD) {
                theme = THEME[(int) (g.random() * THEME.length)];
                plotY = new int[]{(int) q[0][1], (int) q[1][1]};
                before = new short[][]{snap(0), snap(1)};
            }
        }
        if (k == PETS && !track(cx, cz)) return "Precisa de um lugar mais plano e aberto";
        return null;
    }

    /** Dois pontos opostos em volta do centro, em terra firme. */
    private double[][] side(double cx, double cz, double r) {
        double[][] best = null;
        double low = 1e9;
        for (int a = 0; a < 8; a++) {
            double t = a * Math.PI / 8, dx = Math.cos(t) * r, dz = Math.sin(t) * r;
            double[][] q = {spot(cx - dx, cz - dz), spot(cx + dx, cz + dz)};
            if (wet(q[0]) || wet(q[1])) continue;
            double d = Math.abs(q[0][1] - q[1][1]);
            if (d < low) {
                low = d;
                best = q;
            }
        }
        return best;
    }

    private double[] spot(double x, double z) {
        x = Math.floor(x) + 0.5;
        z = Math.floor(z) + 0.5;
        return new double[]{x, floor(x, z) + 1, z};
    }

    private boolean wet(double[] q) {
        return Blocks.wet(g.world.get((int) Math.floor(q[0]), (int) q[1] - 1, (int) Math.floor(q[2]))) || q[1] <= WorldGen.SEA;
    }

    /** Chao de verdade: ignora folhas, troncos e plantas. */
    private int floor(double x, double z) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), y = g.world.top(bx, bz);
        if (y < 0) return g.world.gen.height(bx, bz);
        while (y > 1) {
            int b = g.world.get(bx, y, bz);
            if (Blocks.liquid(b) || Blocks.SOLID[b] && b != Blocks.LEAVES && b != Blocks.LOG && b != Blocks.BIRCH_LOG) break;
            y--;
        }
        return y;
    }

    private boolean track(double cx, double cz) {
        double low = 1e9;
        for (int a = 0; a < 16; a++) {
            double t = a * Math.PI / 8, dx = Math.cos(t), dz = Math.sin(t), cost = 0;
            for (int j = 0; j < 2; j++) {
                double ox = cx - dz * (j == 0 ? -1.6 : 1.6), oz = cz + dx * (j == 0 ? -1.6 : 1.6);
                int last = floor(ox, oz);
                for (int i = 1; i <= PET_LEN; i++) {
                    double x = ox + dx * i, z = oz + dz * i;
                    int y = floor(x, z), b = g.world.get((int) Math.floor(x), y, (int) Math.floor(z));
                    cost += Math.abs(y - last) + (Blocks.liquid(b) ? 20 : 0)
                            + (Blocks.SOLID[g.world.get((int) Math.floor(x), y + 2, (int) Math.floor(z))] ? 4 : 0);
                    last = y;
                }
            }
            if (cost < low) {
                low = cost;
                dirX = dx;
                dirZ = dz;
            }
        }
        mg.pts = new double[][]{spot(cx + dirX * PET_LEN, cz + dirZ * PET_LEN)};
        return low < 90;
    }

    /** Lugar de partida do jogador j. */
    double[] startOf(int k, int j, double cx, double cz) {
        if (k == FLAG || k == BUILD) return mg.pts[j].clone();
        double s = j == 0 ? -1.6 : 1.6;
        return k == PETS ? new double[]{cx - dirZ * s, floor(cx - dirZ * s, cz + dirX * s) + 1, cz + dirX * s} : spot(cx + s, cz);
    }

    /** Depois de por o jogador ligado no lugar. */
    void begin(int k, int j) {
        double fx = 0, fz = 0;
        if (k == PETS) {
            // corre com um bicho parecido com o seu, se tiver algum por perto
            Mob own = null;
            for (int i = 0, k2 = 0; i < g.mobs.size(); i++) {
                Mob m = g.mobs.get(i);
                if (m.puppet || !m.cared() || m.h > 1.7f || m.aquatic() || Math.hypot(m.x - g.p.x, m.z - g.p.z) > 24) continue;
                own = m;
                if (k2++ == j) break;
            }
            Mob m = new Mob(own != null ? own.type : RACERS[(int) (g.random() * RACERS.length)], g.p.x, g.p.y, g.p.z);
            if (own != null) {
                m.name = own.name;
                m.outfit = own.outfit;
                m.collar = own.collar;
                m.color = own.color;
            } else m.outfit = 1 + j;
            m.tamed = true;
            m.mini = m.puppet = true;
            m.yaw = (float) Math.atan2(-dirX, -dirZ);
            pet[j] = m;
            g.mobs.add(m);
            g.p.yaw = m.yaw;
            return;
        }
        if (mg.pts != null) {
            fx = mg.pts[1 - j][0] - g.p.x;
            fz = mg.pts[1 - j][2] - g.p.z;
            g.p.yaw = (float) Math.atan2(-fx, -fz);
        }
    }

    float timeOf(int k) { return k == HIDE ? HIDE_TIME : k == FLAG ? 300 : k == PETS ? 120 : BUILD_TIME; }

    void end() {
        for (int j = 0; j < 2; j++) {
            if (pet[j] != null) g.mobs.remove(pet[j]);
            pet[j] = null;
        }
    }

    /** Quem esta com a tela escura agora (-1 = ninguem). */
    int darkSide() { return mg.kind != HIDE || mg.count > 0 ? -1 : phase == 0 ? 0 : phase == 1 ? 1 : phase == 2 ? 1 : 0; }

    String darkText(int j) {
        if (darkSide() != j) return null;
        int s = (int) Math.ceil(Math.max(0, mg.time));
        return (phase & 1) == 0 ? "Vire de costas para a TV! O amigo está se escondendo · " + s : "Fique quietinho! O amigo está procurando · " + s;
    }

    private int seeker() { return phase < 2 ? 0 : 1; }

    /** Botoes durante o jogo; true = o jogo comum nao recebe os golpes. */
    void controls(Controls c) {
        int k = mg.kind, j = g.cur;
        boolean press = c.secondaryPresses > 0, hit = c.primary && !primWas[j];
        primWas[j] = c.primary;
        if (k == BUILD && !voting || k < HIDE) return;
        c.secondaryPresses = 0;
        c.primary = false;
        c.useHold = false;
        if (mg.count > 0) return;
        if (k == PETS && (press || hit)) {
            if (Math.abs(marker(j) - 0.5) < 0.15) {
                speed[j] = Math.min(7.5, speed[j] + 2.1);
                hitMark[j] = 1;
                g.sfx(Audio.PICKUP);
                g.burst(pet[j].x, pet[j].y + 0.2, pet[j].z, Tex.C_YELLOW, 6, 2);
            } else {
                speed[j] *= 0.6;
                hitMark[j] = -1;
                g.sfx(Audio.STEP_SOFT);
            }
        }
        if (k == BUILD && voting && !sure[j]) {
            if (hit) {
                stars[j] = stars[j] % 5 + 1;
                g.sfx(Audio.CLICK);
            }
            if (press) {
                sure[j] = true;
                g.sfx(Audio.CHECKPOINT);
            }
        }
    }

    /** Marcador da corrida: vai e volta de 0 a 1. */
    float marker(int j) {
        double t = (120 - mg.time) * 0.95 + j * 0.37;
        double f = t - Math.floor(t);
        return (float) (f < 0.5 ? f * 2 : 2 - f * 2);
    }

    int lastHit(int j) { return hitMark[j]; }

    private static double sq(double v) { return v * v; }

    private void place(int j, double[] a) {
        int was = g.cur;
        g.bind(j);
        g.p.x = a[0];
        g.p.y = a[1];
        g.p.z = a[2];
        g.p.vx = g.p.vy = g.p.vz = 0;
        g.resetFall();
        g.bind(was);
    }

    void tick(float dt) {
        int k = mg.kind;
        Entity a = g.ps[0].e, b = g.ps[1].e;
        if (k == HIDE) {
            int s = seeker(), h = 1 - s, still = (phase & 1) == 0 ? s : h;
            Entity e = g.ps[still].e;
            if ((phase & 1) == 0) place(still, mg.startPos(still));
            else {
                e.vx = e.vz = 0;
                e.x = hideX;
                e.z = hideZ;
                Entity q = g.ps[s].e;
                float used = SEEK_TIME - mg.time;
                if (sq(q.x - e.x) + sq(q.y - e.y) + sq(q.z - e.z) < 2.3 * 2.3) {
                    took[s] = used;
                    g.records.submit(Records.SEEK, s, used);
                    g.sayAll("Achou em " + (int) used + " segundos!");
                    g.sfx(Audio.CHECKPOINT);
                    next();
                    return;
                }
            }
            if (mg.time <= 0) {
                if ((phase & 1) == 1) g.sayAll("Tempo esgotado: ótimo esconderijo!");
                next();
            }
        } else if (k == FLAG) {
            for (int j = 0; j < 2 && mg.kind == k; j++) {
                Entity e = g.ps[j].e;
                double[] own = mg.pts[j], other = mg.pts[1 - j];
                if (!carry[j] && sq(e.x - other[0]) + sq(e.z - other[2]) < 2.2 && Math.abs(e.y - other[1]) < 3) {
                    carry[j] = true;
                    g.sfx(Audio.PICKUP);
                    g.sayAll("Jogador " + (j + 1) + " pegou a bandeira!");
                }
                if (carry[j] && sq(e.x - own[0]) + sq(e.z - own[2]) < 2.2 && Math.abs(e.y - own[1]) < 3) {
                    carry[j] = false;
                    mg.score[j]++;
                    g.sfx(Audio.CHECKPOINT);
                    g.burst(own[0], own[1] + 1, own[2], Tex.C_YELLOW, 16, 3);
                    if (mg.score[j] >= FLAG_GOAL) mg.finish(j);
                }
            }
            if (mg.kind == k && sq(a.x - b.x) + sq(a.y - b.y) + sq(a.z - b.z) < 1.7 * 1.7 && (carry[0] || carry[1])) {
                // encostou: quem leva a bandeira volta para a base
                for (int j = 0; j < 2; j++)
                    if (carry[j]) {
                        carry[j] = false;
                        place(j, mg.startPos(j));
                    }
                g.sfx(Audio.HIT);
                g.sayAll("Pego! A bandeira voltou para o lugar");
            }
            if (mg.kind == k && mg.time <= 0) mg.finish(mg.score[0] == mg.score[1] ? -1 : mg.score[0] > mg.score[1] ? 0 : 1);
        } else if (k == PETS) {
            for (int j = 0; j < 2; j++) {
                speed[j] += (1.6 - speed[j]) * dt * 0.75;
                prog[j] = Math.min(PET_LEN, prog[j] + speed[j] * dt);
            }
            ride(dt);
            mg.score[0] = (int) (prog[0] * 100 / PET_LEN);
            mg.score[1] = (int) (prog[1] * 100 / PET_LEN);
            boolean w0 = prog[0] >= PET_LEN, w1 = prog[1] >= PET_LEN;
            if (w0 || w1 || mg.time <= 0) mg.finish(w0 && w1 || !w0 && !w1 ? -1 : w0 ? 0 : 1);
        } else if (k == BUILD) {
            if (!voting) {
                if (mg.time <= 0) startVote();
            } else if (sure[0] && sure[1] || mg.time <= 0) {
                int j0 = jury(0), j1 = jury(1);
                mg.score[0] = stars[1] + j0;
                mg.score[1] = stars[0] + j1;
                result = "nota do amigo + júri: " + stars[1] + "+" + j0 + " x " + stars[0] + "+" + j1;
                mg.finish(mg.score[0] == mg.score[1] ? -1 : mg.score[0] > mg.score[1] ? 0 : 1);
            }
        }
    }

    private double hideX, hideZ;

    /** Poe os corredores em cima dos bichos (tambem na contagem). */
    void ride(float dt) {
        int was = g.cur;
        for (int j = 0; j < 2; j++) {
            Mob m = pet[j];
            if (m == null) continue;
            double[] s = mg.startPos(j);
            m.x = s[0] + dirX * prog[j];
            m.z = s[2] + dirZ * prog[j];
            double y = floor(m.x, m.z) + 1;
            m.y += (y - m.y) * Math.min(1, dt * 10);
            if (mg.count <= 0) {
                m.walkAnim += dt * speed[j] * 3;
                m.y += Math.abs(Math.sin(m.walkAnim * 0.7)) * 0.03;
            }
            g.bind(j);
            g.p.x = m.x;
            g.p.z = m.z;
            g.p.y = m.y + m.h * 0.75;
            g.p.vx = g.p.vy = g.p.vz = 0;
            g.resetFall();
        }
        g.bind(was);
    }

    private void next() {
        phase++;
        if (phase == 4) {
            mg.score[0] = Math.round(took[0]);
            mg.score[1] = Math.round(took[1]);
            result = "achou em " + mg.score[0] + " s x " + mg.score[1] + " s";
            mg.finish(mg.score[0] == mg.score[1] ? -1 : mg.score[0] < mg.score[1] ? 0 : 1);
            return;
        }
        if ((phase & 1) == 1) {
            Entity e = g.ps[1 - seeker()].e;
            hideX = e.x;
            hideZ = e.z;
            mg.time = SEEK_TIME;
            g.sfx(Audio.LEVEL_UP);
        } else {
            mg.time = HIDE_TIME;
            place(0, mg.startPos(0));
            place(1, mg.startPos(1));
            g.sayAll("Trocou! Agora é o Jogador 1 que se esconde");
        }
    }

    void startVote() {
        if (mg.kind != BUILD || voting) return;
        voting = true;
        mg.time = 60;
        g.sfx(Audio.LEVEL_UP);
        g.sayAll("Tempo! Agora dê uma nota para a obra do amigo");
        for (int j = 0; j < 2; j++) {
            // de frente para a obra do outro
            double[] o = mg.pts[1 - j], m = mg.pts[j];
            double dx = m[0] - o[0], dz = m[2] - o[2], d = Math.sqrt(dx * dx + dz * dz) + 1e-6;
            double[] q = spot(o[0] + dx / d * 7.5, o[2] + dz / d * 7.5);
            int top = g.world.top((int) Math.floor(q[0]), (int) Math.floor(q[2]));
            q[1] = Math.max(1, top + 1);
            place(j, q);
            g.ps[j].e.yaw = (float) Math.atan2(-(o[0] - q[0]), -(o[2] - q[2]));
        }
    }

    private short[] snap(int j) {
        short[] r = new short[(2 * PLOT + 1) * (2 * PLOT + 1) * 16];
        int x0 = (int) Math.floor(mg.pts[j][0]) - PLOT, z0 = (int) Math.floor(mg.pts[j][2]) - PLOT, i = 0;
        for (int y = plotY[j] - 2; y < plotY[j] + 14; y++) for (int z = 0; z <= 2 * PLOT; z++) for (int x = 0; x <= 2 * PLOT; x++) r[i++] = (short) g.world.get(x0 + x, y, z0 + z);
        return r;
    }

    /** Juri: ate 5 estrelas pelo tamanho da obra e pela variedade de blocos. */
    int jury(int j) {
        short[] now = snap(j);
        java.util.HashSet<Integer> kinds = new java.util.HashSet<Integer>();
        int n = 0;
        for (int i = 0; i < now.length; i++)
            if (now[i] != before[j][i] && now[i] != 0) {
                n++;
                kinds.add((int) now[i]);
            }
        double v = Math.min(2.5, n / 32.0) + Math.min(2.5, kinds.size() / 2.4);
        return n == 0 ? 0 : (int) Math.max(1, Math.round(v));
    }

    String result() { return result; }

    double[] target(int j) { return mg.kind == FLAG ? mg.pts[carry[j] ? j : 1 - j] : mg.kind == BUILD && !voting ? mg.pts[j] : null; }

    String targetName(int j) { return mg.kind == FLAG ? carry[j] ? "Sua base" : "Bandeira" : "Seu terreno"; }

    String hint() {
        return mg.kind == HIDE ? "Um se esconde em " + HIDE_TIME + " s, o outro procura. Depois troca"
                : mg.kind == FLAG ? "Pegue a bandeira do amigo e leve para a sua base" : mg.kind == PETS
                ? "Aperte usar quando a marca passar no verde!" : "Construam: " + theme + "!";
    }

    String status(int j, String clock) {
        switch (mg.kind) {
            case HIDE: {
                if (j != seeker() || (phase & 1) == 0) return (phase & 1) == 0 && j != seeker() ? "Esconda-se! " + clock : clock;
                double d = Math.sqrt(sq(g.ps[0].e.x - g.ps[1].e.x) + sq(g.ps[0].e.z - g.ps[1].e.z));
                return "Procure! " + clock + (mg.time < SEEK_TIME - 20 ? "   ·   " + (d < 6 ? "FERVENDO!" : d < 13 ? "Quente" : d < 24 ? "Morno" : "Frio") : "");
            }
            case FLAG: return mg.score[j] + " x " + mg.score[1 - j] + "   ·   até " + FLAG_GOAL + "   ·   " + clock + (carry[j] ? "   ·   LEVE PARA A BASE!" : carry[1 - j] ? "   ·   PEGUE O AMIGO!" : "");
            case PETS: return "Você " + mg.score[j] + "%   ·   amigo " + mg.score[1 - j] + "%";
            default:
                if (!voting) return "Tema: " + theme + "   ·   " + clock;
                return sure[j] ? "Nota enviada, espere o amigo" : "Sua nota: " + "★★★★★".substring(0, stars[j]) + "☆☆☆☆☆".substring(stars[j])
                        + "   ·   quebrar: muda   ·   usar: confirma";
        }
    }
}
