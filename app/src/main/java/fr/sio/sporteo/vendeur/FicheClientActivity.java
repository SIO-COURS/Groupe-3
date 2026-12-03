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
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.ClientResume;
import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Fiche d'un client vue par le vendeur (EF-V-08) : numéro, coordonnées, envies et achats DANS CE MAGASIN,
 * pour le conseiller encore mieux. Sans montant : le prix de chaque commande n'apparaît pas ici.
 * Un vendeur ne peut ouvrir que la fiche d'un client de son magasin.
 */
public class FicheClientActivity extends EcranListe {

    public static final String EXTRA_ID_CLIENT = "ID_CLIENT";

    /** Fiche d'un client du magasin : coordonnées, habitudes d'achat et historique des commandes. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerListe("Fiche client", ligne -> startActivity(new Intent(this, CommandeDetailActivity.class)
                .putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, ((Commande) ligne.donnee).id)));
        int idClient = getIntent().getIntExtra(EXTRA_ID_CLIENT, -1);
        Integer magasin = Session.magasinActif();
        chargement();
        charger(() -> new Object[]{ClientDao.ficheClient(idClient, magasin),
                CommandeDao.listerCommandesClient(idClient, magasin), ClientDao.listerFavoris(idClient)}, r -> {
            ClientResume c = (ClientResume) r[0];
            @SuppressWarnings("unchecked") List<Commande> commandes = (List<Commande>) r[1];
            @SuppressWarnings("unchecked") List<Produit> envies = (List<Produit>) r[2];
            if (c == null) {
                toast("Ce client n'est pas rattaché à ton magasin");
                finish();
                return;
            }
            changerTitre("Client n° " + Format.numeroClient(c.id));
            View entete = LayoutInflater.from(this).inflate(R.layout.entete_client, zoneHaut, false);
            ((TextView) entete.findViewById(R.id.texte_initiales)).setText(LigneAffichee.initiales(c.nomComplet()));
            ((TextView) entete.findViewById(R.id.texte_nom)).setText(c.nomComplet());
            StringBuilder coordonnees = new StringBuilder(c.email);
            if (c.telephone != null) {
                coordonnees.append("\nTél. ").append(c.telephone);
            }
            if (c.adresse != null || c.ville != null) {
                coordonnees.append('\n').append(c.adresse == null ? "" : c.adresse + ", ")
                        .append(c.codePostal == null ? "" : c.codePostal + " ").append(c.ville == null ? "" : c.ville);
            }
            coordonnees.append("\nClient depuis le ").append(Format.date(c.inscription));
            if (c.magasinPrefere != null) {
                coordonnees.append(" · ").append(c.magasinPrefere);
            }
            ((TextView) entete.findViewById(R.id.texte_coordonnees)).setText(coordonnees);
            ((TextView) entete.findViewById(R.id.texte_stats)).setText(c.nbCommandes + " commande"
                    + (c.nbCommandes > 1 ? "s" : "") + (magasin == null ? "" : " dans ce magasin")
                    + " · dernière le " + Format.date(c.derniereCommande));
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
                lignes.add(Affichage.commande(commande, true, false, false));
            }
            afficherLignes(lignes, R.drawable.ic_commande, "Ce client n'a pas encore acheté dans ce magasin.");
        });
    }
}
