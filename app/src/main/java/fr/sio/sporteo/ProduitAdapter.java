package fr.sio.sporteo;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import fr.sio.sporteo.metier.Format;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.ui.Visuel;

/**
 * Cartes de produits, en grille ou en carrousel. Un produit épuisé est grisé, avec la pastille
 * « Rupture de stock » : le client le voit avant même d'ouvrir la fiche.
 */
public class ProduitAdapter extends RecyclerView.Adapter<ProduitAdapter.Carte> {

    /** En dessous de ce total, la carte prévient « Plus que 3 ». */
    private static final int BIENTOT_EPUISE = 5;

    private final List<Produit> produits = new ArrayList<>();
    private final boolean carrousel;
    private final Consumer<Produit> surClic;

    public ProduitAdapter(boolean carrousel, Consumer<Produit> surClic) {
        this.carrousel = carrousel;
        this.surClic = surClic;
    }

    public void remplacer(List<Produit> nouveaux) {
        produits.clear();
        produits.addAll(nouveaux);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Carte onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vue = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_produit, parent, false);
        if (carrousel) {
            vue.getLayoutParams().width = (int) (172 * parent.getResources().getDisplayMetrics().density);
        }
        return new Carte(vue);
    }

    @Override
    public void onBindViewHolder(@NonNull Carte carte, int position) {
        Produit produit = produits.get(position);
        Context contexte = carte.itemView.getContext();
        boolean rupture = produit.enRupture();
        Visuel.doux(carte.fond, carte.image, produit.getUnivers(), produit.getCategorie(), 16, rupture);
        carte.nom.setText(produit.getNom());
        carte.marque.setText(produit.getMarque());
        carte.marque.setVisibility(produit.getMarque() == null ? View.INVISIBLE : View.VISIBLE);
        carte.prix.setText(Format.prix(produit.getPrix()));
        carte.prix.setTextColor(ContextCompat.getColor(contexte, rupture ? R.color.sporteo_gris_texte : R.color.sporteo_orange));
        carte.nom.setTextColor(ContextCompat.getColor(contexte, rupture ? R.color.sporteo_gris_texte : R.color.sporteo_navy));

        boolean note = produit.getNbAvis() > 0;
        carte.etoile.setVisibility(note ? View.VISIBLE : View.GONE);
        carte.note.setVisibility(note ? View.VISIBLE : View.GONE);
        carte.note.setText(String.format(Locale.FRANCE, "%.1f", produit.getNote()));

        boolean bientot = !rupture && produit.getStockTotal() <= BIENTOT_EPUISE;
        carte.badge.setVisibility(rupture || bientot ? View.VISIBLE : View.GONE);
        carte.badge.setText(rupture ? "Rupture de stock" : "Plus que " + produit.getStockTotal());
        carte.badge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(contexte,
                rupture ? R.color.sporteo_orange : R.color.sporteo_orange_pale)));
        carte.badge.setTextColor(ContextCompat.getColor(contexte, rupture ? R.color.white : R.color.sporteo_orange));
        carte.itemView.setOnClickListener(v -> surClic.accept(produit));
    }

    @Override
    public int getItemCount() {
        return produits.size();
    }

    static class Carte extends RecyclerView.ViewHolder {
        final View fond;
        final ImageView image;
        final TextView badge;
        final TextView nom;
        final TextView marque;
        final TextView prix;
        final ImageView etoile;
        final TextView note;

        Carte(View vue) {
            super(vue);
            fond = vue.findViewById(R.id.fond_visuel);
            image = vue.findViewById(R.id.image_visuel);
            badge = vue.findViewById(R.id.texte_badge);
            nom = vue.findViewById(R.id.texte_nom);
            marque = vue.findViewById(R.id.texte_marque);
            prix = vue.findViewById(R.id.texte_prix);
            etoile = vue.findViewById(R.id.image_note);
            note = vue.findViewById(R.id.texte_note);
        }
    }
}
