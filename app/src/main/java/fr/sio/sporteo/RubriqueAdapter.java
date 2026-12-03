package fr.sio.sporteo;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import fr.sio.sporteo.model.Rubrique;
import fr.sio.sporteo.ui.Photo;
import fr.sio.sporteo.ui.Visuel;

/** Les univers (grandes cartes photo) ou les catégories d'un univers (tuiles photo), cliquables. */
public class RubriqueAdapter extends RecyclerView.Adapter<RubriqueAdapter.Ligne> {

    private final List<Rubrique> rubriques = new ArrayList<>();
    private final boolean univers;   // true = cartes d'univers, false = tuiles de catégories
    private final Consumer<Rubrique> surClic;
    private String nomUnivers = "";

    public RubriqueAdapter(boolean univers, Consumer<Rubrique> surClic) {
        this.univers = univers;
        this.surClic = surClic;
    }

    /** @param nomUnivers l'univers des catégories affichées (donne leur couleur) ; null pour les univers */
    public void remplacer(List<Rubrique> nouvelles, String nomUnivers) {
        this.nomUnivers = nomUnivers;
        rubriques.clear();
        rubriques.addAll(nouvelles);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Ligne onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Ligne(LayoutInflater.from(parent.getContext())
                .inflate(univers ? R.layout.item_univers : R.layout.item_rubrique, parent, false));
    }

    /** Remplit une tuile : nom, nombre de produits, couleur du sport et photo du produit phare. */
    @Override
    public void onBindViewHolder(@NonNull Ligne ligne, int position) {
        Rubrique rubrique = rubriques.get(position);
        ligne.nom.setText(rubrique.getNom());
        int n = rubrique.getNbProduits();
        ligne.nombre.setText(n == 0 ? "Bientôt" : n + (n > 1 ? " produits" : " produit"));
        if (univers) {
            Visuel.vif(ligne.fond, ligne.image, rubrique.getNom(), "", 20);
            ligne.decor.setImageResource(Visuel.icone(rubrique.getNom(), ""));
            ligne.decor.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        } else {
            Visuel.doux(ligne.fond, ligne.image, nomUnivers, rubrique.getNom(), 0, false);
        }
        Photo.afficher(ligne.photo, rubrique.getImage());
        ligne.itemView.setOnClickListener(v -> surClic.accept(rubrique));
    }

    @Override
    public int getItemCount() {
        return rubriques.size();
    }

    static class Ligne extends RecyclerView.ViewHolder {
        final TextView nom;
        final TextView nombre;
        final View fond;
        final ImageView image;
        final ImageView photo;
        final ImageView decor;   // seulement sur les cartes d'univers

        Ligne(View vue) {
            super(vue);
            nom = vue.findViewById(R.id.texte_nom);
            nombre = vue.findViewById(R.id.texte_nombre);
            fond = vue.findViewById(R.id.fond_visuel);
            image = vue.findViewById(R.id.image_visuel);
            photo = vue.findViewById(R.id.image_photo);
            decor = vue.findViewById(R.id.image_decor);
        }
    }
}
