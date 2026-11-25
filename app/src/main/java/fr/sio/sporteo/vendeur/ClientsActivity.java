package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.data.ClientDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/** Retrouver un client par son nom ou son email (EF-V-08), puis ouvrir sa fiche. */
public class ClientsActivity extends EcranListe {

    private int numero = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerListe("Clients", ligne -> startActivity(new Intent(this, FicheClientActivity.class)
                .putExtra(FicheClientActivity.EXTRA_ID_CLIENT, ((ClientResume) ligne.donnee).id)));
        activerRecherche("Nom, prénom ou email", this::chercher);
        chercher();
    }

    private void chercher() {
        int ici = ++numero;
        String texte = texteRecherche();
        chargement();
        charger(() -> ClientDao.rechercherClients(texte), clients -> {
            if (ici != numero) {
                return;   // une recherche plus récente est en cours
            }
            List<LigneAffichee> lignes = new ArrayList<>();
            for (ClientResume c : clients) {
                lignes.add(new LigneAffichee(c.nomComplet(), c.email + "\n" + c.nbCommandes + " commande"
                        + (c.nbCommandes > 1 ? "s" : "") + " · dernière : " + Format.date(c.derniereCommande),
                        Format.prix(c.totalDepense), c).avecInitiales(c.nomComplet()));
            }
            afficherLignes(lignes, R.drawable.ic_clients, "Aucun client trouvé.");
        });
    }
}
