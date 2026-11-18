package fr.sio.sporteo.model;

import java.sql.Timestamp;

/** Un avis client sur un produit (table AVIS) : note de 1 à 5 et commentaire. */
public class Avis {
    public final int note;
    public final String commentaire;
    public final Timestamp date;
    public final String auteur;      // prénom + initiale du nom (respect de la vie privée)
    public final int idUtilisateur;

    public Avis(int note, String commentaire, Timestamp date, String auteur, int idUtilisateur) {
        this.note = note;
        this.commentaire = commentaire;
        this.date = date;
        this.auteur = auteur;
        this.idUtilisateur = idUtilisateur;
    }
}
