package com.example.monbudget;

public class Depense {

    private int id;
    private double montant;
    private String categorie;
    private String marchand;
    private String date;        // yyyy-MM-dd
    private String paiement;

    public Depense(int id, double montant, String categorie, String marchand,
                   String date, String paiement) {
        this.id = id;
        this.montant = montant;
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

    public double getMontant() {
        return montant;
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
