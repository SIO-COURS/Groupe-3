package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.model.DispoMagasin;
import fr.sio.sporteo.model.Facettes;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;

/**
 * Catalogue client (Mission 2) : rayons à 3 niveaux, recherche, filtres précis, tri, photos, prix HT + TVA.
 */
public class CatalogueDemoTest extends BaseDeTest {

    private static Rubrique trouver(List<Rubrique> liste, String nom) {
        for (Rubrique r : liste) {
            if (r.getNom().equals(nom)) {
                return r;
            }
        }
        throw new AssertionError("Rayon introuvable : " + nom);
    }

    /** La sous-catégorie d'un produit (« Chaussures route » pour Gel-Nimbus 28). */
    private static int rayonDe(int idProduit) throws Exception {
        return compter("SELECT ID_SOUS_CATEGORIE FROM PRODUIT WHERE ID_PRODUIT = ?", idProduit);
    }

    private static List<String> noms(List<Produit> produits) {
        List<String> noms = new ArrayList<>();
        for (Produit p : produits) {
            noms.add(p.getNom());
        }
        return noms;
    }

    @Test
    public void lesSeptUniversSAffichentAvecUnePhoto() throws Exception {
        List<Rubrique> univers = CatalogueDao.listerUnivers();
        assertEquals(7, univers.size());
        for (Rubrique u : univers) {
            assertTrue(u.getNom() + " a une photo", u.getImage() != null && u.getImage().startsWith("https://"));
            assertTrue(u.getNom() + " contient des produits", u.getNbProduits() > 10);
        }
    }

    @Test
    public void cyclismeCasquesContientDesSousCategories() throws Exception {
        Rubrique cyclisme = trouver(CatalogueDao.listerUnivers(), "Cyclisme");
        Rubrique casques = trouver(CatalogueDao.listerCategories(cyclisme.getId()), "Casques");
        List<Rubrique> sousCategories = CatalogueDao.listerSousCategories(casques.getId());
        trouver(sousCategories, "Casques route");
        Rubrique vtt = trouver(sousCategories, "Casques VTT");
        FiltreProduit filtre = new FiltreProduit();
        filtre.idSousCategorie = vtt.getId();
        List<Produit> produits = CatalogueDao.listerProduits(filtre);
        assertEquals(vtt.getNbProduits(), produits.size());
        for (Produit p : produits) {
            assertEquals("Casques VTT", p.getSousCategorie());
            assertEquals("Casques", p.getCategorie());
            assertEquals("Cyclisme", p.getUnivers());
        }
    }

    @Test
    public void toutLeCatalogueEnVenteADesPhotos() throws Exception {
        assertEquals("produits en vente sans photo", 0,
                compter("SELECT COUNT(*) FROM PRODUIT WHERE ACTIF_PRODUIT = 1 AND IMAGE_PRODUIT IS NULL"));
        assertEquals("photos sans auteur ni licence", 0,
                compter("SELECT COUNT(*) FROM PRODUIT WHERE IMAGE_PRODUIT IS NOT NULL AND CREDIT_IMAGE IS NULL"));
        assertTrue("un vrai gros catalogue", compter("SELECT COUNT(*) FROM PRODUIT WHERE ACTIF_PRODUIT = 1") > 300);
    }

    @Test
    public void laRechercheCherchePartoutDansLesRayons() throws Exception {
        // « casque vtt » : les deux mots doivent se trouver dans le nom, la marque ou les rayons du produit
        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = "casque vtt";
        List<Produit> trouves = CatalogueDao.listerProduits(filtre);
        assertFalse(trouves.isEmpty());
        for (Produit p : trouves) {
            String tout = (p.getNom() + " " + p.getSousCategorie() + " " + p.getCategorie()).toLowerCase();
            assertTrue(p.getNom(), tout.contains("casque") && tout.contains("vtt"));
        }
        List<Rubrique> rayons = CatalogueDao.listerRayonsTrouves(filtre);
        assertEquals("les pastilles de rayons montrent où sont les résultats", "Casques VTT", rayons.get(0).getNom());
    }

    @Test
    public void unProduitRetireNApparaitNullePart() throws Exception {
        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = "coupe-vent de running 2024";
        assertTrue(CatalogueDao.listerProduits(filtre).isEmpty());
        int retire = compter("SELECT ID_PRODUIT FROM PRODUIT WHERE ACTIF_PRODUIT = 0 LIMIT 1");
        assertNull("sa fiche ne s'ouvre pas non plus", CatalogueDao.getProduit(retire));
    }

    @Test
    public void pegasus42NoirEstEnStockAParisEtALyon() throws Exception {
        // Attendu : « Lyon : 4 en stock · Paris : 8 en stock »
        List<DispoMagasin> dispo = CatalogueDao.listerDispo(PEGASUS_42_NOIR);
        assertEquals(2, dispo.size());
        assertTrue(dispo.get(0).getNomMagasin().contains("Lyon"));
        assertEquals(LYON, dispo.get(0).getIdMagasin());
        assertEquals(4, dispo.get(0).getQuantite());
        assertTrue(dispo.get(1).getNomMagasin().contains("Paris"));
        assertEquals(8, dispo.get(1).getQuantite());
    }

    @Test
    public void nimbus42BleuEstEnRupturePartout() throws Exception {
        for (DispoMagasin d : CatalogueDao.listerDispo(NIMBUS_42_BLEU)) {
            assertEquals("rupture attendue à " + d.getNomMagasin(), 0, d.getQuantite());
        }
    }

    @Test
    public void lesFiltresTailleCouleurEtDisponibilitePortentSurLaMemeVariante() throws Exception {
        // Gel-Nimbus 28 existe en 42 Bleu (rupture partout) et en 41 Bleu (en stock à Paris seulement).
        FiltreProduit filtre = new FiltreProduit();
        filtre.idSousCategorie = rayonDe(NIMBUS);
        filtre.texte = "Gel-Nimbus 28";
        filtre.taille = "42";
        filtre.couleur = "Bleu";
        assertEquals("le 42 Bleu existe", 1, CatalogueDao.listerProduits(filtre).size());
        filtre.disponibleSeulement = true;
        assertTrue("mais il n'est disponible nulle part", CatalogueDao.listerProduits(filtre).isEmpty());
        filtre.taille = "41";
        assertEquals("le 41 Bleu, lui, est disponible", 1, CatalogueDao.listerProduits(filtre).size());
        filtre.idMagasinDispo = LYON;
        assertTrue("mais pas dans le magasin de Lyon", CatalogueDao.listerProduits(filtre).isEmpty());
        filtre.idMagasinDispo = PARIS;
        assertEquals("il l'est à Paris", 1, CatalogueDao.listerProduits(filtre).size());
    }

    @Test
    public void lesFiltresDePrixDePublicDeMarqueEtDeNoteSontRespectes() throws Exception {
        FiltreProduit filtre = new FiltreProduit();
        filtre.prixMin = 20.0;
        filtre.prixMax = 50.0;
        filtre.publicCible = "Femme";
        filtre.noteMin = 3;
        List<Produit> produits = CatalogueDao.listerProduits(filtre);
        assertFalse(produits.isEmpty());
        for (Produit p : produits) {
            assertTrue(p.getNom() + " : prix hors fourchette", p.getPrix() >= 20.0 && p.getPrix() <= 50.0);
            assertEquals("Femme", p.getPublic());
            assertTrue(p.getNom() + " : note trop basse", p.getNote() >= 3);
        }
        FiltreProduit nike = new FiltreProduit();
        nike.texte = "running route";
        nike.idMarque = compter("SELECT ID_MARQUE FROM MARQUE WHERE NOM_MARQUE = 'Nike'");
        assertTrue(noms(CatalogueDao.listerProduits(nike)).contains("Chaussures de running route homme Nike Pegasus 42"));
        for (Produit p : CatalogueDao.listerProduits(nike)) {
            assertEquals("Nike", p.getMarque());
        }
    }

    @Test
    public void leTriParPrixEstCroissantOuDecroissant() throws Exception {
        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = "chaussures";
        filtre.tri = FiltreProduit.Tri.PRIX_CROISSANT;
        List<Produit> croissant = CatalogueDao.listerProduits(filtre);
        for (int i = 1; i < croissant.size(); i++) {
            assertTrue(croissant.get(i - 1).getPrix() <= croissant.get(i).getPrix());
        }
        filtre.tri = FiltreProduit.Tri.PRIX_DECROISSANT;
        List<Produit> decroissant = CatalogueDao.listerProduits(filtre);
        assertEquals(croissant.get(0).getPrix(), decroissant.get(decroissant.size() - 1).getPrix(), 0.001);
    }

    @Test
    public void lesFiltresProposesExistentDansLeRayon() throws Exception {
        FiltreProduit rayon = new FiltreProduit();
        rayon.idSousCategorie = rayonDe(NIMBUS);
        rayon.texte = "Gel-Nimbus 28";
        Facettes f = CatalogueDao.facettes(rayon);
        assertEquals("Asics", f.marques.get(0).getNom());
        assertEquals("tailles dans l'ordre", "40", f.tailles.get(0));
        assertEquals(1, f.couleurs.size());
        assertEquals(134.99, f.prixMax, 0.001);
    }

    @Test
    public void lePrixTtcEstCalculeDepuisLePrixHtEtLaTva() throws Exception {
        Produit pegasus = CatalogueDao.getProduit(PEGASUS);
        // HT gardé à 4 décimales pour retomber exactement sur le TTC officiel : 139,99 / 1,2 = 116,6583
        assertEquals(116.6583, pegasus.getPrixHt(), 0.00001);
        assertEquals(20.0, pegasus.getTauxTva(), 0.001);
        assertEquals(139.99, pegasus.getPrix(), 0.001);
        assertEquals(23.33, pegasus.getMontantTva(), 0.001);
        assertEquals("aucun prix TTC faux dans toute la base", 0, compter("SELECT COUNT(*) FROM PRODUIT"
                + " WHERE PRIX_VENTE_TTC <> ROUND(PRIX_VENTE_HT * (1 + TAUX_TVA / 100), 2)"));
    }
}
