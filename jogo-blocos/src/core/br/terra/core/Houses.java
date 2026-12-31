package br.terra.core;

/** 4.1: casas prontas. A frente fica em z = 0; a camada y = 0 e o piso, no nivel do chao. */
final class Houses {
    static final String[] NAME = {"Cabana", "Casa na árvore", "Castelinho", "Casa de praia"};
    /** O que cada planta gasta na Sobrevivencia: pares item, quantidade. */
    static final int[][] COST = {
            {Blocks.PLANKS, 48, Blocks.LOG, 8, Blocks.COBBLE, 24},
            {Blocks.PLANKS, 48, Blocks.LOG, 16, Items.STICK, 16},
            {Blocks.COBBLE, 192, Blocks.PLANKS, 32, Items.IRON_BAR, 4},
            {Blocks.PLANKS, 64, Blocks.GLASS, 16, Blocks.STONE, 32, Items.IRON_BAR, 6}};

    final int w, h, d;
    final short[] b;
    final byte[] m;

    private Houses(int w, int h, int d) {
        this.w = w; this.h = h; this.d = d;
        b = new short[w * h * d];
        m = new byte[b.length];
    }

    static String cost(int k) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < COST[k].length; i += 2)
            s.append(i > 0 ? ", " : "").append(COST[k][i + 1]).append(' ').append(Items.name(COST[k][i]).toLowerCase());
        return s.toString();
    }

    private void set(int x, int y, int z, int id, int meta) {
        int i = (y * d + z) * w + x;
        b[i] = (short) id;
        m[i] = (byte) meta;
    }

    private void set(int x, int y, int z, int id) { set(x, y, z, id, 0); }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, int id) {
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) set(x, y, z, id);
    }

    /** Quatro paredes com colunas nos cantos. */
    private void walls(int x0, int y0, int z0, int x1, int y1, int z1, int id, int post) {
        for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) {
            boolean ex = x == x0 || x == x1, ez = z == z0 || z == z1;
            if (ex || ez) set(x, y, z, ex && ez ? post : id);
        }
    }

    private void door(int x, int y, int z) {
        set(x, y, z, Blocks.DOOR, 0);
        set(x, y + 1, z, Blocks.DOOR, 8);
    }

    private void bed(int x, int y, int z) {
        set(x, y, z, Blocks.BED, 0);
        set(x, y, z + 1, Blocks.BED, 4);
    }

    private void fridge(int x, int y, int z, int f) {
        set(x, y, z, Blocks.FRIDGE, f);
        set(x, y + 1, z, Blocks.FRIDGE, f | 8);
    }

    /** Casa k; o ar da planta (id 0) nao mexe no terreno, por isso o interior usa OPEN. */
    static final int OPEN = -1;

    static Houses make(int k) {
        return k == 0 ? cabin() : k == 1 ? tree() : k == 2 ? castle() : beach();
    }

    private static Houses cabin() {
        Houses c = new Houses(9, 8, 9);
        c.fill(1, 1, 0, 7, 6, 8, OPEN);
        c.fill(1, 0, 2, 7, 0, 8, Blocks.PLANKS);
        c.fill(1, 0, 0, 7, 0, 1, Blocks.COBBLE);
        c.walls(1, 1, 2, 7, 3, 8, Blocks.PLANKS, Blocks.LOG);
        c.door(4, 1, 2);
        c.set(2, 2, 2, Blocks.GLASS); c.set(6, 2, 2, Blocks.GLASS);
        for (int z = 4; z <= 6; z += 2) { c.set(1, 2, z, Blocks.GLASS); c.set(7, 2, z, Blocks.GLASS); }
        // telhado em degraus, com beiral
        for (int i = 0; i < 4; i++) for (int z = 1; z <= 8; z++) {
            c.set(i, 4 + i, z, Blocks.STAIRS_WOOD, 1);
            c.set(8 - i, 4 + i, z, Blocks.STAIRS_WOOD, 3);
            for (int x = i + 1; x < 8 - i; x++) if (z == 2 || z == 8) c.set(x, 4 + i, z, Blocks.PLANKS);
                else if (z > 2) c.set(x, 4 + i, z, OPEN);
        }
        for (int z = 1; z <= 8; z++) c.set(4, 7, z, Blocks.SLAB_WOOD);
        c.set(2, 1, 0, Blocks.FENCE); c.set(6, 1, 0, Blocks.FENCE);
        c.set(2, 2, 0, Blocks.LANTERN); c.set(6, 2, 0, Blocks.LANTERN);
        c.bed(2, 1, 6);
        c.set(3, 1, 7, Blocks.SHADE, 1);
        c.set(6, 1, 7, Blocks.CHEST, 1); c.set(6, 1, 6, Blocks.TABLE, 1); c.set(6, 1, 5, Blocks.FURNACE, 1);
        c.set(2, 1, 4, Blocks.SOFA, 3 | 1 << 2); c.set(4, 1, 5, Blocks.CARPET + 1); c.set(4, 1, 6, Blocks.CARPET + 1);
        c.set(4, 2, 7, Blocks.SHELF, 0);
        return c;
    }

    private static Houses tree() {
        Houses c = new Houses(9, 14, 9);
        c.fill(4, 0, 4, 4, 12, 4, Blocks.LOG);
        c.fill(3, 0, 4, 5, 1, 4, Blocks.LOG); c.set(4, 0, 5, Blocks.LOG); c.set(4, 1, 5, Blocks.LOG);
        for (int y = 5; y <= 5; y++) c.fill(1, y, 1, 7, y, 7, Blocks.PLANKS);
        // galhos embaixo do piso e copa por cima do telhado
        for (int i = 1; i <= 2; i++) { c.set(4 - i, 4, 4, Blocks.LOG); c.set(4 + i, 4, 4, Blocks.LOG); c.set(4, 4, 4 + i, Blocks.LOG); }
        c.fill(1, 6, 1, 7, 9, 7, OPEN);
        for (int x = 1; x <= 7; x++) for (int z = 1; z <= 7; z++)
            if (x == 1 || x == 7 || z == 1 || z == 7) c.set(x, 6, z, Blocks.FENCE);
        c.walls(2, 6, 3, 6, 8, 7, Blocks.PLANKS, Blocks.LOG);
        c.fill(4, 6, 4, 4, 9, 4, Blocks.LOG);
        c.door(3, 6, 3);
        c.set(2, 7, 5, Blocks.GLASS); c.set(6, 7, 5, Blocks.GLASS); c.set(4, 7, 7, Blocks.GLASS);
        for (int y = 9; y <= 12; y++) for (int x = 0; x < 9; x++) for (int z = 0; z < 9; z++) {
            double r = Math.sqrt((x - 4) * (x - 4) + (z - 4.5) * (z - 4.5) + (y - 9) * (y - 9) * 1.4);
            if (r < 4.6 && c.b[(y * 9 + z) * 9 + x] != Blocks.LOG) c.set(x, y, z, Blocks.LEAVES);
        }
        // escada de mao na frente do tronco, com passagem no piso
        for (int y = 1; y <= 5; y++) c.set(4, y, 3, Blocks.LADDER, 2);
        c.fill(4, 6, 2, 4, 8, 2, OPEN);
        c.set(4, 6, 3, OPEN); c.set(4, 7, 3, OPEN); c.set(4, 8, 3, Blocks.PLANKS);
        c.bed(5, 6, 5);
        c.set(3, 6, 6, Blocks.CHEST, 3); c.set(4, 6, 6, Blocks.SHADE, 1);
        c.set(2, 6, 2, Blocks.LANTERN); c.set(6, 6, 2, Blocks.CHAIR, 0);
        return c;
    }

    private static Houses castle() {
        Houses c = new Houses(15, 11, 15);
        int sb = Blocks.STONE_BRICK;
        c.fill(1, 1, 1, 13, 9, 13, OPEN);
        c.fill(1, 0, 1, 13, 0, 13, Blocks.GRASS);
        c.fill(6, 0, 0, 8, 0, 8, Blocks.COBBLE);
        c.walls(1, 1, 1, 13, 4, 13, sb, sb);
        for (int i = 1; i <= 13; i += 2) { c.set(i, 5, 1, sb); c.set(i, 5, 13, sb); c.set(1, 5, i, sb); c.set(13, 5, i, sb); }
        // quatro torres com ameias e bandeiras
        for (int k = 0; k < 4; k++) {
            int x = (k & 1) * 12, z = (k >> 1) * 12;
            c.fill(x, 0, z, x + 2, 7, z + 2, sb);
            for (int i = 0; i < 9; i++) if (i % 2 == 0 && i != 4) c.set(x + i % 3, 8, z + i / 3, sb);
            c.set(x + 1, 8, z + 1, Blocks.FENCE); c.set(x + 1, 9, z + 1, Blocks.FENCE);
            c.set(x + 1, 10, z + 1, Blocks.WOOL + (k == 0 || k == 3 ? 1 : 5));
        }
        // portao
        c.fill(6, 1, 1, 8, 3, 1, OPEN);
        c.set(5, 1, 1, sb); c.set(9, 1, 1, sb); c.set(5, 3, 0, Blocks.LANTERN); c.set(9, 3, 0, Blocks.LANTERN);
        // salao no fundo
        c.fill(3, 0, 8, 11, 0, 12, Blocks.PLANKS);
        c.walls(3, 1, 8, 11, 5, 13, sb, sb);
        c.fill(3, 6, 8, 11, 6, 13, sb);
        for (int x = 3; x <= 11; x += 2) c.set(x, 7, 8, sb);
        c.door(7, 1, 8);
        c.set(5, 2, 8, Blocks.GLASS_C + 5); c.set(9, 2, 8, Blocks.GLASS_C + 5); c.set(5, 3, 8, Blocks.GLASS_C + 1); c.set(9, 3, 8, Blocks.GLASS_C + 1);
        for (int z = 9; z <= 11; z++) c.set(7, 1, z, Blocks.CARPET + 1);
        c.set(7, 1, 12, Blocks.SOFA, 3 << 2);
        c.bed(4, 1, 11); c.set(5, 1, 12, Blocks.SHADE, 1);
        c.set(10, 1, 12, Blocks.CHEST, 1); c.set(10, 1, 11, Blocks.TABLE, 1); c.set(10, 1, 9, Blocks.SHADE, 1); c.set(4, 1, 9, Blocks.BOOKSHELF);
        c.set(3, 1, 4, Blocks.FLOWER_RED); c.set(4, 1, 5, Blocks.FLOWER_YELLOW); c.set(11, 1, 4, Blocks.FLOWER_BLUE); c.set(10, 1, 6, Blocks.DAISY);
        return c;
    }

    private static Houses beach() {
        Houses c = new Houses(13, 7, 13);
        int white = Blocks.WOOL, blue = Blocks.WOOL + 5;
        c.fill(0, 1, 0, 12, 5, 12, OPEN);
        c.fill(0, 0, 0, 12, 0, 12, Blocks.PLANKS);
        // piscina na frente
        c.fill(1, 0, 1, 7, 0, 3, Blocks.STONE);
        c.fill(2, 0, 2, 6, 0, 2, Blocks.WATER);
        c.set(9, 1, 2, Blocks.CHAIR, 0); c.set(11, 1, 2, Blocks.CHAIR, 0); c.set(10, 1, 2, Blocks.DINING);
        c.walls(0, 1, 5, 12, 3, 12, white, blue);
        c.fill(0, 4, 4, 12, 4, 12, Blocks.SLAB_WOOD);
        c.fill(0, 4, 5, 12, 4, 12, Blocks.PLANKS);
        for (int x = 0; x <= 12; x += 6) for (int y = 1; y <= 3; y++) c.set(x, y, 4, Blocks.FENCE);
        c.door(6, 1, 5);
        c.fill(2, 2, 5, 4, 2, 5, Blocks.GLASS); c.fill(8, 2, 5, 10, 2, 5, Blocks.GLASS);
        c.fill(0, 2, 7, 0, 2, 10, Blocks.GLASS); c.fill(12, 2, 7, 12, 2, 8, Blocks.GLASS);
        // sala: sofa azul virado para a TV
        c.set(2, 1, 11, Blocks.SOFA, 5 << 2); c.set(3, 1, 11, Blocks.SOFA, 5 << 2); c.set(4, 1, 11, Blocks.SOFA, 5 << 2);
        c.set(3, 1, 7, Blocks.TV, 2 | 4); c.set(1, 1, 11, Blocks.SHADE, 1);
        for (int x = 2; x <= 4; x++) c.set(x, 1, 9, Blocks.CARPET + 5);
        // cozinha
        c.fridge(6, 1, 11, 0); c.set(7, 1, 11, Blocks.STOVE, 0); c.set(8, 1, 11, Blocks.SINK, 0); c.set(7, 3, 11, Blocks.SHELF, 0);
        // quarto e banho
        c.fill(9, 1, 9, 9, 3, 11, white); c.fill(9, 1, 9, 9, 2, 9, OPEN);
        c.bed(11, 1, 10); c.set(10, 1, 11, Blocks.SHADE, 1);
        c.set(11, 1, 6, Blocks.TUB, 0); c.set(11, 1, 7, Blocks.TUB, 4);
        c.set(9, 3, 7, Blocks.LAMP);
        return c;
    }
}
