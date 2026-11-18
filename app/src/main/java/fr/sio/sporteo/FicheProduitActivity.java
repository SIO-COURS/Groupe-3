package fr.sio.sporteo;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.client.PanierActivity;
import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.ClientDao;
import fr.sio.sporteo.data.PanierDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Avis;
import fr.sio.sporteo.model.DispoMagasin;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Variante;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Fiche produit (EF-C-05 à EF-C-07) : reçoit ID_PRODUIT par l'Intent, propose la taille puis la
 * couleur (seulement les combinaisons de VARIANT) et affiche le stock par magasin, relu en base
 * à chaque choix de variante. En plus : envies (EF-C-12), panier (EF-C-08) et avis (EF-C-13).
 */
public class FicheProduitActivity extends EcranSporteo {

    public static final String EXTRA_ID_PRODUIT = "ID_PRODUIT";

    private final List<Variante> variantes = new ArrayList<>();          // toutes les variantes du produit
    private final List<Variante> variantesDeLaTaille = new ArrayList<>(); // celles de la taille choisie
    private int numeroRequete = 0;
    private int idProduit;
    private Variante varianteChoisie;
    private boolean favori;

    private TextView texteNom;
    private TextView texteMarque;
    private TextView textePrix;
    private TextView texteDescription;
    private TextView texteDispo;
    private Spinner choixTaille;
    private Spinner choixCouleur;
    private Button boutonPanier;
    private MaterialButton boutonFavori;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installerEcran(R.layout.activity_fiche_produit, "");

        texteNom = findViewById(R.id.texte_nom);
        texteMarque = findViewById(R.id.texte_marque);
        textePrix = findViewById(R.id.texte_prix);
        texteDescription = findViewById(R.id.texte_description);
        texteDispo = findViewById(R.id.texte_dispo);
        choixTaille = findViewById(R.id.choix_taille);
        choixCouleur = findViewById(R.id.choix_couleur);
        boutonPanier = findViewById(R.id.bouton_panier);
        boutonFavori = findViewById(R.id.bouton_favori);

        boutonPanier.setEnabled(false);
        boutonPanier.setOnClickListener(v -> ajouterAuPanier());
        boutonFavori.setOnClickListener(v -> basculerFavori());
        findViewById(R.id.bouton_avis).setOnClickListener(v -> donnerAvis());

        idProduit = getIntent().getIntExtra(EXTRA_ID_PRODUIT, -1);
        charger(() -> CatalogueDao.getProduit(idProduit), this::afficherProduit);
        chargerAvis();
        if (Session.estClient()) {
            int idClient = Session.utilisateur().id;
            charger(() -> ClientDao.estFavori(idClient, idProduit), oui -> {
                favori = oui;
                dessinerFavori();
            });
        }
    }

    // ------------------------------------------------------------------ produit

    private void afficherProduit(Produit produit) {
        if (produit == null) {
            texteNom.setText("Produit introuvable ou retiré de la vente.");
            boutonFavori.setVisibility(View.GONE);
            return;
        }
        texteNom.setText(produit.getNom());
        texteMarque.setText(produit.getMarque());
        textePrix.setText(String.format(Locale.FRANCE, "%.2f €", produit.getPrix()));
        texteDescription.setText(produit.getDescription());

        int id = produit.getId();
        charger(() -> CatalogueDao.listerVariantes(id), this::afficherVariantes);
    }

    // ------------------------------------------------------------------ taille -> couleur -> stock

    private void afficherVariantes(List<Variante> liste) {
        variantes.clear();
        variantes.addAll(liste);
        if (variantes.isEmpty()) {
            texteDispo.setText("Aucune variante disponible pour ce produit.");
            return;
        }

        List<String> tailles = new ArrayList<>();
        for (Variante v : variantes) {
            if (!tailles.contains(v.getTaille())) {
                tailles.add(v.getTaille());
            }
        }
        choixTaille.setOnItemSelectedListener(new ChoixListener(position -> choisirTaille(tailles.get(position))));
        choixTaille.setAdapter(adapterTexte(tailles));
    }

    /** Ne propose que les couleurs qui existent pour cette taille. */
    private void choisirTaille(String taille) {
        variantesDeLaTaille.clear();
        List<String> couleurs = new ArrayList<>();
        for (Variante v : variantes) {
            if (v.getTaille().equals(taille)) {
                variantesDeLaTaille.add(v);
                couleurs.add(v.getCouleur());
            }
        }
        choixCouleur.setOnItemSelectedListener(new ChoixListener(this::choisirVariante));
        choixCouleur.setAdapter(adapterTexte(couleurs));
    }

    /** Relit le stock en base pour la variante choisie (jamais de valeur gardée en mémoire). */
    private void choisirVariante(int position) {
        if (position < 0 || position >= variantesDeLaTaille.size()) {
            return;
        }
        varianteChoisie = variantesDeLaTaille.get(position);
        int idVariante = varianteChoisie.getId();
        int numero = ++numeroRequete;
        texteDispo.setText("Chargement du stock…");
        boutonPanier.setEnabled(false);

        charger(() -> CatalogueDao.listerDispo(idVariante), dispos -> {
            if (numero == numeroRequete) {
                afficherDispo(dispos);
            }
        });
    }

    /** « Paris : 8 en stock · Lyon : rupture ». Panier actif si au moins un magasin a du stock. */
    private void afficherDispo(List<DispoMagasin> dispos) {
        StringBuilder texte = new StringBuilder();
        boolean disponible = false;
        for (DispoMagasin d : dispos) {
            if (texte.length() > 0) {
                texte.append(" · ");
            }
            texte.append(d.getNomMagasin()).append(" : ");
            if (d.getQuantite() > 0) {
                texte.append(d.getQuantite()).append(" en stock");
                disponible = true;
            } else {
                texte.append("rupture");
            }
        }
        texteDispo.setText(texte.length() == 0 ? "Aucun magasin." : texte.toString());
        boutonPanier.setEnabled(disponible);
    }

    // ------------------------------------------------------------------ panier et envies

    /** Visiteur : on l'invite à se connecter. Employé : le panier est réservé aux clients. */
    private boolean verifierClient(String action) {
        if (Session.estClient()) {
            return true;
        }
        if (Session.estEmploye()) {
            toast("Réservé aux clients : utilise « Nouvelle vente » dans l'espace vendeur");
            return false;
        }
        new AlertDialog.Builder(this).setTitle("Connecte-toi")
                .setMessage("Pour " + action + ", connecte-toi ou crée ton compte en quelques secondes.")
                .setPositiveButton("Se connecter", (d, w) -> startActivity(new Intent(this, Connexion.class)))
                .setNegativeButton("Plus tard", null).show();
        return false;
    }

    private void ajouterAuPanier() {
        if (varianteChoisie == null || !verifierClient("remplir ton panier")) {
            return;
        }
        int idClient = Session.utilisateur().id;
        int idVariante = varianteChoisie.getId();
        executer(() -> {
            PanierDao.ajouter(idClient, idVariante, 1);
            return null;
        }, () -> Snackbar.make(boutonPanier, "Ajouté au panier", Snackbar.LENGTH_LONG)
                .setAction("Voir le panier", v -> startActivity(new Intent(this, PanierActivity.class)))
                .setActionTextColor(ContextCompat.getColor(this, R.color.sporteo_orange))
                .show());
    }

    private void basculerFavori() {
        if (!verifierClient("garder tes envies")) {
            return;
        }
        int idClient = Session.utilisateur().id;
        boolean nouveau = !favori;
        executer(() -> {
            if (nouveau) {
                ClientDao.ajouterFavori(idClient, idProduit);
            } else {
                ClientDao.retirerFavori(idClient, idProduit);
            }
            return null;
        }, () -> {
            favori = nouveau;
            dessinerFavori();
            toast(nouveau ? "Ajouté à tes envies" : "Retiré de tes envies");
        });
    }

    /** Cœur orange = dans les envies ; gris = pas encore. */
    private void dessinerFavori() {
        boutonFavori.setIconTint(ColorStateList.valueOf(ContextCompat.getColor(this,
                favori ? R.color.sporteo_orange : R.color.sporteo_gris_texte)));
        boutonFavori.setContentDescription(favori ? "Retirer de mes envies" : "Ajouter à mes envies");
    }

    // ------------------------------------------------------------------ avis

    private void chargerAvis() {
        charger(() -> CatalogueDao.listerAvis(idProduit), avis -> {
            TextView note = findViewById(R.id.texte_note);
            LinearLayout zone = findViewById(R.id.zone_avis);
            zone.removeAllViews();
            if (avis.isEmpty()) {
                note.setText("Pas encore d'avis sur ce produit.");
            } else {
                double somme = 0;
                for (Avis a : avis) {
                    somme += a.note;
                }
                double moyenne = somme / avis.size();
                note.setText(Format.etoiles(moyenne) + "  " + String.format(Locale.FRANCE, "%.1f/5", moyenne)
                        + " (" + avis.size() + " avis)");
                for (Avis a : avis) {
                    View vue = LayoutInflater.from(this).inflate(R.layout.item_avis, zone, false);
                    ((TextView) vue.findViewById(R.id.texte_auteur)).setText(Format.etoiles(a.note) + "  " + a.auteur
                            + " · " + Format.date(a.date));
                    TextView commentaire = vue.findViewById(R.id.texte_commentaire);
                    commentaire.setText(a.commentaire);
                    commentaire.setVisibility(a.commentaire == null ? View.GONE : View.VISIBLE);
                    zone.addView(vue);
                }
            }
        });
        // Seul un client qui a acheté le produit peut le noter (avis honnêtes).
        if (Session.estClient()) {
            int idClient = Session.utilisateur().id;
            charger(() -> ClientDao.aAchete(idClient, idProduit), achete ->
                    findViewById(R.id.bouton_avis).setVisibility(achete ? View.VISIBLE : View.GONE));
        }
    }

    private void donnerAvis() {
        View vue = LayoutInflater.from(this).inflate(R.layout.dialogue_avis, null);
        RatingBar etoiles = vue.findViewById(R.id.note);
        EditText commentaire = vue.findViewById(R.id.champ_commentaire);
        new AlertDialog.Builder(this).setTitle("Ton avis").setView(vue)
                .setPositiveButton("Publier", (d, w) -> {
                    int note = Math.round(etoiles.getRating());
                    if (note < 1) {
                        toast("Choisis une note de 1 à 5 étoiles");
                        return;
                    }
                    int idClient = Session.utilisateur().id;
                    executer(() -> {
                        ClientDao.enregistrerAvis(idClient, idProduit, note, commentaire.getText().toString());
                        return null;
                    }, () -> {
                        toast("Merci pour ton avis !");
                        chargerAvis();
                    });
                })
                .setNegativeButton("Annuler", null).show();
    }

    // ------------------------------------------------------------------ outils

    private ArrayAdapter<String> adapterTexte(List<String> valeurs) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, valeurs);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    /** Écouteur de Spinner réduit à l'essentiel : « l'élément n° X a été choisi ». */
    private static class ChoixListener implements AdapterView.OnItemSelectedListener {
        private final IntConsumer action;

        ChoixListener(IntConsumer action) {
            this.action = action;
        }

        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            action.accept(position);
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    }
}
