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
}
