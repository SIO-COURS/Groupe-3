package fr.sio.sporteo.data;

import java.sql.SQLException;

/**
 * Levée quand on veut retirer plus d'articles qu'il n'en reste (vente, commande, ajustement).
 * L'opération entière est alors annulée (rollback) : c'est la règle « zéro survente » (ENF-01).
 */
public class StockInsuffisantException extends SQLException {
    public StockInsuffisantException(String message) {
        super(message);
    }
}
