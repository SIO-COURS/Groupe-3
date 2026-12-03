package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.commande.CommandeDetailActivity;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/** Historique d'achats (EF-C-11) et suivi du statut de chaque commande (EF-C-10). */
public class MesCommandesActivity extends EcranListe {

    /** Historique des commandes du client ; un clic ouvre le détail. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CLIENT)) {
            return;
        }
        installerListe("Mes commandes", ligne -> {
            Intent intent = new Intent(this, CommandeDetailActivity.class);
            intent.putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, ((Commande) ligne.donnee).id);
            startActivity(intent);
        });
    }

    /** Relit les commandes à chaque retour (le statut a pu changer côté vendeur). */
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter == null) {
            return;
        }
        chargement();
        int idClient = moi().id;
        charger(() -> CommandeDao.listerCommandesClient(idClient), commandes -> {
            List<LigneAffichee> lignes = new ArrayList<>();
            for (Commande c : commandes) {
                lignes.add(Affichage.commande(c, false));
            }
            afficherLignes(lignes, R.drawable.ic_commande, "Tu n'as pas encore passé de commande.");
        });
    }
}
