package com.garagemanager.model;

import java.math.BigDecimal;

/** Reparation terminee ou livree qui n'a pas encore de facture, avec le total de ses pieces. */
public record BillableRepair(Repair repair, BigDecimal partsTotal) {
    public String label() {
        return repair.getVehicleDescription() + " — " + repair.getClientName() + " — " + repair.getProblem();
    }
}
