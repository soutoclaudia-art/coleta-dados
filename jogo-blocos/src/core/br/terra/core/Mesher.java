package br.terra.core;

/** Monta a malha de um chunk: so faces visiveis. Vertice = x,y,z,u,v,luz (6 floats). */
public final class Mesher {
    public static final int FLOATS = 6;
    public float[] op = new float[16384];
    public int opN;
    public float[] wa = new float[4096];
    public int waN;

    private Chunk c, xm, xp, zm, zp;

    // faces: 0 +Y, 1 -Y, 2 +X, 3 -X, 4 +Z, 5 -Z ; 4 cantos (x,y,z) em ordem anti-horaria vista de fora
    static final int[][] CORNERS = {
            {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0},
            {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1},
            {1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1},
            {0, 0, 1, 0, 1, 1, 0, 1, 0, 0, 0, 0},
            {1, 0, 1, 1, 1, 1, 0, 1, 1, 0, 0, 1},
            {0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0},
    };
    static final int[][] DIR = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
    static final float[] SHADE = {1f, 0.5f, 0.8f, 0.8f, 0.66f, 0.66f};
    // uv por canto: (u0,v1) (u0,v0) (u1,v0) (u1,v1)
    static final int[] UVU = {0, 0, 1, 1}, UVV = {1, 0, 0, 1};

    private int at(int x, int y, int z) {
        if (y < 0) return Blocks.BEDROCK;
        if (y >= Chunk.H) return Blocks.AIR;
        if (x < 0) return xm == null ? Blocks.STONE : xm.get(x + 16, y, z);
        if (x > 15) return xp == null ? Blocks.STONE : xp.get(x - 16, y, z);
        if (z < 0) return zm == null ? Blocks.STONE : zm.get(x, y, z + 16);
        if (z > 15) return zp == null ? Blocks.STONE : zp.get(x, y, z - 16);
        return c.get(x, y, z);
    }

    public void build(World w, Chunk chunk) {
        c = chunk;
        xm = w.chunk(c.cx - 1, c.cz);
        xp = w.chunk(c.cx + 1, c.cz);
        zm = w.chunk(c.cx, c.cz - 1);
        zp = w.chunk(c.cx, c.cz + 1);
        opN = 0;
        waN = 0;
        int maxY = Math.min(Chunk.H - 1, c.maxY);
        for (int y = 0; y <= maxY; y++)
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) {
                    int b = c.get(x, y, z);
                    if (b == Blocks.AIR) continue;
                    if (b == Blocks.WATER) {
                        boolean waterAbove = at(x, y + 1, z) == Blocks.WATER;
                        float topH = waterAbove ? 1f : 0.88f;
                        for (int f = 0; f < 6; f++) {
                            int n = at(x + DIR[f][0], y + DIR[f][1], z + DIR[f][2]);
                            if (n == Blocks.WATER || Blocks.OPAQUE[n]) continue;
                            emitWater(f, x, y, z, topH);
                        }
                        continue;
                    }
                    boolean emis = Blocks.emissive(b);
                    for (int f = 0; f < 6; f++) {
                        int n = at(x + DIR[f][0], y + DIR[f][1], z + DIR[f][2]);
                        if (Blocks.OPAQUE[n]) continue;
                        if (n == b) continue; // vidro com vidro
                        int tile = f == 0 ? Blocks.TOP[b] : (f == 1 ? Blocks.BOTTOM[b] : Blocks.SIDE[b]);
                        float sh = emis ? 2f : SHADE[f];
                        // sombra simples: faces laterais e topo perto do fundo ficam mais escuras
                        if (!emis && y < WorldGen.SEA - 4) sh *= 0.8f;
                        emit(f, x, y, z, tile, sh);
                    }
                }
    }

    private void emit(int f, int x, int y, int z, int tile, float shade) {
        if (opN + 4 * FLOATS > op.length) {
            float[] n = new float[op.length * 2];
            System.arraycopy(op, 0, n, 0, opN);
            op = n;
        }
        opN = put(op, opN, f, x, y, z, tile, shade, 1f);
    }

    private void emitWater(int f, int x, int y, int z, float topH) {
        if (waN + 4 * FLOATS > wa.length) {
            float[] n = new float[wa.length * 2];
            System.arraycopy(wa, 0, n, 0, waN);
            wa = n;
        }
        waN = put(wa, waN, f, x, y, z, Tex.WATER, SHADE[f], topH);
    }

    static final float EPS = 1f / 2048f;

    static int put(float[] a, int n, int f, float x, float y, float z, int tile, float shade, float topH) {
        float u0 = (tile % Tex.PER_ROW) / 16f + EPS, v0 = (tile / Tex.PER_ROW) / 16f + EPS;
        float u1 = u0 + 1 / 16f - 2 * EPS, v1 = v0 + 1 / 16f - 2 * EPS;
        int[] cs = CORNERS[f];
        for (int i = 0; i < 4; i++) {
            a[n++] = x + cs[i * 3];
            a[n++] = y + (cs[i * 3 + 1] == 1 ? topH : 0);
            a[n++] = z + cs[i * 3 + 2];
            a[n++] = UVU[i] == 0 ? u0 : u1;
            a[n++] = UVV[i] == 0 ? v0 : v1;
            a[n++] = shade;
        }
        return n;
    }

    /** Caixa girada (para criaturas). (cx,cz) = centro; yaw gira em torno do eixo Y. */
    public static int box(float[] a, int n, double ox, double oy, double oz, float yaw,
                          float x0, float y0, float z0, float x1, float y1, float z1,
                          int tile, int frontTile, float light) {
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        for (int f = 0; f < 6; f++) {
            int tl = f == 5 ? frontTile : tile;
            float u0 = (tl % Tex.PER_ROW) / 16f + EPS, v0 = (tl / Tex.PER_ROW) / 16f + EPS;
            float u1 = u0 + 1 / 16f - 2 * EPS, v1 = v0 + 1 / 16f - 2 * EPS;
            int[] cs = CORNERS[f];
            for (int i = 0; i < 4; i++) {
                float lx = cs[i * 3] == 1 ? x1 : x0;
                float ly = cs[i * 3 + 1] == 1 ? y1 : y0;
                float lz = cs[i * 3 + 2] == 1 ? z1 : z0;
                float wx = lx * cy + lz * sy;
                float wz = -lx * sy + lz * cy;
                a[n++] = (float) (ox + wx);
                a[n++] = (float) (oy + ly);
                a[n++] = (float) (oz + wz);
                a[n++] = UVU[i] == 0 ? u0 : u1;
                a[n++] = UVV[i] == 0 ? v0 : v1;
                a[n++] = light > 1.5f ? light : SHADE[f] * light;
            }
        }
        return n;
    }
}
