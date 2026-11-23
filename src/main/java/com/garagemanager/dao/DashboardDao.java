package com.garagemanager.dao;

import com.garagemanager.database.Database;

import java.sql.*;
import java.util.HashMap;
import java.util.Map;

/** Compteurs du tableau de bord. */
public class DashboardDao {

    public int countClients() throws SQLException { return count("SELECT count(*) FROM clients"); }

    public int countVehicles() throws SQLException { return count("SELECT count(*) FROM vehicles"); }

    /** Nombre de reparations par statut (les statuts absents n'apparaissent pas). */
    public Map<String, Integer> repairsByStatus() throws SQLException {
        Map<String, Integer> out = new HashMap<>();
        try (Connection cn = Database.getConnection(); Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT status, count(*) FROM repairs GROUP BY status")) {
            while (rs.next()) out.put(rs.getString(1), rs.getInt(2));
        }
        return out;
    }

    private static int count(String sql) throws SQLException {
        try (Connection cn = Database.getConnection(); Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
