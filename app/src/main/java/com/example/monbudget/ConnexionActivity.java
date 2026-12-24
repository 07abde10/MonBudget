package com.example.monbudget;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

// connexion : vérifie les identifiants et ouvre une session
public class ConnexionActivity extends BaseActivity {

    private EditText editEmail, editPassword;
    private DatabaseHelper db;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_connexion);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.titre_connexion);
        }

        db = new DatabaseHelper(this);
        session = new SessionManager(this);

        editEmail = findViewById(R.id.editEmail);
        editPassword = findViewById(R.id.editPassword);
        Button btnSeConnecter = findViewById(R.id.btnSeConnecter);
        TextView txtVersInscription = findViewById(R.id.txtVersInscription);

        btnSeConnecter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tenterConnexion();
            }
        });

        txtVersInscription.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.ouvrir(ConnexionActivity.this, InscriptionActivity.class);
                finish();
            }
        });
    }

    private void tenterConnexion() {
        String email = editEmail.getText().toString().trim();
        String password = editPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.erreur_champs_obligatoires, Toast.LENGTH_SHORT).show();
            return;
        }

        if (db.verifierMotDePasse(email, password)) {
            // connexion réussie : on ouvre une session et on va sur l'accueil
            String nom = db.getNomUtilisateur(email);
            session.createSession(email, nom);
            Toast.makeText(this, R.string.connexion_reussie, Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, R.string.erreur_email_ou_mot_de_passe, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
