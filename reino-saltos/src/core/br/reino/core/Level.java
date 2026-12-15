package br.reino.core;

/** Mapa de blocos de uma fase (16x16 pixels por bloco). */
public final class Level {
    public static final int TS = 16;
    public final int w, h, theme, index;
    public final String name;
    public final char[] t;
    public final float[] bump;
    public final byte[] multi;
    public int arenaX = -1;
    public int music;

    public Level(int index, String name, int theme, int w, int h, char[] tiles) {
        this.index = index;
        this.name = name;
        this.theme = theme;
        this.w = w;
        this.h = h;
        this.t = tiles;
        bump = new float[w * h];
        multi = new byte[w * h];
    }

    public char at(int x, int y) {
        if (x < 0 || x >= w) return 'S';
        if (y < 0 || y >= h) return '.';
        return t[y * w + x];
    }

    public void set(int x, int y, char c) {
        if (x < 0 || x >= w || y < 0 || y >= h) return;
        t[y * w + x] = c;
    }

    public static boolean solid(char c) {
        switch (c) {
            case '#': case 'S': case 'B': case '?': case 'M': case 'F': case 'L': case 'N': case 'u':
            case 'I': case 'C': case 'J': case '^':
                return true;
        }
        return false;
    }

    public static boolean semi(char c) { return c == '=' || c == 'c'; }

    public static boolean block(char c) { return c == '?' || c == 'M' || c == 'F' || c == 'L' || c == 'N'; }

    public boolean solidAt(int x, int y) { return solid(at(x, y)); }

    public Level copy() {
        Level l = new Level(index, name, theme, w, h, t.clone());
        l.arenaX = arenaX;
        l.music = music;
        return l;
    }
}
