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
    }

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
        if (file == null || homes.isEmpty() && !file.exists()) return;
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
            w.write(nextId + " " + prized + "\n");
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
        if (d > 26 || m.sleeping && (d > 2 || Math.abs(m.y - h.hy) > 1.5)) {
            m.x = m.homeX; m.y = m.homeY; m.z = m.homeZ;
            m.vx = m.vy = m.vz = 0;
        } else if (d > 12 && !m.working) m.yaw = (float) Math.atan2(dx, dz);
        thank(h, dt);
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
