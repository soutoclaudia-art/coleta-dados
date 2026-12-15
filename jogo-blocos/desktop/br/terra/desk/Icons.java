package br.terra.desk;

import br.terra.core.Tex;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Gera icone e banner (Android TV / Fire TV) a partir das texturas do jogo. */
public final class Icons {
    static int[] atlas;

    static BufferedImage tile(int t) {
        BufferedImage b = new BufferedImage(Tex.TILE, Tex.TILE, BufferedImage.TYPE_INT_ARGB);
        int sx = (t % Tex.PER_ROW) * Tex.TILE, sy = (t / Tex.PER_ROW) * Tex.TILE;
        for (int y = 0; y < Tex.TILE; y++) for (int x = 0; x < Tex.TILE; x++) b.setRGB(x, y, atlas[(sy + y) * Tex.SIZE + sx + x]);
        return b;
    }

    static BufferedImage dark(BufferedImage src, float f) {
        BufferedImage b = new BufferedImage(Tex.TILE, Tex.TILE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < Tex.TILE; y++)
            for (int x = 0; x < Tex.TILE; x++) {
                int c = src.getRGB(x, y);
                int r = (int) (((c >> 16) & 255) * f), g = (int) (((c >> 8) & 255) * f), bl = (int) ((c & 255) * f);
                b.setRGB(x, y, (c & 0xFF000000) | (r << 16) | (g << 8) | bl);
            }
        return b;
    }

    /** Cubo isometrico com topo e duas laterais. (cx, cy) = vertice superior; s = aresta em px. */
    static void cube(Graphics2D g, int top, int side, double cx, double cy, double s) {
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double hx = s * Math.cos(Math.PI / 6), hy = s * 0.5;
        // topo: losango
        g.drawImage(tile(top), new AffineTransform(hx / Tex.TILE, hy / Tex.TILE, -hx / Tex.TILE, hy / Tex.TILE, cx, cy), null);
        // esquerda
        g.drawImage(dark(tile(side), 0.82f), new AffineTransform(hx / Tex.TILE, hy / Tex.TILE, 0, s / Tex.TILE, cx - hx, cy + hy), null);
        // direita
        g.drawImage(dark(tile(side), 0.65f), new AffineTransform(hx / Tex.TILE, -hy / Tex.TILE, 0, s / Tex.TILE, cx, cy + 2 * hy), null);
    }

    public static void main(String[] a) throws Exception {
        atlas = Tex.build();
        File dir = new File(a[0]);
        dir.mkdirs();

        BufferedImage icon = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        cube(g, Tex.GRASS_TOP, Tex.GRASS_SIDE, 48, 6, 46);
        g.dispose();
        ImageIO.write(icon, "png", new File(dir, "icone.png"));

        BufferedImage ban = new BufferedImage(320, 180, BufferedImage.TYPE_INT_ARGB);
        g = ban.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(0x6FB7FF), 0, 180, new Color(0x2B5FB8)));
        g.fillRect(0, 0, 320, 180);
        cube(g, Tex.GRASS_TOP, Tex.GRASS_SIDE, 62, 34, 44);
        cube(g, Tex.C_RED, Tex.C_RED, 28, 82, 30);
        cube(g, Tex.LOG_TOP, Tex.PLANKS, 94, 88, 30);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font("DejaVu Sans", Font.BOLD, 26));
        java.awt.FontMetrics fm = g.getFontMetrics();
        String l1 = "TERRA", l2 = "DE BLOCOS";
        int cx = 226;
        int x1 = cx - fm.stringWidth(l1) / 2, x2 = cx - fm.stringWidth(l2) / 2;
        g.setColor(new Color(0, 0, 0, 120));
        g.drawString(l1, x1 + 2, 82);
        g.drawString(l2, x2 + 2, 116);
        g.setColor(new Color(0xFFC83D));
        g.drawString(l1, x1, 80);
        g.drawString(l2, x2, 114);
        g.dispose();
        ImageIO.write(ban, "png", new File(dir, "banner.png"));
        System.out.println("icones gerados em " + dir);
    }
}
