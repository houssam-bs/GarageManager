package com.garagemanager.dao;

import com.garagemanager.database.Database;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Statistiques du tableau de bord recuperees en une seule requete. */
public class DashboardDao {
    public record Stats(int clients, int vehicles, int partAlerts, Map<String, Integer> repairsByStatus,
                        BigDecimal revenue, BigDecimal expenses) {}

    public Stats overview(LocalDate from, LocalDate to) throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM clients) AS clients, "
                + "(SELECT COUNT(*) FROM vehicles) AS vehicles, "
                + "(SELECT COUNT(*) FROM parts WHERE quantity <= min_threshold) AS part_alerts, "
                + "(SELECT COUNT(*) FROM repairs WHERE status='RECEPTION') AS reception, "
                + "(SELECT COUNT(*) FROM repairs WHERE status='DIAGNOSTIC') AS diagnostic, "
                + "(SELECT COUNT(*) FROM repairs WHERE status='ATTENTE_PIECES') AS attente_pieces, "
                + "(SELECT COUNT(*) FROM repairs WHERE status='EN_COURS') AS en_cours, "
                + "(SELECT COUNT(*) FROM repairs WHERE status='TERMINEE') AS terminee, "
                + "(SELECT COUNT(*) FROM repairs WHERE status='LIVREE') AS livree, "
                + "(SELECT COALESCE(SUM(amount),0) FROM payments WHERE paid_at >= ? AND paid_at <= ?) AS revenue, "
                + "(SELECT COALESCE(SUM(amount),0) FROM expenses WHERE spent_at >= ? AND spent_at <= ?) AS expenses";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            ps.setDate(3, Date.valueOf(from));
            ps.setDate(4, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                Map<String, Integer> statuses = new LinkedHashMap<>();
                statuses.put("RECEPTION", rs.getInt("reception"));
                statuses.put("DIAGNOSTIC", rs.getInt("diagnostic"));
                statuses.put("ATTENTE_PIECES", rs.getInt("attente_pieces"));
                statuses.put("EN_COURS", rs.getInt("en_cours"));
                statuses.put("TERMINEE", rs.getInt("terminee"));
                statuses.put("LIVREE", rs.getInt("livree"));
                return new Stats(rs.getInt("clients"), rs.getInt("vehicles"), rs.getInt("part_alerts"),
                        statuses, rs.getBigDecimal("revenue"), rs.getBigDecimal("expenses"));
            }
        }
    }
}
