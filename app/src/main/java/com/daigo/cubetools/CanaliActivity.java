// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import java.util.ArrayList;

/** Canali TV registrati sulla Cube (quelli delle app che usano la guida TV di Android). */
public class CanaliActivity extends Activity {

    LinearLayout elenco;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.schermata(this);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(Stile.SFONDO);
        l.addView(Stile.testata(this, "\uea8d " + L.t("Canali")));
        ScrollView sc = new ScrollView(this);
        elenco = new LinearLayout(this);
        elenco.setOrientation(LinearLayout.VERTICAL);
        elenco.setPadding(Stile.dp(this, 8), 0, Stile.dp(this, 8), Stile.dp(this, 30));
        sc.addView(elenco);
        l.addView(sc, Stile.lp(-1, 0, 1));
        setContentView(l);
        Cube.ascoltatori.add(ascolto);
        if (Cube.collegata()) carica(); else elenco.addView(Stile.testo(this, "\uef93 " + L.t("Mi collego…"), 18, Stile.TESTO2, false));
    }

    boolean caricato;
    final Runnable ascolto = new Runnable() {
        @Override public void run() { if (!caricato && Cube.collegata()) carica(); }
    };

    @Override
    protected void onDestroy() {
        Cube.ascoltatori.remove(ascolto);
        super.onDestroy();
    }

    void carica() {
        caricato = true;
        elenco.removeAllViews();
        elenco.addView(Stile.testo(this, "\uef93 " + L.t("Cerco i canali…"), 18, Stile.TESTO2, false));
        Cube.fai(new Cube.Lavoro<ArrayList<String[]>>() {
            @Override public ArrayList<String[]> fai(Adb a) throws Exception {
                String r = a.shell("content query --uri content://android.media.tv/channel --projection _id:display_number:display_name:package_name 2>&1");
                ArrayList<String[]> o = new ArrayList<String[]>();
                for (String riga : r.split("\n")) {
                    if (!riga.startsWith("Row:")) continue;
                    o.add(new String[]{campo(riga, "_id"), campo(riga, "display_number"), campo(riga, "display_name"), campo(riga, "package_name")});
                }
                return o;
            }
        }, new Cube.Risultato<ArrayList<String[]>>() {
            @Override public void ok(ArrayList<String[]> c) { mostra(c); }
            @Override public void errore(String e) {
                caricato = false;
                elenco.removeAllViews();
                elenco.addView(Stile.testo(CanaliActivity.this, L.t("Errore: {0}", e), 18, Stile.ROSSO, false));
            }
        });
    }

    static String campo(String riga, String nome) {
        int i = riga.indexOf(nome + "=");
        if (i < 0) return "";
        int a = i + nome.length() + 1;
        int b = riga.indexOf(", ", a);
        // il campo successivo inizia con ", parola="
        while (b > 0 && !riga.substring(b + 2).matches("^[a-z_]+=.*")) b = riga.indexOf(", ", b + 2);
        String v = b < 0 ? riga.substring(a) : riga.substring(a, b);
        return "NULL".equals(v) ? "" : v.trim();
    }

    void mostra(ArrayList<String[]> c) {
        elenco.removeAllViews();
        if (c.isEmpty()) {
            elenco.addView(Stile.testo(this, L.t("Nessun canale trovato.\n\nQui compaiono i canali delle app che li registrano nella guida TV della Cube (per esempio app di TV in diretta)."), 18, Stile.TESTO2, false));
            return;
        }
        for (final String[] x : c) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.VERTICAL);
            int p = Stile.dp(this, 14);
            r.setPadding(p, p, p, p);
            Stile.sfondo(r, Stile.RIQUADRO, 16);
            r.addView(Stile.testo(this, (x[1].length() > 0 ? x[1] + "  " : "") + (x[2].length() > 0 ? x[2] : L.t("Canale {0}", x[0])), 20, Stile.TESTO, true));
            r.addView(Stile.testo(this, x[3], 14, Stile.TESTO2, false));
            r.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Cube.comando("am start -a android.intent.action.VIEW -d content://android.media.tv/channel/" + x[0]);
                    Stile.avviso(CanaliActivity.this, L.t("Apro il canale sulla TV"));
                }
            });
            elenco.addView(r, Stile.margini(this, -1, -2, 0, 4));
        }
    }
}
