package fr.sio.sporteo.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import com.example.groupe3sporteo.R;

import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.ui.EcranSporteo;

/** Création d'un compte client (EF-C-01, EF-T-03). Le compte est connecté tout de suite. */
public class InscriptionActivity extends EcranSporteo {

    private EditText prenom;
    private EditText nom;
    private EditText email;
    private EditText motDePasse;
    private EditText confirmation;
    private EditText adresse;
    private EditText codePostal;
    private CheckBox rgpd;
    private TextView erreur;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installerEcran(R.layout.activity_inscription, "Créer un compte");
        prenom = findViewById(R.id.champ_prenom);
        nom = findViewById(R.id.champ_nom);
        email = findViewById(R.id.champ_email);
        motDePasse = findViewById(R.id.champ_mot_de_passe);
        confirmation = findViewById(R.id.champ_confirmation);
        adresse = findViewById(R.id.champ_adresse);
        codePostal = findViewById(R.id.champ_code_postal);
        rgpd = findViewById(R.id.case_rgpd);
        erreur = findViewById(R.id.texte_erreur);
        findViewById(R.id.bouton_valider).setOnClickListener(v -> valider());
    }

    private void valider() {
        // On contrôle tout sur le téléphone avant d'interroger la base : message immédiat.
        String probleme = premierProbleme(
                Validation.obligatoire(texte(prenom), "Le prénom"),
                Validation.obligatoire(texte(nom), "Le nom"),
                Validation.email(texte(email)),
                Validation.motDePasse(motDePasse.getText().toString()),
                Validation.confirmation(motDePasse.getText().toString(), confirmation.getText().toString()),
                Validation.codePostal(texte(codePostal)),
                rgpd.isChecked() ? null : "Coche la case de consentement pour créer ton compte");
        if (probleme != null) {
            erreur.setText(probleme);
            erreur.setVisibility(View.VISIBLE);
            return;
        }
        erreur.setVisibility(View.GONE);
        findViewById(R.id.bouton_valider).setEnabled(false);
        charger(() -> CompteDao.inscrire(texte(nom), texte(prenom), texte(email), motDePasse.getText().toString(),
                texte(adresse), texte(codePostal), true), utilisateur -> {
            Session.ouvrir(utilisateur);
            toast("Bienvenue " + utilisateur.prenom + " !");
            Connexion.ouvrirEspace(this, utilisateur);
        }, () -> findViewById(R.id.bouton_valider).setEnabled(true)); // erreur (email déjà pris…) : on peut corriger
    }

    private static String texte(EditText champ) {
        return champ.getText().toString().trim();
    }

    private static String premierProbleme(String... messages) {
        for (String m : messages) {
            if (m != null) {
                return m;
            }
        }
        return null;
    }
}
