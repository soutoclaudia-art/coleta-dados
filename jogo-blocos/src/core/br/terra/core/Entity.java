package br.terra.core;

/** Corpo com caixa de colisao alinhada aos eixos. Posicao = centro dos pes. */
public class Entity {
    /** 4.0: expressao (1 acenar, 2 comemorar, 3 dancar) e tempo restante. */
    public int emote;
    public float emoteT;

    public double x, y, z, vx, vy, vz;
    public float w = 0.6f, h = 1.8f;
    public float stepHeight = 0.6f;
    public float yaw;
    public boolean onGround, inWater, hitH, onLadder, inLava;
    /** Jogador correndo / agachado (tambem usados no desenho do boneco). */
    public boolean sprinting, sneaking;
    /** Lentidao (flecha de gelo). */
    public float slowTime;
    /** 3.5: tempo parado dentro do portal e espera depois de atravessar. */
    public float portalTime, portalCd;
    /** Veneno da aranha da caverna: tira meio coracao por segundo. */
    public float poison, poisonTick;
    /** 2.9: efeitos de pocao (segundos restantes). */
    public float nightVision, jumpBoost, speedBoost;
    /** 3.6: forca, respirar na agua e resistencia ao fogo (segundos restantes). */
    public float strength, waterBreath, fireResist;
    /** 3.6: segundos de ar embaixo d'agua e contador do afogamento. */
    public float air = 15, drownTick;
    /** 3.6: planando com a asa-delta. */
    /** 3.7 dupla: segundos que faltam caido (0 = de pe) e progresso de quem esta levantando. */
    public float downT, reviveT;
    /** 3.8 nado: mergulhando por vontade propria (fica embaixo ate subir), saida da agua e corpo deitado (0..1). */
    public boolean diving;
    public float exitT, swimK, swimPitch;
    /** 4.5: direcao do trilho no quadro anterior (montanha-russa). */
    double turn;
    /** 3.9: sentado na cadeira deste bloco. */
    public boolean seated;
    public int seatX, seatY, seatZ;
    /** Abertura suave da visao ao correr/planar e pedido de vibracao (ms). */
    public float fovK;
    public int rumble;
    public boolean gliding;
    /** 4.1: recarga do cajado e da trompa; tempo sem dano de queda depois do cajado. */
    public float staffCd, hornCd, windT, amuletCd;
    /** 4.4: recarga do cajado de brasa e efeito da pena do ceu. */
    public float rodCd, featherT;
    /** 3.6: onde o jogador morreu (marca no minimapa). */
    public boolean deathMark;
    public double deathX, deathZ;
    /** Pontos de experiencia (so jogadores). */
    public int xp;
    /** Pescaria (so jogadores): boia na agua, espera e fisgada. */
    public boolean fishing;
    public float fishWait, fishBite, fishAng;
    public double bobX, bobY, bobZ;
    public float health = 20, maxHealth = 20, hurtTime;

    private static final double E = 1e-7;
    private final float[] bx = new float[64];
    // caixas solidas na regiao varrida (reaproveitado entre chamadas)
    private double[] boxes = new double[6 * 64];
    private int boxN;

    private void collect(World wd, double x0, double y0, double z0, double x1, double y1, double z1) {
        boxN = 0;
        int ax = (int) Math.floor(x0) - 1, bxx = (int) Math.floor(x1) + 1;
        int ay = (int) Math.floor(y0) - 1, by = (int) Math.floor(y1) + 1;
        int az = (int) Math.floor(z0) - 1, bz = (int) Math.floor(z1) + 1;
        for (int yy = ay; yy <= by; yy++)
            for (int zz = az; zz <= bz; zz++)
                for (int xx = ax; xx <= bxx; xx++) {
                    int b = wd.get(xx, yy, zz);
                    if (!Blocks.SOLID[b]) continue;
                    int n = Shapes.collision(b, wd.meta(xx, yy, zz), bx);
                    for (int i = 0; i < n; i += 6) {
                        double mx0 = xx + bx[i], my0 = yy + bx[i + 1], mz0 = zz + bx[i + 2];
                        double mx1 = xx + bx[i + 3], my1 = yy + bx[i + 4], mz1 = zz + bx[i + 5];
                        if (mx1 <= x0 || mx0 >= x1 || my1 <= y0 || my0 >= y1 || mz1 <= z0 || mz0 >= z1) continue;
                        if (boxN + 6 > boxes.length) {
                            double[] nb = new double[boxes.length * 2];
                            System.arraycopy(boxes, 0, nb, 0, boxN);
                            boxes = nb;
                        }
                        boxes[boxN++] = mx0; boxes[boxN++] = my0; boxes[boxN++] = mz0;
                        boxes[boxN++] = mx1; boxes[boxN++] = my1; boxes[boxN++] = mz1;
                    }
                }
    }

    public boolean collides(World wd, double x0, double y0, double z0, double x1, double y1, double z1) {
        collect(wd, x0 + E, y0 + E, z0 + E, x1 - E, y1 - E, z1 - E);
        return boxN > 0;
    }

    public boolean boxFree(World wd, double px, double py, double pz) {
        double hw = w / 2;
        return !collides(wd, px - hw, py, pz - hw, px + hw, py + h, pz + hw);
    }

    /** Corta o deslocamento d no eixo (0 x, 1 y, 2 z) contra as caixas coletadas. */
    private double clip(int axis, double d, double[] mn, double[] mx) {
        int a1 = (axis + 1) % 3, a2 = (axis + 2) % 3;
        for (int i = 0; i < boxN; i += 6) {
            double b0a1 = boxes[i + a1], b1a1 = boxes[i + 3 + a1];
            double b0a2 = boxes[i + a2], b1a2 = boxes[i + 3 + a2];
            if (b1a1 <= mn[a1] + E || b0a1 >= mx[a1] - E) continue;
            if (b1a2 <= mn[a2] + E || b0a2 >= mx[a2] - E) continue;
            double b0 = boxes[i + axis], b1 = boxes[i + 3 + axis];
            if (d > 0 && b0 >= mx[axis] - E) {
                double max = b0 - mx[axis];
                if (max < d) d = max;
            } else if (d < 0 && b1 <= mn[axis] + E) {
                double max = b1 - mn[axis];
                if (max > d) d = max;
            }
        }
        return d;
    }

    private final double[] mn = new double[3], mx = new double[3];

    private void bounds() {
        double hw = w / 2;
        mn[0] = x - hw; mn[1] = y; mn[2] = z - hw;
        mx[0] = x + hw; mx[1] = y + h; mx[2] = z + hw;
    }

    /** Move com colisao; devolve true se bateu na horizontal. */
    private boolean slide(World wd, double dx, double dy, double dz) {
        bounds();
        collect(wd, Math.min(mn[0], mn[0] + dx), Math.min(mn[1], mn[1] + dy), Math.min(mn[2], mn[2] + dz),
                Math.max(mx[0], mx[0] + dx), Math.max(mx[1], mx[1] + dy), Math.max(mx[2], mx[2] + dz));
        double cy = clip(1, dy, mn, mx);
        y += cy;
        bounds();
        double cx = clip(0, dx, mn, mx);
        x += cx;
        bounds();
        double cz = clip(2, dz, mn, mx);
        z += cz;
        if (cy != dy) {
            if (dy < 0) onGround = true;
            vy = 0;
        }
        boolean hx = cx != dx, hz = cz != dz;
        if (hx) vx = 0;
        if (hz) vz = 0;
        return hx || hz;
    }

    public void move(World wd, double dx, double dy, double dz) {
        double m = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
        int steps = Math.max(1, (int) Math.ceil(m / 0.35));
        boolean wasGround = onGround;
        onGround = false;
        hitH = false;
        for (int i = 0; i < steps; i++) {
            double sx = dx / steps, sy = dy / steps, sz = dz / steps;
            double ox = x, oy = y, oz = z;
            double ovx = vx, ovz = vz;
            boolean hit = slide(wd, sx, sy, sz);
            if (hit && stepHeight > 0 && (wasGround || onGround) && sy <= 0) {
                // tenta subir degrau (lajes, escadas)
                double hx = x, hy = y, hz = z;
                boolean hg = onGround;
                x = ox; y = oy; z = oz;
                vx = ovx; vz = ovz;
                onGround = false;
                slide(wd, 0, stepHeight, 0);
                boolean hit2 = slide(wd, sx, 0, sz);
                double down = -(y - oy) - 0.01;
                slide(wd, 0, down, 0);
                double moved2 = (x - ox) * (x - ox) + (z - oz) * (z - oz);
                double moved1 = (hx - ox) * (hx - ox) + (hz - oz) * (hz - oz);
                boolean better = moved2 > moved1 + 1e-6 || (!hit2 && y > oy + 1e-6 && moved2 >= moved1 - 1e-9);
                if (better && y - oy <= stepHeight + 1e-6) {
                    onGround = true;
                    hit = hit2;
                } else {
                    x = hx; y = hy; z = hz;
                    onGround = hg;
                }
                vy = 0;
            }
            if (hit) hitH = true;
        }
        int bxx = (int) Math.floor(x), bz = (int) Math.floor(z);
        int lb = wd.get(bxx, (int) Math.floor(y + 0.3), bz);
        inLava = lb == Blocks.LAVA;
        // na lava o corpo se move como na agua (devagar, "nadando")
        inWater = Blocks.wet(lb) || inLava;
        onLadder = wd.get(bxx, (int) Math.floor(y + 0.1), bz) == Blocks.LADDER
                || wd.get(bxx, (int) Math.floor(y + 1.0), bz) == Blocks.LADDER;
    }

    public boolean intersectsBlock(int bxx, int by, int bz) {
        double hw = w / 2;
        return x + hw > bxx && x - hw < bxx + 1 && y + h > by && y < by + 1 && z + hw > bz && z - hw < bz + 1;
    }

    /** Distancia do raio ate a caixa (ou -1 se nao acerta). */
    public double rayHit(double ox, double oy, double oz, double dx, double dy, double dz, double max) {
        double hw = w / 2;
        return rayBox(ox, oy, oz, dx, dy, dz, max, x - hw, y, z - hw, x + hw, y + h, z + hw, null);
    }

    /** Raio x caixa. Se normal != null, preenche a normal da face atingida. */
    public static double rayBox(double ox, double oy, double oz, double dx, double dy, double dz, double max,
                                double x0, double y0, double z0, double x1, double y1, double z1, int[] normal) {
        double[] mn = {x0, y0, z0}, mx = {x1, y1, z1};
        double[] o = {ox, oy, oz}, d = {dx, dy, dz};
        double t0 = 0, t1 = max;
        int axis = -1;
        boolean neg = false;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-9) {
                if (o[i] < mn[i] || o[i] > mx[i]) return -1;
            } else {
                double a = (mn[i] - o[i]) / d[i], b = (mx[i] - o[i]) / d[i];
                boolean n = true;
                if (a > b) { double t = a; a = b; b = t; n = false; }
                if (a > t0) { t0 = a; axis = i; neg = n; }
                t1 = Math.min(t1, b);
                if (t0 > t1) return -1;
            }
        }
        if (normal != null) {
            normal[0] = normal[1] = normal[2] = 0;
            if (axis >= 0) normal[axis] = neg ? -1 : 1;
        }
        return t0;
    }
}
