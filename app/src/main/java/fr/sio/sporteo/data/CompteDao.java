package fr.sio.sporteo.data;

import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;

import at.favre.lib.crypto.bcrypt.BCrypt;
import fr.sio.sporteo.model.Role;
import fr.sio.sporteo.model.Utilisateur;

/**
 * Comptes utilisateurs (EF-T-03, EF-C-01, EF-C-14, ENF-03, ENF-04).
 *
 * Les mots de passe ne sont JAMAIS stockés en clair : on garde une empreinte « bcrypt ».
 * Pour vérifier un mot de passe, on recalcule l'empreinte et on compare.
 */
public final class CompteDao {

    /** Coût du hachage bcrypt : 10 = environ 0,1 s par calcul, assez lent pour décourager les pirates. */
    private static final int COUT_BCRYPT = 10;

    /** Numéro d'erreur MySQL « colonne inconnue ». */
    private static final int COLONNE_INCONNUE = 1054;

    private static final String SELECT_UTILISATEUR =
            "SELECT u.ID_UTILISATEUR, r.LIBELLE_ROLE, u.EMAIL_UTILISATEUR, u.NOM_UTILISATEUR,"
            + " u.PRENOM_UTILISATEUR, u.ADRESSE_UTILISATEUR, u.CODEPOSTAL_UTILISATEUR, e.ID_MAGASIN,"
            + " u.MDP_UTILISATEUR"
            + " FROM UTILISATEUR u"
            + " JOIN ROLE r ON r.ID_ROLE = u.ID_ROLE"
            + " LEFT JOIN EMPLOYE e ON e.ID_UTILISATEUR = u.ID_UTILISATEUR ";

    private CompteDao() {
    }

    private static Utilisateur lire(ResultSet rs) throws SQLException {
        int idMagasin = rs.getInt(8);
        return new Utilisateur(rs.getInt(1), Role.depuis(rs.getString(2)), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getString(6), rs.getString(7), rs.wasNull() ? null : idMagasin);
    }

    /** Les emails sont comparés sans tenir compte des majuscules ni des espaces autour. */
    public static String normaliserEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String hacher(String motDePasse) {
        return BCrypt.withDefaults().hashToString(COUT_BCRYPT, motDePasse.toCharArray());
    }

    public static boolean verifier(String motDePasse, String empreinte) {
        return empreinte != null && BCrypt.verifyer().verify(motDePasse.toCharArray(), empreinte).verified;
    }

    // ------------------------------------------------------------------ connexion

    /**
     * Renvoie l'utilisateur si l'email ET le mot de passe sont bons, sinon null.
     * On ne dit jamais lequel des deux est faux (sinon on aiderait un pirate à deviner les emails).
     */
    public static Utilisateur connecter(String email, String motDePasse) throws SQLException {
        String[] empreinte = new String[1];
        Utilisateur u = Sql.premier(SELECT_UTILISATEUR + "WHERE u.EMAIL_UTILISATEUR = ?", rs -> {
            empreinte[0] = rs.getString(9);
            return lire(rs);
        }, normaliserEmail(email));
        return u != null && verifier(motDePasse, empreinte[0]) ? u : null;
    }

    /**
     * Espace vendeur (EF-V-01) : email, mot de passe ET code vendeur doivent être bons, sinon null.
     * Le code est propre à chaque employé (EMPLOYE.CODE_VENDEUR) : un client n'en a pas.
     */
    public static Utilisateur connecterVendeur(String email, String motDePasse, String code) throws SQLException {
        Utilisateur u = connecter(email, motDePasse);
        if (u == null || !u.role.estEmploye()) {
            return null;
        }
        try {
            String attendu = Sql.premier("SELECT CODE_VENDEUR FROM EMPLOYE WHERE ID_UTILISATEUR = ?",
                    rs -> rs.getString(1), u.id);
            return attendu != null && attendu.equals(normaliserCode(code)) ? u : null;
        } catch (SQLException e) {
            if (e.getErrorCode() == COLONNE_INCONNUE) {
                throw new SQLException("Base à mettre à jour : exécute app/Script bdd/code_vendeur.sql");
            }
            throw e;
        }
    }

    /** « vd 4827 » ou « VD-4827 » -> « VD4827 ». */
    public static String normaliserCode(String code) {
        return code == null ? "" : code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    /** Relit le compte (après une modification du profil). */
    public static Utilisateur recharger(int idUtilisateur) throws SQLException {
        return Sql.premier(SELECT_UTILISATEUR + "WHERE u.ID_UTILISATEUR = ?", CompteDao::lire, idUtilisateur);
    }

    public static boolean emailExiste(String email) throws SQLException {
        return Sql.premier("SELECT 1 FROM UTILISATEUR WHERE EMAIL_UTILISATEUR = ?", rs -> true,
                normaliserEmail(email)) != null;
    }

    // ------------------------------------------------------------------ inscription

    /**
     * Crée un compte client (UTILISATEUR + CLIENT) et renvoie l'utilisateur connecté.
     * Le consentement RGPD est obligatoire : sans lui, on refuse (ENF-04).
     */
    public static Utilisateur inscrire(String nom, String prenom, String email, String motDePasse,
                                       String adresse, String codePostal, boolean consentementRgpd)
            throws SQLException {
        if (!consentementRgpd) {
            throw new SQLException("Le consentement au traitement des données est obligatoire");
        }
        String emailPropre = normaliserEmail(email);
        if (emailExiste(emailPropre)) {
            throw new SQLException("Un compte existe déjà avec cet email");
        }
        int id = BaseDeDonnees.enTransaction(c -> inscrire(c, nom.trim(), prenom.trim(), emailPropre,
                hacher(motDePasse), vide(adresse), vide(codePostal)));
        return recharger(id);
    }

    /** Partie « base de données » de l'inscription (séparée pour les tests). */
    static int inscrire(Connection c, String nom, String prenom, String email, String empreinte,
                        String adresse, String codePostal) throws SQLException {
        int id = Sql.inserer(c, "INSERT INTO UTILISATEUR (ID_ROLE, EMAIL_UTILISATEUR, MDP_UTILISATEUR,"
                        + " NOM_UTILISATEUR, PRENOM_UTILISATEUR, ADRESSE_UTILISATEUR, CODEPOSTAL_UTILISATEUR,"
                        + " CONSENTEMENT_RGPD, DATE_CONSENTEMENT)"
                        + " SELECT ID_ROLE, ?, ?, ?, ?, ?, ?, 1, NOW() FROM ROLE WHERE LIBELLE_ROLE = 'CLIENT'",
                email, empreinte, nom, prenom, adresse, codePostal);
        Sql.executer(c, "INSERT INTO CLIENT (ID_UTILISATEUR) VALUES (?)", id);
        return id;
    }

    // ------------------------------------------------------------------ mot de passe oublié

    /**
     * Étape 1 : crée un code à 6 chiffres valable 24 h et le renvoie.
     * Dans la vraie vie il partirait par email ; ici l'envoi est simulé (hors périmètre).
     * Renvoie null si l'email ne correspond à aucun compte.
     */
    public static String demanderCodeReinitialisation(String email) throws SQLException {
        String code = String.format(Locale.ROOT, "%06d", new SecureRandom().nextInt(1_000_000));
        int lignes = Sql.executer("UPDATE UTILISATEUR SET TOKEN_RESET_MDP = ?,"
                + " EXPIRATION_TOKEN = NOW() + INTERVAL 1 DAY WHERE EMAIL_UTILISATEUR = ?", code, normaliserEmail(email));
        return lignes == 1 ? code : null;
    }

    /**
     * Étape 2 : si le code est bon ET pas expiré, on change le mot de passe et on efface le code
     * (il ne peut donc servir qu'une seule fois). Renvoie false si le code est faux ou expiré.
     */
    public static boolean reinitialiserMotDePasse(String email, String code, String nouveauMotDePasse)
            throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return reinitialiserMotDePasse(c, normaliserEmail(email), code.trim(), hacher(nouveauMotDePasse));
        }
    }

    static boolean reinitialiserMotDePasse(Connection c, String email, String code, String empreinte)
            throws SQLException {
        return Sql.executer(c, "UPDATE UTILISATEUR SET MDP_UTILISATEUR = ?, TOKEN_RESET_MDP = NULL,"
                        + " EXPIRATION_TOKEN = NULL WHERE EMAIL_UTILISATEUR = ? AND TOKEN_RESET_MDP = ?"
                        + " AND EXPIRATION_TOKEN > NOW()",
                empreinte, email, code) == 1;
    }

    // ------------------------------------------------------------------ profil (EF-C-14)

    public static void modifierProfil(int idUtilisateur, String nom, String prenom, String adresse,
                                      String codePostal) throws SQLException {
        Sql.executer("UPDATE UTILISATEUR SET NOM_UTILISATEUR = ?, PRENOM_UTILISATEUR = ?,"
                        + " ADRESSE_UTILISATEUR = ?, CODEPOSTAL_UTILISATEUR = ? WHERE ID_UTILISATEUR = ?",
                nom.trim(), prenom.trim(), vide(adresse), vide(codePostal), idUtilisateur);
    }

    /** Change le mot de passe si l'ancien est le bon. */
    public static boolean changerMotDePasse(int idUtilisateur, String ancien, String nouveau) throws SQLException {
        if (!verifier(ancien, empreinte(idUtilisateur))) {
            return false;
        }
        Sql.executer("UPDATE UTILISATEUR SET MDP_UTILISATEUR = ? WHERE ID_UTILISATEUR = ?",
                hacher(nouveau), idUtilisateur);
        return true;
    }

    /**
     * Droit à l'effacement (RGPD, ENF-04) : supprime le compte client après vérification du
     * mot de passe. Panier, favoris et avis partent avec lui (ON DELETE CASCADE) ; les commandes
     * restent pour la comptabilité mais deviennent anonymes (ON DELETE SET NULL).
     */
    public static boolean supprimerCompteClient(int idUtilisateur, String motDePasse) throws SQLException {
        if (!verifier(motDePasse, empreinte(idUtilisateur))) {
            return false;
        }
        return Sql.executer("DELETE FROM UTILISATEUR WHERE ID_UTILISATEUR = ?"
                + " AND ID_ROLE = (SELECT ID_ROLE FROM ROLE WHERE LIBELLE_ROLE = 'CLIENT')", idUtilisateur) == 1;
    }

    private static String empreinte(int idUtilisateur) throws SQLException {
        return Sql.premier("SELECT MDP_UTILISATEUR FROM UTILISATEUR WHERE ID_UTILISATEUR = ?",
                rs -> rs.getString(1), idUtilisateur);
    }

    /** Champ facultatif : une saisie vide est enregistrée comme « pas de valeur » (NULL). */
    private static String vide(String valeur) {
        return valeur == null || valeur.trim().isEmpty() ? null : valeur.trim();
    }
}
