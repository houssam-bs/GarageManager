package com.garagemanager.service;

import com.garagemanager.model.BillableRepair;
import com.garagemanager.model.Invoice;
import com.garagemanager.model.PaymentMethod;
import com.garagemanager.model.Repair;
import com.garagemanager.model.Role;
import com.garagemanager.model.User;
import com.garagemanager.util.Session;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class InvoiceServiceTest {

    private static void loginAs(Role role) {
        User u = new User();
        u.setId(1);
        u.setFullName("Test");
        u.setEmail("t@g.ma");
        u.setRole(role);
        Session.login(u);
    }

    @Test void labourParsing() {
        assertEquals(0, BigDecimal.ZERO.compareTo(InvoiceService.parseLabour("")));
        assertEquals(0, new BigDecimal("250.50").compareTo(InvoiceService.parseLabour("250,50")));
        assertThrows(BusinessException.class, () -> InvoiceService.parseLabour("abc"));
        assertThrows(BusinessException.class, () -> InvoiceService.parseLabour("-10"));
    }

    @Test void paymentAmountMustBePositive() {
        assertEquals(0, new BigDecimal("300").compareTo(InvoiceService.parseAmount("300")));
        assertThrows(BusinessException.class, () -> InvoiceService.parseAmount("0"));
        assertThrows(BusinessException.class, () -> InvoiceService.parseAmount("-5"));
        assertThrows(BusinessException.class, () -> InvoiceService.parseAmount(""));
        assertThrows(BusinessException.class, () -> InvoiceService.parseAmount(null));
    }

    @Test void invoiceOfZeroDirhamsIsRefused() {
        loginAs(Role.RESPONSABLE);
        Repair r = new Repair();
        r.setId(5);
        BillableRepair noParts = new BillableRepair(r, BigDecimal.ZERO);
        BusinessException e = assertThrows(BusinessException.class, () -> new InvoiceService().create(noParts, "", null));
        assertTrue(e.getMessage().contains("0 DH"), e.getMessage());
    }

    @Test void paymentInTheFutureIsRefused() {
        loginAs(Role.RESPONSABLE);
        assertThrows(BusinessException.class, () ->
                new InvoiceService().addPayment(new Invoice(), "10", PaymentMethod.ESPECES, LocalDate.now().plusDays(1)));
    }

    @Test void employeeCannotTouchInvoices() {
        loginAs(Role.EMPLOYE);
        InvoiceService s = new InvoiceService();
        assertThrows(BusinessException.class, () -> s.search("", 0, null, null));
        assertThrows(BusinessException.class, () -> s.billableRepairs());
        assertThrows(BusinessException.class, () -> s.create(null, "10", null));
        assertThrows(BusinessException.class, () -> s.addPayment(new Invoice(), "10", PaymentMethod.CARTE, LocalDate.now()));
    }
}
