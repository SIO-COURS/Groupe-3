package fr.sio.sporteo.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.function.Consumer;

/**
 * Un seul élément, pleine largeur, dans une liste : bannière, titre de section, carrousel.
 * Permet de composer l'accueil du catalogue morceau par morceau (voir ConcatAdapter).
 */
public class VueUniqueAdapter extends RecyclerView.Adapter<VueUniqueAdapter.Vue> {

    private final int layout;
    private final Consumer<View> remplir;
    private boolean visible = true;

    public VueUniqueAdapter(int layout, Consumer<View> remplir) {
        this.layout = layout;
        this.remplir = remplir;
    }

    /** Cache ou montre l'élément (ex. pas de carrousel s'il n'y a aucun produit à y mettre). */
    public void montrer(boolean oui) {
        visible = oui;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Vue onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Vue(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    /** Remplit l'unique élément avec la fonction donnée au constructeur. */
    @Override
    public void onBindViewHolder(@NonNull Vue vue, int position) {
        remplir.accept(vue.itemView);
    }

    @Override
    public int getItemCount() {
        return visible ? 1 : 0;
    }

    public static class Vue extends RecyclerView.ViewHolder {
        Vue(View v) {
            super(v);
        }
    }
}
