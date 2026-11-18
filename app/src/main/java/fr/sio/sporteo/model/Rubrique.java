package fr.sio.sporteo.model;

/** Un élément de liste simple (identifiant + libellé) : univers, catégorie ou marque. */
public class Rubrique {

    private final int id;
    private final String nom;

    public Rubrique(int id, String nom) {
        this.id = id;
        this.nom = nom;
    }

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }
}
