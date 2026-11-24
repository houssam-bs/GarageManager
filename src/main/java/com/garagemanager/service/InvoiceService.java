package com.garagemanager.service;

import com.garagemanager.dao.InvoiceDao;
import com.garagemanager.model.*;
import com.garagemanager.util.Session;
import com.garagemanager.util.Validators;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Factures et paiements : reserve au Responsable (cahier des charges, section 4). */
public class InvoiceService {
    private final InvoiceDao dao = new InvoiceDao();

    public List<Invoice> search(String query, int clientId, LocalDate from, LocalDate to) throws SQLException {
        Session.requireResponsable();
        return dao.search(query, clientId, from, to);
    }

    public List<BillableRepair> billableRepairs() throws SQLException {
        Session.requireResponsable();
        return dao.findBillable();
    }

    public List<InvoicePart> parts(int invoiceId) throws SQLException {
        Session.requireResponsable();
        return dao.partsOf(invoiceId);
    }

    public List<Payment> payments(int invoiceId) throws SQLException {
        Session.requireResponsable();
        return dao.paymentsOf(invoiceId);
    }

    /**
     * Cree la facture d'une reparation terminee ou livree.
     *
     * @param labourText montant de la main-d'oeuvre saisi (vide = 0)
     * @return l'id de la facture
     */
    public int create(BillableRepair billable, String labourText, String labourDescription) throws SQLException {
        Session.requireResponsable();
        if (billable == null) throw new BusinessException("Choisissez la réparation à facturer.");
        BigDecimal labour = parseLabour(labourText);
        if (labour.add(billable.partsTotal()).signum() <= 0)
            throw new BusinessException("Le total de la facture est de 0 DH : saisissez la main-d'œuvre ou ajoutez des pièces à la réparation.");
        String desc = Validators.blankToNull(labourDescription);
        if (desc != null && desc.length() > 200) throw new BusinessException("La description est trop longue (200 caractères max).");
        int id;
        try {
            id = dao.create(billable.repair().getId(), labour, desc, Session.currentUserId());
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new BusinessException("Cette réparation a déjà une facture.");
            throw e;
        }
        if (id == 0) throw new BusinessException("Seule une réparation terminée ou livrée peut être facturée.");
        return id;
    }

    /** Enregistre un paiement total ou partiel ; le statut de la facture est ensuite recalcule. */
    public void addPayment(Invoice invoice, String amountText, PaymentMethod method, LocalDate paidAt) throws SQLException {
        Session.requireResponsable();
        BigDecimal amount = parseAmount(amountText);
        if (method == null) throw new BusinessException("Choisissez le mode de paiement.");
        if (paidAt == null) throw new BusinessException("Choisissez la date du paiement.");
        if (paidAt.isAfter(LocalDate.now())) throw new BusinessException("La date du paiement ne peut pas être dans le futur.");
        if (!dao.addPayment(invoice.getId(), amount, method, paidAt, Session.currentUserId())) {
            BigDecimal left = dao.findById(invoice.getId()).map(Invoice::getRemaining).orElse(BigDecimal.ZERO);
            throw new BusinessException(left.signum() == 0
                    ? "Cette facture est déjà entièrement payée."
                    : "Le montant dépasse le reste à payer (" + left.toPlainString() + " DH).");
        }
    }

    /** Main-d'oeuvre : vide = 0, sinon montant positif a 2 decimales max. */
    static BigDecimal parseLabour(String text) {
        if (text == null || text.isBlank()) return BigDecimal.ZERO;
        try {
            return Validators.parsePrice(text);
        } catch (NumberFormatException e) {
            throw new BusinessException("Main-d'œuvre invalide (nombre positif, 2 décimales max, ex. 250,00).");
        }
    }

    /** Paiement : montant strictement positif. */
    static BigDecimal parseAmount(String text) {
        BigDecimal v;
        try {
            v = Validators.parsePrice(text);
        } catch (NumberFormatException | NullPointerException e) {
            throw new BusinessException("Montant invalide (nombre positif, 2 décimales max, ex. 300,00).");
        }
        if (v.signum() <= 0) throw new BusinessException("Le montant du paiement doit être supérieur à 0.");
        return v;
    }
}
