package com.garagemanager.model;

import java.time.LocalDate;

public class Repair {
    private int id, vehicleId, mileage;
    private String plate, vehicleLabel, clientName, problem, diagnosis, status, assignees;
    private LocalDate receivedDate, deliveredDate;

    public int getId() { return id; }
    public void setId(int v) { id = v; }
    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int v) { vehicleId = v; }
    public int getMileage() { return mileage; }
    public void setMileage(int v) { mileage = v; }
    public String getPlate() { return plate; }
    public void setPlate(String v) { plate = v; }
    public String getVehicleLabel() { return vehicleLabel; }
    public void setVehicleLabel(String v) { vehicleLabel = v; }
    public String getClientName() { return clientName; }
    public void setClientName(String v) { clientName = v; }
    public String getProblem() { return problem; }
    public void setProblem(String v) { problem = v; }
    public String getDiagnosis() { return diagnosis; }
    public void setDiagnosis(String v) { diagnosis = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { status = v; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDate v) { receivedDate = v; }
    public LocalDate getDeliveredDate() { return deliveredDate; }
    public void setDeliveredDate(LocalDate v) { deliveredDate = v; }

    /** Noms des employes affectes, separes par des virgules ; null si personne. */
    public String getAssignees() { return assignees; }
    public void setAssignees(String v) { assignees = v; }

    public String getVehicleDescription() {
        return (plate == null ? "" : plate) + " · " + (vehicleLabel == null ? "" : vehicleLabel);
    }
}
