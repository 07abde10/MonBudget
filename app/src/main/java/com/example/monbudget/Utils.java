package com.example.monbudget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Utils {

    // dates are saved like this: 2026-11-28
    private static final String PATTERN_DATE = "yyyy-MM-dd";

    // 428000 cents -> "4 280,00"
    public static String formatMontant(long montantCents) {
        double montant = montantCents / 100.0;
        return String.format(Locale.FRANCE, "%,.2f", montant);
    }

    // 31250 cents -> "312.50" (to put back in an EditText)
    public static String montantPourSaisie(long montantCents) {
        double montant = montantCents / 100.0;
        return String.format(Locale.US, "%.2f", montant);
    }

    // 172000 cents -> "1 720"
    public static String formatMontantCourt(long montantCents) {
        double montant = montantCents / 100.0;
        return String.format(Locale.FRANCE, "%,.0f", montant);
    }

    public static String formatDate(Date date) {
        return new SimpleDateFormat(PATTERN_DATE, Locale.US).format(date);
    }

    public static String aujourdhui() {
        return formatDate(new Date());
    }

    // date of n days ago
    public static String dateIlYa(int jours) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -jours);
        return formatDate(cal.getTime());
    }

    // "novembre"
    public static String nomMoisCourant() {
        return new SimpleDateFormat("MMMM", Locale.FRENCH).format(new Date());
    }

    // "2026-11"
    public static String moisCourant() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    public static boolean estCeMois(String date) {
        return date.startsWith(moisCourant());
    }

    // "2026-11-28" -> "28/11/2026"
    public static String dateLongue(String date) {
        try {
            Date d = new SimpleDateFormat(PATTERN_DATE, Locale.US).parse(date);
            return new SimpleDateFormat("dd/MM/yyyy", Locale.FRENCH).format(d);
        } catch (ParseException e) {
            return date;
        }
    }

    // "2026-11-28" -> Calendar (today if the text is not valid)
    public static Calendar versCalendar(String date) {
        Calendar cal = Calendar.getInstance();
        try {
            cal.setTime(new SimpleDateFormat(PATTERN_DATE, Locale.US).parse(date));
        } catch (ParseException e) {
            // keep today
        }
        return cal;
    }

    // "312,50" or "312.50" -> 31250 cents, returns -1 if the text is not a number
    public static long parseMontant(String texte) {
        String t = texte.trim().replace(" ", "").replace(",", ".");
        if (t.isEmpty()) {
            return -1;
        }
        try {
            double montant = Double.parseDouble(t);
            return Math.round(montant * 100);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // icon of each category
    public static int iconeCategorie(String categorie) {
        switch (categorie) {
            case "Courses":
                return R.drawable.ic_cart;
            case "Transport":
                return R.drawable.ic_car;
            case "Factures":
                return R.drawable.ic_bolt;
            case "Loisirs":
                return R.drawable.ic_star;
            default:
                return R.drawable.ic_heart;
        }
    }

    // loads a smaller version of a photo, so a big picture doesn't use all the memory
    public static Bitmap chargerImage(String chemin, int tailleMax) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;   // first read only the size
        BitmapFactory.decodeFile(chemin, options);

        int echelle = 1;
        while (options.outWidth / echelle > tailleMax || options.outHeight / echelle > tailleMax) {
            echelle = echelle * 2;
        }
        options.inJustDecodeBounds = false;
        options.inSampleSize = echelle;
        return BitmapFactory.decodeFile(chemin, options);
    }

    // monday = 0 ... sunday = 6
    public static int indexJourSemaine() {
        int jour = Calendar.getInstance().get(Calendar.DAY_OF_WEEK); // sunday = 1, monday = 2
        return (jour + 5) % 7;
    }

    public static boolean estCetteSemaine(String date) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -indexJourSemaine());
        String lundi = formatDate(cal.getTime());
        cal.add(Calendar.DAY_OF_MONTH, 6);
        String dimanche = formatDate(cal.getTime());
        // the format yyyy-MM-dd can be compared as text
        return date.compareTo(lundi) >= 0 && date.compareTo(dimanche) <= 0;
    }

    // days left in the month, today included
    public static int joursRestantsDansMois() {
        Calendar cal = Calendar.getInstance();
        int dernierJour = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int jourActuel = cal.get(Calendar.DAY_OF_MONTH);
        return dernierJour - jourActuel + 1;
    }

    // "Aujourd'hui", "Hier" or "25/11"
    public static String labelDate(Context context, String date) {
        if (date.equals(aujourdhui())) {
            return context.getString(R.string.aujourdhui);
        }
        if (date.equals(dateIlYa(1))) {
            return context.getString(R.string.hier);
        }
        try {
            Date d = new SimpleDateFormat(PATTERN_DATE, Locale.US).parse(date);
            return new SimpleDateFormat("dd/MM", Locale.FRENCH).format(d);
        } catch (ParseException e) {
            return date;
        }
    }
}
