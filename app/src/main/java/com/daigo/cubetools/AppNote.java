// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

/** Spiegazioni semplici delle app Amazon più note, riconosciute da un pezzo del nome del pacchetto. */
public class AppNote {

    // pezzo del nome, spiegazione, consiglio
    static final String[][] NOTE = {
            {"shoptv", "Negozio Amazon sulla TV", "Puoi lasciarla spenta"},
            {"hybridadid", "Servizio per la pubblicità", "Meglio spenta"},
            {"ftvads", "Servizio per la pubblicità", "Meglio spenta"},
            {"tv.acr", "Riconosce cosa guardi, per i consigli", "Meglio spenta"},
            {"recommendations", "Consigli di film e video nella Home", "Puoi lasciarla spenta"},
            {"minitv", "Video gratuiti di Amazon", "Puoi lasciarla spenta"},
            {"gamehub", "Sezione giochi di Amazon", "Spenta va bene, se non usi i giochi Amazon"},
            {"com.amazon.ags", "Servizio per i giochi Amazon", "Spenta va bene, se non usi i giochi Amazon"},
            {"com.amazon.device.metrics", "Manda statistiche ad Amazon", "Puoi lasciarla spenta"},
            {"com.amazon.device.software.ota", "Aggiornamenti della Cube", "Se è spenta la Cube non si aggiorna"},
            {"com.amazon.device.bluetoothdfu", "Aggiorna i telecomandi", "Meglio accesa"},
            {"com.amazon.bueller.photos", "Amazon Photos e foto del salvaschermo", "Accendila solo se la usi"},
            {"com.amazon.firebat", "Prime Video", "Accesa, se guardi Prime Video"},
            {"com.amazon.avod", "Prime Video", "Accesa, se guardi Prime Video"},
            {"com.amazon.cloud9", "Browser Silk (internet)", "Accendila solo se lo usi"},
            {"com.amazon.venezia", "Negozio delle app Amazon", "Meglio accesa: serve per le app ufficiali"},
            {"com.amazon.imdb", "Film gratuiti di Amazon", "Accendila solo se la usi"},
            {"com.amazon.tv.launcher", "Home della Cube", "Lasciala accesa!"},
            {"com.amazon.tv.settings", "Impostazioni della Cube", "Lasciala accesa!"},
            {"com.amazon.whisperlink", "Collega la Cube al telefono e agli altri dispositivi", "Meglio accesa"},
            {"alexa", "Funzioni di Alexa", "Meglio accesa, se usi la voce"},
            {"com.daigo.", "App fatta da noi", "Accesa"},
    };

    /** null = non la conosco */
    static String[] di(String pkg) {
        for (String[] n : NOTE) if (pkg.contains(n[0])) return n;
        return null;
    }
}
