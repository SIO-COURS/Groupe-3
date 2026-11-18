package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.model.DispoMagasin;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;

/**
 * Démo de review de la Mission 2 (catalogue client), exactement comme sur la carte Trello
 * « Mission mohamed » : si ces tests passent, la démo devant le client passera aussi.
 */
public class CatalogueDemoTest extends BaseDeTest {

    private static Rubrique univers(String nom) throws Exception {
        for (Rubrique u : CatalogueDao.listerUnivers()) {
            if (u.getNom().equals(nom)) {
                return u;
            }
        }
        throw new AssertionError("Univers introuvable : " + nom);
    }

    private static List<String> noms(List<Produit> produits) {
        List<String> noms = new ArrayList<>();
        for (Produit p : produits) {
            noms.add(p.getNom());
        }
        return noms;
    }

    @Test
    public void lesSeptUniversSAffichent() throws Exception {
        assertEquals(7, CatalogueDao.listerUnivers().size());
    }

    @Test
    public void runningContientTroisProduits() throws Exception {
        // On parcourt toutes les catégories de Running et on additionne leurs produits.
        int total = 0;
        for (Rubrique categorie : CatalogueDao.listerCategories(univers("Running").getId())) {
            FiltreProduit filtre = new FiltreProduit();
            filtre.idCategorie = categorie.getId();
            total += CatalogueDao.listerProduits(filtre).size();
        }
        assertEquals(3, total);
    }

    @Test
    public void laRechercheChaussuresTrouveTroisProduits() throws Exception {
        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = "chaussures";
        assertEquals(3, CatalogueDao.listerProduits(filtre).size());
    }

    @Test
    public void unProduitRetireNApparaitNullePart() throws Exception {
        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = "Coupe-vent";
        assertTrue(CatalogueDao.listerProduits(filtre).isEmpty());
        assertNull("sa fiche ne s'ouvre pas non plus", CatalogueDao.getProduit(10));
    }

    @Test
    public void roadPro42NoirEstEnStockAParisEtALyon() throws Exception {
        // Attendu : « Lyon : 4 en stock · Paris : 8 en stock »
        List<DispoMagasin> dispo = CatalogueDao.listerDispo(ROAD_PRO_42_NOIR);
        assertEquals(2, dispo.size());
        assertTrue(dispo.get(0).getNomMagasin().contains("Lyon"));
        assertEquals(4, dispo.get(0).getQuantite());
        assertTrue(dispo.get(1).getNomMagasin().contains("Paris"));
        assertEquals(8, dispo.get(1).getQuantite());
    }

    @Test
    public void runLight42BleuEstEnRupturePartout() throws Exception {
        // 0 à Paris, et aucune ligne à Lyon (= 0 grâce au LEFT JOIN) : bouton panier grisé.
        for (DispoMagasin d : CatalogueDao.listerDispo(RUN_LIGHT_42_BLEU)) {
            assertEquals("rupture attendue à " + d.getNomMagasin(), 0, d.getQuantite());
        }
    }

    @Test
    public void lesFiltresTailleCouleurEtDisponibilitePortentSurLaMemeVariante() throws Exception {
        // Run Light existe en 42 Bleu (rupture partout) et en 41 Bleu (en stock à Paris).
        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = "Run Light";
        filtre.taille = "42";
        filtre.couleur = "Bleu";
        assertEquals("le 42 Bleu existe", 1, CatalogueDao.listerProduits(filtre).size());
        filtre.disponibleSeulement = true;
        assertTrue("mais il n'est disponible nulle part", CatalogueDao.listerProduits(filtre).isEmpty());
        filtre.taille = "41";
        assertEquals("le 41 Bleu, lui, est disponible", 1, CatalogueDao.listerProduits(filtre).size());
    }

    @Test
    public void lePrixMaxEtLaMarqueFiltrent() throws Exception {
        FiltreProduit filtre = new FiltreProduit();
        filtre.prixMax = 30.0;
        for (Produit p : CatalogueDao.listerProduits(filtre)) {
            assertTrue(p.getNom() + " coûte plus de 30 €", p.getPrix() <= 30.0);
        }
        filtre.prixMax = null;
        filtre.texte = "chaussures";
        List<String> tous = noms(CatalogueDao.listerProduits(filtre));
        assertTrue(tous.contains("Chaussures Road Pro"));
        assertFalse(tous.contains("Ballon de football T5"));
    }
}
