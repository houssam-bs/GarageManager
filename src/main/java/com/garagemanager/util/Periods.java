package com.garagemanager.util;

import java.time.LocalDate;
import java.util.List;

/** Filtres de periode du menu "Periode" (Factures ; reutilise par les Finances a l'etape 6). */
public final class Periods {
    public static final String ALL = "Toutes périodes";
    public static final String THIS_MONTH = "Ce mois";
    public static final String LAST_MONTH = "Mois dernier";
    public static final String THIS_YEAR = "Cette année";

    private Periods() {}

    public static List<String> labels() { return List.of(ALL, THIS_MONTH, LAST_MONTH, THIS_YEAR); }

    /** {debut, fin} inclus ; {null, null} = sans limite. */
    public static LocalDate[] range(String label, LocalDate today) {
        if (THIS_MONTH.equals(label)) {
            LocalDate start = today.withDayOfMonth(1);
            return new LocalDate[]{start, start.plusMonths(1).minusDays(1)};
        }
        if (LAST_MONTH.equals(label)) {
            LocalDate start = today.withDayOfMonth(1).minusMonths(1);
            return new LocalDate[]{start, start.plusMonths(1).minusDays(1)};
        }
        if (THIS_YEAR.equals(label)) {
            return new LocalDate[]{LocalDate.of(today.getYear(), 1, 1), LocalDate.of(today.getYear(), 12, 31)};
        }
        return new LocalDate[]{null, null};
    }
}
