package fr.sio.sporteo.data;

import fr.sio.sporteo.metier.RegleStock;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.model.MouvementStock;
import fr.sio.sporteo.model.Rubrique;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Stock par magasin (Mission 3 : EF-V-02, EF-V-03, EF-V-04, EF-T-02).
 *
 * Une seule base pour tout le monde : quand un vendeur ajoute du stock, le client le voit
 * à la prochaine ouverture de la fiche produit, sans rien synchroniser.
 *
 * Pièges évités :
 *  - on met à jour « en relatif » (QUANTITE = QUANTITE + 5) et non avec une valeur lue avant :
 *    si deux vendeurs modifient en même temps, aucun changement n'est perdu ;
 *  - QUANTITE est UNSIGNED : MySQL refuse un stock négatif. On vérifie avant (QUANTITE >= n)
 *    pour afficher « Stock insuffisant » au lieu d'une erreur technique.
 */
public final class StockDao {

    /** Les 3 actions possibles du vendeur sur une ligne de stock. */
    public enum TypeAjustement {
        /** Livraison fournisseur : + n articles. */
        REASSORT,
        /** Comptage en rayon : on saisit la quantité comptée, le mouvement = compté - actuel. */
        INVENTAIRE,
        /** Correction (casse, vol, erreur) : + ou - n, avec un commentaire obligatoire. */
        AJUSTEMENT
    }

    /** Code d'erreur MySQL « valeur hors limites » (ex. stock UNSIGNED qui deviendrait négatif). */
    private static final int ERREUR_HORS_LIMITES = 1690;

    private StockDao() {
    }

    /** Les magasins (id, nom), pour les listes déroulantes. */
    public static List<Rubrique> listerMagasins() throws SQLException {
        return Sql.lister("SELECT ID_MAGASIN, NOM_MAGASIN FROM MAGASIN ORDER BY NOM_MAGASIN",
                rs -> new Rubrique(rs.getInt(1), rs.getString(2)));
    }

    private static final String SELECT_LIGNE =
            "SELECT s.ID_MAGASIN, s.ID_VARIANT, p.ID_PRODUIT, p.NOM_PRODUIT, v.TAILLE, v.COULEUR, s.QUANTITE, s.SEUIL_ALERTE,"
            + " un.NOM_UNIVERS, sc.NOM_SOUS_CATEGORIE, p.IMAGE_PRODUIT"
            + " FROM STOCK s JOIN VARIANT v ON v.ID_VARIANT = s.ID_VARIANT"
            + " JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT" + CatalogueDao.RAYONS;

    /** Une ligne SQL -> une ligne de stock (quantité, seuil d'alerte, rayon, photo). */
    private static LigneStock ligne(java.sql.ResultSet rs) throws SQLException {
        return new LigneStock(rs.getInt(1), rs.getInt(2), rs.getInt(3), rs.getString(4), rs.getString(5),
                rs.getString(6), rs.getInt(7), rs.getInt(8), rs.getString(9), rs.getString(10), rs.getString(11));
    }

    /** Toutes les lignes de stock d'UN magasin : un vendeur ne voit que le sien. */
    public static List<LigneStock> listerStockMagasin(int idMagasin) throws SQLException {
        return Sql.lister(SELECT_LIGNE + "WHERE s.ID_MAGASIN = ? AND p.ACTIF_PRODUIT = 1"
                + " ORDER BY p.NOM_PRODUIT, v.COULEUR, v.ID_VARIANT", StockDao::ligne, idMagasin);
    }

    /** Les variantes d'un produit et leur stock dans un magasin (pour la vente en magasin). */
    public static List<LigneStock> listerStockProduit(int idMagasin, int idProduit) throws SQLException {
        return Sql.lister(SELECT_LIGNE + "WHERE s.ID_MAGASIN = ? AND p.ID_PRODUIT = ? AND p.ACTIF_PRODUIT = 1"
                + " ORDER BY v.TAILLE, v.COULEUR", StockDao::ligne, idMagasin, idProduit);
    }

    public static LigneStock getLigne(int idMagasin, int idVariante) throws SQLException {
        return Sql.premier(SELECT_LIGNE + "WHERE s.ID_MAGASIN = ? AND s.ID_VARIANT = ?", StockDao::ligne,
                idMagasin, idVariante);
    }

    /** Lignes en tension (quantité <= seuil), d'un magasin ou de tous (idMagasin null). */
    public static List<LigneStock> listerEnTension(Integer idMagasin) throws SQLException {
        if (idMagasin == null) {
            return Sql.lister(SELECT_LIGNE + "WHERE s.QUANTITE <= s.SEUIL_ALERTE AND p.ACTIF_PRODUIT = 1"
                    + " ORDER BY s.QUANTITE, p.NOM_PRODUIT", StockDao::ligne);
        }
        return Sql.lister(SELECT_LIGNE + "WHERE s.ID_MAGASIN = ? AND s.QUANTITE <= s.SEUIL_ALERTE AND p.ACTIF_PRODUIT = 1"
                + " ORDER BY s.QUANTITE, p.NOM_PRODUIT", StockDao::ligne, idMagasin);
    }

    // ------------------------------------------------------------------ ajustements (EF-V-03)

    /**
     * Applique un réassort, un inventaire ou un ajustement, en une transaction :
     * UPDATE STOCK + INSERT MOUVEMENT_STOCK, puis commit. Renvoie la nouvelle quantité.
     *
     * @param valeur REASSORT : nombre reçu (> 0) ; INVENTAIRE : quantité comptée (>= 0) ;
     *               AJUSTEMENT : variation (+ ou -, différente de 0)
     */
    public static int ajuster(int idMagasin, int idVariante, int idEmploye, TypeAjustement type, int valeur,
                              String commentaire) throws SQLException {
        return BaseDeDonnees.enTransaction(c -> ajuster(c, idMagasin, idVariante, idEmploye, type, valeur, commentaire));
    }

    static int ajuster(Connection c, int idMagasin, int idVariante, int idEmploye, TypeAjustement type, int valeur,
                       String commentaire) throws SQLException {
        String note = commentaire == null || commentaire.trim().isEmpty() ? null : commentaire.trim();
        int mouvement;
        switch (type) {
            case REASSORT:
                if (valeur <= 0) {
                    throw new SQLException("Indiquez le nombre d'articles reçus");
                }
                mouvement = valeur;
                ajouterRelatif(c, idMagasin, idVariante, mouvement);
                break;
            case INVENTAIRE:
                if (valeur < 0) {
                    throw new SQLException("La quantité comptée ne peut pas être négative");
                }
                // Lecture verrouillée DANS la transaction : personne ne peut changer ce stock entre
                // notre lecture et notre écriture.
                Integer actuelle = Sql.premier(c, "SELECT QUANTITE FROM STOCK WHERE ID_MAGASIN = ? AND ID_VARIANT = ?"
                        + " FOR UPDATE", rs -> rs.getInt(1), idMagasin, idVariante);
                if (actuelle == null) {
                    throw new SQLException("Cette variante n'est pas référencée dans ce magasin");
                }
                mouvement = RegleStock.mouvementInventaire(valeur, actuelle);
                Sql.executer(c, "UPDATE STOCK SET QUANTITE = ? WHERE ID_MAGASIN = ? AND ID_VARIANT = ?",
                        valeur, idMagasin, idVariante);
                break;
            default: // AJUSTEMENT
                if (valeur == 0) {
                    throw new SQLException("Indiquez une variation différente de 0");
                }
                if (note == null) {
                    throw new SQLException("Le commentaire est obligatoire pour une correction : casse, vol, erreur…");
                }
                mouvement = valeur;
                if (valeur > 0) {
                    ajouterRelatif(c, idMagasin, idVariante, valeur);
                } else {
                    retirerOuRefuser(c, idMagasin, idVariante, -valeur, null);
                }
                break;
        }
        journaliser(c, idMagasin, idVariante, idEmploye, type.name(), mouvement, note);
        Integer nouvelle = Sql.premier(c, "SELECT QUANTITE FROM STOCK WHERE ID_MAGASIN = ? AND ID_VARIANT = ?",
                rs -> rs.getInt(1), idMagasin, idVariante);
        return nouvelle == null ? 0 : nouvelle;
    }

    /**
     * Ajoute (ou retire si négatif) une quantité : QUANTITE = QUANTITE + n, pour ne pas écraser ce qu'un autre
     * vendeur vient d'enregistrer.
     */
    private static void ajouterRelatif(Connection c, int idMagasin, int idVariante, int quantite) throws SQLException {
        int lignes = Sql.executer(c, "UPDATE STOCK SET QUANTITE = QUANTITE + ? WHERE ID_MAGASIN = ? AND ID_VARIANT = ?",
                quantite, idMagasin, idVariante);
        if (lignes != 1) {
            throw new SQLException("Cette variante n'est pas référencée dans ce magasin");
        }
    }

    /**
     * Retire n articles, ou lève StockInsuffisantException s'il n'y en a pas assez.
     * Utilisé par les ventes, les commandes en ligne et les ajustements négatifs.
     */
    static void retirerOuRefuser(Connection c, int idMagasin, int idVariante, int quantite, String libelle)
            throws SQLException {
        int lignes;
        try {
            lignes = Sql.executer(c, "UPDATE STOCK SET QUANTITE = QUANTITE - ?"
                    + " WHERE ID_MAGASIN = ? AND ID_VARIANT = ? AND QUANTITE >= ?", quantite, idMagasin, idVariante, quantite);
        } catch (SQLException e) {
            if (e.getErrorCode() == ERREUR_HORS_LIMITES) {
                lignes = 0;
            } else {
                throw e;
            }
        }
        if (lignes != 1) {
            throw new StockInsuffisantException(libelle == null ? "Stock insuffisant"
                    : "Stock insuffisant pour « " + libelle + " » dans ce magasin");
        }
    }

    /** Remet des articles en stock (annulation d'une commande). Crée la ligne si elle n'existait pas. */
    static void remettre(Connection c, int idMagasin, int idVariante, int quantite) throws SQLException {
        Sql.executer(c, "INSERT INTO STOCK (ID_MAGASIN, ID_VARIANT, QUANTITE) VALUES (?, ?, ?)"
                + " ON DUPLICATE KEY UPDATE QUANTITE = QUANTITE + VALUES(QUANTITE)", idMagasin, idVariante, quantite);
    }

    /** Ajoute une ligne à l'historique MOUVEMENT_STOCK (idEmploye null = automatique). */
    static void journaliser(Connection c, int idMagasin, int idVariante, Integer idEmploye, String type,
                            int quantite, String commentaire) throws SQLException {
        Sql.executer(c, "INSERT INTO MOUVEMENT_STOCK (ID_MAGASIN, ID_VARIANT, ID_EMPLOYE, TYPE_MOUVEMENT,"
                        + " QUANTITE_MOUVEMENT, COMMENTAIRE) VALUES (?, ?, ?, ?, ?, ?)",
                idMagasin, idVariante, idEmploye, type, quantite, commentaire);
    }

    // ------------------------------------------------------------------ historique et seuil

    /** Les mouvements d'une ligne de stock (ventes, réassorts, inventaires), du plus récent au plus ancien. */
    public static List<MouvementStock> historique(int idMagasin, int idVariante) throws SQLException {
        return Sql.lister("SELECT ms.DATE_MOUVEMENT, ms.TYPE_MOUVEMENT, ms.QUANTITE_MOUVEMENT, ms.COMMENTAIRE,"
                        + " CONCAT(u.PRENOM_UTILISATEUR, ' ', u.NOM_UTILISATEUR)"
                        + " FROM MOUVEMENT_STOCK ms LEFT JOIN UTILISATEUR u ON u.ID_UTILISATEUR = ms.ID_EMPLOYE"
                        + " WHERE ms.ID_MAGASIN = ? AND ms.ID_VARIANT = ? ORDER BY ms.DATE_MOUVEMENT DESC, ms.ID_MOUVEMENT DESC",
                rs -> new MouvementStock(rs.getTimestamp(1), rs.getString(2), rs.getInt(3), rs.getString(4),
                        rs.getString(5)), idMagasin, idVariante);
    }

    /** Seuil d'alerte : réservé au responsable et à la direction (vérifié à l'écran, EF-T-04). */
    public static void modifierSeuil(int idMagasin, int idVariante, int seuil) throws SQLException {
        if (seuil < 0) {
            throw new SQLException("Le seuil ne peut pas être négatif");
        }
        Sql.executer("UPDATE STOCK SET SEUIL_ALERTE = ? WHERE ID_MAGASIN = ? AND ID_VARIANT = ?",
                seuil, idMagasin, idVariante);
    }
}
