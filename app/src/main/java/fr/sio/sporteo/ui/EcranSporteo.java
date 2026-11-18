package fr.sio.sporteo.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.appbar.MaterialToolbar;

import java.sql.SQLException;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import fr.sio.sporteo.Diagnostic;
import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.data.Requete;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Role;
import fr.sio.sporteo.model.Utilisateur;

/**
 * Base commune de tous les nouveaux écrans : barre de titre, marges du système (encoche,
 * barre de navigation), chargement en arrière-plan, messages d'erreur compréhensibles et
 * contrôle des droits (un client ne peut pas ouvrir un écran vendeur, ENF-03).
 */
public abstract class EcranSporteo extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Diagnostic.installer(this);
    }

    /** Affiche la mise en page, règle la barre de titre et le bouton retour. */
    protected void installerEcran(int layout, String titre) {
        setContentView(layout);
        View racine = findViewById(R.id.racine);
        if (racine != null) {
            ViewCompat.setOnApplyWindowInsetsListener(racine, (v, insets) -> {
                Insets barres = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
                v.setPadding(barres.left, barres.top, barres.right, barres.bottom);
                return insets;
            });
        }
        MaterialToolbar barre = findViewById(R.id.barre);
        if (barre != null) {
            barre.setTitle(titre);
            barre.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
    }

    protected void changerTitre(String titre) {
        MaterialToolbar barre = findViewById(R.id.barre);
        if (barre != null) {
            barre.setTitle(titre);
        }
    }

    // ------------------------------------------------------------------ droits d'accès

    protected Utilisateur moi() {
        return Session.utilisateur();
    }

    /**
     * Vérifie que la personne connectée a le droit d'être ici. Sinon : retour à la connexion.
     * À appeler au tout début de onCreate ; si elle renvoie false, l'écran s'arrête.
     */
    protected boolean exiger(Acces acces) {
        Role role = Session.role();
        boolean ok;
        switch (acces) {
            case CLIENT:
                ok = role == Role.CLIENT;
                break;
            case EMPLOYE:
                ok = role != null && role.estEmploye();
                break;
            case GESTION_CATALOGUE:
                ok = role != null && role.peutGererCatalogue();
                break;
            case TABLEAU_DE_BORD:
                ok = role != null && role.peutVoirTableauDeBord();
                break;
            default:
                ok = role != null;
                break;
        }
        if (!ok) {
            Toast.makeText(this, Session.estConnecte() ? "Accès réservé" : "Connecte-toi d'abord",
                    Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, Connexion.class);
            if (!Session.estConnecte()) {
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            }
            startActivity(intent);
            finish();
        }
        return ok;
    }

    /** Qui a le droit d'ouvrir un écran. */
    protected enum Acces { CONNECTE, CLIENT, EMPLOYE, GESTION_CATALOGUE, TABLEAU_DE_BORD }

    // ------------------------------------------------------------------ travail en arrière-plan

    /** Lance une requête hors de l'écran, puis affiche le résultat (ou l'erreur) sur l'écran. */
    protected <T> void charger(Callable<T> travail, Consumer<T> affichage) {
        Requete.lancer(this, travail, resultat -> {
            if (!isFinishing() && !isDestroyed()) {
                affichage.accept(resultat);
            }
        }, this::afficherErreur);
    }

    /** Variante avec une action en cas d'échec (ex. réactiver un bouton), après le message d'erreur. */
    protected <T> void charger(Callable<T> travail, Consumer<T> affichage, Runnable siErreur) {
        Requete.lancer(this, travail, resultat -> {
            if (!isFinishing() && !isDestroyed()) {
                affichage.accept(resultat);
            }
        }, erreur -> {
            afficherErreur(erreur);
            siErreur.run();
        });
    }

    /** Même chose pour une action qui ne renvoie rien (enregistrer, supprimer…). */
    protected void executer(Callable<?> travail, Runnable ensuite) {
        charger(travail, r -> ensuite.run());
    }

    /**
     * Transforme une erreur en message clair :
     *  - nos propres refus (stock insuffisant, saisie invalide…) : le message tel quel ;
     *  - base injoignable : rappel de lancer Docker ou WAMP ;
     *  - le reste : détail technique dans une fenêtre (utile pour corriger un bug).
     */
    protected void afficherErreur(Exception erreur) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        String message = messageClair(erreur);
        if (message != null) {
            new AlertDialog.Builder(this).setTitle("Attention").setMessage(message)
                    .setPositiveButton("OK", null).show();
        } else {
            Diagnostic.afficher(this, "Erreur technique", Diagnostic.detail(erreur));
        }
    }

    /** null = erreur technique inattendue. */
    public static String messageClair(Exception erreur) {
        if (erreur instanceof SQLException) {
            SQLException sql = (SQLException) erreur;
            if (sql.getSQLState() == null && sql.getMessage() != null) {
                return sql.getMessage();                  // refus métier écrit par nous
            }
            if (sql.getSQLState() != null && sql.getSQLState().startsWith("08")) {
                return "Impossible de joindre la base de données.\n\nVérifie que Docker Desktop (ou WAMP) "
                        + "est lancé, puis réessaie.";
            }
        }
        return null;
    }

    protected void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    protected void confirmer(String titre, String message, String bouton, Runnable action) {
        new AlertDialog.Builder(this).setTitle(titre).setMessage(message)
                .setPositiveButton(bouton, (d, w) -> action.run())
                .setNegativeButton("Annuler", null).show();
    }
}
