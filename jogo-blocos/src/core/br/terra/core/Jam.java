package br.terra.core;

/** 4.4: piano e tambores de brincar: toca notas, grava e repete ate 3 musicas por mundo. */
public final class Jam {
    public static final int SLOTS = 3, MAX = 300, KEYS = 8;
    public static final String[] NOTE = {"Dó", "Ré", "Mi", "Fá", "Sol", "Lá", "Si", "Dó'"};
    public static final String[] HIT = {"Bumbo", "Surdo", "Caixa", "Tom", "Prato", "Chocalho", "Palma", "Sino"};
    private final Game g;
    /** Musica i: pares (milissegundos, instrumento * 8 + nota). */
    private final int[][] song = new int[SLOTS][MAX * 2];
    public final int[] len = new int[SLOTS];
    public int slot, inst;
    public boolean recording, playing;
    private float clock;
    private int next;
    /** Brilho de cada tecla, para o desenho. */
    public final float[] glow = new float[KEYS];

    Jam(Game g) { this.g = g; }

    void load() {
        for (int s = 0; s < SLOTS; s++) {
            String t = g.extra.get("musica" + s);
            len[s] = 0;
            if (t.isEmpty()) continue;
            String[] v = t.split(",");
            for (int i = 0; i + 1 < v.length && len[s] < MAX; i += 2) try {
                song[s][len[s] * 2] = Integer.parseInt(v[i]);
                song[s][len[s] * 2 + 1] = Integer.parseInt(v[i + 1]) & 15;
                len[s]++;
            } catch (NumberFormatException e) {
                break;
            }
        }
    }

    void store() {
        for (int s = 0; s < SLOTS; s++) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < len[s] * 2; i++) b.append(i == 0 ? "" : ",").append(song[s][i]);
            g.extra.put("musica" + s, b.toString());
        }
    }

    public void hit(int k) {
        if (k < 0 || k >= KEYS) return;
        glow[k] = 1;
        g.sfx(Audio.NOTE + inst * 8 + k);
        if (!recording) return;
        if (len[slot] == 0) clock = 0; // a musica comeca na primeira nota
        song[slot][len[slot] * 2] = (int) (clock * 1000);
        song[slot][len[slot] * 2 + 1] = inst * 8 + k;
        if (++len[slot] >= MAX) stop();
    }

    public void record() {
        if (recording) {
            stop();
            return;
        }
        stop();
        len[slot] = 0;
        recording = true;
        clock = 0;
    }

    public void play() {
        boolean was = playing;
        stop();
        if (was || len[slot] == 0) return;
        playing = true;
        clock = 0;
        next = 0;
    }

    public void stop() {
        if (recording) {
            recording = false;
            store();
        }
        playing = false;
    }

    public void nextSlot() {
        stop();
        slot = (slot + 1) % SLOTS;
    }

    void tick(float dt) {
        for (int i = 0; i < KEYS; i++) if (glow[i] > 0) glow[i] = Math.max(0, glow[i] - dt * 3);
        if (recording || playing) clock += dt;
        if (recording && len[slot] > 0 && clock > 120) stop();
        while (playing && next < len[slot] && song[slot][next * 2] <= clock * 1000) {
            int v = song[slot][next * 2 + 1];
            g.sfx(Audio.NOTE + v);
            if (v / 8 == inst) glow[v % 8] = 1;
            next++;
        }
        if (playing && next >= len[slot]) playing = false;
    }
}
