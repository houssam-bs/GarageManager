package com.garagemanager.dao;

import com.garagemanager.database.Database;
import com.garagemanager.model.Client;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClientDao {

    private static final String SELECT =
            "SELECT c.id, c.full_name, c.phone, c.email, c.address, c.created_at, "
          + "(SELECT COUNT(*) FROM vehicles v WHERE v.client_id = c.id) AS vehicle_count "
          + "FROM clients c ";

    /** Recherche par nom, telephone ou email ; texte vide = tous les clients. */
    public List<Client> search(String query) throws SQLException {
        String q = "%" + (query == null ? "" : query.trim().toLowerCase()) + "%";
        String sql = SELECT
                + "WHERE lower(c.full_name) LIKE ? OR lower(COALESCE(c.phone,'')) LIKE ? "
                + "OR lower(COALESCE(c.email,'')) LIKE ? ORDER BY lower(c.full_name)";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, q);
            ps.setString(2, q);
            ps.setString(3, q);
            List<Client> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
            return out;
        }
    }

    public int insert(Client c) throws SQLException {
        String sql = "INSERT INTO clients (full_name, phone, email, address) VALUES (?,?,?,?) RETURNING id";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, c);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void update(Client c) throws SQLException {
        String sql = "UPDATE clients SET full_name=?, phone=?, email=?, address=? WHERE id=?";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, c);
            ps.setInt(5, c.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM clients WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static void bind(PreparedStatement ps, Client c) throws SQLException {
        ps.setString(1, c.getFullName());
        ps.setString(2, c.getPhone());
        ps.setString(3, c.getEmail());
        ps.setString(4, c.getAddress());
    }

    private static Client map(ResultSet rs) throws SQLException {
        Client c = new Client();
        c.setId(rs.getInt("id"));
        c.setFullName(rs.getString("full_name"));
        c.setPhone(rs.getString("phone"));
        c.setEmail(rs.getString("email"));
        c.setAddress(rs.getString("address"));
        Timestamp ts = rs.getTimestamp("created_at");
        if (ts != null) c.setCreatedAt(ts.toLocalDateTime());
        c.setVehicleCount(rs.getInt("vehicle_count"));
        return c;
    }
}
