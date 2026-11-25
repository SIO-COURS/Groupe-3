package fr.sio.sporteo.model;

/**
 * Les rôles de la table ROLE (EF-T-04). Le « client visiteur » n'a pas de rôle : il n'est pas connecté.
 * Chaque méthode répond à une question simple « ce rôle a-t-il le droit de… ? ».
 */
public enum Role {
    CLIENT, VENDEUR, RESPONSABLE, DIRECTION;

    /** Libellé lu en base (LIBELLE_ROLE) vers le rôle Java. Inconnu = CLIENT (le moins de droits). */
    public static Role depuis(String libelle) {
        for (Role r : values()) {
            if (r.name().equalsIgnoreCase(libelle)) {
                return r;
            }
        }
        return CLIENT;
    }

    /** « Vendeur », « Responsable »… : le rôle tel qu'on l'affiche. */
    public String libelle() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }

    /** Vendeur, responsable ou direction : accès à l'espace vendeur (EF-T-01). */
    public boolean estEmploye() {
        return this != CLIENT;
    }

    /** Gérer le catalogue (EF-V-09) et modifier un seuil d'alerte : profils habilités seulement. */
    public boolean peutGererCatalogue() {
        return this == RESPONSABLE || this == DIRECTION;
    }

    /** Tableaux de bord selon le rôle (EF-V-10) : responsable (son magasin) et direction (tout). */
    public boolean peutVoirTableauDeBord() {
        return this == RESPONSABLE || this == DIRECTION;
    }

    /** La direction n'est rattachée à aucun magasin : elle choisit celui qu'elle consulte. */
    public boolean choisitSonMagasin() {
        return this == DIRECTION;
    }
}
