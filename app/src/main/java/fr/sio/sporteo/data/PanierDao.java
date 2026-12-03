package fr.sio.sporteo.data;

import fr.sio.sporteo.metier.RegleStock;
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
 * En revanche un article en rupture n'y entre jamais : la règle est contrôlée ici, en base,
 * et pas seulement par le bouton grisé de l'écran.
 */
public final class PanierDao {

    static final String SELECT_LIGNES =
            "SELECT lp.ID_VARIANT, p.ID_PRODUIT, p.NOM_PRODUIT, v.TAILLE, v.COULEUR, p.PRIX_VENTE_TTC, lp.QUANTITE,"
            + " un.NOM_UNIVERS, sc.NOM_SOUS_CATEGORIE,"
            + " (SELECT COALESCE(MAX(s.QUANTITE), 0) FROM STOCK s WHERE s.ID_VARIANT = lp.ID_VARIANT),"
            + " p.IMAGE_PRODUIT"
            + " FROM LIGNE_PANIER lp"
            + " JOIN VARIANT v ON v.ID_VARIANT = lp.ID_VARIANT"
            + " JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT"
            + CatalogueDao.RAYONS
            + " WHERE lp.ID_UTILISATEUR = ? ORDER BY p.NOM_PRODUIT, v.TAILLE";

    private PanierDao() {
    }

    /** Une ligne SQL -> un article du panier, avec sa photo et le stock disponible. */
    static LignePanier ligne(java.sql.ResultSet rs) throws SQLException {
        return new LignePanier(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4), rs.getString(5),
                rs.getDouble(6), rs.getInt(7), rs.getString(8), rs.getString(9), rs.getInt(10), rs.getString(11));
    }

    /** Le panier du client (ouvre sa propre connexion). */
    public static List<LignePanier> lister(int idClient) throws SQLException {
        return Sql.lister(SELECT_LIGNES, PanierDao::ligne, idClient);
    }

    /** Le panier du client, dans une transaction déjà ouverte (au moment du paiement). */
    static List<LignePanier> lister(Connection c, int idClient) throws SQLException {
        return Sql.lister(c, SELECT_LIGNES, PanierDao::ligne, idClient);
    }

    /** Le plus grand stock de cette variante dans un seul magasin (0 = rupture partout). */
    static int stockMaximum(Connection c, int idVariante) throws SQLException {
        Integer max = Sql.premier(c, "SELECT COALESCE(MAX(QUANTITE), 0) FROM STOCK WHERE ID_VARIANT = ?",
                rs -> rs.getInt(1), idVariante);
        return max == null ? 0 : max;
    }

    /**
     * Quantité déjà dans le panier pour cette variante ; FOR UPDATE bloque la ligne jusqu'à la fin de la
     * transaction.
     */
    private static int quantiteDansPanier(Connection c, int idClient, int idVariante) throws SQLException {
        Integer n = Sql.premier(c, "SELECT QUANTITE FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ? AND ID_VARIANT = ?"
                + " FOR UPDATE", rs -> rs.getInt(1), idClient, idVariante);
        return n == null ? 0 : n;
    }

    /**
     * Ajoute la variante ; si elle est déjà dans le panier, on additionne les quantités.
     * Refusé si l'article est en rupture partout, ou si aucun magasin n'en a assez.
     */
    public static void ajouter(int idClient, int idVariante, int quantite) throws SQLException {
        BaseDeDonnees.enTransaction(c -> {
            ajouter(c, idClient, idVariante, quantite);
            return null;
        });
    }

    static void ajouter(Connection c, int idClient, int idVariante, int quantite) throws SQLException {
        if (quantite <= 0) {
            throw new SQLException("La quantité doit être positive");
        }
        int voulu = quantiteDansPanier(c, idClient, idVariante) + quantite;
        String refus = RegleStock.refusPanier(stockMaximum(c, idVariante), voulu);
        if (refus != null) {
            throw new StockInsuffisantException(refus);
        }
        Sql.executer(c, "INSERT INTO LIGNE_PANIER (ID_UTILISATEUR, ID_VARIANT, QUANTITE) VALUES (?, ?, ?)"
                + " ON DUPLICATE KEY UPDATE QUANTITE = QUANTITE + VALUES(QUANTITE)", idClient, idVariante, quantite);
    }

    /** Nouvelle quantité ; 0 ou moins = on retire la ligne. Augmenter au-delà du stock est refusé. */
    public static void modifierQuantite(int idClient, int idVariante, int quantite) throws SQLException {
        BaseDeDonnees.enTransaction(c -> {
            modifierQuantite(c, idClient, idVariante, quantite);
            return null;
        });
    }

    static void modifierQuantite(Connection c, int idClient, int idVariante, int quantite) throws SQLException {
        if (quantite <= 0) {
            Sql.executer(c, "DELETE FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ? AND ID_VARIANT = ?", idClient, idVariante);
            return;
        }
        // Diminuer est toujours permis : le stock a pu baisser depuis que l'article est dans le panier.
        if (quantite > quantiteDansPanier(c, idClient, idVariante)) {
            String refus = RegleStock.refusPanier(stockMaximum(c, idVariante), quantite);
            if (refus != null) {
                throw new StockInsuffisantException(refus);
            }
        }
        Sql.executer(c, "UPDATE LIGNE_PANIER SET QUANTITE = ? WHERE ID_UTILISATEUR = ? AND ID_VARIANT = ?",
                quantite, idClient, idVariante);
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
