package fr.sio.sporteo.data;

import android.app.Activity;
import android.util.Log;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Lance un travail réseau/BDD hors du thread principal, puis rend le résultat (ou l'erreur)
 * à l'écran sur le thread principal.
 */
public final class Requete {

    private Requete() {
    }

    /** Lance le travail SQL en arrière-plan, puis revient sur l'écran avec le résultat (succes) ou l'erreur (echec). */
    public static <T> void lancer(Activity ecran, Callable<T> travail,
                                  Consumer<T> succes, Consumer<Exception> echec) {
        BaseDeDonnees.EXECUTEUR.execute(() -> {
            try {
                T resultat = travail.call();
                ecran.runOnUiThread(() -> succes.accept(resultat));
            } catch (Throwable t) { // Throwable : attrape aussi les Error (ex. classe du pilote MySQL introuvable)
                Log.e("Sporteo", "Erreur base de données", t);
                Exception erreur = (t instanceof Exception) ? (Exception) t : new Exception(t.toString());
                ecran.runOnUiThread(() -> echec.accept(erreur));
            }
        });
    }
}
