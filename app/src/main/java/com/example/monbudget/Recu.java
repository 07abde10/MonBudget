package com.example.monbudget;

public class Recu {

    private int id;
    private String photo;       // path of the image file
    private String marchand;
    private long montantCents;  // stored in cents to avoid floating-point rounding errors
    private String date;        // yyyy-MM-dd
    private int depenseId;      // 0 = not linked to an expense

    public Recu(int id, String photo, String marchand, long montantCents, String date, int depenseId) {
        this.id = id;
        this.photo = photo;
        this.marchand = marchand;
        this.montantCents = montantCents;
        this.date = date;
        this.depenseId = depenseId;
    }

    public int getId() {
        return id;
    }

    public String getPhoto() {
        return photo;
    }

    public String getMarchand() {
        return marchand;
    }

    public long getMontantCents() {
        return montantCents;
    }

    // backward-compatible helper: returns the amount as a double (for display only)
    public double getMontant() {
        return montantCents / 100.0;
    }

    public String getDate() {
        return date;
    }

    public int getDepenseId() {
        return depenseId;
    }

    public boolean estLie() {
        return depenseId > 0;
    }

    @Override
    public String toString() {
        return marchand;
    }
}
