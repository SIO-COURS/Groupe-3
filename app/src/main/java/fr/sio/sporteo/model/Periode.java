package fr.sio.sporteo.model;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Période choisie sur le tableau de bord (EF-D-08) : la journée, la semaine, le mois, l'année.
 *
 * Pour chaque période on sait calculer :
 *  - l'intervalle [début ; fin[ à interroger en base (la fin est exclue) ;
 *  - l'intervalle précédent, de même durée, pour afficher « +12 % » par rapport à avant ;
 *  - les « tranches » du graphique d'évolution (heures, jours ou mois).
 */
public enum Periode {
    JOUR("Aujourd'hui"),
    SEMAINE("7 derniers jours"),
    MOIS("Ce mois-ci"),
    ANNEE("Cette année");

    public final String libelle;

    Periode(String libelle) {
        this.libelle = libelle;
    }

    /** Début inclus, fin exclue. */
    public static class Intervalle {
        public final Timestamp debut;
        public final Timestamp fin;

        Intervalle(Calendar debut, Calendar fin) {
            this.debut = new Timestamp(debut.getTimeInMillis());
            this.fin = new Timestamp(fin.getTimeInMillis());
        }
    }

    /** Une barre ou un point du graphique : sa clé (même format que la requête SQL) et son libellé. */
    public static class Tranche {
        public final String cle;
        public final String libelle;

        Tranche(String cle, String libelle) {
            this.cle = cle;
            this.libelle = libelle;
        }
    }

    /** La période en cours, vue depuis « maintenant ». */
    public Intervalle intervalle(Calendar maintenant) {
        Calendar debut = debutDuJour(maintenant);
        Calendar fin = (Calendar) debut.clone();
        switch (this) {
            case JOUR:
                fin.add(Calendar.DAY_OF_MONTH, 1);
                break;
            case SEMAINE:
                debut.add(Calendar.DAY_OF_MONTH, -6);     // aujourd'hui + les 6 jours d'avant
                fin.add(Calendar.DAY_OF_MONTH, 1);
                break;
            case MOIS:
                debut.set(Calendar.DAY_OF_MONTH, 1);
                fin = (Calendar) debut.clone();
                fin.add(Calendar.MONTH, 1);
                break;
            default: // ANNEE
                debut.set(Calendar.DAY_OF_YEAR, 1);
                fin = (Calendar) debut.clone();
                fin.add(Calendar.YEAR, 1);
                break;
        }
        return new Intervalle(debut, fin);
    }

    /** La période juste avant (hier, la semaine d'avant, le mois dernier, l'an dernier). */
    public Intervalle precedent(Calendar maintenant) {
        Calendar decale = (Calendar) maintenant.clone();
        switch (this) {
            case JOUR:
                decale.add(Calendar.DAY_OF_MONTH, -1);
                break;
            case SEMAINE:
                decale.add(Calendar.DAY_OF_MONTH, -7);
                break;
            case MOIS:
                decale.set(Calendar.DAY_OF_MONTH, 1);
                decale.add(Calendar.MONTH, -1);
                break;
            default:
                decale.add(Calendar.YEAR, -1);
                break;
        }
        return intervalle(decale);
    }

    /** Format MySQL (DATE_FORMAT) qui regroupe les ventes par tranche du graphique. */
    public String formatSql() {
        switch (this) {
            case JOUR:
                return "%H";            // par heure
            case ANNEE:
                return "%m";            // par mois
            default:
                return "%Y-%m-%d";      // par jour
        }
    }

    /**
     * Les tranches de la période jusqu'à maintenant inclus, même celles sans vente (courbe sans trou).
     * Les heures / jours / mois pas encore arrivés ne sont pas affichés : sinon la courbe
     * « tomberait à 0 » et ferait croire à une chute des ventes.
     */
    public List<Tranche> tranches(Calendar maintenant) {
        List<Tranche> toutes = toutesLesTranches(maintenant);
        String limite = cleDe(maintenant);
        List<Tranche> passees = new ArrayList<>();
        for (Tranche t : toutes) {
            if (t.cle.compareTo(limite) <= 0) {   // les clés sont triables comme du texte (01 < 02, 2026-11-05 < 2026-11-18)
                passees.add(t);
            }
        }
        return passees;
    }

    /** La clé (même format que la requête SQL) du moment présent. */
    private String cleDe(Calendar maintenant) {
        switch (this) {
            case JOUR:
                return String.format(Locale.ROOT, "%02d", maintenant.get(Calendar.HOUR_OF_DAY));
            case ANNEE:
                return String.format(Locale.ROOT, "%02d", maintenant.get(Calendar.MONTH) + 1);
            default:
                SimpleDateFormat cle = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
                cle.setTimeZone(maintenant.getTimeZone());
                return cle.format(maintenant.getTime());
        }
    }

    /** Toutes les tranches de la période, du début à la fin (y compris le futur). */
    public List<Tranche> toutesLesTranches(Calendar maintenant) {
        List<Tranche> liste = new ArrayList<>();
        Intervalle intervalle = intervalle(maintenant);
        Calendar c = Calendar.getInstance(maintenant.getTimeZone(), Locale.FRANCE);
        c.setTimeInMillis(intervalle.debut.getTime());
        if (this == JOUR) {
            for (int h = 0; h < 24; h++) {
                liste.add(new Tranche(String.format(Locale.ROOT, "%02d", h), h + "h"));
            }
        } else if (this == ANNEE) {
            String[] mois = {"Jan", "Fév", "Mar", "Avr", "Mai", "Juin", "Juil", "Août", "Sep", "Oct", "Nov", "Déc"};
            for (int m = 0; m < 12; m++) {
                liste.add(new Tranche(String.format(Locale.ROOT, "%02d", m + 1), mois[m]));
            }
        } else {
            SimpleDateFormat cle = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            SimpleDateFormat libelle = new SimpleDateFormat("dd/MM", Locale.FRANCE);
            cle.setTimeZone(maintenant.getTimeZone());
            libelle.setTimeZone(maintenant.getTimeZone());
            while (c.getTimeInMillis() < intervalle.fin.getTime()) {
                liste.add(new Tranche(cle.format(c.getTime()), libelle.format(c.getTime())));
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
        }
        return liste;
    }

    private static Calendar debutDuJour(Calendar maintenant) {
        Calendar c = (Calendar) maintenant.clone();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c;
    }
}
