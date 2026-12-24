package br.terra.core;

/** Itens que nao sao blocos: materiais, comida, ferramentas, armaduras. */
public final class Items {
    public static final int STICK = 100, COAL = 101, IRON_BAR = 102, GOLD_BAR = 103, DIAMOND = 104, FLINT = 105,
            LEATHER = 106, SEEDS = 107, WHEAT_ITEM = 108, BREAD = 109, MEAT_RAW = 110, MEAT_COOKED = 111,
            APPLE = 112, GOLDEN_APPLE = 113, BOW = 114, ARROW = 115, HOE = 116,
            FEATHER = 117, FISHING_ROD = 118, FISH_RAW = 119, FISH_COOKED = 152,
            BUCKET = 153, BUCKET_WATER = 154, BUCKET_LAVA = 155, SHIELD = 156, SHEARS = 157, BOAT = 158,
            EMERALD = 159, COMPASS = 160, MAP = 161, BONE = 162, TOTEM = 163,
            COPPER_BAR = 164, SADDLE = 173, STRING = 174, INK = 175, HONEY = 176, BUCKET_MILK = 177,
            RAW_IRON = 178, RAW_GOLD = 179, RAW_COPPER = 180, GOLD_NUGGET = 189, CLOCK = 190,
            MINECART = 191, CARROT = 192, GOLDEN_CARROT = 193, MELON_SLICE = 194, MELON_SEEDS = 195,
            GLISTERING_MELON = 196, RABBIT_FOOT = 197, SUGAR = 198, BOTTLE = 199, BOTTLE_WATER = 200,
            POTION_HEAL = 201, POTION_NIGHT = 202, POTION_JUMP = 203, POTION_SPEED = 204,
            CLAY_BALL = 205, BRICK_ITEM = 206, SALMON_RAW = 207, SALMON_COOKED = 208, PUFFERFISH = 209,
            EMBER_CRYSTAL = 210, IGNITER = 211, MUSHROOM = 212;
    /** 2.8: ferramentas de ouro GOLD_TOOL + tipo e armaduras GOLD_ARMOR + peca. */
    public static final int GOLD_TOOL = 181, GOLD_ARMOR = 185;
    /** 2.7: ferramentas de cobre COPPER_TOOL + tipo (0 picareta .. 3 pa) e armaduras COPPER_ARMOR + peca. */
    public static final int COPPER_TOOL = 165, COPPER_ARMOR = 169;
    /** Ferramentas: TOOL_BASE + tipo*4 + (nivel-1). Tipos: 0 picareta, 1 machado, 2 espada, 3 pa. */
    public static final int TOOL_BASE = 120;
    /** Armaduras: ARMOR_BASE + material*4 + peca. Material: 0 couro, 1 ferro, 2 diamante. Peca: 0 capacete .. 3 botas. */
    public static final int ARMOR_BASE = 140;
    public static final int ARMOR_LAST = 151;
    public static final int LAST = 212;

    public static boolean isPotion(int id) { return id >= POTION_HEAL && id <= POTION_SPEED; }

    /** Ultima ferramenta valida: 4 tipos x 4 niveis. Os ids 136..139 nao existem. */
    public static final int TOOL_LAST = TOOL_BASE + 15;

    public static boolean isTool(int id) { return (id >= TOOL_BASE && id <= TOOL_LAST) || isCopperTool(id) || isGoldTool(id); }

    public static boolean isGoldTool(int id) { return id >= GOLD_TOOL && id < GOLD_TOOL + 4; }

    public static boolean isGoldArmor(int id) { return id >= GOLD_ARMOR && id < GOLD_ARMOR + 4; }

    /** Itens de ouro: encantam pela metade do custo (o ouro aceita melhor o encanto). */
    public static boolean isGold(int id) { return isGoldTool(id) || isGoldArmor(id); }

    public static boolean isCopperTool(int id) { return id >= COPPER_TOOL && id < COPPER_TOOL + 4; }

    public static boolean isCopperArmor(int id) { return id >= COPPER_ARMOR && id < COPPER_ARMOR + 4; }

    public static int tool(int type, int tier) { return TOOL_BASE + type * 4 + (tier - 1); }

    public static int armor(int material, int piece) { return ARMOR_BASE + material * 4 + piece; }

    public static boolean valid(int id) {
        return isBlock(id) || (id >= STICK && id <= FISH_RAW) || (id >= FISH_COOKED && id <= LAST)
                || isTool(id) || isArmor(id);
    }

    public static boolean isBlock(int id) { return id > 0 && id < Blocks.COUNT && Blocks.NAME[id] != null; }

    public static boolean placeable(int id) {
        return isBlock(id) && id != Blocks.WATER && id != Blocks.LAVA && id != Blocks.WHEAT && id != Blocks.FARMLAND
                && id != Blocks.SPAWNER && id != Blocks.CARROTS && id != Blocks.MELON_STEM && id != Blocks.FIRE
                && id != Blocks.PISTON_HEAD && id != Blocks.PORTAL;
    }

    private static final String[] TOOL_TYPE = {"Picareta", "Machado", "Espada", "Pá"};
    private static final String[] TIER = {"de madeira", "de pedra", "de ferro", "de diamante"};
    private static final String[] PIECE = {"Capacete", "Peitoral", "Calças", "Botas"};
    private static final String[] MAT = {"de couro", "de ferro", "de diamante"};

    public static String name(int id) {
        if (id <= 0) return "Mão vazia";
        if (isBlock(id)) return Blocks.NAME[id];
        if (isCopperTool(id)) return TOOL_TYPE[id - COPPER_TOOL] + " de cobre";
        if (isCopperArmor(id)) return PIECE[id - COPPER_ARMOR] + " de cobre";
        if (isGoldTool(id)) return TOOL_TYPE[id - GOLD_TOOL] + " de ouro";
        if (isGoldArmor(id)) return PIECE[id - GOLD_ARMOR] + " de ouro";
        if (id >= TOOL_BASE && id < ARMOR_BASE) {
            if (!isTool(id)) return "?";
            int k = id - TOOL_BASE;
            return TOOL_TYPE[k / 4] + " " + TIER[k % 4];
        }
        if (id >= ARMOR_BASE && id <= ARMOR_LAST) {
            int k = id - ARMOR_BASE;
            return PIECE[k % 4] + " " + MAT[k / 4];
        }
        switch (id) {
            case STICK: return "Graveto";
            case COAL: return "Carvão";
            case IRON_BAR: return "Barra de ferro";
            case GOLD_BAR: return "Barra de ouro";
            case DIAMOND: return "Diamante";
            case FLINT: return "Pederneira";
            case LEATHER: return "Couro";
            case SEEDS: return "Sementes";
            case WHEAT_ITEM: return "Trigo";
            case BREAD: return "Pão";
            case MEAT_RAW: return "Carne crua";
            case MEAT_COOKED: return "Carne assada";
            case APPLE: return "Maçã";
            case GOLDEN_APPLE: return "Maçã dourada";
            case BOW: return "Arco";
            case ARROW: return "Flecha";
            case HOE: return "Enxada";
            case FEATHER: return "Pena";
            case FISHING_ROD: return "Vara de pescar";
            case FISH_RAW: return "Peixe cru";
            case FISH_COOKED: return "Peixe assado";
            case BUCKET: return "Balde";
            case BUCKET_WATER: return "Balde de água";
            case BUCKET_LAVA: return "Balde de lava";
            case SHIELD: return "Escudo";
            case SHEARS: return "Tesoura";
            case BOAT: return "Barco";
            case EMERALD: return "Esmeralda";
            case COMPASS: return "Bússola";
            case MAP: return "Mapa";
            case BONE: return "Osso";
            case TOTEM: return "Totem do Guardião";
            case COPPER_BAR: return "Barra de cobre";
            case SADDLE: return "Sela";
            case STRING: return "Linha";
            case INK: return "Tinta de lula";
            case HONEY: return "Mel";
            case BUCKET_MILK: return "Balde de leite";
            case RAW_IRON: return "Ferro bruto";
            case RAW_GOLD: return "Ouro bruto";
            case RAW_COPPER: return "Cobre bruto";
            case GOLD_NUGGET: return "Pepita de ouro";
            case CLOCK: return "Relógio";
            case MINECART: return "Vagonete";
            case CARROT: return "Cenoura";
            case MUSHROOM: return "Cogumelo";
            case GOLDEN_CARROT: return "Cenoura dourada";
            case MELON_SLICE: return "Fatia de melancia";
            case MELON_SEEDS: return "Sementes de melancia";
            case GLISTERING_MELON: return "Melancia reluzente";
            case RABBIT_FOOT: return "Pé de coelho";
            case SUGAR: return "Açúcar";
            case BOTTLE: return "Frasco de vidro";
            case BOTTLE_WATER: return "Frasco de água";
            case POTION_HEAL: return "Poção de cura";
            case POTION_NIGHT: return "Poção de visão noturna";
            case POTION_JUMP: return "Poção de salto";
            case POTION_SPEED: return "Poção de velocidade";
            case CLAY_BALL: return "Bola de argila";
            case BRICK_ITEM: return "Tijolo";
            case SALMON_RAW: return "Salmão cru";
            case SALMON_COOKED: return "Salmão assado";
            case PUFFERFISH: return "Baiacu";
            case EMBER_CRYSTAL: return "Cristal de brasa";
            case IGNITER: return "Acendedor de portal";
        }
        return "?";
    }

    public static int icon(int id) {
        if (isBlock(id)) {
            if (id == Blocks.DOOR) return Tex.I_DOOR;
            if (id == Blocks.IRON_DOOR) return Tex.I_IRON_DOOR;
            if (id == Blocks.LEVER) return Tex.I_LEVER;
            if (id == Blocks.WIRE) return Tex.I_WIRE;
            if (id == Blocks.PISTON) return Tex.PISTON_FRONT;
            if (id == Blocks.BED) return Tex.I_BED;
            if (id == Blocks.TORCH) return Tex.TORCH;
            if (id == Blocks.LADDER) return Tex.LADDER;
            if (id == Blocks.SIGN) return Tex.I_SIGN;
            if (id == Blocks.ENCHANT_TABLE) return Tex.ENCH_SIDE;
            if (id == Blocks.RAIL) return Tex.RAIL_NS;
            if (id == Blocks.POWERED_RAIL) return Tex.PRAIL_NS;
            if (id == Blocks.BREWING_STAND) return Tex.I_BREW;
            if (id == Blocks.FENCE) return Tex.I_FENCE;
            if (id == Blocks.FENCE_GATE) return Tex.I_GATE;
            if (id == Blocks.LANTERN) return Tex.I_LANTERN;
            if (id == Blocks.BELL) return Tex.I_BELL;
            if (id == Blocks.FLOWER_POT) return Tex.I_POT;
            if (id == Blocks.ANVIL) return Tex.I_ANVIL;
            if (Blocks.SHAPE[id] == Blocks.S_CROSS) return Blocks.TOP[id];
            if (Blocks.FRONT[id] >= 0) return Blocks.FRONT[id];
            return Blocks.SIDE[id];
        }
        if (isCopperTool(id)) return Tex.I_COPPER_TOOLS + (id - COPPER_TOOL);
        if (isCopperArmor(id)) return Tex.I_COPPER_ARMOR + (id - COPPER_ARMOR);
        if (isGoldTool(id)) return Tex.I_GOLD_TOOLS + (id - GOLD_TOOL);
        if (isGoldArmor(id)) return Tex.I_GOLD_ARMOR + (id - GOLD_ARMOR);
        if (id >= TOOL_BASE && id < ARMOR_BASE) return isTool(id) ? Tex.I_TOOLS + (id - TOOL_BASE) : Tex.I_STICK;
        if (id >= ARMOR_BASE && id <= ARMOR_LAST) return Tex.I_ARMOR + (id - ARMOR_BASE);
        switch (id) {
            case STICK: return Tex.I_STICK;
            case COAL: return Tex.I_COAL;
            case IRON_BAR: return Tex.I_IRON_BAR;
            case GOLD_BAR: return Tex.I_GOLD_BAR;
            case DIAMOND: return Tex.I_DIAMOND;
            case FLINT: return Tex.I_FLINT;
            case LEATHER: return Tex.I_LEATHER;
            case SEEDS: return Tex.I_SEEDS;
            case WHEAT_ITEM: return Tex.I_WHEAT;
            case BREAD: return Tex.I_BREAD;
            case MEAT_RAW: return Tex.I_MEAT_RAW;
            case MEAT_COOKED: return Tex.I_MEAT_COOKED;
            case APPLE: return Tex.I_APPLE;
            case GOLDEN_APPLE: return Tex.I_GOLDEN_APPLE;
            case BOW: return Tex.I_BOW;
            case ARROW: return Tex.I_ARROW;
            case HOE: return Tex.I_HOE;
            case FEATHER: return Tex.I_FEATHER;
            case FISHING_ROD: return Tex.I_ROD;
            case FISH_RAW: return Tex.I_FISH_RAW;
            case FISH_COOKED: return Tex.I_FISH_COOKED;
            case BUCKET: return Tex.I_BUCKET;
            case BUCKET_WATER: return Tex.I_BUCKET_WATER;
            case BUCKET_LAVA: return Tex.I_BUCKET_LAVA;
            case SHIELD: return Tex.I_SHIELD;
            case SHEARS: return Tex.I_SHEARS;
            case BOAT: return Tex.I_BOAT;
            case EMERALD: return Tex.I_EMERALD;
            case COMPASS: return Tex.I_COMPASS;
            case MAP: return Tex.I_MAP;
            case BONE: return Tex.I_BONE;
            case TOTEM: return Tex.I_TOTEM;
            case COPPER_BAR: return Tex.I_COPPER_BAR;
            case SADDLE: return Tex.I_SADDLE;
            case STRING: return Tex.I_STRING;
            case INK: return Tex.I_INK;
            case HONEY: return Tex.I_HONEY;
            case BUCKET_MILK: return Tex.I_BUCKET_MILK;
            case RAW_IRON: return Tex.I_RAW_IRON;
            case RAW_GOLD: return Tex.I_RAW_GOLD;
            case RAW_COPPER: return Tex.I_RAW_COPPER;
            case GOLD_NUGGET: return Tex.I_GOLD_NUGGET;
            case CLOCK: return Tex.I_CLOCK;
            case MINECART: return Tex.I_MINECART;
            case CARROT: return Tex.I_CARROT;
            case MUSHROOM: return Tex.I_MUSHROOM;
            case GOLDEN_CARROT: return Tex.I_GOLDEN_CARROT;
            case MELON_SLICE: return Tex.I_MELON_SLICE;
            case MELON_SEEDS: return Tex.I_MELON_SEEDS;
            case GLISTERING_MELON: return Tex.I_GLIST_MELON;
            case RABBIT_FOOT: return Tex.I_RABBIT_FOOT;
            case SUGAR: return Tex.I_SUGAR;
            case BOTTLE: return Tex.I_BOTTLE;
            case BOTTLE_WATER: return Tex.I_BOTTLE_WATER;
            case POTION_HEAL: case POTION_NIGHT: case POTION_JUMP: case POTION_SPEED:
                return Tex.I_POTION0 + (id - POTION_HEAL);
            case CLAY_BALL: return Tex.I_CLAY_BALL;
            case BRICK_ITEM: return Tex.I_BRICK;
            case SALMON_RAW: return Tex.I_SALMON_RAW;
            case SALMON_COOKED: return Tex.I_SALMON_COOKED;
            case PUFFERFISH: return Tex.I_PUFFER;
            case EMBER_CRYSTAL: return Tex.I_EMBER;
            case IGNITER: return Tex.I_IGNITER;
        }
        return Tex.WHITE;
    }

    public static int maxStack(int id) {
        if (toolType(id) != Blocks.TOOL_NONE || isArmor(id) || id == BOW || id == HOE || id == FISHING_ROD
                || id == SHIELD || id == SHEARS || id == BUCKET_WATER || id == BUCKET_LAVA || id == BOAT
                || id == COMPASS || id == MAP || id == TOTEM || id == SADDLE || id == BUCKET_MILK || id == CLOCK || id == MINECART || id == IGNITER || isPotion(id)) return 1;
        if (id == BOTTLE || id == BOTTLE_WATER) return 16;
        if (id == BUCKET || id == Blocks.SIGN) return 16;
        if (id == Blocks.DOOR || id == Blocks.IRON_DOOR || id == Blocks.BED) return 16;
        return 64;
    }

    public static int toolType(int id) {
        if (!isTool(id)) return Blocks.TOOL_NONE;
        switch (isCopperTool(id) ? id - COPPER_TOOL : isGoldTool(id) ? id - GOLD_TOOL : (id - TOOL_BASE) / 4) {
            case 0: return Blocks.TOOL_PICK;
            case 1: return Blocks.TOOL_AXE;
            case 2: return Blocks.TOOL_SWORD;
            default: return Blocks.TOOL_SHOVEL;
        }
    }

    /** 1 madeira, 2 pedra, 3 ferro, 4 diamante. */
    public static int toolTier(int id) {
        if (toolType(id) == Blocks.TOOL_NONE) return 0;
        if (isCopperTool(id)) return 2; // coleta como pedra, mas e mais rapido e dura mais
        if (isGoldTool(id)) return 1; // coleta como madeira, mas e a mais rapida de todas
        return (id - TOOL_BASE) % 4 + 1;
    }

    public static int maxDurability(int id) {
        if (id == BOW) return 200;
        if (id == HOE) return 100;
        if (id == FISHING_ROD) return 64;
        if (id == SHIELD) return 336;
        if (id == SHEARS) return 238;
        if (isCopperTool(id)) return 190;
        if (isGoldTool(id)) return 33; // gasta muito rapido
        switch (toolTier(id)) {
            case 1: return 60;
            case 2: return 132;
            case 3: return 250;
            case 4: return 1561;
        }
        return 0;
    }

    public static boolean isArmor(int id) { return (id >= ARMOR_BASE && id <= ARMOR_LAST) || isCopperArmor(id) || isGoldArmor(id); }

    public static int armorPiece(int id) {
        if (isGoldArmor(id)) return id - GOLD_ARMOR;
        return isCopperArmor(id) ? id - COPPER_ARMOR : (id - ARMOR_BASE) % 4;
    }

    public static int armorPoints(int id) {
        if (!isArmor(id)) return 0;
        if (isCopperArmor(id)) return new int[]{2, 5, 4, 1}[armorPiece(id)];
        if (isGoldArmor(id)) return new int[]{2, 5, 3, 1}[armorPiece(id)];
        int m = (id - ARMOR_BASE) / 4, p = armorPiece(id);
        int[][] pts = {{1, 3, 2, 1}, {2, 6, 5, 2}, {3, 8, 6, 3}};
        return pts[m][p];
    }

    public static int food(int id) {
        switch (id) {
            case APPLE: return 4;
            case MEAT_RAW: return 3;
            case MEAT_COOKED: return 8;
            case BREAD: return 5;
            case GOLDEN_APPLE: return 6;
            case FISH_RAW: return 2;
            case FISH_COOKED: return 6;
            case HONEY: return 6;
            case BUCKET_MILK: return 6;
            case CARROT: return 3;
            case MUSHROOM: return 3;
            case GOLDEN_CARROT: return 8;
            case MELON_SLICE: return 2;
            case SALMON_RAW: return 2;
            case SALMON_COOKED: return 7;
            case PUFFERFISH: return 1;
        }
        return 0;
    }

    public static float damage(int id) {
        int t = toolType(id);
        float tier = isCopperTool(id) ? 2.5f : toolTier(id);
        if (t == Blocks.TOOL_SWORD) return 3 + tier * 1.5f;
        if (t == Blocks.TOOL_AXE) return 2 + tier;
        if (t == Blocks.TOOL_PICK) return 1.5f + tier * 0.5f;
        if (t == Blocks.TOOL_SHOVEL) return 1.5f + tier * 0.4f;
        return 1.5f;
    }

    /** Itens que o botao "usar" aciona (alem de colocar blocos). */
    public static boolean usable(int id) {
        return food(id) > 0 || id == BOW || id == HOE || id == SEEDS || id == FISHING_ROD || isArmor(id)
                || id == BUCKET || id == BUCKET_WATER || id == BUCKET_LAVA || id == BOAT || id == BONE || id == TOTEM
                || id == SHEARS || id == SADDLE;
    }

    /** Pode receber encantamento (nivel 1..3). */
    public static boolean enchantable(int id) {
        return isTool(id) || isArmor(id) || id == BOW || id == SHIELD || id == FISHING_ROD;
    }

    /** O que o encantamento faz, para mostrar na mesa. */
    public static String enchantEffect(int id) {
        int t = toolType(id);
        if (t == Blocks.TOOL_SWORD) return "mais dano";
        if (t == Blocks.TOOL_AXE) return "corta mais rápido e mais dano";
        if (t != Blocks.TOOL_NONE) return "quebra mais rápido";
        if (isArmor(id)) return "mais proteção";
        if (id == BOW) return "flechas mais fortes";
        return "dura mais";
    }

    private Items() {}
}
