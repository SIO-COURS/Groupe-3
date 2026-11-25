package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.LinearLayout;
import android.widget.Spinner;

import androidx.appcompat.widget.AppCompatSpinner;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.commande.CommandeDetailActivity;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.model.StatutCommande;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Commandes du magasin (EF-V-05, EF-V-06) : de la commande passée jusqu'à la remise au client,
 * chaque étape est visible. Filtre par statut pour retrouver vite « ce qu'il reste à préparer ».
 */
public class CommandesMagasinActivity extends EcranListe {

    private Spinner choixStatut;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerListe("Commandes du magasin", ligne -> startActivity(new Intent(this, CommandeDetailActivity.class)
                .putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, ((Commande) ligne.donnee).id)));
        choixStatut = new AppCompatSpinner(this);   // AppCompat : prend le style de l'appli
        choixStatut.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (52 * getResources().getDisplayMetrics().density)));
        List<String> libelles = new ArrayList<>();
        libelles.add("Toutes les commandes");
        for (StatutCommande s : StatutCommande.values()) {
            libelles.add(s.libelle);
        }
        choixStatut.setAdapter(adapterChoix(libelles));
        zoneHaut.addView(choixStatut);
        choixStatut.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int position, long id) {
                recharger();
            }

            @Override
            public void onNothingSelected(AdapterView<?> p) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (choixStatut != null && choixStatut.getAdapter() != null) {
            recharger();   // au retour d'un détail, le statut a pu changer
        }
    }

    private void recharger() {
        Integer magasin = Session.magasinActif();
        if (magasin == null) {
            finish();
            return;
        }
        int position = choixStatut.getSelectedItemPosition();
        StatutCommande statut = position <= 0 ? null : StatutCommande.values()[position - 1];
        chargement();
        charger(() -> CommandeDao.listerCommandesMagasin(magasin, statut), commandes -> {
            List<LigneAffichee> lignes = new ArrayList<>();
            for (Commande c : commandes) {
                lignes.add(Affichage.commande(c, true));
            }
            afficherLignes(lignes, R.drawable.ic_commande, "Aucune commande.");
        });
    }
}
