package fr.sio.sporteo;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.ui.ListeAdapter;
import fr.sio.sporteo.ui.Photo;
import fr.sio.sporteo.ui.Visuel;

/**
 * Fiche produit (EF-C-05 à EF-C-07) : reçoit ID_PRODUIT par l'Intent, propose la taille puis la
 * couleur (seulement les combinaisons de VARIANT) et affiche le stock par magasin, relu en base
 * à chaque choix de variante. En plus : envies (EF-C-12), panier (EF-C-08) et avis (EF-C-13).
 *
 * Rupture de stock : les tailles et couleurs épuisées sont barrées, un encadré orange l'annonce et
 * le bouton panier est bloqué. PanierDao refuse de toute façon l'ajout, même si le stock vient de bouger.
 */
public class FicheProduitActivity extends EcranSporteo {

    public static final String EXTRA_ID_PRODUIT = "ID_PRODUIT";

    /** En dessous, on prévient « Plus que 3 » dans le magasin. */
    private static final int BIENTOT_EPUISE = 3;

    private final List<Variante> variantes = new ArrayList<>();   // toutes les variantes du produit
    private int numeroRequete = 0;
    private int idProduit;
    private Variante varianteChoisie;
    private boolean favori;

    private TextView texteNom;
    private LinearLayout zoneDispo;
    private ChipGroup choixTaille;
    private ChipGroup choixCouleur;
    private View zoneRupture;
    private TextView texteRupture;
    private MaterialButton boutonPanier;
    private MaterialButton boutonFavori;

    /** Fiche produit : photo, prix HT/TVA, tailles et couleurs, stock par magasin, avis, panier. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        installerEcran(R.layout.activity_fiche_produit, "");

        texteNom = findViewById(R.id.texte_nom);
        zoneDispo = findViewById(R.id.zone_dispo);
        choixTaille = findViewById(R.id.choix_taille);
        choixCouleur = findViewById(R.id.choix_couleur);
        zoneRupture = findViewById(R.id.zone_rupture);
        texteRupture = findViewById(R.id.texte_rupture);
        boutonPanier = findViewById(R.id.bouton_panier);
        boutonFavori = findViewById(R.id.bouton_favori);

        boutonPanier.setEnabled(false);
        boutonPanier.setOnClickListener(v -> ajouterAuPanier());
        boutonFavori.setOnClickListener(v -> basculerFavori());
        findViewById(R.id.bouton_retour).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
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

    /** Remplit la fiche avec le produit lu en base (ou un message s'il est retiré de la vente). */
    private void afficherProduit(Produit produit) {
        if (produit == null) {
            texteNom.setText("Produit introuvable ou retiré de la vente.");
            boutonFavori.setVisibility(View.GONE);
            findViewById(R.id.zone_choix).setVisibility(View.GONE);
            findViewById(R.id.pied).setVisibility(View.GONE);
            return;
        }
        Visuel.doux(findViewById(R.id.fond_visuel), (ImageView) findViewById(R.id.image_visuel),
                produit.getUnivers(), produit.getSousCategorie(), 0, produit.enRupture());
        Photo.afficher(findViewById(R.id.image_photo), Photo.grande(produit.getImage()));
        texteNom.setText(produit.getNom());
        ((TextView) findViewById(R.id.texte_marque)).setText(produit.getMarque());
        String pourQui = Format.publicCible(produit.getPublic());
        ((TextView) findViewById(R.id.texte_rayon)).setText(produit.getUnivers() + " › " + produit.getCategorie()
                + " › " + produit.getSousCategorie() + (pourQui.isEmpty() ? "" : " · " + pourQui)
                + " · Réf. " + Format.numeroClient(produit.getId()));
        ((TextView) findViewById(R.id.texte_prix)).setText(Format.prix(produit.getPrix()));
        ((TextView) findViewById(R.id.texte_prix_grand)).setText(Format.prix(produit.getPrix()));
        ((TextView) findViewById(R.id.texte_prix_detail)).setText("TTC, soit " + Format.prixHt(produit.getPrixHt())
                + "\n+ " + Format.prix(produit.getMontantTva()) + " de TVA (" + Format.taux(produit.getTauxTva()) + ")");
        TextView credit = findViewById(R.id.texte_credit);
        credit.setText(produit.getCredit() == null ? "" : "Photo : " + produit.getCredit());
        credit.setVisibility(produit.getCredit() == null ? View.GONE : View.VISIBLE);
        TextView description = findViewById(R.id.texte_description);
        description.setText(produit.getDescription());
        description.setVisibility(produit.getDescription() == null ? View.GONE : View.VISIBLE);

        int id = produit.getId();
        charger(() -> CatalogueDao.listerVariantes(id), this::afficherVariantes);
    }

    // ------------------------------------------------------------------ taille -> couleur -> stock

    /** Les puces de taille ; une taille épuisée partout est barrée. */
    private void afficherVariantes(List<Variante> liste) {
        variantes.clear();
        variantes.addAll(liste);
        choixTaille.removeAllViews();
        if (variantes.isEmpty()) {
            findViewById(R.id.zone_choix).setVisibility(View.GONE);
            montrerRupture("Ce produit n'est pas encore proposé à la vente.");
            return;
        }
        List<String> tailles = new ArrayList<>();
        Variante premiereDispo = null;
        for (Variante v : variantes) {
            if (!tailles.contains(v.getTaille())) {
                tailles.add(v.getTaille());
            }
            if (premiereDispo == null && !v.enRupture()) {
                premiereDispo = v;
            }
        }
        // On ouvre sur une taille qui existe en stock, s'il y en a une.
        String tailleDepart = premiereDispo == null ? tailles.get(0) : premiereDispo.getTaille();
        for (String taille : tailles) {
            Chip puce = puce(taille, tailleEnRupture(taille));
            puce.setOnClickListener(v -> choisirTaille(taille));
            choixTaille.addView(puce);
            if (taille.equals(tailleDepart)) {
                choixTaille.check(puce.getId());
            }
        }
        choisirTaille(tailleDepart);
    }

    /** Vrai si cette taille est épuisée dans toutes ses couleurs. */
    private boolean tailleEnRupture(String taille) {
        for (Variante v : variantes) {
            if (v.getTaille().equals(taille) && !v.enRupture()) {
                return false;
            }
        }
        return true;
    }

    /** Ne propose que les couleurs qui existent pour cette taille ; garde la même couleur si elle existe. */
    private void choisirTaille(String taille) {
        String couleurAvant = varianteChoisie == null ? null : varianteChoisie.getCouleur();
        Variante choix = null;
        choixCouleur.removeAllViews();
        for (Variante v : variantes) {
            if (!v.getTaille().equals(taille)) {
                continue;
            }
            Chip puce = puce(v.getCouleur(), v.enRupture());
            Integer teinte = Visuel.couleurArticle(v.getCouleur());
            if (teinte != null) {
                puce.setChipIcon(Visuel.rond(this, teinte));
                puce.setChipIconVisible(true);
                puce.setChipIconSize(16 * getResources().getDisplayMetrics().density);
                puce.setIconStartPadding(4 * getResources().getDisplayMetrics().density);
            }
            puce.setTag(v);
            puce.setOnClickListener(c -> choisirVariante(v));
            choixCouleur.addView(puce);
            if (choix == null || (choix.enRupture() && !v.enRupture())
                    || (v.getCouleur().equals(couleurAvant) && !v.enRupture())) {
                choix = v;
            }
        }
        for (int i = 0; i < choixCouleur.getChildCount(); i++) {
            if (choixCouleur.getChildAt(i).getTag() == choix) {
                choixCouleur.check(choixCouleur.getChildAt(i).getId());
            }
        }
        choisirVariante(choix);
    }

    /** Une pastille de choix ; barrée et estompée si l'article est épuisé partout. */
    private Chip puce(String texte, boolean rupture) {
        Chip puce = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
        puce.setId(View.generateViewId());
        puce.setText(texte);
        puce.setCheckable(true);
        if (rupture) {
            puce.setPaintFlags(puce.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            puce.setAlpha(0.5f);
            puce.setContentDescription(texte + ", rupture de stock");
        }
        return puce;
    }

    /** Relit le stock en base pour la variante choisie (jamais de valeur gardée en mémoire). */
    private void choisirVariante(Variante variante) {
        if (variante == null) {
            return;
        }
        varianteChoisie = variante;
        int numero = ++numeroRequete;
        boutonPanier.setEnabled(false);
        charger(() -> CatalogueDao.listerDispo(variante.getId()), dispos -> {
            if (numero == numeroRequete) {
                afficherDispo(variante, dispos);
            }
        });
    }

    /**
     * Une ligne par magasin, « ton magasin » en premier. Un vendeur ne voit que le stock de SON magasin.
     * Panier actif si au moins un magasin a du stock.
     */
    private void afficherDispo(Variante variante, List<DispoMagasin> tous) {
        zoneDispo.removeAllViews();
        Integer mien = Session.monMagasin();
        boolean seulementLeMien = Session.estEmploye() && mien != null;
        List<DispoMagasin> dispos = new ArrayList<>();
        for (DispoMagasin d : tous) {
            if (mien != null && d.getIdMagasin() == mien) {
                dispos.add(0, d);
            } else if (!seulementLeMien) {
                dispos.add(d);
            }
        }
        boolean disponible = false;
        for (DispoMagasin d : dispos) {
            View vue = LayoutInflater.from(this).inflate(R.layout.item_dispo, zoneDispo, false);
            boolean leMien = mien != null && d.getIdMagasin() == mien;
            TextView nom = vue.findViewById(R.id.texte_magasin);
            nom.setText(leMien ? (Session.estEmploye() ? "Mon magasin · " : "Ton magasin · ") + d.getNomMagasin()
                    : d.getNomMagasin());
            if (leMien) {
                nom.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(this, R.font.poppins_semibold));
            }
            TextView quantite = vue.findViewById(R.id.texte_quantite);
            int n = d.getQuantite();
            if (n == 0) {
                quantite.setText("Rupture");
                ListeAdapter.colorer(quantite, LigneAffichee.Pastille.ORANGE);
            } else if (n <= BIENTOT_EPUISE) {
                quantite.setText("Plus que " + n);
                ListeAdapter.colorer(quantite, LigneAffichee.Pastille.ORANGE_PALE);
            } else {
                quantite.setText(n + " en stock");
                ListeAdapter.colorer(quantite, LigneAffichee.Pastille.VERT);
            }
            zoneDispo.addView(vue);
            disponible |= n > 0;
        }
        if (disponible) {
            zoneRupture.setVisibility(View.GONE);
            boutonPanier.setText("Ajouter au panier");
            boutonPanier.setIconResource(R.drawable.ic_nav_panier);
            boutonPanier.setEnabled(true);
        } else {
            boolean toutEpuise = true;
            for (Variante v : variantes) {
                toutEpuise &= v.enRupture() || v == variante;
            }
            montrerRupture(toutEpuise
                    ? "Ce produit est épuisé dans tous nos magasins. Garde-le dans tes envies pour y revenir."
                    : variante.getTaille() + " · " + variante.getCouleur()
                            + " n'est plus disponible. Choisis une autre taille ou une autre couleur.");
        }
    }

    /** Encadré orange + bouton bloqué : le client voit tout de suite qu'il ne peut pas l'ajouter. */
    private void montrerRupture(String explication) {
        zoneRupture.setVisibility(View.VISIBLE);
        texteRupture.setText(explication);
        boutonPanier.setText("Rupture de stock");
        boutonPanier.setIconResource(R.drawable.ic_rupture);
        boutonPanier.setEnabled(false);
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
        new MaterialAlertDialogBuilder(this).setTitle("Connecte-toi")
                .setMessage("Pour " + action + ", connecte-toi ou crée ton compte en quelques secondes.")
                .setPositiveButton("Se connecter", (d, w) -> startActivity(new Intent(this, Connexion.class)))
                .setNegativeButton("Plus tard", null).show();
        return false;
    }

    /** Ajoute la variante choisie au panier ; la base refuse si le stock ne suffit pas. */
    private void ajouterAuPanier() {
        if (varianteChoisie == null || !verifierClient("remplir ton panier")) {
            return;
        }
        int idClient = Session.utilisateur().id;
        Variante variante = varianteChoisie;
        charger(() -> {
            PanierDao.ajouter(idClient, variante.getId(), 1);
            return true;
        }, ok -> Snackbar.make(boutonPanier, "Ajouté au panier", Snackbar.LENGTH_LONG)
                .setAnchorView(R.id.pied)
                .setAction("Voir le panier", v -> startActivity(new Intent(this, PanierActivity.class)))
                .setActionTextColor(ContextCompat.getColor(this, R.color.sporteo_orange))
                .show(), () -> choisirVariante(variante));   // refusé : le stock a bougé, on réaffiche la vérité
    }

    /** Cœur : ajoute ou retire le produit des envies du client. */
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

    /** Cœur orange plein = dans les envies ; gris vide = pas encore. */
    private void dessinerFavori() {
        boutonFavori.setIconResource(favori ? R.drawable.ic_coeur : R.drawable.ic_nav_envies);
        boutonFavori.setIconTint(ColorStateList.valueOf(ContextCompat.getColor(this,
                favori ? R.color.sporteo_orange : R.color.sporteo_gris_texte)));
        boutonFavori.setContentDescription(favori ? "Retirer de mes envies" : "Ajouter à mes envies");
    }

    // ------------------------------------------------------------------ avis

    /** Note moyenne et derniers avis clients. */
    private void chargerAvis() {
        charger(() -> CatalogueDao.listerAvis(idProduit), avis -> {
            TextView resume = findViewById(R.id.texte_note);
            LinearLayout zone = findViewById(R.id.zone_avis);
            zone.removeAllViews();
            findViewById(R.id.zone_note).setVisibility(avis.isEmpty() ? View.GONE : View.VISIBLE);
            if (avis.isEmpty()) {
                resume.setText("Pas encore d'avis sur ce produit.");
                return;
            }
            double somme = 0;
            for (Avis a : avis) {
                somme += a.note;
            }
            String moyenne = String.format(Locale.FRANCE, "%.1f", somme / avis.size());
            ((TextView) findViewById(R.id.texte_moyenne)).setText(moyenne);
            resume.setText(moyenne + " sur 5 · " + avis.size() + " avis");
            for (Avis a : avis) {
                View vue = LayoutInflater.from(this).inflate(R.layout.item_avis, zone, false);
                ((TextView) vue.findViewById(R.id.texte_initiales)).setText(LigneAffichee.initiales(a.auteur));
                ((TextView) vue.findViewById(R.id.texte_auteur)).setText(a.auteur);
                ((TextView) vue.findViewById(R.id.texte_date)).setText(Format.date(a.date));
                ((TextView) vue.findViewById(R.id.texte_etoiles)).setText(Format.etoiles(a.note));
                TextView commentaire = vue.findViewById(R.id.texte_commentaire);
                commentaire.setText(a.commentaire);
                commentaire.setVisibility(a.commentaire == null ? View.GONE : View.VISIBLE);
                zone.addView(vue);
            }
        });
        // Seul un client qui a acheté le produit peut le noter (avis honnêtes).
        if (Session.estClient()) {
            int idClient = Session.utilisateur().id;
            charger(() -> ClientDao.aAchete(idClient, idProduit), achete ->
                    findViewById(R.id.bouton_avis).setVisibility(achete ? View.VISIBLE : View.GONE));
        }
    }

    /** Fenêtre pour noter le produit (réservé aux clients qui l'ont acheté). */
    private void donnerAvis() {
        View vue = LayoutInflater.from(this).inflate(R.layout.dialogue_avis, null);
        RatingBar etoiles = vue.findViewById(R.id.note);
        EditText commentaire = vue.findViewById(R.id.champ_commentaire);
        new MaterialAlertDialogBuilder(this).setTitle("Ton avis").setView(vue)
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
}
