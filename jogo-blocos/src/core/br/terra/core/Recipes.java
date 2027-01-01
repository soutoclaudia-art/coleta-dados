package br.terra.core;

/** Receitas de criacao (Sobrevivencia). A maioria exige estar perto de uma bancada. */
public final class Recipes {
    public static final class Recipe {
        public final int out, outCount;
        public final int[] in, inCount;
        public final boolean needsTable;

        Recipe(boolean table, int out, int outCount, int... pairs) {
            this.needsTable = table;
            this.out = out;
            this.outCount = outCount;
            in = new int[pairs.length / 2];
            inCount = new int[pairs.length / 2];
            for (int i = 0; i < in.length; i++) {
                in[i] = pairs[i * 2];
                inCount[i] = pairs[i * 2 + 1];
            }
        }

        public boolean can(Inventory inv) {
            for (int i = 0; i < in.length; i++) if (inv.total(in[i]) < inCount[i]) return false;
            return true;
        }

        public String ingredients() {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < in.length; i++) {
                if (i > 0) sb.append(" + ");
                sb.append(inCount[i]).append(' ').append(Items.name(in[i]));
            }
            return sb.toString();
        }
    }

    /** Tinta de cada cor (mesma ordem da la): pares item, quantidade. */
    private static final int[][] DYE = {
            {Items.BONE, 1}, {Blocks.FLOWER_RED, 1}, {Blocks.FLOWER_RED, 1, Blocks.FLOWER_YELLOW, 1}, {Blocks.FLOWER_YELLOW, 1},
            {Blocks.CACTUS, 1}, {Blocks.FLOWER_BLUE, 1}, {Blocks.FLOWER_RED, 1, Blocks.FLOWER_BLUE, 1}, {Items.COAL, 1}};

    /** 8 blocos base + tinta = 8 blocos coloridos. */
    private static Recipe dyed(int out, int base, int[] dye) {
        int[] p = new int[2 + dye.length];
        p[0] = base;
        p[1] = 8;
        System.arraycopy(dye, 0, p, 2, dye.length);
        return new Recipe(true, out, 8, p);
    }

    public static final Recipe[] ALL = build();

    private static Recipe[] build() {
        java.util.ArrayList<Recipe> l = new java.util.ArrayList<Recipe>();
        // sem bancada
        l.add(new Recipe(false, Blocks.PLANKS, 4, Blocks.LOG, 1));
        l.add(new Recipe(false, Blocks.PLANKS, 4, Blocks.BIRCH_LOG, 1));
        l.add(new Recipe(false, Items.STICK, 4, Blocks.PLANKS, 2));
        l.add(new Recipe(false, Blocks.TABLE, 1, Blocks.PLANKS, 4));
        l.add(new Recipe(false, Blocks.TORCH, 4, Items.COAL, 1, Items.STICK, 1));
        // blocos uteis
        l.add(new Recipe(true, Blocks.FURNACE, 1, Blocks.COBBLE, 8));
        l.add(new Recipe(true, Blocks.CHEST, 1, Blocks.PLANKS, 8));
        l.add(new Recipe(true, Blocks.BED, 1, Blocks.PLANKS, 3, Items.LEATHER, 2));
        l.add(new Recipe(true, Blocks.DOOR, 2, Blocks.PLANKS, 6));
        l.add(new Recipe(true, Blocks.LADDER, 3, Items.STICK, 5));
        l.add(new Recipe(true, Blocks.STAIRS_WOOD, 4, Blocks.PLANKS, 6));
        l.add(new Recipe(true, Blocks.STAIRS_STONE, 4, Blocks.COBBLE, 6));
        l.add(new Recipe(true, Blocks.SLAB_WOOD, 6, Blocks.PLANKS, 3));
        l.add(new Recipe(true, Blocks.SLAB_STONE, 6, Blocks.STONE_BRICK, 3));
        // ferramentas: picareta, machado, espada, pa x madeira, pedra, ferro, diamante
        int[] mats = {Blocks.PLANKS, Blocks.COBBLE, Items.IRON_BAR, Items.DIAMOND};
        int[][] cost = {{3, 2}, {3, 2}, {2, 1}, {1, 2}};
        for (int tier = 1; tier <= 4; tier++)
            for (int t = 0; t < 4; t++)
                l.add(new Recipe(true, Items.tool(t, tier), 1, mats[tier - 1], cost[t][0], Items.STICK, cost[t][1]));
        l.add(new Recipe(true, Items.HOE, 1, Blocks.PLANKS, 2, Items.STICK, 2));
        l.add(new Recipe(true, Items.BOW, 1, Items.STICK, 3, Items.LEATHER, 2));
        l.add(new Recipe(true, Items.ARROW, 4, Items.STICK, 1, Items.FLINT, 1));
        l.add(new Recipe(true, Items.ARROW, 6, Items.STICK, 1, Items.FLINT, 1, Items.FEATHER, 1));
        l.add(new Recipe(true, Items.FISHING_ROD, 1, Items.STICK, 3, Items.SEEDS, 2));
        // armaduras
        int[] amats = {Items.LEATHER, Items.IRON_BAR, Items.DIAMOND};
        int[] acost = {5, 8, 7, 4};
        for (int m = 0; m < 3; m++)
            for (int pc = 0; pc < 4; pc++) l.add(new Recipe(true, Items.armor(m, pc), 1, amats[m], acost[pc]));
        // comida
        l.add(new Recipe(true, Items.BREAD, 1, Items.WHEAT_ITEM, 3));
        l.add(new Recipe(true, Items.GOLDEN_APPLE, 1, Items.APPLE, 1, Items.GOLD_BAR, 4));
        // construcao
        l.add(new Recipe(true, Blocks.STONE_BRICK, 4, Blocks.COBBLE, 4));
        l.add(new Recipe(true, Blocks.BRICK, 4, Blocks.DIRT, 2, Blocks.SAND, 2, Items.COAL, 1));
        l.add(new Recipe(true, Blocks.LAMP, 2, Blocks.GLASS, 1, Items.COAL, 1));
        l.add(new Recipe(true, Blocks.GOLD_BLOCK, 1, Items.GOLD_BAR, 9));
        l.add(new Recipe(true, Blocks.DIAMOND_BLOCK, 1, Items.DIAMOND, 9));
        l.add(new Recipe(true, Items.GOLD_BAR, 9, Blocks.GOLD_BLOCK, 1));
        l.add(new Recipe(true, Items.DIAMOND, 9, Blocks.DIAMOND_BLOCK, 1));
        // 2.6: balde, escudo, tesoura, barco, bussola, mapa, placa, mesa de encantamento, totem
        l.add(new Recipe(true, Items.BUCKET, 1, Items.IRON_BAR, 3));
        l.add(new Recipe(true, Items.SHIELD, 1, Blocks.PLANKS, 6, Items.IRON_BAR, 1));
        l.add(new Recipe(true, Items.SHEARS, 1, Items.IRON_BAR, 2));
        l.add(new Recipe(true, Items.BOAT, 1, Blocks.PLANKS, 5));
        l.add(new Recipe(true, Items.COMPASS, 1, Items.IRON_BAR, 4, Items.COAL, 1));
        l.add(new Recipe(true, Items.MAP, 1, Items.LEATHER, 2, Items.COMPASS, 1));
        l.add(new Recipe(true, Blocks.SIGN, 3, Blocks.PLANKS, 6, Items.STICK, 1));
        l.add(new Recipe(true, Blocks.ENCHANT_TABLE, 1, Items.DIAMOND, 2, Blocks.COBBLE, 4, Items.LEATHER, 1));
        l.add(new Recipe(true, Items.TOTEM, 1, Blocks.GOLD_BLOCK, 1, Items.DIAMOND, 2, Items.EMERALD, 2));
        l.add(new Recipe(true, Blocks.BED, 1, Blocks.PLANKS, 3, Blocks.WOOL, 3));
        // 2.7: cobre, sela, arenito, la preta com tinta
        for (int t = 0; t < 4; t++)
            l.add(new Recipe(true, Items.COPPER_TOOL + t, 1, Items.COPPER_BAR, cost[t][0], Items.STICK, cost[t][1]));
        for (int pc = 0; pc < 4; pc++) l.add(new Recipe(true, Items.COPPER_ARMOR + pc, 1, Items.COPPER_BAR, acost[pc]));
        l.add(new Recipe(true, Blocks.COPPER_BLOCK, 1, Items.COPPER_BAR, 9));
        l.add(new Recipe(true, Items.COPPER_BAR, 9, Blocks.COPPER_BLOCK, 1));
        // 2.8: ouro
        for (int t = 0; t < 4; t++)
            l.add(new Recipe(true, Items.GOLD_TOOL + t, 1, Items.GOLD_BAR, cost[t][0], Items.STICK, cost[t][1]));
        for (int pc = 0; pc < 4; pc++) l.add(new Recipe(true, Items.GOLD_ARMOR + pc, 1, Items.GOLD_BAR, acost[pc]));
        l.add(new Recipe(true, Items.GOLD_NUGGET, 9, Items.GOLD_BAR, 1));
        l.add(new Recipe(true, Items.GOLD_BAR, 1, Items.GOLD_NUGGET, 9));
        l.add(new Recipe(true, Items.CLOCK, 1, Items.GOLD_BAR, 4, Items.COAL, 1));
        l.add(new Recipe(true, Items.GOLDEN_APPLE, 1, Items.APPLE, 1, Items.GOLD_NUGGET, 8));
        // 2.9: trilhos, plantacao e pocoes
        l.add(new Recipe(true, Blocks.RAIL, 16, Items.IRON_BAR, 6, Items.STICK, 1));
        l.add(new Recipe(true, Blocks.POWERED_RAIL, 6, Items.GOLD_BAR, 6, Items.STICK, 1, Items.COAL, 1));
        l.add(new Recipe(true, Items.MINECART, 1, Items.IRON_BAR, 5));
        l.add(new Recipe(true, Items.GOLDEN_CARROT, 1, Items.CARROT, 1, Items.GOLD_NUGGET, 8));
        l.add(new Recipe(true, Items.GLISTERING_MELON, 1, Items.MELON_SLICE, 1, Items.GOLD_NUGGET, 8));
        l.add(new Recipe(false, Items.MELON_SEEDS, 1, Items.MELON_SLICE, 1));
        l.add(new Recipe(true, Blocks.MELON, 1, Items.MELON_SLICE, 9));
        l.add(new Recipe(false, Items.SUGAR, 3, Items.HONEY, 1));
        l.add(new Recipe(true, Items.BOTTLE, 3, Blocks.GLASS, 3));
        l.add(new Recipe(true, Blocks.BREWING_STAND, 1, Items.IRON_BAR, 1, Blocks.COBBLE, 3));
        l.add(new Recipe(true, Items.SADDLE, 1, Items.LEATHER, 5, Items.IRON_BAR, 1, Items.STRING, 2));
        l.add(new Recipe(true, Items.SADDLE, 1, Items.LEATHER, 5, Items.COPPER_BAR, 2));
        l.add(new Recipe(true, Blocks.SANDSTONE, 1, Blocks.SAND, 4));
        l.add(new Recipe(true, Blocks.WOOL + 7, 1, Blocks.WOOL, 1, Items.INK, 1));
        l.add(new Recipe(true, Items.BOW, 1, Items.STICK, 3, Items.STRING, 3));
        l.add(new Recipe(true, Blocks.BEEHIVE, 1, Blocks.PLANKS, 6, Items.HONEY, 3));
        // tingir la: la branca + flor/carvao/cacto
        int W = Blocks.WOOL;
        l.add(new Recipe(true, W + 1, 1, W, 1, Blocks.FLOWER_RED, 1));
        l.add(new Recipe(true, W + 2, 2, W, 2, Blocks.FLOWER_RED, 1, Blocks.FLOWER_YELLOW, 1));
        l.add(new Recipe(true, W + 3, 1, W, 1, Blocks.FLOWER_YELLOW, 1));
        l.add(new Recipe(true, W + 4, 1, W, 1, Blocks.CACTUS, 1));
        l.add(new Recipe(true, W + 5, 1, W, 1, Blocks.FLOWER_BLUE, 1));
        l.add(new Recipe(true, W + 6, 2, W, 2, Blocks.FLOWER_RED, 1, Blocks.FLOWER_BLUE, 1));
        l.add(new Recipe(true, W + 7, 1, W, 1, Items.COAL, 1));
        // 3.0: construcao
        l.add(new Recipe(true, Blocks.FENCE, 3, Blocks.PLANKS, 4, Items.STICK, 2));
        l.add(new Recipe(true, Blocks.FENCE_GATE, 1, Blocks.PLANKS, 2, Items.STICK, 4));
        l.add(new Recipe(true, Blocks.BRICK, 1, Items.BRICK_ITEM, 4));
        l.add(new Recipe(true, Blocks.BOOKSHELF, 1, Blocks.PLANKS, 6, Items.LEATHER, 3));
        l.add(new Recipe(true, Blocks.LANTERN, 1, Items.IRON_BAR, 1, Blocks.TORCH, 1));
        l.add(new Recipe(true, Blocks.FLOWER_POT, 1, Items.BRICK_ITEM, 3));
        l.add(new Recipe(true, Blocks.ANVIL, 1, Items.IRON_BAR, 10));
        l.add(new Recipe(true, Blocks.BELL, 1, Items.GOLD_BAR, 4, Items.STICK, 1));
        // 3.4: mecanismos
        l.add(new Recipe(false, Blocks.LEVER, 1, Items.STICK, 1, Blocks.COBBLE, 1));
        l.add(new Recipe(false, Blocks.BUTTON, 1, Blocks.STONE, 1));
        l.add(new Recipe(true, Blocks.PLATE, 1, Blocks.STONE, 2));
        l.add(new Recipe(true, Blocks.WIRE, 8, Items.COPPER_BAR, 1));
        l.add(new Recipe(true, Blocks.IRON_DOOR, 1, Items.IRON_BAR, 6));
        l.add(new Recipe(true, Blocks.PISTON, 1, Blocks.PLANKS, 3, Blocks.COBBLE, 4, Items.IRON_BAR, 1, Blocks.WIRE, 1));
        l.add(new Recipe(true, Blocks.COLLECTOR, 1, Items.IRON_BAR, 5, Blocks.CHEST, 1));
        // 3.5: portal para o Abismo de Brasa
        l.add(new Recipe(true, Blocks.RUNESTONE, 2, Blocks.COBBLE, 4, Items.GOLD_BAR, 1));
        l.add(new Recipe(false, Items.IGNITER, 1, Items.IRON_BAR, 1, Items.COAL, 1));
        l.add(new Recipe(false, Blocks.GLOW_CRYSTAL, 1, Items.EMBER_CRYSTAL, 4));
        l.add(new Recipe(true, Blocks.BASALT, 4, Blocks.EMBERSTONE, 4));
        l.add(new Recipe(true, Blocks.CLAY, 1, Items.CLAY_BALL, 4));
        for (int i = 0; i < Blocks.WOOL_COLORS; i++) {
            int[] d = DYE[i];
            l.add(dyed(Blocks.GLASS_C + i, Blocks.GLASS, d));
            l.add(dyed(Blocks.TERRA_C + i, Blocks.TERRACOTTA, d));
            l.add(new Recipe(true, Blocks.CARPET + i, 3, Blocks.WOOL + i, 2));
        }
        // 3.6
        l.add(new Recipe(false, Items.SNOWBALL, 4, Blocks.SNOW, 1));
        l.add(new Recipe(false, Blocks.SNOW, 1, Items.SNOWBALL, 4));
        l.add(new Recipe(true, Items.GLIDER, 1, Items.LEATHER, 4, Items.STICK, 4, Items.STRING, 2));
        l.add(new Recipe(true, Blocks.PAINTING, 1, Items.STICK, 6, Blocks.WOOL, 1));
        l.add(new Recipe(true, Blocks.ITEM_FRAME, 1, Items.STICK, 6, Items.LEATHER, 1));
        l.add(new Recipe(true, Blocks.ARMOR_STAND, 1, Items.STICK, 6, Blocks.SLAB_STONE, 1));
        // 3.9
        l.add(new Recipe(true, Items.MASK, 1, Blocks.GLASS, 2, Items.LEATHER, 2));
        l.add(new Recipe(true, Items.FLIPPERS, 1, Items.LEATHER, 4, Blocks.KELP, 2));
        l.add(new Recipe(true, Blocks.CHAIR, 2, Blocks.PLANKS, 4, Items.STICK, 2));
        l.add(new Recipe(true, Blocks.DINING, 1, Blocks.PLANKS, 3, Items.STICK, 4));
        l.add(new Recipe(true, Blocks.WARDROBE, 1, Blocks.PLANKS, 10, Items.STICK, 2));
        // 4.0
        l.add(new Recipe(true, Items.PUMPKIN_SOUP, 1, Blocks.PUMPKIN, 1, Items.POTATO, 1, Items.CARROT, 1));
        l.add(new Recipe(true, Items.CORN_CAKE, 2, Items.CORN_COB, 3, Items.EGG, 1));
        l.add(new Recipe(false, Items.PUMPKIN_SEEDS, 4, Blocks.PUMPKIN, 1));
        l.add(new Recipe(false, Blocks.PUMPKIN_LAMP, 1, Blocks.PUMPKIN, 1, Blocks.TORCH, 1));
        l.add(new Recipe(true, Blocks.TRAPDOOR, 2, Blocks.PLANKS, 5));
        l.add(new Recipe(true, Blocks.STONE_WALL, 6, Blocks.COBBLE, 6));
        l.add(new Recipe(true, Items.LASSO, 1, Items.STRING, 4, Items.LEATHER, 1));
        l.add(new Recipe(true, Items.SPEAR, 1, Items.STICK, 3, Items.IRON_BAR, 2));
        l.add(new Recipe(true, Items.SPEAR_DIAMOND, 1, Items.STICK, 3, Items.DIAMOND, 2));
        l.add(new Recipe(true, Blocks.MUSIC_BOX, 1, Blocks.PLANKS, 6, Items.COPPER_BAR, 2, Items.STRING, 1));
        int[] fire = {Blocks.FLOWER_RED, Blocks.FLOWER_BLUE, Blocks.FLOWER_YELLOW, Blocks.CACTUS, Items.BONE};
        for (int i = 0; i < fire.length; i++)
            l.add(new Recipe(true, Items.FIREWORK + i, 3, Items.COAL, 1, Items.STICK, 1, fire[i], 1));
        // 4.1
        l.add(new Recipe(true, Blocks.SOFA, 1, Blocks.WOOL, 3, Blocks.PLANKS, 2));
        l.add(new Recipe(true, Blocks.FRIDGE, 1, Items.IRON_BAR, 4, Blocks.SNOW, 2));
        l.add(new Recipe(true, Blocks.STOVE, 1, Blocks.FURNACE, 1, Items.IRON_BAR, 2));
        l.add(new Recipe(true, Blocks.TV, 1, Blocks.GLASS, 2, Items.COPPER_BAR, 2, Blocks.PLANKS, 2));
        l.add(new Recipe(true, Blocks.SHADE, 1, Blocks.TORCH, 1, Blocks.WOOL, 1, Items.STICK, 1));
        l.add(new Recipe(true, Blocks.SINK, 1, Blocks.STONE, 3, Items.IRON_BAR, 1));
        l.add(new Recipe(true, Blocks.TUB, 1, Blocks.STONE, 6, Items.IRON_BAR, 1));
        l.add(new Recipe(true, Blocks.SHELF, 1, Blocks.PLANKS, 4, Items.STICK, 2));
        // 4.2
        l.add(new Recipe(true, Blocks.PLAQUE, 1, Blocks.PLANKS, 4, Items.STICK, 1));
        l.add(new Recipe(true, Blocks.CANVAS, 1, Items.STICK, 4, Blocks.WOOL, 1));
        l.add(new Recipe(true, Blocks.AQUARIUM, 1, Blocks.GLASS, 5, Blocks.SAND, 2, Blocks.PLANKS, 2));
        l.add(new Recipe(true, Blocks.BUNTING, 6, Blocks.WOOL, 1, Items.STICK, 2));
        l.add(new Recipe(true, Blocks.FAIRY, 6, Items.COPPER_BAR, 1, Blocks.TORCH, 2));
        l.add(new Recipe(true, Blocks.BONFIRE, 1, Blocks.LOG, 3, Items.COAL, 1));
        l.add(new Recipe(true, Blocks.CAKE, 1, Items.WHEAT_ITEM, 3, Items.EGG, 1, Items.APPLE, 1));
        l.add(new Recipe(true, Blocks.PARTY, 2, Blocks.WOOL, 1, Items.STICK, 1));
        l.add(new Recipe(true, Blocks.SNOWMAN, 1, Items.SNOWBALL, 6, Items.STICK, 2));
        l.add(new Recipe(true, Blocks.XMAS, 1, Blocks.SAPLING, 2, Blocks.TORCH, 1));
        l.add(new Recipe(true, Blocks.GIFT, 2, Blocks.WOOL, 1, Blocks.PLANKS, 2));
        l.add(new Recipe(true, Blocks.STALL, 1, Blocks.PLANKS, 6, Blocks.WOOL, 2, Items.STICK, 2));
        l.add(new Recipe(true, Items.BALLOON, 1, Blocks.WOOL, 6, Items.STRING, 3, Blocks.PLANKS, 4));
        l.add(new Recipe(true, Items.CAR, 1, Items.IRON_BAR, 4, Blocks.PLANKS, 4, Items.COAL, 2));
        l.add(new Recipe(true, Items.SUBMARINE, 1, Items.IRON_BAR, 6, Blocks.GLASS, 4, Items.COPPER_BAR, 2));
        l.add(new Recipe(true, Blocks.TRAMPOLINE, 1, Blocks.WOOL, 3, Items.IRON_BAR, 1, Items.STICK, 4));
        l.add(new Recipe(true, Blocks.SLIDE, 4, Blocks.PLANKS, 4, Items.IRON_BAR, 1));
        l.add(new Recipe(true, Blocks.ZIP_POST, 2, Blocks.LOG, 2, Items.STRING, 3, Items.IRON_BAR, 1));
        l.add(new Recipe(true, Blocks.WHEEL, 1, Blocks.PLANKS, 12, Items.IRON_BAR, 4, Blocks.WOOL, 4));
        l.add(new Recipe(true, Blocks.PIANO, 1, Blocks.PLANKS, 6, Items.STRING, 2, Items.COAL, 1));
        l.add(new Recipe(true, Blocks.DRUM, 1, Blocks.PLANKS, 3, Items.LEATHER, 2));
        l.add(new Recipe(true, Blocks.COOKPOT, 1, Items.IRON_BAR, 5));
        l.add(new Recipe(true, Blocks.TILL, 1, Blocks.PLANKS, 6, Blocks.CHEST, 1, Blocks.WOOL, 1));
        l.add(new Recipe(true, Blocks.PEDESTAL, 1, Blocks.STONE_BRICK, 4));
        l.add(new Recipe(true, Blocks.TROPHY_FAMILY, 1, Items.GOLD_BAR, 3, Blocks.PLANKS, 1));
        l.add(new Recipe(true, Blocks.COASTER, 1, Blocks.PLANKS, 6, Items.IRON_BAR, 4, Items.COPPER_BAR, 1));
        l.add(new Recipe(true, Blocks.COASTER_POST, 16, Blocks.PLANKS, 4, Items.IRON_BAR, 1));
        l.add(new Recipe(true, Blocks.BUMPER_BOX, 1, Blocks.PLANKS, 6, Items.IRON_BAR, 4, Blocks.WOOL, 2));
        l.add(new Recipe(true, Blocks.TARGET_STAND, 1, Blocks.PLANKS, 6, Blocks.WOOL, 2, Items.STICK, 2));
        l.add(new Recipe(true, Blocks.DONATION, 1, Blocks.PLANKS, 4, Items.COPPER_BAR, 1));
        // 3.7
        for (int i = 0; i < 3; i++) l.add(new Recipe(false, Blocks.CORAL_BLOCK + i, 1, Blocks.CORAL + i, 4));
        return l.toArray(new Recipe[0]);
    }

    /** 4.2: assuntos do livro de receitas. */
    public static final String[] CAT = {"Tudo", "Ferramentas", "Comida", "Casa", "Blocos", "Mecanismos"};

    public static int cat(int out) {
        if (out >= Items.STICK && !Items.isBlock(out)) {
            if (Items.food(out) > 0 || Items.isPotion(out) || out == Items.SUGAR || out == Items.BOTTLE || out == Items.PUMPKIN_SEEDS) return 2;
            if (out == Items.MINECART || out == Items.BALLOON || out == Items.CAR || out == Items.SUBMARINE || out == Items.IGNITER || Items.isFirework(out)) return 5;
            return 1;
        }
        if (out == Blocks.CAKE) return 2;
        if (Blocks.isMech(out) || Blocks.isRail(out) || out >= Blocks.TRAMPOLINE && out <= Blocks.WHEEL || out >= Blocks.COASTER && out <= Blocks.TARGET_STAND) return 5;
        int s = Blocks.SHAPE[out];
        if (Blocks.festive(out) || Blocks.isCarpet(out) || out == Blocks.TABLE || out == Blocks.CHEST || out == Blocks.MUSIC_BOX || out == Blocks.WARDROBE
                || out == Blocks.BOOKSHELF || out == Blocks.STOVE || out == Blocks.FURNACE || out == Blocks.LAMP || out == Blocks.PUMPKIN_LAMP
                || s != Blocks.S_CUBE && s != Blocks.S_SLAB && s != Blocks.S_STAIRS && s != Blocks.S_WALL && s != Blocks.S_FENCE && s != Blocks.S_GATE) return 3;
        return 4;
    }

    public static boolean craft(Recipe r, Inventory inv) {
        if (!r.can(inv)) return false;
        // garante espaco antes de consumir
        Inventory test = new Inventory();
        test.copyFrom(inv);
        for (int i = 0; i < r.in.length; i++) test.remove(r.in[i], r.inCount[i]);
        if (test.add(r.out, r.outCount) > 0) return false;
        inv.copyFrom(test);
        return true;
    }

    private Recipes() {}
}
