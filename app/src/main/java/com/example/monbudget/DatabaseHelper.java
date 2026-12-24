package com.example.monbudget;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NOM = "monbudget.db";
    private static final int DB_VERSION = 6;

    // name used in the budgets table for the budget of the whole month
    public static final String BUDGET_TOTAL = "TOTAL";

    private Context context;

    public DatabaseHelper(Context context) {
        super(context, DB_NOM, null, DB_VERSION);
        this.context = context;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        creerTableDepenses(db, "depenses");
        creerTableBudgets(db, "budgets");
        creerTableUtilisateurs(db, "utilisateurs");
        creerTableRecus(db, "recus");

        // default budgets, the user can change them in the Budgets screen
        creerBudgetsParDefaut(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Repair the schema from what is actually stored in the database,
        // instead of relying only on oldVersion. Earlier builds bumped the
        // database version without recreating the money tables, so the old
        // "montant REAL NOT NULL" column can still be present and blocks inserts.
        migrerSchema(db);
    }

    private void migrerSchema(SQLiteDatabase db) {
        // ---- utilisateurs ----
        if (!tableExiste(db, "utilisateurs")) {
            creerTableUtilisateurs(db, "utilisateurs");
        } else {
            if (!colonneExiste(db, "utilisateurs", "mot_de_passe_salt")) {
                db.execSQL("ALTER TABLE utilisateurs ADD COLUMN mot_de_passe_salt TEXT NOT NULL DEFAULT ''");
            }
            if (!colonneExiste(db, "utilisateurs", "nom")) {
                db.execSQL("ALTER TABLE utilisateurs ADD COLUMN nom TEXT NOT NULL DEFAULT ''");
            }
        }

        // ---- depenses ----
        if (!tableExiste(db, "depenses")) {
            creerTableDepenses(db, "depenses");
        } else if (aAncienMontant(db, "depenses") || !colonneExiste(db, "depenses", "montantCents")) {
            recreerTableDepenses(db);
        }

        // ---- budgets ----
        if (!tableExiste(db, "budgets")) {
            creerTableBudgets(db, "budgets");
            creerBudgetsParDefaut(db);
        } else if (aAncienMontant(db, "budgets") || !colonneExiste(db, "budgets", "montantCents")) {
            recreerTableBudgets(db);
        }

        // ---- recus ----
        if (!tableExiste(db, "recus")) {
            creerTableRecus(db, "recus");
        } else if (aAncienMontant(db, "recus") || !colonneExiste(db, "recus", "montantCents")) {
            recreerTableRecus(db);
        }
    }

    // true if the old REAL "montant" column still exists
    private boolean aAncienMontant(SQLiteDatabase db, String table) {
        return colonneExiste(db, table, "montant");
    }

    private boolean tableExiste(SQLiteDatabase db, String table) {
        Cursor c = db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?",
                new String[]{table});
        boolean existe = c.moveToFirst();
        c.close();
        return existe;
    }

    private boolean colonneExiste(SQLiteDatabase db, String table, String colonne) {
        Cursor c = db.rawQuery("PRAGMA table_info(" + table + ")", null);
        boolean existe = false;
        int idxNom = c.getColumnIndex("name");
        while (c.moveToNext()) {
            if (colonne.equals(c.getString(idxNom))) {
                existe = true;
                break;
            }
        }
        c.close();
        return existe;
    }

    private void creerTableDepenses(SQLiteDatabase db, String nom) {
        db.execSQL("CREATE TABLE " + nom + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "montantCents INTEGER NOT NULL, "
                + "categorie TEXT NOT NULL, "
                + "marchand TEXT NOT NULL, "
                + "date TEXT NOT NULL, "
                + "paiement TEXT)");
    }

    private void creerTableBudgets(SQLiteDatabase db, String nom) {
        db.execSQL("CREATE TABLE " + nom + " ("
                + "categorie TEXT PRIMARY KEY, "
                + "montantCents INTEGER NOT NULL)");
    }

    private void creerTableUtilisateurs(SQLiteDatabase db, String nom) {
        db.execSQL("CREATE TABLE " + nom + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "email TEXT NOT NULL UNIQUE, "
                + "mot_de_passe TEXT NOT NULL, "
                + "mot_de_passe_salt TEXT NOT NULL, "
                + "nom TEXT NOT NULL DEFAULT '')");
    }

    private void creerTableRecus(SQLiteDatabase db, String nom) {
        db.execSQL("CREATE TABLE " + nom + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "photo TEXT NOT NULL, "
                + "marchand TEXT, "
                + "montantCents INTEGER, "
                + "date TEXT, "
                + "depense_id INTEGER)");
    }

    private void creerBudgetsParDefaut(SQLiteDatabase db) {
        String[] categories = context.getResources().getStringArray(R.array.categories);
        long[] montantsCents = {200000, 60000, 150000, 80000, 50000};
        ajouterBudget(db, BUDGET_TOTAL, 600000);
        for (int i = 0; i < categories.length; i++) {
            ajouterBudget(db, categories[i], montantsCents[i]);
        }
    }

    // rebuild a table to drop the legacy REAL "montant" column and keep montantCents
    private void recreerTableDepenses(SQLiteDatabase db) {
        boolean aCents = colonneExiste(db, "depenses", "montantCents");
        boolean aMontant = colonneExiste(db, "depenses", "montant");
        String exprMontant;
        if (aCents && aMontant) {
            exprMontant = "CASE WHEN montantCents IS NOT NULL THEN montantCents "
                    + "WHEN montant IS NOT NULL THEN CAST(ROUND(montant * 100) AS INTEGER) ELSE 0 END";
        } else if (aCents) {
            exprMontant = "COALESCE(montantCents, 0)";
        } else if (aMontant) {
            exprMontant = "COALESCE(CAST(ROUND(montant * 100) AS INTEGER), 0)";
        } else {
            exprMontant = "0";
        }
        db.execSQL("DROP TABLE IF EXISTS depenses_new");
        creerTableDepenses(db, "depenses_new");
        db.execSQL("INSERT INTO depenses_new (id, montantCents, categorie, marchand, date, paiement) "
                + "SELECT id, " + exprMontant + ", categorie, marchand, date, paiement FROM depenses");
        db.execSQL("DROP TABLE depenses");
        db.execSQL("ALTER TABLE depenses_new RENAME TO depenses");
    }

    private void recreerTableBudgets(SQLiteDatabase db) {
        boolean aCents = colonneExiste(db, "budgets", "montantCents");
        boolean aMontant = colonneExiste(db, "budgets", "montant");
        String exprMontant;
        if (aCents && aMontant) {
            exprMontant = "CASE WHEN montantCents IS NOT NULL THEN montantCents "
                    + "WHEN montant IS NOT NULL THEN CAST(ROUND(montant * 100) AS INTEGER) ELSE 0 END";
        } else if (aCents) {
            exprMontant = "COALESCE(montantCents, 0)";
        } else if (aMontant) {
            exprMontant = "COALESCE(CAST(ROUND(montant * 100) AS INTEGER), 0)";
        } else {
            exprMontant = "0";
        }
        db.execSQL("DROP TABLE IF EXISTS budgets_new");
        creerTableBudgets(db, "budgets_new");
        db.execSQL("INSERT INTO budgets_new (categorie, montantCents) "
                + "SELECT categorie, " + exprMontant + " FROM budgets");
        db.execSQL("DROP TABLE budgets");
        db.execSQL("ALTER TABLE budgets_new RENAME TO budgets");
    }

    private void recreerTableRecus(SQLiteDatabase db) {
        boolean aCents = colonneExiste(db, "recus", "montantCents");
        boolean aMontant = colonneExiste(db, "recus", "montant");
        String exprMontant;
        if (aCents && aMontant) {
            exprMontant = "CASE WHEN montantCents IS NOT NULL THEN montantCents "
                    + "WHEN montant IS NOT NULL THEN CAST(ROUND(montant * 100) AS INTEGER) ELSE NULL END";
        } else if (aCents) {
            exprMontant = "montantCents";
        } else if (aMontant) {
            exprMontant = "CASE WHEN montant IS NOT NULL THEN CAST(ROUND(montant * 100) AS INTEGER) ELSE NULL END";
        } else {
            exprMontant = "NULL";
        }
        db.execSQL("DROP TABLE IF EXISTS recus_new");
        creerTableRecus(db, "recus_new");
        db.execSQL("INSERT INTO recus_new (id, photo, marchand, montantCents, date, depense_id) "
                + "SELECT id, photo, marchand, " + exprMontant + ", date, depense_id FROM recus");
        db.execSQL("DROP TABLE recus");
        db.execSQL("ALTER TABLE recus_new RENAME TO recus");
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
