package fr.sio.sporteo.ui;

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
import java.util.function.Consumer;

/** Affiche une liste de LigneAffichee (voir item_ligne.xml). Un clic rend la ligne cliquée. */
public class ListeAdapter extends RecyclerView.Adapter<ListeAdapter.Vue> {

    private static final int LIGNE = 0;
    private static final int INTERTITRE = 1;

    private final List<LigneAffichee> lignes = new ArrayList<>();
    private final Consumer<LigneAffichee> surClic;

    public ListeAdapter(Consumer<LigneAffichee> surClic) {
        this.surClic = surClic;
    }

    /** Remplace les lignes affichées et redessine la liste. */
    public void remplacer(List<LigneAffichee> nouvelles) {
        lignes.clear();
        lignes.addAll(nouvelles);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return lignes.get(position).intertitre ? INTERTITRE : LIGNE;
    }

    @NonNull
    @Override
    public Vue onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == INTERTITRE ? R.layout.item_intertitre : R.layout.item_ligne;
        return new Vue(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    /** Remplit une ligne de liste (ou un intertitre) à partir de sa LigneAffichee. */
    @Override
    public void onBindViewHolder(@NonNull Vue vue, int position) {
        LigneAffichee l = lignes.get(position);
        if (l.intertitre) {
            ((TextView) vue.itemView.findViewById(R.id.texte_titre)).setText(l.titre);
            texte(vue.itemView.findViewById(R.id.texte_droite), l.droite);
            return;
        }
        remplir(vue.itemView, l);
        vue.itemView.setOnClickListener(surClic == null ? null : v -> surClic.accept(l));
        vue.itemView.setClickable(surClic != null);
    }

    /** Remplit une vue item_ligne.xml. Sert aussi aux écrans qui posent des lignes hors d'une liste. */
    public static void remplir(View vue, LigneAffichee l) {
        Context contexte = vue.getContext();
        texte(vue.findViewById(R.id.texte_titre), l.titre);
        texte(vue.findViewById(R.id.texte_sous_titre), l.sousTitre);
        TextView droite = vue.findViewById(R.id.texte_droite);
        texte(droite, l.droite);
        droite.setTextColor(ContextCompat.getColor(contexte,
                l.droiteNeutre ? R.color.sporteo_navy : R.color.sporteo_orange));
        TextView pastille = vue.findViewById(R.id.texte_pastille);
        texte(pastille, l.pastille);
        colorer(pastille, l.couleur);

        View zone = vue.findViewById(R.id.zone_icone);
        ImageView image = vue.findViewById(R.id.image_icone);
        ImageView photo = vue.findViewById(R.id.image_photo);
        TextView initiales = vue.findViewById(R.id.texte_initiales);
        boolean visuel = l.univers != null;
        zone.setVisibility(visuel || l.icone != 0 || l.initiales != null ? View.VISIBLE : View.GONE);
        image.setVisibility(visuel || l.icone != 0 ? View.VISIBLE : View.GONE);
        initiales.setVisibility(l.initiales != null ? View.VISIBLE : View.GONE);
        initiales.setText(l.initiales);
        Photo.afficher(photo, visuel ? l.photo : null);
        if (visuel) {
            zone.setBackgroundTintList(null);
            Visuel.doux(zone, image, l.univers, l.categorie, 15, false);
        } else {
            zone.setBackgroundResource(l.initiales != null ? R.drawable.fond_rond : R.drawable.fond_icone);
            zone.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(contexte,
                    l.fondIcone != 0 ? l.fondIcone : R.color.sporteo_bleu_pale)));
            if (l.icone != 0) {
                image.setImageResource(l.icone);
                image.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(contexte, l.couleurIcone)));
            }
        }
    }

    /** Couleurs d'une pastille (« Rupture », « Payée »…), toujours prises dans la charte. */
    public static void colorer(TextView pastille, LigneAffichee.Pastille couleur) {
        int fond;
        int texte = R.color.white;
        switch (couleur) {
            case ORANGE: fond = R.color.sporteo_orange; break;
            case ORANGE_PALE: fond = R.color.sporteo_orange_pale; texte = R.color.sporteo_orange; break;
            case BLEU: fond = R.color.sporteo_bleu_pale; texte = R.color.sporteo_bleu; break;
            case TURQUOISE: fond = R.color.sporteo_turquoise_pale; texte = R.color.univers_cyclisme_1; break;
            case VERT: fond = R.color.sporteo_vert_pale; texte = R.color.univers_randonnee_1; break;
            default: fond = R.color.sporteo_gris_ligne; texte = R.color.sporteo_gris_texte; break;
        }
        pastille.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(pastille.getContext(), fond)));
        pastille.setTextColor(ContextCompat.getColor(pastille.getContext(), texte));
    }

    /** Écrit le texte, ou cache la zone s'il est vide. */
    private static void texte(TextView vue, String texte) {
        vue.setVisibility(texte == null || texte.isEmpty() ? View.GONE : View.VISIBLE);
        vue.setText(texte);
    }

    @Override
    public int getItemCount() {
        return lignes.size();
    }

    static class Vue extends RecyclerView.ViewHolder {
        Vue(View v) {
            super(v);
        }
    }
}
