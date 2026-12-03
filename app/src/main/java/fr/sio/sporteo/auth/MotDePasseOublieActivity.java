package fr.sio.sporteo.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Mot de passe oublié (EF-C-01) en 2 étapes : 1) recevoir un code, 2) saisir code + nouveau mot de passe.
 * Le code est à usage unique et expire au bout de 24 h. L'envoi par email est simulé :
 * le code s'affiche dans une fenêtre « email reçu ».
 */
public class MotDePasseOublieActivity extends EcranSporteo {

    private EditText email;
    private EditText code;
    private EditText motDePasse;
    private EditText confirmation;
    private TextView erreur;

    /** Mot de passe oublié en deux temps : demander un code, puis le saisir avec le nouveau mot de passe. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installerEcran(R.layout.activity_mot_de_passe_oublie, "Mot de passe oublié");
        email = findViewById(R.id.champ_email);
        code = findViewById(R.id.champ_code);
        motDePasse = findViewById(R.id.champ_mot_de_passe);
        confirmation = findViewById(R.id.champ_confirmation);
        erreur = findViewById(R.id.texte_erreur);
        findViewById(R.id.bouton_code).setOnClickListener(v -> demanderCode());
        findViewById(R.id.bouton_valider).setOnClickListener(v -> changer());
    }

    /** Crée un code à 6 chiffres valable 24 h (l'envoi par email est simulé : il est affiché). */
    private void demanderCode() {
        String probleme = Validation.email(email.getText().toString());
        if (afficher(probleme)) {
            return;
        }
        charger(() -> CompteDao.demanderCodeReinitialisation(email.getText().toString()), recu -> {
            // Même texte que le compte existe ou non : on ne révèle pas qui est inscrit.
            String texte = "Si un compte existe pour cet email, un code vient de lui être envoyé.";
            if (recu != null) {
                texte += "\n\n— Simulation de l'email reçu —\nTon code Sporteo : " + recu + "\nValable 24 h, une seule fois.";
            }
            new MaterialAlertDialogBuilder(this).setTitle("Code envoyé").setMessage(texte)
                    .setPositiveButton("OK", null).show();
        });
    }

    /** Vérifie le code et enregistre le nouveau mot de passe (haché en bcrypt). */
    private void changer() {
        String mdp = motDePasse.getText().toString();
        String probleme = Validation.email(email.getText().toString());
        if (probleme == null && code.getText().toString().trim().length() != 6) {
            probleme = "Le code fait 6 chiffres";
        }
        if (probleme == null) {
            probleme = Validation.motDePasse(mdp);
        }
        if (probleme == null) {
            probleme = Validation.confirmation(mdp, confirmation.getText().toString());
        }
        if (afficher(probleme)) {
            return;
        }
        charger(() -> CompteDao.reinitialiserMotDePasse(email.getText().toString(), code.getText().toString(), mdp),
                ok -> {
                    if (ok) {
                        toast("Mot de passe changé : tu peux te connecter");
                        finish();
                    } else {
                        afficher("Code incorrect ou expiré. Demande un nouveau code.");
                    }
                });
    }

    /** Affiche le message s'il y en a un ; renvoie true s'il y avait un problème. */
    private boolean afficher(String probleme) {
        erreur.setVisibility(probleme == null ? View.GONE : View.VISIBLE);
        erreur.setText(probleme);
        return probleme != null;
    }
}
