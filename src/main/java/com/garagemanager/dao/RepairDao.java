package com.garagemanager.dao;

import com.garagemanager.database.Database;
import com.garagemanager.model.Repair;
import java.sql.*;
import java.util.*;

public class RepairDao {
    private static final String SELECT =
        "SELECT r.id,r.vehicle_id,r.received_date,r.mileage,r.problem,r.diagnosis,r.status,r.delivered_date," +
        "v.plate,(v.brand || ' ' || v.model) AS vehicle_label,c.full_name AS client_name," +
        "(SELECT string_agg(u.full_name, ', ' ORDER BY u.full_name) FROM repair_assignments ra " +
        " JOIN app_users u ON u.id=ra.employee_id WHERE ra.repair_id=r.id) AS assignees " +
        "FROM repairs r JOIN vehicles v ON v.id=r.vehicle_id JOIN clients c ON c.id=v.client_id ";

    /** @param employeeId 0 = toutes les reparations (Responsable) ; sinon seulement celles affectees a cet employe */
    public List<Repair> search(String query, String status, int employeeId) throws SQLException {
        String q = "%" + (query == null ? "" : query.trim().toLowerCase()
            .replace("\\","\\\\").replace("%","\\%").replace("_","\\_")) + "%";
        String sql = SELECT + "WHERE (?='' OR lower(v.plate) LIKE ? OR lower(v.brand) LIKE ? " +
            "OR lower(v.model) LIKE ? OR lower(c.full_name) LIKE ? OR lower(r.problem) LIKE ?) " +
            "AND (?='' OR r.status=?) " + assignedClause(employeeId) +
            "ORDER BY r.received_date DESC,r.id DESC";
        try (Connection cn=Database.getConnection(); PreparedStatement ps=cn.prepareStatement(sql)) {
            ps.setString(1, query == null ? "" : query.trim());
            for (int i=2;i<=6;i++) ps.setString(i,q);
            ps.setString(7,status == null ? "" : status);
            ps.setString(8,status == null ? "" : status);
            if (employeeId > 0) ps.setInt(9, employeeId);
            return readList(ps);
        }
    }

    /** Dernieres reparations seulement : evite de charger toute la table pour le tableau de bord. */
    public List<Repair> recent(int limit) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(SELECT + "ORDER BY r.received_date DESC,r.id DESC LIMIT ?")) {
            ps.setInt(1, Math.max(1, Math.min(limit, 100)));
            return readList(ps);
        }
    }

    /** Historique d'un vehicule ; employeeId > 0 = seulement les reparations auxquelles cet employe participe. */
    public List<Repair> historyByVehicle(int vehicleId, int employeeId) throws SQLException {
        try (Connection cn=Database.getConnection();
             PreparedStatement ps=cn.prepareStatement(SELECT+"WHERE r.vehicle_id=? "+assignedClause(employeeId)
                 +"ORDER BY r.received_date DESC,r.id DESC")) {
            ps.setInt(1,vehicleId);
            if (employeeId > 0) ps.setInt(2, employeeId);
            return readList(ps);
        }
    }

    public java.util.Optional<Repair> findById(int id) throws SQLException {
        try (Connection cn=Database.getConnection(); PreparedStatement ps=cn.prepareStatement(SELECT+"WHERE r.id=?")) {
            ps.setInt(1,id);
            List<Repair> l=readList(ps);
            return l.isEmpty()?java.util.Optional.empty():java.util.Optional.of(l.get(0));
        }
    }

    /** Fragment SQL (avec un parametre ?) restreignant aux reparations affectees a l'employe. */
    private static String assignedClause(int employeeId) {
        return employeeId > 0
            ? "AND EXISTS (SELECT 1 FROM repair_assignments ra WHERE ra.repair_id=r.id AND ra.employee_id=?) "
            : "";
    }

    /** Mise a jour limitee au diagnostic et au statut (ce que l'employe a le droit de modifier). */
    public void updateDiagnosisAndStatus(int id, String diagnosis, String status, java.time.LocalDate deliveredDate) throws SQLException {
        String sql="UPDATE repairs SET diagnosis=?, status=?, delivered_date=? WHERE id=?";
        try(Connection cn=Database.getConnection(); PreparedStatement ps=cn.prepareStatement(sql)) {
            ps.setString(1,diagnosis); ps.setString(2,status);
            if(deliveredDate==null) ps.setNull(3,Types.DATE); else ps.setDate(3,java.sql.Date.valueOf(deliveredDate));
            ps.setInt(4,id); ps.executeUpdate();
        }
    }

    public int insert(Repair r) throws SQLException {
        String sql="INSERT INTO repairs(vehicle_id,received_date,mileage,problem,diagnosis,status,delivered_date) VALUES(?,?,?,?,?,?,?) RETURNING id";
        try(Connection cn=Database.getConnection(); PreparedStatement ps=cn.prepareStatement(sql)) {
            bind(ps,r);
            if(r.getDeliveredDate()==null) ps.setNull(7,Types.DATE); else ps.setDate(7,java.sql.Date.valueOf(r.getDeliveredDate()));
            try(ResultSet rs=ps.executeQuery()){ rs.next(); return rs.getInt(1); }
        }
    }

    public void update(Repair r) throws SQLException {
        String sql="UPDATE repairs SET vehicle_id=?,received_date=?,mileage=?,problem=?,diagnosis=?,status=?,delivered_date=? WHERE id=?";
        try(Connection cn=Database.getConnection(); PreparedStatement ps=cn.prepareStatement(sql)) {
            ps.setInt(1,r.getVehicleId()); ps.setDate(2,java.sql.Date.valueOf(r.getReceivedDate()));
            ps.setInt(3,r.getMileage()); ps.setString(4,r.getProblem());
            ps.setString(5,r.getDiagnosis()); ps.setString(6,r.getStatus());
            if(r.getDeliveredDate()==null) ps.setNull(7,Types.DATE); else ps.setDate(7,java.sql.Date.valueOf(r.getDeliveredDate()));
            ps.setInt(8,r.getId()); ps.executeUpdate();
        }
    }

    public void updateStatus(int id, String status, java.time.LocalDate deliveredDate) throws SQLException {
        String sql="UPDATE repairs SET status=?, delivered_date=? WHERE id=?";
        try(Connection cn=Database.getConnection(); PreparedStatement ps=cn.prepareStatement(sql)) {
            ps.setString(1,status);
            if(deliveredDate==null) ps.setNull(2,Types.DATE); else ps.setDate(2,java.sql.Date.valueOf(deliveredDate));
            ps.setInt(3,id); ps.executeUpdate();
        }
    }

    /** Statut courant d'une reparation, ou empty si elle n'existe plus. */
    public Optional<String> findStatus(int id) throws SQLException {
        try (Connection cn=Database.getConnection(); PreparedStatement ps=cn.prepareStatement("SELECT status FROM repairs WHERE id=?")) {
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()){ return rs.next()?Optional.of(rs.getString(1)):Optional.empty(); }
        }
    }

    private static void bind(PreparedStatement ps, Repair r) throws SQLException {
        ps.setInt(1,r.getVehicleId()); ps.setDate(2,java.sql.Date.valueOf(r.getReceivedDate()));
        ps.setInt(3,r.getMileage()); ps.setString(4,r.getProblem());
        ps.setString(5,r.getDiagnosis()); ps.setString(6,r.getStatus());
    }

    private static List<Repair> readList(PreparedStatement ps) throws SQLException {
        List<Repair> list=new ArrayList<>();
        try(ResultSet rs=ps.executeQuery()) { while(rs.next()) {
            Repair r=new Repair(); r.setId(rs.getInt("id")); r.setVehicleId(rs.getInt("vehicle_id"));
            r.setReceivedDate(rs.getDate("received_date").toLocalDate()); r.setMileage(rs.getInt("mileage"));
            r.setProblem(rs.getString("problem")); r.setDiagnosis(rs.getString("diagnosis"));
            r.setStatus(rs.getString("status")); java.sql.Date d=rs.getDate("delivered_date");
            r.setDeliveredDate(d==null?null:d.toLocalDate()); r.setPlate(rs.getString("plate"));
            r.setVehicleLabel(rs.getString("vehicle_label")); r.setClientName(rs.getString("client_name"));
            r.setAssignees(rs.getString("assignees"));
            list.add(r);
        }}
        return list;
    }
}
