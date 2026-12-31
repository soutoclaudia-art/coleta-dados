package br.terra.core;

import java.util.Calendar;

/** 4.2: festas: junina, Natal e aniversario. Pela data do aparelho ou escolhida nas opcoes. */
public final class Party {
    public static final int NONE = 0, JUNE = 1, XMAS = 2, BIRTHDAY = 3;
    /** Opcao: 0 automatica, 1 nenhuma, 2 junina, 3 Natal, 4 aniversario. */
    public static final String[] OPTION = {"automática (pela data)", "nenhuma", "festa junina", "Natal", "aniversário"};
    static final String[] HELLO = {"", "É tempo de festa junina!", "Feliz Natal!", "Hoje é dia de aniversário!"};
    private static final int[][] KIT = {null,
            {Blocks.BUNTING, 16, Blocks.BONFIRE, 2, Items.CORN_ROASTED, 6, Items.CORN_CAKE, 3, Items.FIREWORK, 4},
            {Blocks.XMAS, 2, Blocks.FAIRY, 16, Blocks.GIFT, 4, Blocks.SNOWMAN, 2, Items.FIREWORK + 1, 4},
            {Blocks.CAKE, 2, Blocks.PARTY, 8, Blocks.GIFT, 4, Blocks.BUNTING, 8, Items.FIREWORK + 2, 4}};

    static int current(int option) {
        if (option > 0) return option - 1;
        Calendar c = Calendar.getInstance();
        int m = c.get(Calendar.MONTH), d = c.get(Calendar.DAY_OF_MONTH);
        return m == Calendar.JUNE || m == Calendar.JULY && d <= 15 ? JUNE : m == Calendar.DECEMBER || m == Calendar.JANUARY && d <= 6 ? XMAS : NONE;
    }

    private static float timer;

    /** Entrega o kit uma vez por mundo e solta fogos de noite. */
    static void tick(Game g, float dt) {
        if (g.party == NONE || g.parkour) return;
        timer += dt;
        if ((g.album.partyKits & 1 << g.party) == 0 && g.time > 1) {
            g.album.partyKits |= 1 << g.party;
            g.album.touch();
            int[] k = KIT[g.party];
            if (!g.creative) for (int i = 0; i < k.length; i += 2) g.giveOrDrop(k[i], k[i + 1]);
            g.sayAll(HELLO[g.party] + (g.creative ? " Os enfeites estão nos itens" : " Você ganhou um kit de enfeites"));
        }
        if (timer < 14) return;
        timer = 0;
        if (g.isNight() && !g.inAbyss() && g.particlesOn && g.world.loaded((int) g.p.x, (int) g.p.z)) {
            double a = g.random() * Math.PI * 2;
            g.launchFirework(g.p.x + Math.cos(a) * 16, g.p.y + 4, g.p.z + Math.sin(a) * 16, (int) (g.random() * 5));
        }
    }

    private Party() {}
}
