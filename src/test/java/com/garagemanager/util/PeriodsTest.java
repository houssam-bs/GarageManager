package com.garagemanager.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class PeriodsTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 15);

    @Test void allPeriodsHasNoBounds() {
        LocalDate[] r = Periods.range(Periods.ALL, TODAY);
        assertNull(r[0]);
        assertNull(r[1]);
    }

    @Test void thisMonthCoversTheWholeMonth() {
        LocalDate[] r = Periods.range(Periods.THIS_MONTH, TODAY);
        assertEquals(LocalDate.of(2026, 3, 1), r[0]);
        assertEquals(LocalDate.of(2026, 3, 31), r[1]);
    }

    @Test void lastMonthHandlesYearAndShortMonths() {
        LocalDate[] feb = Periods.range(Periods.LAST_MONTH, TODAY);
        assertEquals(LocalDate.of(2026, 2, 1), feb[0]);
        assertEquals(LocalDate.of(2026, 2, 28), feb[1]);
        LocalDate[] dec = Periods.range(Periods.LAST_MONTH, LocalDate.of(2026, 1, 10));
        assertEquals(LocalDate.of(2025, 12, 1), dec[0]);
        assertEquals(LocalDate.of(2025, 12, 31), dec[1]);
    }

    @Test void thisYear() {
        LocalDate[] r = Periods.range(Periods.THIS_YEAR, TODAY);
        assertEquals(LocalDate.of(2026, 1, 1), r[0]);
        assertEquals(LocalDate.of(2026, 12, 31), r[1]);
    }
}
