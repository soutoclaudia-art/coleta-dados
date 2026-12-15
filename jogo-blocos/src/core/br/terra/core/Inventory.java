package br.terra.core;

/** 36 espacos: 0..8 = barra rapida, 9..35 = mochila. */
public final class Inventory {
    public static final int SIZE = 36;
    public final int[] id = new int[SIZE];
    public final int[] count = new int[SIZE];

    /** Adiciona itens; devolve quantos nao couberam. */
    public int add(int item, int n) {
        int max = Items.maxStack(item);
        for (int i = 0; i < SIZE && n > 0; i++) {
            if (id[i] == item && count[i] < max) {
                int k = Math.min(n, max - count[i]);
                count[i] += k;
                n -= k;
            }
        }
        for (int i = 0; i < SIZE && n > 0; i++) {
            if (id[i] == 0) {
                int k = Math.min(n, max);
                id[i] = item;
                count[i] = k;
                n -= k;
            }
        }
        return n;
    }

    public int total(int item) {
        int t = 0;
        for (int i = 0; i < SIZE; i++) if (id[i] == item) t += count[i];
        return t;
    }

    public boolean remove(int item, int n) {
        if (total(item) < n) return false;
        for (int i = SIZE - 1; i >= 0 && n > 0; i--) {
            if (id[i] == item) {
                int k = Math.min(n, count[i]);
                count[i] -= k;
                n -= k;
                if (count[i] == 0) id[i] = 0;
            }
        }
        return true;
    }

    public void takeOne(int slot) {
        if (id[slot] == 0) return;
        count[slot]--;
        if (count[slot] <= 0) {
            count[slot] = 0;
            id[slot] = 0;
        }
    }

    public void swap(int a, int b) {
        int ti = id[a], tc = count[a];
        id[a] = id[b];
        count[a] = count[b];
        id[b] = ti;
        count[b] = tc;
    }

    /** Junta pilhas iguais quando possivel; senao troca. */
    public void moveOrSwap(int from, int to) {
        if (from == to) return;
        if (id[from] != 0 && id[from] == id[to]) {
            int max = Items.maxStack(id[to]);
            int k = Math.min(count[from], max - count[to]);
            if (k > 0) {
                count[to] += k;
                count[from] -= k;
                if (count[from] == 0) id[from] = 0;
                return;
            }
        }
        swap(from, to);
    }

    public void clear() {
        for (int i = 0; i < SIZE; i++) {
            id[i] = 0;
            count[i] = 0;
        }
    }
}
