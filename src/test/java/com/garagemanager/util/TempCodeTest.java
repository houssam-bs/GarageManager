package com.garagemanager.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TempCodeTest {

    @Test void generatedCodeHasReadableFormat() {
        for (int i = 0; i < 200; i++) {
            String c = TempCode.generate();
            assertTrue(c.matches("[A-HJKMNP-Z2-9]{4}-[A-HJKMNP-Z2-9]{4}"), c);   // pas de 0 O 1 I L
        }
    }

    @Test void codesAreNotRepeated() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 500; i++) seen.add(TempCode.generate());
        assertEquals(500, seen.size());
    }

    @Test void normalizeToleratesCaseSpacesAndDash() {
        assertEquals("ABCD2345", TempCode.normalize("abcd-2345"));
        assertEquals("ABCD2345", TempCode.normalize("  ab cd 2345 "));
        assertEquals("", TempCode.normalize(null));
    }

    @Test void hashedCodeIsNeverStoredInClear() {
        String code = TempCode.generate();
        String hash = PasswordUtil.hash(TempCode.normalize(code));
        assertFalse(hash.contains(TempCode.normalize(code)));
        assertTrue(PasswordUtil.matches(TempCode.normalize(code.toLowerCase()), hash));
        assertFalse(PasswordUtil.matches("WRONG123", hash));
    }
}
