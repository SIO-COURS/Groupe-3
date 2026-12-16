package fr.sio.sporteo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Les valeurs proposées dans la feuille « Filtrer » pour le rayon (ou la recherche) affiché :
 * seulement les marques, tailles et couleurs qui existent vraiment parmi ces produits.
 */
public class Facettes {
    public final List<Rubrique> marques = new ArrayList<>();
    public final List<String> tailles = new ArrayList<>();
    public final List<String> couleurs = new ArrayList<>();
    public final List<String> publics = new ArrayList<>();
    public double prixMin;
    public double prixMax;

    // Remplis en plus par CatalogueDao.feuilleFiltres : le choix du rayon et le nombre de produits
    public final List<Rubrique> univers = new ArrayList<>();
    public final List<Rubrique> categories = new ArrayList<>();
    public final List<Rubrique> sousCategories = new ArrayList<>();
    public int total;

    /** Changement de rayon : une marque, une taille ou un prix qui n'existe pas dans celui-ci est décoché. */
    public void garderCeQuiExiste(FiltreProduit f) {
        f.marques.removeIf(choisie -> marques.stream().noneMatch(m -> m.getId() == choisie.getId()));
        f.tailles.retainAll(tailles);
        f.couleurs.retainAll(couleurs);
        f.publics.retainAll(publics);
        if (f.prixMin != null && (f.prixMin <= prixMin || f.prixMin >= prixMax)) {
            f.prixMin = null;
        }
        if (f.prixMax != null && (f.prixMax >= prixMax || f.prixMax <= prixMin)) {
            f.prixMax = null;
        }
    }
}
