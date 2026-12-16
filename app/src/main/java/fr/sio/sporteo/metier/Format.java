package fr.sio.sporteo.metier;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Mise en forme à la française de tout ce qui s'affiche : prix, dates, pourcentages, numéros. */
public final class Format {

    private Format() {
    }

    /** 129.9 -> « 129,90 € » */
    public static String prix(double montant) {
        return String.format(Locale.FRANCE, "%,.2f €", montant).replace(' ', ' ').replace(' ', ' ');
    }

    /** 108.25 -> « 108,25 € HT » */
    public static String prixHt(double montant) {
        return prix(montant) + " HT";
    }

    /** 20 -> « 20 % », 5.5 -> « 5,5 % » */
    public static String taux(double taux) {
        return taux == Math.rint(taux) ? String.format(Locale.FRANCE, "%.0f %%", taux)
                : String.format(Locale.FRANCE, "%.1f %%", taux);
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
        long pourcentage = Math.round(100 * (maintenant - avant) / avant);
        return pourcentage == 0 ? "=" : String.format(Locale.FRANCE, "%+d %%", pourcentage);   // jamais « -0 % »
    }

    /** Une date -> « 30/11/2026 ». */
    public static String date(Date t) {
        return t == null ? "-" : new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(t);
    }

    /** Une date et heure -> « 30/11/2026 14:05 ». */
    public static String dateHeure(Timestamp t) {
        return t == null ? "-" : new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(t);
    }

    /** Une heure -> « 14:05 ». */
    public static String heure(Timestamp t) {
        return t == null ? "-" : new SimpleDateFormat("HH:mm", Locale.FRANCE).format(t);
    }

    /** « Aujourd'hui », « Hier », « Lundi 30 novembre », ou « 30 novembre 2025 » pour une autre année. */
    public static String jour(Date t, Calendar maintenant) {
        if (t == null) {
            return "-";
        }
        Calendar jour = Calendar.getInstance(maintenant.getTimeZone(), Locale.FRANCE);
        jour.setTime(t);
        int ecart = joursEntre(jour, maintenant);
        if (ecart == 0) {
            return "Aujourd'hui";
        }
        if (ecart == 1) {
            return "Hier";
        }
        String motif = jour.get(Calendar.YEAR) == maintenant.get(Calendar.YEAR) ? "EEEE d MMMM" : "d MMMM yyyy";
        String texte = new SimpleDateFormat(motif, Locale.FRANCE).format(t);
        return Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
    }

    /** Nombre de jours de calendrier entre deux dates (sert à « Hier », « Lundi 30 novembre »…). */
    private static int joursEntre(Calendar avant, Calendar apres) {
        Calendar a = (Calendar) avant.clone();
        Calendar b = (Calendar) apres.clone();
        for (Calendar c : new Calendar[]{a, b}) {
            c.set(Calendar.HOUR_OF_DAY, 12);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
        }
        return (int) Math.round((b.getTimeInMillis() - a.getTimeInMillis()) / 86_400_000.0);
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

    /** Le numéro d'un client, tel que le vendeur le lit et le cherche : 4 -> « 000004 ». */
    public static String numeroClient(int id) {
        return String.format(Locale.ROOT, "%06d", id);
    }

    /** « 0639982001 » ou « +33639982001 » -> « 06 39 98 20 01 ». null ou vide -> null. */
    public static String telephone(String saisie) {
        if (saisie == null || saisie.trim().isEmpty()) {
            return null;
        }
        String chiffres = saisie.replaceAll("[^0-9+]", "");
        if (chiffres.startsWith("+33")) {
            chiffres = "0" + chiffres.substring(3);
        }
        if (chiffres.length() != 10) {
            return saisie.trim();
        }
        return chiffres.replaceAll("(\\d{2})(?=\\d)", "$1 ");
    }

    /** « Mixte » ne s'affiche pas ; les autres publics oui. */
    public static String publicCible(String p) {
        return p == null || "Mixte".equals(p) ? "" : p;
    }

    /** Les familles de tailles, dans l'ordre où la feuille « Filtrer » les montre. */
    public static final String[] FAMILLES_DE_TAILLES = {"De XS à XXL", "Pointures", "Enfant", "Matériel"};

    /**
     * La famille d'une taille, pour ranger les filtres : « 42 » et « 39-42 » sont des pointures, « 8 ans » est pour
     * un enfant, « T5 » ou « 2 places » du matériel. Renvoie null pour « Unique » : il n'y a rien à choisir.
     */
    public static String familleDeTaille(String taille) {
        if (taille == null || taille.equalsIgnoreCase("Unique")) {
            return null;
        }
        if (taille.matches("XS|S|M|L|XL|XXL")) {
            return FAMILLES_DE_TAILLES[0];
        }
        if (taille.matches("[0-9]{2}([-/][0-9]{2})?")) {
            return FAMILLES_DE_TAILLES[1];
        }
        return taille.endsWith(" ans") ? FAMILLES_DE_TAILLES[2] : FAMILLES_DE_TAILLES[3];
    }

    /**
     * Le prix d'une graduation (0 à 100) de la réglette des filtres. Quand l'écart est grand (un bidon à 3 €, un vélo
     * à 2 600 €), la courbe est serrée en bas, là où sont la plupart des produits. Les prix sont arrondis à un
     * chiffre simple : 1 €, puis 5, 10 et 50 € quand le prix monte.
     */
    public static double prixReglette(int graduation, double prixMin, double prixMax) {
        double min = Math.floor(prixMin);
        double max = Math.ceil(prixMax);
        if (graduation <= 0) {
            return min;
        }
        if (graduation >= 100) {
            return max;
        }
        double part = graduation / 100.0;
        double prix = min + (max - min) * (max - min > 300 ? Math.pow(part, 2.5) : part);
        int pas = prix < 50 ? 1 : prix < 200 ? 5 : prix < 500 ? 10 : 50;
        return Math.max(min, Math.min(max, Math.round(prix / pas) * pas));
    }
}
