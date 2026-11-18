package fr.sio.sporteo.metier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * Vérifie les contrôles de saisie (formulaires d'inscription, profil, mot de passe).
 * Rappel : « null » veut dire « pas de problème » ; sinon on reçoit le message à afficher.
 */
public class ValidationTest {

    @Test
    public void unEmailCorrectEstAccepte() {
        assertNull(Validation.email("emma.leroy@example.com"));
        assertNull(Validation.email("  emma@sporteo.fr  "));   // les espaces autour sont ignorés
    }

    @Test
    public void unEmailMalFormeEstRefuse() {
        assertNotNull(Validation.email(""));                    // vide
        assertNotNull(Validation.email("emma"));                // pas d'@
        assertNotNull(Validation.email("emma@exemple"));        // pas de « .fr », « .com »…
        assertNotNull(Validation.email("emma @exemple.fr"));    // espace au milieu
    }

    @Test
    public void unMotDePasseSolideEstAccepte() {
        assertNull(Validation.motDePasse("Sporteo2026"));
    }

    @Test
    public void unMotDePasseFaibleEstRefuse() {
        assertNotNull("trop court", Validation.motDePasse("abc12"));
        assertNotNull("pas de chiffre", Validation.motDePasse("seulementdeslettres"));
        assertNotNull("pas de lettre", Validation.motDePasse("1234567890"));
        assertNotNull("rien du tout", Validation.motDePasse(null));
    }

    @Test
    public void laConfirmationDoitEtreIdentique() {
        assertNull(Validation.confirmation("Sporteo2026", "Sporteo2026"));
        assertNotNull(Validation.confirmation("Sporteo2026", "sporteo2026"));   // la casse compte
    }

    @Test
    public void leCodePostalFaitCinqChiffresOuEstVide() {
        assertNull(Validation.codePostal(""));        // facultatif
        assertNull(Validation.codePostal("75011"));
        assertNotNull(Validation.codePostal("7501"));
        assertNotNull(Validation.codePostal("75O11"));   // lettre O au lieu du chiffre 0
    }

    @Test
    public void unPrixAccepteLaVirguleEtRefuseLeNegatif() {
        assertEquals(49.90, Validation.prix("49,90"), 0.001);
        assertEquals(49.90, Validation.prix("49.90"), 0.001);
        assertNull(Validation.prix("-5"));
        assertNull(Validation.prix("gratuit"));
    }

    @Test
    public void uneQuantiteDoitEtreUnEntierPositif() {
        assertEquals(Integer.valueOf(3), Validation.entierPositif(" 3 "));
        assertNull(Validation.entierPositif("0"));
        assertNull(Validation.entierPositif("-2"));
        assertNull(Validation.entierPositif("deux"));
    }
}
