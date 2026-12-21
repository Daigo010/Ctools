// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;

/** Gestore dei file della Cube: sfoglia, copia, sposta, apre sulla TV, scarica, carica, elimina, rinomina; anche più file insieme. */
public class FileActivity extends Activity {

    static final int CARICA = 21;
    String cartella = "/sdcard";
    TextView percorso;
    LinearLayout elenco, barra;
    ScrollView scorri;
    Button bSeleziona;
    int scorriDa;
    boolean caricato;

    // più file insieme
    boolean selezione;
    final LinkedHashMap<String, Adb.Voce> scelti = new LinkedHashMap<String, Adb.Voce>(); // percorso -> file
    ArrayList<Adb.Voce> ultimi = new ArrayList<Adb.Voce>();

    // copia / sposta: restano in memoria mentre si cambia cartella
    static ArrayList<String> appunti = new ArrayList<String>();
    static boolean appuntiSposta;
    static String appuntiDa = ""; // dispositivo da cui vengono

    final Runnable ascolto = new Runnable() {
        @Override public void run() { if (!caricato && Cube.collegata()) carica(); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.schermata(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(Stile.SFONDO);
        cartella = Cube.pref(this).getString("cartella", "/sdcard");
        scorriDa = Cube.pref(this).getInt("scorriFile", 0);
        LinearLayout testa = Stile.testata(this, "\ueaad " + L.t("File"));
        bSeleziona = Stile.bottone(this, L.t("Seleziona"), Stile.GRIGIO, new View.OnClickListener() {
            @Override public void onClick(View v) { selezione(!selezione); }
        });
        testa.addView(bSeleziona);
        l.addView(testa);
        percorso = Stile.testo(this, cartella, 16, Stile.TESTO2, false);
        percorso.setPadding(Stile.dp(this, 14), 0, Stile.dp(this, 14), Stile.dp(this, 4));
        l.addView(percorso);
        l.addView(Stile.riga(this,
                Stile.bottone(this, "\uea25 " + L.t("Su"), Stile.GRIGIO, new View.OnClickListener() {
                    @Override public void onClick(View v) { su(); }
                }),
                Stile.bottone(this, "\ueaab " + L.t("Cartella"), Stile.BLU, new View.OnClickListener() {
                    @Override public void onClick(View v) { nuovaCartella(); }
                }),
                Stile.bottone(this, "\ueb47 " + L.t("Carica"), Stile.VERDE, new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("*/*");
                        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                        startActivityForResult(i, CARICA);
                    }
                })));
        l.addView(Stile.riga(this,
                Stile.bottone(this, "\ueac1 " + L.t("Memoria"), Stile.GRIGIO, vai("/sdcard")),
                Stile.bottone(this, "\uea96 Download", Stile.GRIGIO, vai("/sdcard/Download")),
                Stile.bottone(this, "\uf00c USB", Stile.GRIGIO, vai("/storage"))));
        ScrollView sc = new ScrollView(this);
        scorri = sc;
        elenco = new LinearLayout(this);
        elenco.setOrientation(LinearLayout.VERTICAL);
        elenco.setPadding(Stile.dp(this, 8), 0, Stile.dp(this, 8), Stile.dp(this, 30));
        sc.addView(elenco);
        l.addView(sc, Stile.lp(-1, 0, 1));
        barra = new LinearLayout(this);
        barra.setOrientation(LinearLayout.VERTICAL);
        barra.setPadding(Stile.dp(this, 8), Stile.dp(this, 6), Stile.dp(this, 8), Stile.dp(this, 8));
        barra.setBackgroundColor(Stile.RIQUADRO);
        barra.setVisibility(View.GONE);
        l.addView(barra);
        setContentView(l);
        Cube.ascoltatori.add(ascolto);
        aggiornaBarra();
        percorso.setText("\ufaf7 " + cartella);
        if (Cube.collegata()) carica();
        else elenco.addView(Stile.testo(this, "\uef93 " + L.t("Mi collego…"), 18, Stile.TESTO2, false));
    }

    @Override
    protected void onPause() {
        Cube.pref(this).edit().putString("cartella", cartella)
                .putInt("scorriFile", scorriDa > 0 ? scorriDa : scorri.getScrollY()).apply();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        Cube.ascoltatori.remove(ascolto);
        super.onDestroy();
    }

    // ---------- più file insieme ----------

    void selezione(boolean si) {
        selezione = si;
        scelti.clear();
        ridisegna();
        aggiornaBarra();
    }

    void ridisegna() {
        final int y = scorri.getScrollY();
        mostra(ultimi);
        scorri.post(new Runnable() { @Override public void run() { scorri.scrollTo(0, y); } });
    }

    View azione(String icona, String scritta, View.OnClickListener az) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(android.view.Gravity.CENTER);
        c.setPadding(0, Stile.dp(this, 9), 0, Stile.dp(this, 9));
        Stile.sfondo(c, Stile.ARANCIO, 14);
        TextView i = Stile.testo(this, icona, 24, Stile.ARANCIO, false), t = Stile.testo(this, scritta, 15, Stile.TESTO, true);
        i.setGravity(android.view.Gravity.CENTER);
        t.setGravity(android.view.Gravity.CENTER);
        c.addView(i);
        Stile.adatta(t, (Stile.largoSchermo(this) - Stile.dp(this, 48)) / 4, false);
        c.addView(t);
        c.setOnClickListener(az);
        return c;
    }

    /** barra in basso: cosa fare con i file scelti, oppure "Incolla qui" */
    void aggiornaBarra() {
        barra.removeAllViews();
        bSeleziona.setText(selezione ? L.t("Annulla") : L.t("Seleziona"));
        if (selezione) {
            int n = scelti.size();
            barra.addView(Stile.testo(this, n == 0 ? L.t("Tocca i file da scegliere") : n == 1 ? L.t("1 scelto") : L.t("{0} scelti", n), 17, Stile.TESTO, true));
            LinearLayout r = new LinearLayout(this);
            r.addView(azione(COPIA, L.t("Copia"), new View.OnClickListener() {
                @Override public void onClick(View v) { if (qualcuno()) prendi(new ArrayList<String>(scelti.keySet()), false); }
            }), Stile.margini(this, 0, -2, 1, 3));
            r.addView(azione(SPOSTA, L.t("Sposta"), new View.OnClickListener() {
                @Override public void onClick(View v) { if (qualcuno()) prendi(new ArrayList<String>(scelti.keySet()), true); }
            }), Stile.margini(this, 0, -2, 1, 3));
            r.addView(azione("\uea96", L.t("Scarica"), new View.OnClickListener() {
                @Override public void onClick(View v) { if (qualcuno()) scaricaScelti(); }
            }), Stile.margini(this, 0, -2, 1, 3));
            r.addView(azione("\ueb41", L.t("Elimina"), new View.OnClickListener() {
                @Override public void onClick(View v) { if (qualcuno()) eliminaScelti(); }
            }), Stile.margini(this, 0, -2, 1, 3));
            barra.addView(r);
            barra.setVisibility(View.VISIBLE);
        } else if (!appunti.isEmpty()) {
            String cosa = appunti.size() == 1 ? nomeDi(appunti.get(0)) : L.t("{0} elementi", appunti.size());
            TextView t = Stile.testo(this, (appuntiSposta ? L.t("Da spostare: {0}", cosa) : L.t("Da copiare: {0}", cosa)) + "\n" + L.t("Apri la cartella giusta e tocca Incolla qui"), 16, Stile.TESTO, false);
            barra.addView(t);
            Button inc = Stile.bottone(this, L.t("Incolla qui"), Stile.ARANCIO, new View.OnClickListener() {
                @Override public void onClick(View v) { incolla(); }
            });
            Stile.principale(inc, true);
            barra.addView(Stile.riga(this, inc, Stile.bottone(this, L.t("Annulla"), Stile.GRIGIO, new View.OnClickListener() {
                @Override public void onClick(View v) { appunti = new ArrayList<String>(); aggiornaBarra(); }
            })));
            barra.setVisibility(View.VISIBLE);
        } else barra.setVisibility(View.GONE);
    }

    static final String COPIA = "\ueaa4", SPOSTA = "\uea61", TV = "\uea8d", SCEGLI = "\uea67";

    boolean qualcuno() {
        if (!scelti.isEmpty()) return true;
        Stile.avviso(this, L.t("Prima tocca i file da scegliere"));
        return false;
    }

    static String nomeDi(String p) { return p.substring(p.lastIndexOf('/') + 1); }

    /** cartelle importanti: non si spostano, non si rinominano, non si eliminano */
    static boolean protetta(String p) {
        if (p.startsWith("/storage/emulated/0/")) p = "/sdcard/" + p.substring("/storage/emulated/0/".length());
        if (p.startsWith("/storage/self/primary/")) p = "/sdcard/" + p.substring("/storage/self/primary/".length());
        if (p.equals("/sdcard/Android") || p.equals("/sdcard/Android/data") || p.equals("/sdcard/Android/obb")) return true;
        if (p.startsWith("/sdcard/") || p.startsWith("/data/local/tmp/")) return false;
        if (p.startsWith("/storage/emulated") || p.startsWith("/storage/self")) return true;
        // chiavetta USB: /storage/NOME/qualcosa
        return !(p.startsWith("/storage/") && p.indexOf('/', "/storage/".length()) > 0);
    }

    boolean liberi(java.util.Collection<String> l) {
        for (String p : l) if (protetta(p)) {
            Stile.avviso(this, L.t("{0} è una cartella di sistema: non si può toccare", nomeDi(p)));
            return false;
        }
        return true;
    }

    static String dispositivo(android.content.Context c) {
        Dispositivi.D d = Dispositivi.attuale(c);
        return d == null ? "" : d.chiave();
    }

    void prendi(ArrayList<String> l, boolean sposta) {
        if (sposta && !liberi(l)) return;
        appunti = l;
        appuntiSposta = sposta;
        appuntiDa = dispositivo(this);
        if (selezione) selezione(false); else aggiornaBarra();
    }

    /** nome libero nella cartella: "film.mp4", "film (2).mp4"… così non si copre mai un file */
    static String libero(Adb a, String cart, String nome) throws Exception {
        int punto = nome.lastIndexOf('.');
        String base = punto > 0 ? nome.substring(0, punto) : nome, est = punto > 0 ? nome.substring(punto) : "";
        for (int k = 1; k < 1000; k++) {
            String p = (cart.equals("/") ? "" : cart) + "/" + (k == 1 ? nome : base + " (" + k + ")" + est);
            if (!a.shell("[ -e " + Cube.q(p) + " ] && echo @SI").contains("@SI")) return p;
        }
        throw new Exception(L.t("troppi file con lo stesso nome"));
    }

    void incolla() {
        if (!appuntiDa.equals(dispositivo(this))) {
            Stile.avviso(this, L.t("Quei file sono su un altro dispositivo: prima scaricali sul telefono, poi caricali qui"));
            return;
        }
        final ArrayList<String> l = appunti;
        final boolean sposta = appuntiSposta;
        final String dest = cartella;
        for (String p : l) if (dest.equals(p) || dest.startsWith(p + "/")) {
            Stile.avviso(this, L.t("Non puoi mettere una cartella dentro se stessa"));
            return;
        }
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setTitle(sposta ? L.t("Sposto") : L.t("Copio"));
        pd.setMessage("…");
        pd.setCancelable(false);
        pd.show();
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception {
                int fatti = 0, k = 0;
                String problema = "";
                for (final String p : l) {
                    final int q = ++k;
                    Cube.ui.post(new Runnable() { @Override public void run() { pd.setMessage(L.t("{0} di {1}", q, l.size()) + ": " + nomeDi(p)); } });
                    if (sposta && p.substring(0, p.lastIndexOf('/')).equals(dest)) { problema = L.t("è già in questa cartella"); continue; }
                    String d = libero(a, dest, nomeDi(p));
                    String r = a.shell((sposta ? "mv " : "cp -r ") + Cube.q(p) + " " + Cube.q(d) + " 2>&1 && echo @FATTO");
                    if (r.contains("@FATTO")) { fatti++; continue; }
                    problema = spiegaFile(r);
                    if (!sposta) a.shell("rm -rf " + Cube.q(d)); // toglie la copia lasciata a metà
                }
                return fatti == l.size() ? (sposta ? L.t("Spostati: {0}", fatti) : L.t("Copiati: {0}", fatti))
                        : L.t("Riusciti {0} di {1}. Problema: {2}", fatti, l.size(), problema);
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) { chiudi(pd); appunti = new ArrayList<String>(); aggiornaBarra(); Stile.avviso(FileActivity.this, r); carica(); }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(FileActivity.this, L.t("Errore: {0}", e)); carica(); }
        });
    }

    static String spiegaFile(String r) {
        if (r.contains("No space")) return L.t("spazio finito");
        if (r.contains("Permission denied") || r.contains("Read-only")) return L.t("qui non si può scrivere");
        if (r.contains("No such file")) return L.t("il file non c'è più");
        return r.trim();
    }

    void chiudi(ProgressDialog pd) { try { pd.dismiss(); } catch (Exception ignored) { } }

    void eliminaScelti() {
        final ArrayList<String> l = new ArrayList<String>(scelti.keySet());
        if (!liberi(l)) return;
        Stile.conferma(this, L.t("Eliminare {0}? Non si può tornare indietro.", l.size() == 1 ? nomeDi(l.get(0)) : L.t("{0} elementi", l.size())), L.t("Elimina"), new Runnable() {
            @Override public void run() {
                selezione(false);
                Cube.fai(new Cube.Lavoro<String>() {
                    @Override public String fai(Adb a) throws Exception {
                        int n = 0;
                        String problema = "";
                        for (String p : l) {
                            String r = a.shell("rm -rf " + Cube.q(p) + " 2>&1 && echo @FATTO");
                            if (r.contains("@FATTO")) n++; else problema = spiegaFile(r);
                        }
                        return n == l.size() ? L.t("Eliminati: {0}", n) : L.t("Riusciti {0} di {1}. Problema: {2}", n, l.size(), problema);
                    }
                }, new Cube.Risultato<String>() {
                    @Override public void ok(String r) { Stile.avviso(FileActivity.this, r); carica(); }
                    @Override public void errore(String e) { Stile.avviso(FileActivity.this, L.t("Errore: {0}", e)); carica(); }
                });
            }
        });
    }

    void scaricaScelti() {
        LinkedHashMap<String, Adb.Voce> l = new LinkedHashMap<String, Adb.Voce>();
        int cartelle = 0;
        for (java.util.Map.Entry<String, Adb.Voce> e : scelti.entrySet()) if (e.getValue().cartella() || e.getValue().collegamento()) cartelle++; else l.put(e.getKey(), e.getValue());
        if (l.isEmpty()) { Stile.avviso(this, L.t("Le cartelle intere non si scaricano: entra e scegli i file")); return; }
        selezione(false);
        scarica(l, cartelle);
    }

    void apriSullaTv(final String p) {
        String est = p.contains(".") ? p.substring(p.lastIndexOf('.') + 1).toLowerCase() : "";
        String m = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(est);
        if (est.equals("mkv")) m = "video/x-matroska";
        if (est.equals("ts")) m = "video/mp2t";
        final String mime = m == null ? "*/*" : m;
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception {
                String vero = p.startsWith("/sdcard/") ? "/storage/emulated/0/" + p.substring(8) : p;
                return a.shell("am start -a android.intent.action.VIEW -d " + Cube.q("file://" + Uri.encode(vero, "/")) + " -t " + Cube.q(mime) + " 2>&1");
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                Stile.avviso(FileActivity.this, r.contains("Error") || r.contains("Exception")
                        ? L.t("Sulla TV non c'è un'app che apre questo file") : L.t("Aperto: guarda la TV"));
            }
            @Override public void errore(String e) { Stile.avviso(FileActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    View.OnClickListener vai(final String c) {
        return new View.OnClickListener() { @Override public void onClick(View v) { vaiA(c); } };
    }

    void vaiA(String c) {
        cartella = c;
        scorriDa = 0;
        scorri.scrollTo(0, 0);
        if (selezione) { selezione = false; scelti.clear(); aggiornaBarra(); }
        carica();
    }

    @Override
    public void onBackPressed() {
        if (selezione) { selezione(false); return; }
        if (!cartella.equals("/sdcard") && cartella.lastIndexOf('/') > 0) su(); else super.onBackPressed();
    }

    void su() {
        int i = cartella.lastIndexOf('/');
        vaiA(i <= 0 ? "/" : cartella.substring(0, i));
    }

    String dentro(String nome) { return cartella.equals("/") ? "/" + nome : cartella + "/" + nome; }

    void carica() {
        caricato = true;
        final String c = cartella;
        final int y = scorriDa > 0 ? scorriDa : scorri.getScrollY();
        scorriDa = y;
        percorso.setText("\ufaf7 " + c);
        elenco.removeAllViews();
        elenco.addView(Stile.testo(this, "\uef93 " + L.t("Leggo…"), 18, Stile.TESTO2, false));
        Cube.fai(new Cube.Lavoro<ArrayList<Adb.Voce>>() {
            @Override public ArrayList<Adb.Voce> fai(Adb a) throws Exception { return a.elenco(c); }
        }, new Cube.Risultato<ArrayList<Adb.Voce>>() {
            @Override public void ok(ArrayList<Adb.Voce> v) {
                if (!c.equals(cartella)) return; // intanto ha cambiato cartella
                ultimi = v;
                mostra(v);
                scorriDa = 0;
                scorri.post(new Runnable() { @Override public void run() { scorri.scrollTo(0, y); } });
            }
            @Override public void errore(String e) {
                if (!c.equals(cartella)) return;
                caricato = false; // appena torna la linea rilegge da solo
                elenco.removeAllViews();
                elenco.addView(Stile.testo(FileActivity.this, L.t("Errore: {0}", e), 18, Stile.ROSSO, false));
            }
        });
    }

    void mostra(ArrayList<Adb.Voce> v) {
        elenco.removeAllViews();
        Collections.sort(v, new Comparator<Adb.Voce>() {
            @Override public int compare(Adb.Voce a, Adb.Voce b) {
                boolean ca = a.cartella() || a.collegamento(), cb = b.cartella() || b.collegamento();
                if (ca != cb) return ca ? -1 : 1;
                return a.nome.compareToIgnoreCase(b.nome);
            }
        });
        if (v.isEmpty()) elenco.addView(Stile.testo(this, L.t("Cartella vuota (o senza permesso di lettura)."), 18, Stile.TESTO2, false));
        java.text.DateFormat df = java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT, L.locale());
        for (final Adb.Voce x : v) {
            final boolean cart = x.cartella() || x.collegamento();
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            int p = Stile.dp(this, 14);
            r.setPadding(p, p, p, p);
            final String perc = dentro(x.nome);
            final boolean scelto = scelti.containsKey(perc);
            Stile.sfondo(r, scelto ? Stile.ARANCIO : Stile.RIQUADRO, 16);
            r.addView(Stile.testo(this, (scelto ? SCEGLI + " " : "") + (cart ? "\ueaad " : icona(x.nome)) + x.nome, 19, scelto ? Stile.ARANCIO2 : Stile.TESTO, true));
            r.addView(Stile.testo(this, (cart ? "" : Stile.misura(x.dim) + " · ") + df.format(new java.util.Date(x.ora * 1000)), 14, Stile.TESTO2, false));
            r.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View w) {
                    if (selezione) {
                        if (scelti.remove(perc) == null) scelti.put(perc, x);
                        ridisegna();
                        aggiornaBarra();
                    } else if (cart) vaiA(perc); else azioni(x);
                }
            });
            r.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View w) { if (!selezione) azioni(x); return true; }
            });
            elenco.addView(r, Stile.margini(this, -1, -2, 0, 4));
        }
    }

    static String icona(String n) {
        String s = n.toLowerCase();
        if (s.endsWith(".apk")) return "\ueaff ";
        if (s.matches(".*\\.(jpg|jpeg|png|gif|webp|bmp)$")) return "\ueb0a ";
        if (s.matches(".*\\.(mp4|mkv|avi|mov|webm|ts)$")) return "\ueafa ";
        if (s.matches(".*\\.(mp3|m4a|aac|flac|wav|ogg)$")) return "\ueafc ";
        if (s.matches(".*\\.(zip|rar|7z|gz|tar)$")) return "\ued4e ";
        return "\ueaa4 ";
    }

    void azioni(final Adb.Voce x) {
        final String p = dentro(x.nome);
        boolean apk = x.nome.toLowerCase().endsWith(".apk");
        final ArrayList<String> voci = new ArrayList<String>();
        if (!x.cartella() && !x.collegamento()) {
            if (!apk) voci.add(TV + " " + L.t("Apri sulla TV"));
            voci.add("\uea96 " + L.t("Scarica sul telefono"));
        }
        if (apk) voci.add("\ueaff " + L.t("Installa sulla Cube"));
        voci.add(COPIA + " " + L.t("Copia"));
        voci.add(SPOSTA + " " + L.t("Sposta"));
        voci.add("\ueb04 " + L.t("Rinomina"));
        voci.add("\ueb41 " + L.t("Elimina"));
        Stile.dialogo(this, x.nome).setItems(voci.toArray(new String[0]), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String v = voci.get(w);
                ArrayList<String> uno = new ArrayList<String>();
                uno.add(p);
                if (v.startsWith(TV)) apriSullaTv(p);
                else if (v.startsWith(COPIA)) prendi(uno, false);
                else if (v.startsWith(SPOSTA)) prendi(uno, true);
                else if (v.startsWith("\uea96")) {
                    LinkedHashMap<String, Adb.Voce> l = new LinkedHashMap<String, Adb.Voce>();
                    l.put(p, x);
                    scarica(l, 0);
                } else if (v.startsWith("\ueaff")) {
                    // dalla cartella normale Android spesso rifiuta: prima si copia in quella di servizio
                    Stile.avviso(FileActivity.this, L.t("Installo… (può volerci un minuto)"));
                    String t = "/data/local/tmp/ctools_installa.apk";
                    comando("cp " + Cube.q(p) + " " + t + " && pm install -r -g " + t + "; rm -f " + t, L.t("Installata"));
                } else if (v.startsWith("\ueb04")) { if (liberi(uno)) rinomina(p, x.nome); }
                else if (v.startsWith("\ueb41")) { if (liberi(uno)) Stile.conferma(FileActivity.this, L.t("Eliminare {0}?", x.nome), L.t("Elimina"), new Runnable() {
                    @Override public void run() { comando("rm -rf " + Cube.q(p), L.t("Eliminato")); }
                }); }
            }
        }).setNegativeButton(L.t("Chiudi"), null).show();
    }

    void comando(final String c, final String ok) {
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception { return a.shell("( " + c + " ) 2>&1").trim(); }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                Stile.avviso(FileActivity.this, r.length() == 0 || r.contains("Success") ? ok : r);
                carica();
            }
            @Override public void errore(String e) { Stile.avviso(FileActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    void rinomina(final String p, String nome) {
        final EditText e = Stile.campo(this, L.t("Nuovo nome"));
        e.setText(nome);
        FrameLayout f = new FrameLayout(this);
        int pd = Stile.dp(this, 18);
        f.setPadding(pd, pd, pd, 0);
        f.addView(e);
        Stile.dialogo(this, L.t("Rinomina")).setView(f).setPositiveButton(L.t("Rinomina"), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String n = e.getText().toString().trim();
                if (n.length() > 0) comando("if [ -e " + Cube.q(dentro(n)) + " ]; then echo " + Cube.q(L.t("C'è già un file con questo nome")) + "; else mv " + Cube.q(p) + " " + Cube.q(dentro(n)) + "; fi", L.t("Rinominato"));
            }
        }).setNegativeButton(L.t("Annulla"), null).show();
    }

    void nuovaCartella() {
        final EditText e = Stile.campo(this, L.t("Nome della cartella"));
        FrameLayout f = new FrameLayout(this);
        int pd = Stile.dp(this, 18);
        f.setPadding(pd, pd, pd, 0);
        f.addView(e);
        Stile.dialogo(this, L.t("Nuova cartella")).setView(f).setPositiveButton(L.t("Crea"), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String n = e.getText().toString().trim();
                if (n.length() > 0) comando("mkdir -p " + Cube.q(dentro(n)), L.t("Cartella creata"));
            }
        }).setNegativeButton(L.t("Annulla"), null).show();
    }

    void scarica(final LinkedHashMap<String, Adb.Voce> l, final int cartelleSaltate) {
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setTitle(L.t("Scarico sul telefono"));
        pd.setMessage("…");
        pd.setCancelable(false);
        pd.show();
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(final Adb a) throws Exception {
                int k = 0;
                String dove = "";
                for (final java.util.Map.Entry<String, Adb.Voce> e : l.entrySet()) {
                    final Adb.Voce x = e.getValue();
                    final String testa = l.size() == 1 ? x.nome : L.t("{0} di {1}", ++k, l.size()) + ": " + x.nome;
                    String mime = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                            x.nome.contains(".") ? x.nome.substring(x.nome.lastIndexOf('.') + 1).toLowerCase() : "");
                    if (mime == null) mime = "application/octet-stream";
                    dove = Salva.salva(FileActivity.this, x.nome, mime, "Download", new Salva.Scrittore() {
                        @Override public void scrivi(OutputStream o) throws Exception {
                            a.ricevi(e.getKey(), o, new Adb.Avanzamento() {
                                @Override public void fatto(final long b) {
                                    Cube.ui.post(new Runnable() { @Override public void run() {
                                        pd.setMessage(testa + "\n" + (x.dim > 0 ? (b * 100 / x.dim) + "%" : Stile.misura(b)));
                                    } });
                                }
                            });
                        }
                    });
                }
                return (l.size() == 1 ? L.t("Salvato in {0}", dove) : L.t("{0} file salvati in Download/Ctools", l.size()))
                        + (cartelleSaltate > 0 ? ". " + L.t("Le cartelle intere non si scaricano: entra e scegli i file") : "");
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) { chiudi(pd); Stile.avviso(FileActivity.this, r); }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(FileActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != CARICA || res != RESULT_OK || data == null) return;
        final ArrayList<Uri> uri = new ArrayList<Uri>();
        if (data.getClipData() != null) for (int i = 0; i < data.getClipData().getItemCount(); i++) uri.add(data.getClipData().getItemAt(i).getUri());
        else if (data.getData() != null) uri.add(data.getData());
        if (uri.isEmpty()) return;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setTitle(L.t("Carico sulla Cube"));
        pd.setMessage("…");
        pd.setCancelable(false);
        pd.show();
        final String dest = cartella;
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception {
                int n = 0;
                for (Uri u : uri) {
                    final String nome = nomeUri(u);
                    final long tot = MainActivity.dimensioneUri(FileActivity.this, u);
                    final int k = ++n;
                    InputStream in = getContentResolver().openInputStream(u);
                    try {
                        a.invia(in, (dest.equals("/") ? "" : dest) + "/" + nome, new Adb.Avanzamento() {
                            @Override public void fatto(final long b) {
                                Cube.ui.post(new Runnable() { @Override public void run() {
                                    pd.setMessage(L.t("{0} di {1}", k, uri.size()) + ": " + nome + "\n" + (tot > 0 ? (b * 100 / tot) + "%" : Stile.misura(b)));
                                } });
                            }
                        });
                    } finally { in.close(); }
                }
                return L.t("File caricati: {0}", n);
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) { pd.dismiss(); Stile.avviso(FileActivity.this, r); carica(); }
            @Override public void errore(String e) { pd.dismiss(); Stile.avviso(FileActivity.this, L.t("Errore: {0}", e)); carica(); }
        });
    }

    String nomeUri(Uri u) {
        try {
            android.database.Cursor c = getContentResolver().query(u, new String[]{"_display_name"}, null, null, null);
            if (c != null) {
                String n = c.moveToFirst() ? c.getString(0) : null;
                c.close();
                if (n != null) return n.replace("/", "_");
            }
        } catch (Exception ignored) { }
        return "file_" + System.currentTimeMillis();
    }
}
