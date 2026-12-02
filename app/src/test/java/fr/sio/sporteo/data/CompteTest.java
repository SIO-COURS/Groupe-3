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
 * Comptes : connexion, rôles, inscription, profil et mot de passe oublié (EF-C-01, EF-T-03, EF-T-04, ENF-03).
 */
public class CompteTest extends BaseDeTest {

    @Test
    public void ilYACinqComptesDeTest() throws Exception {
        assertEquals(5, compter("SELECT COUNT(*) FROM UTILISATEUR"));
        assertEquals("1 vendeur par ville", 2, compter("SELECT COUNT(*) FROM UTILISATEUR u JOIN ROLE r"
                + " ON r.ID_ROLE = u.ID_ROLE WHERE r.LIBELLE_ROLE = 'VENDEUR'"));
        assertEquals("1 client par ville", 2, compter("SELECT COUNT(*) FROM CLIENT"));
    }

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
        assertNull(CompteDao.connecter("inconnu@sporteo.test", MDP_CLIENT));
    }

    @Test
    public void lEmailNeTientPasCompteDesMajuscules() throws Exception {
        assertNotNull(CompteDao.connecter("  Client.Paris@Example.com ", MDP_CLIENT));
    }

    @Test
    public void chaqueVendeurEstRattacheASonMagasin() throws Exception {
        Utilisateur paris = CompteDao.connecter("vendeur.paris@sporteo.test", MDP_VENDEUR);
        assertEquals(Role.VENDEUR, paris.role);
        assertEquals(Integer.valueOf(PARIS), paris.idMagasin);
        Utilisateur lyon = CompteDao.connecter("vendeur.lyon@sporteo.test", MDP_VENDEUR);
        assertEquals(Integer.valueOf(LYON), lyon.idMagasin);
    }

    @Test
    public void chaqueClientAUnMagasinPrefereEtUnTelephone() throws Exception {
        Utilisateur lea = CompteDao.connecter("client.paris@example.com", MDP_CLIENT);
        assertEquals(Role.CLIENT, lea.role);
        assertEquals(Integer.valueOf(PARIS), lea.idMagasinPrefere);
        assertEquals("06 39 98 20 01", lea.telephone);
        assertNull("un client n'est pas un employé", lea.idMagasin);
        Utilisateur hugo = CompteDao.connecter("client.lyon@example.com", MDP_CLIENT);
        assertEquals(Integer.valueOf(LYON), hugo.idMagasinPrefere);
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
        String code = codeDe("vendeur.paris@sporteo.test");
        Utilisateur julien = CompteDao.connecterVendeur("vendeur.paris@sporteo.test", MDP_VENDEUR, code);
        assertNotNull(julien);
        assertEquals(Role.VENDEUR, julien.role);
        String tapeAutrement = " " + code.substring(0, 2).toLowerCase() + "-" + code.substring(2) + " ";
        assertNotNull("minuscules, espaces et tiret acceptés",
                CompteDao.connecterVendeur("vendeur.paris@sporteo.test", MDP_VENDEUR, tapeAutrement));
    }

    @Test
    public void sansLeBonCodeUnVendeurNEntrePas() throws Exception {
        String code = codeDe("vendeur.paris@sporteo.test");
        assertNull("code faux", CompteDao.connecterVendeur("vendeur.paris@sporteo.test", MDP_VENDEUR, "XX0000"));
        assertNull("code vide", CompteDao.connecterVendeur("vendeur.paris@sporteo.test", MDP_VENDEUR, ""));
        assertNull("code d'un collègue", CompteDao.connecterVendeur("vendeur.paris@sporteo.test", MDP_VENDEUR,
                codeDe("vendeur.lyon@sporteo.test")));
        assertNull("mot de passe faux", CompteDao.connecterVendeur("vendeur.paris@sporteo.test", "mauvais", code));
    }

    @Test
    public void unClientNEntreJamaisDansLEspaceVendeur() throws Exception {
        assertNull(CompteDao.connecterVendeur("client.paris@example.com", MDP_CLIENT, ""));
        assertNull("même avec le code d'un vendeur", CompteDao.connecterVendeur("client.paris@example.com",
                MDP_CLIENT, codeDe("vendeur.paris@sporteo.test")));
    }

    @Test
    public void chaqueEmployeAUnCode() throws Exception {
        codeDe("vendeur.paris@sporteo.test");   // ignoré si les codes ne sont pas importés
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
    public void uneInscriptionCreeUnClientRattacheASonMagasin() throws Exception {
        enTransactionAnnulee(c -> {
            int id = CompteDao.inscrire(c, "Test", "Camille", "camille.test@example.com",
                    CompteDao.hacher("Sporteo2026"), "06 39 98 30 03", null, "69007", "Lyon",
                    java.sql.Date.valueOf("2000-05-17"), LYON);
            assertEquals("le compte est bien un client", 1, compter(c,
                    "SELECT COUNT(*) FROM CLIENT WHERE ID_UTILISATEUR = ? AND ID_MAGASIN_PREFERE = ?", id, LYON));
            assertEquals("le consentement RGPD est enregistré", 1, compter(c,
                    "SELECT CONSENTEMENT_RGPD FROM UTILISATEUR WHERE ID_UTILISATEUR = ?", id));
            assertEquals("le téléphone est enregistré", 1, compter(c,
                    "SELECT COUNT(*) FROM UTILISATEUR WHERE ID_UTILISATEUR = ? AND TELEPHONE_UTILISATEUR = '06 39 98 30 03'",
                    id));
        });
    }

    @Test
    public void leCodeValableNeSertQuUneFois() throws Exception {
        enTransactionAnnulee(c -> {
            Sql.executer(c, "UPDATE UTILISATEUR SET TOKEN_RESET_MDP = '222222',"
                    + " EXPIRATION_TOKEN = NOW() + INTERVAL 1 DAY WHERE EMAIL_UTILISATEUR = 'client.paris@example.com'");
            String nouveau = CompteDao.hacher("NouveauMdp2026");
            assertTrue(CompteDao.reinitialiserMotDePasse(c, "client.paris@example.com", "222222", nouveau));
            assertFalse("le code est effacé après usage",
                    CompteDao.reinitialiserMotDePasse(c, "client.paris@example.com", "222222", nouveau));
        });
    }

    @Test
    public void unCodeExpireEstRefuse() throws Exception {
        enTransactionAnnulee(c -> {
            Sql.executer(c, "UPDATE UTILISATEUR SET TOKEN_RESET_MDP = '111111',"
                    + " EXPIRATION_TOKEN = NOW() - INTERVAL 1 HOUR WHERE EMAIL_UTILISATEUR = 'client.lyon@example.com'");
            assertFalse(CompteDao.reinitialiserMotDePasse(c, "client.lyon@example.com", "111111",
                    CompteDao.hacher("NouveauMdp2026")));
        });
    }
}
