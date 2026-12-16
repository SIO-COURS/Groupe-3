package fr.sio.sporteo.data;

import fr.sio.sporteo.model.Avis;
import fr.sio.sporteo.model.DispoMagasin;
import fr.sio.sporteo.model.Facettes;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Magasin;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.model.Variante;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Toutes les requêtes du catalogue client (Mission 2). Chaque méthode ouvre sa connexion, lit, referme.
 * À appeler hors du thread principal (voir Requete.lancer).
 * Aucune donnée de stock n'est mise en cache : chaque appel relit la base (ENF-01, zéro survente).
 *
 * Rayons : UNIVERS (Cyclisme) -> CATEGORIE (Casques) -> SOUS_CATEGORIE (Casques VTT) -> PRODUIT.
 */
public final class CatalogueDao {

    /** Les jointures qui relient un produit p à ses rayons (sc, ca, un) et à sa marque (m). */
    static final String RAYONS = " JOIN SOUS_CATEGORIE sc ON sc.ID_SOUS_CATEGORIE = p.ID_SOUS_CATEGORIE"
            + " JOIN CATEGORIE ca ON ca.ID_CATEGORIE = sc.ID_CATEGORIE"
            + " JOIN UNIVERS un ON un.ID_UNIVERS = ca.ID_UNIVERS"
            + " LEFT JOIN MARQUE m ON m.ID_MARQUE = p.ID_MARQUE ";

    private static final String NOTE_MOYENNE =
            "(SELECT COALESCE(AVG(av.NOTE_AVIS), 0) FROM AVIS av WHERE av.ID_PRODUIT = p.ID_PRODUIT)";

    /** Une carte produit : infos, rayon, photo, prix, stock total (tous magasins) et note moyenne. */
    static final String SELECT_PRODUIT =
            "SELECT p.ID_PRODUIT, p.NOM_PRODUIT, m.NOM_MARQUE, p.PRIX_VENTE_TTC, p.PRIX_VENTE_HT, p.TAUX_TVA,"
            + " p.DESC_PRODUIT, un.NOM_UNIVERS, ca.NOM_CATEGORIE, sc.NOM_SOUS_CATEGORIE, p.PUBLIC_PRODUIT,"
            + " p.IMAGE_PRODUIT, p.CREDIT_IMAGE,"
            + " (SELECT COALESCE(SUM(st.QUANTITE), 0) FROM VARIANT va JOIN STOCK st ON st.ID_VARIANT = va.ID_VARIANT"
            + " WHERE va.ID_PRODUIT = p.ID_PRODUIT) AS STOCK_TOTAL,"
            + " " + NOTE_MOYENNE + " AS NOTE_MOYENNE,"
            + " (SELECT COUNT(*) FROM AVIS av WHERE av.ID_PRODUIT = p.ID_PRODUIT) AS NB_AVIS"
            + " FROM PRODUIT p" + RAYONS;

    private CatalogueDao() {
    }

    /** Une ligne de SELECT_PRODUIT -> un objet Produit (les colonnes sont lues dans l'ordre du SELECT). */
    static Produit produit(java.sql.ResultSet rs) throws SQLException {
        return new Produit(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getDouble(4), rs.getDouble(5),
                rs.getDouble(6), rs.getString(7), rs.getString(8), rs.getString(9), rs.getString(10),
                rs.getString(11), rs.getString(12), rs.getString(13), rs.getInt(14), rs.getDouble(15), rs.getInt(16));
    }

    // ---------------------------------------------------------------- navigation dans les rayons

    /** Les 7 univers (sports) avec leur nombre de produits en vente et leur photo, pour l'accueil. */
    public static List<Rubrique> listerUnivers() throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return listerUnivers(c);
        }
    }

    private static List<Rubrique> listerUnivers(Connection c) throws SQLException {
        return Sql.lister(c, "SELECT un.ID_UNIVERS, un.NOM_UNIVERS, COUNT(p.ID_PRODUIT), un.IMAGE_UNIVERS FROM UNIVERS un"
                + " LEFT JOIN CATEGORIE ca ON ca.ID_UNIVERS = un.ID_UNIVERS"
                + " LEFT JOIN SOUS_CATEGORIE sc ON sc.ID_CATEGORIE = ca.ID_CATEGORIE"
                + " LEFT JOIN PRODUIT p ON p.ID_SOUS_CATEGORIE = sc.ID_SOUS_CATEGORIE AND p.ACTIF_PRODUIT = 1"
                + " GROUP BY un.ID_UNIVERS, un.NOM_UNIVERS, un.IMAGE_UNIVERS ORDER BY un.ID_UNIVERS", CatalogueDao::rayon);
    }

    /** Les catégories d'un univers ; leur photo est celle de leur produit le mieux noté. */
    public static List<Rubrique> listerCategories(int idUnivers) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return listerCategories(c, idUnivers);
        }
    }

    private static List<Rubrique> listerCategories(Connection c, int idUnivers) throws SQLException {
        return Sql.lister(c, "SELECT ca.ID_CATEGORIE, ca.NOM_CATEGORIE, COUNT(p.ID_PRODUIT),"
                        + " (SELECT p2.IMAGE_PRODUIT FROM PRODUIT p2 JOIN SOUS_CATEGORIE s2"
                        + " ON s2.ID_SOUS_CATEGORIE = p2.ID_SOUS_CATEGORIE WHERE s2.ID_CATEGORIE = ca.ID_CATEGORIE"
                        + " AND p2.ACTIF_PRODUIT = 1 AND p2.IMAGE_PRODUIT IS NOT NULL ORDER BY p2.ID_PRODUIT LIMIT 1)"
                        + " FROM CATEGORIE ca LEFT JOIN SOUS_CATEGORIE sc ON sc.ID_CATEGORIE = ca.ID_CATEGORIE"
                        + " LEFT JOIN PRODUIT p ON p.ID_SOUS_CATEGORIE = sc.ID_SOUS_CATEGORIE AND p.ACTIF_PRODUIT = 1"
                        + " WHERE ca.ID_UNIVERS = ? GROUP BY ca.ID_CATEGORIE, ca.NOM_CATEGORIE ORDER BY ca.ID_CATEGORIE",
                CatalogueDao::rayon, idUnivers);
    }

    /** Les sous-catégories d'une catégorie (« Casques route », « Casques VTT »…). */
    public static List<Rubrique> listerSousCategories(int idCategorie) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return listerSousCategories(c, idCategorie);
        }
    }

    private static List<Rubrique> listerSousCategories(Connection c, int idCategorie) throws SQLException {
        return Sql.lister(c, "SELECT sc.ID_SOUS_CATEGORIE, sc.NOM_SOUS_CATEGORIE, COUNT(p.ID_PRODUIT),"
                        + " (SELECT p2.IMAGE_PRODUIT FROM PRODUIT p2 WHERE p2.ID_SOUS_CATEGORIE = sc.ID_SOUS_CATEGORIE"
                        + " AND p2.ACTIF_PRODUIT = 1 AND p2.IMAGE_PRODUIT IS NOT NULL ORDER BY p2.ID_PRODUIT LIMIT 1)"
                        + " FROM SOUS_CATEGORIE sc"
                        + " LEFT JOIN PRODUIT p ON p.ID_SOUS_CATEGORIE = sc.ID_SOUS_CATEGORIE AND p.ACTIF_PRODUIT = 1"
                        + " WHERE sc.ID_CATEGORIE = ? GROUP BY sc.ID_SOUS_CATEGORIE, sc.NOM_SOUS_CATEGORIE"
                        + " ORDER BY sc.ID_SOUS_CATEGORIE",
                CatalogueDao::rayon, idCategorie);
    }

    /**
     * Recherche (EF-C-03) ou filtres sur plusieurs rayons (EF-C-04) : les sous-catégories où se trouvent les produits trouvés, les plus fournies d'abord.
     * Elles s'affichent en pastilles au-dessus des résultats pour affiner d'un geste.
     */
    public static List<Rubrique> listerRayonsTrouves(FiltreProduit filtre) throws SQLException {
        FiltreProduit sansRayon = filtre.copie();
        sansRayon.idSousCategorie = null;
        List<Object> params = new ArrayList<>();
        String where = where(sansRayon, params);
        return Sql.lister("SELECT sc.ID_SOUS_CATEGORIE, sc.NOM_SOUS_CATEGORIE, COUNT(*), NULL FROM PRODUIT p" + RAYONS
                        + where + " GROUP BY sc.ID_SOUS_CATEGORIE, sc.NOM_SOUS_CATEGORIE ORDER BY 3 DESC, 2",
                CatalogueDao::rayon, params.toArray());
    }

    /** Toutes les marques par ordre alphabétique (liste déroulante de l'édition d'un produit). */
    public static List<Rubrique> listerMarques() throws SQLException {
        return Sql.lister("SELECT ID_MARQUE, NOM_MARQUE FROM MARQUE ORDER BY NOM_MARQUE", CatalogueDao::rubrique);
    }

    /** Toutes les tailles en vente, dans l'ordre naturel (38 avant 40, S avant M). */
    public static List<String> listerTailles() throws SQLException {
        List<String> tailles = Sql.lister("SELECT DISTINCT v.TAILLE FROM VARIANT v"
                + " JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT WHERE p.ACTIF_PRODUIT = 1", rs -> rs.getString(1));
        tailles.sort(ORDRE_TAILLES);
        return tailles;
    }

    /** Toutes les couleurs des produits en vente, par ordre alphabétique. */
    public static List<String> listerCouleurs() throws SQLException {
        return Sql.lister("SELECT DISTINCT v.COULEUR FROM VARIANT v JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT"
                + " WHERE p.ACTIF_PRODUIT = 1 ORDER BY v.COULEUR", rs -> rs.getString(1));
    }

    /**
     * Les valeurs utiles dans la feuille « Filtrer » pour ce rayon ou cette recherche (filtres précis) :
     * marques (les plus présentes d'abord), tailles, couleurs et publics qui existent vraiment, et la fourchette
     * de prix. Sans rayon ni recherche, ce sont les valeurs de tout le catalogue.
     */
    public static Facettes facettes(FiltreProduit rayon) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return facettes(c, rayon);
        }
    }

    /**
     * Tout ce qu'il faut à la feuille « Filtrer » : les sports, les catégories et sous-catégories du choix, les
     * valeurs du rayon et le nombre de produits. Une seule connexion pour tout : c'est l'ouvrir qui prend du temps.
     * Les choix qui n'existent pas dans ce rayon sont retirés du filtre.
     */
    public static Facettes feuilleFiltres(FiltreProduit choix) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            Facettes f = facettes(c, choix);
            f.univers.addAll(listerUnivers(c));
            if (choix.idUnivers != null) {
                f.categories.addAll(listerCategories(c, choix.idUnivers));
            }
            if (choix.idCategorie != null) {
                f.sousCategories.addAll(listerSousCategories(c, choix.idCategorie));
            }
            f.garderCeQuiExiste(choix);
            f.total = compterProduits(c, choix);
            return f;
        }
    }

    private static Facettes facettes(Connection c, FiltreProduit rayon) throws SQLException {
        FiltreProduit base = new FiltreProduit();
        base.idUnivers = rayon.idUnivers;
        base.idCategorie = rayon.idCategorie;
        base.idSousCategorie = rayon.idSousCategorie;
        base.texte = rayon.texte;
        List<Object> params = new ArrayList<>();
        String where = where(base, params);
        Object[] p = params.toArray();
        Facettes f = new Facettes();
        f.marques.addAll(Sql.lister(c, "SELECT m.ID_MARQUE, m.NOM_MARQUE, COUNT(*), NULL FROM PRODUIT p" + RAYONS
                + where + " AND m.ID_MARQUE IS NOT NULL GROUP BY m.ID_MARQUE, m.NOM_MARQUE ORDER BY 3 DESC, 2",
                CatalogueDao::rayon, p));
        f.tailles.addAll(Sql.lister(c, "SELECT DISTINCT v.TAILLE FROM PRODUIT p" + RAYONS
                + " JOIN VARIANT v ON v.ID_PRODUIT = p.ID_PRODUIT" + where, rs -> rs.getString(1), p));
        f.tailles.sort(ORDRE_TAILLES);
        f.couleurs.addAll(Sql.lister(c, "SELECT DISTINCT v.COULEUR FROM PRODUIT p" + RAYONS
                + " JOIN VARIANT v ON v.ID_PRODUIT = p.ID_PRODUIT" + where + " ORDER BY v.COULEUR", rs -> rs.getString(1), p));
        f.publics.addAll(Sql.lister(c, "SELECT DISTINCT p.PUBLIC_PRODUIT FROM PRODUIT p" + RAYONS + where
                + " ORDER BY FIELD(p.PUBLIC_PRODUIT, 'Homme', 'Femme', 'Enfant', 'Mixte')", rs -> rs.getString(1), p));
        Sql.premier(c, "SELECT COALESCE(MIN(p.PRIX_VENTE_TTC), 0), COALESCE(MAX(p.PRIX_VENTE_TTC), 0) FROM PRODUIT p"
                + RAYONS + where, rs -> {
            f.prixMin = rs.getDouble(1);
            f.prixMax = rs.getDouble(2);
            return null;
        }, p);
        return f;
    }

    /** « 38 » avant « 40 », « 6 ans » avant « 10 ans », « S » avant « M » avant « XL ». */
    static final Comparator<String> ORDRE_TAILLES = new Comparator<String>() {
        private final Pattern nombre = Pattern.compile("^(\\d+)");
        private final List<String> lettres = Arrays.asList("XS", "S", "M", "L", "XL", "XXL");

        /**
         * Les tailles avec un nombre se comparent par ce nombre (38 < 40), puis XS < S < M < L…, puis l'ordre
         * alphabétique.
         */
        @Override
        public int compare(String a, String b) {
            Matcher ma = nombre.matcher(a);
            Matcher mb = nombre.matcher(b);
            boolean na = ma.find();
            boolean nb = mb.find();
            if (na && nb) {
                int c = Integer.compare(Integer.parseInt(ma.group(1)), Integer.parseInt(mb.group(1)));
                return c != 0 ? c : a.compareTo(b);
            }
            int la = lettres.indexOf(a.toUpperCase(Locale.ROOT));
            int lb = lettres.indexOf(b.toUpperCase(Locale.ROOT));
            if (la >= 0 && lb >= 0) {
                return Integer.compare(la, lb);
            }
            if (na != nb) {
                return na ? -1 : 1;
            }
            if ((la >= 0) != (lb >= 0)) {
                return la >= 0 ? -1 : 1;
            }
            return a.compareToIgnoreCase(b);
        }
    };

    // ---------------------------------------------------------------- produits

    /**
     * Le « WHERE » commun à la liste, aux pastilles de rayons et aux facettes.
     * Chaque critère non vide ajoute une condition et son paramètre « ? » (jamais de texte collé dans le SQL).
     */
    private static String where(FiltreProduit f, List<Object> params) {
        StringBuilder sql = new StringBuilder(" WHERE p.ACTIF_PRODUIT = 1");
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
        // Recherche : chaque mot doit se trouver dans le nom, la marque, le public ou l'un des rayons.
        // « casque vtt » trouve donc les produits de la sous-catégorie « Casques VTT ».
        if (f.texte != null && !f.texte.trim().isEmpty()) {
            for (String mot : f.texte.trim().split("\\s+")) {
                sql.append(" AND CONCAT_WS(' ', p.NOM_PRODUIT, m.NOM_MARQUE, p.PUBLIC_PRODUIT, sc.NOM_SOUS_CATEGORIE,"
                        + " ca.NOM_CATEGORIE, un.NOM_UNIVERS) LIKE ?");
                params.add("%" + mot + "%");
            }
        }
        parmiLesMarques(sql, params, f);
        if (f.prixMin != null) {
            sql.append(" AND p.PRIX_VENTE_TTC >= ?");
            params.add(f.prixMin);
        }
        if (f.prixMax != null) {
            sql.append(" AND p.PRIX_VENTE_TTC <= ?");
            params.add(f.prixMax);
        }
        parmi(sql, params, "p.PUBLIC_PRODUIT", f.publics);
        if (f.noteMin != null) {
            sql.append(" AND ").append(NOTE_MOYENNE).append(" >= ?");
            params.add(f.noteMin);
        }
        // Taille, couleur et disponibilité portent sur la MÊME variante : « un 42 Noir en stock »,
        // et non « un 42 quelque part et du Noir ailleurs ».
        boolean filtreVariante = !f.tailles.isEmpty() || !f.couleurs.isEmpty() || f.disponibleSeulement
                || f.idMagasinDispo != null;
        if (filtreVariante) {
            sql.append(" AND EXISTS (SELECT 1 FROM VARIANT v WHERE v.ID_PRODUIT = p.ID_PRODUIT");
            parmi(sql, params, "v.TAILLE", f.tailles);
            parmi(sql, params, "v.COULEUR", f.couleurs);
            if (f.idMagasinDispo != null) {
                sql.append(" AND EXISTS (SELECT 1 FROM STOCK s WHERE s.ID_VARIANT = v.ID_VARIANT AND s.QUANTITE > 0"
                        + " AND s.ID_MAGASIN = ?)");
                params.add(f.idMagasinDispo);
            } else if (f.disponibleSeulement) {
                sql.append(" AND EXISTS (SELECT 1 FROM STOCK s WHERE s.ID_VARIANT = v.ID_VARIANT AND s.QUANTITE > 0)");
            }
            sql.append(")");
        }
        return sql.toString();
    }

    /** Ajoute « AND colonne IN (?, ?, …) » : l'une des valeurs choisies suffit. Liste vide = pas de condition. */
    private static void parmi(StringBuilder sql, List<Object> params, String colonne, List<?> valeurs) {
        if (valeurs.isEmpty()) {
            return;
        }
        sql.append(" AND ").append(colonne).append(" IN (?");
        for (int i = 1; i < valeurs.size(); i++) {
            sql.append(", ?");
        }
        sql.append(")");
        params.addAll(valeurs);
    }

    /** Le filtre par marque, commun au catalogue client et au catalogue vendeur. */
    static void parmiLesMarques(StringBuilder sql, List<Object> params, FiltreProduit f) {
        List<Integer> idMarques = new ArrayList<>();
        for (Rubrique marque : f.marques) {
            idMarques.add(marque.getId());
        }
        parmi(sql, params, "p.ID_MARQUE", idMarques);
    }

    /** Combien de produits correspondent au filtre : le « Voir 24 produits » de la feuille « Filtrer ». */
    public static int compterProduits(FiltreProduit filtre) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return compterProduits(c, filtre);
        }
    }

    private static int compterProduits(Connection c, FiltreProduit filtre) throws SQLException {
        List<Object> params = new ArrayList<>();
        Integer n = Sql.premier(c, "SELECT COUNT(*) FROM PRODUIT p" + RAYONS + where(filtre, params),
                rs -> rs.getInt(1), params.toArray());
        return n == null ? 0 : n;
    }

    /** Produits ACTIFS correspondant au filtre, dans l'ordre demandé (tri). */
    public static List<Produit> listerProduits(FiltreProduit filtre) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = SELECT_PRODUIT + where(filtre, params) + " ORDER BY " + ordre(filtre.tri);
        return Sql.lister(sql, CatalogueDao::produit, params.toArray());
    }

    /** Traduit le tri choisi par le client (prix, notes, nouveautés, pertinence) en clause ORDER BY. */
    private static String ordre(FiltreProduit.Tri tri) {
        switch (tri == null ? FiltreProduit.Tri.PERTINENCE : tri) {
            case PRIX_CROISSANT:
                return "p.PRIX_VENTE_TTC, p.NOM_PRODUIT";
            case PRIX_DECROISSANT:
                return "p.PRIX_VENTE_TTC DESC, p.NOM_PRODUIT";
            case MIEUX_NOTES:
                return "NOTE_MOYENNE DESC, NB_AVIS DESC, p.NOM_PRODUIT";
            case NOUVEAUTES:
                return "p.DATE_AJOUT DESC, p.ID_PRODUIT DESC";
            default:
                // Pertinence : d'abord ce qu'on peut acheter, rayon par rayon dans l'ordre du catalogue
                // (route avant trail avant enfant), puis les plus populaires (nombre d'avis)
                return "STOCK_TOTAL > 0 DESC, p.ID_SOUS_CATEGORIE, NB_AVIS DESC, p.NOM_PRODUIT";
        }
    }

    /** Les produits les mieux notés (au moins 3 avis) et encore en stock, pour l'accueil. */
    public static List<Produit> listerCoupsDeCoeur(int combien) throws SQLException {
        return Sql.lister(SELECT_PRODUIT + "WHERE p.ACTIF_PRODUIT = 1 AND EXISTS (SELECT 1 FROM VARIANT v"
                + " JOIN STOCK s ON s.ID_VARIANT = v.ID_VARIANT WHERE v.ID_PRODUIT = p.ID_PRODUIT AND s.QUANTITE > 0)"
                + " HAVING NB_AVIS >= 3 ORDER BY NOTE_MOYENNE DESC, NB_AVIS DESC, p.NOM_PRODUIT LIMIT ?",
                CatalogueDao::produit, combien);
    }

    /** Les derniers produits arrivés au catalogue, encore en stock. */
    public static List<Produit> listerNouveautes(int combien) throws SQLException {
        return Sql.lister(SELECT_PRODUIT + "WHERE p.ACTIF_PRODUIT = 1 AND EXISTS (SELECT 1 FROM VARIANT v"
                + " JOIN STOCK s ON s.ID_VARIANT = v.ID_VARIANT WHERE v.ID_PRODUIT = p.ID_PRODUIT AND s.QUANTITE > 0)"
                + " ORDER BY p.DATE_AJOUT DESC, p.ID_PRODUIT DESC LIMIT ?", CatalogueDao::produit, combien);
    }

    /** Un produit complet (avec description), ou null s'il n'existe pas ou n'est plus actif. */
    public static Produit getProduit(int idProduit) throws SQLException {
        return Sql.premier(SELECT_PRODUIT + "WHERE p.ID_PRODUIT = ? AND p.ACTIF_PRODUIT = 1",
                CatalogueDao::produit, idProduit);
    }

    // ---------------------------------------------------------------- variantes et stock

    /** Seules les combinaisons taille/couleur qui existent dans VARIANT, avec leur stock tous magasins confondus. */
    public static List<Variante> listerVariantes(int idProduit) throws SQLException {
        List<Variante> variantes = Sql.lister("SELECT v.ID_VARIANT, v.TAILLE, v.COULEUR, COALESCE(SUM(s.QUANTITE), 0)"
                        + " FROM VARIANT v LEFT JOIN STOCK s ON s.ID_VARIANT = v.ID_VARIANT WHERE v.ID_PRODUIT = ?"
                        + " GROUP BY v.ID_VARIANT, v.TAILLE, v.COULEUR ORDER BY v.ID_VARIANT",
                rs -> new Variante(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4)), idProduit);
        variantes.sort((a, b) -> ORDRE_TAILLES.compare(a.getTaille(), b.getTaille()));
        return variantes;
    }

    /** Stock de la variante dans CHAQUE magasin. LEFT JOIN : sans ligne dans STOCK, la quantité vaut 0. */
    public static List<DispoMagasin> listerDispo(int idVariante) throws SQLException {
        return Sql.lister("SELECT m.ID_MAGASIN, m.NOM_MAGASIN, COALESCE(s.QUANTITE, 0) "
                        + "FROM MAGASIN m LEFT JOIN STOCK s "
                        + "ON s.ID_MAGASIN = m.ID_MAGASIN AND s.ID_VARIANT = ? "
                        + "ORDER BY m.NOM_MAGASIN",
                rs -> new DispoMagasin(rs.getInt(1), rs.getString(2), rs.getInt(3)), idVariante);
    }

    /** Les magasins avec leurs coordonnées (« Mon magasin », magasin le plus proche). */
    public static List<Magasin> listerMagasins() throws SQLException {
        return Sql.lister("SELECT ID_MAGASIN, NOM_MAGASIN, ADRESSE_MAGASIN, CODEPOSTAL_MAGASIN, VILLE_MAGASIN,"
                        + " TELEPHONE_MAGASIN, HORAIRES_MAGASIN, LATITUDE_MAGASIN, LONGITUDE_MAGASIN FROM MAGASIN"
                        + " ORDER BY NOM_MAGASIN",
                rs -> new Magasin(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5),
                        rs.getString(6), rs.getString(7), rs.getDouble(8), rs.getDouble(9)));
    }

    // ---------------------------------------------------------------- avis (EF-C-13)

    /** Les avis d'un produit, du plus récent au plus ancien. Auteur affiché : « Emma L. ». */
    public static List<Avis> listerAvis(int idProduit) throws SQLException {
        return Sql.lister("SELECT a.NOTE_AVIS, a.COMMENTAIRE_AVIS, a.DATE_AVIS, a.PSEUDO_AVIS, a.ID_UTILISATEUR"
                        + " FROM AVIS a WHERE a.ID_PRODUIT = ? ORDER BY a.DATE_AVIS DESC",
                rs -> {
                    int id = rs.getInt(5);
                    return new Avis(rs.getInt(1), rs.getString(2), rs.getTimestamp(3), rs.getString(4),
                            rs.wasNull() ? null : id);
                }, idProduit);
    }

    /** Une ligne SQL (id, nom) -> une Rubrique : marque, magasin… */
    private static Rubrique rubrique(java.sql.ResultSet rs) throws SQLException {
        return new Rubrique(rs.getInt(1), rs.getString(2));
    }

    /** Univers, catégorie ou sous-catégorie, avec son nombre de produits en vente et sa photo. */
    private static Rubrique rayon(java.sql.ResultSet rs) throws SQLException {
        return new Rubrique(rs.getInt(1), rs.getString(2), rs.getInt(3), rs.getString(4));
    }
}
