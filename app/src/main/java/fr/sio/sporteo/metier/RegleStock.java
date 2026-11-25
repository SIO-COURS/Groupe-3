package fr.sio.sporteo.metier;

/**
 * Règles de calcul du stock, séparées des écrans pour pouvoir les tester facilement.
 */
public final class RegleStock {

    private RegleStock() {
    }

    /**
     * Inventaire : le vendeur compte les articles en rayon.
     * Le mouvement enregistré est la différence « compté - ce que la base croyait avoir ».
     * Exemple : la base dit 5, on en compte 3 -> mouvement de -2 (2 articles manquent).
     */
    public static int mouvementInventaire(int quantiteComptee, int quantiteEnBase) {
        return quantiteComptee - quantiteEnBase;
    }

    /** La nouvelle quantité serait-elle négative ? (on refuse : « Stock insuffisant »). */
    public static boolean rendraitNegatif(int quantiteActuelle, int mouvement) {
        return quantiteActuelle + mouvement < 0;
    }

    /**
     * Peut-on avoir « voulu » articles dans le panier ? Une commande se retire dans UN magasin :
     * « disponible » est donc le plus grand stock trouvé dans un seul magasin.
     *
     * @return null si c'est possible, sinon la raison à montrer au client
     */
    public static String refusPanier(int disponible, int voulu) {
        if (disponible <= 0) {
            return "Rupture de stock : cet article ne peut pas être ajouté au panier";
        }
        if (voulu > disponible) {
            return "Stock insuffisant : " + disponible + " article" + (disponible > 1 ? "s" : "") + " au maximum";
        }
        return null;
    }

    /** Taux de rupture en % : part des lignes de stock à zéro. 0 si aucune ligne. */
    public static double tauxRupture(int lignesARupture, int lignesTotal) {
        return lignesTotal == 0 ? 0 : 100.0 * lignesARupture / lignesTotal;
    }
}
