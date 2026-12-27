package br.terra.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;

/**
 * 4.0: historias curtas em sequencia, contadas pelos moradores. Uma de cada vez por mundo, dividida entre os jogadores.
 * Passo: {tipo, alvo, quantidade}. ENTREGAR se resolve falando com um morador; os outros avancam sozinhos.
 */
public final class Story {
    public static final int DELIVER = 0, KILL = 1, VISIT = 2;
    private static final int RUIN = 0, TEMPLE = 1, IGLOO = 2, WRECK = 3, VILLAGE = 4;
    private static final String[] PLACE = {"a ruína", "o templo de arenito", "o iglu", "o navio naufragado", "a outra vila"};

    public static final String[] TITLE = {"A roça da avó", "O farol sem luz", "A estrada de pedra", "O caderno perdido"};
    private static final int[][][] STEP = {
            {{DELIVER, Items.POTATO, 6}, {KILL, Mob.SHADOW, 3}, {VISIT, RUIN, 0}, {DELIVER, Items.PUMPKIN_SOUP, 1}},
            {{DELIVER, Blocks.TORCH, 12}, {VISIT, WRECK, 0}, {KILL, Mob.DROWNED, 2}, {DELIVER, Blocks.LANTERN, 2}},
            {{DELIVER, Blocks.COBBLE, 32}, {VISIT, VILLAGE, 0}, {KILL, Mob.ARCHER, 3}, {DELIVER, Items.IRON_BAR, 6}},
            {{DELIVER, Items.LEATHER, 3}, {VISIT, TEMPLE, 0}, {KILL, Mob.SPIDER, 3}, {DELIVER, Items.BONE, 6}},
    };
    private static final String[][] SAY = {
            {"Minha avó plantava batatas aqui. Me ajude a recomeçar a roça?", "As sombras pisoteiam tudo à noite. Afaste algumas!",
                    "Ela guardava sementes numa ruína aqui perto. Vá até lá", "Para fechar, uma sopa de abóbora, a receita dela"},
            {"O farol apagou. Preciso de tochas para acender de novo", "Um navio se perdeu no escuro. Ache onde ele afundou",
                    "Os afogados rondam a costa. Vença dois", "Duas lanternas e o farol nunca mais apaga"},
            {"Vamos ligar as vilas por uma estrada. Traga pedregulho", "Veja se há gente morando do outro lado",
                    "Esqueletos atacam quem viaja. Limpe o caminho", "Faltam barras de ferro para a ponte"},
            {"Perdi meu caderno de viagem. Traga couro para uma capa nova", "Acho que o deixei num lugar antigo. Procure lá",
                    "As aranhas fizeram ninho nas páginas! Espante três", "Ossos viram cola para a costura. Traga alguns"},
    };
    private static final int[][] PRIZE = {
            {Items.GOLDEN_APPLE, 2, Items.EMERALD, 5}, {Items.DISC + 1, 1, Items.EMERALD, 6},
            {Items.SPEAR_DIAMOND, 1, Items.EMERALD, 6}, {Items.DISC + 2, 1, Items.DIAMOND, 2}};

    private final Game g;
    private final File file;
    /** Historia atual (-1 = nenhuma), passo e contagem; mascara das ja contadas. */
    public int cur = -1, step, count, done;
    public int tx, tz;
    private float timer;

    public Story(Game g, File dir) {
        this.g = g;
        file = dir == null ? null : new File(dir, "historia.txt");
        if (file == null || !file.exists()) return;
        BufferedReader r = null;
        try {
            r = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
            String[] v = r.readLine().trim().split(" ");
            int c = Integer.parseInt(v[0]), s = Integer.parseInt(v[1]), n = Integer.parseInt(v[2]), d = Integer.parseInt(v[3]);
            int x = Integer.parseInt(v[4]), z = Integer.parseInt(v[5]);
            if (c >= -1 && c < STEP.length && s >= 0 && (c < 0 || s < STEP[c].length)) {
                cur = c; step = s; count = n; done = d; tx = x; tz = z;
            }
        } catch (IOException e) {
            // arquivo ilegivel: as historias recomecam
        } catch (RuntimeException e) {
            // idem, conteudo estragado
        } finally {
            if (r != null) try { r.close(); } catch (IOException ignored) { }
        }
    }

    void save() {
        if (file == null || (cur < 0 && done == 0 && !file.exists())) return;
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(file), "UTF-8");
            w.write(cur + " " + step + " " + count + " " + done + " " + tx + " " + tz + "\n");
        } catch (IOException e) {
            // sem espaco: continua na memoria
        } finally {
            if (w != null) try { w.close(); } catch (IOException ignored) { }
        }
    }

    private int[] now() { return cur < 0 ? null : STEP[cur][step]; }

    private int next(Mob v) {
        for (int k = 0; k < STEP.length; k++) {
            int i = (Math.max(0, v.job) + k) % STEP.length;
            if ((done & (1 << i)) == 0) return i;
        }
        return -1;
    }

    /** Linha na conversa com o morador. */
    public String line(Mob v) {
        if (cur < 0) {
            int n = next(v);
            return n < 0 ? "HISTÓRIAS: você já viveu todas ✓" : "HISTÓRIA: " + TITLE[n] + "  (começar)";
        }
        int[] s = now();
        if (s[0] == DELIVER) return "HISTÓRIA: entregar " + s[2] + " " + Items.name(s[1]) + "  (tem " + g.inv.total(s[1]) + ")";
        return "HISTÓRIA: " + goal();
    }

    /** Objetivo atual em poucas palavras; null se nao ha historia. */
    public String goal() {
        int[] s = now();
        if (s == null) return null;
        switch (s[0]) {
            case DELIVER: return "leve " + s[2] + " " + Items.name(s[1]) + " a um morador";
            case KILL: return "vença " + s[2] + "x " + Mob.NAME_40[nameIdx(s[1])] + " (" + count + "/" + s[2] + ")";
            default: return "vá até " + PLACE[s[1]];
        }
    }

    private static int nameIdx(int type) { return type == Mob.SHADOW ? 0 : type == Mob.DROWNED ? 1 : type == Mob.ARCHER ? 2 : 3; }

    public boolean hasTarget() { return cur >= 0 && now()[0] == VISIT && WorldGen.isAbyss(tx) == g.inAbyss(); }

    /** O jogador falou com o morador: comeca, entrega ou lembra o objetivo. */
    public String talk(Mob v) {
        if (cur < 0) {
            int n = next(v);
            if (n < 0) return "Obrigado por tudo! Não tenho mais histórias";
            cur = n;
            step = -1;
            advance();
            return SAY[cur][step];
        }
        int[] s = now();
        if (s[0] != DELIVER) return SAY[cur][step];
        if (!g.creative && g.inv.total(s[1]) < s[2]) return SAY[cur][step];
        if (!g.creative) g.inv.remove(s[1], s[2]);
        g.sfx(Audio.TRADE);
        if (step == STEP[cur].length - 1) {
            int[] p = PRIZE[cur];
            for (int i = 0; i < p.length; i += 2) g.giveOrDrop(p[i], p[i + 1]);
            String t = TITLE[cur];
            done |= 1 << cur;
            cur = -1;
            step = count = 0;
            g.storyEnd();
            save();
            return "História completa: " + t + "! Veja sua recompensa";
        }
        advance();
        return SAY[cur][step];
    }

    private void advance() {
        step++;
        count = 0;
        if (now()[0] == VISIT) locate(now()[1]);
        save();
    }

    /** Lugar mais perto do tipo pedido; sem nenhum por perto, uma ruina; em ultimo caso, um passeio de 150 blocos. */
    private void locate(int kind) {
        int[] c = find(kind);
        if (c == null) c = find(RUIN);
        if (c == null) c = new int[]{((int) Math.floor(g.p.x) + 150) >> 4, (int) Math.floor(g.p.z) >> 4};
        tx = c[0] * 16 + 8;
        tz = c[1] * 16 + 8;
    }

    private int[] find(int kind) {
        int px = (int) Math.floor(g.inAbyss() ? g.spawnX : g.p.x) >> 4, pz = (int) Math.floor(g.inAbyss() ? g.spawnZ : g.p.z) >> 4;
        WorldGen w = g.world.gen;
        for (int r = kind == VILLAGE ? 6 : 2; r <= 28; r++)
            for (int z = -r; z <= r; z++)
                for (int x = -r; x <= r; x += Math.abs(z) == r ? 1 : 2 * r) {
                    int cx = px + x, cz = pz + z;
                    boolean ok = kind == RUIN ? w.hasRuin(cx, cz) : kind == TEMPLE ? w.hasTemple(cx, cz) : kind == IGLOO ? w.hasIgloo(cx, cz)
                            : kind == WRECK ? w.hasWreck(cx, cz) : w.hasHouse(cx, cz);
                    if (ok) return new int[]{cx, cz};
                }
        return null;
    }

    void killed(int type) {
        int[] s = now();
        if (s == null || s[0] != KILL || s[1] != type) return;
        if (++count >= s[2]) reached("Conseguiu! ");
        else g.say("História: " + count + " de " + s[2]);
    }

    private void reached(String t) {
        advance();
        g.sfx(Audio.CHECKPOINT);
        g.say(t + "Agora: " + goal());
    }

    void tick(float dt) {
        timer += dt;
        if (timer < 0.5f) return;
        timer = 0;
        if (!hasTarget()) return;
        double dx = tx + 0.5 - g.p.x, dz = tz + 0.5 - g.p.z;
        if (dx * dx + dz * dz < 12 * 12) reached("Você achou " + PLACE[now()[1]] + "! ");
    }
}
