package com.garagemanager.service;

import com.garagemanager.dao.DashboardDao;
import com.garagemanager.dao.FinanceDao;
import com.garagemanager.dao.PartDao;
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
    private final FinanceDao finance = new FinanceDao();

    public DashboardOverview overview() throws SQLException {
        Session.requireResponsable();
        LocalDate start = LocalDate.now().withDayOfMonth(1);
        LocalDate end = start.plusMonths(1).minusDays(1);
        List<Repair> all = new RepairDao().search("", "", 0);
        return new DashboardOverview(
                dao.countClients(), dao.countVehicles(), new PartDao().countAlerts(),
                dao.repairsByStatus(),
                finance.totalRevenue(start, end), finance.totalExpenses(start, end),
                all.subList(0, Math.min(RECENT, all.size())));
    }
}
