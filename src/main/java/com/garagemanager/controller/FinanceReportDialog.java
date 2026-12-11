
package com.garagemanager.controller;

import com.garagemanager.model.FinanceOverview;
import com.garagemanager.model.FinanceReport;
import com.garagemanager.model.Operation;
import com.garagemanager.util.Money;
import com.garagemanager.util.Ui;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Screen;
import javafx.stage.Window;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Fenetre de consultation et d'export du rapport financier dynamique. */
final class FinanceReportDialog {

    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final ButtonType EXPORT =
            new ButtonType("Exporter CSV", ButtonBar.ButtonData.OTHER);

    private FinanceReportDialog() {}

    static void show(FinanceReport report, Window owner) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Rapport financier");
        dialog.setHeaderText(periodLabel(report));
        dialog.initOwner(owner);

        Label revenue = metric("Revenus", report.revenue());
        Label expenses = metric("Dépenses", report.expenses());
        Label result = metric("Résultat net", report.result());

        TableView<FinanceOverview.MonthPoint> monthly =
                monthlyTable(report);

        TableView<Operation> operations =
                operationsTable(report);

        VBox content = new VBox(
                12,
                new HBox(12, revenue, expenses, result),
                section(
                        report.from() == null && report.to() == null
                                ? "Synthèse mensuelle (12 derniers mois)"
                                : "Synthèse mensuelle",
                        monthly
                ),
                section(
                        "Détail des opérations (" +
                                report.operations().size() + ")",
                        operations
                )
        );

        content.setPrefWidth(900);
        content.setFillWidth(true);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        Rectangle2D screen = Screen.getPrimary().getVisualBounds();

        double dialogWidth = Math.min(
                1000, screen.getWidth() * 0.90
        );

        double dialogHeight = Math.min(
                680, screen.getHeight() * 0.82
        );

        DialogPane pane = dialog.getDialogPane();
        pane.setContent(scroll);
        pane.getButtonTypes().setAll(EXPORT, ButtonType.CLOSE);
        pane.setPrefSize(dialogWidth, dialogHeight);

        dialog.setResizable(true);
        Ui.style(dialog);

        dialog.showAndWait().ifPresent(button -> {
            if (button == EXPORT) {
                exportCsv(report, owner);
            }
        });
    }

    private static Label metric(String title, BigDecimal value) {
        Label label = new Label(
                title + "\n" + Money.format(value)
        );

        label.getStyleClass().addAll("card", "mini-value");
        label.setMinWidth(250);
        label.setMaxWidth(Double.MAX_VALUE);
        label.setWrapText(true);

        return label;
    }

    private static VBox section(String title, TableView<?> table) {
        Label heading = new Label(title);
        heading.getStyleClass().add("card-title");

        return new VBox(7, heading, table);
    }

    private static TableView<FinanceOverview.MonthPoint> monthlyTable(
            FinanceReport report) {

        TableView<FinanceOverview.MonthPoint> table =
                new TableView<>();

        TableColumn<FinanceOverview.MonthPoint, String> month =
                new TableColumn<>("Mois");

        month.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        c.getValue().month().toString()
                )
        );

        TableColumn<FinanceOverview.MonthPoint, String> revenue =
                new TableColumn<>("Revenus");

        revenue.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        Money.format(c.getValue().revenue())
                )
        );

        TableColumn<FinanceOverview.MonthPoint, String> expenses =
                new TableColumn<>("Dépenses");

        expenses.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        Money.format(c.getValue().expenses())
                )
        );

        TableColumn<FinanceOverview.MonthPoint, String> result =
                new TableColumn<>("Résultat");

        result.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        Money.format(
                                c.getValue().revenue()
                                        .subtract(c.getValue().expenses())
                        )
                )
        );

        table.getColumns().setAll(
                List.of(month, revenue, expenses, result)
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setPrefHeight(170);
        table.getItems().setAll(report.months());

        return table;
    }

    private static TableView<Operation> operationsTable(
            FinanceReport report) {

        TableView<Operation> table = new TableView<>();

        TableColumn<Operation, String> date =
                new TableColumn<>("Date");

        date.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        DAY.format(c.getValue().date())
                )
        );

        TableColumn<Operation, String> type =
                new TableColumn<>("Type");

        type.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        c.getValue().badgeText()
                )
        );

        TableColumn<Operation, String> label =
                new TableColumn<>("Description");

        label.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        c.getValue().label()
                )
        );

        TableColumn<Operation, String> amount =
                new TableColumn<>("Montant");

        amount.setCellValueFactory(c ->
                new ReadOnlyStringWrapper(
                        Money.format(c.getValue().amount())
                )
        );

        table.getColumns().setAll(
                List.of(date, type, label, amount)
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setPrefHeight(320);
        table.getItems().setAll(report.operations());

        return table;
    }

    private static String periodLabel(FinanceReport report) {
        if (report.from() == null && report.to() == null) {
            return "Toutes périodes";
        }

        if (report.from() == null) {
            return "Jusqu'au " + DAY.format(report.to());
        }

        if (report.to() == null) {
            return "Depuis le " + DAY.format(report.from());
        }

        return "Du " + DAY.format(report.from())
                + " au " + DAY.format(report.to());
    }

    private static void exportCsv(
            FinanceReport report, Window owner) {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Exporter le rapport financier");

        chooser.setInitialFileName(
                "rapport_financier_" +
                        DAY.format(LocalDate.now()).replace('/', '-') +
                        ".csv"
        );

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "Fichier CSV", "*.csv"
                )
        );

        java.io.File file = chooser.showSaveDialog(owner);

        if (file == null) {
            return;
        }

        try (BufferedWriter writer = new BufferedWriter(
                new java.io.OutputStreamWriter(
                        Files.newOutputStream(file.toPath()),
                                StandardCharsets.UTF_16LE))) {

            // BOM UTF-8 pour les accents dans Excel.
            writer.write('\uFEFF');

            // Force Excel to use comma as CSV separator.
            writer.write("sep=,");
            writer.newLine();

            writer.write(
                    "Rapport financier," +
                            csv(periodLabel(report))
            );
            writer.newLine();

            writer.write("Revenus," + csv(raw(report.revenue())));
            writer.newLine();

            writer.write("Dépenses," + csv(raw(report.expenses())));
            writer.newLine();

            writer.write("Résultat net," + csv(raw(report.result())));
            writer.newLine();
            writer.newLine();

            writer.write(
                    report.from() == null && report.to() == null
                            ? "Synthèse mensuelle (12 derniers mois)"
                            : "Synthèse mensuelle"
            );
            writer.newLine();

            writer.write("Mois,Revenus,Dépenses,Résultat");
            writer.newLine();

            for (FinanceOverview.MonthPoint point : report.months()) {
                writer.write(
                        csv(point.month().toString()) + "," +
                        raw(point.revenue()) + "," +
                        raw(point.expenses()) + "," +
                        raw(point.revenue().subtract(point.expenses()))
                );

                writer.newLine();
            }

            writer.newLine();

            writer.write("Détail des opérations");
            writer.newLine();

            writer.write("Date,Type,Description,Montant");
            writer.newLine();

            for (Operation op : report.operations()) {
                writer.write(
                        csv(DAY.format(op.date())) + "," +
                        csv(op.badgeText()) + "," +
                        csv(op.label()) + "," +
                        raw(op.amount())
                );

                writer.newLine();
            }

            Alert alert = new Alert(
                    Alert.AlertType.INFORMATION,
                    "Le rapport a été exporté avec succès.",
                    ButtonType.OK
            );

            alert.setHeaderText(null);
            alert.setTitle("Export terminé");

            Ui.style(alert);
            alert.showAndWait();

        } catch (IOException e) {
            Ui.error(e);
        }
    }

    private static String raw(BigDecimal amount) {
        return amount == null
                ? "0.00"
                : amount.toPlainString();
    }

    private static String csv(String value) {
        String safe = value == null
                ? ""
                : value.replace("\"", "\"\"");

        return "\"" + safe + "\"";
    }
}
