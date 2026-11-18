package fr.sio.sporteo.data;

import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.model.Produit;

import java.sql.SQLException;
import java.util.List;

/**
 * Ce qui touche à un client : sa liste d'envies (EF-C-12), ses avis (EF-C-13)
 * et sa fiche vue par le vendeur (EF-V-08).
 */
public final class ClientDao {

    private ClientDao() {
    }

    // ------------------------------------------------------------------ favoris

    public static boolean estFavori(int idClient, int idProduit) throws SQLException {
        return Sql.premier("SELECT 1 FROM FAVORI WHERE ID_UTILISATEUR = ? AND ID_PRODUIT = ?",
                rs -> true, idClient, idProduit) != null;
    }

    /** INSERT IGNORE : ajouter deux fois le même favori ne fait pas d'erreur. */
    public static void ajouterFavori(int idClient, int idProduit) throws SQLException {
        Sql.executer("INSERT IGNORE INTO FAVORI (ID_UTILISATEUR, ID_PRODUIT) VALUES (?, ?)", idClient, idProduit);
    }

    public static void retirerFavori(int idClient, int idProduit) throws SQLException {
        Sql.executer("DELETE FROM FAVORI WHERE ID_UTILISATEUR = ? AND ID_PRODUIT = ?", idClient, idProduit);
    }

    /** Les envies du client, encore en vente, les plus récentes d'abord. */
    public static List<Produit> listerFavoris(int idClient) throws SQLException {
        return Sql.lister("SELECT p.ID_PRODUIT, p.NOM_PRODUIT, m.NOM_MARQUE, p.PRIX_VENTE_PRODUIT"
                        + " FROM FAVORI f JOIN PRODUIT p ON p.ID_PRODUIT = f.ID_PRODUIT"
                        + " LEFT JOIN MARQUE m ON m.ID_MARQUE = p.ID_MARQUE"
                        + " WHERE f.ID_UTILISATEUR = ? AND p.ACTIF_PRODUIT = 1 ORDER BY f.DATE_AJOUT DESC",
                rs -> new Produit(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getDouble(4), null),
                idClient);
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

    /** Un seul avis par client et par produit : s'il existe déjà, il est remplacé. */
    public static void enregistrerAvis(int idClient, int idProduit, int note, String commentaire)
            throws SQLException {
        if (note < 1 || note > 5) {
            throw new SQLException("La note doit être comprise entre 1 et 5");
        }
        Sql.executer("INSERT INTO AVIS (ID_PRODUIT, ID_UTILISATEUR, NOTE_AVIS, COMMENTAIRE_AVIS)"
                        + " VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE NOTE_AVIS = VALUES(NOTE_AVIS),"
                        + " COMMENTAIRE_AVIS = VALUES(COMMENTAIRE_AVIS), DATE_AVIS = NOW()",
                idProduit, idClient, note, commentaire == null || commentaire.trim().isEmpty() ? null : commentaire.trim());
    }

    // ------------------------------------------------------------------ fiche client (vendeur)

    private static final String SELECT_RESUME =
            "SELECT u.ID_UTILISATEUR, u.NOM_UTILISATEUR, u.PRENOM_UTILISATEUR, u.EMAIL_UTILISATEUR,"
            + " u.CODEPOSTAL_UTILISATEUR, u.DATE_INSCRIPTION,"
            + " COUNT(DISTINCT CASE WHEN c.STATUT <> 'ANNULEE' THEN c.ID_COMMANDE END),"
            + " COALESCE(SUM(CASE WHEN c.STATUT IN ('PAYEE','PREPAREE','TERMINEE') THEN l.QUANTITE * l.PRIX_UNITAIRE END), 0),"
            + " MAX(c.DATE_COMMANDE)"
            + " FROM CLIENT cl JOIN UTILISATEUR u ON u.ID_UTILISATEUR = cl.ID_UTILISATEUR"
            + " LEFT JOIN COMMANDE c ON c.ID_CLIENT = cl.ID_UTILISATEUR"
            + " LEFT JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE ";

    private static ClientResume resume(java.sql.ResultSet rs) throws SQLException {
        return new ClientResume(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                rs.getTimestamp(6), rs.getInt(7), rs.getDouble(8), rs.getTimestamp(9));
    }

    /** Recherche d'un client par nom, prénom ou email (texte vide = tous les clients). */
    public static List<ClientResume> rechercherClients(String texte) throws SQLException {
        String motif = "%" + (texte == null ? "" : texte.trim()) + "%";
        return Sql.lister(SELECT_RESUME
                        + "WHERE u.NOM_UTILISATEUR LIKE ? OR u.PRENOM_UTILISATEUR LIKE ? OR u.EMAIL_UTILISATEUR LIKE ?"
                        + " GROUP BY u.ID_UTILISATEUR ORDER BY u.NOM_UTILISATEUR, u.PRENOM_UTILISATEUR",
                ClientDao::resume, motif, motif, motif);
    }

    public static ClientResume ficheClient(int idClient) throws SQLException {
        return Sql.premier(SELECT_RESUME + "WHERE cl.ID_UTILISATEUR = ? GROUP BY u.ID_UTILISATEUR",
                ClientDao::resume, idClient);
    }
}
