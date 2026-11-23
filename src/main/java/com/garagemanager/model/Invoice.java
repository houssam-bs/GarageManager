package com.garagemanager.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Invoice {
    private int id, repairId, clientId;
    private String number, labourDescription, plate, vehicleLabel, clientName;
    private LocalDate date;
    private BigDecimal labour = BigDecimal.ZERO, partsTotal = BigDecimal.ZERO, paidTotal = BigDecimal.ZERO;

    public int getId() { return id; }
    public void setId(int v) { id = v; }
    public int getRepairId() { return repairId; }
    public void setRepairId(int v) { repairId = v; }
    public int getClientId() { return clientId; }
    public void setClientId(int v) { clientId = v; }
    public String getNumber() { return number; }
    public void setNumber(String v) { number = v; }
    public String getLabourDescription() { return labourDescription; }
    public void setLabourDescription(String v) { labourDescription = v; }
    public String getPlate() { return plate; }
    public void setPlate(String v) { plate = v; }
    public String getVehicleLabel() { return vehicleLabel; }
    public void setVehicleLabel(String v) { vehicleLabel = v; }
    public String getClientName() { return clientName; }
    public void setClientName(String v) { clientName = v; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate v) { date = v; }
    public BigDecimal getLabour() { return labour; }
    public void setLabour(BigDecimal v) { labour = v; }
    public BigDecimal getPartsTotal() { return partsTotal; }
    public void setPartsTotal(BigDecimal v) { partsTotal = v; }
    public BigDecimal getPaidTotal() { return paidTotal; }
    public void setPaidTotal(BigDecimal v) { paidTotal = v; }

    /** Montant total = main-d'oeuvre + pieces (jamais stocke : toujours recalcule). */
    public BigDecimal getTotal() { return labour.add(partsTotal); }
    public BigDecimal getRemaining() { return getTotal().subtract(paidTotal).max(BigDecimal.ZERO); }
    public InvoiceStatus getStatus() { return InvoiceStatus.of(getTotal(), paidTotal); }
}
