package fr.sio.sporteo.ui;

import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.model.StatutCommande;

/** Transforme les objets métier en lignes de liste, de la même façon dans tous les écrans. */
public final class Affichage {

    private Affichage() {
    }

    /** Couleur de pastille de chaque statut de commande. */
    public static LigneAffichee.Pastille couleur(StatutCommande s) {
        switch (s) {
            case EN_ATTENTE: return LigneAffichee.Pastille.ORANGE;
            case PAYEE: return LigneAffichee.Pastille.BLEU;
            case PREPAREE: return LigneAffichee.Pastille.TURQUOISE;
            case TERMINEE: return LigneAffichee.Pastille.NAVY;
            default: return LigneAffichee.Pastille.GRIS;
        }
    }

    /** « Commande n°12 · 05/10/2026 · Sporteo Paris Centre · 3 articles », total à droite, statut en pastille. */
    public static LigneAffichee commande(Commande c, boolean afficherClient) {
        String qui = afficherClient ? (c.nomClient == null ? "Client de passage" : c.nomClient) + " · " : "";
        String canal = c.nomVendeur == null ? "en ligne" : "en magasin";
        return new LigneAffichee("Commande n°" + c.id,
                qui + Format.dateHeure(c.date) + "\n" + c.nomMagasin + " · " + canal + " · " + c.nbArticles
                        + (c.nbArticles > 1 ? " articles" : " article"),
                Format.prix(c.total), c.statut.libelle, couleur(c.statut), c);
    }

    /** Ligne de stock : pastille « Rupture » si 0, « Bientôt en rupture » si sous le seuil (EF-V-04). */
    public static LigneAffichee stock(LigneStock s) {
        String pastille = null;
        LigneAffichee.Pastille couleur = LigneAffichee.Pastille.AUCUNE;
        if (s.enRupture()) {
            pastille = "Rupture";
            couleur = LigneAffichee.Pastille.ORANGE;
        } else if (s.enTension()) {
            pastille = "Bientôt en rupture";
            couleur = LigneAffichee.Pastille.ORANGE_PALE;
        }
        LigneAffichee ligne = new LigneAffichee(s.nomProduit, s.taille + " · " + s.couleur + " · seuil d'alerte "
                + s.seuilAlerte, s.quantite + " en stock", pastille, couleur, s);
        ligne.droiteNeutre = !s.enTension();   // l'orange est réservé aux alertes (charte)
        return ligne;
    }
}
