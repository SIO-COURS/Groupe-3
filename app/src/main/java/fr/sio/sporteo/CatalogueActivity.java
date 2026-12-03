package fr.sio.sporteo;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.RangeSlider;
import com.google.android.material.slider.TickVisibilityMode;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import fr.sio.sporteo.auth.Connexion;
import fr.sio.sporteo.client.CompteActivity;
import fr.sio.sporteo.client.FavorisActivity;
import fr.sio.sporteo.client.MonMagasinActivity;
import fr.sio.sporteo.client.PanierActivity;
import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.PanierDao;
import fr.sio.sporteo.data.Requete;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Facettes;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Magasin;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.Etat;
import fr.sio.sporteo.ui.VueUniqueAdapter;

/**
 * Espace client - catalogue (EF-C-02 à EF-C-04), ouvert à tous, même sans compte.
 *
 * Trois niveaux, comme dans un grand magasin de sport :
 *   accueil (les sports) -> un sport (ses catégories en photos) -> une catégorie (ses produits),
 * avec, au-dessus des produits, les sous-catégories en pastilles (« Casques route », « Casques VTT »…),
 * le tri et la feuille de filtres précis (prix, public, marque, taille, couleur, note, stock).
 *
 * La recherche cherche dans tout le catalogue : nom, marque et rayons (« casque vtt », « nike running »).
 * Les rayons où elle a trouvé des produits s'affichent en pastilles pour affiner d'un geste.
 */
public class CatalogueActivity extends AppCompatActivity {

    private enum Niveau { UNIVERS, CATEGORIES, PRODUITS }

    private static final long ATTENTE_FRAPPE_MS = 300;

    private Niveau niveau = Niveau.UNIVERS;
    private Rubrique universCourant;
    private Rubrique categorieCourante;
    /** Pastille de sous-catégorie cochée (null = « Tout »). */
    private Integer sousCategorie;
    /** Ce qui a été choisi dans la feuille « Filtrer » et le tri. */
    private FiltreProduit choix = new FiltreProduit();
    /** Le rayon (ou la recherche) dont les filtres sont chargés : en changer remet les filtres à zéro. */
    private String rayonDesFiltres = "";
    private Facettes facettes = new Facettes();
    private final List<Magasin> magasins = new ArrayList<>();

    /** Sert à ignorer la réponse d'une requête devenue obsolète (l'utilisateur a déjà changé d'écran). */
    private int numeroRequete = 0;
    private final Handler attente = new Handler(Looper.getMainLooper());
    private final Runnable rechercheDifferee = this::afficher;

    // Les contenus possibles de la liste
    private final RubriqueAdapter adapterUnivers = new RubriqueAdapter(true, this::ouvrirUnivers);
    private final RubriqueAdapter adapterCategories = new RubriqueAdapter(false, this::ouvrirCategorie);
    private final ProduitAdapter adapterProduits = new ProduitAdapter(false, this::ouvrirFiche);
    private final ProduitAdapter adapterCoupsDeCoeur = new ProduitAdapter(true, this::ouvrirFiche);
    private final ProduitAdapter adapterNouveautes = new ProduitAdapter(true, this::ouvrirFiche);
    private VueUniqueAdapter carteMagasin;
    private final List<VueUniqueAdapter> sectionsCoupsDeCoeur = new ArrayList<>();
    private final List<VueUniqueAdapter> sectionsNouveautes = new ArrayList<>();
    private ConcatAdapter adapterAccueil;

    private TextView titre;
    private TextView sousTitre;
    private View zoneTitre;
    private View boutonTri;
    private HorizontalScrollView zoneRayons;
    private ChipGroup pastillesRayons;
    private EditText champRecherche;
    private RecyclerView liste;
    private ChipGroup pastillesUnivers;
    private BottomNavigationView navigationBas;

    // Feuille de filtres
    private BottomSheetDialog feuilleFiltres;
    private View zoneFiltres;
    private TextView nombreFiltres;
    private RangeSlider choixPrix;
    private TextView textePrixChoisi;
    private ChipGroup choixPublic;
    private Spinner choixMarque;
    private Spinner choixTaille;
    private Spinner choixCouleur;
    private ChipGroup choixNote;
    private MaterialSwitch caseDispo;
    private MaterialSwitch caseMonMagasin;

    /** Écran principal du client : recherche, puces des sports, accueil, rayons, produits et onglets du bas. */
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
        boutonTri = findViewById(R.id.bouton_tri);
        zoneRayons = findViewById(R.id.zone_rayons);
        pastillesRayons = findViewById(R.id.pastilles_rayons);
        champRecherche = findViewById(R.id.champ_recherche);
        pastillesUnivers = findViewById(R.id.pastilles_univers);
        navigationBas = findViewById(R.id.navigation_bas);
        navigationBas.setOnItemSelectedListener(item -> surMenu(item.getItemId()));
        navigationBas.setOnItemReselectedListener(item -> surMenu(item.getItemId()));
        findViewById(R.id.bouton_remonter).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        boutonTri.setOnClickListener(v -> choisirTri());

        installerListe();
        installerFiltres();

        // On attend que la personne ait fini de taper avant de chercher (pas une requête par lettre).
        champRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                attente.removeCallbacks(rechercheDifferee);
                attente.postDelayed(rechercheDifferee, s.length() == 0 ? 0 : ATTENTE_FRAPPE_MS);
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            /** Bouton retour d'Android : on remonte d'un niveau (produits -> catégories -> accueil). */
            @Override
            public void handleOnBackPressed() {
                surRetour(this);
            }
        });

        String plantage = Diagnostic.lirePlantage(this);
        if (plantage != null) {
            Diagnostic.afficher(this, "L'appli a planté au lancement précédent", plantage);
        }

        remplirPastillesUnivers();
        chargerMagasins();
        afficher();
    }

    /** Une grille de 2 colonnes : produits, univers et catégories sur une colonne, le reste sur toute la largeur. */
    private void installerListe() {
        liste = findViewById(R.id.liste);
        carteMagasin = new VueUniqueAdapter(R.layout.accueil_magasin, this::remplirCarteMagasin);
        carteMagasin.montrer(false);
        sectionsCoupsDeCoeur.add(titreDeSection("Les mieux notés"));
        sectionsCoupsDeCoeur.add(carrousel(adapterCoupsDeCoeur));
        sectionsNouveautes.add(titreDeSection("Nouveautés"));
        sectionsNouveautes.add(carrousel(adapterNouveautes));
        for (VueUniqueAdapter section : sectionsCoupsDeCoeur) {
            section.montrer(false);
        }
        for (VueUniqueAdapter section : sectionsNouveautes) {
            section.montrer(false);
        }
        adapterAccueil = new ConcatAdapter(
                new VueUniqueAdapter(R.layout.accueil_banniere, vue -> ((TextView) vue.findViewById(R.id.texte_surtitre))
                        .setText(Session.estClient() ? "Salut " + Session.utilisateur().prenom + " !" : "Bienvenue chez Sporteo")),
                carteMagasin, titreDeSection("Les sports"), adapterUnivers,
                sectionsCoupsDeCoeur.get(0), sectionsCoupsDeCoeur.get(1),
                sectionsNouveautes.get(0), sectionsNouveautes.get(1));

        GridLayoutManager grille = new GridLayoutManager(this, 2);
        grille.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return colonnes(position);
            }
        });
        liste.setLayoutManager(grille);
    }

    /** Une bande de produits qui défile de gauche à droite (mieux notés, nouveautés). */
    private VueUniqueAdapter carrousel(ProduitAdapter contenu) {
        return new VueUniqueAdapter(R.layout.accueil_carrousel, vue -> {
            RecyclerView bande = vue.findViewById(R.id.carrousel);
            if (bande.getAdapter() != contenu) {
                bande.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
                bande.setAdapter(contenu);
            }
        });
    }

    /** Un titre de section de l'accueil (« Les sports », « Les mieux notés »…). */
    private static VueUniqueAdapter titreDeSection(String texte) {
        return new VueUniqueAdapter(R.layout.accueil_titre,
                vue -> ((TextView) vue.findViewById(R.id.titre_section)).setText(texte));
    }

    /** 1 ou 2 colonnes pour l'élément n° « position » de la liste. */
    private int colonnes(int position) {
        RecyclerView.Adapter<?> contenu = liste.getAdapter();
        if (contenu == adapterProduits || contenu == adapterCategories) {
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
            chargerAccueil();
        }
        zoneFiltres.setVisibility(produits ? View.VISIBLE : View.GONE);
        boutonTri.setVisibility(produits ? View.VISIBLE : View.GONE);
        zoneTitre.setVisibility(produits || niveau == Niveau.CATEGORIES ? View.VISIBLE : View.GONE);
        if (!produits) {
            zoneRayons.setVisibility(View.GONE);
        }
        cocherPastilleCourante();
        majNombreFiltres();
    }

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

    /** Pastille sur l'onglet Panier, salutation et magasin : relus à chaque retour sur l'écran. */
    @Override
    protected void onResume() {
        super.onResume();
        ((TextView) findViewById(R.id.texte_salut)).setText(
                Session.estConnecte() ? "Bonjour " + Session.utilisateur().prenom : "");
        carteMagasin.montrer(Session.estClient());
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

    /** Lit les magasins pour la carte « Ton magasin » (affichée seulement pour un client). */
    private void chargerMagasins() {
        Requete.lancer(this, CatalogueDao::listerMagasins, resultat -> {
            magasins.clear();
            magasins.addAll(resultat);
            carteMagasin.montrer(Session.estClient());
        }, erreur -> { });
    }

    /** « Ton magasin : Sporteo Paris Centre » (ou l'invitation à en choisir un). */
    private void remplirCarteMagasin(View vue) {
        Magasin m = magasin(Session.monMagasin());
        ((TextView) vue.findViewById(R.id.texte_magasin_titre)).setText(m == null ? "Choisis ton magasin"
                : "Ton magasin : " + m.nom);
        ((TextView) vue.findViewById(R.id.texte_magasin_detail)).setText(m == null
                ? "Pour voir le stock près de chez toi et y retirer tes commandes." : m.horaires);
        vue.setOnClickListener(v -> startActivity(new Intent(this, MonMagasinActivity.class)));
    }

    /** Le magasin qui a cet identifiant, ou null. */
    private Magasin magasin(Integer id) {
        for (Magasin m : magasins) {
            if (id != null && m.id == id) {
                return m;
            }
        }
        return null;
    }

    /** Clic sur un sport : on affiche ses catégories. */
    private void ouvrirUnivers(Rubrique univers) {
        universCourant = univers;
        niveau = Niveau.CATEGORIES;
        navigationBas.getMenu().findItem(R.id.nav_catalogue).setChecked(true);
        viderRechercheOuAfficher();
    }

    /** Clic sur une catégorie : on affiche ses produits, tous rayons confondus. */
    private void ouvrirCategorie(Rubrique categorie) {
        categorieCourante = categorie;
        sousCategorie = null;
        niveau = Niveau.PRODUITS;
        afficher();
    }

    /** Coche la pastille de l'univers affiché (aucune sur l'accueil ou en recherche). */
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

    /** Retour : vide d'abord la recherche, sinon remonte d'un niveau, sinon retour normal d'Android (on quitte l'écran). */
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

    /** Ouvre la fiche du produit touché. */
    private void ouvrirFiche(Produit produit) {
        Intent intent = new Intent(this, FicheProduitActivity.class);
        intent.putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, produit.getId());
        startActivity(intent);
    }

    // ------------------------------------------------------------------ chargement des listes

    /** Accueil : les 7 sports, puis les mieux notés et les nouveautés. */
    private void chargerAccueil() {
        charger(CatalogueDao::listerUnivers, univers -> {
            adapterUnivers.remplacer(univers, null);
            montrer(adapterAccueil);
        });
        Requete.lancer(this, () -> new Object[]{CatalogueDao.listerCoupsDeCoeur(8), CatalogueDao.listerNouveautes(8)},
                r -> {
                    @SuppressWarnings("unchecked") List<Produit> coeur = (List<Produit>) r[0];
                    @SuppressWarnings("unchecked") List<Produit> nouveaux = (List<Produit>) r[1];
                    adapterCoupsDeCoeur.remplacer(coeur);
                    adapterNouveautes.remplacer(nouveaux);
                    for (VueUniqueAdapter section : sectionsCoupsDeCoeur) {
                        section.montrer(!coeur.isEmpty());
                    }
                    for (VueUniqueAdapter section : sectionsNouveautes) {
                        section.montrer(!nouveaux.isEmpty());
                    }
                }, erreur -> { /* l'erreur de connexion est déjà affichée par la liste principale */ });
    }

    /** Les catégories du sport choisi, en tuiles avec photo. */
    private void chargerCategories() {
        Rubrique univers = universCourant;
        titre.setText(univers.getNom());
        sousTitre.setText("Choisis une catégorie");
        charger(() -> CatalogueDao.listerCategories(univers.getId()), categories -> {
            adapterCategories.remplacer(categories, univers.getNom());
            montrer(adapterCategories);
            if (categories.isEmpty()) {
                Etat.vide(this, R.drawable.ic_rayons, "Ce rayon est vide pour le moment.");
            }
        });
    }

    /** Les produits de la catégorie ou de la recherche, avec les filtres et le tri choisis. */
    private void chargerProduits() {
        String texte = texteRecherche();
        boolean recherche = !texte.isEmpty();
        if (!recherche && categorieCourante == null) {
            niveau = Niveau.CATEGORIES;
            afficher();
            return;
        }
        // Nouveau rayon ou nouvelle recherche : les filtres de l'ancien n'ont plus de sens
        String rayon = recherche ? "recherche:" + texte.toLowerCase(Locale.FRANCE) : "categorie:" + categorieCourante.getId();
        if (!rayon.equals(rayonDesFiltres)) {
            rayonDesFiltres = rayon;
            FiltreProduit.Tri tri = choix.tri;
            choix = new FiltreProduit();
            choix.tri = tri;
            sousCategorie = null;
            chargerFacettes();
        }
        titre.setText(recherche ? "« " + texte + " »" : categorieCourante.getNom());

        FiltreProduit filtre = choix.copie();
        filtre.texte = recherche ? texte : null;
        filtre.idCategorie = recherche ? null : categorieCourante.getId();
        filtre.idSousCategorie = sousCategorie;
        Integer idCategorie = filtre.idCategorie;

        charger(() -> new Object[]{CatalogueDao.listerProduits(filtre),
                recherche ? CatalogueDao.listerRayonsTrouves(filtre) : CatalogueDao.listerSousCategories(idCategorie)}, r -> {
            @SuppressWarnings("unchecked") List<Produit> produits = (List<Produit>) r[0];
            @SuppressWarnings("unchecked") List<Rubrique> rayons = (List<Rubrique>) r[1];
            int n = produits.size();
            sousTitre.setText(n + (n > 1 ? " produits" : " produit"));
            afficherRayons(rayons, recherche);
            adapterProduits.remplacer(produits);
            montrer(adapterProduits);
            liste.scrollToPosition(0);
            if (produits.isEmpty()) {
                Etat.vide(this, R.drawable.ic_chercher, choix.nombreActifs() > 0
                        ? "Aucun produit avec ces filtres." : "Aucun produit trouvé.");
            }
        });
    }

    /** Pastilles « Tout » + une par sous-catégorie (ou par rayon trouvé), avec leur nombre de produits. */
    private void afficherRayons(List<Rubrique> rayons, boolean recherche) {
        pastillesRayons.removeAllViews();
        boolean utile = rayons.size() > 1 || sousCategorie != null;
        zoneRayons.setVisibility(utile ? View.VISIBLE : View.GONE);
        if (!utile) {
            return;
        }
        pastillesRayons.addView(pastilleRayon(recherche ? "Tous les rayons" : "Tout", null));
        for (Rubrique r : rayons) {
            if (r.getNbProduits() > 0 || (sousCategorie != null && sousCategorie == r.getId())) {
                pastillesRayons.addView(pastilleRayon(r.getNom() + "  " + r.getNbProduits(), r.getId()));
            }
        }
    }

    /** Une puce de sous-catégorie (« Casques route 6 ») qui filtre la liste. */
    private Chip pastilleRayon(String texte, Integer id) {
        Chip pastille = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
        pastille.setId(View.generateViewId());
        pastille.setText(texte);
        pastille.setCheckable(true);
        pastille.setChecked(id == null ? sousCategorie == null : id.equals(sousCategorie));
        pastille.setOnClickListener(v -> {
            sousCategorie = id;
            afficher();
        });
        return pastille;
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

    // ------------------------------------------------------------------ tri

    /** Fenêtre de choix du tri : pertinence, prix, notes, nouveautés. */
    private void choisirTri() {
        FiltreProduit.Tri[] tris = FiltreProduit.Tri.values();
        String[] libelles = new String[tris.length];
        for (int i = 0; i < tris.length; i++) {
            libelles[i] = tris[i].libelle;
        }
        new MaterialAlertDialogBuilder(this).setTitle("Trier par")
                .setSingleChoiceItems(libelles, choix.tri.ordinal(), (d, i) -> {
                    choix.tri = tris[i];
                    d.dismiss();
                    afficher();
                })
                .setNegativeButton("Annuler", null).show();
    }

    // ------------------------------------------------------------------ filtres

    /** Prépare la feuille « Filtrer » : prix, marque, taille, couleur, public, note, stock. */
    private void installerFiltres() {
        zoneFiltres = findViewById(R.id.zone_filtres);
        nombreFiltres = findViewById(R.id.nombre_filtres);
        feuilleFiltres = new BottomSheetDialog(this);
        View vue = LayoutInflater.from(this).inflate(R.layout.dialogue_filtres, null);
        feuilleFiltres.setContentView(vue);
        feuilleFiltres.getBehavior().setSkipCollapsed(true);
        choixPrix = vue.findViewById(R.id.choix_prix);
        textePrixChoisi = vue.findViewById(R.id.texte_prix_choisi);
        choixPublic = vue.findViewById(R.id.choix_public);
        choixMarque = vue.findViewById(R.id.choix_marque);
        choixTaille = vue.findViewById(R.id.choix_taille);
        choixCouleur = vue.findViewById(R.id.choix_couleur);
        choixNote = vue.findViewById(R.id.choix_note);
        caseDispo = vue.findViewById(R.id.case_dispo);
        caseMonMagasin = vue.findViewById(R.id.case_mon_magasin);
        choixPrix.setTickVisibilityMode(TickVisibilityMode.TICK_VISIBILITY_HIDDEN);   // pas de petits points tous les euros
        choixPrix.addOnChangeListener((slider, valeur, parUtilisateur) -> majTextePrix());
        for (int note : new int[]{4, 3}) {
            Chip puce = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
            puce.setText(note + " ★ et plus");
            puce.setTag(note);
            puce.setCheckable(true);
            choixNote.addView(puce);
        }
        findViewById(R.id.bouton_filtres).setOnClickListener(v -> {
            remplirFeuille();
            feuilleFiltres.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            feuilleFiltres.show();
        });
        vue.findViewById(R.id.bouton_filtrer).setOnClickListener(v -> {
            lireFeuille();
            feuilleFiltres.dismiss();
            afficher();
        });
        vue.findViewById(R.id.bouton_effacer).setOnClickListener(v -> {
            FiltreProduit.Tri tri = choix.tri;
            choix = new FiltreProduit();
            choix.tri = tri;
            remplirFeuille();
        });
    }

    /** Les marques, tailles, couleurs, publics et prix qui existent dans ce rayon (ou cette recherche). */
    private void chargerFacettes() {
        String texte = texteRecherche();
        FiltreProduit rayon = new FiltreProduit();
        if (texte.isEmpty()) {
            rayon.idCategorie = categorieCourante == null ? null : categorieCourante.getId();
        } else {
            rayon.texte = texte;
        }
        String demande = rayonDesFiltres;
        Requete.lancer(this, () -> CatalogueDao.facettes(rayon), f -> {
            if (demande.equals(rayonDesFiltres)) {
                facettes = f;
            }
        }, erreur -> { });
    }

    /** Met dans la feuille les valeurs de ce rayon et ce qui est déjà choisi. */
    private void remplirFeuille() {
        Facettes f = facettes;
        float min = (float) Math.floor(f.prixMin);
        float max = (float) Math.max(Math.ceil(f.prixMax), min + 1);
        choixPrix.setValues(min, max);   // d'abord des valeurs valables pour les deux bornes
        choixPrix.setValueFrom(min);
        choixPrix.setValueTo(max);
        float de = choix.prixMin == null ? min : (float) Math.max(min, Math.min(max, Math.floor(choix.prixMin)));
        float a = choix.prixMax == null ? max : (float) Math.max(de, Math.min(max, Math.ceil(choix.prixMax)));
        choixPrix.setValues(de, a);
        majTextePrix();

        choixPublic.removeAllViews();
        for (String p : f.publics) {
            Chip puce = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
            puce.setId(View.generateViewId());
            puce.setText(p);
            puce.setTag(p);
            puce.setCheckable(true);
            puce.setChecked(p.equals(choix.publicCible));
            choixPublic.addView(puce);
        }
        boolean plusieursPublics = f.publics.size() > 1;
        choixPublic.setVisibility(plusieursPublics ? View.VISIBLE : View.GONE);
        ((View) choixPublic.getParent()).findViewById(R.id.titre_public)
                .setVisibility(plusieursPublics ? View.VISIBLE : View.GONE);

        List<String> marques = new ArrayList<>();
        int positionMarque = 0;
        for (int i = 0; i < f.marques.size(); i++) {
            marques.add(f.marques.get(i).getNom());
            if (choix.idMarque != null && f.marques.get(i).getId() == choix.idMarque) {
                positionMarque = i + 1;
            }
        }
        remplir(choixMarque, "Toutes les marques", marques, positionMarque);
        remplir(choixTaille, "Toutes", f.tailles, f.tailles.indexOf(choix.taille) + 1);
        remplir(choixCouleur, "Toutes", f.couleurs, f.couleurs.indexOf(choix.couleur) + 1);

        for (int i = 0; i < choixNote.getChildCount(); i++) {
            Chip puce = (Chip) choixNote.getChildAt(i);
            puce.setChecked(puce.getTag().equals(choix.noteMin));
        }
        caseDispo.setChecked(choix.disponibleSeulement);
        Magasin mien = magasin(Session.monMagasin());
        caseMonMagasin.setVisibility(mien == null ? View.GONE : View.VISIBLE);
        if (mien != null) {
            caseMonMagasin.setText("En stock à " + mien.nom);
        }
        caseMonMagasin.setChecked(choix.idMagasinDispo != null);
    }

    /** Lit la feuille dans « choix ». Un prix laissé au bout de la réglette ne filtre pas. */
    private void lireFeuille() {
        List<Float> prix = choixPrix.getValues();
        choix.prixMin = prix.get(0) > choixPrix.getValueFrom() ? (double) prix.get(0) : null;
        choix.prixMax = prix.get(1) < choixPrix.getValueTo() ? (double) prix.get(1) : null;
        Chip publicCoche = choixPublic.findViewById(choixPublic.getCheckedChipId());
        choix.publicCible = publicCoche == null ? null : (String) publicCoche.getTag();
        int positionMarque = choixMarque.getSelectedItemPosition();
        choix.idMarque = positionMarque > 0 && positionMarque <= facettes.marques.size()
                ? facettes.marques.get(positionMarque - 1).getId() : null;
        choix.taille = choixDans(choixTaille);
        choix.couleur = choixDans(choixCouleur);
        Chip noteCochee = choixNote.findViewById(choixNote.getCheckedChipId());
        choix.noteMin = noteCochee == null ? null : (Integer) noteCochee.getTag();
        choix.disponibleSeulement = caseDispo.isChecked();
        choix.idMagasinDispo = caseMonMagasin.getVisibility() == View.VISIBLE && caseMonMagasin.isChecked()
                ? Session.monMagasin() : null;
    }

    /** Affiche la fourchette de prix choisie avec le curseur (« de 30 € à 120 € »). */
    private void majTextePrix() {
        List<Float> v = choixPrix.getValues();
        textePrixChoisi.setText(String.format(Locale.FRANCE, "de %.0f € à %.0f €", v.get(0), v.get(v.size() - 1)));
    }

    /** Pastille orange sur le bouton : combien de filtres sont actifs. */
    private void majNombreFiltres() {
        int n = choix.nombreActifs();
        nombreFiltres.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        nombreFiltres.setText(String.valueOf(n));
        ((MaterialButton) boutonTri).setText(choix.tri == FiltreProduit.Tri.PERTINENCE ? "Trier" : choix.tri.libelle);
    }

    /** Remplit une liste déroulante de filtre : « Toutes » puis les valeurs disponibles. */
    private void remplir(Spinner spinner, String tous, List<String> valeurs, int position) {
        List<String> noms = new ArrayList<>();
        noms.add(tous);
        noms.addAll(valeurs);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.choix_ligne, noms);
        adapter.setDropDownViewResource(R.layout.choix_menu);
        spinner.setAdapter(adapter);
        spinner.setSelection(Math.max(0, position));
    }

    /** Valeur choisie dans un menu déroulant, ou null pour la 1re ligne (« Toutes… »). */
    private static String choixDans(Spinner spinner) {
        int position = spinner.getSelectedItemPosition();
        return position > 0 ? (String) spinner.getSelectedItem() : null;
    }

    // ------------------------------------------------------------------ erreurs et lecture des champs

    /** Base injoignable : message clair et bouton « Réessayer ». */
    private void afficherErreur(Exception erreur) {
        liste.setAdapter(null);
        String clair = EcranSporteo.messageClair(erreur);
        Etat.vide(this, R.drawable.ic_alerte, clair != null ? clair : "Impossible de lire la base.",
                "Réessayer", v -> {
                    remplirPastillesUnivers();
                    chargerMagasins();
                    afficher();
                });
        if (clair == null) {
            Diagnostic.afficher(this, "Erreur de base de données", Diagnostic.detail(erreur));
        }
    }

    /** Le texte tapé dans la barre de recherche. */
    private String texteRecherche() {
        return champRecherche.getText().toString().trim();
    }
}
