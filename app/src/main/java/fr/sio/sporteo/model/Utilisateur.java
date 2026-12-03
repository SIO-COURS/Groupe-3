package fr.sio.sporteo.model;

import java.sql.Date;
import java.sql.Timestamp;

/** La personne connectée (table UTILISATEUR, + CLIENT ou EMPLOYE selon son rôle). */
public class Utilisateur {
    public final int id;
    public final Role role;
    public final String email;
    public final String nom;
    public final String prenom;
    public final String telephone;
    public final String adresse;
    public final String codePostal;
    public final String ville;
    /** Magasin de l'employé : il n'a accès qu'à celui-là. null pour un client ou pour la direction. */
    public final Integer idMagasin;
    /** Magasin préféré du client (retrait des commandes, stock affiché en premier). null pour un employé. */
    public final Integer idMagasinPrefere;
    public final Date anniversaire;
    public final Timestamp inscription;

    public Utilisateur(int id, Role role, String email, String nom, String prenom, String telephone,
                       String adresse, String codePostal, String ville, Integer idMagasin,
                       Integer idMagasinPrefere, Date anniversaire, Timestamp inscription) {
        this.id = id;
        this.role = role;
        this.email = email;
        this.nom = nom;
        this.prenom = prenom;
        this.telephone = telephone;
        this.adresse = adresse;
        this.codePostal = codePostal;
        this.ville = ville;
        this.idMagasin = idMagasin;
        this.idMagasinPrefere = idMagasinPrefere;
        this.anniversaire = anniversaire;
        this.inscription = inscription;
    }

    /** « Prénom Nom ». */
    public String nomComplet() {
        return prenom + " " + nom;
    }
}
