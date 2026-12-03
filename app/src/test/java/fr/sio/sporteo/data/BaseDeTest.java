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
 * Les valeurs attendues viennent des scripts de app/Script bdd (comptes.sql et les produits fixes
 * de outils/generer_donnees.py : Pegasus 42 et Gel-Nimbus 28 gardent toujours le même stock).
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

    protected static int compter(String sql, Object... params) throws SQLException {
        Integer n = Sql.premier(sql, rs -> rs.getInt(1), params);
        return n == null ? 0 : n;
    }

    // Les comptes de test (comptes.sql)
    protected static final int ROOT = 1;
    protected static final int VENDEUR_PARIS = 2;     // Julien Moreau
    protected static final int VENDEUR_LYON = 3;      // Camille Roux
    protected static final int CLIENT_PARIS = 4;      // Léa Dubois, magasin préféré : Paris
    protected static final int CLIENT_LYON = 5;       // Hugo Lambert, magasin préféré : Lyon
    protected static final String MDP_VENDEUR = "Vendeur2026";
    protected static final String MDP_CLIENT = "Client2026";

    protected static final int PARIS = 1;
    protected static final int LYON = 2;

    // Produits fixes (outils/produits_reels.py, en tête) : leur stock ne bouge jamais dans l'historique simulé
    // n° 1 Nike Pegasus 42 : 139,99 € TTC = 116,66 € HT ; n° 2 Asics Gel-Nimbus 28 : 134,99 € TTC
    protected static final int PEGASUS = 1;
    protected static final int NIMBUS = 2;
    protected static final int PEGASUS_42_NOIR = 3;     // 8 à Paris, 4 à Lyon
    protected static final int NIMBUS_41_BLEU = 9;    // 6 à Paris, 0 à Lyon
    protected static final int NIMBUS_42_BLEU = 10;   // rupture partout
}
