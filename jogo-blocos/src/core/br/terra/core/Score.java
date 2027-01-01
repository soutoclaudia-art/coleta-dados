package br.terra.core;

/**
 * 4.4: partituras do jogo, todas escritas para ele. Cada compasso tem uma letra por colcheia:
 * 1..7 graus da escala, a..g os mesmos uma oitava acima, v w x = 5 6 7 uma oitava abaixo, _ segura, . pausa.
 */
final class Score {
    // jeito do acompanhamento
    static final int ARP = 0, WALTZ = 1, PLUCK = 2, PAD = 3, DRIVE = 4, DROPS = 5, MARCH = 6, PULSE = 7;
    // instrumentos do solo
    static final int PIANO = 4, FLUTE = 5, BOX = 6, STRINGS = 7, MARIMBA = 8;
    private static final int[][] SCALE = {{0, 2, 4, 5, 7, 9, 11}, {0, 2, 3, 5, 7, 8, 10}, {0, 2, 3, 5, 7, 8, 11}};

    final int bpm, key, scale, style, lead, lead2;
    final String form;
    /** Graus dos acordes e melodia das partes A e B. */
    final String[] chords = new String[2];
    final String[][] mel = new String[2][];

    Score(int bpm, int key, int scale, int style, int lead, int lead2, String form, String ca, String ma, String cb, String mb) {
        this.bpm = bpm;
        this.key = key;
        this.scale = scale;
        this.style = style;
        this.lead = lead;
        this.lead2 = lead2;
        this.form = form;
        chords[0] = ca;
        chords[1] = cb;
        mel[0] = ma.split("\\|");
        mel[1] = mb.split("\\|");
    }

    /** Colcheias por compasso. */
    int len() { return mel[0][0].length(); }

    /** Nota midi do grau d (0 = tonica; aceita negativos e maiores que 6). */
    int degree(int d) { return key + SCALE[scale][((d % 7) + 7) % 7] + 12 * Chunk.floorDiv(d, 7); }

    /** Grau (0..13, negativos = oitava abaixo) da letra, ou -99. */
    static int parse(char c) {
        if (c >= '1' && c <= '7') return c - '1';
        if (c >= 'a' && c <= 'g') return c - 'a' + 7;
        if (c >= 'v' && c <= 'x') return c - 'v' - 3;
        return -99;
    }

    /** Quantas colcheias dura a nota que comeca no passo s do compasso. */
    static int hold(String bar, int s) {
        int n = 1;
        while (s + n < bar.length() && bar.charAt(s + n) == '_') n++;
        return n;
    }

    private static final Score[] DAY = {
            new Score(84, 60, 0, ARP, PIANO, FLUTE, "AABA", "15641541",
                    "5_3_5_6_|5_2_.___|3_1_3_5_|6___5_4_|5_3_5_a_|b_7_.5__|6_5_4_2_|1___.___", "63414325",
                    "a___7_6_|7_5_3___|6_6_5_4_|5___.___|6_a_6_5_|5_7_5_3_|4_4_3_2_|5___.___"),
            new Score(96, 55, 0, WALTZ, FLUTE, PIANO, "AABA", "14151451",
                    "3_4_5_|6___5_|3_1_3_|2_____|3_4_5_|a___6_|5_4_2_|1_____", "41254151",
                    "6_a_6_|5_3___|4_3_2_|5_____|6_a_b_|c_a_5_|4_3_2_|1_____"),
            new Score(92, 53, 0, PLUCK, MARIMBA, FLUTE, "AABA", "16451625",
                    "1_3_5_3_|6_5_3_1_|4_6_a_6_|5___2_3_|1_3_5_a_|a_6_5_3_|4_2_3_4_|5___.___", "44112255",
                    "6_.6a_6_|6_5_4___|5_.5a_5_|5_4_3___|4_.46_4_|4_3_2___|5_6_7_b_|b___.___"),
            new Score(70, 62, 0, PAD, PIANO, STRINGS, "ABAB", "13446545",
                    "3___5___|7___5_3_|6___a_6_|5_4_.___|c___a_6_|b___7_5_|6_5_4_3_|2___.___", "45364511",
                    "a_b_c_a_|b_7_5___|5_3_7_5_|6___.3__|4_5_6_a_|7___b___|a_______|.___.___"),
    };
    private static final Score[] NIGHT = {
            new Score(60, 57, 1, ARP, BOX, FLUTE, "ABA", "16371671",
                    "5___3_1_|6___3___|5_3_a_7_|7___4_2_|5___3_1_|6_a_b_c_|b___7___|a___.___", "41674161",
                    "4___6_a_|5___3___|a_6_5_3_|2___.___|4___6_a_|c___a_5_|6_7_a_b_|a___.___"),
            new Score(66, 60, 0, WALTZ, FLUTE, BOX, "ABA", "11414151",
                    "5___3_|5_____|6___a_|5_____|6___4_|5___3_|4_3_2_|1_____", "41412151",
                    "a___6_|5___3_|a___6_|5_____|4_5_6_|5_3_1_|2_3_2_|1_____"),
            new Score(58, 55, 0, PAD, PIANO, FLUTE, "ABA", "16451641",
                    "3___2_1_|3___6___|6_5_4_a_|5___.___|3___5_a_|a_7_6___|6___7_b_|a___.___", "63416345",
                    "c___b_a_|b___7_5_|a_6_4___|5___.___|c_b_a_6_|7_5_3_5_|6___a___|b___.___"),
    };
    private static final Score[] CAVE = {
            new Score(50, 50, 1, DROPS, BOX, FLUTE, "ABA", "11664455",
                    "5_______|3___5___|6_______|a___6___|4_____6_|a_______|b___7___|5_______", "1367", "a_______|7___5___|6___3___|2_______"),
            new Score(48, 52, 1, DROPS, FLUTE, BOX, "ABA", "17651765",
                    "1___3_5_|4___2___|3___1___|v_______|1___3_5_|7___4___|6___5_3_|5_______", "4164", "4___6___|5___3___|3___1___|4_______"),
    };
    private static final Score[] SNOW = {
            new Score(72, 53, 0, ARP, BOX, PIANO, "AABA", "13414325",
                    "5_a_c_b_|b_7_5___|a_6_4_6_|5___.___|6_a_c_a_|7_5_b_7_|a_6_4_2_|5___.___", "64156451",
                    "c_c_b_a_|a_6_4___|5_a_c_5_|b___.___|c_e_c_a_|d_c_a_6_|b_7_5_7_|a___.___"),
            new Score(84, 58, 0, WALTZ, BOX, FLUTE, "AABA", "14511451",
                    "5_a_c_|a___6_|7_b_5_|c_____|5_a_c_|d___a_|b_7_b_|a_____", "63416355",
                    "a_c_a_|7_b_7_|6_a_6_|5_____|c_a_6_|b_7_5_|7_b_d_|b_____"),
    };
    private static final Score[] ABYSS = {
            new Score(58, 52, 1, DROPS, STRINGS, PIANO, "ABA", "16171651",
                    "1_1_3_1_|6___5_3_|1_1_3_5_|4___2___|1_3_5_a_|a_6_3_6_|5_4_3_2_|1___.___", "4165", "4_6_a_6_|5_3_1___|6_5_3_1_|2___.___"),
            new Score(76, 50, 2, DRIVE, STRINGS, FLUTE, "ABA", "11661155",
                    "1___5___|3_2_1___|6___5___|4_3_1___|1_3_5_a_|a___5___|7_5_4_2_|5___.___", "4155", "6_4_a_6_|5___3___|2_5_7_b_|7___.___"),
    };
    private static final Score[] DESERT = {
            new Score(88, 50, 2, PLUCK, FLUTE, MARIMBA, "AABA", "11415511",
                    "5_6_5_4_|3_4_5___|6_5_4_3_|5___.___|7_b_7_6_|5_4_3_2_|1_3_2_1_|1___.___", "44115511",
                    "4_6_a_6_|6_5_4___|3_5_a_5_|5_4_3___|2_5_7_b_|a_7_6_7_|a_______|.___.___"),
            new Score(72, 52, 2, DROPS, FLUTE, STRINGS, "ABA", "1451", "1_2_3_5_|6_5_4___|5_4_2_7_|a___.___", "4451", "a_b_a_6_|4_5_6___|7_6_5_4_|3_2_1___"),
    };
    private static final Score[] SAVANNA = {
            new Score(104, 55, 0, PULSE, MARIMBA, FLUTE, "AABA", "14151451",
                    "5_5_6_5_|a_6_4___|5_5_6_5_|3_2_.___|5_5_6_a_|c_a_6_4_|5_7_b_7_|a___.___", "41454151",
                    "6_.6a_a_|5_.53___|6_.6a_c_|b___7_5_|6_.6a_a_|5_.53_5_|4_2_5_7_|a___.___"),
            new Score(92, 57, 0, PULSE, FLUTE, MARIMBA, "ABAB", "1614", "3_5_6_5_|a___6_3_|5_3_1_3_|4_6_.___", "2541", "6_4_2_4_|5_7_b___|a_6_4_6_|5_3_1___"),
    };
    private static final Score[] SWAMP = {
            new Score(76, 55, 1, PLUCK, FLUTE, MARIMBA, "AABA", "14151451",
                    "1_.3_.5_|4_.6_.4_|5_3_1_3_|2___.___|1_.3_.5_|a_6_4_6_|5_4_3_2_|1___.___", "6345", "6_.3_.6_|7_5_3___|6_4_1_4_|5___2___"),
    };
    private static final Score[] SEA = {
            new Score(60, 51, 0, PAD, BOX, FLUTE, "ABA", "16462455",
                    "5_____3_|a_______|6___a___|c_______|b___a_6_|a___6_4_|5_______|7___5___", "4321", "a___6_4_|7___5_3_|6___4_2_|5_______"),
            new Score(54, 56, 0, PAD, FLUTE, BOX, "ABA", "1415", "3_____5_|6___a___|5_____3_|2_______", "6425", "a_____6_|a___4___|4___6___|7___5___"),
    };
    private static final Score[] VILLAGE = {
            new Score(112, 57, 0, MARCH, FLUTE, MARIMBA, "AABA", "11415151",
                    "1_3_5_3_|a___5___|6_4_a_6_|5___3___|2_4_5_7_|a_5_3_5_|4_3_2_5_|1___.___", "41254151",
                    "6_6_a_6_|5_3_5___|4_4_6_4_|2_5_.___|6_6_a_c_|b_a_5_3_|4_5_6_7_|a___.___"),
            new Score(100, 53, 0, WALTZ, PIANO, FLUTE, "AABA", "14511451",
                    "1_3_5_|6_a_6_|7_5_2_|3_____|1_3_5_|a_6_4_|5_4_2_|1_____", "41524151", "a_a_6_|5___3_|4_5_7_|6_4___|a_a_c_|b_a_5_|7_5_7_|a_____"),
    };
    private static final Score[] RAIN = {
            new Score(66, 53, 0, DROPS, PIANO, BOX, "ABA", "64156451",
                    "a_.5_.3_|6_.4_.1_|5_.3_.1_|2___.___|a_.6_.3_|4_.6_.a_|7_.5_.2_|1___.___", "4361", "6_.a_.6_|7_.5_.3_|a_.6_.3_|5___.___"),
            new Score(62, 50, 1, ARP, PIANO, FLUTE, "ABA", "1637", "5_3_1_3_|6___1_3_|5___7_5_|4_2_.___", "4167", "6_4_6_a_|5___3___|a_6_3_6_|7___.___"),
    };
    private static final Score[] SKY = {
            new Score(76, 50, 0, PAD, FLUTE, BOX, "ABAB", "45364511",
                    "1_4_6_a_|b___7_5_|7___5_3_|6___.___|6_a_d_c_|b_7_b_d_|c_______|a___5___", "4156", "a_c_d_c_|c_a_5___|b_7_5_7_|a_6_3___"),
    };
    private static final Score[] VOLCANO = {
            new Score(84, 48, 1, DRIVE, STRINGS, PIANO, "AABA", "11671165",
                    "1_1_3_4_|5___3___|6_6_5_3_|4___2___|1_3_5_a_|a___5___|6_5_3_6_|5___.___", "4671", "4_6_a_6_|6_5_3___|7_4_2_4_|5_3_1___"),
    };
    private static final Score[] BOSS = {
            new Score(132, 50, 1, DRIVE, STRINGS, FLUTE, "AABA", "11671145",
                    "1_1_3_1_|5_4_3___|6_6_5_3_|4_2_7_2_|1_1_3_5_|a_7_5___|6_4_a_6_|5_7_b___", "66774455",
                    "a_6_3_6_|a___6___|b_7_4_7_|b___7___|a_6_4_6_|d_c_a___|b_7_5_7_|b___.___"),
    };
    private static final Score[] GAME = {
            new Score(138, 60, 0, MARCH, MARIMBA, FLUTE, "AABA", "14511451",
                    "5_3_1_3_|4_6_a___|7_5_2_5_|5_3_1___|5_3_1_3_|4_6_a_6_|7_5_b_7_|a___.___", "44112255",
                    "a_6_a_6_|a_6_4___|5_3_5_3_|5_3_1___|6_4_6_4_|6_4_2___|5_6_7_b_|7___5___"),
    };
    private static final Score[] TITLE = {
            new Score(80, 55, 0, PAD, FLUTE, PIANO, "AABA", "15634145",
                    "5___a_b_|b___7___|a___6_a_|c_b_7___|a_c_d_c_|c_a_5___|6_a_b_a_|b___.___", "64156451",
                    "c___b_a_|a___6___|5_a_c_a_|b___.___|c_e_c_a_|a_6_4_6_|7___b___|a___.___"),
    };

    /** Lugares: 0 campo, 1 caverna, 2 neve, 3 Abismo, 4 deserto, 5 savana, 6 pantano, 7 embaixo d'agua, 8 vila, 9 chuva, 10 ceu, 11 vulcao, 12 chefe, 13 minijogo, 14 abertura. */
    static final int PLACES = 15, BOSS_FIGHT = 12, MINIGAME = 13, MENU = 14;

    static Score[] pool(int place, boolean night) {
        switch (place) {
            case 1: return CAVE;
            case 2: return SNOW;
            case 3: return ABYSS;
            case 4: return DESERT;
            case 5: return SAVANNA;
            case 6: return SWAMP;
            case 7: return SEA;
            case 8: return VILLAGE;
            case 9: return RAIN;
            case 10: return SKY;
            case 11: return VOLCANO;
            case 12: return BOSS;
            case 13: return GAME;
            case 14: return TITLE;
        }
        return night ? NIGHT : DAY;
    }

    /** Discos da caixa de musica, na ordem de Items.DISC_NAME. */
    static final Score[] DISCS = {
            new Score(108, 60, 0, WALTZ, PIANO, BOX, "AABA", "16451641",
                    "5_3_5_|a___6_|6_5_4_|2___5_|5_3_5_|c___a_|6_7_b_|a_____", "36253625", "7_5_7_|a_6_3_|4_6_a_|7___5_|b_7_5_|c_a_6_|a_6_4_|5_____"),
            new Score(66, 57, 1, DROPS, PIANO, FLUTE, "ABA", "16351671",
                    "5_.3_.1_|3_.6_.3_|7_.5_.3_|2___.___|5_.3_.5_|a_.6_.3_|4_.7_.b_|a___.___", "4163", "a_6_4___|5_3_1___|6_a_c___|b_7_5___"),
            new Score(120, 55, 0, PULSE, MARIMBA, FLUTE, "AABAB", "14551455",
                    "1_35_.31|4_6a_.64|5_7b_.75|5_.5_4_2|1_35_.5a|a_6c_.a6|7_5b_.75|a___.___", "6415", "a_.a7_6_|6_.64___|5_.53_5_|7_5_2_5_"),
            new Score(92, 50, 2, DRIVE, FLUTE, STRINGS, "AABA", "16415645",
                    "1_3_5_3_|6_5_3___|4_6_a_6_|5_3_1___|2_5_7_5_|6_3_6_a_|a_6_4_6_|7___5___", "4155", "a_.64_6_|5_.31_3_|2_.57_5_|7___b___"),
            new Score(76, 53, 0, ARP, BOX, STRINGS, "ABAB", "13214625",
                    "c_a_5_a_|b_7_3_7_|a_6_4_2_|3___5___|d_c_a_6_|c_b_a___|6_a_d_b_|b___.___", "4361", "a_c_d___|b_7_5___|c_a_6___|5_a_c___"),
    };
}
