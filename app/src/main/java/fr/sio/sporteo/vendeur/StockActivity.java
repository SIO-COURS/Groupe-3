package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Stock du magasin en temps réel (Mission 3 : EF-V-02, EF-V-04), pensé pour des centaines d'articles :
 *  - pastilles « En tension », « En rupture », « Tout », avec leur nombre ;
 *  - pastilles de sport pour ne voir qu'un rayon ;
 *  - recherche par nom, référence, taille ou couleur ;
 *  - tri : le plus urgent d'abord (rupture, puis le moins de stock par rapport au seuil), par rayon ou par nom ;
 *  - sur chaque ligne : photo, quantité et quantité conseillée à commander.
 * Un clic sur une ligne ouvre l'ajustement (réassort, inventaire, correction).
 */
public class StockActivity extends EcranListe {

    /** true = ouvrir directement sur les articles en tension. */
    public static final String EXTRA_TENSION = "TENSION";

    private enum Etat { TENSION, RUPTURE, TOUT }

    private enum Tri {
        URGENCE("Plus urgent d'abord"), RAYON("Par rayon"), NOM("Par nom");
        final String libelle;

        Tri(String libelle) {
            this.libelle = libelle;
        }
    }

    private final List<LigneStock> stock = new ArrayList<>();
    private Etat etat = Etat.TENSION;
    private String universChoisi;   // null = tous les sports
    private Tri tri = Tri.URGENCE;
    private ChipGroup choixEtat;
    private ChipGroup choixUnivers;
    private TextView resume;
    private MaterialButton boutonTri;

    /** Stock du magasin : puces d'état et de sport, recherche et tri ; un clic ouvre l'ajustement. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerListe("Stock du magasin", ligne -> {
            LigneStock l = (LigneStock) ligne.donnee;
            startActivity(new Intent(this, AjustementStockActivity.class)
                    .putExtra(AjustementStockActivity.EXTRA_MAGASIN, l.idMagasin)
                    .putExtra(AjustementStockActivity.EXTRA_VARIANTE, l.idVariante));
        });
        View haut = LayoutInflater.from(this).inflate(R.layout.zone_stock, zoneHaut, false);
        zoneHaut.addView(haut);
        choixEtat = haut.findViewById(R.id.choix_etat);
        choixUnivers = haut.findViewById(R.id.choix_univers);
        resume = haut.findViewById(R.id.texte_resume);
        boutonTri = haut.findViewById(R.id.bouton_tri);
        boutonTri.setOnClickListener(v -> choisirTri());
        etat = getIntent().getBooleanExtra(EXTRA_TENSION, true) ? Etat.TENSION : Etat.TOUT;
        activerRecherche("Nom, référence, taille ou couleur", this::filtrer);
    }

    /** Relit le stock à chaque retour : après un réassort, la vraie quantité s'affiche tout de suite. */
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter == null) {
            return;
        }
        // Relu à chaque retour : après un réassort, la ligne affiche tout de suite la vraie quantité.
        Integer magasin = Session.magasinActif();
        if (magasin == null) {
            finish();
            return;
        }
        chargement();
        charger(() -> StockDao.listerStockMagasin(magasin), lignes -> {
            stock.clear();
            stock.addAll(lignes);
            filtrer();
        });
    }

    /** Fenêtre de choix du tri : plus urgent d'abord, par rayon ou par nom. */
    private void choisirTri() {
        Tri[] tris = Tri.values();
        String[] libelles = new String[tris.length];
        for (int i = 0; i < tris.length; i++) {
            libelles[i] = tris[i].libelle;
        }
        new MaterialAlertDialogBuilder(this).setTitle("Trier")
                .setSingleChoiceItems(libelles, tri.ordinal(), (d, i) -> {
                    tri = tris[i];
                    d.dismiss();
                    filtrer();
                }).setNegativeButton("Annuler", null).show();
    }

    /** Applique état, sport, recherche et tri sur la liste déjà chargée (pas de requête). */
    private void filtrer() {
        String texte = texteRecherche().toLowerCase(Locale.FRANCE);
        int tension = 0;
        int rupture = 0;
        Map<String, Integer> parUnivers = new LinkedHashMap<>();
        List<LigneStock> gardees = new ArrayList<>();
        for (LigneStock l : stock) {
            tension += l.enTension() ? 1 : 0;
            rupture += l.enRupture() ? 1 : 0;
            boolean bonEtat = etat == Etat.TOUT || (etat == Etat.TENSION ? l.enTension() : l.enRupture());
            boolean bonTexte = texte.isEmpty() || (l.nomProduit + " " + l.taille + " " + l.couleur + " " + l.rayon
                    + " " + String.format(Locale.ROOT, "%06d", l.idProduit) + " " + l.idProduit)
                    .toLowerCase(Locale.FRANCE).contains(texte);
            if (bonEtat && bonTexte) {
                parUnivers.merge(l.univers, 1, Integer::sum);
                if (universChoisi == null || universChoisi.equals(l.univers)) {
                    gardees.add(l);
                }
            }
        }
        dessinerPastilles(tension, rupture, parUnivers);
        trier(gardees);

        List<LigneAffichee> lignes = new ArrayList<>();
        String rayonCourant = null;
        for (LigneStock l : gardees) {
            if (tri == Tri.RAYON && !(l.univers + " › " + l.rayon).equals(rayonCourant)) {
                rayonCourant = l.univers + " › " + l.rayon;
                lignes.add(LigneAffichee.intertitre(rayonCourant, null));
            }
            lignes.add(Affichage.stock(l));
        }
        int aCommander = 0;
        for (LigneStock l : gardees) {
            aCommander += l.enTension() ? l.aCommander() : 0;
        }
        resume.setText(gardees.size() + " article" + (gardees.size() > 1 ? "s" : "")
                + (aCommander > 0 ? " · " + aCommander + " pièce" + (aCommander > 1 ? "s" : "") + " à commander" : ""));
        boutonTri.setText(tri.libelle);
        afficherLignes(lignes, R.drawable.ic_stock, etat == Etat.TOUT ? "Aucun article ne correspond."
                : "Rien en " + (etat == Etat.TENSION ? "tension" : "rupture") + " ici : bravo !");
    }

    /** Trie les lignes selon le tri choisi (urgence = rupture d'abord, puis le plus bas sous le seuil). */
    private void trier(List<LigneStock> lignes) {
        Comparator<LigneStock> parNom = Comparator.comparing((LigneStock l) -> l.nomProduit)
                .thenComparing(l -> l.couleur).thenComparing(l -> l.taille);
        if (tri == Tri.NOM) {
            lignes.sort(parNom);
        } else if (tri == Tri.RAYON) {
            lignes.sort(Comparator.comparing((LigneStock l) -> l.univers).thenComparing(l -> l.rayon).thenComparing(parNom));
        } else {
            // Urgence : rupture d'abord, puis la plus petite part du seuil restante
            lignes.sort(Comparator.comparingDouble((LigneStock l) -> l.quantite / (double) Math.max(1, l.seuilAlerte))
                    .thenComparing(parNom));
        }
    }

    /** Les puces avec leur nombre : en tension, en rupture, tout, puis par sport. */
    private void dessinerPastilles(int tension, int rupture, Map<String, Integer> parUnivers) {
        choixEtat.removeAllViews();
        choixEtat.addView(pastille("En tension  " + tension, etat == Etat.TENSION, () -> etat = Etat.TENSION));
        choixEtat.addView(pastille("En rupture  " + rupture, etat == Etat.RUPTURE, () -> etat = Etat.RUPTURE));
        choixEtat.addView(pastille("Tout  " + stock.size(), etat == Etat.TOUT, () -> etat = Etat.TOUT));
        choixUnivers.removeAllViews();
        int total = 0;
        for (int n : parUnivers.values()) {
            total += n;
        }
        choixUnivers.addView(pastille("Tous les sports  " + total, universChoisi == null, () -> universChoisi = null));
        for (Map.Entry<String, Integer> e : parUnivers.entrySet()) {
            String u = e.getKey();
            choixUnivers.addView(pastille(u + "  " + e.getValue(), u.equals(universChoisi), () -> universChoisi = u));
        }
    }

    /** Crée une puce cliquable qui applique son filtre puis réaffiche la liste. */
    private Chip pastille(String texte, boolean cochee, Runnable choix) {
        Chip puce = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
        puce.setId(View.generateViewId());
        puce.setText(texte);
        puce.setCheckable(true);
        puce.setChecked(cochee);
        puce.setOnClickListener(v -> {
            choix.run();
            filtrer();
        });
        return puce;
    }
}
