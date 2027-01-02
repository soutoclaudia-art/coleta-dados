package br.terra.core;

import java.util.ArrayList;

/** 4.4: "O que eu faco agora?": junta historia, dicas, pedidos e lugares em poucas sugestoes. */
public final class Guide {
    /** Uma sugestao: texto e, se houver, lugar para a seta. */
    public static final class Tip {
        public String text, place;
        public double x, z;
        Tip(String t) { text = t; }
        Tip(String t, String n, double x, double z) { text = t; place = n; this.x = x; this.z = z; }
    }

    private final Game g;
    /** Sugestao escolhida por cada jogador (fica no placar ate chegar ou trocar). */
    public final Tip[] pin = new Tip[2];
    private final float[] age = new float[2];

    Guide(Game g) { this.g = g; }

    void choose(Tip t) {
        pin[g.cur] = t;
        age[g.cur] = 0;
    }

    void tick(float dt) {
        int j = g.cur;
        Tip t = pin[j];
        if (t == null) return;
        age[j] += dt;
        if (t.place != null ? Math.hypot(t.x - g.p.x, t.z - g.p.z) < 9 : age[j] > 150) {
            if (t.place != null) g.say("Você chegou: " + t.place);
            pin[j] = null;
        }
    }

    /** As sugestoes de agora, da mais urgente para a mais livre. next = proxima dica de primeiros passos. */
    public ArrayList<Tip> list(String next) {
        ArrayList<Tip> l = new ArrayList<Tip>();
        if (g.mini.on()) {
            l.add(new Tip("Minijogo: " + MiniGames.NAME[g.mini.kind] + " · " + g.mini.status(g.cur)));
            return l;
        }
        if (!g.creative) {
            if (g.p.health <= 8) l.add(new Tip("Pouca vida! Coma e descanse num lugar fechado"));
            if (g.food <= 8) l.add(new Tip(bestFood() ? "Fome! Coma algo da mochila (segure a comida e use)" : "Fome! Pegue maçãs, pesque ou plante trigo"));
        }
        if (g.p.deathMark) l.add(new Tip("Busque o que você perdeu onde caiu", "Suas coisas", g.p.deathX, g.p.deathZ));
        if (next != null) l.add(new Tip(next));
        if (g.story != null && g.story.goal() != null)
            l.add(g.story.hasTarget() ? new Tip("História: " + g.story.goal(), "História", g.story.tx + 0.5, g.story.tz + 0.5) : new Tip("História: " + g.story.goal()));
        else if (g.story != null && (g.story.done >> Story.GREAT & 1) == 0 && g.story.cur < 0 && Integer.bitCount(g.story.done) >= 2)
            l.add(new Tip("Peça a um morador a grande história: As Três Terras"));
        if (g.shop.wishText() != null) l.add(new Tip(g.shop.wishText() + " (ponha no balcão)"));
        if (g.village != null && g.village.jobText() != null) l.add(new Tip(g.village.jobText() + " (" + g.village.jobHint() + ")"));
        Game.Mark best = null;
        double bd = 1e18;
        for (Game.Mark m : g.marks) {
            if (!g.markHere(m)) continue;
            double d = Math.hypot(m.x - g.p.x, m.z - g.p.z);
            if (d > 12 && d < bd) {
                bd = d;
                best = m;
            }
        }
        if (best != null) l.add(new Tip("Visite: " + best.name + ", a " + (int) bd + " blocos", best.name, best.x + 0.5, best.z + 0.5));
        Album a = g.album;
        for (int i = 0; a != null && i < 3; i++)
            if (a.today[i] >= 0 && a.done[i] < Album.need(a.today[i])) {
                l.add(new Tip("Desafio de hoje: " + Album.taskText(a.today[i]) + " (" + a.done[i] + "/" + Album.need(a.today[i]) + ")"));
                break;
            }
        if (g.skills.job[g.cur] == 0) l.add(new Tip("Escolha uma profissão em Pausa > Profissões"));
        if (!g.creative && g.kitchen.count() < 3) l.add(new Tip("Faça um Panelão (5 ferros) e invente pratos novos"));
        if (g.park.zips.isEmpty() && g.park.wheels.isEmpty()) l.add(new Tip("Monte um parque: trampolim, escorregador, tirolesa ou roda-gigante"));
        String[] free = {"Procure uma Ilha do Céu em Lugares marcados e vá de balão", "Monte um submarino e explore as ruínas do mar", "Ache fósseis e monte o museu",
                "Junte 2 moradores e abra uma lojinha", "Grave uma música no piano",
                "Monte uma montanha-russa: estação e postes, ou agache e use a estação", "Use um submarino e siga uma baleia de perto", "Enfeite a lojinha: mais estrelas trazem mais gente",
                "Ponha a Caixa do museu perto dos esqueletos e quadros",
                "Corra de balão pelas argolas em Pausa > Minijogos", "Defenda o cristal das ondas de monstros em Pausa > Minijogos", "Faça carinho e dê comida ao seu bicho: a amizade sobe de nível"};
        l.add(new Tip(free[(g.day() + g.cur) % free.length]));
        while (l.size() > 6) l.remove(l.size() - 2);
        return l;
    }

    private boolean bestFood() {
        for (int i = 0; i < g.inv.size(); i++) if (g.inv.id[i] != 0 && Items.food(g.inv.id[i]) > 0) return true;
        return false;
    }
}
