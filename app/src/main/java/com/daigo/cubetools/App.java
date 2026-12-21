// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

/** Sa se Ctools è davanti agli occhi, ricorda l'ultima schermata e fa partire la sentinella del collegamento. */
public class App extends Application {

    static volatile int davanti = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        Cube.app = this;
        L.usa(this);
        Stile.usaTema(Cube.pref(this).getInt("tema", 0));
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) {
                // Android a volte riapre direttamente una schermata interna: allora ci si ricollega da soli
                if (!(a instanceof MainActivity) && !Cube.collegata() && Cube.occupato.get() == 0) {
                    Cube.voluto = true;
                    Cube.sveglia();
                }
            }
            @Override public void onActivityStarted(Activity a) { davanti++; Cube.sveglia(); }
            @Override public void onActivityResumed(Activity a) { }
            @Override public void onActivityPaused(Activity a) {
                Cube.pref(a).edit().putString("schermata", a.getClass().getSimpleName()).apply();
            }
            @Override public void onActivityStopped(Activity a) { davanti--; }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            @Override public void onActivityDestroyed(Activity a) { }
        });
        Cube.avviaSentinella();
    }
}
