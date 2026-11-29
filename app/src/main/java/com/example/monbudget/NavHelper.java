package com.example.monbudget;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

// bottom bar (layout_bottom_nav.xml), called in onCreate() of each main screen
public class NavHelper {

    public static final int ACCUEIL = 0;
    public static final int DEPENSES = 1;
    public static final int BUDGETS = 2;
    public static final int RECUS = 3;

    public static void setup(final Activity activity, int ongletActif) {
        LinearLayout navAccueil = activity.findViewById(R.id.navAccueil);
        LinearLayout navDepenses = activity.findViewById(R.id.navDepenses);
        LinearLayout navBudgets = activity.findViewById(R.id.navBudgets);
        LinearLayout navRecus = activity.findViewById(R.id.navRecus);
        ImageButton btnAjouter = activity.findViewById(R.id.btnAjouter);

        ImageView[] icones = {
                activity.findViewById(R.id.iconAccueil),
                activity.findViewById(R.id.iconDepenses),
                activity.findViewById(R.id.iconBudgets),
                activity.findViewById(R.id.iconRecus)
        };
        TextView[] textes = {
                activity.findViewById(R.id.textAccueil),
                activity.findViewById(R.id.textDepenses),
                activity.findViewById(R.id.textBudgets),
                activity.findViewById(R.id.textRecus)
        };

        // the active tab takes the main color of the theme
        int couleurActive = ThemeHelper.getColor(activity, R.attr.colorPrimaryApp);
        int couleurNormale = ThemeHelper.getColor(activity, R.attr.colorTextSecondaryApp);
        for (int i = 0; i < 4; i++) {
            int couleur;
            if (i == ongletActif) {
                couleur = couleurActive;
            } else {
                couleur = couleurNormale;
            }
            icones[i].setColorFilter(couleur);
            textes[i].setTextColor(couleur);
        }

        navAccueil.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ouvrir(activity, MainActivity.class);
            }
        });

        navDepenses.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ouvrir(activity, DepensesActivity.class);
            }
        });

        navBudgets.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ouvrir(activity, BudgetsActivity.class);
            }
        });

        navRecus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ouvrir(activity, RecusActivity.class);
            }
        });

        btnAjouter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // a new expense always opens a new screen
                Intent intent = new Intent(activity, NouvelleDepenseActivity.class);
                activity.startActivity(intent);
            }
        });
    }

    public static void ouvrir(Activity activity, Class<?> ecran) {
        if (activity.getClass() == ecran) {
            return; // already on this screen
        }
        Intent intent = new Intent(activity, ecran);
        // reuse the screen if it is already open, so the back stack doesn't grow at each tap
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        activity.startActivity(intent);
    }
}
