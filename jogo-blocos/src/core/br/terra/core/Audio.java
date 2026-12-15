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
            CHECKPOINT = 26, FINISH = 27, TOOL_BREAK = 28, DIG = 29, PLACE_HARD = 30, PLACE_WOOD = 31;

    /** Material sonoro de um bloco: 0 macio, 1 duro, 2 crocante, 3 madeira, 4 vidro. */
    public static int material(int b) {
        switch (b) {
            case Blocks.STONE: case Blocks.COBBLE: case Blocks.COAL_ORE: case Blocks.IRON_ORE: case Blocks.BEDROCK:
            case Blocks.BRICK: case Blocks.STONE_BRICK: case Blocks.GOLD_ORE: case Blocks.DIAMOND_ORE:
            case Blocks.GOLD_BLOCK: case Blocks.DIAMOND_BLOCK: case Blocks.FURNACE: case Blocks.STAIRS_STONE:
            case Blocks.SLAB_STONE: case Blocks.CHECKPOINT: case Blocks.GOAL: return 1;
            case Blocks.SAND: case Blocks.GRAVEL: case Blocks.SNOW: return 2;
            case Blocks.LOG: case Blocks.PLANKS: case Blocks.TABLE: case Blocks.CHEST: case Blocks.DOOR:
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
    public volatile boolean night;
    public volatile boolean inGame;

    private static final int MAXV = 32;
    private static final int SINE = 0, TRI = 1, SQUARE = 2, NOISE = 3;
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
    private int step, bar, melodyIdx = 2;
    private boolean resting;
    private int progVariant;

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
        return i;
    }

    public void play(int id) {
        if (!soundsOn) return;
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
        }
    }

    // sons de ambiente (passaros de dia, grilos a noite)
    private double nextAmbient = 4;

    private void ambient() {
        if (!soundsOn || !inGame || clock < nextAmbient) return;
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

    // progressoes (raiz midi, tipo 0 maior 1 menor)
    private static final int[][] DAY_PROG = {{48, 0}, {57, 1}, {53, 0}, {55, 0}, {48, 0}, {53, 0}, {57, 1}, {55, 0}};
    private static final int[][] NIGHT_PROG = {{57, 1}, {53, 0}, {48, 0}, {52, 1}, {57, 1}, {50, 1}, {53, 0}, {52, 1}};
    private static final int[] PENTA_MAJ = {0, 2, 4, 7, 9}, PENTA_MIN = {0, 3, 5, 7, 10};

    private void sequencer() {
        boolean n = night;
        double stepLen = n ? 0.5 : 0.42;
        if (clock < nextStep) return;
        nextStep = clock + stepLen;
        int s = step % 8;
        if (s == 0) {
            bar++;
            // a cada 16 compassos, 6 de silencio para respirar
            int cyc = bar % 22;
            resting = cyc >= 16;
            if (cyc == 0) progVariant = rnd.nextInt(2);
        }
        step++;
        if (!musicOn || !inGame || resting) return;
        int[][] prog = n ? NIGHT_PROG : DAY_PROG;
        int[] chord = prog[(bar % 4) + progVariant * 4];
        int root = chord[0];
        int third = chord[1] == 0 ? 4 : 3;
        if (s == 0) {
            float len = (float) (stepLen * 8);
            voice(SINE, midi(root), 0.05f, 0.25f, 0, len + 0.6f, 0.7f, 0, true);
            voice(SINE, midi(root + third), 0.04f, 0.25f, 0, len + 0.6f, 0.8f, 0, true);
            voice(SINE, midi(root + 7), 0.04f, 0.25f, 0, len + 0.6f, 0.9f, 0, true);
            voice(SINE, midi(root - 12), 0.08f, 1.2f, 0, len, 0.02f, 0, true);
        }
        if (s == 4 && rnd.nextFloat() < 0.5f) voice(SINE, midi(root - 12 + 7), 0.05f, 1.5f, 0, 1.5f, 0.02f, 0, true);
        float p = (s % 2 == 0) ? 0.55f : 0.25f;
        if (rnd.nextFloat() < p) {
            int[] sc = n ? PENTA_MIN : PENTA_MAJ;
            int base = n ? 69 : 72;
            melodyIdx += rnd.nextInt(5) - 2;
            if (melodyIdx < 0) melodyIdx = 1;
            if (melodyIdx > 9) melodyIdx = 8;
            int m = base + (melodyIdx / 5) * 12 + sc[melodyIdx % 5] - (n ? 12 : 0);
            voice(TRI, midi(m), 0.075f, 2.2f, 0, 1.6f, 0.01f, 0, true);
            if (rnd.nextFloat() < 0.15f) voice(SINE, midi(m + 12), 0.025f, 3f, 0, 1f, 0.01f, 0.03f, true);
        }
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
            float mix = 0;
            for (int i = 0; i < MAXV; i++) {
                if (!on[i]) continue;
                if (delay[i] > 0) {
                    delay[i] -= dt;
                    continue;
                }
                if (isMusic[i] && !musicOn) {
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
                    default: {
                        float w = rnd.nextFloat() * 2 - 1;
                        lp[i] += (w - lp[i]) * 0.3f;
                        v = lp[i] * 1.6f;
                    }
                }
                mix += v * env * amp[i];
                if (slide[i] != 0) freq[i] *= (float) Math.exp(slide[i] * dt);
                phase[i] += freq[i] * dt;
                if (phase[i] >= 1) phase[i] -= (int) phase[i];
                t[i] = ti + dt;
                if (t[i] >= dur[i]) on[i] = false;
            }
            // limitador suave
            float y = mix * 0.9f;
            y = y / (1 + Math.abs(y) * 0.6f);
            int sv = (int) (y * 30000);
            if (sv > 32767) sv = 32767;
            if (sv < -32768) sv = -32768;
            out[k] = (short) sv;
        }
    }
}
