package fr.sio.sporteo.model;

import java.sql.Timestamp;

/** Une commande (table COMMANDE) avec ses totaux calculés depuis LIGNE_COMMANDE. */
public class Commande {
    public final int id;
    public final Timestamp date;
    public final StatutCommande statut;
    public final String modePaiement;   // CB, ESPECES ou null
    public final int idMagasin;
    public final String nomMagasin;
    public final Integer idClient;      // null = client de passage
    public final String nomClient;
    public final String nomVendeur;     // null = commande passée en ligne par le client
    public final double total;          // TTC : ce que le client paie
    public final double totalHt;
    public final int nbArticles;

    public Commande(int id, Timestamp date, StatutCommande statut, String modePaiement, int idMagasin,
                    String nomMagasin, Integer idClient, String nomClient, String nomVendeur,
                    double total, double totalHt, int nbArticles) {
        this.id = id;
        this.date = date;
        this.statut = statut;
        this.modePaiement = modePaiement;
        this.idMagasin = idMagasin;
        this.nomMagasin = nomMagasin;
        this.idClient = idClient;
        this.nomClient = nomClient;
        this.nomVendeur = nomVendeur;
        this.total = total;
        this.totalHt = totalHt;
        this.nbArticles = nbArticles;
    }

    /** Montant de TVA compris dans le total (sur le HT arrondi au centime, pour que HT + TVA = total affiché). */
    public double tva() {
        return Math.round((total - Math.round(totalHt * 100) / 100.0) * 100) / 100.0;
    }
}
