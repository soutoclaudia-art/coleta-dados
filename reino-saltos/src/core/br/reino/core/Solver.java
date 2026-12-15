package br.reino.core;

import java.util.HashSet;
import java.util.PriorityQueue;

/**
 * Prova que a fase pode ser vencida: busca uma sequencia de comandos que leva o jogador ate a
 * chegada usando a fisica real do jogo (sem inimigos). Usado nos testes.
 */
public final class Solver {
    private static final int HOLD = 6;
    private static final int[][] ACTIONS = {
        {1, 1}, {1, 0}, {0, 1}, {0, 0}, {-1, 1}, {-1, 0}
    };

    private static final class Node implements Comparable<Node> {
        float x, y, vx, vy, t, coyote;
        boolean ground;
        int ride, power, depth;
        float score;
        Node parent;
        int action;

        public int compareTo(Node o) { return Float.compare(score, o.score); }
    }

    public static final class Result {
        public boolean ok;
        public int expanded, frames;
        public float bestX, bestY;
        public int[] actions;
        public String trail = "";
    }

    public static Result solve(int levelIndex, int power, int maxNodes) {
        Level lv = Levels.make(levelIndex);
        Session ses = new Session();
        ses.power[0] = power;
        World w = new World(lv, ses, false);
        w.solverMode = true;
        w.enemies.clear();
        World.Player p = w.pl[0];
        Input in = new Input();
        p.in = in;
        boolean vertical = lv.h * Level.TS > 240;
        boolean boss = lv.arenaX >= 0;
        float gx = boss ? lv.arenaX * Level.TS + 48 : w.goalX * Level.TS + 30;
        float gy = boss ? 13 * Level.TS : (w.goalY + 1) * Level.TS;
        PriorityQueue<Node> open = new PriorityQueue<Node>();
        HashSet<Long> seen = new HashSet<Long>();
        Node start = new Node();
        start.x = p.x;
        start.y = p.y;
        start.ride = -1;
        start.power = power;
        open.add(start);
        Result r = new Result();
        r.bestX = p.x;
        r.bestY = p.y;
        boolean plats = !w.plats.isEmpty();
        while (!open.isEmpty() && r.expanded < maxNodes) {
            Node n = open.poll();
            r.expanded++;
            for (int a = 0; a < ACTIONS.length; a++) {
                // restaura
                p.x = n.x; p.y = n.y; p.vx = n.vx; p.vy = n.vy; p.ground = n.ground; p.coyote = n.coyote;
                p.dead = false; p.power = n.power; p.setSize(); p.jumpBuf = 0; p.transform = 0; p.invuln = 0; p.bubble = 0;
                w.t = n.t - World.DT;
                for (World.Platform pf : w.plats) pf.update(w.t);
                w.t = n.t;
                p.ride = n.ride >= 0 ? w.plats.get(n.ride) : null;
                w.state = World.PLAY;
                w.timeLeft = 300;
                w.camX = Math.max(0, p.x - 200);
                in.right = ACTIONS[a][0] > 0;
                in.left = ACTIONS[a][0] < 0;
                in.jump = ACTIONS[a][1] > 0;
                in.jumpP = in.jump;
                in.run = true;
                boolean dead = false, won = false;
                for (int f = 0; f < HOLD; f++) {
                    w.update(World.DT);
                    if (p.dead) { dead = true; break; }
                    if (w.state == World.CLEAR) { won = true; break; }
                    if (boss && p.x >= gx) { won = true; break; }
                }
                if (dead) continue;
                Node c = new Node();
                c.x = p.x; c.y = p.y; c.vx = p.vx; c.vy = p.vy; c.ground = p.ground; c.coyote = p.coyote;
                c.t = w.t; c.power = p.power; c.depth = n.depth + 1;
                c.ride = p.ride == null ? -1 : w.plats.indexOf(p.ride);
                c.parent = n;
                c.action = a;
                if (won) {
                    r.ok = true;
                    r.frames = c.depth * HOLD;
                    int[] acts = new int[c.depth];
                    Node k = c;
                    for (int i = c.depth - 1; i >= 0; i--) { acts[i] = k.action; k = k.parent; }
                    r.actions = acts;
                    return r;
                }
                int phase = plats ? ((int) (w.t * 0.85 / (Math.PI * 2) * 12)) % 12 : 0;
                long key = ((long) (int) Math.floor(c.x / 3) & 0xFFFF) | (((long) (int) Math.floor(c.y / 3) & 0xFFFF) << 16)
                        | (((long) (Math.round(c.vx / 25) + 16) & 0x3F) << 32) | (((long) (Math.round(c.vy / 45) + 16) & 0x3F) << 38)
                        | ((c.ground ? 1L : 0L) << 44) | ((long) phase << 45);
                if (!seen.add(key)) continue;
                float dx = Math.max(0, gx - c.x), dy = Math.abs(gy - c.y);
                c.score = vertical ? Math.abs(gy - c.y) * 1.5f + (c.y < gy + 40 ? Math.abs(gx - c.x) : 0) + c.depth * 1.2f : dx + dy * 0.3f + c.depth * 1.5f;
                if (c.x > r.bestX) {
                    r.bestX = c.x;
                    StringBuilder sb = new StringBuilder();
                    for (Node k = c; k != null; k = k.parent) sb.insert(0, String.format("(%.0f,%.1f%s) ", k.x / 16, k.y / 16, k.ground ? "g" : ""));
                    r.trail = sb.toString();
                }
                if (c.y < r.bestY) r.bestY = c.y;
                open.add(c);
            }
        }
        return r;
    }
}
