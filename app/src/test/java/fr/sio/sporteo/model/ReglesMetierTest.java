package fr.sio.sporteo.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Vérifie les règles métier « pures » : droits de chaque rôle, étapes d'une commande,
 * périodes du tableau de bord.
 */
public class ReglesMetierTest {

    // ------------------------------------------------------------------ rôles (EF-T-04)

    @Test
    public void chaqueRoleALesBonsDroits() {
        assertFalse("un client n'entre pas dans l'espace vendeur", Role.CLIENT.estEmploye());
        assertTrue(Role.VENDEUR.estEmploye());
        assertFalse("un vendeur ne modifie pas le catalogue", Role.VENDEUR.peutGererCatalogue());
        assertFalse("un vendeur n'a pas les tableaux de bord", Role.VENDEUR.peutVoirTableauDeBord());
        assertTrue(Role.RESPONSABLE.peutGererCatalogue());
        assertTrue(Role.RESPONSABLE.peutVoirTableauDeBord());
        assertFalse("le responsable reste sur son magasin", Role.RESPONSABLE.choisitSonMagasin());
        assertTrue("la direction choisit le magasin consulté", Role.DIRECTION.choisitSonMagasin());
    }

    @Test
    public void unRoleInconnuDonneLeMoinsDeDroits() {
        assertEquals(Role.DIRECTION, Role.depuis("direction"));   // insensible aux majuscules
        assertEquals(Role.CLIENT, Role.depuis("PIRATE"));
    }

    // ------------------------------------------------------------------ statuts de commande (EF-V-06)

    @Test
    public void uneCommandeAvanceEtapeParEtape() {
        assertTrue(StatutCommande.EN_ATTENTE.peutPasserA(StatutCommande.PAYEE));
        assertTrue(StatutCommande.PAYEE.peutPasserA(StatutCommande.PREPAREE));
        assertTrue(StatutCommande.PREPAREE.peutPasserA(StatutCommande.TERMINEE));
        assertFalse("on ne saute pas d'étape", StatutCommande.PAYEE.peutPasserA(StatutCommande.TERMINEE));
        assertFalse("on ne revient pas en arrière", StatutCommande.PREPAREE.peutPasserA(StatutCommande.PAYEE));
    }

    @Test
    public void onPeutAnnulerTantQueLaCommandeNEstPasRemise() {
        assertTrue(StatutCommande.EN_ATTENTE.peutPasserA(StatutCommande.ANNULEE));
        assertTrue(StatutCommande.PREPAREE.peutPasserA(StatutCommande.ANNULEE));
        assertFalse(StatutCommande.TERMINEE.peutPasserA(StatutCommande.ANNULEE));
        assertTrue(StatutCommande.TERMINEE.suivants().isEmpty());
        assertTrue(StatutCommande.ANNULEE.suivants().isEmpty());
    }

    @Test
    public void seulesLesVentesValidesComptentDansLeChiffreDAffaires() {
        assertFalse(StatutCommande.EN_ATTENTE.compteDansLeChiffreDAffaires());
        assertTrue(StatutCommande.PAYEE.compteDansLeChiffreDAffaires());
        assertTrue(StatutCommande.TERMINEE.compteDansLeChiffreDAffaires());
        assertFalse(StatutCommande.ANNULEE.compteDansLeChiffreDAffaires());
    }

    // ------------------------------------------------------------------ périodes (EF-D-08)

    /** Le 18 novembre 2026 à 15h, heure de Paris. */
    private static Calendar le18Novembre() {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("Europe/Paris"), Locale.FRANCE);
        c.clear();
        c.set(2026, Calendar.NOVEMBER, 18, 15, 0, 0);
        return c;
    }

    private static String jour(java.sql.Timestamp t) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);
        f.setTimeZone(TimeZone.getTimeZone("Europe/Paris"));
        return f.format(t);
    }

    @Test
    public void leMoisVaDuPremierAuPremierDuMoisSuivant() {
        Periode.Intervalle i = Periode.MOIS.intervalle(le18Novembre());
        assertEquals("2026-11-01 00:00", jour(i.debut));
        assertEquals("2026-12-01 00:00", jour(i.fin));      // la fin est exclue
        // Comparaison « à date » : du 1er au 18 octobre à 15h, pas le mois d'octobre entier.
        Periode.Intervalle avant = Periode.MOIS.precedent(le18Novembre());
        assertEquals("2026-10-01 00:00", jour(avant.debut));
        assertEquals("2026-10-18 15:00", jour(avant.fin));
    }

    @Test
    public void hierEstCoupeALaMemeHeure() {
        Periode.Intervalle avant = Periode.JOUR.precedent(le18Novembre());
        assertEquals("2026-11-17 00:00", jour(avant.debut));
        assertEquals("2026-11-17 15:00", jour(avant.fin));
        Periode.Intervalle semaine = Periode.SEMAINE.precedent(le18Novembre());
        assertEquals("2026-11-05 00:00", jour(semaine.debut));
        assertEquals("2026-11-11 15:00", jour(semaine.fin));
    }

    @Test
    public void laSemaineCouvreLesSeptDerniersJours() {
        Periode.Intervalle i = Periode.SEMAINE.intervalle(le18Novembre());
        assertEquals("2026-11-12 00:00", jour(i.debut));    // 12 au 18 inclus = 7 jours
        assertEquals("2026-11-19 00:00", jour(i.fin));
        assertEquals(7, Periode.SEMAINE.tranches(le18Novembre()).size());   // la semaine se termine aujourd'hui
    }

    @Test
    public void lAnneeEtLaJourneeOntLeBonNombreDeTranches() {
        assertEquals(12, Periode.ANNEE.toutesLesTranches(le18Novembre()).size());   // 12 mois
        assertEquals(24, Periode.JOUR.toutesLesTranches(le18Novembre()).size());    // 24 heures
        assertEquals(30, Periode.MOIS.toutesLesTranches(le18Novembre()).size());    // novembre = 30 jours
        assertEquals("Nov", Periode.ANNEE.toutesLesTranches(le18Novembre()).get(10).libelle);
    }

    @Test
    public void lesMouvementsDeStockOntUnLibelleFrancais() {
        // Le type vient de la base en majuscules sans accent : l'écran affiche le mot du vendeur.
        assertEquals("Réassort", new MouvementStock(null, "REASSORT", 2, null, null).libelle());
        assertEquals("Correction", new MouvementStock(null, "AJUSTEMENT", -1, null, null).libelle());
        assertEquals("Inventaire", new MouvementStock(null, "INVENTAIRE", 3, null, null).libelle());
        assertEquals("Vente", new MouvementStock(null, "VENTE", -1, null, null).libelle());
    }

    @Test
    public void laCourbeSArreteAujourdHui() {
        // Le 18 novembre à 15h : pas de point pour le futur (sinon la courbe tomberait à 0).
        assertEquals("janvier à novembre", 11, Periode.ANNEE.tranches(le18Novembre()).size());
        assertEquals("du 1er au 18", 18, Periode.MOIS.tranches(le18Novembre()).size());
        assertEquals("de 0h à 15h", 16, Periode.JOUR.tranches(le18Novembre()).size());
    }
}
