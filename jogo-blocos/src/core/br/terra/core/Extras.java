package br.terra.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/** 4.4: guarda em texto, na pasta do mundo, o estado das novidades. */
public final class Extras {
    private final Properties p = new Properties();
    private final File file;
    /** O arquivo ainda nao existia. */
    final boolean fresh;

    Extras(File dir, String name) {
        file = dir == null ? null : new File(dir, name);
        fresh = file == null || !file.exists();
        if (fresh) return;
        FileInputStream in = null;
        try {
            in = new FileInputStream(file);
            p.load(in);
        } catch (Exception e) {
            // estragado: comeca vazio
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }

    public String get(String k) { return p.getProperty(k, ""); }

    public int num(String k) {
        try {
            return Integer.parseInt(get(k));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public void put(String k, String v) { p.setProperty(k, v); }

    public void put(String k, int v) { p.setProperty(k, String.valueOf(v)); }

    void save() {
        if (file == null) return;
        File tmp = new File(file.getPath() + ".tmp");
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(tmp);
            p.store(out, null);
            out.close();
            out = null;
            if (!tmp.renameTo(file)) {
                file.delete();
                tmp.renameTo(file);
            }
        } catch (IOException e) {
            // sem espaco: continua na memoria
        } finally {
            if (out != null) try { out.close(); } catch (IOException ignored) { }
        }
    }

    /** "1,2,3" em numeros; null se nao tiver n valores. */
    static int[] ints(String s, int n) {
        String[] v = s.split(",");
        if (v.length != n) return null;
        int[] r = new int[n];
        try {
            for (int i = 0; i < n; i++) r[i] = Integer.parseInt(v[i].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        return r;
    }
}
