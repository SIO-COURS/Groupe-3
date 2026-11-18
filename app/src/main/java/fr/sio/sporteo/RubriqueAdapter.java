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
import java.util.function.Consumer;

import fr.sio.sporteo.model.Rubrique;

/** Liste des univers ou des catégories : une ligne = un nom, cliquable. */
public class RubriqueAdapter extends RecyclerView.Adapter<RubriqueAdapter.Ligne> {

    private final List<Rubrique> rubriques = new ArrayList<>();
    private final Consumer<Rubrique> surClic;

    public RubriqueAdapter(Consumer<Rubrique> surClic) {
        this.surClic = surClic;
    }

    public void remplacer(List<Rubrique> nouvelles) {
        rubriques.clear();
        rubriques.addAll(nouvelles);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Ligne onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vue = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rubrique, parent, false);
        return new Ligne(vue);
    }

    @Override
    public void onBindViewHolder(@NonNull Ligne ligne, int position) {
        Rubrique rubrique = rubriques.get(position);
        ligne.nom.setText(rubrique.getNom());
        ligne.itemView.setOnClickListener(v -> surClic.accept(rubrique));
    }

    @Override
    public int getItemCount() {
        return rubriques.size();
    }

    static class Ligne extends RecyclerView.ViewHolder {
        final TextView nom;

        Ligne(View vue) {
            super(vue);
            nom = vue.findViewById(R.id.texte_nom);
        }
    }
}
