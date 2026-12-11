package com.garagemanager.service;

import com.garagemanager.dao.UserDao;
import com.garagemanager.model.Role;
import com.garagemanager.model.User;
import com.garagemanager.util.PasswordUtil;
import com.garagemanager.util.Session;
import com.garagemanager.util.TempCode;
import com.garagemanager.util.Validators;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Gestion des comptes par le Responsable : creation, modification, desactivation, nouveau code. */
public class UserService {
    public static final int TEMP_CODE_HOURS = 48;

    /** Resultat d'une creation / reinitialisation : le code en clair n'existe QUE ici (la base ne garde que son hachage). */
    public record CodeIssued(User user, String code, Instant expires) {}

    private final UserDao dao = new UserDao();

    public List<User> list() throws SQLException {
        Session.requireResponsable();
        return dao.findAll();
    }

    /** Employes actifs, pour l'affectation (le Responsable seul affecte). */
    public List<User> activeEmployees() throws SQLException {
        Session.requireResponsable();
        return dao.findActiveEmployees();
    }

    public CodeIssued create(String fullName, String email, Role role) throws SQLException {
        Session.requireResponsable();
        if (Session.currentGarageId() <= 0) throw new BusinessException("Garage de la session introuvable. Reconnectez-vous.");
        String err = Validators.user(fullName, email);
        if (err != null) throw new BusinessException(err);
        if (role == null) throw new BusinessException("Choisissez un rôle.");
        String code = TempCode.generate();
        Instant expires = Instant.now().plus(Duration.ofHours(TEMP_CODE_HOURS));
        int id;
        try {
            id = dao.insertPending(fullName.trim(), email.trim(), role, PasswordUtil.hash(TempCode.normalize(code)), expires);
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new BusinessException("Un compte existe déjà avec l'email « " + email.trim() + " ».");
            throw e;
        }
        return new CodeIssued(dao.findById(id).orElseThrow(), code, expires);
    }

    public void update(User u, String fullName, Role role, boolean active) throws SQLException {
        Session.requireResponsable();
        String err = Validators.user(fullName, u.getEmail());
        if (err != null) throw new BusinessException(err);
        if (u.getId() == Session.currentUserId() && (!active || role != Role.RESPONSABLE))
            throw new BusinessException("Vous ne pouvez pas désactiver votre propre compte ni retirer votre rôle de Responsable.");
        boolean losesManagerRights = u.isResponsable() && u.isActive() && (!active || role != Role.RESPONSABLE);
        if (losesManagerRights && dao.countActiveResponsables(u.getId()) == 0)
            throw new BusinessException("Il doit rester au moins un Responsable actif.");
        dao.update(u.getId(), fullName.trim(), role, active);
    }

    /** Nouveau code temporaire (mot de passe oublie, code expire) : l'ancien mot de passe est invalide. */
    public CodeIssued resetCode(User u) throws SQLException {
        Session.requireResponsable();
        if (u.getId() == Session.currentUserId())
            throw new BusinessException("Vous ne pouvez pas réinitialiser votre propre accès.");
        if (!u.isActive()) throw new BusinessException("Réactivez d'abord ce compte.");
        String code = TempCode.generate();
        Instant expires = Instant.now().plus(Duration.ofHours(TEMP_CODE_HOURS));
        dao.setTempCode(u.getId(), PasswordUtil.hash(TempCode.normalize(code)), expires);
        return new CodeIssued(dao.findById(u.getId()).orElseThrow(), code, expires);
    }
}
