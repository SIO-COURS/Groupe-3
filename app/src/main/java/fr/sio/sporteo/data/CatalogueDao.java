package fr.sio.sporteo.data;

import fr.sio.sporteo.model.DispoMagasin;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.model.Variante;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Toutes les requêtes SQL du catalogue. Chaque méthode ouvre sa connexion, lit, referme.
 * À appeler hors du thread principal (voir Requete.lancer).
 * Aucune donnée de stock n'est mise en cache : chaque appel relit la base.
 */
public final class CatalogueDao {

    private CatalogueDao() {
    }

    // ---------------------------------------------------------------- navigation

    public static List<Rubrique> listerUnivers() throws SQLException {
        return lireRubriques("SELECT ID_UNIVERS, NOM_UNIVERS FROM UNIVERS ORDER BY NOM_UNIVERS");
    }

    public static List<Rubrique> listerCategories(int idUnivers) throws SQLException {
        return lireRubriques("SELECT ID_CATEGORIE, NOM_CATEGORIE FROM CATEGORIE "
                + "WHERE ID_UNIVERS = ? ORDER BY NOM_CATEGORIE", idUnivers);
    }

    public static List<Rubrique> listerMarques() throws SQLException {
        return lireRubriques("SELECT ID_MARQUE, NOM_MARQUE FROM MARQUE ORDER BY NOM_MARQUE");
    }

    // ---------------------------------------------------------------- produits

    /** Liste des produits ACTIFS correspondant au filtre (catégorie, recherche, marque, prix, dispo). */
    public static List<Produit> listerProduits(FiltreProduit filtre) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.ID_PRODUIT, p.NOM_PRODUIT, m.NOM_MARQUE, p.PRIX_PRODUIT "
                + "FROM PRODUIT p JOIN MARQUE m ON m.ID_MARQUE = p.ID_MARQUE "
                + "WHERE p.ACTIF_PRODUIT = 1");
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
            sql.append(" AND p.PRIX_PRODUIT <= ?");
            params.add(filtre.prixMax);
        }
        if (filtre.disponibleSeulement) {
            sql.append(" AND EXISTS (SELECT 1 FROM VARIANT v JOIN STOCK s ON s.ID_VARIANT = v.ID_VARIANT"
                    + " WHERE v.ID_PRODUIT = p.ID_PRODUIT AND s.QUANTITE_STOCK > 0)");
        }
        sql.append(" ORDER BY p.NOM_PRODUIT");

        List<Produit> produits = new ArrayList<>();
        try (Connection c = BaseDeDonnees.getConnexion();
             PreparedStatement ps = preparer(c, sql.toString(), params);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                produits.add(new Produit(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getDouble(4), null));
            }
        }
        return produits;
    }

    /** Un produit complet (avec description), ou null s'il n'existe pas ou n'est plus actif. */
    public static Produit getProduit(int idProduit) throws SQLException {
        String sql = "SELECT p.ID_PRODUIT, p.NOM_PRODUIT, m.NOM_MARQUE, p.PRIX_PRODUIT, p.DESCRIPTION_PRODUIT "
                + "FROM PRODUIT p JOIN MARQUE m ON m.ID_MARQUE = p.ID_MARQUE "
                + "WHERE p.ID_PRODUIT = ? AND p.ACTIF_PRODUIT = 1";
        try (Connection c = BaseDeDonnees.getConnexion();
             PreparedStatement ps = preparer(c, sql, Arrays.<Object>asList(idProduit));
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new Produit(rs.getInt(1), rs.getString(2), rs.getString(3),
                        rs.getDouble(4), rs.getString(5));
            }
            return null;
        }
    }

    // ---------------------------------------------------------------- variantes et stock

    /** Seules les combinaisons taille/couleur qui existent dans VARIANT. */
    public static List<Variante> listerVariantes(int idProduit) throws SQLException {
        String sql = "SELECT ID_VARIANT, TAILLE_VARIANT, COULEUR_VARIANT FROM VARIANT "
                + "WHERE ID_PRODUIT = ? ORDER BY ID_VARIANT";
        List<Variante> variantes = new ArrayList<>();
        try (Connection c = BaseDeDonnees.getConnexion();
             PreparedStatement ps = preparer(c, sql, Arrays.<Object>asList(idProduit));
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                variantes.add(new Variante(rs.getInt(1), rs.getString(2), rs.getString(3)));
            }
        }
        return variantes;
    }

    /**
     * Stock de la variante dans CHAQUE magasin. LEFT JOIN : sans ligne dans STOCK, la quantité vaut 0.
     */
    public static List<DispoMagasin> listerDispo(int idVariante) throws SQLException {
        String sql = "SELECT m.NOM_MAGASIN, COALESCE(s.QUANTITE_STOCK, 0) "
                + "FROM MAGASIN m LEFT JOIN STOCK s "
                + "ON s.ID_MAGASIN = m.ID_MAGASIN AND s.ID_VARIANT = ? "
                + "ORDER BY m.NOM_MAGASIN";
        List<DispoMagasin> dispos = new ArrayList<>();
        try (Connection c = BaseDeDonnees.getConnexion();
             PreparedStatement ps = preparer(c, sql, Arrays.<Object>asList(idVariante));
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                dispos.add(new DispoMagasin(rs.getString(1), rs.getInt(2)));
            }
        }
        return dispos;
    }

    // ---------------------------------------------------------------- outils internes

    private static List<Rubrique> lireRubriques(String sql, Object... params) throws SQLException {
        List<Rubrique> rubriques = new ArrayList<>();
        try (Connection c = BaseDeDonnees.getConnexion();
             PreparedStatement ps = preparer(c, sql, Arrays.asList(params));
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rubriques.add(new Rubrique(rs.getInt(1), rs.getString(2)));
            }
        }
        return rubriques;
    }

    /** Prépare la requête et remplace les « ? » dans l'ordre : jamais de texte concaténé dans le SQL. */
    private static PreparedStatement preparer(Connection c, String sql, List<Object> params) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
        return ps;
    }
}
