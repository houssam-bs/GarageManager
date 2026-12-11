package com.garagemanager.dao;

import com.garagemanager.database.Database;
import com.garagemanager.model.ExpenseCategory;
import com.garagemanager.model.Operation;
import com.garagemanager.util.FinanceCalc;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Requetes financieres. Les revenus sont les PAIEMENTS (table payments) : aucun revenu n'est saisi a part,
 * donc rien n'est compte deux fois. Les depenses sont saisies dans la table expenses.
 */
public class FinanceDao {


    /** Resume en une seule requete SQL : totaux globaux et sommes par mois. */
    public Summary summary(LocalDate from, LocalDate to) throws SQLException {
        List<Object> params = new ArrayList<>();
        String pay = "SELECT TRUE AS revenue, date_trunc('month', p.paid_at)::date AS month, p.amount "
                   + "FROM payments p JOIN invoices i ON i.id = p.invoice_id WHERE 1=1"
                   + range("p.paid_at", from, to, params);
        String exp = "SELECT FALSE AS revenue, date_trunc('month', e.spent_at)::date AS month, e.amount "
                   + "FROM expenses e WHERE 1=1" + range("e.spent_at", from, to, params);
        String sql = "SELECT revenue, month, SUM(amount) AS amount "
                   + "FROM (" + pay + " UNION ALL " + exp + ") data "
                   + "GROUP BY GROUPING SETS ((revenue), (revenue, month)) "
                   + "ORDER BY revenue DESC, month NULLS FIRST";
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        Map<YearMonth, BigDecimal> revByMonth = new LinkedHashMap<>();
        Map<YearMonth, BigDecimal> expByMonth = new LinkedHashMap<>();
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean isRevenue = rs.getBoolean("revenue");
                    BigDecimal amount = rs.getBigDecimal("amount");
                    Date month = rs.getDate("month");
                    if (month == null) {
                        if (isRevenue) revenue = amount; else expenses = amount;
                    } else {
                        YearMonth ym = YearMonth.from(month.toLocalDate());
                        (isRevenue ? revByMonth : expByMonth).put(ym, amount);
                    }
                }
            }
        }
        return new Summary(revenue, expenses, revByMonth, expByMonth);
    }

    public record Summary(BigDecimal revenue, BigDecimal expenses,
                          Map<YearMonth, BigDecimal> revenueByMonth,
                          Map<YearMonth, BigDecimal> expensesByMonth) {}

    public BigDecimal totalRevenue(LocalDate from, LocalDate to) throws SQLException {
        return total("payments", "paid_at", from, to);
    }

    public BigDecimal totalExpenses(LocalDate from, LocalDate to) throws SQLException {
        return total("expenses", "spent_at", from, to);
    }

    public Map<YearMonth, BigDecimal> revenueByMonth(LocalDate from, LocalDate to) throws SQLException {
        return byMonth("payments", "paid_at", from, to);
    }

    public Map<YearMonth, BigDecimal> expensesByMonth(LocalDate from, LocalDate to) throws SQLException {
        return byMonth("expenses", "spent_at", from, to);
    }

    /** Paiements recus et depenses melanges, du plus recent au plus ancien. */
    public List<Operation> recent(LocalDate from, LocalDate to, int limit) throws SQLException {
        List<Object> params = new ArrayList<>();
        String pay = "SELECT p.paid_at AS day, p.created_at AS ts, p.id AS id, TRUE AS revenue, "
                   + "('Paiement facture N° ' || i.number)::varchar AS label, NULL::varchar AS category, p.amount AS amount "
                   + "FROM payments p JOIN invoices i ON i.id = p.invoice_id WHERE 1=1" + range("p.paid_at", from, to, params);
        String exp = "SELECT e.spent_at, e.created_at, e.id, FALSE, e.description, e.category, e.amount "
                   + "FROM expenses e WHERE 1=1" + range("e.spent_at", from, to, params);
        String sql = "SELECT * FROM (" + pay + " UNION ALL " + exp + ") x ORDER BY day DESC, ts DESC LIMIT ?";
        params.add(limit);
        List<Operation> out = new ArrayList<>();
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean revenue = rs.getBoolean("revenue");
                    String cat = rs.getString("category");
                    out.add(new Operation(rs.getInt("id"), rs.getDate("day").toLocalDate(), revenue, rs.getString("label"),
                            revenue || cat == null ? null : ExpenseCategory.valueOf(cat), rs.getBigDecimal("amount")));
                }
            }
        }
        return out;
    }

    /** Toutes les operations de la periode, pour les rapports (sans limite de lignes). */
    public List<Operation> operations(LocalDate from, LocalDate to) throws SQLException {
        List<Object> params = new ArrayList<>();
        String pay = "SELECT p.paid_at AS day, p.created_at AS ts, p.id AS id, TRUE AS revenue, "
                   + "('Paiement facture N° ' || i.number)::varchar AS label, NULL::varchar AS category, p.amount AS amount "
                   + "FROM payments p JOIN invoices i ON i.id = p.invoice_id WHERE 1=1" + range("p.paid_at", from, to, params);
        String exp = "SELECT e.spent_at, e.created_at, e.id, FALSE, e.description, e.category, e.amount "
                   + "FROM expenses e WHERE 1=1" + range("e.spent_at", from, to, params);
        String sql = "SELECT * FROM (" + pay + " UNION ALL " + exp + ") x ORDER BY day DESC, ts DESC";
        List<Operation> out = new ArrayList<>();
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean revenue = rs.getBoolean("revenue");
                    String cat = rs.getString("category");
                    out.add(new Operation(rs.getInt("id"), rs.getDate("day").toLocalDate(), revenue, rs.getString("label"),
                            revenue || cat == null ? null : ExpenseCategory.valueOf(cat), rs.getBigDecimal("amount")));
                }
            }
        }
        return out;
    }

    public void insertExpense(String description, ExpenseCategory category, BigDecimal amount, LocalDate date, int createdBy) throws SQLException {
        String sql = "INSERT INTO expenses(description, category, amount, spent_at, created_by) VALUES(?,?,?,?,?)";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, description);
            ps.setString(2, category.name());
            ps.setBigDecimal(3, amount);
            ps.setDate(4, Date.valueOf(date));
            ps.setInt(5, createdBy);
            ps.executeUpdate();
        }
    }

    public void deleteExpense(int id) throws SQLException {
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement("DELETE FROM expenses WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private BigDecimal total(String table, String column, LocalDate from, LocalDate to) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM " + table + " WHERE 1=1" + range(column, from, to, params);
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    private Map<YearMonth, BigDecimal> byMonth(String table, String column, LocalDate from, LocalDate to) throws SQLException {
        List<Object> params = new ArrayList<>();
        String sql = "SELECT to_char(" + column + ", 'YYYY-MM') AS ym, SUM(amount) FROM " + table
                   + " WHERE 1=1" + range(column, from, to, params) + " GROUP BY 1";
        Map<YearMonth, BigDecimal> out = new LinkedHashMap<>();
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.put(FinanceCalc.parse(rs.getString(1)), rs.getBigDecimal(2));
            }
        }
        return out;
    }

    /** Ajoute " AND col >= ? AND col <= ?" pour les bornes non nulles (les noms de colonnes sont des constantes du code). */
    private static String range(String column, LocalDate from, LocalDate to, List<Object> params) {
        StringBuilder sb = new StringBuilder();
        if (from != null) { sb.append(" AND ").append(column).append(" >= ?"); params.add(Date.valueOf(from)); }
        if (to != null)   { sb.append(" AND ").append(column).append(" <= ?"); params.add(Date.valueOf(to)); }
        return sb.toString();
    }

    private static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) ps.setObject(i + 1, params.get(i));
    }
}
