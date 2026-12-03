package fr.sio.sporteo.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.example.groupe3sporteo.R;

import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Entrée de l'espace vendeur (EF-V-01) : en plus de l'email et du mot de passe, il faut le code vendeur
 * de l'employé (EMPLOYE.CODE_VENDEUR). Un client n'en a pas : il ne peut pas entrer ici.
 */
public class ConnexionVendeurActivity extends EcranSporteo {

    private EditText email;
    private EditText motDePasse;
    private EditText code;
    private TextView erreur;
    private View bouton;

    /** Formulaire des employés : email, mot de passe et code vendeur. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installerEcran(R.layout.activity_connexion_vendeur, "");
        email = findViewById(R.id.champ_email);
        motDePasse = findViewById(R.id.champ_mot_de_passe);
        code = findViewById(R.id.champ_code);
        erreur = findViewById(R.id.texte_erreur);
        bouton = findViewById(R.id.bouton_valider);
        bouton.setOnClickListener(v -> seConnecter());
        findViewById(R.id.bouton_retour).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    /** Les trois champs sont obligatoires ; la base vérifie le mot de passe ET le code vendeur. */
    private void seConnecter() {
        String saisieEmail = email.getText().toString();
        String saisieMdp = motDePasse.getText().toString();
        String saisieCode = code.getText().toString();
        if (saisieEmail.trim().isEmpty() || saisieMdp.isEmpty() || saisieCode.trim().isEmpty()) {
            afficher("Saisis ton email, ton mot de passe et ton code vendeur");
            return;
        }
        afficher(null);
        bouton.setEnabled(false);
        charger(() -> CompteDao.connecterVendeur(saisieEmail, saisieMdp, saisieCode), employe -> {
            bouton.setEnabled(true);
            if (employe == null) {
                // Même message quel que soit le champ faux : on n'aide pas un pirate à deviner.
                afficher("Email, mot de passe ou code vendeur incorrect");
                return;
            }
            Session.ouvrir(employe);
            toast("Bienvenue " + employe.prenom);
            Connexion.ouvrirEspace(this, employe);
        }, () -> bouton.setEnabled(true));
    }

    /** Affiche le message d'erreur, ou le cache si message est null. */
    private void afficher(String message) {
        erreur.setVisibility(message == null ? View.GONE : View.VISIBLE);
        erreur.setText(message);
    }
}
