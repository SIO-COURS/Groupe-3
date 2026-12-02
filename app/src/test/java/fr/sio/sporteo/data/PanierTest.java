package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import fr.sio.sporteo.model.LignePanier;
import fr.sio.sporteo.model.Variante;

/**
 * Le panier refuse les articles en rupture de stock (EF-C-08), même si quelqu'un contourne le bouton grisé.
 * Tous ces tests sont annulés à la fin : le panier d'Emma et le stock retrouvent leur état de départ.
 */
public class PanierTest extends BaseDeTest {

    private static int dansLePanier(Connection c, int idVariante) throws SQLException {
        Integer n = Sql.premier(c, "SELECT QUANTITE FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ? AND ID_VARIANT = ?",
                rs -> rs.getInt(1), CLIENT_PARIS, idVariante);
        return n == null ? 0 : n;
    }

    private static void viderPanier(Connection c) throws SQLException {
        Sql.executer(c, "DELETE FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ?", CLIENT_PARIS);
    }

    private static void ajoutRefuse(Connection c, int idVariante, int quantite, String debutDuMessage) throws SQLException {
        try {
            PanierDao.ajouter(c, CLIENT_PARIS, idVariante, quantite);
            fail("L'ajout aurait dû être refusé");
        } catch (StockInsuffisantException attendu) {
            assertTrue(attendu.getMessage(), attendu.getMessage().startsWith(debutDuMessage));
        }
    }

    @Test
    public void unArticleEnRuptureNEntrePasDansLePanier() throws Exception {
        // Run Light 42 Bleu est à 0 dans tous les magasins.
        enTransactionAnnulee(c -> {
            viderPanier(c);
            ajoutRefuse(c, RUN_LIGHT_42_BLEU, 1, "Rupture de stock");
            assertEquals("rien n'a été ajouté", 0, dansLePanier(c, RUN_LIGHT_42_BLEU));
        });
    }

    @Test
    public void unArticleEnStockEntreDansLePanier() throws Exception {
        enTransactionAnnulee(c -> {
            viderPanier(c);
            PanierDao.ajouter(c, CLIENT_PARIS, ROAD_PRO_42_NOIR, 1);
            PanierDao.ajouter(c, CLIENT_PARIS, ROAD_PRO_42_NOIR, 1);
            assertEquals("les quantités s'additionnent", 2, dansLePanier(c, ROAD_PRO_42_NOIR));
        });
    }

    @Test
    public void onNePeutPasDepasserLeStockDuMagasinLeMieuxFourni() throws Exception {
        enTransactionAnnulee(c -> {
            viderPanier(c);
            int max = PanierDao.stockMaximum(c, ROAD_PRO_42_NOIR);
            PanierDao.ajouter(c, CLIENT_PARIS, ROAD_PRO_42_NOIR, max);
            ajoutRefuse(c, ROAD_PRO_42_NOIR, 1, "Stock insuffisant");
            assertEquals(max, dansLePanier(c, ROAD_PRO_42_NOIR));
        });
    }

    @Test
    public void leBoutonPlusEstAussiLimiteMaisOnPeutToujoursDiminuer() throws Exception {
        enTransactionAnnulee(c -> {
            viderPanier(c);
            PanierDao.ajouter(c, CLIENT_PARIS, ROAD_PRO_42_NOIR, 3);
            // Entre-temps, tout le stock est vendu.
            Sql.executer(c, "UPDATE STOCK SET QUANTITE = 0 WHERE ID_VARIANT = ?", ROAD_PRO_42_NOIR);
            try {
                PanierDao.modifierQuantite(c, CLIENT_PARIS, ROAD_PRO_42_NOIR, 4);
                fail("Augmenter aurait dû être refusé");
            } catch (StockInsuffisantException attendu) {
                // c'est le comportement voulu
            }
            PanierDao.modifierQuantite(c, CLIENT_PARIS, ROAD_PRO_42_NOIR, 2);
            assertEquals("diminuer reste possible", 2, dansLePanier(c, ROAD_PRO_42_NOIR));
            List<LignePanier> panier = PanierDao.lister(c, CLIENT_PARIS);
            assertTrue("la ligne est signalée en rupture", panier.get(0).enRupture());
            PanierDao.modifierQuantite(c, CLIENT_PARIS, ROAD_PRO_42_NOIR, 0);
            assertEquals("0 retire l'article", 0, dansLePanier(c, ROAD_PRO_42_NOIR));
        });
    }

    @Test
    public void laFicheProduitSaitQuellesTaillesSontEpuisees() throws Exception {
        // Run Light : le 42 Bleu est épuisé, le 41 Bleu est en stock à Paris.
        boolean trouveEpuise = false;
        boolean trouveEnStock = false;
        for (Variante v : CatalogueDao.listerVariantes(2)) {
            trouveEpuise |= v.getId() == RUN_LIGHT_42_BLEU && v.enRupture();
            trouveEnStock |= v.getTaille().equals("41") && !v.enRupture();
        }
        assertTrue("42 Bleu barré", trouveEpuise);
        assertTrue("41 Bleu proposé", trouveEnStock);
        assertFalse("le produit lui-même n'est pas en rupture", CatalogueDao.getProduit(2).enRupture());
    }
}
