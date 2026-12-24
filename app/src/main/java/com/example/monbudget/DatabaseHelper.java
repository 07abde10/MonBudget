package com.example.monbudget;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteException;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NOM = "monbudget.db";
    private static final int DB_VERSION = 5;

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
                + "montantCents INTEGER NOT NULL, "
                + "categorie TEXT NOT NULL, "
                + "marchand TEXT NOT NULL, "
                + "date TEXT NOT NULL, "
                + "paiement TEXT)");

        db.execSQL("CREATE TABLE budgets ("
                + "categorie TEXT PRIMARY KEY, "
                + "montantCents INTEGER NOT NULL)");

        db.execSQL("CREATE TABLE utilisateurs ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "email TEXT NOT NULL UNIQUE, "
                + "mot_de_passe TEXT NOT NULL, "
                + "mot_de_passe_salt TEXT NOT NULL, "
                + "nom TEXT NOT NULL DEFAULT '')");

        db.execSQL("CREATE TABLE recus ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "photo TEXT NOT NULL, "
                + "marchand TEXT, "
                + "montantCents INTEGER, "
                + "date TEXT, "
                + "depense_id INTEGER)");

        // default budgets, the user can change them in the Budgets screen
        String[] categories = context.getResources().getStringArray(R.array.categories);
        long[] montantsCents = {200000, 60000, 150000, 80000, 50000};
        ajouterBudget(db, BUDGET_TOTAL, 600000);
        for (int i = 0; i < categories.length; i++) {
            ajouterBudget(db, categories[i], montantsCents[i]);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 -> v2: add the utilisateurs table without wiping existing data
        if (oldVersion < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS utilisateurs ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "email TEXT NOT NULL UNIQUE, "
                    + "mot_de_passe TEXT NOT NULL, "
                    + "mot_de_passe_salt TEXT NOT NULL)");
        }
        // v2 -> v3: add salt column (if missing), convert montant REAL -> montantCents INTEGER
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE utilisateurs ADD COLUMN mot_de_passe_salt TEXT DEFAULT ''");
            } catch (SQLiteException e) {
                // column already exists, ignore
            }
        }
        // v3 -> v4: safety net for anyone stuck on v3
        if (oldVersion < 4) {
            try {
                db.execSQL("ALTER TABLE utilisateurs ADD COLUMN mot_de_passe_salt TEXT DEFAULT ''");
            } catch (SQLiteException e) {
                // column already exists, ignore
            }
        }
        // v4 -> v5: add the nom (name) column to utilisateurs
        if (oldVersion < 5) {
            try {
                db.execSQL("ALTER TABLE utilisateurs ADD COLUMN nom TEXT NOT NULL DEFAULT ''");
            } catch (SQLiteException e) {
                // column already exists, ignore
            }
        }

        // for any upgrade from v2 or earlier, recreate the money tables
        // to replace montant REAL NOT NULL with montantCents INTEGER
        // (the old NOT NULL column blocks inserts if we only set montantCents)
        if (oldVersion < 3) {
            migrerTableDepenses(db);
            migrerTableBudgets(db);
            migrerTableRecus(db);
        }
    }

    // recreate a table with montantCents INTEGER instead of montant REAL, converting data
    private void migrerTable(SQLiteDatabase db, String nomTable, String colonnesSansMontant, String requeteCopie) {
        String nouvelleTable = nomTable + "_new";
        try {
            db.execSQL("CREATE TABLE " + nouvelleTable + " (" + colonnesSansMontant + ")");
            db.execSQL(requeteCopie);
            db.execSQL("DROP TABLE " + nomTable);
            db.execSQL("ALTER TABLE " + nouvelleTable + " RENAME TO " + nomTable);
        } catch (SQLiteException e) {
            // if anything fails, leave the table as-is
            try { db.execSQL("DROP TABLE IF EXISTS " + nouvelleTable); } catch (SQLiteException ignored) {}
        }
    }

    private void migrerTableDepenses(SQLiteDatabase db) {
        migrerTable(db, "depenses",
                "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "montantCents INTEGER NOT NULL, "
                        + "categorie TEXT NOT NULL, "
                        + "marchand TEXT NOT NULL, "
                        + "date TEXT NOT NULL, "
                        + "paiement TEXT",
                "INSERT INTO depenses_new (id, montantCents, categorie, marchand, date, paiement) "
                        + "SELECT id, ROUND(montant * 100), categorie, marchand, date, paiement FROM depenses");
    }

    private void migrerTableBudgets(SQLiteDatabase db) {
        migrerTable(db, "budgets",
                "categorie TEXT PRIMARY KEY, "
                        + "montantCents INTEGER NOT NULL",
                "INSERT INTO budgets_new (categorie, montantCents) "
                        + "SELECT categorie, ROUND(montant * 100) FROM budgets");
    }

    private void migrerTableRecus(SQLiteDatabase db) {
        migrerTable(db, "recus",
                "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "photo TEXT NOT NULL, "
                        + "marchand TEXT, "
                        + "montantCents INTEGER, "
                        + "date TEXT, "
                        + "depense_id INTEGER",
                "INSERT INTO recus_new (id, photo, marchand, montantCents, date, depense_id) "
                        + "SELECT id, photo, marchand, ROUND(montant * 100), date, depense_id FROM recus");
    }

    private void ajouterBudget(SQLiteDatabase db, String categorie, long montantCents) {
        ContentValues v = new ContentValues();
        v.put("categorie", categorie);
        v.put("montantCents", montantCents);
        db.insert("budgets", null, v);
    }

    // ---------- expenses (CRUD) ----------

    private ContentValues valeursDepense(Depense d) {
        ContentValues v = new ContentValues();
        v.put("montantCents", d.getMontantCents());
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
        r.put("montantCents", d.getMontantCents());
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
                c.getLong(c.getColumnIndexOrThrow("montantCents")),
                c.getString(c.getColumnIndexOrThrow("categorie")),
                c.getString(c.getColumnIndexOrThrow("marchand")),
                c.getString(c.getColumnIndexOrThrow("date")),
                c.getString(c.getColumnIndexOrThrow("paiement")));
    }

    // total spent in a category for a month, mois = "2026-11" (returns cents)
    public long totalCategorieMois(String categorie, String mois) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT SUM(montantCents) FROM depenses WHERE categorie = ? AND date LIKE ?",
                new String[]{categorie, mois + "%"});
        long total = 0;
        if (c.moveToFirst()) {
            total = c.getLong(0);  // 0 if there is no expense
        }
        c.close();
        return total;
    }

    // ---------- budgets ----------

    public long getBudget(String categorie) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT montantCents FROM budgets WHERE categorie = ?", new String[]{categorie});
        long montant = 0;
        if (c.moveToFirst()) {
            montant = c.getLong(0);
        }
        c.close();
        return montant;
    }

    public void setBudget(String categorie, long montantCents) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("categorie", categorie);
        v.put("montantCents", montantCents);
        db.insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---------- receipts ----------

    public long ajouterRecu(String photo, String marchand, long montantCents, String date) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("photo", photo);
        v.put("marchand", marchand);
        v.put("montantCents", montantCents);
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
        v.put("montantCents", d.getMontantCents());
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
        v.put("montantCents", d.getMontantCents());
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
        long montantCents = 0;
        int indexMontant = c.getColumnIndexOrThrow("montantCents");
        if (!c.isNull(indexMontant)) {
            montantCents = c.getLong(indexMontant);
        }
        return new Recu(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("photo")),
                c.getString(c.getColumnIndexOrThrow("marchand")),
                montantCents,
                c.getString(c.getColumnIndexOrThrow("date")),
                depenseId);
    }

    // ---------- authentification ----------

    private String genererSel() {
        SecureRandom random = new SecureRandom();
        byte[] sel = new byte[16];
        random.nextBytes(sel);
        StringBuilder sb = new StringBuilder();
        for (byte b : sel) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private String hashMotDePasse(String password, String sel) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(sel.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            byte[] hash = md.digest(password.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return password;
        }
    }

    public boolean utilisateurExiste(String email) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT 1 FROM utilisateurs WHERE email = ?", new String[]{email});
        boolean existe = c.moveToFirst();
        c.close();
        return existe;
    }

    public long ajouterUtilisateur(String email, String password, String nom) {
        if (utilisateurExiste(email)) {
            return -1;
        }
        String sel = genererSel();
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("email", email);
        v.put("mot_de_passe", hashMotDePasse(password, sel));
        v.put("mot_de_passe_salt", sel);
        v.put("nom", nom);
        return db.insert("utilisateurs", null, v);
    }

    public String getNomUtilisateur(String email) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT nom FROM utilisateurs WHERE email = ?", new String[]{email});
        String nom = null;
        if (c.moveToFirst()) {
            nom = c.getString(0);
        }
        c.close();
        return nom;
    }

    public boolean verifierMotDePasse(String email, String password) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT mot_de_passe, mot_de_passe_salt FROM utilisateurs WHERE email = ?", new String[]{email});
        boolean ok = false;
        if (c.moveToFirst()) {
            String hashStocke = c.getString(0);
            String sel = c.getString(1);
            ok = hashStocke.equals(hashMotDePasse(password, sel));
        }
        c.close();
        return ok;
    }
}
