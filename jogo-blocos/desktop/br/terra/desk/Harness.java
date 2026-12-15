package br.terra.desk;

import br.terra.core.*;
import java.awt.Graphics2D;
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

/** Roda o jogo sem tela (EGL pbuffer + Mesa), simula entradas e salva capturas. */
public final class Harness {
    static final int W = 1280, H = 720;
    static int[] atlas;
    static Ui ui;
    static Renderer r;
    static File out;
    static int fails;

    public static void main(String[] a) throws Exception {
        out = new File(a[0]);
        out.mkdirs();
        File data = new File(a[1]);
        initEgl();
        atlas = Tex.build();
        saveAtlas();
        r = new Renderer(new LwjglGL());
        r.initGL(atlas);
        check("initGL");
        final File dataDir = data;
        ui = new Ui(new Ui.Platform() {
            public File dataDir() { return dataDir; }
            public void exit() { System.out.println("exit()"); }
            public String lastError() { return ""; }
        }, r);

        shot("01_menu");
        key(Ui.K_DOWN, false);
        key(Ui.K_OK, false);
        shot("02_mundo");
        key(Ui.K_OK, false); // criar / continuar
        if (ui.state == Ui.CONFIRM) key(Ui.K_OK, false);
        int frames = 0;
        long t0 = System.nanoTime();
        while (ui.state == Ui.LOADING && frames < 2000) {
            frame();
            frames++;
            if (frames == 2) shot("03_carregando");
        }
        System.out.printf("carregou em %d quadros, %.1fs%n", frames, (System.nanoTime() - t0) / 1e9);
        expect(ui.state == Ui.PLAY, "estado PLAY apos carregar");
        Game g = ui.game;
        System.out.printf("spawn %.2f %.2f %.2f%n", g.p.x, g.p.y, g.p.z);
        run(90);
        System.out.printf("apos cair: y=%.3f onGround=%b vida=%.0f%n", g.p.y, g.p.onGround, g.p.health);
        expect(g.p.onGround, "jogador no chao");
        shot("04_jogo_dia");

        // andar com o controle remoto
        double x0 = g.p.x, z0 = g.p.z;
        ui.onKey(Ui.K_UP, true, false);
        run(90);
        ui.onKey(Ui.K_UP, false, false);
        double moved = Math.hypot(g.p.x - x0, g.p.z - z0);
        System.out.printf("andou %.2f blocos em 1.5s%n", moved);
        expect(moved > 2, "andar para frente");
        ui.onKey(Ui.K_RIGHT, true, false);
        run(40);
        ui.onKey(Ui.K_RIGHT, false, false);
        shot("05_virou");

        // modo mira: olhar para baixo e quebrar
        key(Ui.K_OK, false);
        expect(ui.aim, "entrou no modo mira");
        ui.onKey(Ui.K_DOWN, true, false);
        run(45);
        ui.onKey(Ui.K_DOWN, false, false);
        System.out.printf("pitch=%.2f alvo=%b bloco=%d%n", g.pitch, g.hasHit, g.hit.block);
        expect(g.hasHit, "mira acerta um bloco");
        shot("06_mira");
        int bx = g.hit.x, by = g.hit.y, bz = g.hit.z, before = g.world.get(bx, by, bz);
        g.selectSlot(8); // mao vazia (sobrevivencia comeca vazio)
        ui.onKey(Ui.K_OK, true, false);
        run(40);
        shot("07_quebrando");
        for (int i = 0; i < 400 && g.world.get(bx, by, bz) == before; i++) frame();
        ui.onKey(Ui.K_OK, false, false);
        run(10);
        System.out.printf("bloco %d -> %d ; mochila terra=%d grama=%d%n", before, g.world.get(bx, by, bz),
                g.inv.total(Blocks.DIRT), g.inv.total(Blocks.GRASS));
        expect(g.world.get(bx, by, bz) != before, "bloco quebrado");
        expect(g.inv.total(Blocks.DIRT) > 0 || g.inv.total(Blocks.SAND) > 0 || g.inv.total(Blocks.GRAVEL) > 0
                || g.inv.total(Blocks.SNOW) > 0, "item coletado");

        // colocar o bloco de volta (toque curto)
        int slot = -1;
        for (int i = 0; i < 9; i++) if (g.inv.id[i] != 0) slot = i;
        g.selectSlot(slot);
        int cnt = g.inv.count[slot];
        run(2);
        System.out.printf("antes de colocar: item=%d alvo=%b (%d,%d,%d) n=(%d,%d,%d) bloco=%d jogador=(%.2f,%.2f,%.2f) mira=%b%n",
                g.selectedItem(), g.hasHit, g.hit.x, g.hit.y, g.hit.z, g.hit.nx, g.hit.ny, g.hit.nz, g.hit.block, g.p.x, g.p.y, g.p.z, ui.aim);
        ui.onKey(Ui.K_OK, true, false);
        run(3);
        ui.onKey(Ui.K_OK, false, false);
        run(3);
        System.out.printf("colocou? contagem %d -> %d%n", cnt, g.inv.count[slot]);
        expect(g.inv.count[slot] < cnt || g.inv.id[slot] == 0, "bloco colocado");
        key(Ui.K_BACK, false);
        expect(!ui.aim, "saiu do modo mira");

        // criaturas e noite
        Mob m = new Mob(Mob.CAPY, g.p.x - Math.sin(g.p.yaw) * 4, g.p.y + 1, g.p.z - Math.cos(g.p.yaw) * 4);
        m.yaw = g.p.yaw + 2.5f;
        g.mobs.add(m);
        Mob sh = new Mob(Mob.SHADOW, g.p.x - Math.sin(g.p.yaw - 0.5) * 6, g.p.y + 1, g.p.z - Math.cos(g.p.yaw - 0.5) * 6);
        g.mobs.add(sh);
        g.pitch = -0.15f;
        run(20);
        shot("08_criaturas");
        g.time = Game.DAY_LENGTH * 0.8;
        run(5);
        shot("09_noite");
        g.time = Game.DAY_LENGTH * 0.1;
        g.mobs.clear();

        // menu rapido, mochila, criacao, pausa, ajuda
        key(Ui.K_BACK, false);
        shot("10_menu_rapido");
        key(Ui.K_BACK, false);
        g.inv.add(Blocks.LOG, 3);
        g.inv.add(Items.MEAT_RAW, 2);
        key(Ui.K_MENU, false);
        shot("11_mochila");
        key(Ui.K_FF, false);
        key(Ui.K_DOWN, false);
        key(Ui.K_OK, false);
        shot("12_criar");
        expect(g.inv.total(Blocks.PLANKS) == 4, "criou 4 tabuas");
        key(Ui.K_BACK, false);
        ui.onKey(Ui.G_START, true, true);
        ui.onKey(Ui.G_START, false, true);
        frame();
        shot("13_pausa");
        ui.point("Como jogar");
        key(Ui.K_OK, false);
        shot("14_ajuda");
        key(Ui.K_BACK, false);
        key(Ui.K_BACK, false);
        expect(ui.state == Ui.PLAY, "voltou ao jogo");

        // configurar controle: troca X e Bola de lugar e confere
        ui.onKey(Ui.G_START, true, true);
        ui.onKey(Ui.G_START, false, true);
        ui.point("Configurar controle");
        key(Ui.K_OK, false);
        shot("20_configurar_controle");
        int[] raw = {Ui.AK_B, Ui.AK_A, Ui.AK_R2, Ui.AK_L2, Ui.AK_X, Ui.AK_Y, Ui.AK_L1, Ui.AK_R1, Ui.AK_START};
        for (int k : raw) { ui.onPadButton(k, true); ui.onPadButton(k, false); frame(); }
        expect(ui.state == Ui.PAUSE, "voltou para a pausa apos configurar");
        key(Ui.K_BACK, false);
        ui.onPadButton(Ui.AK_B, true); // agora B = pular
        frame();
        boolean jumpB = ui.ctl.jump;
        ui.onPadButton(Ui.AK_B, false);
        ui.onPadButton(Ui.AK_A, true); // e A = descer
        frame();
        boolean downA = ui.ctl.down && !ui.ctl.jump;
        ui.onPadButton(Ui.AK_A, false);
        frame();
        expect(jumpB && downA, "botoes remapeados (B pula, A desce)");
        run(40);
        ui.onKey(Ui.G_START, true, true);
        ui.onKey(Ui.G_START, false, true);
        ui.point("Configurar controle");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false); // OK do remoto restaura o padrao
        key(Ui.K_BACK, false);

        // gamepad: analogico, pulo
        ui.onAxes(0, -1, 0.6f, 0, 0, 0);
        ui.onPadButton(Ui.AK_A, true);
        run(40);
        ui.onPadButton(Ui.AK_A, false);
        ui.onAxes(0, 0, 0, 0, 0, 0);
        run(30);
        shot("15_gamepad");

        // agua: teleporta para o mar mais proximo
        boolean water = false;
        for (int rr = 0; rr < 60 && !water; rr += 2)
            for (int i = 0; i < 24 && !water; i++) {
                int x = (int) (g.p.x + Math.cos(i * 0.26) * rr), z = (int) (g.p.z + Math.sin(i * 0.26) * rr);
                if (g.world.loaded(x, z) && g.world.get(x, WorldGen.SEA, z) == Blocks.WATER
                        && g.world.get(x, WorldGen.SEA - 2, z) == Blocks.WATER) {
                    g.p.x = x + 0.5;
                    g.p.z = z + 0.5;
                    g.p.y = WorldGen.SEA - 1.5;
                    water = true;
                }
            }
        if (water) {
            run(3);
            shot("16_submerso");
            run(200);
            System.out.printf("na agua: y=%.2f (mar=%d)%n", g.p.y, WorldGen.SEA);
            shot("17_boiando");
        }

        // salvar e recarregar
        g.p.x = g.spawnX;
        g.p.z = g.spawnZ;
        g.p.y = g.spawnY + 3;
        run(60);
        int sx = (int) Math.floor(g.p.x) + 2, sz = (int) Math.floor(g.p.z);
        int sy = g.world.top(sx, sz) + 1;
        g.world.set(sx, sy, sz, Blocks.RED);
        double px = g.p.x;
        ui.onPause();
        ui.point("Salvar e sair");
        key(Ui.K_OK, false); // salvar e sair
        expect(ui.state == Ui.MAIN && ui.game == null, "voltou ao menu");
        frame();
        key(Ui.K_DOWN, false);
        key(Ui.K_OK, false);
        key(Ui.K_OK, false); // continuar mundo
        while (ui.state == Ui.LOADING) frame();
        Game g2 = ui.game;
        System.out.printf("recarregado x %.2f -> %.2f, bloco salvo=%d, tabuas=%d%n", px, g2.p.x, g2.world.get(sx, sy, sz), g2.inv.total(Blocks.PLANKS));
        expect(g2.world.get(sx, sy, sz) == Blocks.RED, "bloco persistiu");
        expect(g2.inv.total(Blocks.PLANKS) == 4, "mochila persistiu");

        // modo criativo + voo + paleta
        ui.onPause();
        ui.point("Salvar e sair");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false); // criativo
        key(Ui.K_OK, false);
        if (ui.state == Ui.CONFIRM) key(Ui.K_OK, false);
        while (ui.state == Ui.LOADING) frame();
        Game c = ui.game;
        expect(c.creative, "mundo criativo");
        run(60);
        ui.onKey(Ui.G_Y, true, true);
        ui.onKey(Ui.G_Y, false, true);
        ui.onKey(Ui.G_A, true, true);
        run(60);
        ui.onKey(Ui.G_A, false, true);
        System.out.printf("voando=%b y=%.1f%n", c.flying, c.p.y);
        expect(c.flying, "voo");
        c.pitch = -0.6f;
        run(2);
        shot("18_criativo_voo");
        ui.onKey(Ui.G_X, true, true);
        ui.onKey(Ui.G_X, false, true);
        key(Ui.K_FF, false);
        key(Ui.K_DOWN, false);
        key(Ui.K_RIGHT, false);
        key(Ui.K_OK, false);
        shot("19_paleta");
        key(Ui.K_BACK, false);

        // audio: 40 s de musica + efeitos em WAV, verifica nivel
        Audio au = new Audio();
        au.inGame = true;
        short[] buf = new short[Audio.RATE * 40];
        int[] fx = {Audio.BREAK, Audio.BREAK_HARD, Audio.BREAK_WOOD, Audio.BREAK_GLASS, Audio.PLACE, Audio.HIT, Audio.HURT,
                Audio.EAT, Audio.CRAFT, Audio.STEP_SOFT, Audio.STEP_HARD, Audio.STEP_CRUNCH, Audio.STEP_WOOD, Audio.SPLASH,
                Audio.LAND, Audio.CAPY, Audio.SHADOW};
        long tA = System.nanoTime();
        for (int pos = 0, i = 0; pos < buf.length; pos += 1024, i++) {
            if (pos > Audio.RATE * 20) au.night = true;
            if (i % 12 == 0 && i / 12 < fx.length) au.play(fx[i / 12]);
            short[] tmp = new short[Math.min(1024, buf.length - pos)];
            au.render(tmp, tmp.length);
            System.arraycopy(tmp, 0, buf, pos, tmp.length);
        }
        double secs = (System.nanoTime() - tA) / 1e9;
        int peak = 0, clip = 0;
        double rms = 0;
        for (short v : buf) { peak = Math.max(peak, Math.abs(v)); if (Math.abs(v) >= 32000) clip++; rms += v * (double) v; }
        rms = Math.sqrt(rms / buf.length);
        System.out.printf("audio: 40s gerados em %.2fs, pico=%d rms=%.0f amostras saturadas=%d%n", secs, peak, rms, clip);
        expect(peak > 2000 && clip < 50, "audio com nivel ok");
        writeWav(new File(out, "amostra_audio.wav"), buf);

        System.out.println(fails == 0 ? "TODOS OS TESTES PASSARAM" : ("FALHAS: " + fails));
        System.exit(fails == 0 ? 0 : 1);
    }

    static void expect(boolean ok, String what) {
        System.out.println((ok ? "  OK   " : "  FALHA ") + what);
        if (!ok) fails++;
    }

    static void check(String where) {
        int e = GLES20.glGetError();
        if (e != 0) {
            System.out.println("  FALHA erro GL 0x" + Integer.toHexString(e) + " em " + where);
            fails++;
        }
    }

    static void key(int code, boolean gp) {
        ui.onKey(code, true, gp);
        frame();
        ui.onKey(code, false, gp);
        frame();
    }

    static void frame() {
        ui.tick(1 / 60f);
        r.frame(ui.game, W, H, ui.loading());
        check("frame");
    }

    static void run(int n) {
        for (int i = 0; i < n; i++) frame();
    }

    static void shot(String name) throws Exception {
        frame();
        ByteBuffer px = ByteBuffer.allocateDirect(W * H * 4).order(ByteOrder.nativeOrder());
        GLES20.glReadPixels(0, 0, W, H, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, px);
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                int i = ((H - 1 - y) * W + x) * 4;
                img.setRGB(x, y, ((px.get(i) & 255) << 16) | ((px.get(i + 1) & 255) << 8) | (px.get(i + 2) & 255));
            }
        Graphics2D g2 = img.createGraphics();
        ui.draw(new J2DPainter(g2, W, H, atlas));
        g2.dispose();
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

    static void saveAtlas() throws Exception {
        BufferedImage img = new BufferedImage(Tex.SIZE * 3, Tex.SIZE * 3, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < Tex.SIZE * 3; y++)
            for (int x = 0; x < Tex.SIZE * 3; x++) img.setRGB(x, y, atlas[(y / 3) * Tex.SIZE + x / 3]);
        ImageIO.write(img, "png", new File(out, "00_atlas.png"));
    }

    static void initEgl() {
        Configuration.EGL_LIBRARY_NAME.set("libEGL.so.1");
        Configuration.OPENGLES_LIBRARY_NAME.set("libGLESv2.so.2");
        try (MemoryStack st = MemoryStack.stackPush()) {
            long dpy = EGL10.eglGetDisplay(0L); // com EGL_PLATFORM=surfaceless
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
            System.out.println("GL: " + GLES20.glGetString(GLES20.GL_RENDERER) + " / " + GLES20.glGetString(GLES20.GL_VERSION));
        }
    }
}
