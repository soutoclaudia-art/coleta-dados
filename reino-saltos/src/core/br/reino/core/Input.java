package br.reino.core;

/** Estado do controle de um jogador (botoes seguros e apertos do quadro). */
public final class Input {
    public boolean left, right, up, down, jump, run, spin;
    /** Apertos (consumidos pelo jogo). */
    public boolean jumpP, runP, spinP;
    // fontes separadas para combinar direcional e analogico
    public boolean kLeft, kRight, kUp, kDown, sLeft, sRight, sUp, sDown, tLeft, tRight, tJump, tRun, tSpin;

    public void combine() {
        left = kLeft || sLeft || tLeft;
        right = kRight || sRight || tRight;
        up = kUp || sUp;
        down = kDown || sDown;
    }

    public void clear() {
        left = right = up = down = jump = run = spin = jumpP = runP = spinP = false;
        kLeft = kRight = kUp = kDown = sLeft = sRight = sUp = sDown = tLeft = tRight = tJump = tRun = tSpin = false;
    }
}
