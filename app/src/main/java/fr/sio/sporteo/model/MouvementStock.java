package fr.sio.sporteo.model;

import java.sql.Timestamp;

/** Une ligne de l'historique du stock (table MOUVEMENT_STOCK). */
public class MouvementStock {
    public final Timestamp date;
    public final String type;          // REASSORT, INVENTAIRE, AJUSTEMENT, VENTE, ANNULATION
    public final int quantite;         // +5 = entrée, -1 = sortie
    public final String commentaire;
    public final String employe;       // null = mouvement automatique (vente en ligne)

    public MouvementStock(Timestamp date, String type, int quantite, String commentaire, String employe) {
        this.date = date;
        this.type = type;
        this.quantite = quantite;
        this.commentaire = commentaire;
        this.employe = employe;
    }
}
