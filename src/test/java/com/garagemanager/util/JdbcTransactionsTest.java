package com.garagemanager.util;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class JdbcTransactionsTest {
    @Test
    void rollbackFailureIsSuppressedOnOriginalFailure() {
        SQLException rollbackFailure = new SQLException("rollback failed");
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> {
                    if ("rollback".equals(method.getName())) throw rollbackFailure;
                    return null;
                });
        SQLException original = new SQLException("update failed");

        JdbcTransactions.rollback(connection, original);

        assertEquals(1, original.getSuppressed().length);
        assertSame(rollbackFailure, original.getSuppressed()[0]);
    }

    @Test
    void successfulRollbackDoesNotAlterOriginalFailure() {
        Connection connection = (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(), new Class<?>[]{Connection.class},
                (proxy, method, args) -> null);
        SQLException original = new SQLException("update failed");

        JdbcTransactions.rollback(connection, original);

        assertEquals(0, original.getSuppressed().length);
    }
}
