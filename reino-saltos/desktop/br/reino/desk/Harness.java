package br.reino.desk;

import br.reino.core.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import javax.imageio.ImageIO;
import org.lwjgl.PointerBuffer;
import org.lwjgl.egl.EGL;
import org.lwjgl.egl.EGL10;
import org.lwjgl.egl.EGL12;
import org.lwjgl.opengles.GLES;
import org.lwjgl.opengles.GLES20;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.MemoryStack;

/** Roda o jogo sem tela (EGL + Mesa), simula controles, verifica as regras e salva capturas. */
public final class Harness {
    static final int W = 1280, H = 720;
    static App app;
    static File out, data;
    static int fails, oks;
    static final int PAD1 = 11, PAD2 = 22, REMOTE = 5;

    public static void main(String[] a) throws Exception {
        out = new File(a[0]);
        out.mkdirs();
        data = new File(a[1]);
        data.mkdirs();
        initEgl();
        app = new App(new App.Platform() {
            public File dataDir() { return data; }

            public void exit() { System.out.println("(sair)"); }
        });
        app.batch = new Batch(new LwjglGL());
        app.batch.init(Art.rgba());
        check("GL iniciado", GLES20.glGetError() == 0);

        // ---------------------------------------------------------- telas iniciais
        run(30);
        shot("01_abertura");
        press(PAD1, App.B_JUMP); // novo jogo
        run(5);
        check("tela de jogadores", app.screen == App.PLAYERS);
        shot("02_jogadores");
        press(PAD1, App.B_JUMP); // 1 jogador
        run(10);
        check("escolha de personagem", app.screen == App.CHARSEL);
        press(PAD1, App.B_RIGHT);
        run(20);
        shot("03_personagem");
        press(PAD1, App.B_JUMP);
        run(5);
        check("mapa", app.screen == App.MAP);
        check("escolheu a princesa", app.ses.who[0] == Art.PRINCESS);
        check("progresso salvo", app.saveFile().exists());
        shot("04_mapa");

        // ---------------------------------------------------------- fase 1
        press(PAD1, App.B_JUMP);
        run(10);
        shot("05_intro");
        run(120);
        check("fase comecou", app.screen == App.PLAY && app.world != null);
        shot("06_fase1_inicio");
        World w = app.world;
        World.Player p = w.pl[0];
        float x0 = p.x;
        hold(PAD1, App.B_RIGHT, 40);
        check("anda para a direita", p.x > x0 + 40);
        mechanics();
        // a chegada
        w = app.world;
        p = w.pl[0];
        p.x = w.goalX * 16 - 40;
        p.y = 13 * 16;
        p.vx = 0;
        hold(PAD1, App.B_RIGHT, 60);
        check("chegou no fim da fase", w.state == World.CLEAR);
        run(90);
        shot("07_fase_concluida");
        int guard = 0;
        while (app.screen == App.PLAY && guard++ < 1200) run(10);
        check("voltou ao mapa", app.screen == App.MAP);
        check("fase 2 liberada", app.ses.unlocked == 2 && app.ses.beaten[0]);
        check("foi para a fase 2 no mapa", app.ses.mapNode == 1);
        Session loaded = Session.load(app.saveFile());
        check("salvo no arquivo", loaded != null && loaded.unlocked == 2 && loaded.who[0] == Art.PRINCESS);

        // ---------------------------------------------------------- 2 jogadores
        press(PAD2, App.B_JUMP);
        run(5);
        check("jogador 2 entrou no mapa", app.ses.players == 2 && app.dev[1] == PAD2);
        check("jogador 2 ficou com o heroi", app.ses.who[1] == Art.HERO);
        shot("08_mapa_dupla");
        press(PAD1, App.B_JUMP);
        run(130);
        w = app.world;
        check("dupla na fase", w != null && w.pl[1] != null);
        hold(PAD2, App.B_RIGHT, 30);
        check("controle 2 move o jogador 2", w.pl[1].x > w.pl[0].x + 20);
        coop(w);
        shot("09_dupla_fase2");

        // ---------------------------------------------------------- morte e reinicio
        w = app.world;
        int lives = app.ses.lives;
        for (World.Player q : w.pl) if (q != null) { q.y = 15 * 16 + 60; q.vy = 300; }
        run(20);
        check("cair no buraco custa vida", app.ses.lives < lives);
        guard = 0;
        while (app.screen != App.INTRO && guard++ < 600) run(5);
        check("recomeca a fase", app.screen == App.INTRO);
        run(130);

        // ---------------------------------------------------------- pausa
        press(PAD1, App.B_START);
        run(3);
        check("pausa abre", app.paused);
        shot("10_pausa");
        press(PAD1, App.B_START);
        run(3);
        check("pausa fecha", !app.paused);

        // ---------------------------------------------------------- capturas de todas as fases
        for (int i = 0; i < Levels.COUNT; i++) {
            app.ses.unlocked = 8;
            app.startLevel(i, false);
            run(115);
            World lw = app.world;
            check("fase " + (i + 1) + " carregou", lw != null && lw.lv.index == i);
            shot(String.format("2%d_fase%d_a", i, i + 1));
            // pula para o meio da fase
            if (lw.lv.h > 15) {
                for (World.Player q : lw.pl) if (q != null) { q.x = 14 * 16; q.y = 34 * 16 + 6 * 16; }
            } else {
                for (World.Player q : lw.pl) if (q != null) { q.x = lw.lv.w * 8; q.y = 2 * 16; q.vy = 0; q.invuln = 99; }
            }
            lw.snapCamera();
            run(40);
            shot(String.format("2%d_fase%d_b", i, i + 1));
        }

        // ---------------------------------------------------------- chefe
        boss();

        // ---------------------------------------------------------- toque e celular
        app.onTouch(App.T_DOWN, 1, 100, 650, W, H);
        app.onTouch(App.T_UP, 1, 100, 650, W, H);
        run(10);
        check("modo toque", app.touchMode);
        app.ses.unlocked = 8;
        app.startLevel(0, false);
        run(130);
        float tx = app.world.pl[0].x;
        app.onTouch(App.T_DOWN, 2, 270, 650, W, H); // seta direita
        run(40);
        check("toque anda", app.world.pl[0].x > tx + 20);
        app.onTouch(App.T_UP, 2, 270, 650, W, H);
        shot("40_toque");

        // ---------------------------------------------------------- audio
        audioTest();

        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM (" + oks + ")" : "FALHAS: " + fails + " (ok " + oks + ")");
        System.exit(fails == 0 ? 0 : 1);
    }

    // ================================================================== mecanicas (usando a fase 1)
    static void mechanics() throws Exception {
        World w = app.world;
        World.Player p = w.pl[0];
        // bloco premiado: bate a cabeca no ? em (12,9)
        int coins = app.ses.coins;
        p.invuln = 99; // inimigos da fase nao atrapalham os testes de bloco
        p.x = 12 * 16 + 8;
        p.y = 13 * 16;
        p.vx = 0;
        p.vy = 0;
        press(PAD1, App.B_JUMP, 25);
        run(30);
        check("bloco ? da moeda", app.ses.coins == coins + 1 && w.lv.at(12, 9) == 'u');
        // bloco de poder M em (20,9): sai a maca (pequena)
        p.x = 20 * 16 + 8;
        p.y = 13 * 16;
        p.vx = 0;
        press(PAD1, App.B_JUMP, 25);
        run(50);
        World.Item apple = null;
        for (World.Item it : w.items) if (it.type == World.Item.APPLE) apple = it;
        check("maca dourada saiu do bloco", apple != null);
        if (apple != null) {
            p.x = apple.x;
            p.y = apple.y;
            run(40);
        }
        check("ficou grande com a maca", p.power == 1);
        p.invuln = 0;
        shot("11_grande");
        // pisar numa bolota
        World.Enemy e = null;
        for (World.Enemy en : w.enemies) if (en.type == World.Enemy.ACORN && !en.dead) { e = en; break; }
        check("tem bolota", e != null);
        int score = app.ses.score;
        if (e != null) {
            e.active = true;
            p.x = e.x;
            p.y = e.y - e.h - 30;
            p.prevY = p.y;
            p.vy = 120;
            p.invuln = 0;
            run(20);
            check("pisar derrota a bolota", e.dead && e.squashed);
            check("pisar da pontos", app.ses.score > score);
        }
        // levar dano: grande -> pequeno
        World.Enemy e2 = null;
        for (World.Enemy en : w.enemies) if (en.type == World.Enemy.ACORN && !en.dead) { e2 = en; break; }
        if (e2 != null) {
            e2.active = true;
            p.invuln = 0;
            p.transform = 0;
            p.x = e2.x - 4;
            p.y = e2.y;
            p.vy = 0;
            run(3);
            check("dano faz encolher", p.power == 0 && p.invuln > 0);
            e2.remove = true; // senao a bolota volta a atacar quando a invencibilidade acaba
            p.invuln = 99; // outras bolotas por perto
            run(150);
        }
        // caracol vira casco, chute
        World.Enemy sn = null;
        for (World.Enemy en : w.enemies) if (en.type == World.Enemy.SNAIL && !en.dead) { sn = en; break; }
        check("tem caracol", sn != null);
        if (sn != null) {
            sn.active = true;
            p.invuln = 0;
            p.x = sn.x;
            p.y = sn.y - sn.h - 30;
            p.prevY = p.y;
            p.vy = 150;
            run(12);
            check("caracol vira casco", sn.type == World.Enemy.SHELL);
            p.x = sn.x - 60; // sai de cima para nao chutar sem querer
            p.vy = 0;
            run(30);
            sn.state = 0;
            sn.vx = 0;
            p.invuln = 0;
            p.x = sn.x - 10;
            p.y = sn.y;
            p.vy = 0;
            run(4);
            check("chutar o casco", sn.state == 1 && Math.abs(sn.vx) > 100);
            p.invuln = 99; // o casco pode voltar quicando
            run(40);
            sn.remove = true;
        }
        novidades13(w, p);
        // flor de faisca
        p.power = 2;
        p.setSize();
        p.invuln = 99;
        World.Enemy t = null;
        for (World.Enemy en : w.enemies) if (en.type == World.Enemy.ACORN && !en.dead) { t = en; break; }
        if (t != null) {
            for (World.Enemy o : w.enemies) if (o != t) o.remove = true; // so o alvo no caminho
            t.active = true;
            t.x = 70 * 16 + 8;
            t.y = 13 * 16;
            t.vx = 0;
            p.x = 66 * 16;
            p.y = 13 * 16;
            p.left = false;
            p.vx = 0;
            w.snapCamera();
            run(2);
            press(PAD1, App.B_RUN, 3);
            run(2);
            check("faisca sai", w.sparks.size() > 0);
            run(60);
            check("faisca derrota a bolota", t.dead);
            shot("12_faisca");
        }
        // pena: planar
        p.power = 3;
        p.setSize();
        p.x = 140 * 16;
        p.y = 4 * 16;
        p.vy = 0;
        p.invuln = 99;
        app.onButton(PAD1, App.B_JUMP, true);
        run(40);
        check("pena faz planar", p.gliding && p.vy <= World.GLIDE_FALL + 1);
        shot("13_planando");
        app.onButton(PAD1, App.B_JUMP, false);
        p.invuln = 0;
        // mola em (84,12)
        p.power = 1;
        p.setSize();
        p.x = 84 * 16 + 8;
        p.y = 11 * 16;
        p.vy = 50;
        app.onButton(PAD1, App.B_JUMP, true);
        float vy = 0;
        for (int k = 0; k < 20; k++) { run(1); vy = Math.min(vy, p.vy); }
        check("mola lanca para cima", vy < -300);
        run(30);
        app.onButton(PAD1, App.B_JUMP, false);
        // bandeira do meio
        p.x = 78 * 16 + 8;
        p.y = 13 * 16;
        p.vy = 0;
        run(5);
        check("bandeira do meio", w.checkReached);
        // estrela
        int st = w.stars;
        p.x = 53 * 16 + 8;
        p.y = 6 * 16;
        p.vy = 0;
        run(3);
        check("pegou estrela", w.stars != st);
        // tijolo quebra quando grande
        p.invuln = 99;
        p.power = 1;
        p.setSize();
        p.x = 126 * 16 + 8;
        p.y = 13 * 16;
        p.vy = 0;
        p.vx = 0;
        run(10);
        press(PAD1, App.B_JUMP, 30);
        run(30);
        check("grande quebra tijolo", w.lv.at(126, 8) == '.');
        run(60);
    }

    static void coop(World w) {
        World.Player a = w.pl[0], b = w.pl[1];
        // ninguem sai da tela
        a.x = 20 * 16;
        b.x = 20 * 16;
        hold(PAD2, App.B_RIGHT, 200);
        float spread = Math.abs(b.x - a.x);
        check("dupla nao se separa alem da tela", spread < w.viewW);
        // um cai, volta na bolha
        int lives = app.ses.lives;
        b.y = 16 * 16 + 40;
        b.vy = 300;
        run(10);
        check("jogador 2 caiu", b.dead && app.ses.lives == lives - 1);
        run(180);
        check("jogador 2 volta na bolha", !b.dead && (b.bubble > 0 || b.invuln > 0));
        run(200);
        check("jogador 1 continua vivo", !a.dead && w.state == World.PLAY);
    }

    static void boss() throws Exception {
        app.ses.unlocked = 8;
        app.startLevel(7, false);
        run(130);
        World w = app.world;
        check("castelo tem chefe", w.boss != null && w.lv.arenaX > 0);
        for (World.Player q : w.pl) if (q != null) { q.x = w.lv.arenaX * 16 + 60; q.y = 13 * 16; q.invuln = 0; q.power = 1; q.setSize(); }
        run(20);
        check("arena fecha e chefe acorda", w.bossActive && w.lv.at(w.lv.arenaX - 1, 10) == 'C');
        run(60);
        shot("30_chefe");
        World.Enemy bo = w.boss;
        int stomps = 0;
        for (int k = 0; k < 10 && !bo.dead; k++) {
            stomps++;
            for (World.Player q : w.pl) if (q != null) q.invuln = 5;
            bo.invuln = 0;
            World.Player p = w.pl[0];
            p.x = bo.x;
            p.y = bo.y - bo.h - 20;
            p.prevY = p.y;
            p.vy = 150;
            run(6);
            run(100);
        }
        check("chefe derrotado com pisoes (" + stomps + ")", bo.dead && w.bossDefeated && stomps <= 5);
        World.Item crown = null;
        for (World.Item it : w.items) if (it.type == World.Item.CROWN) crown = it;
        check("coroa apareceu", crown != null);
        run(60);
        shot("31_coroa");
        if (crown != null) {
            World.Player p = w.pl[0];
            p.x = crown.x;
            p.y = crown.y;
            run(5);
        }
        check("pegou a coroa", w.state == World.WON);
        int guard = 0;
        while (app.screen == App.PLAY && guard++ < 400) run(5);
        check("final do jogo", app.screen == App.ENDING && app.ses.finished);
        run(300);
        shot("32_final");
        press(PAD1, App.B_JUMP);
        run(5);
        check("volta ao mapa depois do final", app.screen == App.MAP);
    }

    static void audioTest() throws Exception {
        Audio au = new Audio();
        short[] buf = new short[22050];
        int[] songs = {Audio.M_TITLE, Audio.M_MAP, Audio.M_FIELD, Audio.M_FOREST, Audio.M_CAVE, Audio.M_SKY, Audio.M_SWAMP,
            Audio.M_ICE, Audio.M_CASTLE, Audio.M_BOSS, Audio.M_CLEAR, Audio.M_ENDING};
        boolean allOk = true;
        short[] demo = new short[22050 * 8];
        for (int s : songs) {
            au.music(s);
            long energy = 0;
            int peak = 0;
            for (int k = 0; k < 4; k++) {
                au.render(buf, buf.length);
                for (short v : buf) {
                    energy += Math.abs(v);
                    peak = Math.max(peak, Math.abs(v));
                }
            }
            if (energy == 0 || peak >= 32767) allOk = false;
        }
        check("musicas tocam sem estourar", allOk);
        for (int id = 1; id <= 29; id++) au.play(id);
        au.render(buf, buf.length);
        boolean sfxOk = false;
        for (short v : buf) if (v != 0) sfxOk = true;
        check("efeitos sonoros", sfxOk);
        au.music(Audio.M_FIELD);
        au.render(demo, demo.length);
        writeWav(new File(out, "musica_campo.wav"), demo);
    }

    // ================================================================== ajuda
    /** Recursos da versao 1.3: pegar/arremessar, arrancada, giro, agachar. */
    static void novidades13(World w, World.Player p) throws Exception {
        for (World.Enemy o : w.enemies) o.remove = true;
        run(2);
        p.power = 0;
        p.crouch = false;
        p.setSize();
        // pegar e arremessar a concha
        World.Enemy s2 = new World.Enemy();
        s2.type = World.Enemy.SHELL;
        s2.w = 14;
        s2.h = 13;
        s2.x = 66 * 16 + 8;
        s2.y = 13 * 16;
        s2.active = true;
        w.enemies.add(s2);
        p.x = s2.x - 10;
        p.y = 13 * 16;
        p.vx = 0;
        p.vy = 0;
        p.left = false;
        p.invuln = 0;
        app.onButton(PAD1, App.B_RUN, true);
        run(3);
        check("pegar a concha segurando correr", p.carry == s2 && s2.state == 3);
        run(10);
        check("concha acompanha as maos", Math.abs(s2.x - p.x) < 14);
        check("pose de carregar", p.pose == Art.P_HOLD);
        app.onButton(PAD1, App.B_RUN, false);
        run(2);
        check("soltar correr arremessa a concha", p.carry == null && s2.state == 1 && Math.abs(s2.vx) > 100);
        p.invuln = 99;
        run(20);
        s2.remove = true;
        run(2);
        // arrancada: correndo no maximo enche o medidor e passa da velocidade de corrida
        p.x = 60 * 16;
        p.y = 13 * 16;
        p.vx = 0;
        p.vy = 0;
        p.pmeter = 0;
        app.onButton(PAD1, App.B_RIGHT, true);
        app.onButton(PAD1, App.B_RUN, true);
        float maxV = 0;
        for (int i = 0; i < 85; i++) { run(1); maxV = Math.max(maxV, p.vx); }
        check("medidor de arrancada enche", p.pmeter >= 1);
        check("arrancada passa da corrida", maxV > World.RUN + 20);
        check("pose de arrancada", p.pose >= Art.P_SPR1 && p.pose <= Art.P_SPR3);
        shot("14_arrancada");
        app.onButton(PAD1, App.B_RIGHT, false);
        app.onButton(PAD1, App.B_RUN, false);
        run(40);
        // pulo giratorio: derrota o espinhudo sem machucar
        p.x = 62 * 16;
        p.y = 13 * 16;
        p.vx = 0;
        p.vy = 0;
        run(5);
        app.onButton(PAD1, App.B_SPIN, true);
        run(3);
        check("pulo giratorio", p.spinning && p.vy < 0);
        app.onButton(PAD1, App.B_SPIN, false);
        shot("15_giro");
        run(60);
        check("giro acaba ao pousar", !p.spinning && p.ground);
        World.Enemy k = new World.Enemy();
        k.type = World.Enemy.SPIKY;
        k.w = 13;
        k.h = 14;
        k.x = 64 * 16 + 8;
        k.y = 13 * 16;
        k.active = true;
        w.enemies.add(k);
        p.x = k.x;
        p.y = k.y - 40;
        p.prevY = p.y;
        p.vy = 150;
        p.spinning = true;
        p.invuln = 0;
        int pw = p.power;
        run(10);
        check("giro derrota o espinhudo", k.remove);
        check("giro em espinho nao machuca", !p.dead && p.power == pw);
        // giro grande quebra tijolo embaixo
        p.power = 1;
        p.setSize();
        p.x = 127 * 16 + 8;
        p.y = 7 * 16 - 4;
        p.prevY = p.y;
        p.vy = 200;
        p.vx = 0;
        p.spinning = true;
        p.invuln = 99;
        run(12);
        check("giro grande quebra tijolo", w.lv.at(127, 8) == '.');
        // agachar
        p.x = 62 * 16;
        p.y = 13 * 16;
        p.vx = 0;
        p.vy = 0;
        p.spinning = false;
        run(30);
        app.onButton(PAD1, App.B_DOWN, true);
        run(3);
        check("agachar abaixa o corpo", p.crouch && p.h == 16 && p.pose == Art.P_CROUCH);
        shot("16_agachado");
        run(40);
        check("agachado olha para baixo", w.look > 20);
        app.onButton(PAD1, App.B_DOWN, false);
        run(3);
        check("levanta ao soltar", !p.crouch && p.h == 26);
        app.onButton(PAD1, App.B_UP, true);
        run(50);
        check("olhar para cima", p.pose == Art.P_LOOKUP && w.look < -20);
        app.onButton(PAD1, App.B_UP, false);
        run(30);
        p.power = 0;
        p.setSize();
        p.invuln = 99;
    }

    static void check(String what, boolean ok) {
        if (ok) oks++;
        else fails++;
        System.out.println((ok ? "  ok    " : "  FALHA ") + what);
    }

    static void frame() {
        app.tick(1f / 60);
        app.render(W, H);
    }

    static void run(int n) {
        for (int i = 0; i < n; i++) frame();
    }

    static void press(int dev, int btn) { press(dev, btn, 2); }

    static void press(int dev, int btn, int frames) {
        app.onButton(dev, btn, true);
        run(frames);
        app.onButton(dev, btn, false);
    }

    static void hold(int dev, int btn, int frames) {
        app.onButton(dev, btn, true);
        run(frames);
        app.onButton(dev, btn, false);
    }

    static void shot(String name) throws Exception {
        for (int k = 0; k < 40 && app.transitioning() && !app.paused; k++) run(1);
        frame();
        ByteBuffer px = ByteBuffer.allocateDirect(W * H * 4).order(ByteOrder.nativeOrder());
        GLES20.glReadPixels(0, 0, W, H, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, px);
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                int i = ((H - 1 - y) * W + x) * 4;
                img.setRGB(x, y, ((px.get(i) & 255) << 16) | ((px.get(i + 1) & 255) << 8) | (px.get(i + 2) & 255));
            }
        ImageIO.write(img, "png", new File(out, name + ".png"));
    }

    static void writeWav(File f, short[] d) throws Exception {
        java.io.DataOutputStream o = new java.io.DataOutputStream(new java.io.FileOutputStream(f));
        int bytes = d.length * 2;
        o.writeBytes("RIFF"); o.writeInt(Integer.reverseBytes(36 + bytes)); o.writeBytes("WAVEfmt ");
        o.writeInt(Integer.reverseBytes(16)); o.writeShort(Short.reverseBytes((short) 1)); o.writeShort(Short.reverseBytes((short) 1));
        o.writeInt(Integer.reverseBytes(Audio.RATE)); o.writeInt(Integer.reverseBytes(Audio.RATE * 2));
        o.writeShort(Short.reverseBytes((short) 2)); o.writeShort(Short.reverseBytes((short) 16));
        o.writeBytes("data"); o.writeInt(Integer.reverseBytes(bytes));
        for (short v : d) o.writeShort(Short.reverseBytes(v));
        o.close();
    }

    static void initEgl() {
        Configuration.EGL_LIBRARY_NAME.set("libEGL.so.1");
        Configuration.OPENGLES_LIBRARY_NAME.set("libGLESv2.so.2");
        try (MemoryStack st = MemoryStack.stackPush()) {
            long dpy = EGL10.eglGetDisplay(0L);
            IntBuffer maj = st.mallocInt(1), min = st.mallocInt(1);
            if (!EGL10.eglInitialize(dpy, maj, min)) throw new RuntimeException("eglInitialize");
            EGL.createDisplayCapabilities(dpy, maj.get(0), min.get(0));
            IntBuffer attrs = st.ints(0x3033, 0x0001, 0x3040, 0x0004, 0x3024, 8, 0x3023, 8, 0x3022, 8, 0x3025, 16, 0x3038);
            PointerBuffer cfgs = st.mallocPointer(1);
            IntBuffer n = st.mallocInt(1);
            if (!EGL10.eglChooseConfig(dpy, attrs, cfgs, n) || n.get(0) == 0) throw new RuntimeException("eglChooseConfig");
            long cfg = cfgs.get(0);
            EGL12.eglBindAPI(0x30A0);
            long surf = EGL10.eglCreatePbufferSurface(dpy, cfg, st.ints(0x3057, W, 0x3056, H, 0x3038));
            long ctx = EGL10.eglCreateContext(dpy, cfg, 0L, st.ints(0x3098, 2, 0x3038));
            if (surf == 0 || ctx == 0) throw new RuntimeException("superficie/contexto EGL");
            if (!EGL10.eglMakeCurrent(dpy, surf, surf, ctx)) throw new RuntimeException("eglMakeCurrent");
            GLES.createCapabilities();
            System.out.println("GL: " + GLES20.glGetString(GLES20.GL_RENDERER));
        }
    }
}
