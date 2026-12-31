package br.terra.desk;

import br.terra.core.*;
import java.io.File;

/** Testes da 4.2: vila, livro, desafios, receitas por assunto, tela dividida, ajuda, veiculos, pintura, fotos, festas, ajudante e aquario. */
public final class Check42 extends Check41 {
    static int saved;

    static void put(int id, int x, int y, int z) { // poe olhando para o chao em (x, z)
        hold(id, 4);
        at(x + 0.5, F + 1, z + 3.5);
        use(x + 0.5, F + 1.0, z + 0.5);
    }

    static void place() {
        while (ui.state != Ui.PLAY) pad(D1, Ui.AK_B);
    }

    static void house(int x0, int z0) {
        for (int x = 0; x < 9; x++) for (int z = 0; z < 7; z++) for (int y = 1; y <= 4; y++) {
            boolean wall = x == 0 || z == 0 || x == 8 || z == 6 || y == 4;
            s(x0 + x, F + y, z0 + z, wall ? Blocks.PLANKS : 0);
        }
    }

    static void half(String name) throws Exception { run(3); shot(name); }

    static void open() {
        toMode("Modo Sobrevivência");
        for (int i = 0; i < 8 && ui.state != Ui.LOADING; i++) key(Ui.K_OK, false);
        while (ui.state == Ui.LOADING) frame();
        g = ui.game;
        w = g.world;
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
            public void savePhoto(int[] argb, int w, int h) { saved++; }
        }, r);
        open();
        bx = (int) Math.floor(g.p.x); bz = (int) Math.floor(g.p.z);
        run(60);
        g.time = Game.DAY_LENGTH * 0.25;
        g.difficulty = 1;
        clear();
        g.food = 20;

        // ---- receitas por assunto
        int[] per = new int[Recipes.CAT.length];
        for (Recipes.Recipe q : Recipes.ALL) per[Recipes.cat(q.out)]++;
        System.out.println("receitas por assunto: " + java.util.Arrays.toString(per));
        for (int i = 1; i < per.length; i++) expect(per[i] >= 8, "assunto " + Recipes.CAT[i] + " tem receitas");
        for (int id : new int[]{Blocks.PLAQUE, Blocks.CANVAS, Blocks.AQUARIUM, Blocks.BUNTING, Blocks.FAIRY, Blocks.BONFIRE, Blocks.CAKE, Blocks.PARTY,
                Blocks.SNOWMAN, Blocks.XMAS, Blocks.GIFT, Items.BALLOON, Items.CAR}) {
            boolean has = false;
            for (Recipes.Recipe q : Recipes.ALL) has |= q.out == id;
            expect(has && Items.icon(id) > 0, "receita e desenho de " + Items.name(id));
        }
        s(1, F + 1, -2, Blocks.TABLE);
        at(0.5, F + 1, 0.5);
        use(1.5, F + 1.5, -1.5);
        expect(ui.state == Ui.INV, "bancada abre a criação");
        run(2);
        shot("a1_receitas");
        key(Ui.K_DOWN, true);
        key(Ui.K_RIGHT, true); key(Ui.K_RIGHT, true); key(Ui.K_RIGHT, true);
        run(2);
        shot("a2_receitas_casa");
        place();

        // ---- enfeites
        clear();
        int[] deco = {Blocks.AQUARIUM, Blocks.BUNTING, Blocks.FAIRY, Blocks.BONFIRE, Blocks.CAKE, Blocks.PARTY, Blocks.SNOWMAN, Blocks.XMAS, Blocks.GIFT};
        for (int i = 0; i < deco.length; i++) {
            put(deco[i], i - 4, 0, -4);
            expect(b(i - 4, F + 1, -4) == deco[i], "coloca " + Items.name(deco[i]));
        }
        int[] fish = {Items.FISH_RAW, Items.SALMON_RAW, Items.PUFFERFISH, Items.CRAB_RAW, Items.FISH_RAW, Items.FISH_RAW};
        for (int f : fish) {
            hold(f, 1);
            at(-3.5, F + 1, -1.5);
            use(-3.5, F + 1.5, -3.5);
        }
        Container aq = g.containerAt(bx - 4, F + 1, bz - 4, Blocks.AQUARIUM);
        expect(aq.inv.id[5] != 0, "aquário guarda 6 peixes");
        hold(0, 0);
        use(-3.5, F + 1.5, -3.5);
        expect(aq.inv.id[5] == 0 && cnt(Items.FISH_RAW) >= 1, "mão vazia tira um peixe");
        hold(0, 0);
        at(0.5, F + 1, 0.8);
        look(0.5, F + 1.4, -3.5);
        run(10);
        shot("b1_enfeites");
        at(-3.5, F + 1, -1.9);
        look(-3.5, F + 1.5, -3.5);
        run(10);
        shot("b2_aquario");
        hold(0, 0);
        at(0.5, F + 1, -1.5);
        g.food = 6;
        use(0.5, F + 1.2, -3.5);
        expect(g.food == 10 && (w.meta(bx, F + 1, bz - 4) & 7) == 1, "bolo: uma fatia mata a fome");
        for (int i = 0; i < 5; i++) { g.food = 6; use(0.85, F + 1.2, -3.5); }
        expect(b(0, F + 1, -4) != Blocks.CAKE, "bolo acaba em 6 fatias");
        hold(Items.DIAMOND, 3);
        at(4.5, F + 1, -1.5);
        use(4.5, F + 1.3, -3.5);
        expect(cnt(Items.DIAMOND) == 0, "presente guarda o item");
        use(4.5, F + 1.3, -3.5);
        run(90);
        expect(b(4, F + 1, -4) == 0, "presente abre");

        // ---- pintura
        clear();
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 4; y++) s(x, F + y, -4, Blocks.STONE);
        hold(Blocks.CANVAS, 1);
        at(0.5, F + 1, -1.0);
        use(0.5, F + 2.5, -3.0);
        expect(b(0, F + 2, -3) == Blocks.CANVAS && ui.state == Ui.PAINT, "tela colocada abre a pintura");
        byte[] cv = g.canvasOpen();
        pad(D1, Ui.AK_R1);
        pad(D1, Ui.AK_A);
        for (int i = 0; i < 4; i++) key(Ui.K_RIGHT, true);
        expect(cv[119] == 4 && cv[120] == 0, "pinta um ponto com a cor escolhida");
        run(20);
        pad(D1, Ui.AK_R2);
        for (int i = 0; i < 3; i++) key(Ui.K_DOWN, true);
        expect(cv[119 + 4 + 48] == 4, "R2 risca enquanto anda");
        run(20);
        pad(D1, Ui.AK_R2);
        for (int i = 0; i < 6; i++) key(Ui.K_LEFT, true);
        for (int i = 0; i < 3; i++) pad(D1, Ui.AK_R1);
        pad(D1, Ui.AK_Y);
        expect(cv[0] == 7 && cv[119] == 4, "encher pinta a área");
        ui.onAxes(D1, 1f, 0, 0, 0, 0, 0);
        run(60);
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        shot("c1_pintura");
        pad(D1, Ui.AK_B);
        expect(ui.state == Ui.PLAY, "Bola termina a pintura");
        for (int i = 0; i < 256; i++) cv[i] = (byte) (i % 16 < 8 ? (i / 16 < 8 ? 9 : 7) : i / 16);
        cv[17] = 4; cv[18] = 6;
        run(20);
        shot("c2_quadro");

        // ---- casa e vila
        clear();
        house(-6, -10);
        at(-1.5, F + 1, -5.5);
        hold(Blocks.PLAQUE, 2);
        use(-1.5, F + 2.5, -9.0);
        expect(b(-2, F + 2, -9) == Blocks.PLAQUE && g.village.homes.size() == 1, "placa de casa na parede");
        Village.Home h = g.village.homes.get(0);
        expect(!h.ok && h.lack.contains("porta") && h.lack.contains("cama") && h.lack.contains("luz"), "diz o que falta: " + h.lack);
        s(-1, F + 1, -4, Blocks.DOOR); s(-1, F + 2, -4, Blocks.DOOR);
        w.setMeta(bx - 1, F + 2, bz - 4, 8);
        s(-5, F + 1, -9, Blocks.BED); s(-5, F + 3, -5, 0);
        s(1, F + 1, -9, Blocks.TORCH);
        s(1, F + 1, -5, Blocks.STOVE); s(0, F + 1, -5, Blocks.SINK);
        s(-5, F + 1, -5, Blocks.SOFA); s(-4, F + 1, -5, Blocks.TV);
        run(120);
        expect(h.ok, "casa completa reconhecida " + h.lack);
        expect(Village.roomList(h.rooms).equals("Quarto, Cozinha, Sala"), "cômodos: " + Village.roomList(h.rooms));
        s(-4, F + 4, -7, 0);
        run(120);
        expect(!h.ok && h.lack.contains("aberta"), "telhado furado não vale: " + h.lack);
        s(-4, F + 4, -7, Blocks.PLANKS);
        run(60 * 15);
        expect(h.lives && g.village.residents() == 1, "morador chega");
        Mob v = null;
        for (Mob m : g.mobs) if (m.type == Mob.VILLAGER && m.settler == h.id) v = m;
        expect(v != null && v.name.equals(h.name), "morador com nome: " + h.name);
        shot("d1_casa");
        run(60 * 26);
        menu("Livro da aventura");
        ui.bookTest(Album.TOWN);
        run(1);
        shot("d0_vila");
        place();
        expect(Integer.bitCount(h.thanked) == 3, "agradece os 3 cômodos " + h.thanked);
        expect(g.hasAch(Game.ACH_VILLAGE), "conquista da vila");

        // ---- ajudante
        s(4, F + 1, -7, Blocks.CHEST);
        Container box = g.containerAt(bx + 4, F + 1, bz - 7, Blocks.CHEST);
        for (int i = 0; i < 4; i++) {
            s(5 + i, F, -4, Blocks.FARMLAND);
            if (i < 3) w.set(bx + 5 + i, F + 1, bz - 4, i == 1 ? Blocks.CARROTS : Blocks.WHEAT, 7);
        }
        box.inv.add(Items.SEEDS, 2);
        g.time = Game.DAY_LENGTH * 0.25;
        String msg = g.village.toggleHelperTest(v);
        System.out.println("ajudante: " + msg);
        at(3.5, F + 1, 0.5);
        look(5.5, F + 1, -4);
        boolean pic = false;
        for (int i = 0; i < 60 * 45; i++) {
            run(1);
            if (!pic && v.x > bx + 3) { shot("d2_ajudante"); pic = true; }
        }
        int wheat = 0, carrot = 0;
        for (int i = 0; i < 27; i++) { if (box.inv.id[i] == Items.WHEAT_ITEM) wheat += box.inv.count[i]; if (box.inv.id[i] == Items.CARROT) carrot += box.inv.count[i]; }
        expect(wheat >= 2 && carrot >= 1, "ajudante guarda a colheita: " + wheat + " trigos, " + carrot + " cenouras");
        expect(b(5, F + 1, -4) == Blocks.WHEAT && b(8, F + 1, -4) == Blocks.WHEAT, "replanta e semeia terra vazia");
        faceTo(v.x, v.y + 1.2, v.z);
        g.tradeMob = v;
        g.openUi = Game.UI_TRADE;
        run(3);
        expect(ui.state == Ui.LIST && ui.point("AJUDANTE"), "conversa tem a opção de ajudante");
        shot("d3_conversa");
        key(Ui.K_OK, false);
        expect(!h.helper, "para de ajudar pela conversa");
        place();

        // ---- veiculos
        clear();
        for (int z = -40; z < -14; z++) for (int x = -3; x <= 3; x++) for (int y = F; y < F + 12; y++) s(x, y, z, y == F ? Blocks.GRASS : 0);
        put(Items.CAR, 0, 0, 5);
        Mob car = mob(Mob.CAR);
        expect(car != null, "carrinho no chão");
        at(car.x - bx, F + 1, car.z - bz + 2.2);
        look(car.x - bx, F + 1.4, car.z - bz);
        run(20);
        shot("e1_carrinho");
        pad(D1, Ui.AK_L2);
        run(4);
        expect(g.ridingBoat() == car, "entra no carrinho");
        g.p.yaw = 0; g.pitch = -0.1f;
        s(0, F + 1, -6, Blocks.STONE); s(-1, F + 1, -6, Blocks.STONE); s(1, F + 1, -6, Blocks.STONE);
        double z0 = car.z;
        ui.onAxes(D1, 0, -1f, 0, 0, 0, 0);
        run(150);
        expect(z0 - car.z > 14, "carrinho anda e sobe 1 bloco: " + (z0 - car.z));
        shot("e2_dirigindo");
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        run(60);
        padHold(Ui.AK_B, 10);
        expect(g.ridingBoat() == null, "agachar sai do carrinho");
        put(Items.BALLOON, 0, 0, 0);
        Mob bal = mob(Mob.BALLOON);
        expect(bal != null, "balão no chão");
        at(bal.x - bx + 5, F + 1, bal.z - bz + 7);
        look(bal.x - bx, F + 4, bal.z - bz);
        run(20);
        shot("e3_balao");
        at(bal.x - bx, F + 1, bal.z - bz + 2.2);
        look(bal.x - bx, F + 1.4, bal.z - bz);
        run(20);
        pad(D1, Ui.AK_L2);
        run(4);
        expect(g.ridingBoat() == bal, "entra no balão");
        double y0 = bal.y;
        padHold(Ui.AK_A, 180);
        expect(bal.y - y0 > 7, "balão sobe: " + (bal.y - y0));
        g.pitch = -0.35f;
        ui.onAxes(D1, 0, -1f, 0, 0, 0, 0);
        run(90);
        shot("e4_voando");
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        float hp = g.p.health;
        for (int i = 0; i < 40 && g.ridingBoat() != null; i++) padHold(Ui.AK_B, 30);
        expect(g.ridingBoat() == null && g.p.health == hp, "desce e sai sem se machucar");

        // ---- ajuda individual
        g.p.health = 20; g.help[0] = 0;
        run(60);
        g.damage(8);
        float d0 = 20 - g.p.health;
        run(60); g.p.health = 20; g.help[0] = 2;
        g.damage(8);
        expect(Math.abs((20 - g.p.health) * 4 - d0) < 0.01, "ajuda reduz o dano para 1/4: " + d0);
        g.p.health = 20;

        // ---- livro e desafios
        run(60);
        for (int i = 0; i < 3; i++) expect(g.album.today[i] >= 0, "desafio " + (i + 1) + ": " + Album.taskText(g.album.today[i]));
        int st = g.album.count(Album.STICKERS);
        for (int k = 0; k <= 13; k++) g.album.event(k, 999);
        expect(g.album.count(Album.STICKERS) == st + 3 || st > 0, "desafios rendem adesivos: " + g.album.count(Album.STICKERS));
        clear();
        at(0.5, F + 1, 0.5);
        add(Mob.COW, 0.5, F + 1, -3.5); add(Mob.PANDA, 2.5, F + 1, -4.5);
        look(1.2, F + 1.4, -4);
        run(60);
        expect(g.album.has(Album.ANIMALS, 2), "vaca vista entra no livro");
        expect(g.album.count(Album.PLACES) >= 1, "bioma entra no livro");
        // ---- fotos
        menu("Modo foto");
        run(5);
        pad(D1, Ui.AK_R2);
        frame();
        expect(ui.photos().ids.size() == 1 && saved == 1, "R2 fotografa");
        run(3);
        shot("f1_foto");
        pad(D1, Ui.AK_X);
        frame();
        pad(D1, Ui.AK_B);
        expect(ui.photos().ids.size() == 2 && !ui.photo, "duas fotos e sai do modo foto");
        menu("Livro da aventura");
        ui.bookTest(0);
        for (int i = 0; i < Album.PAGE.length; i++) {
            run(1);
            shot("g" + i + "_livro");
            if (i < Album.PAGE.length - 1) pad(D1, Ui.AK_R1);
        }
        pad(D1, Ui.AK_A);
        shot("g8_foto");
        pad(D1, Ui.AK_Y);
        expect(ui.photos().ids.size() == 1, "triângulo apaga a foto");
        pad(D1, Ui.AK_B);
        place();

        // ---- festas
        menu("Opções", "Jogo");
        ui.point("Festa");
        String was = "";
        while (g.party != Party.BIRTHDAY) key(Ui.K_OK, false);
        shot("h1_opcoes_jogo");
        for (int i = 0; i < 36; i++) g.inv.clearSlot(i);
        place();
        run(30);
        expect(cnt(Blocks.CAKE) >= 1 && cnt(Blocks.PARTY) >= 1, "kit de aniversário");
        int cakes = cnt(Blocks.CAKE);
        run(60);
        expect(cnt(Blocks.CAKE) == cakes, "kit só uma vez");

        // ---- ajuda paginada
        menu("Como jogar");
        for (int i = 0; ui.state == Ui.HELP && i < 9; i++) { shot("h2_ajuda" + i); pad(D1, Ui.AK_A); }
        expect(ui.state != Ui.HELP, "ajuda termina");
        place();

        // ---- grava e reabre
        byte[] mine = new byte[256];
        for (int i = 0; i < 256; i++) mine[i] = (byte) (i & 15);
        s(3, F + 2, -5, Blocks.STONE);
        w.set(bx + 3, F + 2, bz - 4, Blocks.CANVAS, 0);
        g.canvases.put(Game.key(bx + 3, F + 2, bz - 4), mine);
        g.mobs.add(new Mob(Mob.CAR, bx + 5.5, F + 1, bz + 5.5));
        g.help[0] = 1; g.help[1] = 2;
        s(0, F + 2, -5, Blocks.STONE);
        hold(Blocks.PLAQUE, 1);
        at(0.5, F + 1, -1.5);
        use(0.5, F + 2.5, -4.0);
        int an = g.album.count(Album.ANIMALS), hs = g.village.homes.size();
        menu("Salvar e sair");
        open();
        run(30);
        expect(g.help[0] == 1 && g.help[1] == 2, "ajuda individual salva");
        expect(java.util.Arrays.equals(g.canvases.get(Game.key(bx + 3, F + 2, bz - 4)), mine), "quadro salvo");
        expect(mob(Mob.CAR) != null, "carrinho salvo");
        expect(g.album.count(Album.ANIMALS) >= an && g.album.count(Album.STICKERS) > 0, "livro salvo");
        expect(hs >= 1 && g.village.homes.size() == hs, "casas da vila salvas: " + hs + " -> " + g.village.homes.size());
        g.time = Game.DAY_LENGTH * 0.25;

        // ---- dupla
        clear();
        house(-6, -12);
        at(0.5, F + 1, 3.5);
        pad(D2, Ui.AK_A);
        run(5);
        expect(ui.coop(), "jogador 2 entra");
        g.food = 20;
        look(0.5, F + 1.5, -4);
        half("j1_embaixo");
        ui.sideBySide = true;
        half("j2_lado");
        pad(D1, Ui.AK_X);
        half("j3_mochila_lado");
        pad(D1, Ui.AK_B);
        pad(D1, Ui.AK_START);
        half("j4_pausa");
        expect(ui.point("Livro") && ui.point("Minijogos"), "pausa da dupla completa");
        pad(D1, Ui.AK_B);
        ui.sideBySide = false;
        pad(D1, Ui.AK_X);
        half("j5_mochila_embaixo");
        pad(D1, Ui.AK_B);
        // carona
        g.mobs.clear();
        Mob b2 = add(Mob.BALLOON, 0.5, F + 1, 0.5);
        g.bind(0); g.boardTest(b2);
        g.bind(1); g.boardTest(b2);
        g.bind(0);
        expect(b2.rider == 0 && b2.rider2 == 1, "os dois no balão");
        padHold(Ui.AK_A, 120);
        ui.sideBySide = true;
        half("j6_balao_dupla");
        g.bind(1);
        double far = Math.hypot(g.p.x - b2.x, g.p.z - b2.z) + Math.abs(g.p.y - b2.y);
        g.bind(0);
        expect(far < 1 && b2.y > F + 4, "carona sobe junto");
        for (int i = 0; i < 40 && g.ridingBoat() != null; i++) padHold(Ui.AK_B, 30);
        expect(b2.rider == 1 && b2.rider2 == -1, "quem fica assume o balão");
        // presente para o amigo
        for (int i = 0; i < 40; i++) {
            g.bind(1);
            boolean up = g.ridingBoat() != null;
            g.bind(0);
            if (!up) break;
            ui.onPadButton(D2, Ui.AK_B, true);
            run(30);
            ui.onPadButton(D2, Ui.AK_B, false);
            run(2);
        }
        expect(b2.rider == -1 && b2.rider2 == -1, "o segundo também pousa e sai");
        g.mobs.clear();
        g.bind(1);
        System.out.println("J2 estava em " + (g.p.x - bx) + " " + (g.p.z - bz));
        g.p.x = bx + 6.5; g.p.y = F + 1; g.p.z = bz + 6.5; // sai da frente
        g.fallStartTest();
        g.bind(0);
        w.set(bx, F + 1, bz - 2, Blocks.GIFT, 0);
        hold(Items.EMERALD, 5);
        at(0.5, F + 1, 0.5);
        use(0.5, F + 1.3, -1.5);
        use(0.5, F + 1.3, -1.5);
        expect(b(0, F + 1, -2) == Blocks.GIFT, "quem deu não abre");
        // quebra devolve o conteudo
        g.bind(1);
        g.p.x = bx + 0.5; g.p.y = F + 1; g.p.z = bz + 0.5; g.p.vy = 0;
        g.fallStartTest();
        look(0.5, F + 1.3, -1.5);
        g.bind(0);
        at(4.5, F + 1, 4.5);
        run(10);
        pad(D2, Ui.AK_L2);
        run(5);
        expect(b(0, F + 1, -2) == 0, "o amigo abre a surpresa");
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void padHold(int ak, int frames) {
        ui.onPadButton(D1, ak, true);
        run(frames);
        ui.onPadButton(D1, ak, false);
        run(2);
    }
}
