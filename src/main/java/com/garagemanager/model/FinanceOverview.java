package com.garagemanager.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/** Tout ce que l'ecran Finances affiche pour une periode. */
public record FinanceOverview(BigDecimal revenue, BigDecimal expenses, List<MonthPoint> months, List<Operation> recent) {

    public record MonthPoint(YearMonth month, BigDecimal revenue, BigDecimal expenses) {}

    /** Resultat = revenus - depenses (peut etre negatif). */
    public BigDecimal result() { return revenue.subtract(expenses); }

    /** Part du revenu / des depenses par rapport au plus grand des deux (barres des cartes), entre 0 et 1. */
    public double revenueRatio() { return ratio(revenue); }
    public double expensesRatio() { return ratio(expenses); }

    private double ratio(BigDecimal v) {
        BigDecimal max = revenue.max(expenses);
        return max.signum() == 0 ? 0 : v.divide(max, 4, java.math.RoundingMode.HALF_UP).doubleValue();
    }
}
