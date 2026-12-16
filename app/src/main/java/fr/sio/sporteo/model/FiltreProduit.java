package fr.sio.sporteo.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Critères de la liste de produits (EF-C-03, EF-C-04). Un champ à null, à false ou une liste vide = critère ignoré.
 * Dans une liste, une seule valeur suffit : « Nike ou Asics », « 41 ou 42 ».
 * Pour ajouter un filtre : ajouter un champ ici, puis une ligne dans CatalogueDao.where.
 */
public class FiltreProduit {

    /** Ordre d'affichage des produits. */
    public enum Tri {
        PERTINENCE("Pertinence"), PRIX_CROISSANT("Prix croissant"), PRIX_DECROISSANT("Prix décroissant"),
        MIEUX_NOTES("Mieux notés"), NOUVEAUTES("Nouveautés");

        public final String libelle;

        Tri(String libelle) {
            this.libelle = libelle;
        }
    }

    // Le rayon : du plus large au plus précis (un seul suffit)
    public Integer idUnivers;
    public Integer idCategorie;
    public Integer idSousCategorie;

    public String texte;                 // cherché dans le nom, la marque et les rayons
    public final List<Rubrique> marques = new ArrayList<>();
    public Double prixMin;               // prix TTC
    public Double prixMax;
    public final List<String> tailles = new ArrayList<>();    // ex. « 41 », « 42 »
    public final List<String> couleurs = new ArrayList<>();   // ex. « Noir »
    public final List<String> publics = new ArrayList<>();    // Homme, Femme, Enfant, Mixte
    public Integer noteMin;              // 4 = « 4 étoiles et plus »
    public boolean disponibleSeulement;  // la variante voulue est en stock dans au moins un magasin
    public Integer idMagasinDispo;       // … ou dans CE magasin (le magasin préféré du client)
    public Tri tri = Tri.PERTINENCE;

    /** Une copie indépendante du filtre : on peut la modifier sans toucher à l'original. */
    public FiltreProduit copie() {
        FiltreProduit f = new FiltreProduit();
        f.idUnivers = idUnivers;
        f.idCategorie = idCategorie;
        f.idSousCategorie = idSousCategorie;
        f.texte = texte;
        f.marques.addAll(marques);
        f.prixMin = prixMin;
        f.prixMax = prixMax;
        f.tailles.addAll(tailles);
        f.couleurs.addAll(couleurs);
        f.publics.addAll(publics);
        f.noteMin = noteMin;
        f.disponibleSeulement = disponibleSeulement;
        f.idMagasinDispo = idMagasinDispo;
        f.tri = tri;
        return f;
    }
}
