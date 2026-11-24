package com.garagemanager.model;

public enum NotificationType {
    ASSIGNMENT("Affectation"),
    STATUS_CHANGE("Changement de statut"),
    DIAGNOSIS_CHANGE("Diagnostic modifié");

    private final String label;
    NotificationType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
