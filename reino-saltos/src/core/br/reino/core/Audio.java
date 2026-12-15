package br.reino.core;

import java.util.Random;

/**
 * Sintetizador do jogo: efeitos sonoros e musicas proprias (compostas para o jogo e tocadas
 * nota a nota). Nenhum arquivo de audio.
 */
public final class Audio {
    public static final int RATE = 22050;
    public static final int JUMP = 1, JUMP_BIG = 2, COIN = 3, STOMP = 4, KICK = 5, BUMP = 6, BREAK = 7, SPROUT = 8,
            POWER = 9, HURT = 10, DIE = 11, FIRE = 12, SPRING = 13, ONEUP = 14, STAR = 15, CHECK = 16, GOAL = 17,
            POP = 18, BAT = 19, BOSS_HIT = 20, BOSS_JUMP = 21, BOSS_THROW = 22, BOSS_DOWN = 23, BOSS_START = 24,
            MENU_MOVE = 25, MENU_OK = 26, PAUSE = 27, MAP_STEP = 28, ENTER = 29, SPIN = 30, PMETER = 31, PICKUP = 32;

    public static final int M_NONE = -1, M_TITLE = 0, M_MAP = 1, M_FIELD = 2, M_CAVE = 3, M_SKY = 4, M_SWAMP = 5,
            M_ICE = 6, M_CASTLE = 7, M_BOSS = 8, M_CLEAR = 9, M_DIE = 10, M_GAMEOVER = 11, M_ENDING = 12, M_FOREST = 13;

    public volatile boolean musicOn = true, soundsOn = true;
    private volatile int wantSong = M_NONE;
    private int song = M_NONE;
    public volatile float tempo = 1f;

    private static final int MAXV = 28;
    private static final int SINE = 0, TRI = 1, SQUARE = 2, NOISE = 3, PULSE = 4, PIANO = 5;
    private final float[] freq = new float[MAXV], phase = new float[MAXV], amp = new float[MAXV], decay = new float[MAXV],
            slide = new float[MAXV], t = new float[MAXV], dur = new float[MAXV], attack = new float[MAXV],
            delay = new float[MAXV], lp = new float[MAXV], vib = new float[MAXV];
    private final int[] wave = new int[MAXV];
    private final boolean[] on = new boolean[MAXV], isMusic = new boolean[MAXV];
    private final Random rnd = new Random(7);
    private static final float[] SIN = new float[1024];

    static {
        for (int i = 0; i < 1024; i++) SIN[i] = (float) Math.sin(i * Math.PI * 2 / 1024);
    }

    private static float midi(float m) { return (float) (440.0 * Math.pow(2, (m - 69) / 12.0)); }

    private synchronized void voice(int w, float f, float a, float dec, float sl, float d, float att, float del, boolean music, float vb) {
        int best = -1;
        for (int i = 0; i < MAXV; i++)
            if (!on[i]) {
                best = i;
                break;
            }
        if (best < 0) {
            float min = Float.MAX_VALUE;
            for (int i = 0; i < MAXV; i++)
                if (isMusic[i] == music && amp[i] < min) {
                    min = amp[i];
                    best = i;
                }
            if (best < 0) best = 0;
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
        vib[i] = vb;
    }

    private void sfxv(int w, float f, float a, float dec, float sl, float d, float del) {
        voice(w, f, a, dec, sl, d, 0.002f, del, false, 0);
    }

    private void arp(int w, float a, float step, float len, int... notes) {
        for (int k = 0; k < notes.length; k++) sfxv(w, midi(notes[k]), a, 4, 0, len, k * step);
    }

    public void play(int id) {
        if (!soundsOn) return;
        switch (id) {
            case JUMP: sfxv(PULSE, 330, 0.18f, 6, 1.9f, 0.2f, 0); break;
            case JUMP_BIG: sfxv(PULSE, 250, 0.2f, 6, 1.7f, 0.22f, 0); break;
            case COIN:
                sfxv(SQUARE, midi(83), 0.13f, 3, 0, 0.07f, 0);
                sfxv(SQUARE, midi(88), 0.13f, 5, 0, 0.35f, 0.07f);
                break;
            case STOMP:
                sfxv(SQUARE, 520, 0.2f, 14, -3, 0.14f, 0);
                sfxv(NOISE, 0, 0.12f, 30, 0, 0.06f, 0);
                break;
            case KICK:
                sfxv(SQUARE, 700, 0.15f, 20, -2, 0.1f, 0);
                sfxv(NOISE, 0, 0.2f, 25, 0, 0.08f, 0);
                break;
            case BUMP:
                sfxv(TRI, 140, 0.35f, 18, -1.5f, 0.14f, 0);
                break;
            case BREAK:
                sfxv(NOISE, 0, 0.4f, 9, 0, 0.35f, 0);
                sfxv(SQUARE, 200, 0.12f, 15, -3, 0.12f, 0);
                break;
            case SPROUT:
                for (int k = 0; k < 8; k++) sfxv(SQUARE, 200 + k * 60, 0.09f, 8, 0, 0.06f, k * 0.05f);
                break;
            case POWER:
                arp(PULSE, 0.13f, 0.06f, 0.12f, 60, 64, 67, 72, 64, 67, 72, 76, 67, 72, 76, 79);
                break;
            case HURT:
                for (int k = 0; k < 4; k++) sfxv(PULSE, 600 - k * 110, 0.15f, 6, 0, 0.08f, k * 0.07f);
                break;
            case DIE:
                arp(PULSE, 0.16f, 0.12f, 0.2f, 71, 77, 77, 77, 76, 74, 72, 64, 64, 60);
                break;
            case FIRE:
                sfxv(NOISE, 0, 0.12f, 18, 0, 0.1f, 0);
                sfxv(SQUARE, 900, 0.08f, 25, -5, 0.08f, 0);
                break;
            case SPRING:
                sfxv(TRI, 180, 0.35f, 4, 2.4f, 0.35f, 0);
                break;
            case SPIN:
                // giro: varias rajadas de ar subindo
                for (int k = 0; k < 4; k++) sfxv(NOISE, 0, 0.1f, 22, 0, 0.07f, k * 0.07f);
                sfxv(PULSE, 280, 0.14f, 5, 1.6f, 0.25f, 0);
                break;
            case PMETER:
                sfxv(SQUARE, midi(79), 0.07f, 10, 0, 0.05f, 0);
                sfxv(SQUARE, midi(84), 0.07f, 10, 0, 0.05f, 0.05f);
                break;
            case PICKUP:
                sfxv(TRI, 300, 0.25f, 14, 1.2f, 0.1f, 0);
                break;
            case ONEUP:
                arp(SQUARE, 0.12f, 0.1f, 0.12f, 76, 79, 88, 84, 86, 91);
                break;
            case STAR:
                arp(PULSE, 0.12f, 0.05f, 0.25f, 84, 88, 91, 96, 91, 96);
                break;
            case CHECK:
                arp(TRI, 0.25f, 0.09f, 0.3f, 67, 72, 76, 79);
                break;
            case GOAL: break; // a fanfarra e musica
            case POP:
                sfxv(SINE, 900, 0.3f, 25, -2, 0.12f, 0);
                break;
            case BAT:
                sfxv(SQUARE, 1400, 0.05f, 10, -1, 0.2f, 0);
                sfxv(SQUARE, 1500, 0.05f, 10, -1, 0.2f, 0.12f);
                break;
            case BOSS_HIT:
                sfxv(NOISE, 0, 0.35f, 6, 0, 0.35f, 0);
                sfxv(SQUARE, 300, 0.2f, 5, -2, 0.4f, 0);
                break;
            case BOSS_JUMP:
                sfxv(TRI, 110, 0.4f, 3, 1.2f, 0.4f, 0);
                break;
            case BOSS_THROW:
                sfxv(NOISE, 0, 0.2f, 8, 0, 0.2f, 0);
                sfxv(SQUARE, 400, 0.08f, 10, 2, 0.15f, 0);
                break;
            case BOSS_DOWN:
                for (int k = 0; k < 6; k++) sfxv(NOISE, 0, 0.35f, 5, 0, 0.3f, k * 0.15f);
                sfxv(TRI, 200, 0.4f, 1, -1, 1.2f, 0);
                break;
            case BOSS_START:
                sfxv(TRI, 80, 0.45f, 1.5f, 0, 0.8f, 0);
                sfxv(NOISE, 0, 0.3f, 4, 0, 0.5f, 0);
                break;
            case MENU_MOVE: sfxv(SQUARE, 880, 0.08f, 30, 0, 0.05f, 0); break;
            case MENU_OK:
                sfxv(SQUARE, 660, 0.1f, 12, 0, 0.08f, 0);
                sfxv(SQUARE, 990, 0.1f, 8, 0, 0.14f, 0.06f);
                break;
            case PAUSE:
                arp(SQUARE, 0.1f, 0.08f, 0.1f, 88, 84, 88, 84);
                break;
            case MAP_STEP: sfxv(TRI, 500, 0.2f, 20, 0, 0.06f, 0); break;
            case ENTER:
                arp(PULSE, 0.12f, 0.07f, 0.15f, 72, 76, 79, 84);
                break;
        }
    }

    // ================================================================== musica
    /**
     * Cada musica: andamento, tonica (MIDI), menor?, acordes (grau por compasso), melodia em graus
     * por colcheia ("1".."7", "+" oitava acima, "-" oitava abaixo, "_" segura, "." pausa).
     */
    private static final class Song {
        final float bpm;
        final int key;
        final boolean minor, loop, drums;
        final int[] chords;
        final String[] mel;
        final int lead, bassStyle;

        Song(float bpm, int key, boolean minor, boolean loop, boolean drums, int lead, int bassStyle, int[] chords, String mel) {
            this.bpm = bpm;
            this.key = key;
            this.minor = minor;
            this.loop = loop;
            this.drums = drums;
            this.lead = lead;
            this.bassStyle = bassStyle;
            this.chords = chords;
            this.mel = mel.trim().split("\\s+");
        }
    }

    private static final int[] MAJ = {0, 2, 4, 5, 7, 9, 11}, MIN = {0, 2, 3, 5, 7, 8, 10};

    private static final Song[] SONGS = new Song[14];

    static {
        // abertura: alegre e convidativa
        SONGS[M_TITLE] = new Song(118, 60, false, true, true, PULSE, 1, new int[]{1, 6, 4, 5, 1, 6, 2, 5},
                "5 _ 3 4 5 _ 1+ _   6 _ 5 4 3 _ . .   4 _ 6 5 4 _ 3 2   3 _ _ _ 5 _ . . "
                        + "5 _ 3 4 5 _ 1+ _   2+ _ 1+ 7 6 _ 5 _   4 3 2 4 7- _ 2 _   1 _ _ _ . . . .");
        // mapa: passeio leve
        SONGS[M_MAP] = new Song(104, 65, false, true, true, TRI, 2, new int[]{1, 4, 1, 5, 6, 4, 2, 5},
                "1 . 3 . 5 _ 3 .   4 . 6 . 1+ _ 6 .   5 . 3 . 1 _ 3 .   2 _ _ _ 7- _ . . "
                        + "3 . 5 . 1+ _ 5 .   4 . 6 . 4 _ 1 .   2 . 4 . 6 _ 5 4   5 _ _ _ . . . .");
        // campo: animada, para correr
        SONGS[M_FIELD] = new Song(150, 60, false, true, true, PULSE, 0, new int[]{1, 1, 4, 5, 1, 6, 4, 5, 6, 4, 1, 5},
                "1 3 5 _ 5 6 5 3   1 3 5 _ 3 _ . .   4 _ 6 _ 1+ _ 6 4   5 _ _ 4 3 _ 2 _ "
                        + "1 3 5 _ 5 6 5 3   1+ 7 6 5 6 _ . .   4 _ 6 5 4 _ 3 2   2 _ 3 _ 5 _ . . "
                        + "6 _ 5 6 1+ _ 6 5   4 _ 3 4 6 _ 4 .   3 4 5 _ 1+ _ 5 3   2 _ _ _ 5- 6- 7- . ");
        // floresta: balanco saltitante
        SONGS[M_FOREST] = new Song(132, 67, false, true, true, SQUARE, 2, new int[]{1, 6, 2, 5, 1, 6, 4, 5},
                "5 . 5 6 5 . 3 .   6 . 6 1+ 6 . 5 .   4 . 4 6 4 . 2 .   5 _ 4 3 2 _ . .  "
                        + "5 . 5 6 5 . 1+ .   6 . 5 4 3 . 1 .   4 . 6 . 2+ _ 1+ 7   1+ _ _ _ . . . .");
        // caverna: misteriosa, com eco
        SONGS[M_CAVE] = new Song(96, 57, true, true, false, TRI, 3, new int[]{1, 6, 1, 5, 4, 6, 4, 5},
                "1 _ . 5 . . 3 .   1 _ . 6- . . . .   1 _ . 5 . . 7 .   6 _ _ 5 _ . . . "
                        + "4 _ . 6 . . 1+ .   3 _ . 1 . . . .   4 _ 3 _ 2 _ 1 _   7- _ _ _ . . . .");
        // nuvens: leve e aerea
        SONGS[M_SKY] = new Song(124, 67, false, true, true, SINE, 1, new int[]{1, 3, 4, 4, 1, 3, 2, 5},
                "3 _ 5 _ 1+ _ 7 _   5 _ _ _ 3 _ . .   4 _ 6 _ 2+ _ 1+ _   6 _ _ _ . . . . "
                        + "3 _ 5 _ 1+ _ 2+ _   3+ _ _ 2+ 1+ _ 5 _   4 _ 6 _ 5 _ 4 _   2 _ _ _ . . . .");
        // pantano: arrastada e esquisita
        SONGS[M_SWAMP] = new Song(108, 62, true, true, true, SQUARE, 3, new int[]{1, 1, 6, 5, 1, 4, 6, 5},
                "1 . 2 . 3 _ . 1   7- _ . . . . . .   6- . 7- . 1 _ 3 .   2 _ _ _ . . . . "
                        + "5 . 4 . 3 _ . 1   4 _ 3 _ 1 _ . .   6- . 1 . 3 . 2 .   1 _ _ _ . . . .");
        // gelo: cristalina
        SONGS[M_ICE] = new Song(116, 64, true, true, true, PIANO, 1, new int[]{1, 6, 3, 7, 1, 4, 6, 5},
                "5 _ 1+ _ 7 _ 5 _   3 _ _ _ 1 _ . .   3 _ 5 _ 4 _ 3 _   2 _ _ _ 7- _ . . "
                        + "5 _ 1+ _ 2+ _ 3+ _   2+ _ 1+ _ 7 _ 5 _   6 _ 5 _ 4 _ 2 _   1 _ _ _ . . . .");
        // castelo: tensa
        SONGS[M_CASTLE] = new Song(128, 60, true, true, true, PULSE, 0, new int[]{1, 1, 6, 6, 4, 4, 5, 5},
                "1 _ 1 2 3 _ 1 _   5 _ 4 3 2 _ . .   6- _ 6- 7- 1 _ 6- _   3 _ 2 1 7- _ . . "
                        + "4 _ 4 5 6 _ 4 _   3 _ 2 1 7- _ 5- _   6- _ 7- _ 1 _ 2 _   5- _ _ _ 5- _ . .");
        // chefe: rapida
        SONGS[M_BOSS] = new Song(170, 57, true, true, true, SQUARE, 0, new int[]{1, 1, 6, 7, 1, 1, 4, 5},
                "1 1 3 1 5 1 3 1   1 1 3 1 6 5 3 2   6- 6- 1 6- 3 6- 1 6-   7- 7- 2 7- 5 4 3 2 "
                        + "1 1 3 1 5 1 3 1   1+ 7 6 5 6 5 3 1   4 4 6 4 1+ 4 6 4   5 _ 7 _ 2+ _ 5 _");
        // fanfarra de chegada
        SONGS[M_CLEAR] = new Song(150, 60, false, false, true, PULSE, 1, new int[]{1, 4, 5, 1},
                "1 3 5 1+ _ 5 1+ _   4 6 1+ 4+ _ 1+ 4+ _   5 7 2+ 5+ _ 2+ 5+ _   1+ _ _ _ _ _ _ _");
        SONGS[M_DIE] = new Song(130, 60, true, false, false, PULSE, 1, new int[]{1, 5},
                "5 _ 4 _ 3 _ 2 _   1 _ _ _ . . . .");
        SONGS[M_GAMEOVER] = new Song(84, 57, true, false, false, TRI, 1, new int[]{1, 4, 5, 1},
                "5 _ 3 _ 1 _ . .   4 _ 2 _ 7- _ . .   5- _ 7- _ 2 _ 4 _   1 _ _ _ _ _ . .");
        SONGS[M_ENDING] = new Song(100, 65, false, true, true, PIANO, 2, new int[]{1, 6, 4, 5, 1, 3, 4, 5},
                "3 _ 4 5 _ 1+ _ .   6 _ 5 4 _ 3 _ .   4 _ 5 6 _ 2+ _ 1+   7 _ _ _ 5 _ . . "
                        + "3 _ 4 5 _ 3+ _ .   2+ _ 1+ 6 _ 5 _ .   4 _ 6 5 _ 4 _ 2   1 _ _ _ . . . .");
    }

    public void music(int id) {
        wantSong = id;
    }

    public int currentSong() { return wantSong; }

    private double clock, nextStep;
    private int step;
    private Song cur;

    private int deg(Song s, String tok) {
        int oct = 0;
        int i = 0;
        char c = tok.charAt(0);
        int d = c - '1';
        for (i = 1; i < tok.length(); i++) {
            if (tok.charAt(i) == '+') oct++;
            else if (tok.charAt(i) == '-') oct--;
        }
        int[] sc = s.minor ? MIN : MAJ;
        return s.key + 12 + sc[d] + oct * 12;
    }

    private int chordRoot(Song s, int degree) {
        int[] sc = s.minor ? MIN : MAJ;
        return s.key + sc[(degree - 1) % 7];
    }

    /** Tercas e quinta do acorde dentro da escala. */
    private int[] chord(Song s, int degree) {
        int[] sc = s.minor ? MIN : MAJ;
        int d = degree - 1;
        int r = sc[d % 7], th = sc[(d + 2) % 7] + ((d + 2) >= 7 ? 12 : 0), fi = sc[(d + 4) % 7] + ((d + 4) >= 7 ? 12 : 0);
        return new int[]{s.key + r, s.key + th, s.key + fi};
    }

    private void sequencer() {
        int want = wantSong;
        if (want != song) {
            song = want;
            cur = want >= 0 ? SONGS[want] : null;
            step = 0;
            nextStep = clock + 0.05;
            for (int i = 0; i < MAXV; i++) if (isMusic[i]) on[i] = false;
        }
        if (cur == null || clock < nextStep) return;
        Song s = cur;
        double eighth = 60.0 / (s.bpm * tempo) / 2;
        nextStep += eighth;
        if (nextStep < clock) nextStep = clock + eighth;
        int len = s.mel.length;
        if (step >= len) {
            if (!s.loop) {
                cur = null;
                return;
            }
            step = 0;
        }
        if (!musicOn) {
            step++;
            return;
        }
        int bar = step / 8, sub = step % 8;
        int degree = s.chords[bar % s.chords.length];
        int root = chordRoot(s, degree);
        int[] ch = chord(s, degree);
        float noteLen = (float) eighth;
        // baixo
        switch (s.bassStyle) {
            case 0: // colcheias alternando fundamental e oitava
                voice(TRI, midi(root - 12 + (sub % 2 == 1 ? 12 : 0)), 0.2f, 3, 0, noteLen * 0.9f, 0.004f, 0, true, 0);
                break;
            case 1: // tempos 1 e 3, quinta no 2 e 4
                if (sub % 2 == 0) voice(TRI, midi(root - 12 + (sub % 4 == 2 ? 7 : 0)), 0.22f, 2.5f, 0, noteLen * 1.8f, 0.004f, 0, true, 0);
                break;
            case 2: // valsa-balanco: baixo + acorde curto
                if (sub % 4 == 0) voice(TRI, midi(root - 12), 0.22f, 2.5f, 0, noteLen * 1.8f, 0.004f, 0, true, 0);
                if (sub % 4 == 2) for (int k = 0; k < 3; k++) voice(PULSE, midi(ch[k]), 0.035f, 8, 0, noteLen * 0.8f, 0.004f, 0, true, 0);
                break;
            default: // notas longas
                if (sub == 0) voice(TRI, midi(root - 12), 0.24f, 0.7f, 0, noteLen * 7.5f, 0.02f, 0, true, 0);
                if (sub == 4) voice(SINE, midi(ch[1]), 0.07f, 1.2f, 0, noteLen * 3.5f, 0.03f, 0, true, 0);
        }
        // bateria
        if (s.drums) {
            if (sub == 0 || sub == 4) voice(SINE, 120, 0.35f, 22, -6, 0.12f, 0.001f, 0, true, 0);
            if (sub == 2 || sub == 6) voice(NOISE, 0, 0.16f, 22, 0, 0.1f, 0.001f, 0, true, 0);
            voice(NOISE, 0, 0.04f, 70, 0, 0.03f, 0.001f, 0, true, 0);
        }
        // melodia
        String tok = s.mel[step];
        char c = tok.charAt(0);
        if (c >= '1' && c <= '7') {
            int hold = 1;
            while (step + hold < len && s.mel[step + hold].equals("_")) hold++;
            int note = deg(s, tok);
            float dl = noteLen * hold;
            switch (s.lead) {
                case PIANO: voice(PIANO, midi(note), 0.13f, 1.2f, 0, Math.max(0.5f, dl * 1.4f), 0.005f, 0, true, 0); break;
                case SINE: voice(SINE, midi(note), 0.14f, 0.8f, 0, dl * 0.95f, 0.01f, 0, true, 5); break;
                case TRI: voice(TRI, midi(note), 0.16f, 1.2f, 0, dl * 0.95f, 0.006f, 0, true, 5); break;
                default: voice(s.lead, midi(note), 0.075f, 1.5f, 0, dl * 0.9f, 0.004f, 0, true, hold > 2 ? 5 : 0);
            }
            if (song == M_CAVE) voice(TRI, midi(note), 0.06f, 1.5f, 0, dl, 0.006f, (float) eighth * 3, true, 0); // eco
        }
        step++;
    }

    public synchronized void render(short[] out, int n) {
        float dt = 1f / RATE;
        for (int k = 0; k < n; k++) {
            if ((k & 31) == 0) sequencer();
            clock += dt;
            float mix = 0;
            for (int i = 0; i < MAXV; i++) {
                if (!on[i]) continue;
                if (delay[i] > 0) {
                    delay[i] -= dt;
                    continue;
                }
                float ti = t[i];
                float env = ti < attack[i] ? ti / attack[i] : (float) Math.exp(-decay[i] * (ti - attack[i]));
                float rel = dur[i] - ti;
                if (rel < 0.02f) env *= Math.max(0, rel / 0.02f);
                float ph = phase[i];
                float v;
                switch (wave[i]) {
                    case SINE: v = SIN[(int) (ph * 1024) & 1023]; break;
                    case TRI: v = ph < 0.5f ? 4 * ph - 1 : 3 - 4 * ph; break;
                    case SQUARE: v = ph < 0.5f ? 0.5f : -0.5f; break;
                    case PULSE: v = ph < 0.25f ? 0.5f : -0.5f; break;
                    case PIANO: {
                        float h2 = (float) Math.exp(-ti * 3), h3 = (float) Math.exp(-ti * 6);
                        v = SIN[(int) (ph * 1024) & 1023] + 0.45f * h2 * SIN[(int) (ph * 2048) & 1023]
                                + 0.2f * h3 * SIN[(int) (ph * 3072) & 1023];
                        v *= 0.75f;
                        break;
                    }
                    default: {
                        float w = rnd.nextFloat() * 2 - 1;
                        lp[i] += (w - lp[i]) * 0.45f;
                        v = lp[i] * 1.5f;
                    }
                }
                mix += v * env * amp[i];
                float f = freq[i];
                if (slide[i] != 0) freq[i] = f * (float) Math.exp(slide[i] * dt);
                float fv = vib[i] > 0 && ti > 0.15f ? f * (1 + 0.006f * SIN[(int) (ti * vib[i] * 1024) & 1023]) : f;
                phase[i] = ph + fv * dt;
                if (phase[i] >= 1) phase[i] -= (int) phase[i];
                t[i] = ti + dt;
                if (t[i] >= dur[i]) on[i] = false;
            }
            float y = mix;
            y = y / (1 + Math.abs(y) * 0.5f);
            int sv = (int) (y * 30000);
            if (sv > 32767) sv = 32767;
            if (sv < -32768) sv = -32768;
            out[k] = (short) sv;
        }
    }
}
