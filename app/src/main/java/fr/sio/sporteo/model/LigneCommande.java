package fr.sio.sporteo.model;

/** Un article d'une commande (table LIGNE_COMMANDE), au prix du jour de la vente. */
public class LigneCommande {
    public final int idVariante;
    public final int idProduit;
    public final String nomProduit;
    public final String taille;
    public final String couleur;
    public final int quantite;
    public final double prixUnitaire;

    public LigneCommande(int idVariante, int idProduit, String nomProduit, String taille,
                         String couleur, int quantite, double prixUnitaire) {
        this.idVariante = idVariante;
        this.idProduit = idProduit;
        this.nomProduit = nomProduit;
        this.taille = taille;
        this.couleur = couleur;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
    }

    public double total() {
        return quantite * prixUnitaire;
    }
}
