// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;

/**
 * Lingue. Nel codice le scritte sono in italiano: L.t("Annulla") dà la traduzione presa da assets/lingue/CODICE.json.
 * Per aggiungere una lingua: un file nuovo in assets/lingue e una riga in LINGUE.
 */
public class L {

    static final String[][] LINGUE = {
            {"it", "Italiano"}, {"en", "English"}, {"de", "Deutsch"}, {"es", "Español"}, {"fr", "Français"},
            {"pt", "Português"}, {"ja", "日本語 (beta)"}, {"hi", "हिन्दी (beta)"},
    };

    static volatile String lingua = "it";
    static volatile HashMap<String, String> parole = new HashMap<String, String>();

    /** lingua scelta a mano, "" = come il telefono */
    static String scelta(Context c) { return Cube.pref(c).getString("lingua", ""); }

    static String nome(String cod) {
        for (String[] l : LINGUE) if (l[0].equals(cod)) return l[1];
        return cod;
    }

    static boolean conosco(String cod) {
        for (String[] l : LINGUE) if (l[0].equals(cod)) return true;
        return false;
    }

    /** prepara la lingua giusta (non fa nulla se è già quella) */
    static synchronized void usa(Context c) {
        String l = scelta(c);
        if (!conosco(l)) l = Locale.getDefault().getLanguage();
        if (!conosco(l)) l = "en";
        if (l.equals(lingua)) return;
        HashMap<String, String> m = new HashMap<String, String>();
        if (!l.equals("it")) {
            try {
                InputStream in = c.getAssets().open("lingue/" + l + ".json");
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                in.close();
                JSONObject o = new JSONObject(b.toString("UTF-8"));
                for (Iterator<String> i = o.keys(); i.hasNext(); ) { String k = i.next(); m.put(k, o.getString(k)); }
            } catch (Exception e) { return; } // file rovinato: resta la lingua di prima
        }
        parole = m;
        lingua = l;
    }

    static Locale locale() {
        Locale d = Locale.getDefault();
        return d.getLanguage().equals(lingua) ? d : new Locale(lingua);
    }

    static String t(String s) {
        String x = parole.get(s);
        return x == null ? s : x;
    }

    /** {0}, {1}… vengono sostituiti dai valori */
    static String t(String s, Object... v) {
        String x = t(s);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < x.length(); i++) {
            char ch = x.charAt(i);
            if (ch == '{' && i + 2 < x.length() && x.charAt(i + 2) == '}' && Character.isDigit(x.charAt(i + 1)) && x.charAt(i + 1) - '0' < v.length) {
                b.append(v[x.charAt(i + 1) - '0']);
                i += 2;
            } else b.append(ch);
        }
        return b.toString();
    }
}
