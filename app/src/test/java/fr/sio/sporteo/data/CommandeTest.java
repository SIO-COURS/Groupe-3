package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.sql.SQLException;
import java.util.Collections;

import fr.sio.sporteo.model.LignePanier;
import fr.sio.sporteo.model.StatutCommande;

/**
 * Commandes et ventes : le stock baisse, la commande est créée, et surtout on ne vend JAMAIS
 * un article qui n'existe plus (« zéro survente », ENF-01).
 */
public class CommandeTest extends BaseDeTest {

    /** Une ligne de vente : 1 ou plusieurs articles d'une variante. */
    private static LignePanier article(int idVariante, int quantite) {
        return new LignePanier(idVariante, 0, "article de test", "-", "-", 0, quantite);
    }

    private static int nombreDeCommandes() throws SQLException {
        return Sql.premier("SELECT COUNT(*) FROM COMMANDE", rs -> rs.getInt(1));
    }

    @Test
    public void laCommandeEnLigneRetireLeStockEtVideLePanier() throws Exception {
        enTransactionAnnulee(c -> {
            // Léa met 2 Pegasus 42 en 42 Noir dans son panier, puis paie avec retrait à Paris.
            Sql.executer(c, "DELETE FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ?", CLIENT_PARIS);
            Sql.executer(c, "INSERT INTO LIGNE_PANIER (ID_UTILISATEUR, ID_VARIANT, QUANTITE) VALUES (?, ?, 2)",
                    CLIENT_PARIS, PEGASUS_42_NOIR);
            int avant = stock(c, PARIS, PEGASUS_42_NOIR);
            int idCommande = CommandeDao.passerCommandeClient(c, CLIENT_PARIS, PARIS);

            assertEquals("le stock baisse de 2", avant - 2, stock(c, PARIS, PEGASUS_42_NOIR));
            assertEquals("le panier est vidé", 0, compter(c, "SELECT COUNT(*) FROM LIGNE_PANIER WHERE ID_UTILISATEUR = ?",
                    CLIENT_PARIS));
            assertEquals("la commande est payée", "PAYEE", Sql.premier(c,
                    "SELECT STATUT FROM COMMANDE WHERE ID_COMMANDE = ?", rs -> rs.getString(1), idCommande));
            // Le prix enregistré est celui de la base : 116,66 € HT + 20 % de TVA = 139,99 € TTC.
            assertEquals(11666, compter(c, "SELECT ROUND(PRIX_UNITAIRE_HT * 100) FROM LIGNE_COMMANDE WHERE ID_COMMANDE = ?",
                    idCommande));
            assertEquals(13999, compter(c, "SELECT ROUND(PRIX_UNITAIRE_TTC * 100) FROM LIGNE_COMMANDE WHERE ID_COMMANDE = ?",
                    idCommande));
            assertEquals("une ligne d'historique « VENTE »", 1, compter(c,
                    "SELECT COUNT(*) FROM MOUVEMENT_STOCK WHERE TYPE_MOUVEMENT = 'VENTE' AND COMMENTAIRE LIKE ?",
                    "Commande n°" + idCommande + " %"));
        });
    }

    @Test
    public void onNeVendPasUnArticleEnRupture() throws Exception {
        // Gel-Nimbus 28 en 42 Bleu est à 0 à Paris : la vente doit être refusée ET rien ne doit être enregistré.
        int commandesAvant = nombreDeCommandes();
        try {
            CommandeDao.creerVenteMagasin(VENDEUR_PARIS, PARIS, null,
                    Collections.singletonList(article(NIMBUS_42_BLEU, 1)), CommandeDao.PAIEMENT_CB, true);
            fail("La vente aurait dû être refusée");
        } catch (StockInsuffisantException attendu) {
            // c'est le comportement voulu
        }
        assertEquals("aucune commande créée (tout a été annulé)", commandesAvant, nombreDeCommandes());
    }

    @Test
    public void siUnSeulArticleManqueToutLaVenteEstAnnulee() throws Exception {
        // 1 Pegasus 42 (en stock) + 1 Gel-Nimbus 28 en 42 Bleu (rupture) : la vente entière est refusée,
        // et le stock du Pegasus 42 n'a pas bougé (tout ou rien).
        int pegasusAvant = StockDao.getLigne(PARIS, PEGASUS_42_NOIR).quantite;
        try {
            CommandeDao.creerVenteMagasin(VENDEUR_PARIS, PARIS, CLIENT_PARIS, java.util.Arrays.asList(
                    article(PEGASUS_42_NOIR, 1), article(NIMBUS_42_BLEU, 1)), CommandeDao.PAIEMENT_ESPECES, true);
            fail("La vente aurait dû être refusée");
        } catch (StockInsuffisantException attendu) {
            // attendu
        }
        assertEquals(pegasusAvant, StockDao.getLigne(PARIS, PEGASUS_42_NOIR).quantite);
    }

    @Test
    public void laVenteEnMagasinEstRemiseToutDeSuite() throws Exception {
        enTransactionAnnulee(c -> {
            int id = CommandeDao.creerVenteMagasin(c, VENDEUR_PARIS, PARIS, null,
                    Collections.singletonList(article(PEGASUS_42_NOIR, 1)), CommandeDao.PAIEMENT_ESPECES, true);
            assertEquals("TERMINEE", Sql.premier(c, "SELECT STATUT FROM COMMANDE WHERE ID_COMMANDE = ?",
                    rs -> rs.getString(1), id));
            assertEquals(VENDEUR_PARIS, compter(c, "SELECT ID_VENDEUR FROM COMMANDE WHERE ID_COMMANDE = ?", id));
        });
    }

    @Test
    public void lAnnulationRemetLesArticlesEnStock() throws Exception {
        enTransactionAnnulee(c -> {
            int avant = stock(c, PARIS, PEGASUS_42_NOIR);
            int id = CommandeDao.creerVenteMagasin(c, VENDEUR_PARIS, PARIS, CLIENT_PARIS,
                    Collections.singletonList(article(PEGASUS_42_NOIR, 2)), CommandeDao.PAIEMENT_CB, false);
            assertEquals(avant - 2, stock(c, PARIS, PEGASUS_42_NOIR));
            CommandeDao.changerStatut(c, id, StatutCommande.ANNULEE, VENDEUR_PARIS, null);
            assertEquals("les 2 articles sont revenus en rayon", avant, stock(c, PARIS, PEGASUS_42_NOIR));
        });
    }

    @Test
    public void onNePeutPasSauterUneEtape() throws Exception {
        enTransactionAnnulee(c -> {
            int id = CommandeDao.creerVenteMagasin(c, VENDEUR_PARIS, PARIS, CLIENT_PARIS,
                    Collections.singletonList(article(PEGASUS_42_NOIR, 1)), CommandeDao.PAIEMENT_CB, false);  // PAYEE
            try {
                CommandeDao.changerStatut(c, id, StatutCommande.TERMINEE, VENDEUR_PARIS, null);
                fail("PAYEE -> TERMINEE saute l'étape « préparée »");
            } catch (SQLException attendu) {
                assertTrue(attendu.getMessage().startsWith("Impossible de passer"));
            }
            CommandeDao.changerStatut(c, id, StatutCommande.PREPAREE, VENDEUR_PARIS, null);
            CommandeDao.changerStatut(c, id, StatutCommande.TERMINEE, VENDEUR_PARIS, null);
        });
    }
}
