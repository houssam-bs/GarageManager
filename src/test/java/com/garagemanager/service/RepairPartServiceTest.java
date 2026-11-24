
package com.garagemanager.service;

import com.garagemanager.model.RepairPart;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RepairPartServiceTest {

    private RepairPart createLine(String unitPrice, int quantity) {
        RepairPart part = new RepairPart();
        part.setUnitPrice(new BigDecimal(unitPrice));
        part.setQuantity(quantity);
        return part;
    }

    @Test
    void totalShouldSumAllRepairParts() {
        List<RepairPart> lines = List.of(
                createLine("50.00", 2),
                createLine("25.50", 3),
                createLine("10.00", 1)
        );

        BigDecimal result = RepairPartService.total(lines);

        assertEquals(0, result.compareTo(new BigDecimal("186.50")));
    }

    @Test
    void totalShouldBeZeroWhenListIsEmpty() {
        BigDecimal result = RepairPartService.total(List.of());

        assertEquals(0, result.compareTo(BigDecimal.ZERO));
    }

    @Test
    void totalShouldHandleSingleRepairPart() {
        List<RepairPart> lines = List.of(
                createLine("120.00", 2)
        );

        BigDecimal result = RepairPartService.total(lines);

        assertEquals(0, result.compareTo(new BigDecimal("240.00")));
    }
}
