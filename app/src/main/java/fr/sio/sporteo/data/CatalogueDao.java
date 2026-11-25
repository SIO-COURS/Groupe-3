package fr.sio.sporteo.data;

import fr.sio.sporteo.model.Avis;
import fr.sio.sporteo.model.DispoMagasin;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.model.Variante;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Toutes les requêtes du catalogue client (Mission 2). Chaque méthode ouvre sa connexion, lit, referme.
 * À appeler hors du thread principal (voir Requete.lancer).
 * Aucune donnée de stock n'est mise en cache : chaque appel relit la base (ENF-01, zéro survente).
 */
public final class CatalogueDao {

    /** Une carte produit : infos, rayon, stock total (toutes variantes, tous magasins) et note moyenne. */
    static final String SELECT_PRODUIT =
            "SELECT p.ID_PRODUIT, p.NOM_PRODUIT, m.NOM_MARQUE, p.PRIX_VENTE_PRODUIT, p.DESC_PRODUIT,"
            + " un.NOM_UNIVERS, ca.NOM_CATEGORIE,"
            + " (SELECT COALESCE(SUM(st.QUANTITE), 0) FROM VARIANT va JOIN STOCK st ON st.ID_VARIANT = va.ID_VARIANT"
            + " WHERE va.ID_PRODUIT = p.ID_PRODUIT) AS STOCK_TOTAL,"
            + " (SELECT COALESCE(AVG(av.NOTE_AVIS), 0) FROM AVIS av WHERE av.ID_PRODUIT = p.ID_PRODUIT) AS NOTE_MOYENNE,"
            + " (SELECT COUNT(*) FROM AVIS av WHERE av.ID_PRODUIT = p.ID_PRODUIT) AS NB_AVIS"
            + " FROM PRODUIT p"
            + " JOIN CATEGORIE ca ON ca.ID_CATEGORIE = p.ID_CATEGORIE"
            + " JOIN UNIVERS un ON un.ID_UNIVERS = ca.ID_UNIVERS"
            + " LEFT JOIN MARQUE m ON m.ID_MARQUE = p.ID_MARQUE ";

    private CatalogueDao() {
    }

    static Produit produit(java.sql.ResultSet rs) throws SQLException {
        return new Produit(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getDouble(4), rs.getString(5),
                rs.getString(6), rs.getString(7), rs.getInt(8), rs.getDouble(9), rs.getInt(10));
    }

    // ---------------------------------------------------------------- navigation

    public static List<Rubrique> listerUnivers() throws SQLException {
        return Sql.lister("SELECT un.ID_UNIVERS, un.NOM_UNIVERS, COUNT(p.ID_PRODUIT) FROM UNIVERS un"
                + " LEFT JOIN CATEGORIE ca ON ca.ID_UNIVERS = un.ID_UNIVERS"
                + " LEFT JOIN PRODUIT p ON p.ID_CATEGORIE = ca.ID_CATEGORIE AND p.ACTIF_PRODUIT = 1"
                + " GROUP BY un.ID_UNIVERS, un.NOM_UNIVERS ORDER BY un.NOM_UNIVERS", CatalogueDao::rayon);
    }

    public static List<Rubrique> listerCategories(int idUnivers) throws SQLException {
        return Sql.lister("SELECT ca.ID_CATEGORIE, ca.NOM_CATEGORIE, COUNT(p.ID_PRODUIT) FROM CATEGORIE ca"
                + " LEFT JOIN PRODUIT p ON p.ID_CATEGORIE = ca.ID_CATEGORIE AND p.ACTIF_PRODUIT = 1"
                + " WHERE ca.ID_UNIVERS = ? GROUP BY ca.ID_CATEGORIE, ca.NOM_CATEGORIE ORDER BY ca.NOM_CATEGORIE",
                CatalogueDao::rayon, idUnivers);
    }

    public static List<Rubrique> listerMarques() throws SQLException {
        return Sql.lister("SELECT ID_MARQUE, NOM_MARQUE FROM MARQUE ORDER BY NOM_MARQUE", CatalogueDao::rubrique);
    }

    /** Les tailles existantes parmi les produits en vente (pour le filtre). */
    public static List<String> listerTailles() throws SQLException {
        return Sql.lister("SELECT DISTINCT v.TAILLE FROM VARIANT v JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT"
                + " WHERE p.ACTIF_PRODUIT = 1 ORDER BY v.TAILLE", rs -> rs.getString(1));
    }

    public static List<String> listerCouleurs() throws SQLException {
        return Sql.lister("SELECT DISTINCT v.COULEUR FROM VARIANT v JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT"
                + " WHERE p.ACTIF_PRODUIT = 1 ORDER BY v.COULEUR", rs -> rs.getString(1));
    }

    // ---------------------------------------------------------------- produits

    /** Produits ACTIFS correspondant au filtre (catégorie, recherche, marque, prix, taille, couleur, dispo). */
    public static List<Produit> listerProduits(FiltreProduit filtre) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_PRODUIT + "WHERE p.ACTIF_PRODUIT = 1");
        List<Object> params = new ArrayList<>();

        if (filtre.idCategorie != null) {
            sql.append(" AND p.ID_CATEGORIE = ?");
            params.add(filtre.idCategorie);
        }
        if (filtre.texte != null && !filtre.texte.isEmpty()) {
            sql.append(" AND p.NOM_PRODUIT LIKE ?");
            params.add("%" + filtre.texte + "%");
        }
        if (filtre.idMarque != null) {
            sql.append(" AND p.ID_MARQUE = ?");
            params.add(filtre.idMarque);
        }
        if (filtre.prixMax != null) {
            sql.append(" AND p.PRIX_VENTE_PRODUIT <= ?");
            params.add(filtre.prixMax);
        }
        // Taille, couleur et disponibilité portent sur la MÊME variante : « un 42 Noir en stock »,
        // et non « un 42 quelque part et du Noir ailleurs ».
        boolean filtreVariante = filtre.taille != null || filtre.couleur != null || filtre.disponibleSeulement;
        if (filtreVariante) {
            sql.append(" AND EXISTS (SELECT 1 FROM VARIANT v WHERE v.ID_PRODUIT = p.ID_PRODUIT");
            if (filtre.taille != null) {
                sql.append(" AND v.TAILLE = ?");
                params.add(filtre.taille);
            }
            if (filtre.couleur != null) {
                sql.append(" AND v.COULEUR = ?");
                params.add(filtre.couleur);
            }
            if (filtre.disponibleSeulement) {
                sql.append(" AND EXISTS (SELECT 1 FROM STOCK s WHERE s.ID_VARIANT = v.ID_VARIANT AND s.QUANTITE > 0)");
            }
            sql.append(")");
        }
        sql.append(" ORDER BY p.NOM_PRODUIT");

        return Sql.lister(sql.toString(), CatalogueDao::produit, params.toArray());
    }

    /** Les produits les mieux notés et encore en stock, pour l'accueil. */
    public static List<Produit> listerCoupsDeCoeur(int combien) throws SQLException {
        return Sql.lister(SELECT_PRODUIT + "WHERE p.ACTIF_PRODUIT = 1 AND EXISTS (SELECT 1 FROM VARIANT v"
                + " JOIN STOCK s ON s.ID_VARIANT = v.ID_VARIANT WHERE v.ID_PRODUIT = p.ID_PRODUIT AND s.QUANTITE > 0)"
                + " ORDER BY NOTE_MOYENNE DESC, NB_AVIS DESC, p.NOM_PRODUIT LIMIT ?", CatalogueDao::produit, combien);
    }

    /** Un produit complet (avec description), ou null s'il n'existe pas ou n'est plus actif. */
    public static Produit getProduit(int idProduit) throws SQLException {
        return Sql.premier(SELECT_PRODUIT + "WHERE p.ID_PRODUIT = ? AND p.ACTIF_PRODUIT = 1",
                CatalogueDao::produit, idProduit);
    }

    // ---------------------------------------------------------------- variantes et stock

    /** Seules les combinaisons taille/couleur qui existent dans VARIANT, avec leur stock tous magasins confondus. */
    public static List<Variante> listerVariantes(int idProduit) throws SQLException {
        return Sql.lister("SELECT v.ID_VARIANT, v.TAILLE, v.COULEUR, COALESCE(SUM(s.QUANTITE), 0) FROM VARIANT v"
                        + " LEFT JOIN STOCK s ON s.ID_VARIANT = v.ID_VARIANT WHERE v.ID_PRODUIT = ?"
                        + " GROUP BY v.ID_VARIANT, v.TAILLE, v.COULEUR ORDER BY v.ID_VARIANT",
                rs -> new Variante(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4)), idProduit);
    }

    /** Stock de la variante dans CHAQUE magasin. LEFT JOIN : sans ligne dans STOCK, la quantité vaut 0. */
    public static List<DispoMagasin> listerDispo(int idVariante) throws SQLException {
        return Sql.lister("SELECT m.NOM_MAGASIN, COALESCE(s.QUANTITE, 0) "
                        + "FROM MAGASIN m LEFT JOIN STOCK s "
                        + "ON s.ID_MAGASIN = m.ID_MAGASIN AND s.ID_VARIANT = ? "
                        + "ORDER BY m.NOM_MAGASIN",
                rs -> new DispoMagasin(rs.getString(1), rs.getInt(2)), idVariante);
    }

    // ---------------------------------------------------------------- avis (EF-C-13)

    /** Les avis d'un produit, du plus récent au plus ancien. Auteur affiché : « Emma L. ». */
    public static List<Avis> listerAvis(int idProduit) throws SQLException {
        return Sql.lister("SELECT a.NOTE_AVIS, a.COMMENTAIRE_AVIS, a.DATE_AVIS,"
                        + " CONCAT(u.PRENOM_UTILISATEUR, ' ', LEFT(u.NOM_UTILISATEUR, 1), '.'), a.ID_UTILISATEUR"
                        + " FROM AVIS a JOIN UTILISATEUR u ON u.ID_UTILISATEUR = a.ID_UTILISATEUR"
                        + " WHERE a.ID_PRODUIT = ? ORDER BY a.DATE_AVIS DESC",
                rs -> new Avis(rs.getInt(1), rs.getString(2), rs.getTimestamp(3), rs.getString(4), rs.getInt(5)),
                idProduit);
    }

    private static Rubrique rubrique(java.sql.ResultSet rs) throws SQLException {
        return new Rubrique(rs.getInt(1), rs.getString(2));
    }

    /** Univers ou catégorie, avec son nombre de produits en vente. */
    private static Rubrique rayon(java.sql.ResultSet rs) throws SQLException {
        return new Rubrique(rs.getInt(1), rs.getString(2), rs.getInt(3));
    }
}
