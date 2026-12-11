package com.garagemanager.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Rapport financier detaille pour une periode selectionnee. */
public record FinanceReport(
        LocalDate from,
        LocalDate to,
        BigDecimal revenue,
        BigDecimal expenses,
        List<FinanceOverview.MonthPoint> months,
        List<Operation> operations) {

    public BigDecimal result() {
        return revenue.subtract(expenses);
    }
}
