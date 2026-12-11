package fr.sio.sporteo.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Proximite;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.model.Magasin;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.SaisieDate;

/**
 * Création d'un compte client (EF-C-01, EF-T-03), en 3 temps pour plus de sécurité :
 *  1. on remplit le formulaire (contrôlé sur le téléphone) ;
 *  2. on confirme le récapitulatif ;
 *  3. le compte est créé et on revient sur l'écran de connexion, SANS être connecté :
 *     il faut saisir son mot de passe une première fois pour entrer.
 * Le magasin le plus proche du code postal est proposé comme magasin préféré.
 */
public class InscriptionActivity extends EcranSporteo {

    private final List<Magasin> magasins = new ArrayList<>();
    private EditText prenom;
    private EditText nom;
    private EditText email;
    private EditText telephone;
    private EditText motDePasse;
    private EditText confirmation;
    private EditText adresse;
    private EditText codePostal;
    private EditText ville;
    private EditText naissance;
    private Spinner choixMagasin;
    private TextView magasinProche;
    private CheckBox rgpd;
    private TextView erreur;
    /** true tant que le client n'a pas choisi lui-même : on suit alors le code postal. */
    private boolean magasinAutomatique = true;

    /** Formulaire de création de compte ; le magasin le plus proche est proposé selon le code postal. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installerEcran(R.layout.activity_inscription, "Créer un compte");
        prenom = findViewById(R.id.champ_prenom);
        nom = findViewById(R.id.champ_nom);
        email = findViewById(R.id.champ_email);
        telephone = findViewById(R.id.champ_telephone);
        motDePasse = findViewById(R.id.champ_mot_de_passe);
        confirmation = findViewById(R.id.champ_confirmation);
        adresse = findViewById(R.id.champ_adresse);
        codePostal = findViewById(R.id.champ_code_postal);
        ville = findViewById(R.id.champ_ville);
        naissance = findViewById(R.id.champ_naissance);
        SaisieDate.installer(naissance);   // les « / » s'ajoutent tout seuls
        choixMagasin = findViewById(R.id.choix_magasin);
        magasinProche = findViewById(R.id.texte_magasin_proche);
        rgpd = findViewById(R.id.case_rgpd);
        erreur = findViewById(R.id.texte_erreur);
        findViewById(R.id.bouton_valider).setOnClickListener(v -> valider());

        charger(CatalogueDao::listerMagasins, liste -> {
            magasins.addAll(liste);
            List<String> noms = new ArrayList<>();
            for (Magasin m : liste) {
                noms.add(m.nom + " · " + m.ville);
            }
            choixMagasin.setAdapter(adapterChoix(noms));
            choixMagasin.setOnTouchListener((v, e) -> {
                magasinAutomatique = false;   // le client choisit lui-même : on ne le contredit plus
                return false;
            });
            proposerMagasin();
        });
        codePostal.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                proposerMagasin();
            }
        });
    }

    /** Dès que le code postal est complet, on propose le magasin le plus proche. */
    private void proposerMagasin() {
        Magasin proche = Proximite.plusProche(texte(codePostal), magasins);
        if (proche == null) {
            magasinProche.setVisibility(View.GONE);
            return;
        }
        magasinProche.setVisibility(View.VISIBLE);
        magasinProche.setText("Le plus proche de chez toi : " + proche.nom + " · "
                + Proximite.texteDistance(Proximite.distanceKm(texte(codePostal), proche)));
        if (magasinAutomatique) {
            choixMagasin.setSelection(magasins.indexOf(proche));
        }
    }

    /**
     * Contrôle chaque champ, demande confirmation, crée le compte, puis renvoie vers la connexion (pas de
     * connexion automatique).
     */
    private void valider() {
        // On contrôle tout sur le téléphone avant d'interroger la base : message immédiat.
        String probleme = premierProbleme(
                Validation.obligatoire(texte(prenom), "Le prénom"),
                Validation.obligatoire(texte(nom), "Le nom"),
                Validation.email(texte(email)),
                Validation.telephone(texte(telephone), true),
                Validation.motDePasse(motDePasse.getText().toString()),
                Validation.confirmation(motDePasse.getText().toString(), confirmation.getText().toString()),
                Validation.codePostal(texte(codePostal)),
                Validation.verifierDateNaissance(texte(naissance)),
                magasins.isEmpty() ? "Les magasins ne sont pas encore chargés" : null,
                rgpd.isChecked() ? null : "Coche la case de consentement pour créer ton compte");
        if (probleme != null) {
            erreur.setText(probleme);
            erreur.setVisibility(View.VISIBLE);
            return;
        }
        erreur.setVisibility(View.GONE);
        Magasin magasin = magasins.get(Math.max(0, choixMagasin.getSelectedItemPosition()));
        // Étape 2 : récapitulatif à confirmer
        new MaterialAlertDialogBuilder(this).setTitle("Confirmer la création du compte")
                .setMessage(texte(prenom) + " " + texte(nom) + "\n" + texte(email).toLowerCase() + "\n"
                        + Format.telephone(texte(telephone)) + "\nMagasin préféré : " + magasin.nom
                        + "\n\nTu pourras ensuite te connecter avec ton email et ton mot de passe.")
                .setPositiveButton("Confirmer", (d, w) -> creer(magasin))
                .setNegativeButton("Modifier", null)
                .show();
    }

    /** Étape 3 : création, puis retour à l'écran de connexion (pas de connexion automatique). */
    private void creer(Magasin magasin) {
        findViewById(R.id.bouton_valider).setEnabled(false);
        String adresseEmail = texte(email);
        charger(() -> CompteDao.inscrire(texte(nom), texte(prenom), adresseEmail, motDePasse.getText().toString(),
                texte(telephone), texte(adresse), texte(codePostal), texte(ville),
                Validation.dateNaissance(texte(naissance)), magasin.id, true), id -> {
            Intent intent = new Intent(this, Connexion.class)
                    .putExtra(Connexion.EXTRA_EMAIL, CompteDao.normaliserEmail(adresseEmail))
                    .putExtra(Connexion.EXTRA_MESSAGE, "Ton compte est créé, n° client " + Format.numeroClient(id)
                            + ". Connecte-toi avec ton email et ton mot de passe.")
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }, () -> findViewById(R.id.bouton_valider).setEnabled(true)); // erreur (email déjà pris…) : on peut corriger
    }

    /** Le texte saisi dans un champ, sans espaces autour. */
    private static String texte(EditText champ) {
        return champ.getText().toString().trim();
    }

    /** Le premier message d'erreur de la liste (null si tout est bon). */
    private static String premierProbleme(String... messages) {
        for (String m : messages) {
            if (m != null) {
                return m;
            }
        }
        return null;
    }
}
