package br.terra.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Mundo infinito em chunks; salva apenas chunks modificados. */
public final class World {
    public final WorldGen gen;
    private final File chunkDir;
    private final HashMap<Long, Chunk> map = new HashMap<Long, Chunk>();

    public World(long seed, File dir) { this(seed, dir, false); }

    public World(long seed, File dir, boolean parkour) {
        gen = new WorldGen(seed, parkour);
        chunkDir = dir == null ? null : new File(dir, "chunks");
        if (chunkDir != null) chunkDir.mkdirs();
    }

    public Chunk chunk(int cx, int cz) { return map.get(Chunk.key(cx, cz)); }

    public Collection<Chunk> chunks() { return map.values(); }

    public Chunk load(int cx, int cz) {
        Chunk c = chunk(cx, cz);
        if (c != null) return c;
        c = new Chunk(cx, cz);
        if (!readChunk(c)) gen.generate(c);
        map.put(Chunk.key(cx, cz), c);
        return c;
    }

    public int get(int x, int y, int z) {
        // abaixo do mundo e vazio: quem cair num buraco na rocha-mae cai e volta ao inicio
        if (y < 0) return Blocks.AIR;
        if (y >= Chunk.H) return Blocks.AIR;
        Chunk c = map.get(Chunk.key(x >> 4, z >> 4));
        if (c == null) return Blocks.AIR;
        return c.get(x & 15, y, z & 15);
    }

    public boolean loaded(int x, int z) { return map.containsKey(Chunk.key(x >> 4, z >> 4)); }

    public boolean solid(int x, int y, int z) { return Blocks.SOLID[get(x, y, z)]; }

    public int meta(int x, int y, int z) {
        if (y < 0 || y >= Chunk.H) return 0;
        Chunk c = map.get(Chunk.key(x >> 4, z >> 4));
        if (c == null) return 0;
        return c.meta(x & 15, y, z & 15);
    }

    /** Luz guardada no ultimo meshing: ceu (0..15) e bloco (0..15) empacotados (ceu<<4|bloco). */
    public int light(int x, int y, int z) {
        if (y >= Chunk.H) return 0xF0;
        if (y < 0) return 0;
        Chunk c = map.get(Chunk.key(x >> 4, z >> 4));
        if (c == null || !c.lit) return 0xF0;
        return c.light[Chunk.idx(x & 15, y, z & 15)] & 255;
    }

    public void set(int x, int y, int z, int id) { set(x, y, z, id, 0); }

    public void set(int x, int y, int z, int id, int meta) {
        if (y < 0 || y >= Chunk.H) return;
        Chunk c = chunk(x >> 4, z >> 4);
        if (c == null) return;
        int lx = x & 15, lz = z & 15;
        int old = c.get(lx, y, lz), oldMeta = c.meta(lx, y, lz);
        if (undo != null) undo.add(new int[]{x, y, z, old, oldMeta});
        c.set(lx, y, lz, id, meta);
        if (old != id || oldMeta != meta) wake(x, y, z, Blocks.wet(old) || Blocks.wet(id));
        c.modified = true;
        c.meshDirty = true;
        boolean lightChange = Blocks.LIGHT_COST[old] != Blocks.LIGHT_COST[id]
                || Blocks.emit(old, oldMeta) != Blocks.emit(id, meta);
        if (lightChange) {
            // a luz alcanca ate 14 blocos: refaz os vizinhos ao alcance
            for (int dz = -1; dz <= 1; dz++)
                for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dz == 0) continue;
                    int ddx = dx < 0 ? lx + 1 : (dx > 0 ? 16 - lx : 0);
                    int ddz = dz < 0 ? lz + 1 : (dz > 0 ? 16 - lz : 0);
                    if (ddx <= 15 && ddz <= 15) dirty(c.cx + dx, c.cz + dz);
                }
        } else {
            if (lx == 0) dirty(c.cx - 1, c.cz);
            if (lx == 15) dirty(c.cx + 1, c.cz);
            if (lz == 0) dirty(c.cx, c.cz - 1);
            if (lz == 15) dirty(c.cx, c.cz + 1);
        }
    }

    // ---------------------------------------------------------------- 3.9: agua corrente
    private java.util.LinkedHashSet<Long> flowQ = new java.util.LinkedHashSet<Long>();
    /** Distancia maxima que a agua corre no plano a partir da fonte. */
    public static final int FLOW_MAX = 5;
    private static final int[][] SIDE4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private static long pack(int x, int y, int z) { return ((long) x << 38) | ((z & 0x3FFFFFFL) << 12) | y; }

    /** Um bloco mudou: a agua em volta (se houver) recalcula para onde corre. */
    private void wake(int x, int y, int z, boolean any) {
        for (int i = 0; i < 4 && !any; i++) any = Blocks.wet(get(x + SIDE4[i][0], y, z + SIDE4[i][1]));
        if (!any && !Blocks.wet(get(x, y + 1, z))) return;
        flowQ.add(pack(x, y, z));
        if (y > 0) flowQ.add(pack(x, y - 1, z));
        for (int[] s : SIDE4) flowQ.add(pack(x + s[0], y, z + s[1]));
    }

    public int flowPending() { return flowQ.size(); }

    /** Avanca a corrente uma etapa (no maximo max celulas; o resto fica para a proxima). */
    public void flowTick(int max) {
        if (flowQ.isEmpty()) return;
        java.util.LinkedHashSet<Long> now = flowQ;
        flowQ = new java.util.LinkedHashSet<Long>();
        ArrayList<int[]> keep = undo;
        undo = null; // a agua nao entra no "desfazer"
        int n = 0;
        for (Long k : now) {
            if (n++ >= max) { flowQ.add(k); continue; }
            flowAt((int) (k >> 38), (int) (k & 0xFFF), (int) ((k << 26) >> 38));
        }
        undo = keep;
    }

    private static boolean canFill(int b) { return b == Blocks.AIR || b == Blocks.FLOW || b == Blocks.TALL_GRASS || b == Blocks.FIRE; }

    private void flowAt(int x, int y, int z) {
        if (y < 1 || y >= Chunk.H || !loaded(x, z)) return;
        int b = get(x, y, z);
        if (!canFill(b)) return;
        int under = get(x, y - 1, z), best = 99, sources = 0;
        boolean fall = Blocks.wet(get(x, y + 1, z));
        for (int[] s : SIDE4) {
            int nx = x + s[0], nz = z + s[1], nb = get(nx, y, nz);
            if (Blocks.source(nb)) { best = 0; sources++; }
            else if (nb == Blocks.FLOW && !canFill(get(nx, y - 1, nz)) && !Blocks.source(get(nx, y - 1, nz))) {
                // so espalha para os lados quem ja esta apoiado; o resto cai
                int m = meta(nx, y, nz);
                best = Math.min(best, m >= 8 ? 0 : m);
            }
        }
        boolean floor = !canFill(under);
        int id = Blocks.AIR, meta = 0;
        // buraco dentro de um lago volta a ser agua parada
        if (floor && (sources >= 2 || Blocks.source(get(x, y + 1, z)))) id = Blocks.WATER;
        else if (fall) { id = Blocks.FLOW; meta = 8; }
        else if (best < FLOW_MAX) { id = Blocks.FLOW; meta = best + 1; }
        if (id == Blocks.AIR && b != Blocks.FLOW) return;
        if (id != b || meta != meta(x, y, z)) set(x, y, z, id, meta);
        if (id == Blocks.AIR) return;
        // agua corrente apaga a lava encostada
        for (int[] s : SIDE4) if (get(x + s[0], y, z + s[1]) == Blocks.LAVA) set(x + s[0], y, z + s[1], Blocks.COBBLE);
        if (under == Blocks.LAVA) set(x, y - 1, z, Blocks.COBBLE);
    }

    /** Direcao da corrente na celula: out = {x, z}; devolve true se a agua esta caindo. */
    public boolean current(int x, int y, int z, double[] out) {
        out[0] = out[1] = 0;
        if (get(x, y, z) != Blocks.FLOW) return false;
        int me = meta(x, y, z);
        if (me >= 8 && canFill(get(x, y - 1, z))) return true;
        if (me >= 8) me = 0;
        for (int[] s : SIDE4) {
            int nb = get(x + s[0], y, z + s[1]), d = 0;
            if (Blocks.source(nb)) d = -me;
            else if (nb == Blocks.FLOW) {
                int m = meta(x + s[0], y, z + s[1]);
                d = m >= 8 && canFill(get(x + s[0], y - 1, z + s[1])) ? 4 : (m >= 8 ? 0 : m) - me;
            }
            out[0] += s[0] * d;
            out[1] += s[1] * d;
        }
        double l = Math.sqrt(out[0] * out[0] + out[1] * out[1]);
        if (l > 0) { out[0] /= l; out[1] /= l; }
        return false;
    }

    /** 3.7: quando ligado, guarda o que havia antes de cada mudanca (desfazer do Criativo). */
    public ArrayList<int[]> undo;

    public void setMeta(int x, int y, int z, int meta) { set(x, y, z, get(x, y, z), meta); }

    private void dirty(int cx, int cz) {
        Chunk n = chunk(cx, cz);
        if (n != null) n.meshDirty = true;
    }

    /** Topo solido (ou agua) de uma coluna carregada; -1 se nao carregada. */
    /** Bloco num chunk carregado ou salvo em disco; -1 se o chunk ainda nem foi mexido. */
    public int peek(int x, int y, int z) {
        Chunk c = chunk(x >> 4, z >> 4);
        if (c == null) {
            c = new Chunk(x >> 4, z >> 4);
            int was = recovered;
            boolean ok = readChunk(c);
            recovered = was;
            if (!ok) return -1;
        }
        return y < 0 || y >= Chunk.H ? 0 : c.get(x & 15, y, z & 15);
    }

    public int top(int x, int z) {
        Chunk c = chunk(x >> 4, z >> 4);
        if (c == null) return -1;
        for (int y = Math.min(Chunk.H - 1, c.maxY); y >= 0; y--)
            if (c.get(x & 15, y, z & 15) != Blocks.AIR) return y;
        return -1;
    }

    /** Descarrega chunks longe do jogador; devolve os removidos (para liberar a GPU). */
    public ArrayList<Chunk> unloadFar(int pcx, int pcz, int r) {
        return unloadFar(new int[]{pcx}, new int[]{pcz}, 1, r);
    }

    /** Descarrega os chunks longe de todos os centros (um por jogador). */
    public ArrayList<Chunk> unloadFar(int[] pcx, int[] pcz, int n, int r) {
        ArrayList<Chunk> out = new ArrayList<Chunk>();
        Iterator<Chunk> it = map.values().iterator();
        while (it.hasNext()) {
            Chunk c = it.next();
            boolean far = true;
            for (int i = 0; i < n; i++)
                if (Math.abs(c.cx - pcx[i]) <= r && Math.abs(c.cz - pcz[i]) <= r) far = false;
            if (far) {
                if (c.modified) writeChunk(c);
                it.remove();
                out.add(c);
            }
        }
        return out;
    }

    public void saveAll() {
        for (Chunk c : map.values()) if (c.modified) writeChunk(c);
    }

    private File file(Chunk c) { return new File(chunkDir, "c." + c.cx + "." + c.cz + ".bin"); }

    private void writeChunk(Chunk c) {
        if (chunkDir == null) return;
        File f = file(c), tmp = new File(chunkDir, f.getName() + ".tmp");
        DataOutputStream out = null;
        try {
            out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(tmp)));
            out.writeInt(c.hi == null ? 2 : 3);
            out.write(c.b);
            out.write(c.m);
            if (c.hi != null) out.write(c.hi);
            out.close();
            out = null;
            if (!tmp.renameTo(f)) {
                f.delete();
                tmp.renameTo(f);
            }
            c.modified = false;
        } catch (IOException e) {
            // segue sem salvar este chunk; nao derruba o jogo
        } finally {
            if (out != null) try { out.close(); } catch (IOException ignored) { }
        }
    }

    /** 3.7: pastas de copias; se um pedaco do mundo estiver estragado, usa o da copia. */
    public File[] fallback;
    public int recovered;

    private boolean readChunk(Chunk c) {
        if (chunkDir == null) return false;
        File f = file(c);
        if (!f.exists()) return false;
        if (readChunk(c, f)) return true;
        if (fallback != null)
            for (File d : fallback) {
                File o = new File(d, f.getName());
                if (o.exists() && readChunk(c, o)) {
                    recovered++;
                    return true;
                }
            }
        return false;
    }

    private boolean readChunk(Chunk c, File f) {
        DataInputStream in = null;
        try {
            in = new DataInputStream(new GZIPInputStream(new FileInputStream(f)));
            int ver = in.readInt();
            in.readFully(c.b);
            if (ver >= 2) in.readFully(c.m);
            if (ver >= 3) {
                c.hi = new byte[Chunk.N];
                in.readFully(c.hi);
            }
            c.recomputeMaxY();
            c.modified = true; // continua diferente do gerado: precisa ser salvo de novo ao descarregar
            return true;
        } catch (IOException e) {
            // leitura pela metade: limpa para o gerador comecar do zero
            java.util.Arrays.fill(c.b, (byte) 0);
            java.util.Arrays.fill(c.m, (byte) 0);
            c.hi = null;
            c.maxY = 0;
            return false;
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    // ---------------------------------------------------------------- raycast
    public static final class Hit {
        public int x, y, z, nx, ny, nz, block, meta;
        public double dist;
        /** Ponto atingido dentro do bloco (0..1), usado para lajes/portas. */
        public double hx, hy, hz;
    }

    private final float[] rbox = new float[64];
    private final int[] rnorm = new int[3];

    /** Percorre a grade (DDA) ate achar um bloco que nao seja ar nem agua. */
    public boolean raycast(double ox, double oy, double oz, double dx, double dy, double dz, double max, Hit out) {
        int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz);
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double inf = Double.MAX_VALUE;
        double tdx = dx == 0 ? inf : Math.abs(1 / dx), tdy = dy == 0 ? inf : Math.abs(1 / dy), tdz = dz == 0 ? inf : Math.abs(1 / dz);
        double tmx = dx == 0 ? inf : (dx > 0 ? (x + 1 - ox) : (ox - x)) * tdx;
        double tmy = dy == 0 ? inf : (dy > 0 ? (y + 1 - oy) : (oy - y)) * tdy;
        double tmz = dz == 0 ? inf : (dz > 0 ? (z + 1 - oz) : (oz - z)) * tdz;
        int nx = 0, ny = 0, nz = 0;
        double t = 0;
        while (t <= max) {
            int b = get(x, y, z);
            if (b != Blocks.AIR && b != Blocks.WATER && b != Blocks.FLOW && y >= 0) {
                if (Blocks.SHAPE[b] == Blocks.S_CUBE) {
                    out.x = x; out.y = y; out.z = z;
                    out.nx = nx; out.ny = ny; out.nz = nz;
                    out.dist = t;
                    out.block = b;
                    out.meta = meta(x, y, z);
                    out.hx = ox + dx * t - x; out.hy = oy + dy * t - y; out.hz = oz + dz * t - z;
                    return true;
                }
                int mt = meta(x, y, z);
                int n = Shapes.boxes(b, mt, rbox);
                double best = -1;
                for (int i = 0; i < n; i += 6) {
                    double d = Entity.rayBox(ox, oy, oz, dx, dy, dz, max, x + rbox[i], y + rbox[i + 1], z + rbox[i + 2],
                            x + rbox[i + 3], y + rbox[i + 4], z + rbox[i + 5], rnorm);
                    if (d >= 0 && (best < 0 || d < best)) {
                        best = d;
                        out.nx = rnorm[0]; out.ny = rnorm[1]; out.nz = rnorm[2];
                    }
                }
                if (best >= 0) {
                    out.x = x; out.y = y; out.z = z;
                    out.dist = best;
                    out.block = b;
                    out.meta = mt;
                    out.hx = ox + dx * best - x; out.hy = oy + dy * best - y; out.hz = oz + dz * best - z;
                    if (out.nx == 0 && out.ny == 0 && out.nz == 0) { out.nx = nx; out.ny = ny; out.nz = nz; }
                    return true;
                }
            }
            if (tmx < tmy && tmx < tmz) {
                x += sx; t = tmx; tmx += tdx; nx = -sx; ny = 0; nz = 0;
            } else if (tmy < tmz) {
                y += sy; t = tmy; tmy += tdy; nx = 0; ny = -sy; nz = 0;
            } else {
                z += sz; t = tmz; tmz += tdz; nx = 0; ny = 0; nz = -sz;
            }
            if (y < -1 || y > Chunk.H) return false;
        }
        return false;
    }
}
