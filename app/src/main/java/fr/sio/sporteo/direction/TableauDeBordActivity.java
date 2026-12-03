package fr.sio.sporteo.direction;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.data.TableauDeBordDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.Indicateurs;
import fr.sio.sporteo.model.LigneStock;
import fr.sio.sporteo.model.Periode;
import fr.sio.sporteo.model.Point;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.model.Utilisateur;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.graphique.AnneauView;
import fr.sio.sporteo.ui.graphique.BarresView;
import fr.sio.sporteo.ui.graphique.CourbeView;
import fr.sio.sporteo.ui.graphique.Palette;

/**
 * Tableau de bord (EF-D-01 à EF-D-08, EF-V-10) : « en un regard, comprendre comment se porte l'entreprise ».
 *  - Direction : tous les magasins, ou un seul au choix, + comparaison des magasins.
 *  - Responsable : uniquement son magasin.
 * Chaque indicateur est comparé à la période précédente arrêtée au même moment
 * (ex. du 1er au 2 décembre contre du 1er au 2 novembre) : voir Periode.precedent.
 */
public class TableauDeBordActivity extends EcranSporteo {

    private static final TimeZone PARIS = TimeZone.getTimeZone("Europe/Paris");

    private final List<Rubrique> magasins = new ArrayList<>();
    private Periode periode = Periode.MOIS;
    private Integer magasinFiltre;      // null = tous les magasins
    private boolean direction;
    private int numero = 0;

    /** Pilotage : choix de la période et, pour la direction, du magasin ; puis calcul des indicateurs. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.TABLEAU_DE_BORD)) {
            return;
        }
        installerEcran(R.layout.activity_tableau_de_bord, "Pilotage");
        Utilisateur u = moi();
        direction = u.role.choisitSonMagasin();
        magasinFiltre = direction ? null : u.idMagasin;
        findViewById(R.id.carte_magasins).setVisibility(direction ? View.VISIBLE : View.GONE);

        ChipGroup choix = findViewById(R.id.choix_periode);
        for (Periode p : Periode.values()) {
            Chip chip = new Chip(this, null, com.google.android.material.R.attr.chipStyle);
            chip.setText(p.libelle);
            chip.setCheckable(true);
            chip.setChecked(p == periode);
            chip.setOnClickListener(v -> {
                periode = p;
                recharger();
            });
            choix.addView(chip);
        }
        if (direction) {
            installerChoixMagasin();
        }
        recharger();
    }

    /** Liste déroulante « Tous les magasins / Paris / Lyon », réservée à la direction. */
    private void installerChoixMagasin() {
        Spinner choix = findViewById(R.id.choix_magasin);
        choix.setVisibility(View.VISIBLE);
        charger(StockDao::listerMagasins, liste -> {
            magasins.clear();
            magasins.addAll(liste);
            List<String> noms = new ArrayList<>();
            noms.add("Tous les magasins");
            for (Rubrique m : liste) {
                noms.add(m.getNom());
            }
            choix.setAdapter(adapterChoix(noms));
            choix.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                /** Nouveau magasin choisi : on recalcule seulement s'il a vraiment changé. */
                @Override
                public void onItemSelected(AdapterView<?> p, View v, int position, long id) {
                    Integer avant = magasinFiltre;
                    magasinFiltre = position == 0 ? null : magasins.get(position - 1).getId();
                    if (avant == null ? magasinFiltre != null : !avant.equals(magasinFiltre)) {
                        recharger();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> p) {
                }
            });
        });
    }

    /** Toutes les requêtes de l'écran, en une fois, en arrière-plan. */
    private void recharger() {
        int ici = ++numero;
        Calendar maintenant = Calendar.getInstance(PARIS, Locale.FRANCE);
        Periode p = periode;
        Integer magasin = magasinFiltre;
        TextView message = findViewById(R.id.message);
        message.setVisibility(View.VISIBLE);
        message.setText("Calcul des indicateurs…");
        ((TextView) findViewById(R.id.texte_contexte)).setText((direction ? "Vue direction" : "Vue responsable")
                + " · " + p.libelle + "\nÉvolution " + p.comparaison());
        charger(() -> {
            Periode.Intervalle courant = p.intervalle(maintenant);
            Periode.Intervalle avant = p.precedent(maintenant);
            return new Object[]{
                    TableauDeBordDao.indicateurs(courant, magasin),
                    TableauDeBordDao.indicateurs(avant, magasin),
                    TableauDeBordDao.evolution(p, maintenant, magasin),
                    TableauDeBordDao.parUnivers(courant, magasin),
                    TableauDeBordDao.meilleuresVentes(courant, magasin, 6),
                    TableauDeBordDao.produitsSansVente(courant, magasin, 5),
                    direction ? TableauDeBordDao.parMagasin(courant) : new ArrayList<Point>(),
                    StockDao.listerEnTension(magasin),
                    StockDao.listerMagasins()};
        }, r -> {
            if (ici != numero) {
                return;   // l'utilisateur a changé de période entre-temps
            }
            message.setVisibility(View.GONE);
            afficher(r);
        });
    }

    /** Affiche tout le tableau de bord à partir des résultats des requêtes (indicateurs, graphiques). */
    @SuppressWarnings("unchecked")
    private void afficher(Object[] r) {
        if (magasins.isEmpty()) {
            magasins.addAll((List<Rubrique>) r[8]);
        }
        Indicateurs ind = (Indicateurs) r[0];
        Indicateurs avant = (Indicateurs) r[1];
        afficherKpi(ind, avant);

        ((CourbeView) findViewById(R.id.graphique_evolution)).afficher((List<Point>) r[2]);

        List<Point> univers = (List<Point>) r[3];
        ((AnneauView) findViewById(R.id.graphique_univers)).afficher(univers);
        ((TextView) findViewById(R.id.legende_univers)).setText(legende(univers));
        ((BarresView) findViewById(R.id.graphique_marge)).afficher(univers, true, false, Format::montantRond);

        List<Point> top = (List<Point>) r[4];
        ((BarresView) findViewById(R.id.graphique_top)).afficher(top, false, true, v -> String.valueOf((long) v));
        List<String> dort = (List<String>) r[5];
        ((TextView) findViewById(R.id.texte_dort)).setText(dort.isEmpty() ? "Tous les produits se sont vendus sur la période."
                : "À relancer, aucune vente sur la période : " + String.join(", ", dort));
        if (top.isEmpty()) {
            ((TextView) findViewById(R.id.texte_dort)).setText("Aucune vente sur la période.");
        }

        ((BarresView) findViewById(R.id.graphique_magasins)).afficher((List<Point>) r[6], true, false, Format::montantRond);

        List<LigneStock> tension = (List<LigneStock>) r[7];
        StringBuilder stocks = new StringBuilder();
        int max = Math.min(tension.size(), 8);
        for (int i = 0; i < max; i++) {
            LigneStock l = tension.get(i);
            stocks.append(l.enRupture() ? "● Rupture : " : "● Plus que " + l.quantite + " : ")
                    .append(l.nomProduit).append(" · ").append(l.taille).append(" · ").append(l.couleur)
                    .append(magasinFiltre == null ? " – " + nomMagasin(l.idMagasin) : "").append('\n');
        }
        if (tension.size() > max) {
            stocks.append("… et ").append(tension.size() - max).append(" autres.");
        }
        ((TextView) findViewById(R.id.texte_stocks)).setText(tension.isEmpty()
                ? "Aucun produit en tension : bravo !" : tension.size() + " produit" + (tension.size() > 1 ? "s" : "") + " en tension\n\n" + stocks.toString().trim());
    }

    /** Le nom d'un magasin à partir de son identifiant. */
    private String nomMagasin(int id) {
        for (Rubrique m : magasins) {
            if (m.getId() == id) {
                return m.getNom();
            }
        }
        return "magasin " + id;
    }

    /** « ■ Running 29 % » avec le carré de la même couleur que la part de l'anneau. */
    private CharSequence legende(List<Point> univers) {
        double total = 0;
        for (Point p : univers) {
            total += p.valeur;
        }
        SpannableStringBuilder texte = new SpannableStringBuilder();
        if (univers.isEmpty()) {
            return "Aucune vente sur la période.";
        }
        for (int i = 0; i < univers.size(); i++) {
            int debut = texte.length();
            texte.append("■ ");
            texte.setSpan(new ForegroundColorSpan(Palette.serie(i)), debut, debut + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            texte.append(univers.get(i).libelle).append("  ")
                    .append(String.format(Locale.FRANCE, "%.0f %%", total == 0 ? 0 : 100 * univers.get(i).valeur / total))
                    .append('\n');
        }
        return texte;
    }

    /** Les cartes d'indicateurs (CA HT, panier moyen, commandes…), deux par ligne, avec leur évolution. */
    private void afficherKpi(Indicateurs ind, Indicateurs avant) {
        LinearLayout zone = findViewById(R.id.zone_kpi);
        zone.removeAllViews();
        LinearLayout ligne = null;
        String[][] cartes = {
                {"Chiffre d'affaires HT", Format.montantRond(ind.chiffreAffaires), Format.evolution(avant.chiffreAffaires, ind.chiffreAffaires)},
                {"Panier moyen HT", Format.montantRond(ind.panierMoyen()), Format.evolution(avant.panierMoyen(), ind.panierMoyen())},
                {"Commandes", String.valueOf(ind.nbCommandes), Format.evolution(avant.nbCommandes, ind.nbCommandes)},
                {"Taux de rupture", Format.pourcent(ind.tauxRupture), "aujourd'hui"},
                {"Marge HT", Format.montantRond(ind.marge), Format.pourcent(ind.tauxMarge()) + " du CA"},
                {"Clients actifs", String.valueOf(ind.clientsActifs), Format.evolution(avant.clientsActifs, ind.clientsActifs)},
                {"Clients fidèles", String.valueOf(ind.clientsFideles), "déjà venus"},
                {"Nouveaux clients", String.valueOf(ind.nouveauxClients), Format.evolution(avant.nouveauxClients, ind.nouveauxClients)},
        };
        int[] icones = {R.drawable.ic_euro, R.drawable.ic_nav_panier, R.drawable.ic_commande, R.drawable.ic_rupture,
                R.drawable.ic_tendance, R.drawable.ic_clients, R.drawable.ic_fidele, R.drawable.ic_nouveau_client};
        int[] couleurs = {R.color.sporteo_bleu, R.color.univers_cyclisme_1, R.color.sporteo_navy, R.color.sporteo_orange};
        int[] fonds = {R.color.sporteo_bleu_pale, R.color.sporteo_turquoise_pale, R.color.sporteo_navy_pale,
                R.color.sporteo_orange_pale};
        for (int i = 0; i < cartes.length; i++) {
            if (i % 2 == 0) {
                ligne = new LinearLayout(this);
                ligne.setOrientation(LinearLayout.HORIZONTAL);
                ligne.setClipChildren(false);
                zone.addView(ligne);
            }
            View carte = LayoutInflater.from(this).inflate(R.layout.carte_kpi, ligne, false);
            ImageView icone = carte.findViewById(R.id.image_icone);
            icone.setImageResource(icones[i]);
            icone.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, couleurs[i % couleurs.length])));
            icone.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, fonds[i % fonds.length])));
            ((TextView) carte.findViewById(R.id.texte_libelle)).setText(cartes[i][0]);
            ((TextView) carte.findViewById(R.id.texte_valeur)).setText(cartes[i][1]);
            TextView evolution = carte.findViewById(R.id.texte_evolution);
            evolution.setText(cartes[i][2]);
            // Vert si ça monte, orange si ça baisse, gris si ce n'est pas une évolution
            int couleur = cartes[i][2].startsWith("+") ? R.color.sporteo_vert
                    : cartes[i][2].startsWith("-") ? R.color.sporteo_orange : R.color.sporteo_gris_texte;
            evolution.setTextColor(ContextCompat.getColor(this, couleur));
            int fond = cartes[i][2].startsWith("+") ? R.color.sporteo_vert_pale
                    : cartes[i][2].startsWith("-") ? R.color.sporteo_orange_pale : R.color.sporteo_fond;
            evolution.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, fond)));
            ligne.addView(carte);
        }
    }
}
