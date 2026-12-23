// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.TransformationMethod;
import android.text.style.MetricAffectingSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Grafica "neon": fondo scuro, bordi sottili, un colore acceso, icone disegnate. I colori si scelgono (TEMI). */
public class Stile {

    // nome, sfondo, riquadro, riquadro 2, bordo, colore acceso, colore chiaro, fondo della Shell
    static final String[][] TEMI = {
            {"Arancio su carbone", "#15171B", "#202227", "#26292F", "#3F3F46", "#FB923C", "#FDBA74", "#0E0F12"},
            {"Azzurro su blu notte", "#0B1430", "#16224A", "#1C2A58", "#34467F", "#4FB8FF", "#A5DBFF", "#070D21"},
            {"Verde su nero", "#0A0D0B", "#151C18", "#1B241F", "#33443A", "#3DDC84", "#9BF0C0", "#050706"},
            {"Viola su blu scuro", "#120F26", "#1F1A3D", "#27214B", "#453B78", "#B28CFF", "#D8C5FF", "#0B0919"},
            {"Rosso su grigio scuro", "#19181A", "#262426", "#2D2A2D", "#4A4447", "#FF6B5E", "#FFB3AB", "#100F10"},
            {"Oro su nero", "#0D0C09", "#1C1A14", "#24211A", "#484132", "#EFC14A", "#F8DF9C", "#070604"},
    };

    static int tema = -1;
    static int SFONDO, RIQUADRO, RIQUADRO2, BORDO, ARANCIO, ARANCIO2, FONDO_SHELL; // ARANCIO = il colore acceso del tema scelto
    static final int TESTO = Color.WHITE;
    static final int TESTO2 = Color.parseColor("#A9A9AE");
    static final int VERDE_OK = Color.parseColor("#4ADE80");
    static final int ROSSO = Color.parseColor("#F87171");

    // nomi vecchi: ora sono solo bordo acceso o bordo grigio
    static int BLU, VERDE, AZZURRO, VIOLA, ROSA, GIALLO, GRIGIO;

    static { usaTema(0); }

    static void usaTema(int n) {
        if (n < 0 || n >= TEMI.length) n = 0;
        tema = n;
        String[] t = TEMI[n];
        SFONDO = Color.parseColor(t[1]);
        RIQUADRO = Color.parseColor(t[2]);
        RIQUADRO2 = Color.parseColor(t[3]);
        BORDO = Color.parseColor(t[4]);
        ARANCIO = Color.parseColor(t[5]);
        ARANCIO2 = Color.parseColor(t[6]);
        FONDO_SHELL = Color.parseColor(t[7]);
        BLU = VERDE = AZZURRO = ARANCIO;
        VIOLA = ROSA = GIALLO = GRIGIO = BORDO;
    }

    // ---------- icone (font Tabler, solo le icone usate) ----------
    static Typeface ICONE;

    static void init(Context c) {
        if (ICONE == null) {
            try { ICONE = Typeface.createFromAsset(c.getAssets(), "icone.ttf"); } catch (Exception ignored) { }
        }
    }

    static boolean icona(char ch) { return ch >= 0xE000 && ch <= 0xF8FF; }

    static class IconaSpan extends MetricAffectingSpan {
        final Integer colore;
        IconaSpan(Integer colore) { this.colore = colore; }
        void applica(TextPaint p) {
            if (ICONE != null) p.setTypeface(ICONE);
        }
        @Override public void updateMeasureState(TextPaint p) { applica(p); }
        @Override public void updateDrawState(TextPaint p) {
            applica(p);
            if (colore != null) p.setColor(colore);
        }
    }

    /** trasforma i simboli delle icone nel testo in icone disegnate */
    static CharSequence i(CharSequence s, Integer coloreIcone) {
        if (s == null) return null;
        SpannableString sp = null;
        for (int k = 0; k < s.length(); k++) {
            if (icona(s.charAt(k))) {
                if (sp == null) sp = new SpannableString(s);
                sp.setSpan(new IconaSpan(coloreIcone), k, k + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return sp == null ? s : sp;
    }

    static CharSequence i(CharSequence s) { return i(s, ARANCIO); }

    static String senzaIcone(String s) {
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) if (!icona(ch)) b.append(ch);
        return b.toString().trim();
    }

    /** ogni testo messo in questa scritta mostra le icone disegnate */
    static class ConIcone implements TransformationMethod {
        final Integer colore;
        ConIcone(Integer colore) { this.colore = colore; }
        @Override public CharSequence getTransformation(CharSequence source, View view) { return i(source, colore); }
        @Override public void onFocusChanged(View view, CharSequence sourceText, boolean focused, int direction, Rect r) { }
    }

    static void icone(TextView t, Integer colore) {
        t.setTransformationMethod(new ConIcone(colore));
    }

    // ---------- forme ----------
    static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
    }

    static GradientDrawable tondo(Context c, int colore, float raggio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(colore);
        g.setCornerRadius(dp(c, raggio));
        return g;
    }

    static GradientDrawable bordato(Context c, int riempimento, int bordo, float raggio) {
        GradientDrawable g = tondo(c, riempimento, raggio);
        g.setStroke(Math.max(2, dp(c, 1.5f)), bordo);
        return g;
    }

    /** riquadro con bordo: arancio = fondo trasparente, grigio = fondo grigio scuro */
    static void sfondo(View v, int colore, float raggio) {
        Context c = v.getContext();
        GradientDrawable g;
        if (colore == RIQUADRO || colore == RIQUADRO2 || colore == SFONDO) g = tondo(c, colore, raggio);
        else if (colore == ARANCIO || colore == ROSSO) g = bordato(c, SFONDO, colore, raggio);
        else g = bordato(c, RIQUADRO, colore, raggio);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf((ARANCIO & 0x00FFFFFF) | 0x44000000), g, null));
    }

    /** riquadro pieno (scheda attiva, pulsante principale): arancio con scritta scura */
    static void pieno(View v, float raggio) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55FFFFFF), tondo(v.getContext(), ARANCIO, raggio), null));
    }

    static TextView testo(Context c, String s, float sp, int colore, boolean grassetto) {
        TextView t = new TextView(c);
        icone(t, ARANCIO);
        t.setTextLocale(L.locale());
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(colore);
        if (grassetto) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    /** pulsante grande: icona arancio in alto a sinistra, scritta bianca sotto */
    static LinearLayout pulsante(Context c, String icona, String scritta, int colore, View.OnClickListener az) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        int p = dp(c, 14);
        l.setPadding(p, dp(c, 16), p, dp(c, 16));
        sfondo(l, colore, 18);
        TextView i = testo(c, icona, 30, ARANCIO, false);
        TextView s = testo(c, scritta, 18, TESTO, true);
        s.setPadding(0, dp(c, 6), 0, 0);
        l.addView(i);
        l.addView(s);
        l.setOnClickListener(az);
        l.setClickable(true);
        return l;
    }

    /** colori della scritta del pulsante grande (per quando diventa pieno) */
    static void colorePulsante(LinearLayout l, boolean pieno) {
        ((TextView) l.getChildAt(0)).setTextColor(pieno ? SFONDO : ARANCIO);
        ((TextView) l.getChildAt(1)).setTextColor(pieno ? SFONDO : TESTO);
        icone((TextView) l.getChildAt(0), pieno ? SFONDO : ARANCIO);
    }

    static Button bottone(Context c, String scritta, int colore, View.OnClickListener az) {
        Button b = new Button(c);
        b.setAllCaps(false);
        icone(b, ARANCIO);
        b.setTextLocale(L.locale());
        b.setText(scritta);
        b.setTextSize(18);
        b.setTextColor(TESTO);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        b.setMinHeight(dp(c, 56));
        sfondo(b, colore, 14);
        b.setStateListAnimator(null);
        b.setOnClickListener(az);
        return b;
    }

    /** pulsante principale: pieno arancio, scritta scura */
    static void principale(Button b, boolean si) {
        if (si) {
            pieno(b, 14);
            b.setTextColor(SFONDO);
            icone(b, SFONDO);
        } else {
            sfondo(b, BORDO, 14);
            b.setTextColor(TESTO);
            icone(b, ARANCIO);
        }
        b.setText(b.getText());
    }

    static EditText campo(Context c, String suggerimento) {
        EditText e = new EditText(c);
        e.setHint(i(suggerimento));
        e.setTextSize(20);
        e.setTextColor(TESTO);
        e.setHintTextColor(TESTO2);
        e.setSingleLine(true);
        int p = dp(c, 14);
        e.setPadding(p, p, p, p);
        e.setBackground(bordato(c, RIQUADRO, BORDO, 14));
        return e;
    }

    static LinearLayout.LayoutParams lp(int w, int h, float peso) {
        return new LinearLayout.LayoutParams(w, h, peso);
    }

    static LinearLayout.LayoutParams margini(Context c, int w, int h, float peso, int m) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(w, h, peso);
        int x = dp(c, m);
        l.setMargins(x, x, x, x);
        return l;
    }

    /** larghezza dello schermo tenuto in verticale, in pixel */
    static int largoSchermo(Context c) { return dp(c, c.getResources().getConfiguration().smallestScreenWidthDp); }

    /** rimpicciolisce la scritta finché la parola più lunga (o tutta la riga) ci sta: serve per le lingue con parole lunghe */
    static void adatta(TextView t, int largo, boolean tutta) {
        String s = senzaIcone(t.getText().toString());
        String[] parole = tutta ? new String[]{s} : s.split("\\s+");
        TextPaint p = new TextPaint(t.getPaint());
        float dim = t.getTextSize(), minimo = dim * 0.6f;
        while (dim > minimo) {
            p.setTextSize(dim);
            float max = 0;
            for (String x : parole) max = Math.max(max, p.measureText(x));
            if (max <= largo) break;
            dim -= 1;
        }
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, dim);
    }

    /** riga con N pulsanti uguali */
    static LinearLayout riga(Context c, View... v) {
        LinearLayout r = new LinearLayout(c);
        r.setOrientation(LinearLayout.HORIZONTAL);
        int largo = largoSchermo(c) / v.length - dp(c, 10) - dp(c, 20) / v.length;
        for (View x : v) {
            TextView t = x instanceof TextView ? (TextView) x : x instanceof LinearLayout && ((LinearLayout) x).getChildCount() > 1 ? (TextView) ((LinearLayout) x).getChildAt(1) : null;
            if (t != null) adatta(t, largo - x.getPaddingLeft() - x.getPaddingRight(), false);
        }
        for (View x : v) r.addView(x, margini(c, 0, ViewGroup.LayoutParams.MATCH_PARENT, 1, 5)); // tutti alti uguali
        return r;
    }

    /** un tocco = una volta; tenuto premuto si ripete finché non si lascia */
    static void ripeti(final Button b, final Runnable r) {
        final Runnable giro = new Runnable() {
            @Override public void run() {
                if (!b.isPressed() || !b.isAttachedToWindow()) return;
                r.run();
                b.postDelayed(this, 120);
            }
        };
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { r.run(); } });
        b.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { b.removeCallbacks(giro); b.post(giro); return true; } });
    }

    static void avviso(Context c, String s) {
        Toast.makeText(c, senzaIcone(s), Toast.LENGTH_LONG).show();
    }

    /** finestre con le icone disegnate nel titolo, nel messaggio e nelle voci */
    static class Dialogo extends AlertDialog.Builder {
        Dialogo(Context c) { super(c, android.R.style.Theme_DeviceDefault_Dialog_Alert); }
        @Override public AlertDialog.Builder setTitle(CharSequence t) { return super.setTitle(i(t)); }
        @Override public AlertDialog.Builder setMessage(CharSequence t) { return super.setMessage(i(t)); }
        @Override public AlertDialog.Builder setItems(CharSequence[] v, DialogInterface.OnClickListener l) {
            CharSequence[] o = new CharSequence[v.length];
            for (int k = 0; k < v.length; k++) o[k] = i(v[k]);
            return super.setItems(o, l);
        }
        @Override public AlertDialog.Builder setPositiveButton(CharSequence t, DialogInterface.OnClickListener l) { return super.setPositiveButton(senzaIcone(t.toString()), l); }
    }

    static AlertDialog.Builder dialogo(Activity a, String titolo) {
        init(a);
        return new Dialogo(a).setTitle(titolo);
    }

    static void conferma(Activity a, String domanda, String si, final Runnable azione) {
        dialogo(a, domanda)
                .setPositiveButton(si, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { azione.run(); }
                })
                .setNegativeButton(L.t("Annulla"), null)
                .show();
    }

    static String misura(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(L.locale(), "%.0f KB", b / 1024.0);
        if (b < 1024L * 1024 * 1024) return String.format(L.locale(), "%.1f MB", b / 1048576.0);
        return String.format(L.locale(), "%.2f GB", b / 1073741824.0);
    }

    /** barra in alto con freccia indietro e titolo */
    static LinearLayout testata(final Activity a, String titolo) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(a, 8), dp(a, 10), dp(a, 8), dp(a, 10));
        Button b = bottone(a, "", BORDO, new View.OnClickListener() {
            @Override public void onClick(View v) { a.finish(); }
        });
        b.setTextSize(26);
        b.setPadding(0, 0, 0, 0);
        r.addView(b, new LinearLayout.LayoutParams(dp(a, 60), dp(a, 56)));
        TextView t = testo(a, titolo, 24, TESTO, true);
        t.setPadding(dp(a, 14), 0, 0, 0);
        r.addView(t, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        return r;
    }

    static void schermata(Activity a) {
        L.usa(a);
        init(a);
        a.getWindow().setStatusBarColor(SFONDO);
        a.getWindow().setNavigationBarColor(SFONDO);
        a.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(SFONDO));
    }
}
