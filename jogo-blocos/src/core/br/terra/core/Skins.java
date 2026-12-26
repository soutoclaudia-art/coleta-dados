package br.terra.core;

/**
 * Texturas e malha dos personagens personalizados. Cada jogador tem 16 blocos do atlas a partir de base(j).
 * Desenho em grade 16x16 (cada celula = 2x2 pixels do bloco de 32px).
 */
public final class Skins {
    public static final int HEAD_F = 0, HEAD_S = 1, HEAD_B = 2, HEAD_T = 3, TORSO_F = 4, TORSO_S = 5, ARM = 6, LEG = 7,
            SKIRT = 8, HAIR = 9, SKINP = 10;

    public static int base(int player) { return 132 + 16 * player; }

    private static final int T = Tex.TILE;
    private static int[] at;
    private static int curTile;

    // ---------------------------------------------------------------- utilidades
    private static int shade(int c, float f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f));
        int g = Math.min(255, (int) (((c >> 8) & 255) * f));
        int b = Math.min(255, (int) ((c & 255) * f));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static float hash(int x, int y, int s) {
        int h = x * 374761393 + y * 668265263 + s * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    private static void px(int x, int y, int c) {
        if (x < 0 || y < 0 || x >= T || y >= T) return;
        at[((curTile / Tex.PER_ROW) * T + y) * Tex.SIZE + (curTile % Tex.PER_ROW) * T + x] = c;
    }

    private static int get(int x, int y) {
        return at[((curTile / Tex.PER_ROW) * T + y) * Tex.SIZE + (curTile % Tex.PER_ROW) * T + x];
    }

    /** Celula da grade 16x16 com uma leve textura de tecido/pele. */
    private static void cell(int cx, int cy, int c) {
        for (int y = 0; y < 2; y++)
            for (int x = 0; x < 2; x++) px(cx * 2 + x, cy * 2 + y, shade(c, 0.95f + hash(cx * 2 + x, cy * 2 + y, curTile) * 0.08f));
    }

    private static void rows(int y0, int y1, int c) {
        for (int y = y0; y <= y1; y++) for (int x = 0; x < 16; x++) cell(x, y, c);
    }

    private static void fill(int c) { rows(0, 15, c); }

    private static void begin(int tile) { curTile = tile; }

    // ---------------------------------------------------------------- texturas
    public static void paint(int[] atlas, int player, Look l) {
        at = atlas;
        int b = base(player);
        int skin = Look.SKIN[l.skin], hair = Look.HAIRC[l.hairColor], top = Look.COLORS[l.topColor];
        int bot = Look.COLORS[l.bottomColor], shoe = Look.COLORS[l.shoes];
        boolean bald = l.hair == 5;
        int stubble = mix(skin, hair, 0.45f);

        // cabelo liso (mechas)
        begin(b + HAIR);
        for (int y = 0; y < T; y++)
            for (int x = 0; x < T; x++) {
                float strand = hash(x, 0, 77) * 0.16f + (l.hair == 3 ? hash(x / 3, y / 3, 78) * 0.2f : 0);
                px(x, y, shade(hair, 0.86f + strand + hash(x, y, 79) * 0.05f));
            }
        begin(b + SKINP);
        fill(skin);

        // rosto
        begin(b + HEAD_F);
        fill(skin);
        if (bald) rows(0, 1, stubble);
        else {
            rows(0, 2, hair);
            switch (l.hair) {
                case 0: for (int x = 0; x < 6; x++) cell(x, 3, hair); cell(15, 3, hair); break;
                case 3: rows(3, 3, hair); for (int x = 0; x < 16; x += 2) cell(x, 4, hair); cell(0, 5, hair); cell(15, 5, hair); break;
                default: cell(0, 3, hair); cell(1, 3, hair); cell(14, 3, hair); cell(15, 3, hair); break;
            }
            if (l.hair == 1) for (int y = 4; y <= 11; y++) { cell(0, y, hair); cell(15, y, hair); }
        }
        int brow = bald ? shade(skin, 0.55f) : shade(hair, 0.8f);
        int by = l.girl ? 5 : 6;
        for (int x = 3; x <= 5; x++) cell(x, by, brow);
        for (int x = 10; x <= 12; x++) cell(x, by, brow);
        int eye = Look.EYES[l.eyes];
        for (int y = 7; y <= 8; y++) {
            cell(4, y, 0xFFF4F4F4);
            cell(5, y, eye);
            cell(10, y, eye);
            cell(11, y, 0xFFF4F4F4);
        }
        // brilho no olho
        px(10, 14, 0xFFFFFFFF);
        px(20, 14, 0xFFFFFFFF);
        if (l.girl) {
            for (int x = 7; x <= 11; x++) px(x, 13, 0xFF1A1414);
            for (int x = 20; x <= 24; x++) px(x, 13, 0xFF1A1414);
            px(6, 12, 0xFF1A1414);
            px(25, 12, 0xFF1A1414);
            int blush = mix(skin, 0xFFF07090, 0.3f);
            cell(3, 10, blush);
            cell(12, 10, blush);
        }
        cell(7, 9, shade(skin, 0.9f));
        cell(8, 9, shade(skin, 0.9f));
        cell(7, 10, shade(skin, 0.84f));
        cell(8, 10, shade(skin, 0.84f));
        int mouth = 0xFF8C3B3B;
        if (l.face == 1) {
            for (int x = 6; x <= 9; x++) cell(x, 12, shade(mouth, 0.85f));
        } else {
            for (int x = 6; x <= 9; x++) cell(x, 12, mouth);
            cell(5, 11, mouth);
            cell(10, 11, mouth);
            for (int x = 13; x <= 18; x++) px(x, 26, 0xFFF4F4F4); // dentes
        }
        if (l.face == 2) {
            int fr = shade(skin, 0.72f);
            int[][] dots = {{6, 19}, {9, 20}, {7, 22}, {25, 19}, {22, 20}, {24, 22}, {12, 21}, {19, 21}};
            for (int[] d : dots) px(d[0], d[1], fr);
        }
        if (l.face == 3) {
            int fr = 0xFF202024;
            for (int x = 3; x <= 6; x++) { cell(x, 6, fr); cell(x, 9, fr); }
            for (int x = 9; x <= 12; x++) { cell(x, 6, fr); cell(x, 9, fr); }
            for (int y = 6; y <= 9; y++) { cell(3, y, fr); cell(6, y, fr); cell(9, y, fr); cell(12, y, fr); }
            cell(7, 7, fr);
            cell(8, 7, fr);
            for (int y = 7; y <= 8; y++) { cell(4, y, 0xFFF4F4F4); cell(5, y, eye); cell(10, y, eye); cell(11, y, 0xFFF4F4F4); }
        }

        // lados, nuca e topo da cabeca
        begin(b + HEAD_S);
        fill(skin);
        if (bald) rows(0, 2, stubble);
        else rows(0, l.hair == 0 ? 3 : 5, hair);
        cell(7, 8, shade(skin, 0.86f));
        cell(8, 8, shade(skin, 0.86f));
        cell(7, 9, shade(skin, 0.86f));
        begin(b + HEAD_B);
        fill(skin);
        if (bald) rows(0, 11, stubble);
        else rows(0, l.hair == 0 || l.hair == 4 ? 11 : 15, hair);
        begin(b + HEAD_T);
        fill(bald ? stubble : hair);

        // tronco
        begin(b + TORSO_F);
        fill(top);
        switch (l.top) {
            case 0:
                for (int x = 6; x <= 9; x++) cell(x, 0, skin);
                cell(7, 1, skin);
                cell(8, 1, skin);
                rows(15, 15, shade(top, 0.85f));
                break;
            case 1:
                for (int x = 4; x <= 11; x++) cell(x, 0, shade(top, 0.78f));
                for (int y = 1; y <= 5; y++) { cell(6, y, 0xFFF2F2F2); cell(9, y, 0xFFF2F2F2); }
                for (int y = 10; y <= 13; y++) for (int x = 4; x <= 11; x++) cell(x, y, shade(top, 0.85f));
                rows(15, 15, shade(top, 0.78f));
                break;
            case 2:
                for (int x = 5; x <= 10; x++) cell(x, 0, 0xFFF4F4F4);
                for (int x = 6; x <= 9; x++) cell(x, 1, 0xFFF4F4F4);
                rows(12, 12, shade(top, 0.75f));
                break;
            default:
                rows(6, 15, bot);
                for (int y = 3; y <= 5; y++) for (int x = 4; x <= 11; x++) cell(x, y, bot);
                for (int y = 0; y <= 2; y++) { cell(3, y, bot); cell(4, y, bot); cell(11, y, bot); cell(12, y, bot); }
                cell(4, 4, 0xFFF0C840);
                cell(11, 4, 0xFFF0C840);
                for (int y = 8; y <= 11; y++) for (int x = 6; x <= 9; x++) cell(x, y, shade(bot, 0.85f));
                break;
        }
        begin(b + TORSO_S);
        fill(top);
        if (l.top == 3) rows(6, 15, bot);
        if (l.top == 1) rows(0, 2, shade(top, 0.82f));

        // bracos
        begin(b + ARM);
        fill(skin);
        int sleeve = l.top == 1 ? 13 : 5;
        rows(0, sleeve, top);
        rows(sleeve, sleeve, shade(top, 0.82f));

        // pernas
        begin(b + LEG);
        fill(skin);
        boolean pants = l.top == 3 || (!l.skirt() && l.bottom == 0);
        if (pants) rows(0, 12, bot);
        else if (!l.skirt() && l.bottom == 1) {
            rows(0, 6, bot);
            rows(6, 6, shade(bot, 0.82f));
        }
        rows(13, 15, shoe);
        rows(15, 15, shade(shoe, 0.7f));

        // saia / vestido
        begin(b + SKIRT);
        int sk = l.top == 2 ? top : bot;
        fill(sk);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x += 4) cell(x, y, shade(sk, 0.86f));
        rows(14, 15, shade(sk, 0.75f));
        at = null;
    }

    // ---------------------------------------------------------------- malha
    private static final int[] t6 = new int[6];

    private static int[] tiles(int top, int bottom, int side, int back, int front) {
        t6[0] = top;
        t6[1] = bottom;
        t6[2] = side;
        t6[3] = side;
        t6[4] = back;
        t6[5] = front;
        return t6;
    }

    /** Personagem inteiro. Frente = -Z local. leg/arm = balanco das pernas/bracos; lt = ceu*16+bloco. */
    /** Tile da chapa de armadura vestida, ou -1 se o espaco esta vazio. */
    public static int armorTile(int id) {
        if (!Items.isArmor(id) || id == Items.MASK || id == Items.FLIPPERS) return -1;
        int m;
        if (Items.isCopperArmor(id)) m = 3;
        else if (Items.isGoldArmor(id)) m = 4;
        else m = (id - Items.ARMOR_BASE) / 4; // 0 couro, 1 ferro, 2 diamante
        return Tex.ARMOR_WORN + m;
    }

    /** Armadura vestida por cima do boneco: um pouco maior que cada parte do corpo. ids: capacete, peito, calca, botas. */
    public static int armor(float[] a, int n, double ox, double oy, double oz, float yaw, Look l, int[] ids,
                            float leg, float arm, float lt) {
        float w = l.girl ? 0.23f : 0.25f, aw = l.girl ? 0.13f : 0.14f, e = 0.035f;
        int t;
        if (ids[0] == Items.MASK) {
            int[] k = tiles(Tex.C_BLACK, Tex.C_BLACK, Tex.C_BLACK, Tex.C_BLACK, Tex.C_BLACK), v = tiles(Tex.ICE, Tex.ICE, Tex.ICE, Tex.ICE, Tex.ICE);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.25f, 1.56f, -0.25f, 0.25f, 1.62f, 0.25f, k, 1f, lt); // tira
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.2f, 1.5f, -0.3f, 0.2f, 1.7f, -0.23f, tiles(Tex.C_YELLOW, Tex.C_YELLOW, Tex.C_YELLOW, Tex.C_YELLOW, Tex.C_YELLOW), 1f, lt);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.17f, 1.53f, -0.32f, 0.17f, 1.67f, -0.29f, v, 1f, lt);
        }
        if (ids[3] == Items.FLIPPERS) {
            int[] k = tiles(Tex.DROWNED_SKIN, Tex.DROWNED_SKIN, Tex.DROWNED_SKIN, Tex.DROWNED_SKIN, Tex.DROWNED_SKIN);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.28f, 0f, -0.42f + leg, 0.0f, 0.07f, 0.12f + leg, k, 1f, lt);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, 0.0f, 0f, -0.42f - leg, 0.28f, 0.07f, 0.12f - leg, k, 1f, lt);
        }
        if ((t = armorTile(ids[3])) >= 0) { // botas
            int[] tt = tiles(t, t, t, t, t);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.24f - e, -0.01f, -0.1f + leg - e, -0.02f + e, 0.24f, 0.1f + leg + e, tt, 1f, lt);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, 0.02f - e, -0.01f, -0.1f - leg - e, 0.24f + e, 0.24f, 0.1f - leg + e, tt, 1f, lt);
        }
        if ((t = armorTile(ids[2])) >= 0) { // calca (acima das botas)
            int[] tt = tiles(t, t, t, t, t);
            float y0 = armorTile(ids[3]) >= 0 ? 0.25f : 0.12f;
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.24f - e * 0.6f, y0, -0.1f + leg - e * 0.6f, -0.02f + e * 0.6f, 0.76f, 0.1f + leg + e * 0.6f, tt, 1f, lt);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, 0.02f - e * 0.6f, y0, -0.1f - leg - e * 0.6f, 0.24f + e * 0.6f, 0.76f, 0.1f - leg + e * 0.6f, tt, 1f, lt);
        }
        if ((t = armorTile(ids[1])) >= 0) { // peitoral e ombreiras
            int[] tt = tiles(t, t, t, t, t);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -w - e, 0.7f, -0.13f - e, w + e, 1.4f, 0.13f + e, tt, 1f, lt);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -w - aw - e, 1.08f, -0.09f - arm - e, -w, 1.42f, 0.09f - arm + e, tt, 1f, lt);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, w, 1.08f, -0.09f + arm - e, w + aw + e, 1.42f, 0.09f + arm + e, tt, 1f, lt);
        }
        if ((t = armorTile(ids[0])) >= 0) { // capacete: deixa o rosto aparecer
            int[] tt = tiles(t, t, t, t, t);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.26f, 1.72f, -0.26f, 0.26f, 1.88f, 0.26f, tt, 1f, lt);   // topo
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.26f, 1.4f, -0.1f, -0.23f, 1.72f, 0.26f, tt, 1f, lt);     // lado esq
            n = Mesher.box6(a, n, ox, oy, oz, yaw, 0.23f, 1.4f, -0.1f, 0.26f, 1.72f, 0.26f, tt, 1f, lt);       // lado dir
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.26f, 1.4f, 0.23f, 0.26f, 1.72f, 0.26f, tt, 1f, lt);      // nuca
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.26f, 1.66f, -0.27f, 0.26f, 1.72f, -0.23f, tt, 1f, lt);  // aba da testa
        }
        return n;
    }

    public static int mesh(float[] a, int n, double ox, double oy, double oz, float yaw, Look l, int player,
                           float leg, float arm, float lt) {
        int b = base(player);
        float w = l.girl ? 0.23f : 0.25f, aw = l.girl ? 0.13f : 0.14f;
        int[] t;
        t = tiles(b + LEG, b + LEG, b + LEG, b + LEG, b + LEG);
        n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.24f, 0f, -0.1f + leg, -0.02f, 0.72f, 0.1f + leg, t, 1f, lt);
        n = Mesher.box6(a, n, ox, oy, oz, yaw, 0.02f, 0f, -0.1f - leg, 0.24f, 0.72f, 0.1f - leg, t, 1f, lt);
        if (l.skirt()) {
            float y0 = l.top == 2 ? 0.36f : 0.42f;
            t = tiles(b + SKIRT, b + SKIRT, b + SKIRT, b + SKIRT, b + SKIRT);
            n = Mesher.box6(a, n, ox, oy, oz, yaw, -w - 0.03f, y0, -0.16f, w + 0.03f, 0.8f, 0.16f, t, 1f, lt);
        }
        t = tiles(b + TORSO_S, b + TORSO_S, b + TORSO_S, b + TORSO_S, b + TORSO_F);
        n = Mesher.box6(a, n, ox, oy, oz, yaw, -w, 0.72f, -0.13f, w, 1.38f, 0.13f, t, 1f, lt);
        t = tiles(b + TORSO_S, b + SKINP, b + ARM, b + ARM, b + ARM);
        n = Mesher.box6(a, n, ox, oy, oz, yaw, -w - aw, 0.74f, -0.09f - arm, -w, 1.38f, 0.09f - arm, t, 1f, lt);
        n = Mesher.box6(a, n, ox, oy, oz, yaw, w, 0.74f, -0.09f + arm, w + aw, 1.38f, 0.09f + arm, t, 1f, lt);
        t = tiles(b + HEAD_T, b + SKINP, b + HEAD_S, b + HEAD_B, b + HEAD_F);
        n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.23f, 1.38f, -0.23f, 0.23f, 1.84f, 0.23f, t, 1f, lt);
        int h = b + HAIR;
        t = tiles(h, h, h, h, h);
        switch (l.hair) {
            case 1: n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.24f, 1.0f, 0.22f, 0.24f, 1.8f, 0.29f, t, 1f, lt); break;
            case 2:
                n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.07f, 1.22f, 0.22f, 0.07f, 1.68f, 0.35f, t, 1f, lt);
                break;
            case 3:
                n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.28f, 1.66f, -0.26f, 0.28f, 1.98f, 0.29f, t, 1f, lt);
                n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.27f, 1.42f, 0.18f, 0.27f, 1.7f, 0.29f, t, 1f, lt);
                break;
            case 4: n = Mesher.box6(a, n, ox, oy, oz, yaw, -0.1f, 1.8f, 0.04f, 0.1f, 2.0f, 0.24f, t, 1f, lt); break;
            default: break;
        }
        return n;
    }
}
