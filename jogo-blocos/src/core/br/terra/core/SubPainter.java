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
        float x0 = Math.max(0, x), x1 = Math.min(w, x + rw);
        if (y1 <= y0 || x1 <= x0) return;
        base.rect(ox + x0, oy + y0, x1 - x0, y1 - y0, argb);
    }

    public void rectStroke(float x, float y, float rw, float rh, float stroke, int argb) {
        float x0 = Math.max(0, x), y0 = Math.max(0, y), x1 = Math.min(w, x + rw), y1 = Math.min(h, y + rh);
        if (y1 > y0 && x1 > x0) base.rectStroke(ox + x0, oy + y0, x1 - x0, y1 - y0, stroke, argb);
    }

    public void text(String s, float x, float y, float size, int argb, int align) {
        if (y < 0 || y - size > h || x < -w || x > 2 * w) return;
        // frase comprida: aperta a letra para caber na metade da tela
        float room = (align == 1 ? 2 * Math.min(x, w - x) : align == 2 ? x : w - x) - 4, tw = base.textWidth(s, size);
        if (tw > room) {
            if (room < size) return;
            float k = Math.max(0.55f, room / tw);
            size *= k;
            if (tw * k > room + 1) {
                int n = Math.max(1, (int) (s.length() * room / (tw * k)) - 1);
                s = s.substring(0, Math.min(s.length(), n)) + "…";
            }
        }
        base.text(s, ox + x, oy + y, size, argb, align);
    }

    public float textWidth(String s, float size) { return base.textWidth(s, size); }

    public void image(int[] argb, int iw, int ih, float x, float y, float dw, float dh) { base.image(argb, iw, ih, ox + x, oy + y, dw, dh); }

    public void tile(int tile, float x, float y, float size) { if (x > -size && x < w && y > -size && y < h) base.tile(tile, ox + x, oy + y, size); }

    public void tileRect(int tile, float x, float y, float w, float h) { base.tileRect(tile, ox + x, oy + y, w, h); }

    public void circle(float cx, float cy, float r, float stroke, int argb) { base.circle(ox + cx, oy + cy, r, stroke, argb); }
}
