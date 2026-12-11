package com.garagemanager.dao;

import com.garagemanager.util.JdbcTransactions;
import com.garagemanager.database.Database;
import com.garagemanager.model.AssignmentChange;

import java.sql.*;
import java.util.*;

/** Affectation des employes aux reparations (plusieurs employes par reparation, plusieurs reparations par employe). */
public class RepairAssignmentDao {

    public Set<Integer> findEmployeeIds(int repairId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT employee_id FROM repair_assignments WHERE repair_id = ?")) {
            ps.setInt(1, repairId);
            Set<Integer> ids = new LinkedHashSet<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt(1));
            }
            return ids;
        }
    }

    public boolean isAssigned(int repairId, int employeeId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM repair_assignments WHERE repair_id = ? AND employee_id = ?")) {
            ps.setInt(1, repairId);
            ps.setInt(2, employeeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Remplace l'ensemble des employes affectes. Une seule transaction : nouvelles affectations enregistrees
     * (qui, quand) et notification "affectation" envoyee a chaque employe ajoute, ou rien du tout.
     */
    public AssignmentChange replace(int repairId, Collection<Integer> wanted, int assignedBy, String notificationMessage) throws SQLException {
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                Set<Integer> current = new LinkedHashSet<>();
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT employee_id FROM repair_assignments WHERE repair_id = ? FOR UPDATE")) {
                    ps.setInt(1, repairId);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) current.add(rs.getInt(1));
                    }
                }
                List<Integer> added = new ArrayList<>(), removed = new ArrayList<>();
                for (Integer id : wanted) if (!current.contains(id)) added.add(id);
                for (Integer id : current) if (!wanted.contains(id)) removed.add(id);

                for (Integer id : removed) {
                    try (PreparedStatement ps = cn.prepareStatement("DELETE FROM repair_assignments WHERE repair_id=? AND employee_id=?")) {
                        ps.setInt(1, repairId);
                        ps.setInt(2, id);
                        ps.executeUpdate();
                    }
                }
                for (Integer id : added) {
                    try (PreparedStatement ps = cn.prepareStatement(
                            "INSERT INTO repair_assignments(repair_id, employee_id, assigned_by) VALUES(?,?,?)")) {
                        ps.setInt(1, repairId);
                        ps.setInt(2, id);
                        ps.setInt(3, assignedBy);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = cn.prepareStatement(
                            "INSERT INTO notifications(recipient_id, author_id, repair_id, type, message) VALUES(?,?,?,'ASSIGNMENT',?)")) {
                        ps.setInt(1, id);
                        ps.setInt(2, assignedBy);
                        ps.setInt(3, repairId);
                        ps.setString(4, notificationMessage);
                        ps.executeUpdate();
                    }
                }
                cn.commit();
                return new AssignmentChange(added, removed);
            } catch (SQLException | RuntimeException e) {
                JdbcTransactions.rollback(cn, e);
                throw e;
            }
        }
    }
}
