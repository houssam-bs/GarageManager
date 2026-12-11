package com.garagemanager.model;

import java.time.Instant;

public class User {
    private int id;
    private long garageId;
    private String fullName;
    private String email;
    private Role role;
    private boolean active = true;
    private boolean mustSetPassword = true;
    private boolean codePending;       // un code temporaire valide ou expire est enregistre
    private Instant codeExpires;
    private Instant lastLogin;

    public User() {}

    public int getId() { return id; }
    public long getGarageId() { return garageId; }
    public void setGarageId(long garageId) { this.garageId = garageId; }
    public void setId(int id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isMustSetPassword() { return mustSetPassword; }
    public void setMustSetPassword(boolean v) { this.mustSetPassword = v; }
    public boolean isCodePending() { return codePending; }
    public void setCodePending(boolean v) { this.codePending = v; }
    public Instant getCodeExpires() { return codeExpires; }
    public void setCodeExpires(Instant v) { this.codeExpires = v; }
    public Instant getLastLogin() { return lastLogin; }
    public void setLastLogin(Instant v) { this.lastLogin = v; }

    public boolean isResponsable() { return role == Role.RESPONSABLE; }

    /** Etat affiche dans l'ecran Utilisateurs. */
    public String getStatusLabel() {
        if (!active) return "Désactivé";
        if (mustSetPassword) return "En attente d'activation";
        return "Actif";
    }

    public String getInitials() {
        StringBuilder sb = new StringBuilder();
        for (String part : fullName.trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) sb.append(Character.toUpperCase(part.charAt(0)));
        }
        return sb.toString();
    }

    @Override public String toString() { return fullName; }
}
