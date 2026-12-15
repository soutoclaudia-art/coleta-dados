package br.reino.core;

import java.io.File;
import java.util.ArrayList;

/** Telas do jogo (abertura, escolha, mapa, fase, pausa, fim) e controles. */
public final class App {
    public interface Platform {
        File dataDir();

        void exit();
    }

    // botoes logicos
    public static final int B_UP = 1, B_DOWN = 2, B_LEFT = 3, B_RIGHT = 4, B_JUMP = 5, B_RUN = 6, B_START = 7, B_BACK = 8, B_SPIN = 9;
    public static final int T_DOWN = 0, T_MOVE = 1, T_UP = 2;

    public static final int TITLE = 0, PLAYERS = 1, CHARSEL = 2, MAP = 3, INTRO = 4, PLAY = 5, GAMEOVER = 6, ENDING = 7, HELP = 8;

    private final Platform plat;
    public final Audio audio = new Audio();
    public Batch batch;
    public int screen = TITLE;
    private float screenT;
    public Session ses;
    public World world;
    private Level baseLevel;
    private int levelIdx;
    private boolean fromCheckpoint;
    public boolean paused;
    private int sel;
    private float acc;
    public float time;
    private String note = "";
    private float noteT;
    private boolean confirmNew;
    // controles
    public final Input[] inputs = {new Input(), new Input()};
    /** Dispositivo de cada jogador (-1 = qualquer). */
    public final int[] dev = {-1, -1};
    private int lastDev = -1;
    private int chosenPlayers = 1;
    private int charSel;
    private boolean p1Chosen;
    public boolean touchMode;
    private float mapMoveT;

    public App(Platform plat) {
        this.plat = plat;
        Art.build();
        Session s = Session.load(saveFile());
        if (s != null) {
            audio.musicOn = true;
        }
        audio.music(Audio.M_TITLE);
    }

    public File saveFile() { return new File(plat.dataDir(), "reino-progresso.dat"); }

    public boolean hasSave() { return saveFile().exists(); }

    // ================================================================== entrada
    /** Jogador controlado por este dispositivo (ou -1). */
    private int playerOf(int d) {
        if (dev[1] >= 0 && d == dev[1]) return 1;
        return 0;
    }

    private boolean dev0Pad;

    public void onButton(int d, int btn, boolean down) { onButton(d, btn, down, true); }

    /** pad = veio de um controle de videogame (o controle remoto da TV nao conta para o 2o jogador). */
    public void onButton(int d, int btn, boolean down, boolean pad) {
        if (d >= 0) touchMode = false;
        lastDev = d;
        if (down && pad && d >= 0 && d != dev[0] && d != dev[1] && dev[0] >= 0 && !dev0Pad) {
            // quem usava o controle remoto pegou o controle de videogame: continua sendo o jogador 1
            dev[0] = d;
            dev0Pad = true;
        } else if (down && (btn == B_JUMP || btn == B_SPIN) && pad && d >= 0 && dev[1] < 0 && dev[0] >= 0 && d != dev[0] && canJoin()) {
            // segundo jogador entrando com outro controle
            join(d);
            return;
        }
        if (dev[0] < 0 && d >= 0 && down) {
            dev[0] = d;
            dev0Pad = pad;
        }
        int pi = playerOf(d);
        Input in = inputs[pi];
        switch (btn) {
            case B_LEFT: in.kLeft = down; break;
            case B_RIGHT: in.kRight = down; break;
            case B_UP: in.kUp = down; break;
            case B_DOWN: in.kDown = down; break;
            case B_JUMP:
                if (down && !in.jump) in.jumpP = true;
                in.jump = down;
                break;
            case B_RUN:
                if (down && !in.run) in.runP = true;
                in.run = down;
                break;
            case B_SPIN:
                if (down && !in.spin) in.spinP = true;
                in.spin = down;
                break;
        }
        in.combine();
        if (down) menuKey(pi, btn == B_SPIN ? B_JUMP : btn);
    }

    public void onStick(int d, float x, float y) {
        int pi = playerOf(d);
        if (dev[0] < 0 && d >= 0 && (Math.abs(x) > 0.5f || Math.abs(y) > 0.5f)) dev[0] = d;
        Input in = inputs[pi];
        boolean ol = in.sLeft, or = in.sRight, ou = in.sUp, od = in.sDown;
        in.sLeft = x < -0.45f;
        in.sRight = x > 0.45f;
        in.sUp = y < -0.6f;
        in.sDown = y > 0.6f;
        in.combine();
        if (in.sLeft && !ol) menuKey(pi, B_LEFT);
        if (in.sRight && !or) menuKey(pi, B_RIGHT);
        if (in.sUp && !ou) menuKey(pi, B_UP);
        if (in.sDown && !od) menuKey(pi, B_DOWN);
    }

    private boolean canJoin() {
        if (paused) return false;
        if (screen == CHARSEL) return chosenPlayers == 2;
        return screen == MAP && ses != null && ses.players < 2;
    }

    private void join(int d) {
        dev[1] = d;
        if (screen == CHARSEL) {
            if (p1Chosen) startGame();
            audio.play(Audio.MENU_OK);
            return;
        }
        if (ses == null) return;
        ses.players = 2;
        ses.who[1] = ses.who[0] == Art.HERO ? Art.PRINCESS : Art.HERO;
        ses.power[1] = 0;
        if (screen == PLAY && world != null && world.pl[1] == null) {
            World.Player p0 = world.pl[0];
            World.Player p = new World.Player();
            p.idx = 1;
            p.who = ses.who[1];
            p.x = p0.x - 16;
            p.y = p0.y - 30;
            p.setSize();
            p.bubble = 1.5f;
            p.in = inputs[1];
            world.pl[1] = p;
        }
        say((ses.who[1] == Art.HERO ? "LÉO" : "AURORA") + " ENTROU NO JOGO!");
        audio.play(Audio.ENTER);
    }

    private void say(String s) {
        note = s;
        noteT = 2.5f;
    }

    // ------------------------------------------------------------------ toque
    private static final int MAXP = 10;
    private final int[] tId = new int[MAXP];
    private final float[] tx = new float[MAXP], ty = new float[MAXP];
    private final boolean[] tOn = new boolean[MAXP];
    private final ArrayList<float[]> hot = new ArrayList<float[]>(); // x,y,w,h,item

    public void onTouch(int type, int id, float sx, float sy, float sw, float sh) {
        touchMode = true;
        float vw = Batch.UI_VH * sw / sh;
        float x = sx / sw * vw, y = sy / sh * Batch.UI_VH;
        int slot = -1;
        for (int i = 0; i < MAXP; i++) if (tOn[i] && tId[i] == id) slot = i;
        if (type == T_DOWN) {
            for (int i = 0; i < MAXP && slot < 0; i++) if (!tOn[i]) slot = i;
            if (slot < 0) return;
            tOn[slot] = true;
            tId[slot] = id;
            tx[slot] = x;
            ty[slot] = y;
            if (!(screen == PLAY && !paused)) tapMenu(x, y);
            else if (x > vw - 34 && y < 34) {
                openPause();
            }
        } else if (slot >= 0) {
            tx[slot] = x;
            ty[slot] = y;
            if (type == T_UP) tOn[slot] = false;
        }
        updateTouchPad(vw);
    }

    private void updateTouchPad(float vw) {
        Input in = inputs[0];
        boolean l = false, r = false, j = false, run = false, sp = false;
        for (int i = 0; i < MAXP; i++) {
            if (!tOn[i]) continue;
            float x = tx[i], y = ty[i];
            if (y < 120) continue;
            if (x < 56) l = true;
            else if (x < 120) r = true;
            else if (x > vw - 70 && y < Batch.UI_VH - 56) sp = true;
            else if (x > vw - 70) j = true;
            else if (x > vw - 130) run = true;
        }
        if (j && !in.tJump) in.jumpP = true;
        if (run && !in.tRun) in.runP = true;
        if (sp && !in.tSpin) in.spinP = true;
        in.tSpin = sp;
        in.spin = sp;
        in.tLeft = l;
        in.tRight = r;
        in.tJump = j;
        in.tRun = run;
        in.jump = j;
        in.run = run;
        in.combine();
    }

    private void tapMenu(float x, float y) {
        for (float[] h : hot) {
            if (x >= h[0] && x < h[0] + h[2] && y >= h[1] && y < h[1] + h[3]) {
                int item = (int) h[4];
                if (item >= 2000) {
                    mapTap(item - 2000);
                } else if (item >= 1000) {
                    // direcao
                    menuKey(0, item - 1000);
                } else {
                    if (sel != item) {
                        sel = item;
                        if (screen != MAP) audio.play(Audio.MENU_MOVE);
                    }
                    menuKey(0, B_JUMP);
                }
                return;
            }
        }
    }

    // ================================================================== menus
    private String[] items() {
        if (paused) {
            ArrayList<String> l = new ArrayList<String>();
            l.add("Continuar");
            l.add("Correr sempre: " + (ses.autoRun ? "SIM" : "NÃO"));
            l.add("Música: " + (audio.musicOn ? "SIM" : "NÃO"));
            l.add("Sons: " + (audio.soundsOn ? "SIM" : "NÃO"));
            if (ses.players == 2) l.add("Remover jogador 2");
            l.add(screen == PLAY ? "Sair da fase" : "Menu principal");
            return l.toArray(new String[0]);
        }
        switch (screen) {
            case TITLE:
                return hasSave() ? new String[]{"Continuar", "Novo jogo", "Como jogar", "Sair"}
                        : new String[]{"Novo jogo", "Como jogar", "Sair"};
            case PLAYERS:
                return new String[]{"1 jogador", "2 jogadores"};
        }
        return new String[0];
    }

    private void menuKey(int pi, int btn) {
        if (paused) {
            listNav(btn);
            if (btn == B_START || btn == B_BACK) {
                paused = false;
                audio.play(Audio.PAUSE);
                return;
            }
            if (btn != B_JUMP) return;
            String it = items()[sel];
            audio.play(Audio.MENU_OK);
            if (it.startsWith("Continuar")) paused = false;
            else if (it.startsWith("Correr")) ses.autoRun = !ses.autoRun;
            else if (it.startsWith("Música")) audio.musicOn = !audio.musicOn;
            else if (it.startsWith("Sons")) audio.soundsOn = !audio.soundsOn;
            else if (it.startsWith("Remover")) removeP2();
            else if (it.startsWith("Sair da fase")) {
                paused = false;
                keepPowers();
                toMap();
            } else if (it.startsWith("Menu")) {
                paused = false;
                ses.save(saveFile());
                toTitle();
            }
            return;
        }
        switch (screen) {
            case TITLE: {
                listNav(btn);
                if (btn != B_JUMP) return;
                String it = items()[sel];
                audio.play(Audio.MENU_OK);
                if (it.equals("Continuar")) {
                    Session s = Session.load(saveFile());
                    if (s == null) s = new Session();
                    ses = s;
                    ses.players = 1;
                    dev[1] = -1;
                    dev[0] = lastDev;
                    toMap();
                } else if (it.equals("Novo jogo")) {
                    if (hasSave() && !confirmNew) {
                        confirmNew = true;
                        say("APERTE DE NOVO PARA APAGAR O JOGO SALVO");
                        return;
                    }
                    confirmNew = false;
                    go(PLAYERS);
                } else if (it.equals("Como jogar")) go(HELP);
                else plat.exit();
                return;
            }
            case PLAYERS:
                listNav(btn);
                if (btn == B_BACK || btn == B_RUN) {
                    go(TITLE);
                    return;
                }
                if (btn != B_JUMP) return;
                chosenPlayers = sel + 1;
                dev[0] = lastDev;
                dev[1] = -1;
                charSel = 0;
                p1Chosen = false;
                audio.play(Audio.MENU_OK);
                go(CHARSEL);
                return;
            case CHARSEL:
                if (btn == B_BACK || btn == B_RUN) {
                    if (p1Chosen) p1Chosen = false;
                    else go(PLAYERS);
                    return;
                }
                if (p1Chosen) return;
                if (btn == B_LEFT || btn == B_RIGHT) {
                    charSel = 1 - charSel;
                    audio.play(Audio.MENU_MOVE);
                }
                if (btn == B_JUMP) {
                    p1Chosen = true;
                    audio.play(Audio.MENU_OK);
                    if (chosenPlayers == 1 || dev[1] >= 0) startGame();
                }
                return;
            case HELP:
                if (btn == B_JUMP || btn == B_BACK || btn == B_START || btn == B_RUN) go(TITLE);
                return;
            case MAP:
                if (btn == B_START || btn == B_BACK) {
                    openPause();
                    return;
                }
                if (btn == B_LEFT || btn == B_DOWN) moveNode(-1);
                if (btn == B_RIGHT || btn == B_UP) moveNode(1);
                if (btn == B_JUMP) {
                    audio.play(Audio.ENTER);
                    startLevel(ses.mapNode, false);
                }
                return;
            case PLAY:
                if (btn == B_START || btn == B_BACK) openPause();
                return;
            case GAMEOVER:
                if (screenT > 1.5f && (btn == B_JUMP || btn == B_START)) {
                    ses.lives = 5;
                    ses.coins = 0;
                    ses.save(saveFile());
                    toMap();
                }
                return;
            case ENDING:
                if (screenT > 4 && (btn == B_JUMP || btn == B_START)) toMap();
                return;
        }
    }

    private void listNav(int btn) {
        int n = items().length;
        if (n == 0) return;
        if (btn == B_UP) {
            sel = (sel + n - 1) % n;
            audio.play(Audio.MENU_MOVE);
        }
        if (btn == B_DOWN) {
            sel = (sel + 1) % n;
            audio.play(Audio.MENU_MOVE);
        }
    }

    private void openPause() {
        if (ses == null || (screen != PLAY && screen != MAP)) return;
        if (screen == PLAY && world != null && world.state != World.PLAY) return;
        paused = true;
        sel = 0;
        audio.play(Audio.PAUSE);
    }

    private void removeP2() {
        ses.players = 1;
        dev[1] = -1;
        inputs[1].clear();
        if (world != null) world.pl[1] = null;
        paused = false;
        say("JOGADOR 2 SAIU");
    }

    private void go(int s) {
        screen = s;
        screenT = 0;
        sel = 0;
        confirmNew = false;
    }

    private void toTitle() {
        world = null;
        go(TITLE);
        audio.music(Audio.M_TITLE);
    }

    private void startGame() {
        ses = new Session();
        ses.players = chosenPlayers;
        ses.who[0] = charSel == 0 ? Art.HERO : Art.PRINCESS;
        ses.who[1] = ses.who[0] == Art.HERO ? Art.PRINCESS : Art.HERO;
        if (chosenPlayers == 1) dev[1] = -1;
        ses.save(saveFile());
        toMap();
    }

    private void toMap() {
        world = null;
        go(MAP);
        audio.tempo = 1;
        audio.music(Audio.M_MAP);
        if (ses.mapNode >= ses.unlocked) ses.mapNode = ses.unlocked - 1;
    }

    private void moveNode(int d) {
        int n = ses.mapNode + d;
        if (n < 0 || n >= Session.LEVELS || n >= ses.unlocked) return;
        ses.mapNode = n;
        mapMoveT = 0.25f;
        audio.play(Audio.MAP_STEP);
    }

    private void keepPowers() {
        if (world == null) return;
        for (int i = 0; i < 2; i++) if (world.pl[i] != null) ses.power[i] = world.pl[i].dead ? 0 : world.pl[i].power;
    }

    // ================================================================== fases
    public void startLevel(int idx, boolean checkpoint) {
        levelIdx = idx;
        fromCheckpoint = checkpoint;
        go(INTRO);
        audio.music(Audio.M_NONE);
    }

    private void beginPlay() {
        baseLevel = Levels.make(levelIdx);
        Level lv = baseLevel.copy();
        world = new World(lv, ses, fromCheckpoint);
        world.indexStars(baseLevel);
        world.viewH = Batch.PLAY_VH;
        world.viewW = (batch != null ? batch.vw : 426.67f) * Batch.PLAY_VH / Batch.UI_VH;
        world.snapCamera();
        world.ev = new World.Events() {
            public void sfx(int id) { audio.play(id); }
        };
        for (int i = 0; i < 2; i++) {
            inputs[i].jumpP = false;
            inputs[i].runP = false;
            if (world.pl[i] != null) world.pl[i].in = inputs[i];
        }
        go(PLAY);
        audio.tempo = 1;
        audio.music(lv.music);
    }

    private void finishLevel() {
        ses.beaten[levelIdx] = true;
        ses.stars[levelIdx] |= world.stars;
        if (ses.unlocked < levelIdx + 2) ses.unlocked = Math.min(Session.LEVELS, levelIdx + 2);
        keepPowers();
        if (levelIdx + 1 < Session.LEVELS) ses.mapNode = levelIdx + 1;
        ses.save(saveFile());
        toMap();
    }

    // ================================================================== tempo
    public void tick(float dt) {
        time += dt;
        screenT += dt;
        if (noteT > 0) noteT -= dt;
        if (mapMoveT > 0) mapMoveT -= dt;
        if (screen == INTRO && screenT > 1.8f) beginPlay();
        if (screen == PLAY && world != null && !paused) {
            if (batch != null) world.viewW = batch.vw * Batch.PLAY_VH / Batch.UI_VH;
            acc += dt;
            int steps = 0;
            while (acc >= World.DT && steps < 5) {
                world.update(World.DT);
                acc -= World.DT;
                steps++;
            }
            if (steps == 5) acc = 0;
            musicFor(world);
            if (world.state == World.CLEAR && world.stateT > 6.5f && world.clearBonus == 0) finishLevel();
            else if (world.state == World.ALLDEAD && world.stateT > 0.5f) {
                for (int i = 0; i < 2; i++) ses.power[i] = 0;
                if (ses.lives <= 0) {
                    ses.lives = 0;
                    world = null;
                    go(GAMEOVER);
                    audio.music(Audio.M_GAMEOVER);
                } else startLevel(levelIdx, world.checkReached);
            } else if (world.state == World.WON && world.stateT > 3) {
                ses.beaten[levelIdx] = true;
                ses.stars[levelIdx] |= world.stars;
                ses.finished = true;
                keepPowers();
                ses.save(saveFile());
                world = null;
                go(ENDING);
                audio.music(Audio.M_ENDING);
            }
        }
    }

    private void musicFor(World w) {
        int want;
        if (w.state == World.CLEAR || w.state == World.WON) want = Audio.M_CLEAR;
        else if (w.alivePlayers() == 0) want = Audio.M_DIE;
        else if (w.bossActive && !w.bossDefeated) want = Audio.M_BOSS;
        else if (w.bossDefeated) want = Audio.M_NONE;
        else want = w.lv.music;
        if (audio.currentSong() != want) audio.music(want);
        audio.tempo = w.state == World.PLAY && w.timeLeft < 100 && want == w.lv.music ? 1.2f : 1f;
    }

    public void onPause() {
        if (screen == PLAY && world != null && world.state == World.PLAY) paused = true;
        if (ses != null && screen != TITLE) ses.save(saveFile());
        for (Input i : inputs) i.clear();
    }

    // ================================================================== desenho
    public void render(int w, int h) {
        Batch b = batch;
        b.begin(w, h);
        hot.clear();
        switch (screen) {
            case TITLE: case PLAYERS: case HELP: drawTitle(b); break;
            case CHARSEL: drawCharSel(b); break;
            case MAP: drawMap(b); break;
            case INTRO: drawIntro(b); break;
            case PLAY:
                if (world != null) {
                    b.setView(Batch.PLAY_VH); // camera mais perto: bonecos maiores
                    Draw.world(b, world);
                    b.setView(Batch.UI_VH);
                    drawHud(b);
                    if (world.state == World.CLEAR) drawClear(b);
                    if (world.state == World.WON) b.textCenter("O REINO ESTÁ SALVO!", b.vw / 2, 80, 2, Art.rgb(255, 230, 90));
                    if (touchMode && !paused) drawTouch(b);
                }
                break;
            case GAMEOVER: drawGameOver(b); break;
            case ENDING: drawEnding(b); break;
        }
        // transicao em circulo (abre a partir do centro) ao entrar numa tela
        if ((screen == PLAY || screen == MAP || screen == INTRO || screen == ENDING) && screenT < 0.5f) iris(b, screenT / 0.5f);
        if (screen == PLAY && world != null && world.bossActive && world.shake > 0.15f) b.rect(0, 0, b.vw, Batch.VH, 0x50FFFFFF);
        if (paused) drawPause(b);
        if (noteT > 0) {
            int a = (int) (255 * Math.min(1, noteT));
            b.rect(0, Batch.VH - 34, b.vw, 18, Art.argb(a * 160 / 255, 0, 0, 0));
            b.textCenter(note, b.vw / 2, Batch.VH - 30, 1, Art.argb(a, 255, 255, 255));
        }
        b.flush();
    }

    /** Em transicao de tela (o circulo ainda esta abrindo). */
    public boolean transitioning() { return (screen == PLAY || screen == MAP || screen == INTRO || screen == ENDING) && screenT < 0.5f; }

    private void iris(Batch b, float k) {
        float e = k * k * (3 - 2 * k);
        float cx = b.vw / 2, cy = Batch.VH / 2;
        float r = e * ((float) Math.hypot(b.vw / 2, Batch.VH / 2) + 8);
        if (r < 1) {
            b.rect(0, 0, b.vw, Batch.VH, 0xFF000000);
            return;
        }
        int x0 = Math.round(cx - r), y0 = Math.round(cy - r), d = Math.round(2 * r);
        b.drawScaled(Art.HOLE, x0, y0, d, d, false, false, 0xFFFFFFFF);
        b.rect(0, 0, b.vw, Math.max(0, y0), 0xFF000000);
        b.rect(0, y0 + d, b.vw, Math.max(0, Batch.VH - y0 - d), 0xFF000000);
        b.rect(0, y0, Math.max(0, x0), d, 0xFF000000);
        b.rect(x0 + d, y0, Math.max(0, b.vw - x0 - d), d, 0xFF000000);
    }

    private void menuList(Batch b, String[] items, float y, float spacing) {
        for (int i = 0; i < items.length; i++) {
            String s = items[i].toUpperCase();
            boolean on = i == sel;
            float tw = Batch.textWidth(s, 1.5f);
            float x = b.vw / 2 - tw / 2;
            if (on) {
                b.rect(x - 16, y + i * spacing - 3, tw + 32, 20, 0x90000000);
                b.draw(Art.ARROW, x - 12, y + i * spacing + 3, false, false, Art.rgb(255, 220, 80));
            }
            b.textShadow(s, x, y + i * spacing, 1.5f, on ? Art.rgb(255, 230, 90) : 0xFFFFFFFF);
            hot.add(new float[]{x - 20, y + i * spacing - 4, tw + 40, spacing, i});
        }
    }

    private void drawTitleScene(Batch b) {
        float camX = time * 30;
        Draw.background(b, 0, camX, 0, time);
        // chao
        int off = (int) (camX % 16); // deslocamento inteiro unico: evita frestas por arredondamento
        for (int x = -1; x < b.vw / 16 + 2; x++) {
            int px = x * 16 - off;
            b.draw(Art.groundTop[0], px, 208);
            b.draw(Art.ground[0], px, 224);
        }
        // os dois personagens correndo
        int pose = Art.walkFrame((int) (time * 9));
        b.draw(Art.big[Art.HERO][0][pose], Math.round(b.vw / 2 - 42), 173);
        b.draw(Art.big[Art.PRINCESS][0][pose], Math.round(b.vw / 2 + 22), 173);
        b.draw(Art.acorn[((int) (time * 6)) % 2], Math.round(b.vw - 60 - (time * 20) % (b.vw + 60)), 189);
    }

    private void logo(Batch b, float y) {
        String l1 = "REINO DOS", l2 = "SALTOS";
        float bob = (float) Math.sin(time * 2) * 2;
        b.textCenter(l1, b.vw / 2, y + bob, 2, Art.rgb(255, 255, 255));
        // letras de SALTOS pulando uma a uma
        float s = 4;
        float tw = Batch.textWidth(l2, s);
        float x = b.vw / 2 - tw / 2;
        int[] cols = {Art.rgb(255, 90, 90), Art.rgb(255, 180, 60), Art.rgb(255, 230, 80), Art.rgb(110, 220, 100), Art.rgb(90, 170, 255), Art.rgb(200, 120, 255)};
        for (int i = 0; i < l2.length(); i++) {
            float jy = (float) Math.max(0, Math.sin(time * 4 - i * 0.6)) * -6;
            String c = l2.substring(i, i + 1);
            b.text(c, x + i * Art.GW * s + 3, y + 24 + jy + 3, s, 0xA0000000);
            b.text(c, x + i * Art.GW * s, y + 24 + jy, s, cols[i]);
        }
    }

    private void drawTitle(Batch b) {
        drawTitleScene(b);
        if (screen == HELP) {
            b.rect(0, 0, b.vw, Batch.VH, 0xB0000000);
            b.textCenter("COMO JOGAR", b.vw / 2, 12, 2, Art.rgb(255, 230, 90));
            String[] lines = {
                "ANDAR: DIRECIONAL OU ANALÓGICO",
                "PULAR: X (SEGURE PARA PULAR MAIS ALTO)",
                "CORRER / FAÍSCA: QUADRADO OU TRIÂNGULO",
                "PAUSA: OPTIONS",
                "CONTROLE DA TV: OK PULA, PLAY CORRE",
                "",
                "PULE EM CIMA DOS INIMIGOS!",
                "MAÇÃ DOURADA: FICA GRANDE",
                "FLOR DE FAÍSCA: SOLTA FAÍSCAS",
                "PENA: SEGURE X NO AR PARA PLANAR",
                "3 ESTRELAS ESCONDIDAS EM CADA FASE",
                "100 MOEDAS = 1 VIDA",
                "",
                "2 JOGADORES: APERTE X NO 2º CONTROLE",
            };
            for (int i = 0; i < lines.length; i++) b.textShadow(lines[i], 24, 40 + i * 13, 1, 0xFFFFFFFF);
            hot.add(new float[]{0, 0, b.vw, Batch.VH, 0});
            return;
        }
        logo(b, 18);
        if (screen == PLAYERS) {
            b.textCenter("QUANTOS VÃO JOGAR?", b.vw / 2, 92, 1, 0xFFFFFFFF);
            menuList(b, items(), 110, 22);
        } else menuList(b, items(), 96, 20);
    }

    private void drawCharSel(Batch b) {
        drawTitleScene(b);
        b.rect(0, 0, b.vw, Batch.VH, 0x70000000);
        b.textCenter("ESCOLHA SEU PERSONAGEM", b.vw / 2, 12, 1.5f, Art.rgb(255, 230, 90));
        String[] names = {"LÉO", "AURORA"};
        String[] desc = {"O HERÓI DO CAMPO", "A PRINCESA AVENTUREIRA"};
        for (int i = 0; i < 2; i++) {
            float cx = b.vw / 2 + (i == 0 ? -70 : 70);
            boolean on = charSel == i;
            boolean p2 = chosenPlayers == 2 && charSel != i;
            int pose = on ? Art.walkFrame((int) (time * 8)) : (((time + i) % 3f) < 0.15f ? Art.P_BLINK : Art.P_STAND);
            if (on && p1Chosen) pose = Art.P_JUMP;
            if (on) b.rect(cx - 44, 34, 88, 120, 0x60FFFFFF);
            int id = Art.big[i][0][pose];
            b.drawScaled(id, Math.round(cx - 26), 46, 52, 94, i == 1, false, on || p2 ? 0xFFFFFFFF : 0xFF909090);
            b.textCenter(names[i], cx, 146, 1.5f, on ? Art.rgb(255, 230, 90) : 0xFFFFFFFF);
            b.textCenter(desc[i], cx, 166, 1, 0xFFDDDDDD);
            if (on) b.textCenter("J1", cx, 22 + 14, 1, Art.rgb(255, 230, 90));
            if (p2) b.textCenter(dev[1] >= 0 ? "J2" : "J2?", cx, 36, 1, Art.rgb(120, 220, 255));
            hot.add(new float[]{cx - 44, 34, 88, 150, 1000 + (i == 0 ? B_LEFT : B_RIGHT)});
        }
        b.textCenter("OS DOIS TÊM A MESMA FORÇA E OS MESMOS PODERES", b.vw / 2, 186, 1, 0xFFFFFFFF);
        String hint = !p1Chosen ? "< >  ESCOLHER     X  CONFIRMAR"
                : (chosenPlayers == 2 && dev[1] < 0 ? "JOGADOR 2: APERTE X NO OUTRO CONTROLE" : "");
        if (chosenPlayers == 2 && dev[1] < 0 && !p1Chosen) hint = "< >  ESCOLHER  ·  X CONFIRMAR  ·  J2 FICA COM O OUTRO";
        b.textCenter(hint, b.vw / 2, 208, 1, Art.rgb(255, 230, 90));
        if (touchMode) {
            hot.add(new float[]{b.vw / 2 - 60, 200, 120, 30, 1000 + B_JUMP});
            if (chosenPlayers == 2 && p1Chosen && dev[1] < 0) {
                b.textCenter("(NO CELULAR, JOGUE COM 1 JOGADOR)", b.vw / 2, 222, 1, 0xFFDDDDDD);
            }
        }
    }

    private static final float[][] NODES = {
        {36, 182}, {84, 150}, {132, 176}, {182, 136}, {232, 164}, {280, 124}, {326, 152}, {384, 108}
    };

    private float nodeX(Batch b, int i) { return NODES[i][0] + (b.vw - 426.67f) / 2; }

    private void drawMap(Batch b) {
        // terra, mar e rio
        b.grad(0, 0, b.vw, Batch.VH, Art.rgb(80, 150, 230), Art.rgb(60, 120, 210));
        for (int i = 0; i < 6; i++) {
            float wy = 20 + i * 38 + (float) Math.sin(time + i) * 2;
            b.rect(0, Math.round(wy), b.vw, 1, 0x40FFFFFF);
        }
        float ox = (b.vw - 426.67f) / 2;
        // sombra da ilha na agua e a ilha
        b.draw(Art.ISLAND, Math.round(ox + Art.ISLAND_X + 3), Art.ISLAND_Y + 5, false, 0x50002040);
        b.draw(Art.ISLAND, Math.round(ox + Art.ISLAND_X), Art.ISLAND_Y);
        // rio sinuoso do norte ate o mar, com ponte no caminho
        for (int y = Art.ISLAND_Y + 4; y < Art.ISLAND_Y + 150; y++) {
            float rx = ox + 108 + 6 * (float) Math.sin(y * 0.09f) + (y - 140) * 0.08f;
            b.rect(Math.round(rx - 2), y, 5, 1, Art.rgb(70, 140, 230));
            b.rect(Math.round(rx - 1), y, 2, 1, ((y + (int) (time * 12)) % 7 == 0) ? 0xFFFFFFFF : Art.rgb(110, 180, 250));
        }
        // marcos de cada regiao
        b.draw(Art.MOUNTAIN, Math.round(ox + 112), 128, false, Art.rgb(150, 140, 156));
        b.rect(Math.round(ox + 141), 166, 6, 8, Art.rgb(30, 24, 36)); // boca da caverna
        b.draw(Art.CLOUD_BG, Math.round(ox + 166 + (float) Math.sin(time * 0.6f) * 3), 104, false, 0xF0FFFFFF);
        b.draw(Art.CLOUD_BG, Math.round(ox + 190 - (float) Math.sin(time * 0.5f) * 3), 112, false, 0xE0FFFFFF);
        for (int k = 0; k < 4; k++) b.drawScaled(Art.TREE, ox + 206 + k * 13, 130 + (k % 2) * 6, 16, 24, false, false, Art.rgb(50 + k * 8, 120 + k * 6, 60));
        b.draw(Art.REED, Math.round(ox + 262), 120, false, Art.rgb(80, 100, 60));
        b.draw(Art.REED, Math.round(ox + 292), 126, false, Art.rgb(70, 90, 54));
        b.draw(Art.ICEPEAK, Math.round(ox + 300), 100, false, Art.rgb(236, 244, 255));
        b.draw(Art.MAP_CASTLE, Math.round(ox + 364), 64);
        // caminhos em curva: so aparecem ate onde ja foi liberado
        for (int i = 0; i + 1 < Session.LEVELS; i++) {
            boolean open = i + 1 < ses.unlocked;
            if (!open) continue;
            float ax = nodeX(b, i), ay = NODES[i][1], bx = nodeX(b, i + 1), by = NODES[i + 1][1];
            float mx = (ax + bx) / 2 + (by - ay) * 0.25f, my = (ay + by) / 2 - (bx - ax) * 0.25f * (i % 2 == 0 ? 1 : -1);
            for (int k = 1; k < 8; k++) {
                float f = k / 8f, u = 1 - f;
                float x = u * u * ax + 2 * u * f * mx + f * f * bx, y = u * u * ay + 2 * u * f * my + f * f * by;
                b.rect(Math.round(x) - 2, Math.round(y) - 1, 4, 3, 0x80402810);
                b.rect(Math.round(x) - 1, Math.round(y) - 1, 3, 2, Art.rgb(250, 236, 190));
            }
            if (i == 1) b.draw(Art.BRIDGE, Math.round(0.25f * ax + 0.5f * mx + 0.25f * bx - 7), Math.round(0.25f * ay + 0.5f * my + 0.25f * by - 5));
        }
        for (int i = 0; i < Session.LEVELS; i++) {
            float x = nodeX(b, i), y = NODES[i][1];
            if (i == Session.LEVELS - 1) {
                if (i < ses.unlocked) Draw.glowAt(b, x, y, 14 + 2 * (float) Math.sin(time * 4), Art.argb(90, 255, 120, 80));
                if (i < ses.unlocked) hot.add(new float[]{x - 14, y - 16, 28, 28, 2000 + i});
                b.draw(Art.NODE_CASTLE, Math.round(x - 8), Math.round(y - 8));
                continue;
            }
            int id = ses.beaten[i] ? Art.NODE_DONE : (i < ses.unlocked ? Art.NODE : Art.NODE_LOCK);
            if (i < ses.unlocked && !ses.beaten[i]) Draw.glowAt(b, x, y, 12 + 2 * (float) Math.sin(time * 4 + i), Art.argb(100, 255, 230, 120));
            b.draw(id, Math.round(x - 8), Math.round(y - 8));
            if (i < ses.unlocked) hot.add(new float[]{x - 14, y - 16, 28, 28, 2000 + i});
        }
        // jogadores
        float px = nodeX(b, ses.mapNode), py = NODES[ses.mapNode][1];
        float hop = mapMoveT > 0 ? -(float) Math.sin(mapMoveT / 0.25f * Math.PI) * 6 : (float) -Math.abs(Math.sin(time * 3)) * 2;
        b.draw(Art.small[ses.who[0]][Art.P_STAND], Math.round(px - 10 - (ses.players == 2 ? 6 : 0)), Math.round(py - 26 + hop));
        if (ses.players == 2) b.draw(Art.small[ses.who[1]][Art.P_STAND], Math.round(px - 4), Math.round(py - 24 + hop), true, 0xFFFFFFFF);
        // painel da fase
        int n = ses.mapNode;
        b.rect(0, 0, b.vw, 58, 0xA0000000);
        b.textShadow("MUNDO 1-" + (n + 1), 10, 6, 1, Art.rgb(255, 230, 90));
        b.textShadow(Levels.NAMES[n].toUpperCase(), 10, 20, 1.5f, 0xFFFFFFFF);
        for (int k = 0; k < 3; k++) b.draw((ses.stars[n] & (1 << k)) != 0 ? Art.ICON_STAR : Art.ICON_STAR_EMPTY, 10 + k * 10, 42);
        if (ses.beaten[n]) b.textShadow("CONCLUÍDA", 46, 41, 1, Art.rgb(120, 220, 255));
        hudCounters(b, b.vw - 150, 6);
        b.textShadow("ESTRELAS " + ses.totalStars() + "/24", b.vw - 150, 42, 1, 0xFFFFFFFF);
        String hint = "X ENTRAR  ·  OPTIONS MENU";
        if (ses.players < 2) hint += "  ·  2º CONTROLE: X ENTRA";
        b.rect(0, Batch.VH - 16, b.vw, 16, 0x90000000);
        b.textCenter(hint, b.vw / 2, Batch.VH - 13, 1, 0xFFFFFFFF);
        if (ses.finished) b.textShadow("· REINO SALVO ·", b.vw - 110, 62, 1, Art.rgb(255, 230, 90));
    }

    private void hudCounters(Batch b, float x, float y) {
        b.draw(Art.ICON_HEART, x, y + 1);
        b.textShadow("*" + ses.lives, x + 10, y, 1, 0xFFFFFFFF);
        b.draw(Art.ICON_COIN, x + 40, y + 1);
        b.textShadow("*" + ses.coins, x + 50, y, 1, 0xFFFFFFFF);
        b.textShadow(String.format("%07d", ses.score), x + 86, y, 1, 0xFFFFFFFF);
    }

    private void drawIntro(Batch b) {
        b.rect(0, 0, b.vw, Batch.VH, 0xFF000000);
        b.textCenter("MUNDO 1-" + (levelIdx + 1), b.vw / 2, 70, 1.5f, Art.rgb(255, 230, 90));
        b.textCenter(Levels.NAMES[levelIdx].toUpperCase(), b.vw / 2, 92, 2, 0xFFFFFFFF);
        float x = b.vw / 2 - 30;
        b.draw(Draw.playerSprite(ses.who[0], ses.power[0], Art.P_STAND), Math.round(x), 128 + (ses.power[0] == 0 ? 16 : 0));
        if (ses.players == 2) b.draw(Draw.playerSprite(ses.who[1], ses.power[1], Art.P_STAND), Math.round(x + 18), 128 + (ses.power[1] == 0 ? 16 : 0), true, 0xFFFFFFFF);
        b.textShadow("* " + ses.lives, x + 40, 144, 1.5f, 0xFFFFFFFF);
        if (fromCheckpoint) b.textCenter("DO MEIO DA FASE", b.vw / 2, 178, 1, 0xFFAAAAAA);
    }

    private void drawHud(Batch b) {
        World w = world;
        b.rect(0, 0, b.vw, 16, 0x50000000);
        hudCounters(b, 6, 4);
        float sx = 156;
        int saved = ses.stars[levelIdx];
        for (int k = 0; k < 3; k++) {
            boolean got = (w.stars & (1 << k)) != 0 || (saved & (1 << k)) != 0;
            b.draw(got ? Art.ICON_STAR : Art.ICON_STAR_EMPTY, sx + k * 10, 5, false, (w.stars & (1 << k)) != 0 || !got ? 0xFFFFFFFF : 0x90FFFFFF);
        }
        // medidor de arrancada de cada jogador
        for (int k = 0; k < 2; k++) {
            World.Player p = w.pl[k];
            if (p == null) continue;
            float mx = 196 + k * 62;
            int filled = (int) (p.pmeter * 6 + 0.001f);
            boolean full = p.pmeter >= 1;
            if (w.pl[1] != null) b.text(k == 0 ? "1" : "2", mx - 8, 4, 1, k == 0 ? Art.rgb(255, 230, 90) : Art.rgb(120, 220, 255));
            for (int s = 0; s < 6; s++) {
                int c = s < filled ? (full ? Art.rgb(255, 230, 90) : 0xFFFFFFFF) : 0x50FFFFFF;
                b.drawScaled(Art.ARROW, mx + s * 6, 5, 5, 6, false, false, c);
            }
            if (full && ((int) (time * 8)) % 2 == 0) b.textShadow("P", mx + 37, 4, 1, Art.rgb(255, 90, 90));
            else b.text("P", mx + 37, 4, 1, full ? Art.rgb(200, 60, 60) : 0x50FFFFFF);
        }
        String tm = "TEMPO " + (int) Math.ceil(w.timeLeft);
        b.textShadow(tm, b.vw - Batch.textWidth(tm, 1) - (touchMode ? 34 : 8), 4, 1, w.timeLeft < 100 ? Art.rgb(255, 120, 100) : 0xFFFFFFFF);
        if (w.boss != null && w.bossActive && !w.bossDefeated) {
            float bw = 120, x = b.vw / 2 - bw / 2;
            b.textCenter("REI CORVO", b.vw / 2, 20, 1, 0xFFFFFFFF);
            b.rect(x, 32, bw, 5, 0xA0000000);
            b.rect(x + 1, 33, (bw - 2) * Math.max(0, w.boss.hp) / 12f, 3, Art.rgb(230, 60, 80));
        }
        if (touchMode) {
            b.draw(Art.CIRCLE, b.vw - 30, 2, false, 0x60FFFFFF);
            b.rect(b.vw - 21, 10, 3, 10, 0xFFFFFFFF);
            b.rect(b.vw - 15, 10, 3, 10, 0xFFFFFFFF);
        }
    }

    private void drawTouch(Batch b) {
        Input in = inputs[0];
        float y = Batch.VH - 46;
        b.drawScaled(Art.CIRCLE, 6, y, 44, 44, false, false, in.tLeft ? 0x90FFFFFF : 0x50FFFFFF);
        b.drawScaled(Art.ARROW, 22, y + 16, 10, 12, true, false, 0xFFFFFFFF);
        b.drawScaled(Art.CIRCLE, 62, y, 44, 44, false, false, in.tRight ? 0x90FFFFFF : 0x50FFFFFF);
        b.drawScaled(Art.ARROW, 80, y + 16, 10, 12, false, false, 0xFFFFFFFF);
        b.drawScaled(Art.CIRCLE, b.vw - 60, y - 6, 52, 52, false, false, in.tJump ? 0x90FFFFFF : 0x50FFFFFF);
        b.textCenter("PULO", b.vw - 34, y + 15, 1, 0xFFFFFFFF);
        b.drawScaled(Art.CIRCLE, b.vw - 54, y - 52, 40, 40, false, false, in.tSpin ? 0x90FFFFFF : 0x50FFFFFF);
        b.textCenter("GIRO", b.vw - 34, y - 37, 1, 0xFFFFFFFF);
        b.drawScaled(Art.CIRCLE, b.vw - 112, y + 6, 40, 40, false, false, in.tRun ? 0x90FFFFFF : 0x50FFFFFF);
        b.textCenter("CORRE", b.vw - 92, y + 21, 1, 0xFFFFFFFF);
    }

    private void drawClear(Batch b) {
        World w = world;
        if (w.stateT < 0.6f) return;
        b.textCenter("FASE CONCLUÍDA!", b.vw / 2, 60, 2, Art.rgb(255, 230, 90));
        if (w.stateT > 1.2f) b.textCenter("BÔNUS DE TEMPO  " + (int) Math.ceil(w.timeLeft) + " * 10", b.vw / 2, 90, 1, 0xFFFFFFFF);
        int n = Integer.bitCount(w.stars);
        if (w.stateT > 1.8f) b.textCenter("ESTRELAS ENCONTRADAS: " + n + "/3", b.vw / 2, 106, 1, 0xFFFFFFFF);
    }

    private void drawPause(Batch b) {
        b.rect(0, 0, b.vw, Batch.VH, 0xA0000000);
        b.textCenter("PAUSA", b.vw / 2, 30, 2, Art.rgb(255, 230, 90));
        menuList(b, items(), 70, 22);
    }

    private void drawGameOver(Batch b) {
        b.rect(0, 0, b.vw, Batch.VH, 0xFF101018);
        b.textCenter("FIM DE JOGO", b.vw / 2, 80, 3, Art.rgb(255, 90, 90));
        b.textCenter("SEU PROGRESSO NO MAPA CONTINUA SALVO", b.vw / 2, 130, 1, 0xFFFFFFFF);
        if (screenT > 1.5f) b.textCenter("APERTE X PARA TENTAR DE NOVO", b.vw / 2, 160, 1, Art.rgb(255, 230, 90));
        hot.add(new float[]{0, 0, b.vw, Batch.VH, 1000 + B_JUMP});
    }

    private void drawEnding(Batch b) {
        drawTitleScene(b);
        b.rect(0, 0, b.vw, Batch.VH, 0x60000000);
        b.draw(Art.CROWN, Math.round(b.vw / 2 - 8), 20 + (float) Math.sin(time * 3) * 3);
        b.textCenter("O REI CORVO FOI DERROTADO!", b.vw / 2, 46, 1.5f, Art.rgb(255, 230, 90));
        b.textCenter("O REINO DOS SALTOS ESTÁ SALVO.", b.vw / 2, 70, 1, 0xFFFFFFFF);
        b.textCenter("OBRIGADO POR JOGAR!", b.vw / 2, 86, 1, 0xFFFFFFFF);
        b.textCenter("ESTRELAS: " + ses.totalStars() + "/24   PONTOS: " + ses.score, b.vw / 2, 110, 1, 0xFFFFFFFF);
        if (ses.totalStars() < 24) b.textCenter("VOLTE ÀS FASES PARA ACHAR TODAS AS ESTRELAS", b.vw / 2, 126, 1, 0xFFDDDDDD);
        if (screenT > 4) b.textCenter("APERTE X", b.vw / 2, 150, 1, Art.rgb(255, 230, 90));
        hot.add(new float[]{0, 0, b.vw, Batch.VH, 1000 + B_JUMP});
    }

    /** Toque no mapa: entra na fase ou anda ate ela. */
    private void mapTap(int node) {
        if (node == ses.mapNode) {
            menuKey(0, B_JUMP);
        } else if (node < ses.unlocked) {
            ses.mapNode = node;
            audio.play(Audio.MAP_STEP);
        }
    }
}
