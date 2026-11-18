package fr.sio.sporteo.model;

/** Les indicateurs clés du tableau de bord (EF-D-01) pour une période et un magasin. */
public class Indicateurs {
    public double chiffreAffaires;
    public double marge;
    public int nbCommandes;
    public int clientsActifs;        // clients différents ayant acheté sur la période
    public int clientsFideles;       // parmi eux, ceux qui avaient déjà acheté avant
    public int nouveauxClients;      // comptes clients créés sur la période
    public double tauxRupture;       // % des lignes de stock à 0 (aujourd'hui)

    /** Panier moyen = ce que dépense un client, en moyenne, par commande. */
    public double panierMoyen() {
        return nbCommandes == 0 ? 0 : chiffreAffaires / nbCommandes;
    }

    /** Taux de marge = part du chiffre d'affaires réellement gagnée. */
    public double tauxMarge() {
        return chiffreAffaires == 0 ? 0 : 100 * marge / chiffreAffaires;
    }
}
