package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.data.GestionCatalogueDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.ProduitGestion;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/** Gestion du catalogue (EF-V-09), réservée au responsable et à la direction. */
public class GestionCatalogueActivity extends EcranListe {

    private int numero = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.GESTION_CATALOGUE)) {
            return;
        }
        installerListe("Gérer le catalogue", ligne -> startActivity(new Intent(this, EditionProduitActivity.class)
                .putExtra(EditionProduitActivity.EXTRA_ID_PRODUIT, ((ProduitGestion) ligne.donnee).id)));
        activerRecherche("Rechercher un produit", this::chercher);
        afficherBoutonBas("Nouveau produit", R.drawable.ic_plus, v -> startActivity(new Intent(this, EditionProduitActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            chercher();
        }
    }

    private void chercher() {
        int ici = ++numero;
        String texte = texteRecherche();
        chargement();
        charger(() -> GestionCatalogueDao.listerProduits(texte), produits -> {
            if (ici != numero) {
                return;
            }
            List<LigneAffichee> lignes = new ArrayList<>();
            for (ProduitGestion p : produits) {
                double marge = p.prixVente - p.prixAchat;
                lignes.add(new LigneAffichee(p.nom, p.categorie + (p.marque == null ? "" : " · " + p.marque)
                        + "\nAchat " + Format.prix(p.prixAchat) + " · marge " + Format.prix(marge),
                        Format.prix(p.prixVente), p.actif ? null : "Retiré de la vente",
                        p.actif ? LigneAffichee.Pastille.AUCUNE : LigneAffichee.Pastille.GRIS, p)
                        .avecVisuel(p.categorie, p.categorie));   // « Running › Chaussures » contient les deux
            }
            afficherLignes(lignes, R.drawable.ic_rayons, "Aucun produit.");
        });
    }
}
