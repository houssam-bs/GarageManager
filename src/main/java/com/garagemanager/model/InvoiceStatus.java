package com.garagemanager.model;

import java.math.BigDecimal;

/** Etat du paiement d'une facture (cahier des charges 5.7) : calcule a partir du total et des paiements. */
public enum InvoiceStatus {
    NON_PAYEE("Non payée", "badge-danger"),
    PARTIELLE("Partiellement payée", "badge-attente"),
    PAYEE("Payée", "badge-terminee");

    private final String label;
    private final String styleClass;

    InvoiceStatus(String label, String styleClass) {
        this.label = label;
        this.styleClass = styleClass;
    }

    public String getLabel() { return label; }
    public String getStyleClass() { return styleClass; }

    /** Rien paye -> non payee ; paye >= total -> payee ; sinon partielle. */
    public static InvoiceStatus of(BigDecimal total, BigDecimal paid) {
        if (paid.signum() <= 0) return NON_PAYEE;
        return paid.compareTo(total) >= 0 ? PAYEE : PARTIELLE;
    }
}
