// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Specchio schermo: lo schermo della TV sul telefono (immagini una dopo l'altra, va un po' a scatti).
 * Toccando l'immagine si tocca la TV (mouse): tocco = clic, trascina = scorri, tieni premuto = pressione lunga.
 */
public class SpecchioActivity extends Activity {

    ImageView immagine;
    TextView stato;
    volatile boolean attivo;
    volatile int tvL = 1920, tvA = 1080;
    float x0, y0;
    long t0;
    int fotogrammi;
    long inizioConta;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.schermata(this);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        boolean mouse = getIntent().getBooleanExtra("mouse", false);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(Stile.SFONDO);
        l.addView(Stile.testata(this, mouse ? "\ueaf9 " + L.t("Mouse") : "\ued18 " + L.t("Specchio schermo")));
        stato = Stile.testo(this, "\uef93 " + L.t("Aspetto la prima immagine…"), 16, Stile.TESTO2, false);
        stato.setPadding(Stile.dp(this, 14), 0, Stile.dp(this, 14), Stile.dp(this, 6));
        l.addView(stato);
        immagine = new ImageView(this);
        immagine.setScaleType(ImageView.ScaleType.FIT_CENTER);
        immagine.setBackgroundColor(0xFF000000);
        immagine.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) { return tocco(e); }
        });
        l.addView(immagine, Stile.lp(-1, 0, 1));
        TextView aiuto = Stile.testo(this, L.t("Tocca l'immagine = clic sulla TV · trascina = scorri · tieni premuto = pressione lunga"), 15, Stile.TESTO2, false);
        aiuto.setPadding(Stile.dp(this, 14), Stile.dp(this, 6), Stile.dp(this, 14), 0);
        l.addView(aiuto);
        l.addView(Stile.riga(this,
                tasto("\ueb77 " + L.t("Indietro"), 4), tasto("\ueac1 " + L.t("Home"), 3), tasto("\ued46", 85), tasto("\uec42", 82)));
        setContentView(l);
    }

    android.widget.Button tasto(final String s, final int k) {
        return Stile.bottone(this, s, Stile.GRIGIO, new View.OnClickListener() {
            @Override public void onClick(View v) { Cube.tasto(k); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        attivo = true;
        new Thread(new Runnable() { @Override public void run() { ciclo(); } }).start();
    }

    @Override
    protected void onPause() {
        attivo = false;
        super.onPause();
    }

    void ciclo() {
        try {
            String w = Cube.adb != null ? Cube.adb.shell("wm size") : "";
            int i = w.lastIndexOf(':');
            if (i > 0) {
                String[] p = w.substring(i + 1).trim().split("x");
                tvL = Integer.parseInt(p[0].trim());
                tvA = Integer.parseInt(p[1].trim().split("\\s")[0]);
            }
        } catch (Exception ignored) { }
        inizioConta = System.currentTimeMillis();
        while (attivo) {
            Adb a = Cube.adb;
            if (a == null || !a.vivo) {
                scrivi(Cube.voluto ? "\uef93 " + L.t("Mi collego…") : L.t("Cube non collegata"));
                try { Thread.sleep(1000); } catch (InterruptedException ignored) { }
                continue;
            }
            try {
                byte[] png = a.exec("screencap -p");
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 2;
                final Bitmap bmp = BitmapFactory.decodeByteArray(png, 0, png.length, o);
                if (bmp == null) { scrivi(L.t("La Cube non dà l'immagine")); Thread.sleep(1000); continue; }
                fotogrammi++;
                long dt = System.currentTimeMillis() - inizioConta;
                final String f = dt > 0 ? String.format(L.locale(), "%.1f", fotogrammi * 1000.0 / dt) : "";
                Cube.ui.post(new Runnable() {
                    @Override public void run() {
                        if (!attivo) return;
                        immagine.setImageBitmap(bmp);
                        stato.setText("\uefb1 " + L.t("In diretta · {0} immagini al secondo · i video protetti appaiono neri", f));
                    }
                });
            } catch (Exception e) {
                scrivi(L.t("Errore: {0}", e.getMessage()));
                try { Thread.sleep(1000); } catch (InterruptedException ignored) { }
            }
        }
    }

    void scrivi(final String s) {
        Cube.ui.post(new Runnable() { @Override public void run() { stato.setText(s); } });
    }

    /** da punto sul telefono a punto sulla TV */
    int[] suTv(float x, float y) {
        if (immagine.getDrawable() == null) return null;
        Matrix m = new Matrix();
        if (!immagine.getImageMatrix().invert(m)) return null;
        float[] p = {x, y};
        m.mapPoints(p);
        int dw = immagine.getDrawable().getIntrinsicWidth(), dh = immagine.getDrawable().getIntrinsicHeight();
        if (p[0] < 0 || p[1] < 0 || p[0] > dw || p[1] > dh) return null;
        return new int[]{Math.round(p[0] * tvL / dw), Math.round(p[1] * tvA / dh)};
    }

    boolean tocco(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            x0 = e.getX(); y0 = e.getY(); t0 = System.currentTimeMillis();
        } else if (e.getAction() == MotionEvent.ACTION_UP) {
            int[] a = suTv(x0, y0), b = suTv(e.getX(), e.getY());
            if (a == null) return true;
            long durata = System.currentTimeMillis() - t0;
            float spost = Math.abs(e.getX() - x0) + Math.abs(e.getY() - y0);
            if (spost < Stile.dp(this, 12)) {
                if (durata > 600) Cube.scriviTasti("input swipe " + a[0] + " " + a[1] + " " + a[0] + " " + a[1] + " 900\n");
                else Cube.scriviTasti("input tap " + a[0] + " " + a[1] + "\n");
            } else if (b != null) {
                Cube.scriviTasti("input swipe " + a[0] + " " + a[1] + " " + b[0] + " " + b[1] + " " + Math.max(150, Math.min(1500, durata)) + "\n");
            }
            immagine.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
        }
        return true;
    }
}
