package com.garagemanager.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PartValidatorsTest {

    @Test void validPart() {
        assertNull(Validators.part("REF-001", "Filtre à huile", "45,50", "2", "5"));
        assertNull(Validators.part("ref 014", "Plaquettes", "1 250.00", "", ""));   // vides = 0
    }

    @Test void referenceIsNormalisedAndChecked() {
        assertEquals("REF-014", Validators.normalizeReference("  ref 014 "));
        assertNotNull(Validators.part("", "X", "1", "0", "0"));
        assertNotNull(Validators.part("!!", "X", "1", "0", "0"));
    }

    @Test void nameAndPriceRequired() {
        assertNotNull(Validators.part("R1", "  ", "1", "0", "0"));
        assertNotNull(Validators.part("R1", "X", "", "0", "0"));
        assertNotNull(Validators.part("R1", "X", "abc", "0", "0"));
        assertNotNull(Validators.part("R1", "X", "-3", "0", "0"));
        assertNotNull(Validators.part("R1", "X", "1,999", "0", "0"));          // 3 decimales
        assertNotNull(Validators.part("R1", "X", "100000000", "0", "0"));      // depasse NUMERIC(10,2)
    }

    @Test void quantitiesMustBeNonNegativeIntegers() {
        assertNotNull(Validators.part("R1", "X", "1", "-1", "0"));
        assertNotNull(Validators.part("R1", "X", "1", "1.5", "0"));
        assertNotNull(Validators.part("R1", "X", "1", "0", "-2"));
    }

    @Test void priceParsingAcceptsFrenchAndEnglishFormats() {
        assertEquals(0, new BigDecimal("45.50").compareTo(Validators.parsePrice("45,50")));
        assertEquals(0, new BigDecimal("1250").compareTo(Validators.parsePrice("1 250")));
        assertThrows(NumberFormatException.class, () -> Validators.parsePrice("x"));
    }

    @Test void likePatternEscapesWildcards() {
        assertEquals("%50\\%%", SqlUtil.contains(" 50% "));
        assertEquals("%a\\_b%", SqlUtil.contains("a_b"));
        assertEquals("%%", SqlUtil.contains(null));
    }

    @Test void moneyIsFormattedInDirhams() {
        assertTrue(Money.format(new BigDecimal("1234.5")).endsWith(",50 DH"));
        assertEquals("0,00 DH", Money.format(null));
    }
}
