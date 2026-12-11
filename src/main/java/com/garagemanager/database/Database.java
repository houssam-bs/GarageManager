package com.garagemanager.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import com.garagemanager.util.Session;
import java.util.Properties;

/** Connexion JDBC au PostgreSQL Supabase. */
public final class Database {
    private static final Properties PROPS = new Properties();
    private static volatile boolean roleVerified;

    private static volatile boolean propertiesLoaded;

    private static synchronized void loadProperties() throws SQLException {
        if (propertiesLoaded) return;
        try (InputStream in = Database.class.getResourceAsStream("/db.properties")) {
            if (in == null) {
                // Les tests Testcontainers fournissent une configuration JDBC complete
                // en proprietes systeme et n'ont donc pas besoin du fichier local ignore.
                boolean testConfigurationPresent =
                        hasSystemProperty("garagemanager.db.url")
                        && hasSystemProperty("garagemanager.db.user")
                        && hasSystemProperty("garagemanager.db.password");
                if (!testConfigurationPresent) {
                    throw new SQLException("Le fichier /db.properties est introuvable dans le classpath.", "08001");
                }
            } else {
                PROPS.load(in);
            }
            propertiesLoaded = true;
        } catch (IOException e) {
            throw new SQLException("Impossible de charger db.properties.", "08001", e);
        }
    }

    private Database() {}

    private static boolean hasSystemProperty(String key) {
        String value = System.getProperty(key);
        return value != null && !value.trim().isEmpty();
    }

    private static String required(String key) throws SQLException {
        // Overrides explicites utiles aux tests d'integration ; en production,
        // les valeurs proviennent exclusivement de /db.properties.
        String overrideKey = switch (key) {
            case "db.url" -> "garagemanager.db.url";
            case "db.user" -> "garagemanager.db.user";
            case "db.password" -> "garagemanager.db.password";
            default -> null;
        };
        String value = overrideKey == null ? null : System.getProperty(overrideKey);
        if (value == null || value.trim().isEmpty()) value = PROPS.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new SQLException("Propriété manquante dans db.properties : " + key, "08001");
        }
        return value.trim();
    }

    public static Connection getConnection() throws SQLException {
        loadProperties();
        Connection cn = DriverManager.getConnection(
                required("db.url"),
                required("db.user"),
                required("db.password"));
        try {
            verifyApplicationRole(cn);
            try (PreparedStatement ps = cn.prepareStatement("SELECT set_config('app.current_garage_id', ?, false)")) {
                long garageId = Session.currentGarageId();
                ps.setString(1, garageId > 0 ? Long.toString(garageId) : "");
                ps.execute();
            }
            return cn;
        } catch (SQLException | RuntimeException ex) {
            try { cn.close(); } catch (SQLException ignored) { }
            throw ex;
        }
    }

    /** Refuse un compte PostgreSQL superuser/BYPASSRLS : il ignorerait les politiques d'isolation. */
    private static void verifyApplicationRole(Connection cn) throws SQLException {
        if (roleVerified) return;
        synchronized (Database.class) {
            if (roleVerified) return;
            try (PreparedStatement ps = cn.prepareStatement(
                    "SELECT rolsuper OR rolbypassrls FROM pg_roles WHERE rolname = current_user");
                 ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getBoolean(1)) {
                    throw new SQLException("Le compte JDBC doit être un rôle applicatif PostgreSQL sans SUPERUSER ni BYPASSRLS (voir database/sql/step7_multi_garage.sql).", "42501");
                }
            }
            roleVerified = true;
        }
    }
}
