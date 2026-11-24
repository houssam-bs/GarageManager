package com.garagemanager.util;

import com.garagemanager.model.FinanceOverview.MonthPoint;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Calculs purs des statistiques financieres (testables sans base de donnees). */
public final class FinanceCalc {
    /** Au-dela, on ne garde que les derniers mois pour que le graphique reste lisible. */
    public static final int MAX_MONTHS = 24;

    private FinanceCalc() {}

    /**
     * Mois a afficher sur le graphique : de {@code from} a {@code to} si la periode est bornee,
     * sinon les 12 derniers mois jusqu'a {@code today}. Jamais plus de MAX_MONTHS (les plus recents).
     */
    public static List<YearMonth> months(LocalDate from, LocalDate to, LocalDate today) {
        YearMonth end = YearMonth.from(to != null ? to : today);
        YearMonth start = from != null ? YearMonth.from(from) : end.minusMonths(11);
        if (start.isAfter(end)) return List.of();
        if (start.until(end, java.time.temporal.ChronoUnit.MONTHS) + 1 > MAX_MONTHS) start = end.minusMonths(MAX_MONTHS - 1);
        List<YearMonth> out = new ArrayList<>();
        for (YearMonth m = start; !m.isAfter(end); m = m.plusMonths(1)) out.add(m);
        return out;
    }

    /** Un point par mois, 0 quand le mois n'a ni revenu ni depense. */
    public static List<MonthPoint> fill(List<YearMonth> months, Map<YearMonth, BigDecimal> revenue, Map<YearMonth, BigDecimal> expenses) {
        List<MonthPoint> out = new ArrayList<>();
        for (YearMonth m : months)
            out.add(new MonthPoint(m, revenue.getOrDefault(m, BigDecimal.ZERO), expenses.getOrDefault(m, BigDecimal.ZERO)));
        return out;
    }

    /** "janv." ; avec l'annee ("janv. 26") quand le graphique couvre plusieurs annees. */
    public static String label(YearMonth m, boolean withYear) {
        String name = m.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRANCE);
        return withYear ? name + " " + String.format("%02d", m.getYear() % 100) : name;
    }

    public static boolean spansSeveralYears(List<YearMonth> months) {
        return !months.isEmpty() && months.get(0).getYear() != months.get(months.size() - 1).getYear();
    }

    /** "2026-03" (format renvoye par PostgreSQL) -> YearMonth. */
    public static YearMonth parse(String yyyyMm) {
        return YearMonth.parse(yyyyMm);
    }

}
