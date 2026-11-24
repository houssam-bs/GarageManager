package com.garagemanager.model;

public enum PaymentMethod {
    ESPECES("Espèces"), CARTE("Carte"), VIREMENT("Virement"), CHEQUE("Chèque");

    private final String label;
    PaymentMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
