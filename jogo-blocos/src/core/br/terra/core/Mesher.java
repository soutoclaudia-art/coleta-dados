package br.terra.core;

/**
 * Monta a malha de um chunk com luz (ceu + blocos). Vertice = x,y,z,u,v,sombra,luz (7 floats).
 * A luz e calculada numa regiao de 44x64x44 (o chunk mais 14 blocos de margem), que cobre todo o
 * alcance de uma fonte de luz (15).
 */
public final class Mesher {
    public static final int FLOATS = 7;
    public float[] op = new float[16384];
    public int opN;
    public float[] wa = new float[4096];
    public int waN;

    // ---------------------------------------------------------------- 4.0: faces iguais e vizinhas viram uma so
    /** Malha das faces unidas; usa a textura em tira (uma linha por bloco), que repete na horizontal. */
    public float[] st = new float[16384];
    public int stN;
    private static final int MAX_RUN = 8;
    /** Blocos da tira e a linha de cada textura (-1 = fica na malha comum). */
    static final int[] STRIP = new int[32];
    static final int[] ROW = new int[1024];
    static int stripN;

    static {
        java.util.Arrays.fill(ROW, -1);
        int[] ids = {Blocks.GRASS, Blocks.DIRT, Blocks.STONE, Blocks.SAND, Blocks.COBBLE, Blocks.PLANKS, Blocks.GRAVEL, Blocks.SNOW,
                Blocks.SNOW_GRASS, Blocks.LOG, Blocks.STONE_BRICK, Blocks.BRICK, Blocks.SANDSTONE, Blocks.CLAY, Blocks.BEDROCK, Blocks.BASALT};
        for (int b : ids)
            for (int t : new int[]{Blocks.TOP[b], Blocks.SIDE[b], Blocks.BOTTOM[b]})
                if (ROW[t] < 0 && stripN < STRIP.length) {
                    ROW[t] = stripN;
                    STRIP[stripN++] = t;
                }
    }

    /** Ultima face de cada direcao (e coluna, nas faces de lado): posicao na malha, fim, tamanho, textura e linha. */
    private final int[][] rq = new int[6][16], rEnd = new int[6][16], rLen = new int[6][16], rTile = new int[6][16], rKey = new int[6][16];

    /** Passa a face recem-criada (fim da malha comum) para a tira, esticando a anterior se for igual. */
    private void merge(int start, int f, int x, int y, int z, int tile) {
        int ax = f == 2 || f == 3 ? 2 : 0, base = ax == 0 ? x : z, slot = ax == 0 ? 0 : x, key = ax == 0 ? y * 16 + z : y;
        int fl = FLOATS;
        boolean flat = true;
        for (int i = 0; i < 4 && flat; i++)
            for (int j = i + 1; j < 4; j++) {
                int p = start + i * fl, q = start + j * fl;
                if (op[p + ax] != op[q + ax] && op[p + 1] == op[q + 1] && op[p + 2 - ax] == op[q + 2 - ax]
                        && (op[p + 5] != op[q + 5] || op[p + 6] != op[q + 6])) flat = false;
            }
        opN = start;
        if (flat && rLen[f][slot] > 0 && rLen[f][slot] < MAX_RUN && rEnd[f][slot] == base && rTile[f][slot] == tile && rKey[f][slot] == key) {
            int r = rq[f][slot], same = 0;
            for (int i = 0; i < 4; i++)
                for (int j = 0; j < 4; j++) {
                    int p = start + i * fl, q = r + j * fl;
                    if (op[p + ax] == base && st[q + ax] == base && op[p + 1] == st[q + 1] && op[p + 2 - ax] == st[q + 2 - ax]
                            && op[p + 5] == st[q + 5] && op[p + 6] == st[q + 6]) same++;
                }
            if (same == 2) {
                for (int j = 0; j < 4; j++) {
                    int q = r + j * fl;
                    if (st[q + ax] == base) {
                        st[q + ax] = base + 1;
                        st[q + 3] += 1;
                    }
                }
                rEnd[f][slot]++;
                rLen[f][slot]++;
                return;
            }
        }
        if (stN + 4 * fl > st.length) st = java.util.Arrays.copyOf(st, st.length * 2);
        float tv = (tile / Tex.PER_ROW) * Tex.INV;
        for (int i = 0; i < 4; i++) {
            int p = start + i * fl, q = stN + i * fl;
            System.arraycopy(op, p, st, q, fl);
            st[q + 3] = op[p + ax] - base;
            st[q + 4] = (ROW[tile] + (op[p + 4] - tv) * Tex.PER_ROW) / STRIP.length;
        }
        rq[f][slot] = stN;
        rEnd[f][slot] = base + 1;
        rLen[f][slot] = flat ? 1 : 0;
        rTile[f][slot] = tile;
        rKey[f][slot] = key;
        stN += 4 * fl;
    }

    /** Alarga cada face um triz: sem isso, faces de tamanhos diferentes deixam pontinhos claros na emenda. */
    private void seal() {
        for (int q = 0; q < stN; q += 4 * FLOATS)
            for (int a = 0; a < 3; a++) {
                float lo = st[q + a], hi = lo;
                for (int i = 1; i < 4; i++) {
                    float v = st[q + i * FLOATS + a];
                    lo = Math.min(lo, v);
                    hi = Math.max(hi, v);
                }
                if (hi - lo < 0.5f) continue;
                for (int i = 0; i < 4; i++) st[q + i * FLOATS + a] += st[q + i * FLOATS + a] == lo ? -0.0012f : 0.0012f;
            }
    }

    static final int M = 14, R = 16 + 2 * M, H = Chunk.H, RR = R * R;
    private final short[] ids = new short[RR * H];
    private final byte[] sky = new byte[RR * H];
    private final byte[] blk = new byte[RR * H];
    private final int[] full = new int[RR];
    private static final int QN = 1 << 19, QM = QN - 1;
    private final int[] queue = new int[QN];
    private final float[] bx = new float[64];

    private Chunk c;
    private World wd;

    // ---------------------------------------------------------------- 3.9: sombra do sol
    /** 0 desligada, 1 sol fixo, 2 acompanha o sol (refaz as malhas ao longo do dia). */
    public static int shadows = 1;
    public static int sunPhase = 2;
    /** Angulo do sol em cada fase do dia (nunca rente ao chao, para a sombra nao ficar infinita). */
    private static final double[] PHASE = {0.75, 1.1, 1.2, 1.95, 2.4};
    private static final double[] PHASE_END = {0.9, 1.35, 1.75, 2.2, 9};

    /** Muda a direcao da sombra conforme a hora; a noite fica como estava. */
    public static void setSun(double angle) {
        int ph = 2;
        if (shadows == 2) {
            if (angle >= Math.PI) return;
            ph = 0;
            while (angle > PHASE_END[ph]) ph++;
        }
        sunPhase = ph;
    }

    private boolean sunOn() { return shadows > 0 && foam; }

    /** Raio do ponto (coordenadas do chunk) ate o sol: algum bloco no caminho? */
    private boolean shaded(double px, double py, double pz) {
        double th = PHASE[c.sunPhase], dx = Math.cos(th), dy = Math.sin(th), dz = 0.3;
        int x = (int) Math.floor(px), y = (int) Math.floor(py), z = (int) Math.floor(pz);
        int sx = dx > 0 ? 1 : -1;
        double ix = 1 / Math.abs(dx), iy = 1 / dy, iz = 1 / dz;
        double tx = (dx > 0 ? x + 1 - px : px - x) * ix, ty = (y + 1 - py) * iy, tz = (z + 1 - pz) * iz;
        for (int k = 0; k < 40; k++) {
            if (tx < ty && tx < tz) { x += sx; tx += ix; }
            else if (ty < tz) { y++; ty += iy; }
            else { z++; tz += iz; }
            if (y > yTopTmp || y >= H || x < -M || z < -M || x >= 16 + M || z >= 16 + M) return false;
            int b = ids[ri(x + M, y, z + M)];
            if (Blocks.OPAQUE[b] || b == Blocks.LEAVES) return true;
        }
        return false;
    }

    /** Luz do ceu mais fraca se a planta ou peca esta na sombra. */
    private float sunLt(float lt, int x, int y, int z) {
        return lt >= 12 * 16 && sunOn() && shaded(x + 0.5, y + 0.6, z + 0.5) ? lt - 2 * 16 : lt;
    }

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
    /** Face da frente para cada direcao de colocacao (o lado virado para o jogador). */
    public static final int[] FRONT_FACE = {5, 3, 4, 2};

    private static int ri(int x, int y, int z) { return (y * R + z) * R + x; }

    // ---------------------------------------------------------------- luz
    private void computeLight(World w) {
        int ox = c.cx * 16 - M, oz = c.cz * 16 - M;
        int top = 0;
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++) {
                Chunk n = w.chunk(c.cx + dx, c.cz + dz);
                if (n != null && n.maxY > top) top = n.maxY;
            }
        int y1 = Math.min(H - 1, top + 15);
        java.util.Arrays.fill(blk, (byte) 0);
        int qh = 0, qt = 0;
        // copia os blocos dos 3x3 chunks
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++) {
                Chunk n = w.chunk(c.cx + dx, c.cz + dz);
                int bx0 = n.cx * 16 - ox, bz0 = n.cz * 16 - oz;
                int sx0 = Math.max(0, -bx0), sx1 = Math.min(16, R - bx0);
                int sz0 = Math.max(0, -bz0), sz1 = Math.min(16, R - bz0);
                if (sx0 >= sx1 || sz0 >= sz1) continue;
                for (int y = 0; y <= y1; y++)
                    for (int z = sz0; z < sz1; z++) {
                        int src = (y * 16 + z) * 16;
                        int dst = (y * R + z + bz0) * R + bx0;
                        for (int x = sx0; x < sx1; x++) {
                            int id = n.at(src + x);
                            ids[dst + x] = (short) id;
                            if (id != 0 && (Blocks.EMIT[id] > 0 || Blocks.varEmit(id))) {
                                int e = Blocks.emit(id, n.m[src + x] & 255);
                                if (e > 0) {
                                    int ri = dst + x;
                                    blk[ri] = (byte) e;
                                    queue[qt++ & QM] = ri;
                                }
                            }
                        }
                    }
            }
        // ceu: desce cada coluna
        for (int z = 0; z < R; z++)
            for (int x = 0; x < R; x++) {
                int l = 15, f = y1 + 1;
                boolean fullRun = true;
                for (int y = y1; y >= 0; y--) {
                    int i = ri(x, y, z);
                    int cost = Blocks.LIGHT_COST[ids[i]];
                    if (cost >= 15) l = 0;
                    else if (cost > 0) l = Math.max(0, l - cost);
                    if (fullRun) {
                        if (l == 15) f = y;
                        else fullRun = false;
                    }
                    sky[i] = (byte) l;
                }
                full[z * R + x] = f;
            }
        // luz de bloco
        propagate(blk, qh, qt);
        // semeia so onde a luz do ceu pode entrar de lado
        qh = 0;
        qt = 0;
        for (int z = 0; z < R; z++)
            for (int x = 0; x < R; x++) {
                int mx = 0;
                if (x > 0) mx = Math.max(mx, full[z * R + x - 1]);
                if (x < R - 1) mx = Math.max(mx, full[z * R + x + 1]);
                if (z > 0) mx = Math.max(mx, full[(z - 1) * R + x]);
                if (z < R - 1) mx = Math.max(mx, full[(z + 1) * R + x]);
                mx = Math.min(mx, y1 + 1);
                for (int y = 0; y < mx; y++) {
                    int i = ri(x, y, z);
                    if (sky[i] > 1) queue[qt++ & QM] = i;
                }
            }
        propagate(sky, qh, qt);
        // guarda a luz do proprio chunk (para criaturas e itens)
        for (int y = 0; y < H; y++)
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) {
                    int ci = Chunk.idx(x, y, z);
                    if (y > y1) {
                        c.light[ci] = (byte) 0xF0;
                    } else {
                        int i = ri(x + M, y, z + M);
                        c.light[ci] = (byte) ((sky[i] << 4) | blk[i]);
                    }
                }
        c.lit = true;
        yTop = y1;
    }

    private int yTop;

    private void propagate(byte[] L, int qh, int qt) {
        while (qh != qt) {
            int i = queue[qh++ & QM];
            int l = L[i];
            if (l <= 1) continue;
            int x = i % R, z = (i / R) % R, y = i / RR;
            for (int f = 0; f < 6; f++) {
                int nx = x + DIR[f][0], ny = y + DIR[f][1], nz = z + DIR[f][2];
                if (nx < 0 || nz < 0 || nx >= R || nz >= R || ny < 0 || ny > yTopTmp) continue;
                int n = ri(nx, ny, nz);
                int cost = Blocks.LIGHT_COST[ids[n]];
                if (cost >= 15) continue;
                int nl = l - 1 - cost;
                if (nl > L[n]) {
                    L[n] = (byte) nl;
                    queue[qt++ & QM] = n;
                }
            }
        }
    }

    private int yTopTmp;

    /** Luz empacotada (ceu*16+bloco) numa celula da regiao, em coordenadas do chunk. */
    private float lightAt(int x, int y, int z) {
        if (y > yTop) return 15 * 16;
        if (y < 0) return 0;
        int i = ri(x + M, y, z + M);
        return sky[i] * 16 + blk[i];
    }

    private int skyAt(int x, int y, int z) {
        if (y > yTop) return 15;
        if (y < 0) return 0;
        return sky[ri(x + M, y, z + M)];
    }

    private int blkAt(int x, int y, int z) {
        if (y > yTop || y < 0) return 0;
        return blk[ri(x + M, y, z + M)];
    }

    private boolean opaqueAt(int x, int y, int z) { return Blocks.OPAQUE[at(x, y, z)]; }

    private int at(int x, int y, int z) {
        if (y < 0) return Blocks.BEDROCK;
        if (y >= H) return Blocks.AIR;
        return ids[ri(x + M, y, z + M)];
    }

    // ---------------------------------------------------------------- malha
    public void build(World w, Chunk chunk) {
        c = chunk;
        wd = w;
        c.sunPhase = sunPhase;
        opN = 0;
        waN = 0;
        stN = 0;
        for (int[] r : rLen) java.util.Arrays.fill(r, 0);
        int top = 0;
        for (int dz = -1; dz <= 1; dz++)
            for (int dx = -1; dx <= 1; dx++) {
                Chunk n = w.chunk(c.cx + dx, c.cz + dz);
                if (n != null && n.maxY > top) top = n.maxY;
            }
        yTopTmp = Math.min(H - 1, top + 15);
        computeLight(w);
        int maxY = Math.min(H - 1, c.maxY);
        for (int y = 0; y <= maxY; y++)
            for (int z = 0; z < 16; z++)
                for (int x = 0; x < 16; x++) {
                    int b = c.get(x, y, z);
                    if (b == Blocks.AIR) continue;
                    if (Blocks.wet(b)) {
                        boolean waterAbove = Blocks.wet(at(x, y + 1, z));
                        float topH = waterAbove ? 1f : flowH(b, c.meta(x, y, z));
                        float lt = lightAt(x, y, z);
                        int wx = c.cx * 16 + x, wz = c.cz * 16 + z;
                        for (int f = 0; f < 6; f++) {
                            int n = at(x + DIR[f][0], y + DIR[f][1], z + DIR[f][2]);
                            if (Blocks.OPAQUE[n]) continue;
                            if (Blocks.wet(n)) {
                                // degrau entre niveis da corrente: fecha a lateral
                                if (f < 2 || Blocks.wet(at(x + DIR[f][0], y + 1, z + DIR[f][2]))) continue;
                                if (flowH(n, n == Blocks.FLOW ? wd.meta(wx + DIR[f][0], y, wz + DIR[f][2]) : 0) > topH - 0.02f) continue;
                            }
                            emitWater(b, f, x, y, z, topH, f == 0 && !waterAbove ? lightAt(x, y + 1, z) : lt);
                        }
                        if (Blocks.seaPlant(b)) cross(b, c.meta(x, y, z), x, y, z); // algas e corais ficam dentro da agua
                        continue;
                    }
                    if (b == Blocks.LAVA) {
                        boolean lavaAbove = at(x, y + 1, z) == Blocks.LAVA;
                        float topH = lavaAbove ? 1f : 0.88f;
                        for (int f = 0; f < 6; f++) {
                            int n = at(x + DIR[f][0], y + DIR[f][1], z + DIR[f][2]);
                            if (n == Blocks.LAVA || Blocks.OPAQUE[n]) continue;
                            ensureOp();
                            int st = opN;
                            opN = quad(op, opN, f, x, y, z, 0, 0, 0, 1, topH, 1, Tex.LAVA, 2f, 15 * 16 + 15);
                            addFlag(op, st, opN, LAVA_FLAG); // o shader faz a lava ondular e correr
                        }
                        continue;
                    }
                    int meta = c.meta(x, y, z);
                    if (Blocks.isStainedGlass(b)) {
                        float lt = lightAt(x, y, z);
                        for (int f = 0; f < 6; f++) {
                            int n = at(x + DIR[f][0], y + DIR[f][1], z + DIR[f][2]);
                            if (n == b || Blocks.OPAQUE[n]) continue;
                            emitTrans(f, x, y, z, Blocks.SIDE[b], lightAt(x + DIR[f][0], y + DIR[f][1], z + DIR[f][2]));
                        }
                        continue;
                    }
                    int shape = Blocks.SHAPE[b];
                    if (shape == Blocks.S_CUBE) cube(b, meta, x, y, z);
                    else if (shape == Blocks.S_CROSS) cross(b, meta, x, y, z);
                    else shaped(b, meta, x, y, z, shape);
                }
        seal();
    }

    private void cube(int b, int meta, int x, int y, int z) {
        boolean emis = Blocks.emissive(b);
        int frontFace = Blocks.FRONT[b] >= 0 ? FRONT_FACE[meta & 3] : -1;
        if (b == Blocks.PISTON) frontFace = meta & 7;
        for (int f = 0; f < 6; f++) {
            int nx = x + DIR[f][0], ny = y + DIR[f][1], nz = z + DIR[f][2];
            int n = at(nx, ny, nz);
            if (Blocks.OPAQUE[n]) continue;
            if (n == b) continue; // vidro com vidro
            int tile;
            if (b == Blocks.PISTON) tile = f == frontFace ? ((meta & 8) != 0 ? Tex.PISTON_INNER : Tex.PISTON_FRONT)
                    : (f == (frontFace ^ 1) ? Tex.PISTON_BACK : Tex.PISTON_SIDE);
            else if (f == frontFace) tile = (meta & 4) != 0 && b == Blocks.FURNACE ? Tex.FURNACE_LIT : (meta & 4) != 0 && b == Blocks.STOVE ? Tex.STOVE_LIT : Blocks.FRONT[b];
            else tile = f == 0 ? Blocks.TOP[b] : (f == 1 ? Blocks.BOTTOM[b] : Blocks.SIDE[b]);
            float sh = emis ? 2f : SHADE[f];
            ensureOp();
            int start = opN;
            if (smooth && !emis) opN = smoothFace(f, x, y, z, nx, ny, nz, tile, sh);
            else opN = quad(op, opN, f, x, y, z, 0, 0, 0, 1, 1, 1, tile, sh, lightAt(nx, ny, nz));
            if (b == Blocks.LEAVES && foam) addFlag(op, start, opN, SWAY_LEAF);
            else if (!emis && ROW[tile] >= 0 && Blocks.OPAQUE[b] && !Blocks.wet(n)) merge(start, f, x, y, z, tile);
        }
    }

    private void cross(int b, int meta, int x, int y, int z) {
        int tile = Blocks.TOP[b];
        if (b == Blocks.WHEAT) tile = Tex.WHEAT0 + Math.min(3, (meta & 7) / 2);
        else if (b == Blocks.CARROTS) tile = Tex.CARROT0 + Math.min(3, (meta & 7) / 2);
        else if (b == Blocks.MELON_STEM) tile = (meta & 7) >= 7 ? Tex.STEM1 : Tex.STEM0;
        else if (b == Blocks.POTATOES) tile = Tex.POTATO0 + Math.min(3, (meta & 7) / 2);
        else if (b == Blocks.CORN) tile = Tex.CORN0 + Math.min(3, (meta & 7) / 2);
        else if (b == Blocks.PUMPKIN_STEM) tile = (meta & 7) >= 7 ? Tex.PSTEM1 : Tex.PSTEM0;
        float lt = sunLt(lightAt(x, y, z), x, y, z);
        float u0 = (tile % Tex.PER_ROW) * Tex.INV + EPS, v0 = (tile / Tex.PER_ROW) * Tex.INV + EPS;
        float u1 = u0 + 1 * Tex.INV - 2 * EPS, v1 = v0 + 1 * Tex.INV - 2 * EPS;
        float a = 0.15f, bb = 0.85f;
        float[][] diag = {{a, a, bb, bb}, {a, bb, bb, a}};
        for (int d = 0; d < 2; d++) {
            float x0 = x + diag[d][0], z0 = z + diag[d][1], x1 = x + diag[d][2], z1 = z + diag[d][3];
            for (int side = 0; side < 2; side++) {
                ensureOp();
                float ax = side == 0 ? x0 : x1, az = side == 0 ? z0 : z1;
                float cx = side == 0 ? x1 : x0, cz = side == 0 ? z1 : z0;
                opN = vtx(op, opN, ax, y, az, u0, v1, 0.85f, lt);
                opN = vtx(op, opN, ax, y + 1, az, u0, v0, 0.85f, lt);
                opN = vtx(op, opN, cx, y + 1, cz, u1, v0, 0.85f, lt);
                opN = vtx(op, opN, cx, y, cz, u1, v1, 0.85f, lt);
                if (foam && b != Blocks.CACTUS) addFlag(op, opN - 3 * FLOATS, opN - FLOATS, SWAY_PLANT);
            }
        }
    }

    private void shaped(int b, int meta, int x, int y, int z, int shape) {
        if (shape == Blocks.S_RAIL && meta >= 6) {
            ramp(b, meta, x, y, z);
            return;
        }
        if (b == Blocks.SOFA) {
            // sofas lado a lado viram um so, sem bracos no meio
            int sx = c.cx * 16 + x, sz = c.cz * 16 + z, sf = meta & 3;
            int ax = sf == 0 ? -1 : sf == 2 ? 1 : 0, az = sf == 1 ? 1 : sf == 3 ? -1 : 0;
            if (wd.get(sx + ax, y, sz + az) == b && (wd.meta(sx + ax, y, sz + az) & 3) == sf) meta |= Furniture.JOIN_A;
            if (wd.get(sx - ax, y, sz - az) == b && (wd.meta(sx - ax, y, sz - az) & 3) == sf) meta |= Furniture.JOIN_B;
        }
        int n = shape == Blocks.S_TORCH ? torchBox() : Shapes.boxes(b, meta, bx);
        float own = lightAt(x, y, z);
        float dark = own - sunLt(own, x, y, z);
        own -= dark;
        boolean emis = b == Blocks.TORCH || b == Blocks.LANTERN;
        if (b == Blocks.FLOWER_POT && meta > 0) potPlant(meta, x, y, z, own);
        for (int i = 0; i < n; i += 6) {
            float x0 = bx[i], y0 = bx[i + 1], z0 = bx[i + 2], x1 = bx[i + 3], y1 = bx[i + 4], z1 = bx[i + 5];
            for (int f = 0; f < 6; f++) {
                boolean onEdge = (f == 0 && y1 >= 1) || (f == 1 && y0 <= 0) || (f == 2 && x1 >= 1)
                        || (f == 3 && x0 <= 0) || (f == 4 && z1 >= 1) || (f == 5 && z0 <= 0);
                float lt = own;
                if (onEdge) {
                    int nx = x + DIR[f][0], ny = y + DIR[f][1], nz = z + DIR[f][2];
                    if (Blocks.OPAQUE[at(nx, ny, nz)]) continue;
                    lt = lightAt(nx, ny, nz);
                    if (lt >= 12 * 16) lt -= dark;
                }
                int tile;
                float sh = emis ? 2f : SHADE[f];
                if (shape == Blocks.S_FURN) {
                    tile = Furniture.tile(b, meta, i / 6, f, FRONT_FACE[meta & 3]);
                    if (Furniture.bright(b, meta, i / 6, f, FRONT_FACE[meta & 3])) sh = 2f;
                } else if (b == Blocks.DOOR) tile = (meta & 8) != 0 ? Tex.DOOR_TOP : Tex.DOOR_BOTTOM;
                else if (b == Blocks.IRON_DOOR) tile = (meta & 8) != 0 ? Tex.IRON_DOOR_T : Tex.IRON_DOOR_B;
                else if (b == Blocks.LEVER) tile = i == 0 ? Tex.COBBLE : Tex.LOG_SIDE;
                else if (b == Blocks.WIRE) tile = (meta & 1) != 0 ? Tex.WIRE_ON : Tex.WIRE_OFF;
                else if (b == Blocks.PISTON_HEAD) tile = i == 0 ? (f == (meta & 7) ? Tex.PISTON_FRONT : Tex.PLANKS) : Tex.LOG_SIDE;
                else if (b == Blocks.SIGN) tile = i > 0 && f >= 2 ? Tex.SIGN_FACE : Tex.PLANKS;
                else if (b == Blocks.RAIL) tile = Tex.RAIL_NS + Math.min(5, meta & 15);
                else if (b == Blocks.POWERED_RAIL) tile = Tex.PRAIL_NS + (meta & 1);
                else if (b == Blocks.BREWING_STAND) tile = i == 0 ? (f == 0 ? Tex.BREW_TOP : Tex.BREW_SIDE) : Tex.BREW_ROD;
                else if (b == Blocks.FLOWER_POT) tile = f == 0 ? Tex.POT_SOIL : Tex.POT;
                else if (b == Blocks.LANTERN) tile = i > 0 || f <= 1 ? Tex.ANVIL : Tex.LANTERN;
                else if (b == Blocks.PAINTING) {
                    int front = (meta & 3) == 0 ? 4 : (meta & 3) == 1 ? 2 : (meta & 3) == 2 ? 5 : 3;
                    tile = f == front ? Tex.PAINT0 + (meta >> 2) % Blocks.PAINTINGS : Tex.PLANKS;
                }
                else if (b == Blocks.CANVAS || b == Blocks.PLAQUE) {
                    int front = (meta & 3) == 0 ? 4 : (meta & 3) == 1 ? 2 : (meta & 3) == 2 ? 5 : 3;
                    tile = f == front ? b == Blocks.CANVAS ? Tex.CANVAS_BLANK : Tex.PLAQUE : Tex.PLANKS;
                }
                else if (b == Blocks.BELL) tile = i == 0 ? Tex.LOG_SIDE : Tex.BELL;
                else if (b == Blocks.BED) tile = f == 0 ? ((meta & 4) != 0 ? Tex.BED_HEAD : Tex.BED_TOP) : (f == 1 ? Tex.PLANKS : Tex.BED_SIDE);
                else tile = f == 0 ? Blocks.TOP[b] : (f == 1 ? Blocks.BOTTOM[b] : Blocks.SIDE[b]);
                ensureOp();
                opN = quad(op, opN, f, x, y, z, x0, y0, z0, x1, y1, z1, tile, sh, lt);
            }
        }
    }

    /** Iluminacao suave: sombra nos cantos (oclusao) e luz media por vertice. Desligada no modo leve. */
    public static boolean smooth = true;
    /** Fator de sombra pelo numero de vizinhos que tampam o canto (0..3). */
    private static final float[] AO = {1f, 0.8f, 0.66f, 0.52f};
    private final float[] vSh = new float[4], vSky = new float[4], vBl = new float[4];

    private int smoothFace(int f, int x, int y, int z, int nx, int ny, int nz, int tile, float sh) {
        // eixos tangentes da face
        int ax1, ax2;
        if (f <= 1) { ax1 = 0; ax2 = 2; } else if (f <= 3) { ax1 = 1; ax2 = 2; } else { ax1 = 0; ax2 = 1; }
        int[] cs = CORNERS[f];
        // so as faces viradas para o sol recebem sombra projetada (as outras ja sao mais escuras)
        double sdx = Math.cos(PHASE[c.sunPhase]);
        boolean sun = sunOn() && (f == 0 || f == 4 || (f == 2 && sdx > 0.1) || (f == 3 && sdx < -0.1));
        for (int i = 0; i < 4; i++) {
            int s1 = cs[i * 3 + ax1] == 1 ? 1 : -1, s2 = cs[i * 3 + ax2] == 1 ? 1 : -1;
            // deslocamento ao longo do 1o eixo (a*) e do 2o eixo (b*)
            int ax = ax1 == 0 ? s1 : 0, ay = ax1 == 1 ? s1 : 0, az = 0;
            int bxx = 0, by = ax2 == 1 ? s2 : 0, bz = ax2 == 2 ? s2 : 0;
            boolean o1 = opaqueAt(nx + ax, ny + ay, nz + az);
            boolean o2 = opaqueAt(nx + bxx, ny + by, nz + bz);
            boolean oc = (o1 && o2) || opaqueAt(nx + ax + bxx, ny + ay + by, nz + az + bz);
            int occ = o1 && o2 ? 3 : (o1 ? 1 : 0) + (o2 ? 1 : 0) + (oc ? 1 : 0);
            // media da luz nas celulas abertas que tocam o canto
            int sk = skyAt(nx, ny, nz), bl = blkAt(nx, ny, nz), cnt = 1;
            if (!o1) { sk += skyAt(nx + ax, ny + ay, nz + az); bl += blkAt(nx + ax, ny + ay, nz + az); cnt++; }
            if (!o2) { sk += skyAt(nx + bxx, ny + by, nz + bz); bl += blkAt(nx + bxx, ny + by, nz + bz); cnt++; }
            if (!oc) { sk += skyAt(nx + ax + bxx, ny + ay + by, nz + az + bz); bl += blkAt(nx + ax + bxx, ny + ay + by, nz + az + bz); cnt++; }
            vSh[i] = sh * AO[occ];
            vSky[i] = sk / (float) cnt;
            if (sun && vSky[i] > 11) {
                // ponto do canto puxado para dentro da face e para fora do bloco
                double qx = x + 0.5 + (cs[i * 3] - 0.5) * 0.8, qy = y + 0.5 + (cs[i * 3 + 1] - 0.5) * 0.8, qz = z + 0.5 + (cs[i * 3 + 2] - 0.5) * 0.8;
                if (f <= 1) qy = f == 0 ? y + 1.02 : y - 0.02;
                else if (f <= 3) qx = f == 2 ? x + 1.02 : x - 0.02;
                else qz = f == 4 ? z + 1.02 : z - 0.02;
                if (shaded(qx, qy, qz)) vSky[i] -= 2.5f;
            }
            vBl[i] = bl / (float) cnt;
        }
        // escolhe a diagonal que evita a "dobra" escura no meio do quad
        float b0 = vSh[0] * (1 + vSky[0] + vBl[0]), b1 = vSh[1] * (1 + vSky[1] + vBl[1]);
        float b2 = vSh[2] * (1 + vSky[2] + vBl[2]), b3 = vSh[3] * (1 + vSky[3] + vBl[3]);
        int start = b0 + b2 < b1 + b3 ? 1 : 0;
        float tu = (tile % Tex.PER_ROW) * Tex.INV, tv = (tile / Tex.PER_ROW) * Tex.INV;
        int n = opN;
        for (int k = 0; k < 4; k++) {
            int i = (k + start) & 3;
            float px = cs[i * 3], py = cs[i * 3 + 1], pz = cs[i * 3 + 2];
            float u, v;
            if (f <= 1) { u = px; v = pz; }
            else if (f <= 3) { u = pz; v = 1 - py; }
            else { u = px; v = 1 - py; }
            u = Math.max(EPS * 16, Math.min(1 - EPS * 16, u));
            v = Math.max(EPS * 16, Math.min(1 - EPS * 16, v));
            n = vtxL(op, n, x + px, y + py, z + pz, tu + u * Tex.INV, tv + v * Tex.INV, vSh[i], vSky[i], vBl[i]);
        }
        return n;
    }

    private int torchBox() {
        bx[0] = 0.4375f; bx[1] = 0; bx[2] = 0.4375f;
        bx[3] = 0.5625f; bx[4] = 0.625f; bx[5] = 0.5625f;
        return 6;
    }

    private void ensureOp() {
        if (opN + 4 * FLOATS > op.length) {
            float[] n = new float[op.length * 2];
            System.arraycopy(op, 0, n, 0, opN);
            op = n;
        }
    }

    /** Face semitransparente (vidro colorido): vai para a mesma passada da agua. */
    private void emitTrans(int f, int x, int y, int z, int tile, float lt) {
        if (waN + 4 * FLOATS > wa.length) {
            float[] n = new float[wa.length * 2];
            System.arraycopy(wa, 0, n, 0, waN);
            wa = n;
        }
        waN = quad(wa, waN, f, x, y, z, 0, 0, 0, 1, 1, 1, tile, SHADE[f], lt);
    }

    /** Trilho em rampa: sobe 1 bloco para o lado (meta - 6), na ordem 0 +Z, 1 +X, 2 -Z, 3 -X. */
    private void ramp(int b, int meta, int x, int y, int z) {
        int r = (meta - 6) & 3;
        int tile = (b == Blocks.POWERED_RAIL ? Tex.PRAIL_NS : Tex.RAIL_NS) + (r & 1);
        float tu = (tile % Tex.PER_ROW) * Tex.INV, tv = (tile / Tex.PER_ROW) * Tex.INV;
        float lt = Math.max(lightAt(x, y, z), lightAt(x, y + 1, z));
        float[] cx = {0, 1, 1, 0}, cz = {0, 0, 1, 1};
        for (int pass = 0; pass < 2; pass++) {
            ensureOp();
            for (int k = 0; k < 4; k++) {
                int i = pass == 0 ? k : 3 - k;
                float h;
                if (r == 0) h = cz[i];
                else if (r == 1) h = cx[i];
                else if (r == 2) h = 1 - cz[i];
                else h = 1 - cx[i];
                float u = Math.max(EPS * 16, Math.min(1 - EPS * 16, cx[i])), v = Math.max(EPS * 16, Math.min(1 - EPS * 16, cz[i]));
                opN = vtx(op, opN, x + cx[i], y + 0.0625f + h, z + cz[i], tu + u * Tex.INV, tv + v * Tex.INV, 1f, lt);
            }
        }
    }

    /** Flor (ou muda/cacto) plantada no vaso: cruz pequena em cima da terra. */
    private void potPlant(int meta, int x, int y, int z, float lt) {
        int[] tiles = {0, Tex.FLOWER_RED, Tex.FLOWER_YELLOW, Tex.FLOWER_BLUE, Tex.SAPLING, Tex.CACTUS_SIDE};
        int tile = tiles[Math.min(tiles.length - 1, meta)];
        float u0 = (tile % Tex.PER_ROW) * Tex.INV + EPS, v0 = (tile / Tex.PER_ROW) * Tex.INV + EPS;
        float u1 = u0 + Tex.INV - 2 * EPS, v1 = v0 + Tex.INV - 2 * EPS;
        float a = 0.28f, bb = 0.72f, y0 = y + 0.3f, y1 = y + 0.95f;
        float[][] diag = {{a, a, bb, bb}, {a, bb, bb, a}};
        for (int d = 0; d < 2; d++) {
            float x0 = x + diag[d][0], z0 = z + diag[d][1], x1 = x + diag[d][2], z1 = z + diag[d][3];
            for (int side = 0; side < 2; side++) {
                ensureOp();
                float ax = side == 0 ? x0 : x1, az = side == 0 ? z0 : z1;
                float cx = side == 0 ? x1 : x0, cz = side == 0 ? z1 : z0;
                opN = vtx(op, opN, ax, y0, az, u0, v1, 0.85f, lt);
                opN = vtx(op, opN, ax, y1, az, u0, v0, 0.85f, lt);
                opN = vtx(op, opN, cx, y1, cz, u1, v0, 0.85f, lt);
                opN = vtx(op, opN, cx, y0, cz, u1, v1, 0.85f, lt);
            }
        }
    }

    /** Altura da superficie: agua parada 0,88; a corrente baixa com a distancia. */
    private static float flowH(int b, int meta) {
        if (b != Blocks.FLOW) return 0.88f;
        return meta >= 8 ? 1f : 0.88f - 0.1f * meta;
    }

    private void emitWater(int b, int f, int x, int y, int z, float topH, float lt) {
        if (waN + 4 * FLOATS > wa.length) {
            float[] n = new float[wa.length * 2];
            System.arraycopy(wa, 0, n, 0, waN);
            wa = n;
        }
        int start = waN;
        waN = quad(wa, waN, f, x, y, z, 0, 0, 0, 1, topH, 1, b == Blocks.FLOW ? Tex.WATER_FLOW : Tex.WATER, SHADE[f], lt);
        if (b == Blocks.FLOW && foam) addFlag(wa, start, waN, LAVA_FLAG); // na passada da agua: corrente
        if (f == 0) for (int v = start; v < waN; v += FLOATS) wa[v + 5] = 1.02f; // topo: reflete o ceu
        if (f == 0 && topH < 1f && foam) {
            // espuma: cantos que encostam em terra ficam mais claros
            for (int v = start; v < waN; v += FLOATS) {
                int cx = Math.round(wa[v]), cz = Math.round(wa[v + 2]);
                boolean shore = false;
                for (int dz = -1; dz <= 0 && !shore; dz++)
                    for (int dx = -1; dx <= 0; dx++) {
                        int nb = at(cx + dx, y, cz + dz);
                        if (nb != Blocks.WATER && nb != Blocks.AIR && Blocks.SOLID[nb]) { shore = true; break; }
                    }
                if (shore) wa[v + 5] = 1.48f;
            }
        }
    }

    /** Liga espuma na beira da agua e balanco de plantas (desligado no modo leve). */
    public static boolean foam = true;
    static final float SWAY_LEAF = 8192f, SWAY_PLANT = 16384f, LAVA_FLAG = 32768f;

    private static void addFlag(float[] a, int from, int to, float flag) {
        for (int v = from; v < to; v += FLOATS) a[v + 6] += flag;
    }

    public static final float EPS = 1f / 4096f;

    /** lt no formato ceu*16+bloco (inteiros). Gravado como ceu*4*64 + bloco*4 (quartos de nivel). */
    static int vtx(float[] a, int n, float x, float y, float z, float u, float v, float sh, float lt) {
        float skyL = (float) Math.floor(lt / 16f + 0.001f);
        return vtxL(a, n, x, y, z, u, v, sh, skyL, lt - skyL * 16);
    }

    private static int vtxL(float[] a, int n, float x, float y, float z, float u, float v, float sh, float skyL, float blL) {
        a[n++] = x;
        a[n++] = y;
        a[n++] = z;
        a[n++] = u;
        a[n++] = v;
        a[n++] = sh;
        a[n++] = Math.round(skyL * 4) * 64 + Math.round(blL * 4);
        return n;
    }

    /** Uma face de uma caixa (0..1 dentro do bloco) com UV recortado pela propria caixa. */
    static int quad(float[] a, int n, int f, float bxx, float by, float bz,
                    float x0, float y0, float z0, float x1, float y1, float z1, int tile, float shade, float lt) {
        float tu = (tile % Tex.PER_ROW) * Tex.INV, tv = (tile / Tex.PER_ROW) * Tex.INV;
        int[] cs = CORNERS[f];
        for (int i = 0; i < 4; i++) {
            float px = cs[i * 3] == 1 ? x1 : x0;
            float py = cs[i * 3 + 1] == 1 ? y1 : y0;
            float pz = cs[i * 3 + 2] == 1 ? z1 : z0;
            float u, v;
            if (f <= 1) { u = px; v = pz; }
            else if (f <= 3) { u = pz; v = 1 - py; }
            else { u = px; v = 1 - py; }
            u = Math.max(EPS * 16, Math.min(1 - EPS * 16, u));
            v = Math.max(EPS * 16, Math.min(1 - EPS * 16, v));
            n = vtx(a, n, bxx + px, by + py, bz + pz, tu + u * Tex.INV, tv + v * Tex.INV, shade, lt);
        }
        return n;
    }

    /** Caixa girada (para criaturas e itens). yaw gira em torno do eixo Y; light = ceu*16+bloco. */
    public static int box(float[] a, int n, double ox, double oy, double oz, float yaw,
                          float x0, float y0, float z0, float x1, float y1, float z1,
                          int tile, int frontTile, float bright, float light) {
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        for (int f = 0; f < 6; f++) {
            int tl = f == 5 ? frontTile : tile;
            float u0 = (tl % Tex.PER_ROW) * Tex.INV + EPS, v0 = (tl / Tex.PER_ROW) * Tex.INV + EPS;
            float u1 = u0 + 1 * Tex.INV - 2 * EPS, v1 = v0 + 1 * Tex.INV - 2 * EPS;
            int[] cs = CORNERS[f];
            for (int i = 0; i < 4; i++) {
                float lx = cs[i * 3] == 1 ? x1 : x0;
                float ly = cs[i * 3 + 1] == 1 ? y1 : y0;
                float lz = cs[i * 3 + 2] == 1 ? z1 : z0;
                float wx = lx * cy + lz * sy;
                float wz = -lx * sy + lz * cy;
                n = vtx(a, n, (float) (ox + wx), (float) (oy + ly), (float) (oz + wz),
                        UVU[i] == 0 ? u0 : u1, UVV[i] == 0 ? v0 : v1,
                        bright > 1.5f ? bright : SHADE[f] * bright, light);
            }
        }
        return n;
    }

    /** Caixa girada com um bloco do atlas por face (0 cima, 1 baixo, 2 +X, 3 -X, 4 +Z costas, 5 -Z frente). */
    public static int box6(float[] a, int n, double ox, double oy, double oz, float yaw,
                           float x0, float y0, float z0, float x1, float y1, float z1, int[] tiles, float bright, float light) {
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        for (int f = 0; f < 6; f++) {
            int tl = tiles[f];
            float u0 = (tl % Tex.PER_ROW) * Tex.INV + EPS, v0 = (tl / Tex.PER_ROW) * Tex.INV + EPS;
            float u1 = u0 + 1 * Tex.INV - 2 * EPS, v1 = v0 + 1 * Tex.INV - 2 * EPS;
            int[] cs = CORNERS[f];
            for (int i = 0; i < 4; i++) {
                float lx = cs[i * 3] == 1 ? x1 : x0;
                float ly = cs[i * 3 + 1] == 1 ? y1 : y0;
                float lz = cs[i * 3 + 2] == 1 ? z1 : z0;
                float wx = lx * cy + lz * sy;
                float wz = -lx * sy + lz * cy;
                // na frente, u cresce da direita para a esquerda do personagem: espelha para o rosto ficar certo
                float uu = UVU[i] == 0 ? u0 : u1;
                if (f == 5 || f == 4) uu = UVU[i] == 0 ? u1 : u0;
                n = vtx(a, n, (float) (ox + wx), (float) (oy + ly), (float) (oz + wz), uu, UVV[i] == 0 ? v0 : v1,
                        SHADE[f] * bright, light);
            }
        }
        return n;
    }

    /** Quad livre: 4 pontos (x,y,z) em ordem, com a regiao (u0,v0)-(u1,v1) da textura. lt = ceu*16+bloco. */
    public static int quadPts(float[] a, int n, float[] p, float u0, float v0, float u1, float v1, float sh, float lt) {
        n = vtx(a, n, p[0], p[1], p[2], u0, v1, sh, lt);
        n = vtx(a, n, p[3], p[4], p[5], u0, v0, sh, lt);
        n = vtx(a, n, p[6], p[7], p[8], u1, v0, sh, lt);
        n = vtx(a, n, p[9], p[10], p[11], u1, v1, sh, lt);
        return n;
    }

    /** Particula: quadrado virado para a camera, usando um pedaco (1/4) do bloco ou o bloco inteiro. */
    public static int particle(float[] a, int n, double ox, double oy, double oz, float yaw, float s,
                               int tile, float su, float sv, boolean whole, float sh, float lt) {
        float tu = (tile % Tex.PER_ROW) * Tex.INV, tv = (tile / Tex.PER_ROW) * Tex.INV;
        float u0, v0, u1, v1;
        if (whole) { u0 = tu + EPS; v0 = tv + EPS; u1 = tu + 1 * Tex.INV - EPS; v1 = tv + 1 * Tex.INV - EPS; }
        else { u0 = tu + su * Tex.INV + EPS; v0 = tv + sv * Tex.INV + EPS; u1 = u0 + 0.25f * Tex.INV; v1 = v0 + 0.25f * Tex.INV; }
        float rx = (float) Math.cos(yaw) * s / 2, rz = (float) -Math.sin(yaw) * s / 2;
        float x = (float) ox, y = (float) oy, z = (float) oz, h = s / 2;
        n = vtx(a, n, x - rx, y - h, z - rz, u0, v1, sh, lt);
        n = vtx(a, n, x - rx, y + h, z - rz, u0, v0, sh, lt);
        n = vtx(a, n, x + rx, y + h, z + rz, u1, v0, sh, lt);
        n = vtx(a, n, x + rx, y - h, z + rz, u1, v1, sh, lt);
        // o mesmo quadrado ao contrario: visivel de qualquer lado (as faces de tras sao descartadas)
        n = vtx(a, n, x + rx, y - h, z + rz, u1, v1, sh, lt);
        n = vtx(a, n, x + rx, y + h, z + rz, u1, v0, sh, lt);
        n = vtx(a, n, x - rx, y + h, z - rz, u0, v0, sh, lt);
        n = vtx(a, n, x - rx, y - h, z - rz, u0, v1, sh, lt);
        return n;
    }

    /** Quad vertical de dois lados virado para a camera (itens no chao). */
    public static int sprite(float[] a, int n, double ox, double oy, double oz, float yaw, float s, int tile, float light) {
        float u0 = (tile % Tex.PER_ROW) * Tex.INV + EPS, v0 = (tile / Tex.PER_ROW) * Tex.INV + EPS;
        float u1 = u0 + 1 * Tex.INV - 2 * EPS, v1 = v0 + 1 * Tex.INV - 2 * EPS;
        float cx = (float) Math.cos(yaw) * s / 2, cz = (float) -Math.sin(yaw) * s / 2;
        for (int side = 0; side < 2; side++) {
            float dx = side == 0 ? cx : -cx, dz = side == 0 ? cz : -cz;
            float uA = side == 0 ? u0 : u1, uB = side == 0 ? u1 : u0;
            n = vtx(a, n, (float) (ox - dx), (float) oy, (float) (oz - dz), uA, v1, 1f, light);
            n = vtx(a, n, (float) (ox - dx), (float) (oy + s), (float) (oz - dz), uA, v0, 1f, light);
            n = vtx(a, n, (float) (ox + dx), (float) (oy + s), (float) (oz + dz), uB, v0, 1f, light);
            n = vtx(a, n, (float) (ox + dx), (float) oy, (float) (oz + dz), uB, v1, 1f, light);
        }
        return n;
    }
}
