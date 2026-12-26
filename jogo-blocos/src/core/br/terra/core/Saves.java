package br.terra.core;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 3.7: cinco mundos por modo e copias de seguranca.
 * O primeiro espaco usa a pasta antiga (criativo / sobrevivencia); os outros levam _2 a _5.
 * As copias ficam em copias/(mundo)/a e b (as duas ultimas partidas) e c (antes de uma restauracao).
 */
public final class Saves {
    public static final int SLOTS = 5;
    public static final String[] COPIES = {"a", "b", "c"};

    private Saves() {}

    public static File dir(File data, int mode, int slot) {
        String base = mode == Game.CREATIVE ? "criativo" : (mode == Game.SURVIVAL ? "sobrevivencia" : "parkour");
        return new File(data, slot == 0 ? base : base + "_" + (slot + 1));
    }

    /** Cabecalho do mundo: {semente, dia}; null se nao existe ou esta estragado. */
    public static long[] header(File world) {
        File f = new File(world, "mundo.dat");
        if (f.length() < 24) return null;
        DataInputStream in = null;
        try {
            in = new DataInputStream(new FileInputStream(f));
            int ver = in.readInt();
            if (ver < 1 || ver > 99) return null;
            long seed = in.readLong();
            if (ver >= 3) in.readInt();
            else in.readBoolean();
            double time = in.readDouble();
            if (!(time >= 0) || time > 1e12) return null;
            return new long[]{seed, (long) (time / Game.DAY_LENGTH) + 1};
        } catch (IOException e) {
            return null;
        } finally {
            close(in);
        }
    }

    public static String name(File world) {
        File f = new File(world, "nome.txt");
        if (!f.exists()) return "";
        InputStream in = null;
        try {
            in = new FileInputStream(f);
            byte[] b = new byte[200];
            int n = in.read(b);
            return n <= 0 ? "" : new String(b, 0, n, "UTF-8").trim();
        } catch (IOException e) {
            return "";
        } finally {
            close(in);
        }
    }

    public static void setName(File world, String name) {
        Writer w = null;
        try {
            w = new OutputStreamWriter(new FileOutputStream(new File(world, "nome.txt")), "UTF-8");
            w.write(name);
        } catch (IOException e) {
            // sem nome: o menu mostra "Mundo N"
        } finally {
            close(w);
        }
    }

    private static File root(File world) { return new File(new File(world.getParentFile(), "copias"), world.getName()); }

    public static File copy(File world, String which) { return new File(root(world), which); }

    /** Texto da copia para o menu; null se nao existe. */
    public static String label(File world, String which) {
        File c = copy(world, which);
        long[] h = header(c);
        if (h == null) return null;
        String when = new SimpleDateFormat("dd/MM HH:mm", Locale.US).format(new Date(new File(c, "mundo.dat").lastModified()));
        return "Dia " + h[1] + "  ·  " + when + (which.equals("c") ? "  (antes de restaurar)" : "");
    }

    /** a ou b: a mais nova que da para ler; null se nenhuma. */
    public static String newest(File world) {
        String best = null;
        long bt = -1;
        for (int i = 0; i < 2; i++) {
            File c = copy(world, COPIES[i]);
            long t = new File(c, "mundo.dat").lastModified();
            if (header(c) != null && t > bt) {
                bt = t;
                best = COPIES[i];
            }
        }
        return best;
    }

    /** Guarda uma copia do mundo por cima da mais antiga. Nao faz nada se nada mudou desde a ultima. */
    public static boolean backup(File world) {
        long[] h = header(world);
        if (h == null) return false;
        String last = newest(world);
        if (last != null && same(new File(world, "mundo.dat"), new File(copy(world, last), "mundo.dat"))) return false;
        String to = last == null || last.equals("b") ? "a" : "b";
        return mirror(world, copy(world, to), h[0]);
    }

    /** Volta o mundo para a copia; o estado atual vai para a copia c. */
    public static boolean restore(File world, String which) {
        File src = copy(world, which);
        long[] h = header(src);
        if (h == null) return false;
        if (which.equals("c")) {
            // troca: o atual fica guardado no lugar da c
            File tmp = copy(world, "troca");
            delete(tmp);
            if (!src.renameTo(tmp)) return false;
            long[] now = header(world);
            if (now != null) mirror(world, copy(world, "c"), now[0]);
            delete(world);
            boolean ok = mirror(tmp, world, h[0]);
            if (ok) delete(tmp);
            return ok;
        }
        long[] now = header(world);
        if (now != null && !mirror(world, copy(world, "c"), now[0])) return false;
        delete(world);
        return mirror(src, world, h[0]);
    }

    public static void deleteWorld(File world) {
        delete(world);
        delete(root(world));
    }

    /** Copia so o que mudou; mundo.dat vai por ultimo, para uma copia interrompida nao parecer completa. */
    private static boolean mirror(File from, File to, long seed) {
        long[] old = header(to);
        if (old == null || old[0] != seed) delete(to);
        to.mkdirs();
        File head = new File(to, "mundo.dat");
        try {
            File chunks = new File(from, "chunks"), toChunks = new File(to, "chunks");
            toChunks.mkdirs();
            head.delete();
            copyAll(chunks, toChunks);
            copyAll(from, to);
            copyFile(new File(from, "mundo.dat"), head);
            return true;
        } catch (IOException e) {
            return false; // sem espaco: a outra copia continua valendo
        }
    }

    private static void copyAll(File from, File to) throws IOException {
        File[] l = from.listFiles();
        if (l == null) return;
        for (File f : l) {
            if (f.isDirectory() || f.getName().endsWith(".tmp") || f.getName().equals("mundo.dat")) continue;
            File t = new File(to, f.getName());
            if (!same(f, t)) copyFile(f, t);
        }
    }

    private static boolean same(File a, File b) {
        return b.exists() && a.length() == b.length() && a.lastModified() == b.lastModified();
    }

    private static void copyFile(File a, File b) throws IOException {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = new FileInputStream(a);
            out = new FileOutputStream(b);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            out.close();
            out = null;
        } finally {
            close(in);
            close(out);
        }
        b.setLastModified(a.lastModified());
    }

    static void delete(File f) {
        File[] list = f.listFiles();
        if (list != null) for (File c : list) delete(c);
        f.delete();
    }

    private static void close(java.io.Closeable c) {
        if (c != null) try { c.close(); } catch (IOException ignored) { }
    }
}
