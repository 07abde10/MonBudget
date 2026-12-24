package com.example.monbudget;

import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.io.File;

// full photo of a receipt (extra "recu_id")
public class PhotoActivity extends BaseActivity {

    private ImageView imgPhoto;
    private TextView txtInfos, txtStatut;
    private Button btnCreerDepense, btnSupprimer;

    private DatabaseHelper db;
    private int recuId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo);
        afficherRetour();
        db = new DatabaseHelper(this);

        imgPhoto = findViewById(R.id.imgPhoto);
        txtInfos = findViewById(R.id.txtInfos);
        txtStatut = findViewById(R.id.txtStatut);
        btnCreerDepense = findViewById(R.id.btnCreerDepense);
        btnSupprimer = findViewById(R.id.btnSupprimer);

        recuId = getIntent().getIntExtra("recu_id", -1);

        // "Non lié" receipt: create the expense from it
        btnCreerDepense.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(PhotoActivity.this, NouvelleDepenseActivity.class);
                intent.putExtra("recu_id", recuId);
                startActivity(intent);
            }
        });

        btnSupprimer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmerSuppression();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Recu recu = db.getRecu(recuId);
        if (recu == null) {
            finish();
            return;
        }
        setTitle(recu.getMarchand());

        Bitmap image = Utils.chargerImage(recu.getPhoto(), 1600);
        if (image != null) {
            imgPhoto.setImageBitmap(image);
        } else {
            Toast.makeText(this, R.string.erreur_photo, Toast.LENGTH_SHORT).show();
        }

        txtInfos.setText(getString(R.string.recu_infos, recu.getMarchand(),
                Utils.formatMontant(recu.getMontantCents()), Utils.dateLongue(recu.getDate())));

        if (recu.estLie()) {
            txtStatut.setText(R.string.recu_lie);
            btnCreerDepense.setVisibility(View.GONE);
            btnSupprimer.setVisibility(View.GONE);   // delete the expense instead
        } else {
            txtStatut.setText(R.string.non_lie);
            btnCreerDepense.setVisibility(View.VISIBLE);
            btnSupprimer.setVisibility(View.VISIBLE);
        }
    }

    private void confirmerSuppression() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.supprimer_recu_titre)
                .setMessage(R.string.supprimer_recu_message)
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.supprimer, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Recu recu = db.getRecu(recuId);
                        if (recu != null) {
                            new File(recu.getPhoto()).delete();   // remove the image file too
                        }
                        db.supprimerRecu(recuId);
                        Toast.makeText(PhotoActivity.this, R.string.recu_supprime, Toast.LENGTH_SHORT).show();
                        finish();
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
