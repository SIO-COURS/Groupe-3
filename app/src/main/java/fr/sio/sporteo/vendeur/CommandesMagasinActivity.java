package fr.sio.sporteo.vendeur;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import fr.sio.sporteo.commande.CommandeDetailActivity;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.model.StatutCommande;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranListe;
import fr.sio.sporteo.ui.LigneAffichee;

/**
 * Commandes du magasin (EF-V-05, EF-V-06), rangées par jour dans l'ordre chronologique
 * (les plus récentes ou les plus anciennes d'abord, au choix).
 * Pastilles de statut avec leur nombre ; « À traiter » regroupe ce qui attend le vendeur.
 * Le montant des commandes n'est pas affiché dans la liste : on travaille sur les articles.
 */
public class CommandesMagasinActivity extends EcranListe {

    private static final TimeZone PARIS = TimeZone.getTimeZone("Europe/Paris");

    /** Pastille choisie : null = toutes, sinon un statut, ou « à traiter ». */
    private enum Filtre { A_TRAITER, TOUTES, EN_ATTENTE, PAYEE, PREPAREE, TERMINEE, ANNULEE }

    private final List<Commande> commandes = new ArrayList<>();
    private Filtre filtre = Filtre.A_TRAITER;
    private boolean recentesDabord = true;
    private ChipGroup choixStatut;
    private TextView resume;
    private MaterialButton boutonOrdre;

    /** Commandes du magasin : filtres par statut, recherche, ordre chronologique et un titre par jour. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerListe("Commandes du magasin", ligne -> startActivity(new Intent(this, CommandeDetailActivity.class)
                .putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, ((Commande) ligne.donnee).id)));
        View haut = LayoutInflater.from(this).inflate(R.layout.zone_filtres_liste, zoneHaut, false);
        zoneHaut.addView(haut);
        choixStatut = haut.findViewById(R.id.choix_1);
        resume = haut.findViewById(R.id.texte_resume);
        boutonOrdre = haut.findViewById(R.id.bouton_tri);
        boutonOrdre.setVisibility(View.VISIBLE);
        boutonOrdre.setOnClickListener(v -> {
            recentesDabord = !recentesDabord;
            afficher();
        });
        activerRecherche("N° de commande ou de client, nom", this::afficher);
    }

    /** Relit les commandes à chaque retour (un statut a pu changer dans le détail). */
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter == null) {
            return;
        }
        Integer magasin = Session.magasinActif();
        if (magasin == null) {
            finish();
            return;
        }
        chargement();   // relu au retour d'un détail : le statut a pu changer
        charger(() -> CommandeDao.listerCommandesMagasin(magasin, null, true), liste -> {
            commandes.clear();
            commandes.addAll(liste);
            afficher();
        });
    }

    /** Vrai si la commande correspond au filtre choisi (« À traiter » = en attente, payée ou préparée). */
    private boolean garder(Commande c, Filtre f) {
        switch (f) {
            case TOUTES:
                return true;
            case A_TRAITER:
                return c.statut == StatutCommande.EN_ATTENTE || c.statut == StatutCommande.PAYEE
                        || c.statut == StatutCommande.PREPAREE;
            default:
                return c.statut.name().equals(f.name());
        }
    }

    /** Le texte de la puce d'un filtre. */
    private String libelle(Filtre f) {
        switch (f) {
            case A_TRAITER: return "À traiter";
            case TOUTES: return "Toutes";
            default: return StatutCommande.valueOf(f.name()).libelle;
        }
    }

    /** Filtre, recherche et ordre sur la liste déjà chargée ; un intertitre par jour. */
    private void afficher() {
        String texte = texteRecherche().toLowerCase(Locale.FRANCE);
        choixStatut.removeAllViews();
        for (Filtre f : Filtre.values()) {
            int n = 0;
            for (Commande c : commandes) {
                n += garder(c, f) ? 1 : 0;
            }
            if (n == 0 && f != filtre && f != Filtre.A_TRAITER && f != Filtre.TOUTES) {
                continue;
            }
            Chip puce = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
            puce.setId(View.generateViewId());
            puce.setText(libelle(f) + "  " + n);
            puce.setCheckable(true);
            puce.setChecked(f == filtre);
            puce.setOnClickListener(v -> {
                filtre = f;
                afficher();
            });
            choixStatut.addView(puce);
        }

        List<Commande> gardees = new ArrayList<>();
        for (Commande c : commandes) {
            String cherche = ("n°" + c.id + " " + c.id + " " + (c.idClient == null ? "" : Format.numeroClient(c.idClient)
                    + " " + c.nomClient)).toLowerCase(Locale.FRANCE);
            if (garder(c, filtre) && (texte.isEmpty() || cherche.contains(texte))) {
                gardees.add(c);
            }
        }
        if (!recentesDabord) {
            java.util.Collections.reverse(gardees);
        }
        Calendar maintenant = Calendar.getInstance(PARIS, Locale.FRANCE);
        List<LigneAffichee> lignes = new ArrayList<>();
        String jourCourant = null;
        int debutDuJour = 0;
        for (Commande c : gardees) {
            String jour = Format.jour(c.date, maintenant);
            if (!jour.equals(jourCourant)) {
                compter(lignes, debutDuJour);
                jourCourant = jour;
                debutDuJour = lignes.size();
                lignes.add(LigneAffichee.intertitre(jour, null));
            }
            lignes.add(Affichage.commande(c, true, true));
        }
        compter(lignes, debutDuJour);
        resume.setText(gardees.size() + " commande" + (gardees.size() > 1 ? "s" : ""));
        boutonOrdre.setText(recentesDabord ? "Plus récentes d'abord" : "Plus anciennes d'abord");
        afficherLignes(lignes, R.drawable.ic_commande, filtre == Filtre.A_TRAITER
                ? "Rien à traiter pour le moment." : "Aucune commande.");
    }

    /** Ajoute « 12 commandes » à droite de l'intertitre du jour qui vient de se terminer. */
    private static void compter(List<LigneAffichee> lignes, int indexIntertitre) {
        if (indexIntertitre >= lignes.size()) {
            return;
        }
        int n = lignes.size() - indexIntertitre - 1;
        LigneAffichee titre = lignes.get(indexIntertitre);
        lignes.set(indexIntertitre, LigneAffichee.intertitre(titre.titre, n + (n > 1 ? " commandes" : " commande")));
    }
}
