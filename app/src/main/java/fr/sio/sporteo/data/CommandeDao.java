package fr.sio.sporteo.data;

import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.model.LigneCommande;
import fr.sio.sporteo.model.LignePanier;
import fr.sio.sporteo.model.StatutCommande;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Commandes et ventes (EF-C-09 à 11, EF-V-05 à 07).
 *
 * Règle d'or (ENF-01, « zéro survente ») : on retire le stock avec
 *     UPDATE STOCK SET QUANTITE = QUANTITE - n WHERE ... AND QUANTITE >= n
 * Si deux clients achètent le dernier article en même temps, MySQL traite les deux UPDATE
 * l'un après l'autre : le premier réussit, le second ne trouve plus « QUANTITE >= n » et touche
 * 0 ligne -> on annule toute sa commande et on lui dit « stock insuffisant ».
 *
 * Prix : chaque ligne garde le prix HT et le taux de TVA du jour de la vente ; le TTC est calculé par MySQL.
 */
public final class CommandeDao {

    /** Paiement simulé : aucune banque n'est contactée (hors périmètre du cahier des charges). */
    public static final String PAIEMENT_CB = "CB";
    public static final String PAIEMENT_ESPECES = "ESPECES";

    private static final String SELECT_COMMANDE =
            "SELECT c.ID_COMMANDE, c.DATE_COMMANDE, c.STATUT, c.MODE_PAIEMENT, c.ID_MAGASIN, m.NOM_MAGASIN,"
            + " c.ID_CLIENT, CONCAT(uc.PRENOM_UTILISATEUR, ' ', uc.NOM_UTILISATEUR),"
            + " CONCAT(uv.PRENOM_UTILISATEUR, ' ', uv.NOM_UTILISATEUR),"
            + " COALESCE(SUM(l.QUANTITE * l.PRIX_UNITAIRE_TTC), 0), COALESCE(SUM(l.QUANTITE * l.PRIX_UNITAIRE_HT), 0),"
            + " COALESCE(SUM(l.QUANTITE), 0)"
            + " FROM COMMANDE c"
            + " JOIN MAGASIN m ON m.ID_MAGASIN = c.ID_MAGASIN"
            + " LEFT JOIN UTILISATEUR uc ON uc.ID_UTILISATEUR = c.ID_CLIENT"
            + " LEFT JOIN UTILISATEUR uv ON uv.ID_UTILISATEUR = c.ID_VENDEUR"
            + " LEFT JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE ";

    private CommandeDao() {
    }

    /** Une ligne SQL -> une Commande ; le client est NULL pour un client de passage en caisse. */
    private static Commande commande(java.sql.ResultSet rs) throws SQLException {
        int idClient = rs.getInt(7);
        Integer client = rs.wasNull() ? null : idClient;
        return new Commande(rs.getInt(1), rs.getTimestamp(2), StatutCommande.depuis(rs.getString(3)),
                rs.getString(4), rs.getInt(5), rs.getString(6), client, rs.getString(8), rs.getString(9),
                rs.getDouble(10), rs.getDouble(11), rs.getInt(12));
    }

    // ------------------------------------------------------------------ lecture

    /** Historique d'achats d'un client (EF-C-11), du plus récent au plus ancien. */
    public static List<Commande> listerCommandesClient(int idClient) throws SQLException {
        return Sql.lister(SELECT_COMMANDE + "WHERE c.ID_CLIENT = ? GROUP BY c.ID_COMMANDE"
                + " ORDER BY c.DATE_COMMANDE DESC, c.ID_COMMANDE DESC", CommandeDao::commande, idClient);
    }

    /** Les achats d'un client dans UN magasin (ce que voit le vendeur de ce magasin). */
    public static List<Commande> listerCommandesClient(int idClient, Integer idMagasin) throws SQLException {
        return Sql.lister(SELECT_COMMANDE + "WHERE c.ID_CLIENT = ? AND (? IS NULL OR c.ID_MAGASIN = ?)"
                        + " GROUP BY c.ID_COMMANDE ORDER BY c.DATE_COMMANDE DESC, c.ID_COMMANDE DESC",
                CommandeDao::commande, idClient, idMagasin, idMagasin);
    }

    /**
     * Commandes d'un magasin (EF-V-05/06), dans l'ordre chronologique choisi,
     * filtrées par statut si statut != null.
     */
    public static List<Commande> listerCommandesMagasin(int idMagasin, StatutCommande statut, boolean recentesDabord)
            throws SQLException {
        String sens = recentesDabord ? " DESC" : "";
        return Sql.lister(SELECT_COMMANDE + "WHERE c.ID_MAGASIN = ? AND (? IS NULL OR c.STATUT = ?)"
                        + " GROUP BY c.ID_COMMANDE ORDER BY c.DATE_COMMANDE" + sens + ", c.ID_COMMANDE" + sens,
                CommandeDao::commande, idMagasin, statut == null ? null : statut.name(),
                statut == null ? null : statut.name());
    }

    /** Commandes d'un magasin, les plus récentes d'abord. */
    public static List<Commande> listerCommandesMagasin(int idMagasin, StatutCommande statut) throws SQLException {
        return listerCommandesMagasin(idMagasin, statut, true);
    }

    public static Commande getCommande(int idCommande) throws SQLException {
        return Sql.premier(SELECT_COMMANDE + "WHERE c.ID_COMMANDE = ? GROUP BY c.ID_COMMANDE",
                CommandeDao::commande, idCommande);
    }

    /** Les articles d'une commande, au prix payé ce jour-là (pas au prix actuel du produit). */
    public static List<LigneCommande> listerLignes(int idCommande) throws SQLException {
        return Sql.lister("SELECT l.ID_VARIANT, p.ID_PRODUIT, p.NOM_PRODUIT, v.TAILLE, v.COULEUR, l.QUANTITE,"
                        + " l.PRIX_UNITAIRE_TTC, un.NOM_UNIVERS, sc.NOM_SOUS_CATEGORIE, p.IMAGE_PRODUIT"
                        + " FROM LIGNE_COMMANDE l JOIN VARIANT v ON v.ID_VARIANT = l.ID_VARIANT"
                        + " JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT" + CatalogueDao.RAYONS
                        + " WHERE l.ID_COMMANDE = ? ORDER BY p.NOM_PRODUIT",
                rs -> new LigneCommande(rs.getInt(1), rs.getInt(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getInt(6), rs.getDouble(7), rs.getString(8), rs.getString(9),
                        rs.getString(10)), idCommande);
    }

    // ------------------------------------------------------------------ commande en ligne (client)

    /**
     * Le client paie son panier (paiement simulé par carte) et retire ses articles dans le magasin choisi.
     * Tout ou rien : stock retiré + commande + lignes + historique + panier vidé.
     * Renvoie le numéro de la commande créée.
     */
    public static int passerCommandeClient(int idClient, int idMagasin) throws SQLException {
        return BaseDeDonnees.enTransaction(c -> passerCommandeClient(c, idClient, idMagasin));
    }

    static int passerCommandeClient(Connection c, int idClient, int idMagasin) throws SQLException {
        List<LignePanier> panier = PanierDao.lister(c, idClient);
        if (panier.isEmpty()) {
            throw new SQLException("Votre panier est vide");
        }
        int idCommande = Sql.inserer(c, "INSERT INTO COMMANDE (ID_CLIENT, ID_VENDEUR, ID_MAGASIN, STATUT, MODE_PAIEMENT)"
                + " VALUES (?, NULL, ?, 'PAYEE', ?)", idClient, idMagasin, PAIEMENT_CB);
        for (LignePanier ligne : panier) {
            vendre(c, idCommande, idMagasin, ligne, null, "Commande n°" + idCommande + " en ligne");
        }
        Sql.executer(c, "DELETE FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ?", idClient);
        return idCommande;
    }

    // ------------------------------------------------------------------ vente en magasin (vendeur)

    /**
     * Le vendeur enregistre une vente aux côtés du client (EF-V-05, EF-V-07).
     *
     * @param idClient      null = client de passage (sans compte)
     * @param articles      les articles choisis (variante + quantité)
     * @param modePaiement  CB ou ESPECES (encaissement simulé)
     * @param remiseImmediate true = le client repart avec (TERMINEE) ; false = à préparer (PAYEE)
     */
    public static int creerVenteMagasin(int idVendeur, int idMagasin, Integer idClient, List<LignePanier> articles,
                                        String modePaiement, boolean remiseImmediate) throws SQLException {
        return BaseDeDonnees.enTransaction(c ->
                creerVenteMagasin(c, idVendeur, idMagasin, idClient, articles, modePaiement, remiseImmediate));
    }

    static int creerVenteMagasin(Connection c, int idVendeur, int idMagasin, Integer idClient,
                                 List<LignePanier> articles, String modePaiement, boolean remiseImmediate)
            throws SQLException {
        if (articles.isEmpty()) {
            throw new SQLException("Ajoutez au moins un article");
        }
        if (!PAIEMENT_CB.equals(modePaiement) && !PAIEMENT_ESPECES.equals(modePaiement)) {
            throw new SQLException("Mode de paiement inconnu : " + modePaiement);
        }
        String statut = remiseImmediate ? StatutCommande.TERMINEE.name() : StatutCommande.PAYEE.name();
        int idCommande = Sql.inserer(c, "INSERT INTO COMMANDE (ID_CLIENT, ID_VENDEUR, ID_MAGASIN, STATUT, MODE_PAIEMENT)"
                + " VALUES (?, ?, ?, ?, ?)", idClient, idVendeur, idMagasin, statut, modePaiement);
        for (LignePanier article : articles) {
            vendre(c, idCommande, idMagasin, article, idVendeur, "Commande n°" + idCommande);
        }
        return idCommande;
    }

    /**
     * Une ligne vendue : retire le stock (sans jamais passer sous 0), enregistre la ligne au prix
     * du jour (prix HT, taux de TVA ET prix d'achat, pour calculer la marge exacte) et l'historique.
     */
    private static void vendre(Connection c, int idCommande, int idMagasin, LignePanier article,
                               Integer idEmploye, String commentaire) throws SQLException {
        if (article.quantite <= 0) {
            throw new SQLException("Quantité invalide pour « " + article.nomProduit + " »");
        }
        StockDao.retirerOuRefuser(c, idMagasin, article.idVariante, article.quantite,
                article.nomProduit + " · " + article.taille + " · " + article.couleur);
        // Prix relus en base (et non pris à l'écran) : le client paie le prix réel du moment.
        int lignes = Sql.executer(c, "INSERT INTO LIGNE_COMMANDE (ID_COMMANDE, ID_VARIANT, QUANTITE, PRIX_UNITAIRE_HT,"
                        + " TAUX_TVA, PRIX_ACHAT_UNITAIRE) SELECT ?, v.ID_VARIANT, ?, p.PRIX_VENTE_HT, p.TAUX_TVA,"
                        + " p.PRIX_ACHAT_HT FROM VARIANT v JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT"
                        + " WHERE v.ID_VARIANT = ? AND p.ACTIF_PRODUIT = 1",
                idCommande, article.quantite, article.idVariante);
        if (lignes != 1) {
            throw new SQLException("« " + article.nomProduit + " » n'est plus en vente");
        }
        StockDao.journaliser(c, idMagasin, article.idVariante, idEmploye, "VENTE", -article.quantite, commentaire);
    }

    // ------------------------------------------------------------------ statut (vendeur)

    /**
     * Fait avancer une commande d'une étape (EF-V-06), en respectant le chemin autorisé
     * (voir StatutCommande). Une annulation remet les articles en stock.
     *
     * @param modePaiement utilisé seulement pour encaisser une commande EN_ATTENTE (sinon null)
     */
    public static void changerStatut(int idCommande, StatutCommande nouveau, int idEmploye, String modePaiement)
            throws SQLException {
        BaseDeDonnees.enTransaction(c -> {
            changerStatut(c, idCommande, nouveau, idEmploye, modePaiement);
            return null;
        });
    }

    static void changerStatut(Connection c, int idCommande, StatutCommande nouveau, int idEmploye,
                              String modePaiement) throws SQLException {
        // FOR UPDATE : personne d'autre ne peut modifier cette commande tant que nous n'avons pas fini.
        Object[] actuelle = Sql.premier(c, "SELECT STATUT, ID_MAGASIN FROM COMMANDE WHERE ID_COMMANDE = ? FOR UPDATE",
                rs -> new Object[]{rs.getString(1), rs.getInt(2)}, idCommande);
        if (actuelle == null) {
            throw new SQLException("Commande n°" + idCommande + " introuvable");
        }
        StatutCommande statut = StatutCommande.depuis((String) actuelle[0]);
        if (!statut.peutPasserA(nouveau)) {
            throw new SQLException("Impossible de passer de « " + statut.libelle + " » à « " + nouveau.libelle + " »");
        }
        if (statut == StatutCommande.EN_ATTENTE && nouveau == StatutCommande.PAYEE && modePaiement == null) {
            throw new SQLException("Choisissez le mode de paiement pour encaisser");
        }
        if (nouveau == StatutCommande.ANNULEE) {
            int idMagasin = (Integer) actuelle[1];
            for (LigneCommande ligne : Sql.lister(c, "SELECT ID_VARIANT, QUANTITE FROM LIGNE_COMMANDE WHERE ID_COMMANDE = ?",
                    rs -> new LigneCommande(rs.getInt(1), 0, "", "", "", rs.getInt(2), 0), idCommande)) {
                StockDao.remettre(c, idMagasin, ligne.idVariante, ligne.quantite);
                StockDao.journaliser(c, idMagasin, ligne.idVariante, idEmploye, "ANNULATION", ligne.quantite,
                        "Annulation commande n°" + idCommande);
            }
        }
        Sql.executer(c, "UPDATE COMMANDE SET STATUT = ?, MODE_PAIEMENT = COALESCE(?, MODE_PAIEMENT)"
                + " WHERE ID_COMMANDE = ?", nouveau.name(), modePaiement, idCommande);
    }
}
