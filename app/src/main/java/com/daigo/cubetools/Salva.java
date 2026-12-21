// Ctools - Copyright (C) 2026 Daigo010
// SPDX-License-Identifier: GPL-3.0-or-later

package com.daigo.cubetools;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/** Salva i file arrivati dalla Cube nelle cartelle normali del telefono (cartella Ctools). */
public class Salva {

    interface Scrittore { void scrivi(OutputStream o) throws Exception; }

    /** tipo: "Download", "Pictures" o "Movies". Torna dove è finito il file. */
    static String salva(Context c, String nome, String mime, String tipo, Scrittore s) throws Exception {
        return salva(c, nome, mime, tipo, "", s);
    }

    /** sotto = cartella dentro Ctools ("" = nessuna) */
    static String salva(Context c, String nome, String mime, String tipo, String sotto, Scrittore s) throws Exception {
        String dentro = "Ctools" + (sotto.length() > 0 ? "/" + sotto : "");
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues v = new ContentValues();
            v.put("_display_name", nome);
            v.put("mime_type", mime);
            v.put("relative_path", tipo + "/" + dentro);
            v.put("is_pending", 1);
            Uri raccolta;
            if ("Pictures".equals(tipo)) raccolta = Uri.parse("content://media/external_primary/images/media");
            else if ("Movies".equals(tipo)) raccolta = Uri.parse("content://media/external_primary/video/media");
            else raccolta = Uri.parse("content://media/external_primary/downloads");
            Uri u = cr.insert(raccolta, v);
            if (u == null) throw new Exception(L.t("non riesco a creare il file"));
            OutputStream o = cr.openOutputStream(u);
            try { s.scrivi(o); } catch (Exception e) {
                try { o.close(); } catch (Exception ignored) { }
                cr.delete(u, null, null);
                throw e;
            }
            o.close();
            ContentValues f = new ContentValues();
            f.put("is_pending", 0);
            cr.update(u, f, null, null);
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(tipo), dentro);
            dir.mkdirs();
            File out = new File(dir, nome);
            FileOutputStream o = new FileOutputStream(out);
            try { s.scrivi(o); } finally { o.close(); }
            android.media.MediaScannerConnection.scanFile(c, new String[]{out.getAbsolutePath()}, null, null);
        }
        return tipo + "/" + dentro + "/" + nome;
    }

    static String ora() {
        return new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.ITALY).format(new java.util.Date());
    }
}
