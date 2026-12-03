package fr.sio.sporteo.vendeur;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.example.groupe3sporteo.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.model.MouvementStock;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.ui.ListeAdapter;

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

    /** Ajuster une ligne de stock : réassort, inventaire ou correction, avec son historique. */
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

    /** Le type de mouvement coché : réassort, inventaire ou correction. */
    private StockDao.TypeAjustement type() {
        int id = choixType.getCheckedRadioButtonId();
        if (id == R.id.type_inventaire) {
            return StockDao.TypeAjustement.INVENTAIRE;
        }
        return id == R.id.type_ajustement ? StockDao.TypeAjustement.AJUSTEMENT : StockDao.TypeAjustement.REASSORT;
    }

    /** Le texte d'aide du champ change selon le type choisi, pour éviter les erreurs de saisie. */
    private void majIndice() {
        TextInputLayout zone = findViewById(R.id.zone_valeur);
        switch (type()) {
            case REASSORT:
                zone.setHint("Nombre d'articles reçus");
                break;
            case INVENTAIRE:
                zone.setHint("Quantité comptée en rayon");
                break;
            default:
                zone.setHint("Variation : -2 ou +1 par exemple");
                break;
        }
    }

    /** Relit la ligne de stock et son historique en base. */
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
                    ((TextView) findViewById(R.id.texte_quantite)).setText(String.valueOf(ligne.quantite));
                    TextView seuil = findViewById(R.id.texte_seuil);
                    seuil.setText((ligne.enRupture() ? "Rupture" : ligne.enTension() ? "Bientôt en rupture" : "Stock correct")
                            + " · seuil " + ligne.seuilAlerte);
                    ListeAdapter.colorer(seuil, ligne.enRupture() ? LigneAffichee.Pastille.ORANGE
                            : ligne.enTension() ? LigneAffichee.Pastille.ORANGE_PALE : LigneAffichee.Pastille.VERT);
                    afficherHistorique(mouvements);
                });
    }

    /** Affiche les derniers mouvements (qui, quand, combien). */
    private void afficherHistorique(List<MouvementStock> mouvements) {
        LinearLayout zone = findViewById(R.id.zone_historique);
        zone.removeAllViews();
        if (mouvements.isEmpty()) {
            ajouterLigne(zone, new LigneAffichee("Aucun mouvement", "L'historique se remplira ici.", null, null)
                    .avecIcone(R.drawable.ic_horloge, R.color.sporteo_gris_texte, R.color.sporteo_gris_ligne));
        }
        for (MouvementStock m : mouvements) {
            boolean entree = m.quantite > 0;
            String type = m.type.charAt(0) + m.type.substring(1).toLowerCase();
            LigneAffichee l = new LigneAffichee(type, Format.dateHeure(m.date) + "\n"
                    + (m.employe == null ? "Automatique" : m.employe) + (m.commentaire == null ? "" : "\n" + m.commentaire),
                    (entree ? "+" : "") + m.quantite, m);
            l.droiteNeutre = entree;
            ajouterLigne(zone, entree
                    ? l.avecIcone(R.drawable.ic_plus, R.color.univers_randonnee_1, R.color.sporteo_vert_pale)
                    : l.avecIcone(R.drawable.ic_moins, R.color.sporteo_orange, R.color.sporteo_orange_pale));
        }
    }

    /** Ajoute une ligne d'historique à l'écran. */
    private void ajouterLigne(LinearLayout zone, LigneAffichee l) {
        View vue = LayoutInflater.from(this).inflate(R.layout.item_ligne, zone, false);
        ListeAdapter.remplir(vue, l);
        vue.setClickable(false);
        zone.addView(vue);
    }

    /** Contrôle la saisie puis enregistre le mouvement en une transaction (stock + historique). */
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
        EditText champ = champ("Seuil", InputType.TYPE_CLASS_NUMBER, String.valueOf(ligne.seuilAlerte));
        new MaterialAlertDialogBuilder(this).setTitle("Seuil d'alerte")
                .setMessage("Une alerte s'affiche quand il reste ce nombre d'articles ou moins.")
                .setView(dansUneFenetre(champ))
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
