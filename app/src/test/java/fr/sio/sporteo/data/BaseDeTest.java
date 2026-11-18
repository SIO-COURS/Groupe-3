package fr.sio.sporteo.data;

import static org.junit.Assume.assumeTrue;

import org.junit.BeforeClass;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Base commune des tests qui parlent à la VRAIE base MySQL (Docker ou WAMP).
 *
 * Deux règles pour ne jamais abîmer la base de démo :
 *  1. Si la base n'est pas joignable, les tests sont « ignorés » (et non en échec) :
 *     un coéquipier sans Docker peut quand même lancer les autres tests.
 *  2. Les tests qui MODIFIENT la base passent par enTransactionAnnulee(...) :
 *     on fait l'opération pour de vrai, on vérifie, puis on ANNULE tout (rollback).
 *     La base retrouve exactement son état de départ.
 *
 * Les chiffres attendus sont ceux du jeu de test de l'équipe (sporteo_mlr1.sql),
 * SANS le fichier facultatif catalogue_enrichi.sql.
 */
public abstract class BaseDeTest {

    @BeforeClass
    public static void verifierQueLaBaseEstLancee() {
        boolean joignable;
        try (Connection c = BaseDeDonnees.getConnexion()) {
            joignable = c.isValid(3);
        } catch (SQLException e) {
            joignable = false;
        }
        assumeTrue("Base MySQL injoignable : lance Docker Desktop (ou WAMP) pour exécuter ce test", joignable);
    }

    /** Un test qui reçoit une connexion « brouillon ». */
    protected interface Brouillon {
        void executer(Connection c) throws Exception;
    }

    /** Exécute le test dans une transaction toujours annulée à la fin. */
    protected static void enTransactionAnnulee(Brouillon test) throws Exception {
        try (Connection c = BaseDeDonnees.getConnexion()) {
            c.setAutoCommit(false);
            try {
                test.executer(c);
            } finally {
                c.rollback();
            }
        }
    }

    /** Quantité en stock d'une variante dans un magasin, lue avec la connexion du test. */
    protected static int stock(Connection c, int idMagasin, int idVariante) throws SQLException {
        Integer q = Sql.premier(c, "SELECT QUANTITE FROM STOCK WHERE ID_MAGASIN = ? AND ID_VARIANT = ?",
                rs -> rs.getInt(1), idMagasin, idVariante);
        return q == null ? 0 : q;
    }

    protected static int compter(Connection c, String sql, Object... params) throws SQLException {
        Integer n = Sql.premier(c, sql, rs -> rs.getInt(1), params);
        return n == null ? 0 : n;
    }

    // Identifiants du jeu de test (sporteo_mlr1.sql)
    protected static final int PARIS = 1;
    protected static final int LYON = 2;
    protected static final int EMMA = 5;            // cliente
    protected static final int SOPHIE = 3;          // vendeuse à Paris
    protected static final int LUCAS = 4;           // vendeur à Lyon
    protected static final int ROAD_PRO_42_NOIR = 1;
    protected static final int RUN_LIGHT_42_BLEU = 5;
}
