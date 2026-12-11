package com.garagemanager.dao;

import com.garagemanager.util.JdbcTransactions;
import com.garagemanager.database.Database;
import com.garagemanager.model.*;
import com.garagemanager.util.SqlUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InvoiceDao {

    private static final String SELECT =
        "SELECT i.id, i.number, i.repair_id, i.invoice_date, i.labour_amount, i.labour_description, "
      + "       v.plate, (v.brand || ' ' || v.model) AS vehicle_label, c.id AS client_id, c.full_name AS client_name, "
      + "       COALESCE((SELECT SUM(ip.quantity * ip.unit_price) FROM invoice_parts ip WHERE ip.invoice_id = i.id), 0) AS parts_total, "
      + "       COALESCE((SELECT SUM(p.amount) FROM payments p WHERE p.invoice_id = i.id), 0) AS paid_total "
      + "FROM invoices i JOIN repairs r ON r.id = i.repair_id "
      + "JOIN vehicles v ON v.id = r.vehicle_id JOIN clients c ON c.id = v.client_id ";

    /** Recherche par numero, plaque, client ou probleme ; filtres client (0 = tous) et periode (null = sans borne). */
    public List<Invoice> search(String query, int clientId, LocalDate from, LocalDate to) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            String like = SqlUtil.contains(query);
            sql.append("AND (i.number ILIKE ? OR v.plate ILIKE ? OR c.full_name ILIKE ? OR r.problem ILIKE ?) ");
            for (int k = 0; k < 4; k++) params.add(like);
        }
        if (clientId > 0) { sql.append("AND c.id = ? "); params.add(clientId); }
        if (from != null) { sql.append("AND i.invoice_date >= ? "); params.add(Date.valueOf(from)); }
        if (to != null)   { sql.append("AND i.invoice_date <= ? "); params.add(Date.valueOf(to)); }
        sql.append("ORDER BY i.invoice_date DESC, i.id DESC");
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql.toString())) {
            for (int k = 0; k < params.size(); k++) ps.setObject(k + 1, params.get(k));
            return readList(ps);
        }
    }

    public Optional<Invoice> findById(int id) throws SQLException {
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(SELECT + "WHERE i.id = ?")) {
            ps.setInt(1, id);
            List<Invoice> l = readList(ps);
            return l.isEmpty() ? Optional.empty() : Optional.of(l.get(0));
        }
    }

    public boolean existsForRepair(int repairId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT 1 FROM invoices WHERE repair_id = ?")) {
            ps.setInt(1, repairId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /** Reparations terminees ou livrees, sans facture, avec le total de leurs pieces. */
    public List<BillableRepair> findBillable() throws SQLException {
        String sql = "SELECT r.id, r.status, r.problem, v.plate, (v.brand || ' ' || v.model) AS vehicle_label, c.full_name AS client_name, "
                   + "       COALESCE((SELECT SUM(rp.quantity * rp.unit_price) FROM repair_parts rp WHERE rp.repair_id = r.id), 0) AS parts_total "
                   + "FROM repairs r JOIN vehicles v ON v.id = r.vehicle_id JOIN clients c ON c.id = v.client_id "
                   + "WHERE r.status IN ('TERMINEE','LIVREE') AND NOT EXISTS (SELECT 1 FROM invoices i WHERE i.repair_id = r.id) "
                   + "ORDER BY r.received_date DESC, r.id DESC";
        List<BillableRepair> out = new ArrayList<>();
        try (Connection cn = Database.getConnection(); Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Repair r = new Repair();
                r.setId(rs.getInt("id"));
                r.setStatus(rs.getString("status"));
                r.setProblem(rs.getString("problem"));
                r.setPlate(rs.getString("plate"));
                r.setVehicleLabel(rs.getString("vehicle_label"));
                r.setClientName(rs.getString("client_name"));
                out.add(new BillableRepair(r, rs.getBigDecimal("parts_total")));
            }
        }
        return out;
    }

    public List<InvoicePart> partsOf(int invoiceId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT reference, name, quantity, unit_price FROM invoice_parts WHERE invoice_id = ? ORDER BY id")) {
            ps.setInt(1, invoiceId);
            List<InvoicePart> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new InvoicePart(rs.getString(1), rs.getString(2), rs.getInt(3), rs.getBigDecimal(4)));
            }
            return out;
        }
    }

    public List<Payment> paymentsOf(int invoiceId) throws SQLException {
        String sql = "SELECT p.id, p.amount, p.method, p.paid_at, COALESCE(u.full_name, '—') AS author "
                   + "FROM payments p LEFT JOIN app_users u ON u.id = p.created_by WHERE p.invoice_id = ? ORDER BY p.paid_at, p.id";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            List<Payment> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(new Payment(rs.getInt("id"), rs.getBigDecimal("amount"),
                        PaymentMethod.valueOf(rs.getString("method")), rs.getDate("paid_at").toLocalDate(), rs.getString("author")));
            }
            return out;
        }
    }

    /**
     * Cree la facture et copie les pieces utilisees de la reparation, en UNE transaction.
     * Echoue (BusinessException cote service) si la reparation n'est pas terminee/livree ou deja facturee.
     *
     * @return l'id de la facture, ou 0 si la reparation n'est pas facturable
     */
    public int create(int repairId, BigDecimal labour, String labourDescription, int createdBy) throws SQLException {
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT 1 FROM repairs WHERE id = ? AND status IN ('TERMINEE','LIVREE') FOR UPDATE")) {
                    ps.setInt(1, repairId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { cn.rollback(); return 0; }
                    }
                }
                int id;
                String ins = "INSERT INTO invoices(number, repair_id, labour_amount, labour_description, created_by) VALUES("
                           + "'F-' || to_char(CURRENT_DATE,'YYYY') || '-' || lpad(nextval('invoice_number_seq')::text, 4, '0'), ?,?,?,?) RETURNING id";
                try (PreparedStatement ps = cn.prepareStatement(ins)) {
                    ps.setInt(1, repairId);
                    ps.setBigDecimal(2, labour);
                    ps.setString(3, labourDescription);
                    ps.setInt(4, createdBy);
                    try (ResultSet rs = ps.executeQuery()) { rs.next(); id = rs.getInt(1); }
                }
                String copy = "INSERT INTO invoice_parts(invoice_id, part_id, reference, name, quantity, unit_price) "
                            + "SELECT ?, p.id, p.reference, p.name, rp.quantity, rp.unit_price "
                            + "FROM repair_parts rp JOIN parts p ON p.id = rp.part_id WHERE rp.repair_id = ? ORDER BY rp.id";
                try (PreparedStatement ps = cn.prepareStatement(copy)) {
                    ps.setInt(1, id);
                    ps.setInt(2, repairId);
                    ps.executeUpdate();
                }
                cn.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                JdbcTransactions.rollback(cn, e);
                throw e;
            }
        }
    }

    /**
     * Enregistre un paiement. La facture est verrouillee (FOR UPDATE) le temps de verifier que le montant
     * ne depasse pas le reste a payer : deux paiements simultanes ne peuvent pas la sur-payer.
     *
     * @return false si le montant depasse le reste a payer (rien n'est enregistre)
     */
    public boolean addPayment(int invoiceId, BigDecimal amount, PaymentMethod method, LocalDate paidAt, int createdBy) throws SQLException {
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                BigDecimal remaining;
                String lock = "SELECT i.labour_amount "
                    + " + COALESCE((SELECT SUM(ip.quantity * ip.unit_price) FROM invoice_parts ip WHERE ip.invoice_id = i.id), 0) "
                    + " - COALESCE((SELECT SUM(p.amount) FROM payments p WHERE p.invoice_id = i.id), 0) "
                    + "FROM invoices i WHERE i.id = ? FOR UPDATE OF i";
                try (PreparedStatement ps = cn.prepareStatement(lock)) {
                    ps.setInt(1, invoiceId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { cn.rollback(); return false; }
                        remaining = rs.getBigDecimal(1);
                    }
                }
                if (amount.compareTo(remaining) > 0) { cn.rollback(); return false; }
                try (PreparedStatement ps = cn.prepareStatement(
                        "INSERT INTO payments(invoice_id, amount, method, paid_at, created_by) VALUES(?,?,?,?,?)")) {
                    ps.setInt(1, invoiceId);
                    ps.setBigDecimal(2, amount);
                    ps.setString(3, method.name());
                    ps.setDate(4, Date.valueOf(paidAt));
                    ps.setInt(5, createdBy);
                    ps.executeUpdate();
                }
                cn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                JdbcTransactions.rollback(cn, e);
                throw e;
            }
        }
    }

    private static List<Invoice> readList(PreparedStatement ps) throws SQLException {
        List<Invoice> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Invoice i = new Invoice();
                i.setId(rs.getInt("id"));
                i.setNumber(rs.getString("number"));
                i.setRepairId(rs.getInt("repair_id"));
                i.setDate(rs.getDate("invoice_date").toLocalDate());
                i.setLabour(rs.getBigDecimal("labour_amount"));
                i.setLabourDescription(rs.getString("labour_description"));
                i.setPlate(rs.getString("plate"));
                i.setVehicleLabel(rs.getString("vehicle_label"));
                i.setClientId(rs.getInt("client_id"));
                i.setClientName(rs.getString("client_name"));
                i.setPartsTotal(rs.getBigDecimal("parts_total"));
                i.setPaidTotal(rs.getBigDecimal("paid_total"));
                list.add(i);
            }
        }
        return list;
    }
}
