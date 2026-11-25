package fr.sio.sporteo.model;

/**
 * Une combinaison taille/couleur d'un produit (table VARIANT), avec son stock total au moment de la lecture.
 * Ce total sert seulement à griser les choix en rupture : le stock exact par magasin est relu au clic.
 */
public class Variante {

    private final int id;
    private final String taille;
    private final String couleur;
    private final int stockTotal;

    public Variante(int id, String taille, String couleur, int stockTotal) {
        this.id = id;
        this.taille = taille;
        this.couleur = couleur;
        this.stockTotal = stockTotal;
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

    /** Plus aucun article dans aucun magasin. */
    public boolean enRupture() {
        return stockTotal <= 0;
    }
}
