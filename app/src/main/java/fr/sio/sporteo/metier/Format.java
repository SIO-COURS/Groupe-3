package fr.sio.sporteo.metier;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Locale;

/** Mise en forme à la française de tout ce qui s'affiche : prix, dates, pourcentages. */
public final class Format {

    private Format() {
    }

    /** 129.9 -> « 129,90 € » */
    public static String prix(double montant) {
        return String.format(Locale.FRANCE, "%,.2f €", montant).replace(' ', ' ').replace(' ', ' ');
    }

    /** 24900 -> « 24 900 € » (sans centimes, pour les gros chiffres du tableau de bord) */
    public static String montantRond(double montant) {
        return String.format(Locale.FRANCE, "%,.0f €", montant).replace(' ', ' ').replace(' ', ' ');
    }

    /** 12.345 -> « 12,3 % » */
    public static String pourcent(double valeur) {
        return String.format(Locale.FRANCE, "%.1f %%", valeur);
    }

    /** Évolution entre deux valeurs : « +12 % », « -3 % », ou « = » si aucune donnée avant. */
    public static String evolution(double avant, double maintenant) {
        if (avant == 0) {
            return maintenant == 0 ? "=" : "nouveau";
        }
        double pourcentage = 100 * (maintenant - avant) / avant;
        return String.format(Locale.FRANCE, "%+.0f %%", pourcentage);
    }

    public static String date(Timestamp t) {
        return t == null ? "-" : new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(t);
    }

    public static String dateHeure(Timestamp t) {
        return t == null ? "-" : new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(t);
    }

    /** Note de 1 à 5 -> « ★★★★☆ » */
    public static String etoiles(double note) {
        int pleines = (int) Math.round(note);
        StringBuilder s = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            s.append(i <= pleines ? '★' : '☆');
        }
        return s.toString();
    }
}
