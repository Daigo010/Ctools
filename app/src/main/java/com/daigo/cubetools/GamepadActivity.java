// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** Gamepad per i giochi della Cube: telefono in orizzontale, croce a sinistra e A B X Y a destra. */
public class GamepadActivity extends Activity {

    final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        Stile.schermata(this);
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.VERTICAL);
        r.setBackgroundColor(Stile.SFONDO);
        int p = Stile.dp(this, 10);
        r.setPadding(p, p, p, p);

        LinearLayout sopra = new LinearLayout(this);
        sopra.addView(tasto("L1", 102, Stile.GRIGIO), Stile.margini(this, 0, -2, 1, 4));
        Button esci = Stile.bottone(this, "\ueb55 " + L.t("Esci"), Stile.ROSSO, new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        sopra.addView(tasto("Select", 109, Stile.GRIGIO), Stile.margini(this, 0, -2, 1, 4));
        sopra.addView(esci, Stile.margini(this, 0, -2, 1, 4));
        sopra.addView(tasto("Start", 108, Stile.GRIGIO), Stile.margini(this, 0, -2, 1, 4));
        sopra.addView(tasto("R1", 103, Stile.GRIGIO), Stile.margini(this, 0, -2, 1, 4));
        r.addView(sopra);

        LinearLayout centro = new LinearLayout(this);
        centro.setGravity(Gravity.CENTER_VERTICAL);
        centro.addView(croce(new String[]{"\uea62", "\uea60", "\uea61", "\uea5f"}, new int[]{19, 21, 22, 20}, new int[]{Stile.BLU, Stile.BLU, Stile.BLU, Stile.BLU}), Stile.lp(0, -1, 1));
        LinearLayout mezzo = new LinearLayout(this);
        mezzo.setOrientation(LinearLayout.VERTICAL);
        mezzo.setGravity(Gravity.CENTER);
        mezzo.addView(tasto("\ueb77", 4, Stile.GRIGIO), new LinearLayout.LayoutParams(Stile.dp(this, 80), Stile.dp(this, 60)));
        View spazio = new View(this);
        mezzo.addView(spazio, new LinearLayout.LayoutParams(1, Stile.dp(this, 14)));
        mezzo.addView(tasto("\ueac1", 3, Stile.GRIGIO), new LinearLayout.LayoutParams(Stile.dp(this, 80), Stile.dp(this, 60)));
        centro.addView(mezzo, Stile.lp(-2, -1, 0));
        centro.addView(croce(new String[]{"Y", "X", "B", "A"}, new int[]{100, 99, 97, 96},
                new int[]{Stile.GIALLO, Stile.BLU, Stile.ROSSO, Stile.VERDE}), Stile.lp(0, -1, 1));
        r.addView(centro, Stile.lp(-1, 0, 1));
        setContentView(r);
    }

    View croce(String[] s, int[] k, int[] c) {
        FrameLayout f = new FrameLayout(this);
        int g = Stile.dp(this, 78);
        int[] grav = {Gravity.TOP | Gravity.CENTER_HORIZONTAL, Gravity.START | Gravity.CENTER_VERTICAL,
                Gravity.END | Gravity.CENTER_VERTICAL, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL};
        FrameLayout dentro = new FrameLayout(this);
        for (int i = 0; i < 4; i++) {
            Button b = tasto(s[i], k[i], c[i]);
            b.setTextSize(28);
            dentro.addView(b, new FrameLayout.LayoutParams(g, g, grav[i]));
        }
        f.addView(dentro, new FrameLayout.LayoutParams(g * 3, g * 3, Gravity.CENTER));
        return f;
    }

    Button tasto(String scritta, final int codice, int colore) {
        final Button b = Stile.bottone(this, scritta, colore, null);
        final Runnable ripeti = new Runnable() {
            @Override public void run() { Cube.tasto(codice); h.postDelayed(this, 150); }
        };
        b.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    v.setPressed(true);
                    v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    Cube.tasto(codice);
                    if (codice >= 19 && codice <= 22) h.postDelayed(ripeti, 400);
                } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.setPressed(false);
                    h.removeCallbacks(ripeti);
                }
                return true;
            }
        });
        return b;
    }
}
