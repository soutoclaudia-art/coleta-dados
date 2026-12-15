package br.reino.desk;

import br.reino.core.Art;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class Icons {
    static void spr(Graphics2D g, int id, int x, int y, int s) { spr(g, id, x, y, s, 0xFFFFFF); }
    static void spr(Graphics2D g, int id, int x, int y, int s, int tint) {
        for (int j = 0; j < Art.rh[id]; j++) for (int i = 0; i < Art.rw[id]; i++) {
            int c = Art.px[(Art.ry[id] + j) * Art.SIZE + Art.rx[id] + i];
            if ((c >>> 24) < 128) continue;
            int r = ((c >> 16) & 255) * ((tint >> 16) & 255) / 255, gg = ((c >> 8) & 255) * ((tint >> 8) & 255) / 255, b = (c & 255) * (tint & 255) / 255;
            g.setColor(new Color(r, gg, b)); g.fillRect(x + i * s, y + j * s, s, s);
        }
    }
    static void scene(Graphics2D g, int w, int h, int groundY, int s) {
        g.setPaint(new GradientPaint(0, 0, new Color(90, 168, 250), 0, h, new Color(190, 228, 255)));
        g.fillRect(0, 0, w, h);
        spr(g, Art.HILL, w / 2 - 40 * s / 2, groundY - Art.rh[Art.HILL] * s, s, 0x8CDC82);
        for (int x = 0; x < w; x += 16 * s) { spr(g, Art.groundTop[0], x, groundY, s); spr(g, Art.ground[0], x, groundY + 16 * s, s); }
    }
    public static void main(String[] a) throws Exception {
        Art.build();
        File out = new File(a[0]);
        // icone 96x96
        BufferedImage ic = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = ic.createGraphics();
        scene(g, 96, 96, 78, 2);
        spr(g, Art.big[Art.HERO][0][Art.P_STAND], 10, 78 - 64, 2);
        spr(g, Art.big[Art.PRINCESS][0][Art.P_JUMP], 52, 78 - 74, 2);
        g.dispose();
        ImageIO.write(ic, "png", new File(out, "icone.png"));
        // banner 320x180
        BufferedImage bn = new BufferedImage(320, 180, BufferedImage.TYPE_INT_ARGB);
        g = bn.createGraphics();
        scene(g, 320, 180, 148, 2);
        spr(g, Art.big[Art.HERO][0][Art.P_WALK1], 30, 148 - 64, 2);
        spr(g, Art.big[Art.PRINCESS][0][Art.P_STAND], 250, 148 - 64, 2);
        spr(g, Art.acorn[0], 150, 148 - 32, 2);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, 34);
        g.setFont(f);
        String t1 = "REINO DOS", t2 = "SALTOS";
        FontMetrics fm = g.getFontMetrics();
        int y1 = 52, y2 = 92;
        for (int k = 0; k < 2; k++) {
            String t = k == 0 ? t1 : t2; int y = k == 0 ? y1 : y2;
            int x = (320 - fm.stringWidth(t)) / 2;
            g.setColor(new Color(40, 30, 60)); 
            for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 3; dy++) g.drawString(t, x + dx, y + dy);
            g.setColor(k == 0 ? Color.WHITE : new Color(255, 214, 60)); g.drawString(t, x, y);
        }
        g.dispose();
        ImageIO.write(bn, "png", new File(out, "banner.png"));
    }
}
