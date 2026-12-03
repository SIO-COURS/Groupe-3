package fr.sio.sporteo;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Aide au diagnostic : affiche les erreurs dans une boîte de dialogue qui reste à l'écran
 * (au lieu d'un message qui disparaît), et mémorise la cause d'un plantage pour l'afficher
 * au démarrage suivant.
 */
public final class Diagnostic {

    private static final String FICHIER = "diagnostic";
    private static final String CLE_PLANTAGE = "dernier_plantage";
    private static boolean installe = false;

    private Diagnostic() {
    }

    /** À appeler au tout début de l'écran de démarrage. */
    public static void installer(Context contexte) {
        if (installe) {
            return;
        }
        installe = true;
        Context appli = contexte.getApplicationContext();
        Thread.UncaughtExceptionHandler ancien = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, erreur) -> {
            try {
                appli.getSharedPreferences(FICHIER, Context.MODE_PRIVATE)
                        .edit().putString(CLE_PLANTAGE, detail(erreur)).commit();
            } catch (Throwable ignore) {
                // on ne peut rien faire de plus ici
            }
            if (ancien != null) {
                ancien.uncaughtException(thread, erreur);
            }
        });
    }

    /** Cause du dernier plantage (puis l'efface), ou null s'il n'y en a pas eu. */
    public static String lirePlantage(Context contexte) {
        SharedPreferences prefs = contexte.getSharedPreferences(FICHIER, Context.MODE_PRIVATE);
        String texte = prefs.getString(CLE_PLANTAGE, null);
        if (texte != null) {
            prefs.edit().remove(CLE_PLANTAGE).apply();
        }
        return texte;
    }

    /** Affiche une fenêtre d'information (sans rien faire si l'écran est en train de se fermer). */
    public static void afficher(Activity ecran, String titre, String texte) {
        if (ecran.isFinishing() || ecran.isDestroyed()) {
            return;
        }
        new MaterialAlertDialogBuilder(ecran)
                .setTitle(titre)
                .setMessage(texte)
                .setPositiveButton("OK", null)
                .show();
    }

    /** Nom de l'erreur, quelques lignes de pile et les causes (4 niveaux max). */
    public static String detail(Throwable erreur) {
        StringBuilder texte = new StringBuilder();
        Throwable courante = erreur;
        int niveau = 0;
        while (courante != null && niveau < 4) {
            if (niveau > 0) {
                texte.append("\nCause : ");
            }
            texte.append(courante);
            StackTraceElement[] pile = courante.getStackTrace();
            int max = Math.min(pile.length, niveau == 0 ? 6 : 3);
            for (int i = 0; i < max; i++) {
                texte.append("\n  ").append(pile[i]);
            }
            courante = courante.getCause();
            niveau++;
        }
        String resultat = texte.toString();
        return resultat.length() > 2500 ? resultat.substring(0, 2500) : resultat;
    }
}
