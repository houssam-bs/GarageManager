package com.garagemanager.controller;

import com.garagemanager.model.DashboardOverview;
import com.garagemanager.model.Repair;
import com.garagemanager.service.DashboardService;
import com.garagemanager.service.RepairService;
import com.garagemanager.util.Async;
import com.garagemanager.util.Money;
import com.garagemanager.util.Router;
import com.garagemanager.util.Ui;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import java.util.Locale;
import java.util.ResourceBundle;

/** Tableau de bord (maquette page 1) : compteurs, repartition par statut, derniers dossiers. */
public class DashboardController implements Initializable {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label subtitle, dashboardDate, clientsValue, vehiclesValue, inProgressValue, stockValue, revenueValue, resultValue;
    @FXML private VBox statusBox, recentBox;

    private final DashboardService service = new DashboardService();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        dashboardDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)));
        Async.run(service::overview, this::show, Ui::error);
    }

    @FXML private void onNewRepair() { Router.goTo("repairs", null); }

    @FXML private void onNewRepairList() { Router.goTo("repairs", null); }

    @FXML private void onFinances() { Router.goTo("finance", null); }

    private void show(DashboardOverview o) {
        subtitle.setText(o.repairsTotal() + " dossier(s) de réparation au total");
        clientsValue.setText(String.valueOf(o.clients()));
        vehiclesValue.setText(String.valueOf(o.vehicles()));
        inProgressValue.setText(String.valueOf(o.repairsInProgress()));
        stockValue.setText(String.valueOf(o.stockAlerts()));
        stockValue.getStyleClass().removeAll("kpi-negative");
        if (o.stockAlerts() > 0) stockValue.getStyleClass().add("kpi-negative");
        revenueValue.setText(Money.format(o.monthRevenue()));
        resultValue.setText("Résultat net  " + Money.format(o.monthResult()));
        resultValue.getStyleClass().removeAll("kpi-positive", "kpi-negative");
        resultValue.getStyleClass().add(o.monthResult().signum() < 0 ? "kpi-negative" : "kpi-positive");

        statusBox.getChildren().clear();
        for (String status : RepairService.STATUSES) {
            int n = o.repairsByStatus().getOrDefault(status, 0);
            Label name = new Label(RepairService.LABELS.get(status));
            name.getStyleClass().add("dashboard-status-name");
            name.setMinWidth(150);
            ProgressBar bar = new ProgressBar(o.statusRatio(status));
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add("dashboard-progress");
            HBox.setHgrow(bar, Priority.ALWAYS);
            Label count = new Label(String.valueOf(n));
            count.getStyleClass().add("dashboard-status-count");
            count.setMinWidth(40);
            count.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(12, name, bar, count);
            row.setAlignment(Pos.CENTER_LEFT);
            statusBox.getChildren().add(row);
        }

        recentBox.getChildren().clear();
        if (o.recentRepairs().isEmpty()) {
            Label none = new Label("Aucun dossier de réparation pour le moment.");
            none.getStyleClass().add("muted");
            recentBox.getChildren().add(none);
        }
        for (Repair r : o.recentRepairs()) {
            Label title = new Label(r.getVehicleLabel() + " · " + r.getPlate());
            title.getStyleClass().add("dashboard-recent-title");
            Label sub = new Label(r.getProblem() + " — " + r.getClientName() + " — reçu le " + DAY.format(r.getReceivedDate()));
            sub.getStyleClass().add("dashboard-recent-meta");
            VBox left = new VBox(2, title, sub);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            Label badge = new Label(RepairService.LABELS.getOrDefault(r.getStatus(), r.getStatus()));
            badge.getStyleClass().add("dashboard-status-badge");
            HBox row = new HBox(12, left, spacer, badge);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("dashboard-recent-row");
            recentBox.getChildren().add(row);
        }
    }
}
