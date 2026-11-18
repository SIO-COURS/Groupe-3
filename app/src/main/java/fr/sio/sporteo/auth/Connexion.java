package fr.sio.sporteo.auth;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.groupe3sporteo.R;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;

import at.favre.lib.crypto.bcrypt.BCrypt;
import fr.sio.sporteo.CatalogueActivity;
import fr.sio.sporteo.data.BaseDeDonnees;

/** Écran de connexion des clients et des employés (EF-C-01, EF-V-01). */
public class Connexion extends AppCompatActivity {

    private static final String SQL_CONNEXION =
            "SELECT u.MDP_UTILISATEUR, u.PRENOM_UTILISATEUR, r.LIBELLE_ROLE"
            + " FROM UTILISATEUR u"
            + " JOIN ROLE r ON r.ID_ROLE = u.ID_ROLE"
            + " WHERE u.EMAIL_UTILISATEUR = ?";

    // Android 17 (API 37) bloque l'accès au réseau local (le PC qui héberge MySQL) sans cette autorisation
    private static final String PERMISSION_RESEAU_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK";
    private static final int API_ANDROID_17 = 37;

    private EditText champEmail;
    private EditText champMotDePasse;
    private TextView texteErreur;
    private Button boutonConnexion;
    private ProgressBar chargement;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.connexion);

        champEmail = findViewById(R.id.champ_email);
        champMotDePasse = findViewById(R.id.champ_mot_de_passe);
        texteErreur = findViewById(R.id.texte_erreur);
        boutonConnexion = findViewById(R.id.bouton_connexion);
        chargement = findViewById(R.id.chargement);

        boutonConnexion.setOnClickListener(v -> seConnecter());

        demanderAccesReseauLocal();
    }

    /** Affiche la fenêtre « Autoriser » au premier lancement (une seule fois). */
    private void demanderAccesReseauLocal() {
        if (Build.VERSION.SDK_INT >= API_ANDROID_17
                && ContextCompat.checkSelfPermission(this, PERMISSION_RESEAU_LOCAL)
                        != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{PERMISSION_RESEAU_LOCAL}, 1);
        }
    }

    private void seConnecter() {
        String email = champEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String motDePasse = champMotDePasse.getText().toString();

        if (email.isEmpty() || motDePasse.isEmpty()) {
            afficherErreur("Saisissez votre email et votre mot de passe");
            return;
        }

        texteErreur.setVisibility(View.GONE);
        afficherChargement(true);

        // Le réseau est interdit sur le thread de l'écran : la requête part en arrière-plan
        BaseDeDonnees.EXECUTEUR.execute(() -> {
            try (Connection cnx = BaseDeDonnees.getConnexion();
                 PreparedStatement ps = cnx.prepareStatement(SQL_CONNEXION)) {
                ps.setString(1, email);   // requête préparée : pas d'injection SQL possible

                try (ResultSet rs = ps.executeQuery()) {
                    boolean identifiantsOk = rs.next()
                            && BCrypt.verifyer().verify(motDePasse.toCharArray(),
                                    rs.getString("MDP_UTILISATEUR")).verified;
                    String prenom = identifiantsOk ? rs.getString("PRENOM_UTILISATEUR") : null;
                    String role = identifiantsOk ? rs.getString("LIBELLE_ROLE") : null;

                    // Retour sur le thread de l'écran pour afficher le résultat
                    runOnUiThread(() -> {
                        afficherChargement(false);
                        if (!identifiantsOk) {
                            // Même message que l'email ou le mot de passe soit faux
                            afficherErreur("Identifiants incorrects");
                            return;
                        }
                        Toast.makeText(this, "Bienvenue " + prenom + " (" + role + ")",
                                Toast.LENGTH_LONG).show();
                        // Connexion réussie : on ouvre le catalogue et on ferme l'écran de connexion
                        startActivity(new Intent(this, CatalogueActivity.class));
                        finish();
                    });
                }
            } catch (SQLException e) {
                runOnUiThread(() -> {
                    afficherChargement(false);
                    afficherErreur("Base de données injoignable : " + e.getMessage());
                });
            }
        });
    }

    private void afficherErreur(String message) {
        texteErreur.setText(message);
        texteErreur.setVisibility(View.VISIBLE);
    }

    private void afficherChargement(boolean enCours) {
        chargement.setVisibility(enCours ? View.VISIBLE : View.GONE);
        boutonConnexion.setEnabled(!enCours);
    }
}
