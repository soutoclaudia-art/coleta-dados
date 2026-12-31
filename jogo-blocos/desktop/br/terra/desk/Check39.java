package br.terra.desk;

import br.terra.core.*;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.opengles.GLES20;

/** Testes da 3.9: corrente, cachoeira, gruta, mar, moveis, mergulho, animais, sombras e reflexo. */
public final class Check39 extends Harness {
    static Game g;
    static World w;
    static int bx, bz;
    static final int F = 40; // chao da area de teste

    static void at(double x, double y, double z) {
        g.p.x = bx + x; g.p.y = y; g.p.z = bz + z;
        g.p.vx = g.p.vy = g.p.vz = 0;
        g.p.diving = false; g.p.air = 15; g.p.health = 20; g.food = 20;
        g.fallStartTest();
    }

    static void look(double x, double y, double z) {
        double dx = bx + x - g.p.x, dy = y - g.eyeY(), dz = bz + z - g.p.z;
        g.p.yaw = (float) Math.atan2(-dx, -dz);
        g.pitch = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
    }

    static void use(double x, double y, double z) {
        look(x, y, z);
        run(20);
        pad(D1, Ui.AK_L2);
        run(4);
    }

    static void hold(int id, int n) {
        g.inv.id[g.selected] = id; g.inv.count[g.selected] = id == 0 ? 0 : n; g.inv.dmg[g.selected] = 0;
    }

    static int b(int x, int y, int z) { return w.get(bx + x, y, bz + z); }
    static void s(int x, int y, int z, int id) { w.set(bx + x, y, bz + z, id); }

    /** Area plana limpa, com ceu aberto. */
    static void clear() {
        for (int x = -14; x <= 14; x++) for (int z = -14; z <= 14; z++) for (int y = F - 4; y < F + 14; y++)
            s(x, y, z, y > F ? 0 : y == F ? Blocks.GRASS : Blocks.STONE);
        settle();
        g.mobs.clear(); g.drops.clear();
    }

    static void settle() { for (int i = 0; i < 400 && w.flowPending() > 0; i++) w.flowTick(5000); }

    static long luma() {
        frame();
        ByteBuffer px = ByteBuffer.allocateDirect(W * H * 4).order(ByteOrder.nativeOrder());
        GLES20.glReadPixels(0, 0, W, H, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, px);
        long t = 0;
        for (int y = H / 4; y < H * 3 / 4; y++) for (int x = W / 4; x < W * 3 / 4; x++) {
            int i = (y * W + x) * 4;
            t += (px.get(i) & 255) + (px.get(i + 1) & 255) + (px.get(i + 2) & 255);
        }
        return t;
    }

    static int cnt(int item) {
        int n = 0;
        for (int i = 0; i < g.inv.size(); i++) if (g.inv.id[i] == item) n += g.inv.count[i];
        return n;
    }

    static int count(int type) {
        int n = 0;
        for (Mob m : g.mobs) if (m.type == type) n++;
        return n;
    }

    static Mob add(int type, double x, double y, double z) {
        Mob m = new Mob(type, bx + x, y, bz + z);
        g.mobs.add(m);
        return m;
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
        g.time = Game.DAY_LENGTH * 0.25;
        g.difficulty = 0;
        bx = (int) Math.floor(g.p.x); bz = (int) Math.floor(g.p.z);
        clear();
        at(0.5, F + 1, 8.5);
        pad(D1, Ui.AK_R1);
        run(30);

        // ---- agua corrente
        s(0, F + 1, 0, Blocks.WATER);
        settle();
        expect(b(1, F + 1, 0) == Blocks.FLOW && w.meta(bx + 1, F + 1, bz) == 1, "agua corre para o lado");
        expect(b(5, F + 1, 0) == Blocks.FLOW && b(6, F + 1, 0) == 0, "para depois de 5 blocos");
        s(0, F + 1, 0, 0);
        settle();
        int left = 0;
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) if (b(x, F + 1, z) != 0) left++;
        expect(left == 0, "sem a fonte a agua seca (" + left + " sobraram)");
        // queda de um pilar de 6
        for (int y = F + 1; y <= F + 6; y++) s(0, y, 0, Blocks.STONE);
        s(0, F + 7, 0, Blocks.WATER);
        settle();
        expect(b(1, F + 7, 0) == Blocks.FLOW && b(1, F + 3, 0) == Blocks.FLOW && w.meta(bx + 1, F + 3, bz) >= 8, "agua cai em cachoeira");
        expect(b(2, F + 1, 0) == Blocks.FLOW && b(3, F + 5, 0) == 0, "espalha so no pe da queda");
        look(0, F + 4, 0);
        run(90);
        shot("g0_cachoeira");
        // correnteza empurra
        s(0, F + 7, 0, 0);
        settle();
        clear();
        for (int x = -7; x <= 7; x++) { s(x, F + 1, -1, Blocks.STONE); s(x, F + 1, 1, Blocks.STONE); }
        s(-6, F + 1, 0, Blocks.STONE); s(-5, F + 1, 0, Blocks.WATER);
        settle();
        at(-3.5, F + 1, 0.5);
        double x0 = g.p.x;
        run(60);
        expect(g.p.x > x0 + 1, "correnteza empurra o jogador (" + (g.p.x - x0) + ")");
        at(0.5, F + 1, 8.5);
        g.dropForTest(Items.STICK, 1, bx - 3.5, F + 1.3, bz + 0.5);
        Drop dr = g.drops.get(g.drops.size() - 1);
        dr.vx = dr.vz = 0;
        x0 = dr.x;
        run(60);
        expect(dr.x > x0 + 0.6, "correnteza leva o item (" + (dr.x - x0) + ")");
        // lava encostada na corrente
        clear();
        s(3, F + 1, 0, Blocks.LAVA);
        s(0, F + 1, 0, Blocks.WATER);
        settle();
        expect(b(3, F + 1, 0) != Blocks.LAVA && b(3, F + 1, 0) != Blocks.FLOW, "corrente apaga a lava");
        // balde pega so a fonte, e quebrar bloco na beira do lago nao cria agua sem fim
        clear();
        s(0, F, 0, Blocks.WATER); settle();
        g.removeTest(bx + 1, F, bz, false); settle();
        expect(b(1, F, 0) == Blocks.FLOW || b(1, F, 0) == Blocks.WATER, "buraco ao lado da agua enche");
        // salvar no meio: arquivo aceita a corrente
        clear();

        // ---- mundo: grutas e cachoeiras naturais
        int gr = 0, fx = 0, fz = 0, falls = 0, scan = 0;
        for (int cx = -60; cx <= 60; cx++) for (int cz = -60; cz <= 60; cz++)
            if (w.gen.hasGrotto(cx, cz)) { if (gr == 0 || Math.hypot(cx, cz) < Math.hypot(fx, fz)) { fx = cx; fz = cz; } gr++; }
        int wx = 0, wy = 0, wz = 0;
        for (int cx = -26; cx <= 26; cx++) for (int cz = -26; cz <= 26; cz++) {
            Chunk c = new Chunk(cx, cz);
            w.gen.generate(c);
            scan++;
            boolean f = false;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 20; y < Chunk.H; y++)
                if (c.get(x, y, z) == Blocks.FLOW && !f) { f = true; wx = cx * 16 + x; wy = y; wz = cz * 16 + z; }
            if (f) falls++;
        }
        System.out.println("grutas em 121x121 chunks: " + gr + " (perto: " + fx + "," + fz + "); cachoeiras em " + scan + " chunks: " + falls);
        expect(gr > 5, "existem grutas submersas");
        expect(falls > 1, "existem cachoeiras naturais");

        // ---- moveis
        at(0.5, F + 1, 3.5);
        s(0, F + 1, 0, Blocks.CHAIR);
        hold(0, 0);
        use(0.5, F + 1.5, 0.5);
        expect(g.p.seated, "usar a cadeira senta");
        run(60);
        expect(g.p.seated && Math.abs(g.p.x - bx - 0.5) < 0.01, "continua sentado");
        g.thirdPerson = true;
        g.p.yaw += 2.2f; run(3);
        shot("g1_sentado");
        g.thirdPerson = false;
        pad(D1, Ui.AK_A);
        run(60);
        expect(!g.p.seated && g.p.onGround && g.p.y < F + 1.7, "pular levanta (y " + (g.p.y - F) + ")");
        g.p.seated = true; g.p.seatX = bx; g.p.seatY = F + 1; g.p.seatZ = bz;
        s(0, F + 1, 0, 0);
        run(5);
        expect(!g.p.seated, "cadeira quebrada: levanta");
        s(0, F + 1, 0, Blocks.WARDROBE);
        at(0.5, F + 1, 3.5);
        use(0.5, F + 1.5, 0.5);
        expect(g.openUi == Game.UI_CHEST && g.openContainer != null && g.openContainer.inv.size() == 27, "armario abre com 27 espacos");
        run(3);
        shot("g2_armario");
        Container ct = g.openContainer;
        if (ct == null) throw new RuntimeException("armario nao abriu");
        ct.inv.id[0] = Items.MASK; ct.inv.count[0] = 1;
        ct.inv.id[3] = Items.FLIPPERS; ct.inv.count[3] = 1;
        pad(D1, Ui.AK_B);
        run(10);
        ui.onPadButton(D1, Ui.AK_B, true);
        run(10);
        pad(D1, Ui.AK_L2);
        run(5);
        ui.onPadButton(D1, Ui.AK_B, false);
        expect(g.wears(Items.MASK) && g.wears(Items.FLIPPERS) && ct.inv.id[0] == 0, "agachado no armario troca a roupa");
        g.thirdPerson = true;
        g.p.yaw += Math.PI;
        run(5);
        shot("g3_equipamento");
        g.p.yaw += 2.4f; run(3);
        shot("g3b_equipamento");
        g.thirdPerson = false;
        g.p.yaw -= 1.2f;
        pad(D1, Ui.AK_X);
        run(20);
        shot("g3c_mochila");
        pad(D1, Ui.AK_B);
        run(5);
        // decoracao
        for (int k = 0; k < 4; k++) w.set(bx - 4 + k * 2, F + 1, bz - 2, Blocks.CHAIR, k);
        s(-3, F + 1, 0, Blocks.DINING); s(-2, F + 1, 0, Blocks.DINING); w.set(bx + 3, F + 1, bz, Blocks.WARDROBE, 2);
        at(0.5, F + 1, 4.5); look(0, F + 1, -1);
        run(40);
        shot("g4_moveis");

        // ---- animais de estimacao
        clear();
        at(0.5, F + 1, 0.5);
        for (int type : new int[]{Mob.DOG, Mob.CAT, Mob.PARROT}) {
            g.mobs.clear(); g.drops.clear();
            for (int i = 0; i < g.inv.size(); i++) if (g.inv.id[i] == Items.STICK) g.inv.clearSlot(i);
            Mob m = add(type, 2.5, F + 1, 0.5);
            m.tamed = true; m.owner = 0;
            hold(0, 0);
            g.useOnMobTest(m, 0);
            boolean stay = m.sitting && !m.fetch;
            g.useOnMobTest(m, 0);
            boolean get = !m.sitting && m.fetch;
            expect(stay && get, "tipo " + type + ": ficar, depois buscar");
            Drop d = new Drop(Items.STICK, 3, 0, bx + 9.5, F + 1.2, bz + 0.5);
            g.drops.add(d);
            boolean carried = false;
            for (int i = 0; i < 1500 && cnt(Items.STICK) < 3; i++) {
                frame();
                if (m.carry != null && !carried) { carried = true; look(m.x - bx, m.y + 0.3, m.z - bz); shot("g5_busca_" + type); }
            }
            expect(carried && cnt(Items.STICK) == 3, "tipo " + type + ": busca e entrega (" + cnt(Items.STICK) + ")");
            g.useOnMobTest(m, 0);
            expect(!m.sitting && !m.fetch, "tipo " + type + ": volta a seguir");
        }

        // ---- mar
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) for (int y = F - 3; y <= F; y++)
            s(x, y, z, Blocks.STONE);
        for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) for (int y = F + 1; y <= F + 9; y++)
            s(x, y, z, Math.max(Math.abs(x), Math.abs(z)) == 11 ? Blocks.GLASS : Blocks.WATER);
        for (int k = 0; k < 14; k++) s(-9 + (k * 5) % 19, F + 1, -9 + (k * 7) % 19, k % 3 == 0 ? Blocks.KELP : Blocks.CORAL + k % 3);
        settle();
        g.mobs.clear(); g.drops.clear();
        g.inv.clearSlot(Inventory.ARMOR0); g.inv.clearSlot(Inventory.ARMOR0 + 3);
        at(0.5, F + 4, 8.5); run(2); g.p.diving = true;
        look(0, F + 4, 0);
        Mob lead = add(Mob.FISH, 0.5, F + 4.5, 0.5);
        g.shoal(lead);
        add(Mob.RAY, 2.5, F + 3, 3.5).yaw = 0.6f;
        add(Mob.JELLY, -2.5, F + 4, 4.5);
        int n0 = count(Mob.FISH);
        expect(n0 >= 4 && lead.color >= 3, "cardume da mesma cor (" + n0 + ")");
        run(20);
        g.p.diving = true;
        shot("g6_mar_sem_mascara");
        g.inv.id[Inventory.ARMOR0] = Items.MASK; g.inv.count[Inventory.ARMOR0] = 1;
        shot("g7_mar_com_mascara");
        for (int i = 0; i < 40; i++) { g.p.air = 15; g.p.x = lead.x + 2.2; g.p.y = lead.y - 1; g.p.z = lead.z + 1; g.p.diving = true; look(lead.x - bx, lead.y, lead.z - bz); frame(); }
        shot("g7b_cardume");
        at(0.5, F + 4, 8.5); run(2); g.p.diving = true;
        for (int i = 0; i < 600; i++) { g.p.air = 15; g.p.y = F + 4; g.p.diving = true; frame(); }
        double sp = 0; int in = 0;
        for (Mob m : g.mobs) if (m.type == Mob.FISH && m.color == lead.color) {
            sp = Math.max(sp, Math.hypot(m.x - lead.x, m.z - lead.z));
            if (Blocks.wet(w.get((int) Math.floor(m.x), (int) Math.floor(m.y + 0.2), (int) Math.floor(m.z)))) in++;
        }
        expect(sp < 6 && in >= n0, "cardume continua junto e na agua (maior distancia " + sp + ")");
        expect(g.maxAir() >= 25, "mascara da mais ar");
        // nadadeiras
        double[] dist = new double[2];
        for (int k = 0; k < 2; k++) {
            g.mobs.clear();
            if (k == 1) { g.inv.id[Inventory.ARMOR0 + 3] = Items.FLIPPERS; g.inv.count[Inventory.ARMOR0 + 3] = 1; }
            at(0.5, F + 5, 9.5); run(2); g.p.diving = true; g.p.yaw = 0; g.pitch = 0;
            double z0 = g.p.z;
            ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
            run(60);
            ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
            dist[k] = z0 - g.p.z;
        }
        expect(dist[1] > dist[0] * 1.3, "nadadeiras: " + dist[0] + " -> " + dist[1]);
        // agua-viva
        at(0.5, F + 4, 0.5); run(2); g.p.diving = true;
        Mob j = add(Mob.JELLY, 0.7, F + 4.3, 0.6);
        float h = g.p.health;
        for (int i = 0; i < 30; i++) { g.p.diving = true; g.p.air = 15; frame(); }
        expect(g.p.health < h && g.p.health > h - 3, "agua-viva queima de leve (" + h + " -> " + g.p.health + ")");
        // caranguejo
        clear();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) s(x, F, z, Blocks.SAND);
        settle();
        at(0.5, F + 1, 3.0);
        Mob cr = add(Mob.CRAB, 0.5, F + 1, 0.5);
        cr.yaw = (float) (Math.PI / 2);
        look(0.5, F + 1, 0.5);
        run(20);
        shot("g8_caranguejo");
        g.drops.clear();
        g.attackTest(cr, 50);
        run(3);
        boolean meat = cnt(Items.CRAB_RAW) > 0 || g.food > 20;
        for (Drop d : g.drops) if (d.item == Items.CRAB_RAW) meat = true;
        expect(meat, "caranguejo solta carne");

        // ---- sombra do sol
        clear();
        for (int y = F + 1; y <= F + 6; y++) for (int x = -2; x <= 2; x++) s(x, y, 0, Blocks.PLANKS);
        at(0.5, F + 1, 9.5);
        g.time = Game.DAY_LENGTH * 0.12;
        long[] lu = new long[3];
        for (int k = 0; k < 3; k++) {
            Mesher.shadows = k;
            r.requestRemesh();
            at(6.5, F + 5, -9.5); g.flying = true;
            look(0, F, -2);
            run(k == 2 ? 700 : 200);
            at(6.5, F + 5, -9.5);
            look(0, F, -2);
            lu[k] = luma();
            shot("g9_sombra_" + k);
        }
        System.out.println("luz: sem sombra " + lu[0] + ", fixa " + lu[1] + ", segue " + lu[2]);
        expect(lu[0] != lu[1] && lu[1] != lu[2], "sombra muda a imagem e acompanha o sol");
        Mesher.shadows = 1;
        r.requestRemesh();

        // ---- reflexo
        clear();
        for (int x = -13; x <= 13; x++) for (int z = -13; z <= 13; z++) s(x, F, z, Blocks.WATER);
        settle();
        g.flying = true;
        g.time = Game.DAY_LENGTH * 0.62;
        at(9.5, F + 1.2, 0.5);
        look(-12, F + 1.5, -5);
        run(150);
        at(9.5, F + 1.2, 0.5);
        long full = luma();
        shot("h0_reflexo_por_do_sol");
        Renderer.fancy = false;
        long light = luma();
        shot("h1_graficos_leves");
        Renderer.fancy = true;
        expect(full != light, "reflexo ligado so nos graficos completos");
        g.time = Game.DAY_LENGTH * 0.85;
        run(30);
        at(9.5, F + 1.2, 0.5);
        shot("h2_reflexo_noite");

        // ---- estruturas do mundo na tela
        g.time = Game.DAY_LENGTH * 0.25;
        g.flying = true; g.p.x = wx + 9.5; g.p.y = wy + 4; g.p.z = wz + 7.5;
        run(300);
        g.p.x = wx + 9.5; g.p.y = wy + 4; g.p.z = wz + 7.5;
        bx = bz = 0;
        look(wx + 0.5, wy + 2, wz + 0.5);
        run(20);
        shot("h3_cachoeira_natural");
        g.p.x = fx * 16 + 9.5; g.p.y = WorldGen.GROTTO_WATER + 0.4; g.p.z = fz * 16 + 8.5;
        run(200);
        g.p.x = fx * 16 + 9.5; g.p.y = WorldGen.GROTTO_WATER - 0.6; g.p.z = fz * 16 + 8.5;
        g.p.vy = 0;
        look(fx * 16 + 3.5, WorldGen.GROTTO_WATER + 1, fz * 16 + 8.5);
        frame();
        expect(!g.headInWater(), "gruta tem bolsao de ar");
        shot("h4_gruta");
        expect(w.get(fx * 16 + 3, WorldGen.GROTTO_WATER + 1, fz * 16 + 8) == Blocks.CHEST, "bau na gruta");
        // o caminho do mar ate a sala e continuo
        boolean path = true;
        for (int y = 5; y <= WorldGen.SEA; y++) if (!Blocks.wet(w.get(fx * 16 + 13, y, fz * 16 + 7))) path = false;
        for (int x = 9; x <= 13; x++) if (!Blocks.wet(w.get(fx * 16 + x, 5, fz * 16 + 7))) path = false;
        expect(path, "poco liga o mar a gruta");
        g.world.set(wx + 1, wy, wz, w.get(wx + 1, wy, wz)); // nada muda: nada acorda
        run(120);
        expect(w.flowPending() < 200, "corrente nao fica trabalhando sem parar (" + w.flowPending() + ")");

        // ---- salvar e carregar
        g.flying = false;
        g.mobs.clear();
        Mob dog = new Mob(Mob.DOG, g.p.x, g.p.y, g.p.z);
        dog.tamed = true; dog.owner = 0; dog.fetch = true;
        dog.carry = new Drop(Items.DIAMOND, 2, 0, dog.x, dog.y, dog.z);
        g.mobs.add(dog);
        int di = cnt(Items.DIAMOND);
        g.save();
        expect(cnt(Items.DIAMOND) == di + 2, "salvar entrega o que o animal trazia");
        g.save();
        check("fim");
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(0);
    }
}
