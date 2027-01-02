package br.terra.core;

import java.util.Random;

/** Atlas de texturas 256x256 (16x16 blocos de 16px) gerado proceduralmente. */
public final class Tex {
    /** Atlas final: 1024x1024, 32x32 blocos de 32px (2.7: ampliado de 16x16 para caber mais criaturas). */
    public static final int SIZE = 1024, TILE = 32, PER_ROW = 32;
    /** Largura de um bloco em coordenadas de textura (0..1). */
    public static final float INV = 1f / PER_ROW;
    /** Desenho base em 16px (itens e icones), ampliado para 32px no fim. */
    static final int LS = 512, LT = 16;

    public static final int GRASS_TOP = 0, GRASS_SIDE = 1, DIRT = 2, STONE = 3, COBBLE = 4, SAND = 5,
            GRAVEL = 6, LOG_SIDE = 7, LOG_TOP = 8, LEAVES = 9, PLANKS = 10, GLASS = 11, WATER = 12,
            COAL_ORE = 13, IRON_ORE = 14, BEDROCK = 15;
    public static final int BRICK = 16, SNOW = 17, STONE_BRICK = 18, C_RED = 19, C_BLUE = 20, C_YELLOW = 21,
            C_WHITE = 22, C_BLACK = 23, C_GREEN = 24, LAMP = 25, GOLD_ORE = 26, DIAMOND_ORE = 27,
            GOLD_BLOCK = 28, DIAMOND_BLOCK = 29, TORCH = 30, LADDER = 31;
    public static final int TABLE_TOP = 32, TABLE_SIDE = 33, TABLE_FRONT = 34, FURNACE_SIDE = 35,
            FURNACE_FRONT = 36, FURNACE_LIT = 37, FURNACE_TOP = 38, CHEST_TOP = 39, CHEST_SIDE = 40,
            CHEST_FRONT = 41, BED_TOP = 42, BED_SIDE = 43, DOOR_BOTTOM = 44, DOOR_TOP = 45, FARMLAND = 46,
            TALL_GRASS = 47;
    public static final int WHEAT0 = 48, FLOWER_RED = 52, FLOWER_YELLOW = 53, CHECKPOINT = 54, GOAL = 55,
            CAPY_FUR = 56, CAPY_FACE = 57, SHADOW_BODY = 58, SHADOW_FACE = 59, HEART_FULL = 60,
            HEART_HALF = 61, HEART_EMPTY = 62, WHITE = 63;
    public static final int FOOD_FULL = 64, FOOD_HALF = 65, FOOD_EMPTY = 66, ARMOR_ICON = 67, I_STICK = 68,
            I_COAL = 69, I_IRON_BAR = 70, I_GOLD_BAR = 71, I_DIAMOND = 72, I_FLINT = 73, I_LEATHER = 74,
            I_SEEDS = 75, I_WHEAT = 76, I_BREAD = 77, I_MEAT_RAW = 78, I_MEAT_COOKED = 79;
    public static final int I_APPLE = 80, I_GOLDEN_APPLE = 81, I_BOW = 82, I_ARROW = 83, I_HOE = 84,
            I_DOOR = 85, I_BED = 86, PANTS = 87, BREAK0 = 88;
    /** Boneco dos jogadores (tela dividida). */
    public static final int SKIN = 124, FACE = 125, SHIRT1 = 126, SHIRT2 = 127;
    /** Ceu e efeitos (desenhados em 32px no TexHi). */
    public static final int SUN = 128, MOON = 129, SMOKE = 130;
    /** Conteudo da 2.5 (o atlas 132..163 e dos personagens). */
    public static final int I_FEATHER = 164, I_ROD = 165, I_FISH_RAW = 166, I_FISH_COOKED = 167,
            ARCHER_BODY = 168, ARCHER_FACE = 169, BOOMER_BODY = 170, BOOMER_FACE = 171,
            CHICKEN_BODY = 172, CHICKEN_FACE = 173, CACTUS_SIDE = 174, CACTUS_TOP = 175, ICE = 176,
            SWAMP_TOP = 177, SWAMP_SIDE = 178, DEAD_BUSH = 179, SNOW_SIDE = 180, RAIN = 181, SNOWFLAKE = 182,
            MOSSY = 183, XP_ORB = 184;
    /** Conteudo da 2.6. */
    public static final int LAVA = 185, SAPLING = 186, WOOL0 = 187, FLOWER_BLUE = 195, EMERALD_ORE = 196,
            SPAWNER = 197, ENCH_TOP = 198, ENCH_SIDE = 199, ENCH_BOTTOM = 200, I_SIGN = 201, I_BUCKET = 202,
            I_BUCKET_WATER = 203, I_BUCKET_LAVA = 204, I_SHIELD = 205, I_SHEARS = 206, I_BOAT = 207,
            I_EMERALD = 208, I_COMPASS = 209, I_MAP = 210, I_BONE = 211, I_TOTEM = 212, DOG_FUR = 213,
            DOG_FACE = 214, SHEEP_FACE = 215, SHEEP_SKIN = 216, VILLAGER_BODY = 217, VILLAGER_FACE = 218,
            BOSS_BODY = 219, BOSS_FACE = 220, I_BOOK = 221, SIGN_FACE = 222;
    /** 2.6.1: monstros mais detalhados. */
    public static final int SHADOW_SHIRT = 223, SHADOW_LEGS = 224, SHADOW_HEAD = 225, ARCHER_LEGS = 226,
            ARCHER_HOOD = 227, BOOMER_LEG = 228, GLOW_CYAN = 229, GLOW_ORANGE = 230, QUIVER = 231;
    /** 2.7: cobre, colmeia, arenito, animais e monstros novos (a partir de 256). */
    public static final int COPPER_ORE = 256, COPPER_BLOCK = 257, I_COPPER_BAR = 258, I_COPPER_TOOLS = 259,
            I_COPPER_ARMOR = 263, I_SADDLE = 267, I_STRING = 268, I_INK = 269, I_HONEY = 270,
            I_BUCKET_MILK = 271, HIVE_SIDE = 272, HIVE_FRONT = 273, HIVE_TOP = 274, SANDSTONE = 275,
            SANDSTONE_TOP = 276, BLOB = 277;
    public static final int COW_HIDE = 280, COW_FACE = 281, PIG_SKIN = 282, PIG_FACE = 283, HORSE_HIDE = 284,
            HORSE_FACE = 287, HORSE_MANE = 288, CAT_FUR = 289, CAT_FACE = 290, FOX_FUR = 291, FOX_FACE = 292,
            RABBIT_FUR = 293, RABBIT_FACE = 294, GOAT_FUR = 295, GOAT_FACE = 296, LLAMA_FUR = 297,
            LLAMA_FACE = 298, TURTLE_SHELL = 299, TURTLE_SKIN = 300, TURTLE_FACE = 301, BEE_BODY = 302,
            BEE_FACE = 303, BEE_WING = 304, FISH_COD = 305, FISH_SALMON = 306, FISH_TROP = 307,
            SQUID_SKIN = 308, SQUID_FACE = 309, SADDLE_LEATHER = 310, HORN = 311, PINK = 312, BLACK_NOSE = 313;
    public static final int SPIDER_BODY = 320, SPIDER_FACE = 321, SPIDER_LEG = 322, FROST_BODY = 323,
            FROST_FACE = 324, DROWNED_SKIN = 325, DROWNED_FACE = 326, DROWNED_SHIRT = 327;
    /** Minerio bruto (pepitas) que cai de ferro, ouro e cobre. */
    public static final int I_RAW_IRON = 328, I_RAW_GOLD = 329, I_RAW_COPPER = 330;
    /** 2.8: ouro. */
    public static final int I_GOLD_TOOLS = 331, I_GOLD_ARMOR = 335, I_GOLD_NUGGET = 339, I_CLOCK = 340;
    /** 2.9: trilhos (reto NS/EW e 4 curvas), plantacao, pocoes, vagonete. */
    public static final int RAIL_NS = 341, RAIL_EW = 342, RAIL_C0 = 343, PRAIL_NS = 347, PRAIL_EW = 348,
            CARROT0 = 349, STEM0 = 353, STEM1 = 354, MELON_SIDE = 355, MELON_TOP = 356, BREW_TOP = 357,
            BREW_SIDE = 358, I_MINECART = 359, I_CARROT = 360, I_GOLDEN_CARROT = 361, I_MELON_SLICE = 362,
            I_MELON_SEEDS = 363, I_GLIST_MELON = 364, I_RABBIT_FOOT = 365, I_SUGAR = 366, I_BOTTLE = 367,
            I_BOTTLE_WATER = 368, I_POTION0 = 369, I_BREW = 373, CART_SIDE = 374, BREW_ROD = 375;
    /** 3.0: construcao, pesca e bigorna. */
    public static final int GLASS_C0 = 376, TERRA_C0 = 384, CLAY = 392, TERRACOTTA = 393, BOOKSHELF = 394, LANTERN = 395,
            POT = 396, ANVIL = 397, ANVIL_TOP = 398, I_FENCE = 399, I_GATE = 400, I_LANTERN = 401, I_POT = 402,
            I_ANVIL = 403, I_CLAY_BALL = 404, I_BRICK = 405, I_SALMON_RAW = 406, I_SALMON_COOKED = 407, I_PUFFER = 408,
            POT_SOIL = 409;
    /** 3.2: animais novos, aranha da caverna, armadura dos monstros e sino. */
    public static final int WOLF_FUR = 410, WOLF_FACE = 411, POLAR_FUR = 412, POLAR_FACE = 413, PANDA_W = 414,
            PANDA_B = 415, PANDA_FACE = 416, PARROT_FACE = 417, DOLPHIN_SKIN = 418, DOLPHIN_FACE = 419, FROG_SKIN = 420,
            FROG_FACE = 421, ARMA_SHELL = 422, ARMA_FACE = 423, CAMEL_FUR = 424, CAMEL_FACE = 425, DONKEY_FUR = 426,
            DONKEY_FACE = 427, BAT_FUR = 428, BAT_FACE = 429, CSPIDER_BODY = 430, CSPIDER_FACE = 431, ARMOR_COPPER = 432,
            ARMOR_IRON = 433, BELL = 434, I_BELL = 435, PARROT_R = 436, PARROT_B = 437, PARROT_G = 438, BEAK = 439;
    /** 3.2.2: cabeca do morador sem rosto (lados, nuca e topo) e nariz liso. */
    public static final int VILLAGER_HEAD = 440, VILLAGER_NOSE = 441;
    /** 3.3: oito fases da lua (0 cheia, 4 nova), feitas em TexHi. */
    public static final int MOON_PH = 442;
    /** 3.3: fogo (raio da tempestade). */
    public static final int FIRE = 450;
    /** 3.4: mecanismos. */
    public static final int WIRE_OFF = 451, WIRE_ON = 452, PISTON_SIDE = 453, PISTON_FRONT = 454, PISTON_BACK = 455,
            IRON_DOOR_T = 456, IRON_DOOR_B = 457, COLLECTOR_TOP = 458, COLLECTOR_SIDE = 459, I_LEVER = 460,
            I_WIRE = 461, I_IRON_DOOR = 462, PISTON_INNER = 463;
    /** 3.5: Abismo de Brasa. */
    public static final int EMBERSTONE = 464, ASH = 465, BASALT_SIDE = 466, BASALT_TOP = 467, EMBER_ORE = 468,
            GLOW_CRYSTAL = 469, RUNESTONE = 470, PORTAL = 471, I_EMBER = 472, I_IGNITER = 473, IMP_SKIN = 474,
            IMP_FACE = 475, GOLEM_SKIN = 476, GOLEM_FACE = 477, HEART_DARK = 478, VILLAGER_ROBE = 479, VILLAGER_PANTS = 480, BED_HEAD = 481,
            BIRCH_SIDE = 482, DRY_TOP = 483, DRY_SIDE = 484, MUSH_STEM = 485, MUSH_CAP = 486,
            DAISY = 487, I_MUSHROOM = 488, GIRAFFE_FUR = 489, GIRAFFE_FACE = 490, ELEPHANT_SKIN = 491,
            ELEPHANT_FACE = 492, SHROOM_FACE = 493;
    /** 3.5.6: chapas de armadura vestida (couro, ferro, diamante, cobre, ouro). */
    public static final int ARMOR_WORN = 494;
    /** 3.6 */
    public static final int I_SNOWBALL = 499, I_EGG = 500, I_POTION4 = 501, I_GLIDER = 504, I_FRIED_EGG = 505, GLOW_SHROOM = 506,
            PAINT0 = 507, FRAME = 513, I_STAND = 514, FIREFLY = 515, LEAF = 516, BUBBLE = 517, FOOTPRINT = 518,
            AURORA_G = 519, AURORA_V = 520, GLIDER_A = 521, GLIDER_B = 522,
            SEAGRASS = 523, KELP = 524, CORAL0 = 525, CORAL_B0 = 528, ANEMONE = 531,
            BONE = 532, SKULL = 533, RIBS = 534;
    /** 3.9 */
    public static final int RAY_SKIN = 535, RAY_FACE = 536, JELLY = 537, JELLY_ARM = 538, CRAB = 539, CRAB_FACE = 540,
            REEF0 = 541, REEF_COLORS = 5, WARD_FRONT = 546, WARD_SIDE = 547, I_MASK = 548, I_FLIPPERS = 549, I_CRAB_RAW = 550,
            I_CRAB_COOKED = 551, I_CHAIR = 552, I_DINING = 553, WATER_FLOW = 554;
    public static final int[] WOOL_RGB = {0xFFF2F2EE, 0xFFC8343A, 0xFFE8862A, 0xFFF0D23A, 0xFF5AA83A, 0xFF3C64C8,
            0xFF8A44B8, 0xFF2A2A30};
    /** Ferramentas: I_TOOLS + tipo*4 + (nivel-1). */
    public static final int I_TOOLS = 96;
    /** 4.0. I_ITEMS40 + (id - Items.FIRST_40) e o icone de cada item novo. */
    public static final int POTATO0 = 555, CORN0 = 559, PSTEM0 = 563, PSTEM1 = 564, PUMPKIN_SIDE = 565, PUMPKIN_TOP = 566,
            PUMPKIN_LIT = 567, MUSIC_SIDE = 568, MUSIC_TOP = 569, TRAPDOOR = 570, I_WALL = 571, NOTE = 572, ROPE = 573,
            I_ITEMS40 = 574;
    /** 4.1 (I_ITEMS40 vai ate 595). */
    public static final int FRIDGE_LOW = 596, FRIDGE_TOP = 597, FRIDGE_SIDE = 598, STOVE_FRONT = 599, STOVE_LIT = 600, STOVE_TOP = 601,
            TV_OFF = 602, TV_CH0 = 603, TV_BACK = 606, SHADE_OFF = 607, SHADE_ON = 608, PORCELAIN = 609, SINK_TOP = 610, TUB_WATER = 611,
            BOOKS = 612, WIND_BRICK = 613, WIND_CRYSTAL = 614, WIND_SEAL = 615, WIND_VOID = 616, WIND_CORE = 617, ALTAR_TOP = 618,
            ALTAR_SIDE = 619, COLOSSUS = 620, COLOSSUS_FACE = 621, COLOSSUS_REST = 622, SERP_SKIN = 623, SERP_BELLY = 624,
            SERP_FACE = 625, SERP_OPEN = 626, I_FURN = 627; // ate 636
    /** 4.2: 16 cores da pintura, tela, festas, veiculos e icones. */
    /** 4.3 */
    public static final int TWIN_BRICK = 679, TWIN_LAMP = 680, TWIN_GATE = 681, TWIN_SEAL = 682, TWIN_TILE = 683, TWIN_MARK = 684, TWIN_CORE = 685,
            AWNING = 686, I_STALL = 687, I_TWIN = 688, SKY_DEEP = 689, SKY_WARM = 690;
    /** 4.4 */
    public static final int TRAMP = 691, PIANO_KEYS = 692, PIANO_WOOD = 693, DRUM_SIDE = 694, POT_IRON = 695, POT_SOUP = 696, TILL_FRONT = 697,
            FOSSIL_T = 698, CRYST_V = 699, CRYST_B = 700, VOLC_CORE_T = 701, CLOUD_T = 702, RUIN_T = 703, RUIN_LAMP_T = 704, SKYL_BODY = 705,
            SKYL_FACE = 706, SUB_HULL = 707, SUB_PORT = 708, MAGMA_SKIN = 709, MAGMA_FACE = 710, MAGMA_COOL = 711, FLUTE = 712,
            I_B44 = 713, I_ITEMS44 = 724; // ate 748
    /** 4.5 */
    public static final int BUNTING45 = 749, BUMP_FRONT = 750, TARGET_T = 751, DONATE_FRONT = 752, PLUSH_FACE = 753, CAPY_FUR45 = 754,
            WHALE_BACK = 755, WHALE_BELLY = 756, WHALE_FACE = 757, BIG0 = 758, BIG_COLORS = 3, I_B45 = 761; // ate 767
    public static final int AQUA_GLASS = 678, PAL0 = 637, CANVAS_BLANK = 653, PLAQUE = 654, BUNTING = 655, FAIRY = 656, FLAME = 657, CAKE_SIDE = 658,
            CAKE_TOP = 659, GIFT_SIDE = 660, PINE = 661, SNOW_FACE = 662, WICKER = 663, WHEEL = 664, I_B42 = 665, I_ITEMS42 = 676;
    /** Cores do pintor (0xRRGGBB). */
    /** 4.6: faixas do arco-iris. */
    public static final int SKY_BAND = 768;
    private static final int[] BOW = {0xF05050, 0xF89848, 0xF8E060, 0x60D070, 0x58C8F0, 0x5070E8, 0x9860D8};
    public static final int[] PALETTE = {0xFFFFFF, 0xB8BCC4, 0x6A6E78, 0x1E1E24, 0xD8383C, 0xF08A2C, 0xF8D648, 0x56B848, 0x2C6E3C, 0x5CC0F0,
            0x3058C8, 0x7A44B8, 0xF09CC0, 0x8A5A34, 0xF0C8A0, 0x1C2450};
    /** Armaduras: I_ARMOR + material*4 + peca. */
    public static final int I_ARMOR = 112;

    private final int[] px = new int[LS * LS];
    private final Random rnd = new Random(1234);

    public static int[] build() {
        Tex t = new Tex();
        t.generate();
        return TexHi.build(t.px);
    }

    // ---------------------------------------------------------------- utilidades
    private static int rgb(int r, int g, int b) {
        r = r < 0 ? 0 : (r > 255 ? 255 : r);
        g = g < 0 ? 0 : (g > 255 ? 255 : g);
        b = b < 0 ? 0 : (b > 255 ? 255 : b);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int shade(int c, float f) {
        return rgb((int) (((c >> 16) & 255) * f), (int) (((c >> 8) & 255) * f), (int) ((c & 255) * f));
    }

    private void set(int tile, int x, int y, int c) {
        if (x < 0 || y < 0 || x >= LT || y >= LT) return;
        int tx = (tile % PER_ROW) * LT, ty = (tile / PER_ROW) * LT;
        px[(ty + y) * LS + tx + x] = c;
    }

    private int get(int tile, int x, int y) {
        int tx = (tile % PER_ROW) * LT, ty = (tile / PER_ROW) * LT;
        return px[(ty + y) * LS + tx + x];
    }

    private void noise(int tile, int base, float var) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++)
                set(tile, x, y, shade(base, 1f - var + rnd.nextFloat() * var * 2));
    }

    private void copy(int from, int to) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) set(to, x, y, get(from, x, y));
    }

    private void specks(int tile, int color, int count, int size) {
        for (int i = 0; i < count; i++) {
            int cx = rnd.nextInt(LT), cy = rnd.nextInt(LT);
            for (int j = 0; j < size; j++) {
                set(tile, cx, cy, shade(color, 0.85f + rnd.nextFloat() * 0.3f));
                cx += rnd.nextInt(3) - 1;
                cy += rnd.nextInt(3) - 1;
            }
        }
    }

    private void line(int tile, float x0, float y0, float x1, float y1, float th, int c) {
        int steps = (int) (Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * 3) + 1;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            float x = x0 + (x1 - x0) * t, y = y0 + (y1 - y0) * t;
            for (float dy = -th / 2; dy <= th / 2 + 0.01f; dy += 0.5f)
                for (float dx = -th / 2; dx <= th / 2 + 0.01f; dx += 0.5f)
                    set(tile, Math.round(x + dx), Math.round(y + dy), c);
        }
    }

    private void disc(int tile, float cx, float cy, float rx, float ry, int c, float var) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float dx = (x + 0.5f - cx) / rx, dy = (y + 0.5f - cy) / ry;
                if (dx * dx + dy * dy <= 1f) set(tile, x, y, shade(c, 1f - var + rnd.nextFloat() * var * 2));
            }
    }

    /** Contorno escuro em volta dos pixels opacos (estilo icone). */
    private void outline(int tile, int c) {
        boolean[] op = new boolean[LT * LT];
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) op[y * LT + x] = (get(tile, x, y) >>> 24) != 0;
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                if (op[y * LT + x]) continue;
                boolean n = (x > 0 && op[y * LT + x - 1]) || (x < 15 && op[y * LT + x + 1])
                        || (y > 0 && op[(y - 1) * LT + x]) || (y < 15 && op[(y + 1) * LT + x]);
                if (n) set(tile, x, y, c);
            }
    }

    // ---------------------------------------------------------------- geracao
    private void generate() {
        int grass = rgb(88, 190, 70), dirt = rgb(150, 98, 58), stone = rgb(132, 136, 145);

        noise(DIRT, dirt, 0.12f);
        specks(DIRT, rgb(110, 70, 40), 10, 2);
        specks(DIRT, rgb(180, 130, 85), 6, 1);

        noise(GRASS_TOP, grass, 0.12f);
        specks(GRASS_TOP, rgb(120, 220, 90), 12, 2);
        specks(GRASS_TOP, rgb(60, 150, 55), 8, 2);

        copy(DIRT, GRASS_SIDE);
        for (int x = 0; x < LT; x++) {
            int h = 3 + rnd.nextInt(3);
            for (int y = 0; y < h; y++) set(GRASS_SIDE, x, y, shade(grass, 0.88f + rnd.nextFloat() * 0.24f));
        }

        noise(STONE, stone, 0.08f);
        specks(STONE, rgb(108, 112, 122), 9, 4);
        specks(STONE, rgb(160, 164, 172), 5, 2);

        // pedregulho: pedras arredondadas com rejunte
        noise(COBBLE, rgb(95, 98, 106), 0.05f);
        int[][] stones = {{3, 3, 3}, {10, 2, 3}, {6, 8, 3}, {13, 9, 3}, {2, 12, 3}, {9, 13, 3}, {14, 15, 2}, {0, 7, 2}};
        for (int[] s : stones) disc(COBBLE, s[0] + 0.5f, s[1] + 0.5f, s[2] + 0.4f, s[2], rgb(150, 154, 162), 0.1f);

        noise(SAND, rgb(240, 222, 150), 0.06f);
        specks(SAND, rgb(222, 200, 128), 10, 1);

        noise(GRAVEL, rgb(130, 122, 118), 0.1f);
        specks(GRAVEL, rgb(90, 86, 84), 14, 2);
        specks(GRAVEL, rgb(170, 160, 150), 10, 2);

        int bark = rgb(118, 80, 48);
        noise(LOG_SIDE, bark, 0.08f);
        for (int x = 0; x < LT; x += 3 + rnd.nextInt(2))
            for (int y = 0; y < LT; y++)
                if (rnd.nextFloat() < 0.85f) set(LOG_SIDE, x, y, shade(bark, 0.7f));

        int wood = rgb(214, 170, 100);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float dx = x - 7.5f, dy = y - 7.5f;
                float d = Math.max(Math.abs(dx), Math.abs(dy));
                int c = d > 6.5f ? bark : (((int) d) % 2 == 0 ? wood : shade(wood, 0.85f));
                set(LOG_TOP, x, y, shade(c, 0.95f + rnd.nextFloat() * 0.1f));
            }

        noise(LEAVES, rgb(58, 160, 62), 0.16f);
        specks(LEAVES, rgb(40, 120, 45), 14, 3);
        specks(LEAVES, rgb(110, 205, 95), 8, 1);

        int plank = rgb(205, 160, 96);
        for (int y = 0; y < LT; y++) {
            int row = y / 4;
            for (int x = 0; x < LT; x++) {
                int c = shade(plank, 0.93f + rnd.nextFloat() * 0.12f);
                if (y % 4 == 3) c = shade(plank, 0.62f);
                if ((x + row * 5) % 16 == 0 && y % 4 != 3) c = shade(plank, 0.7f);
                set(PLANKS, x, y, c);
            }
        }

        // vidro: moldura opaca, centro transparente (descartado no shader)
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(GLASS, x, y, edge ? rgb(200, 235, 250) : 0);
            }
        line(GLASS, 3, 6, 6, 3, 1, rgb(235, 250, 255));
        line(GLASS, 4, 9, 9, 4, 1, rgb(235, 250, 255));

        noise(WATER, rgb(50, 120, 230), 0.08f);
        for (int i = 0; i < 6; i++) {
            int y = rnd.nextInt(LT), x = rnd.nextInt(10);
            for (int k = 0; k < 5; k++) set(WATER, x + k, y, rgb(110, 175, 250));
        }

        copy(STONE, COAL_ORE);
        specks(COAL_ORE, rgb(35, 35, 40), 6, 5);
        copy(STONE, IRON_ORE);
        specks(IRON_ORE, rgb(225, 170, 125), 6, 5);

        noise(BEDROCK, rgb(55, 55, 60), 0.25f);
        specks(BEDROCK, rgb(20, 20, 22), 10, 4);

        int brick = rgb(196, 78, 60), mortar = rgb(205, 200, 190);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                int row = y / 4;
                boolean m = y % 4 == 3 || (x + (row % 2) * 4) % 8 == 7;
                set(BRICK, x, y, m ? mortar : shade(brick, 0.9f + rnd.nextFloat() * 0.18f));
            }

        noise(SNOW, rgb(244, 250, 255), 0.04f);
        specks(SNOW, rgb(215, 232, 248), 8, 2);

        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                int row = y / 8;
                boolean m = y % 8 == 7 || (x + row * 8) % 16 == 15;
                set(STONE_BRICK, x, y, m ? rgb(85, 88, 95) : shade(stone, 0.95f + rnd.nextFloat() * 0.12f));
            }

        colorBlock(C_RED, rgb(232, 58, 64));
        colorBlock(C_BLUE, rgb(52, 120, 240));
        colorBlock(C_YELLOW, rgb(252, 206, 48));
        colorBlock(C_WHITE, rgb(245, 245, 245));
        colorBlock(C_BLACK, rgb(40, 40, 46));
        colorBlock(C_GREEN, rgb(70, 200, 90));

        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean frame = x <= 1 || y <= 1 || x >= 14 || y >= 14;
                float d = (float) Math.sqrt((x - 7.5f) * (x - 7.5f) + (y - 7.5f) * (y - 7.5f));
                int glow = rgb(255, (int) (245 - d * 9), (int) (170 - d * 16));
                set(LAMP, x, y, frame ? rgb(90, 62, 40) : glow);
            }

        // minerios e blocos nobres -------------------------------------
        copy(STONE, GOLD_ORE);
        specks(GOLD_ORE, rgb(250, 215, 60), 6, 5);
        copy(STONE, DIAMOND_ORE);
        specks(DIAMOND_ORE, rgb(90, 235, 230), 6, 4);
        metalBlock(GOLD_BLOCK, rgb(250, 205, 50));
        metalBlock(DIAMOND_BLOCK, rgb(95, 225, 220));

        // tocha: cabo nas colunas 7-8, chama nas linhas 6-8 (o mesher usa UV pelo recorte da caixa)
        clear(TORCH);
        for (int y = 9; y < 16; y++) {
            set(TORCH, 7, y, rgb(140, 95, 50));
            set(TORCH, 8, y, rgb(110, 72, 38));
        }
        set(TORCH, 7, 6, rgb(255, 250, 200));
        set(TORCH, 8, 6, rgb(255, 230, 120));
        set(TORCH, 7, 7, rgb(255, 210, 80));
        set(TORCH, 8, 7, rgb(255, 180, 40));
        set(TORCH, 7, 8, rgb(240, 130, 30));
        set(TORCH, 8, 8, rgb(220, 110, 20));

        // escada de mao: transparente com trilhos e degraus
        clear(LADDER);
        int lw = rgb(170, 125, 70), ld = rgb(115, 80, 42);
        for (int y = 0; y < 16; y++) {
            set(LADDER, 2, y, ld);
            set(LADDER, 3, y, lw);
            set(LADDER, 12, y, lw);
            set(LADDER, 13, y, ld);
        }
        for (int y = 1; y < 16; y += 4)
            for (int x = 4; x < 12; x++) {
                set(LADDER, x, y, lw);
                set(LADDER, x, y + 1, ld);
            }

        // bancada
        copy(PLANKS, TABLE_SIDE);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 3; y++) set(TABLE_SIDE, x, y, shade(rgb(150, 105, 60), 0.9f + rnd.nextFloat() * 0.15f));
        copy(TABLE_SIDE, TABLE_FRONT);
        for (int y = 5; y < 14; y++) {
            set(TABLE_FRONT, 3, y, rgb(90, 90, 98));
            set(TABLE_FRONT, 4, y, rgb(150, 150, 160));
            set(TABLE_FRONT, 11, y, rgb(110, 70, 38));
        }
        for (int x = 9; x < 14; x++) set(TABLE_FRONT, x, 5, rgb(150, 150, 160));
        noise(TABLE_TOP, rgb(170, 120, 70), 0.06f);
        for (int i = 0; i < 16; i++) {
            set(TABLE_TOP, i, 0, rgb(95, 62, 32));
            set(TABLE_TOP, i, 15, rgb(95, 62, 32));
            set(TABLE_TOP, 0, i, rgb(95, 62, 32));
            set(TABLE_TOP, 15, i, rgb(95, 62, 32));
            set(TABLE_TOP, 5, i, rgb(120, 80, 45));
            set(TABLE_TOP, 10, i, rgb(120, 80, 45));
            set(TABLE_TOP, i, 5, rgb(120, 80, 45));
            set(TABLE_TOP, i, 10, rgb(120, 80, 45));
        }

        // fornalha
        noise(FURNACE_SIDE, rgb(118, 120, 126), 0.08f);
        specks(FURNACE_SIDE, rgb(90, 92, 98), 8, 3);
        copy(FURNACE_SIDE, FURNACE_TOP);
        for (int i = 2; i < 14; i++) {
            set(FURNACE_TOP, i, 2, rgb(80, 80, 86));
            set(FURNACE_TOP, i, 13, rgb(80, 80, 86));
            set(FURNACE_TOP, 2, i, rgb(80, 80, 86));
            set(FURNACE_TOP, 13, i, rgb(80, 80, 86));
        }
        copy(FURNACE_SIDE, FURNACE_FRONT);
        for (int y = 8; y < 14; y++) for (int x = 3; x < 13; x++) set(FURNACE_FRONT, x, y, rgb(30, 28, 28));
        for (int x = 3; x < 13; x++) set(FURNACE_FRONT, x, 7, rgb(75, 75, 80));
        copy(FURNACE_FRONT, FURNACE_LIT);
        for (int y = 9; y < 14; y++)
            for (int x = 4; x < 12; x++)
                if (rnd.nextFloat() < 0.75f) set(FURNACE_LIT, x, y, y > 11 ? rgb(255, 200, 60) : rgb(255, 120, 30));

        // bau
        int cw = rgb(170, 115, 55), cd = rgb(100, 65, 30);
        noise(CHEST_SIDE, cw, 0.08f);
        for (int i = 0; i < 16; i++) {
            set(CHEST_SIDE, i, 0, cd);
            set(CHEST_SIDE, i, 15, cd);
            set(CHEST_SIDE, 0, i, cd);
            set(CHEST_SIDE, 15, i, cd);
            set(CHEST_SIDE, i, 5, cd);
        }
        copy(CHEST_SIDE, CHEST_FRONT);
        for (int y = 4; y < 8; y++) for (int x = 7; x < 9; x++) set(CHEST_FRONT, x, y, rgb(210, 210, 220));
        noise(CHEST_TOP, cw, 0.08f);
        for (int i = 0; i < 16; i++) {
            set(CHEST_TOP, i, 0, cd);
            set(CHEST_TOP, i, 15, cd);
            set(CHEST_TOP, 0, i, cd);
            set(CHEST_TOP, 15, i, cd);
        }

        // cama
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                int c = y < 5 ? rgb(240, 240, 245) : rgb(200, 45, 55);
                if (y == 5) c = rgb(150, 30, 40);
                set(BED_TOP, x, y, shade(c, 0.94f + rnd.nextFloat() * 0.08f));
            }
        copy(PLANKS, BED_SIDE);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                if (y >= 7 && y < 11) set(BED_SIDE, x, y, shade(rgb(200, 45, 55), 0.9f + rnd.nextFloat() * 0.1f));
                else if (y < 7) set(BED_SIDE, x, y, 0);

        // porta
        for (int t = 0; t < 2; t++) {
            int tile = t == 0 ? DOOR_BOTTOM : DOOR_TOP;
            for (int y = 0; y < 16; y++)
                for (int x = 0; x < 16; x++) {
                    int c = shade(rgb(180, 130, 75), 0.92f + rnd.nextFloat() * 0.12f);
                    if (x == 0 || x == 15 || y == 0 || y == 15 || x == 7) c = rgb(120, 82, 45);
                    set(tile, x, y, c);
                }
        }
        for (int y = 3; y < 12; y++)
            for (int x = 2; x < 14; x++)
                if (x != 7) set(DOOR_TOP, x, y, 0); // janela
        set(DOOR_BOTTOM, 12, 2, rgb(60, 60, 66));
        set(DOOR_BOTTOM, 12, 3, rgb(60, 60, 66));

        // terra arada
        noise(FARMLAND, rgb(105, 66, 38), 0.1f);
        for (int y = 1; y < 16; y += 4) for (int x = 0; x < 16; x++) set(FARMLAND, x, y, rgb(75, 46, 26));

        // capim, trigo, flores (pixels transparentes sao descartados)
        clear(TALL_GRASS);
        for (int i = 0; i < 9; i++) {
            float x0 = 1.5f + i * 1.6f, h = 6 + rnd.nextInt(8);
            line(TALL_GRASS, x0, 15, x0 + rnd.nextFloat() * 2 - 1, 15 - h, 0.5f, shade(rgb(90, 185, 70), 0.8f + rnd.nextFloat() * 0.35f));
        }
        for (int st = 0; st < 4; st++) {
            int tile = WHEAT0 + st;
            clear(tile);
            int h = 4 + st * 3;
            int stem = st == 3 ? rgb(200, 170, 70) : rgb(90, 170 - st * 15, 60);
            for (int i = 0; i < 5; i++) {
                float x0 = 2.5f + i * 2.7f;
                line(tile, x0, 15, x0, 15 - h, 0.5f, stem);
                if (st >= 2) {
                    int head = st == 3 ? rgb(230, 195, 80) : rgb(150, 185, 75);
                    for (int k = 0; k < 3; k++) set(tile, Math.round(x0), 15 - h + k, head);
                    set(tile, Math.round(x0) + 1, 16 - h, head);
                }
            }
        }
        flower(FLOWER_RED, rgb(230, 45, 50));
        flower(FLOWER_YELLOW, rgb(250, 215, 50));

        // parkour
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                boolean edge = x <= 1 || y <= 1 || x >= 14 || y >= 14;
                set(CHECKPOINT, x, y, edge ? rgb(30, 170, 120) : shade(rgb(90, 250, 190), 0.92f + rnd.nextFloat() * 0.1f));
                boolean ch = ((x / 4) + (y / 4)) % 2 == 0;
                set(GOAL, x, y, ch ? rgb(255, 215, 60) : rgb(255, 250, 235));
            }
        line(CHECKPOINT, 4, 8, 7, 11, 1, rgb(255, 255, 255));
        line(CHECKPOINT, 7, 11, 12, 4, 1, rgb(255, 255, 255));

        // rachaduras ao quebrar
        for (int st = 0; st < 4; st++) {
            int tile = BREAK0 + st;
            clear(tile);
            Random cr = new Random(77);
            int cracks = 2 + st * 2;
            for (int i = 0; i < cracks; i++) {
                float x = 8, y = 8, a = cr.nextFloat() * 6.283f;
                int len = 3 + st * 2 + cr.nextInt(3);
                for (int k = 0; k < len; k++) {
                    set(tile, Math.round(x), Math.round(y), 0xB0000000);
                    a += cr.nextFloat() - 0.5f;
                    x += (float) Math.cos(a);
                    y += (float) Math.sin(a);
                }
            }
        }

        // itens ----------------------------------------------------------
        int handle = rgb(140, 95, 50);
        clear(I_STICK);
        line(I_STICK, 3, 13, 12, 3, 1.5f, handle);
        outline(I_STICK, rgb(50, 32, 18));
        int[] mat = {rgb(196, 150, 90), rgb(150, 150, 158), rgb(225, 228, 235), rgb(90, 230, 225)};
        for (int t = 0; t < 4; t++) {
            int p = I_TOOLS + t; // picareta
            clear(p);
            line(p, 2, 14, 10, 5, 1.5f, handle);
            for (float s = -1f; s <= 1f; s += 0.05f) {
                float hx = 9.5f + s * 5.2f - s * s * 2.2f, hy = 5.5f + s * 5.2f + s * s * 2.2f;
                set(p, Math.round(hx), Math.round(hy - 1), mat[t]);
                set(p, Math.round(hx + 0.6f), Math.round(hy - 1.6f), mat[t]);
            }
            outline(p, rgb(40, 40, 45));

            int a = I_TOOLS + 4 + t; // machado
            clear(a);
            line(a, 3, 14, 11, 4, 1.5f, handle);
            for (int y = 0; y < LT; y++)
                for (int x = 0; x < LT; x++) {
                    float dx = x - 7f, dy = y - 4.5f;
                    if (dx * dx + dy * dy < 13f && (x + y) < 13) set(a, x, y, mat[t]);
                }
            outline(a, rgb(40, 40, 45));

            int sw = I_TOOLS + 8 + t; // espada
            clear(sw);
            line(sw, 5.5f, 10.5f, 13, 3, 1.5f, mat[t]);
            line(sw, 3, 8, 8, 13, 1f, rgb(90, 60, 35));
            line(sw, 2, 14, 5, 11, 1f, handle);
            outline(sw, rgb(40, 40, 45));

            int sh = I_TOOLS + 12 + t; // pa
            clear(sh);
            line(sh, 3, 13, 9, 7, 1.2f, handle);
            disc(sh, 11, 5, 3f, 3f, mat[t], 0.05f);
            outline(sh, rgb(40, 40, 45));
        }
        clear(I_HOE);
        line(I_HOE, 3, 14, 11, 4, 1.2f, handle);
        line(I_HOE, 8, 3, 13, 3, 1.2f, mat[1]);
        line(I_HOE, 13, 3, 13, 6, 1.2f, mat[1]);
        outline(I_HOE, rgb(40, 40, 45));

        clear(I_COAL);
        disc(I_COAL, 8, 8.5f, 5.5f, 4.5f, rgb(45, 45, 50), 0.25f);
        outline(I_COAL, rgb(15, 15, 15));
        bar(I_IRON_BAR, rgb(200, 202, 210), rgb(245, 245, 250), rgb(70, 70, 80));
        bar(I_GOLD_BAR, rgb(240, 195, 50), rgb(255, 240, 150), rgb(120, 85, 15));
        clear(I_DIAMOND);
        for (int y = 3; y < 14; y++)
            for (int x = 2; x < 14; x++) {
                float w = y < 6 ? 6 : 6 - (y - 6) * 0.8f;
                if (Math.abs(x + 0.5f - 8) <= w) set(I_DIAMOND, x, y, y < 6 ? rgb(170, 250, 245) : rgb(80, 220, 215));
            }
        outline(I_DIAMOND, rgb(20, 90, 95));
        clear(I_FLINT);
        disc(I_FLINT, 8, 9, 4.5f, 5.5f, rgb(60, 60, 66), 0.2f);
        outline(I_FLINT, rgb(20, 20, 24));
        clear(I_LEATHER);
        disc(I_LEATHER, 8, 8, 6, 5.5f, rgb(160, 95, 50), 0.08f);
        outline(I_LEATHER, rgb(70, 40, 20));
        clear(I_SEEDS);
        for (int i = 0; i < 7; i++) {
            int x = 4 + rnd.nextInt(8), y = 4 + rnd.nextInt(8);
            set(I_SEEDS, x, y, rgb(120, 175, 70));
            set(I_SEEDS, x + 1, y, rgb(90, 140, 50));
        }
        outline(I_SEEDS, rgb(40, 60, 20));
        clear(I_WHEAT);
        for (int i = 0; i < 4; i++) {
            float tx = 4.5f + i * 2.3f;
            line(I_WHEAT, 8, 15, tx, 6, 0.4f, rgb(190, 160, 60));
            disc(I_WHEAT, tx, 4.5f, 1.3f, 2.8f, rgb(235, 200, 85), 0.08f);
        }
        line(I_WHEAT, 5, 11, 11, 11, 0.5f, rgb(150, 110, 40));
        outline(I_WHEAT, rgb(110, 80, 20));
        clear(I_BREAD);
        disc(I_BREAD, 8, 9, 6.5f, 3.8f, rgb(200, 135, 60), 0.06f);
        line(I_BREAD, 5, 8, 6, 10, 0.5f, rgb(240, 200, 120));
        line(I_BREAD, 9, 8, 10, 10, 0.5f, rgb(240, 200, 120));
        outline(I_BREAD, rgb(90, 50, 20));
        clear(I_MEAT_RAW);
        disc(I_MEAT_RAW, 8, 8, 6, 4.2f, rgb(225, 85, 95), 0.08f);
        line(I_MEAT_RAW, 5, 7, 11, 9, 0.5f, rgb(250, 190, 190));
        outline(I_MEAT_RAW, rgb(110, 30, 35));
        clear(I_MEAT_COOKED);
        disc(I_MEAT_COOKED, 8, 8, 6, 4.2f, rgb(160, 92, 45), 0.1f);
        line(I_MEAT_COOKED, 5, 7, 11, 9, 0.5f, rgb(110, 60, 30));
        outline(I_MEAT_COOKED, rgb(70, 35, 15));
        apple(I_APPLE, rgb(225, 40, 50), rgb(255, 150, 150));
        apple(I_GOLDEN_APPLE, rgb(245, 200, 40), rgb(255, 250, 190));
        clear(I_BOW);
        for (float a = -1.2f; a <= 1.2f; a += 0.04f)
            set(I_BOW, Math.round(5 + (float) Math.cos(a) * 7), Math.round(8 + (float) Math.sin(a) * 6.5f), rgb(150, 100, 50));
        line(I_BOW, 7.5f, 1.5f, 7.5f, 14.5f, 0.2f, rgb(230, 230, 230));
        outline(I_BOW, rgb(60, 38, 18));
        clear(I_ARROW);
        line(I_ARROW, 3, 13, 12, 4, 0.6f, rgb(150, 110, 70));
        line(I_ARROW, 12, 4, 13, 3, 1f, rgb(90, 90, 96));
        line(I_ARROW, 2, 12, 4, 14, 0.6f, rgb(240, 240, 240));
        outline(I_ARROW, rgb(40, 40, 45));
        clear(I_DOOR);
        for (int y = 1; y < 15; y++)
            for (int x = 4; x < 12; x++) set(I_DOOR, x, y, (x == 4 || x == 11 || y == 1 || y == 14 || y == 8) ? rgb(120, 82, 45) : rgb(180, 130, 75));
        for (int y = 3; y < 7; y++) for (int x = 6; x < 10; x++) set(I_DOOR, x, y, rgb(150, 210, 240));
        outline(I_DOOR, rgb(60, 40, 20));
        clear(I_BED);
        for (int y = 6; y < 12; y++)
            for (int x = 1; x < 15; x++) set(I_BED, x, y, y < 9 ? (x < 5 ? rgb(240, 240, 245) : rgb(200, 45, 55)) : rgb(170, 120, 70));
        set(I_BED, 1, 12, rgb(120, 80, 45));
        set(I_BED, 14, 12, rgb(120, 80, 45));
        outline(I_BED, rgb(60, 30, 25));

        // armaduras: 3 materiais x 4 pecas
        int[] am = {rgb(165, 100, 55), rgb(205, 208, 215), rgb(90, 230, 225)};
        for (int m = 0; m < 3; m++) {
            for (int p = 0; p < 4; p++) {
                int tile = I_ARMOR + m * 4 + p;
                clear(tile);
                for (int y = 0; y < 16; y++)
                    for (int x = 0; x < 16; x++) {
                        boolean in;
                        if (p == 0) in = y >= 3 && y <= 10 && x >= 3 && x <= 12 && !(y >= 7 && x >= 5 && x <= 10);
                        else if (p == 1) in = y >= 2 && y <= 14 && x >= 2 && x <= 13 && !(y <= 4 && x >= 6 && x <= 9) && !(y >= 6 && (x <= 3 || x >= 12));
                        else if (p == 2) in = y >= 2 && y <= 14 && x >= 3 && x <= 12 && !(y >= 6 && x >= 7 && x <= 8);
                        else in = y >= 7 && y <= 13 && ((x >= 2 && x <= 6) || (x >= 9 && x <= 13)) && !(y <= 9 && (x == 2 || x == 13));
                        if (in) set(tile, x, y, shade(am[m], 0.9f + rnd.nextFloat() * 0.15f));
                    }
                outline(tile, shade(am[m], 0.4f));
            }
        }
        // icone de armadura do HUD
        clear(ARMOR_ICON);
        for (int y = 2; y <= 14; y++)
            for (int x = 2; x <= 13; x++)
                if (!(y <= 4 && x >= 6 && x <= 9) && !(y >= 6 && (x <= 3 || x >= 12))) set(ARMOR_ICON, x, y, rgb(205, 208, 215));
        outline(ARMOR_ICON, rgb(40, 40, 45));

        // criaturas ------------------------------------------------------
        int fur = rgb(160, 112, 70);
        noise(CAPY_FUR, fur, 0.12f);
        copy(CAPY_FUR, CAPY_FACE);
        for (int x = 3; x <= 12; x++) for (int y = 9; y <= 14; y++) set(CAPY_FACE, x, y, shade(fur, 0.75f));
        set(CAPY_FACE, 4, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 5, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 10, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 11, 5, rgb(20, 15, 10));
        set(CAPY_FACE, 6, 11, rgb(40, 25, 15));
        set(CAPY_FACE, 9, 11, rgb(40, 25, 15));

        noise(SHADOW_BODY, rgb(58, 34, 92), 0.2f);
        specks(SHADOW_BODY, rgb(25, 12, 45), 10, 3);
        copy(SHADOW_BODY, SHADOW_FACE);
        for (int x = 3; x <= 5; x++) for (int y = 5; y <= 7; y++) set(SHADOW_FACE, x, y, rgb(80, 255, 230));
        for (int x = 10; x <= 12; x++) for (int y = 5; y <= 7; y++) set(SHADOW_FACE, x, y, rgb(80, 255, 230));
        for (int x = 5; x <= 10; x++) set(SHADOW_FACE, x, 11, rgb(15, 5, 25));

        // jogadores (tela dividida) ---------------------------------------
        int skin = rgb(214, 160, 120), hair = rgb(70, 45, 25);
        noise(SKIN, skin, 0.05f);
        copy(SKIN, FACE);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 4; y++) set(FACE, x, y, shade(hair, 0.9f + (x * 7 + y * 3) % 5 * 0.04f));
        for (int y = 4; y < 7; y++) { set(FACE, 0, y, hair); set(FACE, 15, y, hair); }
        for (int x = 3; x <= 5; x++) for (int y = 7; y <= 8; y++) set(FACE, x, y, x == 3 ? rgb(255, 255, 255) : rgb(40, 60, 140));
        for (int x = 10; x <= 12; x++) for (int y = 7; y <= 8; y++) set(FACE, x, y, x == 12 ? rgb(255, 255, 255) : rgb(40, 60, 140));
        for (int x = 6; x <= 9; x++) set(FACE, x, 12, rgb(150, 80, 70));
        noise(SHIRT1, rgb(40, 160, 200), 0.08f);
        noise(SHIRT2, rgb(240, 138, 36), 0.08f);
        noise(PANTS, rgb(45, 55, 110), 0.1f);

        // 2.5: criaturas novas ------------------------------------------
        // Arqueiro Sombrio: capa com capuz cor de musgo escuro, rosto na sombra com olhos acesos
        int cloak = rgb(52, 70, 58);
        noise(ARCHER_BODY, cloak, 0.1f);
        for (int y = 0; y < 16; y++) {
            set(ARCHER_BODY, 7, y, shade(cloak, 0.7f));
            if (y % 5 == 2) for (int x = 2; x <= 13; x++) set(ARCHER_BODY, x, y, shade(cloak, 0.82f));
        }
        for (int x = 0; x < 16; x++) set(ARCHER_BODY, x, 15, rgb(150, 120, 60));
        noise(ARCHER_FACE, cloak, 0.08f);
        for (int x = 3; x <= 12; x++) for (int y = 4; y <= 13; y++) set(ARCHER_FACE, x, y, rgb(14, 12, 18));
        for (int x = 4; x <= 6; x++) set(ARCHER_FACE, x, 8, rgb(255, 150, 40));
        for (int x = 9; x <= 11; x++) set(ARCHER_FACE, x, 8, rgb(255, 150, 40));
        set(ARCHER_FACE, 5, 7, rgb(255, 210, 120));
        set(ARCHER_FACE, 10, 7, rgb(255, 210, 120));
        // Estourao: cabaca laranja com gomos e rosto entalhado
        int gourd = rgb(226, 120, 36);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                float f = 0.92f + rnd.nextFloat() * 0.1f;
                if (x % 5 == 0) f *= 0.72f;
                set(BOOMER_BODY, x, y, shade(gourd, f));
            }
        copy(BOOMER_BODY, BOOMER_FACE);
        int glow = rgb(255, 236, 90);
        for (int k = 0; k < 3; k++) {
            for (int x = 3 + k; x <= 5 - k + 2; x++) set(BOOMER_FACE, x, 5 + k, glow);
            for (int x = 9 + k; x <= 11 - k + 2; x++) set(BOOMER_FACE, x, 5 + k, glow);
        }
        for (int x = 3; x <= 12; x++) set(BOOMER_FACE, x, 11, glow);
        for (int x = 4; x <= 11; x += 2) set(BOOMER_FACE, x, 12, glow);
        for (int x = 5; x <= 11; x += 2) set(BOOMER_FACE, x, 10, glow);
        noise(CHICKEN_BODY, rgb(245, 245, 240), 0.05f);
        copy(CHICKEN_BODY, CHICKEN_FACE);
        set(CHICKEN_FACE, 4, 5, rgb(15, 15, 15));
        set(CHICKEN_FACE, 11, 5, rgb(15, 15, 15));
        for (int x = 6; x <= 9; x++) for (int y = 7; y <= 9; y++) set(CHICKEN_FACE, x, y, rgb(240, 170, 40));
        for (int x = 7; x <= 8; x++) for (int y = 10; y <= 12; y++) set(CHICKEN_FACE, x, y, rgb(210, 40, 40));

        // 2.5: biomas ------------------------------------------------------
        noise(CACTUS_SIDE, rgb(70, 140, 55), 0.08f);
        for (int y = 0; y < 16; y++) {
            set(CACTUS_SIDE, 0, y, rgb(45, 100, 35));
            set(CACTUS_SIDE, 15, y, rgb(45, 100, 35));
            if (y % 4 == 1) { set(CACTUS_SIDE, 4, y, rgb(230, 230, 190)); set(CACTUS_SIDE, 11, y + 2 > 15 ? y : y + 2, rgb(230, 230, 190)); }
            set(CACTUS_SIDE, 7, y, rgb(60, 125, 48));
        }
        noise(CACTUS_TOP, rgb(80, 155, 62), 0.08f);
        disc(CACTUS_TOP, 7.5f, 7.5f, 2.5f, 2.5f, rgb(110, 185, 80), 0.05f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            set(ICE, x, y, shade(rgb(150, 195, 240), 0.93f + rnd.nextFloat() * 0.1f));
        line(ICE, 2, 12, 8, 6, 0.4f, rgb(210, 235, 255));
        line(ICE, 9, 14, 14, 9, 0.4f, rgb(210, 235, 255));
        noise(SWAMP_TOP, rgb(80, 110, 50), 0.14f);
        copy(DIRT, SWAMP_SIDE);
        for (int x = 0; x < 16; x++) {
            int d = 3 + (x * 7) % 3;
            for (int y = 0; y < d; y++) set(SWAMP_SIDE, x, y, shade(rgb(80, 110, 50), 0.9f + rnd.nextFloat() * 0.15f));
        }
        clear(DEAD_BUSH);
        int bush = rgb(140, 100, 55);
        line(DEAD_BUSH, 8, 15, 8, 8, 0.5f, bush);
        line(DEAD_BUSH, 8, 10, 4, 5, 0.4f, bush);
        line(DEAD_BUSH, 8, 9, 12, 4, 0.4f, bush);
        line(DEAD_BUSH, 6, 8, 3, 9, 0.3f, bush);
        line(DEAD_BUSH, 10, 7, 13, 8, 0.3f, bush);
        copy(DIRT, SNOW_SIDE);
        for (int x = 0; x < 16; x++) {
            int d = 3 + (x * 5) % 3;
            for (int y = 0; y < d; y++) set(SNOW_SIDE, x, y, shade(rgb(240, 245, 250), 0.95f + rnd.nextFloat() * 0.05f));
        }
        clear(RAIN);
        for (int i = 0; i < 6; i++) {
            int x = 1 + i * 3 % 15, y = (i * 7) % 10;
            line(RAIN, x, y, x, y + 5, 0.3f, 0xB0B4C8FF);
        }
        clear(SNOWFLAKE);
        for (int i = 0; i < 7; i++) {
            int x = (i * 5 + 2) % 15, y = (i * 9 + 1) % 15;
            set(SNOWFLAKE, x, y, 0xF0FFFFFF);
            set(SNOWFLAKE, x + 1, y, 0xC0FFFFFF);
        }
        copy(COBBLE, MOSSY);
        specks(MOSSY, rgb(70, 120, 50), 18, 2);
        clear(XP_ORB);
        disc(XP_ORB, 7.5f, 7.5f, 5f, 5f, rgb(170, 240, 60), 0.1f);
        disc(XP_ORB, 6.5f, 6.5f, 2f, 2f, rgb(240, 255, 170), 0.05f);
        outline(XP_ORB, rgb(60, 110, 20));

        // 2.5: itens ---------------------------------------------------------
        clear(I_FEATHER);
        line(I_FEATHER, 4, 13, 12, 3, 0.4f, rgb(200, 200, 190));
        for (int i = 0; i < 7; i++) {
            float t = 4 + i * 1.1f;
            line(I_FEATHER, t + 1, 13 - i * 1.4f - 1, t + 3.5f, 13 - i * 1.4f - 3, 0.5f, rgb(250, 250, 245));
            line(I_FEATHER, t - 1, 13 - i * 1.4f - 2, t + 0.5f, 13 - i * 1.4f - 4.5f, 0.5f, rgb(235, 235, 230));
        }
        outline(I_FEATHER, rgb(90, 90, 85));
        clear(I_ROD);
        line(I_ROD, 3, 14, 13, 2, 0.6f, rgb(120, 80, 40));
        line(I_ROD, 13, 2, 13, 11, 0.25f, rgb(220, 220, 220));
        set(I_ROD, 13, 12, rgb(200, 40, 40));
        outline(I_ROD, rgb(40, 30, 20));
        int[] fish = {rgb(120, 150, 175), rgb(200, 140, 80)};
        int[] fishT = {I_FISH_RAW, I_FISH_COOKED};
        for (int k = 0; k < 2; k++) {
            int t = fishT[k];
            clear(t);
            disc(t, 7, 8, 5f, 3f, fish[k], 0.08f);
            for (int y = 5; y <= 11; y++) for (int x = 12; x <= 14; x++) if (Math.abs(y - 8) <= x - 11) set(t, x, y, shade(fish[k], 0.85f));
            set(t, 4, 7, rgb(20, 20, 20));
            outline(t, shade(fish[k], 0.4f));
        }

        generate26();

        // interface ------------------------------------------------------
        heart(HEART_FULL, rgb(235, 40, 50), 16);
        heart(HEART_HALF, rgb(235, 40, 50), 8);
        heart(HEART_EMPTY, rgb(235, 40, 50), 0);
        drumstick(FOOD_FULL, 16);
        drumstick(FOOD_HALF, 8);
        drumstick(FOOD_EMPTY, 0);

        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) set(WHITE, x, y, 0xFFFFFFFF);
    }

    private void metalBlock(int tile, int c) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(tile, x, y, edge ? shade(c, 0.7f) : shade(c, 0.95f + rnd.nextFloat() * 0.1f));
            }
        line(tile, 3, 5, 5, 3, 0.5f, shade(c, 1.25f));
        line(tile, 3, 9, 9, 3, 0.5f, shade(c, 1.2f));
    }

    /** Blocos, itens e criaturas novos da versao 2.6. */
    private void monsters261() {
        // Sombra (zumbi): pele verde, blusa azul rasgada, calca azul-arroxeada, rosto com olhos fundos e boca de dentes
        int skin = rgb(86, 142, 70), skinD = rgb(52, 98, 44);
        noise(SHADOW_BODY, skin, 0.12f);
        specks(SHADOW_BODY, skinD, 8, 2);
        noise(SHADOW_HEAD, skin, 0.1f);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 5; y++) set(SHADOW_HEAD, x, y, shade(rgb(38, 64, 30), 0.85f + ((x * 5 + y * 3) % 4) * 0.06f));
        for (int x = 0; x < 16; x += 3) set(SHADOW_HEAD, x, 5, rgb(38, 64, 30));
        copy(SHADOW_HEAD, SHADOW_FACE);
        for (int x = 2; x <= 13; x++) set(SHADOW_FACE, x, 6, skinD);          // sobrancelha franzida
        for (int x = 3; x <= 6; x++) for (int y = 7; y <= 9; y++) set(SHADOW_FACE, x, y, rgb(18, 26, 14));
        for (int x = 9; x <= 12; x++) for (int y = 7; y <= 9; y++) set(SHADOW_FACE, x, y, rgb(18, 26, 14));
        for (int x = 4; x <= 5; x++) set(SHADOW_FACE, x, 8, rgb(236, 230, 120));
        for (int x = 10; x <= 11; x++) set(SHADOW_FACE, x, 8, rgb(236, 230, 120));
        for (int x = 7; x <= 8; x++) set(SHADOW_FACE, x, 10, skinD);            // nariz
        for (int x = 4; x <= 11; x++) for (int y = 12; y <= 13; y++) set(SHADOW_FACE, x, y, rgb(24, 30, 18));
        for (int x = 5; x <= 10; x += 2) { set(SHADOW_FACE, x, 12, rgb(225, 220, 200)); set(SHADOW_FACE, x + 1, 13, rgb(225, 220, 200)); }
        int cloth = rgb(42, 118, 176); // blusa azul
        noise(SHADOW_SHIRT, cloth, 0.1f);
        for (int x = 0; x < 16; x++) {
            int tear = 11 + ((x * 7) % 5);                                       // barra rasgada
            for (int y = tear; y < 16; y++) set(SHADOW_SHIRT, x, y, get(SHADOW_BODY, x, y));
        }
        for (int y = 2; y < 10; y++) set(SHADOW_SHIRT, 7, y, shade(cloth, 0.65f));
        set(SHADOW_SHIRT, 4, 4, shade(cloth, 0.7f)); set(SHADOW_SHIRT, 11, 6, shade(cloth, 0.7f)); set(SHADOW_SHIRT, 5, 8, shade(cloth, 0.75f));
        int pants = rgb(64, 54, 138); // calca azul-arroxeada
        noise(SHADOW_LEGS, pants, 0.1f);
        for (int y = 0; y < 16; y++) set(SHADOW_LEGS, 7, y, shade(pants, 0.7f));
        for (int x = 0; x < 16; x++) for (int y = 13; y < 16; y++) set(SHADOW_LEGS, x, y, rgb(28, 22, 20));
        noise(GLOW_CYAN, rgb(110, 255, 240), 0.05f);
        noise(GLOW_ORANGE, rgb(255, 170, 50), 0.05f);
        // Arqueiro: capuz com dobras, calca de couro, aljava
        int cloak = rgb(52, 70, 58);
        noise(ARCHER_HOOD, cloak, 0.1f);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if ((x + y) % 6 == 0) set(ARCHER_HOOD, x, y, shade(cloak, 0.75f));
        for (int x = 0; x < 16; x++) set(ARCHER_HOOD, x, 15, shade(cloak, 0.6f));
        noise(ARCHER_LEGS, rgb(96, 72, 46), 0.1f);
        for (int y = 0; y < 16; y++) set(ARCHER_LEGS, 7, y, rgb(70, 50, 30));
        for (int x = 0; x < 16; x++) { set(ARCHER_LEGS, x, 0, rgb(150, 120, 60)); for (int y = 12; y < 16; y++) set(ARCHER_LEGS, x, y, rgb(48, 36, 26)); }
        noise(QUIVER, rgb(120, 78, 40), 0.1f);
        for (int x = 0; x < 16; x++) { set(QUIVER, x, 3, rgb(80, 50, 25)); set(QUIVER, x, 12, rgb(80, 50, 25)); }
        // Estourao: talo verde das pernas
        noise(BOOMER_LEG, rgb(70, 130, 50), 0.12f);
        for (int y = 0; y < 16; y += 4) for (int x = 0; x < 16; x++) set(BOOMER_LEG, x, y, rgb(50, 100, 36));
        // gomos da cabaca com brilho em cima
        for (int x = 0; x < 16; x++) for (int y = 0; y < 3; y++) set(BOOMER_BODY, x, y, shade(get(BOOMER_BODY, x, y), 1.12f));
    }

    private void generate26() {
        monsters261();
        // lava: redemoinhos suaves de laranja a amarelo, sem riscos duros (repete sem emenda)
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                double a = x * Math.PI / 8, b = y * Math.PI / 8;
                double v = Math.sin(a + Math.sin(b) * 1.3) * 0.5 + Math.sin(b * 2 + Math.cos(a) * 1.1) * 0.35 + Math.sin(a * 2 - b) * 0.15;
                float t = (float) (v * 0.5 + 0.5); // 0..1
                int r = 205 + (int) (50 * t), gg = 70 + (int) (140 * t * t), bb = 15 + (int) (45 * t * t * t);
                set(LAVA, x, y, rgb(Math.min(255, r), Math.min(255, gg), bb));
            }
        // muda
        clear(SAPLING);
        line(SAPLING, 8, 15, 8, 8, 0.6f, rgb(110, 75, 40));
        disc(SAPLING, 8, 6.5f, 4.5f, 4f, rgb(60, 150, 45), 0.18f);
        disc(SAPLING, 5.5f, 9.5f, 2.2f, 1.8f, rgb(70, 165, 50), 0.15f);
        disc(SAPLING, 10.5f, 9f, 2.2f, 1.8f, rgb(70, 165, 50), 0.15f);
        // las: textura de fios
        for (int k = 0; k < 8; k++) {
            int t = WOOL0 + k, c = WOOL_RGB[k];
            for (int y = 0; y < LT; y++)
                for (int x = 0; x < LT; x++) {
                    float f = 0.93f + rnd.nextFloat() * 0.1f;
                    if (((x + y * 3) & 3) == 0) f -= 0.07f;
                    if (((x * 2 + y) % 5) == 0) f += 0.05f;
                    set(t, x, y, shade(c, f));
                }
        }
        flower(FLOWER_BLUE, rgb(70, 110, 230));
        // esmeralda
        copy(STONE, EMERALD_ORE);
        for (int i = 0; i < 4; i++) {
            int cx = 2 + rnd.nextInt(11), cy = 2 + rnd.nextInt(11);
            set(EMERALD_ORE, cx, cy, rgb(40, 200, 90));
            set(EMERALD_ORE, cx + 1, cy, rgb(25, 150, 65));
            set(EMERALD_ORE, cx, cy + 1, rgb(25, 150, 65));
            set(EMERALD_ORE, cx + 1, cy + 1, rgb(120, 240, 150));
        }
        // gerador de monstros: grade escura com chama
        clear(SPAWNER);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++)
                if (x % 5 == 0 || y % 5 == 0 || x == 15 || y == 15) set(SPAWNER, x, y, shade(rgb(40, 50, 70), 0.9f + rnd.nextFloat() * 0.2f));
        disc(SPAWNER, 8, 9, 2.5f, 3.5f, rgb(150, 60, 200), 0.2f);
        // mesa de encantamento
        noise(ENCH_TOP, rgb(150, 30, 40), 0.06f);
        for (int x = 1; x < 15; x++) { set(ENCH_TOP, x, 1, rgb(220, 180, 60)); set(ENCH_TOP, x, 14, rgb(220, 180, 60)); }
        for (int y = 1; y < 15; y++) { set(ENCH_TOP, 1, y, rgb(220, 180, 60)); set(ENCH_TOP, 14, y, rgb(220, 180, 60)); }
        disc(ENCH_TOP, 8, 8, 3.5f, 2.5f, rgb(240, 235, 210), 0.05f);
        line(ENCH_TOP, 8, 5.5f, 8, 10.5f, 0.3f, rgb(120, 90, 60));
        noise(ENCH_SIDE, rgb(40, 30, 50), 0.12f);
        for (int x = 0; x < LT; x++) for (int y = 0; y < 4; y++) set(ENCH_SIDE, x, y, shade(rgb(150, 30, 40), 0.9f + rnd.nextFloat() * 0.15f));
        for (int i = 0; i < 6; i++) set(ENCH_SIDE, 2 + rnd.nextInt(12), 6 + rnd.nextInt(8), rgb(120, 200, 255));
        noise(ENCH_BOTTOM, rgb(40, 30, 50), 0.1f);
        // placa (icone) e face com linhas
        clear(I_SIGN);
        for (int y = 2; y <= 9; y++) for (int x = 1; x <= 14; x++) set(I_SIGN, x, y, shade(rgb(185, 145, 85), 0.92f + rnd.nextFloat() * 0.12f));
        line(I_SIGN, 7.5f, 10, 7.5f, 15, 0.8f, rgb(120, 85, 45));
        for (int x = 3; x <= 12; x += 1) { set(I_SIGN, x, 4, rgb(80, 55, 30)); if (x < 10) set(I_SIGN, x, 7, rgb(80, 55, 30)); }
        outline(I_SIGN, rgb(60, 40, 20));
        copy(PLANKS, SIGN_FACE);
        for (int x = 3; x <= 12; x++) { set(SIGN_FACE, x, 5, rgb(70, 48, 26)); set(SIGN_FACE, x, 8, rgb(70, 48, 26)); if (x < 10) set(SIGN_FACE, x, 11, rgb(70, 48, 26)); }
        // baldes
        int[] bt = {I_BUCKET, I_BUCKET_WATER, I_BUCKET_LAVA};
        int[] bc = {0, rgb(60, 110, 220), rgb(240, 120, 30)};
        for (int k = 0; k < 3; k++) {
            int t = bt[k];
            clear(t);
            for (int y = 5; y <= 14; y++) {
                int half = 6 - (y - 5) / 3;
                for (int x = 8 - half; x < 8 + half; x++) set(t, x, y, shade(rgb(190, 195, 205), x < 8 ? 1.05f : 0.85f));
            }
            for (int x = 2; x < 14; x++) set(t, x, 5, rgb(120, 125, 135));
            if (k > 0) for (int x = 3; x < 13; x++) { set(t, x, 6, bc[k]); set(t, x, 7, shade(bc[k], 0.85f)); }
            line(t, 3, 5, 5, 1.5f, 0.3f, rgb(110, 110, 120));
            line(t, 13, 5, 11, 1.5f, 0.3f, rgb(110, 110, 120));
            line(t, 5, 1.5f, 11, 1.5f, 0.3f, rgb(110, 110, 120));
            outline(t, rgb(50, 52, 60));
        }
        // escudo
        clear(I_SHIELD);
        for (int y = 2; y <= 14; y++) {
            int half = y < 10 ? 6 : 6 - (y - 9);
            for (int x = 8 - half; x < 8 + half; x++) set(I_SHIELD, x, y, shade(rgb(150, 105, 60), 0.9f + rnd.nextFloat() * 0.15f));
        }
        line(I_SHIELD, 8, 2, 8, 14, 0.4f, rgb(170, 175, 185));
        line(I_SHIELD, 2, 7, 14, 7, 0.4f, rgb(170, 175, 185));
        outline(I_SHIELD, rgb(60, 62, 70));
        // tesoura
        clear(I_SHEARS);
        line(I_SHEARS, 4, 12, 11, 4, 0.5f, rgb(200, 205, 215));
        line(I_SHEARS, 5, 4, 12, 12, 0.5f, rgb(170, 175, 185));
        disc(I_SHEARS, 4, 12.5f, 2f, 2f, rgb(200, 60, 50), 0);
        disc(I_SHEARS, 12, 12.5f, 2f, 2f, rgb(200, 60, 50), 0);
        outline(I_SHEARS, rgb(50, 50, 55));
        // barco
        clear(I_BOAT);
        for (int y = 7; y <= 12; y++) {
            int in = (y - 7) / 2;
            for (int x = 1 + in; x <= 14 - in; x++) set(I_BOAT, x, y, shade(rgb(160, 115, 65), y == 7 ? 1.15f : 0.9f + rnd.nextFloat() * 0.1f));
        }
        for (int x = 3; x <= 12; x++) set(I_BOAT, x, 8, rgb(100, 70, 40));
        outline(I_BOAT, rgb(60, 40, 20));
        // esmeralda (item)
        clear(I_EMERALD);
        for (int y = 3; y <= 13; y++) {
            int half = y <= 8 ? (y - 2) : (14 - y);
            for (int x = 8 - half / 2 - 1; x <= 8 + half / 2; x++) set(I_EMERALD, x, y, shade(rgb(40, 190, 90), x < 8 ? 1.15f : 0.85f));
        }
        set(I_EMERALD, 7, 5, rgb(200, 255, 210));
        outline(I_EMERALD, rgb(10, 70, 35));
        // bussola
        clear(I_COMPASS);
        disc(I_COMPASS, 8, 8, 6f, 6f, rgb(150, 155, 165), 0);
        disc(I_COMPASS, 8, 8, 4.6f, 4.6f, rgb(235, 230, 215), 0);
        line(I_COMPASS, 8, 8, 8, 4, 0.5f, rgb(210, 40, 40));
        line(I_COMPASS, 8, 8, 8, 12, 0.5f, rgb(60, 60, 70));
        outline(I_COMPASS, rgb(50, 50, 55));
        // mapa
        clear(I_MAP);
        for (int y = 2; y <= 13; y++) for (int x = 2; x <= 13; x++) set(I_MAP, x, y, shade(rgb(225, 210, 160), 0.94f + rnd.nextFloat() * 0.1f));
        disc(I_MAP, 6, 7, 2.5f, 2f, rgb(90, 160, 70), 0.1f);
        disc(I_MAP, 10, 10, 2.5f, 2f, rgb(80, 130, 210), 0.1f);
        set(I_MAP, 9, 5, rgb(200, 40, 40));
        outline(I_MAP, rgb(110, 90, 50));
        // osso
        clear(I_BONE);
        line(I_BONE, 4, 12, 12, 4, 1f, rgb(235, 232, 220));
        disc(I_BONE, 3.5f, 11.5f, 1.6f, 1.6f, rgb(235, 232, 220), 0);
        disc(I_BONE, 5f, 13f, 1.6f, 1.6f, rgb(235, 232, 220), 0);
        disc(I_BONE, 11f, 3f, 1.6f, 1.6f, rgb(235, 232, 220), 0);
        disc(I_BONE, 13f, 4.5f, 1.6f, 1.6f, rgb(235, 232, 220), 0);
        outline(I_BONE, rgb(90, 88, 80));
        // totem
        clear(I_TOTEM);
        for (int y = 3; y <= 14; y++) for (int x = 5; x <= 10; x++) set(I_TOTEM, x, y, shade(rgb(230, 180, 50), 0.9f + rnd.nextFloat() * 0.15f));
        set(I_TOTEM, 6, 5, rgb(30, 160, 80)); set(I_TOTEM, 9, 5, rgb(30, 160, 80));
        for (int x = 6; x <= 9; x++) set(I_TOTEM, x, 8, rgb(120, 80, 20));
        line(I_TOTEM, 2, 9, 5, 9, 0.5f, rgb(230, 180, 50));
        line(I_TOTEM, 10, 9, 13, 9, 0.5f, rgb(230, 180, 50));
        outline(I_TOTEM, rgb(90, 60, 10));
        // livro (receitas)
        clear(I_BOOK);
        for (int y = 2; y <= 13; y++) for (int x = 3; x <= 12; x++) set(I_BOOK, x, y, x == 3 ? rgb(90, 50, 30) : shade(rgb(140, 70, 40), 0.95f + rnd.nextFloat() * 0.1f));
        for (int y = 3; y <= 12; y++) set(I_BOOK, 12, y, rgb(240, 235, 220));
        for (int x = 6; x <= 10; x++) set(I_BOOK, x, 5, rgb(230, 190, 80));
        outline(I_BOOK, rgb(50, 25, 15));
        // cachorro
        noise(DOG_FUR, rgb(200, 190, 175), 0.08f);
        copy(DOG_FUR, DOG_FACE);
        for (int x = 5; x <= 10; x++) for (int y = 9; y <= 13; y++) set(DOG_FACE, x, y, shade(rgb(225, 218, 205), 0.97f + rnd.nextFloat() * 0.06f));
        set(DOG_FACE, 4, 6, rgb(25, 25, 25)); set(DOG_FACE, 11, 6, rgb(25, 25, 25));
        set(DOG_FACE, 7, 10, rgb(30, 25, 25)); set(DOG_FACE, 8, 10, rgb(30, 25, 25));
        // ovelha
        noise(SHEEP_FACE, rgb(215, 190, 170), 0.06f);
        set(SHEEP_FACE, 4, 6, rgb(25, 25, 25)); set(SHEEP_FACE, 11, 6, rgb(25, 25, 25));
        set(SHEEP_FACE, 4, 5, rgb(250, 250, 250)); set(SHEEP_FACE, 11, 5, rgb(250, 250, 250));
        for (int x = 6; x <= 9; x++) set(SHEEP_FACE, x, 11, rgb(170, 120, 110));
        noise(SHEEP_SKIN, rgb(220, 200, 185), 0.05f);
        // morador
        noise(VILLAGER_BODY, rgb(120, 80, 50), 0.1f);
        for (int y = 0; y < LT; y++) set(VILLAGER_BODY, 7, y, rgb(90, 60, 35));
        noise(VILLAGER_FACE, rgb(205, 160, 125), 0.05f);
        for (int x = 3; x <= 12; x++) for (int y = 0; y <= 2; y++) set(VILLAGER_FACE, x, y, rgb(70, 45, 25));
        set(VILLAGER_FACE, 5, 6, rgb(40, 110, 60)); set(VILLAGER_FACE, 10, 6, rgb(40, 110, 60));
        for (int y = 7; y <= 11; y++) { set(VILLAGER_FACE, 7, y, rgb(180, 130, 100)); set(VILLAGER_FACE, 8, y, rgb(180, 130, 100)); }
        for (int x = 5; x <= 10; x++) set(VILLAGER_FACE, x, 13, rgb(120, 70, 50));
        // guardiao (chefe)
        noise(BOSS_BODY, rgb(35, 30, 55), 0.15f);
        specks(BOSS_BODY, rgb(110, 60, 170), 10, 3);
        noise(BOSS_FACE, rgb(30, 25, 45), 0.12f);
        for (int x = 3; x <= 6; x++) { set(BOSS_FACE, x, 6, rgb(255, 60, 220)); set(BOSS_FACE, x, 7, rgb(255, 140, 240)); }
        for (int x = 9; x <= 12; x++) { set(BOSS_FACE, x, 6, rgb(255, 60, 220)); set(BOSS_FACE, x, 7, rgb(255, 140, 240)); }
        for (int x = 5; x <= 10; x++) set(BOSS_FACE, x, 12, rgb(10, 5, 20));
        generate27();
    }

    /** Olhos 2x2 com brilho, no padrao dos rostos cubicos. */
    private void eyes(int t, int y, int xl, int xr, int iris) {
        for (int k = 0; k < 2; k++) {
            int x = k == 0 ? xl : xr;
            set(t, x, y, rgb(245, 245, 245)); set(t, x + 1, y, iris);
            set(t, x, y + 1, rgb(245, 245, 245)); set(t, x + 1, y + 1, shade(iris, 0.6f));
        }
    }

    private void rect(int t, int x0, int y0, int x1, int y1, int c, float var) {
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++) set(t, x, y, shade(c, 1f - var + rnd.nextFloat() * var * 2));
    }

    /** Copia um icone de ferro trocando o metal cinza por cobre. */
    private void toCopper(int from, int to) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                int c = get(from, x, y);
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                if ((c >>> 24) != 0 && Math.abs(r - g) < 14 && Math.abs(g - b) < 18 && r > 70) {
                    float f = r / 200f;
                    c = rgb((int) (230 * f), (int) (130 * f), (int) (80 * f));
                }
                set(to, x, y, c);
            }
    }

    // ---------------------------------------------------------------- 2.9: rostos mais expressivos
    private static final int EYE_W = 0xFFF8F8F4;

    /** Olho 3x2: branco do lado de fora, pupila 2x2 com brilho. left = olho esquerdo da textura. */
    private void eye3(int t, int x, int y, int iris, boolean left) {
        int wx = left ? x : x + 2, px = left ? x + 1 : x;
        set(t, wx, y, EYE_W); set(t, wx, y + 1, EYE_W);
        set(t, px, y, iris); set(t, px + 1, y, iris);
        set(t, px, y + 1, shade(iris, 0.55f)); set(t, px + 1, y + 1, shade(iris, 0.55f));
        set(t, left ? px + 1 : px, y, rgb(255, 255, 255)); // brilho do lado de dentro
    }

    /** Pupila escura com iris colorida (gato, raposa, cabra). */
    private void slitEye(int t, int x, int y, int iris, int pupil) {
        rect(t, x, y, x + 2, y + 1, iris, 0);
        set(t, x + 1, y, pupil); set(t, x + 1, y + 1, pupil);
        set(t, x, y, shade(iris, 1.25f));
    }

    /** Sombra suave acima dos olhos (sobrancelha). */
    private void brow(int t, int x0, int x1, int y, float f) {
        for (int x = x0; x <= x1; x++) set(t, x, y, shade(get(t, x, y), f));
    }

    private void faces29() {
        int black = rgb(22, 20, 20), dark = rgb(45, 30, 25);
        // capivara: olhos pequenos e altos, focinho largo e escuro com narinas e boca
        copy(CAPY_FUR, CAPY_FACE);
        rect(CAPY_FACE, 2, 8, 13, 15, rgb(105, 70, 45), 0.05f);
        rect(CAPY_FACE, 3, 7, 12, 7, rgb(120, 82, 52), 0.04f);
        eye3(CAPY_FACE, 2, 4, dark, true); eye3(CAPY_FACE, 11, 4, dark, false);
        brow(CAPY_FACE, 2, 5, 3, 0.8f); brow(CAPY_FACE, 10, 13, 3, 0.8f);
        rect(CAPY_FACE, 5, 9, 6, 10, rgb(45, 28, 18), 0); rect(CAPY_FACE, 9, 9, 10, 10, rgb(45, 28, 18), 0);
        for (int x = 5; x <= 10; x++) set(CAPY_FACE, x, 13, rgb(60, 38, 25));
        set(CAPY_FACE, 7, 12, rgb(60, 38, 25)); set(CAPY_FACE, 8, 12, rgb(60, 38, 25));
        // galinha: olhos nas laterais, bico de duas cores e barbela vermelha
        copy(CHICKEN_BODY, CHICKEN_FACE);
        eye3(CHICKEN_FACE, 1, 4, black, true); eye3(CHICKEN_FACE, 12, 4, black, false);
        rect(CHICKEN_FACE, 5, 6, 10, 7, rgb(245, 175, 40), 0.03f);
        rect(CHICKEN_FACE, 6, 8, 9, 8, rgb(215, 140, 30), 0.03f);
        set(CHICKEN_FACE, 6, 6, rgb(255, 215, 110));
        rect(CHICKEN_FACE, 7, 9, 8, 12, rgb(215, 35, 35), 0.05f);
        set(CHICKEN_FACE, 7, 12, rgb(170, 25, 25));
        // cachorro: focinho claro, nariz preto com brilho, olhos castanhos, boca
        copy(DOG_FUR, DOG_FACE);
        rect(DOG_FACE, 4, 8, 11, 14, rgb(232, 226, 214), 0.03f);
        eye3(DOG_FACE, 2, 5, rgb(90, 55, 30), true); eye3(DOG_FACE, 11, 5, rgb(90, 55, 30), false);
        brow(DOG_FACE, 2, 5, 4, 0.82f); brow(DOG_FACE, 10, 13, 4, 0.82f);
        rect(DOG_FACE, 6, 8, 9, 9, black, 0); set(DOG_FACE, 6, 8, rgb(110, 110, 115));
        set(DOG_FACE, 7, 10, rgb(60, 50, 45)); set(DOG_FACE, 8, 10, rgb(60, 50, 45));
        for (int x = 5; x <= 10; x++) if (x != 7 && x != 8) set(DOG_FACE, x, 11, rgb(60, 50, 45));
        set(DOG_FACE, 8, 12, rgb(220, 110, 120)); set(DOG_FACE, 7, 12, rgb(220, 110, 120));
        // ovelha: rosto liso, olhos com brilho, focinho rosado
        noise(SHEEP_FACE, rgb(215, 192, 172), 0.05f);
        eye3(SHEEP_FACE, 2, 5, black, true); eye3(SHEEP_FACE, 11, 5, black, false);
        rect(SHEEP_FACE, 5, 9, 10, 13, rgb(235, 200, 190), 0.03f);
        set(SHEEP_FACE, 6, 10, rgb(150, 90, 90)); set(SHEEP_FACE, 9, 10, rgb(150, 90, 90));
        for (int x = 6; x <= 9; x++) set(SHEEP_FACE, x, 12, rgb(160, 110, 100));
        set(SHEEP_FACE, 7, 11, rgb(160, 110, 100)); set(SHEEP_FACE, 8, 11, rgb(160, 110, 100));
        // vaca: mancha branca, olhos, focinho rosado grande com narinas
        noise(COW_FACE, rgb(45, 38, 36), 0.05f);
        rect(COW_FACE, 6, 0, 9, 6, rgb(240, 238, 232), 0.03f);
        rect(COW_FACE, 7, 7, 8, 8, rgb(240, 238, 232), 0.03f);
        eye3(COW_FACE, 2, 4, black, true); eye3(COW_FACE, 11, 4, black, false);
        rect(COW_FACE, 3, 9, 12, 15, rgb(215, 175, 160), 0.04f);
        rect(COW_FACE, 4, 11, 5, 12, rgb(90, 55, 50), 0); rect(COW_FACE, 10, 11, 11, 12, rgb(90, 55, 50), 0);
        for (int x = 5; x <= 10; x++) set(COW_FACE, x, 14, rgb(160, 115, 105));
        // porco: olhos, bochechas, focinho com narinas
        copy(PIG_SKIN, PIG_FACE);
        eye3(PIG_FACE, 2, 4, black, true); eye3(PIG_FACE, 11, 4, black, false);
        brow(PIG_FACE, 2, 5, 3, 0.88f); brow(PIG_FACE, 10, 13, 3, 0.88f);
        rect(PIG_FACE, 4, 8, 11, 13, rgb(235, 140, 150), 0.03f);
        rect(PIG_FACE, 4, 8, 11, 8, rgb(245, 165, 172), 0.02f);
        rect(PIG_FACE, 5, 10, 6, 11, rgb(120, 50, 60), 0); rect(PIG_FACE, 9, 10, 10, 11, rgb(120, 50, 60), 0);
        set(PIG_FACE, 1, 9, rgb(245, 150, 160)); set(PIG_FACE, 14, 9, rgb(245, 150, 160));
        // cavalo: estrela branca na testa, olhos, focinho escuro com narinas
        noise(HORSE_FACE, rgb(140, 90, 50), 0.06f);
        rect(HORSE_FACE, 6, 0, 9, 3, rgb(240, 235, 225), 0.03f);
        rect(HORSE_FACE, 7, 4, 8, 7, rgb(240, 235, 225), 0.03f);
        eye3(HORSE_FACE, 1, 3, rgb(40, 25, 15), true); eye3(HORSE_FACE, 12, 3, rgb(40, 25, 15), false);
        rect(HORSE_FACE, 3, 10, 12, 15, rgb(95, 62, 40), 0.04f);
        rect(HORSE_FACE, 4, 12, 5, 13, black, 0); rect(HORSE_FACE, 10, 12, 11, 13, black, 0);
        for (int x = 6; x <= 9; x++) set(HORSE_FACE, x, 15, rgb(60, 38, 25));
        // gato: olhos verdes de pupila fina, nariz rosa, focinho branco e bigodes
        copy(CAT_FUR, CAT_FACE);
        slitEye(CAT_FACE, 3, 5, rgb(110, 210, 80), black); slitEye(CAT_FACE, 10, 5, rgb(110, 210, 80), black);
        rect(CAT_FACE, 5, 9, 10, 13, rgb(248, 236, 218), 0.03f);
        rect(CAT_FACE, 7, 9, 8, 9, rgb(235, 120, 135), 0);
        set(CAT_FACE, 7, 10, rgb(120, 80, 70)); set(CAT_FACE, 8, 10, rgb(120, 80, 70));
        set(CAT_FACE, 6, 11, rgb(120, 80, 70)); set(CAT_FACE, 9, 11, rgb(120, 80, 70));
        for (int x = 1; x <= 3; x++) { set(CAT_FACE, x, 10, rgb(250, 250, 250)); set(CAT_FACE, 15 - x, 10, rgb(250, 250, 250)); }
        set(CAT_FACE, 2, 12, rgb(250, 250, 250)); set(CAT_FACE, 13, 12, rgb(250, 250, 250));
        // raposa: mascara branca, olhos ambar de pupila fina, nariz preto
        copy(FOX_FUR, FOX_FACE);
        rect(FOX_FACE, 0, 9, 15, 15, rgb(245, 240, 230), 0.03f);
        rect(FOX_FACE, 1, 8, 3, 8, rgb(245, 240, 230), 0.03f); rect(FOX_FACE, 12, 8, 14, 8, rgb(245, 240, 230), 0.03f);
        slitEye(FOX_FACE, 2, 5, rgb(235, 160, 40), black); slitEye(FOX_FACE, 11, 5, rgb(235, 160, 40), black);
        brow(FOX_FACE, 2, 4, 4, 0.75f); brow(FOX_FACE, 11, 13, 4, 0.75f);
        rect(FOX_FACE, 7, 10, 8, 11, black, 0); set(FOX_FACE, 7, 10, rgb(90, 90, 95));
        set(FOX_FACE, 6, 13, rgb(140, 120, 110)); set(FOX_FACE, 9, 13, rgb(140, 120, 110));
        set(FOX_FACE, 7, 12, rgb(140, 120, 110)); set(FOX_FACE, 8, 12, rgb(140, 120, 110));
        // coelho: olhos grandes e brilhantes, focinho branco, nariz rosa e dentinhos
        copy(RABBIT_FUR, RABBIT_FACE);
        eye3(RABBIT_FACE, 2, 5, black, true); eye3(RABBIT_FACE, 11, 5, black, false);
        set(RABBIT_FACE, 3, 7, black); set(RABBIT_FACE, 12, 7, black);
        rect(RABBIT_FACE, 5, 9, 10, 13, rgb(245, 240, 232), 0.03f);
        rect(RABBIT_FACE, 7, 9, 8, 9, rgb(235, 130, 145), 0);
        set(RABBIT_FACE, 7, 10, rgb(120, 90, 80)); set(RABBIT_FACE, 8, 10, rgb(120, 90, 80));
        set(RABBIT_FACE, 7, 11, rgb(255, 255, 255)); set(RABBIT_FACE, 8, 11, rgb(255, 255, 255));
        set(RABBIT_FACE, 7, 12, rgb(200, 195, 190));
        // cabra: olhos ambar de pupila deitada, focinho e barbicha
        copy(GOAT_FUR, GOAT_FACE);
        rect(GOAT_FACE, 1, 5, 4, 6, rgb(215, 170, 60), 0); rect(GOAT_FACE, 11, 5, 14, 6, rgb(215, 170, 60), 0);
        rect(GOAT_FACE, 2, 5, 3, 5, black, 0); rect(GOAT_FACE, 12, 5, 13, 5, black, 0);
        rect(GOAT_FACE, 4, 9, 11, 12, rgb(205, 200, 190), 0.04f);
        set(GOAT_FACE, 5, 10, rgb(70, 60, 55)); set(GOAT_FACE, 10, 10, rgb(70, 60, 55));
        for (int x = 6; x <= 9; x++) set(GOAT_FACE, x, 12, rgb(120, 110, 100));
        rect(GOAT_FACE, 6, 13, 9, 15, rgb(235, 232, 225), 0.05f);
        // lhama: olhos com cilios, focinho mais escuro, boca
        copy(LLAMA_FUR, LLAMA_FACE);
        eye3(LLAMA_FACE, 2, 4, black, true); eye3(LLAMA_FACE, 11, 4, black, false);
        rect(LLAMA_FACE, 4, 9, 11, 14, shade(rgb(225, 210, 180), 0.85f), 0.04f);
        set(LLAMA_FACE, 5, 10, rgb(90, 70, 55)); set(LLAMA_FACE, 10, 10, rgb(90, 70, 55));
        for (int x = 6; x <= 9; x++) set(LLAMA_FACE, x, 13, rgb(110, 85, 65));
        set(LLAMA_FACE, 7, 12, rgb(110, 85, 65)); set(LLAMA_FACE, 8, 12, rgb(110, 85, 65));
        // tartaruga: olhos grandes com brilho, bochechas e sorriso
        copy(TURTLE_SKIN, TURTLE_FACE);
        eye3(TURTLE_FACE, 2, 5, black, true); eye3(TURTLE_FACE, 11, 5, black, false);
        set(TURTLE_FACE, 2, 7, shade(get(TURTLE_FACE, 2, 7), 0.8f)); set(TURTLE_FACE, 13, 7, shade(get(TURTLE_FACE, 13, 7), 0.8f));
        for (int x = 4; x <= 11; x++) set(TURTLE_FACE, x, 11, rgb(40, 80, 40));
        set(TURTLE_FACE, 3, 10, rgb(40, 80, 40)); set(TURTLE_FACE, 12, 10, rgb(40, 80, 40));
        set(TURTLE_FACE, 7, 9, rgb(40, 80, 40)); set(TURTLE_FACE, 8, 9, rgb(40, 80, 40));
        // abelha: olhos grandes com brilho azul, sorriso
        noise(BEE_FACE, rgb(240, 195, 40), 0.05f);
        rect(BEE_FACE, 2, 4, 5, 8, black, 0); rect(BEE_FACE, 10, 4, 13, 8, black, 0);
        set(BEE_FACE, 3, 5, rgb(140, 200, 255)); set(BEE_FACE, 11, 5, rgb(140, 200, 255));
        set(BEE_FACE, 4, 5, rgb(255, 255, 255)); set(BEE_FACE, 12, 5, rgb(255, 255, 255));
        for (int x = 6; x <= 9; x++) set(BEE_FACE, x, 12, rgb(70, 45, 15));
        set(BEE_FACE, 5, 11, rgb(70, 45, 15)); set(BEE_FACE, 10, 11, rgb(70, 45, 15));
        // lula: olhos grandes com pupila e brilho, boca
        copy(SQUID_SKIN, SQUID_FACE);
        rect(SQUID_FACE, 2, 4, 5, 7, EYE_W, 0); rect(SQUID_FACE, 10, 4, 13, 7, EYE_W, 0);
        rect(SQUID_FACE, 3, 5, 5, 7, black, 0); rect(SQUID_FACE, 10, 5, 12, 7, black, 0);
        set(SQUID_FACE, 4, 5, rgb(255, 255, 255)); set(SQUID_FACE, 11, 5, rgb(255, 255, 255));
        rect(SQUID_FACE, 6, 11, 9, 13, shade(get(SQUID_SKIN, 7, 12), 0.6f), 0);
        rect(SQUID_FACE, 7, 12, 8, 12, rgb(230, 120, 140), 0);
    }

    /** Copia um icone de ferro trocando o metal cinza por ouro. */
    private void toGold(int from, int to) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                int c = get(from, x, y);
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                if ((c >>> 24) != 0 && Math.abs(r - g) < 14 && Math.abs(g - b) < 18 && r > 70) {
                    float f = Math.min(1.15f, r / 190f);
                    c = rgb(Math.min(255, (int) (255 * f)), Math.min(255, (int) (210 * f)), (int) (60 * f));
                }
                set(to, x, y, c);
            }
    }


    // ---------------------------------------------------------------- 2.9: trilhos, plantacao, pocoes
    /** Trilho reto: dormentes de madeira e dois trilhos de metal. alongZ = corre ao longo de z (linhas da textura). */
    private void railStraight(int t, boolean alongZ, int metal, int stripe) {
        clear(t);
        int wood = rgb(120, 85, 50);
        for (int k = 1; k < LT; k += 4)
            for (int a = 1; a <= 14; a++)
                for (int d = 0; d < 2; d++) {
                    int x = alongZ ? a : k + d, y = alongZ ? k + d : a;
                    set(t, x, y, shade(wood, 0.9f + rnd.nextFloat() * 0.2f));
                }
        for (int a = 0; a < LT; a++)
            for (int r = 0; r < 2; r++) {
                int off = r == 0 ? 3 : 11;
                for (int w = 0; w < 2; w++) {
                    int x = alongZ ? off + w : a, y = alongZ ? a : off + w;
                    set(t, x, y, w == 0 ? shade(metal, 1.2f) : metal);
                }
            }
        if (stripe != 0)
            for (int a = 0; a < LT; a++) {
                if (a % 4 == 0) continue;
                set(t, alongZ ? 7 : a, alongZ ? a : 7, stripe);
                set(t, alongZ ? 8 : a, alongZ ? a : 8, shade(stripe, 0.75f));
            }
    }

    /** Trilho em curva com o centro da curva no canto (cx, cy) da textura. */
    private void railCurve(int t, float cx, float cy) {
        clear(t);
        int wood = rgb(120, 85, 50), metal = rgb(150, 150, 158);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy, d = Math.sqrt(dx * dx + dy * dy);
                double ang = Math.atan2(Math.abs(dy), Math.abs(dx));
                double tie = (ang / (Math.PI / 2)) * 4;
                if (d > 1.5 && d < 14.5 && Math.abs(tie - Math.round(tie)) < 0.17) set(t, x, y, shade(wood, 0.9f + rnd.nextFloat() * 0.2f));
            }
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy, d = Math.sqrt(dx * dx + dy * dy);
                if (Math.abs(d - 4.5) < 0.95 || Math.abs(d - 12.5) < 0.95) set(t, x, y, d % 8 < 4.5 ? shade(metal, 1.15f) : metal);
            }
    }

    private void bottle(int t, int liquid) {
        clear(t);
        int glass = rgb(200, 225, 240);
        disc(t, 8, 10.5f, 4.6f, 4.3f, glass, 0.02f);
        rect(t, 7, 3, 8, 6, glass, 0);
        rect(t, 6, 2, 9, 2, rgb(150, 110, 70), 0);
        if (liquid != 0)
            for (int y = 8; y < LT; y++)
                for (int x = 0; x < LT; x++)
                    if ((get(t, x, y) >>> 24) != 0) set(t, x, y, shade(liquid, 0.85f + (y - 8) * 0.0f + rnd.nextFloat() * 0.1f));
        outline(t, rgb(60, 70, 90));
        set(t, 6, 9, rgb(255, 255, 255));
        set(t, 6, 10, rgb(240, 250, 255));
    }

    private void generate29() {
        int iron = rgb(150, 150, 158);
        railStraight(RAIL_NS, true, iron, 0);
        railStraight(RAIL_EW, false, iron, 0);
        // curvas: 0 = +Z e +X, 1 = +X e -Z, 2 = -Z e -X, 3 = -X e +Z (x da textura = +X, linha = +Z)
        railCurve(RAIL_C0, 16, 16);
        railCurve(RAIL_C0 + 1, 16, 0);
        railCurve(RAIL_C0 + 2, 0, 0);
        railCurve(RAIL_C0 + 3, 0, 16);
        railStraight(PRAIL_NS, true, rgb(235, 190, 50), rgb(210, 40, 30));
        railStraight(PRAIL_EW, false, rgb(235, 190, 50), rgb(210, 40, 30));
        // cenoura: brotos crescendo; ultimo estagio mostra a cenoura laranja
        for (int st = 0; st < 4; st++) {
            int t = CARROT0 + st;
            clear(t);
            int h = 4 + st * 3;
            for (int k = 0; k < 3; k++) {
                int bx = 3 + k * 5;
                for (int y = 0; y < h; y++) {
                    int x = bx + (y % 3 == 0 ? 1 : 0) - (k == 1 ? 0 : (y / 4) * (k == 0 ? 1 : -1) / 2);
                    set(t, Math.max(0, Math.min(15, x)), 15 - y, shade(rgb(70, 160, 50), 0.85f + rnd.nextFloat() * 0.3f));
                    if (y > 2 && y % 2 == 0) set(t, Math.max(0, Math.min(15, x + 1)), 15 - y, rgb(90, 185, 60));
                }
                if (st == 3) {
                    set(t, bx, 15, rgb(240, 130, 30)); set(t, bx + 1, 15, rgb(240, 130, 30));
                    set(t, bx, 14, rgb(250, 150, 40));
                }
            }
        }
        // pe de melancia: caule fino; maduro fica mais escuro e curvado
        clear(STEM0);
        for (int y = 6; y < LT; y++) set(STEM0, 7 + (y % 4 == 0 ? 1 : 0), y, rgb(110, 170, 60));
        set(STEM0, 6, 7, rgb(100, 165, 60)); set(STEM0, 9, 9, rgb(100, 165, 60));
        clear(STEM1);
        for (int y = 2; y < LT; y++) set(STEM1, 7 + (y < 6 ? (6 - y) / 2 : 0), y, rgb(140, 130, 50));
        for (int x = 4; x <= 11; x++) set(STEM1, x, 4 + Math.abs(x - 8) / 3, rgb(90, 150, 50));
        set(STEM1, 5, 3, rgb(70, 140, 45)); set(STEM1, 10, 3, rgb(70, 140, 45));
        // melancia
        noise(MELON_SIDE, rgb(95, 165, 45), 0.06f);
        for (int x = 1; x < LT; x += 4)
            for (int y = 0; y < LT; y++) set(MELON_SIDE, x + (y % 5 == 0 ? 1 : 0), y, rgb(45, 105, 30));
        noise(MELON_TOP, rgb(110, 175, 55), 0.06f);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                double d = Math.max(Math.abs(x - 7.5), Math.abs(y - 7.5));
                if (((int) d) % 3 == 0) set(MELON_TOP, x, y, rgb(60, 120, 35));
            }
        set(MELON_TOP, 7, 7, rgb(120, 100, 50)); set(MELON_TOP, 8, 8, rgb(120, 100, 50));
        // suporte de pocoes
        noise(BREW_TOP, rgb(110, 110, 115), 0.08f);
        noise(BREW_SIDE, rgb(90, 90, 95), 0.08f);
        noise(BREW_ROD, rgb(230, 190, 70), 0.05f);
        clear(I_BREW);
        rect(I_BREW, 2, 13, 13, 14, rgb(110, 110, 115), 0.05f);
        rect(I_BREW, 7, 3, 8, 12, rgb(230, 190, 70), 0);
        rect(I_BREW, 3, 7, 12, 7, rgb(200, 160, 60), 0);
        disc(I_BREW, 3.5f, 10.5f, 1.6f, 1.8f, rgb(210, 60, 60), 0); disc(I_BREW, 12.5f, 10.5f, 1.6f, 1.8f, rgb(70, 110, 220), 0);
        outline(I_BREW, rgb(40, 40, 45));
        // vagonete
        noise(CART_SIDE, rgb(125, 128, 135), 0.08f);
        for (int x = 0; x < LT; x++) { set(CART_SIDE, x, 0, rgb(90, 92, 98)); set(CART_SIDE, x, 15, rgb(80, 82, 88)); }
        for (int y = 0; y < LT; y++) { set(CART_SIDE, 0, y, rgb(90, 92, 98)); set(CART_SIDE, 15, y, rgb(80, 82, 88)); }
        set(CART_SIDE, 2, 2, rgb(60, 60, 65)); set(CART_SIDE, 13, 2, rgb(60, 60, 65));
        set(CART_SIDE, 2, 13, rgb(60, 60, 65)); set(CART_SIDE, 13, 13, rgb(60, 60, 65));
        clear(I_MINECART);
        for (int y = 5; y <= 11; y++)
            for (int x = 2 + (y - 5) / 3; x <= 13 - (y - 5) / 3; x++) set(I_MINECART, x, y, y == 5 ? rgb(170, 172, 180) : rgb(125, 128, 135));
        rect(I_MINECART, 3, 6, 12, 7, rgb(60, 60, 66), 0);
        disc(I_MINECART, 5f, 12.5f, 1.6f, 1.6f, rgb(50, 50, 55), 0); disc(I_MINECART, 11f, 12.5f, 1.6f, 1.6f, rgb(50, 50, 55), 0);
        outline(I_MINECART, rgb(35, 35, 40));
        // cenoura e cenoura dourada
        for (int k = 0; k < 2; k++) {
            int t = k == 0 ? I_CARROT : I_GOLDEN_CARROT;
            int c = k == 0 ? rgb(240, 130, 30) : rgb(245, 200, 50);
            clear(t);
            for (int i = 0; i < 9; i++) {
                float cx = 5 + i * 0.85f, cy = 11 - i * 0.85f, r = 2.4f - i * 0.22f;
                disc(t, cx, cy, Math.max(0.6f, r), Math.max(0.6f, r), c, 0.05f);
            }
            set(t, 6, 10, shade(c, 0.7f)); set(t, 8, 8, shade(c, 0.7f));
            set(t, 3, 13, rgb(70, 160, 50)); set(t, 2, 14, rgb(70, 160, 50)); set(t, 3, 14, rgb(90, 185, 60)); set(t, 4, 14, rgb(70, 160, 50));
            outline(t, k == 0 ? rgb(120, 55, 10) : rgb(130, 90, 10));
            if (k == 1) { set(t, 7, 9, rgb(255, 250, 200)); set(t, 10, 6, rgb(255, 250, 200)); }
        }
        // fatia de melancia e reluzente
        for (int k = 0; k < 2; k++) {
            int t = k == 0 ? I_MELON_SLICE : I_GLIST_MELON;
            clear(t);
            for (int y = 0; y < LT; y++)
                for (int x = 0; x < LT; x++) {
                    double dx = x + 0.5 - 8, dy = y + 0.5 - 4, d = Math.sqrt(dx * dx + dy * dy);
                    if (dy > 0 && d < 9) set(t, x, y, d > 7.6 ? rgb(70, 140, 40) : d > 6.8 ? rgb(235, 240, 200) : rgb(230, 60, 60));
                }
            set(t, 6, 8, rgb(30, 20, 20)); set(t, 9, 9, rgb(30, 20, 20)); set(t, 8, 6, rgb(30, 20, 20));
            if (k == 1) {
                for (int y = 4; y < LT; y++)
                    for (int x = 0; x < LT; x++) {
                        int c = get(t, x, y);
                        if ((c >>> 24) != 0 && ((x * 7 + y * 3) % 5 == 0)) set(t, x, y, rgb(255, 225, 80));
                    }
            }
            outline(t, rgb(40, 80, 25));
        }
        // sementes de melancia
        clear(I_MELON_SEEDS);
        int[][] sd = {{5, 6}, {9, 5}, {7, 9}, {11, 10}, {4, 11}};
        for (int[] q : sd) {
            rect(I_MELON_SEEDS, q[0], q[1], q[0] + 1, q[1] + 2, rgb(40, 32, 25), 0);
            set(I_MELON_SEEDS, q[0], q[1], rgb(90, 75, 55));
        }
        outline(I_MELON_SEEDS, rgb(15, 12, 10));
        // pe de coelho
        clear(I_RABBIT_FOOT);
        disc(I_RABBIT_FOOT, 8, 10, 3.4f, 4.2f, rgb(160, 120, 85), 0.08f);
        rect(I_RABBIT_FOOT, 6, 3, 9, 6, rgb(225, 215, 200), 0.04f);
        set(I_RABBIT_FOOT, 6, 13, rgb(235, 200, 190)); set(I_RABBIT_FOOT, 9, 13, rgb(235, 200, 190));
        outline(I_RABBIT_FOOT, rgb(70, 50, 35));
        // acucar
        clear(I_SUGAR);
        for (int i = 0; i < 26; i++) {
            int x = 3 + rnd.nextInt(10), y = 8 + rnd.nextInt(6);
            set(I_SUGAR, x, y, rgb(248, 248, 252));
        }
        for (int x = 4; x <= 11; x++) set(I_SUGAR, x, 13, rgb(235, 235, 245));
        outline(I_SUGAR, rgb(150, 150, 165));
        // frascos e pocoes: cura vermelha, visao azul escura, salto verde, velocidade azul clara
        bottle(I_BOTTLE, 0);
        bottle(I_BOTTLE_WATER, rgb(60, 110, 230));
        bottle(I_POTION0, rgb(235, 50, 60));
        bottle(I_POTION0 + 1, rgb(40, 50, 160));
        bottle(I_POTION0 + 2, rgb(90, 220, 80));
        bottle(I_POTION0 + 3, rgb(130, 210, 245));
        generate30();
    }

    // ---------------------------------------------------------------- 3.0: construcao
    private void generate30() {
        // vidro colorido: moldura escura e centro tingido (desenhado semitransparente)
        for (int k = 0; k < 8; k++) {
            int t = GLASS_C0 + k, c = WOOL_RGB[k];
            int light = rgb(((c >> 16) & 255) / 2 + 110, ((c >> 8) & 255) / 2 + 110, (c & 255) / 2 + 110);
            for (int y = 0; y < LT; y++)
                for (int x = 0; x < LT; x++) {
                    boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                    set(t, x, y, edge ? shade(c, 0.75f) : shade(light, 0.97f + rnd.nextFloat() * 0.05f));
                }
            line(t, 3, 6, 6, 3, 1, shade(light, 1.18f));
            line(t, 4, 9, 9, 4, 1, shade(light, 1.18f));
        }
        // argila e terracota
        noise(CLAY, rgb(160, 166, 180), 0.05f);
        specks(CLAY, rgb(140, 146, 160), 10, 2);
        noise(TERRACOTTA, rgb(152, 94, 68), 0.05f);
        for (int k = 0; k < 8; k++) {
            int t = TERRA_C0 + k, c = WOOL_RGB[k];
            int m = rgb((((c >> 16) & 255) * 3 + 152) / 4, (((c >> 8) & 255) * 3 + 94) / 4, ((c & 255) * 3 + 68) / 4);
            noise(t, shade(m, 0.85f), 0.04f);
        }
        // estante: tabuas em cima e embaixo, livros coloridos no meio
        copy(PLANKS, BOOKSHELF);
        int[] book = {rgb(170, 40, 40), rgb(50, 80, 160), rgb(60, 130, 60), rgb(150, 110, 50), rgb(110, 50, 120)};
        for (int row = 0; row < 2; row++) {
            int y0 = row == 0 ? 1 : 9, y1 = y0 + 5;
            rect(BOOKSHELF, 1, y0, 14, y1, rgb(50, 32, 18), 0);
            int x = 1;
            while (x < 15) {
                int w = 1 + rnd.nextInt(2), c = book[rnd.nextInt(book.length)];
                int top = y0 + rnd.nextInt(2);
                for (int xx = x; xx < Math.min(15, x + w); xx++)
                    for (int yy = top; yy <= y1; yy++) set(BOOKSHELF, xx, yy, shade(c, yy == top + 1 ? 1.25f : 0.95f));
                x += w;
            }
            for (int xx = 0; xx < LT; xx++) set(BOOKSHELF, xx, y1 + 1, shade(rgb(160, 120, 70), 0.75f));
        }
        // lanterna: grade de ferro escuro com luz amarela dentro
        clear(LANTERN);
        rect(LANTERN, 3, 2, 12, 15, rgb(60, 60, 68), 0.05f);
        rect(LANTERN, 5, 5, 10, 13, rgb(255, 210, 90), 0.08f);
        rect(LANTERN, 6, 7, 9, 11, rgb(255, 245, 190), 0.03f);
        for (int x = 3; x <= 12; x++) { set(LANTERN, x, 4, rgb(40, 40, 46)); set(LANTERN, x, 14, rgb(40, 40, 46)); }
        // vaso de barro e terra
        noise(POT, rgb(150, 80, 55), 0.06f);
        for (int x = 0; x < LT; x++) set(POT, x, 1, rgb(120, 60, 40));
        noise(POT_SOIL, rgb(85, 58, 35), 0.1f);
        // bigorna: ferro escuro
        noise(ANVIL, rgb(70, 70, 76), 0.06f);
        for (int x = 0; x < LT; x++) { set(ANVIL, x, 0, rgb(100, 100, 108)); set(ANVIL, x, 15, rgb(40, 40, 44)); }
        noise(ANVIL_TOP, rgb(88, 88, 95), 0.04f);
        for (int y = 2; y < 14; y++) set(ANVIL_TOP, 7 + (y % 5 == 0 ? 1 : 0), y, rgb(110, 110, 118));
        // icones
        int wood = rgb(170, 128, 75);
        clear(I_FENCE);
        rect(I_FENCE, 2, 2, 4, 15, wood, 0.08f);
        rect(I_FENCE, 11, 2, 13, 15, wood, 0.08f);
        rect(I_FENCE, 0, 5, 15, 6, shade(wood, 0.9f), 0.05f);
        rect(I_FENCE, 0, 10, 15, 11, shade(wood, 0.9f), 0.05f);
        outline(I_FENCE, rgb(70, 45, 20));
        clear(I_GATE);
        rect(I_GATE, 0, 3, 2, 14, wood, 0.08f);
        rect(I_GATE, 13, 3, 15, 14, wood, 0.08f);
        rect(I_GATE, 3, 5, 12, 6, shade(wood, 0.9f), 0.05f);
        rect(I_GATE, 3, 10, 12, 11, shade(wood, 0.9f), 0.05f);
        rect(I_GATE, 7, 5, 8, 11, shade(wood, 0.95f), 0.05f);
        outline(I_GATE, rgb(70, 45, 20));
        clear(I_LANTERN);
        rect(I_LANTERN, 5, 0, 10, 1, rgb(50, 50, 56), 0);
        rect(I_LANTERN, 4, 3, 11, 15, rgb(60, 60, 68), 0.05f);
        rect(I_LANTERN, 6, 5, 9, 13, rgb(255, 215, 100), 0.06f);
        outline(I_LANTERN, rgb(25, 25, 30));
        clear(I_POT);
        for (int y = 6; y < LT; y++) {
            int hw = y < 8 ? 5 : 4 - (y - 8) / 4;
            for (int x = 8 - hw; x < 8 + hw; x++) set(I_POT, x, y, shade(rgb(150, 80, 55), 0.9f + rnd.nextFloat() * 0.15f));
        }
        rect(I_POT, 4, 6, 11, 6, rgb(110, 55, 35), 0);
        line(I_POT, 8, 5, 8, 1, 0.5f, rgb(60, 150, 45));
        disc(I_POT, 8, 2, 1.8f, 1.6f, rgb(220, 50, 60), 0.1f);
        outline(I_POT, rgb(60, 30, 20));
        clear(I_ANVIL);
        rect(I_ANVIL, 1, 3, 14, 6, rgb(90, 90, 98), 0.05f);
        rect(I_ANVIL, 6, 7, 10, 11, rgb(70, 70, 78), 0.05f);
        rect(I_ANVIL, 3, 12, 13, 15, rgb(60, 60, 66), 0.05f);
        outline(I_ANVIL, rgb(25, 25, 30));
        clear(I_CLAY_BALL);
        disc(I_CLAY_BALL, 8, 8.5f, 5f, 4.5f, rgb(160, 166, 182), 0.08f);
        set(I_CLAY_BALL, 6, 6, rgb(200, 205, 215));
        outline(I_CLAY_BALL, rgb(80, 84, 95));
        clear(I_BRICK);
        for (int y = 5; y <= 11; y++)
            for (int x = 2; x <= 13; x++) set(I_BRICK, x, y, shade(rgb(170, 80, 55), y == 5 ? 1.2f : 0.9f + rnd.nextFloat() * 0.15f));
        outline(I_BRICK, rgb(80, 35, 20));
        // salmao (cru rosado, assado dourado) e baiacu redondo com espinhos
        int[] sal = {rgb(225, 120, 100), rgb(205, 130, 70)};
        int[] salT = {I_SALMON_RAW, I_SALMON_COOKED};
        for (int k = 0; k < 2; k++) {
            int t = salT[k];
            clear(t);
            disc(t, 7, 8, 5.5f, 3f, sal[k], 0.08f);
            for (int y = 5; y <= 11; y++) for (int x = 12; x <= 15; x++) if (Math.abs(y - 8) <= x - 11) set(t, x, y, shade(sal[k], 0.8f));
            for (int x = 3; x <= 10; x++) set(t, x, 7, shade(sal[k], 1.15f));
            set(t, 3, 7, rgb(20, 20, 20));
            outline(t, shade(sal[k], 0.4f));
        }
        clear(I_PUFFER);
        disc(I_PUFFER, 8, 8, 5.5f, 5.5f, rgb(230, 200, 60), 0.08f);
        for (int a = 0; a < 8; a++) {
            double ang = a * Math.PI / 4;
            set(I_PUFFER, 8 + (int) Math.round(Math.cos(ang) * 7), 8 + (int) Math.round(Math.sin(ang) * 7), rgb(240, 240, 220));
        }
        disc(I_PUFFER, 8, 10, 3f, 1.5f, rgb(245, 240, 210), 0.03f);
        set(I_PUFFER, 5, 6, rgb(20, 20, 20)); set(I_PUFFER, 10, 6, rgb(20, 20, 20));
        outline(I_PUFFER, rgb(110, 90, 20));
        generate32();
        generate35();
        generate36();
        generate37();
        generate39();
        generate40();
        generate41();
        generate42();
        generate43();
        generate44();
        generate45();
        for (int i = 0; i < 7; i++) rect(SKY_BAND + i, 0, 0, 15, 15, hex(BOW[i]), 0);
    }

    private void fill(int t, int c) { rect(t, 0, 0, 15, 15, c, 0.02f); }

    /** 3.7: fundo do mar. */
    private void crabIcon(int t, int c) {
        clear(t);
        disc(t, 8, 9, 4.6f, 3.2f, c, 0.06f);
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 0; k < 3; k++) line(t, 8 + s * 4, 9 + k, 8 + s * 7, 10 + k * 2, 0.4f, shade(c, 0.8f));
            line(t, 8 + s * 4, 7, 8 + s * 6, 5, 0.6f, c);
            disc(t, 8 + s * 6, 3.8f, 1.6f, 1.6f, shade(c, 1.1f), 0);
            set(t, 8 + s * 2, 6, rgb(20, 20, 24));
        }
        outline(t, shade(c, 0.4f));
    }

    private void generate41() {
        int ink = rgb(44, 40, 50), steel = rgb(196, 204, 214), white = rgb(236, 240, 244), wood = rgb(150, 104, 60);
        noise(FRIDGE_SIDE, rgb(214, 224, 232), 0.02f);
        for (int i = 0; i < 16; i++) set(FRIDGE_SIDE, 0, i, steel);
        copy(FRIDGE_SIDE, FRIDGE_LOW); copy(FRIDGE_SIDE, FRIDGE_TOP);
        for (int i = 0; i < 16; i++) { set(FRIDGE_LOW, i, 0, rgb(120, 130, 144)); set(FRIDGE_TOP, i, 15, rgb(120, 130, 144)); }
        // bilhete e imas na porta
        rect(FRIDGE_TOP, 3, 5, 6, 9, rgb(255, 238, 140), 0.02f); set(FRIDGE_TOP, 4, 5, rgb(214, 60, 60));
        set(FRIDGE_TOP, 9, 7, rgb(70, 140, 226)); set(FRIDGE_TOP, 10, 4, rgb(80, 180, 90)); set(FRIDGE_TOP, 8, 11, rgb(236, 130, 50));
        // fogao: forno com vidro, botoes e quatro bocas
        copy(FRIDGE_SIDE, STOVE_FRONT);
        for (int k = 0; k < 4; k++) disc(STOVE_FRONT, 3 + k * 3.4f, 2.5f, 1.2f, 1.2f, rgb(70, 74, 86), 0.02f);
        rect(STOVE_FRONT, 2, 6, 13, 6, rgb(120, 130, 144), 0); rect(STOVE_FRONT, 2, 8, 13, 13, rgb(44, 46, 58), 0.05f);
        copy(STOVE_FRONT, STOVE_LIT);
        rect(STOVE_LIT, 3, 9, 12, 12, rgb(255, 150, 50), 0.12f); rect(STOVE_LIT, 5, 11, 10, 12, rgb(255, 226, 120), 0.05f);
        noise(STOVE_TOP, rgb(70, 74, 86), 0.04f);
        for (int k = 0; k < 4; k++) {
            float x = 4 + (k & 1) * 8, y = 4 + (k >> 1) * 8;
            disc(STOVE_TOP, x, y, 2.9f, 2.9f, rgb(150, 156, 168), 0.03f); disc(STOVE_TOP, x, y, 1.9f, 1.9f, rgb(34, 34, 42), 0.05f);
        }
        // televisao: desligada, praia, nave e capivara
        noise(TV_BACK, rgb(48, 48, 58), 0.05f);
        for (int t = TV_OFF; t < TV_CH0 + 3; t++) noise(t, rgb(40, 40, 50), 0.03f);
        rect(TV_OFF, 1, 2, 14, 13, rgb(22, 26, 36), 0.04f); line(TV_OFF, 3, 7, 6, 4, 0, rgb(70, 84, 110));
        rect(TV_CH0, 1, 2, 14, 8, rgb(120, 206, 250), 0.02f); rect(TV_CH0, 1, 9, 14, 10, rgb(40, 130, 210), 0.05f);
        rect(TV_CH0, 1, 11, 14, 13, rgb(246, 220, 140), 0.04f); disc(TV_CH0, 11.5f, 5, 1.8f, 1.8f, rgb(255, 236, 110), 0);
        rect(TV_CH0, 4, 6, 4, 11, wood, 0); rect(TV_CH0, 2, 5, 6, 5, rgb(60, 170, 70), 0); set(TV_CH0, 2, 6, rgb(60, 170, 70)); set(TV_CH0, 6, 6, rgb(60, 170, 70));
        rect(TV_CH0 + 1, 1, 2, 14, 13, rgb(24, 20, 58), 0.1f);
        int[][] st = {{2, 3}, {5, 11}, {12, 4}, {13, 10}, {8, 3}, {3, 8}};
        for (int[] q : st) set(TV_CH0 + 1, q[0], q[1], white);
        rect(TV_CH0 + 1, 7, 5, 8, 9, white, 0); set(TV_CH0 + 1, 7, 4, rgb(230, 70, 60)); set(TV_CH0 + 1, 8, 4, rgb(230, 70, 60));
        set(TV_CH0 + 1, 6, 9, rgb(230, 70, 60)); set(TV_CH0 + 1, 9, 9, rgb(230, 70, 60)); rect(TV_CH0 + 1, 7, 10, 8, 11, rgb(255, 190, 60), 0);
        rect(TV_CH0 + 2, 1, 2, 14, 13, rgb(120, 200, 100), 0.05f);
        rect(TV_CH0 + 2, 4, 6, 11, 11, rgb(160, 104, 62), 0.05f); rect(TV_CH0 + 2, 4, 4, 5, 5, rgb(130, 80, 46), 0); rect(TV_CH0 + 2, 10, 4, 11, 5, rgb(130, 80, 46), 0);
        set(TV_CH0 + 2, 6, 7, ink); set(TV_CH0 + 2, 9, 7, ink); rect(TV_CH0 + 2, 6, 9, 9, 10, rgb(104, 64, 40), 0);
        noise(SHADE_OFF, rgb(206, 176, 128), 0.04f); noise(SHADE_ON, rgb(255, 226, 150), 0.03f);
        for (int i = 0; i < 16; i++) for (int e = 0; e < 16; e += 15) { set(SHADE_OFF, i, e, rgb(150, 110, 70)); set(SHADE_ON, i, e, rgb(230, 160, 80)); }
        noise(PORCELAIN, rgb(240, 244, 248), 0.015f);
        for (int i = 0; i < 16; i++) set(PORCELAIN, i, 15, rgb(206, 214, 224));
        copy(PORCELAIN, SINK_TOP);
        disc(SINK_TOP, 8, 8, 5.4f, 5.4f, rgb(188, 200, 214), 0.02f); disc(SINK_TOP, 8, 8, 4.4f, 4.4f, rgb(120, 190, 232), 0.04f);
        set(SINK_TOP, 8, 8, ink);
        noise(TUB_WATER, rgb(110, 192, 236), 0.05f);
        for (int k = 0; k < 9; k++) disc(TUB_WATER, rnd.nextInt(16), rnd.nextInt(16), 1.6f + rnd.nextFloat() * 1.4f, 1.6f + rnd.nextFloat() * 1.2f, white, 0.02f);
        int[] bk = {rgb(200, 60, 56), rgb(60, 110, 200), rgb(80, 160, 80), rgb(236, 180, 60), rgb(130, 80, 170)};
        for (int x = 0, k = 0; x < 16; x += 3, k++) {
            rect(BOOKS, x, 0, Math.min(15, x + 2), 15, bk[k % 5], 0.04f); rect(BOOKS, x, 3, Math.min(15, x + 2), 4, rgb(250, 236, 190), 0);
            for (int y = 0; y < 16; y++) set(BOOKS, x, y, shade(bk[k % 5], 0.7f));
        }
        // ---- torre: tijolos azul-acinzentados com um traco de vento, cristal, selo, redemoinho e coracao
        noise(WIND_BRICK, rgb(126, 142, 168), 0.05f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            if (y % 8 == 7 || (x + (y / 8) * 8) % 16 == 15) set(WIND_BRICK, x, y, rgb(84, 96, 122));
        line(WIND_BRICK, 3, 4, 9, 3, 0, rgb(176, 206, 230)); line(WIND_BRICK, 9, 3, 10, 4, 0, rgb(176, 206, 230));
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            set(WIND_CRYSTAL, x, y, shade(rgb(150, 240, 236), 0.82f + ((x * 3 + y * 5) % 11) / 11f * 0.35f));
        line(WIND_CRYSTAL, 0, 11, 11, 0, 0, white); line(WIND_CRYSTAL, 5, 15, 15, 5, 0, rgb(96, 200, 210));
        noise(WIND_SEAL, rgb(120, 110, 210), 0.05f); noise(WIND_VOID, rgb(70, 90, 140), 0.06f); noise(WIND_CORE, rgb(70, 84, 120), 0.05f);
        for (int a = 0; a < 160; a++) {
            double q = a * 0.105, r = 0.7 + a * 0.043;
            int x = (int) Math.round(7.5 + Math.cos(q) * r), y = (int) Math.round(7.5 + Math.sin(q) * r);
            if (x < 0 || y < 0 || x > 15 || y > 15) continue;
            set(WIND_VOID, x, y, rgb(190, 226, 246));
            if (a < 120) set(WIND_SEAL, x, y, rgb(236, 226, 255));
        }
        for (int i = 0; i < 16; i++) for (int e = 0; e < 16; e += 15) { set(WIND_SEAL, i, e, rgb(250, 214, 110)); set(WIND_SEAL, e, i, rgb(250, 214, 110)); }
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int d = Math.abs(2 * x - 15) + Math.abs(2 * y - 15);
            if (d < 14) set(WIND_CORE, x, y, d < 6 ? white : d < 10 ? rgb(150, 240, 236) : rgb(250, 214, 110));
        }
        copy(SANDSTONE_TOP, ALTAR_TOP); copy(SANDSTONE, ALTAR_SIDE);
        disc(ALTAR_TOP, 8, 8, 6, 6, rgb(196, 130, 60), 0.05f); disc(ALTAR_TOP, 8, 8, 4.4f, 4.4f, rgb(92, 60, 40), 0.06f);
        disc(ALTAR_TOP, 8, 8, 1.8f, 1.8f, rgb(255, 206, 80), 0.03f);
        for (int x = 1; x < 15; x++) set(ALTAR_SIDE, x, 7 + (int) Math.round(2 * Math.sin(x * 0.9)), rgb(150, 74, 44));
        rect(ALTAR_SIDE, 12, 6, 13, 7, rgb(255, 206, 80), 0);
        // ---- Colosso: pedra clara com musgo; dois olhos de vento e boca de fresta. Cansado, os olhos apagam
        noise(COLOSSUS, rgb(150, 156, 166), 0.09f);
        for (int k = 0; k < 5; k++) line(COLOSSUS, rnd.nextInt(16), rnd.nextInt(16), rnd.nextInt(16), rnd.nextInt(16), 0, rgb(104, 110, 124));
        for (int x = 0; x < 16; x++) if (rnd.nextInt(3) > 0) set(COLOSSUS, x, 0, rgb(98, 150, 90));
        copy(COLOSSUS, COLOSSUS_FACE);
        rect(COLOSSUS_FACE, 1, 4, 14, 5, rgb(96, 102, 116), 0.04f); rect(COLOSSUS_FACE, 4, 11, 11, 12, rgb(60, 64, 78), 0.03f);
        copy(COLOSSUS_FACE, COLOSSUS_REST);
        for (int k = 0; k < 2; k++) {
            rect(COLOSSUS_FACE, 3 + k * 7, 6, 5 + k * 7, 8, rgb(150, 240, 236), 0); set(COLOSSUS_FACE, 4 + k * 7, 7, white);
            rect(COLOSSUS_REST, 3 + k * 7, 7, 5 + k * 7, 7, rgb(60, 64, 78), 0);
        }
        // ---- Serpente: escamas em losango ocre e turquesa, barriga listrada
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int d = Math.abs(x % 8 - 4) + Math.abs(y % 8 - 4);
            set(SERP_SKIN, x, y, shade(d < 2 ? rgb(60, 176, 164) : d < 4 ? rgb(226, 164, 80) : rgb(176, 112, 50), 0.95f + rnd.nextFloat() * 0.1f));
            set(SERP_BELLY, x, y, y % 4 == 3 ? rgb(196, 150, 96) : rgb(246, 220, 164));
        }
        copy(SERP_SKIN, SERP_FACE);
        for (int k = 0; k < 2; k++) {
            rect(SERP_FACE, 2 + k * 9, 4, 4 + k * 9, 7, rgb(255, 224, 90), 0); rect(SERP_FACE, 3 + k * 9, 4, 3 + k * 9, 7, ink, 0);
        }
        rect(SERP_FACE, 3, 11, 12, 11, rgb(90, 50, 34), 0);
        copy(SERP_FACE, SERP_OPEN);
        rect(SERP_OPEN, 2, 9, 13, 15, rgb(150, 34, 60), 0.05f); rect(SERP_OPEN, 6, 11, 9, 15, rgb(255, 150, 170), 0.03f);
        rect(SERP_OPEN, 3, 9, 3, 11, white, 0); rect(SERP_OPEN, 12, 9, 12, 11, white, 0);
        // ---- icones: moveis e trofeus (na ordem dos blocos)
        for (int k = 0; k < 10; k++) clear(I_FURN + k);
        int t = I_FURN, red = rgb(200, 62, 66);
        rect(t, 2, 4, 13, 9, red, 0.05f); rect(t, 1, 7, 3, 12, shade(red, 0.8f), 0.04f); rect(t, 12, 7, 14, 12, shade(red, 0.8f), 0.04f); rect(t, 4, 9, 11, 12, shade(red, 1.15f), 0.04f);
        outline(t++, ink);
        rect(t, 4, 1, 11, 14, rgb(220, 230, 238), 0.03f); rect(t, 4, 6, 11, 6, rgb(120, 130, 144), 0); rect(t, 10, 3, 10, 5, ink, 0); rect(t, 10, 8, 10, 11, ink, 0);
        outline(t++, ink);
        t++; // o fogao usa a propria frente
        rect(t, 1, 3, 14, 11, rgb(40, 40, 50), 0.02f); rect(t, 2, 4, 13, 7, rgb(120, 206, 250), 0.02f); rect(t, 2, 8, 13, 10, rgb(246, 220, 140), 0.03f); rect(t, 5, 13, 10, 13, rgb(90, 90, 104), 0);
        outline(t++, ink);
        for (int y = 0; y < 7; y++) rect(t, 5 - y / 2, 1 + y, 10 + y / 2, 1 + y, rgb(255, 222, 140), 0.03f);
        rect(t, 7, 8, 8, 13, wood, 0); rect(t, 5, 13, 10, 14, wood, 0);
        outline(t++, ink);
        rect(t, 2, 6, 13, 8, white, 0.02f); rect(t, 3, 9, 12, 14, wood, 0.05f); rect(t, 7, 2, 8, 5, steel, 0); rect(t, 5, 2, 8, 3, steel, 0);
        outline(t++, ink);
        rect(t, 1, 6, 14, 12, white, 0.02f); rect(t, 3, 5, 12, 6, rgb(110, 192, 236), 0.04f); disc(t, 6, 5, 2, 1.5f, white, 0); rect(t, 12, 2, 12, 5, steel, 0); set(t, 3, 13, steel); set(t, 12, 13, steel);
        outline(t++, ink);
        rect(t, 1, 7, 14, 8, wood, 0.05f); rect(t, 1, 14, 14, 15, wood, 0.05f);
        for (int k = 0; k < 4; k++) { rect(t, 2 + k * 2, 2, 3 + k * 2, 6, bk[k], 0.03f); rect(t, 6 + k * 2, 10, 7 + k * 2, 13, bk[(k + 2) % 5], 0.03f); }
        t++;
        for (int k = 0; k < 2; k++, t++) {
            rect(t, 4, 3, 11, 7, rgb(250, 206, 70), 0.05f); rect(t, 5, 8, 10, 9, rgb(226, 172, 50), 0.05f); rect(t, 7, 10, 8, 12, rgb(226, 172, 50), 0);
            rect(t, 2, 4, 3, 6, rgb(226, 172, 50), 0); rect(t, 12, 4, 13, 6, rgb(226, 172, 50), 0); rect(t, 5, 13, 10, 14, wood, 0.05f);
            rect(t, 7, 4, 8, 6, k == 0 ? rgb(150, 240, 236) : rgb(60, 176, 164), 0);
            outline(t, ink);
        }
        t = I_ITEMS40 + Items.WIND_STAFF - Items.FIRST_40;
        clear(t);
        line(t, 3, 14, 10, 5, 1, wood); disc(t, 11.5f, 3.8f, 2.8f, 2.8f, rgb(150, 240, 236), 0.05f); set(t, 11, 3, white); set(t, 9, 7, rgb(250, 214, 110));
        outline(t, ink);
        t++;
        clear(t);
        line(t, 2, 11, 7, 11, 2, rgb(236, 204, 140)); line(t, 7, 10, 11, 6, 3, rgb(226, 164, 80)); disc(t, 12, 4.5f, 3, 2.6f, rgb(246, 220, 164), 0.03f); disc(t, 12.3f, 4.4f, 1.5f, 1.3f, ink, 0);
        rect(t, 6, 9, 7, 12, rgb(60, 176, 164), 0);
        outline(t, ink);
    }

    private static int hex(int c) { return rgb(c >> 16 & 255, c >> 8 & 255, c & 255); }

    /** Dois sois iguais, um dourado e um azul: o sinal do Templo Gemeo. */
    private void twinSuns(int t, int a, int b) {
        disc(t, 4.5f, 7.5f, 2.6f, 2.6f, a, 0.03f);
        disc(t, 10.5f, 7.5f, 2.6f, 2.6f, b, 0.03f);
        rect(t, 7, 7, 8, 8, rgb(255, 250, 230), 0);
    }

    /** Cristal facetado: diagonais claras e escuras. */
    private void crystal(int t, int c) {
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int k = (x + y * 2) % 11, q = (x * 2 - y + 32) % 13;
            set(t, x, y, shade(c, k < 2 ? 1.35f : q < 2 ? 0.72f : q < 6 ? 1.08f : 0.94f));
        }
        for (int i = 0; i < 16; i++) { set(t, i, 15, shade(c, 0.66f)); set(t, 15, i, shade(c, 0.7f)); set(t, i, 0, shade(c, 1.3f)); }
    }

    /** Tigela (ou prato) com comida: base dos icones da cozinha. */
    private void bowl(int t, int food, int dots, boolean deep) {
        clear(t);
        if (deep) {
            disc(t, 7.5f, 9.5f, 6.4f, 4.6f, rgb(150, 96, 52), 0.04f);
            rect(t, 0, 0, 15, 7, 0, 0);
            disc(t, 7.5f, 7.5f, 6.2f, 2.3f, food, 0.05f);
        } else {
            disc(t, 7.5f, 11, 7, 2.8f, rgb(236, 236, 244), 0.02f);
            disc(t, 7.5f, 8.5f, 4.8f, 3.6f, food, 0.05f);
        }
        set(t, 5, 7, dots); set(t, 9, 7, dots); set(t, 7, 8, dots); set(t, 10, 8, dots); set(t, 6, deep ? 6 : 6, dots);
    }

    private void generate45() {
        int ink = rgb(44, 30, 30), wood = rgb(140, 98, 56), white = rgb(250, 248, 240), red = rgb(214, 62, 62), yellow = rgb(250, 208, 70),
                blue = rgb(66, 128, 226), green = rgb(92, 176, 84), fur = rgb(150, 104, 66);
        int[] fl = {red, yellow, blue, green};
        rect(BUNTING45, 0, 0, 15, 15, white, 0.02f);
        for (int k = 0; k < 4; k++) rect(BUNTING45, k * 4, 4, k * 4 + 2, 11, fl[k], 0.03f);
        rect(BUMP_FRONT, 0, 0, 15, 15, blue, 0.03f);
        disc(BUMP_FRONT, 7.5f, 8, 5.5f, 4, yellow, 0.03f); rect(BUMP_FRONT, 2, 8, 13, 10, red, 0.03f); disc(BUMP_FRONT, 4, 12, 1.5f, 1.5f, ink, 0); disc(BUMP_FRONT, 11, 12, 1.5f, 1.5f, ink, 0);
        rect(TARGET_T, 0, 0, 15, 15, wood, 0.04f);
        disc(TARGET_T, 7.5f, 7.5f, 7, 7, white, 0.01f); disc(TARGET_T, 7.5f, 7.5f, 5.4f, 5.4f, red, 0.02f); disc(TARGET_T, 7.5f, 7.5f, 3.6f, 3.6f, white, 0.01f); disc(TARGET_T, 7.5f, 7.5f, 1.9f, 1.9f, red, 0);
        copy(PLANKS, DONATE_FRONT);
        rect(DONATE_FRONT, 2, 3, 13, 12, rgb(246, 238, 216), 0.02f); disc(DONATE_FRONT, 7.5f, 7.5f, 3, 3.6f, rgb(70, 206, 120), 0.04f);
        noise(CAPY_FUR45, fur, 0.08f);
        copy(CAPY_FUR45, PLUSH_FACE);
        rect(PLUSH_FACE, 3, 5, 5, 7, ink, 0); rect(PLUSH_FACE, 10, 5, 12, 7, ink, 0); set(PLUSH_FACE, 3, 5, white); set(PLUSH_FACE, 10, 5, white);
        rect(PLUSH_FACE, 5, 9, 10, 13, rgb(196, 152, 108), 0.03f); rect(PLUSH_FACE, 6, 9, 9, 10, ink, 0); rect(PLUSH_FACE, 7, 12, 8, 12, ink, 0);
        rect(PLUSH_FACE, 1, 9, 3, 10, rgb(240, 150, 150), 0); rect(PLUSH_FACE, 12, 9, 14, 10, rgb(240, 150, 150), 0);
        noise(WHALE_BACK, rgb(58, 92, 138), 0.05f);
        for (int i = 0; i < 9; i++) set(WHALE_BACK, i * 7 % 16, i * 5 % 16, rgb(104, 142, 186));
        rect(WHALE_BELLY, 0, 0, 15, 15, rgb(226, 234, 240), 0.02f);
        for (int x = 1; x < 16; x += 3) rect(WHALE_BELLY, x, 0, x, 15, rgb(178, 194, 210), 0);
        copy(WHALE_BACK, WHALE_FACE);
        rect(WHALE_FACE, 0, 10, 15, 15, rgb(226, 234, 240), 0.02f); rect(WHALE_FACE, 0, 9, 15, 9, rgb(34, 54, 86), 0);
        int[] big = {rgb(206, 96, 70), rgb(92, 150, 116), rgb(226, 178, 74)};
        for (int k = 0; k < BIG_COLORS; k++) {
            int t = BIG0 + k;
            noise(t, big[k], 0.06f);
            for (int y = 2; y < 12; y += 3) for (int x = (y & 1) * 2; x < 16; x += 4) set(t, x, y, white);
            rect(t, 0, 13, 15, 15, rgb(240, 226, 200), 0.02f);
        }
        int t = I_B45;
        clear(t);
        line(t, 0, 13, 4, 4, 0.6f, red); line(t, 4, 4, 8, 12, 0.6f, red); line(t, 8, 12, 12, 2, 0.6f, red); line(t, 12, 2, 15, 9, 0.6f, red);
        rect(t, 2, 1, 6, 3, yellow, 0); outline(t, ink); t++;
        clear(t);
        rect(t, 6, 3, 9, 15, red, 0.03f); rect(t, 4, 7, 11, 9, white, 0); rect(t, 2, 1, 13, 2, rgb(200, 206, 216), 0); outline(t, ink); t++;
        clear(t);
        disc(t, 7.5f, 8, 7, 4, blue, 0.03f); rect(t, 1, 9, 14, 11, ink, 0); rect(t, 6, 3, 10, 6, yellow, 0); line(t, 12, 0, 12, 6, 0, rgb(200, 206, 216)); set(t, 12, 0, red); outline(t, ink); t++;
        clear(t);
        disc(t, 7.5f, 7.5f, 6.5f, 6.5f, white, 0); disc(t, 7.5f, 7.5f, 5, 5, red, 0); disc(t, 7.5f, 7.5f, 3.2f, 3.2f, white, 0); disc(t, 7.5f, 7.5f, 1.5f, 1.5f, red, 0); outline(t, ink); t++;
        copy(DONATE_FRONT, t); t++;
        clear(t);
        disc(t, 4, 4, 1.8f, 1.8f, fur, 0); disc(t, 11, 4, 1.8f, 1.8f, fur, 0); disc(t, 7.5f, 8.5f, 6, 5.6f, fur, 0.04f);
        rect(t, 4, 7, 5, 8, ink, 0); rect(t, 10, 7, 11, 8, ink, 0); rect(t, 6, 9, 9, 12, rgb(196, 152, 108), 0); rect(t, 7, 9, 8, 9, ink, 0); outline(t, ink); t++;
        clear(t);
        rect(t, 4, 12, 11, 14, rgb(170, 96, 232), 0.04f); rect(t, 7, 9, 8, 11, yellow, 0); disc(t, 7.5f, 5.5f, 4, 4, yellow, 0.04f); rect(t, 1, 4, 3, 6, yellow, 0); rect(t, 12, 4, 14, 6, yellow, 0);
        disc(t, 5.5f, 4.5f, 1, 1, rgb(226, 240, 255), 0); disc(t, 9.5f, 4.5f, 1, 1, rgb(92, 152, 148), 0); disc(t, 7.5f, 7.5f, 1, 1, rgb(255, 140, 40), 0); outline(t, ink);
    }

    private void generate44() {
        int ink = rgb(44, 30, 30), wood = rgb(140, 98, 56), white = rgb(250, 248, 240), red = rgb(214, 62, 62), yellow = rgb(250, 208, 70),
                blue = rgb(66, 128, 226), green = rgb(92, 176, 84), bone = rgb(240, 232, 208), lava = rgb(255, 140, 40);
        noise(TRAMP, rgb(40, 50, 84), 0.06f);
        for (int i = 0; i < 16; i += 3) for (int k = 0; k < 16; k++) { set(TRAMP, i, k, rgb(62, 76, 124)); set(TRAMP, k, i, rgb(62, 76, 124)); }
        disc(TRAMP, 7.5f, 7.5f, 3, 3, yellow, 0.02f); disc(TRAMP, 7.5f, 7.5f, 1.6f, 1.6f, rgb(40, 50, 84), 0.02f);
        rect(PIANO_KEYS, 0, 0, 15, 15, white, 0.01f);
        for (int i = 0; i < 16; i += 2) for (int y = 0; y < 16; y++) if (i > 0) set(PIANO_KEYS, i, y, rgb(188, 186, 180));
        for (int i : new int[]{2, 4, 8, 10, 12}) rect(PIANO_KEYS, i, 0, i, 9, ink, 0);
        noise(PIANO_WOOD, rgb(74, 42, 34), 0.05f);
        for (int y = 3; y < 16; y += 5) for (int x = 0; x < 16; x++) set(PIANO_WOOD, x, y, rgb(56, 30, 26));
        noise(DRUM_SIDE, red, 0.04f);
        rect(DRUM_SIDE, 0, 0, 15, 2, rgb(216, 220, 228), 0.02f); rect(DRUM_SIDE, 0, 13, 15, 15, rgb(216, 220, 228), 0.02f);
        for (int x = 2; x < 16; x += 4) rect(DRUM_SIDE, x, 2, x, 13, yellow, 0);
        noise(POT_IRON, rgb(64, 68, 78), 0.07f);
        rect(POT_IRON, 0, 2, 15, 3, rgb(96, 102, 116), 0.03f);
        noise(POT_SOUP, rgb(224, 128, 58), 0.07f);
        disc(POT_SOUP, 4, 5, 1.5f, 1.5f, green, 0); disc(POT_SOUP, 10, 4, 1.5f, 1.3f, yellow, 0); disc(POT_SOUP, 7, 11, 1.7f, 1.4f, red, 0); disc(POT_SOUP, 12, 11, 1, 1, white, 0);
        copy(PLANKS, TILL_FRONT);
        for (int x = 0; x < 16; x++) rect(TILL_FRONT, x, 0, x, 4, (x / 2) % 2 == 0 ? green : white, 0.02f);
        disc(TILL_FRONT, 7.5f, 10, 3, 3.4f, rgb(70, 206, 120), 0.04f); line(TILL_FRONT, 6, 8, 6, 12, 0, rgb(190, 255, 210));
        copy(STONE, FOSSIL_T);
        line(FOSSIL_T, 2, 11, 12, 5, 0.6f, bone);
        for (int i = 0; i < 4; i++) { line(FOSSIL_T, 4 + i * 2, 9 - i, 3 + i * 2, 6 - i, 0, bone); line(FOSSIL_T, 5 + i * 2, 10 - i, 6 + i * 2, 13 - i, 0, bone); }
        disc(FOSSIL_T, 12.5f, 4, 1.8f, 1.8f, bone, 0); set(FOSSIL_T, 13, 4, ink);
        crystal(CRYST_V, rgb(170, 96, 232)); crystal(CRYST_B, rgb(100, 206, 250));
        noise(VOLC_CORE_T, rgb(54, 40, 44), 0.07f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float d = (x - 7.5f) * (x - 7.5f) + (y - 7.5f) * (y - 7.5f);
            if (d < 22) set(VOLC_CORE_T, x, y, d < 6 ? rgb(255, 244, 180) : d < 13 ? rgb(255, 190, 60) : lava);
            else if (x == y || x == 15 - y) set(VOLC_CORE_T, x, y, lava);
        }
        noise(CLOUD_T, rgb(246, 250, 255), 0.015f);
        disc(CLOUD_T, 4, 12, 4, 2.4f, rgb(226, 236, 250), 0.01f); disc(CLOUD_T, 12, 6, 4, 2.2f, rgb(232, 240, 252), 0.01f);
        noise(RUIN_T, rgb(92, 152, 148), 0.06f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (y % 5 == 4 || (x + (y / 5) * 4) % 8 == 7) set(RUIN_T, x, y, rgb(58, 108, 110));
        disc(RUIN_T, 4, 7, 1.4f, 1.2f, rgb(120, 196, 160), 0.03f); disc(RUIN_T, 11, 12, 1.6f, 1, rgb(120, 196, 160), 0.03f);
        noise(RUIN_LAMP_T, rgb(206, 250, 240), 0.03f);
        for (int i = 0; i < 16; i++) for (int e = 0; e < 16; e += 5) { set(RUIN_LAMP_T, i, e, rgb(110, 196, 190)); set(RUIN_LAMP_T, e, i, rgb(110, 196, 190)); }
        noise(SKYL_BODY, rgb(236, 244, 255), 0.02f);
        for (int y = 9; y < 16; y++) for (int x = 0; x < 16; x++) if ((x / 2 + y / 2) % 3 == 0) set(SKYL_BODY, x, y, rgb(206, 224, 250));
        copy(SKYL_BODY, SKYL_FACE);
        rect(SKYL_FACE, 3, 6, 4, 9, rgb(50, 62, 110), 0); rect(SKYL_FACE, 11, 6, 12, 9, rgb(50, 62, 110), 0);
        set(SKYL_FACE, 3, 6, white); set(SKYL_FACE, 11, 6, white);
        rect(SKYL_FACE, 1, 10, 3, 11, rgb(255, 184, 204), 0); rect(SKYL_FACE, 12, 10, 14, 11, rgb(255, 184, 204), 0);
        rect(SKYL_FACE, 7, 10, 8, 10, rgb(50, 62, 110), 0);
        noise(SUB_HULL, rgb(246, 186, 50), 0.04f);
        rect(SUB_HULL, 0, 7, 15, 8, rgb(214, 146, 34), 0.03f);
        for (int x = 1; x < 16; x += 4) { set(SUB_HULL, x, 2, rgb(190, 124, 30)); set(SUB_HULL, x, 13, rgb(190, 124, 30)); }
        copy(SUB_HULL, SUB_PORT);
        disc(SUB_PORT, 7.5f, 7.5f, 5.4f, 5.4f, rgb(176, 184, 196), 0.03f); disc(SUB_PORT, 7.5f, 7.5f, 4, 4, rgb(120, 210, 246), 0.03f); line(SUB_PORT, 5, 8, 8, 5, 0, white);
        noise(MAGMA_SKIN, rgb(58, 42, 46), 0.09f); noise(MAGMA_COOL, rgb(112, 126, 148), 0.07f);
        for (int t : new int[]{MAGMA_SKIN, MAGMA_COOL}) {
            int c = t == MAGMA_SKIN ? lava : rgb(170, 226, 250);
            line(t, 0, 4, 6, 7, 0, c); line(t, 6, 7, 9, 2, 0, c); line(t, 6, 7, 8, 15, 0, c); line(t, 8, 11, 15, 9, 0, c); line(t, 9, 2, 15, 3, 0, c);
        }
        copy(MAGMA_SKIN, MAGMA_FACE);
        rect(MAGMA_FACE, 2, 5, 5, 7, rgb(255, 236, 130), 0); rect(MAGMA_FACE, 10, 5, 13, 7, rgb(255, 236, 130), 0);
        line(MAGMA_FACE, 1, 3, 6, 5, 0, ink); line(MAGMA_FACE, 14, 3, 9, 5, 0, ink);
        rect(MAGMA_FACE, 3, 10, 12, 13, lava, 0.1f); for (int x = 4; x < 13; x += 3) rect(MAGMA_FACE, x, 10, x, 11, rgb(58, 42, 46), 0);
        // ---- icones dos blocos
        int t = I_B44;
        clear(t);
        disc(t, 7.5f, 6.5f, 7, 3, blue, 0.03f); disc(t, 7.5f, 6.5f, 5, 2, rgb(40, 50, 84), 0.03f); rect(t, 2, 9, 3, 13, ink, 0); rect(t, 12, 9, 13, 13, ink, 0); t++;
        clear(t);
        for (int i = 0; i < 12; i++) rect(t, 2 + i, 2 + i, 4 + i > 15 ? 15 : 4 + i, 3 + i, i % 4 < 2 ? yellow : rgb(255, 224, 120), 0);
        rect(t, 2, 2, 2, 14, red, 0); for (int y = 5; y < 15; y += 3) rect(t, 2, y, 2 + y / 3, y, red, 0); outline(t, ink); t++;
        clear(t);
        rect(t, 2, 3, 3, 14, wood, 0.05f); rect(t, 12, 7, 13, 14, wood, 0.05f); line(t, 3, 3, 12, 7, 0, ink); rect(t, 7, 6, 8, 9, red, 0); t++;
        clear(t);
        disc(t, 7.5f, 6.5f, 6.4f, 6.4f, red, 0.02f); disc(t, 7.5f, 6.5f, 5, 5, 0, 0);
        line(t, 7.5f, 1, 7.5f, 12, 0, yellow); line(t, 2, 6.5f, 13, 6.5f, 0, yellow); line(t, 3, 2, 12, 11, 0, yellow); line(t, 12, 2, 3, 11, 0, yellow);
        line(t, 7, 7, 4, 15, 0, wood); line(t, 8, 7, 11, 15, 0, wood); t++;
        clear(t);
        rect(t, 1, 3, 14, 14, rgb(74, 42, 34), 0.04f); rect(t, 2, 8, 13, 11, white, 0); for (int x = 4; x < 13; x += 2) rect(t, x, 8, x, 9, ink, 0); outline(t, ink); t++;
        clear(t);
        rect(t, 3, 6, 12, 14, red, 0.03f); disc(t, 7.5f, 6, 5, 1.8f, white, 0); rect(t, 3, 13, 12, 14, rgb(216, 220, 228), 0); line(t, 1, 1, 6, 5, 0, wood); line(t, 14, 1, 9, 5, 0, wood); outline(t, ink); t++;
        clear(t);
        disc(t, 7.5f, 9.5f, 6, 5, rgb(64, 68, 78), 0.05f); rect(t, 1, 0, 14, 5, 0, 0); disc(t, 7.5f, 6, 6, 1.8f, rgb(224, 128, 58), 0.04f); set(t, 5, 6, green); set(t, 9, 6, yellow); rect(t, 10, 1, 10, 5, wood, 0); outline(t, ink); t++;
        copy(TILL_FRONT, t); t++;
        clear(t);
        rect(t, 2, 11, 13, 14, rgb(130, 130, 138), 0.06f); line(t, 3, 9, 12, 5, 0.5f, bone); disc(t, 12, 4, 2, 2, bone, 0); for (int x = 5; x < 11; x += 2) line(t, x, 8 - (x - 5) / 2, x, 10, 0, bone); set(t, 12, 4, ink); outline(t, ink); t++;
        for (int k = 0; k < 2; k++, t++) {
            clear(t);
            rect(t, 4, 12, 11, 14, k == 0 ? rgb(54, 46, 54) : wood, 0.04f); rect(t, 7, 9, 8, 11, yellow, 0); disc(t, 7.5f, 5.5f, 4, 4, yellow, 0.04f); rect(t, 1, 4, 3, 6, yellow, 0); rect(t, 12, 4, 14, 6, yellow, 0);
            disc(t, 7.5f, 5, 1.8f, 1.8f, k == 0 ? lava : red, 0); outline(t, ink);
        }
        // ---- icones dos itens
        t = I_ITEMS44;
        clear(t);
        disc(t, 7.5f, 9, 6.8f, 4, rgb(246, 186, 50), 0.03f); rect(t, 6, 3, 9, 5, rgb(246, 186, 50), 0); rect(t, 7, 1, 7, 3, ink, 0);
        for (int x = 4; x < 12; x += 3) disc(t, x, 9, 1.1f, 1.1f, rgb(120, 210, 246), 0); rect(t, 14, 6, 14, 11, red, 0); outline(t, ink);
        t++;
        for (int k = 0; k < 3; k++) for (int p = 0; p < 3; p++, t++) {
            clear(t);
            if (p == 0) {
                if (k == 0) { disc(t, 9, 5, 4, 2.6f, bone, 0.04f); line(t, 6, 6, 2, 13, 1, bone); }
                else if (k == 1) { disc(t, 8, 8, 5, 4, bone, 0.04f); line(t, 5, 5, 2, 1, 0.4f, bone); line(t, 11, 5, 13, 1, 0.4f, bone); line(t, 3, 10, 0, 9, 0.4f, bone); }
                else { disc(t, 5, 7, 3, 2.6f, bone, 0.04f); line(t, 7, 7, 15, 9, 0.5f, bone); line(t, 4, 5, 1, 1, 0.5f, bone); }
                disc(t, k == 0 ? 10 : k == 1 ? 7 : 5, k == 0 ? 5 : 7, 1, 1, ink, 0);
            } else if (p == 1) {
                line(t, 1, 3 + k, 14, 4 + k, 0.7f, bone);
                for (int x = 3; x < 14; x += k == 2 ? 2 : 3) line(t, x, 5 + k, x - 1, 12 + k / 2, 0, bone);
                if (k == 2) { line(t, 7, 5, 1, 14, 0, bone); line(t, 8, 5, 15, 14, 0, bone); }
            } else {
                line(t, 1, 3, 9, 8 + k, 1, bone); line(t, 9, 8 + k, 14, 13, 0.3f, bone);
                if (k == 1) { line(t, 4, 5, 5, 2, 0, bone); line(t, 8, 7, 9, 4, 0, bone); }
                if (k == 2) disc(t, 13, 12, 2, 2, bone, 0);
            }
            outline(t, rgb(92, 76, 60));
        }
        int[] food = {rgb(240, 110, 120), rgb(236, 150, 60), rgb(150, 100, 64), rgb(246, 176, 70), rgb(214, 160, 90), rgb(246, 206, 96), rgb(232, 180, 100),
                rgb(206, 140, 76), rgb(252, 216, 90), rgb(206, 146, 86), rgb(250, 170, 190), rgb(226, 168, 70), rgb(128, 150, 92)};
        int[] dot = {yellow, green, rgb(240, 220, 190), red, green, red, rgb(150, 80, 40), rgb(120, 190, 90), red, rgb(190, 40, 70), white, rgb(140, 80, 30), rgb(186, 110, 190)};
        for (int k = 0; k < 13; k++, t++) {
            if (k == 4) {
                clear(t);
                disc(t, 7.5f, 5.5f, 6, 3.4f, food[k], 0.04f); rect(t, 2, 7, 13, 8, green, 0.05f); rect(t, 2, 9, 13, 10, rgb(120, 66, 40), 0.05f); rect(t, 2, 11, 13, 13, food[k], 0.04f);
                set(t, 5, 4, white); set(t, 8, 3, white); set(t, 10, 5, white);
            } else if (k == 5) {
                clear(t);
                for (int y = 2; y < 15; y++) rect(t, 2 + (y - 2) / 2, y, 13 - (y - 2) / 2, y, y < 4 ? rgb(206, 140, 76) : food[k], 0.03f);
                disc(t, 6, 6, 1.3f, 1.3f, red, 0); disc(t, 9.5f, 7, 1.3f, 1.3f, red, 0); disc(t, 7.5f, 10, 1.2f, 1.2f, red, 0);
            } else if (k == 10) {
                clear(t);
                rect(t, 4, 4, 11, 14, food[k], 0.03f); rect(t, 4, 3, 11, 4, white, 0); line(t, 9, 0, 8, 4, 0, red);
            } else bowl(t, food[k], dot[k], k == 0 || k == 1 || k == 2 || k == 3 || k == 12);
            outline(t, ink);
        }
        clear(t);
        line(t, 2, 14, 10, 6, 0.6f, rgb(70, 50, 54)); disc(t, 11.5f, 4.5f, 3, 3, lava, 0.05f); disc(t, 11.5f, 4.5f, 1.4f, 1.4f, rgb(255, 240, 160), 0); outline(t, ink); t++;
        clear(t);
        line(t, 2, 14, 13, 2, 0, rgb(170, 190, 226));
        for (int i = 0; i < 9; i++) { line(t, 5 + i, 11 - i, 4 + i - 2, 8 - i < 0 ? 0 : 8 - i, 0, rgb(226, 240, 255)); line(t, 5 + i, 11 - i, 8 + i > 15 ? 15 : 8 + i, 11 - i, 0, rgb(200, 224, 255)); }
        outline(t, rgb(110, 136, 190));
        copy(NOTE, FLUTE);
    }

    private void generate43() {
        int stone = rgb(204, 182, 158), dark = rgb(138, 114, 100), gold = rgb(250, 200, 80), teal = rgb(84, 206, 206), white = rgb(250, 248, 240),
                wood = rgb(140, 98, 56), red = rgb(206, 58, 62), ink = rgb(44, 36, 40);
        noise(TWIN_BRICK, stone, 0.05f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++)
            if (y % 8 == 7 || (x + (y / 8) * 4) % 8 == 7) set(TWIN_BRICK, x, y, dark);
        noise(TWIN_LAMP, rgb(255, 226, 150), 0.04f);
        twinSuns(TWIN_LAMP, rgb(255, 176, 40), rgb(60, 190, 200));
        for (int i = 0; i < 16; i++) { set(TWIN_LAMP, i, 0, dark); set(TWIN_LAMP, i, 15, dark); set(TWIN_LAMP, 0, i, dark); set(TWIN_LAMP, 15, i, dark); }
        noise(TWIN_GATE, rgb(92, 104, 128), 0.05f);
        for (int x = 1; x < 16; x += 4) rect(TWIN_GATE, x, 0, x + 1, 15, rgb(150, 164, 190), 0.03f);
        rect(TWIN_GATE, 0, 3, 15, 4, gold, 0.04f); rect(TWIN_GATE, 0, 11, 15, 12, teal, 0.04f);
        noise(TWIN_SEAL, rgb(112, 92, 86), 0.05f);
        twinSuns(TWIN_SEAL, gold, teal);
        for (int i = 0; i < 16; i++) for (int e = 0; e < 16; e += 15) { set(TWIN_SEAL, i, e, gold); set(TWIN_SEAL, e, i, teal); }
        noise(TWIN_TILE, rgb(186, 178, 176), 0.05f);
        noise(TWIN_MARK, rgb(120, 240, 200), 0.03f);
        for (int i = 0; i < 16; i++) for (int e = 0; e < 16; e += 15) {
            set(TWIN_TILE, i, e, dark); set(TWIN_TILE, e, i, dark);
            set(TWIN_MARK, i, e, rgb(40, 140, 120)); set(TWIN_MARK, e, i, rgb(40, 140, 120));
        }
        noise(TWIN_CORE, rgb(80, 66, 70), 0.05f);
        rect(TWIN_CORE, 1, 1, 14, 14, rgb(120, 96, 92), 0.04f);
        twinSuns(TWIN_CORE, gold, teal);
        rect(TWIN_CORE, 0, 0, 15, 1, gold, 0.04f); rect(TWIN_CORE, 0, 14, 15, 15, gold, 0.04f);
        for (int x = 0; x < 16; x++) rect(AWNING, x, 0, x, 15, (x / 4) % 2 == 0 ? red : white, 0.02f);
        int t = I_STALL;
        clear(t);
        for (int x = 1; x <= 14; x++) rect(t, x, 2, x, 5, ((x - 1) / 2) % 2 == 0 ? red : white, 0.02f);
        rect(t, 2, 6, 2, 14, wood, 0); rect(t, 13, 6, 13, 14, wood, 0); rect(t, 1, 10, 14, 14, wood, 0.05f);
        disc(t, 5, 9, 1.4f, 1.4f, red, 0); disc(t, 8, 9, 1.4f, 1.4f, gold, 0); disc(t, 11, 9, 1.4f, 1.4f, rgb(90, 180, 80), 0);
        outline(t, ink);
        t = I_TWIN;
        clear(t);
        line(t, 3, 1, 7, 5, 0, gold); line(t, 12, 1, 8, 5, 0, gold);
        disc(t, 5, 9, 3.4f, 3.4f, gold, 0.03f); disc(t, 10, 9, 3.4f, 3.4f, teal, 0.03f); rect(t, 7, 8, 8, 9, white, 0);
        outline(t, ink);
        rect(SKY_DEEP, 0, 0, 15, 15, rgb(40, 84, 176), 0);
        rect(SKY_WARM, 0, 0, 15, 15, rgb(255, 196, 120), 0);
    }

    private void generate42() {
        int ink = rgb(44, 36, 40), wood = rgb(140, 98, 56), white = rgb(244, 244, 240), red = rgb(206, 58, 62), blue = rgb(60, 110, 210),
                yellow = rgb(250, 210, 70), green = rgb(52, 124, 62), leaf = rgb(40, 100, 52);
        for (int i = 0; i < PALETTE.length; i++) rect(PAL0 + i, 0, 0, 15, 15, hex(PALETTE[i]), 0);
        // vidro do aquario: so a moldura fina e um brilho no canto
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                if (x == 0 || y == 0 || x == 15 || y == 15) rect(AQUA_GLASS, x, y, x, y, rgb(215, 238, 250), 0);
        int t = CANVAS_BLANK;
        rect(t, 0, 0, 15, 15, rgb(246, 242, 230), 0.02f);
        t = PLAQUE;
        rect(t, 0, 0, 15, 15, wood, 0.06f);
        rect(t, 1, 1, 14, 14, rgb(196, 150, 96), 0.05f);
        for (int y = 0; y < 5; y++) rect(t, 7 - y, 3 + y, 8 + y, 3 + y, red, 0);
        rect(t, 4, 8, 11, 12, white, 0); rect(t, 7, 9, 8, 12, wood, 0);
        t = BUNTING;
        clear(t);
        rect(t, 0, 0, 15, 0, ink, 0);
        int[] fl = {red, yellow, blue, rgb(80, 180, 80)};
        for (int k = 0; k < 4; k++) {
            rect(t, k * 4, 1, k * 4 + 2, 5, fl[k], 0.04f);
            rect(t, k * 4, 6, k * 4, 7, fl[k], 0.04f); rect(t, k * 4 + 2, 6, k * 4 + 2, 7, fl[k], 0.04f);
        }
        t = FAIRY;
        clear(t);
        for (int x = 0; x < 16; x++) set(t, x, 1 + (x % 8 < 4 ? x % 4 / 2 : (7 - x % 8) / 2), leaf);
        for (int k = 0; k < 4; k++) rect(t, k * 4 + 1, 3 + k % 2, k * 4 + 2, 5 + k % 2, fl[k], 0);
        t = FLAME;
        clear(t);
        disc(t, 8, 11, 5.5f, 4.5f, rgb(240, 110, 30), 0.06f); disc(t, 5, 7, 2, 4, rgb(240, 110, 30), 0.06f);
        disc(t, 9, 5, 2.4f, 5, rgb(246, 130, 36), 0.06f); disc(t, 12, 8, 1.6f, 3.6f, rgb(240, 110, 30), 0.06f);
        disc(t, 8, 12, 3.6f, 3.4f, yellow, 0.04f); disc(t, 9, 8, 1.4f, 3, yellow, 0.04f); disc(t, 8, 13, 1.8f, 2, rgb(255, 250, 200), 0);
        t = CAKE_SIDE;
        rect(t, 0, 0, 15, 15, rgb(222, 176, 110), 0.05f); rect(t, 0, 8, 15, 11, rgb(250, 240, 244), 0.02f);
        for (int x = 0; x < 16; x++) rect(t, x, 9, x, 11 + (x * 7 % 3), rgb(244, 150, 180), 0.02f);
        t = CAKE_TOP;
        rect(t, 0, 0, 15, 15, rgb(248, 172, 196), 0.03f);
        for (int k = 0; k < 10; k++) set(t, 1 + k * 5 % 14, 1 + k * 7 % 14, fl[k % 4]);
        t = GIFT_SIDE;
        rect(t, 0, 0, 15, 15, red, 0.04f); rect(t, 6, 0, 9, 15, yellow, 0.03f);
        t = PINE;
        rect(t, 0, 0, 15, 15, green, 0.16f);
        for (int k = 0; k < 7; k++) { int x = 1 + k * 5 % 14, y = 2 + k * 9 % 13; rect(t, x, y, x + 1, y + 1, fl[k % 3], 0); }
        t = SNOW_FACE;
        rect(t, 0, 0, 15, 15, rgb(240, 246, 250), 0.02f);
        rect(t, 3, 4, 5, 6, ink, 0); rect(t, 10, 4, 12, 6, ink, 0); rect(t, 6, 8, 10, 9, rgb(240, 130, 40), 0);
        set(t, 4, 11, ink); set(t, 6, 12, ink); set(t, 8, 12, ink); set(t, 10, 12, ink); set(t, 12, 11, ink);
        t = WICKER;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) set(t, x, y, shade(rgb(186, 138, 80), ((x / 2 + y / 2) & 1) == 0 ? 1.06f : 0.84f));
        t = WHEEL;
        rect(t, 0, 0, 15, 15, rgb(40, 40, 46), 0.04f); disc(t, 7.5f, 7.5f, 4, 4, rgb(190, 194, 204), 0.03f); disc(t, 7.5f, 7.5f, 1.4f, 1.4f, ink, 0);
        // ---- icones dos blocos
        copy(PLAQUE, I_B42);
        t = I_B42 + 1;
        clear(t);
        rect(t, 1, 2, 14, 13, wood, 0.04f); rect(t, 2, 3, 13, 12, white, 0.02f); disc(t, 5, 6, 1.6f, 1.6f, yellow, 0); rect(t, 2, 10, 13, 12, rgb(90, 180, 80), 0); rect(t, 9, 6, 11, 10, red, 0);
        t++;
        clear(t);
        rect(t, 1, 2, 14, 14, wood, 0.04f); rect(t, 2, 4, 13, 12, rgb(92, 192, 240), 0.03f); rect(t, 2, 11, 13, 12, rgb(226, 206, 150), 0.03f);
        rect(t, 5, 6, 8, 8, rgb(244, 140, 50), 0); set(t, 9, 7, rgb(244, 140, 50)); rect(t, 10, 6, 10, 8, rgb(244, 140, 50), 0); set(t, 5, 6, ink);
        t++;
        copy(BUNTING, t); t++;
        copy(FAIRY, t); t++;
        copy(FLAME, t); rect(t, 1, 13, 14, 15, wood, 0.06f); t++;
        clear(t);
        rect(t, 2, 8, 13, 13, rgb(222, 176, 110), 0.04f); rect(t, 2, 6, 13, 9, rgb(248, 172, 196), 0.03f); rect(t, 1, 14, 14, 14, white, 0); rect(t, 7, 3, 8, 5, blue, 0); set(t, 7, 2, yellow);
        outline(t, ink); t++;
        clear(t);
        disc(t, 5, 5, 3, 3.6f, red, 0.03f); disc(t, 11, 4.5f, 3, 3.6f, yellow, 0.03f); disc(t, 8, 7.5f, 2.6f, 3.2f, blue, 0.03f); rect(t, 8, 11, 8, 14, ink, 0);
        t++;
        clear(t);
        disc(t, 8, 11.5f, 4.4f, 3.4f, white, 0.02f); disc(t, 8, 5.5f, 3, 3, white, 0.02f); set(t, 7, 5, ink); set(t, 9, 5, ink); rect(t, 8, 6, 10, 6, rgb(240, 130, 40), 0);
        outline(t, ink); t++;
        clear(t);
        for (int y = 0; y < 11; y++) rect(t, 7 - (y % 4 + y / 4 * 2) / 1, 2 + y, 8 + (y % 4 + y / 4 * 2) / 1, 2 + y, green, 0.1f);
        rect(t, 7, 13, 8, 15, wood, 0); rect(t, 7, 0, 8, 1, yellow, 0); set(t, 6, 6, red); set(t, 9, 8, yellow); set(t, 5, 11, blue); set(t, 10, 12, red);
        t++;
        clear(t);
        rect(t, 2, 7, 13, 14, red, 0.04f); rect(t, 1, 4, 14, 7, shade(red, 1.15f), 0.03f); rect(t, 7, 4, 8, 14, yellow, 0); disc(t, 5.5f, 2.5f, 1.8f, 1.2f, yellow, 0); disc(t, 10, 2.5f, 1.8f, 1.2f, yellow, 0);
        outline(t, ink);
        t = I_ITEMS42;
        clear(t);
        disc(t, 7.5f, 5, 5, 4.8f, red, 0.03f); rect(t, 7, 1, 8, 9, yellow, 0); line(t, 4, 9, 6, 12, 0, ink); line(t, 11, 9, 9, 12, 0, ink); rect(t, 6, 12, 9, 14, wood, 0.04f);
        outline(t, ink);
        t++;
        clear(t);
        rect(t, 1, 8, 14, 11, red, 0.04f); rect(t, 5, 4, 11, 7, shade(red, 1.15f), 0.03f); rect(t, 6, 5, 10, 7, rgb(150, 216, 246), 0); disc(t, 4, 12, 2, 2, ink, 0); disc(t, 11.5f, 12, 2, 2, ink, 0); set(t, 14, 9, yellow);
        outline(t, ink);
    }

    private void generate40() {
        int leaf = rgb(74, 150, 58), dark = rgb(48, 108, 42);
        // batata: moita baixa que abre flores claras quando madura
        for (int st = 0; st < 4; st++) {
            int t = POTATO0 + st;
            clear(t);
            for (int k = 0; k < 3 + st * 2; k++) {
                int x = 2 + (k * 5 + st) % 12, h = 3 + st * 2 + k % 2;
                line(t, x, 15, x + (k % 3) - 1, 15 - h, 0, k % 2 == 0 ? leaf : dark);
                disc(t, x + (k % 3) - 0.5f, 15 - h, 1.8f, 1.4f, k % 2 == 0 ? leaf : shade(leaf, 0.86f), 0.06f);
            }
            if (st == 3) {
                int[][] fl = {{3, 6}, {8, 4}, {12, 7}};
                for (int[] q : fl) { rect(t, q[0], q[1], q[0] + 1, q[1] + 1, rgb(236, 226, 250), 0.02f); set(t, q[0], q[1], rgb(250, 210, 80)); }
                for (int x = 3; x < 14; x += 4) rect(t, x, 14, x + 1, 15, rgb(204, 164, 96), 0.05f);
            }
        }
        // milho: hastes altas com folhas arqueadas; maduro mostra as espigas
        for (int st = 0; st < 4; st++) {
            int t = CORN0 + st, h = 4 + st * 4;
            clear(t);
            for (int x = 3; x <= 12; x += 9) {
                line(t, x, 15, x, 16 - h, 0, rgb(96, 158, 60));
                for (int k = 2; k < h; k += 4) {
                    line(t, x, 15 - k, x + 3, 12 - k, 0, leaf);
                    line(t, x, 14 - k, x - 3, 11 - k, 0, dark);
                }
            }
            if (st == 3) for (int x = 4; x <= 11; x += 6) {
                rect(t, x, 6, x + 1, 10, rgb(246, 204, 66), 0.08f);
                set(t, x, 5, rgb(170, 110, 60)); set(t, x + 1, 5, rgb(170, 110, 60));
            }
        }
        copy(STEM0, PSTEM0);
        copy(STEM1, PSTEM1);
        rect(PSTEM1, 7, 6, 9, 7, rgb(250, 176, 50), 0.05f);
        // abobora
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            float g = 0.82f + 0.2f * (float) Math.abs(Math.sin((x + 0.5f) * Math.PI / 4));
            set(PUMPKIN_SIDE, x, y, shade(rgb(232, 134, 38), g * (y > 13 ? 0.85f : 1f)));
            float d = (float) Math.sqrt((x - 7.5f) * (x - 7.5f) + (y - 7.5f) * (y - 7.5f));
            float a = (float) Math.atan2(y - 7.5f, x - 7.5f);
            set(PUMPKIN_TOP, x, y, d < 1.8f ? rgb(92, 116, 46) : shade(rgb(226, 128, 36), 0.86f + 0.14f * (float) Math.abs(Math.cos(a * 4))));
        }
        // iluminada: janelinhas em losango e uma fileira de furinhos
        copy(PUMPKIN_SIDE, PUMPKIN_LIT);
        int glow = rgb(255, 236, 130), rim = rgb(150, 72, 16);
        for (int k = 0; k < 2; k++) {
            int cx = 4 + k * 8;
            for (int y = -3; y <= 3; y++) for (int x = -3; x <= 3; x++) {
                int d = Math.abs(x) + Math.abs(y);
                if (d <= 3 && cx + x < 16) set(PUMPKIN_LIT, cx + x, 6 + y, d == 3 ? rim : glow);
            }
        }
        for (int x = 1; x < 16; x += 3) set(PUMPKIN_LIT, x, 12, glow);
        // caixa de musica: madeira escura, grade de som em arcos e manivela
        noise(MUSIC_SIDE, rgb(112, 62, 48), 0.05f);
        for (int i = 0; i < 16; i++) {
            set(MUSIC_SIDE, i, 0, rgb(206, 152, 70)); set(MUSIC_SIDE, i, 15, rgb(206, 152, 70));
        }
        for (int y = 3; y < 13; y++) for (int x = 2; x < 14; x++) {
            float d = (float) Math.sqrt((x - 7.5f) * (x - 7.5f) + (y - 12.5f) * (y - 12.5f));
            if (d < 9) set(MUSIC_SIDE, x, y, ((int) d) % 2 == 0 ? rgb(40, 26, 28) : rgb(206, 152, 70));
        }
        noise(MUSIC_TOP, rgb(124, 70, 54), 0.05f);
        disc(MUSIC_TOP, 8, 8, 5.5f, 5.5f, rgb(36, 32, 40), 0.05f);
        disc(MUSIC_TOP, 8, 8, 1.8f, 1.8f, rgb(206, 152, 70), 0.02f);
        line(MUSIC_TOP, 13, 2, 9, 7, 0, rgb(222, 222, 230));
        // alcapao: tabuas com reforcos e duas frestas
        copy(PLANKS, TRAPDOOR);
        for (int i = 0; i < 16; i++) for (int e = 0; e < 16; e += 15) {
            set(TRAPDOOR, i, e, rgb(110, 76, 42)); set(TRAPDOOR, e, i, rgb(110, 76, 42));
        }
        for (int k = 4; k < 12; k += 5) rect(TRAPDOOR, 3, k, 12, k + 1, rgb(70, 46, 26), 0.04f);
        rect(TRAPDOOR, 1, 2, 2, 3, rgb(170, 170, 180), 0.03f); rect(TRAPDOOR, 1, 12, 2, 13, rgb(170, 170, 180), 0.03f);
        clear(I_WALL);
        int st = rgb(132, 132, 138);
        rect(I_WALL, 6, 1, 9, 14, st, 0.1f); rect(I_WALL, 0, 4, 5, 14, shade(st, 0.85f), 0.1f); rect(I_WALL, 10, 4, 15, 14, shade(st, 0.85f), 0.1f);
        for (int x = 0; x < 16; x++) if (x < 6 || x > 9) set(I_WALL, x, 9, rgb(84, 84, 90));
        clear(NOTE);
        rect(NOTE, 6, 2, 7, 12, rgb(255, 214, 90), 0); disc(NOTE, 5.5f, 12, 2.6f, 2f, rgb(255, 214, 90), 0);
        rect(NOTE, 8, 2, 11, 4, rgb(255, 214, 90), 0);
        noise(ROPE, rgb(184, 142, 84), 0.1f);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((x + y) % 4 == 0) set(ROPE, x, y, rgb(136, 98, 52));

        // ---- icones dos itens
        int i0 = I_ITEMS40 - Items.FIRST_40, ink = rgb(44, 30, 20);
        for (int k = 0; k < 2; k++) {
            int t = i0 + Items.POTATO + k;
            clear(t);
            disc(t, 8, 8.5f, 5.6f, 4.2f, k == 0 ? rgb(206, 166, 98) : rgb(176, 116, 58), 0.06f);
            if (k == 0) { set(t, 5, 7, rgb(150, 112, 60)); set(t, 9, 10, rgb(150, 112, 60)); set(t, 11, 7, rgb(150, 112, 60)); }
            else rect(t, 6, 7, 10, 8, rgb(252, 226, 140), 0.04f);
            outline(t, ink);
            t = i0 + Items.CORN_COB + k;
            clear(t);
            for (int q = 0; q < 9; q++) for (int w = 0; w < 4; w++)
                set(t, 11 - q + w / 2, 2 + q + w - w / 2, shade(k == 0 ? rgb(250, 208, 70) : rgb(214, 140, 44), (q + w) % 2 == 0 ? 1f : 0.82f));
            line(t, 3, 13, 7, 8, 1, leaf); line(t, 3, 13, 9, 12, 1, dark);
            outline(t, ink);
        }
        int t = i0 + Items.PUMPKIN_SEEDS;
        clear(t);
        int[][] sd = {{4, 5}, {9, 3}, {7, 8}, {12, 8}, {4, 11}, {10, 12}};
        for (int[] q : sd) disc(t, q[0], q[1], 1.6f, 1.3f, rgb(244, 232, 196), 0.03f);
        outline(t, rgb(120, 100, 66));
        t = i0 + Items.PUMPKIN_SOUP;
        clear(t);
        disc(t, 8, 9, 6.4f, 5, rgb(136, 88, 50), 0.05f);
        clearRow(t, 0, 6);
        disc(t, 8, 7, 6.4f, 1.9f, rgb(240, 150, 44), 0.04f); set(t, 6, 7, leaf); set(t, 10, 6, leaf);
        outline(t, ink);
        t = i0 + Items.CORN_CAKE;
        clear(t);
        rect(t, 2, 6, 13, 12, rgb(246, 204, 96), 0.05f); rect(t, 2, 5, 13, 6, rgb(196, 124, 50), 0.05f); rect(t, 2, 9, 13, 9, rgb(255, 240, 190), 0);
        outline(t, ink);
        t = i0 + Items.LASSO;
        clear(t);
        for (int a = 0; a < 40; a++) {
            double q = a * Math.PI / 20;
            set(t, (int) Math.round(6.5 + 4.6 * Math.cos(q)), (int) Math.round(5.5 + 3.6 * Math.sin(q)), a % 4 < 2 ? rgb(214, 172, 106) : rgb(166, 122, 66));
        }
        line(t, 10, 8, 13, 14, 1, rgb(190, 148, 86));
        outline(t, rgb(70, 46, 24));
        for (int k = 0; k < 2; k++) {
            t = i0 + Items.SPEAR + k;
            clear(t);
            line(t, 2, 13, 10, 5, 0, rgb(140, 96, 52));
            int m = k == 0 ? rgb(214, 218, 226) : rgb(110, 226, 224);
            for (int q = 0; q < 4; q++) line(t, 10 + q, 5 - q, 13, 2 + 0 * q, 1, shade(m, 0.86f + q * 0.05f));
            set(t, 14, 1, shade(m, 1.1f)); set(t, 9, 6, rgb(190, 60, 50)); set(t, 8, 7, rgb(190, 60, 50));
            outline(t, rgb(36, 34, 44));
        }
        int[] lab = {rgb(250, 200, 90), rgb(110, 170, 230), rgb(236, 110, 90), rgb(232, 90, 40), rgb(190, 230, 250)};
        for (int k = 0; k < Items.DISCS; k++) {
            t = i0 + Items.DISC + k;
            clear(t);
            disc(t, 8, 8, 6.6f, 6.6f, rgb(46, 44, 54), 0.04f);
            disc(t, 8, 8, 4.8f, 4.8f, rgb(62, 60, 72), 0.04f);
            disc(t, 8, 8, 3.1f, 3.1f, lab[k], 0.03f);
            set(t, 7, 7, ink); set(t, 8, 8, ink); set(t, 4, 5, rgb(150, 150, 170)); set(t, 5, 4, rgb(150, 150, 170));
        }
        int[] fc = {rgb(226, 58, 50), rgb(60, 110, 226), rgb(246, 206, 60), rgb(70, 180, 76), rgb(238, 238, 242)};
        for (int k = 0; k < Items.FIREWORKS; k++) {
            t = i0 + Items.FIREWORK + k;
            clear(t);
            rect(t, 6, 5, 9, 11, fc[k], 0.03f); rect(t, 6, 7, 9, 8, rgb(250, 246, 230), 0);
            rect(t, 7, 2, 8, 2, shade(fc[k], 0.75f), 0); rect(t, 6, 3, 9, 4, shade(fc[k], 0.75f), 0);
            rect(t, 10, 6, 10, 15, rgb(150, 106, 60), 0);
            set(t, 7, 12, rgb(255, 170, 50)); set(t, 8, 13, rgb(255, 220, 90));
            outline(t, ink);
        }
    }

    private void clearRow(int t, int y0, int y1) { for (int y = y0; y <= y1; y++) for (int x = 0; x < 16; x++) set(t, x, y, 0); }

    private void generate39() {
        noise(RAY_SKIN, rgb(70, 88, 122), 0.06f);
        for (int k = 0; k < 12; k++) set(RAY_SKIN, rnd.nextInt(16), rnd.nextInt(16), rgb(170, 190, 214));
        copy(RAY_SKIN, RAY_FACE);
        rect(RAY_FACE, 2, 4, 4, 7, rgb(245, 240, 170), 0); rect(RAY_FACE, 11, 4, 13, 7, rgb(245, 240, 170), 0);
        rect(RAY_FACE, 3, 5, 3, 7, rgb(20, 24, 36), 0); rect(RAY_FACE, 12, 5, 12, 7, rgb(20, 24, 36), 0);
        noise(JELLY, rgb(238, 150, 206), 0.05f);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            if (x % 4 == 0) set(JELLY, x, y, rgb(250, 188, 226));
            if (y > 13) set(JELLY, x, y, rgb(255, 224, 242));
        }
        noise(JELLY_ARM, rgb(212, 128, 214), 0.08f);
        noise(CRAB, rgb(214, 96, 52), 0.07f);
        for (int k = 0; k < 9; k++) set(CRAB, rnd.nextInt(16), rnd.nextInt(16), rgb(246, 160, 96));
        copy(CRAB, CRAB_FACE);
        rect(CRAB_FACE, 5, 10, 10, 11, rgb(110, 40, 24), 0);
        // peixes de recife: corpo de uma cor, faixas de outra
        int[][] rf = {{rgb(244, 120, 128), rgb(84, 62, 150)}, {rgb(252, 220, 60), rgb(40, 60, 130)}, {rgb(60, 130, 240), rgb(250, 210, 70)},
                {rgb(180, 80, 210), rgb(250, 170, 60)}, {rgb(70, 210, 170), rgb(230, 70, 110)}};
        for (int i = 0; i < REEF_COLORS; i++) {
            noise(REEF0 + i, rf[i][0], 0.04f);
            for (int y = 0; y < 16; y++) for (int x = 3; x < 16; x += 6) { set(REEF0 + i, x, y, rf[i][1]); set(REEF0 + i, x + 1, y, rf[i][1]); }
        }
        // armario: duas portas com puxador
        copy(PLANKS, WARD_SIDE);
        for (int i = 0; i < 16; i++) for (int e = 0; e < 16; e += 15) {
            set(WARD_SIDE, i, e, rgb(96, 64, 36)); set(WARD_SIDE, e, i, rgb(96, 64, 36));
        }
        copy(WARD_SIDE, WARD_FRONT);
        rect(WARD_FRONT, 2, 2, 6, 13, rgb(150, 108, 64), 0.04f); rect(WARD_FRONT, 9, 2, 13, 13, rgb(150, 108, 64), 0.04f);
        for (int y = 0; y < 16; y++) { set(WARD_FRONT, 7, y, rgb(80, 52, 30)); set(WARD_FRONT, 8, y, rgb(80, 52, 30)); }
        rect(WARD_FRONT, 6, 7, 6, 9, rgb(236, 200, 90), 0); rect(WARD_FRONT, 9, 7, 9, 9, rgb(236, 200, 90), 0);
        clear(I_MASK);
        rect(I_MASK, 2, 4, 13, 11, rgb(240, 150, 40), 0.04f);
        rect(I_MASK, 3, 5, 12, 9, rgb(130, 210, 236), 0.04f);
        rect(I_MASK, 7, 9, 8, 11, rgb(240, 150, 40), 0);
        line(I_MASK, 4, 8, 6, 5, 0.5f, rgb(230, 250, 255));
        rect(I_MASK, 0, 6, 1, 8, rgb(40, 40, 48), 0); rect(I_MASK, 14, 6, 15, 8, rgb(40, 40, 48), 0);
        outline(I_MASK, rgb(70, 40, 14));
        clear(I_FLIPPERS);
        for (int k = 0; k < 2; k++) {
            int x = 1 + k * 7;
            rect(I_FLIPPERS, x + 2, 1, x + 4, 6, rgb(40, 60, 70), 0);
            for (int y = 7; y < 15; y++) for (int i = 0; i <= 5; i++) set(I_FLIPPERS, x + i, y, i % 2 == 0 ? rgb(30, 160, 150) : rgb(50, 200, 184));
        }
        outline(I_FLIPPERS, rgb(12, 50, 52));
        crabIcon(I_CRAB_RAW, rgb(150, 110, 90));
        crabIcon(I_CRAB_COOKED, rgb(226, 92, 44));
        int wd = rgb(176, 130, 78), dk = rgb(128, 90, 50);
        clear(I_CHAIR);
        rect(I_CHAIR, 3, 1, 5, 14, wd, 0.05f); rect(I_CHAIR, 5, 8, 12, 9, wd, 0.05f); rect(I_CHAIR, 11, 10, 12, 14, dk, 0.05f);
        outline(I_CHAIR, rgb(70, 46, 24));
        clear(I_DINING);
        rect(I_DINING, 1, 4, 14, 6, wd, 0.05f); rect(I_DINING, 2, 7, 3, 14, dk, 0.05f); rect(I_DINING, 12, 7, 13, 14, dk, 0.05f);
        outline(I_DINING, rgb(70, 46, 24));
        // agua corrente: riscos claros no sentido da queda
        noise(WATER_FLOW, rgb(58, 116, 222), 0.05f);
        for (int x = 0; x < 16; x++) {
            int y0 = rnd.nextInt(16), l = 3 + rnd.nextInt(7);
            for (int y = 0; y < l; y++) set(WATER_FLOW, x, (y0 + y) & 15, (x & 1) == 0 ? rgb(104, 164, 242) : rgb(150, 200, 252));
        }
    }

    private void generate37() {
        // esqueleto: osso branco, cranio com rachadura e cachecol gasto
        noise(BONE, rgb(240, 240, 234), 0.05f);
        for (int k = 0; k < 9; k++) set(BONE, rnd.nextInt(16), rnd.nextInt(16), rgb(206, 208, 206));
        noise(SKULL, rgb(244, 244, 238), 0.04f);
        disc(SKULL, 4.5f, 7.5f, 2.4f, 2.2f, rgb(34, 32, 40), 0);
        disc(SKULL, 10.5f, 7.5f, 2.4f, 2.2f, rgb(34, 32, 40), 0);
        set(SKULL, 7, 10, rgb(60, 58, 64));
        set(SKULL, 8, 10, rgb(60, 58, 64));
        for (int x = 3; x <= 12; x++) {
            set(SKULL, x, 13, rgb(52, 50, 58));
            if ((x & 1) == 1) { set(SKULL, x, 12, rgb(150, 150, 150)); set(SKULL, x, 14, rgb(150, 150, 150)); }
        }
        line(SKULL, 11, 0, 12, 3, 0.4f, rgb(140, 140, 140));
        noise(RIBS, rgb(150, 60, 110), 0.1f);
        for (int y = 0; y < 16; y += 4) for (int x = 0; x < 16; x++) set(RIBS, x, y, rgb(110, 40, 82));
        clear(SEAGRASS);
        for (int k = 0; k < 7; k++) {
            int x = 1 + k * 2, h = 6 + (k * 5) % 8, c = (k & 1) == 0 ? rgb(52, 140, 72) : rgb(84, 178, 88);
            for (int y = 0; y < h; y++) set(SEAGRASS, x + (y > h / 2 ? (k % 3) - 1 : 0), 15 - y, shade(c, 0.8f + y * 0.04f));
        }
        clear(KELP);
        for (int y = 0; y < 16; y++) {
            int sw = (y / 4) % 2;
            set(KELP, 7 + sw, y, rgb(58, 104, 40));
            set(KELP, 8 + sw, y, rgb(84, 136, 48));
            if (y % 4 == 1) for (int k = 1; k <= 4; k++) {
                set(KELP, 7 + sw - k, y + (k > 2 ? 0 : 1), rgb(98, 152, 54));
                set(KELP, 8 + sw + k, (y + 2 + (k > 2 ? 0 : 1)) & 15, rgb(76, 126, 44));
            }
        }
        int[] cc = {rgb(236, 92, 150), rgb(244, 196, 60), rgb(76, 120, 232)};
        for (int i = 0; i < 3; i++) {
            int t = CORAL0 + i, c = cc[i];
            clear(t);
            line(t, 8, 15, 8, 8, 1.1f, c);
            line(t, 8, 11, 3, 6, 0.9f, shade(c, 0.86f));
            line(t, 8, 10, 13, 5, 0.9f, shade(c, 0.92f));
            line(t, 3, 6, 2, 2, 0.8f, shade(c, 1.12f));
            line(t, 13, 5, 13, 1, 0.8f, shade(c, 1.12f));
            line(t, 8, 8, 7, 2, 0.9f, shade(c, 1.15f));
            fill(CORAL_B0 + i, c);
            for (int k = 0; k < 14; k++) {
                int x = rnd.nextInt(16), y = rnd.nextInt(16);
                set(CORAL_B0 + i, x, y, shade(c, 0.66f));
                set(CORAL_B0 + i, (x + 1) & 15, y, shade(c, 0.78f));
                set(CORAL_B0 + i, x, (y + 1) & 15, shade(c, 1.2f));
            }
        }
        clear(ANEMONE);
        for (int k = 0; k < 6; k++) {
            int x = 3 + k * 2, top = 5 + (k * 3) % 4;
            for (int y = top; y < 14; y++) set(ANEMONE, x + (y < 8 ? (k < 3 ? -1 : 1) : 0), y, rgb(150, 96, 200));
            set(ANEMONE, x + (k < 3 ? -1 : 1), top, rgb(255, 240, 170));
            set(ANEMONE, x + (k < 3 ? -1 : 1), top - 1, rgb(255, 220, 110));
        }
        rect(ANEMONE, 4, 13, 12, 15, rgb(108, 62, 156), 0.05f);
    }

    private void generate36() {
        clear(I_SNOWBALL);
        disc(I_SNOWBALL, 8, 8.5f, 4.6f, 4.6f, rgb(238, 246, 252), 0.03f);
        disc(I_SNOWBALL, 9.5f, 10.5f, 2.4f, 2f, rgb(200, 220, 238), 0.03f);
        outline(I_SNOWBALL, rgb(120, 150, 180));
        clear(I_EGG);
        disc(I_EGG, 8, 9.5f, 4f, 4.4f, rgb(240, 222, 190), 0.03f);
        disc(I_EGG, 8, 6.5f, 2.8f, 3.4f, rgb(246, 230, 202), 0.03f);
        outline(I_EGG, rgb(130, 100, 70));
        clear(I_FRIED_EGG);
        disc(I_FRIED_EGG, 8, 9, 6f, 4.6f, rgb(250, 250, 246), 0.02f);
        disc(I_FRIED_EGG, 8.5f, 8.5f, 2.6f, 2.3f, rgb(246, 178, 40), 0.03f);
        outline(I_FRIED_EGG, rgb(160, 120, 80));
        bottle(I_POTION4, rgb(180, 60, 30));
        bottle(I_POTION4 + 1, rgb(40, 150, 190));
        bottle(I_POTION4 + 2, rgb(245, 150, 40));
        // asa-delta: tecido em gomos coloridos
        clear(I_GLIDER);
        for (int y = 3; y <= 9; y++)
            for (int x = 1; x <= 14; x++) {
                float d = Math.abs(x - 7.5f);
                if (y >= 3 + d * 0.55f && y <= 6 + d * 0.45f) set(I_GLIDER, x, y, ((x / 3) & 1) == 0 ? rgb(232, 110, 40) : rgb(40, 150, 150));
            }
        line(I_GLIDER, 7, 6, 4, 13, 0.5f, rgb(120, 82, 46));
        line(I_GLIDER, 8, 6, 11, 13, 0.5f, rgb(120, 82, 46));
        line(I_GLIDER, 4, 13, 11, 13, 0.5f, rgb(120, 82, 46));
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                float f = (y % 5 == 4 ? 0.86f : 1f) * (0.96f + rnd.nextFloat() * 0.06f);
                set(GLIDER_A, x, y, shade(rgb(232, 110, 40), f));
                set(GLIDER_B, x, y, shade(rgb(40, 150, 150), f));
            }
        // cogumelos luminosos: tres hastes finas com chapeu azul-esverdeado
        clear(GLOW_SHROOM);
        int[][] sh = {{4, 9}, {8, 6}, {12, 10}};
        for (int[] q : sh) {
            for (int y = q[1]; y < 16; y++) set(GLOW_SHROOM, q[0], y, rgb(196, 224, 214));
            for (int x = -2; x <= 2; x++) {
                set(GLOW_SHROOM, q[0] + x, q[1], rgb(60, 214, 190));
                if (Math.abs(x) < 2) set(GLOW_SHROOM, q[0] + x, q[1] - 1, rgb(130, 250, 224));
            }
        }
        paintings();
        rect(FRAME, 0, 0, 15, 15, rgb(134, 92, 50), 0.05f);
        rect(FRAME, 4, 4, 11, 11, rgb(196, 160, 112), 0.04f);
        for (int k = 3; k <= 12; k++) { set(FRAME, k, 3, rgb(84, 54, 28)); set(FRAME, k, 12, rgb(84, 54, 28)); set(FRAME, 3, k, rgb(84, 54, 28)); set(FRAME, 12, k, rgb(84, 54, 28)); }
        clear(I_STAND);
        rect(I_STAND, 3, 13, 12, 14, rgb(150, 150, 150), 0.04f);
        rect(I_STAND, 7, 2, 8, 12, rgb(170, 122, 70), 0.04f);
        rect(I_STAND, 3, 5, 12, 6, rgb(170, 122, 70), 0.04f);
        outline(I_STAND, rgb(80, 54, 30));
        clear(FIREFLY);
        disc(FIREFLY, 7.5f, 7.5f, 5, 5, rgb(214, 240, 90), 0);
        disc(FIREFLY, 7.5f, 7.5f, 2.6f, 2.6f, rgb(255, 255, 210), 0);
        clear(LEAF);
        disc(LEAF, 7.5f, 7.5f, 6, 3.4f, rgb(110, 160, 54), 0.08f);
        line(LEAF, 1, 8, 14, 7, 0.4f, rgb(70, 110, 36));
        clear(BUBBLE);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                float d = (float) Math.hypot(x - 7.5f, y - 7.5f);
                if (d <= 6.5f && d >= 4.6f) set(BUBBLE, x, y, rgb(190, 226, 250));
            }
        rect(BUBBLE, 5, 4, 6, 5, rgb(255, 255, 255), 0);
        clear(FOOTPRINT);
        rect(FOOTPRINT, 2, 1, 6, 8, rgb(40, 40, 50), 0);
        rect(FOOTPRINT, 9, 7, 13, 14, rgb(40, 40, 50), 0);
        fill(AURORA_G, rgb(70, 250, 170));
        fill(AURORA_V, rgb(150, 90, 240));
    }

    /** Seis pinturas originais com moldura de madeira. */
    private void paintings() {
        for (int k = 0; k < Blocks.PAINTINGS; k++) {
            int t = PAINT0 + k;
            int[] sky = {rgb(250, 190, 120), rgb(150, 210, 240), rgb(24, 28, 64), rgb(236, 228, 206), rgb(60, 120, 170), rgb(210, 236, 214)};
            rect(t, 0, 0, 15, 15, sky[k], 0.03f);
            if (k == 0) {          // por do sol no mar
                disc(t, 8, 8, 3, 3, rgb(255, 236, 130), 0.02f);
                rect(t, 1, 9, 14, 14, rgb(60, 90, 150), 0.08f);
                rect(t, 6, 10, 9, 10, rgb(255, 210, 120), 0); rect(t, 7, 12, 8, 12, rgb(255, 210, 120), 0);
            } else if (k == 1) {   // montanhas
                for (int x = 1; x < 15; x++) {
                    int h = 5 + Math.min(Math.abs(x - 5), 2 + Math.abs(x - 11));
                    for (int y = h; y < 15; y++) set(t, x, y, y < h + 2 ? rgb(244, 248, 252) : rgb(104, 116, 140));
                }
                rect(t, 1, 12, 14, 14, rgb(84, 150, 70), 0.08f);
            } else if (k == 2) {   // noite com lua
                disc(t, 11, 5, 2.2f, 2.2f, rgb(250, 244, 200), 0);
                int[] st = {3, 3, 6, 6, 4, 9, 8, 3, 13, 9};
                for (int i = 0; i < st.length; i += 2) set(t, st[i], st[i + 1], rgb(255, 255, 255));
                rect(t, 1, 12, 14, 14, rgb(16, 40, 40), 0.05f); rect(t, 4, 9, 7, 12, rgb(70, 44, 30), 0); set(t, 5, 10, rgb(255, 220, 100));
            } else if (k == 3) {   // vaso de flores
                rect(t, 6, 10, 9, 13, rgb(180, 90, 60), 0.05f);
                line(t, 7, 10, 5, 6, 0.4f, rgb(70, 130, 60)); line(t, 8, 10, 11, 6, 0.4f, rgb(70, 130, 60)); line(t, 8, 10, 8, 4, 0.4f, rgb(70, 130, 60));
                disc(t, 5, 5, 1.4f, 1.4f, rgb(230, 80, 110), 0); disc(t, 11, 5, 1.4f, 1.4f, rgb(240, 180, 50), 0); disc(t, 8, 3, 1.4f, 1.4f, rgb(110, 120, 220), 0);
            } else if (k == 4) {   // peixe
                disc(t, 7, 8, 4, 2.6f, rgb(246, 150, 50), 0.05f);
                for (int i = 0; i < 3; i++) for (int y = 8 - i; y <= 8 + i; y++) set(t, 11 + i, y, rgb(236, 120, 40));
                set(t, 5, 7, rgb(20, 20, 20)); set(t, 3, 4, rgb(220, 240, 255)); set(t, 2, 2, rgb(220, 240, 255));
            } else {               // capivara no campo
                rect(t, 1, 10, 14, 14, rgb(100, 170, 80), 0.08f);
                rect(t, 5, 7, 11, 11, rgb(150, 100, 60), 0.05f); rect(t, 2, 5, 6, 9, rgb(160, 108, 66), 0.05f);
                set(t, 4, 6, rgb(20, 16, 12)); rect(t, 6, 12, 6, 12, rgb(110, 72, 44), 0); rect(t, 10, 12, 10, 12, rgb(110, 72, 44), 0);
            }
            for (int i = 0; i < 16; i++) {
                int w = rgb(120, 78, 40);
                set(t, i, 0, w); set(t, i, 15, w); set(t, 0, i, w); set(t, 15, i, w);
            }
        }
    }

    private void generate35() {
        // coracao escuro que sai da criatura a cada golpe
        heart(HEART_DARK, rgb(130, 18, 28), 16);
        // tunica marrom dos moradores (tecido com trama) e calca mais escura
        noise(VILLAGER_ROBE, rgb(118, 82, 52), 0.08f);
        for (int y = 0; y < 16; y += 3) for (int x = 0; x < 16; x++) set(VILLAGER_ROBE, x, y, shade(get(VILLAGER_ROBE, x, y), 0.88f));
        for (int x = 0; x < 16; x += 4) for (int y = 0; y < 16; y++) set(VILLAGER_ROBE, x, y, shade(get(VILLAGER_ROBE, x, y), 0.92f));
        noise(VILLAGER_PANTS, rgb(78, 54, 36), 0.07f);
        // betula: casca branca com manchas pretas horizontais
        noise(BIRCH_SIDE, rgb(228, 226, 214), 0.05f);
        for (int k = 0; k < 9; k++) {
            int yy = rnd.nextInt(16), xx = rnd.nextInt(14), len = 2 + rnd.nextInt(4);
            for (int x = xx; x < Math.min(16, xx + len); x++) set(BIRCH_SIDE, x, yy, rgb(40, 40, 38));
        }
        // grama seca da savana: topo amarelado e lateral com terra
        noise(DRY_TOP, rgb(176, 166, 76), 0.1f);
        copy(DIRT, DRY_SIDE);
        for (int x = 0; x < 16; x++) {
            int d = 3 + rnd.nextInt(3);
            for (int y = 0; y < d; y++) set(DRY_SIDE, x, y, shade(rgb(176, 166, 76), 0.9f + rnd.nextFloat() * 0.15f));
        }
        // cogumelo gigante: talo bege e chapeu vermelho com pintas brancas
        noise(MUSH_STEM, rgb(222, 214, 190), 0.05f);
        for (int x = 0; x < 16; x += 3) for (int y = 0; y < 16; y++) set(MUSH_STEM, x, y, shade(get(MUSH_STEM, x, y), 0.9f));
        noise(MUSH_CAP, rgb(196, 40, 36), 0.06f);
        for (int k = 0; k < 6; k++) {
            int cx0 = 1 + rnd.nextInt(12), cy0 = 1 + rnd.nextInt(12);
            for (int y = cy0; y < cy0 + 3; y++) for (int x = cx0; x < cx0 + 3; x++)
                if (!((x == cx0 || x == cx0 + 2) && (y == cy0 || y == cy0 + 2))) set(MUSH_CAP, x, y, rgb(238, 232, 220));
        }
        // 3.5.4: margarida (petalas brancas, miolo amarelo)
        flower(DAISY, rgb(246, 246, 240));
        disc(DAISY, 8, 5.5f, 1.2f, 1.2f, rgb(240, 200, 40), 0.05f);
        // armadura vestida: chapa com borda escura, rebites e brilho em cima
        int[] am = {rgb(140, 88, 52), rgb(200, 204, 210), rgb(92, 220, 214), rgb(214, 124, 72), rgb(246, 206, 64)};
        for (int k = 0; k < am.length; k++) {
            int t = ARMOR_WORN + k, c = am[k];
            noise(t, c, k == 0 ? 0.1f : 0.05f);
            for (int i = 0; i < 16; i++) {
                set(t, i, 0, shade(c, 0.6f)); set(t, i, 15, shade(c, 0.6f));
                set(t, 0, i, shade(c, 0.65f)); set(t, 15, i, shade(c, 0.65f));
                set(t, i, 1, shade(c, 1.22f));
            }
            if (k != 0) { set(t, 3, 3, shade(c, 0.7f)); set(t, 12, 3, shade(c, 0.7f)); set(t, 3, 12, shade(c, 0.7f)); set(t, 12, 12, shade(c, 0.7f)); }
            else for (int i = 2; i < 14; i += 3) set(t, i, 8, shade(c, 0.75f)); // costura do couro
            line(t, 4, 6, 7, 3, 0.5f, shade(c, 1.3f));
        }
        // cogumelo (item): chapeu vermelho com pintas e talo bege
        clear(I_MUSHROOM);
        rect(I_MUSHROOM, 7, 8, 9, 14, rgb(226, 216, 190), 0.04f);
        disc(I_MUSHROOM, 8, 7, 5.5f, 3.5f, rgb(200, 44, 40), 0.06f);
        set(I_MUSHROOM, 6, 6, rgb(240, 236, 226)); set(I_MUSHROOM, 9, 5, rgb(240, 236, 226)); set(I_MUSHROOM, 11, 7, rgb(240, 236, 226));
        // girafa: pelo creme com manchas marrons
        noise(GIRAFFE_FUR, rgb(232, 196, 120), 0.05f);
        for (int k = 0; k < 7; k++) {
            int cx0 = rnd.nextInt(14), cy0 = rnd.nextInt(14), sz = 2 + rnd.nextInt(2);
            for (int y = cy0; y < Math.min(16, cy0 + sz + 1); y++) for (int x = cx0; x < Math.min(16, cx0 + sz + 1); x++)
                set(GIRAFFE_FUR, x, y, shade(rgb(150, 92, 40), 0.9f + rnd.nextFloat() * 0.15f));
        }
        noise(GIRAFFE_FACE, rgb(232, 196, 120), 0.04f);
        eye3(GIRAFFE_FACE, 2, 4, rgb(30, 20, 15), true); eye3(GIRAFFE_FACE, 11, 4, rgb(30, 20, 15), false);
        rect(GIRAFFE_FACE, 4, 10, 11, 15, rgb(200, 160, 100), 0.04f);
        set(GIRAFFE_FACE, 5, 12, rgb(80, 50, 30)); set(GIRAFFE_FACE, 10, 12, rgb(80, 50, 30));
        // elefante: pele cinza enrugada
        noise(ELEPHANT_SKIN, rgb(132, 132, 140), 0.06f);
        for (int y = 2; y < 16; y += 4) for (int x = 0; x < 16; x++) if (rnd.nextFloat() < 0.6f) set(ELEPHANT_SKIN, x, y, shade(get(ELEPHANT_SKIN, x, y), 0.82f));
        copy(ELEPHANT_SKIN, ELEPHANT_FACE);
        eye3(ELEPHANT_FACE, 2, 5, rgb(30, 25, 25), true); eye3(ELEPHANT_FACE, 11, 5, rgb(30, 25, 25), false);
        rect(ELEPHANT_FACE, 6, 9, 9, 15, rgb(118, 118, 126), 0.04f);
        // cogumelinho: rosto no talo, olhos grandes e sorriso
        noise(SHROOM_FACE, rgb(232, 222, 196), 0.04f);
        rect(SHROOM_FACE, 3, 5, 5, 8, rgb(30, 25, 25), 0); rect(SHROOM_FACE, 10, 5, 12, 8, rgb(30, 25, 25), 0);
        set(SHROOM_FACE, 3, 5, rgb(255, 255, 255)); set(SHROOM_FACE, 10, 5, rgb(255, 255, 255));
        for (int x = 6; x <= 9; x++) set(SHROOM_FACE, x, 11, rgb(120, 70, 60));
        set(SHROOM_FACE, 5, 10, rgb(120, 70, 60)); set(SHROOM_FACE, 10, 10, rgb(120, 70, 60));
        rect(SHROOM_FACE, 2, 9, 3, 10, rgb(240, 160, 150), 0); rect(SHROOM_FACE, 12, 9, 13, 10, rgb(240, 160, 150), 0);
        // cama 3.5.2: metade do pe so cobertor vermelho; cabeceira com travesseiro branco
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                int c = rgb(200, 45, 55);
                if (x == 0 || x == 15) c = rgb(160, 32, 42); // dobra do cobertor nas bordas
                set(BED_TOP, x, y, shade(c, 0.93f + rnd.nextFloat() * 0.08f));
                int h = rgb(200, 45, 55);
                if (x >= 2 && x <= 13 && y >= 2 && y <= 13) h = rgb(242, 242, 246);          // travesseiro
                if ((x == 2 || x == 13 || y == 2 || y == 13) && x >= 2 && x <= 13 && y >= 2 && y <= 13) h = rgb(205, 205, 215);
                set(BED_HEAD, x, y, shade(h, 0.94f + rnd.nextFloat() * 0.07f));
            }
        // Estourao 3.5.1: criatura de musgo verde, coberta de folhinhas sobrepostas (escamas)
        int moss = rgb(74, 150, 58);
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++) {
                int cx = ((x + (y / 4 % 2) * 2) % 4), cy = y % 4;
                float f = 0.86f + rnd.nextFloat() * 0.16f;
                if (cy == 3) f *= 0.72f;            // sombra embaixo de cada folhinha
                else if (cy == 0 && cx == 1) f *= 1.18f; // brilho na ponta
                if (cx == 0 && cy < 3) f *= 0.86f;  // nervura
                set(BOOMER_BODY, x, y, shade(moss, f));
            }
        copy(BOOMER_BODY, BOOMER_FACE);
        // rosto proprio: dois olhos redondos ambar com pupila e boquinha em "o"
        int eyeD = rgb(22, 36, 18), amber = rgb(255, 196, 40), pupil = rgb(30, 20, 8);
        for (int k = 0; k < 2; k++) {
            int ex = k == 0 ? 2 : 9;
            for (int y = 3; y <= 7; y++)
                for (int x = ex; x <= ex + 4; x++) {
                    int dx = x - ex - 2, dy = y - 5;
                    if (dx * dx + dy * dy <= 5) set(BOOMER_FACE, x, y, eyeD);
                    if (dx * dx + dy * dy <= 2) set(BOOMER_FACE, x, y, amber);
                }
            set(BOOMER_FACE, ex + 2, 5, pupil);
            set(BOOMER_FACE, ex + 2, 6, pupil);
            set(BOOMER_FACE, ex + 1, 4, rgb(255, 245, 200));
        }
        for (int y = 10; y <= 12; y++) for (int x = 7; x <= 8; x++) set(BOOMER_FACE, x, y, eyeD);
        set(BOOMER_FACE, 6, 11, eyeD);
        set(BOOMER_FACE, 9, 11, eyeD);
        // pernas: mesmo musgo, mais escuro, com raizinhas na ponta
        for (int y = 0; y < 16; y++)
            for (int x = 0; x < 16; x++)
                set(BOOMER_LEG, x, y, shade(get(BOOMER_BODY, x, y), y > 12 ? 0.55f : 0.8f));
        // rocha de brasa: vermelho escuro com veios mais claros
        noise(EMBERSTONE, rgb(120, 38, 30), 0.14f);
        for (int k = 0; k < 7; k++) {
            int x = (k * 5 + 3) % LT, y = (k * 7 + 2) % LT;
            for (int j = 0; j < 4; j++) set(EMBERSTONE, (x + j) % LT, (y + (j & 1)) % LT, rgb(170, 64, 40));
        }
        specks(EMBERSTONE, rgb(80, 22, 20), 10, 1);
        // cinza: cinza-acastanhada com pontinhos de brasa
        noise(ASH, rgb(92, 84, 80), 0.12f);
        specks(ASH, rgb(60, 54, 52), 12, 1);
        specks(ASH, rgb(230, 110, 40), 3, 1);
        // basalto: colunas escuras
        noise(BASALT_SIDE, rgb(58, 56, 62), 0.08f);
        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x += 5) set(BASALT_SIDE, x, y, rgb(38, 36, 42));
        noise(BASALT_TOP, rgb(64, 62, 68), 0.07f);
        for (int k = 0; k < LT; k++) { set(BASALT_TOP, k, 5, rgb(40, 38, 44)); set(BASALT_TOP, 10, k, rgb(40, 38, 44)); }
        // minerio de brasa: cristais laranja na rocha
        copy(EMBERSTONE, EMBER_ORE);
        specks(EMBER_ORE, rgb(255, 170, 40), 6, 2);
        specks(EMBER_ORE, rgb(255, 235, 140), 4, 1);
        // cristal luminoso: amarelo claro facetado
        noise(GLOW_CRYSTAL, rgb(250, 210, 110), 0.1f);
        for (int k = 0; k < LT; k++) { set(GLOW_CRYSTAL, k, k, rgb(255, 245, 200)); set(GLOW_CRYSTAL, LT - 1 - k, k, rgb(220, 160, 60)); }
        // pedra runica: pedra escura com runas douradas
        noise(RUNESTONE, rgb(44, 38, 58), 0.08f);
        int gold = rgb(230, 180, 60);
        for (int y = 3; y <= 12; y++) { set(RUNESTONE, 4, y, gold); set(RUNESTONE, 11, y, gold); }
        for (int x = 4; x <= 11; x++) { set(RUNESTONE, x, 3, gold); set(RUNESTONE, x, 12, gold); }
        set(RUNESTONE, 7, 6, gold); set(RUNESTONE, 8, 7, gold); set(RUNESTONE, 7, 8, gold); set(RUNESTONE, 8, 9, gold);
        // veu do portal: redemoinho laranja e roxo
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                double dx = x - 7.5, dy = y - 7.5, a = Math.atan2(dy, dx), r = Math.sqrt(dx * dx + dy * dy);
                double s = Math.sin(a * 3 + r * 0.9);
                set(PORTAL, x, y, s > 0.3 ? rgb(255, 150, 60) : s > -0.3 ? rgb(190, 70, 150) : rgb(110, 40, 140));
            }
        // icones: cristal de brasa e acendedor
        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) { set(I_EMBER, x, y, 0); set(I_IGNITER, x, y, 0); }
        for (int y = 2; y <= 13; y++) {
            int half = y < 8 ? (y - 2) / 2 + 1 : (13 - y) / 2 + 1;
            for (int x = 8 - half; x <= 7 + half; x++) set(I_EMBER, x, y, x < 8 ? rgb(255, 190, 70) : rgb(230, 110, 30));
        }
        set(I_EMBER, 7, 5, rgb(255, 250, 210));
        for (int x = 3; x <= 9; x++) for (int y = 8; y <= 12; y++) set(I_IGNITER, x, y, rgb(150, 150, 155));
        for (int x = 9; x <= 12; x++) for (int y = 9; y <= 11; y++) set(I_IGNITER, x, y, rgb(60, 60, 64));
        for (int y = 2; y <= 7; y++) set(I_IGNITER, 6 + (y & 1), y, y < 5 ? rgb(255, 220, 90) : rgb(255, 120, 30));
        // diabrete de brasa: pele vermelha, olhos amarelos e chifres
        int dark = rgb(20, 10, 10);
        noise(IMP_SKIN, rgb(170, 40, 30), 0.12f);
        specks(IMP_SKIN, rgb(255, 140, 40), 5, 1);
        copy(IMP_SKIN, IMP_FACE);
        rect(IMP_FACE, 3, 5, 6, 7, rgb(255, 220, 60), 0);
        rect(IMP_FACE, 10, 5, 13, 7, rgb(255, 220, 60), 0);
        set(IMP_FACE, 5, 6, dark); set(IMP_FACE, 11, 6, dark);
        for (int x = 5; x <= 10; x++) set(IMP_FACE, x, 11, dark);
        set(IMP_FACE, 6, 12, rgb(240, 240, 230)); set(IMP_FACE, 9, 12, rgb(240, 240, 230));
        // golem de cinza: pedra cinza com rachaduras que brilham
        noise(GOLEM_SKIN, rgb(96, 92, 92), 0.1f);
        for (int k = 0; k < LT; k++) set(GOLEM_SKIN, (k * 3 + 2) % LT, k, rgb(255, 120, 40));
        copy(GOLEM_SKIN, GOLEM_FACE);
        rect(GOLEM_FACE, 3, 5, 6, 7, rgb(255, 150, 40), 0);
        rect(GOLEM_FACE, 10, 5, 13, 7, rgb(255, 150, 40), 0);
        rect(GOLEM_FACE, 4, 10, 11, 11, rgb(50, 46, 46), 0);
    }

    private void generate32() {
        noise(VILLAGER_HEAD, rgb(205, 160, 125), 0.05f);
        for (int x = 0; x < LT; x++) for (int y = 0; y <= 4; y++) set(VILLAGER_HEAD, x, y, rgb(70, 45, 25));
        noise(VILLAGER_NOSE, rgb(185, 138, 105), 0.04f);
        // fio: trilha de cobre em cruz (desligado escuro, ligado brilhante)
        for (int t = 0; t < 2; t++) {
            int tile = t == 0 ? WIRE_OFF : WIRE_ON, c = t == 0 ? rgb(120, 55, 30) : rgb(255, 120, 50);
            for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) set(tile, x, y, 0);
            for (int k = 0; k < LT; k++)
                for (int w = 6; w <= 9; w++) {
                    set(tile, k, w, shade(c, w == 6 || w == 9 ? 0.75f : 1f));
                    set(tile, w, k, shade(c, w == 6 || w == 9 ? 0.75f : 1f));
                }
            if (t == 1) for (int k = 7; k <= 8; k++) for (int j = 7; j <= 8; j++) set(tile, k, j, rgb(255, 220, 160));
        }
        // pistao: lados de pedra com faixa de madeira, frente de tabua, fundo de pedra
        noise(PISTON_SIDE, rgb(125, 125, 125), 0.08f);
        for (int x = 0; x < LT; x++) for (int y = 0; y < 4; y++) set(PISTON_SIDE, x, y, shade(rgb(176, 136, 82), y == 3 ? 0.7f : 1f));
        noise(PISTON_FRONT, rgb(176, 136, 82), 0.06f);
        for (int k = 0; k < LT; k++) { set(PISTON_FRONT, k, 0, rgb(90, 90, 90)); set(PISTON_FRONT, k, LT - 1, rgb(90, 90, 90));
            set(PISTON_FRONT, 0, k, rgb(90, 90, 90)); set(PISTON_FRONT, LT - 1, k, rgb(90, 90, 90)); }
        noise(PISTON_BACK, rgb(110, 110, 110), 0.08f);
        for (int x = 5; x <= 10; x++) for (int y = 5; y <= 10; y++) set(PISTON_BACK, x, y, rgb(70, 70, 70));
        noise(PISTON_INNER, rgb(95, 95, 95), 0.08f);
        for (int x = 6; x <= 9; x++) for (int y = 6; y <= 9; y++) set(PISTON_INNER, x, y, rgb(176, 136, 82));
        // porta de ferro
        for (int t = 0; t < 2; t++) {
            int tile = t == 0 ? IRON_DOOR_T : IRON_DOOR_B;
            noise(tile, rgb(200, 200, 205), 0.05f);
            for (int k = 0; k < LT; k++) { set(tile, 0, k, rgb(150, 150, 158)); set(tile, LT - 1, k, rgb(150, 150, 158)); }
            for (int x = 3; x <= 12; x += 3) for (int y = 2; y < LT - 2; y++) set(tile, x, y, rgb(170, 170, 178));
            if (t == 0) for (int x = 4; x <= 11; x++) for (int y = 3; y <= 7; y++) set(tile, x, y, rgb(60, 70, 90));
            else set(IRON_DOOR_B, 12, 3, rgb(90, 90, 90));
        }
        // coletor: funil de ferro
        noise(COLLECTOR_SIDE, rgb(95, 95, 100), 0.06f);
        for (int x = 0; x < LT; x++) for (int y = 0; y < 5; y++) set(COLLECTOR_SIDE, x, y, rgb(70, 70, 75));
        noise(COLLECTOR_TOP, rgb(80, 80, 85), 0.06f);
        for (int x = 3; x <= 12; x++) for (int y = 3; y <= 12; y++) set(COLLECTOR_TOP, x, y, rgb(30, 30, 34));
        // icones
        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) { set(I_LEVER, x, y, 0); set(I_WIRE, x, y, 0); }
        for (int x = 3; x <= 12; x++) for (int y = 12; y <= 14; y++) set(I_LEVER, x, y, rgb(130, 130, 130));
        for (int k = 0; k < 9; k++) { set(I_LEVER, 5 + k / 2 + 1, 11 - k, rgb(150, 110, 60)); set(I_LEVER, 6 + k / 2 + 1, 11 - k, rgb(120, 85, 45)); }
        for (int k = 2; k < 14; k++) { set(I_WIRE, k, 8 + (int) Math.round(Math.sin(k * 0.7) * 3), rgb(255, 120, 50));
            set(I_WIRE, k, 9 + (int) Math.round(Math.sin(k * 0.7) * 3), rgb(160, 70, 30)); }
        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++)
            set(I_IRON_DOOR, x, y, x >= 4 && x <= 11 ? (y < 8 ? get(IRON_DOOR_T, x, y * 2) : get(IRON_DOOR_B, x, (y - 8) * 2)) : 0);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float h = (float) Math.abs(Math.sin(x * 1.7 + 0.5)) * 7 + 4 + ((x * 7 + 3) % 5);
                int yy = LT - 1 - y;
                if (yy > h) { set(FIRE, x, y, 0); continue; }
                float k = yy / h;
                set(FIRE, x, y, k < 0.35f ? rgb(255, 230, 120) : k < 0.7f ? rgb(255, 150, 30) : rgb(220, 60, 20));
            }
        int black = rgb(22, 20, 20);
        // lobo: cinza claro com dorso mais escuro, focinho claro e olhos ambar
        noise(WOLF_FUR, rgb(170, 168, 165), 0.09f);
        for (int x = 0; x < LT; x++) for (int y = 0; y < 4; y++) set(WOLF_FUR, x, y, shade(get(WOLF_FUR, x, y), 0.82f));
        copy(WOLF_FUR, WOLF_FACE);
        rect(WOLF_FACE, 4, 8, 11, 14, rgb(225, 222, 215), 0.03f);
        slitEye(WOLF_FACE, 2, 5, rgb(230, 170, 50), black);
        slitEye(WOLF_FACE, 11, 5, rgb(230, 170, 50), black);
        brow(WOLF_FACE, 2, 5, 4, 0.75f); brow(WOLF_FACE, 10, 13, 4, 0.75f);
        rect(WOLF_FACE, 6, 8, 9, 9, black, 0); set(WOLF_FACE, 6, 8, rgb(110, 110, 115));
        for (int x = 5; x <= 10; x++) if (x != 7 && x != 8) set(WOLF_FACE, x, 11, rgb(70, 60, 55));
        set(WOLF_FACE, 7, 10, rgb(70, 60, 55)); set(WOLF_FACE, 8, 10, rgb(70, 60, 55));
        // urso polar: branco creme, focinho mais claro com nariz preto, olhos pequenos
        noise(POLAR_FUR, rgb(238, 236, 228), 0.05f);
        copy(POLAR_FUR, POLAR_FACE);
        rect(POLAR_FACE, 4, 8, 11, 14, rgb(250, 248, 240), 0.02f);
        eye3(POLAR_FACE, 2, 5, black, true); eye3(POLAR_FACE, 11, 5, black, false);
        rect(POLAR_FACE, 6, 8, 9, 10, black, 0); set(POLAR_FACE, 6, 8, rgb(100, 100, 105));
        for (int x = 6; x <= 9; x++) set(POLAR_FACE, x, 13, rgb(70, 65, 60));
        set(POLAR_FACE, 7, 12, rgb(70, 65, 60)); set(POLAR_FACE, 8, 12, rgb(70, 65, 60));
        // panda: branco e preto, manchas pretas em volta dos olhos
        noise(PANDA_W, rgb(242, 242, 238), 0.04f);
        noise(PANDA_B, rgb(35, 34, 36), 0.08f);
        copy(PANDA_W, PANDA_FACE);
        rect(PANDA_FACE, 1, 4, 5, 8, rgb(35, 34, 36), 0.05f);
        rect(PANDA_FACE, 10, 4, 14, 8, rgb(35, 34, 36), 0.05f);
        eye3(PANDA_FACE, 2, 5, rgb(60, 40, 30), true); eye3(PANDA_FACE, 11, 5, rgb(60, 40, 30), false);
        rect(PANDA_FACE, 6, 10, 9, 11, black, 0);
        for (int x = 6; x <= 9; x++) set(PANDA_FACE, x, 13, rgb(70, 65, 60));
        // papagaio: penas lisas de 3 cores, rosto branco com olho e bico curvo
        noise(PARROT_R, rgb(220, 40, 35), 0.07f);
        noise(PARROT_B, rgb(40, 90, 220), 0.07f);
        noise(PARROT_G, rgb(60, 180, 60), 0.07f);
        for (int y = 10; y < LT; y++) for (int x = 0; x < LT; x++) {
            set(PARROT_R, x, y, shade(rgb(250, 210, 40), 0.95f + rnd.nextFloat() * 0.1f));
            set(PARROT_G, x, y, shade(rgb(40, 110, 220), 0.95f + rnd.nextFloat() * 0.1f));
        }
        noise(PARROT_FACE, rgb(245, 245, 240), 0.03f);
        eye3(PARROT_FACE, 2, 5, black, true); eye3(PARROT_FACE, 11, 5, black, false);
        noise(BEAK, rgb(60, 55, 55), 0.08f);
        // golfinho: cinza azulado com barriga clara, olhos e sorriso
        noise(DOLPHIN_SKIN, rgb(110, 125, 145), 0.05f);
        for (int y = 11; y < LT; y++) for (int x = 0; x < LT; x++) set(DOLPHIN_SKIN, x, y, shade(rgb(205, 212, 220), 0.97f + rnd.nextFloat() * 0.06f));
        copy(DOLPHIN_SKIN, DOLPHIN_FACE);
        eye3(DOLPHIN_FACE, 2, 5, black, true); eye3(DOLPHIN_FACE, 11, 5, black, false);
        for (int x = 4; x <= 11; x++) set(DOLPHIN_FACE, x, 10 + (x == 4 || x == 11 ? -1 : 0), rgb(70, 80, 95));
        // sapo: verde com pintas, olhos grandes no alto e boca larga
        noise(FROG_SKIN, rgb(110, 160, 60), 0.08f);
        for (int k = 0; k < 7; k++) set(FROG_SKIN, rnd.nextInt(LT), rnd.nextInt(LT), rgb(70, 110, 35));
        copy(FROG_SKIN, FROG_FACE);
        rect(FROG_FACE, 1, 1, 5, 5, rgb(240, 235, 200), 0.02f); rect(FROG_FACE, 10, 1, 14, 5, rgb(240, 235, 200), 0.02f);
        rect(FROG_FACE, 2, 2, 4, 4, black, 0); rect(FROG_FACE, 11, 2, 13, 4, black, 0);
        set(FROG_FACE, 2, 2, rgb(255, 255, 255)); set(FROG_FACE, 11, 2, rgb(255, 255, 255));
        for (int x = 2; x <= 13; x++) set(FROG_FACE, x, 11, rgb(60, 80, 30));
        rect(FROG_FACE, 3, 12, 12, 14, rgb(220, 210, 150), 0.03f);
        // tatu: casco rosado em faixas, rosto pequeno
        noise(ARMA_SHELL, rgb(185, 125, 120), 0.05f);
        for (int y = 1; y < LT; y += 3) for (int x = 0; x < LT; x++) set(ARMA_SHELL, x, y, rgb(130, 80, 78));
        noise(ARMA_FACE, rgb(215, 160, 150), 0.04f);
        eye3(ARMA_FACE, 2, 5, black, true); eye3(ARMA_FACE, 11, 5, black, false);
        rect(ARMA_FACE, 6, 10, 9, 11, rgb(120, 70, 70), 0);
        // camelo: areia, rosto com olhos de cilios longos e beicos
        noise(CAMEL_FUR, rgb(200, 160, 100), 0.06f);
        copy(CAMEL_FUR, CAMEL_FACE);
        eye3(CAMEL_FACE, 2, 4, black, true); eye3(CAMEL_FACE, 11, 4, black, false);
        brow(CAMEL_FACE, 1, 5, 3, 0.6f); brow(CAMEL_FACE, 10, 14, 3, 0.6f);
        rect(CAMEL_FACE, 3, 10, 12, 15, rgb(170, 130, 80), 0.04f);
        rect(CAMEL_FACE, 4, 11, 5, 12, rgb(70, 45, 30), 0); rect(CAMEL_FACE, 10, 11, 11, 12, rgb(70, 45, 30), 0);
        for (int x = 5; x <= 10; x++) set(CAMEL_FACE, x, 14, rgb(110, 75, 50));
        // burro: cinza amarronzado, focinho claro
        noise(DONKEY_FUR, rgb(130, 115, 100), 0.07f);
        copy(DONKEY_FUR, DONKEY_FACE);
        eye3(DONKEY_FACE, 1, 3, rgb(40, 25, 15), true); eye3(DONKEY_FACE, 12, 3, rgb(40, 25, 15), false);
        rect(DONKEY_FACE, 3, 9, 12, 15, rgb(205, 195, 180), 0.04f);
        rect(DONKEY_FACE, 4, 11, 5, 12, black, 0); rect(DONKEY_FACE, 10, 11, 11, 12, black, 0);
        for (int x = 6; x <= 9; x++) set(DONKEY_FACE, x, 14, rgb(90, 75, 65));
        // morcego: marrom escuro, olhos pequenos e presas
        noise(BAT_FUR, rgb(70, 55, 45), 0.08f);
        copy(BAT_FUR, BAT_FACE);
        set(BAT_FACE, 4, 6, rgb(10, 10, 10)); set(BAT_FACE, 5, 6, rgb(10, 10, 10));
        set(BAT_FACE, 10, 6, rgb(10, 10, 10)); set(BAT_FACE, 11, 6, rgb(10, 10, 10));
        set(BAT_FACE, 6, 11, rgb(240, 240, 235)); set(BAT_FACE, 9, 11, rgb(240, 240, 235));
        // aranha da caverna: azul-petroleo escura com olhos vermelhos
        noise(CSPIDER_BODY, rgb(35, 60, 70), 0.1f);
        copy(CSPIDER_BODY, CSPIDER_FACE);
        for (int k = 0; k < 4; k++) {
            set(CSPIDER_FACE, 3 + k * 3, 5, rgb(230, 40, 30));
            set(CSPIDER_FACE, 4 + k * 3 - (k > 1 ? 1 : 0), 7, rgb(200, 30, 25));
        }
        // armaduras dos monstros
        noise(ARMOR_COPPER, rgb(200, 120, 75), 0.07f);
        for (int x = 0; x < LT; x++) { set(ARMOR_COPPER, x, 0, rgb(240, 170, 120)); set(ARMOR_COPPER, x, 15, rgb(140, 75, 45)); }
        noise(ARMOR_IRON, rgb(190, 192, 200), 0.05f);
        for (int x = 0; x < LT; x++) { set(ARMOR_IRON, x, 0, rgb(240, 240, 248)); set(ARMOR_IRON, x, 15, rgb(110, 110, 120)); }
        // sino: dourado com faixa e brilho
        noise(BELL, rgb(230, 185, 55), 0.05f);
        for (int x = 0; x < LT; x++) { set(BELL, x, 12, rgb(180, 130, 30)); set(BELL, x, 13, rgb(180, 130, 30)); }
        for (int y = 2; y < 10; y++) set(BELL, 4, y, rgb(255, 235, 150));
        clear(I_BELL);
        for (int y = 3; y <= 12; y++) {
            int hw = 2 + (y - 3) / 2;
            for (int x = 8 - hw; x <= 7 + hw; x++) set(I_BELL, x, y, shade(rgb(230, 185, 55), 0.9f + rnd.nextFloat() * 0.15f));
        }
        for (int x = 2; x <= 13; x++) set(I_BELL, x, 13, rgb(180, 130, 30));
        rect(I_BELL, 6, 1, 9, 2, rgb(90, 70, 50), 0);
        set(I_BELL, 7, 14, rgb(120, 90, 30)); set(I_BELL, 8, 14, rgb(120, 90, 30));
        for (int y = 5; y <= 10; y++) set(I_BELL, 6, y, rgb(255, 235, 150));
        outline(I_BELL, rgb(110, 80, 20));
    }

    private void generate28() {
        faces29();
        generate29();
        for (int k = 0; k < 4; k++) toGold(I_TOOLS + k * 4 + 2, I_GOLD_TOOLS + k);
        for (int k = 0; k < 4; k++) toGold(I_ARMOR + 4 + k, I_GOLD_ARMOR + k);
        // pepita
        clear(I_GOLD_NUGGET);
        disc(I_GOLD_NUGGET, 7.5f, 9f, 3.2f, 2.6f, rgb(245, 205, 60), 0.1f);
        disc(I_GOLD_NUGGET, 10f, 10.5f, 2f, 1.8f, rgb(230, 185, 45), 0.1f);
        set(I_GOLD_NUGGET, 6, 8, rgb(255, 245, 170)); set(I_GOLD_NUGGET, 7, 7, rgb(255, 240, 150));
        outline(I_GOLD_NUGGET, rgb(120, 80, 10));
        // relogio: aro de ouro, mostrador meio dia (claro) e meio noite (escuro)
        clear(I_CLOCK);
        disc(I_CLOCK, 8f, 8f, 6.5f, 6.5f, rgb(235, 190, 50), 0.08f);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                double dx = x + 0.5 - 8, dy = y + 0.5 - 8;
                if (dx * dx + dy * dy < 4.6 * 4.6) set(I_CLOCK, x, y, y < 8 ? rgb(120, 190, 240) : rgb(30, 40, 90));
            }
        set(I_CLOCK, 9, 5, rgb(255, 220, 60)); set(I_CLOCK, 10, 5, rgb(255, 220, 60)); set(I_CLOCK, 9, 4, rgb(255, 220, 60));
        set(I_CLOCK, 6, 10, rgb(230, 230, 240)); set(I_CLOCK, 9, 11, rgb(200, 200, 220));
        line(I_CLOCK, 8, 8, 8, 4.5f, 0.5f, rgb(60, 40, 10));
        outline(I_CLOCK, rgb(110, 75, 10));
    }

    private void generate27() {
        rawOre(I_RAW_IRON, rgb(214, 180, 150));
        rawOre(I_RAW_GOLD, rgb(240, 200, 60));
        rawOre(I_RAW_COPPER, rgb(214, 120, 72));
        int copper = rgb(214, 120, 72);
        // minerio e bloco de cobre
        copy(STONE, COPPER_ORE);
        specks(COPPER_ORE, copper, 6, 5);
        specks(COPPER_ORE, rgb(90, 170, 140), 3, 2);
        metalBlock(COPPER_BLOCK, copper);
        bar(I_COPPER_BAR, copper, rgb(250, 170, 120), rgb(110, 55, 30));
        for (int k = 0; k < 4; k++) toCopper(I_TOOLS + k * 4 + 1, I_COPPER_TOOLS + k);
        for (int k = 0; k < 4; k++) toCopper(I_ARMOR + 4 + k, I_COPPER_ARMOR + k);
        // arenito
        noise(SANDSTONE, rgb(226, 206, 140), 0.05f);
        for (int x = 0; x < LT; x++) { set(SANDSTONE, x, 3, rgb(200, 178, 112)); set(SANDSTONE, x, 12, rgb(205, 182, 118)); }
        for (int x = 0; x < LT; x++) set(SANDSTONE, x, 13, rgb(240, 222, 160));
        noise(SANDSTONE_TOP, rgb(232, 214, 150), 0.04f);
        // colmeia
        noise(HIVE_SIDE, rgb(220, 170, 70), 0.06f);
        for (int y = 2; y < LT; y += 4) for (int x = 0; x < LT; x++) set(HIVE_SIDE, x, y, rgb(170, 120, 40));
        copy(HIVE_SIDE, HIVE_FRONT);
        rect(HIVE_FRONT, 5, 7, 10, 10, rgb(60, 40, 20), 0.05f);
        rect(HIVE_FRONT, 6, 8, 9, 9, rgb(240, 190, 40), 0.05f);
        noise(HIVE_TOP, rgb(230, 185, 80), 0.05f);
        for (int y = 1; y < LT; y += 3) for (int x = (y % 2) * 2; x < LT; x += 4) set(HIVE_TOP, x, y, rgb(180, 130, 45));
        // sombra redonda no chao (canal alfa)
        clear(BLOB);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float dx = (x + 0.5f - 8) / 8f, dy = (y + 0.5f - 8) / 8f, d = dx * dx + dy * dy;
                if (d < 1f) set(BLOB, x, y, rgb(8, 8, 10));
            }
        // itens
        clear(I_SADDLE);
        for (int y = 5; y <= 10; y++) for (int x = 2 + (y < 7 ? 2 : 0); x <= 13 - (y < 7 ? 2 : 0); x++) set(I_SADDLE, x, y, shade(rgb(140, 80, 40), 0.9f + rnd.nextFloat() * 0.15f));
        line(I_SADDLE, 4, 10, 4, 14, 0.4f, rgb(90, 50, 25)); line(I_SADDLE, 11, 10, 11, 14, 0.4f, rgb(90, 50, 25));
        set(I_SADDLE, 4, 14, rgb(200, 200, 210)); set(I_SADDLE, 11, 14, rgb(200, 200, 210));
        outline(I_SADDLE, rgb(60, 32, 15));
        clear(I_STRING);
        for (float a = 0; a < 6.28f * 2.2f; a += 0.05f) {
            float r = 1.5f + a * 0.35f;
            set(I_STRING, Math.round(8 + (float) Math.cos(a) * r), Math.round(8 + (float) Math.sin(a) * r), rgb(235, 235, 240));
        }
        clear(I_INK);
        disc(I_INK, 8, 9, 4.5f, 5f, rgb(30, 30, 45), 0.1f);
        disc(I_INK, 6.5f, 7.5f, 1.2f, 1.2f, rgb(90, 90, 120), 0);
        outline(I_INK, rgb(10, 10, 15));
        clear(I_HONEY);
        rect(I_HONEY, 5, 4, 10, 13, rgb(240, 170, 40), 0.06f);
        rect(I_HONEY, 6, 2, 9, 3, rgb(220, 225, 230), 0.03f);
        set(I_HONEY, 6, 6, rgb(255, 230, 150)); set(I_HONEY, 6, 7, rgb(255, 230, 150));
        outline(I_HONEY, rgb(110, 70, 20));
        copy(I_BUCKET_WATER, I_BUCKET_MILK);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                int c = get(I_BUCKET_MILK, x, y);
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                if ((c >>> 24) != 0 && b > r + 30) set(I_BUCKET_MILK, x, y, rgb(245, 245, 240));
            }

        // ---- animais
        int black = rgb(30, 30, 30);
        // vaca: malhada preto e branco
        noise(COW_HIDE, rgb(240, 238, 232), 0.04f);
        for (int i = 0; i < 4; i++) disc(COW_HIDE, rnd.nextInt(16), rnd.nextInt(16), 2.5f + rnd.nextInt(3), 2f + rnd.nextInt(2), rgb(40, 35, 35), 0.05f);
        noise(COW_FACE, rgb(45, 38, 36), 0.05f);
        rect(COW_FACE, 6, 0, 9, 7, rgb(240, 238, 232), 0.03f);
        eyes(COW_FACE, 5, 2, 12, black);
        rect(COW_FACE, 4, 10, 11, 15, rgb(200, 165, 150), 0.04f);
        set(COW_FACE, 5, 12, rgb(80, 50, 45)); set(COW_FACE, 10, 12, rgb(80, 50, 45));
        // porco
        noise(PIG_SKIN, rgb(240, 165, 170), 0.04f);
        copy(PIG_SKIN, PIG_FACE);
        eyes(PIG_FACE, 5, 2, 12, black);
        rect(PIG_FACE, 5, 9, 10, 13, rgb(225, 130, 140), 0.03f);
        set(PIG_FACE, 6, 11, rgb(120, 55, 60)); set(PIG_FACE, 9, 11, rgb(120, 55, 60));
        noise(PINK, rgb(225, 130, 140), 0.03f);
        // cavalo: 3 pelagens
        int[] hc = {rgb(140, 90, 50), rgb(70, 50, 35), rgb(225, 220, 210)};
        for (int k = 0; k < 3; k++) {
            noise(HORSE_HIDE + k, hc[k], 0.06f);
            if (k == 2) specks(HORSE_HIDE + k, rgb(120, 110, 100), 8, 2);
        }
        noise(HORSE_FACE, rgb(140, 90, 50), 0.06f);
        rect(HORSE_FACE, 6, 0, 9, 4, rgb(240, 235, 225), 0.03f);
        eyes(HORSE_FACE, 4, 1, 13, black);
        rect(HORSE_FACE, 4, 11, 11, 15, rgb(90, 60, 40), 0.04f);
        set(HORSE_FACE, 5, 13, black); set(HORSE_FACE, 10, 13, black);
        noise(HORSE_MANE, rgb(50, 35, 25), 0.1f);
        // gato malhado
        noise(CAT_FUR, rgb(225, 160, 80), 0.05f);
        for (int y = 1; y < LT; y += 4) for (int x = 0; x < LT; x++) set(CAT_FUR, x, y, rgb(185, 115, 50));
        copy(CAT_FUR, CAT_FACE);
        eyes(CAT_FACE, 6, 3, 11, rgb(90, 200, 70));
        rect(CAT_FACE, 6, 10, 9, 13, rgb(245, 230, 210), 0.03f);
        set(CAT_FACE, 7, 10, rgb(230, 120, 130)); set(CAT_FACE, 8, 10, rgb(230, 120, 130));
        // raposa
        noise(FOX_FUR, rgb(225, 120, 45), 0.05f);
        copy(FOX_FUR, FOX_FACE);
        rect(FOX_FACE, 0, 9, 15, 15, rgb(245, 240, 230), 0.03f);
        rect(FOX_FACE, 2, 6, 4, 7, black, 0); rect(FOX_FACE, 11, 6, 13, 7, black, 0);
        set(FOX_FACE, 3, 6, rgb(250, 250, 250)); set(FOX_FACE, 12, 6, rgb(250, 250, 250));
        rect(FOX_FACE, 7, 11, 8, 12, black, 0);
        // coelho
        noise(RABBIT_FUR, rgb(150, 115, 85), 0.05f);
        copy(RABBIT_FUR, RABBIT_FACE);
        eyes(RABBIT_FACE, 6, 2, 12, black);
        rect(RABBIT_FACE, 5, 10, 10, 14, rgb(235, 225, 210), 0.03f);
        set(RABBIT_FACE, 7, 10, rgb(230, 130, 150)); set(RABBIT_FACE, 8, 10, rgb(230, 130, 150));
        // cabra
        noise(GOAT_FUR, rgb(232, 228, 218), 0.05f);
        copy(GOAT_FUR, GOAT_FACE);
        eyes(GOAT_FACE, 5, 2, 12, rgb(200, 160, 40));
        rect(GOAT_FACE, 6, 13, 9, 15, rgb(200, 195, 185), 0.04f);
        noise(HORN, rgb(200, 190, 170), 0.06f);
        // lhama
        noise(LLAMA_FUR, rgb(230, 215, 180), 0.06f);
        copy(LLAMA_FUR, LLAMA_FACE);
        eyes(LLAMA_FACE, 4, 2, 12, black);
        rect(LLAMA_FACE, 5, 10, 10, 15, rgb(210, 195, 160), 0.04f);
        set(LLAMA_FACE, 6, 11, black); set(LLAMA_FACE, 9, 11, black);
        // tartaruga
        noise(TURTLE_SHELL, rgb(70, 130, 60), 0.06f);
        for (int i = 0; i < 16; i += 5) { line(TURTLE_SHELL, i, 0, i, 15, 0.3f, rgb(45, 85, 35)); line(TURTLE_SHELL, 0, i, 15, i, 0.3f, rgb(45, 85, 35)); }
        noise(TURTLE_SKIN, rgb(130, 175, 100), 0.05f);
        copy(TURTLE_SKIN, TURTLE_FACE);
        rect(TURTLE_FACE, 2, 6, 3, 7, black, 0); rect(TURTLE_FACE, 12, 6, 13, 7, black, 0);
        // abelha
        noise(BEE_BODY, rgb(245, 200, 40), 0.04f);
        for (int y = 0; y < LT; y++) if ((y / 3) % 2 == 1) for (int x = 0; x < LT; x++) set(BEE_BODY, x, y, rgb(45, 35, 25));
        noise(BEE_FACE, rgb(245, 200, 40), 0.04f);
        rect(BEE_FACE, 2, 5, 5, 9, black, 0); rect(BEE_FACE, 10, 5, 13, 9, black, 0);
        set(BEE_FACE, 3, 6, rgb(130, 200, 255)); set(BEE_FACE, 11, 6, rgb(130, 200, 255));
        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) set(BEE_WING, x, y, 0xC0DDEEFF);
        // peixes
        noise(FISH_COD, rgb(185, 160, 120), 0.08f);
        specks(FISH_COD, rgb(140, 115, 80), 8, 2);
        noise(FISH_SALMON, rgb(200, 80, 70), 0.06f);
        specks(FISH_SALMON, rgb(90, 110, 80), 6, 2);
        noise(FISH_TROP, rgb(240, 130, 40), 0.04f);
        for (int x = 4; x < LT; x += 6) for (int y = 0; y < LT; y++) { set(FISH_TROP, x, y, rgb(250, 250, 250)); set(FISH_TROP, x + 1, y, rgb(250, 250, 250)); }
        // lula
        noise(SQUID_SKIN, rgb(40, 70, 105), 0.08f);
        copy(SQUID_SKIN, SQUID_FACE);
        eyes(SQUID_FACE, 7, 3, 11, rgb(250, 250, 250));
        rect(SQUID_FACE, 4, 8, 4, 8, black, 0); rect(SQUID_FACE, 12, 8, 12, 8, black, 0);
        noise(SADDLE_LEATHER, rgb(130, 75, 38), 0.08f);
        noise(BLACK_NOSE, rgb(35, 30, 30), 0.05f);

        // ---- monstros novos
        noise(SPIDER_BODY, rgb(50, 42, 38), 0.12f);
        specks(SPIDER_BODY, rgb(85, 70, 60), 8, 3);
        noise(SPIDER_FACE, rgb(45, 38, 35), 0.1f);
        for (int k = 0; k < 4; k++) { int x = 2 + k * 3 + (k > 1 ? 1 : 0); rect(SPIDER_FACE, x, 5, x + 1, 6, rgb(230, 30, 30), 0); }
        rect(SPIDER_FACE, 5, 9, 6, 10, rgb(230, 30, 30), 0); rect(SPIDER_FACE, 9, 9, 10, 10, rgb(230, 30, 30), 0);
        noise(SPIDER_LEG, rgb(40, 34, 30), 0.1f);
        noise(FROST_BODY, rgb(236, 243, 248), 0.05f);
        for (int y = 2; y < LT; y += 4) for (int x = 2; x < 14; x++) set(FROST_BODY, x, y, rgb(168, 194, 214));
        noise(FROST_FACE, rgb(215, 230, 240), 0.05f);
        rect(FROST_FACE, 3, 5, 6, 8, rgb(20, 40, 70), 0); rect(FROST_FACE, 9, 5, 12, 8, rgb(20, 40, 70), 0);
        set(FROST_FACE, 4, 6, rgb(120, 220, 255)); set(FROST_FACE, 10, 6, rgb(120, 220, 255));
        rect(FROST_FACE, 4, 12, 11, 12, rgb(40, 60, 90), 0);
        for (int x = 5; x <= 10; x += 2) set(FROST_FACE, x, 12, rgb(230, 240, 250));
        noise(DROWNED_SKIN, rgb(70, 140, 130), 0.08f);
        specks(DROWNED_SKIN, rgb(40, 100, 80), 6, 3);
        copy(DROWNED_SKIN, DROWNED_FACE);
        rect(DROWNED_FACE, 3, 6, 5, 7, rgb(150, 255, 230), 0); rect(DROWNED_FACE, 10, 6, 12, 7, rgb(150, 255, 230), 0);
        rect(DROWNED_FACE, 5, 11, 10, 12, rgb(25, 50, 45), 0);
        noise(DROWNED_SHIRT, rgb(60, 110, 160), 0.1f);
        specks(DROWNED_SHIRT, rgb(70, 140, 90), 8, 3);
        for (int x = 0; x < LT; x += 3) set(DROWNED_SHIRT, x, 15, 0);
            generate28();
    }

    private void flower(int tile, int c) {
        clear(tile);
        line(tile, 8, 15, 8, 7, 0.5f, rgb(60, 150, 50));
        set(tile, 7, 11, rgb(80, 175, 60));
        set(tile, 9, 12, rgb(80, 175, 60));
        disc(tile, 8, 5.5f, 3f, 3f, c, 0.08f);
        set(tile, 8, 5, rgb(255, 240, 160));
    }

    /** Pepita irregular de minerio bruto: tres caroços com brilho e pontos escuros. */
    private void rawOre(int tile, int c) {
        clear(tile);
        disc(tile, 6.5f, 9.5f, 4.2f, 3.8f, c, 0.12f);
        disc(tile, 10f, 8f, 3.6f, 3.4f, shade(c, 0.92f), 0.12f);
        disc(tile, 8.5f, 11.5f, 3.4f, 2.6f, shade(c, 0.85f), 0.1f);
        set(tile, 5, 7, shade(c, 1.35f)); set(tile, 6, 7, shade(c, 1.25f)); set(tile, 9, 6, shade(c, 1.3f));
        set(tile, 7, 10, shade(c, 0.6f)); set(tile, 11, 9, shade(c, 0.6f)); set(tile, 9, 12, shade(c, 0.55f));
        outline(tile, shade(c, 0.35f));
    }

    private void bar(int tile, int body, int top, int edge) {
        clear(tile);
        for (int y = 6; y <= 11; y++)
            for (int x = 2 + (11 - y) / 2; x <= 13 - (11 - y) / 2; x++) set(tile, x, y, y == 6 ? top : body);
        outline(tile, edge);
    }

    private void apple(int tile, int c, int hi) {
        clear(tile);
        disc(tile, 8, 9.5f, 5.2f, 5f, c, 0.08f);
        set(tile, 6, 7, hi);
        line(tile, 8, 4, 8.5f, 2, 0.5f, rgb(110, 70, 30));
        set(tile, 9, 3, rgb(70, 180, 60));
        set(tile, 10, 3, rgb(70, 180, 60));
        outline(tile, shade(c, 0.4f));
    }

    private void clear(int tile) {
        for (int y = 0; y < LT; y++) for (int x = 0; x < LT; x++) set(tile, x, y, 0);
    }

    private void colorBlock(int tile, int c) {
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
                set(tile, x, y, edge ? shade(c, 0.78f) : shade(c, 0.96f + rnd.nextFloat() * 0.08f));
            }
        for (int i = 1; i < 5; i++) set(tile, i, 1, shade(c, 1.15f));
        set(tile, 1, 2, shade(c, 1.15f));
    }

    private void heart(int tile, int c, int fillCols) {
        clear(tile);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float fx = x + 0.5f, fy = y + 0.5f;
                boolean in = (sq(fx - 5) + sq(fy - 6) <= 10) || (sq(fx - 11) + sq(fy - 6) <= 10)
                        || (fy >= 6 && fy <= 14 && Math.abs(fx - 8) <= (14 - fy) * 0.95f);
                if (!in) continue;
                set(tile, x, y, x < fillCols ? c : rgb(70, 30, 34));
            }
        if (fillCols > 4) set(tile, 4, 5, rgb(255, 170, 170));
        outline(tile, rgb(25, 10, 12));
    }

    /** Coxa de carne com osso (fome): carne em cima a direita, osso com ponta dupla embaixo a esquerda. */
    private void drumstick(int tile, int fillCols) {
        clear(tile);
        for (int y = 0; y < LT; y++)
            for (int x = 0; x < LT; x++) {
                float fx = x + 0.5f, fy = y + 0.5f;
                // carne: elipse inclinada ao longo da diagonal
                float dx = fx - 10f, dy = fy - 6f;
                float u = (dx - dy) * 0.7071f, v = (dx + dy) * 0.7071f;
                boolean meat = u * u / 30f + v * v / 16f <= 1;
                // osso: segmento ate a carne e duas bolinhas na ponta
                float t = Math.max(0, Math.min(1, ((fx - 3.5f) * 4.5f - (fy - 12.5f) * 4.5f) / 40.5f));
                float bx = 3.5f + 4.5f * t, by = 12.5f - 4.5f * t;
                boolean bone = sq(fx - bx) + sq(fy - by) <= 1.3f
                        || sq(fx - 2.3f) + sq(fy - 12.2f) <= 1.9f || sq(fx - 3.8f) + sq(fy - 13.7f) <= 1.9f;
                boolean on = x < fillCols;
                if (meat) {
                    int c = on ? (u + v * 0.3f < -1.2f ? rgb(222, 140, 72) : (v > 1.6f ? rgb(140, 70, 30) : rgb(190, 104, 46)))
                            : rgb(60, 45, 35);
                    set(tile, x, y, c);
                } else if (bone) set(tile, x, y, on ? rgb(242, 238, 224) : rgb(84, 80, 76));
            }
        if (fillCols > 9) set(tile, 9, 3, rgb(250, 190, 130));
        outline(tile, rgb(30, 18, 10));
    }

    private static float sq(float v) { return v * v; }

    /** Converte o atlas ARGB para RGBA em bytes (para upload OpenGL). */
    public static int[][] mipmaps(int[] atlas) { return TexHi.mipmaps(atlas); }

    public static byte[] toRgba(int[] argb) {
        byte[] out = new byte[argb.length * 4];
        for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            out[i * 4] = (byte) (c >> 16);
            out[i * 4 + 1] = (byte) (c >> 8);
            out[i * 4 + 2] = (byte) c;
            out[i * 4 + 3] = (byte) (c >>> 24);
        }
        return out;
    }

    private Tex() {}
}
