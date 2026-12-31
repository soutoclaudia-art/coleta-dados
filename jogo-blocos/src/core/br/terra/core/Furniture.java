package br.terra.core;

/** 4.1: moveis da casa. meta & 3 = lado das costas (0 +Z, 1 +X, 2 -Z, 3 -X), como na cadeira. */
final class Furniture {
    private Furniture() {}

    /** Bits que so existem na malha: ha outro sofa igual do lado (nao desenha o braco). */
    static final int JOIN_A = 64, JOIN_B = 128;

    /** Caixa desenhada com as costas em +Z e girada para o lado certo. */
    private static int put(float[] o, int n, int f, float x0, float y0, float z0, float x1, float y1, float z1) {
        float a0 = x0, a1 = x1, c0 = z0, c1 = z1;
        switch (f & 3) {
            case 1: a0 = z0; a1 = z1; c0 = 1 - x1; c1 = 1 - x0; break;
            case 2: a0 = 1 - x1; a1 = 1 - x0; c0 = 1 - z1; c1 = 1 - z0; break;
            case 3: a0 = 1 - z1; a1 = 1 - z0; c0 = x0; c1 = x1; break;
        }
        o[n] = a0; o[n + 1] = y0; o[n + 2] = c0;
        o[n + 3] = a1; o[n + 4] = y1; o[n + 5] = c1;
        return n + 6;
    }

    static int boxes(int b, int m, float[] o) {
        int f = m & 3, n;
        switch (b) {
            case Blocks.SOFA:
                n = put(o, 0, f, 0, 0.0625f, 0, 1, 0.4375f, 0.75f);
                n = put(o, n, f, 0, 0.0625f, 0.75f, 1, 1, 1);
                if ((m & JOIN_A) == 0) n = put(o, n, f, 0, 0.4375f, 0, 0.1875f, 0.6875f, 0.75f);
                if ((m & JOIN_B) == 0) n = put(o, n, f, 0.8125f, 0.4375f, 0, 1, 0.6875f, 0.75f);
                return n;
            case Blocks.FRIDGE:
                n = put(o, 0, f, 0.03f, 0, 0.1f, 0.97f, 1, 1);
                return put(o, n, f, 0.8f, 0.25f, 0.02f, 0.88f, 0.75f, 0.1f);
            case Blocks.TV:
                n = put(o, 0, f, 0.25f, 0, 0.35f, 0.75f, 0.0625f, 0.7f);
                n = put(o, n, f, 0.4375f, 0.0625f, 0.5f, 0.5625f, 0.25f, 0.6f);
                return put(o, n, f, 0, 0.1875f, 0.4375f, 1, 0.9375f, 0.5625f);
            case Blocks.SHADE:
                n = put(o, 0, 0, 0.3125f, 0, 0.3125f, 0.6875f, 0.0625f, 0.6875f);
                n = put(o, n, 0, 0.45f, 0.0625f, 0.45f, 0.55f, 0.5625f, 0.55f);
                return put(o, n, 0, 0.1875f, 0.5f, 0.1875f, 0.8125f, 0.9375f, 0.8125f);
            case Blocks.SINK:
                n = put(o, 0, f, 0, 0, 0.0625f, 1, 0.8125f, 1);
                n = put(o, n, f, 0, 0.8125f, 0, 1, 0.9375f, 1);
                n = put(o, n, f, 0.4375f, 0.9375f, 0.8125f, 0.5625f, 1.1875f, 0.9375f);
                return put(o, n, f, 0.4375f, 1.0625f, 0.5625f, 0.5625f, 1.1875f, 0.8125f);
            case Blocks.TUB: {
                // meta & 4 = metade da cabeceira (lado +Z); a agua com espuma fica no meio
                boolean head = (m & 4) != 0;
                n = put(o, 0, f, 0.0625f, 0.0625f, head ? 0 : 0.0625f, 0.9375f, 0.4375f, head ? 0.9375f : 1);
                n = put(o, n, f, 0, 0, 0, 0.125f, 0.625f, 1);
                n = put(o, n, f, 0.875f, 0, 0, 1, 0.625f, 1);
                if (head) return put(o, n, f, 0.125f, 0, 0.875f, 0.875f, 0.75f, 1);
                n = put(o, n, f, 0.125f, 0, 0, 0.875f, 0.625f, 0.125f);
                return put(o, n, f, 0.4375f, 0.625f, 0.03f, 0.5625f, 0.875f, 0.25f);
            }
            case Blocks.SHELF:
                n = put(o, 0, f, 0, 0.0625f, 0.5625f, 1, 0.125f, 1);
                n = put(o, n, f, 0, 0.5625f, 0.5625f, 1, 0.625f, 1);
                n = put(o, n, f, 0.0625f, 0.125f, 0.625f, 0.625f, 0.5f, 0.9375f);
                n = put(o, n, f, 0.7f, 0.125f, 0.65f, 0.9f, 0.375f, 0.85f);
                return put(o, n, f, 0.375f, 0.625f, 0.625f, 0.9375f, 1, 0.9375f);
            case Blocks.TROPHY_WIND: case Blocks.TROPHY_SAND:
                n = put(o, 0, 0, 0.25f, 0, 0.25f, 0.75f, 0.1875f, 0.75f);
                n = put(o, n, 0, 0.4375f, 0.1875f, 0.4375f, 0.5625f, 0.4375f, 0.5625f);
                n = put(o, n, 0, 0.3125f, 0.4375f, 0.3125f, 0.6875f, 0.75f, 0.6875f);
                return put(o, n, 0, 0.4f, 0.75f, 0.4f, 0.6f, 0.95f, 0.6f);
        }
        return put(o, 0, 0, 0, 0, 0, 1, 1, 1);
    }

    /** Textura da caixa box (0, 1, 2...) na face f; front = face da frente do movel. */
    static int tile(int b, int m, int box, int f, int front) {
        switch (b) {
            case Blocks.SOFA: return Tex.WOOL0 + ((m >> 2) & 7);
            case Blocks.FRIDGE: return box == 1 ? Tex.ANVIL : f == front ? ((m & 8) != 0 ? Tex.FRIDGE_TOP : Tex.FRIDGE_LOW) : Tex.FRIDGE_SIDE;
            case Blocks.TV: return box == 2 && f == front ? ((m & 4) != 0 ? Tex.TV_CH0 + ((m >> 3) & 3) % 3 : Tex.TV_OFF) : Tex.TV_BACK;
            case Blocks.SHADE: return box == 2 ? ((m & 1) != 0 ? Tex.SHADE_ON : Tex.SHADE_OFF) : Tex.LOG_SIDE;
            case Blocks.SINK: return box == 0 ? (f == front ? Tex.WARD_FRONT : Tex.WARD_SIDE) : box == 1 ? (f == 0 ? Tex.SINK_TOP : Tex.PORCELAIN) : Tex.ANVIL;
            case Blocks.TUB: return box == 0 ? (f == 0 ? Tex.TUB_WATER : Tex.PORCELAIN) : box == 4 ? Tex.ANVIL : Tex.PORCELAIN;
            case Blocks.SHELF: return box < 2 ? Tex.PLANKS : box == 3 ? Tex.POT : f >= 2 ? Tex.BOOKS : Tex.PLANKS;
            case Blocks.TROPHY_WIND: case Blocks.TROPHY_SAND:
                return box == 0 ? Tex.LOG_SIDE : box < 3 ? Tex.GOLD_BLOCK : b == Blocks.TROPHY_WIND ? Tex.WIND_CRYSTAL : Tex.SERP_SKIN;
        }
        return Tex.PLANKS;
    }

    static boolean bright(int b, int m, int box, int f, int front) {
        return b == Blocks.SHADE && box == 2 && (m & 1) != 0 || b == Blocks.TV && box == 2 && f == front && (m & 4) != 0
                || (b == Blocks.TROPHY_WIND) && box == 3;
    }
}
