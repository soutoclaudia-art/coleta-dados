package br.terra.core;

/** 4.4: profissao de cada jogador. Sobe ate o nivel 3 fazendo o que a profissao pede; trocar nao perde o que ja ganhou. */
public final class Skills {
    public static final int NONE = 0, BUILDER = 1, EXPLORER = 2, CARER = 3, FIGHTER = 4;
    public static final String[] NAME = {"Sem profissão", "Construtor", "Explorador", "Cuidador", "Guerreiro"};
    public static final String[] PERK = {"", "alcança mais longe e às vezes não gasta o bloco", "anda mais rápido e se machuca menos em quedas",
            "cura devagar o amigo perto e a comida rende mais", "bate mais forte e leva menos dano"};
    public static final String[] HOW = {"", "coloque blocos", "ande pelo mundo", "cuide de bichos, plante e cozinhe", "vença monstros"};
    private static final int[] NEED = {0, 60, 220};

    private final Game g;
    public final int[] job = new int[2];
    public final int[][] points = new int[2][NAME.length];
    private final double[] lx = new double[2], lz = new double[2], walked = new double[2];

    Skills(Game g) { this.g = g; }

    void load() {
        for (int j = 0; j < 2; j++) {
            job[j] = Math.max(0, Math.min(4, g.extra.num("prof" + j)));
            for (int k = 1; k < 5; k++) points[j][k] = g.extra.num("prof" + j + "." + k);
        }
    }

    void store() {
        for (int j = 0; j < 2; j++) {
            g.extra.put("prof" + j, job[j]);
            for (int k = 1; k < 5; k++) g.extra.put("prof" + j + "." + k, points[j][k]);
        }
    }

    public int level(int j, int k) { return points[j][k] >= NEED[2] ? 3 : points[j][k] >= NEED[1] ? 2 : 1; }

    /** Nivel do jogador ligado se ele tem a profissao k; senao 0. */
    public int has(int k) { return job[g.cur] == k ? level(g.cur, k) : 0; }

    public String progress(int j, int k) {
        int l = level(j, k);
        return l == 3 ? "nível 3 (máximo)" : "nível " + l + ", " + points[j][k] + "/" + NEED[l];
    }

    void gain(int k, int n) {
        int j = g.cur;
        if (job[j] != k || g.parkour) return;
        int was = level(j, k);
        points[j][k] += n;
        if (level(j, k) > was) {
            g.sfx(Audio.LEVEL_UP);
            g.say(NAME[k] + " nível " + level(j, k) + "!");
        }
    }

    void tick(float dt) {
        int j = g.cur;
        double d = Math.hypot(g.p.x - lx[j], g.p.z - lz[j]);
        lx[j] = g.p.x;
        lz[j] = g.p.z;
        if (d < 3) walked[j] += d;
        if (walked[j] > 25) {
            walked[j] = 0;
            gain(EXPLORER, 1);
        }
        int c = has(CARER);
        if (c == 0 || g.players < 2 || g.creative) return;
        Entity o = g.ps[1 - j].e;
        if (!g.playerOut(1 - j) && o.health < 20 && Math.abs(o.x - g.p.x) + Math.abs(o.z - g.p.z) < 7) o.health = Math.min(20, o.health + dt * 0.12f * c);
    }
}
