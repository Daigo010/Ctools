// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Telecomando: rotella tonda con OK al centro, tasti tondi, bilanciere del volume. */
public class TelecomandoActivity extends Activity {

    final Handler h = new Handler(Looper.getMainLooper());

    // icone
    static final String SU = "\uea62", GIU = "\uea5f", SX = "\uea60", DX = "\uea61";
    static final String INDIETRO = "\ueb77", HOME = "\ueac1", MENU = "\uec42";
    static final String PREC = "\ued48", PLAY = "\ued46", SUCC = "\ued49";
    static final String PIU = "\ueb0b", MENO = "\ueaf2", MUTO = "\ueb50", TESTO = "\uebd6", MOUSE = "\ueaf9", ACCENDI = "\ueb0d";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.schermata(this);
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(Stile.SFONDO);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Stile.dp(this, 12), 0, Stile.dp(this, 12), Stile.dp(this, 20));
        l.addView(Stile.testata(this, L.t("Telecomando")));

        // Indietro, Home, Menu
        LinearLayout r1 = new LinearLayout(this);
        r1.setGravity(Gravity.CENTER);
        r1.addView(tondo(INDIETRO, L.t("Indietro"), 4, false), Stile.lp(0, -2, 1));
        r1.addView(tondo(HOME, L.t("Home"), 3, false), Stile.lp(0, -2, 1));
        r1.addView(tondo(MENU, L.t("Menu"), 82, false), Stile.lp(0, -2, 1));
        l.addView(r1, Stile.margini(this, -1, -2, 0, 6));

        // rotella
        int d = Math.min(Stile.dp(this, 290), getResources().getDisplayMetrics().widthPixels - Stile.dp(this, 60));
        LinearLayout.LayoutParams lr = new LinearLayout.LayoutParams(d, d);
        lr.gravity = Gravity.CENTER_HORIZONTAL;
        lr.setMargins(0, Stile.dp(this, 14), 0, Stile.dp(this, 18));
        l.addView(rotella(d), lr);

        // play e volume
        LinearLayout r2 = new LinearLayout(this);
        r2.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout media = new LinearLayout(this);
        media.setGravity(Gravity.CENTER_VERTICAL);
        media.addView(tondo(PREC, null, 89, false));
        media.addView(tondo(PLAY, null, 85, true));
        media.addView(tondo(SUCC, null, 90, false));
        r2.addView(media, Stile.lp(0, -2, 1));
        r2.addView(bilanciere());
        l.addView(r2, Stile.margini(this, -1, -2, 0, 6));

        // riga strumenti
        LinearLayout r3 = new LinearLayout(this);
        r3.addView(piccolo(MUTO, L.t("Muto"), new View.OnClickListener() {
            @Override public void onClick(View v) { Cube.tasto(164); }
        }), Stile.margini(this, 0, -2, 1, 4));
        r3.addView(piccolo(TESTO, L.t("Testo"), new View.OnClickListener() {
            @Override public void onClick(View v) { MainActivity.incollaTesto(TelecomandoActivity.this); }
        }), Stile.margini(this, 0, -2, 1, 4));
        r3.addView(piccolo(MOUSE, L.t("Mouse"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent i = new Intent(TelecomandoActivity.this, SpecchioActivity.class);
                i.putExtra("mouse", true);
                startActivity(i);
            }
        }), Stile.margini(this, 0, -2, 1, 4));
        r3.addView(piccolo(ACCENDI, L.t("Accendi"), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Stile.dialogo(TelecomandoActivity.this, L.t("Accensione")).setItems(new String[]{"\ueaf8  " + L.t("Sospendi (schermo spento)"), "\ueb30  " + L.t("Riattiva")},
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface di, int w) { Cube.tasto(w == 0 ? 223 : 224); }
                        }).setNegativeButton(L.t("Annulla"), null).show();
            }
        }), Stile.margini(this, 0, -2, 1, 4));
        l.addView(r3, Stile.margini(this, -1, -2, 0, 6));

        sc.addView(l);
        setContentView(sc);
    }

    void vibra(View v) { v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); }

    /** tasto tondo con icona e scritta sotto */
    View tondo(String icona, String scritta, final int codice, boolean pieno) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        int s = Stile.dp(this, 64);
        TextView t = Stile.testo(this, icona, 28, pieno ? Stile.SFONDO : Stile.ARANCIO, false);
        Stile.icone(t, pieno ? Stile.SFONDO : Stile.ARANCIO);
        t.setText(icona);
        t.setGravity(Gravity.CENTER);
        if (pieno) Stile.pieno(t, 40); else Stile.sfondo(t, Stile.GRIGIO, 40);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(s, s);
        p.setMargins(Stile.dp(this, 5), 0, Stile.dp(this, 5), 0);
        c.addView(t, p);
        if (scritta != null) {
            TextView sc = Stile.testo(this, scritta, 14, Stile.TESTO2, false);
            sc.setGravity(Gravity.CENTER);
            sc.setPadding(0, Stile.dp(this, 5), 0, 0);
            c.addView(sc);
        }
        premi(t, codice, false);
        return c;
    }

    /** pressione con ripetizione se si tiene premuto */
    void premi(View v, final int codice, final boolean ripete) {
        final Runnable rip = new Runnable() {
            @Override public void run() { Cube.tasto(codice); h.postDelayed(this, 300); }
        };
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View x, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    x.setPressed(true);
                    vibra(x);
                    Cube.tasto(codice);
                    if (ripete) h.postDelayed(rip, 500);
                } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    x.setPressed(false);
                    h.removeCallbacks(rip);
                }
                return true;
            }
        });
    }

    /** rotella: tocchi il bordo per le frecce, il centro per OK */
    View rotella(final int d) {
        final FrameLayout f = new FrameLayout(this);
        f.setBackground(Stile.bordato(this, Stile.RIQUADRO, Stile.ARANCIO, d / 2f / getResources().getDisplayMetrics().density));
        String[] ic = {SU, GIU, SX, DX};
        int[] gr = {Gravity.TOP | Gravity.CENTER_HORIZONTAL, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL,
                Gravity.START | Gravity.CENTER_VERTICAL, Gravity.END | Gravity.CENTER_VERTICAL};
        int m = Stile.dp(this, 14);
        for (int k = 0; k < 4; k++) {
            TextView t = Stile.testo(this, ic[k], 38, Stile.ARANCIO, false);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-2, -2, gr[k]);
            p.setMargins(m, m, m, m);
            f.addView(t, p);
        }
        final TextView ok = Stile.testo(this, "OK", 30, Stile.SFONDO, true);
        ok.setTypeface(Typeface.DEFAULT_BOLD);
        ok.setGravity(Gravity.CENTER);
        ok.setBackground(Stile.tondo(this, Stile.ARANCIO, 200));
        final int dok = (int) (d * 0.42f);
        f.addView(ok, new FrameLayout.LayoutParams(dok, dok, Gravity.CENTER));

        final int[] attivo = {-1};
        final Runnable rip = new Runnable() {
            @Override public void run() {
                if (attivo[0] > 0) { Cube.tasto(attivo[0]); h.postDelayed(this, 300); }
            }
        };
        f.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    float cx = v.getWidth() / 2f, cy = v.getHeight() / 2f;
                    float dx = e.getX() - cx, dy = e.getY() - cy;
                    double dist = Math.sqrt(dx * dx + dy * dy);
                    if (dist > v.getWidth() / 2f + Stile.dp(TelecomandoActivity.this, 10)) return false;
                    int codice;
                    if (dist < dok / 2f) codice = 23;
                    else if (Math.abs(dx) > Math.abs(dy)) codice = dx > 0 ? 22 : 21;
                    else codice = dy > 0 ? 20 : 19;
                    vibra(v);
                    Cube.tasto(codice);
                    ok.setAlpha(codice == 23 ? 0.7f : 1f);
                    if (codice != 23) { attivo[0] = codice; h.postDelayed(rip, 500); }
                } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    attivo[0] = -1;
                    h.removeCallbacks(rip);
                    ok.setAlpha(1f);
                }
                return true;
            }
        });
        return f;
    }

    /** bilanciere del volume: + sopra, − sotto */
    View bilanciere() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        v.setBackground(Stile.bordato(this, Stile.RIQUADRO, Stile.BORDO, 40));
        TextView piu = Stile.testo(this, PIU, 30, Stile.ARANCIO, false);
        piu.setGravity(Gravity.CENTER);
        TextView vol = Stile.testo(this, "VOL", 13, Stile.TESTO2, true);
        vol.setGravity(Gravity.CENTER);
        TextView meno = Stile.testo(this, MENO, 30, Stile.ARANCIO, false);
        meno.setGravity(Gravity.CENTER);
        int w = Stile.dp(this, 70);
        v.addView(piu, new LinearLayout.LayoutParams(w, Stile.dp(this, 58)));
        v.addView(vol);
        v.addView(meno, new LinearLayout.LayoutParams(w, Stile.dp(this, 58)));
        premi(piu, 24, true);
        premi(meno, 25, true);
        return v;
    }

    View piccolo(String icona, String scritta, View.OnClickListener az) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setPadding(0, Stile.dp(this, 10), 0, Stile.dp(this, 10));
        Stile.sfondo(c, Stile.GRIGIO, 14);
        TextView i = Stile.testo(this, icona, 24, Stile.ARANCIO, false);
        i.setGravity(Gravity.CENTER);
        TextView s = Stile.testo(this, scritta, 14, Stile.TESTO, true);
        s.setGravity(Gravity.CENTER);
        Stile.adatta(s, (Stile.largoSchermo(this) - Stile.dp(this, 72)) / 4, false);
        c.addView(i);
        c.addView(s);
        c.setOnClickListener(az);
        return c;
    }

    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent e) {
        // anche i tasti del volume del telefono comandano il volume della Cube
        int k = e.getKeyCode();
        if (k == android.view.KeyEvent.KEYCODE_VOLUME_UP || k == android.view.KeyEvent.KEYCODE_VOLUME_DOWN) {
            if (e.getAction() == android.view.KeyEvent.ACTION_DOWN) Cube.tasto(k == android.view.KeyEvent.KEYCODE_VOLUME_UP ? 24 : 25);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
}
