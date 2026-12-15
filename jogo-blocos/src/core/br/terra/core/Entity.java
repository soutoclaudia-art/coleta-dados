package br.terra.core;

/** Corpo com caixa de colisao alinhada aos eixos. Posicao = centro dos pes. */
public class Entity {
    public double x, y, z, vx, vy, vz;
    public float w = 0.6f, h = 1.8f;
    public float yaw;
    public boolean onGround, inWater, hitH;
    public float health = 20, maxHealth = 20, hurtTime;

    private static final double E = 1e-7;

    public boolean collides(World wd, double x0, double y0, double z0, double x1, double y1, double z1) {
        int ax = (int) Math.floor(x0 + E), bx = (int) Math.floor(x1 - E);
        int ay = (int) Math.floor(y0 + E), by = (int) Math.floor(y1 - E);
        int az = (int) Math.floor(z0 + E), bz = (int) Math.floor(z1 - E);
        for (int yy = ay; yy <= by; yy++)
            for (int zz = az; zz <= bz; zz++)
                for (int xx = ax; xx <= bx; xx++)
                    if (wd.solid(xx, yy, zz)) return true;
        return false;
    }

    public boolean boxFree(World wd, double px, double py, double pz) {
        double hw = w / 2;
        return !collides(wd, px - hw, py, pz - hw, px + hw, py + h, pz + hw);
    }

    public void move(World wd, double dx, double dy, double dz) {
        double m = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        int steps = Math.max(1, (int) Math.ceil(m / 0.35));
        onGround = false;
        hitH = false;
        for (int i = 0; i < steps; i++) {
            moveY(wd, dy / steps);
            moveX(wd, dx / steps);
            moveZ(wd, dz / steps);
        }
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
        inWater = wd.get(bx, (int) Math.floor(y + 0.3), bz) == Blocks.WATER;
    }

    private void moveX(World wd, double d) {
        if (d == 0) return;
        double hw = w / 2;
        x += d;
        if (collides(wd, x - hw, y, z - hw, x + hw, y + h, z + hw)) {
            if (d > 0) x = Math.floor(x + hw) - hw;
            else x = Math.floor(x - hw) + 1 + hw;
            vx = 0;
            hitH = true;
        }
    }

    private void moveZ(World wd, double d) {
        if (d == 0) return;
        double hw = w / 2;
        z += d;
        if (collides(wd, x - hw, y, z - hw, x + hw, y + h, z + hw)) {
            if (d > 0) z = Math.floor(z + hw) - hw;
            else z = Math.floor(z - hw) + 1 + hw;
            vz = 0;
            hitH = true;
        }
    }

    private void moveY(World wd, double d) {
        if (d == 0) return;
        double hw = w / 2;
        y += d;
        if (collides(wd, x - hw, y, z - hw, x + hw, y + h, z + hw)) {
            if (d > 0) y = Math.floor(y + h) - h;
            else {
                y = Math.floor(y) + 1;
                onGround = true;
            }
            vy = 0;
        }
    }

    public boolean intersectsBlock(int bx, int by, int bz) {
        double hw = w / 2;
        return x + hw > bx && x - hw < bx + 1 && y + h > by && y < by + 1 && z + hw > bz && z - hw < bz + 1;
    }

    /** Distancia do raio ate a caixa (ou -1 se nao acerta). */
    public double rayHit(double ox, double oy, double oz, double dx, double dy, double dz, double max) {
        double hw = w / 2;
        double[] mn = {x - hw, y, z - hw}, mx = {x + hw, y + h, z + hw};
        double[] o = {ox, oy, oz}, d = {dx, dy, dz};
        double t0 = 0, t1 = max;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                if (o[i] < mn[i] || o[i] > mx[i]) return -1;
            } else {
                double a = (mn[i] - o[i]) / d[i], b = (mx[i] - o[i]) / d[i];
                if (a > b) { double t = a; a = b; b = t; }
                t0 = Math.max(t0, a);
                t1 = Math.min(t1, b);
                if (t0 > t1) return -1;
            }
        }
        return t0;
    }
}
