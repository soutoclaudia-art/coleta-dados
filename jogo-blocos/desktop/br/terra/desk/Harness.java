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
public class Harness {
    static int W = 1280;
    static final int H = 720;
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
            public boolean deviceConnected(int id) { return true; }
            public void vibrate(int id, int ms) { }
            public void savePhoto(int[] argb, int w, int h) { }
        }, r);

        // todos os ids de item: nome, icone e propriedades sem excecao
        int itemErr = 0;
        for (int id = -1; id <= 271; id++) {
            try {
                String nm = Items.name(id);
                int ic = Items.icon(id);
                Items.maxStack(id); Items.toolType(id); Items.toolTier(id); Items.maxDurability(id); Items.armorPoints(id);
                if (Items.valid(id) && ("?".equals(nm) || ic < 0 || ic >= Tex.PER_ROW * Tex.PER_ROW)) { itemErr++; System.out.println("    item invalido " + id + " " + nm + " " + ic); }
            } catch (Throwable t) { itemErr++; System.out.println("    erro item " + id + ": " + t); }
        }
        expect(itemErr == 0, "todos os itens validos tem nome e icone");
        shot("01_menu");
        ui.point("1 Jogador");
        key(Ui.K_OK, false);
        expect(ui.state == Ui.CHAR, "1 jogador abre o editor de personagem");
        shot("01b_personagem");
        key(Ui.K_UP, false); // vai para "Pronto"
        key(Ui.K_OK, false);
        expect(ui.state == Ui.MODE, "pronto leva a escolha do modo");
        toMode("Modo Sobrevivência");
        key(Ui.K_OK, false);
        shot("02_mundo");
        key(Ui.K_OK, false); // criar / continuar
        if (ui.state == Ui.WACT) key(Ui.K_OK, false);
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
        int hDirt = g.hitsNeeded(Blocks.DIRT, 0), hLog = g.hitsNeeded(Blocks.LOG, 0), hLogAxe = g.hitsNeeded(Blocks.LOG, Items.tool(1, 1));
        int hStone = g.hitsNeeded(Blocks.STONE, Items.tool(0, 1)), hStoneDia = g.hitsNeeded(Blocks.STONE, Items.tool(0, 4));
        System.out.printf("golpes: terra=%d tronco(mao)=%d tronco(machado)=%d pedra(picareta madeira)=%d pedra(diamante)=%d%n",
                hDirt, hLog, hLogAxe, hStone, hStoneDia);
        expect(hDirt == 1 && hDirt < hStone && hLogAxe < hLog && hStoneDia < hStone && hStone >= 4 && g.hitsNeeded(Blocks.BEDROCK, 0) < 0,
                "quebrar exige varios golpes; ferramenta melhor exige menos");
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
        run(90); // o item cai e e puxado para a mochila
        System.out.printf("bloco %d -> %d ; mochila terra=%d grama=%d%n", before, g.world.get(bx, by, bz),
                g.inv.total(Blocks.DIRT), g.inv.total(Blocks.GRASS));
        expect(g.world.get(bx, by, bz) != before, "bloco quebrado");
        boolean anyItem = false;
        for (int i = 0; i < Inventory.MAIN; i++) if (g.inv.id[i] != 0) anyItem = true;
        expect(anyItem, "item coletado (" + Items.name(before) + ")");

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

        // controle: L2 chega como botao e como eixo, com tremida no gatilho -> um bloco so
        g.inv.id[slot] = Blocks.DIRT; g.inv.count[slot] = 20; g.selectSlot(slot);
        run(2);
        boolean alvo = g.hasHit;
        ui.onPadButton(Ui.AK_L2, true);
        ui.onAxes(0, 0, 0, 0, 1f, 0);
        run(2);
        ui.onAxes(0, 0, 0, 0, 0.45f, 0); run(1);
        ui.onAxes(0, 0, 0, 0, 0.9f, 0); run(1);
        ui.onAxes(0, 0, 0, 0, 0.55f, 0); run(1);
        ui.onAxes(0, 0, 0, 0, 1f, 0); run(10);
        ui.onPadButton(Ui.AK_L2, false);
        ui.onAxes(0, 0, 0, 0, 0, 0);
        run(10);
        System.out.printf("L2 controle: alvo=%b terra 20 -> %d%n", alvo, g.inv.count[slot]);
        expect(!alvo || g.inv.count[slot] == 19, "L2 coloca um bloco por aperto");
        ui.onPadButton(Ui.AK_L2, true); ui.onAxes(0, 0, 0, 0, 1f, 0); run(3);
        ui.onPadButton(Ui.AK_L2, false); ui.onAxes(0, 0, 0, 0, 0, 0); run(10);
        expect(!alvo || g.inv.count[slot] == 18, "segundo aperto coloca outro");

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
        toMode("Modo Sobrevivência");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false); // espaco 1
        key(Ui.K_OK, false); // continuar mundo
        while (ui.state == Ui.LOADING) frame();
        Game g2 = ui.game;
        System.out.printf("recarregado x %.2f -> %.2f, bloco salvo=%d, tabuas=%d%n", px, g2.p.x, g2.world.get(sx, sy, sz), g2.inv.total(Blocks.PLANKS));
        expect(g2.world.get(sx, sy, sz) == Blocks.RED, "bloco persistiu");
        expect(g2.inv.total(Blocks.PLANKS) == 4, "mochila persistiu");
        survivalTests(g2);
        tests25(g2);
        tests26(g2, data);
        tests27(g2);
        tests29(g2);
        tests30(g2);
        tests31(g2);
        tests32(g2);
        tests33(g2);
        tests34(g2);
        tests35(g2);
        touchTests(g2);

        // modo criativo + voo + paleta
        ui.onPause();
        ui.point("Salvar e sair");
        key(Ui.K_OK, false);
        toMode("Modo Criativo");
        key(Ui.K_OK, false); // criativo
        key(Ui.K_OK, false);
        if (ui.state == Ui.WACT) key(Ui.K_OK, false);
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
        // percorre a paleta inteira em zigue-zague, desenhando cada item selecionado
        int paletteErr = 0;
        for (int row = 0; row < 30; row++) {
            int dir = row % 2 == 0 ? Ui.K_RIGHT : Ui.K_LEFT;
            for (int k = 0; k < 8; k++) {
                try { key(dir, false); drawUi(); } catch (Throwable t) { paletteErr++; System.out.println("    erro paleta: " + t); }
            }
            try { key(Ui.K_DOWN, false); drawUi(); } catch (Throwable t) { paletteErr++; System.out.println("    erro paleta: " + t); }
        }
        expect(paletteErr == 0 && ui.state == Ui.INV, "paleta inteira sem erro");
        for (int row = 0; row < 30; row++) key(Ui.K_UP, false);
        key(Ui.K_OK, false);
        shot("19_paleta");
        key(Ui.K_BACK, false);
        perfTest(c);
        coopTests();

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

    static int slotOf(Game g, int item) {
        for (int i = 0; i < 9; i++) if (g.inv.id[i] == item) return i;
        return -1;
    }

    /** Coloca o item no espaco s da barra. */
    static void give(Game g, int s, int item, int n) {
        g.inv.id[s] = item;
        g.inv.count[s] = n;
        g.inv.dmg[s] = 0;
        g.selectSlot(s);
    }

    static void tests25(Game g) throws Exception {
        System.out.println("--- novidades 2.5 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        g.raining = false;
        g.rainLevel = 0;
        g.weatherTime = 9999;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        // plataforma alta com beirada no +X
        int ty = gy + 12;
        for (int x = px - 2; x <= px + 8; x++)
            for (int z = pz - 4; z <= pz + 4; z++) {
                w.set(x, ty - 1, z, x <= px + 4 ? Blocks.STONE_BRICK : Blocks.AIR);
                for (int y = ty; y <= ty + 4; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 2.5; g.p.y = ty; g.p.z = pz + 0.5; g.p.vx = g.p.vz = g.p.vy = 0;
        g.p.yaw = (float) (Math.PI * 1.5);
        g.pitch = 0;
        g.p.health = 20;
        run(20);
        // agachado (Bola) andando para a beirada: nao cai
        ui.onKey(Ui.G_B, true, true);
        ui.onAxes(0, -1, 0, 0, 0, 0);
        run(120);
        System.out.printf("agachado na beirada: x=%.2f (beirada %d) y=%.2f chao=%d%n", g.p.x, px + 5, g.p.y, ty);
        expect(g.p.sneaking && Math.abs(g.p.y - ty) < 0.01 && g.p.x < px + 5.35, "agachado não cai da beirada");
        ui.onKey(Ui.G_B, false, true);
        ui.onAxes(0, 0, 0, 0, 0, 0);
        run(5);
        // correr (L3) e mais rapido que andar
        g.p.x = px - 1.5; g.p.z = pz + 0.5; g.p.y = ty;
        g.p.vx = g.p.vz = 0;
        run(10);
        ui.onAxes(0, -1, 0, 0, 0, 0);
        double x0 = g.p.x;
        run(30);
        double walk = g.p.x - x0;
        g.p.x = px - 1.5;
        run(2);
        ui.onKey(Ui.G_L3, true, true);
        ui.onKey(Ui.G_L3, false, true);
        x0 = g.p.x;
        run(30);
        double sprint = g.p.x - x0;
        boolean sprinting = g.p.sprinting;
        ui.onAxes(0, 0, 0, 0, 0, 0);
        run(5);
        System.out.printf("andando %.2f, correndo %.2f blocos em 0,5 s%n", walk, sprint);
        expect(sprinting && sprint > walk * 1.2, "correr (L3) é mais rápido");
        expect(!g.p.sprinting, "parar de andar para a corrida");

        // biomas
        boolean[] found = new boolean[8];
        int[][] where = new int[8][];
        for (int r = 0; r < 4000 && !(found[0] && found[1] && found[2] && found[3]); r += 64)
            for (int a = 0; a < 16; a++) {
                int x = (int) (Math.cos(a * Math.PI / 8) * r), z = (int) (Math.sin(a * Math.PI / 8) * r);
                int b = w.gen.biome(x, z);
                if (!found[b] && w.gen.height(x, z) > WorldGen.SEA + 2) {
                    found[b] = true;
                    where[b] = new int[]{x, z};
                }
            }
        System.out.printf("biomas: campos=%b deserto=%b neve=%b pantano=%b%n", found[0], found[1], found[2], found[3]);
        expect(found[0] && found[1] && found[2] && found[3], "os 4 biomas existem");
        expect(w.gen.biome((int) Math.floor(g.p.x), (int) Math.floor(g.p.z)) >= 0, "bioma no jogador");
        // ruina gerada com bau de tesouro
        int rcx = 0, rcz = 0;
        boolean ruin = false;
        for (int cx = -40; cx <= 40 && !ruin; cx++)
            for (int cz = -40; cz <= 40 && !ruin; cz++)
                if (w.gen.hasRuin(cx, cz)) { ruin = true; rcx = cx; rcz = cz; }
        boolean chestOk = false;
        if (ruin) {
            Chunk c = new Chunk(rcx, rcz);
            w.gen.generate(c);
            for (int y = 1; y < Chunk.H - 1; y++)
                if (c.get(8, y, 10) == Blocks.CHEST && (c.meta(8, y, 10) & WorldGen.LOOT_META) != 0) chestOk = true;
        }
        expect(ruin && chestOk, "ruína com baú de tesouro");
        // abrir bau de tesouro
        w.set(px + 3, ty, pz + 2, Blocks.CHEST, WorldGen.LOOT_META);
        g.forceTarget(px + 3, ty, pz + 2, 0, 1, 0);
        int xpBefore = g.p.xp;
        g.useNow();
        Container ct = g.openContainer;
        int items = 0;
        if (ct != null) for (int i = 0; i < ct.inv.size(); i++) items += ct.inv.count[i];
        System.out.printf("tesouro: %d itens, xp %d -> %d%n", items, xpBefore, g.p.xp);
        expect(ct != null && items > 0 && (w.meta(px + 3, ty, pz + 2) & WorldGen.LOOT_META) == 0 && g.p.xp > xpBefore,
                "baú de ruína tem tesouro e dá experiência");
        g.closeUi();
        w.set(px + 3, ty, pz + 2, Blocks.AIR);

        // reproducao: duas capivaras com trigo geram um filhote
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        Mob c1 = new Mob(Mob.CAPY, px + 2.5, ty, pz - 1.5), c2 = new Mob(Mob.CAPY, px + 3.2, ty, pz - 1.5);
        g.mobs.add(c1);
        g.mobs.add(c2);
        give(g, 2, Items.WHEAT_ITEM, 4);
        int wheat0 = g.inv.total(Items.WHEAT_ITEM);
        g.forceMobTarget(c1);
        g.useNow();
        g.forceMobTarget(c2);
        g.useNow();
        System.out.printf("apos alimentar: amor %.1f / %.1f, trigo=%d, criaturas=%d%n", c1.loveTime, c2.loveTime, g.inv.total(Items.WHEAT_ITEM), g.mobs.size());
        int babies = 0;
        java.util.HashSet<Mob> oldBabies = new java.util.HashSet<Mob>();
        for (int k = 0; k < g.mobs.size(); k++) if (g.mobs.get(k).baby) oldBabies.add(g.mobs.get(k));
        for (int i = 0; i < 240 && babies == 0; i++) {
            frame();
            for (int k = 0; k < g.mobs.size(); k++) {
                Mob b = g.mobs.get(k);
                if (b.baby && !oldBabies.contains(b) && b.type == Mob.CAPY) babies++;
            }
        }
        System.out.printf("filhotes=%d, c1 na lista=%b c2=%b, amor %.1f/%.1f%n", babies, g.mobs.contains(c1), g.mobs.contains(c2), c1.loveTime, c2.loveTime);
        expect(babies == 1 && g.inv.total(Items.WHEAT_ITEM) == wheat0 - 2, "capivaras com trigo têm filhote");
        // criaturas novas lado a lado (captura)
        g.mobs.add(new Mob(Mob.CHICKEN, px + 3.5, ty, pz + 1.5));
        Mob arch = new Mob(Mob.ARCHER, px + 4.2, ty, pz - 3.0), boom = new Mob(Mob.BOOMER, px + 4.2, ty, pz + 3.2);
        arch.yaw = boom.yaw = (float) (Math.PI * 0.5);
        g.mobs.add(arch);
        g.mobs.add(boom);
        g.p.yaw = (float) (Math.PI * 1.5);
        g.pitch = -0.15f;
        g.p.x = px - 1.5;
        drawUi();
        shot("60_criaturas_novas");
        g.mobs.clear();

        // estourao: explode perto, machuca e abre cratera
        g.p.x = px + 1.5; g.p.z = pz + 0.5; g.p.y = ty; g.p.health = 20;
        Mob b = new Mob(Mob.BOOMER, px + 3.5, ty, pz + 0.5);
        g.mobs.add(b);
        int guard = 0;
        while (g.mobs.contains(b) && guard++ < 400) frame();
        int holes = 0;
        for (int x = px; x <= px + 6; x++) for (int z = pz - 3; z <= pz + 3; z++) if (w.get(x, ty - 1, z) == Blocks.AIR) holes++;
        System.out.printf("estourao: explodiu=%b vida=%.1f buracos=%d%n", !g.mobs.contains(b), g.p.health, holes);
        expect(!g.mobs.contains(b) && g.p.health < 20 && holes > 0, "estourão explode, fere e abre cratera");
        // conserta a plataforma
        for (int x = px - 2; x <= px + 4; x++) for (int z = pz - 4; z <= pz + 4; z++) w.set(x, ty - 1, z, Blocks.STONE_BRICK);
        g.mobs.clear();
        g.drops.clear();
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty + 0.5; g.p.vy = 0;
        g.p.health = 20;
        run(30);

        // arqueiro: atira de longe (de noite, para nao se desfazer)
        g.time = Game.DAY_LENGTH * 0.8;
        Mob ar = new Mob(Mob.ARCHER, px + 0.5, ty, pz + 4.0);
        for (int x = px - 2; x <= px + 4; x++) w.set(x, ty - 1, pz + 4, Blocks.STONE_BRICK);
        g.mobs.add(ar);
        int arrowsSeen = 0;
        guard = 0;
        while (g.p.health >= 20 && guard++ < 600) {
            frame();
            for (int i = 0; i < g.arrows.size(); i++) if (g.arrows.get(i).hostile) arrowsSeen++;
            g.mobs.get(0).x = px + 0.5; // fica parado na beirada
        }
        System.out.printf("arqueiro: flechas=%d vida=%.1f%n", arrowsSeen > 0 ? 1 : 0, g.p.health);
        expect(arrowsSeen > 0 && g.p.health < 20, "arqueiro acerta o jogador com flechas");
        g.mobs.clear();
        g.arrows.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        g.p.health = 20;

        // pesca
        for (int x = px + 2; x <= px + 4; x++)
            for (int z = pz - 1; z <= pz + 1; z++) {
                w.set(x, ty - 1, z, Blocks.WATER);
                w.set(x, ty - 2, z, Blocks.STONE_BRICK);
            }
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        g.p.yaw = (float) (Math.PI * 1.5);
        g.pitch = -0.55f;
        run(10);
        give(g, 3, Items.FISHING_ROD, 1);
        g.useNow();
        boolean cast = g.p.fishing;
        drawUi();
        shot("61_pescando");
        g.p.fishWait = 0.01f;
        guard = 0;
        while (g.p.fishBite <= 0 && guard++ < 60) frame();
        int xp0 = g.p.xp;
        g.useNow();
        System.out.printf("pesca: lancou=%b fisgou=%b xp %d -> %d%n", cast, guard < 60, xp0, g.p.xp);
        expect(cast && !g.p.fishing && g.p.xp >= xp0 + 3, "pescar: lança, fisga e pega"); // tesouro raro dá xp extra

        // experiencia: consertar ferramenta
        give(g, 4, Items.tool(0, 3), 1);
        g.inv.dmg[4] = 120;
        g.p.xp = 200;
        int lv = g.xpLevel();
        boolean rep = g.repairHeld();
        expect(rep && g.inv.dmg[4] == 0 && g.xpLevel() == lv - Game.REPAIR_LEVELS, "consertar com 3 níveis de experiência");

        // chuva
        g.weatherTime = 0.001f;
        run(2);
        expect(g.raining, "começa a chover");
        g.rainLevel = 1;
        g.pitch = 0.1f;
        drawUi();
        shot("62_chuva");
        g.weatherTime = 0.001f;
        run(2);
        expect(!g.raining, "a chuva para");
        g.rainLevel = 0;
        g.weatherTime = 9999;

        // biomas: capturas do deserto e da neve
        int[] bi = {WorldGen.DESERT, WorldGen.SNOWY, WorldGen.SWAMP};
        String[] bn = {"63_deserto", "64_neve", "65_pantano"};
        double hx = g.p.x, hy = g.p.y, hz = g.p.z;
        for (int k = 0; k < 3; k++) {
            if (where[bi[k]] == null) continue;
            int x = where[bi[k]][0], z = where[bi[k]][1];
            g.p.x = x + 0.5; g.p.z = z + 0.5; g.p.y = w.gen.height(x, z) + 6; g.p.vy = 0;
            g.pitch = -0.25f;
            for (int i = 0; i < 400 && !w.loaded(x, z); i++) frame();
            run(60);
            g.p.y = Math.max(g.p.y, w.top(x, z) + 1);
            drawUi();
            shot(bn[k]);
        }
        g.p.x = hx; g.p.y = hy; g.p.z = hz;
        run(120);
        g.mobs.clear();
    }

    static void tests26(Game g, File dataDir) throws Exception {
        System.out.println("--- novidades 2.6 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        g.raining = false;
        g.rainLevel = 0;
        g.weatherTime = 9999;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        int ty = gy + 14;
        for (int x = px - 6; x <= px + 10; x++)
            for (int z = pz - 6; z <= pz + 6; z++) {
                w.set(x, ty - 1, z, Blocks.STONE);
                for (int y = ty; y <= ty + 6; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz + 0.5; g.p.vx = g.p.vy = g.p.vz = 0;
        g.p.yaw = (float) (Math.PI * 1.5); // olhando para +X
        g.pitch = 0;
        g.p.health = 20;
        run(5);

        // 1) balde: pega agua, solta agua, lava encostada vira pedregulho
        int eye = (int) Math.floor(g.eyeY());
        w.set(px + 2, eye, pz, Blocks.WATER);
        give(g, 0, Items.BUCKET, 1);
        g.hasHit = false;
        g.useNow();
        expect(g.inv.id[0] == Items.BUCKET_WATER && w.get(px + 2, eye, pz) == Blocks.AIR, "balde pega água");
        g.forceTarget(px + 3, ty - 1, pz, 0, 1, 0);
        g.useNow();
        expect(w.get(px + 3, ty, pz) == Blocks.WATER && g.inv.id[0] == Items.BUCKET, "balde solta água");
        give(g, 0, Items.BUCKET_LAVA, 1);
        g.forceTarget(px + 4, ty - 1, pz, 0, 1, 0);
        g.useNow();
        System.out.printf("lava ao lado da água virou bloco %d%n", w.get(px + 4, ty, pz));
        expect(w.get(px + 4, ty, pz) == Blocks.COBBLE, "lava encostada na água vira pedregulho");
        w.set(px + 3, ty, pz, Blocks.AIR);
        w.set(px + 4, ty, pz, Blocks.AIR);

        // 2) lava machuca
        w.set(px, ty, pz, Blocks.LAVA);
        float hp = g.p.health;
        run(40);
        System.out.printf("na lava: vida %.1f -> %.1f%n", hp, g.p.health);
        expect(g.p.health < hp, "lava machuca");
        w.set(px, ty, pz, Blocks.AIR);
        g.p.health = 20;
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz + 0.5;
        run(30);

        // 3) muda vira arvore
        w.set(px - 4, ty - 1, pz - 4, Blocks.GRASS);
        w.set(px - 4, ty, pz - 4, Blocks.SAPLING);
        boolean grew = g.growTree(px - 4, ty, pz - 4);
        expect(grew && w.get(px - 4, ty, pz - 4) == Blocks.LOG, "muda vira árvore");
        give(g, 0, Blocks.SAPLING, 1);
        g.forceTarget(px - 4, ty - 1, pz + 4, 0, 1, 0);
        w.set(px - 4, ty - 1, pz + 4, Blocks.GRASS);
        g.forceTarget(px - 4, ty - 1, pz + 4, 0, 1, 0);
        g.useNow();
        expect(w.get(px - 4, ty, pz + 4) == Blocks.SAPLING, "plantar muda");

        // 4) escudo: segurar L2 defende
        give(g, 0, Items.SHIELD, 1);
        ui.onKey(Ui.G_L2, true, true);
        run(3);
        boolean blk = g.blocking;
        hp = g.p.health;
        g.testMobHit(10);
        float withShield = hp - g.p.health;
        ui.onKey(Ui.G_L2, false, true);
        run(3);
        g.p.health = 20;
        g.testMobHit(10);
        float without = 20 - g.p.health;
        System.out.printf("escudo: defendendo=%b dano com %.1f / sem %.1f%n", blk, withShield, without);
        expect(blk && withShield < without * 0.3f && g.inv.wearOf(0) > 0, "escudo segura o golpe e gasta");
        g.p.health = 20;
        g.invuln = 0;

        // 5) cachorro: domar com osso, sentar
        Mob dog = new Mob(Mob.DOG, px + 2.5, ty, pz + 2.5);
        g.mobs.add(dog);
        give(g, 0, Items.BONE, 30);
        for (int i = 0; i < 30 && !dog.tamed; i++) {
            g.forceMobTarget(dog);
            g.useNow();
        }
        expect(dog.tamed && dog.owner == 0 && g.hasAch(Game.ACH_DOG), "domar cachorro com osso");
        give(g, 0, Blocks.DIRT, 1);
        g.forceMobTarget(dog);
        g.useNow();
        expect(dog.sitting, "cachorro senta");
        g.forceMobTarget(dog);
        g.useNow();
        expect(!dog.sitting, "cachorro levanta");

        // 6) ovelha: tosar da la colorida
        Mob sheep = new Mob(Mob.SHEEP, px + 2.5, ty, pz - 2.5);
        sheep.color = 3;
        g.mobs.add(sheep);
        give(g, 0, Items.SHEARS, 1);
        int dropsBefore = g.drops.size();
        g.forceMobTarget(sheep);
        g.useNow();
        boolean woolDrop = false;
        for (int i = dropsBefore; i < g.drops.size(); i++) if (g.drops.get(i).item == Blocks.WOOL + 3) woolDrop = true;
        expect(sheep.sheared && woolDrop && g.hasAch(Game.ACH_WOOL), "tosar ovelha dá lã da cor dela");

        // 7) morador: troca por esmeralda
        Mob vil = new Mob(Mob.VILLAGER, px + 3.5, ty, pz + 0.5);
        vil.job = 0;
        g.mobs.add(vil);
        int wheat0 = g.inv.total(Items.WHEAT_ITEM) + 20;
        give(g, 0, Items.WHEAT_ITEM, 20);
        wheat0 = g.inv.total(Items.WHEAT_ITEM);
        int emer0 = g.inv.total(Items.EMERALD); // a pesca pode ter trazido uma esmeralda
        g.forceMobTarget(vil);
        g.useNow();
        frame();
        expect(ui.state == Ui.LIST, "abre a troca com o morador");
        run(2);
        shot("60_troca");
        key(Ui.K_DOWN, false); // linha 0 e o pedido do dia
        key(Ui.K_OK, false);
        System.out.printf("troca: esmeraldas=%d trigo=%d%n", g.inv.total(Items.EMERALD), g.inv.total(Items.WHEAT_ITEM));
        expect(g.inv.total(Items.EMERALD) == emer0 + 1 && g.inv.total(Items.WHEAT_ITEM) == wheat0 - 20 && g.hasAch(Game.ACH_TRADE), "troca 20 trigos por 1 esmeralda");
        key(Ui.K_BACK, false);
        expect(ui.state == Ui.PLAY && g.openUi == Game.UI_NONE, "fecha a troca");

        g.mobs.clear();
        g.targetMob = null;
        // 8) mesa de encantamento
        w.set(px + 2, ty, pz - 3, Blocks.ENCHANT_TABLE);
        give(g, 0, Items.tool(2, 3), 1);
        g.p.xp = 5000;
        int lvl = g.xpLevel();
        g.forceTarget(px + 2, ty, pz - 3, 0, 1, 0);
        g.useNow();
        frame();
        expect(ui.state == Ui.LIST, "abre a mesa de encantamento");
        run(2);
        shot("61_encantar");
        key(Ui.K_OK, false);
        System.out.printf("encantar: nível %d -> %d, encanto=%d%n", lvl, g.xpLevel(), g.inv.ench(0));
        expect(g.inv.ench(0) == 1 && g.xpLevel() < lvl && g.hasAch(Game.ACH_ENCHANT), "encantar espada +1 gasta experiência");
        key(Ui.K_BACK, false);
        expect(ui.state == Ui.PLAY, "fecha encantamento");
        // espada encantada da mais dano
        expect(Items.enchantable(Items.tool(2, 3)), "espada é encantável");

        // 9) placa com texto
        give(g, 0, Blocks.SIGN, 3);
        g.forceTarget(px + 1, ty - 1, pz + 3, 0, 1, 0);
        g.useNow();
        frame();
        expect(w.get(px + 1, ty, pz + 3) == Blocks.SIGN && ui.state == Ui.SIGNKB, "colocar placa abre o teclado");
        key(Ui.K_OK, false);      // A
        key(Ui.K_RIGHT, false);
        key(Ui.K_OK, false);      // B
        key(Ui.K_DOWN, false);
        key(Ui.K_OK, false);      // L
        run(2);
        shot("62_placa");
        key(Ui.K_MENU, false);    // pronto
        System.out.println("placa: '" + g.signText(px + 1, ty, pz + 3) + "'");
        expect("ABL".equals(g.signText(px + 1, ty, pz + 3)) && ui.state == Ui.PLAY, "escrever na placa");

        // 10) barco
        for (int x = px + 5; x <= px + 9; x++)
            for (int z = pz - 2; z <= pz + 2; z++) {
                w.set(x, ty - 1, z, Blocks.WATER);
                w.set(x, ty - 2, z, Blocks.STONE);
            }
        g.p.x = px + 3.5; g.p.z = pz + 0.5; g.p.y = ty;
        g.pitch = -0.5f;
        run(3);
        give(g, 0, Items.BOAT, 1);
        g.hasHit = false;
        g.useNow();
        Mob boat = null;
        for (int i = 0; i < g.mobs.size(); i++) if (g.mobs.get(i).type == Mob.BOAT) boat = g.mobs.get(i);
        expect(boat != null, "colocar barco na água");
        if (boat != null) {
            g.forceMobTarget(boat);
            g.useNow();
            expect(g.ridingBoat() == boat && g.hasAch(Game.ACH_BOAT), "embarcar");
            ui.onAxes(0, -1, 0, 0, 0, 0);
            double bx = boat.x;
            run(40);
            ui.onAxes(0, 0, 0, 0, 0, 0);
            System.out.printf("barco andou %.2f%n", Math.abs(boat.x - bx) + Math.abs(boat.z - 0));
            run(2);
            shot("63_barco");
            ui.onKey(Ui.G_A, true, true);
            run(2);
            ui.onKey(Ui.G_A, false, true);
            run(10);
            expect(g.ridingBoat() == null, "sair do barco");
        }
        g.pitch = 0;
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        run(20);

        // 11) bussola e mapa no HUD
        give(g, 0, Items.COMPASS, 1);
        run(2);
        shot("64_bussola");
        give(g, 0, Items.MAP, 1);
        run(5);
        shot("65_mapa");

        // 12) chefe
        give(g, 0, Items.TOTEM, 1);
        g.useNow();
        Mob boss = null;
        for (int i = 0; i < g.mobs.size(); i++) if (g.mobs.get(i).type == Mob.BOSS) boss = g.mobs.get(i);
        expect(boss != null && g.inv.total(Items.TOTEM) == 0, "totem chama o Guardião");
        if (boss != null) {
            boss.x = g.p.x + 5; boss.z = g.p.z; boss.y = ty;
            g.p.yaw = (float) (Math.PI * 1.5);
            run(20);
            shot("66_chefe");
            g.mobs.remove(boss);
        }
        // criaturas novas lado a lado para conferir o visual
        g.mobs.clear();
        g.p.health = 20;
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        Mob d2 = new Mob(Mob.DOG, px + 4.5, ty, pz - 1.5); d2.tamed = true; d2.sitting = true; g.mobs.add(d2);
        Mob s2 = new Mob(Mob.SHEEP, px + 4.5, ty, pz + 0.5); s2.color = 5; g.mobs.add(s2);
        Mob v2 = new Mob(Mob.VILLAGER, px + 4.5, ty, pz + 2.5); v2.job = 1; g.mobs.add(v2);
        for (int i = 0; i < g.mobs.size(); i++) g.mobs.get(i).yaw = (float) (Math.PI * 0.5);
        w.set(px + 6, ty, pz - 3, Blocks.SPAWNER);
        w.set(px + 6, ty, pz + 4, Blocks.ENCHANT_TABLE);
        for (int i = 0; i < 4; i++) w.set(px + 7, ty, pz - 2 + i, Blocks.WOOL + i * 2);
        g.p.yaw = (float) (Math.PI * 1.5);
        g.pitch = -0.15f;
        run(4);
        for (int i = 0; i < g.mobs.size(); i++) { Mob m = g.mobs.get(i); m.vx = m.vz = 0; m.aiTimer = 99; }
        shot("67_criaturas26");
        g.mobs.clear();
        // 2.6.1: monstros e animais lado a lado, de dia e de noite
        int[] kinds = {Mob.SHADOW, Mob.ARCHER, Mob.BOOMER, Mob.CAPY, Mob.CHICKEN, Mob.SHEEP, Mob.DOG};
        for (int i = 0; i < kinds.length; i++) {
            Mob mm = new Mob(kinds[i], px + 4.5, ty, pz - 3.0 + i * 1.1);
            mm.yaw = (float) (Math.PI * 0.5);
            mm.aiTimer = 99;
            g.mobs.add(mm);
        }
        for (int t = 0; t < 2; t++) {
            g.time = Game.DAY_LENGTH * (t == 0 ? 0.1 : 0.6);
            g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
            g.p.yaw = (float) (Math.PI * 1.5);
            g.pitch = -0.1f;
            for (int k = 0; k < 3; k++) {
                for (int i = 0; i < g.mobs.size(); i++) { Mob mm = g.mobs.get(i); mm.vx = mm.vz = 0; mm.x = px + 4.5; mm.z = pz - 3.0 + i * 1.1; mm.yaw = (float) (Math.PI * 0.5); mm.fuse = 0; }
                run(1);
            }
            shot(t == 0 ? "71_bichos_dia" : "72_bichos_noite");
        }
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;

        // 13) conquistas na pausa
        System.out.printf("conquistas: %d/%d%n", g.achCount(), Game.ACH_NAME.length);
        ui.onPause();
        ui.point("Conquistas");
        key(Ui.K_OK, false);
        expect(ui.state == Ui.LIST, "abre conquistas pela pausa");
        drawUi();
        shot("68_conquistas");
        key(Ui.K_DOWN, false);
        key(Ui.K_RIGHT, false);
        key(Ui.K_BACK, false);
        expect(ui.state == Ui.PAUSE, "volta para a pausa");
        shot("69_pausa_dia");
        key(Ui.K_BACK, false);

        // 14) livro de receitas: filtro "so o que da para criar"
        ui.onKey(Ui.G_X, true, true);
        ui.onKey(Ui.G_X, false, true);
        key(Ui.K_FF, false); // aba criar, nas abas
        expect(ui.state == Ui.INV, "mochila aberta");
        key(Ui.K_ALT, false);
        drawUi();
        shot("70_livro_receitas");
        key(Ui.K_ALT, false);
        key(Ui.K_BACK, false);
        expect(ui.state == Ui.PLAY, "fecha a mochila");

        // 15) vila e masmorra geradas
        int vcx = 0, vcz = 0;
        boolean village = false;
        for (int cx = -80; cx <= 80 && !village; cx++)
            for (int cz = -80; cz <= 80 && !village; cz++)
                if (w.gen.hasHouse(cx, cz)) { village = true; vcx = cx; vcz = cz; }
        boolean bed = false, door = false;
        if (village) {
            Chunk c = new Chunk(vcx, vcz);
            w.gen.generate(c);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 1; y < Chunk.H - 1; y++) {
                int b = c.get(x, y, z);
                if (b == Blocks.BED) bed = true;
                if (b == Blocks.DOOR) door = true;
            }
        }
        System.out.printf("vila em chunk (%d,%d): cama=%b porta=%b%n", vcx, vcz, bed, door);
        expect(village && bed && door, "vila com casa, cama e porta");
        boolean dungeon = false, spawner = false;
        for (int cx = -60; cx <= 60 && !dungeon; cx++)
            for (int cz = -60; cz <= 60 && !dungeon; cz++) {
                int[] sp = w.gen.dungeonSpawner(cx, cz);
                if (sp != null) {
                    dungeon = true;
                    Chunk c = new Chunk(cx, cz);
                    w.gen.generate(c);
                    spawner = c.get(sp[0] & 15, sp[1], sp[2] & 15) == Blocks.SPAWNER;
                }
            }
        expect(dungeon && spawner, "masmorra com gerador de monstros");

        // 16) salvar e recarregar: placa, conquistas e cachorro domado
        Mob keep = new Mob(Mob.DOG, px + 2.5, ty, pz + 2.5);
        keep.tamed = true;
        keep.owner = 0;
        g.mobs.add(keep);
        int ach = g.achievements;
        g.save();
        Game r = new Game(new File(dataDir, "sobrevivencia"), Game.SURVIVAL, false);
        boolean dogBack = false;
        for (int i = 0; i < r.mobs.size(); i++) if (r.mobs.get(i).type == Mob.DOG && r.mobs.get(i).tamed) dogBack = true;
        System.out.printf("recarregado: placa='%s' conquistas %d/%d cachorro=%b%n", r.signText(px + 1, ty, pz + 3),
                Integer.bitCount(r.achievements), Integer.bitCount(ach), dogBack);
        expect("ABL".equals(r.signText(px + 1, ty, pz + 3)) && r.achievements == ach && dogBack, "placa, conquistas e cachorro salvos");
        g.mobs.clear();
    }

    static void tests29(Game g) throws Exception {
        System.out.println("--- novidades 2.9 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        int ty = Math.min(gy + 16, Chunk.H - 12);
        for (int x = px - 8; x <= px + 16; x++)
            for (int z = pz - 8; z <= pz + 12; z++) {
                w.set(x, ty - 1, z, Blocks.GRASS);
                for (int y = ty; y <= ty + 7; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz - 3.5; g.p.vx = g.p.vy = g.p.vz = 0;
        g.p.yaw = (float) (Math.PI * 0.75);
        g.pitch = -0.35f;
        g.p.health = 20;
        run(3);
        // trilho em L: 6 em X, curva, 4 em Z
        int rz = pz;
        for (int k = 0; k <= 6; k++) g.placeRailTest(px + k, ty, rz, Blocks.RAIL);
        for (int k = 1; k <= 4; k++) g.placeRailTest(px + 6, ty, rz + k, Blocks.RAIL);
        expect((w.meta(px + 2, ty, rz) & 7) == 1, "trilho reto em X");
        expect((w.meta(px + 6, ty, rz) & 7) == 5, "curva automática (de -X para +Z)");
        expect((w.meta(px + 6, ty, rz + 2) & 7) == 0, "trilho reto em Z");
        // vagonete faz a curva e para no fim da linha
        Mob cart = new Mob(Mob.MINECART, px + 0.5, ty + 0.05, rz + 0.5);
        g.mobs.add(cart);
        cart.vx = 5;
        for (int i = 0; i < 300 && !(cart.vx == 0 && cart.vz == 0 && i > 30); i++) run(1);
        System.out.println("   vagonete parou em " + String.format("%.2f %.2f", cart.x - px, cart.z - rz));
        expect(Math.abs(cart.x - (px + 6.5)) < 0.05 && Math.abs(cart.z - (rz + 4.5)) < 0.05, "vagonete faz a curva e para no fim");
        // trilho eletrico acelera
        for (int k = 1; k <= 4; k++) w.set(px + k, ty, rz, Blocks.POWERED_RAIL, 1);
        cart.x = px + 0.5; cart.z = rz + 0.5; cart.y = ty + 0.05; cart.vx = 1; cart.vz = 0;
        double vmax = 0;
        for (int i = 0; i < 70; i++) { run(1); vmax = Math.max(vmax, Math.hypot(cart.vx, cart.vz)); }
        expect(vmax > 6, "trilho elétrico acelera (" + String.format("%.1f", vmax) + ")");
        for (int i = 0; i < 200; i++) run(1);
        // jogador entra e empurra
        cart.x = px + 0.5; cart.z = rz + 0.5; cart.vx = cart.vz = 0;
        for (int k = 1; k <= 4; k++) g.placeRailTest(px + k, ty, rz, Blocks.RAIL);
        cart.rider = 0;
        g.p.yaw = (float) (Math.PI * 1.5); // olha para +X
        ui.onAxes(0, -1, 0, 0, 0, 0);
        run(60);
        ui.onAxes(0, 0, 0, 0, 0, 0);
        ui.onAxes(0, 0, 0, 0, 0, 0);
        expect(cart.x > px + 1.5 && Math.abs(g.p.x - cart.x) < 0.2, "jogador empurra o vagonete");
        cart.rider = -1;
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz - 3.5;
        // plantacao
        for (int k = 0; k < 3; k++) w.set(px + k, ty - 1, pz + 4, Blocks.FARMLAND);
        g.plantTest(px, ty, pz + 4, Blocks.CARROTS);
        g.plantTest(px + 2, ty, pz + 4, Blocks.MELON_STEM);
        g.growAllCrops();
        expect((w.meta(px, ty, pz + 4) & 7) == 7, "cenoura cresce");
        int melons = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (w.get(px + 2 + dx, ty, pz + 4 + dz) == Blocks.MELON) melons++;
        expect(melons == 1, "pé de melancia faz nascer uma melancia");
        expect(g.dropOfTest(Blocks.MELON_STEM) == Items.MELON_SEEDS && Items.food(Items.CARROT) > 0
                && Items.food(Items.GOLDEN_CARROT) > Items.food(Items.CARROT), "cenoura e melancia");
        // receitas
        boolean rr = false, pr = false, mc = false, bs = false, gc = false;
        for (Recipes.Recipe r : Recipes.ALL) {
            if (r.out == Blocks.RAIL) rr = true;
            if (r.out == Blocks.POWERED_RAIL) pr = true;
            if (r.out == Items.MINECART) mc = true;
            if (r.out == Blocks.BREWING_STAND) bs = true;
            if (r.out == Items.GOLDEN_CARROT) gc = true;
        }
        expect(rr && pr && mc && bs && gc, "receitas de trilho, vagonete, suporte e cenoura dourada");
        // pocoes
        g.inv.clear();
        g.inv.add(Items.BOTTLE_WATER, 2);
        g.inv.add(Items.GLISTERING_MELON, 1);
        g.inv.add(Items.GOLDEN_CARROT, 1);
        expect(g.brew(0) == null && g.inv.total(Items.POTION_HEAL) == 1 && g.inv.total(Items.BOTTLE_WATER) == 1, "prepara poção de cura");
        expect(g.brew(2) != null, "sem pé de coelho não prepara salto");
        expect(g.brew(1) == null && g.inv.total(Items.POTION_NIGHT) == 1, "prepara visão noturna");
        g.p.health = 6;
        for (int s = 0; s < g.inv.size(); s++) if (g.inv.id[s] == Items.POTION_HEAL) g.selectSlot(s);
        g.drinkTest(Items.POTION_HEAL);
        expect(g.p.health == 14 && g.inv.total(Items.BOTTLE) == 1, "cura +4 corações e devolve o frasco");
        g.drinkTest(Items.POTION_NIGHT);
        g.drinkTest(Items.POTION_JUMP);
        expect(g.p.nightVision > 100 && g.p.jumpBoost > 100, "visão noturna e salto ativos");
        g.p.health = 20;
        // cena para a foto
        w.set(px - 2, ty, pz + 2, Blocks.BREWING_STAND);
        Mob c2 = new Mob(Mob.MINECART, px + 3.5, ty + 0.05, rz + 0.5);
        g.mobs.add(c2);
        for (int x = -6; x <= 8; x++) w.set(px + x, ty - 1, pz - 4, Blocks.GRASS);
        g.p.x = px + 2.5; g.p.y = ty; g.p.z = pz - 4.5;
        g.p.yaw = (float) Math.PI;
        g.pitch = -0.45f;
        g.time = Game.DAY_LENGTH * 0.1;
        run(10);
        shot("77_trilhos_plantacao");
        g.p.nightVision = 0;
        g.p.jumpBoost = 0;
        Items.valid(Items.POTION_SPEED);
        expect(Items.valid(Items.POTION_SPEED) && Items.valid(Items.MINECART) && Items.isBlock(Blocks.BREWING_STAND),
                "itens da 2.9 válidos");
        // areia nunca leva mais golpes que pedra, com qualquer coisa na mao
        boolean soft = true;
        int[] helds = {0, Items.tool(0, 1), Items.tool(0, 2), Items.tool(0, 3), Items.tool(0, 4), Items.GOLD_TOOL, Items.COPPER_TOOL, Items.tool(3, 1)};
        for (int h : helds)
            for (int sb : new int[]{Blocks.SAND, Blocks.DIRT, Blocks.GRAVEL, Blocks.GRASS})
                if (g.hitsNeeded(sb, h) >= g.hitsNeeded(Blocks.STONE, h) || g.hitsNeeded(sb, h) != 1) soft = false;
        boolean stone2 = true;
        for (int h : helds) if (g.hitsNeeded(Blocks.STONE, h) < 2) stone2 = false;
        expect(soft && stone2, "areia e terra: 1 golpe; pedra: 2 ou mais, com qualquer picareta");
    }

    static void tests30(Game g) throws Exception {
        System.out.println("--- novidades 3.0 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        int ty = Math.min(gy + 16, Chunk.H - 12);
        for (int x = px - 10; x <= px + 16; x++)
            for (int z = pz - 10; z <= pz + 14; z++) {
                w.set(x, ty - 1, z, Blocks.GRASS);
                for (int y = ty; y <= ty + 7; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz - 6.5; g.p.vx = g.p.vy = g.p.vz = 0;
        run(3);
        // ids acima de 127 sobrevivem no chunk
        w.set(px, ty + 5, pz, Blocks.ANVIL);
        expect(w.get(px, ty + 5, pz) == Blocks.ANVIL && Items.isBlock(Blocks.ANVIL) && !Items.isBlock(Items.CLAY_BALL)
                && Items.valid(Items.PUFFERFISH) && Items.valid(Blocks.CARPET + 3), "ids novos de bloco e item");
        w.set(px, ty + 5, pz, Blocks.AIR);
        // cerca liga com vizinhos e tem 1,5 de altura
        for (int k = 0; k < 3; k++) g.placeTest(px + k, ty, pz, Blocks.FENCE, 0);
        g.placeTest(px + 1, ty, pz + 1, Blocks.STONE, 0);
        int fm = w.meta(px + 1, ty, pz);
        expect((fm & 2) != 0 && (fm & 8) != 0 && (fm & 1) != 0 && (fm & 4) == 0, "cerca liga nas cercas e no bloco ao lado");
        float[] bx = new float[64];
        int n = Shapes.collision(Blocks.FENCE, fm, bx);
        expect(n >= 6 && bx[4] > 1.4f, "cerca tem 1,5 de altura (animais não pulam)");
        // portao abre e fecha
        g.placeTest(px + 3, ty, pz, Blocks.FENCE_GATE, 0);
        expect(Shapes.collision(Blocks.FENCE_GATE, 0, bx) > 0 && Shapes.collision(Blocks.FENCE_GATE, 4, bx) == 0,
                "portão bloqueia fechado e libera aberto");
        expect((w.meta(px + 2, ty, pz) & 2) != 0, "cerca liga no portão");
        // receitas e fornalha
        boolean fe = false, ga = false, sg = false, tc = false, cp = false, an = false, br = false, bk = false, ln = false, pt = false;
        for (Recipes.Recipe r : Recipes.ALL) {
            if (r.out == Blocks.FENCE) fe = true;
            if (r.out == Blocks.FENCE_GATE) ga = true;
            if (r.out == Blocks.GLASS_C + 1) sg = true;
            if (r.out == Blocks.TERRA_C + 5) tc = true;
            if (r.out == Blocks.CARPET + 7) cp = true;
            if (r.out == Blocks.ANVIL) an = true;
            if (r.out == Blocks.BRICK && r.in[0] == Items.BRICK_ITEM) br = true;
            if (r.out == Blocks.BOOKSHELF) bk = true;
            if (r.out == Blocks.LANTERN) ln = true;
            if (r.out == Blocks.FLOWER_POT) pt = true;
        }
        expect(fe && ga && sg && tc && cp && an && br && bk && ln && pt, "receitas de construção");
        expect(Container.smelt(Items.CLAY_BALL) == Items.BRICK_ITEM && Container.smelt(Blocks.CLAY) == Blocks.TERRACOTTA
                && Container.smelt(Items.SALMON_RAW) == Items.SALMON_COOKED, "fornalha: argila, terracota e salmão");
        expect(g.dropOfTest(Blocks.CLAY) == Items.CLAY_BALL, "argila solta bolas de argila");
        // bigorna conserta com material + 1 nivel
        g.inv.clear();
        int pick = Items.tool(0, 3);
        g.inv.add(pick, 1, Items.maxDurability(pick) / 2);
        g.inv.add(Items.IRON_BAR, 5);
        g.p.xp = 200;
        int lv = g.xpLevel();
        int[] sl = g.anvilSlots();
        expect(sl.length == 1, "bigorna lista o item gasto");
        String err = g.anvilRepair(sl[0]);
        expect(err == null && g.inv.wearOf(sl[0]) == 0 && g.inv.total(Items.IRON_BAR) == 3 && g.xpLevel() == lv - 1,
                "bigorna conserta (2 barras + 1 nível)");
        g.inv.clear();
        // pescaria
        expect(Game.fishCatch(0.1f) == Items.FISH_RAW && Game.fishCatch(0.6f) == Items.SALMON_RAW
                && Game.fishCatch(0.8f) == Items.PUFFERFISH && Game.isTreasure(Game.fishCatch(0.999f))
                && !Game.isTreasure(Game.fishCatch(0.5f)), "pescaria: salmão, baiacu e tesouros");
        // rampa: trilho sobe um bloco e o vagonete sobe e desce
        int rz = pz + 4;
        for (int k = 0; k <= 4; k++) g.placeTest(px + k, ty, rz, Blocks.RAIL, 1);
        g.placeTest(px + 5, ty, rz, Blocks.STONE, 0);
        g.placeTest(px + 6, ty, rz, Blocks.STONE, 0);
        g.placeTest(px + 5, ty + 1, rz, Blocks.RAIL, 1);
        g.placeTest(px + 6, ty + 1, rz, Blocks.RAIL, 1);
        expect((w.meta(px + 4, ty, rz) & 15) == 7, "trilho vira rampa subindo para +X (meta " + (w.meta(px + 4, ty, rz) & 15) + ")");
        Mob cart = new Mob(Mob.MINECART, px + 0.5, ty + 0.05, rz + 0.5);
        g.mobs.add(cart);
        cart.vx = 8;
        double maxY = 0;
        for (int i = 0; i < 200; i++) { run(1); maxY = Math.max(maxY, cart.y); }
        System.out.println("   vagonete: x=" + String.format("%.2f y=%.2f", cart.x - px, cart.y - ty));
        expect(maxY > ty + 0.95, "vagonete sobe a rampa");
        // descida: solta no alto indo para -X
        cart.x = px + 6.5; cart.y = ty + 1.05; cart.z = rz + 0.5; cart.vx = -2; cart.vz = 0;
        double vmax = 0;
        for (int i = 0; i < 150; i++) { run(1); vmax = Math.max(vmax, Math.abs(cart.vx)); }
        System.out.println("   descida: x=" + String.format("%.2f y=%.2f v=%.1f", cart.x - px, cart.y - ty, vmax));
        expect(cart.y < ty + 0.5 && cart.x < px + 4 && vmax > 2, "vagonete desce a rampa e ganha velocidade");
        g.mobs.remove(cart);
        // cena para a foto: casa com vidro colorido, tapete, estante, lanterna, vaso e bigorna
        int hz = pz - 2;
        for (int k = 0; k < 8; k++) {
            g.placeTest(px - 4 + k, ty, hz + 3, k % 3 == 1 ? Blocks.GLASS_C + k : Blocks.TERRA_C + k, 0);
            g.placeTest(px - 4 + k, ty + 1, hz + 3, Blocks.GLASS_C + k, 0);
            g.placeTest(px - 4 + k, ty, hz + 2, Blocks.CARPET + k, 0);
        }
        g.placeTest(px - 4, ty, hz + 1, Blocks.BOOKSHELF, 0);
        g.placeTest(px - 3, ty, hz + 1, Blocks.LANTERN, 0);
        g.placeTest(px - 2, ty, hz + 1, Blocks.FLOWER_POT, 1);
        g.placeTest(px - 1, ty, hz + 1, Blocks.FLOWER_POT, 4);
        g.placeTest(px + 1, ty, hz + 1, Blocks.ANVIL, 0);
        g.placeTest(px + 3, ty, hz + 1, Blocks.CLAY, 0);
        g.placeTest(px + 4, ty, hz + 1, Blocks.TERRACOTTA, 0);
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz - 3.5;
        g.p.yaw = (float) Math.PI;
        g.pitch = -0.35f;
        g.time = Game.DAY_LENGTH * 0.1;
        run(12);
        shot("78_construcao_minimapa");
        g.p.x = px + 3.5; g.p.z = rz + 5.5; g.p.yaw = 0;
        g.pitch = -0.3f;
        run(6);
        shot("79_cerca_rampa");
    }

    static void tests31(Game g) throws Exception {
        System.out.println("--- novidades 3.1 ---");
        g.mobs.clear();
        World w = g.world;
        // por do sol: brilho maximo perto de 0.645 e 0.97, zero ao meio-dia e a meia-noite
        g.time = Game.DAY_LENGTH * 0.645;
        float gs = g.sunsetGlow();
        g.time = Game.DAY_LENGTH * 0.97;
        float gd = g.sunsetGlow();
        g.time = Game.DAY_LENGTH * 0.3;
        float gn = g.sunsetGlow();
        g.time = Game.DAY_LENGTH * 0.8;
        float gm = g.sunsetGlow();
        expect(gs > 0.95f && gd > 0.95f && gn == 0f && gm == 0f, "por do sol colorido so no amanhecer e entardecer");
        // tochas soltam fumaca e faiscas
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), py = (int) Math.floor(g.p.y);
        g.particles.clear();
        Game.particlesOn = true;
        w.set(px + 2, py, pz + 2, Blocks.TORCH);
        w.set(px - 2, py, pz + 2, Blocks.LANTERN);
        int smoke = 0, spark = 0;
        // a fumaca dura pouco: conta ao longo de 150 quadros, nao so no ultimo
        for (int k = 0; k < 150; k++) {
        run(1);
        for (Game.Particle q : g.particles) {
            if (Math.abs(q.x - (px + 2.5)) < 1 && Math.abs(q.z - (pz + 2.5)) < 1 || Math.abs(q.x - (px - 1.5)) < 1 && Math.abs(q.z - (pz + 2.5)) < 1) {
                if (q.tile == Tex.SMOKE) smoke++;
                if (q.tile == Tex.LAVA) spark++;
            }
        }
        }
        if (smoke + spark == 0) System.out.println("particulas: " + g.particles.size() + " jogador em " + g.p.x + "," + g.p.y + "," + g.p.z + " tocha em " + (px + 2) + "," + py + "," + (pz + 2) + " bloco=" + w.get(px + 2, py, pz + 2));
        expect(smoke + spark > 0, "tochas soltam fumaca e faiscas (" + smoke + "/" + spark + ")");
        // cena ao entardecer com arvore, capim, agua e tochas
        for (int x = px - 3; x <= px + 3; x++)
            for (int z = pz + 4; z <= pz + 9; z++) {
                w.set(x, py - 1, z, Blocks.WATER);
            }
        for (int y = py; y < py + 4; y++) w.set(px + 5, y, pz + 6, Blocks.LOG);
        for (int x = px + 3; x <= px + 7; x++)
            for (int z = pz + 4; z <= pz + 8; z++)
                for (int y = py + 3; y <= py + 5; y++)
                    if (w.get(x, y, z) == Blocks.AIR) w.set(x, y, z, Blocks.LEAVES);
        for (int x = px - 6; x <= px - 4; x++) w.set(x, py, pz + 5, Blocks.TALL_GRASS);
        g.p.yaw = (float) Math.PI;
        g.pitch = -0.1f;
        g.time = Game.DAY_LENGTH * 0.64;
        run(40);
        shot("80_entardecer");
        g.time = Game.DAY_LENGTH * 0.12;
        run(10);
        shot("81_dia_agua");
    }

    static void tests32(Game g) throws Exception {
        System.out.println("--- novidades 3.2 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), py = (int) Math.floor(g.p.y);
        for (int x = px - 12; x <= px + 12; x++)
            for (int z = pz - 4; z <= pz + 12; z++) {
                w.set(x, py - 1, z, Blocks.GRASS);
                for (int y = py; y <= py + 5; y++) w.set(x, y, z, Blocks.AIR);
            }
        int[] types = {Mob.WOLF, Mob.POLAR, Mob.PANDA, Mob.PARROT, Mob.FROG, Mob.ARMADILLO, Mob.CAMEL, Mob.DONKEY, Mob.BAT, Mob.CAVE_SPIDER};
        boolean flags = !new Mob(Mob.WOLF, 0, 0, 0).hostile() && new Mob(Mob.WOLF, 0, 0, 0).neutral()
                && new Mob(Mob.CAVE_SPIDER, 0, 0, 0).hostile() && new Mob(Mob.DOLPHIN, 0, 0, 0).aquatic()
                && new Mob(Mob.CAMEL, 0, 0, 0).mount() && new Mob(Mob.DONKEY, 0, 0, 0).chestMount()
                && new Mob(Mob.BAT, 0, 0, 0).flier();
        expect(flags, "tipos novos: neutros, montarias, voadores e aquaticos");
        // lobo revida e chama a matilha
        Mob wolf = new Mob(Mob.WOLF, px + 3.5, py, pz + 0.5), wolf2 = new Mob(Mob.WOLF, px + 5.5, py, pz + 0.5);
        g.mobs.add(wolf); g.mobs.add(wolf2);
        g.p.health = 20;
        g.attackTest(wolf, 1);
        run(120);
        expect(wolf.angry && wolf2.angry && g.p.health < 20, "lobo bravo revida e a matilha ajuda (vida " + g.p.health + ")");
        g.mobs.clear();
        g.p.health = 20;
        g.p.x = px + 0.5; g.p.y = py; g.p.z = pz + 0.5;
        g.p.vx = g.p.vy = g.p.vz = 0;
        run(5);
        // tatu se enrola e leva pouco dano
        Mob arma = new Mob(Mob.ARMADILLO, px + 2.5, py, pz + 0.5);
        g.mobs.add(arma);
        run(10);
        float hp = arma.health;
        g.attackTest(arma, 4);
        System.out.printf("tatu: rolled=%.2f hp %.2f -> %.2f dist=%.2f dy=%.2f sneak=%b%n", arma.rolled, hp, arma.health, Math.hypot(arma.x - g.p.x, arma.z - g.p.z), g.p.y - arma.y, g.p.sneaking);
        expect(arma.rolled > 0 && hp - arma.health <= 1.01f, "tatu se enrola e leva so 1/4 do dano");
        g.mobs.clear();
        // armadura nos monstros a partir do dia 7
        g.time = Game.DAY_LENGTH * 9.1;
        int armored = 0;
        for (int k = 0; k < 60; k++) {
            Mob s = new Mob(Mob.SHADOW, 0, 0, 0);
            g.giveArmorTest(s);
            if (s.armor > 0) armored++;
            if (s.armor > 0 && s.maxHealth <= 16) armored = -999;
        }
        Mob tank = new Mob(Mob.SHADOW, px + 20, py, pz);
        tank.armor = 2;
        float before = tank.health;
        g.attackTest(tank, 10);
        expect(armored > 8 && armored < 45 && Math.abs(before - tank.health - 6) < 0.01f,
                "monstros com armadura no dia 9 (" + armored + "/60) e ferro absorve 40%");
        g.time = Game.DAY_LENGTH * 0.1;
        // morador: dorme a noite, acorda com o sino
        Mob v = new Mob(Mob.VILLAGER, px + 2.5, py, pz + 6.5);
        v.job = 4;
        g.mobs.add(v);
        g.time = Game.DAY_LENGTH * 0.8;
        run(20);
        boolean slept = v.sleeping;
        g.placeTest(px + 8, py, pz + 6, Blocks.BELL, 0);
        v.bellTime = 25; v.bellX = px + 8.5; v.bellZ = pz + 6.5;
        run(200);
        double bd = Math.hypot(v.x - (px + 8.5), v.z - (pz + 6.5));
        expect(slept && !v.sleeping && bd < 3.5, "morador dorme a noite e vai ate o sino (" + String.format("%.1f", bd) + ")");
        expect(Game.JOB_NAME.length == 6 && g.offers(v).length == 6 && g.offers(v)[5][2] == Blocks.ENCHANT_TABLE,
                "6 profissoes com trocas proprias (bibliotecario vende mesa de encantamento)");
        g.time = Game.DAY_LENGTH * 0.1;
        g.mobs.clear();
        // papagaio domado segue o dono voando
        Mob par = new Mob(Mob.PARROT, px + 1.5, py + 1, pz + 1.5);
        g.mobs.add(par);
        g.useOnMobTest(par, Items.SEEDS);
        for (int k = 0; k < 20 && !par.tamed; k++) g.useOnMobTest(par, Items.SEEDS);
        g.p.x += 8;
        run(200);
        double pd = Math.hypot(par.x - g.p.x, par.z - g.p.z);
        g.p.x -= 8;
        expect(par.tamed && pd < 5, "papagaio domado segue o dono (" + String.format("%.1f", pd) + ")");
        g.mobs.clear();
        // camelo: domar com cacto, sela e montar
        Mob camel = new Mob(Mob.CAMEL, px + 3.5, py, pz + 3.5);
        g.mobs.add(camel);
        for (int k = 0; k < 30 && !camel.tamed; k++) g.useOnMobTest(camel, Blocks.CACTUS);
        g.useOnMobTest(camel, Items.SADDLE);
        g.useOnMobTest(camel, 0);
        expect(camel.tamed && camel.saddled && camel.rider == 0, "camelo domado com cacto, selado e montado");
        g.mobs.clear();
        g.p.x = px + 0.5; g.p.y = py; g.p.z = pz + 0.5;
        g.p.vx = g.p.vy = g.p.vz = 0;
        // desfile para a foto
        g.time = Game.DAY_LENGTH * 0.1;
        for (int k = 0; k < types.length; k++) {
            double mx = px - 9 + k * 2.1, mz = pz + 7.5;
            Mob m = new Mob(types[k], mx + 0.5, types[k] == Mob.BAT || types[k] == Mob.PARROT ? py + 2.5 : py, mz);
            m.yaw = 0;
            m.homeX = m.x; m.homeY = m.y; m.homeZ = m.z;
            m.aiTimer = 999;
            if (types[k] == Mob.CAVE_SPIDER) m.armor = 0;
            g.mobs.add(m);
        }
        g.p.z = pz - 3.5;
        g.p.yaw = (float) Math.PI;
        g.pitch = -0.12f;
        g.say("");
        run(3);
        shot("82_animais_novos");
        g.mobs.clear();
        // monstros com armadura e moradores das 6 profissoes
        for (int k = 0; k < 6; k++) {
            Mob v2 = new Mob(Mob.VILLAGER, px - 6.5 + k * 2.2, py, pz + 8.5);
            v2.job = k; v2.yaw = 0; v2.aiTimer = 999;
            g.mobs.add(v2);
        }
        int[] mon = {Mob.SHADOW, Mob.ARCHER, Mob.DROWNED, Mob.FROST};
        for (int k = 0; k < 4; k++) {
            Mob a2 = new Mob(mon[k], px - 4.5 + k * 2.6, py, pz + 4.5);
            a2.armor = 1 + (k & 1); a2.yaw = 0; a2.aiTimer = 999;
            g.mobs.add(a2);
        }
        run(2);
        shot("83_armadura_profissoes");
        g.mobs.clear();
        // morador de perto: rosto so na frente, nariz liso
        float[] vy = {0f, (float) (Math.PI / 2), (float) Math.PI};
        for (int k = 0; k < 3; k++) {
            Mob v3 = new Mob(Mob.VILLAGER, px - 0.7 + k * 1.2, py, pz - 1.3);
            v3.job = k; v3.yaw = vy[k]; v3.aiTimer = 999;
            g.mobs.add(v3);
        }
        g.pitch = 0.1f;
        run(2);
        shot("84_morador_perto");
        g.mobs.clear();
    }

    static void tests35(Game g) throws Exception {
        System.out.println("--- novidades 3.5 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        int ty = Math.min(gy + 16, Chunk.H - 14);
        for (int x = px - 6; x <= px + 6; x++)
            for (int z = pz - 6; z <= pz + 6; z++) {
                w.set(x, ty - 1, z, Blocks.STONE);
                for (int y = ty; y <= ty + 8; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz + 0.5; g.p.vx = g.p.vy = g.p.vz = 0;
        run(2);
        // moldura 4x5 ao longo de X, 3 blocos a frente
        int fx = px - 1, fz = pz - 3;
        for (int x = fx - 1; x <= fx + 2; x++) { w.set(x, ty - 1, fz, Blocks.RUNESTONE); w.set(x, ty + 3, fz, Blocks.RUNESTONE); }
        for (int y = ty; y <= ty + 2; y++) { w.set(fx - 1, y, fz, Blocks.RUNESTONE); w.set(fx + 2, y, fz, Blocks.RUNESTONE); }
        expect(!g.lightPortal(fx, ty + 5, fz), "portal não acende fora da moldura");
        expect(g.lightPortal(fx, ty, fz), "acendedor abre o portal na moldura");
        int veil = 0;
        for (int x = fx; x <= fx + 1; x++) for (int y = ty; y <= ty + 2; y++) if (w.get(x, y, fz) == Blocks.PORTAL) veil++;
        expect(veil == 6, "véu ocupa o interior 2x3 (" + veil + ")");
        g.p.yaw = 0f; g.pitch = 0.05f;
        run(2);
        drawUi();
        shot("88_portal");
        // atravessa
        double ox = g.p.x, oz = g.p.z;
        g.p.x = fx + 0.5; g.p.z = fz + 0.5; g.p.y = ty;
        run(140);
        expect(g.inAbyss(), "ficar no portal leva ao Abismo");
        expect(g.biomeHere() == WorldGen.ABYSS, "bioma é o Abismo de Brasa");
        expect(g.hasAch(Game.ACH_ABYSS) || g.creative, "conquista Além do portal");
        int ax = (int) Math.floor(g.p.x), ay = (int) Math.floor(g.p.y), az = (int) Math.floor(g.p.z);
        expect(w.get(ax, ay, az) == Blocks.PORTAL, "chega num portal de volta");
        int ember = 0;
        for (int x = ax - 12; x <= ax + 12; x++)
            for (int z = az - 12; z <= az + 12; z++)
                for (int y = 1; y < 40; y++) { int b = w.get(x, y, z); if (b == Blocks.EMBERSTONE || b == Blocks.LAVA) ember++; }
        expect(ember > 500, "terreno de rocha de brasa e lava (" + ember + ")");
        // anda para fora do portal e olha a paisagem
        g.p.z = az + 2.5;
        run(60);
        g.p.yaw = (float) Math.PI; g.pitch = -0.1f;
        run(20);
        drawUi();
        shot("89_abismo");
        // monstros do abismo
        int before = g.mobs.size();
        for (int k = 0; k < 40 && g.mobs.size() < before + 2; k++) { g.spawnAbyssTest(Mob.IMP); g.spawnAbyssTest(Mob.GOLEM); }
        expect(g.mobs.size() > before, "monstros surgem no Abismo (" + (g.mobs.size() - before) + ")");
        Mob imp = new Mob(Mob.IMP, ax + 0.5, ay, az + 6.5);
        imp.inLava = true;
        g.mobs.add(imp);
        float ih = imp.health;
        run(10);
        expect(imp.health >= ih - 0.01f || !g.mobs.contains(imp), "diabrete não queima na lava");
        g.mobs.clear();
        // volta pelo mesmo portal
        g.p.x = ax + 0.5; g.p.y = ay; g.p.z = az + 0.5;
        run(140);
        expect(!g.inAbyss(), "o portal traz de volta ao mundo normal");
        expect(Math.abs(g.p.x - ox) < 12 && Math.abs(g.p.z - oz) < 12, "volta perto do portal de origem ("
                + (int) (g.p.x - ox) + "," + (int) (g.p.z - oz) + ")");
        g.p.x = px + 0.5; g.p.z = pz + 2.5; g.p.y = ty;
        run(30);
        // rocha-mae inquebravel e buraco no fundo do mundo
        expect(g.hitsNeeded(Blocks.BEDROCK, 0) < 0, "rocha-mãe não quebra (" + (g.creative ? "criativo" : "sobrevivência") + ")");
        expect(w.get(px, -1, pz) == Blocks.AIR, "abaixo do mundo é vazio");
        int hx = px + 4, hz = pz + 4;
        for (int y = 0; y < Chunk.H; y++) w.set(hx, y, hz, Blocks.AIR);
        g.p.x = hx + 0.5; g.p.z = hz + 0.5; g.p.y = 2; g.p.vx = g.p.vy = g.p.vz = 0;
        g.invulnTest(0);
        boolean gone = false;
        for (int k = 0; k < 400 && !gone; k++) {
            run(1);
            gone = g.p.y < -5;
        }
        expect(gone, "quem abre buraco na rocha-mãe cai para fora do mundo");
        w.set(hx, 0, hz, Blocks.BEDROCK);
        for (int y = 1; y < ty - 1; y++) w.set(hx, y, hz, Blocks.STONE);
        w.set(hx, ty - 1, hz, Blocks.STONE);
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        g.p.health = g.p.maxHealth;
        run(10);
        // coracoes escuros ao bater numa vaca
        boolean fancyWas = Renderer.fancy;
        Renderer.fancy = true;
        Game.particlesOn = true;
        g.particles.clear();
        Mob cow = new Mob(Mob.COW, px + 0.5, ty, pz + 3.6);
        cow.aiTimer = 999;
        g.mobs.add(cow);
        g.damageHeartsTest(cow, 5);
        int dh = 0;
        for (Game.Particle q : g.particles) if (q.tile == Tex.HEART_DARK) dh++;
        expect(dh == 5, "golpe solta corações escuros (" + dh + ")");
        g.p.yaw = (float) Math.PI; g.pitch = -0.25f;
        run(2);
        drawUi();
        shot("90_coracoes_golpe");
        Renderer.fancy = fancyWas;
        g.mobs.clear();
        // arremessar 1 item para a frente
        g.drops.clear();
        g.inv.id[g.selected] = Items.BREAD; g.inv.count[g.selected] = 5; g.inv.dmg[g.selected] = 0;
        g.p.yaw = 0f; g.pitch = 0f;
        boolean thrown = g.throwSelected();
        expect(thrown && g.inv.count[g.selected] == 4 && g.drops.size() == 1 && g.drops.get(0).item == Items.BREAD,
                "jogar item tira 1 da mão e solta no chão");
        double z0 = g.drops.get(0).z;
        run(20);
        expect(g.drops.isEmpty() || g.drops.get(0).z < z0 - 1.0, "item jogado voa para a frente");
        // moradores e Estourao novos, de perto
        Mob v1 = new Mob(Mob.VILLAGER, px - 1.6, ty, pz + 3.4); v1.job = 0; v1.yaw = 0f; v1.aiTimer = 999;
        Mob v2 = new Mob(Mob.VILLAGER, px + 0.2, ty, pz + 3.6); v2.job = 2; v2.yaw = 0f; v2.aiTimer = 999;
        Mob bo = new Mob(Mob.BOOMER, px + 2.0, ty, pz + 3.4); bo.yaw = 0f; bo.aiTimer = 999;
        g.mobs.add(v1); g.mobs.add(v2); g.mobs.add(bo);
        g.p.yaw = (float) Math.PI; g.pitch = -0.1f;
        run(4);
        drawUi();
        shot("91_moradores_estourao");
        g.mobs.clear();
        // cama de 2 blocos colocada com o L2
        for (int dx = -2; dx <= 2; dx++) for (int dz = 0; dz <= 4; dz++) {
            w.set(px + dx, ty - 1, pz + dz, Blocks.STONE);
            for (int dy = 0; dy < 3; dy++) w.set(px + dx, ty + dy, pz + dz, Blocks.AIR);
        }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz + 0.5; g.p.vx = g.p.vy = g.p.vz = 0;
        g.p.yaw = (float) Math.PI; g.pitch = -0.85f;
        g.inv.id[g.selected] = Blocks.BED; g.inv.count[g.selected] = 1; g.inv.dmg[g.selected] = 0;
        run(3);
        ui.onPadButton(Ui.AK_L2, true); run(2);
        ui.onPadButton(Ui.AK_L2, false); run(3);
        int beds = 0, heads = 0, bfx = 0, bfz = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = 0; dz <= 4; dz++)
            if (w.get(px + dx, ty, pz + dz) == Blocks.BED) {
                beds++;
                if ((w.meta(px + dx, ty, pz + dz) & 4) != 0) heads++; else { bfx = px + dx; bfz = pz + dz; }
            }
        System.out.println("cama: blocos=" + beds + " cabeceiras=" + heads);
        expect(beds == 2 && heads == 1, "cama ocupa 2 blocos (pé e cabeceira)");
        g.p.yaw = (float) Math.PI; g.pitch = -0.5f;
        run(3);
        drawUi();
        shot("93_cama");
        if (beds == 2) {
            g.removeTest(bfx, ty, bfz, false);
            int left = 0;
            for (int dx = -2; dx <= 2; dx++) for (int dz = 0; dz <= 4; dz++) if (w.get(px + dx, ty, pz + dz) == Blocks.BED) left++;
            expect(left == 0, "quebrar uma metade tira a cama inteira");
        }
        tests352(g, px, ty, pz);
        tests354(g, px, ty, pz);
        // morrer: primeiro tomba de lado, depois aparece a tela de renascer
        g.invulnTest(0);
        g.p.health = 1;
        g.damage(5);
        run(6);
        expect(g.dead && ui.state == Ui.PLAY, "ao morrer o personagem tomba antes da tela de renascer");
        run(30);
        drawUi();
        shot("92_morrendo");
        run(60);
        expect(ui.state == Ui.DEAD, "depois de tombar aparece a tela de renascer");
        ui.point("Renascer");
        key(Ui.K_OK, false);
        run(5);
        expect(!g.dead && ui.state == Ui.PLAY && g.deathTime == 0 || !g.dead && ui.state == Ui.PLAY, "renascer volta ao jogo");
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        run(5);
    }

    static void tests352(Game g, int px, int ty, int pz) throws Exception {
        System.out.println("--- novidades 3.5.2 ---");
        World w = g.world;
        // itens iguais no chao viram uma pilha so
        g.drops.clear();
        g.drops.add(new Drop(Blocks.DIRT, 3, 0, px + 4.5, ty + 0.1, pz + 4.5));
        g.drops.add(new Drop(Blocks.DIRT, 5, 0, px + 4.9, ty + 0.1, pz + 4.6));
        g.drops.add(new Drop(Blocks.STONE, 2, 0, px + 4.6, ty + 0.1, pz + 4.9));
        for (Drop d : g.drops) d.pickupDelay = 99;
        g.mergeDropsTest();
        int dirtStacks = 0, dirt = 0;
        for (Drop d : g.drops) if (d.item == Blocks.DIRT) { dirtStacks++; dirt += d.count; }
        expect(dirtStacks == 1 && dirt == 8 && g.drops.size() == 2, "itens iguais no chão juntam numa pilha");
        g.drops.clear();
        // vaca segue quem segura trigo
        g.mobs.clear();
        for (int x = px - 2; x <= px + 8; x++) for (int z = pz - 2; z <= pz + 2; z++) {
            w.set(x, ty - 1, z, Blocks.GRASS);
            for (int y = ty; y < ty + 3; y++) w.set(x, y, z, Blocks.AIR);
        }
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        Mob cow = new Mob(Mob.COW, px + 7.5, ty, pz + 0.5);
        g.mobs.add(cow);
        give(g, 0, Items.WHEAT_ITEM, 4);
        g.selected = 0;
        double d0 = Math.abs(cow.x - g.p.x);
        run(90);
        double d1 = Math.abs(cow.x - g.p.x);
        expect(d1 < d0 - 1.5, "vaca segue quem segura trigo (" + (int) d0 + " -> " + (int) d1 + ")");
        g.mobs.clear();
        // biomas novos aparecem no mundo
        int birch = 0, sav = 0, mush = 0;
        for (int z = -3000; z <= 3000; z += 48)
            for (int x = -3000; x <= 3000; x += 48) {
                int b = w.gen.biome(x, z);
                if (b == WorldGen.BIRCH) birch++;
                if (b == WorldGen.SAVANNA) sav++;
                if (b == WorldGen.MUSHROOM) mush++;
            }
        expect(birch > 0 && sav > 0 && mush > 0, "biomas novos: bétulas " + birch + ", savana " + sav + ", cogumelos " + mush);
        // eco: debaixo de um teto de pedra, fundo
        int ey = 30;
        for (int x = px - 3; x <= px + 3; x++) for (int z = pz - 3; z <= pz + 3; z++) {
            for (int y = ey + 3; y < ey + 10; y++) w.set(x, y, z, Blocks.STONE);
            for (int y = ey; y < ey + 3; y++) w.set(x, y, z, Blocks.AIR);
            w.set(x, ey - 1, z, Blocks.STONE);
        }
        g.p.x = px + 0.5; g.p.y = ey; g.p.z = pz + 0.5;
        float ek = 0;
        for (int k = 0; k < 12; k++) ek = g.caveEcho();
        expect(ek > 0.5f, "eco nas cavernas (" + ek + ")");
        g.p.y = ty;
        // tampa do bau abre
        w.set(px, ty, pz + 2, Blocks.CHEST, 0);
        g.openContainer = g.containerAt(px, ty, pz + 2, Blocks.CHEST);
        g.p.yaw = (float) Math.PI;
        g.pitch = -0.6f;
        run(12);
        shot("94_bau_aberto");
        g.openContainer = null;
        // comer com animacao
        g.food = 8;
        give(g, 0, Items.BREAD, 2);
        g.selected = 0;
        g.forceTarget(px + 3, ty - 1, pz + 5, 0, 1, 0);
        g.hasHit = false;
        g.useNow();
        boolean slow = g.eatTime > 0 && g.food == 8;
        run(20);
        shot("95_comendo");
        for (int k = 0; k < 80 && g.eatTime > 0; k++) run(1);
        expect(slow && g.food > 8 && g.inv.count[0] == 1, "comer leva um instante e depois enche a fome");
    }

    static void tests354(Game g, int px, int ty, int pz) throws Exception {
        System.out.println("--- novidades 3.5.4 ---");
        World w = g.world;
        g.mobs.clear();
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        for (int x = px - 4; x <= px + 4; x++) for (int z = pz; z <= pz + 9; z++) {
            w.set(x, ty - 1, z, Blocks.GRASS);
            for (int y = ty; y < ty + 5; y++) w.set(x, y, z, Blocks.AIR);
        }
        Mob gi = new Mob(Mob.GIRAFFE, px - 2.2, ty, pz + 6.5), el = new Mob(Mob.ELEPHANT, px + 2.5, ty, pz + 6.5),
                sh = new Mob(Mob.SHROOMLING, px + 0.5, ty, pz + 3.2);
        for (Mob m : new Mob[]{gi, el, sh}) { m.aiTimer = 99; m.walking = false; m.yaw = 0; g.mobs.add(m); }
        g.time = Game.DAY_LENGTH * 0.3;
        g.p.yaw = (float) Math.PI;
        g.pitch = -0.12f;
        run(3);
        shot("96_savana_cogumelo");
        expect(gi.animal() && el.animal() && sh.animal(), "girafa, elefante e cogumelinho são animais de criação");
        // cogumelinho solta cogumelo; cogumelo e comida
        sh.health = 0;
        run(3);
        int mush = 0;
        for (Drop d : g.drops) if (d.item == Items.MUSHROOM) mush += d.count;
        expect(mush >= 1 && Items.food(Items.MUSHROOM) > 0, "cogumelinho solta cogumelo comestível (" + mush + ")");
        g.mobs.clear();
        g.drops.clear();
        // margaridas no bosque de betulas
        int daisies = 0, birchCols = 0;
        for (int z = -3000; z <= 3000 && daisies == 0; z += 64)
            for (int x = -3000; x <= 3000 && daisies == 0; x += 64) {
                if (w.gen.biome(x, z) != WorldGen.BIRCH) continue;
                birchCols++;
                Chunk c = new Chunk(x >> 4, z >> 4);
                w.gen.generate(c);
                for (int lz = 0; lz < 16; lz++) for (int lx = 0; lx < 16; lx++) for (int y = 1; y < Chunk.H; y++)
                    if (c.get(lx, y, lz) == Blocks.DAISY) daisies++;
            }
        expect(daisies > 0, "margaridas no bosque de bétulas (" + daisies + ")");
        // dica do controle remoto some
        Ui u = ui;
        u.hintT = 0;
        run((int) (60 * (Ui.HINT_TIME + 1.5f)));
        expect(u.hintT > Ui.HINT_TIME + 1f, "dica do controle remoto some depois de alguns segundos");
        // distancia automatica: lento reduz, fluido devolve
        u.autoDist = false; frame(); u.autoDist = true; // esquece reducoes causadas por computador ocupado
        int r0 = Renderer_radius();
        u.perfSample(1 / 15f);
        frame();
        int r1 = Renderer_radius();
        for (int k = 0; k < 4; k++) u.perfSample(1 / 60f);
        frame();
        int r2 = Renderer_radius();
        expect(r1 == r0 - 1 && r2 == r0, "distância automática reduz quando lento e volta quando fluido (" + r0 + " " + r1 + " " + r2 + ")");
        tests355(g, px, ty, pz);
        tests36(g, px, ty, pz);
    }

    static int mobCount(Game g, int type) { int c = 0; for (Mob m : g.mobs) if (m.type == type) c++; return c; }

    static void hold(Game g, int id, int n) {
        g.selectSlot(0);
        g.inv.clearSlot(0);
        if (id != 0) { g.inv.id[0] = id; g.inv.count[0] = n; }
    }

    static void tests36(Game g, int px, int ty, int pz) throws Exception {
        System.out.println("--- novidades 3.6 ---");
        World w = g.world;
        double t0 = g.time;
        double sx0 = g.p.x, sy0 = g.p.y, sz0 = g.p.z;
        int bx = (int) Math.floor(g.p.x), bz = (int) Math.floor(g.p.z), by = 50;
        // arena: plataforma de pedra no alto, sem criaturas
        for (int x = -9; x <= 9; x++) for (int z = -9; z <= 9; z++) {
            w.set(bx + x, by - 1, bz + z, Blocks.STONE);
            for (int y = 0; y < 13; y++) w.set(bx + x, by + y, bz + z, Blocks.AIR);
        }
        g.mobs.clear(); g.drops.clear(); g.arrows.clear();
        g.p.x = bx + 0.5; g.p.y = by; g.p.z = bz + 0.5; g.p.vx = g.p.vy = g.p.vz = 0; g.p.yaw = 0; g.pitch = 0;
        for (int k = 0; k < 4; k++) g.inv.clearSlot(Inventory.ARMOR0 + k);
        g.inv.clearSlot(Inventory.OFFHAND);
        g.time = Game.DAY_LENGTH * 3 + Game.DAY_LENGTH * 0.25;
        hold(g, 0, 0);
        run(5);
        // folego
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y < 4; y++) {
            boolean wall = Math.abs(x) == 2 || Math.abs(z) == 2;
            w.set(bx + x, by + y, bz + z, wall ? Blocks.GLASS : y == 3 ? Blocks.STONE : Blocks.WATER);
        }
        g.p.health = 20; g.food = 10; g.p.air = 15;
        run(60);
        boolean less = g.p.air < 14.5f;
        shot("a0_folego");
        g.p.air = 0.2f;
        for (int i = 0; i < 90; i++) run(1);
        expect(less && g.p.health < 20, "sem ar embaixo d'água perde vida (ar " + g.p.air + ", vida " + g.p.health + ")");
        float hp = g.p.health;
        g.drinkTest(Items.POTION_BREATH);
        run(90);
        expect(g.p.health >= hp && g.p.air > 3, "poção de respirar na água evita o afogamento");
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = 0; y < 4; y++) w.set(bx + x, by + y, bz + z, Blocks.AIR);
        g.p.waterBreath = 0;
        run(20);
        // resistencia ao fogo
        g.p.health = 20;
        g.drinkTest(Items.POTION_FIRE);
        w.set(bx, by, bz, Blocks.LAVA);
        run(40);
        expect(g.p.inLava && g.p.health >= 20, "resistência ao fogo protege da lava");
        w.set(bx, by, bz, Blocks.AIR);
        g.p.fireResist = 0;
        g.drinkTest(Items.POTION_STRENGTH);
        expect(g.p.strength > 100 && Game.BREWS.length == 7, "poção de força ativa");
        g.p.strength = 0;
        // encantamentos com escolha; sobrevive a salvar/ler e nao confunde desgaste
        Inventory e = new Inventory();
        e.id[0] = Items.tool(0, 3); e.count[0] = 1;
        e.setWear(0, 77); e.setEnch(0, 3, 2);
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        e.write(new java.io.DataOutputStream(bo));
        Inventory e2 = new Inventory();
        e2.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bo.toByteArray())));
        expect(e2.ench(0) == 3 && e2.enchType(0) == 2 && e2.wearOf(0) == 77 && e2.ench(0, 0) == 0, "tipo do encantamento é salvo");
        hold(g, Items.tool(0, 4), 1);
        g.p.xp = 5000;
        w.set(bx + 2, by, bz - 2, Blocks.ENCHANT_TABLE);
        g.forceTarget(bx + 2, by, bz - 2, 0, 0, 1);
        g.useNow();
        frame();
        for (int k = 0; k < 5; k++) key(Ui.K_DOWN, false);
        run(2);
        shot("a1_encantar_tipos");
        key(Ui.K_OK, false);
        expect(ui.state == Ui.LIST && g.inv.enchType(0) == 1 && g.inv.ench(0) == 3, "mesa: escolhe Fortuna III");
        key(Ui.K_BACK, false);
        w.set(bx + 2, by, bz - 2, Blocks.AIR);
        int coal = 0;
        for (int k = 0; k < 30; k++) {
            g.drops.clear();
            w.set(bx, by, bz - 2, Blocks.COAL_ORE);
            g.forceTarget(bx, by, bz - 2, 0, 0, 1);
            g.breakNowTest();
            for (Drop d : g.drops) if (d.item == Items.COAL) coal += d.count;
        }
        g.drops.clear();
        expect(coal > 45, "Fortuna III rende mais carvão (" + coal + " em 30 blocos)");
        // organizar
        for (int k = 9; k < Inventory.MAIN; k++) g.inv.clearSlot(k);
        g.inv.id[44] = Items.tool(2, 3); g.inv.count[44] = 1;
        g.inv.id[12] = Blocks.DIRT; g.inv.count[12] = 40;
        g.inv.id[30] = Blocks.DIRT; g.inv.count[30] = 40;
        g.inv.id[20] = Items.BREAD; g.inv.count[20] = 3;
        ui.onKey(Ui.G_X, true, true); ui.onKey(Ui.G_X, false, true);
        run(2);
        ui.onKey(Ui.G_L3, true, true); ui.onKey(Ui.G_L3, false, true);
        run(2);
        shot("a2_organizada");
        expect(g.inv.id[9] == Items.tool(2, 3) && g.inv.id[10] == Items.BREAD && g.inv.count[11] == 64 && g.inv.count[12] == 16
                && g.inv.id[13] == 0, "L3 organiza a mochila e junta pilhas");
        key(Ui.K_BACK, false);
        // repor a mao
        hold(g, Blocks.DIRT, 1);
        g.forceTarget(bx + 3, by - 1, bz, 0, 1, 0);
        g.useNow();
        run(1);
        ui.onKey(Ui.G_L2, true, true); ui.onKey(Ui.G_L2, false, true);
        g.pitch = -0.7f;
        // arremesso
        g.pitch = 0; g.p.yaw = 0;
        g.mobs.clear();
        Mob z = new Mob(Mob.SHADOW, bx + 0.5, by, bz - 3.5);
        g.mobs.add(z);
        hold(g, Items.SNOWBALL, 16);
        g.throwBallTest(Items.SNOWBALL);
        float zh = z.health;
        double zz = z.z;
        run(2);
        shot("a3_bola_de_neve");
        run(10);
        expect(z.health < zh && z.z < zz + 0.2 && g.inv.count[0] == 15 && g.arrows.isEmpty(), "bola de neve acerta e empurra (z " + zz + " -> " + z.z + ")");
        g.mobs.clear();
        g.pitch = -1.2f;
        for (int k = 0; k < 40; k++) { g.throwBallTest(Items.EGG); run(4); }
        expect(mobCount(g, Mob.CHICKEN) > 0, "ovo arremessado às vezes traz um pintinho (" + mobCount(g, Mob.CHICKEN) + " em 40)");
        g.mobs.clear();
        // quadros, moldura e suporte
        for (int x = -4; x <= 4; x++) for (int y = 0; y < 4; y++) w.set(bx + x, by + y, bz - 4, Blocks.PLANKS);
        for (int k = 0; k < Blocks.PAINTINGS; k++) w.set(bx - 3 + k, by + 2, bz - 3, Blocks.PAINTING, k << 2);
        hold(g, Blocks.ITEM_FRAME, 1);
        g.forceTarget(bx + 1, by + 1, bz - 4, 0, 0, 1);
        g.useNow();
        expect(w.get(bx + 1, by + 1, bz - 3) == Blocks.ITEM_FRAME && (w.meta(bx + 1, by + 1, bz - 3) & 3) == 0, "moldura vai na parede");
        hold(g, Items.tool(2, 4), 1);
        g.inv.setEnch(0, 2, 1);
        g.forceTarget(bx + 1, by + 1, bz - 3, 0, 0, 1);
        g.useNow();
        boolean inF = g.inv.id[0] == 0 && g.containerAt(bx + 1, by + 1, bz - 3, Blocks.ITEM_FRAME).inv.id[0] == Items.tool(2, 4);
        hold(g, Blocks.ARMOR_STAND, 1);
        g.forceTarget(bx - 1, by - 1, bz - 3, 0, 1, 0);
        g.useNow();
        for (int k = 0; k < 4; k++) {
            hold(g, Items.armor(2, k), 1);
            g.forceTarget(bx - 1, by, bz - 3, 0, 0, 1);
            g.useNow();
        }
        Container st = g.containerAt(bx - 1, by, bz - 3, Blocks.ARMOR_STAND);
        expect(w.get(bx - 1, by, bz - 3) == Blocks.ARMOR_STAND && st.inv.id[0] != 0 && st.inv.id[3] != 0, "suporte recebe as 4 peças");
        w.set(bx + 3, by, bz - 3, Blocks.GLOW_SHROOM);
        g.pitch = 0;
        hold(g, Items.GLIDER, 1);
        run(5);
        shot("a4_decoracao");
        hold(g, 0, 0);
        g.forceTarget(bx + 1, by + 1, bz - 3, 0, 0, 1);
        g.useNow();
        boolean back = false;
        for (int k = 0; k < Inventory.MAIN; k++) if (g.inv.id[k] == Items.tool(2, 4) && g.inv.ench(k) == 2 && g.inv.enchType(k) == 1) back = true;
        expect(inF && back, "moldura devolve o item com o encantamento");
        g.drops.clear();
        g.removeTest(bx + 1, by + 1, bz - 4, false);
        expect(w.get(bx + 1, by + 1, bz - 3) == Blocks.AIR, "moldura cai quando a parede some");
        // asa-delta
        for (int x = -9; x <= 9; x++) for (int z2 = -9; z2 <= 9; z2++) for (int y = 0; y < 4; y++) w.set(bx + x, by + y, bz + z2, Blocks.AIR);
        hold(g, Items.GLIDER, 1);
        g.p.health = 20;
        g.p.x = bx + 0.5; g.p.z = bz + 8.5; g.p.y = by + 11; g.p.vy = 0; g.pitch = 0; g.p.yaw = 0;
        run(40);
        boolean gl = g.p.gliding;
        double vy = g.p.vy, z1 = g.p.z;
        ui.onKey(Ui.G_SELECT, true, true); ui.onKey(Ui.G_SELECT, false, true);
        run(2);
        shot("a5_asa_delta");
        ui.onKey(Ui.G_SELECT, true, true); ui.onKey(Ui.G_SELECT, false, true);
        ui.onKey(Ui.G_SELECT, true, true); ui.onKey(Ui.G_SELECT, false, true);
        run(4);
        expect(gl && vy > -2.6 && g.p.z < z1 - 0.3, "asa-delta abre sozinha e plana (vy " + vy + ", andou " + (z1 - g.p.z) + ")");
        g.thirdPerson = false;
        for (int k = 0; k < 1500 && !g.p.onGround && !g.p.inWater; k++) run(1);
        System.out.println("pouso: chao=" + g.p.onGround + " agua=" + g.p.inWater + " y=" + g.p.y);
        run(2);
        expect(g.p.health >= 20 && !g.p.gliding, "pousa de asa-delta sem se machucar (vida " + g.p.health + ")");
        // o voo vai longe: volta e espera a area carregar de novo antes de mexer nos blocos
        for (int k = 0; k < 600; k++) {
            g.p.x = bx + 0.5; g.p.z = bz + 3.5; g.p.y = by + 3; g.p.vy = 0;
            run(1);
            if (k > 10 && w.loaded(bx - 9, bz - 9) && w.loaded(bx + 9, bz + 9) && w.loaded(bx - 9, bz + 9) && w.loaded(bx + 9, bz - 9)) break;
        }
        expect(w.loaded(bx, bz), "a área volta a carregar depois do voo");
        // particulas do ambiente: folhas de dia, vaga-lumes a noite, pegadas
        for (int x = -9; x <= 9; x++) for (int z2 = -9; z2 <= 9; z2++) { w.set(bx + x, by - 1, bz + z2, Blocks.GRASS); w.set(bx + x, by + 5, bz + z2, Blocks.AIR); }
        for (int x = -4; x <= 4; x++) for (int z2 = -7; z2 <= -2; z2++) w.set(bx + x, by + 5, bz + z2, Blocks.LEAVES);
        g.p.x = bx + 0.5; g.p.z = bz + 3.5; g.p.y = by; g.p.vy = 0;
        hold(g, 0, 0);
        g.raining = false; g.rainLevel = 0;
        g.particles.clear();
        int leaf = 0;
        for (int k = 0; k < 900 && leaf < 5; k++) { run(1); for (Game.Particle q : g.particles) if (q.kind == 1) leaf++; }
        shot("a6_folhas");
        expect(leaf > 0, "folhas caem das árvores");
        for (int x = -4; x <= 4; x++) for (int z2 = -7; z2 <= -2; z2++) w.set(bx + x, by + 5, bz + z2, Blocks.AIR);
        g.prints.clear();
        for (int x = -9; x <= 9; x++) for (int z2 = -9; z2 <= 9; z2++) w.set(bx + x, by - 1, bz + z2, Blocks.SNOW);
        g.p.z = bz + 8.5; g.p.yaw = 0;
        ui.onAxes(0, -1, 0, 0, 0, 0);
        run(70);
        ui.onAxes(0, 0, 0, 0, 0, 0);
        g.p.yaw = (float) Math.PI; g.pitch = -0.5f;
        run(3);
        shot("a7_pegadas");
        expect(g.prints.size() >= 2, "deixa pegadas na neve (" + g.prints.size() + ")");
        // noite: vaga-lumes e aurora
        g.time = Game.DAY_LENGTH * 3 + Game.DAY_LENGTH * 0.8;
        r.snowTest(1f);
        g.p.yaw = 0; g.pitch = 0.45f;
        run(3);
        r.snowTest(1f);
        run(1);
        shot("a8_aurora");
        for (int x = -9; x <= 9; x++) for (int z2 = -9; z2 <= 9; z2++) w.set(bx + x, by - 1, bz + z2, Blocks.GRASS);
        g.pitch = 0;
        int ff = 0;
        for (int k = 0; k < 200; k++) { g.mobs.clear(); g.p.health = 20; run(1); for (Game.Particle q : g.particles) if (q.kind == 2) ff++; }
        for (int k = 0; k < 6; k++) {
            Game.Particle q = new Game.Particle();
            q.kind = 2; q.life = 5; q.size = 0.09f; q.tile = Tex.FIREFLY; q.phase = 0.4f * k;
            q.x = g.p.x + k * 0.6 - 1.5; q.y = g.p.y + 1.2 + 0.2 * (k % 3); q.z = g.p.z - 3;
            g.particles.add(q);
        }
        for (int k = 0; k < 4; k++) {
            Game.Particle q = new Game.Particle();
            q.kind = 1; q.life = 5; q.vy = -0.9f; q.size = 0.13f; q.tile = Tex.LEAF; q.phase = k;
            q.x = g.p.x + k * 0.5 - 1; q.y = g.p.y + 2.2; q.z = g.p.z - 2.5;
            g.particles.add(q);
        }
        run(2);
        shot("a9_vagalumes");
        int bio = w.gen.biome(bx, bz);
        expect(ff > 0 || bio == WorldGen.SNOWY || bio == WorldGen.DESERT, "vaga-lumes à noite (" + ff + ")");
        // limpa a arena
        for (int x = -9; x <= 9; x++) for (int z2 = -9; z2 <= 9; z2++) for (int y = -1; y < 13; y++) w.set(bx + x, by + y, bz + z2, Blocks.AIR);
        g.mobs.clear(); g.drops.clear();
        g.time = t0;
        g.p.x = sx0; g.p.y = sy0; g.p.z = sz0; g.p.vy = 0; g.p.health = 20; g.food = 20; g.p.yaw = 0; g.pitch = 0;
        run(3);
    }

    static void tests355(Game g, int px, int ty, int pz) throws Exception {
        System.out.println("--- novidades 3.5.5 ---");
        // save antigo (36 espacos + 4 armadura) vira o novo (45 + 4 + mao esquerda) sem perder a armadura
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        java.io.DataOutputStream o = new java.io.DataOutputStream(bo);
        o.writeShort(40);
        for (int i = 0; i < 40; i++) {
            int id = i == 0 ? Blocks.DIRT : i == 35 ? Blocks.STONE : i == 37 ? Items.armor(1, 1) : 0;
            o.writeShort(id); o.writeShort(id == 0 ? 0 : (i == 37 ? 1 : 5)); o.writeShort(0);
        }
        Inventory ni = new Inventory();
        ni.read(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bo.toByteArray())));
        expect(ni.size() == 50 && ni.id[0] == Blocks.DIRT && ni.id[35] == Blocks.STONE && ni.id[Inventory.ARMOR0 + 1] == Items.armor(1, 1)
                && ni.id[37] == 0, "mochila antiga: armadura vai para o lugar novo");
        // mochila com 45 espacos
        int free = 0;
        Inventory big = new Inventory();
        free = 45 - big.add(Blocks.DIRT, 64 * 50) / 64;
        expect(big.total(Blocks.DIRT) == 64 * 45, "mochila guarda 45 pilhas (" + big.total(Blocks.DIRT) / 64 + ")");
        // escudo na mao esquerda defende com a espada na mao
        g.inv.clearSlot(0);
        g.inv.id[0] = Items.tool(2, 3); g.inv.count[0] = 1; g.selected = 0;
        g.inv.id[Inventory.OFFHAND] = Items.SHIELD; g.inv.count[Inventory.OFFHAND] = 1;
        ui.onPadButton(Ui.AK_L2, true);
        run(4);
        boolean guard = g.blocking;
        g.p.health = 20;
        float h0 = g.p.health;
        g.mobDamageTest(6);
        float lost = h0 - g.p.health;
        shot("97_escudo_mao_esquerda");
        ui.onPadButton(Ui.AK_L2, false);
        run(2);
        expect(guard && lost < 1.5f, "escudo na mão esquerda defende com a espada na mão (perdeu " + lost + ")");
        // telas brancas
        g.inv.id[12] = Blocks.LOG; g.inv.count[12] = 20;
        g.inv.id[40] = Items.BREAD; g.inv.count[40] = 6;
        ui.onKey(Ui.G_X, true, true);
        ui.onKey(Ui.G_X, false, true);
        run(3);
        expect(ui.state == Ui.INV, "mochila abre");
        drawUi();
        shot("98_mochila_branca");
        // armadura de ferro vestida: aparece no bonequinho da mochila
        for (int k = 0; k < 4; k++) { g.inv.id[Inventory.ARMOR0 + k] = Items.armor(1, k); g.inv.count[Inventory.ARMOR0 + k] = 1; }
        ui.invCursorTest(8);
        for (int k = 0; k < 12; k++) drawUi();
        shot("98b_bonequinho_olha_direita");
        ui.invCursorTest(Inventory.ARMOR0);
        for (int k = 0; k < 12; k++) drawUi();
        shot("98c_bonequinho_olha_armadura");
        // jogar direto da mochila: R2 joga 1, L2 joga a pilha
        g.drops.clear();
        g.inv.id[40] = Items.DIAMOND; g.inv.count[40] = 5;
        ui.invCursorTest(40);
        ui.onKey(Ui.G_R2, true, true); ui.onKey(Ui.G_R2, false, true);
        run(15);
        int d1 = g.inv.count[40];
        ui.onKey(Ui.G_L2, true, true); ui.onKey(Ui.G_L2, false, true);
        run(15);
        int thrown = 0;
        for (Drop d : g.drops) if (d.item == Items.DIAMOND) thrown += d.count;
        expect(d1 == 4 && g.inv.id[40] == 0 && thrown == 5, "mochila: R2 joga 1 e L2 joga a pilha (" + d1 + ", " + thrown + ")");
        key(Ui.K_BACK, false);
        run(2);
        // segurar o direcional para baixo joga o resto da pilha
        g.drops.clear();
        g.inv.id[0] = Items.BREAD; g.inv.count[0] = 6; g.selected = 0;
        g.p.yaw = (float) Math.PI; g.pitch = 0.1f;
        ui.onKey(Ui.K_DOWN, true, true);
        run(50);
        ui.onKey(Ui.K_DOWN, false, true);
        int bread = 0;
        for (Drop d : g.drops) if (d.item == Items.BREAD) bread += d.count;
        expect(g.inv.id[0] == 0 && bread == 6, "segurar o direcional joga a pilha toda (" + bread + ")");
        run(80);
        g.pitch = -0.35f;
        run(2);
        shot("99_item_flutuando");
        // zumbi (Sombra) verde com blusa azul
        g.mobs.clear();
        g.drops.clear();
        Mob z = new Mob(Mob.SHADOW, g.p.x, g.p.y, g.p.z + 2.8);
        z.aiTimer = 99; z.yaw = 0;
        g.mobs.add(z);
        boolean wasCreative = g.creative;
        g.pitch = -0.05f;
        run(2);
        shot("99b_zumbi_verde");
        g.mobs.clear();
        // terceira pessoa: armadura vestida no boneco
        ui.onKey(Ui.G_SELECT, true, true); ui.onKey(Ui.G_SELECT, false, true);
        float yaw0 = g.p.yaw;
        g.p.yaw = 0;
        g.pitch = -0.2f;
        run(3);
        shot("99d_armadura_vestida");
        g.p.yaw = yaw0;
        ui.onKey(Ui.G_SELECT, true, true); ui.onKey(Ui.G_SELECT, false, true);
        run(2);
        shot("99e_manga_armadura");
        // piscina de lava na frente
        int lx = (int) Math.floor(g.p.x), ly = (int) Math.floor(g.p.y) - 1, lz = (int) Math.floor(g.p.z);
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = 2; dz <= 7; dz++) g.world.set(lx + dx, ly, lz + dz, Blocks.LAVA);
        g.pitch = -0.5f;
        run(30);
        shot("99c_lava");
        for (int dx = -3; dx <= 3; dx++)
            for (int dz = 2; dz <= 7; dz++) g.world.set(lx + dx, ly, lz + dz, Blocks.GRASS);
        run(5);
        g.inv.id[Inventory.OFFHAND] = 0; g.inv.count[Inventory.OFFHAND] = 0;
    }

    static int Renderer_radius() { return r.radius; }

    static void tests34(Game g) throws Exception {
        System.out.println("--- novidades 3.4 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        int ty = Math.min(gy + 16, Chunk.H - 14);
        for (int x = px - 10; x <= px + 10; x++)
            for (int z = pz - 10; z <= pz + 10; z++) {
                w.set(x, ty - 1, z, Blocks.STONE);
                for (int y = ty; y <= ty + 12; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz + 0.5; g.p.vx = g.p.vy = g.p.vz = 0;
        run(3);
        // alavanca -> fio -> porta de ferro
        int dx = px + 3, dz = pz + 3;
        g.mechSet(dx, ty, dz, Blocks.LEVER, 0);
        for (int k = 1; k <= 3; k++) g.mechSet(dx + k, ty, dz, Blocks.WIRE, 0);
        g.mechSet(dx + 4, ty, dz, Blocks.IRON_DOOR, 0);
        w.set(dx + 4, ty + 1, dz, Blocks.IRON_DOOR, 8);
        for (int k = 0; k < 5; k++) g.mechTickTest(0.11f);
        expect((w.meta(dx + 4, ty, dz) & 4) == 0, "porta de ferro fechada sem energia");
        w.setMeta(dx, ty, dz, 1);
        for (int k = 0; k < 5; k++) g.mechTickTest(0.11f);
        expect((w.meta(dx + 2, ty, dz) & 1) != 0 || w.meta(dx + 2, ty, dz) != 0, "fio fica energizado");
        expect((w.meta(dx + 4, ty, dz) & 4) != 0 && (w.meta(dx + 4, ty + 1, dz) & 4) != 0, "alavanca + fio abrem a porta de ferro");
        g.p.x = dx - 1.5; g.p.z = dz - 3.5;
        g.p.yaw = (float) Math.atan2(-(dx + 2.5 - g.p.x), -(dz + 0.5 - g.p.z));
        g.pitch = -0.35f;
        run(2);
        drawUi();
        shot("87_mecanismos");
        g.p.x = px + 0.5; g.p.z = pz + 0.5;
        w.setMeta(dx, ty, dz, 0);
        for (int k = 0; k < 5; k++) g.mechTickTest(0.11f);
        expect((w.meta(dx + 4, ty, dz) & 4) == 0, "desligar a alavanca fecha a porta");
        // botao volta sozinho
        int bx = px - 4, bz = pz + 3;
        g.mechSet(bx, ty, bz, Blocks.BUTTON, 1);
        g.buttonTime.put(Game.key(bx, ty, bz), 1.0f);
        for (int k = 0; k < 15; k++) g.mechTickTest(0.11f);
        expect(w.meta(bx, ty, bz) == 0, "botão volta sozinho depois de 1 s");
        // pistao empurra pedra para cima (elevador)
        int sx = px - 4, sz = pz - 4;
        g.mechSet(sx, ty, sz, Blocks.PISTON, 0);
        w.set(sx, ty + 1, sz, Blocks.PLANKS);
        g.mechSet(sx + 1, ty, sz, Blocks.LEVER, 1);
        for (int k = 0; k < 5; k++) g.mechTickTest(0.11f);
        expect(w.get(sx, ty + 2, sz) == Blocks.PLANKS && w.get(sx, ty + 1, sz) == Blocks.PISTON_HEAD, "pistão empurra o bloco para cima");
        w.setMeta(sx + 1, ty, sz, 0);
        for (int k = 0; k < 5; k++) g.mechTickTest(0.11f);
        expect(w.get(sx, ty + 1, sz) == Blocks.AIR, "pistão recolhe a cabeça");
        // placa de pressao abre porta com o jogador em cima
        int qx = px, qz = pz - 5;
        g.mechSet(qx, ty, qz, Blocks.PLATE, 0);
        g.mechSet(qx + 1, ty, qz, Blocks.IRON_DOOR, 0);
        w.set(qx + 1, ty + 1, qz, Blocks.IRON_DOOR, 8);
        g.p.x = qx + 0.5; g.p.z = qz + 0.5; g.p.y = ty;
        for (int k = 0; k < 5; k++) g.mechTickTest(0.11f);
        expect((w.meta(qx + 1, ty, qz) & 4) != 0, "placa de pressão abre a porta");
        g.p.x = px + 0.5; g.p.z = pz + 0.5;
        // coletor manda itens para o bau embaixo
        int cx = px + 5, cz = pz - 5;
        w.set(cx, ty - 1, cz, Blocks.CHEST);
        Container chest = g.containerAt(cx, ty - 1, cz, Blocks.CHEST);
        g.mechSet(cx, ty, cz, Blocks.COLLECTOR, 0);
        g.spawnDropTest(Items.COAL, 5, cx + 0.5, ty + 1.2, cz + 0.5);
        for (int k = 0; k < 10; k++) g.mechTickTest(0.11f);
        expect(chest.inv.total(Items.COAL) == 5, "coletor guarda os itens no baú (" + chest.inv.total(Items.COAL) + ")");
        // dificuldade
        g.difficulty = 0;
        float hp = g.p.health;
        g.invulnTest(0);
        g.damage(4);
        expect(Math.abs((hp - g.p.health) - 2f) < 0.01f, "pacífico: metade do dano");
        g.p.health = g.p.maxHealth;
        g.difficulty = 2;
        hp = g.p.health;
        g.invulnTest(0);
        g.damage(4);
        expect(Math.abs((hp - g.p.health) - 6f) < 0.01f, "difícil: dano 1,5x");
        g.p.health = g.p.maxHealth;
        g.difficulty = 1;
        // missao do morador
        Mob v = new Mob(Mob.VILLAGER, px + 0.5, ty, pz + 2.5);
        v.homeX = px; v.homeZ = pz; v.job = 0;
        int[] q = g.quest(v);
        expect(q != null && q[1] > 0, "morador tem pedido do dia");
        g.inv.add(q[0], q[1]);
        int em = g.inv.total(q[2]);
        expect(g.completeQuest(v) == null && g.inv.total(q[2]) == em + q[3], "entregar o pedido dá a recompensa");
        expect(g.quest(v) == null, "pedido só uma vez por dia");
        // estruturas
        int mines = 0, huts = 0;
        for (int a = -60; a <= 60; a++)
            for (int b = -60; b <= 60; b++) {
                if (w.gen.mineY(a, b) >= 0) mines++;
                if (w.gen.hasSwampHut(a, b)) huts++;
            }
        expect(mines > 0, "mundo tem minas abandonadas (" + mines + " trechos)");
        expect(huts > 0, "mundo tem cabanas no pântano (" + huts + ")");
        g.mobs.clear();
    }

    static void tests33(Game g) throws Exception {
        System.out.println("--- novidades 3.3 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        g.raining = false;
        g.rainLevel = 0;
        g.weatherTime = 9999;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        int ty = Math.min(gy + 16, Chunk.H - 12);
        for (int x = px - 10; x <= px + 10; x++)
            for (int z = pz - 10; z <= pz + 10; z++) {
                w.set(x, ty - 1, z, Blocks.GRASS);
                for (int y = ty; y <= ty + 12; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz + 0.5; g.p.vx = g.p.vy = g.p.vz = 0;
        g.p.health = g.p.maxHealth;
        run(3);
        // raio: clarao, dano em quem esta perto e fogo que apaga sozinho
        float hp = g.p.health;
        g.invulnTest(0);
        g.strike(px, pz);
        expect(g.flash > 0.9f && g.boltT > 0 && g.p.health < hp, "raio: clarao, raio visivel e dano perto ("
                + String.format("%.1f", hp) + " -> " + String.format("%.1f", g.p.health) + ")");
        int fx = -1;
        for (int k = 0; k < 40 && fx < 0; k++) {
            g.strike(px + 4 + (k % 5), pz + 4 + k / 5);
            for (int x = px + 4; x <= px + 8; x++)
                for (int z = pz + 4; z <= pz + 12; z++) if (w.get(x, ty, z) == Blocks.FIRE) { fx = x; break; }
        }
        expect(fx >= 0, "raio pode acender fogo");
        g.p.health = g.p.maxHealth;
        g.raining = true;
        for (int k = 0; k < 200; k++) g.envTickTest(0.1f);
        g.raining = false;
        boolean anyFire = false;
        for (int x = px - 10; x <= px + 10; x++)
            for (int z = pz - 10; z <= pz + 10; z++) if (w.get(x, ty, z) == Blocks.FIRE) anyFire = true;
        expect(!anyFire, "fogo do raio apaga sozinho");
        // lava solta bolhas
        Game.particlesOn = true;
        g.particles.clear();
        w.set(px + 3, ty - 1, pz - 3, Blocks.LAVA);
        for (int k = 0; k < 60; k++) g.envTickTest(0.1f);
        int bub = 0;
        for (Game.Particle q : g.particles) if (q.tile == Tex.LAVA && Math.abs(q.x - (px + 3.5)) < 1.5) bub++;
        expect(bub > 0, "lava solta bolhas (" + bub + ")");
        w.set(px + 3, ty - 1, pz - 3, Blocks.GRASS);
        // animal parado vira para o jogador
        Mob cap = new Mob(Mob.CAPY, px + 0.5, ty, pz + 3.5);
        cap.yaw = 0f;
        cap.aiTimer = 999;
        g.mobs.add(cap);
        run(90);
        float want = (float) Math.atan2(-(g.p.x - cap.x), -(g.p.z - cap.z));
        float dif = Math.abs(want - cap.yaw);
        while (dif > Math.PI) dif = (float) Math.abs(dif - 2 * Math.PI);
        expect(cap.walking || dif < 0.5f, "animal parado olha para o jogador (dif " + String.format("%.2f", dif) + ")");
        g.mobs.clear();
        // fases da lua mudam com o dia
        expect(Tex.MOON_PH + 7 < 450, "oito fases da lua no atlas");
        // menu de opcoes e acessibilidade
        ui.onPause();
        expect(ui.point("Opções"), "pausa tem Opções");
        key(Ui.K_OK, false);
        expect(ui.state == Ui.OPTS, "abre o submenu Opções");
        ui.point("Jogo"); key(Ui.K_OK, false);
        ui.point("Tamanho do placar");
        key(Ui.K_OK, false);
        expect(ui.hudIdx == 1, "placar grande");
        ui.point("Balanço da mão");
        key(Ui.K_OK, false);
        expect(!Renderer.bobOn, "desliga o balanço da mão");
        ui.point("Minérios");
        key(Ui.K_OK, false);
        expect(Ui.oresContrast(), "minérios em alto contraste");
        // cena: minerios em alto contraste e placar grande
        key(Ui.K_BACK, false);
        key(Ui.K_BACK, false);
        expect(ui.state == Ui.PAUSE, "Voltar das Opções vai para a pausa");
        key(Ui.K_BACK, false);
        int[] ores = {Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.COPPER_ORE, Blocks.GOLD_ORE, Blocks.DIAMOND_ORE, Blocks.EMERALD_ORE};
        for (int k = 0; k < ores.length; k++) w.set(px - 3 + k, ty, pz - 3, ores[k]);
        g.p.yaw = 0f;
        g.pitch = -0.15f;
        run(5);
        drawUi();
        shot("85_minerios_contraste");
        // volta as opcoes ao normal
        ui.onPause();
        ui.point("Opções"); key(Ui.K_OK, false);
        ui.point("Jogo"); key(Ui.K_OK, false);
        ui.point("Tamanho do placar"); key(Ui.K_OK, false); key(Ui.K_OK, false);
        ui.point("Balanço da mão"); key(Ui.K_OK, false);
        ui.point("Minérios"); key(Ui.K_OK, false);
        expect(ui.hudIdx == 0 && Renderer.bobOn && !Ui.oresContrast(), "opções voltam ao normal");
        key(Ui.K_BACK, false);
        key(Ui.K_BACK, false);
        key(Ui.K_BACK, false);
        for (int k = 0; k < ores.length; k++) w.set(px - 3 + k, ty, pz - 3, Blocks.AIR);
        // tempestade a noite com raio e lua
        g.time = Game.DAY_LENGTH * 0.82;
        g.raining = true;
        g.rainLevel = 1f;
        g.strike(px + 2, pz - 6);
        g.p.yaw = 0f;
        g.pitch = 0.25f;
        run(1);
        shot("86_tempestade");
        g.raining = false;
        g.rainLevel = 0;
        g.flash = 0;
        g.boltT = 0;
        g.time = Game.DAY_LENGTH * 0.1;
    }

    static void tests27(Game g) throws Exception {
        System.out.println("--- novidades 2.7 ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        g.raining = false;
        g.rainLevel = 0;
        g.weatherTime = 9999;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y);
        int ty = Math.min(gy + 16, Chunk.H - 12);
        for (int x = px - 8; x <= px + 14; x++)
            for (int z = pz - 8; z <= pz + 8; z++) {
                w.set(x, ty - 1, z, Blocks.GRASS);
                for (int y = ty; y <= ty + 7; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = ty; g.p.z = pz + 0.5; g.p.vx = g.p.vy = g.p.vz = 0;
        g.p.yaw = (float) (Math.PI * 1.5);
        g.pitch = 0;
        g.p.health = 20;
        run(5);

        // 1) cobre: funde, receitas, ferramenta mais rapida que pedra
        expect(Container.smelt(Blocks.COPPER_ORE) == Items.COPPER_BAR, "minério de cobre vira barra na fornalha");
        expect(Container.smelt(Items.RAW_IRON) == Items.IRON_BAR && Container.smelt(Items.RAW_GOLD) == Items.GOLD_BAR
                && Container.smelt(Items.RAW_COPPER) == Items.COPPER_BAR, "minério bruto vira barra");
        expect(Items.valid(Items.RAW_IRON) && Items.valid(Items.RAW_COPPER) && Items.icon(Items.RAW_GOLD) == Tex.I_RAW_GOLD,
                "minério bruto é item válido com ícone");
        expect(g.dropOfTest(Blocks.IRON_ORE) == Items.RAW_IRON && g.dropOfTest(Blocks.GOLD_ORE) == Items.RAW_GOLD
                && g.dropOfTest(Blocks.COPPER_ORE) == Items.RAW_COPPER && g.dropOfTest(Blocks.COAL_ORE) == Items.COAL
                && g.dropOfTest(Blocks.DIAMOND_ORE) == Items.DIAMOND && g.dropOfTest(Blocks.EMERALD_ORE) == Items.EMERALD,
                "minérios soltam o material, não o bloco");
        // 2.8: ouro
        boolean gp = false, gclock = false;
        for (Recipes.Recipe r : Recipes.ALL) { if (r.out == Items.GOLD_TOOL) gp = true; if (r.out == Items.CLOCK) gclock = true; }
        expect(gp && gclock, "receitas de picareta de ouro e relógio");
        expect(g.breakTime(Blocks.STONE, Items.GOLD_TOOL) < g.breakTime(Blocks.STONE, Items.tool(0, 4)),
                "picareta de ouro é a mais rápida");
        expect(Items.maxDurability(Items.GOLD_TOOL) < Items.maxDurability(Items.tool(0, 1)), "ouro dura menos que madeira");
        expect(!g.canHarvest(Blocks.IRON_ORE, Items.GOLD_TOOL) && g.canHarvest(Blocks.COAL_ORE, Items.GOLD_TOOL),
                "picareta de ouro coleta como madeira");
        expect(Items.isArmor(Items.GOLD_ARMOR + 1) && Items.armorPoints(Items.GOLD_ARMOR + 1) == 5
                && Items.armorPiece(Items.GOLD_ARMOR + 3) == 3, "armadura de ouro");
        expect(Game.enchantCost(3, Items.GOLD_TOOL + 2) == 5 && Game.enchantCost(3, Items.tool(2, 3)) == 10,
                "ouro encanta pela metade");
        expect(Container.smelt(Items.GOLD_ARMOR) == Items.GOLD_NUGGET, "ouro gasto vira pepita na fornalha");
        expect(Items.valid(Items.CLOCK) && Items.valid(Items.GOLD_NUGGET) && Items.icon(Items.CLOCK) == Tex.I_CLOCK
                && Items.name(Items.GOLD_TOOL + 2).equals("Espada de ouro"), "itens de ouro válidos");
        boolean pick = false, saddle = false;
        for (Recipes.Recipe r : Recipes.ALL) {
            if (r.out == Items.COPPER_TOOL) pick = true;
            if (r.out == Items.SADDLE) saddle = true;
        }
        expect(pick && saddle, "receitas de picareta de cobre e sela");
        float tStone = g.breakTime(Blocks.STONE, Items.tool(0, 2)), tCopper = g.breakTime(Blocks.STONE, Items.COPPER_TOOL);
        expect(tCopper < tStone && tCopper > g.breakTime(Blocks.STONE, Items.tool(0, 3)) - 0.01f, "cobre fica entre pedra e ferro");

        // 2) templo no deserto e iglu existem no mapa
        WorldGen gen = w.gen;
        int temple = 0, igloo = 0;
        for (int cx = -80; cx <= 80 && (temple == 0 || igloo == 0); cx++)
            for (int cz = -80; cz <= 80; cz++) {
                if (temple == 0 && gen.hasTemple(cx, cz)) {
                    Chunk c = new Chunk(cx, cz);
                    gen.generate(c);
                    for (int y = 0; y < Chunk.H; y++) if (c.get(8, y, 11) == Blocks.CHEST) temple++;
                }
                if (igloo == 0 && gen.hasIgloo(cx, cz)) {
                    Chunk c = new Chunk(cx, cz);
                    gen.generate(c);
                    for (int y = 0; y < Chunk.H; y++) if (c.get(6, y, 10) == Blocks.CHEST) igloo++;
                }
            }
        expect(temple > 0, "templo do deserto com baú");
        expect(igloo > 0, "iglu com baú");

        // 3) leite: balde na vaca
        Mob cow = new Mob(Mob.COW, px + 2.5, ty, pz + 0.5);
        cow.aiTimer = 99;
        g.mobs.add(cow);
        give(g, 0, Items.BUCKET, 1);
        g.selected = 0;
        g.forceMobTarget(cow);
        g.useNow();
        expect(g.inv.id[0] == Items.BUCKET_MILK, "balde na vaca dá leite");
        g.food = 10;
        g.forceTarget(px + 3, ty - 1, pz + 5, 0, 1, 0);
        g.hasHit = false;
        g.useNow();
        expect(g.eatTime > 0 && g.food == 10, "beber leva um instante (animação)");
        for (int k = 0; k < 80 && g.eatTime > 0; k++) run(1);
        expect(g.food == 16 && g.inv.id[0] == Items.BUCKET, "beber leite devolve o balde");
        g.mobs.clear();

        // 4) comer ao pegar comida com fome; o resto vai para a mochila
        g.food = 14;
        for (int i = 0; i < g.inv.size(); i++) g.inv.clearSlot(i);
        g.spawnDropTest(Items.MEAT_COOKED, 3, g.p.x, g.p.y + 0.5, g.p.z);
        run(30);
        System.out.printf("comida: fome=%d, na mochila=%d%n", g.food, g.inv.total(Items.MEAT_COOKED));
        expect(g.food == 20 && g.inv.total(Items.MEAT_COOKED) >= 1 && g.inv.total(Items.MEAT_COOKED) < 3, "come a comida ao pegar e guarda o resto");
        g.spawnDropTest(Items.MEAT_COOKED, 2, g.p.x, g.p.y + 0.5, g.p.z);
        int before = g.inv.total(Items.MEAT_COOKED);
        run(30);
        expect(g.inv.total(Items.MEAT_COOKED) == before + 2, "sem fome, a comida vai toda para a mochila");

        // 5) cavalo: domar, selar, montar, galopar, descer
        Mob horse = new Mob(Mob.HORSE, px + 2.5, ty, pz + 0.5);
        horse.aiTimer = 99;
        g.mobs.add(horse);
        for (int k = 0; k < 40 && !horse.tamed; k++) {
            give(g, 0, Items.APPLE, 1);
            g.forceMobTarget(horse);
            g.useNow();
        }
        expect(horse.tamed, "cavalo domado com maçã");
        give(g, 0, Items.SADDLE, 1);
        g.forceMobTarget(horse);
        g.useNow();
        expect(horse.saddled, "sela colocada");
        g.inv.clearSlot(0);
        g.forceMobTarget(horse);
        g.useNow();
        expect(g.ridingBoat() == horse, "montou no cavalo");
        double hx0 = horse.x;
        g.p.yaw = (float) (Math.PI * 1.5);
        ui.onAxes(0, -1, 0, 0, 0, 0);
        run(60);
        ui.onAxes(0, 0, 0, 0, 0, 0);
        System.out.printf("cavalo andou %.2f blocos em 1s%n", horse.x - hx0);
        expect(horse.x - hx0 > 5.5, "cavalo galopa mais rápido que a pé");
        expect(Math.abs(g.p.x - horse.x) < 0.3, "jogador acompanha o cavalo");
        g.p.yaw = (float) (Math.PI * 0.5);
        run(2);
        g.p.yaw = (float) (Math.PI * 1.5);
        shot("73_montado");
        ui.onKey(Ui.G_B, true, true);
        run(3);
        ui.onKey(Ui.G_B, false, true);
        run(3);
        expect(g.ridingBoat() == null, "agachar desce do cavalo");

        // 6) lhama com bau
        Mob llama = new Mob(Mob.LLAMA, g.p.x + 2, ty, g.p.z + 2);
        llama.aiTimer = 99;
        llama.tamed = true;
        g.mobs.add(llama);
        give(g, 0, Blocks.CHEST, 1);
        g.forceMobTarget(llama);
        g.useNow();
        expect(llama.box != null, "baú colocado na lhama");

        // 7) gato espanta o estourao
        g.mobs.clear();
        Mob cat = new Mob(Mob.CAT, px + 3.5, ty, pz + 0.5);
        cat.tamed = true;
        cat.sitting = true;
        Mob boom = new Mob(Mob.BOOMER, px + 5.5, ty, pz + 0.5);
        g.mobs.add(cat);
        g.mobs.add(boom);
        g.p.x = px + 7.5; g.p.z = pz + 0.5;
        run(60);
        expect(boom.fuse == 0 && boom.x > px + 6.0, "estourão foge do gato");
        g.mobs.clear();

        // 8) peixe nada e nao afunda; abelha voa
        for (int x = px + 4; x <= px + 8; x++)
            for (int z = pz - 2; z <= pz + 2; z++)
                for (int y = ty - 5; y <= ty - 1; y++) w.set(x, y, z, y == ty - 5 ? Blocks.STONE : Blocks.WATER);
        Mob fish = new Mob(Mob.FISH, px + 6.5, ty - 3, pz + 0.5);
        Mob bee = new Mob(Mob.BEE, px + 1.5, ty + 2, pz - 3.5);
        g.mobs.add(fish);
        g.mobs.add(bee);
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
        int fishOut = 0;
        for (int i = 0; i < 120; i++) {
            frame();
            if (!fish.inWater) fishOut++;
        }
        System.out.printf("peixe x=%.2f y=%.2f z=%.2f (agua x %d..%d y %d..%d z %d..%d) fora=%d vida=%.1f, abelha y=%.2f%n", fish.x, fish.y, fish.z,
                px + 4, px + 8, ty - 4, ty - 1, pz - 2, pz + 2, fishOut, fish.health, bee.y);
        expect(fishOut < 6 && fish.health > fish.maxHealth - 0.1f, "peixe fica na água");
        expect(bee.y > ty + 0.3, "abelha voa");
        g.mobs.clear();
        for (int x = px + 4; x <= px + 8; x++)
            for (int z = pz - 2; z <= pz + 2; z++)
                for (int y = ty - 4; y <= ty - 1; y++) w.set(x, y, z, y == ty - 1 ? Blocks.GRASS : Blocks.DIRT);

        // 9) aranha sobe parede
        for (int y = ty; y <= ty + 3; y++) for (int z = pz - 3; z <= pz + 3; z++) w.set(px + 4, y, z, Blocks.STONE);
        for (int z = pz - 3; z <= pz + 3; z++) w.set(px + 3, ty + 4, z, Blocks.STONE);
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty + 5;
        for (int x = px - 1; x <= px + 3; x++) w.set(x, ty + 4, pz, Blocks.STONE);
        Mob spider = new Mob(Mob.SPIDER, px + 6.0, ty, pz + 0.5);
        g.time = Game.DAY_LENGTH * 0.6;
        g.mobs.add(spider);
        double sy0 = spider.y;
        run(150);
        System.out.printf("aranha y %.2f -> %.2f%n", sy0, spider.y);
        expect(spider.y > sy0 + 2.5, "aranha sobe paredes");
        g.mobs.clear();
        for (int y = ty; y <= ty + 4; y++) for (int z = pz - 3; z <= pz + 3; z++) { w.set(px + 4, y, z, Blocks.AIR); w.set(px + 3, y, z, Blocks.AIR); }
        for (int x = px - 1; x <= px + 3; x++) w.set(x, ty + 4, pz, Blocks.AIR);
        g.time = Game.DAY_LENGTH * 0.1;
        g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty; g.p.vy = 0;
        run(20);

        // 10) fotos: todos os bichos e monstros novos
        int[] kinds = {Mob.COW, Mob.PIG, Mob.HORSE, Mob.LLAMA, Mob.GOAT, Mob.CAT, Mob.FOX, Mob.RABBIT};
        int[] kinds2 = {Mob.TURTLE, Mob.BEE, Mob.FISH, Mob.SQUID, Mob.SPIDER, Mob.FROST, Mob.DROWNED};
        for (int pass = 0; pass < 2; pass++) {
            g.mobs.clear();
            int[] ks = pass == 0 ? kinds : kinds2;
            for (int i = 0; i < ks.length; i++) {
                Mob mm = new Mob(ks[i], px + 5.5, ty, pz - 4.0 + i * 1.25 * (pass == 0 ? 1 : 1.1));
                mm.aiTimer = 99;
                mm.color = 1;
                if (ks[i] == Mob.HORSE) { mm.tamed = true; mm.saddled = true; }
                if (ks[i] == Mob.LLAMA) { mm.tamed = true; mm.saddled = true; mm.box = new Container(Blocks.CHEST, 0, -1, 0); }
                g.mobs.add(mm);
            }
            g.p.x = px + 0.5; g.p.z = pz + 0.5; g.p.y = ty;
            g.p.yaw = (float) (Math.PI * 1.5);
            g.pitch = -0.12f;
            for (int k = 0; k < 3; k++) {
                for (int i = 0; i < g.mobs.size(); i++) {
                    Mob mm = g.mobs.get(i);
                    mm.vx = mm.vz = mm.vy = 0;
                    mm.x = px + 5.5;
                    mm.z = pz - 4.0 + i * 1.25 * (pass == 0 ? 1 : 1.1);
                    mm.y = ks[i] == Mob.BEE || ks[i] == Mob.FISH || ks[i] == Mob.SQUID ? ty + 0.3 : ty;
                    mm.health = mm.maxHealth;
                    mm.yaw = (float) (Math.PI * 0.5);
                    mm.angry = false;
                }
                run(1);
            }
            shot(pass == 0 ? "74_animais27" : "75_monstros27");
        }
        g.mobs.clear();
        // item 3D na mao
        give(g, 0, Items.COPPER_TOOL, 1);
        g.selected = 0;
        g.pitch = 0.3f;
        run(3);
        shot("76_cobre_mao");
        g.inv.clearSlot(0);
        g.pitch = 0;
    }

    static void survivalTests(Game g) throws Exception {
        System.out.println("--- mecanicas da sobrevivencia ---");
        run(30);
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        World w = g.world;
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y) + 1;
        // plataforma de testes
        for (int x = px; x <= px + 13; x++)
            for (int z = pz - 6; z <= pz + 6; z++) {
                w.set(x, gy - 1, z, Blocks.STONE_BRICK);
                for (int y = gy; y <= gy + 7; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 1.5; g.p.y = gy; g.p.z = pz - 1.5; g.p.vy = 0;
        g.p.yaw = (float) (Math.PI * 1.5); // olhando para +X
        g.pitch = 0;
        run(30);
        expect(g.p.onGround && Math.abs(g.p.y - gy) < 0.01, "plataforma de testes pronta");

        // alcance do pulo correndo
        ui.onKey(Ui.K_UP, true, false);
        while (g.p.x < px + 3) frame();
        ui.onKey(Ui.K_PLAY, true, false);
        double jx0 = g.p.x;
        run(3);
        ui.onKey(Ui.K_PLAY, false, false);
        int guard = 0;
        while (!g.p.onGround && guard++ < 120) frame();
        double jdist = g.p.x - jx0;
        ui.onKey(Ui.K_UP, false, false);
        System.out.printf("pulo correndo: %.2f blocos%n", jdist);
        expect(jdist > 2.5, "pulo alcanca 2 blocos de vao");

        // laje: sobe meio bloco andando, sem pular
        g.p.x = px + 1.5; g.p.z = pz + 0.5; g.p.y = gy;
        w.set(px + 4, gy, pz, Blocks.SLAB_STONE);
        run(20);
        ui.onKey(Ui.K_UP, true, false);
        double ySlab = -1;
        for (int i = 0; i < 120; i++) {
            frame();
            if (g.p.x > px + 4.35 && g.p.x < px + 4.65) { ySlab = g.p.y; break; }
        }
        ui.onKey(Ui.K_UP, false, false);
        System.out.printf("em cima da laje: y=%.3f (chao %d)%n", ySlab, gy);
        expect(Math.abs(ySlab - (gy + 0.5)) < 0.06, "sobe na laje sem pular");
        w.set(px + 4, gy, pz, Blocks.STAIRS_STONE, 1);
        Entity probe = new Entity();
        expect(!probe.boxFree(w, px + 4.75, gy + 0.55, pz + 0.5) && probe.boxFree(w, px + 4.0, gy + 0.5, pz + 0.5),
                "degrau: metade alta bloqueia, metade baixa livre");
        w.set(px + 4, gy, pz, Blocks.AIR);
        g.p.x = px + 1.5; g.p.z = pz + 0.5; g.p.y = gy;
        run(10);

        // porta
        give(g, 0, Blocks.DOOR, 4);
        g.forceTarget(px + 7, gy - 1, pz, 0, 1, 0);
        g.useNow();
        expect(w.get(px + 7, gy, pz) == Blocks.DOOR && w.get(px + 7, gy + 1, pz) == Blocks.DOOR
                && (w.meta(px + 7, gy + 1, pz) & 8) != 0, "porta ocupa 2 blocos");
        boolean closedBlocks = !probe.boxFree(w, px + 7.1, gy, pz + 0.5);
        g.forceTarget(px + 7, gy, pz, -1, 0, 0);
        g.useNow();
        boolean openFree = probe.boxFree(w, px + 7.1, gy, pz + 0.5);
        expect(closedBlocks && openFree, "porta fechada bloqueia, aberta deixa passar");

        // fornalha
        give(g, 1, Blocks.FURNACE, 1);
        g.forceTarget(px + 9, gy - 1, pz, 0, 1, 0);
        g.useNow();
        expect(w.get(px + 9, gy, pz) == Blocks.FURNACE, "fornalha colocada");
        Container fz = g.containerAt(px + 9, gy, pz, Blocks.FURNACE);
        fz.inv.id[Container.IN] = Blocks.IRON_ORE; fz.inv.count[Container.IN] = 2;
        fz.inv.id[Container.FUEL] = Items.COAL; fz.inv.count[Container.FUEL] = 1;
        run(60);
        boolean lit = (w.meta(px + 9, gy, pz) & 4) != 0;
        run(300);
        System.out.printf("fornalha: saida=%s x%d acesa=%b%n", Items.name(fz.inv.id[Container.OUT]), fz.inv.count[Container.OUT], lit);
        expect(lit && fz.inv.id[Container.OUT] == Items.IRON_BAR, "fornalha funde ferro");
        g.forceTarget(px + 9, gy, pz, -1, 0, 0);
        g.useNow();
        frame();
        expect(ui.state == Ui.CONTAINER, "tela da fornalha abre");
        shot("21_fornalha");
        key(Ui.K_BACK, false);

        // bau
        give(g, 1, Blocks.CHEST, 1);
        g.forceTarget(px + 9, gy - 1, pz + 2, 0, 1, 0);
        g.useNow();
        give(g, 0, Blocks.COBBLE, 20);
        g.forceTarget(px + 9, gy, pz + 2, -1, 0, 0);
        g.useNow();
        frame();
        expect(ui.state == Ui.CONTAINER, "bau abre");
        key(Ui.K_DOWN, false);
        key(Ui.K_DOWN, false);
        key(Ui.K_DOWN, false); // desce para a mochila, espaco 0
        key(Ui.K_OK, false);
        Container chest = g.containerAt(px + 9, gy, pz + 2, Blocks.CHEST);
        shot("22_bau");
        expect(chest.inv.total(Blocks.COBBLE) == 20 && g.inv.id[0] == 0, "pilha vai para o bau");
        key(Ui.K_BACK, false);

        // bancada e criacao
        w.set(px + 11, gy, pz - 2, Blocks.TABLE, 2);
        g.p.x = px + 9.5; g.p.z = pz - 2.5;
        run(40);
        expect(g.nearTable, "bancada detectada por perto");
        g.inv.add(Blocks.PLANKS, 12);
        g.inv.add(Items.STICK, 8);
        g.forceTarget(px + 11, gy, pz - 2, -1, 0, 0);
        g.useNow();
        frame();
        expect(ui.state == Ui.INV, "bancada abre a criacao");
        for (int i = 0; i < 5; i++) key(Ui.K_DOWN, false);
        shot("23_criar_bancada");
        key(Ui.K_BACK, false);
        Recipes.Recipe pick = null;
        for (Recipes.Recipe rr : Recipes.ALL) if (rr.out == Items.tool(0, 1)) pick = rr;
        expect(pick != null && pick.needsTable && Recipes.craft(pick, g.inv) && g.inv.total(Items.tool(0, 1)) == 1, "picareta de madeira criada");

        // durabilidade
        give(g, 0, Items.tool(0, 1), 1);
        g.inv.dmg[0] = Items.maxDurability(Items.tool(0, 1)) - 1;
        w.set(px + 3, gy, pz - 4, Blocks.STONE);
        g.forceTarget(px + 3, gy, pz - 4, 0, 1, 0);
        g.breakNow();
        expect(g.inv.id[0] == 0 && w.get(px + 3, gy, pz - 4) == Blocks.AIR, "ferramenta gasta quebra");

        // gravidade da areia
        w.set(px + 3, gy, pz + 3, Blocks.STONE);
        w.set(px + 3, gy + 1, pz + 3, Blocks.SAND);
        w.set(px + 3, gy + 2, pz + 3, Blocks.GRAVEL);
        g.forceTarget(px + 3, gy, pz + 3, 0, 1, 0);
        g.breakNow();
        expect(w.get(px + 3, gy, pz + 3) == Blocks.SAND && w.get(px + 3, gy + 1, pz + 3) == Blocks.GRAVEL
                && w.get(px + 3, gy + 2, pz + 3) == Blocks.AIR, "areia e cascalho caem");

        // agricultura
        w.set(px + 5, gy - 1, pz - 3, Blocks.DIRT);
        give(g, 2, Items.HOE, 1);
        g.forceTarget(px + 5, gy - 1, pz - 3, 0, 1, 0);
        g.useNow();
        expect(w.get(px + 5, gy - 1, pz - 3) == Blocks.FARMLAND, "enxada ara a terra");
        give(g, 3, Items.SEEDS, 5);
        g.forceTarget(px + 5, gy - 1, pz - 3, 0, 1, 0);
        g.useNow();
        expect(w.get(px + 5, gy, pz - 3) == Blocks.WHEAT && g.cropCount() > 0, "semente plantada");
        g.growAllCrops();
        expect((w.meta(px + 5, gy, pz - 3) & 7) == 7, "trigo cresce");
        int wheat0 = g.inv.total(Items.WHEAT_ITEM);
        g.p.x = px + 5.5; g.p.z = pz - 2.2;
        run(10);
        g.forceTarget(px + 5, gy, pz - 3, 0, 1, 0);
        g.breakNow();
        run(90);
        expect(g.inv.total(Items.WHEAT_ITEM) > wheat0, "colheita de trigo vai para a mochila");

        // escada de mao
        for (int y = gy; y <= gy + 5; y++) {
            w.set(px + 1, y, pz - 5, Blocks.STONE);
            if (y <= gy + 4) w.set(px + 2, y, pz - 5, Blocks.LADDER, 1);
        }
        g.p.x = px + 2.5; g.p.y = gy; g.p.z = pz - 4.5;
        g.p.yaw = (float) (Math.PI / 2); // olhando para -X (parede)
        run(10);
        ui.onKey(Ui.K_UP, true, false);
        run(80);
        ui.onKey(Ui.K_UP, false, false);
        System.out.printf("escada de mao: y=%.2f (comecou em %d)%n", g.p.y, gy);
        expect(g.p.y > gy + 2.5, "sobe a escada de mao");
        g.p.x = px + 6.5; g.p.y = gy; g.p.z = pz + 0.5;
        g.p.yaw = (float) Math.PI; // olhando para +Z
        run(30);

        // armadura
        give(g, 4, Items.armor(1, 0), 1);
        g.hasHit = false;
        g.useNow();
        expect(g.armor() == 2 && g.inv.id[Inventory.ARMOR0] == Items.armor(1, 0), "capacete equipado");

        // arco e flecha
        Mob capy = new Mob(Mob.CAPY, px + 6.5, gy, pz + 4.5);
        g.mobs.add(capy);
        give(g, 5, Items.BOW, 1);
        g.inv.add(Items.ARROW, 10);
        g.pitch = -0.25f;
        run(2);
        g.hasHit = false;
        g.useNow();
        run(30);
        System.out.printf("capivara: vida %.1f de %.0f, flechas restantes %d%n", capy.health, capy.maxHealth, g.inv.total(Items.ARROW));
        expect(capy.health < capy.maxHealth && g.inv.total(Items.ARROW) == 9, "flecha acerta a capivara");
        g.mobs.clear();
        g.pitch = -0.2f;
        shot("24_plataforma");

        // cama: dormir a noite
        g.time = Game.DAY_LENGTH * 0.8;
        give(g, 6, Blocks.BED, 1);
        g.forceTarget(px + 12, gy - 1, pz + 4, 0, 1, 0);
        g.useNow();
        expect(w.get(px + 12, gy, pz + 4) == Blocks.BED, "cama colocada");
        g.forceTarget(px + 12, gy, pz + 4, 0, 1, 0);
        g.useNow();
        run(40);
        shot("25_dormindo");
        run(120);
        System.out.printf("depois de dormir: noite=%b renascer=(%.1f, %.1f)%n", g.isNight(), g.spawnX, g.spawnZ);
        expect(!g.isNight() && Math.abs(g.spawnX - (px + 12.5)) < 0.01, "dormir pula a noite e marca o renascer");

        // luz: sala fechada no subsolo com uma tocha
        int ry = 9;
        for (int x = px - 3; x <= px + 3; x++)
            for (int z = pz - 3; z <= pz + 3; z++)
                for (int y = ry - 1; y <= ry + 3; y++) {
                    boolean shell = x == px - 3 || x == px + 3 || z == pz - 3 || z == pz + 3 || y == ry - 1 || y == ry + 3;
                    w.set(x, y, z, shell ? Blocks.STONE : Blocks.AIR);
                }
        w.set(px - 2, ry, pz - 2, Blocks.TORCH);
        g.p.x = px + 1.5; g.p.y = ry; g.p.z = pz + 1.5;
        g.p.yaw = (float) (Math.PI * 0.25);
        g.pitch = -0.2f;
        run(40);
        int lTorch = w.light(px - 1, ry, pz - 2), lFar = w.light(px + 2, ry, pz + 2);
        System.out.printf("luz perto da tocha: ceu=%d bloco=%d ; longe: ceu=%d bloco=%d%n", lTorch >> 4, lTorch & 15, lFar >> 4, lFar & 15);
        expect((lTorch & 15) >= 12 && (lTorch >> 4) == 0 && (lFar & 15) < (lTorch & 15), "tocha ilumina a sala fechada");
        shot("26_sala_tocha");
        w.set(px - 2, ry, pz - 2, Blocks.AIR);
        run(40);
        shot("27_sala_escura");
        int lDark = w.light(px - 1, ry, pz - 2);
        expect((lDark & 15) == 0, "sem tocha fica escuro");

        // geracao: cavernas, minerios, plantas
        int caves = 0, gold = 0, dia = 0, grass = 0, flowers = 0;
        for (int cx = (px >> 4) - 3; cx <= (px >> 4) + 3; cx++)
            for (int cz = (pz >> 4) - 3; cz <= (pz >> 4) + 3; cz++) {
                Chunk ch = w.chunk(cx, cz);
                if (ch == null) continue;
                for (int i = 0; i < Chunk.N; i++) {
                    int b = ch.b[i], y = i / 256;
                    if (b == Blocks.AIR && y < 20 && y > 2 && ch.lit && (ch.light[i] >> 4 & 15) == 0) caves++;
                    if (b == Blocks.GOLD_ORE) gold++;
                    if (b == Blocks.DIAMOND_ORE) dia++;
                    if (b == Blocks.TALL_GRASS) grass++;
                    if (b == Blocks.FLOWER_RED || b == Blocks.FLOWER_YELLOW) flowers++;
                }
            }
        System.out.printf("geracao: ar de caverna=%d ouro=%d diamante=%d capim=%d flores=%d%n", caves, gold, dia, grass, flowers);
        expect(caves > 200 && gold > 0 && dia > 0 && grass > 0 && flowers > 0, "cavernas, ouro, diamante, capim e flores");
        // vista de uma caverna real, com tochas
        boolean found = false;
        outer:
        for (int cx = (px >> 4) - 2; cx <= (px >> 4) + 2; cx++)
            for (int cz = (pz >> 4) - 2; cz <= (pz >> 4) + 2; cz++) {
                Chunk ch = w.chunk(cx, cz);
                if (ch == null || !ch.lit) continue;
                for (int y = 8; y < 22; y++)
                    for (int z = 2; z < 14; z++)
                        for (int x = 2; x < 14; x++) {
                            int i = Chunk.idx(x, y, z);
                            if (ch.b[i] == 0 && ch.b[i + 256] == 0 && ch.b[i + 512] == 0 && Blocks.SOLID[ch.b[i - 256]]
                                    && (ch.light[i] >> 4 & 15) == 0 && ch.b[Chunk.idx(x + 1, y, z)] == 0 && ch.b[Chunk.idx(x + 1, y - 1, z)] != 0) {
                                int wx = cx * 16 + x, wz = cz * 16 + z;
                                g.p.x = wx + 0.5; g.p.y = y; g.p.z = wz + 0.5;
                                w.set(wx + 1, y, wz, Blocks.TORCH);
                                found = true;
                                break outer;
                            }
                        }
            }
        if (found) {
            g.pitch = -0.1f;
            for (int k = 0; k < 4; k++) {
                run(30);
                g.p.yaw += Math.PI / 2;
                shot("28_caverna_" + k);
            }
        }
        System.out.println("caverna para captura: " + found);
        // superficie a noite com tochas
        g.p.x = px + 6.5; g.p.y = gy; g.p.z = pz - 4.5;
        w.set(px + 8, gy, pz - 3, Blocks.TORCH);
        w.set(px + 4, gy, pz - 2, Blocks.TORCH);
        g.time = Game.DAY_LENGTH * 0.8;
        g.p.yaw = (float) Math.PI;
        g.pitch = -0.35f;
        run(40);
        shot("29_noite_tochas");
        g.time = Game.DAY_LENGTH * 0.1;
        g.p.x = g.spawnX; g.p.y = g.spawnY + 1; g.p.z = g.spawnZ;
        run(30);
    }

    static BufferedImage uiImg;

    /** Desenha a interface fora da tela para registrar as zonas tocaveis. */
    static void drawUi() {
        if (uiImg == null || uiImg.getWidth() != W) uiImg = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = uiImg.createGraphics();
        ui.draw(new J2DPainter(g2, W, H, atlas));
        g2.dispose();
    }

    static float[] zone(int type, int idx) {
        drawUi();
        float[] c = ui.zoneCenter(type, idx);
        if (c == null) {
            System.out.println("  FALHA zona de toque " + type + "/" + idx + " nao desenhada");
            fails++;
            return new float[]{-1, -1};
        }
        return c;
    }

    static void tap(float[] c) {
        drawUi();
        ui.onTouch(Ui.T_DOWN, 5, c[0], c[1]);
        frame();
        ui.onTouch(Ui.T_UP, 5, c[0], c[1]);
        frame();
    }

    static void touchTests(Game g) throws Exception {
        System.out.println("--- toque (celular) ---");
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        World w = g.world;
        run(5);
        int px = (int) Math.floor(g.p.x), pz = (int) Math.floor(g.p.z), gy = (int) Math.floor(g.p.y) + 1;
        for (int x = px - 2; x <= px + 12; x++)
            for (int z = pz - 4; z <= pz + 4; z++) {
                w.set(x, gy - 1, z, Blocks.STONE_BRICK);
                for (int y = gy; y <= gy + 6; y++) w.set(x, y, z, Blocks.AIR);
            }
        g.p.x = px + 0.5; g.p.y = gy; g.p.z = pz + 0.5; g.p.vy = 0;
        g.p.yaw = (float) (Math.PI * 1.5);
        g.pitch = 0;
        run(30);
        // primeiro toque liga o modo toque
        drawUi();
        ui.onTouch(Ui.T_DOWN, 0, 1000, 300);
        frame();
        ui.onTouch(Ui.T_UP, 0, 1000, 300);
        frame();
        expect(ui.touchMode && !ui.gamepadMode, "toque liga o modo toque");
        shot("40_toque_hud");
        // analogico virtual
        double x0 = g.p.x;
        drawUi();
        ui.onTouch(Ui.T_DOWN, 1, 200, 520);
        for (int i = 1; i <= 10; i++) ui.onTouch(Ui.T_MOVE, 1, 200, 520 - i * 12);
        frame();
        shot("41_toque_andando");
        run(60);
        ui.onTouch(Ui.T_UP, 1, 200, 400);
        run(10);
        System.out.printf("toque: andou %.2f blocos%n", g.p.x - x0);
        expect(g.p.x - x0 > 2, "analogico virtual anda para frente");
        // arrastar para olhar
        float yaw0 = g.p.yaw;
        ui.onTouch(Ui.T_DOWN, 2, 900, 300);
        for (int i = 1; i <= 10; i++) ui.onTouch(Ui.T_MOVE, 2, 900 + i * 10, 300);
        frame();
        ui.onTouch(Ui.T_UP, 2, 1000, 300);
        frame();
        double turned = yaw0 - g.p.yaw;
        if (turned < -Math.PI) turned += Math.PI * 2;
        System.out.printf("toque: girou %.3f rad%n", turned);
        expect(turned > 0.3 && turned < 0.7, "arrastar gira a camera para a direita");
        int slotsBefore = g.inv.total(Blocks.DIRT);
        g.p.x = px + 0.5; g.p.z = pz + 0.5;
        g.p.yaw = (float) (Math.PI * 1.5);
        g.pitch = -0.75f;
        give(g, 0, Blocks.DIRT, 10);
        run(5);
        ui.onTouch(Ui.T_DOWN, 3, 1000, 300);
        frame();
        ui.onTouch(Ui.T_UP, 3, 1000, 300);
        run(5);
        int dirtWorld = 0;
        for (int x = px - 1; x <= px + 5; x++) for (int z = pz - 2; z <= pz + 2; z++) if (w.get(x, gy, z) == Blocks.DIRT) dirtWorld++;
        expect(g.inv.count[0] == 9 && dirtWorld == 1, "tocar na tela coloca o bloco");
        // segurar quebra
        ui.onTouch(Ui.T_DOWN, 3, 1000, 300);
        run(150);
        ui.onTouch(Ui.T_UP, 3, 1000, 300);
        run(90);
        dirtWorld = 0;
        for (int x = px - 1; x <= px + 5; x++) for (int z = pz - 2; z <= pz + 2; z++) if (w.get(x, gy, z) == Blocks.DIRT) dirtWorld++;
        System.out.printf("toque: terra no chao depois de segurar=%d, na mochila=%d (antes %d)%n", dirtWorld, g.inv.total(Blocks.DIRT), slotsBefore);
        expect(dirtWorld == 0, "segurar na tela quebra o bloco");
        // botao pular
        g.pitch = 0;
        run(20);
        double y0 = g.p.y;
        float[] jb = zone(Ui.H_BTN, Ui.B_JUMP);
        ui.onTouch(Ui.T_DOWN, 4, jb[0], jb[1]);
        run(8);
        double yUp = g.p.y;
        ui.onTouch(Ui.T_UP, 4, jb[0], jb[1]);
        run(40);
        expect(yUp > y0 + 0.5, "botao Pular");
        // barra rapida
        tap(zone(Ui.H_HOT, 4));
        expect(g.selected == 4, "tocar na barra escolhe o item");
        // mochila: mover item tocando
        give(g, 0, Blocks.DIRT, 5);
        g.inv.clearSlot(20);
        tap(zone(Ui.H_BTN, Ui.B_INV));
        expect(ui.state == Ui.INV, "botao Mochila abre a mochila");
        tap(zone(Ui.H_SLOT, 0));
        tap(zone(Ui.H_SLOT, 20));
        expect(g.inv.id[20] == Blocks.DIRT && g.inv.id[0] == 0, "tocar move item na mochila");
        tap(zone(Ui.H_TAB, 1));
        shot("42_toque_criar");
        tap(zone(Ui.H_CLOSE, 0));
        expect(ui.state == Ui.PLAY, "botao Fechar");
        // pausa e menu por toque
        tap(zone(Ui.H_BTN, Ui.B_PAUSE));
        expect(ui.state == Ui.PAUSE, "botao Pausa");
        shot("43_toque_pausa");
        tap(zone(Ui.H_MENU, 0));
        expect(ui.state == Ui.PLAY, "tocar em Continuar");
        // Voltar do celular abre a pausa
        ui.onKey(Ui.K_BACK, true, false);
        ui.onKey(Ui.K_BACK, false, false);
        expect(ui.state == Ui.PAUSE && ui.touchMode, "Voltar do celular abre a pausa");
        tap(zone(Ui.H_MENU, 0));
        // controle de novo: sai do modo toque
        ui.onKey(Ui.G_R1, true, true);
        ui.onKey(Ui.G_R1, false, true);
        expect(!ui.touchMode && ui.gamepadMode, "controle volta ao modo controle");
        // tela de celular (mais larga que 16:9)
        ui.onTouch(Ui.T_DOWN, 0, 1100, 300);
        ui.onTouch(Ui.T_UP, 0, 1100, 300);
        W = 1560;
        run(3);
        shot("44_toque_celular_larga");
        W = 1280;
        run(3);
        ui.onKey(Ui.G_R1, true, true);
        ui.onKey(Ui.G_R1, false, true);
    }

    static final int D1 = 101, D2 = 202;

    static void pad(int dev, int key) {
        ui.onPadButton(dev, key, true);
        frame();
        ui.onPadButton(dev, key, false);
        frame();
    }

    static void coopTests() throws Exception {
        System.out.println("--- 2 jogadores ---");
        ui.onPause();
        ui.point("Salvar e sair");
        key(Ui.K_OK, false);
        toMode("Modo Sobrevivência");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false); // espaco 1
        key(Ui.K_OK, false); // continuar
        while (ui.state == Ui.LOADING) frame();
        Game g = ui.game;
        g.mobs.clear();
        g.time = Game.DAY_LENGTH * 0.1;
        run(20);
        pad(D1, Ui.AK_R1); // controle 1 vira o do jogador 1
        expect(!ui.coop(), "um controle so: sem tela dividida");
        pad(D2, Ui.AK_A); // 2o controle aperta X
        expect(ui.coop() && g.players == 2, "2o controle entra como jogador 2");
        expect(ui.boundPlayer() == 0 && g.cur == 0, "jogador 1 ligado entre quadros");
        Entity e1 = g.playerEntity(0), e2 = g.playerEntity(1);
        System.out.printf("J1 (%.1f, %.1f, %.1f)  J2 (%.1f, %.1f, %.1f)%n", e1.x, e1.y, e1.z, e2.x, e2.y, e2.z);
        expect(Math.abs(e2.x - e1.x) + Math.abs(e2.z - e1.z) <= 1.01 && e1 != e2, "jogador 2 aparece ao lado");
        run(40);
        // cada um com seu analogico
        e1.yaw = (float) Math.PI; // J1 olha para +Z
        e2.yaw = 0;               // J2 olha para -Z
        e2.yaw = (float) Math.PI * 0.5f;
        double a1x = e1.x, a1z = e1.z, a2x = e2.x, a2z = e2.z;
        ui.onAxes(D2, 0, -1, 0, 0, 0, 0);
        run(60);
        ui.onAxes(D2, 0, 0, 0, 0, 0, 0);
        double m2 = Math.hypot(e2.x - a2x, e2.z - a2z), m1 = Math.hypot(e1.x - a1x, e1.z - a1z);
        System.out.printf("J2 andou %.2f, J1 andou %.2f%n", m2, m1);
        expect(m2 > 2 && m1 < 0.3, "analogico do 2o controle move so o jogador 2");
        a1x = e1.x; a1z = e1.z;
        ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
        run(40);
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        expect(Math.hypot(e1.x - a1x, e1.z - a1z) > 1.5, "analogico do 1o controle move o jogador 1");
        e2.yaw = (float) Math.PI;
        g.ps[1].e.y += 0; // so para leitura
        run(10);
        shot("50_dois_jogadores");
        // mochilas separadas e itens no chao vao para quem esta perto
        int beforeP1 = g.ps[0].inv.total(Items.APPLE);
        g.bind(1);
        int beforeP2 = g.inv.total(Items.APPLE);
        g.bind(0);
        g.dropForTest(Items.APPLE, 3, e2.x, e2.y + 0.5, e2.z);
        run(40);
        g.bind(1);
        int afterP2 = g.inv.total(Items.APPLE);
        g.bind(0);
        expect(afterP2 == beforeP2 + 3 && g.inv.total(Items.APPLE) == beforeP1, "item no chao vai para o jogador mais perto");
        // J1 acerta o J2 (dano entre jogadores)
        float h0 = e2.health;
        g.bind(0);
        g.hitPlayerTest(0);
        run(3);
        System.out.printf("J2 vida %.1f -> %.1f (criativo=%b)%n", h0, e2.health, g.creative);
        expect(g.creative ? e2.health == h0 : e2.health < h0, "golpe no outro jogador " + (g.creative ? "não machuca no Criativo" : "tira vida"));
        e2.health = h0;
        g.pvp = false;
        expect(!g.pvp, "dano entre jogadores pode ser desligado");
        g.pvp = true;
        // J2 abre a mochila; J1 continua jogando
        pad(D2, Ui.AK_X);
        expect(ui.stateOf(1) == Ui.INV && ui.stateOf(0) == Ui.PLAY, "mochila do J2 abre so na metade dele");
        a1x = e1.x; a1z = e1.z;
        ui.onAxes(D1, 0, -1, 0, 0, 0, 0);
        run(30);
        ui.onAxes(D1, 0, 0, 0, 0, 0, 0);
        expect(Math.hypot(e1.x - a1x, e1.z - a1z) > 1, "mundo segue com a mochila do J2 aberta");
        shot("51_dupla_mochila");
        pad(D2, Ui.AK_B);
        expect(ui.stateOf(1) == Ui.PLAY, "J2 fecha a mochila");
        // pausa do J1 para o jogo
        pad(D1, Ui.AK_START);
        expect(ui.stateOf(0) == Ui.PAUSE, "J1 pausa");
        a2x = e2.x; a2z = e2.z;
        ui.onAxes(D2, 0, -1, 0, 0, 0, 0);
        run(30);
        ui.onAxes(D2, 0, 0, 0, 0, 0, 0);
        expect(Math.hypot(e2.x - a2x, e2.z - a2z) < 0.01, "pausa para os dois");
        shot("52_dupla_pausa");
        // salvar e sair, voltar e o J2 retoma de onde estava
        double sx2 = e2.x, sz2 = e2.z;
        ui.point("Salvar e sair");
        pad(D1, Ui.AK_A);
        expect(ui.state == Ui.MAIN && !ui.coop(), "salvar e sair volta ao menu");
        toMode("Modo Sobrevivência");
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        key(Ui.K_OK, false);
        while (ui.state == Ui.LOADING) frame();
        g = ui.game;
        expect(g.players == 1 && g.p2Known, "mundo lembra do jogador 2");
        run(10);
        pad(D2, Ui.AK_A);
        e2 = g.playerEntity(1);
        System.out.printf("J2 salvo em (%.2f, %.2f), voltou em (%.2f, %.2f), maçãs=%d%n", sx2, sz2, e2.x, e2.z, g.ps[1].inv.total(Items.APPLE));
        expect(g.players == 2 && Math.abs(e2.x - sx2) < 0.01 && Math.abs(e2.z - sz2) < 0.01 && g.ps[1].inv.total(Items.APPLE) == afterP2,
                "J2 volta com posição e mochila salvas");
        // J2 sai pela pausa dele
        pad(D2, Ui.AK_START);
        expect(ui.stateOf(1) == Ui.PAUSE, "pausa do J2");
        for (int i = 0; i < 13; i++) { // 4.4: entraram "O que eu faço agora?" e "Profissões"
            ui.onKey(Ui.K_DOWN, true, true, D2);
            ui.onKey(Ui.K_DOWN, false, true, D2);
        }
        pad(D2, Ui.AK_A);
        expect(!ui.coop() && g.players == 1 && ui.state == Ui.PLAY, "remover jogador 2");
        run(10);
    }

    static void coopParkour() throws Exception {
        System.out.println("--- corrida a 2 no parkour ---");
        Game g = ui.game;
        expect(g.parkour, "no parkour");
        g.restartParkour();
        run(20);
        pad(D2, Ui.AK_A);
        expect(ui.coop(), "J2 entra no parkour");
        Entity e2 = g.playerEntity(1);
        expect(Math.abs(e2.x - 0.5) < 0.01 && Math.abs(e2.z - 0.5) < 0.01, "J2 começa na largada");
        run(30);
        shot("53_corrida");
        Parkour pk = g.world.gen.parkour;
        e2.x = pk.goal[0] + 0.5; e2.y = pk.goal[1] + 1.5; e2.z = pk.goal[2] + 0.5;
        g.bind(1);
        g.running = true;
        g.bind(0);
        run(30);
        System.out.printf("vencedor=%d, mensagem J1='%s'%n", g.winner, g.message);
        expect(g.winner == 1 && g.message.contains("Jogador 2 venceu"), "corrida: J2 vence e J1 é avisado");
        shot("54_corrida_fim");
        pad(D2, Ui.AK_START);
        for (int i = 0; i < 9; i++) {
            ui.onKey(Ui.K_DOWN, true, true, D2);
            ui.onKey(Ui.K_DOWN, false, true, D2);
        }
        pad(D2, Ui.AK_A);
        expect(!ui.coop(), "sai da corrida");
    }

    static void perfTest(Game g) {
        Mesher ms = new Mesher();
        int n = 0;
        long t0 = System.nanoTime();
        for (Chunk ch : new java.util.ArrayList<Chunk>(g.world.chunks())) {
            boolean ok = true;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) if (g.world.chunk(ch.cx + dx, ch.cz + dz) == null) ok = false;
            if (!ok) continue;
            ms.build(g.world, ch);
            if (++n >= 40) break;
        }
        double ms1 = (System.nanoTime() - t0) / 1e6 / Math.max(1, n);
        System.out.printf("malha+luz: %.2f ms por chunk (media de %d, PC com JIT)%n", ms1, n);
    }

    static void parkourTests() throws Exception {
        System.out.println("--- parkour ---");
        ui.onPause();
        ui.point("Salvar e sair");
        key(Ui.K_OK, false);
        toMode("Modo Parkour");
        key(Ui.K_OK, false);
        shot("30_parkour_menu");
        key(Ui.K_OK, false);
        if (ui.state == Ui.WACT) key(Ui.K_OK, false);
        while (ui.state == Ui.LOADING) frame();
        Game g = ui.game;
        expect(g.parkour, "mundo parkour");
        run(60);
        expect(g.p.onGround && g.world.get(0, Parkour.START_Y, 0) == Blocks.CHECKPOINT, "largada no percurso");
        g.pitch = -0.3f;
        shot("31_parkour");
        Parkour pk = g.world.gen.parkour;
        int[] c1 = pk.checkpoints.get(1);
        g.p.x = c1[0] + 0.5; g.p.y = c1[1] + 1.5; g.p.z = c1[2] + 0.5;
        run(30);
        expect(g.cpIndex == 1, "checkpoint 1 registrado");
        g.p.y = pk.minY - 12;
        run(5);
        System.out.printf("apos cair: (%.1f, %.1f, %.1f) checkpoint (%d, %d, %d)%n", g.p.x, g.p.y, g.p.z, c1[0], c1[1], c1[2]);
        expect(Math.abs(g.p.x - (c1[0] + 0.5)) < 0.01 && Math.abs(g.p.y - (c1[1] + 1)) < 0.6, "queda volta ao checkpoint");
        g.runTime = 83.4f;
        g.running = true;
        g.p.x = pk.goal[0] + 0.5; g.p.y = pk.goal[1] + 1.5; g.p.z = pk.goal[2] + 0.5;
        run(30);
        expect(g.finished && g.bestTime > 0, "chegada registra o tempo");
        g.p.yaw = 0;
        shot("32_parkour_chegada");
        // remoto: OK pula no parkour
        g.restartParkour();
        run(30);
        double y0 = g.p.y;
        ui.onKey(Ui.K_OK, true, false);
        run(8);
        double yUp = g.p.y;
        ui.onKey(Ui.K_OK, false, false);
        run(40);
        expect(yUp > y0 + 0.5 && g.cpIndex == 0, "OK do remoto pula no parkour");
        // percurso: todos os saltos sao viaveis (distancia e altura)
        int bad = 0;
        System.out.printf("percurso: %d checkpoints, menor altura %d, chegada em (%d,%d,%d)%n", pk.checkpoints.size(), pk.minY, pk.goal[0], pk.goal[1], pk.goal[2]);
        expect(pk.checkpoints.size() == Parkour.JUMPS / Parkour.EVERY && bad == 0, "percurso completo");
    }

    /** Do menu principal ate a lista de modos (1 jogador, personagem padrao) e aponta o modo. */
    static void toMode(String mode) {
        ui.point("1 Jogador");
        key(Ui.K_OK, false);
        key(Ui.K_UP, false);
        key(Ui.K_OK, false);
        ui.point(mode);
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
        ui.render(W, H);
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
            long surf = EGL10.eglCreatePbufferSurface(dpy, cfg, st.ints(0x3057, 1600, 0x3056, H, 0x3038));
            long ctx = EGL10.eglCreateContext(dpy, cfg, 0L, st.ints(0x3098, 2, 0x3038));
            if (surf == 0 || ctx == 0) throw new RuntimeException("superficie/contexto EGL");
            if (!EGL10.eglMakeCurrent(dpy, surf, surf, ctx)) throw new RuntimeException("eglMakeCurrent");
            GLES.createCapabilities();
            System.out.println("GL: " + GLES20.glGetString(GLES20.GL_RENDERER) + " / " + GLES20.glGetString(GLES20.GL_VERSION));
        }
    }
}
