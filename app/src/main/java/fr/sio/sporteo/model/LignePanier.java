package fr.sio.sporteo.model;

/** Une ligne du panier (table LIGNE_PANIER) : une variante et sa quantité, au prix TTC. */
public class LignePanier {
    public final int idVariante;
    public final int idProduit;
    public final String nomProduit;
    public final String taille;
    public final String couleur;
    public final double prix;
    public final int quantite;
    public final String univers;
    public final String categorie;
    /** Le plus grand stock parmi les magasins : on ne peut pas en mettre plus dans le panier. */
    public final int stockMax;
    public final String image;

    public LignePanier(int idVariante, int idProduit, String nomProduit, String taille, String couleur,
                       double prix, int quantite, String univers, String categorie, int stockMax, String image) {
        this.idVariante = idVariante;
        this.idProduit = idProduit;
        this.nomProduit = nomProduit;
        this.taille = taille;
        this.couleur = couleur;
        this.prix = prix;
        this.quantite = quantite;
        this.univers = univers;
        this.categorie = categorie;
        this.stockMax = stockMax;
        this.image = image;
    }

    /** Vente en magasin : le vendeur a déjà choisi une quantité disponible dans SON magasin. */
    public LignePanier(int idVariante, int idProduit, String nomProduit, String taille,
                       String couleur, double prix, int quantite) {
        this(idVariante, idProduit, nomProduit, taille, couleur, prix, quantite, "", "", quantite, null);
    }

    /** La même ligne avec une autre quantité. */
    public LignePanier avecQuantite(int nouvelle) {
        return new LignePanier(idVariante, idProduit, nomProduit, taille, couleur, prix, nouvelle, univers, categorie,
                stockMax, image);
    }

    /** Prix de la ligne : quantité × prix unitaire TTC. */
    public double total() {
        return prix * quantite;
    }

    /** Article épuisé partout depuis son ajout au panier. */
    public boolean enRupture() {
        return stockMax <= 0;
    }
}
