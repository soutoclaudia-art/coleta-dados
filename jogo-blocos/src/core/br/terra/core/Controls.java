package br.terra.core;

/** Entrada ja traduzida (controle remoto ou gamepad) que o Game consome a cada quadro. */
public final class Controls {
    public float moveF, moveS;   // -1..1
    public float lookX, lookY;   // -1..1 (velocidade de giro)
    public boolean jump, down, primary;
    public int secondaryPresses; // cliques de "usar/colocar" pendentes
    /** Botao de usar segurado (escudo). */
    public boolean useHold;
    public boolean toggleFly;
    /** Pedido de correr (L3 ou analogico de toque no limite). */
    public boolean sprintToggle, sprintHold;
    /** Ajuda de mira (controle de videogame). */
    public boolean aimAssist;
    public float jumpPulse;      // pulo disparado por menu (segundos restantes)
    /** true = andar na direcao da camera inclusive para cima/baixo quando voando (controle remoto). */
    public boolean flyAlongLook;
    /** Giro direto vindo do toque (radianos), zerado pelo Game a cada quadro. */
    public float lookDX, lookDY;

    public void reset() {
        moveF = moveS = lookX = lookY = lookDX = lookDY = 0;
        jump = down = primary = useHold = false;
        secondaryPresses = 0;
        toggleFly = false;
        sprintToggle = sprintHold = false;
        jumpPulse = 0;
    }
}
