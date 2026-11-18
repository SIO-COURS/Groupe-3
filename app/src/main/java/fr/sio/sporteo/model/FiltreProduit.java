package fr.sio.sporteo.model;

/**
 * Critères de la liste de produits. Un champ à null (ou false) = critère ignoré.
 * Pour ajouter un filtre : ajouter un champ ici, puis une ligne dans CatalogueDao.listerProduits.
 */
public class FiltreProduit {

    public Integer idCategorie;
    public String texte;                 // recherche sur le nom (LIKE %texte%)
    public Integer idMarque;
    public Double prixMax;
    public boolean disponibleSeulement;  // au moins une variante en stock dans un magasin
}
