package br.terra.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;

/** Estado e regras de uma partida (Criativo, Sobrevivencia ou Parkour). */
public final class Game {
    public static final float DAY_LENGTH = 600f; // segundos por ciclo dia+noite
    public static final float EYE = 1.62f;
    public static final int CREATIVE = 0, SURVIVAL = 1, PARKOUR = 2;
    public static final int UI_NONE = 0, UI_TABLE = 1, UI_CHEST = 2, UI_FURNACE = 3, UI_TRADE = 4, UI_ENCHANT = 5, UI_SIGN = 6, UI_BREW = 7, UI_ANVIL = 8, UI_CARE = 9, UI_PAINT = 10, UI_FAIR = 11, UI_JAM = 12, UI_POT = 13;

    /** Morador com quem o jogador esta negociando. */
    public Mob tradeMob;
    /** Placa sendo escrita. */
    public int signX, signY, signZ;
    /** Texto das placas, pela posicao. */
    public final HashMap<Long, String> signs = new HashMap<Long, String>();
    /** Conquistas desbloqueadas (bits). */
    public int achievements;
    /** Dia atual ja anunciado. */
    private int announcedDay;
    public static final long PARKOUR_SEED = 20261215L;

    public final int mode;
    public final boolean creative, parkour;
    public final World world;
    public Entity p;
    public Inventory inv;
    public final ArrayList<Mob> mobs = new ArrayList<Mob>();
    /** Criaturas mortas tombando (so animacao; ja deram os itens). */
    public final ArrayList<Mob> dyingMobs = new ArrayList<Mob>();
    public final ArrayList<Drop> drops = new ArrayList<Drop>();
    public final ArrayList<Arrow> arrows = new ArrayList<Arrow>();
    /** Pedacinhos de bloco e fumaca (so visual). */
    public final ArrayList<Particle> particles = new ArrayList<Particle>();
    /** Liga/desliga as particulas (opcao de graficos). */
    public static boolean particlesOn = true;

    public static final class Particle {
        public double x, y, z;
        public float vx, vy, vz, life, size;
        public int tile;
        public float su, sv;
        public boolean smoke;
        /** 3.6: 1 folha caindo, 2 vaga-lume, 3 bolha de ar. */
        public int kind;
        public float phase;
    }
    /** 3.6: pegadas na areia e na neve: x, y, z, direcao, idade. */
    public final java.util.ArrayList<double[]> prints = new java.util.ArrayList<double[]>();
    public final HashMap<Long, Container> containers = new HashMap<Long, Container>();
    private final HashSet<Long> crops = new HashSet<Long>();
    private final File dir;
    final Random rnd = new Random();
    public final long seed;

    public float pitch;
    public boolean flying;
    /** Camera atras do personagem (por jogador). */
    public boolean thirdPerson;
    public int selected;
    public double time = 60; // comeca de manha
    /** Clima: tempo ate a proxima troca, chovendo agora e intensidade visual (0..1). */
    public float weatherTime = 1500, rainLevel;
    /** 4.6: 0 pouca chuva (padrao), 1 mais chuva, 2 nunca. */
    public static int rainOpt;
    public boolean raining;
    public int food = 20;
    public boolean dead;
    public double spawnX, spawnY, spawnZ;

    // alvo
    public World.Hit hit;
    public boolean hasHit;
    public Mob targetMob;
    public float breakProgress;
    /** Golpes ja dados no bloco mirado; tempo ate o proximo golpe; tempo desde o ultimo golpe (animacao). */
    public int hitsDone;
    public float hitCd, swingT = 1, deathTime;
    private boolean primaryWas;
    private int bx = Integer.MIN_VALUE, by, bz;
    private float actionCd, attackCd, bowCd;

    // interface de blocos (bancada, bau, fornalha)
    public int openUi;
    public Container openContainer;
    public boolean nearTable;
    private float tableScan;

    // dormir
    public float sleepFade;
    private boolean sleeping;

    // parkour
    public int cpIndex, cpTotal;
    public float runTime, bestTime;
    public boolean finished, running;

    // efeitos
    public float hurtFlash, invuln;
    public String message = "";
    public float messageTime;
    public float selectedNameTime = 2f;
    private float foodTimer, regenTimer, starveTimer, spawnTimer, saveTimer, cropTimer;
    private double fallStartY;
    private boolean wasOnGround = true;
    private double kx, kz;

    // sons pendentes (lidos pela interface e enviados ao sintetizador)
    public final int[] sfx = new int[24];
    public int sfxN;
    private double stepDist;
    private float swimTimer;
    private boolean wasInWater;

    // ---------------------------------------------------------------- jogadores (tela dividida)
    /** Estado proprio de cada jogador. O Game trabalha sempre com o jogador "ligado" (bind). */
    public static final class PState {
        public final Entity e = new Entity();
        public final Inventory inv = new Inventory();
        public final World.Hit hit = new World.Hit();
        int selected, food, bx, by, bz, openUi, cpIndex;
        float pitch, breakProgress, actionCd, attackCd, bowCd, tableScan, sleepFade, runTime, hurtFlash, invuln, messageTime, selectedNameTime, foodTimer, regenTimer, starveTimer, swimTimer;
        double spawnX, spawnY, spawnZ, fallStartY, kx, kz, stepDist;
        boolean thirdPerson, primaryWas;
        int hitsDone;
        float hitCd, swingT = 1, deathTime, eatTime;
        int eatItem, eatSlot;
        boolean flying, dead, hasHit, nearTable, sleeping, finished, running, wasOnGround, wasInWater;
        Mob targetMob;
        Container openContainer;
        String message = "";

        PState() {
            food = 20;
            bx = Integer.MIN_VALUE;
            selectedNameTime = 2f;
            wasOnGround = true;
        }
    }

    public final PState[] ps = {new PState(), new PState()};
    /** Dano entre jogadores (como no jogo de referencia, ligado por padrao). */
    public boolean pvp = true;
    /** Golpe recebido do outro jogador, aplicado quando o jogador atingido roda o seu quadro. */
    private final float[] pendingHit = new float[2];
    private final double[] pendingKx = new double[2], pendingKz = new double[2];
    /** O jogador atual esta mirando no outro jogador. */
    public boolean targetPlayer;
    /** Quantos jogadores estao no jogo agora (1 ou 2). */
    public int players = 1;
    /** Jogador ligado agora. */
    public int cur;
    /** O jogador 2 ja entrou neste mundo (tem estado salvo). */
    public boolean p2Known;
    /** Parkour em dupla: quem chegou primeiro (-1 = ninguem). */
    public int winner = -1;

    private void store(PState t) {
        t.selected = selected;
        t.food = food;
        t.bx = bx;
        t.by = by;
        t.bz = bz;
        t.openUi = openUi;
        t.cpIndex = cpIndex;
        t.pitch = pitch;
        t.breakProgress = breakProgress;
        t.hitsDone = hitsDone;
        t.hitCd = hitCd;
        t.swingT = swingT;
        t.deathTime = deathTime;
        t.eatTime = eatTime;
        t.eatItem = eatItem;
        t.eatSlot = eatSlot;
        t.primaryWas = primaryWas;
        t.actionCd = actionCd;
        t.attackCd = attackCd;
        t.bowCd = bowCd;
        t.tableScan = tableScan;
        t.sleepFade = sleepFade;
        t.runTime = runTime;
        t.hurtFlash = hurtFlash;
        t.invuln = invuln;
        t.messageTime = messageTime;
        t.selectedNameTime = selectedNameTime;
        t.foodTimer = foodTimer;
        t.regenTimer = regenTimer;
        t.starveTimer = starveTimer;
        t.swimTimer = swimTimer;
        t.spawnX = spawnX;
        t.spawnY = spawnY;
        t.spawnZ = spawnZ;
        t.fallStartY = fallStartY;
        t.kx = kx;
        t.kz = kz;
        t.stepDist = stepDist;
        t.flying = flying;
        t.thirdPerson = thirdPerson;
        t.dead = dead;
        t.hasHit = hasHit;
        t.nearTable = nearTable;
        t.sleeping = sleeping;
        t.finished = finished;
        t.running = running;
        t.wasOnGround = wasOnGround;
        t.wasInWater = wasInWater;
        t.targetMob = targetMob;
        t.openContainer = openContainer;
        t.message = message;
    }

    private void load(PState t) {
        p = t.e;
        inv = t.inv;
        hit = t.hit;
        selected = t.selected;
        food = t.food;
        bx = t.bx;
        by = t.by;
        bz = t.bz;
        openUi = t.openUi;
        cpIndex = t.cpIndex;
        pitch = t.pitch;
        breakProgress = t.breakProgress;
        hitsDone = t.hitsDone;
        hitCd = t.hitCd;
        deathTime = t.deathTime;
        eatTime = t.eatTime;
        eatItem = t.eatItem;
        eatSlot = t.eatSlot;
        swingT = t.swingT;
        primaryWas = t.primaryWas;
        actionCd = t.actionCd;
        attackCd = t.attackCd;
        bowCd = t.bowCd;
        tableScan = t.tableScan;
        sleepFade = t.sleepFade;
        runTime = t.runTime;
        hurtFlash = t.hurtFlash;
        invuln = t.invuln;
        messageTime = t.messageTime;
        selectedNameTime = t.selectedNameTime;
        foodTimer = t.foodTimer;
        regenTimer = t.regenTimer;
        starveTimer = t.starveTimer;
        swimTimer = t.swimTimer;
        spawnX = t.spawnX;
        spawnY = t.spawnY;
        spawnZ = t.spawnZ;
        fallStartY = t.fallStartY;
        kx = t.kx;
        kz = t.kz;
        stepDist = t.stepDist;
        flying = t.flying;
        thirdPerson = t.thirdPerson;
        dead = t.dead;
        hasHit = t.hasHit;
        nearTable = t.nearTable;
        sleeping = t.sleeping;
        finished = t.finished;
        running = t.running;
        wasOnGround = t.wasOnGround;
        wasInWater = t.wasInWater;
        targetMob = t.targetMob;
        openContainer = t.openContainer;
        message = t.message;
    }

    /** Liga o jogador i: os campos do Game passam a ser os dele. */
    public void bind(int i) {
        if (i == cur) return;
        store(ps[cur]);
        load(ps[i]);
        cur = i;
    }

    public Entity playerEntity(int i) { return ps[i].e; }

    /** Direcao da cabeceira da cama para cada lado (0 = +z, 1 = +x, 2 = -z, 3 = -x). */
    public static final int[] BED_DX = {0, 1, 0, -1}, BED_DZ = {1, 0, -1, 0};

    public float playerDeathTime(int i) { return i == cur ? deathTime : ps[i].deathTime; }

    public Container playerContainer(int i) { return i == cur ? openContainer : ps[i].openContainer; }

    public boolean playerDead(int i) {
        return i == cur ? dead : ps[i].dead;
    }

    /** Morto ou caido esperando ajuda. */
    public boolean playerOut(int i) { return playerDead(i) || ps[i].e.downT > 0; }

    private boolean playerSleeping(int i) {
        return i == cur ? sleeping : ps[i].sleeping;
    }

    /** Jogador vivo mais perto do ponto (para criaturas e itens). */
    private int nearestPlayer(double x, double y, double z) {
        int best = 0;
        double bd = Double.MAX_VALUE;
        boolean anyAlive = false;
        for (int i = 0; i < players; i++) if (!playerOut(i)) anyAlive = true;
        for (int i = 0; i < players; i++) {
            if (anyAlive && playerOut(i)) continue;
            Entity e = ps[i].e;
            double d = (e.x - x) * (e.x - x) + (e.y - y) * (e.y - y) + (e.z - z) * (e.z - z);
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }

    /** Entra o jogador 2: volta de onde parou, ou aparece ao lado do jogador 1. */
    public void addPlayer() {
        if (players >= 2) return;
        bind(0);
        Entity a = p;
        double ax = a.x, ay = a.y, az = a.z, sx = spawnX, sy = spawnY, sz = spawnZ;
        float yaw = a.yaw;
        players = 2;
        bind(1);
        if (!p2Known) {
            p2Known = true;
            if (parkour) {
                spawnX = 0.5;
                spawnY = Parkour.START_Y + 1;
                spawnZ = 0.5;
                p.yaw = (float) Math.PI;
                p.x = spawnX;
                p.y = spawnY;
                p.z = spawnZ;
            } else {
                spawnX = sx;
                spawnY = sy;
                spawnZ = sz;
                p.x = ax;
                p.y = ay;
                p.z = az;
                p.yaw = yaw;
                double[][] tryOff = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0, 0}};
                for (int k = 0; k < tryOff.length; k++)
                    if (p.boxFree(world, ax + tryOff[k][0], ay, az + tryOff[k][1])) {
                        p.x = ax + tryOff[k][0];
                        p.z = az + tryOff[k][1];
                        break;
                    }
            }
            p.health = 20;
            food = 20;
            if (creative) {
                int[] start = {Blocks.GRASS, Blocks.STONE_BRICK, Blocks.PLANKS, Blocks.GLASS, Blocks.TORCH,
                        Blocks.DOOR, Blocks.STAIRS_WOOD, Blocks.LAMP, Blocks.BLUE};
                for (int i = 0; i < 9; i++) {
                    inv.id[i] = start[i];
                    inv.count[i] = Items.maxStack(start[i]);
                }
            }
        }
        p.vx = p.vy = p.vz = 0;
        fallStartY = p.y;
        if (!world.loaded((int) Math.floor(p.x), (int) Math.floor(p.z))) {
            // ficou longe demais do jogador 1: volta para perto dele
            p.x = ax;
            p.y = ay;
            p.z = az;
        }
        selectedNameTime = 2f;
        say("Jogador 2 entrou!");
        bind(0);
        say("Jogador 2 entrou!");
    }

    /** Sai o jogador 2 (o estado dele fica guardado no mundo). */
    public void removePlayer() {
        if (players < 2) return;
        mini.stop();
        trials.stop();
        bind(1);
        closeUi();
        bind(0);
        players = 1;
        say("Jogador 2 saiu");
    }

    private float echoK;
    private int echoScan;

    /** Quanto eco tem o lugar: fundo, coberto de pedra (cavernas). Recalcula a cada poucos quadros. */
    /** 3.7: o arquivo do mundo existe mas nao abriu inteiro (a interface tenta a copia de seguranca). */
    public boolean damaged;

    public float caveEcho() {
        if (++echoScan % 10 != 0) return echoK;
        int x = (int) Math.floor(p.x), z = (int) Math.floor(p.z), y = (int) Math.floor(eyeY());
        float k = 0;
        if (!inAbyss() && y < 48) {
            int covered = 0;
            for (int d = 1; d <= 14; d++) {
                int b = world.get(x, y + d, z);
                if (Blocks.OPAQUE[b] && b != Blocks.LEAVES) covered++;
            }
            if (covered >= 3) k = Math.min(1f, 0.5f + (48 - y) / 60f);
        }
        echoK = k;
        return k;
    }

    public void sfx(int id) {
        if (sfxN < sfx.length) sfx[sfxN++] = id;
    }

    public Game(File dir, boolean creative, boolean fresh) { this(dir, creative ? CREATIVE : SURVIVAL, fresh); }

    public Game(File dir, int mode, boolean fresh) {
        p = ps[0].e;
        inv = ps[0].inv;
        hit = ps[0].hit;
        this.dir = dir;
        this.mode = mode;
        this.creative = mode == CREATIVE;
        this.parkour = mode == PARKOUR;
        if (dir != null) {
            if (fresh) deleteRec(dir);
            dir.mkdirs();
        }
        File f = dir == null ? null : new File(dir, "mundo.dat");
        long s = 0;
        boolean loaded = false;
        if (f != null && f.exists()) {
            try {
                s = readHeaderSeed(f);
                loaded = true;
            } catch (IOException e) {
                loaded = false;
                damaged = true;
            }
        }
        if (!loaded) {
            String fixed = System.getProperty("terra.seed"); // so nos testes automatizados
            s = parkour ? PARKOUR_SEED : (fixed != null ? Long.parseLong(fixed) : new Random().nextLong() & 0xFFFFFFFFFFFFL);
        }
        seed = s;
        world = new World(seed, parkour ? null : dir, parkour);
        extra = new Extras(parkour ? null : dir, "extras44.txt");
        if (!parkour) {
            String[] old = loaded && extra.fresh ? new File(dir, "chunks").list() : null;
            extra.put("semvulcao", world.gen.keepOff(extra.get("semvulcao"), old));
            boolean before = loaded && extra.num("versao") < 45;
            extra.put("semilhas", world.gen.keepSkyOff(extra.get("semilhas"), before ? new File(dir, "chunks").list() : null));
            extra.put("versao", 45);
        }
        if (dir != null && !parkour && !fresh) {
            java.util.ArrayList<File> fb = new java.util.ArrayList<File>();
            String nw = Saves.newest(dir);
            for (int pass = 0; pass < 2; pass++)
                for (int i = 0; i < 2; i++) {
                    String k = Saves.COPIES[i];
                    long[] h = Saves.header(Saves.copy(dir, k));
                    if (h != null && h[0] == seed && k.equals(nw) == (pass == 0)) fb.add(new File(Saves.copy(dir, k), "chunks"));
                }
            world.fallback = fb.toArray(new File[0]);
        }
        if (loaded) {
            try {
                load(f);
                loadEntities();
                loadMarks();
                story = new Story(this, dir);
            } catch (IOException e) {
                loaded = false;
                damaged = true;
            }
        }
        if (story == null) story = new Story(this, dir);
        album = new Album(this, parkour ? null : dir);
        village = new Village(this, parkour ? null : dir);
        records = new Records(this);
        skills.load();
        park.load();
        fair.load();
        shop.load();
        jam.load();
        kitchen.known = extra.num("pratos");
        loadCanvases();
        loadClip();
        if (parkour) {
            cpTotal = world.gen.parkour.checkpoints.size();
            readBest();
        }
        if (!loaded) {
            if (parkour) {
                spawnX = 0.5;
                spawnY = Parkour.START_Y + 1;
                spawnZ = 0.5;
                p.yaw = (float) Math.PI; // olhando para +Z
            } else {
                int[] sp = world.gen.findSpawn();
                spawnX = sp[0] + 0.5;
                spawnY = sp[1];
                spawnZ = sp[2] + 0.5;
            }
            p.x = spawnX;
            p.y = spawnY;
            p.z = spawnZ;
            if (creative) {
                int[] start = {Blocks.GRASS, Blocks.STONE_BRICK, Blocks.PLANKS, Blocks.GLASS, Blocks.TORCH,
                        Blocks.DOOR, Blocks.STAIRS_WOOD, Blocks.LAMP, Blocks.RED};
                for (int i = 0; i < 9; i++) {
                    inv.id[i] = start[i];
                    inv.count[i] = Items.maxStack(start[i]);
                }
            }
        }
        if (parkour) {
            time = DAY_LENGTH * 0.25;
            flying = false;
        }
        fallStartY = p.y;
    }

    // ---------------------------------------------------------------- consultas
    public int selectedItem() { return inv.id[selected]; }

    public double eyeY() { return p.y + EYE - (p.sneaking ? 0.2 : 0); }

    public double lookX() { return -Math.sin(p.yaw) * Math.cos(pitch); }

    public double lookY() { return Math.sin(pitch); }

    public double lookZ() { return -Math.cos(p.yaw) * Math.cos(pitch); }

    /** 1 = dia pleno, ~0.25 = noite. */
    public float daylight() {
        if (parkour) return 1f;
        if (inAbyss()) return 0.42f;
        float t = (float) (time % DAY_LENGTH) / DAY_LENGTH; // 0..1
        // dia: 0.0..0.62, por do sol 0.62..0.68, noite 0.68..0.94, amanhecer 0.94..1
        if (t < 0.62f) return 1f;
        if (t < 0.68f) return 1f - (t - 0.62f) / 0.06f * 0.75f;
        if (t < 0.94f) return 0.25f;
        return 0.25f + (t - 0.94f) / 0.06f * 0.75f;
    }

    public boolean isNight() { return daylight() < 0.5f; }

    /** Intensidade do por/nascer do sol (0..1): pico em t=0.645 e t=0.97. */
    public float sunsetGlow() {
        if (parkour) return 0f;
        float t = (float) (time % DAY_LENGTH) / DAY_LENGTH;
        float a = 1f - Math.abs(t - 0.645f) / 0.06f;
        float d = Math.abs(t - 0.97f);
        d = Math.min(d, 1f - d);
        float b = 1f - d / 0.06f;
        float gl = Math.max(0f, Math.max(a, b));
        return gl * (1f - rainLevel);
    }

    public boolean headInWater() {
        return Blocks.wet(world.get((int) Math.floor(p.x), (int) Math.floor(eyeY()), (int) Math.floor(p.z)));
    }

    public void say(String m) {
        message = m;
        messageTime = 2.5f;
    }

    /** Arremessa 1 unidade do item da mao para a frente (para um amigo pegar). */
    public boolean throwSelected() { return throwSlot(selected, false); }

    /** Joga 1 item (ou a pilha toda) de qualquer espaco da mochila para a frente, para o amigo pegar. */
    public boolean throwSlot(int s, boolean all) {
        if (dead || parkour || s < 0 || s >= inv.size()) return false;
        int item = inv.id[s];
        if (item == 0) return false;
        int wear = inv.dmg[s];
        int n = all ? inv.count[s] : 1;
        if (!creative) {
            if (all) inv.clearSlot(s);
            else inv.takeOne(s);
        }
        say("Jogou " + n + " " + Items.name(item));
        double cp = Math.cos(pitch);
        double dx = -Math.sin(p.yaw) * cp, dy = Math.sin(pitch), dz = -Math.cos(p.yaw) * cp;
        Drop d = new Drop(item, n, wear, p.x + dx * 0.4, eyeY() - 0.3, p.z + dz * 0.4);
        d.vx = (float) (dx * 8);
        d.vy = (float) (dy * 6 + 2.5);
        d.vz = (float) (dz * 8);
        d.pickupDelay = 0.25f;
        d.from = cur;
        // mirando mais ou menos no amigo: o item vai direto para ele
        if (players > 1 && !playerOut(1 - cur)) {
            Entity o = ps[1 - cur].e;
            double ox = o.x - p.x, oy = o.y + 0.9 - eyeY(), oz = o.z - p.z, od = Math.sqrt(ox * ox + oy * oy + oz * oz);
            if (od < 14 && (od < 1.5 || (ox * dx + oy * dy + oz * dz) / od > 0.8)) {
                d.to = 1 - cur;
                say("Jogou " + n + " " + Items.name(item) + " para o jogador " + (2 - cur));
            }
        }
        drops.add(d);
        if (drops.size() > 160) drops.remove(0);
        sfx(Audio.PLACE);
        return true;
    }

    public void selectSlot(int s) {
        selected = ((s % 9) + 9) % 9;
        selectedNameTime = 2f;
    }

    public int armor() { return inv.armorPoints(); }

    static int keyX(long k) {
        int x = (int) (k >> 32);
        return (x & 0x2000000) != 0 ? x | ~0x3FFFFFF : x;
    }

    static int keyZ(long k) {
        int z = (int) (k >> 6 & 0x3FFFFFF);
        return (z & 0x2000000) != 0 ? z | ~0x3FFFFFF : z;
    }

    public static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 32) | ((long) (z & 0x3FFFFFF) << 6) | (y & 63);
    }

    // ---------------------------------------------------------------- atualizacao
    private final Controls[] oneCtl = new Controls[1];

    public void update(float dt, Controls c) {
        oneCtl[0] = c;
        update(dt, oneCtl);
    }

    private float flowTimer;
    private final double[] cur2 = new double[2];

    /** 3.9: a corrente empurra o corpo (jogador, criatura ou item). */
    private void drift(Entity e, float dt, double force) {
        int x = (int) Math.floor(e.x), y = (int) Math.floor(e.y + 0.2), z = (int) Math.floor(e.z);
        if (world.get(x, y, z) != Blocks.FLOW) return;
        boolean fall = world.current(x, y, z, cur2);
        double dy = fall ? -force * 0.6 * dt : 0;
        boolean ground = e.onGround, water = e.inWater, ladder = e.onLadder, hh = e.hitH;
        double vx = e.vx, vy = e.vy, vz = e.vz;
        e.move(world, cur2[0] * force * dt, dy, cur2[1] * force * dt);
        e.onGround |= ground;
        e.hitH = hh;
        e.vx = vx; e.vy = vy; e.vz = vz;
    }

    /** Um quadro do jogo: cada jogador com seus controles, depois o mundo. */
    public void update(float dt, Controls[] cs) {
        if (dt > 0.1f) dt = 0.1f;
        if (!parkour) time += dt;
        weatherTick(dt);
        tickContainers(dt);
        mechTick(dt);
        int n = Math.min(players, cs.length);
        for (int i = 0; i < n; i++) {
            bind(i);
            playerTick(dt, cs[i]);
        }
        bind(0);
        boolean active = false;
        for (int i = 0; i < n; i++) if (!playerDead(i) && !playerSleeping(i)) active = true;
        if (active && !parkour) {
            updateMobs(dt);
            updateDrops(dt);
            updateArrows(dt);
            cropTick(dt);
        }
        flowTimer += dt;
        if (flowTimer > 0.2f) {
            flowTimer = 0;
            world.flowTick(96);
        }
        updateParticles(dt);
        dyingTick(dt);
        musicTick(dt);
        bind(0);
        mini.tick(dt, null);
        trials.tick(dt);
        for (int i = 0; i < players; i++) {
            bind(i);
            if (story != null) story.tick(i == 0 ? dt : 0.5f);
            adv.tick(dt);
            twin.tick(dt);
            if (!parkour && !playerDead(i)) {
                skills.tick(dt);
                guide.tick(dt);
            }
            if (!parkour) album.tick(dt, i == 0);
        }
        bind(0);
        if (!parkour) {
            village.tick(dt);
            Party.tick(this, dt);
            lands.tick(dt);
            park.tick(dt);
            fair.tick(dt);
            shop.tick(dt);
            jam.tick(dt);
            bind(0);
        }

        saveTimer += dt;
        if (saveTimer > 120 && trials.kind != Trials.RINGS) { // no ar a corrida nao e guardada
            saveTimer = 0;
            save();
        }
    }

    private void playerTick(float dt, Controls c) {
        if (messageTime > 0) messageTime -= dt;
        if (selectedNameTime > 0) selectedNameTime -= dt;
        if (hurtFlash > 0) hurtFlash -= dt;
        if (invuln > 0) invuln -= dt;
        if (dead) deathTime += dt;
        if (pendingHit[cur] > 0) {
            float d = pendingHit[cur];
            pendingHit[cur] = 0;
            if (!dead && invuln <= 0) {
                mobDamage(d);
                kx += pendingKx[cur];
                kz += pendingKz[cur];
                p.vy = Math.max(p.vy, 4.5);
            }
        }
        if (dead) return;
        if (sleeping) {
            sleepTick(dt);
            return;
        }
        if (sleepFade > 0) sleepFade = Math.max(0, sleepFade - dt * 1.5f);
        helping[cur] = canRevive() && (c.down || c.useHold);
        if (canRevive()) c.secondaryPresses = 0; // o botao de usar levanta o amigo, nao coloca bloco
        float fk = p.gliding ? 1.5f : p.sprinting ? 1f : flying && (c.moveF > 0.5f) ? 0.5f : 0f;
        p.fovK += (fk - p.fovK) * Math.min(1, dt * 6);
        if (p.gliding) unlock(ACH_GLIDE);

        // olhar
        p.yaw -= c.lookX * 2.6f * dt;
        pitch += c.lookY * 1.9f * dt;
        p.yaw -= c.lookDX;
        pitch += c.lookDY;
        c.lookDX = c.lookDY = 0;
        if (c.aimAssist && !parkour) aimAssist(dt, c);
        if (pitch > 1.55f) pitch = 1.55f;
        if (pitch < -1.55f) pitch = -1.55f;
        if (p.yaw > Math.PI * 2) p.yaw -= Math.PI * 2;
        if (p.yaw < 0) p.yaw += Math.PI * 2;

        if (p.downT > 0) {
            downTick(dt, c);
            return;
        }
        blocking = !dead && c.useHold && (selectedItem() == Items.SHIELD || offhandGuard());
        achTick(dt);

        if (c.toggleFly) {
            c.toggleFly = false;
            if (creative) {
                flying = !flying;
                p.vy = 0;
                say(flying ? "Voo ligado" : "Voo desligado");
            }
        }
        if (!creative) flying = false;

        boolean chunkReady = world.loaded((int) Math.floor(p.x), (int) Math.floor(p.z));
        if (chunkReady) movePlayer(dt, c);
        if (chunkReady && !parkour) portalTick(dt);

        pasteAim();
        if (p.emoteT > 0) {
            p.emoteT -= dt;
            if (c.moveF * c.moveF + c.moveS * c.moveS > 0.1f && p.emote != 1) p.emoteT = 0;
        }
        updateTarget();
        mini.snowControls(c);
        mini.extra.controls(c);
        pasteControls(c);
        if (parkour) {
            parkourTick(dt, c);
            c.secondaryPresses = 0;
        } else {
            if (!fair.busy()) actions(dt, c);
            eatTick(dt);
            if (!creative) survival(dt);
            tableScan -= dt;
            if (tableScan <= 0) {
                tableScan = 0.5f;
                nearTable = findNear(Blocks.TABLE, 4);
            }
        }
    }

    private boolean findNear(int block, int r) {
        int px = (int) Math.floor(p.x), py = (int) Math.floor(p.y), pz = (int) Math.floor(p.z);
        for (int y = py - r; y <= py + r + 1; y++)
            for (int z = pz - r; z <= pz + r; z++)
                for (int x = px - r; x <= px + r; x++) if (world.get(x, y, z) == block) return true;
        return false;
    }

    /** Existe chao solido logo abaixo da caixa do jogador nessa posicao? */
    private boolean supported(double x, double z) {
        double hw = p.w / 2 - 0.05;
        return p.collides(world, x - hw, p.y - 0.55, z - hw, x + hw, p.y + 0.01, z + hw);
    }

    /** Levanta da cadeira para um lado livre (ou para cima dela). */
    private void standUp() {
        if (!p.seated) return;
        p.seated = false;
        int m = world.meta(p.seatX, p.seatY, p.seatZ) & 3;
        for (int k = 0; k < 5; k++) {
            // primeiro para a frente da cadeira, depois os lados, por ultimo em cima do assento
            double a = SEAT_YAW[m] + (k == 1 ? Math.PI / 2 : k == 2 ? -Math.PI / 2 : k == 3 ? Math.PI : 0);
            double nx = p.seatX + 0.5 - (k == 4 ? 0 : Math.sin(a)), nz = p.seatZ + 0.5 - (k == 4 ? 0 : Math.cos(a));
            double ny = p.seatY + (k == 4 ? 1.2 : 0.01);
            if (k < 4 && !(p.boxFree(world, nx, ny, nz) && Blocks.SOLID[world.get((int) Math.floor(nx), p.seatY - 1, (int) Math.floor(nz))])) continue;
            p.x = nx;
            p.y = ny;
            p.z = nz;
            break;
        }
        p.vx = p.vy = p.vz = 0;
        fallStartY = p.y;
    }

    /** Para onde olha quem senta (o encosto fica do lado para o qual a cadeira foi colocada). */
    private static final float[] SEAT_YAW = {0, (float) Math.PI / 2, (float) Math.PI, -(float) Math.PI / 2};

    private void sit(int x, int y, int z) {
        for (int i = 0; i < players; i++) {
            Entity o = playerEntity(i);
            if (o.seated && o.seatX == x && o.seatY == y && o.seatZ == z) {
                if (i != cur) say("Esse lugar está ocupado");
                return;
            }
        }
        if (Blocks.SOLID[world.get(x, y + 1, z)]) {
            say("Não há espaço para sentar");
            return;
        }
        p.seated = true;
        p.seatX = x;
        p.seatY = y;
        p.seatZ = z;
        p.portalCd = 0.35f;
        flying = false;
        p.yaw = SEAT_YAW[world.meta(x, y, z) & 3];
        pitch = 0;
        sfx(Audio.STEP_SOFT);
        say("Sentado! Ande ou pule para levantar");
    }

    private void movePlayer(float dt, Controls c) {
        double sy = Math.sin(p.yaw), cy = Math.cos(p.yaw);
        double fx = -sy, fz = -cy;   // frente
        double rx = cy, rz = -sy;    // direita
        double mx = fx * c.moveF + rx * c.moveS, mz = fz * c.moveF + rz * c.moveS;
        double len = Math.sqrt(mx * mx + mz * mz);
        if (len > 1) {
            mx /= len;
            mz /= len;
        }
        boolean jump = c.jump || c.jumpPulse > 0;
        if (c.jumpPulse > 0) c.jumpPulse -= dt;
        if (p.nightVision > 0) p.nightVision -= dt;
        if (p.jumpBoost > 0) p.jumpBoost -= dt;
        if (p.speedBoost > 0) p.speedBoost -= dt;
        if (p.strength > 0) p.strength -= dt;
        if (p.waterBreath > 0) p.waterBreath -= dt;
        if (p.fireResist > 0) p.fireResist -= dt;
        // asa-delta na mao (qualquer uma): abre sozinha numa queda de mais de 2 blocos; agachar fecha
        boolean wing = selectedItem() == Items.GLIDER || inv.id[Inventory.OFFHAND] == Items.GLIDER;
        boolean air = !flying && !p.onGround && !p.inWater && !p.onLadder && !dead;
        if (!wing || !air || c.down) p.gliding = false;
        else if (!p.gliding && p.vy < -2 && fallStartY - p.y > 2) {
            p.gliding = true;
            sfx(Audio.JUMP);
        }
        if (p.seated) {
            boolean up = jump || c.down || len > 0.6 || dead || !Blocks.seat(world.get(p.seatX, p.seatY, p.seatZ));
            if (up && p.portalCd <= 0) standUp();
            else {
                if (p.portalCd > 0) p.portalCd -= dt;
                p.x = p.seatX + 0.5;
                boolean bath = world.get(p.seatX, p.seatY, p.seatZ) == Blocks.TUB;
                p.y = p.seatY - (bath ? 0.3 : 0.16);
                if (bath) {
                    // banho quente: bolhas e um pouco de vida
                    if (!creative && p.health < 20) p.health = Math.min(20, p.health + dt * 0.6f);
                    if (rnd.nextFloat() < dt * 5) puff(p.x, p.seatY + 0.5, p.z, Tex.BUBBLE, 0.7f);
                }
                p.z = p.seatZ + 0.5;
                p.vx = p.vy = p.vz = 0;
                p.onGround = true;
                p.sneaking = p.sprinting = p.inWater = false;
                fallStartY = p.y;
                return;
            }
        }
        if (p.rodCd > 0) p.rodCd -= dt;
        if (p.featherT > 0) p.featherT -= dt;
        if (fair.control(dt, c)) return;
        if (park.control(dt, c)) return;
        if (boatControl(dt, c, jump)) return;

        if (flying) {
            double sp = 10;
            double vyIn = (jump ? 1 : 0) - (c.down ? 1 : 0);
            if (c.flyAlongLook && c.moveF != 0) vyIn += Math.sin(pitch) * c.moveF * 1.2;
            p.vx = mx * sp;
            p.vz = mz * sp;
            p.vy = vyIn * 7;
            p.move(world, p.vx * dt, p.vy * dt, p.vz * dt);
            fallStartY = p.y;
            return;
        }

        // correr: L3 liga; para ao soltar o analogico para frente, agachar, nadar ou com fome baixa
        if (c.sprintToggle) {
            c.sprintToggle = false;
            p.sprinting = !p.sprinting;
        }
        if (c.sprintHold) p.sprinting = true;
        boolean hungry = !creative && !parkour && food <= 6;
        if (c.moveF < 0.4f || (p.inWater && !p.diving) || hungry || flying) p.sprinting = false;
        // agachar: Bola no chao (fora de escada e agua)
        p.sneaking = c.down && p.onGround && !p.onLadder && !p.inWater && !flying;
        if (p.sneaking) p.sprinting = false;
        double speed = p.inWater ? 2.2 : (parkour ? 4.8 : 4.3);
        if (p.sprinting) speed *= 1.3;
        if (p.sneaking) speed *= 0.3;
        if (blocking) speed *= 0.4;
        if (p.inLava) speed *= 0.5;
        if (p.slowTime > 0) {
            p.slowTime -= dt;
            speed *= 0.55;
        }
        if (p.poison > 0) {
            p.poison -= dt;
            p.poisonTick += dt;
            if (p.poisonTick >= 1f) {
                p.poisonTick = 0;
                if (p.health > 1) {
                    p.health = Math.max(1, p.health - 1);
                    hurtFlash = 0.2f;
                }
            }
        }
        if (p.speedBoost > 0) speed *= 1.4;
        speed *= 1 + 0.04 * skills.has(Skills.EXPLORER);
        if (eatTime > 0) speed *= 0.45; // comendo anda devagar
        if (p.gliding) {
            // plana para onde olha; para tras freia
            speed = c.moveF < -0.3f ? 3 : 8.5;
            mx = fx;
            mz = fz;
        }
        p.vx = mx * speed + kx;
        p.vz = mz * speed + kz;
        kx *= Math.max(0, 1 - dt * 6);
        kz *= Math.max(0, 1 - dt * 6);
        if (!p.inWater || p.inLava || p.onLadder) p.diving = false;
        if (p.onLadder) {
            if (jump || (c.moveF > 0.3 && p.hitH)) p.vy = 3.2;
            else if (c.down) p.vy = -3.2;
            else p.vy = Math.max(p.vy - 26 * dt, -1.6);
            fallStartY = p.y;
        } else if (p.inWater && !p.inLava && diveStep(dt, c, jump, mx, mz)) {
            fallStartY = p.y;
        } else if (p.inWater) {
            p.vy -= 6 * dt;
            boolean submerged = Blocks.wet(world.get((int) Math.floor(p.x), (int) Math.floor(p.y + 1.2), (int) Math.floor(p.z)));
            if (jump || submerged) p.vy += (jump ? 16 : 10) * dt;
            // atrito da agua: sem ele o corpo ficava quicando na superficie
            if (!p.inLava && !jump && p.exitT <= 0) p.vy *= Math.max(0, 1 - 2.5 * dt);
            if (p.vy < -2.5) p.vy = -2.5;
            if (p.vy > 3.5 && p.exitT <= 0) p.vy = 3.5;
        } else {
            p.vy -= 26 * dt;
            if (p.vy < -40) p.vy = -40;
            if (p.gliding) {
                // olhar para baixo desce mais rapido
                double sink = -1.8 + Math.min(0, pitch) * 4;
                p.vy += 26 * dt; // a asa anula a gravidade; so resta a descida suave
                p.vy += (Math.max(p.vy, sink) - p.vy) * Math.min(1, dt * 10);
                fallStartY = p.y;
            }
            if (jump && p.onGround) {
                p.vy = p.jumpBoost > 0 ? 10.6 : 8.2;
                sfx(Audio.JUMP);
            }
        }
        double oldX = p.x, oldZ = p.z, hitVy = p.vy;
        boolean wasGround = p.onGround;
        double dmx = p.vx * dt, dmz = p.vz * dt;
        if (p.sneaking && p.vy <= 0) {
            // agachado nao cai da beirada: corta o eixo que tiraria o chao de baixo dos pes
            if (!supported(p.x + dmx, p.z)) dmx = 0;
            if (!supported(p.x + dmx, p.z + dmz)) dmz = 0;
        }
        p.move(world, dmx, p.vy * dt, dmz);
        park.feet(!wasGround, hitVy, jump, c.down);
        if (p.inWater && !p.sneaking) drift(p, dt, 2.0);

        // sair da agua: encostou na margem com a cabeca de fora, sobe sozinho
        if (p.exitT > 0) p.exitT -= dt;
        if (p.inWater && !p.inLava && p.hitH && len > 0.1 && p.exitT <= 0 && !headInWater() && !c.down) {
            double tx = oldX + mx * 0.4, tz = oldZ + mz * 0.4;
            for (int k = 1; k <= 2; k++) {
                double ty = Math.floor(p.y) + k + 0.01;
                if (ty - p.y < 1.75 && p.boxFree(world, tx, ty, tz) && p.boxFree(world, p.x, ty, p.z)) {
                    p.vy = 5.2 + (ty - p.y) * 2.2;
                    p.exitT = 0.45f;
                    break;
                }
            }
        }
        float sk = p.diving && (len > 0.1 || Math.abs(p.vy) > 1) ? 1f : 0f;
        p.swimK += (sk - p.swimK) * Math.min(1, dt * 6);
        double sh = Math.sqrt(p.vx * p.vx + p.vz * p.vz);
        p.swimPitch += ((float) Math.atan2(p.vy, Math.max(0.4, sh)) - p.swimPitch) * Math.min(1, dt * 6);

        // pulo automatico para degraus de 1 bloco
        if (p.hitH && wasGround && len > 0.1 && !p.inWater && !p.onLadder) {
            double tx = oldX + mx * 0.35, tz = oldZ + mz * 0.35;
            if (p.boxFree(world, tx, Math.floor(p.y) + 1.01, tz) && !p.boxFree(world, tx, p.y, tz)) p.vy = 8.2;
        }

        // passos e agua
        if ((p.onGround || p.onLadder) && !p.inWater) {
            stepDist += Math.sqrt((p.x - oldX) * (p.x - oldX) + (p.z - oldZ) * (p.z - oldZ)) + (p.onLadder ? Math.abs(p.vy * dt) : 0);
            if (stepDist > 1.8) {
                stepDist = 0;
                int under = world.get((int) Math.floor(p.x), (int) Math.floor(p.y - 0.2), (int) Math.floor(p.z));
                if (p.onLadder) under = Blocks.LADDER;
                sfx(Audio.stepFor(under));
                if (p.onGround && particlesOn && (under == Blocks.SAND || under == Blocks.SNOW || under == Blocks.SNOW_GRASS)) {
                    prints.add(new double[]{p.x, Math.floor(p.y + 0.01), p.z, p.yaw, 0});
                    if (prints.size() > 80) prints.remove(0);
                }
            }
        }
        if (p.inWater && !wasInWater && p.vy < -2) {
            sfx(Audio.SPLASH);
            if (!p.inLava) splash(p.x, Math.floor(p.y + 1.3) + 0.1, p.z, p.vy < -8 ? 26 : 14);
        }
        if (p.diving && p.sprinting && rnd.nextFloat() < dt * 22)
            fx(3, p.x - mx * 0.5, p.y + 0.5 + rnd.nextFloat() * 0.6, p.z - mz * 0.5, 0.6f, 2, 0.07f, Tex.BUBBLE);
        if (p.inWater && len > 0.1) {
            swimTimer += dt;
            if (swimTimer > 1.1f) {
                swimTimer = 0;
                sfx(Audio.SWIM);
            }
        }
        wasInWater = p.inWater;

        // dano de queda
        if (p.inWater || p.onLadder || p.featherT > 0) fallStartY = p.y;
        if (!p.onGround && wasOnGround) fallStartY = p.y;
        if (p.y > fallStartY && !p.onGround) fallStartY = p.y;
        if (p.onGround && !wasOnGround) {
            double fall = fallStartY - p.y;
            if (fall > 1.5) sfx(Audio.LAND);
            if (fall > 3.5 && !creative && !parkour) {
                // Queda leve: cada nivel tira 15% do dano (ate 80%)
                int soft = 0;
                for (int k = 0; k < 4; k++) soft += inv.ench(Inventory.ARMOR0 + k, 1);
                damage((float) (Math.floor(fall - 3) * (1 - Math.min(0.8, soft * 0.15 + 0.15 * skills.has(Skills.EXPLORER)))));
            }
            fallStartY = p.y;
        }
        wasOnGround = p.onGround;

        if (!parkour && p.y < -20) {
            damage(100);
            if (creative) teleportSpawn();
        }
    }

    private void updateTarget() {
        double ox = p.x, oy = eyeY(), oz = p.z;
        double dx = lookX(), dy = lookY(), dz = lookZ();
        double reach = (creative ? 7 : 5) + 0.5 * skills.has(Skills.BUILDER);
        hasHit = world.raycast(ox, oy, oz, dx, dy, dz, reach, hit);
        targetMob = null;
        double mreach = Items.isSpear(selectedItem()) ? reach + 1.5 : reach;
        double best = hasHit ? hit.dist : mreach;
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.rider == cur || m.rider2 == cur) continue;
            double t = m.rayHit(ox, oy, oz, dx, dy, dz, mreach);
            if (t >= 0 && t < best) {
                best = t;
                targetMob = m;
            }
        }
        // o outro jogador tambem pode ser acertado
        targetPlayer = false;
        if (pvp && !mini.on() && !trials.on() && players == 2 && !creative && !parkour) {
            int o = 1 - cur;
            Entity oe = ps[o].e;
            // um dentro do outro (sairam juntos do balao): nao atrapalha a mira
            if (oe != null && !ps[o].dead && !ps[o].sleeping && Math.hypot(oe.x - p.x, oe.z - p.z) > 0.5) {
                double t = oe.rayHit(ox, oy, oz, dx, dy, dz, Math.min(reach, 4));
                if (t >= 0 && t < best) {
                    targetMob = null;
                    targetPlayer = true;
                }
            }
        }
        if (targetMob != null || targetPlayer) hasHit = false;
    }

    /** Golpe no outro jogador: dano da arma, critico caindo, empurrao maior correndo. */
    private void hitPlayer(int held) {
        int o = 1 - cur;
        Entity oe = ps[o].e;
        if (oe == null) return;
        float dmg = Items.damage(held);
        int tt = Items.toolType(held);
        if (tt == Blocks.TOOL_SWORD || tt == Blocks.TOOL_AXE) dmg += inv.ench(selected, 0) * 1.25f;
        if (p.strength > 0) dmg += 3;
        float knock = 1;
        if (tt == Blocks.TOOL_SWORD) knock += inv.ench(selected, 1) * 0.5f;
        if (!p.onGround && p.vy < -1 && !p.inWater && !p.onLadder) {
            dmg *= 1.5f;
            sparks(oe.x, oe.y + 1.0, oe.z, 0.6f, Tex.C_YELLOW);
        }
        if (p.sprinting) {
            knock *= 1.7f;
            p.sprinting = false;
        }
        double dx = oe.x - p.x, dz = oe.z - p.z, l = Math.sqrt(dx * dx + dz * dz) + 1e-6;
        pendingHit[o] += dmg;
        pendingKx[o] = dx / l * 5 * knock;
        pendingKz[o] = dz / l * 5 * knock;
        sfx(Audio.HIT);
        if (particlesOn) {
            for (int i = 0; i < Math.max(1, Math.min(8, Math.round(dmg))) && particles.size() < 300; i++) {
                Particle q = new Particle();
                q.x = oe.x - dx / l * 0.3 + (rnd.nextFloat() - 0.5f) * 0.6f;
                q.y = oe.y + 1.5 + rnd.nextFloat() * 0.35f;
                q.z = oe.z - dz / l * 0.3 + (rnd.nextFloat() - 0.5f) * 0.6f;
                q.vx = (rnd.nextFloat() - 0.5f) * 1.2f;
                q.vz = (rnd.nextFloat() - 0.5f) * 1.2f;
                q.vy = 0.9f + rnd.nextFloat() * 0.6f;
                q.life = 0.9f + rnd.nextFloat() * 0.3f;
                q.size = 0.15f;
                q.tile = Tex.HEART_DARK;
                q.smoke = true;
                particles.add(q);
            }
        }
    }

    public void hitPlayerTest(int held) { hitPlayer(held); }

    /** O botao "usar" faz algo util no alvo/item atual? (o controle remoto usa isso para decidir). */
    public boolean canUse() {
        int held = selectedItem();
        if (pasting || mini.kind == MiniGames.SNOW) return true;
        if (hasHit && Blocks.usable(hit.block)) return true;
        if (Items.usable(held)) return true;
        return Items.placeable(held) && hasHit;
    }

    private void actions(float dt, Controls c) {
        if (actionCd > 0) actionCd -= dt;
        if (attackCd > 0) attackCd -= dt;
        if (bowCd > 0) bowCd -= dt;
        int held = selectedItem();

        hitCd -= dt;
        if (swingT < 1) swingT += dt;
        boolean pressed = c.primary && !primaryWas;
        primaryWas = c.primary;
        if (c.primary) {
            if (targetPlayer && targetMob == null) {
                if (attackCd <= 0) {
                    hitPlayer(held);
                    attackCd = 0.45f;
                    swingT = 0;
                    if (!creative && Items.maxDurability(held) > 0)
                        wearHeld(Items.toolType(held) == Blocks.TOOL_SWORD || Items.isSpear(held) ? 1 : 2);
                }
                breakProgress = 0;
                hitsDone = 0;
            } else if (targetMob != null) {
                if (attackCd <= 0) {
                    meleeHit(targetMob, held);
                    attackCd = 0.45f;
                    swingT = 0;
                    if (!creative && Items.maxDurability(held) > 0)
                        wearHeld(Items.toolType(held) == Blocks.TOOL_SWORD || Items.isSpear(held) ? 1 : 2);
                }
                breakProgress = 0;
                hitsDone = 0;
            } else if (hasHit) {
                if (hit.x != bx || hit.y != by || hit.z != bz) {
                    bx = hit.x;
                    by = hit.y;
                    bz = hit.z;
                    breakProgress = 0;
                    hitsDone = 0;
                }
                int need = hitsNeeded(hit.block, held);
                // encantamento: menos golpes (ferramentas)
                if (need > 1 && inv.ench(selected, 0) > 0 && Items.toolType(held) != Blocks.TOOL_SWORD)
                    need = Math.max(Blocks.HARD[hit.block] >= 1.5f && Blocks.TOOL[hit.block] == Blocks.TOOL_PICK ? 2 : 1,
                            (int) Math.ceil(need / (1 + 0.4f * inv.ench(selected, 0))));
                if (need < 0) {
                    breakProgress = 0;
                    hitsDone = 0;
                } else if (pressed ? hitCd <= HIT_INTERVAL - 0.06f : hitCd <= 0) {
                    // um golpe: cada aperto, ou ~3 por segundo segurando
                    hitCd = HIT_INTERVAL;
                    swingT = 0;
                    hitsDone++;
                    if (hitsDone >= need) {
                        beginEdit();
                        breakBlock(!creative);
                        endEdit();
                        breakProgress = 0;
                        hitsDone = 0;
                    } else {
                        breakProgress = hitsDone / (float) need;
                        sfx(Audio.DIG);
                    }
                }
            } else {
                breakProgress = 0;
                hitsDone = 0;
            }
        } else if (hitCd < -1.5f) {
            // parou de bater faz tempo: a rachadura some
            breakProgress = 0;
            hitsDone = 0;
            bx = Integer.MIN_VALUE;
        }

        // um aperto = uma acao; varios apertos no mesmo instante viram um so,
        // e um aperto logo apos outro espera o intervalo minimo (nao se perde)
        if (c.secondaryPresses > 0 && actionCd <= 0) {
            c.secondaryPresses = 0;
            int was = selectedItem();
            useItem(was);
            if (Items.isBlock(was) || was == Items.SNOWBALL || was == Items.EGG || was == Items.SEEDS) refill(was);
            actionCd = 0.18f;
        } else if (c.secondaryPresses > 1) {
            c.secondaryPresses = 1;
        }
        fishTick(dt);
    }

    /** Intervalo minimo entre golpes segurando o botao (s). */
    public static final float HIT_INTERVAL = 0.25f;

    /** Quantos golpes o bloco precisa com o item na mao (-1 = inquebravel). */
    public int hitsNeeded(int b, int held) {
        float hard = Blocks.HARD[b];
        if (b == Blocks.BEDROCK) return -1; // rocha-mae nunca quebra, nem no Criativo
        if (hard < 0) return creative ? 3 : -1;
        if (hard == 0) return 1;
        float t = creative ? hard * 1.5f / toolSpeed(b, held) : breakTime(b, held);
        int hits = Math.max(1, Math.min(12, Math.round(t * 5)));
        // blocos macios (areia, terra, cascalho, neve, argila): 1 golpe, com ou sem ferramenta
        if (hard <= 0.6f && Blocks.TOOL[b] == Blocks.TOOL_SHOVEL) return 1;
        // pedra e blocos duros de picareta: no minimo 2 golpes, sempre mais que a areia
        if (hard >= 1.5f && Blocks.TOOL[b] == Blocks.TOOL_PICK) hits = Math.max(2, hits);
        return hits;
    }

    private float toolSpeed(int b, int held) {
        int tt = Items.toolType(held), tier = Items.toolTier(held);
        float speed = 1;
        if (Blocks.TOOL[b] != Blocks.TOOL_NONE && tt == Blocks.TOOL[b]) {
            float[] sp = {1, 2.5f, 4.5f, 7f, 10f};
            speed = Items.isCopperTool(held) ? 5.7f : Items.isGoldTool(held) ? 12f : sp[tier];
        }
        if (tt == Blocks.TOOL_SWORD && b == Blocks.LEAVES) speed = 3;
        return speed;
    }

    public float breakTime(int b, int held) {
        float hard = Blocks.HARD[b];
        if (hard < 0) return -1;
        int tt = Items.toolType(held), tier = Items.toolTier(held);
        float speed = 1;
        if (Blocks.TOOL[b] != Blocks.TOOL_NONE && tt == Blocks.TOOL[b]) {
            float[] sp = {1, 2.5f, 4.5f, 7f, 10f};
            speed = Items.isCopperTool(held) ? 5.7f : Items.isGoldTool(held) ? 12f : sp[tier];
        }
        if (tt == Blocks.TOOL_SWORD && b == Blocks.LEAVES) speed = 3;
        float t = hard * 1.5f / speed;
        if (!canHarvest(b, held)) t = hard * 5f;
        return Math.max(0.05f, t);
    }

    public boolean canHarvest(int b, int held) {
        int need = Blocks.MIN_TIER[b];
        if (need <= 0) return need == 0;
        return Items.toolType(held) == Blocks.TOOL_PICK && Items.toolTier(held) >= need;
    }

    /** O que o bloco deixa cair (0 = nada). */
    private int dropOf(int b, int meta) {
        switch (b) {
            case Blocks.GRASS: return Blocks.DIRT;
            case Blocks.SNOW_GRASS: return Blocks.DIRT;
            case Blocks.SWAMP_GRASS: return Blocks.DIRT;
            case Blocks.DRY_GRASS: return Blocks.DIRT;
            case Blocks.MUSH_CAP: return rnd.nextFloat() < 0.45f ? Items.MUSHROOM : 0;
            case Blocks.ICE: return 0;
            case Blocks.FIRE: return 0;
            case Blocks.PISTON_HEAD: return 0;
            case Blocks.EMBER_ORE: return Items.EMBER_CRYSTAL;
            case Blocks.PORTAL: return 0;
            case Blocks.DEAD_BUSH: return rnd.nextFloat() < 0.5f ? Items.STICK : 0;
            case Blocks.FARMLAND: return Blocks.DIRT;
            case Blocks.STONE: return Blocks.COBBLE;
            case Blocks.COAL_ORE: return Items.COAL;
            case Blocks.DIAMOND_ORE: return Items.DIAMOND;
            case Blocks.LEAVES: {
                float r = rnd.nextFloat();
                return r < 0.06f ? Items.APPLE : (r < 0.16f ? Blocks.SAPLING : 0);
            }
            case Blocks.EMERALD_ORE: return Items.EMERALD;
            case Blocks.IRON_ORE: return Items.RAW_IRON;
            case Blocks.GOLD_ORE: return Items.RAW_GOLD;
            case Blocks.COPPER_ORE: return Items.RAW_COPPER;
            case Blocks.LAVA: return 0;
            case Blocks.SPAWNER: return 0;
            case Blocks.FOSSIL: return Items.FOSSIL + rnd.nextInt(9);
            case Blocks.GLASS: return 0;
            case Blocks.CLAY: return Items.CLAY_BALL;
            case Blocks.WATER: case Blocks.FLOW: return 0;
            case Blocks.BEDROCK: return 0;
            case Blocks.GRAVEL: return rnd.nextFloat() < 0.12f ? Items.FLINT : Blocks.GRAVEL;
            case Blocks.TALL_GRASS: {
                float r = rnd.nextFloat();
                return r < 0.25f ? Items.SEEDS : r < 0.28f ? Items.CARROT : r < 0.30f ? Items.MELON_SEEDS
                        : r < 0.325f ? Items.POTATO : r < 0.35f ? Items.CORN_COB : r < 0.37f ? Items.PUMPKIN_SEEDS : 0;
            }
            case Blocks.CARROTS: return 0; // tratado a parte
            case Blocks.MELON_STEM: return Items.MELON_SEEDS;
            case Blocks.PUMPKIN_STEM: return Items.PUMPKIN_SEEDS;
            case Blocks.MELON: return 0; // tratado a parte
            case Blocks.WHEAT: return 0; // tratado a parte
            case Blocks.CHECKPOINT: return 0;
            case Blocks.GOAL: return 0;
        }
        return b;
    }

    void spawnDrop(int item, int count, int wear, double x, double y, double z) {
        if (item == 0 || count <= 0) return;
        Drop d = new Drop(item, count, wear, x, y, z);
        d.vx = (rnd.nextFloat() - 0.5f) * 2;
        d.vz = (rnd.nextFloat() - 0.5f) * 2;
        d.vy = 3;
        d.pickupDelay = 0.4f;
        drops.add(d);
        if (drops.size() > 160) drops.remove(0);
    }

    /** 3.6: nivel de Fortuna da ferramenta que esta quebrando o bloco. */
    private int fortune;

    private void blockDrops(int b, int meta, int x, int y, int z) {
        if (b == Blocks.CAKE && (meta & 7) > 0) return; // bolo ja cortado
        double cx = x + 0.5, cy = y + 0.3, cz = z + 0.5;
        if (b == Blocks.WHEAT) {
            if ((meta & 7) >= 7) {
                spawnDrop(Items.WHEAT_ITEM, 1, 0, cx, cy, cz);
                spawnDrop(Items.SEEDS, 1 + rnd.nextInt(2), 0, cx, cy, cz);
            } else spawnDrop(Items.SEEDS, 1, 0, cx, cy, cz);
            return;
        }
        if (b == Blocks.CARROTS) {
            spawnDrop(Items.CARROT, (meta & 7) >= 7 ? 2 + rnd.nextInt(3) : 1, 0, cx, cy, cz);
            return;
        }
        if (b == Blocks.POTATOES || b == Blocks.CORN) {
            spawnDrop(b == Blocks.CORN ? Items.CORN_COB : Items.POTATO, (meta & 7) >= 7 ? 2 + rnd.nextInt(3) : 1, 0, cx, cy, cz);
            return;
        }
        if (b == Blocks.MUSIC_BOX && (meta & 7) > 0) {
            spawnDrop(Items.DISC + (meta & 7) - 1, 1, 0, cx, cy, cz);
        }
        if (b == Blocks.MELON) {
            spawnDrop(Items.MELON_SLICE, 3 + rnd.nextInt(5), 0, cx, cy, cz);
            return;
        }
        if (Blocks.isStainedGlass(b)) return;
        if (b == Blocks.FLOWER_POT && meta > 0) spawnDrop(POT_PLANTS[Math.min(POT_PLANTS.length - 1, meta)], 1, 0, cx, cy, cz);
        if (b == Blocks.SNOW_GRASS) spawnDrop(Items.SNOWBALL, 1 + rnd.nextInt(2), 0, cx, cy, cz);
        // Fortuna: minerios soltam unidades extras
        if (fortune > 0 && (b == Blocks.COAL_ORE || b == Blocks.IRON_ORE || b == Blocks.GOLD_ORE || b == Blocks.COPPER_ORE
                || b == Blocks.DIAMOND_ORE || b == Blocks.EMERALD_ORE || b == Blocks.EMBER_ORE))
            spawnDrop(dropOf(b, meta), rnd.nextInt(fortune + 1), 0, cx, cy, cz);
        // cobre solta 2 a 4 pepitas, como no genero; argila solta 4 bolas
        spawnDrop(dropOf(b, meta), b == Blocks.COPPER_ORE ? 2 + rnd.nextInt(3) : b == Blocks.CLAY ? 4 : 1, 0, cx, cy, cz);
    }

    /** Remove o bloco do mundo (com efeitos: conteudo, apoio, gravidade, agua). */
    private void removeBlock(int x, int y, int z, boolean drops) {
        int b = world.get(x, y, z), meta = world.meta(x, y, z);
        world.set(x, y, z, Blocks.AIR);
        if (drops) blockDrops(b, meta, x, y, z);
        // conteudo de bau / fornalha
        if (b == Blocks.FRIDGE && (meta & 8) != 0 && containers.containsKey(key(x, y - 1, z)))
            containers.put(key(x, y, z), containers.remove(key(x, y - 1, z)));
        Container ct = containers.remove(key(x, y, z));
        if (ct != null) {
            for (int i = 0; i < ct.inv.size(); i++)
                if (ct.inv.id[i] != 0 && drops) spawnDrop(ct.inv.id[i], ct.inv.count[i], ct.inv.dmg[i], x + 0.5, y + 0.5, z + 0.5);
            if (openContainer == ct) closeUi();
        }
        if (b == Blocks.SAPLING || Blocks.isCrop(b)) crops.remove(key(x, y, z));
        if (b == Blocks.SIGN) signs.remove(key(x, y, z));
        if (b == Blocks.CANVAS) canvases.remove(key(x, y, z));
        if (b == Blocks.PLAQUE) village.removed(x, y, z);
        if (b == Blocks.STALL) village.stallGone(x, y, z);
        if (b == Blocks.WHEEL || b == Blocks.ZIP_POST) park.removed(b, x, y, z);
        if (b == Blocks.PEDESTAL) shop.dropParts(meta, x, y, z);
        if (b >= Blocks.COASTER && b <= Blocks.TARGET_STAND) fair.removed(b, x, y, z);
        // cama: remove a outra metade
        if (b == Blocks.BED || b == Blocks.TUB) {
            int bf = meta & 3, sgn = (meta & 4) != 0 ? -1 : 1;
            int ox = x + BED_DX[bf] * sgn, oz = z + BED_DZ[bf] * sgn;
            int om = world.meta(ox, y, oz);
            // so a metade que forma par com esta (mesma direcao, outra ponta)
            if (world.get(ox, y, oz) == b && (om & 3) == bf && (om & 4) != (meta & 4)) world.set(ox, y, oz, Blocks.AIR);
        }
        // porta e geladeira: remove a outra metade
        if (b == Blocks.FRIDGE && (meta & 8) != 0 && world.get(x, y - 1, z) == b) {
            world.set(x, y, z, Blocks.AIR);
            removeBlock(x, y - 1, z, false);
            return;
        }
        if (Blocks.isDoor(b) || b == Blocks.FRIDGE) {
            int oy = (meta & 8) != 0 ? y - 1 : y + 1;
            if (world.get(x, oy, z) == b) world.set(x, oy, z, Blocks.AIR);
        }
        // 3.4: pistao esticado leva a cabeca junto; cabeca quebrada recolhe o pistao
        if (b == Blocks.PISTON && (meta & 8) != 0) {
            int[] d = D6[meta & 7];
            if (world.get(x + d[0], y + d[1], z + d[2]) == Blocks.PISTON_HEAD) world.set(x + d[0], y + d[1], z + d[2], Blocks.AIR);
        }
        if (b == Blocks.PISTON_HEAD) {
            int[] d = D6[meta & 7];
            if (world.get(x - d[0], y - d[1], z - d[2]) == Blocks.PISTON) world.setMeta(x - d[0], y - d[1], z - d[2], meta & 7);
        }
        if (Blocks.isMech(b)) {
            mechs.remove(key(x, y, z));
            buttonTime.remove(key(x, y, z));
        }
        // 3.5: quebrar a moldura apaga o veu do portal
        if (b == Blocks.RUNESTONE) for (int[] d : D6) clearPortal(x + d[0], y + d[1], z + d[2]);
        // planta do mar ou bloco cercado de agua: o buraco enche na hora; o resto fica com a corrente
        int around = 0;
        for (int[] d : D6) if (d[1] == 0 && Blocks.source(world.get(x + d[0], y, z + d[2]))) around++;
        if (Blocks.source(b) || around >= 2 || (Blocks.source(world.get(x, y + 1, z)) && Blocks.SOLID[world.get(x, y - 1, z)]))
            world.set(x, y, z, Blocks.WATER);
        neighborsChanged(x, y, z, drops);
        if (Blocks.isRail(b)) refreshRailsAround(x, y, z);
        refreshFencesAround(x, y, z);
    }

    /** Depois de remover um bloco: o que dependia dele cai ou se solta. */
    private void neighborsChanged(int x, int y, int z, boolean drops) {
        int above = world.get(x, y + 1, z);
        if (Blocks.needsSupport(above) && !(Blocks.isDoor(above) && (world.meta(x, y + 1, z) & 8) != 0))
            removeBlock(x, y + 1, z, drops);
        else if (Blocks.falls(above)) settle(x, y + 1, z);
        else if (above == Blocks.FARMLAND) { /* nada */ }
        // escadas de mao presas na parede que sumiu
        int[][] side = {{0, 0, 1, 0}, {0, 0, -1, 2}, {1, 0, 0, 1}, {-1, 0, 0, 3}};
        for (int i = 0; i < 4; i++) {
            int nx = x + side[i][0], nz = z + side[i][2];
            if (world.get(nx, y, nz) == Blocks.LADDER && (world.meta(nx, y, nz) & 3) == side[i][3]
                    && !Blocks.SOLID[world.get(x, y, z)]) removeBlock(nx, y, nz, drops);
            if (Blocks.SHAPE[world.get(nx, y, nz)] == Blocks.S_FRAME && (world.meta(nx, y, nz) & 3) == side[i][3]
                    && !Blocks.SOLID[world.get(x, y, z)]) removeBlock(nx, y, nz, drops);
        }
    }

    /** Areia/cascalho caem ate apoiar (pilha inteira). */
    private void settle(int x, int y, int z) {
        while (y > 0 && Blocks.falls(world.get(x, y, z))) {
            int b = world.get(x, y, z);
            int ty = y;
            while (ty > 0 && Blocks.replaceable(world.get(x, ty - 1, z))) ty--;
            if (ty == y) break;
            world.set(x, y, z, Blocks.AIR);
            world.set(x, ty, z, b);
            y++;
        }
    }

    // ---------------------------------------------------------------- 3.7: ferramentas do Criativo
    private final java.util.ArrayList<java.util.ArrayList<int[]>> undoStack = new java.util.ArrayList<java.util.ArrayList<int[]>>();
    public int[] selA, selB;
    public static final int FILL_MAX = 20000;

    private void beginEdit() { if (creative) world.undo = new java.util.ArrayList<int[]>(); }

    private void endEdit() {
        java.util.ArrayList<int[]> u = world.undo;
        world.undo = null;
        if (u == null || u.isEmpty()) return;
        undoStack.add(u);
        if (undoStack.size() > 20) undoStack.remove(0);
    }

    public int undoCount() { return undoStack.size(); }

    /** Desfaz a ultima acao; devolve quantos blocos voltaram. */
    public int undoLast() {
        if (undoStack.isEmpty()) return 0;
        java.util.ArrayList<int[]> u = undoStack.remove(undoStack.size() - 1);
        for (int i = u.size() - 1; i >= 0; i--) {
            int[] e = u.get(i);
            int now = world.get(e[0], e[1], e[2]);
            long k = key(e[0], e[1], e[2]);
            if (Blocks.isMech(now)) mechs.remove(k);
            containers.remove(k);
            world.set(e[0], e[1], e[2], e[3], e[4]);
            if (Blocks.isMech(e[3])) mechs.add(k);
            if (e[3] == Blocks.SAPLING || Blocks.isCrop(e[3])) crops.add(k);
        }
        sfx(Audio.PLACE);
        return u.size();
    }

    /** Marca um canto da area no bloco mirado (ou no pe do jogador). */
    public void setCorner(boolean first) {
        int[] c = hasHit ? new int[]{hit.x, hit.y, hit.z}
                : new int[]{(int) Math.floor(p.x), (int) Math.floor(p.y), (int) Math.floor(p.z)};
        if (first) selA = c;
        else selB = c;
    }

    public int selVolume() {
        if (selA == null || selB == null) return 0;
        long v = 1;
        for (int i = 0; i < 3; i++) v *= Math.abs(selA[i] - selB[i]) + 1;
        return (int) Math.min(Integer.MAX_VALUE, v);
    }

    public static boolean fillable(int b) {
        return b == Blocks.AIR || (Items.isBlock(b) && Items.placeable(b) && Blocks.SHAPE[b] == Blocks.S_CUBE && !Blocks.usable(b)
                && !Blocks.isMech(b) && b != Blocks.SPAWNER && b != Blocks.CHECKPOINT && b != Blocks.GOAL && b != Blocks.BEDROCK);
    }

    /** Preenche a area marcada (so as quatro paredes, se pedido). Devolve null ou o motivo da recusa. */
    public String fillArea(int b, boolean walls) {
        if (!creative) return "Só no modo Criativo";
        if (selA == null || selB == null) return "Marque os dois cantos primeiro";
        if (!fillable(b)) return "Segure um bloco inteiro na mão";
        if (selVolume() > FILL_MAX) return "Área grande demais (máximo " + FILL_MAX + " blocos)";
        int x0 = Math.min(selA[0], selB[0]), x1 = Math.max(selA[0], selB[0]);
        int y0 = Math.max(1, Math.min(selA[1], selB[1])), y1 = Math.min(Chunk.H - 1, Math.max(selA[1], selB[1]));
        int z0 = Math.min(selA[2], selB[2]), z1 = Math.max(selA[2], selB[2]);
        for (int cz = z0 >> 4; cz <= z1 >> 4; cz++)
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
                if (world.chunk(cx, cz) == null) return "Chegue mais perto: parte da área não está carregada";
        beginEdit();
        filled = 0;
        for (int y = y0; y <= y1; y++)
            for (int z = z0; z <= z1; z++)
                for (int x = x0; x <= x1; x++) {
                    if (walls && x != x0 && x != x1 && z != z0 && z != z1) continue;
                    int now = world.get(x, y, z);
                    long k = key(x, y, z);
                    // baus, placas e a rocha-mae ficam como estao; ninguem fica preso dentro da parede
                    if (now == b || now == Blocks.BEDROCK || now == Blocks.SIGN || Blocks.chestLike(now) || Blocks.HARD[now] < 0 && Blocks.adventure(now) || containers.containsKey(k)) continue;
                    if (b != Blocks.AIR && Blocks.SOLID[b] && blockedAny(x, y, z)) continue;
                    if (Blocks.isMech(now)) mechs.remove(k);
                    crops.remove(k);
                    world.set(x, y, z, b);
                    filled++;
                }
        endEdit();
        sfx(b == Blocks.AIR ? Audio.BREAK : Audio.PLACE);
        return null;
    }

    public int filled;

    private boolean blockedAny(int x, int y, int z) {
        for (int i = 0; i < players; i++) if (ps[i].e.intersectsBlock(x, y, z)) return true;
        return false;
    }

    /** Criativo: poe na mao o bloco mirado. */
    public void pickBlock() {
        if (!creative) return;
        int b = hasHit ? hit.block : 0;
        if (b == 0 || !Items.placeable(b)) {
            say("Mire num bloco para copiar");
            return;
        }
        for (int i = 0; i < 9; i++)
            if (inv.id[i] == b) {
                selectSlot(i);
                sfx(Audio.PICKUP);
                return;
            }
        int to = selected;
        for (int i = 8; i >= 0; i--) if (inv.id[i] == 0) to = i;
        inv.clearSlot(to);
        inv.id[to] = b;
        inv.count[to] = Items.maxStack(b);
        selectSlot(to);
        sfx(Audio.PICKUP);
    }

    // ---------------------------------------------------------------- 4.0: copiar e colar construcoes
    /** Construcao copiada: tamanho, blocos e metadados (y, z, x). Vale para qualquer mundo deste aparelho. */
    public int clipX, clipY, clipZ;
    private short[] clipB;
    private byte[] clipM;
    /** Colando: a moldura segue a mira ate confirmar. */
    public boolean pasting;
    public int[] pasteAt;
    private final World.Hit pasteHit = new World.Hit();

    public boolean hasClip() { return clipB != null; }

    private File clipFile() { return dir == null ? null : new File(dir.getParentFile(), "construcao.dat"); }

    public String copyArea() {
        if (selA == null || selB == null) return "Marque os dois cantos primeiro";
        if (selVolume() > FILL_MAX) return "Área grande demais (máximo " + FILL_MAX + " blocos)";
        int x0 = Math.min(selA[0], selB[0]), y0 = Math.min(selA[1], selB[1]), z0 = Math.min(selA[2], selB[2]);
        int nx = Math.abs(selA[0] - selB[0]) + 1, ny = Math.abs(selA[1] - selB[1]) + 1, nz = Math.abs(selA[2] - selB[2]) + 1;
        if (!areaLoaded(x0, z0, x0 + nx - 1, z0 + nz - 1)) return "Chegue mais perto: parte da área não está carregada";
        clipX = nx; clipY = ny; clipZ = nz;
        clipB = new short[nx * ny * nz];
        clipM = new byte[clipB.length];
        for (int y = 0, i = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++, i++) {
            int b = world.get(x0 + x, y0 + y, z0 + z);
            if (b == Blocks.BEDROCK || b == Blocks.SPAWNER || b == Blocks.PORTAL || Blocks.adventure(b)) b = 0;
            clipB[i] = (short) b;
            clipM[i] = (byte) (b == Blocks.MUSIC_BOX ? 0 : world.meta(x0 + x, y0 + y, z0 + z));
        }
        saveClip();
        sfx(Audio.PICKUP);
        return null;
    }

    boolean areaLoaded(int x0, int z0, int x1, int z1) {
        for (int cz = z0 >> 4; cz <= z1 >> 4; cz++)
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) if (world.chunk(cx, cz) == null) return false;
        return true;
    }

    private void saveClip() {
        File f = clipFile();
        if (f == null) return;
        DataOutputStream out = null;
        try {
            out = new DataOutputStream(new java.io.BufferedOutputStream(new FileOutputStream(f)));
            out.writeInt(1);
            out.writeShort(clipX); out.writeShort(clipY); out.writeShort(clipZ);
            for (int i = 0; i < clipB.length; i++) { out.writeShort(clipB[i]); out.writeByte(clipM[i]); }
        } catch (IOException e) {
            // sem espaco: a copia vale so nesta partida
        } finally {
            if (out != null) try { out.close(); } catch (IOException ignored) { }
        }
    }

    private void loadClip() {
        File f = clipFile();
        if (f == null || !f.exists()) return;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new java.io.BufferedInputStream(new FileInputStream(f)));
            if (in.readInt() != 1) return;
            int nx = in.readShort(), ny = in.readShort(), nz = in.readShort();
            if (nx < 1 || ny < 1 || nz < 1 || (long) nx * ny * nz > FILL_MAX) return;
            short[] b = new short[nx * ny * nz];
            byte[] m = new byte[b.length];
            for (int i = 0; i < b.length; i++) {
                int id = in.readShort();
                m[i] = in.readByte();
                b[i] = (short) (id > 0 && id < Blocks.COUNT && Blocks.NAME[id] != null ? id : 0);
            }
            clipX = nx; clipY = ny; clipZ = nz; clipB = b; clipM = m;
        } catch (IOException e) {
            // arquivo incompleto: sem construcao guardada
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    /** Gira a construcao copiada 90 graus. */
    public void rotateClip() {
        if (clipB == null) return;
        short[] nb = new short[clipB.length];
        byte[] nm = new byte[nb.length];
        int nx = clipZ, nz = clipX;
        for (int y = 0; y < clipY; y++) for (int z = 0; z < clipZ; z++) for (int x = 0; x < clipX; x++) {
            int i = (y * clipZ + z) * clipX + x, j = (y * nz + (clipX - 1 - x)) * nx + z;
            nb[j] = clipB[i];
            nm[j] = (byte) (clipB[i] < 0 ? 0 : turnMeta(clipB[i], clipM[i]));
        }
        clipB = nb; clipM = nm; clipX = nx; clipZ = nz;
        sfx(Audio.CLICK);
    }

    /** Metadado do bloco depois de girar: a direcao (0 +z, 1 +x, 2 -z, 3 -x) avanca uma casa. */
    static int turnMeta(int b, int m) {
        if (b == Blocks.PISTON || b == Blocks.PISTON_HEAD) {
            int f = m & 7;
            return (m & 8) | (f == 4 ? 2 : f == 2 ? 5 : f == 5 ? 3 : f == 3 ? 4 : f);
        }
        switch (Blocks.SHAPE[b]) {
            case Blocks.S_STAIRS: case Blocks.S_BED: case Blocks.S_DOOR: case Blocks.S_LADDER: case Blocks.S_FRAME:
            case Blocks.S_STAND: case Blocks.S_CHAIR: case Blocks.S_TRAP: case Blocks.S_FURN: return b == Blocks.SHADE || b == Blocks.CAKE || b == Blocks.ZIP_POST ? m : (m & ~3) | ((m + 1) & 3);
            case Blocks.S_GATE: case Blocks.S_ANVIL: case Blocks.S_SIGN: return m ^ 1;
            case Blocks.S_RAIL: return m; // refeito pelos vizinhos ao colar
            case Blocks.S_FENCE: case Blocks.S_WALL: return ((m << 1) | (m >> 3)) & 15;
        }
        return Blocks.FRONT[b] >= 0 ? (m & ~3) | ((m + 1) & 3) : m;
    }

    private boolean pasteWas;
    /** 4.1: planta de casa pronta em uso (-1 = nenhuma) e quem esta colando. */
    public int planKind = -1, pasteBy;
    private int[] planSize;
    private short[] planB;
    private byte[] planM;

    /** Comeca a colocar a casa k, ja virada para o jogador; a construcao copiada fica guardada. */
    public void startPlan(int k) {
        if (planKind >= 0) endPlan();
        planSize = new int[]{clipX, clipY, clipZ};
        planB = clipB;
        planM = clipM;
        Houses h = Houses.make(k);
        clipX = h.w; clipY = h.h; clipZ = h.d;
        clipB = h.b; clipM = h.m;
        planKind = k;
        for (int i = Shapes.facing(p.yaw); i > 0; i--) rotateClip();
        pasting = true;
        pasteBy = cur;
        selA = selB = null;
    }

    private void endPlan() {
        planKind = -1;
        clipX = planSize[0]; clipY = planSize[1]; clipZ = planSize[2];
        clipB = planB; clipM = planM;
        planB = null; planM = null;
    }

    /** Uma bolha, coracao ou brilho que sobe. */
    void puff(double x, double y, double z, int tile, float up) {
        if (!particlesOn || particles.size() >= 400) return;
        Particle q = new Particle();
        q.x = x + (rnd.nextFloat() - 0.5f) * 0.7f;
        q.y = y;
        q.z = z + (rnd.nextFloat() - 0.5f) * 0.7f;
        q.vy = up;
        q.life = 0.9f + rnd.nextFloat() * 0.6f;
        q.size = 0.12f;
        q.tile = tile;
        q.smoke = true;
        particles.add(q);
    }

    /** Colando: usar confirma, golpear gira. */
    private void pasteControls(Controls c) {
        if (pasting && cur != pasteBy) return;
        if (pasting) {
            if (c.secondaryPresses > 0) {
                String err = paste();
                say(err != null ? err : planKind < 0 && !pasting ? "Casa pronta! Pode entrar" : "Construção colada: " + filled + " blocos. Pode colar de novo ou sair");
            }
            if (c.primary && !pasteWas) rotateClip();
            pasteWas = c.primary;
            c.secondaryPresses = 0;
            c.primary = c.useHold = false;
        } else pasteWas = false;
    }

    private void pasteAim() {
        if (!pasting) {
            if (planKind >= 0) endPlan();
            return;
        }
        if (cur != pasteBy) return;
        if (!creative && planKind < 0 || clipB == null) {
            pasting = false;
            return;
        }
        int ax, ay, az;
        if (world.raycast(p.x, eyeY(), p.z, lookX(), lookY(), lookZ(), 40, pasteHit)) {
            ax = pasteHit.x; ay = pasteHit.y + 1; az = pasteHit.z;
            // capim e flor nao contam como chao; a planta poe o piso no lugar do chao
            if (planKind >= 0) {
                while (ay > 2 && !Blocks.SOLID[world.get(ax, ay - 1, az)]) ay--;
                ay--;
            }
        } else {
            ax = (int) Math.floor(p.x + lookX() * 16); ay = (int) Math.floor(p.y); az = (int) Math.floor(p.z + lookZ() * 16);
        }
        pasteAt = new int[]{ax - clipX / 2, Math.max(1, Math.min(Chunk.H - clipY, ay)), az - clipZ / 2};
    }

    /** Cola onde a moldura esta (o ar da copia nao apaga nada). Devolve null ou o motivo. */
    public String paste() {
        if (!creative && planKind < 0 || clipB == null || pasteAt == null) return "Copie uma área primeiro";
        boolean pay = !creative && planKind >= 0;
        if (pay)
            for (int i = 0; i < Houses.COST[planKind].length; i += 2)
                if (inv.total(Houses.COST[planKind][i]) < Houses.COST[planKind][i + 1]) return "Falta material: " + Houses.cost(planKind);
        int x0 = pasteAt[0], y0 = pasteAt[1], z0 = pasteAt[2];
        if (!areaLoaded(x0, z0, x0 + clipX - 1, z0 + clipZ - 1)) return "Chegue mais perto para colar aqui";
        beginEdit();
        filled = 0;
        for (int y = 0, i = 0; y < clipY; y++) for (int z = 0; z < clipZ; z++) for (int x = 0; x < clipX; x++, i++) {
            int b = clipB[i], wx = x0 + x, wy = y0 + y, wz = z0 + z;
            if (b == 0 || wy < 1 || wy >= Chunk.H) continue;
            if (b == Houses.OPEN) b = Blocks.AIR;
            int now = world.get(wx, wy, wz);
            long k = key(wx, wy, wz);
            if (now == Blocks.BEDROCK || Blocks.HARD[now] < 0 && Blocks.adventure(now) || containers.containsKey(k)) continue;
            if (planKind >= 0 && now != b && Blocks.usable(now)) continue;
            if (Blocks.SOLID[b] && blockedAny(wx, wy, wz)) continue;
            if (Blocks.isMech(now)) mechs.remove(k);
            crops.remove(k);
            world.set(wx, wy, wz, b, clipM[i]);
            if (Blocks.isMech(b)) mechs.add(k);
            if (Blocks.isCrop(b) || b == Blocks.SAPLING) crops.add(k);
            if (Blocks.oven(b) || (Blocks.chestLike(b) && (b != Blocks.FRIDGE || (clipM[i] & 8) == 0)) || b == Blocks.ITEM_FRAME || b == Blocks.ARMOR_STAND || b == Blocks.AQUARIUM || b == Blocks.GIFT)
                containers.put(k, new Container(b, wx, wy, wz));
            filled++;
        }
        for (int y = 0; y < clipY; y++) for (int z = 0; z < clipZ; z++) for (int x = 0; x < clipX; x++) {
            int wx = x0 + x, wy = y0 + y, wz = z0 + z, b = world.get(wx, wy, wz);
            if (Blocks.isRail(b)) refreshRailsAround(wx, wy, wz);
            else if (b == Blocks.FENCE || b == Blocks.STONE_WALL) refreshFencesAround(wx, wy, wz);
        }
        endEdit();
        sfx(Audio.PLACE);
        if (pay) for (int i = 0; i < Houses.COST[planKind].length; i += 2) inv.remove(Houses.COST[planKind][i], Houses.COST[planKind][i + 1]);
        if (planKind >= 0) {
            // tira quem ficou dentro do piso novo
            for (int i = 0; i < players; i++) {
                Entity e = ps[i].e;
                for (int k = 0; k < 12 && !e.boxFree(world, e.x, e.y, e.z); k++) e.y += 0.5;
            }
            fallStartY = p.y;
            unlock(ACH_HOUSE);
            pasting = false;
            endPlan();
        }
        return null;
    }

    // ---------------------------------------------------------------- 4.0: caixa de musica, fogos, laco, lanca, expressoes
    public final MiniGames mini = new MiniGames(this);
    public final Adventure adv = new Adventure(this);
    /** 4.3 */
    public final TwinTemple twin = new TwinTemple(this);

    /** 4.4 */
    public Extras extra;
    public Records records;
    public final Skills skills = new Skills(this);
    public final Park park = new Park(this);
    public final Fair fair = new Fair(this);
    public final Trials trials = new Trials(this);
    public final Kitchen kitchen = new Kitchen(this);
    public final Shop shop = new Shop(this);
    public final Jam jam = new Jam(this);
    public final Guide guide = new Guide(this);
    public final Lands lands = new Lands(this);

    /** Empurrao constante do escorregador. */
    void slide(double vx, double vz) {
        kx = vx;
        kz = vz;
    }

    boolean inSubmarine() {
        Mob m = ridingBoat();
        return m != null && m.type == Mob.SUBMARINE;
    }

    void leaveVehicle() { leaveMount(); }

    void goHome() {
        teleportSpawn();
        fallStartY = p.y;
    }
    public Story story;
    /** 4.2: livro da aventura, vila do jogador, festa de hoje e quadros pintados (16x16 cores). */
    public Album album;
    public Village village;
    public int party;
    public final HashMap<Long, byte[]> canvases = new HashMap<Long, byte[]>();
    /** Ajuda individual: 0 igual ao mundo, 1 um pouco, 2 bastante. */
    public final int[] help = new int[2];
    public static final String[] HELP_NAME = {"nenhuma", "um pouco", "bastante"};
    /** Disco tocando (0 = nenhum) e volume pela distancia. */
    public int discNow;
    public float discVol;
    private int discX, discY, discZ;
    private float noteTimer;

    double random() { return rnd.nextDouble(); }

    void sayAll(String t) {
        int was = cur;
        for (int j = 0; j < players; j++) {
            bind(j);
            say(t);
        }
        bind(was);
    }

    void giveOrDrop(int item, int n) {
        int left = inv.add(item, n);
        if (left > 0) spawnDrop(item, left, 0, p.x, p.y + 1, p.z);
    }

    void storyEnd() {
        addXp(40);
        unlock(ACH_STORY);
        for (int i = 0; i < 3; i++) launchFirework(p.x + (i - 1) * 2.5, p.y + 1, p.z, i);
    }

    /** Camera atras do personagem: escolhida pelo jogador ou durante uma expressao. */
    public boolean outside() { return thirdPerson || p.emoteT > 0 || mini.on() && mini.kind == MiniGames.PETS || fair.ride[cur] == 2; }

    void resetFall() { fallStartY = p.y; }

    void mountUp(Mob m) { rideMount(m); }

    void leaveMount() {
        park.off(cur);
        Mob m = ridingBoat();
        if (m != null) dismount(m);
    }

    void freeSnowball() {
        boolean was = creative;
        int n = inv.count[selected], id = inv.id[selected];
        throwBall(Items.SNOWBALL);
        inv.id[selected] = id;
        inv.count[selected] = n;
    }

    private void musicTick(float dt) {
        if (discNow == 0) return;
        if (!world.loaded(discX, discZ) || world.get(discX, discY, discZ) != Blocks.MUSIC_BOX || (world.meta(discX, discY, discZ) & 7) != discNow) {
            discNow = 0;
            return;
        }
        double best = 1e9;
        for (int j = 0; j < players; j++) {
            Entity e = ps[j].e;
            best = Math.min(best, Math.sqrt((e.x - discX) * (e.x - discX) + (e.y - discY) * (e.y - discY) + (e.z - discZ) * (e.z - discZ)));
        }
        discVol = (float) Math.max(0, Math.min(1, (32 - best) / 24));
        noteTimer -= dt;
        if (noteTimer <= 0 && particlesOn && particles.size() < 280) {
            noteTimer = 0.7f;
            Particle q = new Particle();
            q.x = discX + 0.3 + rnd.nextFloat() * 0.4; q.y = discY + 1.1; q.z = discZ + 0.3 + rnd.nextFloat() * 0.4;
            q.vx = (rnd.nextFloat() - 0.5f) * 0.4f; q.vz = (rnd.nextFloat() - 0.5f) * 0.4f; q.vy = 0.8f;
            q.life = 1.4f; q.size = 0.16f; q.tile = Tex.NOTE; q.smoke = true;
            particles.add(q);
        }
    }

    private void useMusicBox() {
        int m = world.meta(hit.x, hit.y, hit.z) & 7, held = selectedItem();
        boolean here = discNow != 0 && discX == hit.x && discY == hit.y && discZ == hit.z;
        if (m == 0) {
            if (!Items.isDisc(held)) {
                say("Segure um disco e use na caixa de música");
                return;
            }
            m = held - Items.DISC + 1;
            world.setMeta(hit.x, hit.y, hit.z, m);
            if (!creative) inv.takeOne(selected);
        } else if (here) {
            spawnDrop(Items.DISC + m - 1, 1, 0, hit.x + 0.5, hit.y + 1.1, hit.z + 0.5);
            world.setMeta(hit.x, hit.y, hit.z, 0);
            discNow = 0;
            sfx(Audio.CLICK);
            return;
        }
        discNow = m;
        discX = hit.x; discY = hit.y; discZ = hit.z;
        discVol = 1;
        sfx(Audio.CLICK);
        say("♪ " + Items.DISC_NAME[m - 1] + "   (use de novo para tirar o disco)");
    }

    private static final int[] FIRE_TILE = {Tex.C_RED, Tex.C_BLUE, Tex.C_YELLOW, Tex.C_GREEN, Tex.C_WHITE};

    void launchFirework(double x, double y, double z, int color) {
        Arrow a = new Arrow(x, y, z, (rnd.nextFloat() - 0.5) * 1.5, 14, (rnd.nextFloat() - 0.5) * 1.5);
        a.kind = 4;
        a.color = ((color % FIRE_TILE.length) + FIRE_TILE.length) % FIRE_TILE.length;
        a.fuse = 1.0f + rnd.nextFloat() * 0.35f;
        arrows.add(a);
        sfx(Audio.FUSE);
    }

    /** Estouro de faiscas luminosas que caem devagar. */
    void burst(double x, double y, double z, int tile, int n, float speed) {
        for (int i = 0; i < n && particles.size() < 700; i++) {
            double u = rnd.nextDouble() * 2 - 1, a = rnd.nextDouble() * Math.PI * 2, h = Math.sqrt(1 - u * u);
            float v = speed * (0.7f + rnd.nextFloat() * 0.3f);
            Particle q = new Particle();
            q.x = x; q.y = y; q.z = z;
            q.vx = (float) (h * Math.cos(a)) * v; q.vy = (float) u * v; q.vz = (float) (h * Math.sin(a)) * v;
            q.life = 1.1f + rnd.nextFloat() * 0.6f;
            q.size = speed > 4 ? 0.22f : 0.12f;
            q.tile = i % 5 == 4 ? Tex.C_WHITE : tile;
            q.su = q.sv = 0.4f;
            q.kind = 4;
            particles.add(q);
        }
    }

    /** Foguete subindo; devolve true quando estourou. */
    private boolean fireworkTick(Arrow a, float dt) {
        a.x += a.vx * dt; a.y += a.vy * dt; a.z += a.vz * dt;
        a.pitch = (float) Math.PI / 2;
        if (particles.size() < 600) burst(a.x, a.y - 0.3, a.z, Tex.C_YELLOW, 1, 0.8f);
        boolean blocked = Blocks.SOLID[world.get((int) Math.floor(a.x), (int) Math.floor(a.y + 0.3), (int) Math.floor(a.z))];
        if (a.age < a.fuse && !blocked) return false;
        burst(a.x, a.y, a.z, FIRE_TILE[a.color], 90, 6.5f);
        sfx(Audio.FIREWORK);
        return true;
    }

    /** Lanca que parou: fica no chao para pegar de volta. */
    private void spearLand(Arrow a) {
        if (a.item != 0) spawnDrop(a.item, 1, a.wear, a.x - a.vx * 0.02, a.y + 0.1, a.z - a.vz * 0.02);
        a.item = 0;
    }

    private void throwSpear(int held) {
        double sp = 26;
        Arrow a = new Arrow(p.x + lookX() * 0.4, eyeY() - 0.1, p.z + lookZ() * 0.4, lookX() * sp, lookY() * sp + 1, lookZ() * sp);
        a.kind = 3;
        a.owner = cur;
        a.color = held == Items.SPEAR ? 0 : 1;
        a.bonus = Items.damage(held) * 1.3f * (headInWater() ? 1.4f : 1);
        if (!creative) {
            a.item = held;
            a.wear = inv.wearOf(selected) + 2;
            if (a.wear >= Items.maxDurability(held)) {
                a.item = 0;
                say(Items.name(held) + " vai quebrar neste arremesso");
            }
            inv.takeOne(selected);
        }
        arrows.add(a);
        swingT = 0;
        sfx(Audio.BOW);
    }

    /** Laco: 0/1 = preso ao jogador, 2 = amarrado num poste em (leashX, leashY, leashZ). */
    private boolean lasso(Mob m) {
        if (m.hostile() || m.type == Mob.VILLAGER || m.vehicle() || m.mini) {
            say("O laço só serve para animais");
            return true;
        }
        if (m.leash >= 0) {
            m.leash = -1;
            say("Animal solto");
        } else {
            m.leash = cur;
            say("Laçado! Ande para puxar. Use o laço numa cerca para amarrar");
        }
        m.fleeTime = 0;
        sfx(Audio.CLICK);
        return true;
    }

    private boolean tieHere() {
        int n = 0;
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.leash != cur) continue;
            m.leash = 2;
            m.leashX = hit.x + 0.5; m.leashY = hit.y + 0.8; m.leashZ = hit.z + 0.5;
            n++;
        }
        if (n > 0) {
            sfx(Audio.PLACE_WOOD);
            say(n == 1 ? "Animal amarrado na cerca" : n + " animais amarrados na cerca");
            return true;
        }
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.leash == 2 && Math.abs(m.leashX - hit.x - 0.5) < 0.1 && Math.abs(m.leashZ - hit.z - 0.5) < 0.1) {
                m.leash = cur;
                n++;
            }
        }
        say(n > 0 ? "Animal desamarrado: ele segue você" : "Lace um animal e depois use o laço na cerca");
        return true;
    }

    private void leashTick(Mob m, float dt) {
        if (m.leash < 0) return;
        double tx, ty, tz;
        if (m.leash == 2) {
            tx = m.leashX; ty = m.leashY; tz = m.leashZ;
            int b = world.get((int) Math.floor(tx), (int) Math.floor(ty), (int) Math.floor(tz));
            if (b != Blocks.FENCE && b != Blocks.STONE_WALL) {
                m.leash = -1;
                return;
            }
        } else {
            if (m.leash >= players) { m.leash = -1; return; }
            Entity e = ps[m.leash].e;
            tx = e.x; ty = e.y; tz = e.z;
        }
        double dx = tx - m.x, dz = tz - m.z, d = Math.sqrt(dx * dx + dz * dz);
        if (m.leash < 2 && d > 18) {
            m.leash = -1;
            sfx(Audio.TOOL_BREAK);
            say("O animal ficou longe demais e escapou do laço");
            return;
        }
        if (d <= 3) return;
        double v = Math.min(7, (d - 3) * 3 + 1);
        m.move(world, dx / d * v * dt, 0, dz / d * v * dt);
        if (m.hitH && (m.onGround || m.inWater)) m.vy = 8;
        m.yaw = (float) Math.atan2(-dx, -dz);
        m.walking = true;
    }

    /** 1 acenar, 2 comemorar, 3 dancar. */
    public void emote(int k) {
        if (dead || p.downT > 0) return;
        p.emote = k;
        p.emoteT = k == 3 ? 5f : 2.6f;
        if (k == 2) {
            burst(p.x, p.y + 2.2, p.z, Tex.C_YELLOW, 24, 3);
            sfx(Audio.XP);
        }
    }

    // ---------------------------------------------------------------- 3.7: lugares marcados
    public static final class Mark {
        public String name;
        public int x, y, z;
        public boolean show = true;
    }

    public final java.util.ArrayList<Mark> marks = new java.util.ArrayList<Mark>();
    public static final int MAX_MARKS = 12;
    public static final String[] MARK_NAMES = {"Casa", "Mina", "Vila", "Fazenda", "Portal", "Tesouro", "Caverna", "Naufrágio", "Construção", "Perigo", "Torre", "Altar"};
    private static final int[] MARK_COL = {0xFFFFD84A, 0xFFB0B8C8, 0xFFE0904A, 0xFF7CD848, 0xFFD070F0, 0xFFFFA020, 0xFF9080FF, 0xFF50C8F0, 0xFFF070A0, 0xFFFF5040, 0xFF60E0F0, 0xFFE0A040};

    public static int markColor(Mark m) {
        for (int i = 0; i < MARK_NAMES.length; i++) if (m.name.startsWith(MARK_NAMES[i])) return MARK_COL[i];
        return 0xFFFFFFFF;
    }

    public boolean addMark(String name) {
        if (marks.size() >= MAX_MARKS) return false;
        int n = 1;
        for (Mark m : marks) if (m.name.startsWith(name)) n++;
        Mark m = new Mark();
        m.name = n == 1 ? name : name + " " + n;
        for (Mark o : marks) if (o.name.equals(m.name)) m.name = name + " " + (++n);
        m.x = (int) Math.floor(p.x);
        m.y = (int) Math.floor(p.y);
        m.z = (int) Math.floor(p.z);
        marks.add(m);
        saveMarks();
        return true;
    }

    /** O lugar fica na mesma dimensao em que o jogador esta. */
    public boolean markHere(Mark m) { return WorldGen.isAbyss(m.x) == inAbyss(); }

    public void saveMarks() {
        if (dir == null || parkour) return;
        File f = new File(dir, "lugares.dat"), tmp = new File(dir, "lugares.dat.tmp");
        if (marks.isEmpty() && !f.exists()) return;
        DataOutputStream out = null;
        try {
            out = new DataOutputStream(new FileOutputStream(tmp));
            out.writeInt(1);
            out.writeInt(marks.size());
            for (Mark m : marks) {
                out.writeUTF(m.name);
                out.writeInt(m.x);
                out.writeInt(m.y);
                out.writeInt(m.z);
                out.writeBoolean(m.show);
            }
            out.close();
            out = null;
            replace(tmp, f);
        } catch (IOException e) {
            // os lugares antigos continuam no arquivo
        } finally {
            if (out != null) try { out.close(); } catch (IOException ignored) { }
        }
    }

    private void loadMarks() {
        File f = new File(dir, "lugares.dat");
        if (!f.exists()) return;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new FileInputStream(f));
            in.readInt();
            int n = Math.min(MAX_MARKS, in.readInt());
            for (int i = 0; i < n; i++) {
                Mark m = new Mark();
                m.name = in.readUTF();
                m.x = in.readInt();
                m.y = in.readInt();
                m.z = in.readInt();
                m.show = in.readBoolean();
                marks.add(m);
            }
        } catch (IOException e) {
            // so perde os lugares marcados
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    /** 0 primavera, 1 verao, 2 outono, 3 inverno; muda a cada 5 dias. */
    public int season() { return ((day() - 1) / SEASON_DAYS) % 4; }

    public static final int SEASON_DAYS = 5;
    public static final String[] SEASON_NAME = {"Primavera", "Verão", "Outono", "Inverno"};

    /** Lugar para a musica (codigos em Score.pool). */
    public int musicPlace() {
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.bigBoss() || m.type == Mob.BOSS && Math.hypot(m.x - p.x, m.z - p.z) < 30) return Score.BOSS_FIGHT;
        }
        if (mini.on() || trials.on()) return Score.MINIGAME;
        if (inAbyss()) return 3;
        if (parkour) return 0;
        int x = (int) Math.floor(p.x), z = (int) Math.floor(p.z);
        int[] v = world.gen.volcanoNear(x, z);
        if (v != null && Math.hypot(x - v[0], z - v[1]) < Lands.VR + 4) return 11;
        if (headInWater()) return 7;
        if (echoK > 0.3f) return 1;
        if (p.y > Lands.ISLE_Y - 4) return 10;
        if (!isNight()) {
            if (world.gen.isVillage(x >> 6, z >> 6)) return 8;
            for (int i = 0; i < village.homes.size(); i++) {
                Village.Home h = village.homes.get(i);
                if (Math.abs(h.x - x) + Math.abs(h.z - z) < 28) return 8;
            }
        }
        int b = biomeHere();
        if (b == WorldGen.SNOWY) return 2;
        if (rainLevel > 0.5f && b != WorldGen.DESERT) return 9;
        if (isNight()) return 0;
        return b == WorldGen.DESERT ? 4 : b == WorldGen.SAVANNA ? 5 : b == WorldGen.SWAMP || b == WorldGen.MUSHROOM ? 6 : 0;
    }

    private void breakBlock(boolean survival) {
        int b = hit.block;
        if (survival && Blocks.HARD[b] < 0) return;
        if (b == Blocks.BEDROCK) return;
        int held = selectedItem();
        boolean harvest = survival && !creative && canHarvest(b, held);
        if (survival && !creative && !harvest && Blocks.MIN_TIER[b] > 0) {
            int need = Blocks.MIN_TIER[b];
            say(need >= 3 ? "Precisa de picareta de ferro" : (need >= 2 ? "Precisa de picareta de pedra" : "Precisa de picareta"));
        }
        sfx(Audio.breakFor(b));
        p.rumble = Math.max(p.rumble, 28);
        burst(b, hit.x, hit.y, hit.z);
        fortune = Items.isTool(held) ? inv.ench(selected, 1) : 0;
        if (Items.toolType(held) == Blocks.TOOL_SWORD) fortune = 0;
        removeBlock(hit.x, hit.y, hit.z, harvest);
        fortune = 0;
        if (survival && !creative) {
            if (Blocks.isCrop(b) && (hit.meta & 7) >= 7 || b == Blocks.MELON || b == Blocks.PUMPKIN) album.event(Album.HARVEST, 1);
            if (harvest && Blocks.NAME[b].startsWith("Minério")) album.event(Album.ORE, 1);
            if (Blocks.NAME[b].startsWith("Tronco")) album.event(Album.LOG, 1);
        }
        if (harvest) {
            if (b == Blocks.COAL_ORE) addXp(1);
            else if (b == Blocks.IRON_ORE) addXp(2);
            else if (b == Blocks.GOLD_ORE) addXp(3);
            else if (b == Blocks.COPPER_ORE) addXp(1);
            else if (b == Blocks.DIAMOND_ORE) addXp(7);
            else if (b == Blocks.EMERALD_ORE) addXp(7);
        }
        if (b == Blocks.SPAWNER && !creative) {
            addXp(25);
            unlock(ACH_DUNGEON);
            say("Gerador destruído!");
        }
        if (survival && !creative && Items.maxDurability(held) > 0 && Items.toolType(held) != Blocks.TOOL_NONE
                && Blocks.HARD[b] > 0) wearHeld(Items.toolType(held) == Blocks.TOOL_SWORD ? 2 : 1);
    }

    /** Pedacinhos do bloco quebrado. */
    private void burst(int b, int x, int y, int z) {
        if (!particlesOn || b <= 0 || b >= Blocks.COUNT) return;
        int tile = Blocks.SHAPE[b] == Blocks.S_CROSS || b == Blocks.TORCH ? Blocks.TOP[b] : Blocks.SIDE[b];
        if (Blocks.grassy(b)) tile = Tex.DIRT;
        for (int i = 0; i < 12 && particles.size() < 300; i++) {
            Particle q = new Particle();
            q.x = x + 0.2 + rnd.nextFloat() * 0.6;
            q.y = y + 0.2 + rnd.nextFloat() * 0.6;
            q.z = z + 0.2 + rnd.nextFloat() * 0.6;
            q.vx = (rnd.nextFloat() - 0.5f) * 3f;
            q.vz = (rnd.nextFloat() - 0.5f) * 3f;
            q.vy = 1.5f + rnd.nextFloat() * 2.5f;
            q.life = 0.6f + rnd.nextFloat() * 0.5f;
            q.size = 0.1f + rnd.nextFloat() * 0.06f;
            q.tile = tile;
            q.su = rnd.nextInt(3) * 0.25f;
            q.sv = rnd.nextInt(3) * 0.25f;
            particles.add(q);
        }
    }

    private void dyingTick(float dt) {
        for (int i = dyingMobs.size() - 1; i >= 0; i--) {
            Mob m = dyingMobs.get(i);
            m.deathAnim += dt;
            m.vy = Math.max(m.vy - 26 * dt, -20);
            m.vx *= Math.max(0, 1 - dt * 4);
            m.vz *= Math.max(0, 1 - dt * 4);
            m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
            if (m.deathAnim >= 0.9f) {
                dyingMobs.remove(i);
                for (int k = 0; k < 8 && particlesOn && particles.size() < 300; k++) {
                    Particle q = new Particle();
                    q.x = m.x + (rnd.nextFloat() - 0.5f) * m.w * 1.6f;
                    q.y = m.y + rnd.nextFloat() * 0.6f;
                    q.z = m.z + (rnd.nextFloat() - 0.5f) * m.w * 1.6f;
                    q.vx = (rnd.nextFloat() - 0.5f) * 0.8f;
                    q.vz = (rnd.nextFloat() - 0.5f) * 0.8f;
                    q.vy = 0.6f + rnd.nextFloat() * 0.5f;
                    q.life = 0.7f + rnd.nextFloat() * 0.4f;
                    q.size = 0.3f;
                    q.tile = Tex.SMOKE;
                    q.smoke = true;
                    particles.add(q);
                }
            }
        }
    }

    private void updateParticles(float dt) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle q = particles.get(i);
            q.life -= dt;
            if (q.life <= 0) {
                particles.remove(i);
                continue;
            }
            if (q.kind > 0) {
                q.phase += dt;
                if (q.kind == 1) {          // folha: desce balancando e pousa
                    q.vx = (float) Math.sin(q.phase * 2.4f) * 0.7f;
                    q.vz = (float) Math.cos(q.phase * 1.7f) * 0.4f;
                    if (Blocks.SOLID[world.get((int) Math.floor(q.x), (int) Math.floor(q.y - 0.05), (int) Math.floor(q.z))]) {
                        q.vx = q.vy = q.vz = 0;
                        q.life = Math.min(q.life, 0.8f);
                    }
                } else if (q.kind == 2) {   // vaga-lume: passeia sem rumo
                    q.vx = (float) Math.sin(q.phase * 0.9f) * 0.5f;
                    q.vz = (float) Math.cos(q.phase * 0.7f + 1) * 0.5f;
                    q.vy = (float) Math.sin(q.phase * 1.6f) * 0.25f;
                } else if (q.kind == 4) {   // faisca de fogo de artificio
                    float k = Math.max(0, 1 - 1.6f * dt);
                    q.vx *= k; q.vz *= k;
                    q.vy = q.vy * k - 2.2f * dt;
                } else {                    // bolha: sobe ate a superficie
                    q.vx = (float) Math.sin(q.phase * 5) * 0.15f;
                    if (!Blocks.wet(world.get((int) Math.floor(q.x), (int) Math.floor(q.y + 0.1), (int) Math.floor(q.z)))) q.life = 0;
                }
                q.y += q.vy * dt;
            } else if (q.smoke) {
                q.size += dt * 0.12f;
            } else {
                q.vy -= 16 * dt;
                double ny = q.y + q.vy * dt;
                if (Blocks.SOLID[world.get((int) Math.floor(q.x), (int) Math.floor(ny), (int) Math.floor(q.z))]) {
                    q.vy = 0;
                    q.vx *= 0.6f;
                    q.vz *= 0.6f;
                    ny = q.y;
                }
                q.y = ny;
            }
            if (q.smoke) q.y += q.vy * dt;
            q.x += q.vx * dt;
            q.z += q.vz * dt;
        }
    }

    /** Escudo na mao esquerda defende quando a mao direita nao tem outro uso (vazia, ferramenta ou arma). */
    public boolean offhandGuard() {
        if (inv.id[Inventory.OFFHAND] != Items.SHIELD) return false;
        int h = selectedItem();
        return h == 0 || Items.isTool(h);
    }

    private void wearShield(int amount) {
        if (selectedItem() == Items.SHIELD) {
            wearHeld(amount);
            return;
        }
        if (inv.wear(Inventory.OFFHAND, amount)) {
            sfx(Audio.TOOL_BREAK);
            say("Escudo quebrou!");
        }
    }

    /** 3.6: acabou o item da mao: puxa outra pilha igual da mochila. */
    private boolean refill(int id) {
        if (creative || id == 0 || inv.id[selected] != 0) return false;
        for (int i = 9; i < Inventory.MAIN; i++)
            if (inv.id[i] == id) {
                inv.swap(i, selected);
                return true;
            }
        return false;
    }

    private void wearHeld(int amount) {
        int id = inv.id[selected];
        // encantado gasta menos
        int e = inv.ench(selected);
        if (e > 0 && rnd.nextInt((inv.enchType(selected) == 2 ? 2 * e : e) + 1) != 0) return;
        if (inv.wear(selected, amount)) {
            sfx(Audio.TOOL_BREAK);
            say(Items.name(id) + " quebrou!" + (refill(id) ? " Peguei outra da mochila" : ""));
        }
    }

    // ---------------------------------------------------------------- usar / colocar
    private void useItem(int held) {
        if (dead) return;
        if (hasHit && targetMob == null && (hit.block == Blocks.AQUARIUM || hit.block == Blocks.GIFT || hit.block == Blocks.CAKE
                || hit.block >= Blocks.ZIP_POST && hit.block <= Blocks.TROPHY_FAMILY && Blocks.usable(hit.block)
                || hit.block >= Blocks.COASTER && hit.block <= Blocks.SKY_LIGHT && Blocks.usable(hit.block) && !(hit.block == Blocks.COASTER_POST && held == Blocks.COASTER_POST)
                || hit.block == Blocks.VOLC_GEM || hit.block == Blocks.VOLC_CORE || hit.block == Blocks.CANVAS || hit.block == Blocks.PLAQUE || hit.block == Blocks.STALL) && interact()) return;
        if (held == Items.FISHING_ROD) {
            useRod();
            return;
        }
        if (held == Items.LASSO) {
            if (targetMob != null) {
                lasso(targetMob);
                if (targetMob.leash == cur) unlock(ACH_LASSO);
            } else if (hasHit && (hit.block == Blocks.FENCE || hit.block == Blocks.STONE_WALL)) tieHere();
            else say("Mire num animal para laçar");
            return;
        }
        if (Items.isSpear(held) && !(hasHit && Blocks.usable(hit.block)) && (targetMob == null || targetMob.hostile() || targetMob.aquatic())) {
            throwSpear(held);
            return;
        }
        if (targetMob != null && useOnMob(targetMob, held)) return;
        if (targetMob != null && feedAnimal(targetMob, held)) return;
        if (!(hasHit && Blocks.usable(hit.block)) && (adv.useItem(held) || twin.useItem(held))) return;
        if (hasHit && hit.block == Blocks.SINK && interact()) return;
        if (useSpecial(held)) return;
        if (held == Items.IGNITER) {
            if (!hasHit) return;
            int ax = hit.x + hit.nx, ay = hit.y + hit.ny, az = hit.z + hit.nz;
            if (lightPortal(ax, ay, az)) {
                sfx(Audio.FUSE);
                say("O portal se abriu! Fique dentro dele para atravessar");
            } else say("Monte uma moldura de pedra rúnica (2 de largura e 3 de altura por dentro) e acenda dentro");
            return;
        }
        // interagir com o bloco mirado tem prioridade
        if (hasHit && Blocks.usable(hit.block) && interact()) return;

        if (Items.isFirework(held)) {
            double fx = hasHit ? hit.x + 0.5 + hit.nx : p.x + lookX(), fz = hasHit ? hit.z + 0.5 + hit.nz : p.z + lookZ();
            launchFirework(fx, hasHit ? hit.y + 0.6 + hit.ny : p.y + 1.6, fz, held - Items.FIREWORK);
            if (!creative) inv.takeOne(selected);
            return;
        }
        if (Items.cropOf(held) != 0 && hasHit && hit.block == Blocks.FARMLAND
                && world.get(hit.x, hit.y + 1, hit.z) == Blocks.AIR) {
            world.set(hit.x, hit.y + 1, hit.z, Items.cropOf(held), 0);
            crops.add(key(hit.x, hit.y + 1, hit.z));
            album.event(Album.PLANT, 1);
            skills.gain(Skills.CARER, 1);
            sfx(Audio.STEP_SOFT);
            if (!creative) inv.takeOne(selected);
            return;
        }
        if (held == Items.MELON_SEEDS || held == Items.PUMPKIN_SEEDS) {
            say("Plante em terra arada (use a enxada)");
            return;
        }
        int foodV = Items.food(held);
        if (foodV > 0) {
            if (creative) return;
            if (this.food >= 20 && held != Items.GOLDEN_APPLE) {
                say("Você está sem fome");
                return;
            }
            // comer leva um instante: a comida vai a boca com farelos e som, depois enche a fome
            if (eatTime <= 0) {
                eatTime = 0.001f;
                eatItem = held;
                eatSlot = selected;
            }
            return;
        }
        if (held == Items.BOW) {
            shoot();
            return;
        }
        if (held == Items.SNOWBALL || held == Items.EGG) {
            throwBall(held);
            return;
        }
        if (held == Items.GLIDER) {
            say("Pule de um lugar alto com a asa-delta na mão: ela abre sozinha");
            return;
        }
        useRest(held);
    }

    /** Duracao de uma mordida completa. */
    public static final float EAT_TIME = 1.0f;
    public float eatTime;
    public int eatItem, eatSlot;

    private void eatTick(float dt) {
        if (eatTime <= 0) return;
        if (selected != eatSlot || inv.id[selected] != eatItem || dead || openUi != UI_NONE) {
            eatTime = 0;
            return;
        }
        float before = eatTime;
        eatTime += dt;
        if ((int) (before / 0.27f) != (int) (eatTime / 0.27f)) {
            sfx(Audio.EAT);
            if (particlesOn) {
                double lx = lookX(), ly = lookY(), lz = lookZ();
                for (int k = 0; k < 4 && particles.size() < 300; k++) {
                    Particle q = new Particle();
                    q.x = p.x + lx * 0.45 + (rnd.nextFloat() - 0.5f) * 0.2f;
                    q.y = eyeY() - 0.25 + ly * 0.3;
                    q.z = p.z + lz * 0.45 + (rnd.nextFloat() - 0.5f) * 0.2f;
                    q.vx = (float) (lx * 1.2 + (rnd.nextFloat() - 0.5f));
                    q.vz = (float) (lz * 1.2 + (rnd.nextFloat() - 0.5f));
                    q.vy = 1.2f + rnd.nextFloat();
                    q.life = 0.5f;
                    q.size = 0.07f;
                    q.tile = Items.icon(eatItem);
                    q.su = rnd.nextInt(3);
                    q.sv = rnd.nextInt(3);
                    particles.add(q);
                }
            }
        }
        if (eatTime >= EAT_TIME) {
            eatTime = 0;
            finishEat(eatItem);
        }
    }

    private void finishEat(int held) {
        int foodV = Items.food(held);
        {
            this.food = Math.min(20, this.food + foodV);
            album.event(Album.EAT, 1);
            if (held == Items.GOLDEN_APPLE) p.health = Math.min(p.maxHealth, p.health + 8);
            int carer = skills.has(Skills.CARER);
            if (carer > 0) {
                this.food = Math.min(20, this.food + carer);
                p.health = Math.min(p.maxHealth, p.health + carer);
            }
            inv.takeOne(selected);
            if (held >= Items.DISH && held < Items.DISH + Kitchen.DISH.length) {
                sfx(Audio.EAT);
                kitchen.eaten(held - Items.DISH);
                return;
            }
            if (held == Items.PUFFERFISH) {
                // baiacu faz mal: perde vida e fica lento um tempo
                p.health = Math.max(1, p.health - 4);
                p.slowTime = Math.max(p.slowTime, 8);
                sfx(Audio.HURT);
                say("Ui! Baiacu faz mal...");
                return;
            }
            if (held == Items.BUCKET_MILK) {
                p.slowTime = 0;
                if (inv.id[selected] == 0) {
                    inv.id[selected] = Items.BUCKET;
                    inv.count[selected] = 1;
                } else inv.add(Items.BUCKET, 1);
            }
            sfx(Audio.EAT);
            say("Nham!");
        }
    }

    private void useRest(int held) {
        if (Items.isArmor(held)) {
            int slot = Inventory.ARMOR0 + Items.armorPiece(held);
            inv.swap(selected, slot);
            sfx(Audio.PLACE);
            say(held == Items.MASK ? "Máscara: enxerga mais longe e tem mais ar embaixo d'água"
                    : held == Items.FLIPPERS ? "Nadadeiras: nada bem mais rápido" : Items.name(held) + " equipado");
            return;
        }
        // 4.3: o que nao tem uso na mao (esmeralda, diamante, barras...) e jogado para a frente
        if (held != 0 && !Items.isBlock(held) && held != Items.SEEDS && Items.maxStack(held) > 1) {
            throwSlot(selected, false);
            return;
        }
        if (!hasHit) return;
        if (held == Items.HOE) {
            if ((Blocks.grassy(hit.block) || hit.block == Blocks.DIRT) && Blocks.replaceable(world.get(hit.x, hit.y + 1, hit.z))
                    && !Blocks.wet(world.get(hit.x, hit.y + 1, hit.z))) {
                if (world.get(hit.x, hit.y + 1, hit.z) == Blocks.TALL_GRASS) world.set(hit.x, hit.y + 1, hit.z, Blocks.AIR);
                world.set(hit.x, hit.y, hit.z, Blocks.FARMLAND);
                sfx(Audio.STEP_SOFT);
                if (!creative) wearHeld(1);
            }
            return;
        }
        if (held == Items.SEEDS) {
            if (hit.block == Blocks.FARMLAND && world.get(hit.x, hit.y + 1, hit.z) == Blocks.AIR) {
                world.set(hit.x, hit.y + 1, hit.z, Blocks.WHEAT, 0);
                crops.add(key(hit.x, hit.y + 1, hit.z));
                album.event(Album.PLANT, 1);
                sfx(Audio.STEP_SOFT);
                if (!creative) inv.takeOne(selected);
            } else say("Plante em terra arada (use a enxada)");
            return;
        }
        if (!Items.placeable(held)) return;
        beginEdit();
        place(held);
        endEdit();
    }

    // ---------------------------------------------------------------- 2.6: itens especiais
    /** Primeiro liquido na direcao do olhar (ate 5 blocos), parando em bloco solido. */
    private int[] liquidAhead() {
        double ox = p.x, oy = eyeY(), oz = p.z, lx = lookX(), ly = lookY(), lz = lookZ();
        for (double t = 0.2; t < 5; t += 0.1) {
            int x = (int) Math.floor(ox + lx * t), y = (int) Math.floor(oy + ly * t), z = (int) Math.floor(oz + lz * t);
            int b = world.get(x, y, z);
            if (Blocks.liquid(b)) return new int[]{x, y, z, b};
            if (Blocks.SOLID[b]) return null;
        }
        return null;
    }

    /** Lava encostada em agua vira pedra (pedregulho). */
    private void lavaMeetsWater(int x, int y, int z) {
        int[][] d = {{0, 0, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        boolean water = false, lava = false;
        for (int[] o : d) {
            int b = world.get(x + o[0], y + o[1], z + o[2]);
            if (Blocks.wet(b)) water = true;
            if (b == Blocks.LAVA) lava = true;
        }
        if (!water || !lava) return;
        for (int[] o : d)
            if (world.get(x + o[0], y + o[1], z + o[2]) == Blocks.LAVA) world.set(x + o[0], y + o[1], z + o[2], Blocks.COBBLE);
        sfx(Audio.FUSE);
        say("A lava esfriou e virou pedra");
    }

    private boolean useSpecial(int held) {
        if (held == Items.BOTTLE) {
            int[] l = liquidAhead();
            if (l == null || l[3] != Blocks.WATER) {
                say("Mire na água para encher o frasco");
                return true;
            }
            giveReplacing(Items.BOTTLE_WATER);
            sfx(Audio.SPLASH);
            return true;
        }
        if (Items.isPotion(held)) {
            drinkPotion(held);
            return true;
        }
        if (!(hasHit && Blocks.usable(hit.block)) && lands.useItem(held)) return true;
        if (held == Items.SUBMARINE) {
            int[] w = liquidAhead();
            if (w == null || w[3] != Blocks.WATER) {
                say("Mire na água para colocar o submarino");
                return true;
            }
            Mob v = new Mob(Mob.SUBMARINE, w[0] + 0.5, w[1] - 0.3, w[2] + 0.5);
            v.yaw = p.yaw;
            if (!v.boxFree(world, v.x, v.y, v.z)) v.y = w[1] + 0.3;
            if (!v.boxFree(world, v.x, v.y, v.z)) {
                say("Aqui está raso. Procure água mais funda");
                return true;
            }
            mobs.add(v);
            if (!creative) inv.takeOne(selected);
            sfx(Audio.SPLASH);
            say("Aperte usar para entrar" + (players > 1 ? ". Cabem os dois!" : ""));
            return true;
        }
        if (held == Items.BALLOON || held == Items.CAR) {
            if (!hasHit) {
                say("Mire no chão para colocar");
                return true;
            }
            Mob v = new Mob(held == Items.CAR ? Mob.CAR : Mob.BALLOON, hit.x + 0.5 + hit.nx * 1.2, hit.y + (hit.ny > 0 ? 1.02 : 0.02), hit.z + 0.5 + hit.nz * 1.2);
            v.yaw = p.yaw;
            if (!v.boxFree(world, v.x, v.y, v.z)) {
                say("Precisa de um lugar aberto");
                return true;
            }
            mobs.add(v);
            if (!creative) inv.takeOne(selected);
            sfx(Audio.PLACE_WOOD);
            say("Aperte usar para entrar" + (players > 1 ? ". Cabem os dois!" : ""));
            return true;
        }
        if (held == Items.MINECART) {
            if (!hasHit || !Blocks.isRail(hit.block)) {
                say("Coloque o vagonete num trilho");
                return true;
            }
            Mob cart = new Mob(Mob.MINECART, hit.x + 0.5, hit.y + 0.05, hit.z + 0.5);
            int rm = world.meta(hit.x, hit.y, hit.z) & 7;
            cart.yaw = rm == 1 ? (float) (Math.PI / 2) : 0;
            mobs.add(cart);
            if (!creative) inv.takeOne(selected);
            sfx(Audio.PLACE_HARD);
            say("Aperte usar no vagonete para entrar");
            return true;
        }
        if (held == Items.BUCKET) {
            int[] l = liquidAhead();
            if (l == null) {
                say("Mire na água ou na lava");
                return true;
            }
            world.set(l[0], l[1], l[2], Blocks.AIR);
            int full = l[3] == Blocks.WATER ? Items.BUCKET_WATER : Items.BUCKET_LAVA;
            if (!creative) {
                inv.takeOne(selected);
                if (inv.id[selected] == 0) inv.id[selected] = full;
                else if (inv.add(full, 1) > 0) spawnDrop(full, 1, 0, p.x, p.y + 1, p.z);
                if (inv.id[selected] == full) inv.count[selected] = 1;
            }
            sfx(Audio.SPLASH);
            return true;
        }
        if (held == Items.BUCKET_WATER || held == Items.BUCKET_LAVA) {
            int x, y, z;
            if (hasHit) {
                boolean rep = Blocks.replaceable(hit.block) && !Blocks.liquid(hit.block);
                x = rep ? hit.x : hit.x + hit.nx;
                y = rep ? hit.y : hit.y + hit.ny;
                z = rep ? hit.z : hit.z + hit.nz;
            } else {
                int[] l = liquidAhead();
                if (l == null) return true;
                x = l[0]; y = l[1] + 1; z = l[2];
            }
            if (y < 1 || y >= Chunk.H || !Blocks.replaceable(world.get(x, y, z))) return true;
            world.set(x, y, z, held == Items.BUCKET_WATER ? Blocks.WATER : Blocks.LAVA);
            lavaMeetsWater(x, y, z);
            if (!creative) {
                inv.id[selected] = Items.BUCKET;
                inv.count[selected] = 1;
                inv.dmg[selected] = 0;
            }
            sfx(Audio.SPLASH);
            return true;
        }
        if (held == Items.BOAT) {
            int[] l = liquidAhead();
            if (l == null || l[3] != Blocks.WATER) {
                say("Coloque o barco na água");
                return true;
            }
            int y = l[1];
            while (y + 1 < Chunk.H && Blocks.wet(world.get(l[0], y + 1, l[2]))) y++;
            Mob b = new Mob(Mob.BOAT, l[0] + 0.5, y + 0.6, l[2] + 0.5);
            b.yaw = p.yaw;
            mobs.add(b);
            if (!creative) inv.takeOne(selected);
            sfx(Audio.PLACE);
            say("Aperte usar no barco para embarcar");
            return true;
        }
        if (held == Items.TOTEM) {
            if (creative) {
                say("O Guardião só aparece na Sobrevivência");
                return true;
            }
            for (int i = 0; i < mobs.size(); i++)
                if (mobs.get(i).type == Mob.BOSS) {
                    say("O Guardião já está aqui!");
                    return true;
                }
            double bx = p.x + lookX() * 8, bz = p.z + lookZ() * 8;
            int top = world.top((int) Math.floor(bx), (int) Math.floor(bz));
            if (top < 0) return true;
            Mob boss = new Mob(Mob.BOSS, Math.floor(bx) + 0.5, top + 1, Math.floor(bz) + 0.5);
            boss.yaw = p.yaw + (float) Math.PI;
            mobs.add(boss);
            inv.takeOne(selected);
            sfx(Audio.SHADOW);
            say("O Guardião das Sombras despertou!");
            return true;
        }
        return false;
    }

    /** Usar algo numa criatura: tosar, domar, embarcar, negociar, sentar o cachorro. */
    private boolean useOnMob(Mob m, int held) {
        if (p.sneaking && m.careable() && m.box == null) {
            careMob = m;
            openUi = UI_CARE;
            sfx(Audio.CLICK);
            return true;
        }
        switch (m.type) {
            case Mob.COW:
            case Mob.GOAT:
                if (held != Items.BUCKET || m.baby) return false;
                inv.takeOne(selected);
                if (inv.id[selected] == 0) {
                    inv.id[selected] = Items.BUCKET_MILK;
                    inv.count[selected] = 1;
                } else if (inv.add(Items.BUCKET_MILK, 1) > 0) spawnDrop(Items.BUCKET_MILK, 1, 0, p.x, p.y + 1, p.z);
                sfx(voice(m.type));
                say("Balde de leite!");
                return true;
            case Mob.HORSE:
            case Mob.LLAMA:
            case Mob.DONKEY:
            case Mob.CAMEL: {
                if (m.baby) return false;
                if (!m.tamed) {
                    boolean ok = held == Items.WHEAT_ITEM || (held == Items.APPLE && m.type != Mob.LLAMA)
                            || (held == Blocks.CACTUS && m.type == Mob.CAMEL);
                    if (!ok) {
                        say(m.type == Mob.CAMEL ? "Dê cacto ou trigo para domar o camelo"
                                : m.type == Mob.LLAMA ? "Dê trigo para domar a lhama"
                                : "Dê maçã ou trigo para domar " + mountName(m.type));
                        return true;
                    }
                    if (!creative) inv.takeOne(selected);
                    if (creative || rnd.nextFloat() < 0.35f) {
                        m.tamed = true;
                        hearts(m);
                        say("Você domou " + mountName(m.type) + "! Use uma sela para montar");
                    } else {
                        say("Ainda está arisco... tente de novo");
                        smokeAt(m);
                    }
                    sfx(Audio.HORSE);
                    return true;
                }
                if (!m.saddled) {
                    if (held != Items.SADDLE) {
                        if (held == Blocks.CHEST && m.chestMount() && m.box == null) break;
                        say("Coloque uma sela para montar");
                        return held != breedFood(m.type);
                    }
                    if (!creative) inv.takeOne(selected);
                    m.saddled = true;
                    sfx(Audio.PLACE_WOOD);
                    say("Sela colocada! Use de novo para montar");
                    return true;
                }
                if (m.chestMount() && held == Blocks.CHEST && m.box == null) break;
                if (m.chestMount() && m.box != null && p.sneaking) {
                    openContainer = m.box;
                    openUi = UI_CHEST;
                    sfx(Audio.CHEST);
                    return true;
                }
                if (held == breedFood(m.type) && m.breedCd <= 0 && m.loveTime <= 0) return false;
                rideMount(m);
                return true;
            }
            case Mob.CAT:
                if (!m.tamed) {
                    if (held != Items.FISH_RAW && held != Items.FISH_COOKED) {
                        say("Gatos gostam de peixe");
                        return true;
                    }
                    if (!creative) inv.takeOne(selected);
                    if (creative || rnd.nextFloat() < 0.4f) {
                        m.tamed = true;
                        m.owner = cur;
                        hearts(m);
                        say("O gato agora é seu! Os estourões têm medo dele");
                    } else {
                        say("O gato desconfiou... tente de novo");
                        smokeAt(m);
                    }
                    sfx(Audio.CAT);
                    return true;
                }
                petCommand(m, "O gato");
                sfx(Audio.CAT);
                return true;
            case Mob.PARROT:
                if (!m.tamed) {
                    if (held != Items.SEEDS && held != Items.MELON_SEEDS) {
                        say("Papagaios gostam de sementes");
                        return true;
                    }
                    if (!creative) inv.takeOne(selected);
                    if (creative || rnd.nextFloat() < 0.35f) {
                        m.tamed = true;
                        m.owner = cur;
                        hearts(m);
                        say("O papagaio agora voa com você!");
                    } else {
                        say("O papagaio desconfiou... tente de novo");
                        smokeAt(m);
                    }
                    sfx(Audio.CHICKEN);
                    return true;
                }
                petCommand(m, "O papagaio");
                return true;
            case Mob.BOAT:
                ridePlayerBoat(m);
                return true;
            case Mob.SKYLING:
                return lands.feed(m);
            case Mob.SUBMARINE:
            case Mob.BALLOON:
            case Mob.CAR:
                board(m);
                return true;
            case Mob.MINECART:
                if (m.rider >= 0) return true;
                m.rider = cur;
                p.x = m.x;
                p.z = m.z;
                p.y = m.y + 0.35;
                sfx(Audio.PLACE_HARD);
                say("No vagonete! Ande para empurrar, agache ou pule para sair");
                return true;
            case Mob.VILLAGER:
                if (m.sleeping) {
                    say("Zzz... o morador está dormindo. Volte de dia");
                    return true;
                }
                tradeMob = m;
                openUi = UI_TRADE;
                sfx(Audio.CLICK);
                return true;
            case Mob.SHEEP:
                if (held != Items.SHEARS) return false;
                if (m.sheared || m.baby) {
                    say("Essa ovelha ainda não tem lã");
                    return true;
                }
                m.sheared = true;
                m.regrow = 120 + rnd.nextFloat() * 60;
                spawnDrop(Blocks.WOOL + m.color, 1 + rnd.nextInt(3), 0, m.x, m.y + 0.8, m.z);
                sfx(Audio.STEP_SOFT);
                if (!creative) wearHeld(1);
                unlock(ACH_WOOL);
                return true;
            case Mob.DOG:
                if (!m.tamed) {
                    if (held != Items.BONE) {
                        say("Cachorros gostam de osso");
                        return true;
                    }
                    if (!creative) inv.takeOne(selected);
                    if (rnd.nextFloat() < 0.4f || creative) {
                        m.tamed = true;
                        m.owner = cur;
                        m.health = m.maxHealth;
                        hearts(m);
                        say("Você ganhou um amigo!");
                        sfx(Audio.DOG);
                        unlock(ACH_DOG);
                    } else {
                        say("Ele cheirou o osso... tente de novo");
                        smokeAt(m);
                    }
                    return true;
                }
                if (held == Items.MEAT_RAW || held == Items.MEAT_COOKED || held == Items.BONE) {
                    if (m.health >= m.maxHealth) {
                        say("Ele está bem alimentado");
                        return true;
                    }
                    m.health = Math.min(m.maxHealth, m.health + 6);
                    if (!creative) inv.takeOne(selected);
                    hearts(m);
                    return true;
                }
                petCommand(m, "O cachorro");
                sfx(Audio.DOG);
                return true;
        }
        // bau na lhama domada
        if (m.chestMount() && m.tamed && held == Blocks.CHEST && m.box == null) {
            if (!creative) inv.takeOne(selected);
            m.box = new Container(Blocks.CHEST, 0, -1, 0);
            sfx(Audio.PLACE_WOOD);
            say("Baú na lhama! Agache e use para abrir");
            return true;
        }
        return false;
    }

    /** Tochas e lanternas perto do jogador: fumaca e faiscas subindo. */
    private final int[] fireSpots = new int[3 * 64];
    private int fireCount;
    private float fireScan;

    private final int[] lavaSpots = new int[3 * 24];
    private int lavaCount;

    private Particle fx(int kind, double x, double y, double z, float vy, float life, float size, int tile) {
        Particle q = new Particle();
        q.kind = kind;
        q.x = x; q.y = y; q.z = z;
        q.vy = vy;
        q.life = life;
        q.size = size;
        q.tile = tile;
        q.phase = rnd.nextFloat() * 6;
        particles.add(q);
        return q;
    }

    /** 3.6: folhas caindo, vaga-lumes, bolhas e respingos de chuva em volta do jogador. */
    private void ambientFx(float dt) {
        if (particles.size() > 200) return;
        // 3.9: espuma e barulho no pe das cachoeiras (sorteia alguns pontos por quadro)
        for (int k = 0; k < 40; k++) {
            int x = (int) Math.floor(p.x) + rnd.nextInt(25) - 12, y = (int) Math.floor(p.y) + rnd.nextInt(13) - 8, z = (int) Math.floor(p.z) + rnd.nextInt(25) - 12;
            if (world.get(x, y, z) != Blocks.FLOW || world.meta(x, y, z) < 8 || world.get(x, y - 1, z) == Blocks.FLOW || world.get(x, y - 1, z) == Blocks.AIR) continue;
            splash(x + 0.5, y + 0.15, z + 0.5, 7);
            if (rnd.nextFloat() < 0.4f) sfx(Audio.SWIM);
            break;
        }
        if (headInWater()) {
            if (rnd.nextFloat() < dt * 5)
                fx(3, p.x + lookX() * 0.7 + (rnd.nextFloat() - 0.5) * 0.7, eyeY() - 0.35, p.z + lookZ() * 0.7 + (rnd.nextFloat() - 0.5) * 0.7,
                        1.3f, 4, 0.06f + rnd.nextFloat() * 0.06f, Tex.BUBBLE);
            // colunas de bolhas nas anemonas: mostram de longe onde da para respirar
            for (int i = 0; i < 60; i++) {
                int x = (int) Math.floor(p.x) + rnd.nextInt(17) - 8, y = (int) Math.floor(p.y) + rnd.nextInt(9) - 5, z = (int) Math.floor(p.z) + rnd.nextInt(17) - 8;
                if (y > 0 && world.get(x, y, z) == Blocks.ANEMONE)
                    fx(3, x + 0.2 + rnd.nextFloat() * 0.6, y + 0.9, z + 0.2 + rnd.nextFloat() * 0.6, 1.4f, 5, 0.1f, Tex.BUBBLE);
            }
            return;
        }
        if (inAbyss()) return;
        // folhas: sorteia posicoes na copa das arvores proximas
        int tries = (int) (dt * 300) + 1;
        for (int i = 0; i < tries; i++) {
            int x = (int) Math.floor(p.x) + rnd.nextInt(21) - 10, y = (int) Math.floor(p.y) + rnd.nextInt(9), z = (int) Math.floor(p.z) + rnd.nextInt(21) - 10;
            if (y < 1 || y >= Chunk.H || world.get(x, y, z) != Blocks.LEAVES || world.get(x, y - 1, z) != Blocks.AIR) continue;
            if (rnd.nextFloat() < 0.35f)
                fx(1, x + rnd.nextFloat(), y - 0.1, z + rnd.nextFloat(), -0.9f, 7, 0.13f, Tex.LEAF);
        }
        int bio = world.gen.biome((int) Math.floor(p.x), (int) Math.floor(p.z));
        boolean cold = bio == WorldGen.SNOWY, dry = bio == WorldGen.DESERT;
        if (daylight() < 0.4f && !raining && !cold && !dry && rnd.nextFloat() < dt * 2.5f) {
            int x = (int) Math.floor(p.x) + rnd.nextInt(19) - 9, z = (int) Math.floor(p.z) + rnd.nextInt(19) - 9, t = world.top(x, z);
            if (t > 0 && Math.abs(t - p.y) < 8 && Blocks.grassy(world.get(x, t, z)))
                fx(2, x + 0.5, t + 1.4 + rnd.nextFloat() * 1.4, z + 0.5, 0, 7, 0.09f, Tex.FIREFLY);
        }
        if (rainLevel > 0.3f && !cold && !dry)
            for (int i = 0; i < 2; i++) {
                if (rnd.nextFloat() > dt * 25) continue;
                int x = (int) Math.floor(p.x) + rnd.nextInt(15) - 7, z = (int) Math.floor(p.z) + rnd.nextInt(15) - 7, t = world.top(x, z);
                if (t < 1 || Math.abs(t - p.y) > 6) continue;
                for (int k = 0; k < 2; k++) {
                    Particle q = fx(0, x + rnd.nextFloat(), t + 1.04, z + rnd.nextFloat(), 1.6f + rnd.nextFloat(), 0.22f, 0.05f, Tex.ICE);
                    q.vx = (rnd.nextFloat() - 0.5f) * 1.6f;
                    q.vz = (rnd.nextFloat() - 0.5f) * 1.6f;
                }
            }
    }

    private void torchFx(float dt) {
        fireScan -= dt;
        if (fireScan <= 0) {
            fireScan = 1f;
            fireCount = 0;
            lavaCount = 0;
            int px = (int) Math.floor(p.x), py = (int) Math.floor(p.y), pz = (int) Math.floor(p.z);
            for (int y = Math.max(1, py - 6); y <= Math.min(Chunk.H - 2, py + 6); y++)
                for (int z = pz - 12; z <= pz + 12; z++)
                    for (int x = px - 12; x <= px + 12; x++) {
                        int b = world.get(x, y, z);
                        if (b == Blocks.FIRE) {
                            // 3.3: o fogo do raio apaga sozinho (mais rapido na chuva)
                            if (rnd.nextFloat() < (raining ? 0.3f : 0.14f)) { world.set(x, y, z, Blocks.AIR); continue; }
                        }
                        if (b == Blocks.LAVA && lavaCount < 24 && world.get(x, y + 1, z) == Blocks.AIR) {
                            lavaSpots[lavaCount * 3] = x;
                            lavaSpots[lavaCount * 3 + 1] = y;
                            lavaSpots[lavaCount * 3 + 2] = z;
                            lavaCount++;
                        }
                        if ((b == Blocks.TORCH || b == Blocks.LANTERN || b == Blocks.FIRE) && fireCount < 64) {
                            fireSpots[fireCount * 3] = x;
                            fireSpots[fireCount * 3 + 1] = b == Blocks.TORCH ? y : -y - 1;
                            fireSpots[fireCount * 3 + 2] = z;
                            fireCount++;
                        }
                    }
        }
        if (!particlesOn) return;
        // 3.3: bolhas e respingos na superficie da lava
        for (int i = 0; i < lavaCount && particles.size() < 260; i++) {
            if (rnd.nextFloat() > dt * 0.9f) continue;
            Particle q = new Particle();
            q.x = lavaSpots[i * 3] + 0.2 + rnd.nextFloat() * 0.6;
            q.y = lavaSpots[i * 3 + 1] + 0.92;
            q.z = lavaSpots[i * 3 + 2] + 0.2 + rnd.nextFloat() * 0.6;
            q.vx = (rnd.nextFloat() - 0.5f) * 0.8f;
            q.vz = (rnd.nextFloat() - 0.5f) * 0.8f;
            q.vy = 2.2f + rnd.nextFloat() * 1.5f;
            q.life = 0.7f + rnd.nextFloat() * 0.3f;
            q.size = 0.07f;
            q.tile = Tex.LAVA;
            particles.add(q);
        }
        for (int i = 0; i < fireCount && particles.size() < 260; i++) {
            int x = fireSpots[i * 3], yy = fireSpots[i * 3 + 1], z = fireSpots[i * 3 + 2];
            boolean torch = yy >= 0;
            int y = torch ? yy : -yy - 1;
            if (rnd.nextFloat() > dt * (torch ? 1.6f : 0.7f)) continue;
            Particle q = new Particle();
            boolean spark = rnd.nextFloat() < 0.35f;
            q.x = x + 0.45 + rnd.nextFloat() * 0.1;
            q.y = y + (torch ? 0.72 : 0.5);
            q.z = z + 0.45 + rnd.nextFloat() * 0.1;
            q.vx = (rnd.nextFloat() - 0.5f) * 0.12f;
            q.vz = (rnd.nextFloat() - 0.5f) * 0.12f;
            if (spark) {
                q.vy = 0.9f + rnd.nextFloat() * 0.6f;
                q.life = 0.35f + rnd.nextFloat() * 0.3f;
                q.size = 0.05f;
                q.tile = Tex.LAVA;
            } else {
                q.vy = 0.45f + rnd.nextFloat() * 0.3f;
                q.life = 1.2f + rnd.nextFloat() * 0.6f;
                q.size = 0.12f;
                q.tile = Tex.SMOKE;
            }
            q.smoke = true;
            particles.add(q);
        }
    }

    void smokeAt(Mob m) {
        if (!particlesOn) return;
        for (int i = 0; i < 6 && particles.size() < 300; i++) {
            Particle q = new Particle();
            q.x = m.x + (rnd.nextFloat() - 0.5f) * 0.6;
            q.y = m.y + m.h;
            q.z = m.z + (rnd.nextFloat() - 0.5f) * 0.6;
            q.vy = 0.8f;
            q.life = 1f;
            q.size = 0.12f;
            q.smoke = true;
            q.tile = Tex.SMOKE;
            particles.add(q);
        }
    }

    private boolean blocked(int x, int y, int z) {
        if (p.intersectsBlock(x, y, z)) return true;
        for (int i = 0; i < mobs.size(); i++) if (mobs.get(i).intersectsBlock(x, y, z)) return true;
        return false;
    }

    private void place(int held) {
        int x, y, z;
        if (Blocks.replaceable(hit.block) && hit.block != Blocks.WATER) {
            x = hit.x;
            y = hit.y;
            z = hit.z;
        } else {
            x = hit.x + hit.nx;
            y = hit.y + hit.ny;
            z = hit.z + hit.nz;
        }
        if (y < 1 || y >= Chunk.H) return;
        if (!Blocks.replaceable(world.get(x, y, z))) return;
        boolean solid = Blocks.SOLID[held];
        if (solid && blocked(x, y, z)) return;
        int below = world.get(x, y - 1, z);
        int f = Shapes.facing(p.yaw);
        int meta = 0;
        switch (Blocks.SHAPE[held]) {
            case Blocks.S_TORCH:
                if (!Blocks.OPAQUE[below] && !Blocks.SOLID[below]) {
                    say("A tocha precisa de chão");
                    return;
                }
                break;
            case Blocks.S_CROSS:
                if (Blocks.seaPlant(held)) {
                    if (world.get(x, y, z) != Blocks.WATER) {
                        say("Essa planta só vive embaixo d'água");
                        return;
                    }
                    if (!Blocks.OPAQUE[below] && !(held == Blocks.KELP && below == Blocks.KELP)) return;
                } else if (held == Blocks.GLOW_SHROOM ? !Blocks.OPAQUE[below]
                        : !Blocks.grassy(below) && below != Blocks.DIRT && below != Blocks.FARMLAND) return;
                break;
            case Blocks.S_SIGN:
                if (!Blocks.SOLID[below]) {
                    say("A placa precisa de chão");
                    return;
                }
                meta = (f & 1) == 0 ? 0 : 1;
                break;
            case Blocks.S_STAND:
                if (!Blocks.SOLID[below] || !Blocks.replaceable(world.get(x, y + 1, z))) {
                    say("O suporte precisa de chão firme e de um espaço em cima");
                    return;
                }
                meta = f;
                break;
            case Blocks.S_FRAME:
            case Blocks.S_LADDER: {
                if (hit.ny != 0 || !Blocks.SOLID[hit.block]) {
                    say(held == Blocks.LADDER ? "Coloque a escada numa parede" : "Coloque numa parede");
                    return;
                }
                meta = hit.nz > 0 ? 0 : (hit.nx > 0 ? 1 : (hit.nz < 0 ? 2 : 3));
                if (held == Blocks.PAINTING) meta |= rnd.nextInt(Blocks.PAINTINGS) << 2;
                break;
            }
            case Blocks.S_DOOR: {
                if (!Blocks.SOLID[below] || y + 1 >= Chunk.H || !Blocks.replaceable(world.get(x, y + 1, z)) || blocked(x, y + 1, z)) {
                    say("Sem espaço para a porta");
                    return;
                }
                world.set(x, y, z, held, f);
                world.set(x, y + 1, z, held, f | 8);
                if (held == Blocks.IRON_DOOR) mechs.add(key(x, y, z));
                sfx(Audio.DOOR);
                if (!creative) inv.takeOne(selected);
                return;
            }
            case Blocks.S_BED: {
                // cama de 2 blocos: pe onde mirou, cabeceira (travesseiro) na direcao em que voce olha
                int hx = x + BED_DX[f], hz = z + BED_DZ[f];
                if (!Blocks.SOLID[below] || !Blocks.SOLID[world.get(hx, y - 1, hz)]
                        || !Blocks.replaceable(world.get(hx, y, hz)) || blocked(hx, y, hz)) {
                    say("Sem espaço para a cama (precisa de 2 blocos)");
                    return;
                }
                world.set(x, y, z, held, f);
                world.set(hx, y, hz, held, f | 4);
                sfx(Audio.PLACE);
                if (!creative) inv.takeOne(selected);
                return;
            }
            case Blocks.S_STAIRS:
                meta = f;
                break;
            case Blocks.S_TRAP:
                meta = f | (hit.ny < 0 ? 8 : 0);
                break;
            case Blocks.S_WALL:
            case Blocks.S_FENCE:
                meta = fenceMeta(x, y, z);
                break;
            case Blocks.S_GATE:
                meta = f & 1;
                break;
            case Blocks.S_CHAIR:
                meta = f;
                break;
            case Blocks.S_FURN: {
                if (held == Blocks.SHELF) {
                    if (hit.ny != 0 || !Blocks.SOLID[hit.block]) {
                        say("Coloque a prateleira numa parede");
                        return;
                    }
                    meta = hit.nz > 0 ? 2 : hit.nx > 0 ? 3 : hit.nz < 0 ? 0 : 1;
                    break;
                }
                if (held == Blocks.SHADE) {
                    meta = 1;
                    break;
                }
                meta = held == Blocks.SOFA ? f | 1 << 2 : held == Blocks.CAKE ? 0 : f;
                if (held != Blocks.FRIDGE && held != Blocks.TUB) break;
                int ox = x + (held == Blocks.TUB ? BED_DX[f] : 0), oy = held == Blocks.FRIDGE ? y + 1 : y, oz = z + (held == Blocks.TUB ? BED_DZ[f] : 0);
                if (oy >= Chunk.H || !Blocks.replaceable(world.get(ox, oy, oz)) || blocked(ox, oy, oz)) {
                    say(held == Blocks.TUB ? "Sem espaço para a banheira (precisa de 2 blocos)" : "Sem espaço em cima para a geladeira");
                    return;
                }
                world.set(ox, oy, oz, held, held == Blocks.TUB ? f | 4 : f | 8);
                break;
            }
            case Blocks.S_ANVIL:
                meta = (f & 1) ^ 1;
                break;
            case Blocks.S_CARPET:
            case Blocks.S_POT:
            case Blocks.S_LANTERN:
                if (!Blocks.SOLID[below]) {
                    say("Precisa de chão firme embaixo");
                    return;
                }
                break;
            case Blocks.S_LEVER:
            case Blocks.S_BUTTON:
            case Blocks.S_PLATE:
            case Blocks.S_WIRE:
                if (!Blocks.SOLID[below] || Blocks.SHAPE[below] == Blocks.S_WIRE) {
                    say("Precisa de chão firme embaixo");
                    return;
                }
                break;
            case Blocks.S_RAIL:
                if (!Blocks.SOLID[below] || Blocks.SHAPE[below] == Blocks.S_RAIL) {
                    say("O trilho precisa de chão firme");
                    return;
                }
                meta = railMetaFor(x, y, z, held, (f & 1) == 0 ? 0 : 1);
                break;
            default:
                if (Blocks.FRONT[held] >= 0) meta = f;
                if (held == Blocks.PISTON) meta = pitch < -0.75f ? 0 : (pitch > 0.75f ? 1 : Mesher.FRONT_FACE[f]);
        }
        world.set(x, y, z, held, meta);
        if (held == Blocks.PAINTING || held == Blocks.ITEM_FRAME || held == Blocks.ARMOR_STAND) unlock(ACH_DECOR);
        if (Blocks.isMech(held)) mechs.add(key(x, y, z));
        album.event(Album.PLACE, 1);
        if (held == Blocks.SAPLING) album.event(Album.PLANT, 1);
        if (Blocks.oven(held) || Blocks.chestLike(held) || held == Blocks.ITEM_FRAME || held == Blocks.ARMOR_STAND || held == Blocks.AQUARIUM || held == Blocks.GIFT)
            containers.put(key(x, y, z), new Container(held, x, y, z));
        if (held == Blocks.SAPLING) crops.add(key(x, y, z));
        if (Blocks.isRail(held)) refreshRailsAround(x, y, z);
        refreshFencesAround(x, y, z);
        if (held == Blocks.LAVA || held == Blocks.WATER) lavaMeetsWater(x, y, z);
        if (held == Blocks.SIGN) {
            signX = x;
            signY = y;
            signZ = z;
            openUi = UI_SIGN;
        }
        if (held == Blocks.CANVAS) openCanvas(x, y, z);
        if (held == Blocks.PLAQUE) village.placed(x, y, z);
        if (held == Blocks.STALL) village.stallPlaced(x, y, z);
        if (held >= Blocks.COASTER && held < Blocks.COUNT) fair.placed(held, x, y, z, meta);
        else if (held >= Blocks.TRAMPOLINE) park.placed(held, x, y, z, meta);
        skills.gain(Skills.BUILDER, 1);
        if (Blocks.falls(held)) settle(x, y, z);
        sfx(Audio.placeFor(held));
        if (!creative && rnd.nextFloat() >= 0.1f * skills.has(Skills.BUILDER)) inv.takeOne(selected);
    }

    /** Poe 1 unidade do item da mao no espaco k da moldura/suporte. */
    private void putOne(Inventory to, int k) {
        to.id[k] = inv.id[selected];
        to.count[k] = 1;
        to.dmg[k] = inv.dmg[selected];
        if (!creative) inv.takeOne(selected);
        sfx(Audio.PLACE);
    }

    private void takeBack(Inventory from, int k) {
        if (!creative && inv.add(from.id[k], 1, from.dmg[k]) > 0)
            spawnDrop(from.id[k], 1, from.dmg[k], p.x, p.y + 1, p.z);
        from.clearSlot(k);
        sfx(Audio.PICKUP);
    }

    private void openCanvas(int x, int y, int z) {
        signX = x;
        signY = y;
        signZ = z;
        openUi = UI_PAINT;
    }

    /** Desenho do quadro aberto (cria um em branco). */
    public byte[] canvasOpen() {
        long k = key(signX, signY, signZ);
        byte[] c = canvases.get(k);
        if (c == null) canvases.put(k, c = new byte[256]);
        return c;
    }

    private void saveCanvases() {
        if (dir == null || parkour) return;
        File f = new File(dir, "quadros.dat"), tmp = new File(dir, "quadros.dat.tmp");
        if (canvases.isEmpty() && !f.exists()) return;
        DataOutputStream out = null;
        try {
            out = new DataOutputStream(new FileOutputStream(tmp));
            out.writeInt(canvases.size());
            for (java.util.Map.Entry<Long, byte[]> e : canvases.entrySet()) {
                out.writeLong(e.getKey());
                out.write(e.getValue());
            }
            out.close();
            out = null;
            replace(tmp, f);
        } catch (IOException e) {
            // os quadros antigos continuam no arquivo
        } finally {
            if (out != null) try { out.close(); } catch (IOException ignored) { }
        }
    }

    private void loadCanvases() {
        File f = dir == null || parkour ? null : new File(dir, "quadros.dat");
        if (f == null || !f.exists()) return;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new FileInputStream(f));
            int n = in.readInt();
            for (int i = 0; i < n; i++) {
                long k = in.readLong();
                byte[] c = new byte[256];
                in.readFully(c);
                for (int j = 0; j < 256; j++) c[j] &= 15;
                canvases.put(k, c);
            }
        } catch (IOException e) {
            // ficam os que deu para ler
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    /** Aquario: peixe da mao entra; mao vazia ou outro item tira o ultimo. */
    private void useAquarium() {
        Container ct = containerAt(hit.x, hit.y, hit.z, Blocks.AQUARIUM);
        int h = selectedItem(), n = 0;
        while (n < 6 && ct.inv.id[n] != 0) n++;
        if (h == Items.FISH_RAW || h == Items.SALMON_RAW || h == Items.PUFFERFISH || h == Items.CRAB_RAW) {
            if (n == 6) say("O aquário está cheio (6)");
            else {
                putOne(ct.inv, n);
                sfx(Audio.SPLASH);
            }
        } else if (n == 0) say("Segure um peixe cru e use no aquário");
        else if (h == 0 || p.sneaking) takeBack(ct.inv, n - 1);
        else say("Aquário com " + n + " de 6. Use com a mão vazia para tirar");
    }

    /** Presente: guarda o que esta na mao; depois quem usar abre a surpresa. */
    private void useGift() {
        Container ct = containerAt(hit.x, hit.y, hit.z, Blocks.GIFT);
        if (ct.inv.id[0] == 0) {
            int h = selectedItem();
            if (h == 0) {
                say("Segure o que quer dar e use no presente");
                return;
            }
            ct.inv.id[0] = h;
            ct.inv.count[0] = inv.count[selected];
            ct.inv.dmg[0] = inv.dmg[selected];
            ct.burn = cur + 1;
            if (!creative) inv.clearSlot(selected);
            sfx(Audio.PLACE);
            say("Presente embrulhado!");
            return;
        }
        if (players > 1 && ct.burn == cur + 1 && !p.sneaking) {
            say("É surpresa! Deixe seu amigo abrir (agache para pegar de volta)");
            return;
        }
        int x = hit.x, y = hit.y, z = hit.z;
        String what = Items.name(ct.inv.id[0]);
        removeBlock(x, y, z, false);
        spawnDrop(ct.inv.id[0], ct.inv.count[0], ct.inv.dmg[0], x + 0.5, y + 0.6, z + 0.5);
        for (int i = 0; i < 4; i++) sparks(x + 0.5, y + 0.6, z + 0.5, 0.8f, Tex.C_RED + i);
        sfx(Audio.ACHIEVE);
        say("Surpresa: " + what + "!");
    }

    private void eatCake() {
        if (!creative && food >= 20) {
            say("Você está sem fome");
            return;
        }
        food = Math.min(20, food + 4);
        album.event(Album.EAT, 1);
        sfx(Audio.EAT);
        int m = (hit.meta & 7) + 1;
        if (m >= 6) removeBlock(hit.x, hit.y, hit.z, false);
        else world.setMeta(hit.x, hit.y, hit.z, m);
    }

    void giveAll(int item, int n) {
        int was = cur;
        for (int j = 0; j < players; j++) {
            bind(j);
            giveOrDrop(item, n);
        }
        bind(was);
    }

    // ---------------------------------------------------------------- 4.2: ajudante da roca
    /** Proxima tarefa perto de (hx,hy,hz): planta madura ou terra arada vazia com semente no bau. */
    int[] farmTask(int hx, int hy, int hz, Container box) {
        int[] best = null;
        double bd = 1e9;
        int seed = box == null ? 0 : seedIn(box);
        for (int y = Math.max(1, hy - 3); y <= Math.min(Chunk.H - 2, hy + 3); y++)
            for (int z = hz - 12; z <= hz + 12; z++)
                for (int x = hx - 12; x <= hx + 12; x++) {
                    if (world.get(x, y - 1, z) != Blocks.FARMLAND) continue;
                    int b = world.get(x, y, z);
                    boolean ripe = Blocks.isCrop(b) && Blocks.fruitOf(b) == 0 && (world.meta(x, y, z) & 7) >= 7;
                    if (!ripe && !(b == Blocks.AIR && seed != 0)) continue;
                    double d = (x - hx) * (x - hx) + (z - hz) * (z - hz) + (ripe ? 0 : 1000);
                    if (d < bd) {
                        bd = d;
                        best = new int[]{x, y, z};
                    }
                }
        return best;
    }

    private static int seedIn(Container box) {
        for (int i = 0; i < box.inv.size(); i++) {
            int c = Items.cropOf(box.inv.id[i]);
            if (box.inv.id[i] == Items.SEEDS || c != 0 && Blocks.fruitOf(c) == 0) return i + 1;
        }
        return 0;
    }

    void farmWork(int x, int y, int z, Container box, Mob who) {
        int b = world.get(x, y, z);
        who.attackCd = 0.3f;
        if (Blocks.isCrop(b) && (world.meta(x, y, z) & 7) >= 7) {
            int[] got = b == Blocks.WHEAT ? new int[]{Items.WHEAT_ITEM, 1, Items.SEEDS, rnd.nextInt(2)}
                    : new int[]{b == Blocks.CARROTS ? Items.CARROT : b == Blocks.CORN ? Items.CORN_COB : Items.POTATO, 1 + rnd.nextInt(3), 0, 0};
            world.setMeta(x, y, z, 0); // ja replanta
            burst(b, x, y, z);
            for (int i = 0; i < 4; i += 2) {
                if (got[i + 1] == 0) continue;
                int left = box == null ? got[i + 1] : box.inv.add(got[i], got[i + 1]);
                if (left > 0) spawnDrop(got[i], left, 0, x + 0.5, y + 0.3, z + 0.5);
            }
        } else if (b == Blocks.AIR && box != null) {
            int s = seedIn(box) - 1;
            if (s < 0) return;
            world.set(x, y, z, box.inv.id[s] == Items.SEEDS ? Blocks.WHEAT : Items.cropOf(box.inv.id[s]), 0);
            crops.add(key(x, y, z));
            box.inv.takeOne(s);
        }
    }

    // ---------------------------------------------------------------- 4.2: balao e carrinho
    private void board(Mob v) {
        if (v.rider < 0) v.rider = cur;
        else if (v.rider2 < 0 && v.rider != cur) v.rider2 = cur;
        else return;
        syncSeat(v);
        sfx(Audio.PLACE_WOOD);
        unlock(ACH_BOAT);
        if (v.type == Mob.SUBMARINE) say("Pular sobe, agachar desce, usar sai. Aqui dentro não falta ar");
        else if (v.rider != cur) say("De carona! Agache para descer");
        else say(v.type == Mob.CAR ? "Ande para dirigir, pule para saltar, agache para sair"
                : "Pular sobe, agachar desce. No chão, agache para sair");
    }

    public void boardTest(Mob v) { board(v); }

    public void leaveTest() { leaveMount(); }

    /** Entra sem mensagem (corrida de balao). */
    void boardQuiet(Mob v) {
        v.rider = cur;
        syncSeat(v);
    }

    private void syncSeat(Mob v) {
        boolean guest = v.rider != cur;
        double side = v.type == Mob.BALLOON ? 0.35 : 0, back = v.type == Mob.CAR ? 0.45 : v.type == Mob.SUBMARINE ? 0.4 : 0;
        if (v.rider2 < 0) side = back = 0;
        double k = guest ? 1 : -1, s = Math.sin(v.yaw), c = Math.cos(v.yaw);
        p.x = v.x + (c * side + s * back) * k;
        p.z = v.z + (-s * side + c * back) * k;
        p.y = v.y + (v.type == Mob.CAR ? 0.22 : 0.15);
        p.vx = p.vy = p.vz = 0;
        p.onGround = true;
        fallStartY = p.y;
    }

    boolean landed(Mob v) { return v.onGround || v.inWater || !v.boxFree(world, v.x, v.y - 0.15, v.z); }

    private boolean vehicleControl(Mob v, float dt, Controls c, boolean jump) {
        // o balao mal encosta no chao: vale a folga de um palmo
        boolean ground = landed(v);
        if (v.type == Mob.SUBMARINE) {
            if (c.secondaryPresses > 0) {
                c.secondaryPresses = 0;
                dismount(v);
                p.diving = headInWater();
                return true;
            }
            if (v.rider == cur) steerSubmarine(v, dt, c, jump);
            syncSeat(v);
            return true;
        }
        if (v.rider != cur) {
            // passageiro: so desce com o veiculo no chao (para nao cair do balao sem querer)
            if (ground && (c.down || c.flyAlongLook && c.secondaryPresses > 0)) {
                c.secondaryPresses = 0;
                dismount(v);
            } else syncSeat(v);
            return true;
        }
        // no controle remoto nao ha botao de agachar: usar sai do balao e do carrinho
        if (!v.mini && ground && (c.down || c.flyAlongLook && c.secondaryPresses > 0) && (v.type == Mob.CAR || v.vy > -0.6)) {
            c.secondaryPresses = 0;
            dismount(v);
            return true;
        }
        boolean stay = v.mini && trials.locked();
        double sp = stay ? 0 : v.type == Mob.CAR ? (v.inWater ? 2 : 9.5) : v.mini ? 11 : 6.5;
        double fx = -Math.sin(p.yaw), fz = -Math.cos(p.yaw), side = v.type == Mob.CAR ? 0.3 : 0.7;
        double tx = (fx * c.moveF + Math.cos(p.yaw) * c.moveS * side) * sp, tz = (fz * c.moveF - Math.sin(p.yaw) * c.moveS * side) * sp;
        double k = Math.min(1, dt * (v.type == Mob.CAR ? 3 : v.mini ? 2.4 : 1.4));
        v.vx += (tx - v.vx) * k;
        v.vz += (tz - v.vz) * k;
        v.walking = Math.abs(c.moveF) + Math.abs(c.moveS) > 0.1f;
        if (v.walking) v.yaw = p.yaw;
        if (v.type == Mob.CAR) {
            if (jump && v.onGround) v.vy = 7;
        } else {
            // 4.6: sem apertar nada, o balao fica parado na altura
            double up = v.mini ? 6.5 : 4, want = stay ? 0 : jump ? v.y > Chunk.H + 30 ? 0 : up : c.down ? -up : ground ? -0.35 : 0; // pousado, continua encostado no chao
            if (c.flyAlongLook && !jump && !stay && c.moveF > 0.3 && pitch < -0.5) want = Math.sin(pitch) * up;
            v.vy += (want - v.vy) * Math.min(1, dt * (v.mini ? 4 : 2.5));
            v.fuse = jump ? 1 : 0;
        }
        syncSeat(v);
        return true;
    }

    /** 4.4: nada nas tres direcoes; na superficie so desce. */
    private void steerSubmarine(Mob v, float dt, Controls c, boolean jump) {
        boolean wet = Blocks.wet(world.get((int) Math.floor(v.x), (int) Math.floor(v.y + 0.5), (int) Math.floor(v.z)));
        boolean deep = Blocks.wet(world.get((int) Math.floor(v.x), (int) Math.floor(v.y + 1.3), (int) Math.floor(v.z)));
        double sp = wet ? 7 : 1.5, fx = -Math.sin(p.yaw), fz = -Math.cos(p.yaw);
        double tx = (fx * c.moveF + Math.cos(p.yaw) * c.moveS * 0.5) * sp, tz = (fz * c.moveF - Math.sin(p.yaw) * c.moveS * 0.5) * sp;
        double k = Math.min(1, dt * 2);
        v.vx += (tx - v.vx) * k;
        v.vz += (tz - v.vz) * k;
        v.walking = Math.abs(c.moveF) + Math.abs(c.moveS) > 0.1f;
        if (v.walking) v.yaw = p.yaw;
        double want = jump ? (deep ? 4 : 0.3) : c.down ? -4 : deep && Math.abs(c.moveF) > 0.3 && Math.abs(pitch) > 0.35 ? Math.sin(pitch) * 4 * c.moveF : 0;
        if (wet) v.vy += (want - v.vy) * Math.min(1, dt * 3);
        v.fuse = 1;
        if (v.walking && wet && rnd.nextFloat() < dt * 10) puff(v.x + Math.sin(v.yaw) * 1.4, v.y + 0.6, v.z + Math.cos(v.yaw) * 1.4, Tex.BUBBLE, 1f);
    }

    /** Atualiza balao/carrinho/submarino; true se quebrou (vira item). */
    private boolean vehicleTick(Mob v, float dt) {
        if (v.hurtTime > 0) v.hurtTime -= dt;
        if (v.rider2 >= players) v.rider2 = -1;
        if (v.rider >= players) {
            v.rider = v.rider2;
            v.rider2 = -1;
        }
        if (v.health <= 0) {
            while (v.rider >= 0) {
                bind(v.rider);
                dismount(v);
            }
            spawnDrop(v.type == Mob.SUBMARINE ? Items.SUBMARINE : v.type == Mob.CAR ? Items.CAR : Items.BALLOON, 1, 0, v.x, v.y + 0.5, v.z);
            return true;
        }
        if (v.rider < 0) {
            v.vx *= Math.max(0, 1 - dt * 3);
            v.vz *= Math.max(0, 1 - dt * 3);
            v.fuse = 0;
            if (v.type == Mob.BALLOON) v.vy += (-1.5 - v.vy) * Math.min(1, dt * 2);
        }
        if (v.type == Mob.SUBMARINE) {
            boolean wet = Blocks.wet(world.get((int) Math.floor(v.x), (int) Math.floor(v.y + 0.5), (int) Math.floor(v.z)));
            if (!wet) v.vy -= 20 * dt;
            else if (v.rider < 0) v.vy += (-0.25 - v.vy) * Math.min(1, dt * 2);
        } else if (v.type == Mob.CAR) v.vy = v.inWater ? Math.min(v.vy + 14 * dt, 1.2) : v.vy - 26 * dt;
        else if (v.inWater) v.vy = Math.max(v.vy, 0.8);
        double ox = v.x, oz = v.z;
        v.move(world, v.vx * dt, v.vy * dt, v.vz * dt);
        v.walkAnim += Math.sqrt((v.x - ox) * (v.x - ox) + (v.z - oz) * (v.z - oz)) * 3;
        if (v.type == Mob.CAR && v.rider >= 0 && v.walking && particlesOn && rnd.nextFloat() < dt * 8)
            puff(v.x + Math.sin(v.yaw) * 0.9, v.y + 0.3, v.z + Math.cos(v.yaw) * 0.9, Tex.SMOKE, 0.5f);
        return false;
    }

    private boolean interact() {
        int b = hit.block;
        switch (b) {
            case Blocks.AQUARIUM:
                useAquarium();
                return true;
            case Blocks.GIFT:
                useGift();
                return true;
            case Blocks.CAKE:
                eatCake();
                return true;
            case Blocks.CANVAS:
                openCanvas(hit.x, hit.y, hit.z);
                sfx(Audio.CLICK);
                return true;
            case Blocks.PLAQUE:
                village.use(hit.x, hit.y, hit.z);
                sfx(Audio.CLICK);
                return true;
            case Blocks.PAINTING: {
                // cada uso troca a pintura
                int k = ((hit.meta >> 2) + 1) % Blocks.PAINTINGS;
                world.setMeta(hit.x, hit.y, hit.z, (hit.meta & 3) | (k << 2));
                sfx(Audio.CLICK);
                return true;
            }
            case Blocks.ITEM_FRAME: {
                Container ct = containerAt(hit.x, hit.y, hit.z, b);
                if (ct.inv.id[0] != 0) takeBack(ct.inv, 0);
                else if (selectedItem() == 0) say("Segure um item para pôr na moldura");
                else putOne(ct.inv, 0);
                return true;
            }
            case Blocks.ARMOR_STAND: {
                Container ct = containerAt(hit.x, hit.y, hit.z, b);
                int h = selectedItem();
                if (Items.isArmor(h)) {
                    int k = Items.armorPiece(h);
                    if (ct.inv.id[k] != 0) takeBack(ct.inv, k);
                    putOne(ct.inv, k);
                    return true;
                }
                for (int k = 0; k < 4; k++)
                    if (ct.inv.id[k] != 0) {
                        takeBack(ct.inv, k);
                        return true;
                    }
                say("Segure uma peça de armadura e use no suporte");
                return true;
            }
            case Blocks.BEEHIVE: {
                if (selectedItem() != Items.SHEARS) {
                    say("Use a tesoura para tirar mel (cuidado com as abelhas!)");
                    return true;
                }
                spawnDrop(Items.HONEY, 1 + rnd.nextInt(2), 0, hit.x + 0.5 + hit.nx * 0.7, hit.y + 0.5, hit.z + 0.5 + hit.nz * 0.7);
                if (!creative) wearHeld(1);
                sfx(Audio.BEE);
                int near = 0;
                for (int i = 0; i < mobs.size(); i++) {
                    Mob o = mobs.get(i);
                    if (o.type == Mob.BEE && Math.abs(o.x - hit.x) + Math.abs(o.z - hit.z) < 14) {
                        o.angry = !creative;
                        near++;
                    }
                }
                for (int k = near; k < 2; k++) {
                    Mob bee = new Mob(Mob.BEE, hit.x + 0.5 + hit.nx, hit.y + 0.5, hit.z + 0.5 + hit.nz);
                    bee.homeX = bee.x; bee.homeY = bee.y; bee.homeZ = bee.z;
                    bee.angry = !creative;
                    mobs.add(bee);
                }
                if (!creative) say("As abelhas ficaram bravas!");
                return true;
            }
            case Blocks.DOOR: {
                int meta = hit.meta;
                int x = hit.x, y = hit.y, z = hit.z;
                int oy = (meta & 8) != 0 ? y - 1 : y + 1;
                world.setMeta(x, y, z, meta ^ 4);
                if (world.get(x, oy, z) == Blocks.DOOR) world.setMeta(x, oy, z, world.meta(x, oy, z) ^ 4);
                sfx(Audio.DOOR);
                return true;
            }
            case Blocks.LEVER:
                world.setMeta(hit.x, hit.y, hit.z, hit.meta ^ 1);
                mechs.add(key(hit.x, hit.y, hit.z));
                sfx(Audio.CLICK);
                return true;
            case Blocks.BUTTON:
                world.setMeta(hit.x, hit.y, hit.z, 1);
                mechs.add(key(hit.x, hit.y, hit.z));
                buttonTime.put(key(hit.x, hit.y, hit.z), 1.0f);
                sfx(Audio.CLICK);
                return true;
            case Blocks.IRON_DOOR:
                say("A porta de ferro abre com energia: alavanca, botão ou placa de pressão");
                return true;
            case Blocks.MUSIC_BOX:
                useMusicBox();
                return true;
            case Blocks.TRAPDOOR:
            case Blocks.FENCE_GATE:
                world.setMeta(hit.x, hit.y, hit.z, hit.meta ^ 4);
                sfx(Audio.DOOR);
                return true;
            case Blocks.FLOWER_POT: {
                int held = selectedItem();
                if (hit.meta > 0) {
                    spawnDrop(POT_PLANTS[Math.min(POT_PLANTS.length - 1, hit.meta)], 1, 0, hit.x + 0.5, hit.y + 0.6, hit.z + 0.5);
                    world.setMeta(hit.x, hit.y, hit.z, 0);
                    sfx(Audio.PICKUP);
                    return true;
                }
                for (int k = 1; k < POT_PLANTS.length; k++)
                    if (POT_PLANTS[k] == held) {
                        world.setMeta(hit.x, hit.y, hit.z, k);
                        if (!creative) inv.takeOne(selected);
                        sfx(Audio.PLACE);
                        return true;
                    }
                say("Segure uma flor, muda ou cacto para plantar no vaso");
                return true;
            }
            case Blocks.ANVIL:
                openUi = UI_ANVIL;
                sfx(Audio.CLICK);
                return true;
            case Blocks.BELL: {
                sfx(Audio.CHECKPOINT);
                int n = 0;
                for (int i = 0; i < mobs.size(); i++) {
                    Mob v = mobs.get(i);
                    if (v.type != Mob.VILLAGER) continue;
                    double ddx = v.x - (hit.x + 0.5), ddz = v.z - (hit.z + 0.5);
                    if (ddx * ddx + ddz * ddz > 48 * 48) continue;
                    v.bellTime = 25;
                    v.bellX = hit.x + 0.5;
                    v.bellZ = hit.z + 0.5;
                    v.sleeping = false;
                    n++;
                }
                say(n > 0 ? "Blém! " + n + (n == 1 ? " morador vem" : " moradores vêm") + " até o sino" : "Blém!");
                return true;
            }
            case Blocks.BREWING_STAND:
                openUi = UI_BREW;
                sfx(Audio.CLICK);
                return true;
            case Blocks.ENCHANT_TABLE:
                openUi = UI_ENCHANT;
                sfx(Audio.ENCHANT);
                return true;
            case Blocks.SIGN:
                signX = hit.x;
                signY = hit.y;
                signZ = hit.z;
                openUi = UI_SIGN;
                sfx(Audio.CLICK);
                return true;
            case Blocks.TABLE:
                if (creative) return false;
                openUi = UI_TABLE;
                nearTable = true;
                sfx(Audio.CLICK);
                return true;
            case Blocks.SOFA: {
                int wool = selectedItem();
                if (Blocks.isWool(wool)) {
                    int sm = world.meta(hit.x, hit.y, hit.z), nc = wool - Blocks.WOOL;
                    if (((sm >> 2) & 7) != nc) {
                        world.setMeta(hit.x, hit.y, hit.z, (sm & 3) | nc << 2);
                        if (!creative) inv.takeOne(selected);
                        sfx(Audio.STEP_SOFT);
                        return true;
                    }
                }
            }
            case Blocks.TUB:
            case Blocks.CHAIR:
                sit(hit.x, hit.y, hit.z);
                return true;
            case Blocks.TV: {
                int tm = world.meta(hit.x, hit.y, hit.z), ch = (tm >> 3) & 3;
                boolean on = (tm & 4) != 0;
                world.setMeta(hit.x, hit.y, hit.z, !on ? (tm & 3) | 4 : ch < 2 ? (tm & 3) | 4 | (ch + 1) << 3 : tm & 3);
                sfx(Audio.CLICK);
                return true;
            }
            case Blocks.SHADE:
                world.setMeta(hit.x, hit.y, hit.z, world.meta(hit.x, hit.y, hit.z) ^ 1);
                sfx(Audio.CLICK);
                return true;
            case Blocks.SINK: {
                int it = selectedItem();
                if (it == Items.BOTTLE) giveReplacing(Items.BOTTLE_WATER);
                else if (it == Items.BUCKET) giveReplacing(Items.BUCKET_WATER);
                else {
                    p.poison = 0;
                    say("Mãos limpas! Leve um balde ou frasco para encher");
                }
                sfx(Audio.SPLASH);
                for (int k = 0; k < 4; k++) puff(hit.x + 0.5, hit.y + 1, hit.z + 0.5, Tex.BUBBLE, 0.4f);
                return true;
            }
            case Blocks.FRIDGE:
            case Blocks.SHELF: {
                int fy = b == Blocks.FRIDGE && (world.meta(hit.x, hit.y, hit.z) & 8) != 0 ? hit.y - 1 : hit.y;
                openContainer = containerAt(hit.x, fy, hit.z, b);
                openUi = UI_CHEST;
                sfx(Audio.CHEST);
                return true;
            }
            case Blocks.VOLC_CORE: case Blocks.VOLC_GEM:
                lands.use(b, hit.x, hit.y, hit.z);
                return true;
            case Blocks.COASTER:
                fair.useStation(hit.x, hit.y, hit.z);
                return true;
            case Blocks.COASTER_POST:
                if (selectedItem() == Blocks.COASTER_POST) return false; // empilhar
                fair.usePost(hit.x, hit.y, hit.z);
                return true;
            case Blocks.BUMPER_BOX:
                fair.useBumper(hit.x, hit.y, hit.z);
                return true;
            case Blocks.TARGET_STAND:
                fair.useStand(hit.x, hit.y, hit.z);
                return true;
            case Blocks.PLUSH:
                say("Que fofura!");
                sfx(Audio.CAPY);
                return true;
            case Blocks.SKY_LIGHT:
                story.lighthouse(hit.x, hit.y, hit.z);
                return true;
            case Blocks.ZIP_POST:
                park.usePost(hit.x, hit.y, hit.z);
                return true;
            case Blocks.WHEEL:
                park.useWheel(hit.x, hit.y, hit.z);
                return true;
            case Blocks.PEDESTAL:
                shop.usePedestal(hit.x, hit.y, hit.z);
                return true;
            case Blocks.TROPHY_FAMILY:
                say(records.champion());
                sfx(Audio.ACHIEVE);
                return true;
            case Blocks.PIANO: case Blocks.DRUM:
                jam.stop();
                jam.inst = b == Blocks.PIANO ? 0 : 1;
                openUi = UI_JAM;
                return true;
            case Blocks.COOKPOT:
                openUi = UI_POT;
                sfx(Audio.CLICK);
                return true;
            case Blocks.TWIN_LEVER:
                twin.use(hit.x, hit.y, hit.z);
                return true;
            case Blocks.STALL:
                if (village.openFair(hit.x, hit.y, hit.z)) openUi = UI_FAIR;
                sfx(Audio.CLICK);
                return true;
            case Blocks.WIND_LEVER:
            case Blocks.WIND_CORE:
            case Blocks.SAND_ALTAR:
                adv.use(b, hit.x, hit.y, hit.z);
                return true;
            case Blocks.WARDROBE:
                if (p.sneaking) {
                    swapOutfit(containerAt(hit.x, hit.y, hit.z, b));
                    return true;
                }
            case Blocks.DONATION:
            case Blocks.TILL:
                if (b == Blocks.TILL) say("Ponha comida, flores ou móveis aqui. De dia os moradores compram com esmeraldas");
            case Blocks.CHEST:
            case Blocks.STOVE:
            case Blocks.FURNACE: {
                Container ct = containerAt(hit.x, hit.y, hit.z, b);
                int cm = world.meta(hit.x, hit.y, hit.z);
                if (b == Blocks.CHEST && (cm & WorldGen.LOOT_META) != 0) {
                    world.setMeta(hit.x, hit.y, hit.z, cm & ~WorldGen.LOOT_META);
                    fillLoot(ct);
                    boolean sea = Blocks.wet(world.get(hit.x, hit.y + 1, hit.z));
                    if (sea) unlock(ACH_SEA);
                    boolean cave = hit.y <= WorldGen.GROTTO_WATER + 1 && world.gen.hasGrotto(hit.x >> 4, hit.z >> 4);
                    if (cave) {
                        ct.inv.add(rnd.nextBoolean() ? Items.MASK : Items.FLIPPERS, 1);
                        ct.inv.add(Items.DIAMOND, 1 + rnd.nextInt(3));
                        ct.inv.add(Items.GOLD_BAR, 2 + rnd.nextInt(4));
                        unlock(ACH_SEA);
                    }
                    String place = cave ? null : lands.loot(ct, hit.x, hit.y, hit.z);
                    say(place != null ? place : cave ? "Tesouro da gruta submersa!" : sea ? "Tesouro do naufrágio!" : "Tesouro da ruína!");
                }
                openContainer = ct;
                openUi = !Blocks.oven(b) ? UI_CHEST : UI_FURNACE;
                sfx(!Blocks.oven(b) ? Audio.CHEST : Audio.CLICK);
                return true;
            }
            case Blocks.BED:
                trySleep(hit.x, hit.y, hit.z);
                return true;
        }
        return false;
    }

    /** Agachado no armario: troca a roupa vestida pela que esta guardada (4 primeiros espacos). */
    private void swapOutfit(Container ct) {
        int moved = 0;
        for (int k = 0; k < 4; k++) {
            int a = Inventory.ARMOR0 + k, in = ct.inv.id[k];
            if (in != 0 && (!Items.isArmor(in) || Items.armorPiece(in) != k)) continue; // espaco ocupado por outra coisa
            int id = inv.id[a], n = inv.count[a], d = inv.dmg[a];
            if (id == 0 && in == 0) continue;
            inv.id[a] = in; inv.count[a] = ct.inv.count[k]; inv.dmg[a] = ct.inv.dmg[k];
            ct.inv.id[k] = id; ct.inv.count[k] = n; ct.inv.dmg[k] = d;
            moved++;
        }
        sfx(moved > 0 ? Audio.DOOR : Audio.CLICK);
        say(moved > 0 ? "Roupa trocada!" : "Vista ou guarde uma armadura para trocar de roupa aqui");
    }

    /** Conteudo sorteado do bau de ruina. */
    void fillLoot(Container ct) {
        int[][] table = {
                {Items.IRON_BAR, 1, 4}, {Items.GOLD_BAR, 1, 3}, {Items.BREAD, 1, 3}, {Items.APPLE, 1, 3},
                {Items.ARROW, 4, 12}, {Items.COAL, 2, 8}, {Items.SEEDS, 2, 6}, {Items.LEATHER, 1, 3},
                {Items.FEATHER, 1, 4}, {Blocks.TORCH, 2, 8}, {Items.FISHING_ROD, 1, 1}, {Items.BONE, 1, 4},
                {Items.EMERALD, 1, 4}, {Items.BUCKET, 1, 1}, {Blocks.SAPLING, 1, 3}, {Items.BOW, 1, 1},
                {Items.tool(2, 3), 1, 1}, {Items.armor(1, 0), 1, 1}, {Items.DIAMOND, 1, 2}, {Items.GOLDEN_APPLE, 1, 1},
                {Items.COMPASS, 1, 1}, {Items.MAP, 1, 1}, {Items.CARROT, 2, 5}, {Items.MELON_SEEDS, 1, 3},
                {Items.BOTTLE, 1, 3}, {Blocks.RAIL, 4, 12}, {Items.PUMPKIN_SEEDS, 1, 3}, {Items.POTATO, 2, 4}, {Items.CORN_COB, 2, 4},
                {Items.FIREWORK + rnd.nextInt(Items.FIREWORKS), 2, 5}};
        int n = 3 + rnd.nextInt(4);
        for (int i = 0; i < n; i++) {
            int[] e = table[rnd.nextInt(rnd.nextFloat() < 0.8f ? 15 : table.length)];
            ct.inv.add(e[0], e[1] + rnd.nextInt(e[2] - e[1] + 1));
        }
        if (rnd.nextFloat() < 0.35f) ct.inv.add(Items.DISC + rnd.nextInt(Items.DISCS), 1);
        addXp(10);
    }

    public Container containerAt(int x, int y, int z, int type) {
        long k = key(x, y, z);
        Container ct = containers.get(k);
        if (ct == null || ct.type != type) {
            ct = new Container(type, x, y, z);
            containers.put(k, ct);
        }
        return ct;
    }

    public void closeUi() {
        if (openUi == UI_CHEST) sfx(Audio.CHEST);
        openUi = UI_NONE;
        openContainer = null;
    }

    /** Avanco do mundo enquanto uma tela (bau/fornalha) esta aberta. */
    public void background(float dt) {
        if (dt > 0.1f) dt = 0.1f;
        if (!parkour) time += dt;
        weatherTick(dt);
        tickContainers(dt);
        mechTick(dt);
        for (int i = 0; i < players; i++) {
            bind(i);
            if (messageTime > 0) messageTime -= dt;
        }
        bind(0);
    }

    private void tickContainers(float dt) {
        torchFx(dt);
        for (int i = prints.size() - 1; i >= 0; i--) if ((prints.get(i)[4] += dt) > 14) prints.remove(i);
        if (particlesOn) {
            int was = cur;
            for (int j = 0; j < players; j++) {
                bind(j);
                ambientFx(dt);
            }
            bind(was);
        }
        if (containers.isEmpty()) return;
        Iterator<Container> it = containers.values().iterator();
        while (it.hasNext()) {
            Container ct = it.next();
            if (!Blocks.oven(ct.type)) continue;
            if (!world.loaded(ct.x, ct.z)) continue;
            if (world.get(ct.x, ct.y, ct.z) != ct.type) {
                it.remove();
                continue;
            }
            if (ct.burn > 0 && particlesOn && particles.size() < 240 && rnd.nextFloat() < dt * 3) {
                Particle q = new Particle();
                q.x = ct.x + 0.3 + rnd.nextFloat() * 0.4;
                q.y = ct.y + 1.02;
                q.z = ct.z + 0.3 + rnd.nextFloat() * 0.4;
                q.vx = (rnd.nextFloat() - 0.5f) * 0.2f;
                q.vz = (rnd.nextFloat() - 0.5f) * 0.2f;
                q.vy = 0.7f + rnd.nextFloat() * 0.4f;
                q.life = 2.2f + rnd.nextFloat();
                q.size = 0.22f;
                q.tile = Tex.SMOKE;
                q.smoke = true;
                particles.add(q);
            }
            if (ct.tick(dt)) {
                int m = world.meta(ct.x, ct.y, ct.z);
                world.setMeta(ct.x, ct.y, ct.z, ct.burn > 0 ? (m | 4) : (m & ~4));
            }
        }
    }

    // ---------------------------------------------------------------- arco e flechas
    /** 3.6: bola de neve ou ovo: empurra quem acerta. */
    private void throwBall(int item) {
        double sp = 20;
        Arrow a = new Arrow(p.x + lookX() * 0.4, eyeY() - 0.1, p.z + lookZ() * 0.4, lookX() * sp, lookY() * sp + 2, lookZ() * sp);
        a.kind = item == Items.EGG ? 2 : 1;
        a.owner = cur;
        arrows.add(a);
        if (arrows.size() > 64) arrows.remove(0);
        swingT = 0;
        sfx(Audio.BOW);
        if (!creative) inv.takeOne(selected);
    }

    /** Bola de neve ou ovo se desfaz; o ovo as vezes traz um pintinho. */
    private void ballBurst(Arrow a) {
        sfx(a.kind == 1 ? Audio.STEP_SOFT : Audio.BREAK);
        sparks(a.x, a.y, a.z, 0.2f, a.kind == 1 ? Tex.C_WHITE : Tex.C_YELLOW);
        if (a.kind == 2 && rnd.nextInt(6) == 0) {
            Mob m = new Mob(Mob.CHICKEN, a.x - a.vx * 0.03, Math.floor(a.y + 0.3) + 0.05, a.z - a.vz * 0.03);
            m.makeBaby();
            mobs.add(m);
            sfx(Audio.CHICKEN);
        }
    }

    public void killTest() {
        invuln = 0;
        damage(200);
    }

    public void fallStartTest() { fallStartY = p.y; }
    public void breakNowTest() { breakBlock(!creative); }

    public void throwBallTest(int item) { throwBall(item); }

    private void shoot() {
        if (bowCd > 0) return;
        if (!creative && inv.total(Items.ARROW) <= 0) {
            say("Sem flechas");
            return;
        }
        bowCd = 0.5f;
        double sp = 32;
        Arrow a = new Arrow(p.x, eyeY() - 0.1, p.z, lookX() * sp, lookY() * sp, lookZ() * sp);
        a.owner = cur;
        a.bonus = inv.ench(selected, 0) * 1.5f;
        a.push = inv.ench(selected, 1) * 0.6f;
        arrows.add(a);
        if (arrows.size() > 64) arrows.remove(0);
        sfx(Audio.BOW);
        if (!creative) {
            inv.remove(Items.ARROW, 1);
            wearHeld(1);
        }
    }

    /** 4.4: bola de fogo do Tita (acerta jogadores) ou do cajado de brasa (acerta monstros); nao queima blocos. */
    private boolean fireballTick(Arrow a, float dt) {
        a.vy -= (a.hostile ? 20 : 6) * dt;
        boolean end = a.age > 4;
        for (int s = 0; s < 6 && !end; s++) {
            a.x += a.vx * dt / 6;
            a.y += a.vy * dt / 6;
            a.z += a.vz * dt / 6;
            int b = world.get((int) Math.floor(a.x), (int) Math.floor(a.y), (int) Math.floor(a.z));
            end = Blocks.SOLID[b] || Blocks.wet(b);
            if (a.hostile) for (int j = 0; j < players && !end; j++) {
                Entity e = ps[j].e;
                end = !playerDead(j) && Math.abs(a.x - e.x) < 0.6 && Math.abs(a.z - e.z) < 0.6 && a.y > e.y - 0.1 && a.y < e.y + 2;
            }
            else for (int k = 0; k < mobs.size() && !end; k++) {
                Mob m = mobs.get(k);
                if (!m.hostile()) continue;
                end = Math.abs(a.x - m.x) < m.w / 2 + 0.3 && Math.abs(a.z - m.z) < m.w / 2 + 0.3 && a.y > m.y - 0.2 && a.y < m.y + m.h + 0.2;
            }
        }
        if (particlesOn && particles.size() < 280) burst(a.x, a.y, a.z, Tex.LAVA, 1, 0.8f);
        if (!end) return false;
        burst(a.x, a.y, a.z, Tex.LAVA, 14, 4);
        sfx(Audio.ARROW_HIT);
        int was = cur;
        if (a.hostile) {
            for (int j = 0; j < players; j++) {
                bind(j);
                double dx = p.x - a.x, dz = p.z - a.z, d = Math.sqrt(dx * dx + dz * dz) + 1e-6;
                if (playerDead(j) || d > 1.6 || Math.abs(p.y + 0.9 - a.y) > 1.8) continue;
                mobDamage(3 * adv.power() * (p.fireResist > 0 ? 0.4f : 1));
                push(dx / d * 4, 3, dz / d * 4);
            }
        } else {
            bind(a.owner >= 0 && a.owner < players ? a.owner : 0);
            for (int k = mobs.size() - 1; k >= 0; k--) {
                Mob m = mobs.get(k);
                if (m.hostile() && Math.hypot(m.x - a.x, m.z - a.z) < 2 && Math.abs(m.y + m.h / 2 - a.y) < 2.2) attack(m, 7, 0.8f);
            }
        }
        bind(was);
        return true;
    }

    private void updateArrows(float dt) {
        for (int i = arrows.size() - 1; i >= 0; i--) {
            Arrow a = arrows.get(i);
            a.age += dt;
            if (a.kind == 4) {
                if (fireworkTick(a, dt)) arrows.remove(i);
                continue;
            }
            if (a.kind == 6) {
                if (fireballTick(a, dt)) arrows.remove(i);
                continue;
            }
            if (a.stuck) {
                if (a.age > 20) arrows.remove(i);
                continue;
            }
            if (a.age > 8) {
                if (a.kind == 3) spearLand(a);
                arrows.remove(i);
                continue;
            }
            a.vy -= 20 * dt;
            double sp = Math.sqrt(a.vx * a.vx + a.vy * a.vy + a.vz * a.vz);
            a.yaw = (float) Math.atan2(-a.vx, -a.vz);
            a.pitch = (float) Math.asin(a.vy / (sp + 1e-9));
            int steps = (int) Math.ceil(sp * dt / 0.25) + 1;
            boolean done = false;
            for (int s = 0; s < steps && !done; s++) {
                a.x += a.vx * dt / steps;
                a.y += a.vy * dt / steps;
                a.z += a.vz * dt / steps;
                int ax = (int) Math.floor(a.x), ay = (int) Math.floor(a.y), az = (int) Math.floor(a.z);
                if (!world.loaded(ax, az)) {
                    if (a.kind == 3) spearLand(a);
                    arrows.remove(i);
                    done = true;
                    break;
                }
                if (a.hostile) {
                    for (int j = 0; j < players && !done; j++) {
                        Entity e = ps[j].e;
                        if (playerDead(j)) continue;
                        if (a.x > e.x - 0.4 && a.x < e.x + 0.4 && a.z > e.z - 0.4 && a.z < e.z + 0.4
                                && a.y > e.y && a.y < e.y + 1.9) {
                            int was = cur;
                            bind(j);
                            mobDamage(3);
                            if (a.frost) {
                                e.slowTime = 4;
                                say("Flecha de gelo: você ficou lento");
                            }
                            kx = a.vx / (sp + 1e-6) * 4;
                            kz = a.vz / (sp + 1e-6) * 4;
                            bind(was);
                            sfx(Audio.ARROW_HIT);
                            arrows.remove(i);
                            done = true;
                        }
                    }
                }
                // bola de neve/ovo empurra o outro jogador, sem machucar
                for (int j = 0; j < players && (a.kind == 1 || a.kind == 2) && !done; j++) {
                    Entity e = ps[j].e;
                    if (j == a.owner || playerDead(j)) continue;
                    if (Math.abs(a.x - e.x) < 0.45 && Math.abs(a.z - e.z) < 0.45 && a.y > e.y && a.y < e.y + 1.9) {
                        int was = cur;
                        bind(j);
                        kx = a.vx / (sp + 1e-6) * 6;
                        kz = a.vz / (sp + 1e-6) * 6;
                        p.vy = Math.max(p.vy, 3.5);
                        bind(was);
                        ballBurst(a);
                        arrows.remove(i);
                        done = true;
                        mini.hit(a.owner, j);
                    }
                }
                if (done) break;
                for (int m = 0; m < mobs.size() && !a.hostile; m++) {
                    Mob mob = mobs.get(m);
                    if (mob.type == Mob.DOG && mob.tamed) continue;
                    double hw = mob.w / 2 + 0.1;
                    if (a.x > mob.x - hw && a.x < mob.x + hw && a.z > mob.z - hw && a.z < mob.z + hw
                            && a.y > mob.y && a.y < mob.y + mob.h + 0.1) {
                        if (a.kind == 3) {
                            if (mob.tamed || mob.vehicle() || mob.type == Mob.VILLAGER) continue;
                            attack(mob, a.bonus, mob.type == Mob.BOSS ? 0.1f : 0.8f);
                            spearLand(a);
                        } else if (a.kind > 0) {
                            if (mob.tamed || mob.vehicle()) continue;
                            // brasa e neve nao combinam
                            float d = a.kind == 1 && (mob.type == Mob.IMP || mob.type == Mob.GOLEM) ? 4 : mob.hostile() ? 1 : 0;
                            attack(mob, d, mob.type == Mob.BOSS ? 0.1f : 1.3f);
                            if (a.kind == 1) unlock(ACH_SNOW);
                            ballBurst(a);
                        } else attack(mob, Math.max(2, (float) (sp / 32 * 6)) + a.bonus, mob.type == Mob.BOSS ? 0.1f : 0.6f + a.push);
                        sfx(Audio.ARROW_HIT);
                        arrows.remove(i);
                        done = true;
                        break;
                    }
                }
                if (done) break;
                int b = world.get(ax, ay, az);
                if (a.kind == 3 && Blocks.SOLID[b]) {
                    spearLand(a);
                    sfx(Audio.ARROW_HIT);
                    arrows.remove(i);
                    done = true;
                    break;
                }
                if ((a.kind == 1 || a.kind == 2) && (Blocks.SOLID[b] || Blocks.liquid(b))) {
                    ballBurst(a);
                    arrows.remove(i);
                    done = true;
                    break;
                }
                if (Blocks.SOLID[b]) {
                    a.stuck = true;
                    a.age = 0;
                    a.x -= a.vx * dt / steps;
                    a.y -= a.vy * dt / steps;
                    a.z -= a.vz * dt / steps;
                    sfx(Audio.ARROW_HIT);
                    done = true;
                }
            }
        }
    }

    // ---------------------------------------------------------------- itens no chao
    private float mergeTimer;

    /** Junta itens iguais caidos perto um do outro numa pilha so. */
    private void mergeDrops() {
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop a = drops.get(i);
            int max = Items.maxStack(a.item);
            if (max <= 1 || a.count >= max) continue;
            for (int j = i - 1; j >= 0; j--) {
                Drop b = drops.get(j);
                if (b.item != a.item || b.wear != a.wear || b.count >= max) continue;
                double dx = a.x - b.x, dy = a.y - b.y, dz = a.z - b.z;
                if (dx * dx + dy * dy + dz * dz > 1.1) continue;
                int mv = Math.min(a.count, max - b.count);
                b.count += mv;
                a.count -= mv;
                b.age = Math.min(a.age, b.age);
                b.pickupDelay = Math.max(a.pickupDelay, b.pickupDelay);
                b.from = a.from;
                b.to = a.to;
                if (a.count <= 0) {
                    drops.remove(i);
                    break;
                }
            }
        }
    }

    public void mergeDropsTest() { mergeDrops(); }

    private void updateDrops(float dt) {
        mergeTimer -= dt;
        if (mergeTimer <= 0) {
            mergeTimer = 0.5f;
            mergeDrops();
        }
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            if (players > 1) bind(d.to >= 0 && d.age < 4 && !playerOut(d.to) ? d.to : d.from >= 0 && d.age < 6 && !playerOut(1 - d.from) ? 1 - d.from : nearestPlayer(d.x, d.y, d.z));
            boolean aimed = d.to == cur && d.age < 4, mine = d.from == cur && !aimed;
            double cx = p.x, cy = p.y + 0.8, cz = p.z;
            d.age += dt;
            d.spin += dt * 2;
            if (d.pickupDelay > 0) d.pickupDelay -= dt;
            if (d.age > 300 || !world.loaded((int) Math.floor(d.x), (int) Math.floor(d.z))) {
                drops.remove(i);
                continue;
            }
            double dx = cx - d.x, dy = cy - d.y, dz = cz - d.z;
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            // o proprio item jogado so volta depois de um tempo e passando por cima dele
            if (!dead && d.pickupDelay <= 0 && (mine ? d.age > 2.5f && dist < 1.3 : dist < (aimed ? 20 : 3.2))) {
                if (dist < (mine ? 1.3 : 0.9)) {
                    // com fome, a comida pega e comida na hora; o que sobrar vai para a mochila
                    int fv = Items.food(d.item);
                    if (!creative && d.from < 0 && fv > 0 && food < 20 && d.item != Items.GOLDEN_APPLE && d.item != Items.BUCKET_MILK) {
                        int ate = 0;
                        while (d.count > 0 && food < 20) {
                            food = Math.min(20, food + fv);
                            d.count--;
                            ate++;
                        }
                        sfx(Audio.EAT);
                        say(ate > 1 ? "Nham! Comeu " + ate + " de uma vez" : "Nham!");
                        if (d.count <= 0) {
                            drops.remove(i);
                            continue;
                        }
                    }
                    int left = creative && d.from < 0 ? 0 : inv.add(d.item, d.count, d.wear);
                    if (left < d.count) {
                        sfx(Audio.PICKUP);
                        if (left == 0) {
                            drops.remove(i);
                            continue;
                        }
                        d.count = left;
                    }
                } else {
                    double pull = aimed ? 11 : 6;
                    d.vx = dx / dist * pull;
                    d.vy = dy / dist * pull;
                    d.vz = dz / dist * pull;
                    d.x += d.vx * dt;
                    d.y += d.vy * dt;
                    d.z += d.vz * dt;
                    continue;
                }
            }
            if (d.inWater) {
                d.vy += (2 - d.vy) * Math.min(1, dt * 3);
            } else d.vy -= 20 * dt;
            if (d.vy < -20) d.vy = -20;
            d.move(world, d.vx * dt, d.vy * dt, d.vz * dt);
            if (d.inWater) drift(d, dt, 2.4);
            if (d.onGround) {
                d.vx *= Math.max(0, 1 - dt * 8);
                d.vz *= Math.max(0, 1 - dt * 8);
            }
            if (d.y < -10) drops.remove(i);
        }
        bind(0);
    }

    // ---------------------------------------------------------------- plantacao
    private void cropTick(float dt) {
        cropTimer += dt;
        if (cropTimer < 1) return;
        cropTimer = 0;
        Iterator<Long> it = crops.iterator();
        ArrayList<long[]> grow = null;
        while (it.hasNext()) {
            long k = it.next();
            int x = (int) (k >> 32), z = (int) ((k >> 6) & 0x3FFFFFF), y = (int) (k & 63);
            if ((x & 0x2000000) != 0) x |= ~0x3FFFFFF;
            if ((z & 0x2000000) != 0) z |= ~0x3FFFFFF;
            if (!world.loaded(x, z)) continue;
            int cb = world.get(x, y, z);
            if (cb == Blocks.SAPLING) {
                // muda vira arvore (em media ~2 minutos)
                if (rnd.nextInt(120) == 0) {
                    if (grow == null) grow = new ArrayList<long[]>();
                    grow.add(new long[]{x, y, z, -1});
                }
                continue;
            }
            if (Blocks.fruitOf(cb) != 0 && (world.meta(x, y, z) & 7) >= 7) {
                // pe maduro: de vez em quando nasce uma melancia ao lado
                if (rnd.nextInt(40) == 0) {
                    if (grow == null) grow = new ArrayList<long[]>();
                    grow.add(new long[]{x, y, z, -2});
                }
                continue;
            }
            if (!Blocks.isCrop(cb)) {
                it.remove();
                continue;
            }
            int st = world.meta(x, y, z) & 7;
            if (st < 7 && rnd.nextInt(25) == 0) {
                if (grow == null) grow = new ArrayList<long[]>();
                grow.add(new long[]{x, y, z, st + 1});
            }
        }
        if (grow != null)
            for (int i = 0; i < grow.size(); i++) {
                long[] g = grow.get(i);
                if (g[3] == -2) growMelon((int) g[0], (int) g[1], (int) g[2]);
                else if (g[3] < 0) {
                    if (growTree((int) g[0], (int) g[1], (int) g[2])) crops.remove(key((int) g[0], (int) g[1], (int) g[2]));
                } else world.setMeta((int) g[0], (int) g[1], (int) g[2], (int) g[3]);
            }
    }

    /** Acelera o crescimento (testes). */
    public void growAllCrops() {
        for (Long k : crops) {
            long kk = k;
            int x = (int) (kk >> 32), z = (int) ((kk >> 6) & 0x3FFFFFF), y = (int) (kk & 63);
            if ((x & 0x2000000) != 0) x |= ~0x3FFFFFF;
            if ((z & 0x2000000) != 0) z |= ~0x3FFFFFF;
            int gb = world.get(x, y, z);
            if (Blocks.isCrop(gb) && Blocks.fruitOf(gb) == 0) world.setMeta(x, y, z, 7);
            else if (Blocks.fruitOf(gb) != 0) {
                world.setMeta(x, y, z, 7);
                growMelon(x, y, z);
            }
            else if (world.get(x, y, z) == Blocks.SAPLING) growTree(x, y, z);
        }
    }

    /** Arvore no lugar da muda: tronco de 4-6 e copa de folhas. Devolve false se nao cabe. */
    public boolean growTree(int x, int y, int z) {
        int h = 4 + rnd.nextInt(3);
        if (y + h + 2 >= Chunk.H) return false;
        for (int k = 1; k <= h; k++) {
            int b = world.get(x, y + k, z);
            if (b != Blocks.AIR && b != Blocks.LEAVES && b != Blocks.TALL_GRASS) return false;
        }
        world.set(x, y - 1, z, Blocks.DIRT);
        for (int ly = h - 2; ly <= h + 1; ly++) {
            int r = ly >= h ? 1 : 2;
            for (int oz = -r; oz <= r; oz++)
                for (int ox = -r; ox <= r; ox++) {
                    if (Math.abs(ox) == r && Math.abs(oz) == r && (r == 2 || ly == h + 1) && rnd.nextFloat() < 0.6f) continue;
                    int b = world.get(x + ox, y + ly, z + oz);
                    if (b == Blocks.AIR || b == Blocks.TALL_GRASS) world.set(x + ox, y + ly, z + oz, Blocks.LEAVES);
                }
        }
        for (int k = 0; k < h; k++) world.set(x, y + k, z, Blocks.LOG);
        return true;
    }

    // ---------------------------------------------------------------- cama
    private void trySleep(int x, int y, int z) {
        spawnX = x + 0.5;
        spawnY = y + 0.5625;
        spawnZ = z + 0.5;
        if (!isNight()) {
            say("Ponto de renascer definido");
            sfx(Audio.CLICK);
            return;
        }
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.type == Mob.SHADOW && Math.abs(m.x - p.x) < 8 && Math.abs(m.z - p.z) < 8 && Math.abs(m.y - p.y) < 5) {
                say("Não dá para dormir: há sombras por perto!");
                return;
            }
        }
        sleeping = true;
        sleepFade = 0;
        p.vx = p.vy = p.vz = 0;
    }

    private void sleepTick(float dt) {
        sleepFade += dt / 1.6f;
        if (sleepFade >= 1) {
            sleepFade = 1;
            sleeping = false;
            time = (Math.floor(time / DAY_LENGTH) + 1) * DAY_LENGTH + 5;
            for (int i = mobs.size() - 1; i >= 0; i--) if (mobs.get(i).type == Mob.SHADOW) mobs.remove(i);
            say("Bom dia! Ponto de renascer na cama");
            save();
        }
    }

    public boolean isSleeping() { return sleeping; }

    // ---------------------------------------------------------------- apoio a testes automatizados
    /** Mira um bloco especifico (como se o jogador apontasse para a face n). */
    public void forceTarget(int x, int y, int z, int nx, int ny, int nz) {
        hit.x = x;
        hit.y = y;
        hit.z = z;
        hit.nx = nx;
        hit.ny = ny;
        hit.nz = nz;
        hit.block = world.get(x, y, z);
        hit.meta = world.meta(x, y, z);
        hasHit = true;
        targetMob = null;
    }

    public void useNow() { useItem(selectedItem()); }

    /** Golpe de criatura no jogador (testes). */
    public void testMobHit(float d) {
        invuln = 0;
        mobDamage(d);
    }

    /** Mira uma criatura (testes). */
    public void forceMobTarget(Mob m) {
        targetMob = m;
        hasHit = false;
    }

    public void breakNow() { breakBlock(true); }

    /** Solta um item no chao ja pronto para pegar (testes). */
    /** Testes 2.9. */
    /** Testes 3.0: coloca um bloco com as mesmas atualizacoes de vizinhos do jogo. */
    public void placeTest(int x, int y, int z, int b, int meta) {
        if (b == Blocks.FENCE || b == Blocks.STONE_WALL) meta = fenceMeta(x, y, z);
        world.set(x, y, z, b, meta);
        if (Blocks.isRail(b)) refreshRailsAround(x, y, z);
        refreshFencesAround(x, y, z);
        if (b >= Blocks.COASTER && b <= Blocks.TARGET_STAND) fair.placed(b, x, y, z, meta);
    }

    public void removeTest(int x, int y, int z, boolean drops) { removeBlock(x, y, z, drops); }

    public void placeRailTest(int x, int y, int z, int b) {
        world.set(x, y, z, b, railMetaFor(x, y, z, b, 1));
        refreshRailsAround(x, y, z);
    }

    public void plantTest(int x, int y, int z, int b) {
        world.set(x, y, z, b, 0);
        crops.add(key(x, y, z));
    }

    public void drinkTest(int pot) { drinkPotion(pot); }
    public void attackTest(Mob m, float dmg) { attack(m, dmg, 1f); }
    public void giveArmorTest(Mob m) { giveArmor(m); }
    public boolean useOnMobTest(Mob m, int held) {
        inv.id[selected] = held;
        inv.count[selected] = held == 0 ? 0 : 8;
        return useOnMob(m, held);
    }

    /** Teste: o que o bloco solta ao ser minerado. */
    public int dropOfTest(int b) { return dropOf(b, 0); }

    public void spawnDropTest(int item, int count, double x, double y, double z) {
        spawnDrop(item, count, 0, x, y, z);
        drops.get(drops.size() - 1).pickupDelay = 0;
    }

    public int cropCount() { return crops.size(); }

    /** Solta um item no chao (testes). */
    public void dropForTest(int item, int count, double x, double y, double z) { spawnDrop(item, count, 0, x, y, z); }

    // ---------------------------------------------------------------- parkour
    private void parkourTick(float dt, Controls c) {
        if (!finished && !running && (Math.abs(p.x - spawnX) > 2.6 || Math.abs(p.z - spawnZ) > 2.6) && cpIndex == 0) running = true;
        if (running && !finished) runTime += dt;
        int fx = (int) Math.floor(p.x), fy = (int) Math.floor(p.y - 0.05), fz = (int) Math.floor(p.z);
        if (p.onGround) {
            int under = world.get(fx, fy, fz);
            if (under == Blocks.CHECKPOINT) {
                int idx = world.gen.parkour.checkpointAt(fx, fy, fz);
                if (idx > cpIndex) {
                    cpIndex = idx;
                    spawnX = fx + 0.5;
                    spawnY = fy + 1;
                    spawnZ = fz + 0.5;
                    sfx(Audio.CHECKPOINT);
                    say("Checkpoint " + idx + " de " + (cpTotal - 1));
                    save();
                }
            } else if (under == Blocks.GOAL && !finished) {
                finished = true;
                running = false;
                sfx(Audio.FINISH);
                boolean rec = bestTime <= 0 || runTime < bestTime;
                if (rec) {
                    bestTime = runTime;
                    writeBest();
                }
                if (players > 1 && winner < 0) {
                    winner = cur;
                    say("Você venceu! " + formatTime(runTime));
                    PState o = ps[1 - cur];
                    o.message = "Jogador " + (cur + 1) + " venceu a corrida!";
                    o.messageTime = 3.5f;
                } else say((rec ? "Novo recorde! " : "Chegou! ") + formatTime(runTime));
                save();
            }
        }
        if (p.y < world.gen.parkour.minY - 10) {
            sfx(Audio.HURT);
            teleportSpawn();
            say("Volte ao checkpoint " + cpIndex);
        }
    }

    public static String formatTime(float t) {
        int s = (int) t, cs = (int) ((t - s) * 10);
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60) + "." + cs;
    }

    /** Recomeca o percurso do zero (os dois jogadores, na corrida). */
    public void restartParkour() {
        int was = cur;
        winner = -1;
        for (int i = 0; i < players; i++) {
            bind(i);
            restartParkourOne();
        }
        bind(was);
    }

    private void restartParkourOne() {
        cpIndex = 0;
        runTime = 0;
        running = false;
        finished = false;
        spawnX = 0.5;
        spawnY = Parkour.START_Y + 1;
        spawnZ = 0.5;
        p.yaw = (float) Math.PI;
        pitch = 0;
        teleportSpawn();
    }

    private File bestFile() { return dir == null ? null : new File(dir.getParentFile(), "parkour_recorde.txt"); }

    private void readBest() {
        File f = bestFile();
        if (f == null || !f.exists()) return;
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f));
            try {
                bestTime = Float.parseFloat(r.readLine().trim());
            } finally {
                r.close();
            }
        } catch (Exception e) {
            bestTime = 0;
        }
    }

    private void writeBest() {
        File f = bestFile();
        if (f == null) return;
        try {
            java.io.FileWriter w = new java.io.FileWriter(f);
            try {
                w.write(Float.toString(bestTime));
            } finally {
                w.close();
            }
        } catch (IOException ignored) {
        }
    }

    // ---------------------------------------------------------------- combate
    /** Golpe do jogador: critico caindo, empurrao maior correndo. */
    private void meleeHit(Mob m, int held) {
        if (m.type == Mob.DOG && m.tamed) return; // nao machuca o proprio cachorro
        float dmg = Items.damage(held), knock = 1;
        int tt = Items.toolType(held);
        if (tt == Blocks.TOOL_SWORD || tt == Blocks.TOOL_AXE) dmg += inv.ench(selected, 0) * 1.25f;
        if (p.strength > 0) dmg += 3;
        dmg *= 1 + 0.08f * skills.has(Skills.FIGHTER);
        if (Items.isSpear(held) && headInWater()) dmg *= 1.5f;
        if (tt == Blocks.TOOL_SWORD) knock += inv.ench(selected, 1) * 0.5f;
        if (m.type == Mob.BOSS) knock = 0.15f;
        if (m.mini && m.vehicle()) return;
        if (m.vehicle()) {
            m.health -= 2;
            m.hurtTime = 0.2f;
            sfx(Audio.BREAK_WOOD);
            return;
        }
        boolean crit = !p.onGround && p.vy < -1 && !p.inWater && !p.onLadder;
        if (crit) {
            dmg *= 1.5f;
            sparks(m.x, m.y + m.h * 0.6, m.z, m.w, Tex.C_YELLOW);
        }
        if (p.sprinting) {
            knock = m.type == Mob.BOSS ? 0.3f : knock * 1.7f;
            p.sprinting = false;
        }
        attack(m, dmg, knock);
    }

    void sparks(double x, double y, double z, float spread, int tile) {
        if (!particlesOn) return;
        for (int i = 0; i < 10 && particles.size() < 300; i++) {
            Particle q = new Particle();
            q.x = x + (rnd.nextFloat() - 0.5f) * spread;
            q.y = y + (rnd.nextFloat() - 0.5f) * 0.6f;
            q.z = z + (rnd.nextFloat() - 0.5f) * spread;
            q.vx = (rnd.nextFloat() - 0.5f) * 4;
            q.vz = (rnd.nextFloat() - 0.5f) * 4;
            q.vy = 1 + rnd.nextFloat() * 3;
            q.life = 0.5f;
            q.size = 0.09f;
            q.tile = tile;
            q.su = q.sv = 0.4f;
            particles.add(q);
        }
    }

    /** Puxa a mira devagar para a criatura hostil mais proxima do centro (so com controle). */
    private void aimAssist(float dt, Controls c) {
        if (Math.abs(c.lookX) > 0.6f || Math.abs(c.lookY) > 0.6f) return;
        double ex = p.x, ey = eyeY(), ez = p.z;
        double lx = lookX(), ly = lookY(), lz = lookZ();
        Mob best = null;
        double bestCos = Math.cos(Math.toRadians(9));
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (!m.hostile()) continue;
            double dx = m.x - ex, dy = m.y + m.h * 0.6 - ey, dz = m.z - ez;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > 6 || d < 0.5) continue;
            double cs = (dx * lx + dy * ly + dz * lz) / d;
            if (cs > bestCos) {
                bestCos = cs;
                best = m;
            }
        }
        if (best == null) return;
        double dx = best.x - ex, dz = best.z - ez, dy = best.y + best.h * 0.6 - ey;
        float wantYaw = (float) Math.atan2(-dx, -dz);
        if (wantYaw < 0) wantYaw += (float) (Math.PI * 2);
        float dyaw = wantYaw - p.yaw;
        while (dyaw > Math.PI) dyaw -= (float) (Math.PI * 2);
        while (dyaw < -Math.PI) dyaw += (float) (Math.PI * 2);
        float wantPitch = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
        float k = Math.min(1, dt * 2.5f);
        p.yaw += dyaw * k;
        pitch += (wantPitch - pitch) * k;
    }

    // ---------------------------------------------------------------- experiencia
    public static int xpForLevel(int lvl) { return 10 + lvl * 6; }

    public int xpLevel() {
        int lvl = 0, left = p.xp;
        while (left >= xpForLevel(lvl)) {
            left -= xpForLevel(lvl);
            lvl++;
        }
        return lvl;
    }

    public float xpProgress() {
        int lvl = 0, left = p.xp;
        while (left >= xpForLevel(lvl)) {
            left -= xpForLevel(lvl);
            lvl++;
        }
        return left / (float) xpForLevel(lvl);
    }

    public void addXp(int n) {
        if (creative || parkour || n <= 0) return;
        int before = xpLevel();
        p.xp += n;
        if (xpLevel() > before) {
            sfx(Audio.LEVEL_UP);
            say("Nível " + xpLevel() + "!");
        } else sfx(Audio.XP);
    }

    /** Tira niveis de experiencia (encantar). */
    private void spendLevels(int n) {
        int target = Math.max(0, xpLevel() - n), total = 0;
        for (int l = 0; l < target; l++) total += xpForLevel(l);
        p.xp = total;
    }

    /** Gasta niveis de experiencia para consertar o item na mao. */
    public static final int REPAIR_LEVELS = 3;

    public boolean canRepairHeld() {
        int held = selectedItem();
        return !creative && Items.maxDurability(held) > 0 && inv.wearOf(selected) > 0 && xpLevel() >= REPAIR_LEVELS;
    }

    public boolean repairHeld() {
        if (!canRepairHeld()) return false;
        int target = xpLevel() - REPAIR_LEVELS, total = 0;
        for (int l = 0; l < target; l++) total += xpForLevel(l);
        p.xp = total;
        inv.setWear(selected, 0);
        sfx(Audio.CRAFT);
        say(Items.name(selectedItem()) + " consertado");
        return true;
    }

    // ---------------------------------------------------------------- pesca
    private void useRod() {
        if (p.fishing) {
            p.fishing = false;
            if (p.fishBite > 0) {
                int item = fishCatch(rnd.nextFloat());
                if (inv.add(item, 1) > 0) spawnDrop(item, 1, 0, p.x, p.y + 1, p.z);
                boolean treasure = isTreasure(item);
                if (!treasure) album.event(Album.FISH, 1);
                say((treasure ? "Tesouro! " : "Pegou: ") + Items.name(item));
                if (treasure) addXp(5);
                sfx(Audio.SPLASH);
                addXp(3);
            } else say("Recolheu a linha");
            if (!creative) wearHeld(1);
            return;
        }
        double ox = p.x, oy = eyeY(), oz = p.z, dx = lookX(), dy = lookY(), dz = lookZ();
        for (double t = 1; t <= 12; t += 0.25) {
            int bx = (int) Math.floor(ox + dx * t), by = (int) Math.floor(oy + dy * t), bz = (int) Math.floor(oz + dz * t);
            int b = world.get(bx, by, bz);
            if (Blocks.wet(b)) {
                int sy = by;
                while (Blocks.wet(world.get(bx, sy + 1, bz)) && sy < Chunk.H - 2) sy++;
                p.fishing = true;
                p.bobX = bx + 0.5;
                p.bobY = sy + 0.85;
                p.bobZ = bz + 0.5;
                p.fishWait = 4 + rnd.nextFloat() * 10;
                p.fishBite = 0;
                p.fishAng = rnd.nextFloat() * 6.283f;
                sfx(Audio.SPLASH);
                say("Espere o peixe morder...");
                return;
            }
            if (Blocks.SOLID[b]) break;
        }
        say("Mire na água");
    }

    /** Sorteio da pesca: peixes, um pouco de lixo e tesouros raros. */
    public static int fishCatch(float r) {
        if (r < 0.55f) return Items.FISH_RAW;
        if (r < 0.75f) return Items.SALMON_RAW;
        if (r < 0.83f) return Items.PUFFERFISH;
        if (r < 0.86f) return Items.LEATHER;
        if (r < 0.89f) return Items.STICK;
        if (r < 0.91f) return Items.BONE;
        if (r < 0.93f) return Items.STRING;
        if (r < 0.95f) return Items.SADDLE;
        if (r < 0.97f) return Items.BOW;
        if (r < 0.985f) return Items.EMERALD;
        if (r < 0.995f) return Items.GOLD_BAR;
        return Items.DIAMOND;
    }

    public static boolean isTreasure(int item) {
        return item == Items.SADDLE || item == Items.BOW || item == Items.EMERALD || item == Items.GOLD_BAR || item == Items.DIAMOND;
    }

    private void fishTick(float dt) {
        if (!p.fishing) return;
        double dx = p.bobX - p.x, dz = p.bobZ - p.z;
        if (selectedItem() != Items.FISHING_ROD || dx * dx + dz * dz > 18 * 18) {
            p.fishing = false;
            return;
        }
        if (p.fishBite > 0) {
            p.fishBite -= dt;
            if (p.fishBite <= 0) {
                say("O peixe escapou");
                p.fishWait = 4 + rnd.nextFloat() * 10;
            }
            return;
        }
        p.fishWait -= dt * (raining ? 1.4f : 1f);
        // o peixe chegando: rastro de bolhas na agua indo ate a boia
        if (p.fishWait < 1.6f && particlesOn && rnd.nextFloat() < 0.6f && particles.size() < 300) {
            double dist = p.fishWait * 2.2;
            Particle q = new Particle();
            q.x = p.bobX + Math.cos(p.fishAng) * dist + (rnd.nextFloat() - 0.5f) * 0.2f;
            q.z = p.bobZ + Math.sin(p.fishAng) * dist + (rnd.nextFloat() - 0.5f) * 0.2f;
            q.y = p.bobY + 0.05;
            q.vy = 0.6f;
            q.life = 0.35f;
            q.size = 0.07f;
            q.tile = Tex.WATER;
            q.smoke = true;
            particles.add(q);
        }
        if (p.fishWait <= 0) {
            p.fishBite = 1.3f;
            sfx(Audio.SPLASH);
            say("Fisgou! Aperte usar!");
        }
    }

    // ---------------------------------------------------------------- animais
    /** Trigo para capivaras, sementes para galinhas: ficam prontas para ter filhote. */
    private boolean feedAnimal(Mob m, int held) {
        if (!m.animal()) return false;
        boolean food = held == breedFood(m.type);
        if (!food) return false;
        if (m.baby) {
            m.growTime -= 30;
        } else {
            if (m.breedCd > 0 || m.loveTime > 0) {
                say("Ainda não");
                return true;
            }
            m.loveTime = 25;
        }
        skills.gain(Skills.CARER, 3);
        String up = befriend(m, 2);
        if (up != null) say(up);
        if (!creative) inv.takeOne(selected);
        hearts(m);
        sfx(voice(m.type));
        return true;
    }

    /** Comida que faz cada animal se reproduzir. */
    /** Animais de fazenda que seguem a comida favorita na mao do jogador. */
    private static boolean followsFood(Mob m) {
        if (m.tamed || m.rider >= 0 || m.sleeping || m.loveTime > 0) return false; // apaixonado procura o par
        switch (m.type) {
            case Mob.CAPY: case Mob.CHICKEN: case Mob.SHEEP: case Mob.COW: case Mob.PIG: case Mob.HORSE:
            case Mob.DONKEY: case Mob.GOAT: case Mob.LLAMA: case Mob.RABBIT: case Mob.TURTLE: case Mob.PANDA:
            case Mob.FROG: case Mob.ARMADILLO: case Mob.CAMEL:
            case Mob.GIRAFFE: case Mob.ELEPHANT: case Mob.SHROOMLING:
                return true;
            default:
                return false;
        }
    }

    public static int breedFood(int type) {
        switch (type) {
            case Mob.CHICKEN: case Mob.TURTLE: return Items.SEEDS;
            case Mob.PIG: return Items.APPLE;
            case Mob.HORSE: case Mob.DONKEY: return Items.GOLDEN_APPLE;
            case Mob.RABBIT: return Blocks.FLOWER_YELLOW;
            case Mob.POLAR: return Items.FISH_RAW;
            case Mob.PANDA: return Blocks.SAPLING;
            case Mob.FROG: return Items.SEEDS;
            case Mob.ARMADILLO: return Items.STRING;
            case Mob.CAMEL: return Blocks.CACTUS;
            case Mob.GIRAFFE: return Items.APPLE;
            case Mob.SHROOMLING: return Items.MUSHROOM;
            default: return Items.WHEAT_ITEM;
        }
    }

    /** Som de cada criatura (0 = silenciosa). */
    private static int voice(int type) {
        switch (type) {
            case Mob.CAPY: return Audio.CAPY;
            case Mob.CHICKEN: return Audio.CHICKEN;
            case Mob.ARCHER: case Mob.FROST: return Audio.ARCHER;
            case Mob.DOG: return Audio.DOG;
            case Mob.SHEEP: case Mob.GOAT: return Audio.SHEEP;
            case Mob.BOSS: return Audio.BOSS;
            case Mob.COW: case Mob.ELEPHANT: return Audio.COW;
            case Mob.PIG: return Audio.PIG;
            case Mob.HORSE: case Mob.LLAMA: case Mob.DONKEY: case Mob.CAMEL: return Audio.HORSE;
            case Mob.WOLF: case Mob.POLAR: return Audio.DOG;
            case Mob.PARROT: return Audio.CHICKEN;
            case Mob.CAVE_SPIDER: return Audio.SPIDER;
            case Mob.PANDA: return Audio.PIG;
            case Mob.CAT: return Audio.CAT;
            case Mob.BEE: return Audio.BEE;
            case Mob.SPIDER: return Audio.SPIDER;
            case Mob.SHADOW: case Mob.DROWNED: case Mob.IMP: case Mob.GOLEM: return Audio.SHADOW;
            default: return 0;
        }
    }

    /** Coracoes escuros saem da criatura a cada golpe: 1 por ponto de dano (ate 8). */
    private void damageHearts(Mob m, float dmg) {
        if (!particlesOn || dmg <= 0) return;
        int n = Math.max(1, Math.min(8, Math.round(dmg)));
        for (int i = 0; i < n && particles.size() < 300; i++) {
            Particle q = new Particle();
            // nascem no alto da criatura, puxados para o lado de quem bateu
            double tx = p.x - m.x, tz = p.z - m.z, tl = Math.sqrt(tx * tx + tz * tz) + 1e-6;
            q.x = m.x + tx / tl * m.w * 0.6 + (rnd.nextFloat() - 0.5f) * m.w;
            q.y = m.y + m.h * 0.85f + rnd.nextFloat() * 0.35f;
            q.z = m.z + tz / tl * m.w * 0.6 + (rnd.nextFloat() - 0.5f) * m.w;
            q.vx = (rnd.nextFloat() - 0.5f) * 1.2f;
            q.vz = (rnd.nextFloat() - 0.5f) * 1.2f;
            q.vy = 0.9f + rnd.nextFloat() * 0.6f;
            q.life = 0.9f + rnd.nextFloat() * 0.3f;
            q.size = 0.15f;
            q.tile = Tex.HEART_DARK;
            q.smoke = true;
            particles.add(q);
        }
    }

    public void damageHeartsTest(Mob m, float dmg) { damageHearts(m, dmg); }

    void hearts(Mob m) {
        if (!particlesOn) return;
        for (int i = 0; i < 4 && particles.size() < 300; i++) {
            Particle q = new Particle();
            q.x = m.x + (rnd.nextFloat() - 0.5f) * 0.6f;
            q.y = m.y + m.h + 0.2f;
            q.z = m.z + (rnd.nextFloat() - 0.5f) * 0.6f;
            q.vy = 0.8f;
            q.life = 1.2f;
            q.size = 0.16f;
            q.tile = Tex.HEART_FULL;
            q.smoke = true;
            particles.add(q);
        }
    }

    // ---------------------------------------------------------------- clima
    /** 4.6: segundos que faltam do arco-iris. */
    public float rainbowT;
    private boolean hadStars;

    /** A cada 5 dias, a noite tem muitas estrelas cadentes. */
    public boolean starNight() { return day() % 5 == 3 && daylight() < 0.35f && !raining; }

    public void weatherTest(float dt) { weatherTick(dt); }

    private void weatherTick(float dt) {
        if (flash > 0) flash = Math.max(0, flash - dt * 3f);
        if (boltT > 0) boltT -= dt;
        if (parkour) {
            raining = false;
            rainLevel = 0;
            return;
        }
        if (rainOpt == 2) {
            raining = storm = false;
            weatherTime = Math.max(weatherTime, 60);
        }
        if (rainbowT > 0) rainbowT -= dt;
        boolean sn = starNight();
        if (sn && !hadStars && !inAbyss()) sayAll("Noite de chuva de estrelas! Olhe para o céu");
        hadStars = sn;
        weatherTime -= dt;
        if (weatherTime <= 0) {
            raining = !raining;
            if (!raining && !isNight()) {
                rainbowT = 110;
                sayAll("A chuva passou. Olhe o arco-íris!");
            }
            weatherTime = rainOpt == 1 ? raining ? 120 + rnd.nextFloat() * 180 : 500 + rnd.nextFloat() * 900
                    : raining ? 60 + rnd.nextFloat() * 70 : 1500 + rnd.nextFloat() * 1800;
            storm = raining && rnd.nextFloat() < (rainOpt == 1 ? 0.4f : 0.2f);
            thunderIn = 4 + rnd.nextFloat() * 8;
        }
        float want = raining ? 1 : 0;
        rainLevel += (want - rainLevel) * Math.min(1, dt * 0.25f);
        if (Math.abs(rainLevel - want) < 0.002f) rainLevel = want;
        if (storm && rainLevel > 0.7f && !inAbyss()) {
            thunderIn -= dt;
            if (thunderIn <= 0) {
                thunderIn = 7 + rnd.nextFloat() * 16;
                double a = rnd.nextDouble() * Math.PI * 2, r = 8 + rnd.nextDouble() * 30;
                strike((int) Math.floor(p.x + Math.cos(a) * r), (int) Math.floor(p.z + Math.sin(a) * r));
            }
        }
    }

    // ---------------------------------------------------------------- 3.4: mecanismos
    /** Posicoes de alavancas, botoes, placas, fios, portas de ferro, pistoes e coletores. */
    public final HashSet<Long> mechs = new HashSet<Long>();
    /** 3.4: 0 pacifico, 1 normal, 2 dificil. */
    public int difficulty = 1;
    public static final String[] DIFF_NAMES = {"Pacífico", "Normal", "Difícil"};
    /** Missoes ja cumpridas: chave = id do morador << 16 | dia. */
    public final HashSet<Long> questsDone = new HashSet<Long>();
    public final HashMap<Long, Float> buttonTime = new HashMap<Long, Float>();
    private float mechClock, collectClock;
    private final HashSet<Long> powered = new HashSet<Long>();
    private final ArrayList<Long> mechTmp = new ArrayList<Long>();
    private final java.util.ArrayDeque<Long> bfs = new java.util.ArrayDeque<Long>();

    private static int kx(long k) { return ((int) (k >> 32)) << 6 >> 6; }
    private static int ky(long k) { return (int) (k & 63); }
    private static int kz(long k) { return ((int) ((k >> 6) & 0x3FFFFFF)) << 6 >> 6; }

    private static final int[][] D6 = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};

    private boolean activeSource(int b, int meta) {
        return (b == Blocks.LEVER || b == Blocks.BUTTON || b == Blocks.PLATE) && (meta & 1) != 0;
    }

    /** Recalcula a energia (10 vezes por segundo): placas, botoes, fios e o que eles ligam. */
    private void mechTick(float dt) {
        if (mechs.isEmpty()) return;
        // botoes voltam sozinhos
        if (!buttonTime.isEmpty()) {
            java.util.Iterator<java.util.Map.Entry<Long, Float>> it = buttonTime.entrySet().iterator();
            while (it.hasNext()) {
                java.util.Map.Entry<Long, Float> e = it.next();
                float t = e.getValue() - dt;
                if (t <= 0) {
                    long k = e.getKey();
                    if (world.get(kx(k), ky(k), kz(k)) == Blocks.BUTTON) world.setMeta(kx(k), ky(k), kz(k), 0);
                    it.remove();
                } else e.setValue(t);
            }
        }
        collectClock += dt;
        if (collectClock >= 0.25f) {
            collectClock = 0;
            collectorsTick();
        }
        mechClock += dt;
        if (mechClock < 0.1f) return;
        mechClock = 0;
        mechTmp.clear();
        mechTmp.addAll(mechs);
        // placas de pressao: alguem em cima?
        for (int i = 0; i < mechTmp.size(); i++) {
            long k = mechTmp.get(i);
            int x = kx(k), y = ky(k), z = kz(k);
            if (!world.loaded(x, z)) continue;
            int b = world.get(x, y, z);
            if (!Blocks.isMech(b)) {
                mechs.remove(k);
                continue;
            }
            if (b == Blocks.PLATE) {
                boolean on = standingOn(x, y, z);
                int m = world.meta(x, y, z);
                if (on != ((m & 1) != 0)) {
                    world.setMeta(x, y, z, on ? 1 : 0);
                    sfx(Audio.CLICK);
                }
            }
        }
        // energia: das fontes ativas pelos fios
        powered.clear();
        bfs.clear();
        for (int i = 0; i < mechTmp.size(); i++) {
            long k = mechTmp.get(i);
            int x = kx(k), y = ky(k), z = kz(k);
            if (!world.loaded(x, z)) continue;
            if (!activeSource(world.get(x, y, z), world.meta(x, y, z))) continue;
            for (int[] d : D6) {
                int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                if (ny < 0 || ny >= Chunk.H) continue;
                long nk = key(nx, ny, nz);
                if (powered.add(nk) && world.get(nx, ny, nz) == Blocks.WIRE) bfs.add(nk);
            }
            powered.add(k);
        }
        int guard = 0;
        while (!bfs.isEmpty() && guard++ < 2048) {
            long k = bfs.poll();
            int x = kx(k), y = ky(k), z = kz(k);
            for (int[] d : D6) {
                int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                if (ny < 0 || ny >= Chunk.H) continue;
                long nk = key(nx, ny, nz);
                if (powered.add(nk) && world.get(nx, ny, nz) == Blocks.WIRE) bfs.add(nk);
            }
        }
        // consumidores
        for (int i = 0; i < mechTmp.size(); i++) {
            long k = mechTmp.get(i);
            int x = kx(k), y = ky(k), z = kz(k);
            if (!world.loaded(x, z)) continue;
            int b = world.get(x, y, z), m = world.meta(x, y, z);
            boolean on = powered.contains(k);
            if (b == Blocks.WIRE) {
                if (on != ((m & 1) != 0)) world.setMeta(x, y, z, on ? 1 : 0);
            } else if (b == Blocks.IRON_DOOR && (m & 8) == 0) {
                on |= powered.contains(key(x, y + 1, z));
                if (on != ((m & 4) != 0)) {
                    world.setMeta(x, y, z, m ^ 4);
                    if (world.get(x, y + 1, z) == Blocks.IRON_DOOR) world.setMeta(x, y + 1, z, world.meta(x, y + 1, z) ^ 4);
                    sfx(Audio.DOOR);
                }
            } else if (b == Blocks.PISTON) {
                boolean ext = (m & 8) != 0;
                if (on && !ext) pistonPush(x, y, z, m & 7);
                else if (!on && ext) pistonPull(x, y, z, m & 7);
            }
        }
    }

    private boolean standingOn(int x, int y, int z) {
        for (int j = 0; j < players; j++) {
            Entity e = playerEntity(j);
            if (Math.floor(e.x) == x && Math.floor(e.z) == z && e.y >= y - 0.05 && e.y < y + 0.6) return true;
        }
        for (int i = 0; i < mobs.size(); i++) {
            Mob e = mobs.get(i);
            if (Math.floor(e.x) == x && Math.floor(e.z) == z && e.y >= y - 0.05 && e.y < y + 0.6) return true;
        }
        return false;
    }

    private boolean pushable(int b) {
        if (b == Blocks.BEDROCK || b == Blocks.PISTON_HEAD || b == Blocks.PISTON || b == Blocks.SPAWNER) return false;
        if (Blocks.isDoor(b) || Blocks.chestLike(b) || Blocks.oven(b) || b == Blocks.TUB || b == Blocks.BED || b == Blocks.SIGN) return false;
        if (Blocks.isMech(b) || b == Blocks.BREWING_STAND || b == Blocks.ENCHANT_TABLE || b == Blocks.BEEHIVE) return false;
        return Blocks.HARD[b] >= 0;
    }

    /** Pistao liga: empurra ate 12 blocos em linha e estica a cabeca. */
    public boolean pistonPush(int x, int y, int z, int face) {
        int[] d = D6[face];
        int len = 0;
        while (true) {
            int k = len + 1;
            int bx = x + d[0] * k, by = y + d[1] * k, bz = z + d[2] * k;
            if (by < 1 || by >= Chunk.H - 1 || !world.loaded(bx, bz)) return false;
            int b = world.get(bx, by, bz);
            if (Blocks.replaceable(b) || b == Blocks.FIRE) break;
            if (!pushable(b) || Blocks.needsSupport(b)) return false;
            if (++len > 12) return false;
        }
        for (int k = len; k >= 1; k--) {
            int sx = x + d[0] * k, sy = y + d[1] * k, sz = z + d[2] * k;
            int tx = sx + d[0], ty = sy + d[1], tz = sz + d[2];
            world.set(tx, ty, tz, world.get(sx, sy, sz), world.meta(sx, sy, sz));
            pushEntities(tx, ty, tz, d);
        }
        int hx = x + d[0], hy = y + d[1], hz = z + d[2];
        world.set(hx, hy, hz, Blocks.PISTON_HEAD, face);
        pushEntities(hx, hy, hz, d);
        world.setMeta(x, y, z, face | 8);
        sfx(Audio.PLACE_HARD);
        return true;
    }

    public void pistonPull(int x, int y, int z, int face) {
        int[] d = D6[face];
        int hx = x + d[0], hy = y + d[1], hz = z + d[2];
        if (world.get(hx, hy, hz) == Blocks.PISTON_HEAD) world.set(hx, hy, hz, Blocks.AIR);
        if (world.get(x, y, z) == Blocks.PISTON) world.setMeta(x, y, z, face);
        sfx(Audio.PLACE_WOOD);
    }

    /** Quem estava onde o bloco entrou e empurrado junto (elevador!). */
    private void pushEntities(int x, int y, int z, int[] d) {
        for (int j = 0; j < players; j++) {
            Entity e = playerEntity(j);
            if (e.intersectsBlock(x, y, z)) {
                e.x += d[0];
                e.y += d[1] > 0 ? (y + 1.0 - e.y) : d[1];
                e.z += d[2];
                if (d[1] > 0) e.vy = Math.max(e.vy, 0);
            }
        }
        for (int i = 0; i < mobs.size(); i++) {
            Mob e = mobs.get(i);
            if (e.intersectsBlock(x, y, z)) {
                e.x += d[0];
                e.y += d[1] > 0 ? (y + 1.0 - e.y) : d[1];
                e.z += d[2];
            }
        }
    }

    /** Coletor: puxa itens caidos em cima dele para o bau embaixo (ou ao lado). */
    private void collectorsTick() {
        for (Long k : mechs) {
            int x = kx(k), y = ky(k), z = kz(k);
            if (!world.loaded(x, z) || world.get(x, y, z) != Blocks.COLLECTOR) continue;
            Container ct = containers.get(key(x, y - 1, z));
            if (ct == null || !ct.chest()) {
                ct = null;
                for (int q = 2; q < 6 && ct == null; q++) {
                    Container c2 = containers.get(key(x + D6[q][0], y, z + D6[q][2]));
                    if (c2 != null && c2.chest()) ct = c2;
                }
            }
            if (ct == null) continue;
            for (int i = drops.size() - 1; i >= 0; i--) {
                Drop dr = drops.get(i);
                double dx = dr.x - (x + 0.5), dz = dr.z - (z + 0.5), dy = dr.y - (y + 1);
                if (Math.abs(dx) > 1.1 || Math.abs(dz) > 1.1 || dy < -0.3 || dy > 1.6) continue;
                int left = ct.inv.add(dr.item, dr.count, dr.wear);
                if (left == dr.count) continue;
                if (left <= 0) drops.remove(i);
                else dr.count = left;
            }
        }
    }

    // ---------------------------------------------------------------- 3.3: tempestade
    /** Tempestade (chuva com raios); nao e salva: a proxima chuva sorteia de novo. */
    public boolean storm;
    private float thunderIn = 10;
    /** Clarao do raio (0..1), raio visivel (s) e onde caiu. */
    public float flash, boltT;
    public double boltX, boltY, boltZ;
    public int boltSeed;

    public void invulnTest(float v) { invuln = v; }

    // ---------------------------------------------------------------- 3.5: Abismo de Brasa
    public boolean inAbyss() { return WorldGen.isAbyss((int) Math.floor(p.x)); }

    private final java.util.ArrayDeque<int[]> pq = new java.util.ArrayDeque<int[]>();

    /** Acende o portal: o ar em (x,y,z) precisa estar cercado por pedra runica num plano vertical. */
    public boolean lightPortal(int x, int y, int z) {
        for (int axis = 0; axis < 2; axis++) {
            ArrayList<int[]> cells = portalCells(x, y, z, axis);
            if (cells == null || cells.size() < 4) continue;
            for (int[] c : cells) world.set(c[0], c[1], c[2], Blocks.PORTAL, axis);
            return true;
        }
        return false;
    }

    /** Celulas de ar do plano (axis 0: varia x; 1: varia z) fechadas por pedra runica; null se nao fecha. */
    private ArrayList<int[]> portalCells(int x, int y, int z, int axis) {
        int b0 = world.get(x, y, z);
        if (b0 != Blocks.AIR && b0 != Blocks.FIRE) return null;
        ArrayList<int[]> out = new ArrayList<int[]>();
        HashSet<Long> seen = new HashSet<Long>();
        pq.clear();
        pq.add(new int[]{x, y, z});
        seen.add(key(x, y, z));
        while (!pq.isEmpty()) {
            int[] c = pq.poll();
            out.add(c);
            if (out.size() > 21) return null;
            int[][] nb = axis == 0 ? new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}}
                    : new int[][]{{0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
            for (int[] d : nb) {
                int nx = c[0] + d[0], ny = c[1] + d[1], nz = c[2] + d[2];
                if (ny <= 0 || ny >= Chunk.H - 1) return null;
                int b = world.get(nx, ny, nz);
                if (b == Blocks.RUNESTONE) continue;
                if (b != Blocks.AIR && b != Blocks.FIRE) return null;
                if (seen.add(key(nx, ny, nz))) pq.add(new int[]{nx, ny, nz});
            }
        }
        return out;
    }

    /** Apaga o veu do portal ligado a (x,y,z). */
    private void clearPortal(int x, int y, int z) {
        if (world.get(x, y, z) != Blocks.PORTAL) return;
        pq.clear();
        pq.add(new int[]{x, y, z});
        int n = 0;
        while (!pq.isEmpty() && n < 64) {
            int[] c = pq.poll();
            if (world.get(c[0], c[1], c[2]) != Blocks.PORTAL) continue;
            world.set(c[0], c[1], c[2], Blocks.AIR);
            n++;
            for (int[] d : D6) if (world.get(c[0] + d[0], c[1] + d[1], c[2] + d[2]) == Blocks.PORTAL)
                pq.add(new int[]{c[0] + d[0], c[1] + d[1], c[2] + d[2]});
        }
    }

    private void portalTick(float dt) {
        int bx = (int) Math.floor(p.x), bz = (int) Math.floor(p.z);
        boolean in = world.get(bx, (int) Math.floor(p.y + 0.2), bz) == Blocks.PORTAL
                || world.get(bx, (int) Math.floor(p.y + 1.2), bz) == Blocks.PORTAL;
        if (!in) {
            // depois de atravessar, precisa sair do veu um instante antes de voltar
            p.portalTime = 0;
            if (p.portalCd > 0) p.portalCd -= dt;
            return;
        }
        if (p.portalCd > 0) return;
        p.portalTime += dt;
        if (p.portalTime >= (creative ? 0.5f : 2f)) travel();
    }

    /** Atravessa o portal: mundo normal <-> Abismo (1 bloco no Abismo = 8 no mundo normal). */
    public void travel() {
        boolean toAbyss = !inAbyss();
        int fx = (int) Math.floor(p.x), fz = (int) Math.floor(p.z);
        int tx = toAbyss ? WorldGen.ABYSS_X + (fx >> 3) : (fx - WorldGen.ABYSS_X) * 8;
        int tz = toAbyss ? (fz >> 3) : fz * 8;
        for (int cx = (tx >> 4) - 1; cx <= (tx >> 4) + 1; cx++)
            for (int cz = (tz >> 4) - 1; cz <= (tz >> 4) + 1; cz++) world.load(cx, cz);
        int[] found = null;
        for (int r = 0; r <= 12 && found == null; r++)
            for (int x = tx - r; x <= tx + r && found == null; x++)
                for (int z = tz - r; z <= tz + r && found == null; z++) {
                    if (Math.max(Math.abs(x - tx), Math.abs(z - tz)) != r || !world.loaded(x, z)) continue;
                    for (int y = 1; y < Chunk.H - 1; y++)
                        if (world.get(x, y, z) == Blocks.PORTAL && world.get(x, y - 1, z) != Blocks.PORTAL) {
                            found = new int[]{x, y, z};
                            break;
                        }
                }
        if (found == null) found = buildPortal(tx, tz, toAbyss);
        closeUi();
        Mob rb = ridingBoat();
        if (rb != null) dismount(rb);
        p.x = found[0] + 0.5;
        p.y = found[1];
        p.z = found[2] + 0.5;
        p.vx = p.vy = p.vz = 0;
        p.portalTime = 0;
        p.portalCd = 0.8f;
        sfx(Audio.ENCHANT);
        say(toAbyss ? "Abismo de Brasa! Cuidado com a lava" : "De volta ao seu mundo");
        if (toAbyss) unlock(ACH_ABYSS);
    }

    /** Constroi um portal de volta perto de (tx,tz) num lugar seguro; devolve a celula de baixo do veu. */
    private int[] buildPortal(int tx, int tz, boolean abyss) {
        int gy = -1;
        if (abyss) {
            for (int y = 50; y > WorldGen.ABYSS_LAVA + 1; y--)
                if (Blocks.SOLID[world.get(tx, y - 1, tz)] && world.get(tx, y, tz) == Blocks.AIR
                        && world.get(tx, y + 1, tz) == Blocks.AIR && world.get(tx, y + 2, tz) == Blocks.AIR) {
                    gy = y;
                    break;
                }
            if (gy < 0) gy = 34;
        } else {
            int top = world.top(tx, tz);
            gy = Math.max(top + 1, WorldGen.SEA + 1);
            if (gy > Chunk.H - 6) gy = Chunk.H - 6;
        }
        // area livre, chao firme e moldura (por dentro 2 x 3, ao longo de X)
        for (int x = tx - 2; x <= tx + 3; x++)
            for (int z = tz - 2; z <= tz + 2; z++) {
                if (!Blocks.SOLID[world.get(x, gy - 1, z)] || world.get(x, gy - 1, z) == Blocks.LAVA)
                    world.set(x, gy - 1, z, abyss ? Blocks.BASALT : Blocks.COBBLE);
                for (int y = gy; y <= gy + 4; y++) world.set(x, y, z, Blocks.AIR);
            }
        for (int x = tx - 1; x <= tx + 2; x++) {
            world.set(x, gy - 1, tz, Blocks.RUNESTONE);
            world.set(x, gy + 3, tz, Blocks.RUNESTONE);
        }
        for (int y = gy; y <= gy + 2; y++) {
            world.set(tx - 1, y, tz, Blocks.RUNESTONE);
            world.set(tx + 2, y, tz, Blocks.RUNESTONE);
            world.set(tx, y, tz, Blocks.PORTAL, 0);
            world.set(tx + 1, y, tz, Blocks.PORTAL, 0);
        }
        return new int[]{tx, gy, tz};
    }

    public void spawnAbyssTest(int type) { spawnAbyss(type); }

    /** Monstros do Abismo surgem em qualquer luz, em chao firme longe da lava. */
    private void spawnAbyss(int type) {
        double a = rnd.nextDouble() * Math.PI * 2, d = 12 + rnd.nextDouble() * 14;
        int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
        if (!world.loaded(x, z)) return;
        for (int y = Chunk.H - 4; y > WorldGen.ABYSS_LAVA + 1; y--) {
            int below = world.get(x, y - 1, z);
            if (!Blocks.SOLID[below] || below == Blocks.LAVA) continue;
            if (world.get(x, y, z) != Blocks.AIR || world.get(x, y + 1, z) != Blocks.AIR || world.get(x, y + 2, z) != Blocks.AIR) continue;
            Mob m = new Mob(type, x + 0.5, y, z + 0.5);
            if (!m.boxFree(world, m.x, m.y, m.z)) return;
            giveArmor(m);
            mobs.add(m);
            return;
        }
    }

    /** Para testes: interage com o bloco em (x,y,z) como se o jogador usasse. */
    public void mechSet(int x, int y, int z, int b, int meta) {
        world.set(x, y, z, b, meta);
        if (Blocks.isMech(b)) mechs.add(key(x, y, z));
    }

    public void mechTickTest(float dt) { mechTick(dt); }

    /** Para testes: roda so o efeito de tochas/fogo/lava. */
    public void envTickTest(float dt) { torchFx(dt); }

    /** Raio cai no topo da coluna (x,z): clarao, trovao, dano perto e as vezes fogo. */
    public void strike(int x, int z) {
        int top = world.top(x, z);
        if (top <= 0) return;
        int tb = world.get(x, top, z);
        boltX = x + 0.5;
        boltY = top + 1;
        boltZ = z + 0.5;
        boltT = 0.35f;
        boltSeed = rnd.nextInt();
        flash = 1f;
        sfx(Audio.THUNDER);
        if (!Blocks.liquid(tb) && Blocks.SOLID[tb] && world.get(x, top + 1, z) == Blocks.AIR && rnd.nextFloat() < 0.6f)
            world.set(x, top + 1, z, Blocks.FIRE);
        if (Math.hypot(p.x - boltX, p.z - boltZ) < 2.5 && Math.abs(p.y - boltY) < 3) damage(5);
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (Math.hypot(m.x - boltX, m.z - boltZ) < 2.5 && Math.abs(m.y - boltY) < 3 && m.type != Mob.BOSS) {
                m.health -= 8;
                m.hurtTime = 0.3f;
            }
        }
    }

    /** Bioma onde o jogador ligado esta. */
    public int biomeHere() { return world.gen.biome((int) Math.floor(p.x), (int) Math.floor(p.z)); }

    // ---------------------------------------------------------------- explosao
    private void explode(double x, double y, double z, float power) {
        sfx(Audio.EXPLODE);
        int r = (int) Math.ceil(power);
        if (!creative) {
            int cx = (int) Math.floor(x), cy = (int) Math.floor(y), cz = (int) Math.floor(z);
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++)
                    for (int dx = -r; dx <= r; dx++) {
                        double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (d > power - rnd.nextFloat() * 0.6f) continue;
                        int bx = cx + dx, by = cy + dy, bz = cz + dz;
                        int b = world.get(bx, by, bz);
                        if (b == Blocks.AIR || Blocks.wet(b) || Blocks.chestLike(b) || Blocks.oven(b) || b == Blocks.TUB
                                || Blocks.HARD[b] < 0 || by <= 0) continue;
                        int meta = world.meta(bx, by, bz);
                        world.set(bx, by, bz, Blocks.AIR);
                        burst(b, bx, by, bz);
                        if (rnd.nextFloat() < 0.3f) blockDrops(b, meta, bx, by, bz);
                    }
        }
        for (int i = 0; i < 24 && particlesOn && particles.size() < 300; i++) {
            Particle q = new Particle();
            q.x = x + (rnd.nextFloat() - 0.5f) * 2;
            q.y = y + (rnd.nextFloat() - 0.5f) * 2;
            q.z = z + (rnd.nextFloat() - 0.5f) * 2;
            q.vx = (rnd.nextFloat() - 0.5f) * 3;
            q.vy = rnd.nextFloat() * 2;
            q.vz = (rnd.nextFloat() - 0.5f) * 3;
            q.life = 1.4f + rnd.nextFloat();
            q.size = 0.45f;
            q.tile = Tex.SMOKE;
            q.smoke = true;
            particles.add(q);
        }
        int was = cur;
        float reach = power * 2;
        for (int i = 0; i < players; i++) {
            bind(i);
            double dx = p.x - x, dy = p.y + 0.9 - y, dz = p.z - z;
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < reach * 3) p.rumble = Math.max(p.rumble, (int) (380 * (1 - d / (reach * 3))) + 60);
            if (d < reach && !dead) {
                mobDamage((float) ((1 - d / reach) * 15));
                kx = dx / (d + 0.1) * 9;
                kz = dz / (d + 0.1) * 9;
                p.vy = 6;
            }
        }
        bind(was);
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            double dx = m.x - x, dz = m.z - z, d = Math.sqrt(dx * dx + dz * dz);
            if (d < reach && d > 0.1) attack(m, (float) ((1 - d / reach) * 12), 1.5f);
        }
    }

    /** Empurra o jogador ligado. */
    void push(double vx, double vy, double vz) {
        kx = vx;
        kz = vz;
        if (p.onGround) p.vy = vy;
    }

    // ---------------------------------------------------------------- 4.1: cuidar dos bichos
    public Mob careMob;
    public static final String[] OUTFIT = {"nenhuma", "laço", "chapéu", "capa"};

    /** O bicho feliz traz um presente de vez em quando. Esquecer dele nao faz mal nenhum. */
    private void careTick(Mob m, float dt, double dist) {
        m.happy = Math.max(0, m.happy - dt * 0.12f);
        if (dist > 12 || m.happy < 40 || m.baby) return;
        m.giftT += dt * m.happy / 100;
        if (m.giftT < 150 - 25 * m.friend()) return;
        m.giftT = 0;
        m.love += 2;
        int[] gift = {Items.APPLE, Items.APPLE, Items.FEATHER, Items.CARROT, Items.BONE, Items.HONEY, Items.GOLD_NUGGET, Items.EMERALD};
        // os amigos de verdade trazem coisas melhores
        spawnDrop(gift[Math.max(rnd.nextInt(gift.length), m.friend() == 3 ? rnd.nextInt(gift.length) : 0)], 1, 0, m.x, m.y + 0.8, m.z);
        hearts(m);
        say((m.name.length() > 0 ? m.name : "O bichinho") + " trouxe um presente para você!");
    }

    public static final String[] FRIEND = {"", "amigo", "grande amigo", "amigo inseparável"};

    /** Mais amizade; devolve o aviso se subiu de nivel. */
    public String befriend(Mob m, int n) {
        int was = m.friend();
        m.love += n;
        if (m.friend() == was) return null;
        hearts(m);
        sfx(Audio.LEVEL_UP);
        int k = m.friend();
        return (m.name.length() > 0 ? m.name : Album.mobName(m)) + " virou seu " + FRIEND[k] + "! "
                + (k == 3 ? "Presentes melhores" : m.type == Mob.DOG ? "Ele luta melhor" : m.mount() ? "Ele corre mais" : "Traz presentes mais rápido");
    }

    /** 0 carinho, 1 banho, 2 roupinha, 3 coleira, 4 sentar, 5 girar, 6 dar a pata. */
    public String care(int act) {
        Mob m = careMob;
        if (m == null || m.health <= 0) return "O bichinho saiu de perto";
        String who = m.name.length() > 0 ? m.name : "Ele";
        int v = voice(m.type);
        if (act == 0 || act == 1) {
            String up = m.happy < 90 ? befriend(m, act == 0 ? 1 : 2) : null;
            m.happy = Math.min(100, m.happy + (act == 0 ? 25 : 40));
            if (act == 0) {
                m.petted = true;
                album.event(Album.PET, 1);
                skills.gain(Skills.CARER, 1);
            }
            else m.bathed = true;
            hearts(m);
            if (act == 1) for (int i = 0; i < 14; i++) puff(m.x, m.y + m.h * 0.6, m.z, Tex.BUBBLE, 0.8f);
            sfx(act == 1 ? Audio.SPLASH : v != 0 ? v : Audio.PICKUP);
            if (m.petted && m.bathed) unlock(ACH_CARE);
            if (up != null) return up;
            return act == 0 ? who + " adorou o carinho!" : who + " está limpinho e cheiroso!";
        }
        if (act == 2) {
            m.outfit = (m.outfit + 1) % OUTFIT.length;
            return null;
        }
        if (act == 3) {
            m.collar = (m.collar + 1) % 9;
            return null;
        }
        m.sitting = act == 4;
        m.fetch = false;
        if (act > 4) {
            m.trick = act - 4;
            m.trickT = act == 5 ? 1.2f : 2f;
        }
        m.yaw = (float) Math.atan2(-(p.x - m.x), -(p.z - m.z));
        m.happy = Math.min(100, m.happy + 5);
        hearts(m);
        sfx(Audio.DOG);
        return act == 4 ? who + " sentou!" : act == 5 ? who + " girou!" : who + " deu a pata!";
    }

    void attack(Mob m, float dmg, float knock) {
        if (m.type == Mob.WHALE) {
            say("A baleia é protegida. Nade perto dela!");
            return;
        }
        if (m.bigBoss()) {
            dmg = adv.bossDamage(m, dmg, p.x, p.z);
            if (dmg <= 0) return;
            m.health -= dmg;
            m.hurtTime = 0.25f;
            damageHearts(m, dmg);
            sfx(Audio.HIT);
            return;
        }
        if (m.armor > 0) dmg *= m.armor == 2 ? 0.6f : 0.75f;
        if (m.type == Mob.ARMADILLO && m.rolled > 0) {
            dmg *= 0.25f;
            knock *= 0.3f;
        }
        if (m.neutral() && !creative) {
            m.angry = true;
            if (m.type == Mob.WOLF)
                for (int i = 0; i < mobs.size(); i++) {
                    Mob o = mobs.get(i);
                    if (o.type == Mob.WOLF && Math.abs(o.x - m.x) + Math.abs(o.z - m.z) < 16) o.angry = true;
                }
        }
        if (m.type == Mob.VILLAGER) m.sleeping = false;
        m.health -= dmg;
        m.hurtTime = 0.3f;
        damageHearts(m, dmg);
        sfx(Audio.HIT);
        double dx = m.x - p.x, dz = m.z - p.z, l = Math.sqrt(dx * dx + dz * dz) + 1e-6;
        m.vx = dx / l * 5 * knock;
        m.vz = dz / l * 5 * knock;
        m.vy = 4 * knock;
        if (m.type == Mob.CAPY) {
            m.fleeTime = 4;
            sfx(Audio.CAPY);
        }
        if (m.type == Mob.SHEEP || m.type == Mob.VILLAGER || (m.type == Mob.DOG && !m.tamed)) m.fleeTime = 3;
        if (m.type == Mob.SHEEP) sfx(Audio.SHEEP);
        if (m.animal() && m.type != Mob.CAPY && m.type != Mob.SHEEP || m.type == Mob.FOX || m.type == Mob.CAT && !m.tamed
                || m.aquatic()) {
            m.fleeTime = 3;
            int v = voice(m.type);
            if (v != 0) sfx(v);
        }
        if (m.type == Mob.BEE && !creative)
            for (int i = 0; i < mobs.size(); i++) {
                Mob o = mobs.get(i);
                if (o.type == Mob.BEE && Math.abs(o.x - m.x) + Math.abs(o.z - m.z) < 12) o.angry = true;
            }
        // o cachorro ajuda o dono a lutar
        if (m.hostile())
            for (int i = 0; i < mobs.size(); i++) {
                Mob d = mobs.get(i);
                if (d.type == Mob.DOG && d.tamed && d.owner == cur && !d.sitting) d.target = m;
            }
    }

    public void damage(float d) {
        if (creative || parkour || dead || invuln > 0 || d <= 0) return;
        if (p.downT > 0 && p.y > -15) return;
        if (difficulty == 0) d *= 0.5f;
        else if (difficulty == 2) d *= 1.5f;
        if (help[cur] > 0) d *= help[cur] == 1 ? 0.5f : 0.25f;
        p.health -= d;
        sfx(Audio.HURT);
        invuln = 0.5f;
        hurtFlash = 0.35f;
        p.rumble = Math.max(p.rumble, (int) Math.min(400, 90 + d * 35));
        if (p.health <= 0) {
            // em dupla: cai e espera o amigo levantar, se ele estiver de pe
            if (players > 1 && !playerOut(1 - cur) && p.downT <= 0 && p.y > -15) {
                p.health = 1;
                p.downT = DOWN_TIME;
                p.reviveT = 0;
                p.sprinting = p.gliding = false;
                sleeping = false;
                closeUi();
                return;
            }
            die();
        }
    }

    /** 3.7: tempo caido antes de morrer e tempo que o amigo precisa segurar para levantar. */
    public static final float DOWN_TIME = 20, REVIVE_TIME = 3;
    private final boolean[] helping = new boolean[2];

    private void die() {
        park.off(cur);
        p.health = 0;
        p.downT = 0;
        dead = true;
        p.deathMark = !inAbyss();
        p.deathX = p.x;
        p.deathZ = p.z;
        p.gliding = false;
        deathTime = 0;
        closeUi();
    }

    /** Jogador caido: nao anda; o amigo levanta agachando (ou segurando usar) por perto. */
    private void downTick(float dt, Controls c) {
        c.moveF = c.moveS = 0;
        c.jump = c.down = c.primary = c.useHold = false;
        c.jumpPulse = 0;
        c.secondaryPresses = 0;
        c.toggleFly = false;
        breakProgress = 0;
        if (world.loaded((int) Math.floor(p.x), (int) Math.floor(p.z))) movePlayer(dt, c);
        if (p.downT <= 0 || dead) return; // caiu no vazio
        if (players < 2) {
            p.downT = 0;
            p.health = 4;
            return;
        }
        int o = 1 - cur;
        if (playerOut(o)) {
            die();
            return;
        }
        if (helping[o] && nearFriend()) {
            p.reviveT += dt;
            if (p.reviveT >= REVIVE_TIME) {
                p.downT = p.reviveT = 0;
                p.health = 8;
                invuln = 2;
                p.air = maxAir();
                sfx(Audio.ACHIEVE);
                unlock(ACH_FRIEND);
                say("De pé! Agradeça ao amigo");
                return;
            }
        } else p.reviveT = Math.max(0, p.reviveT - dt * 2);
        p.downT -= dt;
        if (p.downT <= 0) die();
    }

    private boolean nearFriend() {
        Entity a = ps[0].e, b = ps[1].e;
        return Math.abs(a.x - b.x) < 2.2 && Math.abs(a.z - b.z) < 2.2 && Math.abs(a.y - b.y) < 2;
    }

    /** O amigo caido esta ao alcance deste jogador. */
    public boolean canRevive() { return players > 1 && p.downT <= 0 && ps[1 - cur].e.downT > 0 && nearFriend(); }

    /** Dano de golpe de criatura: reduzido pela armadura. */
    public void mobDamageTest(float d) { mobDamage(d); }

    void mobDamage(float d) {
        if (blocking && !dead) {
            // o escudo segura quase todo o golpe
            d *= 0.1f;
            sfx(Audio.BLOCK);
            sparks(p.x + lookX() * 0.6, eyeY() - 0.35, p.z + lookZ() * 0.6, 0.35f, Tex.C_WHITE);
            if (!creative) wearShield(1 + (int) d);
            kx *= 0.3;
            kz *= 0.3;
        }
        float red = Math.min(0.8f, armor() * 0.04f);
        damage(d * (1 - red) * (1 - 0.06f * skills.has(Skills.FIGHTER)));
    }

    /** Segundos de ar: 15, mais 5 por nivel de Folego na armadura. */
    public float maxAir() {
        int e = 0;
        for (int k = 0; k < 4; k++) e += inv.ench(Inventory.ARMOR0 + k, 2);
        return 15 + 5 * e + (wears(Items.MASK) ? 10 : 0);
    }

    /** O jogador ligado esta vestindo este equipamento de mergulho? */
    public boolean wears(int item) { return inv.id[Inventory.ARMOR0 + Items.armorPiece(item)] == item; }

    /**
     * 3.8: nado livre. Descer, ou nadar olhando para baixo, mergulha; dai em diante o corpo fica na
     * profundidade em que esta e segue o olhar, ate subir a superficie. Devolve false se so esta boiando.
     */
    private boolean diveStep(float dt, Controls c, boolean jump, double mx, double mz) {
        boolean head = headInWater();
        boolean fwd = c.moveF > 0.3f;
        if (c.down || (fwd && pitch < -0.35f)) p.diving = true;
        else if (!head && p.diving) p.diving = false; // chegou a superficie: volta a boiar
        if (!p.diving) return false;
        double sp = p.sprinting ? 4.8 : 3.2;
        if (wears(Items.FLIPPERS)) sp *= 1.45;
        if (p.speedBoost > 0) sp *= 1.4;
        double up = 0;
        if (Math.abs(c.moveF) > 0.1f) up = Math.sin(pitch) * c.moveF * sp;
        if (jump) up = 3.2;
        if (c.down) up = -3.2;
        // fora d'agua a cabeca nao sobe mais: evita quicar na superficie
        if (!head && up > 0 && !jump) up = 0;
        double flat = fwd && !jump && !c.down ? Math.max(0.35, Math.cos(pitch)) : 1;
        p.vx = mx * sp * flat + kx;
        p.vz = mz * sp * flat + kz;
        p.vy += (up - p.vy) * Math.min(1, dt * 7);
        return true;
    }

    /** Ha anemona soltando bolhas ao alcance: da para respirar ali. */
    public boolean nearAirPlant() {
        int x = (int) Math.floor(p.x), y = (int) Math.floor(p.y), z = (int) Math.floor(p.z);
        for (int dy = -2; dy <= 2; dy++)
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++)
                    if (world.get(x + dx, y + dy, z + dz) == Blocks.ANEMONE) return true;
        return false;
    }

    private void splash(double x, double y, double z, int n) {
        for (int i = 0; i < n && particlesOn && particles.size() < 300; i++) {
            Particle q = new Particle();
            double a = rnd.nextFloat() * Math.PI * 2;
            q.x = x + Math.cos(a) * 0.35;
            q.y = y;
            q.z = z + Math.sin(a) * 0.35;
            q.vx = (float) Math.cos(a) * (0.8f + rnd.nextFloat() * 1.6f);
            q.vz = (float) Math.sin(a) * (0.8f + rnd.nextFloat() * 1.6f);
            q.vy = 2.5f + rnd.nextFloat() * 3f;
            q.life = 0.5f + rnd.nextFloat() * 0.4f;
            q.size = 0.07f + rnd.nextFloat() * 0.06f;
            q.tile = Tex.WATER;
            q.su = q.sv = 0.3f;
            particles.add(q);
        }
    }

    private void survival(float dt) {
        // folego: 15 s de ar; depois perde 1 coracao por segundo
        if (headInWater() && p.waterBreath <= 0 && !nearAirPlant() && !inSubmarine()) {
            p.air -= dt;
            if (p.air <= 0) {
                p.air = 0;
                p.drownTick += dt;
                if (p.drownTick >= 1) {
                    p.drownTick = 0;
                    damage(2);
                    say("Sem ar! Suba para respirar");
                }
            }
        } else {
            p.air = Math.min(maxAir(), p.air + dt * 6);
            p.drownTick = 0;
        }
        if (p.deathMark && Math.hypot(p.x - p.deathX, p.z - p.deathZ) < 3) p.deathMark = false;
        if (p.inLava && invuln <= 0 && p.fireResist <= 0) {
            damage(3);
            say("Ai! Lava!");
        }
        if (invuln <= 0 && p.fireResist <= 0 && (world.get((int) Math.floor(p.x), (int) Math.floor(p.y + 0.1), (int) Math.floor(p.z)) == Blocks.FIRE
                || world.get((int) Math.floor(p.x), (int) Math.floor(p.y + 1.0), (int) Math.floor(p.z)) == Blocks.FIRE)) {
            damage(1);
            say("Ai! Fogo!");
        }
        // cacto machuca ao encostar
        double hw = p.w / 2 + 0.06;
        int x0 = (int) Math.floor(p.x - hw), x1 = (int) Math.floor(p.x + hw);
        int z0 = (int) Math.floor(p.z - hw), z1 = (int) Math.floor(p.z + hw);
        int y0 = (int) Math.floor(p.y - 0.05), y1 = (int) Math.floor(p.y + 1.7);
        for (int y = y0; y <= y1; y++)
            for (int z = z0; z <= z1; z++)
                for (int x = x0; x <= x1; x++)
                    if (world.get(x, y, z) == Blocks.CACTUS && invuln <= 0) {
                        damage(1);
                        say("Ai! Cacto");
                    }
        boolean moving = Math.abs(p.vx) + Math.abs(p.vz) > 0.5;
        foodTimer += dt * (moving ? (p.sprinting ? 2.6f : 1.6f) : 1f);
        if (foodTimer >= 40) {
            foodTimer = 0;
            if (food > 0 && difficulty > 0 && help[cur] < 2 && (help[cur] == 0 || rnd.nextBoolean())) food--;
        }
        if (food >= 16 && p.health < 20) {
            regenTimer += dt;
            if (regenTimer >= 3) {
                regenTimer = 0;
                p.health = Math.min(20, p.health + 1);
                foodTimer += 5;
            }
        } else regenTimer = 0;
        if (food == 0) {
            starveTimer += dt;
            if (starveTimer >= 4) {
                starveTimer = 0;
                if (p.health > 1) damage(1);
            }
        } else starveTimer = 0;
    }

    public void respawn() {
        dead = false;
        double[] floor = adv.respawnAt();
        if (floor == null) floor = twin.respawnAt();
        p.health = 20;
        food = 20;
        p.air = maxAir();
        p.xp /= 2;
        p.fishing = false;
        teleportSpawn();
        // em dupla, renasce ao lado do parceiro se ele estiver vivo
        if (players > 1) {
            PState o = ps[1 - cur];
            if (!o.dead && p.boxFree(world, o.e.x + 0.6, o.e.y, o.e.z)) {
                p.x = o.e.x + 0.6;
                p.y = o.e.y;
                p.z = o.e.z;
                fallStartY = p.y;
            }
        }
        if (floor != null) {
            p.x = floor[0];
            p.y = floor[1];
            p.z = floor[2];
            fallStartY = p.y;
        }
    }

    private void teleportSpawn() {
        park.off(cur);
        p.x = spawnX;
        p.y = spawnY;
        p.z = spawnZ;
        p.vx = p.vy = p.vz = 0;
        kx = kz = 0;
        fallStartY = p.y;
        // garante que o ponto continua livre (o jogador pode ter construido em cima)
        if (!p.boxFree(world, p.x, p.y, p.z)) {
            int top = world.top((int) Math.floor(spawnX), (int) Math.floor(spawnZ));
            if (top >= 0) p.y = top + 1;
        }
    }

    // ---------------------------------------------------------------- criaturas
    private boolean skyExposed(Entity e) {
        int l = world.light((int) Math.floor(e.x), (int) Math.floor(e.y + e.h * 0.8), (int) Math.floor(e.z));
        return (l >> 4) >= 12;
    }

    private void updateMobs(float dt) {
        float day = daylight();
        for (int i = mobs.size() - 1; i >= 0; i--) {
            Mob m = mobs.get(i);
            if (players > 1) bind(m.rider >= 0 && m.rider < players ? m.rider
                    : (m.type == Mob.DOG || m.type == Mob.CAT || m.type == Mob.PARROT) && m.tamed && m.owner >= 0 && m.owner < players ? m.owner
                    : nearestPlayer(m.x, m.y, m.z));
            double dx = p.x - m.x, dz = p.z - m.z, dy = p.y - m.y;
            double dist = Math.sqrt(dx * dx + dz * dz);
            boolean loadedHere = world.loaded((int) Math.floor(m.x), (int) Math.floor(m.z));
            if ((m.type == Mob.DOG || m.type == Mob.CAT || m.type == Mob.PARROT) && m.tamed && !m.sitting && (dist > 32 || !loadedHere) && !dead) {
                // cachorro domado acompanha o dono de longe (teletransporta)
                m.x = p.x - Math.sin(p.yaw) * -1.5;
                m.y = p.y;
                m.z = p.z - Math.cos(p.yaw) * -1.5;
                m.vx = m.vy = m.vz = 0;
                continue;
            }
            if (m.puppet) continue; // o minijogo conduz
            if (m.bigBoss()) {
                if (!loadedHere || adv.bossTick(m, dt)) mobs.remove(m);
                else if (m.health <= 0) {
                    mobs.remove(m);
                    adv.defeated(m);
                    m.deathAnim = 0.001f;
                    dyingMobs.add(m);
                }
                continue;
            }
            if (m.happy > 0 && loadedHere) careTick(m, dt, dist);
            if (m.trickT > 0) {
                m.trickT -= dt;
                m.vx = m.vz = 0;
                continue;
            }
            if (loadedHere) leashTick(m, dt);
            if (!loadedHere || dist > 80 || (m.hostile() && (creative || difficulty == 0) && m.type != Mob.BOSS)) {
                if (m.persistent() && m.type != Mob.VILLAGER) continue; // espera o jogador voltar
                mobs.remove(i);
                continue;
            }
            if (m.type == Mob.BOAT) {
                if (boatTick(m, dt)) mobs.remove(i);
                continue;
            }
            if (m.type == Mob.MINECART) {
                if (cartTick(m, dt)) mobs.remove(i);
                continue;
            }
            if (m.type == Mob.BALLOON || m.type == Mob.CAR || m.type == Mob.SUBMARINE) {
                if (vehicleTick(m, dt)) mobs.remove(i);
                continue;
            }
            if (m.mount() && m.rider >= 0) {
                if (m.rider >= players) m.rider = -1;
                else {
                    if (m.hurtTime > 0) m.hurtTime -= dt;
                    if (m.inWater) {
                        m.vy += 12 * dt;
                        if (m.vy > 2.5) m.vy = 2.5;
                    } else m.vy -= 26 * dt;
                    boolean wg = m.onGround;
                    m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
                    if (m.hitH && wg && m.walking) m.vy = 8;
                    if (m.walking) m.walkAnim += dt * 9;
                    if (m.health > 0) continue;
                    dismount(m);
                }
            }
            // 3.3: animal parado vira para olhar o jogador que chega perto
            if (!m.walking && !m.hostile() && !m.sleeping && m.rider < 0 && m.type != Mob.VILLAGER && m.type != Mob.BAT
                    && !m.aquatic()) {
                double ldx = p.x - m.x, ldz = p.z - m.z, ld = ldx * ldx + ldz * ldz;
                if (ld < 36 && ld > 0.5) {
                    float want = (float) Math.atan2(-ldx, -ldz);
                    float diff = want - m.yaw;
                    while (diff > Math.PI) diff -= (float) (2 * Math.PI);
                    while (diff < -Math.PI) diff += (float) (2 * Math.PI);
                    m.yaw += diff * Math.min(1f, dt * 3f);
                }
            }
            boolean fireProof = m.type == Mob.BOSS || m.type == Mob.IMP || m.type == Mob.GOLEM;
            if (!fireProof && world.get((int) Math.floor(m.x), (int) Math.floor(m.y + 0.1), (int) Math.floor(m.z)) == Blocks.FIRE) {
                m.health -= 2 * dt;
                m.hurtTime = 0.1f;
            }
            if (m.inLava && !fireProof) {
                m.health -= 6 * dt;
                m.hurtTime = 0.1f;
            }
            if (m.type == Mob.SHEEP && m.sheared) {
                m.regrow -= dt;
                if (m.regrow <= 0) m.sheared = false;
            }
            if (m.type == Mob.BOSS && !creative && !dead) bossSpecial(m, dt, dist);
            if (m.hurtTime > 0) m.hurtTime -= dt;
            if (m.attackCd > 0) m.attackCd -= dt;
            if (m.breedCd > 0) m.breedCd -= dt;
            if (m.loveTime > 0) m.loveTime -= dt;
            if (m.baby) {
                m.growTime -= dt;
                if (m.growTime <= 0) m.growUp();
            }
            m.soundTimer -= dt;
            if (m.soundTimer <= 0) {
                m.soundTimer = m.animal() ? 8 + rnd.nextFloat() * 10 : 4 + rnd.nextFloat() * 4;
                int v = voice(m.type);
                if (dist < 16 && v != 0 && !((m.type == Mob.DOG || m.type == Mob.CAT) && m.tamed && rnd.nextFloat() > 0.3f)) sfx(v);
            }
            float speed, moveSign = 1;
            m.aiTimer -= dt;
            boolean chasing = false;
            boolean canChase = m.hostile() && !creative && !dead && dist < 22 && Math.abs(dy) < 12;
            double swimVy = Double.NaN;
            Mob scary = m.type == Mob.BOOMER ? catNear(m) : null;
            if ((m.type == Mob.FOX || m.type == Mob.RABBIT || (m.type == Mob.CAT && !m.tamed)) && dist < 5 && !p.sneaking && !dead)
                m.fleeTime = Math.max(m.fleeTime, 1.5f);
            if (m.type == Mob.ARMADILLO) {
                // o tatu se enrola quando alguem chega correndo perto
                if (dist < 4 && Math.abs(dy) < 3 && !p.sneaking && !dead) m.rolled = 3f;
                if (m.rolled > 0) m.rolled -= dt;
            }
            if (m.type == Mob.VILLAGER && m.bellTime > 0) m.bellTime -= dt;
            if (m.type == Mob.VILLAGER && (day >= 0.35f || m.bellTime > 0 || m.fleeTime > 0)) m.sleeping = false;
            if (scary != null) {
                // estourao foge do gato
                m.yaw = (float) Math.atan2(scary.x - m.x, scary.z - m.z);
                m.walking = true;
                m.fuse = 0;
                speed = 3.4f;
            } else if (m.siege && trials.kind == Trials.DEFENCE && (dead || dist > (m.type == Mob.ARCHER ? 14 : 5) || Math.abs(dy) > 4)) {
                // vai ate o cristal; quem chega perto do monstro chama a atencao dele
                double qx = trials.cx - m.x, qz = trials.cz - m.z, qd = Math.sqrt(qx * qx + qz * qz);
                chasing = true;
                m.yaw = (float) Math.atan2(-qx, -qz);
                m.walking = qd > 1.3;
                speed = m.type == Mob.SPIDER ? 3.0f : 2.4f;
                if (qd < 1.9 && Math.abs(trials.cy - m.y) < 3 && m.attackCd <= 0) {
                    trials.hurt(m.type == Mob.SPIDER ? 2 : 3);
                    m.attackCd = 1.2f;
                }
            } else if (m.type == Mob.ARMADILLO && m.rolled > 0) {
                m.walking = false;
                m.fleeTime = 0;
                speed = 0;
            } else if (followsFood(m) && !dead && m.fleeTime <= 0 && dist < 10 && Math.abs(dy) < 4
                    && selectedItem() == breedFood(m.type)) {
                // segue quem segura a comida favorita (para levar ate a cerca)
                m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                m.walking = dist > 1.9;
                speed = m.walking ? 2.4f : 0;
            } else if (m.neutral() && m.angry && !creative && !dead && dist < 24 && Math.abs(dy) < 8) {
                // lobo e urso polar revidam
                boolean wolf = m.type == Mob.WOLF;
                chasing = true;
                m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                m.walking = dist > (wolf ? 0.9 : 1.3);
                speed = wolf ? 4.4f : 3.3f;
                if (dist < (wolf ? 1.4 : 1.9) && Math.abs(dy) < 1.8 && m.attackCd <= 0) {
                    mobDamage(wolf ? 2 : 4);
                    m.attackCd = wolf ? 1.0f : 1.3f;
                    kx = dx / (dist + 1e-6) * 6;
                    kz = dz / (dist + 1e-6) * 6;
                    if (p.onGround) p.vy = 5;
                }
                if (dist > 22) m.angry = false;
            } else if (m.working && m.fleeTime <= 0) {
                // ajudante indo ate a planta
                double wx = m.workX - m.x, wz = m.workZ - m.z;
                m.yaw = (float) Math.atan2(-wx, -wz);
                m.walking = wx * wx + wz * wz > 1.2;
                speed = 2.2f;
            } else if (m.type == Mob.VILLAGER && m.fleeTime <= 0 && (m.bellTime > 0 || day < 0.35f)) {
                if (m.bellTime > 0) {
                    // vai ate o sino
                    double bx = m.bellX - m.x, bz = m.bellZ - m.z, bd = Math.sqrt(bx * bx + bz * bz);
                    m.yaw = (float) Math.atan2(-bx, -bz);
                    m.walking = bd > 2.5;
                    speed = 1.7f;
                } else {
                    // de noite o morador dorme
                    m.sleeping = true;
                    m.walking = false;
                    speed = 0;
                }
            } else if (m.type == Mob.BAT || m.type == Mob.PARROT) {
                boolean pet = m.type == Mob.PARROT && m.tamed;
                if (pet && !m.sitting) {
                    m.homeX = p.x;
                    m.homeY = p.y + 1.4;
                    m.homeZ = p.z;
                    float fs = fetchTick(m, dist);
                    if (fs > 0) {
                        m.homeX = fetchX;
                        m.homeY = fetchY - 0.8;
                        m.homeZ = fetchZ;
                        if ((m.x - fetchX) * (m.x - fetchX) + (m.z - fetchZ) * (m.z - fetchZ) > 0.5) m.aiTimer = 0;
                    }
                }
                if (m.homeY == 0) { m.homeX = m.x; m.homeY = m.y; m.homeZ = m.z; }
                if (pet && m.sitting) {
                    m.walking = false;
                    speed = 0;
                    swimVy = m.onGround ? 0 : -2;
                } else {
                    double hx = m.homeX - m.x, hz = m.homeZ - m.z, far = hx * hx + hz * hz;
                    if (m.aiTimer <= 0 || (pet && (far > 9 || m.fetch && far > 0.5))) {
                        m.aiTimer = m.type == Mob.BAT ? 0.4f + rnd.nextFloat() * 0.8f : 1 + rnd.nextFloat() * 2;
                        m.walking = rnd.nextFloat() < 0.85f || pet;
                        m.yaw = far > (pet ? (m.fetch ? 0.5 : 9) : 64) ? (float) Math.atan2(-hx, -hz) : rnd.nextFloat() * 6.28f;
                    }
                    speed = pet && (far > 9 || m.fetch && far > 0.5) ? (far > 4 ? 5.5f : 2.5f) : m.type == Mob.BAT ? 2.8f : 2.0f;
                    float wob = m.type == Mob.BAT ? 1.4f : 0.6f;
                    swimVy = Math.max(-2.5, Math.min(2.5, (m.homeY + (m.type == Mob.BAT ? 0 : 1.0) - m.y) * 1.2))
                            + Math.sin(time * (m.type == Mob.BAT ? 7 : 3) + m.x) * wob;
                }
            } else if (canChase && (m.type == Mob.SHADOW || m.type == Mob.BOSS || m.type == Mob.SPIDER || m.type == Mob.DROWNED
                    || m.type == Mob.CAVE_SPIDER)) {
                boolean boss = m.type == Mob.BOSS;
                chasing = true;
                m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                m.walking = dist > (boss ? 1.6 : 0.9);
                speed = boss ? 2.7f : m.type == Mob.SPIDER ? 3.8f : m.type == Mob.CAVE_SPIDER ? 4.2f
                        : m.type == Mob.IMP ? 3.7f : m.type == Mob.GOLEM ? 2.0f
                        : m.type == Mob.DROWNED ? (m.inWater ? 2.4f : 2.8f) : 3.1f;
                if (m.type == Mob.DROWNED && m.inWater) swimVy = Math.max(-3, Math.min(3, dy * 2));
                if (dist < (boss ? 2.4 : 1.3) && Math.abs(dy) < (boss ? 3 : 1.7) && m.attackCd <= 0) {
                    mobDamage(boss ? 7 : m.type == Mob.SPIDER ? 2 : m.type == Mob.CAVE_SPIDER ? 1 : m.type == Mob.GOLEM ? 6 : 3);
                    if (m.type == Mob.CAVE_SPIDER && !dead) {
                        // veneno: deixa lento e tira mais um pouco
                        p.slowTime = Math.max(p.slowTime, 4);
                        p.poison = Math.max(p.poison, 3);
                    }
                    m.attackCd = boss ? 1.4f : m.type == Mob.GOLEM ? 1.8f : 1.1f;
                    kx = dx / (dist + 1e-6) * 6;
                    kz = dz / (dist + 1e-6) * 6;
                    if (p.onGround) p.vy = 5;
                }
            } else if (canChase && (m.type == Mob.ARCHER || m.type == Mob.FROST)) {
                // mantem distancia e atira
                chasing = true;
                m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                if (dist < 6) {
                    m.walking = true;
                    moveSign = -1; // anda de costas, encarando o alvo
                    speed = 2.4f;
                } else if (dist > 11) {
                    m.walking = true;
                    speed = 2.6f;
                } else {
                    m.walking = false;
                    speed = 0;
                }
                if (dist < 16 && m.attackCd <= 0 && canSee(m)) {
                    m.attackCd = 2.2f;
                    archerShot(m);
                }
            } else if (canChase && m.type == Mob.BOOMER) {
                chasing = true;
                m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                double d3 = Math.sqrt(dist * dist + dy * dy);
                if (d3 < 2.4) {
                    if (m.fuse == 0) sfx(Audio.FUSE);
                    m.fuse += dt;
                    m.walking = false;
                    speed = 0;
                } else {
                    m.fuse = Math.max(0, m.fuse - dt * 0.6f);
                    m.walking = true;
                    speed = 1.8f; // anda devagar, bem mais lento que o jogador (4,3)
                }
                if (m.fuse >= Mob.FUSE) {
                    explode(m.x, m.y + 0.8, m.z, 2.6f);
                    mobs.remove(i);
                    continue;
                }
            } else if (m.type == Mob.DOG && m.tamed) {
                speed = dogTick(m, dt, dist, dx, dz);
                chasing = m.target != null;
            } else if (m.type == Mob.CAT && m.tamed) {
                speed = catTick(m, dist, dx, dz);
            } else if (m.type == Mob.SKYLING) {
                if (m.regrow > 0) m.regrow -= dt;
                if (m.homeY == 0) { m.homeX = m.x; m.homeY = m.y; m.homeZ = m.z; }
                if (m.aiTimer <= 0) {
                    m.aiTimer = 2 + rnd.nextFloat() * 3;
                    m.walking = rnd.nextFloat() < 0.8f;
                    double hx = m.homeX - m.x, hz = m.homeZ - m.z;
                    m.yaw = hx * hx + hz * hz > 64 ? (float) Math.atan2(-hx, -hz) : rnd.nextFloat() * 6.28f;
                }
                speed = 1.2f;
                swimVy = Math.max(-1, Math.min(1, (m.homeY + 1.6 - m.y) * 0.8)) + Math.sin(time * 2 + m.homeX) * 0.4;
            } else if (m.type == Mob.BEE) {
                chasing = m.angry && !creative && !dead;
                speed = chasing ? 3.6f : 1.8f;
                if (chasing) {
                    m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                    m.walking = dist > 0.6;
                    swimVy = Math.max(-3, Math.min(3, (dy + 1.2) * 2));
                    if (dist < 1.1 && Math.abs(dy + 0.8) < 1.4 && m.attackCd <= 0) {
                        mobDamage(2);
                        m.attackCd = 1;
                        m.angry = false; // pica uma vez e se acalma
                        m.fleeTime = 3;
                        sfx(Audio.BEE);
                    }
                    if (dist > 24) m.angry = false;
                } else {
                    if (m.homeY == 0) { m.homeX = m.x; m.homeY = m.y; m.homeZ = m.z; }
                    if (m.aiTimer <= 0) {
                        m.aiTimer = 1 + rnd.nextFloat() * 2;
                        m.walking = rnd.nextFloat() < 0.8f;
                        double hx = m.homeX - m.x, hz = m.homeZ - m.z;
                        m.yaw = hx * hx + hz * hz > 49 ? (float) Math.atan2(-hx, -hz) : rnd.nextFloat() * 6.28f;
                    }
                    swimVy = Math.max(-1.5, Math.min(1.5, (m.homeY + 1.2 - m.y) * 1.2)) + Math.sin(time * 3 + m.x) * 0.6;
                }
            } else if (m.aquatic() && m.inWater) {
                boolean big = m.type == Mob.WHALE || m.type == Mob.BIGFISH;
                float facing = m.yaw;
                if (big) m.yaw = m.want;
                if (m.target != null && (m.target.health <= 0 || !mobs.contains(m.target))) m.target = null;
                if (m.target != null) {
                    // cardume: acompanha o peixe da frente, cada um na sua altura
                    double lx = m.target.x - m.x, lz = m.target.z - m.z, ld = lx * lx + lz * lz;
                    m.yaw = ld > 1.5 ? (float) Math.atan2(-lx, -lz) : m.target.yaw;
                    m.walking = true;
                    m.fleeTime = Math.max(m.fleeTime, m.target.fleeTime);
                    m.homeY = (float) Math.max(-1.5, Math.min(1.5, m.target.y + Math.sin(m.maxHealth * 7 + m.growTime) * 0.7 - m.y));
                } else if (m.aiTimer <= 0) {
                    m.aiTimer = 1.5f + rnd.nextFloat() * 3;
                    m.walking = rnd.nextFloat() < 0.85f;
                    m.yaw = rnd.nextFloat() * 6.28f;
                    m.homeY = (rnd.nextFloat() - 0.5f) * 1.6f;
                    if (big) {
                        // nada reto por bastante tempo e muda pouco o rumo
                        m.aiTimer = 5 + rnd.nextFloat() * 5;
                        m.walking = true;
                        m.yaw = m.want + (rnd.nextFloat() - 0.5f) * 1.4f;
                        m.homeY *= 0.4f;
                    }
                }
                if (m.fleeTime > 0 && m.type == Mob.WHALE) m.fleeTime = 0;
                if (m.fleeTime > 0) {
                    m.fleeTime -= dt;
                    m.yaw = (float) Math.atan2(-dx, -dz) + (float) Math.PI;
                    m.walking = true;
                }
                speed = (m.type == Mob.WHALE ? 2.1f : m.type == Mob.BIGFISH ? 1.9f : m.type == Mob.FISH ? 2.2f : m.type == Mob.DOLPHIN ? 3.6f : m.type == Mob.RAY ? 1.8f : m.type == Mob.JELLY ? 0.35f : 1.3f)
                        * (m.fleeTime > 0 ? 2 : 1) * (m.target != null ? 1.12f : 1);
                if (m.type == Mob.FISH && m.color >= 3 && p.inWater && dist < 2.2 && Math.abs(dy) < 3 && m.target == null) m.fleeTime = 1.2f; // o cardume foge
                if (m.type == Mob.DOLPHIN && p.inWater && dist < 10 && !dead) {
                    // o golfinho nada junto e da impulso
                    m.fleeTime = 0;
                    m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                    m.walking = dist > 2;
                    if (dist < 4) {
                        if (p.speedBoost <= 0) say("O golfinho te deu impulso!");
                        p.speedBoost = Math.max(p.speedBoost, 3f);
                    }
                }
                // nao sai da agua: se a frente nao e agua, da meia-volta
                double ax = m.x - Math.sin(m.yaw) * (m.w * 0.5 + 0.4), az = m.z - Math.cos(m.yaw) * (m.w * 0.5 + 0.4);
                if (!Blocks.wet(world.get((int) Math.floor(ax), (int) Math.floor(m.y + m.h * 0.5), (int) Math.floor(az)))) {
                    m.yaw += (float) Math.PI;
                    m.vx = m.vz = 0;
                    m.aiTimer = 1;
                    m.fleeTime = 0;
                }
                boolean waterUp = Blocks.wet(world.get((int) Math.floor(m.x), (int) Math.floor(m.y + m.h + 0.3), (int) Math.floor(m.z)));
                swimVy = waterUp ? m.homeY : Math.min(m.homeY, -0.4);
                if (big) {
                    m.want = m.yaw;
                    float turn = m.want - facing;
                    while (turn > Math.PI) turn -= 2 * Math.PI;
                    while (turn < -Math.PI) turn += 2 * Math.PI;
                    m.yaw = facing + turn * Math.min(1, dt * (m.type == Mob.WHALE ? 0.9f : 2.5f));
                }
                if (m.type == Mob.RAY) swimVy = waterUp ? m.homeY * 0.5 - 0.25 : -0.6; // rente ao fundo
                if (m.type == Mob.JELLY) {
                    swimVy = waterUp ? Math.sin(time * 1.3 + m.homeX) * 0.55 : -0.5;
                    if (!creative && !dead && p.inWater && dist < 0.9 && dy < 0.9 && dy > -1.9 && m.attackCd <= 0) {
                        m.attackCd = 2;
                        damage(1);
                        p.slowTime = Math.max(p.slowTime, 2);
                        say("Ai! A água-viva queima");
                    }
                }
                if (m.type == Mob.DOLPHIN && !waterUp && rnd.nextFloat() < 0.012f) {
                    m.vy = 7.5; // salto para fora d'agua
                    swimVy = Double.NaN;
                }
            } else if (m.type == Mob.DOLPHIN && m.vy > -6 && !m.onGround) {
                // no meio do salto
                speed = 3.6f;
                m.walking = true;
            } else if (m.aquatic()) {
                // fora d'agua: se debate e perde vida
                m.walking = false;
                speed = 0;
                m.health -= dt * 0.7f;
                if (m.onGround && rnd.nextFloat() < 0.06f) {
                    m.vy = 3.5;
                    m.yaw = rnd.nextFloat() * 6.28f;
                    m.vx = -Math.sin(m.yaw) * 1.5;
                    m.vz = -Math.cos(m.yaw) * 1.5;
                }
            } else if (m.fleeTime > 0) {
                m.fleeTime -= dt;
                m.yaw = (float) Math.atan2(-dx, -dz) + (float) Math.PI;
                m.walking = true;
                speed = m.type == Mob.CHICKEN ? 3.4f : m.type == Mob.RABBIT || m.type == Mob.FOX ? 5.2f
                        : m.type == Mob.TURTLE ? 1.2f : 4.2f;
            } else if (m.loveTime > 0 && !m.baby) {
                speed = 1.6f;
                Mob mate = findMate(m);
                if (mate != null) {
                    double mx = mate.x - m.x, mz = mate.z - m.z, md = Math.sqrt(mx * mx + mz * mz);
                    m.yaw = (float) Math.atan2(-mx, -mz);
                    m.walking = md > 0.9;
                    if (md < 1.3) breed(m, mate);
                } else if (m.aiTimer <= 0) {
                    m.aiTimer = 2;
                    m.walking = rnd.nextBoolean();
                    m.yaw = rnd.nextFloat() * (float) Math.PI * 2;
                }
            } else {
                if (m.fuse > 0) m.fuse = Math.max(0, m.fuse - dt);
                if (m.aiTimer <= 0) {
                    m.aiTimer = 2 + rnd.nextFloat() * 4;
                    m.walking = rnd.nextFloat() < (m.type == Mob.PANDA ? 0.35f : 0.55f);
                    m.yaw = rnd.nextFloat() * (float) Math.PI * 2;
                    if (m.type == Mob.PANDA) m.sitting = !m.walking && rnd.nextFloat() < 0.6f;
                }
                if (m.type == Mob.PANDA && m.sitting) m.walking = false;
                speed = m.type == Mob.PANDA ? 0.7f : m.type == Mob.CAMEL ? 1.0f : m.type == Mob.ELEPHANT ? 0.85f
                        : m.type == Mob.GIRAFFE ? 1.3f : m.type == Mob.SHROOMLING ? 1.0f : m.type == Mob.POLAR ? 1.2f
                        : m.type == Mob.DONKEY ? 1.2f : m.type == Mob.ARMADILLO ? 1.0f : m.type == Mob.FROG ? 1.4f
                        : m.type == Mob.CAPY ? 1.3f : m.type == Mob.CHICKEN ? 1.1f : m.type == Mob.VILLAGER ? 0.9f
                        : m.type == Mob.SHEEP || m.type == Mob.COW || m.type == Mob.PIG ? 1.1f
                        : m.type == Mob.TURTLE ? 0.5f : m.type == Mob.LLAMA || m.type == Mob.GOAT ? 1.25f
                        : m.type == Mob.FOX ? 1.9f : 1.6f;
            }
            // sombras e arqueiros se desfazem na luz do dia; o estourao nao
            if (!m.siege && (m.type == Mob.SHADOW || m.type == Mob.ARCHER || m.type == Mob.FROST || (m.type == Mob.DROWNED && !m.inWater))
                    && day > 0.7f && skyExposed(m)) {
                m.health -= dt * 3;
                m.hurtTime = 0.1f;
            }
            // cabra: as vezes da uma cabecada
            if (m.type == Mob.GOAT && !m.baby && !creative && !dead && dist < 1.8 && Math.abs(dy) < 1.5 && m.attackCd <= 0
                    && rnd.nextFloat() < 0.01f) {
                mobDamage(1);
                kx = dx / (dist + 1e-6) * 7;
                kz = dz / (dist + 1e-6) * 7;
                m.attackCd = 10;
                say("A cabra te deu uma cabeçada!");
            }
            if (m.type == Mob.CRAB && m.inWater) swimVy = -2; // anda no fundo
            // galinha bota penas de vez em quando
            if (m.type == Mob.CHICKEN && !m.baby) {
                m.eggTimer -= dt;
                if (m.eggTimer <= 0) {
                    m.eggTimer = 120 + rnd.nextFloat() * 120;
                    spawnDrop(rnd.nextInt(3) == 0 ? Items.FEATHER : Items.EGG, 1, 0, m.x, m.y + 0.3, m.z);
                }
            }
            double wx = m.walking ? -Math.sin(m.yaw) * speed * moveSign : 0, wz = m.walking ? -Math.cos(m.yaw) * speed * moveSign : 0;
            // knockback decai para a caminhada
            m.vx += (wx - m.vx) * Math.min(1, dt * 8);
            m.vz += (wz - m.vz) * Math.min(1, dt * 8);
            if (!Double.isNaN(swimVy)) {
                m.vy += (swimVy - m.vy) * Math.min(1, dt * 4);
            } else if (m.inWater) {
                m.vy += 12 * dt;
                if (m.vy > 2.5) m.vy = 2.5;
            } else {
                m.vy -= 26 * dt;
                if (m.type == Mob.CHICKEN && m.vy < -2.5) m.vy = -2.5; // galinha plana
            }
            boolean wasGround = m.onGround;
            m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
            if (m.inWater && !m.aquatic()) drift(m, dt, 1.2);
            if (m.hitH && (wasGround || m.inWater) && Double.isNaN(swimVy)) m.vy = m.type == Mob.GOAT || m.type == Mob.HORSE ? 9.5 : 8;
            if ((m.type == Mob.SPIDER || m.type == Mob.CAVE_SPIDER) && m.hitH && chasing) m.vy = 4.5; // a aranha sobe paredes
            if (m.type == Mob.RABBIT && m.walking && m.onGround) m.vy = 5.5; // coelho anda pulando
            if (m.type == Mob.FROG && m.walking && m.onGround && rnd.nextFloat() < 0.08f) m.vy = 6.5; // sapo salta
            if (m.walking) m.walkAnim += dt * speed * 3;
            if (!chasing && m.hitH && rnd.nextFloat() < 0.02f) {
                if (m.type == Mob.WHALE || m.type == Mob.BIGFISH) m.want += (float) Math.PI / 2;
                else m.yaw += Math.PI / 2;
            }

            if (m.health <= 0) {
                if (story != null) story.killed(m.type);
                if (m.hostile() && m.hurtTime > 0) {
                    album.event(Album.KILL, 1);
                    skills.gain(Skills.FIGHTER, 2);
                }
                if (m.rider >= 0 && m.rider < players) {
                    bind(m.rider);
                    dismount(m);
                }
                dropCarry(m, false);
                if (m.saddled) spawnDrop(Items.SADDLE, 1, 0, m.x, m.y + 0.6, m.z);
                if (m.box != null) {
                    spawnDrop(Blocks.CHEST, 1, 0, m.x, m.y + 0.6, m.z);
                    for (int k = 0; k < m.box.inv.size(); k++)
                        if (m.box.inv.id[k] != 0) spawnDrop(m.box.inv.id[k], m.box.inv.count[k], m.box.inv.wearOf(k), m.x, m.y + 0.6, m.z);
                    if (openContainer == m.box) closeUi();
                }
                if (!creative) {
                    switch (m.type) {
                        case Mob.COW:
                        case Mob.PIG:
                        case Mob.GOAT:
                            if (!m.baby) {
                                spawnDrop(Items.MEAT_RAW, 1 + rnd.nextInt(m.type == Mob.GOAT ? 2 : 3), 0, m.x, m.y + 0.4, m.z);
                                if (m.type == Mob.COW) spawnDrop(Items.LEATHER, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.4, m.z);
                            }
                            addXp(2);
                            break;
                        case Mob.HORSE:
                        case Mob.LLAMA:
                        case Mob.DONKEY:
                        case Mob.CAMEL:
                            if (!m.baby) spawnDrop(Items.LEATHER, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.6, m.z);
                            if (m.tamed) say("Seu animal (" + mountName(m.type).substring(2) + ") desmaiou...");
                            addXp(2);
                            break;
                        case Mob.RABBIT:
                            spawnDrop(Items.MEAT_RAW, 1, 0, m.x, m.y + 0.3, m.z);
                            if (rnd.nextFloat() < 0.4f) spawnDrop(Items.LEATHER, 1, 0, m.x, m.y + 0.3, m.z);
                            if (rnd.nextFloat() < 0.2f) spawnDrop(Items.RABBIT_FOOT, 1, 0, m.x, m.y + 0.3, m.z);
                            addXp(1);
                            break;
                        case Mob.CAT:
                            if (m.tamed) say("Seu gato desmaiou...");
                            if (rnd.nextFloat() < 0.5f) spawnDrop(Items.STRING, 1, 0, m.x, m.y + 0.3, m.z);
                            addXp(1);
                            break;
                        case Mob.IMP:
                            if (rnd.nextFloat() < 0.6f) spawnDrop(Items.EMBER_CRYSTAL, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.6, m.z);
                            addXp(6);
                            break;
                        case Mob.GOLEM:
                            spawnDrop(Blocks.BASALT, 2 + rnd.nextInt(2), 0, m.x, m.y + 1, m.z);
                            if (rnd.nextFloat() < 0.5f) spawnDrop(Items.RAW_IRON, 1 + rnd.nextInt(2), 0, m.x, m.y + 1, m.z);
                            addXp(12);
                            break;
                        case Mob.SKYLING:
                            spawnDrop(Items.SKY_FEATHER, 1, 0, m.x, m.y + 0.3, m.z);
                            addXp(1);
                            break;
                        case Mob.FOX:
                        case Mob.TURTLE:
                        case Mob.BEE:
                        case Mob.WOLF:
                        case Mob.FROG:
                        case Mob.BAT:
                            addXp(1);
                            break;
                        case Mob.PANDA:
                            if (!m.baby && rnd.nextFloat() < 0.5f) spawnDrop(Blocks.SAPLING, 1, 0, m.x, m.y + 0.5, m.z);
                            addXp(2);
                            break;
                        case Mob.POLAR:
                            if (!m.baby) spawnDrop(rnd.nextBoolean() ? Items.FISH_RAW : Items.SALMON_RAW, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.6, m.z);
                            addXp(3);
                            break;
                        case Mob.PARROT:
                            if (m.tamed) say("Seu papagaio desmaiou...");
                            spawnDrop(Items.FEATHER, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.3, m.z);
                            addXp(1);
                            break;
                        case Mob.DOLPHIN:
                            spawnDrop(Items.FISH_RAW, 1, 0, m.x, m.y + 0.3, m.z);
                            addXp(1);
                            break;
                        case Mob.ARMADILLO:
                            if (rnd.nextFloat() < 0.6f) spawnDrop(Items.LEATHER, 1, 0, m.x, m.y + 0.3, m.z);
                            addXp(1);
                            break;
                        case Mob.GIRAFFE:
                            if (!m.baby) spawnDrop(Items.LEATHER, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.8, m.z);
                            addXp(2);
                            break;
                        case Mob.ELEPHANT:
                            if (!m.baby) spawnDrop(Items.LEATHER, 2 + rnd.nextInt(2), 0, m.x, m.y + 0.8, m.z);
                            addXp(3);
                            break;
                        case Mob.SHROOMLING:
                            spawnDrop(Items.MUSHROOM, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.3, m.z);
                            addXp(1);
                            break;
                        case Mob.CAVE_SPIDER:
                            spawnDrop(Items.STRING, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.4, m.z);
                            addXp(5);
                            break;
                        case Mob.CRAB:
                            spawnDrop(Items.CRAB_RAW, 1, 0, m.x, m.y + 0.2, m.z);
                            addXp(1);
                            break;
                        case Mob.BIGFISH:
                            spawnDrop(Items.FISH_RAW, 3 + rnd.nextInt(2), 0, m.x, m.y + 0.3, m.z);
                            addXp(3);
                            break;
                        case Mob.RAY:
                            spawnDrop(Items.FISH_RAW, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.2, m.z);
                            addXp(2);
                            break;
                        case Mob.FISH:
                            spawnDrop(Items.FISH_RAW, 1, 0, m.x, m.y + 0.2, m.z);
                            addXp(1);
                            break;
                        case Mob.SQUID:
                            spawnDrop(Items.INK, 1 + rnd.nextInt(3), 0, m.x, m.y + 0.4, m.z);
                            addXp(2);
                            break;
                        case Mob.SPIDER:
                            spawnDrop(Items.STRING, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.5, m.z);
                            addXp(5);
                            break;
                        case Mob.FROST:
                            if (rnd.nextFloat() < 0.5f) spawnDrop(Items.BONE, 1, 0, m.x, m.y + 0.8, m.z);
                            spawnDrop(Items.ARROW, 1 + rnd.nextInt(3), 0, m.x, m.y + 0.8, m.z);
                            addXp(6);
                            break;
                        case Mob.DROWNED:
                            if (rnd.nextFloat() < 0.5f) spawnDrop(Items.BONE, 1, 0, m.x, m.y + 0.8, m.z);
                            if (rnd.nextFloat() < 0.2f) spawnDrop(Items.COPPER_BAR, 1, 0, m.x, m.y + 0.8, m.z);
                            addXp(5);
                            break;
                        case Mob.CAPY:
                            if (!m.baby) {
                                spawnDrop(Items.MEAT_RAW, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.4, m.z);
                                if (rnd.nextFloat() < 0.6f) spawnDrop(Items.LEATHER, 1, 0, m.x, m.y + 0.4, m.z);
                            }
                            addXp(2);
                            break;
                        case Mob.CHICKEN:
                            if (!m.baby) {
                                spawnDrop(Items.MEAT_RAW, 1, 0, m.x, m.y + 0.3, m.z);
                                spawnDrop(Items.FEATHER, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.3, m.z);
                            }
                            addXp(1);
                            break;
                        case Mob.SHEEP:
                            if (!m.baby) {
                                spawnDrop(Items.MEAT_RAW, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.4, m.z);
                                if (!m.sheared) spawnDrop(Blocks.WOOL + m.color, 1, 0, m.x, m.y + 0.4, m.z);
                            }
                            addXp(2);
                            break;
                        case Mob.DOG:
                            if (m.tamed) say("Seu cachorro desmaiou...");
                            addXp(1);
                            break;
                        case Mob.VILLAGER:
                            say("O morador foi embora assustado");
                            break;
                        case Mob.BOSS:
                            spawnDrop(Blocks.DIAMOND_BLOCK, 1, 0, m.x, m.y + 1, m.z);
                            spawnDrop(Items.EMERALD, 6 + rnd.nextInt(5), 0, m.x, m.y + 1, m.z);
                            spawnDrop(Items.GOLDEN_APPLE, 2, 0, m.x, m.y + 1, m.z);
                            addXp(100);
                            say("Você venceu o Guardião das Sombras!");
                            sfx(Audio.LEVEL_UP);
                            unlock(ACH_BOSS);
                            break;
                        case Mob.ARCHER:
                            if (rnd.nextFloat() < 0.5f) spawnDrop(Items.BONE, 1, 0, m.x, m.y + 0.8, m.z);
                            spawnDrop(Items.ARROW, 1 + rnd.nextInt(3), 0, m.x, m.y + 0.8, m.z);
                            if (rnd.nextFloat() < 0.1f) spawnDrop(Items.BOW, 1, 0, m.x, m.y + 0.8, m.z);
                            addXp(6);
                            break;
                        case Mob.BOOMER:
                            spawnDrop(Items.COAL, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.8, m.z);
                            addXp(6);
                            break;
                        default:
                            if (rnd.nextFloat() < 0.5f) spawnDrop(Items.COAL, 1, 0, m.x, m.y + 0.8, m.z);
                            if (rnd.nextFloat() < 0.5f) spawnDrop(Items.BONE, 1, 0, m.x, m.y + 0.8, m.z);
                            addXp(5);
                    }
                    if (m.hostile()) unlock(ACH_HUNTER);
                    if (m.hostile() && m.type != Mob.BOSS) {
                        // 3.2: armadura vira metal; as vezes cai um item raro
                        if (m.armor > 0) {
                            spawnDrop(m.armor == 2 ? Items.IRON_BAR : Items.COPPER_BAR, 1 + rnd.nextInt(2), 0, m.x, m.y + 0.8, m.z);
                            addXp(3);
                        }
                        if (rnd.nextFloat() < (m.armor > 0 ? 0.08f : 0.025f)) {
                            int[] rare = {Items.DIAMOND, Items.EMERALD, Items.GOLDEN_APPLE, Items.SADDLE, Items.GOLDEN_CARROT};
                            spawnDrop(rare[rnd.nextInt(rare.length)], 1, 0, m.x, m.y + 0.8, m.z);
                            say("O monstro deixou cair um item raro!");
                        }
                    }
                }
                mobs.remove(i);
                // tomba de lado e some numa nuvem de fumaca (so criaturas vivas)
                if (m.type != Mob.BOAT && m.type != Mob.MINECART && dyingMobs.size() < 24) {
                    m.deathAnim = 0.001f;
                    m.hurtTime = 0.2f;
                    m.vx *= 0.3;
                    m.vz *= 0.3;
                    dyingMobs.add(m);
                }
            }
        }

        bind(0);
        spawnTimer += dt;
        if (spawnTimer < 2.5f) return;
        spawnTimer = 0;
        if (players > 1) bind(rnd.nextInt(players));
        int animals = 0, hostiles = 0, wildDogs = 0, wild = 0, water = 0, bees = 0, bats = 0, parrots = 0, crabs = 0;
        for (int i = 0; i < mobs.size(); i++) {
            Mob o = mobs.get(i);
            if (o.animal() && !o.tamed) animals++;
            else if (o.hostile()) hostiles++;
            else if (o.type == Mob.DOG && !o.tamed) wildDogs++;
            else if ((o.type == Mob.CAT || o.type == Mob.FOX || o.type == Mob.WOLF) && !o.tamed) wild++;
            else if (o.aquatic()) water++;
            else if (o.type == Mob.CRAB) crabs++;
            else if (o.type == Mob.BEE) bees++;
            else if (o.type == Mob.BAT) bats++;
            else if (o.type == Mob.PARROT && !o.tamed) parrots++;
        }
        if (inAbyss()) {
            if (hostiles < 8 && difficulty > 0) spawnAbyss(rnd.nextFloat() < 0.7f ? Mob.IMP : Mob.GOLEM);
            return;
        }
        int bio = world.gen.biome((int) Math.floor(p.x), (int) Math.floor(p.z));
        if (animals < 10 && day > 0.6f) {
            float r = rnd.nextFloat();
            int t;
            if (bio == WorldGen.SNOWY) t = r < 0.3f ? Mob.RABBIT : r < 0.52f ? Mob.GOAT : r < 0.7f ? Mob.SHEEP
                    : r < 0.82f ? Mob.LLAMA : Mob.POLAR;
            else if (bio == WorldGen.DESERT) t = r < 0.4f ? Mob.RABBIT : r < 0.58f ? Mob.LLAMA : r < 0.8f ? Mob.CAMEL : Mob.ARMADILLO;
            else if (bio == WorldGen.SWAMP) t = r < 0.3f ? Mob.PIG : r < 0.55f ? Mob.CAPY : r < 0.7f ? Mob.COW : Mob.FROG;
            else if (bio == WorldGen.SAVANNA) t = r < 0.3f ? Mob.GIRAFFE : r < 0.52f ? Mob.ELEPHANT : r < 0.7f ? Mob.HORSE
                    : r < 0.85f ? Mob.ARMADILLO : Mob.RABBIT;
            else if (bio == WorldGen.MUSHROOM) t = r < 0.75f ? Mob.SHROOMLING : Mob.COW;
            else t = r < 0.15f ? Mob.CAPY : r < 0.27f ? Mob.CHICKEN : r < 0.39f ? Mob.SHEEP : r < 0.52f ? Mob.COW
                    : r < 0.64f ? Mob.PIG : r < 0.73f ? Mob.HORSE : r < 0.79f ? Mob.DONKEY : r < 0.86f ? Mob.RABBIT
                    : r < 0.91f ? Mob.TURTLE : r < 0.95f ? Mob.PANDA : Mob.ARMADILLO;
            trySpawn(t);
        }
        if (wildDogs < 2 && day > 0.6f && rnd.nextFloat() < 0.12f) trySpawn(Mob.DOG);
        if (wild < 3 && rnd.nextFloat() < 0.12f) {
            float r = rnd.nextFloat();
            trySpawn(bio == WorldGen.SNOWY ? (r < 0.5f ? Mob.FOX : Mob.WOLF) : r < 0.4f ? Mob.FOX : r < 0.75f ? Mob.CAT : Mob.WOLF);
        }
        if (bees < 4 && day > 0.6f && bio == WorldGen.PLAINS) trySpawnBee();
        if (parrots < 2 && day > 0.6f && bio == WorldGen.PLAINS && rnd.nextFloat() < 0.1f) trySpawnFlier(Mob.PARROT);
        if (bats < 3 && rnd.nextFloat() < 0.3f) trySpawnCave(Mob.BAT);
        if (crabs < 3 && day > 0.4f && bio != WorldGen.SNOWY) trySpawnCrab();
        if (bio != WorldGen.SNOWY && rnd.nextFloat() < 0.35f) trySpawnWhale(); // nao depende de quantos peixes ha
        if (water < 14) {
            float r = rnd.nextFloat();
            int before = mobs.size();
            if (rnd.nextFloat() < 0.12f) trySpawnWater(Mob.BIGFISH);
            trySpawnWater(r < 0.62f ? Mob.FISH : r < 0.72f ? Mob.SQUID : r < 0.8f ? Mob.DOLPHIN : r < 0.9f ? Mob.RAY : Mob.JELLY);
            if (r < 0.4f && mobs.size() > before && bio != WorldGen.SNOWY) shoal(mobs.get(before));
        }
        villageTick();
        spawnerTick();
        if (!creative && hostiles < 6) {
            float r = rnd.nextFloat();
            int type = r < 0.45f ? Mob.SHADOW : r < 0.65f ? Mob.ARCHER : r < 0.82f ? Mob.BOOMER : Mob.SPIDER;
            if (type == Mob.ARCHER && bio == WorldGen.SNOWY) type = Mob.FROST;
            if (day < 0.4f) {
                if (rnd.nextFloat() < 0.15f) trySpawnWater(Mob.DROWNED);
                else trySpawn(type);
            } else trySpawnCave(type == Mob.SPIDER || rnd.nextFloat() < 0.2f ? Mob.CAVE_SPIDER : type);
        }
        bind(0);
    }

    /** Linha de visao livre entre a criatura e o jogador ligado. */
    private boolean canSee(Mob m) {
        double ox = m.x, oy = m.y + m.h * 0.85, oz = m.z;
        double tx = p.x - ox, ty = eyeY() - oy, tz = p.z - oz;
        double d = Math.sqrt(tx * tx + ty * ty + tz * tz);
        for (double t = 0.5; t < d; t += 0.5) {
            int b = world.get((int) Math.floor(ox + tx * t / d), (int) Math.floor(oy + ty * t / d), (int) Math.floor(oz + tz * t / d));
            if (Blocks.OPAQUE[b]) return false;
        }
        return true;
    }

    private void archerShot(Mob m) {
        double ox = m.x, oy = m.y + m.h * 0.85, oz = m.z;
        double tx = p.x - ox, ty = p.y + 1.2 - oy, tz = p.z - oz;
        double hd = Math.sqrt(tx * tx + tz * tz);
        double sp = 20;
        double t = hd / sp;
        ty += 10 * t * t; // compensa a queda da flecha
        double d = Math.sqrt(tx * tx + ty * ty + tz * tz) + 1e-6;
        double sx = (rnd.nextFloat() - 0.5f) * 0.08, sz = (rnd.nextFloat() - 0.5f) * 0.08;
        Arrow a = new Arrow(ox, oy, oz, (tx / d + sx) * sp, ty / d * sp, (tz / d + sz) * sp);
        a.hostile = true;
        a.frost = m.type == Mob.FROST;
        arrows.add(a);
        if (arrows.size() > 64) arrows.remove(0);
        sfx(Audio.BOW);
    }

    /** Gato a menos de 6 blocos (os estouroes tem medo). */
    private Mob catNear(Mob m) {
        for (int i = 0; i < mobs.size(); i++) {
            Mob o = mobs.get(i);
            if (o.type != Mob.CAT) continue;
            double dx = o.x - m.x, dz = o.z - m.z;
            if (dx * dx + dz * dz < 36) return o;
        }
        return null;
    }

    /** Gato domado: segue o dono, ou fica sentado. */
    /** 3.9: cada toque troca a ordem: seguir, ficar, buscar itens. */
    private void petCommand(Mob m, String who) {
        if (!m.sitting && !m.fetch) m.sitting = true;
        else if (m.sitting) { m.sitting = false; m.fetch = true; }
        else m.fetch = false;
        m.target = null;
        if (!m.fetch) dropCarry(m, false);
        say(m.sitting ? who + " vai ficar aqui" : m.fetch ? who + " vai buscar itens caídos para você" : who + " vai te seguir");
    }

    /** Entrega (ou larga) o que o animal trazia. */
    private void dropCarry(Mob m, boolean give) {
        Drop d = m.carry;
        if (d == null) return;
        m.carry = null;
        int left = give && !creative ? inv.add(d.item, d.count, d.wear) : d.count;
        if (left <= 0) {
            sfx(Audio.PICKUP);
            return;
        }
        Drop o = new Drop(d.item, left, d.wear, m.x, m.y + 0.3, m.z);
        o.pickupDelay = give ? 2f : 0.5f; // mochila cheia: nao fica pegando e largando sem parar
        drops.add(o);
    }

    private double fetchX, fetchZ, fetchY;

    /** Modo buscar: 0 = nada a fazer; senao a velocidade, com o alvo em fetchX/Y/Z. */
    private float fetchTick(Mob m, double dist) {
        if (!m.fetch) return 0;
        if (m.carry != null) {
            if (dist < 1.7) {
                boolean had = m.carry.count > 0;
                String n = m.carry.count + " " + Items.name(m.carry.item);
                dropCarry(m, true);
                if (had) say("Trouxe " + n + "!");
                return 0;
            }
            fetchX = p.x; fetchY = p.y; fetchZ = p.z;
            return 5.2f;
        }
        Drop best = null;
        double bd = 18 * 18;
        for (int i = 0; i < drops.size(); i++) {
            Drop d = drops.get(i);
            if (d.pickupDelay > 0 || d.inLava) continue;
            double a = d.x - m.x, b = d.z - m.z, q = a * a + b * b + (d.y - m.y) * (d.y - m.y) * 4;
            double px = d.x - p.x, pz = d.z - p.z;
            if (px * px + pz * pz < 9 || px * px + pz * pz > 24 * 24) continue; // perto demais o jogador mesmo pega
            if (q < bd) { bd = q; best = d; }
        }
        if (best == null) return 0;
        if (bd < 1.6) {
            m.carry = best;
            drops.remove(best);
            sfx(Audio.PICKUP);
        }
        fetchX = best.x; fetchY = best.y; fetchZ = best.z;
        return 4.8f;
    }

    private float catTick(Mob m, double dist, double dx, double dz) {
        if (m.sitting) {
            m.walking = false;
            return 0;
        }
        float fs = fetchTick(m, dist);
        if (fs > 0) {
            m.yaw = (float) Math.atan2(m.x - fetchX, m.z - fetchZ);
            m.walking = true;
            return fs;
        }
        if (dist > 3) {
            m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
            m.walking = true;
            return dist > 8 ? 5.5f : 3.5f;
        }
        m.walking = false;
        return 0;
    }

    private Mob findMate(Mob m) {
        for (int i = 0; i < mobs.size(); i++) {
            Mob o = mobs.get(i);
            if (o == m || o.type != m.type || o.baby || o.loveTime <= 0) continue;
            double dx = o.x - m.x, dz = o.z - m.z;
            if (dx * dx + dz * dz < 64) return o;
        }
        return null;
    }

    private void breed(Mob a, Mob b) {
        a.loveTime = b.loveTime = 0;
        a.breedCd = b.breedCd = 300;
        Mob baby = new Mob(a.type, (a.x + b.x) / 2, Math.max(a.y, b.y), (a.z + b.z) / 2);
        baby.makeBaby();
        baby.color = rnd.nextBoolean() ? a.color : b.color;
        baby.yaw = rnd.nextFloat() * 6.28f;
        mobs.add(baby);
        hearts(baby);
        addXp(3);
    }

    private void trySpawn(int type) {
        double a = rnd.nextDouble() * Math.PI * 2;
        boolean animal = !new Mob(type, 0, 0, 0).hostile();
        if (!animal && difficulty == 0) return;
        double d = animal ? 12 + rnd.nextDouble() * 16 : 14 + rnd.nextDouble() * 12;
        int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
        int top = world.top(x, z);
        if (top < 0) return;
        int b = world.get(x, top, z);
        boolean sandy = b == Blocks.SAND && (type == Mob.RABBIT || type == Mob.LLAMA || type == Mob.TURTLE || type == Mob.CAMEL
                || type == Mob.ARMADILLO);
        boolean rocky = (b == Blocks.STONE || b == Blocks.SNOW) && type == Mob.GOAT;
        if (type == Mob.TURTLE && (b != Blocks.SAND || top > WorldGen.SEA + 2)) return;
        if (animal && !Blocks.grassy(b) && !sandy && !rocky) return;
        if (type == Mob.CAPY && b == Blocks.SNOW_GRASS) return;
        if (!Blocks.SOLID[b] || b == Blocks.LEAVES || b == Blocks.CACTUS) return;
        if (!animal && (world.light(x, top + 1, z) & 15) >= 8) return; // tochas protegem
        Mob m = new Mob(type, x + 0.5, top + 1, z + 0.5);
        if (!m.boxFree(world, m.x, m.y, m.z)) return;
        m.yaw = rnd.nextFloat() * 6.28f;
        giveArmor(m);
        if (type != Mob.DOG && animal && rnd.nextFloat() < 0.15f) m.makeBaby();
        if (type == Mob.HORSE) m.color = rnd.nextInt(3);
        if (type == Mob.SHEEP) {
            float c = rnd.nextFloat();
            m.color = c < 0.72f ? 0 : c < 0.82f ? 7 : 1 + rnd.nextInt(6);
        }
        mobs.add(m);
    }

    /** Peixes, lulas e afogados surgem dentro da agua. */
    /** Cardume de peixes coloridos em volta do lider. */
    public void shoal(Mob lead) {
        lead.color = 3 + rnd.nextInt(Tex.REEF_COLORS);
        int n = 4 + rnd.nextInt(3);
        for (int k = 0; k < n; k++) {
            Mob f = new Mob(Mob.FISH, lead.x + (rnd.nextFloat() - 0.5) * 2.4, lead.y + (rnd.nextFloat() - 0.5) * 1.2, lead.z + (rnd.nextFloat() - 0.5) * 2.4);
            if (!Blocks.wet(world.get((int) Math.floor(f.x), (int) Math.floor(f.y + 0.3), (int) Math.floor(f.z))) || !f.boxFree(world, f.x, f.y, f.z)) continue;
            f.color = lead.color;
            f.target = lead;
            f.growTime = k * 1.3f; // altura propria dentro do cardume
            mobs.add(f);
        }
    }

    private void trySpawnCrab() {
        for (int k = 0; k < 6; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = 10 + rnd.nextDouble() * 14;
            int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d), top = world.top(x, z);
            if (top < WorldGen.SEA || top > WorldGen.SEA + 1 || world.get(x, top, z) != Blocks.SAND) continue;
            Mob m = new Mob(Mob.CRAB, x + 0.5, top + 1, z + 0.5);
            m.yaw = rnd.nextFloat() * 6.28f;
            mobs.add(m);
            return;
        }
    }

    private void trySpawnWater(int type) {
        double a = rnd.nextDouble() * Math.PI * 2;
        double d = 10 + rnd.nextDouble() * 18;
        int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
        int top = world.top(x, z);
        if (top < 2 || !Blocks.wet(world.get(x, top, z))) return;
        int y = top;
        while (y > 1 && Blocks.wet(world.get(x, y - 1, z))) y--;
        if (top - y < (type == Mob.DROWNED ? 2 : 1)) return;
        Mob m = new Mob(type, x + 0.5, y + (top - y) * rnd.nextFloat() * 0.6, z + 0.5);
        if (!m.boxFree(world, m.x, m.y, m.z)) return;
        m.yaw = m.want = rnd.nextFloat() * 6.28f;
        m.color = rnd.nextInt(3);
        giveArmor(m);
        mobs.add(m);
    }

    /** 4.5: uma baleia por vez, so onde o mar e fundo e largo. */
    private void trySpawnWhale() {
        for (int i = 0; i < mobs.size(); i++) if (mobs.get(i).type == Mob.WHALE) return;
        for (int k = 0; k < 24; k++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = 7 + rnd.nextDouble() * 30;
            int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
            if (!deepSea(x, z, 4) || !deepSea(x + 6, z, 3) || !deepSea(x - 6, z, 3) || !deepSea(x, z + 6, 3) || !deepSea(x, z - 6, 3)) continue;
            Mob m = new Mob(Mob.WHALE, x + 0.5, WorldGen.SEA - 2.6, z + 0.5);
            if (!m.boxFree(world, m.x, m.y, m.z)) continue;
            m.yaw = m.want = rnd.nextFloat() * 6.28f;
            mobs.add(m);
            return;
        }
    }

    private boolean deepSea(int x, int z, int n) {
        for (int y = WorldGen.SEA; y > WorldGen.SEA - n; y--) if (!Blocks.wet(world.get(x, y, z))) return false;
        return true;
    }

    /** Abelhas surgem perto de flores. */
    private void trySpawnBee() {
        for (int k = 0; k < 4; k++) {
            double a = rnd.nextDouble() * Math.PI * 2;
            double d = 8 + rnd.nextDouble() * 16;
            int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
            int top = world.top(x, z);
            if (top < 0) continue;
            int b = world.get(x, top, z);
            if (b != Blocks.FLOWER_RED && b != Blocks.FLOWER_YELLOW && b != Blocks.FLOWER_BLUE && b != Blocks.DAISY) continue;
            Mob m = new Mob(Mob.BEE, x + 0.5, top + 1.2, z + 0.5);
            m.homeX = m.x;
            m.homeY = m.y;
            m.homeZ = m.z;
            mobs.add(m);
            return;
        }
    }

    /** Monstros tambem surgem no escuro das cavernas, de dia. */
    private void trySpawnCave(int type) {
        double a = rnd.nextDouble() * Math.PI * 2;
        double d = 10 + rnd.nextDouble() * 14;
        int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
        int y = (int) Math.floor(p.y) + rnd.nextInt(13) - 6;
        if (y < 2 || y > Chunk.H - 3 || !world.loaded(x, z)) return;
        while (y > 2 && world.get(x, y - 1, z) == Blocks.AIR) y--;
        int below = world.get(x, y - 1, z);
        if (!Blocks.SOLID[below] || below == Blocks.LEAVES) return;
        int l = world.light(x, y, z);
        if ((l >> 4) > 3 || (l & 15) >= 6) return;
        Mob m = new Mob(type, x + 0.5, type == Mob.BAT ? y + 1.5 : y, z + 0.5);
        if (!m.boxFree(world, m.x, m.y, m.z)) return;
        giveArmor(m);
        mobs.add(m);
    }

    /** 3.2: a partir do dia 3 alguns monstros vem com armadura de cobre; do dia 7, de ferro. */
    void giveArmor(Mob m) {
        if (!m.hostile() || m.type == Mob.BOOMER || m.type == Mob.SPIDER || m.type == Mob.CAVE_SPIDER || m.type == Mob.BOSS) return;
        int d = day() + (difficulty == 2 ? 3 : 0);
        float chance = (d >= 7 ? 0.4f : d >= 3 ? 0.2f : 0f) + (difficulty == 2 ? 0.2f : 0f);
        if (rnd.nextFloat() >= chance) return;
        m.armor = d >= 7 && rnd.nextBoolean() ? 2 : 1;
        m.maxHealth += m.armor * 4;
        m.health = m.maxHealth;
    }

    /** Papagaios surgem voando acima das arvores e do capim. */
    private void trySpawnFlier(int type) {
        double a = rnd.nextDouble() * Math.PI * 2;
        double d = 10 + rnd.nextDouble() * 16;
        int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
        int top = world.top(x, z);
        if (top < 0 || top > Chunk.H - 6) return;
        Mob m = new Mob(type, x + 0.5, top + 2.5, z + 0.5);
        if (!m.boxFree(world, m.x, m.y, m.z)) return;
        m.color = rnd.nextInt(3);
        m.yaw = rnd.nextFloat() * 6.28f;
        mobs.add(m);
    }

    // ---------------------------------------------------------------- 2.6: barco
    /** Atualiza o barco; devolve true se ele quebrou (vira item). */
    private boolean boatTick(Mob m, float dt) {
        if (m.hurtTime > 0) m.hurtTime -= dt;
        if (m.health <= 0) {
            if (m.rider >= 0) dismount(m);
            spawnDrop(Items.BOAT, 1, 0, m.x, m.y + 0.5, m.z);
            return true;
        }
        int bxx = (int) Math.floor(m.x), bzz = (int) Math.floor(m.z);
        boolean water = Blocks.wet(world.get(bxx, (int) Math.floor(m.y + 0.2), bzz));
        boolean waterBelow = Blocks.wet(world.get(bxx, (int) Math.floor(m.y - 0.1), bzz));
        if (water) m.vy = Math.min(m.vy + 18 * dt, 1.5);
        else if (waterBelow) m.vy *= Math.max(0, 1 - dt * 8);
        else m.vy -= 26 * dt;
        if (m.rider < 0 || m.rider >= players) {
            m.vx *= Math.max(0, 1 - dt * 2);
            m.vz *= Math.max(0, 1 - dt * 2);
        }
        m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
        return false;
    }

    // ---------------------------------------------------------------- 2.9: trilhos e vagonete
    /** Direcoes 0 +Z, 1 +X, 2 -Z, 3 -X (como Shapes.facing). */
    private static final int[][] D4 = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
    /** Ligacoes de cada forma de trilho: 0 reto Z, 1 reto X, 2..5 curvas. */
    private static final int[][] RAIL_CONN = {{0, 2}, {1, 3}, {0, 1}, {1, 2}, {2, 3}, {3, 0}};

    /** Forma do trilho conforme os trilhos vizinhos (curva so no trilho comum). */
    public int railMetaFor(int x, int y, int z, int b, int fallback) {
        // rampa: ha trilho um bloco acima, logo ao lado (meta 6 + lado que sobe)
        for (int d = 0; d < 4; d++) {
            int ax = x + D4[d][0], az = z + D4[d][1];
            if (Blocks.isRail(world.get(ax, y + 1, az)) && !Blocks.isRail(world.get(ax, y, az))
                    && !Blocks.SOLID[world.get(x, y + 1, z)]) return 6 + d;
        }
        boolean[] c = new boolean[4];
        int n = 0;
        for (int d = 0; d < 4; d++) {
            int ax = x + D4[d][0], az = z + D4[d][1];
            c[d] = Blocks.isRail(world.get(ax, y, az)) || rampUpTo(ax, y - 1, az, d);
            if (c[d]) n++;
        }
        if (n == 0) return fallback;
        boolean zz = c[0] || c[2], xx = c[1] || c[3];
        if (b == Blocks.RAIL && zz && xx && !(c[0] && c[2]) && !(c[1] && c[3])) {
            if (c[0] && c[1]) return 2;
            if (c[1] && c[2]) return 3;
            if (c[2] && c[3]) return 4;
            return 5;
        }
        if (c[0] && c[2]) return 0;
        if (c[1] && c[3]) return 1;
        if (zz && !xx) return 0;
        if (xx && !zz) return 1;
        return fallback <= 1 ? fallback : 0;
    }

    // ---------------------------------------------------------------- 3.0: cercas, vaso, bigorna
    /** Plantas do vaso por meta (0 = vazio). */
    public static final int[] POT_PLANTS = {0, Blocks.FLOWER_RED, Blocks.FLOWER_YELLOW, Blocks.FLOWER_BLUE, Blocks.SAPLING, Blocks.CACTUS};

    /** Ligacoes da cerca (bit d = vizinho no lado d). */
    public int fenceMeta(int x, int y, int z) {
        int m = 0;
        for (int d = 0; d < 4; d++)
            if (Blocks.fenceLinks(world.get(x + D4[d][0], y, z + D4[d][1]))) m |= 1 << d;
        return m;
    }

    private void refreshFencesAround(int x, int y, int z) {
        for (int k = -1; k < 4; k++) {
            int ax = k < 0 ? x : x + D4[k][0], az = k < 0 ? z : z + D4[k][1];
            if (world.get(ax, y, az) != Blocks.FENCE && world.get(ax, y, az) != Blocks.STONE_WALL) continue;
            int nm = fenceMeta(ax, y, az);
            if (nm != world.meta(ax, y, az)) world.setMeta(ax, y, az, nm);
        }
    }

    /** Material que conserta o item na bigorna (0 = nao conserta). */
    public static int repairMaterial(int id) {
        if (Items.isSpear(id)) return id == Items.SPEAR ? Items.IRON_BAR : Items.DIAMOND;
        if (Items.isCopperTool(id) || Items.isCopperArmor(id)) return Items.COPPER_BAR;
        if (Items.isGold(id)) return Items.GOLD_BAR;
        if (id >= Items.TOOL_BASE && id <= Items.TOOL_LAST) {
            int tier = Items.toolTier(id);
            return tier == 1 ? Blocks.PLANKS : tier == 2 ? Blocks.COBBLE : tier == 3 ? Items.IRON_BAR : Items.DIAMOND;
        }
        if (id >= Items.ARMOR_BASE && id <= Items.ARMOR_LAST) {
            int mat = (id - Items.ARMOR_BASE) / 4;
            return mat == 0 ? Items.LEATHER : mat == 1 ? Items.IRON_BAR : Items.DIAMOND;
        }
        switch (id) {
            case Items.BOW: case Items.FISHING_ROD: return Items.STRING;
            case Items.SHEARS: return Items.IRON_BAR;
            case Items.SHIELD: case Items.HOE: return Blocks.PLANKS;
        }
        return 0;
    }

    /** Unidades de material para consertar: cada uma devolve 1/4 da durabilidade. */
    public int repairUnits(int slot) {
        int id = inv.id[slot], max = Items.maxDurability(id);
        if (max <= 0) return 0;
        return (int) Math.ceil(inv.wearOf(slot) * 4.0 / max);
    }

    /** Espacos da mochila (e armadura vestida) com itens gastos que a bigorna conserta. */
    public int[] anvilSlots() {
        int[] tmp = new int[inv.size()];
        int n = 0;
        for (int i = 0; i < inv.size(); i++)
            if (inv.id[i] != 0 && repairMaterial(inv.id[i]) != 0 && inv.wearOf(i) > 0) tmp[n++] = i;
        int[] r = new int[n];
        System.arraycopy(tmp, 0, r, 0, n);
        return r;
    }

    public static final int ANVIL_LEVELS = 1;

    /** Conserta na bigorna; devolve null ou a mensagem de erro. */
    public String anvilRepair(int slot) {
        int id = inv.id[slot], mat = repairMaterial(id);
        if (id == 0 || mat == 0 || inv.wearOf(slot) == 0) return "Nada para consertar";
        int units = repairUnits(slot), have = creative ? units : inv.total(mat);
        if (have <= 0) return "Falta " + Items.name(mat);
        if (!creative && xpLevel() < ANVIL_LEVELS) return "Precisa de " + ANVIL_LEVELS + " nível de experiência";
        int use = Math.min(units, have);
        int max = Items.maxDurability(id);
        inv.setWear(slot, Math.max(0, inv.wearOf(slot) - (int) Math.ceil(use * max / 4.0)));
        if (!creative) {
            inv.remove(mat, use);
            spendLevels(ANVIL_LEVELS);
        }
        sfx(Audio.CRAFT);
        return null;
    }

    /** Recalcula a forma do trilho em (x,y,z) e dos trilhos ao redor. */
    private void refreshRailsAround(int x, int y, int z) {
        for (int dy = -1; dy <= 1; dy++)
            for (int k = -1; k < 4; k++) {
                int ax = k < 0 ? x : x + D4[k][0], az = k < 0 ? z : z + D4[k][1], ay = y + dy;
                int rb = world.get(ax, ay, az);
                if (!Blocks.isRail(rb)) continue;
                int cur = world.meta(ax, ay, az) & 15;
                int nm = railMetaFor(ax, ay, az, rb, cur <= 1 ? cur : (cur >= 6 ? (cur - 6) & 1 : 0));
                if (nm != cur) world.setMeta(ax, ay, az, nm);
            }
    }

    /** Ha uma rampa em (x,y,z) que sobe para o lado oposto de d (ou seja, chega ao bloco de onde se olha na direcao d)? */
    private boolean rampUpTo(int x, int y, int z, int d) {
        return Blocks.isRail(world.get(x, y, z)) && (world.meta(x, y, z) & 15) == 6 + ((d + 2) & 3);
    }

    /** Jogador empurra o vagonete na direcao do trilho. */
    private void cartPush(Mob b, Controls c, float dt) {
        if (Math.abs(c.moveF) < 0.1f) return;
        double ax = -Math.sin(p.yaw) * c.moveF, az = -Math.cos(p.yaw) * c.moveF;
        double old = Math.sqrt(b.vx * b.vx + b.vz * b.vz);
        int bx = (int) Math.floor(b.x), by = (int) Math.floor(b.y + 0.1), bz = (int) Math.floor(b.z);
        if (!Blocks.isRail(world.get(bx, by, bz)) && Blocks.isRail(world.get(bx, by - 1, bz))) by--;
        int rm = Blocks.isRail(world.get(bx, by, bz)) ? world.meta(bx, by, bz) & 15 : -1;
        if (rm >= 6) rm = (rm - 6) & 1;
        if (rm == 0) b.vz += az * 7 * dt;
        else if (rm == 1) b.vx += ax * 7 * dt;
        else if (old > 0.1) {
            double k = (ax * b.vx + az * b.vz) / old;
            b.vx += b.vx / old * k * 7 * dt;
            b.vz += b.vz / old * k * 7 * dt;
        }
        double now = Math.sqrt(b.vx * b.vx + b.vz * b.vz), cap = Math.max(old, 5);
        if (now > cap) {
            b.vx *= cap / now;
            b.vz *= cap / now;
        }
    }

    /** Fisica do vagonete; devolve true se ele quebrou (vira item). */
    private boolean cartTick(Mob m, float dt) {
        if (m.hurtTime > 0) m.hurtTime -= dt;
        if (m.health <= 0) {
            if (m.rider >= 0) dismount(m);
            spawnDrop(Items.MINECART, 1, 0, m.x, m.y + 0.5, m.z);
            return true;
        }
        int bx = (int) Math.floor(m.x), by = (int) Math.floor(m.y + 0.1), bz = (int) Math.floor(m.z);
        int rb = world.get(bx, by, bz);
        if (!Blocks.isRail(rb) && Blocks.isRail(world.get(bx, by - 1, bz)) && (world.meta(bx, by - 1, bz) & 15) >= 6) {
            by--;
            rb = world.get(bx, by, bz);
        }
        m.vy -= 26 * dt;
        if (!Blocks.isRail(rb)) {
            m.vx *= Math.max(0, 1 - dt * 4);
            m.vz *= Math.max(0, 1 - dt * 4);
            m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
            return false;
        }
        // saiu da curva em que ja virou: libera para a proxima passagem
        if ((int) m.homeX != bx || (int) m.homeZ != bz || (int) m.homeY != by) m.homeY = -999;
        int meta = world.meta(bx, by, bz) & 15;
        int ramp = meta >= 6 ? (meta - 6) & 3 : -1;
        if (ramp >= 0) meta = ramp & 1;
        else if (rb == Blocks.POWERED_RAIL) meta &= 1;
        else if (meta > 5) meta = 0;
        double sp = Math.sqrt(m.vx * m.vx + m.vz * m.vz);
        double cx = bx + 0.5, cz = bz + 0.5;
        // direcao de viagem (0..3)
        int d;
        if (Math.abs(m.vz) >= Math.abs(m.vx)) d = m.vz >= 0 ? 0 : 2;
        else d = m.vx >= 0 ? 1 : 3;
        if (meta == 0) {
            if (d == 1 || d == 3) d = m.vz >= 0 ? 0 : 2;
            m.x = cx;
        } else if (meta == 1) {
            if (d == 0 || d == 2) d = 1;
            m.z = cz;
        } else {
            // curva: segue pela entrada ate o centro e sai pelo outro lado
            int a = RAIL_CONN[meta][0], e = RAIL_CONN[meta][1];
            boolean turned = (int) m.homeX == bx && (int) m.homeZ == bz && (int) m.homeY == by;
            if (!turned) {
                int entry = (d + 2) & 3, exit = entry == a ? e : entry == e ? a : e;
                double along = (d == 0 || d == 2) ? (m.z - cz) * D4[d][1] : (m.x - cx) * D4[d][0];
                if (d == 0 || d == 2) m.x = cx; else m.z = cz;
                if (along >= -sp * dt - 0.02) {
                    m.x = cx;
                    m.z = cz;
                    d = exit;
                    m.homeX = bx;
                    m.homeY = by;
                    m.homeZ = bz;
                }
            }
        }
        if (rb == Blocks.POWERED_RAIL && sp > 0.05) sp = Math.min(9, sp + 10 * dt);
        else sp *= Math.max(0, 1 - 0.3 * dt);
        // rampa: subindo perde velocidade (e volta se parar), descendo ganha
        if (ramp >= 0) {
            if (d == ramp) {
                sp -= 9 * dt;
                if (sp < 0.3) {
                    d = (d + 2) & 3;
                    sp = 0.3;
                }
            } else if (d == ((ramp + 2) & 3)) sp = Math.min(12, sp + 9 * dt);
        }
        if (sp < 0.04) sp = 0;
        // fim da linha: para no centro do ultimo trilho
        int nx = bx + D4[d][0], nz = bz + D4[d][1];
        double past = (d == 0 || d == 2) ? (m.z - cz) * D4[d][1] : (m.x - cx) * D4[d][0];
        boolean next = Blocks.isRail(world.get(nx, by, nz)) || rampUpTo(nx, by - 1, nz, d)
                || (ramp >= 0 && d == ramp && Blocks.isRail(world.get(nx, by + 1, nz)));
        if (sp > 0 && past >= 0 && !next && meta <= 1) {
            sp = 0;
            m.x = cx;
            m.z = cz;
        }
        m.vx = D4[d][0] * sp;
        m.vz = D4[d][1] * sp;
        if (sp > 0.1) m.yaw = (float) Math.atan2(-m.vx, -m.vz);
        if (ramp >= 0) {
            // na rampa o vagonete segue a inclinacao, sem colidir com o bloco de apoio
            m.x += m.vx * dt;
            m.z += m.vz * dt;
            double t;
            if (ramp == 0) t = m.z - bz;
            else if (ramp == 1) t = m.x - bx;
            else if (ramp == 2) t = 1 - (m.z - bz);
            else t = 1 - (m.x - bx);
            m.y = by + Math.max(0, Math.min(1, t)) + 0.05;
            m.vy = 0;
            return false;
        }
        m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
        if (m.hitH) {
            m.vx = m.vz = 0;
        }
        return false;
    }

    // ---------------------------------------------------------------- 2.9: plantacao e pocoes
    /** Melancia nasce num lado livre do pe maduro. */
    private void growMelon(int x, int y, int z) {
        int fruit = Blocks.fruitOf(world.get(x, y, z));
        if (fruit == 0) return;
        for (int d = 0; d < 4; d++)
            if (world.get(x + D4[d][0], y, z + D4[d][1]) == fruit) return;
        int s = rnd.nextInt(4);
        for (int k = 0; k < 4; k++) {
            int d = (s + k) & 3, nx = x + D4[d][0], nz = z + D4[d][1];
            int below = world.get(nx, y - 1, nz);
            if (world.get(nx, y, nz) == Blocks.AIR && (Blocks.grassy(below) || below == Blocks.DIRT || below == Blocks.FARMLAND)) {
                world.set(nx, y, nz, fruit);
                return;
            }
        }
    }

    /** Troca um item da mao pelo resultado (frasco cheio, frasco vazio...). */
    void giveReplacing(int item) {
        if (creative) {
            if (inv.add(item, 1) > 0) spawnDrop(item, 1, 0, p.x, p.y + 1, p.z);
            return;
        }
        inv.takeOne(selected);
        if (inv.id[selected] == 0) {
            inv.id[selected] = item;
            inv.count[selected] = 1;
        } else if (inv.add(item, 1) > 0) spawnDrop(item, 1, 0, p.x, p.y + 1, p.z);
    }

    public static final int POTION_TIME = 180;

    private void drinkPotion(int pot) {
        unlock(ACH_POTION);
        switch (pot) {
            case Items.POTION_HEAL:
                p.health = Math.min(p.maxHealth, p.health + 8);
                say("Poção de cura: +4 corações");
                break;
            case Items.POTION_NIGHT:
                p.nightVision = POTION_TIME;
                say("Visão noturna por 3 minutos");
                break;
            case Items.POTION_JUMP:
                p.jumpBoost = POTION_TIME;
                say("Salto alto por 3 minutos");
                break;
            case Items.POTION_STRENGTH:
                p.strength = POTION_TIME;
                say("Força por 3 minutos: golpes mais fortes");
                break;
            case Items.POTION_BREATH:
                p.waterBreath = POTION_TIME;
                say("Respira embaixo d'água por 3 minutos");
                break;
            case Items.POTION_FIRE:
                p.fireResist = POTION_TIME;
                say("Lava e fogo não machucam por 3 minutos");
                break;
            default:
                p.speedBoost = POTION_TIME;
                say("Velocidade por 3 minutos");
        }
        sfx(Audio.EAT);
        giveReplacing(Items.BOTTLE);
    }

    /** Pocoes do suporte: {ingrediente, pocao}. Todas usam um frasco de agua. */
    public static final int[][] BREWS = {
            {Items.GLISTERING_MELON, Items.POTION_HEAL}, {Items.GOLDEN_CARROT, Items.POTION_NIGHT},
            {Items.RABBIT_FOOT, Items.POTION_JUMP}, {Items.SUGAR, Items.POTION_SPEED},
            {Items.MUSHROOM, Items.POTION_STRENGTH}, {Items.PUFFERFISH, Items.POTION_BREATH}, {Items.EMBER_CRYSTAL, Items.POTION_FIRE}};

    /** Prepara a pocao i; devolve null se deu certo ou a mensagem do que falta. */
    public String brew(int i) {
        int ing = BREWS[i][0], pot = BREWS[i][1];
        if (!creative) {
            if (inv.total(Items.BOTTLE_WATER) < 1) return "Falta um frasco de água (encha o frasco na água)";
            if (inv.total(ing) < 1) return "Falta " + Items.name(ing);
            inv.remove(Items.BOTTLE_WATER, 1);
            inv.remove(ing, 1);
        }
        if (inv.add(pot, 1) > 0) spawnDrop(pot, 1, 0, p.x, p.y + 1, p.z);
        sfx(Audio.ENCHANT);
        return null;
    }

    /** Barco em que o jogador ligado esta sentado (ou null). */
    public Mob ridingBoat() {
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if ((m.vehicle() || m.mount()) && (m.rider == cur || m.rider2 == cur)) return m;
        }
        return null;
    }

    private void ridePlayerBoat(Mob b) {
        if (b.rider >= 0) return;
        b.rider = cur;
        p.x = b.x;
        p.z = b.z;
        p.y = b.y + 0.15;
        sfx(Audio.PLACE_WOOD);
        say("No barco! Pule para descer");
        unlock(ACH_BOAT);
    }

    private void rideMount(Mob b) {
        if (b.rider >= 0) return;
        b.rider = cur;
        p.x = b.x;
        p.z = b.z;
        p.y = b.y + mountHeight(b);
        b.yaw = p.yaw;
        sfx(Audio.HORSE);
        say(b.type == Mob.HORSE || b.type == Mob.CAMEL ? "Montado! Pule para saltar, agache para descer"
                : "Montado " + (b.type == Mob.DONKEY ? "no burro" : "na lhama") + "! Agache para descer");
        unlock(ACH_BOAT);
    }

    private static double mountHeight(Mob b) {
        switch (b.type) {
            case Mob.HORSE: return 1.0;
            case Mob.LLAMA: return 1.15;
            case Mob.DONKEY: return 0.85;
            case Mob.CAMEL: return 1.6;
            default: return 0.15;
        }
    }

    /** Nome com artigo para as mensagens de montaria. */
    private static String mountName(int type) {
        switch (type) {
            case Mob.HORSE: return "o cavalo";
            case Mob.LLAMA: return "a lhama";
            case Mob.DONKEY: return "o burro";
            default: return "o camelo";
        }
    }

    private void dismount(Mob b) {
        if (b.rider2 == cur) b.rider2 = -1;
        else {
            b.rider = b.rider2; // quem estava de carona assume
            b.rider2 = -1;
        }
        // desce para o lado, num lugar livre
        for (int k = 0; k < 8; k++) {
            double a = p.yaw + k * Math.PI / 4;
            double nx = b.x - Math.sin(a) * 1.4, nz = b.z - Math.cos(a) * 1.4;
            if (p.boxFree(world, nx, Math.floor(b.y) + 1, nz)) {
                p.x = nx;
                p.z = nz;
                p.y = Math.floor(b.y) + 1;
                break;
            }
        }
        p.vx = p.vy = p.vz = 0;
        fallStartY = p.y;
    }

    /** Jogador remando: o barco segue a camera. Devolve true se cuidou do movimento. */
    private boolean boatControl(float dt, Controls c, boolean jump) {
        Mob b = ridingBoat();
        if (b == null) return false;
        if (b.type == Mob.BALLOON || b.type == Mob.CAR || b.type == Mob.SUBMARINE) return vehicleControl(b, dt, c, jump);
        if (b.type == Mob.MINECART) {
            if (jump || c.down) {
                dismount(b);
                return true;
            }
            cartPush(b, c, dt);
            p.x = b.x;
            p.z = b.z;
            p.y = b.y + 0.35;
            p.vx = p.vy = p.vz = 0;
            p.onGround = true;
            fallStartY = p.y;
            return true;
        }
        if (b.mount()) {
            if (c.down) {
                dismount(b);
                return true;
            }
            double sp = b.type == Mob.HORSE ? 8.5 : b.type == Mob.CAMEL ? 6.5 : b.type == Mob.DONKEY ? 6.0 : 4.6;
            sp *= 1 + 0.07 * b.friend();
            if (b.inWater) sp *= 0.4;
            double fx = -Math.sin(p.yaw), fz = -Math.cos(p.yaw);
            double tx = (fx * c.moveF + Math.cos(p.yaw) * c.moveS * 0.6) * sp, tz = (fz * c.moveF - Math.sin(p.yaw) * c.moveS * 0.6) * sp;
            b.vx += (tx - b.vx) * Math.min(1, dt * 5);
            b.vz += (tz - b.vz) * Math.min(1, dt * 5);
            b.walking = Math.abs(c.moveF) + Math.abs(c.moveS) > 0.1f;
            if (b.walking) b.yaw = p.yaw;
            if (jump && b.onGround) b.vy = b.type == Mob.HORSE ? 10.5 : b.type == Mob.CAMEL ? 9.0 : 7.5;
            p.x = b.x;
            p.z = b.z;
            p.y = b.y + mountHeight(b);
            p.vx = p.vy = p.vz = 0;
            p.onGround = true;
            fallStartY = p.y;
            return true;
        }
        if (jump || c.down) {
            dismount(b);
            return true;
        }
        boolean onWater = Blocks.wet(world.get((int) Math.floor(b.x), (int) Math.floor(b.y - 0.1), (int) Math.floor(b.z)))
                || Blocks.wet(world.get((int) Math.floor(b.x), (int) Math.floor(b.y + 0.2), (int) Math.floor(b.z)));
        double sp = onWater ? 7.5 : 1.2;
        double fx = -Math.sin(p.yaw), fz = -Math.cos(p.yaw);
        double tx = fx * c.moveF * sp + Math.cos(p.yaw) * c.moveS * sp * 0.5, tz = fz * c.moveF * sp - Math.sin(p.yaw) * c.moveS * sp * 0.5;
        b.vx += (tx - b.vx) * Math.min(1, dt * 2.5);
        b.vz += (tz - b.vz) * Math.min(1, dt * 2.5);
        if (c.moveF != 0 || c.moveS != 0) b.yaw = p.yaw;
        p.x = b.x;
        p.z = b.z;
        p.y = b.y + 0.15;
        p.vx = p.vy = p.vz = 0;
        p.onGround = true;
        fallStartY = p.y;
        return true;
    }

    // ---------------------------------------------------------------- 2.6: cachorro
    private float dogTick(Mob m, float dt, double dist, double dx, double dz) {
        if (m.health < m.maxHealth) m.health = Math.min(m.maxHealth, m.health + dt * 0.1f);
        if (m.sitting) {
            m.walking = false;
            m.target = null;
            return 0;
        }
        Mob t = m.target;
        if (t != null && (t.health <= 0 || !mobs.contains(t) || Math.abs(t.x - m.x) + Math.abs(t.z - m.z) > 24)) t = m.target = null;
        if (t == null && m.aiTimer <= 0) {
            m.aiTimer = 1;
            double best = 100;
            for (int i = 0; i < mobs.size(); i++) {
                Mob o = mobs.get(i);
                if (!o.hostile() || o.type == Mob.BOSS && o.health > o.maxHealth * 0.99f) continue;
                double ox = o.x - p.x, oz = o.z - p.z, d = ox * ox + oz * oz;
                if (d < best) {
                    best = d;
                    t = o;
                }
            }
            m.target = t;
        }
        if (t != null) {
            double tx = t.x - m.x, tz = t.z - m.z, td = Math.sqrt(tx * tx + tz * tz);
            m.yaw = (float) Math.atan2(-tx, -tz);
            m.walking = td > 1.1;
            if (td < 1.6 && Math.abs(t.y - m.y) < 2 && m.attackCd <= 0) {
                t.health -= 4 + m.friend();
                t.hurtTime = 0.3f;
                t.vx = tx / (td + 1e-6) * 4;
                t.vz = tz / (td + 1e-6) * 4;
                t.vy = 3;
                m.attackCd = 0.9f;
                sfx(Audio.DOG);
            }
            return 5f;
        }
        float fs = fetchTick(m, dist);
        if (fs > 0) {
            m.yaw = (float) Math.atan2(m.x - fetchX, m.z - fetchZ);
            m.walking = true;
            return fs;
        }
        // segue o dono
        if (dist > 3) {
            m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
            m.walking = true;
            return dist > 8 ? 5.5f : 4f;
        }
        m.walking = false;
        return 0;
    }

    // ---------------------------------------------------------------- 2.6: chefe
    private void bossSpecial(Mob m, float dt, double dist) {
        m.slamCd -= dt;
        m.summonCd -= dt;
        if (m.slamCd <= 0 && dist < 9) {
            m.slamCd = 6 + rnd.nextFloat() * 2;
            m.vy = 9;
            // pancada no chao: machuca e empurra quem estiver perto
            if (dist < 5 && Math.abs(p.y - m.y) < 3) {
                mobDamage(5);
                double dx = p.x - m.x, dz = p.z - m.z, l = Math.sqrt(dx * dx + dz * dz) + 1e-6;
                kx = dx / l * 10;
                kz = dz / l * 10;
                if (p.onGround) p.vy = 7;
            }
            sfx(Audio.EXPLODE);
            sparks(m.x, m.y + 0.3, m.z, 3f, Tex.BOSS_BODY);
        }
        if (m.summonCd <= 0) {
            m.summonCd = 12 + rnd.nextFloat() * 4;
            int count = 0;
            for (int i = 0; i < mobs.size(); i++) if (mobs.get(i).type == Mob.SHADOW) count++;
            for (int k = 0; k < 2 && count < 6; k++, count++) {
                double a = rnd.nextDouble() * Math.PI * 2;
                double sx = m.x + Math.cos(a) * 3, sz = m.z + Math.sin(a) * 3;
                Mob s = new Mob(Mob.SHADOW, sx, m.y + 0.5, sz);
                if (s.boxFree(world, s.x, s.y, s.z)) mobs.add(s);
            }
            sfx(Audio.BOSS);
            say("O Guardião chamou as sombras!");
        }
    }

    /** O chefe vivo mais perto (para a barra de vida). */
    public Mob bossNear() {
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.type == Mob.BOSS) return m;
        }
        return null;
    }

    // ---------------------------------------------------------------- 2.6: vilas e masmorras
    private void villageTick() {
        int cx = (int) Math.floor(p.x / 16), cz = (int) Math.floor(p.z / 16);
        for (int dz = -3; dz <= 3; dz++)
            for (int dx = -3; dx <= 3; dx++) {
                int hx = cx + dx, hz = cz + dz;
                if (!world.gen.hasHouse(hx, hz)) continue;
                double hxw = hx * 16 + 7.5, hzw = hz * 16 + 9.5;
                if (!world.loaded((int) hxw, (int) hzw)) continue;
                int near = 0;
                for (int i = 0; i < mobs.size(); i++) {
                    Mob o = mobs.get(i);
                    if (o.type == Mob.VILLAGER && o.settler < 0 && Math.abs(o.x - hxw) < 20 && Math.abs(o.z - hzw) < 20) near++;
                }
                if (near >= 2) continue;
                int base = world.gen.houseBase(hx, hz);
                Mob v = new Mob(Mob.VILLAGER, hxw, base + 1, hzw);
                if (!v.boxFree(world, v.x, v.y, v.z)) continue;
                v.job = Math.abs((hx * 31 + hz * 17 + near) % JOB_NAME.length);
                v.yaw = rnd.nextFloat() * 6.28f;
                mobs.add(v);
                return;
            }
    }

    /** Geradores das masmorras soltam monstros no escuro, perto do jogador. */
    private void spawnerTick() {
        if (creative) return;
        int cx = (int) Math.floor(p.x / 16), cz = (int) Math.floor(p.z / 16);
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++) {
                int[] s = world.gen.dungeonSpawner(cx + dx, cz + dz);
                if (s == null || world.get(s[0], s[1], s[2]) != Blocks.SPAWNER) continue;
                double ddx = s[0] + 0.5 - p.x, ddy = s[1] - p.y, ddz = s[2] + 0.5 - p.z;
                if (ddx * ddx + ddz * ddz > 18 * 18 || Math.abs(ddy) > 10) continue;
                int near = 0;
                for (int i = 0; i < mobs.size(); i++) {
                    Mob o = mobs.get(i);
                    if (o.hostile() && Math.abs(o.x - s[0]) < 8 && Math.abs(o.z - s[2]) < 8) near++;
                }
                if (near >= 3) continue;
                float r = rnd.nextFloat();
                Mob m = new Mob(r < 0.55f ? Mob.SHADOW : r < 0.8f ? Mob.ARCHER : Mob.CAVE_SPIDER, s[0] + 0.5 + rnd.nextInt(3) - 1, s[1], s[2] + 0.5 + rnd.nextInt(3) - 1);
                giveArmor(m);
                if (m.boxFree(world, m.x, m.y, m.z)) mobs.add(m);
            }
    }

    // ---------------------------------------------------------------- 2.6: conquistas
    public static final int ACH_WOOD = 0, ACH_TABLE = 1, ACH_PICK = 2, ACH_IRON = 3, ACH_DIAMOND = 4, ACH_NIGHT = 5,
            ACH_HUNTER = 6, ACH_FARMER = 7, ACH_DOG = 8, ACH_BOAT = 9, ACH_TRADE = 10, ACH_ENCHANT = 11,
            ACH_DUNGEON = 12, ACH_WOOL = 13, ACH_FISH = 14, ACH_BOSS = 15, ACH_ABYSS = 16,
            ACH_GLIDE = 17, ACH_DECOR = 18, ACH_POTION = 19, ACH_SNOW = 20, ACH_SEA = 21, ACH_FRIEND = 22, ACH_STORY = 23, ACH_LASSO = 24, ACH_TOWER = 25, ACH_SERPENT = 26, ACH_CARE = 27, ACH_HOUSE = 28, ACH_VILLAGE = 29, ACH_BOOK = 30, ACH_TWIN = 31;
    public static final String[] ACH_NAME = {"Primeira madeira", "Mão na massa", "Hora de minerar", "Ferro!",
            "Diamante!", "Primeira noite", "Caçador de sombras", "Fazendeiro", "Melhor amigo", "Marinheiro",
            "Bom negócio", "Encantador", "Explorador de masmorras", "Lã colorida", "Pescador", "Herói do reino", "Além do portal",
            "Asas de pano", "Casa bonita", "Alquimista", "Guerra de neve", "Tesouro do mar", "Mão amiga",
            "Contador de histórias", "Laço certeiro", "Senhor dos ventos", "Domador da serpente", "Melhor cuidador", "Casa própria", "Bem-vindo, vizinho", "Página completa", "Dupla imbatível"};
    public static final String[] ACH_HINT = {"Pegue um tronco", "Crie uma bancada de trabalho", "Crie uma picareta",
            "Consiga uma barra de ferro", "Ache um diamante", "Sobreviva até o dia 2", "Derrote um monstro",
            "Colha trigo", "Dome um cachorro com osso", "Ande de barco", "Negocie com um morador",
            "Encante um item", "Destrua um gerador de monstros", "Tose uma ovelha", "Pesque um peixe",
            "Vença o Guardião das Sombras", "Entre no Abismo de Brasa",
            "Plane de asa-delta", "Coloque um quadro, moldura ou suporte", "Beba uma poção",
            "Acerte uma criatura com bola de neve", "Abra o baú de um naufrágio", "Levante um amigo caído",
            "Complete uma história dos moradores", "Lace um animal",
            "Vença o Colosso no alto da Torre dos Ventos", "Vença a Serpente das Dunas", "Cuide de um bicho com carinho e banho", "Coloque uma casa pronta", "Traga um morador para a sua vila", "Complete uma página do livro da aventura", "Abra o cofre do Templo Gêmeo"};

    public boolean hasAch(int i) { return (achievements & (1 << i)) != 0; }

    public int achCount() { return Integer.bitCount(achievements); }

    public void unlock(int i) {
        if (creative || parkour || hasAch(i)) return;
        achievements |= 1 << i;
        sfx(Audio.ACHIEVE);
        lastAch = ACH_NAME[i];
        lastAchTime = 4f;
    }

    /** Ultima conquista (a interface mostra um aviso). */
    public String lastAch = "";
    public float lastAchTime;

    /** Conquistas que dependem do que esta na mochila (checadas 1x por segundo). */
    private float achTimer;

    private void achTick(float dt) {
        if (lastAchTime > 0) lastAchTime -= dt;
        achTimer += dt;
        if (achTimer < 1) return;
        achTimer = 0;
        if (creative || parkour) return;
        for (int i = 0; i < Inventory.MAIN; i++) {
            int id = inv.id[i];
            if (id == 0) continue;
            if (id == Blocks.LOG) unlock(ACH_WOOD);
            else if (id == Blocks.TABLE) unlock(ACH_TABLE);
            else if (Items.toolType(id) == Blocks.TOOL_PICK) unlock(ACH_PICK);
            else if (id == Items.IRON_BAR) unlock(ACH_IRON);
            else if (id == Items.DIAMOND) unlock(ACH_DIAMOND);
            else if (id == Items.WHEAT_ITEM) unlock(ACH_FARMER);
            else if (id == Items.FISH_RAW) unlock(ACH_FISH);
        }
        int d = day();
        if (d >= 2) unlock(ACH_NIGHT);
        if (d > announcedDay) {
            if (announcedDay > 0) say("Dia " + d);
            announcedDay = d;
        }
    }

    /** Dia atual (comeca em 1). */
    public int day() { return (int) (time / DAY_LENGTH) + 1; }

    // ---------------------------------------------------------------- 2.6: troca com moradores
    /** Ofertas: {item pago, quantidade, item recebido, quantidade}. */
    private static final int[][][] OFFERS = {
            { // fazendeiro
                    {Items.WHEAT_ITEM, 20, Items.EMERALD, 1}, {Blocks.WOOL, 12, Items.EMERALD, 1},
                    {Items.EMERALD, 1, Items.BREAD, 6}, {Items.EMERALD, 1, Items.APPLE, 5},
                    {Items.EMERALD, 2, Items.MEAT_COOKED, 6}, {Items.EMERALD, 6, Items.GOLDEN_APPLE, 1},
                    {Items.EMERALD, 1, Items.CARROT, 5}, {Items.EMERALD, 1, Items.MELON_SEEDS, 3},
                    {Items.EMERALD, 1, Items.POTATO, 4}, {Items.EMERALD, 1, Items.CORN_COB, 4}, {Items.EMERALD, 1, Items.PUMPKIN_SEEDS, 3}},
            { // ferreiro
                    {Items.COAL, 15, Items.EMERALD, 1}, {Items.IRON_BAR, 5, Items.EMERALD, 1},
                    {Items.EMERALD, 4, Items.SHIELD, 1}, {Items.EMERALD, 6, 0, 1}, // espada de ferro (montada abaixo)
                    {Items.EMERALD, 8, 0, 2}, {Items.EMERALD, 12, Items.DIAMOND, 1}},
            { // explorador
                    {Items.FEATHER, 16, Items.EMERALD, 1}, {Items.LEATHER, 8, Items.EMERALD, 1},
                    {Items.EMERALD, 2, Items.COMPASS, 1}, {Items.EMERALD, 3, Items.MAP, 1},
                    {Items.EMERALD, 1, Items.ARROW, 12}, {Items.EMERALD, 2, Items.BONE, 4}},
            { // pescador
                    {Items.FISH_RAW, 15, Items.EMERALD, 1}, {Items.SALMON_RAW, 10, Items.EMERALD, 1},
                    {Items.EMERALD, 1, Items.FISH_COOKED, 6}, {Items.EMERALD, 1, Items.SALMON_COOKED, 4},
                    {Items.EMERALD, 2, Items.FISHING_ROD, 1}, {Items.EMERALD, 3, Items.BUCKET, 1}},
            { // bibliotecario
                    {Items.LEATHER, 6, Items.EMERALD, 1}, {Items.FEATHER, 12, Items.EMERALD, 1},
                    {Items.EMERALD, 3, Blocks.BOOKSHELF, 1}, {Items.EMERALD, 2, Items.CLOCK, 1},
                    {Items.EMERALD, 2, Blocks.LANTERN, 2}, {Items.EMERALD, 10, Blocks.ENCHANT_TABLE, 1}},
            { // pastor
                    {Blocks.WOOL, 12, Items.EMERALD, 1}, {Items.EMERALD, 2, Items.SHEARS, 1},
                    {Items.EMERALD, 1, Blocks.WOOL + 5, 3}, {Items.EMERALD, 1, Blocks.WOOL + 1, 3},
                    {Items.EMERALD, 1, Blocks.CARPET + 3, 4}, {Items.EMERALD, 2, Blocks.BED, 1}}};

    public int[][] offers(Mob v) {
        int[][] o = OFFERS[Math.max(0, Math.min(OFFERS.length - 1, v.job))];
        int[][] r = new int[o.length][];
        for (int i = 0; i < o.length; i++) {
            r[i] = o[i].clone();
            if (r[i][2] == 0) r[i][2] = Items.tool(r[i][3] == 1 ? 2 : 0, 3); // espada ou picareta de ferro
            if (v.job == 1 && r[i][2] != o[i][2]) r[i][3] = 1;
        }
        return r;
    }

    public static final String[] JOB_NAME = {"Fazendeiro", "Ferreiro", "Explorador", "Pescador", "Bibliotecário", "Pastor"};

    // ---------------------------------------------------------------- 3.4: missoes dos moradores
    /** Pedidos por profissao: {item pedido, quantidade, recompensa, quantidade}. */
    private static final int[][][] QUESTS = {
        {{Items.WHEAT_ITEM, 10, Items.EMERALD, 3}, {Items.CARROT, 8, Items.EMERALD, 3}, {Items.APPLE, 5, Items.GOLDEN_APPLE, 1}},
        {{Blocks.COAL_ORE, 0, 0, 0}, {Items.IRON_BAR, 4, Items.EMERALD, 4}, {Items.COAL, 12, Items.EMERALD, 2}},
        {{Blocks.LOG, 16, Items.EMERALD, 2}, {Items.BONE, 6, Items.EMERALD, 2}, {Items.STRING, 4, Items.EMERALD, 2}},
        {{Items.FISH_RAW, 6, Items.EMERALD, 3}, {Items.STRING, 3, Items.EMERALD, 1}, {Items.FISH_RAW, 10, Items.EMERALD, 5}},
        {{Items.LEATHER, 4, Items.EMERALD, 3}, {Blocks.WOOL, 8, Items.EMERALD, 2}, {Items.COAL, 8, Items.EMERALD, 2}},
        {{Blocks.WOOL, 12, Items.EMERALD, 3}, {Items.WHEAT_ITEM, 12, Items.EMERALD, 3}, {Items.LEATHER, 3, Items.EMERALD, 2}},
    };

    private long questKey(Mob v) {
        long hx = (long) Math.floor(v.homeX) & 0xFFFFFL, hz = (long) Math.floor(v.homeZ) & 0xFFFFFL;
        return (hx << 40) | (hz << 20) | (day() & 0xFFFFF);
    }

    /** Pedido de hoje deste morador, ou null se ja foi cumprido. */
    public int[] quest(Mob v) {
        if (questsDone.contains(questKey(v))) return null;
        int[][] pool = QUESTS[Math.max(0, Math.min(QUESTS.length - 1, v.job))];
        int i = (int) ((Math.abs((long) Math.floor(v.homeX) * 31 + (long) Math.floor(v.homeZ) * 17) + day()) % pool.length);
        int[] q = pool[i];
        if (q[1] == 0) q = new int[]{Items.IRON_BAR, 3, Items.EMERALD, 3};
        return q;
    }

    /** Entrega o pedido; devolve null se deu certo ou a mensagem de erro. */
    public String completeQuest(Mob v) {
        int[] q = quest(v);
        if (q == null) return "Pedido de hoje já entregue. Volte amanhã";
        if (!creative && inv.total(q[0]) < q[1]) return "Faltam " + (q[1] - inv.total(q[0])) + " " + Items.name(q[0]);
        if (!creative) inv.remove(q[0], q[1]);
        int left = inv.add(q[2], q[3]);
        if (left > 0) spawnDrop(q[2], left, 0, p.x, p.y + 1, p.z);
        questsDone.add(questKey(v));
        addXp(8);
        sfx(Audio.TRADE);
        hearts(v);
        return null;
    }

    public boolean trade(int[] o) {
        if (inv.total(o[0]) < o[1]) return false;
        inv.remove(o[0], o[1]);
        int left = inv.add(o[2], o[3]);
        if (left > 0) spawnDrop(o[2], left, 0, p.x, p.y + 1, p.z);
        sfx(Audio.TRADE);
        unlock(ACH_TRADE);
        return true;
    }

    // ---------------------------------------------------------------- 2.6: encantamento
    /** Niveis de XP para o encantamento de nivel lvl. */
    public static int enchantCost(int lvl) { return lvl == 1 ? 3 : lvl == 2 ? 6 : 10; }

    /** Ouro encanta pela metade do custo. */
    public static int enchantCost(int lvl, int item) {
        int c = enchantCost(lvl);
        return Items.isGold(item) ? (c + 1) / 2 : c;
    }

    public String enchant(int lvl) { return enchant(lvl, 0); }

    public String enchant(int lvl, int type) {
        int held = selectedItem();
        if (!Items.enchantable(held)) return "Segure uma ferramenta, arma ou armadura";
        if (inv.ench(selected, type) >= lvl) return "Este item já tem esse encantamento";
        int cost = enchantCost(lvl, held);
        if (!creative && xpLevel() < cost) return "Precisa de " + cost + " níveis de experiência";
        if (!creative) spendLevels(cost);
        inv.setEnch(selected, lvl, type);
        sfx(Audio.ENCHANT);
        unlock(ACH_ENCHANT);
        return null;
    }

    // ---------------------------------------------------------------- 2.6: placas
    public String signText(int x, int y, int z) {
        String s = signs.get(key(x, y, z));
        return s == null ? "" : s;
    }

    public void setSign(String text) {
        if (world.get(signX, signY, signZ) != Blocks.SIGN) return;
        signs.put(key(signX, signY, signZ), text);
    }

    // ---------------------------------------------------------------- 2.6: escudo
    /** Segurando o escudo com o botao de usar apertado. */
    public boolean blocking;

    // ---------------------------------------------------------------- salvar / carregar
    private static long readHeaderSeed(File f) throws IOException {
        DataInputStream in = new DataInputStream(new FileInputStream(f));
        try {
            in.readInt();
            return in.readLong();
        } finally {
            in.close();
        }
    }

    public void save() {
        if (trials.kind == Trials.RINGS) trials.stop(); // volta ao chao antes de guardar
        // o que um animal estava trazendo vai para a mochila do dono (itens no chao nao sao salvos)
        int wasP = cur;
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            if (m.carry == null) continue;
            bind(m.owner >= 0 && m.owner < players ? m.owner : 0);
            dropCarry(m, true);
        }
        bind(wasP);
        world.saveAll();
        if (dir == null) return;
        File f = new File(dir, "mundo.dat"), tmp = new File(dir, "mundo.dat.tmp");
        try {
            FileOutputStream fos = new FileOutputStream(tmp);
            DataOutputStream out = new DataOutputStream(fos);
            try {
                out.writeInt(5);
                out.writeLong(seed);
                out.writeInt(mode);
                out.writeDouble(time);
                out.writeFloat(weatherTime);
                out.writeBoolean(raining);
                int was = cur;
                bind(0);
                writePlayer(out);
                out.writeBoolean(p2Known);
                if (p2Known) {
                    bind(1);
                    writePlayer(out);
                }
                bind(was);
                out.flush();
                fos.getFD().sync(); // grava de verdade antes de trocar (TV desligada da tomada)
            } finally {
                out.close();
            }
            saveEntities();
            saveMarks();
            if (story != null) story.save();
            album.save();
            village.save();
            skills.store();
            park.store();
            fair.store();
            shop.store();
            jam.store();
            extra.put("pratos", kitchen.known);
            extra.save();
            saveCanvases();
            replace(tmp, f);
        } catch (IOException e) {
            say("Erro ao salvar");
        }
    }

    private void writePlayer(DataOutputStream out) throws IOException {
        out.writeDouble(p.x);
        out.writeDouble(p.seated ? p.seatY + 1.2 : p.y);
        out.writeDouble(p.z);
        out.writeFloat(p.yaw);
        out.writeFloat(pitch);
        out.writeFloat(p.health);
        out.writeInt(food);
        out.writeBoolean(flying);
        out.writeDouble(spawnX);
        out.writeDouble(spawnY);
        out.writeDouble(spawnZ);
        out.writeInt(selected);
        inv.write(out);
        out.writeInt(cpIndex);
        out.writeFloat(runTime);
        out.writeBoolean(running);
        out.writeBoolean(finished);
        out.writeInt(p.xp);
    }

    private void readPlayer(DataInputStream in, int ver) throws IOException {
        p.x = in.readDouble();
        p.y = in.readDouble();
        p.z = in.readDouble();
        p.yaw = in.readFloat();
        pitch = in.readFloat();
        p.health = in.readFloat();
        food = in.readInt();
        flying = in.readBoolean();
        spawnX = in.readDouble();
        spawnY = in.readDouble();
        spawnZ = in.readDouble();
        selected = in.readInt();
        inv.read(in);
        cpIndex = in.readInt();
        runTime = in.readFloat();
        running = in.readBoolean();
        finished = in.readBoolean();
        if (ver >= 5) p.xp = Math.max(0, in.readInt());
        if (selected < 0 || selected > 8) selected = 0;
        if (p.health <= 0) {
            p.health = 20;
            p.x = spawnX;
            p.y = spawnY;
            p.z = spawnZ;
        }
    }

    private static void replace(File tmp, File f) {
        if (!tmp.renameTo(f)) {
            f.delete();
            tmp.renameTo(f);
        }
    }

    private void load(File f) throws IOException {
        DataInputStream in = new DataInputStream(new FileInputStream(f));
        try {
            int ver = in.readInt();
            in.readLong();
            if (ver >= 3) in.readInt();
            else in.readBoolean();
            time = in.readDouble();
            if (ver >= 5) {
                weatherTime = in.readFloat();
                raining = in.readBoolean();
                if (raining && rainOpt == 0) weatherTime = Math.min(weatherTime, 90); // mundos antigos: a chuva de agora acaba logo
            }
            if (ver >= 4) {
                readPlayer(in, ver);
                p2Known = in.readBoolean();
                if (p2Known) {
                    bind(1);
                    readPlayer(in, ver);
                    bind(0);
                }
                return;
            }
            p.x = in.readDouble();
            p.y = in.readDouble();
            p.z = in.readDouble();
            p.yaw = in.readFloat();
            pitch = in.readFloat();
            p.health = in.readFloat();
            food = in.readInt();
            flying = in.readBoolean();
            spawnX = in.readDouble();
            spawnY = in.readDouble();
            spawnZ = in.readDouble();
            selected = in.readInt();
            if (ver >= 3) {
                inv.read(in);
                cpIndex = in.readInt();
                runTime = in.readFloat();
                running = in.readBoolean();
                finished = in.readBoolean();
            } else {
                // versao 1.0: 36 espacos, ids antigos de ferramentas
                for (int i = 0; i < 36; i++) {
                    int id = in.readShort(), n = in.readShort();
                    id = convertOldItem(id);
                    if (Items.valid(id) && n > 0) {
                        inv.id[i] = id;
                        inv.count[i] = n;
                    }
                }
            }
        } finally {
            in.close();
        }
        if (selected < 0 || selected > 8) selected = 0;
        if (p.health <= 0) {
            p.health = 20;
            p.x = spawnX;
            p.y = spawnY;
            p.z = spawnZ;
        }
    }

    /** Converte ids de itens da versao 1.0. */
    private static int convertOldItem(int id) {
        if (id > 0 && id < 25) return id;
        switch (id) {
            case 100: return Items.STICK;
            case 101: return Items.tool(0, 1);
            case 102: return Items.tool(0, 2);
            case 103: return Items.tool(0, 3);
            case 104: return Items.tool(1, 1);
            case 105: return Items.tool(1, 2);
            case 106: return Items.tool(1, 3);
            case 107: return Items.tool(2, 1);
            case 108: return Items.tool(2, 2);
            case 109: return Items.tool(2, 3);
            case 110: return Items.COAL;
            case 111: return Items.IRON_BAR;
            case 112: return Items.MEAT_RAW;
            case 113: return Items.MEAT_COOKED;
            case 114: return Items.APPLE;
        }
        return 0;
    }

    private void saveEntities() throws IOException {
        File f = new File(dir, "entidades.dat"), tmp = new File(dir, "entidades.dat.tmp");
        DataOutputStream out = new DataOutputStream(new FileOutputStream(tmp));
        try {
            out.writeInt(6);
            out.writeInt(containers.size());
            for (Container ct : containers.values()) {
                out.writeInt(ct.type);
                out.writeInt(ct.x);
                out.writeInt(ct.y);
                out.writeInt(ct.z);
                out.writeFloat(ct.burn);
                out.writeFloat(ct.burnMax);
                out.writeFloat(ct.cook);
                ct.inv.write(out);
            }
            out.writeInt(crops.size());
            for (Long k : crops) out.writeLong(k);
            // versao 2: placas, conquistas, cachorros domados e barcos
            out.writeInt(signs.size());
            for (java.util.Map.Entry<Long, String> e : signs.entrySet()) {
                out.writeLong(e.getKey());
                out.writeUTF(e.getValue());
            }
            out.writeInt(achievements);
            int keep = 0;
            for (int i = 0; i < mobs.size(); i++) if (mobs.get(i).persistent() && mobs.get(i).type != Mob.VILLAGER) keep++;
            out.writeInt(keep);
            for (int i = 0; i < mobs.size(); i++) {
                Mob m = mobs.get(i);
                if (!m.persistent() || m.type == Mob.VILLAGER) continue;
                out.writeInt(m.type);
                out.writeDouble(m.x);
                out.writeDouble(m.y);
                out.writeDouble(m.z);
                out.writeFloat(m.health);
                out.writeInt(m.owner);
                out.writeBoolean(m.sitting);
                // versao 3: montarias e gatos
                out.writeBoolean(m.tamed);
                out.writeBoolean(m.saddled);
                out.writeInt(m.color | (m.fetch ? 0x100 : 0) | (m.leash == 2 ? 0x200 : 0) | (m.cared() ? 0x400 : 0));
                out.writeBoolean(m.box != null);
                if (m.box != null) m.box.inv.write(out);
            }
            // versao 4: mecanismos, dificuldade e missoes cumpridas
            out.writeInt(mechs.size());
            for (Long k : mechs) out.writeLong(k);
            out.writeInt(difficulty | (pvp ? 0 : 16) | help[0] << 8 | help[1] << 10); // bit 16 = dano entre jogadores desligado
            out.writeInt(questsDone.size());
            for (Long k : questsDone) out.writeLong(k);
            // versao 5: cuidados, na mesma ordem dos bichos
            for (int i = 0; i < mobs.size(); i++) {
                Mob m = mobs.get(i);
                if (!m.persistent() || m.type == Mob.VILLAGER) continue;
                out.writeUTF(m.name);
                out.writeInt(m.outfit | m.collar << 8 | (m.petted ? 0x10000 : 0) | (m.bathed ? 0x20000 : 0));
                out.writeFloat(m.happy);
                out.writeInt(m.love);
            }
        } finally {
            out.close();
        }
        replace(tmp, f);
    }

    /** Animal que estava amarrado: prende de novo na cerca mais perto. */
    private void retie(Mob m) {
        double best = 1e9;
        int bx = (int) Math.floor(m.x), by = (int) Math.floor(m.y), bz = (int) Math.floor(m.z);
        world.load(bx >> 4, bz >> 4);
        for (int cz = (bz - 5) >> 4; cz <= (bz + 5) >> 4; cz++) for (int cx = (bx - 5) >> 4; cx <= (bx + 5) >> 4; cx++) if (world.chunk(cx, cz) == null) world.load(cx, cz);
        for (int y = by - 3; y <= by + 3; y++) for (int z = bz - 5; z <= bz + 5; z++) for (int x = bx - 5; x <= bx + 5; x++) {
            int b = world.get(x, y, z);
            if (b != Blocks.FENCE && b != Blocks.STONE_WALL) continue;
            double d = (x + 0.5 - m.x) * (x + 0.5 - m.x) + (y - m.y) * (y - m.y) + (z + 0.5 - m.z) * (z + 0.5 - m.z);
            if (d >= best) continue;
            best = d;
            m.leash = 2;
            m.leashX = x + 0.5; m.leashY = y + 0.8; m.leashZ = z + 0.5;
        }
    }

    private void loadEntities() {
        File f = new File(dir, "entidades.dat");
        if (!f.exists()) return;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new FileInputStream(f));
            int ver = in.readInt();
            Mob[] order = {};
            int n = in.readInt();
            for (int i = 0; i < n; i++) {
                int type = in.readInt(), x = in.readInt(), y = in.readInt(), z = in.readInt();
                Container ct = new Container(type, x, y, z);
                ct.burn = in.readFloat();
                ct.burnMax = in.readFloat();
                ct.cook = in.readFloat();
                ct.inv.read(in);
                containers.put(key(x, y, z), ct);
            }
            int c = in.readInt();
            for (int i = 0; i < c; i++) crops.add(in.readLong());
            if (ver >= 2) {
                int ns = in.readInt();
                for (int i = 0; i < ns; i++) {
                    long k = in.readLong();
                    signs.put(k, in.readUTF());
                }
                achievements = in.readInt();
                int nm = in.readInt();
                order = new Mob[nm];
                for (int i = 0; i < nm; i++) {
                    int type = in.readInt();
                    double x = in.readDouble(), y = in.readDouble(), z = in.readDouble();
                    float hp = in.readFloat();
                    int owner = in.readInt();
                    boolean sit = in.readBoolean();
                    boolean tame = type == Mob.DOG, saddle = false, chest = false;
                    int col = 0;
                    Inventory chestInv = null;
                    if (ver >= 3) {
                        tame = in.readBoolean();
                        saddle = in.readBoolean();
                        col = in.readInt();
                        chest = in.readBoolean();
                        if (chest) {
                            chestInv = new Inventory(27, 27);
                            chestInv.read(in);
                        }
                    }
                    if (type != Mob.DOG && type != Mob.BOAT && type != Mob.CAT && type != Mob.HORSE && type != Mob.LLAMA
                            && type != Mob.BALLOON && type != Mob.CAR && type != Mob.SUBMARINE && type != Mob.MINECART && type != Mob.DONKEY && type != Mob.CAMEL && type != Mob.PARROT
                            && ((col & 0x600) == 0 || type < 0 || type > Mob.LAST_40)) continue;
                    Mob m = new Mob(type, x, y + 0.05, z);
                    m.tamed = tame;
                    m.saddled = saddle;
                    m.color = col & 0xFF;
                    m.fetch = (col & 0x100) != 0;
                    if ((col & 0x200) != 0) retie(m);
                    m.owner = owner;
                    m.sitting = sit;
                    if (chestInv != null) {
                        m.box = new Container(Blocks.CHEST, 0, -1, 0);
                        m.box.inv.copyFrom(chestInv);
                    }
                    m.health = Math.max(1, hp);
                    if (type == Mob.DOG) {
                        m.tamed = true;
                        m.owner = owner;
                        m.sitting = sit;
                    }
                    order[i] = m;
                    mobs.add(m);
                }
            }
            if (ver >= 4) {
                int nm = in.readInt();
                for (int i = 0; i < nm; i++) mechs.add(in.readLong());
                int dv = in.readInt();
                difficulty = Math.max(0, Math.min(2, dv & 3));
                pvp = (dv & 16) == 0;
                help[0] = (dv >> 8 & 3) % 3;
                help[1] = (dv >> 10 & 3) % 3;
                int nq = in.readInt();
                for (int i = 0; i < nq; i++) questsDone.add(in.readLong());
            }
            if (ver >= 5)
                for (Mob m : order) {
                    String name = in.readUTF();
                    int o = in.readInt();
                    float happy = in.readFloat();
                    int love = ver >= 6 ? in.readInt() : 0;
                    if (m == null) continue;
                    m.love = love;
                    m.name = name;
                    m.outfit = (o & 0xFF) % OUTFIT.length;
                    m.collar = (o >> 8 & 0xFF) % 9;
                    m.petted = (o & 0x10000) != 0;
                    m.bathed = (o & 0x20000) != 0;
                    m.happy = happy;
                }
        } catch (IOException e) {
            damaged = true; // segue com o que conseguiu ler
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    public static boolean exists(File dir) { return new File(dir, "mundo.dat").exists(); }

    private static void deleteRec(File f) {
        File[] list = f.listFiles();
        if (list != null) for (File c : list) deleteRec(c);
        f.delete();
    }
}
