package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.sio.sporteo.CatalogueActivity;
import fr.sio.sporteo.FicheProduitActivity;
import fr.sio.sporteo.commande.CommandeDetailActivity;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.data.PanierDao;
import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.LignePanier;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.ui.EcranSporteo;
import fr.sio.sporteo.ui.Etat;
import fr.sio.sporteo.ui.LigneAffichee;
import fr.sio.sporteo.ui.ListeAdapter;
import fr.sio.sporteo.ui.Photo;
import fr.sio.sporteo.ui.Visuel;

/**
 * Panier (EF-C-08) et paiement (EF-C-09, paiement simulé).
 * Le client choisit son magasin de retrait : on lui montre tout de suite si chaque article y est
 * disponible, pour qu'il paie en confiance. La vérification définitive se fait au paiement.
 * Le bouton « + » s'arrête au stock disponible, et on ne peut pas payer tant qu'un article manque.
 */
public class PanierActivity extends EcranSporteo {

    private final List<LignePanier> lignes = new ArrayList<>();
    private final List<Rubrique> magasins = new ArrayList<>();
    private Map<Integer, Integer> stock = new HashMap<>();
    private final Adapter adapter = new Adapter();

    private TextView total;
    private TextView blocage;
    private Spinner choixMagasin;
    private View pied;
    private View boutonPayer;

    /** Écran panier : liste des articles, choix du magasin de retrait, total et paiement. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CLIENT)) {
            return;
        }
        installerEcran(R.layout.activity_panier, "Mon panier");
        total = findViewById(R.id.texte_total);
        blocage = findViewById(R.id.texte_blocage);
        choixMagasin = findViewById(R.id.choix_magasin);
        pied = findViewById(R.id.pied);
        boutonPayer = findViewById(R.id.bouton_payer);
        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        liste.setAdapter(adapter);
        boutonPayer.setOnClickListener(v -> payer());

        Etat.chargement(this);
        charger(StockDao::listerMagasins, liste2 -> {
            magasins.clear();
            magasins.addAll(liste2);
            List<String> noms = new ArrayList<>();
            int prefere = 0;
            for (int i = 0; i < liste2.size(); i++) {
                Rubrique m = liste2.get(i);
                boolean leMien = moi().idMagasinPrefere != null && m.getId() == moi().idMagasinPrefere;
                noms.add(m.getNom() + (leMien ? " (mon magasin)" : ""));
                if (leMien) {
                    prefere = i;   // on propose d'abord le magasin préféré du client
                }
            }
            choixMagasin.setAdapter(adapterChoix(noms));
            choixMagasin.setSelection(prefere);
            choixMagasin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                /** Changement de magasin de retrait : on relit la disponibilité dans ce magasin. */
                @Override
                public void onItemSelected(AdapterView<?> p, View v, int position, long id) {
                    recharger();
                }

                @Override
                public void onNothingSelected(AdapterView<?> p) {
                }
            });
            recharger();
        });
    }

    /** Relit le panier à chaque retour sur l'écran. */
    @Override
    protected void onResume() {
        super.onResume();
        if (choixMagasin != null && !magasins.isEmpty()) {
            recharger();
        }
    }

    /** L'identifiant du magasin de retrait sélectionné. */
    private Integer magasinChoisi() {
        int pos = Math.max(0, choixMagasin.getSelectedItemPosition());
        return pos < magasins.size() ? magasins.get(pos).getId() : null;
    }

    /** Relit le panier et le stock du magasin choisi (rien n'est gardé en mémoire : ENF-01). */
    private void recharger() {
        Integer magasin = magasinChoisi();
        if (magasin == null) {
            return;
        }
        int idClient = moi().id;
        charger(() -> new Object[]{PanierDao.lister(idClient), PanierDao.stockDansMagasin(idClient, magasin)}, r -> {
            @SuppressWarnings("unchecked") List<LignePanier> l = (List<LignePanier>) r[0];
            @SuppressWarnings("unchecked") Map<Integer, Integer> s = (Map<Integer, Integer>) r[1];
            lignes.clear();
            lignes.addAll(l);
            stock = s;
            adapter.notifyDataSetChanged();
            afficherTotal();
        });
    }

    /** Calcule et affiche le total TTC ; panier vide = message et bouton masqué. */
    private void afficherTotal() {
        double somme = 0;
        for (LignePanier l : lignes) {
            somme += l.total();
        }
        total.setText(Format.prix(somme));
        if (lignes.isEmpty()) {
            pied.setVisibility(View.GONE);
            Etat.vide(this, R.drawable.ic_nav_panier, "Ton panier est vide. Parcours le catalogue et ajoute tes articles préférés !",
                    "Voir le catalogue", v -> {
                        startActivity(new Intent(this, CatalogueActivity.class).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
                        finish();
                    });
            return;
        }
        Etat.cacher(this);
        pied.setVisibility(View.VISIBLE);
        String probleme = raisonBlocage();
        blocage.setVisibility(probleme == null ? View.GONE : View.VISIBLE);
        blocage.setText(probleme);
        boutonPayer.setEnabled(probleme == null);
    }

    /** Pourquoi on ne peut pas payer maintenant ; null si tout est disponible dans le magasin choisi. */
    private String raisonBlocage() {
        for (LignePanier l : lignes) {
            if (l.enRupture()) {
                return "« " + l.nomProduit + " » est en rupture de stock : retire-le du panier pour payer.";
            }
        }
        for (LignePanier l : lignes) {
            if (enStock(l) < l.quantite) {
                return "Un article manque dans ce magasin : change de magasin ou de quantité.";
            }
        }
        return null;
    }

    /** Stock de cette variante dans le magasin de retrait (0 si elle n'y est pas). */
    private int enStock(LignePanier l) {
        Integer dispo = stock.get(l.idVariante);
        return dispo == null ? 0 : dispo;
    }

    /** Bouton + ou - : modifie la quantité en base (refusé au-delà du stock), puis relit. */
    private void changerQuantite(LignePanier ligne, int quantite) {
        int idClient = moi().id;
        charger(() -> {
            PanierDao.modifierQuantite(idClient, ligne.idVariante, quantite);
            return true;
        }, ok -> recharger(), this::recharger);
    }

    /** Paiement simulé : confirmation, puis commande enregistrée en une transaction (stock retiré). */
    private void payer() {
        Integer magasin = magasinChoisi();
        if (magasin == null || lignes.isEmpty() || raisonBlocage() != null) {
            return;
        }
        String nomMagasin = magasins.get(choixMagasin.getSelectedItemPosition()).getNom();
        confirmer("Paiement simulé", "Montant : " + total.getText() + "\nRetrait : " + nomMagasin
                        + "\n\nAucune carte n'est débitée dans cette version.",
                "Payer", () -> {
                    boutonPayer.setEnabled(false);
                    int idClient = moi().id;
                    charger(() -> CommandeDao.passerCommandeClient(idClient, magasin), idCommande -> {
                        toast("Merci ! Commande n°" + idCommande + " payée");
                        Intent intent = new Intent(this, CommandeDetailActivity.class);
                        intent.putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, idCommande);
                        startActivity(intent);
                        finish();
                    }, this::recharger);   // le stock a peut-être bougé : on réaffiche la vérité
                });
    }

    // ------------------------------------------------------------------ liste

    private class Adapter extends RecyclerView.Adapter<Adapter.Vue> {

        @NonNull
        @Override
        public Vue onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Vue(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_panier, parent, false));
        }

        /** Remplit la carte d'un article : photo, taille, couleur, prix, quantité, alerte rupture. */
        @Override
        public void onBindViewHolder(@NonNull Vue v, int position) {
            LignePanier l = lignes.get(position);
            Visuel.doux(v.fond, v.image, l.univers, l.categorie, 16, l.enRupture());
            Photo.afficher(v.photo, l.image);
            v.nom.setText(l.nomProduit);
            v.variante.setText(l.taille + " · " + l.couleur + "\n" + Format.prix(l.prix) + " l'unité");
            v.quantite.setText(String.valueOf(l.quantite));
            v.total.setText(Format.prix(l.total()));
            v.total.setTextColor(ContextCompat.getColor(PanierActivity.this,
                    l.enRupture() ? R.color.sporteo_gris_texte : R.color.sporteo_orange));
            int enStock = enStock(l);
            if (l.enRupture()) {
                v.dispo.setText("Rupture de stock");
                ListeAdapter.colorer(v.dispo, LigneAffichee.Pastille.ORANGE);
            } else if (enStock >= l.quantite) {
                v.dispo.setText("Disponible dans ce magasin");
                ListeAdapter.colorer(v.dispo, LigneAffichee.Pastille.VERT);
            } else {
                v.dispo.setText(enStock == 0 ? "Indisponible dans ce magasin" : "Seulement " + enStock + " dans ce magasin");
                ListeAdapter.colorer(v.dispo, LigneAffichee.Pastille.ORANGE_PALE);
            }
            v.plus.setEnabled(l.quantite < l.stockMax);   // jamais plus que ce qui existe en stock
            v.moins.setOnClickListener(b -> changerQuantite(l, l.quantite - 1));
            v.plus.setOnClickListener(b -> changerQuantite(l, l.quantite + 1));
            v.retirer.setOnClickListener(b -> changerQuantite(l, 0));
            v.itemView.setOnClickListener(b -> {
                Intent intent = new Intent(PanierActivity.this, FicheProduitActivity.class);
                intent.putExtra(FicheProduitActivity.EXTRA_ID_PRODUIT, l.idProduit);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return lignes.size();
        }

        class Vue extends RecyclerView.ViewHolder {
            final View fond;
            final ImageView image;
            final ImageView photo;
            final TextView nom;
            final TextView variante;
            final TextView dispo;
            final TextView quantite;
            final TextView total;
            final View moins;
            final View plus;
            final View retirer;

            Vue(View v) {
                super(v);
                fond = v.findViewById(R.id.fond_visuel);
                image = v.findViewById(R.id.image_visuel);
                photo = v.findViewById(R.id.image_photo);
                nom = v.findViewById(R.id.texte_nom);
                variante = v.findViewById(R.id.texte_variante);
                dispo = v.findViewById(R.id.texte_dispo);
                quantite = v.findViewById(R.id.texte_quantite);
                total = v.findViewById(R.id.texte_total);
                moins = v.findViewById(R.id.bouton_moins);
                plus = v.findViewById(R.id.bouton_plus);
                retirer = v.findViewById(R.id.bouton_retirer);
            }
        }
    }
}
