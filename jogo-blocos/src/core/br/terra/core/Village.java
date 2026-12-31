package br.terra.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashSet;

/**
 * 4.2: a vila que cresce. Uma Placa de casa dentro de uma casa fechada, com porta, cama e luz, atrai um morador.
 * O jogo reconhece os comodos pelos moveis e o morador agradece cada um com um presente.
 */
public final class Village {
    public static final int MAX = 24;
    private static final int LIMIT = 700;
    public static final String[] ROOM = {"Quarto", "Cozinha", "Sala", "Banheiro", "Biblioteca", "Oficina", "Aquário", "Salão de festas"};
    public static final String[] ROOM_HINT = {"cama", "fogão ou fornalha + geladeira ou pia", "sofá ou cadeira + TV, tapete ou quadro",
            "banheira + pia", "3 estantes ou prateleiras", "bancada + baú, bigorna ou mesa de encantar", "aquário", "2 enfeites de festa diferentes"};
    private static final int[][] THANKS = {{Items.EMERALD, 3}, {Items.PUMPKIN_SOUP, 2}, {Blocks.PAINTING, 2}, {Items.GOLDEN_CARROT, 3},
            {Items.EMERALD, 5}, {Items.IRON_BAR, 5}, {Items.SALMON_COOKED, 4}, {Items.FIREWORK, 6}};
    private static final String[] NAMES = {"Bia", "Davi", "Lina", "Téo", "Nina", "Caio", "Duda", "Igor", "Maya", "Otto", "Cora", "Raul",
            "Lia", "Beto", "Iara", "Noel", "Rosa", "Tito", "Malu", "Zeca", "Flora", "Hugo", "Dora", "Vico"};
    /** Moradores para subir de nivel, nome do nivel e premio. */
    private static final int[] NEED = {1, 3, 5, 8, 12};
    private static final String[] LEVEL = {"Terreno vazio", "Acampamento", "Vilarejo", "Vila", "Vila grande", "Cidade"};
    private static final int[][] PRIZE = {{Items.EMERALD, 5}, {Items.GOLDEN_APPLE, 2}, {Items.DIAMOND, 3}, {Items.DIAMOND, 5}, {Items.DIAMOND, 10}};

    /** Uma casa com placa. */
    public static final class Home {
        public int x, y, z, id;
        public String name = "";
        public int job, rooms, thanked;
        public boolean lives, helper, ok;
        public String lack = "";
        /** Onde o morador fica dentro de casa. */
        int hx, hy, hz;
        float wait, away, work, gift;
        boolean told;
        int tx, ty, tz;
        float taskT = -1;
        Mob mob;
        /** 4.3: visita a um vizinho. */
        float visitT = 25, outT;
        int friend = -1;
        boolean met;
    }

    // ---------------------------------------------------------------- 4.3: feira e pedidos de obra
    /** Barraca da feira (a ultima colocada). */
    public boolean stall;
    public int stallX, stallY, stallZ;
    /** Pedido de obra: assunto (-1 = nenhum), quem pediu, dia do ultimo entregue, quantos ja entregues e quanto falta. */
    public int job = -1, jobHome, jobDay, built, jobHave;
    private float jobT, fairT;
    private boolean fairOn;
    /** Trocas ja feitas na feira de hoje. */
    private int fairDay, fairDone;

    private static final String[] JOB = {null, "uma cozinha", "uma sala", "um banheiro", "uma biblioteca", "uma oficina", "um aquário", "um salão de festas",
            "um jardim", "ruas iluminadas", "uma horta", "uma pracinha", "uma feira"};
    private static final String[] JOB_HINT = {null, null, null, null, null, null, null, null, "8 flores perto da casa", "4 lanternas ou luminárias do lado de fora",
            "12 plantas crescendo", "4 cadeiras ou sofás do lado de fora", "coloque uma Barraca de feira"};
    private static final int[] JOB_NEED = {0, 1, 1, 1, 1, 1, 1, 1, 8, 4, 12, 4, 1};

    public String jobText() {
        Home h = byId(jobHome);
        if (job < 0 || h == null) return null;
        return job < 8 ? "Pedido de obra: faça " + JOB[job] + " na casa de " + h.name : "Pedido de " + h.name + " para a vila: faça " + JOB[job];
    }

    public String jobHint() {
        if (job < 0) return "";
        return job < 8 ? ROOM_HINT[job] : JOB_HINT[job] + (JOB_NEED[job] > 1 ? " (" + Math.min(jobHave, JOB_NEED[job]) + "/" + JOB_NEED[job] + ")" : "");
    }

    /** Conta o que o pedido ao ar livre precisa, em volta da casa. */
    private int outdoor(Home h, int kind) {
        if (kind == 12) return stall ? 1 : 0;
        int n = 0;
        World w = g.world;
        for (int z = h.hz - 12; z <= h.hz + 12; z++) for (int x = h.hx - 12; x <= h.hx + 12; x++) {
            if (!w.loaded(x, z)) continue;
            for (int y = Math.max(1, h.hy - 5); y <= Math.min(Chunk.H - 2, h.hy + 6); y++) {
                int b = w.get(x, y, z);
                if (b == Blocks.AIR) continue;
                boolean hit = kind == 8 ? b == Blocks.FLOWER_RED || b == Blocks.FLOWER_YELLOW || b == Blocks.FLOWER_BLUE || b == Blocks.DAISY
                        : kind == 10 ? Blocks.isCrop(b)
                        : kind == 9 ? b == Blocks.LANTERN || b == Blocks.LAMP || b == Blocks.PUMPKIN_LAMP || b == Blocks.SHADE
                        : b == Blocks.CHAIR || b == Blocks.SOFA;
                if (hit && (kind == 8 || kind == 10 || open(x, y, z))) n++;
            }
        }
        return n;
    }

    /** Ao ar livre: nada opaco logo acima (ate 12 blocos). */
    private boolean open(int x, int y, int z) {
        for (int k = 1; k <= 12 && y + k < Chunk.H; k++) if (Blocks.OPAQUE[g.world.get(x, y + k, z)]) return false;
        return true;
    }

    private int have(Home h, int kind) { return kind < 8 ? (h.rooms >> kind) & 1 : outdoor(h, kind); }

    private void jobTick(float dt) {
        if (job >= 0) {
            jobT += dt;
            if (jobT < 2) return;
            jobT = 0;
            Home h = byId(jobHome);
            if (h == null || !h.lives) {
                job = -1;
                return;
            }
            if (!near(h, 34) || !g.world.loaded(h.x, h.z)) return;
            jobHave = have(h, job);
            if (jobHave < JOB_NEED[job]) return;
            String what = JOB[job];
            job = -1;
            jobDay = g.day();
            built++;
            int pay = 5 + Math.min(5, built);
            if (!g.creative) {
                g.giveAll(Items.EMERALD, pay);
                g.giveAll(built % 3 == 0 ? Items.DIAMOND : Items.GOLDEN_CARROT, 2);
            }
            g.sayAll("Obra entregue: " + what + "! " + h.name + " agradece" + (g.creative ? "" : " com " + pay + " esmeraldas"));
            g.sfx(Audio.ACHIEVE);
            for (int k = 0; k < 3; k++) g.launchFirework(h.x + k * 3 - 3, h.y + 7, h.z, k);
            save();
            return;
        }
        if (jobDay == g.day() || g.isNight()) return;
        jobT += dt;
        if (jobT < 20) return;
        jobT = 0;
        ArrayList<Home> l = new ArrayList<Home>();
        for (Home h : homes) if (h.lives && h.ok && near(h, 30) && g.world.loaded(h.x, h.z)) l.add(h);
        if (l.isEmpty()) return;
        Home h = l.get((int) (Noise.hash2(g.seed ^ 0x0B4AL, g.day(), built) * l.size()) % l.size());
        int k0 = (int) (Noise.hash2(g.seed ^ 0x0B4BL, g.day(), built) * 12);
        for (int i = 0; i < 12; i++) {
            int k = 1 + (k0 + i) % 12;
            if (k == 12 && residents() < 2 || have(h, k) >= JOB_NEED[k]) continue;
            job = k;
            jobHome = h.id;
            jobHave = 0;
            g.sayAll(jobText() + " (veja no Livro da aventura)");
            g.sfx(Audio.PICKUP);
            save();
            return;
        }
        jobDay = g.day(); // nada a pedir hoje
    }

    // ---- feira
    private static final int[][] FAIR = {{Items.WHEAT_ITEM, 10, Items.EMERALD, 2}, {Items.CARROT, 10, Items.EMERALD, 2}, {Items.POTATO, 10, Items.EMERALD, 2},
            {Items.FISH_RAW, 5, Items.EMERALD, 2}, {Items.LEATHER, 4, Items.EMERALD, 2}, {Items.COAL, 12, Items.EMERALD, 2},
            {Items.EMERALD, 3, Items.DIAMOND, 1}, {Items.EMERALD, 2, Items.GOLDEN_APPLE, 1}, {Items.EMERALD, 1, Items.FIREWORK, 6}, {Items.EMERALD, 1, Blocks.GIFT, 2},
            {Items.EMERALD, 2, Blocks.AQUARIUM, 1}, {Items.EMERALD, 2, Blocks.SOFA, 1}, {Items.EMERALD, 1, Blocks.LANTERN, 3}, {Items.EMERALD, 1, Items.PUMPKIN_SOUP, 3}};

    public boolean fairOpen() {
        double t = (g.time % Game.DAY_LENGTH) / Game.DAY_LENGTH;
        return stall && residents() >= 2 && g.day() % 3 == 0 && t < 0.6;
    }

    /** Ofertas de hoje: 3 em que a feira compra e 4 em que ela vende. */
    public int[][] fairOffers() {
        int[][] r = new int[7][];
        int a = (int) (Noise.hash2(g.seed ^ 0xFE1AL, g.day(), 1) * 6), b = (int) (Noise.hash2(g.seed ^ 0xFE1AL, g.day(), 2) * 8);
        for (int i = 0; i < 3; i++) r[i] = FAIR[(a + i) % 6];
        for (int i = 0; i < 4; i++) r[3 + i] = FAIR[6 + (b + i * 3) % 8];
        return r;
    }

    public boolean fairSold(int i) { return fairDay == g.day() && (fairDone >> i & 1) != 0; }

    public String fairBuy(int i) {
        if (!fairOpen()) return "A feira já fechou";
        if (fairSold(i)) return "Já acabou: volte na próxima feira";
        int[] o = fairOffers()[i];
        if (!g.trade(o)) return "Faltam " + Items.name(o[0]);
        if (fairDay != g.day()) fairDone = 0;
        fairDay = g.day();
        fairDone |= 1 << i;
        save();
        return "Troca feita: " + o[3] + " " + Items.name(o[2]);
    }

    public String fairWhen() {
        if (!stall) return "Feira: coloque uma Barraca de feira (a cada 3 dias)";
        if (residents() < 2) return "Feira: precisa de 2 moradores";
        if (fairOpen()) return "Feira aberta agora! Use a barraca";
        int d = g.day() + 1;
        while (d % 3 != 0) d++;
        return "Próxima feira: dia " + d + ", de manhã";
    }

    boolean openFair(int x, int y, int z) {
        if (!stall) stallPlaced(x, y, z);
        if (fairOpen()) return true;
        g.say(fairWhen());
        return false;
    }

    void stallPlaced(int x, int y, int z) {
        stall = true;
        stallX = x; stallY = y; stallZ = z;
        save();
        g.say(fairWhen());
    }

    void stallGone(int x, int y, int z) {
        if (stall && x == stallX && y == stallY && z == stallZ) stall = false;
    }

    private void fairTick() {
        boolean now = fairOpen() && g.world.loaded(stallX, stallZ);
        if (now && !fairOn) {
            g.sayAll("Hoje tem feira na vila! Os moradores estão indo para a barraca");
            g.sfx(Audio.TRADE);
        }
        fairOn = now;
    }

    /** Passeio do morador: feira ou visita. Devolve true se ele tem para onde ir. */
    private boolean outing(Home h, Mob m, float dt) {
        double tx, tz;
        int ty;
        if (fairOn && dist2(h.hx, h.hz, stallX, stallZ) < 60 * 60) {
            h.friend = -1;
            // atras da barraca, do lado oposto ao jogador: ninguem tapa o balcao
            Entity who = g.playerEntity(0);
            int k = homes.indexOf(h);
            double a = Math.atan2(stallZ + 0.5 - who.z, stallX + 0.5 - who.x) + (k % 2 == 0 ? 1 : -1) * (0.45 + (k / 2 % 3) * 0.4);
            tx = stallX + 0.5 + Math.cos(a) * 2.6;
            tz = stallZ + 0.5 + Math.sin(a) * 2.6;
            ty = stallY;
        } else {
            if (h.friend < 0) {
                h.visitT -= dt;
                if (h.visitT > 0 || h.helper || g.isNight()) return false;
                h.visitT = 50 + (h.id * 17) % 40;
                for (int i = 1; i < homes.size(); i++) {
                    Home o = homes.get((homes.indexOf(h) + i + g.day()) % homes.size());
                    if (o == h || !o.lives || o.mob == null || o.mob.sleeping || o.friend >= 0 || dist2(h.hx, h.hz, o.hx, o.hz) > 48 * 48) continue;
                    h.friend = o.id;
                    h.outT = 0;
                    h.met = false;
                    break;
                }
                if (h.friend < 0) return false;
            }
            Home o = byId(h.friend);
            h.visitT -= dt;
            if (o == null || o.mob == null || g.isNight() || h.visitT < 10) {
                h.friend = -1;
                h.visitT = 60;
                h.outT = 0;
                return false;
            }
            tx = o.mob.x; tz = o.mob.z; ty = (int) Math.floor(o.mob.y + 0.1);
        }
        double dx = tx - m.x, dz = tz - m.z, d = Math.sqrt(dx * dx + dz * dz);
        boolean there = d < 2.4 && Math.abs(m.y - ty) < 2;
        m.working = !there;
        m.workX = tx;
        m.workZ = tz;
        if (!there) {
            h.outT += dt;
            if (h.outT > 9) { // porta ou parede no caminho: da a volta
                h.outT = 0;
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4, x = Math.floor(tx + Math.cos(a) * 1.5) + 0.5, z = Math.floor(tz + Math.sin(a) * 1.5) + 0.5;
                    if (!m.boxFree(g.world, x, ty + 0.02, z) || !Blocks.SOLID[g.world.get((int) Math.floor(x), ty - 1, (int) Math.floor(z))]) continue;
                    g.puff(m.x, m.y + 0.8, m.z, Tex.SMOKE, 0.6f);
                    m.x = x; m.y = ty + 0.02; m.z = z;
                    m.vx = m.vy = m.vz = 0;
                    break;
                }
            }
        } else {
            h.outT = 0;
            if (h.friend >= 0 && !h.met) {
                h.met = true;
                Home o = byId(h.friend);
                g.puff(m.x, m.y + 2.1, m.z, Tex.HEART_FULL, 0.7f);
                g.puff(o.mob.x, o.mob.y + 2.1, o.mob.z, Tex.HEART_FULL, 0.7f);
                if (near(h, 18)) g.say(h.name + " foi visitar " + o.name);
            }
        }
        return true;
    }

    private static double dist2(double x, double z, double a, double b) { return (x - a) * (x - a) + (z - b) * (z - b); }

    public int visitsNow() {
        int n = 0;
        for (Home h : homes) if (h.friend >= 0 && h.met) n++;
        return n;
    }

    /** Usado nos testes: ninguem espera para visitar ou pedir. */
    public void hurryTest() {
        for (Home h : homes) h.visitT = h.friend >= 0 ? h.visitT : 0;
        jobT = 30;
    }

    public void jobTest(int kind) { job = kind; jobHome = homes.get(0).id; jobT = 9; }

    private final Game g;
    private final File file;
    public final ArrayList<Home> homes = new ArrayList<Home>();
    private int nextId, prized;
    private float scanT;
    private int scanI;

    Village(Game g, File dir) {
        this.g = g;
        file = dir == null ? null : new File(dir, "vila.txt");
        if (file == null || !file.exists()) return;
        BufferedReader r = null;
        try {
            r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String[] v = r.readLine().trim().split(" ");
            nextId = Integer.parseInt(v[0]);
            prized = Integer.parseInt(v[1]);
            String line;
            while ((line = r.readLine()) != null && homes.size() < MAX) {
                v = line.trim().split(" ");
                if (v[0].equals("F") && v.length >= 12) { // 4.3: feira e pedidos
                    int[] q = new int[11];
                    for (int i = 0; i < 11; i++) q[i] = Integer.parseInt(v[i + 1]);
                    stall = q[0] == 1; stallX = q[1]; stallY = q[2]; stallZ = q[3];
                    job = q[4] >= 1 && q[4] < JOB.length ? q[4] : -1;
                    jobHome = q[5]; jobDay = q[6]; built = q[7]; fairDay = q[8]; fairDone = q[9];
                    continue;
                }
                if (v.length < 12) continue;
                Home h = new Home();
                h.x = Integer.parseInt(v[0]); h.y = Integer.parseInt(v[1]); h.z = Integer.parseInt(v[2]);
                h.id = Integer.parseInt(v[3]);
                h.name = v[4];
                h.job = Math.max(0, Math.min(Game.JOB_NAME.length - 1, Integer.parseInt(v[5])));
                h.rooms = Integer.parseInt(v[6]);
                h.thanked = Integer.parseInt(v[7]);
                int f = Integer.parseInt(v[8]);
                h.lives = (f & 1) != 0; h.helper = (f & 2) != 0; h.ok = (f & 4) != 0;
                h.hx = Integer.parseInt(v[9]); h.hy = Integer.parseInt(v[10]); h.hz = Integer.parseInt(v[11]);
                homes.add(h);
            }
        } catch (IOException e) {
            // so perde o que faltou ler
        } catch (RuntimeException e) {
            // linha estragada: fica com as anteriores
        } finally {
            if (r != null) try { r.close(); } catch (IOException ignored) { }
        }
    }

    void save() {
        if (file == null || homes.isEmpty() && !stall && !file.exists()) return;
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
            w.write(nextId + " " + prized + "\n");
            w.write("F " + (stall ? 1 : 0) + " " + stallX + " " + stallY + " " + stallZ + " " + job + " " + jobHome + " " + jobDay + " " + built + " "
                    + fairDay + " " + fairDone + " 0\n");
            for (Home h : homes)
                w.write(h.x + " " + h.y + " " + h.z + " " + h.id + " " + h.name + " " + h.job + " " + h.rooms + " " + h.thanked + " "
                        + ((h.lives ? 1 : 0) | (h.helper ? 2 : 0) | (h.ok ? 4 : 0)) + " " + h.hx + " " + h.hy + " " + h.hz + "\n");
        } catch (IOException e) {
            // sem espaco: continua na memoria
        } finally {
            if (w != null) try { w.close(); } catch (IOException ignored) { }
        }
    }

    public int residents() {
        int n = 0;
        for (Home h : homes) if (h.lives) n++;
        return n;
    }

    public int level() {
        int n = residents(), l = 0;
        while (l < NEED.length && n >= NEED[l]) l++;
        return l;
    }

    public String levelName() { return LEVEL[level()]; }

    /** Quantos moradores para o proximo nivel (0 = ja e o maior). */
    public int nextNeed() { return level() < NEED.length ? NEED[level()] : 0; }

    public Home byId(int id) {
        for (Home h : homes) if (h.id == id) return h;
        return null;
    }

    private Home at(int x, int y, int z) {
        for (Home h : homes) if (h.x == x && h.y == y && h.z == z) return h;
        return null;
    }

    // ---------------------------------------------------------------- reconhecer a casa
    private static boolean wall(int b) {
        int s = Blocks.SHAPE[b];
        return s == Blocks.S_CUBE && Blocks.SOLID[b] || s == Blocks.S_SLAB || s == Blocks.S_STAIRS;
    }

    private static boolean door(int b) { return Blocks.isDoor(b) || b == Blocks.TRAPDOOR || b == Blocks.FENCE_GATE; }

    private static final int[][] D6 = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};

    /** Conta o que ha no comodo a partir de um ponto; false se ele for aberto (vaza para fora). */
    private boolean region(int x, int y, int z, HashSet<Long> seen, int[] cnt, ArrayList<int[]> doors, ArrayList<int[]> free) {
        ArrayList<int[]> q = new ArrayList<int[]>();
        q.add(new int[]{x, y, z});
        seen.add(Game.key(x, y, z));
        World w = g.world;
        for (int i = 0; i < q.size(); i++) {
            if (q.size() > LIMIT) return false;
            int[] c = q.get(i);
            int here = w.get(c[0], c[1], c[2]);
            cnt[here]++;
            if (Blocks.emit(here, w.meta(c[0], c[1], c[2])) >= 7) cnt[Blocks.COUNT]++;
            if (here == Blocks.AIR && Blocks.OPAQUE[w.get(c[0], c[1] - 1, c[2])] && w.get(c[0], c[1] + 1, c[2]) == Blocks.AIR) free.add(c);
            for (int[] d : D6) {
                int nx = c[0] + d[0], ny = c[1] + d[1], nz = c[2] + d[2];
                if (ny < 1 || ny >= Chunk.H - 1 || !w.loaded(nx, nz)) return false;
                if (!seen.add(Game.key(nx, ny, nz))) continue;
                int b = w.get(nx, ny, nz);
                if (door(b)) doors.add(new int[]{nx, ny, nz});
                else if (wall(b)) {
                    cnt[b]++;
                    if (Blocks.emit(b, w.meta(nx, ny, nz)) >= 7) cnt[Blocks.COUNT]++;
                } else q.add(new int[]{nx, ny, nz});
            }
        }
        return true;
    }

    /** Confere a casa inteira: comodos ligados por portas internas contam juntos. */
    void check(Home h) {
        h.rooms = 0;
        h.ok = false;
        int[] cnt = new int[Blocks.COUNT + 1]; // a ultima casa conta as luzes
        HashSet<Long> seen = new HashSet<Long>();
        ArrayList<int[]> doors = new ArrayList<int[]>(), free = new ArrayList<int[]>();
        if (!region(h.x, h.y, h.z, seen, cnt, doors, free)) {
            h.lack = "a casa está aberta: feche paredes e telhado";
            return;
        }
        for (int i = 0; i < doors.size() && i < 16; i++) {
            int[] d = doors.get(i);
            for (int k = 0; k < 4; k++) {
                int nx = d[0] + D6[k][0], nz = d[2] + D6[k][2], b = g.world.get(nx, d[1], nz);
                if (wall(b) || door(b) || seen.contains(Game.key(nx, d[1], nz))) continue;
                int[] c2 = new int[Blocks.COUNT + 1];
                HashSet<Long> s2 = new HashSet<Long>(seen);
                ArrayList<int[]> d2 = new ArrayList<int[]>(), f2 = new ArrayList<int[]>();
                if (!region(nx, d[1], nz, s2, c2, d2, f2)) continue;
                seen = s2;
                for (int j = 0; j < cnt.length; j++) cnt[j] += c2[j];
                doors.addAll(d2);
                free.addAll(f2);
            }
        }
        StringBuilder miss = new StringBuilder();
        if (doors.isEmpty()) miss.append("porta, ");
        if (cnt[Blocks.BED] == 0) miss.append("cama, ");
        if (cnt[Blocks.COUNT] == 0) miss.append("luz (tocha ou abajur), ");
        if (free.isEmpty()) miss.append("espaço livre no chão, ");
        h.rooms = rooms(cnt);
        if (miss.length() > 0) {
            h.lack = "falta " + miss.substring(0, miss.length() - 2);
            return;
        }
        h.lack = "";
        h.ok = true;
        int[] best = free.get(0);
        double bd = 1e9;
        for (int[] f : free) {
            double d = Math.abs(f[0] - h.x) + Math.abs(f[2] - h.z) + Math.abs(f[1] - h.y) * 0.1;
            if (d < 1) d = 3; // nao fica colado na placa
            if (d < bd) { bd = d; best = f; }
        }
        h.hx = best[0]; h.hy = best[1]; h.hz = best[2];
    }

    private static int rooms(int[] c) {
        int m = 0, carpets = 0, fest = 0;
        for (int i = 0; i < Blocks.WOOL_COLORS; i++) carpets += c[Blocks.CARPET + i];
        for (int b = Blocks.BUNTING; b <= Blocks.GIFT; b++) if (c[b] > 0) fest++;
        if (c[Blocks.BED] > 0) m |= 1;
        if (c[Blocks.STOVE] + c[Blocks.FURNACE] > 0 && c[Blocks.FRIDGE] + c[Blocks.SINK] > 0) m |= 2;
        if (c[Blocks.SOFA] + c[Blocks.CHAIR] > 0 && c[Blocks.TV] + carpets + c[Blocks.PAINTING] + c[Blocks.CANVAS] > 0) m |= 4;
        if (c[Blocks.TUB] > 0 && c[Blocks.SINK] > 0) m |= 8;
        if (c[Blocks.BOOKSHELF] + c[Blocks.SHELF] >= 3) m |= 16;
        if (c[Blocks.TABLE] > 0 && c[Blocks.CHEST] + c[Blocks.ANVIL] + c[Blocks.ENCHANT_TABLE] > 0) m |= 32;
        if (c[Blocks.AQUARIUM] > 0) m |= 64;
        if (fest >= 2) m |= 128;
        return m;
    }

    public static String roomList(int rooms) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < ROOM.length; i++) if ((rooms & 1 << i) != 0) s.append(s.length() > 0 ? ", " : "").append(ROOM[i]);
        return s.length() == 0 ? "sem cômodos ainda" : s.toString();
    }

    // ---------------------------------------------------------------- placa
    void placed(int x, int y, int z) {
        if (homes.size() >= MAX) {
            g.say("A vila já tem " + MAX + " casas: esta placa é só enfeite");
            return;
        }
        Home h = new Home();
        h.x = x; h.y = y; h.z = z;
        h.id = nextId++;
        int k = (int) (Noise.hash2(g.seed ^ 0x51AL, h.id, 7) * 1000);
        h.name = NAMES[(h.id * 7 + (int) (g.seed & 15)) % NAMES.length];
        h.job = k % Game.JOB_NAME.length;
        homes.add(h);
        use(x, y, z);
    }

    /** Usar a placa: diz o que falta ou quem mora ali. */
    void use(int x, int y, int z) {
        Home h = at(x, y, z);
        if (h == null) {
            placed(x, y, z);
            return;
        }
        check(h);
        if (!h.ok) g.say((h.lives ? "Casa de " + h.name + ": " : "Casa: ") + h.lack);
        else g.say((h.lives ? "Casa de " + h.name : "Casa pronta! Um morador está a caminho") + "  ·  " + roomList(h.rooms));
    }

    void removed(int x, int y, int z) {
        Home h = at(x, y, z);
        if (h == null) return;
        homes.remove(h);
        if (h.lives) g.sayAll(h.name + " foi embora da vila");
        if (h.mob != null) g.mobs.remove(h.mob);
    }

    // ---------------------------------------------------------------- dia a dia
    private boolean near(Home h, double r) {
        for (int i = 0; i < g.players; i++) {
            Entity e = g.playerEntity(i);
            double dx = e.x - h.x, dz = e.z - h.z;
            if (dx * dx + dz * dz < r * r) return true;
        }
        return false;
    }

    /** Uma vez por quadro, com o jogador 1 ligado. */
    void tick(float dt) {
        if (homes.isEmpty()) return;
        scanT += dt;
        if (scanT > 1.5f) {
            scanT = 0;
            Home h = homes.get(scanI++ % homes.size());
            if (near(h, 40) && g.world.loaded(h.x, h.z)) {
                if (g.world.get(h.x, h.y, h.z) != Blocks.PLAQUE) {
                    removed(h.x, h.y, h.z);
                    return;
                }
                check(h);
            }
        }
        fairT += dt;
        if (fairT > 1) {
            fairT = 0;
            fairTick();
        }
        jobTick(dt);
        for (int i = 0; i < homes.size(); i++) home(homes.get(i), dt);
    }

    private void home(Home h, float dt) {
        if (!near(h, 60) || !g.world.loaded(h.x, h.z)) {
            h.away = 0;
            return;
        }
        if (!h.lives) {
            h.wait = h.ok ? h.wait + dt : 0;
            if (h.wait < 12) return;
            h.lives = true;
            h.away = 0;
            g.sayAll(h.name + " veio morar na vila! (" + Game.JOB_NAME[h.job] + ")");
            g.sfx(Audio.ACHIEVE);
            g.unlock(Game.ACH_VILLAGE);
            int l = level();
            if (l > prized) {
                prized = l;
                int[] p = PRIZE[l - 1];
                if (!g.creative) g.giveAll(p[0], p[1]);
                g.sayAll("Sua vila virou " + LEVEL[l] + "!" + (g.creative ? "" : " Prêmio: " + p[1] + " " + Items.name(p[0])));
                for (int k = 0; k < 3; k++) g.launchFirework(h.x + k * 2 - 2, h.y + 6, h.z, k);
            }
            save();
        }
        if (h.mob != null && (h.mob.health <= 0 || !g.mobs.contains(h.mob))) h.mob = null;
        if (h.mob == null) {
            h.away -= dt;
            if (h.away > 0) return;
            Mob m = new Mob(Mob.VILLAGER, h.hx + 0.5, h.hy, h.hz + 0.5);
            if (!m.boxFree(g.world, m.x, m.y, m.z)) {
                h.away = 5;
                return;
            }
            m.job = h.job;
            m.name = h.name;
            m.settler = h.id;
            m.homeX = h.hx + 0.5; m.homeY = h.hy; m.homeZ = h.hz + 0.5;
            g.mobs.add(m);
            h.mob = m;
            h.away = 45; // se algo acontecer com ele, volta depois de um tempo
        }
        Mob m = h.mob;
        double dx = m.x - m.homeX, dz = m.z - m.homeZ, d = Math.sqrt(dx * dx + dz * dz);
        m.homeX = h.hx + 0.5; m.homeY = h.hy; m.homeZ = h.hz + 0.5;
        boolean out = !m.sleeping && (fairOn || h.friend >= 0);
        if (d > (out ? 64 : 26) || m.sleeping && (d > 2 || Math.abs(m.y - h.hy) > 1.5)) {
            m.x = m.homeX; m.y = m.homeY; m.z = m.homeZ;
            m.vx = m.vy = m.vz = 0;
        } else if (d > 12 && !m.working) m.yaw = (float) Math.atan2(dx, dz);
        thank(h, dt);
        if (!m.sleeping && h.taskT < 0 && outing(h, m, dt)) return;
        if (h.helper && !m.sleeping) help(h, m, dt);
        else {
            m.working = false;
            h.taskT = -1;
        }
    }

    /** Agradece um comodo novo de cada vez. */
    private void thank(Home h, float dt) {
        int fresh = h.rooms & ~h.thanked;
        if (fresh == 0) return;
        h.gift += dt;
        if (h.gift < 8 || !near(h, 20)) return;
        h.gift = 0;
        int k = Integer.numberOfTrailingZeros(fresh);
        h.thanked |= 1 << k;
        int[] t = THANKS[k];
        if (!g.creative) g.spawnDrop(t[0], t[1], 0, h.mob.x, h.mob.y + 1.4, h.mob.z);
        g.sayAll(h.name + " adorou: " + ROOM[k] + "!" + (g.creative ? "" : " Deixou " + t[1] + " " + Items.name(t[0])));
        g.sfx(Audio.PICKUP);
        save();
    }

    // ---------------------------------------------------------------- ajudante da roca
    String toggleHelper(Mob v) {
        Home h = byId(v.settler);
        if (h == null) return "Só quem mora na sua vila pode ajudar";
        h.helper = !h.helper;
        h.told = false;
        save();
        return h.helper ? h.name + " vai colher, replantar e guardar no baú mais perto de casa" : h.name + " parou de ajudar na roça";
    }

    public String toggleHelperTest(Mob v) { return toggleHelper(v); }

    private void help(Home h, Mob m, float dt) {
        if (h.taskT < 0) {
            h.work -= dt;
            if (h.work > 0) return;
            h.work = 2.5f;
            int[] t = g.farmTask(h.hx, h.hy, h.hz, chest(h));
            if (t == null) {
                m.working = false;
                return;
            }
            h.tx = t[0]; h.ty = t[1]; h.tz = t[2];
            h.taskT = 0;
        }
        m.working = true;
        m.workX = h.tx + 0.5;
        m.workZ = h.tz + 0.5;
        h.taskT += dt;
        double dx = m.workX - m.x, dz = m.workZ - m.z;
        if (dx * dx + dz * dz > 1.9 * 1.9) {
            if (h.taskT < 5) return;
            // casa fechada ou cerca no caminho: da a volta (some e aparece na roca)
            g.puff(m.x, m.y + 0.8, m.z, Tex.SMOKE, 0.6f);
            m.x = m.workX; m.y = h.ty + 0.1; m.z = m.workZ;
            m.vx = m.vy = m.vz = 0;
            g.puff(m.x, m.y + 0.8, m.z, Tex.SMOKE, 0.6f);
        }
        h.taskT = -1;
        m.working = false;
        Container c = chest(h);
        g.farmWork(h.tx, h.ty, h.tz, c, m);
        if (c == null && !h.told) {
            h.told = true;
            g.sayAll(h.name + ": preciso de um baú perto da minha casa!");
        }
    }

    private Container chest(Home h) {
        Container best = null;
        double bd = 14 * 14;
        for (Container c : g.containers.values()) {
            if (!c.chest()) continue;
            double dx = c.x - h.hx, dy = c.y - h.hy, dz = c.z - h.hz, d = dx * dx + dy * dy * 4 + dz * dz;
            if (d < bd) { bd = d; best = c; }
        }
        return best;
    }
}
