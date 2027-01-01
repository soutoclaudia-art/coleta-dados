package br.terra.core;

/** 4.4: lojinha (balcao que vende para os moradores) e museu de fosseis. */
public final class Shop {
    private static final int DAILY = 16;
    /** 4.5: encomendas: {item, quantidade}. */
    private static final int[][] WISH = {{Items.BREAD, 6}, {Items.MEAT_COOKED, 6}, {Items.FISH_COOKED, 5}, {Items.CORN_CAKE, 3}, {Items.PUMPKIN_SOUP, 3}, {Items.HONEY, 3},
            {Items.POTATO_BAKED, 6}, {Items.APPLE, 8}, {Items.WHEAT_ITEM, 12}, {Items.LEATHER, 5}, {Blocks.LANTERN, 3}, {Blocks.FLOWER_RED, 8}, {Blocks.CHAIR, 2},
            {Blocks.CAKE, 1}, {Blocks.PAINTING, 2}, {Blocks.GLASS, 12}};
    private final Game g;
    private float timer = 8, buyT;
    private Container from;
    private Mob buyer;
    private int slot;
    /** O que o morador a caminho vai fazer: 0 comprar, 1 buscar a encomenda, 2 visitar o museu. */
    private int errand;
    private float museumT = 12;
    /** Encomenda: indice em WISH + 1 (0 = nenhuma), dia em que vence; visitas de hoje. */
    public int wish, wishDay, visits, charm;
    public int day, sold, total;
    /** Esqueletos ja completados uma vez (bits) e premio final. */
    public int museum;
    public static final String[] DINO = {"Pescoçudo", "Três-Pontas", "Asa-Longa"};
    public static final String[] PART = {"crânio", "costelas", "cauda"};

    Shop(Game g) { this.g = g; }

    void load() {
        day = g.extra.num("loja.dia");
        sold = g.extra.num("loja.hoje");
        total = g.extra.num("loja.total");
        museum = g.extra.num("museu");
        wish = g.extra.num("loja.pedido");
        if (wish < 0 || wish > WISH.length) wish = 0;
        wishDay = g.extra.num("loja.prazo");
        visits = g.extra.num("museu.visitas");
    }

    void store() {
        g.extra.put("loja.dia", day);
        g.extra.put("loja.hoje", sold);
        g.extra.put("loja.total", total);
        g.extra.put("museu", museum);
        g.extra.put("loja.pedido", wish);
        g.extra.put("loja.prazo", wishDay);
        g.extra.put("museu.visitas", visits);
    }

    /** Quantos deste item valem 1 esmeralda (0 = ninguem compra). */
    public static int price(int id) {
        if (id >= Items.DISH && id < Items.DISH + Kitchen.DISH.length) return id == Items.DISH + 12 ? 6 : 1;
        switch (id) {
            case Items.BREAD: case Items.MEAT_COOKED: case Items.FISH_COOKED: case Items.SALMON_COOKED: case Items.CRAB_COOKED: return 3;
            case Items.PUMPKIN_SOUP: case Items.CORN_CAKE: case Items.HONEY: return 2;
            case Items.APPLE: case Items.CARROT: case Items.POTATO: case Items.CORN_COB: case Items.WHEAT_ITEM: case Items.EGG: case Items.MELON_SLICE: case Items.MUSHROOM: return 6;
            case Items.POTATO_BAKED: case Items.CORN_ROASTED: case Items.FRIED_EGG: case Items.LEATHER: return 4;
            case Items.COAL: return 8;
            case Items.IRON_BAR: case Items.COPPER_BAR: return 3;
            case Items.GOLD_BAR: return 1;
            case Blocks.FLOWER_RED: case Blocks.FLOWER_YELLOW: case Blocks.FLOWER_BLUE: case Blocks.DAISY: return 6;
            case Blocks.LANTERN: case Blocks.PAINTING: case Blocks.CHAIR: case Blocks.CAKE: case Blocks.GIFT: case Blocks.BOOKSHELF: case Blocks.PLUSH: return 1;
            case Blocks.GLASS: case Blocks.TORCH: case Blocks.CRYSTAL_V: case Blocks.CRYSTAL_B: return 6;
        }
        return Blocks.isWool(id) ? 4 : 0;
    }

    void tick(float dt) {
        if (g.parkour || g.inAbyss()) return;
        if (from != null) {
            buyT -= dt;
            if (buyT <= 0) {
                if (errand == 1) deliver();
                else if (errand == 2) visit();
                else sell();
            }
            return;
        }
        museumT -= dt;
        if (museumT <= 0) {
            museumT = 22;
            if (!g.isNight() && museumCall()) return;
        }
        timer -= dt;
        if (timer > 0) return;
        timer = 14 - 1.5f * charm;
        if (g.isNight()) return;
        if (day != g.day()) {
            day = g.day();
            sold = 0;
            visits = 0;
        }
        if (orderCall() || sold >= DAILY + 4 * charm) return;
        for (Container ct : g.containers.values()) {
            if (ct.type != Blocks.TILL || !g.world.loaded(ct.x, ct.z)) continue;
            int n = 0, s = -1;
            for (int i = 0; i < ct.inv.size(); i++) {
                int q = price(ct.inv.id[i]);
                if (q > 0 && ct.inv.count[i] >= q && g.random() * ++n < 1) s = i;
            }
            if (s < 0) continue;
            charm = charm(ct.x, ct.y, ct.z);
            Mob best = null;
            double bd = 40 * 40;
            for (int i = 0; i < g.mobs.size(); i++) {
                Mob m = g.mobs.get(i);
                if (m.type != Mob.VILLAGER || m.sleeping || m.working) continue;
                double d = (m.x - ct.x) * (m.x - ct.x) + (m.z - ct.z) * (m.z - ct.z);
                if (d < bd && g.random() < 0.8) {
                    bd = d;
                    best = m;
                }
            }
            if (best == null) continue;
            slot = s;
            send(best, ct, 0);
            return;
        }
    }

    private void send(Mob m, Container ct, int what) {
        from = ct;
        buyer = m;
        errand = what;
        buyT = 7;
        m.bellTime = 11;
        m.bellX = ct.x + 0.5;
        m.bellZ = ct.z + 0.5;
    }

    private Mob near(Container ct, double r) {
        Mob best = null;
        double bd = r * r;
        for (int i = 0; i < g.mobs.size(); i++) {
            Mob m = g.mobs.get(i);
            if (m.type != Mob.VILLAGER || m.sleeping || m.working) continue;
            double d = (m.x - ct.x) * (m.x - ct.x) + (m.z - ct.z) * (m.z - ct.z);
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    private Container find(int type) {
        for (Container ct : g.containers.values()) if (ct.type == type && g.world.loaded(ct.x, ct.z)) return ct;
        return null;
    }

    // ---------------------------------------------------------------- 4.5: encomendas e enfeites
    private static int pay(int w) {
        int q = price(WISH[w][0]);
        return 3 + 2 * (q > 0 ? (WISH[w][1] + q - 1) / q : 1);
    }

    /** Encomenda atual em poucas palavras; null se nao ha. */
    public String wishText() {
        if (wish == 0) return null;
        int[] w = WISH[wish - 1];
        return "Encomenda: " + w[1] + " " + Items.name(w[0]) + " até o dia " + wishDay + "  →  " + pay(wish - 1) + " esmeraldas";
    }

    /** Cria a encomenda do dia ou chama quem vem buscar; true se alguem esta a caminho. */
    private boolean orderCall() {
        if (wish > 0 && g.day() > wishDay) wish = 0;
        Container any = find(Blocks.TILL);
        if (any == null) return false;
        if (wish == 0) {
            if (near(any, 48) == null || g.extra.num("loja.ultimo") == g.day()) return false;
            wish = 1 + (int) (g.random() * WISH.length) % WISH.length;
            wishDay = g.day() + 2;
            g.extra.put("loja.ultimo", g.day());
            g.sayAll(wishText());
            g.sfx(Audio.PICKUP);
            return false;
        }
        int[] w = WISH[wish - 1];
        for (Container ct : g.containers.values()) {
            if (ct.type != Blocks.TILL || !g.world.loaded(ct.x, ct.z) || ct.inv.total(w[0]) < w[1]) continue;
            Mob m = near(ct, 48);
            if (m == null) continue;
            send(m, ct, 1);
            return true;
        }
        return false;
    }

    private void deliver() {
        Container ct = from;
        from = null;
        if (wish == 0 || g.world.get(ct.x, ct.y, ct.z) != Blocks.TILL) return;
        int[] w = WISH[wish - 1];
        if (ct.inv.total(w[0]) < w[1]) return;
        int n = pay(wish - 1);
        ct.inv.remove(w[0], w[1]);
        earn(ct, n);
        wish = 0;
        sold++;
        total++;
        g.sayAll(who() + " buscou a encomenda: +" + n + " esmeraldas no balcão!");
        g.sfx(Audio.TRADE);
        g.hearts(buyer);
        g.records.submit(Records.SALES, 0, sold);
    }

    private String who() { return buyer.name.isEmpty() ? "Um morador" : buyer.name; }

    private void earn(Container ct, int n) {
        int left = ct.inv.add(Items.EMERALD, n);
        if (left > 0) g.spawnDrop(Items.EMERALD, left, 0, ct.x + 0.5, ct.y + 1.2, ct.z + 0.5);
    }

    private static boolean pretty(int b) {
        return Blocks.SHAPE[b] == Blocks.S_FURN && b != Blocks.TILL && !Blocks.adventure(b) || Blocks.isCarpet(b) || Blocks.isStainedGlass(b) || b == Blocks.LANTERN || b == Blocks.LAMP
                || b == Blocks.FLOWER_POT || b == Blocks.PAINTING || b == Blocks.CHAIR || b == Blocks.BOOKSHELF || b == Blocks.FLOWER_RED || b == Blocks.FLOWER_YELLOW
                || b == Blocks.FLOWER_BLUE || b == Blocks.DAISY || b == Blocks.ITEM_FRAME || b == Blocks.ARMOR_STAND || b == Blocks.MUSIC_BOX;
    }

    /** Capricho da loja: 0 a 5 estrelas, uma a cada 2 enfeites diferentes em volta do balcao. */
    public int charm(int x, int y, int z) {
        java.util.HashSet<Integer> s = new java.util.HashSet<Integer>();
        for (int dy = -1; dy <= 4; dy++) for (int dz = -7; dz <= 7; dz++) for (int dx = -7; dx <= 7; dx++) {
            int b = g.world.get(x + dx, y + dy, z + dz);
            if (pretty(b)) s.add(b);
        }
        return Math.min(5, s.size() / 2);
    }

    /** Linha no alto da tela do balcao e da caixa do museu. */
    public String header(Container ct) {
        if (ct.type == Blocks.TILL) {
            int c = charm(ct.x, ct.y, ct.z);
            return stars(c) + (c < 5 ? "  enfeite mais para atrair gente" : "  loja caprichada!") + (wish > 0 ? "   ·   " + wishText() : "");
        }
        if (ct.type == Blocks.DONATION) {
            int e = exhibits(ct);
            return e == 0 ? "Monte um esqueleto completo ou pendure quadros a até 10 blocos" : e + (e == 1 ? " atração" : " atrações") + " por perto   ·   visitas hoje: " + visits + " de " + daily(e);
        }
        return null;
    }

    private static String stars(int n) {
        String r = "";
        for (int i = 0; i < 5; i++) r += i < n ? "★" : "☆";
        return r;
    }

    // ---------------------------------------------------------------- 4.5: visitantes do museu
    private int exhibits(Container ct) {
        int n = 0;
        for (int dy = -3; dy <= 5; dy++) for (int dz = -10; dz <= 10; dz++) for (int dx = -10; dx <= 10; dx++) {
            int x = ct.x + dx, y = ct.y + dy, z = ct.z + dz, b = g.world.get(x, y, z);
            if (b == Blocks.PEDESTAL && (g.world.meta(x, y, z) >> 4 & 7) == 7) n += 2;
            else if (b == Blocks.CANVAS || b == Blocks.PAINTING || b == Blocks.AQUARIUM || b >= Blocks.TROPHY_WIND && b <= Blocks.TROPHY_SAND || b == Blocks.TROPHY_VOLC || b == Blocks.TROPHY_THREE) n++;
        }
        return Math.min(10, n);
    }

    private static int daily(int e) { return 2 + e; }

    private boolean museumCall() {
        for (Container ct : g.containers.values()) {
            if (ct.type != Blocks.DONATION || !g.world.loaded(ct.x, ct.z)) continue;
            int e = exhibits(ct);
            if (day != g.day()) {
                day = g.day();
                sold = visits = 0;
            }
            if (e == 0 || visits >= daily(e)) continue;
            Mob m = near(ct, 48);
            if (m == null) continue;
            send(m, ct, 2);
            return true;
        }
        return false;
    }

    private void visit() {
        Container ct = from;
        from = null;
        if (g.world.get(ct.x, ct.y, ct.z) != Blocks.DONATION) return;
        int n = exhibits(ct) >= 6 ? 2 : 1;
        visits++;
        earn(ct, n);
        g.sayAll(who() + " visitou o museu: +" + n + (n == 1 ? " esmeralda" : " esmeraldas") + " na caixa");
        g.sfx(Audio.TRADE);
        g.hearts(buyer);
    }

    private void sell() {
        Container ct = from;
        from = null;
        if (g.world.get(ct.x, ct.y, ct.z) != Blocks.TILL) return;
        int id = ct.inv.id[slot], q = price(id);
        if (q == 0 || ct.inv.count[slot] < q) return;
        for (int i = 0; i < q; i++) ct.inv.takeOne(slot);
        boolean tip = g.random() < 0.07 * charm;
        earn(ct, tip ? 2 : 1);
        sold++;
        total++;
        g.sayAll(who() + " comprou " + q + " " + Items.name(id) + " na lojinha: +" + (tip ? "2 esmeraldas (gostou da loja!)" : "1 esmeralda"));
        g.sfx(Audio.TRADE);
        g.hearts(buyer);
        g.records.submit(Records.SALES, 0, sold);
    }

    // ---------------------------------------------------------------- museu
    static int meta(int f, int kind, int parts) { return f & 3 | kind << 2 | parts << 4; }

    void usePedestal(int x, int y, int z) {
        int m = g.world.meta(x, y, z), kind = m >> 2 & 3, parts = m >> 4 & 7, h = g.selectedItem();
        if (h >= Items.FOSSIL && h < Items.FOSSIL + 9) {
            int k = (h - Items.FOSSIL) / 3, part = (h - Items.FOSSIL) % 3;
            if (parts != 0 && k != kind) {
                g.say("Este pedestal já tem um " + DINO[kind] + ". Use outro para o " + DINO[k]);
                return;
            }
            if ((parts >> part & 1) != 0) {
                g.say("Esta peça já está montada");
                return;
            }
            parts |= 1 << part;
            g.world.setMeta(x, y, z, meta(m, k, parts));
            if (!g.creative) g.inv.takeOne(g.selected);
            g.sfx(Audio.PLACE_HARD);
            if (parts < 7) {
                g.say(missing(k, parts));
                return;
            }
            g.sayAll("Esqueleto completo: " + DINO[k] + "!");
            g.sfx(Audio.ACHIEVE);
            for (int i = 0; i < 3; i++) g.launchFirework(x + i * 2 - 2, y + 3, z, i);
            if ((museum >> k & 1) == 0) {
                museum |= 1 << k;
                g.giveAll(Items.EMERALD, 6);
                if (museum == 7) {
                    g.giveAll(Items.DIAMOND, 5);
                    g.sayAll("Museu completo! Os três esqueletos montados: 5 diamantes para cada um");
                }
            }
            return;
        }
        g.say(parts == 0 ? "Pedestal vazio: use um fóssil aqui. Fósseis saem das rochas com ossos" : parts == 7 ? DINO[kind] + ": esqueleto completo" : missing(kind, parts));
    }

    private static String missing(int k, int parts) {
        String r = "";
        for (int i = 0; i < 3; i++) if ((parts >> i & 1) == 0) r += (r.isEmpty() ? "" : " e ") + PART[i];
        return DINO[k] + ": falta " + r;
    }

    void dropParts(int m, int x, int y, int z) {
        for (int i = 0; i < 3; i++) if ((m >> 4 >> i & 1) != 0) g.spawnDrop(Items.FOSSIL + (m >> 2 & 3) * 3 + i, 1, 0, x + 0.5, y + 0.6, z + 0.5);
    }
}
