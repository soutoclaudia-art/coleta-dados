package br.terra.core;

/** Caixas (x0,y0,z0,x1,y1,z1 em 0..1) de cada forma, para colisao, mira e desenho. */
public final class Shapes {
    private static final float D = 0.1875f; // espessura da porta

    /** Direcao (0..3) para onde o jogador olha: 0 +Z, 1 +X, 2 -Z, 3 -X. */
    public static int facing(float yaw) {
        // o jogador olha para (-sin yaw, -cos yaw) -> converte para os quatro lados
        double fx = -Math.sin(yaw), fz = -Math.cos(yaw);
        if (Math.abs(fz) >= Math.abs(fx)) return fz > 0 ? 0 : 2;
        return fx > 0 ? 1 : 3;
    }

    private static int put(float[] o, int n, float a, float b, float c, float d, float e, float f) {
        o[n] = a; o[n + 1] = b; o[n + 2] = c; o[n + 3] = d; o[n + 4] = e; o[n + 5] = f;
        return n + 6;
    }

    /** Placa da porta para a direcao f (lado onde a placa encosta). */
    private static int doorPlate(float[] o, int n, int f) {
        switch (f & 3) {
            case 0: return put(o, n, 0, 0, 0, 1, 1, D);
            case 1: return put(o, n, 0, 0, 0, D, 1, 1);
            case 2: return put(o, n, 0, 0, 1 - D, 1, 1, 1);
            default: return put(o, n, 1 - D, 0, 0, 1, 1, 1);
        }
    }

    /** Placa da escada de mao (encostada na parede do lado f). */
    private static int ladderPlate(float[] o, int n, int f) {
        float t = 0.0625f;
        switch (f & 3) {
            case 0: return put(o, n, 0, 0, 0, 1, 1, t);
            case 1: return put(o, n, 0, 0, 0, t, 1, 1);
            case 2: return put(o, n, 0, 0, 1 - t, 1, 1, 1);
            default: return put(o, n, 1 - t, 0, 0, 1, 1, 1);
        }
    }

    /** Caixas da forma desenhada/selecionavel. Devolve o numero de floats escritos (6 por caixa). */
    public static int boxes(int b, int meta, float[] o) {
        switch (Blocks.SHAPE[b]) {
            case Blocks.S_SLAB:
                return put(o, 0, 0, 0, 0, 1, 0.5f, 1);
            case Blocks.S_STAIRS: {
                int n = put(o, 0, 0, 0, 0, 1, 0.5f, 1);
                switch (meta & 3) {
                    case 0: return put(o, n, 0, 0.5f, 0.5f, 1, 1, 1);
                    case 1: return put(o, n, 0.5f, 0.5f, 0, 1, 1, 1);
                    case 2: return put(o, n, 0, 0.5f, 0, 1, 1, 0.5f);
                    default: return put(o, n, 0, 0.5f, 0, 0.5f, 1, 1);
                }
            }
            case Blocks.S_DOOR: {
                int f = meta & 3;
                if ((meta & 4) != 0) f = (f + 1) & 3;
                return doorPlate(o, 0, f);
            }
            case Blocks.S_LADDER:
                return ladderPlate(o, 0, meta);
            case Blocks.S_BED:
                return put(o, 0, 0, 0, 0, 1, 0.5625f, 1);
            case Blocks.S_FARMLAND:
                return put(o, 0, 0, 0, 0, 1, 0.9375f, 1);
            case Blocks.S_TORCH:
                return put(o, 0, 0.4f, 0, 0.4f, 0.6f, 0.65f, 0.6f);
            case Blocks.S_CROSS:
                return put(o, 0, 0.15f, 0, 0.15f, 0.85f, 0.8f, 0.85f);
            case Blocks.S_RAIL:
                return put(o, 0, 0, 0, 0, 1, 0.0625f, 1);
            case Blocks.S_BREW: {
                int n = put(o, 0, 0.1f, 0, 0.1f, 0.9f, 0.125f, 0.9f);
                n = put(o, n, 0.44f, 0.125f, 0.44f, 0.56f, 0.875f, 0.56f);
                return put(o, n, 0.2f, 0.6f, 0.47f, 0.8f, 0.68f, 0.53f);
            }
            case Blocks.S_ENCHANT:
                return put(o, 0, 0, 0, 0, 1, 0.75f, 1);
            case Blocks.S_SIGN: {
                // poste + tabua virada para o jogador que colocou
                int n = put(o, 0, 0.44f, 0, 0.44f, 0.56f, 0.5f, 0.56f);
                if ((meta & 1) == 0) return put(o, n, 0.04f, 0.45f, 0.44f, 0.96f, 1f, 0.56f);
                return put(o, n, 0.44f, 0.45f, 0.04f, 0.56f, 1f, 0.96f);
            }
            default:
                return put(o, 0, 0, 0, 0, 1, 1, 1);
        }
    }

    /** Caixas de colisao: vazio para blocos nao solidos. */
    public static int collision(int b, int meta, float[] o) {
        if (!Blocks.SOLID[b]) return 0;
        return boxes(b, meta, o);
    }

    private Shapes() {}
}
