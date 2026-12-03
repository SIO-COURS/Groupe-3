package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.FicheProduitActivity;
import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.GestionCatalogueDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.FiltreProduit;
import fr.sio.sporteo.model.ProduitGestion;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Le catalogue dans l'espace vendeur (EF-V-09), avec filtres : sport, statut (en vente / retirés),
 * recherche par nom, marque, rayon ou référence. Prix HT, TVA et TTC sur chaque ligne.
 * Tous les employés le consultent ; seuls le responsable et la direction créent et modifient.
 */
public class GestionCatalogueActivity extends EcranListe {

    private final List<Rubrique> univers = new ArrayList<>();
    private Integer idUnivers;          // null = tous les sports
    private Boolean actif = true;       // true = en vente, false = retirés, null = tous
    private boolean gestion;
    private ChipGroup choixUnivers;
    private ChipGroup choixStatut;
    private TextView resume;
    private int numero = 0;

    /** Catalogue côté vendeur : consultation pour tous, modification pour responsable et direction. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        gestion = moi().role.peutGererCatalogue();
        installerListe(gestion ? "Gérer le catalogue" : "Catalogue", ligne -> {
            ProduitGestion p = (ProduitGestion) ligne.donnee;
            if (gestion) {
                startActivity(new Intent(this, EditionProduitActivity.class)
                        .putExtra(EditionProduitActivity.EXTRA_ID_PRODUIT, p.id));
            } else if (p.actif) {
                startActivity(new Intent(this, FicheProduitActivity.class)
                        .putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, p.id));
            } else {
                toast("Produit retiré de la vente");
            }
        });
        View haut = LayoutInflater.from(this).inflate(R.layout.zone_filtres_liste, zoneHaut, false);
        zoneHaut.addView(haut);
        choixUnivers = haut.findViewById(R.id.choix_1);
        choixStatut = haut.findViewById(R.id.choix_2);
        haut.findViewById(R.id.zone_choix_2).setVisibility(View.VISIBLE);
        resume = haut.findViewById(R.id.texte_resume);
        activerRecherche("Nom, marque, rayon ou référence", this::chercher);
        if (gestion) {
            afficherBoutonBas("Nouveau produit", R.drawable.ic_plus,
                    v -> startActivity(new Intent(this, EditionProduitActivity.class)));
        }
        charger(CatalogueDao::listerUnivers, liste -> {
            univers.addAll(liste);
            dessinerPastilles();
        });
        dessinerPastilles();
    }

    /** Relit la liste à chaque retour (après une modification de produit). */
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            chercher();
        }
    }

    /** Les puces de filtre : un sport, puis en vente / retirés / tous. */
    private void dessinerPastilles() {
        choixUnivers.removeAllViews();
        choixUnivers.addView(pastille("Tous les sports", idUnivers == null, () -> idUnivers = null));
        for (Rubrique u : univers) {
            choixUnivers.addView(pastille(u.getNom(), Integer.valueOf(u.getId()).equals(idUnivers),
                    () -> idUnivers = u.getId()));
        }
        choixStatut.removeAllViews();
        choixStatut.addView(pastille("En vente", Boolean.TRUE.equals(actif), () -> actif = true));
        choixStatut.addView(pastille("Retirés de la vente", Boolean.FALSE.equals(actif), () -> actif = false));
        choixStatut.addView(pastille("Tous", actif == null, () -> actif = null));
    }

    /** Crée une puce cliquable qui applique son filtre puis relance la recherche. */
    private Chip pastille(String texte, boolean cochee, Runnable choix) {
        Chip puce = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
        puce.setId(View.generateViewId());
        puce.setText(texte);
        puce.setCheckable(true);
        puce.setChecked(cochee);
        puce.setOnClickListener(v -> {
            choix.run();
            dessinerPastilles();
            chercher();
        });
        return puce;
    }

    /** Relit les produits selon la recherche et les filtres choisis. */
    private void chercher() {
        int ici = ++numero;
        FiltreProduit filtre = new FiltreProduit();
        filtre.texte = texteRecherche();
        filtre.idUnivers = idUnivers;
        Boolean statut = actif;
        chargement();
        charger(() -> GestionCatalogueDao.listerProduits(filtre, statut), produits -> {
            if (ici != numero) {
                return;
            }
            List<LigneAffichee> lignes = new ArrayList<>();
            for (ProduitGestion p : produits) {
                String detail = "Réf. " + Format.numeroClient(p.id) + (p.marque == null ? "" : " · " + p.marque)
                        + "\n" + p.rayon + "\n" + Format.prixHt(p.prixHt) + " + TVA " + Format.taux(p.tauxTva);
                if (gestion) {
                    detail += " · achat " + Format.prixHt(p.prixAchat) + " · marge " + Format.prix(p.marge());
                }
                lignes.add(new LigneAffichee(p.nom, detail, Format.prix(p.prixTtc) + " TTC",
                        p.actif ? null : "Retiré de la vente",
                        p.actif ? LigneAffichee.Pastille.AUCUNE : LigneAffichee.Pastille.GRIS, p)
                        .avecPhoto(p.image, p.univers, p.sousCategorie));
            }
            resume.setText(produits.size() + " produit" + (produits.size() > 1 ? "s" : ""));
            afficherLignes(lignes, R.drawable.ic_rayons, "Aucun produit.");
        });
    }
}
