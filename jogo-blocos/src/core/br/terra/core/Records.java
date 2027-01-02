package br.terra.core;

import java.io.File;

/** 4.4: recordes da familia. Valem para todos os mundos deste aparelho. */
public final class Records {
    public static final int HORSE = 0, PETS = 1, SEEK = 2, CHESTS = 3, SNOW = 4, BOUNCE = 5, ZIP = 6, SALES = 7,
            COASTER = 8, BUMPER = 9, TARGET = 10, RINGS = 11, DEFENCE = 12;
    public static final String[] NAME = {"Corrida de cavalo", "Corrida de bichos", "Achou no esconde-esconde", "Caça ao tesouro", "Guerra de neve",
            "Pulo no trampolim", "Tirolesa mais comprida", "Vendas da lojinha num dia",
            "Montanha-russa", "Bate-bate", "Tiro ao alvo", "Corrida de balão", "Defesa do cristal"};
    private static final boolean[] LOW = {true, true, true, true, true, false, false, false, false, false, false, true, false};
    public static final int TOP = 3;

    /** Nomes dos dois jogadores (ajustes do aparelho). */
    public static final String[] PLAYER = {"Jogador 1", "Jogador 2"};
    private static File dir;
    private static Extras store;

    private final Game g;
    final String[][] who = new String[NAME.length][TOP];
    final float[][] val = new float[NAME.length][TOP];

    Records(Game g) {
        this.g = g;
        if (store == null) store = new Extras(dir, "recordes.txt");
        for (int c = 0; c < NAME.length; c++) for (int i = 0; i < TOP; i++) {
            String[] v = store.get(c + "." + i).split("\\|");
            if (v.length != 2) continue;
            try {
                val[c][i] = Float.parseFloat(v[0]);
                who[c][i] = v[1];
            } catch (NumberFormatException e) {
                who[c][i] = null;
            }
        }
    }

    public static void setDir(File d) {
        dir = d;
        store = null;
    }

    public String who(int c, int i) { return who[c][i]; }

    public static String text(int c, float v) {
        if (c == SALES) return (int) v + ((int) v == 1 ? " venda" : " vendas");
        if (c == BUMPER) return (int) v + ((int) v == 1 ? " batida" : " batidas");
        if (c == TARGET) return (int) v + ((int) v == 1 ? " ponto" : " pontos");
        if (c == DEFENCE) return (int) v + ((int) v == 1 ? " onda" : " ondas");
        String n = String.valueOf(Math.round(v * 10) / 10f).replace('.', ',');
        return n + (LOW[c] ? " s" : " blocos");
    }

    public String value(int c, int i) { return text(c, val[c][i]); }

    /** Anota o resultado; cada nome aparece uma vez por recorde. */
    public boolean submit(int c, int player, float v) {
        if (v <= 0) return false;
        String n = PLAYER[player];
        for (int i = 0; i < TOP; i++) if (n.equals(who[c][i])) {
            if (LOW[c] ? v >= val[c][i] : v <= val[c][i]) return false;
            for (int k = i; k < TOP - 1; k++) { who[c][k] = who[c][k + 1]; val[c][k] = val[c][k + 1]; }
            who[c][TOP - 1] = null;
        }
        int at = 0;
        while (at < TOP && who[c][at] != null && (LOW[c] ? val[c][at] <= v : val[c][at] >= v)) at++;
        if (at >= TOP) return false;
        for (int k = TOP - 1; k > at; k--) { who[c][k] = who[c][k - 1]; val[c][k] = val[c][k - 1]; }
        who[c][at] = n;
        val[c][at] = v;
        for (int i = 0; i < TOP; i++) store.put(c + "." + i, who[c][i] == null ? "" : val[c][i] + "|" + who[c][i]);
        store.save();
        if (at == 0) {
            g.sayAll("Novo recorde de " + n + "! " + NAME[c] + ": " + text(c, v));
            g.sfx(Audio.ACHIEVE);
        }
        return at == 0;
    }

    /** Quem tem mais primeiros lugares (para o trofeu). */
    public String champion() {
        String best = null;
        int top = 0;
        for (int c = 0; c < NAME.length; c++) {
            if (who[c][0] == null) continue;
            int n = 0;
            for (int k = 0; k < NAME.length; k++) if (who[c][0].equals(who[k][0])) n++;
            if (n > top) {
                top = n;
                best = who[c][0];
            }
        }
        return best == null ? "Nenhum recorde ainda. Joguem um minijogo!" : "Campeão da família: " + best + " (" + top + (top == 1 ? " recorde)" : " recordes)");
    }
}
