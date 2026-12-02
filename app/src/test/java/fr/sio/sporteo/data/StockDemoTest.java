package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.sql.SQLException;
import java.util.List;

import fr.sio.sporteo.model.LigneStock;

/**
 * Stock vendeur (Mission 3). Les tests qui modifient le stock sont faits dans une transaction annulée :
 * la base ne bouge pas.
 */
public class StockDemoTest extends BaseDeTest {

    @Test
    public void unVendeurNeVoitQueLeStockDeSonMagasin() throws Exception {
        List<LigneStock> paris = StockDao.listerStockMagasin(PARIS);
        assertEquals(compter("SELECT COUNT(*) FROM STOCK s JOIN VARIANT v ON v.ID_VARIANT = s.ID_VARIANT"
                + " JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT WHERE s.ID_MAGASIN = ? AND p.ACTIF_PRODUIT = 1", PARIS),
                paris.size());
        for (LigneStock l : paris) {
            assertEquals(PARIS, l.idMagasin);
        }
    }

    @Test
    public void environUneCentaineDArticlesEnTensionParMagasin() throws Exception {
        // L'écran Stock est pensé pour ce volume : pastilles, recherche, tri par urgence
        for (int magasin : new int[]{PARIS, LYON}) {
            List<LigneStock> tension = StockDao.listerEnTension(magasin);
            assertTrue("en tension : " + tension.size(), tension.size() >= 50);
            for (LigneStock l : tension) {
                assertTrue(l.enTension());
                assertEquals(magasin, l.idMagasin);
            }
        }
    }

    @Test
    public void laSommeDesMouvementsRedonneLeStock() throws Exception {
        assertEquals("lignes de stock en désaccord avec leur historique", 0, compter("SELECT COUNT(*) FROM STOCK s"
                + " WHERE s.QUANTITE <> (SELECT COALESCE(SUM(m.QUANTITE_MOUVEMENT), 0) FROM MOUVEMENT_STOCK m"
                + " WHERE m.ID_MAGASIN = s.ID_MAGASIN AND m.ID_VARIANT = s.ID_VARIANT)"));
    }

    @Test
    public void unReassortDe5FaitDisparaitreLaRuptureEtAjouteUnMouvement() throws Exception {
        enTransactionAnnulee(c -> {
            int mouvementsAvant = compter(c, "SELECT COUNT(*) FROM MOUVEMENT_STOCK");
            int nouvelle = StockDao.ajuster(c, PARIS, RUN_LIGHT_42_BLEU, VENDEUR_PARIS,
                    StockDao.TypeAjustement.REASSORT, 5, null);
            assertEquals(5, nouvelle);
            // La fiche client lit la même table : elle afficherait « Paris : 5 en stock ».
            assertEquals(5, stock(c, PARIS, RUN_LIGHT_42_BLEU));
            assertEquals("une ligne d'historique de plus", mouvementsAvant + 1,
                    compter(c, "SELECT COUNT(*) FROM MOUVEMENT_STOCK"));
            assertEquals("le mouvement porte le nom du vendeur", VENDEUR_PARIS, compter(c,
                    "SELECT ID_EMPLOYE FROM MOUVEMENT_STOCK ORDER BY ID_MOUVEMENT DESC LIMIT 1"));
        });
    }

    @Test
    public void retirerPlusQueLeStockEstRefuseEtNeChangeRien() throws Exception {
        // Version « réelle » (avec sa propre transaction) : comme elle échoue, rien n'est enregistré.
        int avant = StockDao.getLigne(PARIS, ROAD_PRO_42_NOIR).quantite;   // 8
        try {
            StockDao.ajuster(PARIS, ROAD_PRO_42_NOIR, VENDEUR_PARIS, StockDao.TypeAjustement.AJUSTEMENT, -(avant + 1),
                    "Test : retrait impossible");
            fail("Le retrait aurait dû être refusé");
        } catch (StockInsuffisantException attendu) {
            assertTrue(attendu.getMessage().startsWith("Stock insuffisant"));
        }
        assertEquals("stock inchangé", avant, StockDao.getLigne(PARIS, ROAD_PRO_42_NOIR).quantite);
    }

    @Test
    public void lInventaireEnregistreLaDifferenceEntreCompteEtBase() throws Exception {
        enTransactionAnnulee(c -> {
            int avant = stock(c, PARIS, ROAD_PRO_42_NOIR);          // 8
            StockDao.ajuster(c, PARIS, ROAD_PRO_42_NOIR, VENDEUR_PARIS, StockDao.TypeAjustement.INVENTAIRE, 6, null);
            assertEquals(6, stock(c, PARIS, ROAD_PRO_42_NOIR));
            assertEquals("mouvement = compté - base", 6 - avant, compter(c,
                    "SELECT QUANTITE_MOUVEMENT FROM MOUVEMENT_STOCK ORDER BY ID_MOUVEMENT DESC LIMIT 1"));
        });
    }

    @Test
    public void uneCorrectionSansCommentaireEstRefusee() throws Exception {
        enTransactionAnnulee(c -> {
            try {
                StockDao.ajuster(c, PARIS, ROAD_PRO_42_NOIR, VENDEUR_PARIS, StockDao.TypeAjustement.AJUSTEMENT, -1, "  ");
                fail("Le commentaire est obligatoire");
            } catch (SQLException attendu) {
                assertTrue(attendu.getMessage().contains("commentaire"));
            }
        });
    }

    @Test
    public void unReassortDeZeroOuNegatifEstRefuse() throws Exception {
        enTransactionAnnulee(c -> {
            try {
                StockDao.ajuster(c, PARIS, ROAD_PRO_42_NOIR, VENDEUR_PARIS, StockDao.TypeAjustement.REASSORT, 0, null);
                fail("Un réassort de 0 n'a pas de sens");
            } catch (SQLException attendu) {
                // refus attendu
            }
        });
    }
}
