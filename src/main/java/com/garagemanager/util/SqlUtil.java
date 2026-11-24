package com.garagemanager.util;

public final class SqlUtil {
    private SqlUtil() {}

    /** Motif LIKE "contient" ; les caracteres speciaux (\ % _) saisis par l'utilisateur sont echappes. */
    public static String contains(String input) {
        String s = input == null ? "" : input.trim();
        s = s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + s + "%";
    }
}
