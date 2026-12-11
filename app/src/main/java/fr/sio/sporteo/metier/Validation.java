package fr.sio.sporteo.metier;

import java.util.regex.Pattern;

/**
 * Vérifications des saisies avant d'interroger la base.
 * Chaque méthode renvoie null si tout va bien, sinon le message à afficher à l'utilisateur.
 */
public final class Validation {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
    private static final Pattern CODE_POSTAL = Pattern.compile("^\\d{5}$");
    /** Numéro français : 10 chiffres commençant par 0, ou +33 suivi de 9 chiffres. */
    private static final Pattern TELEPHONE = Pattern.compile("^(0[1-9]\\d{8}|\\+33[1-9]\\d{8})$");
    private static final Pattern DATE = Pattern.compile("^(\\d{2})/?(\\d{2})/?(\\d{4})$");   // « / » facultatifs

    /** Longueur minimale d'un mot de passe pour un nouveau compte (ENF-03). */
    public static final int LONGUEUR_MIN_MOT_DE_PASSE = 8;

    private Validation() {
    }

    /** Email obligatoire et bien formé ; renvoie le message d'erreur à afficher, ou null si c'est bon. */
    public static String email(String email) {
        if (email == null || email.trim().isEmpty()) {
            return "Saisissez votre email";
        }
        return EMAIL.matcher(email.trim()).matches() ? null : "Cet email n'est pas valide. Exemple : nom@exemple.fr";
    }

    /** Au moins 8 caractères, dont au moins une lettre et un chiffre. */
    public static String motDePasse(String mdp) {
        if (mdp == null || mdp.length() < LONGUEUR_MIN_MOT_DE_PASSE) {
            return "Le mot de passe doit faire au moins " + LONGUEUR_MIN_MOT_DE_PASSE + " caractères";
        }
        boolean lettre = false;
        boolean chiffre = false;
        for (char c : mdp.toCharArray()) {
            lettre |= Character.isLetter(c);
            chiffre |= Character.isDigit(c);
        }
        return lettre && chiffre ? null : "Le mot de passe doit contenir au moins une lettre et un chiffre";
    }

    /** Les deux mots de passe saisis doivent être identiques. */
    public static String confirmation(String mdp, String confirmation) {
        return mdp != null && mdp.equals(confirmation) ? null : "Les deux mots de passe ne sont pas identiques";
    }

    /** Le champ ne doit pas être vide ; « nomDuChamp » sert à écrire le message d'erreur. */
    public static String obligatoire(String valeur, String nomDuChamp) {
        return valeur == null || valeur.trim().isEmpty() ? nomDuChamp + " est obligatoire" : null;
    }

    /** Code postal français : vide accepté (facultatif), sinon 5 chiffres. */
    public static String codePostal(String cp) {
        if (cp == null || cp.trim().isEmpty()) {
            return null;
        }
        return CODE_POSTAL.matcher(cp.trim()).matches() ? null : "Le code postal doit faire 5 chiffres";
    }

    /** Téléphone : obligatoire si « obligatoire », sinon vide accepté. Espaces, points et tirets ignorés. */
    public static String telephone(String saisie, boolean obligatoire) {
        String chiffres = saisie == null ? "" : saisie.replaceAll("[\\s.\\-]", "");
        if (chiffres.isEmpty()) {
            return obligatoire ? "Le téléphone est obligatoire" : null;
        }
        return TELEPHONE.matcher(chiffres).matches() ? null
                : "Le téléphone doit faire 10 chiffres. Exemple : 06 12 34 56 78";
    }

    /**
     * Date de naissance « jj/mm/aaaa » (ou « jjmmaaaa ») : renvoie la date, ou null si vide, invalide
     * ou dans le futur.
     */
    public static java.sql.Date dateNaissance(String saisie) {
        java.util.regex.Matcher m = DATE.matcher(saisie == null ? "" : saisie.trim());
        if (!m.matches()) {
            return null;
        }
        int jour = Integer.parseInt(m.group(1));
        int mois = Integer.parseInt(m.group(2));
        int annee = Integer.parseInt(m.group(3));
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setLenient(false);
        c.clear();
        c.set(annee, mois - 1, jour);
        try {
            long t = c.getTimeInMillis();
            int anneeCourante = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
            boolean passee = t <= System.currentTimeMillis();   // pas de naissance après aujourd'hui
            return annee >= 1900 && annee <= anneeCourante && passee ? new java.sql.Date(t) : null;
        } catch (IllegalArgumentException e) {
            return null;   // 31/02/2000, 15/13/1990…
        }
    }

    /** Message d'erreur pour une date de naissance saisie (vide accepté). */
    public static String verifierDateNaissance(String saisie) {
        if (saisie == null || saisie.trim().isEmpty()) {
            return null;
        }
        return dateNaissance(saisie) != null ? null : "La date de naissance doit être au format jj/mm/aaaa";
    }

    /** Lit un entier positif saisi par l'utilisateur ; renvoie null si la saisie n'est pas valide. */
    public static Integer entierPositif(String saisie) {
        try {
            int n = Integer.parseInt(saisie.trim());
            return n > 0 ? n : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Lit un prix (« 49,90 » ou « 49.90 ») ; null si vide, négatif ou invalide. */
    public static Double prix(String saisie) {
        try {
            double p = Double.parseDouble(saisie.trim().replace(',', '.'));
            return p >= 0 ? p : null;
        } catch (RuntimeException e) {
            return null;
        }
    }
}
