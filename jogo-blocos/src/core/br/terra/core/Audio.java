package br.terra.core;

import java.util.Random;

/**
 * Sintetizador simples: musica ambiente gerada na hora (composicao propria, aleatoria a partir de
 * escalas pentatonicas) e efeitos sonoros. Nao usa nenhum arquivo de audio.
 */
public final class Audio {
    public static final int RATE = 22050;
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
    private int discNow, discStep;
    private double discNext;
    public volatile boolean night;
    public volatile boolean inGame;

    private static final int MAXV = 32;
    private static final int SINE = 0, TRI = 1, SQUARE = 2, NOISE = 3, PIANO = 4;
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

    private void playRaw(int id) {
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

    // ---------------------------------------------------------------- musica: pecas calmas de piano
    /** Uma peca: andamento, acordes (raiz midi, tipo) e quantas vezes a progressao repete. */
    private static final class Piece {
        final int bpm, repeats, seed;
        final int[][] chords;

        Piece(int bpm, int repeats, int seed, int[][] chords) {
            this.bpm = bpm;
            this.repeats = repeats;
            this.seed = seed;
            this.chords = chords;
        }
    }

    // tipos de acorde: 0 maior, 1 menor, 2 maior com setima, 3 menor com setima
    private static final int[][] CHORD = {{0, 4, 7, 12}, {0, 3, 7, 12}, {0, 4, 7, 11}, {0, 3, 7, 10}};
    private static final Piece[] DAY = {
            new Piece(76, 3, 11, new int[][]{{60, 0}, {55, 0}, {57, 1}, {53, 0}}),
            new Piece(70, 3, 23, new int[][]{{53, 2}, {50, 3}, {58, 2}, {60, 0}}),
            new Piece(80, 2, 37, new int[][]{{55, 0}, {52, 1}, {60, 2}, {50, 0}, {55, 0}, {59, 1}, {60, 0}, {62, 0}}),
            new Piece(66, 3, 41, new int[][]{{62, 2}, {55, 2}, {59, 3}, {57, 0}}),
    };
    private static final Piece[] NIGHT = {
            new Piece(58, 3, 53, new int[][]{{57, 1}, {53, 0}, {60, 0}, {55, 0}}),
            new Piece(54, 3, 67, new int[][]{{52, 3}, {60, 2}, {55, 0}, {50, 0}}),
            new Piece(60, 2, 71, new int[][]{{50, 1}, {58, 0}, {53, 0}, {60, 0}, {50, 3}, {55, 1}, {57, 0}, {57, 1}}),
    };
    /** 3.7: musica por lugar. Caverna: grave e espacada; neve: aguda e brilhante; Abismo: tensa, com zumbido. */
    private static final Piece[] CAVE = {
            new Piece(46, 2, 83, new int[][]{{45, 3}, {41, 2}, {43, 1}, {40, 3}}),
            new Piece(42, 2, 89, new int[][]{{50, 1}, {46, 2}, {43, 3}, {45, 1}}),
    };
    private static final Piece[] SNOW = {
            new Piece(62, 3, 97, new int[][]{{65, 2}, {60, 2}, {62, 3}, {58, 2}}),
            new Piece(68, 2, 101, new int[][]{{67, 0}, {62, 3}, {64, 1}, {60, 2}, {67, 0}, {59, 3}, {60, 2}, {62, 0}}),
    };
    private static final Piece[] ABYSS = {
            new Piece(50, 3, 103, new int[][]{{40, 1}, {41, 0}, {40, 1}, {38, 1}}),
            new Piece(54, 3, 107, new int[][]{{45, 1}, {46, 0}, {41, 1}, {40, 1}}),
    };
    /** Onde o jogador esta (0 normal, 1 caverna, 2 neve, 3 Abismo); troca so depois de alguns segundos la. */
    public volatile int place;
    private int playing, wanted;
    private double wantedSince;

    private static Piece[] pool(int place, boolean night) {
        return place == 1 ? CAVE : place == 2 ? SNOW : place == 3 ? ABYSS : night ? NIGHT : DAY;
    }

    /** Trilha em uso (para testes). */
    public int playingPlace() { return playing; }

    private static final int[] MAJ = {0, 2, 4, 5, 7, 9, 11};

    private Piece piece;
    private int pieceStep, lastPiece = -1;
    private double silenceUntil = 3;
    private final Random mel = new Random();
    private int melNote = 72;

    /** Discos: {batidas por minuto, compassos por volta, estilo}. Melodias proprias, geradas nota a nota. */
    private static final Piece[] DISCS = {
            new Piece(96, 4, 211, new int[][]{{60, 0}, {57, 1}, {53, 0}, {55, 0}, {60, 0}, {52, 1}, {53, 0}, {55, 0}}),
            new Piece(64, 4, 223, new int[][]{{57, 3}, {53, 2}, {60, 2}, {52, 3}, {50, 3}, {57, 3}, {53, 2}, {55, 0}}),
            new Piece(116, 5, 227, new int[][]{{55, 0}, {60, 0}, {62, 0}, {55, 0}, {52, 1}, {60, 0}, {62, 0}, {62, 0}}),
            new Piece(88, 4, 229, new int[][]{{50, 1}, {58, 0}, {55, 1}, {57, 0}, {50, 1}, {53, 0}, {58, 0}, {57, 0}}),
            new Piece(72, 4, 233, new int[][]{{65, 2}, {64, 3}, {62, 3}, {60, 0}, {58, 2}, {57, 3}, {55, 3}, {60, 0}}),
    };
    private final Random discMel = new Random();
    private int discNote = 72;

    /** Disco tocando em volta da caixa: um compasso de 8 passos (6 na valsa). */
    private void discPlay() {
        int d = disc;
        if (d != discNow) {
            discNow = d;
            discStep = 0;
            discNext = clock + 0.3;
            for (int i = 0; i < MAXV; i++) if (isDisc[i]) on[i] = false;
        }
        if (d < 1 || d > DISCS.length || !inGame || clock < discNext) return;
        Piece pc = DISCS[d - 1];
        int len = d == 1 ? 6 : 8, bar = discStep / len, s = discStep % len;
        discNext = clock + 60.0 / pc.bpm / 2;
        discStep++;
        if (bar >= pc.chords.length * pc.repeats) {
            if (s == 0 && bar > pc.chords.length * pc.repeats) discStep = 0; // respiro de um compasso e recomeca
            return;
        }
        int[] c = pc.chords[bar % pc.chords.length], tones = CHORD[c[1]];
        int root = c[0];
        discVoice = true;
        switch (d) {
            case 1: // valsa
                if (s == 0) piano(root - 12, 0.09f, 1.6f, 0);
                else if (s % 2 == 0) for (int i = 1; i < 3; i++) piano(root + tones[i], 0.04f, 0.7f, 0);
                break;
            case 2: // chuva: gotas agudas espacadas
                if (s == 0) voice(SINE, midi(root - 12), 0.06f, 0.5f, 0, 3.4f, 0.5f, 0, true);
                if (s % 2 == 0) piano(root + 12 + tones[(s / 2 * 3 + bar) % 4], 0.045f, 2.2f, 0);
                break;
            case 3: // baile: baixo saltitante, chocalho e palmas
                if (s % 4 == 0) voice(TRI, midi(root - 12), 0.12f, 5, 0, 0.35f, 0.005f, 0, true);
                if (s == 3 || s == 6) voice(TRI, midi(root - 5), 0.1f, 6, 0, 0.25f, 0.005f, 0, true);
                voice(NOISE, 0, s % 2 == 0 ? 0.05f : 0.03f, 40, 0, 0.06f, 0.001f, 0, true);
                if (s == 2 || s == 6) voice(NOISE, 0, 0.12f, 26, 0, 0.12f, 0.001f, 0, true);
                if (s % 2 == 1) for (int i = 0; i < 3; i++) voice(SQUARE, midi(root + tones[i]), 0.022f, 7, 0, 0.18f, 0.004f, 0, true);
                break;
            case 4: // brasa: ostinato grave com tambor
                voice(TRI, midi(root - 12 + (s % 4 == 3 ? 7 : 0)), 0.09f, 4, 0, 0.4f, 0.005f, 0, true);
                if (s == 0 || s == 3 || s == 6) voice(SINE, 90, 0.2f, 14, -4, 0.2f, 0.002f, 0, true);
                break;
            default: // vidro: sinos em cascata
                if (s == 0) voice(SINE, midi(root - 12), 0.05f, 0.4f, 0, 3f, 0.4f, 0, true);
                voice(SINE, midi(root + 12 + tones[new int[]{3, 2, 1, 0, 1, 2, 3, 1}[s]]), 0.05f, 2.6f, 0, 1.4f, 0.003f, 0, true);
        }
        if (s == 0 && bar % 4 == 0) {
            discMel.setSeed(pc.seed * 37L + (bar / 4 % 4 == 2 ? 0 : bar / 4 % 4));
            discNote = 72;
        }
        float pr = d == 2 || d == 5 ? (s % 4 == 0 ? 0.8f : 0.15f) : s % 2 == 0 ? 0.8f : d == 3 ? 0.5f : 0.2f;
        if (bar >= 2 && discMel.nextFloat() < pr) {
            int t = discNote + (discMel.nextInt(5) - 2) * 2;
            if (t < 67) t = 69;
            if (t > 86) t = 81;
            discNote = s % 4 == 0 ? nearestChordTone(t, root, tones) : nearestScale(t, d == 4 ? 53 : pc.chords[0][0]);
            if (d == 3 || d == 4) voice(TRI, midi(discNote), 0.09f, 3, 0, 0.5f, 0.01f, 0, true);
            else piano(discNote, 0.085f, d == 1 ? 1f : 2.2f, 0);
        }
        discVoice = false;
    }

    private void sequencer() {
        discPlay();
        if (disc > 0 && discVol > 0.02f) { // a trilha do jogo espera o disco
            piece = null;
            silenceUntil = clock + 6;
        }
        if (clock < nextStep) return;
        if (!musicOn || !inGame) {
            nextStep = clock + 0.25;
            piece = null;
            return;
        }
        int pl = place;
        if (pl != wanted) {
            wanted = pl;
            wantedSince = clock;
        }
        if (pl != playing && clock - wantedSince > 5) {
            playing = pl;
            piece = null;
            lastPiece = -1;
            silenceUntil = clock + 1.5;
        }
        boolean night = this.night || playing == 1 || playing == 3; // toque mais espacado
        if (piece == null) {
            if (clock < silenceUntil) {
                nextStep = clock + 0.25;
                return;
            }
            Piece[] pool = pool(playing, this.night);
            int k = rnd.nextInt(pool.length);
            if (pool.length > 1 && k == lastPiece) k = (k + 1) % pool.length;
            lastPiece = k;
            piece = pool[k];
            pieceStep = 0;
        }
        Piece pc = piece;
        double eighth = 60.0 / pc.bpm / 2;
        nextStep = clock + eighth;
        int bar = pieceStep / 8, s = pieceStep % 8;
        int total = pc.chords.length * pc.repeats;
        if (bar >= total) {
            // fim: acorde final longo e silencio antes da proxima musica (mais longo a noite)
            int[] c = pc.chords[0];
            for (int i = 0; i < 3; i++) piano(c[0] + CHORD[c[1]][i], 0.05f, 4f, i * 0.06f);
            piano(c[0] - 12, 0.07f, 4f, 0);
            piece = null;
            silenceUntil = clock + (night ? 45 : 30) + rnd.nextFloat() * 40;
            return;
        }
        int[] c = pc.chords[bar % pc.chords.length];
        int root = c[0];
        int[] tones = CHORD[c[1]];
        // mao esquerda: baixo no tempo 1 e quinta no tempo 3
        if (s == 0 && playing == 3) voice(TRI, midi(root - 12), 0.045f, 0.5f, 0, (float) (eighth * 8), 0.4f, 0, true);
        if (s == 0 && playing == 1) voice(SINE, midi(root), 0.03f, 0.6f, 0, (float) (eighth * 7), 0.6f, 0, true);
        if (s == 0) piano(root - 12, 0.075f, 2.6f, 0);
        if (s == 4) piano(root - 12 + 7, 0.05f, 2f, 0);
        // arpejo suave (mais esparso a noite)
        int[] arp = {0, 1, 2, 3, 2, 1, 2, 1};
        if (!night || s % 2 == 0) piano(root + tones[arp[s]], night ? 0.035f : 0.04f, 1.6f, 0);
        // melodia: frases de 4 compassos; a 1a e a 3a frase repetem o mesmo desenho (semente fixa)
        int phrase = (bar / 4) % 4;
        if (bar % 4 == 0 && s == 0) {
            mel.setSeed(pc.seed * 31L + (phrase == 2 ? 2 : (phrase == 3 ? 0 : phrase)));
            melNote = 72;
        }
        float pr = s % 2 == 0 ? (s == 0 ? 0.75f : 0.5f) : 0.18f;
        if (night) pr *= 0.7f;
        if (mel.nextFloat() < pr) {
            int step = mel.nextInt(5) - 2;
            int target = melNote + step * 2;
            if (target < 67) target = 67 + mel.nextInt(4);
            if (target > 84) target = 81 - mel.nextInt(4);
            // nos tempos fortes, puxa para uma nota do acorde
            melNote = s % 4 == 0 ? nearestChordTone(target, root, tones) : nearestScale(target, pc.chords[0][0]);
            piano(melNote - (night ? 12 : 0) + (playing == 2 ? 12 : 0), playing == 2 ? 0.045f : 0.06f, s == 0 ? 2.4f : 1.6f, 0);
        }
        pieceStep++;
    }

    private static int nearestChordTone(int m, int root, int[] tones) {
        int best = m, bd = 99;
        for (int o = -24; o <= 24; o += 12)
            for (int t : tones) {
                int c = root + t + o, d = Math.abs(c - m);
                if (d < bd) { bd = d; best = c; }
            }
        return best;
    }

    private static int nearestScale(int m, int key) {
        for (int d = 0; d < 3; d++) {
            for (int sg = -1; sg <= 1; sg += 2) {
                int c = m + d * sg, rel = ((c - key) % 12 + 12) % 12;
                for (int x : MAJ) if (x == rel) return c;
            }
        }
        return m;
    }

    /** Nota de piano (timbre com harmonicos que somem mais rapido que a fundamental). */
    private void piano(int midiNote, float a, float len, float delay) {
        voice(PIANO, midi(midiNote), a, 1.1f, 0, len, 0.006f, delay, true);
    }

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
            float mix = 0;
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
                    default: {
                        float w = rnd.nextFloat() * 2 - 1;
                        lp[i] += (w - lp[i]) * 0.3f;
                        v = lp[i] * 1.6f;
                    }
                }
                mix += v * env * amp[i] * (isDisc[i] ? gd : isMusic[i] ? gm : gs);
                if (slide[i] != 0) freq[i] *= (float) Math.exp(slide[i] * dt);
                phase[i] += freq[i] * dt;
                if (phase[i] >= 1) phase[i] -= (int) phase[i];
                t[i] = ti + dt;
                if (t[i] >= dur[i]) on[i] = false;
            }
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
