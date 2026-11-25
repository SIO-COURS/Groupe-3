package fr.sio.sporteo;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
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
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.Etat;
import fr.sio.sporteo.ui.VueUniqueAdapter;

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

    // Les contenus possibles de la liste
    private final RubriqueAdapter adapterUnivers = new RubriqueAdapter(true, this::surClicRubrique);
    private final RubriqueAdapter adapterCategories = new RubriqueAdapter(false, this::surClicRubrique);
    private final ProduitAdapter adapterProduits = new ProduitAdapter(false, this::ouvrirFiche);
    private final ProduitAdapter adapterCoupsDeCoeur = new ProduitAdapter(true, this::ouvrirFiche);
    private VueUniqueAdapter titreCoupsDeCoeur;
    private VueUniqueAdapter carrousel;
    private ConcatAdapter adapterAccueil;   // bannière + univers + coups de cœur

    private TextView titre;
    private TextView sousTitre;
    private View zoneTitre;
    private EditText champRecherche;
    private RecyclerView liste;
    private ChipGroup pastillesUnivers;
    private BottomNavigationView navigationBas;

    // Feuille de filtres
    private BottomSheetDialog feuilleFiltres;
    private View zoneFiltres;
    private TextView nombreFiltres;
    private EditText champPrixMax;
    private Spinner choixMarque;
    private Spinner choixTaille;
    private Spinner choixCouleur;
    private MaterialSwitch caseDispo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Diagnostic.installer(this);
        EcranSporteo.bordABord(this);
        setContentView(R.layout.activity_catalogue);
        View haut = findViewById(R.id.haut);
        int margeHaut = haut.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.racine), (v, insets) -> {
            Insets barres = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // Pas de marge en bas : la barre de navigation du bas gère déjà celle du système.
            v.setPadding(barres.left, 0, barres.right, 0);
            haut.setPadding(0, margeHaut + barres.top, 0, haut.getPaddingBottom());
            return insets;
        });

        titre = findViewById(R.id.titre);
        sousTitre = findViewById(R.id.sous_titre);
        zoneTitre = findViewById(R.id.zone_titre);
        champRecherche = findViewById(R.id.champ_recherche);
        pastillesUnivers = findViewById(R.id.pastilles_univers);
        navigationBas = findViewById(R.id.navigation_bas);
        navigationBas.setOnItemSelectedListener(item -> surMenu(item.getItemId()));
        navigationBas.setOnItemReselectedListener(item -> surMenu(item.getItemId()));
        findViewById(R.id.bouton_remonter).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        installerListe();
        installerFiltres();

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

    /** Une grille de 2 colonnes : produits et univers sur une colonne, le reste sur toute la largeur. */
    private void installerListe() {
        liste = findViewById(R.id.liste);
        titreCoupsDeCoeur = titreDeSection("Les mieux notés");
        carrousel = new VueUniqueAdapter(R.layout.accueil_carrousel, vue -> {
            RecyclerView bande = vue.findViewById(R.id.carrousel);
            if (bande.getAdapter() == null) {
                bande.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
                bande.setAdapter(adapterCoupsDeCoeur);
            }
        });
        titreCoupsDeCoeur.montrer(false);
        carrousel.montrer(false);
        adapterAccueil = new ConcatAdapter(
                new VueUniqueAdapter(R.layout.accueil_banniere, vue -> ((TextView) vue.findViewById(R.id.texte_surtitre))
                        .setText(Session.estClient() ? "Salut " + Session.utilisateur().prenom + " !" : "Bienvenue chez Sporteo")),
                titreDeSection("Nos univers"), adapterUnivers, titreCoupsDeCoeur, carrousel);

        GridLayoutManager grille = new GridLayoutManager(this, 2);
        grille.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return colonnes(position);
            }
        });
        liste.setLayoutManager(grille);
    }

    private static VueUniqueAdapter titreDeSection(String texte) {
        return new VueUniqueAdapter(R.layout.accueil_titre,
                vue -> ((TextView) vue.findViewById(R.id.titre_section)).setText(texte));
    }

    /** 1 ou 2 colonnes pour l'élément n° « position » de la liste. */
    private int colonnes(int position) {
        RecyclerView.Adapter<?> contenu = liste.getAdapter();
        if (contenu == adapterProduits) {
            return 1;
        }
        if (contenu == adapterAccueil) {
            int reste = position;
            for (RecyclerView.Adapter<?> morceau : adapterAccueil.getAdapters()) {
                int n = morceau.getItemCount();
                if (reste < n) {
                    // Nombre impair d'univers : le dernier prend toute la largeur, pour ne pas laisser de trou.
                    boolean dernierSeul = n % 2 == 1 && reste == n - 1;
                    return morceau == adapterUnivers && !dernierSeul ? 1 : 2;
                }
                reste -= n;
            }
        }
        return 2;
    }

    // ------------------------------------------------------------------ navigation

    /** Redessine l'écran selon l'état courant (recherche, niveau). */
    private void afficher() {
        boolean produits = !texteRecherche().isEmpty() || niveau == Niveau.PRODUITS;
        if (produits) {
            chargerProduits();
        } else if (niveau == Niveau.CATEGORIES) {
            chargerCategories();
        } else {
            chargerUnivers();
        }
        zoneFiltres.setVisibility(produits ? View.VISIBLE : View.GONE);
        zoneTitre.setVisibility(produits || niveau == Niveau.CATEGORIES ? View.VISIBLE : View.GONE);
        cocherPastilleCourante();
        majNombreFiltres();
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
        ((TextView) findViewById(R.id.texte_salut)).setText(
                Session.estConnecte() ? "Bonjour " + Session.utilisateur().prenom : "");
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

    /** Retour sur le catalogue : le stock a pu bouger, les cartes « Rupture de stock » sont relues. */
    @Override
    protected void onRestart() {
        super.onRestart();
        afficher();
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
            if (pastille.isChecked()) {
                // La pastille cochée peut être hors de l'écran : on fait glisser le menu jusqu'à elle.
                HorizontalScrollView menu = (HorizontalScrollView) pastillesUnivers.getParent();
                menu.post(() -> menu.smoothScrollTo(pastille.getLeft() - menu.getWidth() / 3, 0));
            }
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
        charger(CatalogueDao::listerUnivers, univers -> {
            adapterUnivers.remplacer(univers, null);
            montrer(adapterAccueil);
        });
        Requete.lancer(this, () -> CatalogueDao.listerCoupsDeCoeur(6), produits -> {
            adapterCoupsDeCoeur.remplacer(produits);
            titreCoupsDeCoeur.montrer(!produits.isEmpty());
            carrousel.montrer(!produits.isEmpty());
        }, erreur -> { /* l'erreur de connexion est déjà affichée par la liste principale */ });
    }

    private void chargerCategories() {
        Rubrique univers = universCourant;
        titre.setText(univers.getNom());
        sousTitre.setText("Choisis un rayon");
        charger(() -> CatalogueDao.listerCategories(univers.getId()), categories -> {
            adapterCategories.remplacer(categories, univers.getNom());
            montrer(adapterCategories);
            if (categories.isEmpty()) {
                Etat.vide(this, R.drawable.ic_rayons, "Ce rayon est vide pour le moment.");
            }
        });
    }

    private void chargerProduits() {
        String texte = texteRecherche();
        boolean recherche = !texte.isEmpty();
        titre.setText(recherche ? "Résultats" : categorieCourante.getNom());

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

        charger(() -> CatalogueDao.listerProduits(filtre), produits -> {
            int n = produits.size();
            sousTitre.setText(n + (n > 1 ? " produits" : " produit"));
            adapterProduits.remplacer(produits);
            montrer(adapterProduits);
            if (produits.isEmpty()) {
                Etat.vide(this, R.drawable.ic_chercher, "Aucun produit trouvé.");
            }
        });
    }

    /** Lance la requête en arrière-plan ; ne montre le résultat que si aucune requête plus récente n'est partie. */
    private <T> void charger(Callable<T> travail, Consumer<T> affichage) {
        int numero = ++numeroRequete;
        if (liste.getAdapter() == null || liste.getAdapter().getItemCount() == 0) {
            Etat.chargement(this);
        }
        Requete.lancer(this, travail,
                resultat -> {
                    if (numero == numeroRequete) {
                        Etat.cacher(this);
                        affichage.accept(resultat);
                    }
                },
                erreur -> {
                    if (numero == numeroRequete) {
                        afficherErreur(erreur);
                    }
                });
    }

    /** Met ce contenu dans la liste ; les cartes arrivent une à une quand on change de niveau. */
    private void montrer(RecyclerView.Adapter<?> contenu) {
        if (liste.getAdapter() != contenu) {
            liste.setAdapter(contenu);
            liste.scheduleLayoutAnimation();
        }
    }

    // ------------------------------------------------------------------ filtres

    private void installerFiltres() {
        zoneFiltres = findViewById(R.id.zone_filtres);
        nombreFiltres = findViewById(R.id.nombre_filtres);
        feuilleFiltres = new BottomSheetDialog(this);
        View vue = LayoutInflater.from(this).inflate(R.layout.dialogue_filtres, null);
        feuilleFiltres.setContentView(vue);
        feuilleFiltres.getBehavior().setSkipCollapsed(true);
        choixMarque = vue.findViewById(R.id.choix_marque);
        choixTaille = vue.findViewById(R.id.choix_taille);
        choixCouleur = vue.findViewById(R.id.choix_couleur);
        champPrixMax = vue.findViewById(R.id.champ_prix_max);
        caseDispo = vue.findViewById(R.id.case_dispo);
        findViewById(R.id.bouton_filtres).setOnClickListener(v -> {
            feuilleFiltres.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            feuilleFiltres.show();
        });
        vue.findViewById(R.id.bouton_filtrer).setOnClickListener(v -> {
            feuilleFiltres.dismiss();
            afficher();
        });
        vue.findViewById(R.id.bouton_effacer).setOnClickListener(v -> {
            choixMarque.setSelection(0);
            choixTaille.setSelection(0);
            choixCouleur.setSelection(0);
            champPrixMax.setText("");
            caseDispo.setChecked(false);
        });
    }

    /** Pastille orange sur le bouton : combien de filtres sont actifs. */
    private void majNombreFiltres() {
        int n = 0;
        n += choixMarque.getSelectedItemPosition() > 0 ? 1 : 0;
        n += choixDans(choixTaille) != null ? 1 : 0;
        n += choixDans(choixCouleur) != null ? 1 : 0;
        n += lirePrixMax() != null ? 1 : 0;
        n += caseDispo.isChecked() ? 1 : 0;
        nombreFiltres.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        nombreFiltres.setText(String.valueOf(n));
    }

    private void remplirChoixMarque() {
        Requete.lancer(this, CatalogueDao::listerMarques,
                resultat -> {
                    marques.clear();
                    marques.addAll(resultat);
                    List<String> noms = new ArrayList<>();
                    for (Rubrique marque : resultat) {
                        noms.add(marque.getNom());
                    }
                    remplir(choixMarque, "Toutes les marques", noms);
                },
                erreur -> { /* l'erreur de connexion est déjà affichée par la liste principale */ });
        // Tailles et couleurs existantes, pour filtrer « mon 42 en Noir » (EF-C-04)
        Requete.lancer(this, () -> new Object[]{CatalogueDao.listerTailles(), CatalogueDao.listerCouleurs()},
                resultat -> {
                    @SuppressWarnings("unchecked") List<String> tailles = (List<String>) resultat[0];
                    @SuppressWarnings("unchecked") List<String> couleurs = (List<String>) resultat[1];
                    remplir(choixTaille, "Toutes", tailles);
                    remplir(choixCouleur, "Toutes", couleurs);
                },
                erreur -> { });
    }

    private void remplir(Spinner spinner, String tous, List<String> valeurs) {
        List<String> noms = new ArrayList<>();
        noms.add(tous);
        noms.addAll(valeurs);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.choix_ligne, noms);
        adapter.setDropDownViewResource(R.layout.choix_menu);
        spinner.setAdapter(adapter);
    }

    /** Valeur choisie dans un menu déroulant, ou null pour la 1re ligne (« Toutes… »). */
    private static String choixDans(Spinner spinner) {
        int position = spinner.getSelectedItemPosition();
        return position > 0 ? (String) spinner.getSelectedItem() : null;
    }

    // ------------------------------------------------------------------ erreurs et lecture des champs

    private void afficherErreur(Exception erreur) {
        liste.setAdapter(null);
        String clair = EcranSporteo.messageClair(erreur);
        Etat.vide(this, R.drawable.ic_alerte, clair != null ? clair : "Impossible de lire la base.",
                "Réessayer", v -> {
                    remplirPastillesUnivers();
                    remplirChoixMarque();
                    afficher();
                });
        if (clair == null) {
            Diagnostic.afficher(this, "Erreur de base de données", Diagnostic.detail(erreur));
        }
    }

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
