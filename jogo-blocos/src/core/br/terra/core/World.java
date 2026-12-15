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

    public World(long seed, File dir) {
        gen = new WorldGen(seed);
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
        if (y < 0) return Blocks.BEDROCK;
        if (y >= Chunk.H) return Blocks.AIR;
        Chunk c = map.get(Chunk.key(x >> 4, z >> 4));
        if (c == null) return Blocks.AIR;
        return c.get(x & 15, y, z & 15);
    }

    public boolean loaded(int x, int z) { return map.containsKey(Chunk.key(x >> 4, z >> 4)); }

    public boolean solid(int x, int y, int z) { return Blocks.SOLID[get(x, y, z)]; }

    public void set(int x, int y, int z, int id) {
        if (y < 0 || y >= Chunk.H) return;
        Chunk c = chunk(x >> 4, z >> 4);
        if (c == null) return;
        int lx = x & 15, lz = z & 15;
        c.set(lx, y, lz, id);
        c.modified = true;
        c.meshDirty = true;
        if (lx == 0) dirty(c.cx - 1, c.cz);
        if (lx == 15) dirty(c.cx + 1, c.cz);
        if (lz == 0) dirty(c.cx, c.cz - 1);
        if (lz == 15) dirty(c.cx, c.cz + 1);
    }

    private void dirty(int cx, int cz) {
        Chunk n = chunk(cx, cz);
        if (n != null) n.meshDirty = true;
    }

    /** Topo solido (ou agua) de uma coluna carregada; -1 se nao carregada. */
    public int top(int x, int z) {
        Chunk c = chunk(x >> 4, z >> 4);
        if (c == null) return -1;
        for (int y = Math.min(Chunk.H - 1, c.maxY); y >= 0; y--)
            if (c.get(x & 15, y, z & 15) != Blocks.AIR) return y;
        return -1;
    }

    /** Descarrega chunks longe do jogador; devolve os removidos (para liberar a GPU). */
    public ArrayList<Chunk> unloadFar(int pcx, int pcz, int r) {
        ArrayList<Chunk> out = new ArrayList<Chunk>();
        Iterator<Chunk> it = map.values().iterator();
        while (it.hasNext()) {
            Chunk c = it.next();
            if (Math.abs(c.cx - pcx) > r || Math.abs(c.cz - pcz) > r) {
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
            out.writeInt(1);
            out.write(c.b);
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

    private boolean readChunk(Chunk c) {
        if (chunkDir == null) return false;
        File f = file(c);
        if (!f.exists()) return false;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new GZIPInputStream(new FileInputStream(f)));
            in.readInt();
            in.readFully(c.b);
            c.recomputeMaxY();
            c.modified = true; // continua diferente do gerado: precisa ser salvo de novo ao descarregar
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    // ---------------------------------------------------------------- raycast
    public static final class Hit {
        public int x, y, z, nx, ny, nz, block;
        public double dist;
    }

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
            if (b != Blocks.AIR && b != Blocks.WATER && y >= 0) {
                out.x = x; out.y = y; out.z = z;
                out.nx = nx; out.ny = ny; out.nz = nz;
                out.dist = t;
                out.block = b;
                return true;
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
