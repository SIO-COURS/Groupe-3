package fr.sio.sporteo.client;

import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.groupe3sporteo.R;

import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranSporteo;

/** Profil du client (EF-C-14) : informations, mot de passe, suppression du compte (RGPD, ENF-04). */
public class ProfilActivity extends EcranSporteo {

    private EditText prenom;
    private EditText nom;
    private EditText adresse;
    private EditText codePostal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CLIENT)) {
            return;
        }
        installerEcran(R.layout.activity_profil, "Mon profil");
        prenom = findViewById(R.id.champ_prenom);
        nom = findViewById(R.id.champ_nom);
        adresse = findViewById(R.id.champ_adresse);
        codePostal = findViewById(R.id.champ_code_postal);

        Utilisateur u = moi();
        ((TextView) findViewById(R.id.texte_email)).setText("Email (identifiant) : " + u.email);
        prenom.setText(u.prenom);
        nom.setText(u.nom);
        adresse.setText(u.adresse);
        codePostal.setText(u.codePostal);

        findViewById(R.id.bouton_enregistrer).setOnClickListener(v -> enregistrer());
        findViewById(R.id.bouton_mot_de_passe).setOnClickListener(v -> changerMotDePasse());
        findViewById(R.id.bouton_supprimer).setOnClickListener(v -> supprimer());
    }

    private void enregistrer() {
        String probleme = Validation.obligatoire(prenom.getText().toString(), "Le prénom");
        if (probleme == null) {
            probleme = Validation.obligatoire(nom.getText().toString(), "Le nom");
        }
        if (probleme == null) {
            probleme = Validation.codePostal(codePostal.getText().toString());
        }
        if (probleme != null) {
            toast(probleme);
            return;
        }
        int id = moi().id;
        charger(() -> {
            CompteDao.modifierProfil(id, nom.getText().toString(), prenom.getText().toString(),
                    adresse.getText().toString(), codePostal.getText().toString());
            return CompteDao.recharger(id);
        }, u -> {
            Session.ouvrir(u);
            toast("Profil enregistré");
        });
    }

    private void changerMotDePasse() {
        EditText ancien = findViewById(R.id.champ_ancien);
        EditText nouveau = findViewById(R.id.champ_nouveau);
        EditText confirmation = findViewById(R.id.champ_confirmation);
        String probleme = Validation.motDePasse(nouveau.getText().toString());
        if (probleme == null) {
            probleme = Validation.confirmation(nouveau.getText().toString(), confirmation.getText().toString());
        }
        if (probleme != null) {
            toast(probleme);
            return;
        }
        int id = moi().id;
        charger(() -> CompteDao.changerMotDePasse(id, ancien.getText().toString(), nouveau.getText().toString()), ok -> {
            if (ok) {
                ancien.setText("");
                nouveau.setText("");
                confirmation.setText("");
                toast("Mot de passe changé");
            } else {
                toast("Le mot de passe actuel est incorrect");
            }
        });
    }

    /** Suppression définitive : on redemande le mot de passe pour être sûr que c'est bien le client. */
    private void supprimer() {
        EditText mdp = new EditText(this);
        mdp.setHint("Ton mot de passe");
        mdp.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new AlertDialog.Builder(this)
                .setTitle("Supprimer mon compte ?")
                .setMessage("Cette action est définitive. Saisis ton mot de passe pour confirmer.")
                .setView(mdp)
                .setPositiveButton("Supprimer", (d, w) -> {
                    int id = moi().id;
                    charger(() -> CompteDao.supprimerCompteClient(id, mdp.getText().toString()), ok -> {
                        if (ok) {
                            Session.fermer();
                            toast("Ton compte a été supprimé");
                            Connexion.ouvrirEspace(this, null);
                        } else {
                            toast("Mot de passe incorrect : rien n'a été supprimé");
                        }
                    });
                })
                .setNegativeButton("Annuler", null)
                .show();
    }
}
