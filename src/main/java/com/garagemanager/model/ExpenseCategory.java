package com.garagemanager.model;

public enum ExpenseCategory {
    PIECES("Pièces"), CHARGES("Charges"), SALAIRES("Salaires"), LOYER("Loyer"), OUTILLAGE("Outillage"), AUTRE("Autre");

    private final String label;
    ExpenseCategory(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
