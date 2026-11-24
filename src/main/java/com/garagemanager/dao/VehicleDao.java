package com.garagemanager.dao;

import com.garagemanager.database.Database;
import com.garagemanager.model.Vehicle;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VehicleDao {

    private static final String SELECT =
            "SELECT v.id, v.client_id, c.full_name AS client_name, v.plate, v.brand, v.model, v.mileage, v.notes "
          + "FROM vehicles v JOIN clients c ON c.id = v.client_id ";

    /** Recherche par plaque, marque, modele ou proprietaire ; clientId <= 0 = tous les clients. */
    public List<Vehicle> search(String query, int clientId) throws SQLException {
        String q = "%" + (query == null ? "" : query.trim().toLowerCase()) + "%";
        String sql = SELECT
                + "WHERE (lower(v.plate) LIKE ? OR lower(v.brand) LIKE ? OR lower(v.model) LIKE ? "
                + "OR lower(c.full_name) LIKE ?) "
                + (clientId > 0 ? "AND v.client_id = ? " : "")
                + "ORDER BY v.plate";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, q);
            ps.setString(2, q);
            ps.setString(3, q);
            ps.setString(4, q);
            if (clientId > 0) ps.setInt(5, clientId);
            List<Vehicle> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
            return out;
        }
    }

    public int insert(Vehicle v) throws SQLException {
        String sql = "INSERT INTO vehicles (client_id, plate, brand, model, mileage, notes) "
                   + "VALUES (?,?,?,?,?,?) RETURNING id";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, v);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void update(Vehicle v) throws SQLException {
        String sql = "UPDATE vehicles SET client_id=?, plate=?, brand=?, model=?, mileage=?, notes=? WHERE id=?";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, v);
            ps.setInt(7, v.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM vehicles WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, Vehicle v) throws SQLException {
        ps.setInt(1, v.getClientId());
        ps.setString(2, v.getPlate());
        ps.setString(3, v.getBrand());
        ps.setString(4, v.getModel());
        ps.setInt(5, v.getMileage());
        ps.setString(6, v.getNotes());
    }

    private static Vehicle map(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle();
        v.setId(rs.getInt("id"));
        v.setClientId(rs.getInt("client_id"));
        v.setClientName(rs.getString("client_name"));
        v.setPlate(rs.getString("plate"));
        v.setBrand(rs.getString("brand"));
        v.setModel(rs.getString("model"));
        v.setMileage(rs.getInt("mileage"));
        v.setNotes(rs.getString("notes"));
        return v;
    }
}
