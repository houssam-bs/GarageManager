package com.garagemanager.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FinanceReportTest {

    @Test
    void resultIsRevenueMinusExpenses() {
        FinanceReport report = new FinanceReport(null, null,
                new BigDecimal("1500.00"), new BigDecimal("450.00"), List.of(), List.of());

        assertEquals(0, new BigDecimal("1050.00").compareTo(report.result()));
    }

    @Test
    void resultCanBeNegative() {
        FinanceReport report = new FinanceReport(null, null,
                new BigDecimal("200.00"), new BigDecimal("500.00"), List.of(), List.of());

        assertEquals(0, new BigDecimal("-300.00").compareTo(report.result()));
    }
}
