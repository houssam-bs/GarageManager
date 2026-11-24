package com.garagemanager.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PartTest {

    private static Part part(int qty, int min, String price) {
        Part p = new Part();
        p.setQuantity(qty);
        p.setMinThreshold(min);
        p.setPrice(new BigDecimal(price));
        return p;
    }

    @Test void belowThresholdIsLow() {
        assertEquals(Part.StockState.LOW, part(2, 5, "10").getStockState());
        assertTrue(part(2, 5, "10").isAlert());
    }

    @Test void exactlyAtThresholdIsFlagged() {
        assertEquals(Part.StockState.AT_THRESHOLD, part(3, 3, "10").getStockState());
        assertTrue(part(3, 3, "10").isAlert());
    }

    @Test void aboveThresholdIsOk() {
        assertEquals(Part.StockState.OK, part(8, 3, "10").getStockState());
        assertFalse(part(8, 3, "10").isAlert());
    }

    @Test void outOfStockIsAlwaysLowEvenWithZeroThreshold() {
        assertEquals(Part.StockState.LOW, part(0, 0, "10").getStockState());
    }

    @Test void statsMatchTheMockup() {
        // REF-001 2/5 (bas), REF-014 1/4 (bas), REF-032 3/3 (seuil), REF-040 8/3 (ok)
        List<Part> all = List.of(part(2, 5, "30.00"), part(1, 4, "200.00"), part(3, 3, "150.00"), part(8, 3, "900.00"));
        StockStats s = StockStats.of(all);
        assertEquals(4, s.references());
        assertEquals(3, s.alerts());
        assertEquals(0, new BigDecimal("7910.00").compareTo(s.value()));  // 60 + 200 + 450 + 7200
        assertEquals(0.75, s.alertRatio(), 1e-9);
    }

    @Test void emptyStockHasNoDivisionByZero() {
        StockStats s = StockStats.of(List.of());
        assertEquals(0, s.references());
        assertEquals(0.0, s.alertRatio());
    }

    @Test void repairPartLineTotalUsesFrozenPrice() {
        RepairPart r = new RepairPart();
        r.setQuantity(3);
        r.setUnitPrice(new BigDecimal("12.50"));
        assertEquals(0, new BigDecimal("37.50").compareTo(r.getLineTotal()));
    }
}
