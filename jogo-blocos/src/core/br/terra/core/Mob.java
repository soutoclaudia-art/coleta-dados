package br.terra.core;

/** Criatura do mundo. */
public final class Mob extends Entity {
    public static final int CAPY = 0, SHADOW = 1, ARCHER = 2, BOOMER = 3, CHICKEN = 4;
    public final int type;
    public float aiTimer, fleeTime, attackCd, soundTimer = 3;
    public boolean walking;
    public float walkAnim;
    /** Filhote (cresce com o tempo) e tempo de "apaixonado" depois de comer trigo. */
    public boolean baby;
    public float growTime, loveTime, breedCd;
    /** Estourao: tempo do pavio aceso (explode ao chegar em FUSE). */
    public float fuse;
    public static final float FUSE = 1.5f;
    /** Galinha: tempo ate botar o proximo ovo. */
    public float eggTimer = 120;

    public Mob(int type, double x, double y, double z) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        switch (type) {
            case CAPY:
                w = 0.8f; h = 0.85f; health = maxHealth = 8;
                break;
            case CHICKEN:
                w = 0.45f; h = 0.7f; health = maxHealth = 4;
                break;
            case BOOMER:
                w = 0.6f; h = 1.6f; health = maxHealth = 14;
                break;
            default:
                w = 0.6f; h = 1.9f; health = maxHealth = type == ARCHER ? 14 : 16;
        }
    }

    public boolean hostile() { return type == SHADOW || type == ARCHER || type == BOOMER; }

    public boolean animal() { return type == CAPY || type == CHICKEN; }

    public void makeBaby() {
        baby = true;
        growTime = 180;
        w *= 0.6f;
        h *= 0.55f;
        health = maxHealth * 0.5f;
    }

    public void growUp() {
        baby = false;
        Mob ref = new Mob(type, 0, 0, 0);
        w = ref.w;
        h = ref.h;
    }
}
