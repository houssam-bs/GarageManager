
package com.garagemanager.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class PaymentTest {

    @Test
    void paymentShouldStoreAllProvidedValues() {
        LocalDate date = LocalDate.of(2026, 11, 19);

        Payment payment = new Payment(
                1,
                new BigDecimal("500.00"),
                PaymentMethod.ESPECES,
                date,
                "Admin"
        );

        assertEquals(1, payment.id());
        assertEquals(0, payment.amount().compareTo(new BigDecimal("500.00")));
        assertEquals(PaymentMethod.ESPECES, payment.method());
        assertEquals(date, payment.paidAt());
        assertEquals("Admin", payment.authorName());
    }

    @Test
    void paymentMethodShouldHaveCorrectLabels() {
        assertEquals("Espèces", PaymentMethod.ESPECES.getLabel());
        assertEquals("Carte", PaymentMethod.CARTE.getLabel());
        assertEquals("Virement", PaymentMethod.VIREMENT.getLabel());
        assertEquals("Chèque", PaymentMethod.CHEQUE.getLabel());
    }

    @Test
    void paymentMethodToStringShouldReturnLabel() {
        assertEquals("Espèces", PaymentMethod.ESPECES.toString());
        assertEquals("Carte", PaymentMethod.CARTE.toString());
    }

    @Test
    void paymentShouldAcceptNullAuthorName() {
        Payment payment = new Payment(
                2,
                new BigDecimal("100.00"),
                PaymentMethod.CARTE,
                LocalDate.now(),
                null
        );

        assertNotNull(payment);
        assertEquals(null, payment.authorName());
    }
}
