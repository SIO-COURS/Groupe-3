package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.CatalogueActivity;
import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.client.ProfilActivity;
import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.direction.TableauDeBordActivity;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Accueil de l'espace vendeur (EF-T-01, EF-V-01) : chaque rôle voit les tuiles auxquelles il a droit
 * (EF-T-04, EF-V-10). Une alerte s'affiche dès qu'un produit du magasin passe sous son seuil (EF-V-04).
 */
public class EspaceVendeurActivity extends EcranSporteo {

    private final List<Rubrique> magasins = new ArrayList<>();
    private TextView texteRole;
    private LinearLayout ligneTuiles;   // ligne de 2 tuiles en cours de remplissage

    /** Accueil de l'espace vendeur : bonjour, alerte de stock et tuiles selon le rôle. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerEcran(R.layout.activity_espace_vendeur, "");
        Utilisateur u = moi();
        ((TextView) findViewById(R.id.texte_bonjour)).setText("Bonjour " + u.prenom);
        texteRole = findViewById(R.id.texte_role);
        findViewById(R.id.bouton_deconnexion).setOnClickListener(v -> {
            Session.fermer();
            startActivity(new Intent(this, Connexion.class)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        });
        findViewById(R.id.carte_alerte).setOnClickListener(v ->
                startActivity(new Intent(this, StockActivity.class).putExtra(StockActivity.EXTRA_TENSION, true)));

        LinearLayout tuiles = findViewById(R.id.zone_tuiles);
        tuile(tuiles, "Nouvelle vente", "Encaisser un client", R.drawable.ic_caisse,
                R.color.sporteo_orange, R.color.sporteo_orange_pale, VenteActivity.class);
        tuile(tuiles, "Stock", "Réassort et inventaire", R.drawable.ic_stock,
                R.color.sporteo_bleu, R.color.sporteo_bleu_pale, StockActivity.class);
        tuile(tuiles, "Commandes", "Préparer et remettre", R.drawable.ic_commande,
                R.color.univers_cyclisme_1, R.color.sporteo_turquoise_pale, CommandesMagasinActivity.class);
        tuile(tuiles, "Clients", "Fiches et historique", R.drawable.ic_clients,
                R.color.sporteo_navy, R.color.sporteo_navy_pale, ClientsActivity.class);
        tuile(tuiles, "Catalogue", u.role.peutGererCatalogue() ? "Produits, prix HT, TVA" : "Produits et prix, filtres",
                R.drawable.ic_rayons, R.color.univers_randonnee_1, R.color.sporteo_vert_pale, GestionCatalogueActivity.class);
        if (u.role.peutVoirTableauDeBord()) {
            tuile(tuiles, "Tableau de bord", "Ventes, marge, stocks", R.drawable.ic_graphique,
                    R.color.sporteo_orange, R.color.sporteo_orange_pale, TableauDeBordActivity.class);
        }
        tuile(tuiles, "Vitrine client", "Voir le catalogue comme un client", R.drawable.ic_boutique,
                R.color.sporteo_bleu, R.color.sporteo_bleu_pale, CatalogueActivity.class);
        tuile(tuiles, "Mon compte", "Mes informations, mot de passe", R.drawable.ic_nav_compte,
                R.color.sporteo_navy, R.color.sporteo_navy_pale, ProfilActivity.class);

        if (u.role.choisitSonMagasin()) {
            installerChoixMagasin();
        }
    }

    /** Rafraîchit l'alerte de stock à chaque retour sur l'accueil. */
    @Override
    protected void onResume() {
        super.onResume();
        if (texteRole != null) {
            rafraichir();
        }
    }

    /** Deux tuiles par ligne ; la dernière prend toute la largeur si elle est seule. */
    private void tuile(LinearLayout zone, String titre, String sousTitre, int icone, int couleur, int fond,
                       Class<?> ecran) {
        if (ligneTuiles == null || ligneTuiles.getChildCount() == 2) {
            ligneTuiles = new LinearLayout(this);
            ligneTuiles.setOrientation(LinearLayout.HORIZONTAL);
            ligneTuiles.setClipChildren(false);
            zone.addView(ligneTuiles);
        }
        View vue = LayoutInflater.from(this).inflate(R.layout.tuile, ligneTuiles, false);
        ((TextView) vue.findViewById(R.id.texte_titre)).setText(titre);
        ((TextView) vue.findViewById(R.id.texte_sous_titre)).setText(sousTitre);
        ImageView image = vue.findViewById(R.id.image_icone);
        image.setImageResource(icone);
        image.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, couleur)));
        image.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, fond)));
        vue.setOnClickListener(v -> {
            if (Session.magasinActif() == null && ecran != CatalogueActivity.class && ecran != TableauDeBordActivity.class
                    && ecran != GestionCatalogueActivity.class && ecran != ClientsActivity.class
                    && ecran != ProfilActivity.class) {
                toast("Choisis d'abord un magasin");
                return;
            }
            startActivity(new Intent(this, ecran));
        });
        ligneTuiles.addView(vue);
    }

    /** La direction n'a pas de magasin : elle choisit celui qu'elle veut consulter. */
    private void installerChoixMagasin() {
        findViewById(R.id.zone_magasin).setVisibility(View.VISIBLE);
        Spinner choix = findViewById(R.id.choix_magasin);
        charger(StockDao::listerMagasins, liste -> {
            magasins.clear();
            magasins.addAll(liste);
            List<String> noms = new ArrayList<>();
            int position = 0;
            for (int i = 0; i < liste.size(); i++) {
                noms.add(liste.get(i).getNom());
                if (Session.magasinActif() != null && liste.get(i).getId() == Session.magasinActif()) {
                    position = i;
                }
            }
            choix.setAdapter(adapterChoix(noms));
            choix.setSelection(position);
            choix.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                /** La direction change de magasin consulté : tout l'espace vendeur suit. */
                @Override
                public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                    Session.choisirMagasin(magasins.get(pos).getId());
                    rafraichir();
                }

                @Override
                public void onNothingSelected(AdapterView<?> p) {
                }
            });
        });
    }

    /** Rôle, magasin et alerte stock, relus à chaque retour sur l'écran. */
    private void rafraichir() {
        Integer magasin = Session.magasinActif();
        String role = moi().role.libelle();
        if (magasin == null) {
            texteRole.setText(role);
            findViewById(R.id.carte_alerte).setVisibility(View.GONE);
            return;
        }
        charger(() -> new Object[]{StockDao.listerEnTension(magasin), StockDao.listerMagasins()}, r -> {
            @SuppressWarnings("unchecked") List<LigneStock> tension = (List<LigneStock>) r[0];
            @SuppressWarnings("unchecked") List<Rubrique> liste = (List<Rubrique>) r[1];
            String nomMagasin = "";
            for (Rubrique m : liste) {
                if (m.getId() == magasin) {
                    nomMagasin = m.getNom();
                }
            }
            texteRole.setText(role + " · " + nomMagasin);
            int ruptures = 0;
            for (LigneStock l : tension) {
                if (l.enRupture()) {
                    ruptures++;
                }
            }
            View carte = findViewById(R.id.carte_alerte);
            carte.setVisibility(tension.isEmpty() ? View.GONE : View.VISIBLE);
            ((TextView) findViewById(R.id.texte_alerte)).setText(tension.size() + " article"
                    + (tension.size() > 1 ? "s" : "") + " en tension");   // un article = une taille et une couleur
            ((TextView) findViewById(R.id.texte_alerte_detail)).setText((ruptures == 0 ? "Aucune rupture"
                    : "Dont " + ruptures + " en rupture") + ". Touche ici pour prévoir le réassort.");
        });
    }
}
