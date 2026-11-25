package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.example.groupe3sporteo.R;

import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.auth.InscriptionActivity;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.vendeur.EspaceVendeurActivity;

/** Onglet « Compte » : se connecter (visiteur), gérer son compte (client), ou rejoindre l'espace vendeur. */
public class CompteActivity extends EcranSporteo {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installerEcran(R.layout.activity_compte, "");
        findViewById(R.id.bouton_retour).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        findViewById(R.id.bouton_se_connecter).setOnClickListener(v -> startActivity(new Intent(this, Connexion.class)));
        findViewById(R.id.bouton_creer_compte).setOnClickListener(v ->
                startActivity(new Intent(this, InscriptionActivity.class)));
        findViewById(R.id.bouton_commandes).setOnClickListener(v ->
                startActivity(new Intent(this, MesCommandesActivity.class)));
        findViewById(R.id.bouton_favoris).setOnClickListener(v -> startActivity(new Intent(this, FavorisActivity.class)));
        findViewById(R.id.bouton_profil).setOnClickListener(v -> startActivity(new Intent(this, ProfilActivity.class)));
        findViewById(R.id.bouton_espace_vendeur).setOnClickListener(v ->
                startActivity(new Intent(this, EspaceVendeurActivity.class)));
        findViewById(R.id.bouton_deconnexion).setOnClickListener(v -> {
            Session.fermer();
            toast("Tu es déconnecté");
            Connexion.ouvrirEspace(this, null);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Rafraîchi à chaque retour : après une connexion ou une modification du profil.
        Utilisateur u = moi();
        TextView bonjour = findViewById(R.id.texte_bonjour);
        TextView details = findViewById(R.id.texte_details);
        if (u == null) {
            bonjour.setText("Bienvenue chez Sporteo");
            details.setText("Connecte-toi pour acheter, suivre tes commandes et garder tes envies.");
        } else {
            bonjour.setText("Bonjour " + u.prenom + " !");
            details.setText(u.email + (u.role.estEmploye() ? "\n" + u.role.libelle() : ""));
        }
        ((TextView) findViewById(R.id.texte_initiales)).setText(u == null ? "" : LigneAffichee.initiales(u.nomComplet()));
        afficher(R.id.image_avatar, u == null);
        afficher(R.id.zone_visiteur, u == null);
        afficher(R.id.zone_client, u != null && !u.role.estEmploye());
        afficher(R.id.bouton_espace_vendeur, u != null && u.role.estEmploye());
        afficher(R.id.bouton_deconnexion, u != null);
    }

    private void afficher(int id, boolean visible) {
        findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
