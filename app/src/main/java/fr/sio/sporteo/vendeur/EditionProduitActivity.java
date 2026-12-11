package fr.sio.sporteo.vendeur;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.GestionCatalogueDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Validation;
import fr.sio.sporteo.model.ProduitGestion;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.model.Variante;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Créer ou modifier un produit (EF-V-09). On saisit le prix de vente HORS TAXES et le taux de TVA :
 * le prix TTC payé par le client est calculé (ici pour information, et par MySQL en base).
 * Un produit vendu n'est jamais supprimé : on le retire de la vente (interrupteur « En vente »).
 */
public class EditionProduitActivity extends EcranSporteo {

    public static final String EXTRA_ID_PRODUIT = "ID_PRODUIT";

    /** Taux de TVA français ; les articles de sport sont au taux normal (20 %). */
    private static final double[] TAUX_TVA = {20, 10, 5.5, 2.1, 0};
    private static final List<String> PUBLICS = Arrays.asList("Mixte", "Homme", "Femme", "Enfant");

    private final List<Rubrique> rayons = new ArrayList<>();
    private final List<Rubrique> marques = new ArrayList<>();
    private Integer idProduit;   // null = nouveau produit
    private String htAffiche;    // le prix HT tel qu'affiché au chargement du produit
    private double htExact;      // et sa valeur exacte en base

    private EditText nom;
    private EditText prixHt;
    private EditText prixAchat;
    private EditText description;
    private EditText image;
    private Spinner choixRayon;
    private Spinner choixMarque;
    private Spinner choixTva;
    private Spinner choixPublic;
    private TextView calcul;
    private MaterialSwitch actif;

    /** Création ou modification d'un produit : listes déroulantes, calcul du TTC en direct, puis lecture du produit. */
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
        prixHt = findViewById(R.id.champ_prix_vente);
        prixAchat = findViewById(R.id.champ_prix_achat);
        description = findViewById(R.id.champ_description);
        image = findViewById(R.id.champ_image);
        choixRayon = findViewById(R.id.choix_categorie);
        choixMarque = findViewById(R.id.choix_marque);
        choixTva = findViewById(R.id.choix_tva);
        choixPublic = findViewById(R.id.choix_public);
        calcul = findViewById(R.id.texte_prix_calcule);
        actif = findViewById(R.id.interrupteur_actif);
        findViewById(R.id.bouton_enregistrer).setOnClickListener(v -> enregistrer());
        findViewById(R.id.bouton_variante).setOnClickListener(v -> ajouterVariante());

        List<String> taux = new ArrayList<>();
        for (double t : TAUX_TVA) {
            taux.add(Format.taux(t) + (t == 20 ? " · taux normal" : ""));
        }
        choixTva.setAdapter(adapterChoix(taux));
        choixPublic.setAdapter(adapterChoix(PUBLICS));
        TextWatcher recalcul = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                recalculer();
            }
        };
        prixHt.addTextChangedListener(recalcul);
        prixAchat.addTextChangedListener(recalcul);
        choixTva.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            /** Nouveau taux de TVA choisi : le TTC et la marge sont recalculés. */
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int position, long i) {
                recalculer();
            }

            @Override
            public void onNothingSelected(AdapterView<?> p) {
            }
        });
        recalculer();

        // Listes déroulantes d'abord, puis le produit (pour pouvoir sélectionner son rayon).
        Integer aCharger = idProduit;
        charger(() -> new Object[]{GestionCatalogueDao.listerSousCategories(), CatalogueDao.listerMarques(),
                aCharger == null ? null : GestionCatalogueDao.getProduit(aCharger)}, r -> {
            @SuppressWarnings("unchecked") List<Rubrique> c = (List<Rubrique>) r[0];
            @SuppressWarnings("unchecked") List<Rubrique> m = (List<Rubrique>) r[1];
            rayons.addAll(c);
            marques.addAll(m);
            remplir(choixRayon, rayons, null);
            remplir(choixMarque, marques, "Sans marque");
            ProduitGestion p = (ProduitGestion) r[2];
            if (p != null) {
                afficher(p);
            }
        });
    }

    /** Remplit une liste déroulante (rayons, marques), avec un premier choix facultatif. */
    private void remplir(Spinner spinner, List<Rubrique> valeurs, String premiere) {
        List<String> noms = new ArrayList<>();
        if (premiere != null) {
            noms.add(premiere);
        }
        for (Rubrique r : valeurs) {
            noms.add(r.getNom());
        }
        spinner.setAdapter(adapterChoix(noms));
    }

    /** Le taux de TVA choisi dans la liste déroulante. */
    private double tauxChoisi() {
        return TAUX_TVA[Math.max(0, choixTva.getSelectedItemPosition())];
    }

    /** Le prix HT saisi, ou la valeur exacte en base si le champ n'a pas été modifié. */
    private Double htSaisi() {
        String texte = prixHt.getText().toString();
        return texte.equals(htAffiche) ? Double.valueOf(htExact) : Validation.prix(texte);
    }

    /** Prix TTC (arrondi au centime, comme MySQL) et marge, mis à jour à chaque frappe. */
    private void recalculer() {
        Double ht = htSaisi();
        Double achat = Validation.prix(prixAchat.getText().toString());
        if (ht == null) {
            calcul.setText("Saisis le prix HT : le prix TTC payé par le client s'affichera ici.");
            return;
        }
        double ttc = Math.round(ht * (100 + tauxChoisi())) / 100.0;
        String texte = "Prix TTC payé par le client : " + Format.prix(ttc) + "\ndont TVA " + Format.taux(tauxChoisi())
                + " : " + Format.prix(ttc - Math.round(ht * 100) / 100.0);
        if (achat != null && ht > 0) {
            texte += "\nMarge par article : " + Format.prixHt(ht - achat) + ", soit "
                    + String.format(Locale.FRANCE, "%.0f %%", 100 * (ht - achat) / ht) + " du prix HT";
        }
        calcul.setText(texte);
    }

    /** Remplit le formulaire avec le produit lu en base. */
    private void afficher(ProduitGestion p) {
        nom.setText(p.nom);
        // Le HT est gardé à 4 décimales en base (pour retomber sur un TTC rond comme 159,99) : on l'affiche
        // au centime, et on garde la valeur exacte tant que le responsable ne touche pas au champ.
        htAffiche = String.format(Locale.FRANCE, "%.2f", p.prixHt);
        htExact = p.prixHt;
        prixHt.setText(htAffiche);
        prixAchat.setText(String.format(Locale.FRANCE, "%.2f", p.prixAchat));
        description.setText(p.description);
        image.setText(p.image);
        actif.setChecked(p.actif);
        for (int i = 0; i < TAUX_TVA.length; i++) {
            if (Math.abs(TAUX_TVA[i] - p.tauxTva) < 0.001) {
                choixTva.setSelection(i);
            }
        }
        choixPublic.setSelection(Math.max(0, PUBLICS.indexOf(p.publicCible)));
        for (int i = 0; i < rayons.size(); i++) {
            if (rayons.get(i).getId() == p.idSousCategorie) {
                choixRayon.setSelection(i);
            }
        }
        for (int i = 0; i < marques.size(); i++) {
            if (p.idMarque != null && marques.get(i).getId() == p.idMarque) {
                choixMarque.setSelection(i + 1);
            }
        }
        recalculer();
        chargerVariantes();
    }

    /** Affiche les tailles et couleurs qui existent déjà pour ce produit. */
    private void chargerVariantes() {
        if (idProduit == null) {
            return;
        }
        int id = idProduit;
        charger(() -> CatalogueDao.listerVariantes(id), variantes -> {
            findViewById(R.id.zone_variantes).setVisibility(View.VISIBLE);
            findViewById(R.id.texte_variantes).setVisibility(variantes.isEmpty() ? View.VISIBLE : View.GONE);
            ChipGroup zone = findViewById(R.id.liste_variantes);
            zone.removeAllViews();
            for (Variante v : variantes) {
                Chip puce = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
                puce.setText(v.getTaille() + " · " + v.getCouleur());
                puce.setCheckable(false);
                puce.setClickable(false);
                zone.addView(puce);
            }
        });
    }

    /** Contrôle le formulaire puis enregistre le produit (création ou mise à jour). */
    private void enregistrer() {
        Double ht = htSaisi();
        Double achat = Validation.prix(prixAchat.getText().toString());
        String probleme = Validation.obligatoire(nom.getText().toString(), "Le nom");
        if (probleme == null && rayons.isEmpty()) {
            probleme = "Les rayons ne sont pas encore chargés";
        }
        if (probleme == null && (ht == null || achat == null)) {
            probleme = "Saisis des prix valides, par exemple 49,90";
        }
        if (probleme == null && achat > ht) {
            probleme = "Attention : le prix d'achat HT est supérieur au prix de vente HT";
        }
        String photo = image.getText().toString().trim();
        if (probleme == null && !photo.isEmpty() && !photo.startsWith("https://")) {
            probleme = "L'adresse de la photo doit commencer par https://";
        }
        if (probleme != null) {
            toast(probleme);
            return;
        }
        int rayon = rayons.get(choixRayon.getSelectedItemPosition()).getId();
        int posMarque = choixMarque.getSelectedItemPosition();
        Integer marque = posMarque <= 0 ? null : marques.get(posMarque - 1).getId();
        String pourQui = PUBLICS.get(Math.max(0, choixPublic.getSelectedItemPosition()));
        double tva = tauxChoisi();
        Integer id = idProduit;
        charger(() -> GestionCatalogueDao.enregistrer(id, nom.getText().toString(), rayon, marque, ht, tva, achat,
                description.getText().toString(), actif.isChecked(), pourQui, photo), nouvelId -> {
            boolean creation = idProduit == null;
            idProduit = nouvelId;
            changerTitre("Modifier le produit");
            toast(creation ? "Produit créé : ajoute maintenant ses tailles et couleurs" : "Produit enregistré");
            chargerVariantes();
        });
    }

    /** Ajoute une taille et une couleur ; elle est créée à 0 dans chaque magasin. */
    private void ajouterVariante() {
        if (idProduit == null) {
            return;
        }
        int saisie = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
        EditText taille = champ("Taille : 42, M, Unique…", saisie, "");
        EditText couleur = champ("Couleur : Noir, Bleu…", saisie, "");
        int id = idProduit;
        new MaterialAlertDialogBuilder(this).setTitle("Nouvelle variante")
                .setMessage("Elle sera créée à 0 dans chaque magasin, prête pour un réassort.")
                .setView(dansUneFenetre(taille, couleur))
                .setPositiveButton("Ajouter", (d, w) -> executer(() ->
                                GestionCatalogueDao.ajouterVariante(id, taille.getText().toString(), couleur.getText().toString()),
                        () -> {
                            toast("Variante ajoutée");
                            chargerVariantes();
                        }))
                .setNegativeButton("Annuler", null).show();
    }
}
