package fr.sio.sporteo.data;

import fr.sio.sporteo.model.ProduitGestion;
import fr.sio.sporteo.model.Rubrique;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Gestion du catalogue par les profils habilités (EF-V-09) : responsable et direction.
 * Le catalogue est « vivant » : prix modifiables, produits retirés (ACTIF_PRODUIT = 0)
 * sans jamais les supprimer, car d'anciennes commandes y font référence.
 */
public final class GestionCatalogueDao {

    private static final String SELECT_PRODUIT =
            "SELECT p.ID_PRODUIT, p.NOM_PRODUIT, p.ID_CATEGORIE, CONCAT(un.NOM_UNIVERS, ' › ', ca.NOM_CATEGORIE),"
            + " p.ID_MARQUE, m.NOM_MARQUE, p.PRIX_VENTE_PRODUIT, p.PRIX_ACHAT_PRODUIT, p.DESC_PRODUIT, p.ACTIF_PRODUIT"
            + " FROM PRODUIT p JOIN CATEGORIE ca ON ca.ID_CATEGORIE = p.ID_CATEGORIE"
            + " JOIN UNIVERS un ON un.ID_UNIVERS = ca.ID_UNIVERS"
            + " LEFT JOIN MARQUE m ON m.ID_MARQUE = p.ID_MARQUE ";

    private GestionCatalogueDao() {
    }

    private static ProduitGestion produit(java.sql.ResultSet rs) throws SQLException {
        int idMarque = rs.getInt(5);
        Integer marque = rs.wasNull() ? null : idMarque;
        return new ProduitGestion(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getString(4), marque,
                rs.getString(6), rs.getDouble(7), rs.getDouble(8), rs.getString(9), rs.getInt(10) == 1);
    }

    /** Tous les produits, y compris ceux retirés de la vente, filtrés par nom. */
    public static List<ProduitGestion> listerProduits(String texte) throws SQLException {
        return Sql.lister(SELECT_PRODUIT + "WHERE p.NOM_PRODUIT LIKE ? ORDER BY p.ACTIF_PRODUIT DESC, p.NOM_PRODUIT",
                GestionCatalogueDao::produit, "%" + (texte == null ? "" : texte.trim()) + "%");
    }

    public static ProduitGestion getProduit(int idProduit) throws SQLException {
        return Sql.premier(SELECT_PRODUIT + "WHERE p.ID_PRODUIT = ?", GestionCatalogueDao::produit, idProduit);
    }

    /** Toutes les catégories sous la forme « Univers › Catégorie ». */
    public static List<Rubrique> listerCategories() throws SQLException {
        return Sql.lister("SELECT ca.ID_CATEGORIE, CONCAT(un.NOM_UNIVERS, ' › ', ca.NOM_CATEGORIE)"
                        + " FROM CATEGORIE ca JOIN UNIVERS un ON un.ID_UNIVERS = ca.ID_UNIVERS"
                        + " ORDER BY un.NOM_UNIVERS, ca.NOM_CATEGORIE",
                rs -> new Rubrique(rs.getInt(1), rs.getString(2)));
    }

    /**
     * Crée (idProduit null) ou modifie un produit. Renvoie son identifiant.
     * Le prix d'achat sert au calcul de la marge (EF-D-05) ; il n'est jamais montré au client.
     */
    public static int enregistrer(Integer idProduit, String nom, int idCategorie, Integer idMarque, double prixVente,
                                  double prixAchat, String description, boolean actif) throws SQLException {
        if (nom == null || nom.trim().isEmpty()) {
            throw new SQLException("Le nom du produit est obligatoire");
        }
        if (prixVente < 0 || prixAchat < 0) {
            throw new SQLException("Les prix ne peuvent pas être négatifs");
        }
        String desc = description == null || description.trim().isEmpty() ? null : description.trim();
        if (idProduit == null) {
            try (Connection c = BaseDeDonnees.getConnexion()) {
                return Sql.inserer(c, "INSERT INTO PRODUIT (ID_CATEGORIE, ID_MARQUE, NOM_PRODUIT, DESC_PRODUIT,"
                                + " PRIX_VENTE_PRODUIT, PRIX_ACHAT_PRODUIT, ACTIF_PRODUIT) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        idCategorie, idMarque, nom.trim(), desc, prixVente, prixAchat, actif ? 1 : 0);
            }
        }
        Sql.executer("UPDATE PRODUIT SET ID_CATEGORIE = ?, ID_MARQUE = ?, NOM_PRODUIT = ?, DESC_PRODUIT = ?,"
                        + " PRIX_VENTE_PRODUIT = ?, PRIX_ACHAT_PRODUIT = ?, ACTIF_PRODUIT = ? WHERE ID_PRODUIT = ?",
                idCategorie, idMarque, nom.trim(), desc, prixVente, prixAchat, actif ? 1 : 0, idProduit);
        return idProduit;
    }

    /**
     * Ajoute une variante (taille + couleur) et la référence à 0 dans chaque magasin :
     * elle apparaît alors dans le stock des vendeurs, prête pour un réassort.
     */
    public static int ajouterVariante(int idProduit, String taille, String couleur) throws SQLException {
        if (taille == null || taille.trim().isEmpty() || couleur == null || couleur.trim().isEmpty()) {
            throw new SQLException("La taille et la couleur sont obligatoires (« Unique » si une seule taille)");
        }
        return BaseDeDonnees.enTransaction(c -> {
            if (Sql.premier(c, "SELECT 1 FROM VARIANT WHERE ID_PRODUIT = ? AND TAILLE = ? AND COULEUR = ?",
                    rs -> true, idProduit, taille.trim(), couleur.trim()) != null) {
                throw new SQLException("Cette variante existe déjà");
            }
            int id = Sql.inserer(c, "INSERT INTO VARIANT (ID_PRODUIT, TAILLE, COULEUR) VALUES (?, ?, ?)",
                    idProduit, taille.trim(), couleur.trim());
            Sql.executer(c, "INSERT INTO STOCK (ID_MAGASIN, ID_VARIANT, QUANTITE) SELECT ID_MAGASIN, ?, 0 FROM MAGASIN", id);
            return id;
        });
    }
}
