package fr.sio.sporteo.metier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import fr.sio.sporteo.model.LigneStock;

/**
 * Vérifie l'affichage des prix et des évolutions, et les règles de calcul du stock.
 */
public class FormatEtStockTest {

    @Test
    public void lesPrixSontAffichesALaFrancaise() {
        assertEquals("129,90 €", Format.prix(129.9));
        assertEquals("1 024,50 €", Format.prix(1024.5));     // espace entre les milliers
        assertEquals("24 900 €", Format.montantRond(24900));
    }

    @Test
    public void lEvolutionEstCompareeALaPeriodePrecedente() {
        assertEquals("+12 %", Format.evolution(100, 112));
        assertEquals("-25 %", Format.evolution(200, 150));
        assertEquals("=", Format.evolution(0, 0));            // rien avant, rien maintenant
        assertEquals("=", Format.evolution(57.2, 57.0));      // -0,3 % s'arrondit à 0 : pas de « -0 % »
        assertEquals("nouveau", Format.evolution(0, 50));     // rien avant : pas de pourcentage possible
    }

    @Test
    public void lesEtoilesArrondissentLaNote() {
        assertEquals("★★★★☆", Format.etoiles(4));
        assertEquals("★★★★★", Format.etoiles(4.6));
    }

    @Test
    public void lInventaireEnregistreLaDifference() {
        // La base croit en avoir 5, le vendeur en compte 3 : 2 articles manquent.
        assertEquals(-2, RegleStock.mouvementInventaire(3, 5));
        // On en compte plus que prévu : mouvement positif.
        assertEquals(4, RegleStock.mouvementInventaire(10, 6));
    }

    @Test
    public void unStockNePeutPasDevenirNegatif() {
        assertTrue(RegleStock.rendraitNegatif(2, -3));
        assertFalse(RegleStock.rendraitNegatif(2, -2));      // on peut tomber pile à 0
    }

    @Test
    public void tensionEtRuptureSuiventLeSeuil() {
        LigneStock rupture = new LigneStock(1, 5, 2, "Asics Gel-Nimbus 28", "42", "Bleu", 0, 3);
        LigneStock tension = new LigneStock(1, 3, 1, "Nike Pegasus 42", "43", "Blanc", 2, 3);
        LigneStock ok = new LigneStock(1, 1, 1, "Nike Pegasus 42", "42", "Noir", 8, 3);
        assertTrue(rupture.enRupture());
        assertTrue("la rupture est aussi une tension", rupture.enTension());
        assertTrue(tension.enTension());
        assertFalse(tension.enRupture());
        assertFalse(ok.enTension());
    }

    @Test
    public void lePanierRefuseLesRupturesEtLesQuantitesTropGrandes() {
        assertNull("il en reste assez", RegleStock.refusPanier(3, 3));
        assertTrue(RegleStock.refusPanier(0, 1).startsWith("Rupture de stock"));
        assertEquals("Stock insuffisant : 1 article au maximum", RegleStock.refusPanier(1, 2));
        assertEquals("Stock insuffisant : 3 articles au maximum", RegleStock.refusPanier(3, 4));
    }

    @Test
    public void leTauxDeRuptureEstUnPourcentage() {
        assertEquals(10.0, RegleStock.tauxRupture(1, 10), 0.001);
        assertEquals(0.0, RegleStock.tauxRupture(0, 0), 0.001);   // pas de stock : pas de division par zéro
    }

    @Test
    public void lesTaillesSontRangeesParFamilleDansLesFiltres() {
        assertEquals("De XS à XXL", Format.familleDeTaille("XXL"));
        assertEquals("Pointures", Format.familleDeTaille("42"));
        assertEquals("Pointures", Format.familleDeTaille("39-42"));
        assertEquals("Pointures", Format.familleDeTaille("40/41"));
        assertEquals("Enfant", Format.familleDeTaille("8 ans"));
        assertEquals("Matériel", Format.familleDeTaille("T5"));
        assertEquals("Matériel", Format.familleDeTaille("20 pouces"));
        assertNull("« Unique » n'est pas un choix", Format.familleDeTaille("Unique"));
    }

    @Test
    public void laRegletteDePrixVaDuMoinsCherAuPlusCherSansReculer() {
        for (double[] rayon : new double[][]{{2.5, 2599.99}, {74.99, 349.99}, {10, 12}, {15, 15}, {0, 0}}) {
            assertEquals(Math.floor(rayon[0]), Format.prixReglette(0, rayon[0], rayon[1]), 0);
            assertEquals(Math.ceil(rayon[1]), Format.prixReglette(100, rayon[0], rayon[1]), 0);
            for (int g = 1; g <= 100; g++) {
                assertTrue(Format.prixReglette(g, rayon[0], rayon[1]) >= Format.prixReglette(g - 1, rayon[0], rayon[1]));
            }
        }
        assertTrue("la moitié de la réglette reste sous 500 €", Format.prixReglette(50, 2.5, 2599.99) < 500);
    }
}
