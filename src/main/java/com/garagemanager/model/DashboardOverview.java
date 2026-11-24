package com.garagemanager.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Tout ce que le tableau de bord affiche (maquette page 1). */
public record DashboardOverview(int clients, int vehicles, int stockAlerts,
                                Map<String, Integer> repairsByStatus,
                                BigDecimal monthRevenue, BigDecimal monthExpenses,
                                List<Repair> recentRepairs) {

    /** Reparations non terminees : tous les statuts sauf TERMINEE et LIVREE. */
    public int repairsInProgress() {
        return repairsByStatus.entrySet().stream()
                .filter(e -> !"TERMINEE".equals(e.getKey()) && !"LIVREE".equals(e.getKey()))
                .mapToInt(Map.Entry::getValue).sum();
    }

    public int repairsTotal() { return repairsByStatus.values().stream().mapToInt(Integer::intValue).sum(); }

    public BigDecimal monthResult() { return monthRevenue.subtract(monthExpenses); }

    /** Largeur de barre d'un statut (0..1) par rapport au statut le plus rempli. */
    public double statusRatio(String status) {
        int max = repairsByStatus.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        return max == 0 ? 0 : repairsByStatus.getOrDefault(status, 0) / (double) max;
    }
}
