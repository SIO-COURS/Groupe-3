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

    /** Connexion réussie : on retient l'utilisateur et, pour un employé, son magasin. */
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

    /** Déconnexion : plus personne n'est connecté. */
    public static synchronized void fermer() {
        utilisateur = null;
        magasinActif = null;
    }

    /** L'utilisateur connecté, ou null pour un visiteur. */
    public static synchronized Utilisateur utilisateur() {
        return utilisateur;
    }

    /** Vrai si quelqu'un est connecté (client ou employé). */
    public static synchronized boolean estConnecte() {
        return utilisateur != null;
    }

    /** Vrai si c'est un client qui est connecté. */
    public static synchronized boolean estClient() {
        return utilisateur != null && utilisateur.role == Role.CLIENT;
    }

    /** Vrai si c'est un employé (vendeur, responsable ou direction). */
    public static synchronized boolean estEmploye() {
        return utilisateur != null && utilisateur.role.estEmploye();
    }

    /** Le rôle de l'utilisateur connecté, ou null pour un visiteur. */
    public static synchronized Role role() {
        return utilisateur == null ? null : utilisateur.role;
    }

    /** Le magasin consulté dans l'espace vendeur. */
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
