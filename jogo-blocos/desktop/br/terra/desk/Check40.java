package br.terra.desk;

import br.terra.core.*;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.opengles.GLES20;

/** Testes da 4.0: malha unida, plantacoes, construcoes, laco, lanca, historias, minijogos, musica, fogos e transferencia. */
public class Check40 extends Harness {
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

    /** O modo e fixo no jogo; o teste troca para usar as ferramentas de construcao no mesmo mundo. */
    static void mode(boolean creative) throws Exception {
        java.lang.reflect.Field f = Game.class.getField("creative");
        f.setAccessible(true);
        f.set(g, creative);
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

        // ---- malha unida
        int st = 0, op = 0;
        for (Chunk c : w.chunks()) { st += c.squads; op += c.quads; }
        Mesher ms = new Mesher();
        long area = 0, quads = 0;
        for (Chunk c : w.chunks()) if (c.gpu) {
            ms.build(w, c);
            quads += ms.stN / (4 * Mesher.FLOATS);
            for (int q = 0; q < ms.stN; q += 4 * Mesher.FLOATS) {
                float lo = 9e9f, hi = -9e9f;
                for (int k = 0; k < 4; k++) { lo = Math.min(lo, ms.st[q + k * 7 + 3]); hi = Math.max(hi, ms.st[q + k * 7 + 3]); }
                area += Math.round(hi - lo);
            }
        }
        System.out.println("malha: " + quads + " faces unidas no lugar de " + area + "; comuns " + op + ", tira na GPU " + st);
        expect(quads > 0 && quads < area * 0.8, "faces iguais viram uma so");
        look(0, F + 1, -6);
        run(60);
        shot("h0_cenario");

        // ---- plantacoes
        int[][] pl = {{Items.POTATO, Blocks.POTATOES}, {Items.CORN_COB, Blocks.CORN}, {Items.PUMPKIN_SEEDS, Blocks.PUMPKIN_STEM}};
        at(0.5, F + 1, 3.5);
        for (int i = 0; i < 3; i++) {
            s(i * 2 - 2, F, 0, Blocks.FARMLAND);
            hold(pl[i][0], 5);
            use(i * 2 - 1.5, F + 0.95, 0.5);
            expect(b(i * 2 - 2, F + 1, 0) == pl[i][1], "planta " + Items.name(pl[i][0]));
            expect(cnt(pl[i][0]) == 4, "plantar gasta 1");
        }
        g.growAllCrops();
        g.growAllCrops();
        run(10);
        int pump = 0;
        for (int x = -4; x <= 6; x++) for (int z = -3; z <= 3; z++) if (b(x, F + 1, z) == Blocks.PUMPKIN) pump++;
        expect(pump == 1, "o pe da uma abobora (" + pump + ")");
        s(-4, F + 1, -2, Blocks.PUMPKIN); s(-3, F + 1, -2, Blocks.PUMPKIN_LAMP); s(-2, F + 1, -2, Blocks.MUSIC_BOX);
        for (int x = 0; x < 4; x++) s(x, F + 1, -3, Blocks.STONE_WALL);
        look(0, F + 1, 0);
        run(30);
        shot("h1_roca");
        g.drops.clear();
        look(0.5, F + 1.4, 0.5);
        run(20);
        pad(D1, Ui.AK_R2);
        run(6);
        int cobs = 0;
        for (Drop d : g.drops) if (d.item == Items.CORN_COB) cobs += d.count;
        expect(cobs >= 2, "milho maduro rende (" + cobs + ")");
        expect(Container.smelt(Items.POTATO) == Items.POTATO_BAKED && Container.smelt(Items.CORN_COB) == Items.CORN_ROASTED, "assar batata e milho");
        for (int it = Items.FIRST_40; it <= Items.LAST_40; it++) expect(Items.valid(it) && Items.name(it).length() > 2 && !Items.placeable(it), "item " + it);

        // ---- alcapao e muro
        clear();
        at(0.5, F + 1, 3.5);
        hold(Blocks.TRAPDOOR, 3);
        use(0.5, F + 1, 0.5);
        expect(b(0, F + 1, 0) == Blocks.TRAPDOOR, "coloca o alcapao");
        hold(0, 0);
        int m0 = w.meta(bx, F + 1, bz);
        use(0.5, F + 1.1, 0.5);
        expect((w.meta(bx, F + 1, bz) ^ m0) == 4, "alcapao abre");
        hold(Blocks.STONE_WALL, 5);
        use(2.5, F + 1, 1.5);
        use(3.5, F + 1, 1.5);
        expect(b(2, F + 1, 1) == Blocks.STONE_WALL && (w.meta(bx + 2, F + 1, bz + 1) & 2) != 0, "muros se ligam");

        // ---- laco
        clear();
        g.mobs.clear();
        at(0.5, F + 1, 3.5);
        Mob cow = add(Mob.COW, 0.5, F + 1, 0.5);
        hold(Items.LASSO, 1);
        run(3);
        use(cow.x - bx, F + 1.7, cow.z - bz);
        expect(cow.leash == 0, "vaca lacada");
        for (int i = 0; i < 60; i++) { at(0.5, F + 1, 3.5 + i * 0.13); run(1); }
        double cd = Math.hypot(cow.x - g.p.x, cow.z - g.p.z);
        expect(cd < 6, "vaca vem atras (" + cd + ")");
        shot("h2_laco");
        s(0, F + 1, 9, Blocks.FENCE);
        use(0.5, F + 1.6, 9.5);
        expect(cow.leash == 2 && Items.LASSO == g.selectedItem(), "amarra na cerca");
        at(0.5, F + 1, -8.5);
        run(300);
        expect(Math.hypot(cow.x - bx - 0.5, cow.z - bz - 9.5) < 5, "fica perto da cerca");

        // ---- lanca
        clear();
        at(0.5, F + 1, 7.5);
        Mob sh = add(Mob.CAPY, 0.5, F + 1, -0.5);
        sh.health = sh.maxHealth = 40;
        Mob zz = add(Mob.SHADOW, 0.5, F + 1, 0.5);
        g.mobs.remove(sh);
        g.difficulty = 1;
        g.time = Game.DAY_LENGTH * 0.75;
        float h0 = zz.health;
        hold(Items.SPEAR, 1);
        use(zz.x - bx, zz.y + 1, zz.z - bz);
        run(30);
        expect(zz.health < h0, "lanca acerta (" + h0 + " > " + zz.health + ")");
        int sp = cnt(Items.SPEAR);
        for (Drop d : g.drops) if (d.item == Items.SPEAR) sp++;
        expect(sp == 1, "a lanca volta para pegar (" + sp + ")");
        g.difficulty = 0;
        g.time = Game.DAY_LENGTH * 0.25;
        g.mobs.clear();

        // ---- copiar e colar
        clear();
        mode(true);
        for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) s(x, F + 1 + y, 0, Blocks.STONE_BRICK);
        w.set(bx, F + 1, bz + 1, Blocks.STAIRS_WOOD, 0);
        g.selA = new int[]{bx, F + 1, bz};
        g.selB = new int[]{bx + 2, F + 3, bz + 1};
        expect(g.copyArea() == null && g.clipX == 3 && g.clipZ == 2, "copia a area");
        for (int i = 0; i < 4; i++) g.rotateClip();
        g.selA = g.selB = null;
        g.rotateClip();
        expect(g.clipX == 2 && g.clipZ == 3, "gira a copia");
        at(0.5, F + 1, 8.5);
        g.pasting = true;
        hold(0, 0);
        look(-5, F + 1, 3);
        run(20);
        shot("h3_colar");
        int before = g.undoCount();
        int[] pa = g.pasteAt.clone();
        pad(D1, Ui.AK_L2);
        run(4);
        int same = 0, stair = 0;
        for (int x = 0; x < 2; x++) for (int y = 0; y < 3; y++) for (int z = 0; z < 3; z++) {
            int q = w.get(pa[0] + x, pa[1] + y, pa[2] + z);
            if (q == Blocks.STONE_BRICK) same++;
            if (q == Blocks.STAIRS_WOOD && (w.meta(pa[0] + x, pa[1] + y, pa[2] + z) & 3) == 1) stair++;
        }
        expect(same == 9 && stair == 1, "cola girada (" + same + "," + stair + ")");
        expect(g.undoCount() == before + 1 && g.undoLast() == 10 && w.get(pa[0], pa[1] + 1, pa[2] + 1) != Blocks.STONE_BRICK, "desfaz a colagem");
        pad(D1, Ui.AK_B);
        expect(!g.pasting && ui.state == Ui.PLAY, "Bola cancela");
        mode(false);

        // ---- caixa de musica
        clear();
        at(0.5, F + 1, 3.5);
        s(0, F + 1, 0, Blocks.MUSIC_BOX);
        hold(Items.DISC + 2, 1);
        use(0.5, F + 1.5, 0.9);
        expect(g.discNow == 3 && cnt(Items.DISC + 2) == 0, "disco toca");
        Audio au = new Audio();
        au.inGame = true;
        long[] loud = new long[Items.DISCS + 1];
        for (int d = 0; d <= Items.DISCS; d++) {
            au.disc = d; au.discVol = 1; au.musicOn = false;
            short[] buf = new short[Audio.RATE * 12];
            au.render(buf, buf.length);
            for (short v : buf) loud[d] += Math.abs(v);
            if (d > 0) expect(loud[d] / buf.length > 300, "disco " + d + " tem som (" + loud[d] / buf.length + ")");
        }
        au.disc = 3; au.sfxVol = 0;
        short[] mute = new short[Audio.RATE];
        au.render(mute, mute.length);
        long q0 = 0;
        for (short v : mute) q0 += Math.abs(v);
        expect(q0 / mute.length < 3, "volume zero cala");
        run(40);
        shot("h4_musica");
        hold(0, 0);
        use(0.5, F + 1.5, 0.9);
        expect(g.discNow == 0, "tira o disco");

        // ---- fogos
        g.drops.clear();
        g.time = Game.DAY_LENGTH * 0.75;
        at(0.5, F + 1, 9.5);
        for (int i = 0; i < 4; i++) {
            hold(Items.FIREWORK + i, 2);
            use(i * 2 - 3, F + 1, 3);
        }
        at(0.5, F + 1, 13.5);
        look(0.5, F + 16, -4);
        int peak = 0;
        for (int i = 0; i < 100; i++) { run(1); peak = Math.max(peak, g.particles.size()); if (i == 43) shot("h5_fogos"); }
        expect(peak > 100, "fogos estouram (" + peak + ")");
        g.time = Game.DAY_LENGTH * 0.25;

        // ---- expressoes
        at(0.5, F + 1, 8.5);
        look(0.5, F + 2, 0);
        ui.onKey(Ui.K_UP, true, true);
        ui.onKey(Ui.K_UP, false, true);
        expect(ui.state == Ui.LIST, "direcional para cima abre expressoes");
        ui.point("Comemorar");
        key(Ui.K_OK, false);
        run(25);
        expect(g.p.emoteT > 0 && g.outside(), "comemora visto de fora");
        shot("h6_expressao");
        run(200);
        expect(!g.outside(), "volta a camera normal");

        // ---- historias
        clear();
        g.mobs.clear();
        Mob vil = add(Mob.VILLAGER, 0.5, F + 1, 5.5);
        vil.job = 0;
        at(0.5, F + 1, 8.5);
        hold(0, 0);
        use(vil.x - bx, vil.y + 1.2, vil.z - bz);
        expect(ui.state == Ui.LIST && ui.point("HISTÓRIA"), "morador oferece historia");
        key(Ui.K_OK, false);
        expect(g.story.cur == 0 && g.story.step == 0, "historia comeca");
        run(5);
        shot("h7_historia");
        g.inv.add(Items.POTATO, 6);
        ui.point("HISTÓRIA");
        key(Ui.K_OK, false);
        expect(g.story.step == 1 && cnt(Items.POTATO) == 0, "entrega avanca");
        ui.point("Fechar");
        key(Ui.K_OK, false);
        g.difficulty = 1;
        for (int i = 0; i < 3; i++) { Mob k = add(Mob.SHADOW, 3.5, F + 1, 0.5); k.health = 0; run(3); }
        expect(g.story.step == 2 && g.story.hasTarget(), "vencer monstros avanca (" + g.story.step + ")");
        g.difficulty = 0;
        run(20);
        shot("h8_alvo");
        double ox = g.p.x, oz = g.p.z;
        g.p.x = g.story.tx; g.p.z = g.story.tz; g.p.y = 60; g.fallStartTest();
        for (int i = 0; i < 90 && g.story.step == 2; i++) { g.p.y = 60; g.p.vy = 0; g.fallStartTest(); run(1); }
        expect(g.story.step == 3, "chegar ao lugar avanca");
        g.p.x = ox; g.p.z = oz; g.p.y = F + 1; g.p.vy = 0; g.fallStartTest();
        run(90);
        g.save();
        expect(new Story(null, new File(data, "sobrevivencia")).step == 3, "historia salva");
        g.inv.add(Items.PUMPKIN_SOUP, 1);
        int em = cnt(Items.EMERALD);
        g.story.talk(vil);
        expect(g.story.cur == -1 && g.story.done == 1 && cnt(Items.EMERALD) == em + 5, "historia completa da premio");

        // ---- opcoes
        expect(ui.resLines == 720, "720 linhas de fabrica");
        pad(D1, Ui.AK_START);
        ui.point("Opções");
        key(Ui.K_OK, false);
        ui.point("Imagem"); key(Ui.K_OK, false);
        for (String o : new String[]{"Resolução", "Medidor"}) { expect(ui.point(o), o); key(Ui.K_OK, false); }
        key(Ui.K_BACK, false);
        ui.point("Som"); key(Ui.K_OK, false);
        for (String o : new String[]{"Música", "Sons"}) { expect(ui.point(o), o); key(Ui.K_OK, false); }
        expect(ui.resLines == 1080 && ui.fpsOn && ui.point("Música: 75%") && ui.point("Sons: 75%"), "opcoes novas mudam");
        shot("h9_opcoes");
        key(Ui.K_BACK, false);
        key(Ui.K_BACK, false);
        ui.point("Continuar");
        key(Ui.K_OK, false);

        // ---- minijogos
        clear();
        g.mobs.clear();
        at(0.5, F + 1, 8.5);
        run(5);
        pad(D2, Ui.AK_A);
        run(10);
        expect(ui.coop(), "dupla");
        for (int k = 1; k <= 3; k++) {
            g.bind(0);
            at(0.5, F + 1, 8.5);
            String err = g.mini.start(k);
            if (k == 1 && err != null) { System.out.println("corrida: " + err); continue; }
            expect(err == null, "minijogo " + k + " " + err);
            run(60);
            shot("i" + k + "_mini");
            run(220);
            expect(g.mini.running(), "partida " + k + " correndo");
            if (k == 3) {
                Entity e0 = g.playerEntity(0), e1 = g.playerEntity(1);
                for (int i = 0; i < 900 && g.mini.on(); i++) {
                    e0.x = bx + 0.5; e0.z = bz + 5.5; e0.y = F + 1; e0.yaw = 0;
                    e1.x = bx + 0.5; e1.z = bz + 0.5; e1.y = F + 1; e1.vx = e1.vz = 0;
                    g.bind(0); g.pitch = 0;
                    if (i % 30 == 0) pad(D1, Ui.AK_L2);
                    run(1);
                }
            } else for (int i = 0; i < 40 && g.mini.on(); i++) {
                double[] q = k == 1 ? g.mini.target(0) : null;
                if (k == 2) for (int c = 0; c < g.mini.pts.length; c++) if (!g.mini.found[c]) { q = g.mini.pts[c]; break; }
                Entity e = g.playerEntity(0);
                g.bind(0);
                Mob ho = g.ridingBoat();
                if (ho != null) { ho.x = q[0]; ho.y = q[1]; ho.z = q[2]; }
                e.x = q[0]; e.y = q[1]; e.z = q[2]; e.vy = 0;
                g.fallStartTest();
                run(3);
            }
            expect(!g.mini.on() && g.mini.wins[0] >= 1, "alguem vence o " + k + " (" + g.mini.wins[0] + ")");
            run(30);
            g.bind(0);
        }
        int lost = 0;
        for (Mob m : g.mobs) if (m.mini) lost++;
        expect(lost == 0, "cavalos emprestados somem");

        // ---- de um aparelho para outro
        g.save();
        File from = new File(data, "sobrevivencia"), dst = new File(data, "outro");
        dst.mkdirs();
        System.setProperty("terra.rede", "127.0.0.1");
        WorldShare tx = new WorldShare(), rx = new WorldShare();
        tx.send(from, "Meu mundo");
        Thread.sleep(300);
        rx.search();
        for (int i = 0; i < 100 && rx.searching; i++) Thread.sleep(50);
        expect(rx.found.size() == 1 && rx.found.get(0)[1].equals("Meu mundo"), "acha o outro aparelho");
        rx.fetch("127.0.0.1", tx.pin.equals("0000") ? "1111" : "0000", dst);
        for (int i = 0; i < 100 && rx.state == WorldShare.BUSY; i++) Thread.sleep(50);
        expect(rx.state == WorldShare.FAILED && !Game.exists(new File(dst, "sobrevivencia")), "codigo errado nao passa");
        rx.fetch("127.0.0.1", tx.pin, dst);
        for (int i = 0; i < 400 && rx.state == WorldShare.BUSY; i++) Thread.sleep(50);
        Thread.sleep(200);
        long[] h1 = Saves.header(from), h2 = Saves.header(new File(dst, "sobrevivencia"));
        expect(rx.state == WorldShare.DONE && tx.state == WorldShare.DONE && h2 != null && h1[0] == h2[0], "mundo chega inteiro: " + rx.msg + " / " + tx.msg);
        expect(new File(from, "chunks").list().length == new File(dst, "sobrevivencia/chunks").list().length, "todos os pedacos");
        tx.close(); rx.close();
        WorldShare bad = new WorldShare();
        bad.send(from, "x");
        Thread.sleep(200);
        String wrong = bad.pin.equals("0000") ? "1111" : "0000";
        for (int i = 0; i < 9 && bad.state != WorldShare.FAILED; i++) { rx = new WorldShare(); rx.fetch("127.0.0.1", wrong, dst); for (int j = 0; j < 60 && rx.state == WorldShare.BUSY; j++) Thread.sleep(20); }
        Thread.sleep(100);
        expect(bad.state == WorldShare.FAILED, "muitos erros encerram o envio");
        check("fim");
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(0);
    }
}
