package br.terra.core;

/** Desenho 2D da interface (Canvas no Android, Java2D no teste no PC). */
public interface Painter {
    int width();
    int height();
    void rect(float x, float y, float w, float h, int argb);
    void rectStroke(float x, float y, float w, float h, float stroke, int argb);
    /** y = linha de base. align: 0 esquerda, 1 centro, 2 direita. */
    void text(String s, float x, float y, float size, int argb, int align);
    float textWidth(String s, float size);
    void tile(int tile, float x, float y, float size);
    /** Tile esticado num retangulo (para o bonequinho da mochila). */
    void tileRect(int tile, float x, float y, float w, float h);
    /** Circulo cheio (stroke <= 0) ou so o contorno. */
    void circle(float cx, float cy, float r, float stroke, int argb);

    /** Imagem ARGB inteira (w x h) esticada no retangulo; o mesmo vetor pode ser guardado em cache. */
    void image(int[] argb, int w, int h, float x, float y, float dw, float dh);
}
