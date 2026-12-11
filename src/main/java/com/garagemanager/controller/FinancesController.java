package com.garagemanager.controller;

import com.garagemanager.model.FinanceOverview;
import com.garagemanager.model.Operation;
import com.garagemanager.service.FinanceService;
import com.garagemanager.util.Async;
import com.garagemanager.util.FinanceCalc;
import com.garagemanager.util.Money;
import com.garagemanager.util.Periods;
import com.garagemanager.util.Ui;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/** Ecran Finances (maquette page 4) : periode, trois cartes, graphique mensuel, operations recentes. */
public class FinancesController implements Initializable {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label subtitle, errorLabel, revenueValue, expensesValue, resultValue;
    @FXML private Button reportButton;
    @FXML private ComboBox<String> presetBox;
    @FXML private DatePicker fromPicker, toPicker;
    @FXML private ProgressBar revenueBar, expensesBar;
    @FXML private BarChart<String, Number> chart;
    @FXML private VBox recentBox;

    private final FinanceService service = new FinanceService();
    private int requestSeq;
    private boolean updatingPickers;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        presetBox.getItems().setAll(Periods.labels());
        presetBox.setValue(Periods.ALL);
        presetBox.setOnAction(e -> {
            String label = presetBox.getValue();
            if (label == null) return;
            LocalDate[] range = Periods.range(label, LocalDate.now());
            updatingPickers = true;
            fromPicker.setValue(range == null ? null : range[0]);
            toPicker.setValue(range == null ? null : range[1]);
            updatingPickers = false;
            load();
        });
        fromPicker.valueProperty().addListener((o, a, b) -> customRange());
        toPicker.valueProperty().addListener((o, a, b) -> customRange());
        load();
    }

    /** Dates saisies a la main : la liste de periodes ne correspond plus a rien de precis. */
    private void customRange() {
        if (updatingPickers) return;
        updatingPickers = true;
        presetBox.setValue(null);
        updatingPickers = false;
        load();
    }

    @FXML
    private void onGenerateReport() {
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();
        if (from != null && to != null && from.isAfter(to)) {
            errorLabel.setText("La date de début est après la date de fin.");
            return;
        }
        errorLabel.setText("");
        reportButton.setDisable(true);
        reportButton.setText("Génération...");
        Async.run(() -> service.report(from, to),
                report -> {
                    reportButton.setDisable(false);
                    reportButton.setText("Générer un rapport");
                    FinanceReportDialog.show(report, chart.getScene().getWindow());
                },
                error -> {
                    reportButton.setDisable(false);
                    reportButton.setText("Générer un rapport");
                    Ui.error(error);
                });
    }

    @FXML
    private void onAddExpense() {
        if (ExpenseDialog.show(service)) load();
    }

    private void load() {
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();
        if (from != null && to != null && from.isAfter(to)) {
            errorLabel.setText("La date de début est après la date de fin.");
            return;
        }
        errorLabel.setText("");
        int seq = ++requestSeq;
        Async.run(() -> service.overview(from, to), o -> {
            if (seq == requestSeq) show(o, from, to);
        }, t -> {
            if (seq == requestSeq) Ui.error(t);
        });
    }

    private void show(FinanceOverview o, LocalDate from, LocalDate to) {
        subtitle.setText(from == null && to == null ? "Toutes périodes"
                : (from == null ? "Jusqu'au " + DAY.format(to)
                : to == null ? "Depuis le " + DAY.format(from)
                : "Du " + DAY.format(from) + " au " + DAY.format(to)));
        revenueValue.setText(Money.format(o.revenue()));
        expensesValue.setText(Money.format(o.expenses()));
        resultValue.setText(Money.format(o.result()));
        resultValue.getStyleClass().removeAll("kpi-negative", "kpi-positive");
        resultValue.getStyleClass().add(o.result().signum() < 0 ? "kpi-negative" : "kpi-positive");
        revenueBar.setProgress(o.revenueRatio());
        expensesBar.setProgress(o.expensesRatio());
        fillChart(o);
        fillRecent(o.recent());
    }

    private void fillChart(FinanceOverview o) {
        boolean withYear = FinanceCalc.spansSeveralYears(o.months().stream().map(FinanceOverview.MonthPoint::month).toList());
        XYChart.Series<String, Number> rev = new XYChart.Series<>();
        XYChart.Series<String, Number> exp = new XYChart.Series<>();
        for (FinanceOverview.MonthPoint p : o.months()) {
            String label = FinanceCalc.label(p.month(), withYear);
            rev.getData().add(new XYChart.Data<>(label, p.revenue()));
            exp.getData().add(new XYChart.Data<>(label, p.expenses()));
        }
        chart.getData().setAll(List.of(rev, exp));
        // Couleurs : vert = revenus, gris = depenses (les noeuds n'existent qu'apres le rendu)
        rev.getData().forEach(d -> colorize(d, "bar-revenue-fill"));
        exp.getData().forEach(d -> colorize(d, "bar-expense-fill"));
    }

    private static void colorize(XYChart.Data<String, Number> d, String styleClass) {
        if (d.getNode() != null) d.getNode().getStyleClass().add(styleClass);
        d.nodeProperty().addListener((obs, old, node) -> {
            if (node != null && !node.getStyleClass().contains(styleClass)) node.getStyleClass().add(styleClass);
        });
    }

    private void fillRecent(List<Operation> ops) {
        recentBox.getChildren().clear();
        if (ops.isEmpty()) {
            Label none = new Label("Aucune opération sur cette période.");
            none.getStyleClass().add("muted");
            recentBox.getChildren().add(none);
            return;
        }
        for (Operation op : ops) {
            Label text = new Label(DAY.format(op.date()) + " · " + op.label());
            text.getStyleClass().add("invoice-text");
            Label badge = new Label(op.badgeText());
            badge.getStyleClass().addAll("badge", op.revenue() ? "badge-revenue" : "badge-expense");
            Label amount = new Label((op.revenue() ? "+ " : "− ") + Money.format(op.amount()));
            amount.getStyleClass().add(op.revenue() ? "amount-in" : "amount-out");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox row = new HBox(12, text, spacer, badge, amount);
            row.setAlignment(Pos.CENTER_LEFT);
            if (!op.revenue()) {
                Button del = new Button("Supprimer");
                del.getStyleClass().add("btn-outline");
                del.setOnAction(e -> {
                    if (!Ui.confirm("Supprimer la dépense « " + op.label() + " » (" + Money.format(op.amount()) + ") ?")) return;
                    Async.run(() -> { service.deleteExpense(op); return true; }, r -> load(), t -> { Ui.error(t); load(); });
                });
                row.getChildren().add(del);
            }
            row.getStyleClass().add("mini-card");
            recentBox.getChildren().add(row);
        }
    }
}
