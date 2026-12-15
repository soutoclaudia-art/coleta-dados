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
            G_A = 20, G_B = 21, G_X = 22, G_Y = 23, G_L1 = 24, G_R1 = 25, G_L2 = 26, G_R2 = 27, G_START = 28, G_SELECT = 29;

    public static final int MAIN = 0, WORLD = 1, CONFIRM = 2, LOADING = 3, PLAY = 4, QUICK = 5, PAUSE = 6,
            INV = 7, DEAD = 8, HELP = 9, REMAP = 10, CONTAINER = 11;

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
    }

    private final Platform plat;
    public final Renderer renderer;
    public Game game;
    public final Controls ctl = new Controls();
    public int state = MAIN;
    private int helpReturn = MAIN;
    private int cursor;
    private int worldMode;
    private int helpPage;

    public boolean gamepadMode;
    public boolean aim;
    private boolean rUp, rDown, rLeft, rRight, rBreak, playHeld, okPending;
    private float okDownTime;
    private boolean gA, gB, gR2, dUp, dDown;
    private float lx, ly, rx, ry, lt, rt;
    private boolean ltWas;
    private int navX, navY;

    private int invTab;
    private boolean invOnTabs;
    private int invCursor, heldSlot = -1, craftCursor, paletteCursor, quickCursor;
    private int ctSection, ctCursor;
    private float time;
    private String toast = "";
    private float toastTime;

    private static final int[] DIST = {3, 4, 5, 6};
    private static final String[] DIST_NAME = {"Curta", "Média", "Longa", "Muito longa"};
    private int distIdx = 1;

    private static int[] palette;

    public Ui(Platform plat, Renderer renderer) {
        this.plat = plat;
        this.renderer = renderer;
        defaultPad();
        loadSettings();
        renderer.radius = DIST[distIdx];
        if (palette == null) {
            int n = 0;
            int[] tmp = new int[Items.LAST + 1];
            for (int i = 1; i < Blocks.COUNT; i++)
                if (Items.placeable(i) && i != Blocks.CHECKPOINT && i != Blocks.GOAL) tmp[n++] = i;
            for (int i = Items.STICK; i <= Items.LAST; i++) if (Items.valid(i)) tmp[n++] = i;
            palette = new int[n];
            System.arraycopy(tmp, 0, palette, 0, n);
        }
    }

    public void setDistance(int idx) {
        distIdx = Math.max(0, Math.min(DIST.length - 1, idx));
        renderer.radius = DIST[distIdx];
    }

    private boolean musicOn = true, soundsOn = true;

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
        padMap.put(AK_BACK, G_B);
    }

    private File settingsFile() { return new File(plat.dataDir(), "config.txt"); }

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
                else if (k.equals("musica")) musicOn = v.equals("1");
                else if (k.equals("sons")) soundsOn = v.equals("1");
                else if (k.startsWith("pad.")) pad.put(Integer.parseInt(k.substring(4)), Integer.parseInt(v));
            }
            if (!pad.isEmpty()) {
                padMap.clear();
                padMap.putAll(pad);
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
            w.write("musica=" + (musicOn ? 1 : 0) + "\n");
            w.write("sons=" + (soundsOn ? 1 : 0) + "\n");
            for (Map.Entry<Integer, Integer> e : padMap.entrySet()) w.write("pad." + e.getKey() + "=" + e.getValue() + "\n");
        } catch (IOException e) {
            // sem salvar: segue com a configuracao em memoria
        } finally {
            if (w != null) try { w.close(); } catch (IOException ignored) { }
        }
    }

    /** Botao de gamepad com o codigo bruto do Android (traduzido pelo mapa configuravel). */
    public void onPadButton(int androidKey, boolean down) {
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
        if (g != null) onKey(g, down, true);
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

    // ================================================================ entrada
    public void onKey(int code, boolean down, boolean fromGamepad) {
        if (down) gamepadMode = fromGamepad;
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
            default: return;
        }
        menuKey(nav);
    }

    public void onAxes(float lx, float ly, float rx, float ry, float lt, float rt) {
        this.lx = lx;
        this.ly = ly;
        this.rx = rx;
        this.ry = ry;
        this.lt = lt;
        this.rt = rt;
        if (Math.abs(lx) > 0.3f || Math.abs(ly) > 0.3f || Math.abs(rx) > 0.3f || Math.abs(ry) > 0.3f
                || lt > 0.3f || rt > 0.3f) gamepadMode = true;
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
        gA = gB = gR2 = dUp = dDown = false;
        ctl.reset();
    }

    private void go(int s) {
        if (state == PLAY && s != PLAY) releaseAll();
        state = s;
        cursor = 0;
    }

    private void playKey(int code, boolean down, boolean gp) {
        if (game == null) return;
        if (gp) {
            switch (code) {
                case G_A: gA = down; break;
                case G_B: gB = down; break;
                case K_UP: dUp = down; break;
                case K_DOWN: dDown = down; break;
                case G_R2: gR2 = down; break;
                case G_L2: if (down) ctl.secondaryPresses++; break;
                case G_Y: if (down) ctl.toggleFly = true; break;
                case K_LEFT: case G_L1: if (down) game.selectSlot(game.selected - 1); break;
                case K_RIGHT: case G_R1: if (down) game.selectSlot(game.selected + 1); break;
                case G_X: case G_SELECT: case K_MENU: if (down && !game.parkour) openInv(); break;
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
        if (gamepadMode) {
            ctl.moveF = -dz(ly);
            ctl.moveS = dz(lx);
            float ax = dz(rx), ay = dz(-ry);
            ctl.lookX = ax * Math.abs(ax);
            ctl.lookY = ay * Math.abs(ay);
            ctl.jump = gA || dUp;
            ctl.down = gB || dDown;
            ctl.primary = gR2 || rt > 0.5f;
            boolean l = lt > 0.5f;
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
            ctl.jump = playHeld;
            ctl.down = false;
            ctl.flyAlongLook = true;
        }
    }

    // ================================================================ menus
    private void openInv() {
        go(INV);
        invTab = 0;
        invOnTabs = false;
        invCursor = game.selected;
        heldSlot = -1;
    }

    private String[] items() {
        switch (state) {
            case MAIN: return new String[]{"Modo Criativo", "Modo Sobrevivência", "Modo Parkour", "Configurar controle", "Como jogar", "Sair"};
            case WORLD:
                if (Game.exists(worldDir(worldMode)))
                    return new String[]{worldMode == Game.PARKOUR ? "Continuar percurso" : "Continuar mundo",
                            worldMode == Game.PARKOUR ? "Recomeçar do zero" : "Novo mundo", "Voltar"};
                return new String[]{worldMode == Game.PARKOUR ? "Começar percurso" : "Criar mundo", "Voltar"};
            case CONFIRM: return new String[]{"Sim, apagar e criar outro", "Não"};
            case PAUSE: return new String[]{"Continuar", game != null && game.parkour ? "Recomeçar percurso" : "Mochila",
                    "Distância de visão: " + DIST_NAME[distIdx],
                    "Música: " + (musicOn ? "ligada" : "desligada"), "Sons: " + (soundsOn ? "ligados" : "desligados"),
                    "Configurar controle", "Como jogar", "Salvar e sair"};
            case DEAD: return new String[]{"Renascer"};
        }
        return new String[0];
    }

    private File worldDir(int mode) {
        return new File(plat.dataDir(), mode == Game.CREATIVE ? "criativo" : (mode == Game.SURVIVAL ? "sobrevivencia" : "parkour"));
    }

    public void startGame(boolean creative, boolean fresh) { startGame(creative ? Game.CREATIVE : Game.SURVIVAL, fresh); }

    public void startGame(int mode, boolean fresh) {
        game = new Game(worldDir(mode), mode, fresh);
        toastTime = 0;
        aim = false;
        releaseAll();
        state = LOADING;
    }

    private void menuKey(int nav) {
        if (nav != 0 && state != LOADING) click();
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
                if (helpPage == 0) helpPage = 1;
                else state = helpReturn;
            } else if (nav == K_LEFT || nav == K_REW) helpPage = 0;
            return;
        }
        if (state == CONTAINER) {
            containerKey(nav);
            return;
        }
        if (state == LOADING) return;
        String[] it = items();
        if (nav == K_UP) cursor = (cursor + it.length - 1) % it.length;
        else if (nav == K_DOWN) cursor = (cursor + 1) % it.length;
        else if (nav == K_BACK) back();
        else if (nav == K_OK) select(it[cursor]);
        else if (state == PAUSE && cursor == 2 && (nav == K_LEFT || nav == K_RIGHT)) {
            setDistance((distIdx + (nav == K_RIGHT ? 1 : DIST.length - 1)) % DIST.length);
            saveSettings();
        }
    }

    private void back() {
        switch (state) {
            case WORLD: go(MAIN); cursor = worldMode; break;
            case CONFIRM: go(WORLD); break;
            case PAUSE: go(PLAY); break;
            default: break;
        }
    }

    private void select(String s) {
        if (s.equals("Modo Criativo") || s.equals("Modo Sobrevivência") || s.equals("Modo Parkour")) {
            worldMode = s.equals("Modo Criativo") ? Game.CREATIVE : (s.equals("Modo Sobrevivência") ? Game.SURVIVAL : Game.PARKOUR);
            go(WORLD);
        } else if (s.equals("Como jogar")) {
            helpReturn = state;
            helpPage = 0;
            state = HELP;
        } else if (s.equals("Sair")) {
            plat.exit();
        } else if (s.equals("Continuar mundo") || s.equals("Continuar percurso")) {
            startGame(worldMode, false);
        } else if (s.equals("Novo mundo")) {
            go(CONFIRM);
            cursor = 1;
        } else if (s.equals("Criar mundo") || s.equals("Começar percurso") || s.equals("Recomeçar do zero") || s.startsWith("Sim, apagar")) {
            startGame(worldMode, true);
        } else if (s.equals("Recomeçar percurso")) {
            game.restartParkour();
            go(PLAY);
        } else if (s.equals("Não")) {
            go(WORLD);
        } else if (s.equals("Voltar")) {
            back();
        } else if (s.equals("Continuar")) {
            go(PLAY);
        } else if (s.equals("Mochila")) {
            openInv();
        } else if (s.startsWith("Distância")) {
            setDistance((distIdx + 1) % DIST.length);
            saveSettings();
        } else if (s.startsWith("Música")) {
            musicOn = !musicOn;
            saveSettings();
        } else if (s.startsWith("Sons")) {
            soundsOn = !soundsOn;
            saveSettings();
        } else if (s.equals("Configurar controle")) {
            startRemap();
        } else if (s.equals("Salvar e sair")) {
            game.save();
            game = null;
            go(MAIN);
        } else if (s.equals("Renascer")) {
            game.respawn();
            go(PLAY);
        }
    }

    private String[] quickOptions() {
        if (game.parkour) return new String[]{"Pular", "Recomeçar", "Pausa"};
        return game.creative ? new String[]{"Mochila", "Pular", game.flying ? "Parar de voar" : "Voar", "Pausa"}
                : new String[]{"Mochila", "Pular", "Pausa"};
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
            } else if (l.equals("Recomeçar")) {
                game.restartParkour();
                go(PLAY);
            } else if (l.equals("Pausa")) go(PAUSE);
        }
    }

    /** Receitas visiveis: sem bancada so as basicas. */
    private Recipes.Recipe[] recipes() {
        java.util.ArrayList<Recipes.Recipe> l = new java.util.ArrayList<Recipes.Recipe>();
        for (int i = 0; i < Recipes.ALL.length; i++)
            if (!Recipes.ALL[i].needsTable || game.nearTable) l.add(Recipes.ALL[i]);
        return l.toArray(new Recipes.Recipe[0]);
    }

    private boolean armorFits(int item, int slot) {
        if (slot < Inventory.ARMOR0) return true;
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
        if (nav == K_REW || nav == K_FF) {
            invTab = 1 - invTab;
            invOnTabs = true;
            return;
        }
        if (invOnTabs) {
            if (nav == K_LEFT || nav == K_RIGHT || nav == K_OK) invTab = 1 - invTab;
            else if (nav == K_DOWN) invOnTabs = false;
            return;
        }
        if (invTab == 0) {
            // linhas 0..3 = 36 espacos; linha 4 = armadura (4 colunas)
            boolean armorRow = invCursor >= Inventory.ARMOR0;
            int col = armorRow ? invCursor - Inventory.ARMOR0 : invCursor % 9, row = armorRow ? 4 : invCursor / 9;
            int cols = row == 4 ? 4 : 9;
            if (nav == K_LEFT) col = (col + cols - 1) % cols;
            else if (nav == K_RIGHT) col = (col + 1) % cols;
            else if (nav == K_DOWN) {
                if (row < 3) row++;
                else if (row == 3 && !game.creative) {
                    row = 4;
                    col = Math.min(col, 3);
                }
            } else if (nav == K_UP) {
                if (row == 0) {
                    invOnTabs = true;
                    return;
                }
                row--;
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
            invCursor = row == 4 ? Inventory.ARMOR0 + Math.min(col, 3) : row * 9 + col;
        } else if (!game.creative) {
            Recipes.Recipe[] rs = recipes();
            int n = rs.length;
            if (craftCursor >= n) craftCursor = n - 1;
            if (nav == K_UP) {
                if (craftCursor == 0) invOnTabs = true;
                else craftCursor--;
            } else if (nav == K_DOWN) craftCursor = Math.min(n - 1, craftCursor + 1);
            else if (nav == K_LEFT) craftCursor = Math.max(0, craftCursor - 6);
            else if (nav == K_RIGHT) craftCursor = Math.min(n - 1, craftCursor + 6);
            else if (nav == K_OK) {
                Recipes.Recipe r = rs[craftCursor];
                if (!r.can(inv)) showToast("Faltam materiais");
                else if (Recipes.craft(r, inv)) {
                    showToast("Criado: " + r.outCount + " " + Items.name(r.out));
                    if (audio != null) audio.play(Audio.CRAFT);
                }
                else showToast("Mochila cheia!");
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
            if (ct.type == Blocks.FURNACE) {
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
        int topCols = ct.type == Blocks.CHEST ? 9 : 3, topRows = ct.type == Blocks.CHEST ? 3 : 1;
        int cols = ctSection == 0 ? topCols : 9;
        int rows = ctSection == 0 ? topRows : 4;
        int col = ctCursor % cols, row = ctCursor / cols;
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
                ctCursor = ct.type == Blocks.CHEST ? col : col * 3;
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
    public void tick(float dt) {
        time += dt;
        if (toastTime > 0) toastTime -= dt;
        if (state == LOADING && renderer.progress >= 1f) {
            state = PLAY;
            cursor = 0;
        }
        if (state == PLAY && game != null) {
            buildControls();
            game.update(dt, ctl);
            if (game.dead) go(DEAD);
            else if (game.openUi == Game.UI_TABLE) {
                releaseAll();
                openInv();
                invTab = 1;
                craftCursor = 0;
            } else if (game.openUi == Game.UI_CHEST || game.openUi == Game.UI_FURNACE) {
                releaseAll();
                openContainer();
            }
        }
        if (state == CONTAINER && game != null) {
            game.background(dt); // a fornalha continua queimando com a tela aberta
            if (game.openContainer == null) go(PLAY);
        }
        if (audio != null) {
            audio.musicOn = musicOn;
            audio.soundsOn = soundsOn;
            audio.inGame = game != null && state != LOADING;
            audio.night = game != null && game.isNight();
            if (game != null) {
                for (int i = 0; i < game.sfxN; i++) audio.play(game.sfx[i]);
            }
        }
        if (game != null) game.sfxN = 0;
    }

    public boolean loading() { return state == LOADING; }

    public void onPause() {
        if (game != null) game.save();
        if (state == PLAY && game != null) go(PAUSE);
    }

    // ================================================================ desenho
    private static final int ACCENT = 0xFFFFC83D, PANEL = 0xD0121A2A, TEXT = 0xFFFFFFFF, DIM = 0xFFB8C0CC;

    public void draw(Painter p) {
        float s = p.height() / 720f;
        if (game != null && state != LOADING) drawHud(p, s);
        switch (state) {
            case MAIN: drawTitle(p, s); drawMenu(p, s, null, items(), p.height() * 0.52f); drawError(p, s); break;
            case WORLD: drawTitle(p, s); drawMenu(p, s, worldMode == Game.CREATIVE ? "Modo Criativo"
                    : (worldMode == Game.SURVIVAL ? "Modo Sobrevivência" : "Modo Parkour"), items(), p.height() * 0.52f); break;
            case CONFIRM: drawTitle(p, s); drawMenu(p, s, "Apagar o mundo salvo?", items(), p.height() * 0.52f); break;
            case LOADING: drawLoading(p, s); break;
            case PAUSE: dim(p); drawMenu(p, s, "Pausa", items(), p.height() * 0.07f); break;
            case DEAD: p.rect(0, 0, p.width(), p.height(), 0x88600000); drawMenu(p, s, "Você morreu!", items(), p.height() * 0.4f); break;
            case HELP: drawHelp(p, s); break;
            case QUICK: drawQuick(p, s); break;
            case INV: dim(p); drawInv(p, s); break;
            case REMAP: drawRemap(p, s); break;
            case CONTAINER: dim(p); drawContainer(p, s); break;
        }
        if (toastTime > 0 && toast.length() > 0 && (state == PLAY || state == INV || state == CONTAINER))
            banner(p, s, toast, state == PLAY ? p.height() * 0.22f : p.height() * 0.95f);
    }

    private void dim(Painter p) { p.rect(0, 0, p.width(), p.height(), 0x99000000); }

    private void banner(Painter p, float s, String t, float y) {
        float w = p.textWidth(t, 26 * s) + 40 * s;
        p.rect((p.width() - w) / 2, y - 34 * s, w, 46 * s, 0xC0000000);
        p.text(t, p.width() / 2f, y, 26 * s, TEXT, 1);
    }

    private void drawTitle(Painter p, float s) {
        float cx = p.width() / 2f;
        int[] tiles = {Tex.GRASS_SIDE, Tex.C_RED, Tex.C_YELLOW, Tex.C_BLUE, Tex.C_GREEN, Tex.PLANKS, Tex.STONE_BRICK, Tex.LAMP};
        float ts = 44 * s, tw = tiles.length * (ts + 8 * s) - 8 * s;
        for (int i = 0; i < tiles.length; i++) p.tile(tiles[i], cx - tw / 2 + i * (ts + 8 * s), 70 * s, ts);
        p.text("TERRA DE BLOCOS", cx + 4 * s, 205 * s, 78 * s, 0xFF000000, 1);
        p.text("TERRA DE BLOCOS", cx, 200 * s, 78 * s, ACCENT, 1);
        p.text("Construa, explore, sobreviva e salte", cx, 248 * s, 26 * s, DIM, 1);
    }

    private void drawError(Painter p, float s) {
        String e = plat.lastError();
        if (e == null || e.length() == 0) return;
        String line = e.length() > 110 ? e.substring(0, 110) + "…" : e;
        p.text("Último erro: " + line, 40 * s, p.height() - 30 * s, 16 * s, 0xFFFF9090, 0);
    }

    private void drawMenu(Painter p, float s, String title, String[] it, float top) {
        float w = 560 * s, ih = 54 * s, gap = 10 * s;
        float x = (p.width() - w) / 2;
        float y = top;
        if (title != null) {
            p.text(title, p.width() / 2f, y + 10 * s, 36 * s, TEXT, 1);
            y += 34 * s;
        }
        float avail = p.height() - y - 70 * s;
        if (it.length * (ih + gap) > avail) {
            float k = avail / (it.length * (ih + gap));
            ih *= k;
            gap *= k;
        }
        for (int i = 0; i < it.length; i++) {
            boolean f = i == cursor;
            p.rect(x, y, w, ih, f ? ACCENT : PANEL);
            if (f) p.rectStroke(x, y, w, ih, 3 * s, 0xFFFFFFFF);
            String label = it[i];
            if (f && state == PAUSE && i == 2) label = "◀  " + label + "  ▶";
            p.text(label, p.width() / 2f, y + ih * 0.5f + 9 * s, Math.min(26 * s, ih * 0.48f), f ? 0xFF1A1A1A : TEXT, 1);
            y += ih + gap;
        }
        p.text(gamepadMode ? "X: escolher    Bola: voltar" : "OK: escolher    Voltar: voltar",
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
        int max = Items.maxDurability(inv.id[i]);
        if (max > 0 && inv.dmg[i] > 0) {
            float f = 1 - inv.dmg[i] / (float) max;
            float bw = size * 0.7f, bx = x + size * 0.15f, by = y + size - 9 * s;
            p.rect(bx, by, bw, 4 * s, 0xFF000000);
            int col = f > 0.5f ? 0xFF50E050 : (f > 0.2f ? 0xFFE0C040 : 0xFFE04040);
            p.rect(bx, by, bw * f, 4 * s, col);
        }
    }

    private void slot(Painter p, float s, float x, float y, float size, int id, int count, boolean sel, boolean held) {
        p.rect(x, y, size, size, held ? 0xCC3A5A20 : 0xAA101010);
        p.rectStroke(x, y, size, size, (sel ? 4 : 2) * s, sel ? ACCENT : 0xFF8A8F99);
        if (id != 0) {
            float in = size * 0.16f;
            p.tile(Items.icon(id), x + in, y + in, size - 2 * in);
            if (count > 1 && (game == null || !game.creative)) {
                p.text(String.valueOf(count), x + size - 5 * s, y + size - 6 * s, 18 * s, 0xFF000000, 2);
                p.text(String.valueOf(count), x + size - 6 * s, y + size - 7 * s, 18 * s, TEXT, 2);
            }
        }
    }

    private void drawHud(Painter p, float s) {
        Game g = game;
        int W = p.width(), H = p.height();
        if (g.headInWater()) p.rect(0, 0, W, H, 0x55204A90);
        if (g.hurtFlash > 0) p.rect(0, 0, W, H, ((int) (g.hurtFlash / 0.35f * 110) << 24) | 0xC00000);
        if (state != PLAY) {
            // so a barra rapida aparece atras dos menus
        }

        // mira
        float cx = W / 2f, cy = H / 2f;
        int cc = (!gamepadMode && aim) ? ACCENT : TEXT;
        p.rect(cx - 12 * s, cy - 2 * s, 24 * s, 4 * s, 0xAA000000);
        p.rect(cx - 2 * s, cy - 12 * s, 4 * s, 24 * s, 0xAA000000);
        p.rect(cx - 11 * s, cy - 1 * s, 22 * s, 2 * s, cc);
        p.rect(cx - 1 * s, cy - 11 * s, 2 * s, 22 * s, cc);
        if (!gamepadMode && aim && state == PLAY) p.rectStroke(cx - 22 * s, cy - 22 * s, 44 * s, 44 * s, 2 * s, ACCENT);

        if (g.breakProgress > 0) {
            float bw = 90 * s;
            p.rect(cx - bw / 2, cy + 28 * s, bw, 8 * s, 0xAA000000);
            p.rect(cx - bw / 2, cy + 28 * s, bw * g.breakProgress, 8 * s, ACCENT);
        }

        // barra rapida
        float ss = 56 * s, gap = 6 * s, tw = 9 * ss + 8 * gap;
        float hx = (W - tw) / 2, hy = H - 36 * s - ss;
        if (!g.parkour)
            for (int i = 0; i < 9; i++)
                slot(p, s, hx + i * (ss + gap), hy, ss, g.inv, i, i == g.selected, false);

        float iy = hy - 30 * s;
        if (g.mode == Game.SURVIVAL) {
            float is = 22 * s;
            for (int i = 0; i < 10; i++) {
                float hp = g.p.health - i * 2;
                p.tile(hp >= 2 ? Tex.HEART_FULL : (hp >= 1 ? Tex.HEART_HALF : Tex.HEART_EMPTY), hx + i * (is + 2 * s), iy, is);
                float fd = g.food - i * 2;
                p.tile(fd >= 2 ? Tex.FOOD_FULL : (fd >= 1 ? Tex.FOOD_HALF : Tex.FOOD_EMPTY), hx + tw - (i + 1) * (is + 2 * s), iy, is);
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
        String info = g.parkour ? "Parkour  •  Checkpoint " + g.cpIndex + "/" + (g.cpTotal - 1)
                : (g.creative ? "Criativo" : "Sobrevivência") + "  •  " + (g.isNight() ? "Noite" : "Dia")
                + (g.flying ? "  •  Voando" : "");
        p.rect(30 * s, 24 * s, p.textWidth(info, 20 * s) + 24 * s, 34 * s, 0x88000000);
        p.text(info, 42 * s, 48 * s, 20 * s, TEXT, 0);

        if (g.parkour) {
            String t = Game.formatTime(g.runTime);
            float tw2 = p.textWidth(t, 40 * s) + 40 * s;
            p.rect((W - tw2) / 2, 18 * s, tw2, 58 * s, g.finished ? 0xC0207030 : 0x88000000);
            p.text(t, W / 2f, 62 * s, 40 * s, g.finished ? 0xFFFFF080 : TEXT, 1);
            if (g.bestTime > 0) p.text("Recorde " + Game.formatTime(g.bestTime), W / 2f, 100 * s, 20 * s, ACCENT, 1);
        }
        if (g.sleepFade > 0) p.rect(0, 0, W, H, ((int) (Math.min(1, g.sleepFade) * 235) << 24) | 0x000008);
        if (state == PLAY && !gamepadMode) {
            String hint = g.parkour ? "▲▼ andar   ◀▶ virar   OK: pular   Voltar: menu"
                    : aim ? "Setas: mirar   OK: usar/colocar (segure: quebrar)   Voltar: andar"
                    : "▲▼ andar   ◀▶ virar   OK: mirar   Voltar: menu";
            float hw = p.textWidth(hint, 18 * s) + 24 * s;
            p.rect(W - 30 * s - hw, 24 * s, hw, 34 * s, 0x88000000);
            p.text(hint, W - 42 * s, 47 * s, 18 * s, DIM, 2);
        }

        if (g.messageTime > 0 && g.message.length() > 0 && state == PLAY) banner(p, s, g.message, H * 0.32f);
    }

    private void drawQuick(Painter p, float s) {
        int W = p.width(), H = p.height();
        float pw = 820 * s, ph = 250 * s, px = (W - pw) / 2, py = H * 0.30f;
        p.rect(px, py, pw, ph, PANEL);
        p.text("Menu rápido", W / 2f, py + 42 * s, 30 * s, TEXT, 1);
        float ss = 70 * s, gap = 10 * s, tw = 9 * ss + 8 * gap, sx = (W - tw) / 2, sy = py + 62 * s;
        for (int i = 0; i < 9; i++)
            slot(p, s, sx + i * (ss + gap), sy, ss, game.inv, i, i == quickCursor, i == game.selected);
        int n = quickCount() - 9;
        float bw = 170 * s, bh = 44 * s, bg = 14 * s, bt = n * bw + (n - 1) * bg, bx = (W - bt) / 2, by = sy + ss + 22 * s;
        for (int i = 0; i < n; i++) {
            boolean f = quickCursor == 9 + i;
            p.rect(bx + i * (bw + bg), by, bw, bh, f ? ACCENT : 0xFF2A3344);
            p.text(quickLabel(9 + i), bx + i * (bw + bg) + bw / 2, by + bh * 0.68f, 22 * s, f ? 0xFF1A1A1A : TEXT, 1);
        }
        String label = quickCursor < 9 ? "Segurar: " + quickLabel(quickCursor) : "";
        p.text(label, W / 2f, py + ph - 14 * s, 22 * s, TEXT, 1);
        String qh = "◀▶ escolher   ▲▼ trocar linha   OK: confirmar   Voltar: fechar";
        float qw = p.textWidth(qh, 18 * s) + 30 * s;
        p.rect((W - qw) / 2, py + ph + 44 * s, qw, 32 * s, 0xC0000000);
        p.text(qh, W / 2f, py + ph + 66 * s, 18 * s, DIM, 1);
    }

    private void drawInv(Painter p, float s) {
        int W = p.width(), H = p.height();
        float pw = 940 * s, ph = 640 * s, px = (W - pw) / 2, py = (H - ph) / 2 - 10 * s;
        p.rect(px, py, pw, ph, PANEL);
        String[] tabs = {"Mochila", game.creative ? "Itens" : (game.nearTable ? "Criar (bancada)" : "Criar")};
        for (int i = 0; i < 2; i++) {
            float tx = px + 20 * s + i * 250 * s, ty = py + 16 * s;
            boolean act = invTab == i;
            p.rect(tx, ty, 240 * s, 46 * s, act ? ACCENT : 0xFF2A3344);
            if (act && invOnTabs) p.rectStroke(tx, ty, 240 * s, 46 * s, 3 * s, 0xFFFFFFFF);
            p.text(tabs[i], tx + 120 * s, ty + 31 * s, 24 * s, act ? 0xFF1A1A1A : TEXT, 1);
        }
        p.text("L1/R1 ou ◀◀ ▶▶: trocar aba", px + pw - 24 * s, py + 46 * s, 17 * s, DIM, 2);
        Inventory inv = game.inv;
        float top = py + 84 * s;
        if (invTab == 0) {
            float ss = 70 * s, gap = 10 * s, tw = 9 * ss + 8 * gap, sx = (W - tw) / 2;
            p.text("Barra rápida", sx, top + 16 * s, 20 * s, DIM, 0);
            for (int r = 0; r < 4; r++) {
                float y = top + 24 * s + r * (ss + gap) + (r > 0 ? 28 * s : 0);
                if (r == 1) p.text("Mochila", sx, y - 10 * s, 20 * s, DIM, 0);
                for (int c = 0; c < 9; c++) {
                    int i = r * 9 + c;
                    slot(p, s, sx + c * (ss + gap), y, ss, inv, i, !invOnTabs && i == invCursor, i == heldSlot);
                }
            }
            if (!game.creative) {
                float y = top + 24 * s + 4 * (ss + gap) + 28 * s + 18 * s;
                p.text("Armadura (" + game.armor() + ")", sx, y - 8 * s, 20 * s, DIM, 0);
                String[] pc = {"Cabeça", "Peito", "Pernas", "Pés"};
                for (int c = 0; c < 4; c++) {
                    int i = Inventory.ARMOR0 + c;
                    float x = sx + 100 * s + c * (ss + gap + 92 * s);
                    p.text(pc[c], x - 6 * s, y + ss * 0.6f, 17 * s, DIM, 2);
                    slot(p, s, x, y, ss, inv, i, !invOnTabs && i == invCursor, i == heldSlot);
                }
            }
            int id = inv.id[invCursor];
            String nm = id == 0 ? "(vazio)" : Items.name(id);
            int max = Items.maxDurability(id);
            if (max > 0) nm += "  (" + (max - inv.dmg[invCursor]) + "/" + max + ")";
            p.text(nm, W / 2f, py + ph - 46 * s, 24 * s, TEXT, 1);
            p.text(heldSlot >= 0 ? "Escolha onde colocar e aperte OK" : "OK: mover item   Armaduras vão na linha de baixo (ou use L2 com ela na mão)",
                    W / 2f, py + ph - 16 * s, 18 * s, DIM, 1);
        } else if (!game.creative) {
            Recipes.Recipe[] rs = recipes();
            int n = rs.length, vis = 8;
            if (craftCursor >= n) craftCursor = n - 1;
            int first = Math.max(0, Math.min(craftCursor - 3, n - vis));
            float rh = 56 * s;
            for (int k = 0; k < vis && first + k < n; k++) {
                int i = first + k;
                Recipes.Recipe r = rs[i];
                boolean f = !invOnTabs && i == craftCursor, ok = r.can(inv);
                float y = top + k * (rh + 6 * s);
                p.rect(px + 20 * s, y, pw - 40 * s, rh, f ? 0xFF3A4A66 : 0x55000000);
                if (f) p.rectStroke(px + 20 * s, y, pw - 40 * s, rh, 3 * s, ACCENT);
                p.tile(Items.icon(r.out), px + 32 * s, y + 6 * s, 44 * s);
                p.text(r.outCount + " " + Items.name(r.out), px + 92 * s, y + 24 * s, 22 * s, ok ? TEXT : DIM, 0);
                p.text(r.ingredients(), px + 92 * s, y + 47 * s, 17 * s, ok ? 0xFF8CE08C : 0xFFE08C8C, 0);
            }
            p.text((craftCursor + 1) + " / " + n, px + pw - 30 * s, py + ph - 46 * s, 18 * s, DIM, 2);
            p.text(game.nearTable ? "OK: criar   ◀▶: pular página   Verde = você tem os materiais"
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
            }
            p.text(Items.name(palette[paletteCursor]), W / 2f, py + ph - 46 * s, 24 * s, TEXT, 1);
            p.text("OK: colocar na mão (espaço " + (game.selected + 1) + " da barra)", W / 2f, py + ph - 16 * s, 18 * s, DIM, 1);
        }
    }

    private void drawContainer(Painter p, float s) {
        Container ct = game.openContainer;
        if (ct == null) return;
        int W = p.width(), H = p.height();
        float pw = 940 * s, ph = 650 * s, px = (W - pw) / 2, py = (H - ph) / 2 - 10 * s;
        p.rect(px, py, pw, ph, PANEL);
        float ss = (ct.type == Blocks.CHEST ? 56 : 64) * s, gap = 8 * s, tw = 9 * ss + 8 * gap, sx = (W - tw) / 2;
        float y = py + 56 * s;
        if (ct.type == Blocks.CHEST) {
            p.text("Baú", W / 2f, py + 40 * s, 30 * s, TEXT, 1);
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 9; c++) {
                    int i = r * 9 + c;
                    slot(p, s, sx + c * (ss + gap), y + r * (ss + gap), ss, ct.inv, i, ctSection == 0 && ctCursor == i, false);
                }
            y += 3 * (ss + gap) + 22 * s;
        } else {
            p.text("Fornalha", W / 2f, py + 40 * s, 30 * s, TEXT, 1);
            String[] lb = {"Para assar", "Combustível", "Pronto"};
            float bx = W / 2f - 280 * s;
            float[] xs = {bx, bx + 200 * s, bx + 440 * s};
            for (int i = 0; i < 3; i++) {
                slot(p, s, xs[i], y + 22 * s, ss + 16 * s, ct.inv, i, ctSection == 0 && ctCursor == i, false);
                p.text(lb[i], xs[i] + (ss + 16 * s) / 2, y + 14 * s, 18 * s, DIM, 1);
            }
            // fogo e progresso
            float fx = xs[1] + ss + 40 * s, fy = y + 40 * s;
            float fire = ct.burnMax > 0 ? ct.burn / ct.burnMax : 0;
            p.rect(fx, fy, 140 * s, 14 * s, 0xFF2A2A2A);
            p.rect(fx, fy, 140 * s * ct.cook, 14 * s, 0xFFF0F0F0);
            p.rect(fx, fy + 26 * s, 140 * s, 10 * s, 0xFF2A2A2A);
            p.rect(fx, fy + 26 * s, 140 * s * fire, 10 * s, 0xFFFF8020);
            p.text(ct.burn > 0 ? "Acesa" : "Apagada", fx + 70 * s, fy + 62 * s, 17 * s, ct.burn > 0 ? ACCENT : DIM, 1);
            y += ss + 70 * s;
        }
        p.text("Sua mochila", sx, y + 4 * s, 20 * s, DIM, 0);
        y += 14 * s;
        for (int r = 0; r < 4; r++)
            for (int c = 0; c < 9; c++) {
                int i = r * 9 + c;
                float yy = y + r * (ss + gap) + (r > 0 ? 8 * s : 0);
                slot(p, s, sx + c * (ss + gap), yy, ss, game.inv, i, ctSection == 1 && ctCursor == i, false);
            }
        Inventory si = ctSection == 0 ? ct.inv : game.inv;
        int id = ctCursor < si.size() ? si.id[ctCursor] : 0;
        p.text(id == 0 ? "(vazio)" : Items.name(id), W / 2f, py + ph - 42 * s, 22 * s, TEXT, 1);
        p.text(ct.type == Blocks.FURNACE ? "OK: mover (minério/areia/carne vão para assar, carvão/madeira para o fogo)   Voltar: fechar"
                : "OK: mover a pilha para o outro lado   Voltar: fechar", W / 2f, py + ph - 14 * s, 17 * s, DIM, 1);
    }

    private void drawHelp(Painter p, float s) {
        p.rect(0, 0, p.width(), p.height(), 0xF0101828);
        float x1 = 70 * s, x2 = p.width() / 2f + 20 * s, y = 70 * s;
        p.text("Como jogar  (" + (helpPage + 1) + "/2)", p.width() / 2f, y, 40 * s, ACCENT, 1);
        String[] left, right;
        if (helpPage == 0) {
            left = new String[]{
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
                    "Parkour: OK pula.",
                    "Fire TV: ◀◀ ▶▶ trocam o item, ≡ abre a mochila.",
            };
            right = new String[]{
                    "CONTROLE ESTILO PLAYSTATION",
                    "  Analógico esquerdo  andar",
                    "  Analógico direito  olhar",
                    "  X  pular  (voando: subir)",
                    "  Bola  voando: descer / descer escada",
                    "  R2  quebrar / atacar (segure)",
                    "  L2  usar: colocar, comer, abrir baú,",
                    "      porta, cama, atirar com o arco",
                    "  L1 / R1  trocar item",
                    "  Quadrado  mochila e criação",
                    "  Triângulo  voar (Criativo)",
                    "  Options  pausa",
                    "  Botões trocados? Menu > Configurar controle",
            };
        } else {
            left = new String[]{
                    "SOBREVIVÊNCIA",
                    "  Madeira > tábuas > bancada de trabalho.",
                    "  Perto da bancada: ferramentas, fornalha,",
                    "  baú, cama, porta, escadas, arco e armaduras.",
                    "  Fornalha: minério vira barra, carne assa,",
                    "  areia vira vidro. Combustível: carvão/madeira.",
                    "  Picareta de ferro quebra ouro e diamante",
                    "  (fundo das cavernas).",
                    "  Ferramentas gastam: veja a barrinha no item.",
                    "  Tochas (carvão + graveto) iluminam cavernas",
                    "  e impedem que Sombras apareçam.",
                    "  Cama: dorme a noite e marca onde renascer.",
            };
            right = new String[]{
                    "MAIS COISAS",
                    "  Enxada em terra/grama faz terra arada.",
                    "  Sementes (do capim) viram trigo; 3 trigos = pão.",
                    "  Capivaras dão carne e couro.",
                    "  Cascalho às vezes dá pederneira (flechas).",
                    "  Areia e cascalho caem se ficarem sem apoio.",
                    "  Itens quebrados caem no chão: chegue perto.",
                    "",
                    "PARKOUR",
                    "  Pule de bloco em bloco até a chegada.",
                    "  Blocos verdes brilhantes são checkpoints:",
                    "  se cair, você volta ao último.",
                    "  O cronômetro guarda o seu recorde.",
            };
        }
        y += 60 * s;
        for (int i = 0; i < left.length; i++) {
            boolean head = left[i].length() > 0 && Character.isUpperCase(left[i].charAt(0)) && left[i].equals(left[i].toUpperCase());
            p.text(left[i], x1, y + i * 29 * s, (head ? 24 : 20) * s, head ? ACCENT : TEXT, 0);
        }
        for (int i = 0; i < right.length; i++) {
            boolean head = right[i].length() > 0 && right[i].equals(right[i].toUpperCase()) && !right[i].startsWith(" ");
            p.text(right[i], x2, y + i * 29 * s, (head ? 24 : 20) * s, head ? ACCENT : TEXT, 0);
        }
        p.text(helpPage == 0 ? "OK / ▶: próxima página    Voltar: fechar" : "◀: página anterior    OK / Voltar: fechar",
                p.width() / 2f, p.height() - 30 * s, 20 * s, DIM, 1);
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
        p.text("Controle remoto da TV:  Voltar = cancelar   OK = restaurar o padrão", cx, 640 * s, 20 * s, DIM, 1);
    }
}
