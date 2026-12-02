package fr.sio.sporteo.model;

import java.sql.Timestamp;

/** Un avis client sur un produit (table AVIS) : note de 1 à 5 et commentaire. */
public class Avis {
    public final int note;
    public final String commentaire;
    public final Timestamp date;
    public final String auteur;           // « Emma L. » : prénom + initiale (respect de la vie privée)
    public final Integer idUtilisateur;   // null = compte supprimé depuis, l'avis reste

    public Avis(int note, String commentaire, Timestamp date, String auteur, Integer idUtilisateur) {
        this.note = note;
        this.commentaire = commentaire;
        this.date = date;
        this.auteur = auteur;
        this.idUtilisateur = idUtilisateur;
    }
}
