package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.FicheProduitActivity;
import fr.sio.sporteo.data.ClientDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/** Liste d'envies (EF-C-12) : les articles mis de côté pour y revenir plus tard. */
public class FavorisActivity extends EcranListe {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CLIENT)) {
            return;
        }
        installerListe("Mes envies", ligne -> {
            Intent intent = new Intent(this, FicheProduitActivity.class);
            intent.putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, ((Produit) ligne.donnee).getId());
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter == null) {
            return;
        }
        chargement();
        int idClient = moi().id;
        charger(() -> ClientDao.listerFavoris(idClient), produits -> {
            List<LigneAffichee> lignes = new ArrayList<>();
            for (Produit p : produits) {
                lignes.add(new LigneAffichee(p.getNom(), p.getMarque(), Format.prix(p.getPrix()), p));
            }
            afficherLignes(lignes, "Aucune envie pour l'instant. Touche le cœur ♡ sur une fiche produit pour la garder ici.");
        });
    }
}
