package fr.sio.sporteo.model;

/** Un produit du catalogue. La description n'est remplie que pour la fiche produit. */
public class Produit {

    private final int id;
    private final String nom;
    private final String marque;
    private final double prix;
    private final String description;

    public Produit(int id, String nom, String marque, double prix, String description) {
        this.id = id;
        this.nom = nom;
        this.marque = marque;
        this.prix = prix;
        this.description = description;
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

    public double getPrix() {
        return prix;
    }

    public String getDescription() {
        return description;
    }
}
