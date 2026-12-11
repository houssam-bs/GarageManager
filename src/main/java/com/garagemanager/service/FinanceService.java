package com.garagemanager.service;

import com.garagemanager.dao.FinanceDao;
import com.garagemanager.model.ExpenseCategory;
import com.garagemanager.model.FinanceOverview;
import com.garagemanager.model.FinanceReport;
import com.garagemanager.model.Operation;
import com.garagemanager.util.FinanceCalc;
import com.garagemanager.util.Session;
import com.garagemanager.util.Validators;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Revenus (paiements), depenses et statistiques : reserve au Responsable (cahier des charges, section 4). */
public class FinanceService {
    static final int RECENT_LIMIT = 15;

    private final FinanceDao dao = new FinanceDao();

    /** Chiffres de la periode [from, to] (null = sans borne) + graphique mensuel + operations recentes. */
    public FinanceOverview overview(LocalDate from, LocalDate to) throws SQLException {
        Session.requireResponsable();
        if (from != null && to != null && from.isAfter(to))
            throw new BusinessException("La date de début est après la date de fin.");
        FinanceDao.Summary summary = dao.summary(from, to);
        List<YearMonth> months = FinanceCalc.months(from, to, LocalDate.now());
        List<FinanceOverview.MonthPoint> points = FinanceCalc.fill(
                months, summary.revenueByMonth(), summary.expensesByMonth());
        List<Operation> recent = dao.recent(from, to, RECENT_LIMIT);
        return new FinanceOverview(summary.revenue(), summary.expenses(), points, recent);
    }

    /** Rapport financier complet : totaux, evolution mensuelle et toutes les operations. */
    public FinanceReport report(LocalDate from, LocalDate to) throws SQLException {
        Session.requireResponsable();
        if (from != null && to != null && from.isAfter(to))
            throw new BusinessException("La date de début est après la date de fin.");

        FinanceDao.Summary summary = dao.summary(from, to);
        List<YearMonth> months = FinanceCalc.months(from, to, LocalDate.now());
        List<FinanceOverview.MonthPoint> points = FinanceCalc.fill(
                months, summary.revenueByMonth(), summary.expensesByMonth());
        return new FinanceReport(from, to, summary.revenue(), summary.expenses(), points, dao.operations(from, to));
    }

    public void addExpense(String description, ExpenseCategory category, String amountText, LocalDate date) throws SQLException {
        Session.requireResponsable();
        String desc = Validators.blankToNull(description);
        if (desc == null) throw new BusinessException("La description de la dépense est obligatoire.");
        if (desc.length() > 150) throw new BusinessException("La description est trop longue (150 caractères max).");
        if (category == null) throw new BusinessException("Choisissez la catégorie de la dépense.");
        BigDecimal amount = parseAmount(amountText);
        if (date == null) throw new BusinessException("Choisissez la date de la dépense.");
        if (date.isAfter(LocalDate.now())) throw new BusinessException("La date de la dépense ne peut pas être dans le futur.");
        dao.insertExpense(desc, category, amount, date, Session.currentUserId());
    }

    /** Supprime une depense saisie par erreur (les revenus, eux, viennent des paiements et ne se suppriment pas ici). */
    public void deleteExpense(Operation op) throws SQLException {
        Session.requireResponsable();
        if (op.revenue()) throw new BusinessException("Un paiement ne peut pas être supprimé depuis les Finances.");
        dao.deleteExpense(op.id());
    }

    static BigDecimal parseAmount(String text) {
        BigDecimal v;
        try {
            v = Validators.parsePrice(text);
        } catch (NumberFormatException | NullPointerException e) {
            throw new BusinessException("Montant invalide (nombre positif, 2 décimales max, ex. 1 200,00).");
        }
        if (v.signum() <= 0) throw new BusinessException("Le montant de la dépense doit être supérieur à 0.");
        return v;
    }
}
