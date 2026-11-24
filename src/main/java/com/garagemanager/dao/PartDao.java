package com.garagemanager.dao;

import com.garagemanager.database.Database;
import com.garagemanager.model.Part;
import com.garagemanager.util.SqlUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PartDao {
    private static final String SELECT =
        "SELECT id, reference, name, category, price, quantity, min_threshold FROM parts ";

    /**
     * @param category  categorie exacte, ou null/vide pour toutes
     * @param alertOnly vrai = seulement les pieces dont le stock a atteint le seuil minimal
     */
    public List<Part> search(String query, String category, boolean alertOnly) throws SQLException {
        String sql = SELECT
            + "WHERE (reference ILIKE ? OR name ILIKE ? OR COALESCE(category,'') ILIKE ?) "
            + (category == null || category.isBlank() ? "" : "AND category = ? ")
            + (alertOnly ? "AND quantity <= min_threshold " : "")
            + "ORDER BY reference";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            String like = SqlUtil.contains(query);
            int i = 1;
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            if (category != null && !category.isBlank()) ps.setString(i, category);
            List<Part> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
            return out;
        }
    }

    public Optional<Part> findById(int id) throws SQLException {
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(SELECT + "WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public int insert(Part p) throws SQLException {
        String sql = "INSERT INTO parts(reference,name,category,price,quantity,min_threshold) VALUES(?,?,?,?,?,?) RETURNING id";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void update(Part p) throws SQLException {
        String sql = "UPDATE parts SET reference=?,name=?,category=?,price=?,quantity=?,min_threshold=? WHERE id=?";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, p);
            ps.setInt(7, p.getId());
            ps.executeUpdate();
        }
    }

    /** Nombre de pieces a signaler (pastille sur l'onglet Pieces). */
    public int countAlerts() throws SQLException {
        try (Connection cn = Database.getConnection(); Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM parts WHERE quantity <= min_threshold")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static void bind(PreparedStatement ps, Part p) throws SQLException {
        ps.setString(1, p.getReference());
        ps.setString(2, p.getName());
        ps.setString(3, p.getCategory());
        ps.setBigDecimal(4, p.getPrice());
        ps.setInt(5, p.getQuantity());
        ps.setInt(6, p.getMinThreshold());
    }

    static Part map(ResultSet rs) throws SQLException {
        Part p = new Part();
        p.setId(rs.getInt("id"));
        p.setReference(rs.getString("reference"));
        p.setName(rs.getString("name"));
        p.setCategory(rs.getString("category"));
        p.setPrice(rs.getBigDecimal("price"));
        p.setQuantity(rs.getInt("quantity"));
        p.setMinThreshold(rs.getInt("min_threshold"));
        return p;
    }
}
