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

    /** Une commande dans une liste, avec la date complète. */
    public static LigneAffichee commande(Commande c, boolean vueVendeur) {
        return commande(c, vueVendeur, false);
    }

    /**
     * Une commande dans une liste.
     *  - client : date, magasin, nombre d'articles, et son total à droite ;
     *  - vendeur : le client par son numéro (« Client n° 000004 »), sans le montant de la commande.
     * @param heureSeule true dans une liste déjà rangée par jour (l'intertitre donne la date)
     */
    public static LigneAffichee commande(Commande c, boolean vueVendeur, boolean heureSeule) {
        return commande(c, vueVendeur, heureSeule, true);
    }

    /** @param avecClient false sur la fiche d'un client : inutile de répéter son nom sur chaque commande */
    public static LigneAffichee commande(Commande c, boolean vueVendeur, boolean heureSeule, boolean avecClient) {
        String canal = c.nomVendeur == null ? "en ligne" : "en magasin";
        String quand = heureSeule ? Format.heure(c.date) : Format.dateHeure(c.date);
        String articles = c.nbArticles + (c.nbArticles > 1 ? " articles" : " article");
        LigneAffichee ligne;
        if (vueVendeur) {
            String qui = c.idClient == null ? "Client de passage"
                    : "Client n° " + Format.numeroClient(c.idClient) + " · " + c.nomClient;
            String detail = quand + " · " + canal;
            if (avecClient) {
                detail = qui + "\n" + detail;
            } else if (c.nomVendeur != null) {
                detail += "\nVendeur : " + c.nomVendeur;
            }
            ligne = new LigneAffichee("Commande n°" + c.id, detail, articles,
                    c.statut.libelle, couleur(c.statut), c);
            ligne.droiteNeutre = true;
        } else {
            ligne = new LigneAffichee("Commande n°" + c.id, quand + "\n" + c.nomMagasin + "\n" + articles + " · " + canal,
                    Format.prix(c.total), c.statut.libelle, couleur(c.statut), c);
        }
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

    /**
     * Ligne de stock : photo du produit, taille et couleur, quantité à droite.
     * Pastille « Rupture » ou « Bientôt en rupture » avec la quantité conseillée à commander (EF-V-04).
     */
    public static LigneAffichee stock(LigneStock s) {
        String pastille = null;
        LigneAffichee.Pastille couleur = LigneAffichee.Pastille.AUCUNE;
        if (s.enRupture()) {
            pastille = "Rupture · commander " + s.aCommander();
            couleur = LigneAffichee.Pastille.ORANGE;
        } else if (s.enTension()) {
            pastille = "Bientôt en rupture · commander " + s.aCommander();
            couleur = LigneAffichee.Pastille.ORANGE_PALE;
        }
        LigneAffichee ligne = new LigneAffichee(s.nomProduit, "Taille " + s.taille + " · " + s.couleur + " · seuil "
                + s.seuilAlerte + "\n" + s.univers + " › " + s.rayon + " · Réf. " + Format.numeroClient(s.idProduit),
                s.quantite + " en stock", pastille, couleur, s);
        ligne.droiteNeutre = !s.enTension();   // l'orange est réservé aux alertes (charte)
        return ligne.avecPhoto(s.image, s.univers, s.rayon);
    }
}
