package fr.sio.sporteo.metier;

import java.util.regex.Pattern;

/**
 * Vérifications des saisies avant d'interroger la base.
 * Chaque méthode renvoie null si tout va bien, sinon le message à afficher à l'utilisateur.
 */
public final class Validation {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
    private static final Pattern CODE_POSTAL = Pattern.compile("^\\d{5}$");

    /** Longueur minimale d'un mot de passe pour un nouveau compte (ENF-03). */
    public static final int LONGUEUR_MIN_MOT_DE_PASSE = 8;

    private Validation() {
    }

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

    public static String confirmation(String mdp, String confirmation) {
        return mdp != null && mdp.equals(confirmation) ? null : "Les deux mots de passe ne sont pas identiques";
    }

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
