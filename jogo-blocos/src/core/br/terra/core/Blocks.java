package br.terra.core;

/** Tipos de bloco e suas propriedades. IDs de bloco tambem sao IDs de item. */
public final class Blocks {
    public static final int AIR = 0, GRASS = 1, DIRT = 2, STONE = 3, COBBLE = 4, SAND = 5, GRAVEL = 6,
            LOG = 7, LEAVES = 8, PLANKS = 9, GLASS = 10, WATER = 11, COAL_ORE = 12, IRON_ORE = 13,
            BEDROCK = 14, BRICK = 15, SNOW = 16, STONE_BRICK = 17, RED = 18, BLUE = 19, YELLOW = 20,
            WHITE = 21, BLACK = 22, GREEN = 23, LAMP = 24, GOLD_ORE = 25, DIAMOND_ORE = 26, GOLD_BLOCK = 27,
            DIAMOND_BLOCK = 28, TORCH = 29, TABLE = 30, FURNACE = 31, CHEST = 32, BED = 33, DOOR = 34,
            LADDER = 35, STAIRS_WOOD = 36, STAIRS_STONE = 37, SLAB_WOOD = 38, SLAB_STONE = 39, FARMLAND = 40,
            WHEAT = 41, TALL_GRASS = 42, FLOWER_RED = 43, FLOWER_YELLOW = 44, CHECKPOINT = 45, GOAL = 46,
            CACTUS = 47, ICE = 48, SNOW_GRASS = 49, SWAMP_GRASS = 50, DEAD_BUSH = 51, MOSSY_COBBLE = 52,
            LAVA = 53, SAPLING = 54, WOOL = 55, FLOWER_BLUE = 63, EMERALD_ORE = 64, SPAWNER = 65,
            ENCHANT_TABLE = 66, SIGN = 67, COPPER_ORE = 68, COPPER_BLOCK = 69, BEEHIVE = 70, SANDSTONE = 71,
            RAIL = 72, POWERED_RAIL = 73, CARROTS = 74, MELON_STEM = 75, MELON = 76, BREWING_STAND = 77,
            FIRE = 78, LEVER = 79, BUTTON = 80, PLATE = 81, WIRE = 82, IRON_DOOR = 83, PISTON = 84, PISTON_HEAD = 85,
            COLLECTOR = 86, EMBERSTONE = 87, ASH = 88, BASALT = 89, EMBER_ORE = 90, GLOW_CRYSTAL = 91, RUNESTONE = 92,
            PORTAL = 93, BIRCH_LOG = 94, DRY_GRASS = 95, MUSH_STEM = 96, MUSH_CAP = 97,
            DAISY = 98, GLOW_SHROOM = 99;
    /** 3.0: blocos novos ficam de 220 em diante (100..219 sao itens). Cores seguem a ordem da la. */
    public static final int FENCE = 220, FENCE_GATE = 221, GLASS_C = 222, CARPET = 230, CLAY = 238, TERRACOTTA = 239,
            TERRA_C = 240, BOOKSHELF = 248, LANTERN = 249, FLOWER_POT = 250, ANVIL = 251, BELL = 252,
            PAINTING = 253, ITEM_FRAME = 254, ARMOR_STAND = 255;
    /** 3.6: quantas pinturas existem (meta = lado | pintura << 2). */
    public static final int PAINTINGS = 6;
    /** La: WOOL + cor (0 branca, 1 vermelha, 2 laranja, 3 amarela, 4 verde, 5 azul, 6 roxa, 7 preta). */
    public static final int WOOL_COLORS = 8;
    public static final String[] WOOL_NAME = {"branca", "vermelha", "laranja", "amarela", "verde", "azul", "roxa", "preta"};
    public static final String[] GLASS_NAME = {"branco", "vermelho", "laranja", "amarelo", "verde", "azul", "roxo", "preto"};
    public static final String[] CARPET_NAME = GLASS_NAME;
    /** 4.0: plantacoes, abobora, alcapao, muro e caixa de musica (272..275 sao itens). */
    public static final int POTATOES = 269, CORN = 270, PUMPKIN_STEM = 271, PUMPKIN = 276, PUMPKIN_LAMP = 277,
            TRAPDOOR = 278, STONE_WALL = 279, MUSIC_BOX = 280;
    public static final int S_WALL = 29, S_TRAP = 30;
    /** 4.1: moveis, trofeus e a Torre dos Ventos (os blocos da torre nao quebram na Sobrevivencia). */
    public static final int SOFA = 281, FRIDGE = 282, STOVE = 283, TV = 284, SHADE = 285, SINK = 286, TUB = 287, SHELF = 288,
            TROPHY_WIND = 289, TROPHY_SAND = 290,
            WIND_BRICK = 291, WIND_LAMP = 292, WIND_SEAL = 293, WIND_VOID = 294, WIND_LEVER = 295, WIND_CORE = 296, SAND_ALTAR = 297;
    public static final int S_FURN = 31;
    /** 4.2: placa de casa, tela de pintura, aquario e festas. */
    public static final int PLAQUE = 298, CANVAS = 299, AQUARIUM = 300, BUNTING = 301, FAIRY = 302, BONFIRE = 303, CAKE = 304,
            PARTY = 305, SNOWMAN = 306, XMAS = 307, GIFT = 308;
    /** 4.3: barraca de feira e Templo Gemeo. Os itens recomecam em 320: a faixa seguinte de blocos e a de 512. */
    public static final int STALL = 309, TWIN_BRICK = 310, TWIN_LAMP = 311, TWIN_GATE = 312, TWIN_SEAL = 313, TWIN_PLATE = 314,
            TWIN_LEVER = 315, TWIN_TILE = 316, TWIN_MARK = 317, TWIN_CORE = 318;
    /** 4.4: a faixa de blocos recomeca em 512 (os ids 320..511 sao itens). */
    public static final int TRAMPOLINE = 512, SLIDE = 513, ZIP_POST = 514, WHEEL = 515, PIANO = 516, DRUM = 517, COOKPOT = 518, TILL = 519,
            PEDESTAL = 520, TROPHY_VOLC = 521, TROPHY_FAMILY = 522,
            FOSSIL = 523, CRYSTAL_V = 524, CRYSTAL_B = 525, VOLC_CORE = 526, VOLC_GEM = 527, CLOUD = 528, RUIN_BRICK = 529, RUIN_LAMP = 530;
    /** 4.5: parque novo, museu e o farol da historia final. */
    public static final int COASTER = 531, COASTER_POST = 532, BUMPER_BOX = 533, TARGET_STAND = 534, DONATION = 535, PLUSH = 536,
            TROPHY_THREE = 537, SKY_LIGHT = 538;
    public static final int COUNT = 539;
    /** 3.7: fundo do mar (ids acima de 255, gravados com um byte a mais no chunk). */
    public static final int SEAGRASS = 256, KELP = 257, CORAL = 258, CORAL_BLOCK = 261, ANEMONE = 264;
    /** 3.9: agua corrente (meta = distancia 1..5 da fonte; 8 = caindo) e moveis. */
    public static final int FLOW = 265, CHAIR = 266, DINING = 267, WARDROBE = 268;
    private static final String[] CORAL_NAME = {"rosa", "amarelo", "azul"};

    public static final int TOOL_NONE = 0, TOOL_PICK = 1, TOOL_AXE = 2, TOOL_SWORD = 3, TOOL_SHOVEL = 4;
    public static final int S_CUBE = 0, S_CROSS = 1, S_TORCH = 2, S_SLAB = 3, S_STAIRS = 4, S_DOOR = 5,
            S_LADDER = 6, S_BED = 7, S_FARMLAND = 8, S_SIGN = 9, S_ENCHANT = 10,
            S_RAIL = 11, S_BREW = 12, S_FENCE = 13, S_GATE = 14, S_CARPET = 15, S_LANTERN = 16, S_POT = 17,
            S_ANVIL = 18, S_BELL = 19, S_LEVER = 20, S_BUTTON = 21, S_PLATE = 22, S_WIRE = 23, S_HEAD = 24, S_FRAME = 25, S_STAND = 26,
            S_CHAIR = 27, S_DINING = 28;

    public static final String[] NAME = new String[COUNT];
    public static final int[] TOP = new int[COUNT], SIDE = new int[COUNT], BOTTOM = new int[COUNT], FRONT = new int[COUNT];
    public static final float[] HARD = new float[COUNT];
    public static final int[] TOOL = new int[COUNT];
    /** 0 = qualquer coisa coleta; 1 picareta de madeira+; 2 pedra+; 3 ferro+; -1 inquebravel. */
    public static final int[] MIN_TIER = new int[COUNT];
    public static final boolean[] OPAQUE = new boolean[COUNT];
    public static final boolean[] SOLID = new boolean[COUNT];
    public static final int[] SHAPE = new int[COUNT];
    /** Custo para a luz atravessar: 0 transparente, 15 bloqueia. */
    public static final int[] LIGHT_COST = new int[COUNT];
    public static final int[] EMIT = new int[COUNT];

    private static void def(int id, String name, int top, int side, int bottom, float hard, int tool, int tier) {
        NAME[id] = name;
        TOP[id] = top;
        SIDE[id] = side;
        BOTTOM[id] = bottom;
        FRONT[id] = -1;
        HARD[id] = hard;
        TOOL[id] = tool;
        MIN_TIER[id] = tier;
        OPAQUE[id] = true;
        SOLID[id] = true;
        SHAPE[id] = S_CUBE;
        LIGHT_COST[id] = 15;
    }

    private static void def(int id, String name, int tile, float hard, int tool, int tier) {
        def(id, name, tile, tile, tile, hard, tool, tier);
    }

    /** Forma nao-cubica: nao esconde vizinhos e deixa a luz passar. */
    private static void shape(int id, int shape, boolean solid) {
        SHAPE[id] = shape;
        OPAQUE[id] = false;
        SOLID[id] = solid;
        LIGHT_COST[id] = 0;
    }

    static {
        NAME[AIR] = "Ar";
        FRONT[AIR] = -1;
        def(GRASS, "Grama", Tex.GRASS_TOP, Tex.GRASS_SIDE, Tex.DIRT, 0.6f, TOOL_SHOVEL, 0);
        def(DIRT, "Terra", Tex.DIRT, 0.5f, TOOL_SHOVEL, 0);
        def(STONE, "Pedra", Tex.STONE, 1.5f, TOOL_PICK, 1);
        def(COBBLE, "Pedregulho", Tex.COBBLE, 2f, TOOL_PICK, 1);
        def(SAND, "Areia", Tex.SAND, 0.5f, TOOL_SHOVEL, 0);
        def(GRAVEL, "Cascalho", Tex.GRAVEL, 0.6f, TOOL_SHOVEL, 0);
        def(LOG, "Tronco", Tex.LOG_TOP, Tex.LOG_SIDE, Tex.LOG_TOP, 2f, TOOL_AXE, 0);
        def(LEAVES, "Folhas", Tex.LEAVES, 0.2f, TOOL_NONE, 0);
        LIGHT_COST[LEAVES] = 1;
        def(PLANKS, "Tábuas", Tex.PLANKS, 2f, TOOL_AXE, 0);
        def(GLASS, "Vidro", Tex.GLASS, 0.3f, TOOL_NONE, 0);
        OPAQUE[GLASS] = false;
        LIGHT_COST[GLASS] = 0;
        def(WATER, "Água", Tex.WATER, -1f, TOOL_NONE, -1);
        OPAQUE[WATER] = false;
        SOLID[WATER] = false;
        LIGHT_COST[WATER] = 1;
        def(COAL_ORE, "Minério de carvão", Tex.COAL_ORE, 3f, TOOL_PICK, 1);
        def(IRON_ORE, "Minério de ferro", Tex.IRON_ORE, 3f, TOOL_PICK, 2);
        def(BEDROCK, "Rocha-mãe", Tex.BEDROCK, -1f, TOOL_PICK, -1);
        def(BRICK, "Tijolos", Tex.BRICK, 2f, TOOL_PICK, 1);
        def(SNOW, "Neve", Tex.SNOW, 0.3f, TOOL_SHOVEL, 0);
        def(STONE_BRICK, "Tijolos de pedra", Tex.STONE_BRICK, 1.5f, TOOL_PICK, 1);
        def(RED, "Bloco vermelho", Tex.C_RED, 0.8f, TOOL_NONE, 0);
        def(BLUE, "Bloco azul", Tex.C_BLUE, 0.8f, TOOL_NONE, 0);
        def(YELLOW, "Bloco amarelo", Tex.C_YELLOW, 0.8f, TOOL_NONE, 0);
        def(WHITE, "Bloco branco", Tex.C_WHITE, 0.8f, TOOL_NONE, 0);
        def(BLACK, "Bloco preto", Tex.C_BLACK, 0.8f, TOOL_NONE, 0);
        def(GREEN, "Bloco verde", Tex.C_GREEN, 0.8f, TOOL_NONE, 0);
        def(LAMP, "Lampião", Tex.LAMP, 0.4f, TOOL_NONE, 0);
        EMIT[LAMP] = 15;
        def(GOLD_ORE, "Minério de ouro", Tex.GOLD_ORE, 3f, TOOL_PICK, 3);
        def(DIAMOND_ORE, "Minério de diamante", Tex.DIAMOND_ORE, 3f, TOOL_PICK, 3);
        def(GOLD_BLOCK, "Bloco de ouro", Tex.GOLD_BLOCK, 3f, TOOL_PICK, 3);
        def(DIAMOND_BLOCK, "Bloco de diamante", Tex.DIAMOND_BLOCK, 5f, TOOL_PICK, 3);
        def(FIRE, "Fogo", Tex.FIRE, 0f, TOOL_NONE, 0);
        shape(FIRE, S_CROSS, false);
        EMIT[FIRE] = 15;
        def(TORCH, "Tocha", Tex.TORCH, 0f, TOOL_NONE, 0);
        shape(TORCH, S_TORCH, false);
        EMIT[TORCH] = 14;
        def(TABLE, "Bancada de trabalho", Tex.TABLE_TOP, Tex.TABLE_SIDE, Tex.PLANKS, 2.5f, TOOL_AXE, 0);
        FRONT[TABLE] = Tex.TABLE_FRONT;
        def(FURNACE, "Fornalha", Tex.FURNACE_TOP, Tex.FURNACE_SIDE, Tex.FURNACE_TOP, 3.5f, TOOL_PICK, 1);
        FRONT[FURNACE] = Tex.FURNACE_FRONT;
        def(CHEST, "Baú", Tex.CHEST_TOP, Tex.CHEST_SIDE, Tex.CHEST_TOP, 2.5f, TOOL_AXE, 0);
        FRONT[CHEST] = Tex.CHEST_FRONT;
        def(BED, "Cama", Tex.BED_TOP, Tex.BED_SIDE, Tex.PLANKS, 0.4f, TOOL_NONE, 0);
        shape(BED, S_BED, true);
        def(DOOR, "Porta", Tex.DOOR_BOTTOM, 3f, TOOL_AXE, 0);
        shape(DOOR, S_DOOR, true);
        def(LADDER, "Escada de mão", Tex.LADDER, 0.4f, TOOL_AXE, 0);
        shape(LADDER, S_LADDER, false);
        def(STAIRS_WOOD, "Degrau de madeira", Tex.PLANKS, 2f, TOOL_AXE, 0);
        shape(STAIRS_WOOD, S_STAIRS, true);
        def(STAIRS_STONE, "Degrau de pedra", Tex.COBBLE, 2f, TOOL_PICK, 1);
        shape(STAIRS_STONE, S_STAIRS, true);
        def(SLAB_WOOD, "Laje de madeira", Tex.PLANKS, 2f, TOOL_AXE, 0);
        shape(SLAB_WOOD, S_SLAB, true);
        def(SLAB_STONE, "Laje de pedra", Tex.STONE_BRICK, 2f, TOOL_PICK, 1);
        shape(SLAB_STONE, S_SLAB, true);
        def(FARMLAND, "Terra arada", Tex.FARMLAND, Tex.DIRT, Tex.DIRT, 0.5f, TOOL_SHOVEL, 0);
        shape(FARMLAND, S_FARMLAND, true);
        def(WHEAT, "Trigo plantado", Tex.WHEAT0, 0f, TOOL_NONE, 0);
        shape(WHEAT, S_CROSS, false);
        def(TALL_GRASS, "Capim", Tex.TALL_GRASS, 0f, TOOL_NONE, 0);
        shape(TALL_GRASS, S_CROSS, false);
        def(FLOWER_RED, "Flor vermelha", Tex.FLOWER_RED, 0f, TOOL_NONE, 0);
        shape(FLOWER_RED, S_CROSS, false);
        def(FLOWER_YELLOW, "Flor amarela", Tex.FLOWER_YELLOW, 0f, TOOL_NONE, 0);
        shape(FLOWER_YELLOW, S_CROSS, false);
        def(CHECKPOINT, "Checkpoint", Tex.CHECKPOINT, -1f, TOOL_NONE, -1);
        EMIT[CHECKPOINT] = 10;
        def(GOAL, "Chegada", Tex.GOAL, -1f, TOOL_NONE, -1);
        EMIT[GOAL] = 13;
        def(CACTUS, "Cacto", Tex.CACTUS_TOP, Tex.CACTUS_SIDE, Tex.CACTUS_TOP, 0.4f, TOOL_NONE, 0);
        def(ICE, "Gelo", Tex.ICE, 0.5f, TOOL_PICK, 0);
        def(SNOW_GRASS, "Grama nevada", Tex.SNOW, Tex.SNOW_SIDE, Tex.DIRT, 0.6f, TOOL_SHOVEL, 0);
        def(SWAMP_GRASS, "Grama do pântano", Tex.SWAMP_TOP, Tex.SWAMP_SIDE, Tex.DIRT, 0.6f, TOOL_SHOVEL, 0);
        def(DEAD_BUSH, "Arbusto seco", Tex.DEAD_BUSH, 0f, TOOL_NONE, 0);
        shape(DEAD_BUSH, S_CROSS, false);
        def(MOSSY_COBBLE, "Pedregulho com musgo", Tex.MOSSY, 2f, TOOL_PICK, 1);
        def(LAVA, "Lava", Tex.LAVA, -1f, TOOL_NONE, -1);
        OPAQUE[LAVA] = false;
        SOLID[LAVA] = false;
        LIGHT_COST[LAVA] = 2;
        EMIT[LAVA] = 15;
        def(SAPLING, "Muda de árvore", Tex.SAPLING, 0f, TOOL_NONE, 0);
        shape(SAPLING, S_CROSS, false);
        for (int i = 0; i < WOOL_COLORS; i++) def(WOOL + i, "Lã " + WOOL_NAME[i], Tex.WOOL0 + i, 0.8f, TOOL_NONE, 0);
        def(FLOWER_BLUE, "Flor azul", Tex.FLOWER_BLUE, 0f, TOOL_NONE, 0);
        shape(FLOWER_BLUE, S_CROSS, false);
        def(EMERALD_ORE, "Minério de esmeralda", Tex.EMERALD_ORE, 3f, TOOL_PICK, 3);
        def(SPAWNER, "Gerador de monstros", Tex.SPAWNER, 5f, TOOL_PICK, 1);
        OPAQUE[SPAWNER] = false;
        LIGHT_COST[SPAWNER] = 0;
        def(ENCHANT_TABLE, "Mesa de encantamento", Tex.ENCH_TOP, Tex.ENCH_SIDE, Tex.ENCH_BOTTOM, 5f, TOOL_PICK, 1);
        shape(ENCHANT_TABLE, S_ENCHANT, true);
        EMIT[ENCHANT_TABLE] = 7;
        def(SIGN, "Placa", Tex.PLANKS, 1f, TOOL_AXE, 0);
        shape(SIGN, S_SIGN, false);
        // 2.7
        def(COPPER_ORE, "Minério de cobre", Tex.COPPER_ORE, 3f, TOOL_PICK, 2);
        def(COPPER_BLOCK, "Bloco de cobre", Tex.COPPER_BLOCK, 4f, TOOL_PICK, 2);
        def(BEEHIVE, "Colmeia", Tex.HIVE_TOP, Tex.HIVE_SIDE, Tex.HIVE_TOP, 0.8f, TOOL_AXE, 0);
        FRONT[BEEHIVE] = Tex.HIVE_FRONT;
        def(SANDSTONE, "Arenito", Tex.SANDSTONE_TOP, Tex.SANDSTONE, Tex.SANDSTONE_TOP, 1.6f, TOOL_PICK, 1);
        // 4.0
        def(POTATOES, "Batatas plantadas", Tex.POTATO0, 0f, TOOL_NONE, 0);
        shape(POTATOES, S_CROSS, false);
        def(CORN, "Milho plantado", Tex.CORN0, 0f, TOOL_NONE, 0);
        shape(CORN, S_CROSS, false);
        def(PUMPKIN_STEM, "Pé de abóbora", Tex.PSTEM0, 0f, TOOL_NONE, 0);
        shape(PUMPKIN_STEM, S_CROSS, false);
        def(PUMPKIN, "Abóbora", Tex.PUMPKIN_TOP, Tex.PUMPKIN_SIDE, Tex.PUMPKIN_TOP, 1f, TOOL_AXE, 0);
        def(PUMPKIN_LAMP, "Abóbora iluminada", Tex.PUMPKIN_TOP, Tex.PUMPKIN_LIT, Tex.PUMPKIN_TOP, 1f, TOOL_AXE, 0);
        EMIT[PUMPKIN_LAMP] = 14;
        def(TRAPDOOR, "Alçapão", Tex.TRAPDOOR, 2f, TOOL_AXE, 0);
        shape(TRAPDOOR, S_TRAP, true);
        def(STONE_WALL, "Muro de pedra", Tex.COBBLE, 2f, TOOL_PICK, 1);
        shape(STONE_WALL, S_WALL, true);
        def(MUSIC_BOX, "Caixa de música", Tex.MUSIC_TOP, Tex.MUSIC_SIDE, Tex.PLANKS, 2f, TOOL_AXE, 0);
        // 2.9: trilhos, plantacao e pocoes
        def(RAIL, "Trilho", Tex.RAIL_NS, 0.7f, TOOL_PICK, 0);
        shape(RAIL, S_RAIL, false);
        def(POWERED_RAIL, "Trilho elétrico", Tex.PRAIL_NS, 0.7f, TOOL_PICK, 0);
        shape(POWERED_RAIL, S_RAIL, false);
        def(CARROTS, "Cenoura plantada", Tex.CARROT0, 0f, TOOL_NONE, 0);
        shape(CARROTS, S_CROSS, false);
        def(MELON_STEM, "Pé de melancia", Tex.STEM0, 0f, TOOL_NONE, 0);
        shape(MELON_STEM, S_CROSS, false);
        def(MELON, "Melancia", Tex.MELON_TOP, Tex.MELON_SIDE, Tex.MELON_TOP, 1f, TOOL_AXE, 0);
        def(BREWING_STAND, "Suporte de poções", Tex.BREW_TOP, Tex.BREW_SIDE, Tex.BREW_TOP, 1f, TOOL_PICK, 0);
        shape(BREWING_STAND, S_BREW, true);
        EMIT[BREWING_STAND] = 3;
        // 3.0: construcao
        def(FENCE, "Cerca", Tex.PLANKS, 2f, TOOL_AXE, 0);
        shape(FENCE, S_FENCE, true);
        def(FENCE_GATE, "Portão", Tex.PLANKS, 2f, TOOL_AXE, 0);
        shape(FENCE_GATE, S_GATE, true);
        for (int i = 0; i < WOOL_COLORS; i++) {
            def(GLASS_C + i, "Vidro " + GLASS_NAME[i], Tex.GLASS_C0 + i, 0.3f, TOOL_NONE, 0);
            OPAQUE[GLASS_C + i] = false;
            LIGHT_COST[GLASS_C + i] = 0;
            def(CARPET + i, "Tapete " + CARPET_NAME[i], Tex.WOOL0 + i, 0.1f, TOOL_NONE, 0);
            shape(CARPET + i, S_CARPET, false);
            def(TERRA_C + i, "Terracota " + WOOL_NAME[i], Tex.TERRA_C0 + i, 1.25f, TOOL_PICK, 1);
        }
        def(CLAY, "Argila", Tex.CLAY, 0.6f, TOOL_SHOVEL, 0);
        def(TERRACOTTA, "Terracota", Tex.TERRACOTTA, 1.25f, TOOL_PICK, 1);
        def(BOOKSHELF, "Estante", Tex.PLANKS, Tex.BOOKSHELF, Tex.PLANKS, 1.5f, TOOL_AXE, 0);
        def(LANTERN, "Lanterna", Tex.LANTERN, 0.5f, TOOL_PICK, 0);
        shape(LANTERN, S_LANTERN, false);
        EMIT[LANTERN] = 15;
        def(FLOWER_POT, "Vaso", Tex.POT, 0.1f, TOOL_NONE, 0);
        shape(FLOWER_POT, S_POT, false);
        def(ANVIL, "Bigorna", Tex.ANVIL_TOP, Tex.ANVIL, Tex.ANVIL, 5f, TOOL_PICK, 1);
        shape(ANVIL, S_ANVIL, true);
        def(BELL, "Sino", Tex.BELL, 2f, TOOL_PICK, 0);
        shape(BELL, S_BELL, true);
        // 3.4: mecanismos
        def(LEVER, "Alavanca", Tex.COBBLE, 0.5f, TOOL_NONE, 0);
        shape(LEVER, S_LEVER, false);
        def(BUTTON, "Botão", Tex.STONE, 0.5f, TOOL_NONE, 0);
        shape(BUTTON, S_BUTTON, false);
        def(PLATE, "Placa de pressão", Tex.STONE, 0.5f, TOOL_PICK, 0);
        shape(PLATE, S_PLATE, false);
        def(WIRE, "Fio de cobre", Tex.WIRE_OFF, 0f, TOOL_NONE, 0);
        shape(WIRE, S_WIRE, false);
        def(IRON_DOOR, "Porta de ferro", Tex.IRON_DOOR_B, 5f, TOOL_PICK, 1);
        shape(IRON_DOOR, S_DOOR, true);
        def(PISTON, "Pistão", Tex.PISTON_SIDE, Tex.PISTON_SIDE, Tex.PISTON_SIDE, 1.5f, TOOL_PICK, 0);
        def(PISTON_HEAD, "Cabeça do pistão", Tex.PISTON_FRONT, 1.5f, TOOL_PICK, 0);
        shape(PISTON_HEAD, S_HEAD, true);
        def(COLLECTOR, "Coletor", Tex.COLLECTOR_TOP, Tex.COLLECTOR_SIDE, Tex.COLLECTOR_SIDE, 3f, TOOL_PICK, 1);
        // 3.5: Abismo de Brasa
        def(EMBERSTONE, "Rocha de brasa", Tex.EMBERSTONE, 0.8f, TOOL_PICK, 0);
        def(ASH, "Cinza vulcânica", Tex.ASH, 0.5f, TOOL_SHOVEL, 0);
        def(BASALT, "Basalto escuro", Tex.BASALT_TOP, Tex.BASALT_SIDE, Tex.BASALT_TOP, 1.8f, TOOL_PICK, 1);
        def(EMBER_ORE, "Minério de brasa", Tex.EMBER_ORE, 2.5f, TOOL_PICK, 1);
        EMIT[EMBER_ORE] = 6;
        def(GLOW_CRYSTAL, "Cristal luminoso", Tex.GLOW_CRYSTAL, 0.4f, TOOL_NONE, 0);
        EMIT[GLOW_CRYSTAL] = 15;
        def(RUNESTONE, "Pedra rúnica", Tex.RUNESTONE, 4f, TOOL_PICK, 1);
        def(PORTAL, "Véu do portal", Tex.PORTAL, -1f, TOOL_NONE, -1);
        OPAQUE[PORTAL] = false;
        SOLID[PORTAL] = false;
        EMIT[PORTAL] = 11;
        // 3.5.2: biomas novos
        def(BIRCH_LOG, "Tronco de bétula", Tex.LOG_TOP, Tex.BIRCH_SIDE, Tex.LOG_TOP, 2f, TOOL_AXE, 0);
        def(DRY_GRASS, "Grama seca", Tex.DRY_TOP, Tex.DRY_SIDE, Tex.DIRT, 0.6f, TOOL_SHOVEL, 0);
        def(MUSH_STEM, "Talo de cogumelo", Tex.MUSH_STEM, 0.8f, TOOL_AXE, 0);
        def(MUSH_CAP, "Chapéu de cogumelo", Tex.MUSH_CAP, 0.8f, TOOL_AXE, 0);
        def(DAISY, "Margarida", Tex.DAISY, 0f, TOOL_NONE, 0);
        shape(DAISY, S_CROSS, false);
        def(GLOW_SHROOM, "Cogumelo luminoso", Tex.GLOW_SHROOM, 0f, TOOL_NONE, 0);
        shape(GLOW_SHROOM, S_CROSS, false);
        EMIT[GLOW_SHROOM] = 8;
        def(PAINTING, "Quadro", Tex.PAINT0, 0.4f, TOOL_AXE, 0);
        shape(PAINTING, S_FRAME, false);
        def(ITEM_FRAME, "Moldura de item", Tex.FRAME, 0.4f, TOOL_AXE, 0);
        shape(ITEM_FRAME, S_FRAME, false);
        def(ARMOR_STAND, "Suporte de armadura", Tex.PLANKS, 0.8f, TOOL_AXE, 0);
        shape(ARMOR_STAND, S_STAND, false);
        // 3.7
        def(SEAGRASS, "Capim marinho", Tex.SEAGRASS, 0f, TOOL_NONE, 0);
        def(KELP, "Alga", Tex.KELP, 0f, TOOL_NONE, 0);
        for (int i = 0; i < 3; i++) {
            def(CORAL + i, "Coral " + CORAL_NAME[i], Tex.CORAL0 + i, 0f, TOOL_NONE, 0);
            def(CORAL_BLOCK + i, "Bloco de coral " + CORAL_NAME[i], Tex.CORAL_B0 + i, 1.5f, TOOL_PICK, 0);
        }
        def(ANEMONE, "Anêmona luminosa", Tex.ANEMONE, 0f, TOOL_NONE, 0);
        EMIT[ANEMONE] = 11;
        // 3.9
        def(FLOW, "Água corrente", Tex.WATER_FLOW, -1f, TOOL_NONE, -1);
        OPAQUE[FLOW] = SOLID[FLOW] = false;
        LIGHT_COST[FLOW] = 0;
        def(CHAIR, "Cadeira", Tex.PLANKS, 1.2f, TOOL_AXE, 0);
        shape(CHAIR, S_CHAIR, true);
        def(DINING, "Mesa de jantar", Tex.PLANKS, 1.5f, TOOL_AXE, 0);
        shape(DINING, S_DINING, true);
        def(WARDROBE, "Armário", Tex.PLANKS, Tex.WARD_SIDE, Tex.PLANKS, 2.5f, TOOL_AXE, 0);
        FRONT[WARDROBE] = Tex.WARD_FRONT;
        // 4.1
        def(SOFA, "Sofá", Tex.WOOL0, 1f, TOOL_AXE, 0);
        def(FRIDGE, "Geladeira", Tex.FRIDGE_SIDE, 2f, TOOL_PICK, 0);
        def(TV, "Televisão", Tex.TV_BACK, 1f, TOOL_AXE, 0);
        def(SHADE, "Abajur", Tex.SHADE_OFF, 0.5f, TOOL_AXE, 0);
        def(SINK, "Pia", Tex.PORCELAIN, 1.5f, TOOL_PICK, 0);
        def(TUB, "Banheira", Tex.PORCELAIN, 1.5f, TOOL_PICK, 0);
        def(SHELF, "Prateleira", Tex.PLANKS, 1f, TOOL_AXE, 0);
        def(TROPHY_WIND, "Troféu dos Ventos", Tex.GOLD_BLOCK, 0.6f, TOOL_NONE, 0);
        def(TROPHY_SAND, "Troféu das Dunas", Tex.GOLD_BLOCK, 0.6f, TOOL_NONE, 0);
        for (int i = SOFA; i <= TROPHY_SAND; i++) if (i != STOVE) shape(i, S_FURN, i != SHADE && i != SHELF);
        def(STOVE, "Fogão", Tex.STOVE_TOP, Tex.FRIDGE_SIDE, Tex.FRIDGE_SIDE, 2f, TOOL_PICK, 0);
        FRONT[STOVE] = Tex.STOVE_FRONT;
        def(WIND_BRICK, "Tijolo dos Ventos", Tex.WIND_BRICK, -1f, TOOL_NONE, -1);
        def(WIND_LAMP, "Luz dos Ventos", Tex.WIND_CRYSTAL, -1f, TOOL_NONE, -1);
        EMIT[WIND_LAMP] = 15;
        def(WIND_SEAL, "Selo dos Ventos", Tex.WIND_SEAL, -1f, TOOL_NONE, -1);
        EMIT[WIND_SEAL] = 9;
        def(WIND_VOID, "Redemoinho", Tex.WIND_VOID, -1f, TOOL_NONE, -1);
        def(WIND_LEVER, "Alavanca dos Ventos", Tex.WIND_CRYSTAL, -1f, TOOL_NONE, -1);
        shape(WIND_LEVER, S_LEVER, false);
        def(WIND_CORE, "Coração da Torre", Tex.WIND_CORE, -1f, TOOL_NONE, -1);
        EMIT[WIND_CORE] = 12;
        def(SAND_ALTAR, "Altar das Dunas", Tex.ALTAR_TOP, Tex.ALTAR_SIDE, Tex.SANDSTONE_TOP, -1f, TOOL_NONE, -1);
        // 4.2
        def(PLAQUE, "Placa de casa", Tex.PLANKS, 0.5f, TOOL_AXE, 0);
        def(CANVAS, "Tela de pintura", Tex.PLANKS, 0.5f, TOOL_AXE, 0);
        shape(PLAQUE, S_FRAME, false);
        shape(CANVAS, S_FRAME, false);
        def(AQUARIUM, "Aquário", Tex.GLASS, 0.6f, TOOL_NONE, 0);
        def(BUNTING, "Bandeirinhas", Tex.BUNTING, 0.1f, TOOL_NONE, 0);
        def(FAIRY, "Pisca-pisca", Tex.FAIRY, 0.1f, TOOL_NONE, 0);
        def(BONFIRE, "Fogueira de festa", Tex.LOG_SIDE, 0.6f, TOOL_AXE, 0);
        def(CAKE, "Bolo de festa", Tex.CAKE_SIDE, 0.2f, TOOL_NONE, 0);
        def(PARTY, "Balões de festa", Tex.C_RED, 0.1f, TOOL_NONE, 0);
        def(SNOWMAN, "Boneco de neve", Tex.SNOW, 0.4f, TOOL_SHOVEL, 0);
        def(XMAS, "Árvore de Natal", Tex.PINE, 0.6f, TOOL_AXE, 0);
        def(GIFT, "Presente", Tex.C_RED, 0.2f, TOOL_NONE, 0);
        for (int i = AQUARIUM; i <= GIFT; i++) shape(i, S_FURN, i == AQUARIUM || i == CAKE || i == SNOWMAN || i == XMAS || i == GIFT);
        EMIT[FAIRY] = 10;
        EMIT[BONFIRE] = 15;
        EMIT[XMAS] = 8;
        EMIT[AQUARIUM] = 7;
        // 4.3
        def(TRAMPOLINE, "Trampolim", Tex.TRAMP, 0.6f, TOOL_AXE, 0);
        def(SLIDE, "Escorregador", Tex.C_YELLOW, 0.6f, TOOL_PICK, 0);
        def(ZIP_POST, "Poste de tirolesa", Tex.LOG_SIDE, 0.8f, TOOL_AXE, 0);
        def(WHEEL, "Roda-gigante", Tex.C_RED, 1f, TOOL_AXE, 0);
        def(PIANO, "Piano", Tex.PIANO_WOOD, 0.8f, TOOL_AXE, 0);
        def(DRUM, "Tambores", Tex.DRUM_SIDE, 0.6f, TOOL_AXE, 0);
        def(COOKPOT, "Panelão", Tex.POT_IRON, 1f, TOOL_PICK, 0);
        def(TILL, "Balcão da loja", Tex.TILL_FRONT, 1f, TOOL_AXE, 0);
        def(PEDESTAL, "Pedestal de museu", Tex.STONE_BRICK, 1f, TOOL_PICK, 0);
        def(TROPHY_VOLC, "Troféu do Vulcão", Tex.GOLD_BLOCK, 0.6f, TOOL_NONE, 0);
        def(TROPHY_FAMILY, "Troféu da Família", Tex.GOLD_BLOCK, 0.6f, TOOL_NONE, 0);
        for (int i = TRAMPOLINE; i <= TROPHY_FAMILY; i++) shape(i, S_FURN, true);
        def(FOSSIL, "Rocha com fóssil", Tex.FOSSIL_T, 1.5f, TOOL_PICK, 1);
        def(CRYSTAL_V, "Cristal violeta", Tex.CRYST_V, 0.8f, TOOL_PICK, 0);
        def(CRYSTAL_B, "Cristal azul", Tex.CRYST_B, 0.8f, TOOL_PICK, 0);
        EMIT[CRYSTAL_V] = 9;
        EMIT[CRYSTAL_B] = 10;
        def(VOLC_CORE, "Coração do Vulcão", Tex.VOLC_CORE_T, -1f, TOOL_NONE, -1);
        EMIT[VOLC_CORE] = 13;
        def(VOLC_GEM, "Cristal gelado", Tex.CRYST_B, -1f, TOOL_NONE, -1);
        shape(VOLC_GEM, S_FURN, true);
        EMIT[VOLC_GEM] = 13;
        def(CLOUD, "Nuvem", Tex.CLOUD_T, 0.3f, TOOL_NONE, 0);
        def(RUIN_BRICK, "Tijolo do mar", Tex.RUIN_T, 1.5f, TOOL_PICK, 1);
        def(RUIN_LAMP, "Lampião do mar", Tex.RUIN_LAMP_T, 1f, TOOL_PICK, 0);
        EMIT[RUIN_LAMP] = 15;
        def(COASTER, "Estação da montanha-russa", Tex.PLANKS, 1f, TOOL_AXE, 0);
        def(COASTER_POST, "Poste de montanha-russa", Tex.C_RED, 0.5f, TOOL_PICK, 0);
        def(BUMPER_BOX, "Bilheteria do bate-bate", Tex.C_BLUE, 1f, TOOL_AXE, 0);
        def(TARGET_STAND, "Barraca de tiro ao alvo", Tex.PLANKS, 1f, TOOL_AXE, 0);
        def(DONATION, "Caixa do museu", Tex.PLANKS, 1f, TOOL_AXE, 0);
        def(PLUSH, "Capivara de pelúcia", Tex.CAPY_FUR45, 0.3f, TOOL_NONE, 0);
        def(TROPHY_THREE, "Troféu das Três Terras", Tex.GOLD_BLOCK, 0.6f, TOOL_NONE, 0);
        def(SKY_LIGHT, "Farol das Três Terras", Tex.CRYST_B, -1f, TOOL_NONE, -1);
        for (int i = COASTER; i <= SKY_LIGHT; i++) shape(i, S_FURN, true);
        EMIT[SKY_LIGHT] = 15;
        def(STALL, "Barraca de feira", Tex.PLANKS, 1f, TOOL_AXE, 0);
        shape(STALL, S_FURN, true);
        def(TWIN_BRICK, "Tijolo Gêmeo", Tex.TWIN_BRICK, -1f, TOOL_NONE, -1);
        def(TWIN_LAMP, "Luz Gêmea", Tex.TWIN_LAMP, -1f, TOOL_NONE, -1);
        EMIT[TWIN_LAMP] = 15;
        def(TWIN_GATE, "Portão Gêmeo", Tex.TWIN_GATE, -1f, TOOL_NONE, -1);
        def(TWIN_SEAL, "Selo Gêmeo", Tex.TWIN_SEAL, -1f, TOOL_NONE, -1);
        def(TWIN_PLATE, "Placa Gêmea", Tex.TWIN_LAMP, -1f, TOOL_NONE, -1);
        shape(TWIN_PLATE, S_PLATE, false);
        def(TWIN_LEVER, "Alavanca Gêmea", Tex.TWIN_LAMP, -1f, TOOL_NONE, -1);
        shape(TWIN_LEVER, S_LEVER, false);
        def(TWIN_TILE, "Piso Falso", Tex.TWIN_TILE, -1f, TOOL_NONE, -1);
        def(TWIN_MARK, "Piso do Mapa", Tex.TWIN_MARK, -1f, TOOL_NONE, -1);
        EMIT[TWIN_MARK] = 12;
        def(TWIN_CORE, "Cofre Gêmeo", Tex.TWIN_CORE, -1f, TOOL_NONE, -1);
        EMIT[TWIN_CORE] = 10;
        for (int i = SEAGRASS; i <= ANEMONE; i++)
            if (seaPlant(i)) {
                shape(i, S_CROSS, false);
                LIGHT_COST[i] = 1;
            }
    }

    /** Agua ou planta que vive dentro dela. */
    public static boolean wet(int b) { return b == WATER || b == FLOW || (b >= SEAGRASS && b < CORAL_BLOCK) || b == ANEMONE; }

    public static boolean seaPlant(int b) { return b != WATER && b != FLOW && wet(b); }

    /** Agua parada (fonte): alimenta a corrente. */
    public static boolean source(int b) { return wet(b) && b != FLOW; }

    public static boolean isDoor(int b) { return b == DOOR || b == IRON_DOOR; }

    /** Fontes de energia e o que reage a ela (mecanismos rastreados pelo jogo). */
    public static boolean isMech(int b) {
        return b == LEVER || b == BUTTON || b == PLATE || b == WIRE || b == IRON_DOOR || b == PISTON || b == COLLECTOR;
    }

    public static boolean isStainedGlass(int b) { return b >= GLASS_C && b < GLASS_C + WOOL_COLORS; }

    public static boolean isCarpet(int b) { return b >= CARPET && b < CARPET + WOOL_COLORS; }

    /** Cercas e portoes ligam entre si e em blocos cheios. */
    public static boolean fenceLinks(int b) { return b == FENCE || b == FENCE_GATE || b == STONE_WALL || (OPAQUE[b] && SHAPE[b] == S_CUBE); }

    /** Plantas que crescem na terra arada. */
    public static boolean isCrop(int b) {
        return b == WHEAT || b == CARROTS || b == MELON_STEM || b == POTATOES || b == CORN || b == PUMPKIN_STEM;
    }

    /** Pe que da um fruto ao lado (melancia, abobora). */
    public static int fruitOf(int stem) { return stem == MELON_STEM ? MELON : stem == PUMPKIN_STEM ? PUMPKIN : 0; }

    public static boolean isRail(int b) { return b == RAIL || b == POWERED_RAIL; }

    public static boolean isWool(int b) { return b >= WOOL && b < WOOL + WOOL_COLORS; }

    public static boolean liquid(int b) { return b == WATER || b == LAVA; }

    /** Grama de qualquer bioma (vira terra ao arar, capivaras e galinhas andam nela). */
    public static boolean grassy(int b) { return b == GRASS || b == SNOW_GRASS || b == SWAMP_GRASS || b == DRY_GRASS; }

    public static int emit(int b, int meta) {
        if ((b == FURNACE || b == STOVE) && (meta & 4) != 0) return 12;
        if (b == TV && (meta & 4) != 0) return 8;
        if (b == SHADE && (meta & 1) != 0) return 14;
        return EMIT[b];
    }

    /** Bloco cuja luz depende do estado. */
    public static boolean varEmit(int b) { return b == FURNACE || b == STOVE || b == TV || b == SHADE; }

    /** Fogao e fornalha cozinham do mesmo jeito. */
    public static boolean oven(int b) { return b == FURNACE || b == STOVE; }

    /** Moveis que guardam itens como um bau. */
    public static boolean chestLike(int b) { return b == CHEST || b == WARDROBE || b == FRIDGE || b == SHELF || b == TILL || b == DONATION; }

    /** Da para sentar. */
    public static boolean seat(int b) { return b == CHAIR || b == SOFA || b == TUB; }

    /** Partes da Torre dos Ventos e do altar: nao se carregam na mochila. */
    public static boolean adventure(int b) { return b >= WIND_BRICK && b <= SAND_ALTAR || b >= TWIN_BRICK && b <= TWIN_CORE || b == VOLC_CORE || b == VOLC_GEM || b == SKY_LIGHT; }

    public static boolean emissive(int b) { return b == RUIN_LAMP || b == VOLC_CORE || b == CRYSTAL_V || b == CRYSTAL_B || b == WIND_LAMP || b == TWIN_LAMP || b == TWIN_MARK || b == TWIN_CORE || b == WIND_SEAL || b == WIND_CORE || b == LAMP || b == CHECKPOINT || b == GOAL; }

    /** Plantas, tochas e escadas de mao: caem quando o bloco de baixo some. */
    public static boolean needsSupport(int b) {
        int s = SHAPE[b];
        return s == S_CROSS || s == S_TORCH || s == S_RAIL || s == S_CARPET || s == S_POT || isDoor(b) || b == SIGN || s == S_STAND
                || s == S_LEVER || s == S_BUTTON || s == S_PLATE || s == S_WIRE;
    }

    public static boolean falls(int b) { return b == SAND || b == GRAVEL; }

    public static boolean usable(int b) {
        return b == TABLE || b == FURNACE || b == CHEST || b == BED || isDoor(b) || b == ENCHANT_TABLE || b == SIGN
                || b == LEVER || b == BUTTON
                || b == BEEHIVE || b == BREWING_STAND || b == FENCE_GATE || b == FLOWER_POT || b == ANVIL || b == BELL
                || b == PAINTING || b == ITEM_FRAME || b == ARMOR_STAND || b == CHAIR || b == WARDROBE
                || b == TRAPDOOR || b == MUSIC_BOX || (b >= SOFA && b <= SHELF) || b == WIND_LEVER || b == WIND_CORE || b == SAND_ALTAR
                || b == PLAQUE || b == CANVAS || b == AQUARIUM || b == CAKE || b == GIFT || b == STALL || b == TWIN_LEVER
                || b >= ZIP_POST && b <= TROPHY_FAMILY && b != TROPHY_VOLC || b == VOLC_CORE || b == VOLC_GEM
                || b >= COASTER && b <= SKY_LIGHT && b != TROPHY_THREE;
    }

    /** Enfeites de festa (para o salao de festas e a lista de receitas). */
    public static boolean festive(int b) { return b >= BUNTING && b <= GIFT; }

    /** Pode ser substituido ao colocar um bloco (ar, agua, capim). */
    public static boolean replaceable(int b) { return b == AIR || b == WATER || b == FLOW || b == LAVA || b == TALL_GRASS; }

    private Blocks() {}
}
