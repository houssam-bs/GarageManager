package com.garagemanager.dao;

import com.garagemanager.database.Database;
import com.garagemanager.model.Notification;
import com.garagemanager.model.NotificationType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDao {

    public List<Notification> findByRecipient(int userId, int limit) throws SQLException {
        String sql = "SELECT n.id, n.repair_id, n.type, n.message, n.created_at, n.read_at, a.full_name AS author "
                   + "FROM notifications n JOIN app_users a ON a.id = n.author_id "
                   + "WHERE n.recipient_id = ? ORDER BY n.created_at DESC, n.id DESC LIMIT ?";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            List<Notification> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getLong("id"));
                    n.setRepairId(rs.getInt("repair_id"));
                    n.setType(NotificationType.valueOf(rs.getString("type")));
                    n.setMessage(rs.getString("message"));
                    n.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    n.setRead(rs.getTimestamp("read_at") != null);
                    n.setAuthorName(rs.getString("author"));
                    out.add(n);
                }
            }
            return out;
        }
    }

    public int countUnread(int userId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT COUNT(*) FROM notifications WHERE recipient_id = ? AND read_at IS NULL")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Previent tous les Responsables actifs (sauf l'auteur) d'un changement fait par un employe. */
    public void notifyResponsables(int authorId, int repairId, NotificationType type, String message) throws SQLException {
        String sql = "INSERT INTO notifications(recipient_id, author_id, repair_id, type, message) "
                   + "SELECT id, ?, ?, ?, ? FROM app_users WHERE role = 'RESPONSABLE' AND active AND id <> ?";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, authorId);
            ps.setInt(2, repairId);
            ps.setString(3, type.name());
            ps.setString(4, message);
            ps.setInt(5, authorId);
            ps.executeUpdate();
        }
    }

    /** Marque comme lue (le destinataire doit etre le proprietaire : on ne lit pas les notifications des autres). */
    public void markRead(long id, int userId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("UPDATE notifications SET read_at = NOW() WHERE id = ? AND recipient_id = ? AND read_at IS NULL")) {
            ps.setLong(1, id);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void markAllRead(int userId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("UPDATE notifications SET read_at = NOW() WHERE recipient_id = ? AND read_at IS NULL")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
}
