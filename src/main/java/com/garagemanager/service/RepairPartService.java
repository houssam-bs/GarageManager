package com.garagemanager.service;

import com.garagemanager.dao.PartDao;
import com.garagemanager.dao.InvoiceDao;
import com.garagemanager.dao.RepairAssignmentDao;
import com.garagemanager.dao.RepairDao;
import com.garagemanager.dao.RepairPartDao;
import com.garagemanager.model.Part;
import com.garagemanager.model.RepairPart;
import com.garagemanager.util.Session;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Pieces utilisees dans une reparation ; chaque ajout / modification / retrait met le stock a jour. */
public class RepairPartService {
    private final RepairPartDao dao = new RepairPartDao();
    private final RepairDao repairDao = new RepairDao();
    private final PartDao partDao = new PartDao();
    private final RepairAssignmentDao assignments = new RepairAssignmentDao();
    private final InvoiceDao invoices = new InvoiceDao();

    /** Le Responsable voit toutes les reparations ; l'employe seulement les lignes de celles qui lui sont affectees. */
    public List<RepairPart> lines(int repairId) throws SQLException {
        if (!Session.isResponsable() && !assignments.isAssigned(repairId, Session.currentUserId()))
            throw new BusinessException("Cette réparation ne vous est pas affectée.");
        return dao.findByRepair(repairId);
    }

    /** Pieces proposables : celles qui ont encore du stock. */
    public List<Part> availableParts() throws SQLException {
        Session.requireResponsable();
        return partDao.search("", null, false).stream().filter(p -> p.getQuantity() > 0).toList();
    }

    public void add(int repairId, int partId, int qty) throws SQLException {
        ensureEditable(repairId);
        if (partId <= 0) throw new BusinessException("Choisissez une pièce.");
        if (qty <= 0) throw new BusinessException("La quantité doit être d'au moins 1.");
        if (!dao.addPart(repairId, partId, qty)) throw insufficient(partId);
    }

    public void setQuantity(RepairPart line, int newQty) throws SQLException {
        ensureEditable(line.getRepairId());
        if (newQty <= 0) throw new BusinessException("La quantité doit être d'au moins 1 (utilisez Retirer pour supprimer la ligne).");
        if (!dao.setQuantity(line.getId(), line.getRepairId(), newQty)) throw insufficient(line.getPartId());
    }

    public void remove(RepairPart line) throws SQLException {
        ensureEditable(line.getRepairId());
        dao.removeLine(line.getId(), line.getRepairId());
    }

    public static BigDecimal total(List<RepairPart> lines) {
        return lines.stream().map(RepairPart::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Une reparation livree est cloturee : on ne touche plus a ses pieces (ni au stock). */
    private void ensureEditable(int repairId) throws SQLException {
        Session.requireResponsable();   // le stock est gere par le Responsable ; l'employe consulte seulement
        String status = repairDao.findStatus(repairId)
                .orElseThrow(() -> new BusinessException("Cette réparation n'existe plus."));
        if ("LIVREE".equals(status))
            throw new BusinessException("Cette réparation est livrée : ses pièces ne peuvent plus être modifiées.");
        if (invoices.existsForRepair(repairId))
            throw new BusinessException("Une facture existe pour cette réparation : ses pièces ne peuvent plus être modifiées.");
    }

    private BusinessException insufficient(int partId) throws SQLException {
        int left = partDao.findById(partId).map(Part::getQuantity).orElse(0);
        return new BusinessException("Stock insuffisant : il reste " + left + " exemplaire(s) de cette pièce.");
    }
}
