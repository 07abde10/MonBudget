package com.example.monbudget;

import android.content.Context;
import android.content.SharedPreferences;

// garde l'état de connexion de l'utilisateur entre les lancements de l'app
public class SessionManager {

    private static final String PREFS = "monbudget_session";
    private static final String KEY_LOGGED_IN = "isLoggedIn";
    private static final String KEY_EMAIL = "userEmail";
    private static final String KEY_NOM = "userNom";

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    // ouvre une session après une inscription ou une connexion réussie
    public void createSession(String email, String nom) {
        editor.putBoolean(KEY_LOGGED_IN, true);
        editor.putString(KEY_EMAIL, email);
        editor.putString(KEY_NOM, nom);
        editor.apply();
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_LOGGED_IN, false);
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, null);
    }

    public String getNom() {
        return prefs.getString(KEY_NOM, null);
    }

    // ferme la session (déconnexion)
    public void logout() {
        editor.remove(KEY_LOGGED_IN);
        editor.remove(KEY_EMAIL);
        editor.remove(KEY_NOM);
        editor.apply();
    }
}
