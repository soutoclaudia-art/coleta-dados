package br.reino.core;

/**
 * As 8 fases do Reino dos Saltos, montadas por codigo.
 * Legenda: # chao, S pedra, B tijolo, ? cristal (moeda), M cristal (poder), F cristal (pena),
 * L cristal (vida), N tijolo de moedas, = tabua, c nuvem, I gelo, C castelo, ~ lava/lama,
 * ^ espinhos, J mola, o moeda, E estrela, K bandeira do meio, G chegada, P inicio, h/v plataforma,
 * a bolota, s caracol, b abelha, e espinhudo, m morcego, R Rei Corvo, | inicio da arena.
 */
public final class Levels {
    public static final int COUNT = 8;
    public static final String[] NAMES = {
        "Campo Florido", "Colinas Ventosas", "Caverna de Cristal", "Ponte das Nuvens",
        "Floresta das Abelhas", "Pântano Sombrio", "Torre de Gelo", "Castelo do Rei Corvo"
    };
    public static final int[] THEME = {0, 1, 2, 3, 4, 5, 6, 7};
    public static final int[] MUSIC = {Audio.M_FIELD, Audio.M_FOREST, Audio.M_CAVE, Audio.M_SKY,
        Audio.M_FIELD, Audio.M_SWAMP, Audio.M_ICE, Audio.M_CASTLE};

    private static final class LB {
        final int w, h;
        final char[] t;

        LB(int w, int h) {
            this.w = w;
            this.h = h;
            t = new char[w * h];
            java.util.Arrays.fill(t, '.');
        }

        void set(int x, int y, char c) {
            if (x >= 0 && x < w && y >= 0 && y < h) t[y * w + x] = c;
        }

        void fill(int x0, int y0, int x1, int y1, char c) {
            for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) set(x, y, c);
        }

        /** Chao de x0 a x1 com topo na linha top (padrao 13). */
        void g(int x0, int x1, int top) { fill(x0, top, x1, h - 1, '#'); }

        void g(int x0, int x1) { g(x0, x1, h - 2); }

        void row(int x, int y, String s) {
            for (int i = 0; i < s.length(); i++) if (s.charAt(i) != ' ') set(x + i, y, s.charAt(i));
        }

        /** Escada subindo para a direita com n degraus. */
        void stairsUp(int x, int n, char c) {
            for (int i = 0; i < n; i++) fill(x + i, h - 3 - i, x + i, h - 3, c);
        }

        void stairsDown(int x, int n, char c) {
            for (int i = 0; i < n; i++) fill(x + i, h - 3 - (n - 1 - i), x + i, h - 3, c);
        }
    }

    public static Level make(int i) {
        LB b;
        switch (i) {
            case 0: b = campo(); break;
            case 1: b = colinas(); break;
            case 2: b = caverna(); break;
            case 3: b = nuvens(); break;
            case 4: b = floresta(); break;
            case 5: b = pantano(); break;
            case 6: b = torre(); break;
            default: b = castelo();
        }
        Level l = new Level(i, NAMES[i], THEME[i], b.w, b.h, b.t);
        l.music = MUSIC[i];
        return l;
    }

    // ------------------------------------------------------------------ 1
    private static LB campo() {
        LB b = new LB(212, 15);
        b.g(0, 46);
        b.set(3, 12, 'P');
        b.set(12, 9, '?');
        b.row(17, 9, "B?BMB");
        b.set(19, 5, '?');
        b.set(24, 12, 'a');
        b.fill(28, 11, 29, 12, 'S');
        b.set(34, 12, 'a');
        b.set(37, 12, 'a');
        b.fill(40, 10, 41, 12, 'S');
        b.row(43, 8, "ooo");
        b.g(50, 90);
        b.row(52, 9, "?B?");
        b.set(53, 5, 'E');
        b.set(58, 12, 's');
        b.row(62, 10, "====");
        b.row(66, 7, "====");
        b.row(67, 6, "ooo");
        b.set(70, 12, 'a');
        b.set(72, 12, 'a');
        b.set(78, 12, 'K');
        b.set(84, 12, 'J');
        b.row(83, 3, "ooo");
        b.g(94, 103);
        b.fill(100, 12, 103, 12, 'S');
        b.fill(101, 11, 103, 11, 'S');
        b.fill(102, 10, 103, 10, 'S');
        b.fill(103, 9, 103, 9, 'S');
        b.g(106, 140);
        b.fill(106, 9, 106, 12, 'S');
        b.fill(107, 10, 107, 12, 'S');
        b.fill(108, 11, 108, 12, 'S');
        b.fill(109, 12, 109, 12, 'S');
        b.row(114, 9, "?F?");
        b.set(118, 7, 'b');
        b.set(122, 12, 'a');
        b.set(124, 12, 'a');
        b.row(126, 8, "BBBNBBB");
        b.set(129, 5, 'E');
        b.set(133, 12, 'a');
        b.row(142, 11, "==");
        b.g(145, 211);
        b.set(150, 12, 's');
        b.set(156, 12, 'a');
        b.set(158, 12, 'J');
        b.row(159, 6, "=====");
        b.set(161, 5, 'E');
        b.row(168, 9, "?L?");
        b.row(172, 12, "oooo");
        b.stairsUp(176, 8, 'S');
        b.row(186, 6, "ooo");
        b.set(195, 12, 'G');
        return b;
    }

    // ------------------------------------------------------------------ 2
    private static LB colinas() {
        LB b = new LB(222, 15);
        b.g(0, 30);
        b.set(2, 12, 'P');
        b.g(12, 18, 11);
        b.g(19, 24, 9);
        b.row(6, 9, "B?MB");
        b.set(16, 10, 'a');
        b.set(22, 8, 'a');
        b.g(34, 60);
        b.row(36, 10, "=====");
        b.set(38, 9, 's');
        b.row(44, 9, "???");
        b.set(48, 12, 'e');
        b.set(52, 12, 'J');
        b.row(50, 4, "=====");
        b.set(52, 3, 'E');
        b.set(55, 12, 'a');
        b.set(57, 12, 'a');
        b.g(65, 100);
        b.g(70, 76, 10);
        b.g(77, 82, 8);
        b.set(79, 7, 's');
        b.row(71, 6, "ooo");
        b.set(86, 12, 'K');
        b.row(90, 9, "B?B?B");
        b.set(95, 12, 'e');
        b.g(104, 108, 11);
        b.g(112, 150);
        b.row(116, 9, "====");
        b.row(120, 6, "====");
        b.set(122, 5, 'E');
        b.set(126, 12, 'a');
        b.set(128, 12, 'a');
        b.set(130, 12, 'a');
        b.row(134, 9, "?L?");
        b.set(140, 12, 's');
        b.row(153, 11, "==");
        b.g(156, 221);
        b.row(160, 9, "?M?");
        b.row(165, 9, "BBBBB");
        b.set(167, 5, 'E');
        b.set(170, 12, 'e');
        b.set(174, 12, 'e');
        b.set(178, 7, 'b');
        b.stairsUp(185, 6, 'S');
        b.set(205, 12, 'G');
        return b;
    }

    // ------------------------------------------------------------------ 3
    private static LB caverna() {
        LB b = new LB(205, 15);
        b.fill(0, 0, 204, 1, '#');
        b.g(0, 40);
        b.set(2, 12, 'P');
        b.fill(14, 2, 24, 5, '#');
        b.set(18, 6, 'm');
        b.row(26, 9, "?M?");
        b.set(30, 12, 'a');
        b.set(33, 12, 'a');
        b.g(44, 80);
        b.fill(50, 10, 51, 12, 'S');
        b.fill(58, 10, 59, 12, 'S');
        b.set(55, 2, 'm');
        b.row(62, 9, "=====");
        b.set(64, 4, 'E');
        b.set(70, 12, 's');
        b.set(74, 2, 'm');
        b.set(78, 12, 'K');
        b.g(84, 130);
        b.fill(90, 2, 110, 8, '#');
        b.row(92, 11, "oooooooooo");
        b.set(100, 12, 'e');
        b.row(112, 9, "BNB");
        b.fill(116, 9, 120, 9, 'S');
        b.set(118, 5, 'E');
        b.set(124, 2, 'm');
        b.set(126, 12, 'a');
        b.g(134, 162);
        b.fill(140, 11, 141, 12, 'S');
        b.fill(145, 10, 146, 12, 'S');
        b.fill(150, 8, 151, 12, 'S');
        b.set(150, 4, 'E');
        b.set(158, 2, 'm');
        b.g(166, 204);
        b.row(172, 9, "?F?");
        b.set(178, 12, 'a');
        b.set(182, 12, 's');
        b.set(192, 12, 'G');
        return b;
    }

    // ------------------------------------------------------------------ 4
    private static LB nuvens() {
        LB b = new LB(222, 15);
        b.g(0, 14);
        b.set(2, 12, 'P');
        b.row(16, 11, "cccc");
        b.row(22, 9, "cccc");
        b.row(28, 11, "ccccc");
        b.row(23, 5, "?M?");
        b.set(30, 7, 'b');
        b.set(35, 10, 'h');
        b.g(44, 56, 12);
        b.set(50, 11, 'a');
        b.set(59, 11, 'v');
        b.row(63, 7, "cccccc");
        b.set(66, 3, 'E');
        b.set(68, 4, 'b');
        b.set(74, 7, 'b');
        b.row(70, 10, "cccc");
        b.row(77, 12, "ccccc");
        b.set(79, 11, 'K');
        b.set(83, 11, 'h');
        b.g(92, 110);
        b.set(100, 12, 's');
        b.row(98, 9, "B?B");
        b.row(113, 10, "ccc");
        b.row(118, 8, "ccc");
        b.row(123, 6, "ccc");
        b.set(124, 2, 'E');
        b.row(128, 9, "cccc");
        b.set(132, 6, 'b');
        b.set(136, 11, 'v');
        b.g(141, 160);
        b.set(150, 12, 'e');
        b.row(146, 9, "?L?");
        b.row(163, 11, "cccc");
        b.row(169, 11, "cccc");
        b.set(167, 7, 'b');
        b.set(176, 11, 'h');
        b.g(184, 221);
        b.row(188, 10, "BBB");
        b.set(189, 6, 'E');
        b.row(194, 9, "?F?");
        b.set(208, 12, 'G');
        return b;
    }

    // ------------------------------------------------------------------ 5
    private static LB floresta() {
        LB b = new LB(222, 15);
        b.g(0, 31);
        b.set(2, 12, 'P');
        b.row(10, 9, "======");
        b.row(14, 6, "=====");
        b.set(18, 4, 'b');
        b.row(20, 9, "?M?");
        b.set(24, 12, 'a');
        b.set(27, 12, 'a');
        b.g(35, 43);
        b.row(36, 10, "====");
        b.set(40, 7, 'b');
        b.g(47, 80);
        b.row(49, 10, "========");
        b.fill(52, 11, 53, 12, 'S');
        b.set(52, 6, 'E');
        b.set(58, 6, 'b');
        b.set(64, 8, 'b');
        b.set(60, 12, 'a');
        b.set(66, 12, 's');
        b.row(70, 9, "B?B");
        b.set(76, 12, 'K');
        b.g(84, 120);
        b.row(85, 10, "========");
        b.fill(88, 11, 89, 12, 'S');
        b.row(95, 7, "========");
        b.fill(98, 8, 99, 12, 'S');
        b.set(98, 3, 'E');
        b.set(104, 7, 'b');
        b.set(108, 9, 'b');
        b.set(112, 12, 'e');
        b.row(114, 9, "?F?");
        b.g(125, 170);
        b.set(130, 12, 's');
        b.set(134, 12, 'a');
        b.set(136, 12, 'a');
        b.set(140, 6, 'b');
        b.set(146, 8, 'b');
        b.set(152, 5, 'b');
        b.row(156, 9, "NBB");
        b.set(164, 12, 'J');
        b.row(162, 3, "=====");
        b.set(165, 2, 'E');
        b.g(174, 221);
        b.set(180, 12, 'e');
        b.set(184, 12, 'a');
        b.stairsUp(190, 6, 'S');
        b.set(206, 12, 'G');
        return b;
    }

    // ------------------------------------------------------------------ 6
    private static LB pantano() {
        LB b = new LB(222, 15);
        b.g(0, 20);
        b.set(2, 12, 'P');
        b.fill(21, 13, 27, 14, '~');
        b.row(23, 11, "===");
        b.g(28, 45);
        b.set(34, 12, 's');
        b.row(38, 9, "?M?");
        b.fill(46, 13, 55, 14, '~');
        b.row(48, 11, "===");
        b.row(52, 9, "===");
        b.set(51, 5, 'b');
        b.g(56, 75);
        b.set(60, 12, 'e');
        b.set(64, 12, 'a');
        b.set(66, 12, 'a');
        b.set(70, 12, 'J');
        b.row(68, 4, "=====");
        b.set(70, 3, 'E');
        b.fill(76, 13, 83, 14, '~');
        b.row(78, 10, "====");
        b.g(84, 110);
        b.set(88, 12, 'K');
        b.row(92, 9, "B?B?B");
        b.set(96, 12, 'e');
        b.set(102, 12, 's');
        b.fill(111, 13, 124, 14, '~');
        b.set(112, 11, 'h');
        b.row(121, 10, "===");
        b.set(122, 6, 'E');
        b.g(125, 160);
        b.set(130, 12, 'a');
        b.set(134, 12, 'e');
        b.set(138, 12, 'a');
        b.row(140, 9, "?L?");
        b.set(146, 7, 'b');
        b.set(150, 9, 'b');
        b.fill(161, 13, 170, 14, '~');
        b.row(162, 11, "==");
        b.row(166, 9, "==");
        b.g(171, 221);
        b.set(176, 12, 's');
        b.set(180, 12, 'e');
        b.row(184, 8, "BBBBB");
        b.set(186, 4, 'E');
        b.stairsUp(194, 6, 'S');
        b.set(210, 12, 'G');
        return b;
    }

    // ------------------------------------------------------------------ 7 (subida vertical)
    private static LB torre() {
        int o = 6;
        LB b = new LB(32, 60 + o);
        b.fill(0, 0, 0, b.h - 1, '#');
        b.fill(31, 0, 31, b.h - 1, '#');
        b.g(0, 31, 58 + o);
        b.set(4, 57 + o, 'P');
        b.row(6, 55 + o, "======");
        b.row(14, 52 + o, "======");
        b.row(22, 49 + o, "=====");
        b.set(24, 48 + o, 'e');
        b.row(12, 46 + o, "IIIIII");
        b.row(5, 43 + o, "======");
        b.set(2, 40 + o, 'E');
        b.row(13, 40 + o, "=====");
        b.row(20, 37 + o, "======");
        b.set(26, 31 + o, 'b');
        b.row(26, 34 + o, "====");
        b.set(27, 33 + o, 'K');
        b.row(18, 31 + o, "IIIIII");
        b.row(11, 28 + o, "======");
        b.row(3, 25 + o, "=====");
        b.set(5, 24 + o, 'e');
        b.row(10, 22 + o, "=======");
        b.row(20, 19 + o, "=====");
        b.set(14, 15 + o, 'b');
        b.row(26, 16 + o, "====");
        b.set(29, 12 + o, 'E');
        b.row(17, 13 + o, "IIIIII");
        b.row(8, 10 + o, "======");
        b.row(2, 7 + o, "=====");
        b.set(3, 3 + o, 'E');
        b.fill(9, 5 + o, 30, 5 + o, 'I');
        b.set(23, 4 + o, 'G');
        return b;
    }

    // ------------------------------------------------------------------ 8 (castelo e chefe)
    private static LB castelo() {
        LB b = new LB(200, 15);
        b.fill(0, 0, 199, 1, 'C');
        castleFloor(b, 0, 25);
        b.set(2, 12, 'P');
        b.row(8, 9, "?M?");
        b.set(14, 12, 'a');
        b.set(17, 12, 'a');
        b.fill(26, 13, 32, 14, '~');
        b.fill(29, 10, 30, 10, 'C');
        castleFloor(b, 33, 55);
        b.fill(38, 12, 40, 12, '^');
        b.set(46, 12, 'e');
        b.fill(48, 2, 55, 7, 'C');
        b.fill(56, 13, 70, 14, '~');
        b.set(57, 11, 'h');
        b.fill(63, 10, 64, 14, 'C');
        b.set(65, 11, 'h');
        castleFloor(b, 71, 100);
        b.row(76, 9, "?F?");
        b.set(77, 5, 'E');
        b.fill(82, 12, 84, 12, '^');
        b.set(88, 12, 'a');
        b.set(90, 12, 'a');
        b.set(93, 12, 'e');
        b.set(97, 12, 'K');
        b.fill(101, 13, 108, 14, '~');
        b.fill(104, 10, 105, 14, 'C');
        castleFloor(b, 109, 130);
        b.fill(112, 2, 130, 8, 'C');
        b.fill(114, 12, 116, 12, '^');
        b.set(115, 10, 'E');
        b.set(120, 12, 'e');
        b.set(126, 12, 'e');
        b.fill(131, 13, 140, 14, '~');
        b.set(132, 11, 'h');
        castleFloor(b, 141, 199);
        b.row(143, 9, "?M?");
        b.fill(146, 9, 149, 9, 'C');
        b.set(148, 5, 'E');
        b.set(152, 12, 'a');
        b.set(155, 12, 'a');
        b.set(165, 12, '|');
        b.row(170, 9, "===");
        b.row(183, 9, "===");
        b.fill(192, 2, 199, 12, 'C');
        b.set(186, 12, 'R');
        return b;
    }

    private static void castleFloor(LB b, int x0, int x1) { b.fill(x0, 13, x1, 14, 'C'); }
}
