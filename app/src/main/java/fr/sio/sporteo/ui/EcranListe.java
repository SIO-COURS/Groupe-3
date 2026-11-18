package fr.sio.sporteo.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.groupe3sporteo.R;
import com.google.android.material.button.MaterialButton;

import java.util.List;
import java.util.function.Consumer;

/**
 * Base des écrans « liste » (activity_liste.xml) : il suffit de fournir les lignes et l'action au clic.
 * Gère le message « Chargement… » / « Aucun résultat » et la barre de recherche.
 */
public abstract class EcranListe extends EcranSporteo {

    protected ListeAdapter adapter;
    protected TextView message;
    protected EditText recherche;
    protected LinearLayout zoneHaut;
    protected MaterialButton boutonBas;

    protected void installerListe(String titre, Consumer<LigneAffichee> surClic) {
        installerEcran(R.layout.activity_liste, titre);
        message = findViewById(R.id.message);
        recherche = findViewById(R.id.champ_recherche);
        zoneHaut = findViewById(R.id.zone_haut);
        boutonBas = findViewById(R.id.bouton_bas);
        RecyclerView liste = findViewById(R.id.liste);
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

    protected String texteRecherche() {
        return recherche.getText().toString().trim();
    }

    protected void afficherBoutonBas(String texte, View.OnClickListener action) {
        boutonBas.setVisibility(View.VISIBLE);
        boutonBas.setText(texte);
        boutonBas.setOnClickListener(action);
    }

    protected void chargement() {
        message.setVisibility(View.VISIBLE);
        message.setText("Chargement…");
    }

    /** Remplit la liste ; si elle est vide, affiche « siVide ». */
    protected void afficherLignes(List<LigneAffichee> lignes, String siVide) {
        adapter.remplacer(lignes);
        message.setVisibility(lignes.isEmpty() ? View.VISIBLE : View.GONE);
        message.setText(siVide);
    }
}
