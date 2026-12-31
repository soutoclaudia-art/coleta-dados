package br.terra.desk;

import br.terra.core.*;
import java.io.File;

/** Testes da 4.1: menus, moveis, casas, bichos, torre, chefes e minijogos novos. */
public class Check41 extends Check40 {
    static void ground(int x, int y, int z, int id, int yaw) {
        // poe pelo caminho do jogador: mira no chao e usa
        hold(id, 4);
        at(x + 0.5 + (yaw == 0 ? 0 : 0), F + 1, z + 3.5);
        use(x + 0.5, F + 1.0, z + 0.5);
    }

    static void menu(String... path) {
        pad(D1, Ui.AK_START);
        for (String s : path) {
            expect(ui.point(s), "menu tem " + s);
            key(Ui.K_OK, false);
        }
    }

    /** Pula andando de um ponto a outro usando a fisica de verdade; true se pousou na altura certa. */
    static boolean hop(double x0, double y0, double z0, double x1, double y1, double z1) {
        g.p.x = x0; g.p.y = y0; g.p.z = z0; g.p.vx = g.p.vy = g.p.vz = 0; g.p.health = 20;
        g.fallStartTest();
        g.p.yaw = (float) Math.atan2(-(x1 - x0), -(z1 - z0));
        Controls c = new Controls();
        for (int i = 0; i < 6; i++) g.update(1 / 60f, c);
        c.moveF = 1;
        for (int i = 0; i < 100; i++) {
            c.jump = i < 8;
            if (Math.hypot(g.p.x - x1, g.p.z - z1) < 0.5) c.moveF = 0;
            g.update(1 / 60f, c);
        }
        return g.p.onGround && Math.abs(g.p.y - y1) < 0.1 && Math.hypot(g.p.x - x1, g.p.z - z1) < 1.1;
    }

    static void goTo(double x, double y, double z) {
        g.p.x = x; g.p.y = y; g.p.z = z; g.p.vx = g.p.vy = g.p.vz = 0; g.p.health = 20; g.food = 20;
        g.fallStartTest();
        for (int i = 0; i < 400 && !w.loaded((int) x, (int) z); i++) { g.p.x = x; g.p.y = y; g.p.z = z; g.p.vy = 0; frame(); }
        run(20);
        g.p.x = x; g.p.y = y; g.p.z = z; g.p.vy = 0; g.p.health = 20;
        g.fallStartTest();
    }

    static Mob mob(int type) {
        for (Mob m : g.mobs) if (m.type == type) return m;
        return null;
    }

    static void faceTo(double x, double y, double z) {
        double dx = x - g.p.x, dy = y - g.eyeY(), dz = z - g.p.z;
        g.p.yaw = (float) Math.atan2(-dx, -dz);
        g.pitch = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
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
        toMode("Modo Sobrevivência");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        while (ui.state == Ui.LOADING) frame();
        g = ui.game;
        w = g.world;
        bx = (int) Math.floor(g.p.x); bz = (int) Math.floor(g.p.z);
        run(60);
        g.time = Game.DAY_LENGTH * 0.25;
        g.difficulty = 1;
        clear();

        // ---- menus
        menu("Opções");
        shot("i1_opcoes");
        for (String t : new String[]{"Imagem", "Som", "Jogo"}) {
            expect(ui.point(t), "opcoes: " + t);
            key(Ui.K_OK, false);
            if (t.equals("Jogo")) shot("i2_opcoes_jogo");
            key(Ui.K_BACK, false);
        }
        key(Ui.K_BACK, false);
        ui.point("Continuar");
        key(Ui.K_OK, false);

        // ---- moveis
        ground(0, F, 0, Blocks.SOFA, 0);
        ground(1, F, 0, Blocks.SOFA, 0);
        expect(b(0, F + 1, 0) == Blocks.SOFA && b(1, F + 1, 0) == Blocks.SOFA, "coloca sofas");
        hold(Blocks.WOOL + 5, 3);
        at(0.5, F + 1, 3);
        use(0.5, F + 1.4, 0.5);
        expect((w.meta(bx, F + 1, bz) >> 2 & 7) == 5 && g.inv.count[g.selected] == 2, "la pinta o sofa");
        hold(0, 0);
        use(0.5, F + 1.4, 0.5);
        expect(g.p.seated, "senta no sofa");
        run(20);
        pad(D1, Ui.AK_A);
        run(20);
        expect(!g.p.seated, "levanta do sofa");
        ground(3, F, 0, Blocks.FRIDGE, 0);
        expect(b(3, F + 1, 0) == Blocks.FRIDGE && b(3, F + 2, 0) == Blocks.FRIDGE, "geladeira de 2 blocos");
        hold(0, 0);
        use(3.5, F + 2.5, 0.5);
        expect(ui.state == Ui.CONTAINER, "abre a geladeira por cima");
        if (g.openContainer != null) g.openContainer.inv.add(Items.APPLE, 7);
        key(Ui.K_BACK, false);
        ground(5, F, 0, Blocks.STOVE, 0);
        Container st = g.containerAt(bx + 5, F + 1, bz, Blocks.STOVE);
        st.inv.id[0] = Items.MEAT_RAW; st.inv.count[0] = 1; st.inv.id[1] = Items.COAL; st.inv.count[1] = 1;
        run(60);
        System.out.println("fogao " + b(5, F + 1, 0) + " " + st.burn + " " + java.util.Arrays.toString(st.inv.id) + " tipo " + st.type);
        expect((w.meta(bx + 5, F + 1, bz) & 4) != 0, "fogao acende");
        for (int i = 0; i < 1500 && st.inv.id[2] == 0; i++) g.update(1 / 60f, new Controls());
        expect(st.inv.id[2] == Items.MEAT_COOKED, "fogao assa");
        ground(-2, F, 0, Blocks.TV, 0);
        hold(0, 0);
        at(-1.5, F + 1, 3);
        use(-1.5, F + 1.5, 0.5);
        expect((w.meta(bx - 2, F + 1, bz) & 4) != 0, "TV liga");
        ground(-4, F, 0, Blocks.SHADE, 0);
        int m0 = w.meta(bx - 4, F + 1, bz);
        hold(0, 0);
        use(-3.5, F + 1.7, 0.5);
        expect(m0 == 1 && w.meta(bx - 4, F + 1, bz) == 0, "abajur apaga");
        use(-3.5, F + 1.7, 0.5);
        ground(7, F, 0, Blocks.SINK, 0);
        hold(Items.BUCKET, 1);
        use(7.5, F + 1.9, 0.6);
        System.out.println("pia " + b(7, F + 1, 0) + " " + g.selectedItem() + " msg " + g.message);
        expect(g.selectedItem() == Items.BUCKET_WATER, "pia enche o balde");
        ground(-6, F, 1, Blocks.TUB, 0);
        System.out.println("banheira " + b(-6, F + 1, 1) + " " + b(-6, F + 1, 2) + " " + b(-6, F + 1, 0) + " msg " + g.message + " alvo " + (g.targetMob == null ? "-" : "" + g.targetMob.type));
        expect(b(-6, F + 1, 1) == Blocks.TUB && (b(-6, F + 1, 2) == Blocks.TUB || b(-6, F + 1, 0) == Blocks.TUB), "banheira de 2 blocos");
        for (int y = 1; y < 4; y++) s(2, F + y, -1, Blocks.PLANKS);
        hold(Blocks.SHELF, 1);
        at(2.5, F + 1, 2.5);
        use(2.5, F + 3.5, 0.0);
        expect(b(2, F + 3, 0) == Blocks.SHELF, "prateleira na parede");
        hold(0, 0);
        at(0.5, F + 1, 6.5);
        look(0.5, F + 1.6, 0.5);
        run(10);
        shot("i3_moveis");
        int ap = 0;
        // quebrar a parte de cima da geladeira derruba os itens e as duas metades
        g.drops.clear();
        g.removeTest(bx + 3, F + 2, bz, true);
        for (Drop d : g.drops) if (d.item == Items.APPLE) ap += d.count;
        expect(ap == 7 && b(3, F + 1, 0) == 0 && b(3, F + 2, 0) == 0, "geladeira quebra inteira e solta os itens");
        g.drops.clear();

        // ---- casas prontas
        for (int k = 0; k < 4; k++) {
            clear();
            mode(true);
            g.p.yaw = 0;
            at(0.5, F + 1, 13.5);
            look(0.5, F + 1, 0.5);
            run(10);
            menu("Casas prontas", new String[]{"Cabana", "Casa na", "Castelinho", "Casa de"}[k]);
            run(5);
            expect(g.pasting && g.pasteAt != null, "planta " + k + " na mira");
            pad(D1, Ui.AK_L2);
            run(10);
            expect(!g.pasting && g.filled > 100, "casa " + k + " colocada: " + g.filled);
            mode(false);
            g.mobs.clear();
            at(7.5, F + 6, 13.5);
            look(0.5, F + 2.5, 0.5);
            g.p.y = F + 5;
            g.p.vy = 0;
            settle();
            frame();
            run(3);
            shot("i4_casa" + k);
        }
        // na sobrevivencia gasta material
        clear();
        at(0.5, F + 1, 13.5);
        look(0.5, F + 1, 0.5);
        for (int i = 0; i < g.inv.size(); i++) g.inv.clearSlot(i);
        menu("Casas prontas", "Cabana");
        run(5);
        pad(D1, Ui.AK_L2);
        run(4);
        expect(g.pasting, "sem material nao coloca");
        g.inv.add(Blocks.PLANKS, 50); g.inv.add(Blocks.LOG, 8); g.inv.add(Blocks.COBBLE, 24);
        pad(D1, Ui.AK_L2);
        run(4);
        expect(!g.pasting && cnt(Blocks.PLANKS) == 2 && cnt(Blocks.LOG) == 0, "planta gasta o material");

        // ---- bichos
        clear();
        Mob dog = add(Mob.DOG, 0.5, F + 1.02, 0.5);
        dog.tamed = true; dog.owner = 0; dog.sitting = true;
        hold(0, 0);
        at(0.5, F + 1, 3);
        g.careMob = dog;
        g.p.sneaking = true;
        g.openUi = Game.UI_CARE;
        run(2);
        expect(ui.state == Ui.LIST, "abre os cuidados");
        shot("i5_cuidar");
        ui.point("Fazer carinho"); key(Ui.K_OK, false);
        g.openUi = Game.UI_CARE; run(2);
        ui.point("Dar banho"); key(Ui.K_OK, false);
        expect(dog.happy > 60 && (g.achievements >> Game.ACH_CARE & 1) == 1, "carinho e banho deixam feliz");
        g.openUi = Game.UI_CARE; run(2);
        ui.point("Roupinha"); key(Ui.K_OK, false); key(Ui.K_OK, false);
        ui.point("Coleira"); key(Ui.K_OK, false); key(Ui.K_OK, false); key(Ui.K_OK, false);
        expect(dog.outfit == 2 && dog.collar == 3, "roupa e coleira");
        ui.point("Dar um nome"); key(Ui.K_OK, false);
        expect(ui.state == Ui.SIGNKB, "teclado do nome");
        key(Ui.K_OK, false); key(Ui.K_OK, false);
        key(Ui.K_BACK, false);
        run(2);
        dog.name = "Bolinha";
        int[] ty = {Mob.CAPY, Mob.COW, Mob.PIG, Mob.CAT, Mob.SHEEP, Mob.HORSE};
        for (int i = 0; i < ty.length; i++) {
            Mob q = add(ty[i], -5 + i * 2.0 + (i > 2 ? 1 : 0), F + 1.02, -1.5);
            q.outfit = 1 + i % 3; q.collar = 1 + i; q.name = new String[]{"Paçoca", "Mimosa", "Rosa", "Mingau", "Nuvem", "Trovão"}[i];
            q.yaw = (float) Math.PI + 0.6f; q.puppet = true;
        }
        dog.yaw = (float) Math.PI;
        at(0.5, F + 1, 4.5);
        look(0.5, F + 1.3, -1);
        g.p.sneaking = false;
        run(3);
        shot("i6_bichos");
        for (Mob q : g.mobs) q.puppet = false;
        g.save();
        Game g2 = new Game(new File(data, "sobrevivencia"), Game.SURVIVAL, false);
        int named = 0;
        for (Mob q : g2.mobs) if (q.name.length() > 0 && q.collar > 0 && q.outfit > 0) named++;
        expect(named == 7, "nomes e roupas salvos: " + named);

        // ---- torre
        clear();
        String msg = g.adv.find(false);
        System.out.println(msg);
        expect(g.marks.size() > 0 && g.marks.get(g.marks.size() - 1).name.startsWith("Torre"), "acha a torre");
        Game.Mark tm = g.marks.get(g.marks.size() - 1);
        int tx = tm.x - 8, tz = tm.z - 8, tb = tm.y - 1;
        goTo(tx + 7.5, tb + 14, tz - 24);
        run(60);
        goTo(tx - 10, tb + 12, tz - 20);
        faceTo(tx + 8, tb + 16, tz + 8);
        g.p.vy = 0; frame();
        shot("i7_torre");
        g.mobs.clear();
        goTo(tx + 8, tb + 1.02, tz + 3);
        faceTo(tx + 5, tb + 2.5, tz + 12);
        run(3);
        shot("i8_andar1");
        double[][] j0 = {{4.6, 1, 2.6}, {4, 2, 5}, {4, 3, 8}, {4, 3, 11}, {8, 3, 11}, {11, 3, 12}};
        for (int i = 1; i < j0.length; i++) {
            double[] p = j0[i - 1], q = j0[i];
            expect(hop(tx + p[0] + (i > 3 ? 0.6 : 0), tb + p[1] + 0.02, tz + p[2], tx + q[0], tb + q[1], tz + q[2]), "terreo: pulo " + i);
        }
        run(5);
        expect(w.get(tx + 13, tb + 6, tz + 13) == Blocks.LADDER, "abre o selo do 1o andar");
        // sobe a escada de verdade
        goTo(tx + 13.5, tb + 4.02, tz + 13.5);
        g.mobs.clear();
        Controls up = new Controls();
        up.moveF = 1;
        g.p.yaw = (float) Math.PI;
        for (int i = 0; i < 240 && g.p.y < tb + 7; i++) g.update(1 / 60f, up);
        expect(g.p.y >= tb + 6.9, "sobe pela escada: " + (g.p.y - tb));
        goTo(tx + 12.5, tb + 7.02, tz + 12.5);
        faceTo(tx + 8, tb + 8.5, tz + 12.5);
        run(3);
        shot("i9_labirinto");
        g.mobs.clear();
        int[][] lv = {{4, 4}, {2, 0}, {0, 4}};
        for (int[] l : lv) {
            expect(w.get(tx + l[0] + 2, tb + 7, tz + l[1] + 2) == Blocks.WIND_LEVER, "alavanca no lugar");
            g.adv.useTest(tx + l[0] + 2, tb + 7, tz + l[1] + 2);
        }
        expect(w.get(tx + 2, tb + 12, tz + 2) == Blocks.LADDER, "alavanca certa abre");
        goTo(tx + 3.5, tb + 13.02, tz + 3.5);
        faceTo(tx + 12, tb + 14, tz + 12);
        run(5);
        int tw = 0;
        for (Mob q : g.mobs) if (q.tower) tw++;
        expect(tw == 2, "primeira onda: " + tw);
        shot("j1_monstros");
        for (int k = 0; k < 2; k++) { g.mobs.clear(); run(5); }
        g.mobs.clear();
        run(5);
        expect(w.get(tx + 13, tb + 18, tz + 13) == Blocks.LADDER, "ondas vencidas abrem");
        // travessia
        double[][] j3 = {{13, 0, 13}, {13, 1, 10}, {13, 1, 6}, {9, 1, 6}, {9, 2, 9}, {5, 2, 9}, {3, 1, 6}, {3, 0, 3}};
        goTo(tx + 12.5, tb + 19.02, tz + 12.5);
        faceTo(tx + 6, tb + 19, tz + 6);
        run(3);
        shot("j2_travessia");
        for (int i = 1; i < j3.length; i++) {
            double[] p = j3[i - 1], q = j3[i];
            double ex = Math.signum(q[0] - p[0]) * 0.6, ez = Math.signum(q[2] - p[2]) * 0.6;
            expect(hop(tx + p[0] + ex, tb + 19.02 + p[1], tz + p[2] + ez, tx + q[0], tb + 19 + q[1], tz + q[2]), "travessia: pulo " + i);
        }
        expect(w.get(tx + 2, tb + 24, tz + 2) == Blocks.LADDER, "fim da travessia abre");
        goTo(tx + 6.5, tb + 19.02, tz + 11.5);
        run(8);
        expect(Math.hypot(g.p.x - tx - 12.5, g.p.z - tz - 12.5) < 0.6, "redemoinho leva de volta");
        // desmaiar na torre volta ao andar
        g.killTest();
        g.respawn();
        expect(Math.abs(g.p.y - tb - 19) < 0.2, "renasce no andar");
        // colosso
        goTo(tx + 3.5, tb + 25.02, tz + 3.5);
        expect(w.get(tx + 8, tb + 25, tz + 8) == Blocks.WIND_CORE, "coracao da torre");
        g.adv.useTest(tx + 8, tb + 25, tz + 8);
        Mob co = mob(Mob.COLOSSUS);
        expect(co != null && w.get(tx + 8, tb + 25, tz + 8) == 0, "colosso acorda");
        co.yaw = 0.75f;
        faceTo(co.x, co.y + 2, co.z);
        run(3);
        shot("j3_colosso");
        float h0 = co.health;
        co.yaw = (float) Math.atan2(-(g.p.x - co.x), -(g.p.z - co.z));
        g.attackTest(co, 10);
        float front = h0 - co.health;
        co.yaw += Math.PI;
        h0 = co.health;
        g.attackTest(co, 10);
        expect(front < 2 && h0 - co.health > 14, "ponto fraco nas costas " + front + " / " + (h0 - co.health));
        shot("j4_costas");
        boolean hurt = false, wind = false;
        float hp = 20;
        for (int i = 0; i < 60 * 14; i++) {
            g.p.health = Math.max(g.p.health, 12);
            hp = g.p.health;
            g.update(1 / 60f, new Controls());
            if (co.phase == 1) wind = true;
            if (g.p.health < hp - 0.5) hurt = true;
        }
        expect(wind && hurt, "colosso avisa e bate no chao");
        expect(co.y > tb + 24.9 && co.x > tx + 2 && co.x < tx + 14, "colosso fica na arena");
        // fugir devolve o coracao
        goTo(tx + 8, tb + 1.02, tz + 3);
        for (int i = 0; i < 320; i++) g.update(1 / 60f, new Controls());
        expect(mob(Mob.COLOSSUS) == null, "colosso volta a dormir");
        goTo(tx + 3.5, tb + 25.02, tz + 3.5);
        run(5);
        expect(w.get(tx + 8, tb + 25, tz + 8) == Blocks.WIND_CORE, "coracao volta");
        g.adv.useTest(tx + 8, tb + 25, tz + 8);
        co = mob(Mob.COLOSSUS);
        co.health = 0.01f;
        co.yaw = (float) Math.atan2(-(g.p.x - co.x), -(g.p.z - co.z)) + (float) Math.PI;
        g.attackTest(co, 10);
        run(5);
        expect(mob(Mob.COLOSSUS) == null && w.get(tx + 8, tb + 25, tz + 8) == Blocks.CHEST, "vitoria deixa o bau");
        Container tc = g.containerAt(tx + 8, tb + 25, tz + 8, Blocks.CHEST);
        expect(tc.inv.total(Blocks.TROPHY_WIND) == 1 && tc.inv.total(Items.WIND_STAFF) == 1, "trofeu e cajado no bau");
        expect((g.achievements >> Game.ACH_TOWER & 1) == 1 && w.get(tx + 13, tb + 30, tz + 13) == Blocks.LADDER, "torre vencida");
        run(5);
        expect(w.get(tx + 8, tb + 25, tz + 8) == Blocks.CHEST, "bau continua");

        // ---- cajado
        clear();
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        g.mobs.clear();
        hold(Items.WIND_STAFF, 1);
        at(0.5, F + 1, 0.5);
        g.pitch = 1.2f;
        run(20);
        pad(D1, Ui.AK_L2);
        double my = 0;
        for (int i = 0; i < 150; i++) { g.update(1 / 60f, new Controls()); my = Math.max(my, g.p.y); }
        expect(my > F + 4.5 && g.p.health > 19.5 && g.p.onGround, "cajado sobe sem dano: " + (my - F - 1));

        // ---- serpente
        s(0, F + 1, 0, Blocks.SAND_ALTAR);
        for (int x = -13; x < 14; x++) for (int z = -13; z < 14; z++) s(x, F, z, Blocks.SAND);
        hold(Items.GOLD_BAR, 2);
        at(0.5, F + 1, 3.5);
        use(0.5, F + 1.5, 0.5);
        Mob se = mob(Mob.SERPENT);
        expect(se != null && g.inv.count[g.selected] == 1, "serpente aceita a oferenda");
        g.attackTest(se, 10);
        expect(se.health == se.maxHealth, "embaixo da areia nao leva dano");
        boolean[] ph = new boolean[5];
        int shots = 0;
        for (int i = 0; i < 60 * 25; i++) {
            g.p.health = 20;
            if (!ph[4]) at(6.5, F + 1, 6.5);
            g.update(1 / 60f, new Controls());
            ph[se.phase] = true;
            for (Arrow q : g.arrows) if (q.kind == 5) shots++;
            if (se.phase == 3 && se.phaseT < 1.8 && !ph[4]) {
                at(4.5, F + 1, 11.5);
                faceTo(se.x, se.y + 1.8, se.z);
                frame();
                shot("j5_serpente");
                h0 = se.health;
                g.attackTest(se, 10);
                expect(h0 - se.health > 15, "boca aberta e o ponto fraco");
                break;
            }
        }
        expect(ph[0] && ph[1] && ph[2] && ph[3] && shots > 0, "ciclo da serpente");
        se.health = 0.01f;
        g.attackTest(se, 10);
        run(5);
        boolean tr = false;
        for (Drop d : g.drops) tr |= d.item == Blocks.TROPHY_SAND;
        expect((tr || cnt(Blocks.TROPHY_SAND) > 0) && (g.achievements >> Game.ACH_SERPENT & 1) == 1, "serpente vencida");
        System.out.println(g.adv.find(true));

        // ---- minijogos
        clear();
        at(0.5, F + 1, 0.5);
        run(5);
        pad(D2, Ui.AK_A);
        run(10);
        expect(ui.coop() && g.players == 2, "jogador 2 entra");
        MiniGames mg = g.mini;
        for (int k = 4; k <= 7; k++) {
            g.mobs.clear();
            goTo(bx + 0.5, F + 1, bz + 0.5);
            String err = mg.start(k);
            expect(err == null, "comeca " + MiniGames.NAME[k] + " " + err);
            if (err != null) continue;
            run(4);
            shot("k" + k + "_contagem");
            run(250);
            shot("k" + k + "_jogo");
            Entity p1 = g.playerEntity(0), p2 = g.playerEntity(1);
            if (k == MiniGames.HIDE) {
                p2.x += 6;
                mg.time = 0.01f;
                run(3);
                shot("k4_procura");
                p1.x = p2.x; p1.z = p2.z; p1.y = p2.y;
                run(3);
                mg.time = 0.01f;
                run(3);
                mg.time = 0.01f;
                run(4);
                expect(!mg.on() && mg.wins[0] == 1, "esconde-esconde: quem achou vence");
            } else if (k == MiniGames.FLAG) {
                for (int i = 0; i < 3; i++) {
                    p2.x = mg.pts[1][0] + 6;
                    p1.x = mg.pts[1][0]; p1.y = mg.pts[1][1]; p1.z = mg.pts[1][2];
                    run(3);
                    if (i == 0) shot("k5_levando");
                    p1.x = mg.pts[0][0]; p1.y = mg.pts[0][1]; p1.z = mg.pts[0][2];
                    run(3);
                }
                expect(!mg.on() && mg.wins[0] == 2, "tres bandeiras vencem");
            } else if (k == MiniGames.PETS) {
                for (int i = 0; i < 60 * 40 && mg.on(); i++) {
                    if (Math.abs(mg.markerTest(0) - 0.5) < 0.06) pad(D1, Ui.AK_L2);
                    else frame();
                }
                expect(!mg.on() && mg.wins[0] == 3, "ritmo certo vence a corrida");
            } else {
                double[] q = mg.pts[0];
                for (int i = 0; i < 40; i++) w.set((int) Math.floor(q[0]) - 3 + i % 5, (int) q[1] + i / 5, (int) Math.floor(q[2]) - 3, new int[]{Blocks.PLANKS, Blocks.GLASS, Blocks.COBBLE, Blocks.WOOL}[i % 4]);
                mg.time = 0.01f;
                run(5);
                shot("k7_notas");
                pad(D2, Ui.AK_R2);
                pad(D2, Ui.AK_L2);
                pad(D1, Ui.AK_L2);
                run(5);
                expect(!mg.on() && mg.wins[0] == 4, "concurso: obra maior vence " + mg.wins[0] + " x " + mg.wins[1]);
            }
        }
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : "FALHAS: " + fails);
        System.exit(fails == 0 ? 0 : 1);
    }
}
