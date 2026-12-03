package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import com.example.groupe3sporteo.R;

import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.auth.InscriptionActivity;
import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Magasin;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.vendeur.EspaceVendeurActivity;

/** Onglet « Compte » : se connecter (visiteur), gérer son compte (client), ou rejoindre l'espace vendeur. */
public class CompteActivity extends EcranSporteo {

    /** Onglet Compte : boutons de connexion pour un visiteur, menu du compte pour un client. */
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
        findViewById(R.id.bouton_magasin).setOnClickListener(v -> startActivity(new Intent(this, MonMagasinActivity.class)));
        findViewById(R.id.bouton_espace_vendeur).setOnClickListener(v ->
                startActivity(new Intent(this, EspaceVendeurActivity.class)));
        findViewById(R.id.bouton_deconnexion).setOnClickListener(v -> {
            Session.fermer();
            toast("Tu es déconnecté");
            Connexion.ouvrirEspace(this, null);
        });
    }

    /** Rafraîchi à chaque retour sur l'écran (après une connexion ou une modification du profil). */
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
            details.setText(u.email + "\n" + (u.role.estEmploye() ? u.role.libelle()
                    : "N° client " + Format.numeroClient(u.id)));
        }
        ((TextView) findViewById(R.id.texte_initiales)).setText(u == null ? "" : LigneAffichee.initiales(u.nomComplet()));
        afficher(R.id.image_avatar, u == null);
        afficher(R.id.zone_visiteur, u == null);
        // Tout le monde a « Mes informations » ; commandes, envies et magasin préféré sont pour les clients.
        boolean client = u != null && !u.role.estEmploye();
        afficher(R.id.zone_client, u != null);
        for (int id : new int[]{R.id.bouton_commandes, R.id.bouton_favoris, R.id.bouton_magasin, R.id.trait_magasin}) {
            afficher(id, client);
        }
        if (client) {
            Integer idMagasin = u.idMagasinPrefere;
            charger(CatalogueDao::listerMagasins, magasins -> {
                String nom = "À choisir";
                for (Magasin m : magasins) {
                    if (idMagasin != null && m.id == idMagasin) {
                        nom = m.nom;
                    }
                }
                ((TextView) findViewById(R.id.texte_mon_magasin)).setText(nom);
            });
        }
        afficher(R.id.bouton_espace_vendeur, u != null && u.role.estEmploye());
        afficher(R.id.bouton_deconnexion, u != null);
    }

    /** Montre ou cache un élément de l'écran. */
    private void afficher(int id, boolean visible) {
        findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
