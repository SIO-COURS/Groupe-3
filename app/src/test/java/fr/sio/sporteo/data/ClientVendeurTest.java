package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.model.Commande;

/**
 * Un vendeur n'a accès qu'à son magasin : ses clients (ceux qui l'ont choisi comme magasin préféré)
 * et leurs achats dans ce magasin. Les clients se retrouvent par leur numéro.
 */
public class ClientVendeurTest extends BaseDeTest {

    @Test
    public void leVendeurDeParisNeVoitQueLesClientsDeParis() throws Exception {
        List<ClientResume> paris = ClientDao.rechercherClients(PARIS, "");
        assertEquals(1, paris.size());
        assertEquals(CLIENT_PARIS, paris.get(0).id);
        assertEquals(Integer.valueOf(PARIS), paris.get(0).idMagasinPrefere);
        List<ClientResume> lyon = ClientDao.rechercherClients(LYON, "");
        assertEquals(1, lyon.size());
        assertEquals(CLIENT_LYON, lyon.get(0).id);
        assertEquals("la direction voit tout le monde", 2, ClientDao.rechercherClients(null, "").size());
    }

    @Test
    public void onRetrouveUnClientParSonNumero() throws Exception {
        assertEquals(CLIENT_PARIS, ClientDao.rechercherClients(PARIS, "4").get(0).id);
        assertEquals(CLIENT_PARIS, ClientDao.rechercherClients(PARIS, "000004").get(0).id);
        assertEquals("par son téléphone", CLIENT_PARIS, ClientDao.rechercherClients(PARIS, "0639982001").get(0).id);
        assertTrue("le client de Lyon reste invisible à Paris", ClientDao.rechercherClients(PARIS, "5").isEmpty());
    }

    @Test
    public void laFicheDUnClientDUnAutreMagasinNeSOuvrePas() throws Exception {
        assertNotNull(ClientDao.ficheClient(CLIENT_PARIS, PARIS));
        assertNull(ClientDao.ficheClient(CLIENT_PARIS, LYON));
        assertNotNull("la direction ouvre toutes les fiches", ClientDao.ficheClient(CLIENT_PARIS, null));
    }

    @Test
    public void leVendeurNeVoitQueLesAchatsFaitsDansSonMagasin() throws Exception {
        List<Commande> ici = CommandeDao.listerCommandesClient(CLIENT_PARIS, PARIS);
        assertTrue(ici.size() > 0);
        for (Commande c : ici) {
            assertEquals(PARIS, c.idMagasin);
        }
        assertEquals("le nombre affiché sur la fiche correspond", ClientDao.ficheClient(CLIENT_PARIS, PARIS).nbCommandes,
                compter("SELECT COUNT(*) FROM COMMANDE WHERE ID_CLIENT = ? AND ID_MAGASIN = ? AND STATUT <> 'ANNULEE'",
                        CLIENT_PARIS, PARIS));
    }

    @Test
    public void lesCommandesSontDansLOrdreChronologique() throws Exception {
        List<Commande> recentes = CommandeDao.listerCommandesMagasin(PARIS, null, true);
        for (int i = 1; i < recentes.size(); i++) {
            assertTrue(!recentes.get(i - 1).date.before(recentes.get(i).date));
        }
        List<Commande> anciennes = CommandeDao.listerCommandesMagasin(PARIS, null, false);
        assertEquals(recentes.get(recentes.size() - 1).id, anciennes.get(0).id);
    }

    @Test
    public void unClientChoisitSonMagasinPrefere() throws Exception {
        enTransactionAnnulee(c -> {
            Sql.executer(c, "UPDATE CLIENT SET ID_MAGASIN_PREFERE = ? WHERE ID_UTILISATEUR = ?", LYON, CLIENT_PARIS);
            assertEquals("il apparaît alors chez les vendeurs de Lyon", 2, compter(c,
                    "SELECT COUNT(*) FROM CLIENT WHERE ID_MAGASIN_PREFERE = ?", LYON));
        });
    }
}
