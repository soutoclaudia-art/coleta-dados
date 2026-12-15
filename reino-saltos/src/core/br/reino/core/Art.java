package br.reino.core;

/**
 * Toda a arte do jogo, desenhada por codigo em um atlas 512x512 (pixel art 16x16).
 * Nada vem de arquivo: personagens, inimigos, blocos, cenario e letras sao gerados aqui.
 */
public final class Art {
    public static final int SIZE = 2048;
    public static final int[] px = new int[SIZE * SIZE]; // ARGB

    // regioes (x, y, largura, altura) de cada sprite
    private static final int MAXR = 2000;
    public static final short[] rx = new short[MAXR], ry = new short[MAXR], rw = new short[MAXR], rh = new short[MAXR];
    /** Densidade de cada regiao: 1 = 1 pixel por unidade; 2 = desenho em alta definicao (2x2 pixels por unidade). */
    public static final byte[] rs = new byte[MAXR];

    /** Tamanho de desenho (em unidades do jogo) de uma regiao. */
    public static int dw(int id) { return rw[id] / rs[id]; }

    public static int dh(int id) { return rh[id] / rs[id]; }

    /** Escala de pintura: com K = 2, retangulos e pixels sao em unidades e ovais saem suaves em 2x. */
    private static int K = 1;
    private static int count, curX, curY, shelfH;

    // ------------------------------------------------------------------ ids
    public static final int HERO = 0, PRINCESS = 1;
    public static final int POSES = 25;
    public static final int P_STAND = 0, P_WALK1 = 1, P_WALK2 = 2, P_JUMP = 3, P_DIE = 4, P_SKID = 5, P_GLIDE = 6,
            P_WALK3 = 7, P_FALL = 8, P_BLINK = 9, P_WALK4 = 10, P_SPR1 = 11, P_SPR2 = 12, P_SPR3 = 13, P_CROUCH = 14,
            P_LOOKUP = 15, P_KICK = 16, P_VICTORY = 17, P_SPIN_FRONT = 18, P_SPIN_BACK = 19, P_HOLD = 20,
            P_HOLD_W1 = 21, P_HOLD_W2 = 22, P_HOLD_JUMP = 23, P_SPR_JUMP = 24;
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
    public static int[] snail = new int[2], shell = new int[4];
    public static int[] bee = new int[2], spiky = new int[2], bat = new int[3];
    public static int[] crow = new int[3]; // asas baixas, asas altas, ferido
    public static final int[] crowWhite = new int[3]; // silhueta branca (piscar ao levar golpe)
    public static int CROW_FEATHER, DEBRIS, PUFF, BUBBLE, SPARKLE;
    public static int HILL, CLOUD_BG, BUSH, MOUNTAIN, TREE, STALACTITE, PILLAR, ICEPEAK, REED;
    /** Faixas continuas de 256 px que repetem sem costura (cinza: tingidas por tema). Corpo = BODY. */
    public static int RIDGE_FAR, RIDGE_MID, FORESTLINE, CLOUDBANK, CAVE_TOP, CAVE_BOT, CASTLE_WALL;
    public static final int BODY = 220;
    /** Mapa ilustrado: ilha (416x156) com um bioma em volta de cada fase, castelo e ponte. */
    public static int ISLAND, MAP_CASTLE, BRIDGE;
    public static final int ISLAND_X = 5, ISLAND_Y = 66;
    /** Posicoes das fases no mapa (em coordenadas da tela de 426 px). */
    public static final float[][] MAP_NODES = {
        {36, 182}, {84, 150}, {132, 176}, {182, 136}, {232, 164}, {280, 124}, {326, 152}, {384, 108}
    };
    public static int NODE, NODE_DONE, NODE_LOCK, NODE_CASTLE, ICON_COIN, ICON_STAR, ICON_STAR_EMPTY, ICON_HEART, ARROW;
    public static int BTN_CIRCLE;
    // decoracao do cenario (nao colide)
    public static final int[] grassTuft = new int[2], flowerDeco = new int[3], crystalDeco = new int[2], torch = new int[3];
    public static int MUSHROOM, FENCE, SIGN, ROCK, CHAIN, REED_DECO, ICICLE, STALAC_DECO, LILY, SNOWBUSH, BUSH_SMALL,
            BANNER, WINDOW_GLOW, HOLE, GLOW;
    /** Fonte 5x7 em celulas 6x10 (2 linhas de acento em cima, 1 de cedilha embaixo). */
    public static final int[] glyph = new int[128];
    public static final int GW = 6, GH = 10;

    private static boolean built;

    /** Ciclo de caminhada em 4 passos: passada, cruzando, outra passada, cruzando com a outra perna. */
    public static int walkFrame(int step) {
        switch (step & 3) {
            case 0: return P_WALK1;
            case 1: return P_WALK2;
            case 2: return P_WALK3;
            default: return P_WALK4;
        }
    }

    /** Arrancada: 3 quadros com os bracos para tras. */
    public static int sprintFrame(int step) { return P_SPR1 + (step % 3); }

    /** Carregando a concha: parado ou andando. */
    public static int holdFrame(int step, boolean moving) {
        if (!moving) return P_HOLD;
        return (step & 1) == 0 ? P_HOLD_W1 : P_HOLD_W2;
    }

    public static int rgb(int r, int g, int b) { return 0xFF000000 | (r << 16) | (g << 8) | b; }

    public static int argb(int a, int r, int g, int b) { return (a << 24) | (r << 16) | (g << 8) | b; }

    public static int shadeColor(int c, float f) { return shade(c, f); }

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
        rs[id] = 1;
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
        int id = alloc(w * K, h * K);
        rs[id] = (byte) K;
        ox = rx[id];
        oy = ry[id];
        ow = w * K;
        oh = h * K;
        return id;
    }

    /** Regiao em alta definicao (2x) pintada direto em pixels finos (K = 1 durante a pintura). */
    private static int beginHD(int w, int h) {
        K = 1;
        int id = begin(w * 2, h * 2);
        rs[id] = 2;
        return id;
    }

    /** Pixel fino (ignora K). */
    private static void pf(int x, int y, int c) {
        if (x < 0 || y < 0 || x >= ow || y >= oh) return;
        px[(oy + y) * SIZE + ox + x] = c;
    }

    private static int gf(int x, int y) {
        if (x < 0 || y < 0 || x >= ow || y >= oh) return 0;
        return px[(oy + y) * SIZE + ox + x];
    }

    /** Mistura uma cor com alfa sobre o pixel fino. */
    private static void blendf(int x, int y, int c) {
        int d = gf(x, y);
        if ((d >>> 24) == 0) return;
        float a = (c >>> 24) / 255f;
        int r = (int) (((d >> 16) & 255) * (1 - a) + ((c >> 16) & 255) * a);
        int g = (int) (((d >> 8) & 255) * (1 - a) + ((c >> 8) & 255) * a);
        int b = (int) ((d & 255) * (1 - a) + (c & 255) * a);
        pf(x, y, (d & 0xFF000000) | (r << 16) | (g << 8) | b);
    }

    private static void p(int x, int y, int c) {
        if (K == 1) { pf(x, y, c); return; }
        for (int j = 0; j < K; j++) for (int i = 0; i < K; i++) pf(x * K + i, y * K + j, c);
    }

    private static int get(int x, int y) { return gf(x * K, y * K); }

    private static void rect(int x0, int y0, int x1, int y1, int c) {
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) p(x, y, c);
    }

    private static void hline(int x0, int x1, int y, int c) { rect(x0, y, x1, y, c); }

    private static void oval(float cx, float cy, float rx2, float ry2, int c) {
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                float dx = ((x + 0.5f) / K - cx) / rx2, dy = ((y + 0.5f) / K - cy) / ry2;
                if (dx * dx + dy * dy <= 1f) pf(x, y, c);
            }
    }

    /** Oval com luz em cima/esquerda e sombra embaixo/direita. */
    private static void ovalShaded(float cx, float cy, float rx2, float ry2, int c) {
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                float dx = ((x + 0.5f) / K - cx) / rx2, dy = ((y + 0.5f) / K - cy) / ry2;
                float d = dx * dx + dy * dy;
                if (d <= 1f) {
                    float l = 1f - 0.22f * (dx + dy);
                    if (d > 0.72f && dx + dy > 0.2f) l *= 0.82f;
                    pf(x, y, shade(c, Math.min(1.25f, l)));
                }
            }
    }

    /** Luz automatica: borda de cima clareia, bordas de baixo/direita escurecem (volume). */
    private static void lightPass() {
        int[] copy = new int[ow * oh];
        for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) copy[y * ow + x] = gf(x, y);
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                int c = copy[y * ow + x];
                if ((c >>> 24) < 200) continue;
                boolean up = y == 0 || (copy[(y - 1) * ow + x] >>> 24) < 200;
                boolean down = y == oh - 1 || (copy[(y + 1) * ow + x] >>> 24) < 200;
                boolean right = x == ow - 1 || (copy[y * ow + x + 1] >>> 24) < 200;
                boolean left = x == 0 || (copy[y * ow + x - 1] >>> 24) < 200;
                if (up && !down) pf(x, y, shade(c, 1.14f));
                else if ((down || right) && !up && !left) pf(x, y, shade(c, 0.84f));
            }
    }

    /** Contorno escuro de 1 pixel em volta do desenho, puxado para a cor vizinha (contorno suave). */
    private static void outline(int c) {
        lightPass();
        int[] copy = new int[ow * oh];
        for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) copy[y * ow + x] = gf(x, y);
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                if ((copy[y * ow + x] >>> 24) != 0) continue;
                boolean n = false;
                int sr = 0, sg = 0, sb = 0, cnt = 0;
                int[] nb = {x > 0 ? copy[y * ow + x - 1] : 0, x < ow - 1 ? copy[y * ow + x + 1] : 0,
                        y > 0 ? copy[(y - 1) * ow + x] : 0, y < oh - 1 ? copy[(y + 1) * ow + x] : 0};
                for (int q : nb)
                    if ((q >>> 24) > 200) {
                        n = true;
                        sr += (q >> 16) & 255; sg += (q >> 8) & 255; sb += q & 255; cnt++;
                    }
                if (n) {
                    // 65% tinta escura + 35% cor vizinha bem escurecida
                    int r = (int) (((c >> 16) & 255) * 0.65f + sr / cnt * 0.35f * 0.45f);
                    int g = (int) (((c >> 8) & 255) * 0.65f + sg / cnt * 0.35f * 0.45f);
                    int b = (int) ((c & 255) * 0.65f + sb / cnt * 0.35f * 0.45f);
                    pf(x, y, rgb(r, g, b));
                }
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
        buildDeco();
        newShelf();
        buildItems();
        newShelf();
        buildEnemies();
        newShelf();
        for (int f = 0; f < 3; f++) crowWhite[f] = whiteCopy(crow[f]);
        newShelf();
        buildPlayers();
        newShelf();
        buildBackground();
        newShelf();
        buildUi();
        newShelf();
        buildMap();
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

    // ---- blocos em alta definicao (2x)
    private static void uRect(float x0, float y0, float x1, float y1, int c) {
        for (int fy = Math.round(y0 * U); fy < Math.round(y1 * U); fy++)
            for (int fx = Math.round(x0 * U); fx < Math.round(x1 * U); fx++) pf(fx, fy, c);
    }

    /** Retangulo chanfrado: luz em cima/esquerda, sombra embaixo/direita. */
    private static void bevel(float x0, float y0, float x1, float y1, int c, float edge) {
        uRect(x0, y0, x1, y1, c);
        uRect(x0, y0, x1, y0 + edge, shade(c, 1.25f));
        uRect(x0, y0, x0 + edge, y1, shade(c, 1.14f));
        uRect(x0, y1 - edge, x1, y1, shade(c, 0.68f));
        uRect(x1 - edge, y0 + edge, x1, y1, shade(c, 0.76f));
    }

    /** Terra em estilo 16 bits: pintas arredondadas que repetem sem costura. */
    private static void dirtHD(int dirt, int dark, int t) {
        uRect(0, 0, 16, 16, dirt);
        boolean rock = t == 2 || t == 7, cold = t == 3 || t == 6;
        if (rock) {
            float[][] blk = {{0, 0, 6, 8}, {6, 0, 16, 8}, {0, 8, 11, 16}, {11, 8, 16, 16}};
            for (float[] k : blk) bevel(k[0], k[1], k[2], k[3], shade(dirt, 0.97f + 0.06f * (int) (k[0] % 3)), 0.5f);
            if (t == 2) { uCel(8.5f, 4, 0.9f, 1.3f, rgb(130, 200, 255)); uCel(3.2f, 12.2f, 0.8f, 1.1f, rgb(200, 140, 255)); }
            return;
        }
        int lite = shade(dirt, 1.12f);
        float[][] dots = {{3.5f, 4, 1.6f}, {11, 3, 1.2f}, {7.5f, 9.5f, 1.8f}, {13, 12, 1.4f}, {2.5f, 13, 1.1f}};
        for (float[] d : dots) {
            if (cold) {
                uCel(d[0], d[1], d[2] * 0.7f, d[2] * 0.45f, shade(dirt, 1.1f));
                uPix(d[0] - 0.3f, d[1] - 0.2f, 0xFFFFFFFF);
            } else {
                uOval(d[0] + 0.25f, d[1] + 0.3f, d[2], d[2] * 0.8f, dark);
                uOval(d[0], d[1], d[2] * 0.85f, d[2] * 0.68f, shade(dirt, 0.86f));
                uOval(d[0] - d[2] * 0.3f, d[1] - d[2] * 0.25f, d[2] * 0.3f, d[2] * 0.22f, lite);
            }
        }
        seed = 300 + t;
        for (int k = 0; k < 10; k++) uPix(rnd() * 16, rnd() * 16, shade(dirt, rnd() < 0.5f ? 1.1f : 0.9f));
    }

    private static void buildTilesHD() {
        for (int t = 0; t < 8; t++) {
            int top = THEME_GROUND[t][0], dirt = THEME_GROUND[t][1], dark = THEME_GROUND[t][2];
            boolean snow = t == 3 || t == 6, rock = t == 2 || t == 7;
            ground[t] = beginD(16, 16, 2);
            dirtHD(dirt, dark, t);
            for (int v = 0; v < 3; v++) {
                int id = beginD(16, 16, 2);
                if (v == 0) groundTop[t] = id;
                else if (v == 1) groundTopL[t] = id;
                else groundTopR[t] = id;
                dirtHD(dirt, dark, t);
                // camada de cima com borda ondulada (grama, neve ou musgo)
                int hi = shade(top, snow ? 1.0f : 1.25f), mid = top, lo = shade(top, rock ? 0.72f : 0.74f);
                for (int fx = 0; fx < ow; fx++) {
                    float x = fx / U;
                    float depth = snow ? 4.6f + 0.9f * (float) Math.sin(x * 0.8f + t) : rock ? 3.2f + 0.5f * (float) Math.sin(x * 1.3f)
                            : 4.4f + 1.2f * (float) Math.abs(Math.sin(x * Math.PI / 4));
                    int dpx = Math.round(depth * U);
                    for (int fy = 0; fy < dpx; fy++) {
                        float y = fy / U;
                        int c = y < 0.8f ? hi : (y > depth - 1.0f ? lo : (y < 1.8f ? shade(top, 1.1f) : mid));
                        pf(fx, fy, c);
                    }
                    // sombra da grama na terra
                    for (int k = 0; k < 2; k++) pf(fx, dpx + k, shade(gf(fx, dpx + k), 0.7f));
                }
                if (!snow && !rock) {
                    // laminas de grama e brilhos
                    for (int k = 0; k < 6; k++) {
                        float x = 1.2f + k * 2.7f;
                        uCap(x, 2.6f, x + 0.6f, 1.2f, 0.28f, shade(top, 0.82f));
                        uPix(x + 1.1f, 0.6f, shade(top, 1.4f));
                    }
                }
                if (snow) for (int k = 0; k < 5; k++) uPix(1.5f + k * 3.1f, 1.2f + (k % 2), 0xFFFFFFFF);
                if (rock && t == 2) for (int k = 0; k < 4; k++) uCel(2 + k * 4, 1.3f, 1.0f, 0.6f, rgb(110, 176, 140));
                // cantos arredondados e lateral
                if (v == 1 || v == 2) {
                    boolean left = v == 1;
                    for (int fy = 0; fy < oh; fy++)
                        for (int fx = 0; fx < ow; fx++) {
                            float x = left ? fx / U : 16 - (fx + 1) / U, y = fy / U;
                            float r = 2.2f;
                            if (x < r && y < r) {
                                float dx = r - x, dy = r - y;
                                if (dx * dx + dy * dy > r * r) { pf(fx, fy, 0); continue; }
                            }
                            if (x < 0.7f) pf(fx, fy, shade(gf(fx, fy), 0.62f));
                            else if (x < 1.6f && y > 4 && y < 9 + (fx % 3)) pf(fx, fy, shade(top, 0.86f));
                        }
                }
            }
        }
        STONE = beginD(16, 16, 2);
        int st = rgb(152, 152, 164);
        bevel(0, 0, 16, 16, st, 1);
        uCap(4, 4, 6.5f, 6, 0.3f, shade(st, 0.7f)); uCap(6.5f, 6, 6, 8, 0.3f, shade(st, 0.7f));
        uCap(10, 10, 12.5f, 11.5f, 0.3f, shade(st, 0.7f));
        uPix(3, 11, shade(st, 1.2f)); uPix(12, 4, shade(st, 1.2f));

        BRICK = beginD(16, 16, 2);
        int br = rgb(206, 112, 60), mortar = rgb(112, 56, 34);
        uRect(0, 0, 16, 16, mortar);
        for (int row = 0; row < 4; row++) {
            float y0 = row * 4, off = (row % 2) * 4;
            for (int b = -1; b < 3; b++) {
                float x0 = b * 8 + off;
                bevel(Math.max(0, x0 + 0.5f), y0 + 0.5f, Math.min(16, x0 + 8), y0 + 4, shade(br, 0.96f + 0.05f * ((b + row) & 1)), 0.5f);
            }
        }

        // bloco de cristal (premiado): moldura chanfrada, rebites e gema facetada com brilho que corre
        for (int f = 0; f < 4; f++) {
            crystal[f] = beginD(16, 16, 2);
            int c = rgb(70, 150, 232), rim = rgb(34, 66, 146);
            uRect(0, 0, 16, 16, rim);
            bevel(0.5f, 0.5f, 15.5f, 15.5f, c, 1);
            for (float[] rv : new float[][]{{2.6f, 2.6f}, {13.4f, 2.6f}, {2.6f, 13.4f}, {13.4f, 13.4f}}) {
                uCel(rv[0], rv[1], 0.7f, 0.7f, shade(c, 0.72f));
                uPix(rv[0] - 0.3f, rv[1] - 0.3f, shade(c, 1.4f));
            }
            int gem = rgb(255, 228, 84);
            for (int fy = 0; fy < oh; fy++)
                for (int fx = 0; fx < ow; fx++) {
                    float x = fx / U - 8, y = fy / U - 8;
                    if (Math.abs(x) + Math.abs(y) * 0.85f > 4.6f) continue;
                    int col = gem;
                    if (x < 0 && y < 0) col = shade(gem, 1.18f);
                    else if (x > 0 && y > 0) col = shade(gem, 0.72f);
                    else if (x > 0) col = shade(gem, 0.9f);
                    // faixa de brilho que corre pela gema
                    float band = x + y + 6 - f * 3.2f;
                    if (band > -0.6f && band < 0.6f) col = 0xFFFFFFFF;
                    pf(fx, fy, col);
                }
            uCap(5.6f, 7.8f, 7.8f, 5.6f, 0.25f, 0xFFFFFFFF);
        }
        USED = beginD(16, 16, 2);
        int u = rgb(152, 112, 72);
        uRect(0, 0, 16, 16, shade(u, 0.55f));
        bevel(0.5f, 0.5f, 15.5f, 15.5f, u, 1);
        for (float[] rv : new float[][]{{2.6f, 2.6f}, {13.4f, 2.6f}, {2.6f, 13.4f}, {13.4f, 13.4f}}) uCel(rv[0], rv[1], 0.7f, 0.7f, shade(u, 0.7f));

        // plataforma semi-solida (tabua com veios e pregos)
        int wood = rgb(208, 152, 82);
        for (int v = 0; v < 3; v++) {
            int id = beginD(16, 16, 2);
            if (v == 0) SEMI = id;
            else if (v == 1) SEMI_L = id;
            else SEMI_R = id;
            bevel(v == 1 ? 0.5f : 0, 0, v == 2 ? 15.5f : 16, 6, wood, 0.8f);
            uCap(1, 2.6f, 6, 2.9f, 0.2f, shade(wood, 0.82f));
            uCap(8, 3.4f, 14.5f, 3.2f, 0.2f, shade(wood, 0.82f));
            uCel(3, 4.2f, 0.55f, 0.55f, rgb(120, 110, 110));
            uCel(13, 4.2f, 0.55f, 0.55f, rgb(120, 110, 110));
        }
        CASTLE = beginD(16, 16, 2);
        int ca = rgb(102, 98, 114), cm = rgb(56, 52, 66);
        uRect(0, 0, 16, 16, cm);
        for (int row = 0; row < 2; row++)
            for (int b = -1; b < 2; b++) {
                float x0 = b * 8 + (row % 2) * 4 + 4, y0 = row * 8;
                bevel(Math.max(0, x0 + 0.5f), y0 + 0.5f, Math.min(16, x0 + 8), y0 + 8, shade(ca, 0.95f + 0.08f * ((b + row + 2) % 2)), 0.6f);
            }
        K = 1;
    }

    private static void buildTiles() {
        for (int t = 0; t < 8; t++) {
            int top = THEME_GROUND[t][0], dirt = THEME_GROUND[t][1], dark = THEME_GROUND[t][2];
            boolean snow = t == 3 || t == 6, rock = t == 2 || t == 7;
            seed = 100 + t;
            ground[t] = begin(16, 16);
            dirtTile(dirt, dark, t);
            for (int v = 0; v < 3; v++) {
                int id = begin(16, 16);
                if (v == 0) groundTop[t] = id;
                else if (v == 1) groundTopL[t] = id;
                else groundTopR[t] = id;
                seed = 100 + t + v * 31;
                dirtTile(dirt, dark, t);
                // camada do topo: grama com laminas, neve com gotas, pedra com musgo
                for (int x = 0; x < 16; x++) {
                    int depth = snow ? 5 + (int) (1.6 * Math.sin(x * 0.9 + t)) : rock ? 3 + ((x * 5 + t) % 4 == 0 ? 1 : 0)
                            : 4 + ((x * 7 + t) % 3 == 0 ? 2 : (x % 4 == 1 ? 1 : 0));
                    int lightT = shade(top, snow ? 1.0f : 1.22f), midT = top, darkT = shade(top, rock ? 0.7f : 0.72f);
                    for (int y = 0; y < depth; y++) {
                        int c = y == 0 ? lightT : (y == depth - 1 ? darkT : (y == 1 ? shade(top, 1.08f) : midT));
                        p(x, y, c);
                    }
                    // sombra que a grama faz na terra
                    p(x, depth, shade(get(x, depth), 0.72f));
                    if (!snow && !rock && (x * 5 + t) % 4 == 0) p(x, 0, 0); // pontas das laminas
                }
                if (!snow && !rock) {
                    for (int x = 1; x < 16; x += 3) p(x, 2 + (x % 2), shade(top, 0.86f));
                    for (int x = 2; x < 16; x += 5) p(x, 1, shade(top, 1.3f));
                }
                if (snow) for (int k = 0; k < 4; k++) p((int) (rnd() * 16), 1 + (int) (rnd() * 2), 0xFFFFFFFF);
                if (rock && t == 2) for (int x = 0; x < 16; x += 4) p(x + 1, 1, rgb(110, 170, 140)); // musgo na caverna
                // cantos arredondados e lateral com a grama descendo
                if (v == 1) {
                    p(0, 0, 0); p(1, 0, 0); p(0, 1, 0);
                    for (int y = 2; y < 16; y++) p(0, y, shade(get(0, y), 0.65f));
                    for (int y = 2; y < 8; y++) if (y < 6 || y % 2 == 0) p(1, y, shade(top, 0.85f));
                }
                if (v == 2) {
                    p(15, 0, 0); p(14, 0, 0); p(15, 1, 0);
                    for (int y = 2; y < 16; y++) p(15, y, shade(get(15, y), 0.6f));
                    for (int y = 2; y < 8; y++) if (y < 6 || y % 2 == 1) p(14, y, shade(top, 0.8f));
                }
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
        buildTilesHD(); // substitui terra, tijolo, cristal, pedra, tabua e castelo por versoes 2x
    }

    private static void buildDeco() {
        for (int k = 0; k < 2; k++) {
            grassTuft[k] = begin(16, 8);
            int g = rgb(80, 190, 70);
            for (int b = 0; b < 5; b++) {
                int x = 2 + b * 3 - k, hgt = 3 + ((b + k) % 3) * 2;
                for (int y = 0; y < hgt; y++) p(x + (y > hgt / 2 && b % 2 == 0 ? 1 : 0), 7 - y, y == hgt - 1 ? shade(g, 1.3f) : shade(g, 0.85f + y * 0.06f));
            }
        }
        int[] petals = {rgb(240, 70, 80), rgb(255, 214, 60), rgb(150, 160, 255)};
        for (int k = 0; k < 3; k++) {
            flowerDeco[k] = begin(8, 12);
            rect(3, 4, 3, 11, rgb(60, 150, 60));
            p(2, 8, rgb(80, 180, 70)); p(4, 9, rgb(80, 180, 70)); p(1, 7, rgb(80, 180, 70));
            int c = petals[k];
            p(3, 1, c); p(2, 2, c); p(4, 2, c); p(3, 3, c); p(2, 1, shade(c, 1.2f));
            p(3, 2, rgb(255, 240, 150));
            outline(INK);
        }
        MUSHROOM = begin(16, 16);
        oval(8, 9, 6, 4.5f, rgb(200, 130, 70));
        rect(2, 9, 13, 10, rgb(200, 130, 70));
        rect(6, 10, 9, 15, rgb(250, 236, 210));
        p(5, 7, rgb(250, 230, 190)); p(10, 7, rgb(250, 230, 190)); p(8, 5, rgb(250, 230, 190));
        outline(INK);
        FENCE = begin(16, 16);
        int wd = rgb(200, 150, 90);
        rect(2, 4, 4, 15, wd); rect(11, 4, 13, 15, wd);
        p(3, 3, wd); p(12, 3, wd);
        rect(0, 7, 15, 8, shade(wd, 0.9f)); rect(0, 12, 15, 13, shade(wd, 0.9f));
        outline(INK);
        SIGN = begin(16, 16);
        rect(7, 8, 8, 15, rgb(150, 100, 60));
        rect(1, 2, 13, 8, rgb(210, 160, 96));
        p(14, 5, rgb(210, 160, 96)); p(14, 4, rgb(210, 160, 96)); p(14, 6, rgb(210, 160, 96)); p(15, 5, rgb(210, 160, 96));
        hline(3, 11, 5, rgb(120, 80, 40)); p(10, 4, rgb(120, 80, 40)); p(10, 6, rgb(120, 80, 40));
        outline(INK);
        ROCK = begin(16, 8);
        ovalShaded(8, 6, 6, 4, rgb(160, 156, 150));
        outline(INK);
        for (int k = 0; k < 2; k++) {
            crystalDeco[k] = begin(16, 16);
            int c = k == 0 ? rgb(120, 200, 255) : rgb(200, 150, 255);
            for (int s2 = 0; s2 < 3; s2++) {
                int cx = 4 + s2 * 4, hgt = 6 + (s2 == 1 ? 5 : 0);
                for (int y = 0; y < hgt; y++) {
                    int hw = y < 2 ? y / 2 : 1;
                    hline(cx - hw, cx + hw, 15 - hgt + y + 1, y < 2 ? 0xFFFFFFFF : (y % 3 == 0 ? shade(c, 1.2f) : c));
                }
            }
            outline(INK);
        }
        for (int f = 0; f < 3; f++) {
            torch[f] = begin(8, 16);
            rect(3, 8, 4, 15, rgb(120, 80, 50));
            rect(2, 7, 5, 8, rgb(90, 90, 100));
            int fh = 4 + (f == 1 ? 1 : 0);
            for (int y = 0; y < fh; y++) {
                int hw = y < 1 ? 0 : (y < 3 ? 1 : 2);
                int sx = f == 2 && y < 2 ? 1 : 0;
                hline(3 - hw + sx, 4 + hw + sx - (hw == 2 ? 1 : 0), 7 - fh + y, y < 2 ? rgb(255, 240, 150) : rgb(255, 150, 40));
            }
            p(3, 5, rgb(255, 255, 220));
        }
        CHAIN = begin(8, 32);
        for (int y = 0; y < 32; y += 4) {
            int c = rgb(130, 130, 145);
            if ((y / 4) % 2 == 0) { rect(2, y, 5, y + 3, c); rect(3, y + 1, 4, y + 2, 0); }
            else { rect(3, y, 4, y + 3, shade(c, 1.2f)); }
        }
        REED_DECO = begin(16, 16);
        for (int k = 0; k < 3; k++) {
            int x = 4 + k * 4;
            rect(x, 4 + k, x, 15, rgb(110, 130, 70));
            rect(x, 1 + k, x + 1, 4 + k, rgb(120, 80, 50));
        }
        ICICLE = begin(16, 16);
        for (int k = 0; k < 3; k++) {
            int x = 3 + k * 5, len = 6 + (k == 1 ? 6 : 0);
            for (int y = 0; y < len; y++) {
                int hw = y < len - 3 ? 1 : 0;
                hline(x - hw, x + hw, y, y % 3 == 0 ? 0xFFFFFFFF : rgb(190, 230, 255));
            }
        }
        STALAC_DECO = begin(16, 16);
        for (int k = 0; k < 2; k++) {
            int x = 5 + k * 6, len = 9 - k * 3;
            for (int y = 0; y < len; y++) {
                int hw = (len - y) / 3;
                hline(x - hw, x + hw, y, shade(rgb(100, 104, 128), 1.1f - y * 0.03f));
            }
        }
        LILY = begin(16, 8);
        oval(8, 5, 7, 2.5f, rgb(70, 150, 70));
        p(8, 4, rgb(30, 70, 40)); p(9, 5, rgb(30, 70, 40));
        p(5, 3, rgb(250, 160, 200)); p(4, 2, rgb(255, 200, 230)); p(6, 2, rgb(255, 200, 230));
        SNOWBUSH = begin(16, 16);
        ovalShaded(8, 10, 7, 5.5f, rgb(70, 140, 110));
        oval(8, 7, 6, 3, rgb(245, 250, 255));
        p(5, 6, rgb(210, 230, 250)); p(11, 7, rgb(210, 230, 250));
        outline(INK);
        BUSH_SMALL = begin(16, 16);
        ovalShaded(5, 10, 5, 5, rgb(60, 160, 70));
        ovalShaded(11, 9, 5, 6, rgb(70, 175, 80));
        p(10, 6, rgb(170, 230, 150)); p(4, 8, rgb(170, 230, 150));
        outline(INK);
        BANNER = begin(16, 32);
        rect(1, 0, 14, 1, rgb(200, 170, 60));
        for (int y = 2; y < 28; y++) {
            int inset = y > 22 ? (y - 22) : 0;
            hline(2 + inset, 13 - inset, y, y % 6 == 0 ? rgb(150, 30, 50) : rgb(180, 40, 60));
        }
        // emblema do corvo
        rect(6, 9, 9, 13, rgb(30, 24, 40)); p(10, 10, rgb(240, 200, 60)); p(5, 8, rgb(30, 24, 40)); p(10, 8, rgb(30, 24, 40));
        WINDOW_GLOW = begin(16, 32);
        rect(3, 6, 12, 28, rgb(40, 34, 60));
        oval(8, 8, 5, 5, rgb(40, 34, 60));
        rect(4, 8, 11, 27, rgb(255, 190, 90));
        oval(8, 8, 4, 4, rgb(255, 210, 120));
        rect(7, 4, 8, 27, rgb(40, 34, 60)); hline(4, 11, 16, rgb(40, 34, 60));
        // furo redondo (transicao entre telas): preto com circulo transparente
        HOLE = begin(64, 64);
        for (int y = 0; y < 64; y++)
            for (int x = 0; x < 64; x++) {
                float dx = x + 0.5f - 32, dy = y + 0.5f - 32;
                if (dx * dx + dy * dy > 31.5f * 31.5f) p(x, y, 0xFF000000);
            }
        // brilho radial suave (luz de tochas, moedas, poderes)
        GLOW = begin(32, 32);
        for (int y = 0; y < 32; y++)
            for (int x = 0; x < 32; x++) {
                float dx = (x + 0.5f - 16) / 16, dy = (y + 0.5f - 16) / 16;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 1) {
                    int a = (int) (255 * (1 - d) * (1 - d));
                    p(x, y, argb(a, 255, 255, 255));
                }
            }
    }

    private static void dirtTile(int dirt, int dark, int t) {
        rect(0, 0, 15, 15, dirt);
        // textura em manchas (ruido suave, repete sem costura de 16 em 16)
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                double n = Math.sin((x + t) * 0.785) * Math.cos((y * 2 + x) * 0.39) + Math.sin((x * 3 + y) * 0.39 + t);
                if (n > 1.1) p(x, y, shade(dirt, 1.1f));
                else if (n < -1.1) p(x, y, shade(dirt, 0.9f));
                float r = rnd();
                if (r < 0.07f) p(x, y, dark);
                else if (r < 0.11f) p(x, y, shade(dirt, 1.15f));
            }
        if (t == 2 || t == 7) {
            // pedra: blocos com juntas, luz em cima e sombra embaixo
            int[][] blk = {{0, 0, 4, 7}, {5, 0, 15, 7}, {0, 8, 11, 15}, {12, 8, 15, 15}};
            for (int[] k : blk) {
                hline(k[0], k[2], k[1], shade(dirt, 1.18f));
                hline(k[0], k[2], k[3], dark);
                rect(k[2], k[1], k[2], k[3], dark);
            }
            if (t == 2) { p(8, 4, rgb(130, 200, 255)); p(3, 12, rgb(200, 140, 255)); } // brilhos de cristal
        } else if (t == 3 || t == 6) {
            // neve/gelo: veios claros
            for (int k = 0; k < 3; k++) {
                int x = (int) (rnd() * 12) + 2, y = (int) (rnd() * 12) + 2;
                p(x, y, 0xFFFFFFFF); p(x + 1, y - 1, shade(dirt, 1.12f));
            }
        } else {
            // pedrinhas arredondadas com luz e sombra
            for (int k = 0; k < 1; k++) {
                int x = (int) (rnd() * 12) + 1, y = (int) (rnd() * 11) + 4;
                int st = shade(dirt, 1.25f);
                hline(x, x + 2, y, st); hline(x, x + 2, y + 1, shade(st, 0.8f));
                p(x, y, shade(st, 1.2f)); p(x + 3, y + 1, dark); hline(x, x + 2, y + 2, dark);
            }
            // raizes finas
            int rx0 = (int) (rnd() * 10) + 2;
            for (int y = 6; y < 11; y++) p(rx0 + (y % 3 == 0 ? 1 : 0), y, shade(dark, 0.85f));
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
    /** Brilho de 1 pixel fino no olho (posicao em unidades). */
    private static void shine(float x, float y) { pf((int) (x * K), (int) (y * K), 0xFFFFFFFF); }

    /** Segmento grosso em unidades (escala K). */
    private static void capL(float ax, float ay, float bx, float by, float r, int c) { capsule(ax * K, ay * K, bx * K, by * K, r * K, c); }

    private static void buildEnemies() {
        int nut = rgb(200, 130, 62), cap = rgb(124, 78, 38), feet = rgb(74, 46, 30);
        // Bolota: noz brava com chapeu quadriculado
        for (int f = 0; f < 3; f++) {
            acorn[f] = beginD(20, 20, 3);
            if (f == 2) {
                uCel(10, 17.4f, 8, 2.6f, nut);
                uClip(10, 16.2f, 8.6f, 2.4f, cap, 16.4f);
                uCap(6.6f, 17.2f, 8.4f, 18.2f, 0.3f, INK); uCap(6.6f, 18.2f, 8.4f, 17.2f, 0.3f, INK);
                uCap(11.6f, 17.2f, 13.4f, 18.2f, 0.3f, INK); uCap(11.6f, 18.2f, 13.4f, 17.2f, 0.3f, INK);
                outlineBold(INK);
                continue;
            }
            // pes (andando: alternam)
            uCel(f == 0 ? 6 : 6.8f, f == 0 ? 18.6f : 19, 2.3f, 1.3f, feet);
            uCel(f == 0 ? 14 : 13.2f, f == 0 ? 19 : 18.6f, 2.3f, 1.3f, shade(feet, 0.85f));
            uCel(10, 12.6f, 6.8f, 6, nut);
            uClip(10, 8.2f, 8, 4.6f, cap, 10.2f);
            for (int fy = (int) (4 * U); fy < 10.2f * U; fy++)
                for (int fx = 0; fx < ow; fx++) {
                    int c = gf(fx, fy);
                    if (c != 0 && ((fx / 4 + fy / 4) % 2 == 0)) pf(fx, fy, shade(c, 1.18f));
                }
            for (int fx = (int) (2 * U); fx < 18 * U; fx++) pf(fx, (int) (10.1f * U), shade(cap, 0.7f));
            uCapCel(10, 4.2f, 10.8f, 1.6f, 0.8f, rgb(96, 62, 30));
            // olhos bravos olhando para a esquerda
            uOval(7.4f, 12.6f, 1.55f, 2.1f, 0xFFFFFFFF);
            uOval(12.4f, 12.6f, 1.55f, 2.1f, 0xFFFFFFFF);
            uOval(6.9f, 13, 0.85f, 1.3f, INK);
            uOval(11.9f, 13, 0.85f, 1.3f, INK);
            uPix(6.7f, 12.5f, 0xFFFFFFFF); uPix(11.7f, 12.5f, 0xFFFFFFFF);
            uCap(5.4f, 10.2f, 8.8f, 11.3f, 0.5f, INK);
            uCap(11.1f, 11.3f, 14.4f, 10.2f, 0.5f, INK);
            // boca com dentinho
            uCap(8.3f, 16.4f, 11.7f, 16.0f, 0.32f, INK);
            uPix(9.2f, 16.6f, 0xFFFFFFFF); uPix(9.5f, 16.6f, 0xFFFFFFFF);
            outlineBold(INK);
        }
        // Caracol: corpo verde, olhos nas antenas, concha em espiral
        int body = rgb(160, 216, 96), sh = rgb(240, 128, 70);
        for (int f = 0; f < 2; f++) {
            snail[f] = beginD(20, 20, 3);
            float st = f * 0.7f;
            uCapCel(3, 18.2f, 15.5f + st, 18.2f, 1.6f, body);
            uCapCel(15.5f + st, 18, 16.4f + st, 11.5f, 1.9f, body);
            uCap(15.4f + st, 11.5f, 14.6f + st, 6.6f - f * 0.4f, 0.45f, body);
            uCap(17.2f + st, 11.5f, 18.1f + st, 7.0f - f * 0.4f, 0.45f, body);
            for (int k = 0; k < 2; k++) {
                float ex = (k == 0 ? 14.5f : 18.1f) + st, ey = (k == 0 ? 6.2f : 6.6f) - f * 0.4f;
                uOval(ex, ey, 1.1f, 1.2f, 0xFFFFFFFF);
                uOval(ex + 0.35f, ey + 0.2f, 0.55f, 0.7f, INK);
                uPix(ex + 0.15f, ey - 0.15f, 0xFFFFFFFF);
            }
            uCap(16.2f + st, 14.2f, 17.6f + st, 14.0f, 0.3f, rgb(60, 110, 40));
            shellArt3(8.4f, 12.3f - f * 0.3f, 6.1f, sh, 0);
            outlineBold(INK);
        }
        for (int f = 0; f < 4; f++) {
            shell[f] = beginD(20, 20, 3);
            shellArt3(10, 13.4f, 6.6f, sh, f);
            outlineBold(INK);
        }
        // Abelha
        for (int f = 0; f < 2; f++) {
            bee[f] = beginD(20, 20, 3);
            int y = rgb(252, 208, 52);
            uCap(4.2f, 12.6f, 1.6f, 13.4f, 0.55f, INK); // ferrao
            uCel(9.4f, 12.2f, 5.6f, 4.4f, y);
            for (int fy = 0; fy < oh; fy++)
                for (int fx = 0; fx < ow; fx++) {
                    int c = gf(fx, fy);
                    if (c == 0 || fx > 13 * U) continue;
                    float x = fx / U;
                    if ((x > 6.2f && x < 7.6f) || (x > 9.6f && x < 11.0f)) pf(fx, fy, shade(INK, 1.3f));
                }
            uCel(15, 10.6f, 3.3f, 3.2f, rgb(54, 46, 60));
            uOval(15.9f, 10.2f, 1.25f, 1.55f, 0xFFFFFFFF);
            uOval(16.3f, 10.4f, 0.65f, 0.95f, INK);
            uPix(16.0f, 9.8f, 0xFFFFFFFF);
            uCap(14.6f, 7.8f, 13.6f, 5.2f, 0.3f, INK); uCap(16.4f, 7.8f, 17.2f, 5.4f, 0.3f, INK);
            uOval(13.6f, 5.0f, 0.6f, 0.6f, INK); uOval(17.3f, 5.2f, 0.6f, 0.6f, INK);
            uCap(16.2f, 12.6f, 17.4f, 12.3f, 0.25f, rgb(240, 120, 120));
            outlineBold(INK);
            int wing = argb(190, 232, 246, 255), wingE = argb(230, 255, 255, 255);
            if (f == 0) {
                uOval(7.5f, 5.6f, 3.2f, 3.6f, wing);
                uOval(10.9f, 5.0f, 2.6f, 3.0f, wingE);
            } else {
                uOval(6, 8.3f, 3.9f, 2.0f, wing);
                uOval(10.5f, 7.9f, 3.2f, 1.8f, wingE);
            }
        }
        // Espinhudo: cupula vermelha com espinhos brancos
        for (int f = 0; f < 2; f++) {
            spiky[f] = beginD(20, 20, 3);
            int red = rgb(228, 56, 60), bone = rgb(244, 240, 230);
            for (int k = 0; k < 7; k++) {
                double a = Math.PI + (k + 0.5) * Math.PI / 7 + (f == 1 ? 0.1 : 0);
                float bx = 10 + (float) Math.cos(a) * 5.4f, by = 13.2f + (float) Math.sin(a) * 4.6f;
                float tx = 10 + (float) Math.cos(a) * 9.2f, ty = 13.2f + (float) Math.sin(a) * 8.4f;
                uCapCel(bx, by, (bx + tx) / 2, (by + ty) / 2, 1.1f, bone);
                uCap((bx + tx) / 2, (by + ty) / 2, tx, ty, 0.45f, bone);
            }
            uCel(f == 0 ? 6 : 6.8f, 18.9f, 2.2f, 1.2f, rgb(250, 214, 110));
            uCel(f == 0 ? 14 : 13.2f, 19.1f, 2.2f, 1.2f, rgb(230, 190, 90));
            uCel(10, 13.6f, 7, 5.8f, red);
            uOval(13.4f, 13.4f, 1.6f, 2.1f, 0xFFFFFFFF);
            uOval(14, 13.8f, 0.85f, 1.3f, INK);
            uPix(13.8f, 13.1f, 0xFFFFFFFF);
            uCap(11.6f, 10.8f, 15, 11.8f, 0.5f, INK);
            uCap(14.4f, 16.6f, 16.4f, 16.4f, 0.3f, INK);
            outlineBold(INK);
        }
        // Morcego
        for (int f = 0; f < 3; f++) {
            bat[f] = beginD(20, 20, 3);
            int pur = rgb(134, 84, 176), wingc = rgb(98, 58, 134);
            if (f == 2) {
                uCel(10, 10.5f, 4, 7, wingc);
                uCap(10, 0.5f, 10, 3.6f, 0.6f, INK);
                uOval(8.7f, 13.6f, 0.6f, 0.6f, rgb(255, 90, 90)); uOval(11.3f, 13.6f, 0.6f, 0.6f, rgb(255, 90, 90));
                outlineBold(INK);
                continue;
            }
            for (int side = -1; side <= 1; side += 2) {
                float tipY = f == 0 ? 3.0f : 16.5f;
                for (int k = 0; k < 4; k++) {
                    float tx = 10 + side * (9.2f - k * 1.6f), ty = tipY + (f == 0 ? k * 1.9f : -k * 1.9f);
                    uCapCel(10 + side * 2.4f, 10, tx, ty, 1.35f, wingc);
                }
                uCap(10 + side * 2.4f, 9.6f, 10 + side * 9.2f, tipY, 0.35f, shade(wingc, 1.35f));
            }
            uCap(7.6f, 7.4f, 7.0f, 4.6f, 0.8f, pur); uCap(12.4f, 7.4f, 13.0f, 4.6f, 0.8f, pur);
            uCel(10, 10, 3.8f, 3.6f, pur);
            uOval(8.6f, 9.6f, 0.9f, 1.0f, rgb(255, 90, 90)); uOval(11.4f, 9.6f, 0.9f, 1.0f, rgb(255, 90, 90));
            uPix(8.4f, 9.3f, 0xFFFFFFFF); uPix(11.2f, 9.3f, 0xFFFFFFFF);
            uPix(9.2f, 12.2f, 0xFFFFFFFF); uPix(10.8f, 12.2f, 0xFFFFFFFF);
            outlineBold(INK);
        }
        // Rei Corvo (chefe): 40x40 unidades
        for (int f = 0; f < 3; f++) {
            crow[f] = beginD(40, 40, 2);
            int black = rgb(54, 52, 76), wingc = rgb(74, 68, 102), belly = rgb(96, 90, 126), gold = rgb(252, 202, 44);
            // cauda em leque
            for (int k = 0; k < 4; k++) uCapCel(13, 26, 2 + k * 0.6f, 16 + k * 3.6f, 2.4f, k % 2 == 0 ? black : shade(black, 0.85f));
            // pernas
            int leg = rgb(250, 152, 40);
            uCap(15.5f, 33, 15, 38.2f, 0.9f, leg); uCap(22.5f, 33, 23, 38.2f, 0.9f, leg);
            for (int k = -1; k <= 1; k++) { uCap(15, 38.2f, 15 + k * 1.8f + 1, 39.4f, 0.5f, leg); uCap(23, 38.2f, 23 + k * 1.8f + 1, 39.4f, 0.5f, leg); }
            uCel(19, 25.5f, 12, 10.5f, black);
            uCel(21.5f, 28, 7, 6.5f, belly);
            for (int k = 0; k < 4; k++) uCap(17 + k * 2.2f, 26 + (k % 2), 18.2f + k * 2.2f, 27.4f + (k % 2), 0.3f, shade(belly, 0.8f));
            // cabeca
            uCel(28, 14.5f, 8, 7.6f, black);
            // bico
            for (int k = 0; k < 4; k++) uCapCel(33, 14.2f + k * 0.8f, 39.4f, 16.6f, 1.6f - k * 0.25f, k < 2 ? gold : rgb(222, 150, 30));
            uCap(33.4f, 16.4f, 39, 16.6f, 0.3f, rgb(160, 100, 20));
            if (f == 2) {
                uCap(28.4f, 11.6f, 31.4f, 14.6f, 0.45f, 0xFFFFFFFF); uCap(28.4f, 14.6f, 31.4f, 11.6f, 0.45f, 0xFFFFFFFF);
            } else {
                uOval(30, 13.2f, 2.3f, 2.6f, 0xFFFFFFFF);
                uOval(30.6f, 13.6f, 1.35f, 1.7f, rgb(220, 30, 44));
                uOval(30.8f, 13.7f, 0.6f, 0.9f, INK);
                uPix(30.2f, 12.9f, 0xFFFFFFFF);
                uCap(26.6f, 9.6f, 33.2f, 11.2f, 0.8f, INK);
            }
            // coroa
            uCapCel(22.5f, 7.6f, 32.5f, 7.6f, 1.3f, gold);
            for (int k = 0; k < 3; k++) {
                float px2 = 23.5f + k * 4.2f;
                uCap(px2, 7.4f, px2 + 0.4f, 2.6f, 0.9f, k == 1 ? gold : rgb(226, 170, 30));
                uCel(px2 + 0.4f, 2.4f, 0.9f, 0.9f, gold);
            }
            uCel(27.7f, 7.6f, 1.1f, 1.0f, rgb(232, 40, 84));
            // asa
            if (f == 1) {
                for (int k = 0; k < 5; k++) uCapCel(16, 24, 4 + k * 2.6f, 4 + k * 0.7f, 2.4f, k % 2 == 0 ? wingc : shade(wingc, 0.88f));
                uCap(16, 24, 5, 4.5f, 0.45f, shade(wingc, 1.3f));
            } else if (f == 2) {
                for (int k = 0; k < 4; k++) uCapCel(16, 24, 2, 26 + k * 3, 2.2f, k % 2 == 0 ? wingc : shade(wingc, 0.88f));
            } else {
                uCel(15, 26, 8.5f, 5.8f, wingc);
                for (int k = 0; k < 4; k++) uCap(8 + k * 2.4f, 27 + k * 0.6f, 18 + k * 1.2f, 28.5f + k * 0.4f, 0.3f, shade(wingc, 0.75f));
            }
            outlineBold(INK);
        }
        CROW_FEATHER = beginD(18, 9, 3);
        for (int k = 0; k < 6; k++) uCap(2.5f + k * 2.2f, 4.5f, 4 + k * 2.2f, 1.6f + (k % 2), 0.9f, rgb(74, 68, 102));
        for (int k = 0; k < 6; k++) uCap(2.5f + k * 2.2f, 4.5f, 4 + k * 2.2f, 7.4f - (k % 2), 0.9f, rgb(64, 58, 90));
        uCap(0.6f, 4.5f, 17.2f, 4.5f, 0.45f, rgb(150, 140, 180));
        outlineBold(INK);
        K = 1;
    }

    /** Concha em espiral (f gira a espiral em quartos de volta). */
    private static void shellArt3(float cx, float cy, float r, int c, int f) {
        uCel(cx, cy, r, r * 0.92f, c);
        int d = shade(c, 0.6f);
        double rot = f * Math.PI / 2;
        for (int k = 0; k < 400; k++) {
            double t = k / 400.0;
            double a = t * 1.8 * Math.PI * 2 + rot;
            double rr = (1 - t) * (r - 1.0);
            uOval((float) (cx + Math.cos(a) * rr), (float) (cy + Math.sin(a) * rr * 0.92), 0.28f, 0.28f, d);
        }
        uOval(cx - r * 0.45f, cy - r * 0.55f, r * 0.14f, r * 0.1f, 0xFFFFFFFF);
        // aba de baixo
        uCapCel(cx - r * 0.85f, cy + r * 0.82f, cx + r * 0.85f, cy + r * 0.82f, 0.7f, shade(c, 0.85f));
    }

    /** Copia um sprite como silhueta branca (efeito de golpe). */
    private static int whiteCopy(int src) {
        int w = rw[src], h = rh[src];
        int id = begin(w, h);
        rs[id] = rs[src];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) {
                int c = px[(ry[src] + y) * SIZE + rx[src] + x];
                if ((c >>> 24) > 0) p(x, y, ((c >>> 24) << 24) | 0xFFFFFF);
            }
        return id;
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
                small[who][pose] = beginD(20, 22, PD);
                person(who, palette(who, 0), pose, false);
            }
        newShelf();
        for (int who = 0; who < 2; who++)
            for (int pal = 0; pal < 3; pal++)
                for (int pose = 0; pose < POSES; pose++) {
                    big[who][pal][pose] = beginD(20, 36, PD);
                    person(who, palette(who, pal), pose, true);
                }
        newShelf();
        for (int who = 0; who < 2; who++) {
            portrait[who][0] = beginD(20, 36, PD);
            person(who, palette(who, 0), P_STAND, true);
        }
    }

    /** Densidade dos bonecos: 3x3 pixels por unidade do jogo. */
    private static final int PD = 3;
    /** Escala da pintura em unidades (pixels finos por unidade). */
    private static float U = 1;

    /** Regiao w x h (em unidades) com densidade d, pintada em pixels finos. */
    private static int beginD(int w, int h, int d) {
        K = 1;
        int id = begin(w * d, h * d);
        rs[id] = (byte) d;
        U = d;
        return id;
    }

    // ---- primitivas finas
    /** Segmento grosso: pinta tudo a distancia <= r do segmento a-b (coordenadas finas). */
    private static void capsule(float ax, float ay, float bx, float by, float r, int c) {
        capsuleCel(ax, ay, bx, by, r, c, false);
    }

    /** Segmento grosso com luz em cima/esquerda e sombra embaixo/direita (estilo desenho animado). */
    private static void capsuleCel(float ax, float ay, float bx, float by, float r, int c, boolean cel) {
        int x0 = (int) Math.floor(Math.min(ax, bx) - r - 1), x1 = (int) Math.ceil(Math.max(ax, bx) + r + 1);
        int y0 = (int) Math.floor(Math.min(ay, by) - r - 1), y1 = (int) Math.ceil(Math.max(ay, by) + r + 1);
        float vx = bx - ax, vy = by - ay, l2 = vx * vx + vy * vy;
        int hi = shade(c, 1.16f), lo = shade(c, 0.8f);
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) {
                float qx = x + 0.5f, qy = y + 0.5f;
                float t = l2 == 0 ? 0 : ((qx - ax) * vx + (qy - ay) * vy) / l2;
                t = Math.max(0, Math.min(1, t));
                float dx = qx - (ax + t * vx), dy = qy - (ay + t * vy);
                if (dx * dx + dy * dy > r * r) continue;
                int col = c;
                if (cel && r > 1.5f) {
                    float s = (dx * 0.6f + dy * 0.8f) / r;
                    if (s > 0.42f) col = lo;
                    else if (s < -0.6f) col = hi;
                }
                pf(x, y, col);
            }
    }

    /** Oval com 3 tons (luz, base, sombra) e brilho, coordenadas finas. */
    private static void ovalCel(float cx, float cy, float rx2, float ry2, int c) {
        int hi = shade(c, 1.15f), lo = shade(c, 0.8f), sp = shade(c, 1.3f);
        int x0 = Math.max(0, (int) (cx - rx2 - 1)), x1 = Math.min(ow - 1, (int) (cx + rx2 + 1));
        int y0 = Math.max(0, (int) (cy - ry2 - 1)), y1 = Math.min(oh - 1, (int) (cy + ry2 + 1));
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) {
                float dx = (x + 0.5f - cx) / rx2, dy = (y + 0.5f - cy) / ry2;
                float d = dx * dx + dy * dy;
                if (d > 1f) continue;
                int col = c;
                float s = dx * 0.6f + dy * 0.8f;
                if (s > 0.38f && d > 0.25f) col = lo;
                else if (s < -0.45f && d > 0.3f) col = hi;
                float hx = dx + 0.42f, hy = dy + 0.5f;
                if (hx * hx + hy * hy < 0.025f) col = sp;
                pf(x, y, col);
            }
    }

    /** Oval sombreado so acima de yMax (calota do gorro, franja). */
    private static void ovalShadedClip(float cx, float cy, float rx2, float ry2, int c, float yMax) {
        int hi = shade(c, 1.15f), lo = shade(c, 0.82f);
        for (int y = 0; y < oh && y + 0.5f < yMax; y++)
            for (int x = 0; x < ow; x++) {
                float dx = (x + 0.5f - cx) / rx2, dy = (y + 0.5f - cy) / ry2;
                float d = dx * dx + dy * dy;
                if (d > 1f) continue;
                float s = dx * 0.7f + dy * 0.7f;
                pf(x, y, s > 0.4f ? lo : (s < -0.5f ? hi : c));
            }
    }

    /** Oval translucido misturado com o que ja existe (bochechas, brilho). */
    private static void ovalBlend(float cx, float cy, float rx2, float ry2, int c) {
        for (int y = 0; y < oh; y++)
            for (int x = 0; x < ow; x++) {
                float dx = (x + 0.5f - cx) / rx2, dy = (y + 0.5f - cy) / ry2;
                if (dx * dx + dy * dy <= 1f) blendf(x, y, c);
            }
    }

    // ---- as mesmas primitivas em unidades do jogo (x U pixels finos)
    private static void uOval(float cx, float cy, float rx2, float ry2, int c) { oval(cx * U, cy * U, rx2 * U, ry2 * U, c); }

    private static void uCel(float cx, float cy, float rx2, float ry2, int c) { ovalCel(cx * U, cy * U, rx2 * U, ry2 * U, c); }

    private static void uCap(float ax, float ay, float bx, float by, float r, int c) { capsuleCel(ax * U, ay * U, bx * U, by * U, r * U, c, false); }

    private static void uCapCel(float ax, float ay, float bx, float by, float r, int c) { capsuleCel(ax * U, ay * U, bx * U, by * U, r * U, c, true); }

    private static void uClip(float cx, float cy, float rx2, float ry2, int c, float yMax) { ovalShadedClip(cx * U, cy * U, rx2 * U, ry2 * U, c, yMax * U); }

    private static void uBlend(float cx, float cy, float rx2, float ry2, int c) { ovalBlend(cx * U, cy * U, rx2 * U, ry2 * U, c); }

    private static void uPix(float x, float y, int c) { pf((int) (x * U), (int) (y * U), c); }

    /** Linha de trapezio (meia largura hw em volta de cx) com luz a esquerda e sombra a direita. */
    private static void uRow(int fy, float cx, float hw, int c, int light, int dark) {
        int l = Math.round((cx - hw) * U), r = Math.round((cx + hw) * U) - 1;
        for (int x = l; x <= r; x++) pf(x, fy, c);
        int band = Math.max(1, (int) (U * 0.7f));
        for (int k = 0; k < band; k++) {
            pf(l + k, fy, light);
            pf(r - k, fy, dark);
        }
    }

    /** Contorno grosso (2 pixels finos) em volta do desenho. */
    private static void outlineBold(int c) {
        for (int pass = 0; pass < 2; pass++) {
            int[] copy = new int[ow * oh];
            for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) copy[y * ow + x] = gf(x, y);
            for (int y = 0; y < oh; y++)
                for (int x = 0; x < ow; x++) {
                    if ((copy[y * ow + x] >>> 24) != 0) continue;
                    int sr = 0, sg = 0, sb = 0, cnt = 0;
                    int[] nb = {x > 0 ? copy[y * ow + x - 1] : 0, x < ow - 1 ? copy[y * ow + x + 1] : 0,
                            y > 0 ? copy[(y - 1) * ow + x] : 0, y < oh - 1 ? copy[(y + 1) * ow + x] : 0};
                    for (int q : nb)
                        if ((q >>> 24) > 200) {
                            sr += (q >> 16) & 255; sg += (q >> 8) & 255; sb += q & 255; cnt++;
                        }
                    if (cnt == 0) continue;
                    float mix = pass == 0 ? 0.22f : 0f;
                    int r = (int) (((c >> 16) & 255) * (1 - mix) + sr / cnt * mix * 0.5f);
                    int g = (int) (((c >> 8) & 255) * (1 - mix) + sg / cnt * mix * 0.5f);
                    int b = (int) ((c & 255) * (1 - mix) + sb / cnt * mix * 0.5f);
                    pf(x, y, rgb(r, g, b));
                }
        }
    }

    // ---- poses: pe de tras (dx, sobe), pe da frente (dx, sobe), mao de tras (dx, dy), mao da frente (dx, dy),
    //      joelho, inclinacao, corpo desce, vista (0 lado, 1 frente, 2 costas), expressao
    private static final int V_SIDE = 0, V_FRONT = 1, V_BACK = 2;
    private static final int X_NORMAL = 0, X_BLINK = 1, X_UP = 2, X_HAPPY = 3, X_OH = 4, X_FOCUS = 5;
    private static final float[][] POSE = {
        /* 0 parado    */ {-2, 0, 2, 0, -3.5f, 7, 3.5f, 7, 0.3f, 0, 0, V_SIDE, X_NORMAL},
        /* 1 andar 1   */ {-5, 0.5f, 5, 0, -5, 6, 5, 6, 1, 0.3f, 0, V_SIDE, X_NORMAL},
        /* 2 andar 2   */ {-1, 2, 1.5f, 0, -1.5f, 7, 1.5f, 7, 1, 0.3f, -0.4f, V_SIDE, X_NORMAL},
        /* 3 pulo      */ {-3.5f, 4, 4, 6.5f, -6, 3, 4, -8, 2.5f, 0, 0, V_SIDE, X_OH},
        /* 4 derrota   */ {-3, 0, 3, 0, -7, -7, 7, -7, 0, 0, 0, V_FRONT, X_OH},
        /* 5 derrapar  */ {-6, 0, 4, 0, 5, 4, 7, 3, 0.5f, -1, 0, V_SIDE, X_OH},
        /* 6 planar    */ {-3, 2, 3.5f, 1.5f, -9, 1, 9, 1, 1, 0, 0, V_SIDE, X_NORMAL},
        /* 7 andar 3   */ {5, 0, -5, 0.5f, 5, 6, -5, 6, 1, 0.3f, 0, V_SIDE, X_NORMAL},
        /* 8 cair      */ {-4.5f, 1, 5, 3, -7, -3, 7, -3, 1.5f, 0, 0, V_SIDE, X_OH},
        /* 9 piscar    */ {-2, 0, 2, 0, -3.5f, 7, 3.5f, 7, 0.3f, 0, 0, V_SIDE, X_BLINK},
        /* 10 andar 4  */ {1.5f, 0, -1, 2, 1.5f, 7, -1.5f, 7, 1, 0.3f, -0.4f, V_SIDE, X_NORMAL},
        /* 11 arranc 1 */ {-7, 1, 7, 0, -8, 3, -6, 4, 1.5f, 1.3f, 0, V_SIDE, X_FOCUS},
        /* 12 arranc 2 */ {-2, 3, 3, 0, -8, 3, -6, 4, 1.5f, 1.3f, -0.5f, V_SIDE, X_FOCUS},
        /* 13 arranc 3 */ {7, 0, -7, 1.5f, -8, 3, -6, 4, 1.5f, 1.3f, 0, V_SIDE, X_FOCUS},
        /* 14 agachar  */ {-3, 0, 3, 0, -2, 4, 4, 3, 3, 0.5f, 7, V_SIDE, X_NORMAL},
        /* 15 olhar    */ {-2, 0, 2, 0, -3, 7, 3.5f, 7, 0.3f, -0.4f, 0, V_SIDE, X_UP},
        /* 16 chute    */ {-2, 0, 7, 4, -6, 5, 5, 2, 0.5f, -0.6f, 0, V_SIDE, X_FOCUS},
        /* 17 vitoria  */ {-2.5f, 0, 2.5f, 0, -4, 8, 6, -9, 0, 0, 0, V_FRONT, X_HAPPY},
        /* 18 giro fr  */ {-1.5f, 1, 1.5f, 1, -9, 1, 9, 1, 0, 0, 0, V_FRONT, X_FOCUS},
        /* 19 giro cos */ {-1.5f, 1, 1.5f, 1, -9, 1, 9, 1, 0, 0, 0, V_BACK, X_NORMAL},
        /* 20 segurar  */ {-2, 0, 2, 0, 6, 3, 7, 3.5f, 0.3f, 0, 0, V_SIDE, X_NORMAL},
        /* 21 seg and1 */ {-5, 0.5f, 5, 0, 6, 3, 7, 3.5f, 1, 0, 0, V_SIDE, X_NORMAL},
        /* 22 seg and2 */ {5, 0, -5, 0.5f, 6, 3, 7, 3.5f, 1, 0, 0, V_SIDE, X_NORMAL},
        /* 23 seg pulo */ {-3.5f, 4, 4, 6.5f, 6, 2, 7, 2.5f, 2.5f, 0, 0, V_SIDE, X_OH},
        /* 24 arr pulo */ {-6, 3, 6, 2, -7, -2, 8, -4, 1.5f, 1, 0, V_SIDE, X_FOCUS},
    };

    /**
     * Leo (gorro com pena, tunica, botas) ou Aurora (cabelo longo, tiara, vestido), estilo desenho animado
     * de 16 bits: cabeca grande, olhos grandes, contorno grosso. Pequeno 20x20; grande 20x34 (unidades).
     */
    private static void person(int who, int[] pal, int pose, boolean bigSize) {
        int cloth = pal[0], clothD = pal[1], acc = pal[2], accD = pal[3];
        boolean hero = who == HERO;
        float[] q = POSE[pose];
        int view = (int) q[11], expr = (int) q[12];
        boolean front = view == V_FRONT, back = view == V_BACK;
        int hair = hero ? rgb(124, 72, 40) : rgb(252, 212, 92);
        int hairD = hero ? rgb(82, 46, 26) : rgb(216, 158, 52);
        float sx = bigSize ? 1 : 0.72f, sy = bigSize ? 1 : 0.5f;
        float bodyDy = q[10] * (bigSize ? 1 : 0.45f);
        float cx = 10.2f, T = 2; // T: folga em cima para o gorro, a pena e a tiara
        float headX = cx + 0.3f + q[9] * 0.8f, headY = (bigSize ? 9.2f : 6.4f) + T + bodyDy + (pose == P_LOOKUP ? -0.3f : 0);
        float R = bigSize ? 7.4f : 5.7f;
        float shY = (bigSize ? 16.8f : 11.6f) + T + bodyDy, hipY = (bigSize ? 24.6f : 15.3f) + T + bodyDy;
        float footY = (bigSize ? 32.0f : 18.2f) + T;
        float legR = bigSize ? 1.5f : 1.15f, armR = bigSize ? 1.1f : 0.85f, handR = bigSize ? 1.3f : 1.0f;
        float lean = q[9];
        float bfx = cx + q[0] * sx, bfy = footY - q[1] * sy, ffx = cx + 0.4f + q[2] * sx, ffy = footY - q[3] * sy;
        float bsx = front || back ? cx - 3.4f * (bigSize ? 1 : 0.8f) : cx - 1.2f + lean, fsx = front || back ? cx + 3.6f * (bigSize ? 1 : 0.8f) : cx + 1.6f + lean;
        float shoulderY = shY + 0.9f;
        float hs = bigSize ? 1 : 0.6f;
        float bhx = bsx + q[4] * sx, bhy = shoulderY + q[5] * hs, fhx = fsx + q[6] * sx, fhy = shoulderY + q[7] * hs;
        float bend = q[8] * sx;
        int boots = rgb(104, 62, 36);
        int sleeve = hero ? cloth : SKIN;

        // cabelo comprido da princesa (atras de tudo)
        if (!hero) {
            float bottom = hipY - (bigSize ? 0.5f : 0.3f);
            float bx = front ? headX : (back ? headX : headX - R * 0.35f);
            for (int fy = (int) (headY * U); fy < bottom * U; fy++) {
                float y = fy / U, t = (y - headY) / (bottom - headY);
                float w = R * (0.92f - 0.3f * t) * (front || back ? 1.15f : 1);
                float wave = (float) Math.sin(y * 1.3f) * 0.35f;
                float l = bx - w + wave, r = bx + (front || back ? w : w * 0.45f) + wave;
                for (int fx = (int) (l * U); fx < r * U; fx++) {
                    float x = fx / U, u = (x - l) / (r - l);
                    int c = u < 0.18f ? shade(hair, 0.82f) : (u > 0.85f ? hairD : hair);
                    if (((int) (x * 1.6f + y * 0.3f)) % 4 == 0) c = shade(c, 0.9f);
                    pf(fx, fy, c);
                }
                // pontas cacheadas
            }
            for (int k = 0; k < 3; k++) uCel(bx - R * 0.6f + k * R * 0.45f, bottom - 0.3f, R * 0.26f, R * 0.18f, k == 1 ? hair : shade(hair, 0.9f));
        }

        boolean armsBehind = !front && !back;
        // braco de tras
        if (armsBehind) {
            uCapCel(bsx, shoulderY, bhx, bhy, hero ? armR : armR * 0.92f, shade(sleeve, 0.78f));
            uCel(bhx, bhy, handR, handR, shade(SKIN, 0.86f));
        }

        // pernas
        if (hero) {
            leg(cx - 0.4f, hipY, bfx, bfy, bend, legR, shade(acc, 0.8f), shade(boots, 0.82f), bigSize, front || back);
            leg(cx + 0.6f, hipY, ffx, ffy, bend, legR, acc, boots, bigSize, front || back);
        }

        // tronco
        if (hero) {
            float top = shY - 0.6f, bottom = hipY + (bigSize ? 1.6f : 0.9f), waist = hipY - (bigSize ? 1.4f : 0.8f);
            float w0 = bigSize ? 3.7f : 2.9f, w1 = bigSize ? 3.3f : 2.6f, w2 = bigSize ? 4.4f : 3.3f;
            int hi = shade(cloth, 1.18f);
            for (int fy = (int) (top * U); fy <= bottom * U; fy++) {
                float y = fy / U;
                float hw = y < waist ? w0 + (w1 - w0) * (y - top) / (waist - top) : w1 + (w2 - w1) * (y - waist) / Math.max(0.1f, bottom - waist);
                float ccx = cx + 0.4f + lean * (1 - (y - top) / (bottom - top)) * 0.8f;
                uRow(fy, ccx, hw, cloth, hi, clothD);
                if (y > bottom - 0.45f) uRow(fy, ccx, hw, clothD, clothD, shade(clothD, 0.85f));
            }
            // gola, cinto e fivela
            float ncx = cx + 0.4f + lean * 0.8f;
            if (!back) {
                for (int k = 0; k < (bigSize ? 4 : 3); k++) {
                    uPix(ncx - 0.4f + k / U, top + k / U, SKIN_D);
                    uPix(ncx + 0.4f - k / U, top + k / U, SKIN_D);
                    uPix(ncx - k / U * 0.5f, top + k / U, SKIN_D);
                }
            }
            float by = hipY - (bigSize ? 1.3f : 0.8f);
            for (int fy = (int) (by * U); fy < (by + (bigSize ? 1.0f : 0.6f)) * U; fy++)
                for (int fx = (int) ((cx - 5) * U); fx < (cx + 6) * U; fx++) if (gf(fx, fy) != 0) pf(fx, fy, rgb(112, 70, 40));
            if (!back) {
                float bx = front ? cx + 0.4f : cx + 1.8f + lean * 0.3f;
                uOval(bx, by + (bigSize ? 0.5f : 0.3f), bigSize ? 0.8f : 0.55f, bigSize ? 0.6f : 0.4f, rgb(255, 214, 70));
                uPix(bx - 0.2f, by + 0.3f, rgb(255, 250, 200));
            }
        } else {
            // sapatos (por baixo da saia: so a ponta aparece)
            uCel(bfx + 0.4f, footY + 1.1f - q[1] * sy * 0.3f, bigSize ? 1.5f : 1.1f, bigSize ? 0.9f : 0.7f, shade(accD, 0.82f));
            uCel(ffx + 0.6f, footY + 1.1f - q[3] * sy * 0.3f, bigSize ? 1.6f : 1.2f, bigSize ? 0.95f : 0.7f, accD);
            // corpete
            float top = shY - 0.6f, waist = hipY - (bigSize ? 1.6f : 1.0f);
            float w0 = bigSize ? 3.3f : 2.6f, w1 = bigSize ? 2.5f : 2.0f;
            for (int fy = (int) (top * U); fy <= waist * U; fy++) {
                float y = fy / U;
                float hw = w0 + (w1 - w0) * (y - top) / (waist - top);
                uRow(fy, cx + 0.4f + lean * 0.5f, hw, cloth, shade(cloth, 1.18f), clothD);
            }
            // saia rodada em sino
            boolean air = pose == P_JUMP || pose == P_FALL || pose == P_GLIDE || pose == P_HOLD_JUMP || pose == P_SPR_JUMP;
            float hem = footY + (bigSize ? 0.3f : 0.1f) - (air ? (bigSize ? 1.6f : 0.8f) : 0);
            if (pose == P_CROUCH) hem = footY + 0.4f;
            float hw0 = bigSize ? 2.8f : 2.2f, hw1 = (bigSize ? 6.4f : 4.6f) + (air ? 0.9f : 0) + (pose == P_CROUCH ? 1 : 0);
            float sway = front || back ? 0 : ((q[0] + q[2]) * 0.2f - (air ? 0.8f : 0) + lean * 0.3f) * sx;
            for (int fy = (int) (waist * U); fy <= hem * U; fy++) {
                float y = fy / U, t = (y - waist) / (hem - waist);
                float hw = hw0 + (hw1 - hw0) * (float) Math.pow(t, 0.6f), off = sway * t * t;
                float ccx = cx + 0.4f + off;
                int l = Math.round((ccx - hw) * U), r = Math.round((ccx + hw) * U) - 1;
                for (int fx = l; fx <= r; fx++) {
                    float u = (fx / U - ccx) / hw;
                    double fold = Math.sin((u * 2.6 + t * 0.3) * Math.PI);
                    int c = fold > 0.6 ? shade(cloth, 1.12f) : (fold < -0.65 ? shade(cloth, 0.84f) : cloth);
                    if (u > 0.72f) c = clothD;
                    if (u < -0.82f) c = shade(cloth, 1.2f);
                    pf(fx, fy, c);
                }
                if (y > hem - (bigSize ? 1.1f : 0.7f)) for (int fx = l; fx <= r; fx++) pf(fx, fy, y > hem - 0.35f ? accD : acc);
            }
            // faixa da cintura e laco
            float wy = waist;
            for (int fy = (int) (wy * U); fy < (wy + (bigSize ? 0.9f : 0.6f)) * U; fy++)
                for (int fx = (int) ((cx - 4) * U); fx < (cx + 5) * U; fx++) if (gf(fx, fy) != 0) pf(fx, fy, acc);
            if (!front && bigSize) {
                uCel(cx - 2.6f, wy + 0.5f, 1.1f, 0.8f, acc);
                uCap(cx - 2.6f, wy + 0.8f, cx - 3.3f, wy + 2.6f, 0.4f, accD);
            }
            // decote e joia
            if (!back) {
                for (int fx = (int) ((cx - 2.2f) * U); fx < (cx + 3) * U; fx++) pf(fx, (int) ((shY - 0.5f) * U), rgb(255, 240, 246));
                if (bigSize) uCel(cx + 0.5f, shY + 1.2f, 0.55f, 0.55f, rgb(240, 70, 140));
            }
        }
        // pescoco
        if (bigSize) for (int fy = (int) ((shY - 1.6f) * U); fy < (shY - 0.4f) * U; fy++)
            for (int fx = (int) ((headX - 0.9f) * U); fx < (headX + 1.1f) * U; fx++) pf(fx, fy, shade(SKIN, 0.95f));

        // bracos da frente (na vista de frente/costas, os dois)
        if (!armsBehind) {
            arm(bsx, shoulderY, bhx, bhy, armR, handR, hero, sleeve, acc);
        }
        arm(fsx, shoulderY, fhx, fhy, armR, handR, hero, sleeve, acc);

        head(who, headX, headY, R, view, expr, cloth, clothD, hair, hairD);

        if (pose == P_GLIDE) {
            int wing = 0xFFFFFFFF, wing2 = rgb(206, 226, 255);
            uCel(headX - 7.5f, shY + 1, 3.6f, 1.6f, wing);
            uCel(headX - 8.3f, shY + 3, 3, 1.3f, wing2);
            uCel(headX - 6.8f, shY - 0.8f, 2.4f, 1.1f, wing);
        }
        outlineBold(INK);
    }

    private static void arm(float sx, float sy, float hx, float hy, float armR, float handR, boolean hero, int sleeve, int acc) {
        if (!hero) uCel(sx - 0.2f, sy - 0.4f, armR * 1.75f, armR * 1.45f, acc); // manga bufante
        uCapCel(sx, sy + (hero ? 0 : 0.5f), hx, hy, hero ? armR : armR * 0.92f, sleeve);
        if (hero) uCel(sx, sy + 0.2f, armR * 1.25f, armR * 1.2f, sleeve);
        uCel(hx, hy, handR, handR, SKIN);
    }

    /** Perna em dois segmentos (quadril, joelho, pe) com bota grande arredondada. */
    private static void leg(float hx, float hy, float fx, float fy, float bend, float r, int pants, int boot, boolean bigSize, boolean frontView) {
        float kx = (hx + fx) / 2 + bend, ky = (hy + fy) / 2;
        uCapCel(hx, hy, kx, ky, r, pants);
        uCapCel(kx, ky, fx, fy - (bigSize ? 0.8f : 0.5f), r * 0.95f, pants);
        float bw = bigSize ? 2.3f : 1.7f, bh = bigSize ? 1.5f : 1.15f;
        float bx = frontView ? fx : fx + bw * 0.35f;
        uCel(bx, fy + bh * 0.35f, frontView ? bw * 0.75f : bw, bh, boot);
        // sola
        int sole = shade(boot, 0.55f);
        int sy = (int) ((fy + bh * 1.2f) * U);
        for (int k = 0; k < 2; k++)
            for (int x = (int) ((bx - bw) * U); x < (bx + bw) * U; x++) if (gf(x, sy - k) != 0) pf(x, sy - k, sole);
    }

    private static void head(int who, float hx, float hy, float R, int view, int expr,
                             int cloth, int clothD, int hair, int hairD) {
        boolean hero = who == HERO, front = view == V_FRONT, back = view == V_BACK, side = view == V_SIDE;
        // volume do cabelo
        uCel(side ? hx - R * 0.12f : hx, hy + R * 0.02f, R * (hero ? 0.92f : 1.0f), R * (hero ? 0.9f : 0.97f), hair);
        if (back) {
            // nuca: so cabelo (e orelhas)
            uCel(hx - R * 0.88f, hy + R * 0.2f, R * 0.14f, R * 0.2f, SKIN_D);
            uCel(hx + R * 0.88f, hy + R * 0.2f, R * 0.14f, R * 0.2f, SKIN_D);
            for (int k = 0; k < 4; k++) uCap(hx - R * 0.5f + k * R * 0.33f, hy - R * 0.2f, hx - R * 0.45f + k * R * 0.3f, hy + R * 0.75f, R * 0.03f, hairD);
        } else {
            float fx = front ? hx : hx + R * 0.14f, fy = hy + R * 0.14f;
            // rosto liso: sem sombra embaixo (parecia barba), so um leve brilho em cima
            uOval(fx, fy, R * 0.84f, R * 0.8f, SKIN);
            uOval(fx - R * 0.2f, fy - R * 0.32f, R * 0.4f, R * 0.22f, shade(SKIN, 1.05f));
            if (side) {
                uCel(hx - R * 0.3f, hy + R * 0.2f, R * 0.14f, R * 0.2f, SKIN_D);
                uCel(hx - R * 0.28f, hy + R * 0.2f, R * 0.08f, R * 0.12f, SKIN);
                uCapCel(hx - R * 0.52f, hy - R * 0.15f, hx - R * 0.55f, hy + R * 0.12f, R * 0.12f, hero ? hairD : hair);
            }
            // franja
            if (hero) {
                uCapCel(hx - R * 0.35f, hy - R * 0.24f, hx + R * (front ? 0.35f : 0.2f), hy - R * 0.3f, R * 0.15f, hair);
            } else {
                uClip(front ? hx : hx + R * 0.05f, hy - R * 0.16f, R * 0.95f, R * 0.74f, hair, hy - R * 0.1f);
                for (int k = 0; k < 4; k++) {
                    float bx = hx - R * (front ? 0.55f : 0.28f) + k * R * 0.3f;
                    uCap(bx, hy - R * 0.32f, bx + R * 0.1f, hy - R * 0.04f, R * 0.1f, hair);
                }
                uCap(hx - R * 0.5f, hy - R * 0.55f, hx + R * 0.25f, hy - R * 0.74f, R * 0.06f, shade(hair, 1.22f));
                if (front) {
                    uCapCel(hx - R * 0.82f, hy - R * 0.1f, hx - R * 0.9f, hy + R * 0.6f, R * 0.15f, hair);
                    uCapCel(hx + R * 0.82f, hy - R * 0.1f, hx + R * 0.9f, hy + R * 0.6f, R * 0.15f, hair);
                } else {
                    uCapCel(hx - R * 0.5f, hy - R * 0.1f, hx - R * 0.6f, hy + R * 0.5f, R * 0.15f, hair);
                }
            }
            // olhos grandes de desenho animado
            float ey = hy + R * 0.12f + (expr == X_UP ? -R * 0.06f : 0);
            float e1 = front ? hx - R * 0.3f : hx + R * 0.06f, e2 = front ? hx + R * 0.3f : hx + R * 0.44f;
            int iris = hero ? rgb(60, 120, 56) : rgb(56, 108, 224);
            cartoonEye(e1, ey, R * (front ? 1 : 0.88f), iris, expr, !hero);
            cartoonEye(e2, ey, R, iris, expr, !hero);
            if (hero) {
                float by = ey - R * 0.36f - (expr == X_FOCUS ? -R * 0.03f : 0);
                uCap(e1 - R * 0.12f, by + (expr == X_FOCUS ? R * 0.05f : 0), e1 + R * 0.12f, by, R * 0.06f, hairD);
                uCap(e2 - R * 0.13f, by, e2 + R * 0.14f, by + (expr == X_FOCUS ? R * 0.05f : 0), R * 0.06f, hairD);
            }
            // nariz redondo
            if (side) uCel(hx + R * (hero ? 0.88f : 0.82f), hy + R * 0.36f, R * (hero ? 0.25f : 0.12f), R * (hero ? 0.21f : 0.1f), SKIN);
            else if (hero) uCel(hx, hy + R * 0.4f, R * 0.2f, R * 0.17f, SKIN);
            // bochechas
            int blush = argb(120, 255, 120, 120);
            uBlend(front ? hx - R * 0.5f : hx - R * 0.08f, hy + R * 0.47f, R * 0.14f, R * 0.08f, blush);
            uBlend(front ? hx + R * 0.5f : hx + R * 0.62f, hy + R * 0.47f, R * 0.12f, R * 0.08f, blush);
            // boca
            int mouth = hero ? rgb(150, 50, 60) : rgb(214, 70, 110);
            float mx = front ? hx : hx + R * 0.5f, my = hy + R * 0.6f;
            if (expr == X_OH) {
                uOval(mx, my, R * 0.09f, R * 0.11f, rgb(90, 30, 40));
            } else if (expr == X_HAPPY) {
                uOval(mx, my - R * 0.02f, R * 0.17f, R * 0.12f, rgb(120, 40, 50));
                uOval(mx, my + R * 0.04f, R * 0.09f, R * 0.05f, rgb(240, 120, 130));
            } else if (expr == X_FOCUS) {
                uCap(mx - R * 0.12f, my, mx + R * 0.12f, my, Math.max(0.25f, R * 0.035f), mouth);
            } else {
                uCap(mx - R * 0.14f, my - R * 0.04f, mx, my + R * 0.03f, Math.max(0.25f, R * 0.04f), mouth);
                uCap(mx, my + R * 0.03f, mx + R * 0.14f, my - R * 0.05f, Math.max(0.25f, R * 0.04f), mouth);
            }
        }

        if (hero) {
            // gorro: calota, aba, ponta caida e pena
            float capY = hy - R * 0.14f;
            uClip(side ? hx - R * 0.04f : hx, hy - R * 0.22f, R * 1.0f, R * 0.9f, cloth, capY);
            if (side) {
                uCapCel(hx - R * 0.5f, hy - R * 0.6f, hx - R * 1.22f, hy + R * 0.12f, R * 0.22f, cloth);
                uCap(hx - R * 0.95f, hy - R * 0.2f, hx - R * 1.22f, hy + R * 0.12f, R * 0.1f, clothD);
                uCapCel(hx - R * 0.7f, capY, hx + R * 1.1f, capY + R * 0.04f, R * 0.11f, clothD);
                uCap(hx - R * 0.5f, capY - R * 0.1f, hx + R * 1.0f, capY - R * 0.07f, R * 0.035f, shade(cloth, 1.3f));
            } else if (front) {
                uCapCel(hx - R * 0.98f, capY, hx + R * 0.98f, capY, R * 0.11f, clothD);
                uCap(hx - R * 0.8f, capY - R * 0.1f, hx + R * 0.8f, capY - R * 0.1f, R * 0.035f, shade(cloth, 1.3f));
            } else {
                uCapCel(hx, hy - R * 0.3f, hx + R * 0.1f, hy + R * 0.6f, R * 0.22f, cloth);
                uCapCel(hx - R * 0.98f, capY, hx + R * 0.98f, capY, R * 0.1f, clothD);
            }
            float fbx = side ? hx - R * 0.32f : (front ? hx + R * 0.5f : hx - R * 0.5f);
            uCapCel(fbx, hy - R * 0.58f, fbx - R * 0.6f, hy - R * 1.05f, R * 0.12f, rgb(232, 56, 56));
            uCap(fbx - R * 0.08f, hy - R * 0.64f, fbx - R * 0.55f, hy - R * 1.0f, R * 0.04f, rgb(255, 160, 150));
        } else {
            // tiara de ouro com pedra rosa
            int gold = rgb(255, 214, 60), goldD = rgb(200, 150, 30);
            float ty = hy - R * 0.78f;
            uCapCel(hx - R * 0.45f, ty + R * 0.06f, hx + R * 0.45f, ty, R * 0.09f, gold);
            if (!back) {
                for (int k = -1; k <= 1; k++) {
                    float px2 = hx + k * R * 0.34f, top = ty - R * (k == 0 ? 0.38f : 0.24f);
                    uCap(px2, ty, px2, top, R * 0.07f, k == 0 ? gold : goldD);
                    uCel(px2, top, R * 0.08f, R * 0.08f, gold);
                }
                uCel(hx, ty - R * 0.08f, R * 0.12f, R * 0.12f, rgb(240, 70, 140));
                uPix(hx - R * 0.04f, ty - R * 0.14f, 0xFFFFFFFF);
            }
        }
    }

    /** Olho grande: branco alto, iris e pupila enormes, brilho; piscando, feliz ou olhando para cima. */
    private static void cartoonEye(float ex, float ey, float R, int iris, int expr, boolean lashes) {
        float wr = R * 0.17f, hr = R * 0.29f;
        if (expr == X_BLINK) {
            uCap(ex - wr, ey + hr * 0.2f, ex + wr, ey + hr * 0.2f, Math.max(0.3f, R * 0.045f), INK);
            return;
        }
        if (expr == X_HAPPY) {
            uCap(ex - wr, ey + hr * 0.1f, ex, ey - hr * 0.35f, Math.max(0.3f, R * 0.045f), INK);
            uCap(ex, ey - hr * 0.35f, ex + wr, ey + hr * 0.1f, Math.max(0.3f, R * 0.045f), INK);
            return;
        }
        float py = expr == X_UP ? -hr * 0.35f : 0;
        uOval(ex, ey, wr, hr, 0xFFFFFFFF);
        uOval(ex + wr * 0.2f, ey + hr * 0.12f + py, wr * 0.78f, hr * 0.7f, iris);
        uOval(ex + wr * 0.3f, ey + hr * 0.18f + py, wr * 0.48f, hr * 0.45f, rgb(18, 14, 28));
        uPix(ex + wr * 0.3f, ey + hr * 0.18f + py, rgb(18, 14, 28));
        uOval(ex - wr * 0.05f, ey - hr * 0.2f + py, wr * 0.26f, hr * 0.17f, 0xFFFFFFFF);
        if (expr == X_FOCUS) {
            // palpebra baixa: olhar determinado
            for (int fy = (int) ((ey - hr) * U); fy < (ey - hr * 0.35f) * U; fy++)
                for (int fx = (int) ((ex - wr - 0.3f) * U); fx < (ex + wr + 0.3f) * U; fx++) {
                    int c = gf(fx, fy);
                    if (c == 0xFFFFFFFF || c == iris) pf(fx, fy, SKIN_D);
                }
        }
        if (lashes) {
            uCap(ex - wr * 1.15f, ey - hr * 0.92f, ex + wr * 1.15f, ey - hr * 1.02f, Math.max(0.3f, R * 0.04f), INK);
            uCap(ex + wr * 1.1f, ey - hr * 1.02f, ex + wr * 1.7f, ey - hr * 1.38f, Math.max(0.25f, R * 0.03f), INK);
            uCap(ex + wr * 0.4f, ey - hr * 1.0f, ex + wr * 0.8f, ey - hr * 1.4f, Math.max(0.25f, R * 0.025f), INK);
        }
    }

    // ------------------------------------------------------------------ cenario (em cinza: e tingido por tema)
    /** Altura periodica (periodo 256) para silhuetas que emendam. */
    private static float ridge(int x, float[][] waves) {
        float h = 0;
        for (float[] w : waves) h += w[0] * (float) Math.sin(x * 2 * Math.PI * w[1] / 256 + w[2]);
        return h;
    }

    private static void silhouette(int w, int h, float base, float[][] waves, boolean snowCaps, boolean texture) {
        int body = rgb(BODY, BODY, BODY);
        for (int x = 0; x < w; x++) {
            float top = base - ridge(x, waves);
            float slope = ridge(x + 1, waves) - ridge(x - 1, waves);
            for (int y = Math.max(0, (int) top); y < h; y++) {
                int c = body;
                // lado iluminado x lado na sombra (pela inclinacao)
                if (slope > 0.4f) c = rgb(240, 240, 240);
                else if (slope < -0.4f) c = rgb(196, 196, 196);
                if (snowCaps && y < top + 6 && top < base - 4) c = 0xFFFFFFFF;
                if (y < top + 1) c = 0xFFFFFFFF;
                if (texture && ((x * 13 + y * 7) % 23 == 0)) c = shade(c, 0.9f);
                p(x, y, c);
            }
        }
    }

    private static void buildBackground() {
        RIDGE_FAR = begin(256, 64);
        silhouette(256, 64, 40, new float[][]{{14, 2, 0.3f}, {7, 5, 1.1f}, {3, 11, 2f}}, true, false);
        RIDGE_MID = begin(256, 48);
        silhouette(256, 48, 26, new float[][]{{9, 3, 0.7f}, {4, 7, 2.2f}, {1.5f, 17, 0.4f}}, false, true);
        FORESTLINE = begin(256, 64);
        {
            int body = rgb(BODY, BODY, BODY);
            for (int x = 0; x < 256; x++) {
                float top = 30 - ridge(x, new float[][]{{6, 3, 0.2f}, {3, 9, 1}});
                // copas redondas: arcos a cada 16 px
                float cx = (x % 16) - 8;
                top += cx * cx / 10f - 4 + ((x / 16) % 3) * 3;
                for (int y = Math.max(0, (int) top); y < 64; y++) {
                    int c = body;
                    if (y < top + 2) c = rgb(245, 245, 245);
                    else if (cx > 3) c = rgb(196, 196, 196);
                    p(x, y, c);
                }
            }
        }
        CLOUDBANK = begin(256, 32);
        for (int x = 0; x < 256; x++) {
            float cx = (x % 32) - 16;
            float top = 14 - ridge(x, new float[][]{{3, 4, 0.5f}, {2, 8, 1.7f}}) + cx * cx / 40f;
            for (int y = Math.max(0, (int) top); y < 32; y++)
                p(x, y, y < top + 2 ? 0xFFFFFFFF : (y > 26 ? rgb(214, 214, 224) : rgb(238, 238, 244)));
        }
        CAVE_TOP = begin(256, 48);
        for (int x = 0; x < 256; x++) {
            float bot = 16 + ridge(x, new float[][]{{6, 4, 0.1f}, {4, 11, 0.9f}}) + ((x * 7) % 32 < 3 ? 14 : 0);
            for (int y = 0; y < Math.min(48, bot); y++) p(x, y, y > bot - 2 ? 0xFFFFFFFF : rgb(BODY, BODY, BODY));
        }
        CAVE_BOT = begin(256, 48);
        silhouette(256, 48, 24, new float[][]{{8, 3, 1.3f}, {5, 8, 0.2f}, {2, 19, 2}}, false, true);
        CASTLE_WALL = begin(64, 64);
        for (int y = 0; y < 64; y++)
            for (int x = 0; x < 64; x++) {
                int row = y / 16, off = (row % 2) * 16;
                int bx = (x + off) % 32, by = y % 16;
                int c = rgb(BODY, BODY, BODY);
                if (by == 0 || bx == 0) c = rgb(170, 170, 170);
                else if (by == 1 || bx == 1) c = rgb(240, 240, 240);
                else if (((x / 32 + row) % 3) == 0) c = rgb(208, 208, 208);
                p(x, y, c);
            }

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

    private static void buildMap() {
        int W = 416, H = 156;
        ISLAND = begin(W, H);
        int[][] biome = {
            {110, 196, 90}, {176, 200, 96}, {136, 136, 150}, {150, 214, 130},
            {60, 140, 70}, {104, 124, 82}, {232, 242, 252}, {104, 84, 96}};
        boolean[] in = new boolean[W * H];
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                float dx = (x - 208) / 206f, dy = (y - 78) / 72f;
                double ang = Math.atan2(dy, dx);
                float edge = 1 + 0.07f * (float) Math.sin(ang * 5 + 0.7) + 0.05f * (float) Math.sin(ang * 11 + 2) + 0.03f * (float) Math.sin(ang * 23);
                in[y * W + x] = dx * dx + dy * dy < edge * edge;
            }
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                if (!in[y * W + x]) continue;
                // distancia ate o mar (para praia e falesia)
                int d = 99;
                for (int k = 1; k <= 6 && d == 99; k++)
                    if (!in(in, W, H, x - k, y) || !in(in, W, H, x + k, y) || !in(in, W, H, x, y - k) || !in(in, W, H, x, y + k)) d = k;
                boolean cliff = !in(in, W, H, x, y + 5) || !in(in, W, H, x, y + 3);
                // bioma = fase mais proxima (com borda ondulada)
                int best = 0;
                float bd = 1e9f;
                for (int n = 0; n < 8; n++) {
                    float nx = MAP_NODES[n][0] - ISLAND_X, ny = MAP_NODES[n][1] - ISLAND_Y;
                    float dd = (x - nx) * (x - nx) + (y - ny) * (y - ny) * 1.6f + 140 * (float) Math.sin(x * 0.21 + y * 0.17 + n);
                    if (dd < bd) { bd = dd; best = n; }
                }
                int[] bc = biome[best];
                int c = rgb(bc[0], bc[1], bc[2]);
                int hsh = (x * 73856093) ^ (y * 19349663);
                hsh = (hsh ^ (hsh >>> 13)) * 1274126177;
                int nr = (hsh >>> 8) & 255;
                if (nr < 14) c = shade(c, 1.12f);
                else if (nr < 28) c = shade(c, 0.88f);
                if (cliff) {
                    c = (y + x / 3) % 3 == 0 ? rgb(130, 90, 60) : rgb(160, 112, 72);
                    if (!in(in, W, H, x, y + 1)) c = rgb(90, 60, 40);
                } else if (d <= 2) c = rgb(240, 220, 160); // praia
                else if (d == 3) c = shade(c, 0.85f);
                p(x, y, c);
            }
        // espuma em volta da ilha
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++)
                if (!in[y * W + x] && (in(in, W, H, x - 1, y) || in(in, W, H, x + 1, y) || in(in, W, H, x, y - 1) || in(in, W, H, x, y + 1)))
                    p(x, y, argb(200, 240, 250, 255));
        // castelo do mapa
        MAP_CASTLE = begin(40, 44);
        int wall = rgb(90, 84, 104), roof = rgb(190, 40, 60);
        rect(6, 20, 33, 43, wall);
        for (int x = 6; x <= 33; x += 4) rect(x, 18, x + 1, 19, wall);
        int[][] towers = {{2, 12, 8}, {16, 4, 8}, {30, 12, 8}};
        for (int[] t2 : towers) {
            rect(t2[0], t2[1] + 6, t2[0] + t2[2] - 1, 43, shade(wall, 1.1f));
            rect(t2[0] + t2[2] - 2, t2[1] + 6, t2[0] + t2[2] - 1, 43, shade(wall, 0.8f));
            for (int y = 0; y < 7; y++) hline(t2[0] + 3 - y / 2, t2[0] + t2[2] - 4 + y / 2, t2[1] + y, y == 0 ? shade(roof, 1.3f) : roof);
            rect(t2[0] + 3, t2[1] + 10, t2[0] + 4, t2[1] + 13, rgb(255, 200, 90));
        }
        rect(17, 32, 22, 43, rgb(40, 30, 40));
        oval(19.5f, 32, 3, 3, rgb(40, 30, 40));
        rect(19, 0, 19, 4, rgb(60, 50, 60));
        rect(20, 0, 24, 2, rgb(40, 30, 50));
        outline(INK);
        BRIDGE = begin(14, 10);
        rect(0, 3, 13, 7, rgb(180, 130, 70));
        for (int x = 1; x < 14; x += 3) rect(x, 3, x, 7, rgb(130, 90, 50));
        hline(0, 13, 2, rgb(120, 80, 40));
        hline(0, 13, 8, rgb(120, 80, 40));
        outline(INK);
    }

    private static boolean in(boolean[] m, int w, int h, int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && m[y * w + x];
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
