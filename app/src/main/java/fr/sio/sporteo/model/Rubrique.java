package fr.sio.sporteo.model;

/** Un élément de liste simple : univers, catégorie, marque ou magasin. */
public class Rubrique {

    private final int id;
    private final String nom;
    private final int nbProduits;

    public Rubrique(int id, String nom) {
        this(id, nom, 0);
    }

    public Rubrique(int id, String nom, int nbProduits) {
        this.id = id;
        this.nom = nom;
        this.nbProduits = nbProduits;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    /** Nombre de produits en vente dans cet univers ou cette catégorie (0 pour une marque ou un magasin). */
    public int getNbProduits() {
        return nbProduits;
    }
}
