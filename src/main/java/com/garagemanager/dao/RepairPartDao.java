package com.garagemanager.dao;

import com.garagemanager.util.JdbcTransactions;
import com.garagemanager.database.Database;
import com.garagemanager.model.RepairPart;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Pieces utilisees dans une reparation + mouvements de stock.
 * Chaque operation qui touche au stock est UNE transaction : la ligne et le stock changent ensemble
 * ou pas du tout. Le stock est decremente par un UPDATE conditionnel (quantity >= demande), donc deux
 * postes qui prennent la derniere piece en meme temps ne peuvent pas rendre le stock negatif.
 */
public class RepairPartDao {

    public List<RepairPart> findByRepair(int repairId) throws SQLException {
        String sql = "SELECT rp.id, rp.repair_id, rp.part_id, rp.quantity, rp.unit_price, p.reference, p.name "
                   + "FROM repair_parts rp JOIN parts p ON p.id = rp.part_id "
                   + "WHERE rp.repair_id = ? ORDER BY rp.id";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, repairId);
            List<RepairPart> out = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RepairPart r = new RepairPart();
                    r.setId(rs.getInt("id"));
                    r.setRepairId(rs.getInt("repair_id"));
                    r.setPartId(rs.getInt("part_id"));
                    r.setQuantity(rs.getInt("quantity"));
                    r.setUnitPrice(rs.getBigDecimal("unit_price"));
                    r.setReference(rs.getString("reference"));
                    r.setName(rs.getString("name"));
                    out.add(r);
                }
            }
            return out;
        }
    }

    /**
     * Utilise {@code qty} exemplaires de la piece : decremente le stock et ajoute la ligne
     * (si la piece est deja sur la reparation, la quantite s'additionne et le prix fige est conserve).
     *
     * @return false si le stock est insuffisant (rien n'est modifie)
     */
    public boolean addPart(int repairId, int partId, int qty) throws SQLException {
        if (repairId <= 0 || partId <= 0) throw new IllegalArgumentException("repairId et partId doivent être positifs.");
        if (qty <= 0) throw new IllegalArgumentException("La quantité doit être positive.");
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                BigDecimal price = takeFromStock(cn, partId, qty);
                if (price == null) {
                    cn.rollback();
                    return false;
                }
                String sql = "INSERT INTO repair_parts(repair_id, part_id, quantity, unit_price) VALUES(?,?,?,?) "
                           + "ON CONFLICT (repair_id, part_id) DO UPDATE SET quantity = repair_parts.quantity + EXCLUDED.quantity";
                try (PreparedStatement ps = cn.prepareStatement(sql)) {
                    ps.setInt(1, repairId);
                    ps.setInt(2, partId);
                    ps.setInt(3, qty);
                    ps.setBigDecimal(4, price);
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

    /**
     * Fixe la nouvelle quantite d'une ligne (> 0) et ajuste le stock de la difference.
     *
     * @return false si le stock est insuffisant pour l'augmentation
     */
    public boolean setQuantity(int lineId, int repairId, int newQty) throws SQLException {
        if (lineId <= 0 || repairId <= 0) throw new IllegalArgumentException("lineId et repairId doivent être positifs.");
        if (newQty <= 0) throw new IllegalArgumentException("La quantité doit être positive.");
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                int[] line = lockLine(cn, lineId, repairId);   // {part_id, quantity}
                if (line == null) {
                    cn.rollback();
                    return true; // ligne deja supprimee : rien a faire
                }
                int delta = newQty - line[1];
                if (delta > 0) {
                    if (takeFromStock(cn, line[0], delta) == null) {
                        cn.rollback();
                        return false;
                    }
                } else if (delta < 0) {
                    giveBackToStock(cn, line[0], -delta);
                }
                try (PreparedStatement ps = cn.prepareStatement("UPDATE repair_parts SET quantity = ? WHERE id = ?")) {
                    ps.setInt(1, newQty);
                    ps.setInt(2, lineId);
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

    /** Retire la ligne et remet toute sa quantite en stock. */
    public void removeLine(int lineId, int repairId) throws SQLException {
        if (lineId <= 0 || repairId <= 0) throw new IllegalArgumentException("lineId et repairId doivent être positifs.");
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                int[] line = lockLine(cn, lineId, repairId);
                if (line != null) {
                    giveBackToStock(cn, line[0], line[1]);
                    try (PreparedStatement ps = cn.prepareStatement("DELETE FROM repair_parts WHERE id = ?")) {
                        ps.setInt(1, lineId);
                        ps.executeUpdate();
                    }
                }
                cn.commit();
            } catch (SQLException | RuntimeException e) {
                JdbcTransactions.rollback(cn, e);
                throw e;
            }
        }
    }

    /** Decremente le stock si assez de pieces ; renvoie le prix actuel de la piece, ou null si insuffisant. */
    private static BigDecimal takeFromStock(Connection cn, int partId, int qty) throws SQLException {
        if (partId <= 0 || qty <= 0) throw new IllegalArgumentException("La pièce et la quantité doivent être positives.");
        String sql = "UPDATE parts SET quantity = quantity - ? WHERE id = ? AND quantity >= ? RETURNING price";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, qty);
            ps.setInt(2, partId);
            ps.setInt(3, qty);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : null;
            }
        }
    }

    private static void giveBackToStock(Connection cn, int partId, int qty) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("UPDATE parts SET quantity = quantity + ? WHERE id = ?")) {
            ps.setInt(1, qty);
            ps.setInt(2, partId);
            ps.executeUpdate();
        }
    }

    /** Verrouille la ligne (FOR UPDATE) et verifie qu'elle appartient bien a la reparation. */
    private static int[] lockLine(Connection cn, int lineId, int repairId) throws SQLException {
        String sql = "SELECT part_id, quantity FROM repair_parts WHERE id = ? AND repair_id = ? FOR UPDATE";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, lineId);
            ps.setInt(2, repairId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new int[]{rs.getInt(1), rs.getInt(2)} : null;
            }
        }
    }
}
