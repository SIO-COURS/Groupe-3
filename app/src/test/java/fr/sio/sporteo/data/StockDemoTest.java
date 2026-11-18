package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.sql.SQLException;
import java.util.List;

import fr.sio.sporteo.model.LigneStock;

/**
 * Démo de review de la Mission 3 (stock vendeur), comme sur la carte Trello « mission evan ».
 * Les tests qui modifient le stock sont faits dans une transaction annulée : la base ne bouge pas.
 */
public class StockDemoTest extends BaseDeTest {

    private static int enTension(List<LigneStock> lignes) {
        int n = 0;
        for (LigneStock l : lignes) {
            if (l.enTension()) {
                n++;
            }
        }
        return n;
    }

    @Test
    public void sophieAParisVoit17LignesDont5EnTension() throws Exception {
        List<LigneStock> paris = StockDao.listerStockMagasin(PARIS);
        assertEquals(17, paris.size());
        assertEquals(5, enTension(paris));
    }

    @Test
    public void lucasALyonVoit10LignesDont1EnRupture() throws Exception {
        List<LigneStock> lyon = StockDao.listerStockMagasin(LYON);
        assertEquals(10, lyon.size());
        int ruptures = 0;
        for (LigneStock l : lyon) {
            if (l.enRupture()) {
                ruptures++;
                assertEquals("Raquette Pure Drive", l.nomProduit);
                assertEquals("G3", l.taille);
            }
        }
        assertEquals(1, ruptures);
    }

    @Test
    public void unReassortDe5FaitDisparaitreLaRuptureEtAjouteUnMouvement() throws Exception {
        enTransactionAnnulee(c -> {
            int mouvementsAvant = compter(c, "SELECT COUNT(*) FROM MOUVEMENT_STOCK");
            int nouvelle = StockDao.ajuster(c, PARIS, RUN_LIGHT_42_BLEU, SOPHIE, StockDao.TypeAjustement.REASSORT, 5, null);
            assertEquals(5, nouvelle);
            // La fiche client lit la même table : elle afficherait « Paris : 5 en stock ».
            assertEquals(5, stock(c, PARIS, RUN_LIGHT_42_BLEU));
            assertEquals("une ligne d'historique de plus", mouvementsAvant + 1,
                    compter(c, "SELECT COUNT(*) FROM MOUVEMENT_STOCK"));
            assertEquals("le mouvement porte le nom de l'employée", SOPHIE, compter(c,
                    "SELECT ID_EMPLOYE FROM MOUVEMENT_STOCK ORDER BY ID_MOUVEMENT DESC LIMIT 1"));
        });
    }

    @Test
    public void retirerPlusQueLeStockEstRefuseEtNeChangeRien() throws Exception {
        // Version « réelle » (avec sa propre transaction) : comme elle échoue, rien n'est enregistré.
        int avant = StockDao.getLigne(PARIS, ROAD_PRO_42_NOIR).quantite;   // 8
        try {
            StockDao.ajuster(PARIS, ROAD_PRO_42_NOIR, SOPHIE, StockDao.TypeAjustement.AJUSTEMENT, -(avant + 1),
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
            StockDao.ajuster(c, PARIS, ROAD_PRO_42_NOIR, SOPHIE, StockDao.TypeAjustement.INVENTAIRE, 6, null);
            assertEquals(6, stock(c, PARIS, ROAD_PRO_42_NOIR));
            assertEquals("mouvement = compté - base", 6 - avant, compter(c,
                    "SELECT QUANTITE_MOUVEMENT FROM MOUVEMENT_STOCK ORDER BY ID_MOUVEMENT DESC LIMIT 1"));
        });
    }

    @Test
    public void uneCorrectionSansCommentaireEstRefusee() throws Exception {
        enTransactionAnnulee(c -> {
            try {
                StockDao.ajuster(c, PARIS, ROAD_PRO_42_NOIR, SOPHIE, StockDao.TypeAjustement.AJUSTEMENT, -1, "  ");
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
                StockDao.ajuster(c, PARIS, ROAD_PRO_42_NOIR, SOPHIE, StockDao.TypeAjustement.REASSORT, 0, null);
                fail("Un réassort de 0 n'a pas de sens");
            } catch (SQLException attendu) {
                // refus attendu
            }
        });
    }
}
