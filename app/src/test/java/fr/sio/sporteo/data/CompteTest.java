package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import org.junit.Test;

import java.sql.SQLException;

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

    /**
     * Le code vendeur d'un employé, lu en base. Les codes ne sont écrits nulle part dans le code source :
     * ils viennent de codes_vendeur.local.sql (non versionné). Sans ce fichier, ces tests sont ignorés.
     */
    private static String codeDe(String email) throws SQLException {
        String code = Sql.premier("SELECT e.CODE_VENDEUR FROM EMPLOYE e JOIN UTILISATEUR u"
                + " ON u.ID_UTILISATEUR = e.ID_UTILISATEUR WHERE u.EMAIL_UTILISATEUR = ?", rs -> rs.getString(1), email);
        assumeTrue("Codes vendeur absents : importer app/Script bdd/codes_vendeur.local.sql", code != null);
        return code;
    }

    @Test
    public void unVendeurEntreAvecSonCode() throws Exception {
        String code = codeDe("sophie.bernard@sporteo.test");
        Utilisateur sophie = CompteDao.connecterVendeur("sophie.bernard@sporteo.test", "password", code);
        assertNotNull(sophie);
        assertEquals(Role.VENDEUR, sophie.role);
        String tapeAutrement = " " + code.substring(0, 2).toLowerCase() + "-" + code.substring(2) + " ";
        assertNotNull("minuscules, espaces et tiret acceptés",
                CompteDao.connecterVendeur("sophie.bernard@sporteo.test", "password", tapeAutrement));
    }

    @Test
    public void sansLeBonCodeUnVendeurNEntrePas() throws Exception {
        String code = codeDe("sophie.bernard@sporteo.test");
        assertNull("code faux", CompteDao.connecterVendeur("sophie.bernard@sporteo.test", "password", "XX0000"));
        assertNull("code vide", CompteDao.connecterVendeur("sophie.bernard@sporteo.test", "password", ""));
        assertNull("code d'un collègue", CompteDao.connecterVendeur("sophie.bernard@sporteo.test", "password",
                codeDe("lucas.petit@sporteo.test")));
        assertNull("mot de passe faux", CompteDao.connecterVendeur("sophie.bernard@sporteo.test", "mauvais", code));
    }

    @Test
    public void unClientNEntreJamaisDansLEspaceVendeur() throws Exception {
        assertNull(CompteDao.connecterVendeur("emma.leroy@example.com", "password", ""));
        assertNull("même avec le code d'un vendeur", CompteDao.connecterVendeur("emma.leroy@example.com",
                "password", codeDe("sophie.bernard@sporteo.test")));
    }

    @Test
    public void chaqueEmployeAUnCode() throws Exception {
        codeDe("sophie.bernard@sporteo.test");   // ignoré si les codes ne sont pas importés
        assertEquals(Integer.valueOf(0), Sql.premier("SELECT COUNT(*) FROM EMPLOYE WHERE CODE_VENDEUR IS NULL",
                rs -> rs.getInt(1)));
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
        // Léa reçoit le code 222222, valable 24 h (remis ici : celui du jeu de test expire un jour après l'import).
        enTransactionAnnulee(c -> {
            Sql.executer(c, "UPDATE UTILISATEUR SET TOKEN_RESET_MDP = '222222',"
                    + " EXPIRATION_TOKEN = NOW() + INTERVAL 1 DAY WHERE EMAIL_UTILISATEUR = 'lea.simon@example.com'");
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
