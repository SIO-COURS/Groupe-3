package fr.sio.sporteo.model;

/** Un élément de liste simple : univers, catégorie, sous-catégorie, marque ou magasin. */
public class Rubrique {

    private final int id;
    private final String nom;
    private final int nbProduits;
    private final String image;

    public Rubrique(int id, String nom) {
        this(id, nom, 0, null);
    }

    public Rubrique(int id, String nom, int nbProduits) {
        this(id, nom, nbProduits, null);
    }

    public Rubrique(int id, String nom, int nbProduits, String image) {
        this.id = id;
        this.nom = nom;
        this.nbProduits = nbProduits;
        this.image = image;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    /** Nombre de produits en vente dans ce rayon (0 pour une marque ou un magasin). */
    public int getNbProduits() {
        return nbProduits;
    }

    /** Photo du rayon (celle de l'univers, ou d'un de ses produits), ou null. */
    public String getImage() {
        return image;
    }
}
