package com.garagemanager.util;

import com.garagemanager.model.FinanceOverview;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FinanceCalcTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 16);

    @Test void withoutBoundsShowsLastTwelveMonths() {
        List<YearMonth> m = FinanceCalc.months(null, null, TODAY);
        assertEquals(12, m.size());
        assertEquals(YearMonth.of(2025, 12), m.get(0));
        assertEquals(YearMonth.of(2026, 11), m.get(11));
    }

    @Test void boundedPeriodCoversEveryMonthInclusive() {
        List<YearMonth> m = FinanceCalc.months(LocalDate.of(2026, 1, 15), LocalDate.of(2026, 3, 2), TODAY);
        assertEquals(List.of(YearMonth.of(2026, 1), YearMonth.of(2026, 2), YearMonth.of(2026, 3)), m);
    }

    @Test void veryLongPeriodIsCappedToMostRecentMonths() {
        List<YearMonth> m = FinanceCalc.months(LocalDate.of(2015, 1, 1), LocalDate.of(2026, 6, 30), TODAY);
        assertEquals(FinanceCalc.MAX_MONTHS, m.size());
        assertEquals(YearMonth.of(2026, 6), m.get(m.size() - 1));
    }

    @Test void onlyFromBoundGoesUpToToday() {
        List<YearMonth> m = FinanceCalc.months(LocalDate.of(2026, 9, 1), null, TODAY);
        assertEquals(3, m.size());
    }

    @Test void invertedPeriodGivesNothing() {
        assertTrue(FinanceCalc.months(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 3, 1), TODAY).isEmpty());
    }

    @Test void fillUsesZeroForMissingMonths() {
        YearMonth jan = YearMonth.of(2026, 1), feb = YearMonth.of(2026, 2);
        List<FinanceOverview.MonthPoint> p = FinanceCalc.fill(List.of(jan, feb),
                Map.of(jan, new BigDecimal("100")), Map.of(feb, new BigDecimal("40")));
        assertEquals(0, new BigDecimal("100").compareTo(p.get(0).revenue()));
        assertEquals(0, BigDecimal.ZERO.compareTo(p.get(0).expenses()));
        assertEquals(0, BigDecimal.ZERO.compareTo(p.get(1).revenue()));
        assertEquals(0, new BigDecimal("40").compareTo(p.get(1).expenses()));
    }

    @Test void labelsAndYearDetection() {
        assertEquals(3, FinanceCalc.parse("2026-03").getMonthValue());
        assertTrue(FinanceCalc.label(YearMonth.of(2026, 1), true).endsWith("26"));
        assertFalse(FinanceCalc.label(YearMonth.of(2026, 1), false).contains("26"));
        assertTrue(FinanceCalc.spansSeveralYears(List.of(YearMonth.of(2025, 12), YearMonth.of(2026, 1))));
        assertFalse(FinanceCalc.spansSeveralYears(List.of(YearMonth.of(2026, 1), YearMonth.of(2026, 2))));
        assertFalse(FinanceCalc.spansSeveralYears(List.of()));
    }

    @Test void overviewResultAndRatios() {
        FinanceOverview o = new FinanceOverview(new BigDecimal("1000"), new BigDecimal("250"), List.of(), List.of());
        assertEquals(0, new BigDecimal("750").compareTo(o.result()));
        assertEquals(1.0, o.revenueRatio(), 0.0001);
        assertEquals(0.25, o.expensesRatio(), 0.0001);
        FinanceOverview loss = new FinanceOverview(new BigDecimal("100"), new BigDecimal("400"), List.of(), List.of());
        assertTrue(loss.result().signum() < 0);
        assertEquals(1.0, loss.expensesRatio(), 0.0001);
        FinanceOverview empty = new FinanceOverview(BigDecimal.ZERO, BigDecimal.ZERO, List.of(), List.of());
        assertEquals(0.0, empty.revenueRatio());
    }
}
