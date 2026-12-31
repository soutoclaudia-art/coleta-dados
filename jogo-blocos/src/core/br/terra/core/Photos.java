package br.terra.core;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** 4.2: fotos tiradas no modo foto, guardadas no aparelho (servem para todos os mundos). */
public final class Photos {
    public static final int W = 384, H = 216, MAX = 24;
    private final File dir;
    /** Numeros das fotos, da mais nova para a mais antiga. */
    public final ArrayList<Integer> ids = new ArrayList<Integer>();
    private final int[] cacheId = {-1, -1, -1, -1, -1, -1, -1, -1};
    private final int[][] cache = new int[8][];
    private int turn;

    public Photos(File data) {
        dir = new File(data, "fotos");
        String[] l = dir.list();
        if (l == null) return;
        for (String s : l)
            if (s.startsWith("foto") && s.endsWith(".dat"))
                try {
                    ids.add(Integer.parseInt(s.substring(4, s.length() - 4)));
                } catch (NumberFormatException e) {
                    // outro arquivo qualquer
                }
        java.util.Collections.sort(ids, java.util.Collections.reverseOrder());
    }

    private File file(int id) { return new File(dir, "foto" + id + ".dat"); }

    /** Guarda a imagem (reduzida); false se o album esta cheio ou sem espaco. */
    public boolean add(int[] argb, int w, int h) {
        if (ids.size() >= MAX) return false;
        int id = ids.isEmpty() ? 1 : ids.get(0) + 1;
        dir.mkdirs();
        // corta para 16:9 e reduz pela media de 4 pontos
        int cw = Math.min(w, h * 16 / 9), ch = cw * 9 / 16, ox = (w - cw) / 2, oy = (h - ch) / 2;
        DataOutputStream out = null;
        boolean ok = false;
        try {
            out = new DataOutputStream(new GZIPOutputStream(new FileOutputStream(file(id))));
            byte[] row = new byte[W * 3];
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    int r = 0, g = 0, b = 0;
                    for (int k = 0; k < 4; k++) {
                        int sx = ox + (int) ((x + 0.25f + (k & 1) * 0.5f) * cw / W), sy = oy + (int) ((y + 0.25f + (k >> 1) * 0.5f) * ch / H);
                        int c = argb[Math.min(h - 1, sy) * w + Math.min(w - 1, sx)];
                        r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255;
                    }
                    row[x * 3] = (byte) (r / 4); row[x * 3 + 1] = (byte) (g / 4); row[x * 3 + 2] = (byte) (b / 4);
                }
                out.write(row);
            }
            ok = true;
        } catch (IOException e) {
            // sem espaco no aparelho
        } finally {
            if (out != null) try { out.close(); } catch (IOException e) { ok = false; }
        }
        if (ok) ids.add(0, id);
        else file(id).delete();
        return ok;
    }

    public void remove(int i) {
        if (i < 0 || i >= ids.size()) return;
        file(ids.remove(i)).delete();
    }

    /** Imagem da foto i (null se nao abrir). */
    public int[] get(int i) {
        if (i < 0 || i >= ids.size()) return null;
        int id = ids.get(i);
        for (int k = 0; k < cache.length; k++) if (cacheId[k] == id) return cache[k];
        int[] px = null;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new GZIPInputStream(new FileInputStream(file(id))));
            byte[] b = new byte[W * H * 3];
            in.readFully(b);
            px = new int[W * H];
            for (int k = 0; k < px.length; k++) px[k] = 0xFF000000 | (b[k * 3] & 255) << 16 | (b[k * 3 + 1] & 255) << 8 | b[k * 3 + 2] & 255;
        } catch (IOException e) {
            px = null;
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
        cacheId[turn] = id;
        cache[turn] = px;
        turn = (turn + 1) % cache.length;
        return px;
    }

    void forget() {
        Arrays.fill(cacheId, -1);
        Arrays.fill(cache, null);
    }
}
