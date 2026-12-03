package fr.sio.sporteo.model;

/**
 * Critères de la liste de produits (EF-C-03, EF-C-04). Un champ à null (ou false) = critère ignoré.
 * Pour ajouter un filtre : ajouter un champ ici, puis une ligne dans CatalogueDao.listerProduits.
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
    public Integer idMarque;
    public Double prixMin;               // prix TTC
    public Double prixMax;
    public String taille;                // ex. « 42 » : au moins une variante dans cette taille
    public String couleur;               // ex. « Noir »
    public String publicCible;           // Homme, Femme, Enfant (Mixte est toujours inclus)
    public Integer noteMin;              // 4 = « 4 étoiles et plus »
    public boolean disponibleSeulement;  // la variante voulue est en stock dans au moins un magasin
    public Integer idMagasinDispo;       // … ou dans CE magasin (le magasin préféré du client)
    public Tri tri = Tri.PERTINENCE;

    /** Nombre de filtres choisis dans la feuille « Filtrer » (pour la pastille du bouton ; le tri n'en est pas un). */
    public int nombreActifs() {
        int n = 0;
        n += idMarque != null ? 1 : 0;
        n += prixMin != null || prixMax != null ? 1 : 0;
        n += taille != null ? 1 : 0;
        n += couleur != null ? 1 : 0;
        n += publicCible != null ? 1 : 0;
        n += noteMin != null ? 1 : 0;
        n += disponibleSeulement || idMagasinDispo != null ? 1 : 0;
        return n;
    }

    /** Une copie indépendante du filtre : on peut la modifier sans toucher à l'original. */
    public FiltreProduit copie() {
        FiltreProduit f = new FiltreProduit();
        f.idUnivers = idUnivers;
        f.idCategorie = idCategorie;
        f.idSousCategorie = idSousCategorie;
        f.texte = texte;
        f.idMarque = idMarque;
        f.prixMin = prixMin;
        f.prixMax = prixMax;
        f.taille = taille;
        f.couleur = couleur;
        f.publicCible = publicCible;
        f.noteMin = noteMin;
        f.disponibleSeulement = disponibleSeulement;
        f.idMagasinDispo = idMagasinDispo;
        f.tri = tri;
        return f;
    }
}
