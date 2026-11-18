package fr.sio.sporteo.model;

/** La personne connectée (table UTILISATEUR, + EMPLOYE pour le magasin d'un employé). */
public class Utilisateur {
    public final int id;
    public final Role role;
    public final String email;
    public final String nom;
    public final String prenom;
    public final String adresse;
    public final String codePostal;
    /** Magasin de l'employé ; null pour un client ou pour la direction. */
    public final Integer idMagasin;

    public Utilisateur(int id, Role role, String email, String nom, String prenom,
                       String adresse, String codePostal, Integer idMagasin) {
        this.id = id;
        this.role = role;
        this.email = email;
        this.nom = nom;
        this.prenom = prenom;
        this.adresse = adresse;
        this.codePostal = codePostal;
        this.idMagasin = idMagasin;
    }

    public String nomComplet() {
        return prenom + " " + nom;
    }
}
