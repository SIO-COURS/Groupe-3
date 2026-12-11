package fr.sio.sporteo.ui;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.sql.SQLException;
import java.util.List;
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

    /** Commun à tous les écrans : enregistrement des plantages et affichage bord à bord. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Diagnostic.installer(this);
        bordABord(this);
    }

    /** L'écran s'étend sous les barres du système, avec des icônes foncées (la charte est claire, même la nuit). */
    public static void bordABord(ComponentActivity ecran) {
        EdgeToEdge.enable(ecran, SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT));
    }

    /**
     * Affiche la mise en page, règle la barre de titre et le bouton retour.
     * La place des barres du système (heure, batterie, navigation) est laissée :
     *  - en haut : par la vue « entete » (navy, icônes blanches) ou « haut » si elle existe, sinon par l'écran ;
     *  - en bas : par la vue « pied » si elle existe, sinon par l'écran ;
     *  - une bande opaque couvre la barre d'état : la vue « voile_statut » de la mise en page (fiche produit),
     *    ou une bande navy ajoutée ici quand l'écran a un en-tête navy.
     */
    protected void installerEcran(int layout, String titre) {
        setContentView(layout);
        View racine = findViewById(R.id.racine);
        View entete = findViewById(R.id.entete);
        View enHaut = entete != null ? entete : findViewById(R.id.haut);
        View pied = findViewById(R.id.pied);
        View voile = findViewById(R.id.voile_statut);
        if (voile == null && entete != null) {
            // En-tête navy qui défile : bande navy fixe sous l'heure, les icônes blanches restent lisibles
            // et le texte de l'en-tête ne passe pas dessous.
            voile = new View(this);
            voile.setBackgroundResource(R.drawable.fond_voile_entete);
            ((ViewGroup) findViewById(android.R.id.content)).addView(voile,
                    new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.TOP));
        }
        View bandeau = voile;
        int margeHaut = enHaut == null ? 0 : enHaut.getPaddingTop();
        int margeBas = pied == null ? 0 : pied.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, insets) -> {
            Insets barres = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(barres.left, enHaut == null ? barres.top : 0, barres.right, pied == null ? barres.bottom : 0);
            if (bandeau != null && bandeau.getLayoutParams().height != barres.top) {
                // Bande opaque sous la barre d'état : rien ne défile sous l'heure.
                bandeau.getLayoutParams().height = barres.top;
                bandeau.requestLayout();
            }
            if (enHaut != null) {
                enHaut.setPadding(enHaut.getPaddingLeft(), margeHaut + barres.top, enHaut.getPaddingRight(),
                        enHaut.getPaddingBottom());
            }
            if (pied != null) {
                pied.setPadding(pied.getPaddingLeft(), pied.getPaddingTop(), pied.getPaddingRight(),
                        margeBas + barres.bottom);
            }
            return insets;
        });
        if (entete != null) {
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(false);
        }
        MaterialToolbar barre = findViewById(R.id.barre);
        if (barre != null) {
            barre.setTitle(titre);
            barre.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
    }

    /** Change le titre de la barre du haut. */
    protected void changerTitre(String titre) {
        MaterialToolbar barre = findViewById(R.id.barre);
        if (barre != null) {
            barre.setTitle(titre);
        }
    }

    // ------------------------------------------------------------------ droits d'accès

    /** L'utilisateur connecté (null pour un visiteur). */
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
            new MaterialAlertDialogBuilder(this).setTitle("Attention").setMessage(message)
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
                return "Impossible de joindre la base de données.\n\nVérifie que Docker Desktop ou WAMP "
                        + "est lancé, puis réessaie.";
            }
        }
        return null;
    }

    /** Le contenu d'une liste déroulante, avec la police et les marges de l'appli. */
    protected ArrayAdapter<String> adapterChoix(List<String> valeurs) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.choix_ligne, valeurs);
        adapter.setDropDownViewResource(R.layout.choix_menu);
        return adapter;
    }

    /** Un champ de saisie pour une fenêtre ; à placer avec dansUneFenetre(...). */
    protected EditText champ(String indice, int typeSaisie, String valeur) {
        EditText champ = new AppCompatEditText(this);   // AppCompat : prend le style de l'appli
        champ.setHint(indice);
        champ.setInputType(typeSaisie);
        champ.setText(valeur);
        champ.setSelectAllOnFocus(true);
        return champ;
    }

    /** Range des champs l'un sous l'autre avec les marges d'une fenêtre. */
    protected View dansUneFenetre(View... champs) {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout zone = new LinearLayout(this);
        zone.setOrientation(LinearLayout.VERTICAL);
        zone.setPadding((int) (24 * dp), (int) (4 * dp), (int) (24 * dp), 0);
        for (View champ : champs) {
            LinearLayout.LayoutParams taille = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            taille.topMargin = (int) (10 * dp);
            zone.addView(champ, taille);
        }
        return zone;
    }

    /** Petit message en bas de l'écran, qui disparaît tout seul. */
    protected void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    /** Demande confirmation (« Annuler » ou le bouton donné) avant une action. */
    protected void confirmer(String titre, String message, String bouton, Runnable action) {
        new MaterialAlertDialogBuilder(this).setTitle(titre).setMessage(message)
                .setPositiveButton(bouton, (d, w) -> action.run())
                .setNegativeButton("Annuler", null).show();
    }
}
