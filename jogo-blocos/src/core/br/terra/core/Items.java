package br.terra.core;

/** Itens que nao sao blocos (ferramentas, comida, materiais). */
public final class Items {
    public static final int STICK = 100, PICK_WOOD = 101, PICK_STONE = 102, PICK_IRON = 103,
            AXE_WOOD = 104, AXE_STONE = 105, AXE_IRON = 106,
            SWORD_WOOD = 107, SWORD_STONE = 108, SWORD_IRON = 109,
            COAL = 110, IRON_BAR = 111, MEAT_RAW = 112, MEAT_COOKED = 113, APPLE = 114;

    public static boolean isBlock(int id) { return id > 0 && id < Blocks.COUNT; }

    public static boolean placeable(int id) { return isBlock(id) && id != Blocks.WATER; }

    public static String name(int id) {
        if (id <= 0) return "Mão vazia";
        if (isBlock(id)) return Blocks.NAME[id];
        switch (id) {
            case STICK: return "Graveto";
            case PICK_WOOD: return "Picareta de madeira";
            case PICK_STONE: return "Picareta de pedra";
            case PICK_IRON: return "Picareta de ferro";
            case AXE_WOOD: return "Machado de madeira";
            case AXE_STONE: return "Machado de pedra";
            case AXE_IRON: return "Machado de ferro";
            case SWORD_WOOD: return "Espada de madeira";
            case SWORD_STONE: return "Espada de pedra";
            case SWORD_IRON: return "Espada de ferro";
            case COAL: return "Carvão";
            case IRON_BAR: return "Barra de ferro";
            case MEAT_RAW: return "Carne crua";
            case MEAT_COOKED: return "Carne assada";
            case APPLE: return "Maçã";
        }
        return "?";
    }

    public static int icon(int id) {
        if (isBlock(id)) return Blocks.SIDE[id];
        switch (id) {
            case STICK: return Tex.I_STICK;
            case PICK_WOOD: return Tex.I_PICK;
            case PICK_STONE: return Tex.I_PICK + 1;
            case PICK_IRON: return Tex.I_PICK + 2;
            case AXE_WOOD: return Tex.I_AXE;
            case AXE_STONE: return Tex.I_AXE + 1;
            case AXE_IRON: return Tex.I_AXE + 2;
            case SWORD_WOOD: return Tex.I_SWORD;
            case SWORD_STONE: return Tex.I_SWORD + 1;
            case SWORD_IRON: return Tex.I_SWORD + 2;
            case COAL: return Tex.I_COAL;
            case IRON_BAR: return Tex.I_IRON_BAR;
            case MEAT_RAW: return Tex.I_MEAT_RAW;
            case MEAT_COOKED: return Tex.I_MEAT_COOKED;
            case APPLE: return Tex.I_APPLE;
        }
        return Tex.WHITE;
    }

    public static int maxStack(int id) { return toolType(id) != Blocks.TOOL_NONE ? 1 : 64; }

    public static int toolType(int id) {
        if (id >= PICK_WOOD && id <= PICK_IRON) return Blocks.TOOL_PICK;
        if (id >= AXE_WOOD && id <= AXE_IRON) return Blocks.TOOL_AXE;
        if (id >= SWORD_WOOD && id <= SWORD_IRON) return Blocks.TOOL_SWORD;
        return Blocks.TOOL_NONE;
    }

    /** 1 madeira, 2 pedra, 3 ferro. */
    public static int toolTier(int id) {
        if (toolType(id) == Blocks.TOOL_NONE) return 0;
        return (id - PICK_WOOD) % 3 + 1;
    }

    public static int food(int id) {
        switch (id) {
            case APPLE: return 4;
            case MEAT_RAW: return 3;
            case MEAT_COOKED: return 8;
        }
        return 0;
    }

    public static float damage(int id) {
        int t = toolType(id), tier = toolTier(id);
        if (t == Blocks.TOOL_SWORD) return 3 + tier * 1.5f;
        if (t == Blocks.TOOL_AXE) return 2 + tier;
        if (t == Blocks.TOOL_PICK) return 1.5f + tier * 0.5f;
        return 1.5f;
    }

    private Items() {}
}
