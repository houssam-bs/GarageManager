package com.garagemanager.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorsTest {

    @Test void clientNeedsName() {
        assertNotNull(Validators.client("  ", "", ""));
        assertNull(Validators.client("Karim Benali", "", ""));
    }

    @Test void clientPhoneAndEmailAreOptionalButChecked() {
        assertNull(Validators.client("A", "06 12 34 56 78", "a@b.com"));
        assertNull(Validators.client("A", "+212 6 12-34-56-78", ""));
        assertNotNull(Validators.client("A", "abc", ""));
        assertNotNull(Validators.client("A", "", "not-an-email"));
    }

    @Test void plateIsNormalised() {
        assertEquals("AB-123 CD", Validators.normalizePlate("  ab-123   cd "));
    }

    @Test void vehicleRules() {
        assertNull(Validators.vehicle(1, "AB-123-CD", "Renault", "Clio", "125000"));
        assertNull(Validators.vehicle(1, "12345-A-6", "Dacia", "Logan", ""));
        assertNotNull(Validators.vehicle(0, "AB-123-CD", "Renault", "Clio", "0"));   // pas de client
        assertNotNull(Validators.vehicle(1, "!", "Renault", "Clio", "0"));            // plaque invalide
        assertNotNull(Validators.vehicle(1, "AB-123-CD", "", "Clio", "0"));           // marque vide
        assertNotNull(Validators.vehicle(1, "AB-123-CD", "Renault", "Clio", "-5"));   // km negatif
        assertNotNull(Validators.vehicle(1, "AB-123-CD", "Renault", "Clio", "12k"));  // km non numerique
    }
}
