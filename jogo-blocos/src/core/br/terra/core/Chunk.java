package br.terra.core;

/** Coluna de 16x64x16 blocos, com metadado (orientacao, estagio...) e luz calculada. */
public final class Chunk {
    public static final int W = 16, H = 64, N = W * W * H;
    public final int cx, cz;
    public final byte[] b = new byte[N];
    public final byte[] m = new byte[N];
    /** 3.7: byte alto do id (blocos 256+); so existe nos chunks que usam. */
    public byte[] hi;
    /** Luz (ceu<<4 | bloco) calculada no ultimo meshing; usada por criaturas e itens. */
    public final byte[] light = new byte[N];
    public boolean lit;
    public int maxY;
    public boolean modified;
    public boolean meshDirty = true;
    /** 3.9: posicao do sol usada na sombra da malha atual. */
    public int sunPhase;

    // dados de GPU (geridos pelo Renderer, apenas na thread do OpenGL)
    public int vbo, quads, wvbo, wquads, svbo, squads;
    public boolean gpu;

    public Chunk(int cx, int cz) {
        this.cx = cx;
        this.cz = cz;
    }

    public static int idx(int x, int y, int z) { return (y * W + z) * W + x; }

    public int get(int x, int y, int z) { return at((y * W + z) * W + x); }

    public int at(int i) { return hi == null ? b[i] & 255 : (b[i] & 255) | (hi[i] << 8); }

    public int meta(int x, int y, int z) { return m[(y * W + z) * W + x] & 255; }

    public void set(int x, int y, int z, int id) { set(x, y, z, id, 0); }

    public void set(int x, int y, int z, int id, int meta) {
        int i = (y * W + z) * W + x;
        b[i] = (byte) id;
        if (id > 255 && hi == null) hi = new byte[N];
        if (hi != null) hi[i] = (byte) (id >> 8);
        m[i] = (byte) meta;
        if (id != 0 && y > maxY) maxY = y;
    }

    public void recomputeMaxY() {
        maxY = 0;
        for (int y = H - 1; y >= 0; y--) {
            int base = y * W * W;
            for (int i = 0; i < W * W; i++) {
                if (at(base + i) != 0) {
                    maxY = y;
                    return;
                }
            }
        }
    }

    public static long key(int cx, int cz) { return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL); }

    /** Divisao que arredonda para baixo (a do Java so existe em Android mais novo). */
    static int floorDiv(int a, int b) { int q = a / b; return a % b < 0 ? q - 1 : q; }
}
