package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;

import androidx.recyclerview.widget.GridLayoutManager;

import com.example.groupe3sporteo.R;

import fr.sio.sporteo.CatalogueActivity;
import fr.sio.sporteo.FicheProduitActivity;
import fr.sio.sporteo.ProduitAdapter;
import fr.sio.sporteo.data.ClientDao;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.Etat;

/** Liste d'envies (EF-C-12) : les articles mis de côté pour y revenir plus tard, en rupture ou non. */
public class FavorisActivity extends EcranListe {

    private ProduitAdapter produits;

    /** Les envies du client, avec les mêmes cartes produit que le catalogue. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CLIENT)) {
            return;
        }
        installerListe("Mes envies", null);
        // Les mêmes cartes que dans le catalogue, donc avec la pastille « Rupture de stock ».
        produits = new ProduitAdapter(false, p -> startActivity(new Intent(this, FicheProduitActivity.class)
                .putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, p.getId())));
        int marge = (int) (10 * getResources().getDisplayMetrics().density);
        liste.setPadding(marge, 0, marge, marge);
        liste.setLayoutManager(new GridLayoutManager(this, 2));
        liste.setAdapter(produits);
    }

    /** Relit les envies à chaque retour (un produit a pu être retiré depuis la fiche). */
    @Override
    protected void onResume() {
        super.onResume();
        if (produits == null) {
            return;
        }
        chargement();
        int idClient = moi().id;
        charger(() -> ClientDao.listerFavoris(idClient), envies -> {
            produits.remplacer(envies);
            if (envies.isEmpty()) {
                Etat.vide(this, R.drawable.ic_nav_envies, "Touche le cœur sur une fiche produit pour la garder ici.",
                        "Voir le catalogue", v -> {
                            startActivity(new Intent(this, CatalogueActivity.class).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
                            finish();
                        });
            } else {
                Etat.cacher(this);
            }
        });
    }
}
