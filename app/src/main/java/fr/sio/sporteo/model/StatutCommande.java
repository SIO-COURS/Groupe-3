package fr.sio.sporteo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Les étapes d'une commande (colonne COMMANDE.STATUT) et le chemin autorisé entre elles :
 *
 *   EN_ATTENTE -> PAYEE -> PREPAREE -> TERMINEE
 *   et ANNULEE possible à chaque étape, tant que la commande n'est pas remise au client.
 *
 * Une commande TERMINEE ou ANNULEE ne bouge plus.
 */
public enum StatutCommande {
    EN_ATTENTE("En attente de paiement"),
    PAYEE("Payée"),
    PREPAREE("Préparée, prête à retirer"),
    TERMINEE("Remise au client"),
    ANNULEE("Annulée");

    /** Texte affiché à l'écran, compréhensible par tout le monde. */
    public final String libelle;

    StatutCommande(String libelle) {
        this.libelle = libelle;
    }

    /** Le statut écrit en base (« PAYEE »…) -> la valeur Java correspondante. */
    public static StatutCommande depuis(String valeurBase) {
        return valueOf(valeurBase);
    }

    /** Une commande remise ou annulée ne change plus de statut. */
    public boolean estFinal() {
        return this == TERMINEE || this == ANNULEE;
    }

    /** Les statuts vers lesquels on peut passer depuis celui-ci (EF-V-06). */
    public List<StatutCommande> suivants() {
        List<StatutCommande> liste = new ArrayList<>();
        switch (this) {
            case EN_ATTENTE:
                liste.add(PAYEE);
                break;
            case PAYEE:
                liste.add(PREPAREE);
                break;
            case PREPAREE:
                liste.add(TERMINEE);
                break;
            default:
                return liste; // TERMINEE, ANNULEE : plus rien
        }
        liste.add(ANNULEE);
        return liste;
    }

    /** Vrai si on a le droit de passer directement à ce statut (pas de saut d'étape). */
    public boolean peutPasserA(StatutCommande cible) {
        return suivants().contains(cible);
    }

    /** Les commandes qui comptent dans le chiffre d'affaires (même règle que le script SQL). */
    public boolean compteDansLeChiffreDAffaires() {
        return this == PAYEE || this == PREPAREE || this == TERMINEE;
    }
}
