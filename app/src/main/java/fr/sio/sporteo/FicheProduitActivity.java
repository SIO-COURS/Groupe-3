package fr.sio.sporteo;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.groupe3sporteo.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import fr.sio.sporteo.data.CatalogueDao;
import fr.sio.sporteo.data.Requete;
import fr.sio.sporteo.model.DispoMagasin;
import fr.sio.sporteo.model.Produit;
import fr.sio.sporteo.model.Variante;

/**
 * Fiche produit : reçoit ID_PRODUIT par l'Intent, propose taille puis couleur (seulement les
 * combinaisons de VARIANT) et affiche le stock par magasin, relu en base à chaque choix de variante.
 */
public class FicheProduitActivity extends AppCompatActivity {

    public static final String EXTRA_ID_PRODUIT = "ID_PRODUIT";

    private final List<Variante> variantes = new ArrayList<>();          // toutes les variantes du produit
    private final List<Variante> variantesDeLaTaille = new ArrayList<>(); // celles de la taille choisie
    private int numeroRequete = 0;

    private TextView texteNom;
    private TextView texteMarque;
    private TextView textePrix;
    private TextView texteDescription;
    private TextView texteDispo;
    private Spinner choixTaille;
    private Spinner choixCouleur;
    private Button boutonPanier;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fiche_produit);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.racine), (v, insets) -> {
            Insets barres = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(barres.left, barres.top, barres.right, barres.bottom);
            return insets;
        });

        texteNom = findViewById(R.id.texte_nom);
        texteMarque = findViewById(R.id.texte_marque);
        textePrix = findViewById(R.id.texte_prix);
        texteDescription = findViewById(R.id.texte_description);
        texteDispo = findViewById(R.id.texte_dispo);
        choixTaille = findViewById(R.id.choix_taille);
        choixCouleur = findViewById(R.id.choix_couleur);
        boutonPanier = findViewById(R.id.bouton_panier);

        boutonPanier.setEnabled(false);
        boutonPanier.setOnClickListener(v ->
                Toast.makeText(this, "Le panier arrive au sprint 2", Toast.LENGTH_SHORT).show());

        int idProduit = getIntent().getIntExtra(EXTRA_ID_PRODUIT, -1);
        Requete.lancer(this, () -> CatalogueDao.getProduit(idProduit),
                this::afficherProduit, this::afficherErreur);
    }

    // ------------------------------------------------------------------ produit

    private void afficherProduit(Produit produit) {
        if (produit == null) {
            texteNom.setText("Produit introuvable ou retiré de la vente.");
            return;
        }
        texteNom.setText(produit.getNom());
        texteMarque.setText(produit.getMarque());
        textePrix.setText(String.format(Locale.FRANCE, "%.2f €", produit.getPrix()));
        texteDescription.setText(produit.getDescription());

        int idProduit = produit.getId();
        Requete.lancer(this, () -> CatalogueDao.listerVariantes(idProduit),
                this::afficherVariantes, this::afficherErreur);
    }

    // ------------------------------------------------------------------ taille -> couleur -> stock

    private void afficherVariantes(List<Variante> liste) {
        variantes.clear();
        variantes.addAll(liste);
        if (variantes.isEmpty()) {
            texteDispo.setText("Aucune variante disponible pour ce produit.");
            return;
        }

        List<String> tailles = new ArrayList<>();
        for (Variante v : variantes) {
            if (!tailles.contains(v.getTaille())) {
                tailles.add(v.getTaille());
            }
        }
        choixTaille.setOnItemSelectedListener(new ChoixListener(position -> choisirTaille(tailles.get(position))));
        choixTaille.setAdapter(adapterTexte(tailles));
    }

    /** Ne propose que les couleurs qui existent pour cette taille. */
    private void choisirTaille(String taille) {
        variantesDeLaTaille.clear();
        List<String> couleurs = new ArrayList<>();
        for (Variante v : variantes) {
            if (v.getTaille().equals(taille)) {
                variantesDeLaTaille.add(v);
                couleurs.add(v.getCouleur());
            }
        }
        choixCouleur.setOnItemSelectedListener(new ChoixListener(this::choisirVariante));
        choixCouleur.setAdapter(adapterTexte(couleurs));
    }

    /** Relit le stock en base pour la variante choisie (jamais de valeur gardée en mémoire). */
    private void choisirVariante(int position) {
        if (position < 0 || position >= variantesDeLaTaille.size()) {
            return;
        }
        int idVariante = variantesDeLaTaille.get(position).getId();
        int numero = ++numeroRequete;
        texteDispo.setText("Chargement du stock…");
        boutonPanier.setEnabled(false);

        Requete.lancer(this, () -> CatalogueDao.listerDispo(idVariante),
                dispos -> {
                    if (numero == numeroRequete) {
                        afficherDispo(dispos);
                    }
                },
                erreur -> {
                    if (numero == numeroRequete) {
                        afficherErreur(erreur);
                    }
                });
    }

    /** « Paris : 8 en stock · Lyon : rupture ». Panier actif si au moins un magasin a du stock. */
    private void afficherDispo(List<DispoMagasin> dispos) {
        StringBuilder texte = new StringBuilder();
        boolean disponible = false;
        for (DispoMagasin d : dispos) {
            if (texte.length() > 0) {
                texte.append(" · ");
            }
            texte.append(d.getNomMagasin()).append(" : ");
            if (d.getQuantite() > 0) {
                texte.append(d.getQuantite()).append(" en stock");
                disponible = true;
            } else {
                texte.append("rupture");
            }
        }
        texteDispo.setText(texte.length() == 0 ? "Aucun magasin." : texte.toString());
        boutonPanier.setEnabled(disponible);
    }

    private void afficherErreur(Exception erreur) {
        texteDispo.setText("Impossible de lire la base : " + erreur);
        Diagnostic.afficher(this, "Erreur de base de données", Diagnostic.detail(erreur));
        boutonPanier.setEnabled(false);
    }

    // ------------------------------------------------------------------ outils

    private ArrayAdapter<String> adapterTexte(List<String> valeurs) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, valeurs);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    /** Écouteur de Spinner réduit à l'essentiel : « l'élément n° X a été choisi ». */
    private static class ChoixListener implements AdapterView.OnItemSelectedListener {
        private final IntConsumer action;

        ChoixListener(IntConsumer action) {
            this.action = action;
        }

        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            action.accept(position);
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {
        }
    }
}
