package fr.sio.sporteo.data;

import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.ProduitGestion;
import fr.sio.sporteo.model.Rubrique;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Gestion du catalogue (EF-V-09). Consultation pour tous les employés ; création et modification
 * réservées au responsable et à la direction.
 * Le catalogue est « vivant » : prix modifiables, produits retirés (ACTIF_PRODUIT = 0)
 * sans jamais les supprimer, car d'anciennes commandes y font référence.
 * Prix : on saisit le prix de vente HT et le taux de TVA ; MySQL calcule le TTC.
 */
public final class GestionCatalogueDao {

    private static final String SELECT_PRODUIT =
            "SELECT p.ID_PRODUIT, p.NOM_PRODUIT, p.ID_SOUS_CATEGORIE,"
            + " CONCAT(un.NOM_UNIVERS, ' › ', ca.NOM_CATEGORIE, ' › ', sc.NOM_SOUS_CATEGORIE),"
            + " un.NOM_UNIVERS, sc.NOM_SOUS_CATEGORIE, p.ID_MARQUE, m.NOM_MARQUE, p.PRIX_VENTE_HT, p.TAUX_TVA,"
            + " p.PRIX_VENTE_TTC, p.PRIX_ACHAT_HT, p.DESC_PRODUIT, p.ACTIF_PRODUIT, p.PUBLIC_PRODUIT, p.IMAGE_PRODUIT"
            + " FROM PRODUIT p" + CatalogueDao.RAYONS;

    private GestionCatalogueDao() {
    }

    /** Une ligne SQL -> un produit complet pour la gestion (prix HT, TVA, prix d'achat, en vente ou non). */
    private static ProduitGestion produit(java.sql.ResultSet rs) throws SQLException {
        int idMarque = rs.getInt(7);
        Integer marque = rs.wasNull() ? null : idMarque;
        return new ProduitGestion(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getString(4), rs.getString(5),
                rs.getString(6), marque, rs.getString(8), rs.getDouble(9), rs.getDouble(10), rs.getDouble(11),
                rs.getDouble(12), rs.getString(13), rs.getInt(14) == 1, rs.getString(15), rs.getString(16));
    }

    /**
     * Tous les produits, y compris ceux retirés de la vente, filtrés par rayon, marque, statut et texte
     * (nom, marque, rayon ou référence).
     *
     * @param actif true = en vente seulement, false = retirés seulement, null = tous
     */
    public static List<ProduitGestion> listerProduits(FiltreProduit f, Boolean actif) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_PRODUIT + "WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (f.idUnivers != null) {
            sql.append(" AND un.ID_UNIVERS = ?");
            params.add(f.idUnivers);
        }
        if (f.idCategorie != null) {
            sql.append(" AND ca.ID_CATEGORIE = ?");
            params.add(f.idCategorie);
        }
        if (f.idSousCategorie != null) {
            sql.append(" AND sc.ID_SOUS_CATEGORIE = ?");
            params.add(f.idSousCategorie);
        }
        if (f.idMarque != null) {
            sql.append(" AND p.ID_MARQUE = ?");
            params.add(f.idMarque);
        }
        if (actif != null) {
            sql.append(" AND p.ACTIF_PRODUIT = ?");
            params.add(actif ? 1 : 0);
        }
        if (f.texte != null && !f.texte.trim().isEmpty()) {
            for (String mot : f.texte.trim().split("\\s+")) {
                sql.append(" AND (CONCAT_WS(' ', p.NOM_PRODUIT, m.NOM_MARQUE, sc.NOM_SOUS_CATEGORIE, ca.NOM_CATEGORIE)"
                        + " LIKE ? OR p.ID_PRODUIT = ?)");
                params.add("%" + mot + "%");
                params.add(mot.matches("\\d{1,9}") ? Integer.parseInt(mot) : -1);
            }
        }
        sql.append(" ORDER BY p.ACTIF_PRODUIT DESC, un.ID_UNIVERS, ca.ID_CATEGORIE, sc.ID_SOUS_CATEGORIE, p.NOM_PRODUIT");
        return Sql.lister(sql.toString(), GestionCatalogueDao::produit, params.toArray());
    }

    /** Tous les produits dont le nom contient ce texte (ancien usage). */
    public static List<ProduitGestion> listerProduits(String texte) throws SQLException {
        FiltreProduit f = new FiltreProduit();
        f.texte = texte;
        return listerProduits(f, null);
    }

    public static ProduitGestion getProduit(int idProduit) throws SQLException {
        return Sql.premier(SELECT_PRODUIT + "WHERE p.ID_PRODUIT = ?", GestionCatalogueDao::produit, idProduit);
    }

    /** Toutes les sous-catégories sous la forme « Univers › Catégorie › Sous-catégorie ». */
    public static List<Rubrique> listerSousCategories() throws SQLException {
        return Sql.lister("SELECT sc.ID_SOUS_CATEGORIE, CONCAT(un.NOM_UNIVERS, ' › ', ca.NOM_CATEGORIE, ' › ',"
                        + " sc.NOM_SOUS_CATEGORIE) FROM SOUS_CATEGORIE sc"
                        + " JOIN CATEGORIE ca ON ca.ID_CATEGORIE = sc.ID_CATEGORIE"
                        + " JOIN UNIVERS un ON un.ID_UNIVERS = ca.ID_UNIVERS"
                        + " ORDER BY un.ID_UNIVERS, ca.ID_CATEGORIE, sc.ID_SOUS_CATEGORIE",
                rs -> new Rubrique(rs.getInt(1), rs.getString(2)));
    }

    /** Ancien nom, gardé pour les écrans qui listent « les rayons » où ranger un produit. */
    public static List<Rubrique> listerCategories() throws SQLException {
        return listerSousCategories();
    }

    /**
     * Crée (idProduit null) ou modifie un produit. Renvoie son identifiant.
     * Le prix d'achat sert au calcul de la marge (EF-D-05) ; il n'est jamais montré au client.
     */
    public static int enregistrer(Integer idProduit, String nom, int idSousCategorie, Integer idMarque, double prixHt,
                                  double tauxTva, double prixAchat, String description, boolean actif,
                                  String publicCible, String image) throws SQLException {
        if (nom == null || nom.trim().isEmpty()) {
            throw new SQLException("Le nom du produit est obligatoire");
        }
        if (prixHt < 0 || prixAchat < 0) {
            throw new SQLException("Les prix ne peuvent pas être négatifs");
        }
        if (tauxTva < 0 || tauxTva > 100) {
            throw new SQLException("Le taux de TVA doit être compris entre 0 et 100 %");
        }
        String desc = vide(description);
        String photo = vide(image);
        String pour = publicCible == null ? "Mixte" : publicCible;
        if (idProduit == null) {
            try (Connection c = BaseDeDonnees.getConnexion()) {
                return Sql.inserer(c, "INSERT INTO PRODUIT (ID_SOUS_CATEGORIE, ID_MARQUE, NOM_PRODUIT, DESC_PRODUIT,"
                                + " PUBLIC_PRODUIT, PRIX_VENTE_HT, TAUX_TVA, PRIX_ACHAT_HT, IMAGE_PRODUIT, ACTIF_PRODUIT)"
                                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        idSousCategorie, idMarque, nom.trim(), desc, pour, prixHt, tauxTva, prixAchat, photo, actif ? 1 : 0);
            }
        }
        // Nouvelle photo : l'ancien crédit ne correspond plus, on l'efface.
        Sql.executer("UPDATE PRODUIT SET ID_SOUS_CATEGORIE = ?, ID_MARQUE = ?, NOM_PRODUIT = ?, DESC_PRODUIT = ?,"
                        + " PUBLIC_PRODUIT = ?, PRIX_VENTE_HT = ?, TAUX_TVA = ?, PRIX_ACHAT_HT = ?,"
                        + " CREDIT_IMAGE = IF(IMAGE_PRODUIT <=> ?, CREDIT_IMAGE, NULL), IMAGE_PRODUIT = ?,"
                        + " ACTIF_PRODUIT = ? WHERE ID_PRODUIT = ?",
                idSousCategorie, idMarque, nom.trim(), desc, pour, prixHt, tauxTva, prixAchat, photo, photo,
                actif ? 1 : 0, idProduit);
        return idProduit;
    }

    /**
     * Ajoute une variante (taille + couleur) et la référence à 0 dans chaque magasin :
     * elle apparaît alors dans le stock des vendeurs, prête pour un réassort.
     */
    public static int ajouterVariante(int idProduit, String taille, String couleur) throws SQLException {
        if (taille == null || taille.trim().isEmpty() || couleur == null || couleur.trim().isEmpty()) {
            throw new SQLException("La taille et la couleur sont obligatoires");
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

    /** Champ facultatif : une saisie vide est enregistrée comme NULL. */
    private static String vide(String valeur) {
        return valeur == null || valeur.trim().isEmpty() ? null : valeur.trim();
    }
}
