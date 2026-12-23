// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.net.Uri;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;

/** Strumenti aggiunti: colori, più APK insieme, copia di riserva, timer sonno, standby, link, scritte, prova Wi-Fi. */
public class Strumenti {

    // ================= OPZIONI (ingranaggio) =================

    static void opzioni(final MainActivity a) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Stile.dp(a, 14);
        c.setPadding(p, p, p, p);
        final AlertDialog[] fin = {null};
        String l = L.scelta(a).length() == 0 ? L.t("Come il telefono") : L.nome(L.lingua);
        Button b1 = Stile.bottone(a, "\uebbe " + L.t("Lingua") + "\n" + l, Stile.ARANCIO, new View.OnClickListener() {
            @Override public void onClick(View v) { fin[0].dismiss(); lingue(a); }
        });
        Button b2 = Stile.bottone(a, "\ueb01 " + L.t("Grafica") + "\n" + L.t(Stile.TEMI[Stile.tema][0]), Stile.ARANCIO, new View.OnClickListener() {
            @Override public void onClick(View v) { fin[0].dismiss(); colori(a); }
        });
        c.addView(b1, Stile.margini(a, -1, -2, 0, 5));
        c.addView(b2, Stile.margini(a, -1, -2, 0, 5));
        String ver = "";
        try { ver = " " + a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName; } catch (Exception ignored) { }
        android.widget.TextView t = Stile.testo(a, "Ctools" + ver, 14, Stile.TESTO2, false);
        t.setGravity(android.view.Gravity.CENTER);
        c.addView(t, Stile.margini(a, -1, -2, 0, 6));
        ScrollView s = new ScrollView(a);
        s.addView(c);
        fin[0] = Stile.dialogo(a, "\ueb20 " + L.t("Opzioni")).setView(s).setNegativeButton(L.t("Chiudi"), null).show();
    }

    static void lingue(final MainActivity a) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Stile.dp(a, 14);
        c.setPadding(p, p, p, p);
        final AlertDialog[] fin = {null};
        final String ora = L.scelta(a);
        for (int k = -1; k < L.LINGUE.length; k++) {
            final String cod = k < 0 ? "" : L.LINGUE[k][0];
            boolean si = cod.equals(ora);
            Button b = Stile.bottone(a, (si ? "\uea67 " : "") + (k < 0 ? L.t("Come il telefono") : L.LINGUE[k][1]), Stile.GRIGIO, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    fin[0].dismiss();
                    if (cod.equals(ora)) return;
                    Cube.pref(a).edit().putString("lingua", cod).apply();
                    L.usa(a);
                    a.recreate();
                }
            });
            if (si) Stile.principale(b, true);
            c.addView(b, Stile.margini(a, -1, -2, 0, 4));
        }
        ScrollView s = new ScrollView(a);
        s.addView(c);
        fin[0] = Stile.dialogo(a, L.t("Scegli la lingua")).setView(s).setNegativeButton(L.t("Chiudi"), null).show();
    }

    // ================= INSTALLA UN'APP DEL TELEFONO =================

    static class AppTel { String nome, pkg; java.util.ArrayList<String> file; }

    static void installaDalTelefono(final MainActivity a) {
        if (!a.serveCube()) return;
        final ProgressDialog pd = ProgressDialog.show(a, L.t("Copia un'app dal telefono"), L.t("Leggo le app del telefono\u2026"), true);
        new Thread(new Runnable() {
            @Override public void run() {
                final ArrayList<AppTel> l = new ArrayList<AppTel>();
                try {
                    android.content.pm.PackageManager pm = a.getPackageManager();
                    for (android.content.pm.ApplicationInfo ai : pm.getInstalledApplications(0)) {
                        if ((ai.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0) continue;
                        if (ai.packageName.equals(a.getPackageName()) || ai.publicSourceDir == null) continue;
                        AppTel t = new AppTel();
                        t.pkg = ai.packageName;
                        t.nome = pm.getApplicationLabel(ai).toString();
                        t.file = new java.util.ArrayList<String>();
                        t.file.add(ai.publicSourceDir);
                        if (ai.splitPublicSourceDirs != null) for (String s : ai.splitPublicSourceDirs) t.file.add(s);
                        l.add(t);
                    }
                    java.util.Collections.sort(l, new java.util.Comparator<AppTel>() {
                        @Override public int compare(AppTel x, AppTel y) { return x.nome.compareToIgnoreCase(y.nome); }
                    });
                } catch (Exception ignored) { }
                Cube.ui.post(new Runnable() {
                    @Override public void run() {
                        chiudi(pd);
                        if (a.isFinishing()) return;
                        if (l.isEmpty()) { Stile.avviso(a, L.t("Nessuna app da installare")); return; }
                        CharSequence[] voci = new CharSequence[l.size()];
                        for (int i = 0; i < l.size(); i++) voci[i] = l.get(i).nome;
                        Stile.dialogo(a, L.t("Scegli l'app da installare sulla Cube")).setItems(voci, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { installaUna(a, l.get(w)); }
                        }).setNegativeButton(L.t("Chiudi"), null).show();
                    }
                });
            }
        }).start();
    }

    static void installaUna(final MainActivity a, final AppTel app) {
        final ProgressDialog pd = new ProgressDialog(a);
        pd.setTitle(L.t("Installo sulla Cube"));
        pd.setMessage("\u2026");
        pd.setCancelable(false);
        pd.show();
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb adb) throws Exception {
                ArrayList<String> temp = new ArrayList<String>();
                try {
                    for (int i = 0; i < app.file.size(); i++) {
                        java.io.File f = new java.io.File(app.file.get(i));
                        final long tot = f.length();
                        String t = "/data/local/tmp/ctools_tel_" + i + ".apk";
                        temp.add(t);
                        java.io.InputStream in = new java.io.FileInputStream(f);
                        try {
                            adb.invia(in, t, new Adb.Avanzamento() {
                                @Override public void fatto(long b) { scrivi(pd, app.nome + "\n" + L.t("Copio\u2026") + " " + (tot > 0 ? (b * 100 / tot) + "%" : Stile.misura(b))); }
                            });
                        } finally { in.close(); }
                    }
                    scrivi(pd, app.nome + "\n" + L.t("Installo\u2026 (pu\u00f2 volerci un minuto)"));
                    if (temp.size() == 1) return adb.shell("pm install -r -g " + temp.get(0) + " 2>&1").trim();
                    String s = adb.shell("pm install-create -r -g 2>&1");
                    int i0 = s.indexOf('['), j0 = s.indexOf(']');
                    if (i0 < 0 || j0 < i0) return s;
                    String id = s.substring(i0 + 1, j0);
                    for (int k = 0; k < temp.size(); k++) {
                        String rr = adb.shell("pm install-write -S $(stat -c %s " + temp.get(k) + ") " + id + " pezzo" + k + " " + temp.get(k) + " 2>&1");
                        if (!rr.contains("Success")) { adb.shell("pm install-abandon " + id); return rr; }
                    }
                    return adb.shell("pm install-commit " + id + " 2>&1").trim();
                } finally { if (adb.vivo) for (String t : temp) adb.shell("rm -f " + t); }
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                chiudi(pd);
                if (a.isFinishing()) return;
                boolean ok = r.contains("Success");
                Stile.dialogo(a, ok ? "\uea67 " + L.t("Installata") : "\uea6a " + L.t("Non installata"))
                        .setMessage(ok ? L.t("{0} \u00e8 ora sulla Cube. Se l'app vuole i Servizi Google Play, sulla Cube potrebbe non partire.", app.nome) : spiega(r))
                        .setPositiveButton("Ok", null).show();
            }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    // ================= PULIZIA APPROFONDITA =================

    static long disp(String df) {
        try { return Long.parseLong(df.trim().split("\\s+")[3]); } catch (Exception e) { return -1; }
    }

    static void puliziaApprofondita(final MainActivity a) {
        if (!a.serveCube()) return;
        Stile.dialogo(a, "\ueb8b " + L.t("Pulizia approfondita"))
                .setMessage(L.t("Svuoto la cache di tutte le app e cancello i file inutili (temporanei, miniature). I tuoi dati e i tuoi accessi restano. Non si pu\u00f2 tornare indietro."))
                .setPositiveButton(L.t("Pulisci"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { avviaPulizia(a); }
                }).setNegativeButton(L.t("Annulla"), null).show();
    }

    static void avviaPulizia(final MainActivity a) {
        final ProgressDialog pd = ProgressDialog.show(a, L.t("Pulizia approfondita"), L.t("Pulisco\u2026"), true);
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb adb) throws Exception {
                long prima = disp(adb.shell("df /data | tail -1"));
                adb.shell("pm trim-caches 9999G");
                adb.shell("rm -rf /data/local/tmp/ctools_* /data/local/tmp/*.apk 2>/dev/null");
                adb.shell("find /sdcard -type d -name .thumbnails -exec rm -rf {} + 2>/dev/null");
                adb.shell("rm -f /sdcard/*.log /sdcard/*.tmp /sdcard/Download/*.tmp 2>/dev/null");
                long dopo = disp(adb.shell("df /data | tail -1"));
                return prima > 0 && dopo > prima ? L.t("Pulizia fatta! Liberati {0}", Stile.misura((dopo - prima) * 1024)) : L.t("Pulizia fatta!");
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) { chiudi(pd); if (!a.isFinishing()) Stile.dialogo(a, "\ueb8b " + L.t("Pulizia approfondita")).setMessage(r).setPositiveButton("Ok", null).show(); }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    // ================= PULIZIA GUIDATA DELLA FIRE TV =================

    static boolean spegnibile(String[] n) {
        String c = n[2];
        return c.startsWith("Puoi lasciarla spenta") || c.startsWith("Meglio spenta") || c.startsWith("Spenta");
    }

    static void puliziaGuidata(final MainActivity a) {
        if (!a.serveCube()) return;
        final ProgressDialog pd = ProgressDialog.show(a, L.t("Pulizia guidata"), L.t("Leggo le app della Cube\u2026"), true);
        Cube.fai(new Cube.Lavoro<ArrayList<String>>() {
            @Override public ArrayList<String> fai(Adb adb) throws Exception {
                ArrayList<String> sis = MainActivity.pacchetti(adb.shell("pm list packages -s"));
                ArrayList<String> dis = MainActivity.pacchetti(adb.shell("pm list packages -d"));
                ArrayList<String> o = new ArrayList<String>();
                for (String p : sis) {
                    if (dis.contains(p)) continue;
                    String[] n = AppNote.di(p);
                    if (n != null && spegnibile(n)) o.add(p);
                }
                return o;
            }
        }, new Cube.Risultato<ArrayList<String>>() {
            @Override public void ok(final ArrayList<String> l) {
                chiudi(pd);
                if (a.isFinishing()) return;
                if (l.isEmpty()) { Stile.avviso(a, L.t("Niente da disattivare: \u00e8 gi\u00e0 a posto")); return; }
                final boolean[] si = new boolean[l.size()];
                CharSequence[] voci = new CharSequence[l.size()];
                for (int i = 0; i < l.size(); i++) {
                    String[] n = AppNote.di(l.get(i));
                    si[i] = true;
                    voci[i] = MainActivity.nomeBello(l.get(i)) + (n != null ? "\n" + L.t(n[1]) : "");
                }
                Stile.dialogo(a, L.t("Quali app della Fire TV disattivo?")).setMultiChoiceItems(voci, si, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override public void onClick(DialogInterface d, int k, boolean v) { si[k] = v; }
                }).setPositiveButton(L.t("Disattiva le scelte"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        ArrayList<String> x = new ArrayList<String>();
                        for (int i = 0; i < si.length; i++) if (si[i]) x.add(l.get(i));
                        if (!x.isEmpty()) agisci(a, x, "pm disable-user --user 0 ", L.t("App disattivate: {0}", x.size()));
                    }
                }).setNegativeButton(L.t("Annulla"), null).show();
            }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    static void agisci(final MainActivity a, final ArrayList<String> l, final String cmd, final String fine) {
        final ProgressDialog pd = ProgressDialog.show(a, L.t("Pulizia guidata"), "\u2026", true);
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb adb) throws Exception {
                for (String p : l) adb.shell(cmd + p + " 2>&1");
                return fine;
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) { chiudi(pd); if (!a.isFinishing()) Stile.avviso(a, "\uea67 " + r); }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    // ================= RIMETTI APP TOLTE =================

    static void rimettiApp(final MainActivity a) {
        if (!a.serveCube()) return;
        final ProgressDialog pd = ProgressDialog.show(a, L.t("Rimetti app tolte"), L.t("Leggo le app della Cube\u2026"), true);
        Cube.fai(new Cube.Lavoro<ArrayList<String[]>>() {
            @Override public ArrayList<String[]> fai(Adb adb) throws Exception {
                ArrayList<String> dis = MainActivity.pacchetti(adb.shell("pm list packages -d"));
                ArrayList<String> inst = MainActivity.pacchetti(adb.shell("pm list packages"));
                ArrayList<String> tutte = MainActivity.pacchetti(adb.shell("pm list packages -u"));
                ArrayList<String[]> o = new ArrayList<String[]>();
                for (String p : dis) o.add(new String[]{p, "enable"});
                for (String p : tutte) if (!inst.contains(p)) o.add(new String[]{p, "install"});
                return o;
            }
        }, new Cube.Risultato<ArrayList<String[]>>() {
            @Override public void ok(final ArrayList<String[]> l) {
                chiudi(pd);
                if (a.isFinishing()) return;
                if (l.isEmpty()) { Stile.avviso(a, L.t("Nessuna app da rimettere: sono tutte a posto")); return; }
                final boolean[] si = new boolean[l.size()];
                CharSequence[] voci = new CharSequence[l.size()];
                for (int i = 0; i < l.size(); i++) { si[i] = true; voci[i] = MainActivity.nomeBello(l.get(i)[0]); }
                Stile.dialogo(a, L.t("Quali app rimetto?")).setMultiChoiceItems(voci, si, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override public void onClick(DialogInterface d, int k, boolean v) { si[k] = v; }
                }).setPositiveButton(L.t("Rimetti le scelte"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final ArrayList<String[]> x = new ArrayList<String[]>();
                        for (int i = 0; i < si.length; i++) if (si[i]) x.add(l.get(i));
                        if (x.isEmpty()) return;
                        final ProgressDialog p2 = ProgressDialog.show(a, L.t("Rimetti app tolte"), "\u2026", true);
                        Cube.fai(new Cube.Lavoro<Integer>() {
                            @Override public Integer fai(Adb adb) throws Exception {
                                int n = 0;
                                for (String[] e : x) {
                                    String r = e[1].equals("enable") ? adb.shell("pm enable " + e[0] + " 2>&1") : adb.shell("cmd package install-existing " + e[0] + " 2>&1");
                                    if (!r.toLowerCase().contains("error") && !r.toLowerCase().contains("failure")) n++;
                                }
                                return n;
                            }
                        }, new Cube.Risultato<Integer>() {
                            @Override public void ok(Integer n) { chiudi(p2); if (!a.isFinishing()) Stile.avviso(a, "\uea67 " + L.t("App rimesse: {0}", n)); }
                            @Override public void errore(String e) { chiudi(p2); Stile.avviso(a, L.t("Errore: {0}", e)); }
                        });
                    }
                }).setNegativeButton(L.t("Annulla"), null).show();
            }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    // ================= GUIDA AL PRIMO AVVIO =================

    static void guidaAdb(final MainActivity a) {
        Stile.dialogo(a, "\ueac5 " + L.t("Come attivare il Debug ADB"))
                .setMessage(L.t("1. Sulla Fire TV apri Impostazioni.\n2. Vai su \"La mia Fire TV\".\n3. Apri \"Opzioni sviluppatore\". Se non ci sono, apri \"Informazioni\", vai su \"Versione di Fire OS\" e premi OK 7 volte: compaiono.\n4. Attiva \"Debug ADB\".\n5. Torna qui, tocca Collega e sulla TV scegli \"Consenti sempre\".\n\nI nomi possono cambiare un po' da un modello all'altro."))
                .setPositiveButton("Ok", null).show();
    }

    // ================= COLORI =================

    static void colori(final MainActivity a) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Stile.dp(a, 14);
        c.setPadding(p, p, p, p);
        final AlertDialog[] fin = {null};
        for (int k = 0; k < Stile.TEMI.length; k++) {
            final int n = k;
            int sfondo = android.graphics.Color.parseColor(Stile.TEMI[k][1]), acceso = android.graphics.Color.parseColor(Stile.TEMI[k][5]);
            Button b = Stile.bottone(a, (k == Stile.tema ? "\uea67 " : "\ueb01 ") + L.t(Stile.TEMI[k][0]), Stile.GRIGIO, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    fin[0].dismiss();
                    if (n == Stile.tema) return;
                    Cube.pref(a).edit().putInt("tema", n).apply();
                    Stile.usaTema(n);
                    a.recreate();
                }
            });
            Stile.icone(b, acceso);
            b.setText(b.getText());
            b.setTextColor(acceso);
            b.setBackground(Stile.bordato(a, sfondo, acceso, 14));
            c.addView(b, Stile.margini(a, -1, -2, 0, 4));
        }
        ScrollView s = new ScrollView(a);
        s.addView(c);
        fin[0] = Stile.dialogo(a, L.t("Scegli i colori")).setView(s).setNegativeButton(L.t("Chiudi"), null).show();
    }

    // ================= INSTALLA PIÙ APK =================

    static class Pacco {
        String nome;
        ArrayList<Uri> file = new ArrayList<Uri>();
    }

    static String nomeUri(MainActivity a, Uri u) {
        try {
            android.database.Cursor c = a.getContentResolver().query(u, new String[]{"_display_name"}, null, null, null);
            if (c != null) {
                String n = c.moveToFirst() ? c.getString(0) : null;
                c.close();
                if (n != null) return n;
            }
        } catch (Exception ignored) { }
        return "app.apk";
    }

    /** i pezzi della stessa app (nome__pezzo.apk, fatti dalla copia di riserva) vanno installati insieme */
    static String gruppo(String nome) {
        int i = nome.indexOf("__");
        return i > 0 ? nome.substring(0, i) : null;
    }

    static void installa(final MainActivity a, ArrayList<Uri> uri, final Runnable dopo) {
        LinkedHashMap<String, Pacco> m = new LinkedHashMap<String, Pacco>();
        int k = 0;
        for (Uri u : uri) {
            String n = nomeUri(a, u), g = gruppo(n);
            String chiave = g != null ? g : "\n" + (k++);
            Pacco x = m.get(chiave);
            if (x == null) { x = new Pacco(); x.nome = g != null ? g : n; m.put(chiave, x); }
            x.file.add(u);
        }
        final ArrayList<Pacco> l = new ArrayList<Pacco>(m.values());
        final ProgressDialog pd = new ProgressDialog(a);
        pd.setTitle(L.t("Installo sulla Cube"));
        pd.setMessage("…");
        pd.setCancelable(false);
        pd.show();
        final int[] riuscite = {0};
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb adb) throws Exception {
                StringBuilder male = new StringBuilder();
                int n = 0;
                for (Pacco x : l) {
                    String testa = (l.size() > 1 ? L.t("{0} di {1}", ++n, l.size()) + ": " : "") + x.nome;
                    String r;
                    try { r = una(a, adb, x, testa, pd); } catch (Exception e) {
                        if (!adb.vivo) throw e;
                        r = "" + e.getMessage();
                    }
                    if (r.contains("Success")) riuscite[0]++; else male.append("\n\n").append(x.nome).append("\n").append(spiega(r));
                }
                return male.toString();
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String male) {
                chiudi(pd);
                if (a.isFinishing()) return;
                String t = riuscite[0] == 0 ? "\uea6a " + L.t("Non installata") : "\uea67 " + L.t("Installate: {0} di {1}", riuscite[0], l.size());
                Stile.dialogo(a, t).setMessage(male.length() == 0 ? L.t("Tutto a posto.") : L.t("Non riuscite:") + male).setPositiveButton("Ok", null).show();
                if (riuscite[0] > 0 && dopo != null) dopo.run();
            }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    static String una(final MainActivity a, Adb adb, Pacco x, final String testa, final ProgressDialog pd) throws Exception {
        ArrayList<String> temp = new ArrayList<String>();
        try {
            for (int i = 0; i < x.file.size(); i++) {
                final Uri u = x.file.get(i);
                String t = "/data/local/tmp/ctools_installa_" + i + ".apk";
                final long tot = MainActivity.dimensioneUri(a, u);
                temp.add(t);
                InputStream in = a.getContentResolver().openInputStream(u);
                try {
                    adb.invia(in, t, new Adb.Avanzamento() {
                        @Override public void fatto(final long b) { scrivi(pd, testa + "\n" + L.t("Copio…") + " " + (tot > 0 ? (b * 100 / tot) + "%" : Stile.misura(b))); }
                    });
                } finally { in.close(); }
            }
            scrivi(pd, testa + "\n" + L.t("Installo… (può volerci un minuto)"));
            if (temp.size() == 1) return adb.shell("pm install -r -g " + temp.get(0) + " 2>&1").trim();
            String s = adb.shell("pm install-create -r -g 2>&1");
            int i = s.indexOf('['), j = s.indexOf(']');
            if (i < 0 || j < i) return s;
            String id = s.substring(i + 1, j);
            for (int k = 0; k < temp.size(); k++) {
                String r = adb.shell("pm install-write -S $(stat -c %s " + temp.get(k) + ") " + id + " pezzo" + k + " " + temp.get(k) + " 2>&1");
                if (!r.contains("Success")) { adb.shell("pm install-abandon " + id); return r; }
            }
            return adb.shell("pm install-commit " + id + " 2>&1").trim();
        } finally {
            if (adb.vivo) for (String t : temp) adb.shell("rm -f " + t);
        }
    }

    static String spiega(String r) {
        if (r.contains("UPDATE_INCOMPATIBLE") || r.contains("signatures do not match")) return L.t("C'è già una versione con un'altra firma: prima disinstalla quella.");
        if (r.contains("VERSION_DOWNGRADE")) return L.t("Sulla Cube c'è già una versione più nuova.");
        if (r.contains("INSUFFICIENT_STORAGE") || r.contains("No space")) return L.t("Spazio finito sulla Cube.");
        if (r.contains("OLDER_SDK")) return L.t("Vuole un Android più nuovo di quello della Cube.");
        if (r.contains("NO_MATCHING_ABIS")) return L.t("Non è fatta per il processore della Cube.");
        if (r.contains("MISSING_SPLIT")) return L.t("Manca un pezzo: scegli insieme tutti i file di questa app.");
        if (r.contains("PARSE") || r.contains("NOT_APK") || r.contains("parse")) return L.t("Il file non è un APK valido o è rovinato.");
        return r.trim();
    }

    // ================= COPIA DI RISERVA =================

    static void copiaDiRiserva(final MainActivity a) {
        if (!a.serveCube()) return;
        final ProgressDialog pd = ProgressDialog.show(a, L.t("Copia di riserva"), L.t("Leggo le app…"), true);
        Cube.fai(new Cube.Lavoro<ArrayList<String>>() {
            @Override public ArrayList<String> fai(Adb adb) throws Exception {
                ArrayList<String> l = MainActivity.pacchetti(adb.shell("pm list packages -3"));
                Collections.sort(l);
                return l;
            }
        }, new Cube.Risultato<ArrayList<String>>() {
            @Override public void ok(final ArrayList<String> l) {
                chiudi(pd);
                if (a.isFinishing()) return;
                if (l.isEmpty()) { Stile.avviso(a, L.t("Nessuna app da salvare")); return; }
                final boolean[] si = new boolean[l.size()];
                CharSequence[] voci = new CharSequence[l.size()];
                for (int i = 0; i < si.length; i++) { si[i] = true; voci[i] = MainActivity.nomeBello(l.get(i)); }
                Stile.dialogo(a, L.t("Quali app salvo sul telefono?")).setMultiChoiceItems(voci, si, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override public void onClick(DialogInterface d, int k, boolean v) { si[k] = v; }
                }).setPositiveButton(L.t("Salva"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        ArrayList<String> x = new ArrayList<String>();
                        for (int i = 0; i < si.length; i++) if (si[i]) x.add(l.get(i));
                        if (!x.isEmpty()) salvaApp(a, x);
                    }
                }).setNegativeButton(L.t("Annulla"), null).show();
            }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    static void salvaApp(final MainActivity a, final ArrayList<String> l) {
        final boolean[] ferma = {false};
        final ProgressDialog pd = new ProgressDialog(a);
        pd.setTitle(L.t("Copia di riserva"));
        pd.setMessage("…");
        pd.setCancelable(false);
        pd.setButton(DialogInterface.BUTTON_NEGATIVE, L.t("Ferma"), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) { ferma[0] = true; }
        });
        pd.show();
        final String cartella = "Copia_" + Salva.ora();
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(final Adb adb) throws Exception {
                int fatte = 0, n = 0;
                final long[] tot = {0};
                StringBuilder male = new StringBuilder();
                for (final String pkg : l) {
                    if (ferma[0]) break;
                    final String testa = L.t("{0} di {1}", ++n, l.size()) + ": " + MainActivity.nomeBello(pkg);
                    try {
                        ArrayList<String> p = MainActivity.pacchetti(adb.shell("pm path " + pkg));
                        if (p.isEmpty()) throw new Exception(L.t("APK non trovato"));
                        for (final String sorg : p) {
                            // app in più pezzi: nome__pezzo.apk, così "Installa APK" li rimette insieme
                            String nome = p.size() == 1 ? pkg + ".apk" : pkg + "__" + sorg.substring(sorg.lastIndexOf('/') + 1);
                            final long[] ora = {0};
                            Salva.salva(a, nome, "application/vnd.android.package-archive", "Download", cartella, new Salva.Scrittore() {
                                @Override public void scrivi(OutputStream o) throws Exception {
                                    adb.ricevi(sorg, o, new Adb.Avanzamento() {
                                        @Override public void fatto(long b) { ora[0] = b; Strumenti.scrivi(pd, testa + "\n" + L.t("In tutto: {0}", Stile.misura(tot[0] + b))); }
                                    });
                                }
                            });
                            tot[0] += ora[0];
                        }
                        fatte++;
                    } catch (Exception e) {
                        if (!adb.vivo) throw e;
                        String m = "" + e.getMessage();
                        if (m.contains("ENOSPC") || m.contains("No space")) throw new Exception(L.t("Spazio finito sul telefono.") + " " + L.t("App salvate: {0}", fatte));
                        male.append("\n").append(MainActivity.nomeBello(pkg));
                    }
                }
                return L.t("App salvate: {0}", fatte) + " (" + Stile.misura(tot[0]) + ")\n\nDownload › Ctools › " + cartella
                        + "\n\n" + L.t("Per rimetterle: Installa APK e scegli i file. I dati delle app (accessi, impostazioni) non sono compresi.")
                        + (male.length() > 0 ? "\n\n" + L.t("Non salvate:") + male : "");
            }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) { chiudi(pd); if (!a.isFinishing()) Stile.dialogo(a, "\uea67 " + L.t("Copia di riserva")).setMessage(r).setPositiveButton("Ok", null).show(); }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    // ================= TIMER SONNO =================

    static final String F_SONNO = "/data/local/tmp/ctools_sonno.txt";

    /** ferma il timer, ma solo se quel processo è davvero il nostro */
    static final String SONNO_FERMA = "p=$(cut -d' ' -f1 " + F_SONNO + " 2>/dev/null); [ -n \"$p\" ] && grep -q ctools_sonno /proc/$p/cmdline 2>/dev/null && kill -9 $p; rm -f " + F_SONNO;

    /** dice i secondi che mancano, niente se è spento */
    static final String SONNO_STATO = "p=$(cut -d' ' -f1 " + F_SONNO + " 2>/dev/null); [ -n \"$p\" ] && grep -q ctools_sonno /proc/$p/cmdline 2>/dev/null && echo @$(( $(cut -d' ' -f2 " + F_SONNO + ") - $(date +%s) ))";

    /** il conto gira sulla Cube: va avanti anche con Ctools chiusa o il telefono spento */
    static String sonnoAvvia(int secondi) {
        return SONNO_FERMA + "; setsid nohup sh -c 'echo $$ $(( $(date +%s) + " + secondi + " )) > " + F_SONNO + "; sleep " + secondi + "; rm -f " + F_SONNO
                + "; input keyevent 223; : ctools_sonno' </dev/null >/dev/null 2>&1 & sleep 1; " + SONNO_STATO;
    }

    static int secondi(String r) {
        int i = r.indexOf('@');
        if (i < 0) return -1;
        try { return Integer.parseInt(r.substring(i + 1).trim().split("\\s")[0]); } catch (Exception e) { return -1; }
    }

    static String oraTra(int s) {
        return new java.text.SimpleDateFormat("HH:mm", java.util.Locale.ITALY).format(new java.util.Date(System.currentTimeMillis() + s * 1000L));
    }

    static void timerSonno(final MainActivity a) {
        if (!a.serveCube()) return;
        chiedi(a, SONNO_STATO, new Risposta() {
            @Override public void ecco(String r) {
                final int s = secondi(r);
                final int[] minuti = {15, 30, 60, 90, 120};
                String[] v = new String[s >= 0 ? 6 : 5];
                for (int i = 0; i < 5; i++) v[i] = "\uf548 " + L.t("Tra {0} minuti", minuti[i]);
                if (s >= 0) v[5] = "\uea6a " + L.t("Togli il timer");
                Stile.dialogo(a, s >= 0 ? L.t("Standby alle {0}", oraTra(s)) : L.t("Timer sonno")).setItems(v, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        if (w == 5) { chiedi(a, SONNO_FERMA, new Risposta() { @Override public void ecco(String x) { Stile.avviso(a, L.t("Timer tolto")); } }); return; }
                        chiedi(a, sonnoAvvia(minuti[w] * 60), new Risposta() {
                            @Override public void ecco(String x) {
                                int m = secondi(x);
                                Stile.avviso(a, m >= 0 ? L.t("Fatto: la Cube va in standby alle {0}", oraTra(m)) : L.t("La Cube non ha accettato il timer: {0}", x.trim()));
                            }
                        });
                    }
                }).setNegativeButton(L.t("Chiudi"), null).show();
            }
        });
    }

    // ================= STANDBY AUTOMATICO =================

    static final long MAI = 2147483647L;

    static String durata(long ms) {
        if (ms >= MAI) return L.t("mai");
        long m = ms / 60000;
        if (m < 60) return L.t("{0} minuti", m);
        return m % 60 == 0 ? (m == 60 ? L.t("1 ora") : L.t("{0} ore", m / 60)) : m / 60 + " h " + m % 60 + " min";
    }

    static void standby(final MainActivity a) {
        if (!a.serveCube()) return;
        chiedi(a, "settings get system screen_off_timeout", new Risposta() {
            @Override public void ecco(String r) {
                String ora = "";
                try { ora = "\n" + L.t("Adesso: {0}", durata(Long.parseLong(r.trim()))); } catch (Exception ignored) { }
                final long[] ms = {15 * 60000L, 30 * 60000L, 3600000L, 2 * 3600000L, 3 * 3600000L, 4 * 3600000L, MAI};
                String[] v = new String[ms.length];
                for (int i = 0; i < v.length; i++) v[i] = ms[i] == MAI ? L.t("Mai") : L.t("Dopo {0}", durata(ms[i]));
                Stile.dialogo(a, L.t("Standby automatico") + ora).setItems(v, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, final int w) {
                        chiedi(a, "settings put system screen_off_timeout " + ms[w] + "; settings put secure sleep_timeout " + (ms[w] == MAI ? -1 : ms[w])
                                + "; settings get system screen_off_timeout", new Risposta() {
                            @Override public void ecco(String x) {
                                Stile.avviso(a, x.trim().equals("" + ms[w]) ? L.t("Standby: {0}", durata(ms[w])) : L.t("Non riuscito: {0}", x.trim()));
                            }
                        });
                    }
                }).setNegativeButton(L.t("Chiudi"), null).show();
            }
        });
    }

    // ================= SCRITTE SULLA TV =================

    static void scritte(final MainActivity a) {
        if (!a.serveCube()) return;
        chiedi(a, "settings get system font_scale", new Risposta() {
            @Override public void ecco(String r) {
                float ora = 1f;
                try { ora = Float.parseFloat(r.trim()); } catch (Exception ignored) { }
                final String[] val = {"1.0", "1.15", "1.3", "1.5"}, nomi = {L.t("Normali"), L.t("Un po' più grandi"), L.t("Grandi"), L.t("Molto grandi")};
                String[] v = new String[4];
                for (int i = 0; i < 4; i++) v[i] = nomi[i] + (Math.abs(Float.parseFloat(val[i]) - ora) < 0.01f ? "  \uea67" : "");
                Stile.dialogo(a, L.t("Scritte sulla TV")).setItems(v, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, final int w) {
                        chiedi(a, "settings put system font_scale " + val[w], new Risposta() {
                            @Override public void ecco(String x) {
                                Stile.avviso(a, x.trim().length() == 0 ? L.t("Fatto. Alcune app potrebbero non cambiare") : L.t("Non riuscito: {0}", x.trim()));
                            }
                        });
                    }
                }).setNegativeButton(L.t("Chiudi"), null).show();
            }
        });
    }

    // ================= LINK SULLA TV =================

    static String link(String t) {
        t = t.trim();
        if (t.length() == 0 || t.matches("(?s).*\\s.*")) return null;
        if (t.matches("(?i)^[a-z][a-z0-9+.-]*://.+")) return t;
        return t.contains(".") ? "https://" + t : null;
    }

    static void apriLink(final MainActivity a) {
        if (!a.serveCube()) return;
        final EditText e = Stile.campo(a, L.t("es. www.raiplay.it"));
        e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        try {
            ClipboardManager cm = (ClipboardManager) a.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            if (cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(a);
                if (t != null && link(t.toString()) != null) e.setText(t.toString().trim());
            }
        } catch (Exception ignored) { }
        Stile.dialogo(a, L.t("Apri un link sulla TV")).setView(incornicia(a, e)).setPositiveButton(L.t("Apri"), new DialogInterface.OnClickListener() {
            @Override public void onClick(DialogInterface d, int w) {
                String l = link(e.getText().toString());
                if (l == null) { Stile.avviso(a, L.t("Questo non sembra un indirizzo")); return; }
                chiedi(a, "am start -a android.intent.action.VIEW -d " + Cube.q(l) + " 2>&1", new Risposta() {
                    @Override public void ecco(String r) {
                        Stile.avviso(a, r.contains("Error") || r.contains("Exception") ? L.t("Sulla Cube non c'è un'app (o un browser) che apre questo link") : L.t("Aperto: guarda la TV"));
                    }
                });
            }
        }).setNegativeButton(L.t("Annulla"), null).show();
    }

    // ================= PROVA WI-FI =================

    /** dati finti: al massimo 24 MB o 8 secondi */
    static class Finti extends InputStream {
        final long inizio = System.currentTimeMillis();
        final java.util.Random caso = new java.util.Random();
        long dati;
        @Override public int read() { return -1; }
        @Override public int read(byte[] b) {
            if (dati >= 24L * 1024 * 1024 || System.currentTimeMillis() - inizio > 8000) return -1;
            caso.nextBytes(b);
            dati += b.length;
            return b.length;
        }
    }

    static void provaWifi(final MainActivity a) {
        if (!a.serveCube()) return;
        final ProgressDialog pd = ProgressDialog.show(a, L.t("Prova del Wi-Fi"), L.t("Misuro… (circa 20 secondi)"), true);
        Cube.fai(new Cube.Lavoro<double[]>() {
            @Override public double[] fai(Adb adb) throws Exception {
                String t = "/data/local/tmp/ctools_prova.bin";
                try {
                    long ping = 0;
                    for (int i = 0; i < 5; i++) { long x = System.nanoTime(); adb.shell("true"); ping += System.nanoTime() - x; }
                    Finti f = new Finti();
                    long x = System.nanoTime();
                    adb.invia(f, t, null);
                    double su = f.dati * 8 / ((System.nanoTime() - x) / 1e9) / 1e6;
                    final long[] n = {0};
                    x = System.nanoTime();
                    adb.ricevi(t, new OutputStream() {
                        @Override public void write(int b) { n[0]++; }
                        @Override public void write(byte[] b) { n[0] += b.length; }
                        @Override public void write(byte[] b, int o, int l) { n[0] += l; }
                    }, null);
                    double giu = n[0] * 8 / ((System.nanoTime() - x) / 1e9) / 1e6;
                    return new double[]{su, giu, ping / 5e6};
                } finally { if (adb.vivo) adb.shell("rm -f " + t); }
            }
        }, new Cube.Risultato<double[]>() {
            @Override public void ok(double[] r) {
                chiudi(pd);
                if (a.isFinishing()) return;
                String g = r[0] >= 40 ? L.t("Ottimo: va bene anche per video pesanti.") : r[0] >= 15 ? L.t("Buono: i film in HD vanno bene.")
                        : r[0] >= 6 ? L.t("Così così: i video pesanti possono fermarsi.") : L.t("Lento: avvicina il telefono e la Cube, o togli ostacoli.");
                Stile.dialogo(a, "\ueb52 " + L.t("Prova del Wi-Fi")).setMessage(L.t("Dal telefono alla Cube: {0} Mbit/s", Math.round(r[0])) + "\n"
                        + L.t("Dalla Cube al telefono: {0} Mbit/s", Math.round(r[1])) + "\n"
                        + L.t("Tempo di risposta: {0} ms", Math.round(r[2])) + "\n\n" + g + "\n\n"
                        + L.t("Misura solo il collegamento tra telefono e Cube, non la velocità di internet."))
                        .setPositiveButton("Ok", null).show();
            }
            @Override public void errore(String e) { chiudi(pd); Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    // ================= UTILI =================

    interface Risposta { void ecco(String r); }

    static void chiedi(final MainActivity a, final String cmd, final Risposta r) {
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb adb) throws Exception { return adb.shell(cmd); }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String x) { if (!a.isFinishing() && !a.isDestroyed()) r.ecco(x); }
            @Override public void errore(String e) { Stile.avviso(a, L.t("Errore: {0}", e)); }
        });
    }

    static FrameLayout incornicia(MainActivity a, View v) {
        FrameLayout f = new FrameLayout(a);
        int p = Stile.dp(a, 18);
        f.setPadding(p, p, p, 0);
        f.addView(v);
        return f;
    }

    static void scrivi(final ProgressDialog pd, final String s) {
        Cube.ui.post(new Runnable() { @Override public void run() { pd.setMessage(s); } });
    }

    static void chiudi(ProgressDialog pd) { try { pd.dismiss(); } catch (Exception ignored) { } }
}
