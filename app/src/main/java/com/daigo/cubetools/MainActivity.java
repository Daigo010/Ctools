// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;

public class MainActivity extends Activity {

    static final int SCEGLI_APK = 11;

    LinearLayout radice, barraCube;
    FrameLayout contenuto;
    TextView statoCube;
    Button pulsanteCollega;
    LinearLayout[] schede = new LinearLayout[4];
    View[] pagine = new View[4];
    int schedaAttiva = 0;
    Runnable ascolto;

    // pagina App
    LinearLayout elencoApp;
    EditText cercaApp;
    int filtroApp = 0; // 0 installate da te, 1 di sistema, 2 disattivate, 3 aperte, 4 più pesanti
    ArrayList<String> appTerze = new ArrayList<String>(), appSistema = new ArrayList<String>();
    HashSet<String> appDisattivate = new HashSet<String>(), appAperte = new HashSet<String>();
    HashMap<String, Long> dimensioni = new HashMap<String, Long>();
    Button[] filtri = new Button[5];

    // pagina Shell
    EditText campoShell;
    TextView uscitaShell;
    ScrollView scorriShell;

    // pagina Info
    TextView infoTesto;
    ProgressBar barraCpu, barraRam, barraDisco;
    TextView etCpu, etRam, etDisco, etRete;
    long cpuTot0, cpuIdle0, reteRx0, reteTx0, reteOra0;
    boolean infoInCorso;

    // registrazione schermo
    static volatile Adb.Flusso registrazione;
    LinearLayout pulsanteRegistra;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.schermata(this);
        radice = new LinearLayout(this);
        radice.setOrientation(LinearLayout.VERTICAL);
        radice.setBackgroundColor(Stile.SFONDO);

        // ----- intestazione: logo tondo + C TOOLS -----
        LinearLayout testa = new LinearLayout(this);
        testa.setGravity(Gravity.CENTER_VERTICAL);
        testa.setPadding(Stile.dp(this, 14), Stile.dp(this, 12), Stile.dp(this, 14), Stile.dp(this, 2));
        TextView logo = Stile.testo(this, "\ueb40", 26, Stile.ARANCIO, false);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(Stile.bordato(this, Stile.SFONDO, Stile.ARANCIO, 30));
        testa.addView(logo, new LinearLayout.LayoutParams(Stile.dp(this, 54), Stile.dp(this, 54)));
        LinearLayout nomi0 = new LinearLayout(this);
        nomi0.setOrientation(LinearLayout.VERTICAL);
        nomi0.setPadding(Stile.dp(this, 12), 0, 0, 0);
        TextView nome = new TextView(this);
        android.text.SpannableString ns = new android.text.SpannableString("CTOOLS");
        ns.setSpan(new android.text.style.ForegroundColorSpan(Stile.ARANCIO), 1, 6, 0);
        nome.setText(ns);
        nome.setTextSize(30);
        nome.setTextColor(Stile.TESTO);
        nome.setTypeface(Typeface.DEFAULT_BOLD);
        nome.setLetterSpacing(0.06f);
        nomi0.addView(nome);
        TextView sotto = Stile.testo(this, L.t("Cube · App · File · Shell"), 15, Stile.TESTO2, false);
        Stile.adatta(sotto, Stile.largoSchermo(this) - Stile.dp(this, 160), true);
        nomi0.addView(sotto);
        testa.addView(nomi0, Stile.lp(0, -2, 1));
        // ingranaggio: lingua e grafica
        Button opzioni = Stile.bottone(this, "\ueb20", Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.opzioni(MainActivity.this); } });
        opzioni.setTextSize(26);
        opzioni.setPadding(0, 0, 0, 0);
        opzioni.setMinWidth(0);
        opzioni.setMinimumWidth(0);
        opzioni.setContentDescription(L.t("Opzioni"));
        testa.addView(opzioni, new LinearLayout.LayoutParams(Stile.dp(this, 56), Stile.dp(this, 56)));
        radice.addView(testa);

        // ----- barra della Cube in alto -----
        barraCube = new LinearLayout(this);
        barraCube.setOrientation(LinearLayout.HORIZONTAL);
        barraCube.setGravity(Gravity.CENTER_VERTICAL);
        int p = Stile.dp(this, 12);
        barraCube.setPadding(p, p, p, p);
        barraCube.setBackground(Stile.bordato(this, Stile.SFONDO, Stile.ARANCIO, 18));
        statoCube = Stile.testo(this, L.t("Cube non collegata"), 18, Stile.TESTO, true);
        statoCube.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finestraDispositivi(); } });
        barraCube.addView(statoCube, Stile.lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        pulsanteCollega = Stile.bottone(this, L.t("Collega"), Stile.VERDE, new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Cube.collegata() || Cube.ricollego) Cube.scollega(); else finestraDispositivi();
            }
        });
        barraCube.addView(pulsanteCollega);
        radice.addView(barraCube, Stile.margini(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 8));

        // ----- contenuto + telecomando fisso -----
        FrameLayout centro = new FrameLayout(this);
        contenuto = new FrameLayout(this);
        centro.addView(contenuto, new FrameLayout.LayoutParams(-1, -1));
        pagine[0] = paginaStrumenti();
        pagine[1] = paginaApp();
        pagine[2] = paginaShell();
        pagine[3] = paginaInfo();
        for (View v : pagine) { contenuto.addView(v, new FrameLayout.LayoutParams(-1, -1)); v.setVisibility(View.GONE); }

        radice.addView(centro, Stile.lp(-1, 0, 1));

        // ----- schede in basso -----
        LinearLayout basso = new LinearLayout(this);
        basso.setOrientation(LinearLayout.HORIZONTAL);
        basso.setBackground(Stile.bordato(this, Stile.SFONDO, Stile.BORDO, 18));
        basso.setPadding(Stile.dp(this, 4), Stile.dp(this, 4), Stile.dp(this, 4), Stile.dp(this, 4));
        String[][] nomi = {{"\ueb40", L.t("Strumenti")}, {"\ueaff", L.t("App")}, {"\uebef", L.t("Shell")}, {"\ueac5", L.t("Info")}};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            LinearLayout s = new LinearLayout(this);
            s.setOrientation(LinearLayout.VERTICAL);
            s.setGravity(Gravity.CENTER);
            s.setPadding(0, Stile.dp(this, 6), 0, Stile.dp(this, 6));
            TextView ic = Stile.testo(this, nomi[i][0], 26, Stile.TESTO2, false);
            ic.setGravity(Gravity.CENTER);
            TextView sc = Stile.testo(this, nomi[i][1], 15, Stile.TESTO2, true);
            sc.setGravity(Gravity.CENTER);
            Stile.adatta(sc, (Stile.largoSchermo(this) - Stile.dp(this, 60)) / 4, false);
            s.addView(ic);
            s.addView(sc);
            s.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { mostra(k); } });
            schede[i] = s;
            basso.addView(s, Stile.margini(this, 0, -2, 1, 4));
        }
        radice.addView(basso, Stile.margini(this, -1, -2, 0, 8));
        setContentView(radice);
        rimettiCome();
        mostra(schedaAttiva);

        ascolto = new Runnable() {
            @Override public void run() {
                aggiornaStato();
                if (!Cube.collegata()) return;
                installaAttesi();
                if (schedaAttiva == 1 && appTerze.isEmpty()) caricaApp();
                if (schedaAttiva == 3) aggiornaInfo();
            }
        };
        Cube.ascoltatori.add(ascolto);
        aggiornaStato();

        if (Build.VERSION.SDK_INT < 29 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);

        String ultima = Cube.pref(this).getString("schermata", "");
        if (!Cube.collegata()) avvioAutomatico();
        if (b == null && !prendiApk(getIntent())) riapri(ultima);
    }

    // ================= APK CONDIVISO DA UN'ALTRA APP =================

    /** APK arrivati con Condividi o Apri con, in attesa che la Cube sia collegata */
    ArrayList<Uri> daInstallare;

    boolean prendiApk(Intent i) {
        String az = i == null ? null : i.getAction();
        ArrayList<Uri> l = new ArrayList<Uri>();
        if (Intent.ACTION_VIEW.equals(az)) l.add(i.getData());
        else if (Intent.ACTION_SEND.equals(az)) l.add((Uri) i.getParcelableExtra(Intent.EXTRA_STREAM));
        else if (Intent.ACTION_SEND_MULTIPLE.equals(az)) {
            ArrayList<Uri> m = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (m != null) l.addAll(m);
        } else return false;
        final ArrayList<Uri> buoni = new ArrayList<Uri>();
        StringBuilder nomi = new StringBuilder();
        for (Uri u : l) if (u != null && "content".equals(u.getScheme())) {
            String n = Strumenti.nomeUri(this, u);
            if (!n.toLowerCase(java.util.Locale.ROOT).endsWith(".apk") && !"application/vnd.android.package-archive".equals(getContentResolver().getType(u))) continue;
            buoni.add(u);
            nomi.append(nomi.length() > 0 ? "\n" : "").append(n);
        }
        if (buoni.isEmpty()) { Stile.avviso(this, L.t("Questo non è un APK")); return true; }
        Stile.dialogo(this, "\uf07b " + L.t("Installa sulla Cube")).setMessage(nomi).setPositiveButton(L.t("Installa sulla Cube"), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                daInstallare = buoni;
                if (Cube.collegata()) installaAttesi();
                else {
                    Stile.avviso(MainActivity.this, L.t("Mi collego alla Cube…"));
                    Cube.ui.postDelayed(new Runnable() { @Override public void run() {
                        if (daInstallare == null || isDestroyed()) return;
                        daInstallare = null;
                        Stile.dialogo(MainActivity.this, L.t("Non installata")).setMessage(L.t("La Cube non risponde. È accesa e sulla stessa rete?")).setPositiveButton("OK", null).show();
                    } }, 40000);
                }
            }
        }).setNegativeButton(L.t("Annulla"), null).show();
        return true;
    }

    void installaAttesi() {
        ArrayList<Uri> u = daInstallare;
        daInstallare = null;
        if (u != null) Strumenti.installa(this, u, new Runnable() { @Override public void run() { appTerze = new ArrayList<String>(); } });
    }

    // ================= RIAPRE DA DOVE ERI =================

    ScrollView scorriStrumenti, scorriApp;
    int scorriAppDa;

    /** scheda, filtro, ricerca e testo della Shell com'erano all'uscita */
    void rimettiCome() {
        android.content.SharedPreferences p = Cube.pref(this);
        schedaAttiva = Math.max(0, Math.min(3, p.getInt("scheda", 0)));
        filtroApp = Math.max(0, Math.min(4, p.getInt("filtro", 0)));
        scorriAppDa = p.getInt("scorriApp", 0);
        cercaApp.setText(p.getString("cerca", ""));
        campoShell.setText(p.getString("shell", ""));
        uscitaShell.setText(p.getString("uscita", ""));
        final int y = p.getInt("scorriStrumenti", 0);
        scorriStrumenti.post(new Runnable() { @Override public void run() { scorriStrumenti.scrollTo(0, y); } });
        scorriShell.post(new Runnable() { @Override public void run() { scorriShell.fullScroll(View.FOCUS_DOWN); } });
    }

    void riapri(String ultima) {
        Class<?>[] tutte = {FileActivity.class, CanaliActivity.class, SpecchioActivity.class, GamepadActivity.class, TelecomandoActivity.class, SchermoActivity.class};
        if (Dispositivi.attuale(this) == null) return;
        for (Class<?> c : tutte) if (c.getSimpleName().equals(ultima)) {
            startActivity(new Intent(this, c));
            overridePendingTransition(0, 0);
        }
    }

    boolean visibile;

    @Override
    protected void onPause() {
        visibile = false;
        Cube.ui.removeCallbacks(giroInfo);
        String u = uscitaShell.getText().toString();
        if (u.length() > 8000) u = u.substring(u.length() - 8000);
        Cube.pref(this).edit().putInt("scheda", schedaAttiva).putInt("filtro", filtroApp)
                .putInt("scorriApp", scorriAppDa > 0 ? scorriAppDa : scorriApp.getScrollY())
                .putInt("scorriStrumenti", scorriStrumenti.getScrollY())
                .putString("cerca", cercaApp.getText().toString())
                .putString("shell", campoShell.getText().toString()).putString("uscita", u).apply();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        Cube.ascoltatori.remove(ascolto);
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        visibile = true;
        aggiornaStato();
        if (schedaAttiva == 3) aggiornaInfo();
    }

    boolean serveCube() {
        if (Cube.collegata()) return true;
        if (Cube.voluto || Cube.occupato.get() > 0) {
            Cube.sveglia();
            Stile.avviso(this, L.t("Mi sto collegando… riprova tra un attimo"));
            return false;
        }
        Stile.avviso(this, L.t("Prima collega la Cube"));
        finestraDispositivi();
        return false;
    }

    void mostra(int k) {
        schedaAttiva = k;
        for (int i = 0; i < 4; i++) {
            pagine[i].setVisibility(i == k ? View.VISIBLE : View.GONE);
            if (i == k) Stile.pieno(schede[i], 14); else schede[i].setBackground(null);
            int col = i == k ? Stile.SFONDO : Stile.TESTO2;
            ((TextView) schede[i].getChildAt(0)).setTextColor(col);
            ((TextView) schede[i].getChildAt(1)).setTextColor(col);
            Stile.icone((TextView) schede[i].getChildAt(0), col);
            ((TextView) schede[i].getChildAt(0)).setText(((TextView) schede[i].getChildAt(0)).getText());
        }
        if (k == 1 && appTerze.isEmpty() && Cube.collegata()) caricaApp();
        if (k == 3) aggiornaInfo();
    }

    String nomeAttuale() {
        Dispositivi.D d = Dispositivi.attuale(this);
        return d == null ? "" : d.titolo();
    }

    void stato(String etichetta, int colEt, String riga) {
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder();
        b.append(etichetta);
        b.setSpan(new android.text.style.ForegroundColorSpan(colEt), 0, etichetta.length(), 0);
        b.setSpan(new android.text.style.RelativeSizeSpan(0.72f), 0, etichetta.length(), 0);
        b.append("\n").append(riga);
        statoCube.setText(b);
    }

    boolean nonTrovata;

    void aggiornaStato() {
        if (Cube.collegata()) {
            nonTrovata = false;
            stato(L.t("COLLEGATA"), Stile.ARANCIO2, nomeAttuale() + " \u00b7 " + Cube.ip);
            pulsanteCollega.setText("\uf00a " + L.t("Scollega"));
            Stile.principale(pulsanteCollega, false);
            return;
        }
        if (Cube.occupato.get() > 0) return; // la scritta la mette chi sta collegando
        if (Cube.ricollego) {
            stato(nonTrovata ? L.t("NON TROVATA") : L.t("MI RICOLLEGO…"), nonTrovata ? Stile.ROSSO : Stile.ARANCIO2,
                    nonTrovata ? L.t("{0}: spenta o Debug ADB disattivo. Riprovo da sola", nomeAttuale()) : nomeAttuale());
            pulsanteCollega.setText("\uf00a " + L.t("Ferma"));
            Stile.principale(pulsanteCollega, false);
        } else {
            stato(L.t("NON COLLEGATA"), Stile.ROSSO, L.t("Tocca Collega per iniziare"));
            pulsanteCollega.setText("\uf00a " + L.t("Collega"));
            Stile.principale(pulsanteCollega, true);
        }
    }

    // ================= COLLEGAMENTO =================

    AlertDialog attesaTv;

    /** elenco dei dispositivi: ne tocchi uno e ci passi */
    void finestraDispositivi() {
        final ArrayList<Dispositivi.D> l = Dispositivi.elenco(this);
        if (l.isEmpty()) { finestraCollega(); return; }
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Stile.dp(this, 14);
        c.setPadding(p, p, p, p);
        ScrollView sc = new ScrollView(this);
        sc.addView(c);
        final AlertDialog[] fin = {null};
        Dispositivi.D att = Dispositivi.attuale(this);
        for (final Dispositivi.D d : l) {
            final boolean attivo = Cube.collegata() && att != null && att.chiave().equals(d.chiave());
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            Button b = Stile.bottone(this, "\uea8d " + d.titolo() + "\n" + d.ip + (attivo ? " \u00b7 " + L.t("collegato") : ""), Stile.GRIGIO, new View.OnClickListener() {
                @Override public void onClick(View v) { fin[0].dismiss(); if (!attivo) passaA(d); }
            });
            b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            if (attivo) Stile.principale(b, true);
            r.addView(b, Stile.margini(this, 0, -2, 1, 4));
            Button m = Stile.bottone(this, "\ueb04", Stile.GRIGIO, new View.OnClickListener() {
                @Override public void onClick(View v) { fin[0].dismiss(); modificaDispositivo(d); }
            });
            r.addView(m, Stile.margini(this, Stile.dp(this, 58), -2, 0, 4));
            c.addView(r);
        }
        c.addView(Stile.bottone(this, "\ueb0b " + L.t("Aggiungi dispositivo"), Stile.ARANCIO, new View.OnClickListener() {
            @Override public void onClick(View v) { fin[0].dismiss(); finestraCollega(); }
        }), Stile.margini(this, -1, -2, 0, 4));
        fin[0] = Stile.dialogo(this, L.t("Dispositivi")).setView(sc).setNegativeButton(L.t("Chiudi"), null).show();
    }

    void passaA(final Dispositivi.D d) {
        Cube.scollega();
        svuotaApp();
        Dispositivi.scegli(this, d);
        avvioAutomatico();
    }

    void svuotaApp() {
        appTerze = new ArrayList<String>();
        appSistema = new ArrayList<String>();
        appDisattivate = new HashSet<String>();
        appAperte.clear();
        mostraApp();
        cpuTot0 = 0;
        reteOra0 = 0;
    }

    void modificaDispositivo(final Dispositivi.D d) {
        Stile.dialogo(this, d.titolo()).setItems(new String[]{"\ueb04 " + L.t("Cambia nome"), "\ueb41 " + L.t("Togli dall'elenco")}, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface x, int w) {
                if (w == 1) {
                    Stile.conferma(MainActivity.this, L.t("Togliere {0} dall'elenco?", d.titolo()), L.t("Togli"), new Runnable() {
                        @Override public void run() {
                            Dispositivi.D a = Dispositivi.attuale(MainActivity.this);
                            if (a != null && a.chiave().equals(d.chiave())) { Cube.scollega(); svuotaApp(); }
                            Dispositivi.togli(MainActivity.this, d.chiave());
                            aggiornaStato();
                        }
                    });
                    return;
                }
                final EditText e = Stile.campo(MainActivity.this, L.t("Nome"));
                e.setText(d.titolo());
                FrameLayout f = new FrameLayout(MainActivity.this);
                int p = Stile.dp(MainActivity.this, 18);
                f.setPadding(p, p, p, 0);
                f.addView(e);
                Stile.dialogo(MainActivity.this, L.t("Cambia nome")).setView(f).setPositiveButton(L.t("Salva"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface y, int k) {
                        String n = e.getText().toString().trim();
                        if (n.length() > 0) Dispositivi.rinomina(MainActivity.this, d.chiave(), n);
                        aggiornaStato();
                    }
                }).setNegativeButton(L.t("Annulla"), null).show();
            }
        }).setNegativeButton(L.t("Chiudi"), null).show();
    }

    void finestraCollega() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        int p = Stile.dp(this, 18);
        l.setPadding(p, p, p, p);
        l.addView(Stile.testo(this, L.t("Indirizzo del dispositivo. Sulla Fire TV: Impostazioni › La mia Fire TV › Informazioni › Rete."), 16, Stile.TESTO2, false));
        final EditText ip = Stile.campo(this, L.t("es. 192.168.1.20"));
        ip.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        l.addView(ip, Stile.margini(this, -1, -2, 0, 6));
        final TextView trovati = Stile.testo(this, "", 16, Stile.TESTO, false);
        final LinearLayout listaTrovati = new LinearLayout(this);
        listaTrovati.setOrientation(LinearLayout.VERTICAL);
        Button cerca = Stile.bottone(this, "\ueb1c " + L.t("Cerca sulla rete"), Stile.ARANCIO, null);
        l.addView(cerca, Stile.margini(this, -1, -2, 0, 6));
        l.addView(trovati);
        l.addView(listaTrovati);
        final AlertDialog d = Stile.dialogo(this, L.t("Collega un dispositivo"))
                .setView(l)
                .setPositiveButton(L.t("Collega"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface di, int w) {
                        String s = ip.getText().toString().trim();
                        if (s.length() > 0) collega(s);
                    }
                })
                .setNegativeButton(L.t("Chiudi"), null)
                .create();
        cerca.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                trovati.setText("\uef93 " + L.t("Cerco… (circa 10 secondi)"));
                listaTrovati.removeAllViews();
                Cube.cerca(new Cube.Risultato<ArrayList<String>>() {
                    @Override public void ok(ArrayList<String> r) {
                        if (r.isEmpty()) { trovati.setText(L.t("Nessun dispositivo con il Debug ADB attivo trovato.")); return; }
                        trovati.setText(L.t("Trovati (tocca per collegare):"));
                        for (final String h : r) {
                            String etichetta = L.t("Dispositivo {0}", h);
                            for (Dispositivi.D d : Dispositivi.elenco(MainActivity.this)) if (d.ip.equals(h)) etichetta = d.titolo() + " (" + h + ")";
                            Button b = Stile.bottone(MainActivity.this, "\uea8d " + etichetta, Stile.BLU, new View.OnClickListener() {
                                @Override public void onClick(View v) { d.dismiss(); collega(h); }
                            });
                            listaTrovati.addView(b, Stile.margini(MainActivity.this, -1, -2, 0, 4));
                        }
                    }
                    @Override public void errore(String e) { trovati.setText(e); }
                });
            }
        });
        d.show();
    }

    /** prova l'ultimo indirizzo del dispositivo scelto, se non va lo cerca sulla rete */
    void avvioAutomatico() {
        final Dispositivi.D d = Dispositivi.attuale(this);
        if (d != null && d.ip.length() > 0) collega(d.ip, d.serie, new Runnable() { @Override public void run() { ritrova(d); } });
        else ritrova(null);
    }

    void ritrova(final Dispositivi.D d) {
        stato(L.t("CERCO…"), Stile.ARANCIO2, d == null ? L.t("Sulla rete Wi-Fi di casa") : L.t("{0} sulla rete", d.titolo()));
        final int g = Cube.giro.get();
        Cube.cerca(new Cube.Risultato<ArrayList<String>>() {
            @Override public void ok(final ArrayList<String> trovati) {
                if (g != Cube.giro.get()) return;
                if (d == null) { // prima volta: nessun dispositivo salvato
                    if (trovati.size() == 1) collega(trovati.get(0));
                    else if (trovati.isEmpty()) stato(L.t("NON TROVATA"), Stile.ROSSO, L.t("Cube spenta o Debug ADB disattivo"));
                    else finestraCollega();
                    return;
                }
                if (trovati.isEmpty() || d.serie.length() == 0) { continuaDaSola(); return; }
                // il mio dispositivo: lo riconosco dal numero di serie
                Cube.occupato.incrementAndGet();
                new Thread(new Runnable() {
                    @Override public void run() {
                        String giusto = null;
                        for (String h : trovati) if (d.serie.equals(Cube.prova(MainActivity.this, h))) { giusto = h; break; }
                        final String t = giusto;
                        Cube.ui.post(new Runnable() {
                            @Override public void run() {
                                Cube.occupato.decrementAndGet();
                                if (g != Cube.giro.get()) return;
                                if (t != null) collega(t, d.serie, new Runnable() { @Override public void run() { continuaDaSola(); } });
                                else if (trovati.size() == 1 && Dispositivi.elenco(MainActivity.this).size() == 1) collega(trovati.get(0));
                                else continuaDaSola();
                            }
                        });
                    }
                }).start();
            }
            @Override public void errore(String e) {
                if (g != Cube.giro.get()) return;
                if (d == null) stato(L.t("NON COLLEGATA"), Stile.ROSSO, e); else continuaDaSola();
            }
        });
    }

    /** non trovata: la sentinella ci riprova ogni pochi secondi finché Ctools è aperta */
    void continuaDaSola() {
        nonTrovata = true;
        Cube.voluto = true;
        Cube.ricollego = true;
        Cube.sveglia();
        Cube.ui.postDelayed(new Runnable() { @Override public void run() { aggiornaStato(); } }, 100);
    }

    void collega(String indirizzo) { collega(indirizzo, "", null); }

    void collega(String indirizzo, String serie, final Runnable seFallisce) {
        stato(L.t("MI COLLEGO…"), Stile.ARANCIO2, indirizzo);
        Cube.collega(this, indirizzo, serie, new Runnable() {
            @Override public void run() {
                if (isFinishing()) return;
                attesaTv = Stile.dialogo(MainActivity.this, L.t("Guarda la TV"))
                        .setMessage(L.t("Sulla TV è comparso \"Consentire il debug USB?\".\n\nSeleziona \"Consenti sempre da questo computer\" e poi OK con il telecomando."))
                        .setPositiveButton("Ok", null).show();
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String nome) {
                if (attesaTv != null) attesaTv.dismiss();
                if (isFinishing()) return;
                aggiornaStato();
                svuotaApp();
                if (schedaAttiva == 1) caricaApp();
                if (schedaAttiva == 3) aggiornaInfo();
            }
            @Override public void errore(String e) {
                if (attesaTv != null) attesaTv.dismiss();
                if (isFinishing()) return;
                aggiornaStato();
                if (seFallisce != null) { seFallisce.run(); return; }
                Stile.dialogo(MainActivity.this, L.t("Non collegata")).setMessage(e)
                        .setPositiveButton(L.t("Riprova"), new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { finestraCollega(); }
                        }).setNegativeButton(L.t("Chiudi"), null).show();
            }
        });
    }

    // ================= STRUMENTI =================

    View paginaStrumenti() {
        ScrollView sc = new ScrollView(this);
        scorriStrumenti = sc;
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Stile.dp(this, 6), 0, Stile.dp(this, 6), Stile.dp(this, 20));
        pulsanteRegistra = Stile.pulsante(this, "\ued47", L.t("Registra schermo"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { registra(); } });
        titolo(l, L.t("Comanda la TV"));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\uf792", L.t("Telecomando"), Stile.ARANCIO, apri(TelecomandoActivity.class)),
                Stile.pulsante(this, "\uf1d2", L.t("Gamepad"), Stile.GRIGIO, apri(GamepadActivity.class))));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\ued18", L.t("Specchio schermo"), Stile.GRIGIO, apri(SpecchioActivity.class)),
                Stile.pulsante(this, "\uf089", L.t("Incolla testo"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { if (serveCube()) incollaTesto(MainActivity.this); } })));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\ueade", L.t("Apri un link"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.apriLink(MainActivity.this); } }),
                Stile.pulsante(this, "\uea8d", L.t("Canali"), Stile.GRIGIO, apri(CanaliActivity.class))));
        titolo(l, L.t("File e app"));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\ueaad", L.t("Gestore file"), Stile.ARANCIO, apri(FileActivity.class)),
                Stile.pulsante(this, "\uf07b", L.t("Installa un file APK"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { if (serveCube()) scegliApk(); } })));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\uf07b", L.t("Copia un'app dal telefono"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.installaDalTelefono(MainActivity.this); } }),
                Stile.pulsante(this, "\uea0b", L.t("Copia di riserva"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.copiaDiRiserva(MainActivity.this); } })));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\uf589", L.t("App più pesanti"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { filtroApp = 4; scorriAppDa = 0; mostraApp(); mostra(1); } }),
                Stile.pulsante(this, "\uef8e", L.t("Libera memoria"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { liberaMemoria(); } })));
        titolo(l, L.t("Pulizia"));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\ueb8b", L.t("Pulizia approfondita"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.puliziaApprofondita(MainActivity.this); } }),
                Stile.pulsante(this, "\uea2e", L.t("Pulizia guidata"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.puliziaGuidata(MainActivity.this); } })));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\ueb13", L.t("Rimetti app tolte"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.rimettiApp(MainActivity.this); } }),
                Stile.pulsante(this, "\uee41", L.t("Cancella cache"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { cancellaCache(); } })));
        titolo(l, L.t("Schermo"));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, SchermoActivity.ICONA, L.t("Posizione dello schermo"), Stile.ARANCIO, apri(SchermoActivity.class)),
                Stile.pulsante(this, "\uf2b1", L.t("Scritte sulla TV"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.scritte(MainActivity.this); } })));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\uea54", L.t("Screenshot"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { screenshot(); } }),
                pulsanteRegistra));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\uf6d7", L.t("Salvaschermo"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { if (!serveCube()) return; Cube.comando("am start -n com.android.systemui/.Somnambulator"); Stile.avviso(MainActivity.this, L.t("Salvaschermo avviato sulla TV")); } })));
        titolo(l, L.t("Accensione e rete"));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\ueb0d", L.t("Accensione"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { menuAlimentazione(); } }),
                Stile.pulsante(this, "\uf548", L.t("Timer sonno"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.timerSonno(MainActivity.this); } })));
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\ueaf8", L.t("Standby automatico"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.standby(MainActivity.this); } }),
                Stile.pulsante(this, "\ueb52", L.t("Prova Wi-Fi"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.provaWifi(MainActivity.this); } })));
        titolo(l, "Ctools");
        l.addView(Stile.riga(this,
                Stile.pulsante(this, "\uea8d", L.t("Dispositivi"), Stile.ARANCIO, new View.OnClickListener() { @Override public void onClick(View v) { finestraDispositivi(); } }),
                Stile.pulsante(this, "\ueac5", L.t("Guida"), Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { Strumenti.guidaAdb(MainActivity.this); } })));
        sc.addView(l);
        aggiornaRegistra();
        return sc;
    }

    void titolo(LinearLayout l, String s) {
        TextView t = Stile.testo(this, s, 17, Stile.ARANCIO2, true);
        t.setPadding(Stile.dp(this, 8), Stile.dp(this, 12), 0, Stile.dp(this, 2));
        l.addView(t);
    }

    View.OnClickListener apri(final Class<?> c) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { if (serveCube()) startActivity(new Intent(MainActivity.this, c)); }
        };
    }

    static void incollaTesto(final Activity a) {
        final EditText e = Stile.campo(a, L.t("Scrivi o incolla qui"));
        e.setSingleLine(false);
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) a.getSystemService(CLIPBOARD_SERVICE);
            if (cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(a);
                if (t != null) e.setText(t);
            }
        } catch (Exception ignored) { }
        FrameLayout f = new FrameLayout(a);
        int p = Stile.dp(a, 18);
        f.setPadding(p, p, p, 0);
        f.addView(e);
        Stile.dialogo(a, L.t("Testo da mandare alla TV"))
                .setMessage(L.t("Prima seleziona sulla TV la casella dove scrivere."))
                .setView(f)
                .setPositiveButton(L.t("Manda"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String t = e.getText().toString();
                        if (t.length() > 0) Cube.scriviTasti("input text " + Cube.testoInput(t) + "\n");
                    }
                })
                .setNegativeButton(L.t("Annulla"), null).show();
    }

    void screenshot() {
        if (!serveCube()) return;
        Stile.avviso(this, "\uea54 " + L.t("Scatto…"));
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception {
                final byte[] png = a.exec("screencap -p");
                if (png.length < 100) throw new Exception(L.t("la Cube non ha dato l'immagine"));
                return Salva.salva(MainActivity.this, "Cube_" + Salva.ora() + ".png", "image/png", "Pictures", new Salva.Scrittore() {
                    @Override public void scrivi(OutputStream o) throws Exception { o.write(png); }
                });
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String dove) { Stile.avviso(MainActivity.this, L.t("Salvato in {0}", dove)); }
            @Override public void errore(String e) { Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    void aggiornaRegistra() {
        if (pulsanteRegistra == null) return;
        TextView ic = (TextView) pulsanteRegistra.getChildAt(0), sc = (TextView) pulsanteRegistra.getChildAt(1);
        if (registrazione != null) {
            ic.setText("\ued4a");
            sc.setText(L.t("Ferma registrazione"));
            Stile.pieno(pulsanteRegistra, 18);
            Stile.colorePulsante(pulsanteRegistra, true);
        } else {
            ic.setText("\ued47");
            sc.setText(L.t("Registra schermo"));
            Stile.sfondo(pulsanteRegistra, Stile.GRIGIO, 18);
            Stile.colorePulsante(pulsanteRegistra, false);
        }
        ic.setText(ic.getText());
    }

    static final String FILE_REG = "/sdcard/cubetools_registrazione.mp4";

    void registra() {
        if (!serveCube()) return;
        if (registrazione == null) {
            Cube.fai(new Cube.Lavoro<Adb.Flusso>() {
                @Override public Adb.Flusso fai(Adb a) throws Exception {
                    a.shell("rm -f " + FILE_REG);
                    return a.apri("shell:screenrecord --bit-rate 8000000 " + FILE_REG);
                }
            }, new Cube.Risultato<Adb.Flusso>() {
                @Override public void ok(Adb.Flusso f) {
                    registrazione = f;
                    aggiornaRegistra();
                    Stile.avviso(MainActivity.this, "\ued47 " + L.t("Registrazione iniziata (massimo 3 minuti). I video protetti (Netflix, Prime…) escono neri."));
                }
                @Override public void errore(String e) { Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
            });
        } else {
            final Adb.Flusso f = registrazione;
            registrazione = null;
            aggiornaRegistra();
            final ProgressDialog pd = ProgressDialog.show(this, L.t("Fermo la registrazione"), L.t("Copio il video sul telefono…"), true);
            Cube.fai(new Cube.Lavoro<String>() {
                @Override public String fai(final Adb a) throws Exception {
                    a.shell("pkill -INT screenrecord || kill -2 $(pidof screenrecord)");
                    try { while (f.pezzo(8000) != null) { } } catch (Exception ignored) { }
                    f.chiudi();
                    Thread.sleep(800);
                    String dove = Salva.salva(MainActivity.this, "Cube_" + Salva.ora() + ".mp4", "video/mp4", "Movies", new Salva.Scrittore() {
                        @Override public void scrivi(OutputStream o) throws Exception { a.ricevi(FILE_REG, o, null); }
                    });
                    a.shell("rm -f " + FILE_REG);
                    return dove;
                }
            }, new Cube.Risultato<String>() {
                @Override public void ok(String dove) { pd.dismiss(); Stile.avviso(MainActivity.this, L.t("Salvato in {0}", dove)); }
                @Override public void errore(String e) { pd.dismiss(); Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
            });
        }
    }

    void cancellaCache() {
        if (!serveCube()) return;
        Stile.conferma(this, L.t("Cancellare la cache di tutte le app della Cube?"), L.t("Cancella"), new Runnable() {
            @Override public void run() {
                Cube.fai(new Cube.Lavoro<String>() {
                    @Override public String fai(Adb a) throws Exception {
                        String prima = a.shell("df /data | tail -1");
                        a.shell("pm trim-caches 9999G");
                        String dopo = a.shell("df /data | tail -1");
                        long lp = liberi(prima), ld = liberi(dopo);
                        return ld > lp && lp > 0 ? L.t("Fatto! Liberati {0}", Stile.misura((ld - lp) * 1024)) : L.t("Fatto!");
                    }
                }, new Cube.Risultato<String>() {
                    @Override public void ok(String r) { Stile.avviso(MainActivity.this, "\uee41 " + r); }
                    @Override public void errore(String e) { Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
                });
            }
        });
    }

    // ================= LIBERA MEMORIA =================

    static class Aperte {
        ArrayList<String> pkg = new ArrayList<String>();
        ArrayList<Boolean> serve = new ArrayList<Boolean>();
    }

    static long memoriaLibera(Adb a) throws Exception {
        for (String x : a.shell("cat /proc/meminfo").split("\n")) if (x.startsWith("MemAvailable")) return Long.parseLong(x.trim().split("\\s+")[1]);
        return 0;
    }

    /** app che stanno lavorando (musica, blocca pubblicità, servizi in primo piano) */
    static HashSet<String> alLavoro(String servizi) {
        HashSet<String> o = new HashSet<String>();
        String pkg = null;
        for (String r : servizi.split("\n")) {
            int i = r.indexOf("ServiceRecord{");
            if (i >= 0) {
                String[] p = r.substring(i).split("\\s+");
                pkg = null;
                for (String x : p) if (x.indexOf('/') > 0) { pkg = x.substring(0, x.indexOf('/')); break; }
            } else if (pkg != null && r.contains("isForeground=true")) o.add(pkg);
        }
        return o;
    }

    void liberaMemoria() {
        if (!serveCube()) return;
        final ProgressDialog pd = ProgressDialog.show(this, L.t("Libera memoria"), L.t("Guardo le app aperte…"), true);
        Cube.fai(new Cube.Lavoro<Aperte>() {
            @Override public Aperte fai(Adb a) throws Exception {
                Aperte o = new Aperte();
                HashSet<String> vive = processi(a.shell("ps -A -o NAME 2>/dev/null || ps"));
                // app da non chiudere: quella sullo schermo, la Home, la tastiera, quelle con permessi speciali attivi
                String utili = a.shell("settings get secure enabled_accessibility_services; settings get secure enabled_notification_listeners; "
                        + "settings get secure default_input_method; "
                        + "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME 2>/dev/null; "
                        + "dumpsys activity activities | grep -i ResumedActivity");
                HashSet<String> servono = new HashSet<String>();
                for (String x : utili.split("[^A-Za-z0-9_.]+")) servono.add(x);
                servono.addAll(alLavoro(a.shell("dumpsys activity services")));
                ArrayList<String> t = pacchetti(a.shell("pm list packages -3"));
                Collections.sort(t);
                for (String x : t) if (vive.contains(x)) { o.pkg.add(x); o.serve.add(servono.contains(x)); }
                return o;
            }
        }, new Cube.Risultato<Aperte>() {
            @Override public void ok(Aperte o) { pd.dismiss(); if (!isFinishing()) scegliDaChiudere(o); }
            @Override public void errore(String e) { pd.dismiss(); Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    void scegliDaChiudere(final Aperte o) {
        final int n = o.pkg.size();
        if (n == 0) { Stile.avviso(this, L.t("Nessuna delle tue app è aperta: la memoria è già a posto")); return; }
        final boolean[] si = new boolean[n];
        CharSequence[] voci = new CharSequence[n];
        for (int i = 0; i < n; i++) {
            si[i] = !o.serve.get(i);
            voci[i] = nomeBello(o.pkg.get(i)) + (o.serve.get(i) ? " (" + L.t("in uso") + ")" : "");
        }
        Stile.dialogo(this, L.t("Quali app chiudo?")).setMultiChoiceItems(voci, si, new DialogInterface.OnMultiChoiceClickListener() {
            @Override public void onClick(DialogInterface d, int k, boolean v) { si[k] = v; }
        }).setPositiveButton(L.t("Chiudi app"), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                final ArrayList<String> via = new ArrayList<String>();
                for (int i = 0; i < n; i++) if (si[i]) via.add(o.pkg.get(i));
                if (via.isEmpty()) return;
                chiudiApp(via);
            }
        }).setNegativeButton(L.t("Annulla"), null).show();
    }

    void chiudiApp(final ArrayList<String> via) {
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception {
                long prima = memoriaLibera(a);
                for (String x : via) a.shell("am force-stop " + x);
                Thread.sleep(1500);
                long dopo = memoriaLibera(a);
                return L.t("App chiuse: {0}", via.size()) + (dopo > prima ? ". " + L.t("Liberati {0}", Stile.misura((dopo - prima) * 1024)) : "");
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                Stile.avviso(MainActivity.this, r);
                if (schedaAttiva == 1) caricaApp(); else { appTerze = new ArrayList<String>(); }
            }
            @Override public void errore(String e) { Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    static long liberi(String riga) {
        try {
            String[] p = riga.trim().split("\\s+");
            return Long.parseLong(p[3]);
        } catch (Exception e) { return 0; }
    }

    void menuAlimentazione() {
        if (!serveCube()) return;
        final String[] voci = {"\ueb13 " + L.t("Riavvia la Cube"), "\ueb0d " + L.t("Spegni la Cube"), "\ueaf8 " + L.t("Sospendi (schermo spento)"), "\ueb30 " + L.t("Riattiva")};
        Stile.dialogo(this, L.t("Accensione")).setItems(voci, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                if (w == 0) Stile.conferma(MainActivity.this, L.t("Riavviare la Cube?"), L.t("Riavvia"), new Runnable() {
                    @Override public void run() { Cube.comando("reboot"); Stile.avviso(MainActivity.this, L.t("La Cube si riavvia: ricollegati tra un minuto")); }
                });
                else if (w == 1) Stile.conferma(MainActivity.this, L.t("Spegnere la Cube?"), L.t("Spegni"), new Runnable() {
                    @Override public void run() { Cube.comando("reboot -p"); }
                });
                else if (w == 2) Cube.tasto(223);
                else Cube.tasto(224);
            }
        }).setNegativeButton(L.t("Annulla"), null).show();
    }

    // ================= INSTALLA APK =================

    void scegliApk() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/vnd.android.package-archive", "application/octet-stream"});
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        Stile.avviso(this, L.t("Per sceglierne più di uno tieni premuto sul primo"));
        startActivityForResult(i, SCEGLI_APK);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != SCEGLI_APK || res != RESULT_OK || data == null) return;
        ArrayList<Uri> uri = new ArrayList<Uri>();
        if (data.getClipData() != null) for (int i = 0; i < data.getClipData().getItemCount(); i++) uri.add(data.getClipData().getItemAt(i).getUri());
        else if (data.getData() != null) uri.add(data.getData());
        if (!uri.isEmpty()) Strumenti.installa(this, uri, new Runnable() {
            @Override public void run() { if (schedaAttiva == 1) caricaApp(); else appTerze = new ArrayList<String>(); }
        });
    }

    static long dimensioneUri(Activity a, Uri u) {
        try {
            android.database.Cursor c = a.getContentResolver().query(u, new String[]{"_size"}, null, null, null);
            if (c != null) {
                long s = c.moveToFirst() ? c.getLong(0) : -1;
                c.close();
                return s;
            }
        } catch (Exception ignored) { }
        return -1;
    }

    // ================= APP =================

    View paginaApp() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Stile.dp(this, 8), 0, Stile.dp(this, 8), 0);
        LinearLayout sopra = new LinearLayout(this);
        sopra.setOrientation(LinearLayout.HORIZONTAL);
        cercaApp = Stile.campo(this, "\ueb1c " + L.t("Cerca app"));
        cercaApp.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable e) { mostraApp(); }
        });
        sopra.addView(cercaApp, Stile.margini(this, 0, -2, 1, 4));
        Button agg = Stile.bottone(this, "\ueb13", Stile.GRIGIO, new View.OnClickListener() {
            @Override public void onClick(View v) { if (serveCube()) caricaApp(); }
        });
        sopra.addView(agg, Stile.margini(this, Stile.dp(this, 60), -2, 0, 4));
        Button inst = Stile.bottone(this, "\uf07b", Stile.VERDE, new View.OnClickListener() {
            @Override public void onClick(View v) { if (serveCube()) scegliApk(); }
        });
        sopra.addView(inst, Stile.margini(this, Stile.dp(this, 60), -2, 0, 4));
        l.addView(sopra);

        scorriPreferite = new HorizontalScrollView(this);
        scorriPreferite.setHorizontalScrollBarEnabled(false);
        rigaPreferite = new LinearLayout(this);
        scorriPreferite.addView(rigaPreferite);
        l.addView(scorriPreferite);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout fr = new LinearLayout(this);
        String[] nf = {L.t("Installate da te"), L.t("Di sistema"), L.t("Disattivate"), L.t("Aperte"), L.t("Più pesanti")};
        for (int i = 0; i < 5; i++) {
            final int k = i;
            filtri[i] = Stile.bottone(this, nf[i], Stile.GRIGIO, new View.OnClickListener() {
                @Override public void onClick(View v) { filtroApp = k; scorriAppDa = 0; mostraApp(); }
            });
            filtri[i].setTextSize(16);
            fr.addView(filtri[i], Stile.margini(this, -2, -2, 0, 4));
        }
        hs.addView(fr);
        l.addView(hs);

        ScrollView sc = new ScrollView(this);
        scorriApp = sc;
        elencoApp = new LinearLayout(this);
        elencoApp.setOrientation(LinearLayout.VERTICAL);
        elencoApp.setPadding(0, 0, 0, Stile.dp(this, 100));
        sc.addView(elencoApp);
        l.addView(sc, Stile.lp(-1, 0, 1));
        return l;
    }

    boolean caricoApp;

    void caricaApp() {
        if (caricoApp || !Cube.collegata()) return;
        caricoApp = true;
        if (scorriApp.getScrollY() > 0) scorriAppDa = scorriApp.getScrollY();
        elencoApp.removeAllViews();
        elencoApp.addView(Stile.testo(this, "\uef93 " + L.t("Leggo le app della Cube…"), 18, Stile.TESTO2, false));
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception {
                String terze = a.shell("pm list packages -3");
                String tutte = a.shell("pm list packages");
                String dis = a.shell("pm list packages -d");
                String ps = a.shell("ps -A -o NAME 2>/dev/null || ps");
                ArrayList<String> t = pacchetti(terze), tu = pacchetti(tutte);
                HashSet<String> d = new HashSet<String>(pacchetti(dis));
                HashSet<String> ap = processi(ps);
                HashSet<String> ts = new HashSet<String>(t);
                ArrayList<String> sis = new ArrayList<String>();
                for (String x : tu) if (!ts.contains(x)) sis.add(x);
                Collections.sort(t);
                Collections.sort(sis);
                appTerze = t; appSistema = sis; appDisattivate = d;
                appAperte.clear();
                for (String x : tu) if (ap.contains(x)) appAperte.add(x);
                // dimensioni
                try {
                    String ds = a.shell("dumpsys diskstats");
                    ArrayList<String> nomi = lista(ds, "Package Names:");
                    ArrayList<String> dimA = lista(ds, "App Sizes:"), dimD = lista(ds, "App Data Sizes:"), dimC = lista(ds, "Cache Sizes:");
                    HashMap<String, Long> m = new HashMap<String, Long>();
                    for (int i = 0; i < nomi.size(); i++) {
                        long s = num(dimA, i) + num(dimD, i) + num(dimC, i);
                        m.put(nomi.get(i).replace("\"", ""), s);
                    }
                    dimensioni = m;
                } catch (Exception ignored) { }
                return "";
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                caricoApp = false;
                mostraApp();
                final int y = scorriAppDa;
                scorriAppDa = 0;
                if (y > 0) scorriApp.post(new Runnable() { @Override public void run() { scorriApp.scrollTo(0, y); } });
            }
            @Override public void errore(String e) {
                caricoApp = false;
                elencoApp.removeAllViews();
                elencoApp.addView(Stile.testo(MainActivity.this, L.t("Errore: {0}", e), 18, Stile.ROSSO, false));
            }
        });
    }

    /** nomi dei pacchetti con un processo aperto */
    static HashSet<String> processi(String ps) {
        HashSet<String> ap = new HashSet<String>();
        for (String r : ps.split("\n")) {
            String n = r.trim();
            int sp = n.lastIndexOf(' ');
            if (sp >= 0) n = n.substring(sp + 1);
            int due = n.indexOf(':');
            if (due > 0) n = n.substring(0, due);
            ap.add(n);
        }
        return ap;
    }

    static ArrayList<String> lista(String testo, String chiave) {
        ArrayList<String> o = new ArrayList<String>();
        int i = testo.indexOf(chiave);
        if (i < 0) return o;
        int a = testo.indexOf('[', i), b = testo.indexOf(']', i);
        if (a < 0 || b < a) return o;
        for (String s : testo.substring(a + 1, b).split(",")) o.add(s.trim());
        return o;
    }

    static long num(ArrayList<String> l, int i) {
        try { return Long.parseLong(l.get(i)); } catch (Exception e) { return 0; }
    }

    static ArrayList<String> pacchetti(String s) {
        ArrayList<String> o = new ArrayList<String>();
        for (String r : s.split("\n")) {
            r = r.trim();
            if (r.startsWith("package:")) o.add(r.substring(8).trim());
        }
        return o;
    }

    static String nomeBello(String pkg) {
        String[] p = pkg.split("\\.");
        String n = p[p.length - 1];
        if (p.length > 1 && (n.equals("android") || n.equals("tv") || n.equals("app") || n.equals("firetv") || n.length() < 3)) n = p[p.length - 2] + " " + n;
        n = n.replace('_', ' ');
        return n.length() > 0 ? Character.toUpperCase(n.charAt(0)) + n.substring(1) : pkg;
    }

    HorizontalScrollView scorriPreferite;
    LinearLayout rigaPreferite;

    HashSet<String> preferite() { return new HashSet<String>(Cube.pref(this).getStringSet("preferite", new HashSet<String>())); }

    /** le preferite in alto: un tocco e si aprono sulla TV */
    void mostraPreferite() {
        rigaPreferite.removeAllViews();
        ArrayList<String> l = new ArrayList<String>();
        for (String x : preferite()) if (appTerze.isEmpty() || appTerze.contains(x) || appSistema.contains(x)) l.add(x);
        Collections.sort(l, new Comparator<String>() {
            @Override public int compare(String a, String b) { return nomeBello(a).compareToIgnoreCase(nomeBello(b)); }
        });
        for (final String pkg : l) {
            Button b = Stile.bottone(this, "\ueb2e " + nomeBello(pkg), Stile.ARANCIO, new View.OnClickListener() {
                @Override public void onClick(View v) { if (serveCube()) apriApp(pkg); }
            });
            rigaPreferite.addView(b, Stile.margini(this, -2, -2, 0, 4));
        }
        scorriPreferite.setVisibility(l.isEmpty() ? View.GONE : View.VISIBLE);
    }

    void cambiaPreferita(String pkg) {
        HashSet<String> s = preferite();
        boolean messa = s.add(pkg);
        if (!messa) s.remove(pkg);
        Cube.pref(this).edit().putStringSet("preferite", s).apply();
        mostraPreferite();
        Stile.avviso(this, messa ? L.t("Messa in alto tra le preferite") : L.t("Tolta dalle preferite"));
    }

    void apriApp(String pkg) {
        risposta("monkey -p " + pkg + " -c android.intent.category.LEANBACK_LAUNCHER 1 2>&1 | grep -q 'No activities' && monkey -p " + pkg + " -c android.intent.category.LAUNCHER 1", L.t("Aperta sulla TV"), false);
    }

    void mostraApp() {
        mostraPreferite();
        for (int i = 0; i < 5; i++) { if (i == filtroApp) { Stile.pieno(filtri[i], 14); filtri[i].setTextColor(Stile.SFONDO); } else { Stile.sfondo(filtri[i], Stile.GRIGIO, 14); filtri[i].setTextColor(Stile.TESTO); } }
        elencoApp.removeAllViews();
        ArrayList<String> base = new ArrayList<String>();
        if (filtroApp == 0) base.addAll(appTerze);
        else if (filtroApp == 1) base.addAll(appSistema);
        else if (filtroApp == 2) { for (String x : appTerze) if (appDisattivate.contains(x)) base.add(x); for (String x : appSistema) if (appDisattivate.contains(x)) base.add(x); }
        else if (filtroApp == 4) {
            for (String x : appTerze) if (dimensioni.containsKey(x)) base.add(x);
            for (String x : appSistema) if (dimensioni.containsKey(x)) base.add(x);
            Collections.sort(base, new Comparator<String>() {
                @Override public int compare(String a, String b) { return Long.compare(dimensioni.get(b), dimensioni.get(a)); }
            });
        }
        else { for (String x : appTerze) if (appAperte.contains(x)) base.add(x); for (String x : appSistema) if (appAperte.contains(x)) base.add(x); }
        String f = cercaApp.getText().toString().toLowerCase().trim();
        int n = 0;
        for (final String pkg : base) {
            if (f.length() > 0 && !pkg.toLowerCase().contains(f) && !nomeBello(pkg).toLowerCase().contains(f)) continue;
            n++;
            if (n > 300) break;
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            int p = Stile.dp(this, 14);
            r.setPadding(p, p, p, p);
            Stile.sfondo(r, Stile.GRIGIO, 16);
            String extra = "";
            if (appDisattivate.contains(pkg)) extra += "  \uea2e " + L.t("disattivata");
            if (appAperte.contains(pkg)) extra += "  \uefb1 " + L.t("aperta");
            r.addView(Stile.testo(this, nomeBello(pkg) + extra, 19, Stile.TESTO, true));
            Long d = dimensioni.get(pkg);
            r.addView(Stile.testo(this, pkg + (d != null && d > 0 ? "  ·  " + Stile.misura(d) : ""), 14, Stile.TESTO2, false));
            String[] nota = AppNote.di(pkg);
            if (nota != null) r.addView(Stile.testo(this, L.t(nota[1]) + "\n\u2192 " + L.t(nota[2]), 16, Stile.ARANCIO2, false));
            else if (filtroApp == 2 && nota == null) r.addView(Stile.testo(this, L.t("Non la conosco: se va tutto bene, lasciala com'è"), 16, Stile.TESTO2, false));
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { azioniApp(pkg); } });
            elencoApp.addView(r, Stile.margini(this, -1, -2, 0, 4));
        }
        if (n == 0) elencoApp.addView(Stile.testo(this, Cube.collegata() ? L.t("Nessuna app qui.") : L.t("Collega la Cube per vedere le app."), 18, Stile.TESTO2, false));
    }

    void azioniApp(final String pkg) {
        final boolean sistema = !appTerze.contains(pkg);
        final boolean dis = appDisattivate.contains(pkg);
        final String[] voci = {"\ued46 " + L.t("Apri sulla TV"), preferite().contains(pkg) ? "\ueb2e " + L.t("Togli dalle preferite") : "\ueb2e " + L.t("Metti tra le preferite"), "\ued4a " + L.t("Chiudi (forza l'arresto)"), dis ? "\uea67 " + L.t("Riattiva") : "\uea2e " + L.t("Disattiva"),
                "\ueae2 " + L.t("Permessi"), "\ueb8b " + L.t("Cancella dati e cache"), "\uea96 " + L.t("Scarica l'APK sul telefono"), "\ueb41 " + L.t("Disinstalla")};
        Stile.dialogo(this, nomeBello(pkg)).setItems(voci, new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                if (w == 1) { cambiaPreferita(pkg); return; }
                switch (w > 1 ? w - 1 : w) {
                    case 0: apriApp(pkg); break;
                    case 1: risposta("am force-stop " + pkg, L.t("Chiusa"), true); break;
                    case 2: risposta(dis ? "pm enable " + pkg : "pm disable-user --user 0 " + pkg, dis ? L.t("Riattivata") : L.t("Disattivata"), true); break;
                    case 3: permessi(pkg); break;
                    case 4: Stile.conferma(MainActivity.this, L.t("Cancellare tutti i dati di {0}?", nomeBello(pkg)), L.t("Cancella"), new Runnable() {
                        @Override public void run() { risposta("pm clear " + pkg, L.t("Dati cancellati"), true); }
                    }); break;
                    case 5: scaricaApk(pkg); break;
                    case 6: Stile.conferma(MainActivity.this, L.t("Disinstallare {0}?", nomeBello(pkg)) + (sistema ? "\n\n" + L.t("È un'app di sistema: verrà tolta solo per l'utente (si può rimettere ripristinando la Cube).") : ""), L.t("Disinstalla"), new Runnable() {
                        @Override public void run() { risposta(sistema ? "pm uninstall -k --user 0 " + pkg : "pm uninstall " + pkg, L.t("Disinstallata"), true); }
                    }); break;
                }
            }
        }).setNegativeButton(L.t("Chiudi"), null).show();
    }

    void risposta(final String cmd, final String messaggio, final boolean ricarica) {
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception { return a.shell(cmd + " 2>&1").trim(); }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                boolean errore = r.toLowerCase().contains("failure") || r.toLowerCase().contains("exception") || r.toLowerCase().contains("error");
                Stile.avviso(MainActivity.this, errore ? L.t("Non riuscito: {0}", r) : messaggio);
                if (ricarica) caricaApp();
            }
            @Override public void errore(String e) { Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    void scaricaApk(final String pkg) {
        final ProgressDialog pd = ProgressDialog.show(this, L.t("Scarico l'APK"), L.t("Copio sul telefono…"), true);
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(final Adb a) throws Exception {
                String percorsi = a.shell("pm path " + pkg);
                ArrayList<String> p = new ArrayList<String>();
                for (String r : percorsi.split("\n")) if (r.trim().startsWith("package:")) p.add(r.trim().substring(8));
                if (p.isEmpty()) throw new Exception(L.t("APK non trovato"));
                StringBuilder dove = new StringBuilder();
                for (int i = 0; i < p.size(); i++) {
                    final String sorg = p.get(i);
                    String nome = p.size() == 1 ? pkg + ".apk" : pkg + "__" + sorg.substring(sorg.lastIndexOf('/') + 1);
                    dove.append(Salva.salva(MainActivity.this, nome, "application/vnd.android.package-archive", "Download", new Salva.Scrittore() {
                        @Override public void scrivi(OutputStream o) throws Exception { a.ricevi(sorg, o, null); }
                    })).append("\n");
                }
                return dove.toString().trim();
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String dove) { pd.dismiss(); Stile.dialogo(MainActivity.this, "\uea96 " + L.t("Salvato")).setMessage(dove).setPositiveButton("Ok", null).show(); }
            @Override public void errore(String e) { pd.dismiss(); Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    void permessi(final String pkg) {
        Cube.fai(new Cube.Lavoro<ArrayList<String[]>>() {
            @Override public ArrayList<String[]> fai(Adb a) throws Exception {
                String d = a.shell("dumpsys package " + pkg);
                ArrayList<String[]> o = new ArrayList<String[]>();
                HashSet<String> visti = new HashSet<String>();
                boolean dentro = false;
                for (String r : d.split("\n")) {
                    String t = r.trim();
                    if (t.startsWith("runtime permissions:") || t.startsWith("install permissions:")) { dentro = t.startsWith("runtime"); continue; }
                    if (dentro && t.contains(": granted=")) {
                        String nome = t.substring(0, t.indexOf(':'));
                        boolean si = t.contains("granted=true");
                        if (visti.add(nome)) o.add(new String[]{nome, si ? "1" : "0"});
                    } else if (dentro && !t.contains("granted=")) dentro = false;
                }
                return o;
            }
        }, new Cube.Risultato<ArrayList<String[]>>() {
            @Override public void ok(ArrayList<String[]> l) {
                if (l.isEmpty()) { Stile.avviso(MainActivity.this, L.t("Questa app non ha permessi da cambiare")); return; }
                LinearLayout c = new LinearLayout(MainActivity.this);
                c.setOrientation(LinearLayout.VERTICAL);
                int p = Stile.dp(MainActivity.this, 16);
                c.setPadding(p, p, p, p);
                for (final String[] x : l) {
                    final CheckBox cb = new CheckBox(MainActivity.this);
                    String n = x[0].substring(x[0].lastIndexOf('.') + 1).replace('_', ' ').toLowerCase();
                    cb.setText(n);
                    cb.setTextSize(17);
                    cb.setTextColor(Stile.TESTO);
                    cb.setChecked("1".equals(x[1]));
                    cb.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            Cube.comando("pm " + (cb.isChecked() ? "grant " : "revoke ") + pkg + " " + x[0]);
                        }
                    });
                    c.addView(cb);
                }
                ScrollView s = new ScrollView(MainActivity.this);
                s.addView(c);
                Stile.dialogo(MainActivity.this, "\ueae2 " + L.t("Permessi di {0}", nomeBello(pkg))).setView(s).setPositiveButton(L.t("Fatto"), null).show();
            }
            @Override public void errore(String e) { Stile.avviso(MainActivity.this, L.t("Errore: {0}", e)); }
        });
    }

    // ================= SHELL =================

    View paginaShell() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Stile.dp(this, 8), 0, Stile.dp(this, 8), Stile.dp(this, 96));
        campoShell = Stile.campo(this, L.t("Comando, es. getprop ro.product.model"));
        campoShell.setTypeface(Typeface.MONOSPACE);
        l.addView(campoShell, Stile.margini(this, -1, -2, 0, 4));
        Button esegui = Stile.bottone(this, "\ued46 " + L.t("Esegui"), Stile.VERDE, new View.OnClickListener() {
            @Override public void onClick(View v) { eseguiShell(campoShell.getText().toString()); }
        });
        Stile.principale(esegui, true);
        LinearLayout tasti = Stile.riga(this,
                esegui,
                Stile.bottone(this, "\ueb62 " + L.t("Salva"), Stile.GRIGIO, new View.OnClickListener() {
                    @Override public void onClick(View v) { salvaComando(); }
                }),
                Stile.bottone(this, "\ueb8b " + L.t("Pulisci"), Stile.GRIGIO, new View.OnClickListener() {
                    @Override public void onClick(View v) { uscitaShell.setText(""); }
                }));
        for (int i = 0; i < 3; i++) {
            Button b = (Button) tasti.getChildAt(i);
            b.setTextSize(16);
            b.setPadding(Stile.dp(this, 4), Stile.dp(this, 10), Stile.dp(this, 4), Stile.dp(this, 10));
            Stile.adatta(b, (Stile.largoSchermo(this) - Stile.dp(this, 70)) / 3, false);
        }
        l.addView(tasti);
        HorizontalScrollView hm = new HorizontalScrollView(this);
        hm.setHorizontalScrollBarEnabled(false);
        rigaComandi = new LinearLayout(this);
        hm.addView(rigaComandi);
        l.addView(hm);
        mostraComandi();
        HorizontalScrollView hs = new HorizontalScrollView(this);
        LinearLayout pronti = new LinearLayout(this);
        String[] cmd = {"getprop ro.product.model", "df -h", "pm list packages -3", "dumpsys battery", "wm size", "ip addr show wlan0", "uptime"};
        for (final String c : cmd) {
            Button b = Stile.bottone(this, c, Stile.GRIGIO, new View.OnClickListener() {
                @Override public void onClick(View v) { campoShell.setText(c); eseguiShell(c); }
            });
            b.setTextSize(14);
            pronti.addView(b, Stile.margini(this, -2, -2, 0, 3));
        }
        hs.addView(pronti);
        l.addView(hs);
        scorriShell = new ScrollView(this);
        uscitaShell = Stile.testo(this, "", 14, Stile.ARANCIO2, false);
        uscitaShell.setTypeface(Typeface.MONOSPACE);
        uscitaShell.setTextIsSelectable(true);
        int p = Stile.dp(this, 10);
        uscitaShell.setPadding(p, p, p, p);
        scorriShell.addView(uscitaShell);
        scorriShell.setBackground(Stile.bordato(this, Stile.FONDO_SHELL, Stile.BORDO, 14));
        l.addView(scorriShell, Stile.margini(this, -1, 0, 1, 4));
        return l;
    }

    LinearLayout rigaComandi;

    org.json.JSONArray comandi() {
        try { return new org.json.JSONArray(Cube.pref(this).getString("comandi", "[]")); } catch (Exception e) { return new org.json.JSONArray(); }
    }

    void mostraComandi() {
        rigaComandi.removeAllViews();
        org.json.JSONArray a = comandi();
        for (int i = 0; i < a.length(); i++) {
            final int k = i;
            final org.json.JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            final String nome = o.optString("nome"), cmd = o.optString("cmd");
            Button b = Stile.bottone(this, "\ueb2e " + nome, Stile.ARANCIO, new View.OnClickListener() {
                @Override public void onClick(View v) { campoShell.setText(cmd); eseguiShell(cmd); }
            });
            b.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    Stile.conferma(MainActivity.this, L.t("Togliere il comando {0}?", "\"" + nome + "\""), L.t("Togli"), new Runnable() {
                        @Override public void run() {
                            org.json.JSONArray x = comandi();
                            x.remove(k);
                            Cube.pref(MainActivity.this).edit().putString("comandi", x.toString()).apply();
                            mostraComandi();
                        }
                    });
                    return true;
                }
            });
            rigaComandi.addView(b, Stile.margini(this, -2, -2, 0, 3));
        }
    }

    void salvaComando() {
        final String cmd = campoShell.getText().toString().trim();
        if (cmd.length() == 0) { Stile.avviso(this, L.t("Prima scrivi il comando")); return; }
        final EditText e = Stile.campo(this, L.t("Nome del pulsante"));
        Stile.dialogo(this, L.t("Salva il comando")).setView(Strumenti.incornicia(this, e)).setPositiveButton(L.t("Salva"), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String n = e.getText().toString().trim();
                try {
                    String t = comandi().put(new org.json.JSONObject().put("nome", n.length() > 0 ? n : cmd).put("cmd", cmd)).toString();
                    Cube.pref(MainActivity.this).edit().putString("comandi", t).apply();
                } catch (Exception ignored) { }
                mostraComandi();
                Stile.avviso(MainActivity.this, L.t("Salvato. Per toglierlo tieni premuto il pulsante"));
            }
        }).setNegativeButton(L.t("Annulla"), null).show();
    }

    void eseguiShell(final String c) {
        if (c.trim().length() == 0 || !serveCube()) return;
        uscitaShell.append("$ " + c + "\n");
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception { return a.shell(c + " 2>&1"); }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) { fineShell(r); }
            @Override public void errore(String e) { fineShell(L.t("Errore: {0}", e) + "\n"); }
        });
    }

    void fineShell(String r) {
        String t = uscitaShell.getText().toString() + r + (r.endsWith("\n") ? "" : "\n");
        if (t.length() > 60000) t = t.substring(t.length() - 60000);
        uscitaShell.setText(t);
        scorriShell.post(new Runnable() { @Override public void run() { scorriShell.fullScroll(View.FOCUS_DOWN); } });
    }

    // ================= INFO =================

    View paginaInfo() {
        ScrollView sc = new ScrollView(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Stile.dp(this, 10), 0, Stile.dp(this, 10), Stile.dp(this, 100));
        infoTesto = Stile.testo(this, L.t("Collega la Cube per vedere le informazioni."), 18, Stile.TESTO, false);
        LinearLayout r0 = riquadroInfo(l);
        r0.addView(infoTesto);
        etCpu = new TextView(this); barraCpu = barra(); aggiungiMisura(l, "\uef8e " + L.t("Processore (CPU)"), etCpu, barraCpu);
        etRam = new TextView(this); barraRam = barra(); aggiungiMisura(l, "\uea96 " + L.t("Memoria (RAM)"), etRam, barraRam);
        etDisco = new TextView(this); barraDisco = barra(); aggiungiMisura(l, "\uea88 " + L.t("Spazio"), etDisco, barraDisco);
        LinearLayout r = riquadroInfo(l);
        r.addView(Stile.testo(this, "\ueb54 " + L.t("Rete"), 19, Stile.TESTO, true));
        etRete = Stile.testo(this, "—", 18, Stile.TESTO2, false);
        r.addView(etRete);
        sc.addView(l);
        return sc;
    }

    LinearLayout riquadroInfo(LinearLayout l) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        int p = Stile.dp(this, 14);
        r.setPadding(p, p, p, p);
        r.setBackground(Stile.bordato(this, Stile.RIQUADRO, Stile.BORDO, 18));
        l.addView(r, Stile.margini(this, -1, -2, 0, 5));
        return r;
    }

    ProgressBar barra() {
        ProgressBar b = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        b.setMax(100);
        b.setProgressTintList(android.content.res.ColorStateList.valueOf(Stile.ARANCIO));
        b.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Stile.BORDO));
        return b;
    }

    void aggiungiMisura(LinearLayout l, String titolo, TextView et, ProgressBar b) {
        LinearLayout r = riquadroInfo(l);
        r.addView(Stile.testo(this, titolo, 19, Stile.TESTO, true));
        et.setTextSize(18);
        et.setTextColor(Stile.TESTO2);
        et.setText("—");
        r.addView(et);
        r.addView(b, new LinearLayout.LayoutParams(-1, Stile.dp(this, 22)));
    }

    final Runnable giroInfo = new Runnable() { @Override public void run() { if (schedaAttiva == 3) aggiornaInfo(); } };

    void aggiornaInfo() {
        Cube.ui.removeCallbacks(giroInfo);
        if (infoInCorso || !visibile || !Cube.collegata() || isFinishing()) return;
        infoInCorso = true;
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception {
                return a.shell("getprop ro.product.model; echo '#'; getprop ro.build.version.release; echo '#'; getprop ro.build.version.name; echo '#'; "
                        + "cat /proc/uptime; echo '#'; head -1 /proc/stat; echo '#'; cat /proc/meminfo | head -5; echo '#'; df /data | tail -1; echo '#'; "
                        + "cat /proc/net/dev; echo '#'; ip -4 addr show wlan0 2>/dev/null | grep inet; ip -4 addr show eth0 2>/dev/null | grep inet; echo '#'; "
                        + "cat /sys/class/thermal/thermal_zone0/temp 2>/dev/null; echo '#'; getprop ro.product.cpu.abi; nproc");
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                infoInCorso = false;
                try { leggiInfo(r); } catch (Exception ignored) { }
                if (schedaAttiva == 3 && visibile) Cube.ui.postDelayed(giroInfo, 2000);
            }
            @Override public void errore(String e) { infoInCorso = false; infoTesto.setText(L.t("Errore: {0}", e)); }
        });
    }

    void leggiInfo(String r) {
        String[] p = r.split("#\n?");
        String modello = p[0].trim(), android = p[1].trim(), fireos = p[2].trim();
        long sec = (long) Double.parseDouble(p[3].trim().split("\\s+")[0]);
        String temp = p[9].trim();
        String testoTemp = "";
        try { long t = Long.parseLong(temp); testoTemp = "\n\ueb38 " + L.t("Temperatura: {0} °C", t > 1000 ? t / 1000 : t); } catch (Exception ignored) { }
        String[] cpuInfo = p[10].trim().split("\n");
        infoTesto.setText("\uea8d " + modello + "\n" + (fireos.length() > 0 ? fireos : "Fire OS") + " (Android " + android + ")\n\ueb0d " + L.t("Accesa da {0} h {1} min", sec / 3600, (sec % 3600) / 60)
                + testoTemp + "\n\ueb20 " + (cpuInfo.length > 1 ? cpuInfo[1].trim() + " core · " : "") + cpuInfo[0].trim());
        // CPU
        String[] c = p[4].trim().split("\\s+");
        long tot = 0, idle = Long.parseLong(c[4]) + (c.length > 5 ? Long.parseLong(c[5]) : 0);
        for (int i = 1; i < c.length; i++) tot += Long.parseLong(c[i]);
        if (cpuTot0 > 0 && tot > cpuTot0) {
            int uso = (int) (100 - (idle - cpuIdle0) * 100 / (tot - cpuTot0));
            uso = Math.max(0, Math.min(100, uso));
            etCpu.setText(L.t("{0}% in uso", uso));
            barraCpu.setProgress(uso);
            colore(barraCpu, uso);
        } else etCpu.setText(L.t("misuro…"));
        cpuTot0 = tot; cpuIdle0 = idle;
        // RAM
        long totale = 0, disponibile = 0;
        for (String x : p[5].split("\n")) {
            String[] k = x.trim().split("\\s+");
            if (k.length < 2) continue;
            if (k[0].startsWith("MemTotal")) totale = Long.parseLong(k[1]);
            if (k[0].startsWith("MemAvailable")) disponibile = Long.parseLong(k[1]);
        }
        if (totale > 0) {
            int uso = (int) ((totale - disponibile) * 100 / totale);
            etRam.setText(L.t("{0} usati di {1}", Stile.misura((totale - disponibile) * 1024), Stile.misura(totale * 1024)) + " (" + uso + "%)");
            barraRam.setProgress(uso);
            colore(barraRam, uso);
        }
        // spazio
        String[] d = p[6].trim().split("\\s+");
        long dt = Long.parseLong(d[1]), du = Long.parseLong(d[2]);
        int ud = (int) (du * 100 / Math.max(1, dt));
        etDisco.setText(L.t("{0} usati di {1}", Stile.misura(du * 1024), Stile.misura(dt * 1024)) + "\n" + L.t("Liberi: {0}", Stile.misura((dt - du) * 1024)));
        barraDisco.setProgress(ud);
        colore(barraDisco, ud);
        // rete
        long rx = 0, tx = 0;
        for (String x : p[7].split("\n")) {
            int due = x.indexOf(':');
            if (due < 0) continue;
            String nome = x.substring(0, due).trim();
            if (nome.equals("lo")) continue;
            String[] k = x.substring(due + 1).trim().split("\\s+");
            if (k.length > 8) { rx += Long.parseLong(k[0]); tx += Long.parseLong(k[8]); }
        }
        long ora = System.currentTimeMillis();
        String velocita = "";
        if (reteOra0 > 0 && ora > reteOra0) {
            double s = (ora - reteOra0) / 1000.0;
            velocita = "\n\uea96 " + Stile.misura((long) ((rx - reteRx0) / s)) + "/s   \uea25 " + Stile.misura((long) ((tx - reteTx0) / s)) + "/s";
        }
        reteRx0 = rx; reteTx0 = tx; reteOra0 = ora;
        String ipTesto = p[8].trim().replaceAll("\\s+", " ");
        etRete.setText(L.t("Indirizzo: {0}", Cube.ip) + velocita + "\n" + L.t("Ricevuti: {0} · Inviati: {1}", Stile.misura(rx), Stile.misura(tx))
                + (ipTesto.length() > 0 ? "\n" + ipTesto : ""));
    }

    void colore(ProgressBar b, int v) {
        b.setProgressTintList(android.content.res.ColorStateList.valueOf(v > 85 ? Stile.ROSSO : v > 60 ? Stile.ARANCIO : Stile.VERDE_OK));
    }
}
