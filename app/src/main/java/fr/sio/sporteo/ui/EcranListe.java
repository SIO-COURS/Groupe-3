package fr.sio.sporteo.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.function.Consumer;

/**
 * Base des écrans « liste » (activity_liste.xml) : il suffit de fournir les lignes et l'action au clic.
 * Gère la roue de chargement, le message « rien à afficher » et la barre de recherche.
 */
public abstract class EcranListe extends EcranSporteo {

    protected ListeAdapter adapter;
    protected RecyclerView liste;
    protected EditText recherche;
    protected LinearLayout zoneHaut;
    protected MaterialButton boutonBas;

    /** Installe l'écran liste commun : titre, barre de recherche, liste et bouton du bas. */
    protected void installerListe(String titre, Consumer<LigneAffichee> surClic) {
        installerEcran(R.layout.activity_liste, titre);
        recherche = findViewById(R.id.champ_recherche);
        zoneHaut = findViewById(R.id.zone_haut);
        boutonBas = findViewById(R.id.bouton_bas);
        liste = findViewById(R.id.liste);
        liste.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ListeAdapter(surClic);
        liste.setAdapter(adapter);
    }

    /** Affiche la barre de recherche ; chaque frappe appelle « action ». */
    protected void activerRecherche(String indice, Runnable action) {
        recherche.setVisibility(View.VISIBLE);
        recherche.setHint(indice);
        recherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                action.run();
            }
        });
    }

    /** Le texte tapé dans la barre de recherche. */
    protected String texteRecherche() {
        return recherche.getText().toString().trim();
    }

    /** Affiche le grand bouton en bas de l'écran (« Nouvelle vente »…). */
    protected void afficherBoutonBas(String texte, int icone, View.OnClickListener action) {
        boutonBas.setVisibility(View.VISIBLE);
        boutonBas.setText(texte);
        boutonBas.setIconResource(icone);
        boutonBas.setOnClickListener(action);
    }

    /** Roue de chargement, seulement au premier affichage (ensuite l'ancienne liste reste visible). */
    protected void chargement() {
        if (liste.getAdapter() == null || liste.getAdapter().getItemCount() == 0) {
            Etat.chargement(this);
        }
    }

    /** Remplit la liste ; si elle est vide, affiche l'icône et « siVide ». */
    protected void afficherLignes(List<LigneAffichee> lignes, int iconeSiVide, String siVide) {
        boolean premiere = adapter.getItemCount() == 0;
        adapter.remplacer(lignes);
        if (lignes.isEmpty()) {
            Etat.vide(this, iconeSiVide, siVide);
        } else {
            Etat.cacher(this);
            if (premiere) {
                liste.scheduleLayoutAnimation();
            }
        }
    }

    /** En cas d'erreur, on cache d'abord la roue de chargement, puis on affiche le message. */
    @Override
    protected void afficherErreur(Exception erreur) {
        if (!isFinishing() && !isDestroyed() && liste != null) {
            Etat.cacher(this);
        }
        super.afficherErreur(erreur);
    }
}
