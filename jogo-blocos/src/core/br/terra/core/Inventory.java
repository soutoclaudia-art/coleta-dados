package br.terra.core;

/** 0..8 = barra rapida, 9..44 = mochila, 45..48 = armadura (capacete, peitoral, calcas, botas), 49 = mao esquerda. */
public final class Inventory {
    public static final int MAIN = 45, ARMOR0 = 45, OFFHAND = 49, SIZE = 50;
    /** Formato antigo (ate a 3.5.4): 36 espacos + 4 de armadura. */
    private static final int OLD_SIZE = 40, OLD_ARMOR0 = 36;
    public final int[] id;
    public final int[] count;
    /** Desgaste acumulado (ferramentas, arco, enxada). */
    public final int[] dmg;
    private final int main;

    public Inventory() { this(SIZE, MAIN); }

    /** Inventario generico (bau usa 27 espacos sem armadura). */
    public Inventory(int size, int mainSlots) {
        id = new int[size];
        count = new int[size];
        dmg = new int[size];
        main = mainSlots;
    }

    public int size() { return id.length; }

    /** Adiciona itens; devolve quantos nao couberam. */
    public int add(int item, int n) { return add(item, n, 0); }

    public int add(int item, int n, int wear) {
        int max = Items.maxStack(item);
        if (max > 1)
            for (int i = 0; i < main && n > 0; i++) {
                if (id[i] == item && count[i] < max) {
                    int k = Math.min(n, max - count[i]);
                    count[i] += k;
                    n -= k;
                }
            }
        for (int i = 0; i < main && n > 0; i++) {
            if (id[i] == 0) {
                int k = Math.min(n, max);
                id[i] = item;
                count[i] = k;
                dmg[i] = wear;
                n -= k;
            }
        }
        return n;
    }

    public int total(int item) {
        int t = 0;
        for (int i = 0; i < main; i++) if (id[i] == item) t += count[i];
        return t;
    }

    public boolean remove(int item, int n) {
        if (total(item) < n) return false;
        for (int i = main - 1; i >= 0 && n > 0; i--) {
            if (id[i] == item) {
                int k = Math.min(n, count[i]);
                count[i] -= k;
                n -= k;
                if (count[i] == 0) clearSlot(i);
            }
        }
        return true;
    }

    public void clearSlot(int i) {
        id[i] = 0;
        count[i] = 0;
        dmg[i] = 0;
    }

    public void takeOne(int slot) {
        if (id[slot] == 0) return;
        count[slot]--;
        if (count[slot] <= 0) clearSlot(slot);
    }

    public void swap(int a, int b) {
        int ti = id[a], tc = count[a], td = dmg[a];
        id[a] = id[b];
        count[a] = count[b];
        dmg[a] = dmg[b];
        id[b] = ti;
        count[b] = tc;
        dmg[b] = td;
    }

    /** Junta pilhas iguais quando possivel; senao troca. */
    public void moveOrSwap(int from, int to) {
        if (from == to) return;
        if (id[from] != 0 && id[from] == id[to] && Items.maxStack(id[to]) > 1) {
            int max = Items.maxStack(id[to]);
            int k = Math.min(count[from], max - count[to]);
            if (k > 0) {
                count[to] += k;
                count[from] -= k;
                if (count[from] == 0) clearSlot(from);
                return;
            }
        }
        swap(from, to);
    }

    /** dmg guarda o desgaste (bits 0..11) e o nivel de encantamento (bits 12..13). */
    public static final int WEAR_MASK = 0xFFF;
    public int wearOf(int slot) { return dmg[slot] & WEAR_MASK; }
    public int ench(int slot) { return slot < 0 || slot >= dmg.length ? 0 : (dmg[slot] >> 12) & 3; }
    public void setEnch(int slot, int lvl) { dmg[slot] = (dmg[slot] & WEAR_MASK) | ((lvl & 3) << 12); }
    public static int enchOf(int raw) { return (raw >> 12) & 3; }
    /** 3.6: tipo do encantamento (bits 14..15): 0 principal, 1 especial, 2 duravel. */
    public int enchType(int slot) { return slot < 0 || slot >= dmg.length ? 0 : (dmg[slot] >> 14) & 3; }
    /** Nivel do encantamento se for desse tipo; senao 0. */
    public int ench(int slot, int type) { return enchType(slot) == type ? ench(slot) : 0; }
    public void setEnch(int slot, int lvl, int type) {
        dmg[slot] = (dmg[slot] & WEAR_MASK) | ((lvl & 3) << 12) | ((type & 3) << 14);
    }

    /** 3.6: junta pilhas iguais e ordena a mochila (9..44); a barra rapida nao muda. */
    public void sort() {
        for (int i = 9; i < main; i++) {
            if (id[i] == 0) continue;
            int max = Items.maxStack(id[i]);
            for (int j = i + 1; j < main && count[i] < max; j++) {
                if (id[j] != id[i] || dmg[j] != dmg[i]) continue;
                int k = Math.min(max - count[i], count[j]);
                count[i] += k;
                count[j] -= k;
                if (count[j] <= 0) clearSlot(j);
            }
        }
        for (int i = 9; i < main; i++) {
            int best = i;
            for (int j = i + 1; j < main; j++) if (before(j, best)) best = j;
            if (best != i) swap(i, best);
        }
    }

    private boolean before(int a, int b) {
        int ra = Items.sortRank(id[a]), rb = Items.sortRank(id[b]);
        if (ra != rb) return ra < rb;
        if (id[a] != id[b]) return id[a] < id[b];
        return count[a] > count[b];
    }

    public void setWear(int slot, int w) { dmg[slot] = (dmg[slot] & ~WEAR_MASK) | Math.max(0, Math.min(WEAR_MASK, w)); }

    /** Gasta durabilidade; devolve true se o item quebrou. */
    public boolean wear(int slot, int amount) {
        int max = Items.maxDurability(id[slot]);
        if (max <= 0) return false;
        setWear(slot, wearOf(slot) + amount);
        if (wearOf(slot) >= max) {
            clearSlot(slot);
            return true;
        }
        return false;
    }

    public int armorPoints() {
        if (id.length < SIZE) return 0;
        int t = 0;
        for (int i = ARMOR0; i < ARMOR0 + 4; i++) if (id[i] != 0) t += Items.armorPoints(id[i]) + ench(i, 0);
        return t;
    }

    public void copyFrom(Inventory o) {
        System.arraycopy(o.id, 0, id, 0, id.length);
        System.arraycopy(o.count, 0, count, 0, id.length);
        System.arraycopy(o.dmg, 0, dmg, 0, id.length);
    }

    public void clear() {
        for (int i = 0; i < id.length; i++) clearSlot(i);
    }

    public void write(java.io.DataOutputStream out) throws java.io.IOException {
        out.writeShort(id.length);
        for (int i = 0; i < id.length; i++) {
            out.writeShort(id[i]);
            out.writeShort(count[i]);
            out.writeShort(dmg[i]);
        }
    }

    public void read(java.io.DataInputStream in) throws java.io.IOException {
        int n = in.readShort();
        // mochila salva no formato antigo: a armadura (36..39) vai para o lugar novo (45..48)
        boolean old = n == OLD_SIZE && id.length == SIZE;
        for (int i = 0; i < id.length; i++) clearSlot(i);
        for (int i = 0; i < n; i++) {
            int a = in.readShort(), b = in.readShort(), d = in.readShort() & 0xFFFF;
            int j = old && i >= OLD_ARMOR0 ? i - OLD_ARMOR0 + ARMOR0 : i;
            if (j < id.length && Items.valid(a) && b > 0) {
                id[j] = a;
                count[j] = b;
                dmg[j] = d;
            }
        }
    }
}
