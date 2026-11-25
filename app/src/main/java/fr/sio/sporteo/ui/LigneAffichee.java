package fr.sio.sporteo.ui;

/**
 * Une ligne de liste prête à afficher : titre, sous-titre, valeur à droite et pastille.
 * Chaque écran transforme ses données (commande, client, stock…) en LigneAffichee :
 * une seule mise en page (item_ligne.xml) sert à toutes les listes de l'appli.
 * À gauche, au choix : une icône, les initiales d'une personne ou l'illustration d'un produit.
 */
public class LigneAffichee {

    /** Couleur de la pastille, toujours prise dans la charte. */
    public enum Pastille { AUCUNE, ORANGE, ORANGE_PALE, BLEU, TURQUOISE, VERT, GRIS }

    public final String titre;
    public final String sousTitre;
    public final String droite;
    public final String pastille;
    public final Pastille couleur;
    /** L'objet d'origine (commande, client…), rendu au clic. */
    public final Object donnee;
    /** true = valeur de droite en navy (neutre) ; false = orange (prix, alerte). */
    public boolean droiteNeutre = false;

    // À gauche de la ligne (voir les méthodes avec…)
    int icone;
    int couleurIcone;
    int fondIcone;
    String initiales;
    String univers;
    String categorie;

    public LigneAffichee(String titre, String sousTitre, String droite, String pastille, Pastille couleur,
                         Object donnee) {
        this.titre = titre;
        this.sousTitre = sousTitre;
        this.droite = droite;
        this.pastille = pastille;
        this.couleur = couleur;
        this.donnee = donnee;
    }

    public LigneAffichee(String titre, String sousTitre, String droite, Object donnee) {
        this(titre, sousTitre, droite, null, Pastille.AUCUNE, donnee);
    }

    public LigneAffichee avecIcone(int icone, int couleurIcone, int fondIcone) {
        this.icone = icone;
        this.couleurIcone = couleurIcone;
        this.fondIcone = fondIcone;
        return this;
    }

    /** « Emma Leroy » -> « EL » dans un rond. */
    public LigneAffichee avecInitiales(String nomComplet) {
        this.initiales = initiales(nomComplet);
        return this;
    }

    /** L'illustration du produit (voir Visuel). */
    public LigneAffichee avecVisuel(String univers, String categorie) {
        this.univers = univers;
        this.categorie = categorie;
        return this;
    }

    /** Les premières lettres des deux premiers mots, en majuscules. */
    public static String initiales(String nomComplet) {
        StringBuilder lettres = new StringBuilder();
        for (String mot : nomComplet.trim().split("[\\s-]+")) {
            if (!mot.isEmpty() && lettres.length() < 2) {
                lettres.append(Character.toUpperCase(mot.charAt(0)));
            }
        }
        return lettres.toString();
    }
}
