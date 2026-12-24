package com.example.monbudget;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class MainActivity extends BaseActivity {

    private static final int NB_RECENTES = 5;
    private static final int CODE_NOTIFICATIONS = 10;

    private TextView txtBonjour, txtMoisLabel, txtTotalMois, txtPourcent, txtReste;
    private TextView txtParJour, txtSemaine, txtToutVoir;
    private ProgressBar progressBudget;
    private ListView listRecentes;
    private TextView[] jours = new TextView[7];

    private ArrayList<Depense> recentes = new ArrayList<>();
    private ArrayAdapter<Depense> adapter;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // si aucun utilisateur n'est connecté, on redirige vers l'écran de connexion
        SessionManager session = new SessionManager(this);
        if (!session.isLoggedIn()) {
            startActivity(new Intent(this, ConnexionActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);
        db = new DatabaseHelper(this);

        txtBonjour = findViewById(R.id.txtBonjour);
        txtMoisLabel = findViewById(R.id.txtMoisLabel);
        txtTotalMois = findViewById(R.id.txtTotalMois);
        txtPourcent = findViewById(R.id.txtPourcent);
        txtReste = findViewById(R.id.txtReste);
        txtParJour = findViewById(R.id.txtParJour);
        txtSemaine = findViewById(R.id.txtSemaine);
        txtToutVoir = findViewById(R.id.txtToutVoir);
        progressBudget = findViewById(R.id.progressBudget);
        listRecentes = findViewById(R.id.listRecentes);
        jours[0] = findViewById(R.id.jour1);
        jours[1] = findViewById(R.id.jour2);
        jours[2] = findViewById(R.id.jour3);
        jours[3] = findViewById(R.id.jour4);
        jours[4] = findViewById(R.id.jour5);
        jours[5] = findViewById(R.id.jour6);
        jours[6] = findViewById(R.id.jour7);

        NavHelper.setup(this, NavHelper.ACCUEIL);

        String nomUtilisateur = new SessionManager(this).getNom();
        if (nomUtilisateur == null) {
            nomUtilisateur = "";
        }
        txtBonjour.setText(getString(R.string.bonjour_nom, nomUtilisateur));

        // super.getView() puts toString() (the merchant) in txtTitre,
        // then we fill the category/date line and the amount
        adapter = new ArrayAdapter<Depense>(this, R.layout.item_depense, R.id.txtTitre, recentes) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View ligne = super.getView(position, convertView, parent);
                Depense d = recentes.get(position);

                TextView txtSousTitre = ligne.findViewById(R.id.txtSousTitre);
                TextView txtMontant = ligne.findViewById(R.id.txtMontant);

                String quand = Utils.labelDate(MainActivity.this, d.getDate());
                txtSousTitre.setText(getString(R.string.categorie_date, d.getCategorie(), quand));
                txtMontant.setText(getString(R.string.moins_montant, Utils.formatMontant(d.getMontantCents())));
                return ligne;
            }
        };
        listRecentes.setAdapter(adapter);
        listRecentes.setEmptyView(findViewById(R.id.txtVide));

        // tap on an expense: open it in edit mode
        listRecentes.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent intent = new Intent(MainActivity.this, NouvelleDepenseActivity.class);
                intent.putExtra("depense_id", recentes.get(position).getId());
                startActivity(intent);
            }
        });

        txtToutVoir.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.ouvrir(MainActivity.this, DepensesActivity.class);
            }
        });

        demanderPermissionNotifications();
    }

    @Override
    protected void onResume() {
        super.onResume();
        chargerDonnees();
    }

    // Android 13+: ask once for the permission to show budget alerts
    private void demanderPermissionNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, CODE_NOTIFICATIONS);
        }
    }

    private void chargerDonnees() {
        ArrayList<Depense> toutes = db.getDepenses();   // already sorted, newest first
        long budgetMoisCents = db.getBudget(DatabaseHelper.BUDGET_TOTAL);

        long totalMoisCents = 0;
        long totalSemaineCents = 0;
        for (Depense d : toutes) {
            if (Utils.estCeMois(d.getDate())) {
                totalMoisCents += d.getMontantCents();
            }
            if (Utils.estCetteSemaine(d.getDate())) {
                totalSemaineCents += d.getMontantCents();
            }
        }

        long resteCents = budgetMoisCents - totalMoisCents;
        int pourcent = 0;
        if (budgetMoisCents > 0) {
            pourcent = (int) Math.round((double) totalMoisCents * 100 / budgetMoisCents);
        }

        txtMoisLabel.setText(getString(R.string.depense_en_mois, Utils.nomMoisCourant()));
        txtTotalMois.setText(getString(R.string.montant_mad, Utils.formatMontant(totalMoisCents)));
        txtPourcent.setText(getString(R.string.pourcent_budget, pourcent));

        progressBudget.setProgress(Math.min(pourcent, 100));
        int couleur = ThemeHelper.getStatusColor(this, pourcent);
        progressBudget.setProgressTintList(ColorStateList.valueOf(couleur));

        if (resteCents >= 0) {
            txtReste.setText(getString(R.string.reste_mad, Utils.formatMontantCourt(resteCents)));
            txtReste.setTextColor(ThemeHelper.getColor(this, R.attr.colorTextApp));
        } else {
            txtReste.setText(getString(R.string.depassement_mad, Utils.formatMontantCourt(-resteCents)));
            txtReste.setTextColor(ThemeHelper.getColor(this, R.attr.colorDanger));
        }

        // what is left divided by the days left (today included)
        long parJourCents = 0;
        if (resteCents > 0) {
            parJourCents = resteCents / Utils.joursRestantsDansMois();
        }
        txtParJour.setText(getString(R.string.par_jour, Utils.formatMontantCourt(parJourCents)));

        txtSemaine.setText(getString(R.string.montant_mad, Utils.formatMontantCourt(totalSemaineCents)));
        afficherAujourdhui();

        recentes.clear();
        for (int i = 0; i < toutes.size() && i < NB_RECENTES; i++) {
            recentes.add(toutes.get(i));
        }
        adapter.notifyDataSetChanged();
    }

    // circle on today's letter (L M M J V S D)
    private void afficherAujourdhui() {
        int aujourdhui = Utils.indexJourSemaine();
        for (int i = 0; i < 7; i++) {
            if (i == aujourdhui) {
                jours[i].setBackgroundResource(R.drawable.bg_today);
                jours[i].setTextColor(ThemeHelper.getColor(this, R.attr.colorOnAccent));
                jours[i].setTypeface(null, Typeface.BOLD);
            } else {
                jours[i].setBackground(null);
                jours[i].setTextColor(ThemeHelper.getColor(this, R.attr.colorTextSecondaryApp));
                jours[i].setTypeface(null, Typeface.NORMAL);
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (db != null) {
            db.close();
        }
        super.onDestroy();
    }
}
