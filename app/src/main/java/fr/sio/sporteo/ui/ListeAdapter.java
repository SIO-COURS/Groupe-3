package fr.sio.sporteo.ui;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Affiche une liste de LigneAffichee (voir item_ligne.xml). Un clic rend la ligne cliquée. */
public class ListeAdapter extends RecyclerView.Adapter<ListeAdapter.Vue> {

    private final List<LigneAffichee> lignes = new ArrayList<>();
    private final Consumer<LigneAffichee> surClic;

    public ListeAdapter(Consumer<LigneAffichee> surClic) {
        this.surClic = surClic;
    }

    public void remplacer(List<LigneAffichee> nouvelles) {
        lignes.clear();
        lignes.addAll(nouvelles);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vue onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vue(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ligne, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Vue vue, int position) {
        LigneAffichee l = lignes.get(position);
        vue.titre.setText(l.titre);
        afficher(vue.sousTitre, l.sousTitre);
        afficher(vue.droite, l.droite);
        vue.droite.setTextColor(ContextCompat.getColor(vue.itemView.getContext(),
                l.droiteNeutre ? R.color.sporteo_navy : R.color.sporteo_orange));
        afficher(vue.pastille, l.pastille);
        if (l.pastille != null) {
            int fond;
            int texte = R.color.white;
            switch (l.couleur) {
                case ORANGE: fond = R.color.sporteo_orange; break;
                case ORANGE_PALE: fond = R.color.sporteo_orange_pale; texte = R.color.sporteo_orange; break;
                case BLEU: fond = R.color.sporteo_bleu; break;
                case TURQUOISE: fond = R.color.sporteo_turquoise; break;
                case NAVY: fond = R.color.sporteo_navy; break;
                default: fond = R.color.sporteo_gris_ligne; texte = R.color.sporteo_gris_texte; break;
            }
            vue.pastille.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(vue.itemView.getContext(), fond)));
            vue.pastille.setTextColor(ContextCompat.getColor(vue.itemView.getContext(), texte));
        }
        vue.itemView.setOnClickListener(surClic == null ? null : v -> surClic.accept(l));
        vue.itemView.setClickable(surClic != null);
    }

    private static void afficher(TextView vue, String texte) {
        vue.setVisibility(texte == null || texte.isEmpty() ? View.GONE : View.VISIBLE);
        vue.setText(texte);
    }

    @Override
    public int getItemCount() {
        return lignes.size();
    }

    static class Vue extends RecyclerView.ViewHolder {
        final TextView titre;
        final TextView sousTitre;
        final TextView droite;
        final TextView pastille;

        Vue(View v) {
            super(v);
            titre = v.findViewById(R.id.texte_titre);
            sousTitre = v.findViewById(R.id.texte_sous_titre);
            droite = v.findViewById(R.id.texte_droite);
            pastille = v.findViewById(R.id.texte_pastille);
        }
    }
}
