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

    /** Quatro pes de movel: a..b a partir de cada canto. */
    private static int feet(float[] o, int n, float a, float b, float h) {
        n = put(o, n, a, 0, a, b, h, b);
        n = put(o, n, 1 - b, 0, a, 1 - a, h, b);
        n = put(o, n, a, 0, 1 - b, b, h, 1 - a);
        return put(o, n, 1 - b, 0, 1 - b, 1 - a, h, 1 - a);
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
            case Blocks.S_FENCE: {
                int n = put(o, 0, 0.375f, 0, 0.375f, 0.625f, 1, 0.625f);
                for (int d = 0; d < 4; d++) {
                    if ((meta & (1 << d)) == 0) continue;
                    n = arm(o, n, d, 0.375f, 0.5625f, 0.4375f, 0.5625f);
                    n = arm(o, n, d, 0.75f, 0.9375f, 0.4375f, 0.5625f);
                }
                return n;
            }
            case Blocks.S_WALL: {
                int n = put(o, 0, 0.25f, 0, 0.25f, 0.75f, 1, 0.75f);
                for (int d = 0; d < 4; d++) if ((meta & (1 << d)) != 0) n = arm(o, n, d, 0, 0.8125f, 0.3125f, 0.6875f);
                return n;
            }
            case Blocks.S_TRAP: {
                if ((meta & 4) == 0) return (meta & 8) != 0 ? put(o, 0, 0, 0.8125f, 0, 1, 1, 1) : put(o, 0, 0, 0, 0, 1, 0.1875f, 1);
                switch (meta & 3) { // aberto: em pe, do lado oposto a quem colocou
                    case 0: return put(o, 0, 0, 0, 0.8125f, 1, 1, 1);
                    case 1: return put(o, 0, 0.8125f, 0, 0, 1, 1, 1);
                    case 2: return put(o, 0, 0, 0, 0, 1, 1, 0.1875f);
                    default: return put(o, 0, 0, 0, 0, 0.1875f, 1, 1);
                }
            }
            case Blocks.S_GATE: {
                boolean ax = (meta & 1) != 0, open = (meta & 4) != 0;
                int n = sw(o, 0, ax, 0, 0.3125f, 0.4375f, 0.125f, 1, 0.5625f);
                n = sw(o, n, ax, 0.875f, 0.3125f, 0.4375f, 1, 1, 0.5625f);
                if (open) {
                    n = sw(o, n, ax, 0, 0.375f, 0.5625f, 0.125f, 0.9375f, 1);
                    return sw(o, n, ax, 0.875f, 0.375f, 0.5625f, 1, 0.9375f, 1);
                }
                n = sw(o, n, ax, 0.125f, 0.375f, 0.4375f, 0.875f, 0.5625f, 0.5625f);
                n = sw(o, n, ax, 0.125f, 0.75f, 0.4375f, 0.875f, 0.9375f, 0.5625f);
                return sw(o, n, ax, 0.4375f, 0.5625f, 0.4375f, 0.5625f, 0.75f, 0.5625f);
            }
            case Blocks.S_CHAIR: {
                // assento, encosto (atras de quem senta) e quatro pes
                int n = put(o, 0, 0.125f, 0.4375f, 0.125f, 0.875f, 0.5625f, 0.875f);
                switch (meta & 3) {
                    case 0: n = put(o, n, 0.125f, 0.5625f, 0.75f, 0.875f, 1.1875f, 0.875f); break;
                    case 1: n = put(o, n, 0.75f, 0.5625f, 0.125f, 0.875f, 1.1875f, 0.875f); break;
                    case 2: n = put(o, n, 0.125f, 0.5625f, 0.125f, 0.875f, 1.1875f, 0.25f); break;
                    default: n = put(o, n, 0.125f, 0.5625f, 0.125f, 0.25f, 1.1875f, 0.875f);
                }
                return feet(o, n, 0.125f, 0.25f, 0.4375f);
            }
            case Blocks.S_FURN:
                return Furniture.boxes(b, meta, o);
            case Blocks.S_DINING:
                return feet(o, put(o, 0, 0, 0.8125f, 0, 1, 0.9375f, 1), 0.0625f, 0.1875f, 0.8125f);
            case Blocks.S_CARPET:
                return put(o, 0, 0, 0, 0, 1, 0.0625f, 1);
            case Blocks.S_LANTERN: {
                int n = put(o, 0, 0.3125f, 0, 0.3125f, 0.6875f, 0.5625f, 0.6875f);
                return put(o, n, 0.375f, 0.5625f, 0.375f, 0.625f, 0.6875f, 0.625f);
            }
            case Blocks.S_BELL: {
                // trave de madeira no alto e o sino pendurado
                int n = put(o, 0, 0.0625f, 0.8125f, 0.4375f, 0.9375f, 0.9375f, 0.5625f);
                n = put(o, n, 0.3125f, 0.25f, 0.3125f, 0.6875f, 0.75f, 0.6875f);
                return put(o, n, 0.25f, 0.1875f, 0.25f, 0.75f, 0.3125f, 0.75f);
            }
            case Blocks.S_POT:
                return put(o, 0, 0.3125f, 0, 0.3125f, 0.6875f, 0.375f, 0.6875f);
            case Blocks.S_LEVER: {
                // base de pedra e haste inclinada para um lado (desligada) ou outro (ligada)
                int n = put(o, 0, 0.3125f, 0, 0.375f, 0.6875f, 0.125f, 0.625f);
                if ((meta & 1) != 0) return put(o, n, 0.5625f, 0.125f, 0.4375f, 0.6875f, 0.625f, 0.5625f);
                return put(o, n, 0.3125f, 0.125f, 0.4375f, 0.4375f, 0.625f, 0.5625f);
            }
            case Blocks.S_BUTTON:
                return put(o, 0, 0.3125f, 0, 0.375f, 0.6875f, (meta & 1) != 0 ? 0.0625f : 0.125f, 0.625f);
            case Blocks.S_PLATE:
                return put(o, 0, 0.0625f, 0, 0.0625f, 0.9375f, (meta & 1) != 0 ? 0.03125f : 0.0625f, 0.9375f);
            case Blocks.S_WIRE:
                return put(o, 0, 0, 0, 0, 1, 0.03125f, 1);
            case Blocks.S_HEAD: {
                // cabeca do pistao: placa no lado de fora e haste ate o pistao (meta = face 0..5)
                int d = meta & 7;
                int axis = d < 2 ? 1 : (d < 4 ? 0 : 2);
                boolean pos = (d & 1) == 0;
                float p0 = pos ? 0.75f : 0f, p1 = pos ? 1f : 0.25f, r0 = pos ? 0f : 0.25f, r1 = pos ? 0.75f : 1f;
                float[] a = new float[6], rr = new float[6];
                for (int k = 0; k < 3; k++) { a[k] = 0; a[k + 3] = 1; rr[k] = 0.375f; rr[k + 3] = 0.625f; }
                a[axis] = p0; a[axis + 3] = p1;
                rr[axis] = r0; rr[axis + 3] = r1;
                int n = put(o, 0, a[0], a[1], a[2], a[3], a[4], a[5]);
                return put(o, n, rr[0], rr[1], rr[2], rr[3], rr[4], rr[5]);
            }
            case Blocks.S_ANVIL: {
                boolean ax = (meta & 1) != 0;
                int n = sw(o, 0, ax, 0.125f, 0, 0.125f, 0.875f, 0.25f, 0.875f);
                n = sw(o, n, ax, 0.25f, 0.25f, 0.3125f, 0.75f, 0.625f, 0.6875f);
                return sw(o, n, ax, 0, 0.625f, 0.1875f, 1, 1, 0.8125f);
            }
            case Blocks.S_FRAME: {
                // quadro cheio ou moldura menor, encostados na parede do lado f
                float a = b == Blocks.PAINTING || b == Blocks.CANVAS ? 0f : b == Blocks.PLAQUE ? 0.1875f : 0.125f, c = 1 - a, t = 0.0625f;
                switch (meta & 3) {
                    case 0: return put(o, 0, a, a, 0, c, c, t);
                    case 1: return put(o, 0, 0, a, a, t, c, c);
                    case 2: return put(o, 0, a, a, 1 - t, c, c, 1);
                    default: return put(o, 0, 1 - t, a, a, 1, c, c);
                }
            }
            case Blocks.S_STAND: {
                int n = put(o, 0, 0.1875f, 0, 0.1875f, 0.8125f, 0.0625f, 0.8125f);
                return put(o, n, 0.4375f, 0.0625f, 0.4375f, 0.5625f, 1f, 0.5625f);
            }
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

    /** Barra da cerca do centro ate o lado d (0 +Z, 1 +X, 2 -Z, 3 -X). */
    private static int arm(float[] o, int n, int d, float y0, float y1, float a, float b) {
        switch (d) {
            case 0: return put(o, n, a, y0, 0.625f, b, y1, 1);
            case 1: return put(o, n, 0.625f, y0, a, 1, y1, b);
            case 2: return put(o, n, a, y0, 0, b, y1, 0.375f);
            default: return put(o, n, 0, y0, a, 0.375f, y1, b);
        }
    }

    /** Caixa com x e z trocados quando swap (bloco girado 90 graus). */
    private static int sw(float[] o, int n, boolean swap, float x0, float y0, float z0, float x1, float y1, float z1) {
        return swap ? put(o, n, z0, y0, x0, z1, y1, x1) : put(o, n, x0, y0, z0, x1, y1, z1);
    }

    /** Caixas de colisao: vazio para blocos nao solidos. Cercas e portoes fechados tem 1,5 de altura. */
    public static int collision(int b, int meta, float[] o) {
        if (!Blocks.SOLID[b]) return 0;
        if (Blocks.SHAPE[b] == Blocks.S_FENCE) {
            int n = put(o, 0, 0.375f, 0, 0.375f, 0.625f, 1.5f, 0.625f);
            for (int d = 0; d < 4; d++) if ((meta & (1 << d)) != 0) n = arm(o, n, d, 0, 1.5f, 0.375f, 0.625f);
            return n;
        }
        if (Blocks.SHAPE[b] == Blocks.S_WALL) {
            int n = put(o, 0, 0.25f, 0, 0.25f, 0.75f, 1.5f, 0.75f);
            for (int d = 0; d < 4; d++) if ((meta & (1 << d)) != 0) n = arm(o, n, d, 0, 1.5f, 0.3125f, 0.6875f);
            return n;
        }
        if (Blocks.SHAPE[b] == Blocks.S_GATE) {
            if ((meta & 4) != 0) return 0;
            return sw(o, 0, (meta & 1) != 0, 0, 0, 0.375f, 1, 1.5f, 0.625f);
        }
        return boxes(b, meta, o);
    }

    private Shapes() {}
}
