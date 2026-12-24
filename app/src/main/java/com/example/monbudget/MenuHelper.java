package com.example.monbudget;

import android.app.Activity;
import android.content.Intent;
import android.view.MenuItem;

import androidx.appcompat.app.AlertDialog;

// actions of the options menu (menu_main.xml), same on every screen
public class MenuHelper {

    public static boolean onItemSelected(Activity activity, MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_theme) {
            ouvrir(activity, ThemeActivity.class);
            return true;
        }

        if (id == R.id.action_budget) {
            ouvrir(activity, BudgetsActivity.class);
            return true;
        }

        if (id == R.id.action_stats) {
            ouvrir(activity, StatistiquesActivity.class);
            return true;
        }

        if (id == R.id.action_apropos) {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.apropos_titre)
                    .setMessage(R.string.apropos_message)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return true;
        }

        if (id == R.id.action_deconnexion) {
            new SessionManager(activity).logout();
            Intent intent = new Intent(activity, ConnexionActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
            activity.finish();
            return true;
        }

        return false;
    }

    private static void ouvrir(Activity activity, Class<?> ecran) {
        if (activity.getClass() == ecran) {
            return;
        }
        Intent intent = new Intent(activity, ecran);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        activity.startActivity(intent);
    }
}
