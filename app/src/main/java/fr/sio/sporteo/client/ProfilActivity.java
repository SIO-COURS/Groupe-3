package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.example.groupe3sporteo.R;

import java.util.List;

import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.CompteDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.model.Magasin;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.ui.ListeAdapter;
import fr.sio.sporteo.ui.SaisieDate;

/**
 * Profil complet (EF-C-14), pour un client comme pour un employé : identité, téléphone, date de naissance,
 * adresse, magasin, email de connexion, mot de passe, et suppression du compte (clients, RGPD, ENF-04).
 * Le magasin d'un employé est fixé par la direction : il est affiché mais ne se change pas ici.
 */
public class ProfilActivity extends EcranSporteo {

    private EditText prenom;
    private EditText nom;
    private EditText telephone;
    private EditText naissance;
    private EditText adresse;
    private EditText codePostal;
    private EditText ville;

    /** Mes informations : identité, adresse, email, magasin, mot de passe, suppression du compte. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CONNECTE)) {
            return;
        }
        installerEcran(R.layout.activity_profil, "Mes informations");
        prenom = findViewById(R.id.champ_prenom);
        nom = findViewById(R.id.champ_nom);
        telephone = findViewById(R.id.champ_telephone);
        naissance = findViewById(R.id.champ_naissance);
        SaisieDate.installer(naissance);   // les « / » s'ajoutent tout seuls
        adresse = findViewById(R.id.champ_adresse);
        codePostal = findViewById(R.id.champ_code_postal);
        ville = findViewById(R.id.champ_ville);

        Utilisateur u = moi();
        prenom.setText(u.prenom);
        nom.setText(u.nom);
        telephone.setText(u.telephone);
        naissance.setText(u.anniversaire == null ? "" : Format.date(u.anniversaire));
        adresse.setText(u.adresse);
        codePostal.setText(u.codePostal);
        ville.setText(u.ville);
        boolean client = !u.role.estEmploye();
        ((View) naissance.getParent().getParent()).setVisibility(client ? View.VISIBLE : View.GONE);
        findViewById(R.id.zone_suppression).setVisibility(client ? View.VISIBLE : View.GONE);
        TextView numero = findViewById(R.id.texte_numero);
        numero.setText(client ? "N° client " + Format.numeroClient(u.id) : u.role.libelle());
        ListeAdapter.colorer(numero, LigneAffichee.Pastille.BLEU);

        findViewById(R.id.bouton_enregistrer).setOnClickListener(v -> enregistrer());
        findViewById(R.id.bouton_mot_de_passe).setOnClickListener(v -> changerMotDePasse());
        findViewById(R.id.bouton_email).setOnClickListener(v -> changerEmail());
        findViewById(R.id.bouton_supprimer).setOnClickListener(v -> supprimer());
        findViewById(R.id.carte_magasin).setOnClickListener(v -> {
            if (client) {
                startActivity(new Intent(this, MonMagasinActivity.class));
            } else {
                toast("Ton magasin est attribué par la direction");
            }
        });
        findViewById(R.id.fleche_magasin).setVisibility(client ? View.VISIBLE : View.GONE);
    }

    /** Remplit les champs avec les données actuelles de l'utilisateur. */
    @Override
    protected void onResume() {
        super.onResume();
        Utilisateur u = moi();
        if (u == null) {
            return;
        }
        ((TextView) findViewById(R.id.texte_email)).setText(u.email);
        Integer id = u.role.estEmploye() ? u.idMagasin : u.idMagasinPrefere;
        charger(CatalogueDao::listerMagasins, magasins -> afficherMagasin(u, id, magasins));
    }

    /** Affiche le magasin préféré (client) ou le magasin de rattachement (employé). */
    private void afficherMagasin(Utilisateur u, Integer id, List<Magasin> magasins) {
        TextView titre = findViewById(R.id.texte_magasin);
        TextView detail = findViewById(R.id.texte_magasin_detail);
        if (id == null) {
            titre.setText(u.role.estEmploye() ? "Tous les magasins" : "Aucun magasin choisi");
            detail.setText(u.role.estEmploye() ? "La direction choisit le magasin qu'elle consulte."
                    : "Touche ici pour choisir ton magasin.");
            return;
        }
        for (Magasin m : magasins) {
            if (m.id == id) {
                titre.setText(m.nom);
                detail.setText(m.adresseComplete() + "\n" + m.horaires);
            }
        }
    }

    /** Contrôle les champs puis enregistre le profil en base. */
    private void enregistrer() {
        String probleme = premier(
                Validation.obligatoire(prenom.getText().toString(), "Le prénom"),
                Validation.obligatoire(nom.getText().toString(), "Le nom"),
                Validation.telephone(telephone.getText().toString(), false),
                Validation.verifierDateNaissance(naissance.getText().toString()),
                Validation.codePostal(codePostal.getText().toString()));
        if (probleme != null) {
            toast(probleme);
            return;
        }
        int id = moi().id;
        java.sql.Date date = Validation.dateNaissance(naissance.getText().toString());
        charger(() -> {
            CompteDao.modifierProfil(id, nom.getText().toString(), prenom.getText().toString(),
                    telephone.getText().toString(), adresse.getText().toString(), codePostal.getText().toString(),
                    ville.getText().toString(), date);
            return CompteDao.recharger(id);
        }, u -> {
            Session.mettreAJour(u);
            telephone.setText(u.telephone);
            toast("Informations enregistrées");
        });
    }

    /** Nouvel email (identifiant de connexion) : on redemande le mot de passe pour être sûr que c'est bien lui. */
    private void changerEmail() {
        EditText email = champ("Nouvel email", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                moi().email);
        EditText mdp = champ("Mot de passe actuel", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, "");
        new MaterialAlertDialogBuilder(this).setTitle("Changer mon email")
                .setMessage("C'est ton identifiant pour te connecter.")
                .setView(dansUneFenetre(email, mdp))
                .setPositiveButton("Enregistrer", (d, w) -> {
                    String probleme = moi().role.estEmploye() ? null : Validation.email(email.getText().toString());
                    if (probleme != null) {
                        toast(probleme);
                        return;
                    }
                    int id = moi().id;
                    charger(() -> CompteDao.changerEmail(id, email.getText().toString(), mdp.getText().toString())
                            ? CompteDao.recharger(id) : null, u -> {
                        if (u == null) {
                            toast("Mot de passe incorrect : email inchangé");
                            return;
                        }
                        Session.mettreAJour(u);
                        ((TextView) findViewById(R.id.texte_email)).setText(u.email);
                        toast("Email modifié");
                    });
                })
                .setNegativeButton("Annuler", null).show();
    }

    /** Vérifie l'ancien mot de passe puis enregistre le nouveau (haché en bcrypt). */
    private void changerMotDePasse() {
        EditText ancien = findViewById(R.id.champ_ancien);
        EditText nouveau = findViewById(R.id.champ_nouveau);
        EditText confirmation = findViewById(R.id.champ_confirmation);
        String probleme = premier(Validation.motDePasse(nouveau.getText().toString()),
                Validation.confirmation(nouveau.getText().toString(), confirmation.getText().toString()));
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
        EditText mdp = champ("Ton mot de passe", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, "");
        new MaterialAlertDialogBuilder(this)
                .setTitle("Supprimer mon compte ?")
                .setMessage("Cette action est définitive. Saisis ton mot de passe pour confirmer.")
                .setView(dansUneFenetre(mdp))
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

    /** Le premier message d'erreur de la liste (null si tout est bon). */
    private static String premier(String... messages) {
        for (String m : messages) {
            if (m != null) {
                return m;
            }
        }
        return null;
    }
}
