package com.garagemanager.model;

import java.math.BigDecimal;

public class Part {

    /** Etat du stock affiche dans la liste (maquette : Stock bas / Au seuil / OK). */
    public enum StockState {
        LOW("Stock bas", "badge-danger"),
        AT_THRESHOLD("Au seuil", "badge-attente"),
        OK("OK", "badge-terminee");

        private final String label;
        private final String styleClass;

        StockState(String label, String styleClass) {
            this.label = label;
            this.styleClass = styleClass;
        }
        public String getLabel() { return label; }
        public String getStyleClass() { return styleClass; }
    }

    private int id, quantity, minThreshold;
    private String reference, name, category;
    private BigDecimal price = BigDecimal.ZERO;

    public int getId() { return id; }
    public void setId(int v) { id = v; }
    public String getReference() { return reference; }
    public void setReference(String v) { reference = v; }
    public String getName() { return name; }
    public void setName(String v) { name = v; }
    public String getCategory() { return category; }
    public void setCategory(String v) { category = v; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal v) { price = v; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int v) { quantity = v; }
    public int getMinThreshold() { return minThreshold; }
    public void setMinThreshold(int v) { minThreshold = v; }

    /** Rupture ou sous le seuil -> LOW ; exactement au seuil -> AT_THRESHOLD ; sinon OK. */
    public StockState getStockState() {
        if (quantity == 0 || quantity < minThreshold) return StockState.LOW;
        if (quantity == minThreshold) return StockState.AT_THRESHOLD;
        return StockState.OK;
    }

    /** Le stock "atteint le seuil minimal" (cahier des charges 5.4) : a signaler. */
    public boolean isAlert() { return getStockState() != StockState.OK; }

    public BigDecimal getStockValue() { return price.multiply(BigDecimal.valueOf(quantity)); }

    /** "Filtre à huile · REF-001" */
    public String getDisplayName() { return name + " · " + reference; }
}
