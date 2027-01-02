package br.terra.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Maquina de estados das telas, traducao de botoes e desenho da interface. */
public final class Ui {
    // codigos de tecla independentes de plataforma
    public static final int K_UP = 1, K_DOWN = 2, K_LEFT = 3, K_RIGHT = 4, K_OK = 5, K_BACK = 6, K_MENU = 7,
            K_PLAY = 8, K_REW = 9, K_FF = 10,
            G_A = 20, G_B = 21, G_X = 22, G_Y = 23, G_L1 = 24, G_R1 = 25, G_L2 = 26, G_R2 = 27, G_START = 28, G_SELECT = 29, G_L3 = 30, G_R3 = 35;
    /** Navegacao: acao alternativa (Triangulo) nos menus. */
    public static final int K_ALT = 31, K_THROW = 32, K_THROW_ALL = 33, K_SORT = 34;

    public static final int MAIN = 0, WORLD = 1, CONFIRM = 2, LOADING = 3, PLAY = 4, QUICK = 5, PAUSE = 6,
            INV = 7, DEAD = 8, HELP = 9, REMAP = 10, CONTAINER = 11, CHAR = 12, MODE = 13, LIST = 14, SIGNKB = 15,
            OPTS = 16, WACT = 17, COPIES = 18, SHARE = 19, BOOK = 20, PAINT = 21, JAM = 22;
    /** 3.3: tamanho do placar (vida, fome, barra de itens). */
    public static final float[] HUD_SCALE = {1f, 1.25f, 1.5f};
    public static final String[] HUD_NAME = {"normal", "grande", "muito grande"};
    public int hudIdx;

    // codigos de tecla do Android para botoes de gamepad (KeyEvent.KEYCODE_*)
    public static final int AK_BACK = 4, AK_MENU = 82, AK_A = 96, AK_B = 97, AK_C = 98, AK_X = 99, AK_Y = 100, AK_Z = 101,
            AK_L1 = 102, AK_R1 = 103, AK_L2 = 104, AK_R2 = 105, AK_THUMBL = 106, AK_THUMBR = 107, AK_START = 108,
            AK_SELECT = 109, AK_MODE = 110;

    /** Acoes configuraveis do gamepad, na ordem em que a tela de configuracao pergunta. */
    private static final int[] REMAP_ACTIONS = {G_A, G_B, G_R2, G_L2, G_X, G_Y, G_L1, G_R1, G_START};
    private static final String[] REMAP_NAMES = {
            "Pular / Confirmar  (normalmente X)",
            "Descer no voo / Voltar  (normalmente Bola)",
            "Quebrar / Atacar  (normalmente R2)",
            "Colocar / Usar / Comer  (normalmente L2)",
            "Mochila e criação  (normalmente Quadrado)",
            "Voar no Criativo  (normalmente Triângulo)",
            "Item anterior  (normalmente L1)",
            "Próximo item  (normalmente R1)",
            "Pausa  (normalmente Options)"};
    private final HashMap<Integer, Integer> padMap = new HashMap<Integer, Integer>();
    private final HashMap<Integer, Integer> remapNew = new HashMap<Integer, Integer>();
    private int remapStep, remapReturn;
    public Audio audio;

    public interface Platform {
        File dataDir();
        void exit();
        String lastError();
        /** O controle com esse id ainda esta conectado? */
        boolean deviceConnected(int deviceId);
        /** Vibra o controle (ou o celular, se deviceId < 0) por ms; sem suporte, nao faz nada. */
        void vibrate(int deviceId, int ms);
        /** Guarda a foto (ARGB) na galeria do aparelho; onde nao der, nao faz nada. */
        void savePhoto(int[] argb, int w, int h);
    }

    private final Platform plat;
    public final Renderer renderer;
    public Game game;
    public Controls ctl = new Controls();
    public int state = MAIN;
    private int helpReturn = MAIN;
    private int cursor;
    private int worldMode;
    /** Personagens dos jogadores 1 e 2 (editados na abertura, salvos nos ajustes). */
    public final Look[] looks = {Look.boy(), Look.girl()};
    /** Jogador cujo personagem esta sendo editado; partida para dois; jogador 2 entra assim que o mundo carregar. */
    private int charPlayer;
    private boolean twoPlayers, pendingP2;
    private int helpPage;

    public boolean gamepadMode;
    public boolean aim;
    private boolean rUp, rDown, rLeft, rRight, rBreak, playHeld, okPending;
    private float okDownTime;
    private boolean gA, gB, gR2, gL2, dUp, dDown;
    private float lx, ly, rx, ry, lt, rt;
    private boolean ltWas;
    private int navX, navY;

    private int invTab;
    private boolean invOnTabs;
    private int invCursor, heldSlot = -1, craftCursor, paletteCursor, quickCursor;
    private int ctSection, ctCursor;
    private Recipes.Recipe[] craftCache;
    private float time;
    private String toast = "";
    private float toastTime;

    private static final int[] DIST = {3, 4, 5, 6, 8};
    private static final String[] DIST_NAME = {"Curta", "Média", "Longa", "Muito longa", "Máxima (pesada)"};
    private int distIdx = 1;

    private static int[] palette;

    // ---------------------------------------------------------------- 2 jogadores (tela dividida)
    /** Estado de interface de cada jogador: tela aberta, cursores, botoes segurados. */
    private static final class UState {
        int state;
        int helpReturn;
        int cursor;
        int helpPage;
        boolean gamepadMode;
        boolean aim;
        boolean rUp;
        boolean rDown;
        boolean rLeft;
        boolean rRight;
        boolean rBreak;
        boolean playHeld;
        boolean okPending;
        float okDownTime;
        boolean gA;
        boolean gB;
        boolean gR2, gL2;
        boolean dUp;
        boolean dDown;
        float lx;
        float ly;
        float rx;
        float ry;
        float lt;
        float rt;
        boolean ltWas;
        int navX;
        int navY;
        int invTab;
        boolean invOnTabs;
        int invCursor;
        int heldSlot;
        int craftCursor;
        int paletteCursor;
        int quickCursor;
        int ctSection;
        int ctCursor;
        Recipes.Recipe[] craftCache;
        String toast;
        float toastTime;
        int remapStep;
        int remapReturn;
        int listKind, listReturn, optPage;
        String signBuf = "";
        int craftCat, bookPage, photoSel, paintColor = 3, paintLast;
        boolean photoFull, paintPen;
        java.util.ArrayList<byte[]> paintUndo = new java.util.ArrayList<byte[]>();
        Controls ctl;

        UState() {
            state = PLAY;
            helpReturn = MAIN;
            heldSlot = -1;
            toast = "";
            gamepadMode = true;
            ctl = new Controls();
        }
    }

    private static final int NO_DEV = Integer.MIN_VALUE;
    /** Dispositivo de entrada sem identificacao (testes): vai para o jogador 1. */
    public static final int DEV_ANY = -1;
    private final UState[] us = {new UState(), new UState()};
    private int ucur;
    private final int[] padDev = {NO_DEV, NO_DEV};
    private final Controls[] ctlPair = new Controls[2];
    private final SubPainter half = new SubPainter();

    private void storeUi(UState u) {
        u.state = state;
        u.helpReturn = helpReturn;
        u.cursor = cursor;
        u.helpPage = helpPage;
        u.gamepadMode = gamepadMode;
        u.aim = aim;
        u.rUp = rUp;
        u.rDown = rDown;
        u.rLeft = rLeft;
        u.rRight = rRight;
        u.rBreak = rBreak;
        u.playHeld = playHeld;
        u.okPending = okPending;
        u.okDownTime = okDownTime;
        u.gA = gA;
        u.gB = gB;
        u.gR2 = gR2;
        u.gL2 = gL2;
        u.dUp = dUp;
        u.dDown = dDown;
        u.lx = lx;
        u.ly = ly;
        u.rx = rx;
        u.ry = ry;
        u.lt = lt;
        u.rt = rt;
        u.ltWas = ltWas;
        u.navX = navX;
        u.navY = navY;
        u.invTab = invTab;
        u.invOnTabs = invOnTabs;
        u.invCursor = invCursor;
        u.heldSlot = heldSlot;
        u.craftCursor = craftCursor;
        u.paletteCursor = paletteCursor;
        u.quickCursor = quickCursor;
        u.ctSection = ctSection;
        u.ctCursor = ctCursor;
        u.craftCache = craftCache;
        u.toast = toast;
        u.toastTime = toastTime;
        u.remapStep = remapStep;
        u.remapReturn = remapReturn;
        u.listKind = listKind;
        u.listReturn = listReturn;
        u.optPage = optPage;
        u.signBuf = signBuf;
        u.craftCat = craftCat;
        u.bookPage = bookPage;
        u.photoSel = photoSel;
        u.photoFull = photoFull;
        u.paintColor = paintColor;
        u.paintLast = paintLast;
        u.paintPen = paintPen;
        u.paintUndo = paintUndo;
        u.ctl = ctl;
    }

    private void loadUi(UState u) {
        state = u.state;
        helpReturn = u.helpReturn;
        cursor = u.cursor;
        helpPage = u.helpPage;
        gamepadMode = u.gamepadMode;
        aim = u.aim;
        rUp = u.rUp;
        rDown = u.rDown;
        rLeft = u.rLeft;
        rRight = u.rRight;
        rBreak = u.rBreak;
        playHeld = u.playHeld;
        okPending = u.okPending;
        okDownTime = u.okDownTime;
        gA = u.gA;
        gB = u.gB;
        gR2 = u.gR2;
        gL2 = u.gL2;
        dUp = u.dUp;
        dDown = u.dDown;
        lx = u.lx;
        ly = u.ly;
        rx = u.rx;
        ry = u.ry;
        lt = u.lt;
        rt = u.rt;
        ltWas = u.ltWas;
        navX = u.navX;
        navY = u.navY;
        invTab = u.invTab;
        invOnTabs = u.invOnTabs;
        invCursor = u.invCursor;
        heldSlot = u.heldSlot;
        craftCursor = u.craftCursor;
        paletteCursor = u.paletteCursor;
        quickCursor = u.quickCursor;
        ctSection = u.ctSection;
        ctCursor = u.ctCursor;
        craftCache = u.craftCache;
        toast = u.toast;
        toastTime = u.toastTime;
        remapStep = u.remapStep;
        remapReturn = u.remapReturn;
        listKind = u.listKind;
        listReturn = u.listReturn;
        optPage = u.optPage;
        signBuf = u.signBuf;
        craftCat = u.craftCat;
        bookPage = u.bookPage;
        photoSel = u.photoSel;
        photoFull = u.photoFull;
        paintColor = u.paintColor;
        paintLast = u.paintLast;
        paintPen = u.paintPen;
        paintUndo = u.paintUndo;
        ctl = u.ctl;
    }

    private void bindUi(int i) {
        if (i == ucur) return;
        storeUi(us[ucur]);
        loadUi(us[i]);
        ucur = i;
    }

    /** Liga interface e jogo ao jogador i. */
    private void bindPlayer(int i) {
        bindUi(i);
        if (game != null) game.bind(i);
    }

    public boolean coop() { return game != null && game.players > 1; }

    /** Jogador que esta ligado agora (para testes). */
    public int boundPlayer() { return ucur; }

    /** Estado de tela do jogador i (para testes). */
    public int stateOf(int i) {
        return i == ucur ? state : us[i].state;
    }

    /**
     * Quem recebe a entrada: 0 ou 1; -1 = ignorar; -2 = controle novo que pode entrar como jogador 2.
     */
    private int route(int dev, boolean pad) {
        if (!pad || dev == DEV_ANY) return 0;
        if (dev == padDev[0]) return 0;
        if (coop() && dev == padDev[1]) return 1;
        if (padDev[0] == NO_DEV || !plat.deviceConnected(padDev[0])) {
            padDev[0] = dev;
            return 0;
        }
        if (game == null || state == LOADING || state == REMAP) return 0; // menus: qualquer controle navega
        if (coop()) {
            if (padDev[1] == NO_DEV || !plat.deviceConnected(padDev[1])) {
                padDev[1] = dev;
                return 1;
            }
            return -1;
        }
        return -2;
    }

    private void join(int dev) {
        if (game == null || state == LOADING || game.players > 1) return;
        padDev[1] = dev;
        game.addPlayer();
        us[1] = new UState();
        click();
    }

    private void dropPlayer2() {
        if (game == null) return;
        int was = ucur;
        bindPlayer(0);
        game.removePlayer();
        padDev[1] = NO_DEV;
        if (was == 1) showToast("Jogador 2 saiu");
    }

    /** Sai para o menu principal (os dois jogadores). */
    private void exitToMain() {
        if (game != null) {
            bindPlayer(0);
            game.save();
            if (!game.parkour && !game.damaged) Saves.backup(worldDir(game.mode));
        }
        photo = false;
        bindPlayer(0);
        game = null;
        us[1] = new UState();
        padDev[1] = NO_DEV;
        go(MAIN);
    }

    // ---------------------------------------------------------------- toque (celular)
    public static final int T_DOWN = 0, T_MOVE = 1, T_UP = 2, T_CANCEL = 3;
    public static final int H_MENU = 1, H_QUICK = 2, H_TAB = 3, H_SLOT = 4, H_CRAFT = 5, H_PAL = 6, H_CTTOP = 7,
            H_CTINV = 8, H_CLOSE = 9, H_HOT = 10, H_BTN = 11, H_SCROLL = 12, H_PANEL = 13, H_THROW = 14, H_SORT = 15, H_CAT = 16, H_BOOK = 17, H_PHOTO = 18, H_PAINT = 19, H_JAM = 20;
    public static final int B_JUMP = 0, B_DOWN = 1, B_FLY = 2, B_INV = 3, B_PAUSE = 4, B_USE = 5, B_BREAK = 6, B_CAM = 7, B_PICK = 8;
    private static final float LOOK_PER_PX = 0.0048f;
    /** true depois do primeiro toque na tela; qualquer botao/analogico volta ao modo controle. */
    public boolean touchMode;
    private final float[] hz = new float[4 * 420];
    private final int[] hcode = new int[200];
    private int hn;
    private int drawW = 1280, drawH = 720;
    private static final int MAXP = 10;
    private final int[] pKind = new int[MAXP], pCode = new int[MAXP];
    private final float[] pSX = new float[MAXP], pSY = new float[MAXP], pLX = new float[MAXP], pLY = new float[MAXP], pT = new float[MAXP];
    private final boolean[] pMoved = new boolean[MAXP];
    private int joyId = -1;
    private float joyX, joyY, joyDX, joyDY, scrollAcc;
    private boolean tJump, tDown, tBreak;

    public Ui(Platform plat, Renderer renderer) {
        this.plat = plat;
        this.renderer = renderer;
        defaultPad();
        Records.setDir(plat.dataDir());
        loadSettings();
        renderer.radius = DIST[distIdx];
        renderer.setLooks(looks[0], looks[1]);
        if (palette == null) {
            int n = 0;
            int[] tmp = new int[1024];
            for (int i = 1; i < Blocks.COUNT; i++)
                if (Items.placeable(i) && i != Blocks.CHECKPOINT && i != Blocks.GOAL) tmp[n++] = i;
            for (int i = Items.STICK; i <= Items.LAST; i++) if (Items.valid(i)) tmp[n++] = i;
            for (int i = Items.MASK; i <= Items.LAST_HI; i++) tmp[n++] = i;
            for (int i = Items.FIRST_40; i <= Items.LAST_40; i++) tmp[n++] = i;
            palette = new int[n];
            System.arraycopy(tmp, 0, palette, 0, n);
        }
    }

    public void setDistance(int idx) {
        distIdx = Math.max(0, Math.min(DIST.length - 1, idx));
        autoDrop = 0;
        renderer.radius = DIST[distIdx];
    }

    private boolean musicOn = true, soundsOn = true;
    // ---------------------------------------------------------------- 4.0
    /** Volumes em quartos (0 = desligado). */
    private int musicVol = 4, soundVol = 4;
    private static final int[] LINES = {540, 720, 1080};
    /** Linhas de resolucao do 3D (a Activity aplica) e medidor de fluidez. */
    public volatile int resLines = 720;
    public boolean fpsOn;
    private float fpsAcc, fpsShown;
    private int fpsN;
    private long fpsLast;

    private static String vol(int v) { return v == 0 ? "desligado" : v * 25 + "%"; }

    private void setAudio() {
        audio.musicOn = musicOn;
        audio.soundsOn = soundsOn;
        audio.musicVol = musicVol / 4f;
        audio.sfxVol = soundVol / 4f;
        audio.disc = game == null || !soundsOn ? 0 : game.discNow;
        audio.discVol = game == null ? 0 : game.discVol;
    }

    private void fpsTick() {
        long now = System.nanoTime();
        if (fpsLast != 0) {
            fpsAcc += (now - fpsLast) / 1e9f;
            if (++fpsN >= 20) {
                fpsShown = fpsN / fpsAcc;
                fpsAcc = fpsN = 0;
            }
        }
        fpsLast = now;
    }

    // ---- mundo de um aparelho para outro
    private WorldShare share;
    private boolean receiving, pinning;
    private String shareHost = "";

    public WorldShare shareTest() { return share; }

    private void openShare(boolean get) {
        closeShare();
        share = new WorldShare();
        receiving = get;
        if (get) share.search();
        else share.send(slotDir(), slotLabel[worldSlot]);
        go(SHARE);
    }

    private void closeShare() {
        if (share != null) share.close();
        share = null;
    }

    private String[] shareItems() {
        if (share == null || !receiving) return new String[]{share != null && share.state == WorldShare.DONE ? "Voltar" : "Cancelar"};
        if (share.state == WorldShare.BUSY) return new String[]{"Cancelar"};
        if (share.state == WorldShare.DONE) return new String[]{"Ver os mundos"};
        if (share.searching) return new String[]{"Cancelar"};
        synchronized (share.found) {
            int n = Math.min(8, share.found.size());
            String[] r = new String[n + 2];
            for (int i = 0; i < n; i++) r[i] = share.found.get(i)[1];
            r[n] = "Procurar de novo";
            r[n + 1] = "Voltar";
            return r;
        }
    }

    private void shareSelect() {
        String[] it = shareItems();
        String t = it[Math.min(cursor, it.length - 1)];
        if (t.equals("Procurar de novo")) {
            share.search();
            cursor = 0;
        } else if (cursor < it.length - 2) {
            shareHost = share.found.get(cursor)[0];
            pinning = true;
            signBuf = "";
            state = SIGNKB;
            cursor = Math.max(0, KB_CHARS.indexOf('1'));
        } else back();
    }

    private void drawShare(Painter p, float s) {
        drawTitle(p, s);
        float W = p.width(), H = p.height();
        String m = share == null ? "" : share.msg;
        boolean code = !receiving && share != null && share.state == WorldShare.WAITING;
        if (code) {
            p.text("No outro aparelho: escolha o modo > Trazer mundo de outro aparelho", W / 2, H * 0.44f, 24 * s, TEXT, 1);
            p.text("Os dois precisam estar no mesmo Wi-Fi", W / 2, H * 0.44f + 32 * s, 20 * s, DIM, 1);
            p.text("Código:  " + share.pin, W / 2, H * 0.6f, 60 * s, ACCENT, 1);
        }
        drawMenu(p, s, m, shareItems(), code ? H * 0.68f : H * 0.45f);
    }

    // ---- placar da 4.0
    /** Nomes dos bichos flutuando em cima deles. */
    private void drawNames(Painter p, float s) {
        Game g = game;
        float[] v = renderer.viewVp[g.cur];
        double[] c = renderer.viewCam[g.cur];
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            if (m.name.length() == 0) continue;
            String nm = m.friend() == 0 ? m.name : m.name + " " + "♥♥♥".substring(0, m.friend());
            double dx = m.x - c[0], dy = m.y + (m.type == Mob.GIRAFFE ? 3.7 : m.h) + 0.45 - c[1], dz = m.z - c[2], d = dx * dx + dy * dy + dz * dz;
            if (d > 14 * 14) continue;
            double w = v[3] * dx + v[7] * dy + v[11] * dz + v[15];
            if (w < 0.3) continue;
            float x = (float) ((v[0] * dx + v[4] * dy + v[8] * dz + v[12]) / w * 0.5 + 0.5) * p.width();
            float y = (float) (0.5 - (v[1] * dx + v[5] * dy + v[9] * dz + v[13]) / w * 0.5) * p.height();
            float f = (float) Math.max(14, Math.min(26, 90 / Math.sqrt(d))) * s, tw = p.textWidth(nm, f) + 12 * s;
            if (x < -tw || x > p.width() + tw || y < 0 || y > p.height()) continue;
            p.rect(x - tw / 2, y - f, tw, f * 1.35f, 0x80000000);
            p.text(nm, x, y, f, m.happy >= 40 ? 0xFFFFE08A : TEXT, 1);
        }
    }

    private void drawHud40(Painter p, float s) {
        Game g = game;
        int W = p.width(), H = p.height();
        if (state == PLAY) drawNames(p, s);
        if (fpsOn && g.cur == 0) {
            String t = Math.round(fpsShown) + " quadros/s  ·  " + resLines + " linhas  ·  distância " + (renderer.radius * 16);
            float w = p.textWidth(t, 16 * s) + 16 * s;
            p.rect(W / 2f - w / 2, 4 * s, w, 24 * s, 0x90000000);
            p.text(t, W / 2f, 22 * s, 16 * s, fpsShown >= 40 ? 0xFF9BE88A : fpsShown >= 24 ? ACCENT : 0xFFFF8070, 1);
        }
        if (state != PLAY) return;
        MiniGames mg = g.mini;
        String fair = mg.on() ? null : g.trials.on() ? g.trials.status(g.cur) : g.fair.status(g.cur) != null ? g.fair.status(g.cur)
                : g.lands.whaleText(g.cur) != null ? g.lands.whaleText(g.cur) : balloonText(g);
        if (fair != null) {
            float fs = 22 * s, w = p.textWidth(fair, fs) + 32 * s;
            if (w > W * 0.9f) { fs *= W * 0.9f / w; w = W * 0.9f; }
            float y0 = free(W / 2f - w / 2, 34 * s, w, 34 * s, 4 * s);
            p.rect(W / 2f - w / 2, y0, w, 34 * s, 0xB0102030);
            p.text(fair, W / 2f, y0 + 24 * s, fs, TEXT, 1);
        }
        if (g.fair.busy()) return;
        rideHint(p, s, g);
        if (g.trials.on()) {
            Trials t = g.trials;
            double[] q = t.target(g.cur);
            if (t.locked()) {
                int c = (int) t.count;
                p.text(c > 0 ? String.valueOf(c) : "JÁ!", W / 2f, H * 0.6f, 90 * s, ACCENT, 1);
            } else if (t.kind == Trials.DEFENCE && t.pause > 4) fit1(p, t.wave == 0 ? "Não deixe os monstros quebrarem o cristal. Você pode construir muros!" : "Descanse, coma e arrume os muros", W / 2f, H * 0.6f, 24 * s, W * 0.9f, ACCENT);
            if (q != null && (t.kind == Trials.RINGS || Math.hypot(q[0] - g.p.x, q[2] - g.p.z) > 7)) pointer(p, s, t.kind == Trials.RINGS ? "Argola" : "Cristal", q[0], q[2], ACCENT, 100 * s);
        } else if (mg.on()) {
            String t = MiniGames.NAME[mg.kind] + "   ·   " + mg.status(g.cur);
            float w = p.textWidth(t, 22 * s) + 32 * s;
            float y0 = free(W / 2f - w / 2, 34 * s, w, 34 * s, 4 * s);
            p.rect(W / 2f - w / 2, y0, w, 34 * s, 0xB0102030);
            p.text(t, W / 2f, y0 + 24 * s, 22 * s, TEXT, 1);
            if (mg.count > 0) {
                int c = (int) mg.count;
                p.text(c > 0 ? String.valueOf(c) : "JÁ!", W / 2f, H * 0.6f, 90 * s, ACCENT, 1);
                p.text(mg.kind >= MiniGames.HIDE ? mg.extra.hint() : mg.kind == MiniGames.RACE ? "Passe pelos portões amarelos, em ordem" : mg.kind == MiniGames.SNOW
                        ? "Usar ou golpear joga bolas de neve sem gastar" : "Procure os baús escondidos: o placar diz quente ou frio",
                        W / 2f, H * 0.6f + 36 * s, 22 * s, TEXT, 1);
            }
            double[] q = mg.target(g.cur);
            if (mg.kind == MiniGames.PETS && mg.count <= 0) {
                // barra do ritmo: verde no meio
                float bw = 420 * s, bx = (W - bw) / 2, by = H * 0.74f, mk = mg.extra.marker(g.cur);
                p.rect(bx, by, bw, 26 * s, 0xC0202838);
                p.rect(bx + bw * 0.35f, by, bw * 0.3f, 26 * s, 0xFF50C060);
                p.rect(bx + bw * mk - 5 * s, by - 6 * s, 10 * s, 38 * s, 0xFFFFFFFF);
                int lh = mg.extra.lastHit(g.cur);
                if (lh != 0) p.text(lh > 0 ? "Boa!" : "Fora do ritmo", W / 2f, by - 14 * s, 22 * s, lh > 0 ? 0xFF9BE88A : 0xFFFF8070, 1);
            }
            if (q != null) pointer(p, s, mg.kind >= MiniGames.HIDE ? mg.extra.targetName(g.cur) : "Portão", q[0], q[2], ACCENT, 100 * s);
        } else if (g.guide.pin[g.cur] != null) {
            Guide.Tip q = g.guide.pin[g.cur];
            note(p, s, q.text, 100 * s, 17 * s, 0x90203040, 0xFFC8F7A8);
            if (q.place != null) pointer(p, s, q.place, q.x, q.z, 0xFFC8F7A8, 88 * s);
        } else if (g.story != null && g.story.goal() != null) {
            note(p, s, "História: " + g.story.goal(), 100 * s, 17 * s, 0x90203040, 0xFFBFE4FF);
            if (g.story.hasTarget()) pointer(p, s, "História", g.story.tx + 0.5, g.story.tz + 0.5, 0xFFBFE4FF, 88 * s);
        }
        if (g.pasting && g.cur == g.pasteBy) {
            String t = touchMode ? "Usar: colar  ·  Quebrar: girar  ·  Voltar: sair" : gamepadMode ? "L2: colar  ·  R2: girar  ·  Bola: sair"
                    : "OK: colar  ·  segure OK: girar  ·  Voltar: sair";
            float w = p.textWidth(t, 22 * s) + 32 * s;
            p.rect(W / 2f - w / 2, H * 0.7f - 24 * s, w, 34 * s, 0xB0104020);
            p.text(t, W / 2f, H * 0.7f, 22 * s, TEXT, 1);
        }
    }

    private static void fit1(Painter p, String t, float x, float y, float fs, float max, int col) {
        float w = p.textWidth(t, fs);
        p.text(t, x, y, w > max ? fs * max / w : fs, col, 1);
    }

    /** 4.6: altura do balao e quanto falta para a ilha marcada mais perto. */
    private String balloonText(Game g) {
        Mob v = g.ridingBoat();
        if (v == null || v.type != Mob.BALLOON) return null;
        int h = (int) Math.floor(g.p.y);
        Game.Mark best = null;
        double bd = 1e9;
        for (Game.Mark m : g.marks) {
            if (!m.show || !g.markHere(m) || !(m.name.startsWith("Ilha") || m.name.startsWith("Arquip"))) continue;
            double d = Math.hypot(m.x + 0.5 - g.p.x, m.z + 0.5 - g.p.z);
            if (d < bd) { bd = d; best = m; }
        }
        if (best == null) return "Balão   ·   altura " + h;
        int up = best.y + 3 - h;
        return "Altura " + h + "   ·   " + best.name + " a " + (int) bd + " blocos   ·   "
                + (bd < 8 ? up < -2 ? "▼ desça devagar" : up > 2 ? "▲ suba " + up : "pode pousar" : up > 0 ? "▲ suba mais " + up : "altura boa, siga a seta");
    }

    /** 4.6: botoes do veiculo nos primeiros segundos de cada viagem. */
    private final Mob[] rideOf = new Mob[2];
    private final float[] rideAt = new float[2];

    private void rideHint(Painter p, float s, Game g) {
        Mob v = g.ridingBoat();
        int j = g.cur;
        if (v != rideOf[j]) {
            rideOf[j] = v;
            rideAt[j] = time;
            if (v != null && v.carrier()) aim = false; // no controle remoto: embarcou, ja pode andar
        }
        if (v == null || time - rideAt[j] > 12) return;
        boolean pad = gamepadMode;
        String t;
        if (v.rider != j) t = touchMode ? "De carona  ·  Descer: sai no chão" : pad ? "De carona  ·  Bola: sai no chão" : "De carona  ·  OK: sai no chão";
        else if (v.type == Mob.BALLOON) t = (touchMode ? "Segure Pular: sobe  ·  Descer: desce" : pad ? "Segure X: sobe  ·  Bola: desce" : "Segure ▶❚❚: sobe  ·  olhe para baixo (OK, ▼) e ande: desce")
                + (v.mini ? "  ·  passe por dentro das argolas" : "  ·  solte: fica parado  ·  " + (touchMode ? "Descer" : pad ? "Bola" : "OK") + " no chão: sai");
        else if (v.type == Mob.CAR) t = touchMode ? "Andar: dirige  ·  Pular: salta  ·  Descer: sai" : pad ? "Analógico: dirige  ·  X: salta  ·  Bola: sai" : "▲ ▼: dirige  ·  OK: sai";
        else if (v.type == Mob.SUBMARINE) t = touchMode ? "Pular: sobe  ·  Descer: desce  ·  Usar: sai" : pad ? "X: sobe  ·  Bola: desce  ·  L2: sai" : "▶❚❚: sobe  ·  olhe para baixo (OK, ▼) e ande: desce  ·  OK duas vezes: sai";
        else return;
        int W = p.width(), H = p.height();
        float fs = 21 * s, w = p.textWidth(t, fs) + 30 * s;
        if (w > W * 0.94f) { fs *= W * 0.94f / w; w = W * 0.94f; }
        p.rect((W - w) / 2, H * 0.7f - 25 * s, w, 36 * s, 0xB0102030);
        p.text(t, W / 2f, H * 0.7f, fs, TEXT, 1);
    }

    /** Etiqueta na direcao de um lugar; de costas, uma seta na borda. */
    // ---- 4.5: cada aviso do placar pega um lugar livre, para nada ficar em cima de nada
    private final java.util.ArrayList<float[]> used = new java.util.ArrayList<float[]>();

    private void reserve(float x, float y, float w, float h) { used.add(new float[]{x, y, w, h}); }

    /** Primeira altura livre a partir de y para uma caixa; ja reserva o lugar. */
    private float free(float x, float y, float w, float h, float gap) {
        for (int k = 0; k < 40; k++) {
            float ny = y;
            for (float[] b : used) if (x < b[0] + b[2] + gap && x + w + gap > b[0] && y < b[1] + b[3] + gap && y + h + gap > b[1]) ny = Math.max(ny, b[1] + b[3] + gap);
            if (ny <= y) break;
            y = ny + 0.5f;
        }
        reserve(x, y, w, h);
        return y;
    }

    /** Largura que sobra a esquerda do minimapa (e da seta do amigo). */
    private float leftRoom(Painter p, float s) { return p.width() - (minimapOn ? 200 : 110) * s; }

    /** Etiqueta encostada a esquerda; encolhe a letra se nao couber. */
    private void note(Painter p, float s, String t, float y, float fs, int back, int col) {
        float max = Math.min(leftRoom(p, s), p.width() * 0.7f) - 60 * s, w = p.textWidth(t, fs);
        if (w > max) { fs = Math.max(fs * 0.72f, fs * max / w); w = p.textWidth(t, fs); }
        String cut = t;
        while (w > max && cut.length() > 8) { cut = cut.substring(0, cut.length() - 2); w = p.textWidth(cut + "…", fs); }
        if (cut != t) t = cut + "…";
        float h = fs * 1.6f;
        y = free(24 * s, y, w + 24 * s, h, 4 * s);
        p.rect(24 * s, y, w + 24 * s, h, back);
        p.text(t, 36 * s, y + h * 0.72f, fs, col, 0);
    }

    private float miniY(float W, float s) { return (W < 900 * s ? 146 : touchMode ? 106 : 34) * s; }

    /** Lugares fixos do placar, antes de qualquer aviso. */
    private void startHud(Painter p, float s) {
        used.clear();
        int W = p.width(), H = p.height(), held = game.selectedItem();
        reserve(W / 2f - 30 * s, H / 2f - 26 * s, 60 * s, 60 * s);
        reserve(W / 2f - 290 * s, H - 170 * s, 580 * s, 170 * s);
        if (held == Items.MAP) reserve(W - 265 * s, 20 * s, 265 * s, 290 * s);
        else if (held == Items.CLOCK || held == Items.COMPASS) reserve(W - 250 * s, 30 * s, 250 * s, 160 * s);
        else if (minimapOn && state == PLAY) reserve(W - 154 * s, miniY(W, s) - 22 * s, 154 * s, 156 * s);
        if (coop() && !game.parkour && game.mini.kind != MiniGames.HIDE) {
            float[] c = partnerAt(p, s);
            reserve(c[0] - 44 * s, c[1] - 34 * s, 88 * s, 92 * s);
        }
        if (state == PLAY && game.messageTime > 0 && game.message.length() > 0) reserve(W * 0.12f, H * 0.32f - 34 * s, W * 0.76f, 46 * s);
    }

    /** Centro da bussola do amigo: ao lado do minimapa. */
    private float[] partnerAt(Painter p, float s) {
        int W = p.width(), held = game.selectedItem();
        if (held == Items.MAP) return new float[]{W - 310 * s, 66 * s};
        if (held == Items.CLOCK || held == Items.COMPASS) return new float[]{W - 295 * s, 66 * s};
        return minimapOn && state == PLAY ? new float[]{W - 200 * s, miniY(W, s) + 32 * s} : new float[]{W - 70 * s, 100 * s};
    }

    private void drawEnding(Painter p, float s) {
        float t = game.story.endT;
        if (t <= 0) return;
        int W = p.width(), H = p.height();
        float a = Math.min(1, Math.min(t / 1.5f, (16 - t) / 1.5f)), q = Math.min(s, H / 420f);
        int al = (int) (a * 255);
        p.rect(0, H * 0.2f, W, 210 * q, (int) (a * 190) << 24 | 0x0A1030);
        p.text("O Farol das Três Terras está aceso!", W / 2f, H * 0.2f + 62 * q, 40 * q, al << 24 | 0xFFE08A, 1);
        String l = t > 10.5f ? "O vento do céu, a lente do mar e a brasa do vulcão" : t > 5.5f ? "agora brilham juntos sobre o mundo de vocês." : "FIM... e a aventura continua!";
        p.text(l, W / 2f, H * 0.2f + 118 * q, 27 * q, al << 24 | 0xFFFFFF, 1);
        p.text(players2() ? Records.PLAYER[0] + "  e  " + Records.PLAYER[1] : Records.PLAYER[0], W / 2f, H * 0.2f + 168 * q, 24 * q, al << 24 | 0xBFE4FF, 1);
    }

    private boolean players2() { return game.players > 1; }

    private void pointer(Painter p, float s, String name, double x, double z, int col, float y) {
        Game g = game;
        int W = p.width(), H = p.height();
        double dx = x - g.p.x, dz = z - g.p.z, d = Math.sqrt(dx * dx + dz * dz);
        double f = -Math.sin(g.p.yaw) * dx - Math.cos(g.p.yaw) * dz, r = Math.cos(g.p.yaw) * dx - Math.sin(g.p.yaw) * dz;
        String t = name + " " + (int) d + "m";
        float sx = f > d * 0.2 ? (float) (W / 2f + r / f * (H / 2f) / Math.tan(Math.toRadians(renderer.fovY / 2))) : r > 0 ? W : 0;
        if (sx >= W * 0.93f) t += " ▶";
        else if (sx <= W * 0.07f) t = "◀ " + t;
        float w = p.textWidth(t, 18 * s) + 14 * s;
        sx = Math.max(w / 2 + 8 * s, Math.min(W - w / 2 - 8 * s, sx));
        y = free(sx - w / 2, y - 18 * s, w, 25 * s, 3 * s) + 18 * s;
        if (y > H * 0.62f) return; // sem lugar: melhor nao mostrar do que embolar
        p.rect(sx - w / 2, y - 18 * s, w, 25 * s, 0x90000000);
        p.text(t, sx, y, 18 * s, col, 1);
    }


    private void defaultPad() {
        padMap.clear();
        padMap.put(AK_A, G_A);
        padMap.put(AK_B, G_B);
        padMap.put(AK_X, G_X);
        padMap.put(AK_Y, G_Y);
        padMap.put(AK_L1, G_L1);
        padMap.put(AK_R1, G_R1);
        padMap.put(AK_L2, G_L2);
        padMap.put(AK_R2, G_R2);
        padMap.put(AK_START, G_START);
        padMap.put(AK_MENU, G_START);
        padMap.put(AK_SELECT, G_SELECT);
        padMap.put(AK_THUMBR, G_R3);
        padMap.put(AK_THUMBL, G_L3);
        padMap.put(AK_BACK, G_B);
    }

    private File settingsFile() { return new File(plat.dataDir(), "config.txt"); }

    /** Completos: sombra suave, nuvens, ondas e particulas. Leves: desliga tudo isso. */
    private void setGraphics(boolean full) {
        if (Renderer.fancy == full) return;
        Renderer.fancy = full;
        Mesher.smooth = full;
        Mesher.foam = full;
        Game.particlesOn = full;
        renderer.requestRemesh();
    }

    private void loadSettings() {
        File f = settingsFile();
        if (!f.exists()) return;
        BufferedReader r = null;
        try {
            r = new BufferedReader(new FileReader(f));
            String line;
            HashMap<Integer, Integer> pad = new HashMap<Integer, Integer>();
            while ((line = r.readLine()) != null) {
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                String k = line.substring(0, eq), v = line.substring(eq + 1);
                if (k.equals("dist")) setDistance(Integer.parseInt(v));
                else if (k.equals("graficos")) setGraphics(v.equals("1"));
                else if (k.equals("personagem1")) looks[0] = Look.decode(v, looks[0]);
                else if (k.equals("personagem2")) looks[1] = Look.decode(v, looks[1]);
                else if (k.equals("musica")) { musicOn = v.equals("1"); if (!musicOn) musicVol = 0; }
                else if (k.equals("sons")) { soundsOn = v.equals("1"); if (!soundsOn) soundVol = 0; }
                else if (k.equals("volmusica")) { musicVol = Math.max(0, Math.min(4, Integer.parseInt(v))); musicOn = musicVol > 0; }
                else if (k.equals("volsons")) { soundVol = Math.max(0, Math.min(4, Integer.parseInt(v))); soundsOn = soundVol > 0; }
                else if (k.equals("linhas")) { int q = Integer.parseInt(v); for (int l : LINES) if (l == q) resLines = l; }
                else if (k.equals("dividir")) sideBySide = v.equals("1");
                else if (k.equals("ceu")) Renderer.softSky = v.equals("1");
                else if (k.equals("camcalma")) Fair.calm = v.equals("1");
                else if (k.equals("chuva")) Game.rainOpt = Math.max(0, Math.min(2, Integer.parseInt(v)));
                else if (k.equals("nome1") || k.equals("nome2")) { if (v.trim().length() > 0) Records.PLAYER[k.charAt(4) - '1'] = v.trim(); }
                else if (k.equals("festa")) partyOpt = Math.max(0, Math.min(Party.OPTION.length - 1, Integer.parseInt(v)));
                else if (k.equals("medidor")) fpsOn = v.equals("1");
                else if (k.equals("minimapa")) minimapOn = v.equals("1");
                else if (k.equals("distauto")) autoDist = v.equals("1");
                else if (k.equals("vibracao")) rumbleOn = v.equals("1");
                else if (k.equals("dicas")) tipsOn = v.equals("1");
                else if (k.equals("sombras")) Mesher.shadows = Math.max(0, Math.min(2, Integer.parseInt(v)));
                else if (k.equals("estacoes")) seasonsOn = v.equals("1");
                else if (k.equals("visao")) Renderer.fovKick = v.equals("1");
                else if (k.equals("placar")) hudIdx = Math.max(0, Math.min(HUD_SCALE.length - 1, Integer.parseInt(v)));
                else if (k.equals("balanco")) Renderer.bobOn = v.equals("1");
                else if (k.equals("contraste")) { TexHi.contrast = v.equals("1"); if (TexHi.contrast) renderer.rebuildAtlas(); }
                else if (k.startsWith("pad.")) pad.put(Integer.parseInt(k.substring(4)), Integer.parseInt(v));
            }
            if (!pad.isEmpty()) {
                padMap.clear();
                padMap.putAll(pad);
                // ajustes de versoes antigas: R3 passou a copiar o bloco no Criativo
                Integer r3 = padMap.get(AK_THUMBR);
                if (r3 == null || r3 == G_SELECT) padMap.put(AK_THUMBR, G_R3);
            }
        } catch (Exception e) {
            // configuracao corrompida: fica com o padrao
        } finally {
            if (r != null) try { r.close(); } catch (IOException ignored) { }
        }
    }

    private void saveSettings() {
        FileWriter w = null;
        try {
            plat.dataDir().mkdirs();
            w = new FileWriter(settingsFile());
            w.write("dist=" + distIdx + "\n");
            w.write("graficos=" + (Renderer.fancy ? 1 : 0) + "\n");
            w.write("personagem1=" + looks[0].encode() + "\n");
            w.write("personagem2=" + looks[1].encode() + "\n");
            w.write("musica=" + (musicOn ? 1 : 0) + "\n");
            w.write("sons=" + (soundsOn ? 1 : 0) + "\n");
            w.write("volmusica=" + musicVol + "\n");
            w.write("volsons=" + soundVol + "\n");
            w.write("linhas=" + resLines + "\n");
            w.write("ceu=" + (Renderer.softSky ? 1 : 0) + "\n");
            w.write("camcalma=" + (Fair.calm ? 1 : 0) + "\n");
            w.write("chuva=" + Game.rainOpt + "\n");
            w.write("dividir=" + (sideBySide ? 1 : 0) + "\n");
            w.write("nome1=" + Records.PLAYER[0] + "\nnome2=" + Records.PLAYER[1] + "\n");
            w.write("festa=" + partyOpt + "\n");
            w.write("medidor=" + (fpsOn ? 1 : 0) + "\n");
            w.write("minimapa=" + (minimapOn ? 1 : 0) + "\n");
            w.write("distauto=" + (autoDist ? 1 : 0) + "\n");
            w.write("vibracao=" + (rumbleOn ? 1 : 0) + "\n");
            w.write("dicas=" + (tipsOn ? 1 : 0) + "\n");
            w.write("sombras=" + Mesher.shadows + "\n");
            w.write("estacoes=" + (seasonsOn ? 1 : 0) + "\n");
            w.write("visao=" + (Renderer.fovKick ? 1 : 0) + "\n");
            w.write("placar=" + hudIdx + "\n");
            w.write("balanco=" + (Renderer.bobOn ? 1 : 0) + "\n");
            w.write("contraste=" + (TexHi.contrast ? 1 : 0) + "\n");
            for (Map.Entry<Integer, Integer> e : padMap.entrySet()) w.write("pad." + e.getKey() + "=" + e.getValue() + "\n");
        } catch (IOException e) {
            // sem salvar: segue com a configuracao em memoria
        } finally {
            if (w != null) try { w.close(); } catch (IOException ignored) { }
        }
    }

    /** Botao de gamepad com o codigo bruto do Android (traduzido pelo mapa configuravel). */
    public void onPadButton(int androidKey, boolean down) { onPadButton(DEV_ANY, androidKey, down); }

    public void onPadButton(int dev, int androidKey, boolean down) {
        int who = route(dev, true);
        if (who == -2) {
            Integer g = padMap.get(androidKey);
            if (down && g != null && (g == G_A || g == G_START)) join(dev);
            return;
        }
        if (who < 0) return;
        bindPlayer(who);
        try {
            padButton(androidKey, down);
        } finally {
            bindPlayer(0);
        }
    }

    private void padButton(int androidKey, boolean down) {
        if (state == REMAP) {
            if (!down) return;
            remapNew.put(androidKey, REMAP_ACTIONS[remapStep]);
            click();
            remapStep++;
            if (remapStep >= REMAP_ACTIONS.length) {
                padMap.clear();
                padMap.putAll(remapNew);
                // Bola costuma chegar tambem como Voltar
                if (!padMap.containsKey(AK_BACK)) padMap.put(AK_BACK, G_B);
                saveSettings();
                state = remapReturn;
                cursor = 0;
                showToast("Controle configurado!");
            }
            return;
        }
        Integer g = padMap.get(androidKey);
        // R3 troca a camera mesmo com um mapa de botoes antigo salvo
        if (g == null && androidKey == AK_THUMBR) g = G_SELECT;
        if (g == null && androidKey == AK_THUMBL) g = G_L3;
        if (g != null) key(g, down, true);
    }

    private void startRemap() {
        remapReturn = state;
        remapStep = 0;
        remapNew.clear();
        state = REMAP;
    }

    private void click() {
        if (audio != null) audio.play(Audio.CLICK);
    }

    /** Usado nos testes: posiciona o cursor no item que comeca com o texto. */
    public static boolean oresContrast() { return TexHi.contrast; }

    public boolean point(String prefix) {
        String[] it = items();
        for (int i = 0; i < it.length; i++)
            if (it[i].startsWith(prefix)) {
                cursor = i;
                return true;
            }
        return false;
    }

    public int distanceIndex() { return distIdx; }

    public void invCursorTest(int i) { invTab = 0; invOnTabs = false; heldSlot = -1; invCursor = i; }

    // ================================================================ entrada
    public void onKey(int code, boolean down, boolean fromGamepad) { onKey(code, down, fromGamepad, DEV_ANY); }

    public void onKey(int code, boolean down, boolean fromGamepad, int dev) {
        int who = route(dev, fromGamepad);
        if (who < 0) return;
        bindPlayer(who);
        try {
            key(code, down, fromGamepad);
        } finally {
            bindPlayer(0);
        }
    }

    private void key(int code, boolean down, boolean fromGamepad) {
        if (down) {
            gamepadMode = fromGamepad;
            // o Voltar do celular nao tira do modo toque
            if (code != K_BACK || fromGamepad) touchMode = false;
        }
        if (state == PLAY) {
            playKey(code, down, fromGamepad);
            return;
        }
        if (!down) return;
        int nav = 0;
        switch (code) {
            case K_UP: case K_DOWN: case K_LEFT: case K_RIGHT: nav = code; break;
            case K_OK: case G_A: nav = K_OK; break;
            case K_BACK: case G_B: case G_START: nav = K_BACK; break;
            case K_MENU: case G_X: case G_SELECT: nav = K_MENU; break;
            case G_L1: case K_REW: nav = K_REW; break;
            case G_R1: case K_FF: nav = K_FF; break;
            case G_Y: nav = K_ALT; break;
            case G_L3: nav = K_SORT; break;       // na mochila: organizar
            case G_R2: nav = K_THROW; break;      // na mochila: jogar 1
            case G_L2: nav = K_THROW_ALL; break;  // na mochila: jogar a pilha
            default: return;
        }
        menuKey(nav);
    }

    public void onAxes(float lx, float ly, float rx, float ry, float lt, float rt) { onAxes(DEV_ANY, lx, ly, rx, ry, lt, rt); }

    public void onAxes(int dev, float lx, float ly, float rx, float ry, float lt, float rt) {
        int who = route(dev, true);
        if (who < 0) return;
        bindPlayer(who);
        try {
            axes(lx, ly, rx, ry, lt, rt);
        } finally {
            bindPlayer(0);
        }
    }

    private void axes(float lx, float ly, float rx, float ry, float lt, float rt) {
        this.lx = lx;
        this.ly = ly;
        this.rx = rx;
        this.ry = ry;
        this.lt = lt;
        this.rt = rt;
        if (Math.abs(lx) > 0.3f || Math.abs(ly) > 0.3f || Math.abs(rx) > 0.3f || Math.abs(ry) > 0.3f
                || lt > 0.3f || rt > 0.3f) {
            gamepadMode = true;
            touchMode = false;
        }
        if (state == INV || state == JAM) {
            boolean l = menuLt ? lt > 0.25f : lt > 0.6f, r = menuRt ? rt > 0.25f : rt > 0.6f;
            if (l && !menuLt) menuKey(K_THROW_ALL);
            if (r && !menuRt) menuKey(K_THROW);
            menuLt = l;
            menuRt = r;
        }
        if (state != PLAY) {
            int nx = lx > 0.6f ? 1 : (lx < -0.6f ? -1 : 0), ny = ly > 0.6f ? 1 : (ly < -0.6f ? -1 : 0);
            if (nx != navX && nx != 0) menuKey(nx > 0 ? K_RIGHT : K_LEFT);
            if (ny != navY && ny != 0) menuKey(ny > 0 ? K_DOWN : K_UP);
            navX = nx;
            navY = ny;
        }
    }

    private void releaseAll() {
        rUp = rDown = rLeft = rRight = rBreak = playHeld = okPending = false;
        gA = gB = gR2 = gL2 = dUp = dDown = false;
        ltWas = false;
        tJump = tDown = tBreak = false;
        joyId = -1;
        joyDX = joyDY = 0;
        for (int i = 0; i < MAXP; i++) pKind[i] = 0;
        ctl.reset();
    }

    private void go(int s) {
        if (state == PLAY && s != PLAY) releaseAll();
        state = s;
        cursor = 0;
    }

    private boolean okHeld, tUse;
    /** Segundos tombando antes de mostrar a tela de renascer. */
    public static final float DEATH_ANIM = 1.3f;

    private void playKey(int code, boolean down, boolean gp) {
        if (game == null) return;
        if (code == K_OK) okHeld = down;
        if (photo) {
            if (down && (code == G_R2 || code == G_X || code == K_OK)) photoShot = true;
            else if (down && (code == G_B || code == G_START || code == K_BACK || code == K_MENU)) {
                photo = false;
                releaseAll();
            } else if (code == G_A) gA = down;
            else if (code == G_SELECT && down) toggleCamera();
            else if (code == G_Y && down) ctl.toggleFly = true;
            else if (!gp && code == K_UP) rUp = down;
            else if (!gp && code == K_DOWN) rDown = down;
            else if (!gp && code == K_LEFT) rLeft = down;
            else if (!gp && code == K_RIGHT) rRight = down;
            return;
        }
        if (game.p.downT > 0 && code != G_START && !(code == K_BACK && gp)) {
            gB = gA = gR2 = gL2 = false;
            return;
        }
        if (gp) {
            switch (code) {
                case G_A: gA = down; break;
                case G_B:
                    if (down && game.pasting) {
                        game.pasting = false;
                        break;
                    }
                    gB = down;
                    break;
                case K_UP: // direcional p/ cima: expressoes (voando ou na agua, sobe)
                    if (down && !game.flying && !game.p.inWater && !game.parkour) openList(9, PLAY);
                    else dUp = down;
                    break;
                case K_DOWN: // direcional p/ baixo: toque joga 1, segurando joga o resto da pilha
                    dDown = down;
                    dDownT = 0;
                    dDownAll = false;
                    if (down) game.throwSelected();
                    break;
                case G_R2: gR2 = down; break;
                case G_L2: gL2 = down; break; // contado junto com o gatilho analogico
                case G_Y: if (down) ctl.toggleFly = true; break;
                case K_LEFT: case G_L1: if (down) game.selectSlot(game.selected - 1); break;
                case K_RIGHT: case G_R1: if (down) game.selectSlot(game.selected + 1); break;
                case G_X: case K_MENU: if (down && !game.parkour) openInv(); break;
                case G_SELECT: if (down) toggleCamera(); break;
                case G_R3: if (down) { if (game.creative) game.pickBlock(); else toggleCamera(); } break;
                case G_L3: if (down) ctl.sprintToggle = true; break;
                case G_START: case K_BACK: if (down) go(PAUSE); break;
                case K_OK: if (down) ctl.secondaryPresses++; break;
            }
            return;
        }
        switch (code) {
            case K_UP: rUp = down; break;
            case K_DOWN: rDown = down; break;
            case K_LEFT: rLeft = down; break;
            case K_RIGHT: rRight = down; break;
            case K_PLAY: playHeld = down; break;
            case K_REW: if (down) game.selectSlot(game.selected - 1); break;
            case K_FF: if (down) game.selectSlot(game.selected + 1); break;
            case K_MENU: if (down && !game.parkour) openInv(); break;
            case K_BACK:
                if (!down) break;
                if (game.pasting) {
                    game.pasting = false;
                    break;
                }
                if (touchMode) {
                    go(PAUSE);
                    break;
                }
                if (aim) {
                    aim = false;
                    rBreak = false;
                    okPending = false;
                } else {
                    go(QUICK);
                    quickCursor = game.selected;
                }
                break;
            case K_OK:
                if (game.parkour) {
                    playHeld = down;
                    break;
                }
                if (down) {
                    Mob ride = game.ridingBoat();
                    if (ride != null && ride.carrier()) {
                        // 4.6: no chao o OK sai do veiculo; no ar ou no mar ele liga e desliga a mira
                        if (ride.type == Mob.SUBMARINE ? aim : game.landed(ride)) ctl.secondaryPresses++;
                        else aim = !aim;
                        break;
                    }
                    if (!aim) {
                        aim = true;
                        break;
                    }
                    if (game.canUse()) {
                        okPending = true;
                        okDownTime = time;
                    } else rBreak = true;
                } else {
                    if (okPending) ctl.secondaryPresses++;
                    okPending = false;
                    rBreak = false;
                }
                break;
        }
    }

    private static float dz(float v) {
        if (Math.abs(v) < 0.18f) return 0;
        float s = (Math.abs(v) - 0.18f) / 0.82f;
        return v < 0 ? -s : s;
    }

    private void buildControls() {
        if (touchMode) {
            float R = 80 * drawH / 720f;
            float mx = 0, my = 0;
            if (joyId >= 0) {
                float len = (float) Math.sqrt(joyDX * joyDX + joyDY * joyDY);
                if (len > R * 0.15f) {
                    mx = Math.max(-1, Math.min(1, joyDX / R));
                    my = Math.max(-1, Math.min(1, joyDY / R));
                }
            }
            ctl.moveS = mx;
            ctl.moveF = -my;
            ctl.sprintHold = joyId >= 0 && joyDY < -R * 1.15f;
            ctl.lookX = ctl.lookY = 0;
            boolean hold = false;
            for (int i = 0; i < MAXP; i++)
                if (pKind[i] == 2 && !pMoved[i] && time - pT[i] > 0.3f) hold = true;
            ctl.jump = tJump;
            ctl.down = tDown;
            ctl.primary = tBreak || (hold && game != null && !game.parkour);
            ctl.useHold = tUse;
            ctl.flyAlongLook = false;
            return;
        }
        if (gamepadMode) {
            ctl.moveF = -dz(ly);
            ctl.moveS = dz(lx);
            float ax = dz(rx), ay = dz(-ry);
            ctl.lookX = ax * Math.abs(ax);
            ctl.lookY = ay * Math.abs(ay);
            ctl.jump = gA || dUp;
            ctl.down = gB;
            ctl.primary = gR2 || rt > 0.5f;
            ctl.useHold = gL2 || lt > 0.25f;
            ctl.aimAssist = true;
            // L2 chega como botao E como eixo analogico; unimos os dois e usamos
            // histerese para que um aperto conte uma unica vez
            boolean l = gL2 || (ltWas ? lt > 0.25f : lt > 0.6f);
            if (l && !ltWas) ctl.secondaryPresses++;
            ltWas = l;
            ctl.flyAlongLook = false;
        } else {
            int h = (rRight ? 1 : 0) - (rLeft ? 1 : 0), v = (rUp ? 1 : 0) - (rDown ? 1 : 0);
            if (aim) {
                ctl.moveF = 0;
                ctl.lookX = h * 0.5f;
                ctl.lookY = v * 0.55f;
            } else {
                ctl.moveF = v;
                ctl.lookX = h * 0.7f;
                ctl.lookY = 0;
            }
            ctl.moveS = 0;
            if (okPending && time - okDownTime > 0.35f) {
                okPending = false;
                rBreak = true;
            }
            ctl.primary = rBreak;
            ctl.useHold = okHeld;
            ctl.jump = playHeld;
            ctl.down = false;
            ctl.flyAlongLook = true;
        }
    }

    // ================================================================ toque
    private void hit(float x, float y, float w, float h, int type, int idx) {
        if (hn >= hcode.length) return;
        hz[hn * 4] = x;
        hz[hn * 4 + 1] = y;
        hz[hn * 4 + 2] = w;
        hz[hn * 4 + 3] = h;
        hcode[hn++] = type * 1000 + idx;
    }

    private int hitAt(float x, float y) {
        for (int i = hn - 1; i >= 0; i--) {
            float hx = hz[i * 4], hy = hz[i * 4 + 1];
            if (x >= hx && y >= hy && x < hx + hz[i * 4 + 2] && y < hy + hz[i * 4 + 3]) return hcode[i];
        }
        return -1;
    }

    /** Usado nos testes: centro da zona tocavel desenhada no ultimo quadro, ou null. */
    public float[] zoneCenter(int type, int idx) {
        int code = type * 1000 + idx;
        for (int i = hn - 1; i >= 0; i--)
            if (hcode[i] == code) return new float[]{hz[i * 4] + hz[i * 4 + 2] / 2, hz[i * 4 + 1] + hz[i * 4 + 3] / 2};
        return null;
    }

    /** Toque na tela, em pixels da camada de interface. id = ponteiro (dedo). */
    public void onTouch(int action, int id, float x, float y) {
        if (id < 0 || id >= MAXP) return;
        float s = drawH / 720f;
        if (action == T_DOWN) {
            if (!touchMode) {
                touchMode = true;
                aim = false;
                rBreak = okPending = false;
            }
            gamepadMode = false;
            pSX[id] = pLX[id] = x;
            pSY[id] = pLY[id] = y;
            pT[id] = time;
            pMoved[id] = false;
            scrollAcc = 0;
            int code = hitAt(x, y);
            pCode[id] = code;
            if (state == PLAY && game != null) {
                if (code >= 0) {
                    pKind[id] = 3;
                    touchButton(code, true);
                } else if (x < drawW * 0.42f && joyId < 0) {
                    pKind[id] = 1;
                    joyId = id;
                    joyX = x;
                    joyY = y;
                    joyDX = joyDY = 0;
                } else pKind[id] = 2;
            } else pKind[id] = 4;
            return;
        }
        int kind = pKind[id];
        if (kind == 0) return;
        if (action == T_MOVE) {
            float dx = x - pLX[id], dy = y - pLY[id];
            pLX[id] = x;
            pLY[id] = y;
            if (Math.abs(x - pSX[id]) > 14 * s || Math.abs(y - pSY[id]) > 14 * s) pMoved[id] = true;
            if (kind == 1) {
                float R = 80 * s;
                joyDX = x - joyX;
                joyDY = y - joyY;
                float len = (float) Math.sqrt(joyDX * joyDX + joyDY * joyDY);
                if (len > R) {
                    // a base acompanha o dedo
                    joyDX *= R / len;
                    joyDY *= R / len;
                    joyX = x - joyDX;
                    joyY = y - joyDY;
                }
            } else if (kind == 2 && state == PLAY) {
                if (pMoved[id]) {
                    ctl.lookDX += dx / s * LOOK_PER_PX;
                    ctl.lookDY -= dy / s * LOOK_PER_PX;
                }
            } else if (kind == 4 && state == PAINT) {
                int code = hitAt(x, y);
                if (code / 1000 == H_PAINT && code % 1000 < 256 && hitAt(pSX[id], pSY[id]) / 1000 == H_PAINT) {
                    int first = hitAt(pSX[id], pSY[id]) % 1000;
                    if (first < 256) {
                        if (!paintDrag) {
                            paintDrag = true;
                            paintSnap();
                            dab(first);
                        }
                        cursor = code % 1000;
                        dab(cursor);
                    }
                }
            } else if (kind == 4) touchScroll(dy, s);
            return;
        }
        // soltou / cancelou
        pKind[id] = 0;
        paintDrag = false;
        if (kind == 1) {
            if (joyId == id) {
                joyId = -1;
                joyDX = joyDY = 0;
            }
        } else if (kind == 3) {
            touchButton(pCode[id], false);
        } else if (kind == 2) {
            if (action == T_UP && !pMoved[id] && time - pT[id] < 0.3f && state == PLAY && game != null) {
                if (game.parkour) ctl.jumpPulse = 0.25f;
                else ctl.secondaryPresses++;
            }
        } else if (kind == 4 && action == T_UP && !pMoved[id]) {
            int code = hitAt(x, y);
            if (code == pCode[id]) touchTap(code);
        }
    }

    private void touchButton(int code, boolean down) {
        int type = code / 1000, idx = code % 1000;
        if (type == H_HOT) {
            if (down) game.selectSlot(idx);
            return;
        }
        if (type != H_BTN) return;
        switch (idx) {
            case B_JUMP: tJump = down; break;
            case B_DOWN: tDown = down; break;
            case B_BREAK: tBreak = down; break;
            case B_USE: if (down) ctl.secondaryPresses++; tUse = down; break;
            case B_FLY: if (down) ctl.toggleFly = true; break;
            case B_INV: if (down && !game.parkour) { click(); openInv(); } break;
            case B_PAUSE: if (down) { click(); go(PAUSE); } break;
            case B_PICK: if (down) game.pickBlock(); break;
            case B_CAM: if (down) { click(); toggleCamera(); } break;
        }
    }

    /** Arrastar na lista de receitas ou na paleta rola a lista. */
    private void touchScroll(float dy, float s) {
        if (state != INV || invTab != 1 || game == null) return;
        scrollAcc += dy;
        float step = (game.creative ? 86 : 62) * s;
        while (Math.abs(scrollAcc) >= step) {
            scrollList(scrollAcc > 0 ? -1 : 1); // dedo para baixo = volta para o comeco
            scrollAcc -= (scrollAcc > 0 ? step : -step);
        }
    }

    private void scrollList(int dir) {
        invOnTabs = false;
        if (game.creative) paletteCursor = Math.max(0, Math.min(palette.length - 1, paletteCursor + dir * 8));
        else craftCursor = Math.max(0, Math.min(recipes().length - 1, craftCursor + dir));
    }

    private void touchTap(int code) {
        if (code < 0) {
            if (state == HELP) menuKey(K_OK);
            else if (state == REMAP) menuKey(K_BACK);
            else if (state == QUICK) menuKey(K_BACK);
            return;
        }
        int type = code / 1000, idx = code % 1000;
        switch (type) {
            case H_MENU: cursor = idx; menuKey(K_OK); break;
            case H_QUICK: quickCursor = idx; menuKey(K_OK); break;
            case H_TAB:
                click();
                if (idx == 1 && invTab == 1 && !game.creative) {
                    craftOnly = !craftOnly;
                    craftCache = null;
                    craftCursor = 0;
                }
                invTab = idx;
                invOnTabs = false;
                break;
            case H_SLOT: invTab = 0; invOnTabs = false; invCursor = idx; menuKey(K_OK); break;
            case H_CRAFT: invOnTabs = false; craftCursor = idx; menuKey(K_OK); break;
            case H_PAL: invOnTabs = false; paletteCursor = idx; menuKey(K_OK); break;
            case H_CTTOP: ctSection = 0; ctCursor = idx; menuKey(K_OK); break;
            case H_CTINV: ctSection = 1; ctCursor = idx; menuKey(K_OK); break;
            case H_CLOSE: menuKey(K_BACK); break;
            case H_CAT: setCat(idx); click(); break;
            case H_BOOK:
                if (idx >= 90) menuKey(K_ALT);
                else {
                    bookPage = idx;
                    photoFull = false;
                    click();
                }
                break;
            case H_PHOTO: photoSel = idx; menuKey(K_OK); break;
            case H_PAINT: cursor = idx; menuKey(K_OK); break;
            case H_JAM: cursor = idx; jamPress(idx); break;
            case H_SORT: menuKey(K_SORT); break;
            case H_THROW: menuKey(idx == 1 ? K_THROW_ALL : K_THROW); break;
            case H_PANEL: touchTap(-1); break;
            case H_SCROLL:
                if (state != INV && state != CONTAINER) {
                    cursor = Math.max(0, Math.min(items().length - 1, cursor + (idx == 0 ? -menuVis : menuVis)));
                    click();
                    break;
                }
                if (state == INV && game != null) for (int k = 0; k < (game.creative ? 2 : 4); k++) scrollList(idx == 0 ? -1 : 1);
                break;
            default: break;
        }
    }

    private void touchClose(Painter p, float s, float px, float py, float pw) {
        if (!touchMode) return;
        float bw = 150 * s, bh = 46 * s, bx = px + pw - bw - 20 * s, by = py + 16 * s;
        p.rect(bx, by, bw, bh, 0xFF8A2A2A);
        p.text("✕ Fechar", bx + bw / 2, by + 31 * s, 22 * s, TEXT, 1);
        hit(bx, by, bw, bh, H_CLOSE, 0);
    }

    private void roundButton(Painter p, float s, float cx, float cy, float r, String label, boolean pressed, int idx) {
        p.circle(cx, cy, r, 0, pressed ? 0xB0FFC83D : 0x66000000);
        p.circle(cx, cy, r, 3 * s, 0xCCFFFFFF);
        float fs = Math.min(24 * s, r * 0.5f);
        while (fs > 10 * s && p.textWidth(label, fs) > r * 1.7f) fs *= 0.92f;
        p.text(label, cx, cy + fs * 0.35f, fs, pressed ? 0xFF1A1A1A : TEXT, 1);
        hit(cx - r * 1.1f, cy - r * 1.1f, r * 2.2f, r * 2.2f, H_BTN, idx);
    }

    private void rectButton(Painter p, float s, float x, float y, float w, float h, String label, int idx) {
        p.rect(x, y, w, h, 0x88000000);
        p.rectStroke(x, y, w, h, 2 * s, 0xCCFFFFFF);
        p.text(label, x + w / 2, y + h * 0.5f + 8 * s, 22 * s, TEXT, 1);
        hit(x, y, w, h, H_BTN, idx);
    }

    /** Analogico virtual e botoes de toque por cima do jogo. */
    private void drawTouch(Painter p, float s) {
        Game g = game;
        int W = p.width(), H = p.height();
        // analogico
        if (joyId >= 0) {
            p.circle(joyX, joyY, 80 * s, 0, 0x33FFFFFF);
            p.circle(joyX, joyY, 80 * s, 3 * s, 0x99FFFFFF);
            p.circle(joyX + joyDX, joyY + joyDY, 36 * s, 0, 0xAAFFFFFF);
        } else {
            float jx = 170 * s, jy = H - 170 * s;
            p.circle(jx, jy, 80 * s, 0, 0x22FFFFFF);
            p.circle(jx, jy, 80 * s, 3 * s, 0x66FFFFFF);
            p.circle(jx, jy, 36 * s, 0, 0x55FFFFFF);
            p.text("Andar", jx, jy - 96 * s, 20 * s, 0xCCFFFFFF, 1);
        }
        // botoes redondos (direita)
        roundButton(p, s, W - 115 * s, H - 125 * s, 62 * s, g.p.diving ? "Subir" : "Pular", tJump, B_JUMP);
        if (!g.parkour) {
            roundButton(p, s, W - 268 * s, H - 80 * s, 48 * s, "Usar", false, B_USE);
            roundButton(p, s, W - 115 * s, H - 285 * s, 48 * s, "Quebrar", tBreak, B_BREAK);
        }
        if (g.flying || g.p.onLadder || g.p.inWater || g.ridingBoat() != null)
            roundButton(p, s, W - 268 * s, H - 225 * s, 44 * s, g.p.inWater && !g.flying && g.ridingBoat() == null ? "Mergulhar" : "Descer", tDown, B_DOWN);
        // botoes de cima
        float bh = 56 * s, by = 20 * s, x = W - 20 * s;
        x -= 90 * s;
        rectButton(p, s, x, by, 90 * s, bh, "❚❚", B_PAUSE);
        if (!g.parkour) {
            x -= 160 * s;
            rectButton(p, s, x, by, 150 * s, bh, "Mochila", B_INV);
        }
        if (g.creative) {
            x -= 160 * s;
            rectButton(p, s, x, by, 150 * s, bh, g.flying ? "Parar voo" : "Voar", B_FLY);
        }
        x -= 160 * s;
        rectButton(p, s, x, by, 150 * s, bh, "Câmera", B_CAM);
        if (g.creative) {
            x -= 160 * s;
            rectButton(p, s, x, by, 150 * s, bh, "Copiar", B_PICK);
        }
    }

    // ================================================================ menus
    private void toggleCamera() {
        if (game == null) return;
        game.thirdPerson = !game.thirdPerson;
        showToast(game.thirdPerson ? "Câmera atrás do personagem" : "Câmera em primeira pessoa");
    }

    private void openInv() {
        go(INV);
        craftCache = null;
        invTab = 0;
        invOnTabs = false;
        invCursor = game.selected;
        heldSlot = -1;
    }

    // ---------------------------------------------------------------- 3.7: mundos, copias e opcoes novas
    public boolean rumbleOn = true, tipsOn = true, seasonsOn = true;
    /** Modo foto: some placar, mao e contorno (so com 1 jogador). */
    public boolean photo;
    private int worldSlot, confirmKind;
    private String copyPick;
    private boolean renaming, petNaming;
    /** 4.4: jogador que esta mudando de nome (0 = ninguem). */
    private int nick;
    private final String[] slotLabel = new String[Saves.SLOTS];

    private File slotDir() { return Saves.dir(plat.dataDir(), worldMode, worldSlot); }

    private static String worldName(File d, int slot) {
        String n = Saves.name(d);
        return n.length() > 0 ? n : "Mundo " + (slot + 1);
    }

    private void loadSlots() {
        for (int i = 0; i < Saves.SLOTS; i++) {
            File d = Saves.dir(plat.dataDir(), worldMode, i);
            if (!Game.exists(d)) {
                slotLabel[i] = (i + 1) + ".  Vazio: criar mundo novo";
                continue;
            }
            long[] h = Saves.header(d);
            slotLabel[i] = (i + 1) + ".  " + worldName(d, i) + (h == null ? "  ·  precisa de reparo" : "  ·  Dia " + h[1]);
        }
    }

    private void openWorlds() {
        go(WORLD);
        loadSlots();
        cursor = worldSlot;
    }

    private String[] copyItems() {
        java.util.ArrayList<String> l = new java.util.ArrayList<String>();
        for (String k : Saves.COPIES) {
            String t = Saves.label(slotDir(), k);
            if (t != null) l.add(t);
        }
        if (l.isEmpty()) l.add("Nenhuma cópia ainda (é feita ao sair do mundo)");
        l.add("Voltar");
        return l.toArray(new String[0]);
    }

    private String[] copyCache = {"Voltar"};

    private void worldSelect() {
        if (state == WORLD) {
            if (cursor >= Saves.SLOTS) {
                if (cursor == Saves.SLOTS) openShare(true);
                else back();
                return;
            }
            worldSlot = cursor;
            if (Game.exists(slotDir())) go(WACT);
            else startGame(worldMode, true);
        } else if (state == WACT) {
            switch (cursor) {
                case 0: startGame(worldMode, false); break;
                case 1:
                    renaming = true;
                    signBuf = Saves.name(slotDir());
                    state = SIGNKB;
                    cursor = 0;
                    break;
                case 2:
                    copyCache = copyItems();
                    go(COPIES);
                    break;
                case 3:
                    confirmKind = 0;
                    go(CONFIRM);
                    cursor = 1;
                    break;
                case 4: openShare(false); break;
                default: back();
            }
        } else if (state == COPIES) {
            int n = 0;
            for (String k : Saves.COPIES) {
                if (Saves.label(slotDir(), k) == null) continue;
                if (n++ == cursor) {
                    copyPick = k;
                    confirmKind = 1;
                    go(CONFIRM);
                    cursor = 1;
                    return;
                }
            }
            back();
        } else if (cursor == 0) { // CONFIRM
            if (confirmKind == 0) {
                Saves.deleteWorld(slotDir());
                showToast("Mundo apagado");
            } else showToast(Saves.restore(slotDir(), copyPick) ? "Mundo restaurado" : "Não deu para restaurar essa cópia");
            openWorlds();
        } else back();
    }

    /** Opcoes com liga/desliga acrescentadas na 3.7. */
    private boolean option37(String s) {
        if (s.startsWith("Vibração")) {
            rumbleOn = !rumbleOn;
            if (rumbleOn) buzz(180);
        } else if (s.startsWith("Dicas")) tipsOn = !tipsOn;
        else if (s.startsWith("Estações")) seasonsOn = !seasonsOn;
        else if (s.startsWith("Sombras do sol")) {
            Mesher.shadows = (Mesher.shadows + 1) % 3;
            renderer.requestRemesh();
        }
        else if (s.startsWith("Céu e")) Renderer.softSky = !Renderer.softSky;
        else if (s.startsWith("Chuva")) Game.rainOpt = (Game.rainOpt + 1) % 3;
        else if (s.startsWith("Câmera na montanha")) Fair.calm = !Fair.calm;
        else if (s.startsWith("Resolução")) resLines = resLines == 540 ? 720 : resLines == 720 ? 1080 : 540;
        else if (s.startsWith("Medidor")) fpsOn = !fpsOn;
        else if (s.startsWith("Tela dividida")) sideBySide = !sideBySide;
        else if (s.startsWith("Nome do jogador")) {
            nick = s.charAt(16) - '0';
            signBuf = Records.PLAYER[nick - 1].startsWith("Jogador ") ? "" : Records.PLAYER[nick - 1];
            go(SIGNKB);
            return true;
        } else if (s.startsWith("Festa")) {
            partyOpt = (partyOpt + 1) % Party.OPTION.length;
            if (game != null) game.party = Party.current(partyOpt);
        } else if (s.startsWith("Ajuda do jogador")) {
            if (game != null) {
                int j = s.charAt(17) - '1';
                game.help[j] = (game.help[j] + 1) % 3;
                if (game.help[j] > 0) showToast(game.help[j] == 1 ? "Leva metade do dano e sente menos fome" : "Quase não leva dano e não sente fome");
            }
        }
        else if (s.startsWith("Visão ao correr")) Renderer.fovKick = !Renderer.fovKick;
        else return false;
        saveSettings();
        return true;
    }

    private void buzz(int ms) {
        if (!rumbleOn) return;
        if (touchMode) plat.vibrate(-1, Math.min(ms, 120));
        else if (gamepadMode && padDev[ucur] >= 0) plat.vibrate(padDev[ucur], ms);
    }

    private void rumbleTick() {
        if (game == null) return;
        int r = game.p.rumble;
        game.p.rumble = 0;
        if (r > 0) buzz(r);
    }

    private void seasonTick() {
        if (game == null || state == LOADING) return;
        renderer.setSeason(seasonsOn && !game.parkour ? game.season() : 1);
    }

    private java.util.ArrayList<Guide.Tip> tips;

    private String[] listItems37() {
        if (listKind == 16) {
            if (tips == null || cursor == 0) tips = game.guide.list(tip());
            String[] r = new String[tips.size() + 1];
            for (int i = 0; i < tips.size(); i++) r[i] = tips.get(i).text + (tips.get(i).place != null ? "  ➤" : "");
            r[tips.size()] = "Fechar";
            return r;
        }
        if (listKind == 15) {
            String[] r = new String[5];
            for (int k = 1; k < 5; k++) r[k - 1] = (game.skills.job[game.cur] == k ? "✓ " : "") + Skills.NAME[k] + " (" + game.skills.progress(game.cur, k) + "): " + Skills.PERK[k];
            r[4] = "Fechar";
            return r;
        }
        if (listKind == 14) {
            int[] o = game.kitchen.options();
            int in = game.kitchen.pot[game.cur].length;
            String[] r = new String[o.length + 4];
            r[0] = in < 2 ? "Cozinhar (faltam ingredientes)" : "Cozinhar!";
            r[1] = "Esvaziar a panela";
            for (int i = 0; i < o.length; i++) r[i + 2] = (in >= 3 ? "Panela cheia: " : "+ ") + Items.name(o[i]) + "  (tem " + game.inv.total(o[i]) + ")";
            r[o.length + 2] = "Caderno de receitas";
            r[o.length + 3] = "Fechar";
            return r;
        }
        if (listKind == 17) {
            String[] r = new String[13];
            for (int i = 0; i < 12; i++) r[i] = game.kitchen.knows(i) ? Kitchen.DISH[i] + ":  " + Kitchen.how(i) + (Kitchen.BONUS[i].isEmpty() ? "" : "  ·  " + Kitchen.BONUS[i])
                    : "???  (" + Kitchen.how(i).split(" \\+ ")[0] + " + ...)";
            r[12] = "Voltar";
            return r;
        }
        if (listKind == 9) return new String[]{"Acenar", "Comemorar", "Dançar", "Fechar"};
        if (listKind == 10 && game.trials.on()) return new String[]{"Encerrar: " + Trials.NAME[game.trials.kind], "Fechar"};
        if (listKind == 10 && !coop()) return new String[]{RING_ITEM, WAVE_ITEM, "Fechar"};
        if (listKind == 10) return game.mini.on()
                ? game.mini.kind == MiniGames.BUILD && !game.mini.extra.voting
                        ? new String[]{"Encerrar: " + MiniGames.NAME[game.mini.kind], "Terminar já e dar as notas", "Fechar"}
                        : new String[]{"Encerrar: " + MiniGames.NAME[game.mini.kind], "Fechar"}
                : new String[]{"Corrida de cavalo: 7 portões", "Caça ao tesouro: 7 baús escondidos", "Guerra de neve: até 10 pontos",
                        "Esconde-esconde: um procura, depois troca", "Pega-bandeira: até 3 bandeiras", "Corrida de bichos: aperte no ritmo",
                        "Concurso de construção: 5 minutos e notas", RING_ITEM, WAVE_ITEM, "Fechar"};
        if (listKind == 11) {
            String[] r = new String[Houses.NAME.length + 1];
            for (int i = 0; i < r.length - 1; i++) r[i] = Houses.NAME[i] + (game.creative ? "" : ":  " + Houses.cost(i));
            r[r.length - 1] = "Fechar";
            return r;
        }
        if (listKind == 12) {
            Mob m = game.careMob;
            if (m == null) return new String[]{"Fechar"};
            java.util.ArrayList<String> r = new java.util.ArrayList<String>();
            r.add("Fazer carinho");
            r.add("Dar banho");
            r.add(m.name.length() == 0 ? "Dar um nome" : "Mudar o nome");
            if (Renderer.HEAD(m.type) != null) {
                r.add("Roupinha: " + Game.OUTFIT[m.outfit]);
                r.add("Coleira: " + (m.collar == 0 ? "sem" : Blocks.WOOL_NAME[m.collar - 1]));
            }
            if (m.type == Mob.DOG && m.tamed) {
                r.add("Truque: sentar");
                r.add("Truque: girar");
                r.add("Truque: dar a pata");
            }
            r.add("Fechar");
            return r.toArray(new String[0]);
        }
        if (listKind == 5) {
            int n = game.marks.size();
            String[] r = new String[n + 10];
            r[0] = n >= Game.MAX_MARKS ? "Limite de " + Game.MAX_MARKS + " lugares atingido" : "+ Marcar este lugar";
            for (int i = 0; i < n; i++) {
                Game.Mark m = game.marks.get(i);
                double dx = m.x + 0.5 - game.p.x, dz = m.z + 0.5 - game.p.z;
                r[i + 1] = m.name + "  ·  " + (game.markHere(m) ? (int) Math.sqrt(dx * dx + dz * dz) + " blocos" : "em outra dimensão")
                        + (m.show ? "" : "  ·  escondido");
            }
            r[n + 1] = "Procurar a Torre dos Ventos mais perto";
            r[n + 2] = "Procurar o Altar das Dunas mais perto";
            r[n + 3] = "Procurar o Templo Gêmeo mais perto";
            r[n + 4] = "Procurar a Ilha do Céu mais perto";
            r[n + 5] = "Procurar a Ruína do Mar mais perto";
            r[n + 6] = "Procurar o Vulcão mais perto";
            r[n + 7] = "Procurar o Arquipélago do Céu mais perto";
            r[n + 8] = "Procurar mar fundo, onde vive a baleia";
            r[n + 9] = "Fechar";
            return r;
        }
        if (listKind == 13) {
            int[][] o = game.village.fairOffers();
            String[] r = new String[o.length + 1];
            for (int i = 0; i < o.length; i++) r[i] = game.village.fairSold(i) ? "Acabou por hoje ✓"
                    : o[i][1] + " " + Items.name(o[i][0]) + "  →  " + o[i][3] + " " + Items.name(o[i][2]) + (game.inv.total(o[i][0]) >= o[i][1] ? "" : "   (falta)");
            r[o.length] = "Fechar";
            return r;
        }
        if (listKind == 6) {
            String[] r = new String[Game.MARK_NAMES.length + 1];
            System.arraycopy(Game.MARK_NAMES, 0, r, 0, r.length - 1);
            r[r.length - 1] = "Voltar";
            return r;
        }
        if (listKind == 7) {
            Game.Mark m = markSel < game.marks.size() ? game.marks.get(markSel) : null;
            return new String[]{m != null && m.show ? "Esconder a seta" : "Mostrar a seta", "Apagar este lugar", "Voltar"};
        }
        int b = game.selectedItem();
        String with = Game.fillable(b) && b != 0 ? Items.name(b) : "(segure um bloco inteiro)";
        return new String[]{"Marcar canto A no bloco mirado", "Marcar canto B no bloco mirado", "Preencher com " + with,
                "Só as paredes com " + with, "Esvaziar a área", "Desfazer (" + game.undoCount() + ")", "Limpar marcação", "Copiar a área marcada",
                game.hasClip() ? "Colar a construção copiada (" + game.clipX + "x" + game.clipY + "x" + game.clipZ + ")" : "Colar (copie uma área antes)", "Fechar"};
    }

    private int markSel;

    private void listSelect37(int i) {
        if (listKind == 16) {
            if (tips == null || i >= tips.size()) {
                closeList();
                return;
            }
            Guide.Tip t = tips.get(i);
            game.guide.choose(t);
            go(PLAY);
            showToast(t.place != null ? "Siga a seta: " + t.place : "Anotado no canto da tela");
            return;
        }
        if (listKind == 15) {
            if (i >= 4) closeList();
            else {
                boolean off = game.skills.job[game.cur] == i + 1;
                game.skills.job[game.cur] = off ? 0 : i + 1;
                showToast(off ? "Agora você está sem profissão" : Skills.NAME[i + 1] + ": " + Skills.HOW[i + 1] + " para subir de nível");
            }
            return;
        }
        if (listKind == 17) {
            if (i == 12) subList(14);
            return;
        }
        if (listKind == 14) {
            int[] o = game.kitchen.options();
            if (i == 0) {
                showToast(game.kitchen.cook());
                cursor = 0;
            } else if (i == 1) game.kitchen.empty();
            else if (i == o.length + 2) subList(17);
            else if (i == o.length + 3) closeList();
            else {
                game.kitchen.add(o[i - 2]);
                if (game.kitchen.pot[game.cur].length == 3) cursor = 0;
            }
            return;
        }
        if (listKind == 13) {
            if (i >= 7) closeList();
            else showToast(game.village.fairBuy(i));
            return;
        }
        if (listKind == 9) {
            if (i > 2) closeList();
            else {
                go(PLAY);
                game.emote(i + 1);
            }
            return;
        }
        if (listKind == 10) {
            if (i >= listItems37().length - 1) {
                closeList();
                return;
            }
            String err = null;
            String it = listItems37()[i];
            if (game.trials.on()) game.trials.stop();
            else if (it == RING_ITEM) err = game.trials.start(Trials.RINGS);
            else if (it == WAVE_ITEM) err = game.trials.start(Trials.DEFENCE);
            else if (game.mini.on() && i == 1) game.mini.extra.startVote();
            else if (game.mini.on()) game.mini.stop();
            else err = game.mini.start(i + 1);
            go(PLAY);
            if (err != null) showToast(err);
            return;
        }
        if (listKind == 11) {
            if (i >= Houses.NAME.length) {
                closeList();
                return;
            }
            game.startPlan(i);
            go(PLAY);
            showToast("Escolha o lugar da casa: " + Houses.NAME[i]);
            return;
        }
        if (listKind == 12) {
            String t = listItems37()[i];
            if (t.equals("Fechar")) {
                closeList();
                return;
            }
            if (t.endsWith("nome")) {
                petNaming = true;
                signBuf = game.careMob.name;
                go(SIGNKB);
                return;
            }
            int act = t.startsWith("Fazer") ? 0 : t.startsWith("Dar banho") ? 1 : t.startsWith("Roupinha") ? 2 : t.startsWith("Coleira") ? 3
                    : t.endsWith("sentar") ? 4 : t.endsWith("girar") ? 5 : 6;
            String msg = game.care(act);
            if (act == 2 || act == 3) return; // continua na lista para ir trocando
            closeList();
            if (msg != null) showToast(msg);
            return;
        }
        if (listKind == 5) {
            int extra = i - game.marks.size() - 1;
            if (extra >= 0 && extra <= 7) {
                String msg = extra == 7 ? game.adv.findDeep() : game.adv.find(extra);
                if ((extra == 3 || extra == 6) && !msg.startsWith("Nada")) msg += ". Vá de balão!";
                go(PLAY);
                showToast(msg);
            } else if (i > game.marks.size()) closeList();
            else if (i == 0) {
                if (game.marks.size() < Game.MAX_MARKS) subList(6);
            } else {
                markSel = i - 1;
                subList(7);
            }
        } else if (listKind == 6) {
            if (i < Game.MARK_NAMES.length && game.addMark(Game.MARK_NAMES[i])) showToast("Lugar marcado");
            subList(5);
        } else if (listKind == 7) {
            if (markSel < game.marks.size() && i < 2) {
                Game.Mark m = game.marks.get(markSel);
                if (i == 0) m.show = !m.show;
                else game.marks.remove(markSel);
                game.saveMarks();
            }
            subList(5);
        } else {
            String err = null;
            switch (i) {
                case 0: case 1:
                    game.setCorner(i == 0);
                    err = "Canto " + (i == 0 ? "A" : "B") + " marcado" + (game.selVolume() > 0 ? ": área de " + game.selVolume() + " blocos" : "");
                    break;
                case 2: case 3:
                    if (game.selectedItem() == 0) err = "Segure um bloco inteiro na mão";
                    else err = game.fillArea(game.selectedItem(), i == 3);
                    if (err == null) err = game.filled + " blocos colocados";
                    break;
                case 4:
                    err = game.fillArea(Blocks.AIR, false);
                    if (err == null) err = game.filled + " blocos retirados";
                    break;
                case 5: {
                    int n = game.undoLast();
                    err = n == 0 ? "Nada para desfazer" : "Desfeito: " + n + (n == 1 ? " bloco" : " blocos");
                    break;
                }
                case 6: game.selA = game.selB = null; err = "Marcação limpa"; break;
                case 7:
                    err = game.copyArea();
                    if (err == null) err = "Copiado! Vale também em outros mundos deste aparelho";
                    break;
                case 8:
                    if (game.hasClip()) {
                        game.pasting = true;
                        game.pasteBy = game.cur;
                        game.selA = game.selB = null;
                    } else err = "Copie uma área primeiro";
                    break;
                default: break;
            }
            go(PLAY);
            if (err != null) showToast(err);
        }
    }

    private void subList(int kind) {
        listKind = kind;
        cursor = 0;
    }

    /** Primeiros passos: a proxima conquista basica, com o botao certo para quem esta jogando. */
    private String tip() {
        if (!tipsOn || game.mode != Game.SURVIVAL) return null;
        String hit = touchMode ? "segure o dedo no bloco" : gamepadMode ? "aperte R2 mirando nele" : "OK para mirar e segure OK";
        String bag = touchMode ? "Mochila" : gamepadMode ? "Quadrado" : "Menu";
        String use = touchMode ? "toque nela" : gamepadMode ? "L2 nela" : "OK nela";
        if (!game.hasAch(Game.ACH_WOOD)) return "Pegue madeira numa árvore: " + hit;
        if (!game.hasAch(Game.ACH_TABLE)) return "Faça tábuas e uma bancada: " + bag + " > Criar";
        if (!game.hasAch(Game.ACH_PICK)) return "Coloque a bancada, use (" + use + ") e faça uma picareta";
        if (!game.hasAch(Game.ACH_NIGHT) && game.day() < 2) return game.isNight() ? "Noite: fique num abrigo com luz ou durma na cama"
                : "Antes da noite, faça tochas (carvão + graveto) e um abrigo";
        if (!game.hasAch(Game.ACH_IRON)) return "Ache minério de ferro com picareta de pedra e asse na fornalha";
        if (!game.hasAch(Game.ACH_DIAMOND)) return "Com picareta de ferro, procure diamante bem fundo";
        return null;
    }

    /** Placar da 3.7: aviso de caido, ajuda ao amigo, dica e setas dos lugares marcados. */
    private void drawHud37(Painter p, float s) {
        Game g = game;
        int W = p.width(), H = p.height();
        marksLater = state == PLAY && !g.parkour && !g.fair.busy() && !g.trials.on();
        if (g.p.downT > 0) {
            p.rect(0, 0, W, H, 0x55600000);
            p.text("Você caiu!", W / 2f, H * 0.36f, 40 * s, TEXT, 1);
            p.text("Seu amigo pode te levantar  ·  " + (int) Math.ceil(g.p.downT) + " s", W / 2f, H * 0.36f + 38 * s, 24 * s, TEXT, 1);
            reviveBar(p, s, g.p.reviveT);
        } else if (g.canRevive() && state == PLAY) {
            p.text(gamepadMode ? "Segure a Bola para levantar o amigo" : "Segure OK para levantar o amigo", W / 2f, H * 0.36f + 38 * s, 26 * s, ACCENT, 1);
            reviveBar(p, s, g.ps[1 - g.cur].e.reviveT);
        }
        // na agua: como mergulhar e subir (some depois de alguns mergulhos)
        boolean wet = g.p.inWater && !g.inSubmarine() && !g.p.inLava && !g.flying && state == PLAY && g.p.downT <= 0;
        if (!wet) swimHint = Math.max(0, swimHint - 0.002f);
        else if (swimHint < 1) {
            swimHint += 0.0012f;
            String m = touchMode ? "Botão Mergulhar para descer  ·  Subir para voltar"
                    : gamepadMode ? "Bola: mergulhar  ·  X: subir  ·  analógico: nada para onde olha  ·  L3: nadar rápido"
                    : "OK e olhe para baixo, depois ande: mergulha  ·  segure ▶❚❚: subir";
            float mw = p.textWidth(m, 18 * s) + 28 * s;
            p.rect((W - mw) / 2, H * 0.72f - 22 * s, mw, 32 * s, 0xA0102030);
            p.text(m, W / 2f, H * 0.72f, 18 * s, TEXT, 1);
        }
        if (g.headInWater() && g.p.waterBreath <= 0 && !g.creative && state == PLAY && (g.messageTime <= 0 || g.message.length() == 0)) {
            if (g.p.air < 5) p.text(touchMode ? "Pouco ar! Segure Subir" : gamepadMode ? "Pouco ar! Segure X para subir" : "Pouco ar! Suba", W / 2f, H * 0.3f, 26 * s, 0xFFFFD0D0, 1);
            else if (g.p.air < g.maxAir() - 1 && g.nearAirPlant()) p.text("Respirando nas bolhas da anêmona", W / 2f, H * 0.3f, 20 * s, TEXT, 1);
        }
        String t = state == PLAY && g.p.downT <= 0 ? tip() : null;
        tipShown = t != null;
        if (t != null) {
            note(p, s, "➤  " + t, (!gamepadMode && !touchMode && hintT < HINT_TIME + 1f ? 100 : 64) * s, 18 * s, 0xA0203018, TEXT);
        }
    }

    private boolean tipShown, marksLater;
    private float bossX, bossW;

    /** Setas dos lugares marcados: so as mais perto (2 em dupla, 3 sozinho) e so onde houver espaco. */
    private void drawMarks(Painter p, float s) {
        Game g = game;
        int W = p.width(), H = p.height();
        boolean[] did = new boolean[g.marks.size()];
        for (int k = 0; k < (coop() ? 2 : 3); k++) {
            int at = -1;
            double bd = 1e18;
            float ax = 0;
            for (int i = 0; i < did.length; i++) {
                Game.Mark m = g.marks.get(i);
                if (did[i] || !m.show || !g.markHere(m)) continue;
                double dx = m.x + 0.5 - g.p.x, dz = m.z + 0.5 - g.p.z, d = Math.sqrt(dx * dx + dz * dz);
                double f = -Math.sin(g.p.yaw) * dx - Math.cos(g.p.yaw) * dz, r = Math.cos(g.p.yaw) * dx - Math.sin(g.p.yaw) * dz;
                if (d < 6 || d >= bd || f <= d * 0.45) continue;
                float x = (float) (W / 2f + r / f * (H / 2f) / Math.tan(Math.toRadians(renderer.fovY / 2)));
                if (x < 40 * s || x > W - 40 * s) continue;
                at = i;
                bd = d;
                ax = x;
            }
            if (at < 0) return;
            did[at] = true;
            Game.Mark m = g.marks.get(at);
            String t = m.name + " " + (int) bd + "m";
            float w = p.textWidth(t, 17 * s) + 12 * s, x = Math.max(w / 2 + 4 * s, Math.min(W - w / 2 - 4 * s, ax));
            float y = free(x - w / 2, 95 * s, w, 23 * s, 3 * s);
            if (y > H * 0.42f) { used.remove(used.size() - 1); continue; }
            p.rect(x - w / 2, y, w, 23 * s, 0x80000000);
            p.text(t, x, y + 17 * s, 17 * s, Game.markColor(m), 1);
        }
    }

    private float swimHint;

    private void reviveBar(Painter p, float s, float t) {
        if (t <= 0) return;
        float bw = 260 * s, x = (p.width() - bw) / 2, y = p.height() * 0.36f + 56 * s;
        p.rect(x, y, bw, 14 * s, 0xAA000000);
        p.rect(x, y, bw * Math.min(1, t / Game.REVIVE_TIME), 14 * s, 0xFF60E070);
    }

    private static final String RING_ITEM = "Corrida de balão: 12 argolas no céu", WAVE_ITEM = "Defesa do cristal: 8 ondas de monstros";

    private String[] pauseItems() {
                String[] base = {"Continuar", game != null && game.parkour ? "Recomeçar percurso" : "Mochila", "Opções",
                        game != null && game.mode == Game.SURVIVAL ? "Conquistas (" + game.achCount() + "/" + Game.ACH_NAME.length + ")" : "Conquistas",
                        "Livro da aventura",
                        "Lugares marcados",
                        game != null && game.creative ? "Ferramentas de construção" : coop() ? "" : "Modo foto",
                        "Configurar controle", "Como jogar", "Salvar e sair"};
                if (game != null && game.creative && !coop()) base = insert(base, 7, "Modo foto");
                if (base[6].length() == 0) base = remove(base, 6);
                base = insert(base, 6, "Expressões");
                if (game != null && !game.parkour) base = insert(base, 6, "Casas prontas");
                else base = remove(base, 4);
                if (!coop()) return game == null || game.parkour ? base : insert(base, 8, "Minijogos");
                base = insert(base, game.parkour ? 6 : 8, "Minijogos");
                String[] c = new String[base.length + 1];
                System.arraycopy(base, 0, c, 0, base.length - 1);
                c[base.length - 1] = "Remover jogador 2";
                c[base.length] = base[base.length - 1];
                return c;
    }

    private String[] items() {
        switch (state) {
            case WACT: return new String[]{"Continuar mundo", "Mudar o nome", "Cópias de segurança", "Apagar mundo", "Enviar para outro aparelho", "Voltar"};
            case COPIES: return copyCache;
            case SHARE: return shareItems();
            case MAIN: return new String[]{"1 Jogador", "2 Jogadores", "Configurar controle", "Como jogar", "Sair"};
            case MODE: return new String[]{"Modo Criativo", "Modo Sobrevivência", "Voltar"};
            case WORLD: {
                String[] r = new String[Saves.SLOTS + 2];
                System.arraycopy(slotLabel, 0, r, 0, Saves.SLOTS);
                r[Saves.SLOTS] = "Trazer mundo de outro aparelho";
                r[Saves.SLOTS + 1] = "Voltar";
                return r;
            }
            case CONFIRM: return new String[]{confirmKind == 0 ? "Sim, apagar" : "Sim, restaurar", "Não"};
            case PAUSE: {
                String[] all = pauseItems();
                if (game == null || game.parkour) return all;
                for (int i = 0; i < all.length; i++) if (all[i].equals("Livro da aventura"))
                    return insert(insert(all, i + 1, "Profissões"), i, "O que eu faço agora?");
                return all;
            }
            case OPTS:
                if (optPage == 0) return new String[]{"Imagem", "Som", "Jogo", "Voltar"};
                if (optPage == 2) return new String[]{"Música: " + vol(musicVol), "Sons: " + vol(soundVol),
                        "Vibração do controle: " + (rumbleOn ? "ligada" : "desligada"), "Voltar"};
                if (optPage == 3) return new String[]{
                        "Dificuldade: " + (game == null ? "Normal" : Game.DIFF_NAMES[game.difficulty]),
                        "Ajuda do jogador 1: " + Game.HELP_NAME[game == null ? 0 : game.help[0]],
                        "Ajuda do jogador 2: " + Game.HELP_NAME[game == null ? 0 : game.help[1]],
                        "Nome do jogador 1: " + Records.PLAYER[0],
                        "Nome do jogador 2: " + Records.PLAYER[1],
                        "Festa: " + Party.OPTION[partyOpt],
                        "Dano entre jogadores: " + (game == null || game.pvp ? "ligado" : "desligado"),
                        "Tamanho do placar: " + HUD_NAME[hudIdx],
                        "Minimapa: " + (minimapOn ? "ligado" : "desligado"),
                        "Dicas de primeiros passos: " + (tipsOn ? "ligadas" : "desligadas"),
                        "Minérios: " + (TexHi.contrast ? "alto contraste" : "normais"),
                        "Balanço da mão: " + (Renderer.bobOn ? "ligado" : "desligado"),
                        "Visão ao correr: " + (Renderer.fovKick ? "abre um pouco" : "parada"),
                        "Câmera na montanha-russa: " + (Fair.calm ? "calma (menos enjoo)" : "acompanha o trilho"),
                        "Chuva: " + new String[]{"pouca", "mais frequente", "nunca"}[Game.rainOpt], "Voltar"};
                return new String[]{"Distância de visão: " + DIST_NAME[distIdx],
                    "Distância automática: " + (autoDist ? "ligada" : "desligada"),
                    "Gráficos: " + (Renderer.fancy ? "completos" : "leves"),
                    "Resolução: " + resLines + " linhas" + (resLines == 540 ? " (mais leve)" : resLines == 1080 ? " (mais nítida, pesada)" : ""),
                    "Tela dividida: " + (sideBySide ? "lado a lado" : "em cima e embaixo"),
                    "Medidor de fluidez: " + (fpsOn ? "ligado" : "desligado"),
                    "Sombras do sol: " + new String[]{"desligadas", "fixas", "seguem o sol (pesada)"}[Mesher.shadows],
                    "Estações do ano: " + (seasonsOn ? "ligadas" : "desligadas"),
                    "Céu e amanhecer: " + (Renderer.softSky ? "suaves" : "simples"), "Voltar"};
            case DEAD: return new String[]{"Renascer"};
            case LIST: return listItems();
        }
        return new String[0];
    }

    private static String[] insert(String[] a, int at, String t) {
        String[] r = new String[a.length + 1];
        System.arraycopy(a, 0, r, 0, at);
        r[at] = t;
        System.arraycopy(a, at, r, at + 1, a.length - at);
        return r;
    }

    private static String[] remove(String[] a, int at) {
        String[] r = new String[a.length - 1];
        System.arraycopy(a, 0, r, 0, at);
        System.arraycopy(a, at + 1, r, at, r.length - at);
        return r;
    }

    private File worldDir(int mode) {
        return Saves.dir(plat.dataDir(), mode, mode == worldMode ? worldSlot : 0);
    }

    public void startGame(boolean creative, boolean fresh) { startGame(creative ? Game.CREATIVE : Game.SURVIVAL, fresh); }

    public void startGame(int mode, boolean fresh) {
        File wd = worldDir(mode);
        if (fresh) Saves.deleteWorld(wd);
        Game g = new Game(wd, mode, fresh);
        String note = "";
        if (g.damaged && !fresh) {
            // arquivo estragado: volta para a ultima copia boa; sem copia, nao mexe em nada
            String k = Saves.newest(wd);
            Game r = k != null && Saves.restore(wd, k) ? new Game(wd, mode, false) : null;
            if (r != null && !r.damaged) {
                g = r;
                note = "Mundo estragado: recuperado da cópia de segurança";
            } else if (Saves.header(wd) == null) {
                openWorlds();
                showToast("Não deu para abrir este mundo; nada foi apagado");
                return;
            }
        }
        if (!g.damaged && !fresh) Saves.backup(wd);
        photo = false;
        game = g;
        g.party = Party.current(partyOpt);
        pendingP2 = twoPlayers;
        toastTime = 0;
        aim = false;
        releaseAll();
        state = LOADING;
        if (note.length() > 0) showToast(note);
    }

    private void menuKey(int nav) {
        if (nav != 0 && state != LOADING && state != JAM) click();
        if (state == REMAP) {
            if (nav == K_BACK) state = remapReturn;
            else if (nav == K_OK) {
                defaultPad();
                saveSettings();
                state = remapReturn;
                showToast("Controle padrão restaurado");
            }
            return;
        }
        if (state == INV) {
            invKey(nav);
            return;
        }
        if (state == QUICK) {
            quickKey(nav);
            return;
        }
        if (state == HELP) {
            if (nav == K_BACK) state = helpReturn;
            else if (nav == K_OK || nav == K_RIGHT || nav == K_FF) {
                if (helpPage < helpPages() - 1) helpPage++;
                else state = helpReturn;
            } else if (nav == K_LEFT || nav == K_REW) helpPage = Math.max(0, helpPage - 1);
            return;
        }
        if (state == CONTAINER) {
            containerKey(nav);
            return;
        }
        if (state == LOADING) return;
        if (state == CHAR) {
            charKey(nav);
            return;
        }
        if (state == SIGNKB) {
            signKey(nav);
            return;
        }
        if (state == BOOK) {
            bookKey(nav);
            return;
        }
        if (state == JAM) {
            jamKey(nav);
            return;
        }
        if (state == PAINT) {
            paintKey(nav);
            return;
        }
        if (state == LIST && listKind == 2) {
            achKey(nav);
            return;
        }
        String[] it = items();
        if (cursor >= it.length) cursor = it.length - 1;
        if (nav == K_OK && state == SHARE) {
            shareSelect();
            return;
        }
        if (nav == K_UP) cursor = (cursor + it.length - 1) % it.length;
        else if (nav == K_DOWN) cursor = (cursor + 1) % it.length;
        else if (nav == K_BACK) back();
        else if (nav == K_OK && (state == WORLD || state == WACT || state == COPIES || state == CONFIRM)) worldSelect();
        else if (nav == K_OK) select(it[cursor]);
        else if (state == OPTS && optPage == 1 && cursor == 0 && (nav == K_LEFT || nav == K_RIGHT)) {
            setDistance((distIdx + (nav == K_RIGHT ? 1 : DIST.length - 1)) % DIST.length);
            saveSettings();
        }
    }

    // ---------------------------------------------------------------- editor de personagem
    private void charKey(int nav) {
        int rows = Look.ROWS.length;
        Look l = looks[charPlayer];
        if (nav == K_UP) cursor = (cursor + rows) % (rows + 1);
        else if (nav == K_DOWN) cursor = (cursor + 1) % (rows + 1);
        else if ((nav == K_LEFT || nav == K_RIGHT || nav == K_OK) && cursor < rows) {
            l.change(cursor, nav == K_LEFT ? -1 : 1);
            renderer.setLooks(looks[0], looks[1]);
        } else if (nav == K_OK) {
            saveSettings();
            if (twoPlayers && charPlayer == 0) {
                charPlayer = 1;
                cursor = 0;
            } else {
                go(MODE);
                cursor = worldMode;
            }
        } else if (nav == K_BACK) {
            saveSettings();
            if (charPlayer == 1) {
                charPlayer = 0;
                cursor = rows;
            } else go(MAIN);
        }
    }

    private void back() {
        switch (state) {
            case WORLD: go(MODE); cursor = worldMode; break;
            case WACT: openWorlds(); break;
            case SHARE:
                closeShare();
                if (receiving) openWorlds();
                else { go(WACT); cursor = 4; }
                break;
            case COPIES: go(WACT); cursor = 2; break;
            case MODE: go(CHAR); charPlayer = twoPlayers ? 1 : 0; cursor = Look.ROWS.length; break;
            case CONFIRM: go(WACT); cursor = confirmKind == 0 ? 3 : 2; break;
            case PAUSE: go(PLAY); break;
            case OPTS:
                if (optPage > 0) {
                    cursor = optPage - 1;
                    optPage = 0;
                } else {
                    go(PAUSE);
                    cursor = 2;
                }
                break;
            case LIST:
                if (listKind == 6 || listKind == 7) subList(5);
                else if (listKind == 17) subList(14);
                else closeList();
                break;
            default: break;
        }
    }

    private void select(String s) {
        if (state == LIST) {
            listSelect(cursor);
            return;
        }
        if (s.startsWith("Conquistas")) {
            openList(2, PAUSE);
            return;
        }
        if (state == OPTS && optPage == 0 && cursor < 3) {
            optPage = cursor + 1;
            cursor = 0;
            return;
        }
        if (state == OPTS && option37(s)) return;
        if (s.equals("Livro da aventura")) {
            go(BOOK);
            toastTime = 0;
            photoFull = false;
            return;
        }
        if (s.startsWith("O que eu faço")) {
            openList(16, PAUSE);
            return;
        }
        if (s.equals("Profissões")) {
            openList(15, PAUSE);
            return;
        }
        if (s.equals("Lugares marcados")) {
            openList(5, PAUSE);
            return;
        }
        if (s.equals("Ferramentas de construção")) {
            openList(8, PAUSE);
            return;
        }
        if (s.equals("Expressões")) {
            openList(9, PAUSE);
            return;
        }
        if (s.equals("Casas prontas")) {
            openList(11, PAUSE);
            return;
        }
        if (s.equals("Minijogos")) {
            openList(10, PAUSE);
            return;
        }
        if (s.equals("Modo foto")) {
            go(PLAY);
            photo = true;
            showToast(touchMode ? "Toque para fotografar  ·  Voltar sai" : gamepadMode ? "R2 ou Quadrado: fotografar  ·  Bola: sair" : "OK: fotografar  ·  Voltar: sair");
            return;
        }
        if (s.equals("1 Jogador") || s.equals("2 Jogadores")) {
            twoPlayers = s.equals("2 Jogadores");
            charPlayer = 0;
            go(CHAR);
        } else if (s.equals("Modo Criativo") || s.equals("Modo Sobrevivência") || s.equals("Modo Parkour")) {
            worldMode = s.equals("Modo Criativo") ? Game.CREATIVE : (s.equals("Modo Sobrevivência") ? Game.SURVIVAL : Game.PARKOUR);
            worldSlot = 0;
            openWorlds();
        } else if (s.equals("Como jogar")) {
            helpReturn = state;
            helpPage = 0;
            state = HELP;
        } else if (s.equals("Sair")) {
            plat.exit();
        } else if (s.equals("Recomeçar percurso")) {
            game.restartParkour();
            go(PLAY);
        } else if (s.equals("Voltar")) {
            back();
        } else if (s.equals("Opções")) {
            go(OPTS);
            optPage = 0;
            cursor = 0;
        } else if (s.startsWith("Tamanho do placar")) {
            hudIdx = (hudIdx + 1) % HUD_SCALE.length;
            saveSettings();
        } else if (s.startsWith("Balanço")) {
            Renderer.bobOn = !Renderer.bobOn;
            saveSettings();
        } else if (s.startsWith("Dificuldade")) {
            if (game != null) {
                game.difficulty = (game.difficulty + 1) % 3;
                showToast(game.difficulty == 0 ? "Pacífico: sem monstros, sem fome, metade do dano"
                        : game.difficulty == 1 ? "Normal" : "Difícil: dano maior e monstros com mais armadura");
            }
        } else if (s.startsWith("Dano entre")) {
            if (game != null) {
                game.pvp = !game.pvp;
                showToast(game.pvp ? "Agora os jogadores podem se acertar" : "Jogadores não se machucam");
            }
        } else if (s.startsWith("Minérios")) {
            TexHi.contrast = !TexHi.contrast;
            renderer.rebuildAtlas();
            saveSettings();
            showToast(TexHi.contrast ? "Minérios com símbolos de alto contraste" : "Minérios normais");
        } else if (s.equals("Continuar")) {
            go(PLAY);
        } else if (s.equals("Mochila")) {
            openInv();
        } else if (s.startsWith("Distância automática")) {
            autoDist = !autoDist;
            autoDrop = 0;
            saveSettings();
        } else if (s.startsWith("Distância")) {
            setDistance((distIdx + 1) % DIST.length);
            saveSettings();
        } else if (s.startsWith("Minimapa")) {
            minimapOn = !minimapOn;
            saveSettings();
        } else if (s.startsWith("Gráficos")) {
            setGraphics(!Renderer.fancy);
            saveSettings();
            showToast(Renderer.fancy ? "Gráficos completos" : "Gráficos leves: mais rápido");
        } else if (s.startsWith("Música")) {
            musicVol = (musicVol + 4) % 5;
            musicOn = musicVol > 0;
            saveSettings();
        } else if (s.startsWith("Sons")) {
            soundVol = (soundVol + 4) % 5;
            soundsOn = soundVol > 0;
            saveSettings();
        } else if (s.equals("Configurar controle")) {
            startRemap();
        } else if (s.equals("Remover jogador 2")) {
            go(PLAY);
            dropPlayer2();
        } else if (s.equals("Salvar e sair")) {
            exitToMain();
        } else if (s.equals("Renascer")) {
            game.respawn();
            go(PLAY);
        }
    }

    private String[] quickOptions() {
        if (game.parkour) return new String[]{"Pular", "Câmera", "Recomeçar", "Pausa"};
        return game.creative ? new String[]{"Mochila", "Pular", game.flying ? "Parar de voar" : "Voar", "Copiar bloco", "Câmera", "Expressões", "Pausa"}
                : new String[]{"Mochila", "Pular", "Câmera", "Expressões", "Pausa"};
    }

    private int quickCount() { return 9 + (game != null ? quickOptions().length : 3); }

    private String quickLabel(int i) {
        if (i < 9) return Items.name(game.inv.id[i]);
        return quickOptions()[i - 9];
    }

    private void quickKey(int nav) {
        int n = quickCount();
        if (nav == K_LEFT) quickCursor = (quickCursor + n - 1) % n;
        else if (nav == K_RIGHT) quickCursor = (quickCursor + 1) % n;
        else if (nav == K_DOWN && quickCursor < 9) quickCursor = 9;
        else if (nav == K_UP && quickCursor >= 9) quickCursor = game.selected;
        else if (nav == K_BACK) go(PLAY);
        else if (nav == K_OK) {
            if (quickCursor < 9) {
                game.selectSlot(quickCursor);
                go(PLAY);
                return;
            }
            String l = quickLabel(quickCursor);
            if (l.equals("Mochila")) openInv();
            else if (l.equals("Pular")) {
                go(PLAY);
                ctl.jumpPulse = 0.25f;
            } else if (l.equals("Voar") || l.equals("Parar de voar")) {
                go(PLAY);
                ctl.toggleFly = true;
            } else if (l.equals("Câmera")) {
                go(PLAY);
                toggleCamera();
            } else if (l.equals("Copiar bloco")) {
                go(PLAY);
                game.pickBlock();
            } else if (l.equals("Recomeçar")) {
                game.restartParkour();
                go(PLAY);
            } else if (l.equals("Pausa")) go(PAUSE);
        }
    }

    /** Linha especial da lista de criacao: consertar o item da mao com experiencia. */
    private static final Recipes.Recipe REPAIR = new Recipes.Recipe(false, -1, 0);

    /**
     * Receitas visiveis (sem bancada so as basicas). A ordem e montada ao abrir a mochila:
     * primeiro o que da para criar agora, depois o resto; continua igual enquanto ela estiver aberta.
     */
    private Recipes.Recipe[] recipes() {
        if (craftCache != null && craftNear == game.nearTable) return craftCache;
        craftNear = game.nearTable;
        java.util.ArrayList<Recipes.Recipe> ok = new java.util.ArrayList<Recipes.Recipe>();
        java.util.ArrayList<Recipes.Recipe> no = new java.util.ArrayList<Recipes.Recipe>();
        int held = game.selectedItem();
        if (craftCat < 2 && Items.maxDurability(held) > 0 && game.inv.wearOf(game.selected) > 0) ok.add(REPAIR);
        for (int i = 0; i < Recipes.ALL.length; i++) {
            Recipes.Recipe r = Recipes.ALL[i];
            if (r.needsTable && !game.nearTable) continue;
            if (craftCat > 0 && Recipes.cat(r.out) != craftCat) continue;
            (r.can(game.inv) ? ok : no).add(r);
        }
        if (!craftOnly || ok.isEmpty()) ok.addAll(no);
        if (ok.isEmpty()) ok.add(REPAIR); // assunto sem receita aqui: nunca deixa a lista vazia
        craftCache = ok.toArray(new Recipes.Recipe[0]);
        return craftCache;
    }

    private boolean craftNear;
    /** Livro de receitas: mostrar so o que da para criar agora. */
    private boolean craftOnly;

    /** Cria a receita; devolve false se nao deu. */
    private boolean craftOne(Recipes.Recipe r, boolean quiet) {
        Inventory inv = game.inv;
        if (r == REPAIR) {
            if (!game.repairHeld()) {
                showToast("Precisa de " + Game.REPAIR_LEVELS + " níveis de experiência");
                return false;
            }
            showToast("Item consertado!");
            craftCache = null;
            return true;
        }
        if (!r.can(inv)) {
            if (!quiet) showToast("Faltam materiais");
            return false;
        }
        if (!Recipes.craft(r, inv)) {
            showToast("Mochila cheia!");
            return false;
        }
        game.album.event(Album.CRAFT, 1);
        return true;
    }

    private void quickMove(Inventory inv, int from) {
        int id = inv.id[from];
        if (id == 0) return;
        if (Items.isArmor(id)) {
            int slot = Inventory.ARMOR0 + Items.armorPiece(id);
            if (inv.id[slot] == 0) {
                inv.swap(from, slot);
                return;
            }
        }
        int a = from < 9 ? 9 : 0, b = from < 9 ? Inventory.MAIN : 9;
        // primeiro junta com pilhas iguais, depois procura espaco vazio
        for (int pass = 0; pass < 2 && inv.id[from] != 0; pass++)
            for (int i = a; i < b && inv.id[from] != 0; i++) {
                if (pass == 0 ? inv.id[i] != id : inv.id[i] != 0) continue;
                inv.moveOrSwap(from, i);
            }
        if (inv.id[from] != 0) showToast(from < 9 ? "Mochila cheia" : "Barra rápida cheia");
    }

    private boolean armorFits(int item, int slot) {
        if (slot < Inventory.ARMOR0 || slot == Inventory.OFFHAND) return true; // mao esquerda aceita qualquer item
        return item == 0 || (Items.isArmor(item) && Items.armorPiece(item) == slot - Inventory.ARMOR0);
    }

    private void closeInv() {
        if (game.openUi == Game.UI_TABLE) game.closeUi();
        go(PLAY);
    }

    private void invKey(int nav) {
        Inventory inv = game.inv;
        if (nav == K_BACK || nav == K_MENU) {
            if (heldSlot >= 0) {
                heldSlot = -1;
                return;
            }
            if (invTab == 0 && !invOnTabs && invCursor < 9) game.selectSlot(invCursor);
            closeInv();
            return;
        }
        if (nav == K_SORT || (invOnTabs && nav == K_ALT && invTab == 0)) {
            if (invTab == 0 && heldSlot < 0) {
                inv.sort();
                click();
                showToast("Mochila organizada");
            }
            return;
        }
        if (nav == K_THROW || nav == K_THROW_ALL) {
            // botao e gatilho analogico chegam juntos: um aperto = um arremesso
            if (invTab == 0 && !invOnTabs && heldSlot < 0 && time - lastThrowAt > 0.2f) {
                lastThrowAt = time;
                if (game.throwSlot(invCursor, nav == K_THROW_ALL)) click();
            }
            return;
        }
        if (nav == K_REW || nav == K_FF) {
            invTab = 1 - invTab;
            invOnTabs = true;
            craftCache = null;
            return;
        }
        if (invOnTabs && nav == K_ALT && invTab == 1 && !game.creative) {
            craftOnly = !craftOnly;
            craftCache = null;
            craftCursor = 0;
            showToast(craftOnly ? "Livro de receitas: só o que dá para criar" : "Livro de receitas: todas as receitas");
            return;
        }
        if (invOnTabs) {
            if (nav == K_LEFT || nav == K_RIGHT || nav == K_OK) {
                invTab = 1 - invTab;
                craftCache = null;
            }
            else if (nav == K_DOWN) invOnTabs = false;
            return;
        }
        if (invTab == 0) {
            // linhas 0..4 = 45 espacos; linha 5 = armadura (4) + mao esquerda
            final int AR = Inventory.MAIN / 9;
            boolean armorRow = invCursor >= Inventory.ARMOR0;
            int col = armorRow ? invCursor - Inventory.ARMOR0 : invCursor % 9, row = armorRow ? AR : invCursor / 9;
            int cols = row == AR ? 5 : 9;
            if (nav == K_LEFT) col = (col + cols - 1) % cols;
            else if (nav == K_RIGHT) col = (col + 1) % cols;
            else if (nav == K_DOWN) {
                if (row < AR - 1) row++;
                else if (row == AR - 1 && !game.creative) {
                    row = AR;
                    col = Math.min(col, 4);
                }
            } else if (nav == K_UP) {
                if (row == 0) {
                    invOnTabs = true;
                    return;
                }
                row--;
            } else if (nav == K_ALT && heldSlot < 0 && invCursor < Inventory.ARMOR0) {
                // Triangulo: manda o item direto entre a barra rapida e a mochila
                quickMove(inv, invCursor);
            } else if (nav == K_OK) {
                if (heldSlot < 0) {
                    if (inv.id[invCursor] != 0) heldSlot = invCursor;
                } else {
                    if (!armorFits(inv.id[heldSlot], invCursor) || !armorFits(inv.id[invCursor], heldSlot)) {
                        showToast("Só armadura do tipo certo vai aí");
                    } else {
                        inv.moveOrSwap(heldSlot, invCursor);
                        heldSlot = -1;
                    }
                }
            }
            invCursor = row == AR ? Inventory.ARMOR0 + Math.min(col, 4) : row * 9 + col;
        } else if (!game.creative) {
            Recipes.Recipe[] rs = recipes();
            int n = rs.length;
            if (craftCursor >= n) craftCursor = n - 1;
            if (nav == K_UP) {
                if (craftCursor == 0) invOnTabs = true;
                else craftCursor--;
            } else if (nav == K_DOWN) craftCursor = Math.min(n - 1, craftCursor + 1);
            else if (nav == K_LEFT || nav == K_RIGHT) setCat((craftCat + (nav == K_RIGHT ? 1 : Recipes.CAT.length - 1)) % Recipes.CAT.length);
            else if (nav == K_OK || nav == K_ALT) {
                // Triangulo cria varias vezes seguidas (ate 8)
                Recipes.Recipe r = rs[craftCursor];
                int times = 0, max = nav == K_ALT && r != REPAIR ? 8 : 1;
                while (times < max && craftOne(r, times > 0)) times++;
                if (times > 0 && r != REPAIR) {
                    showToast("Criado: " + (r.outCount * times) + " " + Items.name(r.out));
                    if (audio != null) audio.play(Audio.CRAFT);
                }
            }
        } else {
            int cols = 8, n = palette.length;
            int col = paletteCursor % cols, row = paletteCursor / cols;
            if (nav == K_LEFT) col = (col + cols - 1) % cols;
            else if (nav == K_RIGHT) col = (col + 1) % cols;
            else if (nav == K_DOWN) row++;
            else if (nav == K_UP) {
                if (row == 0) {
                    invOnTabs = true;
                    return;
                }
                row--;
            } else if (nav == K_OK) {
                int b = palette[paletteCursor];
                inv.id[game.selected] = b;
                inv.count[game.selected] = Items.maxStack(b);
                inv.dmg[game.selected] = 0;
                showToast("Na mão: " + Items.name(b));
            }
            int idx = row * cols + col;
            if (idx >= n) idx = n - 1;
            paletteCursor = idx;
        }
    }

    // ---------------------------------------------------------------- 2.6: telas abertas pelo jogo
    private void handleOpenUi() {
        int u = game.openUi;
        if (u == Game.UI_TABLE) {
            releaseAll();
            openInv();
            invTab = 1;
            craftCursor = 0;
        } else if (u == Game.UI_CHEST || u == Game.UI_FURNACE) {
            releaseAll();
            openContainer();
        } else if (u == Game.UI_TRADE) {
            releaseAll();
            openList(0, PLAY);
        } else if (u == Game.UI_ENCHANT) {
            releaseAll();
            openList(1, PLAY);
        } else if (u == Game.UI_BREW) {
            releaseAll();
            openList(3, PLAY);
        } else if (u == Game.UI_ANVIL) {
            releaseAll();
            openList(4, PLAY);
        } else if (u == Game.UI_FAIR) {
            releaseAll();
            openList(13, PLAY);
        } else if (u == Game.UI_CARE) {
            releaseAll();
            openList(12, PLAY);
        } else if (u == Game.UI_SIGN) {
            releaseAll();
            signBuf = game.signText(game.signX, game.signY, game.signZ);
            go(SIGNKB);
        } else if (u == Game.UI_POT) {
            releaseAll();
            openList(14, PLAY);
        } else if (u == Game.UI_JAM) {
            releaseAll();
            go(JAM);
        } else if (u == Game.UI_PAINT) {
            releaseAll();
            go(PAINT);
            cursor = 119;
            paintLast = 119;
            paintPen = false;
            paintUndo.clear();
        }
    }

    /** Lista: 0 troca com morador, 1 encantamento, 2 conquistas. */
    public int listKindTest() { return listKind; }

    private void openList(int kind, int ret) {
        if (state == PLAY) releaseAll();
        listKind = kind;
        listReturn = ret;
        state = LIST;
        cursor = 0;
    }

    private void closeList() {
        if (listReturn == PLAY) {
            game.closeUi();
            go(PLAY);
        } else {
            state = listReturn;
            cursor = 0;
            point(listKind == 15 ? "Profissões" : listKind == 16 ? "O que eu faço" : listKind == 9 ? "Expressões" : listKind == 10 ? "Minijogos" : listKind == 11 ? "Casas" : listKind == 5 ? "Lugares" : listKind == 8 ? "Ferramentas de" : "Conquistas");
        }
    }

    private static final String[] ROMAN = {"", "I", "II", "III"};

    private String enchLabel(Inventory inv, int slot) {
        int e = inv.ench(slot);
        return e == 0 ? "" : " (" + Items.enchantName(inv.id[slot], inv.enchType(slot)) + " " + ROMAN[e] + ")";
    }

    private String[] listItems() {
        if (game == null) return new String[]{"Fechar"};
        if (listKind >= 5) return listItems37();
        if (listKind == 0) {
            Mob v = game.tradeMob;
            if (v == null) return new String[]{"Fechar"};
            int[][] o = game.offers(v);
            int[] q = game.quest(v);
            String[] r = new String[o.length + 3];
            r[0] = q == null ? "Pedido de hoje: entregue ✓ (volte amanhã)"
                    : "PEDIDO: " + q[1] + " " + Items.name(q[0]) + "  →  " + q[3] + " " + Items.name(q[2]) + " + XP  (tem "
                    + game.inv.total(q[0]) + ")";
            for (int i = 0; i < o.length; i++) {
                boolean can = game.inv.total(o[i][0]) >= o[i][1];
                r[i + 1] = o[i][1] + " " + Items.name(o[i][0]) + "  →  " + o[i][3] + " " + Items.name(o[i][2]) + (can ? "" : "   (falta)");
            }
            r[o.length + 1] = game.story == null ? "HISTÓRIA" : game.story.line(v);
            r[o.length + 2] = "Fechar";
            if (v.settler >= 0 && game.village.byId(v.settler) != null)
                r = insert(r, o.length + 2, game.village.byId(v.settler).helper ? "AJUDANTE: cuidando da roça  (parar)" : "AJUDANTE: pedir ajuda na roça");
            return r;
        }
        if (listKind == 1) {
            int id = game.selectedItem();
            int[] ty = Items.enchantTypes(id);
            if (ty.length == 0) return new String[]{"Segure uma ferramenta, arma ou armadura · Fechar"};
            String[] r = new String[ty.length * 3 + 1];
            for (int k = 0; k < ty.length; k++)
                for (int l = 1; l <= 3; l++)
                    r[k * 3 + l - 1] = Items.enchantName(id, ty[k]) + " " + ROMAN[l] + ": " + Items.enchantEffect(id, ty[k]) + "   ("
                            + Game.enchantCost(l, id) + " níveis)" + (game.inv.ench(game.selected, ty[k]) >= l ? " ✓" : "");
            r[ty.length * 3] = "Fechar";
            return r;
        }
        if (listKind == 3) {
            String[] r = new String[Game.BREWS.length + 1];
            boolean water = game.creative || game.inv.total(Items.BOTTLE_WATER) > 0;
            for (int i = 0; i < Game.BREWS.length; i++) {
                boolean can = water && (game.creative || game.inv.total(Game.BREWS[i][0]) > 0);
                r[i] = Items.name(Game.BREWS[i][1]) + "  ←  frasco de água + " + Items.name(Game.BREWS[i][0]) + (can ? "" : "   (falta)");
            }
            r[Game.BREWS.length] = "Fechar";
            return r;
        }
        if (listKind == 4) {
            int[] sl = game.anvilSlots();
            String[] r = new String[sl.length + 1];
            for (int i = 0; i < sl.length; i++) {
                int s = sl[i], id = game.inv.id[s], max = Items.maxDurability(id);
                int pct = max > 0 ? Math.round(100f * (max - game.inv.wearOf(s)) / max) : 100;
                int mat = Game.repairMaterial(id), u = game.repairUnits(s);
                boolean can = game.creative || (game.inv.total(mat) > 0 && game.xpLevel() >= Game.ANVIL_LEVELS);
                r[i] = Items.name(id) + " (" + pct + "%)  ←  " + u + " " + Items.name(mat) + " + " + Game.ANVIL_LEVELS + " nível"
                        + (can ? "" : "   (falta)");
            }
            r[sl.length] = sl.length == 0 ? "Nada gasto para consertar · Fechar" : "Fechar";
            return r;
        }
        return new String[]{"Voltar"};
    }

    private static String hearts(Mob m) { return "♥♥♥♡♡♡".substring(3 - m.friend(), 6 - m.friend()); }

    private String listTitle() {
        if (listKind == 9) return "Expressões";
        if (listKind == 16) return "O que eu faço agora?";
        if (listKind == 17) return "Caderno de receitas · " + game.kitchen.count() + " de 12";
        if (listKind == 15) return "Profissões" + (coop() ? " de " + Records.PLAYER[game.cur] : "");
        if (listKind == 14) {
            String r = "";
            for (int id : game.kitchen.pot[game.cur]) r += (r.isEmpty() ? "" : " + ") + Items.name(id);
            return "Panelão: " + (r.isEmpty() ? "escolha 2 ou 3 ingredientes" : r);
        }
        if (listKind == 13) return "Feira da vila · você tem " + game.inv.total(Items.EMERALD) + " esmeraldas";
        if (listKind == 11) return "Casas prontas";
        if (listKind == 12) return game.careMob == null ? "Bichinho" : (game.careMob.name.length() > 0 ? game.careMob.name : "Bichinho")
                + "  ·  alegria " + Math.round(game.careMob.happy) + "%  ·  amizade " + hearts(game.careMob);
        if (listKind == 10 && !coop()) return "Minijogos";
        if (listKind == 10) return "Minijogos  ·  vitórias: " + game.mini.wins[0] + " x " + game.mini.wins[1];
        if (listKind == 5) return "Lugares marcados";
        if (listKind == 6) return "Que lugar é este?";
        if (listKind == 7) return markSel < game.marks.size() ? game.marks.get(markSel).name : "Lugar";
        if (listKind == 8) return "Ferramentas de construção" + (game.selVolume() > 0 ? " · área de " + game.selVolume() + " blocos" : "");
        if (listKind == 0) {
            Mob v = game.tradeMob;
            String job = v == null ? "Morador" : Game.JOB_NAME[Math.max(0, Math.min(Game.JOB_NAME.length - 1, v.job))];
            return (v != null && v.name.length() > 0 ? v.name + ", " : "") + job + " · você tem " + game.inv.total(Items.EMERALD) + " esmeraldas";
        }
        if (listKind == 3) return "Suporte de poções · " + game.inv.total(Items.BOTTLE_WATER) + " frascos de água";
        if (listKind == 4) return "Bigorna · nível " + game.xpLevel();
        int held = game.selectedItem();
        String item = held == 0 ? "nada na mão" : Items.name(held);
        return "Encantar: " + item + enchLabel(game.inv, game.selected) + " · nível " + game.xpLevel();
    }

    private void listSelect(int i) {
        if (listKind >= 5) {
            listSelect37(i);
            return;
        }
        String[] it = listItems();
        if (i >= it.length - 1) {
            closeList();
            return;
        }
        if (listKind == 0) {
            Mob v = game.tradeMob;
            if (v == null) return;
            if (i == 0) {
                String err = game.completeQuest(v);
                showToast(err == null ? "Pedido entregue! Obrigado" : err);
                return;
            }
            if (i == game.offers(v).length + 2) {
                showToast(game.village.toggleHelper(v));
                return;
            }
            if (i > game.offers(v).length) {
                if (game.story != null) showToast(game.story.talk(v));
                return;
            }
            int[] o = game.offers(v)[i - 1];
            if (game.trade(o)) showToast("Troca feita: " + o[3] + " " + Items.name(o[2]));
            else showToast("Faltam " + Items.name(o[0]));
        } else if (listKind == 1) {
            int[] ty = Items.enchantTypes(game.selectedItem());
            if (i / 3 >= ty.length) return;
            String err = game.enchant(i % 3 + 1, ty[i / 3]);
            showToast(err == null ? "Encantado:" + enchLabel(game.inv, game.selected) : err);
        } else if (listKind == 4) {
            int[] sl = game.anvilSlots();
            if (i >= sl.length) return;
            String name = Items.name(game.inv.id[sl[i]]);
            String err = game.anvilRepair(sl[i]);
            showToast(err == null ? name + " consertado" : err);
        } else if (listKind == 3) {
            String err = game.brew(i);
            showToast(err == null ? "Pronto: " + Items.name(Game.BREWS[i][1]) : err);
        }
    }

    private String pauseTitle() {
        if (game == null) return "Pausa";
        return "Pausa · Dia " + game.day() + (seasonsOn ? " · " + Game.SEASON_NAME[game.season()] : "") + " · X " + (int) Math.floor(game.p.x) + "  Y " + (int) Math.floor(game.p.y)
                + "  Z " + (int) Math.floor(game.p.z);
    }

    // ---------------------------------------------------------------- 2.6: conquistas
    private void achKey(int nav) {
        int n = Game.ACH_NAME.length, half = (n + 1) / 2;
        if (nav == K_BACK || nav == K_MENU || (nav == K_OK && cursor == n)) {
            closeList();
            return;
        }
        if (cursor == n) {
            if (nav == K_UP) cursor = half - 1;
            return;
        }
        int col = cursor / half, row = cursor % half;
        if (nav == K_UP && row > 0) row--;
        else if (nav == K_DOWN) {
            if (row == half - 1) {
                cursor = n;
                return;
            }
            row++;
        } else if (nav == K_LEFT || nav == K_RIGHT) col = 1 - col;
        cursor = Math.min(n - 1, col * half + row);
    }

    private void drawAch(Painter p, float s) {
        Game g = game;
        int n = Game.ACH_NAME.length, half = (n + 1) / 2;
        float W = p.width(), H = p.height();
        p.text("Conquistas " + g.achCount() + "/" + n, W / 2, 56 * s, 36 * s, TEXT, 1);
        float colW = 560 * s, gap = 16 * s, x0 = (W - 2 * colW - gap) / 2, top = 80 * s;
        float ih = (H - top - 140 * s) / half;
        for (int i = 0; i < n; i++) {
            int col = i / half, row = i % half;
            float x = x0 + col * (colW + gap), y = top + row * ih;
            boolean has = g.hasAch(i), f = cursor == i;
            p.rect(x, y, colW, ih - 6 * s, f ? 0xFF3A4660 : PANEL);
            if (f) p.rectStroke(x, y, colW, ih - 6 * s, 3 * s, ACCENT);
            p.rect(x + 10 * s, y + 10 * s, ih - 26 * s, ih - 26 * s, has ? 0xFF3CB04A : 0xFF40404A);
            p.text(has ? "✓" : "?", x + 10 * s + (ih - 26 * s) / 2, y + (ih - 6 * s) * 0.5f + 9 * s, 26 * s, TEXT, 1);
            float tx = x + ih;
            p.text(Game.ACH_NAME[i], tx, y + (ih - 6 * s) * 0.42f, 22 * s, has ? 0xFFFFD84A : TEXT, 0);
            p.text(Game.ACH_HINT[i], tx, y + (ih - 6 * s) * 0.42f + 22 * s, 16 * s, DIM, 0);
            hit(x, y, colW, ih - 6 * s, H_MENU, i);
        }
        float bw = 260 * s, bx = (W - bw) / 2, by = H - 120 * s;
        boolean f = cursor == n;
        p.rect(bx, by, bw, 50 * s, f ? ACCENT : PANEL);
        p.text("Voltar", W / 2, by + 34 * s, 24 * s, f ? 0xFF1A1A1A : TEXT, 1);
        hit(bx, by, bw, 50 * s, H_MENU, n);
    }

    // ---------------------------------------------------------------- 2.6: teclado da placa
    private int listKind, listReturn;
    private String signBuf = "";

    private static final String KB_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.,!?";
    private static final String[] KB_SPECIAL = {"Espaço", "Apagar", "Pronto"};
    private static final int SIGN_MAX = 18;

    private void signKey(int nav) {
        int nChars = KB_CHARS.length(); // 40 = 4 linhas de 10
        int c = cursor;
        if (nav == K_BACK && pinning) {
            pinning = false;
            go(SHARE);
            return;
        }
        if (nav == K_BACK) {
            if (nick > 0) {
                nickDone();
                return;
            }
            if (petNaming) {
                petNaming = false;
                game.closeUi();
                go(PLAY);
                return;
            }
            if (renaming) {
                renaming = false;
                go(WACT);
                cursor = 1;
                return;
            }
            game.closeUi();
            go(PLAY);
            return;
        }
        if (nav == K_MENU) c = nChars + 2;
        if (nav == K_ALT) {
            if (signBuf.length() > 0) signBuf = signBuf.substring(0, signBuf.length() - 1);
            return;
        }
        if (c < nChars) {
            int row = c / 10, col = c % 10;
            if (nav == K_LEFT) col = (col + 9) % 10;
            else if (nav == K_RIGHT) col = (col + 1) % 10;
            else if (nav == K_UP) row = Math.max(0, row - 1);
            else if (nav == K_DOWN) {
                if (row == 3) {
                    cursor = nChars + Math.min(2, col * 3 / 10);
                    return;
                }
                row++;
            }
            c = row * 10 + col;
        } else {
            int k = c - nChars;
            if (nav == K_LEFT) k = (k + 2) % 3;
            else if (nav == K_RIGHT) k = (k + 1) % 3;
            else if (nav == K_UP) {
                cursor = 30 + Math.min(9, k * 4 + 1);
                return;
            }
            c = nChars + k;
        }
        cursor = c;
        if (nav == K_OK || nav == K_MENU) {
            if (c < nChars) {
                if (signBuf.length() < SIGN_MAX) signBuf += KB_CHARS.charAt(c);
            } else if (c == nChars) {
                if (signBuf.length() < SIGN_MAX && signBuf.length() > 0) signBuf += " ";
            } else if (c == nChars + 1) {
                if (signBuf.length() > 0) signBuf = signBuf.substring(0, signBuf.length() - 1);
            } else if (pinning) {
                pinning = false;
                go(SHARE);
                share.fetch(shareHost, signBuf.trim(), plat.dataDir());
            } else if (nick > 0) {
                Records.PLAYER[nick - 1] = signBuf.trim().length() == 0 ? "Jogador " + nick : signBuf.trim();
                saveSettings();
                nickDone();
            } else if (petNaming) {
                petNaming = false;
                if (game.careMob != null) {
                    game.careMob.name = signBuf.trim();
                    if (signBuf.trim().length() > 0) showToast("Agora ele se chama " + signBuf.trim() + "!");
                }
                game.closeUi();
                go(PLAY);
            } else if (renaming) {
                renaming = false;
                Saves.setName(slotDir(), signBuf.trim());
                openWorlds();
                showToast("Nome salvo");
            } else {
                game.setSign(signBuf.trim());
                game.closeUi();
                go(PLAY);
                showToast("Placa escrita");
            }
        }
    }

    private void drawSignKb(Painter p, float s) {
        float W = p.width(), H = p.height();
        p.text(pinning ? "Digite o código de 4 números do outro aparelho" : nick > 0 ? "Nome do jogador " + nick : petNaming ? "Nome do bichinho" : renaming ? "Nome do mundo" : "Escreva na placa", W / 2, 70 * s, 34 * s, TEXT, 1);
        float bw = 620 * s, bx = (W - bw) / 2;
        p.rect(bx, 96 * s, bw, 64 * s, 0xFFB08850);
        p.rectStroke(bx, 96 * s, bw, 64 * s, 3 * s, 0xFF5A3E1E);
        boolean blink = (int) (time * 2) % 2 == 0;
        p.text(signBuf + (blink ? "_" : " "), W / 2, 140 * s, 32 * s, 0xFF2A1A0A, 1);
        int nChars = KB_CHARS.length();
        float kw = 74 * s, kh = 64 * s, kg = 8 * s, kx = (W - (10 * kw + 9 * kg)) / 2, ky = 190 * s;
        for (int i = 0; i < nChars; i++) {
            float x = kx + (i % 10) * (kw + kg), y = ky + (i / 10) * (kh + kg);
            boolean f = cursor == i;
            p.rect(x, y, kw, kh, f ? ACCENT : PANEL);
            p.text(String.valueOf(KB_CHARS.charAt(i)), x + kw / 2, y + kh * 0.66f, 30 * s, f ? 0xFF1A1A1A : TEXT, 1);
            hit(x, y, kw, kh, H_MENU, i);
        }
        float sw = (10 * kw + 9 * kg - 2 * kg) / 3, sy = ky + 4 * (kh + kg);
        for (int k = 0; k < 3; k++) {
            float x = kx + k * (sw + kg);
            boolean f = cursor == nChars + k;
            p.rect(x, sy, sw, kh, f ? ACCENT : PANEL);
            p.text(KB_SPECIAL[k], x + sw / 2, sy + kh * 0.64f, 26 * s, f ? 0xFF1A1A1A : TEXT, 1);
            hit(x, sy, sw, kh, H_MENU, nChars + k);
        }
        p.text(gamepadMode ? "X: letra   Triângulo: apagar   Options: pronto   Bola: cancelar"
                : "OK: letra   Voltar: cancelar", W / 2, sy + kh + 50 * s, 20 * s, DIM, 1);
    }

    // ---------------------------------------------------------------- 2.6: HUD extra
    private final int[] mapCol = new int[33 * 33];
    /** 3.0: minimapa no canto (um por jogador). */
    public boolean minimapOn = true;
    private final int[][] miniCol = new int[2][21 * 21];
    private final float[] miniTimer = {99, 99};
    private final int[] miniCx = {Integer.MIN_VALUE, Integer.MIN_VALUE}, miniCz = new int[2];
    private float mapTimer = 99;
    private int mapCx = Integer.MIN_VALUE, mapCz;

    private static int mapColor(int b) {
        switch (b) {
            case Blocks.GRASS: return 0xFF5DA03A;
            case Blocks.SAND: return 0xFFE0D090;
            case Blocks.WATER: case Blocks.FLOW: return 0xFF3A6FD8;
            case Blocks.LAVA: return 0xFFFF6A10;
            case Blocks.EMBERSTONE: case Blocks.EMBER_ORE: return 0xFF7A2620;
            case Blocks.ASH: return 0xFF5C5450;
            case Blocks.BASALT: return 0xFF3A383E;
            case Blocks.GLOW_CRYSTAL: return 0xFFF8D070;
            case Blocks.RUNESTONE: case Blocks.PORTAL: return 0xFFB04898;
            case Blocks.SNOW: return 0xFFF2F6FA;
            case Blocks.LEAVES: return 0xFF2F7A2A;
            case Blocks.LOG: case Blocks.PLANKS: return 0xFF8A6238;
            case Blocks.DIRT: return 0xFF7A5634;
            case Blocks.AIR: return 0xFF101418;
            case Blocks.SNOW_GRASS: return 0xFFDDE8EE;
            case Blocks.SWAMP_GRASS: return 0xFF4D7A3A;
            case Blocks.DRY_GRASS: return 0xFFB0A64C;
            case Blocks.BIRCH_LOG: return 0xFFE4E2D6;
            case Blocks.MUSH_CAP: return 0xFFC42824;
            case Blocks.MUSH_STEM: return 0xFFDED6BE;
            case Blocks.SANDSTONE: return 0xFFD8C484;
            case Blocks.CLAY: return 0xFFA0A6B4;
            case Blocks.ICE: return 0xFF9CC8F0;
            case Blocks.TALL_GRASS: case Blocks.FLOWER_RED: case Blocks.FLOWER_YELLOW: case Blocks.FLOWER_BLUE:
            case Blocks.DAISY: return 0xFF5DA03A;
            case Blocks.FARMLAND: case Blocks.WHEAT: case Blocks.CARROTS: case Blocks.POTATOES: case Blocks.CORN: return 0xFF8A6A30;
            case Blocks.SEAGRASS: case Blocks.KELP: case Blocks.ANEMONE: return 0xFF3A6FD8;
            default: return Blocks.isWool(b) ? 0xFFD0D0D0 : 0xFF888890;
        }
    }

    private void drawHud26(Painter p, float s) {
        Game g = game;
        int W = p.width();
        int held = g.selectedItem();
        // barra do chefe (procura antes para o aviso de conquista ficar abaixo dela)
        Mob boss = null;
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            if ((m.type == Mob.BOSS || m.bigBoss()) && Math.abs(m.x - g.p.x) < 64 && Math.abs(m.z - g.p.z) < 64) boss = m;
        }
        // aviso de conquista (so jogando, para nao cobrir o titulo dos menus)
        if (state == PLAY && g.lastAchTime > 0 && g.lastAch.length() > 0) {
            String t = "Conquista: " + g.lastAch;
            float w = p.textWidth(t, 26 * s) + 90 * s, x = (W - w) / 2, y = free(x, 20 * s, w, 56 * s, 4 * s);
            p.rect(x, y, w, 56 * s, 0xE0202838);
            p.rectStroke(x, y, w, 56 * s, 3 * s, 0xFFFFD84A);
            p.tile(Tex.I_TOTEM, x + 12 * s, y + 8 * s, 40 * s);
            p.text(t, x + 62 * s, y + 38 * s, 26 * s, 0xFFFFD84A, 0);
        }
        if (boss != null) {
            float bw = bossW, bx = bossX, by = 14 * s;
            p.text(Adventure.bossName(boss), bx + bw / 2, by + 22 * s, 24 * s, boss.type == Mob.BOSS ? 0xFFE070FF : 0xFFFFFFFF, 1);
            p.rect(bx, by + 32 * s, bw, 16 * s, 0xAA000000);
            p.rect(bx, by + 32 * s, bw * Math.max(0, boss.health / boss.maxHealth), 16 * s, Adventure.bossColor(boss));
            p.rectStroke(bx, by + 32 * s, bw, 16 * s, 2 * s, 0xFFFFFFFF);
        }
        // bussola: aponta para o ponto de renascer (cama)
        if (held == Items.COMPASS) {
            double dx = g.spawnX - g.p.x, dz = g.spawnZ - g.p.z;
            double dist = Math.sqrt(dx * dx + dz * dz);
            // angulo relativo: 0 = em frente
            double ang = Math.atan2(-dx, -dz) - g.p.yaw;
            int dir = (int) Math.round(ang / (Math.PI / 4));
            dir = ((dir % 8) + 8) % 8;
            String[] arrows = {"↑", "↖", "←", "↙", "↓", "↘", "→", "↗"};
            float cx = W - 110 * s, cy = 130 * s;
            p.rect(cx - 80 * s, cy - 80 * s, 160 * s, 130 * s, 0xB0000000);
            p.text(dist < 2 ? "•" : arrows[dir], cx, cy, 64 * s, 0xFFFF5050, 1);
            p.text(dist < 2 ? "Você chegou" : (int) dist + " blocos", cx, cy + 36 * s, 20 * s, TEXT, 1);
        }
        // efeitos de pocao ativos
        {
            float ey = 120 * s;
            float[] tm = {g.p.nightVision, g.p.jumpBoost, g.p.speedBoost, g.p.strength, g.p.waterBreath, g.p.fireResist};
            String[] nm = {"Visão noturna", "Salto", "Velocidade", "Força", "Respirar na água", "Resistência ao fogo"};
            int[] col = {0xFF8090FF, 0xFF70E070, 0xFF90D8FF, 0xFFFF8060, 0xFF60D0E0, 0xFFFFB040};
            for (int k = 0; k < tm.length; k++) {
                if (tm[k] <= 0) continue;
                int sec = (int) tm[k];
                ey = free(20 * s, ey - 24 * s, 250 * s, 32 * s, 4 * s) + 24 * s;
                p.rect(20 * s, ey - 24 * s, 250 * s, 32 * s, 0x90000000);
                p.text(nm[k] + "  " + sec / 60 + ":" + (sec % 60 < 10 ? "0" : "") + sec % 60, 32 * s, ey, 20 * s, col[k], 0);
                ey += 38 * s;
            }
        }
        // relogio: hora do dia, dia e aviso da noite
        if (held == Items.CLOCK) {
            // ciclo do jogo: 0 = 6h (manha), 0.62 por do sol, 0.68..0.94 noite
            float t = (float) ((g.time % Game.DAY_LENGTH) / Game.DAY_LENGTH);
            int mins = (int) ((t * 24 + 6) % 24 * 60);
            boolean night = t >= 0.65f && t < 0.96f;
            float cx = W - 130 * s, cy = 110 * s;
            p.rect(cx - 110 * s, cy - 70 * s, 220 * s, 140 * s, 0xB0000000);
            p.text((night ? "☾ " : "☀ ") + String.format("%02d:%02d", mins / 60, (mins % 60) / 10 * 10), cx, cy - 10 * s, 40 * s,
                    night ? 0xFFB0C0FF : 0xFFFFD84A, 1);
            p.text("Dia " + g.day(), cx, cy + 24 * s, 20 * s, TEXT, 1);
            float left = night ? 0 : ((t < 0.65f ? 0.65f : 1.65f) - t) * Game.DAY_LENGTH;
            p.text(night ? "Noite: cuidado!" : (left < 60 ? "Anoitece em " + (int) left + " s" : "Anoitece em " + (int) (left / 60) + " min"),
                    cx, cy + 50 * s, 18 * s, night ? 0xFFFF8080 : TEXT, 1);
        }
        // minimapa: canto superior direito, quando a mao nao tem mapa, bussola ou relogio
        if (minimapOn && state == PLAY && held != Items.MAP && held != Items.COMPASS && held != Items.CLOCK) {
            int who = Math.max(0, Math.min(1, g.cur));
            int[] col = miniCol[who];
            int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z);
            miniTimer[who] += 1 / 30f;
            if (miniTimer[who] > 1f || Math.abs(px - miniCx[who]) > 2 || Math.abs(pz - miniCz[who]) > 2) {
                miniTimer[who] = 0;
                miniCx[who] = px;
                miniCz[who] = pz;
                for (int j = 0; j < 21; j++)
                    for (int i = 0; i < 21; i++) {
                        int wx = px + (i - 10) * 2, wz = pz + (j - 10) * 2;
                        int ty = g.world.top(wx, wz);
                        col[j * 21 + i] = ty < 0 ? 0xFF101418 : mapColor(g.world.get(wx, ty, wz));
                    }
            }
            float cs = 6 * s, size = 21 * cs, mx = W - size - 20 * s, my = miniY(W, s); // tela estreita: embaixo dos textos
            p.rect(mx - 4 * s, my - 4 * s, size + 8 * s, size + 8 * s, 0xC0302418);
            for (int j = 0; j < 21; j++)
                for (int i = 0; i < 21; i++) p.rect(mx + i * cs, my + j * cs, cs, cs, col[j * 21 + i]);
            // jogador no centro e um ponto mostrando para onde olha
            float ccx = mx + 10.5f * cs, ccy = my + 10.5f * cs;
            p.rect(ccx - cs * 0.8f, ccy - cs * 0.8f, cs * 1.6f, cs * 1.6f, 0xFFFF3030);
            float lx = (float) -Math.sin(g.p.yaw), lz = (float) -Math.cos(g.p.yaw);
            p.rect(ccx + lx * cs * 2.2f - cs * 0.45f, ccy + lz * cs * 2.2f - cs * 0.45f, cs * 0.9f, cs * 0.9f, 0xFFFFFFFF);
            int sx = (int) Math.round((g.spawnX - px) / 2.0) + 10, sz = (int) Math.round((g.spawnZ - pz) / 2.0) + 10;
            if (sx >= 0 && sx < 21 && sz >= 0 && sz < 21) p.rect(mx + sx * cs, my + sz * cs, cs, cs, 0xFFFFE060);
            if (g.p.deathMark) {
                // X vermelho onde morreu; fora do mapa, fica na borda apontando o lado
                int ddx = Math.max(0, Math.min(20, (int) Math.round((g.p.deathX - px) / 2.0) + 10));
                int ddz = Math.max(0, Math.min(20, (int) Math.round((g.p.deathZ - pz) / 2.0) + 10));
                p.text("✕", mx + (ddx + 0.5f) * cs, my + (ddz + 0.5f) * cs + 8 * s, 24 * s, 0xFFFF4040, 1);
            }
            for (int i = 0; i < g.marks.size(); i++) {
                Game.Mark m = g.marks.get(i);
                if (!m.show || !g.markHere(m)) continue;
                int ix = Math.max(0, Math.min(20, (int) Math.round((m.x - px) / 2.0) + 10));
                int iz = Math.max(0, Math.min(20, (int) Math.round((m.z - pz) / 2.0) + 10));
                p.rect(mx + ix * cs - s, my + iz * cs - s, cs + 2 * s, cs + 2 * s, 0xFF101010);
                p.rect(mx + ix * cs, my + iz * cs, cs, cs, Game.markColor(m));
            }
            p.text("N", mx + size / 2, my - 8 * s, 16 * s, TEXT, 1);
        }
        // mapa: arredores vistos de cima
        if (held == Items.MAP) {
            int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z);
            mapTimer += 1 / 30f;
            if (mapTimer > 0.5f || Math.abs(px - mapCx) > 1 || Math.abs(pz - mapCz) > 1) {
                mapTimer = 0;
                mapCx = px;
                mapCz = pz;
                for (int j = 0; j < 33; j++)
                    for (int i = 0; i < 33; i++) {
                        int wx = px + (i - 16) * 2, wz = pz + (j - 16) * 2;
                        int ty = g.world.top(wx, wz);
                        mapCol[j * 33 + i] = ty < 0 ? 0xFF101418 : mapColor(g.world.get(wx, ty, wz));
                    }
            }
            float cs = 7 * s, size = 33 * cs, mx = W - size - 24 * s, my = (touchMode ? 90 : 24) * s;
            p.rect(mx - 6 * s, my - 6 * s, size + 12 * s, size + 12 * s, 0xFFC8B080);
            for (int j = 0; j < 33; j++)
                for (int i = 0; i < 33; i++) p.rect(mx + i * cs, my + j * cs, cs, cs, mapCol[j * 33 + i]);
            p.rect(mx + 16 * cs - cs * 0.5f, my + 16 * cs - cs * 0.5f, cs * 2, cs * 2, 0xFFFF3030);
            // ponto de renascer
            int sx = (int) Math.round((g.spawnX - px) / 2) + 16, sz = (int) Math.round((g.spawnZ - pz) / 2) + 16;
            if (sx >= 0 && sx < 33 && sz >= 0 && sz < 33) p.rect(mx + sx * cs, my + sz * cs, cs, cs, 0xFFFFFFFF);
            p.text("Mapa (norte em cima)", mx + size / 2, my + size + 30 * s, 18 * s, TEXT, 1);
        }
        // texto da placa mirada
        if (state == PLAY && g.hasHit && g.hit != null && g.hit.block == Blocks.SIGN) {
            String t = g.signText(g.hit.x, g.hit.y, g.hit.z);
            if (t.length() > 0) banner(p, s, "“" + t + "”", p.height() / 2f - 50 * s);
        }
        if (state == PLAY && g.blocking)
            p.tile(Tex.I_SHIELD, W / 2f + 40 * s, p.height() / 2f - 24 * s, 48 * s);
    }

    // ---------------------------------------------------------------- bau e fornalha
    private void openContainer() {
        state = CONTAINER;
        ctSection = 0;
        ctCursor = 0;
    }

    /** Move a pilha inteira para o outro lado. */
    private void transfer() {
        Container ct = game.openContainer;
        Inventory inv = game.inv;
        if (ctSection == 0) {
            int slot = ctCursor;
            if (ct.inv.id[slot] == 0) return;
            int left = inv.add(ct.inv.id[slot], ct.inv.count[slot], ct.inv.dmg[slot]);
            if (left == ct.inv.count[slot]) {
                showToast("Mochila cheia!");
                return;
            }
            if (left == 0) ct.inv.clearSlot(slot);
            else ct.inv.count[slot] = left;
            if (audio != null) audio.play(Audio.PICKUP);
        } else {
            int slot = ctCursor;
            int id = inv.id[slot];
            if (id == 0) return;
            if (Blocks.oven(ct.type)) {
                int target;
                if (Container.smelt(id) != 0 && (ct.inv.id[Container.IN] == 0 || ct.inv.id[Container.IN] == id)) target = Container.IN;
                else if (Container.fuel(id) > 0 && (ct.inv.id[Container.FUEL] == 0 || ct.inv.id[Container.FUEL] == id)) target = Container.FUEL;
                else {
                    showToast(Container.smelt(id) != 0 || Container.fuel(id) > 0 ? "Espaço ocupado" : "Isso não vai na fornalha");
                    return;
                }
                int max = Items.maxStack(id);
                int k = Math.min(inv.count[slot], max - (ct.inv.id[target] == id ? ct.inv.count[target] : 0));
                if (k <= 0) return;
                ct.inv.id[target] = id;
                ct.inv.count[target] += k;
                inv.count[slot] -= k;
                if (inv.count[slot] <= 0) inv.clearSlot(slot);
            } else {
                int left = ct.inv.add(id, inv.count[slot], inv.dmg[slot]);
                if (left == inv.count[slot]) {
                    showToast("Baú cheio!");
                    return;
                }
                if (left == 0) inv.clearSlot(slot);
                else inv.count[slot] = left;
            }
            if (audio != null) audio.play(Audio.PICKUP);
        }
    }

    private void containerKey(int nav) {
        Container ct = game.openContainer;
        if (ct == null || nav == K_BACK || nav == K_MENU) {
            game.closeUi();
            go(PLAY);
            return;
        }
        int topCols = ct.chest() ? 9 : 3, topRows = ct.chest() ? 3 : 1;
        int cols = ctSection == 0 ? topCols : 9;
        int rows = ctSection == 0 ? topRows : Inventory.MAIN / 9;
        int col = ctCursor % cols, row = ctCursor / cols;
        if (wide()) { // bau e mochila lado a lado: esquerda e direita passam de um para o outro
            if (nav == K_RIGHT && ctSection == 0 && col == cols - 1) {
                ctSection = 1;
                ctCursor = row * 9;
                return;
            }
            if (nav == K_LEFT && ctSection == 1 && col == 0) {
                ctSection = 0;
                ctCursor = Math.min(row, topRows - 1) * topCols + topCols - 1;
                return;
            }
        }
        if (nav == K_LEFT) col = (col + cols - 1) % cols;
        else if (nav == K_RIGHT) col = (col + 1) % cols;
        else if (nav == K_UP) {
            if (row > 0) row--;
            else if (ctSection == 1) {
                ctSection = 0;
                ctCursor = Math.min(col, topCols - 1) + (topRows - 1) * topCols;
                return;
            }
        } else if (nav == K_DOWN) {
            if (row < rows - 1) row++;
            else if (ctSection == 0) {
                ctSection = 1;
                ctCursor = ct.chest() ? col : col * 3;
                return;
            }
        } else if (nav == K_OK) {
            transfer();
            return;
        }
        ctCursor = row * cols + col;
    }

    private void showToast(String s) {
        toast = s;
        toastTime = 2f;
    }

    // ================================================================ quadro
    /** Dica de botoes do controle remoto: aparece ao entrar no jogo ou trocar entre andar/mirar e some. */
    public static final float HINT_TIME = 8f;
    public float hintT;
    private boolean hintAim;

    private final float[] holdT = new float[2];
    private float dDownT, lastThrowAt = -9;
    private boolean menuLt, menuRt;
    private boolean dDownAll;

    public void tick(float dt) {
        seasonTick();
        if (state == PLAY && dDown && game != null && !dDownAll && !coop()) {
            dDownT += dt;
            if (dDownT > 0.6f) {
                dDownAll = true;
                game.throwSlot(game.selected, true);
            }
        }
        if (state != PLAY || aim != hintAim) {
            hintT = 0;
            hintAim = aim;
        } else hintT += dt;
        if (coop()) {
            coopTick(dt);
            return;
        }
        time += dt;
        paintRepeat(dt);
        if (toastTime > 0) toastTime -= dt;
        if (state == LOADING && renderer.progress >= 1f) {
            state = PLAY;
            cursor = 0;
            if (pendingP2) {
                pendingP2 = false;
                if (game.players < 2) {
                    game.addPlayer();
                    us[1] = new UState();
                    showToast("Jogador 2: use o segundo controle");
                }
                return;
            }
        }
        if (state == PLAY && game != null) {
            buildControls();
            if (photo) {
                ctl.primary = ctl.useHold = false;
                if (ctl.secondaryPresses > 0 && touchMode) photoShot = true;
                ctl.secondaryPresses = 0;
            }
            game.update(dt, ctl);
            if (game.dead) photo = false;
            if (game.dead) {
                if (game.deathTime >= DEATH_ANIM) go(DEAD); // primeiro tomba de lado, depois a tela
            } else handleOpenUi();
        }
        rumbleTick();
        if (state == CONTAINER && game != null) {
            game.background(dt); // a fornalha continua queimando com a tela aberta
            if (game.openContainer == null) go(PLAY);
        }
        if (state == JAM && game != null) game.jam.tick(dt);
        if (audio != null) {
            setAudio();
            audio.inGame = game != null && state != LOADING;
            audio.title = game == null && state != LOADING;
            audio.night = game != null && game.isNight();
            if (game != null) {
                audio.echo = game.caveEcho();
                audio.muffled = game.headInWater();
                audio.place = game.musicPlace();
                for (int i = 0; i < game.sfxN; i++) audio.play(game.sfx[i]);
                audio.echo = 0; // sons de menu nao ecoam
            }
        }
        if (game != null) game.sfxN = 0;
    }

    private boolean pausing(int st) { return st == PAUSE || st == OPTS || st == HELP || st == REMAP || st == QUICK || st == BOOK || st == LIST && listReturn == PAUSE; }

    /** Quadro com 2 jogadores: o mundo so para se alguem abrir a pausa. */
    private void coopTick(float dt) {
        time += dt;
        paintRepeat(dt);
        boolean paused = false;
        for (int i = 0; i < 2; i++) {
            bindPlayer(i);
            if (toastTime > 0) toastTime -= dt;
            if (pausing(state)) paused = true;
            // segurar o direcional para baixo joga o resto da pilha (cada jogador tem o seu relogio)
            if (state != PLAY || !dDown) holdT[i] = 0;
            else if (holdT[i] >= 0 && (holdT[i] += dt) > 0.6f) {
                holdT[i] = -1;
                game.throwSlot(game.selected, true);
            }
        }
        if (!paused) {
            for (int i = 0; i < 2; i++) {
                bindPlayer(i);
                if (state == PLAY) buildControls();
                else {
                    ctl.moveF = ctl.moveS = ctl.lookX = ctl.lookY = 0;
                    ctl.jump = ctl.down = ctl.primary = false;
                    ctl.secondaryPresses = 0;
                }
                ctlPair[i] = ctl;
            }
            bindPlayer(0);
            game.update(dt, ctlPair);
            for (int i = 0; i < 2 && game != null; i++) {
                bindPlayer(i);
                if (game.dead) {
                    if ((state == PLAY && game.deathTime >= DEATH_ANIM) || state == INV || state == CONTAINER) go(DEAD);
                } else if (state == PLAY) handleOpenUi();
                if (state == CONTAINER && game.openContainer == null) go(PLAY);
                rumbleTick();
            }
            bindPlayer(0);
        }
        if (audio != null && game != null) {
            setAudio();
            audio.inGame = true;
            audio.title = false;
            audio.night = game.isNight();
            audio.raining = game.rainLevel > 0.5f && game.biomeHere() != WorldGen.DESERT && !game.inAbyss();
            audio.echo = game.caveEcho();
            audio.muffled = game.headInWater() && game.ps[1 - game.cur].e.diving;
            audio.place = game.musicPlace();
            for (int i = 0; i < game.sfxN; i++) audio.play(game.sfx[i]);
            audio.echo = 0; // sons de menu nao ecoam
        }
        if (game != null) game.sfxN = 0;
    }

    /** Desenha o 3D: tela inteira, ou duas faixas (cima = jogador 1, baixo = jogador 2). */
    /** 3.5.4: distancia de visao automatica (diminui sozinha se o aparelho ficar lento). */
    public boolean autoDist = true;
    public int autoDrop;
    private long lastRender;
    private float perfAcc;
    private int perfN, perfGood;

    /** Recebe a duracao media de um quadro e ajusta a distancia (separado para testar). */
    public void perfSample(float avg) {
        int base = DIST[distIdx];
        if (avg > 1f / 24f && base - autoDrop > DIST[0]) {
            autoDrop++;
            perfGood = 0;
            if (game != null) game.say("Distância de visão reduzida para manter o jogo fluido");
        } else if (avg < 1f / 45f && autoDrop > 0) {
            if (++perfGood >= 4) { // fluido por um tempo: devolve um nivel
                autoDrop--;
                perfGood = 0;
            }
        } else perfGood = 0;
    }

    private void autoDistance() {
        long now = System.nanoTime();
        if (lastRender != 0 && state == PLAY && game != null && autoDist) {
            float ft = (now - lastRender) / 1e9f;
            if (ft < 0.5f) { // ignora pausas longas (carregamento, menu do sistema)
                perfAcc += ft;
                perfN++;
            }
            if (perfN >= 90) {
                perfSample(perfAcc / perfN);
                perfAcc = 0;
                perfN = 0;
            }
        }
        lastRender = now;
        if (!autoDist) autoDrop = 0;
        renderer.radius = Math.max(DIST[0], DIST[distIdx] - autoDrop);
    }

    public void render(int w, int h) {
        autoDistance();
        fpsTick();
        if (state == CHAR) {
            renderer.frame(null, w, h, false);
            int pw = (int) (w * 0.4f), ph = (int) (h * 0.82f);
            renderer.preview(charPlayer, (int) (w * 0.57f), (h - ph) / 2, pw, ph, time);
            return;
        }
        if (coop() && state != LOADING) {
            int h2 = sideBySide ? h : h / 2, w2 = sideBySide ? w / 2 : w;
            // mesmo campo de visao horizontal da tela cheia, em faixas largas
            renderer.fovY = sideBySide ? 70 : (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(35)) * (16 / 9f) / (w / (float) h2)));
            // o mundo e desenhado duas vezes: um nivel a menos de distancia para aliviar o aparelho
            int savedR = renderer.radius;
            renderer.radius = Math.max(DIST[0], savedR - 1);
            for (int i = 0; i < 2; i++) {
                game.bind(i);
                renderer.frame(game, i * (w - w2), i == 0 ? h - h2 : 0, w2, h2, false, 2);
            }
            game.bind(0);
            renderer.radius = savedR;
            renderer.fovY = 70;
        } else {
            renderer.fovY = 70;
            renderer.photo = photo && state == PLAY;
            renderer.frame(game, w, h, loading());
            if (photoShot && renderer.photo) takePhoto(w, h);
            photoShot = false;
            renderer.photo = false;
        }
    }

    public boolean loading() { return state == LOADING; }

    public void onPause() {
        if (game != null) game.save();
        if (state == PLAY && game != null) go(PAUSE);
    }

    // ================================================================ desenho
    private static final int ACCENT = 0xFFFFC83D, PANEL = 0xD0121A2A, TEXT = 0xFFFFFFFF, DIM = 0xFFB8C0CC;
    /** 3.5.5: mochila, bau e fornalha em janela branca com letras escuras. */
    private static final int INK = 0xFF1E1E1E, INK_DIM = 0xFF5F5F5F;
    private boolean lightUi;

    private float dollLookX, dollLookY;

    /** Bonequinho de frente (personagem criado + armadura vestida); a cabeca vira para (tx, ty). */
    private void drawDoll(Painter p, float s, float cx, float baseY, float u, float tx, float ty) {
        int j = game.cur;
        Look l = looks[j];
        int b = Skins.base(j);
        Inventory inv = game.inv;
        float w = l.girl ? 0.23f : 0.25f, aw = l.girl ? 0.13f : 0.14f;
        // chao com sombra
        p.rect(cx - 0.36f * u, baseY + 2 * s, 0.72f * u, 6 * s, 0x33000000);
        // cabelo comprido atras da cabeca
        if (l.hair == 1) part(p, cx, baseY, u, b + Skins.HAIR, -0.25f, 1.0f, 0.25f, 1.8f);
        if (l.hair == 3) part(p, cx, baseY, u, b + Skins.HAIR, -0.28f, 1.42f, 0.28f, 1.98f);
        if (l.hair == 4) part(p, cx, baseY, u, b + Skins.HAIR, -0.1f, 1.8f, 0.1f, 2.0f);
        part(p, cx, baseY, u, b + Skins.LEG, -0.24f, 0f, -0.02f, 0.72f);
        part(p, cx, baseY, u, b + Skins.LEG, 0.02f, 0f, 0.24f, 0.72f);
        if (l.skirt()) part(p, cx, baseY, u, b + Skins.SKIRT, -w - 0.03f, l.top == 2 ? 0.36f : 0.42f, w + 0.03f, 0.8f);
        part(p, cx, baseY, u, b + Skins.TORSO_F, -w, 0.72f, w, 1.38f);
        part(p, cx, baseY, u, b + Skins.ARM, -w - aw, 0.74f, -w, 1.38f);
        part(p, cx, baseY, u, b + Skins.ARM, w, 0.74f, w + aw, 1.38f);
        // armadura vestida
        int bt = Skins.armorTile(inv.id[Inventory.ARMOR0 + 3]), lg = Skins.armorTile(inv.id[Inventory.ARMOR0 + 2]);
        int ch = Skins.armorTile(inv.id[Inventory.ARMOR0 + 1]), hm = Skins.armorTile(inv.id[Inventory.ARMOR0]);
        if (lg >= 0) {
            float y0 = bt >= 0 ? 0.25f : 0.12f;
            part(p, cx, baseY, u, lg, -0.26f, y0, -0.01f, 0.76f);
            part(p, cx, baseY, u, lg, 0.01f, y0, 0.26f, 0.76f);
        }
        if (bt >= 0) {
            part(p, cx, baseY, u, bt, -0.27f, -0.01f, -0.0f, 0.24f);
            part(p, cx, baseY, u, bt, 0.0f, -0.01f, 0.27f, 0.24f);
        }
        if (ch >= 0) {
            part(p, cx, baseY, u, ch, -w - 0.035f, 0.7f, w + 0.035f, 1.4f);
            part(p, cx, baseY, u, ch, -w - aw - 0.035f, 1.08f, -w, 1.42f);
            part(p, cx, baseY, u, ch, w, 1.08f, w + aw + 0.035f, 1.42f);
        }
        // cabeca virando para onde o cursor esta (suave)
        float hs = 0.46f * u, hx = cx - 0.23f * u, hy = baseY - 1.84f * u;
        float dx = Math.max(-1f, Math.min(1f, (tx - (hx + hs / 2)) / (260 * s)));
        float dy = Math.max(-1f, Math.min(1f, (ty - (hy + hs / 2)) / (260 * s)));
        dollLookX += (dx - dollLookX) * 0.25f;
        dollLookY += (dy - dollLookY) * 0.25f;
        float off = dollLookX * hs * 0.24f, voff = dollLookY * hs * 0.16f, ao = Math.abs(off), av = Math.abs(voff);
        float fx = off > 0 ? hx + ao : hx, fy = voff > 0 ? hy + av : hy;
        p.tileRect(b + Skins.HEAD_S, off > 0 ? hx : hx + hs - ao, hy, ao, hs);           // lado da cabeca aparecendo
        if (voff > 0) p.tileRect(b + Skins.HEAD_T, fx, hy, hs - ao, av);                 // olhando para baixo: topo aparece
        else p.tileRect(b + Skins.SKINP, fx, hy + hs - av, hs - ao, av);                 // olhando para cima: queixo
        p.tileRect(b + Skins.HEAD_F, fx, fy, hs - ao, hs - av);
        if (hm >= 0) {
            part(p, cx, baseY, u, hm, -0.26f, 1.72f, 0.26f, 1.88f);
            part(p, cx, baseY, u, hm, -0.26f, 1.4f, -0.22f, 1.72f);
            part(p, cx, baseY, u, hm, 0.22f, 1.4f, 0.26f, 1.72f);
        }
        if (inv.id[Inventory.ARMOR0] == Items.MASK) p.tileRect(Tex.I_MASK, fx, hy + hs * 0.12f, hs - ao, hs * 0.62f);
        if (inv.id[Inventory.ARMOR0 + 3] == Items.FLIPPERS) p.tileRect(Tex.I_FLIPPERS, cx - 0.32f * u, baseY - 0.3f * u, 0.64f * u, 0.36f * u);
    }

    /** Parte do bonequinho em metros (x para a direita, y para cima a partir do pe). */
    private static void part(Painter p, float cx, float baseY, float u, int tile, float x0, float y0, float x1, float y1) {
        p.tileRect(tile, cx + x0 * u, baseY - y1 * u, (x1 - x0) * u, (y1 - y0) * u);
    }

    private void whitePanel(Painter p, float s, float x, float y, float w, float h) {
        p.rect(x - 4 * s, y - 4 * s, w + 8 * s, h + 8 * s, 0xFF8A8A8A); // contorno
        p.rect(x, y, w, h, 0xFFFFFFFF);
    }

    public void draw(Painter p) {
        hn = 0;
        if (coop() && state != LOADING) {
            int h2 = sideBySide ? p.height() : p.height() / 2, w2 = sideBySide ? p.width() / 2 : p.width();
            int menu = -1;
            for (int i = 0; i < 2; i++) {
                bindPlayer(i);
                half.set(p, i * (p.width() - w2), i * (p.height() - h2), w2, h2);
                if (pausing(state) && menu < 0) menu = i;
                drawView(half);
            }
            if (sideBySide) p.rect(w2 - 2, 0, 4, p.height(), 0xFF0A0F18);
            else p.rect(0, h2 - 2, p.width(), 4, 0xFF0A0F18);
            if (menu >= 0) {
                // o jogo esta parado: o menu usa a tela inteira, com letra grande
                bindPlayer(menu);
                hn = 0;
                fullMenu = true;
                drawView(p);
                fullMenu = false;
                p.text("Jogador " + (menu + 1), 24 * p.height() / 720f, 40 * p.height() / 720f, 24 * p.height() / 720f, menu == 0 ? 0xFF7FD3FF : 0xFFFFB070, 0);
            }
            bindPlayer(0);
            return;
        }
        drawW = p.width();
        drawH = p.height();
        drawView(p);
    }

    private void drawView(Painter p) {
        float s = p.height() / 720f, big = s, panel = s;
        boolean split = p instanceof SubPainter;
        if (split) {
            // metade da tela: letra ~35% maior, no limite do que cabe
            float k = sideBySide ? 1f : 1.6f;
            big = Math.min(s * k * HUD_SCALE[hudIdx], Math.min(p.width() / 600f, p.height() / 430f));
            panel = Math.min(p.width() / 960f, p.height() / 690f);
            s = Math.min(s * k, p.width() / 600f);
            if (state == LIST && listKind == 2 || state == SIGNKB) s = Math.min(p.width() / (state == LIST ? 1180f : 860f), p.height() / 720f);
        } else big = s * HUD_SCALE[hudIdx];
        if (game != null && !fullMenu && state != LOADING && !(photo && state == PLAY)) drawHud(p, big);
        if (split && pausing(state)) return; // o menu aparece por cima, na tela toda
        switch (state) {
            case MAIN: drawTitle(p, s); drawMenu(p, s, null, items(), p.height() * 0.52f); drawError(p, s); break;
            case MODE: drawTitle(p, s); drawMenu(p, s, twoPlayers ? "2 jogadores: escolha o modo" : "Escolha o modo", items(), p.height() * 0.45f); break;
            case CHAR: drawChar(p, s); break;
            case WORLD: drawTitle(p, s); drawMenu(p, s, (worldMode == Game.CREATIVE ? "Modo Criativo" : "Modo Sobrevivência") + ": escolha o mundo", items(), p.height() * 0.42f); break;
            case WACT: drawTitle(p, s); drawMenu(p, s, slotLabel[worldSlot], items(), p.height() * 0.42f); break;
            case SHARE: drawShare(p, s); break;
            case COPIES: drawTitle(p, s); drawMenu(p, s, "Voltar o mundo para qual cópia?", items(), p.height() * 0.45f); break;
            case CONFIRM: drawTitle(p, s); drawMenu(p, s, confirmKind == 0 ? "Apagar o mundo e as cópias dele?" : "Trocar o mundo atual pela cópia?", items(), p.height() * 0.52f); break;
            case LOADING: drawLoading(p, s); break;
            case PAUSE: dim(p); drawMenu(p, s, pauseTitle(), items(), p.height() * 0.06f); break;
            case OPTS: dim(p); drawMenu(p, s, OPT_TITLE[optPage], items(), p.height() * 0.08f); break;
            case LIST: dim(p); if (listKind == 2) drawAch(p, s); else drawMenu(p, s, listTitle(), items(), p.height() * 0.08f); break;
            case SIGNKB: dim(p); drawSignKb(p, s); break;
            case DEAD: p.rect(0, 0, p.width(), p.height(), 0x88600000); drawMenu(p, s, "Você morreu!", items(), p.height() * 0.4f); break;
            case HELP: drawHelp(p, s); break;
            case QUICK: drawQuick(p, s); break;
            case INV: dim(p); if (wide()) drawWide(p, false); else drawInv(p, panel); break;
            case BOOK: dim(p); drawBook(p, s); break;
            case PAINT: dim(p); drawPaint(p, panel); break;
            case JAM: drawJam(p, panel); break;
            case REMAP: drawRemap(p, s); break;
            case CONTAINER: dim(p); if (wide()) drawWide(p, true); else drawContainer(p, panel); break;
        }
        if (touchMode && state == PLAY && game != null && !photo) drawTouch(p, s);
        if (state == HELP || state == REMAP) hit(0, 0, p.width(), p.height(), H_PANEL, 0);
        if (toastTime > 0 && toast.length() > 0 && (state == PLAY || state == INV || state == CONTAINER || state == LIST || state == BOOK || state == PAINT || state == JAM))
            banner(p, s, toast, state == PLAY ? p.height() * 0.22f : p.height() * 0.95f);
    }

    private void drawChar(Painter p, float s) {
        float W = p.width(), H = p.height();
        p.text((twoPlayers ? "Jogador " + (charPlayer + 1) + ": " : "") + "monte seu personagem", W * 0.3f, 62 * s, 36 * s,
                charPlayer == 0 ? 0xFF7FD3FF : 0xFFFFB070, 1);
        Look l = looks[charPlayer];
        int rows = Look.ROWS.length;
        float x = 40 * s, w = W * 0.52f, top = 92 * s, ih = (H - top - 120 * s) / (rows + 1), gap = 4 * s;
        for (int i = 0; i <= rows; i++) {
            float y = top + i * ih;
            boolean f = i == cursor;
            p.rect(x, y, w, ih - gap, f ? ACCENT : PANEL);
            float fs = Math.min(24 * s, ih * 0.5f), ty = y + (ih - gap) * 0.5f + fs * 0.36f;
            int col = f ? 0xFF1A1A1A : TEXT;
            if (i < rows) {
                p.text(Look.ROWS[i], x + 18 * s, ty, fs, f ? col : DIM, 0);
                String v = l.value(i);
                p.text(f ? "◀  " + v + "  ▶" : v, x + w - 18 * s, ty, fs, col, 2);
            } else {
                p.text(twoPlayers && charPlayer == 0 ? "Pronto: próximo jogador" : "Pronto", x + w / 2, ty, fs, col, 1);
            }
            hit(x, y, w, ih - gap, H_MENU, i);
        }
        p.text("▲▼ escolher   ◀▶ mudar   OK confirmar   Voltar sair", W * 0.3f, H - 40 * s, 20 * s, DIM, 1);
    }

    private void dim(Painter p) { p.rect(0, 0, p.width(), p.height(), 0x99000000); }

    private void banner(Painter p, float s, String t, float y) {
        float fs = 26 * s, max = p.width() * 0.96f;
        // tela baixa (dupla): nao passa por cima do minimapa e da bussola do amigo
        if (state == PLAY && y - 34 * s < miniY(p.width(), s) + 140 * s) max = Math.min(max, p.width() - 2 * (coop() && minimapOn ? 250 : 160) * s);
        float w = p.textWidth(t, fs) + 40 * s;
        if (w > max) { fs *= (max - 40 * s) / (w - 40 * s); w = max; }
        p.rect((p.width() - w) / 2, y - 34 * s, w, 46 * s, 0xC0000000);
        p.text(t, p.width() / 2f, y, fs, TEXT, 1);
    }

    private void drawTitle(Painter p, float s) {
        float cx = p.width() / 2f;
        int[] tiles = {Tex.GRASS_SIDE, Tex.C_RED, Tex.C_YELLOW, Tex.C_BLUE, Tex.C_GREEN, Tex.PLANKS, Tex.STONE_BRICK, Tex.LAMP};
        float ts = 44 * s, tw = tiles.length * (ts + 8 * s) - 8 * s;
        for (int i = 0; i < tiles.length; i++) p.tile(tiles[i], cx - tw / 2 + i * (ts + 8 * s), 70 * s, ts);
        p.text("TERRA DE BLOCOS", cx + 4 * s, 205 * s, 78 * s, 0xFF000000, 1);
        p.text("TERRA DE BLOCOS", cx, 200 * s, 78 * s, ACCENT, 1);
        p.text("Construa, explore e sobreviva", cx, 248 * s, 26 * s, DIM, 1);
    }

    private void drawError(Painter p, float s) {
        String e = plat.lastError();
        if (e == null || e.length() == 0) return;
        String line = e.length() > 110 ? e.substring(0, 110) + "…" : e;
        p.text("Último erro: " + line, 40 * s, p.height() - 30 * s, 16 * s, 0xFFFF9090, 0);
    }

    /** Tela de Opcoes: 0 escolha, 1 imagem, 2 som, 3 jogo. */
    private int optPage;
    private static final String[] OPT_TITLE = {"Opções", "Opções · Imagem", "Opções · Som", "Opções · Jogo"};
    /** Linhas visiveis no ultimo menu desenhado (para as setas de rolagem no toque). */
    private int menuVis = 1;

    private void drawMenu(Painter p, float s, String title, String[] it, float top) {
        float w = Math.min(p.width() * 0.94f, (state == LIST ? 860 : 560) * s), ih = 54 * s, gap = 10 * s;
        float x = (p.width() - w) / 2;
        float y = top;
        if (title != null) {
            p.text(title, p.width() / 2f, y + 10 * s, 36 * s, TEXT, 1);
            y += 34 * s;
        }
        float avail = p.height() - y - 70 * s;
        if (it.length * (ih + gap) > avail) {
            // aperta um pouco; se nao couber, rola a lista em vez de encolher a letra
            float k = Math.max(0.82f, avail / (it.length * (ih + gap)));
            ih *= k;
            gap *= k;
        }
        int vis = it.length, first = 0;
        if (it.length * (ih + gap) > avail + 1) {
            avail -= 44 * s;
            vis = Math.max(3, Math.min(it.length, (int) (avail / (ih + gap))));
            first = Math.max(0, Math.min(it.length - vis, cursor - vis / 2));
            y += 22 * s;
            if (first > 0) {
                p.text("▲", p.width() / 2f, y - 5 * s, 22 * s, ACCENT, 1);
                hit(x, y - 26 * s, w, 24 * s, H_SCROLL, 0);
            }
        }
        menuVis = vis;
        for (int i = first; i < first + vis; i++) {
            boolean f = i == cursor;
            p.rect(x, y, w, ih, f ? ACCENT : PANEL);
            if (f) p.rectStroke(x, y, w, ih, 3 * s, 0xFFFFFFFF);
            String label = it[i];
            if (f && state == OPTS && optPage == 1 && i == 0) label = "◀  " + label + "  ▶";
            float fs = Math.min(26 * s, ih * 0.52f), tw = p.textWidth(label, fs);
            if (tw > w - 24 * s) fs *= (w - 24 * s) / tw;
            p.text(label, p.width() / 2f, y + ih * 0.5f + 9 * s, fs, f ? 0xFF1A1A1A : TEXT, 1);
            hit(x, y, w, ih, H_MENU, i);
            y += ih + gap;
        }
        if (first + vis < it.length) {
            p.text("▼", p.width() / 2f, y + 12 * s, 22 * s, ACCENT, 1);
            hit(x, y - 4 * s, w, 24 * s, H_SCROLL, 1);
        }
        if (vis < it.length) y += 14 * s;
        p.text(touchMode ? "Toque para escolher" : gamepadMode ? "X: escolher    Bola: voltar" : "OK: escolher    Voltar: voltar",
                p.width() / 2f, y + 30 * s, 18 * s, DIM, 1);
    }

    private void drawLoading(Painter p, float s) {
        float w = 600 * s, h = 26 * s, x = (p.width() - w) / 2, y = p.height() * 0.55f;
        p.text("Gerando o mundo...", p.width() / 2f, y - 30 * s, 34 * s, TEXT, 1);
        p.rect(x, y, w, h, 0xFF2A3344);
        p.rect(x, y, w * Math.max(0, Math.min(1, renderer.progress)), h, ACCENT);
        p.rectStroke(x, y, w, h, 2 * s, 0xFFFFFFFF);
        p.text((int) (renderer.progress * 100) + "%", p.width() / 2f, y + h + 40 * s, 24 * s, DIM, 1);
    }

    private void slot(Painter p, float s, float x, float y, float size, Inventory inv, int i, boolean sel, boolean held) {
        slot(p, s, x, y, size, inv.id[i], inv.count[i], sel, held);
        if (inv.id[i] != 0 && inv.ench(i) > 0) {
            // encantado: brilho roxo pulsando e uma faixa de luz passando pelo icone
            double t = (System.nanoTime() / 1e9) % 2.0;
            float in = size * 0.16f, w = size - 2 * in;
            int a = (int) (70 + 40 * Math.sin(t * Math.PI));
            p.rect(x + in, y + in, w, w, (a << 24) | 0xB050FF);
            float bx = x + in + (float) (t / 2.0) * (w + w * 0.3f) - w * 0.3f;
            float bx0 = Math.max(x + in, bx), bx1 = Math.min(x + in + w, bx + w * 0.22f);
            if (bx1 > bx0) p.rect(bx0, y + in, bx1 - bx0, w, 0x66E8C8FF);
        }
        int max = Items.maxDurability(inv.id[i]);
        if (max > 0 && inv.wearOf(i) > 0) {
            float f = 1 - inv.wearOf(i) / (float) max;
            float bw = size * 0.7f, bx = x + size * 0.15f, by = y + size - 9 * s;
            p.rect(bx, by, bw, 4 * s, 0xFF000000);
            int col = f > 0.5f ? 0xFF50E050 : (f > 0.2f ? 0xFFE0C040 : 0xFFE04040);
            p.rect(bx, by, bw * f, 4 * s, col);
        }
    }

    private void slot(Painter p, float s, float x, float y, float size, int id, int count, boolean sel, boolean held) {
        if (lightUi) {
            // janela branca: quadradinho cinza claro, borda cinza; selecionado em laranja forte
            p.rect(x, y, size, size, held ? 0xFFC8E6C9 : 0xFFEDEDED);
            p.rectStroke(x, y, size, size, (sel ? 4 : 2) * s, sel ? 0xFFF57C00 : 0xFFB0B0B0);
        } else {
            p.rect(x, y, size, size, held ? 0xCC3A5A20 : 0xAA101010);
            p.rectStroke(x, y, size, size, (sel ? 4 : 2) * s, sel ? ACCENT : 0xFF8A8F99);
        }
        if (id != 0) {
            float in = size * 0.16f;
            p.tile(Items.icon(id), x + in, y + in, size - 2 * in);
            if (count > 1 && (game == null || !game.creative)) {
                p.text(String.valueOf(count), x + size - 5 * s, y + size - 6 * s, 18 * s, 0xFF000000, 2);
                p.text(String.valueOf(count), x + size - 6 * s, y + size - 7 * s, 18 * s, TEXT, 2);
            }
        }
    }

    private String hudInfo() {
        Game g = game;
        String who = coop() ? "Jogador " + (ucur + 1) + "  •  " : "";
        return who + (g.parkour? "Parkour  •  Checkpoint " + g.cpIndex + "/" + (g.cpTotal - 1)
                : (g.creative ? "Criativo" : "Sobrevivência") + "  •  " + (g.inAbyss() ? "Brasa" : g.isNight() ? "Noite" : "Dia")
                + (g.flying ? "  •  Voando" : "")
                + "  •  " + WorldGen.BIOME_NAME[g.biomeHere()]
                + (g.rainLevel > 0.5f ? (g.biomeHere() == WorldGen.SNOWY ? "  •  Nevando" : g.biomeHere() == WorldGen.DESERT ? "" : "  •  Chuva") : "")
                + (g.p.sprinting ? "  •  Correndo" : g.p.sneaking ? "  •  Agachado" : ""));
    }

    private Mob bossNear() {
        Game g = game;
        Mob boss = null;
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            if ((m.type == Mob.BOSS || m.bigBoss()) && Math.abs(m.x - g.p.x) < 64 && Math.abs(m.z - g.p.z) < 64) boss = m;
        }
        return boss;
    }

    private void drawHud(Painter p, float s) {
        Game g = game;
        int W = p.width(), H = p.height();
        String dark = state == PLAY && g.mini.on() ? g.mini.extra.darkText(g.cur) : null;
        if (dark != null) {
            // esconde-esconde: esta metade da tela apaga
            p.rect(0, 0, W, H, 0xFF05070C);
            p.text(dark, W / 2f, H / 2f, 40 * s, TEXT, 1);
            return;
        }
        if (g.headInWater()) p.rect(0, 0, W, H, 0x2E2868B0);
        if (g.hurtFlash > 0) p.rect(0, 0, W, H, ((int) (g.hurtFlash / 0.35f * 110) << 24) | 0xC00000);
        if (state != PLAY) {
            // so a barra rapida aparece atras dos menus
        }

        // mira
        float cx = W / 2f, cy = H / 2f;
        boolean remoteAim = !gamepadMode && !touchMode && aim;
        int cc = remoteAim ? ACCENT : TEXT;
        p.rect(cx - 12 * s, cy - 2 * s, 24 * s, 4 * s, 0xAA000000);
        p.rect(cx - 2 * s, cy - 12 * s, 4 * s, 24 * s, 0xAA000000);
        p.rect(cx - 11 * s, cy - 1 * s, 22 * s, 2 * s, cc);
        p.rect(cx - 1 * s, cy - 11 * s, 2 * s, 22 * s, cc);
        if (remoteAim && state == PLAY) p.rectStroke(cx - 22 * s, cy - 22 * s, 44 * s, 44 * s, 2 * s, ACCENT);

        startHud(p, s);
        String info = hudInfo();
        float iw = p.textWidth(info, 20 * s) + 24 * s, is20 = 20 * s, room = leftRoom(p, s) - 76 * s;
        if (coop() && iw > room) { is20 *= room / iw; iw = room; }
        reserve(24 * s, 20 * s, iw + 12 * s, 40 * s);
        Mob boss = bossNear();
        if (boss != null) {
            // entre a faixa de informacoes e a bussola do amigo
            bossX = Math.max(W / 2f - 300 * s, 24 * s + iw + 22 * s);
            bossW = Math.min(W / 2f + 300 * s, W - (coop() && minimapOn ? 255 : 165) * s) - bossX;
            reserve(bossX, 12 * s, bossW, 52 * s);
        }
        boolean end = state == PLAY && g.story != null && g.story.endT > 0;
        if (!end) {
            drawHud37(p, s);
            drawHud40(p, s);
            drawHud26(p, s);
        }
        if (!end && marksLater) drawMarks(p, s);

        if (g.breakProgress > 0) {
            float bw = 90 * s;
            p.rect(cx - bw / 2, cy + 28 * s, bw, 8 * s, 0xAA000000);
            p.rect(cx - bw / 2, cy + 28 * s, bw * g.breakProgress, 8 * s, ACCENT);
        }

        // barra rapida
        float ss = 56 * s, gap = 6 * s, tw = 9 * ss + 8 * gap;
        float hx = (W - tw) / 2, hy = H - 36 * s - ss;
        if (!g.parkour)
            for (int i = 0; i < 9; i++) {
                slot(p, s, hx + i * (ss + gap), hy, ss, g.inv, i, i == g.selected, false);
                if (state == PLAY && touchMode) hit(hx + i * (ss + gap), hy, ss, ss, H_HOT, i);
            }
        if (g.inv.id[Inventory.OFFHAND] != 0) // mao esquerda, a esquerda da barra
            slot(p, s, hx - ss - gap * 4, hy, ss, g.inv, Inventory.OFFHAND, false, false);

        float iy = hy - 30 * s;
        if (g.mode == Game.SURVIVAL) {
            // experiencia: barra verde fina e nivel
            float xb = hy - 9 * s;
            p.rect(hx, xb, tw, 6 * s, 0xAA000000);
            p.rect(hx, xb, tw * g.xpProgress(), 6 * s, 0xFF8CE03C);
            int lvl = g.xpLevel();
            if (lvl > 0) p.text(String.valueOf(lvl), W / 2f, xb - 3 * s, 20 * s, 0xFFB4FF64, 1);
            iy -= 10 * s;
            float is = 22 * s;
            // vida baixa: coracoes tremem; levou dano: piscam em branco
            boolean blink = g.hurtFlash > 0 && ((int) (g.hurtFlash * 14) & 1) == 0;
            int tick = (int) (g.time * 12);
            for (int i = 0; i < 10; i++) {
                float hp = g.p.health - i * 2;
                float jy = g.p.health <= 4 ? ((((tick + i * 7) * 1103515245) >>> 28) & 3) * 1.5f * s - 2 * s : 0;
                float hxi = hx + i * (is + 2 * s);
                p.tile(hp >= 2 ? Tex.HEART_FULL : (hp >= 1 ? Tex.HEART_HALF : Tex.HEART_EMPTY), hxi, iy + jy, is);
                if (blink) p.rect(hxi + 2 * s, iy + jy + 2 * s, is - 4 * s, is - 4 * s, 0x88FFFFFF);
                float fd = g.food - i * 2;
                float jf = g.food <= 4 ? ((((tick + i * 5 + 3) * 1103515245) >>> 28) & 3) * 1.5f * s - 2 * s : 0;
                p.tile(fd >= 2 ? Tex.FOOD_FULL : (fd >= 1 ? Tex.FOOD_HALF : Tex.FOOD_EMPTY), hx + tw - (i + 1) * (is + 2 * s), iy + jf, is);
            }
            if (g.p.air < g.maxAir() - 0.05f) {
                // bolhas de ar, acima da barra de fome
                int nb = (int) Math.ceil(g.p.air / g.maxAir() * 10);
                for (int i = 0; i < nb; i++) p.tile(Tex.BUBBLE, hx + tw - (i + 1) * (is + 2 * s), iy - is - 4 * s, is);
            }
            int ar = g.armor();
            if (ar > 0) {
                p.tile(Tex.ARMOR_ICON, hx, iy - is - 4 * s, is);
                p.text(String.valueOf(ar), hx + is + 6 * s, iy - 8 * s, 20 * s, TEXT, 0);
                iy -= is + 4 * s;
            }
            iy -= 12 * s;
        }
        if (g.selectedNameTime > 0 && state == PLAY && !g.parkour)
            p.text(Items.name(g.selectedItem()), W / 2f, iy, 24 * s, TEXT, 1);

        // canto superior: modo e hora
        p.rect(30 * s, 24 * s, iw, 34 * s, coop() ? (ucur == 0 ? 0xCC1E7FA0 : 0xCCC06A14) : 0x88000000);
        p.text(info, 42 * s, 48 * s, is20, TEXT, 0);

        if (g.parkour) {
            String t = Game.formatTime(g.runTime);
            float tw2 = p.textWidth(t, 40 * s) + 40 * s;
            p.rect((W - tw2) / 2, 18 * s, tw2, 58 * s, g.finished ? 0xC0207030 : 0x88000000);
            p.text(t, W / 2f, 62 * s, 40 * s, g.finished ? 0xFFFFF080 : TEXT, 1);
            if (g.bestTime > 0) p.text("Recorde " + Game.formatTime(g.bestTime), W / 2f, 100 * s, 20 * s, ACCENT, 1);
        }
        if (coop() && !g.parkour && g.mini.kind != MiniGames.HIDE) partnerPointer(p, s, g);
        if (g.sleepFade > 0) p.rect(0, 0, W, H, ((int) (Math.min(1, g.sleepFade) * 235) << 24) | 0x000008);
        if (state == PLAY && !gamepadMode && !touchMode && hintT < HINT_TIME + 1f) {
            float ha = Math.max(0f, Math.min(1f, HINT_TIME + 1f - hintT)); // some aos poucos
            String hint = g.parkour ? "▲▼ andar   ◀▶ virar   OK: pular   Voltar: menu"
                    : aim ? "Setas: mirar   OK: usar/colocar (segure: quebrar)   Voltar: andar"
                    : "▲▼ andar   ◀▶ virar   OK: mirar   Voltar: menu";
            // embaixo da faixa de informacoes do canto esquerdo (o canto direito e do minimapa)
            float hw = p.textWidth(hint, 18 * s) + 24 * s;
            p.rect(24 * s, 60 * s, hw, 34 * s, ((int) (0x88 * ha) << 24));
            p.text(hint, 36 * s, 83 * s, 18 * s, ((int) (((DIM >>> 24) & 255) * ha) << 24) | (DIM & 0xFFFFFF), 0);
        }

        if (g.messageTime > 0 && g.message.length() > 0 && state == PLAY && (g.story == null || g.story.endT <= 0)) banner(p, s, g.message, H * 0.32f);
        if (state == PLAY && g.story != null) drawEnding(p, s);
    }

    /** Bussola que aponta para o outro jogador, com a distancia. */
    private void partnerPointer(Painter p, float s, Game g) {
        Entity me = g.p, o = g.ps[1 - ucur].e;
        double dx = o.x - me.x, dz = o.z - me.z, d = Math.sqrt(dx * dx + dz * dz);
        float r = 26 * s, cx = partnerAt(p, s)[0], cy = partnerAt(p, s)[1];
        p.circle(cx, cy, r + 4 * s, 0, 0x88000000);
        p.circle(cx, cy, r, 2 * s, ucur == 0 ? 0xFFF0A040 : 0xFF40B0E0);
        if (d > 1.5) {
            // angulo relativo a frente do jogador (frente = para cima na bussola)
            double fx = -Math.sin(me.yaw), fz = -Math.cos(me.yaw);
            double rx = Math.cos(me.yaw), rz = -Math.sin(me.yaw);
            double a = Math.atan2(dx * rx + dz * rz, dx * fx + dz * fz);
            float px = cx + (float) Math.sin(a) * r * 0.7f, py = cy - (float) Math.cos(a) * r * 0.7f;
            p.circle(px, py, 6 * s, 0, ucur == 0 ? 0xFFF0A040 : 0xFF40B0E0);
        } else p.circle(cx, cy, 6 * s, 0, ucur == 0 ? 0xFFF0A040 : 0xFF40B0E0);
        String t = "J" + (2 - ucur) + "  " + (int) Math.round(d) + " m";
        p.text(t, cx, cy + r + 24 * s, 18 * s, TEXT, 1);
    }

    private void drawQuick(Painter p, float s) {
        int W = p.width(), H = p.height();
        float pw = 820 * s, ph = 250 * s, px = (W - pw) / 2, py = H * 0.30f;
        p.rect(px, py, pw, ph, PANEL);
        p.text("Menu rápido", W / 2f, py + 42 * s, 30 * s, TEXT, 1);
        float ss = 70 * s, gap = 10 * s, tw = 9 * ss + 8 * gap, sx = (W - tw) / 2, sy = py + 62 * s;
        for (int i = 0; i < 9; i++)
        {
            slot(p, s, sx + i * (ss + gap), sy, ss, game.inv, i, i == quickCursor, i == game.selected);
            hit(sx + i * (ss + gap), sy, ss, ss, H_QUICK, i);
        }
        int n = quickCount() - 9;
        float bw = 170 * s, bh = 44 * s, bg = 14 * s, bt = n * bw + (n - 1) * bg, bx = (W - bt) / 2, by = sy + ss + 22 * s;
        for (int i = 0; i < n; i++) {
            boolean f = quickCursor == 9 + i;
            p.rect(bx + i * (bw + bg), by, bw, bh, f ? ACCENT : 0xFF2A3344);
            p.text(quickLabel(9 + i), bx + i * (bw + bg) + bw / 2, by + bh * 0.68f, 22 * s, f ? 0xFF1A1A1A : TEXT, 1);
            hit(bx + i * (bw + bg), by, bw, bh, H_QUICK, 9 + i);
        }
        String label = quickCursor < 9 ? "Segurar: " + quickLabel(quickCursor) : "";
        p.text(label, W / 2f, py + ph - 14 * s, 22 * s, TEXT, 1);
        String qh = "◀▶ escolher   ▲▼ trocar linha   OK: confirmar   Voltar: fechar";
        float qw = p.textWidth(qh, 18 * s) + 30 * s;
        p.rect((W - qw) / 2, py + ph + 44 * s, qw, 32 * s, 0xC0000000);
        p.text(qh, W / 2f, py + ph + 66 * s, 18 * s, DIM, 1);
    }

    private void drawInv(Painter p, float s) {
        lightUi = true;
        try { drawInvBody(p, s); } finally { lightUi = false; }
    }

    private void drawInvBody(Painter p, float s) {
        final int TEXT = INK, DIM = INK_DIM;
        int W = p.width(), H = p.height();
        float pw = 940 * s, ph = 660 * s, px = (W - pw) / 2, py = (H - ph) / 2 - 10 * s;
        whitePanel(p, s, px, py, pw, ph);
        String[] tabs = {"Mochila", game.creative ? "Itens" : (game.nearTable ? "Criar (bancada)" : "Criar") + (craftOnly ? " ✓" : "")};
        for (int i = 0; i < 2; i++) {
            float tx = px + 20 * s + i * 250 * s, ty = py + 16 * s;
            boolean act = invTab == i;
            p.rect(tx, ty, 240 * s, 46 * s, act ? ACCENT : 0xFFDDDDDD);
            if (act && invOnTabs) p.rectStroke(tx, ty, 240 * s, 46 * s, 3 * s, 0xFF333333);
            p.text(tabs[i], tx + 120 * s, ty + 31 * s, 24 * s, act ? 0xFF1A1A1A : TEXT, 1);
            hit(tx, ty, 240 * s, 46 * s, H_TAB, i);
        }
        if (touchMode) touchClose(p, s, px, py, pw);
        else p.text("L1/R1 ou ◀◀ ▶▶: trocar aba", px + pw - 24 * s, py + 46 * s, 17 * s, DIM, 2);
        Inventory inv = game.inv;
        float top = py + 84 * s;
        if (invTab == 0) {
            float ss = 60 * s, gap = 8 * s, tw = 9 * ss + 8 * gap, sx = px + 196 * s;
            p.text("Barra rápida", sx, top + 16 * s, 20 * s, DIM, 0);
            for (int r = 0; r < Inventory.MAIN / 9; r++) {
                float y = top + 24 * s + r * (ss + gap) + (r > 0 ? 28 * s : 0);
                if (r == 1) p.text("Mochila", sx, y - 10 * s, 20 * s, DIM, 0);
                for (int c = 0; c < 9; c++) {
                    int i = r * 9 + c;
                    slot(p, s, sx + c * (ss + gap), y, ss, inv, i, !invOnTabs && i == invCursor, i == heldSlot);
                    hit(sx + c * (ss + gap), y, ss, ss, H_SLOT, i);
                }
            }
            if (!game.creative) {
                float y = top + 24 * s + (Inventory.MAIN / 9) * (ss + gap) + 28 * s + 18 * s;
                p.text("Armadura (" + game.armor() + ")", sx, y - 8 * s, 20 * s, DIM, 0);
                String[] pc = {"Cabeça", "Peito", "Pernas", "Pés", "Mão esq."};
                for (int c = 0; c < 5; c++) {
                    int i = Inventory.ARMOR0 + c;
                    float x = sx + 64 * s + c * (ss + gap + 78 * s);
                    p.text(pc[c], x - 6 * s, y + ss * 0.6f, 17 * s, DIM, 2);
                    slot(p, s, x, y, ss, inv, i, !invOnTabs && i == invCursor, i == heldSlot);
                    hit(x, y, ss, ss, H_SLOT, i);
                }
            }
            // bonequinho do jogador olhando para o espaco escolhido
            {
                float tx, ty;
                if (invOnTabs) { tx = px + 140 * s; ty = py + 20 * s; }
                else if (invCursor >= Inventory.ARMOR0) {
                    int c = invCursor - Inventory.ARMOR0;
                    tx = sx + 64 * s + c * (ss + gap + 78 * s) + ss / 2;
                    ty = top + 24 * s + (Inventory.MAIN / 9) * (ss + gap) + 46 * s + ss / 2;
                } else {
                    int r = invCursor / 9, c = invCursor % 9;
                    tx = sx + c * (ss + gap) + ss / 2;
                    ty = top + 24 * s + r * (ss + gap) + (r > 0 ? 28 * s : 0) + ss / 2;
                }
                drawDoll(p, s, px + 100 * s, top + 360 * s, 150 * s, tx, ty);
            }
            if (!game.creative && !invOnTabs && invCursor == Inventory.OFFHAND)
                p.text("Mão esquerda: segure o escudo aqui para se defender com L2 tendo espada ou ferramenta na mão", W / 2f,
                        py + ph - 76 * s, 17 * s, 0xFF2E7D32, 1);
            int id = inv.id[invCursor];
            String nm = id == 0 ? "(vazio)" : Items.name(id);
            int max = Items.maxDurability(id);
            if (inv.ench(invCursor) > 0) nm += enchLabel(inv, invCursor);
            if (max > 0) nm += "  (" + (max - inv.wearOf(invCursor)) + "/" + max + ")";
            p.text(nm, W / 2f, py + ph - 46 * s, 24 * s, TEXT, 1);
            if (touchMode && heldSlot < 0) {
                // jogar o item marcado para o amigo
                float bw = 150 * s, bh = 44 * s, bx = px + pw - bw - 24 * s, by = py + ph - 128 * s;
                p.rect(bx, by, bw, bh, 0xFF1565C0);
                p.text("Jogar 1", bx + bw / 2, by + 30 * s, 20 * s, 0xFFFFFFFF, 1);
                hit(bx, by, bw, bh, H_THROW, 0);
                p.rect(bx - bw - 12 * s, by, bw, bh, 0xFF0D47A1);
                p.text("Jogar pilha", bx - bw - 12 * s + bw / 2, by + 30 * s, 20 * s, 0xFFFFFFFF, 1);
                hit(bx - bw - 12 * s, by, bw, bh, H_THROW, 1);
                float ox = px + 24 * s;
                p.rect(ox, by, bw, bh, 0xFF2E7D32);
                p.text("Organizar", ox + bw / 2, by + 30 * s, 20 * s, 0xFFFFFFFF, 1);
                hit(ox, by, bw, bh, H_SORT, 0);
            }
            p.text(touchMode ? (heldSlot >= 0 ? "Toque onde colocar o item" : "Toque num item e depois onde colocar   Armaduras vão na linha de baixo")
                            : heldSlot >= 0 ? "Escolha onde colocar e aperte OK"
                            : gamepadMode ? "OK: mover   △: barra/mochila   L3: organizar   R2: jogar 1   L2: jogar a pilha"
                            : "OK: mover item   △: mandar para a mochila/barra (na aba: organizar)   Armaduras na linha de baixo",
                    W / 2f, py + ph - 16 * s, 18 * s, DIM, 1);
        } else if (!game.creative) {
            Recipes.Recipe[] rs = recipes();
            int n = rs.length, vis = 7;
            {
                float cw = (pw - 40 * s - (Recipes.CAT.length - 1) * 6 * s) / Recipes.CAT.length;
                for (int i = 0; i < Recipes.CAT.length; i++) {
                    float x = px + 20 * s + i * (cw + 6 * s);
                    boolean on = i == craftCat;
                    p.rect(x, top - 8 * s, cw, 42 * s, on ? 0xFF2E7D32 : 0xFFE4E4E4);
                    p.text(Recipes.CAT[i], x + cw / 2, top + 20 * s, 20 * s, on ? 0xFFFFFFFF : INK, 1);
                    hit(x, top - 8 * s, cw, 42 * s, H_CAT, i);
                }
                top += 46 * s;
            }
            if (craftCursor >= n) craftCursor = n - 1;
            int first = Math.max(0, Math.min(craftCursor - 3, n - vis));
            float rh = 56 * s;
            for (int k = 0; k < vis && first + k < n; k++) {
                int i = first + k;
                Recipes.Recipe r = rs[i];
                boolean f = !invOnTabs && i == craftCursor, ok = r.can(inv);
                float y = top + k * (rh + 6 * s);
                p.rect(px + 20 * s, y, pw - 40 * s, rh, f ? 0xFFFFF0C0 : 0xFFF0F0F0);
                if (f) p.rectStroke(px + 20 * s, y, pw - 40 * s, rh, 3 * s, ACCENT);
                if (r == REPAIR) {
                    ok = game.canRepairHeld();
                    p.tile(Tex.XP_ORB, px + 32 * s, y + 6 * s, 44 * s);
                    p.text("Consertar " + Items.name(game.selectedItem()), px + 92 * s, y + 24 * s, 22 * s, ok ? TEXT : DIM, 0);
                    p.text(Game.REPAIR_LEVELS + " níveis de experiência (você tem " + game.xpLevel() + ")", px + 92 * s,
                            y + 47 * s, 17 * s, ok ? 0xFF2E7D32 : 0xFFC62828, 0);
                } else {
                    p.tile(Items.icon(r.out), px + 32 * s, y + 6 * s, 44 * s);
                    p.text(r.outCount + " " + Items.name(r.out), px + 92 * s, y + 24 * s, 22 * s, ok ? TEXT : DIM, 0);
                    p.text(r.ingredients(), px + 92 * s, y + 47 * s, 17 * s, ok ? 0xFF2E7D32 : 0xFFC62828, 0);
                }
                hit(px + 20 * s, y, pw - 40 * s - (touchMode ? 90 * s : 0), rh, H_CRAFT, i);
            }
            if (touchMode) scrollButtons(p, s, px + pw - 100 * s, top, top + vis * (rh + 6 * s) - 6 * s);
            p.text((craftCursor + 1) + " / " + n, px + pw - 30 * s, py + ph - 46 * s, 18 * s, DIM, 2);
            p.text("Livro de receitas: " + (craftOnly ? "só o que dá para criar" : "todas")
                    + (touchMode ? "  (toque na aba Criar)" : gamepadMode ? "  (△ na aba Criar)" : ""),
                    px + 30 * s, py + ph - 46 * s, 18 * s, craftOnly ? 0xFF2E7D32 : DIM, 0);
            p.text(game.nearTable ? (touchMode ? "Toque para criar   Arraste para rolar   Verde = você tem os materiais"
                            : "OK: criar   △: criar vários   ◀▶: assunto   Verde = você tem os materiais")
                            : "Perto de uma bancada aparecem muito mais receitas", W / 2f, py + ph - 16 * s, 18 * s,
                    game.nearTable ? DIM : ACCENT, 1);
        } else {
            int cols = 8, rowsVis = 5;
            float ss = 74 * s, gap = 12 * s, tw = cols * ss + (cols - 1) * gap, sx = (W - tw) / 2;
            int curRow = paletteCursor / cols, totalRows = (palette.length + cols - 1) / cols;
            int firstRow = Math.max(0, Math.min(curRow - 2, totalRows - rowsVis));
            for (int i = firstRow * cols; i < palette.length && i < (firstRow + rowsVis) * cols; i++) {
                int c = i % cols, r = i / cols - firstRow;
                slot(p, s, sx + c * (ss + gap), top + 6 * s + r * (ss + gap), ss, palette[i], 1, !invOnTabs && i == paletteCursor, false);
                hit(sx + c * (ss + gap), top + 6 * s + r * (ss + gap), ss, ss, H_PAL, i);
            }
            if (touchMode) scrollButtons(p, s, px + pw - 100 * s, top, top + 6 * s + rowsVis * (ss + gap) - gap);
            p.text(Items.name(palette[paletteCursor]), W / 2f, py + ph - 46 * s, 24 * s, TEXT, 1);
            p.text((touchMode ? "Toque: colocar na mão (espaço " : "OK: colocar na mão (espaço ") + (game.selected + 1) + " da barra)",
                    W / 2f, py + ph - 16 * s, 18 * s, DIM, 1);
        }
    }

    private void scrollButtons(Painter p, float s, float x, float top, float bottom) {
        float w = 76 * s, h = 76 * s;
        p.rect(x, top, w, h, 0xFF2A3344);
        p.text("▲", x + w / 2, top + h / 2 + 10 * s, 30 * s, TEXT, 1);
        hit(x, top, w, h, H_SCROLL, 0);
        p.rect(x, bottom - h, w, h, 0xFF2A3344);
        p.text("▼", x + w / 2, bottom - h / 2 + 10 * s, 30 * s, TEXT, 1);
        hit(x, bottom - h, w, h, H_SCROLL, 1);
    }

    // ---------------------------------------------------------------- 4.3: janelas largas (tela dividida em cima e embaixo)
    private boolean wide() { return coop() && !sideBySide && !fullMenu; }

    private void drawWide(Painter p, boolean box) {
        lightUi = true;
        try {
            float s = Math.min(p.width() / 1256f, p.height() / 356f);
            float pw = 1236 * s, ph = 340 * s, px = (p.width() - pw) / 2, py = (p.height() - ph) / 2;
            whitePanel(p, s, px, py, pw, ph);
            if (box) wideBox(p, s, px, py);
            else wideInv(p, s, px, py);
        } finally {
            lightUi = false;
        }
    }

    private static final float WS = 56, WG = 6;

    private String itemLabel(Inventory inv, int i) {
        int id = inv.id[i];
        if (id == 0) return "(vazio)";
        int max = Items.maxDurability(id);
        return Items.name(id) + (inv.ench(i) > 0 ? enchLabel(inv, i) : "") + (max > 0 ? "  (" + (max - inv.wearOf(i)) + "/" + max + ")" : "");
    }

    private void lines(Painter p, float s, float x, float y, float size, float max, int color, String... t) {
        for (int i = 0; i < t.length; i++) fit(p, t[i], x, y + i * size * 1.35f, size, max, color);
    }

    private void wideInv(Painter p, float s, float px, float py) {
        Inventory inv = game.inv;
        String[] tabs = {"Mochila", game.creative ? "Itens" : "Criar" + (craftOnly ? " ✓" : "")};
        for (int i = 0; i < 2; i++) {
            float ty = py + 12 * s + i * 50 * s;
            boolean act = invTab == i;
            p.rect(px + 12 * s, ty, 166 * s, 44 * s, act ? ACCENT : 0xFFDDDDDD);
            if (act && invOnTabs) p.rectStroke(px + 12 * s, ty, 166 * s, 44 * s, 3 * s, 0xFF333333);
            p.text(tabs[i], px + 95 * s, ty + 31 * s, 26 * s, act ? 0xFF1A1A1A : INK, 1);
            hit(px + 12 * s, ty, 166 * s, 44 * s, H_TAB, i);
        }
        float ss = WS * s, st = (WS + WG) * s, sx = px + 192 * s, top = py + 11 * s, rx = sx + 9 * st + 16 * s, rw = px + 1226 * s - rx;
        if (invTab == 0) {
            float tx = px + 100 * s, ty = py;
            for (int i = 0; i < Inventory.MAIN; i++) {
                float x = sx + i % 9 * st, y = top + i / 9 * st + (i >= 9 ? 10 * s : 0);
                boolean on = !invOnTabs && i == invCursor;
                slot(p, s, x, y, ss, inv, i, on, i == heldSlot);
                hit(x, y, ss, ss, H_SLOT, i);
                if (on) { tx = x + ss / 2; ty = y + ss / 2; }
            }
            fit(p, itemLabel(inv, invCursor), rx, top + 30 * s, 28 * s, rw, INK);
            if (!game.creative) {
                String[] pc = {"Cabeça", "Peito", "Pernas", "Pés", "Mão esq."};
                float step = rw / 5;
                p.text("Armadura (" + game.armor() + ")", rx, top + 70 * s, 20 * s, INK_DIM, 0);
                for (int c = 0; c < 5; c++) {
                    int i = Inventory.ARMOR0 + c;
                    float x = rx + c * step, y = top + 80 * s;
                    boolean on = !invOnTabs && i == invCursor;
                    slot(p, s, x, y, ss, inv, i, on, i == heldSlot);
                    hit(x, y, ss, ss, H_SLOT, i);
                    p.text(pc[c], x + ss / 2, y + ss + 19 * s, 17 * s, INK_DIM, 1);
                    if (on) { tx = x + ss / 2; ty = y + ss / 2; }
                }
            }
            drawDoll(p, s, px + 95 * s, py + 322 * s, 104 * s, tx, ty);
            if (heldSlot >= 0) lines(p, s, rx, top + 200 * s, 22 * s, rw, 0xFFE65100, "Escolha onde colocar", "e aperte OK");
            else if (gamepadMode) lines(p, s, rx, top + 188 * s, 20 * s, rw, INK_DIM, "R2: jogar 1 para o amigo", "L2: jogar a pilha toda", "X: mover   △: barra/mochila", "L3: organizar   Bola: fechar", "L1/R1: trocar de aba");
            else lines(p, s, rx, top + 200 * s, 20 * s, rw, INK_DIM, "OK: mover o item", "Na aba: organizar", "Voltar: fechar");
            return;
        }
        p.rect(px + 45 * s, py + 124 * s, 100 * s, 100 * s, 0xFFEDEDED);
        if (game.creative) {
            int cols = 8, vis = 5, cur = paletteCursor / cols, rows = (palette.length + cols - 1) / cols, first = Math.max(0, Math.min(cur - 2, rows - vis));
            for (int i = first * cols; i < palette.length && i < (first + vis) * cols; i++) {
                float x = sx + i % cols * (st + 8 * s), y = top + 5 * s + (i / cols - first) * st;
                slot(p, s, x, y, ss, palette[i], 1, !invOnTabs && i == paletteCursor, false);
                hit(x, y, ss, ss, H_PAL, i);
            }
            p.tile(Items.icon(palette[paletteCursor]), px + 53 * s, py + 132 * s, 84 * s);
            fit(p, Items.name(palette[paletteCursor]), rx + 20 * s, top + 34 * s, 30 * s, rw - 20 * s, INK);
            lines(p, s, rx + 20 * s, top + 90 * s, 21 * s, rw - 20 * s, INK_DIM, "X: colocar no espaço " + (game.selected + 1) + " da barra", "L1/R1: trocar de aba", "Bola: fechar");
            return;
        }
        float bw = px + 1224 * s - sx, cw = (bw - (Recipes.CAT.length - 1) * 6 * s) / Recipes.CAT.length;
        for (int i = 0; i < Recipes.CAT.length; i++) {
            float x = sx + i * (cw + 6 * s);
            p.rect(x, top, cw, 38 * s, i == craftCat ? 0xFF2E7D32 : 0xFFE4E4E4);
            p.text(Recipes.CAT[i], x + cw / 2, top + 27 * s, 21 * s, i == craftCat ? 0xFFFFFFFF : INK, 1);
            hit(x, top, cw, 38 * s, H_CAT, i);
        }
        Recipes.Recipe[] rs = recipes();
        int n = rs.length, vis = 5;
        if (craftCursor >= n) craftCursor = n - 1;
        int first = Math.max(0, Math.min(craftCursor - 2, n - vis));
        for (int k = 0; k < vis && first + k < n; k++) {
            Recipes.Recipe r = rs[first + k];
            boolean f = !invOnTabs && first + k == craftCursor, fix = r == REPAIR, ok = fix ? game.canRepairHeld() : r.can(inv);
            float y = top + 45 * s + k * 55 * s, mid = sx + 440 * s;
            p.rect(sx, y, bw, 51 * s, f ? 0xFFFFF0C0 : 0xFFF0F0F0);
            if (f) p.rectStroke(sx, y, bw, 51 * s, 3 * s, ACCENT);
            p.tile(fix ? Tex.XP_ORB : Items.icon(r.out), sx + 8 * s, y + 5 * s, 41 * s);
            fit(p, fix ? "Consertar " + Items.name(game.selectedItem()) : r.outCount + " " + Items.name(r.out), sx + 60 * s, y + 34 * s, 25 * s, 370 * s, ok ? INK : INK_DIM);
            fit(p, fix ? Game.REPAIR_LEVELS + " níveis (você tem " + game.xpLevel() + ")" : r.ingredients(), mid, y + 33 * s, 21 * s, bw - 450 * s, ok ? 0xFF2E7D32 : 0xFFC62828);
            hit(sx, y, bw, 51 * s, H_CRAFT, first + k);
        }
        if (craftCursor >= 0 && craftCursor < n) p.tile(rs[craftCursor] == REPAIR ? Tex.XP_ORB : Items.icon(rs[craftCursor].out), px + 53 * s, py + 132 * s, 84 * s);
        lines(p, s, px + 14 * s, py + 250 * s, 18 * s, 166 * s, INK_DIM, (craftCursor + 1) + " de " + n, game.nearTable ? "X: criar  △: vários" : "Falta a bancada", "◀ ▶: assunto");
    }

    private void wideBox(Painter p, float s, float px, float py) {
        Container ct = game.openContainer;
        if (ct == null) return;
        float ss = WS * s, st = (WS + WG) * s, lx = px + 14 * s, rx = px + 1222 * s - 9 * st + WG * s, top = py + 12 * s, lw = 9 * st;
        p.rect(px + 612 * s, py + 14 * s, 3 * s, 312 * s, 0xFFD0D0D0);
        if (ct.chest()) {
            for (int i = 0; i < 27; i++) {
                float x = lx + i % 9 * st, y = top + i / 9 * st;
                slot(p, s, x, y, ss, ct.inv, i, ctSection == 0 && ctCursor == i, false);
                hit(x, y, ss, ss, H_CTTOP, i);
            }
        } else {
            String[] lb = {"Para assar", "Combustível", "Pronto"};
            for (int i = 0; i < 3; i++) {
                float x = lx + 40 * s + i * 180 * s;
                p.text(lb[i], x + 36 * s, top + 24 * s, 20 * s, INK_DIM, 1);
                slot(p, s, x, top + 34 * s, 72 * s, ct.inv, i, ctSection == 0 && ctCursor == i, false);
                hit(x, top + 34 * s, 72 * s, 72 * s, H_CTTOP, i);
            }
            float fire = ct.burnMax > 0 ? ct.burn / ct.burnMax : 0;
            p.rect(lx + 40 * s, top + 126 * s, 432 * s, 16 * s, 0xFFD0D0D0);
            p.rect(lx + 40 * s, top + 126 * s, 432 * s * ct.cook, 16 * s, 0xFF424242);
            p.rect(lx + 40 * s, top + 150 * s, 432 * s, 12 * s, 0xFFD0D0D0);
            p.rect(lx + 40 * s, top + 150 * s, 432 * s * fire, 12 * s, 0xFFFF8020);
        }
        for (int i = 0; i < Inventory.MAIN; i++) {
            float x = rx + i % 9 * st, y = top + i / 9 * st + (i >= 9 ? 8 * s : 0);
            slot(p, s, x, y, ss, game.inv, i, ctSection == 1 && ctCursor == i, false);
            hit(x, y, ss, ss, H_CTINV, i);
        }
        Inventory si = ctSection == 0 ? ct.inv : game.inv;
        fit(p, (ct.chest() ? Blocks.NAME[ct.type] : Blocks.NAME[ct.type] + (ct.burn > 0 ? ": acesa" : ": apagada")) + "  |  sua mochila à direita", lx, top + 214 * s, 21 * s, lw, INK_DIM);
        fit(p, ctCursor < si.size() ? itemLabel(si, ctCursor) : "", lx, top + 252 * s, 28 * s, lw, INK);
        fit(p, (gamepadMode ? "X" : "OK") + ": passar a pilha para o outro lado   " + (gamepadMode ? "Bola" : "Voltar") + ": fechar", lx, top + 292 * s, 20 * s, lw, INK_DIM);
    }

    private void drawContainer(Painter p, float s) {
        lightUi = true;
        try { drawContainerBody(p, s); } finally { lightUi = false; }
    }

    private void drawContainerBody(Painter p, float s) {
        final int TEXT = INK, DIM = INK_DIM;
        Container ct = game.openContainer;
        if (ct == null) return;
        int W = p.width(), H = p.height();
        float pw = 940 * s, ph = 660 * s, px = (W - pw) / 2, py = (H - ph) / 2 - 10 * s;
        whitePanel(p, s, px, py, pw, ph);
        float ss = (ct.chest() ? 48 : 52) * s, gap = 8 * s, tw = 9 * ss + 8 * gap, sx = (W - tw) / 2;
        float y = py + 56 * s;
        if (ct.chest()) {
            String hd = game.shop.header(ct);
            p.text(Blocks.NAME[ct.type], W / 2f, py + (hd == null ? 40 : 30) * s, (hd == null ? 30 : 24) * s, TEXT, 1);
            if (hd != null) {
                float fs = 18 * s, hw = p.textWidth(hd, fs);
                if (hw > pw - 60 * s) fs *= (pw - 60 * s) / hw;
                p.text(hd, W / 2f, py + 51 * s, fs, 0xFF2E7D32, 1);
            }
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 9; c++) {
                    int i = r * 9 + c;
                {
                    slot(p, s, sx + c * (ss + gap), y + r * (ss + gap), ss, ct.inv, i, ctSection == 0 && ctCursor == i, false);
                    hit(sx + c * (ss + gap), y + r * (ss + gap), ss, ss, H_CTTOP, i);
                }
                }
            y += 3 * (ss + gap) + 22 * s;
        } else {
            p.text("Fornalha", W / 2f, py + 40 * s, 30 * s, TEXT, 1);
            String[] lb = {"Para assar", "Combustível", "Pronto"};
            float bx = W / 2f - 280 * s;
            float[] xs = {bx, bx + 200 * s, bx + 440 * s};
            for (int i = 0; i < 3; i++) {
                slot(p, s, xs[i], y + 22 * s, ss + 16 * s, ct.inv, i, ctSection == 0 && ctCursor == i, false);
                hit(xs[i], y + 22 * s, ss + 16 * s, ss + 16 * s, H_CTTOP, i);
                p.text(lb[i], xs[i] + (ss + 16 * s) / 2, y + 14 * s, 18 * s, DIM, 1);
            }
            // fogo e progresso
            float fx = xs[1] + ss + 40 * s, fy = y + 40 * s;
            float fire = ct.burnMax > 0 ? ct.burn / ct.burnMax : 0;
            p.rect(fx, fy, 140 * s, 14 * s, 0xFF9E9E9E);
            p.rect(fx, fy, 140 * s * ct.cook, 14 * s, 0xFF424242);
            p.rect(fx, fy + 26 * s, 140 * s, 10 * s, 0xFF9E9E9E);
            p.rect(fx, fy + 26 * s, 140 * s * fire, 10 * s, 0xFFFF8020);
            p.text(ct.burn > 0 ? "Acesa" : "Apagada", fx + 70 * s, fy + 62 * s, 17 * s, ct.burn > 0 ? 0xFFE65100 : DIM, 1);
            y += ss + 70 * s;
        }
        p.text("Sua mochila", sx, y + 4 * s, 20 * s, DIM, 0);
        y += 14 * s;
        for (int r = 0; r < Inventory.MAIN / 9; r++)
            for (int c = 0; c < 9; c++) {
                int i = r * 9 + c;
                float yy = y + r * (ss + gap) + (r > 0 ? 8 * s : 0);
                slot(p, s, sx + c * (ss + gap), yy, ss, game.inv, i, ctSection == 1 && ctCursor == i, false);
                hit(sx + c * (ss + gap), yy, ss, ss, H_CTINV, i);
            }
        Inventory si = ctSection == 0 ? ct.inv : game.inv;
        int id = ctCursor < si.size() ? si.id[ctCursor] : 0;
        p.text(id == 0 ? "(vazio)" : Items.name(id), W / 2f, py + ph - 42 * s, 22 * s, TEXT, 1);
        touchClose(p, s, px, py, pw);
        if (touchMode) p.text("Toque num item para mandar a pilha para o outro lado", W / 2f, py + ph - 14 * s, 17 * s, DIM, 1);
        else p.text(Blocks.oven(ct.type) ? "OK: mover (minério/areia/carne vão para assar, carvão/madeira para o fogo)   Voltar: fechar"
                : "OK: mover a pilha para o outro lado   Voltar: fechar", W / 2f, py + ph - 14 * s, 17 * s, DIM, 1);
    }

    private static final int HELP_ROWS = 19;
    private static final String[] HELP_LINES;
    private static final String[] HELP_TEXT = {
                    "CONTROLE REMOTO DA TV",
                    "Modo andar:",
                    "  ▲ / ▼  andar para frente / trás",
                    "  ◀ / ▶  virar",
                    "  OK  entra no modo mira",
                    "  Voltar  menu rápido (trocar item, mochila,",
                    "          pular, voar, pausa)",
                    "Modo mira (mira amarela):",
                    "  Setas  mover a mira",
                    "  OK (toque)  usar / colocar / comer / abrir",
                    "  OK (segure)  quebrar bloco / atacar",
                    "  Voltar  volta a andar",
                    "Degraus de 1 bloco: o pulo é automático.",
                    "Fire TV: ◀◀ ▶▶ trocam o item, ≡ abre a mochila.",
                    "",
                    "CONTROLE ESTILO PLAYSTATION",
                    "  Analógico esquerdo  andar  (L3: correr)",
                    "  Analógico direito  olhar",
                    "  X  pular  (voando: subir)",
                    "  Bola  agachar / descer / mergulhar",
                    "  R2  quebrar / atacar (cada aperto = golpe)",
                    "  L2  usar: colocar, comer, abrir baú, porta,",
                    "      cama, arco, vara de pescar",
                    "  L1 / R1  trocar item",
                    "  Direcional p/ cima  expressões",
                    "  Direcional p/ baixo  jogar 1 item (segure: a pilha)",
                    "  Na mochila: R2 joga 1, L2 joga a pilha toda",
                    "  Quadrado  mochila (△ cria vários)",
                    "  Triângulo  voar (Criativo)",
                    "  R3 ou Share  câmera atrás do personagem",
                    "  Options  pausa",
                    "  Botões trocados? Menu > Configurar controle",
                    "",
                    "2 JOGADORES",
                    "  Com o jogo aberto, aperte X no 2º controle.",
                    "  A bússola no canto aponta para o parceiro.",
                    "",
                    "SOBREVIVÊNCIA",
                    "  Madeira > tábuas > bancada de trabalho.",
                    "  Perto da bancada: ferramentas, fornalha,",
                    "  baú, cama, porta, escadas, arco e armaduras.",
                    "  Fornalha: minério bruto vira barra, carne assa,",
                    "  areia vira vidro. Combustível: carvão/madeira.",
                    "  Picareta de ferro quebra ouro e diamante",
                    "  (fundo das cavernas).",
                    "  Ouro: ferramentas rapidíssimas mas frágeis,",
                    "  encantam pela metade. Relógio: 4 ouro + carvão.",
                    "  Trilhos (ferro) e trilho elétrico (ouro) +",
                    "  vagonete. Cenoura e melancia: plante na terra",
                    "  arada. Poções: suporte + frasco de água.",
                    "  Trilho ao lado de outro 1 bloco acima vira rampa.",
                    "  Bigorna (10 ferro): conserta com o material.",
                    "  Mecanismos: alavanca/botão/placa + fio (cobre)",
                    "  abrem porta de ferro e movem pistões.",
                    "  Coletor sobre baú guarda o que cair em cima.",
                    "  Moradores têm 1 pedido por dia (veja na troca).",
                    "  Dificuldade: pausa > Opções.",
                    "  Portal: moldura de pedra rúnica (2x3 por dentro)",
                    "  + acendedor leva ao Abismo de Brasa.",
                    "  Argila (fundo dos rios): tijolo e terracota.",
                    "  Ferramentas gastam: veja a barrinha no item.",
                    "  Tochas (carvão + graveto) iluminam cavernas",
                    "  e impedem que Sombras apareçam.",
                    "  Cama: dorme a noite e marca onde renascer.",
                    "",
                    "CELULAR (TOQUE)",
                    "  Lado esquerdo: analógico para andar.",
                    "  Lado direito: arraste para olhar; toque usa,",
                    "  segure quebra. Botões Pular, Usar, Quebrar.",
                    "",
                    "MAIS COISAS",
                    "  Enxada em terra/grama faz terra arada.",
                    "  Sementes (do capim) viram trigo; 3 trigos = pão.",
                    "  Filhotes: trigo (vaca, ovelha, lhama, cabra),",
                    "  sementes (galinha), maçã (porco), flor (coelho).",
                    "  Balde na vaca ou cabra: leite (tira a lentidão).",
                    "  Cavalo: dome com maçã, ponha sela e monte.",
                    "  Lhama: sela para montar; baú nela (agache).",
                    "  Gato: dome com peixe; estourões têm medo dele.",
                    "  Bicho domado: usar troca seguir, ficar e buscar itens.",
                    "  Armário: agache e use para trocar de roupa.",
                    "  Tesoura na colmeia dá mel: as abelhas picam!",
                    "  Com fome, a comida que você pega é comida na hora.",
                    "  Vara de pescar: L2 na água, L2 ao fisgar.",
                    "  Experiência: conserte ferramentas na criação.",
                    "  Ruínas de pedra escondem baús com tesouro.",
                    "  Estourão (verde) explode: fique longe!",
                    "  Arqueiro atira de longe: proteja-se atrás de blocos.",
                    "  Aranhas sobem paredes; afogados vêm da água.",
                    "  Esqueleto de gelo (neve): flecha que deixa lento.",
                    "  Templo, iglu e gruta submersa têm baú.",
                    "",
                    "NOVIDADES DA 4.6",
                    "  Balão: ao soltar os botões ele fica parado no ar.",
                    "  O placar mostra quanto falta subir até a ilha.",
                    "  Pausa > Minijogos, para 1 ou 2 jogadores:",
                    "  Corrida de balão: passe pelas 12 argolas.",
                    "  Defesa do cristal: 8 ondas, com prêmio nas",
                    "  ondas 3, 5 e 8. Muros em volta ajudam muito.",
                    "  Amizade: carinho, banho e comida sobem até 3",
                    "  corações. O bicho corre, luta e presenteia mais.",
                    "  Arco-íris depois da chuva; a cada 5 dias, uma",
                    "  noite de chuva de estrelas.",
                    "  Opções > Jogo: chuva (agora é pouca) e câmera",
                    "  calma na montanha-russa.",
                    "",
                    "NOVIDADES DA 4.5",
                    "  História grande: As Três Terras. Peça a um",
                    "  morador: ilha, ruína, vulcão e um farol no fim.",
                    "  Montanha-russa: estação + postes (empilhe para",
                    "  subir). Use a estação para fechar e embarcar.",
                    "  Agache e use a estação: monta uma volta pronta.",
                    "  Bate-bate e tiro ao alvo: use e brinque. Com 20",
                    "  pontos no tiro você ganha uma pelúcia.",
                    "  Lojinha: encomendas e enfeites (estrelas).",
                    "  Caixa do museu: visitantes pagam para ver.",
                    "  Siga a baleia de submarino e ela canta!",
                    "",
                    "NOVIDADES DA 4.4",
                    "  Perdido? Pausa > O que eu faço agora?",
                    "  Profissões: cada um escolhe a sua na pausa.",
                    "  Pausa > Lugares marcados procura a Ilha do Céu",
                    "  (balão), a Ruína do Mar (submarino) e o Vulcão.",
                    "  Submarino: pular sobe, agachar desce, usar sai.",
                    "  Vulcão: use os 2 cristais juntos e acerte o Titã",
                    "  quando ele esfriar.",
                    "  Parque: trampolim, escorregador, tirolesa (use um",
                    "  poste e depois o outro) e roda-gigante.",
                    "  Panelão: misture 2 ou 3 comidas e ache 12 pratos.",
                    "  Balcão da lojinha: de dia os moradores compram.",
                    "  Fósseis nas rochas: monte no pedestal do museu.",
                    "  Piano e tambores gravam 3 músicas por mundo.",
                    "  Livro da aventura > Recordes da família.",
                    "",
                    "NOVIDADES DA 4.3",
                    "  Jogar itens: direcional p/ baixo joga 1; segure e",
                    "  joga a pilha. L2 também joga esmeralda, diamante",
                    "  e barras. Mire no amigo: o item vai direto a ele.",
                    "  Templo Gêmeo: masmorra para dois, com 4 salas.",
                    "  Pausa > Lugares marcados > Procurar o Templo.",
                    "  Amuleto Gêmeo: leva até o amigo (ou para casa).",
                    "  Vila: vizinhos se visitam e pedem obras. Veja o",
                    "  pedido em Pausa > Livro da aventura > Vila.",
                    "  Barraca de feira: a cada 3 dias, de manhã, os",
                    "  moradores compram e vendem barato.",
                    "  Opções > Imagem: distância máxima e céu suave.",
                    "NOVIDADES DA 4.2",
                    "  Pausa > Livro da aventura: coleções com prêmio,",
                    "  3 desafios por dia, adesivos, vila e fotos.",
                    "  Vila: casa fechada com porta, cama, luz e uma",
                    "  Placa de casa traz um morador. Cada cômodo novo",
                    "  (cozinha, sala, banheiro...) rende um presente.",
                    "  Fale com ele e peça ajuda na roça (ponha um baú).",
                    "  Balão: pular sobe, agachar desce. Cabem 2.",
                    "  Carrinho: ande para dirigir, agache para sair.",
                    "  Tela de pintura: use para desenhar. L1/R1 cor,",
                    "  R2 riscar, triângulo encher.",
                    "  Modo foto: R2 fotografa; veja no Livro.",
                    "  Presente: use com o item na mão; o amigo abre.",
                    "  Aquário: use com peixe cru. Bolo: 6 fatias.",
                    "  Opções > Jogo: ajuda para cada jogador e festas.",
                    "  Opções > Imagem: tela dividida lado a lado.",
    };

    static {
        // titulo nunca fica sozinho no pe da coluna, e coluna nova nunca comeca em branco
        java.util.ArrayList<String> l = new java.util.ArrayList<String>();
        for (String t : HELP_TEXT) {
            int row = l.size() % HELP_ROWS;
            boolean head = t.length() > 0 && !t.startsWith(" ") && t.equals(t.toUpperCase());
            if (t.length() == 0 && row == 0) continue;
            if (head) while (l.size() % HELP_ROWS > HELP_ROWS - 4) l.add("");
            l.add(t);
        }
        HELP_LINES = l.toArray(new String[l.size()]);
    }

    private static int helpPages() { return (HELP_LINES.length + 2 * HELP_ROWS - 1) / (2 * HELP_ROWS); }

    private void drawHelp(Painter p, float s) {
        p.rect(0, 0, p.width(), p.height(), 0xF0101828);
        float x1 = 70 * s, x2 = p.width() / 2f + 20 * s, y = 60 * s;
        int pages = helpPages(), last = pages - 1;
        p.text("Como jogar  (" + (helpPage + 1) + "/" + pages + ")", p.width() / 2f, y, 40 * s, ACCENT, 1);
        y += 48 * s;
        for (int k = 0; k < 2 * HELP_ROWS; k++) {
            int i = helpPage * 2 * HELP_ROWS + k;
            if (i >= HELP_LINES.length) break;
            String t = HELP_LINES[i];
            boolean head = t.length() > 0 && !t.startsWith(" ") && t.equals(t.toUpperCase());
            float fs = (head ? 24 : 20) * s, room = (k < HELP_ROWS ? x2 : p.width() - 10 * s) - (k < HELP_ROWS ? x1 : x2) - 16 * s, tw = p.textWidth(t, fs);
            if (tw > room) fs *= room / tw;
            p.text(t, k < HELP_ROWS ? x1 : x2, y + (k % HELP_ROWS) * 30 * s, fs, head ? ACCENT : TEXT, 0);
        }
        p.text(touchMode ? (helpPage < last ? "Toque para a próxima página" : "Toque para fechar")
                        : (helpPage < last ? "OK / ▶: próxima página" : "OK: fechar") + (helpPage > 0 ? "    ◀: anterior" : "") + "    Voltar: fechar",
                p.width() / 2f, p.height() - 24 * s, 20 * s, DIM, 1);
    }

    // ================================================================ 4.2: tela dividida, livro, pintura e fotos
    /** 2 jogadores: true = lado a lado. */
    public boolean sideBySide;
    public int partyOpt;
    private boolean fullMenu, photoShot, paintDrag;
    private Photos photos;
    private int craftCat, bookPage, photoSel, paintColor = 3, paintLast;
    private boolean photoFull, paintPen;
    private java.util.ArrayList<byte[]> paintUndo = new java.util.ArrayList<byte[]>();
    private float paintHold;

    private void setCat(int c) {
        craftCat = c;
        craftCache = null;
        craftCursor = 0;
        invOnTabs = false;
    }

    public Photos photos() {
        if (photos == null) photos = new Photos(plat.dataDir());
        return photos;
    }

    private void takePhoto(int w, int h) {
        int[] px = renderer.grab(w, h);
        boolean ok = photos().add(px, w, h);
        showToast(ok ? "Foto guardada no Livro (" + photos().ids.size() + "/" + Photos.MAX + ")" : "Álbum cheio: apague fotos no Livro");
        if (!ok) return;
        if (audio != null) audio.play(Audio.CLICK);
        if (game != null) game.album.event(Album.PHOTO, 1);
        plat.savePhoto(px, w, h);
    }

    // ---- livro
    private void bookKey(int nav) {
        if (bookPage == Album.PHOTOS && photoFull) {
            int n = photos().ids.size();
            if (nav == K_BACK || nav == K_OK) photoFull = false;
            else if (n > 0 && (nav == K_LEFT || nav == K_RIGHT)) photoSel = (photoSel + (nav == K_RIGHT ? 1 : n - 1)) % n;
            else if (nav == K_ALT) {
                photos().remove(photoSel);
                photoSel = Math.max(0, Math.min(photoSel, photos().ids.size() - 1));
                photoFull = !photos().ids.isEmpty();
                showToast("Foto apagada");
            }
            return;
        }
        if (nav == K_BACK || nav == K_MENU) {
            go(PAUSE);
            point("Livro");
            return;
        }
        if (bookPage == Album.PHOTOS && !photos().ids.isEmpty()) {
            int n = photos().ids.size();
            if (nav == K_OK) { photoFull = true; return; }
            if (nav == K_UP || nav == K_DOWN) {
                photoSel = Math.max(0, Math.min(n - 1, photoSel + (nav == K_DOWN ? 3 : -3)));
                return;
            }
            if (nav == K_RIGHT && photoSel < n - 1) { photoSel++; return; }
            if (nav == K_LEFT && photoSel > 0) { photoSel--; return; }
        }
        int n = Album.PAGE.length + 1;
        if (nav == K_RIGHT || nav == K_FF || nav == K_OK) bookPage = (bookPage + 1) % n;
        else if (nav == K_LEFT || nav == K_REW) bookPage = (bookPage + n - 1) % n;
        photoSel = 0;
    }

    public void cursorTest(int i) { cursor = i; }
    public void bookTest(int page) { bookPage = page; photoFull = false; }

    private void bar(Painter p, float x, float y, float w, float h, float k) {
        p.rect(x, y, w, h, 0xFFD8CDB4);
        p.rect(x, y, w * Math.max(0, Math.min(1, k)), h, k >= 1 ? 0xFF2E9E44 : 0xFFE09A2C);
    }

    /** Texto que encolhe para caber em max. */
    private static void fit(Painter p, String t, float x, float y, float fs, float max, int color) {
        float w = p.textWidth(t, fs);
        p.text(t, x, y, w > max ? fs * max / w : fs, color, 0);
    }

    private void drawBook(Painter p, float s) {
        final int INK = 0xFF3A2A18, SOFT = 0xFF7A6850;
        Album a = game.album;
        float W = p.width(), H = p.height(), pw = 1120 * s, ph = 650 * s, x = (W - pw) / 2, y = (H - ph) / 2;
        p.rect(x - 8 * s, y - 8 * s, pw + 16 * s, ph + 16 * s, 0xFF6A4626);
        p.rect(x, y, pw, ph, 0xFFF6EEDC);
        int n = Album.PAGE.length + 1;
        float tw = (pw - 24 * s) / n;
        for (int i = 0; i < n; i++) {
            boolean on = i == bookPage;
            p.rect(x + 12 * s + i * tw, y + 12 * s, tw - 6 * s, 44 * s, on ? ACCENT : 0xFFE2D4B6);
            p.text(i < n - 1 ? Album.PAGE[i] : "Recordes", x + 12 * s + i * tw + (tw - 6 * s) / 2, y + 41 * s, 20 * s, INK, 1);
            hit(x + 12 * s + i * tw, y + 12 * s, tw - 6 * s, 44 * s, H_BOOK, i);
        }
        float top = y + 100 * s, cx = x + pw / 2;
        String foot = touchMode ? "Toque numa aba  ·  Voltar fecha" : gamepadMode ? "L1 / R1: virar página   Bola: fechar" : "◀ ▶: virar página   Voltar: fechar";
        if (bookPage == Album.TODAY) {
            p.text("Desafios de hoje  ·  dia " + game.day(), cx, top, 30 * s, INK, 1);
            for (int i = 0; i < 3; i++) {
                float ry = top + 34 * s + i * 108 * s;
                int t = a.today[i], need = Album.need(t);
                boolean ok = t >= 0 && a.done[i] >= need;
                p.rect(x + 60 * s, ry, pw - 120 * s, 94 * s, ok ? 0xFFDDF0D2 : 0xFFFFFFFF);
                p.text(t < 0 ? "Volte ao jogo por um instante para sortear" : (ok ? "✓ " : "") + Album.taskText(t), x + 84 * s, ry + 42 * s, 27 * s, INK, 0);
                p.text(Math.min(a.done[i], need) + " / " + need, x + pw - 84 * s, ry + 42 * s, 27 * s, ok ? 0xFF2E7D32 : INK, 2);
                bar(p, x + 84 * s, ry + 62 * s, pw - 168 * s, 14 * s, a.done[i] / (float) need);
            }
            p.text("Cada desafio dá um adesivo" + (game.creative ? "" : ", 2 esmeraldas e experiência") + ". Amanhã tem outros!", cx, top + 390 * s, 22 * s, SOFT, 1);
            for (int k = 1; k <= 5; k++) {
                float bx = x + 60 * s + (k - 1) * 204 * s;
                p.text(Album.PAGE[k], bx + 90 * s, top + 440 * s, 20 * s, INK, 1);
                bar(p, bx, top + 452 * s, 180 * s, 12 * s, a.count(k) / (float) Album.size(k));
                p.text(a.count(k) + "/" + Album.size(k), bx + 90 * s, top + 486 * s, 18 * s, SOFT, 1);
            }
        } else if (bookPage <= Album.STICKERS) {
            int size = Album.size(bookPage), got = a.count(bookPage);
            p.text(Album.PAGE[bookPage] + ": " + got + " de " + size, x + 50 * s, top, 28 * s, INK, 0);
            p.text(got == size ? "Página completa! ✓" : "Prêmio: " + Album.prize(bookPage), x + pw - 50 * s, top, 22 * s, got == size ? 0xFF2E7D32 : SOFT, 2);
            int cols = size <= 8 ? 4 : size <= 18 ? 6 : 7, rows = (size + cols - 1) / cols;
            float cw = (pw - 80 * s) / cols, ch = Math.min(200 * s, 470 * s / rows), ic = Math.min(cw * 0.62f, ch - 38 * s);
            for (int i = 0; i < size; i++) {
                float qx = x + 40 * s + (i % cols) * cw, qy = top + 24 * s + (i / cols) * ch;
                boolean has = a.has(bookPage, i);
                p.rect(qx + 4 * s, qy + 3 * s, cw - 8 * s, ch - 6 * s, has ? 0xFFFFFFFF : 0xFFE6DAC0);
                if (has) p.tile(Album.icon(bookPage, i), qx + (cw - ic) / 2, qy + 8 * s, ic);
                else p.text("?", qx + cw / 2, qy + ic * 0.8f, ic * 0.75f, 0xFFBBA985, 1);
                float fs = 18 * s, w = p.textWidth(Album.name(bookPage, i), fs);
                if (w > cw - 14 * s) fs *= (cw - 14 * s) / w;
                p.text(Album.name(bookPage, i), qx + cw / 2, qy + ch - 11 * s, fs, has ? INK : 0xFFA08C66, 1);
            }
            if (bookPage == Album.STICKERS) foot = "Adesivos vêm dos desafios do dia  ·  " + foot;
            else if (bookPage == Album.ANIMALS || bookPage == Album.SEA) foot = "Chegue perto e olhe para o bicho  ·  " + foot;
        } else if (bookPage == Album.PAGE.length) {
            p.text(game.records.champion(), cx, top, 26 * s, INK, 1);
            for (int c = 0; c < Records.NAME.length; c++) {
                float qx = x + 30 * s + (c % 4) * (pw - 60 * s) / 4, qy = top + 24 * s + (c / 4) * 122 * s, qw = (pw - 60 * s) / 4 - 10 * s;
                p.rect(qx, qy, qw, 112 * s, 0xFFFFFFFF);
                fit(p, Records.NAME[c], qx + 14 * s, qy + 26 * s, 20 * s, qw - 24 * s, 0xFF2E7D32);
                for (int i = 0; i < Records.TOP; i++) {
                    boolean has = game.records.who(c, i) != null;
                    fit(p, (i + 1) + "º  " + (has ? game.records.who(c, i) : "ninguém ainda"), qx + 14 * s, qy + (52 + i * 25) * s, 19 * s, qw - 24 * s - (has ? p.textWidth(game.records.value(c, i), 17 * s) + 10 * s : 0), has ? INK : 0xFFBBA985);
                    if (has) p.text(game.records.value(c, i), qx + qw - 12 * s, qy + (52 + i * 25) * s, 17 * s, INK, 2);
                }
            }
            foot = "Nomes: Pausa > Opções > Jogo  ·  " + foot;
        } else if (bookPage == Album.TOWN) {
            Village v = game.village;
            int res = v.residents(), next = v.nextNeed();
            p.text(v.levelName() + "  ·  " + res + (res == 1 ? " morador" : " moradores"), x + 50 * s, top, 28 * s, INK, 0);
            p.text(next == 0 ? "Nível máximo! ✓" : "Próximo nível: " + next + (next == 1 ? " morador" : " moradores"), x + pw - 50 * s, top, 22 * s, SOFT, 2);
            float lw = pw * 0.5f;
            if (v.homes.isEmpty()) {
                String[] t = {"Sua vila ainda não tem casas.", "", "1. Construa uma casa com telhado", "2. Ponha porta, cama e luz", "3. Prenda a Placa de casa na parede", "    do lado de dentro", "4. Espere: um morador vem morar!", "", "Placa: 4 tábuas + 1 graveto na bancada"};
                for (int i = 0; i < t.length; i++) p.text(t[i], x + 50 * s, top + 50 * s + i * 36 * s, 23 * s, INK, 0);
            }
            for (int i = 0; i < v.homes.size() && i < 7; i++) {
                Village.Home h = v.homes.get(i);
                float ry = top + 26 * s + i * 52 * s;
                p.text(h.lives ? h.name + ", " + Game.JOB_NAME[h.job] + (h.helper ? " (ajudante)" : "") : "Casa vazia", x + 50 * s, ry + 20 * s, 21 * s, INK, 0);
                String d = h.ok ? Village.roomList(h.rooms) : h.lack.length() > 0 ? h.lack : "chegue perto para conferir";
                float fs = 16 * s, w = p.textWidth(d, fs);
                if (w > lw - 60 * s) fs *= (lw - 60 * s) / w;
                p.text(d, x + 50 * s, ry + 41 * s, fs, h.ok ? 0xFF2E7D32 : 0xFFC05020, 0);
            }
            if (v.homes.size() > 7) p.text("e mais " + (v.homes.size() - 7) + " casas", x + 50 * s, top + 404 * s, 18 * s, SOFT, 0);
            if (!v.homes.isEmpty()) {
                float qy = top + 414 * s;
                p.rect(x + 40 * s, qy, lw - 40 * s, 92 * s, 0xFFFFE9B8);
                String j = v.jobText(), l2 = j == null ? "Obras entregues: " + v.built + ". Amanhã tem outro!" : "Precisa: " + v.jobHint();
                if (j == null) j = "Nenhum pedido de obra agora";
                fit(p, j, x + 52 * s, qy + 28 * s, 20 * s, lw - 64 * s, INK);
                fit(p, l2, x + 52 * s, qy + 53 * s, 17 * s, lw - 64 * s, 0xFF2E7D32);
                fit(p, v.fairWhen(), x + 52 * s, qy + 79 * s, 17 * s, lw - 64 * s, SOFT);
            }
            float rx = x + lw + 30 * s;
            p.rect(rx - 16 * s, top + 16 * s, lw - 50 * s, 490 * s, 0xFFFFFFFF);
            p.text("Cômodos que rendem presente", rx, top + 48 * s, 22 * s, INK, 0);
            for (int i = 0; i < Village.ROOM.length; i++) {
                float ry = top + 84 * s + i * 53 * s, fs = 17 * s, w = p.textWidth(Village.ROOM_HINT[i], fs);
                if (w > lw - 80 * s) fs *= (lw - 80 * s) / w;
                p.text(Village.ROOM[i], rx, ry, 20 * s, 0xFF2E7D32, 0);
                p.text(Village.ROOM_HINT[i], rx, ry + 21 * s, fs, SOFT, 0);
            }
        } else {
            Photos f = photos();
            int c = f.ids.size();
            photoSel = Math.max(0, Math.min(photoSel, c - 1));
            if (c == 0) {
                p.text("Nenhuma foto ainda", cx, top + 160 * s, 32 * s, INK, 1);
                p.text("Com 1 jogador: Pausa > Modo foto. " + (gamepadMode ? "Aperte R2 para fotografar" : touchMode ? "Toque na tela para fotografar" : "OK fotografa"), cx, top + 210 * s, 23 * s, SOFT, 1);
            } else if (photoFull) {
                int[] px = f.get(photoSel);
                float iw = 850 * s, ih = iw * 9 / 16;
                p.rect(cx - iw / 2 - 10 * s, top - 26 * s, iw + 20 * s, ih + 20 * s, 0xFFFFFFFF);
                if (px != null) p.image(px, Photos.W, Photos.H, cx - iw / 2, top - 16 * s, iw, ih);
                hit(cx - iw / 2, top, iw, ih, H_PHOTO, photoSel);
                if (touchMode) {
                    p.rect(x + pw - 130 * s, top - 20 * s, 116 * s, 44 * s, 0xFF8A2A2A);
                    p.text("Apagar", x + pw - 72 * s, top + 10 * s, 20 * s, TEXT, 1);
                    hit(x + pw - 130 * s, top - 20 * s, 116 * s, 44 * s, H_BOOK, 90);
                }
                foot = (photoSel + 1) + " de " + c + (touchMode ? "  ·  toque na foto para voltar" : gamepadMode ? "   ◀ ▶: outra   Triângulo: apagar   Bola: voltar" : "   ◀ ▶: outra   Voltar: voltar");
            } else {
                int first = photoSel / 6 * 6;
                float iw = 330 * s, ih = iw * 9 / 16;
                p.text("Fotos: " + c + " de " + Photos.MAX, x + 50 * s, top, 26 * s, INK, 0);
                for (int i = first; i < Math.min(c, first + 6); i++) {
                    float qx = x + 40 * s + ((i - first) % 3) * (iw + 24 * s), qy = top + 26 * s + (i - first) / 3 * (ih + 34 * s);
                    p.rect(qx - 7 * s, qy - 7 * s, iw + 14 * s, ih + 14 * s, i == photoSel ? ACCENT : 0xFFFFFFFF);
                    int[] px = f.get(i);
                    if (px != null) p.image(px, Photos.W, Photos.H, qx, qy, iw, ih);
                    hit(qx, qy, iw, ih, H_PHOTO, i);
                }
                foot = (touchMode ? "Toque numa foto para ampliar  ·  " : "OK: ampliar  ·  ") + foot;
            }
        }
        p.text(foot, cx, y + ph - 18 * s, 19 * s, SOFT, 1);
        if (touchMode) {
            p.rect(x + pw - 56 * s, y + ph - 52 * s, 44 * s, 40 * s, 0xFF8A2A2A);
            p.text("✕", x + pw - 34 * s, y + ph - 23 * s, 24 * s, TEXT, 1);
            hit(x + pw - 56 * s, y + ph - 52 * s, 44 * s, 40 * s, H_CLOSE, 0);
        }
    }

    // ---- pintura
    private static final String[] PAINT_BTN = {"Pincel", "Encher", "Desfazer", "Limpar", "Pronto"};

    private void paintSnap() {
        paintUndo.add(game.canvasOpen().clone());
        if (paintUndo.size() > 30) paintUndo.remove(0);
    }

    private void dab(int i) { game.canvasOpen()[i] = (byte) paintColor; }

    private void fillFrom(int at) {
        byte[] c = game.canvasOpen();
        int old = c[at];
        if (old == paintColor) return;
        paintSnap();
        int[] q = new int[256];
        int n = 0;
        q[n++] = at;
        c[at] = (byte) paintColor;
        for (int i = 0; i < n; i++) {
            int x = q[i] % 16, y = q[i] / 16;
            for (int k = 0; k < 4; k++) {
                int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), ny = y + (k == 2 ? 1 : k == 3 ? -1 : 0);
                if (nx < 0 || ny < 0 || nx > 15 || ny > 15 || c[ny * 16 + nx] != old) continue;
                c[ny * 16 + nx] = (byte) paintColor;
                q[n++] = ny * 16 + nx;
            }
        }
    }

    private void paintDone() {
        boolean any = false;
        for (byte b : game.canvasOpen()) if (b != 0) any = true;
        if (any) game.album.event(Album.PAINT, 1);
        paintUndo.clear();
        game.closeUi();
        go(PLAY);
    }

    /** Analogico segurado: o pincel continua andando. */
    private void paintRepeat(float dt) {
        for (int i = 0; i < (coop() ? 2 : 1); i++) {
            if (coop()) bindPlayer(i);
            if (state != PAINT || navX == 0 && navY == 0) {
                if (i == 0) paintHold = 0;
                continue;
            }
            paintHold += dt;
            if (paintHold < 0.32f) continue;
            paintHold -= 0.07f;
            if (navX != 0) menuKey(navX > 0 ? K_RIGHT : K_LEFT);
            if (navY != 0) menuKey(navY > 0 ? K_DOWN : K_UP);
        }
        if (coop()) bindPlayer(0);
    }

    private void paintKey(int nav) {
        if (nav == K_BACK || nav == K_MENU) {
            paintDone();
            return;
        }
        if (nav == K_REW || nav == K_FF) {
            paintColor = (paintColor + (nav == K_FF ? 1 : 15)) % 16;
            return;
        }
        if (nav == K_ALT) {
            fillFrom(cursor < 256 ? cursor : paintLast);
            return;
        }
        if (nav == K_THROW || nav == K_THROW_ALL) {
            if (time - lastThrowAt < 0.2f) return;
            lastThrowAt = time;
            togglePen();
            return;
        }
        if (cursor < 256) {
            int x = cursor % 16, y = cursor / 16;
            if (nav == K_OK) {
                paintSnap();
                dab(cursor);
            } else if (nav == K_DOWN && y == 15) {
                paintLast = cursor;
                cursor = 256 + x;
                return;
            } else {
                x = Math.max(0, Math.min(15, x + (nav == K_RIGHT ? 1 : nav == K_LEFT ? -1 : 0)));
                y = Math.max(0, y + (nav == K_DOWN ? 1 : nav == K_UP ? -1 : 0));
                cursor = y * 16 + x;
                if (paintPen) dab(cursor);
            }
            paintLast = cursor;
        } else if (cursor < 272) {
            int c = cursor - 256;
            if (nav == K_OK) {
                paintColor = c;
                cursor = paintLast;
            } else if (nav == K_UP) cursor = 240 + c;
            else if (nav == K_DOWN) cursor = 272 + Math.min(4, c * 5 / 16);
            else cursor = 256 + (c + (nav == K_RIGHT ? 1 : 15)) % 16;
        } else {
            int b = cursor - 272;
            if (nav == K_UP) cursor = 256 + b * 3 + 1;
            else if (nav == K_LEFT || nav == K_RIGHT) cursor = 272 + (b + (nav == K_RIGHT ? 1 : 4)) % 5;
            else if (nav == K_OK) {
                if (b == 0) {
                    togglePen();
                    cursor = paintLast;
                } else if (b == 1) fillFrom(paintLast);
                else if (b == 2) {
                    if (!paintUndo.isEmpty()) System.arraycopy(paintUndo.remove(paintUndo.size() - 1), 0, game.canvasOpen(), 0, 256);
                } else if (b == 3) {
                    paintSnap();
                    java.util.Arrays.fill(game.canvasOpen(), (byte) 0);
                } else paintDone();
            }
        }
    }

    // ---------------------------------------------------------------- 4.4: piano e tambores
    private static final String[] JAM_BTN = {"Gravar", "Tocar", "Música", "Sair"};
    private static final int[] JAM_COL = {0xFFE85050, 0xFFF09040, 0xFFF0D040, 0xFF60C860, 0xFF40B8D8, 0xFF5070E0, 0xFFA060D8, 0xFFE070B0};
    private static final String[] JAM_PAD = {"◀", "▼", "▲", "▶", "X", "Quad.", "Triâng.", "R1"};

    private void nickDone() {
        nick = 0;
        go(OPTS);
        optPage = 3;
        point("Nome do jogador");
    }

    private void jamPress(int i) {
        Jam jam = game.jam;
        if (i < Jam.KEYS) jam.hit(i);
        else if (i == 8) jam.record();
        else if (i == 9) jam.play();
        else if (i == 10) jam.nextSlot();
        else {
            if (jam.recording) jam.stop();
            game.closeUi();
            go(PLAY);
        }
    }

    private void jamKey(int nav) {
        if (nav == K_BACK) { jamPress(11); return; }
        if (gamepadMode) {
            int k = nav == K_LEFT ? 0 : nav == K_DOWN ? 1 : nav == K_UP ? 2 : nav == K_RIGHT ? 3 : nav == K_OK ? 4 : nav == K_MENU ? 5 : nav == K_ALT ? 6 : nav == K_FF ? 7
                    : nav == K_REW ? 8 : -1;
            if (k >= 0) jamPress(k);
            else if ((nav == K_THROW || nav == K_THROW_ALL) && time - lastThrowAt > 0.2f) {
                lastThrowAt = time;
                jamPress(nav == K_THROW ? 9 : 10);
            }
            return;
        }
        if (nav == K_MENU) jamPress(11);
        else if (nav == K_OK) jamPress(cursor);
        else if (cursor < 8) {
            if (nav == K_LEFT || nav == K_RIGHT) cursor = (cursor + (nav == K_RIGHT ? 1 : 7)) % 8;
            else if (nav == K_DOWN) cursor = 8 + cursor / 2;
        } else if (nav == K_UP) cursor = (cursor - 8) * 2;
        else if (nav == K_LEFT || nav == K_RIGHT) cursor = 8 + (cursor - 8 + (nav == K_RIGHT ? 1 : 3)) % 4;
    }

    private void drawJam(Painter p, float s) {
        Jam j = game.jam;
        float W = p.width(), H = p.height();
        s = Math.max(s, Math.min(W / 940f, H / 480f)); // em dupla, ocupa melhor a metade da tela
        float pw = Math.min(W - 20 * s, 900 * s), ph = 330 * s, x = (W - pw) / 2, y = H - ph - 20 * s;
        p.rect(x, y, pw, ph, 0xE8202838);
        p.text(j.inst == 0 ? "Piano" : "Tambores", x + 20 * s, y + 36 * s, 26 * s, TEXT, 0);
        p.text(j.recording ? "● Gravando: toque a primeira nota" + (j.len[j.slot] > 0 ? " (" + j.len[j.slot] + ")" : "") : j.playing ? "▶ Tocando a música " + (j.slot + 1)
                : "Música " + (j.slot + 1) + (j.len[j.slot] == 0 ? ": vazia" : ": " + j.len[j.slot] + " notas"), x + pw - 20 * s, y + 36 * s, 21 * s, j.recording ? 0xFFFF7060 : DIM, 2);
        float kw = (pw - 40 * s) / 8;
        for (int i = 0; i < 8; i++) {
            float kx = x + 20 * s + i * kw, lift = j.glow[i] * 8 * s;
            p.rect(kx + 3 * s, y + 52 * s + lift, kw - 6 * s, 160 * s, j.glow[i] > 0.3f ? 0xFFFFFFFF : JAM_COL[i]);
            if (!gamepadMode && !touchMode && cursor == i) p.rectStroke(kx + 1 * s, y + 50 * s, kw - 2 * s, 164 * s, 5 * s, 0xFFFFFFFF);
            float fs = (j.inst == 0 ? 28 : 19) * s;
            p.text(j.inst == 0 ? Jam.NOTE[i] : Jam.HIT[i], kx + kw / 2, y + 130 * s + lift, fs, 0xFF1A1A1A, 1);
            if (gamepadMode) p.text(JAM_PAD[i], kx + kw / 2, y + 190 * s + lift, 20 * s, 0xFF303030, 1);
            hit(kx, y + 52 * s, kw, 160 * s, H_JAM, i);
        }
        float bw = (pw - 40 * s) / 4;
        for (int i = 0; i < 4; i++) {
            float bx = x + 20 * s + i * bw;
            boolean f = !gamepadMode && !touchMode && cursor == 8 + i, on = i == 0 && j.recording || i == 1 && j.playing;
            p.rect(bx + 4 * s, y + 232 * s, bw - 8 * s, 48 * s, f ? ACCENT : on ? 0xFFB03030 : PANEL);
            p.text(on ? "Parar" : i == 2 ? "Música " + (j.slot + 1) : JAM_BTN[i], bx + bw / 2, y + 264 * s, 21 * s, f ? 0xFF1A1A1A : TEXT, 1);
            hit(bx, y + 226 * s, bw, 58 * s, H_JAM, 8 + i);
        }
        p.text(touchMode ? "Toque nas teclas" : gamepadMode ? "L1: gravar   R2: tocar   L2: trocar de música   Bola: sair" : "◀ ▶ e OK: tocar   ▼: gravar e ouvir   Voltar: sair", W / 2, y + 310 * s, 18 * s, DIM, 1);
    }

    private void togglePen() {
        paintPen = !paintPen;
        if (paintPen) {
            paintSnap();
            dab(cursor < 256 ? cursor : paintLast);
        }
    }

    private void drawPaint(Painter p, float s) {
        float W = p.width(), H = p.height(), cell = 30 * s, gs = 16 * cell, x = (W - gs) / 2, y = (H - 660 * s) / 2 + 34 * s;
        p.text("Pintura", W / 2, y - 10 * s, 28 * s, TEXT, 1);
        p.rect(x - 14 * s, y, gs + 28 * s, gs + 28 * s, 0xFF8A5A30);
        y += 14 * s;
        byte[] c = game.canvasOpen();
        for (int i = 0; i < 256; i++) {
            float qx = x + (i % 16) * cell, qy = y + (i / 16) * cell;
            p.rect(qx, qy, cell + 1, cell + 1, 0xFF000000 | Tex.PALETTE[c[i]]);
            hit(qx, qy, cell, cell, H_PAINT, i);
        }
        if (cursor < 256) {
            float qx = x + (cursor % 16) * cell, qy = y + (cursor / 16) * cell;
            p.rectStroke(qx - 2 * s, qy - 2 * s, cell + 4 * s, cell + 4 * s, 5 * s, 0xFF000000);
            p.rectStroke(qx - 1 * s, qy - 1 * s, cell + 2 * s, cell + 2 * s, 2.5f * s, paintPen ? 0xFFFF5050 : 0xFFFFFFFF);
        }
        y += gs + 26 * s;
        for (int i = 0; i < 16; i++) {
            float qx = x + i * cell;
            p.rect(qx + 1, y, cell - 2, cell, 0xFF000000 | Tex.PALETTE[i]);
            if (i == paintColor) p.rectStroke(qx, y - 3 * s, cell, cell + 6 * s, 4 * s, ACCENT);
            if (cursor == 256 + i) p.rectStroke(qx, y, cell, cell, 3 * s, 0xFFFFFFFF);
            hit(qx, y, cell, cell, H_PAINT, 256 + i);
        }
        y += cell + 12 * s;
        float bw = 118 * s, bx = (W - 5 * bw - 4 * 8 * s) / 2;
        for (int i = 0; i < 5; i++) {
            boolean f = cursor == 272 + i;
            p.rect(bx + i * (bw + 8 * s), y, bw, 40 * s, f ? ACCENT : i == 0 && paintPen ? 0xFFB03030 : PANEL);
            p.text(i == 0 && paintPen ? "Riscando" : PAINT_BTN[i], bx + i * (bw + 8 * s) + bw / 2, y + 27 * s, 20 * s, f ? 0xFF1A1A1A : TEXT, 1);
            hit(bx + i * (bw + 8 * s), y, bw, 40 * s, H_PAINT, 272 + i);
        }
        p.text(touchMode ? "Arraste o dedo para pintar" : gamepadMode ? "X: pintar   R2: riscar   L1/R1: cor   Triângulo: encher   Bola: pronto" : "OK: pintar   ▼: cores e botões   Voltar: pronto",
                W / 2, y + 62 * s, 18 * s, DIM, 1);
    }

    private void drawRemap(Painter p, float s) {
        p.rect(0, 0, p.width(), p.height(), 0xF0101828);
        float cx = p.width() / 2f;
        p.text("Configurar controle", cx, 120 * s, 40 * s, ACCENT, 1);
        p.text("Passo " + (remapStep + 1) + " de " + REMAP_ACTIONS.length, cx, 190 * s, 24 * s, DIM, 1);
        p.text("Aperte no controle o botão para:", cx, 290 * s, 28 * s, TEXT, 1);
        String nm = REMAP_NAMES[remapStep];
        float w = p.textWidth(nm, 34 * s) + 60 * s;
        p.rect(cx - w / 2, 320 * s, w, 70 * s, ACCENT);
        p.text(nm, cx, 368 * s, 34 * s, 0xFF1A1A1A, 1);
        p.text("Os analógicos e o direcional já funcionam sozinhos.", cx, 470 * s, 22 * s, DIM, 1);
        p.text(touchMode ? "Toque na tela para cancelar" : "Controle remoto da TV:  Voltar = cancelar   OK = restaurar o padrão", cx, 640 * s, 20 * s, DIM, 1);
    }
}
