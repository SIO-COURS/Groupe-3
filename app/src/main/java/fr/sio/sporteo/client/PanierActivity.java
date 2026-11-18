package fr.sio.sporteo.client;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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

import fr.sio.sporteo.FicheProduitActivity;
import fr.sio.sporteo.commande.CommandeDetailActivity;
import fr.sio.sporteo.data.CommandeDao;
import fr.sio.sporteo.data.PanierDao;
import fr.sio.sporteo.data.StockDao;
import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.LignePanier;
import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.ui.EcranSporteo;

/**
 * Panier (EF-C-08) et paiement (EF-C-09, paiement simulé).
 * Le client choisit son magasin de retrait : on lui montre tout de suite si chaque article y est
 * disponible, pour qu'il paie en confiance. La vérification définitive se fait au paiement.
 */
public class PanierActivity extends EcranSporteo {

    private final List<LignePanier> lignes = new ArrayList<>();
    private final List<Rubrique> magasins = new ArrayList<>();
    private Map<Integer, Integer> stock = new HashMap<>();
    private final Adapter adapter = new Adapter();

    private TextView message;
    private TextView total;
    private Spinner choixMagasin;
    private View zonePaiement;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!exiger(Acces.CLIENT)) {
            return;
        }
        installerEcran(R.layout.activity_panier, "Mon panier");
        message = findViewById(R.id.message);
        total = findViewById(R.id.texte_total);
        choixMagasin = findViewById(R.id.choix_magasin);
        zonePaiement = findViewById(R.id.zone_paiement);
        RecyclerView liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        liste.setAdapter(adapter);
        findViewById(R.id.bouton_payer).setOnClickListener(v -> payer());

        charger(StockDao::listerMagasins, liste2 -> {
            magasins.clear();
            magasins.addAll(liste2);
            List<String> noms = new ArrayList<>();
            for (Rubrique m : liste2) {
                noms.add(m.getNom());
            }
            ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, noms);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            choixMagasin.setAdapter(a);
            choixMagasin.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> p, View v, int position, long id) {
                    recharger();
                }

                @Override
                public void onNothingSelected(AdapterView<?> p) {
                }
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (choixMagasin != null && !magasins.isEmpty()) {
            recharger();
        }
    }

    private Integer magasinChoisi() {
        int pos = choixMagasin.getSelectedItemPosition();
        return pos >= 0 && pos < magasins.size() ? magasins.get(pos).getId() : null;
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
            double somme = 0;
            for (LignePanier lp : lignes) {
                somme += lp.total();
            }
            total.setText(Format.prix(somme));
            boolean vide = lignes.isEmpty();
            message.setVisibility(vide ? View.VISIBLE : View.GONE);
            message.setText("Ton panier est vide. Parcours le catalogue et ajoute tes articles préférés !");
            zonePaiement.setVisibility(vide ? View.GONE : View.VISIBLE);
        });
    }

    private void changerQuantite(LignePanier ligne, int quantite) {
        int idClient = moi().id;
        executer(() -> {
            PanierDao.modifierQuantite(idClient, ligne.idVariante, quantite);
            return null;
        }, this::recharger);
    }

    private void payer() {
        Integer magasin = magasinChoisi();
        if (magasin == null || lignes.isEmpty()) {
            return;
        }
        for (LignePanier l : lignes) {
            Integer dispo = stock.get(l.idVariante);
            if (dispo == null || dispo < l.quantite) {
                toast("Un article n'est pas disponible en quantité suffisante dans ce magasin : "
                        + "change de magasin ou de quantité.");
                return;
            }
        }
        String nomMagasin = magasins.get(choixMagasin.getSelectedItemPosition()).getNom();
        confirmer("Paiement simulé", "Montant : " + total.getText() + "\nRetrait : " + nomMagasin
                        + "\n\nAucune carte n'est débitée : le paiement est simulé dans cette version.",
                "Payer", () -> {
                    findViewById(R.id.bouton_payer).setEnabled(false);
                    int idClient = moi().id;
                    charger(() -> CommandeDao.passerCommandeClient(idClient, magasin), idCommande -> {
                        toast("Merci ! Commande n°" + idCommande + " payée");
                        Intent intent = new Intent(this, CommandeDetailActivity.class);
                        intent.putExtra(CommandeDetailActivity.EXTRA_ID_COMMANDE, idCommande);
                        startActivity(intent);
                        finish();
                    }, () -> {
                        findViewById(R.id.bouton_payer).setEnabled(true);
                        recharger();   // le stock a peut-être bougé : on réaffiche la vérité
                    });
                });
    }

    // ------------------------------------------------------------------ liste

    private class Adapter extends RecyclerView.Adapter<Adapter.Vue> {

        @NonNull
        @Override
        public Vue onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Vue(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_panier, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Vue v, int position) {
            LignePanier l = lignes.get(position);
            v.nom.setText(l.nomProduit);
            v.variante.setText(l.taille + " · " + l.couleur + " · " + Format.prix(l.prix) + " l'unité");
            v.quantite.setText(String.valueOf(l.quantite));
            v.total.setText(Format.prix(l.total()));
            Integer dispo = stock.get(l.idVariante);
            int enStock = dispo == null ? 0 : dispo;
            boolean ok = enStock >= l.quantite;
            v.dispo.setText(ok ? "Disponible dans ce magasin" : enStock == 0 ? "Indisponible dans ce magasin"
                    : "Seulement " + enStock + " en stock dans ce magasin");
            v.dispo.setTextColor(ContextCompat.getColor(PanierActivity.this,
                    ok ? R.color.sporteo_vert : R.color.sporteo_orange));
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
