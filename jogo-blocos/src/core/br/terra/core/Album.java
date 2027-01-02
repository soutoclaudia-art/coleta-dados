package br.terra.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;

/** 4.2: livro da aventura: colecoes com premio por pagina, desafios do dia e adesivos. Vale para os dois jogadores. */
public final class Album {
    public static final int TODAY = 0, ANIMALS = 1, SEA = 2, ORES = 3, PLACES = 4, STICKERS = 5, TOWN = 6, PHOTOS = 7;
    public static final String[] PAGE = {"Hoje", "Animais", "Mar", "Minérios", "Lugares", "Adesivos", "Vila", "Fotos"};

    /** Paginas de colecao: {tipo ou item, desenho}. */
    private static final int[][][] KEY = {null,
            {{Mob.CAPY, Tex.CAPY_FACE}, {Mob.CHICKEN, Tex.CHICKEN_FACE}, {Mob.COW, Tex.COW_FACE}, {Mob.PIG, Tex.PIG_FACE}, {Mob.SHEEP, Tex.SHEEP_FACE},
                    {Mob.HORSE, Tex.HORSE_FACE}, {Mob.DONKEY, Tex.DONKEY_FACE}, {Mob.DOG, Tex.DOG_FACE}, {Mob.CAT, Tex.CAT_FACE}, {Mob.FOX, Tex.FOX_FACE},
                    {Mob.WOLF, Tex.WOLF_FACE}, {Mob.RABBIT, Tex.RABBIT_FACE}, {Mob.GOAT, Tex.GOAT_FACE}, {Mob.LLAMA, Tex.LLAMA_FACE}, {Mob.CAMEL, Tex.CAMEL_FACE},
                    {Mob.PANDA, Tex.PANDA_FACE}, {Mob.POLAR, Tex.POLAR_FACE}, {Mob.PARROT, Tex.PARROT_FACE}, {Mob.BEE, Tex.BEE_FACE}, {Mob.BAT, Tex.BAT_FACE},
                    {Mob.FROG, Tex.FROG_FACE}, {Mob.TURTLE, Tex.TURTLE_FACE}, {Mob.ARMADILLO, Tex.ARMA_FACE}, {Mob.GIRAFFE, Tex.GIRAFFE_FACE},
                    {Mob.ELEPHANT, Tex.ELEPHANT_FACE}, {Mob.SHROOMLING, Tex.SHROOM_FACE}},
            {{Mob.FISH, Tex.I_FISH_RAW}, {Items.SALMON_RAW, Tex.I_SALMON_RAW}, {Items.PUFFERFISH, Tex.I_PUFFER}, {Mob.SQUID, Tex.SQUID_FACE},
                    {Mob.DOLPHIN, Tex.DOLPHIN_FACE}, {Mob.RAY, Tex.RAY_FACE}, {Mob.JELLY, Tex.JELLY}, {Mob.CRAB, Tex.CRAB_FACE}, {Mob.BIGFISH, Tex.BIG0}, {Mob.WHALE, Tex.WHALE_FACE}},
            {{Items.COAL, Tex.I_COAL}, {Items.RAW_COPPER, Tex.I_RAW_COPPER}, {Items.RAW_IRON, Tex.I_RAW_IRON}, {Items.RAW_GOLD, Tex.I_RAW_GOLD},
                    {Items.DIAMOND, Tex.I_DIAMOND}, {Items.EMERALD, Tex.I_EMERALD}, {Items.EMBER_CRYSTAL, Tex.I_EMBER}, {Items.CLAY_BALL, Tex.I_CLAY_BALL}},
            {{0, Tex.GRASS_TOP}, {1, Tex.SAND}, {2, Tex.SNOW}, {3, Tex.LEAVES}, {4, Tex.I_EMBER}, {5, Tex.LOG_SIDE}, {6, Tex.DIRT}, {7, Tex.I_MUSHROOM},
                    {10, Tex.COBBLE}, {11, Tex.ALTAR_SIDE}, {12, Tex.SNOW}, {13, Tex.PLANKS}, {14, Tex.VILLAGER_FACE}, {15, Tex.WIND_CRYSTAL}, {16, Tex.ALTAR_TOP}, {17, Tex.CORAL0}, {18, Tex.TWIN_LAMP}},
            {{0, Tex.CAPY_FACE}, {0, Tex.I_FISH_RAW}, {0, Tex.I_DIAMOND}, {0, Tex.HEART_FULL}, {0, Tex.I_APPLE}, {0, Tex.DOG_FACE}, {0, Tex.SNOW_FACE}, {0, Tex.I_BOAT},
                    {0, Tex.I_ITEMS42}, {0, Tex.I_ITEMS42 + 1}, {0, Tex.PUMPKIN_LIT}, {0, Tex.PANDA_FACE}, {0, Tex.GIFT_SIDE}, {0, Tex.CAKE_SIDE}, {0, Tex.FLAME},
                    {0, Tex.WIND_CORE}, {0, Tex.PARROT_FACE}, {0, Tex.I_GOLDEN_APPLE}}};
    private static final String[][] NAME = {null,
            {"Capivara", "Galinha", "Vaca", "Porco", "Ovelha", "Cavalo", "Burro", "Cachorro", "Gato", "Raposa", "Lobo", "Coelho", "Cabra", "Lhama", "Camelo",
                    "Panda", "Urso polar", "Papagaio", "Abelha", "Morcego", "Sapo", "Tartaruga", "Tatu", "Girafa", "Elefante", "Cogumelinho"},
            {"Peixe", "Salmão", "Baiacu", "Lula", "Golfinho", "Arraia", "Água-viva", "Caranguejo", "Peixão", "Baleia"},
            {"Carvão", "Cobre", "Ferro", "Ouro", "Diamante", "Esmeralda", "Brasa", "Argila"},
            {"Campos", "Deserto", "Neve", "Pântano", "Abismo", "Bétulas", "Savana", "Cogumelos", "Ruína", "Templo", "Iglu", "Naufrágio", "Vila antiga", "Torre dos Ventos",
                    "Altar das Dunas", "Gruta do mar", "Templo Gêmeo"},
            {"Capivara feliz", "Pescador", "Brilhante", "Coração", "Maçã do dia", "Fiel amigo", "Friozinho", "Marujo", "Nas nuvens", "Piloto", "Noite", "Panda", "Surpresa",
                    "Parabéns", "Fogueira", "Ventania", "Tagarela", "Campeão"}};
    private static final int[][] PRIZE = {null, {Items.DIAMOND, 6}, {Items.GOLDEN_APPLE, 3}, {Items.DIAMOND, 4}, {Items.EMERALD, 20}, {Items.DIAMOND, 8}};

    // ---- desafios: {assunto, quantidade, 1 = tambem no Criativo}
    public static final int FISH = 0, HARVEST = 1, ORE = 2, LOG = 3, CRAFT = 4, KILL = 5, PLACE = 6, WALK = 7, PET = 8, NEW = 9, EAT = 10, PLANT = 11, PHOTO = 12, PAINT = 13;
    private static final int[][] TASK = {{FISH, 2, 0}, {HARVEST, 8, 0}, {ORE, 10, 0}, {LOG, 12, 0}, {CRAFT, 5, 0}, {KILL, 4, 0}, {PLACE, 40, 1}, {WALK, 400, 1},
            {PET, 1, 1}, {NEW, 1, 1}, {EAT, 3, 0}, {PLANT, 6, 1}, {PHOTO, 1, 1}, {PAINT, 1, 1}};
    private static final String[] TEXT = {"Pesque 2 peixes", "Colha 8 plantas maduras", "Quebre 10 minérios", "Corte 12 troncos", "Crie 5 coisas", "Vença 4 monstros",
            "Coloque 40 blocos", "Ande 400 blocos", "Faça carinho num bicho", "Descubra algo novo para o livro", "Coma 3 vezes", "Plante 6 sementes ou mudas",
            "Tire uma foto", "Pinte um quadro"};

    private final Game g;
    private final File file;
    private final long[] found = new long[6];
    private int prized;
    /** Desafios de hoje (indices de TASK), quanto ja foi feito e o dia deles. */
    public final int[] today = {-1, -1, -1}, done = new int[3];
    private int taskDay;
    /** Festas cujo kit ja foi entregue neste mundo. */
    int partyKits;
    private float timer;
    private final double[] lastX = new double[2], lastZ = new double[2], walked = new double[2];
    private boolean dirty;

    Album(Game g, File dir) {
        this.g = g;
        file = dir == null ? null : new File(dir, "livro.txt");
        if (file == null || !file.exists()) return;
        BufferedReader r = null;
        try {
            r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String[] v = r.readLine().trim().split(" ");
            for (int i = 0; i < found.length; i++) found[i] = Long.parseLong(v[i]);
            prized = Integer.parseInt(v[6]);
            partyKits = Integer.parseInt(v[7]);
            v = r.readLine().trim().split(" ");
            taskDay = Integer.parseInt(v[0]);
            for (int i = 0; i < 3; i++) {
                int t = Integer.parseInt(v[1 + i]);
                today[i] = t < TASK.length ? t : -1;
                done[i] = Integer.parseInt(v[4 + i]);
            }
        } catch (IOException e) {
            // livro ilegivel: recomeca as paginas que faltaram
        } catch (RuntimeException e) {
            // idem
        } finally {
            if (r != null) try { r.close(); } catch (IOException ignored) { }
        }
    }

    void save() {
        if (file == null || !dirty) return;
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
            for (long f : found) w.write(f + " ");
            w.write(prized + " " + partyKits + "\n" + taskDay + " " + today[0] + " " + today[1] + " " + today[2] + " " + done[0] + " " + done[1] + " " + done[2] + "\n");
            dirty = false;
        } catch (IOException e) {
            // sem espaco: continua na memoria
        } finally {
            if (w != null) try { w.close(); } catch (IOException ignored) { }
        }
    }

    void touch() { dirty = true; }

    // ---------------------------------------------------------------- consulta (interface)
    public static int size(int page) { return KEY[page] == null ? 0 : KEY[page].length; }

    public boolean has(int page, int i) { return (found[page] & 1L << i) != 0; }

    public int count(int page) { return Long.bitCount(found[page]); }

    public static int icon(int page, int i) { return KEY[page][i][1]; }

    public static String name(int page, int i) { return NAME[page][i]; }

    static String mobName(Mob m) {
        int a = find(ANIMALS, m.type);
        return a >= 0 ? NAME[ANIMALS][a] : "O bichinho";
    }

    public static String prize(int page) { return Items.name(PRIZE[page][0]) + " x" + PRIZE[page][1]; }

    public static String taskText(int t) { return t < 0 ? "" : TEXT[t]; }

    public static int need(int t) { return t < 0 ? 1 : TASK[t][1]; }

    // ---------------------------------------------------------------- descobertas
    void discover(int page, int i) {
        if (has(page, i)) return;
        found[page] |= 1L << i;
        dirty = true;
        if (page != STICKERS) {
            g.say("Livro: " + NAME[page][i] + " (" + count(page) + "/" + size(page) + ")");
            g.sfx(Audio.PICKUP);
            event(NEW, 1);
        }
        if (count(page) == size(page) && (prized & 1 << page) == 0) {
            prized |= 1 << page;
            if (!g.creative) g.giveAll(PRIZE[page][0], PRIZE[page][1]);
            g.sayAll("Página " + PAGE[page] + " completa!" + (g.creative ? "" : " Prêmio: " + prize(page)));
            g.sfx(Audio.ACHIEVE);
            g.unlock(Game.ACH_BOOK);
        }
    }

    private static int find(int page, int key) {
        for (int i = 0; i < KEY[page].length; i++) if (KEY[page][i][0] == key) return i;
        return -1;
    }

    private void rollDay() {
        int d = g.day();
        if (taskDay == d) return;
        taskDay = d;
        dirty = true;
        for (int i = 0; i < 3; i++) {
            done[i] = 0;
            for (int k = 0; k < 60; k++) {
                int t = (int) (Noise.hash2(g.seed ^ 0xDE5AF10L, d * 131 + i, k) * TASK.length) % TASK.length;
                if (g.creative && TASK[t][2] == 0 || TASK[t][0] == KILL && g.difficulty == 0) continue;
                if (TASK[t][0] == PHOTO && g.players > 1) continue; // o modo foto e de um jogador
                if (i > 0 && t == today[0] || i > 1 && t == today[1]) continue;
                today[i] = t;
                break;
            }
        }
    }

    /** Algo aconteceu: avanca os desafios do dia. */
    public void event(int kind, int n) {
        for (int i = 0; i < 3; i++) {
            int t = today[i];
            if (t < 0 || TASK[t][0] != kind || done[i] >= TASK[t][1]) continue;
            done[i] = Math.min(TASK[t][1], done[i] + n);
            dirty = true;
            if (done[i] < TASK[t][1]) continue;
            int s = sticker();
            if (!g.creative) {
                g.giveOrDrop(Items.EMERALD, 2);
                g.addXp(10);
            }
            g.sayAll("Desafio cumprido: " + TEXT[t] + "!" + (s >= 0 ? " Adesivo: " + NAME[STICKERS][s] : ""));
            g.sfx(Audio.CHECKPOINT);
            if (s >= 0) discover(STICKERS, s);
        }
    }

    private int sticker() {
        int n = size(STICKERS), start = (int) (Noise.hash2(g.seed, taskDay, count(STICKERS)) * n);
        for (int k = 0; k < n; k++) if (!has(STICKERS, (start + k) % n)) return (start + k) % n;
        return -1;
    }

    /** Para cada jogador, uma vez por quadro (dt so no primeiro). */
    void tick(float dt, boolean first) {
        if (first) timer += dt;
        int c = g.cur;
        double dx = g.p.x - lastX[c], dz = g.p.z - lastZ[c], d = Math.sqrt(dx * dx + dz * dz);
        lastX[c] = g.p.x;
        lastZ[c] = g.p.z;
        if (d < 3) walked[c] += d;
        if (walked[c] >= 1) {
            int n = (int) walked[c];
            walked[c] -= n;
            event(WALK, n);
        }
        if (timer < 0.5f) return;
        if (c == g.players - 1) timer = 0;
        rollDay();
        double lx = g.lookX(), ly = g.lookY(), lz = g.lookZ(), ey = g.eyeY();
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            double mx = m.x - g.p.x, my = m.y + m.h * 0.5 - ey, mz = m.z - g.p.z, q = Math.sqrt(mx * mx + my * my + mz * mz);
            if (q > (m.type == Mob.WHALE ? 18 : 9) || q > 1.5 && (mx * lx + my * ly + mz * lz) / q < 0.85) continue;
            int a = find(ANIMALS, m.type), s = find(SEA, m.type);
            if (a >= 0) discover(ANIMALS, a);
            else if (s >= 0) discover(SEA, s);
        }
        if (!g.creative)
            for (int i = 0; i < Inventory.MAIN; i++) {
                int id = g.inv.id[i];
                if (id < Items.STICK) continue;
                int o = find(ORES, id == Items.COPPER_BAR ? Items.RAW_COPPER : id == Items.IRON_BAR ? Items.RAW_IRON : id == Items.GOLD_BAR ? Items.RAW_GOLD : id);
                if (o >= 0) discover(ORES, o);
                if (id == Items.SALMON_RAW || id == Items.PUFFERFISH) discover(SEA, find(SEA, id));
            }
        else if (g.hasHit) { // no Criativo basta olhar o minerio de perto
            int[] ore = {Blocks.COAL_ORE, Blocks.COPPER_ORE, Blocks.IRON_ORE, Blocks.GOLD_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE, Blocks.EMBER_ORE, Blocks.CLAY};
            for (int i = 0; i < ore.length; i++) if (g.hit.block == ore[i]) discover(ORES, i);
        }
        int bio = g.biomeHere();
        discover(PLACES, find(PLACES, bio));
        if (bio == WorldGen.ABYSS) return;
        WorldGen w = g.world.gen;
        int cx = (int) Math.floor(g.p.x) >> 4, cz = (int) Math.floor(g.p.z) >> 4;
        if (w.hasRuin(cx, cz)) discover(PLACES, 8);
        if (w.hasTemple(cx, cz)) discover(PLACES, 9);
        if (w.hasIgloo(cx, cz)) discover(PLACES, 10);
        if (w.hasWreck(cx, cz)) discover(PLACES, 11);
        if (w.hasHouse(cx, cz)) discover(PLACES, 12);
        if (w.hasTower(cx, cz)) discover(PLACES, 13);
        if (w.hasAltar(cx, cz)) discover(PLACES, 14);
        if (w.hasTwin(cx, cz)) discover(PLACES, 16);
        if (w.hasGrotto(cx, cz) && g.p.y < 34) discover(PLACES, 15);
    }
}
