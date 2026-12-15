package br.reino.core;

import java.util.ArrayList;

/** Uma fase em andamento: fisica, jogadores, inimigos, itens e camera. */
public final class World {
    public static final int TS = Level.TS;
    public static final float DT = 1f / 60f;

    // fisica (pixels por segundo)
    public static final float WALK = 92, RUN = 156, SPRINT = 200, ACC = 380, ACC_AIR = 270, FRICTION = 520, SKID = 1000;
    /** Tempo correndo no maximo para encher o medidor de arrancada. */
    public static final float PMETER_TIME = 0.9f;
    public static final float JUMP = 292, JUMP_BONUS = 0.13f, G_HOLD = 660, G_FALL = 1500, MAX_FALL = 340, GLIDE_FALL = 48;

    public interface Events {
        void sfx(int id);
    }

    public static final int PLAY = 0, CLEAR = 1, ALLDEAD = 2, WON = 3;

    public final Level lv;
    public final Session ses;
    public Events ev;
    public final Player[] pl = new Player[2];
    public final ArrayList<Enemy> enemies = new ArrayList<Enemy>();
    public final ArrayList<Item> items = new ArrayList<Item>();
    public final ArrayList<Spark> sparks = new ArrayList<Spark>();
    public final ArrayList<Particle> parts = new ArrayList<Particle>();
    public final ArrayList<Platform> plats = new ArrayList<Platform>();
    public float camX, camY, viewW = 426.6667f, viewH = 240;
    public float timeLeft = 300, t;
    public int state = PLAY;
    public float stateT;
    public int stars; // estrelas pegas nesta tentativa (bits)
    public int checkX = -1, checkY = -1;
    public boolean checkReached;
    public int goalX = -1, goalY = -1;
    public float startX, startY;
    public boolean bossActive, bossDefeated;
    public Enemy boss;
    public float clearBonusT;
    public int clearBonus;
    /** Modo de teste do caminho: sem inimigos, blocos nao mudam. */
    public boolean solverMode;
    public float shake;
    /** Deslocamento da camera ao olhar para cima/baixo. */
    public float look, lead;

    public World(Level level, Session ses, boolean fromCheckpoint) {
        this.lv = level;
        this.ses = ses;
        parse();
        if (fromCheckpoint && checkX >= 0) {
            startX = checkX * TS + 8;
            startY = (checkY + 1) * TS;
            checkReached = true;
        }
        for (int i = 0; i < ses.players; i++) {
            Player p = new Player();
            p.idx = i;
            p.who = ses.who[i];
            p.power = ses.power[i];
            p.x = startX - i * 14;
            p.y = startY;
            p.setSize();
            pl[i] = p;
        }
        snapCamera();
    }

    private void parse() {
        for (int y = 0; y < lv.h; y++)
            for (int x = 0; x < lv.w; x++) {
                char c = lv.at(x, y);
                float ex = x * TS + 8, ey = (y + 1) * TS;
                switch (c) {
                    case 'P': startX = ex; startY = ey; lv.set(x, y, '.'); break;
                    case 'K': checkX = x; checkY = y; break;
                    case 'G': goalX = x; goalY = y; lv.set(x, y, '.'); break;
                    case '|': lv.arenaX = x; lv.set(x, y, '.'); break;
                    case 'a': spawn(Enemy.ACORN, ex, ey); lv.set(x, y, '.'); break;
                    case 's': spawn(Enemy.SNAIL, ex, ey); lv.set(x, y, '.'); break;
                    case 'b': spawn(Enemy.BEE, ex, ey); lv.set(x, y, '.'); break;
                    case 'e': spawn(Enemy.SPIKY, ex, ey); lv.set(x, y, '.'); break;
                    case 'm': spawn(Enemy.BAT, ex, ey - 16 + 16); lv.set(x, y, '.'); break;
                    case 'R': boss = spawn(Enemy.BOSS, ex, ey); lv.set(x, y, '.'); break;
                    case 'h': case 'v': {
                        Platform p = new Platform();
                        p.kind = c == 'h' ? 0 : 1;
                        p.x0 = p.x = x * TS;
                        p.y0 = p.y = y * TS;
                        plats.add(p);
                        lv.set(x, y, '.');
                        break;
                    }
                }
            }
    }

    private Enemy spawn(int type, float x, float y) {
        Enemy e = new Enemy();
        e.type = type;
        e.x = e.baseX = x;
        e.y = e.baseY = y;
        e.setSize();
        if (type == Enemy.BOSS) e.hp = 12;
        enemies.add(e);
        return e;
    }

    private void sfx(int id) {
        if (ev != null && !solverMode) ev.sfx(id);
    }

    public int alivePlayers() {
        int n = 0;
        for (Player p : pl) if (p != null && !p.dead) n++;
        return n;
    }

    // ================================================================== atualizacao
    public void update(float dt) {
        t += dt;
        stateT += dt;
        if (shake > 0) shake -= dt;
        if (state == PLAY) {
            timeLeft -= dt;
            if (timeLeft <= 0) {
                timeLeft = 0;
                for (Player p : pl) if (p != null && !p.dead) kill(p);
            }
        }
        for (Platform p : plats) p.update(t);
        for (Player p : pl) if (p != null) updatePlayer(p, dt);
        updateCamera(dt);
        clampPlayers();
        for (int i = 0; i < enemies.size(); i++) updateEnemy(enemies.get(i), dt);
        for (int i = enemies.size() - 1; i >= 0; i--) if (enemies.get(i).remove) enemies.remove(i);
        for (int i = items.size() - 1; i >= 0; i--) {
            Item it = items.get(i);
            updateItem(it, dt);
            if (it.remove) items.remove(i);
        }
        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            updateSpark(s, dt);
            if (s.remove) sparks.remove(i);
        }
        for (int i = parts.size() - 1; i >= 0; i--) {
            Particle p = parts.get(i);
            p.life -= dt;
            p.vy += p.grav * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.life <= 0) parts.remove(i);
        }
        if (!solverMode) for (int i = 0; i < lv.bump.length; i++) if (lv.bump[i] > 0) lv.bump[i] = Math.max(0, lv.bump[i] - dt);

        // estados da fase
        if (state == PLAY) {
            boolean anyPresent = false, allDeadLong = true;
            for (Player p : pl) {
                if (p == null) continue;
                anyPresent = true;
                if (!p.dead || (p.deadT < 3.2f) || canRespawn(p)) allDeadLong = false;
            }
            if (anyPresent && allDeadLong) {
                state = ALLDEAD;
                stateT = 0;
            }
        } else if (state == CLEAR) {
            if (clearBonus > 0 && stateT > 1.2f) {
                // contagem do tempo restante em pontos
                int step = Math.min(clearBonus, 50);
                clearBonus -= step;
                ses.score += step;
                clearBonusT += dt;
            }
        }
    }

    private boolean canRespawn(Player p) {
        if (ses.lives <= 0) return false;
        for (Player o : pl) if (o != null && o != p && !o.dead && state == PLAY) return true;
        return false;
    }

    // ------------------------------------------------------------------ jogador
    private void updatePlayer(Player p, float dt) {
        p.animT += dt;
        if (p.dead) {
            p.deadT += dt;
            if (p.deadT > 0.45f) {
                p.vy += 900 * dt;
                p.y += p.vy * dt;
            }
            if (p.deadT > 2.4f && canRespawn(p)) respawnNear(p);
            return;
        }
        if (p.bubble > 0) {
            // volta flutuando ate o parceiro
            p.bubble -= dt;
            Player o = other(p);
            if (o != null && !o.dead) {
                float tx = o.x, ty = o.y - 40;
                p.x += (tx - p.x) * Math.min(1, dt * 2.5f);
                p.y += (ty - p.y) * Math.min(1, dt * 2.5f);
            }
            if (p.bubble <= 0 || (p.in != null && p.in.jumpP)) {
                p.bubble = 0;
                p.vy = -150;
                p.invuln = 1.5f;
                sfx(Audio.POP);
                puff(p.x, p.y - p.h / 2);
                if (p.in != null) p.in.jumpP = false;
            }
            return;
        }
        if (p.transform > 0) {
            p.transform -= dt;
            return;
        }
        Input in = p.in != null ? p.in : NO_INPUT;
        boolean auto = state != PLAY;
        int dir = auto ? 1 : (in.right ? 1 : 0) - (in.left ? 1 : 0);
        boolean run = auto ? false : (in.run || ses.autoRun);
        if (state == CLEAR && p.x > goalX * TS + 120) dir = 0;
        boolean ice = p.ground && lv.at((int) Math.floor(p.x / TS), (int) Math.floor((p.y + 1) / TS)) == 'I';
        // agachar (no chao, segurando baixo); levanta so se couber
        if (!auto && in.down && p.ground && !p.crouch) setCrouch(p, true);
        else if (p.crouch && (auto || !in.down)) setCrouch(p, false);
        if (p.crouch && p.ground) dir = 0;
        // medidor de arrancada: correndo no maximo, no chao
        if (p.ground) {
            boolean full = p.pmeter >= 1;
            if (!auto && in.run && dir != 0 && Math.abs(p.vx) >= RUN - 3 && !p.crouch) p.pmeter = Math.min(1, p.pmeter + dt / PMETER_TIME);
            else p.pmeter = Math.max(0, p.pmeter - dt * 1.6f);
            if (!full && p.pmeter >= 1) sfx(Audio.PMETER);
        }
        boolean sprint = p.pmeter >= 1 && run && (p.ground || p.sprintJump);
        float max = sprint ? SPRINT : (run ? RUN : WALK);
        float acc = p.ground ? (ice ? 150 : ACC) : ACC_AIR;
        p.skid = false;
        if (dir != 0) {
            if (p.vx * dir < 0) {
                float d = p.ground ? (ice ? 260 : SKID) : 520;
                p.vx += dir * d * dt;
                if (p.ground && Math.abs(p.vx) > 40) {
                    p.skid = true;
                    p.pmeter = 0;
                    if (((int) (p.animT * 20)) % 3 == 0) dust(p.x, p.y);
                }
            } else if (Math.abs(p.vx) < max) {
                p.vx += dir * acc * dt;
                if (Math.abs(p.vx) > max) p.vx = dir * max;
            } else if (p.ground && Math.abs(p.vx) > max + 0.5f) {
                // acima do limite (ex.: acabou a arrancada): desacelera ate o limite, sem passar
                p.vx -= Math.signum(p.vx) * Math.min(300 * dt, Math.abs(p.vx) - max);
            }
            p.left = dir < 0;
        } else {
            float f = p.ground ? (ice ? 70 : (p.crouch ? FRICTION * 0.6f : FRICTION)) : 90;
            if (Math.abs(p.vx) <= f * dt) p.vx = 0;
            else p.vx -= Math.signum(p.vx) * f * dt;
        }
        // pulo com tolerancia (beirada e aperto antecipado); giro no outro botao
        if (!auto && in.jumpP) {
            p.jumpBuf = 0.12f;
            p.spinBuf = false;
            in.jumpP = false;
        }
        if (!auto && in.spinP) {
            in.spinP = false;
            if (p.carry == null) {
                p.jumpBuf = 0.12f;
                p.spinBuf = true;
            }
        }
        if (p.ground) p.coyote = 0.09f;
        else p.coyote -= dt;
        if (p.jumpBuf > 0 && p.coyote > 0) {
            float v = JUMP + JUMP_BONUS * Math.abs(p.vx);
            if (sprint) v += 14;
            if (p.spinBuf) v *= 0.93f;
            p.vy = -v;
            p.ground = false;
            p.ride = null;
            p.coyote = 0;
            p.jumpBuf = 0;
            p.spinning = p.spinBuf;
            p.sprintJump = sprint && !p.spinBuf;
            sfx(p.spinning ? Audio.SPIN : (p.power > 0 ? Audio.JUMP_BIG : Audio.JUMP));
        }
        p.jumpBuf -= dt;
        if (p.jumpBuf <= 0) p.spinBuf = false;
        boolean hold = !auto && (in.jump || in.spin);
        float g = (p.vy < 0 && hold) ? G_HOLD : G_FALL;
        p.vy += g * dt;
        p.gliding = false;
        if (p.power == 3 && !p.ground && p.vy > GLIDE_FALL && hold && !p.spinning) {
            p.vy = GLIDE_FALL;
            p.gliding = true;
        }
        if (p.vy > MAX_FALL) p.vy = MAX_FALL;
        // concha carregada: solta o botao de correr para arremessar
        if (p.carry != null && (p.carry.remove || p.carry.dead || p.carry.type != Enemy.SHELL || p.carry.state != 3)) p.carry = null;
        if (p.carry != null && (auto || !in.run)) throwCarry(p, in);
        // faisca
        if (!auto && in.runP) {
            in.runP = false;
            if (p.power == 2 && p.fireCd <= 0 && p.carry == null) {
                int mine = 0;
                for (Spark s : sparks) if (s.owner == p.idx) mine++;
                if (mine < 2) {
                    Spark s = new Spark();
                    s.owner = p.idx;
                    s.x = p.x + (p.left ? -8 : 8);
                    s.y = p.y - p.h + 12;
                    s.vx = p.left ? -220 : 220;
                    s.vy = 40;
                    s.w = 8;
                    s.h = 8;
                    sparks.add(s);
                    p.fireCd = 0.18f;
                    p.throwT = 0.15f;
                    sfx(Audio.FIRE);
                }
            }
        }
        p.fireCd -= dt;
        p.throwT -= dt;
        p.kickT -= dt;

        float prevY = p.y;
        p.prevY = prevY;
        boolean wasGround = p.ground;
        moveBody(p, dt, true);
        if (p.hitCeil >= 0) {
            bumpFromBelow(p);
        }
        // pulo giratorio grande quebra tijolos embaixo
        if (p.ground && p.spinning) {
            boolean broke = false;
            if (p.power > 0 && !solverMode) {
                int fy = (int) Math.floor((p.y + 1) / TS);
                int l = (int) Math.floor((p.x - p.w / 2 + 1) / TS), r = (int) Math.floor((p.x + p.w / 2 - 1) / TS);
                for (int x = l; x <= r; x++)
                    if (lv.at(x, fy) == 'B') {
                        bumpTile(x, fy, true, p);
                        broke = true;
                    }
            }
            if (broke) {
                p.ground = false;
                p.vy = 80;
            } else p.spinning = false;
        }
        if (p.ground) p.sprintJump = false;
        // mola
        if (p.ground) {
            int fx = (int) Math.floor(p.x / TS), fy = (int) Math.floor((p.y + 1) / TS);
            char under = lv.at(fx, fy);
            if (under != 'J') {
                // tenta as bordas do corpo
                char l = lv.at((int) Math.floor((p.x - p.w / 2 + 1) / TS), fy), r = lv.at((int) Math.floor((p.x + p.w / 2 - 1) / TS), fy);
                if (l == 'J') { under = 'J'; fx = (int) Math.floor((p.x - p.w / 2 + 1) / TS); }
                else if (r == 'J') { under = 'J'; fx = (int) Math.floor((p.x + p.w / 2 - 1) / TS); }
            }
            if (under == 'J') {
                p.vy = hold ? -470 : -360;
                p.ground = false;
                lv.bump[fy * lv.w + fx] = 0.2f;
                sfx(Audio.SPRING);
            } else if (!wasGround && p.vy >= 0) {
                p.combo = 0;
            }
            // espinhos
            if (touchesSpikes(p)) hurt(p, true);
        } else if (p.hitWall && touchesSpikes(p)) {
            hurt(p, true);
        }
        if (p.ground) p.combo = 0;
        // lava, poco
        if (overlapsTile(p, '~', 6)) {
            kill(p);
            return;
        }
        if (p.y - p.h > lv.h * TS + 16) {
            kill(p);
            return;
        }
        // moedas, estrelas, bandeira, chegada
        collectTiles(p);
        if (state == PLAY && goalX >= 0 && p.x >= goalX * TS + 26 && p.y > (goalY - 9) * TS && p.y <= (goalY + 1) * TS + 1) reachGoal(p);
        if (p.invuln > 0) p.invuln -= dt;
        // olhar para cima / baixo (parado)
        boolean still = p.ground && Math.abs(p.vx) < 5 && dir == 0 && !auto;
        p.lookUpT = still && in.up && !p.crouch ? p.lookUpT + dt : 0;
        p.crouchT = still && p.crouch ? p.crouchT + dt : 0;
        // pose
        p.poseFlip = false;
        boolean moving = Math.abs(p.vx) > 5;
        if (moving && p.ground) p.walkT += dt * (4 + Math.abs(p.vx) / 14f);
        if (p.spinning) {
            int k = ((int) (p.animT * 18)) & 3;
            p.pose = k == 0 ? Art.P_SPIN_FRONT : (k == 2 ? Art.P_SPIN_BACK : Art.P_STAND);
            p.poseFlip = k == 3;
        } else if (!p.ground) {
            if (p.carry != null) p.pose = Art.P_HOLD_JUMP;
            else if (p.crouch) p.pose = Art.P_CROUCH;
            else if (p.gliding) p.pose = Art.P_GLIDE;
            else if (p.sprintJump) p.pose = Art.P_SPR_JUMP;
            else p.pose = p.vy > 60 ? Art.P_FALL : Art.P_JUMP;
        } else if (p.crouch) p.pose = Art.P_CROUCH;
        else if (p.kickT > 0) p.pose = Art.P_KICK;
        else if (p.skid && p.carry == null) p.pose = Art.P_SKID;
        else if (p.carry != null) p.pose = Art.holdFrame((int) p.walkT, moving);
        else if (moving) p.pose = sprint ? Art.sprintFrame((int) p.walkT) : Art.walkFrame((int) p.walkT);
        else if (state == CLEAR || state == WON) p.pose = Art.P_VICTORY;
        else if (p.lookUpT > 0.08f) p.pose = Art.P_LOOKUP;
        else p.pose = Art.P_STAND;
    }

    /** Agacha (corpo baixo) ou tenta levantar (so se nao houver bloco em cima). */
    private void setCrouch(Player p, boolean on) {
        if (on) {
            p.crouch = true;
            p.setSize();
            return;
        }
        float full = p.power == 0 ? 14 : 26;
        int l = (int) Math.floor((p.x - p.w / 2 + 1) / TS), r = (int) Math.floor((p.x + p.w / 2 - 1) / TS);
        int y0 = (int) Math.floor((p.y - full) / TS), y1 = (int) Math.floor((p.y - p.h - 1) / TS);
        for (int y = y0; y <= y1; y++) for (int x = l; x <= r; x++) if (lv.solidAt(x, y)) return;
        p.crouch = false;
        p.setSize();
    }

    /** Arremessa a concha: para frente (chute), para cima (segurando cima) ou larga no chao (baixo). */
    private void throwCarry(Player p, Input in) {
        Enemy e = p.carry;
        p.carry = null;
        e.kicker = p.idx;
        e.kickGrace = 0.3f;
        e.t = 0;
        e.vy = 0;
        int d = p.left ? -1 : 1;
        if (in.up && state == PLAY) {
            e.state = 0;
            e.x = p.x;
            e.vy = -430;
        } else if (in.down && state == PLAY) {
            e.state = 0;
            e.x = p.x + d * (p.w / 2 + e.w / 2 + 1);
        } else {
            e.state = 1;
            e.dir = d;
            e.x = p.x + d * (p.w / 2 + e.w / 2 + 1);
            ses.score += 100;
        }
        if (bodyInWall(e)) e.x = p.x;
        p.kickT = 0.2f;
        sfx(Audio.KICK);
    }

    private boolean bodyInWall(Body b) {
        int l = (int) Math.floor((b.x - b.w / 2 + 1) / TS), r = (int) Math.floor((b.x + b.w / 2 - 1) / TS);
        int t = (int) Math.floor((b.y - b.h + 1) / TS), bt = (int) Math.floor((b.y - 1) / TS);
        for (int y = t; y <= bt; y++) for (int x = l; x <= r; x++) if (lv.solidAt(x, y)) return true;
        return false;
    }

    /** Solta o que estiver carregando (ao levar dano ou cair). */
    private void dropCarry(Player p) {
        if (p.carry == null) return;
        p.carry.state = 0;
        p.carry.vy = -120;
        if (bodyInWall(p.carry)) p.carry.x = p.x;
        p.carry = null;
    }

    private static final Input NO_INPUT = new Input();

    public Player other(Player p) {
        for (Player o : pl) if (o != null && o != p) return o;
        return null;
    }

    private void respawnNear(Player p) {
        Player o = other(p);
        if (o == null || o.dead) return;
        p.dead = false;
        p.deadT = 0;
        p.power = 0;
        p.crouch = false;
        p.setSize();
        p.x = o.x;
        p.y = o.y - 50;
        p.vx = 0;
        p.vy = 0;
        p.bubble = 2.5f;
        p.invuln = 2;
    }

    private boolean touchesSpikes(Player p) {
        int x0 = (int) Math.floor((p.x - p.w / 2 - 1) / TS), x1 = (int) Math.floor((p.x + p.w / 2 + 1) / TS);
        int y0 = (int) Math.floor((p.y - p.h) / TS), y1 = (int) Math.floor((p.y + 1) / TS);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) if (lv.at(x, y) == '^') return true;
        return false;
    }

    private boolean overlapsTile(Body b, char c, float inset) {
        int x0 = (int) Math.floor((b.x - b.w / 2 + 2) / TS), x1 = (int) Math.floor((b.x + b.w / 2 - 2) / TS);
        int y0 = (int) Math.floor((b.y - b.h + 2) / TS), y1 = (int) Math.floor((b.y - inset) / TS);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) if (lv.at(x, y) == c) return true;
        return false;
    }

    private void collectTiles(Player p) {
        int x0 = (int) Math.floor((p.x - p.w / 2) / TS), x1 = (int) Math.floor((p.x + p.w / 2) / TS);
        int y0 = (int) Math.floor((p.y - p.h) / TS), y1 = (int) Math.floor((p.y - 1) / TS);
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) {
                char c = lv.at(x, y);
                if (c == 'o') {
                    if (solverMode) continue;
                    lv.set(x, y, '.');
                    ses.addCoins(1);
                    ses.score += 10;
                    sfx(Audio.COIN);
                    sparkle(x * TS + 8, y * TS + 8);
                } else if (c == 'E') {
                    if (solverMode) continue;
                    lv.set(x, y, '.');
                    int bit = starIndex(x, y);
                    stars |= 1 << bit;
                    ses.score += 1000;
                    sfx(Audio.STAR);
                    for (int k = 0; k < 6; k++) sparkle(x * TS + 8 + (k - 3) * 4, y * TS + 8 - k * 2);
                    scoreText(x * TS + 8, y * TS, "1000");
                } else if (c == 'K' && !checkReached) {
                    checkReached = true;
                    if (p.power == 0) {
                        p.power = 1;
                        p.setSize();
                    }
                    sfx(Audio.CHECK);
                    for (int k = 0; k < 6; k++) sparkle(x * TS + 8, y * TS - k * 6);
                }
            }
    }

    /** Ordem (0..2) da estrela pela coluna, para saber qual foi pega. */
    public int starIndex(int x, int y) {
        int idx = 0;
        for (int i = 0; i < starCols.length; i++) if (starCols[i] == x * 1000 + y) return i;
        return idx;
    }

    public int[] starCols = new int[0];

    public void indexStars(Level original) {
        ArrayList<Integer> l = new ArrayList<Integer>();
        for (int x = 0; x < original.w; x++)
            for (int y = 0; y < original.h; y++)
                if (original.at(x, y) == 'E') l.add(x * 1000 + y);
        starCols = new int[l.size()];
        for (int i = 0; i < starCols.length; i++) starCols[i] = l.get(i);
    }

    private void reachGoal(Player p) {
        state = CLEAR;
        stateT = 0;
        float topY = (goalY - 8) * TS;
        float frac = Math.max(0, Math.min(1, ((goalY + 1) * TS - p.y) / ((goalY + 1) * TS - topY)));
        int heightBonus = frac > 0.85f ? 5000 : frac > 0.6f ? 2000 : frac > 0.3f ? 800 : 200;
        ses.score += heightBonus;
        scoreText(p.x, p.y - p.h - 8, String.valueOf(heightBonus));
        clearBonus = (int) timeLeft * 10;
        for (Player o : pl)
            if (o != null) {
                o.bubble = 0;
                if (o.dead && ses.lives > 0) {
                    // quem estava fora volta para comemorar
                    o.dead = false;
                    o.power = 0;
                    o.setSize();
                    o.x = p.x - 20;
                    o.y = p.y - 30;
                    o.vy = 0;
                }
            }
        for (Enemy e : enemies) if (!e.dead && onScreen(e.x, e.y, 0)) killFlip(e, 0);
        sfx(Audio.GOAL);
    }

    public void kill(Player p) {
        if (p.dead || state != PLAY && state != ALLDEAD) return;
        if (solverMode) {
            p.dead = true;
            return;
        }
        dropCarry(p);
        p.spinning = false;
        p.crouch = false;
        p.pmeter = 0;
        p.dead = true;
        p.deadT = 0;
        p.vy = -330;
        p.vx = 0;
        p.power = 0;
        p.bubble = 0;
        ses.lives--;
        sfx(Audio.DIE);
    }

    public void hurt(Player p, boolean spikes) {
        if (p.invuln > 0 || p.dead || p.bubble > 0 || state != PLAY) return;
        dropCarry(p);
        if (p.power >= 2) p.power = 1;
        else if (p.power == 1) p.power = 0;
        else {
            kill(p);
            return;
        }
        p.setSize();
        p.invuln = 2f;
        p.transform = 0.35f;
        if (spikes) p.vy = -220;
        sfx(Audio.HURT);
    }

    private void powerUp(Player p, int type) {
        switch (type) {
            case Item.APPLE:
                if (p.power == 0) {
                    p.power = 1;
                    p.transform = 0.45f;
                    sfx(Audio.POWER);
                } else sfx(Audio.COIN);
                ses.score += 1000;
                break;
            case Item.FLOWER:
                p.power = 2;
                p.transform = 0.45f;
                ses.score += 1000;
                sfx(Audio.POWER);
                break;
            case Item.FEATHER:
                p.power = 3;
                p.transform = 0.45f;
                ses.score += 1000;
                sfx(Audio.POWER);
                break;
            case Item.HEART:
                ses.lives = Math.min(99, ses.lives + 1);
                sfx(Audio.ONEUP);
                scoreText(p.x, p.y - p.h - 6, "+1 VIDA");
                break;
            case Item.CROWN:
                state = WON;
                stateT = 0;
                ses.score += 10000;
                sfx(Audio.GOAL);
                break;
        }
        p.setSize();
    }

    // ------------------------------------------------------------------ blocos
    private void bumpFromBelow(Player p) {
        int row = p.hitCeil;
        int cx = (int) Math.floor(p.x / TS);
        int tx = cx;
        if (!lv.solidAt(cx, row)) {
            int l = (int) Math.floor((p.x - p.w / 2 + 1) / TS), r = (int) Math.floor((p.x + p.w / 2 - 1) / TS);
            tx = lv.solidAt(l, row) ? l : r;
        }
        bumpTile(tx, row, p.power > 0, p);
    }

    public void bumpTile(int x, int y, boolean strong, Player p) {
        char c = lv.at(x, y);
        if (solverMode) return;
        int i = y * lv.w + x;
        if (x < 0 || x >= lv.w || y < 0 || y >= lv.h) return;
        boolean bumped = true;
        switch (c) {
            case '?':
                lv.set(x, y, 'u');
                coinPop(x, y);
                break;
            case 'N':
                coinPop(x, y);
                lv.multi[i]++;
                if (lv.multi[i] >= 8) lv.set(x, y, 'u');
                break;
            case 'M': case 'F': case 'L': {
                lv.set(x, y, 'u');
                Item it = new Item();
                it.type = c == 'F' ? Item.FEATHER : c == 'L' ? Item.HEART : (p != null && p.power == 0 ? Item.APPLE : Item.FLOWER);
                if (p == null && c == 'M') it.type = Item.APPLE;
                it.x = x * TS + 8;
                it.y = (y + 1) * TS;
                it.emerge = 0.6f;
                it.vx = 0;
                it.dir = p != null && p.x > x * TS + 8 ? -1 : 1;
                items.add(it);
                sfx(Audio.SPROUT);
                break;
            }
            case 'B':
                if (strong) {
                    lv.set(x, y, '.');
                    for (int k = 0; k < 4; k++) {
                        Particle d = new Particle();
                        d.type = Particle.DEBRIS;
                        d.x = x * TS + 4 + (k % 2) * 8;
                        d.y = y * TS + 4 + (k / 2) * 8;
                        d.vx = (k % 2 == 0 ? -1 : 1) * (60 + k * 10);
                        d.vy = k < 2 ? -300 : -220;
                        d.grav = 1100;
                        d.life = 1.2f;
                        parts.add(d);
                    }
                    ses.score += 50;
                    sfx(Audio.BREAK);
                    bumped = false;
                } else sfx(Audio.BUMP);
                break;
            default:
                sfx(Audio.BUMP);
                bumped = false;
        }
        if (bumped || c == 'B') lv.bump[i] = 0.16f;
        // inimigos em cima do bloco caem
        for (Enemy e : enemies) {
            if (e.dead || e.type == Enemy.BOSS) continue;
            if (Math.abs(e.y - y * TS) < 3 && Math.abs(e.x - (x * TS + 8)) < 14) killFlip(e, 100);
        }
        for (Item it : items) {
            if (Math.abs(it.y - y * TS) < 3 && Math.abs(it.x - (x * TS + 8)) < 14) {
                it.vy = -200;
                it.dir = it.x < x * TS + 8 ? -1 : 1;
            }
        }
    }

    private void coinPop(int x, int y) {
        ses.addCoins(1);
        ses.score += 10;
        Particle c = new Particle();
        c.type = Particle.COIN;
        c.x = x * TS + 8;
        c.y = y * TS - 8;
        c.vy = -260;
        c.grav = 900;
        c.life = 0.5f;
        parts.add(c);
        sfx(Audio.COIN);
    }

    // ------------------------------------------------------------------ colisao com o mapa
    /** Move o corpo com colisao nos blocos. Preenche ground, hitWall, hitCeil (linha do bloco ou -1). */
    private void moveBody(Body b, float dt, boolean usePlatforms) {
        b.hitWall = false;
        b.hitCeil = -1;
        // carona em plataforma
        if (usePlatforms && b.ride != null) {
            b.x += b.ride.dx;
            b.y += b.ride.dy;
        }
        // horizontal
        b.x += b.vx * dt;
        resolveX(b);
        // vertical
        float oldY = b.y;
        b.y += b.vy * dt;
        b.ground = false;
        Platform rode = null;
        if (b.vy >= 0) {
            int oldRow = (int) Math.floor((oldY - 0.001f) / TS);
            int newRow = (int) Math.floor((b.y - 0.001f) / TS);
            if (newRow > oldRow) {
                for (int row = oldRow + 1; row <= newRow && !b.ground; row++) {
                    int x0 = (int) Math.floor((b.x - b.w / 2 + 0.01f) / TS), x1 = (int) Math.floor((b.x + b.w / 2 - 0.01f) / TS);
                    for (int x = x0; x <= x1; x++) {
                        char c = lv.at(x, row);
                        if (Level.solid(c) || (Level.semi(c) && !b.dropping)) {
                            b.y = row * TS;
                            b.vy = 0;
                            b.ground = true;
                            break;
                        }
                    }
                }
            }
            if (usePlatforms && !b.ground) {
                for (Platform p : plats) {
                    if (b.x + b.w / 2 <= p.x || b.x - b.w / 2 >= p.x + p.w) continue;
                    float top = p.y;
                    if (oldY <= top + Math.max(0, p.dy) + 0.5f && b.y >= top) {
                        b.y = top;
                        b.vy = 0;
                        b.ground = true;
                        rode = p;
                        break;
                    }
                }
            }
        } else {
            float oldTop = oldY - b.h, top = b.y - b.h;
            int oldRow = (int) Math.floor(oldTop / TS), newRow = (int) Math.floor(top / TS);
            if (newRow < oldRow) {
                int x0 = (int) Math.floor((b.x - b.w / 2 + 0.01f) / TS), x1 = (int) Math.floor((b.x + b.w / 2 - 0.01f) / TS);
                boolean hit = false;
                for (int x = x0; x <= x1; x++) if (lv.solidAt(x, newRow)) hit = true;
                if (hit) {
                    // escorrega no canto se quase nao encostou (como nos jogos classicos)
                    float left = b.x - b.w / 2, right = b.x + b.w / 2;
                    boolean lHit = lv.solidAt(x0, newRow), rHit = lv.solidAt(x1, newRow);
                    if (x0 != x1 && lHit && !rHit && (x0 + 1) * TS - left <= 4) {
                        b.x += (x0 + 1) * TS - left;
                    } else if (x0 != x1 && rHit && !lHit && right - x1 * TS <= 4) {
                        b.x -= right - x1 * TS;
                    } else {
                        b.y = (newRow + 1) * TS + b.h;
                        b.vy = 0;
                        b.hitCeil = newRow;
                    }
                }
            }
        }
        b.ride = rode;
        // limites laterais da fase
        if (b.x < b.w / 2) {
            b.x = b.w / 2;
            b.hitWall = true;
            if (b.vx < 0) b.vx = 0;
        }
        if (b.x > lv.w * TS - b.w / 2) {
            b.x = lv.w * TS - b.w / 2;
            b.hitWall = true;
            if (b.vx > 0) b.vx = 0;
        }
    }

    private void resolveX(Body b) {
        int y0 = (int) Math.floor((b.y - b.h + 0.01f) / TS), y1 = (int) Math.floor((b.y - 0.01f) / TS);
        if (b.vx > 0) {
            int col = (int) Math.floor((b.x + b.w / 2 - 0.001f) / TS);
            for (int y = y0; y <= y1; y++)
                if (lv.solidAt(col, y)) {
                    b.x = col * TS - b.w / 2;
                    b.vx = 0;
                    b.hitWall = true;
                    b.wallX = col;
                    b.wallY = y;
                    return;
                }
        } else if (b.vx < 0) {
            int col = (int) Math.floor((b.x - b.w / 2 + 0.001f) / TS);
            for (int y = y0; y <= y1; y++)
                if (lv.solidAt(col, y)) {
                    b.x = (col + 1) * TS + b.w / 2;
                    b.vx = 0;
                    b.hitWall = true;
                    b.wallX = col;
                    b.wallY = y;
                    return;
                }
        }
    }

    // ------------------------------------------------------------------ camera
    public void snapCamera() {
        updateCamera(100);
    }

    private void updateCamera(float dt) {
        float sx = 0, sy = 0, lk = 0, sv = 0;
        int n = 0;
        for (Player p : pl)
            if (p != null && !p.dead) {
                sx += p.x;
                sy += p.y;
                sv += p.vx;
                lk += p.lookUpT > 0.35f ? -64 : (p.crouchT > 0.35f ? 64 : 0);
                n++;
            }
        if (n == 0) return;
        look += (lk / n - look) * Math.min(1, dt * 4);
        // a camera adianta um pouco para o lado em que se corre
        lead += ((sv / n) / RUN * 36 - lead) * Math.min(1, dt * 2.5f);
        float tx = sx / n - viewW / 2 + lead;
        if (bossActive && lv.arenaX >= 0) tx = lv.arenaX * TS;
        float maxX = lv.w * TS - viewW;
        if (tx > maxX) tx = maxX;
        if (tx < 0) tx = 0;
        camX += (tx - camX) * Math.min(1, dt * 9);
        if (Math.abs(tx - camX) < 0.2f) camX = tx;
        float maxY = lv.h * TS - viewH;
        if (maxY <= 0) camY = maxY;
        else {
            float ty = sy / n - viewH * 0.625f + look;
            if (ty < 0) ty = 0;
            if (ty > maxY) ty = maxY;
            camY += (ty - camY) * Math.min(1, dt * 6);
        }
        // abre a arena do chefe
        if (!bossActive && boss != null && lv.arenaX >= 0) {
            for (Player p : pl)
                if (p != null && !p.dead && p.x > lv.arenaX * TS + 40) {
                    bossActive = true;
                    for (int y = 0; y < lv.h; y++)
                        if (lv.at(lv.arenaX - 1, y) == '.') lv.set(lv.arenaX - 1, y, 'C');
                    if (ev != null && !solverMode) ev.sfx(Audio.BOSS_START);
                    // quem ficou fora da arena entra
                    for (Player o : pl)
                        if (o != null && o.x < lv.arenaX * TS + 8) {
                            o.x = lv.arenaX * TS + 24;
                            o.y = p.y;
                        }
                    break;
                }
        }
    }

    /** Em dupla, ninguem sai da tela. */
    private void clampPlayers() {
        int n = 0;
        for (Player p : pl) if (p != null && !p.dead && p.bubble <= 0) n++;
        for (Player p : pl) {
            if (p == null || p.dead || p.bubble > 0) continue;
            float minX = camX + p.w / 2 + 2, maxX = camX + viewW - p.w / 2 - 2;
            if (n < 2 && !bossActive) minX = p.w / 2;
            if (n < 2 && !bossActive) maxX = lv.w * TS;
            if (p.x < minX) { p.x = minX; if (p.vx < 0) p.vx = 0; }
            if (p.x > maxX) { p.x = maxX; if (p.vx > 0) p.vx = 0; }
        }
    }

    public boolean onScreen(float x, float y, float margin) {
        return x > camX - margin && x < camX + viewW + margin && y > camY - margin - 32 && y < camY + viewH + margin + 32;
    }

    // ------------------------------------------------------------------ inimigos
    private void updateEnemy(Enemy e, float dt) {
        if (solverMode) {
            e.remove = true;
            return;
        }
        if (e.dead) {
            e.deadT += dt;
            if (e.squashed) {
                if (e.deadT > 0.5f) e.remove = true;
            } else {
                e.vy += 900 * dt;
                e.y += e.vy * dt;
                e.x += e.vx * dt;
                if (e.y > camY + viewH + 64) e.remove = true;
            }
            return;
        }
        if (!e.active) {
            if (e.type == Enemy.BOSS) {
                if (!bossActive) return;
            } else if (!onScreen(e.x, e.y, 40)) return;
            e.active = true;
            // anda na direcao do jogador mais proximo
            Player np = nearest(e.x, e.y);
            if (np != null && e.type != Enemy.FEATHER_SHOT) e.dir = np.x < e.x ? -1 : 1;
        }
        if (e.type != Enemy.BOSS && e.type != Enemy.FEATHER_SHOT && !onScreen(e.x, e.y, 260)) {
            // muito longe: dorme de novo no lugar onde esta
            e.active = false;
            return;
        }
        e.t += dt;
        if (e.invuln > 0) e.invuln -= dt;
        if (e.kickGrace > 0) e.kickGrace -= dt;
        switch (e.type) {
            case Enemy.ACORN: case Enemy.SNAIL: case Enemy.SPIKY: {
                float speed = e.type == Enemy.ACORN ? 32 : 26;
                e.vx = e.dir * speed;
                e.vy = Math.min(MAX_FALL, e.vy + G_FALL * dt);
                moveBody(e, dt, true);
                if (e.hitWall) e.dir = -e.dir;
                if (e.ground && e.type != Enemy.ACORN) {
                    // da meia volta na beirada
                    int fx = (int) Math.floor((e.x + e.dir * (e.w / 2 + 2)) / TS), fy = (int) Math.floor((e.y + 2) / TS);
                    char c = lv.at(fx, fy);
                    if (!Level.solid(c) && !Level.semi(c)) e.dir = -e.dir;
                }
                if (e.y > lv.h * TS + 32) e.remove = true;
                break;
            }
            case Enemy.SHELL: {
                if (e.state == 3) {
                    // carregada: acompanha as maos de quem segura
                    Player h = holder(e);
                    if (h == null) {
                        e.state = 0;
                        break;
                    }
                    e.x = h.x + (h.left ? -1 : 1) * (h.w / 2 + 4);
                    e.y = h.y - (h.crouch ? 0 : (h.power > 0 ? 7 : 1));
                    e.vx = h.vx;
                    e.vy = 0;
                    e.t = 0;
                    for (Enemy o : enemies) {
                        if (o == e || o.dead || o.type == Enemy.BOSS || o.type == Enemy.FEATHER_SHOT) continue;
                        if (overlap(e, o)) {
                            killFlip(o, 200);
                            killFlip(e, 0);
                            h.carry = null;
                            break;
                        }
                    }
                    return;
                }
                if (e.state == 0) {
                    e.vx = 0;
                    if (e.t > 7) {
                        e.type = Enemy.SNAIL;
                        e.setSize();
                        e.t = 0;
                    }
                } else {
                    e.vx = e.dir * 230;
                }
                e.vy = Math.min(MAX_FALL, e.vy + G_FALL * dt);
                moveBody(e, dt, true);
                if (e.hitWall && e.state == 1) {
                    e.dir = -e.dir;
                    if (onScreen(e.x, e.y, 0)) sfx(Audio.BUMP);
                    if (Level.block(lv.at(e.wallX, e.wallY)) || lv.at(e.wallX, e.wallY) == 'B') bumpTile(e.wallX, e.wallY, true, null);
                }
                if (e.state == 1) {
                    // casco derruba outros inimigos
                    for (Enemy o : enemies) {
                        if (o == e || o.dead || o.type == Enemy.BOSS || o.type == Enemy.FEATHER_SHOT) continue;
                        if (overlap(e, o)) {
                            killFlip(o, 200);
                            if (o.type == Enemy.SHELL && o.state == 1) killFlip(e, 200);
                        }
                    }
                }
                if (e.y > lv.h * TS + 32) e.remove = true;
                break;
            }
            case Enemy.BEE: {
                float ox = e.x;
                e.x = e.baseX + (float) Math.sin(e.t * 1.1) * 44;
                e.y = e.baseY + (float) Math.sin(e.t * 3.0) * 12;
                e.vx = (e.x - ox) / dt;
                e.dir = e.vx < 0 ? -1 : 1;
                break;
            }
            case Enemy.BAT: {
                if (e.state == 0) {
                    Player np = nearest(e.x, e.y);
                    if (np != null && Math.abs(np.x - e.x) < 96 && np.y > e.y) {
                        e.state = 1;
                        e.t = 0;
                        e.dir = np.x < e.x ? -1 : 1;
                        sfx(Audio.BAT);
                    }
                } else {
                    e.vx = e.dir * 85;
                    e.vy = e.t < 1.6f ? 150 - e.t * 130 : 0;
                    e.x += e.vx * dt;
                    e.y += e.vy * dt;
                    if (!onScreen(e.x, e.y, 120) && e.t > 2) e.remove = true;
                }
                break;
            }
            case Enemy.FEATHER_SHOT: {
                e.x += e.vx * dt;
                e.y += e.vy * dt;
                if (e.t > 5 || lv.solidAt((int) Math.floor(e.x / TS), (int) Math.floor((e.y - 4) / TS))) e.remove = true;
                break;
            }
            case Enemy.BOSS:
                updateBoss(e, dt);
                break;
        }
        // contato com jogadores
        for (Player p : pl) {
            if (p == null || p.dead || p.bubble > 0 || e.dead || state != PLAY) continue;
            if (!overlap(p, e)) continue;
            boolean above = p.vy > 0 && p.prevY <= e.y - e.h + 8;
            if (p.spinning && above && e.type != Enemy.BOSS) {
                spinStomp(e, p);
                continue;
            }
            if (e.type == Enemy.SHELL && e.state == 0) {
                if (e.kickGrace > 0 && e.kicker == p.idx) continue;
                Input pin = p.in != null ? p.in : NO_INPUT;
                if (pin.run && p.carry == null && !(p.vy > 0 && p.prevY <= e.y - e.h + 8)) {
                    // pega a concha
                    e.state = 3;
                    p.carry = e;
                    sfx(Audio.PICKUP);
                    continue;
                }
                p.kickT = 0.2f;
                e.state = 1;
                e.dir = p.x < e.x ? 1 : -1;
                e.kickGrace = 0.25f;
                e.kicker = p.idx;
                e.t = 0;
                ses.score += 100;
                sfx(Audio.KICK);
                if (p.vy > 0 && p.prevY <= e.y - e.h + 8) p.vy = -200;
                continue;
            }
            boolean stompable = e.type != Enemy.SPIKY && e.type != Enemy.FEATHER_SHOT && !(e.type == Enemy.BOSS && e.invuln > 0);
            boolean fromAbove = p.vy > 0 && p.prevY <= e.y - e.h + 8;
            if (stompable && fromAbove) {
                stomp(e, p);
            } else if (e.type == Enemy.SHELL && e.state == 1 && e.kickGrace > 0 && e.kicker == p.idx) {
                // acabou de chutar
            } else if (e.type == Enemy.BOSS && e.invuln > 0) {
                // chefe atordoado nao machuca
            } else if (p.invuln <= 0 && p.transform <= 0) {
                hurt(p, false);
            }
        }
    }

    private void updateBoss(Enemy e, float dt) {
        Player np = nearest(e.x, e.y);
        float rage = (12 - e.hp) / 12f;
        if (e.invuln > 0) {
            e.vx *= 0.9f;
        } else if (np != null) {
            e.dir = np.x < e.x ? -1 : 1;
            e.vx = e.dir * (40 + rage * 50);
            e.cool -= dt;
            if (e.cool <= 0) {
                e.state = (e.state + 1) % 3;
                if (e.state == 1 && e.ground) {
                    e.vy = -360 - rage * 60;
                    e.ground = false;
                    sfx(Audio.BOSS_JUMP);
                } else {
                    // leque de penas
                    for (int k = -1; k <= 1; k++) {
                        Enemy f = new Enemy();
                        f.type = Enemy.FEATHER_SHOT;
                        f.x = e.x + e.dir * 12;
                        f.y = e.y - 18;
                        f.vx = e.dir * 150;
                        f.vy = k * 55 + 10;
                        f.setSize();
                        f.active = true;
                        enemies.add(f);
                    }
                    sfx(Audio.BOSS_THROW);
                }
                e.cool = 2.2f - rage * 1.1f;
            }
        }
        e.vy = Math.min(MAX_FALL, e.vy + G_FALL * dt);
        boolean air = !e.ground;
        moveBody(e, dt, false);
        if (air && e.ground) shake = 0.25f;
        if (e.hitWall) e.dir = -e.dir;
    }

    private Player holder(Enemy e) {
        for (Player p : pl) if (p != null && p.carry == e) return p;
        return null;
    }

    /** Pulo giratorio em cima: derrota qualquer inimigo (ate os de espinho) e quica de leve. */
    private void spinStomp(Enemy e, Player p) {
        Input in = p.in != null ? p.in : NO_INPUT;
        p.vy = (in.jump || in.spin) ? -260 : -190;
        e.remove = true;
        if (e.type != Enemy.FEATHER_SHOT) {
            ses.score += 200;
            scoreText(e.x, e.y - e.h - 4, "200");
        }
        puff(e.x, e.y - e.h / 2);
        sfx(Audio.STOMP);
    }

    private void stomp(Enemy e, Player p) {
        Input in = p.in != null ? p.in : NO_INPUT;
        p.vy = in.jump ? -330 : -220;
        p.combo++;
        int pts = p.combo >= 8 ? 0 : 100 << Math.min(4, p.combo - 1);
        if (p.combo >= 8) {
            ses.lives = Math.min(99, ses.lives + 1);
            scoreText(e.x, e.y - e.h - 4, "+1 VIDA");
            sfx(Audio.ONEUP);
        } else {
            ses.score += pts;
            scoreText(e.x, e.y - e.h - 4, String.valueOf(pts));
        }
        sfx(Audio.STOMP);
        switch (e.type) {
            case Enemy.ACORN:
                e.dead = true;
                e.squashed = true;
                e.deadT = 0;
                break;
            case Enemy.SNAIL:
                e.type = Enemy.SHELL;
                e.state = 0;
                e.t = 0;
                e.setSize();
                break;
            case Enemy.SHELL:
                e.state = 0;
                e.t = 0;
                break;
            case Enemy.BOSS:
                damageBoss(e, 4);
                p.vy = -380;
                break;
            default:
                killFlip(e, 0);
        }
    }

    private void damageBoss(Enemy e, int dmg) {
        if (e.invuln > 0 || e.dead) return;
        e.hp -= dmg;
        e.invuln = dmg >= 4 ? 1.4f : 0.3f;
        shake = 0.2f;
        sfx(Audio.BOSS_HIT);
        if (e.hp <= 0) {
            e.dead = true;
            e.vy = -300;
            e.vx = 0;
            e.deadT = 0;
            bossDefeated = true;
            ses.score += 5000;
            for (Enemy o : enemies) if (o.type == Enemy.FEATHER_SHOT) o.remove = true;
            Item c = new Item();
            c.type = Item.CROWN;
            c.x = lv.arenaX * TS + viewW / 2;
            c.y = camY + 40;
            c.emerge = 0;
            items.add(c);
            sfx(Audio.BOSS_DOWN);
        }
    }

    public void killFlip(Enemy e, int pts) {
        if (e.dead) return;
        if (e.type == Enemy.BOSS) {
            damageBoss(e, 1);
            return;
        }
        e.dead = true;
        e.squashed = false;
        e.vy = -220;
        e.vx = e.dir * 40;
        e.deadT = 0;
        if (pts > 0) {
            ses.score += pts;
            scoreText(e.x, e.y - e.h - 4, String.valueOf(pts));
        }
        sfx(Audio.KICK);
    }

    private Player nearest(float x, float y) {
        Player best = null;
        float bd = Float.MAX_VALUE;
        for (Player p : pl) {
            if (p == null || p.dead || p.bubble > 0) continue;
            float d = Math.abs(p.x - x) + Math.abs(p.y - y) * 0.5f;
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    static boolean overlap(Body a, Body b) {
        return Math.abs(a.x - b.x) < (a.w + b.w) / 2 - 1 && a.y - a.h < b.y - 1 && b.y - b.h < a.y - 1;
    }

    // ------------------------------------------------------------------ itens e faiscas
    private void updateItem(Item it, float dt) {
        it.t += dt;
        if (it.emerge > 0) {
            it.emerge -= dt;
            it.y -= 26 * dt;
            if (it.emerge <= 0) {
                it.emerge = 0;
                if (it.type == Item.FEATHER) {
                    it.baseX = it.x;
                    it.vy = -120;
                }
            }
            return;
        }
        switch (it.type) {
            case Item.APPLE: case Item.HEART:
                it.vx = it.dir * 62;
                it.vy = Math.min(MAX_FALL, it.vy + G_FALL * dt);
                moveBody(it, dt, true);
                if (it.hitWall) it.dir = -it.dir;
                break;
            case Item.FLOWER:
                it.vx = 0;
                it.vy = Math.min(MAX_FALL, it.vy + G_FALL * dt);
                moveBody(it, dt, true);
                break;
            case Item.FEATHER:
                if (it.vy < 30) it.vy += 300 * dt;
                else it.vy = 30;
                it.y += it.vy * dt;
                it.x = it.baseX + (float) Math.sin(it.t * 2.2) * 18;
                break;
            case Item.CROWN:
                if (it.vy < 120) it.vy += 200 * dt;
                moveBody(it, dt, false);
                break;
        }
        if (it.y > lv.h * TS + 32) it.remove = true;
        for (Player p : pl) {
            if (p == null || p.dead || p.bubble > 0) continue;
            if (overlap(p, it)) {
                it.remove = true;
                powerUp(p, it.type);
                break;
            }
        }
    }

    private void updateSpark(Spark s, float dt) {
        s.life -= dt;
        s.vy = Math.min(400, s.vy + 1000 * dt);
        moveBody(s, dt, false);
        if (s.ground) s.vy = -150;
        if (s.hitWall || s.life <= 0 || !onScreen(s.x, s.y, 16)) {
            s.remove = true;
            if (s.hitWall) puff(s.x, s.y - 4);
            return;
        }
        if (overlapsTile(s, '~', 0)) {
            s.remove = true;
            return;
        }
        for (Enemy e : enemies) {
            if (e.dead || e.type == Enemy.FEATHER_SHOT) continue;
            // faisca acerta com alguma folga vertical (quica rente ao chao)
            if (Math.abs(s.x - e.x) >= (s.w + e.w) / 2 || s.y < e.y - e.h - 6 || s.y - s.h > e.y) continue;
            if (e.type == Enemy.BOSS) damageBoss(e, 1);
            else killFlip(e, 200);
            s.remove = true;
            puff(s.x, s.y - 4);
            return;
        }
    }

    // ------------------------------------------------------------------ particulas
    private void puff(float x, float y) {
        Particle p = new Particle();
        p.type = Particle.PUFF;
        p.x = x;
        p.y = y;
        p.life = 0.3f;
        parts.add(p);
    }

    private void dust(float x, float y) {
        Particle p = new Particle();
        p.type = Particle.DUST;
        p.x = x;
        p.y = y - 3;
        p.vy = -20;
        p.life = 0.3f;
        parts.add(p);
    }

    private void sparkle(float x, float y) {
        Particle p = new Particle();
        p.type = Particle.SPARKLE;
        p.x = x;
        p.y = y;
        p.vy = -30;
        p.life = 0.4f;
        parts.add(p);
    }

    private void scoreText(float x, float y, String s) {
        if (solverMode) return;
        Particle p = new Particle();
        p.type = Particle.TEXT;
        p.text = s;
        p.x = x;
        p.y = y;
        p.vy = -40;
        p.life = 0.9f;
        parts.add(p);
    }

    // ================================================================== entidades
    public static class Body {
        public float x, y, vx, vy, w = 12, h = 14;
        public boolean ground, hitWall, dropping;
        public int hitCeil = -1, wallX, wallY;
        public Platform ride;
        public boolean remove;

        public float top() { return y - h; }
    }

    public static final class Player extends Body {
        public int idx, who, power, pose;
        public boolean left, dead, gliding, skid;
        public float deadT, invuln, coyote, jumpBuf, animT, walkT, fireCd, throwT, transform, bubble, prevY;
        public int combo, lastStep;
        public Input in;
        /** Medidor de arrancada (0..1), pulo giratorio, agachado, pulo em arrancada. */
        public float pmeter, kickT, lookUpT, crouchT;
        public boolean spinning, crouch, sprintJump, spinBuf, poseFlip;
        /** Concha sendo carregada. */
        public Enemy carry;

        public void setSize() {
            w = 12;
            h = crouch ? (power == 0 ? 10 : 16) : (power == 0 ? 14 : 26);
        }
    }

    public static final class Enemy extends Body {
        public static final int ACORN = 0, SNAIL = 1, SHELL = 2, BEE = 3, SPIKY = 4, BAT = 5, BOSS = 6, FEATHER_SHOT = 7;
        public int type, state, kicker, hp;
        public float t, baseX, baseY, deadT, invuln, kickGrace, cool = 1.5f;
        public int dir = -1;
        public boolean active, dead, squashed;

        void setSize() {
            switch (type) {
                case BOSS: w = 26; h = 28; break;
                case SHELL: w = 14; h = 13; break;
                case FEATHER_SHOT: w = 12; h = 6; break;
                case BEE: case BAT: w = 13; h = 12; break;
                default: w = 13; h = 14;
            }
        }
    }

    public static final class Item extends Body {
        public static final int APPLE = 0, FLOWER = 1, FEATHER = 2, HEART = 3, CROWN = 4;
        public int type, dir = 1;
        public float emerge, t, baseX;

        public Item() {
            w = 14;
            h = 14;
        }
    }

    public static final class Spark extends Body {
        public int owner;
        public float life = 3;

        public Spark() {
            w = 8;
            h = 8;
        }
    }

    public static final class Particle {
        public static final int DEBRIS = 0, COIN = 1, PUFF = 2, SPARKLE = 3, TEXT = 4, DUST = 5;
        public int type;
        public float x, y, vx, vy, grav, life;
        public String text;
    }

    public static final class Platform {
        public int kind;
        public float x, y, x0, y0, w = 48, dx, dy;

        void update(float t) {
            float ox = x, oy = y;
            float s = (float) Math.sin(t * 0.85) * 0.5f + 0.5f;
            if (kind == 0) x = x0 + s * 64;
            else y = y0 - s * 64;
            dx = x - ox;
            dy = y - oy;
        }
    }
}
