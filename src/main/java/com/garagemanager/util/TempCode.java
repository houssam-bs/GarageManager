package com.garagemanager.util;

import java.security.SecureRandom;

/** Code d'acces temporaire : 8 caracteres sans ambiguite (pas de 0/O, 1/I/L), affiche "ABCD-2345". */
public final class TempCode {
    private static final String ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    public static final int LENGTH = 8;

    private TempCode() {}

    public static String generate() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < LENGTH; i++) {
            if (i == LENGTH / 2) sb.append('-');
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    /** Tolere minuscules, espaces et tiret a la saisie. */
    public static String normalize(String input) {
        return input == null ? "" : input.toUpperCase().replaceAll("[\\s-]", "");
    }
}
