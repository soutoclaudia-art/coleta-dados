package br.terra.core;

/** Flecha disparada pelo arco. */
public final class Arrow {
    public double x, y, z, vx, vy, vz;
    public boolean stuck;
    public float age;
    public float yaw, pitch;
    /** Flecha de criatura: acerta jogadores, nao criaturas. */
    public boolean hostile;
    /** Dano extra (arco encantado). */
    public float bonus;
    /** Flecha de gelo: deixa o jogador lento. */
    public boolean frost;

    public Arrow(double x, double y, double z, double vx, double vy, double vz) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }
}
