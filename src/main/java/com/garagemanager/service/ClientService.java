package com.garagemanager.service;

import com.garagemanager.dao.ClientDao;
import com.garagemanager.model.Client;
import com.garagemanager.util.Session;
import com.garagemanager.util.Validators;

import java.sql.SQLException;
import java.util.List;

public class ClientService {
    private final ClientDao dao = new ClientDao();

    public List<Client> search(String query) throws SQLException {
        return dao.search(query);
    }

    public void save(Client c) throws SQLException {
        Session.requireResponsable();
        String err = Validators.client(c.getFullName(), c.getPhone(), c.getEmail());
        if (err != null) throw new BusinessException(err);
        c.setFullName(c.getFullName().trim());
        c.setPhone(Validators.blankToNull(c.getPhone()));
        c.setEmail(Validators.blankToNull(c.getEmail()));
        c.setAddress(Validators.blankToNull(c.getAddress()));
        if (c.getId() == 0) c.setId(dao.insert(c));
        else dao.update(c);
    }

    public void delete(Client c) throws SQLException {
        Session.requireResponsable();
        if (c.getVehicleCount() > 0)
            throw new BusinessException("Impossible de supprimer « " + c.getFullName() + " » : "
                    + c.getVehicleCount() + " véhicule(s) lui sont rattachés. Supprimez ou réaffectez-les d'abord.");
        try {
            dao.delete(c.getId());
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) // foreign_key_violation
                throw new BusinessException("Impossible de supprimer ce client : il est utilisé ailleurs (réparations, factures).");
            throw e;
        }
    }
}
