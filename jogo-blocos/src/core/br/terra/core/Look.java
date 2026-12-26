package br.terra.core;

/** Aparencia de um personagem: escolhida no editor e salva nos ajustes. */
public final class Look {
    public static final String[] SKIN_NAMES = {"Clara", "Clara rosada", "Média", "Morena", "Escura", "Bem escura"};
    public static final int[] SKIN = {0xFFF2CDB0, 0xFFF0C0A8, 0xFFD9A47A, 0xFFB07548, 0xFF845232, 0xFF5E3A22};
    public static final String[] EYE_NAMES = {"Castanhos", "Azuis", "Verdes", "Pretos", "Mel"};
    public static final int[] EYES = {0xFF5A3A1E, 0xFF2E6FD0, 0xFF2F9A4A, 0xFF1A1A1A, 0xFFA87424};
    public static final String[] FACE_NAMES = {"Sorrindo", "Sério", "Com sardas", "De óculos"};
    public static final String[] HAIR_NAMES = {"Curto", "Comprido", "Rabo de cavalo", "Cacheado", "Coque", "Raspado"};
    public static final String[] HAIRC_NAMES = {"Preto", "Castanho escuro", "Castanho", "Ruivo", "Loiro", "Grisalho", "Rosa", "Azul"};
    public static final int[] HAIRC = {0xFF1E1814, 0xFF3B2414, 0xFF6B4223, 0xFFA8461C, 0xFFE0BC60, 0xFFC8C8C8, 0xFFE06AA8, 0xFF3A7BD5};
    public static final String[] TOP_NAMES = {"Camiseta", "Moletom", "Vestido", "Jardineira"};
    public static final String[] BOTTOM_NAMES = {"Calça", "Bermuda", "Saia"};
    public static final String[] COLOR_NAMES = {"Vermelho", "Laranja", "Amarelo", "Verde", "Azul", "Azul-marinho", "Roxo",
            "Rosa", "Branco", "Cinza", "Preto", "Marrom"};
    public static final int[] COLORS = {0xFFD23A3A, 0xFFF08A24, 0xFFF2CC30, 0xFF3FA34D, 0xFF2F8FE0, 0xFF26346E, 0xFF7E4CC2,
            0xFFF07CB4, 0xFFF2F2F2, 0xFF8A8F98, 0xFF26262A, 0xFF7A4E2C};

    public boolean girl;
    public int skin, eyes, face, hair, hairColor, top, topColor, bottom, bottomColor, shoes;

    public static Look boy() {
        Look l = new Look();
        l.skin = 2; l.eyes = 0; l.face = 0; l.hair = 0; l.hairColor = 1;
        l.top = 1; l.topColor = 1; l.bottom = 0; l.bottomColor = 3; l.shoes = 11;
        return l;
    }

    public static Look girl() {
        Look l = new Look();
        l.girl = true;
        l.skin = 2; l.eyes = 0; l.face = 0; l.hair = 1; l.hairColor = 2;
        l.top = 0; l.topColor = 7; l.bottom = 2; l.bottomColor = 6; l.shoes = 8;
        return l;
    }

    /** Linhas do editor, na ordem da tela. */
    public static final String[] ROWS = {"Tipo", "Pele", "Olhos", "Rosto", "Cabelo", "Cor do cabelo", "Roupa",
            "Cor da roupa", "Parte de baixo", "Cor de baixo", "Sapatos"};

    public String value(int row) {
        switch (row) {
            case 0: return girl ? "Menina" : "Menino";
            case 1: return SKIN_NAMES[skin];
            case 2: return EYE_NAMES[eyes];
            case 3: return FACE_NAMES[face];
            case 4: return HAIR_NAMES[hair];
            case 5: return HAIRC_NAMES[hairColor];
            case 6: return TOP_NAMES[top];
            case 7: return COLOR_NAMES[topColor];
            case 8: return top == 2 ? "(vestido)" : (top == 3 ? "(jardineira)" : BOTTOM_NAMES[bottom]);
            case 9: return COLOR_NAMES[bottomColor];
            default: return COLOR_NAMES[shoes];
        }
    }

    /** Troca o valor da linha (dir = +1 ou -1). Trocar o tipo aplica o visual padrao do outro tipo. */
    public void change(int row, int dir) {
        switch (row) {
            case 0: {
                Look d = girl ? boy() : girl();
                d.skin = skin;
                d.eyes = eyes;
                copy(d);
                break;
            }
            case 1: skin = wrap(skin + dir, SKIN.length); break;
            case 2: eyes = wrap(eyes + dir, EYES.length); break;
            case 3: face = wrap(face + dir, FACE_NAMES.length); break;
            case 4: hair = wrap(hair + dir, HAIR_NAMES.length); break;
            case 5: hairColor = wrap(hairColor + dir, HAIRC.length); break;
            case 6: top = wrap(top + dir, TOP_NAMES.length); break;
            case 7: topColor = wrap(topColor + dir, COLORS.length); break;
            case 8: bottom = wrap(bottom + dir, BOTTOM_NAMES.length); break;
            case 9: bottomColor = wrap(bottomColor + dir, COLORS.length); break;
            default: shoes = wrap(shoes + dir, COLORS.length); break;
        }
    }

    private static int wrap(int v, int n) { return ((v % n) + n) % n; }

    public void copy(Look o) {
        girl = o.girl; skin = o.skin; eyes = o.eyes; face = o.face; hair = o.hair; hairColor = o.hairColor;
        top = o.top; topColor = o.topColor; bottom = o.bottom; bottomColor = o.bottomColor; shoes = o.shoes;
    }

    /** Saia aparece (vestido ou saia)? */
    public boolean skirt() { return top == 2 || (top != 3 && bottom == 2); }

    public String encode() {
        return (girl ? 1 : 0) + "," + skin + "," + eyes + "," + face + "," + hair + "," + hairColor + "," + top + ","
                + topColor + "," + bottom + "," + bottomColor + "," + shoes;
    }

    public static Look decode(String s, Look fallback) {
        try {
            String[] p = s.split(",");
            Look l = new Look();
            l.girl = p[0].equals("1");
            l.skin = wrap(Integer.parseInt(p[1]), SKIN.length);
            l.eyes = wrap(Integer.parseInt(p[2]), EYES.length);
            l.face = wrap(Integer.parseInt(p[3]), FACE_NAMES.length);
            l.hair = wrap(Integer.parseInt(p[4]), HAIR_NAMES.length);
            l.hairColor = wrap(Integer.parseInt(p[5]), HAIRC.length);
            l.top = wrap(Integer.parseInt(p[6]), TOP_NAMES.length);
            l.topColor = wrap(Integer.parseInt(p[7]), COLORS.length);
            l.bottom = wrap(Integer.parseInt(p[8]), BOTTOM_NAMES.length);
            l.bottomColor = wrap(Integer.parseInt(p[9]), COLORS.length);
            l.shoes = wrap(Integer.parseInt(p[10]), COLORS.length);
            return l;
        } catch (Exception e) {
            return fallback;
        }
    }
}
