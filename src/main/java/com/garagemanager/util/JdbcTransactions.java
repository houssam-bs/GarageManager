package com.garagemanager.util;

import java.sql.Connection;
import java.sql.SQLException;

/** Helpers JDBC pour conserver l'erreur initiale lorsqu'un rollback echoue aussi. */
public final class JdbcTransactions {
    private JdbcTransactions() {}

    public static void rollback(Connection connection, Throwable original) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            original.addSuppressed(rollbackError);
        }
    }
}
