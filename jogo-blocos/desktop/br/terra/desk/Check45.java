package br.terra.desk;

import br.terra.core.*;
import java.io.File;

/** Testes da 4.5: parque novo, lojinha e museu, arquipelago, baleia, historia final e placar em dupla. */
public final class Check45 extends Check44 {
    static void big(int q, int up) {
        for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) for (int y = F - 2; y < Math.min(Chunk.H, F + up); y++)
            s(x, y, z, y > F ? 0 : y == F ? Blocks.GRASS : Blocks.STONE);
        settle();
        g.mobs.clear(); g.drops.clear();
    }

    static void noon() { g.time = (Math.floor(g.time / Game.DAY_LENGTH) + 1.25) * Game.DAY_LENGTH; }

    static void coaster() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        big(26, 20);
        // montada a mao: 4 postes em quadrado
        expect(placeOn(Blocks.COASTER, 0, 0) == Blocks.COASTER && g.fair.tracks.size() == 1, "põe a estação");
        int[][] q = {{8, 2}, {12, 10}, {2, 14}, {-7, 7}};
        for (int[] p : q) {
            at(p[0] + 0.5, F + 1.05, p[1] + 2.5);
            hold(Blocks.COASTER_POST, 20);
            put(Blocks.COASTER_POST, p[0], F + 1, p[1]);
        }
        Fair.Track t = g.fair.tracks.get(0);
        expect(t.pts.size() == 4 && !t.closed, "quatro postes ligados (" + t.pts.size() + ")");
        for (int y = 2; y <= 6; y++) { w.set(bx + 12, F + y, bz + 10, Blocks.COASTER_POST, 0); g.placeTest(bx + 12, F + y, bz + 10, Blocks.COASTER_POST, 0); }
        System.out.println("  poste alto: y " + (t.pts.get(1)[1] - F) + ", pontos " + t.pts.size());
        hold(0, 0);
        int f = w.meta(bx, F + 1, bz) & 3;
        at(0.5, F + 1.05, -2.5); tap(bx + 0.5, F + 1.4, bz + 0.3);
        expect(t.closed, "fecha a volta (" + Math.round(t.len) + " blocos): " + g.message);
        shot("m_trilho");
        tap(bx + 0.5, F + 1.4, bz + 0.3);
        expect(g.fair.ride[0] == 1, "embarca");
        double hi = 0, far = 0, v = 0, step = 0, lx = g.p.x, lz = g.p.z;
        int n = 0;
        for (; n < 3000 && g.fair.ride[0] == 1; n++) {
            frame();
            hi = Math.max(hi, g.p.y); far = Math.max(far, Math.hypot(g.p.x - bx, g.p.z - bz)); v = Math.max(v, t.v);
            if (g.fair.ride[0] == 1) step = Math.max(step, Math.hypot(g.p.x - lx, g.p.z - lz));
            lx = g.p.x; lz = g.p.z;
            if (n == 240) shot("m_volta");
        }
        expect(n < 3000 && hi > F + 6 && far > 10 && v > 6 && step < 0.6, "dá a volta (" + n / 60 + " s, alto " + (hi - F) + ", vel " + v + ", passo " + step + ")");
        expect(Math.hypot(g.p.x - bx - 0.5, g.p.z - bz - 0.5) < 3 && g.p.health > 19, "desce ao lado da estação");
        run(60);
        expect(g.p.health > 19 && Math.abs(g.p.y - F - 1) < 1.3, "em pé no chão");
        expect(g.records.who(Records.COASTER, 0) != null, "recorde: " + g.records.value(Records.COASTER, 0));
        // quebrar um poste abre a volta; tirar a estacao apaga
        g.removeTest(bx + 2, F + 1, bz + 14, false);
        expect(t.pts.size() == 3, "tirar poste tira o ponto");
        g.removeTest(bx, F + 1, bz, false);
        expect(g.fair.tracks.isEmpty(), "tirar a estação apaga o trilho");
        // pronta
        for (int k = 0; k < 4; k++) {
            big(26, 20);
            g.fair.tracks.clear();
            w.set(bx, F + 1, bz, Blocks.COASTER, k); g.placeTest(bx, F + 1, bz, Blocks.COASTER, k);
            if (g.fair.tracks.isEmpty()) { expect(false, "placeTest não avisa o parque"); return; }
            t = g.fair.tracks.get(0);
            at(0.5 - dx(k) * 2.2, F + 1.05, 0.5 - dz(k) * 2.2);
            g.inv.id[20] = Blocks.COASTER_POST; g.inv.count[20] = 64; g.inv.id[21] = Blocks.COASTER_POST; g.inv.count[21] = 64;
            hold(0, 0);
            g.p.sneaking = true;
            g.bind(0);
            look(0.5, F + 1.4, 0.5); run(3); g.p.sneaking = true;
            g.fair.useStation(bx, F + 1, bz);
            g.p.sneaking = false;
            expect(t.closed && t.pts.size() == 10, "volta pronta lado " + k + " (" + t.pts.size() + " pontos, sobram " + cnt(Blocks.COASTER_POST) + ")");
            if (!t.closed) { System.out.println("  " + g.message); return; }
        }
        at(20.5, F + 9, 20.5); g.p.y = F + 9;
        for (int i = 0; i < 3; i++) { stand(bx + 22.5, F + 11, bz + 22.5); faceTo(bx, F + 5, bz + 2); frame(); }
        shot("m_pronta");
        at(0.5 - dx(3) * 2.2, F + 1.05, 0.5 - dz(3) * 2.2);
        tap(bx + 0.5, F + 1.4, bz + 0.5);
        expect(g.fair.ride[0] == 1, "embarca na pronta");
        v = 0;
        for (n = 0; n < 4000 && g.fair.ride[0] == 1; n++) { frame(); v = Math.max(v, t.v); if (n == 420) shot("m_descida"); }
        expect(n < 4000 && v > 14, "volta pronta com descida forte (" + n / 60 + " s, vel " + v + ", " + Math.round(t.len) + " blocos)");
    }

    static int dx(int f) { return new int[]{0, 1, 0, -1}[f]; }
    static int dz(int f) { return new int[]{1, 0, -1, 0}[f]; }

    static void rides() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        big(20, 14);
        g.fair.tracks.clear();
        w.set(bx, F + 1, bz - 2, Blocks.BUMPER_BOX, 2);
        hold(0, 0);
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.5, bz - 1.5);
        expect(g.fair.ride[0] == 2 && g.fair.cars.length == 4, "entra no bate-bate (" + g.message + ")");
        run(200);
        expect(g.outside(), "câmera de fora");
        shot("b_carros");
        int n = 0;
        double out = 0;
        for (; n < 4200 && g.fair.ride[0] == 2; n++) {
            Fair.Car me = g.fair.cars[0], o = g.fair.cars[1 + n / 400 % 3];
            g.p.yaw = (float) Math.atan2(-(o.x - me.x), -(o.z - me.z));
            ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
            frame();
            if (g.fair.arena != null) for (Fair.Car c : g.fair.cars) out = Math.max(out, Math.hypot(c.x - g.fair.ax, c.z - g.fair.az));
            if (n == 1500) shot("b_batida");
        }
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        expect(n < 4200 && g.records.who(Records.BUMPER, 0) != null, "rodada termina com recorde: " + g.records.value(Records.BUMPER, 0));
        expect(out < Fair.ARENA, "carros ficam na pista (" + out + ")");
        run(40);
        expect(g.p.health > 19 && g.p.z > bz - 2.5 && g.p.y < F + 2.6, "sai pela bilheteria");
        // tiro ao alvo
        big(20, 14);
        w.set(bx, F + 1, bz - 2, Blocks.TARGET_STAND, 2);
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.5, bz - 1.5);
        expect(g.fair.ride[0] == 3, "entra no tiro ao alvo (" + g.message + ")");
        for (n = 0; n < 3200 && g.fair.ride[0] == 3; n++) {
            int k = -1;
            for (int i = 0; i < 5; i++) if (g.fair.down[i] <= 0) k = i;
            if (k >= 0) {
                double[] a = g.fair.target(k);
                double d = Math.hypot(a[0] - g.p.x, a[2] - g.p.z), tt = d / 19;
                faceTo(a[0], a[1] + 4.5 * tt * tt - 1.4 * tt, a[2]);
            }
            ui.onPadButton(D1, Ui.AK_R2, n % 30 < 15);
            frame();
            if (n == 700) shot("t_alvos");
        }
        ui.onPadButton(D1, Ui.AK_R2, false);
        expect(n < 3200 && g.fair.score[0] >= 20, "acerta alvos (" + g.fair.score[0] + " pontos)");
        expect(cnt(Blocks.PLUSH) == 1, "ganha a pelúcia");
        // enfeites na mesma foto
        clear();
        int[] show = {Blocks.COASTER, Blocks.BUMPER_BOX, Blocks.TARGET_STAND, Blocks.DONATION, Blocks.PLUSH, Blocks.TROPHY_THREE, Blocks.SKY_LIGHT};
        for (int i = 0; i < show.length; i++) s(-4 + i, F + 1, -4, show[i]);
        at(-0.5, F + 1.05, -0.3); look(-0.5, F + 1.5, -4); run(30); shot("b_blocos");
    }

    static void shop45() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        noon();
        w.set(bx, F + 1, bz - 2, Blocks.TILL, 0);
        hold(0, 0);
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.5, bz - 1.5);
        leave();
        Container ct = g.containers.get(Game.key(bx, F + 1, bz - 2));
        if (ct == null) { expect(false, "balcão sem baú"); return; }
        expect(g.shop.charm(bx, F + 1, bz - 2) == 0, "loja vazia: 0 estrelas");
        int[] deco = {Blocks.LANTERN, Blocks.FLOWER_POT, Blocks.PLUSH, Blocks.CHAIR, Blocks.BOOKSHELF, Blocks.LAMP, Blocks.DAISY, Blocks.CARPET, Blocks.PAINTING, Blocks.SOFA};
        for (int i = 0; i < deco.length; i++) s(-5 + i, F + 1, -5, deco[i]);
        expect(g.shop.charm(bx, F + 1, bz - 2) == 5, "loja enfeitada: " + g.shop.charm(bx, F + 1, bz - 2) + " estrelas");
        add(Mob.VILLAGER, 4.5, F + 1, 3.5); add(Mob.VILLAGER, -4.5, F + 1, 3.5);
        for (int i = 0; i < 2000 && g.shop.wish == 0; i++) frame();
        expect(g.shop.wish > 0, "chega encomenda: " + g.shop.wishText());
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.5, bz - 1.5); run(4); shot("l_balcao"); leave();
        if (g.shop.wish > 0) {
            java.lang.reflect.Field f = Shop.class.getDeclaredField("WISH");
            f.setAccessible(true);
            int[] o = ((int[][]) f.get(null))[g.shop.wish - 1];
            ct.inv.add(o[0], o[1]);
            at(0.5, F + 1.05, 7.5); look(0.5, F + 1.5, -1.5);
            for (int i = 0; i < 3000 && g.shop.wish > 0; i++) { frame(); g.p.health = 20; }
            expect(g.shop.wish == 0 && ct.inv.total(Items.EMERALD) >= 5, "encomenda entregue (" + ct.inv.total(Items.EMERALD) + " esmeraldas)");
        }
        // museu
        g.mobs.clear();
        clear(); noon();
        w.set(bx, F + 1, bz - 2, Blocks.DONATION, 0);
        at(0.5, F + 1.05, 0.5); tap(bx + 0.5, F + 1.5, bz - 1.5); run(3);
        expect(ui.state == Ui.CONTAINER, "abre a caixa do museu"); leave();
        ct = g.containers.get(Game.key(bx, F + 1, bz - 2));
        for (int k = 0; k < 3; k++) w.set(bx - 4 + k * 4, F + 1, bz - 6, Blocks.PEDESTAL, 2 | k << 2 | 7 << 4);
        add(Mob.VILLAGER, 4.5, F + 1, 3.5); add(Mob.VILLAGER, -4.5, F + 1, 3.5);
        at(0.5, F + 1.05, 5.5); look(0.5, F + 1.5, -3.5);
        for (int i = 0; i < 4000 && g.shop.visits < 2; i++) { frame(); if (i == 900) shot("l_museu"); }
        expect(g.shop.visits >= 2 && ct != null && ct.inv.total(Items.EMERALD) >= 2, "visitantes pagam (" + g.shop.visits + " visitas)");
        g.mobs.clear();
    }

    static void sky() throws Exception {
        int[] c = find("hasSky", 0);
        expect(c != null, "existe arquipélago");
        if (c == null) return;
        int[] v = w.gen.skyNear(c[0] * 16 + 8, c[1] * 16 + 8);
        int y = 54;
        System.out.println("  arquipélago a " + (int) Math.hypot(v[0] - bx, v[1] - bz) + " blocos");
        g.difficulty = 0;
        goTo(v[0] + 0.5, y + 2, v[1] + 6.5);
        for (int i = 0; i < 500; i++) { stand(v[0] + 30.5, y + 6, v[1] - 30.5); faceTo(v[0], y - 2, v[1]); frame(); }
        shot("c_fora");
        expect(w.get(v[0], y + 2, v[1]) == Blocks.SKY_LIGHT, "farol no lugar");
        int chests = 0;
        int[] ca = null;
        for (int dz = -56; dz <= 56; dz++) for (int dx = -56; dx <= 56; dx++) if (w.get(v[0] + dx, y + 1, v[1] + dz) == Blocks.CHEST) { chests++; ca = new int[]{v[0] + dx, v[1] + dz}; }
        expect(chests == 2, "dois baús (" + chests + ")");
        // atravessa a ponte andando
        int[][] d = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
        for (int q = 0; q < 2; q++) {
            int[] p = d[(v[2] - 1 + q) & 3];
            stand(v[0] + 0.5 + p[0] * 8, y + 1.05, v[1] + 0.5 + p[1] * 8);
            g.pitch = 0;
            ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
            double low = 99, far = 0;
            for (int i = 0; i < 700; i++) {
                g.p.yaw = (float) Math.atan2(-p[0], -p[1]); frame(); low = Math.min(low, g.p.y);
                far = Math.max(far, Math.hypot(g.p.x - v[0], g.p.z - v[1]));
                if (i == 120 && q == 0) shot("c_ponte");
                if (far > 31) break;
            }
            ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
            expect(far > 31 && low > y + 0.8, "ponte " + q + " dá para atravessar (" + far + ", " + low + ")");
        }
        stand(v[0] + 0.5, y + 1.05, v[1] + 4.5); faceTo(v[0] + 0.5, y + 2.6, v[1] + 0.5); run(30); shot("c_farol");
        hold(0, 0);
        stand(v[0] + 0.5, y + 1.05, v[1] + 3.2); tap(v[0] + 0.5, y + 2.6, v[1] + 0.5);
        expect(g.extra.num("farol") != 1 && g.message.contains("apagado"), "farol não acende antes da hora: " + g.message);
        String m = g.adv.find(6);
        expect(m.contains("Arquip"), "procurar acha: " + m);
        // final da historia
        g.story.cur = Story.GREAT; g.story.step = 6;
        int dm = cnt(Items.DIAMOND);
        stand(v[0] + 0.5, y + 1.05, v[1] + 3.2); tap(v[0] + 0.5, y + 2.6, v[1] + 0.5);
        expect(g.extra.num("farol") == 1 && cnt(Blocks.TROPHY_THREE) == 1 && cnt(Items.DIAMOND) >= dm + 8, "farol aceso com prêmio");
        run(110); shot("c_final");
        for (int i = 0; i < 60; i++) { stand(v[0] + 24.5, y + 1.05, v[1] + 18.5); faceTo(v[0], y + 9, v[1]); frame(); }
        run(900);
        expect(g.story.endT <= 0, "a cena final termina");
        stand(v[0] + 0.5, y + 1.05, v[1] + 13.5); faceTo(v[0], y + 8, v[1]); run(3); shot("c_facho");
        expect(ca != null, "bau");
        if (ca != null) {
            stand(ca[0] + 1.5, y + 1.05, ca[1] + 0.5); tap(ca[0] + 0.5, y + 1.5, ca[1] + 0.5);
            Container ct = g.containers.get(Game.key(ca[0], y + 1, ca[1]));
            expect(ct != null && ct.inv.total(Items.DIAMOND) == 3, "tesouro no baú");
            leave();
        }
        g.difficulty = 1;
    }

    static void story() throws Exception {
        g.story.cur = -1; g.story.done = 3; g.story.step = 0;
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        Mob v = add(Mob.VILLAGER, 2.5, F + 1, 0.5);
        System.out.println("  fala: " + g.story.talk(v));
        expect(g.story.cur == Story.GREAT && g.story.hasTarget(), "começa As Três Terras: " + g.story.goal());
        String[] has = {"hasIsle", null, "hasSeaRuin", null, "hasVolcano"};
        for (int st = 0; st < 5; st++) {
            expect(g.story.step == st, "passo " + st + " (" + g.story.step + "): " + g.story.goal());
            if (has[st] != null) {
                int x = g.story.tx, z = g.story.tz;
                System.out.println("  alvo a " + (int) Math.hypot(x - bx, z - bz));
                goTo(x + 0.5, st == 0 ? 56 : st == 2 ? 20 : 50, z + 0.5);
                for (int i = 0; i < 60 && g.story.step == st; i++) { g.p.x = x + 0.5; g.p.z = z + 0.5; if (st != 4) g.p.y = st == 0 ? 56 : 18; frame(); }
            } else {
                goTo(bx + 0.5, F + 1, bz + 0.5);
                hold(st == 1 ? Items.SKY_FEATHER : Items.DIAMOND, st == 1 ? 1 : 2);
                System.out.println("  entrega: " + g.story.talk(v));
            }
        }
        expect(g.story.step == 5, "falta o Titã: " + g.story.goal());
        g.difficulty = 0;
        g.story.talk(v);
        g.difficulty = 1;
        expect(g.story.step == 6 && g.story.hasTarget(), "no Pacífico segue: " + g.story.goal());
        g.mobs.clear();
    }

    static void whale() throws Exception {
        g.marks.clear();
        String m = g.adv.findDeep();
        expect(g.marks.size() == 1, "procura mar fundo: " + m);
        if (g.marks.isEmpty()) return;
        int[] at = {g.marks.get(0).x, g.marks.get(0).z};
        noon();
        goTo(at[0] + 0.5, WorldGen.SEA - 2, at[1] + 0.5);
        int seen = -1;
        for (int i = 0; i < 2400 && mob(Mob.WHALE) == null; i++) { stand(at[0] + 0.5, WorldGen.SEA + 0.6, at[1] + 0.5); frame(); seen = i; }
        Mob b = mob(Mob.WHALE);
        expect(b != null, "a baleia aparece (" + seen / 60 + " s)");
        if (b == null) { b = new Mob(Mob.WHALE, at[0] + 8, WorldGen.SEA - 2.6, at[1] + 0.5); g.mobs.add(b); }
        Mob f = new Mob(Mob.BIGFISH, b.x + 2, b.y, b.z + 4);
        g.mobs.add(f);
        int e = cnt(Items.EMERALD), i = 0;
        double turn = 0, go = 0, y0 = 99, y1 = 0;
        float ly = b.yaw;
        double sx = b.x, sz = b.z;
        for (; i < 2400 && !b.tamed; i++) {
            stand(b.x + 6.5, b.y + 1, b.z + 3.5); faceTo(b.x, b.y + 1, b.z); frame();
            double q = Math.abs(Math.atan2(Math.sin(b.yaw - ly), Math.cos(b.yaw - ly)));
            turn = Math.max(turn, q); ly = b.yaw; y0 = Math.min(y0, b.y); y1 = Math.max(y1, b.y);
            go = Math.max(go, Math.hypot(b.x - sx, b.z - sz));
            if (i == 500 || i == 900) shot("w_baleia" + i);
        }
        expect(b.tamed && cnt(Items.EMERALD) == e + 5, "seguir a baleia dá prêmio (" + i / 60 + " s): " + g.message);
        expect(turn < 0.08 && go > 5, "nada reto e vira devagar (giro " + turn + ", andou " + go + ", altura " + y0 + " a " + y1 + ")");
        g.attackTest(b, 500); run(30);
        expect(g.mobs.contains(b) && b.health > 0, "ninguém machuca a baleia");
        for (int k = 0; k < 40; k++) { stand(f.x + 1.8, f.y, f.z + 0.5); faceTo(f.x, f.y + 0.4, f.z); frame(); }
        shot("w_peixao");
    }

    /** Tudo ao mesmo tempo no placar. */
    static void clutter(boolean side) {
        g.marks.clear();
        for (int i = 0; i < 4; i++) { g.addMark("Lugar " + (i + 1)); Game.Mark m = g.marks.get(g.marks.size() - 1); m.x = bx - 9 + i * 6; m.z = bz - 60 - i * 9; }
        g.story.cur = Story.GREAT; g.story.step = 2;
        g.say("Um aviso comprido aparece no meio da tela enquanto todo o resto também está lá");
    }

    static void hud() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5);
        clear();
        clutter(false);
        Mob t = new Mob(Mob.MAGMA, bx + 0.5, F + 1, bz - 12.5);
        g.mobs.add(t);
        at(0.5, F + 1.05, 0.5); look(0.5, F + 2.5, -8); frame();
        clutter(false); run(2); shot("h_um");
        pad(D2, Ui.AK_A); run(30);
        expect(g.players == 2, "segundo jogador entra");
        Entity e2 = g.playerEntity(1);
        e2.x = bx + 2.5; e2.y = F + 1.05; e2.z = bz + 1.5;
        at(0.5, F + 1.05, 0.5); look(0.5, F + 2.5, -8);
        g.bind(1); g.p.yaw = 0; g.pitch = 0; g.bind(0);
        t.health = t.maxHealth; clutter(true); g.p.health = e2.health = 20; run(2); shot("h_dois");
        g.mobs.clear();
        // bate-bate e montanha-russa com os dois
        big(20, 14);
        w.set(bx, F + 1, bz - 2, Blocks.BUMPER_BOX, 2);
        g.bind(1); g.inv.id[g.selected] = 0; g.inv.count[g.selected] = 0; e2.x = bx + 1.5; e2.y = F + 1.05; e2.z = bz + 0.4; look(0.5, F + 1.5, -1.5); g.bind(0);
        hold(0, 0); at(-0.5, F + 1.05, 0.5); look(0.5, F + 1.5, -1.5); run(20);
        g.bind(1); look(0.5, F + 1.5, -1.5); g.bind(0); look(0.5, F + 1.5, -1.5); run(2);
        pad(D1, Ui.AK_L2); run(6); pad(D2, Ui.AK_L2); run(10);
        expect(g.fair.ride[0] == 2 && g.fair.ride[1] == 2, "os dois no bate-bate");
        run(400); shot("h_bate");
        pad(D1, Ui.AK_B); pad(D2, Ui.AK_B); run(20);
        System.out.println("  ride " + g.fair.ride[0] + " " + g.fair.ride[1]);
        g.fair.tracks.clear();
        big(26, 20);
        w.set(bx, F + 1, bz, Blocks.COASTER, 0); g.placeTest(bx, F + 1, bz, Blocks.COASTER, 0);
        g.inv.id[20] = Blocks.COASTER_POST; g.inv.count[20] = 64; g.inv.id[21] = Blocks.COASTER_POST; g.inv.count[21] = 64;
        at(0.5, F + 1.05, -1.9); look(0.5, F + 1.4, 0.5); e2.x = bx - 0.9; e2.y = F + 1.05; e2.z = bz - 1.7;
        run(3); g.p.sneaking = true; g.fair.useStation(bx, F + 1, bz); g.p.sneaking = false;
        run(20);
        g.bind(1); look(0.5, F + 1.4, 0.5); g.bind(0); look(0.5, F + 1.4, 0.5); run(2);
        pad(D1, Ui.AK_L2); run(6); g.bind(1); look(0.5, F + 1.4, 0.5); g.bind(0); pad(D2, Ui.AK_L2); run(10);
        expect(g.fair.ride[0] == 1 && g.fair.ride[1] == 1, "os dois no trem");
        run(420); shot("h_trem");
        for (int i = 0; i < 4000 && g.fair.ride[0] == 1; i++) frame();
        run(40);
        expect(g.fair.ride[1] == 0 && g.p.health > 19 && g.playerEntity(1).health > 19, "os dois descem bem");
        g.story.cur = -1;
        pad(D1, Ui.AK_START); ui.point("Livro"); key(Ui.K_OK, false); ui.bookTest(Album.PAGE.length); run(3); shot("h_recordes");
        leave();
        // salvar e abrir de novo
        int tr = g.fair.tracks.size();
        g.save();
        g.fair.tracks.clear();
        java.lang.reflect.Method m = Fair.class.getDeclaredMethod("load");
        m.setAccessible(true); m.invoke(g.fair);
        expect(tr == 1 && g.fair.tracks.size() == 1 && g.fair.tracks.get(0).closed && g.fair.tracks.get(0).pts.size() == 10, "montanha-russa salva");
    }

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
        open();
        bx = (int) Math.floor(g.p.x); bz = (int) Math.floor(g.p.z);
        run(60);
        g.time = Game.DAY_LENGTH * 0.25;
        g.difficulty = 1;
        clear();
        pad(D1, Ui.AK_L1); pad(D1, Ui.AK_R1);
        String p = System.getProperty("parte", "");
        if (p.isEmpty() || p.contains("trem")) { coaster(); noon(); }
        if (p.isEmpty() || p.contains("parque")) { rides(); noon(); shop45(); noon(); }
        if (p.isEmpty() || p.contains("ceu")) { sky(); noon(); story(); noon(); }
        if (p.isEmpty() || p.contains("mar")) { whale(); noon(); }
        if (p.isEmpty() || p.contains("dupla")) hud();
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(0);
    }
}
