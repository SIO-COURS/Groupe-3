package fr.sio.sporteo.data;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Point d'accès unique à la base MySQL "sporteo" (WAMP).
 *
 * Android interdit le réseau sur le thread principal (NetworkOnMainThreadException) :
 * toute requête passe par EXECUTEUR, puis le résultat revient à l'écran avec runOnUiThread(...).
 */
public final class BaseDeDonnees {

    // 10.0.2.2 = le PC vu depuis l'émulateur. Sur un vrai téléphone : l'adresse IP du PC sur le Wi-Fi.
    private static final String HOTE = "10.0.2.2";
    private static final int PORT = 3306;
    private static final String BASE = "sporteo";

    // Compte créé à la fin du script SQL : droits limités à la base sporteo, jamais root.
    private static final String UTILISATEUR = "sporteo_app";
    private static final String MOT_DE_PASSE = "Sporteo2026!";

    private static final String URL = "jdbc:mysql://" + HOTE + ":" + PORT + "/" + BASE
            + "?useSSL=false&useUnicode=true&characterEncoding=UTF-8&serverTimezone=Europe/Paris";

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
}
