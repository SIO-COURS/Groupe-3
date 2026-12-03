package fr.sio.sporteo.model;

import java.sql.Timestamp;

/**
 * Ce que le vendeur voit d'un client (EF-V-08) : son numéro, ses coordonnées et ses habitudes.
 * Volontairement sans montant : le vendeur n'a pas à connaître ce que dépense chaque client.
 */
public class ClientResume {
    public final int id;
    public final String nom;
    public final String prenom;
    public final String email;
    public final String telephone;
    public final String adresse;
    public final String codePostal;
    public final String ville;
    public final Integer idMagasinPrefere;
    public final String magasinPrefere;
    public final Timestamp inscription;
    public final int nbCommandes;
    public final Timestamp derniereCommande;   // null = jamais commandé

    public ClientResume(int id, String nom, String prenom, String email, String telephone, String adresse,
                        String codePostal, String ville, Integer idMagasinPrefere, String magasinPrefere,
                        Timestamp inscription, int nbCommandes, Timestamp derniereCommande) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.telephone = telephone;
        this.adresse = adresse;
        this.codePostal = codePostal;
        this.ville = ville;
        this.idMagasinPrefere = idMagasinPrefere;
        this.magasinPrefere = magasinPrefere;
        this.inscription = inscription;
        this.nbCommandes = nbCommandes;
        this.derniereCommande = derniereCommande;
    }

    /** « Prénom Nom ». */
    public String nomComplet() {
        return prenom + " " + nom;
    }
}
