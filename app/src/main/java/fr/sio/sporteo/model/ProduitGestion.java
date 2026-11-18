package fr.sio.sporteo.model;

/** Un produit tel que le gère un responsable (EF-V-09) : avec prix d'achat et statut actif. */
public class ProduitGestion {
    public final int id;
    public final String nom;
    public final int idCategorie;
    public final String categorie;     // « Running › Chaussures de running »
    public final Integer idMarque;
    public final String marque;
    public final double prixVente;
    public final double prixAchat;
    public final String description;
    public final boolean actif;

    public ProduitGestion(int id, String nom, int idCategorie, String categorie, Integer idMarque,
                          String marque, double prixVente, double prixAchat, String description,
                          boolean actif) {
        this.id = id;
        this.nom = nom;
        this.idCategorie = idCategorie;
        this.categorie = categorie;
        this.idMarque = idMarque;
        this.marque = marque;
        this.prixVente = prixVente;
        this.prixAchat = prixAchat;
        this.description = description;
        this.actif = actif;
    }
}
