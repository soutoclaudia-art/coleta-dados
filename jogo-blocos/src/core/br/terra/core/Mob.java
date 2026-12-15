package br.terra.core;

/** Criaturas: Capivara (pacifica) e Sombra (hostil, aparece a noite). */
public final class Mob extends Entity {
    public static final int CAPY = 0, SHADOW = 1;
    public final int type;
    public float aiTimer, fleeTime, attackCd, soundTimer = 3;
    public boolean walking;
    public float walkAnim;

    public Mob(int type, double x, double y, double z) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        if (type == CAPY) {
            w = 0.8f;
            h = 0.85f;
            health = maxHealth = 8;
        } else {
            w = 0.6f;
            h = 1.9f;
            health = maxHealth = 16;
        }
    }
}
