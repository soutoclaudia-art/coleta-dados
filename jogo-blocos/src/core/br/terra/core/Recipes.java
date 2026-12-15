package br.terra.core;

/** Receitas de criacao (modo Sobrevivencia). Nao precisa de bancada. */
public final class Recipes {
    public static final class Recipe {
        public final int out, outCount;
        public final int[] in, inCount;

        Recipe(int out, int outCount, int... pairs) {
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

    public static final Recipe[] ALL = {
            new Recipe(Blocks.PLANKS, 4, Blocks.LOG, 1),
            new Recipe(Items.STICK, 4, Blocks.PLANKS, 2),
            new Recipe(Items.PICK_WOOD, 1, Blocks.PLANKS, 3, Items.STICK, 2),
            new Recipe(Items.AXE_WOOD, 1, Blocks.PLANKS, 3, Items.STICK, 2),
            new Recipe(Items.SWORD_WOOD, 1, Blocks.PLANKS, 2, Items.STICK, 1),
            new Recipe(Items.PICK_STONE, 1, Blocks.COBBLE, 3, Items.STICK, 2),
            new Recipe(Items.AXE_STONE, 1, Blocks.COBBLE, 3, Items.STICK, 2),
            new Recipe(Items.SWORD_STONE, 1, Blocks.COBBLE, 2, Items.STICK, 1),
            new Recipe(Items.IRON_BAR, 1, Blocks.IRON_ORE, 1, Items.COAL, 1),
            new Recipe(Items.PICK_IRON, 1, Items.IRON_BAR, 3, Items.STICK, 2),
            new Recipe(Items.AXE_IRON, 1, Items.IRON_BAR, 3, Items.STICK, 2),
            new Recipe(Items.SWORD_IRON, 1, Items.IRON_BAR, 2, Items.STICK, 1),
            new Recipe(Items.MEAT_COOKED, 2, Items.MEAT_RAW, 2, Items.COAL, 1),
            new Recipe(Blocks.GLASS, 4, Blocks.SAND, 4, Items.COAL, 1),
            new Recipe(Blocks.STONE_BRICK, 4, Blocks.COBBLE, 4),
            new Recipe(Blocks.BRICK, 4, Blocks.DIRT, 2, Blocks.SAND, 2, Items.COAL, 1),
            new Recipe(Blocks.LAMP, 2, Blocks.GLASS, 1, Items.COAL, 1),
    };

    public static boolean craft(Recipe r, Inventory inv) {
        if (!r.can(inv)) return false;
        // garante espaco antes de consumir
        Inventory test = new Inventory();
        System.arraycopy(inv.id, 0, test.id, 0, Inventory.SIZE);
        System.arraycopy(inv.count, 0, test.count, 0, Inventory.SIZE);
        for (int i = 0; i < r.in.length; i++) test.remove(r.in[i], r.inCount[i]);
        if (test.add(r.out, r.outCount) > 0) return false;
        System.arraycopy(test.id, 0, inv.id, 0, Inventory.SIZE);
        System.arraycopy(test.count, 0, inv.count, 0, Inventory.SIZE);
        return true;
    }

    private Recipes() {}
}
