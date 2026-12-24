package com.example.monbudget;

import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.util.ArrayList;

public class BudgetsActivity extends BaseActivity {

    private TextView txtAlerte, txtBudgetTotal, txtDepenseTotal, txtResteTotal;
    private ListView listBudgets;

    private ArrayList<String> categories = new ArrayList<>();
    private long[] budgetsCents;
    private long[] depensesCents;
    private ArrayAdapter<String> adapter;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budgets);
        db = new DatabaseHelper(this);

        txtAlerte = findViewById(R.id.txtAlerte);
        txtBudgetTotal = findViewById(R.id.txtBudgetTotal);
        txtDepenseTotal = findViewById(R.id.txtDepenseTotal);
        txtResteTotal = findViewById(R.id.txtResteTotal);
        listBudgets = findViewById(R.id.listBudgets);
        Button btnModifierTotal = findViewById(R.id.btnModifierTotal);

        NavHelper.setup(this, NavHelper.BUDGETS);

        String[] noms = getResources().getStringArray(R.array.categories);
        for (String nom : noms) {
            categories.add(nom);
        }
        budgetsCents = new long[categories.size()];
        depensesCents = new long[categories.size()];

        // one row per category: icon, name, "620 / 600", progress bar
        adapter = new ArrayAdapter<String>(this, R.layout.item_budget, R.id.txtCategorie, categories) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View ligne = super.getView(position, convertView, parent);

                ImageView imgIcone = ligne.findViewById(R.id.imgIcone);
                TextView txtMontants = ligne.findViewById(R.id.txtMontants);
                ProgressBar progress = ligne.findViewById(R.id.progressCategorie);

                imgIcone.setImageResource(Utils.iconeCategorie(categories.get(position)));
                txtMontants.setText(getString(R.string.sur, Utils.formatMontantCourt(depensesCents[position]),
                        Utils.formatMontantCourt(budgetsCents[position])));

                int pourcent = 0;
                if (budgetsCents[position] > 0) {
                    pourcent = (int) Math.round((double) depensesCents[position] * 100 / budgetsCents[position]);
                }
                progress.setProgress(Math.min(pourcent, 100));
                int couleur = ThemeHelper.getStatusColor(BudgetsActivity.this, pourcent);
                progress.setProgressTintList(ColorStateList.valueOf(couleur));
                if (pourcent > 100) {
                    txtMontants.setTextColor(ThemeHelper.getColor(BudgetsActivity.this, R.attr.colorDanger));
                } else {
                    txtMontants.setTextColor(ThemeHelper.getColor(BudgetsActivity.this, R.attr.colorTextSecondaryApp));
                }
                return ligne;
            }
        };
        listBudgets.setAdapter(adapter);

        // tap on a category: change its budget
        listBudgets.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                String categorie = categories.get(position);
                demanderBudget(getString(R.string.budget_de, categorie), categorie, budgetsCents[position]);
            }
        });

        btnModifierTotal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                demanderBudget(getString(R.string.budget_mensuel), DatabaseHelper.BUDGET_TOTAL,
                        db.getBudget(DatabaseHelper.BUDGET_TOTAL));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        charger();
    }

    private void charger() {
        String mois = Utils.moisCourant();
        long totalDepenseCents = 0;
        StringBuilder alertes = new StringBuilder();

        for (int i = 0; i < categories.size(); i++) {
            budgetsCents[i] = db.getBudget(categories.get(i));
            depensesCents[i] = db.totalCategorieMois(categories.get(i), mois);
            totalDepenseCents += depensesCents[i];

            // banner: "Transport dépasse le budget de 20 MAD"
            if (budgetsCents[i] > 0 && depensesCents[i] > budgetsCents[i]) {
                if (alertes.length() > 0) {
                    alertes.append("\n");
                }
                alertes.append(getString(R.string.alerte_depasse, categories.get(i),
                        Utils.formatMontantCourt(depensesCents[i] - budgetsCents[i])));
            }
        }
        adapter.notifyDataSetChanged();

        if (alertes.length() > 0) {
            txtAlerte.setText(alertes.toString());
            txtAlerte.setVisibility(View.VISIBLE);
        } else {
            txtAlerte.setVisibility(View.GONE);
        }

        long budgetTotalCents = db.getBudget(DatabaseHelper.BUDGET_TOTAL);
        long resteCents = budgetTotalCents - totalDepenseCents;
        txtBudgetTotal.setText(Utils.formatMontantCourt(budgetTotalCents));
        txtDepenseTotal.setText(Utils.formatMontantCourt(totalDepenseCents));
        txtResteTotal.setText(Utils.formatMontantCourt(resteCents));
        if (resteCents < 0) {
            txtResteTotal.setTextColor(ThemeHelper.getColor(this, R.attr.colorDanger));
        } else {
            txtResteTotal.setTextColor(ThemeHelper.getColor(this, R.attr.colorNumberApp));
        }
    }

    // dialog with an EditText to type the new budget
    private void demanderBudget(String titre, final String categorie, long valeurActuelsCents) {
        final EditText edit = new EditText(this);
        // accept "1500.50" and "1500,50", with the number keyboard
        edit.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
        edit.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        edit.setText(Utils.montantPourSaisie(valeurActuelsCents));
        edit.setSelectAllOnFocus(true);
        int marge = (int) (20 * getResources().getDisplayMetrics().density);
        edit.setPadding(marge, edit.getPaddingTop(), marge, edit.getPaddingBottom());

        new AlertDialog.Builder(this)
                .setTitle(titre)
                .setMessage(R.string.budget_saisie)
                .setView(edit)
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.enregistrer, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        long montantCents = Utils.parseMontant(edit.getText().toString());
                        if (montantCents <= 0) {
                            Toast.makeText(BudgetsActivity.this, R.string.erreur_budget, Toast.LENGTH_SHORT).show();
                            return;
                        }
                        db.setBudget(categorie, montantCents);
                        Toast.makeText(BudgetsActivity.this, R.string.budget_enregistre, Toast.LENGTH_SHORT).show();
                        charger();
                    }
                })
                .show();
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
