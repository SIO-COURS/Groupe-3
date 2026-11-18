package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.CatalogueActivity;
import fr.sio.sporteo.auth.Connexion;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerEcran(R.layout.activity_espace_vendeur, "Espace vendeur");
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
        tuile(tuiles, "Stock du magasin", "Quantités, réassort, inventaire", R.color.sporteo_bleu, StockActivity.class);
        tuile(tuiles, "Nouvelle vente", "Encaisser un client en magasin", R.color.sporteo_orange, VenteActivity.class);
        tuile(tuiles, "Commandes", "Suivre et faire avancer les commandes", R.color.sporteo_turquoise,
                CommandesMagasinActivity.class);
        tuile(tuiles, "Clients", "Fiche et historique d'un client", R.color.sporteo_navy, ClientsActivity.class);
        if (u.role.peutGererCatalogue()) {
            tuile(tuiles, "Gérer le catalogue", "Produits, prix, variantes", R.color.sporteo_bleu,
                    GestionCatalogueActivity.class);
        }
        if (u.role.peutVoirTableauDeBord()) {
            tuile(tuiles, "Tableau de bord", "Chiffre d'affaires, marge, meilleures ventes", R.color.sporteo_orange,
                    TableauDeBordActivity.class);
        }
        tuile(tuiles, "Vitrine client", "Voir le catalogue comme un client", R.color.sporteo_gris_texte,
                CatalogueActivity.class);

        if (u.role.choisitSonMagasin()) {
            installerChoixMagasin();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (texteRole != null) {
            rafraichir();
        }
    }

    private void tuile(LinearLayout zone, String titre, String sousTitre, int couleur, Class<?> ecran) {
        View vue = LayoutInflater.from(this).inflate(R.layout.tuile, zone, false);
        ((TextView) vue.findViewById(R.id.texte_titre)).setText(titre);
        ((TextView) vue.findViewById(R.id.texte_sous_titre)).setText(sousTitre);
        vue.findViewById(R.id.repere).setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, couleur)));
        vue.setOnClickListener(v -> {
            if (Session.magasinActif() == null && ecran != CatalogueActivity.class && ecran != TableauDeBordActivity.class
                    && ecran != GestionCatalogueActivity.class && ecran != ClientsActivity.class) {
                toast("Choisis d'abord un magasin");
                return;
            }
            startActivity(new Intent(this, ecran));
        });
        zone.addView(vue);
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
            ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, noms);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            choix.setAdapter(a);
            choix.setSelection(position);
            choix.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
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
        String role = moi().role.name().toLowerCase();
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
            ((TextView) findViewById(R.id.texte_alerte)).setText("⚠ " + tension.size() + " produit"
                    + (tension.size() > 1 ? "s" : "") + " en tension, dont " + ruptures + " en rupture. "
                    + "Touche ici pour prévoir le réassort.");
        });
    }
}
