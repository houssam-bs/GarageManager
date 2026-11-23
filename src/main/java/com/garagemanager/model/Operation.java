package com.garagemanager.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Ligne des "Operations recentes" : un paiement recu (revenu) ou une depense. */
public record Operation(int id, LocalDate date, boolean revenue, String label, ExpenseCategory category, BigDecimal amount) {

    /** "Revenu" ou "Dépense · Pièces" */
    public String badgeText() {
        return revenue ? "Revenu" : "Dépense · " + category.getLabel();
    }
}
