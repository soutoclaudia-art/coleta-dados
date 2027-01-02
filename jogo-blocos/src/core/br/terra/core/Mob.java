package br.terra.core;

/** Criatura do mundo. */
public final class Mob extends Entity {
    public static final int CAPY = 0, SHADOW = 1, ARCHER = 2, BOOMER = 3, CHICKEN = 4,
            DOG = 5, SHEEP = 6, VILLAGER = 7, BOAT = 8, BOSS = 9,
            COW = 10, PIG = 11, HORSE = 12, CAT = 13, FOX = 14, RABBIT = 15, GOAT = 16, LLAMA = 17,
            TURTLE = 18, BEE = 19, FISH = 20, SQUID = 21, SPIDER = 22, FROST = 23, DROWNED = 24, MINECART = 25,
            WOLF = 26, POLAR = 27, PANDA = 28, PARROT = 29, DOLPHIN = 30, FROG = 31, ARMADILLO = 32, CAMEL = 33,
            DONKEY = 34, BAT = 35, CAVE_SPIDER = 36, IMP = 37, GOLEM = 38,
            GIRAFFE = 39, ELEPHANT = 40, SHROOMLING = 41,
            RAY = 42, JELLY = 43, CRAB = 44, LAST_40 = 44,
            COLOSSUS = 45, SERPENT = 46,
            BALLOON = 47, CAR = 48, SKYLING = 49, SUBMARINE = 50, MAGMA = 51, BIGFISH = 52, WHALE = 53;
    /** 4.5: rumo desejado dos bichos grandes do mar (viram devagar). */
    public float want;
    /** 4.2: passageiro dos veiculos; morador da vila do jogador (numero da casa) e tarefa do ajudante. */
    public int rider2 = -1, settler = -1;
    public double workX, workZ;
    public boolean working;

    /** Chefe da 4.1. */
    public boolean bigBoss() { return type == COLOSSUS || type == SERPENT || type == MAGMA; }

    /** Barco, vagonete, balao ou carrinho. */
    public boolean vehicle() { return type == BOAT || type == MINECART || type == BALLOON || type == CAR || type == SUBMARINE; }
    /** 4.1: cuidados: nome, roupinha (1 laco, 2 chapeu, 3 capa), coleira (1..8), felicidade 0..100. */
    public String name = "";
    public int outfit, collar;
    public float happy, giftT;
    public boolean petted, bathed;
    /** Truque do cachorro (1 girar, 2 dar a pata) e quanto falta. */
    public int trick;
    public float trickT;
    /** Monstro da torre; animal conduzido pelo minijogo. */
    public boolean tower, puppet;
    /** Chefes 4.1. */
    public int phase, shots;
    public float phaseT, rise;

    /** Bicho com nome, roupa ou coleira: fica no mundo para sempre. */
    public boolean cared() { return name.length() > 0 || outfit > 0 || collar > 0; }

    /** Da para cuidar dele. */
    public boolean careable() { return pet() || animal() || mount() || type == FOX; }
    static final String[] NAME_40 = {"sombra", "afogado", "esqueleto", "aranha"};
    /** 4.0: laco (-1 solto, 0/1 jogador, 2 amarrado na cerca) e animal emprestado do minijogo. */
    public int leash = -1;
    public double leashX, leashY, leashZ;
    public boolean mini;
    /** 4.6: monstro da defesa do cristal; pontos de amizade do bicho. */
    public boolean siege;
    public int love;

    /** Balao, carrinho ou submarino. */
    public boolean carrier() { return type == BALLOON || type == CAR || type == SUBMARINE; }

    /** 0 conhecido, 1 amigo, 2 grande amigo, 3 inseparavel. */
    public int friend() { return love >= 40 ? 3 : love >= 15 ? 2 : love >= 5 ? 1 : 0; }

    /** 3.2: monstro com armadura (0 nenhuma, 1 cobre, 2 ferro): leva menos dano e larga itens melhores. */
    public int armor;
    /** Tatu enrolado (leva pouco dano). */
    public float rolled;
    /** Morador dormindo e tempo de "reuniao" pelo sino. */
    public boolean sleeping;
    public float bellTime;
    public double bellX, bellZ;
    /** Cavalo e lhama: domado e com sela (pode montar); lhama com bau. */
    public boolean saddled;
    public Container box;
    /** Abelha: irritada (ataca) e ponto de origem para voar em volta. */
    public boolean angry;
    public double homeX, homeY, homeZ;
    /** Pulo do coelho e da cabra. */
    public float hopCd;
    public final int type;
    public float aiTimer, fleeTime, attackCd, soundTimer = 3;
    public boolean walking;
    public float walkAnim;
    /** Tempo desde a morte (0 = viva): a criatura tomba de lado antes de sumir. */
    public float deathAnim;
    /** Filhote (cresce com o tempo) e tempo de "apaixonado" depois de comer trigo. */
    public boolean baby;
    public float growTime, loveTime, breedCd;
    /** Estourao: tempo do pavio aceso (explode ao chegar em FUSE). */
    public float fuse;
    public static final float FUSE = 1.5f;
    /** Galinha: tempo ate botar o proximo ovo. */
    public float eggTimer = 120;
    /** Cachorro: domado, dono (jogador 0/1), sentado. */
    public boolean tamed, sitting;
    public int owner = -1;
    /** Ovelha: cor da la (0..7), tosada e tempo ate a la crescer. */
    public int color;
    public boolean sheared;
    public float regrow;
    /** Morador: profissao (0 fazendeiro, 1 ferreiro, 2 explorador). */
    public int job;
    /** Barco: jogador sentado (-1 = vazio). */
    public int rider = -1;
    /** Chefe: tempos dos ataques especiais. */
    public float slamCd = 5, summonCd = 8;
    /** Alvo do cachorro. */
    public Mob target;
    /** 3.9: animal de estimacao no modo buscar e o item que esta trazendo. */
    public boolean fetch;
    public Drop carry;

    public Mob(int type, double x, double y, double z) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        switch (type) {
            case CAPY:
                w = 0.8f; h = 1.0f; health = maxHealth = 8;
                break;
            case CHICKEN:
                w = 0.45f; h = 0.9f; health = maxHealth = 4;
                break;
            case BOOMER:
                w = 0.6f; h = 1.6f; health = maxHealth = 14;
                break;
            case DOG:
                w = 0.6f; h = 0.85f; health = maxHealth = 20;
                break;
            case SHEEP:
                w = 0.8f; h = 1.2f; health = maxHealth = 8;
                break;
            case VILLAGER:
                w = 0.6f; h = 1.9f; health = maxHealth = 20;
                break;
            case MINECART:
                w = 0.98f; h = 0.7f; health = maxHealth = 6;
                break;
            case BOAT:
                w = 1.3f; h = 0.6f; health = maxHealth = 6;
                break;
            case BALLOON:
                w = 1.5f; h = 1.2f; health = maxHealth = 8;
                break;
            case CAR:
                w = 1.2f; h = 1.0f; health = maxHealth = 10;
                stepHeight = 1.05f;
                break;
            case SUBMARINE:
                w = 1.5f; h = 1.5f; health = maxHealth = 12;
                break;
            case SKYLING:
                w = 0.8f; h = 0.7f; health = maxHealth = 10;
                break;
            case MAGMA:
                w = 1.9f; h = 3.6f; health = maxHealth = 130;
                break;
            case BOSS:
                w = 1.3f; h = 3.6f; health = maxHealth = 160;
                break;
            case COW:
                w = 0.85f; h = 1.4f; health = maxHealth = 10;
                break;
            case PIG:
                w = 0.8f; h = 0.9f; health = maxHealth = 10;
                break;
            case HORSE:
                w = 1.1f; h = 1.6f; health = maxHealth = 22;
                break;
            case LLAMA:
                w = 0.85f; h = 1.85f; health = maxHealth = 20;
                break;
            case CAT:
                w = 0.5f; h = 0.7f; health = maxHealth = 10;
                break;
            case FOX:
                w = 0.6f; h = 0.7f; health = maxHealth = 10;
                break;
            case RABBIT:
                w = 0.4f; h = 0.5f; health = maxHealth = 3;
                break;
            case GOAT:
                w = 0.8f; h = 1.3f; health = maxHealth = 10;
                break;
            case TURTLE:
                w = 0.9f; h = 0.45f; health = maxHealth = 30;
                break;
            case BEE:
                w = 0.5f; h = 0.5f; health = maxHealth = 10;
                break;
            case FISH:
                w = 0.45f; h = 0.35f; health = maxHealth = 3;
                break;
            case BIGFISH:
                w = 0.9f; h = 0.8f; health = maxHealth = 14;
                break;
            case WHALE:
                w = 2.2f; h = 1.9f; health = maxHealth = 200;
                break;
            case SQUID:
                w = 0.8f; h = 0.9f; health = maxHealth = 10;
                break;
            case SPIDER:
                w = 1.2f; h = 0.9f; health = maxHealth = 16;
                break;
            case CAVE_SPIDER:
                w = 0.7f; h = 0.5f; health = maxHealth = 12;
                break;
            case WOLF:
                w = 0.6f; h = 0.85f; health = maxHealth = 16;
                break;
            case POLAR:
                w = 1.3f; h = 1.4f; health = maxHealth = 30;
                break;
            case PANDA:
                w = 1.2f; h = 1.25f; health = maxHealth = 20;
                break;
            case PARROT:
                w = 0.5f; h = 0.8f; health = maxHealth = 6;
                break;
            case DOLPHIN:
                w = 0.9f; h = 0.6f; health = maxHealth = 10;
                break;
            case RAY:
                w = 1.1f; h = 0.3f; health = maxHealth = 10;
                break;
            case JELLY:
                w = 0.6f; h = 0.8f; health = maxHealth = 4;
                break;
            case CRAB:
                w = 0.5f; h = 0.4f; health = maxHealth = 6;
                break;
            case FROG:
                w = 0.5f; h = 0.5f; health = maxHealth = 10;
                break;
            case ARMADILLO:
                w = 0.6f; h = 0.6f; health = maxHealth = 12;
                break;
            case CAMEL:
                w = 1.4f; h = 2.3f; health = maxHealth = 32;
                break;
            case DONKEY:
                w = 1.0f; h = 1.4f; health = maxHealth = 20;
                break;
            case BAT:
                w = 0.5f; h = 0.6f; health = maxHealth = 6;
                break;
            case IMP:
                w = 0.6f; h = 1.4f; health = maxHealth = 12;
                break;
            case GOLEM:
                w = 1.1f; h = 2.4f; health = maxHealth = 40;
                break;
            case GIRAFFE:
                w = 1.0f; h = 3.3f; health = maxHealth = 24;
                break;
            case ELEPHANT:
                w = 1.8f; h = 2.4f; health = maxHealth = 44;
                break;
            case COLOSSUS:
                w = 1.9f; h = 3.9f; health = maxHealth = 120;
                break;
            case SERPENT:
                w = 1.3f; h = 0.2f; health = maxHealth = 110;
                break;
            case SHROOMLING:
                w = 0.55f; h = 0.75f; health = maxHealth = 8;
                break;
            default:
                w = 0.6f; h = 1.9f; health = maxHealth = type == ARCHER ? 14 : 16;
        }
    }

    public boolean hostile() {
        return type == SHADOW || type == ARCHER || type == BOOMER || type == BOSS || type == SPIDER || type == FROST
                || type == DROWNED || type == CAVE_SPIDER || type == IMP || type == GOLEM || bigBoss();
    }

    /** Neutro: so ataca depois de apanhar (lobo e urso polar). */
    public boolean neutral() { return type == WOLF || type == POLAR; }

    /** Voa (morcego, papagaio, abelha). */
    public boolean flier() { return type == BAT || type == PARROT || type == BEE || type == SKYLING; }

    /** Montaria com bau (lhama e burro). */
    public boolean chestMount() { return type == LLAMA || type == DONKEY; }

    /** Vive na agua (peixe e lula): nada, nao anda. */
    public boolean aquatic() { return type == FISH || type == SQUID || type == DOLPHIN || type == RAY || type == JELLY || type == BIGFISH || type == WHALE; }

    /** Obedece comandos: seguir, ficar e buscar. */
    public boolean pet() { return type == DOG || type == CAT || type == PARROT; }

    /** Montaria (cavalo e lhama). */
    public boolean mount() { return type == HORSE || type == LLAMA || type == DONKEY || type == CAMEL; }

    /** Animais de criacao (contam no limite e se reproduzem com trigo). */
    public boolean animal() {
        return type == CAPY || type == CHICKEN || type == SHEEP || type == COW || type == PIG || type == HORSE
                || type == RABBIT || type == GOAT || type == LLAMA || type == TURTLE || type == POLAR || type == PANDA
                || type == FROG || type == ARMADILLO || type == CAMEL || type == DONKEY
                || type == GIRAFFE || type == ELEPHANT || type == SHROOMLING;
    }

    /** Nao some quando o jogador se afasta (barco, cachorro domado, morador). */
    public boolean persistent() {
        if (mini) return false; // emprestado pelo minijogo
        return vehicle() || ((type == DOG || type == CAT || type == HORSE || type == LLAMA || type == DONKEY || type == CAMEL
                || type == PARROT) && tamed) || type == VILLAGER || ((cared() || love >= 5) && !puppet);
    }

    public void makeBaby() {
        baby = true;
        growTime = 180;
        w *= 0.6f;
        h *= 0.55f;
        health = maxHealth * 0.5f;
    }

    public void growUp() {
        baby = false;
        Mob ref = new Mob(type, 0, 0, 0);
        w = ref.w;
        h = ref.h;
    }
}
