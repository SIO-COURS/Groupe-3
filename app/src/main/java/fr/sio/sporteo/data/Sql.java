package fr.sio.sporteo.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Petits outils pour écrire les requêtes sans répéter le même code partout.
 * Toutes les valeurs passent par des « ? » (requêtes préparées) : jamais de texte saisi
 * collé dans le SQL, ce qui empêche l'injection SQL (ENF-03).
 */
public final class Sql {

    private Sql() {
    }

    /** Transforme la ligne courante d'un résultat SQL en objet Java. */
    public interface Lecteur<T> {
        T lire(ResultSet rs) throws SQLException;
    }

    /** Prépare la requête et remplace les « ? » dans l'ordre. */
    public static PreparedStatement preparer(Connection c, String sql, Object... params) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        for (int i = 0; i < params.length; i++) {
            ps.setObject(i + 1, params[i]);
        }
        return ps;
    }

    /** Toutes les lignes d'un SELECT, avec une connexion déjà ouverte (utile dans une transaction). */
    public static <T> List<T> lister(Connection c, String sql, Lecteur<T> lecteur, Object... params)
            throws SQLException {
        List<T> liste = new ArrayList<>();
        try (PreparedStatement ps = preparer(c, sql, params); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(lecteur.lire(rs));
            }
        }
        return liste;
    }

    /** Toutes les lignes d'un SELECT : ouvre une connexion, lit, referme. */
    public static <T> List<T> lister(String sql, Lecteur<T> lecteur, Object... params) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return lister(c, sql, lecteur, params);
        }
    }

    /** La première ligne d'un SELECT, ou null s'il n'y en a aucune. */
    public static <T> T premier(Connection c, String sql, Lecteur<T> lecteur, Object... params)
            throws SQLException {
        List<T> liste = lister(c, sql, lecteur, params);
        return liste.isEmpty() ? null : liste.get(0);
    }

    /** La première ligne du résultat (ou null), avec sa propre connexion. */
    public static <T> T premier(String sql, Lecteur<T> lecteur, Object... params) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return premier(c, sql, lecteur, params);
        }
    }

    /** INSERT / UPDATE / DELETE : renvoie le nombre de lignes touchées. */
    public static int executer(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = preparer(c, sql, params)) {
            return ps.executeUpdate();
        }
    }

    /** INSERT / UPDATE / DELETE avec sa propre connexion : renvoie le nombre de lignes touchées. */
    public static int executer(String sql, Object... params) throws SQLException {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            return executer(c, sql, params);
        }
    }

    /** INSERT dans une table à identifiant automatique : renvoie l'identifiant créé. */
    public static int inserer(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = preparer(c, sql, params)) {
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                if (cles.next()) {
                    return cles.getInt(1);
                }
            }
        }
        throw new SQLException("Aucun identifiant renvoyé par l'insertion");
    }
}
