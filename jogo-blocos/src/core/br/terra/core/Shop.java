package br.terra.core;

/** 4.4: lojinha (balcao que vende para os moradores) e museu de fosseis. */
public final class Shop {
    private static final int DAILY = 16;
    private final Game g;
    private float timer = 8, buyT;
    private Container from;
    private Mob buyer;
    private int slot;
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
    }

    void store() {
        g.extra.put("loja.dia", day);
        g.extra.put("loja.hoje", sold);
        g.extra.put("loja.total", total);
        g.extra.put("museu", museum);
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
            case Blocks.LANTERN: case Blocks.PAINTING: case Blocks.CHAIR: case Blocks.CAKE: case Blocks.GIFT: case Blocks.BOOKSHELF: return 1;
            case Blocks.GLASS: case Blocks.TORCH: case Blocks.CRYSTAL_V: case Blocks.CRYSTAL_B: return 6;
        }
        return Blocks.isWool(id) ? 4 : 0;
    }

    void tick(float dt) {
        if (g.parkour || g.inAbyss()) return;
        if (from != null) {
            buyT -= dt;
            if (buyT <= 0) sell();
            return;
        }
        timer -= dt;
        if (timer > 0) return;
        timer = 14;
        if (g.isNight()) return;
        if (day != g.day()) {
            day = g.day();
            sold = 0;
        }
        if (sold >= DAILY) return;
        for (Container ct : g.containers.values()) {
            if (ct.type != Blocks.TILL || !g.world.loaded(ct.x, ct.z)) continue;
            int n = 0, s = -1;
            for (int i = 0; i < ct.inv.size(); i++) {
                int q = price(ct.inv.id[i]);
                if (q > 0 && ct.inv.count[i] >= q && g.random() * ++n < 1) s = i;
            }
            if (s < 0) continue;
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
            from = ct;
            buyer = best;
            slot = s;
            buyT = 7;
            best.bellTime = 11;
            best.bellX = ct.x + 0.5;
            best.bellZ = ct.z + 0.5;
            return;
        }
    }

    private void sell() {
        Container ct = from;
        from = null;
        if (g.world.get(ct.x, ct.y, ct.z) != Blocks.TILL) return;
        int id = ct.inv.id[slot], q = price(id);
        if (q == 0 || ct.inv.count[slot] < q) return;
        for (int i = 0; i < q; i++) ct.inv.takeOne(slot);
        if (ct.inv.add(Items.EMERALD, 1) > 0) g.spawnDrop(Items.EMERALD, 1, 0, ct.x + 0.5, ct.y + 1.2, ct.z + 0.5);
        sold++;
        total++;
        String who = buyer.name.isEmpty() ? "Um morador" : buyer.name;
        g.sayAll(who + " comprou " + q + " " + Items.name(id) + " na lojinha: +1 esmeralda");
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
