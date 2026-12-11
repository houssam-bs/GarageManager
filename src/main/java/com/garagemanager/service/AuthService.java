package com.garagemanager.service;

import com.garagemanager.dao.UserDao;
import com.garagemanager.model.Role;
import com.garagemanager.model.User;
import com.garagemanager.util.PasswordUtil;
import com.garagemanager.util.TempCode;
import com.garagemanager.util.Validators;

import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Connexion par comptes de l'application (email + mot de passe hache BCrypt).
 * Un compte neuf n'a pas de mot de passe : il se connecte une fois avec son code temporaire,
 * puis doit definir son mot de passe personnel (cahier des charges, section 6).
 */
public class AuthService {

    public enum Status { OK, MUST_SET_PASSWORD, INVALID, DISABLED, LOCKED, CODE_EXPIRED }

    public record LoginResult(Status status, User user) {
        static LoginResult of(Status s) { return new LoginResult(s, null); }
    }

    static final int MAX_ATTEMPTS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(5);

    private final UserDao dao = new UserDao();

    /** Vrai tant qu'aucun Responsable actif n'existe : l'ecran de connexion propose sa creation. */
    public boolean needsFirstSetup() throws SQLException { return dao.countActiveResponsables(0) == 0; }

    public User createResponsable(String fullName, String email, String password) throws SQLException {
        String err = Validators.user(fullName, email);
        if (err == null) err = Validators.password(password, null);
        if (err != null) throw new BusinessException(err);
        int id;
        try {
            id = dao.insertResponsable(fullName.trim(), email.trim(), PasswordUtil.hash(password));
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState()))
                throw new BusinessException("Un compte existe déjà avec cet email.");
            throw e;
        }
        return dao.findById(id).orElseThrow();
    }

    /**
     * @param secret mot de passe, ou code temporaire pour un compte pas encore active
     * @return OK (connecte) ; MUST_SET_PASSWORD (code temporaire valide : appeler {@link #setInitialPassword}) ;
     *         sinon la raison du refus
     */
    public LoginResult login(String email, String secret, Role selectedRole) throws SQLException {
        if (email == null || email.isBlank() || secret == null || secret.isEmpty()) return LoginResult.of(Status.INVALID);
        Optional<UserDao.Credentials> found = dao.findCredentialsByEmail(email);
        if (found.isEmpty()) {
            PasswordUtil.matches(secret, DUMMY_HASH);   // meme duree de reponse : n'indique pas si l'email existe
            return LoginResult.of(Status.INVALID);
        }
        UserDao.Credentials c = found.get();
        User u = c.user();
        Instant now = Instant.now();

        if (!u.isActive()) return LoginResult.of(Status.DISABLED);
        if (c.lockedUntil() != null && c.lockedUntil().isAfter(now)) return LoginResult.of(Status.LOCKED);

        boolean ok;
        if (u.isMustSetPassword()) {
            ok = c.tempCodeHash() != null && PasswordUtil.matches(TempCode.normalize(secret), c.tempCodeHash());
            if (ok && isExpired(c.tempCodeExpires(), now)) return LoginResult.of(Status.CODE_EXPIRED);
        } else {
            ok = c.passwordHash() != null && PasswordUtil.matches(secret, c.passwordHash());
        }
        if (!ok || u.getRole() != selectedRole) {
            dao.registerFailure(u.getId(), u.getGarageId(), MAX_ATTEMPTS, now.plus(LOCK_DURATION));
            return LoginResult.of(Status.INVALID);
        }
        if (u.isMustSetPassword()) return new LoginResult(Status.MUST_SET_PASSWORD, u);
        dao.registerSuccess(u.getId(), u.getGarageId());
        return new LoginResult(Status.OK, u);
    }

    /**
     * Premiere connexion : verifie a nouveau le code temporaire, enregistre le mot de passe personnel
     * et detruit le code. Renvoie l'utilisateur connecte.
     */
    public User setInitialPassword(String email, String tempCode, String newPassword, String confirmation) throws SQLException {
        String err = Validators.password(newPassword, confirmation);
        if (err != null) throw new BusinessException(err);
        UserDao.Credentials c = dao.findCredentialsByEmail(email)
                .orElseThrow(() -> new BusinessException("Compte introuvable."));
        if (!c.user().isActive() || !c.user().isMustSetPassword() || c.tempCodeHash() == null
                || !PasswordUtil.matches(TempCode.normalize(tempCode), c.tempCodeHash()))
            throw new BusinessException("Code temporaire invalide ou déjà utilisé.");
        if (isExpired(c.tempCodeExpires(), Instant.now()))
            throw new BusinessException("Le code temporaire a expiré : demandez-en un nouveau au Responsable.");
        if (!dao.consumeCodeAndSetPassword(c.user().getId(), c.user().getGarageId(), PasswordUtil.hash(newPassword)))
            throw new BusinessException("Code temporaire invalide ou déjà utilisé.");
        return dao.findById(c.user().getId()).orElseThrow();
    }

    static boolean isExpired(Instant expires, Instant now) {
        return expires == null || !expires.isAfter(now);
    }

    private static final String DUMMY_HASH = PasswordUtil.hash("dummy-password-for-timing");
}
