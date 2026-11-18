package fr.sio.sporteo.model;

/** Une combinaison taille/couleur d'un produit (table VARIANT). Le stock n'est PAS stocké ici. */
public class Variante {

    private final int id;
    private final String taille;
    private final String couleur;

    public Variante(int id, String taille, String couleur) {
        this.id = id;
        this.taille = taille;
        this.couleur = couleur;
    }

    public int getId() {
        return id;
    }

    public String getTaille() {
        return taille;
    }

    public String getCouleur() {
        return couleur;
    }
}
