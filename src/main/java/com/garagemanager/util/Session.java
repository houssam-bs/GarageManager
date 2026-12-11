package com.garagemanager.util;

import com.garagemanager.model.User;

/** Utilisateur connecte (un seul par instance de l'application desktop). */
public final class Session {
    private static User currentUser;

    private Session() {}

    public static void login(User u) { currentUser = u; }
    public static void logout() { currentUser = null; }
    public static User getUser() { return currentUser; }
    public static boolean isResponsable() { return currentUser != null && currentUser.isResponsable(); }

    /** Garde-fou cote service : meme si un ecran est atteint par erreur, l'action est refusee. */
    public static void requireResponsable() {
        if (!isResponsable())
            throw new com.garagemanager.service.BusinessException("Action réservée au Responsable.");
    }

    public static int currentUserId() { return currentUser == null ? 0 : currentUser.getId(); }
    public static long currentGarageId() { return currentUser == null ? 0L : currentUser.getGarageId(); }
}
