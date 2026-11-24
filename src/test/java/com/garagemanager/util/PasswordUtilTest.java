package com.garagemanager.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {

    @Test
    void hashedPasswordMatchesOriginal() {
        String hash = PasswordUtil.hash("secret123");
        assertNotEquals("secret123", hash);
        assertTrue(PasswordUtil.matches("secret123", hash));
    }

    @Test
    void wrongPasswordDoesNotMatch() {
        String hash = PasswordUtil.hash("secret123");
        assertFalse(PasswordUtil.matches("autre", hash));
    }

    @Test
    void invalidHashDoesNotThrow() {
        assertFalse(PasswordUtil.matches("x", "pas-un-hash"));
    }
}
