package br.terra.core;

/** Coluna de 16x64x16 blocos, com metadado (orientacao, estagio...) e luz calculada. */
public final class Chunk {
    public static final int W = 16, H = 64, N = W * W * H;
    public final int cx, cz;
    public final byte[] b = new byte[N];
    public final byte[] m = new byte[N];
    /** Luz (ceu<<4 | bloco) calculada no ultimo meshing; usada por criaturas e itens. */
    public final byte[] light = new byte[N];
    public boolean lit;
    public int maxY;
    public boolean modified;
    public boolean meshDirty = true;

    // dados de GPU (geridos pelo Renderer, apenas na thread do OpenGL)
    public int vbo, quads, wvbo, wquads;
    public boolean gpu;

    public Chunk(int cx, int cz) {
        this.cx = cx;
        this.cz = cz;
    }

    public static int idx(int x, int y, int z) { return (y * W + z) * W + x; }

    public int get(int x, int y, int z) { return b[(y * W + z) * W + x] & 255; }

    public int meta(int x, int y, int z) { return m[(y * W + z) * W + x] & 255; }

    public void set(int x, int y, int z, int id) { set(x, y, z, id, 0); }

    public void set(int x, int y, int z, int id, int meta) {
        int i = (y * W + z) * W + x;
        b[i] = (byte) id;
        m[i] = (byte) meta;
        if (id != 0 && y > maxY) maxY = y;
    }

    public void recomputeMaxY() {
        maxY = 0;
        for (int y = H - 1; y >= 0; y--) {
            int base = y * W * W;
            for (int i = 0; i < W * W; i++) {
                if (b[base + i] != 0) {
                    maxY = y;
                    return;
                }
            }
        }
    }

    public static long key(int cx, int cz) { return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL); }
}
