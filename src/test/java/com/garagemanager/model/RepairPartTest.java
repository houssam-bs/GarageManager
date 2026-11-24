
package com.garagemanager.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RepairPartTest {

    @Test
    void lineTotalShouldMultiplyUnitPriceByQuantity() {
        RepairPart part = new RepairPart();
        part.setUnitPrice(new BigDecimal("12.50"));
        part.setQuantity(3);

        assertEquals(
                0,
                part.getLineTotal().compareTo(new BigDecimal("37.50"))
        );
    }

    @Test
    void lineTotalShouldBeZeroWhenQuantityIsZero() {
        RepairPart part = new RepairPart();
        part.setUnitPrice(new BigDecimal("50.00"));
        part.setQuantity(0);

        assertEquals(
                0,
                part.getLineTotal().compareTo(BigDecimal.ZERO)
        );
    }

    @Test
    void displayNameShouldCombineNameAndReference() {
        RepairPart part = new RepairPart();
        part.setName("Filtre à huile");
        part.setReference("REF-01");

        assertEquals("Filtre à huile · REF-01", part.getDisplayName());
    }
}
