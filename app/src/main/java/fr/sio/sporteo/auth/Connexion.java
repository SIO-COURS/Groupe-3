package fr.sio.sporteo.auth;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;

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

/**
 * Écran de connexion des clients (EF-C-01), premier écran de l'appli.
 * Les employés passent par le bouton « Se connecter en tant que vendeur » (ConnexionVendeurActivity).
 */
public class Connexion extends AppCompatActivity {

    // Android 17 (API 37) bloque l'accès au réseau local (le PC qui héberge MySQL) sans cette autorisation
    private static final String PERMISSION_RESEAU_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK";
    private static final int API_ANDROID_17 = 37;

    /** Après une inscription : l'email à préremplir et le petit message de bienvenue. */
    public static final String EXTRA_EMAIL = "EMAIL";
    public static final String EXTRA_MESSAGE = "MESSAGE";

    private TextView texteMessage;

    private EditText champEmail;
    private EditText champMotDePasse;
    private TextView texteErreur;
    private Button boutonConnexion;
    private ProgressBar chargement;

    /** Premier écran de l'appli : relie les champs et les boutons (connexion, inscription, visiteur, vendeur). */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Diagnostic.installer(this);
        EcranSporteo.bordABord(this);
        setContentView(R.layout.connexion);

        champEmail = findViewById(R.id.champ_email);
        champMotDePasse = findViewById(R.id.champ_mot_de_passe);
        texteErreur = findViewById(R.id.texte_erreur);
        boutonConnexion = findViewById(R.id.bouton_connexion);
        chargement = findViewById(R.id.chargement);

        boutonConnexion.setOnClickListener(v -> seConnecter());
        ScrollView racine = (ScrollView) ((ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        LinearLayout formulaire = (LinearLayout) racine.getChildAt(0);
        habiller(racine, formulaire);
        ajouterMessage(formulaire);
        ajouterLiens(formulaire);
        lireMessage(getIntent());

        demanderAccesReseauLocal();
    }

    /** On revient sur cet écran déjà ouvert (après une inscription) : on lit le nouveau message. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        lireMessage(intent);
    }

    /**
     * Bandeau vert « Ton compte est créé », ajouté sous le logo sans modifier connexion.xml.
     * Il reste caché tant qu'aucun message n'est passé à l'écran.
     */
    private void ajouterMessage(LinearLayout formulaire) {
        float dp = getResources().getDisplayMetrics().density;
        texteMessage = new TextView(this);
        texteMessage.setTextAppearance(R.style.Sporteo_Texte_Normal);
        texteMessage.setTextSize(14);
        texteMessage.setTextColor(ContextCompat.getColor(this, R.color.sporteo_navy));
        texteMessage.setBackgroundResource(R.drawable.fond_alerte);
        texteMessage.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sporteo_vert_pale)));
        texteMessage.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_valide, 0, 0, 0);
        TextViewCompat.setCompoundDrawableTintList(texteMessage,
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sporteo_vert)));
        texteMessage.setCompoundDrawablePadding((int) (10 * dp));
        texteMessage.setGravity(Gravity.CENTER_VERTICAL);
        int marge = (int) (12 * dp);
        texteMessage.setPadding(marge, marge, marge, marge);
        texteMessage.setVisibility(View.GONE);
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        place.topMargin = (int) (18 * dp);
        formulaire.addView(texteMessage, 2, place);
    }

    /** Après une inscription : email prérempli et bandeau vert, mais il faut saisir son mot de passe. */
    private void lireMessage(Intent intent) {
        String message = intent.getStringExtra(EXTRA_MESSAGE);
        String email = intent.getStringExtra(EXTRA_EMAIL);
        if (email != null) {
            champEmail.setText(email);
            champMotDePasse.setText("");
            champMotDePasse.requestFocus();
        }
        if (message != null) {
            texteMessage.setText(message);
            texteMessage.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Décore l'écran sans modifier connexion.xml : fond dégradé, logo officiel (Annexe 2) à la place
     * du mot « Sporteo » et une icône dans chaque champ.
     */
    private void habiller(ScrollView racine, LinearLayout formulaire) {
        racine.setBackgroundResource(R.drawable.fond_connexion);
        formulaire.getChildAt(0).setVisibility(View.GONE);
        float dp = getResources().getDisplayMetrics().density;
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo_sporteo);
        logo.setAdjustViewBounds(true);
        logo.setContentDescription("Sporteo");
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams((int) (210 * dp),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        place.gravity = Gravity.CENTER_HORIZONTAL;
        place.topMargin = (int) (28 * dp);
        formulaire.addView(logo, 0, place);
        icone(champEmail, R.drawable.ic_mail);
        icone(champMotDePasse, R.drawable.ic_cadenas);
    }

    /** Met une petite icône bleue au début d'un champ (enveloppe, cadenas). */
    private void icone(EditText champ, int dessin) {
        champ.setCompoundDrawablesRelativeWithIntrinsicBounds(dessin, 0, 0, 0);
        champ.setCompoundDrawablePadding((int) (12 * getResources().getDisplayMetrics().density));
        TextViewCompat.setCompoundDrawableTintList(champ,
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sporteo_bleu)));
    }

    /**
     * Ajoute sous le formulaire (sans modifier connexion.xml) : mot de passe oublié, création de compte,
     * accès au catalogue sans compte (client visiteur) et entrée de l'espace vendeur.
     */
    private void ajouterLiens(ViewGroup formulaire) {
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
        liens.findViewById(R.id.bouton_vendeur).setOnClickListener(v ->
                startActivity(new Intent(this, ConnexionVendeurActivity.class)));
    }

    /** Affiche la fenêtre « Autoriser » au premier lancement (une seule fois). */
    private void demanderAccesReseauLocal() {
        if (Build.VERSION.SDK_INT >= API_ANDROID_17
                && ContextCompat.checkSelfPermission(this, PERMISSION_RESEAU_LOCAL)
                        != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{PERMISSION_RESEAU_LOCAL}, 1);
        }
    }

    /** Vérifie la saisie, interroge la base en arrière-plan, puis ouvre le catalogue client. */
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
                    if (utilisateur.role.estEmploye()) {
                        // Sans code vendeur, on n'entre pas dans l'espace vendeur
                        afficherErreur("C'est un compte vendeur : utilise « Se connecter en tant que vendeur ».");
                        return;
                    }
                    Session.ouvrir(utilisateur);
                    texteMessage.setVisibility(View.GONE);
                    Toast.makeText(this, "Bienvenue " + utilisateur.prenom, Toast.LENGTH_LONG).show();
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

    /** Affiche le message d'erreur en rouge sous le formulaire. */
    private void afficherErreur(String message) {
        texteErreur.setText(message);
        texteErreur.setVisibility(View.VISIBLE);
    }

    /** Montre la roue de chargement et bloque le bouton pendant la requête. */
    private void afficherChargement(boolean enCours) {
        chargement.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonConnexion.setEnabled(!enCours);
    }
}
