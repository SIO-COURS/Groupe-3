package fr.sio.sporteo.model;

/** Un produit tel que le gère un responsable (EF-V-09) : prix HT, TVA, prix d'achat, statut actif. */
public class ProduitGestion {
    public final int id;
    public final String nom;
    public final int idSousCategorie;
    public final String rayon;         // « Cyclisme › Casques › Casques VTT »
    public final String univers;
    public final String sousCategorie;
    public final Integer idMarque;
    public final String marque;
    public final double prixHt;
    public final double tauxTva;
    public final double prixTtc;
    public final double prixAchat;     // HT
    public final String description;
    public final boolean actif;
    public final String publicCible;
    public final String image;

    public ProduitGestion(int id, String nom, int idSousCategorie, String rayon, String univers,
                          String sousCategorie, Integer idMarque, String marque, double prixHt, double tauxTva,
                          double prixTtc, double prixAchat, String description, boolean actif,
                          String publicCible, String image) {
        this.id = id;
        this.nom = nom;
        this.idSousCategorie = idSousCategorie;
        this.rayon = rayon;
        this.univers = univers;
        this.sousCategorie = sousCategorie;
        this.idMarque = idMarque;
        this.marque = marque;
        this.prixHt = prixHt;
        this.tauxTva = tauxTva;
        this.prixTtc = prixTtc;
        this.prixAchat = prixAchat;
        this.description = description;
        this.actif = actif;
        this.publicCible = publicCible;
        this.image = image;
    }

    /** Marge par article, hors taxes : prix de vente HT - prix d'achat HT. */
    public double marge() {
        return prixHt - prixAchat;
    }
}
