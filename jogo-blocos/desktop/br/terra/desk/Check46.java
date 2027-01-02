package br.terra.desk;

import br.terra.core.*;
import java.io.File;

/** Testes da 4.6: balao, argolas, defesa do cristal, amizade, chuva e ceu. */
public final class Check46 extends Check45 {
    static Mob board(int type) {
        Mob v = add(type, 0, F + 1.05, 0);
        g.boardTest(v);
        return v;
    }

    static void balloon() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5); big(20, 24); noon();
        Mob v = board(Mob.BALLOON);
        ui.onPadButton(D1, Ui.AK_A, true); run(150); ui.onPadButton(D1, Ui.AK_A, false);
        run(90);
        double y = v.y;
        expect(y > F + 7, "o balão sobe (" + (y - F) + ")");
        shot("a_balao");
        run(300);
        expect(Math.abs(v.y - y) < 0.1, "sem apertar nada fica parado no ar (" + (v.y - y) + ")");
        Game.Mark m = new Game.Mark(); m.name = "Ilha do Céu"; m.x = bx + 60; m.y = 55; m.z = bz; g.marks.add(m);
        run(3); shot("a_altura");
        ui.onPadButton(D1, Ui.AK_B, true);
        for (int i = 0; i < 900 && g.ridingBoat() != null; i++) frame();
        ui.onPadButton(D1, Ui.AK_B, false);
        expect(g.ridingBoat() == null && g.p.y < F + 2.5 && g.p.health > 19, "Bola desce e sai no chão");
        g.marks.clear();
    }

    /** Pilota sozinho ate a proxima argola. */
    static void fly(int dev, int j) {
        if (!g.trials.on()) return;
        Entity e = g.playerEntity(j);
        double[] q = g.trials.target(j);
        g.bind(j);
        g.p.yaw = (float) Math.atan2(-(q[0] - e.x), -(q[2] - e.z));
        g.bind(0);
        double d = q[1] - e.y - 1.2;
        ui.onAxes(dev, 0, -1, 0, 0, 0, 0);
        ui.onPadButton(dev, Ui.AK_A, d > 0.6);
        ui.onPadButton(dev, Ui.AK_B, d < -0.6);
    }

    static void free(int dev) {
        ui.onAxes(dev, 0, 0, 0, 0, 0, 0); ui.onPadButton(dev, Ui.AK_A, false); ui.onPadButton(dev, Ui.AK_B, false);
    }

    static void rings() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5); big(20, 24); noon(); at(0.5, F + 1.05, 0.5);
        double hx = g.p.x, hy = g.p.y, hz = g.p.z;
        pad(D1, Ui.AK_START); run(3);
        expect(ui.point("Minijogos"), "minijogos na pausa de 1 jogador"); shot("b_pausa");
        pad(D1, Ui.AK_A); run(3); shot("b_lista");
        expect(ui.point("Corrida de balão"), "corrida na lista"); pad(D1, Ui.AK_A); run(5);
        expect(g.trials.kind == Trials.RINGS, "corrida começa");
        int mobs = g.mobs.size();
        run(60); shot("b_conta"); run(200);
        shot("b_argola");
        int n = 0;
        for (; n < 7000 && g.trials.on(); n++) { fly(D1, 0); frame(); if (n == 200) shot("b_voo"); }
        free(D1); run(10);
        expect(g.records.who(Records.RINGS, 0) != null, "recorde em " + n / 60 + " s: " + g.records.value(Records.RINGS, 0));
        expect(Math.hypot(g.p.x - hx, g.p.z - hz) < 1 && Math.abs(g.p.y - hy) < 1 && g.ridingBoat() == null, "volta para onde estava");
        run(60);
        expect(g.p.health > 19 && count(Mob.BALLOON) == 0, "sem queda e sem balão sobrando");
        // guardar no meio da corrida devolve ao chao
        expect(g.trials.start(Trials.RINGS) == null, "de novo"); run(30); g.save();
        expect(!g.trials.on() && Math.abs(g.p.y - hy) < 1, "salvar no meio volta ao chão");
    }

    static void defence() throws Exception {
        mode(false); goTo(bx + 0.5, F + 1, bz + 0.5); big(24, 20); noon(); at(0.5, F + 1.05, 0.5);
        g.difficulty = 0;
        expect(g.trials.start(Trials.DEFENCE) != null, "no Pacífico recusa");
        g.difficulty = 1;
        String err = g.trials.start(Trials.DEFENCE);
        expect(err == null, "defesa começa: " + err);
        run(10); at(4.5, F + 1.05, 4.5); look(0.5, F + 1.8, 0.5); shot("c_cristal");
        run(600);
        expect(g.trials.wave == 1 && g.trials.left > 0, "onda 1 (" + g.trials.left + ")");
        // sem ninguem defender, os monstros batem no cristal, mesmo de dia
        at(-20, F + 1.05, -20); g.p.health = 20; float hp = g.trials.hp;
        int k = 0;
        for (; k < 2400 && g.trials.hp == hp && g.trials.on(); k++) { g.p.health = 20; frame(); }
        expect(g.trials.hp < hp, "monstros chegam ao cristal (" + k / 60 + " s)");
        look(0.5, F + 1.8, 0.5); at(5, F + 1.05, 5); look(0.5, F + 1.8, 0.5); shot("c_ataque");
        int em = cnt(Items.EMERALD), most = 0;
        for (int i = 0; i < 60 * 400 && g.trials.on(); i++) {
            g.p.health = 20; g.trials.hp = Math.max(g.trials.hp, 50);
            g.trials.pause = Math.min(g.trials.pause, 1);
            int q = 0;
            if (i % 30 == 0) for (Mob m : new java.util.ArrayList<Mob>(g.mobs)) if (m.siege) { q++; m.health = 0; }
            most = Math.max(most, q);
            frame();
        }
        expect(!g.trials.on() && g.records.who(Records.DEFENCE, 0) != null, "oito ondas: " + g.records.value(Records.DEFENCE, 0) + ", até " + most + " juntos");
        int left = 0; for (Mob m : g.mobs) if (m.siege) left++;
        expect(left == 0, "sem monstro sobrando");
        at(0.5, F + 1.05, 0.5); run(90);
        expect(cnt(Items.EMERALD) > em, "prêmio: " + (cnt(Items.EMERALD) - em) + " esmeraldas");
        menu("Livro"); pad(D1, Ui.AK_L1); run(2); shot("c_livro1"); pad(D1, Ui.AK_L1); run(2); shot("c_livro2"); pad(D1, Ui.AK_L1); run(2); shot("c_livro3"); pad(D1, Ui.AK_B); pad(D1, Ui.AK_B); run(3);
        menu("Opções", "Jogo"); expect(ui.point("Chuva"), "opção da chuva"); run(2); shot("c_opcoes"); pad(D1, Ui.AK_B); pad(D1, Ui.AK_B); pad(D1, Ui.AK_B); run(3);
        // derrota
        big(24, 20); expect(g.trials.start(Trials.DEFENCE) == null, "outra vez");
        g.trials.pause = 1; run(150); g.trials.hp = 0; run(3);
        expect(!g.trials.on(), "cristal quebrado encerra: " + g.message);
    }

    static void pets() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5); big(12, 16); noon();
        Mob d = add(Mob.DOG, 0, F + 1.05, -2); d.tamed = true; d.owner = 0; d.name = "Bolota"; d.sitting = true;
        g.careMob = d;
        for (int i = 0; i < 60 && d.friend() < 3; i++) { d.happy = 20; g.care(1); }
        expect(d.friend() == 3, "amizade no máximo (" + d.love + ")");
        int before = d.love; d.happy = 100; g.care(0);
        expect(d.love == before, "carinho demais não conta");
        at(0.5, F + 1.05, 1.5); look(0, F + 1.4, -2); run(10); shot("d_bicho"); pad(D1, Ui.AK_B); g.careMob = d;
        g.save();
        Game o = new Game(new File(data, "sobrevivencia"), Game.SURVIVAL, false);
        int love = -1; for (Mob m : o.mobs) if (m.type == Mob.DOG && m.name.equals("Bolota")) love = m.love;
        expect(love == d.love, "amizade fica guardada (" + love + ")");
    }

    static void sky() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5); big(20, 24);
        // quanto chove: muitos dias so de clima
        for (int opt = 0; opt < 3; opt++) {
            Game.rainOpt = opt; g.raining = false; g.weatherTime = 1;
            double wet = 0, all = 0; int times = 0; boolean was = false;
            for (int i = 0; i < 400000; i++) { g.weatherTest(0.5f); all += 0.5; if (g.raining) wet += 0.5; if (g.raining && !was) times++; was = g.raining; }
            double pct = 100 * wet / all;
            System.out.println("  chuva " + opt + ": " + Math.round(pct * 10) / 10.0 + "% do tempo, a cada " + (times == 0 ? "-" : Math.round(all / times / 60) + " min"));
            expect(opt == 0 ? pct < 6 && pct > 1 : opt == 1 ? pct > 12 : pct < 0.1, "chuva na opção " + opt);
        }
        Game.rainOpt = 0;
        g.time = (Math.floor(g.time / Game.DAY_LENGTH) + 1.12) * Game.DAY_LENGTH;
        g.raining = true; g.rainLevel = 0; g.weatherTime = 0.01f; run(3);
        expect(!g.raining && g.rainbowT > 50, "arco-íris depois da chuva");
        g.rainLevel = 0;
        g.p.yaw = (float) (Math.PI / 2); g.pitch = 0.35f; run(2); shot("e_arco1");
        g.p.yaw = (float) (-Math.PI / 2); run(2); shot("e_arco2");
        g.rainbowT = 0;
        while (g.day() % 5 != 3) g.time += Game.DAY_LENGTH;
        g.time = (Math.floor(g.time / Game.DAY_LENGTH) + 0.75) * Game.DAY_LENGTH; g.raining = false; g.rainLevel = 0; run(5);
        expect(g.starNight(), "noite de estrelas: " + g.message);
        for (int i = 0; i < 3; i++) { run(23); g.pitch = 0.7f; shot("e_estrelas" + i); }
    }

    /** Controle remoto da TV: segurar play sobe, olhar para baixo e andar desce, OK no chao sai. */
    static void remote() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5); big(20, 24); noon();
        Mob v = board(Mob.BALLOON);
        ui.onKey(Ui.K_PLAY, true, false); run(150); shot("g_remoto"); ui.onKey(Ui.K_PLAY, false, false); run(60);
        double y = v.y;
        expect(y > F + 6, "remoto: play sobe (" + (y - F) + ")");
        g.pitch = -0.9f;
        ui.onKey(Ui.K_UP, true, false); for (int i = 0; i < 400 && !v.onGround; i++) { g.pitch = -0.9f; frame(); } ui.onKey(Ui.K_UP, false, false); run(20);
        expect(v.onGround, "remoto: olhar para baixo e andar desce (" + (v.y - F) + ")");
        ui.onKey(Ui.K_OK, true, false); run(3); ui.onKey(Ui.K_OK, false, false); run(20);
        expect(g.ridingBoat() == null, "remoto: OK sai do balão");
        g.mobs.clear(); v = board(Mob.CAR); run(20);
        ui.onKey(Ui.K_UP, true, false); run(40); ui.onKey(Ui.K_UP, false, false);
        expect(Math.hypot(v.x - bx, v.z - bz) > 2, "remoto: dirige o carrinho"); run(60);
        ui.onKey(Ui.K_OK, true, false); run(3); ui.onKey(Ui.K_OK, false, false); run(10);
        expect(g.ridingBoat() == null, "remoto: OK sai do carrinho"); g.mobs.clear();
    }

    /** Camera calma: vira devagar, sem mexer no horizonte. */
    static void calm() throws Exception {
        goTo(bx + 0.5, F + 1, bz + 0.5); mode(true); big(26, 20); noon();
        double[] turn = new double[2], tilt = new double[2];
        for (int k = 0; k < 2; k++) {
            Fair.calm = k == 1;
            big(26, 20); g.fair.tracks.clear();
            w.set(bx, F + 1, bz, Blocks.COASTER, 0); g.placeTest(bx, F + 1, bz, Blocks.COASTER, 0);
            ui.onPadButton(D1, Ui.AK_B, true); run(6); g.fair.useStation(bx, F + 1, bz); ui.onPadButton(D1, Ui.AK_B, false); run(6);
            g.fair.useStation(bx, F + 1, bz); g.pitch = 0;
            float py = g.p.yaw, pp = 0;
            for (int i = 0; i < 1500 && g.fair.ride[0] == 1; i++) {
                frame();
                double d = Math.abs(Math.IEEEremainder(g.p.yaw - py, 2 * Math.PI));
                turn[k] = Math.max(turn[k], d); tilt[k] = Math.max(tilt[k], Math.abs(g.pitch));
                py = g.p.yaw;
            }
            if (g.fair.ride[0] == 1) g.fair.ride[0] = 0;
        }
        Fair.calm = false; mode(false);
        expect(tilt[0] > 0.05 && tilt[1] < 0.01, "horizonte parado (" + tilt[0] + " / " + tilt[1] + ")");
        expect(turn[1] < turn[0] && turn[1] > 0, "vira mais devagar (" + turn[0] + " / " + turn[1] + ")");
    }

    static void duo() throws Exception {
        mode(false); goTo(bx + 0.5, F + 1, bz + 0.5); big(24, 24); noon(); g.difficulty = 1;
        pad(D2, Ui.AK_A); run(30); pad(D2, Ui.AK_A); run(60);
        expect(g.players == 2, "dois jogadores");
        // carona: com o balao pousado e o piloto sem apertar nada, o passageiro consegue sair
        Mob v = board(Mob.BALLOON); g.bind(1); g.boardTest(v); g.bind(0); run(60);
        expect(v.rider == 0 && v.rider2 == 1, "os dois no balão");
        ui.onPadButton(D2, Ui.AK_B, true); run(5); ui.onPadButton(D2, Ui.AK_B, false); run(5);
        expect(v.rider2 < 0 && v.rider == 0, "o passageiro sai no chão");
        g.leaveTest(); g.mobs.clear();
        expect(g.trials.start(Trials.RINGS) == null && count(Mob.BALLOON) == 2, "dois balões"); run(230);
        shot("f_argolas");
        for (int n = 0; n < 7000 && g.trials.on(); n++) { fly(D1, 0); if (n % 3 == 0) fly(D2, 1); frame(); }
        free(D1); free(D2); run(30);
        expect(g.mini.wins[0] + g.mini.wins[1] == 1, "um vencedor: " + g.message);
        expect(g.playerEntity(0).y < F + 3 && g.playerEntity(1).y < F + 3, "os dois no chão");
        expect(g.trials.start(Trials.DEFENCE) == null, "defesa em dupla"); run(700);
        expect(g.trials.left >= 4, "mais monstros em dupla (" + g.trials.left + ")");
        shot("f_defesa");
        expect(g.mini.start(MiniGames.SNOW) == null && !g.trials.on(), "outro minijogo encerra a defesa");
        g.mini.stop();
        expect(g.trials.start(Trials.DEFENCE) == null, "defesa"); g.removePlayer(); run(5);
        expect(!g.trials.on() && g.players == 1, "tirar o jogador 2 encerra");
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
        if (p.isEmpty() || p.contains("voo")) { balloon(); rings(); }
        if (p.isEmpty() || p.contains("defesa")) { defence(); noon(); }
        if (p.isEmpty() || p.contains("ceu")) { pets(); sky(); noon(); }
        if (p.isEmpty() || p.contains("remoto")) { remote(); calm(); }
        if (p.isEmpty() || p.contains("dupla")) duo();
        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : fails + " FALHAS");
        System.exit(0);
    }
}
