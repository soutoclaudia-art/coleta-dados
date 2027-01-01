package br.terra.desk;

import br.terra.core.*;
import java.io.File;

/** Testes da 4.4: lugares novos, submarino, chefe do vulcao, parque, panelao, lojinha, museu, musica, profissoes, guia e recordes. */
public final class Check44 extends Check43 {
    static int vx, vz, vb;

    static int[] find(String what, int skip) throws Exception {
        java.lang.reflect.Method m = WorldGen.class.getMethod(what, int.class, int.class);
        for (int q = 0; q < 110; q++) for (int cz = -q; cz <= q; cz++) for (int cx = -q; cx <= q; cx++) {
            if (Math.max(Math.abs(cx), Math.abs(cz)) != q) continue;
            int px = (bx >> 4) + cx, pz = (bz >> 4) + cz;
            if ((Boolean) m.invoke(w.gen, px, pz) && skip-- <= 0) return new int[]{px, pz};
        }
        return null;
    }

    static void stand(double x, double y, double z) {
        g.p.x = x; g.p.y = y; g.p.z = z; g.p.vx = g.p.vy = g.p.vz = 0; g.p.health = 20; g.food = 20;
        g.fallStartTest();
    }

    /** Mira e usa num ponto do mundo. */
    static void tap(double x, double y, double z) {
        faceTo(x, y, z);
        run(20);
        faceTo(x, y, z);
        run(2);
        pad(D1, Ui.AK_L2);
        run(4);
    }

    static boolean list(String s) {
        boolean ok = ui.point(s);
        expect(ok, "lista tem " + s);
        key(Ui.K_OK, false);
        return ok;
    }

    static int placeOn(int id, int x, int z) {
        put(id, x, F + 1, z);
        return b(x, F + 1, z);
    }

    static void leave() {
        for (int i = 0; i < 6 && ui.state != Ui.PLAY; i++) pad(D1, Ui.AK_B);
    }

    static void volcano() throws Exception {
        int[] c = find("hasVolcano", 0);
        expect(c != null, "existe vulcão");
        if (c == null) return;
        int[] v = w.gen.volcanoNear(c[0] * 16 + 8, c[1] * 16 + 8);
        vx = v[0]; vz = v[1]; vb = v[2];
        System.out.println("  vulcao a " + (int) Math.hypot(vx - bx, vz - bz) + " blocos");
        goTo(vx + 0.5, 62, vz + 62.5);

        for (int i = 0; i < 400; i++) { stand(vx + 14.5, 52, vz + 46.5); faceTo(vx, 44, vz); frame(); }
        shot("v_fora");
        // tunel: do lado de fora ate o salao, andando
        int y0 = vb + 1;
        stand(vx + 0.5, y0 + 0.05, vz + 30 + 4.5);
        run(30);
        expect(Math.abs(g.p.y - y0) < 1.1, "boca do túnel no chão (" + g.p.y + " x " + y0 + ")");
        g.p.yaw = 0; g.pitch = 0;
        ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
        for (int i = 0; i < 700 && g.p.z > vz + 5; i++) { g.p.yaw = 0; frame(); }
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        expect(g.p.z < vz + 6 && g.p.health > 15, "túnel leva ao salão (z " + (g.p.z - vz) + ", vida " + g.p.health + ")");
        run(40);
        expect(g.musicPlace() == 11, "música do vulcão");
        stand(vx + 0.5, y0 + 0.05, vz + 8.5); faceTo(vx + 0.5, y0 + 2, vz - 3); run(60);
        shot("v_salao");
        expect(w.get(vx, y0, vz) == Blocks.VOLC_CORE && w.get(vx - 6, y0, vz - 7) == Blocks.VOLC_GEM && w.get(vx + 6, y0, vz - 7) == Blocks.VOLC_GEM, "coração e cristais no lugar");
        expect(w.get(vx - 21, y0, vz) == Blocks.CHEST && w.get(vx + 21, y0, vz) == Blocks.CHEST, "baús nas salas de cristal");
        stand(vx - 16.5, y0 + 0.05, vz + 0.5); faceTo(vx - 20, y0 + 1, vz); run(50);
        shot("v_cristal");
        expect(w.get(vx - 13, y0, vz) == 0 && w.get(vx - 13, y0 + 1, vz) == 0 && w.get(vx + 13, y0, vz) == 0, "passagem para as salas");
        // chefe
        g.difficulty = 0;
        stand(vx + 0.5, y0 + 0.05, vz + 2.8);
        hold(0, 0);
        tap(vx + 0.5, y0 + 0.5, vz + 0.5);
        expect(mob(Mob.MAGMA) == null, "pacífico não acorda o Titã");
        g.difficulty = 1;
        tap(vx + 0.5, y0 + 0.5, vz + 0.5);
        Mob t = mob(Mob.MAGMA);
        expect(t != null, "Titã acorda");
        if (t == null) return;
        expect(g.musicPlace() == 12, "música de chefe");
        float h0 = t.health;
        for (int i = 0; i < 40; i++) { stand(vx + 0.5, y0 + 0.05, vz + 7.5); faceTo(t.x, t.y + 1.8, t.z); frame(); }
        shot("v_tita");
        int fire = 0, hurt = 0;
        for (int i = 0; i < 900; i++) {
            faceTo(t.x, t.y + 1.5, t.z);
            if (i % 60 == 0) { if (g.p.health < 20) hurt++; stand(vx + 0.5, y0 + 0.05, vz + 8.5); }
            frame();
            for (Arrow a : g.arrows) if (a.kind == 6) fire++;
        }
        expect(fire > 0 && hurt > 0, "Titã ataca (bolas " + fire + ", acertos " + hurt + ")");
        expect(Math.hypot(t.x - vx, t.z - vz) < 10, "Titã fica no salão");
        float was = t.health;
        g.attackTest(t, 10);
        float hot = was - t.health;
        stand(vx - 5.5, y0 + 0.05, vz - 4.5);
        tap(vx - 5.5, y0 + 0.5, vz - 6.5);
        expect(t.rise > 0, "cristal esfria o Titã");
        for (int i = 0; i < 20; i++) { stand(vx - 4.5, y0 + 0.05, vz + 4.5); faceTo(t.x, t.y + 1.3, t.z); frame(); }
        shot("v_frio");
        t.hurtTime = 0; was = t.health;
        g.attackTest(t, 10);
        expect(was - t.health > hot * 5, "frio leva muito mais dano (" + hot + " x " + (was - t.health) + ")");
        t.health = 1; t.hurtTime = 0;
        g.attackTest(t, 10);
        run(30);
        expect(mob(Mob.MAGMA) == null && w.get(vx, y0, vz) == Blocks.CHEST, "Titã vencido deixa o baú");
        stand(vx + 0.5, y0 + 0.05, vz + 2.8);
        Container ct = g.containers.get(Game.key(vx, y0, vz));
        expect(ct != null && ct.inv.total(Blocks.TROPHY_VOLC) == 1 && ct.inv.total(Items.EMBER_ROD) == 1, "troféu e cajado no baú");
        // cajado
        g.mobs.clear();
        Mob z = new Mob(Mob.SHADOW, vx + 0.5, y0 + 0.1, vz - 4.5);
        g.mobs.add(z);
        stand(vx + 0.5, y0 + 0.05, vz + 6.5);
        hold(Items.EMBER_ROD, 1);
        float zh = z.health;
        for (int k = 0; k < 4; k++) { faceTo(z.x, z.y + 0.9, z.z); pad(D1, Ui.AK_L2); for (int i = 0; i < 50; i++) { faceTo(z.x, z.y + 1, z.z); frame(); } }
        expect(z.health < zh, "cajado de brasa acerta monstros");
        g.mobs.clear();
    }

    static void isle() throws Exception {
        int[] c = find("hasIsle", 0);
        expect(c != null, "existe ilha do céu");
        if (c == null) return;
        double x = c[0] * 16 + 8.5, z = c[1] * 16 + 8.5;
        goTo(x + 2, 55.1, z + 2);
        run(300);
        expect(g.p.y > 54 && g.p.onGround, "de pé na ilha (y " + g.p.y + ")");
        expect(g.musicPlace() == 10, "música do céu");
        expect(count(Mob.SKYLING) > 0, "nuvelinas na ilha: " + count(Mob.SKYLING));
        Mob m = mob(Mob.SKYLING);
        if (m != null) {
            hold(Items.APPLE, 3);
            stand(x + 2, 55.05, z + 2);
            m.x = x + 2; m.y = 56; m.z = z + 0.3; m.yaw = 3.14f; m.walking = false; m.aiTimer = 3;
            faceTo(m.x, m.y + 0.4, m.z); run(2); shot("i_nuvelina");
            m.x = x + 2; m.y = 56; m.z = z + 0.3;
            faceTo(m.x, m.y + 0.4, m.z); run(1);
            pad(D1, Ui.AK_L2); run(100);
            expect(cnt(Items.APPLE) == 2 && cnt(Items.SKY_FEATHER) + ground(Items.SKY_FEATHER) >= 1, "nuvelina come e dá pena");
        }
        stand(x + 1, 55.05, z + 2.5);
        hold(0, 0);
        tap(c[0] * 16 + 9.5, 55.5, z);
        Container ct = g.containers.get(Game.key(c[0] * 16 + 9, 55, c[1] * 16 + 8));
        expect(ui.state == Ui.CONTAINER && ct != null && ct.inv.total(Items.SKY_FEATHER) >= 2, "baú da ilha");
        leave();
        hold(Items.SKY_FEATHER, 2);
        g.mobs.clear(); g.p.yaw = 2.5f; g.pitch = 0.8f; run(25);
        pad(D1, Ui.AK_L2);
        run(5);
        expect(g.p.featherT > 20 && cnt(Items.SKY_FEATHER) >= 1, "pena do céu vale");
        float h = g.p.health;
        g.p.x = x + 14; g.p.vy = 0;
        for (int i = 0; i < 300 && !(g.p.onGround && i > 20); i++) { g.p.featherT = 20; frame(); }
        expect(g.p.y < 50 && g.p.health >= h - 0.1f, "cai da ilha sem se machucar (y " + g.p.y + ", vida " + g.p.health + ")");
        for (int i = 0; i < 200; i++) { stand(x + 17, 51, z + 20); g.p.yaw = 0.7f; g.pitch = 0.12f; frame(); }
        shot("i_ilha");
    }

    static void sea() throws Exception {
        int[] c = find("hasSeaRuin", 0);
        expect(c != null, "existe ruína do mar");
        if (c == null) return;
        int x = c[0] * 16 + 8, z = c[1] * 16 + 8, b = w.gen.structBase(c[0], c[1]);
        goTo(x + 0.5, WorldGen.SEA + 1.2, z + 0.5);
        run(200);
        g.mobs.clear();
        for (int y = b + 1; y <= WorldGen.SEA; y++) expect(w.get(x, y, z) == Blocks.WATER || y > b + 4, "água sobre a ruína y" + y);
        for (int k = 0; k < 12; k++) w.set(x + 5, WorldGen.SEA + 1, z - 2 + k % 4, 0);
        hold(Items.SUBMARINE, 1);
        stand(x + 0.5, WorldGen.SEA + 1.1, z + 0.5); g.pitch = -1.2f;
        for (int i = 0; i < 3 && mob(Mob.SUBMARINE) == null; i++) { g.p.y = WorldGen.SEA + 1.1; g.p.vy = 0; pad(D1, Ui.AK_L2); run(3); }
        Mob s = mob(Mob.SUBMARINE);
        expect(s != null && cnt(Items.SUBMARINE) == 0, "submarino vai para a água");
        if (s == null) return;
        g.p.x = s.x; g.p.z = s.z + 2; g.p.y = s.y + 0.4;
        tap(s.x, s.y + 0.5, s.z);
        expect(s.rider == 0, "entra no submarino");
        double y0 = s.y;
        ui.onPadButton(D1, Ui.AK_B, true); run(50); ui.onPadButton(D1, Ui.AK_B, false); run(10);
        expect(s.y < y0 - 1.5 && s.rider == 0, "agachar desce (" + (s.y - y0) + ")");
        float air = g.p.air, hp = g.p.health;
        g.pitch = -0.2f; run(60); shot("m_dentro");
        run(1200);
        expect(g.headInWater() && g.p.air >= air - 0.5f && g.p.health >= hp, "no submarino não falta ar (" + g.p.air + ")");
        g.p.yaw = 1; double sx = s.x, sz = s.z;
        ui.onAxes(D1, 0, -1, 0, 0, 0, 0); run(50); ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        expect(Math.hypot(s.x - sx, s.z - sz) > 2, "submarino anda " + Math.hypot(s.x - sx, s.z - sz));
        s.x = x + 0.5; s.z = z + 0.5; s.y = b + 2.2; s.vx = s.vy = s.vz = 0; run(5); y0 = s.y;
        ui.onPadButton(D1, Ui.AK_A, true); run(40); ui.onPadButton(D1, Ui.AK_A, false);
        expect(s.y > y0 + 1, "pular sobe " + (s.y - y0));
        pad(D1, Ui.AK_L2); run(3);
        expect(s.rider != 0, "usar sai do submarino");
        for (int i = 0; i < 90; i++) { stand(x + 0.5, b + 3.5, z + 6.5); g.p.air = 15; g.p.yaw = 0; g.pitch = -0.15f; s.x = x + 2.5; s.y = b + 4; s.z = z + 0.5; s.yaw = 0.9f; frame(); }
        shot("m_ruina");
        g.mobs.clear();
        g.p.air = 15; g.p.diving = true;
        stand(x - 0.5, b + 2, z + 1.5); g.p.diving = true; hold(0, 0);
        for (int i = 0; i < 20; i++) { stand(x - 0.5, b + 1.3, z + 1.7); faceTo(x - 0.5, b + 1.5, z - 0.5); frame(); }
        pad(D1, Ui.AK_L2); run(3);
        Container ct = g.containers.get(Game.key(x - 1, b + 1, z - 1));
        int fo = 0;
        if (ct != null) for (int i = 0; i < 9; i++) fo += ct.inv.total(Items.FOSSIL + i);
        expect(fo >= 1, "baú da ruína tem fóssil (estado " + ui.state + ", pos " + (g.p.x - x) + " " + (g.p.y - b) + " " + (g.p.z - z) + ", base " + b + ", bloco " + w.get(x - 1, b + 1, z - 1) + ")");
        leave();
    }

    static void park() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        expect(placeOn(Blocks.TRAMPOLINE, 3, 0) == Blocks.TRAMPOLINE, "põe trampolim");
        at(3.5, F + 5, 0.5); g.p.onGround = false;
        double top = 0;
        ui.onPadButton(D1, Ui.AK_A, true);
        for (int i = 0; i < 500; i++) { g.p.x = bx + 3.5; g.p.z = bz + 0.5; frame(); top = Math.max(top, g.p.y); }
        ui.onPadButton(D1, Ui.AK_A, false);
        expect(top > F + 8 && g.p.health > 19, "trampolim sobe cada vez mais (" + (top - F) + " blocos, vida " + g.p.health + ")");
        expect(g.records.who(Records.BOUNCE, 0) != null, "recorde do trampolim: " + g.records.value(Records.BOUNCE, 0));
        // escorregador em escada
        clear();
        for (int i = 0; i < 5; i++) { for (int y = F + 1; y < F + 5 - i; y++) s(-8 + i, y, 4, Blocks.PLANKS); w.set(bx - 8 + i, F + 5 - i, bz + 4, Blocks.SLIDE, 3); }
        boolean slid = false;
        for (int f = 0; f < 4 && !slid; f++) {
            for (int i = 0; i < 5; i++) w.set(bx - 8 + i, F + 5 - i, bz + 4, Blocks.SLIDE, f);
            at(-7.5, F + 6.1, 4.5);
            run(110);
            System.out.println("  escorregador f" + f + " x " + (g.p.x - bx) + " y " + (g.p.y - F) + " vida " + g.p.health);
            slid = g.p.x > bx - 3.2 && g.p.y < F + 2 && g.p.health > 19;
        }
        expect(slid, "escorregador leva até embaixo");
        // tirolesa
        clear();
        for (int y = F + 1; y <= F + 6; y++) s(-10, y, -8, Blocks.PLANKS);
        for (int x = -11; x <= -9; x++) for (int z = -9; z <= -7; z++) s(x, F + 6, z, Blocks.PLANKS);
        w.set(bx - 10, F + 7, bz - 8, Blocks.ZIP_POST, 0);
        w.set(bx + 10, F + 1, bz + 6, Blocks.ZIP_POST, 0);
        hold(0, 0);
        at(-8.7, F + 7.05, -7.5); tap(bx - 9.5, F + 8, bz - 7.5);
        at(10.5, F + 1.05, 8.5); tap(bx + 10.5, F + 2, bz + 6.5);
        expect(g.park.zips.size() == 1, "cabo esticado");
        at(-8.7, F + 7.05, -7.5); tap(bx - 9.5, F + 8, bz - 7.5);
        expect(g.park.ride[0] == 1, "na tirolesa");
        run(50); look(10.5, F + 3, 6.5); run(2); shot("p_tirolesa");
        run(260);
        expect(g.park.ride[0] == 0 && g.p.x > bx + 8 && g.p.health > 19, "chega do outro lado (" + (g.p.x - bx) + ")");
        // roda
        w.set(bx, F + 1, bz - 2, Blocks.WHEEL, 0);
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.6, bz - 1.5); tap(bx + 0.5, F + 1.6, bz - 1.5);
        expect(g.park.ride[0] == 2 && g.park.wheels.size() == 1, "na roda-gigante");
        double lo = 99, hi = 0;
        for (int i = 0; i < 1300; i++) { frame(); lo = Math.min(lo, g.p.y); hi = Math.max(hi, g.p.y); if (i == 500) { g.p.yaw = 2.2f; g.pitch = -0.3f; } }
        expect(hi - lo > 8 && g.p.health > 19, "roda dá a volta (" + lo + " a " + hi + ")");
        shot("p_roda_dentro");
        ui.onPadButton(D1, Ui.AK_B, true); run(6); ui.onPadButton(D1, Ui.AK_B, false); run(20);
        expect(g.park.ride[0] == 0 && g.p.y < F + 2.2, "desce da roda no chão (" + g.p.y + ")");
        w.set(bx + 6, F + 1, bz + 1, Blocks.TRAMPOLINE, 0);
        at(8.5, F + 2.5, 12.5); look(-1, F + 5.5, -3); run(30); shot("p_parque");
        g.save();
        Game g2 = new Game(new File(data, "sobrevivencia"), Game.SURVIVAL, false);
        expect(g2.park.zips.size() == 1 && g2.park.wheels.size() == 1, "parque salvo");
        // quebrar o poste tira o cabo
        at(10.5, F + 1.05, 8.5);
        mode(true);
        look(10.5, F + 2, 6.5); run(20);
        for (int i = 0; i < 12 && b(10, F + 1, 6) != 0; i++) { look(10.5, F + 1.8, 6.5); pad(D1, Ui.AK_R2); run(12); }
        mode(false);
        expect(b(10, F + 1, 6) == 0 && g.park.zips.isEmpty(), "quebrar o poste solta o cabo");
    }

    static void home() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        g.inv.clear();
        // panelao
        w.set(bx, F + 1, bz - 2, Blocks.COOKPOT, 0);
        g.inv.id[20] = Items.APPLE; g.inv.count[20] = 3; g.inv.id[21] = Items.BUCKET_MILK; g.inv.count[21] = 1;
        hold(0, 0);
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.5, bz - 1.5);
        expect(ui.state == Ui.LIST && ui.listKindTest() == 14, "abre o panelão");
        list("+ Maçã"); list("+ Maçã"); list("+ Balde");
        run(3); shot("c_panela");
        list("Cozinhar!");
        expect(cnt(Items.DISH + 10) == 2 && cnt(Items.APPLE) == 1 && cnt(Items.BUCKET) == 1 && g.kitchen.knows(10), "vitamina pronta e balde devolvido");
        list("Caderno"); run(3); shot("c_caderno");
        leave();
        expect(ui.state == Ui.PLAY, "sai do panelão");
        hold(Items.DISH + 10, 2);
        g.food = 6; g.p.health = 10; g.pitch = 0.6f;
        ui.onPadButton(D1, Ui.AK_L2, true); run(150); ui.onPadButton(D1, Ui.AK_L2, false);
        expect(g.food > 10 && g.p.health >= 13, "come o prato (fome " + g.food + ", vida " + g.p.health + ")");
        // musica
        clear(); hold(0, 0);
        w.set(bx, F + 1, bz - 2, Blocks.PIANO, 0);
        w.set(bx + 2, F + 1, bz - 2, Blocks.DRUM, 0);
        at(1.5, F + 1.05, 1.5); tap(bx + 0.5, F + 1.5, bz - 1.5);
        expect(ui.state == Ui.JAM, "abre o piano");
        pad(D1, Ui.AK_L1);
        int[] tune = {Ui.AK_A, Ui.AK_X, Ui.AK_Y, Ui.AK_R1, Ui.AK_A};
        for (int k : tune) { pad(D1, k); run(10); }
        shot("j_piano");
        pad(D1, Ui.AK_L1);
        expect(!g.jam.recording && g.jam.len[0] == 5, "gravou 5 notas (" + g.jam.len[0] + ")");
        pad(D1, Ui.AK_R2); run(3);
        expect(g.jam.playing, "toca a música");
        pad(D1, Ui.AK_B); run(3);
        expect(ui.state == Ui.PLAY && g.jam.playing, "continua tocando ao sair");
        run(120);
        expect(!g.jam.playing, "a música termina");
        at(2.5, F + 1.05, 0.9); tap(bx + 2.5, F + 1.4, bz - 1.5);
        expect(ui.state == Ui.JAM && g.jam.inst == 1, "abre os tambores");
        leave();
        // museu
        clear();
        for (int k = 0; k < 3; k++) {
            w.set(bx - 3 + k * 3, F + 1, bz - 3, Blocks.PEDESTAL, 0);
            for (int q = 0; q < 3; q++) {
                hold(Items.FOSSIL + k * 3 + q, 1);
                at(-2.5 + k * 3, F + 1.05, -0.7); tap(bx - 2.5 + k * 3, F + 1.4, bz - 2.5);
            }
        }
        expect(g.shop.museum == 7 && cnt(Items.DIAMOND) == 5, "museu completo (" + g.shop.museum + ")");
        g.time = Game.DAY_LENGTH * 0.25;
        at(0.5, F + 1.6, 2.6); look(0.5, F + 2, -2.5); run(90); shot("u_museu");
        hold(0, 0);
        mode(true); at(-2.5, F + 1.05, -0.7);
        for (int i = 0; i < 14 && b(-3, F + 1, -3) != 0; i++) { look(-2.5, F + 1.4, -2.5); pad(D1, Ui.AK_R2); run(12); }
        mode(false); run(5);
        int got = 0;
        for (int q = 0; q < 3; q++) got += cnt(Items.FOSSIL + q) + ground(Items.FOSSIL + q);
        expect(got == 3, "quebrar o pedestal devolve os fósseis (" + got + ")");
    }

    static void shopTest() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        w.set(bx, F + 1, bz - 2, Blocks.TILL, 0);
        hold(0, 0);
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.5, bz - 1.5);
        expect(ui.state == Ui.CONTAINER, "abre o balcão");
        leave();
        Container ct = g.containers.get(Game.key(bx, F + 1, bz - 2));
        expect(ct != null, "balcão guarda itens");
        if (ct == null) return;
        ct.inv.add(Items.BREAD, 12);
        g.time = (Math.floor(g.time / Game.DAY_LENGTH) + 1.25) * Game.DAY_LENGTH;
        Mob v = add(Mob.VILLAGER, 4.5, F + 1, 3.5);
        add(Mob.VILLAGER, -4.5, F + 1, 3.5);
        at(0.5, F + 1.05, 7.5); look(0.5, F + 1.5, -1.5);
        int e = 0;
        for (int i = 0; i < 5400 && e == 0; i++) { frame(); e = ct.inv.total(Items.EMERALD); if (i == 500) shot("u_loja"); }
        expect(e > 0 && ct.inv.total(Items.BREAD) < 12, "morador compra (" + e + " esmeraldas, pães " + ct.inv.total(Items.BREAD) + ")");
        g.mobs.clear();
    }

    static void menus() throws Exception {
        at(0.5, F + 1.05, 4.5);
        menu("Profissões");
        run(3); shot("s_profissoes");
        list("Construtor");
        expect(g.skills.job[0] == Skills.BUILDER, "escolhe construtor");
        leave();
        int p0 = g.skills.points[0][1];
        placeOn(Blocks.PLANKS, 5, 5);
        expect(g.skills.points[0][1] == p0 + 1, "construir dá pontos");
        g.p.deathMark = false;
        g.addMark("Casa"); g.marks.get(g.marks.size() - 1).x += 60;
        menu("O que eu faço");
        run(3); shot("s_guia");
        list("Visite:");
        expect(ui.state == Ui.PLAY && g.guide.pin[0] != null, "guia fixa a seta");
        g.p.yaw = -1.57f; g.pitch = 0; run(3); shot("s_seta");
        menu("Opções"); ui.point("Jogo"); key(Ui.K_OK, false); list("Nome do jogador 1");
        expect(ui.state == Ui.SIGNKB, "teclado do nome");
        for (char c : "ANA".toCharArray()) { ui.cursorTest(c - 'A'); key(Ui.K_OK, false); }
        ui.cursorTest(42); key(Ui.K_OK, false);
        expect(Records.PLAYER[0].equals("ANA"), "nome guardado: " + Records.PLAYER[0]);
        leave();
        g.records.submit(Records.HORSE, 0, 41.5f); g.records.submit(Records.HORSE, 1, 39.2f); g.records.submit(Records.HORSE, 0, 38f);
        expect(g.records.who(0, 0).equals("ANA") && g.records.who(0, 1).equals("Jogador 2") && g.records.who(0, 2) == null, "recordes em ordem, um por nome");
        menu("Livro"); ui.bookTest(Album.PAGE.length); run(3); shot("s_recordes");
        leave();
        for (String s : new String[]{"Ilha do Céu", "Ruína do Mar", "Vulcão"}) {
            int n = g.marks.size();
            menu("Lugares"); ui.point("Procurar " + (s.startsWith("R") || s.startsWith("I") ? "a " : "o ") + s); key(Ui.K_OK, false); run(2);
            expect(g.marks.size() == n + 1, "procura " + s);
            leave();
            while (g.marks.size() > 4) g.marks.remove(0);
        }
    }

    static void music() {
        Audio au = new Audio();
        short[] buf = new short[2205];
        long worst = 0;
        for (int pl = 0; pl < 15; pl++) for (int night = 0; night < (pl == 0 ? 2 : 1); night++) for (int k = 0; k < Audio.tunesTest(pl, night == 1); k++) {
            au.night = night == 1;
            au.tuneTest(pl, night == 1, k);
            int peak = 0, quiet = 0, longest = 0;
            double sum = 0;
            long t0 = System.nanoTime();
            for (int i = 0; i < 350; i++) { // 35 s
                au.render(buf, buf.length);
                double e = 0;
                for (short v : buf) { peak = Math.max(peak, Math.abs(v)); e += v * (double) v; }
                sum += e;
                quiet = Math.sqrt(e / buf.length) < 60 ? quiet + 1 : 0;
                longest = Math.max(longest, quiet);
            }
            long ms = (System.nanoTime() - t0) / 1000000;
            worst = Math.max(worst, ms);
            double rms = Math.sqrt(sum / (350.0 * buf.length));
            expect(peak > 2500 && peak < 30000 && longest < 15 && rms > 500, "música " + pl + (night == 1 ? "n" : "") + "." + k + ": pico " + peak + ", volume " + (int) rms + ", pausa " + longest * 0.1f + " s");
        }
        System.out.println("  35 s de musica levam ate " + worst + " ms para gerar");
    }

    static void pair() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        pad(D2, Ui.AK_A); run(30);
        expect(g.players == 2, "segundo jogador entra");
        Entity e2 = g.playerEntity(1);
        w.set(bx, F + 1, bz - 2, Blocks.WHEEL, 0);
        g.park.wheels.add(new int[]{bx, F + 1, bz - 2, 0});
        e2.x = bx + 1.5; e2.y = F + 1.05; e2.z = bz + 0.5; e2.health = 20;
        at(0.5, F + 1.05, 0.5); look(0.5, F + 1.6, -1.5); run(20); look(0.5, F + 1.6, -1.5); pad(D1, Ui.AK_L2); run(30);
        g.bind(1); look(0.5, F + 1.6, -1.5); g.inv.id[g.selected] = 0; g.bind(0); run(5);
        g.bind(1); look(0.5, F + 1.6, -1.5); g.bind(0); pad(D2, Ui.AK_L2); run(10);
        expect(g.park.ride[0] == 2 && g.park.ride[1] == 2, "os dois na roda");
        run(200); shot("d_roda");
        g.park.ride[0] = g.park.ride[1] = 0;
        // profissao de cada um
        g.skills.job[0] = Skills.CARER; g.skills.job[1] = Skills.FIGHTER;
        g.skills.points[0][3] = 250;
        clear(); g.mobs.clear();
        at(0.5, F + 1.05, 0.5); e2.x = bx + 3.5; e2.y = F + 1.05; e2.z = bz + 0.5; e2.health = 10;
        run(300);
        expect(e2.health > 11, "cuidador cura o amigo (" + e2.health + ")");
        pad(D2, Ui.AK_START); ui.point("Profissões"); ui.onKey(Ui.K_OK, true, true); run(3); shot("d_menu");
        for (int i = 0; i < 4; i++) pad(D2, Ui.AK_B);
        // submarino e balcao ficam com um de cada vez; tocar junto
        w.set(bx, F + 1, bz - 2, Blocks.PIANO, 0); w.set(bx + 3, F + 1, bz - 2, Blocks.DRUM, 0);
        hold(0, 0); at(0.5, F + 1.05, 0.5); look(0.5, F + 1.5, -1.5); run(10); pad(D1, Ui.AK_L2); run(3); shot("d_piano");
        for (int i = 0; i < 3; i++) pad(D1, Ui.AK_B);
    }

    static File data;

    public static void main(String[] a) throws Exception {
        out = new File(a[0]);
        out.mkdirs();
        data = new File(a[1]);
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
        String only = System.getProperty("parte", "");
        if (only.isEmpty() || only.contains("som")) music();
        if (only.equals("som")) { System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS"); System.exit(0); }
        open();
        bx = (int) Math.floor(g.p.x); bz = (int) Math.floor(g.p.z);
        run(60);
        g.time = Game.DAY_LENGTH * 0.25;
        g.difficulty = 1;
        clear();
        pad(D1, Ui.AK_L1); pad(D1, Ui.AK_R1);
        if (only.isEmpty() || only.contains("lugares")) { isle(); g.time = Game.DAY_LENGTH * 0.25; sea(); g.time = Game.DAY_LENGTH * 0.25; volcano(); g.time = Game.DAY_LENGTH * 0.25; }
        if (only.isEmpty() || only.contains("casa")) { park(); g.time = Game.DAY_LENGTH * 0.25; home(); shopTest(); menus(); pair(); }
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(0);
    }
}
