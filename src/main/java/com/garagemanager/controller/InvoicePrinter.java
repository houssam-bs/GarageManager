package com.garagemanager.controller;

import com.garagemanager.model.Invoice;
import com.garagemanager.model.InvoicePart;
import com.garagemanager.model.Payment;
import com.garagemanager.util.Ui;
import javafx.geometry.Insets;
import javafx.print.PrinterJob;
import javafx.print.PageLayout;
import javafx.scene.Scene;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.stage.Window;

import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Impression d'une facture (fond blanc, texte noir) via la boite d'impression du systeme. */
final class InvoicePrinter {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private InvoicePrinter() {}

    static void print(Invoice inv, List<InvoicePart> parts, List<Payment> payments, Window owner) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            Ui.error(new IllegalStateException("Aucune imprimante disponible sur cet ordinateur."));
            return;
        }
        if (!job.showPrintDialog(owner)) return;
        PageLayout layout = job.getJobSettings().getPageLayout();
        double pageWidth = Math.max(180, Math.min(520, layout.getPrintableWidth() - 24));
        VBox page = build(inv, parts, payments, pageWidth);
        page.setMinWidth(pageWidth);
        page.setPrefWidth(pageWidth);
        page.setMaxWidth(pageWidth);
        Scene printScene = new Scene(page, pageWidth, 1000);
        page.applyCss();
        double pageHeight = Math.max(1, page.prefHeight(pageWidth));
        page.setMinHeight(pageHeight);
        page.setPrefHeight(pageHeight);
        page.setMaxHeight(pageHeight);
        page.resize(pageWidth, pageHeight);
        page.layout();
        printScene.getRoot().layout();
        if (job.printPage(page)) job.endJob();
        else Ui.error(new IllegalStateException("L'impression a échoué."));
    }

    static VBox build(Invoice inv, List<InvoicePart> parts, List<Payment> payments) {
        return build(inv, parts, payments, 520);
    }

    private static VBox build(Invoice inv, List<InvoicePart> parts, List<Payment> payments, double pageWidth) {
        VBox page = new VBox(10);
        page.setPadding(new Insets(24));
        page.setPrefWidth(pageWidth);
        double rowWidth = Math.max(120, pageWidth - 48);
        page.setStyle("-fx-background-color: white;");

        page.getChildren().add(text("GarageManager", 22, true));
        page.getChildren().add(text("Facture N° " + inv.getNumber() + " — " + inv.getDate().format(DAY), 16, true));
        page.getChildren().add(text("Client : " + inv.getClientName(), 12, false));
        page.getChildren().add(text("Véhicule : " + inv.getVehicleLabel() + " · " + inv.getPlate(), 12, false));
        page.getChildren().add(text("", 6, false));

        if (inv.getLabour().signum() > 0) {
            String d = inv.getLabourDescription() == null ? "Main-d'œuvre" : "Main-d'œuvre — " + inv.getLabourDescription();
            page.getChildren().add(row(d, printableMoney(inv.getLabour()), false, rowWidth));
        }
        for (InvoicePart p : parts) page.getChildren().add(row(p.label(), printableMoney(p.lineTotal()), false, rowWidth));
        page.getChildren().add(row("TOTAL", printableMoney(inv.getTotal()), true, rowWidth));
        if (!payments.isEmpty()) {
            page.getChildren().add(text("", 6, false));
            for (Payment p : payments)
                page.getChildren().add(row("Payé le " + p.paidAt().format(DAY) + " (" + p.method().getLabel() + ")",
                        printableMoney(p.amount()), false, rowWidth));
        }
        page.getChildren().add(row("Déjà payé", printableMoney(inv.getPaidTotal()), false, rowWidth));
        page.getChildren().add(row("Reste à payer", printableMoney(inv.getRemaining()), true, rowWidth));
        page.getChildren().add(text("Statut : " + inv.getStatus().getLabel(), 12, true));
        return page;
    }

    private static String printableMoney(BigDecimal amount) {
        return (amount == null ? BigDecimal.ZERO : amount)
                .setScale(2, RoundingMode.HALF_UP).toPlainString() + " DH";
    }

    private static Label text(String s, int size, boolean bold) {
        Label l = new Label(s);
        l.setStyle("-fx-text-fill: black; -fx-font-family: \"Arial\"; -fx-font-size: " + size + "px;" + (bold ? " -fx-font-weight: bold;" : ""));
        l.setWrapText(true);
        return l;
    }

    private static HBox row(String left, String right, boolean bold, double width) {
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox r = new HBox(10, text(left, 12, bold), sp, text(right, 12, bold));
        r.setMinWidth(width);
        r.setPrefWidth(width);
        r.setMaxWidth(width);
        r.setStyle("-fx-border-color: transparent transparent #dddddd transparent; -fx-padding: 4 0;");
        return r;
    }
}
