package fr.sio.sporteo.data;

import com.example.groupe3sporteo.BuildConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Point d'accès unique à la base MySQL "sporteo" (Docker ou WAMP).
 *
 * Android interdit le réseau sur le thread principal (NetworkOnMainThreadException) :
 * toute requête passe par EXECUTEUR, puis le résultat revient à l'écran avec runOnUiThread(...).
 */
public final class BaseDeDonnees {

    // Valeurs lues dans le fichier .env à la racine, injectées par Gradle dans BuildConfig.
    // Docker + émulateur : 10.0.2.2. WAMP + tunnel adb : 127.0.0.1. Vrai téléphone : IP du PC.
    // Les tests automatiques (lancés sur le PC, pas dans l'émulateur) remplacent l'hôte par
    // 127.0.0.1 grâce à la propriété « sporteo.db.hote » (voir app/build.gradle.kts).
    private static final String HOTE = System.getProperty("sporteo.db.hote", BuildConfig.DB_HOTE);
    private static final int PORT = BuildConfig.DB_PORT;
    private static final String BASE = BuildConfig.DB_BASE;

    // Compte applicatif : droits limités à la base sporteo, jamais root.
    private static final String UTILISATEUR = BuildConfig.DB_UTILISATEUR;
    private static final String MOT_DE_PASSE = BuildConfig.DB_MOT_DE_PASSE;

    private static final String URL = "jdbc:mysql://" + HOTE + ":" + PORT + "/" + BASE
            + "?useSSL=false&useUnicode=true&characterEncoding=UTF-8&serverTimezone=Europe/Paris"
            + "&connectTimeout=5000&socketTimeout=10000";

    public static final ExecutorService EXECUTEUR = Executors.newFixedThreadPool(4);

    private BaseDeDonnees() {
    }

    /** À utiliser dans un try-with-resources pour que la connexion soit toujours refermée. */
    public static Connection getConnexion() throws SQLException {
        try {
            Class.forName("com.mysql.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL introuvable", e);
        }
        return DriverManager.getConnection(URL, UTILISATEUR, MOT_DE_PASSE);
    }

    /** Un travail SQL qui reçoit une connexion déjà ouverte. */
    public interface TravailSql<T> {
        T executer(Connection connexion) throws SQLException;
    }

    /**
     * Exécute plusieurs requêtes « tout ou rien » (transaction) :
     * si une seule échoue, AUCUNE n'est enregistrée (rollback). Sinon tout est validé (commit).
     * Exemple : une vente retire le stock ET crée la commande ; on ne veut jamais l'un sans l'autre.
     */
    public static <T> T enTransaction(TravailSql<T> travail) throws SQLException {
        try (Connection c = getConnexion()) {
            c.setAutoCommit(false);
            try {
                T resultat = travail.executer(c);
                c.commit();
                return resultat;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
