package br.terra.core;

/** Item solto no chao. */
public final class Drop extends Entity {
    public final int item;
    public int count, wear;
    public float age, pickupDelay, spin;
    /** 4.3: quem jogou (nao puxa de volta nos primeiros segundos) e para quem vai direto; -1 = ninguem. */
    public int from = -1, to = -1;

    public Drop(int item, int count, int wear, double x, double y, double z) {
        this.item = item;
        this.count = count;
        this.wear = wear;
        this.x = x;
        this.y = y;
        this.z = z;
        w = 0.25f;
        h = 0.25f;
        stepHeight = 0;
        spin = (float) (Math.random() * 6.28);
    }
}
