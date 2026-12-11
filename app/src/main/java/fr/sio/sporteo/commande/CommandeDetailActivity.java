package fr.sio.sporteo.commande;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

import fr.sio.sporteo.FicheProduitActivity;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.metier.Session;
import fr.sio.sporteo.model.Commande;
import fr.sio.sporteo.model.LigneCommande;
import fr.sio.sporteo.model.StatutCommande;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.Affichage;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.ui.ListeAdapter;

/**
 * Détail d'une commande, partagé par le client (suivi, EF-C-10) et le vendeur (EF-V-06).
 * Le vendeur voit en plus les boutons pour faire avancer la commande ; rien d'autre ne change.
 */
public class CommandeDetailActivity extends EcranSporteo {

    public static final String EXTRA_ID_COMMANDE = "ID_COMMANDE";

    private int idCommande;

    /** Détail d'une commande, partagé entre le client et le vendeur. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CONNECTE)) {
            return;
        }
        idCommande = getIntent().getIntExtra(EXTRA_ID_COMMANDE, -1);
        installerEcran(R.layout.activity_commande_detail, "Commande n°" + idCommande);
        recharger();
    }

    /** Relit la commande et ses articles ; refuse si l'utilisateur n'a pas le droit de la voir. */
    private void recharger() {
        charger(() -> new Object[]{CommandeDao.getCommande(idCommande), CommandeDao.listerLignes(idCommande)}, r -> {
            Commande c = (Commande) r[0];
            @SuppressWarnings("unchecked") List<LigneCommande> lignes = (List<LigneCommande>) r[1];
            if (c == null || !aLeDroitDeVoir(c)) {
                toast("Commande introuvable");
                finish();
                return;
            }
            afficher(c, lignes);
        });
    }

    /** Un client ne voit que SES commandes ; un vendeur, celles de son magasin ; la direction, toutes. */
    private boolean aLeDroitDeVoir(Commande c) {
        Utilisateur u = moi();
        if (!u.role.estEmploye()) {
            return c.idClient != null && c.idClient == u.id;
        }
        return u.role.choisitSonMagasin() || (u.idMagasin != null && u.idMagasin == c.idMagasin);
    }

    /** Statut, étapes, infos, articles et total ; le vendeur voit en plus les boutons d'action. */
    private void afficher(Commande c, List<LigneCommande> lignes) {
        boolean vendeur = Session.estEmploye();
        TextView statut = findViewById(R.id.texte_statut);
        statut.setText(c.statut.libelle);
        ListeAdapter.colorer(statut, Affichage.couleur(c.statut));
        afficherEtapes(c.statut);
        String suite = suite(c.statut, vendeur);
        TextView suivi = findViewById(R.id.texte_suivi);
        suivi.setText(suite);
        suivi.setVisibility(suite.isEmpty() ? View.GONE : View.VISIBLE);

        LinearLayout infos = findViewById(R.id.zone_infos);
        infos.removeAllViews();
        info(infos, R.drawable.ic_calendrier, "Passée le", Format.dateHeure(c.date));
        info(infos, R.drawable.ic_boutique, "Magasin", c.nomMagasin);
        info(infos, R.drawable.ic_badge, c.nomVendeur == null ? "Commande" : "Vendeur",
                c.nomVendeur == null ? "En ligne" : c.nomVendeur);
        info(infos, R.drawable.ic_carte, "Paiement", c.modePaiement == null ? "Pas encore payé"
                : CommandeDao.PAIEMENT_CB.equals(c.modePaiement) ? "Carte bancaire" : "Espèces");
        if (vendeur) {
            info(infos, R.drawable.ic_nav_compte, "Client", c.idClient == null ? "Client de passage"
                    : "N° " + Format.numeroClient(c.idClient) + " · " + c.nomClient);
        }

        // Côté vendeur, pas de montant (retour de la review), sauf pour une commande à encaisser :
        // le vendeur doit alors savoir combien demander au client.
        boolean montants = !vendeur || c.statut == StatutCommande.EN_ATTENTE;
        LinearLayout zone = findViewById(R.id.zone_lignes);
        zone.removeAllViews();
        int nbArticles = 0;
        for (LigneCommande l : lignes) {
            nbArticles += l.quantite;
            View vue = LayoutInflater.from(this).inflate(R.layout.item_ligne, zone, false);
            String detail = l.taille + " · " + l.couleur
                    + (montants ? "\n" + l.quantite + " × " + Format.prix(l.prixUnitaire) : "");
            LigneAffichee ligne = new LigneAffichee(l.nomProduit, detail,
                    montants ? Format.prix(l.total()) : "× " + l.quantite, l);
            ligne.droiteNeutre = !montants;   // une quantité, pas un prix : pas en orange
            ListeAdapter.remplir(vue, ligne.avecPhoto(l.image, l.univers, l.categorie));
            vue.setOnClickListener(v -> {
                Intent intent = new Intent(this, FicheProduitActivity.class);
                intent.putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, l.idProduit);
                startActivity(intent);
            });
            zone.addView(vue);
        }
        TextView total = findViewById(R.id.texte_total);
        TextView detailTva = findViewById(R.id.texte_detail_tva);
        if (montants) {
            total.setText(Format.prix(c.total));
            detailTva.setText("dont " + Format.prixHt(c.totalHt) + " + " + Format.prix(c.tva()) + " de TVA");
        } else {
            ((TextView) findViewById(R.id.texte_intitule_total)).setText("Articles");
            total.setText(String.valueOf(nbArticles));
            total.setTextColor(ContextCompat.getColor(this, R.color.sporteo_navy));   // un nombre, pas un prix
            detailTva.setVisibility(View.GONE);
        }

        LinearLayout actions = findViewById(R.id.zone_actions);
        actions.removeAllViews();
        if (vendeur) {
            for (StatutCommande suivant : c.statut.suivants()) {
                actions.addView(bouton(c, suivant));
            }
        }
    }

    /** Ajoute une ligne « icône · intitulé · valeur » (date, magasin, client…). */
    private void info(LinearLayout zone, int icone, String intitule, String valeur) {
        View vue = LayoutInflater.from(this).inflate(R.layout.item_info, zone, false);
        ((ImageView) vue.findViewById(R.id.image_info)).setImageResource(icone);
        ((TextView) vue.findViewById(R.id.texte_intitule)).setText(intitule);
        ((TextView) vue.findViewById(R.id.texte_valeur)).setText(valeur);
        zone.addView(vue);
    }

    /** Payée, préparée, remise : les étapes faites sont cochées, reliées par un trait. */
    private void afficherEtapes(StatutCommande s) {
        LinearLayout zone = findViewById(R.id.zone_etapes);
        zone.removeAllViews();
        zone.setVisibility(s == StatutCommande.ANNULEE ? View.GONE : View.VISIBLE);
        StatutCommande[] etapes = {StatutCommande.PAYEE, StatutCommande.PREPAREE, StatutCommande.TERMINEE};
        for (StatutCommande etape : etapes) {
            boolean faite = s.ordinal() >= etape.ordinal();
            boolean suivanteFaite = s.ordinal() > etape.ordinal();
            View vue = LayoutInflater.from(this).inflate(R.layout.item_etape, zone, false);
            ImageView image = vue.findViewById(R.id.image_etape);
            image.setImageResource(faite ? R.drawable.ic_valide : R.drawable.ic_etape_a_venir);
            image.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this,
                    faite ? R.color.sporteo_vert : R.color.sporteo_gris_desactive)));
            View trait = vue.findViewById(R.id.trait_etape);
            trait.setVisibility(etape == StatutCommande.TERMINEE ? View.GONE : View.VISIBLE);
            trait.setBackgroundColor(ContextCompat.getColor(this,
                    suivanteFaite ? R.color.sporteo_vert : R.color.sporteo_gris_ligne));
            TextView texte = vue.findViewById(R.id.texte_etape);
            texte.setText(etape.libelle);
            texte.setTextColor(ContextCompat.getColor(this, faite ? R.color.sporteo_navy : R.color.sporteo_gris_texte));
            zone.addView(vue);
        }
    }

    /** Ce qui va se passer ensuite. Le même écran sert au client (tutoiement de la charte) et au vendeur (consigne). */
    private static String suite(StatutCommande s, boolean vueVendeur) {
        switch (s) {
            case ANNULEE:
                return "Cette commande a été annulée. Les articles ont été remis en stock.";
            case PAYEE:
                return vueVendeur ? "À faire : préparer les articles." : "Prochaine étape : nos vendeurs préparent tes articles.";
            case PREPAREE:
                return vueVendeur ? "Prête : à remettre au client quand il passe." : "Tes articles t'attendent au magasin.";
            case EN_ATTENTE:
                return vueVendeur ? "À faire : encaisser le client." : "En attente du paiement.";
            default:
                return "";
        }
    }

    /** Crée le bouton qui fait passer la commande à l'étape suivante (ou qui l'annule). */
    private MaterialButton bouton(Commande c, StatutCommande suivant) {
        boolean annulation = suivant == StatutCommande.ANNULEE;
        MaterialButton b = new MaterialButton(this, null, annulation
                ? com.google.android.material.R.attr.materialButtonOutlinedStyle
                : com.google.android.material.R.attr.materialButtonStyle);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
        b.setLayoutParams(lp);
        if (annulation) {
            b.setText("Annuler la commande");
            b.setTextColor(ContextCompat.getColor(this, R.color.sporteo_orange));
            b.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sporteo_orange)));
        } else {
            b.setText("Passer à : " + suivant.libelle);
        }
        b.setOnClickListener(v -> changer(c, suivant));
        return b;
    }

    /** Passage à l'étape suivante ; pour encaisser, le vendeur choisit d'abord CB ou espèces. */
    private void changer(Commande c, StatutCommande suivant) {
        int idEmploye = moi().id;
        if (c.statut == StatutCommande.EN_ATTENTE && suivant == StatutCommande.PAYEE) {
            // Encaisser (EF-V-07) : le vendeur choisit le mode de paiement.
            String[] modes = {"Carte bancaire", "Espèces"};
            new MaterialAlertDialogBuilder(this).setTitle("Mode de paiement")
                    .setItems(modes, (d, i) -> appliquer(suivant, idEmploye,
                            i == 0 ? CommandeDao.PAIEMENT_CB : CommandeDao.PAIEMENT_ESPECES))
                    .show();
        } else if (suivant == StatutCommande.ANNULEE) {
            confirmer("Annuler la commande ?", "Les articles seront remis en stock dans le magasin.", "Annuler la commande",
                    () -> appliquer(suivant, idEmploye, null));
        } else {
            appliquer(suivant, idEmploye, null);
        }
    }

    /** Enregistre le nouveau statut en base (l'annulation remet les articles en stock). */
    private void appliquer(StatutCommande suivant, int idEmploye, String modePaiement) {
        executer(() -> {
            CommandeDao.changerStatut(idCommande, suivant, idEmploye, modePaiement);
            return null;
        }, () -> {
            toast("Commande : " + suivant.libelle);
            recharger();
        });
    }
}
