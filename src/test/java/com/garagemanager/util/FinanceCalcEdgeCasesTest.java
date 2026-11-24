
package com.garagemanager.util;

import com.garagemanager.model.FinanceOverview;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FinanceCalcEdgeCasesTest {

    @Test
    void singleMonthPeriodShouldReturnOneMonth() {
        LocalDate date = LocalDate.of(2026, 5, 15);

        List<YearMonth> months =
                FinanceCalc.months(date, date, LocalDate.now());

        assertEquals(1, months.size());
        assertEquals(YearMonth.of(2026, 5), months.get(0));
    }

    @Test
    void onlyToBoundShouldShowLastTwelveMonths() {
        List<YearMonth> months = FinanceCalc.months(
                null,
                LocalDate.of(2025, 6, 15),
                LocalDate.of(2026, 11, 19)
        );

        assertEquals(12, months.size());
        assertEquals(YearMonth.of(2024, 7), months.get(0));
        assertEquals(YearMonth.of(2025, 6), months.get(11));
    }

    @Test
    void fillShouldReturnEmptyListWhenNoMonthsProvided() {
        List<FinanceOverview.MonthPoint> result =
                FinanceCalc.fill(List.of(), Map.of(), Map.of());

        assertTrue(result.isEmpty());
    }

    @Test
    void labelShouldIncludeCorrectYear() {
        String label = FinanceCalc.label(
                YearMonth.of(2026, 3), true
        );

        assertTrue(label.endsWith("26"));
    }

    @Test
    void parseShouldRejectInvalidMonth() {
        assertThrows(
                java.time.format.DateTimeParseException.class,
                () -> FinanceCalc.parse("2026-13")
        );
    }
}