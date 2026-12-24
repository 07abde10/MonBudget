package com.example.monbudget;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.util.Calendar;

// add a new expense, or edit one (extra "depense_id")
public class NouvelleDepenseActivity extends BaseActivity {

    private static final int CODE_CAMERA = 1;
    private static final int CODE_GALERIE = 2;
    private static final int CODE_PERMISSION_CAMERA = 3;

    private EditText editMontant, editMarchand, editDate;
    private RadioGroup radioCategorie;
    private Spinner spinnerPaiement;
    private ImageView imgRecu;
    private TextView txtTitre;

    private DatabaseHelper db;
    private int depenseId = -1;      // -1 = new expense
    private int recuId = -1;         // receipt opened from the Reçus screen
    private String dateChoisie;      // yyyy-MM-dd
    private String paiementChoisi;
    private String photoPath;        // photo of the receipt, can be null
    private File fichierPhoto;       // file given to the camera app

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nouvelle_depense);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();   // this screen has its own header with the X button
        }
        db = new DatabaseHelper(this);

        txtTitre = findViewById(R.id.txtTitre);
        editMontant = findViewById(R.id.editMontant);
        editMarchand = findViewById(R.id.editMarchand);
        editDate = findViewById(R.id.editDate);
        radioCategorie = findViewById(R.id.radioCategorie);
        spinnerPaiement = findViewById(R.id.spinnerPaiement);
        imgRecu = findViewById(R.id.imgRecu);
        ImageButton btnFermer = findViewById(R.id.btnFermer);
        Button btnPhoto = findViewById(R.id.btnPhoto);
        Button btnGalerie = findViewById(R.id.btnGalerie);
        Button btnEnregistrer = findViewById(R.id.btnEnregistrer);

        // Spinner "Paiement"
        final String[] paiements = getResources().getStringArray(R.array.paiements);
        ArrayAdapter<String> adapterPaiement = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, paiements);
        adapterPaiement.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPaiement.setAdapter(adapterPaiement);
        paiementChoisi = paiements[0];
        spinnerPaiement.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                paiementChoisi = paiements[position];
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        dateChoisie = Utils.aujourdhui();

        Intent intent = getIntent();
        depenseId = intent.getIntExtra("depense_id", -1);
        recuId = intent.getIntExtra("recu_id", -1);

        if (depenseId != -1) {
            remplirDepuisDepense();
        } else if (recuId != -1) {
            remplirDepuisRecu();
        }

        // after a rotation, get back what was chosen
        if (savedInstanceState != null) {
            dateChoisie = savedInstanceState.getString("date", dateChoisie);
            photoPath = savedInstanceState.getString("photo");
            String fichier = savedInstanceState.getString("fichier");
            if (fichier != null) {
                fichierPhoto = new File(fichier);
            }
        }
        editDate.setText(Utils.dateLongue(dateChoisie));
        afficherPhoto();

        btnFermer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        editDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choisirDate();
            }
        });

        btnPhoto.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prendrePhoto();
            }
        });

        btnGalerie.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choisirDansGalerie();
            }
        });

        btnEnregistrer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enregistrer();
            }
        });
    }

    private void remplirDepuisDepense() {
        Depense d = db.getDepense(depenseId);
        if (d == null) {
            depenseId = -1;
            return;
        }
        txtTitre.setText(R.string.titre_modifier);
        editMontant.setText(Utils.montantPourSaisie(d.getMontantCents()));
        editMarchand.setText(d.getMarchand());
        dateChoisie = d.getDate();
        cocherCategorie(d.getCategorie());

        String[] paiements = getResources().getStringArray(R.array.paiements);
        for (int i = 0; i < paiements.length; i++) {
            if (paiements[i].equals(d.getPaiement())) {
                spinnerPaiement.setSelection(i);
            }
        }

        Recu recu = db.getRecuDeDepense(depenseId);
        if (recu != null) {
            photoPath = recu.getPhoto();
        }
    }

    // opened from a "Non lié" receipt: the form starts with its photo, merchant and amount
    private void remplirDepuisRecu() {
        Recu recu = db.getRecu(recuId);
        if (recu == null) {
            recuId = -1;
            return;
        }
        photoPath = recu.getPhoto();
        editMarchand.setText(recu.getMarchand());
        if (recu.getMontantCents() > 0) {
            editMontant.setText(Utils.montantPourSaisie(recu.getMontantCents()));
        }
        if (recu.getDate() != null) {
            dateChoisie = recu.getDate();
        }
    }

    private void cocherCategorie(String categorie) {
        for (int i = 0; i < radioCategorie.getChildCount(); i++) {
            RadioButton bouton = (RadioButton) radioCategorie.getChildAt(i);
            if (bouton.getText().toString().equals(categorie)) {
                bouton.setChecked(true);
            }
        }
    }

    private void choisirDate() {
        Calendar cal = Utils.versCalendar(dateChoisie);
        DatePickerDialog dialog = new DatePickerDialog(this, new DatePickerDialog.OnDateSetListener() {
            @Override
            public void onDateSet(DatePicker view, int annee, int mois, int jour) {
                Calendar choisi = Calendar.getInstance();
                choisi.set(annee, mois, jour);
                dateChoisie = Utils.formatDate(choisi.getTime());
                editDate.setText(Utils.dateLongue(dateChoisie));
            }
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    // ---------- photo of the receipt ----------

    private void prendrePhoto() {
        // runtime permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, CODE_PERMISSION_CAMERA);
            return;
        }

        // implicit Intent: any camera app can answer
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

    private void choisirDansGalerie() {
        // implicit Intent: open the gallery to pick an image
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        try {
            startActivityForResult(intent, CODE_GALERIE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.erreur_galerie, Toast.LENGTH_SHORT).show();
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
            photoPath = fichierPhoto.getAbsolutePath();
            afficherPhoto();
        } else if (requestCode == CODE_GALERIE && data != null && data.getData() != null) {
            String chemin = PhotoHelper.copierDepuisGalerie(this, data.getData());
            if (chemin == null) {
                Toast.makeText(this, R.string.erreur_galerie, Toast.LENGTH_SHORT).show();
            } else {
                photoPath = chemin;
                afficherPhoto();
            }
        }
    }

    private void afficherPhoto() {
        if (photoPath == null) {
            imgRecu.setVisibility(View.GONE);
            return;
        }
        Bitmap image = Utils.chargerImage(photoPath, 800);
        if (image != null) {
            imgRecu.setImageBitmap(image);
            imgRecu.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("date", dateChoisie);
        outState.putString("photo", photoPath);
        if (fichierPhoto != null) {
            outState.putString("fichier", fichierPhoto.getAbsolutePath());
        }
    }

    // ---------- save ----------

    private void enregistrer() {
        long montantCents = Utils.parseMontant(editMontant.getText().toString());
        String marchand = editMarchand.getText().toString().trim();
        int idCoche = radioCategorie.getCheckedRadioButtonId();

        if (montantCents <= 0) {
            Toast.makeText(this, R.string.erreur_montant, Toast.LENGTH_SHORT).show();
            editMontant.requestFocus();
            return;
        }
        if (montantCents > 100000000) {   // 1,000,000.00 MAD max
            Toast.makeText(this, R.string.erreur_montant_grand, Toast.LENGTH_SHORT).show();
            editMontant.requestFocus();
            return;
        }
        if (marchand.isEmpty()) {
            Toast.makeText(this, R.string.erreur_marchand, Toast.LENGTH_SHORT).show();
            editMarchand.requestFocus();
            return;
        }
        if (idCoche == -1) {
            Toast.makeText(this, R.string.erreur_categorie, Toast.LENGTH_SHORT).show();
            return;
        }
        RadioButton boutonCoche = findViewById(idCoche);
        String categorie = boutonCoche.getText().toString();

        Depense d = new Depense(depenseId, montantCents, categorie, marchand, dateChoisie, paiementChoisi);
        if (depenseId == -1) {
            long nouvelId = db.ajouterDepense(d);
            if (nouvelId == -1) {
                Toast.makeText(this, R.string.erreur_enregistrement, Toast.LENGTH_SHORT).show();
                return;
            }
            d.setId((int) nouvelId);
        } else {
            db.modifierDepense(d);
        }

        if (recuId != -1) {
            db.lierRecu(recuId, d, photoPath);
        } else if (photoPath != null) {
            db.enregistrerPhotoDepense(d, photoPath);
        }

        AlerteBudget.verifier(this, categorie);

        if (depenseId == -1) {
            Toast.makeText(this, R.string.depense_ajoutee, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, R.string.depense_modifiee, Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        db.close();
        super.onDestroy();
    }
}
