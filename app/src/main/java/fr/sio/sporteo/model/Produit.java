package fr.sio.sporteo.model;

/**
 * Un produit du catalogue, avec ce qu'il faut pour sa carte : rayon, photo, prix TTC (et HT), stock et note.
 * Le prix affiché au client est le TTC, calculé par MySQL à partir du prix HT et du taux de TVA.
 */
public class Produit {

    private final int id;
    private final String nom;
    private final String marque;
    private final double prixTtc;
    private final double prixHt;
    private final double tauxTva;
    private final String description;
    private final String univers;
    private final String categorie;
    private final String sousCategorie;
    private final String publicCible;
    private final String image;
    private final String credit;
    private final int stockTotal;
    private final double note;
    private final int nbAvis;

    public Produit(int id, String nom, String marque, double prixTtc, double prixHt, double tauxTva,
                   String description, String univers, String categorie, String sousCategorie, String publicCible,
                   String image, String credit, int stockTotal, double note, int nbAvis) {
        this.id = id;
        this.nom = nom;
        this.marque = marque;
        this.prixTtc = prixTtc;
        this.prixHt = prixHt;
        this.tauxTva = tauxTva;
        this.description = description;
        this.univers = univers;
        this.categorie = categorie;
        this.sousCategorie = sousCategorie;
        this.publicCible = publicCible;
        this.image = image;
        this.credit = credit;
        this.stockTotal = stockTotal;
        this.note = note;
        this.nbAvis = nbAvis;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getMarque() {
        return marque;
    }

    /** Prix payé par le client, TVA comprise. */
    public double getPrix() {
        return prixTtc;
    }

    public double getPrixHt() {
        return prixHt;
    }

    /** Taux de TVA en %, par exemple 20. */
    public double getTauxTva() {
        return tauxTva;
    }

    /**
     * Montant de la TVA compris dans le prix TTC, calculé sur le HT arrondi au centime : l'écran affiche
     * « 133,33 € HT + 26,66 € de TVA » et la somme retombe bien sur 159,99 € (le HT est gardé à 4 décimales).
     */
    public double getMontantTva() {
        return Math.round((prixTtc - Math.round(prixHt * 100) / 100.0) * 100) / 100.0;
    }

    public String getDescription() {
        return description;
    }

    public String getUnivers() {
        return univers;
    }

    public String getCategorie() {
        return categorie;
    }

    /** Le rayon le plus précis : « Casques VTT ». */
    public String getSousCategorie() {
        return sousCategorie;
    }

    /** Homme, Femme, Enfant ou Mixte. */
    public String getPublic() {
        return publicCible;
    }

    /** Adresse de la photo, ou null (l'appli dessine alors une illustration). */
    public String getImage() {
        return image;
    }

    /** Auteur et licence de la photo, à afficher avec elle. */
    public String getCredit() {
        return credit;
    }

    /** Total de toutes les tailles et couleurs, dans tous les magasins. */
    public int getStockTotal() {
        return stockTotal;
    }

    /** Plus rien nulle part : le client le voit sur la carte et ne peut pas l'ajouter au panier. */
    public boolean enRupture() {
        return stockTotal <= 0;
    }

    /** Moyenne des notes de 1 à 5, ou 0 sans avis. */
    public double getNote() {
        return note;
    }

    public int getNbAvis() {
        return nbAvis;
    }
}
