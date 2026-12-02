package fr.sio.sporteo.metier;

import fr.sio.sporteo.model.Role;
import fr.sio.sporteo.model.Utilisateur;

/**
 * Qui est connecté en ce moment ? (null = client visiteur, qui parcourt sans compte).
 *
 * La session vit tant que l'appli est ouverte. Si Android ferme l'appli, l'utilisateur
 * repasse simplement par l'écran de connexion : aucune donnée personnelle n'est gardée
 * sur le téléphone (ENF-04).
 */
public final class Session {

    private static Utilisateur utilisateur;
    /** Magasin consulté : celui de l'employé, ou celui choisi par la direction. */
    private static Integer magasinActif;

    private Session() {
    }

    public static synchronized void ouvrir(Utilisateur u) {
        utilisateur = u;
        magasinActif = u.idMagasin;
    }

    /** Après une modification du profil : on garde le magasin choisi par la direction. */
    public static synchronized void mettreAJour(Utilisateur u) {
        Integer choisi = magasinActif;
        utilisateur = u;
        magasinActif = u.role.choisitSonMagasin() ? choisi : u.idMagasin;
    }

    public static synchronized void fermer() {
        utilisateur = null;
        magasinActif = null;
    }

    public static synchronized Utilisateur utilisateur() {
        return utilisateur;
    }

    public static synchronized boolean estConnecte() {
        return utilisateur != null;
    }

    public static synchronized boolean estClient() {
        return utilisateur != null && utilisateur.role == Role.CLIENT;
    }

    public static synchronized boolean estEmploye() {
        return utilisateur != null && utilisateur.role.estEmploye();
    }

    public static synchronized Role role() {
        return utilisateur == null ? null : utilisateur.role;
    }

    public static synchronized Integer magasinActif() {
        return magasinActif;
    }

    /**
     * Le magasin « à moi » : celui de l'employé (ou choisi par la direction), ou le magasin préféré du client.
     * null pour un visiteur.
     */
    public static synchronized Integer monMagasin() {
        if (utilisateur == null) {
            return null;
        }
        return utilisateur.role.estEmploye() ? magasinActif : utilisateur.idMagasinPrefere;
    }

    /** Seule la direction peut changer de magasin ; un employé reste sur le sien. */
    public static synchronized void choisirMagasin(int idMagasin) {
        if (utilisateur != null && utilisateur.role.choisitSonMagasin()) {
            magasinActif = idMagasin;
        }
    }
}
