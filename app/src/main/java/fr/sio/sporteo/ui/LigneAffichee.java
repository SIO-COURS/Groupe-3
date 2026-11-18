package fr.sio.sporteo.ui;

/**
 * Une ligne de liste prête à afficher : titre, sous-titre, valeur à droite et pastille.
 * Chaque écran transforme ses données (commande, client, stock…) en LigneAffichee :
 * une seule mise en page (item_ligne.xml) sert à toutes les listes de l'appli.
 */
public class LigneAffichee {

    /** Couleur de la pastille, toujours prise dans la charte. */
    public enum Pastille { AUCUNE, ORANGE, ORANGE_PALE, BLEU, TURQUOISE, NAVY, GRIS }

    public final String titre;
    public final String sousTitre;
    public final String droite;
    public final String pastille;
    public final Pastille couleur;
    /** L'objet d'origine (commande, client…), rendu au clic. */
    public final Object donnee;
    /** true = valeur de droite en navy (neutre) ; false = orange (prix, alerte). */
    public boolean droiteNeutre = false;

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
}
