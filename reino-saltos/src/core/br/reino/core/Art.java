package br.reino.core;

/**
 * Toda a arte do jogo, desenhada por codigo em um atlas 512x512 (pixel art 16x16).
 * Nada vem de arquivo: personagens, inimigos, blocos, cenario e letras sao gerados aqui.
 */
public final class Art {
    public static final int SIZE = 512;
    public static final int[] px = new int[SIZE * SIZE]; // ARGB

    // regioes (x, y, largura, altura) de cada sprite
    private static final int MAXR = 900;
    public static final short[] rx = new short[MAXR], ry = new short[MAXR], rw = new short[MAXR], rh = new short[MAXR];
    private static int count, curX, curY, shelfH;

    // ------------------------------------------------------------------ ids
    public static final int HERO = 0, PRINCESS = 1;
    public static final int POSES = 7;
    public static final int P_STAND = 0, P_WALK1 = 1, P_WALK2 = 2, P_JUMP = 3, P_DIE = 4, P_SKID = 5, P_GLIDE = 6;
    /** [quem][pose] pequeno; [quem][paleta 0 normal,1 fogo,2 pena][pose] grande. */
    public static final int[][] small = new int[2][POSES];
    public static final int[][][] big = new int[2][3][POSES];
    public static final int[][] portrait = new int[2][1];

    public static int WHITE, CIRCLE, SHADOW_OVAL;
    public static int[] ground = new int[8], groundTop = new int[8], groundTopL = new int[8], groundTopR = new int[8];
    public static int STONE, BRICK, USED, SEMI, SEMI_L, SEMI_R, CLOUD, ICE, CASTLE, SPIKES, PLATFORM;
    public static int[] crystal = new int[4], lava = new int[2], poison = new int[2], lavaIn = new int[2], poisonIn = new int[2];
    public static int[] spring = new int[2];
    public static int CHECK_POLE, CHECK_FLAG_DOWN, CHECK_FLAG_UP, GOAL_POST, GOAL_TOP, GOAL_BAR;
    public static int[] coin = new int[4];
    public static int STARCOIN, APPLE, FLOWER, FEATHER, HEART, CROWN;
    public static int[] spark = new int[2];
    public static int[] acorn = new int[3]; // anda1, anda2, amassado
    public static int[] snail = new int[2], shell = new int[2];
    public static int[] bee = new int[2], spiky = new int[2], bat = new int[3];
    public static int[] crow = new int[3]; // asas baixas, asas altas, ferido
    public static int CROW_FEATHER, DEBRIS, PUFF, BUBBLE, SPARKLE;
    public static int HILL, CLOUD_BG, BUSH, MOUNTAIN, TREE, STALACTITE, PILLAR, ICEPEAK, REED;
    public static int NODE, NODE_DONE, NODE_LOCK, NODE_CASTLE, ICON_COIN, ICON_STAR, ICON_STAR_EMPTY, ICON_HEART, ARROW;
    public static int BTN_CIRCLE;
    /** Fonte 5x7 em celulas 6x10 (2 linhas de acento em cima, 1 de cedilha embaixo). */
    public static final int[] glyph = new int[128];
    public static final int GW = 6, GH = 10;

    private static boolean built;

    public static int rgb(int r, int g, int b) { return 0xFF000000 | (r << 16) | (g << 8) | b; }

    public static int argb(int a, int r, int g, int b) { return (a << 24) | (r << 16) | (g << 8) | b; }

    static int shade(int c, float f) {
        int a = c >>> 24;
        int r = Math.min(255, Math.max(0, Math.round(((c >> 16) & 255) * f)));
        int g = Math.min(255, Math.max(0, Math.round(((c >> 8) & 255) * f)));
        int b = Math.min(255, Math.max(0, Math.round((c & 255) * f)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int alloc(int w, int h) {
        if (curX + w > SIZE) {
            curX = 0;
            curY += shelfH;
            shelfH = 0;
        }
        if (curY + h > SIZE) throw new IllegalStateException("atlas cheio");
        int id = count++;
        rx[id] = (short) curX;
        ry[id] = (short) curY;
        rw[id] = (short) w;
        rh[id] = (short) h;
        curX += w;
        if (h > shelfH) shelfH = h;
        return id;
    }

    private static void newShelf() {
        if (curX > 0) {
            curX = 0;
            curY += shelfH;
            shelfH = 0;
        }
    }

    // ------------------------------------------------------------------ pintura
    private static int ox, oy, ow, oh;
    private static long seed = 12345;

    private static float rnd() {
        seed = (seed * 6364136223846793005L + 1442695040888963407L);
        return ((seed >>> 33) & 0xFFFFFF) / (float) 0x1000000;
    }

    private static int begin(int w, int h) {
        int id = alloc(w, h);
        ox = rx[id];
        oy = ry[id];
        ow = w;
        oh = h;
        return id;
    }

    private static void p(int x, int y, int c) {
        if (x < 0 || y < 0 || x >= ow || y >= oh) return;
        px[(oy + y) * SIZE + ox + x] = c;
    }

    private static int get(int x, int y) {
        if (x < 0 || y < 0 || x >= ow || y >= oh) return 0;
        return px[(oy + y) * SIZE + ox + x];
    }

    private static void rect(int x0, int y0, int x1, int y1, int c) {
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) p(x, y, c);
    }

    private static void hline(int x0, int x1, int y, int c) { rect(x0, y, x1, y, c); }

    private static void oval(float cx, float cy, float rx2, float ry2, int c) {
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                float dx = (x + 0.5f - cx) / rx2, dy = (y + 0.5f - cy) / ry2;
                if (dx * dx + dy * dy <= 1f) p(x, y, c);
            }
    }

    /** Oval com luz em cima/esquerda e sombra embaixo/direita. */
    private static void ovalShaded(float cx, float cy, float rx2, float ry2, int c) {
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                float dx = (x + 0.5f - cx) / rx2, dy = (y + 0.5f - cy) / ry2;
                float d = dx * dx + dy * dy;
                if (d <= 1f) {
                    float l = 1f - 0.22f * (dx + dy);
                    if (d > 0.72f && dx + dy > 0.2f) l *= 0.82f;
                    p(x, y, shade(c, Math.min(1.25f, l)));
                }
            }
    }

    /** Contorno escuro de 1 pixel em volta do desenho (estilo pixel art classico). */
    private static void outline(int c) {
        int[] copy = new int[ow * oh];
        for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) copy[y * ow + x] = get(x, y);
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                if ((copy[y * ow + x] >>> 24) != 0) continue;
                boolean n = false;
                if (x > 0 && (copy[y * ow + x - 1] >>> 24) > 200) n = true;
                if (x < ow - 1 && (copy[y * ow + x + 1] >>> 24) > 200) n = true;
                if (y > 0 && (copy[(y - 1) * ow + x] >>> 24) > 200) n = true;
                if (y < oh - 1 && (copy[(y + 1) * ow + x] >>> 24) > 200) n = true;
                if (n) p(x, y, c);
            }
    }

    private static final int INK = rgb(34, 22, 38);

    // ------------------------------------------------------------------ construcao
    public static synchronized int[] build() {
        if (built) return px;
        built = true;
        WHITE = begin(4, 4);
        rect(0, 0, 3, 3, 0xFFFFFFFF);
        buildFont();
        newShelf();
        buildTiles();
        newShelf();
        buildItems();
        newShelf();
        buildEnemies();
        newShelf();
        buildPlayers();
        newShelf();
        buildBackground();
        newShelf();
        buildUi();
        return px;
    }

    /** Atlas em bytes RGBA para a textura. */
    public static byte[] rgba() {
        build();
        byte[] out = new byte[SIZE * SIZE * 4];
        for (int i = 0; i < SIZE * SIZE; i++) {
            int c = px[i];
            out[i * 4] = (byte) (c >> 16);
            out[i * 4 + 1] = (byte) (c >> 8);
            out[i * 4 + 2] = (byte) c;
            out[i * 4 + 3] = (byte) (c >>> 24);
        }
        return out;
    }

    // ------------------------------------------------------------------ fonte
    private static final String[] FONT = {
        "A", " ### |#   #|#   #|#####|#   #|#   #|#   #",
        "B", "#### |#   #|#   #|#### |#   #|#   #|#### ",
        "C", " ### |#   #|#    |#    |#    |#   #| ### ",
        "D", "#### |#   #|#   #|#   #|#   #|#   #|#### ",
        "E", "#####|#    |#    |#### |#    |#    |#####",
        "F", "#####|#    |#    |#### |#    |#    |#    ",
        "G", " ### |#   #|#    |# ###|#   #|#   #| ####",
        "H", "#   #|#   #|#   #|#####|#   #|#   #|#   #",
        "I", " ### |  #  |  #  |  #  |  #  |  #  | ### ",
        "J", "  ###|   # |   # |   # |   # |#  # | ##  ",
        "K", "#   #|#  # |# #  |##   |# #  |#  # |#   #",
        "L", "#    |#    |#    |#    |#    |#    |#####",
        "M", "#   #|## ##|# # #|# # #|#   #|#   #|#   #",
        "N", "#   #|#   #|##  #|# # #|#  ##|#   #|#   #",
        "O", " ### |#   #|#   #|#   #|#   #|#   #| ### ",
        "P", "#### |#   #|#   #|#### |#    |#    |#    ",
        "Q", " ### |#   #|#   #|#   #|# # #|#  # | ## #",
        "R", "#### |#   #|#   #|#### |# #  |#  # |#   #",
        "S", " ####|#    |#    | ### |    #|    #|#### ",
        "T", "#####|  #  |  #  |  #  |  #  |  #  |  #  ",
        "U", "#   #|#   #|#   #|#   #|#   #|#   #| ### ",
        "V", "#   #|#   #|#   #|#   #|#   #| # # |  #  ",
        "W", "#   #|#   #|#   #|# # #|# # #|# # #| # # ",
        "X", "#   #|#   #| # # |  #  | # # |#   #|#   #",
        "Y", "#   #|#   #| # # |  #  |  #  |  #  |  #  ",
        "Z", "#####|    #|   # |  #  | #   |#    |#####",
        "0", " ### |#   #|#  ##|# # #|##  #|#   #| ### ",
        "1", "  #  | ##  |  #  |  #  |  #  |  #  | ### ",
        "2", " ### |#   #|    #|   # |  #  | #   |#####",
        "3", "#####|   # |  #  |   # |    #|#   #| ### ",
        "4", "   # |  ## | # # |#  # |#####|   # |   # ",
        "5", "#####|#    |#### |    #|    #|#   #| ### ",
        "6", "  ## | #   |#    |#### |#   #|#   #| ### ",
        "7", "#####|    #|   # |  #  | #   | #   | #   ",
        "8", " ### |#   #|#   #| ### |#   #|#   #| ### ",
        "9", " ### |#   #|#   #| ####|    #|   # | ##  ",
        ".", "     |     |     |     |     | ##  | ##  ",
        ",", "     |     |     |     | ##  |  #  | #   ",
        "!", "  #  |  #  |  #  |  #  |  #  |     |  #  ",
        "?", " ### |#   #|    #|   # |  #  |     |  #  ",
        ":", "     | ##  | ##  |     | ##  | ##  |     ",
        "-", "     |     |     |#####|     |     |     ",
        "+", "     |  #  |  #  |#####|  #  |  #  |     ",
        "'", "  #  |  #  | #   |     |     |     |     ",
        "/", "    #|    #|   # |  #  | #   |#    |#    ",
        "(", "   # |  #  | #   | #   | #   |  #  |   # ",
        ")", " #   |  #  |   # |   # |   # |  #  | #   ",
        "*", "     |#   #| # # |  #  | # # |#   #|     ",
        "<", "   # |  #  | #   |#    | #   |  #  |   # ",
        ">", " #   |  #  |   # |    #|   # |  #  | #   ",
        "%", "##  #|##  #|   # |  #  | #   |#  ##|#  ##",
        "=", "     |     |#####|     |#####|     |     ",
    };

    // acentos: caractere -> letra base + tipo (1 agudo, 2 grave, 3 circunflexo, 4 til, 5 cedilha)
    private static final String ACC = "ÁA1ÀA2ÂA3ÃA4ÉE1ÊE3ÍI1ÓO1ÔO3ÕO4ÚU1ÇC5";

    private static void buildFont() {
        java.util.HashMap<Character, String[]> map = new java.util.HashMap<Character, String[]>();
        for (int i = 0; i < FONT.length; i += 2) map.put(FONT[i].charAt(0), FONT[i + 1].split("\\|"));
        int white = 0xFFFFFFFF;
        glyph[' '] = begin(GW, GH);
        for (int i = 0; i < FONT.length; i += 2) {
            char ch = FONT[i].charAt(0);
            String[] rows = map.get(ch);
            glyph[ch] = begin(GW, GH);
            drawGlyph(rows, white);
        }
        for (int i = 0; i < ACC.length(); i += 3) {
            char ch = ACC.charAt(i);
            String[] rows = map.get(ACC.charAt(i + 1));
            int kind = ACC.charAt(i + 2) - '0';
            int id = begin(GW, GH);
            drawGlyph(rows, white);
            switch (kind) {
                case 1: p(3, 0, white); p(2, 1, white); break;
                case 2: p(1, 0, white); p(2, 1, white); break;
                case 3: p(2, 0, white); p(1, 1, white); p(3, 1, white); break;
                case 4: p(1, 0, white); p(2, 0, white); p(4, 0, white); p(0, 1, white); p(3, 1, white); break;
                case 5: p(2, 9, white); p(1, 9, white); break;
            }
            if (ch < 128) glyph[ch] = id;
            else accentIds.put(ch, id);
        }
    }

    private static final java.util.HashMap<Character, Integer> accentIds = new java.util.HashMap<Character, Integer>();

    private static void drawGlyph(String[] rows, int c) {
        for (int y = 0; y < 7; y++)
            for (int x = 0; x < 5; x++)
                if (rows[y].charAt(x) == '#') p(x, y + 2, c);
    }

    /** Sprite da letra (maiusculas; minusculas e acentos sao convertidos). -1 = sem desenho. */
    public static int glyphFor(char ch) {
        char u = Character.toUpperCase(ch);
        if (u < 128) {
            int g = glyph[u];
            return g == 0 && u != ' ' ? glyph['?'] : g;
        }
        Integer id = accentIds.get(u);
        if (id != null) return id;
        switch (u) {
            case '×': return glyph['*'];
            case '·': return glyph['.'];
        }
        return glyph['?'];
    }

    // ------------------------------------------------------------------ blocos
    private static final int[][] THEME_GROUND = {
        // topo (grama), terra, terra escura
        {rgb(88, 196, 72), rgb(196, 132, 74), rgb(150, 96, 52)},     // campo
        {rgb(156, 196, 60), rgb(206, 150, 88), rgb(160, 110, 64)},   // colinas
        {rgb(120, 140, 170), rgb(92, 96, 118), rgb(66, 68, 88)},     // caverna
        {rgb(250, 250, 255), rgb(206, 222, 246), rgb(170, 190, 226)},// nuvens
        {rgb(62, 160, 70), rgb(140, 92, 56), rgb(104, 66, 40)},      // floresta
        {rgb(110, 140, 70), rgb(96, 84, 58), rgb(70, 60, 42)},       // pantano
        {rgb(236, 246, 255), rgb(150, 190, 220), rgb(110, 150, 190)},// gelo
        {rgb(150, 140, 150), rgb(110, 100, 112), rgb(80, 72, 84)},   // castelo
    };

    private static void buildTiles() {
        for (int t = 0; t < 8; t++) {
            int top = THEME_GROUND[t][0], dirt = THEME_GROUND[t][1], dark = THEME_GROUND[t][2];
            seed = 100 + t;
            ground[t] = begin(16, 16);
            dirtTile(dirt, dark, t);
            for (int v = 0; v < 3; v++) {
                int id = begin(16, 16);
                if (v == 0) groundTop[t] = id;
                else if (v == 1) groundTopL[t] = id;
                else groundTopR[t] = id;
                dirtTile(dirt, dark, t);
                // camada de grama/neve no topo com borda irregular
                for (int x = 0; x < 16; x++) {
                    int depth = 4 + ((x * 7 + t) % 3 == 0 ? 1 : 0);
                    for (int y = 0; y < depth; y++) p(x, y, y == 0 ? shade(top, 1.12f) : (y == depth - 1 ? shade(top, 0.8f) : top));
                }
                if (t != 2 && t != 7)
                    for (int x = 1; x < 16; x += 3) p(x, 4 + (x % 2), shade(top, 0.85f));
                if (v == 1) for (int y = 0; y < 16; y++) { p(0, y, shade(get(0, y), 0.7f)); }
                if (v == 2) for (int y = 0; y < 16; y++) { p(15, y, shade(get(15, y), 0.7f)); }
            }
        }
        seed = 7;
        STONE = begin(16, 16);
        int st = rgb(150, 150, 160);
        rect(0, 0, 15, 15, st);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (rnd() < 0.18f) p(x, y, shade(st, 0.9f + rnd() * 0.15f));
        hline(0, 15, 0, shade(st, 1.2f));
        rect(0, 0, 0, 15, shade(st, 1.15f));
        hline(0, 15, 15, shade(st, 0.6f));
        rect(15, 0, 15, 15, shade(st, 0.65f));
        p(4, 4, shade(st, 0.7f)); p(5, 5, shade(st, 0.7f)); p(10, 9, shade(st, 0.7f)); p(11, 10, shade(st, 0.7f));

        BRICK = begin(16, 16);
        int br = rgb(200, 110, 60), mortar = rgb(120, 60, 36);
        rect(0, 0, 15, 15, mortar);
        for (int row = 0; row < 4; row++) {
            int y0 = row * 4, off = (row % 2) * 4;
            for (int b = -1; b < 3; b++) {
                int x0 = b * 8 + off;
                rect(x0 + 1, y0, x0 + 7, y0 + 2, br);
                hline(x0 + 1, x0 + 7, y0, shade(br, 1.18f));
            }
        }

        // bloco de cristal (o "bloco premiado"), 4 quadros de brilho
        for (int f = 0; f < 4; f++) {
            crystal[f] = begin(16, 16);
            int c = rgb(70, 150, 230), rim = rgb(36, 70, 150);
            rect(0, 0, 15, 15, rim);
            rect(1, 1, 14, 14, c);
            hline(1, 14, 1, shade(c, 1.3f));
            rect(1, 1, 1, 14, shade(c, 1.2f));
            hline(1, 14, 14, shade(c, 0.75f));
            rect(14, 1, 14, 14, shade(c, 0.75f));
            // pedra preciosa no meio
            int gem = f == 2 ? rgb(255, 255, 255) : rgb(255, 230, 90);
            for (int y = 4; y <= 11; y++) {
                int hw = y <= 7 ? y - 4 : 11 - y;
                hline(8 - hw - 1, 7 + hw + 1 - 1, y, gem);
            }
            p(7, 5, 0xFFFFFFFF);
            p(6, 6, 0xFFFFFFFF);
            hline(6, 9, 11, shade(gem, 0.75f));
            // pontinhos de rebite
            p(2, 2, rim); p(13, 2, rim); p(2, 13, rim); p(13, 13, rim);
            if (f == 1) { p(11, 4, 0xFFFFFFFF); }
            if (f == 3) { p(4, 11, 0xFFFFFFFF); }
        }
        USED = begin(16, 16);
        int u = rgb(150, 110, 70);
        rect(0, 0, 15, 15, shade(u, 0.6f));
        rect(1, 1, 14, 14, u);
        hline(1, 14, 1, shade(u, 1.2f));
        p(2, 2, shade(u, 0.6f)); p(13, 2, shade(u, 0.6f)); p(2, 13, shade(u, 0.6f)); p(13, 13, shade(u, 0.6f));

        // plataforma semi-solida (tabua com suporte)
        int wood = rgb(206, 150, 80);
        for (int v = 0; v < 3; v++) {
            int id = begin(16, 16);
            if (v == 0) SEMI = id;
            else if (v == 1) SEMI_L = id;
            else SEMI_R = id;
            rect(0, 0, 15, 5, wood);
            hline(0, 15, 0, shade(wood, 1.25f));
            hline(0, 15, 5, shade(wood, 0.6f));
            for (int x = 3; x < 16; x += 6) p(x, 2, shade(wood, 0.7f));
            if (v == 1) rect(0, 0, 0, 5, shade(wood, 0.6f));
            if (v == 2) rect(15, 0, 15, 5, shade(wood, 0.6f));
        }
        CLOUD = begin(16, 16);
        int cl = rgb(250, 252, 255);
        oval(4, 6, 5, 5, cl);
        oval(11, 5, 6, 5, cl);
        rect(0, 6, 15, 11, cl);
        for (int x = 0; x < 16; x++) p(x, 11, rgb(200, 214, 240));
        p(5, 3, 0xFFFFFFFF);
        ICE = begin(16, 16);
        int ic = rgb(170, 226, 250);
        rect(0, 0, 15, 15, ic);
        hline(0, 15, 0, 0xFFFFFFFF);
        rect(0, 0, 0, 15, rgb(220, 244, 255));
        hline(0, 15, 15, rgb(110, 170, 210));
        rect(15, 0, 15, 15, rgb(110, 170, 210));
        for (int k = 0; k < 5; k++) p(3 + k, 9 - k, 0xFFFFFFFF);
        p(10, 11, 0xFFFFFFFF); p(11, 10, 0xFFFFFFFF);
        CASTLE = begin(16, 16);
        int ca = rgb(100, 96, 110), cm = rgb(60, 56, 70);
        rect(0, 0, 15, 15, cm);
        for (int row = 0; row < 2; row++)
            for (int b = -1; b < 2; b++) {
                int x0 = b * 8 + (row % 2) * 4 + 4, y0 = row * 8;
                rect(x0 + 1, y0 + 1, x0 + 7, y0 + 7, ca);
                hline(x0 + 1, x0 + 7, y0 + 1, shade(ca, 1.2f));
            }
        // lava / lama venenosa
        for (int f = 0; f < 2; f++) {
            lava[f] = begin(16, 16);
            liquid(rgb(250, 120, 30), rgb(255, 210, 80), f, true);
            poison[f] = begin(16, 16);
            liquid(rgb(90, 170, 60), rgb(180, 230, 110), f, true);
            lavaIn[f] = begin(16, 16);
            liquid(rgb(250, 120, 30), rgb(255, 210, 80), f, false);
            poisonIn[f] = begin(16, 16);
            liquid(rgb(90, 170, 60), rgb(180, 230, 110), f, false);
        }
        SPIKES = begin(16, 16);
        int sp = rgb(200, 206, 220);
        for (int k = 0; k < 4; k++) {
            int cx = k * 4 + 2;
            for (int y = 4; y < 13; y++) {
                int hw = (y - 4) / 4;
                hline(cx - hw, cx + hw, y, y < 7 ? 0xFFFFFFFF : sp);
            }
        }
        rect(0, 12, 15, 15, rgb(110, 110, 125));
        hline(0, 15, 12, rgb(150, 150, 165));
        PLATFORM = begin(16, 8);
        int pl = rgb(240, 180, 60);
        rect(0, 0, 15, 7, rgb(150, 90, 30));
        rect(0, 0, 15, 5, pl);
        hline(0, 15, 0, rgb(255, 230, 140));
        p(3, 3, rgb(150, 90, 30)); p(12, 3, rgb(150, 90, 30));
        for (int f = 0; f < 2; f++) {
            spring[f] = begin(16, 16);
            int top = f == 0 ? 2 : 8;
            rect(1, top, 14, top + 2, rgb(230, 60, 60));
            hline(1, 14, top, rgb(255, 140, 140));
            for (int y = top + 3; y < 14; y++) hline(((y - top) % 3 == 0) ? 3 : 5, ((y - top) % 3 == 0) ? 12 : 10, y, rgb(190, 190, 200));
            rect(1, 13, 14, 15, rgb(120, 60, 60));
            outline(INK);
        }
        // bandeira do meio da fase e chegada
        CHECK_POLE = begin(16, 16);
        rect(7, 0, 8, 15, rgb(220, 220, 230));
        rect(8, 0, 8, 15, rgb(150, 150, 170));
        CHECK_FLAG_DOWN = begin(16, 16);
        rect(7, 0, 8, 15, rgb(220, 220, 230));
        rect(4, 0, 11, 3, rgb(240, 200, 40));
        rect(9, 10, 14, 14, rgb(120, 120, 130));
        CHECK_FLAG_UP = begin(16, 16);
        rect(7, 0, 8, 15, rgb(220, 220, 230));
        rect(4, 0, 11, 3, rgb(240, 200, 40));
        for (int y = 3; y < 10; y++) hline(9, 9 + Math.min(y - 3, 9 - y) + 3, y, rgb(230, 60, 90));
        GOAL_POST = begin(16, 16);
        rect(5, 0, 10, 15, rgb(160, 110, 60));
        rect(5, 0, 6, 15, rgb(200, 150, 90));
        rect(10, 0, 10, 15, rgb(110, 70, 40));
        for (int y = 2; y < 16; y += 5) hline(5, 10, y, rgb(120, 80, 45));
        GOAL_TOP = begin(16, 16);
        rect(5, 6, 10, 15, rgb(160, 110, 60));
        oval(8, 5, 5, 5, rgb(250, 200, 50));
        p(6, 3, 0xFFFFFFFF); p(7, 2, 0xFFFFFFFF);
        outline(INK);
        GOAL_BAR = begin(16, 8);
        rect(0, 2, 15, 5, rgb(250, 120, 160));
        hline(0, 15, 2, rgb(255, 200, 220));
        for (int x = 2; x < 16; x += 5) rect(x, 2, x + 1, 5, rgb(255, 240, 120));
    }

    private static void dirtTile(int dirt, int dark, int t) {
        rect(0, 0, 15, 15, dirt);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                float r = rnd();
                if (r < 0.12f) p(x, y, dark);
                else if (r < 0.18f) p(x, y, shade(dirt, 1.12f));
            }
        if (t == 2 || t == 7) {
            // pedra: juntas
            hline(0, 15, 7, dark);
            rect(5, 0, 5, 7, dark);
            rect(12, 8, 12, 15, dark);
        } else {
            for (int k = 0; k < 3; k++) {
                int x = (int) (rnd() * 13) + 1, y = (int) (rnd() * 10) + 5;
                p(x, y, dark);
                p(x + 1, y, dark);
                p(x, y - 1, shade(dirt, 1.2f));
            }
        }
    }

    private static void liquid(int base, int light, int f, boolean surface) {
        rect(0, surface ? 3 : 0, 15, 15, base);
        for (int y = surface ? 4 : 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                if (((x + y * 2 + f * 5) % 9) == 0) p(x, y, shade(base, 1.15f));
        if (surface) {
            for (int x = 0; x < 16; x++) {
                int h = (int) (2 + 1.5 * Math.sin((x + f * 4) * Math.PI / 4));
                for (int y = h; y < 5; y++) p(x, y, y == h ? light : base);
            }
        }
    }

    // ------------------------------------------------------------------ itens
    private static void buildItems() {
        int gold = rgb(250, 200, 40), goldD = rgb(200, 130, 20);
        int[] widths = {5, 3, 1, 3};
        for (int f = 0; f < 4; f++) {
            coin[f] = begin(16, 16);
            float w = widths[f] + 0.5f;
            oval(8, 8, w, 7, goldD);
            if (w > 2) oval(8, 8, w - 1, 6, gold);
            if (f == 0) {
                rect(7, 4, 8, 11, goldD);
                p(6, 4, 0xFFFFFFFF); p(5, 6, rgb(255, 240, 160));
            }
            if (f == 2) rect(7, 2, 8, 13, gold);
            outline(INK);
        }
        STARCOIN = begin(16, 16);
        star(8, 8.5f, 7.5f, 3.4f, gold);
        star(8, 8.5f, 5.2f, 2.3f, rgb(255, 236, 120));
        p(6, 8, INK); p(6, 9, INK); p(9, 8, INK); p(9, 9, INK);
        outline(INK);

        APPLE = begin(16, 16);
        ovalShaded(8, 9.5f, 6, 5.5f, rgb(250, 190, 40));
        p(5, 7, 0xFFFFFFFF); p(5, 8, rgb(255, 240, 170)); p(6, 6, rgb(255, 240, 170));
        rect(8, 1, 8, 4, rgb(110, 70, 30));
        oval(11, 3, 2.5f, 1.5f, rgb(70, 170, 60));
        outline(INK);
        FLOWER = begin(16, 16);
        rect(7, 9, 8, 15, rgb(60, 150, 60));
        oval(4, 12, 3, 1.6f, rgb(80, 180, 70));
        oval(11.5f, 12, 3, 1.6f, rgb(80, 180, 70));
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3;
            oval(8 + (float) Math.cos(a) * 3.5f, 5.5f + (float) Math.sin(a) * 3.2f, 2.4f, 2.4f, k % 2 == 0 ? rgb(255, 120, 40) : rgb(250, 80, 60));
        }
        oval(8, 5.5f, 2.2f, 2.2f, rgb(255, 230, 80));
        p(7, 5, INK); p(9, 5, INK);
        outline(INK);
        FEATHER = begin(16, 16);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                float u = ((x + 0.5f - 8.5f) - (y + 0.5f - 7.5f)) * 0.7071f; // ao longo da diagonal
                float v = ((x + 0.5f - 8.5f) + (y + 0.5f - 7.5f)) * 0.7071f;
                float bend = 0.04f * u * u;
                if ((u / 7.2f) * (u / 7.2f) + ((v - bend) / 3f) * ((v - bend) / 3f) <= 1f) {
                    int c = u > 3.5f ? rgb(120, 190, 255) : (v - bend > 0 ? rgb(228, 234, 250) : 0xFFFFFFFF);
                    p(x, y, c);
                }
            }
        for (int k = 0; k < 12; k++) p(2 + k, 14 - k, rgb(160, 150, 150));
        outline(INK);
        HEART = begin(16, 16);
        heart(8, 8, rgb(250, 90, 130));
        p(5, 5, 0xFFFFFFFF); p(4, 6, 0xFFFFFFFF);
        outline(INK);
        CROWN = begin(16, 16);
        rect(2, 8, 13, 13, gold);
        for (int k = 0; k < 3; k++) {
            int cx = 3 + k * 5;
            for (int y = 3; y < 8; y++) hline(cx - (y - 3) / 3, cx + (y - 3) / 3 + (k == 1 ? 0 : 0), y, gold);
            p(cx, 2, rgb(255, 240, 160));
        }
        hline(2, 13, 13, goldD);
        p(5, 10, rgb(230, 40, 80)); p(8, 10, rgb(70, 140, 255)); p(11, 10, rgb(60, 200, 90));
        hline(2, 13, 8, rgb(255, 236, 140));
        outline(INK);
        for (int f = 0; f < 2; f++) {
            spark[f] = begin(8, 8);
            oval(4, 4, 3.5f, 3.5f, rgb(250, 110, 30));
            oval(f == 0 ? 3.5f : 4.5f, f == 0 ? 3.5f : 4.5f, 2, 2, rgb(255, 230, 90));
            p(f == 0 ? 3 : 4, f == 0 ? 3 : 4, 0xFFFFFFFF);
        }
        DEBRIS = begin(8, 8);
        rect(1, 1, 6, 6, rgb(200, 110, 60));
        hline(1, 6, 1, rgb(240, 160, 110));
        outline(INK);
        PUFF = begin(16, 16);
        oval(8, 8, 6, 6, argb(220, 255, 255, 255));
        oval(5, 6, 3, 3, 0xFFFFFFFF);
        BUBBLE = begin(32, 32);
        for (int y = 0; y < 32; y++)
            for (int x = 0; x < 32; x++) {
                float dx = x + 0.5f - 16, dy = y + 0.5f - 16;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d <= 15) {
                    int a = d > 13.5f ? 230 : 50;
                    p(x, y, argb(a, 190, 230, 255));
                }
            }
        oval(10, 9, 3, 2, argb(240, 255, 255, 255));
        SPARKLE = begin(8, 8);
        hline(1, 6, 3, 0xFFFFFFFF);
        hline(1, 6, 4, 0xFFFFFFFF);
        rect(3, 1, 4, 6, 0xFFFFFFFF);
    }

    private static void star(float cx, float cy, float ro, float ri, int c) {
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
                double a = Math.atan2(dy, dx) + Math.PI / 2;
                double r = Math.sqrt(dx * dx + dy * dy);
                double seg = Math.PI * 2 / 5;
                double t = ((a % seg) + seg) % seg / seg; // 0..1 dentro de uma ponta
                double edge = ri + (ro - ri) * Math.abs(1 - 2 * t);
                edge = ro - (ro - ri) * Math.abs(1 - 2 * t) * 1.0;
                double lim = t < 0.5 ? ro - (ro - ri) * (t * 2) : ri + (ro - ri) * ((t - 0.5) * 2);
                if (r <= lim) p(x, y, c);
            }
    }

    private static void heart(float cx, float cy, int c) {
        oval(cx - 3, cy - 2, 3.6f, 3.4f, c);
        oval(cx + 3, cy - 2, 3.6f, 3.4f, c);
        for (int y = (int) cy - 2; y <= cy + 6; y++) {
            int hw = (int) (6.5f - (y - (cy - 2)) * 0.95f);
            if (hw >= 0) hline((int) cx - hw - 1, (int) cx + hw, y, c);
        }
    }

    // ------------------------------------------------------------------ inimigos
    private static void buildEnemies() {
        // Bolota (noz andante e brava)
        int nut = rgb(196, 128, 60), cap = rgb(120, 76, 36);
        for (int f = 0; f < 3; f++) {
            acorn[f] = begin(16, 16);
            if (f == 2) {
                ovalShaded(8, 12.5f, 7, 3.5f, nut);
                oval(8, 10, 7, 2, cap);
                hline(5, 6, 12, INK); hline(9, 10, 12, INK);
                outline(INK);
                continue;
            }
            int lift = f == 1 ? 1 : 0;
            ovalShaded(8, 9.5f, 6.5f, 5.5f, nut);
            // chapeu quadriculado
            oval(8, 5.5f, 7, 3.6f, cap);
            for (int y = 3; y < 8; y++) for (int x = 2; x < 15; x++) if ((get(x, y) == cap) && ((x + y) % 3 == 0)) p(x, y, shade(cap, 1.35f));
            rect(7, 0, 8, 2, rgb(90, 60, 30));
            // olhos bravos
            rect(5, 8, 6, 10, 0xFFFFFFFF);
            rect(9, 8, 10, 10, 0xFFFFFFFF);
            p(6, 9, INK); p(6, 10, INK); p(9, 9, INK); p(9, 10, INK);
            hline(4, 6, 7, INK); hline(9, 11, 7, INK);
            p(4, 7, nut);
            p(11, 7, nut);
            // pes
            rect(2 , 14 - lift, 5, 15 - lift, rgb(70, 44, 30));
            rect(10, 14 - (1 - lift), 13, 15 - (1 - lift), rgb(70, 44, 30));
            outline(INK);
        }
        // Caracol
        int body = rgb(170, 214, 100), sh = rgb(236, 126, 70);
        for (int f = 0; f < 2; f++) {
            snail[f] = begin(16, 16);
            int s = f;
            rect(1, 12, 14, 14, body);
            hline(1, 14, 14, shade(body, 0.75f));
            rect(11, 6 + s, 14, 14, body);
            rect(11, 2 + s, 11, 6 + s, body);
            rect(14, 2 + s, 14, 6 + s, body);
            p(11, 1 + s, 0xFFFFFFFF); p(14, 1 + s, 0xFFFFFFFF);
            p(11, 2 + s, INK); p(14, 2 + s, INK);
            p(13, 9 + s, INK);
            shellArt(6 - s * 0.5f, 8, 5.5f, sh, f);
            outline(INK);
        }
        for (int f = 0; f < 2; f++) {
            shell[f] = begin(16, 16);
            shellArt(8, 9, 6.2f, sh, f);
            outline(INK);
        }
        // Abelha
        for (int f = 0; f < 2; f++) {
            bee[f] = begin(16, 16);
            int y = rgb(250, 206, 50);
            ovalShaded(7.5f, 10, 5.5f, 4, y);
            for (int yy = 6; yy < 15; yy++) { if (get(6, yy) != 0) p(6, yy, INK); if (get(9, yy) != 0) p(9, yy, INK); }
            oval(12.5f, 8.5f, 3, 3, INK);
            p(13, 8, 0xFFFFFFFF); p(14, 8, 0xFFFFFFFF);
            p(1, 10, INK); p(2, 10, INK);
            outline(INK);
            int wing = argb(200, 230, 245, 255);
            if (f == 0) {
                oval(6, 3.5f, 3, 3, wing);
                oval(9.5f, 3, 2.5f, 2.5f, wing);
            } else {
                oval(4, 6, 3.5f, 2, wing);
                oval(9, 5.5f, 3, 2, wing);
            }
        }
        // Espinhudo
        for (int f = 0; f < 2; f++) {
            spiky[f] = begin(16, 16);
            int red = rgb(226, 60, 60);
            for (int k = 0; k < 7; k++) {
                double a = Math.PI + k * Math.PI / 6;
                int sx = (int) Math.round(8 + Math.cos(a) * 7), sy = (int) Math.round(10 + Math.sin(a) * 7);
                p(sx, sy, 0xFFFFFFFF);
                p((sx + 8) / 2, (sy + 10) / 2, 0xFFFFFFFF);
            }
            ovalShaded(8, 10, 6, 5, red);
            rect(9, 8, 10, 10, 0xFFFFFFFF);
            p(10, 9, INK); p(10, 10, INK);
            rect(3 + f, 14, 5 + f, 15, rgb(250, 220, 120));
            rect(10 - f, 14, 12 - f, 15, rgb(250, 220, 120));
            outline(INK);
        }
        // Morcego: asas em cima, embaixo, pendurado
        for (int f = 0; f < 3; f++) {
            bat[f] = begin(16, 16);
            int pur = rgb(130, 80, 170), wingc = rgb(96, 56, 130);
            if (f == 2) {
                oval(8, 8, 3.5f, 6, wingc);
                rect(7, 0, 8, 2, INK);
                p(7, 11, rgb(255, 80, 80)); p(9, 11, rgb(255, 80, 80));
                outline(INK);
                continue;
            }
            oval(8, 8, 3, 3, pur);
            p(6, 4, pur); p(10, 4, pur);
            p(7, 8, rgb(255, 80, 80)); p(9, 8, rgb(255, 80, 80));
            if (f == 0) {
                for (int x = 0; x < 6; x++) { rect(x, 3 + x / 2, x, 8, wingc); rect(15 - x, 3 + x / 2, 15 - x, 8, wingc); }
                p(1, 9, wingc); p(14, 9, wingc);
            } else {
                for (int x = 0; x < 6; x++) { rect(x, 8, x, 13 - x / 2, wingc); rect(15 - x, 8, 15 - x, 13 - x / 2, wingc); }
            }
            outline(INK);
        }
        // Rei Corvo (chefe), 32x32
        for (int f = 0; f < 3; f++) {
            crow[f] = begin(32, 32);
            int black = rgb(52, 50, 72), wingc = rgb(70, 66, 96);
            ovalShaded(15, 20, 10, 9.5f, black);
            ovalShaded(21, 11, 6.5f, 6, black);
            for (int y = 9; y <= 13; y++) hline(26, 31 - Math.abs(y - 11), y, rgb(250, 190, 40));
            hline(27, 30, 12, rgb(200, 130, 20));
            if (f == 2) {
                p(22, 8, 0xFFFFFFFF); p(24, 10, 0xFFFFFFFF); p(24, 8, 0xFFFFFFFF); p(22, 10, 0xFFFFFFFF); p(23, 9, 0xFFFFFFFF);
            } else {
                rect(22, 8, 24, 10, 0xFFFFFFFF);
                rect(23, 9, 24, 10, rgb(220, 30, 40));
                hline(21, 25, 7, INK);
            }
            // coroa
            int gold = rgb(250, 200, 40);
            rect(16, 3, 25, 5, gold);
            for (int k = 0; k < 3; k++) { p(16 + k * 4, 2, gold); p(16 + k * 4, 1, gold); p(17 + k * 4, 2, gold); }
            p(20, 4, rgb(230, 40, 80));
            // asa
            if (f == 1) {
                for (int y = 4; y < 18; y++) hline(3 + (17 - y) / 3, 12, y, wingc);
            } else {
                oval(11, 21, 7, 5, wingc);
                for (int k = 0; k < 3; k++) hline(5 + k * 2, 14, 23 + k, shade(wingc, 0.8f));
            }
            // pes e rabo
            rect(11, 29, 13, 31, rgb(250, 150, 40));
            rect(18, 29, 20, 31, rgb(250, 150, 40));
            for (int y = 14; y < 22; y++) hline(1, 6, y, black);
            outline(INK);
        }
        CROW_FEATHER = begin(16, 8);
        for (int x = 1; x < 15; x++) {
            int hw = x < 3 || x > 12 ? 0 : 2;
            rect(x, 4 - hw, x, 4 + hw - (x % 3 == 0 ? 1 : 0), rgb(70, 66, 96));
        }
        hline(0, 15, 4, rgb(140, 130, 170));
        outline(INK);
    }

    private static void shellArt(float cx, float cy, float r, int c, int f) {
        ovalShaded(cx, cy, r, r * 0.9f, c);
        int d = shade(c, 0.62f);
        // espiral
        double turns = 1.7;
        for (int k = 0; k < 60; k++) {
            double t = k / 60.0;
            double a = t * turns * Math.PI * 2 + (f == 1 ? Math.PI : 0);
            double rr = (1 - t) * (r - 1.2);
            p((int) Math.floor(cx + Math.cos(a) * rr), (int) Math.floor(cy + Math.sin(a) * rr * 0.9), d);
        }
        p((int) (cx - r * 0.5f), (int) (cy - r * 0.6f), 0xFFFFFFFF);
    }

    // ------------------------------------------------------------------ jogadores
    private static final int SKIN = rgb(250, 204, 160), SKIN_D = rgb(220, 160, 120);

    /** Cores por paleta: roupa, roupa escura, detalhe, detalhe escuro. */
    private static int[] palette(int who, int pal) {
        if (who == HERO) {
            switch (pal) {
                case 1: return new int[]{rgb(246, 244, 238), rgb(200, 196, 190), rgb(226, 56, 48), rgb(160, 30, 30)};
                case 2: return new int[]{rgb(80, 164, 236), rgb(46, 110, 180), rgb(250, 210, 60), rgb(200, 150, 30)};
                default: return new int[]{rgb(70, 176, 80), rgb(36, 116, 50), rgb(140, 90, 50), rgb(96, 60, 34)};
            }
        } else {
            switch (pal) {
                case 1: return new int[]{rgb(246, 244, 238), rgb(204, 196, 196), rgb(240, 100, 60), rgb(190, 60, 40)};
                case 2: return new int[]{rgb(60, 200, 196), rgb(30, 140, 140), rgb(255, 160, 200), rgb(210, 110, 150)};
                default: return new int[]{rgb(170, 90, 220), rgb(118, 56, 166), rgb(255, 160, 200), rgb(210, 110, 150)};
            }
        }
    }

    private static void buildPlayers() {
        for (int who = 0; who < 2; who++)
            for (int pose = 0; pose < POSES; pose++) {
                small[who][pose] = begin(16, 16);
                drawPerson(who, palette(who, 0), pose, false);
            }
        newShelf();
        for (int who = 0; who < 2; who++)
            for (int pal = 0; pal < 3; pal++)
                for (int pose = 0; pose < POSES; pose++) {
                    big[who][pal][pose] = begin(16, 32);
                    drawPerson(who, palette(who, pal), pose, true);
                }
        newShelf();
        for (int who = 0; who < 2; who++) {
            portrait[who][0] = begin(16, 32);
            drawPerson(who, palette(who, 0), P_STAND, true);
        }
    }

    /**
     * Desenha o heroi (Leo: gorro e tunica) ou a princesa (Aurora: cabelo longo, tiara e vestido),
     * olhando para a direita. Pequeno = 16x16; grande = 16x32.
     */
    private static void drawPerson(int who, int[] pal, int pose, boolean bigSize) {
        int cloth = pal[0], clothD = pal[1], acc = pal[2], accD = pal[3];
        int H = bigSize ? 32 : 16;
        int headTop = bigSize ? 5 : 1;
        int headH = bigSize ? 8 : 7;
        int hx0 = 4, hx1 = bigSize ? 11 : 10;
        int torsoTop = headTop + headH;
        int legTop = bigSize ? 23 : 12;
        int feet = H - 1;
        boolean front = pose == P_DIE;
        int hair = who == HERO ? rgb(120, 70, 40) : rgb(250, 210, 90);
        int hairD = who == HERO ? rgb(80, 46, 26) : rgb(220, 160, 50);

        // ---- pernas / saia
        int backX, frontX; // posicao do pe de tras e da frente
        switch (pose) {
            case P_WALK1: backX = 3; frontX = 10; break;
            case P_WALK2: backX = 6; frontX = 7; break;
            case P_JUMP: backX = 4; frontX = 10; break;
            case P_SKID: backX = 2; frontX = 9; break;
            case P_GLIDE: backX = 4; frontX = 9; break;
            default: backX = 5; frontX = 8;
        }
        if (front) { backX = 4; frontX = 9; }
        if (who == HERO) {
            int pants = acc, boots = rgb(90, 56, 36);
            int legLen = feet - legTop + 1;
            int bootH = bigSize ? 3 : 2;
            int lift = pose == P_JUMP ? (bigSize ? 2 : 1) : 0;
            // perna de tras
            rect(backX, legTop, backX + 2, feet - bootH, shade(pants, 0.8f));
            rect(backX - (front ? 0 : 0), feet - bootH + 1, backX + 2, feet, shade(boots, 0.85f));
            // perna da frente
            rect(frontX, legTop, frontX + 2, feet - bootH - lift, pants);
            rect(frontX, feet - bootH + 1 - lift, frontX + 3 - (front ? 1 : 0), feet - lift, boots);
            if (legLen > 6) hline(frontX, frontX + 2, legTop + legLen / 2, shade(pants, 0.85f));
        } else {
            int shoe = accD;
            // sapatos
            int lift = pose == P_JUMP ? 1 : 0;
            rect(backX, feet - 1, backX + 2, feet, shade(shoe, 0.85f));
            rect(frontX, feet - 1 - lift, frontX + 2, feet - lift, shoe);
            // saia em trapezio
            int waist = legTop - (bigSize ? 4 : 2);
            int hem = feet - 2;
            int sway = pose == P_WALK1 ? 1 : (pose == P_WALK2 ? -1 : 0);
            if (pose == P_JUMP || pose == P_GLIDE) sway = -1;
            for (int y = waist; y <= hem; y++) {
                float t = (y - waist) / (float) Math.max(1, hem - waist);
                int l = Math.round(5 - t * 3.2f) + (y == hem ? sway : 0);
                int r = Math.round(10 + t * 3.2f) + (y == hem ? sway : 0);
                if (!bigSize) { l = Math.round(5 - t * 2.4f); r = Math.round(10 + t * 2.4f); }
                hline(l, r, y, cloth);
                p(r, y, clothD);
                if (y == hem || y == hem - 1) hline(l, r, y, y == hem ? acc : shade(cloth, 1.15f));
            }
            // dobras do vestido
            for (int y = waist + 2; y < hem - 1; y += 2) { p(7, y, clothD); p(10, y + 1, clothD); }
        }

        // ---- tronco
        int tx0 = 5, tx1 = bigSize ? 10 : 10;
        int torsoBottom = legTop - 1;
        rect(tx0, torsoTop, tx1, torsoBottom, cloth);
        rect(tx1, torsoTop, tx1, torsoBottom, clothD);
        if (who == HERO) {
            // cinto
            int by = torsoBottom - (bigSize ? 1 : 0);
            hline(tx0, tx1, by, rgb(110, 70, 40));
            p(8, by, rgb(250, 210, 60));
            if (bigSize) {
                // barra da tunica
                hline(tx0 - 1, tx1 + 1, torsoBottom + 1, cloth);
                hline(tx0 - 1, tx1 + 1, torsoBottom + 2, clothD);
                p(8, torsoTop + 2, clothD); p(8, torsoTop + 4, clothD);
            }
        } else {
            // corpete com faixa
            hline(tx0, tx1, torsoBottom - 1, acc);
            if (bigSize) { p(7, torsoTop + 2, shade(cloth, 1.2f)); p(8, torsoTop + 3, shade(cloth, 1.2f)); }
        }

        // ---- bracos
        int sleeve = who == HERO ? cloth : acc;
        int armLen = bigSize ? 6 : 3;
        if (front || pose == P_GLIDE) {
            // bracos abertos/para cima
            int ay = torsoTop + 1;
            if (front) {
                rect(2, ay - 3, 3, ay, sleeve); p(2, ay - 4, SKIN); p(3, ay - 4, SKIN);
                rect(12, ay - 3, 13, ay, sleeve); p(12, ay - 4, SKIN); p(13, ay - 4, SKIN);
            } else {
                hline(10, 14, ay, sleeve); p(15, ay, SKIN);
                hline(1, 5, ay, shade(sleeve, 0.8f)); p(0, ay, SKIN);
            }
        } else if (pose == P_JUMP) {
            rect(11, torsoTop - armLen + 1, 12, torsoTop + 1, sleeve);
            rect(11, torsoTop - armLen - 1, 12, torsoTop - armLen, SKIN);
        } else if (pose == P_SKID) {
            rect(11, torsoTop + 1, 13, torsoTop + 2, sleeve);
            rect(14, torsoTop + 1, 14, torsoTop + 2, SKIN);
        } else {
            int swing = pose == P_WALK1 ? 1 : (pose == P_WALK2 ? -1 : 0);
            rect(10 + Math.max(0, swing), torsoTop + 1, 11 + Math.max(0, swing), torsoTop + armLen - 1, sleeve);
            rect(10 + Math.max(0, swing), torsoTop + armLen, 11 + Math.max(0, swing), torsoTop + armLen, SKIN);
        }
        if (who == PRINCESS && !front) {
            // manga bufante
            rect(9, torsoTop, 11, torsoTop + 1, acc);
            p(9, torsoTop, shade(acc, 1.2f));
        }

        // ---- cabeca
        if (who == PRINCESS) {
            // cabelo longo atras (desenhado antes do rosto)
            int hairBottom = bigSize ? torsoTop + 6 : torsoTop + 3;
            if (front) {
                rect(hx0 - 1, headTop + 1, hx0, hairBottom, hair);
                rect(hx1, headTop + 1, hx1 + 1, hairBottom, hair);
            } else {
                rect(hx0 - 1, headTop + 1, hx0 + 2, hairBottom, hair);
                for (int y = headTop + 3; y <= hairBottom; y += 2) p(hx0, y, hairD);
                p(hx0 - 1, hairBottom, hairD);
            }
        }
        rect(hx0, headTop + 1, hx1, headTop + headH - 1, SKIN);
        p(hx0, headTop + headH - 1, 0);
        p(hx1, headTop + headH - 1, SKIN_D);
        // bochecha / queixo sombra
        hline(hx0 + 1, hx1 - 1, headTop + headH - 1, SKIN_D);
        if (front) {
            int ey = headTop + (bigSize ? 4 : 3);
            rect(hx0 + 1, ey, hx0 + 1, ey + 1, INK);
            rect(hx1 - 1, ey, hx1 - 1, ey + 1, INK);
            p(hx0 + (hx1 - hx0) / 2, ey + 2, rgb(180, 60, 60));
            p(hx0 + (hx1 - hx0) / 2 + 1, ey + 2, rgb(180, 60, 60));
        } else {
            int ey = headTop + (bigSize ? 3 : 3);
            rect(hx1 - 1, ey, hx1 - 1, ey + 1, INK);
            if (bigSize) p(hx1 - 2, ey, 0xFFFFFFFF);
            p(hx1 + 1, ey + 1, SKIN); // nariz
            p(hx1 - 2, ey + 2, rgb(250, 160, 150)); // bochecha
            if (bigSize) hline(hx1 - 1, hx1, ey + 3, rgb(190, 100, 90));
            p(hx0 + 2, ey + 1, SKIN_D); // orelha
        }
        if (who == HERO) {
            // cabelo e gorro com aba
            if (!front) {
                rect(hx0, headTop + 1, hx0 + 1, headTop + 3, hair);
                p(hx0 + 2, headTop + 1, hair);
            } else {
                hline(hx0, hx1, headTop + 1, hair);
            }
            rect(hx0, headTop - 1 + 1, hx1, headTop + 1, cloth);
            hline(hx0 + 1, hx1 - 1, headTop - 1, cloth);
            hline(hx0 + 1, hx1 - 1, headTop - 1, shade(cloth, 1.15f));
            if (!front) {
                hline(hx1 - 1, hx1 + 2, headTop + 1, clothD); // aba
                p(hx0 - 1, headTop, shade(cloth, 0.9f));
                p(hx0 + 1, headTop - 2, rgb(230, 60, 60)); // peninha no gorro
                p(hx0, headTop - 2, rgb(230, 60, 60));
            } else {
                hline(hx0, hx1, headTop + 1, clothD);
            }
        } else {
            // franja e topo do cabelo
            hline(hx0, hx1, headTop, hair);
            hline(hx0, hx1, headTop + 1, hair);
            if (!front) {
                hline(hx0, hx0 + 3, headTop + 2, hair);
                p(hx1, headTop + 2, hair);
            } else {
                p(hx0, headTop + 2, hair); p(hx1, headTop + 2, hair);
            }
            // tiara
            int gold = rgb(255, 214, 60);
            hline(hx0 + 2, hx1 - 1, headTop - 1, gold);
            p(hx0 + 4, headTop - 2, gold);
            p(hx0 + 2, headTop - 2, gold);
            p(hx1 - 1, headTop - 2, gold);
            p(hx0 + 4, headTop - 1, rgb(240, 70, 140));
        }
        if (pose == P_GLIDE) {
            // asinhas de pena nas costas
            int wing = rgb(255, 255, 255);
            int wy = torsoTop + 1;
            rect(2, wy - 2, 4, wy + 1, wing);
            p(1, wy - 3, wing); p(2, wy - 3, wing);
            p(3, wy + 2, rgb(200, 220, 255));
        }
        outline(INK);
    }

    // ------------------------------------------------------------------ cenario (em cinza: e tingido por tema)
    private static void buildBackground() {
        HILL = begin(64, 48);
        for (int y = 0; y < 48; y++)
            for (int x = 0; x < 64; x++) {
                float dx = (x + 0.5f - 32) / 31f, dy = (y + 0.5f - 48) / 44f;
                if (dx * dx + dy * dy <= 1) {
                    float l = 0.85f + 0.15f * (-dx);
                    p(x, y, shade(rgb(220, 220, 220), l));
                }
            }
        CLOUD_BG = begin(32, 16);
        oval(9, 10, 8, 6, 0xFFFFFFFF);
        oval(19, 7, 9, 7, 0xFFFFFFFF);
        oval(26, 11, 6, 5, 0xFFFFFFFF);
        hline(3, 30, 15, rgb(220, 226, 240));
        BUSH = begin(32, 16);
        oval(8, 11, 7, 6, rgb(200, 200, 200));
        oval(17, 9, 8, 8, rgb(220, 220, 220));
        oval(25, 11, 7, 6, rgb(200, 200, 200));
        p(12, 6, 0xFFFFFFFF); p(19, 4, 0xFFFFFFFF);
        MOUNTAIN = begin(64, 48);
        for (int y = 0; y < 48; y++) {
            int hw = (int) (y * 0.75f);
            for (int x = 32 - hw; x <= 32 + hw; x++) {
                int c = x < 32 ? rgb(210, 210, 210) : rgb(170, 170, 170);
                if (y < 12) c = x < 32 ? 0xFFFFFFFF : rgb(230, 230, 236);
                p(x, y, c);
            }
        }
        TREE = begin(32, 48);
        rect(13, 26, 18, 47, rgb(140, 140, 140));
        rect(13, 26, 14, 47, rgb(170, 170, 170));
        oval(16, 16, 13, 13, rgb(210, 210, 210));
        oval(11, 12, 6, 6, rgb(235, 235, 235));
        oval(22, 22, 6, 5, rgb(180, 180, 180));
        STALACTITE = begin(32, 32);
        for (int k = 0; k < 3; k++) {
            int cx = 5 + k * 11, len = 18 + (k % 2) * 12;
            for (int y = 0; y < len; y++) {
                int hw = (int) ((1 - y / (float) len) * 5);
                hline(cx - hw, cx + hw, y, y % 5 == 0 ? rgb(200, 200, 200) : rgb(170, 170, 170));
            }
        }
        PILLAR = begin(32, 64);
        rect(6, 0, 25, 63, rgb(170, 170, 176));
        for (int y = 0; y < 64; y += 8) hline(6, 25, y, rgb(120, 120, 126));
        for (int y = 0; y < 64; y += 16) { rect(15, y, 15, y + 7, rgb(120, 120, 126)); rect(10, y + 8, 10, y + 15, rgb(120, 120, 126)); }
        rect(6, 0, 7, 63, rgb(200, 200, 206));
        rect(12, 20, 19, 30, rgb(60, 60, 70));
        oval(16, 20, 4, 4, rgb(60, 60, 70));
        ICEPEAK = begin(64, 48);
        for (int y = 0; y < 48; y++) {
            for (int k = 0; k < 2; k++) {
                int cx = 20 + k * 26, top = k == 0 ? 4 : 14;
                if (y < top) continue;
                int hw = (int) ((y - top) * 0.55f);
                hline(cx - hw, cx + hw, y, (y - top) % 6 == 0 ? 0xFFFFFFFF : rgb(214, 214, 224));
            }
        }
        REED = begin(16, 32);
        for (int k = 0; k < 3; k++) {
            int x = 3 + k * 5, top = 6 + k * 5;
            rect(x, top, x, 31, rgb(190, 190, 190));
            rect(x - 1, top - 4, x + 1, top + 2, rgb(140, 140, 140));
        }
    }

    // ------------------------------------------------------------------ interface
    private static void buildUi() {
        NODE = begin(16, 16);
        oval(8, 8, 6, 5, rgb(230, 70, 60));
        oval(7, 7, 2.5f, 2, rgb(255, 150, 140));
        outline(INK);
        NODE_DONE = begin(16, 16);
        oval(8, 8, 6, 5, rgb(70, 150, 240));
        oval(7, 7, 2.5f, 2, rgb(170, 210, 255));
        outline(INK);
        NODE_LOCK = begin(16, 16);
        oval(8, 8, 5, 4, rgb(140, 140, 150));
        outline(INK);
        NODE_CASTLE = begin(16, 16);
        int cs = rgb(120, 116, 136);
        rect(2, 6, 13, 15, cs);
        rect(2, 3, 4, 6, cs); rect(7, 2, 9, 6, cs); rect(11, 3, 13, 6, cs);
        rect(6, 10, 9, 15, rgb(40, 30, 40));
        p(8, 0, rgb(230, 60, 60)); p(8, 1, rgb(230, 60, 60)); p(9, 0, rgb(230, 60, 60));
        outline(INK);
        ICON_COIN = begin(8, 8);
        oval(4, 4, 3, 3.6f, rgb(250, 200, 40));
        rect(4, 2, 4, 5, rgb(200, 130, 20));
        ICON_STAR = begin(8, 8);
        star(4, 4.3f, 3.9f, 1.8f, rgb(255, 214, 50));
        ICON_STAR_EMPTY = begin(8, 8);
        star(4, 4.3f, 3.9f, 1.8f, rgb(90, 90, 110));
        ICON_HEART = begin(8, 8);
        oval(2.5f, 3, 2, 2, rgb(250, 90, 130));
        oval(5.5f, 3, 2, 2, rgb(250, 90, 130));
        for (int y = 3; y < 8; y++) hline(4 - (7 - y), 3 + (7 - y), y, rgb(250, 90, 130));
        ARROW = begin(8, 8);
        for (int y = 0; y < 8; y++) hline(1, 1 + Math.min(y, 7 - y), y, 0xFFFFFFFF);
        CIRCLE = begin(32, 32);
        oval(16, 16, 15.5f, 15.5f, 0xFFFFFFFF);
        BTN_CIRCLE = CIRCLE;
        SHADOW_OVAL = begin(16, 8);
        oval(8, 4, 7, 3, argb(110, 0, 0, 0));
    }
}
