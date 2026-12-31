package br.terra.desk;

import br.terra.core.*;
import java.io.File;

/** Testes da 3.8: mergulho com controle, controle remoto e toque; ar, saida da agua e visual. */
public final class Check38 extends Harness {
    static Game g;
    static int bx, bz;

    static void put(double y, float pitch) {
        g.p.x = bx + 0.5; g.p.z = bz + 5.5; g.p.y = y;
        g.p.vx = g.p.vy = g.p.vz = 0; g.p.yaw = 0; g.pitch = pitch;
        g.p.diving = false; g.p.air = 15; g.p.health = 20; g.food = 20;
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
        g.time = Game.DAY_LENGTH * 0.3;
        World w = g.world;
        bx = (int) Math.floor(g.p.x); bz = (int) Math.floor(g.p.z);
        // piscina de 12 de fundura no nivel do mar, com margem
        for (int x = -9; x <= 9; x++) for (int z = -12; z <= 12; z++) for (int y = 11; y < 45; y++) {
            boolean in = Math.abs(x) < 8 && z > -10 && z < 11;
            w.set(bx + x, y, bz + z, y > WorldGen.SEA ? 0 : !in ? Blocks.GRASS : y == 11 ? Blocks.SAND : Blocks.WATER);
        }
        for (int k = 0; k < 9; k++) w.set(bx - 6 + k * 3 / 2, 12, bz - 3 - k % 4, k % 3 == 0 ? Blocks.KELP : Blocks.CORAL + k % 3);
        g.mobs.clear();
        int top = WorldGen.SEA + 1;
        pad(D1, Ui.AK_R1);

        // solto na superficie, sem apertar nada: boia
        put(top - 1, 0);
        run(240);
        expect(!g.headInWater() && g.p.inWater, "sem apertar nada, boia com a cabeca de fora (y " + g.p.y + ")");
        shot("f0_boiando");
        // Bola mergulha
        ui.onPadButton(D1, Ui.AK_B, true);
        run(90);
        ui.onPadButton(D1, Ui.AK_B, false);
        double y1 = g.p.y;
        expect(y1 < top - 4 && g.headInWater(), "Bola mergulha (y " + y1 + ")");
        run(300);
        g.mobs.clear();
        System.out.printf("5 s parado embaixo: y %.2f -> %.2f, ar %.1f%n", y1, g.p.y, g.p.air);
        expect(Math.abs(g.p.y - y1) < 0.6 && g.headInWater(), "fica debaixo d'agua sem voltar sozinho");
        shot("f1_embaixo");
        // nada para onde olha
        g.pitch = 0;
        double z0 = g.p.z;
        y1 = g.p.y;
        ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
        run(60);
        double slow = z0 - g.p.z;
        expect(slow > 2 && Math.abs(g.p.y - y1) < 0.4, "nada reto sem subir (" + slow + " blocos em 1 s)");
        put(top - 6, 0); g.p.diving = true;
        pad(D1, Ui.AK_THUMBL);
        z0 = g.p.z;
        run(60);
        expect(z0 - g.p.z > slow * 1.25, "L3 nada mais rapido (" + (z0 - g.p.z) + ")");
        g.thirdPerson = true;
        shot("f2_nadando_fora");
        g.thirdPerson = false;
        // olhar para baixo e nadar mergulha
        put(top - 1, -0.9f);
        run(90);
        expect(g.p.y < top - 3, "olhar para baixo e nadar mergulha (y " + g.p.y + ")");
        g.pitch = 0.9f;
        run(150);
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        run(60);
        expect(!g.headInWater(), "olhar para cima e nadar volta a superficie (y " + g.p.y + ")");
        // X sobe
        put(top - 8, 0); g.p.diving = true;
        run(10);
        ui.onPadButton(D1, Ui.AK_A, true);
        run(200);
        ui.onPadButton(D1, Ui.AK_A, false);
        run(60);
        expect(!g.headInWater(), "X volta a superficie");
        // margem
        put(top - 1.2, 0);
        g.p.z = bz - 6.5;
        ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
        run(150);
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        run(30);
        expect(g.p.onGround && g.p.y >= top - 0.01, "sai da agua pela margem (y " + g.p.y + ")");
        // ar
        put(13, 0); run(2); g.p.diving = true; g.p.air = 6;
        run(60);
        float air = g.p.air;
        w.set((int) Math.floor(g.p.x) + 1, 12, (int) Math.floor(g.p.z), Blocks.ANEMONE);
        run(60);
        expect(air < 5.5f && g.p.air > air + 2, "anemona da ar (" + air + " -> " + g.p.air + ")");
        shot("f3_anemona");
        // caiu de alto: volta a boiar se nao quis mergulhar
        put(top + 12, 0);
        double low = 99;
        String hurt = "";
        for (int i = 0; i < 300; i++) {
            float was = g.p.health;
            // agua-viva nasce por sorteio e queima: fora deste teste (terra.agua-viva=1 poe uma de proposito)
            if (System.getProperty("terra.agua-viva") == null) g.mobs.clear();
            else if (i == 100) g.mobs.add(new Mob(Mob.JELLY, g.p.x, g.p.y, g.p.z));
            run(1);
            low = Math.min(low, g.p.y);
            if (g.p.health < was) {
                hurt += " vida " + was + ">" + g.p.health + " no quadro " + i + " y " + g.p.y + " ar " + g.p.air;
                for (Mob m : g.mobs) hurt += " [" + m.type + " a " + Math.round(Math.hypot(m.x - g.p.x, m.z - g.p.z)) + "]";
            }
        }
        expect(!g.headInWater() && g.p.health >= 20, "cair na agua nao machuca nem prende embaixo (y " + g.p.y + " topo " + top
                + " fundo " + low + " cabeca " + g.headInWater() + " vida " + g.p.health + hurt + ")");
        // controle remoto
        ui.gamepadMode = false;
        put(top - 1, -0.9f);
        ui.onKey(Ui.K_UP, true, false);
        run(90);
        ui.onKey(Ui.K_UP, false, false);
        y1 = g.p.y;
        run(120);
        expect(y1 < top - 3 && Math.abs(g.p.y - y1) < 0.6, "controle remoto mergulha e fica embaixo (y " + g.p.y + ")");
        // toque: botao Mergulhar
        put(top - 1, 0);
        run(5);
        ui.onTouch(Ui.T_DOWN, 0, 640, 200);
        ui.onTouch(Ui.T_UP, 0, 640, 200);
        frame();
        shot("f4_toque");
        ui.onTouch(Ui.T_DOWN, 0, W - 268, H - 225);
        run(90);
        ui.onTouch(Ui.T_UP, 0, W - 268, H - 225);
        y1 = g.p.y;
        run(120);
        expect(y1 < top - 3 && Math.abs(g.p.y - y1) < 0.6, "toque: Mergulhar funciona (y " + g.p.y + ")");
        // lava continua como antes
        put(30, 0);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) w.set(bx + x, 29, bz + 5 + z, Blocks.LAVA);
        run(5);
        expect(!g.p.diving, "lava nao vira mergulho");
        // som
        double[] hi = new double[2];
        for (int m = 0; m < 2; m++) {
            Audio au = new Audio();
            au.muffled = m == 1;
            short[] b = new short[4096];
            au.render(b, b.length);
            au.render(b, b.length);
            au.play(Audio.BREAK_GLASS);
            au.render(b, b.length);
            for (int i = 1; i < b.length; i++) hi[m] += Math.abs(b[i] - b[i - 1]);
        }
        expect(hi[0] > 0 && hi[1] < hi[0] * 0.5, "som abafado embaixo d'agua");
        check("fim");
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(0);
    }
}
