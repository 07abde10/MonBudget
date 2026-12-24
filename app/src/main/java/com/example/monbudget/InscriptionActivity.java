package com.example.monbudget;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

// inscription : crée un compte et ouvre une session
public class InscriptionActivity extends BaseActivity {

    private EditText editNom, editEmail, editPassword, editConfirm;
    private DatabaseHelper db;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inscription);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.titre_inscription);
        }

        db = new DatabaseHelper(this);
        session = new SessionManager(this);

        editNom = findViewById(R.id.editNom);
        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        editConfirm = findViewById(R.id.editConfirm);
        Button btnSinscrire = findViewById(R.id.btnSinscrire);
        TextView txtVersConnexion = findViewById(R.id.txtVersConnexion);

        btnSinscrire.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tenterInscription();
            }
        });

        txtVersConnexion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.ouvrir(InscriptionActivity.this, ConnexionActivity.class);
                finish();
            }
        });
    }

    private void tenterInscription() {
        String nom = editNom.getText().toString().trim();
        String email = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString();
        String confirm = editConfirm.getText().toString();

        if (nom.isEmpty() || email.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, R.string.erreur_champs_obligatoires, Toast.LENGTH_SHORT).show();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, R.string.erreur_email_invalide, Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.equals(confirm)) {
            Toast.makeText(this, R.string.erreur_mot_de_passe_pas_identique, Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, R.string.erreur_mot_de_passe_court, Toast.LENGTH_SHORT).show();
            return;
        }

        long id = db.ajouterUtilisateur(email, password, nom);
        if (id == -1) {
            Toast.makeText(this, R.string.erreur_email_deja_utilise, Toast.LENGTH_SHORT).show();
            return;
        }

        // inscription réussie : on ouvre une session et on va sur l'accueil
        session.createSession(email, nom);
        Toast.makeText(this, R.string.inscription_reussie, Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
