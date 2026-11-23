package com.garagemanager.controller;

import com.garagemanager.model.ExpenseCategory;
import com.garagemanager.service.BusinessException;
import com.garagemanager.service.FinanceService;
import com.garagemanager.util.Ui;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.time.LocalDate;

/** Formulaire "Ajouter une dépense" : enregistre dans la boite, reste ouverte tant que la saisie est invalide. */
final class ExpenseDialog {
    private ExpenseDialog() {}

    /** @return true si une depense a ete enregistree */
    static boolean show(FinanceService service) {
        Dialog<Boolean> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Ajouter une dépense");
        d.setHeaderText(null);
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        Label title = new Label("Ajouter une dépense");
        title.getStyleClass().add("card-title");
        TextField description = new TextField();
        description.setPromptText("Achat de pièces, loyer d'avril…");
        description.getStyleClass().add("input");
        ComboBox<ExpenseCategory> category = new ComboBox<>();
        category.getItems().setAll(ExpenseCategory.values());
        category.setValue(ExpenseCategory.PIECES);
        category.setMaxWidth(Double.MAX_VALUE);
        TextField amount = new TextField();
        amount.setPromptText("1 200,00");
        amount.getStyleClass().add("input");
        DatePicker date = new DatePicker(LocalDate.now());
        date.setMaxWidth(Double.MAX_VALUE);
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        VBox box = new VBox(6, title,
                muted("Description *"), description,
                muted("Catégorie *"), category,
                muted("Montant (DH) *"), amount,
                muted("Date *"), date, error);
        box.setPadding(new Insets(10, 10, 0, 10));
        box.setPrefWidth(440);
        d.getDialogPane().setContent(box);

        Button ok = (Button) d.getDialogPane().lookupButton(save);
        ok.getStyleClass().add("btn-primary");
        ((Button) d.getDialogPane().lookupButton(ButtonType.CANCEL)).getStyleClass().add("btn-outline");
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                service.addExpense(description.getText(), category.getValue(), amount.getText(), date.getValue());
            } catch (BusinessException e) {
                error.setText(e.getMessage());
                ev.consume();
            } catch (SQLException e) {
                error.setText("Erreur base de données : " + e.getMessage());
                ev.consume();
            }
        });
        d.setResultConverter(bt -> bt == save);
        javafx.application.Platform.runLater(description::requestFocus);
        return d.showAndWait().orElse(false);
    }

    private static Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        return l;
    }
}
