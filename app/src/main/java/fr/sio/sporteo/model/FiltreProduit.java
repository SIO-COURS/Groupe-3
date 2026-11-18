package fr.sio.sporteo.model;

/**
 * Critères de la liste de produits (EF-C-03, EF-C-04). Un champ à null (ou false) = critère ignoré.
 * Pour ajouter un filtre : ajouter un champ ici, puis une ligne dans CatalogueDao.listerProduits.
 */
public class FiltreProduit {
    public Integer idCategorie;
    public String texte;                 // recherche sur le nom (LIKE %texte%)
    public Integer idMarque;
    public Double prixMax;
    public String taille;                // ex. « 42 » : au moins une variante dans cette taille
    public String couleur;               // ex. « Noir »
    public boolean disponibleSeulement;  // la variante voulue est en stock dans au moins un magasin
}
