package com.garagemanager.service;

import com.garagemanager.model.ExpenseCategory;
import com.garagemanager.model.Operation;
import com.garagemanager.model.Role;
import com.garagemanager.model.User;
import com.garagemanager.util.Session;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class FinanceServiceTest {

    private static void loginAs(Role role) {
        User u = new User();
        u.setId(1);
        u.setFullName("Test");
        u.setEmail("t@g.ma");
        u.setRole(role);
        Session.login(u);
    }

    @Test void expenseAmountRules() {
        assertEquals(0, new BigDecimal("1200.50").compareTo(FinanceService.parseAmount("1 200,50")));
        assertThrows(BusinessException.class, () -> FinanceService.parseAmount("0"));
        assertThrows(BusinessException.class, () -> FinanceService.parseAmount("-5"));
        assertThrows(BusinessException.class, () -> FinanceService.parseAmount("abc"));
        assertThrows(BusinessException.class, () -> FinanceService.parseAmount("1,234"));
        assertThrows(BusinessException.class, () -> FinanceService.parseAmount(""));
        assertThrows(BusinessException.class, () -> FinanceService.parseAmount(null));
    }

    @Test void employeeCannotUseFinances() {
        loginAs(Role.EMPLOYE);
        assertThrows(RuntimeException.class, () -> new FinanceService().overview(null, null));
        assertThrows(RuntimeException.class, () -> new FinanceService().report(null, null));
        assertThrows(RuntimeException.class, () ->
                new FinanceService().addExpense("Loyer", ExpenseCategory.LOYER, "100", LocalDate.now()));
        Operation op = new Operation(1, LocalDate.now(), false, "x", ExpenseCategory.AUTRE, BigDecimal.TEN);
        assertThrows(RuntimeException.class, () -> new FinanceService().deleteExpense(op));
        Session.logout();
    }

    @Test void responsableInputIsValidatedBeforeAnyDatabaseAccess() {
        loginAs(Role.RESPONSABLE);
        FinanceService s = new FinanceService();
        assertThrows(BusinessException.class, () -> s.addExpense(" ", ExpenseCategory.AUTRE, "10", LocalDate.now()));
        assertThrows(BusinessException.class, () -> s.addExpense("x".repeat(151), ExpenseCategory.AUTRE, "10", LocalDate.now()));
        assertThrows(BusinessException.class, () -> s.addExpense("Loyer", null, "10", LocalDate.now()));
        assertThrows(BusinessException.class, () -> s.addExpense("Loyer", ExpenseCategory.LOYER, "0", LocalDate.now()));
        assertThrows(BusinessException.class, () -> s.addExpense("Loyer", ExpenseCategory.LOYER, "10", null));
        assertThrows(BusinessException.class, () -> s.addExpense("Loyer", ExpenseCategory.LOYER, "10", LocalDate.now().plusDays(1)));
        assertThrows(BusinessException.class, () -> s.overview(LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 1)));
        assertThrows(BusinessException.class, () -> s.report(LocalDate.of(2026, 5, 2), LocalDate.of(2026, 5, 1)));
        Operation payment = new Operation(1, LocalDate.now(), true, "Paiement", null, BigDecimal.TEN);
        assertThrows(BusinessException.class, () -> s.deleteExpense(payment));
        Session.logout();
    }
}
