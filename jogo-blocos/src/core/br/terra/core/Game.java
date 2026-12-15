package br.terra.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;

/** Estado e regras de uma partida (Criativo ou Sobrevivencia). */
public final class Game {
    public static final float DAY_LENGTH = 600f; // segundos por ciclo dia+noite
    public static final float EYE = 1.62f;

    public final boolean creative;
    public final World world;
    public final Entity p = new Entity();
    public final Inventory inv = new Inventory();
    public final ArrayList<Mob> mobs = new ArrayList<Mob>();
    private final File dir;
    private final Random rnd = new Random();
    public final long seed;

    public float pitch;
    public boolean flying;
    public int selected;
    public double time = 60; // comeca de manha
    public int food = 20;
    public boolean dead;
    public double spawnX, spawnY, spawnZ;

    // alvo
    public final World.Hit hit = new World.Hit();
    public boolean hasHit;
    public Mob targetMob;
    public float breakProgress;
    private int bx = Integer.MIN_VALUE, by, bz;
    private float actionCd, attackCd;

    // efeitos
    public float hurtFlash, invuln;
    public String message = "";
    public float messageTime;
    public float selectedNameTime = 2f;
    private float foodTimer, regenTimer, starveTimer, spawnTimer, saveTimer;
    private double fallStartY;
    private boolean wasOnGround = true;
    private double kx, kz;

    // sons pendentes (lidos pela interface e enviados ao sintetizador)
    public final int[] sfx = new int[24];
    public int sfxN;
    private double stepDist;
    private float swimTimer;
    private boolean wasInWater;

    public void sfx(int id) {
        if (sfxN < sfx.length) sfx[sfxN++] = id;
    }

    public Game(File dir, boolean creative, boolean fresh) {
        this.dir = dir;
        this.creative = creative;
        if (dir != null) {
            if (fresh) deleteRec(dir);
            dir.mkdirs();
        }
        File f = dir == null ? null : new File(dir, "mundo.dat");
        long s = 0;
        boolean loaded = false;
        if (f != null && f.exists()) {
            try {
                s = readHeaderSeed(f);
                loaded = true;
            } catch (IOException e) {
                loaded = false;
            }
        }
        if (!loaded) s = new Random().nextLong() & 0xFFFFFFFFFFFFL;
        seed = s;
        world = new World(seed, dir);
        if (loaded) {
            try {
                load(f);
            } catch (IOException e) {
                loaded = false;
            }
        }
        if (!loaded) {
            int[] sp = world.gen.findSpawn();
            spawnX = sp[0] + 0.5;
            spawnY = sp[1];
            spawnZ = sp[2] + 0.5;
            p.x = spawnX;
            p.y = spawnY;
            p.z = spawnZ;
            if (creative) {
                int[] start = {Blocks.GRASS, Blocks.DIRT, Blocks.STONE_BRICK, Blocks.PLANKS, Blocks.LOG,
                        Blocks.GLASS, Blocks.BRICK, Blocks.LAMP, Blocks.RED};
                for (int i = 0; i < 9; i++) {
                    inv.id[i] = start[i];
                    inv.count[i] = 64;
                }
            }
        }
        fallStartY = p.y;
    }

    // ---------------------------------------------------------------- consultas
    public int selectedItem() { return inv.id[selected]; }

    public double eyeY() { return p.y + EYE; }

    public double lookX() { return -Math.sin(p.yaw) * Math.cos(pitch); }

    public double lookY() { return Math.sin(pitch); }

    public double lookZ() { return -Math.cos(p.yaw) * Math.cos(pitch); }

    /** 1 = dia pleno, ~0.25 = noite. */
    public float daylight() {
        float t = (float) (time % DAY_LENGTH) / DAY_LENGTH; // 0..1
        // dia: 0.0..0.62, por do sol 0.62..0.68, noite 0.68..0.94, amanhecer 0.94..1
        if (t < 0.62f) return 1f;
        if (t < 0.68f) return 1f - (t - 0.62f) / 0.06f * 0.75f;
        if (t < 0.94f) return 0.25f;
        return 0.25f + (t - 0.94f) / 0.06f * 0.75f;
    }

    public boolean isNight() { return daylight() < 0.5f; }

    public boolean headInWater() {
        return world.get((int) Math.floor(p.x), (int) Math.floor(eyeY()), (int) Math.floor(p.z)) == Blocks.WATER;
    }

    public void say(String m) {
        message = m;
        messageTime = 2.5f;
    }

    public void selectSlot(int s) {
        selected = ((s % 9) + 9) % 9;
        selectedNameTime = 2f;
    }

    // ---------------------------------------------------------------- atualizacao
    public void update(float dt, Controls c) {
        if (dt > 0.1f) dt = 0.1f;
        time += dt;
        if (messageTime > 0) messageTime -= dt;
        if (selectedNameTime > 0) selectedNameTime -= dt;
        if (hurtFlash > 0) hurtFlash -= dt;
        if (invuln > 0) invuln -= dt;
        if (dead) return;

        // olhar
        p.yaw -= c.lookX * 2.6f * dt;
        pitch += c.lookY * 1.9f * dt;
        if (pitch > 1.55f) pitch = 1.55f;
        if (pitch < -1.55f) pitch = -1.55f;
        if (p.yaw > Math.PI * 2) p.yaw -= Math.PI * 2;
        if (p.yaw < 0) p.yaw += Math.PI * 2;

        if (c.toggleFly) {
            c.toggleFly = false;
            if (creative) {
                flying = !flying;
                p.vy = 0;
                say(flying ? "Voo ligado" : "Voo desligado");
            }
        }
        if (!creative) flying = false;

        boolean chunkReady = world.loaded((int) Math.floor(p.x), (int) Math.floor(p.z));
        if (chunkReady) movePlayer(dt, c);

        updateTarget();
        actions(dt, c);
        if (!creative) survival(dt);
        updateMobs(dt);

        saveTimer += dt;
        if (saveTimer > 120) {
            saveTimer = 0;
            save();
        }
    }

    private void movePlayer(float dt, Controls c) {
        double sy = Math.sin(p.yaw), cy = Math.cos(p.yaw);
        double fx = -sy, fz = -cy;   // frente
        double rx = cy, rz = -sy;    // direita
        double mx = fx * c.moveF + rx * c.moveS, mz = fz * c.moveF + rz * c.moveS;
        double len = Math.sqrt(mx * mx + mz * mz);
        if (len > 1) {
            mx /= len;
            mz /= len;
        }
        boolean jump = c.jump || c.jumpPulse > 0;
        if (c.jumpPulse > 0) c.jumpPulse -= dt;

        if (flying) {
            double sp = 10;
            double vyIn = (jump ? 1 : 0) - (c.down ? 1 : 0);
            if (c.flyAlongLook && c.moveF != 0) vyIn += Math.sin(pitch) * c.moveF * 1.2;
            p.vx = mx * sp;
            p.vz = mz * sp;
            p.vy = vyIn * 7;
            p.move(world, p.vx * dt, p.vy * dt, p.vz * dt);
            fallStartY = p.y;
            return;
        }

        double speed = p.inWater ? 2.2 : 4.4;
        p.vx = mx * speed + kx;
        p.vz = mz * speed + kz;
        kx *= Math.max(0, 1 - dt * 6);
        kz *= Math.max(0, 1 - dt * 6);
        if (p.inWater) {
            p.vy -= 6 * dt;
            boolean submerged = world.get((int) Math.floor(p.x), (int) Math.floor(p.y + 1.2), (int) Math.floor(p.z)) == Blocks.WATER;
            if (jump || submerged) p.vy += (jump ? 16 : 10) * dt;
            if (p.vy < -2.5) p.vy = -2.5;
            if (p.vy > 3.5) p.vy = 3.5;
        } else {
            p.vy -= 26 * dt;
            if (p.vy < -40) p.vy = -40;
            if (jump && p.onGround) {
                p.vy = 8.2;
                sfx(Audio.JUMP);
            }
        }
        double oldX = p.x, oldZ = p.z;
        boolean wasGround = p.onGround;
        p.move(world, p.vx * dt, p.vy * dt, p.vz * dt);

        // pulo automatico para degraus de 1 bloco
        if (p.hitH && wasGround && len > 0.1 && !p.inWater) {
            double tx = oldX + mx * 0.35, tz = oldZ + mz * 0.35;
            if (p.boxFree(world, tx, Math.floor(p.y) + 1.01, tz) && !p.boxFree(world, tx, p.y, tz)) p.vy = 8.2;
        }

        // passos e agua
        if (p.onGround && !p.inWater) {
            stepDist += Math.sqrt((p.x - oldX) * (p.x - oldX) + (p.z - oldZ) * (p.z - oldZ));
            if (stepDist > 1.8) {
                stepDist = 0;
                sfx(Audio.stepFor(world.get((int) Math.floor(p.x), (int) Math.floor(p.y - 0.2), (int) Math.floor(p.z))));
            }
        }
        if (p.inWater && !wasInWater && p.vy < -2) sfx(Audio.SPLASH);
        if (p.inWater && len > 0.1) {
            swimTimer += dt;
            if (swimTimer > 1.1f) {
                swimTimer = 0;
                sfx(Audio.SWIM);
            }
        }
        wasInWater = p.inWater;

        // dano de queda
        if (p.inWater) fallStartY = p.y;
        if (!p.onGround && wasOnGround) fallStartY = p.y;
        if (p.y > fallStartY && !p.onGround) fallStartY = p.y;
        if (p.onGround && !wasOnGround) {
            double fall = fallStartY - p.y;
            if (fall > 1.5) sfx(Audio.LAND);
            if (fall > 3.5 && !creative) damage((float) Math.floor(fall - 3));
            fallStartY = p.y;
        }
        wasOnGround = p.onGround;

        if (p.y < -20) {
            damage(100);
            if (creative) teleportSpawn();
        }
    }

    private void updateTarget() {
        double ox = p.x, oy = eyeY(), oz = p.z;
        double dx = lookX(), dy = lookY(), dz = lookZ();
        double reach = creative ? 7 : 5;
        hasHit = world.raycast(ox, oy, oz, dx, dy, dz, reach, hit);
        targetMob = null;
        double best = hasHit ? hit.dist : reach;
        for (int i = 0; i < mobs.size(); i++) {
            Mob m = mobs.get(i);
            double t = m.rayHit(ox, oy, oz, dx, dy, dz, reach);
            if (t >= 0 && t < best) {
                best = t;
                targetMob = m;
            }
        }
        if (targetMob != null) hasHit = false;
    }

    private void actions(float dt, Controls c) {
        if (actionCd > 0) actionCd -= dt;
        if (attackCd > 0) attackCd -= dt;
        int held = selectedItem();

        if (c.primary) {
            if (targetMob != null) {
                if (attackCd <= 0) {
                    attack(targetMob, Items.damage(held));
                    attackCd = 0.45f;
                }
                breakProgress = 0;
            } else if (hasHit) {
                if (hit.x != bx || hit.y != by || hit.z != bz) {
                    bx = hit.x;
                    by = hit.y;
                    bz = hit.z;
                    breakProgress = 0;
                }
                if (creative) {
                    if (actionCd <= 0) {
                        if (Blocks.HARD[hit.block] >= 0 || hit.block == Blocks.BEDROCK) breakBlock(false);
                        actionCd = 0.22f;
                    }
                } else {
                    float t = breakTime(hit.block, held);
                    if (t < 0) breakProgress = 0;
                    else {
                        breakProgress += dt / t;
                        if (breakProgress >= 1) {
                            breakBlock(true);
                            breakProgress = 0;
                            actionCd = 0.15f;
                        }
                    }
                }
            } else breakProgress = 0;
        } else {
            breakProgress = 0;
            bx = Integer.MIN_VALUE;
        }

        while (c.secondaryPresses > 0) {
            c.secondaryPresses--;
            useItem(held);
        }
    }

    public float breakTime(int b, int held) {
        float hard = Blocks.HARD[b];
        if (hard < 0) return -1;
        int tt = Items.toolType(held), tier = Items.toolTier(held);
        float speed = 1;
        if (Blocks.TOOL[b] != Blocks.TOOL_NONE && tt == Blocks.TOOL[b])
            speed = tier == 1 ? 2.5f : (tier == 2 ? 4.5f : 7f);
        float t = hard * 1.5f / speed;
        if (!canHarvest(b, held)) t = hard * 5f;
        return Math.max(0.05f, t);
    }

    public boolean canHarvest(int b, int held) {
        int need = Blocks.MIN_TIER[b];
        if (need <= 0) return need == 0;
        return Items.toolType(held) == Blocks.TOOL_PICK && Items.toolTier(held) >= need;
    }

    private void breakBlock(boolean survival) {
        int b = hit.block;
        if (survival && Blocks.HARD[b] < 0) return;
        if (!creative && b == Blocks.BEDROCK) return;
        world.set(hit.x, hit.y, hit.z, Blocks.AIR);
        sfx(Audio.breakFor(b));
        // agua vizinha (acima ou ao lado) ocupa o buraco
        if (world.get(hit.x, hit.y + 1, hit.z) == Blocks.WATER || world.get(hit.x + 1, hit.y, hit.z) == Blocks.WATER
                || world.get(hit.x - 1, hit.y, hit.z) == Blocks.WATER || world.get(hit.x, hit.y, hit.z + 1) == Blocks.WATER
                || world.get(hit.x, hit.y, hit.z - 1) == Blocks.WATER)
            world.set(hit.x, hit.y, hit.z, Blocks.WATER);
        if (survival && !creative) {
            if (canHarvest(b, selectedItem())) {
                int d = Blocks.drop(b, rnd);
                if (d != 0) {
                    if (inv.add(d, 1) > 0) say("Mochila cheia!");
                }
            } else if (Blocks.MIN_TIER[b] > 0) {
                say(Blocks.MIN_TIER[b] >= 2 ? "Precisa de picareta de pedra" : "Precisa de picareta");
            }
        }
    }

    private void useItem(int held) {
        if (dead) return;
        int food = Items.food(held);
        if (food > 0 && !creative) {
            if (this.food >= 20) {
                say("Você está sem fome");
                return;
            }
            this.food = Math.min(20, this.food + food);
            inv.takeOne(selected);
            sfx(Audio.EAT);
            say("Nham!");
            return;
        }
        if (!Items.placeable(held) || !hasHit) return;
        int x = hit.x + hit.nx, y = hit.y + hit.ny, z = hit.z + hit.nz;
        if (y < 1 || y >= Chunk.H) return;
        int cur = world.get(x, y, z);
        if (cur != Blocks.AIR && cur != Blocks.WATER) return;
        if (p.intersectsBlock(x, y, z)) return;
        for (int i = 0; i < mobs.size(); i++) if (mobs.get(i).intersectsBlock(x, y, z)) return;
        world.set(x, y, z, held);
        sfx(Audio.PLACE);
        if (!creative) inv.takeOne(selected);
    }

    private void attack(Mob m, float dmg) {
        m.health -= dmg;
        m.hurtTime = 0.3f;
        sfx(Audio.HIT);
        double dx = m.x - p.x, dz = m.z - p.z, l = Math.sqrt(dx * dx + dz * dz) + 1e-6;
        m.vx = dx / l * 5;
        m.vz = dz / l * 5;
        m.vy = 4;
        if (m.type == Mob.CAPY) {
            m.fleeTime = 4;
            sfx(Audio.CAPY);
        }
    }

    public void damage(float d) {
        if (creative || dead || invuln > 0 || d <= 0) return;
        p.health -= d;
        sfx(Audio.HURT);
        invuln = 0.5f;
        hurtFlash = 0.35f;
        if (p.health <= 0) {
            p.health = 0;
            dead = true;
        }
    }

    private void survival(float dt) {
        boolean moving = Math.abs(p.vx) + Math.abs(p.vz) > 0.5;
        foodTimer += dt * (moving ? 1.6f : 1f);
        if (foodTimer >= 40) {
            foodTimer = 0;
            if (food > 0) food--;
        }
        if (food >= 16 && p.health < 20) {
            regenTimer += dt;
            if (regenTimer >= 3) {
                regenTimer = 0;
                p.health = Math.min(20, p.health + 1);
                foodTimer += 5;
            }
        } else regenTimer = 0;
        if (food == 0) {
            starveTimer += dt;
            if (starveTimer >= 4) {
                starveTimer = 0;
                if (p.health > 1) damage(1);
            }
        } else starveTimer = 0;
    }

    public void respawn() {
        dead = false;
        p.health = 20;
        food = 20;
        teleportSpawn();
    }

    private void teleportSpawn() {
        p.x = spawnX;
        p.y = spawnY;
        p.z = spawnZ;
        p.vx = p.vy = p.vz = 0;
        kx = kz = 0;
        fallStartY = p.y;
        // garante que o ponto continua livre (o jogador pode ter construido em cima)
        int top = world.top((int) Math.floor(spawnX), (int) Math.floor(spawnZ));
        if (top >= 0 && !p.boxFree(world, p.x, p.y, p.z)) p.y = top + 1;
    }

    // ---------------------------------------------------------------- criaturas
    private void updateMobs(float dt) {
        float day = daylight();
        for (int i = mobs.size() - 1; i >= 0; i--) {
            Mob m = mobs.get(i);
            double dx = p.x - m.x, dz = p.z - m.z, dy = p.y - m.y;
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (!world.loaded((int) Math.floor(m.x), (int) Math.floor(m.z)) || dist > 80
                    || (m.type == Mob.SHADOW && creative)) {
                mobs.remove(i);
                continue;
            }
            if (m.hurtTime > 0) m.hurtTime -= dt;
            if (m.attackCd > 0) m.attackCd -= dt;
            m.soundTimer -= dt;
            if (m.soundTimer <= 0) {
                m.soundTimer = m.type == Mob.CAPY ? 8 + rnd.nextFloat() * 10 : 4 + rnd.nextFloat() * 4;
                if (dist < 16) sfx(m.type == Mob.CAPY ? Audio.CAPY : Audio.SHADOW);
            }
            float speed;
            m.aiTimer -= dt;
            boolean chasing = false;
            if (m.type == Mob.SHADOW && !creative && !dead && dist < 22) {
                chasing = true;
                m.yaw = (float) Math.atan2(-dx, -dz);
                m.walking = dist > 0.9;
                speed = 3.1f;
                if (dist < 1.3 && Math.abs(dy) < 1.7 && m.attackCd <= 0) {
                    damage(3);
                    m.attackCd = 1.1f;
                    kx = dx / (dist + 1e-6) * 6;
                    kz = dz / (dist + 1e-6) * 6;
                    if (p.onGround) p.vy = 5;
                }
            } else if (m.fleeTime > 0) {
                m.fleeTime -= dt;
                m.yaw = (float) Math.atan2(dx, dz);
                m.walking = true;
                speed = 4.2f;
            } else {
                if (m.aiTimer <= 0) {
                    m.aiTimer = 2 + rnd.nextFloat() * 4;
                    m.walking = rnd.nextFloat() < 0.55f;
                    m.yaw = rnd.nextFloat() * (float) Math.PI * 2;
                }
                speed = m.type == Mob.CAPY ? 1.3f : 1.6f;
            }
            if (m.type == Mob.SHADOW && day > 0.7f) {
                m.health -= dt * 3; // a luz do dia desfaz as sombras
                m.hurtTime = 0.1f;
            }
            double wx = m.walking ? -Math.sin(m.yaw) * speed : 0, wz = m.walking ? -Math.cos(m.yaw) * speed : 0;
            // knockback decai para a caminhada
            m.vx += (wx - m.vx) * Math.min(1, dt * 8);
            m.vz += (wz - m.vz) * Math.min(1, dt * 8);
            if (m.inWater) {
                m.vy += 12 * dt;
                if (m.vy > 2.5) m.vy = 2.5;
            } else m.vy -= 26 * dt;
            boolean wasGround = m.onGround;
            m.move(world, m.vx * dt, m.vy * dt, m.vz * dt);
            if (m.hitH && (wasGround || m.inWater)) m.vy = 8;
            if (m.walking) m.walkAnim += dt * speed * 3;
            if (!chasing && m.hitH && rnd.nextFloat() < 0.02f) m.yaw += Math.PI / 2;

            if (m.health <= 0) {
                if (m.type == Mob.CAPY && !creative) {
                    int n = 1 + rnd.nextInt(2);
                    if (inv.add(Items.MEAT_RAW, n) > 0) say("Mochila cheia!");
                    else say("+" + n + " Carne crua");
                }
                if (m.type == Mob.SHADOW && !creative && day <= 0.7f && rnd.nextFloat() < 0.5f) inv.add(Items.COAL, 1);
                mobs.remove(i);
            }
        }

        spawnTimer += dt;
        if (spawnTimer < 2.5f) return;
        spawnTimer = 0;
        int capy = 0, shadow = 0;
        for (int i = 0; i < mobs.size(); i++) {
            if (mobs.get(i).type == Mob.CAPY) capy++;
            else shadow++;
        }
        if (capy < 5 && day > 0.6f) trySpawn(Mob.CAPY);
        if (!creative && shadow < 5 && day < 0.4f) trySpawn(Mob.SHADOW);
    }

    private void trySpawn(int type) {
        double a = rnd.nextDouble() * Math.PI * 2;
        double d = type == Mob.CAPY ? 12 + rnd.nextDouble() * 16 : 14 + rnd.nextDouble() * 12;
        int x = (int) Math.floor(p.x + Math.cos(a) * d), z = (int) Math.floor(p.z + Math.sin(a) * d);
        int top = world.top(x, z);
        if (top < 0) return;
        int b = world.get(x, top, z);
        if (type == Mob.CAPY && b != Blocks.GRASS) return;
        if (!Blocks.SOLID[b] || b == Blocks.LEAVES) return;
        Mob m = new Mob(type, x + 0.5, top + 1, z + 0.5);
        if (!m.boxFree(world, m.x, m.y, m.z)) return;
        m.yaw = rnd.nextFloat() * 6.28f;
        mobs.add(m);
    }

    // ---------------------------------------------------------------- salvar / carregar
    private static long readHeaderSeed(File f) throws IOException {
        DataInputStream in = new DataInputStream(new FileInputStream(f));
        try {
            in.readInt();
            return in.readLong();
        } finally {
            in.close();
        }
    }

    public void save() {
        world.saveAll();
        if (dir == null) return;
        File f = new File(dir, "mundo.dat"), tmp = new File(dir, "mundo.dat.tmp");
        try {
            DataOutputStream out = new DataOutputStream(new FileOutputStream(tmp));
            try {
                out.writeInt(2);
                out.writeLong(seed);
                out.writeBoolean(creative);
                out.writeDouble(time);
                out.writeDouble(p.x);
                out.writeDouble(p.y);
                out.writeDouble(p.z);
                out.writeFloat(p.yaw);
                out.writeFloat(pitch);
                out.writeFloat(p.health);
                out.writeInt(food);
                out.writeBoolean(flying);
                out.writeDouble(spawnX);
                out.writeDouble(spawnY);
                out.writeDouble(spawnZ);
                out.writeInt(selected);
                for (int i = 0; i < Inventory.SIZE; i++) {
                    out.writeShort(inv.id[i]);
                    out.writeShort(inv.count[i]);
                }
            } finally {
                out.close();
            }
            if (!tmp.renameTo(f)) {
                f.delete();
                tmp.renameTo(f);
            }
        } catch (IOException e) {
            say("Erro ao salvar");
        }
    }

    private void load(File f) throws IOException {
        DataInputStream in = new DataInputStream(new FileInputStream(f));
        try {
            in.readInt();
            in.readLong();
            in.readBoolean();
            time = in.readDouble();
            p.x = in.readDouble();
            p.y = in.readDouble();
            p.z = in.readDouble();
            p.yaw = in.readFloat();
            pitch = in.readFloat();
            p.health = in.readFloat();
            food = in.readInt();
            flying = in.readBoolean();
            spawnX = in.readDouble();
            spawnY = in.readDouble();
            spawnZ = in.readDouble();
            selected = in.readInt();
            for (int i = 0; i < Inventory.SIZE; i++) {
                inv.id[i] = in.readShort();
                inv.count[i] = in.readShort();
            }
        } finally {
            in.close();
        }
        if (p.health <= 0) {
            p.health = 20;
            p.x = spawnX;
            p.y = spawnY;
            p.z = spawnZ;
        }
    }

    public static boolean exists(File dir) { return new File(dir, "mundo.dat").exists(); }

    private static void deleteRec(File f) {
        File[] list = f.listFiles();
        if (list != null) for (File c : list) deleteRec(c);
        f.delete();
    }
}
