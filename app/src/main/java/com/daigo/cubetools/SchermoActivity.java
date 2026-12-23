// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Sposta o rimpicciolisce tutta l'immagine della TV, per esempio per evitare una macchia. */
public class SchermoActivity extends Activity {

    static final String ICONA = "\ued18";

    final Posto posto = new Posto();
    boolean letto, leggo;   // so dove sta adesso l'immagine
    boolean mando;          // un comando è in viaggio
    String mandato = "";
    Mini mini;
    TextView nota;

    final Runnable ascolto = new Runnable() { @Override public void run() { if (!letto) leggi(); } };

    interface Mossa { void fai(); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.schermata(this);
        LinearLayout tutto = new LinearLayout(this), l = new LinearLayout(this);
        tutto.setOrientation(LinearLayout.VERTICAL);
        tutto.setBackgroundColor(Stile.SFONDO);
        tutto.addView(Stile.testata(this, ICONA + " " + L.t("Posizione dello schermo")));
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(Stile.dp(this, 8), 0, Stile.dp(this, 8), Stile.dp(this, 30));
        TextView t = Stile.testo(this, L.t("Guarda la TV e sposta l'immagine con le frecce. Se tieni premuto continua."), 17, Stile.TESTO2, false);
        t.setPadding(Stile.dp(this, 8), 0, Stile.dp(this, 8), Stile.dp(this, 6));
        l.addView(t);
        mini = new Mini(this);
        LinearLayout.LayoutParams pm = new LinearLayout.LayoutParams(Stile.dp(this, 240), Stile.dp(this, 135));
        pm.gravity = Gravity.CENTER_HORIZONTAL;
        l.addView(mini, pm);
        nota = Stile.testo(this, "", 17, Stile.TESTO2, true);
        nota.setGravity(Gravity.CENTER);
        nota.setMinLines(2);
        l.addView(nota);
        l.addView(Stile.riga(this, vuoto(), freccia("\uea62", "Su", 0, -1), vuoto()));
        l.addView(Stile.riga(this, freccia("\uea60", "Sinistra", -1, 0), vuoto(), freccia("\uea61", "Destra", 1, 0)));
        l.addView(Stile.riga(this, vuoto(), freccia("\uea5f", "Giù", 0, 1), vuoto()));
        l.addView(Stile.riga(this, tasto("\ueaf2 " + L.t("Più piccola"), false, new Mossa() { @Override public void fai() { posto.grandezza(-1); } }),
                tasto("\ueb0b " + L.t("Più grande"), false, new Mossa() { @Override public void fai() { posto.grandezza(1); } })));
        l.addView(Stile.riga(this, Stile.bottone(this, "\ueb13 " + L.t("Rimetti normale"), Stile.GRIGIO, new View.OnClickListener() {
            @Override public void onClick(View v) { muovi(new Mossa() { @Override public void fai() { posto.normale(); } }); }
        })));
        ScrollView s = new ScrollView(this);
        s.addView(l);
        tutto.addView(s, Stile.lp(-1, 0, 1));
        setContentView(tutto);
        Cube.ascoltatori.add(ascolto);
        scrivi();
        leggi();
    }

    @Override
    protected void onDestroy() {
        Cube.ascoltatori.remove(ascolto);
        super.onDestroy();
    }

    View vuoto() { return new View(this); }

    Button freccia(String icona, String nome, final int dx, final int dy) {
        Button b = tasto(icona, true, new Mossa() { @Override public void fai() { posto.sposta(dx * posto.passo(), dy * posto.passo()); } });
        b.setTextSize(34);
        b.setMinHeight(Stile.dp(this, 76));
        b.setContentDescription(L.t(nome));
        return b;
    }

    /** un tocco = una mossa; tenuto premuto si ripete */
    Button tasto(String scritta, boolean pieno, final Mossa m) {
        final Button b = Stile.bottone(this, scritta, Stile.GRIGIO, new View.OnClickListener() { @Override public void onClick(View v) { muovi(m); } });
        if (pieno) Stile.principale(b, true);
        final Runnable ripeti = new Runnable() {
            @Override public void run() {
                if (!b.isPressed() || !b.isAttachedToWindow() || !muovi(m)) return;
                b.postDelayed(this, 120);
            }
        };
        b.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { b.post(ripeti); return true; } });
        b.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL) b.removeCallbacks(ripeti);
                return false;
            }
        });
        return b;
    }

    boolean muovi(Mossa m) {
        if (!Cube.collegata() || !letto) {
            Stile.avviso(this, Cube.collegata() ? L.t("Un attimo, leggo la posizione…") : L.t("Cube non collegata"));
            if (Cube.collegata()) leggi();
            return false;
        }
        m.fai();
        scrivi();
        manda();
        return true;
    }

    void scrivi() {
        mini.invalidate();
        if (!letto) { nota.setText(L.t(Cube.collegata() ? "Un attimo, leggo la posizione…" : "Mi collego…")); nota.setTextColor(Stile.TESTO2); return; }
        nota.setText(L.t(posto.esce() ? "Un pezzo dell'immagine esce dallo schermo." : "L'immagine è tutta dentro lo schermo."));
        nota.setTextColor(posto.esce() ? Stile.ARANCIO : Stile.VERDE_OK);
    }

    void leggi() {
        if (leggo || !Cube.collegata()) return;
        leggo = true;
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception { return a.shell(Posto.CHIEDI, 15000); }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                leggo = false;
                if (isDestroyed()) return;
                letto = posto.leggi(r);
                if (letto) { mandato = posto.comando(); scrivi(); }
                else { nota.setText(L.t("Questo dispositivo non permette di spostare l'immagine.")); nota.setTextColor(Stile.ROSSO); }
            }
            @Override public void errore(String e) {
                leggo = false;
                if (isDestroyed()) return;
                nota.setText(L.t("Errore: {0}", e));
                nota.setTextColor(Stile.ROSSO);
            }
        });
    }

    /** un comando alla volta: se intanto si preme ancora, dopo parte solo l'ultima posizione */
    void manda() {
        final String c = posto.comando();
        if (mando || c.equals(mandato)) return;
        mando = true;
        Cube.fai(new Cube.Lavoro<String>() {
            @Override public String fai(Adb a) throws Exception { return a.shell(c + " 2>&1", 15000); }
        }, new Cube.Risultato<String>() {
            @Override public void ok(String r) {
                mando = false;
                if (r.trim().length() > 0) { // "wm" risponde solo quando qualcosa non va
                    letto = false;
                    if (isDestroyed()) return;
                    nota.setText(L.t("Questo dispositivo non permette di spostare l'immagine."));
                    nota.setTextColor(Stile.ROSSO);
                    return;
                }
                mandato = c;
                manda();
            }
            @Override public void errore(String e) {
                mando = false;
                letto = false; // non so se è arrivato: al ritorno della linea lo rileggo
                if (isDestroyed()) return;
                nota.setText(L.t("Errore: {0}", e));
                nota.setTextColor(Stile.ROSSO);
            }
        });
    }

    /** la TV in piccolo, con un po' di spazio intorno per vedere cosa esce */
    class Mini extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Mini(Context c) { super(c); }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), k = Math.min(w / posto.largo, h / posto.alto) * 0.86f, r = Stile.dp(getContext(), 3);
            float x = (w - posto.largo * k) / 2, y = (h - posto.alto * k) / 2;
            RectF tv = new RectF(x, y, x + posto.largo * k, y + posto.alto * k);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            c.drawRoundRect(tv, r, r, p);
            if (letto) {
                RectF im = new RectF(x + posto.sin * k, y + posto.su * k, x + (posto.largo - posto.des) * k, y + (posto.alto - posto.giu) * k);
                p.setColor((Stile.ARANCIO & 0xFFFFFF) | 0x80000000);
                c.drawRect(im, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Stile.dp(getContext(), 2));
            p.setColor(Stile.TESTO);
            c.drawRoundRect(tv, r, r, p);
        }
    }
}
