package fr.sio.sporteo.auth;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;

import java.sql.SQLException;

import fr.sio.sporteo.CatalogueActivity;
import fr.sio.sporteo.Diagnostic;
import fr.sio.sporteo.data.BaseDeDonnees;
import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.vendeur.EspaceVendeurActivity;

/** Écran de connexion des clients et des employés (EF-C-01, EF-V-01). */
public class Connexion extends AppCompatActivity {

    // Android 17 (API 37) bloque l'accès au réseau local (le PC qui héberge MySQL) sans cette autorisation
    private static final String PERMISSION_RESEAU_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK";
    private static final int API_ANDROID_17 = 37;

    private EditText champEmail;
    private EditText champMotDePasse;
    private TextView texteErreur;
    private Button boutonConnexion;
    private ProgressBar chargement;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Diagnostic.installer(this);
        setContentView(R.layout.connexion);

        champEmail = findViewById(R.id.champ_email);
        champMotDePasse = findViewById(R.id.champ_mot_de_passe);
        texteErreur = findViewById(R.id.texte_erreur);
        boutonConnexion = findViewById(R.id.bouton_connexion);
        chargement = findViewById(R.id.chargement);

        boutonConnexion.setOnClickListener(v -> seConnecter());
        ajouterLiens();

        demanderAccesReseauLocal();
    }

    /**
     * Ajoute sous le formulaire (sans modifier connexion.xml) : mot de passe oublié,
     * création de compte et accès au catalogue sans compte (client visiteur).
     */
    private void ajouterLiens() {
        ScrollView racine = (ScrollView) ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        ViewGroup formulaire = (ViewGroup) racine.getChildAt(0);
        View liens = LayoutInflater.from(this).inflate(R.layout.connexion_liens, formulaire, false);
        formulaire.addView(liens);
        liens.findViewById(R.id.bouton_mdp_oublie).setOnClickListener(v ->
                startActivity(new Intent(this, MotDePasseOublieActivity.class)));
        liens.findViewById(R.id.bouton_creer_compte).setOnClickListener(v ->
                startActivity(new Intent(this, InscriptionActivity.class)));
        liens.findViewById(R.id.bouton_visiteur).setOnClickListener(v -> {
            Session.fermer();
            ouvrirEspace(this, null);
        });
    }

    /** Affiche la fenêtre « Autoriser » au premier lancement (une seule fois). */
    private void demanderAccesReseauLocal() {
        if (Build.VERSION.SDK_INT >= API_ANDROID_17
                && ContextCompat.checkSelfPermission(this, PERMISSION_RESEAU_LOCAL)
                        != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{PERMISSION_RESEAU_LOCAL}, 1);
        }
    }

    private void seConnecter() {
        String email = champEmail.getText().toString();
        String motDePasse = champMotDePasse.getText().toString();

        if (email.trim().isEmpty() || motDePasse.isEmpty()) {
            afficherErreur("Saisissez votre email et votre mot de passe");
            return;
        }

        texteErreur.setVisibility(View.GONE);
        afficherChargement(true);

        // Le réseau est interdit sur le thread de l'écran : la requête part en arrière-plan
        BaseDeDonnees.EXECUTEUR.execute(() -> {
            try {
                Utilisateur utilisateur = CompteDao.connecter(email, motDePasse);
                // Retour sur le thread de l'écran pour afficher le résultat
                runOnUiThread(() -> {
                    afficherChargement(false);
                    if (utilisateur == null) {
                        // Même message que l'email ou le mot de passe soit faux
                        afficherErreur("Identifiants incorrects");
                        return;
                    }
                    Session.ouvrir(utilisateur);
                    Toast.makeText(this, "Bienvenue " + utilisateur.prenom + " (" + utilisateur.role + ")",
                            Toast.LENGTH_LONG).show();
                    ouvrirEspace(this, utilisateur);
                });
            } catch (SQLException e) {
                runOnUiThread(() -> {
                    afficherChargement(false);
                    String clair = EcranSporteo.messageClair(e);
                    afficherErreur(clair != null ? clair : "Base de données injoignable : " + e.getMessage());
                });
            }
        });
    }

    /**
     * Deux espaces distincts selon le profil (EF-T-01) : employé -> espace vendeur,
     * client ou visiteur -> catalogue. L'historique des écrans est vidé : « retour » ne
     * ramène pas sur la connexion.
     */
    public static void ouvrirEspace(Context contexte, Utilisateur utilisateur) {
        Class<?> ecran = utilisateur != null && utilisateur.role.estEmploye()
                ? EspaceVendeurActivity.class : CatalogueActivity.class;
        Intent intent = new Intent(contexte, ecran);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        contexte.startActivity(intent);
    }

    private void afficherErreur(String message) {
        texteErreur.setText(message);
        texteErreur.setVisibility(View.VISIBLE);
    }

    private void afficherChargement(boolean enCours) {
        chargement.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonConnexion.setEnabled(!enCours);
    }
}
