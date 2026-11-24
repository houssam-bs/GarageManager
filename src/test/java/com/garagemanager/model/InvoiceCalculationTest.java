
package com.garagemanager.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InvoiceCalculationTest {

    @Test
    void totalShouldAddLabourAndParts() {
        Invoice invoice = new Invoice();
        invoice.setLabour(new BigDecimal("950.00"));
        invoice.setPartsTotal(new BigDecimal("50.00"));

        assertEquals(
                0,
                invoice.getTotal().compareTo(new BigDecimal("1000.00"))
        );
    }

    @Test
    void remainingShouldSubtractPaidAmountFromTotal() {
        Invoice invoice = new Invoice();
        invoice.setLabour(new BigDecimal("950.00"));
        invoice.setPartsTotal(new BigDecimal("50.00"));
        invoice.setPaidTotal(new BigDecimal("500.00"));

        assertEquals(
                0,
                invoice.getRemaining().compareTo(new BigDecimal("500.00"))
        );
    }

    @Test
    void remainingShouldNeverBeNegative() {
        Invoice invoice = new Invoice();
        invoice.setLabour(new BigDecimal("950.00"));
        invoice.setPartsTotal(new BigDecimal("50.00"));
        invoice.setPaidTotal(new BigDecimal("1200.00"));

        assertEquals(
                0,
                invoice.getRemaining().compareTo(BigDecimal.ZERO)
        );
    }

    @Test
    void statusShouldBeNonPayeeWhenNothingWasPaid() {
        Invoice invoice = new Invoice();
        invoice.setLabour(new BigDecimal("100.00"));
        invoice.setPaidTotal(BigDecimal.ZERO);

        assertEquals(InvoiceStatus.NON_PAYEE, invoice.getStatus());
    }

    @Test
    void statusShouldBePartielleWhenPaymentIsIncomplete() {
        Invoice invoice = new Invoice();
        invoice.setLabour(new BigDecimal("100.00"));
        invoice.setPaidTotal(new BigDecimal("40.00"));

        assertEquals(InvoiceStatus.PARTIELLE, invoice.getStatus());
    }

    @Test
    void statusShouldBePayeeWhenFullyPaid() {
        Invoice invoice = new Invoice();
        invoice.setLabour(new BigDecimal("100.00"));
        invoice.setPaidTotal(new BigDecimal("100.00"));

        assertEquals(InvoiceStatus.PAYEE, invoice.getStatus());
    }

    @Test
    void statusShouldBePayeeWhenOverpaid() {
        Invoice invoice = new Invoice();
        invoice.setLabour(new BigDecimal("100.00"));
        invoice.setPaidTotal(new BigDecimal("120.00"));

        assertEquals(InvoiceStatus.PAYEE, invoice.getStatus());
    }
}