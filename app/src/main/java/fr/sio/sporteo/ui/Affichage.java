package fr.sio.sporteo.ui;

import com.example.groupe3sporteo.R;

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
            case EN_ATTENTE: return LigneAffichee.Pastille.ORANGE_PALE;
            case PAYEE: return LigneAffichee.Pastille.BLEU;
            case PREPAREE: return LigneAffichee.Pastille.TURQUOISE;
            case TERMINEE: return LigneAffichee.Pastille.VERT;
            default: return LigneAffichee.Pastille.GRIS;
        }
    }

    /** « Commande n°12 · 05/10/2026 · Sporteo Paris Centre · 3 articles », total à droite, statut en pastille. */
    public static LigneAffichee commande(Commande c, boolean afficherClient) {
        String qui = afficherClient ? (c.nomClient == null ? "Client de passage" : c.nomClient) + " · " : "";
        String canal = c.nomVendeur == null ? "en ligne" : "en magasin";
        LigneAffichee ligne = new LigneAffichee("Commande n°" + c.id,
                qui + Format.dateHeure(c.date) + "\n" + c.nomMagasin + "\n" + c.nbArticles
                        + (c.nbArticles > 1 ? " articles" : " article") + " · " + canal,
                Format.prix(c.total), c.statut.libelle, couleur(c.statut), c);
        switch (c.statut) {
            case EN_ATTENTE:
                return ligne.avecIcone(R.drawable.ic_horloge, R.color.sporteo_orange, R.color.sporteo_orange_pale);
            case PAYEE:
                return ligne.avecIcone(R.drawable.ic_commande, R.color.sporteo_bleu, R.color.sporteo_bleu_pale);
            case PREPAREE:
                return ligne.avecIcone(R.drawable.ic_stock, R.color.univers_cyclisme_1, R.color.sporteo_turquoise_pale);
            case TERMINEE:
                return ligne.avecIcone(R.drawable.ic_valide, R.color.univers_randonnee_1, R.color.sporteo_vert_pale);
            default:
                return ligne.avecIcone(R.drawable.ic_fermer, R.color.sporteo_gris_texte, R.color.sporteo_gris_ligne);
        }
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
        LigneAffichee ligne = new LigneAffichee(s.nomProduit, s.taille + " · " + s.couleur + " · seuil "
                + s.seuilAlerte, s.quantite + " en stock", pastille, couleur, s);
        ligne.droiteNeutre = !s.enTension();   // l'orange est réservé aux alertes (charte)
        if (s.enRupture()) {
            return ligne.avecIcone(R.drawable.ic_rupture, R.color.sporteo_orange, R.color.sporteo_orange_pale);
        }
        return s.enTension()
                ? ligne.avecIcone(R.drawable.ic_alerte, R.color.sporteo_orange, R.color.sporteo_orange_pale)
                : ligne.avecIcone(R.drawable.ic_stock, R.color.sporteo_bleu, R.color.sporteo_bleu_pale);
    }
}
