package com.garagemanager.model;

public enum Role {
    RESPONSABLE("Responsable"),
    EMPLOYE("Employé");

    private final String label;

    Role(String label) { this.label = label; }

    public String getLabel() { return label; }
}
