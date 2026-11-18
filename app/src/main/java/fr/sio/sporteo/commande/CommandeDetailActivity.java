package fr.sio.sporteo.commande;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;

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

/**
 * Détail d'une commande, partagé par le client (suivi, EF-C-10) et le vendeur (EF-V-06).
 * Le vendeur voit en plus les boutons pour faire avancer la commande ; rien d'autre ne change.
 */
public class CommandeDetailActivity extends EcranSporteo {

    public static final String EXTRA_ID_COMMANDE = "ID_COMMANDE";

    private int idCommande;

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

    private void afficher(Commande c, List<LigneCommande> lignes) {
        TextView statut = findViewById(R.id.texte_statut);
        statut.setText(c.statut.libelle);
        int couleur;
        switch (Affichage.couleur(c.statut)) {
            case ORANGE: couleur = R.color.sporteo_orange; break;
            case BLEU: couleur = R.color.sporteo_bleu; break;
            case TURQUOISE: couleur = R.color.sporteo_turquoise; break;
            case NAVY: couleur = R.color.sporteo_navy; break;
            default: couleur = R.color.sporteo_gris_texte; break;
        }
        statut.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, couleur)));
        statut.setTextColor(ContextCompat.getColor(this, R.color.white));

        StringBuilder infos = new StringBuilder();
        infos.append("Passée le ").append(Format.dateHeure(c.date)).append('\n');
        infos.append("Magasin : ").append(c.nomMagasin).append('\n');
        infos.append(c.nomVendeur == null ? "Commandée en ligne" : "Vendeur : " + c.nomVendeur).append('\n');
        infos.append("Paiement : ").append(c.modePaiement == null ? "pas encore payé"
                : CommandeDao.PAIEMENT_CB.equals(c.modePaiement) ? "carte bancaire (simulé)" : "espèces");
        if (moi().role.estEmploye()) {
            infos.append('\n').append("Client : ").append(c.nomClient == null ? "client de passage" : c.nomClient);
        }
        ((TextView) findViewById(R.id.texte_infos)).setText(infos);
        ((TextView) findViewById(R.id.texte_suivi)).setText(suivi(c.statut, Session.estEmploye()));

        LinearLayout zone = findViewById(R.id.zone_lignes);
        zone.removeAllViews();
        for (LigneCommande l : lignes) {
            View vue = LayoutInflater.from(this).inflate(R.layout.item_ligne, zone, false);
            ((TextView) vue.findViewById(R.id.texte_titre)).setText(l.nomProduit);
            ((TextView) vue.findViewById(R.id.texte_sous_titre)).setText(l.taille + " · " + l.couleur + " · "
                    + l.quantite + " × " + Format.prix(l.prixUnitaire));
            ((TextView) vue.findViewById(R.id.texte_droite)).setText(Format.prix(l.total()));
            vue.findViewById(R.id.texte_pastille).setVisibility(View.GONE);
            vue.setOnClickListener(v -> {
                Intent intent = new Intent(this, FicheProduitActivity.class);
                intent.putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, l.idProduit);
                startActivity(intent);
            });
            zone.addView(vue);
        }
        ((TextView) findViewById(R.id.texte_total)).setText(Format.prix(c.total));

        LinearLayout actions = findViewById(R.id.zone_actions);
        actions.removeAllViews();
        if (Session.estEmploye()) {
            for (StatutCommande suivant : c.statut.suivants()) {
                actions.addView(bouton(c, suivant));
            }
        }
    }

    /** Les étapes, cochées au fur et à mesure : « ✓ Payée  ✓ Préparée  ○ Remise au client ». */
    private static String suivi(StatutCommande s, boolean vueVendeur) {
        if (s == StatutCommande.ANNULEE) {
            return "Cette commande a été annulée. Les articles ont été remis en stock.";
        }
        StatutCommande[] etapes = {StatutCommande.PAYEE, StatutCommande.PREPAREE, StatutCommande.TERMINEE};
        StringBuilder texte = new StringBuilder();
        for (StatutCommande etape : etapes) {
            boolean faite = s.ordinal() >= etape.ordinal();
            texte.append(faite ? "✓ " : "○ ").append(etape.libelle).append('\n');
        }
        // Le même écran sert au client (tutoiement de la charte) et au vendeur (consigne de travail).
        if (s == StatutCommande.PAYEE) {
            texte.append(vueVendeur ? "À faire : préparer les articles." : "Prochaine étape : nos vendeurs préparent tes articles.");
        } else if (s == StatutCommande.PREPAREE) {
            texte.append(vueVendeur ? "Prête : à remettre au client quand il passe." : "Tes articles t'attendent au magasin.");
        } else if (s == StatutCommande.EN_ATTENTE) {
            texte.append(vueVendeur ? "À faire : encaisser le client." : "En attente du paiement.");
        }
        return texte.toString().trim();
    }

    private MaterialButton bouton(Commande c, StatutCommande suivant) {
        boolean annulation = suivant == StatutCommande.ANNULEE;
        MaterialButton b = new MaterialButton(this, null, annulation
                ? com.google.android.material.R.attr.materialButtonOutlinedStyle
                : com.google.android.material.R.attr.materialButtonStyle);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
        b.setLayoutParams(lp);
        b.setCornerRadius((int) (12 * getResources().getDisplayMetrics().density));
        if (annulation) {
            b.setText("Annuler la commande");
            b.setTextColor(ContextCompat.getColor(this, R.color.sporteo_orange));
            b.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sporteo_orange)));
        } else {
            b.setText("Passer à : " + suivant.libelle);
            b.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sporteo_orange)));
        }
        b.setOnClickListener(v -> changer(c, suivant));
        return b;
    }

    private void changer(Commande c, StatutCommande suivant) {
        int idEmploye = moi().id;
        if (c.statut == StatutCommande.EN_ATTENTE && suivant == StatutCommande.PAYEE) {
            // Encaisser (EF-V-07) : le vendeur choisit le mode de paiement.
            String[] modes = {"Carte bancaire", "Espèces"};
            new AlertDialog.Builder(this).setTitle("Mode de paiement")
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
