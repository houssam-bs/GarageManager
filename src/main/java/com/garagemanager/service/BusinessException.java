package com.garagemanager.service;

/** Erreur metier dont le message est affichable tel quel a l'utilisateur. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { super(message); }
}
