package fr.sio.sporteo.data;

import fr.sio.sporteo.metier.RegleStock;
import fr.sio.sporteo.model.Indicateurs;
import fr.sio.sporteo.model.Periode;
import fr.sio.sporteo.model.Point;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Chiffres du pilotage (EF-D-01 à EF-D-08).
 *
 * Règle commune : une vente compte dans le chiffre d'affaires (CA) si sa commande est
 * PAYEE, PREPAREE ou TERMINEE (ni en attente, ni annulée).
 * Tout est HORS TAXES, comme dans une vraie comptabilité : la TVA n'appartient pas à l'entreprise.
 * CA HT = somme(quantité × prix de vente HT) ; marge = somme(quantité × (prix de vente HT - prix d'achat HT)).
 * idMagasin null = tous les magasins (direction) ; sinon un seul magasin.
 */
public final class TableauDeBordDao {

    private static final String VENTES_VALIDES = " c.STATUT IN ('PAYEE','PREPAREE','TERMINEE')"
            + " AND c.DATE_COMMANDE >= ? AND c.DATE_COMMANDE < ?";

    private TableauDeBordDao() {
    }

    /** Ajoute « AND c.ID_MAGASIN = ? » et son paramètre si un magasin est choisi. */
    private static String filtreMagasin(Integer idMagasin) {
        return idMagasin == null ? "" : " AND c.ID_MAGASIN = ?";
    }

    /**
     * Les paramètres d'une requête : ceux donnés, puis le début et la fin de la période, puis le magasin s'il
     * est choisi.
     */
    private static Object[] params(Periode.Intervalle p, Integer idMagasin, Object... avant) {
        List<Object> liste = new ArrayList<>();
        for (Object o : avant) {
            liste.add(o);
        }
        liste.add(p.debut);
        liste.add(p.fin);
        if (idMagasin != null) {
            liste.add(idMagasin);
        }
        return liste.toArray();
    }

    // ------------------------------------------------------------------ EF-D-01 indicateurs clés

    /** Les indicateurs d'une période (CA HT, marge, commandes, clients…), tous magasins ou un seul. */
    public static Indicateurs indicateurs(Periode.Intervalle p, Integer idMagasin) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            Indicateurs ind = new Indicateurs();
            Sql.premier(c, "SELECT COALESCE(SUM(l.QUANTITE * l.PRIX_UNITAIRE_HT), 0),"
                            + " COALESCE(SUM(l.QUANTITE * (l.PRIX_UNITAIRE_HT - l.PRIX_ACHAT_UNITAIRE)), 0),"
                            + " COUNT(DISTINCT c.ID_COMMANDE), COUNT(DISTINCT c.ID_CLIENT)"
                            + " FROM COMMANDE c JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE"
                            + " WHERE" + VENTES_VALIDES + filtreMagasin(idMagasin),
                    rs -> {
                        ind.chiffreAffaires = rs.getDouble(1);
                        ind.marge = rs.getDouble(2);
                        ind.nbCommandes = rs.getInt(3);
                        ind.clientsActifs = rs.getInt(4);
                        return null;
                    }, params(p, idMagasin));
            // Clients fidèles : ils ont acheté sur la période ET avaient déjà acheté avant.
            Integer fideles = Sql.premier(c, "SELECT COUNT(DISTINCT c.ID_CLIENT) FROM COMMANDE c"
                    + " WHERE" + VENTES_VALIDES + filtreMagasin(idMagasin)
                    + " AND EXISTS (SELECT 1 FROM COMMANDE c2 WHERE c2.ID_CLIENT = c.ID_CLIENT"
                    + " AND c2.STATUT IN ('PAYEE','PREPAREE','TERMINEE') AND c2.DATE_COMMANDE < ?)",
                    rs -> rs.getInt(1), concat(params(p, idMagasin), p.debut));
            ind.clientsFideles = fideles == null ? 0 : fideles;
            // Nouveaux clients : inscrits sur la période ; pour un magasin, ceux qui l'ont choisi.
            Integer nouveaux = Sql.premier(c, "SELECT COUNT(*) FROM CLIENT cl JOIN UTILISATEUR u"
                            + " ON u.ID_UTILISATEUR = cl.ID_UTILISATEUR WHERE u.DATE_INSCRIPTION >= ? AND u.DATE_INSCRIPTION < ?"
                            + (idMagasin == null ? "" : " AND cl.ID_MAGASIN_PREFERE = ?"),
                    rs -> rs.getInt(1), idMagasin == null ? new Object[]{p.debut, p.fin}
                            : new Object[]{p.debut, p.fin, idMagasin});
            ind.nouveauxClients = nouveaux == null ? 0 : nouveaux;
            // Taux de rupture : photo du stock aujourd'hui (il ne dépend pas de la période),
            // sur les seuls produits en vente, comme l'écran Stock.
            int[] rupture = Sql.premier(c, "SELECT SUM(CASE WHEN s.QUANTITE = 0 THEN 1 ELSE 0 END), COUNT(*) FROM STOCK s"
                            + " JOIN VARIANT v ON v.ID_VARIANT = s.ID_VARIANT JOIN PRODUIT pr ON pr.ID_PRODUIT = v.ID_PRODUIT"
                            + " WHERE pr.ACTIF_PRODUIT = 1" + (idMagasin == null ? "" : " AND s.ID_MAGASIN = ?"),
                    rs -> new int[]{rs.getInt(1), rs.getInt(2)}, idMagasin == null ? new Object[0] : new Object[]{idMagasin});
            ind.tauxRupture = rupture == null ? 0 : RegleStock.tauxRupture(rupture[0], rupture[1]);
            return ind;
        }
    }

    // ------------------------------------------------------------------ EF-D-02 évolution du CA

    /** Une valeur par tranche (heure, jour ou mois), y compris les tranches sans vente (0). */
    public static List<Point> evolution(Periode periode, Calendar maintenant, Integer idMagasin) throws SQLException {
        Periode.Intervalle p = periode.intervalle(maintenant);
        Map<String, double[]> parCle = new HashMap<>();
        for (Object[] ligne : Sql.lister("SELECT DATE_FORMAT(c.DATE_COMMANDE, ?), SUM(l.QUANTITE * l.PRIX_UNITAIRE_HT),"
                        + " SUM(l.QUANTITE * (l.PRIX_UNITAIRE_HT - l.PRIX_ACHAT_UNITAIRE))"
                        + " FROM COMMANDE c JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE"
                        + " WHERE" + VENTES_VALIDES + filtreMagasin(idMagasin) + " GROUP BY 1",
                rs -> new Object[]{rs.getString(1), rs.getDouble(2), rs.getDouble(3)},
                params(p, idMagasin, periode.formatSql()))) {
            parCle.put((String) ligne[0], new double[]{(Double) ligne[1], (Double) ligne[2]});
        }
        List<Point> points = new ArrayList<>();
        for (Periode.Tranche t : periode.tranches(maintenant)) {
            double[] v = parCle.get(t.cle);
            points.add(new Point(t.libelle, v == null ? 0 : v[0], v == null ? 0 : v[1]));
        }
        return points;
    }

    // ------------------------------------------------------------------ EF-D-03 / D-05 par univers

    /** CA (valeur) et marge (valeur2) de chaque univers sportif, du plus gros au plus petit. */
    public static List<Point> parUnivers(Periode.Intervalle p, Integer idMagasin) throws SQLException {
        return Sql.lister("SELECT un.NOM_UNIVERS, SUM(l.QUANTITE * l.PRIX_UNITAIRE_HT),"
                        + " SUM(l.QUANTITE * (l.PRIX_UNITAIRE_HT - l.PRIX_ACHAT_UNITAIRE))"
                        + " FROM COMMANDE c JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE"
                        + " JOIN VARIANT v ON v.ID_VARIANT = l.ID_VARIANT JOIN PRODUIT pr ON pr.ID_PRODUIT = v.ID_PRODUIT"
                        + " JOIN SOUS_CATEGORIE sc ON sc.ID_SOUS_CATEGORIE = pr.ID_SOUS_CATEGORIE"
                        + " JOIN CATEGORIE ca ON ca.ID_CATEGORIE = sc.ID_CATEGORIE JOIN UNIVERS un ON un.ID_UNIVERS = ca.ID_UNIVERS"
                        + " WHERE" + VENTES_VALIDES + filtreMagasin(idMagasin)
                        + " GROUP BY un.ID_UNIVERS, un.NOM_UNIVERS ORDER BY 2 DESC",
                rs -> new Point(rs.getString(1), rs.getDouble(2), rs.getDouble(3)), params(p, idMagasin));
    }

    // ------------------------------------------------------------------ EF-D-04 meilleures ventes

    /** Les produits les plus vendus : unités (valeur) et CA (valeur2). */
    public static List<Point> meilleuresVentes(Periode.Intervalle p, Integer idMagasin, int combien) throws SQLException {
        return Sql.lister("SELECT pr.NOM_PRODUIT, SUM(l.QUANTITE), SUM(l.QUANTITE * l.PRIX_UNITAIRE_HT)"
                        + " FROM COMMANDE c JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE"
                        + " JOIN VARIANT v ON v.ID_VARIANT = l.ID_VARIANT JOIN PRODUIT pr ON pr.ID_PRODUIT = v.ID_PRODUIT"
                        + " WHERE" + VENTES_VALIDES + filtreMagasin(idMagasin)
                        + " GROUP BY pr.ID_PRODUIT, pr.NOM_PRODUIT ORDER BY 2 DESC, 3 DESC LIMIT " + Math.max(1, combien),
                rs -> new Point(rs.getString(1), rs.getDouble(2), rs.getDouble(3)), params(p, idMagasin));
    }

    /** « Ce qui dort en rayon » : produits en vente qui ne se sont pas vendus sur la période. */
    public static List<String> produitsSansVente(Periode.Intervalle p, Integer idMagasin, int combien)
            throws SQLException {
        return Sql.lister("SELECT pr.NOM_PRODUIT FROM PRODUIT pr WHERE pr.ACTIF_PRODUIT = 1 AND NOT EXISTS ("
                        + " SELECT 1 FROM COMMANDE c JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE"
                        + " JOIN VARIANT v ON v.ID_VARIANT = l.ID_VARIANT"
                        + " WHERE v.ID_PRODUIT = pr.ID_PRODUIT AND" + VENTES_VALIDES + filtreMagasin(idMagasin) + ")"
                        + " ORDER BY pr.NOM_PRODUIT LIMIT " + Math.max(1, combien),
                rs -> rs.getString(1), params(p, idMagasin));
    }

    // ------------------------------------------------------------------ EF-D-06 par magasin

    /** CA (valeur) et marge (valeur2) de chaque magasin, pour les comparer. */
    public static List<Point> parMagasin(Periode.Intervalle p) throws SQLException {
        return Sql.lister("SELECT m.NOM_MAGASIN,"
                        + " COALESCE(SUM(CASE WHEN" + VENTES_VALIDES + " THEN l.QUANTITE * l.PRIX_UNITAIRE_HT END), 0),"
                        + " COALESCE(SUM(CASE WHEN" + VENTES_VALIDES
                        + " THEN l.QUANTITE * (l.PRIX_UNITAIRE_HT - l.PRIX_ACHAT_UNITAIRE) END), 0)"
                        + " FROM MAGASIN m LEFT JOIN COMMANDE c ON c.ID_MAGASIN = m.ID_MAGASIN"
                        + " LEFT JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE"
                        + " GROUP BY m.ID_MAGASIN, m.NOM_MAGASIN ORDER BY 2 DESC",
                rs -> new Point(rs.getString(1), rs.getDouble(2), rs.getDouble(3)),
                p.debut, p.fin, p.debut, p.fin);
    }

    /** Ajoute une valeur à la fin d'un tableau de paramètres. */
    private static Object[] concat(Object[] debut, Object fin) {
        Object[] tout = new Object[debut.length + 1];
        System.arraycopy(debut, 0, tout, 0, debut.length);
        tout[debut.length] = fin;
        return tout;
    }
}
