package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.commande.CommandeDetailActivity;
import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.ClientDao;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.LignePanier;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.ui.DialogueRecherche;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.ui.ListeAdapter;

/**
 * Vente en magasin (EF-V-05, EF-V-07) : le vendeur reste à côté du client, choisit les articles
 * (avec le stock du magasin sous les yeux), encaisse par carte ou en espèces, et c'est réglé.
 * Le stock baisse au moment de l'encaissement, dans la même transaction que la commande.
 */
public class VenteActivity extends EcranSporteo {

    private final List<LignePanier> articles = new ArrayList<>();
    private ClientResume client;   // null = client de passage
    private int idMagasin;

    /** Vente en caisse : client (ou client de passage), articles, mode de paiement, encaissement. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        Integer magasin = Session.magasinActif();
        if (magasin == null) {
            toast("Choisis d'abord un magasin");
            finish();
            return;
        }
        idMagasin = magasin;
        installerEcran(R.layout.activity_vente, "Nouvelle vente");
        findViewById(R.id.bouton_client).setOnClickListener(v -> choisirClient());
        findViewById(R.id.bouton_ajouter).setOnClickListener(v -> choisirProduit());
        findViewById(R.id.bouton_encaisser).setOnClickListener(v -> encaisser());
        afficherArticles();
    }

    // ------------------------------------------------------------------ client

    /** Choisit un client du magasin par recherche ; un 2e appui revient à « client de passage ». */
    private void choisirClient() {
        if (client != null) {
            client = null;   // 2e appui : on revient à « client de passage »
            afficherClient();
            return;
        }
        Integer magasin = Session.magasinActif();
        DialogueRecherche.ouvrir(this, "Choisir un client", "N° client, nom, email ou téléphone",
                texte -> ClientDao.rechercherClients(magasin, texte),
                c -> "Client n° " + Format.numeroClient(c.id) + " · " + c.nomComplet() + "\n" + c.email, c -> {
                    client = c;
                    afficherClient();
                });
    }

    /** Affiche le client choisi (n° et nom) ou « Client de passage ». */
    private void afficherClient() {
        ((TextView) findViewById(R.id.texte_client)).setText(client == null ? "Client de passage"
                : "Client n° " + Format.numeroClient(client.id) + " · " + client.nomComplet());
        ((TextView) findViewById(R.id.bouton_client)).setText(client == null ? "Choisir" : "Retirer");
    }

    // ------------------------------------------------------------------ articles

    /** Cherche un produit par nom, marque ou rayon, puis fait choisir la taille et la couleur. */
    private void choisirProduit() {
        DialogueRecherche.ouvrir(this, "Ajouter un article", "Nom, marque, rayon…", texte -> {
            FiltreProduit filtre = new FiltreProduit();
            filtre.texte = texte;
            return CatalogueDao.listerProduits(filtre);
        }, p -> p.getNom() + " · " + Format.prix(p.getPrix()), this::choisirVariante);
    }

    /** Montre les tailles/couleurs ET le stock de CE magasin, pour ne pas vendre ce qu'on n'a pas. */
    private void choisirVariante(Produit produit) {
        charger(() -> StockDao.listerStockProduit(idMagasin, produit.getId()), variantes -> {
            if (variantes.isEmpty()) {
                toast("Ce produit n'est pas référencé dans ce magasin");
                return;
            }
            String[] libelles = new String[variantes.size()];
            for (int i = 0; i < variantes.size(); i++) {
                LigneStock v = variantes.get(i);
                libelles[i] = v.taille + " · " + v.couleur + " — " + (v.enRupture() ? "rupture" : v.quantite + " en stock");
            }
            new MaterialAlertDialogBuilder(this).setTitle(produit.getNom())
                    .setItems(libelles, (d, i) -> choisirQuantite(produit, variantes.get(i)))
                    .setNegativeButton("Annuler", null).show();
        });
    }

    /** Demande la quantité, sans dépasser le stock du magasin. */
    private void choisirQuantite(Produit produit, LigneStock variante) {
        int dejaChoisi = 0;
        for (LignePanier a : articles) {
            if (a.idVariante == variante.idVariante) {
                dejaChoisi = a.quantite;
            }
        }
        int restant = variante.quantite - dejaChoisi;
        if (restant <= 0) {
            toast("Plus de stock disponible pour cette variante dans ce magasin");
            return;
        }
        EditText champ = champ("Quantité", InputType.TYPE_CLASS_NUMBER, "1");
        new MaterialAlertDialogBuilder(this).setTitle("Quantité")
                .setMessage(restant + " disponible" + (restant > 1 ? "s" : "") + " dans ce magasin")
                .setView(dansUneFenetre(champ))
                .setPositiveButton("Ajouter", (d, w) -> {
                    Integer quantite = Validation.entierPositif(champ.getText().toString());
                    if (quantite == null || quantite > restant) {
                        toast("Choisis une quantité entre 1 et " + restant);
                        return;
                    }
                    ajouter(produit, variante, quantite);
                })
                .setNegativeButton("Annuler", null).show();
    }

    /** Ajoute la ligne (ou additionne si la variante est déjà dans la vente). */
    private void ajouter(Produit produit, LigneStock variante, int quantite) {
        for (int i = 0; i < articles.size(); i++) {
            LignePanier a = articles.get(i);
            if (a.idVariante == variante.idVariante) {
                articles.set(i, a.avecQuantite(a.quantite + quantite));
                afficherArticles();
                return;
            }
        }
        articles.add(new LignePanier(variante.idVariante, produit.getId(), produit.getNom(), variante.taille,
                variante.couleur, produit.getPrix(), quantite, produit.getUnivers(), produit.getSousCategorie(),
                variante.quantite, produit.getImage()));
        afficherArticles();
    }

    /** Affiche les articles du ticket et le total TTC. */
    private void afficherArticles() {
        LinearLayout zone = findViewById(R.id.zone_articles);
        zone.removeAllViews();
        double total = 0;
        for (LignePanier a : articles) {
            total += a.total();
            View vue = LayoutInflater.from(this).inflate(R.layout.item_ligne, zone, false);
            ListeAdapter.remplir(vue, new LigneAffichee(a.nomProduit, a.taille + " · " + a.couleur + "\n"
                    + a.quantite + " × " + Format.prix(a.prix), Format.prix(a.total()), a)
                    .avecPhoto(a.image, a.univers, a.categorie));
            View retirer = vue.findViewById(R.id.bouton_retirer);
            retirer.setVisibility(View.VISIBLE);
            retirer.setOnClickListener(v -> {
                articles.remove(a);
                afficherArticles();
            });
            zone.addView(vue);
        }
        findViewById(R.id.texte_vide).setVisibility(articles.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.texte_total)).setText(Format.prix(total));
        findViewById(R.id.bouton_encaisser).setEnabled(!articles.isEmpty());
    }

    // ------------------------------------------------------------------ encaissement

    /** Confirmation puis vente enregistrée en une seule transaction (commande, stock, historique). */
    private void encaisser() {
        RadioGroup paiement = findViewById(R.id.choix_paiement);
        String mode = paiement.getCheckedRadioButtonId() == R.id.paiement_especes
                ? CommandeDao.PAIEMENT_ESPECES : CommandeDao.PAIEMENT_CB;
        boolean remise = ((CheckBox) findViewById(R.id.case_remise)).isChecked();
        String total = ((TextView) findViewById(R.id.texte_total)).getText().toString();
        confirmer("Encaisser " + total + " ?",
                (CommandeDao.PAIEMENT_CB.equals(mode) ? "Carte bancaire" : "Espèces")
                        + (remise ? "\nLe client repart avec ses articles." : "\nCommande à préparer."),
                "Encaisser", () -> {
                    findViewById(R.id.bouton_encaisser).setEnabled(false);
                    int idVendeur = moi().id;
                    Integer idClient = client == null ? null : client.id;
                    List<LignePanier> copie = new ArrayList<>(articles);
                    charger(() -> CommandeDao.creerVenteMagasin(idVendeur, idMagasin, idClient, copie, mode, remise),
                            idCommande -> {
                                toast("Vente enregistrée : commande n°" + idCommande);
                                startActivity(new Intent(this, CommandeDetailActivity.class)
                                        .putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, idCommande));
                                finish();
                            }, () -> findViewById(R.id.bouton_encaisser).setEnabled(true));
                });
    }
}
