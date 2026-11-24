package com.garagemanager.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class InvoiceTest {

    private static BigDecimal d(String s) { return new BigDecimal(s); }

    private static Invoice invoice(String labour, String parts, String paid) {
        Invoice i = new Invoice();
        i.setLabour(d(labour));
        i.setPartsTotal(d(parts));
        i.setPaidTotal(d(paid));
        return i;
    }

    @Test void totalIsLabourPlusParts() {
        Invoice i = invoice("300.00", "125.50", "0");
        assertEquals(0, d("425.50").compareTo(i.getTotal()));
    }

    @Test void statusIsComputedFromPayments() {
        assertEquals(InvoiceStatus.NON_PAYEE, invoice("300", "100", "0").getStatus());
        assertEquals(InvoiceStatus.PARTIELLE, invoice("300", "100", "150").getStatus());
        assertEquals(InvoiceStatus.PAYEE, invoice("300", "100", "400").getStatus());
    }

    @Test void remainingNeverGoesNegative() {
        assertEquals(0, d("250").compareTo(invoice("300", "100", "150").getRemaining()));
        assertEquals(0, BigDecimal.ZERO.compareTo(invoice("300", "100", "400").getRemaining()));
    }

    @Test void oneCentLeftIsStillPartial() {
        assertEquals(InvoiceStatus.PARTIELLE, invoice("100", "0", "99.99").getStatus());
        assertEquals(InvoiceStatus.PAYEE, invoice("100", "0", "100.00").getStatus());
    }

    @Test void invoicePartLineTotalAndLabel() {
        InvoicePart p = new InvoicePart("REF-001", "Filtre à huile", 2, d("45.50"));
        assertEquals(0, d("91.00").compareTo(p.lineTotal()));
        assertEquals("Filtre à huile (REF-001) × 2", p.label());
    }

    @Test void statusLabelsMatchTheSpec() {
        assertEquals("Payée", InvoiceStatus.PAYEE.getLabel());
        assertEquals("Non payée", InvoiceStatus.NON_PAYEE.getLabel());
        assertEquals("Partiellement payée", InvoiceStatus.PARTIELLE.getLabel());
    }
}
