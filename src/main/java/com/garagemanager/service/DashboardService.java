package com.garagemanager.service;

import com.garagemanager.dao.DashboardDao;
import com.garagemanager.dao.RepairDao;
import com.garagemanager.model.DashboardOverview;
import com.garagemanager.model.Repair;
import com.garagemanager.util.Session;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Resume de l'activite : reserve au Responsable (l'employe n'a acces qu'a ses reparations). */
public class DashboardService {
    static final int RECENT = 6;

    private final DashboardDao dao = new DashboardDao();

    public DashboardOverview overview() throws SQLException {
        Session.requireResponsable();
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(1).minusDays(1);
        DashboardDao.Stats stats = dao.overview(start, end);
        List<Repair> recent = new RepairDao().recent(RECENT);
        return new DashboardOverview(stats.clients(), stats.vehicles(), stats.partAlerts(),
                stats.repairsByStatus(), stats.revenue(), stats.expenses(), recent);
    }
}
