package fr.sio.sporteo.model;

/** Le stock d'une variante dans un magasin (tables STOCK + VARIANT + PRODUIT). */
public class LigneStock {
    public final int idMagasin;
    public final int idVariante;
    public final int idProduit;
    public final String nomProduit;
    public final String taille;
    public final String couleur;
    public final int quantite;
    public final int seuilAlerte;

    public LigneStock(int idMagasin, int idVariante, int idProduit, String nomProduit, String taille,
                      String couleur, int quantite, int seuilAlerte) {
        this.idMagasin = idMagasin;
        this.idVariante = idVariante;
        this.idProduit = idProduit;
        this.nomProduit = nomProduit;
        this.taille = taille;
        this.couleur = couleur;
        this.quantite = quantite;
        this.seuilAlerte = seuilAlerte;
    }

    /** Plus aucun article dans ce magasin. */
    public boolean enRupture() {
        return quantite == 0;
    }

    /** « En tension » = il en reste au plus le seuil d'alerte : il faut prévoir un réassort (EF-V-04). */
    public boolean enTension() {
        return quantite <= seuilAlerte;
    }
}
