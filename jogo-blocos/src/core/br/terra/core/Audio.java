package br.terra.core;

import java.util.Random;

/**
 * Sintetizador simples: musica ambiente gerada na hora (composicao propria, aleatoria a partir de
 * escalas pentatonicas) e efeitos sonoros. Nao usa nenhum arquivo de audio.
 */
public final class Audio {
    public static final int RATE = 22050;
    /** 4.4: notas do piano (0..7) e dos tambores (8..15) de brincar. */
    public static final int NOTE = 200;
    public static final int BREAK = 1, PLACE = 2, HIT = 3, HURT = 4, EAT = 5, CRAFT = 6, PICKUP = 7, CLICK = 8,
            STEP_SOFT = 9, STEP_HARD = 10, STEP_CRUNCH = 11, STEP_WOOD = 12,
            BREAK_HARD = 13, BREAK_WOOD = 14, BREAK_GLASS = 15, SPLASH = 16, LAND = 17, JUMP = 18,
            CAPY = 19, SHADOW = 20, SWIM = 21, DOOR = 22, CHEST = 23, BOW = 24, ARROW_HIT = 25,
            CHECKPOINT = 26, FINISH = 27, TOOL_BREAK = 28, DIG = 29, PLACE_HARD = 30, PLACE_WOOD = 31,
            XP = 32, LEVEL_UP = 33, EXPLODE = 34, CHICKEN = 35, FUSE = 36, ARCHER = 37,
            DOG = 38, SHEEP = 39, ACHIEVE = 40, TRADE = 41, BLOCK = 42, BOSS = 43, ENCHANT = 44,
            COW = 45, PIG = 46, HORSE = 47, CAT = 48, BEE = 49, SPIDER = 50, THUNDER = 51, FIREWORK = 52;
    /** Chuva no local do jogador (ambiente). */
    public volatile boolean raining;

    /** Material sonoro de um bloco: 0 macio, 1 duro, 2 crocante, 3 madeira, 4 vidro. */
    public static int material(int b) {
        switch (b) {
            case Blocks.STONE: case Blocks.COBBLE: case Blocks.COAL_ORE: case Blocks.IRON_ORE: case Blocks.BEDROCK:
            case Blocks.BRICK: case Blocks.STONE_BRICK: case Blocks.GOLD_ORE: case Blocks.DIAMOND_ORE:
            case Blocks.GOLD_BLOCK: case Blocks.DIAMOND_BLOCK: case Blocks.FURNACE: case Blocks.STAIRS_STONE:
            case Blocks.SLAB_STONE: case Blocks.CHECKPOINT: case Blocks.GOAL: return 1;
            case Blocks.SAND: case Blocks.GRAVEL: case Blocks.SNOW: return 2;
            case Blocks.LOG: case Blocks.PLANKS: case Blocks.TABLE: case Blocks.CHEST: case Blocks.CHAIR: case Blocks.DINING: case Blocks.WARDROBE: case Blocks.DOOR:
            case Blocks.LADDER: case Blocks.STAIRS_WOOD: case Blocks.SLAB_WOOD: case Blocks.BED: return 3;
            case Blocks.GLASS: case Blocks.LAMP: return 4;
        }
        return 0;
    }

    public static int stepFor(int b) {
        switch (material(b)) {
            case 1: case 4: return STEP_HARD;
            case 2: return STEP_CRUNCH;
            case 3: return STEP_WOOD;
        }
        return STEP_SOFT;
    }

    public static int breakFor(int b) {
        switch (material(b)) {
            case 1: return BREAK_HARD;
            case 3: return BREAK_WOOD;
            case 4: return BREAK_GLASS;
        }
        return BREAK;
    }

    public static int placeFor(int b) {
        switch (material(b)) {
            case 1: case 4: return PLACE_HARD;
            case 3: return PLACE_WOOD;
        }
        return PLACE;
    }

    public volatile boolean musicOn = true, soundsOn = true;
    /** 4.0: volumes (0..1) e disco da caixa de musica (0 = nenhum) com o volume pela distancia. */
    public volatile float musicVol = 1, sfxVol = 1, discVol;
    public volatile int disc;
    private final boolean[] isDisc = new boolean[MAXV];
    private boolean discVoice;
    private int discNow;
    private double discNext;
    public volatile boolean night;
    public volatile boolean inGame;

    private static final int MAXV = 40;
    private static final int SINE = 0, TRI = 1, SQUARE = 2, NOISE = 3, PIANO = 4, FLUTE = 5, BOX = 6, STR = 7, MAR = 8;
    private final float[] freq = new float[MAXV], phase = new float[MAXV], amp = new float[MAXV], decay = new float[MAXV],
            slide = new float[MAXV], t = new float[MAXV], dur = new float[MAXV], attack = new float[MAXV],
            delay = new float[MAXV], lp = new float[MAXV];
    private final int[] wave = new int[MAXV];
    private final boolean[] on = new boolean[MAXV], isMusic = new boolean[MAXV];
    private final Random rnd = new Random();
    private static final float[] SIN = new float[1024];

    static {
        for (int i = 0; i < 1024; i++) SIN[i] = (float) Math.sin(i * Math.PI * 2 / 1024);
    }

    // sequenciador
    private double clock, nextStep;

    private synchronized int voice(int w, float f, float a, float dec, float sl, float d, float att, float del, boolean music) {
        int best = -1;
        for (int i = 0; i < MAXV; i++)
            if (!on[i]) {
                best = i;
                break;
            }
        if (best < 0) {
            // rouba a voz mais fraca
            float min = Float.MAX_VALUE;
            for (int i = 0; i < MAXV; i++)
                if (amp[i] < min) {
                    min = amp[i];
                    best = i;
                }
        }
        int i = best;
        on[i] = true;
        wave[i] = w;
        freq[i] = f;
        phase[i] = 0;
        amp[i] = a;
        decay[i] = dec;
        slide[i] = sl;
        t[i] = 0;
        dur[i] = d;
        attack[i] = att;
        delay[i] = del;
        lp[i] = 0;
        isMusic[i] = music;
        isDisc[i] = discVoice;
        if (recording && !music && madeN < made.length) made[madeN++] = i;
        return i;
    }

    /** 0..1: quanto eco o lugar tem (cavernas). */
    public volatile float echo;
    /** 3.8: cabeca embaixo d'agua: sons e musica abafados. */
    public volatile boolean muffled;
    private float muffK, muffLp, muffLp2;
    private final float[] hall1 = new float[1693], hall2 = new float[2251];
    private int h1, h2;
    private boolean recording;
    private final int[] made = new int[24];
    private int madeN;

    public void play(int id) {
        if (!soundsOn) return;
        float e = echo;
        if (e <= 0.05f) {
            playRaw(id);
            return;
        }
        synchronized (this) {
            madeN = 0;
            recording = true;
            playRaw(id);
            recording = false;
            // eco: duas repeticoes mais fracas e um pouco mais graves
            int n = madeN;
            for (int r = 1; r <= 2; r++)
                for (int k = 0; k < n; k++) {
                    int s = made[k];
                    voice(wave[s], freq[s] * (r == 1 ? 0.98f : 0.96f), amp[s] * (r == 1 ? 0.3f : 0.13f) * e, decay[s] * 0.85f,
                            slide[s], dur[s] * 1.2f, attack[s], delay[s] + 0.16f * r, false);
                }
        }
    }

    private void jam(int k) {
        if (k < 8) {
            voice(PIANO, midi(60 + new int[]{0, 2, 4, 5, 7, 9, 11, 12}[k]), 0.3f, 1.3f, 0, 2f, 0.004f, 0, false);
            return;
        }
        switch (k - 8) {
            case 0: voice(SINE, 105, 0.6f, 11, -5, 0.3f, 0.002f, 0, false); break;
            case 1: voice(SINE, 150, 0.45f, 8, -2, 0.35f, 0.002f, 0, false); break;
            case 2: voice(NOISE, 0, 0.5f, 18, 0, 0.18f, 0.001f, 0, false); voice(SINE, 220, 0.25f, 20, -2, 0.12f, 0.001f, 0, false); break;
            case 3: voice(SINE, 230, 0.42f, 9, -2, 0.3f, 0.002f, 0, false); break;
            case 4: for (int i = 0; i < 4; i++) voice(SQUARE, 2600 + i * 730, 0.045f, 5, 0, 0.7f, 0.001f, 0, false); voice(NOISE, 0, 0.16f, 6, 0, 0.5f, 0.001f, 0, false); break;
            case 5: voice(NOISE, 0, 0.3f, 50, 0, 0.06f, 0.004f, 0, false); voice(NOISE, 0, 0.2f, 50, 0, 0.06f, 0.004f, 0.06f, false); break;
            case 6: for (int i = 0; i < 3; i++) voice(NOISE, 0, 0.34f, 60, 0, 0.05f + (i == 2 ? 0.08f : 0), 0.001f, i * 0.014f, false); break;
            default: voice(BOX, 1568, 0.3f, 3, 0, 1.2f, 0.001f, 0, false);
        }
    }

    private void playRaw(int id) {
        if (id >= NOTE && id < NOTE + 16) {
            jam(id - NOTE);
            return;
        }
        switch (id) {
            case BREAK:
                voice(NOISE, 0, 0.45f, 22, 0, 0.16f, 0.002f, 0, false);
                voice(SINE, 95, 0.35f, 25, -2, 0.12f, 0.002f, 0, false);
                break;
            case PLACE:
                voice(SINE, 170, 0.5f, 28, -3, 0.12f, 0.002f, 0, false);
                voice(NOISE, 0, 0.15f, 45, 0, 0.05f, 0.001f, 0, false);
                break;
            case HIT:
                voice(SQUARE, 240, 0.22f, 14, -4, 0.16f, 0.002f, 0, false);
                voice(NOISE, 0, 0.2f, 35, 0, 0.08f, 0.001f, 0, false);
                break;
            case HURT:
                voice(TRI, 420, 0.45f, 7, -3, 0.28f, 0.003f, 0, false);
                break;
            case EAT:
                for (int k = 0; k < 3; k++) voice(NOISE, 0, 0.28f, 30, 0, 0.07f, 0.002f, k * 0.13f, false);
                break;
            case CRAFT:
                voice(TRI, 660, 0.22f, 9, 0, 0.18f, 0.003f, 0, false);
                voice(TRI, 990, 0.22f, 9, 0, 0.25f, 0.003f, 0.09f, false);
                break;
            case PICKUP:
                voice(SINE, 880, 0.14f, 18, 3, 0.1f, 0.002f, 0, false);
                break;
            case CLICK:
                voice(SINE, 1300, 0.09f, 60, 0, 0.04f, 0.001f, 0, false);
                break;
            case STEP_SOFT:
                voice(NOISE, 0, 0.12f, 40, 0, 0.07f, 0.004f, 0, false);
                break;
            case STEP_HARD:
                voice(NOISE, 0, 0.10f, 70, 0, 0.05f, 0.001f, 0, false);
                voice(SINE, 210 + rnd.nextInt(40), 0.07f, 60, 0, 0.05f, 0.001f, 0, false);
                break;
            case STEP_CRUNCH:
                for (int k = 0; k < 3; k++) voice(NOISE, 0, 0.08f, 60, 0, 0.04f, 0.001f, k * 0.018f, false);
                break;
            case STEP_WOOD:
                voice(SINE, 150 + rnd.nextInt(30), 0.16f, 35, -2, 0.08f, 0.001f, 0, false);
                break;
            case BREAK_HARD:
                voice(NOISE, 0, 0.4f, 28, 0, 0.14f, 0.001f, 0, false);
                voice(SQUARE, 140, 0.12f, 30, -3, 0.1f, 0.001f, 0, false);
                voice(NOISE, 0, 0.2f, 40, 0, 0.08f, 0.001f, 0.05f, false);
                break;
            case BREAK_WOOD:
                voice(SINE, 120, 0.45f, 22, -2, 0.15f, 0.001f, 0, false);
                voice(NOISE, 0, 0.22f, 30, 0, 0.1f, 0.001f, 0, false);
                break;
            case BREAK_GLASS:
                for (int k = 0; k < 5; k++)
                    voice(SINE, 1800 + rnd.nextInt(1600), 0.07f, 18, 0, 0.25f, 0.001f, k * 0.025f, false);
                voice(NOISE, 0, 0.25f, 25, 0, 0.15f, 0.001f, 0, false);
                break;
            case SPLASH:
                voice(NOISE, 0, 0.35f, 6, 0, 0.45f, 0.01f, 0, false);
                voice(SINE, 300, 0.08f, 8, -2, 0.3f, 0.005f, 0.02f, false);
                break;
            case SWIM:
                voice(NOISE, 0, 0.12f, 10, 0, 0.25f, 0.03f, 0, false);
                break;
            case LAND:
                voice(SINE, 80, 0.4f, 18, -2, 0.15f, 0.001f, 0, false);
                voice(NOISE, 0, 0.15f, 30, 0, 0.08f, 0.001f, 0, false);
                break;
            case JUMP:
                voice(NOISE, 0, 0.06f, 30, 0, 0.06f, 0.002f, 0, false);
                break;
            case CAPY:
                voice(TRI, 520 + rnd.nextInt(120), 0.12f, 12, -1.5f, 0.18f, 0.01f, 0, false);
                voice(TRI, 470 + rnd.nextInt(80), 0.10f, 12, -1.5f, 0.15f, 0.01f, 0.2f, false);
                break;
            case SHADOW:
                voice(SQUARE, 70 + rnd.nextInt(20), 0.12f, 2.5f, -0.6f, 0.9f, 0.15f, 0, false);
                voice(SINE, 104, 0.08f, 3f, -0.5f, 0.8f, 0.2f, 0.05f, false);
                break;
            case PLACE_HARD:
                voice(NOISE, 0, 0.25f, 50, 0, 0.06f, 0.001f, 0, false);
                voice(SINE, 230, 0.25f, 40, -3, 0.08f, 0.001f, 0, false);
                break;
            case PLACE_WOOD:
                voice(SINE, 140, 0.45f, 30, -2, 0.1f, 0.001f, 0, false);
                voice(NOISE, 0, 0.1f, 50, 0, 0.05f, 0.001f, 0, false);
                break;
            case DOOR:
                voice(SINE, 110, 0.4f, 16, -1.5f, 0.18f, 0.002f, 0, false);
                voice(TRI, 330, 0.08f, 10, -2, 0.2f, 0.02f, 0, false);
                voice(NOISE, 0, 0.12f, 30, 0, 0.08f, 0.001f, 0.12f, false);
                break;
            case CHEST:
                voice(TRI, 180, 0.2f, 9, 1.5f, 0.3f, 0.02f, 0, false);
                voice(SINE, 90, 0.3f, 14, 0, 0.18f, 0.002f, 0.2f, false);
                break;
            case BOW:
                voice(TRI, 600, 0.18f, 12, -4, 0.18f, 0.002f, 0, false);
                voice(NOISE, 0, 0.1f, 20, 0, 0.12f, 0.002f, 0, false);
                break;
            case ARROW_HIT:
                voice(SINE, 300, 0.22f, 40, -3, 0.07f, 0.001f, 0, false);
                voice(NOISE, 0, 0.12f, 50, 0, 0.05f, 0.001f, 0, false);
                break;
            case CHECKPOINT:
                voice(TRI, 784, 0.2f, 6, 0, 0.25f, 0.003f, 0, false);
                voice(TRI, 1046, 0.2f, 6, 0, 0.25f, 0.003f, 0.08f, false);
                voice(TRI, 1318, 0.2f, 5, 0, 0.35f, 0.003f, 0.16f, false);
                break;
            case FINISH: {
                float[] n = {523, 659, 784, 1046, 784, 1046, 1318};
                for (int k = 0; k < n.length; k++) voice(TRI, n[k], 0.2f, 4, 0, 0.35f, 0.003f, k * 0.11f, false);
                voice(SINE, 1568, 0.12f, 2, 0, 0.9f, 0.01f, n.length * 0.11f, false);
                break;
            }
            case TOOL_BREAK:
                voice(SQUARE, 900, 0.15f, 20, -6, 0.2f, 0.001f, 0, false);
                voice(NOISE, 0, 0.3f, 18, 0, 0.18f, 0.001f, 0, false);
                break;
            case DIG:
                voice(NOISE, 0, 0.14f, 45, 0, 0.06f, 0.001f, 0, false);
                break;
            case XP:
                voice(SINE, 1400 + rnd.nextInt(500), 0.1f, 18, 0, 0.12f, 0.002f, 0, false);
                break;
            case LEVEL_UP: {
                float[] n = {659, 784, 988, 1318};
                for (int k = 0; k < n.length; k++) voice(TRI, n[k], 0.16f, 5, 0, 0.3f, 0.003f, k * 0.09f, false);
                break;
            }
            case THUNDER: // estalo e ronco longo
                voice(NOISE, 0, 0.6f, 6f, 0, 0.25f, 0.001f, 0, false);
                voice(NOISE, 0, 0.55f, 0.7f, 0, 2.8f, 0.05f, 0.1f, false);
                voice(SINE, 42, 0.5f, 1.1f, -0.2f, 2.4f, 0.02f, 0.05f, false);
                break;
            case EXPLODE:
                voice(NOISE, 0, 0.7f, 2.2f, 0, 1.4f, 0.002f, 0, false);
                voice(SINE, 55, 0.6f, 3, -0.8f, 1.0f, 0.002f, 0, false);
                break;
            case CHICKEN:
                voice(SQUARE, 900 + rnd.nextInt(200), 0.05f, 16, 1.5f, 0.09f, 0.005f, 0, false);
                voice(SQUARE, 1000 + rnd.nextInt(200), 0.05f, 16, -1.5f, 0.12f, 0.005f, 0.12f, false);
                break;
            case FIREWORK:
                voice(NOISE, 0, 0.5f, 7, 0, 0.6f, 0.002f, 0, false);
                voice(SINE, 120, 0.4f, 9, -3, 0.35f, 0.002f, 0, false);
                for (int k = 0; k < 5; k++) voice(NOISE, 0, 0.12f, 40, 0, 0.06f, 0.001f, 0.25f + k * 0.09f, false);
                break;
            case FUSE:
                voice(NOISE, 0, 0.22f, 0.8f, 0, 1.4f, 0.05f, 0, false);
                break;
            case ARCHER:
                for (int k = 0; k < 4; k++) voice(SQUARE, 380 + rnd.nextInt(80), 0.05f, 40, 0, 0.04f, 0.001f, k * 0.06f, false);
                break;
            case DOG: // dois latidos curtos
                for (int k = 0; k < 2; k++) {
                    voice(SQUARE, 330 + rnd.nextInt(40), 0.10f, 22, -2.5f, 0.10f, 0.004f, k * 0.17f, false);
                    voice(NOISE, 0, 0.06f, 30, 0, 0.06f, 0.002f, k * 0.17f, false);
                }
                break;
            case SHEEP: // "beee" tremido
                for (int k = 0; k < 6; k++) voice(SQUARE, 420 + (k & 1) * 25, 0.05f, 6, 0, 0.09f, 0.01f, k * 0.07f, false);
                break;
            case ACHIEVE: {
                float[] n = {784, 988, 1175, 1568};
                for (int k = 0; k < n.length; k++) voice(SINE, n[k], 0.16f, 4, 0, 0.35f, 0.003f, k * 0.08f, false);
                voice(TRI, 1568, 0.08f, 2, 0, 0.6f, 0.003f, 0.32f, false);
                break;
            }
            case TRADE:
                voice(SINE, 1318, 0.12f, 10, 0, 0.15f, 0.002f, 0, false);
                voice(SINE, 1760, 0.12f, 10, 0, 0.2f, 0.002f, 0.08f, false);
                break;
            case BLOCK: // escudo segurando o golpe
                voice(NOISE, 0, 0.2f, 40, 0, 0.07f, 0.001f, 0, false);
                voice(SQUARE, 180, 0.12f, 25, -2, 0.1f, 0.001f, 0, false);
                break;
            case BOSS:
                voice(SQUARE, 55, 0.25f, 1.5f, -0.4f, 1.3f, 0.2f, 0, false);
                voice(SQUARE, 82, 0.12f, 1.8f, -0.5f, 1.1f, 0.25f, 0.1f, false);
                break;
            case ENCHANT:
                for (int k = 0; k < 6; k++) voice(SINE, 900 + k * 180, 0.07f, 6, 0, 0.25f, 0.01f, k * 0.05f, false);
                break;
            case COW: // "muuu" grave
                voice(SQUARE, 105 + rnd.nextInt(15), 0.11f, 1.6f, -0.25f, 0.9f, 0.12f, 0, false);
                voice(SINE, 210, 0.06f, 1.8f, -0.25f, 0.8f, 0.12f, 0, false);
                break;
            case PIG: // grunhidos
                for (int k = 0; k < 3; k++) voice(SQUARE, 170 + rnd.nextInt(40), 0.08f, 24, -1, 0.08f, 0.004f, k * 0.11f, false);
                break;
            case HORSE: // relincho tremido
                for (int k = 0; k < 7; k++) voice(TRI, 820 - k * 60 + (k & 1) * 70, 0.08f, 8, 0, 0.08f, 0.005f, k * 0.06f, false);
                break;
            case CAT: // "miau"
                voice(TRI, 560 + rnd.nextInt(80), 0.12f, 3, 1.2f, 0.18f, 0.02f, 0, false);
                voice(TRI, 760, 0.1f, 3, -1.6f, 0.25f, 0.02f, 0.16f, false);
                break;
            case BEE: // zumbido
                voice(SQUARE, 210 + rnd.nextInt(30), 0.035f, 1.2f, 0, 0.6f, 0.05f, 0, false);
                break;
            case SPIDER: // chiado
                voice(NOISE, 0, 0.1f, 3, 0, 0.4f, 0.02f, 0, false);
                voice(SQUARE, 95, 0.05f, 6, -1, 0.2f, 0.01f, 0.05f, false);
                break;
        }
    }

    // sons de ambiente (passaros de dia, grilos a noite)
    private double nextAmbient = 4;

    private void ambient() {
        if (!soundsOn || !inGame || clock < nextAmbient) return;
        if (raining) {
            nextAmbient = clock + 0.25;
            voice(NOISE, 0, 0.05f, 1.5f, 0, 0.5f, 0.2f, 0, false);
            if (rnd.nextFloat() < 0.4f) voice(NOISE, 0, 0.04f, 60, 0, 0.03f, 0.001f, rnd.nextFloat() * 0.2f, false);
            return;
        }
        if (night) {
            nextAmbient = clock + 0.6 + rnd.nextFloat() * 1.8;
            float f = 4200 + rnd.nextInt(700);
            int chirps = 2 + rnd.nextInt(3);
            for (int k = 0; k < chirps; k++) voice(SINE, f, 0.025f, 40, 0, 0.04f, 0.004f, k * 0.07f, false);
        } else {
            nextAmbient = clock + 2.5 + rnd.nextFloat() * 6;
            float f = 1900 + rnd.nextInt(900);
            int notes = 2 + rnd.nextInt(4);
            for (int k = 0; k < notes; k++) {
                float ff = f * (1 + (rnd.nextFloat() - 0.4f) * 0.3f);
                voice(SINE, ff, 0.035f, 14, rnd.nextBoolean() ? 2.5f : -2.5f, 0.12f, 0.01f, k * 0.14f, false);
            }
        }
    }

    private static float midi(int m) { return (float) (440 * Math.pow(2, (m - 69) / 12.0)); }

    // ---------------------------------------------------------------- musica: partituras (Score)
    /** Onde o jogador esta (codigos em Score.pool); troca so depois de alguns segundos la. */
    public volatile int place;
    /** Tela de abertura: toca o tema mesmo sem mundo aberto. */
    public volatile boolean title;
    private int playing, wanted;
    private double wantedSince;

    /** Trilha em uso (para testes). */
    public int playingPlace() { return playing; }

    /** Uma musica em andamento. */
    private static final class Player {
        Score s;
        int step, seenA, seenB;
        boolean repeat;
    }

    private final Player tune = new Player(), record = new Player();
    private int lastPiece = -1;
    private double silenceUntil = 2;
    private final Random feel = new Random(5);

    private void start(Player p, Score s) {
        p.s = s;
        p.step = 0;
        p.seenA = p.seenB = 0;
        p.repeat = false;
    }

    /** Toca a proxima colcheia; devolve a duracao dela ou 0 se a musica acabou. */
    private double advance(Player p) {
        Score sc = p.s;
        int len = sc.len(), s = p.step % len, bar = p.step / len, part = 0, sec = 0;
        while (part < sc.form.length()) {
            sec = sc.form.charAt(part) - 'A';
            int n = sc.mel[sec].length;
            if (bar < n) break;
            bar -= n;
            part++;
        }
        double eighth = 60.0 / sc.bpm / 2;
        if (part >= sc.form.length()) {
            // acorde final arpejado
            for (int i = 0; i < 4; i++) note(sc.lead == Score.STRINGS ? Score.PIANO : sc.lead, sc.degree(new int[]{0, 2, 4, 7}[i]), 0.045f, 3.5f, i * 0.09f);
            bass(sc.degree(0), 0.08f, 4f);
            return 0;
        }
        boolean last = part == sc.form.length() - 1 && bar == sc.mel[sec].length - 1;
        if (s == 0 && bar == 0) {
            p.repeat = (sec == 0 ? p.seenA : p.seenB) > 0;
            if (sec == 0) p.seenA++;
            else p.seenB++;
        }
        int ch = Score.parse(sc.chords[sec].charAt(bar));
        accompany(sc, s, bar, ch, (float) eighth, p.repeat, last);
        String m = sc.mel[sec][bar];
        int d = Score.parse(m.charAt(s));
        if (d > -50) {
            int hold = Score.hold(m, s);
            float a = (s == 0 ? 0.088f : s % 4 == 0 ? 0.08f : 0.07f) * (p.repeat ? 1.08f : 1f) * (0.94f + feel.nextFloat() * 0.12f);
            // a parte B e a volta do A trocam de instrumento
            int lead = sec == 1 || p.repeat && part == sc.form.length() - 1 && sc.form.length() > 3 ? sc.lead2 : sc.lead;
            float late = feel.nextFloat() * 0.012f;
            note(lead, sc.degree(d), a, (float) (eighth * hold), late);
            // na repeticao, uma segunda voz uma terca abaixo nas notas longas
            if (p.repeat && hold >= 2 && s % 4 == 0 && (d - 2 - ch) % 7 != 1) note(lead, sc.degree(d - 2), a * 0.42f, (float) (eighth * hold), late + 0.008f);
        }
        p.step++;
        return last ? eighth * (1 + 0.05 * s) : eighth;
    }

    private void bass(int m, float a, float len) {
        while (m > 48) m -= 12;
        while (m < 35) m += 12;
        voice(TRI, midi(m), a, 0.9f, 0, len, 0.012f, 0, true);
        voice(SINE, midi(m + 12), a * 0.35f, 1.6f, 0, len, 0.012f, 0, true);
    }

    private void hat(float a) { voice(NOISE, 0, a, 46, 0, 0.05f, 0.001f, 0, true); }

    private void drum(float f, float a) { voice(SINE, f, a, 13, -4, 0.2f, 0.002f, 0, true); }

    /** Nota de um instrumento com a duracao escrita. */
    private void note(int inst, int m, float a, float len, float delay) {
        switch (inst) {
            case Score.FLUTE: voice(FLUTE, midi(m + (m < 62 ? 12 : 0)), a * 0.72f, 0.35f, 0, len * 0.94f + 0.06f, 0.045f, delay, true); break;
            case Score.BOX: voice(BOX, midi(m + (m < 74 ? 12 : 0)), a * 0.7f, 2.3f, 0, Math.max(1.3f, len), 0.002f, delay, true); break;
            case Score.STRINGS: voice(STR, midi(m), a * 0.62f, 0.25f, 0, len + 0.12f, 0.09f, delay, true); break;
            case Score.MARIMBA: voice(MAR, midi(m), a * 1.25f, 5.5f, 0, 0.8f, 0.002f, delay, true); break;
            default: voice(PIANO, midi(m), a, 1.1f, 0, Math.max(1.2f, len * 1.25f), 0.005f, delay, true);
        }
    }

    private static final int[][] ARPS = {{0, 2, 4, 7, 4, 2, 4, 2}, {0, 4, 2, 4, 7, 4, 2, 4}, {0, 2, 4, 2, 7, 4, 2, 4}};

    private void accompany(Score sc, int s, int bar, int ch, float e, boolean rep, boolean last) {
        int len = sc.len(), root = sc.degree(ch);
        int lo = root > 62 ? -7 : 0; // acorde perto do do central
        switch (sc.style) {
            case Score.ARP:
                if (s == 0) bass(root, 0.085f, e * 7);
                if (s == 4 && !last) bass(sc.degree(ch + 4), 0.05f, e * 4);
                if (last && s > 0) break;
                note(Score.PIANO, sc.degree(ch + lo + ARPS[(bar + (rep ? 1 : 0)) % 3][s]), s % 2 == 0 ? 0.04f : 0.03f, e * 2, 0);
                break;
            case Score.WALTZ:
                if (s == 0) bass(root, 0.09f, e * 5);
                else if (s % 2 == 0 && !last) for (int i = 2; i <= 4; i += 2) note(Score.PIANO, sc.degree(ch + lo + i), 0.034f, e * 1.6f, 0);
                break;
            case Score.PLUCK:
                if (s == 0 || s == 5) bass(s == 0 ? root : sc.degree(ch + 4), s == 0 ? 0.1f : 0.06f, e * 2.5f);
                if (last) break;
                if (s == 0 || s == 3 || s == 6) note(Score.MARIMBA, sc.degree(ch + lo + (s == 0 ? 0 : s == 3 ? 4 : 2)), 0.05f, e, 0);
                if (s % 2 == 1) hat(0.014f);
                if (rep && s == 4) drum(150, 0.05f);
                break;
            case Score.PAD:
                if (s == 0) {
                    bass(root, 0.07f, e * len);
                    for (int i = 0; i <= 4; i += 2) voice(STR, midi(sc.degree(ch + lo + i)), 0.024f, 0.12f, 0, e * len + 0.25f, 0.35f, 0, true);
                }
                if (s % 2 == 0 && (rep || bar % 2 == 1) && !last) note(Score.BOX, sc.degree(ch + lo + new int[]{7, 4, 9, 4}[s / 2]), 0.03f, e * 2, 0);
                break;
            case Score.DRIVE:
                voice(TRI, midi(low(root + (s == 3 || s == 7 ? 7 : 0))), s % 4 == 0 ? 0.11f : 0.075f, 5, 0, e * 1.1f, 0.004f, 0, true);
                if (s == 0 || s == 4 || s == 7 && bar % 2 == 1) drum(95, 0.2f);
                if (s == 2 || s == 6) voice(NOISE, 0, 0.075f, 20, 0, 0.13f, 0.001f, 0, true);
                hat(0.02f);
                if (s == 0) for (int i = 0; i <= 4; i += 4) voice(STR, midi(sc.degree(ch + lo + i)), 0.026f, 0.3f, 0, e * 7, 0.05f, 0, true);
                break;
            case Score.DROPS:
                if (s == 0) {
                    voice(STR, midi(low(root)), 0.045f, 0.1f, 0, e * len + 0.3f, 0.5f, 0, true);
                    if (bar % 2 == 0) voice(STR, midi(low(root) + 12 + 7), 0.014f, 0.1f, 0, e * len * 2, 0.8f, 0, true);
                }
                if (s == 3 || s == 6 && bar % 2 == 1) note(Score.BOX, sc.degree(ch + lo + (s == 3 ? 4 : 9)), 0.026f, e * 2, 0);
                break;
            case Score.MARCH:
                if (s == 0 || s == 4) bass(s == 0 ? root : sc.degree(ch + 4), 0.1f, e * 1.7f);
                if (last) break;
                if (s == 2 || s == 6) {
                    for (int i = 0; i <= 4; i += 2) note(Score.PIANO, sc.degree(ch + lo + i), 0.026f, e, 0);
                    hat(0.03f);
                }
                if (rep && s % 2 == 1) hat(0.014f);
                break;
            default: // PULSE
                if (s == 0 || s == 3 || s == 6) bass(s == 6 ? sc.degree(ch + 4) : root, 0.09f, e * 1.8f);
                hat(s % 2 == 0 ? 0.028f : 0.016f);
                if (s == 0 || s == 5) drum(130, 0.09f);
                if (s == 3 || s == 7) drum(210, 0.055f);
                if (s % 2 == 1 && !last) for (int i = 2; i <= 4; i += 2) note(Score.MARIMBA, sc.degree(ch + lo + i), 0.026f, e, 0);
        }
    }

    private static int low(int m) {
        while (m > 47) m -= 12;
        while (m < 34) m += 12;
        return m;
    }

    /** Disco tocando em volta da caixa. */
    private void discPlay() {
        int d = disc;
        if (d != discNow) {
            discNow = d;
            discNext = clock + 0.3;
            record.s = null;
            for (int i = 0; i < MAXV; i++) if (isDisc[i]) on[i] = false;
        }
        if (d < 1 || d > Score.DISCS.length || !inGame || clock < discNext) return;
        if (record.s == null) start(record, Score.DISCS[d - 1]);
        discVoice = true;
        double w = advance(record);
        discVoice = false;
        if (w == 0) {
            record.s = null;
            w = 4;
        }
        discNext = clock + w;
    }

    private void sequencer() {
        discPlay();
        if (disc > 0 && discVol > 0.02f) { // a trilha do jogo espera o disco
            tune.s = null;
            silenceUntil = clock + 6;
        }
        if (clock < nextStep) return;
        if (!musicOn || !inGame && !title) {
            nextStep = clock + 0.25;
            tune.s = null;
            return;
        }
        int pl = title ? Score.MENU : place;
        if (pl != wanted) {
            wanted = pl;
            wantedSince = clock;
        }
        boolean lively = pl >= Score.BOSS_FIGHT, was = playing >= Score.BOSS_FIGHT;
        if (pl != playing && clock - wantedSince > (lively ? 0.3 : was ? 1 : 5)) {
            playing = pl;
            tune.s = null;
            lastPiece = -1;
            silenceUntil = clock + (lively ? 0 : 1.5);
            // a musica antiga some em vez de cortar
            for (int i = 0; i < MAXV; i++) if (on[i] && isMusic[i] && !isDisc[i]) dur[i] = Math.min(dur[i], t[i] + 0.5f);
        }
        if (tune.s == null) {
            if (clock < silenceUntil) {
                nextStep = clock + 0.1;
                return;
            }
            Score[] pool = Score.pool(playing, this.night);
            int k = rnd.nextInt(pool.length);
            if (pool.length > 1 && k == lastPiece) k = (k + 1) % pool.length;
            lastPiece = k;
            start(tune, pool[k]);
        }
        double w = advance(tune);
        if (w == 0) {
            tune.s = null;
            silenceUntil = clock + (playing >= Score.BOSS_FIGHT && playing != Score.MENU ? 1.2 : playing == Score.MENU ? 5 : (night || playing == 1 || playing == 3 ? 22 : 14) + rnd.nextFloat() * 18);
            w = 0.25;
        }
        nextStep = clock + w;
    }

    /** Para testes: toca a musica k do lugar, do comeco. */
    public synchronized void tuneTest(int pl, boolean night, int k) {
        for (int i = 0; i < MAXV; i++) on[i] = false;
        place = playing = wanted = pl;
        title = pl == Score.MENU;
        inGame = true;
        start(tune, Score.pool(pl, night)[k]);
        nextStep = clock;
    }

    public static int tunesTest(int pl, boolean night) { return Score.pool(pl, night).length; }

    /** Preenche n amostras de 16 bits. Chamado pela thread de audio. */
    public synchronized void render(short[] out, int n) {
        float dt = 1f / RATE;
        for (int k = 0; k < n; k++) {
            if ((k & 63) == 0) {
                sequencer();
                ambient();
            }
            clock += dt;
            float gm = musicVol, gs = sfxVol, gd = sfxVol * discVol;
            float mix = 0, wet = 0;
            for (int i = 0; i < MAXV; i++) {
                if (!on[i]) continue;
                if (delay[i] > 0) {
                    delay[i] -= dt;
                    continue;
                }
                if (isMusic[i] && !isDisc[i] && !musicOn) {
                    on[i] = false;
                    continue;
                }
                float ti = t[i];
                float env = ti < attack[i] ? ti / attack[i] : (float) Math.exp(-decay[i] * (ti - attack[i]));
                float rel = dur[i] - ti;
                if (rel < 0.05f) env *= Math.max(0, rel / 0.05f);
                float v;
                switch (wave[i]) {
                    case SINE: v = SIN[(int) (phase[i] * 1024) & 1023]; break;
                    case TRI: { float ph = phase[i]; v = ph < 0.5f ? 4 * ph - 1 : 3 - 4 * ph; break; }
                    case SQUARE: v = phase[i] < 0.5f ? 0.6f : -0.6f; break;
                    case PIANO: {
                        float ph = phase[i];
                        float h2 = (float) Math.exp(-ti * 3), h3 = (float) Math.exp(-ti * 6);
                        v = SIN[(int) (ph * 1024) & 1023] + 0.45f * h2 * SIN[(int) (ph * 2048) & 1023]
                                + 0.22f * h3 * SIN[(int) (ph * 3072) & 1023] + 0.08f * h3 * SIN[(int) (ph * 4096) & 1023];
                        v *= 0.75f;
                        break;
                    }
                    case FLUTE: {
                        // sopro: fundamental, um pouco da oitava e vibrato que entra depois
                        float ph = phase[i], vib = ti > 0.25f ? 0.012f * SIN[(int) (ti * 5.2f * 1024) & 1023] : 0;
                        v = SIN[(int) ((ph + vib) * 1024) & 1023] + 0.2f * SIN[(int) (ph * 2048) & 1023] + 0.07f * SIN[(int) (ph * 3072) & 1023];
                        break;
                    }
                    case BOX: {
                        float ph = phase[i];
                        v = SIN[(int) (ph * 1024) & 1023] + (float) Math.exp(-ti * 9) * 0.5f * SIN[(int) (ph * 4096) & 1023];
                        break;
                    }
                    case STR: {
                        float ph = phase[i], vib = 0.006f * SIN[(int) ((ti + i * 0.13f) * 4.6f * 1024) & 1023];
                        v = SIN[(int) ((ph + vib) * 1024) & 1023] + 0.42f * SIN[(int) ((ph + vib) * 2048) & 1023] + 0.24f * SIN[(int) ((ph + vib) * 3072) & 1023]
                                + 0.12f * SIN[(int) (ph * 4096) & 1023];
                        v *= 0.8f;
                        break;
                    }
                    case MAR: {
                        float ph = phase[i];
                        v = SIN[(int) (ph * 1024) & 1023] + (float) Math.exp(-ti * 22) * 0.6f * SIN[(int) (ph * 4096) & 1023];
                        break;
                    }
                    default: {
                        float w = rnd.nextFloat() * 2 - 1;
                        lp[i] += (w - lp[i]) * 0.3f;
                        v = lp[i] * 1.6f;
                    }
                }
                float q = v * env * amp[i];
                if (isMusic[i]) wet += q * (isDisc[i] ? gd : gm);
                else mix += q * gs;
                if (slide[i] != 0) freq[i] *= (float) Math.exp(slide[i] * dt);
                phase[i] += freq[i] * dt;
                if (phase[i] >= 1) phase[i] -= (int) phase[i];
                t[i] = ti + dt;
                if (t[i] >= dur[i]) on[i] = false;
            }
            // salao leve so na musica: dois atrasos realimentados
            float r1 = hall1[h1], r2 = hall2[h2];
            hall1[h1] = wet + r1 * 0.52f;
            hall2[h2] = wet + r2 * 0.48f;
            if (++h1 >= hall1.length) h1 = 0;
            if (++h2 >= hall2.length) h2 = 0;
            mix += wet + (musicOn && gm > 0 || gd > 0 ? (r1 + r2) * 0.13f : 0); // mudo corta o eco tambem
            // limitador suave
            muffK += ((muffled ? 1f : 0f) - muffK) * 0.0004f;
            muffLp += (mix - muffLp) * 0.09f;
            muffLp2 += (muffLp - muffLp2) * 0.09f;
            if (muffK > 0.001f) mix += (muffLp2 * 1.25f - mix) * muffK;
            float y = mix * 0.9f;
            y = y / (1 + Math.abs(y) * 0.6f);
            int sv = (int) (y * 30000);
            if (sv > 32767) sv = 32767;
            if (sv < -32768) sv = -32768;
            out[k] = (short) sv;
        }
    }
}
