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
    public static final int UI_NONE = 0, UI_TABLE = 1, UI_CHEST = 2, UI_FURNACE = 3;
    public static final long PARKOUR_SEED = 20261215L;

    public final int mode;
    public final boolean creative, parkour;
    public final World world;
    public Entity p;
    public Inventory inv;
    public final ArrayList<Mob> mobs = new ArrayList<Mob>();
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
    }
    public final HashMap<Long, Container> containers = new HashMap<Long, Container>();
    private final HashSet<Long> crops = new HashSet<Long>();
    private final File dir;
    private final Random rnd = new Random();
    public final long seed;

    public float pitch;
    public boolean flying;
    /** Camera atras do personagem (por jogador). */
    public boolean thirdPerson;
    public int selected;
    public double time = 60; // comeca de manha
    /** Clima: tempo ate a proxima troca, chovendo agora e intensidade visual (0..1). */
    public float weatherTime = 700, rainLevel;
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
    public float hitCd, swingT = 1;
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
        float hitCd, swingT = 1;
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

    public boolean playerDead(int i) {
        return i == cur ? dead : ps[i].dead;
    }

    private boolean playerSleeping(int i) {
        return i == cur ? sleeping : ps[i].sleeping;
    }

    /** Jogador vivo mais perto do ponto (para criaturas e itens). */
    private int nearestPlayer(double x, double y, double z) {
        int best = 0;
        double bd = Double.MAX_VALUE;
        boolean anyAlive = false;
        for (int i = 0; i < players; i++) if (!playerDead(i)) anyAlive = true;
        for (int i = 0; i < players; i++) {
            if (anyAlive && playerDead(i)) continue;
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
        bind(1);
        closeUi();
        bind(0);
        players = 1;
        say("Jogador 2 saiu");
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
            }
        }
        if (!loaded) {
            String fixed = System.getProperty("terra.seed"); // so nos testes automatizados
            s = parkour ? PARKOUR_SEED : (fixed != null ? Long.parseLong(fixed) : new Random().nextLong() & 0xFFFFFFFFFFFFL);
        }
        seed = s;
        world = new World(seed, parkour ? null : dir, parkour);
        if (loaded) {
            try {
                load(f);
                loadEntities();
            } catch (IOException e) {
                loaded = false;
            }
        }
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
        float t = (float) (time % DAY_LENGTH) / DAY_LENGTH; // 0..1
        // dia: 0.0..0.62, por do sol 0.62..0.68, noite 0.68..0.94, amanhecer 0.94..1
        if (t < 0.62f) return 1f;
        if (t < 0.68f) return 1f - (t - 0.62f) / 0.06f * 0.75f;
        if (t < 0.94f) return 0.25f;
        return 0.25f + (t - 0.94f) / 0.06f * 0.75f;
    }

    public boolean isNight() { return daylight() < 0.5f; }

    public boolean headInWater() {
        return world.get((int) Math.floor(p.x), (int) Math.floor(eyeY()), (int) Math.floor(p.z)) == Blocks.WATER;
    }

    public void say(String m) {
        message = m;
        messageTime = 2.5f;
    }

    public void selectSlot(int s) {
        selected = ((s % 9) + 9) % 9;
        selectedNameTime = 2f;
    }

    public int armor() { return inv.armorPoints(); }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 32) | ((long) (z & 0x3FFFFFF) << 6) | (y & 63);
    }

    // ---------------------------------------------------------------- atualizacao
    private final Controls[] oneCtl = new Controls[1];

    public void update(float dt, Controls c) {
        oneCtl[0] = c;
        update(dt, oneCtl);
    }

    /** Um quadro do jogo: cada jogador com seus controles, depois o mundo. */
    public void update(float dt, Controls[] cs) {
        if (dt > 0.1f) dt = 0.1f;
        if (!parkour) time += dt;
        weatherTick(dt);
        tickContainers(dt);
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
        updateParticles(dt);
        bind(0);

        saveTimer += dt;
        if (saveTimer > 120) {
            saveTimer = 0;
            save();
        }
    }

    private void playerTick(float dt, Controls c) {
        if (messageTime > 0) messageTime -= dt;
        if (selectedNameTime > 0) selectedNameTime -= dt;
        if (hurtFlash > 0) hurtFlash -= dt;
        if (invuln > 0) invuln -= dt;
        if (dead) return;
        if (sleeping) {
            sleepTick(dt);
            return;
        }
        if (sleepFade > 0) sleepFade = Math.max(0, sleepFade - dt * 1.5f);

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

        updateTarget();
        if (parkour) {
            parkourTick(dt, c);
            c.secondaryPresses = 0;
        } else {
            actions(dt, c);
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
        if (c.moveF < 0.4f || p.inWater || hungry || flying) p.sprinting = false;
        // agachar: Bola no chao (fora de escada e agua)
        p.sneaking = c.down && p.onGround && !p.onLadder && !p.inWater && !flying;
        if (p.sneaking) p.sprinting = false;
        double speed = p.inWater ? 2.2 : (parkour ? 4.8 : 4.3);
        if (p.sprinting) speed *= 1.3;
        if (p.sneaking) speed *= 0.3;
        p.vx = mx * speed + kx;
        p.vz = mz * speed + kz;
        kx *= Math.max(0, 1 - dt * 6);
        kz *= Math.max(0, 1 - dt * 6);
        if (p.onLadder) {
            if (jump || (c.moveF > 0.3 && p.hitH)) p.vy = 3.2;
            else if (c.down) p.vy = -3.2;
            else p.vy = Math.max(p.vy - 26 * dt, -1.6);
            fallStartY = p.y;
        } else if (p.inWater) {
            p.vy -= 6 * dt;
            boolean submerged = world.get((int) Math.floor(p.x), (int) Math.floor(p.y + 1.2), (int) Math.floor(p.z)) == Blocks.WATER;
            if (jump || submerged) p.vy += (jump ? 16 : 10) * dt;
            if (p.vy < -2.5) p.vy = -2.5;
            if (p.vy > 3.5) p.vy = 3.5;
        } else {
            p.vy -= 26 * dt;
            if (p.vy < -40) p.vy = -40;
            if (jump && p.onGround) {
                p.vy = 8.2;
                sfx(Audio.JUMP);
            }
        }
        double oldX = p.x, oldZ = p.z;
        boolean wasGround = p.onGround;
        double dmx = p.vx * dt, dmz = p.vz * dt;
        if (p.sneaking && p.vy <= 0) {
            // agachado nao cai da beirada: corta o eixo que tiraria o chao de baixo dos pes
            if (!supported(p.x + dmx, p.z)) dmx = 0;
            if (!supported(p.x + dmx, p.z + dmz)) dmz = 0;
        }
        p.move(world, dmx, p.vy * dt, dmz);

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
            }
        }
        if (p.inWater && !wasInWater && p.vy < -2) sfx(Audio.SPLASH);
        if (p.inWater && len > 0.1) {
            swimTimer += dt;
            if (swimTimer > 1.1f) {
                swimTimer = 0;
                sfx(Audio.SWIM);
            }
        }
        wasInWater = p.inWater;

        // dano de queda
        if (p.inWater || p.onLadder) fallStartY = p.y;
        if (!p.onGround && wasOnGround) fallStartY = p.y;
        if (p.y > fallStartY && !p.onGround) fallStartY = p.y;
        if (p.onGround && !wasOnGround) {
            double fall = fallStartY - p.y;
            if (fall > 1.5) sfx(Audio.LAND);
            if (fall > 3.5 && !creative && !parkour) damage((float) Math.floor(fall - 3));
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
        double reach = creative ? 7 : 5;
        hasHit = world.raycast(ox, oy, oz, dx, dy, dz, reach, hit);
        targetMob = null;
        double best = hasHit ? hit.dist : reach;
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            double t = m.rayHit(ox, oy, oz, dx, dy, dz, reach);
            if (t >= 0 && t < best) {
                best = t;
                targetMob = m;
            }
        }
        if (targetMob != null) hasHit = false;
    }

    /** O botao "usar" faz algo util no alvo/item atual? (o controle remoto usa isso para decidir). */
    public boolean canUse() {
        int held = selectedItem();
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
            if (targetMob != null) {
                if (attackCd <= 0) {
                    meleeHit(targetMob, held);
                    attackCd = 0.45f;
                    swingT = 0;
                    if (!creative && Items.maxDurability(held) > 0)
                        wearHeld(Items.toolType(held) == Blocks.TOOL_SWORD ? 1 : 2);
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
                if (need < 0) {
                    breakProgress = 0;
                    hitsDone = 0;
                } else if (pressed ? hitCd <= 0.12f : hitCd <= 0) {
                    // um golpe: cada aperto, ou ~3 por segundo segurando
                    hitCd = HIT_INTERVAL;
                    swingT = 0;
                    hitsDone++;
                    if (hitsDone >= need) {
                        breakBlock(!creative);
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
            useItem(selectedItem());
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
        if (hard < 0) return creative ? 3 : -1;
        if (hard == 0) return 1;
        float t = creative ? hard * 1.5f / toolSpeed(b, held) : breakTime(b, held);
        return Math.max(1, Math.min(12, Math.round(t * 5)));
    }

    private float toolSpeed(int b, int held) {
        int tt = Items.toolType(held), tier = Items.toolTier(held);
        float speed = 1;
        if (Blocks.TOOL[b] != Blocks.TOOL_NONE && tt == Blocks.TOOL[b]) {
            float[] sp = {1, 2.5f, 4.5f, 7f, 10f};
            speed = sp[tier];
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
            speed = sp[tier];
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
            case Blocks.ICE: return 0;
            case Blocks.DEAD_BUSH: return rnd.nextFloat() < 0.5f ? Items.STICK : 0;
            case Blocks.FARMLAND: return Blocks.DIRT;
            case Blocks.STONE: return Blocks.COBBLE;
            case Blocks.COAL_ORE: return Items.COAL;
            case Blocks.DIAMOND_ORE: return Items.DIAMOND;
            case Blocks.LEAVES: return rnd.nextFloat() < 0.06f ? Items.APPLE : 0;
            case Blocks.GLASS: return 0;
            case Blocks.WATER: return 0;
            case Blocks.BEDROCK: return 0;
            case Blocks.GRAVEL: return rnd.nextFloat() < 0.12f ? Items.FLINT : Blocks.GRAVEL;
            case Blocks.TALL_GRASS: return rnd.nextFloat() < 0.25f ? Items.SEEDS : 0;
            case Blocks.WHEAT: return 0; // tratado a parte
            case Blocks.CHECKPOINT: return 0;
            case Blocks.GOAL: return 0;
        }
        return b;
    }

    private void spawnDrop(int item, int count, int wear, double x, double y, double z) {
        if (item == 0 || count <= 0) return;
        Drop d = new Drop(item, count, wear, x, y, z);
        d.vx = (rnd.nextFloat() - 0.5f) * 2;
        d.vz = (rnd.nextFloat() - 0.5f) * 2;
        d.vy = 3;
        d.pickupDelay = 0.4f;
        drops.add(d);
        if (drops.size() > 160) drops.remove(0);
    }

    private void blockDrops(int b, int meta, int x, int y, int z) {
        double cx = x + 0.5, cy = y + 0.3, cz = z + 0.5;
        if (b == Blocks.WHEAT) {
            if ((meta & 7) >= 7) {
                spawnDrop(Items.WHEAT_ITEM, 1, 0, cx, cy, cz);
                spawnDrop(Items.SEEDS, 1 + rnd.nextInt(2), 0, cx, cy, cz);
            } else spawnDrop(Items.SEEDS, 1, 0, cx, cy, cz);
            return;
        }
        spawnDrop(dropOf(b, meta), 1, 0, cx, cy, cz);
    }

    /** Remove o bloco do mundo (com efeitos: conteudo, apoio, gravidade, agua). */
    private void removeBlock(int x, int y, int z, boolean drops) {
        int b = world.get(x, y, z), meta = world.meta(x, y, z);
        world.set(x, y, z, Blocks.AIR);
        if (drops) blockDrops(b, meta, x, y, z);
        // conteudo de bau / fornalha
        Container ct = containers.remove(key(x, y, z));
        if (ct != null) {
            for (int i = 0; i < ct.inv.size(); i++)
                if (ct.inv.id[i] != 0 && drops) spawnDrop(ct.inv.id[i], ct.inv.count[i], ct.inv.dmg[i], x + 0.5, y + 0.5, z + 0.5);
            if (openContainer == ct) closeUi();
        }
        if (b == Blocks.WHEAT) crops.remove(key(x, y, z));
        // porta: remove a outra metade
        if (b == Blocks.DOOR) {
            int oy = (meta & 8) != 0 ? y - 1 : y + 1;
            if (world.get(x, oy, z) == Blocks.DOOR) world.set(x, oy, z, Blocks.AIR);
        }
        // agua vizinha (acima ou ao lado) ocupa o buraco
        if (world.get(x, y + 1, z) == Blocks.WATER || world.get(x + 1, y, z) == Blocks.WATER
                || world.get(x - 1, y, z) == Blocks.WATER || world.get(x, y, z + 1) == Blocks.WATER
                || world.get(x, y, z - 1) == Blocks.WATER)
            world.set(x, y, z, Blocks.WATER);
        neighborsChanged(x, y, z, drops);
    }

    /** Depois de remover um bloco: o que dependia dele cai ou se solta. */
    private void neighborsChanged(int x, int y, int z, boolean drops) {
        int above = world.get(x, y + 1, z);
        if (Blocks.needsSupport(above) && !(above == Blocks.DOOR && (world.meta(x, y + 1, z) & 8) != 0))
            removeBlock(x, y + 1, z, drops);
        else if (Blocks.falls(above)) settle(x, y + 1, z);
        else if (above == Blocks.FARMLAND) { /* nada */ }
        // escadas de mao presas na parede que sumiu
        int[][] side = {{0, 0, 1, 0}, {0, 0, -1, 2}, {1, 0, 0, 1}, {-1, 0, 0, 3}};
        for (int i = 0; i < 4; i++) {
            int nx = x + side[i][0], nz = z + side[i][2];
            if (world.get(nx, y, nz) == Blocks.LADDER && (world.meta(nx, y, nz) & 3) == side[i][3]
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

    private void breakBlock(boolean survival) {
        int b = hit.block;
        if (survival && Blocks.HARD[b] < 0) return;
        if (!creative && b == Blocks.BEDROCK) return;
        int held = selectedItem();
        boolean harvest = survival && !creative && canHarvest(b, held);
        if (survival && !creative && !harvest && Blocks.MIN_TIER[b] > 0) {
            int need = Blocks.MIN_TIER[b];
            say(need >= 3 ? "Precisa de picareta de ferro" : (need >= 2 ? "Precisa de picareta de pedra" : "Precisa de picareta"));
        }
        sfx(Audio.breakFor(b));
        burst(b, hit.x, hit.y, hit.z);
        removeBlock(hit.x, hit.y, hit.z, harvest);
        if (harvest) {
            if (b == Blocks.COAL_ORE) addXp(1);
            else if (b == Blocks.IRON_ORE) addXp(2);
            else if (b == Blocks.GOLD_ORE) addXp(3);
            else if (b == Blocks.DIAMOND_ORE) addXp(7);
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

    private void updateParticles(float dt) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle q = particles.get(i);
            q.life -= dt;
            if (q.life <= 0) {
                particles.remove(i);
                continue;
            }
            if (q.smoke) {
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

    private void wearHeld(int amount) {
        int id = inv.id[selected];
        if (inv.wear(selected, amount)) {
            sfx(Audio.TOOL_BREAK);
            say(Items.name(id) + " quebrou!");
        }
    }

    // ---------------------------------------------------------------- usar / colocar
    private void useItem(int held) {
        if (dead) return;
        if (held == Items.FISHING_ROD) {
            useRod();
            return;
        }
        if (targetMob != null && feedAnimal(targetMob, held)) return;
        // interagir com o bloco mirado tem prioridade
        if (hasHit && Blocks.usable(hit.block) && interact()) return;

        int foodV = Items.food(held);
        if (foodV > 0) {
            if (creative) return;
            if (this.food >= 20 && held != Items.GOLDEN_APPLE) {
                say("Você está sem fome");
                return;
            }
            this.food = Math.min(20, this.food + foodV);
            if (held == Items.GOLDEN_APPLE) p.health = Math.min(p.maxHealth, p.health + 8);
            inv.takeOne(selected);
            sfx(Audio.EAT);
            say("Nham!");
            return;
        }
        if (held == Items.BOW) {
            shoot();
            return;
        }
        if (Items.isArmor(held)) {
            int slot = Inventory.ARMOR0 + Items.armorPiece(held);
            inv.swap(selected, slot);
            sfx(Audio.PLACE);
            say(Items.name(held) + " equipado");
            return;
        }
        if (!hasHit) return;
        if (held == Items.HOE) {
            if ((Blocks.grassy(hit.block) || hit.block == Blocks.DIRT) && Blocks.replaceable(world.get(hit.x, hit.y + 1, hit.z))
                    && world.get(hit.x, hit.y + 1, hit.z) != Blocks.WATER) {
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
                sfx(Audio.STEP_SOFT);
                if (!creative) inv.takeOne(selected);
            } else say("Plante em terra arada (use a enxada)");
            return;
        }
        if (!Items.placeable(held)) return;
        place(held);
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
                if (below != Blocks.GRASS && below != Blocks.DIRT && below != Blocks.FARMLAND) return;
                break;
            case Blocks.S_LADDER: {
                if (hit.ny != 0) {
                    say("Coloque a escada numa parede");
                    return;
                }
                meta = hit.nz > 0 ? 0 : (hit.nx > 0 ? 1 : (hit.nz < 0 ? 2 : 3));
                break;
            }
            case Blocks.S_DOOR: {
                if (!Blocks.SOLID[below] || y + 1 >= Chunk.H || !Blocks.replaceable(world.get(x, y + 1, z)) || blocked(x, y + 1, z)) {
                    say("Sem espaço para a porta");
                    return;
                }
                world.set(x, y, z, Blocks.DOOR, f);
                world.set(x, y + 1, z, Blocks.DOOR, f | 8);
                sfx(Audio.DOOR);
                if (!creative) inv.takeOne(selected);
                return;
            }
            case Blocks.S_BED:
                if (!Blocks.SOLID[below]) return;
                break;
            case Blocks.S_STAIRS:
                meta = f;
                break;
            default:
                if (Blocks.FRONT[held] >= 0) meta = f;
        }
        world.set(x, y, z, held, meta);
        if (held == Blocks.FURNACE || held == Blocks.CHEST) containers.put(key(x, y, z), new Container(held, x, y, z));
        if (Blocks.falls(held)) settle(x, y, z);
        sfx(Audio.placeFor(held));
        if (!creative) inv.takeOne(selected);
    }

    private boolean interact() {
        int b = hit.block;
        switch (b) {
            case Blocks.DOOR: {
                int meta = hit.meta;
                int x = hit.x, y = hit.y, z = hit.z;
                int oy = (meta & 8) != 0 ? y - 1 : y + 1;
                world.setMeta(x, y, z, meta ^ 4);
                if (world.get(x, oy, z) == Blocks.DOOR) world.setMeta(x, oy, z, world.meta(x, oy, z) ^ 4);
                sfx(Audio.DOOR);
                return true;
            }
            case Blocks.TABLE:
                if (creative) return false;
                openUi = UI_TABLE;
                nearTable = true;
                sfx(Audio.CLICK);
                return true;
            case Blocks.CHEST:
            case Blocks.FURNACE: {
                Container ct = containerAt(hit.x, hit.y, hit.z, b);
                int cm = world.meta(hit.x, hit.y, hit.z);
                if (b == Blocks.CHEST && (cm & WorldGen.LOOT_META) != 0) {
                    world.setMeta(hit.x, hit.y, hit.z, cm & ~WorldGen.LOOT_META);
                    fillLoot(ct);
                    say("Tesouro da ruína!");
                }
                openContainer = ct;
                openUi = b == Blocks.CHEST ? UI_CHEST : UI_FURNACE;
                sfx(b == Blocks.CHEST ? Audio.CHEST : Audio.CLICK);
                return true;
            }
            case Blocks.BED:
                trySleep(hit.x, hit.y, hit.z);
                return true;
        }
        return false;
    }

    /** Conteudo sorteado do bau de ruina. */
    private void fillLoot(Container ct) {
        int[][] table = {
                {Items.IRON_BAR, 1, 4}, {Items.GOLD_BAR, 1, 3}, {Items.BREAD, 1, 3}, {Items.APPLE, 1, 3},
                {Items.ARROW, 4, 12}, {Items.COAL, 2, 8}, {Items.SEEDS, 2, 6}, {Items.LEATHER, 1, 3},
                {Items.FEATHER, 1, 4}, {Blocks.TORCH, 2, 8}, {Items.FISHING_ROD, 1, 1}, {Items.BOW, 1, 1},
                {Items.tool(2, 3), 1, 1}, {Items.armor(1, 0), 1, 1}, {Items.DIAMOND, 1, 2}, {Items.GOLDEN_APPLE, 1, 1}};
        int n = 3 + rnd.nextInt(4);
        for (int i = 0; i < n; i++) {
            int[] e = table[rnd.nextInt(rnd.nextFloat() < 0.8f ? 12 : table.length)];
            ct.inv.add(e[0], e[1] + rnd.nextInt(e[2] - e[1] + 1));
        }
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
        for (int i = 0; i < players; i++) {
            bind(i);
            if (messageTime > 0) messageTime -= dt;
        }
        bind(0);
    }

    private void tickContainers(float dt) {
        if (containers.isEmpty()) return;
        Iterator<Container> it = containers.values().iterator();
        while (it.hasNext()) {
            Container ct = it.next();
            if (ct.type != Blocks.FURNACE) continue;
            if (!world.loaded(ct.x, ct.z)) continue;
            if (world.get(ct.x, ct.y, ct.z) != Blocks.FURNACE) {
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
    private void shoot() {
        if (bowCd > 0) return;
        if (!creative && inv.total(Items.ARROW) <= 0) {
            say("Sem flechas");
            return;
        }
        bowCd = 0.5f;
        double sp = 32;
        Arrow a = new Arrow(p.x, eyeY() - 0.1, p.z, lookX() * sp, lookY() * sp, lookZ() * sp);
        arrows.add(a);
        if (arrows.size() > 64) arrows.remove(0);
        sfx(Audio.BOW);
        if (!creative) {
            inv.remove(Items.ARROW, 1);
            wearHeld(1);
        }
    }

    private void updateArrows(float dt) {
        for (int i = arrows.size() - 1; i >= 0; i--) {
            Arrow a = arrows.get(i);
            a.age += dt;
            if (a.stuck) {
                if (a.age > 20) arrows.remove(i);
                continue;
            }
            if (a.age > 8) {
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
                            kx = a.vx / (sp + 1e-6) * 4;
                            kz = a.vz / (sp + 1e-6) * 4;
                            bind(was);
                            sfx(Audio.ARROW_HIT);
                            arrows.remove(i);
                            done = true;
                        }
                    }
                }
                for (int m = 0; m < mobs.size() && !a.hostile; m++) {
                    Mob mob = mobs.get(m);
                    double hw = mob.w / 2 + 0.1;
                    if (a.x > mob.x - hw && a.x < mob.x + hw && a.z > mob.z - hw && a.z < mob.z + hw
                            && a.y > mob.y && a.y < mob.y + mob.h + 0.1) {
                        attack(mob, Math.max(2, (float) (sp / 32 * 6)), 0.6f);
                        sfx(Audio.ARROW_HIT);
                        arrows.remove(i);
                        done = true;
                        break;
                    }
                }
                if (done) break;
                int b = world.get(ax, ay, az);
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
    private void updateDrops(float dt) {
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            if (players > 1) bind(nearestPlayer(d.x, d.y, d.z));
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
            if (!dead && d.pickupDelay <= 0 && dist < 3.2) {
                if (dist < 0.9) {
                    int left = creative ? 0 : inv.add(d.item, d.count, d.wear);
                    if (left < d.count) {
                        sfx(Audio.PICKUP);
                        if (left == 0) {
                            drops.remove(i);
                            continue;
                        }
                        d.count = left;
                    }
                } else {
                    d.vx = dx / dist * 6;
                    d.vy = dy / dist * 6;
                    d.vz = dz / dist * 6;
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
            if (world.get(x, y, z) != Blocks.WHEAT) {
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
                world.setMeta((int) g[0], (int) g[1], (int) g[2], (int) g[3]);
            }
    }

    /** Acelera o crescimento (testes). */
    public void growAllCrops() {
        for (Long k : crops) {
            long kk = k;
            int x = (int) (kk >> 32), z = (int) ((kk >> 6) & 0x3FFFFFF), y = (int) (kk & 63);
            if ((x & 0x2000000) != 0) x |= ~0x3FFFFFF;
            if ((z & 0x2000000) != 0) z |= ~0x3FFFFFF;
            if (world.get(x, y, z) == Blocks.WHEAT) world.setMeta(x, y, z, 7);
        }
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

    /** Mira uma criatura (testes). */
    public void forceMobTarget(Mob m) {
        targetMob = m;
        hasHit = false;
    }

    public void breakNow() { breakBlock(true); }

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
        float dmg = Items.damage(held), knock = 1;
        boolean crit = !p.onGround && p.vy < -1 && !p.inWater && !p.onLadder;
        if (crit) {
            dmg *= 1.5f;
            sparks(m.x, m.y + m.h * 0.6, m.z, m.w, Tex.C_YELLOW);
        }
        if (p.sprinting) {
            knock = 1.7f;
            p.sprinting = false;
        }
        attack(m, dmg, knock);
    }

    private void sparks(double x, double y, double z, float spread, int tile) {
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
                float r = rnd.nextFloat();
                int item = r < 0.8f ? Items.FISH_RAW : r < 0.9f ? Items.LEATHER : r < 0.97f ? Items.FEATHER : Items.GOLD_BAR;
                if (inv.add(item, 1) > 0) spawnDrop(item, 1, 0, p.x, p.y + 1, p.z);
                say("Pegou: " + Items.name(item));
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
            if (b == Blocks.WATER) {
                int sy = by;
                while (world.get(bx, sy + 1, bz) == Blocks.WATER && sy < Chunk.H - 2) sy++;
                p.fishing = true;
                p.bobX = bx + 0.5;
                p.bobY = sy + 0.85;
                p.bobZ = bz + 0.5;
                p.fishWait = 4 + rnd.nextFloat() * 10;
                p.fishBite = 0;
                sfx(Audio.SPLASH);
                say("Espere o peixe morder...");
                return;
            }
            if (Blocks.SOLID[b]) break;
        }
        say("Mire na água");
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
        boolean food = (m.type == Mob.CAPY && held == Items.WHEAT_ITEM) || (m.type == Mob.CHICKEN && held == Items.SEEDS);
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
        if (!creative) inv.takeOne(selected);
        hearts(m);
        sfx(m.type == Mob.CAPY ? Audio.CAPY : Audio.CHICKEN);
        return true;
    }

    private void hearts(Mob m) {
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
    private void weatherTick(float dt) {
        if (parkour) {
            raining = false;
            rainLevel = 0;
            return;
        }
        weatherTime -= dt;
        if (weatherTime <= 0) {
            raining = !raining;
            weatherTime = raining ? 120 + rnd.nextFloat() * 180 : 500 + rnd.nextFloat() * 900;
        }
        float want = raining ? 1 : 0;
        rainLevel += (want - rainLevel) * Math.min(1, dt * 0.25f);
        if (Math.abs(rainLevel - want) < 0.002f) rainLevel = want;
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
                        if (b == Blocks.AIR || b == Blocks.WATER || b == Blocks.CHEST || b == Blocks.FURNACE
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

    private void attack(Mob m, float dmg, float knock) {
        m.health -= dmg;
        m.hurtTime = 0.3f;
        sfx(Audio.HIT);
        double dx = m.x - p.x, dz = m.z - p.z, l = Math.sqrt(dx * dx + dz * dz) + 1e-6;
        m.vx = dx / l * 5 * knock;
        m.vz = dz / l * 5 * knock;
        m.vy = 4 * knock;
        if (m.type == Mob.CAPY) {
            m.fleeTime = 4;
            sfx(Audio.CAPY);
        }
    }

    public void damage(float d) {
        if (creative || parkour || dead || invuln > 0 || d <= 0) return;
        p.health -= d;
        sfx(Audio.HURT);
        invuln = 0.5f;
        hurtFlash = 0.35f;
        if (p.health <= 0) {
            p.health = 0;
            dead = true;
            closeUi();
        }
    }

    /** Dano de golpe de criatura: reduzido pela armadura. */
    private void mobDamage(float d) {
        float red = Math.min(0.8f, armor() * 0.04f);
        damage(d * (1 - red));
    }

    private void survival(float dt) {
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
            if (food > 0) food--;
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
        p.health = 20;
        food = 20;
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
    }

    private void teleportSpawn() {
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
            if (players > 1) bind(nearestPlayer(m.x, m.y, m.z));
            double dx = p.x - m.x, dz = p.z - m.z, dy = p.y - m.y;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (!world.loaded((int) Math.floor(m.x), (int) Math.floor(m.z)) || dist > 80
                    || (m.hostile() && creative)) {
                mobs.remove(i);
                continue;
            }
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
                if (dist < 16) {
                    switch (m.type) {
                        case Mob.CAPY: sfx(Audio.CAPY); break;
                        case Mob.CHICKEN: sfx(Audio.CHICKEN); break;
                        case Mob.ARCHER: sfx(Audio.ARCHER); break;
                        default: sfx(Audio.SHADOW);
                    }
                }
            }
            float speed, moveSign = 1;
            m.aiTimer -= dt;
            boolean chasing = false;
            boolean canChase = m.hostile() && !creative && !dead && dist < 22 && Math.abs(dy) < 12;
            if (canChase && m.type == Mob.SHADOW) {
                chasing = true;
                m.yaw = (float) Math.atan2(dx, dz) + (float) Math.PI;
                m.walking = dist > 0.9;
                speed = 3.1f;
                if (dist < 1.3 && Math.abs(dy) < 1.7 && m.attackCd <= 0) {
                    mobDamage(3);
                    m.attackCd = 1.1f;
                    kx = dx / (dist + 1e-6) * 6;
                    kz = dz / (dist + 1e-6) * 6;
                    if (p.onGround) p.vy = 5;
                }
            } else if (canChase && m.type == Mob.ARCHER) {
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
                    speed = 2.5f;
                }
                if (m.fuse >= Mob.FUSE) {
                    explode(m.x, m.y + 0.8, m.z, 2.6f);
                    mobs.remove(i);
                    continue;
                }
            } else if (m.fleeTime > 0) {
                m.fleeTime -= dt;
                m.yaw = (float) Math.atan2(-dx, -dz) + (float) Math.PI;
                m.walking = true;
                speed = m.type == Mob.CHICKEN ? 3.4f : 4.2f;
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
                    m.walking = rnd.nextFloat() < 0.55f;
                    m.yaw = rnd.nextFloat() * (float) Math.PI * 2;
                }
                speed = m.type == Mob.CAPY ? 1.3f : m.type == Mob.CHICKEN ? 1.1f : 1.6f;
            }
            // sombras e arqueiros se desfazem na luz do dia; o estourao nao
            if ((m.type == Mob.SHADOW || m.type == Mob.ARCHER) && day > 0.7f && skyExposed(m)) {
                m.health -= dt * 3;
                m.hurtTime = 0.1f;
            }
            // galinha bota penas de vez em quando
            if (m.type == Mob.CHICKEN && !m.baby) {
                m.eggTimer -= dt;
                if (m.eggTimer <= 0) {
                    m.eggTimer = 120 + rnd.nextFloat() * 120;
                    spawnDrop(Items.FEATHER, 1, 0, m.x, m.y + 0.3, m.z);
                }
            }
            double wx = m.walking ? -Math.sin(m.yaw) * speed * moveSign : 0, wz = m.walking ? -Math.cos(m.yaw) * speed * moveSign : 0;
            // knockback decai para a caminhada
            m.vx += (wx - m.vx) * Math.min(1, dt * 8);
            m.vz += (wz - m.vz) * Math.min(1, dt * 8);
            if (m.inWater) {
                m.vy += 12 * dt;
                if (m.vy > 2.5) m.vy = 2.5;
            } else {
                m.vy -= 26 * dt;
                if (m.type == Mob.CHICKEN && m.vy < -2.5) m.vy = -2.5; // galinha plana
            }
            boolean wasGround = m.onGround;
            m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
            if (m.hitH && (wasGround || m.inWater)) m.vy = 8;
            if (m.walking) m.walkAnim += dt * speed * 3;
            if (!chasing && m.hitH && rnd.nextFloat() < 0.02f) m.yaw += Math.PI / 2;

            if (m.health <= 0) {
                if (!creative) {
                    switch (m.type) {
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
                        case Mob.ARCHER:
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
                            addXp(5);
                    }
                }
                mobs.remove(i);
            }
        }

        bind(0);
        spawnTimer += dt;
        if (spawnTimer < 2.5f) return;
        spawnTimer = 0;
        if (players > 1) bind(rnd.nextInt(players));
        int animals = 0, hostiles = 0;
        for (int i = 0; i < mobs.size(); i++) {
            if (mobs.get(i).animal()) animals++;
            else hostiles++;
        }
        if (animals < 7 && day > 0.6f) trySpawn(rnd.nextFloat() < 0.6f ? Mob.CAPY : Mob.CHICKEN);
        if (!creative && hostiles < 6) {
            float r = rnd.nextFloat();
            int type = r < 0.55f ? Mob.SHADOW : r < 0.8f ? Mob.ARCHER : Mob.BOOMER;
            if (day < 0.4f) trySpawn(type);
            else trySpawnCave(type);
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
        arrows.add(a);
        if (arrows.size() > 64) arrows.remove(0);
        sfx(Audio.BOW);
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
        baby.yaw = rnd.nextFloat() * 6.28f;
        mobs.add(baby);
        hearts(baby);
        addXp(3);
    }

    private void trySpawn(int type) {
        double a = rnd.nextDouble() * Math.PI * 2;
        boolean animal = type == Mob.CAPY || type == Mob.CHICKEN;
        double d = animal ? 12 + rnd.nextDouble() * 16 : 14 + rnd.nextDouble() * 12;
        int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
        int top = world.top(x, z);
        if (top < 0) return;
        int b = world.get(x, top, z);
        if (animal && !Blocks.grassy(b)) return;
        if (type == Mob.CAPY && b == Blocks.SNOW_GRASS) return;
        if (!Blocks.SOLID[b] || b == Blocks.LEAVES || b == Blocks.CACTUS) return;
        if (!animal && (world.light(x, top + 1, z) & 15) >= 8) return; // tochas protegem
        Mob m = new Mob(type, x + 0.5, top + 1, z + 0.5);
        if (!m.boxFree(world, m.x, m.y, m.z)) return;
        m.yaw = rnd.nextFloat() * 6.28f;
        if (animal && rnd.nextFloat() < 0.15f) m.makeBaby();
        mobs.add(m);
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
        Mob m = new Mob(type, x + 0.5, y, z + 0.5);
        if (!m.boxFree(world, m.x, m.y, m.z)) return;
        mobs.add(m);
    }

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
        world.saveAll();
        if (dir == null) return;
        File f = new File(dir, "mundo.dat"), tmp = new File(dir, "mundo.dat.tmp");
        try {
            DataOutputStream out = new DataOutputStream(new FileOutputStream(tmp));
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
            } finally {
                out.close();
            }
            replace(tmp, f);
            saveEntities();
        } catch (IOException e) {
            say("Erro ao salvar");
        }
    }

    private void writePlayer(DataOutputStream out) throws IOException {
        out.writeDouble(p.x);
        out.writeDouble(p.y);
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
            out.writeInt(1);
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
        } finally {
            out.close();
        }
        replace(tmp, f);
    }

    private void loadEntities() {
        File f = new File(dir, "entidades.dat");
        if (!f.exists()) return;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new FileInputStream(f));
            in.readInt();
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
        } catch (IOException e) {
            // segue com o que conseguiu ler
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
