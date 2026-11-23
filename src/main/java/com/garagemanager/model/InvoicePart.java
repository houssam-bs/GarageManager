package com.garagemanager.model;

import java.math.BigDecimal;

/** Piece facturee (copie figee au moment de la creation de la facture). */
public record InvoicePart(String reference, String name, int quantity, BigDecimal unitPrice) {
    public BigDecimal lineTotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
    public String label() { return name + " (" + reference + ") × " + quantity; }
}
