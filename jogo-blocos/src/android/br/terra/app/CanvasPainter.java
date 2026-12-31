package br.terra.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import br.terra.core.Painter;
import br.terra.core.Tex;

/** Painter sobre android.graphics.Canvas. */
final class CanvasPainter implements Painter {
    private Canvas c;
    private int w, h;
    private final Paint fill = new Paint(), stroke = new Paint(), text = new Paint(), bmp = new Paint(), round = new Paint();
    private final Bitmap atlas;
    private int seen = -1;
    private final Rect src = new Rect();
    private final RectF dst = new RectF();

    CanvasPainter(int[] atlasArgb) {
        atlas = Bitmap.createBitmap(Tex.SIZE, Tex.SIZE, Bitmap.Config.ARGB_8888); // mutavel
        atlas.setPixels(atlasArgb, 0, Tex.SIZE, 0, 0, Tex.SIZE, Tex.SIZE);
        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        text.setAntiAlias(true);
        text.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        round.setAntiAlias(true);
        bmp.setFilterBitmap(false);
        bmp.setAntiAlias(false);
    }

    /** O atlas muda depois de aberto (personagem, estacoes, alto contraste): refaz a copia da interface. */
    void refresh(int[] argb, int version) {
        if (version == seen) return;
        seen = version;
        atlas.setPixels(argb, 0, Tex.SIZE, 0, 0, Tex.SIZE, Tex.SIZE);
    }

    void begin(Canvas canvas, int width, int height) {
        c = canvas;
        w = width;
        h = height;
    }

    public int width() { return w; }
    public int height() { return h; }

    public void rect(float x, float y, float rw, float rh, int argb) {
        fill.setColor(argb);
        c.drawRect(x, y, x + rw, y + rh, fill);
    }

    public void rectStroke(float x, float y, float rw, float rh, float sw, int argb) {
        stroke.setColor(argb);
        stroke.setStrokeWidth(sw);
        c.drawRect(x, y, x + rw, y + rh, stroke);
    }

    public void text(String s, float x, float y, float size, int argb, int align) {
        text.setTextSize(size);
        text.setColor(argb);
        float tw = text.measureText(s);
        float dx = align == 1 ? -tw / 2 : (align == 2 ? -tw : 0);
        c.drawText(s, x + dx, y, text);
    }

    public float textWidth(String s, float size) {
        text.setTextSize(size);
        return text.measureText(s);
    }

    public void circle(float cx, float cy, float r, float sw, int argb) {
        round.setColor(argb);
        if (sw <= 0) round.setStyle(Paint.Style.FILL);
        else {
            round.setStyle(Paint.Style.STROKE);
            round.setStrokeWidth(sw);
        }
        c.drawCircle(cx, cy, r, round);
    }

    public void tileRect(int t, float x, float y, float w, float h) {
        if (w <= 0.5f || h <= 0.5f) return;
        int sx = (t % Tex.PER_ROW) * Tex.TILE, sy = (t / Tex.PER_ROW) * Tex.TILE;
        src.set(sx, sy, sx + Tex.TILE, sy + Tex.TILE);
        dst.set(x, y, x + w, y + h);
        c.drawBitmap(atlas, src, dst, bmp);
    }

    public void tile(int t, float x, float y, float size) {
        int sx = (t % Tex.PER_ROW) * Tex.TILE, sy = (t / Tex.PER_ROW) * Tex.TILE;
        src.set(sx, sy, sx + Tex.TILE, sy + Tex.TILE);
        dst.set(x, y, x + size, y + size);
        c.drawBitmap(atlas, src, dst, bmp);
    }

    /** Fotos do album: poucas de cada vez, guardadas como bitmap enquanto aparecem. */
    private final int[][] picKey = new int[8][];
    private final Bitmap[] pic = new Bitmap[8];
    private int picTurn;

    public void image(int[] argb, int iw, int ih, float x, float y, float dw, float dh) {
        Bitmap b = null;
        for (int i = 0; i < pic.length; i++) if (picKey[i] == argb) b = pic[i];
        if (b == null) {
            b = Bitmap.createBitmap(argb, iw, ih, Bitmap.Config.ARGB_8888);
            picKey[picTurn] = argb;
            pic[picTurn] = b;
            picTurn = (picTurn + 1) % pic.length;
        }
        src.set(0, 0, iw, ih);
        dst.set(x, y, x + dw, y + dh);
        c.drawBitmap(b, src, dst, null);
    }
}
