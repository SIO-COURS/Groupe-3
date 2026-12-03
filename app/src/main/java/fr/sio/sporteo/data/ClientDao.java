package fr.sio.sporteo.data;

import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.model.Produit;

import java.sql.SQLException;
import java.util.List;

/**
 * Ce qui touche à un client : sa liste d'envies (EF-C-12), ses avis (EF-C-13)
 * et sa fiche vue par le vendeur (EF-V-08).
 *
 * Un vendeur ne voit que les clients rattachés à SON magasin (magasin préféré du client),
 * et seulement leurs achats dans ce magasin. idMagasin null = direction : tous les clients.
 */
public final class ClientDao {

    private ClientDao() {
    }

    // ------------------------------------------------------------------ favoris

    /** Vrai si le produit est dans les envies du client (cœur plein sur la fiche produit). */
    public static boolean estFavori(int idClient, int idProduit) throws SQLException {
        return Sql.premier("SELECT 1 FROM FAVORI WHERE ID_UTILISATEUR = ? AND ID_PRODUIT = ?",
                rs -> true, idClient, idProduit) != null;
    }

    /** INSERT IGNORE : ajouter deux fois le même favori ne fait pas d'erreur. */
    public static void ajouterFavori(int idClient, int idProduit) throws SQLException {
        Sql.executer("INSERT IGNORE INTO FAVORI (ID_UTILISATEUR, ID_PRODUIT) VALUES (?, ?)", idClient, idProduit);
    }

    /** Retire le produit des envies du client. */
    public static void retirerFavori(int idClient, int idProduit) throws SQLException {
        Sql.executer("DELETE FROM FAVORI WHERE ID_UTILISATEUR = ? AND ID_PRODUIT = ?", idClient, idProduit);
    }

    /** Les envies du client, encore en vente, les plus récentes d'abord. */
    public static List<Produit> listerFavoris(int idClient) throws SQLException {
        return Sql.lister(CatalogueDao.SELECT_PRODUIT + "JOIN FAVORI f ON f.ID_PRODUIT = p.ID_PRODUIT"
                        + " WHERE f.ID_UTILISATEUR = ? AND p.ACTIF_PRODUIT = 1 ORDER BY f.DATE_AJOUT DESC",
                CatalogueDao::produit, idClient);
    }

    // ------------------------------------------------------------------ avis

    /** On ne peut noter que ce qu'on a acheté (commande non annulée contenant ce produit). */
    public static boolean aAchete(int idClient, int idProduit) throws SQLException {
        return Sql.premier("SELECT 1 FROM COMMANDE c"
                        + " JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE"
                        + " JOIN VARIANT v ON v.ID_VARIANT = l.ID_VARIANT"
                        + " WHERE c.ID_CLIENT = ? AND v.ID_PRODUIT = ? AND c.STATUT <> 'ANNULEE' LIMIT 1",
                rs -> true, idClient, idProduit) != null;
    }

    /**
     * Un seul avis par client et par produit : s'il existe déjà, il est remplacé.
     * Le pseudo (« Emma L. ») est enregistré avec l'avis : il reste lisible si le compte est supprimé.
     */
    public static void enregistrerAvis(int idClient, int idProduit, int note, String commentaire)
            throws SQLException {
        if (note < 1 || note > 5) {
            throw new SQLException("La note doit être comprise entre 1 et 5");
        }
        Sql.executer("INSERT INTO AVIS (ID_PRODUIT, ID_UTILISATEUR, PSEUDO_AVIS, NOTE_AVIS, COMMENTAIRE_AVIS)"
                        + " SELECT ?, u.ID_UTILISATEUR, CONCAT(u.PRENOM_UTILISATEUR, ' ', LEFT(u.NOM_UTILISATEUR, 1), '.'),"
                        + " ?, ? FROM UTILISATEUR u WHERE u.ID_UTILISATEUR = ?"
                        + " ON DUPLICATE KEY UPDATE NOTE_AVIS = VALUES(NOTE_AVIS),"
                        + " COMMENTAIRE_AVIS = VALUES(COMMENTAIRE_AVIS), DATE_AVIS = NOW()",
                idProduit, note, commentaire == null || commentaire.trim().isEmpty() ? null : commentaire.trim(),
                idClient);
    }

    // ------------------------------------------------------------------ fiche client (vendeur)

    /** Le nombre de commandes et la dernière commande ne comptent que le magasin du vendeur (? = magasin ou NULL). */
    private static final String SELECT_RESUME =
            "SELECT u.ID_UTILISATEUR, u.NOM_UTILISATEUR, u.PRENOM_UTILISATEUR, u.EMAIL_UTILISATEUR,"
            + " u.TELEPHONE_UTILISATEUR, u.ADRESSE_UTILISATEUR, u.CODEPOSTAL_UTILISATEUR, u.VILLE_UTILISATEUR,"
            + " cl.ID_MAGASIN_PREFERE, mg.NOM_MAGASIN, u.DATE_INSCRIPTION,"
            + " (SELECT COUNT(*) FROM COMMANDE c WHERE c.ID_CLIENT = cl.ID_UTILISATEUR AND c.STATUT <> 'ANNULEE'"
            + " AND (? IS NULL OR c.ID_MAGASIN = ?)),"
            + " (SELECT MAX(c.DATE_COMMANDE) FROM COMMANDE c WHERE c.ID_CLIENT = cl.ID_UTILISATEUR"
            + " AND (? IS NULL OR c.ID_MAGASIN = ?))"
            + " FROM CLIENT cl JOIN UTILISATEUR u ON u.ID_UTILISATEUR = cl.ID_UTILISATEUR"
            + " LEFT JOIN MAGASIN mg ON mg.ID_MAGASIN = cl.ID_MAGASIN_PREFERE ";

    /** Une ligne SQL -> le résumé d'un client pour le vendeur (son magasin préféré peut être NULL). */
    private static ClientResume resume(java.sql.ResultSet rs) throws SQLException {
        int idMagasin = rs.getInt(9);
        Integer magasin = rs.wasNull() ? null : idMagasin;
        return new ClientResume(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                rs.getString(6), rs.getString(7), rs.getString(8), magasin, rs.getString(10), rs.getTimestamp(11),
                rs.getInt(12), rs.getTimestamp(13));
    }

    /**
     * Les clients du magasin, retrouvés par leur numéro (« 4 » ou « 000004 »), leur nom, leur email
     * ou leur téléphone. Texte vide = tous les clients du magasin. idMagasin null = tous les magasins.
     */
    public static List<ClientResume> rechercherClients(Integer idMagasin, String texte) throws SQLException {
        String saisie = texte == null ? "" : texte.trim();
        int numero = saisie.matches("\\d{1,9}") ? Integer.parseInt(saisie) : -1;
        String motif = "%" + saisie + "%";
        String chiffres = "%" + saisie.replaceAll("[^0-9]", "") + "%";
        return Sql.lister(SELECT_RESUME
                        + "WHERE (? IS NULL OR cl.ID_MAGASIN_PREFERE = ?)"
                        + " AND (? = '' OR u.ID_UTILISATEUR = ? OR CONCAT(u.PRENOM_UTILISATEUR, ' ', u.NOM_UTILISATEUR) LIKE ?"
                        + " OR CONCAT(u.NOM_UTILISATEUR, ' ', u.PRENOM_UTILISATEUR) LIKE ? OR u.EMAIL_UTILISATEUR LIKE ?"
                        + " OR (? <> '%%' AND REPLACE(u.TELEPHONE_UTILISATEUR, ' ', '') LIKE ?))"
                        + " ORDER BY u.ID_UTILISATEUR",
                ClientDao::resume, idMagasin, idMagasin, idMagasin, idMagasin, idMagasin, idMagasin,
                saisie, numero, motif, motif, motif, chiffres, chiffres);
    }

    /** La fiche d'un client, ou null s'il n'existe pas OU s'il n'est pas client de ce magasin. */
    public static ClientResume ficheClient(int idClient, Integer idMagasin) throws SQLException {
        return Sql.premier(SELECT_RESUME + "WHERE cl.ID_UTILISATEUR = ? AND (? IS NULL OR cl.ID_MAGASIN_PREFERE = ?)",
                ClientDao::resume, idMagasin, idMagasin, idMagasin, idMagasin, idClient, idMagasin, idMagasin);
    }
}
