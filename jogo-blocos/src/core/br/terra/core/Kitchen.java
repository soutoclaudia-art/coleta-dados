package br.terra.core;

import java.util.ArrayList;
import java.util.Arrays;

/** 4.4: panelao. Junta ate 3 ingredientes; cada combinacao de tipos vira um prato. */
public final class Kitchen {
    public static final String[] DISH = {"Salada de frutas", "Sopa de legumes", "Ensopado do campo", "Moqueca", "Hambúrguer", "Pizza caseira", "Panquecas",
            "Bolinho de peixe", "Omelete colorida", "Torta de frutas", "Vitamina", "Pudim", "Gororoba"};
    /** Tipos em ordem alfabetica: C cogumelo, E ovo, F fruta, G grao, L leite, M carne, P peixe, S doce, V legume. */
    private static final String[] KEY = {"FF", "VVV", "CMV", "PVV", "GMV", "GLV", "EGS", "EGP", "CEV", "FGS", "FFL", "ELS"};
    public static final String[] BONUS = {"", "", "força por 40 s", "respira na água por 60 s", "força por 30 s", "anda rápido por 30 s", "anda rápido por 40 s",
            "respira na água por 40 s", "visão noturna por 60 s", "pulo alto por 30 s", "cura 4 de vida", "cura 6 de vida", "enche pouco, mas faz rir"};
    public static final int[] FILL = {8, 10, 12, 12, 12, 12, 9, 10, 10, 10, 8, 9, 3};

    private final Game g;
    public int known;
    /** Ingredientes ja postos na panela (por jogador). */
    public final int[][] pot = new int[2][0];

    Kitchen(Game g) { this.g = g; }

    static char kind(int id) {
        switch (id) {
            case Items.APPLE: case Items.MELON_SLICE: case Items.GOLDEN_APPLE: return 'F';
            case Items.CARROT: case Items.POTATO: case Items.POTATO_BAKED: case Items.CORN_COB: case Items.CORN_ROASTED: case Items.GOLDEN_CARROT: return 'V';
            case Items.MUSHROOM: return 'C';
            case Items.EGG: case Items.FRIED_EGG: return 'E';
            case Items.WHEAT_ITEM: case Items.BREAD: return 'G';
            case Items.BUCKET_MILK: return 'L';
            case Items.MEAT_RAW: case Items.MEAT_COOKED: return 'M';
            case Items.FISH_RAW: case Items.FISH_COOKED: case Items.SALMON_RAW: case Items.SALMON_COOKED: case Items.CRAB_RAW: case Items.CRAB_COOKED: return 'P';
            case Items.SUGAR: case Items.HONEY: return 'S';
        }
        return 0;
    }

    private static final String[] KIND_NAME = {"cogumelo", "ovo", "fruta", "trigo ou pão", "leite", "carne", "peixe", "açúcar ou mel", "legume"};
    private static final String KINDS = "CEFGLMPSV";

    /** Como se faz o prato i. */
    public static String how(int i) {
        if (i >= KEY.length) return "qualquer outra mistura";
        String r = "";
        for (char c : KEY[i].toCharArray()) r += (r.isEmpty() ? "" : " + ") + KIND_NAME[KINDS.indexOf(c)];
        return r;
    }

    public static int dish(int[] items) {
        char[] k = new char[items.length];
        for (int i = 0; i < k.length; i++) k[i] = kind(items[i]);
        Arrays.sort(k);
        String s = new String(k);
        for (int i = 0; i < KEY.length; i++) if (KEY[i].equals(s)) return i;
        return KEY.length;
    }

    public boolean knows(int i) { return (known >> i & 1) != 0; }

    public int count() { return Integer.bitCount(known & 0xFFF); }

    private int inPot(int id) {
        int n = 0;
        for (int q : pot[g.cur]) if (q == id) n++;
        return n;
    }

    /** Ingredientes da mochila que ainda podem ir para a panela. */
    public int[] options() {
        ArrayList<Integer> l = new ArrayList<Integer>();
        for (int i = 0; i < g.inv.size(); i++) {
            int id = g.inv.id[i];
            if (id != 0 && kind(id) != 0 && !l.contains(id) && g.inv.total(id) > inPot(id)) l.add(id);
        }
        int[] r = new int[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return r;
    }

    public void add(int id) {
        int[] o = pot[g.cur];
        if (o.length >= 3) return;
        int[] n = Arrays.copyOf(o, o.length + 1);
        n[o.length] = id;
        pot[g.cur] = n;
        g.sfx(Audio.SPLASH);
    }

    public void empty() { pot[g.cur] = new int[0]; }

    public String cook() {
        int[] o = pot[g.cur];
        if (o.length < 2) return "Ponha 2 ou 3 ingredientes";
        for (int id : o) if (g.inv.total(id) < inPot(id)) {
            empty();
            return "Os ingredientes mudaram. Escolha de novo";
        }
        for (int id : o) {
            g.inv.remove(id, 1);
            if (id == Items.BUCKET_MILK) g.giveOrDrop(Items.BUCKET, 1);
        }
        int d = dish(o);
        boolean fresh = !knows(d);
        known |= 1 << d;
        empty();
        g.giveOrDrop(Items.DISH + d, d == KEY.length ? 1 : 2);
        g.sfx(Audio.CRAFT);
        g.skills.gain(Skills.CARER, fresh ? 8 : 3);
        if (!fresh) return DISH[d] + " pronto!";
        if (d < KEY.length) {
            g.addXp(10);
            g.sfx(Audio.ACHIEVE);
            if (count() == KEY.length) {
                g.giveAll(Items.DIAMOND, 5);
                g.sayAll("Caderno de receitas completo! 5 diamantes para cada um");
            }
        }
        return (d < KEY.length ? "Receita descoberta: " : "Ihh... saiu uma ") + DISH[d] + "!";
    }

    /** Efeito de comer o prato. */
    void eaten(int d) {
        Entity p = g.p;
        switch (d) {
            case 2: p.strength = Math.max(p.strength, 40); break;
            case 3: p.waterBreath = Math.max(p.waterBreath, 60); break;
            case 4: p.strength = Math.max(p.strength, 30); break;
            case 5: p.speedBoost = Math.max(p.speedBoost, 30); break;
            case 6: p.speedBoost = Math.max(p.speedBoost, 40); break;
            case 7: p.waterBreath = Math.max(p.waterBreath, 40); break;
            case 8: p.nightVision = Math.max(p.nightVision, 60); break;
            case 9: p.jumpBoost = Math.max(p.jumpBoost, 30); break;
            case 10: p.health = Math.min(p.maxHealth, p.health + 4); break;
            case 11: p.health = Math.min(p.maxHealth, p.health + 6); break;
            case 12:
                p.emote = 3;
                p.emoteT = 2.5f;
                break;
        }
        g.say("Nham! " + DISH[d] + (BONUS[d].isEmpty() ? "" : ": " + BONUS[d]));
    }
}
