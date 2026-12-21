// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Tiene il collegamento con la Cube e fa i lavori in sottofondo. */
public class Cube {

    static volatile Adb adb;
    static volatile String ip = "";
    static final ExecutorService lavori = Executors.newFixedThreadPool(4);
    static final ExecutorService codaTasti = Executors.newSingleThreadExecutor();
    static final Handler ui = new Handler(Looper.getMainLooper());
    static final ArrayList<Runnable> ascoltatori = new ArrayList<Runnable>();

    interface Risultato<T> { void ok(T r); void errore(String e); }
    interface Lavoro<T> { T fai(Adb a) throws Exception; }

    static SharedPreferences pref(Context c) { return c.getSharedPreferences("cubetools", Context.MODE_PRIVATE); }

    static boolean collegata() { return adb != null && adb.vivo; }

    static void avvisa() {
        ui.post(new Runnable() {
            @Override public void run() {
                for (Runnable r : new ArrayList<Runnable>(ascoltatori)) r.run();
            }
        });
    }

    // ---------- collegamento che si rimette a posto da solo ----------
    static volatile Context app;
    static volatile boolean voluto;            // true = deve restare collegata
    static volatile boolean ricollego;         // true = linea caduta, ci sto riprovando
    static final AtomicInteger occupato = new AtomicInteger(); // collegamento o ricerca a mano in corso
    static final AtomicInteger giro = new AtomicInteger();     // cambia a ogni scelta fatta a mano
    static final Object campanello = new Object();

    static void sveglia() { synchronized (campanello) { campanello.notifyAll(); } }

    static void avviaSentinella() {
        Thread t = new Thread(new Runnable() { @Override public void run() { sentinella(); } }, "sentinella");
        t.setDaemon(true);
        t.start();
    }

    static void sentinella() {
        int prove = 0;
        while (true) {
            synchronized (campanello) {
                try { campanello.wait(ricollego ? 3000 : 6000); } catch (InterruptedException e) { return; }
            }
            try {
                if (!voluto || occupato.get() > 0 || App.davanti <= 0) continue;
                Adb a = adb;
                if (a != null && a.vivo) {
                    prove = 0;
                    if (System.currentTimeMillis() - a.ultimo < 8000 || a.rispondi()) continue;
                    if (a != adb) continue;
                    a.chiudi();
                }
                final int g = giro.get();
                Dispositivi.D d = Dispositivi.attuale(app);
                if (d == null) continue;
                if (!ricollego) { ricollego = true; avvisa(); }
                Adb n = apriGiusto(d.ip, d.serie);
                String dove = d.ip;
                // ha cambiato indirizzo? la cerco sulla rete ogni 4 prove
                if (n == null && d.serie.length() > 0 && prove % 4 == 1) {
                    ArrayList<String> l = cercaOra();
                    if (l != null) for (String h : l) {
                        if (h.equals(d.ip) || g != giro.get()) continue;
                        n = apriGiusto(h, d.serie);
                        if (n != null) { dove = h; break; }
                    }
                }
                prove++;
                if (n == null) continue;
                synchronized (Cube.class) {
                    if (g != giro.get() || !voluto) { n.chiudi(); continue; }
                    adb = n;
                    ip = soloHost(dove);
                    ricollego = false;
                }
                prove = 0;
                Dispositivi.registra(app, dove, "", d.serie);
                avvisa();
            } catch (Exception ignored) { }
        }
    }

    static String soloHost(String s) {
        int due = s.lastIndexOf(':');
        return due > 0 ? s.substring(0, due) : s;
    }

    static int porta(String s) {
        int due = s.lastIndexOf(':');
        try { return due > 0 ? Integer.parseInt(s.substring(due + 1)) : 5555; } catch (Exception e) { return 5555; }
    }

    /** si collega senza chiedere nulla; null se non risponde o se a quell'indirizzo c'è un altro dispositivo */
    static Adb apriGiusto(String indirizzo, String serie) {
        Adb a = null;
        try {
            a = new Adb(app, soloHost(indirizzo), porta(indirizzo), null);
            if (serie.length() == 0 || serie.equals(a.shell("getprop ro.serialno", 8000).trim())) return a;
        } catch (Exception ignored) { }
        if (a != null) a.chiudi();
        return null;
    }

    /** collegamento chiesto dall'utente; serieAttesa = se a quell'indirizzo risponde un altro dispositivo non va bene */
    static void collega(final Context c, final String indirizzo, final String serieAttesa, final Runnable permesso, final Risultato<String> r) {
        final int g = giro.incrementAndGet();
        occupato.incrementAndGet();
        lavori.execute(new Runnable() {
            @Override public void run() {
                Adb a = null;
                try {
                    chiudiLinea();
                    String host = soloHost(indirizzo.trim());
                    a = new Adb(c.getApplicationContext(), host, porta(indirizzo.trim()), new Runnable() {
                        @Override public void run() { if (permesso != null) ui.post(permesso); }
                    });
                    String nome = a.shell("settings get global device_name").trim();
                    if (nome.length() == 0 || nome.equals("null") || nome.contains("\n")) nome = a.shell("getprop ro.product.model").trim();
                    String serie = a.shell("getprop ro.serialno", 8000).trim();
                    if (serieAttesa.length() > 0 && !serieAttesa.equals(serie)) throw new IOException(L.t("A questo indirizzo c'è un altro dispositivo."));
                    synchronized (Cube.class) {
                        if (g != giro.get()) { a.chiudi(); return; }
                        adb = a;
                        ip = host;
                        voluto = true;
                        ricollego = false;
                    }
                    final String m = Dispositivi.registra(c, indirizzo.trim(), nome, serie).titolo();
                    ui.post(new Runnable() { @Override public void run() { r.ok(m); } });
                } catch (final Exception e) {
                    if (a != null) a.chiudi();
                    if (g == giro.get()) ui.post(new Runnable() { @Override public void run() { r.errore(spiega(e)); } });
                } finally {
                    occupato.decrementAndGet();
                    avvisa();
                }
            }
        });
    }

    /** per la ricerca automatica: prova a collegarsi senza chiedere nulla, torna il numero di serie */
    static String prova(Context c, String host) {
        Adb a = null;
        try {
            a = new Adb(c.getApplicationContext(), host, 5555, null);
            return a.shell("getprop ro.serialno", 8000).trim();
        } catch (Exception e) {
            return null;
        } finally { if (a != null) a.chiudi(); }
    }

    static String spiega(Exception e) {
        String m = e.getMessage() == null ? e.toString() : e.getMessage();
        if (m.contains("Read timed out")) return L.t("Non hai toccato \"Consenti\" sulla TV in tempo. Riprova.");
        if (m.contains("ECONNREFUSED") || m.contains("refused")) return L.t("La Cube non accetta il collegamento: controlla che il Debug ADB sia attivo.");
        if (m.contains("timed out") || m.contains("timeout") || m.contains("EHOSTUNREACH")) return L.t("La Cube non risponde: controlla l'indirizzo e che sia sullo stesso Wi-Fi.");
        return m;
    }

    /** scollega perché lo ha chiesto l'utente: non si ricollega da sola */
    static void scollega() {
        giro.incrementAndGet();
        voluto = false;
        ricollego = false;
        chiudiLinea();
        avvisa();
    }

    static void chiudiLinea() {
        Adb a = adb;
        adb = null;
        if (a != null) a.chiudi();
    }

    static long ultimoAvviso;

    /** si è premuto un tasto ma la linea è caduta */
    static void lineaCaduta() {
        sveglia();
        ui.post(new Runnable() {
            @Override public void run() {
                long ora = System.currentTimeMillis();
                if (ora - ultimoAvviso > 4000 && app != null) {
                    ultimoAvviso = ora;
                    Stile.avviso(app, voluto ? L.t("Mi ricollego… riprova tra un attimo") : L.t("Cube non collegata"));
                }
            }
        });
        avvisa();
    }

    /** fa un lavoro con la Cube in sottofondo e torna sulla schermata */
    static <T> void fai(final Lavoro<T> l, final Risultato<T> r) {
        lavori.execute(new Runnable() {
            @Override public void run() {
                final Adb a = adb;
                if (a == null || !a.vivo) {
                    if (r != null) ui.post(new Runnable() { @Override public void run() { r.errore(voluto ? L.t("linea caduta, mi ricollego da sola") : L.t("Cube non collegata")); } });
                    return;
                }
                try {
                    final T x = l.fai(a);
                    if (r != null) ui.post(new Runnable() { @Override public void run() { r.ok(x); } });
                } catch (final Exception e) {
                    if (!a.vivo) { sveglia(); avvisa(); }
                    if (r != null) ui.post(new Runnable() { @Override public void run() { r.errore(spiega(e)); } });
                }
            }
        });
    }

    /** comando shell veloce, senza aspettare la risposta */
    static void comando(final String cmd) {
        fai(new Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception { return a.shell(cmd); }
        }, null);
    }

    /** tasti: un comando per ogni pressione, in fila uno dopo l'altro (il modo più sicuro) */
    static void tasto(final int codice) { scriviTasti("input keyevent " + codice); }

    static void scriviTasti(final String riga) {
        codaTasti.execute(new Runnable() {
            @Override public void run() {
                Adb a = adb;
                if (a == null || !a.vivo) { lineaCaduta(); return; }
                try { a.shell(riga.trim()); } catch (Exception e) { lineaCaduta(); }
            }
        });
    }

    /** testo per "input text": spazi e simboli protetti */
    static String testoInput(String t) {
        StringBuilder b = new StringBuilder();
        for (char ch : t.toCharArray()) {
            if (ch == ' ') b.append("%s");
            else if ("\\'\"`$&|;<>()*?#~!{}[]".indexOf(ch) >= 0) b.append('\\').append(ch);
            else b.append(ch);
        }
        return b.toString();
    }

    static String q(String s) { return "'" + s.replace("'", "'\\''") + "'"; }

    // ---------- ricerca della Cube sulla rete ----------

    static String mioIndirizzo() {
        try {
            Enumeration<NetworkInterface> e = NetworkInterface.getNetworkInterfaces();
            while (e.hasMoreElements()) {
                NetworkInterface ni = e.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> a = ni.getInetAddresses();
                while (a.hasMoreElements()) {
                    InetAddress x = a.nextElement();
                    if (x instanceof java.net.Inet4Address && !x.isLoopbackAddress()) {
                        String s = x.getHostAddress();
                        if (ni.getName().startsWith("wlan") || ni.getName().startsWith("ap") || ni.getName().startsWith("swlan")) return s;
                    }
                }
            }
            e = NetworkInterface.getNetworkInterfaces();
            while (e.hasMoreElements()) {
                NetworkInterface ni = e.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> a = ni.getInetAddresses();
                while (a.hasMoreElements()) {
                    InetAddress x = a.nextElement();
                    if (x instanceof java.net.Inet4Address && !x.isLoopbackAddress() && x.isSiteLocalAddress()) return x.getHostAddress();
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    /** prova tutti gli indirizzi della rete sulla porta 5555 */
    static void cerca(final Risultato<ArrayList<String>> r) {
        occupato.incrementAndGet();
        new Thread(new Runnable() {
            @Override public void run() {
                final ArrayList<String> trovati = cercaOra();
                ui.post(new Runnable() {
                    @Override public void run() {
                        try {
                            if (trovati == null) r.errore(L.t("Il telefono non è collegato a un Wi-Fi")); else r.ok(trovati);
                        } finally { occupato.decrementAndGet(); }
                    }
                });
            }
        }).start();
    }

    /** la ricerca vera (blocca per qualche secondo); null = niente rete */
    static ArrayList<String> cercaOra() {
        final ArrayList<String> trovati = new ArrayList<String>();
        String mio = mioIndirizzo();
        if (mio == null) return null;
        final String base = mio.substring(0, mio.lastIndexOf('.') + 1);
        ExecutorService p = Executors.newFixedThreadPool(48);
        for (int i = 1; i < 255; i++) {
            final String h = base + i;
            if (h.equals(mio)) continue;
            p.execute(new Runnable() {
                @Override public void run() {
                    Socket s = new Socket();
                    try {
                        s.connect(new InetSocketAddress(h, 5555), 700);
                        synchronized (trovati) { trovati.add(h); }
                    } catch (IOException ignored) {
                    } finally { try { s.close(); } catch (Exception ignored) { } }
                }
            });
        }
        p.shutdown();
        try { p.awaitTermination(20, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) { }
        synchronized (trovati) { return new ArrayList<String>(trovati); }
    }
}
