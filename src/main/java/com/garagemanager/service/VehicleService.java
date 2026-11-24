package com.garagemanager.service;

import com.garagemanager.dao.VehicleDao;
import com.garagemanager.model.Vehicle;
import com.garagemanager.util.Session;
import com.garagemanager.util.Validators;

import java.sql.SQLException;
import java.util.List;

public class VehicleService {
    private final VehicleDao dao = new VehicleDao();

    public List<Vehicle> search(String query, int clientId) throws SQLException {
        return dao.search(query, clientId);
    }

    /** @param mileageText saisie brute du kilometrage (vide = 0) */
    public void save(Vehicle v, String mileageText) throws SQLException {
        Session.requireResponsable();
        String err = Validators.vehicle(v.getClientId(), v.getPlate(), v.getBrand(), v.getModel(), mileageText);
        if (err != null) throw new BusinessException(err);
        v.setPlate(Validators.normalizePlate(v.getPlate()));
        v.setBrand(v.getBrand().trim());
        v.setModel(v.getModel().trim());
        v.setNotes(Validators.blankToNull(v.getNotes()));
        v.setMileage(mileageText == null || mileageText.trim().isEmpty() ? 0 : Integer.parseInt(mileageText.trim()));
        try {
            if (v.getId() == 0) v.setId(dao.insert(v));
            else dao.update(v);
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) // unique_violation
                throw new BusinessException("La plaque « " + v.getPlate() + " » existe déjà.");
            throw e;
        }
    }

    public void delete(Vehicle v) throws SQLException {
        Session.requireResponsable();
        try {
            dao.delete(v.getId());
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState()))
                throw new BusinessException("Impossible de supprimer ce véhicule : il a un historique de réparations.");
            throw e;
        }
    }
}
