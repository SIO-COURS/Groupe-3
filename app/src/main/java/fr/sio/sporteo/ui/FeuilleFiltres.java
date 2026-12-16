package fr.sio.sporteo.ui;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.RangeSlider;
import com.google.android.material.slider.TickVisibilityMode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.Requete;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.Facettes;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.Magasin;
import fr.sio.sporteo.model.Rubrique;

/**
 * La feuille « Filtrer » du catalogue (EF-C-04), la même partout : accueil, sport, catégorie ou recherche.
 *
 * On choisit d'abord le rayon (sport -> catégorie -> sous-catégorie), puis les critères. On peut cocher
 * plusieurs marques, tailles, couleurs et publics. Les valeurs proposées sont celles qui existent dans le rayon.
 * Le bouton du bas annonce en direct le nombre de produits : pas de mauvaise surprise en validant.
 *
 * La feuille travaille sur un brouillon : tant qu'on n'a pas touché « Voir les produits », rien ne change derrière.
 */
public final class FeuilleFiltres {

    /** Ce que fait le catalogue quand on valide la feuille. */
    public interface Validation {
        void appliquer(FiltreProduit choix, Rubrique univers, Rubrique categorie);
    }

    /** Au-delà, les marques suivantes sont derrière « Voir les … marques ». */
    private static final int MARQUES_VISIBLES = 10;
    /** Petite attente avant de compter : plusieurs puces touchées à la suite = une seule requête. */
    private static final long ATTENTE_MS = 150;

    private final Activity ecran;
    private final BottomSheetDialog feuille;
    private final View contenu;
    private final View attenteFeuille;
    private final ChipGroup choixUnivers;
    private final ChipGroup choixCategorie;
    private final ChipGroup choixSousCategorie;
    private final RangeSlider choixPrix;
    private final TextView textePrix;
    private final ChipGroup choixPublic;
    private final ChipGroup choixMarque;
    private final MaterialButton boutonMarques;
    private final ViewGroup zoneTailles;
    private final ChipGroup choixCouleur;
    private final ChipGroup choixNote;
    private final MaterialSwitch caseDispo;
    private final MaterialSwitch caseMonMagasin;
    private final MaterialButton boutonVoir;

    private FiltreProduit brouillon = new FiltreProduit();
    private Rubrique univers;
    private Rubrique categorie;
    private Magasin monMagasin;
    private Facettes facettes = new Facettes();
    private boolean toutesLesMarques;
    /** Vrai pendant qu'on remplit la feuille : les cases bougent toutes seules, ce n'est pas un choix. */
    private boolean remplissage;
    /** Vrai quand le rayon a changé et que ses valeurs ne sont pas encore arrivées. */
    private boolean rayonEnAttente;
    /** Pour ignorer la réponse d'une requête dépassée par un nouveau choix. */
    private int numeroRequete;
    private final Handler attente = new Handler(Looper.getMainLooper());
    private final Runnable comptage = this::compter;

    /** Prépare la feuille (sans l'ouvrir) ; validation reçoit les choix quand on touche « Voir les produits ». */
    public FeuilleFiltres(Activity ecran, Validation validation) {
        this.ecran = ecran;
        feuille = new BottomSheetDialog(ecran);
        View vue = LayoutInflater.from(ecran).inflate(R.layout.dialogue_filtres, null);
        // Hauteur fixe : la feuille ne saute pas quand un rayon a plus ou moins de critères.
        int hauteur = (int) (ecran.getResources().getDisplayMetrics().heightPixels * 0.88f);
        feuille.setContentView(vue, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, hauteur));
        feuille.getBehavior().setSkipCollapsed(true);
        contenu = vue.findViewById(R.id.contenu_filtres);
        attenteFeuille = vue.findViewById(R.id.attente_filtres);
        choixUnivers = vue.findViewById(R.id.choix_univers);
        choixCategorie = vue.findViewById(R.id.choix_categorie);
        choixSousCategorie = vue.findViewById(R.id.choix_sous_categorie);
        choixPrix = vue.findViewById(R.id.choix_prix);
        textePrix = vue.findViewById(R.id.texte_prix_choisi);
        choixPublic = vue.findViewById(R.id.choix_public);
        choixMarque = vue.findViewById(R.id.choix_marque);
        boutonMarques = vue.findViewById(R.id.bouton_marques);
        zoneTailles = vue.findViewById(R.id.zone_tailles);
        choixCouleur = vue.findViewById(R.id.choix_couleur);
        choixNote = vue.findViewById(R.id.choix_note);
        caseDispo = vue.findViewById(R.id.case_dispo);
        caseMonMagasin = vue.findViewById(R.id.case_mon_magasin);
        boutonVoir = vue.findViewById(R.id.bouton_filtrer);

        choixPrix.setTickVisibilityMode(TickVisibilityMode.TICK_VISIBILITY_HIDDEN);   // pas de points tous les euros
        choixPrix.setValues(0f, 100f);   // deux curseurs : prix mini et prix maxi
        choixPrix.addOnChangeListener((reglette, valeur, parUtilisateur) -> {
            afficherPrix();
            if (parUtilisateur) {
                lirePrix();
                recompter();
            }
        });
        caseDispo.setOnCheckedChangeListener((c, coche) -> {
            if (!remplissage) {
                brouillon.disponibleSeulement = coche;
                recompter();
            }
        });
        caseMonMagasin.setOnCheckedChangeListener((c, coche) -> {
            if (!remplissage) {
                brouillon.idMagasinDispo = coche && monMagasin != null ? (Integer) monMagasin.id : null;
                recompter();
            }
        });
        boutonMarques.setOnClickListener(v -> {
            toutesLesMarques = !toutesLesMarques;
            afficherMarques();
        });
        vue.findViewById(R.id.bouton_effacer).setOnClickListener(v -> toutEffacer());
        boutonVoir.setOnClickListener(v -> {
            feuille.dismiss();
            validation.appliquer(brouillon, univers, categorie);
        });
        feuille.setOnDismissListener(d -> {
            attente.removeCallbacks(comptage);
            numeroRequete++;
        });
    }

    /** Ouvre la feuille sur le rayon et les choix en cours. monMagasin = null pour un visiteur. */
    public void ouvrir(FiltreProduit choix, Rubrique univers, Rubrique categorie, Magasin monMagasin) {
        if (feuille.isShowing()) {
            return;
        }
        brouillon = choix.copie();
        this.univers = univers;
        this.categorie = categorie;
        this.monMagasin = monMagasin;
        toutesLesMarques = false;
        contenu.setVisibility(View.INVISIBLE);
        attenteFeuille.setVisibility(View.VISIBLE);
        chargerRayon();
        feuille.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        feuille.show();
    }

    /** Remet tout à zéro, rayon compris. Le texte cherché et le tri restent. */
    private void toutEffacer() {
        FiltreProduit neuf = new FiltreProduit();
        neuf.texte = brouillon.texte;
        neuf.tri = brouillon.tri;
        brouillon = neuf;
        choisirUnivers(null);
    }

    // ------------------------------------------------------------------ lecture en base

    /** Le rayon a changé : ses catégories, ses marques, tailles, couleurs… et le nombre de produits. */
    private void chargerRayon() {
        attente.removeCallbacks(comptage);
        rayonEnAttente = true;
        int numero = ++numeroRequete;
        FiltreProduit demande = brouillon.copie();
        Requete.lancer(ecran, () -> CatalogueDao.feuilleFiltres(demande), f -> {
            if (numero == numeroRequete) {
                rayonEnAttente = false;
                brouillon = demande;
                facettes = f;
                remplir();
                annoncer(f.total);
            }
        }, erreur -> signalerErreur(numero));
    }

    /** Un critère a changé : on recompte après une courte attente. */
    private void recompter() {
        attente.removeCallbacks(comptage);
        attente.postDelayed(comptage, ATTENTE_MS);
    }

    /** Demande à la base combien de produits correspondent aux choix du moment. */
    private void compter() {
        if (rayonEnAttente) {
            chargerRayon();   // le rayon n'était pas encore arrivé : on le redemande avec le nouveau choix
            return;
        }
        int numero = ++numeroRequete;
        FiltreProduit demande = brouillon.copie();
        Requete.lancer(ecran, () -> CatalogueDao.compterProduits(demande), n -> {
            if (numero == numeroRequete) {
                annoncer(n);
            }
        }, erreur -> signalerErreur(numero));
    }

    /** « Voir 24 produits », ou un bouton grisé s'il n'y en a aucun. */
    private void annoncer(int n) {
        boutonVoir.setEnabled(n > 0);
        boutonVoir.setText(n == 0 ? "Aucun produit" : n == 1 ? "Voir 1 produit" : "Voir " + n + " produits");
    }

    /** Base injoignable : on peut quand même valider, le catalogue affichera l'erreur et « Réessayer ». */
    private void signalerErreur(int numero) {
        if (numero == numeroRequete) {
            boutonVoir.setEnabled(true);
            boutonVoir.setText("Voir les produits");
            attenteFeuille.setVisibility(View.GONE);
        }
    }

    // ------------------------------------------------------------------ affichage

    /** Remplit toute la feuille avec les valeurs du rayon, et coche ce qui est déjà choisi. */
    private void remplir() {
        remplissage = true;
        afficherRayons();
        remplirPrix();

        choixPublic.removeAllViews();
        for (String p : facettes.publics) {
            choixPublic.addView(puceMultiple(p, brouillon.publics));
        }
        montrerSection(R.id.section_public, facettes.publics.size() > 1);
        afficherMarques();
        afficherTailles();

        choixCouleur.removeAllViews();
        for (String couleur : facettes.couleurs) {
            Chip puce = puceMultiple(couleur, brouillon.couleurs);
            puce.setChipIcon(Visuel.pastilleCouleur(ecran, couleur));
            puce.setChipIconSize(dp(20));
            puce.setChipIconVisible(true);
            puce.setIconStartPadding(dp(4));
            choixCouleur.addView(puce);
        }
        montrerSection(R.id.section_couleur, facettes.couleurs.size() > 1);

        choixNote.removeAllViews();
        for (Integer note : new Integer[]{null, 4, 3}) {
            boolean cochee = note == null ? brouillon.noteMin == null : note.equals(brouillon.noteMin);
            choixNote.addView(puceUnique(note == null ? "Toutes" : note + " ★ et plus", cochee, () -> {
                brouillon.noteMin = note;
                recompter();
            }));
        }

        caseDispo.setChecked(brouillon.disponibleSeulement);
        caseMonMagasin.setVisibility(monMagasin == null ? View.GONE : View.VISIBLE);
        if (monMagasin != null) {
            caseMonMagasin.setText("En stock à " + monMagasin.nom);
        }
        caseMonMagasin.setChecked(brouillon.idMagasinDispo != null);
        contenu.setVisibility(View.VISIBLE);
        attenteFeuille.setVisibility(View.GONE);
        remplissage = false;
    }

    /** Sport, puis catégorie du sport choisi, puis sous-catégorie. Changer l'un vide ceux d'après. */
    private void afficherRayons() {
        choixUnivers.removeAllViews();
        choixUnivers.addView(puceUnique("Tous", brouillon.idUnivers == null, () -> choisirUnivers(null)));
        for (Rubrique u : facettes.univers) {
            Chip puce = puceUnique(u.getNom(), egal(brouillon.idUnivers, u), () -> choisirUnivers(u));
            puce.setChipIconResource(Visuel.icone(u.getNom(), null));
            puce.setChipIconTint(ContextCompat.getColorStateList(ecran, R.color.selecteur_texte_pastille));
            puce.setChipIconSize(dp(20));
            puce.setChipIconVisible(true);
            puce.setIconStartPadding(dp(4));
            choixUnivers.addView(puce);
        }

        choixCategorie.removeAllViews();
        choixCategorie.addView(puceUnique("Toutes", brouillon.idCategorie == null, () -> choisirCategorie(null)));
        for (Rubrique r : facettes.categories) {
            choixCategorie.addView(puceUnique(r.getNom(), egal(brouillon.idCategorie, r), () -> choisirCategorie(r)));
        }
        montrerSection(R.id.section_categorie, !facettes.categories.isEmpty());

        choixSousCategorie.removeAllViews();
        choixSousCategorie.addView(puceUnique("Toutes", brouillon.idSousCategorie == null,
                () -> choisirSousCategorie(null)));
        for (Rubrique r : facettes.sousCategories) {
            choixSousCategorie.addView(puceUnique(r.getNom(), egal(brouillon.idSousCategorie, r),
                    () -> choisirSousCategorie(r.getId())));
        }
        montrerSection(R.id.section_sous_categorie, facettes.sousCategories.size() > 1);
    }

    /** Choisit un sport (null = tous) ; la catégorie d'avant n'a plus de sens. */
    private void choisirUnivers(Rubrique choisi) {
        univers = choisi;
        brouillon.idUnivers = choisi == null ? null : (Integer) choisi.getId();
        choisirCategorie(null);
    }

    /** Choisit une catégorie du sport (null = toutes). */
    private void choisirCategorie(Rubrique choisie) {
        categorie = choisie;
        brouillon.idCategorie = choisie == null ? null : (Integer) choisie.getId();
        choisirSousCategorie(null);
    }

    /** Choisit une sous-catégorie (null = toutes), puis relit les valeurs de ce rayon. */
    private void choisirSousCategorie(Integer id) {
        brouillon.idSousCategorie = id;
        toutesLesMarques = false;
        chargerRayon();
    }

    /**
     * La réglette va du produit le moins cher au plus cher du rayon. Elle est graduée de 0 à 100 : Format.prixReglette
     * donne le prix de chaque graduation, plus serré en bas pour rester précis même avec les vélos à 2 600 €.
     */
    private void remplirPrix() {
        int de = brouillon.prixMin == null ? 0 : graduation(brouillon.prixMin);
        int a = brouillon.prixMax == null ? 100 : graduation(brouillon.prixMax);
        choixPrix.setValues((float) Math.min(de, a), (float) Math.max(de, a));
        afficherPrix();
    }

    /** Le prix sous le curseur n° 0 (mini) ou n° 1 (maxi). */
    private double prixDuCurseur(int curseur) {
        return Format.prixReglette(Math.round(choixPrix.getValues().get(curseur)), facettes.prixMin, facettes.prixMax);
    }

    /** La graduation la plus proche d'un prix déjà choisi. */
    private int graduation(double prix) {
        int proche = 0;
        for (int g = 1; g <= 100; g++) {
            if (Math.abs(Format.prixReglette(g, facettes.prixMin, facettes.prixMax) - prix)
                    < Math.abs(Format.prixReglette(proche, facettes.prixMin, facettes.prixMax) - prix)) {
                proche = g;
            }
        }
        return proche;
    }

    /** Un curseur laissé au bout de la réglette ne filtre pas. */
    private void lirePrix() {
        double de = prixDuCurseur(0);
        double a = prixDuCurseur(1);
        brouillon.prixMin = de > Math.floor(facettes.prixMin) ? (Double) de : null;
        brouillon.prixMax = a < Math.ceil(facettes.prixMax) ? (Double) a : null;
    }

    /** « de 30 € à 120 € », à côté du titre. */
    private void afficherPrix() {
        textePrix.setText(String.format(Locale.FRANCE, "de %.0f € à %.0f €", prixDuCurseur(0), prixDuCurseur(1)));
    }

    /** Les marques les plus présentes d'abord, puis toutes à la demande. Une marque cochée reste visible. */
    private void afficherMarques() {
        choixMarque.removeAllViews();
        int rang = 0;
        for (Rubrique m : facettes.marques) {
            boolean cochee = position(brouillon.marques, m.getId()) >= 0;
            if (toutesLesMarques || rang < MARQUES_VISIBLES || cochee) {
                Chip puce = puce(m.getNom() + "  " + m.getNbProduits(), cochee);
                puce.setOnClickListener(v -> {
                    int deja = position(brouillon.marques, m.getId());
                    if (deja >= 0) {
                        brouillon.marques.remove(deja);
                    } else {
                        brouillon.marques.add(m);
                    }
                    recompter();
                });
                choixMarque.addView(puce);
            }
            rang++;
        }
        montrerSection(R.id.section_marque, facettes.marques.size() > 1);
        boutonMarques.setVisibility(facettes.marques.size() > MARQUES_VISIBLES ? View.VISIBLE : View.GONE);
        boutonMarques.setText(toutesLesMarques ? "Voir moins de marques"
                : "Voir les " + facettes.marques.size() + " marques");
    }

    /** Les tailles rangées par famille : pointures, XS à XXL, enfant, matériel. */
    private void afficherTailles() {
        zoneTailles.removeAllViews();
        Map<String, List<String>> familles = new LinkedHashMap<>();
        for (String famille : Format.FAMILLES_DE_TAILLES) {
            familles.put(famille, new ArrayList<>());
        }
        for (String taille : facettes.tailles) {
            String famille = Format.familleDeTaille(taille);
            if (famille != null) {
                familles.get(famille).add(taille);
            }
        }
        familles.values().removeIf(List::isEmpty);
        for (Map.Entry<String, List<String>> famille : familles.entrySet()) {
            View bloc = LayoutInflater.from(ecran).inflate(R.layout.filtre_tailles, zoneTailles, false);
            TextView titre = bloc.findViewById(R.id.titre_famille);
            titre.setText(famille.getKey());
            titre.setVisibility(familles.size() > 1 ? View.VISIBLE : View.GONE);
            ChipGroup groupe = bloc.findViewById(R.id.tailles_famille);
            for (String taille : famille.getValue()) {
                groupe.addView(puceMultiple(taille, brouillon.tailles));
            }
            zoneTailles.addView(bloc);
        }
        montrerSection(R.id.section_taille, !familles.isEmpty());
    }

    // ------------------------------------------------------------------ petites briques

    /** Une puce au style de l'appli. */
    private Chip puce(String texte, boolean cochee) {
        Chip puce = new Chip(ecran, null, com.google.android.material.R.attr.chipStyle);
        puce.setId(View.generateViewId());
        puce.setText(texte);
        puce.setCheckable(true);
        puce.setChecked(cochee);
        return puce;
    }

    /** Une puce parmi d'autres : la toucher remplace le choix précédent. */
    private Chip puceUnique(String texte, boolean cochee, Runnable action) {
        Chip puce = puce(texte, cochee);
        puce.setOnClickListener(v -> action.run());
        return puce;
    }

    /** Une puce qui s'ajoute aux autres : la toucher met ou enlève la valeur de la liste des choix. */
    private Chip puceMultiple(String valeur, List<String> choisies) {
        Chip puce = puce(valeur, choisies.contains(valeur));
        puce.setOnClickListener(v -> {
            if (!choisies.remove(valeur)) {
                choisies.add(valeur);
            }
            recompter();
        });
        return puce;
    }

    /** Cache un critère inutile dans ce rayon (une seule marque, pas de taille…). */
    private void montrerSection(int id, boolean visible) {
        contenu.findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private float dp(int valeur) {
        return valeur * ecran.getResources().getDisplayMetrics().density;
    }

    private static boolean egal(Integer id, Rubrique r) {
        return id != null && id == r.getId();
    }

    /** La place de cet identifiant dans la liste, ou -1. */
    private static int position(List<Rubrique> liste, int id) {
        for (int i = 0; i < liste.size(); i++) {
            if (liste.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }
}
