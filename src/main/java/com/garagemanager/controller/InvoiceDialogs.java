package com.garagemanager.controller;

import com.garagemanager.model.BillableRepair;
import com.garagemanager.model.Invoice;
import com.garagemanager.model.PaymentMethod;
import com.garagemanager.util.Money;
import com.garagemanager.util.Ui;
import com.garagemanager.util.Validators;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Formulaires "Nouvelle facture" et "Enregistrer un paiement". */
final class InvoiceDialogs {

    private InvoiceDialogs() {}

    record NewInvoice(BillableRepair repair, String labour, String description) {}
    record PaymentInput(String amount, PaymentMethod method, LocalDate date) {}

    static Optional<NewInvoice> newInvoice(List<BillableRepair> repairs) {
        Dialog<NewInvoice> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Nouvelle facture");
        d.setHeaderText(null);
        ButtonType save = new ButtonType("Créer la facture", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        ComboBox<BillableRepair> repair = new ComboBox<>();
        repair.getItems().setAll(repairs);
        repair.setMaxWidth(Double.MAX_VALUE);
        repair.setPromptText("Choisir une réparation terminée ou livrée");
        repair.setConverter(new StringConverter<>() {
            @Override public String toString(BillableRepair b) { return b == null ? "" : b.label(); }
            @Override public BillableRepair fromString(String s) { return null; }
        });
        TextField labour = field("0,00");
        TextField description = field("Vidange + freins");
        Label summary = new Label();
        summary.getStyleClass().add("repair-vehicle");
        Label hint = new Label("Les pièces utilisées sur la réparation sont ajoutées automatiquement et figées sur la facture.");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        Runnable refresh = () -> {
            BillableRepair b = repair.getValue();
            if (b == null) { summary.setText(""); return; }
            BigDecimal l;
            try { l = labour.getText().isBlank() ? BigDecimal.ZERO : Validators.parsePrice(labour.getText()); }
            catch (NumberFormatException e) { summary.setText("Pièces : " + Money.format(b.partsTotal())); return; }
            summary.setText("Pièces : " + Money.format(b.partsTotal()) + "   ·   Total : " + Money.format(l.add(b.partsTotal())));
        };
        repair.valueProperty().addListener((o, a, b) -> refresh.run());
        labour.textProperty().addListener((o, a, b) -> refresh.run());

        Label title = new Label("Nouvelle facture");
        title.getStyleClass().add("card-title");
        VBox box = new VBox(8, title, caption("Réparation *"), repair, caption("Main-d'œuvre (DH)"), labour,
                caption("Description de la main-d'œuvre"), description, summary, hint, error);
        box.setPadding(new Insets(10));
        box.setPrefWidth(560);
        d.getDialogPane().setContent(box);

        wire(d, save, error, () -> {
            if (repair.getValue() == null) return "Choisissez la réparation à facturer.";
            if (!labour.getText().isBlank()) {
                try { Validators.parsePrice(labour.getText()); }
                catch (NumberFormatException e) { return "Main-d'œuvre invalide (nombre positif, 2 décimales max, ex. 250,00)."; }
            }
            return null;
        });
        d.setResultConverter(bt -> bt == save ? new NewInvoice(repair.getValue(), labour.getText(), description.getText()) : null);
        return d.showAndWait();
    }

    static Optional<PaymentInput> payment(Invoice inv) {
        Dialog<PaymentInput> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Enregistrer un paiement");
        d.setHeaderText(null);
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        Label title = new Label("Paiement · Facture N° " + inv.getNumber());
        title.getStyleClass().add("card-title");
        Label remaining = new Label("Reste à payer : " + Money.format(inv.getRemaining()));
        remaining.getStyleClass().add("repair-vehicle");
        TextField amount = field("Montant");
        amount.setText(inv.getRemaining().toPlainString());
        ComboBox<PaymentMethod> method = new ComboBox<>();
        method.getItems().setAll(PaymentMethod.values());
        method.setValue(PaymentMethod.ESPECES);
        method.setMaxWidth(Double.MAX_VALUE);
        DatePicker date = new DatePicker(LocalDate.now());
        date.setMaxWidth(Double.MAX_VALUE);
        Label hint = new Label("Un paiement partiel est possible : la facture passe à « Partiellement payée ». "
                + "Le paiement alimente automatiquement les revenus.");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        VBox box = new VBox(8, title, remaining, caption("Montant (DH) *"), amount, caption("Mode de paiement *"), method,
                caption("Date du paiement *"), date, hint, error);
        box.setPadding(new Insets(10));
        box.setPrefWidth(480);
        d.getDialogPane().setContent(box);

        wire(d, save, error, () -> {
            BigDecimal v;
            try { v = Validators.parsePrice(amount.getText()); }
            catch (NumberFormatException e) { return "Montant invalide (nombre positif, 2 décimales max, ex. 300,00)."; }
            if (v.signum() <= 0) return "Le montant doit être supérieur à 0.";
            if (v.compareTo(inv.getRemaining()) > 0) return "Le montant dépasse le reste à payer (" + Money.format(inv.getRemaining()) + ").";
            if (method.getValue() == null) return "Choisissez le mode de paiement.";
            if (date.getValue() == null) return "Choisissez la date du paiement.";
            if (date.getValue().isAfter(LocalDate.now())) return "La date du paiement ne peut pas être dans le futur.";
            return null;
        });
        d.setResultConverter(bt -> bt == save ? new PaymentInput(amount.getText(), method.getValue(), date.getValue()) : null);
        return d.showAndWait();
    }

    private static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.getStyleClass().add("input");
        f.setMaxWidth(Double.MAX_VALUE);
        return f;
    }

    private static Label caption(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        return l;
    }

    /** Valide avant fermeture : en cas d'erreur le message s'affiche et la boite reste ouverte. */
    private static void wire(Dialog<?> d, ButtonType save, Label error, Supplier<String> validator) {
        Button ok = (Button) d.getDialogPane().lookupButton(save);
        ok.getStyleClass().add("btn-primary");
        ((Button) d.getDialogPane().lookupButton(ButtonType.CANCEL)).getStyleClass().add("btn-outline");
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            String err = validator.get();
            if (err != null) {
                error.setText(err);
                ev.consume();
            }
        });
    }
}
