package br.terra.desk;

import br.terra.core.*;
import java.io.File;

/** Testes da 4.3: jogar itens, mochila larga, Templo Gemeo (sozinho e em dupla), visitas, feira, pedidos de obra e ceu suave. */
public final class Check43 extends Check42 {
    static int has(int pl, int item) { g.bind(pl); int k = cnt(item); g.bind(0); return k; }
    static int ground(int item) { int k = 0; for (Drop d : g.drops) if (d.item == item) k += d.count; return k; }
    static void down() { ui.onKey(Ui.K_DOWN, true, true); run(3); ui.onKey(Ui.K_DOWN, false, true); }

    static int tx, tz, tb; // canto e chao do templo
    static int fl(int k) { return tb - 6 - 5 * k; }
    static double zz(int k, double t) { return (k & 1) == 0 ? t : 15 - t; }

    /** Poe o jogador pl na sala k, coluna x, a t passos da entrada. */
    static void in(int pl, int k, int x, int t) {
        Entity e = g.playerEntity(pl);
        e.x = tx + x + 0.5; e.y = fl(k) + 1.05; e.z = tz + zz(k, t) + 0.5;
        e.vx = e.vy = e.vz = 0; e.health = 20;
    }

    static int tw(int k, int x, int dy, int t) { return w.get(tx + x, fl(k) + dy, tz + (int) zz(k, t)); }

    static void pull(int x) {
        in(0, 1, x, 11);
        look(tx + x + 0.5 - bx, fl(1) + 1.3, tz + zz(1, 12) + 0.5 - bz);
        run(12);
        pad(D1, Ui.AK_L2);
        run(3);
    }

    static boolean findTemple(int skip) {
        for (int r = 1; r < 90; r++) for (int cz = -r; cz <= r; cz++) for (int cx = -r; cx <= r; cx++) {
            if (Math.max(Math.abs(cx), Math.abs(cz)) != r) continue;
            int px = (bx >> 4) + cx, pz = (bz >> 4) + cz;
            if (!w.gen.hasTwin(px, pz) || skip-- > 0) continue;
            tx = px * 16; tz = pz * 16;
            goTo(tx + 8.5, 50, tz + 4.5);
            run(200);
            tb = (int) Math.floor(g.p.y - 0.5);
            for (int y = 60; y > 10; y--) if (w.get(tx + 8, y, tz + 4) == Blocks.TWIN_BRICK) { tb = y; break; }
            return true;
        }
        return false;
    }

    static int[] route() throws Exception {
        java.lang.reflect.Method m = Class.forName("br.terra.core.TwinTemple").getDeclaredMethod("path", long.class, int.class, int.class);
        m.setAccessible(true);
        return (int[]) m.invoke(null, w.gen.seed, tx >> 4, tz >> 4);
    }

    static void fight() {
        for (int i = 0; i < 40 && w.get(tx + 8, fl(3) + 1, tz + 8) == Blocks.TWIN_CORE; i++) {
            for (Mob m : g.mobs) if (m.hostile()) m.health = 0;
            run(20);
            for (int p = 0; p < g.players; p++) g.playerEntity(p).health = 20;
        }
    }

    public static void main(String[] a) throws Exception {
        out = new File(a[0]);
        out.mkdirs();
        final File data = new File(a[1]);
        initEgl();
        atlas = Tex.build();
        r = new Renderer(new LwjglGL());
        r.initGL(atlas);
        ui = new Ui(new Ui.Platform() {
            public File dataDir() { return data; }
            public void exit() { }
            public String lastError() { return ""; }
            public boolean deviceConnected(int id) { return true; }
            public void vibrate(int id, int ms) { }
            public void savePhoto(int[] argb, int w, int h) { }
        }, r);
        open();
        bx = (int) Math.floor(g.p.x); bz = (int) Math.floor(g.p.z);
        run(60);
        g.time = Game.DAY_LENGTH * 0.25;
        g.difficulty = 0;
        clear();

        // ---- jogar itens, sozinho
        for (double p : new double[]{0.1, -0.3, -0.6, -1.4}) {
            g.drops.clear();
            at(0.5, F + 1, 0.5);
            g.p.yaw = 0; g.pitch = (float) p;
            hold(Items.EMERALD, 5);
            down();
            run(130);
            expect(cnt(Items.EMERALD) == 4 && ground(Items.EMERALD) == 1, "esmeralda jogada fica no chão (mira " + p + ")");
        }
        g.p.x = g.drops.get(0).x; g.p.z = g.drops.get(0).z;
        run(120);
        expect(cnt(Items.EMERALD) == 5, "passar por cima pega de volta");
        for (int id : new int[]{Items.EMERALD, Items.DIAMOND, Items.IRON_BAR, Items.COAL, Items.LEATHER, Items.STICK, Items.WHEAT_ITEM}) {
            g.drops.clear();
            at(0.5, F + 1, 0.5); g.pitch = -0.2f;
            hold(id, 3);
            pad(D1, Ui.AK_L2);
            run(20);
            expect(cnt(id) == 2 && ground(id) == 1, "L2 joga " + Items.name(id));
        }
        g.drops.clear();
        hold(Items.IRON_BAR, 0);
        int swords = Items.tool(2, 3);
        hold(swords, 1); g.pitch = 0.3f;
        pad(D1, Ui.AK_L2);
        run(10);
        expect(cnt(swords) == 1, "L2 não joga a espada");

        // ---- ceu e distancia
        g.time = Game.DAY_LENGTH * 0.985; at(0.5, F + 3, 0.5);
        g.p.yaw = (float) -Math.PI / 2; g.pitch = 0.25f;
        run(30); shot("a1_amanhecer_suave");
        Renderer.softSky = false; run(3); shot("a2_amanhecer_simples"); Renderer.softSky = true;
        g.time = Game.DAY_LENGTH * 0.3; run(3); shot("a3_dia");
        g.time = Game.DAY_LENGTH * 0.8; run(3); shot("a4_noite");
        g.time = Game.DAY_LENGTH * 0.25;
        int was = ui.distanceIndex();
        ui.setDistance(4);
        expect(r.radius == 8, "distância máxima = 8");
        at(0.5, 48, 0.5); g.p.vy = 0;
        for (int i = 0; i < 500; i++) { g.p.y = 48; g.p.vy = 0; frame(); }
        g.pitch = -0.15f; run(1); shot("a5_distancia_maxima");
        ui.setDistance(was);
        clear();

        // ---- vila: visitas, pedido e feira
        g.difficulty = 1;
        g.time = Game.DAY_LENGTH * 3.1; // dia 4: sem feira
        int[][] hs = {{-10, -10}, {3, -10}};
        for (int[] h : hs) {
            house(h[0], h[1]);
            s(h[0] + 4, F + 1, h[1] + 6, Blocks.DOOR); w.set(bx + h[0] + 4, F + 2, bz + h[1] + 6, Blocks.DOOR, 8);
            s(h[0] + 2, F + 1, h[1] + 1, Blocks.BED); s(h[0] + 6, F + 1, h[1] + 1, Blocks.TORCH);
            hold(Blocks.PLAQUE, 1);
            at(h[0] + 4.5, F + 1, h[1] + 3.5);
            use(h[0] + 4.5, F + 2.5, h[1] + 0.9);
        }
        expect(g.village.homes.size() == 2, "duas placas: " + g.village.homes.size());
        at(0.5, F + 1, 3.5);
        for (int i = 0; i < 40 && g.village.residents() < 2; i++) { run(60); g.time = Game.DAY_LENGTH * 3.1; }
        expect(g.village.residents() == 2, "dois moradores");
        run(30);
        g.village.hurryTest();
        int met = 0;
        for (int i = 0; i < 40 && met == 0; i++) { run(30); g.time = Game.DAY_LENGTH * 3.1; met = g.village.visitsNow(); }
        expect(met > 0, "um morador visita o outro");
        g.village.hurryTest();
        for (int i = 0; i < 10 && g.village.job < 0; i++) { run(30); g.village.hurryTest(); g.time = Game.DAY_LENGTH * 3.1; }
        System.out.println("pedido: " + g.village.jobText() + " / " + g.village.jobHint());
        expect(g.village.jobText() != null, "a vila faz um pedido de obra");
        g.village.jobTest(8);
        run(130);
        expect(g.village.job == 8, "jardim ainda não está pronto");
        for (int i = 0; i < 8; i++) s(-9 + i, F + 1, -1, i % 2 == 0 ? Blocks.FLOWER_RED : Blocks.DAISY);
        int em = cnt(Items.EMERALD);
        run(150);
        expect(g.village.job < 0 && g.village.built == 1 && cnt(Items.EMERALD) > em, "jardim pronto rende esmeraldas");
        g.village.jobTest(4);
        run(130);
        expect(g.village.job == 4, "biblioteca pedida");
        for (int i = 0; i < 3; i++) s(-9 + i * 2, F + 1, -5, Blocks.BOOKSHELF);
        for (int i = 0; i < 8 && g.village.job == 4; i++) run(60);
        expect(g.village.built == 2, "biblioteca pronta entrega a obra");
        g.time = Game.DAY_LENGTH * 3.1;
        hold(Blocks.STALL, 1);
        at(0.5, F + 1, 7.5);
        use(0.5, F + 1.0, 4.5);
        expect(b(0, F + 1, 4) == Blocks.STALL && g.village.stall, "barraca colocada");
        run(3); shot("b0_barraca");
        hold(0, 0);
        use(0.5, F + 1.4, 4.5);
        expect(ui.state == Ui.PLAY, "fora do dia de feira a barraca só avisa");
        g.time = Game.DAY_LENGTH * 5.1; // dia 6
        run(90);
        expect(g.village.fairOpen(), "dia 6 tem feira");
        for (int i = 0; i < 16; i++) { run(60); g.time = Game.DAY_LENGTH * 5.1; }
        int close = 0;
        for (Mob m : g.mobs) if (m.type == Mob.VILLAGER && Math.hypot(m.x - bx - 0.5, m.z - bz - 4.5) < 6) close++;
        expect(close == 2, "moradores foram à feira: " + close);
        at(0.5, F + 1, 9.5); look(0.5, F + 1.6, 4.5); run(4); shot("b1_feira");
        at(0.5, F + 1, 7.3);
        use(0.5, F + 1.4, 4.5);
        expect(ui.state == Ui.LIST && ui.listKindTest() == 13, "barraca abre a feira, sem morador na frente");
        run(2); shot("b2_feira_lista");
        int[] o = g.village.fairOffers()[0];
        g.inv.add(o[0], 40);
        int before = cnt(Items.EMERALD);
        key(Ui.K_OK, false);
        expect(cnt(Items.EMERALD) == before + o[3], "feira compra a colheita");
        key(Ui.K_OK, false);
        expect(cnt(Items.EMERALD) == before + o[3], "cada oferta vale uma vez por feira");
        place();
        g.village.jobTest(11);
        run(130);
        menu("Livro da aventura");
        for (int i = 0; i < 12 && ui.state == Ui.BOOK; i++) { key(Ui.K_RIGHT, true); run(1); if (i == 5) shot("b3_livro_vila"); }
        place();
        g.save();
        java.util.List<String> file = java.nio.file.Files.readAllLines(find(data, "vila.txt").toPath());
        expect(file.get(1).startsWith("F 1 ") && file.get(1).split(" ").length == 12 && file.size() == 4, "feira e pedido gravados: " + file.get(1));

        // ---- Templo Gemeo sozinho
        g.difficulty = 1;
        String msg = g.adv.find(2);
        System.out.println(msg);
        expect(msg.startsWith("Templo Gêmeo a "), "acha o templo mais perto");
        expect(findTemple(0), "ha um templo");
        for (Mob m : g.mobs) if (m.hostile()) m.health = 0;
        g.time = Game.DAY_LENGTH * 6.25;
        g.p.x = tx + 8; g.p.y = tb + 3; g.p.z = tz - 7; g.p.vy = 0;
        look(tx + 8 - bx, tb + 2, tz + 8 - bz); run(2); shot("c1_templo_fora");
        g.p.x = tx + 3.5; g.p.y = tb + 1.05; g.p.z = tz + 2.5;
        run(240);
        expect(g.twin.roomTest() == 0, "a escada leva à sala 1");
        expect(w.get(tx + 3, fl(0) + 3, tz + 1) == Blocks.TWIN_LAMP, "sala iluminada");
        in(0, 0, 8, 3); in(0, 0, 4, 2); look(tx + 11.5 - bx, fl(0) + 1.4, tz + 8 - bz); run(3); shot("c2_sala1");
        run(30);
        expect(tw(0, 11, 1, 6) == Blocks.TWIN_GATE, "portão fechado");
        in(0, 0, 4, 4); run(6);
        expect(tw(0, 11, 1, 6) == Blocks.AIR && tw(0, 4, 1, 6) == Blocks.TWIN_GATE, "placa abre o portão do outro lado");
        in(0, 0, 11, 8); run(200);
        expect(tw(0, 11, 1, 6) == Blocks.AIR, "sozinho, o portão espera");
        in(0, 0, 11, 9); run(6);
        expect(tw(0, 4, 1, 6) == Blocks.AIR, "segunda placa abre a esquerda");
        expect(tw(0, 3, 0, 13) == Blocks.TWIN_SEAL, "ainda selado");
        run(120); in(0, 0, 4, 9); run(6);
        expect(tw(0, 3, 0, 13) == Blocks.LADDER && tw(0, 12, 0, 13) == Blocks.LADDER, "sala 1 vencida");
        in(0, 0, 3, 13); run(200);
        expect(g.twin.roomTest() == 1, "desce para a sala 2: " + g.twin.roomTest());
        in(0, 1, 6, 3); look(tx + 4.5 - bx, fl(1) + 1.2, tz + zz(1, 7) - bz); run(3); shot("c3_sala2");
        pull(5);
        expect(tw(1, 3, 0, 13) == Blocks.TWIN_SEAL, "uma alavanca só não basta");
        run(300);
        pull(10);
        expect(tw(1, 3, 0, 13) == Blocks.LADDER, "sala 2 vencida");
        in(0, 2, 11, 3); run(5);
        int[] c = route();
        in(0, 2, 4, 6); run(5);
        int marks = 0;
        for (int q = 0; q < 5; q++) for (int t = 0; t < 5; t++) if (tw(2, 2 + q, 0, 8 + t) == Blocks.TWIN_MARK) marks++;
        expect(marks >= 5, "mapa do caminho aceso: " + marks);
        look(tx + 4.5 - bx, fl(2) + 1, tz + 10.5 - bz); run(2); shot("c4_mapa");
        int bad = -1;
        for (int q = 0; q < 5; q++) if (q < Math.min(c[0], c[1]) || q > Math.max(c[0], c[1])) bad = q;
        in(0, 2, 9 + bad, 6); run(12);
        expect(g.p.z < tz + 4.5, "piso falso devolve ao começo");
        for (int t = 0; t < 5; t++) { in(0, 2, 9 + c[t], 6 + t); run(8); expect(g.p.z > tz + 5.9 + t, "piso certo " + t); }
        in(0, 2, 11, 11); run(6);
        expect(tw(2, 3, 0, 13) == Blocks.LADDER, "sala 3 vencida");
        in(0, 3, 8, 3); run(10);
        int foes = 0;
        for (Mob m : g.mobs) if (m.hostile() && m.y > fl(3) && m.y < fl(3) + 5) foes++;
        expect(foes >= 2, "guardiões aparecem: " + foes);
        g.p.health = 20;
        look(tx + 8.5 - bx, fl(3) + 1.6, tz + 7 - bz); run(1); shot("c5_guardioes");
        g.p.health = 0.1f; g.mobDamageTest(5); run(3);
        expect(g.dead, "desmaiou no templo");
        g.respawn(); run(3);
        expect(g.twin.roomTest() == 3, "renasce na mesma sala");
        for (int i = 0; i < 5 && ui.state != Ui.PLAY; i++) { ui.state = Ui.PLAY; run(2); }
        fight();
        expect(w.get(tx + 8, fl(3) + 1, tz + 8) == Blocks.CHEST, "cofre vira baú");
        Container ct = g.containerAt(tx + 8, fl(3) + 1, tz + 8, Blocks.CHEST);
        int am = 0;
        for (int i = 0; i < 27; i++) if (ct.inv.id[i] == Items.TWIN_AMULET) am++;
        expect(am == 2 && g.hasAch(Game.ACH_TWIN), "tesouro com 2 amuletos e conquista");
        hold(Items.TWIN_AMULET, 1);
        g.pitch = 0.4f; pad(D1, Ui.AK_L2); run(4);
        expect(g.twin.roomTest() == 3, "amuleto não funciona dentro do templo");
        g.p.x = tx + 8; g.p.y = tb + 1.05; g.p.z = tz - 5; g.p.vy = 0; run(20);
        g.pitch = 0.6f; pad(D1, Ui.AK_L2); run(4);
        expect(Math.hypot(g.p.x - bx, g.p.z - bz) < 40, "amuleto leva para casa");

        // ---- dupla
        goTo(bx + 0.5, F + 1, bz + 8.5);
        clear();
        pad(D2, Ui.AK_A);
        run(10);
        place();
        expect(g.players == 2, "dois jogadores");
        g.difficulty = 0;
        Entity e2 = g.playerEntity(1);
        for (double dist : new double[]{2, 5, 10}) {
            g.drops.clear();
            at(0.5, F + 1, 0.5); e2.x = bx + 0.5; e2.y = F + 1; e2.z = bz + 0.5 - dist;
            look(0.5, F + 1.9, 0.5 - dist);
            hold(Items.EMERALD, 5);
            int p2 = has(1, Items.EMERALD), p1 = cnt(Items.EMERALD);
            down();
            run(110);
            expect(cnt(Items.EMERALD) == p1 - 1 && has(1, Items.EMERALD) == p2 + 1, "esmeralda vai direto para o amigo a " + dist + " blocos");
        }
        g.drops.clear();
        at(0.5, F + 1, 0.5); e2.x = bx + 0.5; e2.y = F + 1; e2.z = bz - 3.5; look(0.5, F + 1.9, -3.5);
        hold(Items.BREAD, 6);
        int b2 = has(1, Items.BREAD);
        ui.onKey(Ui.K_DOWN, true, true); run(60); ui.onKey(Ui.K_DOWN, false, true); run(60);
        expect(cnt(Items.BREAD) == 0 && has(1, Items.BREAD) == b2 + 6, "na dupla, segurar joga a pilha: " + has(1, Items.BREAD));
        // pela mochila, com o gatilho analogico
        g.inv.id[20] = Items.DIAMOND; g.inv.count[20] = 3;
        int d2 = has(1, Items.DIAMOND);
        pad(D1, Ui.AK_X);
        expect(ui.state == Ui.INV, "mochila aberta");
        ui.invCursorTest(20);
        g.bind(0);
        ui.onAxes(D1, 0, 0, 0, 0, 0, 1f); run(4); ui.onAxes(D1, 0, 0, 0, 0, 0, 0); run(50);
        expect(g.inv.count[20] == 2 && has(1, Items.DIAMOND) == d2 + 1, "mochila: R2 joga 1 para o amigo");
        ui.onAxes(D1, 0, 0, 0, 0, 1f, 0); run(4); ui.onAxes(D1, 0, 0, 0, 0, 0, 0); run(50);
        expect(g.inv.id[20] == 0 && has(1, Items.DIAMOND) == d2 + 3, "mochila: L2 joga a pilha para o amigo");
        g.inv.id[Inventory.ARMOR0 + 1] = Items.armor(2, 1); g.inv.count[Inventory.ARMOR0 + 1] = 1;
        for (int i = 0; i < 12; i++) { g.inv.id[i] = i % 3 == 0 ? Blocks.COBBLE : i % 3 == 1 ? Items.STICK : Blocks.PLANKS; g.inv.count[i] = 20 + i; }
        run(3); shot("d1_mochila_larga");
        s(1, F + 1, 1, Blocks.TABLE);
        pad(D1, Ui.AK_R1); run(3); key(Ui.K_DOWN, true); run(2); shot("d2_criar_largo");
        place();
        s(0, F + 1, -1, Blocks.CHEST);
        Container cb = g.containerAt(bx, F + 1, bz - 1, Blocks.CHEST);
        cb.inv.add(Items.DIAMOND, 7); cb.inv.add(Blocks.GLASS, 30);
        at(0.5, F + 1, 1.8); hold(Items.STICK, 3); use(0.5, F + 1.4, -0.6);
        expect(ui.state == Ui.CONTAINER, "baú abre");
        run(2); shot("d3_bau_largo");
        int dia = cnt(Items.DIAMOND);
        key(Ui.K_OK, false);
        expect(cnt(Items.DIAMOND) == dia + 7, "pega do baú");
        for (int i = 0; i < 9; i++) key(Ui.K_RIGHT, false);
        key(Ui.K_OK, false);
        expect(g.inv.id[0] == 0 || g.inv.id[g.selected] == 0, "direita passa do baú para a mochila");
        place();
        s(0, F + 1, -1, Blocks.FURNACE); at(0.5, F + 1, 1.8); hold(0, 0); use(0.5, F + 1.4, -0.6); run(2); shot("d4_fornalha_larga"); place();
        // Criativo: quem recebe guarda
        mode(true);
        g.drops.clear();
        g.bind(1); for (int i = 0; i < g.inv.size(); i++) if (g.inv.id[i] == Items.EMERALD) { g.inv.id[i] = 0; g.inv.count[i] = 0; } g.bind(0);
        at(0.5, F + 1, 3.5); e2.x = bx + 0.5; e2.y = F + 1; e2.z = bz + 7.5; look(0.5, F + 1.9, 7.5);
        hold(Items.EMERALD, 5); down(); run(90);
        expect(has(1, Items.EMERALD) == 1, "no Criativo o amigo também recebe");
        pad(D1, Ui.AK_X); pad(D1, Ui.AK_R1); run(2); key(Ui.K_DOWN, true); run(2); shot("d5_itens_largo"); place();
        mode(false);

        // ---- templo em dupla (outro, ainda intacto)
        g.difficulty = 1;
        expect(findTemple(1), "ha um segundo templo");
        in(0, 0, 4, 4); in(1, 0, 11, 5); run(8);
        expect(tw(0, 11, 1, 6) == Blocks.AIR, "dupla: placa abre para o amigo");
        in(0, 0, 5, 3); run(60);
        expect(tw(0, 11, 1, 6) == Blocks.TWIN_GATE, "dupla: sair da placa fecha");
        in(0, 0, 4, 4); run(8); in(1, 0, 11, 9); run(8); in(0, 0, 4, 9); run(8);
        expect(tw(0, 3, 0, 13) == Blocks.LADDER, "dupla: sala 1");
        in(0, 0, 8, 3); in(1, 0, 11, 9); look(tx + 4.5 - bx, fl(0) + 1.5, tz + 9 - bz); run(3); shot("e1_templo_dupla");
        in(1, 1, 10, 11);
        pull(5);
        expect(w.meta(tx + 5, fl(1) + 1, tz + (int) zz(1, 12)) == 1, "alavanca puxada");
        run(290);
        expect(w.meta(tx + 5, fl(1) + 1, tz + (int) zz(1, 12)) == 0, "dupla: a alavanca volta em 4 s");
        pull(5); pull(10);
        expect(tw(1, 3, 0, 13) == Blocks.LADDER, "dupla: sala 2");
        in(0, 2, 4, 6); in(1, 2, 11, 3); run(10);
        c = route();
        expect(tw(2, 2 + c[0], 0, 8) == Blocks.TWIN_MARK, "dupla: um vê o caminho");
        look(tx + 4.5 - bx, fl(2) + 1, tz + 10.5 - bz);
        g.bind(1); look(tx + 11.5 - bx, fl(2) + 0.8, tz + 8.5 - bz); g.bind(0);
        run(3); shot("e2_sala3_dupla");
        for (int t = 0; t < 5; t++) { in(1, 2, 9 + c[t], 6 + t); in(0, 2, 4, 6); run(6); }
        in(1, 2, 11, 11); run(6);
        expect(tw(2, 3, 0, 13) == Blocks.LADDER, "dupla: sala 3");
        in(0, 3, 8, 3); in(1, 3, 7, 3); run(10);
        fight();
        expect(w.get(tx + 8, fl(3) + 1, tz + 8) == Blocks.CHEST, "dupla: tesouro");
        g.p.x = tx + 8; g.p.y = tb + 1.05; g.p.z = tz - 5; e2.x = tx + 40; e2.z = tz - 5; e2.y = 50; run(120);
        hold(Items.TWIN_AMULET, 1); g.p.amuletCd = 0; g.pitch = 0.6f;
        pad(D1, Ui.AK_L2); run(4);
        expect(Math.hypot(g.p.x - e2.x, g.p.z - e2.z) < 3, "amuleto leva até o amigo");
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(fails == 0 ? 0 : 1);
    }

    static File find(File d, String name) {
        File[] l = d.listFiles();
        if (l != null) for (File f : l) {
            if (f.isFile() && f.getName().equals(name)) return f;
            File r = f.isDirectory() ? find(f, name) : null;
            if (r != null) return r;
        }
        return null;
    }
}
