package com.example.monbudget;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;
import java.util.Locale;

public class DepensesActivity extends BaseActivity {

    private EditText editRecherche;
    private TableLayout tableStats;
    private ListView listDepenses;
    private ProgressBar progressChargement;
    private TextView txtVide;

    private ArrayList<Depense> toutes = new ArrayList<>();      // all expenses from the database
    private ArrayList<Depense> affichees = new ArrayList<>();   // after the search filter
    private ArrayAdapter<Depense> adapter;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_depenses);
        db = new DatabaseHelper(this);

        editRecherche = findViewById(R.id.editRecherche);
        tableStats = findViewById(R.id.tableStats);
        listDepenses = findViewById(R.id.listDepenses);
        progressChargement = findViewById(R.id.progressChargement);
        txtVide = findViewById(R.id.txtVide);

        NavHelper.setup(this, NavHelper.DEPENSES);

        adapter = new ArrayAdapter<Depense>(this, R.layout.item_depense, R.id.txtTitre, affichees) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View ligne = super.getView(position, convertView, parent);
                Depense d = affichees.get(position);

                TextView txtSousTitre = ligne.findViewById(R.id.txtSousTitre);
                TextView txtMontant = ligne.findViewById(R.id.txtMontant);

                String quand = Utils.labelDate(DepensesActivity.this, d.getDate());
                txtSousTitre.setText(getString(R.string.categorie_date, d.getCategorie(), quand));
                txtMontant.setText(getString(R.string.moins_montant, Utils.formatMontant(d.getMontantCents())));
                return ligne;
            }
        };
        listDepenses.setAdapter(adapter);

        // tap: edit the expense (the id is sent with the Intent)
        listDepenses.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent intent = new Intent(DepensesActivity.this, NouvelleDepenseActivity.class);
                intent.putExtra("depense_id", affichees.get(position).getId());
                startActivity(intent);
            }
        });

        // long tap: delete after confirmation
        listDepenses.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                confirmerSuppression(affichees.get(position));
                return true;
            }
        });

        editRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrer();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        charger();
    }

    // reads the database in a background thread, the ProgressBar turns while waiting
    private void charger() {
        progressChargement.setVisibility(View.VISIBLE);
        listDepenses.setVisibility(View.GONE);
        txtVide.setVisibility(View.GONE);

        new Thread(new Runnable() {
            @Override
            public void run() {
                final ArrayList<Depense> resultat = db.getDepenses();

                // back to the main thread to change the screen
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing()) {
                            return;
                        }
                        toutes.clear();
                        toutes.addAll(resultat);
                        progressChargement.setVisibility(View.GONE);
                        afficherStats();
                        filtrer();
                    }
                });
            }
        }).start();
    }

    // search on the merchant or the category
    private void filtrer() {
        String recherche = editRecherche.getText().toString().trim().toLowerCase(Locale.FRENCH);
        affichees.clear();
        for (Depense d : toutes) {
            String texte = (d.getMarchand() + " " + d.getCategorie()).toLowerCase(Locale.FRENCH);
            if (recherche.isEmpty() || texte.contains(recherche)) {
                affichees.add(d);
            }
        }
        adapter.notifyDataSetChanged();

        if (affichees.isEmpty()) {
            listDepenses.setVisibility(View.GONE);
            txtVide.setVisibility(View.VISIBLE);
        } else {
            listDepenses.setVisibility(View.VISIBLE);
            txtVide.setVisibility(View.GONE);
        }
    }

    // TableLayout: one row per category (name | total | %) + the total of the month
    private void afficherStats() {
        // keep the header row (index 0), remove the old rows
        while (tableStats.getChildCount() > 1) {
            tableStats.removeViewAt(1);
        }

        String[] categories = getResources().getStringArray(R.array.categories);
        long[] totauxCents = new long[categories.length];
        long totalMoisCents = 0;
        for (Depense d : toutes) {
            if (!Utils.estCeMois(d.getDate())) {
                continue;
            }
            totalMoisCents += d.getMontantCents();
            for (int i = 0; i < categories.length; i++) {
                if (categories[i].equals(d.getCategorie())) {
                    totauxCents[i] += d.getMontantCents();
                }
            }
        }

        for (int i = 0; i < categories.length; i++) {
            int pourcent = 0;
            if (totalMoisCents > 0) {
                pourcent = (int) Math.round((double) totauxCents[i] * 100 / totalMoisCents);
            }
            ajouterLigne(categories[i], Utils.formatMontant(totauxCents[i]),
                    getString(R.string.pourcent, pourcent), false);
        }
        ajouterLigne(getString(R.string.total_mois), Utils.formatMontant(totalMoisCents), "", true);
    }

    private void ajouterLigne(String nom, String montant, String pourcent, boolean gras) {
        TableRow ligne = new TableRow(this);
        ligne.addView(creerCellule(nom, Gravity.START, gras));
        ligne.addView(creerCellule(montant, Gravity.END, gras));
        ligne.addView(creerCellule(pourcent, Gravity.END, gras));
        tableStats.addView(ligne);
    }

    private TextView creerCellule(String texte, int gravite, boolean gras) {
        TextView cellule = new TextView(this);
        cellule.setText(texte);
        cellule.setGravity(gravite);
        cellule.setPadding(0, 6, 0, 6);
        cellule.setTextColor(ThemeHelper.getColor(this, R.attr.colorTextApp));
        if (gras) {
            cellule.setTypeface(null, Typeface.BOLD);
        }
        return cellule;
    }

    private void confirmerSuppression(final Depense d) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.supprimer_titre)
                .setMessage(getString(R.string.supprimer_message, d.getMarchand(),
                        Utils.formatMontant(d.getMontantCents())))
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.supprimer, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        db.supprimerDepense(d.getId());
                        Toast.makeText(DepensesActivity.this, R.string.depense_supprimee,
                                Toast.LENGTH_SHORT).show();
                        charger();
                    }
                })
                .show();
    }
}
