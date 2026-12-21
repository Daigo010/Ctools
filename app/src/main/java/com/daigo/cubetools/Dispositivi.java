// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;

/** Elenco dei dispositivi (Cube, Fire TV, tablet…): nome, indirizzo e numero di serie. */
public class Dispositivi {

    static class D {
        String nome = "", ip = "", serie = "";
        boolean nomeMio; // nome scelto a mano: non si cambia da solo
        String chiave() { return serie.length() > 0 ? serie : ip; }
        String titolo() { return nome.length() > 0 ? nome : L.t("Dispositivo {0}", ip); }
    }

    static synchronized ArrayList<D> elenco(Context c) {
        ArrayList<D> l = new ArrayList<D>();
        SharedPreferences p = Cube.pref(c);
        String s = p.getString("dispositivi", null);
        if (s == null) {
            // prima volta con la 1.5: prende la Cube già salvata dalla versione vecchia
            D d = new D();
            d.ip = p.getString("ip", "");
            d.nome = p.getString("nome", "");
            d.serie = p.getString("serie", "");
            if (d.ip.length() > 0) l.add(d);
            return l;
        }
        try {
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                D d = new D();
                d.nome = o.optString("nome");
                d.ip = o.optString("ip");
                d.serie = o.optString("serie");
                d.nomeMio = o.optBoolean("mio");
                l.add(d);
            }
        } catch (Exception ignored) { }
        return l;
    }

    static synchronized void salva(Context c, ArrayList<D> l) {
        JSONArray a = new JSONArray();
        try {
            for (D d : l) a.put(new JSONObject().put("nome", d.nome).put("ip", d.ip).put("serie", d.serie).put("mio", d.nomeMio));
        } catch (Exception ignored) { }
        Cube.pref(c).edit().putString("dispositivi", a.toString()).apply();
    }

    static synchronized D attuale(Context c) {
        ArrayList<D> l = elenco(c);
        String k = Cube.pref(c).getString("attuale", "");
        for (D d : l) if (d.chiave().equals(k)) return d;
        return l.isEmpty() ? null : l.get(0);
    }

    static synchronized void scegli(Context c, D d) {
        Cube.pref(c).edit().putString("attuale", d.chiave()).putString("ip", d.ip).apply();
    }

    /** dopo un collegamento riuscito: aggiorna il dispositivo o lo aggiunge */
    static synchronized D registra(Context c, String ip, String nome, String serie) {
        ArrayList<D> l = elenco(c);
        D t = null;
        if (serie.length() > 0) for (D d : l) if (d.serie.equals(serie)) { t = d; break; }
        if (t == null) for (D d : l) if (d.ip.equals(ip) && (d.serie.length() == 0 || serie.length() == 0)) { t = d; break; }
        if (t == null) { t = new D(); l.add(t); }
        t.ip = ip;
        if (serie.length() > 0) t.serie = serie;
        if (!t.nomeMio && nome.length() > 0) t.nome = nome;
        salva(c, l);
        scegli(c, t);
        return t;
    }

    static synchronized void rinomina(Context c, String chiave, String nome) {
        ArrayList<D> l = elenco(c);
        for (D d : l) if (d.chiave().equals(chiave)) { d.nome = nome; d.nomeMio = true; }
        salva(c, l);
    }

    static synchronized void togli(Context c, String chiave) {
        ArrayList<D> l = elenco(c);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).chiave().equals(chiave)) l.remove(i);
        salva(c, l);
    }
}
