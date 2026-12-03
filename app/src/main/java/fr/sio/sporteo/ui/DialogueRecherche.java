package fr.sio.sporteo.ui;

import android.app.Activity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;

import androidx.appcompat.app.AlertDialog;

import com.example.groupe3sporteo.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import fr.sio.sporteo.data.Requete;

/**
 * Fenêtre « tape quelques lettres, choisis dans la liste » (produits, clients…).
 * À chaque frappe, la requête est relancée ; seule la réponse la plus récente est affichée.
 */
public final class DialogueRecherche<T> {

    /** La recherche en base pour un texte donné. */
    public interface Requeteur<T> {
        List<T> chercher(String texte) throws Exception;
    }

    private final List<T> resultats = new ArrayList<>();
    private int numero = 0;

    private DialogueRecherche() {
    }

    /** Ouvre une fenêtre de recherche : chaque frappe relance la requête, un clic choisit le résultat. */
    public static <T> void ouvrir(Activity ecran, String titre, String indice, Requeteur<T> requeteur,
                                  Function<T, String> libelle, Consumer<T> choix) {
        new DialogueRecherche<T>().afficher(ecran, titre, indice, requeteur, libelle, choix);
    }

    private void afficher(Activity ecran, String titre, String indice, Requeteur<T> requeteur,
                          Function<T, String> libelle, Consumer<T> choix) {
        View vue = LayoutInflater.from(ecran).inflate(R.layout.dialogue_recherche, null);
        EditText champ = vue.findViewById(R.id.champ_recherche);
        ListView liste = vue.findViewById(R.id.liste_resultats);
        champ.setHint(indice);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(ecran, R.layout.choix_resultat, new ArrayList<>());
        liste.setAdapter(adapter);
        AlertDialog dialogue = new MaterialAlertDialogBuilder(ecran).setTitle(titre).setView(vue)
                .setNegativeButton("Fermer", null).create();
        liste.setOnItemClickListener((p, v, position, id) -> {
            dialogue.dismiss();
            choix.accept(resultats.get(position));
        });
        Runnable chercher = () -> {
            int ici = ++numero;
            String texte = champ.getText().toString().trim();
            Requete.lancer(ecran, () -> requeteur.chercher(texte), trouves -> {
                if (ici != numero) {
                    return; // une recherche plus récente est partie entre-temps
                }
                resultats.clear();
                resultats.addAll(trouves);
                adapter.clear();
                for (T t : trouves) {
                    adapter.add(libelle.apply(t));
                }
            }, erreur -> {
                String clair = EcranSporteo.messageClair(erreur);
                adapter.clear();
                adapter.add(clair != null ? clair : "Erreur : " + erreur.getMessage());
                resultats.clear();
            });
        };
        champ.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                chercher.run();
            }
        });
        dialogue.show();
        chercher.run();
    }
}
