package com.example.monbudget;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

// checks the budget of a category after an expense is saved,
// and sends a broadcast to BudgetAlertReceiver at 80 % and 100 %
public class AlerteBudget {

    public static final String ACTION = "com.example.monbudget.ALERTE_BUDGET";

    public static void verifier(Context context, String categorie) {
        DatabaseHelper db = new DatabaseHelper(context);
        String mois = Utils.moisCourant();
        double depense = db.totalCategorieMois(categorie, mois);
        double budget = db.getBudget(categorie);
        db.close();

        if (budget <= 0) {
            return;
        }
        double pourcent = depense * 100 / budget;

        // each alert is sent only once per category and per month
        SharedPreferences prefs = context.getSharedPreferences("alertes", Context.MODE_PRIVATE);
        String cle80 = categorie + "_" + mois + "_80";
        String cle100 = categorie + "_" + mois + "_100";

        if (pourcent >= 100 && !prefs.getBoolean(cle100, false)) {
            prefs.edit().putBoolean(cle100, true).putBoolean(cle80, true).apply();
            envoyer(context,
                    context.getString(R.string.notif_titre_100, categorie),
                    context.getString(R.string.notif_message, Utils.formatMontantCourt(depense),
                            Utils.formatMontantCourt(budget)));
        } else if (pourcent >= 80 && pourcent < 100 && !prefs.getBoolean(cle80, false)) {
            prefs.edit().putBoolean(cle80, true).apply();
            envoyer(context,
                    context.getString(R.string.notif_titre_80, categorie),
                    context.getString(R.string.notif_message, Utils.formatMontantCourt(depense),
                            Utils.formatMontantCourt(budget)));
        }
    }

    private static void envoyer(Context context, String titre, String message) {
        Intent intent = new Intent(context, BudgetAlertReceiver.class);
        intent.setAction(ACTION);
        intent.putExtra("titre", titre);
        intent.putExtra("message", message);
        context.sendBroadcast(intent);
    }
}
