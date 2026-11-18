package fr.sio.sporteo.data;

import fr.sio.sporteo.model.LignePanier;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Le panier d'un client connecté (EF-C-08), enregistré en base (table LIGNE_PANIER) :
 * il le retrouve même s'il change de téléphone.
 * Le panier ne réserve PAS le stock : la disponibilité est revérifiée au moment de payer.
 */
public final class PanierDao {

    static final String SELECT_LIGNES =
            "SELECT lp.ID_VARIANT, p.ID_PRODUIT, p.NOM_PRODUIT, v.TAILLE, v.COULEUR, p.PRIX_VENTE_PRODUIT, lp.QUANTITE"
            + " FROM LIGNE_PANIER lp"
            + " JOIN VARIANT v ON v.ID_VARIANT = lp.ID_VARIANT"
            + " JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT"
            + " WHERE lp.ID_UTILISATEUR = ? ORDER BY p.NOM_PRODUIT, v.TAILLE";

    private PanierDao() {
    }

    static LignePanier ligne(java.sql.ResultSet rs) throws SQLException {
        return new LignePanier(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5),
                rs.getDouble(6), rs.getInt(7));
    }

    public static List<LignePanier> lister(int idClient) throws SQLException {
        return Sql.lister(SELECT_LIGNES, PanierDao::ligne, idClient);
    }

    static List<LignePanier> lister(Connection c, int idClient) throws SQLException {
        return Sql.lister(c, SELECT_LIGNES, PanierDao::ligne, idClient);
    }

    /** Ajoute la variante ; si elle est déjà dans le panier, on additionne les quantités. */
    public static void ajouter(int idClient, int idVariante, int quantite) throws SQLException {
        if (quantite <= 0) {
            throw new SQLException("La quantité doit être positive");
        }
        Sql.executer("INSERT INTO LIGNE_PANIER (ID_UTILISATEUR, ID_VARIANT, QUANTITE) VALUES (?, ?, ?)"
                + " ON DUPLICATE KEY UPDATE QUANTITE = QUANTITE + VALUES(QUANTITE)", idClient, idVariante, quantite);
    }

    /** Nouvelle quantité ; 0 ou moins = on retire la ligne. */
    public static void modifierQuantite(int idClient, int idVariante, int quantite) throws SQLException {
        if (quantite <= 0) {
            retirer(idClient, idVariante);
        } else {
            Sql.executer("UPDATE LIGNE_PANIER SET QUANTITE = ? WHERE ID_UTILISATEUR = ? AND ID_VARIANT = ?",
                    quantite, idClient, idVariante);
        }
    }

    public static void retirer(int idClient, int idVariante) throws SQLException {
        Sql.executer("DELETE FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ? AND ID_VARIANT = ?", idClient, idVariante);
    }

    /**
     * Stock du magasin choisi pour chaque article du panier (variante -> quantité disponible).
     * Sert à prévenir le client AVANT de payer ; la vraie vérification se refait au paiement.
     */
    public static Map<Integer, Integer> stockDansMagasin(int idClient, int idMagasin) throws SQLException {
        Map<Integer, Integer> stock = new HashMap<>();
        for (int[] ligne : Sql.lister("SELECT lp.ID_VARIANT, COALESCE(s.QUANTITE, 0) FROM LIGNE_PANIER lp"
                        + " LEFT JOIN STOCK s ON s.ID_VARIANT = lp.ID_VARIANT AND s.ID_MAGASIN = ?"
                        + " WHERE lp.ID_UTILISATEUR = ?",
                rs -> new int[]{rs.getInt(1), rs.getInt(2)}, idMagasin, idClient)) {
            stock.put(ligne[0], ligne[1]);
        }
        return stock;
    }

    /** Nombre total d'articles (pour la pastille sur l'onglet Panier). */
    public static int compterArticles(int idClient) throws SQLException {
        Integer n = Sql.premier("SELECT COALESCE(SUM(QUANTITE), 0) FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ?",
                rs -> rs.getInt(1), idClient);
        return n == null ? 0 : n;
    }
}
