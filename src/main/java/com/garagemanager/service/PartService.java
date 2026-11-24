package com.garagemanager.service;

import com.garagemanager.dao.PartDao;
import com.garagemanager.model.Part;
import com.garagemanager.model.StockStats;
import com.garagemanager.util.Session;
import com.garagemanager.util.Validators;

import java.sql.SQLException;
import java.util.List;

public class PartService {
    private final PartDao dao = new PartDao();

    /** Tout ce dont l'ecran Pieces a besoin en un seul passage. */
    public record Overview(List<Part> rows, StockStats stats, List<String> categories) {}

    public Overview overview(String query, String category, boolean alertOnly) throws SQLException {
        List<Part> rows = dao.search(query, category, alertOnly);
        List<Part> all = dao.search("", null, false);   // les cartes ignorent les filtres
        return new Overview(rows, StockStats.of(all), categoriesOf(all));
    }

    public List<Part> search(String query, String category, boolean alertOnly) throws SQLException {
        return dao.search(query, category, alertOnly);
    }

    public int countAlerts() throws SQLException { return dao.countAlerts(); }

    /** Cree (id = 0) ou modifie une piece. */
    public void save(Part p) throws SQLException {
        Session.requireResponsable();
        String err = Validators.part(p.getReference(), p.getName(),
                p.getPrice() == null ? "" : p.getPrice().toPlainString(),
                String.valueOf(p.getQuantity()), String.valueOf(p.getMinThreshold()));
        if (err != null) throw new BusinessException(err);
        p.setReference(Validators.normalizeReference(p.getReference()));
        p.setName(p.getName().trim());
        p.setCategory(Validators.blankToNull(p.getCategory()));
        try {
            if (p.getId() == 0) p.setId(dao.insert(p));
            else dao.update(p);
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState()))
                throw new BusinessException("La référence « " + p.getReference() + " » existe déjà.");
            throw e;
        }
    }

    static List<String> categoriesOf(List<Part> parts) {
        return parts.stream().map(Part::getCategory).filter(c -> c != null && !c.isBlank())
                .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }
}
