package com.garagemanager.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountValidatorsTest {

    @Test void passwordRules() {
        assertNull(Validators.password("garage2026", "garage2026"));
        assertNotNull(Validators.password("court1", "court1"));          // < 8 caracteres
        assertNotNull(Validators.password("seulement", "seulement"));    // pas de chiffre
        assertNotNull(Validators.password("12345678", "12345678"));      // pas de lettre
        assertNotNull(Validators.password("garage2026", "garage2027"));  // confirmation differente
        assertNotNull(Validators.password("a1".repeat(40), null));       // > 72 (limite BCrypt)
        assertNotNull(Validators.password(null, null));
    }

    @Test void userNeedsNameAndValidEmail() {
        assertNull(Validators.user("Salma Idrissi", "salma@garage.ma"));
        assertNotNull(Validators.user(" ", "salma@garage.ma"));
        assertNotNull(Validators.user("Salma", ""));
        assertNotNull(Validators.user("Salma", "pas-un-email"));
    }
}
