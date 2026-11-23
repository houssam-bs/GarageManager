package com.garagemanager.model;

import java.math.BigDecimal;

/** Une piece utilisee dans une reparation (prix fige au moment de l'ajout). */
public class RepairPart {
    private int id, repairId, partId, quantity;
    private String reference, name;
    private BigDecimal unitPrice = BigDecimal.ZERO;

    public int getId() { return id; }
    public void setId(int v) { id = v; }
    public int getRepairId() { return repairId; }
    public void setRepairId(int v) { repairId = v; }
    public int getPartId() { return partId; }
    public void setPartId(int v) { partId = v; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int v) { quantity = v; }
    public String getReference() { return reference; }
    public void setReference(String v) { reference = v; }
    public String getName() { return name; }
    public void setName(String v) { name = v; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal v) { unitPrice = v; }

    public BigDecimal getLineTotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
    public String getDisplayName() { return name + " · " + reference; }
}
