package br.terra.core;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * 4.0: leva um mundo de um aparelho para outro pela rede local. Quem envia abre a porta so enquanto a tela esta
 * aberta e mostra um codigo de 4 numeros; quem recebe procura na propria rede e digita o codigo. Nada sai para a internet.
 */
public final class WorldShare {
    public static final int PORT = 47820;
    private static final String HI = "TERRA1";
    private static final long MAX_BYTES = 600L << 20;
    private static final int MAX_FILES = 200000, MAX_TRIES = 8;

    public static final int IDLE = 0, WAITING = 1, BUSY = 2, DONE = 3, FAILED = 4;
    public volatile int state = IDLE;
    public volatile String msg = "";
    public volatile String pin = "";
    /** Aparelhos achados na busca: {endereco, nome do mundo}. */
    public final List<String[]> found = Collections.synchronizedList(new ArrayList<String[]>());
    public volatile boolean searching;
    private volatile boolean stop;
    private volatile ServerSocket server;
    private volatile Socket active;

    // ---------------------------------------------------------------- enviar
    public void send(final File world, final String name) {
        pin = String.format(java.util.Locale.US, "%04d", new SecureRandom().nextInt(10000));
        state = WAITING;
        msg = "Esperando o outro aparelho";
        Thread t = new Thread("enviar-mundo") {
            public void run() { serve(world, name); }
        };
        t.setDaemon(true);
        t.start();
    }

    private void serve(File world, String name) {
        int tries = 0;
        try {
            ServerSocket sv = new ServerSocket();
            server = sv;
            sv.setReuseAddress(true);
            sv.bind(new InetSocketAddress(PORT));
            while (!stop) {
                Socket s = sv.accept();
                active = s;
                try {
                    s.setSoTimeout(8000);
                    String q = line(s.getInputStream());
                    OutputStream out = new BufferedOutputStream(s.getOutputStream(), 32768);
                    if (q.equals(HI + " OLA")) {
                        out.write((HI + " " + name.replace('\n', ' ') + "\n").getBytes("UTF-8"));
                        out.flush();
                    } else if (q.equals(HI + " PEGAR " + pin)) {
                        state = BUSY;
                        msg = "Enviando o mundo...";
                        out.write("OK\n".getBytes("UTF-8"));
                        zip(world, out);
                        out.flush();
                        s.shutdownOutput();
                        boolean ok = line(s.getInputStream()).equals("RECEBIDO");
                        state = ok ? DONE : WAITING;
                        msg = ok ? "Mundo enviado! Ele continua aqui também" : "O outro aparelho não conseguiu guardar. Tente de novo";
                        if (ok) return;
                    } else {
                        out.write("NAO\n".getBytes("UTF-8"));
                        out.flush();
                        if (q.startsWith(HI + " PEGAR") && ++tries >= MAX_TRIES) {
                            state = FAILED;
                            msg = "Muitos códigos errados: envio encerrado por segurança";
                            return;
                        }
                    }
                } catch (IOException e) {
                    if (state == BUSY) {
                        state = WAITING;
                        msg = "A conexão caiu. Tente de novo no outro aparelho";
                    }
                } finally {
                    shut(s);
                }
            }
        } catch (IOException e) {
            if (!stop) {
                state = FAILED;
                msg = "Não deu para abrir a rede neste aparelho";
            }
        } finally {
            shut(server);
        }
    }

    private static void zip(File world, OutputStream out) throws IOException {
        ZipOutputStream z = new ZipOutputStream(out);
        z.setLevel(1);
        add(z, world, "");
        add(z, new File(world, "chunks"), "chunks/");
        z.finish();
    }

    private static void add(ZipOutputStream z, File dir, String base) throws IOException {
        File[] l = dir.listFiles();
        if (l == null) return;
        byte[] buf = new byte[16384];
        for (File f : l) {
            if (f.isDirectory() || !safe(base + f.getName())) continue;
            InputStream in = new FileInputStream(f);
            try {
                z.putNextEntry(new ZipEntry(base + f.getName()));
                int n;
                while ((n = in.read(buf)) > 0) z.write(buf, 0, n);
                z.closeEntry();
            } finally {
                shut(in);
            }
        }
    }

    // ---------------------------------------------------------------- receber
    /** Procura quem esta enviando na mesma rede (os 254 enderecos vizinhos). */
    public void search() {
        if (searching) return;
        searching = true;
        found.clear();
        state = IDLE;
        msg = "Procurando na rede de casa...";
        Thread t = new Thread("procurar-mundo") {
            public void run() {
                final List<String> hosts = neighbours();
                final AtomicInteger next = new AtomicInteger();
                Thread[] pool = new Thread[32];
                for (int i = 0; i < pool.length; i++) {
                    pool[i] = new Thread("procurar-" + i) {
                        public void run() {
                            int k;
                            while (!stop && (k = next.getAndIncrement()) < hosts.size()) ask(hosts.get(k));
                        }
                    };
                    pool[i].setDaemon(true);
                    pool[i].start();
                }
                for (Thread p : pool) try { p.join(20000); } catch (InterruptedException e) { return; }
                msg = hosts.isEmpty() ? "Este aparelho está sem rede" : found.isEmpty()
                        ? "Nenhum aparelho achado. Abra \"Enviar para outro aparelho\" no outro" : "Escolha o mundo";
                searching = false;
            }
        };
        t.setDaemon(true);
        t.start();
    }

    private void ask(String host) {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, PORT), 700);
            s.setSoTimeout(1500);
            s.getOutputStream().write((HI + " OLA\n").getBytes("UTF-8"));
            String a = line(s.getInputStream());
            if (a.startsWith(HI + " ")) found.add(new String[]{host, a.substring(HI.length() + 1)});
        } catch (IOException e) {
            // ninguem nesse endereco
        } finally {
            shut(s);
        }
    }

    /** Enderecos da mesma sub-rede; o proprio aparelho fica de fora (menos nos testes). */
    private static List<String> neighbours() {
        List<String> r = new ArrayList<String>();
        if (System.getProperty("terra.rede") != null) {
            r.add(System.getProperty("terra.rede"));
            return r;
        }
        try {
            Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
            while (e != null && e.hasMoreElements()) {
                NetworkInterface ni = e.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> as = ni.getInetAddresses();
                while (as.hasMoreElements()) {
                    InetAddress a = as.nextElement();
                    if (!(a instanceof Inet4Address) || !a.isSiteLocalAddress()) continue; // so rede de casa
                    String me = a.getHostAddress(), base = me.substring(0, me.lastIndexOf('.') + 1);
                    for (int i = 1; i < 255; i++) if (!me.equals(base + i) && r.size() < 1016) r.add(base + i);
                }
            }
        } catch (IOException ex) {
            // sem acesso as interfaces: lista vazia
        }
        return r;
    }

    public void fetch(final String host, final String code, final File data) {
        state = BUSY;
        msg = "Recebendo o mundo...";
        Thread t = new Thread("receber-mundo") {
            public void run() { take(host, code, data); }
        };
        t.setDaemon(true);
        t.start();
    }

    private void take(String host, String code, File data) {
        File tmp = new File(data, "recebendo");
        Saves.delete(tmp);
        Socket s = new Socket();
        active = s;
        try {
            s.connect(new InetSocketAddress(host, PORT), 3000);
            s.setSoTimeout(15000);
            s.getOutputStream().write((HI + " PEGAR " + code + "\n").getBytes("UTF-8"));
            InputStream in = new BufferedInputStream(s.getInputStream(), 32768);
            if (!line(in).equals("OK")) {
                state = FAILED;
                msg = "Código errado";
                return;
            }
            unzip(in, tmp);
            String err = place(tmp, data);
            s.getOutputStream().write((err == null ? "RECEBIDO\n" : "ERRO\n").getBytes("UTF-8"));
            state = err == null ? DONE : FAILED;
            msg = err == null ? "Mundo recebido!" : err;
        } catch (IOException e) {
            state = FAILED;
            msg = "A transferência falhou. Tente de novo";
        } finally {
            shut(s);
            Saves.delete(tmp);
        }
    }

    /** So nomes simples, na pasta do mundo ou em chunks/ (nada de sair da pasta). */
    static boolean safe(String n) {
        String f = n.startsWith("chunks/") ? n.substring(7) : n;
        return f.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]{0,60}") && !f.contains("..") && !f.endsWith(".tmp");
    }

    private void unzip(InputStream raw, File to) throws IOException {
        if (!new File(to, "chunks").mkdirs()) throw new IOException("pasta");
        ZipInputStream z = new ZipInputStream(raw);
        byte[] buf = new byte[16384];
        long total = 0;
        int files = 0;
        ZipEntry e;
        while ((e = z.getNextEntry()) != null) {
            if (stop) throw new IOException("cancelado");
            if (!safe(e.getName()) || ++files > MAX_FILES) throw new IOException("conteudo invalido");
            OutputStream out = new BufferedOutputStream(new FileOutputStream(new File(to, e.getName())));
            try {
                int n;
                while ((n = z.read(buf)) > 0) {
                    if ((total += n) > MAX_BYTES) throw new IOException("grande demais");
                    out.write(buf, 0, n);
                }
            } finally {
                out.close();
            }
        }
        if (files == 0) throw new IOException("vazio");
        // termina de ler o resto do zip antes de responder
        while (raw.read(buf) > 0) if (stop) break;
    }

    /** Confere o mundo e poe no primeiro espaco livre do modo dele. Devolve o motivo se nao der. */
    private static String place(File tmp, File data) throws IOException {
        if (Saves.header(tmp) == null) return "O mundo recebido está incompleto";
        int mode;
        DataInputStream in = new DataInputStream(new FileInputStream(new File(tmp, "mundo.dat")));
        try {
            int ver = in.readInt();
            in.readLong();
            mode = ver >= 3 ? in.readInt() : in.readBoolean() ? Game.CREATIVE : Game.SURVIVAL;
        } finally {
            shut(in);
        }
        if (mode != Game.CREATIVE && mode != Game.SURVIVAL) return "Tipo de mundo desconhecido";
        for (int i = 0; i < Saves.SLOTS; i++) {
            File d = Saves.dir(data, mode, i);
            if (Game.exists(d)) continue;
            Saves.deleteWorld(d);
            return tmp.renameTo(d) ? null : "Não deu para guardar o mundo";
        }
        return "Os 5 espaços do modo " + (mode == Game.CREATIVE ? "Criativo" : "Sobrevivência") + " estão cheios: apague um";
    }

    public void close() {
        stop = true;
        shut(server);
        shut(active);
    }

    private static String line(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        int c;
        while ((c = in.read()) >= 0 && c != '\n') {
            if (b.size() > 300) throw new IOException("linha longa");
            b.write(c);
        }
        return b.toString("UTF-8").trim();
    }

    private static void shut(java.io.Closeable c) {
        if (c != null) try { c.close(); } catch (IOException ignored) { }
    }
}
