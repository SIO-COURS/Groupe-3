package fr.sio.sporteo;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.client.CompteActivity;
import fr.sio.sporteo.client.FavorisActivity;
import fr.sio.sporteo.client.PanierActivity;
import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.PanierDao;
import fr.sio.sporteo.data.Requete;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;

/**
 * Espace client - catalogue (EF-C-02 à EF-C-04) : univers -> catégories -> produits, avec barre de
 * recherche et filtres (marque, prix, taille, couleur, disponibilité). Ouvert à tous, même sans compte.
 * Une seule liste à l'écran ; la variable « niveau » dit ce qu'elle contient.
 * Si la barre de recherche contient du texte, on affiche les produits de TOUT le catalogue qui
 * correspondent (quel que soit le niveau) ; en la vidant, on revient au niveau courant.
 */
public class CatalogueActivity extends AppCompatActivity {

    private enum Niveau { UNIVERS, CATEGORIES, PRODUITS }

    private Niveau niveau = Niveau.UNIVERS;
    private Rubrique universCourant;
    private Rubrique categorieCourante;

    /** Sert à ignorer la réponse d'une requête devenue obsolète (l'utilisateur a déjà changé d'écran). */
    private int numeroRequete = 0;

    private final List<Rubrique> marques = new ArrayList<>();
    private final RubriqueAdapter adapterRubriques = new RubriqueAdapter(this::surClicRubrique);
    private final ProduitAdapter adapterProduits = new ProduitAdapter(this::ouvrirFiche);

    private TextView titre;
    private TextView message;
    private EditText champRecherche;
    private EditText champPrixMax;
    private Spinner choixMarque;
    private Spinner choixTaille;
    private Spinner choixCouleur;
    private CheckBox caseDispo;
    private View zoneFiltres;
    private RecyclerView liste;
    private ChipGroup pastillesUnivers;
    private BottomNavigationView navigationBas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Diagnostic.installer(this);
        setContentView(R.layout.activity_catalogue);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.racine), (v, insets) -> {
            Insets barres = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // Pas de marge en bas : la barre de navigation du bas gère déjà celle du système.
            v.setPadding(barres.left, barres.top, barres.right, 0);
            return insets;
        });

        titre = findViewById(R.id.titre);
        message = findViewById(R.id.message);
        champRecherche = findViewById(R.id.champ_recherche);
        champPrixMax = findViewById(R.id.champ_prix_max);
        choixMarque = findViewById(R.id.choix_marque);
        choixTaille = findViewById(R.id.choix_taille);
        choixCouleur = findViewById(R.id.choix_couleur);
        caseDispo = findViewById(R.id.case_dispo);
        zoneFiltres = findViewById(R.id.zone_filtres);
        liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        pastillesUnivers = findViewById(R.id.pastilles_univers);
        navigationBas = findViewById(R.id.navigation_bas);
        navigationBas.setOnItemSelectedListener(item -> surMenu(item.getItemId()));
        navigationBas.setOnItemReselectedListener(item -> surMenu(item.getItemId()));

        champRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                afficher();
            }
        });
        findViewById(R.id.bouton_filtrer).setOnClickListener(v -> afficher());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                surRetour(this);
            }
        });

        String plantage = Diagnostic.lirePlantage(this);
        if (plantage != null) {
            Diagnostic.afficher(this, "L'appli a planté au lancement précédent", plantage);
        }

        remplirChoixMarque(); // la liste des marques est chargée une fois, elle sert aux filtres
        remplirPastillesUnivers();
        afficher();
    }

    // ------------------------------------------------------------------ navigation

    /** Redessine l'écran selon l'état courant (recherche, niveau). */
    private void afficher() {
        if (!texteRecherche().isEmpty() || niveau == Niveau.PRODUITS) {
            chargerProduits();
        } else if (niveau == Niveau.CATEGORIES) {
            chargerCategories();
        } else {
            chargerUnivers();
        }
        cocherPastilleCourante();
    }

    // ------------------------------------------------------------------ menu (barre du bas + pastilles)

    /**
     * Barre de navigation du bas. Renvoie true si l'onglet doit apparaître sélectionné.
     * Favoris et Panier sont réservés aux clients connectés ; un visiteur est invité à se connecter.
     */
    private boolean surMenu(int idItem) {
        if (idItem == R.id.nav_catalogue) {
            niveau = Niveau.UNIVERS;
            viderRechercheOuAfficher();
            return true;
        }
        if (idItem == R.id.nav_compte) {
            startActivity(new Intent(this, CompteActivity.class));
            return false;
        }
        if (!Session.estClient()) {
            Snackbar.make(liste, Session.estEmploye() ? "Le panier et les envies sont réservés aux clients"
                            : "Connecte-toi pour garder tes envies et remplir ton panier", Snackbar.LENGTH_LONG)
                    .setAnchorView(navigationBas)
                    .setAction(Session.estEmploye() ? "OK" : "Se connecter", v -> {
                        if (!Session.estEmploye()) {
                            startActivity(new Intent(this, Connexion.class));
                        }
                    })
                    .setActionTextColor(ContextCompat.getColor(this, R.color.sporteo_orange))
                    .show();
            return false;
        }
        startActivity(new Intent(this, idItem == R.id.nav_panier ? PanierActivity.class : FavorisActivity.class));
        return false;
    }

    /** Pastille sur l'onglet Panier : nombre d'articles (relu à chaque retour sur l'écran). */
    @Override
    protected void onResume() {
        super.onResume();
        if (!Session.estClient()) {
            navigationBas.removeBadge(R.id.nav_panier);
            return;
        }
        int idClient = Session.utilisateur().id;
        Requete.lancer(this, () -> PanierDao.compterArticles(idClient), n -> {
            if (n > 0) {
                BadgeDrawable badge = navigationBas.getOrCreateBadge(R.id.nav_panier);
                badge.setNumber(n);
                badge.setBackgroundColor(ContextCompat.getColor(this, R.color.sporteo_orange));
            } else {
                navigationBas.removeBadge(R.id.nav_panier);
            }
        }, erreur -> { /* simple pastille : on ne dérange pas l'utilisateur */ });
    }

    /** Menu dynamique : une pastille par univers lu en base ; un clic ouvre ses catégories. */
    private void remplirPastillesUnivers() {
        Requete.lancer(this, CatalogueDao::listerUnivers,
                resultat -> {
                    pastillesUnivers.removeAllViews();
                    for (Rubrique univers : resultat) {
                        Chip pastille = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
                        pastille.setText(univers.getNom());
                        pastille.setTag(univers);
                        pastille.setCheckable(true);
                        pastille.setCheckedIconVisible(false);
                        pastille.setChipBackgroundColorResource(R.color.selecteur_pastille);
                        pastille.setTextColor(getColorStateList(R.color.selecteur_texte_pastille));
                        pastille.setOnClickListener(v -> ouvrirUnivers(univers));
                        pastillesUnivers.addView(pastille);
                    }
                    cocherPastilleCourante();
                },
                erreur -> { /* l'erreur de connexion est déjà affichée par la liste principale */ });
    }

    private void ouvrirUnivers(Rubrique univers) {
        universCourant = univers;
        niveau = Niveau.CATEGORIES;
        navigationBas.getMenu().findItem(R.id.nav_catalogue).setChecked(true);
        viderRechercheOuAfficher();
    }

    /** Coche la pastille de l'univers affiché (aucune sur la liste des univers ou en recherche). */
    private void cocherPastilleCourante() {
        boolean dansUnUnivers = niveau != Niveau.UNIVERS && texteRecherche().isEmpty() && universCourant != null;
        for (int i = 0; i < pastillesUnivers.getChildCount(); i++) {
            Chip pastille = (Chip) pastillesUnivers.getChildAt(i);
            Rubrique univers = (Rubrique) pastille.getTag();
            pastille.setChecked(dansUnUnivers && univers.getId() == universCourant.getId());
        }
    }

    /** Vide la recherche (le TextWatcher redessine) ou, si elle est déjà vide, redessine. */
    private void viderRechercheOuAfficher() {
        if (texteRecherche().isEmpty()) {
            afficher();
        } else {
            champRecherche.setText("");
        }
    }

    private void surClicRubrique(Rubrique rubrique) {
        if (niveau == Niveau.UNIVERS) {
            universCourant = rubrique;
            niveau = Niveau.CATEGORIES;
        } else {
            categorieCourante = rubrique;
            niveau = Niveau.PRODUITS;
        }
        afficher();
    }

    private void surRetour(OnBackPressedCallback callback) {
        if (!texteRecherche().isEmpty()) {
            champRecherche.setText(""); // le TextWatcher rappelle afficher()
        } else if (niveau == Niveau.PRODUITS) {
            niveau = Niveau.CATEGORIES;
            afficher();
        } else if (niveau == Niveau.CATEGORIES) {
            niveau = Niveau.UNIVERS;
            afficher();
        } else {
            callback.setEnabled(false);
            getOnBackPressedDispatcher().onBackPressed();
        }
    }

    private void ouvrirFiche(Produit produit) {
        Intent intent = new Intent(this, FicheProduitActivity.class);
        intent.putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, produit.getId());
        startActivity(intent);
    }

    // ------------------------------------------------------------------ chargement des listes

    private void chargerUnivers() {
        titre.setText("Univers");
        zoneFiltres.setVisibility(View.GONE);
        charger(CatalogueDao::listerUnivers, this::afficherRubriques);
    }

    private void chargerCategories() {
        titre.setText(universCourant.getNom());
        zoneFiltres.setVisibility(View.GONE);
        int idUnivers = universCourant.getId();
        charger(() -> CatalogueDao.listerCategories(idUnivers), this::afficherRubriques);
    }

    private void chargerProduits() {
        String texte = texteRecherche();
        boolean recherche = !texte.isEmpty();
        if (recherche) {
            titre.setText("Résultats de la recherche");
        } else {
            titre.setText(universCourant.getNom() + " › " + categorieCourante.getNom());
        }
        zoneFiltres.setVisibility(View.VISIBLE);

        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = texte;
        if (!recherche) {
            filtre.idCategorie = categorieCourante.getId();
        }
        int positionMarque = choixMarque.getSelectedItemPosition();
        if (positionMarque > 0 && positionMarque <= marques.size()) {
            filtre.idMarque = marques.get(positionMarque - 1).getId();
        }
        filtre.prixMax = lirePrixMax();
        filtre.taille = choixDans(choixTaille);
        filtre.couleur = choixDans(choixCouleur);
        filtre.disponibleSeulement = caseDispo.isChecked();

        charger(() -> CatalogueDao.listerProduits(filtre), this::afficherProduits);
    }

    /** Lance la requête en arrière-plan ; ne montre le résultat que si aucune requête plus récente n'est partie. */
    private <T> void charger(Callable<T> travail, Consumer<T> affichage) {
        int numero = ++numeroRequete;
        message.setText("Chargement…");
        message.setVisibility(View.VISIBLE);
        Requete.lancer(this, travail,
                resultat -> {
                    if (numero == numeroRequete) {
                        affichage.accept(resultat);
                    }
                },
                erreur -> {
                    if (numero == numeroRequete) {
                        afficherErreur(erreur);
                    }
                });
    }

    private void remplirChoixMarque() {
        Requete.lancer(this, CatalogueDao::listerMarques,
                resultat -> {
                    marques.clear();
                    marques.addAll(resultat);
                    List<String> noms = new ArrayList<>();
                    noms.add("Toutes les marques");
                    for (Rubrique marque : resultat) {
                        noms.add(marque.getNom());
                    }
                    ArrayAdapter<String> adapter =
                            new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, noms);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    choixMarque.setAdapter(adapter);
                },
                erreur -> { /* l'erreur de connexion est déjà affichée par la liste principale */ });
        // Tailles et couleurs existantes, pour filtrer « mon 42 en Noir » (EF-C-04)
        Requete.lancer(this, () -> new Object[]{CatalogueDao.listerTailles(), CatalogueDao.listerCouleurs()},
                resultat -> {
                    @SuppressWarnings("unchecked") List<String> tailles = (List<String>) resultat[0];
                    @SuppressWarnings("unchecked") List<String> couleurs = (List<String>) resultat[1];
                    remplir(choixTaille, "Toutes les tailles", tailles);
                    remplir(choixCouleur, "Toutes les couleurs", couleurs);
                },
                erreur -> { });
    }

    private void remplir(Spinner spinner, String tous, List<String> valeurs) {
        List<String> noms = new ArrayList<>();
        noms.add(tous);
        noms.addAll(valeurs);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, noms);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    /** Valeur choisie dans un menu déroulant, ou null pour la 1re ligne (« Toutes… »). */
    private static String choixDans(Spinner spinner) {
        int position = spinner.getSelectedItemPosition();
        return position > 0 ? (String) spinner.getSelectedItem() : null;
    }

    // ------------------------------------------------------------------ affichage

    private void afficherRubriques(List<Rubrique> rubriques) {
        adapterRubriques.remplacer(rubriques);
        liste.setAdapter(adapterRubriques);
        message.setVisibility(rubriques.isEmpty() ? View.VISIBLE : View.GONE);
        message.setText("Aucune entrée.");
    }

    private void afficherProduits(List<Produit> produits) {
        adapterProduits.remplacer(produits);
        liste.setAdapter(adapterProduits);
        message.setVisibility(produits.isEmpty() ? View.VISIBLE : View.GONE);
        message.setText("Aucun produit trouvé.");
    }

    private void afficherErreur(Exception erreur) {
        liste.setAdapter(null);
        message.setVisibility(View.VISIBLE);
        String clair = EcranSporteo.messageClair(erreur);
        if (clair != null) {
            message.setText(clair);
        } else {
            message.setText("Impossible de lire la base : " + erreur);
            Diagnostic.afficher(this, "Erreur de base de données", Diagnostic.detail(erreur));
        }
    }

    // ------------------------------------------------------------------ lecture des champs

    private String texteRecherche() {
        return champRecherche.getText().toString().trim();
    }

    /** Prix maximum saisi, ou null si vide ou invalide. Accepte la virgule (« 49,90 »). */
    private Double lirePrixMax() {
        String saisie = champPrixMax.getText().toString().trim().replace(',', '.');
        if (saisie.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(saisie);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
