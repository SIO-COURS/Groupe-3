package fr.sio.sporteo.vendeur;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.groupe3sporteo.R;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.GestionCatalogueDao;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.model.ProduitGestion;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.model.Variante;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Créer ou modifier un produit (EF-V-09). Un produit vendu n'est jamais supprimé : on le retire
 * de la vente (interrupteur « En vente »), il disparaît alors du catalogue client.
 */
public class EditionProduitActivity extends EcranSporteo {

    public static final String EXTRA_ID_PRODUIT = "ID_PRODUIT";

    private final List<Rubrique> categories = new ArrayList<>();
    private final List<Rubrique> marques = new ArrayList<>();
    private Integer idProduit;   // null = nouveau produit

    private EditText nom;
    private EditText prixVente;
    private EditText prixAchat;
    private EditText description;
    private Spinner choixCategorie;
    private Spinner choixMarque;
    private MaterialSwitch actif;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.GESTION_CATALOGUE)) {
            return;
        }
        int id = getIntent().getIntExtra(EXTRA_ID_PRODUIT, -1);
        idProduit = id > 0 ? id : null;
        installerEcran(R.layout.activity_edition_produit, idProduit == null ? "Nouveau produit" : "Modifier le produit");
        nom = findViewById(R.id.champ_nom);
        prixVente = findViewById(R.id.champ_prix_vente);
        prixAchat = findViewById(R.id.champ_prix_achat);
        description = findViewById(R.id.champ_description);
        choixCategorie = findViewById(R.id.choix_categorie);
        choixMarque = findViewById(R.id.choix_marque);
        actif = findViewById(R.id.interrupteur_actif);
        findViewById(R.id.bouton_enregistrer).setOnClickListener(v -> enregistrer());
        findViewById(R.id.bouton_variante).setOnClickListener(v -> ajouterVariante());

        // Listes déroulantes d'abord, puis le produit (pour pouvoir sélectionner sa catégorie).
        Integer aCharger = idProduit;
        charger(() -> new Object[]{GestionCatalogueDao.listerCategories(), CatalogueDao.listerMarques(),
                aCharger == null ? null : GestionCatalogueDao.getProduit(aCharger)}, r -> {
            @SuppressWarnings("unchecked") List<Rubrique> c = (List<Rubrique>) r[0];
            @SuppressWarnings("unchecked") List<Rubrique> m = (List<Rubrique>) r[1];
            categories.addAll(c);
            marques.addAll(m);
            remplir(choixCategorie, categories, null);
            remplir(choixMarque, marques, "Sans marque");
            ProduitGestion p = (ProduitGestion) r[2];
            if (p != null) {
                afficher(p);
            }
        });
    }

    private void remplir(Spinner spinner, List<Rubrique> valeurs, String premiere) {
        List<String> noms = new ArrayList<>();
        if (premiere != null) {
            noms.add(premiere);
        }
        for (Rubrique r : valeurs) {
            noms.add(r.getNom());
        }
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, noms);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(a);
    }

    private void afficher(ProduitGestion p) {
        nom.setText(p.nom);
        prixVente.setText(String.format(Locale.FRANCE, "%.2f", p.prixVente));
        prixAchat.setText(String.format(Locale.FRANCE, "%.2f", p.prixAchat));
        description.setText(p.description);
        actif.setChecked(p.actif);
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).getId() == p.idCategorie) {
                choixCategorie.setSelection(i);
            }
        }
        for (int i = 0; i < marques.size(); i++) {
            if (p.idMarque != null && marques.get(i).getId() == p.idMarque) {
                choixMarque.setSelection(i + 1);
            }
        }
        chargerVariantes();
    }

    private void chargerVariantes() {
        if (idProduit == null) {
            return;
        }
        int id = idProduit;
        charger(() -> CatalogueDao.listerVariantes(id), variantes -> {
            ((LinearLayout) findViewById(R.id.zone_variantes)).setVisibility(View.VISIBLE);
            StringBuilder texte = new StringBuilder();
            for (Variante v : variantes) {
                texte.append("• ").append(v.getTaille()).append(" · ").append(v.getCouleur()).append('\n');
            }
            ((TextView) findViewById(R.id.texte_variantes)).setText(variantes.isEmpty()
                    ? "Aucune variante : ajoute au moins une taille / couleur pour pouvoir vendre ce produit."
                    : texte.toString().trim());
        });
    }

    private void enregistrer() {
        Double vente = Validation.prix(prixVente.getText().toString());
        Double achat = Validation.prix(prixAchat.getText().toString());
        String probleme = Validation.obligatoire(nom.getText().toString(), "Le nom");
        if (probleme == null && categories.isEmpty()) {
            probleme = "Les catégories ne sont pas encore chargées";
        }
        if (probleme == null && (vente == null || achat == null)) {
            probleme = "Saisis des prix valides (ex. 49,90)";
        }
        if (probleme == null && achat > vente) {
            probleme = "Attention : le prix d'achat est supérieur au prix de vente (marge négative)";
        }
        if (probleme != null) {
            toast(probleme);
            return;
        }
        int categorie = categories.get(choixCategorie.getSelectedItemPosition()).getId();
        int posMarque = choixMarque.getSelectedItemPosition();
        Integer marque = posMarque <= 0 ? null : marques.get(posMarque - 1).getId();
        Integer id = idProduit;
        charger(() -> GestionCatalogueDao.enregistrer(id, nom.getText().toString(), categorie, marque, vente, achat,
                description.getText().toString(), actif.isChecked()), nouvelId -> {
            boolean creation = idProduit == null;
            idProduit = nouvelId;
            changerTitre("Modifier le produit");
            toast(creation ? "Produit créé : ajoute maintenant ses tailles et couleurs" : "Produit enregistré");
            chargerVariantes();
        });
    }

    private void ajouterVariante() {
        if (idProduit == null) {
            return;
        }
        LinearLayout zone = new LinearLayout(this);
        zone.setOrientation(LinearLayout.VERTICAL);
        int marge = (int) (20 * getResources().getDisplayMetrics().density);
        zone.setPadding(marge, 0, marge, 0);
        EditText taille = new EditText(this);
        taille.setHint("Taille (ex. 42, M, Unique)");
        EditText couleur = new EditText(this);
        couleur.setHint("Couleur (ex. Noir)");
        zone.addView(taille);
        zone.addView(couleur);
        int id = idProduit;
        new AlertDialog.Builder(this).setTitle("Nouvelle variante")
                .setMessage("Elle sera créée à 0 dans chaque magasin, prête pour un réassort.")
                .setView(zone)
                .setPositiveButton("Ajouter", (d, w) -> executer(() ->
                                GestionCatalogueDao.ajouterVariante(id, taille.getText().toString(), couleur.getText().toString()),
                        () -> {
                            toast("Variante ajoutée");
                            chargerVariantes();
                        }))
                .setNegativeButton("Annuler", null).show();
    }
}
