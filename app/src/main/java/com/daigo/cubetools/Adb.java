// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.content.Context;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.HashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import javax.crypto.Cipher;

/**
 * Collegamento ADB di rete (porta 5555) scritto da zero, senza librerie.
 * La prima volta la Cube mostra sulla TV "Consentire il debug?": scegliere "Consenti sempre".
 */
public class Adb {

    static final int A_CNXN = 0x4e584e43, A_AUTH = 0x48545541, A_OPEN = 0x4e45504f,
            A_OKAY = 0x59414b4f, A_CLSE = 0x45534c43, A_WRTE = 0x45545257;
    static final int VERSIONE = 0x01000000;
    static final int AUTH_TOKEN = 1, AUTH_SIGNATURE = 2, AUTH_RSAPUBLICKEY = 3;

    // prefisso "DigestInfo" di SHA-1, come fa adb sul computer
    static final byte[] SHA1_PREFISSO = {0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e, 0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14};

    final Socket sock;
    final DataInputStream in;
    final OutputStream out;
    volatile boolean vivo = true;
    volatile long ultimo = System.currentTimeMillis(); // ultima volta che la Cube ha detto qualcosa
    int maxDati = 4096;
    int prossimoId = 1;
    final HashMap<Integer, Flusso> flussi = new HashMap<Integer, Flusso>();
    String banner = "";

    // ---------- chiavi ----------
    static KeyPair chiavi(Context c) throws Exception {
        File priv = new File(c.getFilesDir(), "adbkey");
        File pub = new File(c.getFilesDir(), "adbkey.pub");
        KeyFactory kf = KeyFactory.getInstance("RSA");
        if (priv.exists() && pub.exists()) {
            try {
                PrivateKey pk = kf.generatePrivate(new PKCS8EncodedKeySpec(leggi(priv)));
                RSAPublicKey pu = (RSAPublicKey) kf.generatePublic(new X509EncodedKeySpec(leggi(pub)));
                return new KeyPair(pu, pk);
            } catch (Exception ignored) { }
        }
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        KeyPair kp = g.generateKeyPair();
        scrivi(priv, kp.getPrivate().getEncoded());
        scrivi(pub, kp.getPublic().getEncoded());
        return kp;
    }

    static byte[] leggi(File f) throws IOException {
        FileInputStream i = new FileInputStream(f);
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[4096]; int n;
        while ((n = i.read(buf)) > 0) b.write(buf, 0, n);
        i.close();
        return b.toByteArray();
    }

    static void scrivi(File f, byte[] d) throws IOException {
        FileOutputStream o = new FileOutputStream(f);
        o.write(d);
        o.close();
    }

    /** chiave pubblica nel formato di Android (struct RSAPublicKey) in base64 */
    static byte[] chiavePubblicaAdb(RSAPublicKey k) {
        final int parole = 64; // 2048 bit
        BigInteger n = k.getModulus();
        BigInteger r32 = BigInteger.ONE.shiftLeft(32);
        BigInteger n0inv = n.remainder(r32).modInverse(r32);
        n0inv = r32.subtract(n0inv);
        BigInteger r = BigInteger.ONE.shiftLeft(parole * 32);
        BigInteger rr = r.multiply(r).mod(n);
        ByteBuffer bb = ByteBuffer.allocate(4 + 4 + parole * 4 + parole * 4 + 4).order(ByteOrder.LITTLE_ENDIAN);
        bb.putInt(parole);
        bb.putInt(n0inv.intValue());
        BigInteger nn = n;
        for (int i = 0; i < parole; i++) { bb.putInt(nn.remainder(r32).intValue()); nn = nn.shiftRight(32); }
        BigInteger x = rr;
        for (int i = 0; i < parole; i++) { bb.putInt(x.remainder(r32).intValue()); x = x.shiftRight(32); }
        bb.putInt(k.getPublicExponent().intValue());
        String s = Base64.encodeToString(bb.array(), Base64.NO_WRAP) + " cubetools@telefono";
        byte[] t = s.getBytes();
        byte[] o = new byte[t.length + 1];
        System.arraycopy(t, 0, o, 0, t.length);
        return o;
    }

    static byte[] firma(PrivateKey pk, byte[] token) throws Exception {
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        c.init(Cipher.ENCRYPT_MODE, pk);
        c.update(SHA1_PREFISSO);
        return c.doFinal(token);
    }

    // ---------- messaggi ----------
    static class Msg {
        int cmd, a0, a1;
        byte[] dati;
    }

    synchronized void invia(int cmd, int a0, int a1, byte[] dati) throws IOException {
        int len = dati == null ? 0 : dati.length;
        int somma = 0;
        if (dati != null) for (byte b : dati) somma += (b & 0xff);
        ByteBuffer bb = ByteBuffer.allocate(24 + len).order(ByteOrder.LITTLE_ENDIAN);
        bb.putInt(cmd).putInt(a0).putInt(a1).putInt(len).putInt(somma).putInt(cmd ^ 0xffffffff);
        if (dati != null) bb.put(dati);
        out.write(bb.array());
        out.flush();
    }

    Msg ricevi() throws IOException {
        byte[] h = new byte[24];
        in.readFully(h);
        ByteBuffer bb = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
        Msg m = new Msg();
        m.cmd = bb.getInt(); m.a0 = bb.getInt(); m.a1 = bb.getInt();
        int len = bb.getInt();
        if (len < 0 || len > 1024 * 1024) throw new IOException(L.t("messaggio strano"));
        m.dati = new byte[len];
        if (len > 0) in.readFully(m.dati);
        ultimo = System.currentTimeMillis();
        return m;
    }

    /** si collega; "attesa" = funzione chiamata quando la TV chiede il permesso */
    Adb(Context c, String host, int porta, Runnable attesaPermesso) throws Exception {
        sock = new Socket();
        sock.connect(new InetSocketAddress(host, porta), 4000);
        sock.setTcpNoDelay(true);
        sock.setSoTimeout(attesaPermesso == null ? 8000 : 60000); // il tempo per toccare "Consenti" sulla TV
        in = new DataInputStream(sock.getInputStream());
        out = sock.getOutputStream();
        try {
            presentati(c, attesaPermesso);
        } catch (Exception e) {
            chiudi();
            throw e;
        }
        sock.setSoTimeout(0);
        Thread t = new Thread(new Runnable() {
            @Override public void run() { ciclo(); }
        }, "adb-lettore");
        t.setDaemon(true);
        t.start();
    }

    private void presentati(Context c, Runnable attesaPermesso) throws Exception {
        KeyPair kp = chiavi(c);
        invia(A_CNXN, VERSIONE, 256 * 1024, "host::cubetools\0".getBytes());
        boolean firmato = false;
        while (true) {
            Msg m = ricevi();
            if (m.cmd == A_CNXN) {
                maxDati = Math.max(1024, Math.min(m.a1, 256 * 1024));
                banner = new String(m.dati);
                break;
            }
            if (m.cmd == A_AUTH && m.a0 == AUTH_TOKEN) {
                if (!firmato) {
                    firmato = true;
                    invia(A_AUTH, AUTH_SIGNATURE, 0, firma(kp.getPrivate(), m.dati));
                } else {
                    if (attesaPermesso == null) throw new IOException(L.t("non autorizzato"));
                    attesaPermesso.run();
                    invia(A_AUTH, AUTH_RSAPUBLICKEY, 0, chiavePubblicaAdb((RSAPublicKey) kp.getPublic()));
                }
            }
        }
    }

    /** la Cube risponde ancora? */
    boolean rispondi() {
        try {
            Flusso f = apri("shell:echo ok");
            try { f.pezzo(8000); } finally { f.chiudi(); }
            return true;
        } catch (Exception e) { return false; }
    }

    void ciclo() {
        try {
            while (vivo) {
                Msg m = ricevi();
                Flusso f;
                synchronized (flussi) { f = flussi.get(m.a1); }
                if (f == null) continue;
                if (m.cmd == A_OKAY) {
                    f.idRemoto = m.a0;
                    f.ok.offer(Boolean.TRUE);
                } else if (m.cmd == A_WRTE) {
                    f.arrivo.offer(m.dati);
                    invia(A_OKAY, f.idLocale, f.idRemoto, null);
                } else if (m.cmd == A_CLSE) {
                    f.chiusoDaLoro();
                }
            }
        } catch (Exception e) {
            chiudi();
        }
    }

    void chiudi() {
        vivo = false;
        try { sock.close(); } catch (Exception ignored) { }
        synchronized (flussi) {
            for (Flusso f : flussi.values()) f.chiusoDaLoro();
            flussi.clear();
        }
    }

    Flusso apri(String servizio) throws IOException {
        if (!vivo) throw new IOException(L.t("non collegato"));
        Flusso f;
        synchronized (flussi) {
            f = new Flusso(prossimoId++);
            flussi.put(f.idLocale, f);
        }
        invia(A_OPEN, f.idLocale, 0, (servizio + "\0").getBytes("UTF-8"));
        Boolean ok;
        try { ok = f.ok.poll(15, TimeUnit.SECONDS); } catch (InterruptedException e) { ok = null; }
        if (ok == null || !ok) {
            synchronized (flussi) { flussi.remove(f.idLocale); }
            throw new IOException(L.t("la Cube ha rifiutato: {0}", servizio));
        }
        return f;
    }

    static final byte[] FINE = new byte[0];

    /** un "canale" aperto con la Cube (shell, sync, exec...) */
    class Flusso {
        final int idLocale;
        volatile int idRemoto;
        volatile boolean chiuso;
        final LinkedBlockingQueue<Boolean> ok = new LinkedBlockingQueue<Boolean>();
        final LinkedBlockingQueue<byte[]> arrivo = new LinkedBlockingQueue<byte[]>();
        byte[] resto;
        int restoPos;

        Flusso(int id) { idLocale = id; }

        void chiusoDaLoro() {
            chiuso = true;
            ok.offer(Boolean.FALSE);
            arrivo.offer(FINE);
        }

        void scrivi(byte[] d) throws IOException {
            int pos = 0;
            while (pos < d.length) {
                if (chiuso) throw new IOException(L.t("canale chiuso"));
                int n = Math.min(maxDati, d.length - pos);
                byte[] p = new byte[n];
                System.arraycopy(d, pos, p, 0, n);
                ok.clear();
                invia(A_WRTE, idLocale, idRemoto, p);
                Boolean r;
                try { r = ok.poll(30, TimeUnit.SECONDS); } catch (InterruptedException e) { r = null; }
                if (r == null || !r) throw new IOException(L.t("la Cube non risponde"));
                pos += n;
            }
        }

        /** prossimo pezzo di dati, null = finito */
        byte[] pezzo(long msAttesa) throws IOException {
            if (resto != null) {
                byte[] r = new byte[resto.length - restoPos];
                System.arraycopy(resto, restoPos, r, 0, r.length);
                resto = null;
                return r;
            }
            byte[] d;
            try {
                d = msAttesa <= 0 ? arrivo.take() : arrivo.poll(msAttesa, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) { throw new IOException("interrotto"); }
            if (d == null) throw new IOException(L.t("tempo scaduto"));
            if (d == FINE) { arrivo.offer(FINE); return null; }
            return d;
        }

        /** legge esattamente n byte */
        byte[] esatti(int n) throws IOException {
            byte[] o = new byte[n];
            int pos = 0;
            while (pos < n) {
                if (resto == null) {
                    byte[] d = pezzo(60000);
                    if (d == null) throw new IOException(L.t("canale chiuso"));
                    resto = d; restoPos = 0;
                }
                int k = Math.min(n - pos, resto.length - restoPos);
                System.arraycopy(resto, restoPos, o, pos, k);
                pos += k; restoPos += k;
                if (restoPos >= resto.length) resto = null;
            }
            return o;
        }

        /** legge tutto fino alla chiusura */
        void tuttoIn(OutputStream o) throws IOException {
            byte[] d;
            while ((d = pezzo(0)) != null) o.write(d);
        }

        void chiudi() {
            if (!chiuso) {
                chiuso = true;
                try { invia(A_CLSE, idLocale, idRemoto, null); } catch (Exception ignored) { }
            }
            synchronized (flussi) { flussi.remove(idLocale); }
        }
    }

    // ---------- comandi pronti ----------

    /** comando corto con un tempo massimo di attesa */
    String shell(String cmd, long ms) throws IOException {
        Flusso f = apri("shell:" + cmd);
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try { byte[] d; while ((d = f.pezzo(ms)) != null) b.write(d); } finally { f.chiudi(); }
        return b.toString("UTF-8");
    }

    String shell(String cmd) throws IOException {
        Flusso f = apri("shell:" + cmd);
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try { f.tuttoIn(b); } finally { f.chiudi(); }
        return b.toString("UTF-8");
    }

    byte[] exec(String cmd) throws IOException {
        Flusso f = apri("exec:" + cmd);
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try { f.tuttoIn(b); } finally { f.chiudi(); }
        return b.toByteArray();
    }

    static byte[] le(int v) {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array();
    }

    static int leInt(byte[] b, int off) {
        return ByteBuffer.wrap(b, off, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    static byte[] unisci(byte[]... parti) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] p : parti) o.write(p, 0, p.length);
        return o.toByteArray();
    }

    interface Avanzamento { void fatto(long byteFatti); }

    /** manda un file alla Cube (protocollo "sync") */
    void invia(InputStream sorgente, String percorso, Avanzamento av) throws IOException {
        Flusso f = apri("sync:");
        try {
            byte[] nome = (percorso + ",33188").getBytes("UTF-8"); // 0100644
            f.scrivi(unisci("SEND".getBytes(), le(nome.length), nome));
            byte[] buf = new byte[Math.min(64 * 1024, maxDati - 8)];
            int n; long tot = 0;
            while ((n = sorgente.read(buf)) > 0) {
                byte[] p = new byte[n];
                System.arraycopy(buf, 0, p, 0, n);
                f.scrivi(unisci("DATA".getBytes(), le(n), p));
                tot += n;
                if (av != null) av.fatto(tot);
            }
            f.scrivi(unisci("DONE".getBytes(), le((int) (System.currentTimeMillis() / 1000))));
            byte[] r = f.esatti(8);
            String id = new String(r, 0, 4);
            if (!"OKAY".equals(id)) {
                int l = leInt(r, 4);
                throw new IOException(L.t("Errore: {0}", new String(f.esatti(l))));
            }
            f.scrivi(unisci("QUIT".getBytes(), le(0)));
        } finally { f.chiudi(); }
    }

    /** prende un file dalla Cube */
    void ricevi(String percorso, OutputStream dest, Avanzamento av) throws IOException {
        Flusso f = apri("sync:");
        try {
            byte[] nome = percorso.getBytes("UTF-8");
            f.scrivi(unisci("RECV".getBytes(), le(nome.length), nome));
            long tot = 0;
            while (true) {
                byte[] h = f.esatti(8);
                String id = new String(h, 0, 4);
                int l = leInt(h, 4);
                if ("DATA".equals(id)) {
                    dest.write(f.esatti(l));
                    tot += l;
                    if (av != null) av.fatto(tot);
                } else if ("DONE".equals(id)) {
                    break;
                } else {
                    throw new IOException(L.t("Errore: {0}", new String(f.esatti(l))));
                }
            }
            f.scrivi(unisci("QUIT".getBytes(), le(0)));
        } finally { f.chiudi(); }
    }

    static class Voce {
        String nome; int modo; long dim; long ora;
        boolean cartella() { return (modo & 0170000) == 0040000; }
        boolean collegamento() { return (modo & 0170000) == 0120000; }
    }

    /** elenco di una cartella della Cube */
    java.util.ArrayList<Voce> elenco(String cartella) throws IOException {
        java.util.ArrayList<Voce> v = new java.util.ArrayList<Voce>();
        Flusso f = apri("sync:");
        try {
            byte[] nome = cartella.getBytes("UTF-8");
            f.scrivi(unisci("LIST".getBytes(), le(nome.length), nome));
            while (true) {
                byte[] h = f.esatti(20);
                String id = new String(h, 0, 4);
                if ("DONE".equals(id)) break;
                if (!"DENT".equals(id)) throw new IOException(L.t("risposta strana"));
                Voce x = new Voce();
                x.modo = leInt(h, 4);
                x.dim = leInt(h, 8) & 0xffffffffL;
                x.ora = leInt(h, 12) & 0xffffffffL;
                int l = leInt(h, 16);
                x.nome = new String(f.esatti(l), "UTF-8");
                if (!".".equals(x.nome) && !"..".equals(x.nome)) v.add(x);
            }
            f.scrivi(unisci("QUIT".getBytes(), le(0)));
        } finally { f.chiudi(); }
        return v;
    }
}
