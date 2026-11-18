package fr.sio.sporteo.vendeur;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.groupe3sporteo.R;

import java.util.List;

import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.model.MouvementStock;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Ajuster le stock d'une variante (Mission 3 : EF-V-03) avec 3 types de mouvement :
 *  - Réassort : + n (livraison) ;
 *  - Inventaire : on saisit la quantité COMPTÉE, le mouvement = compté - actuel ;
 *  - Correction : + ou - n avec commentaire obligatoire (casse, vol…).
 * Chaque validation = une transaction (stock + historique). Retirer plus que le stock est refusé.
 */
public class AjustementStockActivity extends EcranSporteo {

    public static final String EXTRA_MAGASIN = "ID_MAGASIN";
    public static final String EXTRA_VARIANTE = "ID_VARIANTE";

    private int idMagasin;
    private int idVariante;
    private LigneStock ligne;
    private RadioGroup choixType;
    private EditText valeur;
    private EditText commentaire;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.EMPLOYE)) {
            return;
        }
        installerEcran(R.layout.activity_ajustement_stock, "Ajuster le stock");
        idMagasin = getIntent().getIntExtra(EXTRA_MAGASIN, -1);
        idVariante = getIntent().getIntExtra(EXTRA_VARIANTE, -1);
        // Un vendeur ne modifie que SON magasin (la direction peut tout consulter).
        if (!moi().role.choisitSonMagasin() && (moi().idMagasin == null || moi().idMagasin != idMagasin)) {
            toast("Tu ne peux modifier que le stock de ton magasin");
            finish();
            return;
        }
        choixType = findViewById(R.id.choix_type);
        valeur = findViewById(R.id.champ_valeur);
        commentaire = findViewById(R.id.champ_commentaire);
        choixType.setOnCheckedChangeListener((g, id) -> majIndice());
        majIndice();
        findViewById(R.id.bouton_valider).setOnClickListener(v -> valider());
        View boutonSeuil = findViewById(R.id.bouton_seuil);
        boutonSeuil.setVisibility(moi().role.peutGererCatalogue() ? View.VISIBLE : View.GONE);
        boutonSeuil.setOnClickListener(v -> modifierSeuil());
        recharger();
    }

    private StockDao.TypeAjustement type() {
        int id = choixType.getCheckedRadioButtonId();
        if (id == R.id.type_inventaire) {
            return StockDao.TypeAjustement.INVENTAIRE;
        }
        return id == R.id.type_ajustement ? StockDao.TypeAjustement.AJUSTEMENT : StockDao.TypeAjustement.REASSORT;
    }

    /** Le texte d'aide du champ change selon le type choisi, pour éviter les erreurs de saisie. */
    private void majIndice() {
        switch (type()) {
            case REASSORT:
                valeur.setHint("Nombre d'articles reçus (ex. 5)");
                break;
            case INVENTAIRE:
                valeur.setHint("Quantité comptée en rayon (ex. 3)");
                break;
            default:
                valeur.setHint("Variation : -2 pour 2 articles en moins, +1 pour 1 en plus");
                break;
        }
    }

    private void recharger() {
        charger(() -> new Object[]{StockDao.getLigne(idMagasin, idVariante), StockDao.historique(idMagasin, idVariante)},
                r -> {
                    ligne = (LigneStock) r[0];
                    @SuppressWarnings("unchecked") List<MouvementStock> mouvements = (List<MouvementStock>) r[1];
                    if (ligne == null) {
                        toast("Ligne de stock introuvable");
                        finish();
                        return;
                    }
                    ((TextView) findViewById(R.id.texte_nom)).setText(ligne.nomProduit);
                    ((TextView) findViewById(R.id.texte_variante)).setText(ligne.taille + " · " + ligne.couleur);
                    ((TextView) findViewById(R.id.texte_quantite)).setText(ligne.quantite + " en stock");
                    ((TextView) findViewById(R.id.texte_seuil)).setText("Seuil d'alerte : " + ligne.seuilAlerte
                            + (ligne.enRupture() ? " · RUPTURE" : ligne.enTension() ? " · bientôt en rupture" : ""));
                    afficherHistorique(mouvements);
                });
    }

    private void afficherHistorique(List<MouvementStock> mouvements) {
        LinearLayout zone = findViewById(R.id.zone_historique);
        zone.removeAllViews();
        if (mouvements.isEmpty()) {
            zone.addView(texte("Aucun mouvement enregistré."));
        }
        for (MouvementStock m : mouvements) {
            String quand = Format.dateHeure(m.date);
            String qui = m.employe == null ? "automatique" : m.employe;
            String note = m.commentaire == null ? "" : " — " + m.commentaire;
            zone.addView(texte(quand + " · " + m.type.toLowerCase() + " " + (m.quantite > 0 ? "+" : "")
                    + m.quantite + " · " + qui + note));
        }
    }

    private TextView texte(String contenu) {
        TextView t = new TextView(this);
        t.setText(contenu);
        t.setTextAppearance(R.style.Sporteo_Texte_Secondaire);
        t.setPadding(0, 6, 0, 6);
        return t;
    }

    private void valider() {
        int nombre;
        try {
            nombre = Integer.parseInt(valeur.getText().toString().trim().replace("+", ""));
        } catch (NumberFormatException e) {
            toast("Saisis un nombre entier");
            return;
        }
        StockDao.TypeAjustement t = type();
        String note = commentaire.getText().toString();
        int idEmploye = moi().id;
        findViewById(R.id.bouton_valider).setEnabled(false);
        charger(() -> StockDao.ajuster(idMagasin, idVariante, idEmploye, t, nombre, note), nouvelle -> {
            findViewById(R.id.bouton_valider).setEnabled(true);
            valeur.setText("");
            commentaire.setText("");
            toast("Stock mis à jour : " + nouvelle + " en stock");
            recharger();
        }, () -> findViewById(R.id.bouton_valider).setEnabled(true));
    }

    /** Seuil d'alerte : réservé au responsable et à la direction (EF-T-04). */
    private void modifierSeuil() {
        if (ligne == null) {
            return;
        }
        EditText champ = new EditText(this);
        champ.setInputType(InputType.TYPE_CLASS_NUMBER);
        champ.setText(String.valueOf(ligne.seuilAlerte));
        new AlertDialog.Builder(this).setTitle("Seuil d'alerte")
                .setMessage("Une alerte s'affiche quand il reste ce nombre d'articles ou moins.")
                .setView(champ)
                .setPositiveButton("Enregistrer", (d, w) -> {
                    int seuil;
                    try {
                        seuil = Integer.parseInt(champ.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        toast("Saisis un nombre entier");
                        return;
                    }
                    executer(() -> {
                        StockDao.modifierSeuil(idMagasin, idVariante, seuil);
                        return null;
                    }, this::recharger);
                })
                .setNegativeButton("Annuler", null).show();
    }
}
