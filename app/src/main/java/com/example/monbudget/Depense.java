package com.example.monbudget;

public class Depense {

    private int id;
    private long montantCents;   // stored in cents to avoid floating-point rounding errors
    private String categorie;
    private String marchand;
    private String date;        // yyyy-MM-dd
    private String paiement;

    public Depense(int id, long montantCents, String categorie, String marchand,
                   String date, String paiement) {
        this.id = id;
        this.montantCents = montantCents;
        this.categorie = categorie;
        this.marchand = marchand;
        this.date = date;
        this.paiement = paiement;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public long getMontantCents() {
        return montantCents;
    }

    public void setMontantCents(long montantCents) {
        this.montantCents = montantCents;
    }

    // backward-compatible helper: returns the amount as a double (for display only)
    public double getMontant() {
        return montantCents / 100.0;
    }

    public String getCategorie() {
        return categorie;
    }

    public String getMarchand() {
        return marchand;
    }

    public String getDate() {
        return date;
    }

    public String getPaiement() {
        return paiement;
    }

    // used by the ArrayAdapter for the first line of the row
    @Override
    public String toString() {
        return marchand;
    }
}
