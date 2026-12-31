package br.terra.core;

/** Bloco com conteudo: bau (27 espacos) ou fornalha (entrada, combustivel, saida). */
public final class Container {
    public static final int IN = 0, FUEL = 1, OUT = 2;
    public final int x, y, z, type;
    public final Inventory inv;
    /** Fornalha: segundos de fogo restantes, total da ultima queima e progresso do item atual (0..1). */
    public float burn, burnMax, cook;

    public Container(int type, int x, int y, int z) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        int n = chest() ? 27 : type == Blocks.ITEM_FRAME || type == Blocks.GIFT ? 1 : type == Blocks.AQUARIUM ? 6 : type == Blocks.ARMOR_STAND ? 4 : 3;
        inv = new Inventory(n, n);
    }

    /** Bau ou armario: 27 espacos. */
    public boolean chest() { return Blocks.chestLike(type); }

    public static final float COOK_TIME = 5f;

    /** Resultado da fundicao, ou 0 se o item nao funde. */
    public static int smelt(int item) {
        // ferramentas e armaduras de ouro gastas viram pepita
        if (Items.isGold(item)) return Items.GOLD_NUGGET;
        switch (item) {
            case Blocks.IRON_ORE: return Items.IRON_BAR;
            case Blocks.GOLD_ORE: return Items.GOLD_BAR;
            case Blocks.COPPER_ORE: return Items.COPPER_BAR;
            case Items.RAW_IRON: return Items.IRON_BAR;
            case Items.RAW_GOLD: return Items.GOLD_BAR;
            case Items.RAW_COPPER: return Items.COPPER_BAR;
            case Blocks.SAND: return Blocks.GLASS;
            case Items.MEAT_RAW: return Items.MEAT_COOKED;
            case Items.FISH_RAW: return Items.FISH_COOKED;
            case Items.POTATO: return Items.POTATO_BAKED;
            case Items.CORN_COB: return Items.CORN_ROASTED;
            case Items.CRAB_RAW: return Items.CRAB_COOKED;
            case Items.EGG: return Items.FRIED_EGG;
            case Items.SALMON_RAW: return Items.SALMON_COOKED;
            case Items.CLAY_BALL: return Items.BRICK_ITEM;
            case Blocks.CLAY: return Blocks.TERRACOTTA;
            case Blocks.CACTUS: return Blocks.GREEN;
            case Blocks.COBBLE: return Blocks.STONE;
            case Blocks.LOG: return Items.COAL;
            case Blocks.DIAMOND_ORE: return Items.DIAMOND;
            case Blocks.COAL_ORE: return Items.COAL;
        }
        return 0;
    }

    /** Segundos de fogo que o item fornece, ou 0. */
    public static float fuel(int item) {
        switch (item) {
            case Items.COAL: return 40;
            case Items.EMBER_CRYSTAL: return 160;
            case Blocks.LOG: return 15;
            case Blocks.PLANKS: return 15;
            case Items.STICK: return 5;
            case Blocks.SLAB_WOOD: return 7;
            case Blocks.STAIRS_WOOD: return 15;
            case Blocks.LADDER: return 7;
        }
        return 0;
    }

    /** Avanca a fornalha; devolve true se o estado aceso/apagado mudou. */
    public boolean tick(float dt) {
        if (!Blocks.oven(type)) return false;
        boolean wasLit = burn > 0;
        int in = inv.id[IN];
        int res = smelt(in);
        boolean canCook = res != 0 && inv.count[IN] > 0
                && (inv.id[OUT] == 0 || (inv.id[OUT] == res && inv.count[OUT] < Items.maxStack(res)));
        if (burn > 0) burn -= dt;
        if (burn <= 0 && canCook) {
            float f = fuel(inv.id[FUEL]);
            if (f > 0) {
                burn = burnMax = f;
                inv.takeOne(FUEL);
            }
        }
        if (burn > 0 && canCook) {
            cook += dt / COOK_TIME;
            if (cook >= 1) {
                cook = 0;
                inv.takeOne(IN);
                if (inv.id[OUT] == 0) {
                    inv.id[OUT] = res;
                    inv.count[OUT] = 1;
                } else inv.count[OUT]++;
            }
        } else if (!canCook || burn <= 0) {
            cook = Math.max(0, cook - dt / COOK_TIME);
        }
        if (burn < 0) burn = 0;
        return wasLit != (burn > 0);
    }
}
