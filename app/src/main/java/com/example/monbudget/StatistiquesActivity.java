package com.example.monbudget;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;

// statistics of the month + conversion of the total with a REST API
public class StatistiquesActivity extends BaseActivity {

    // free API, no key needed. Answer: {"result":"success", "rates":{"EUR":0.09, "USD":0.1, ...}}
    private static final String URL_TAUX = "https://open.er-api.com/v6/latest/MAD";

    private TableLayout tableStats;
    private TextView txtTotal, txtEur, txtUsd, txtInfoTaux;
    private ProgressBar progressTaux;
    private Button btnActualiser;

    private DatabaseHelper db;
    private long totalMoisCents = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistiques);
        afficherRetour();
        db = new DatabaseHelper(this);

        tableStats = findViewById(R.id.tableStats);
        txtTotal = findViewById(R.id.txtTotal);
        txtEur = findViewById(R.id.txtEur);
        txtUsd = findViewById(R.id.txtUsd);
        txtInfoTaux = findViewById(R.id.txtInfoTaux);
        progressTaux = findViewById(R.id.progressTaux);
        btnActualiser = findViewById(R.id.btnActualiser);

        btnActualiser.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                chargerTaux();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        afficherStats();
        chargerTaux();
    }

    private void afficherStats() {
        while (tableStats.getChildCount() > 1) {
            tableStats.removeViewAt(1);
        }

        String mois = Utils.moisCourant();
        String[] categories = getResources().getStringArray(R.array.categories);
        long[] totauxCents = new long[categories.length];
        totalMoisCents = 0;
        for (int i = 0; i < categories.length; i++) {
            totauxCents[i] = db.totalCategorieMois(categories[i], mois);
            totalMoisCents += totauxCents[i];
        }

        for (int i = 0; i < categories.length; i++) {
            int pourcent = 0;
            if (totalMoisCents > 0) {
                pourcent = (int) Math.round((double) totauxCents[i] * 100 / totalMoisCents);
            }
            TableRow ligne = new TableRow(this);
            ligne.addView(cellule(categories[i], Gravity.START, false));
            ligne.addView(cellule(Utils.formatMontant(totauxCents[i]), Gravity.END, false));
            ligne.addView(cellule(getString(R.string.pourcent, pourcent), Gravity.END, false));
            ligne.addView(cellule(Utils.formatMontantCourt(db.getBudget(categories[i])), Gravity.END, false));
            tableStats.addView(ligne);
        }

        ArrayList<Depense> toutes = db.getDepenses();
        int nombre = 0;
        for (Depense d : toutes) {
            if (Utils.estCeMois(d.getDate())) {
                nombre++;
            }
        }
        TableRow ligneTotal = new TableRow(this);
        ligneTotal.addView(cellule(getString(R.string.total_mois), Gravity.START, true));
        ligneTotal.addView(cellule(Utils.formatMontant(totalMoisCents), Gravity.END, true));
        ligneTotal.addView(cellule(getString(R.string.nb_depenses, nombre), Gravity.END, true));
        ligneTotal.addView(cellule(Utils.formatMontantCourt(db.getBudget(DatabaseHelper.BUDGET_TOTAL)),
                Gravity.END, true));
        tableStats.addView(ligneTotal);

        txtTotal.setText(getString(R.string.montant_mad, Utils.formatMontant(totalMoisCents)));
    }

    private TextView cellule(String texte, int gravite, boolean gras) {
        TextView t = new TextView(this);
        t.setText(texte);
        t.setGravity(gravite);
        t.setPadding(0, 8, 12, 8);
        t.setTextColor(ThemeHelper.getColor(this, R.attr.colorTextApp));
        if (gras) {
            t.setTypeface(null, Typeface.BOLD);
        }
        return t;
    }

    // the network call is done in a background thread (never on the main thread)
    private void chargerTaux() {
        progressTaux.setVisibility(View.VISIBLE);
        btnActualiser.setEnabled(false);
        txtInfoTaux.setText(R.string.chargement);

        new Thread(new Runnable() {
            @Override
            public void run() {
                double eur = -1;
                double usd = -1;
                try {
                    String json = telecharger(URL_TAUX);
                    JSONObject racine = new JSONObject(json);
                    if ("success".equals(racine.optString("result"))) {
                        JSONObject taux = racine.getJSONObject("rates");
                        eur = taux.getDouble("EUR");
                        usd = taux.getDouble("USD");
                    }
                } catch (IOException e) {
                    eur = -1;   // no internet or server error
                } catch (JSONException e) {
                    eur = -1;   // answer not in the expected format
                }

                final double tauxEur = eur;
                final double tauxUsd = usd;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        afficherConversion(tauxEur, tauxUsd);
                    }
                });
            }
        }).start();
    }

    private String telecharger(String adresse) throws IOException {
        URL url = new URL(adresse);
        HttpURLConnection connexion = (HttpURLConnection) url.openConnection();
        connexion.setConnectTimeout(8000);
        connexion.setReadTimeout(8000);
        try {
            if (connexion.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + connexion.getResponseCode());
            }
            BufferedReader lecteur = new BufferedReader(new InputStreamReader(connexion.getInputStream()));
            StringBuilder texte = new StringBuilder();
            String ligne;
            while ((ligne = lecteur.readLine()) != null) {
                texte.append(ligne);
            }
            lecteur.close();
            return texte.toString();
        } finally {
            connexion.disconnect();
        }
    }

    private void afficherConversion(double tauxEur, double tauxUsd) {
        progressTaux.setVisibility(View.GONE);
        btnActualiser.setEnabled(true);

        if (tauxEur <= 0 || tauxUsd <= 0) {
            txtEur.setText(R.string.tiret);
            txtUsd.setText(R.string.tiret);
            txtInfoTaux.setText(R.string.taux_indisponibles);
            Toast.makeText(this, R.string.erreur_connexion, Toast.LENGTH_LONG).show();
            return;
        }
        txtEur.setText(String.format(Locale.FRANCE, "%,.2f €", (totalMoisCents / 100.0) * tauxEur));
        txtUsd.setText(String.format(Locale.FRANCE, "%,.2f $", (totalMoisCents / 100.0) * tauxUsd));
        txtInfoTaux.setText(getString(R.string.taux_info,
                String.format(Locale.FRANCE, "%.4f", tauxEur),
                String.format(Locale.FRANCE, "%.4f", tauxUsd)));
    }
}
