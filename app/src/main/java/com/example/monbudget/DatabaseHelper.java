package com.example.monbudget;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NOM = "monbudget.db";
    private static final int DB_VERSION = 1;

    // name used in the budgets table for the budget of the whole month
    public static final String BUDGET_TOTAL = "TOTAL";

    private Context context;

    public DatabaseHelper(Context context) {
        super(context, DB_NOM, null, DB_VERSION);
        this.context = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE depenses ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "montant REAL NOT NULL, "
                + "categorie TEXT NOT NULL, "
                + "marchand TEXT NOT NULL, "
                + "date TEXT NOT NULL, "
                + "paiement TEXT)");

        db.execSQL("CREATE TABLE budgets ("
                + "categorie TEXT PRIMARY KEY, "
                + "montant REAL NOT NULL)");

        db.execSQL("CREATE TABLE recus ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "photo TEXT NOT NULL, "
                + "marchand TEXT, "
                + "montant REAL, "
                + "date TEXT, "
                + "depense_id INTEGER)");

        // default budgets, the user can change them in the Budgets screen
        String[] categories = context.getResources().getStringArray(R.array.categories);
        double[] montants = {2000, 600, 1500, 800, 500};
        ajouterBudget(db, BUDGET_TOTAL, 6000);
        for (int i = 0; i < categories.length; i++) {
            ajouterBudget(db, categories[i], montants[i]);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS depenses");
        db.execSQL("DROP TABLE IF EXISTS budgets");
        db.execSQL("DROP TABLE IF EXISTS recus");
        onCreate(db);
    }

    private void ajouterBudget(SQLiteDatabase db, String categorie, double montant) {
        ContentValues v = new ContentValues();
        v.put("categorie", categorie);
        v.put("montant", montant);
        db.insert("budgets", null, v);
    }

    // ---------- expenses (CRUD) ----------

    private ContentValues valeursDepense(Depense d) {
        ContentValues v = new ContentValues();
        v.put("montant", d.getMontant());
        v.put("categorie", d.getCategorie());
        v.put("marchand", d.getMarchand());
        v.put("date", d.getDate());
        v.put("paiement", d.getPaiement());
        return v;
    }

    public long ajouterDepense(Depense d) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert("depenses", null, valeursDepense(d));
    }

    public void modifierDepense(Depense d) {
        SQLiteDatabase db = getWritableDatabase();
        String[] args = {String.valueOf(d.getId())};
        db.update("depenses", valeursDepense(d), "id = ?", args);

        // keep the linked receipt up to date
        ContentValues r = new ContentValues();
        r.put("marchand", d.getMarchand());
        r.put("montant", d.getMontant());
        r.put("date", d.getDate());
        db.update("recus", r, "depense_id = ?", args);
    }

    public void supprimerDepense(int id) {
        SQLiteDatabase db = getWritableDatabase();
        String[] args = {String.valueOf(id)};
        db.delete("depenses", "id = ?", args);

        // the receipt is kept but is not linked anymore
        ContentValues r = new ContentValues();
        r.putNull("depense_id");
        db.update("recus", r, "depense_id = ?", args);
    }

    public Depense getDepense(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM depenses WHERE id = ?", new String[]{String.valueOf(id)});
        Depense d = null;
        if (c.moveToFirst()) {
            d = lireDepense(c);
        }
        c.close();
        return d;
    }

    // newest first
    public ArrayList<Depense> getDepenses() {
        ArrayList<Depense> liste = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM depenses ORDER BY date DESC, id DESC", null);
        while (c.moveToNext()) {
            liste.add(lireDepense(c));
        }
        c.close();
        return liste;
    }

    private Depense lireDepense(Cursor c) {
        return new Depense(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getDouble(c.getColumnIndexOrThrow("montant")),
                c.getString(c.getColumnIndexOrThrow("categorie")),
                c.getString(c.getColumnIndexOrThrow("marchand")),
                c.getString(c.getColumnIndexOrThrow("date")),
                c.getString(c.getColumnIndexOrThrow("paiement")));
    }

    // total spent in a category for a month, mois = "2026-11"
    public double totalCategorieMois(String categorie, String mois) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT SUM(montant) FROM depenses WHERE categorie = ? AND date LIKE ?",
                new String[]{categorie, mois + "%"});
        double total = 0;
        if (c.moveToFirst()) {
            total = c.getDouble(0);  // 0 if there is no expense
        }
        c.close();
        return total;
    }

    // ---------- budgets ----------

    public double getBudget(String categorie) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT montant FROM budgets WHERE categorie = ?", new String[]{categorie});
        double montant = 0;
        if (c.moveToFirst()) {
            montant = c.getDouble(0);
        }
        c.close();
        return montant;
    }

    public void setBudget(String categorie, double montant) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("categorie", categorie);
        v.put("montant", montant);
        db.insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------- receipts ----------

    public long ajouterRecu(String photo, String marchand, double montant, String date) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("photo", photo);
        v.put("marchand", marchand);
        v.put("montant", montant);
        v.put("date", date);
        v.putNull("depense_id");
        return db.insert("recus", null, v);
    }

    // saves the photo of an expense: updates its receipt, or creates one
    public void enregistrerPhotoDepense(Depense d, String photo) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("photo", photo);
        v.put("marchand", d.getMarchand());
        v.put("montant", d.getMontant());
        v.put("date", d.getDate());
        v.put("depense_id", d.getId());

        Recu existant = getRecuDeDepense(d.getId());
        if (existant == null) {
            db.insert("recus", null, v);
        } else {
            db.update("recus", v, "id = ?", new String[]{String.valueOf(existant.getId())});
        }
    }

    // links a "Non lié" receipt to an expense
    public void lierRecu(int recuId, Depense d, String photo) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("photo", photo);
        v.put("marchand", d.getMarchand());
        v.put("montant", d.getMontant());
        v.put("date", d.getDate());
        v.put("depense_id", d.getId());
        db.update("recus", v, "id = ?", new String[]{String.valueOf(recuId)});
    }

    public void supprimerRecu(int id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("recus", "id = ?", new String[]{String.valueOf(id)});
    }

    public Recu getRecu(int id) {
        return premierRecu("SELECT * FROM recus WHERE id = ?", String.valueOf(id));
    }

    public Recu getRecuDeDepense(int depenseId) {
        return premierRecu("SELECT * FROM recus WHERE depense_id = ?", String.valueOf(depenseId));
    }

    private Recu premierRecu(String sql, String arg) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(sql, new String[]{arg});
        Recu r = null;
        if (c.moveToFirst()) {
            r = lireRecu(c);
        }
        c.close();
        return r;
    }

    public ArrayList<Recu> getRecus() {
        ArrayList<Recu> liste = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM recus ORDER BY date DESC, id DESC", null);
        while (c.moveToNext()) {
            liste.add(lireRecu(c));
        }
        c.close();
        return liste;
    }

    private Recu lireRecu(Cursor c) {
        int indexDepense = c.getColumnIndexOrThrow("depense_id");
        int depenseId = 0;
        if (!c.isNull(indexDepense)) {
            depenseId = c.getInt(indexDepense);
        }
        return new Recu(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("photo")),
                c.getString(c.getColumnIndexOrThrow("marchand")),
                c.getDouble(c.getColumnIndexOrThrow("montant")),
                c.getString(c.getColumnIndexOrThrow("date")),
                depenseId);
    }
}
