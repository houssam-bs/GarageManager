package com.garagemanager.dao;

import com.garagemanager.util.JdbcTransactions;
import com.garagemanager.database.Database;
import com.garagemanager.model.Role;
import com.garagemanager.model.User;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Comptes de l'application (table app_users). Les hachages ne sortent que par {@link Credentials}. */
public class UserDao {

    /** Donnees d'authentification d'un compte, lues uniquement au moment du login. */
    public record Credentials(User user, String passwordHash, String tempCodeHash, Instant tempCodeExpires,
                              int failedAttempts, Instant lockedUntil) {}

    private static final String COLS =
        "id, garage_id, full_name, email, role, active, must_set_password, temp_code_hash, temp_code_expires, last_login";

    public Optional<Credentials> findCredentialsByEmail(String email) throws SQLException {
        String sql = "SELECT " + COLS + ", password_hash, failed_attempts, locked_until FROM app_users WHERE lower(email) = lower(?)";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new Credentials(map(rs), rs.getString("password_hash"), rs.getString("temp_code_hash"),
                        instant(rs, "temp_code_expires"), rs.getInt("failed_attempts"), instant(rs, "locked_until")));
            }
        }
    }

    public List<User> findAll() throws SQLException {
        return query("SELECT " + COLS + " FROM app_users ORDER BY active DESC, role, lower(full_name)");
    }

    /** Employes actifs (propositions de l'ecran d'affectation). */
    public List<User> findActiveEmployees() throws SQLException {
        return query("SELECT " + COLS + " FROM app_users WHERE role = 'EMPLOYE' AND active ORDER BY lower(full_name)");
    }

    public Optional<User> findById(int id) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT " + COLS + " FROM app_users WHERE id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    public int count() throws SQLException {
        try (Connection cn = Database.getConnection(); Statement st = cn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM app_users")) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Nombre de Responsables actifs, hors {@code exceptId} (0 = aucune exclusion). */
    public int countActiveResponsables(int exceptId) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement(
                     "SELECT COUNT(*) FROM app_users WHERE role = 'RESPONSABLE' AND active AND id <> ?")) {
            ps.setInt(1, exceptId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Compte avec code temporaire (employe a activer). */
    public int insertPending(String fullName, String email, Role role, String codeHash, Instant expires) throws SQLException {
        String sql = "INSERT INTO app_users(garage_id, full_name, email, role, must_set_password, temp_code_hash, temp_code_expires) "
                   + "VALUES(?,?,?,?,TRUE,?,?) RETURNING id";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, com.garagemanager.util.Session.currentGarageId());
            ps.setString(2, fullName);
            ps.setString(3, email);
            ps.setString(4, role.name());
            ps.setString(5, codeHash);
            ps.setTimestamp(6, Timestamp.from(expires));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Cree un compte Responsable depuis l'ecran de connexion. */
    public int insertResponsable(String fullName, String email, String passwordHash) throws SQLException {
        try (Connection cn = Database.getConnection()) {
            cn.setAutoCommit(false);
            try {
                long garageId;
                try (PreparedStatement garage = cn.prepareStatement(
                        "INSERT INTO garages(name) VALUES(?) RETURNING id")) {
                    garage.setString(1, "Garage de " + fullName);
                    try (ResultSet rs = garage.executeQuery()) { rs.next(); garageId = rs.getLong(1); }
                }
                String sql = "INSERT INTO app_users(garage_id,full_name,email,role,password_hash,active,must_set_password) "
                           + "VALUES(?,?,?,'RESPONSABLE',?,TRUE,FALSE) RETURNING id";
                int id;
                try (PreparedStatement ps = cn.prepareStatement(sql)) {
                    ps.setLong(1, garageId);
                    ps.setString(2, fullName);
                    ps.setString(3, email);
                    ps.setString(4, passwordHash);
                    try (ResultSet rs = ps.executeQuery()) { rs.next(); id = rs.getInt(1); }
                }
                cn.commit();
                return id;
            } catch (SQLException | RuntimeException ex) {
                JdbcTransactions.rollback(cn, ex);
                throw ex;
            }
        }
    }

    public void update(int id, String fullName, Role role, boolean active) throws SQLException {
        try (Connection cn = Database.getConnection();
             PreparedStatement ps = cn.prepareStatement("UPDATE app_users SET full_name=?, role=?, active=? WHERE id=?")) {
            ps.setString(1, fullName);
            ps.setString(2, role.name());
            ps.setBoolean(3, active);
            ps.setInt(4, id);
            ps.executeUpdate();
        }
    }

    /** Nouveau code temporaire : le compte doit redefinir son mot de passe (l'ancien est efface). */
    public void setTempCode(int id, String codeHash, Instant expires) throws SQLException {
        String sql = "UPDATE app_users SET temp_code_hash=?, temp_code_expires=?, must_set_password=TRUE, "
                   + "password_hash=NULL, failed_attempts=0, locked_until=NULL WHERE id=?";
        try (Connection cn = Database.getConnection(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, codeHash);
            ps.setTimestamp(2, Timestamp.from(expires));
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    /**
     * Definit le mot de passe personnel ET detruit le code temporaire (usage unique).
     * Le UPDATE est conditionne a la presence du code : deux activations simultanees ne passent pas ensemble.
     *
     * @return false si le code avait deja ete consomme
     */
    public boolean consumeCodeAndSetPassword(int id, long garageId, String passwordHash) throws SQLException {
        String sql = "UPDATE app_users SET password_hash=?, must_set_password=FALSE, temp_code_hash=NULL, "
                   + "temp_code_expires=NULL, failed_attempts=0, locked_until=NULL, last_login=NOW() "
                   + "WHERE id=? AND temp_code_hash IS NOT NULL";
        try (Connection cn = Database.getConnection()) {
            setGarageContext(cn, garageId);
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setString(1, passwordHash);
                ps.setInt(2, id);
                return ps.executeUpdate() == 1;
            }
        }
    }

    /** Les operations d'authentification ont lieu avant Session.login : on pose le contexte
     * du garage du compte sur cette connexion afin que la policy RLS autorise uniquement ce garage. */
    private static void setGarageContext(Connection cn, long garageId) throws SQLException {
        if (garageId <= 0) throw new SQLException("Garage du compte invalide.", "42501");
        try (PreparedStatement ps = cn.prepareStatement("SELECT set_config('app.current_garage_id', ?, false)")) {
            ps.setString(1, Long.toString(garageId));
            ps.execute();
        }
    }

    public void registerSuccess(int id, long garageId) throws SQLException {
        try (Connection cn = Database.getConnection()) {
            setGarageContext(cn, garageId);
            try (PreparedStatement ps = cn.prepareStatement("UPDATE app_users SET failed_attempts=0, locked_until=NULL, last_login=NOW() WHERE id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
    }

    /** Compte un echec ; au-dela de maxAttempts le compte est verrouille jusqu'a {@code lockUntil}. */
    public void registerFailure(int id, long garageId, int maxAttempts, Instant lockUntil) throws SQLException {
        String sql = "UPDATE app_users SET failed_attempts = CASE WHEN failed_attempts + 1 >= ? THEN 0 ELSE failed_attempts + 1 END, "
                   + "locked_until = CASE WHEN failed_attempts + 1 >= ? THEN ? ELSE locked_until END WHERE id=?";
        try (Connection cn = Database.getConnection()) {
            setGarageContext(cn, garageId);
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setInt(1, maxAttempts);
                ps.setInt(2, maxAttempts);
                ps.setTimestamp(3, Timestamp.from(lockUntil));
                ps.setInt(4, id);
                ps.executeUpdate();
            }
        }
    }

    private List<User> query(String sql) throws SQLException {
        List<User> list = new ArrayList<>();
        try (Connection cn = Database.getConnection(); Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setGarageId(rs.getLong("garage_id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setActive(rs.getBoolean("active"));
        u.setMustSetPassword(rs.getBoolean("must_set_password"));
        u.setCodePending(rs.getString("temp_code_hash") != null);
        u.setCodeExpires(instant(rs, "temp_code_expires"));
        u.setLastLogin(instant(rs, "last_login"));
        return u;
    }

    private static Instant instant(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toInstant();
    }
}
