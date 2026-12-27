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
    /** 3.6: 0 flecha, 1 bola de neve, 2 ovo. */
    public int kind;
    /** 4.0: kind 3 lanca (item e desgaste para devolver), 4 fogo de artificio (cor e tempo ate estourar). */
    public int item, wear, color;
    public float fuse;
    /** Jogador que atirou (-1 = criatura) e forca extra do empurrao (arco com Impacto). */
    public int owner = -1;
    public float push;

    public Arrow(double x, double y, double z, double vx, double vy, double vz) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
    }
}
