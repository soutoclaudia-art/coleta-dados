package br.terra.core;

/** Painter que desenha num retangulo de outro (cada metade da tela dividida). */
public final class SubPainter implements Painter {
    private Painter base;
    private float ox, oy;
    private int w, h;

    public void set(Painter base, float x, float y, int w, int h) {
        this.base = base;
        ox = x;
        oy = y;
        this.w = w;
        this.h = h;
    }

    public int width() { return w; }
    public int height() { return h; }

    public void rect(float x, float y, float rw, float rh, int argb) {
        // corta no limite da faixa para menus nao invadirem a outra metade
        float y0 = Math.max(0, y), y1 = Math.min(h, y + rh);
        if (y1 <= y0) return;
        base.rect(ox + x, oy + y0, rw, y1 - y0, argb);
    }

    public void rectStroke(float x, float y, float rw, float rh, float stroke, int argb) {
        base.rectStroke(ox + x, oy + y, rw, rh, stroke, argb);
    }

    public void text(String s, float x, float y, float size, int argb, int align) {
        if (y < 0 || y - size > h) return;
        base.text(s, ox + x, oy + y, size, argb, align);
    }

    public float textWidth(String s, float size) { return base.textWidth(s, size); }

    public void tile(int tile, float x, float y, float size) { base.tile(tile, ox + x, oy + y, size); }

    public void tileRect(int tile, float x, float y, float w, float h) { base.tileRect(tile, ox + x, oy + y, w, h); }

    public void circle(float cx, float cy, float r, float stroke, int argb) { base.circle(ox + cx, oy + cy, r, stroke, argb); }
}
