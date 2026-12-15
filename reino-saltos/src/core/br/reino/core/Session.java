package br.reino.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/** Progresso que passa de uma fase para outra e fica salvo no aparelho. */
public final class Session {
    public static final int LEVELS = 8;
    public int lives = 5, coins, score;
    public final int[] who = {Art.HERO, Art.PRINCESS};
    public final int[] power = new int[2];
    public int players = 1;
    /** Fases liberadas (1 = so a primeira). */
    public int unlocked = 1;
    public final boolean[] beaten = new boolean[LEVELS];
    public final int[] stars = new int[LEVELS];
    public int mapNode;
    public boolean finished;
    public boolean autoRun;

    public int totalStars() {
        int n = 0;
        for (int s : stars) n += Integer.bitCount(s);
        return n;
    }

    public void addCoins(int n) {
        coins += n;
        while (coins >= 100) {
            coins -= 100;
            lives = Math.min(99, lives + 1);
        }
    }

    public void save(File f) {
        try {
            File tmp = new File(f.getPath() + ".tmp");
            DataOutputStream o = new DataOutputStream(new FileOutputStream(tmp));
            o.writeInt(2);
            o.writeInt(lives);
            o.writeInt(coins);
            o.writeInt(score);
            o.writeInt(who[0]);
            o.writeInt(who[1]);
            o.writeInt(power[0]);
            o.writeInt(power[1]);
            o.writeInt(unlocked);
            for (int i = 0; i < LEVELS; i++) {
                o.writeBoolean(beaten[i]);
                o.writeInt(stars[i]);
            }
            o.writeInt(mapNode);
            o.writeBoolean(finished);
            o.writeBoolean(autoRun);
            o.close();
            if (!tmp.renameTo(f)) {
                f.delete();
                tmp.renameTo(f);
            }
        } catch (Exception ignored) {
        }
    }

    public static Session load(File f) {
        if (!f.exists()) return null;
        try {
            DataInputStream in = new DataInputStream(new FileInputStream(f));
            Session s = new Session();
            int ver = in.readInt();
            s.lives = in.readInt();
            s.coins = in.readInt();
            s.score = in.readInt();
            s.who[0] = in.readInt();
            s.who[1] = in.readInt();
            s.power[0] = in.readInt();
            s.power[1] = in.readInt();
            s.unlocked = in.readInt();
            for (int i = 0; i < LEVELS; i++) {
                s.beaten[i] = in.readBoolean();
                s.stars[i] = in.readInt();
            }
            s.mapNode = in.readInt();
            s.finished = in.readBoolean();
            if (ver >= 2) s.autoRun = in.readBoolean();
            in.close();
            if (s.lives <= 0) s.lives = 5;
            return s;
        } catch (Exception e) {
            return null;
        }
    }
}
