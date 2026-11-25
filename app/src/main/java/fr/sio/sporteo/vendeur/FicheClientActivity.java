package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;

import fr.sio.sporteo.commande.CommandeDetailActivity;
import fr.sio.sporteo.data.ClientDao;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Fiche d'un client vue par le vendeur (EF-V-08) : coordonnées, habitudes (nombre de commandes,
 * total dépensé, envies) et historique, pour le conseiller encore mieux.
 */
public class FicheClientActivity extends EcranListe {

    public static final String EXTRA_ID_CLIENT = "ID_CLIENT";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerListe("Fiche client", ligne -> startActivity(new Intent(this, CommandeDetailActivity.class)
                .putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, ((Commande) ligne.donnee).id)));
        int idClient = getIntent().getIntExtra(EXTRA_ID_CLIENT, -1);
        chargement();
        charger(() -> new Object[]{ClientDao.ficheClient(idClient), CommandeDao.listerCommandesClient(idClient),
                ClientDao.listerFavoris(idClient)}, r -> {
            ClientResume c = (ClientResume) r[0];
            @SuppressWarnings("unchecked") List<Commande> commandes = (List<Commande>) r[1];
            @SuppressWarnings("unchecked") List<Produit> envies = (List<Produit>) r[2];
            if (c == null) {
                toast("Client introuvable");
                finish();
                return;
            }
            View entete = LayoutInflater.from(this).inflate(R.layout.entete_client, zoneHaut, false);
            ((TextView) entete.findViewById(R.id.texte_initiales)).setText(LigneAffichee.initiales(c.nomComplet()));
            ((TextView) entete.findViewById(R.id.texte_nom)).setText(c.nomComplet());
            ((TextView) entete.findViewById(R.id.texte_coordonnees)).setText(c.email
                    + (c.codePostal == null ? "" : " · " + c.codePostal) + "\nClient depuis le " + Format.date(c.inscription));
            double panierMoyen = c.nbCommandes == 0 ? 0 : c.totalDepense / c.nbCommandes;
            ((TextView) entete.findViewById(R.id.texte_stats)).setText(c.nbCommandes + " commande"
                    + (c.nbCommandes > 1 ? "s" : "") + " · " + Format.prix(c.totalDepense) + " dépensés · panier moyen "
                    + Format.prix(panierMoyen));
            StringBuilder texteEnvies = new StringBuilder();
            for (Produit p : envies) {
                texteEnvies.append(texteEnvies.length() == 0 ? "Envies : " : ", ").append(p.getNom());
            }
            TextView vueEnvies = entete.findViewById(R.id.texte_envies);
            vueEnvies.setText(texteEnvies);
            vueEnvies.setVisibility(envies.isEmpty() ? View.GONE : View.VISIBLE);
            zoneHaut.addView(entete);

            List<LigneAffichee> lignes = new ArrayList<>();
            for (Commande commande : commandes) {
                lignes.add(Affichage.commande(commande, false));
            }
            afficherLignes(lignes, R.drawable.ic_commande, "Ce client n'a pas encore commandé.");
        });
    }
}
