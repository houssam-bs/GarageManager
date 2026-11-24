package com.garagemanager.service;

import com.garagemanager.model.Client;
import com.garagemanager.model.Part;
import com.garagemanager.model.Repair;
import com.garagemanager.model.Role;
import com.garagemanager.model.User;
import com.garagemanager.util.Session;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Droits du cahier des charges (section 4), verifies cote service :
 * un Employe est refuse AVANT tout acces a la base (aucune connexion n'est necessaire ici).
 */
class AccessRulesTest {

    private static void loginAs(Role role) {
        User u = new User();
        u.setId(7);
        u.setFullName("Test User");
        u.setEmail("t@garage.ma");
        u.setRole(role);
        Session.login(u);
    }

    private static void assertRefused(org.junit.jupiter.api.function.Executable action) {
        BusinessException e = assertThrows(BusinessException.class, action);
        assertTrue(e.getMessage().contains("Responsable"), e.getMessage());
    }

    @Test void employeeCannotManageRepairsAssignmentsOrAccounts() {
        loginAs(Role.EMPLOYE);
        assertRefused(() -> new RepairService().save(new Repair()));
        assertRefused(() -> new RepairService().assign(1, List.of(2)));
        assertRefused(() -> new RepairService().assignedEmployeeIds(1));
        assertRefused(() -> new UserService().create("Nom", "a@b.ma", Role.EMPLOYE));
        assertRefused(() -> new UserService().list());
        assertRefused(() -> new UserService().resetCode(new User()));
    }

    @Test void employeeCannotChangeStockClientsOrVehicles() {
        loginAs(Role.EMPLOYE);
        assertRefused(() -> new PartService().save(new Part()));
        assertRefused(() -> new ClientService().save(new Client()));
        assertRefused(() -> new VehicleService().save(new com.garagemanager.model.Vehicle(), "0"));
        assertRefused(() -> new RepairPartService().add(1, 1, 1));
        assertRefused(() -> new RepairPartService().availableParts());
    }

    @Test void sessionTracksRoleAndId() {
        loginAs(Role.RESPONSABLE);
        assertTrue(Session.isResponsable());
        assertEquals(7, Session.currentUserId());
        loginAs(Role.EMPLOYE);
        assertFalse(Session.isResponsable());
        Session.logout();
        assertEquals(0, Session.currentUserId());
    }

    @Test void codeExpiryIsChecked() {
        Instant now = Instant.parse("2026-11-16T10:00:00Z");
        assertTrue(AuthService.isExpired(null, now));
        assertTrue(AuthService.isExpired(now.minusSeconds(1), now));
        assertTrue(AuthService.isExpired(now, now));
        assertFalse(AuthService.isExpired(now.plusSeconds(60), now));
    }

    @Test void notificationMessagesNameVehicleAndChange() {
        Repair r = new Repair();
        r.setPlate("12345-A-6");
        r.setVehicleLabel("Dacia Logan");
        r.setProblem("Bruit au freinage");
        r.setStatus("DIAGNOSTIC");
        assertEquals("Réparation affectée : 12345-A-6 · Dacia Logan — Bruit au freinage", RepairService.assignmentMessage(r));
        assertEquals("12345-A-6 · Dacia Logan — Statut : Diagnostic → En cours", RepairService.statusMessage(r, "EN_COURS"));
    }

    @Test void newAccountsMustSetTheirPasswordAndShowTheirState() {
        User u = new User();
        u.setFullName("Karim Alaoui");
        assertTrue(u.isMustSetPassword());
        assertEquals("En attente d'activation", u.getStatusLabel());
        assertEquals("KA", u.getInitials());
        u.setMustSetPassword(false);
        assertEquals("Actif", u.getStatusLabel());
        u.setActive(false);
        assertEquals("Désactivé", u.getStatusLabel());
    }
}
