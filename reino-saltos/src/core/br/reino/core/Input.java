package br.reino.core;

/** Estado do controle de um jogador (botoes seguros e apertos do quadro). */
public final class Input {
    public boolean left, right, up, down, jump, run;
    /** Apertos (consumidos pelo jogo). */
    public boolean jumpP, runP;
    // fontes separadas para combinar direcional e analogico
    public boolean kLeft, kRight, kUp, kDown, sLeft, sRight, sUp, sDown, tLeft, tRight, tJump, tRun;

    public void combine() {
        left = kLeft || sLeft || tLeft;
        right = kRight || sRight || tRight;
        up = kUp || sUp;
        down = kDown || sDown;
    }

    public void clear() {
        left = right = up = down = jump = run = jumpP = runP = false;
        kLeft = kRight = kUp = kDown = sLeft = sRight = sUp = sDown = tLeft = tRight = tJump = tRun = false;
    }
}
