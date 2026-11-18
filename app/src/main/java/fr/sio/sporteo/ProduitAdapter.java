package fr.sio.sporteo;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import fr.sio.sporteo.model.Produit;

/** Liste des produits : nom, marque, prix. Un clic ouvre la fiche (géré par l'écran). */
public class ProduitAdapter extends RecyclerView.Adapter<ProduitAdapter.Ligne> {

    private final List<Produit> produits = new ArrayList<>();
    private final Consumer<Produit> surClic;

    public ProduitAdapter(Consumer<Produit> surClic) {
        this.surClic = surClic;
    }

    public void remplacer(List<Produit> nouveaux) {
        produits.clear();
        produits.addAll(nouveaux);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Ligne onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vue = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_produit, parent, false);
        return new Ligne(vue);
    }

    @Override
    public void onBindViewHolder(@NonNull Ligne ligne, int position) {
        Produit produit = produits.get(position);
        ligne.nom.setText(produit.getNom());
        ligne.marque.setText(produit.getMarque());
        ligne.prix.setText(String.format(Locale.FRANCE, "%.2f €", produit.getPrix()));
        ligne.itemView.setOnClickListener(v -> surClic.accept(produit));
    }

    @Override
    public int getItemCount() {
        return produits.size();
    }

    static class Ligne extends RecyclerView.ViewHolder {
        final TextView nom;
        final TextView marque;
        final TextView prix;

        Ligne(View vue) {
            super(vue);
            nom = vue.findViewById(R.id.texte_nom);
            marque = vue.findViewById(R.id.texte_marque);
            prix = vue.findViewById(R.id.texte_prix);
        }
    }
}
