package fr.sio.sporteo.model;

/** Une valeur d'un graphique : un libellé (« Mars », « Running ») et une ou deux valeurs. */
public class Point {
    public final String libelle;
    public final double valeur;
    public final double valeur2;   // 2e série (ex. la marge à côté du CA), 0 si inutile

    public Point(String libelle, double valeur, double valeur2) {
        this.libelle = libelle;
        this.valeur = valeur;
        this.valeur2 = valeur2;
    }

    public Point(String libelle, double valeur) {
        this(libelle, valeur, 0);
    }
}
