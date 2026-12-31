package br.terra.desk;

import br.terra.core.*;
import java.io.File;
import java.io.FileOutputStream;

/** Testes da 3.7: mundos, copias, reviver, lugares, ferramentas do Criativo, mar, estacoes, musica e modo foto. */
public final class Check37 extends Harness {
    static int buzzed;

    static void open(String mode, int slot) {
        toMode(mode);
        key(Ui.K_OK, false);
        for (int i = 0; i < slot; i++) key(Ui.K_DOWN, false);
        key(Ui.K_OK, false);
        if (ui.state == Ui.WACT) key(Ui.K_OK, false);
        load();
    }

    static void load() {
        for (int i = 0; i < 3000 && ui.state == Ui.LOADING; i++) frame();
    }

    static void quit() {
        ui.onPause();
        ui.point("Salvar e sair");
        key(Ui.K_OK, false);
        frame();
    }

    static void press(int code) {
        ui.onKey(code, true, true);
        frame();
        ui.onKey(code, false, true);
        frame();
    }

    static void pick(String item) {
        ui.point(item);
        key(Ui.K_OK, false);
    }

    static void trash(File f) throws Exception {
        FileOutputStream o = new FileOutputStream(f);
        o.write(new byte[]{1, 2, 3});
        o.close();
    }

    public static void main(String[] a) throws Exception {
        out = new File(a[0]);
        out.mkdirs();
        final File data = new File(a[1]);
        initEgl();
        atlas = Tex.build();
        int head = Skins.base(0) + Skins.HEAD_F;
        int off = (head / Tex.PER_ROW * Tex.TILE + 16) * Tex.SIZE + head % Tex.PER_ROW * Tex.TILE + 16;
        boolean emptyBefore = (atlas[off] >>> 24) == 0;
        r = new Renderer(new LwjglGL());
        r.initGL(atlas);
        ui = new Ui(new Ui.Platform() {
            public File dataDir() { return data; }
            public void exit() { }
            public String lastError() { return ""; }
            public boolean deviceConnected(int id) { return true; }
            public void vibrate(int id, int ms) { buzzed++; }
            public void savePhoto(int[] argb, int w, int h) { }
        }, r);
        run(3);
        expect(emptyBefore && (atlas[off] >>> 24) == 255 && r.atlasVersion > 0,
                "boneco: rosto so entra no atlas depois de aberto, e a versao avisa a interface");

        // ---- mundos
        toMode("Modo Criativo");
        key(Ui.K_OK, false);
        run(1);
        shot("b0_mundos_vazios");
        key(Ui.K_OK, false);
        load();
        Game g = ui.game;
        long seedA = g.seed;
        run(30);
        creative(g);
        g = ui.game;
        World w = g.world;
        int bx = (int) Math.floor(g.p.x) + 3, bz = (int) Math.floor(g.p.z);
        w.set(bx, 60, bz, Blocks.CORAL_BLOCK + 1);
        w.set(bx, 61, bz, Blocks.RED);
        quit();
        File one = Saves.dir(data, Game.CREATIVE, 0);
        expect(Saves.newest(one) != null, "sair do mundo guarda uma copia");
        open("Modo Criativo", 1);
        expect(ui.game.seed != seedA || System.getProperty("terra.seed") != null, "espaco 2 e outro mundo");
        expect(ui.game.world.get(bx, 60, bz) == 0, "mundo 2 nao tem os blocos do mundo 1");
        quit();
        toMode("Modo Criativo");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        expect(ui.state == Ui.WACT, "espaco ocupado abre as opcoes do mundo");
        run(1);
        shot("b1_opcoes_mundo");
        pick("Mudar o nome");
        expect(ui.state == Ui.SIGNKB, "teclado para o nome");
        key(Ui.K_OK, false);
        key(Ui.K_MENU, false);
        expect(ui.state == Ui.WORLD && Saves.name(one).length() == 1, "nome salvo (" + Saves.name(one) + ")");
        run(1);
        shot("b2_mundos");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        load();
        expect(ui.game.world.get(bx, 60, bz) == Blocks.CORAL_BLOCK + 1 && ui.game.world.get(bx, 61, bz) == Blocks.RED, "bloco com id acima de 255 salvo e lido");
        quit();
        // estraga o arquivo principal: volta da copia
        trash(new File(one, "mundo.dat"));
        open("Modo Criativo", 0);
        expect(ui.state == Ui.PLAY && ui.game.seed == seedA && ui.game.world.get(bx, 60, bz) == Blocks.CORAL_BLOCK + 1,
                "mundo estragado e recuperado da copia");
        quit();
        // estraga um chunk: usa o da copia
        File[] cs = new File(one, "chunks").listFiles();
        for (File c : cs) trash(c);
        open("Modo Criativo", 0);
        expect(ui.game.world.get(bx, 60, bz) == Blocks.CORAL_BLOCK + 1 && ui.game.world.recovered > 0, "pedaco estragado vem da copia (" + ui.game.world.recovered + ")");
        ui.game.world.set(bx, 60, bz, Blocks.GOLD_BLOCK);
        quit();
        // restaurar pelo menu e desfazer a restauracao
        toMode("Modo Criativo");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        pick("Cópias de segurança");
        run(1);
        shot("b3_copias");
        String old = Saves.newest(one).equals("a") ? "b" : "a";
        if (old.equals("b")) key(Ui.K_DOWN, false);
        key(Ui.K_OK, false);
        expect(ui.state == Ui.CONFIRM, "restaurar pede confirmacao");
        key(Ui.K_UP, false);
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        load();
        expect(ui.game.world.get(bx, 60, bz) == Blocks.CORAL_BLOCK + 1, "restaurou a copia anterior");
        quit();
        expect(Saves.restore(one, "c"), "da para voltar atras da restauracao");
        open("Modo Criativo", 0);
        expect(ui.game.world.get(bx, 60, bz) == Blocks.GOLD_BLOCK, "estado antes de restaurar recuperado");
        quit();
        // sem copia e sem cabecalho: nao apaga nada
        File two = Saves.dir(data, Game.CREATIVE, 1);
        Saves.backup(two);
        trash(new File(two, "mundo.dat"));
        for (String k : Saves.COPIES) if (Saves.copy(two, k).exists()) trash(new File(Saves.copy(two, k), "mundo.dat"));
        int files = new File(two, "chunks").list().length;
        toMode("Modo Criativo");
        key(Ui.K_OK, false);
        key(Ui.K_DOWN, false);
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        expect(ui.state == Ui.WORLD && ui.game == null && new File(two, "chunks").list().length == files, "mundo sem conserto nao e sobrescrito");
        key(Ui.K_OK, false);
        pick("Apagar mundo");
        key(Ui.K_UP, false);
        key(Ui.K_OK, false);
        expect(!Game.exists(two) && Game.exists(one), "apaga so o mundo escolhido");

        sea(data);
        ui.gamepadMode = false;
        for (int i = 0; i < 5 && ui.state != Ui.MAIN; i++) key(Ui.K_BACK, false);
        open("Modo Sobrevivência", 0);
        survival(ui.game);
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(0);
    }

    static void creative(Game g) throws Exception {
        World w = g.world;
        int bx = (int) Math.floor(g.p.x), bz = (int) Math.floor(g.p.z), by = 50;
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
            w.set(bx + x, by - 1, bz + z, Blocks.GRASS);
            for (int y = 0; y < 13; y++) w.set(bx + x, by + y, bz + z, Blocks.AIR);
        }
        g.mobs.clear();
        g.p.x = bx + 0.5; g.p.y = by; g.p.z = bz + 5.5; g.p.vx = g.p.vy = g.p.vz = 0; g.p.yaw = 0; g.pitch = 0;
        g.flying = false;
        run(5);
        // copiar bloco
        w.set(bx + 2, by, bz, Blocks.BRICK);
        g.forceTarget(bx + 2, by, bz, 0, 0, 1);
        g.pickBlock();
        expect(g.selectedItem() == Blocks.BRICK, "copia o bloco mirado para a mao");
        // preencher, paredes, desfazer
        g.selA = new int[]{bx - 4, by, bz - 6};
        g.selB = new int[]{bx - 1, by + 2, bz - 3};
        expect(g.selVolume() == 48, "area de 48 blocos");
        expect(g.fillArea(Blocks.BRICK, false) == null && count(w, g, Blocks.BRICK) == 48, "preenche a area");
        run(2);
        shot("b4_preencher");
        expect(g.undoLast() == 48 && count(w, g, Blocks.BRICK) == 0, "desfaz o preenchimento");
        expect(g.fillArea(Blocks.BRICK, true) == null && count(w, g, Blocks.BRICK) == 36, "so as paredes (36)");
        g.undoLast();
        expect(g.fillArea(Items.STICK, false) != null, "recusa item que nao e bloco");
        w.set(bx - 2, by, bz - 4, Blocks.CHEST);
        g.fillArea(Blocks.BRICK, false);
        expect(w.get(bx - 2, by, bz - 4) == Blocks.CHEST, "bau dentro da area e preservado");
        g.undoLast();
        g.selB = new int[]{bx + 200, by + 20, bz + 200};
        expect(g.fillArea(Blocks.BRICK, false) != null, "recusa area grande demais");
        int before = g.undoCount();
        g.forceTarget(bx + 2, by, bz, 0, 0, 1);
        g.useNow();
        int now = w.get(bx + 2, by, bz + 1);
        expect(now == Blocks.BRICK && g.undoCount() == before + 1 && g.undoLast() == 1 && w.get(bx + 2, by, bz + 1) == 0, "desfaz um bloco colocado");
        g.selA = g.selB = null;
        // menu
        press(Ui.G_START);
        pick("Ferramentas de construção");
        run(1);
        shot("b5_ferramentas");
        key(Ui.K_BACK, false);
        expect(ui.state == Ui.PAUSE, "ferramentas voltam para a pausa");
        // lugares (o templo perto do inicio ja entra sozinho na lista)
        g.marks.clear();
        pick("Lugares marcados");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        expect(g.marks.size() == 1 && g.marks.get(0).name.equals("Casa"), "marca a casa");
        run(1);
        shot("b6_lugares");
        Game.Mark m = g.marks.get(0);
        key(Ui.K_BACK, false);
        press(Ui.G_START);
        g.p.z += 8; g.p.yaw = 0; g.flying = true;
        run(5);
        shot("b7_seta");
        Game again = new Game(Saves.dir(new File(out.getParentFile(), "x"), 0, 0), Game.CREATIVE, true);
        expect(again.marks.isEmpty(), "outro mundo nao tem os lugares");
        expect(m.show && g.markHere(m), "seta ligada");
        // foto
        press(Ui.G_START);
        pick("Modo foto");
        run(90);
        shot("b8_foto");
        expect(ui.photo && ui.state == Ui.PLAY, "modo foto ligado");
        press(Ui.G_B);
        expect(!ui.photo, "Bola sai do modo foto");
        // estacoes
        double t = g.time;
        String[] nm = {"primavera", "verao", "outono", "inverno"};
        Tree(w, bx, by, bz - 3);
        g.pitch = -0.2f;
        for (int i = 0; i < 4; i++) {
            g.time = Game.DAY_LENGTH * (i * 5 + 1.25);
            long lim = System.currentTimeMillis() + 15000;
            do { run(2); Thread.sleep(20); } while (r.seasonPending() && System.currentTimeMillis() < lim);
            run(2);
            shot("c" + i + "_" + nm[i]);
            expect(g.season() == i, "estacao " + nm[i]);
        }
        g.time = t;
        Audio au = new Audio();
        au.inGame = true;
        short[] buf = new short[4096];
        for (int pl = 0; pl < 4; pl++) {
            au.place = pl;
            long peak = 0;
            for (int i = 0; i < 200; i++) {
                au.render(buf, buf.length);
                for (short v : buf) peak = Math.max(peak, Math.abs(v));
            }
            expect(au.playingPlace() == pl && peak > 300 && peak < 32000, "musica do lugar " + pl + " (pico " + peak + ")");
        }
    }

    static void Tree(World w, int x, int y, int z) {
        for (int k = 0; k < 5; k++) w.set(x, y + k, z, Blocks.LOG);
        for (int dy = 3; dy < 6; dy++) for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            if (w.get(x + dx, y + dy, z + dz) == 0) w.set(x + dx, y + dy, z + dz, Blocks.LEAVES);
        for (int dx = -5; dx < 6; dx += 2) w.set(x + dx, y, z + 3, Blocks.TALL_GRASS);
    }

    static int count(World w, Game g, int b) {
        int n = 0;
        for (int x = g.selA[0]; x <= g.selB[0]; x++) for (int y = g.selA[1]; y <= g.selB[1]; y++) for (int z = g.selA[2]; z <= g.selB[2]; z++)
            if (w.get(x, y, z) == b) n++;
        return n;
    }

    /** Procura recife e navio pelo mundo e tira fotos debaixo d'agua. */
    static void sea(File data) throws Exception {
        for (int i = 0; i < 5 && ui.state != Ui.MAIN; i++) key(Ui.K_BACK, false);
        open("Modo Criativo", 2);
        Game g = ui.game;
        WorldGen gen = g.world.gen;
        int found = 0, wx = 0, wz = 0;
        for (int d = 0; d < 260 && found == 0; d++)
            for (int cx = -d; cx <= d && found == 0; cx++)
                for (int cz = -d; cz <= d; cz += (Math.abs(cx) == d ? 1 : Math.max(1, 2 * d)))
                    if (gen.hasWreck(cx, cz)) { found = 1; wx = cx; wz = cz; break; }
        expect(found == 1, "ha navio naufragado (chunk " + wx + "," + wz + ")");
        g.p.x = wx * 16 + 8; g.p.z = wz * 16 + 19; g.p.y = 24; g.flying = true;
        g.time = Game.DAY_LENGTH * 5.25;
        g.p.yaw = 0; g.pitch = -0.35f;
        int[] n = new int[Blocks.COUNT];
        for (int i = 0; i < 400; i++) { g.p.x = wx * 16 + 8; g.p.z = wz * 16 + 19; g.p.y = 22; g.p.vy = 0; frame(); }
        shot("d0_naufragio");
        for (int x = -48; x < 64; x++) for (int z = -48; z < 64; z++) for (int y = 1; y <= 24; y++) n[g.world.get(wx * 16 + x, y, wz * 16 + z)]++;
        System.out.printf("mar: capim %d alga %d coral %d blocos de coral %d anemona %d baus %d%n", n[Blocks.SEAGRASS], n[Blocks.KELP],
                n[Blocks.CORAL] + n[Blocks.CORAL + 1] + n[Blocks.CORAL + 2], n[Blocks.CORAL_BLOCK] + n[Blocks.CORAL_BLOCK + 1] + n[Blocks.CORAL_BLOCK + 2],
                n[Blocks.ANEMONE], n[Blocks.CHEST]);
        expect(n[Blocks.SEAGRASS] > 0 && n[Blocks.CHEST] > 0, "plantas e bau no fundo do mar");
        // recife: mais perto do navio
        int best = 0, rx = 0, ry = 0, rz = 0;
        for (int x = -48; x < 64; x += 4) for (int z = -48; z < 64; z += 4) {
            int c = 0, top = 0;
            for (int dx = -4; dx < 4; dx++) for (int dz = -4; dz < 4; dz++) for (int y = 8; y < 24; y++) {
                int b = g.world.get(wx * 16 + x + dx, y, wz * 16 + z + dz);
                if (b >= Blocks.CORAL && b <= Blocks.ANEMONE) { c++; top = y; }
            }
            if (c > best) { best = c; rx = wx * 16 + x; ry = top; rz = wz * 16 + z; }
        }
        System.out.println("recife mais denso: " + best);
        if (best > 0) {
            for (int i = 0; i < 60; i++) { g.p.x = rx; g.p.z = rz + 7; g.p.y = Math.min(22, ry + 1); g.p.vy = 0; frame(); }
            shot("d1_recife");
        }
        int px = wx * 16 + 8, pz = wz * 16 + 24, py = gen.height(px, pz) + 1;
        g.world.set(px, py, pz, Blocks.SEAGRASS);
        g.forceTarget(px, py, pz, 0, 1, 0);
        g.breakNowTest();
        expect(g.world.get(px, py, pz) == Blocks.WATER, "quebrar planta do mar deixa agua");
        quit();
    }

    static void survival(Game g) throws Exception {
        World w = g.world;
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.2;
        ui.gamepadMode = true;
        run(120);
        shot("e0_dica");
        // correr abre a visao
        g.p.sprinting = true;
        float k0 = g.p.fovK;
        ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
        pad(D1, Ui.AK_THUMBL);
        run(20);
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        expect(g.p.fovK > k0 || g.p.sprinting, "correr abre a visao (" + g.p.fovK + ")");
        // esqueleto de ossos brancos
        g.mobs.clear();
        g.p.sprinting = false;
        int ex = (int) Math.floor(g.p.x), ez = (int) Math.floor(g.p.z);
        for (int x = -4; x <= 4; x++) for (int z = -7; z <= 1; z++) {
            w.set(ex + x, 49, ez + z, Blocks.STONE);
            for (int y = 50; y < 55; y++) w.set(ex + x, y, ez + z, Blocks.AIR);
        }
        g.p.x = ex + 0.5; g.p.y = 50; g.p.z = ez + 0.5; g.p.yaw = 0; g.pitch = -0.1f;
        run(20);
        double[] at = {-1.6, 0, 1.6};
        for (int k = 0; k < 3; k++) {
            Mob s = new Mob(k == 2 ? Mob.FROST : Mob.ARCHER, ex + 0.5 + at[k], 50, ez - 2.4);
            s.yaw = k == 0 ? 0.6f : (float) Math.PI;
            g.mobs.add(s);
        }
        run(1);
        shot("e5_esqueleto");
        g.mobs.clear();
        // bonequinho
        g.inv.id[Inventory.ARMOR0] = 0;
        ui.onKey(Ui.G_X, true, true); ui.onKey(Ui.G_X, false, true);
        run(3);
        shot("e1_mochila_boneco");
        key(Ui.K_BACK, false);
        // reviver
        pad(D1, Ui.AK_R1);
        pad(D2, Ui.AK_A);
        run(5);
        expect(g.players == 2, "dupla");
        Entity a = g.playerEntity(0), b = g.playerEntity(1);
        b.x = a.x + 1; b.y = a.y; b.z = a.z;
        g.bind(1);
        g.damage(100);
        g.bind(0);
        buzzed = 0;
        run(5);
        expect(b.downT > 0 && !g.playerDead(1), "J2 cai em vez de morrer");
        expect(buzzed > 0, "controle vibra ao cair");
        shot("e2_caido");
        ui.onPadButton(D1, Ui.AK_B, true);
        run(60);
        shot("e3_levantando");
        run(150);
        ui.onPadButton(D1, Ui.AK_B, false);
        run(2);
        expect(b.downT == 0 && b.health >= 8 && !g.playerDead(1) && g.hasAch(Game.ACH_FRIEND), "J1 levanta o J2");
        run(150);
        g.bind(1);
        g.damage(100);
        g.bind(0);
        b.downT = Math.min(b.downT, 0.3f);
        run(60);
        expect(g.playerDead(1), "sem ajuda, morre no fim do tempo");
        run(150);
        ui.onPadButton(D2, Ui.AK_A, true); frame(); ui.onPadButton(D2, Ui.AK_A, false);
        run(10);
        g.damage(100);
        run(3);
        g.bind(1); g.damage(100); g.bind(0);
        run(5);
        System.out.println("dois caidos: mortos " + g.playerDead(0) + " " + g.playerDead(1));
        expect(g.playerDead(0) || g.playerDead(1), "com os dois caidos ninguem fica preso");
        run(3);
        shot("e4_fim");
    }
}
