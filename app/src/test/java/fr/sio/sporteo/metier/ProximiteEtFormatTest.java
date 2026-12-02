package fr.sio.sporteo.metier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import fr.sio.sporteo.model.Magasin;

/** Magasin le plus proche, numéros de client, téléphones, dates de naissance et jours de la liste des commandes. */
public class ProximiteEtFormatTest {

    private static final Magasin PARIS = new Magasin(1, "Sporteo Paris Centre", "52 rue de Rivoli", "75004", "Paris",
            "01 99 00 12 34", "", 48.8581, 2.3512);
    private static final Magasin LYON = new Magasin(2, "Sporteo Lyon Part-Dieu", "17 rue du Docteur Bouchut", "69003",
            "Lyon", "04 65 71 23 45", "", 45.7606, 4.8590);
    private static final List<Magasin> MAGASINS = Arrays.asList(PARIS, LYON);

    @Test
    public void leMagasinLePlusProcheDependDuCodePostal() {
        assertEquals(PARIS, Proximite.plusProche("75020", MAGASINS));
        assertEquals("Versailles est plus près de Paris", PARIS, Proximite.plusProche("78000", MAGASINS));
        assertEquals(LYON, Proximite.plusProche("69003", MAGASINS));
        assertEquals("Grenoble est plus près de Lyon", LYON, Proximite.plusProche("38000", MAGASINS));
        assertEquals("Marseille aussi", LYON, Proximite.plusProche("13001", MAGASINS));
        assertNull("code postal inconnu", Proximite.plusProche("", MAGASINS));
    }

    @Test
    public void laDistanceParisLyonEstDEnviron400Km() {
        int km = (int) Math.round(Proximite.distanceKm(PARIS.latitude, PARIS.longitude, LYON.latitude, LYON.longitude));
        assertTrue("distance : " + km, km > 380 && km < 410);
        // On ne connaît que le département : pas de « 0 km » trompeur.
        assertEquals("< 15 km", Proximite.texteDistance(Proximite.distanceKm("75020", PARIS)));
        assertEquals("≈ 393 km", Proximite.texteDistance(393));
        assertNull(Proximite.texteDistance(null));
    }

    @Test
    public void unNumeroDeClientFaitSixChiffres() {
        assertEquals("000004", Format.numeroClient(4));
        assertEquals("001234", Format.numeroClient(1234));
    }

    @Test
    public void unTelephoneEstMisEnFormeEtVerifie() {
        assertEquals("06 39 98 20 01", Format.telephone("0639982001"));
        assertEquals("06 39 98 20 01", Format.telephone("+33 6 39 98 20 01"));
        assertNull(Validation.telephone("06.39.98.20.01", true));
        assertNull("facultatif dans le profil", Validation.telephone("", false));
        assertTrue(Validation.telephone("", true) != null);
        assertTrue(Validation.telephone("06 39 98", false) != null);
    }

    @Test
    public void uneDateDeNaissanceEstVerifiee() {
        assertEquals("1998-03-14", Validation.dateNaissance("14/03/1998").toString());
        assertNull("31 février", Validation.dateNaissance("31/02/2000"));
        assertNull(Validation.dateNaissance("1998-03-14"));
        assertNull("vide accepté", Validation.verifierDateNaissance(""));
    }

    @Test
    public void lesCommandesSontRangeesParJour() {
        TimeZone paris = TimeZone.getTimeZone("Europe/Paris");
        Calendar maintenant = Calendar.getInstance(paris, Locale.FRANCE);
        maintenant.set(2026, Calendar.DECEMBER, 2, 15, 0);
        Calendar jour = (Calendar) maintenant.clone();
        assertEquals("Aujourd'hui", Format.jour(jour.getTime(), maintenant));
        jour.add(Calendar.DAY_OF_MONTH, -1);
        assertEquals("Hier", Format.jour(jour.getTime(), maintenant));
        jour.add(Calendar.DAY_OF_MONTH, -1);
        assertEquals("Lundi 30 novembre", Format.jour(jour.getTime(), maintenant));
        jour.set(2025, Calendar.MARCH, 14);
        assertEquals("14 mars 2025", Format.jour(jour.getTime(), maintenant));
    }

    @Test
    public void lesPrixHtEtLesTauxSAffichentALaFrancaise() {
        assertEquals("108,25 € HT", Format.prixHt(108.25));
        assertEquals("20 %", Format.taux(20));
        assertEquals("5,5 %", Format.taux(5.5));
    }
}
