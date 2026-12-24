package com.example.monbudget;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

public class RecusActivity extends BaseActivity {

    private static final int CODE_CAMERA = 1;
    private static final int CODE_GALERIE = 2;
    private static final int CODE_PERMISSION_CAMERA = 3;

    private EditText editRecherche;
    private ListView listRecus;
    private TextView txtVide;

    private ArrayList<Recu> tous = new ArrayList<>();
    private ArrayList<Recu> affiches = new ArrayList<>();
    private ArrayAdapter<Recu> adapter;
    private DatabaseHelper db;
    private File fichierPhoto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recus);
        db = new DatabaseHelper(this);

        editRecherche = findViewById(R.id.editRecherche);
        listRecus = findViewById(R.id.listRecus);
        txtVide = findViewById(R.id.txtVide);
        ImageButton btnCamera = findViewById(R.id.btnCamera);
        ImageButton btnGalerie = findViewById(R.id.btnGalerie);

        NavHelper.setup(this, NavHelper.RECUS);

        if (savedInstanceState != null && savedInstanceState.getString("fichier") != null) {
            fichierPhoto = new File(savedInstanceState.getString("fichier"));
        }

        // row: merchant, date, amount and the "Non lié" badge
        adapter = new ArrayAdapter<Recu>(this, R.layout.item_recu, R.id.txtMarchand, affiches) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View ligne = super.getView(position, convertView, parent);
                Recu r = affiches.get(position);

                TextView txtDate = ligne.findViewById(R.id.txtDate);
                TextView txtMontant = ligne.findViewById(R.id.txtMontant);
                TextView txtBadge = ligne.findViewById(R.id.txtBadge);

                txtDate.setText(Utils.labelDate(RecusActivity.this, r.getDate()));
                txtMontant.setText(getString(R.string.montant_mad, Utils.formatMontant(r.getMontantCents())));
                if (r.estLie()) {
                    txtBadge.setVisibility(View.GONE);
                } else {
                    txtBadge.setVisibility(View.VISIBLE);
                }
                return ligne;
            }
        };
        listRecus.setAdapter(adapter);

        // tap: show the full photo
        listRecus.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent intent = new Intent(RecusActivity.this, PhotoActivity.class);
                intent.putExtra("recu_id", affiches.get(position).getId());
                startActivity(intent);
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

        btnCamera.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prendrePhoto();
            }
        });

        btnGalerie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("image/*");
                try {
                    startActivityForResult(intent, CODE_GALERIE);
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(RecusActivity.this, R.string.erreur_galerie, Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        rafraichir();
    }

    private void rafraichir() {
        tous.clear();
        tous.addAll(db.getRecus());
        filtrer();
    }

    // search on the merchant or the amount
    private void filtrer() {
        String recherche = editRecherche.getText().toString().trim().toLowerCase(Locale.FRENCH);
        affiches.clear();
        for (Recu r : tous) {
            String texte = (r.getMarchand() + " " + Utils.formatMontant(r.getMontantCents()) + " "
                    + Utils.montantPourSaisie(r.getMontantCents())).toLowerCase(Locale.FRENCH);
            if (recherche.isEmpty() || texte.contains(recherche)) {
                affiches.add(r);
            }
        }
        adapter.notifyDataSetChanged();

        if (affiches.isEmpty()) {
            listRecus.setVisibility(View.GONE);
            txtVide.setVisibility(View.VISIBLE);
        } else {
            listRecus.setVisibility(View.VISIBLE);
            txtVide.setVisibility(View.GONE);
        }
    }

    private void prendrePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, CODE_PERMISSION_CAMERA);
            return;
        }
        fichierPhoto = PhotoHelper.nouveauFichier(this);
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, PhotoHelper.uriPourCamera(this, fichierPhoto));
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        try {
            startActivityForResult(intent, CODE_CAMERA);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.erreur_camera, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CODE_PERMISSION_CAMERA) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                prendrePhoto();
            } else {
                Toast.makeText(this, R.string.permission_camera_refusee, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) {
            return;
        }
        if (requestCode == CODE_CAMERA && fichierPhoto != null) {
            demanderInfos(fichierPhoto.getAbsolutePath());
        } else if (requestCode == CODE_GALERIE && data != null && data.getData() != null) {
            String chemin = PhotoHelper.copierDepuisGalerie(this, data.getData());
            if (chemin == null) {
                Toast.makeText(this, R.string.erreur_galerie, Toast.LENGTH_SHORT).show();
            } else {
                demanderInfos(chemin);
            }
        }
    }

    // after the photo: ask the merchant and the amount (no OCR, typed by hand)
    private void demanderInfos(final String chemin) {
        View vue = LayoutInflater.from(this).inflate(R.layout.dialog_recu, null);
        final EditText editMarchand = vue.findViewById(R.id.editMarchand);
        final EditText editMontant = vue.findViewById(R.id.editMontant);

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.nouveau_recu)
                .setView(vue)
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.enregistrer, null)
                .create();
        dialog.show();

        // our own click listener, so the dialog stays open if a field is wrong
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String marchand = editMarchand.getText().toString().trim();
                long montantCents = Utils.parseMontant(editMontant.getText().toString());
                if (marchand.isEmpty()) {
                    Toast.makeText(RecusActivity.this, R.string.erreur_marchand, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (montantCents <= 0) {
                    Toast.makeText(RecusActivity.this, R.string.erreur_montant, Toast.LENGTH_SHORT).show();
                    return;
                }
                db.ajouterRecu(chemin, marchand, montantCents, Utils.aujourdhui());
                Toast.makeText(RecusActivity.this, R.string.recu_ajoute, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
                rafraichir();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (fichierPhoto != null) {
            outState.putString("fichier", fichierPhoto.getAbsolutePath());
        }
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
