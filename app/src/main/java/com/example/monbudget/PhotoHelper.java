package com.example.monbudget;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

// files of the receipt photos (camera and gallery)
public class PhotoHelper {

    // new empty file in the app folder: .../Pictures/recu_1732812345678.jpg
    public static File nouveauFichier(Context context) {
        File dossier = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return new File(dossier, "recu_" + System.currentTimeMillis() + ".jpg");
    }

    // the camera app needs a content:// uri, given by the FileProvider (see AndroidManifest.xml)
    public static Uri uriPourCamera(Context context, File fichier) {
        return FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", fichier);
    }

    // copies a picture chosen in the gallery into the app folder, returns its path (null if error)
    public static String copierDepuisGalerie(Context context, Uri uri) {
        File fichier = nouveauFichier(context);
        try {
            InputStream entree = context.getContentResolver().openInputStream(uri);
            if (entree == null) {
                return null;
            }
            OutputStream sortie = new FileOutputStream(fichier);
            byte[] buffer = new byte[4096];
            int lu;
            while ((lu = entree.read(buffer)) != -1) {
                sortie.write(buffer, 0, lu);
            }
            entree.close();
            sortie.close();
            return fichier.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }
}
