package br.reino.core;

/**
 * Toda a arte do jogo, desenhada por codigo em um atlas 512x512 (pixel art 16x16).
 * Nada vem de arquivo: personagens, inimigos, blocos, cenario e letras sao gerados aqui.
 */
public final class Art {
    public static final int SIZE = 1024;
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
    public static final int POSES = 10;
    public static final int P_STAND = 0, P_WALK1 = 1, P_WALK2 = 2, P_JUMP = 3, P_DIE = 4, P_SKID = 5, P_GLIDE = 6,
            P_WALK3 = 7, P_FALL = 8, P_BLINK = 9;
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

    /** Ciclo de caminhada em 4 passos: passada, cruzando, outra passada, cruzando. */
    public static int walkFrame(int step) {
        switch (step & 3) {
            case 0: return P_WALK1;
            case 2: return P_WALK3;
            default: return P_WALK2;
        }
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
        K = 2; // inimigos em alta definicao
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
            shine(6, 9); shine(9, 9);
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
            shine(11, 2 + s); shine(14, 2 + s);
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
            pf(27, 17, INK); pf(28, 17, INK);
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
                double a = Math.PI + k * Math.PI / 6 + (f == 1 ? 0.12 : 0);
                float sx = (float) (8 + Math.cos(a) * 7.6), sy = (float) (10 + Math.sin(a) * 7.2);
                capL(8 + (float) Math.cos(a) * 4, 10 + (float) Math.sin(a) * 4, sx, sy, 0.75f, rgb(236, 236, 244));
                capL(8 + (float) Math.cos(a) * 4, 10 + (float) Math.sin(a) * 4, sx, sy, 0.3f, 0xFFFFFFFF);
            }
            ovalShaded(8, 10, 6, 5, red);
            rect(9, 8, 10, 10, 0xFFFFFFFF);
            p(10, 9, INK); p(10, 10, INK);
            shine(10, 9);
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
            for (int side = -1; side <= 1; side += 2) {
                float tipY = f == 0 ? 2.5f : 13.5f;
                for (int k = 0; k < 3; k++) {
                    float tx = 8 + side * (7.4f - k * 1.6f), ty = tipY + (f == 0 ? k * 2.2f : -k * 2.2f);
                    capL(8 + side * 2, 8, tx, ty, 1.25f, wingc);
                }
                capL(8 + side * 2, 7.5f, 8 + side * 7.4f, tipY, 0.45f, shade(wingc, 1.3f));
            }
            oval(8, 8, 3, 3, pur);
            p(7, 8, rgb(255, 80, 80)); p(9, 8, rgb(255, 80, 80));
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
                shine(23, 9);
                hline(21, 25, 7, INK);
            }
            // coroa
            int gold = rgb(250, 200, 40);
            rect(16, 3, 25, 5, gold);
            for (int k = 0; k < 3; k++) { p(16 + k * 4, 2, gold); p(16 + k * 4, 1, gold); p(17 + k * 4, 2, gold); }
            p(20, 4, rgb(230, 40, 80));
            // asa
            if (f == 1) {
                for (int k = 0; k < 4; k++) capL(12, 18, 3 + k * 2.2f, 4.5f + k * 0.6f, 2.1f, k % 2 == 0 ? wingc : shade(wingc, 0.88f));
                capL(12, 18, 4, 5, 0.6f, shade(wingc, 1.25f));
            } else {
                oval(11, 21, 7, 5, wingc);
                for (int k = 0; k < 3; k++) hline(5 + k * 2, 14, 23 + k, shade(wingc, 0.8f));
            }
            // pes e rabo
            rect(11, 29, 13, 31, rgb(250, 150, 40));
            rect(18, 29, 20, 31, rgb(250, 150, 40));
            capL(9, 18, 1.5f, 14, 2.2f, black);
            capL(9, 19, 1, 18.5f, 2.2f, shade(black, 0.9f));
            capL(9, 20, 2, 22.5f, 2, black);
            outline(INK);
        }
        CROW_FEATHER = begin(16, 8);
        for (int x = 1; x < 15; x++) {
            int hw = x < 3 || x > 12 ? 0 : 2;
            rect(x, 4 - hw, x, 4 + hw - (x % 3 == 0 ? 1 : 0), rgb(70, 66, 96));
        }
        hline(0, 15, 4, rgb(140, 130, 170));
        outline(INK);
        K = 1;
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

    private static void shellArt(float cx, float cy, float r, int c, int f) {
        ovalShaded(cx, cy, r, r * 0.9f, c);
        int d = shade(c, 0.62f);
        // espiral
        double turns = 1.7;
        for (int k = 0; k < 160; k++) {
            double t = k / 160.0;
            double a = t * turns * Math.PI * 2 + (f == 1 ? Math.PI : 0);
            double rr = (1 - t) * (r - 1.2);
            pf((int) Math.floor((cx + Math.cos(a) * rr) * K), (int) Math.floor((cy + Math.sin(a) * rr * 0.9) * K), d);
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
                small[who][pose] = beginHD(16, 16);
                person(who, palette(who, 0), pose, false);
            }
        newShelf();
        for (int who = 0; who < 2; who++)
            for (int pal = 0; pal < 3; pal++)
                for (int pose = 0; pose < POSES; pose++) {
                    big[who][pal][pose] = beginHD(16, 32);
                    person(who, palette(who, pal), pose, true);
                }
        newShelf();
        for (int who = 0; who < 2; who++) {
            portrait[who][0] = beginHD(16, 32);
            person(who, palette(who, 0), P_STAND, true);
        }
    }

    // ---- primitivas finas (pixels da regiao HD)
    /** Segmento grosso (membros): pinta tudo a distancia <= r do segmento a-b. */
    private static void capsule(float ax, float ay, float bx, float by, float r, int c) {
        int x0 = (int) Math.floor(Math.min(ax, bx) - r - 1), x1 = (int) Math.ceil(Math.max(ax, bx) + r + 1);
        int y0 = (int) Math.floor(Math.min(ay, by) - r - 1), y1 = (int) Math.ceil(Math.max(ay, by) + r + 1);
        float vx = bx - ax, vy = by - ay, l2 = vx * vx + vy * vy;
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) {
                float qx = x + 0.5f, qy = y + 0.5f;
                float t = l2 == 0 ? 0 : ((qx - ax) * vx + (qy - ay) * vy) / l2;
                t = Math.max(0, Math.min(1, t));
                float dx = qx - (ax + t * vx), dy = qy - (ay + t * vy);
                if (dx * dx + dy * dy <= r * r) pf(x, y, c);
            }
    }

    /** Oval sombreado so acima de yMax (calota do gorro, franja). */
    private static void ovalShadedClip(float cx, float cy, float rx2, float ry2, int c, float yMax) {
        for (int y = 0; y < oh && y + 0.5f < yMax; y++)
            for (int x = 0; x < ow; x++) {
                float dx = (x + 0.5f - cx) / rx2, dy = (y + 0.5f - cy) / ry2;
                float d = dx * dx + dy * dy;
                if (d <= 1f) pf(x, y, shade(c, Math.min(1.25f, 1f - 0.2f * (dx + dy))));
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

    // pes (tras dx, tras sobe, frente dx, frente sobe) e maos (tras dx, dy, frente dx, dy) por pose
    private static final float[][] FEET = {
        {-3, 0, 3, 0}, {-7, 1, 7, 0}, {-1, 3, 2, 0}, {-5, 6, 6, 9}, {-4, 0, 4, 0},
        {-8, 0, 6, 0}, {-4, 3, 5, 2}, {6, 0, -6, 2}, {-6, 1, 7, 4}, {-3, 0, 3, 0}};
    private static final float[][] HANDS = {
        {-5, 11, 5, 11}, {-8, 9, 8, 9}, {-2, 11, 2, 11}, {-9, 5, 6, -11}, {-10, -10, 10, -10},
        {8, 6, 11, 4}, {-14, 1, 14, 1}, {7, 9, -7, 9}, {-11, -5, 11, -5}, {-5, 11, 5, 11}};

    /**
     * Desenha Leo (gorro, tunica, botas) ou Aurora (cabelo longo, tiara, vestido) olhando para a direita,
     * em alta definicao: 32x32 (pequeno) ou 32x64 (grande) pixels finos.
     */
    private static void person(int who, int[] pal, int pose, boolean bigSize) {
        int cloth = pal[0], clothD = pal[1], acc = pal[2], accD = pal[3];
        boolean front = pose == P_DIE;
        boolean hero = who == HERO;
        int hair = hero ? rgb(120, 70, 40) : rgb(250, 208, 90);
        int hairD = hero ? rgb(80, 46, 26) : rgb(214, 156, 50);
        float hx = 16.5f, hy = bigSize ? 15 : 10, R = bigSize ? 12 : 9;
        float shY = bigSize ? 30 : 19.5f, hipY = bigSize ? 45 : 24.5f, footY = bigSize ? 60.5f : 29.5f;
        float sx = bigSize ? 1 : 0.72f, sy = bigSize ? 1 : 0.5f;
        float legR = bigSize ? 2.7f : 2.0f, armR = bigSize ? 2.1f : 1.6f, handR = bigSize ? 2.3f : 1.8f;
        float[] ft = FEET[pose], hd = HANDS[pose];
        float bfx = 16 + ft[0] * sx, bfy = footY - ft[1] * sy, ffx = 16.5f + ft[2] * sx, ffy = footY - ft[3] * sy;
        float bsx = front ? 11 : 14, fsx = front ? 22 : 18.5f, shoulderY = shY + 1.5f;
        float bhx = bsx + hd[0] * sx, bhy = shoulderY + hd[1] * (bigSize ? 1 : 0.55f);
        float fhx = fsx + hd[2] * sx, fhy = shoulderY + hd[3] * (bigSize ? 1 : 0.55f);
        float bend = pose == P_JUMP ? 4 : (pose == P_FALL ? 2 : (pose == P_WALK1 || pose == P_WALK3 ? 1.5f : 0.6f));
        if (front) bend = 0;
        bend *= sx;
        int boots = rgb(98, 60, 36);

        // cabelo comprido da princesa (atras de tudo)
        if (!hero) {
            float bottom = bigSize ? hipY - 1 : hipY - 1.5f;
            float backX = front ? hx : hx - R * 0.45f;
            for (int y = (int) hy; y < bottom; y++) {
                float t = (y - hy) / (bottom - hy);
                float w = R * (0.85f - 0.35f * t) * (front ? 1.25f : 1);
                float wave = (float) Math.sin(y * 0.55f) * 0.8f;
                for (int x = (int) (backX - w + wave); x <= backX + w * 0.55f + wave; x++)
                    pf(x, y, ((x + y / 3) % 5 == 0) ? hairD : (x < backX - w * 0.5f ? shade(hair, 0.9f) : hair));
            }
        }

        // braco de tras
        int sleeve = hero ? cloth : SKIN;
        int sleeveBack = shade(sleeve, 0.78f);
        capsule(bsx, shoulderY, bhx, bhy, hero ? armR : armR * 0.75f, sleeveBack);
        oval(bhx, bhy, handR, handR, shade(SKIN, 0.85f));

        // pernas
        if (hero) {
            int pants = acc;
            leg(16, hipY, bfx, bfy, bend, legR, shade(pants, 0.78f), shade(boots, 0.8f), bigSize);
            leg(17, hipY, ffx, ffy, bend, legR, pants, boots, bigSize);
        }

        // tronco
        float cx = 16.5f;
        if (hero) {
            float top = shY - 1, bottom = hipY + (bigSize ? 3 : 1.5f);
            float waist = hipY - (bigSize ? 3 : 1.5f);
            for (int y = (int) top; y <= bottom; y++) {
                float hw;
                if (y < waist) hw = (bigSize ? 6 : 4.6f) - (y - top) / (waist - top) * (bigSize ? 1 : 0.6f);
                else hw = (bigSize ? 5 : 4) + (y - waist) / Math.max(1, bottom - waist) * (bigSize ? 2.2f : 1.6f);
                int l = Math.round(cx - hw), r = Math.round(cx + hw) - 1;
                for (int x = l; x <= r; x++) pf(x, y, cloth);
                pf(l, y, shade(cloth, 1.2f));
                pf(l + 1, y, shade(cloth, 1.08f));
                pf(r, y, clothD);
                if (y == (int) bottom) for (int x = l; x <= r; x++) pf(x, y, clothD);
            }
            // gola em V e cinto com fivela
            int vy = (int) top;
            for (int k = 0; k < (bigSize ? 3 : 2); k++) { pf((int) cx - 1 + k, vy + k, SKIN_D); pf((int) cx - k + 1, vy + k, SKIN_D); }
            int by = (int) (hipY - (bigSize ? 2 : 1.5f));
            for (int y = by; y < by + (bigSize ? 2 : 1); y++)
                for (int x = Math.round(cx - 6.5f); x <= Math.round(cx + 6.5f); x++) if (gf(x, y) != 0) pf(x, y, rgb(110, 70, 40));
            pf((int) cx + 1, by, rgb(255, 214, 70));
            pf((int) cx + 2, by, rgb(255, 214, 70));
            if (bigSize) { pf((int) cx + 1, by + 1, rgb(200, 150, 30)); pf((int) cx + 2, by + 1, rgb(200, 150, 30)); }
        } else {
            // corpete
            float top = shY - 1, waist = hipY - (bigSize ? 3 : 2);
            for (int y = (int) top; y <= waist; y++) {
                float hw = (bigSize ? 5.5f : 4.2f) - (y - top) / (waist - top) * (bigSize ? 1.3f : 0.8f);
                int l = Math.round(cx - hw), r = Math.round(cx + hw) - 1;
                for (int x = l; x <= r; x++) pf(x, y, cloth);
                pf(l, y, shade(cloth, 1.2f));
                pf(r, y, clothD);
            }
            // saia rodada
            float hem = footY - (bigSize ? 1.5f : 1);
            boolean air = pose == P_JUMP || pose == P_FALL || pose == P_GLIDE;
            if (air) hem -= bigSize ? 2 : 1;
            float hw0 = bigSize ? 4.5f : 3.4f, hw1 = (bigSize ? 11 : 7.5f) + (air ? 1.5f : 0);
            float sway = front ? 0 : ((ft[0] + ft[2]) * 0.25f + (air ? -1.5f : 0)) * sx;
            for (int y = (int) waist; y <= hem; y++) {
                float t = (y - waist) / (hem - waist);
                float tt = (float) Math.sqrt(t);
                float hw = hw0 + (hw1 - hw0) * tt, off = sway * t * t;
                int l = Math.round(cx - hw + off), r = Math.round(cx + hw + off) - 1;
                for (int x = l; x <= r; x++) {
                    float u = (x - (cx + off)) / hw; // -1..1
                    int c = cloth;
                    // pregas: faixas claras e escuras
                    double fold = Math.sin((u * 3.2 + t * 0.4) * Math.PI);
                    if (fold > 0.55) c = shade(cloth, 1.12f);
                    else if (fold < -0.6) c = shade(cloth, 0.84f);
                    if (u > 0.75f) c = clothD;
                    pf(x, y, c);
                }
                pf(l, y, shade(cloth, 1.22f));
                if (y >= hem - (bigSize ? 2 : 1)) for (int x = l; x <= r; x++) pf(x, y, y == (int) hem ? accD : acc);
            }
            // faixa da cintura com laco
            int wy = (int) waist;
            for (int x = Math.round(cx - hw0 - 0.5f); x <= Math.round(cx + hw0); x++) { pf(x, wy, acc); if (bigSize) pf(x, wy + 1, accD); }
            if (bigSize) { oval(cx - 4.5f, wy + 1, 1.6f, 1.2f, acc); oval(cx - 2.5f, wy + 1, 1.2f, 1.2f, accD); }
            // decote de renda e joia
            int ty = (int) top;
            for (int x = Math.round(cx - 4); x <= Math.round(cx + 3); x++) pf(x, ty, rgb(255, 240, 246));
            if (bigSize) { pf((int) cx, ty + 2, rgb(240, 70, 140)); pf((int) cx + 1, ty + 2, rgb(240, 70, 140)); pf((int) cx, ty + 3, rgb(180, 40, 100)); }
            // sapatos
            int shoe = accD;
            oval(bfx + 1, footY + 1.2f - ft[1] * sy * 0.4f, bigSize ? 3.2f : 2.4f, bigSize ? 1.9f : 1.5f, shade(shoe, 0.8f));
            oval(ffx + 1.5f, footY + 1.2f - ft[3] * sy * 0.4f, bigSize ? 3.4f : 2.6f, bigSize ? 2f : 1.5f, shoe);
        }
        // pescoco
        if (bigSize) for (int y = (int) shY - 3; y < shY - 1; y++) for (int x = 15; x <= 18; x++) pf(x, y, SKIN_D);

        // braco da frente
        if (!hero) oval(fsx - 0.5f, shoulderY - 0.5f, bigSize ? 3.2f : 2.4f, bigSize ? 2.6f : 2f, acc); // manga bufante
        capsule(fsx, shoulderY + (hero ? 0 : 1), fhx, fhy, hero ? armR : armR * 0.75f, sleeve);
        if (hero) capsule(fsx, shoulderY, fsx + (fhx - fsx) * 0.2f, shoulderY + (fhy - shoulderY) * 0.2f, armR + 0.6f, cloth);
        oval(fhx, fhy, handR, handR, SKIN);
        if (!hero) oval(fsx - 1.2f, shoulderY - 1.4f, bigSize ? 1.4f : 1f, bigSize ? 1f : 0.8f, shade(acc, 1.25f));

        head(who, hx, hy, R, front, pose == P_BLINK, cloth, clothD, hair, hairD);

        if (pose == P_GLIDE) {
            int wing = 0xFFFFFFFF, wing2 = rgb(206, 226, 255);
            oval(hx - 11, shY + 1, 5.5f, 2.6f, wing);
            oval(hx - 12.5f, shY + 4, 4.5f, 2, wing2);
            oval(hx - 10, shY - 1.5f, 3.5f, 1.6f, wing);
        }
        outline(INK);
    }

    /** Perna em dois segmentos (quadril, joelho, pe) com bota. */
    private static void leg(float hx, float hy, float fx, float fy, float bend, float r, int pants, int boot, boolean bigSize) {
        float kx = (hx + fx) / 2 + bend, ky = (hy + fy) / 2;
        capsule(hx, hy, kx, ky, r, pants);
        capsule(kx, ky, fx, fy - (bigSize ? 2.5f : 1.5f), r * 0.95f, pants);
        float bw = bigSize ? 4.2f : 3f, bh = bigSize ? 3 : 2.1f;
        oval(fx + 1.4f, fy, bw, bh, boot);
        // sola e brilho
        for (int x = (int) (fx + 1.4f - bw + 1); x < fx + 1.4f + bw - 0.5f; x++) if (gf(x, (int) (fy + bh - 0.6f)) != 0) pf(x, (int) (fy + bh - 0.6f), shade(boot, 0.6f));
        pf((int) (fx + 2.2f), (int) (fy - bh * 0.4f), shade(boot, 1.45f));
    }

    private static void head(int who, float hx, float hy, float R, boolean front, boolean blink,
                             int cloth, int clothD, int hair, int hairD) {
        boolean hero = who == HERO;
        float fx = front ? hx : hx + R * 0.13f, fy = hy + R * 0.16f;
        // volume do cabelo (atras)
        ovalShaded(front ? hx : hx - R * 0.12f, hy + R * 0.04f, R * (hero ? 0.9f : 0.97f), R * (hero ? 0.88f : 0.94f), hair);
        // rosto
        ovalShaded(fx, fy, R * 0.8f, R * 0.78f, SKIN);
        if (!front) {
            // orelha e costeleta
            oval(hx - R * 0.36f, hy + R * 0.22f, R * 0.15f, R * 0.22f, SKIN_D);
            oval(hx - R * 0.34f, hy + R * 0.22f, R * 0.08f, R * 0.13f, SKIN);
            capsule(hx - R * 0.52f, hy - R * 0.1f, hx - R * 0.55f, hy + R * 0.42f, R * 0.12f, hero ? hairD : hair);
        }
        // franja
        if (hero) {
            capsule(hx - R * 0.35f, hy - R * 0.22f, hx + R * 0.15f, hy - R * 0.3f, R * 0.14f, hair);
            if (front) capsule(hx - R * 0.2f, hy - R * 0.22f, hx + R * 0.35f, hy - R * 0.25f, R * 0.13f, hair);
        } else {
            ovalShadedClip(front ? hx : hx + R * 0.02f, hy - R * 0.18f, R * 0.9f, R * 0.72f, hair, hy - R * 0.12f);
            // mechas da franja
            for (int k = 0; k < 3; k++) {
                float bx = hx - R * 0.2f + k * R * 0.32f;
                capsule(bx, hy - R * 0.3f, bx + R * 0.12f, hy - R * 0.08f, R * 0.09f, hair);
            }
            capsule(hx - R * 0.45f, hy - R * 0.55f, hx + R * 0.25f, hy - R * 0.72f, R * 0.06f, shade(hair, 1.2f));
            if (front) {
                capsule(hx - R * 0.72f, hy - R * 0.1f, hx - R * 0.78f, hy + R * 0.6f, R * 0.14f, hair);
                capsule(hx + R * 0.72f, hy - R * 0.1f, hx + R * 0.78f, hy + R * 0.6f, R * 0.14f, hair);
            } else {
                capsule(hx - R * 0.42f, hy - R * 0.1f, hx - R * 0.5f, hy + R * 0.7f, R * 0.15f, hair);
            }
        }
        // olhos
        float e1 = front ? hx - R * 0.33f : hx + R * 0.05f, e2 = front ? hx + R * 0.33f : hx + R * 0.47f, ey = hy + R * 0.12f;
        int iris = hero ? rgb(70, 130, 64) : rgb(60, 110, 220);
        eye(e1, ey, R * (front ? 1 : 0.85f), iris, blink, !hero);
        eye(e2, ey, R, iris, blink, !hero);
        // sobrancelhas (heroi)
        if (hero) {
            capsule(e1 - R * 0.12f, ey - R * 0.33f, e1 + R * 0.12f, ey - R * 0.36f, R * 0.06f, hairD);
            capsule(e2 - R * 0.13f, ey - R * 0.36f, e2 + R * 0.14f, ey - R * 0.33f, R * 0.06f, hairD);
        }
        // nariz, bochechas e boca
        if (!front) {
            float nr = hero ? 0.17f : 0.1f;
            ovalShaded(hx + R * 0.84f, hy + R * 0.33f, R * nr, R * nr * 0.85f, SKIN);
        }
        int blush = argb(110, 255, 120, 120);
        ovalBlend(front ? hx - R * 0.48f : hx - R * 0.1f, hy + R * 0.45f, R * 0.13f, R * 0.08f, blush);
        ovalBlend(front ? hx + R * 0.48f : hx + R * 0.62f, hy + R * 0.45f, R * 0.12f, R * 0.08f, blush);
        int mouth = hero ? rgb(170, 70, 70) : rgb(220, 80, 120);
        if (front) oval(hx, hy + R * 0.55f, R * 0.11f, R * 0.13f, rgb(90, 30, 40));
        else capsule(hx + R * 0.36f, hy + R * 0.56f, hx + R * 0.6f, hy + R * 0.5f, Math.max(0.6f, R * 0.055f), mouth);

        if (hero) {
            // gorro: calota, aba e ponta caida para tras com pena
            float capY = hy - R * 0.12f;
            ovalShadedClip(front ? hx : hx - R * 0.03f, hy - R * 0.2f, R * 0.98f, R * 0.88f, cloth, capY);
            if (!front) {
                capsule(hx - R * 0.55f, hy - R * 0.58f, hx - R * 1.18f, hy + R * 0.05f, R * 0.2f, cloth);
                capsule(hx - R * 0.75f, hy - R * 0.4f, hx - R * 1.18f, hy + R * 0.05f, R * 0.1f, clothD);
            }
            float bx0 = front ? hx - R * 0.95f : hx - R * 0.75f, bx1 = front ? hx + R * 0.95f : hx + R * 1.08f;
            capsule(bx0, capY, bx1, capY, R * 0.1f, clothD);
            capsule(bx0 + R * 0.2f, capY - R * 0.1f, bx1 - R * 0.1f, capY - R * 0.1f, R * 0.04f, shade(cloth, 1.25f));
            float fbx = front ? hx + R * 0.5f : hx - R * 0.35f;
            capsule(fbx, hy - R * 0.55f, fbx - R * 0.65f, hy - R * 1.02f, R * 0.11f, rgb(230, 60, 60));
            capsule(fbx - R * 0.1f, hy - R * 0.62f, fbx - R * 0.6f, hy - R * 0.98f, R * 0.035f, rgb(255, 150, 140));
        } else {
            // tiara de ouro com pedra rosa
            int gold = rgb(255, 214, 60), goldD = rgb(200, 150, 30);
            float ty = hy - R * 0.76f;
            capsule(hx - R * 0.42f, ty + R * 0.06f, hx + R * 0.42f, ty, R * 0.08f, gold);
            for (int k = -1; k <= 1; k++) {
                float px2 = hx + k * R * 0.34f, top = ty - R * (k == 0 ? 0.36f : 0.22f);
                capsule(px2, ty, px2, top, R * 0.07f, k == 0 ? gold : goldD);
                oval(px2, top, R * 0.07f, R * 0.07f, gold);
            }
            oval(hx, ty - R * 0.08f, R * 0.1f, R * 0.1f, rgb(240, 70, 140));
            pf((int) (hx - R * 0.03f), (int) (ty - R * 0.14f), 0xFFFFFFFF);
        }
    }

    private static void eye(float ex, float ey, float R, int iris, boolean blink, boolean lashes) {
        if (blink) {
            capsule(ex - R * 0.13f, ey + R * 0.06f, ex + R * 0.13f, ey + R * 0.06f, Math.max(0.6f, R * 0.05f), INK);
            return;
        }
        float wr = R * 0.14f, hr = Math.max(1.8f, R * 0.23f);
        oval(ex, ey, wr, hr, 0xFFFFFFFF);
        oval(ex + wr * 0.25f, ey + hr * 0.1f, wr * 0.75f, hr * 0.78f, iris);
        oval(ex + wr * 0.35f, ey + hr * 0.15f, wr * 0.42f, hr * 0.48f, rgb(20, 16, 30));
        pf((int) (ex + wr * 0.35f), (int) (ey + hr * 0.15f), rgb(20, 16, 30));
        pf((int) (ex - wr * 0.1f), (int) (ey - hr * 0.35f), 0xFFFFFFFF);
        if (lashes) {
            capsule(ex - wr * 1.1f, ey - hr * 0.95f, ex + wr * 1.1f, ey - hr * 1.05f, Math.max(0.55f, R * 0.045f), INK);
            capsule(ex + wr * 1.1f, ey - hr * 1.05f, ex + wr * 1.6f, ey - hr * 1.4f, Math.max(0.5f, R * 0.035f), INK);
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
