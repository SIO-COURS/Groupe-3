package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import fr.sio.sporteo.model.Role;
import fr.sio.sporteo.model.Utilisateur;

/**
 * Comptes : connexion, rôles, inscription et mot de passe oublié (EF-C-01, EF-T-03, EF-T-04, ENF-03).
 */
public class CompteTest extends BaseDeTest {

    @Test
    public void lAdminRootSeConnecteAvecLeRoleDirection() throws Exception {
        Utilisateur root = CompteDao.connecter("root", "root");
        assertNotNull(root);
        assertEquals(Role.DIRECTION, root.role);
        assertNull("la direction n'a pas de magasin attitré", root.idMagasin);
    }

    @Test
    public void unMauvaisMotDePasseEstRefuse() throws Exception {
        assertNull(CompteDao.connecter("root", "mauvais"));
        assertNull(CompteDao.connecter("inconnu@sporteo.test", "password"));
    }

    @Test
    public void lEmailNeTientPasCompteDesMajuscules() throws Exception {
        assertNotNull(CompteDao.connecter("  Emma.Leroy@Example.com ", "password"));
    }

    @Test
    public void chaqueEmployeArriveDansSonMagasin() throws Exception {
        Utilisateur sophie = CompteDao.connecter("sophie.bernard@sporteo.test", "password");
        assertEquals(Role.VENDEUR, sophie.role);
        assertEquals(Integer.valueOf(PARIS), sophie.idMagasin);
        Utilisateur lucas = CompteDao.connecter("lucas.petit@sporteo.test", "password");
        assertEquals(Integer.valueOf(LYON), lucas.idMagasin);
    }

    @Test
    public void lesMotsDePasseSontHachesEtJamaisEnClair() {
        String empreinte = CompteDao.hacher("Sporteo2026");
        assertFalse(empreinte.contains("Sporteo2026"));
        assertTrue(empreinte.startsWith("$2"));                       // format bcrypt
        assertTrue(CompteDao.verifier("Sporteo2026", empreinte));
        assertFalse(CompteDao.verifier("sporteo2026", empreinte));
    }

    @Test
    public void uneInscriptionCreeUnCompteClient() throws Exception {
        enTransactionAnnulee(c -> {
            int id = CompteDao.inscrire(c, "Test", "Camille", "camille.test@example.com",
                    CompteDao.hacher("Sporteo2026"), null, "75001");
            assertEquals("le compte est bien un client", 1, compter(c,
                    "SELECT COUNT(*) FROM CLIENT WHERE ID_UTILISATEUR = ?", id));
            assertEquals("le consentement RGPD est enregistré", 1, compter(c,
                    "SELECT CONSENTEMENT_RGPD FROM UTILISATEUR WHERE ID_UTILISATEUR = ?", id));
        });
    }

    @Test
    public void leCodeValableNeSertQuUneFois() throws Exception {
        // jeu_test_mission1.sql : Léa a le code 222222, valable 24 h.
        enTransactionAnnulee(c -> {
            String nouveau = CompteDao.hacher("NouveauMdp2026");
            assertTrue(CompteDao.reinitialiserMotDePasse(c, "lea.simon@example.com", "222222", nouveau));
            assertFalse("le code est effacé après usage",
                    CompteDao.reinitialiserMotDePasse(c, "lea.simon@example.com", "222222", nouveau));
        });
    }

    @Test
    public void unCodeExpireEstRefuse() throws Exception {
        // jeu_test_mission1.sql : Hugo a le code 111111, expiré depuis 1 heure.
        enTransactionAnnulee(c -> assertFalse(CompteDao.reinitialiserMotDePasse(c, "hugo.moreau@example.com",
                "111111", CompteDao.hacher("NouveauMdp2026"))));
    }
}
