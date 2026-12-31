package br.terra.desk;

import br.terra.core.Painter;
import br.terra.core.Tex;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Painter sobre Java2D para gerar capturas da interface no PC. */
public final class J2DPainter implements Painter {
    private final Graphics2D g;
    private final int w, h;
    private final BufferedImage atlas;

    public J2DPainter(Graphics2D g, int w, int h, int[] atlasArgb) {
        this.g = g;
        this.w = w;
        this.h = h;
        atlas = new BufferedImage(Tex.SIZE, Tex.SIZE, BufferedImage.TYPE_INT_ARGB);
        atlas.setRGB(0, 0, Tex.SIZE, Tex.SIZE, atlasArgb, 0, Tex.SIZE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    public int width() { return w; }
    public int height() { return h; }

    private void color(int c) { g.setColor(new Color(c, true)); }

    public void rect(float x, float y, float rw, float rh, int argb) {
        color(argb);
        g.fillRect(Math.round(x), Math.round(y), Math.round(rw), Math.round(rh));
    }

    public void rectStroke(float x, float y, float rw, float rh, float stroke, int argb) {
        color(argb);
        g.setStroke(new BasicStroke(stroke));
        g.drawRect(Math.round(x), Math.round(y), Math.round(rw), Math.round(rh));
    }

    private Font font(float size) { return new Font("DejaVu Sans", Font.BOLD, Math.max(1, Math.round(size))); }

    public void text(String s, float x, float y, float size, int argb, int align) {
        g.setFont(font(size));
        float tw = g.getFontMetrics().stringWidth(s);
        float dx = align == 1 ? -tw / 2 : (align == 2 ? -tw : 0);
        color(argb);
        g.drawString(s, x + dx, y);
    }

    public float textWidth(String s, float size) {
        g.setFont(font(size));
        return g.getFontMetrics().stringWidth(s);
    }

    public void circle(float cx, float cy, float r, float stroke, int argb) {
        color(argb);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int d = Math.round(2 * r), x = Math.round(cx - r), y = Math.round(cy - r);
        if (stroke <= 0) g.fillOval(x, y, d, d);
        else {
            g.setStroke(new BasicStroke(stroke));
            g.drawOval(x, y, d, d);
        }
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
    }

    public void tileRect(int t, float x, float y, float w, float h) {
        if (w <= 0.5f || h <= 0.5f) return;
        int sx = (t % Tex.PER_ROW) * Tex.TILE, sy = (t / Tex.PER_ROW) * Tex.TILE;
        g.drawImage(atlas, Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), sx, sy, sx + Tex.TILE, sy + Tex.TILE, null);
    }

    public void tile(int t, float x, float y, float size) {
        int sx = (t % Tex.PER_ROW) * Tex.TILE, sy = (t / Tex.PER_ROW) * Tex.TILE;
        g.drawImage(atlas, Math.round(x), Math.round(y), Math.round(x + size), Math.round(y + size), sx, sy, sx + Tex.TILE, sy + Tex.TILE, null);
    }

    public void image(int[] argb, int iw, int ih, float x, float y, float dw, float dh) {
        BufferedImage im = new BufferedImage(iw, ih, BufferedImage.TYPE_INT_ARGB);
        im.setRGB(0, 0, iw, ih, argb, 0, iw);
        g.drawImage(im, Math.round(x), Math.round(y), Math.round(dw), Math.round(dh), null);
    }
}
