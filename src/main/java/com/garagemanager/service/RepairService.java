package com.garagemanager.service;

import com.garagemanager.dao.NotificationDao;
import com.garagemanager.dao.RepairAssignmentDao;
import com.garagemanager.dao.RepairDao;
import com.garagemanager.dao.UserDao;
import com.garagemanager.model.AssignmentChange;
import com.garagemanager.model.NotificationType;
import com.garagemanager.model.Repair;
import com.garagemanager.model.User;
import com.garagemanager.util.Session;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

/**
 * Regles d'acces (cahier des charges, section 4) :
 * le Responsable gere tout ; l'Employe ne voit que les reparations qui lui sont affectees et ne peut
 * modifier que leur statut et leur diagnostic. Ces regles sont appliquees ICI, pas seulement dans les ecrans.
 */
public class RepairService {
    public static final List<String> STATUSES = List.of(
        "RECEPTION","DIAGNOSTIC","ATTENTE_PIECES","EN_COURS","TERMINEE","LIVREE");
    public static final Map<String,String> LABELS = Map.of(
        "RECEPTION","Réception","DIAGNOSTIC","Diagnostic","ATTENTE_PIECES","Attente pièces",
        "EN_COURS","En cours","TERMINEE","Terminée","LIVREE","Livrée");

    private final RepairDao dao = new RepairDao();
    private final RepairAssignmentDao assignments = new RepairAssignmentDao();
    private final NotificationDao notifications = new NotificationDao();
    private final UserDao users = new UserDao();

    /** 0 pour le Responsable (tout voir), sinon l'id de l'employe connecte. */
    private static int visibilityFilter() { return Session.isResponsable() ? 0 : Session.currentUserId(); }

    public List<Repair> search(String query) throws SQLException { return dao.search(query, "", visibilityFilter()); }

    public List<Repair> historyByVehicle(int vehicleId) throws SQLException {
        return dao.historyByVehicle(vehicleId, visibilityFilter());
    }

    /** Creation / modification complete d'un dossier : Responsable uniquement. */
    public void save(Repair r) throws SQLException {
        Session.requireResponsable();
        if (r.getVehicleId() <= 0) throw new BusinessException("Veuillez sélectionner un véhicule.");
        if (r.getProblem() == null || r.getProblem().trim().length() < 4)
            throw new BusinessException("Décrivez le problème (4 caractères minimum).");
        if (r.getMileage() < 0) throw new BusinessException("Le kilométrage ne peut pas être négatif.");
        if (r.getReceivedDate() == null) throw new BusinessException("La date de réception est obligatoire.");
        if (r.getStatus() == null || !STATUSES.contains(r.getStatus()))
            throw new BusinessException("Statut de réparation invalide.");
        r.setProblem(r.getProblem().trim());
        r.setDiagnosis(r.getDiagnosis()==null || r.getDiagnosis().isBlank()?null:r.getDiagnosis().trim());
        if ("LIVREE".equals(r.getStatus())) {
            if (r.getDeliveredDate()==null) r.setDeliveredDate(LocalDate.now());
        } else r.setDeliveredDate(null);
        if (r.getId()==0) r.setId(dao.insert(r)); else dao.update(r);
    }

    /**
     * Changement de statut. Employe : seulement sur une reparation qui lui est affectee,
     * et les Responsables sont notifies (auteur, date, ancien -> nouveau statut).
     */
    public void changeStatus(Repair r, String status) throws SQLException {
        if (!STATUSES.contains(status)) throw new BusinessException("Statut invalide.");
        Repair current = loadForWrite(r.getId());
        if (status.equals(current.getStatus())) return;
        dao.updateStatus(current.getId(), status, "LIVREE".equals(status) ? LocalDate.now() : null);
        if (!Session.isResponsable()) notifyStatus(current, status);
    }

    /** Mise a jour du diagnostic et du statut par un employe affecte (ou par le Responsable, sans notification). */
    public void updateDiagnosisAndStatus(int repairId, String diagnosis, String status) throws SQLException {
        if (!STATUSES.contains(status)) throw new BusinessException("Statut invalide.");
        Repair current = loadForWrite(repairId);
        String newDiagnosis = diagnosis == null || diagnosis.isBlank() ? null : diagnosis.trim();
        boolean diagnosisChanged = !Objects.equals(newDiagnosis, current.getDiagnosis());
        boolean statusChanged = !status.equals(current.getStatus());
        if (!diagnosisChanged && !statusChanged) return;
        dao.updateDiagnosisAndStatus(repairId, newDiagnosis, status,
                "LIVREE".equals(status) ? (statusChanged ? LocalDate.now() : current.getDeliveredDate()) : null);
        if (!Session.isResponsable()) {
            if (statusChanged) notifyStatus(current, status);
            if (diagnosisChanged) notifications.notifyResponsables(Session.currentUserId(), repairId,
                    NotificationType.DIAGNOSIS_CHANGE, current.getVehicleDescription() + " — Diagnostic modifié");
        }
    }

    /** Ids des employes affectes a la reparation. */
    public Set<Integer> assignedEmployeeIds(int repairId) throws SQLException {
        Session.requireResponsable();
        return assignments.findEmployeeIds(repairId);
    }

    /**
     * Le Responsable fixe la liste des employes affectes (un ou plusieurs). Chaque nouvel employe est notifie.
     */
    public AssignmentChange assign(int repairId, Collection<Integer> employeeIds) throws SQLException {
        Session.requireResponsable();
        Repair repair = dao.findById(repairId).orElseThrow(() -> new BusinessException("Cette réparation n'existe plus."));
        Set<Integer> valid = new HashSet<>();
        for (User u : users.findActiveEmployees()) valid.add(u.getId());
        for (Integer id : employeeIds)
            if (!valid.contains(id)) throw new BusinessException("Seuls des employés actifs peuvent être affectés.");
        return assignments.replace(repairId, new LinkedHashSet<>(employeeIds), Session.currentUserId(),
                assignmentMessage(repair));
    }

    static String assignmentMessage(Repair r) {
        return "Réparation affectée : " + r.getVehicleDescription() + " — " + r.getProblem();
    }

    static String statusMessage(Repair r, String newStatus) {
        return r.getVehicleDescription() + " — Statut : " + LABELS.getOrDefault(r.getStatus(), r.getStatus())
                + " → " + LABELS.getOrDefault(newStatus, newStatus);
    }

    private void notifyStatus(Repair before, String newStatus) throws SQLException {
        notifications.notifyResponsables(Session.currentUserId(), before.getId(),
                NotificationType.STATUS_CHANGE, statusMessage(before, newStatus));
    }

    /** Charge la reparation depuis la base (pas l'objet de l'ecran, peut-etre perime) et verifie le droit d'ecriture. */
    private Repair loadForWrite(int repairId) throws SQLException {
        Repair current = dao.findById(repairId).orElseThrow(() -> new BusinessException("Cette réparation n'existe plus."));
        if (!Session.isResponsable() && !assignments.isAssigned(repairId, Session.currentUserId()))
            throw new BusinessException("Cette réparation ne vous est pas affectée.");
        return current;
    }
}
