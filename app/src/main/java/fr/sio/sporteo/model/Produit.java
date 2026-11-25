package fr.sio.sporteo.model;

/** Un produit du catalogue, avec ce qu'il faut pour sa carte : rayon, stock total et note des clients. */
public class Produit {

    private final int id;
    private final String nom;
    private final String marque;
    private final double prix;
    private final String description;
    private final String univers;
    private final String categorie;
    private final int stockTotal;
    private final double note;
    private final int nbAvis;

    public Produit(int id, String nom, String marque, double prix, String description, String univers,
                   String categorie, int stockTotal, double note, int nbAvis) {
        this.id = id;
        this.nom = nom;
        this.marque = marque;
        this.prix = prix;
        this.description = description;
        this.univers = univers;
        this.categorie = categorie;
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

    public double getPrix() {
        return prix;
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
