package com.garagemanager.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Connexion JDBC au PostgreSQL Supabase. */
public final class Database {
    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                throw new IOException("Le fichier /db.properties est introuvable dans le classpath.");
            }
            PROPS.load(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Impossible de charger db.properties : " + e.getMessage());
        }
    }

    private Database() {}

    private static String required(String key) {
        String value = PROPS.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalStateException("Propriété manquante dans db.properties : " + key);
        }
        return value.trim();
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                required("db.url"),
                required("db.user"),
                required("db.password"));
    }
}
