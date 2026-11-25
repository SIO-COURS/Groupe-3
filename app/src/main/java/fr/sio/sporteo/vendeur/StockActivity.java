package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Stock du magasin en temps réel (Mission 3 : EF-V-02, EF-V-04).
 * En haut : « X produits en tension » ; filtre « en tension uniquement » ; recherche par nom.
 * Un clic sur une ligne ouvre l'ajustement (réassort, inventaire, correction).
 */
public class StockActivity extends EcranListe {

    /** true = ouvrir directement avec le filtre « en tension uniquement » coché. */
    public static final String EXTRA_TENSION = "TENSION";

    private final List<LigneStock> stock = new ArrayList<>();
    private MaterialSwitch caseTension;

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
        caseTension = haut.findViewById(R.id.case_tension);
        caseTension.setChecked(getIntent().getBooleanExtra(EXTRA_TENSION, false));
        caseTension.setOnCheckedChangeListener((b, coche) -> filtrer());
        activerRecherche("Rechercher un produit", this::filtrer);
    }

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

    /** Applique le filtre « en tension » et la recherche sur la liste déjà chargée (pas de requête). */
    private void filtrer() {
        int enTension = 0;
        int enRupture = 0;
        String texte = texteRecherche().toLowerCase(Locale.FRANCE);
        List<LigneAffichee> lignes = new ArrayList<>();
        for (LigneStock l : stock) {
            if (l.enTension()) {
                enTension++;
            }
            if (l.enRupture()) {
                enRupture++;
            }
            boolean garde = (!caseTension.isChecked() || l.enTension())
                    && (texte.isEmpty() || l.nomProduit.toLowerCase(Locale.FRANCE).contains(texte));
            if (garde) {
                lignes.add(Affichage.stock(l));
            }
        }
        ((TextView) findViewById(R.id.nombre_lignes)).setText(String.valueOf(stock.size()));
        ((TextView) findViewById(R.id.nombre_tension)).setText(String.valueOf(enTension));
        ((TextView) findViewById(R.id.nombre_rupture)).setText(String.valueOf(enRupture));
        afficherLignes(lignes, R.drawable.ic_stock, "Aucun article ne correspond.");
    }
}
