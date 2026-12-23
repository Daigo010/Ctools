// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dove sta l'immagine sullo schermo della TV: i quattro margini di "wm overscan". Negativo = esce dallo schermo. */
class Posto {

    int largo = 1920, alto = 1080;
    int sin, su, des, giu;

    int larga() { return largo - sin - des; }
    int alta() { return alto - su - giu; }
    int passo() { return Math.max(1, largo / 480); }
    boolean esce() { return sin < 0 || su < 0 || des < 0 || giu < 0; }

    void normale() { sin = su = des = giu = 0; }

    /** sposta tutta l'immagine senza cambiarne la grandezza, al massimo di un quarto di schermo */
    void sposta(int dx, int dy) {
        dx = tra(sin + dx, Math.min(sin, -largo / 4), Math.max(sin, largo / 4 + largo - larga())) - sin;
        dy = tra(su + dy, Math.min(su, -alto / 4), Math.max(su, alto / 4 + alto - alta())) - su;
        sin += dx;
        des -= dx;
        su += dy;
        giu -= dy;
    }

    /** n = +1 più grande, -1 più piccola; il centro resta fermo, mai più grande dello schermo */
    void grandezza(int n) {
        boolean dentro = !esce();
        int w = tra(larga() + n * passo() * 4, largo / 2, largo), h = tra(alta() + n * passo() * 4 * alto / largo, alto / 2, alto);
        int dw = w - larga(), dh = h - alta();
        sin -= dw / 2;
        des -= dw - dw / 2;
        su -= dh / 2;
        giu -= dh - dh / 2;
        if (!dentro) return;
        // se era tutta dentro, ci resta
        int dx = sin < 0 ? -sin : des < 0 ? des : 0, dy = su < 0 ? -su : giu < 0 ? giu : 0;
        sin += dx;
        des -= dx;
        su += dy;
        giu -= dy;
    }

    String comando() {
        return "wm overscan " + (sin == 0 && su == 0 && des == 0 && giu == 0 ? "reset" : sin + "," + su + "," + des + "," + giu);
    }

    static final Pattern VERO = Pattern.compile("real (\\d+) x (\\d+)"), BORDI = Pattern.compile("overscan \\((-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+)\\)"),
            FINESTRA = Pattern.compile("mDisplayInfoOverscan=\\[(-?\\d+),(-?\\d+)\\]\\[(-?\\d+),(-?\\d+)\\]");
    static final String CHIEDI = "dumpsys display | grep -m1 mOverrideDisplayInfo=; dumpsys window displays | grep -m1 mDisplayInfoOverscan=";

    /** legge la risposta della Cube; false se non dice dove sta l'immagine */
    boolean leggi(String s) {
        Matcher m = VERO.matcher(s);
        boolean misura = m.find();
        if (misura) { largo = numero(m, 1); alto = numero(m, 2); }
        m = BORDI.matcher(s);
        if (!m.find()) {
            m = FINESTRA.matcher(s);
            if (!m.find()) { normale(); return misura; }
        }
        sin = numero(m, 1);
        su = numero(m, 2);
        des = numero(m, 3);
        giu = numero(m, 4);
        return true;
    }

    static int numero(Matcher m, int i) { return Integer.parseInt(m.group(i)); }

    static int tra(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
}
