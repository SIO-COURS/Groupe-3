package fr.sio.sporteo.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import fr.sio.sporteo.model.Indicateurs;
import fr.sio.sporteo.model.Periode;
import fr.sio.sporteo.model.Point;

/**
 * Tableau de bord : les chiffres doivent être COHÉRENTS entre eux. Par exemple la somme des
 * parts de l'anneau « par univers » doit redonner exactement le chiffre d'affaires total.
 */
public class TableauDeBordTest extends BaseDeTest {

    private static final double CENTIME = 0.01;

    private static Calendar maintenant() {
        return Calendar.getInstance(TimeZone.getTimeZone("Europe/Paris"), Locale.FRANCE);
    }

    private static double somme(List<Point> points) {
        double s = 0;
        for (Point p : points) {
            s += p.valeur;
        }
        return s;
    }

    @Test
    public void lHistoriqueDonneDesVentesCetteAnnee() throws Exception {
        Indicateurs annee = TableauDeBordDao.indicateurs(Periode.ANNEE.intervalle(maintenant()), null);
        assertTrue("il doit y avoir des ventes cette année (historique_ventes.sql)", annee.chiffreAffaires > 0);
        assertTrue(annee.nbCommandes > 0);
    }

    @Test
    public void lePanierMoyenEstLeCADiviseParLesCommandes() throws Exception {
        Indicateurs ind = TableauDeBordDao.indicateurs(Periode.ANNEE.intervalle(maintenant()), null);
        assertEquals(ind.chiffreAffaires / ind.nbCommandes, ind.panierMoyen(), CENTIME);
        assertTrue("la marge est plus petite que le CA", ind.marge < ind.chiffreAffaires);
    }

    @Test
    public void lesPartsParUniversRedonnentLeCATotal() throws Exception {
        for (Periode p : Periode.values()) {
            Periode.Intervalle i = p.intervalle(maintenant());
            double ca = TableauDeBordDao.indicateurs(i, null).chiffreAffaires;
            assertEquals("période " + p, ca, somme(TableauDeBordDao.parUnivers(i, null)), CENTIME);
        }
    }

    @Test
    public void laCourbeRedonneLeCATotal() throws Exception {
        for (Periode p : Periode.values()) {
            double ca = TableauDeBordDao.indicateurs(p.intervalle(maintenant()), null).chiffreAffaires;
            List<Point> courbe = TableauDeBordDao.evolution(p, maintenant(), null);
            assertEquals("période " + p, ca, somme(courbe), CENTIME);
            assertEquals("une valeur par tranche, même vide", p.tranches(maintenant()).size(), courbe.size());
        }
    }

    @Test
    public void lesMagasinsAdditionnesFontLeTotal() throws Exception {
        Periode.Intervalle annee = Periode.ANNEE.intervalle(maintenant());
        double total = TableauDeBordDao.indicateurs(annee, null).chiffreAffaires;
        double paris = TableauDeBordDao.indicateurs(annee, PARIS).chiffreAffaires;
        double lyon = TableauDeBordDao.indicateurs(annee, LYON).chiffreAffaires;
        assertEquals(total, paris + lyon, CENTIME);
        assertEquals(total, somme(TableauDeBordDao.parMagasin(annee)), CENTIME);
    }

    @Test
    public void lyonNeVendRienEnMagasinLeDimanche() throws Exception {
        // Le magasin de Lyon est fermé le dimanche : aucune vente en caisse ce jour-là dans l'historique,
        // quel que soit le jour où la base a été importée.
        assertEquals(0, compter("SELECT COUNT(*) FROM COMMANDE WHERE ID_MAGASIN = ? AND ID_VENDEUR IS NOT NULL"
                + " AND DAYOFWEEK(DATE_COMMANDE) = 1 AND DATE_COMMANDE < CURDATE()", LYON));
    }

    @Test
    public void lesNouveauxClientsSontComptesParMagasin() throws Exception {
        // Chaque client a un magasin préféré : Paris + Lyon redonne le total de l'enseigne.
        Periode.Intervalle annee = Periode.ANNEE.intervalle(maintenant());
        int total = TableauDeBordDao.indicateurs(annee, null).nouveauxClients;
        int paris = TableauDeBordDao.indicateurs(annee, PARIS).nouveauxClients;
        int lyon = TableauDeBordDao.indicateurs(annee, LYON).nouveauxClients;
        assertEquals(total, paris + lyon);
    }

    @Test
    public void leTauxDeRuptureCorrespondAuStock() throws Exception {
        // Taux de rupture = lignes de stock à 0 / toutes les lignes, des seuls produits en vente
        // (un produit retiré ne compte pas), recalculé ici directement en SQL.
        Periode.Intervalle mois = Periode.MOIS.intervalle(maintenant());
        String enVente = "SELECT COUNT(*) FROM STOCK s JOIN VARIANT v ON v.ID_VARIANT = s.ID_VARIANT"
                + " JOIN PRODUIT p ON p.ID_PRODUIT = v.ID_PRODUIT WHERE p.ACTIF_PRODUIT = 1";
        double paris = 100.0 * compter(enVente + " AND s.ID_MAGASIN = ? AND s.QUANTITE = 0", PARIS)
                / compter(enVente + " AND s.ID_MAGASIN = ?", PARIS);
        double tous = 100.0 * compter(enVente + " AND s.QUANTITE = 0") / compter(enVente);
        assertEquals(paris, TableauDeBordDao.indicateurs(mois, PARIS).tauxRupture, CENTIME);
        assertEquals(tous, TableauDeBordDao.indicateurs(mois, null).tauxRupture, CENTIME);
    }

    @Test
    public void leChiffreDAffairesEstHorsTaxes() throws Exception {
        // Le CA du pilotage = somme des prix HT : il est plus petit que ce que les clients ont payé (TTC).
        Periode.Intervalle annee = Periode.ANNEE.intervalle(maintenant());
        Indicateurs ind = TableauDeBordDao.indicateurs(annee, null);
        double ttc = Sql.premier("SELECT COALESCE(SUM(l.QUANTITE * l.PRIX_UNITAIRE_TTC), 0) FROM COMMANDE c"
                + " JOIN LIGNE_COMMANDE l ON l.ID_COMMANDE = c.ID_COMMANDE WHERE c.STATUT IN ('PAYEE','PREPAREE','TERMINEE')"
                + " AND c.DATE_COMMANDE >= ? AND c.DATE_COMMANDE < ?", rs -> rs.getDouble(1), annee.debut, annee.fin);
        // À l'arrondi au centime près de chaque ligne
        assertEquals("TVA à 20 % : TTC = HT × 1,2", ttc, ind.chiffreAffaires * 1.2, ttc / 10000);
        assertTrue("la marge se calcule sur le HT", ind.marge > 0 && ind.marge < ind.chiffreAffaires);
    }

    @Test
    public void ilYADesVentesAujourdHuiEtCetteSemaine() throws Exception {
        assertTrue(TableauDeBordDao.indicateurs(Periode.JOUR.intervalle(maintenant()), null).nbCommandes > 0);
        assertTrue(TableauDeBordDao.indicateurs(Periode.SEMAINE.intervalle(maintenant()), null).nbCommandes > 5);
    }

    @Test
    public void lesMeilleuresVentesSontDansLOrdre() throws Exception {
        List<Point> top = TableauDeBordDao.meilleuresVentes(Periode.ANNEE.intervalle(maintenant()), null, 6);
        assertTrue(top.size() <= 6);
        for (int i = 1; i < top.size(); i++) {
            assertTrue("classement décroissant", top.get(i - 1).valeur >= top.get(i).valeur);
        }
    }
}
