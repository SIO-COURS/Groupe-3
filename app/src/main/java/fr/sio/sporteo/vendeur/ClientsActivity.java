package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.data.ClientDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Les clients du magasin (EF-V-08) : ceux qui l'ont choisi comme magasin préféré.
 * On les retrouve d'abord par leur numéro de client, mais aussi par nom, email ou téléphone.
 * Aucun montant n'est affiché : le vendeur n'a pas à savoir ce que dépense chaque client.
 */
public class ClientsActivity extends EcranListe {

    private int numero = 0;

    /** Liste des clients du magasin, avec recherche ; un clic ouvre la fiche client. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerListe("Clients du magasin", ligne -> startActivity(new Intent(this, FicheClientActivity.class)
                .putExtra(FicheClientActivity.EXTRA_ID_CLIENT, ((ClientResume) ligne.donnee).id)));
        activerRecherche("N° client, nom, email ou téléphone", this::chercher);
        chercher();
    }

    /** Cherche par n° client, nom, email ou téléphone, seulement parmi les clients du magasin. */
    private void chercher() {
        int ici = ++numero;
        String texte = texteRecherche();
        Integer magasin = Session.magasinActif();   // null = direction : tous les magasins
        chargement();
        charger(() -> ClientDao.rechercherClients(magasin, texte), clients -> {
            if (ici != numero) {
                return;   // une recherche plus récente est en cours
            }
            List<LigneAffichee> lignes = new ArrayList<>();
            for (ClientResume c : clients) {
                LigneAffichee ligne = new LigneAffichee("Client n° " + Format.numeroClient(c.id),
                        c.nomComplet() + (c.telephone == null ? "" : " · " + c.telephone) + "\n" + c.nbCommandes
                                + " commande" + (c.nbCommandes > 1 ? "s" : "") + " ici · dernière : "
                                + Format.date(c.derniereCommande),
                        null, magasin == null ? c.magasinPrefere : null,
                        LigneAffichee.Pastille.BLEU, c).avecInitiales(c.nomComplet());
                lignes.add(ligne);
            }
            afficherLignes(lignes, R.drawable.ic_clients, texte.isEmpty()
                    ? "Aucun client n'a encore choisi ce magasin." : "Aucun client trouvé.");
        });
    }
}
