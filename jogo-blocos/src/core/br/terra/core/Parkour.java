package br.terra.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

/** Percurso de saltos deterministico (modo Parkour). */
public final class Parkour {
    public static final int JUMPS = 120, EVERY = 10;
    public static final int START_Y = 40;
    /** Blocos por chunk: x, y, z, id. */
    private final HashMap<Long, ArrayList<int[]>> byChunk = new HashMap<Long, ArrayList<int[]>>();
    /** Centros dos checkpoints (indice 0 = largada) e da chegada. */
    public final ArrayList<int[]> checkpoints = new ArrayList<int[]>();
    public int[] goal;
    public int minY = START_Y;

    public Parkour(long seed) {
        Random r = new Random(seed);
        int[] colors = {Blocks.RED, Blocks.BLUE, Blocks.YELLOW, Blocks.GREEN, Blocks.WHITE};
        // largada 5x5
        platform(0, START_Y, 0, 2, Blocks.STONE_BRICK, Blocks.CHECKPOINT);
        checkpoints.add(new int[]{0, START_Y, 0});
        int x = 0, y = START_Y, z = 2; // borda da plataforma
        int dir = 0; // 0 = +Z, 1 = +X (o percurso nunca volta sobre si)
        int sinceTurn = 0;
        for (int i = 1; i <= JUMPS; i++) {
            int seg = (i - 1) / EVERY;
            int color = colors[seg % colors.length];
            boolean platformJump = i % EVERY == 0 || i == JUMPS;
            int dy, dist;
            int kind = r.nextInt(10);
            if (y > 54) kind = 8;
            if (y < 32) kind = 0;
            if (kind < 3) { dy = 1; dist = 2; }
            else if (kind < 7) { dy = 0; dist = 2 + r.nextInt(2); }
            else { dy = -1; dist = 2 + r.nextInt(2); }
            if (platformJump) dist += 1; // plataforma 3x3: centro fica 1 alem
            int lat = r.nextInt(5) == 0 ? (r.nextBoolean() ? 1 : -1) : 0;
            if (lat != 0 && dist > 2) dist = 2 + (platformJump ? 1 : 0);
            if (++sinceTurn >= 7 + r.nextInt(4)) {
                dir = 1 - dir;
                sinceTurn = 0;
                lat = 0;
            }
            int fx = dir == 1 ? 1 : 0, fz = dir == 0 ? 1 : 0;
            int lx = dir == 0 ? 1 : 0, lz = dir == 1 ? 1 : 0;
            x += fx * dist + lx * lat;
            z += fz * dist + lz * lat;
            y += dy;
            if (y < minY) minY = y;
            if (i == JUMPS) {
                platform(x, y, z, 1, Blocks.GOAL, Blocks.GOAL);
                goal = new int[]{x, y, z};
            } else if (platformJump) {
                platform(x, y, z, 1, color, Blocks.CHECKPOINT);
                checkpoints.add(new int[]{x, y, z});
                // segue da borda da plataforma
                x += fx;
                z += fz;
            } else put(x, y, z, color);
        }
    }

    private void platform(int cx, int y, int cz, int r, int id, int center) {
        for (int dz = -r; dz <= r; dz++)
            for (int dx = -r; dx <= r; dx++) put(cx + dx, y, cz + dz, dx == 0 && dz == 0 ? center : id);
    }

    private void put(int x, int y, int z, int id) {
        long k = Chunk.key(x >> 4, z >> 4);
        ArrayList<int[]> l = byChunk.get(k);
        if (l == null) {
            l = new ArrayList<int[]>();
            byChunk.put(k, l);
        }
        l.add(new int[]{x, y, z, id});
    }

    public void generate(Chunk c) {
        ArrayList<int[]> l = byChunk.get(Chunk.key(c.cx, c.cz));
        if (l != null)
            for (int i = 0; i < l.size(); i++) {
                int[] b = l.get(i);
                c.set(b[0] & 15, b[1], b[2] & 15, b[3]);
            }
        c.recomputeMaxY();
    }

    /** Indice do checkpoint cujo centro esta em (x,y,z), ou -1. */
    public int checkpointAt(int x, int y, int z) {
        for (int i = 0; i < checkpoints.size(); i++) {
            int[] c = checkpoints.get(i);
            if (c[0] == x && c[1] == y && c[2] == z) return i;
        }
        return -1;
    }
}
