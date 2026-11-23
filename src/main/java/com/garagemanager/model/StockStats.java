package com.garagemanager.model;

import java.math.BigDecimal;
import java.util.List;

/** Chiffres des trois cartes de l'ecran Pieces. */
public record StockStats(int references, int alerts, BigDecimal value) {

    public static StockStats of(List<Part> parts) {
        int alerts = 0;
        BigDecimal value = BigDecimal.ZERO;
        for (Part p : parts) {
            if (p.isAlert()) alerts++;
            value = value.add(p.getStockValue());
        }
        return new StockStats(parts.size(), alerts, value);
    }

    /** Part des references en alerte (0..1) pour la barre de progression. */
    public double alertRatio() { return references == 0 ? 0 : (double) alerts / references; }
}
