package fr.sio.sporteo.model;

/** Une ligne du panier (table LIGNE_PANIER) : une variante et sa quantité. */
public class LignePanier {
    public final int idVariante;
    public final int idProduit;
    public final String nomProduit;
    public final String taille;
    public final String couleur;
    public final double prix;
    public final int quantite;

    public LignePanier(int idVariante, int idProduit, String nomProduit, String taille,
                       String couleur, double prix, int quantite) {
        this.idVariante = idVariante;
        this.idProduit = idProduit;
        this.nomProduit = nomProduit;
        this.taille = taille;
        this.couleur = couleur;
        this.prix = prix;
        this.quantite = quantite;
    }

    public double total() {
        return prix * quantite;
    }
}
