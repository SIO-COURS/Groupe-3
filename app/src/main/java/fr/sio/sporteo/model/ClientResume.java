package fr.sio.sporteo.model;

import java.sql.Timestamp;

/** Ce que le vendeur voit d'un client (EF-V-08) : coordonnées et habitudes d'achat. */
public class ClientResume {
    public final int id;
    public final String nom;
    public final String prenom;
    public final String email;
    public final String codePostal;
    public final Timestamp inscription;
    public final int nbCommandes;
    public final double totalDepense;
    public final Timestamp derniereCommande;   // null = jamais commandé

    public ClientResume(int id, String nom, String prenom, String email, String codePostal,
                        Timestamp inscription, int nbCommandes, double totalDepense,
                        Timestamp derniereCommande) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.codePostal = codePostal;
        this.inscription = inscription;
        this.nbCommandes = nbCommandes;
        this.totalDepense = totalDepense;
        this.derniereCommande = derniereCommande;
    }

    public String nomComplet() {
        return prenom + " " + nom;
    }
}
