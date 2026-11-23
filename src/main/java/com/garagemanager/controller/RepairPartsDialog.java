package com.garagemanager.controller;

import com.garagemanager.model.Part;
import com.garagemanager.model.Repair;
import com.garagemanager.model.RepairPart;
import com.garagemanager.service.BusinessException;
import com.garagemanager.service.RepairPartService;
import com.garagemanager.util.Async;
import com.garagemanager.util.Money;
import com.garagemanager.util.Session;
import com.garagemanager.util.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

import java.util.List;

/**
 * "Pièces utilisées" d'une réparation (maquette : liste des pièces + "Ajouter une pièce").
 * Chaque action est enregistrée tout de suite et met le stock à jour ; la boîte ne fait que se rafraîchir.
 */
final class RepairPartsDialog {

    private record Data(List<RepairPart> lines, List<Part> available) {}

    private final RepairPartService service = new RepairPartService();
    private final Repair repair;
    private final boolean locked;

    private final VBox linesBox = new VBox(8);
    private final Label totalLabel = new Label();
    private final ComboBox<Part> partBox = new ComboBox<>();
    private final TextField qtyField = new TextField("1");
    private final Button addBtn = new Button("Ajouter une pièce");
    private final HBox addRow = new HBox(10, partBox, qtyField, addBtn);

    private RepairPartsDialog(Repair repair) {
        this.repair = repair;
        this.locked = "LIVREE".equals(repair.getStatus()) || !Session.isResponsable();
    }

    static void show(Repair repair) {
        new RepairPartsDialog(repair).open();
    }

    private void open() {
        Dialog<Void> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Pièces utilisées");
        d.setHeaderText(null);
        d.getDialogPane().getButtonTypes().add(new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE));

        Label title = new Label("Pièces utilisées");
        title.getStyleClass().add("card-title");
        Label subtitle = new Label(repair.getVehicleDescription() + " · " + repair.getClientName());
        subtitle.getStyleClass().add("muted");

        ScrollPane scroll = new ScrollPane(linesBox);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(230);
        scroll.getStyleClass().add("parts-scroll");
        linesBox.setPadding(new Insets(2));

        partBox.setPromptText("Choisir une pièce en stock");
        partBox.setMaxWidth(Double.MAX_VALUE);
        partBox.setConverter(new StringConverter<>() {
            @Override public String toString(Part p) { return p == null ? "" : p.getDisplayName() + "  (stock : " + p.getQuantity() + ")"; }
            @Override public Part fromString(String s) { return null; }
        });
        HBox.setHgrow(partBox, Priority.ALWAYS);
        qtyField.setPrefWidth(70);
        qtyField.getStyleClass().add("input");
        qtyField.setPromptText("Qté");
        addBtn.getStyleClass().add("btn-outline");
        addBtn.setOnAction(e -> onAdd());
        addRow.setAlignment(Pos.CENTER_LEFT);

        totalLabel.getStyleClass().add("repair-vehicle");
        VBox box = new VBox(12, title, subtitle, scroll, totalLabel);
        if (locked) {
            Label note = new Label(Session.isResponsable()
                    ? "Réparation livrée : les pièces ne sont plus modifiables."
                    : "Consultation seule : le stock et les pièces sont gérés par le Responsable.");
            note.getStyleClass().add("muted");
            box.getChildren().add(note);
        } else {
            box.getChildren().add(addRow);
        }
        box.setPadding(new Insets(10));
        box.setPrefWidth(620);
        d.getDialogPane().setContent(box);

        refresh();
        d.showAndWait();
    }

    private void refresh() {
        Async.run(() -> new Data(service.lines(repair.getId()),
                        Session.isResponsable() ? service.availableParts() : List.of()), this::render, Ui::error);
    }

    private void render(Data data) {
        linesBox.getChildren().clear();
        if (data.lines().isEmpty()) {
            Label empty = new Label("Aucune pièce utilisée pour cette réparation.");
            empty.getStyleClass().add("muted");
            linesBox.getChildren().add(empty);
        }
        for (RepairPart line : data.lines()) linesBox.getChildren().add(row(line));
        totalLabel.setText("Total pièces : " + Money.format(RepairPartService.total(data.lines())));
        partBox.getItems().setAll(data.available());
        partBox.setValue(null);
    }

    private HBox row(RepairPart line) {
        Label name = new Label(line.getDisplayName());
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        Label price = new Label(Money.format(line.getUnitPrice()) + " l'unité");
        price.getStyleClass().add("muted");
        Button minus = ClientsController.small("−", false);
        Label qty = new Label("× " + line.getQuantity());
        qty.setMinWidth(36);
        qty.setAlignment(Pos.CENTER);
        Button plus = ClientsController.small("+", false);
        Label total = new Label(Money.format(line.getLineTotal()));
        total.setMinWidth(90);
        total.setAlignment(Pos.CENTER_RIGHT);
        Button remove = ClientsController.small("Retirer", true);

        minus.setDisable(locked || line.getQuantity() <= 1);
        plus.setDisable(locked);
        remove.setDisable(locked);
        minus.setOnAction(e -> change(() -> service.setQuantity(line, line.getQuantity() - 1)));
        plus.setOnAction(e -> change(() -> service.setQuantity(line, line.getQuantity() + 1)));
        remove.setOnAction(e -> change(() -> service.remove(line)));

        HBox row = new HBox(10, name, price, minus, qty, plus, total, remove);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("parts-row");
        return row;
    }

    private void onAdd() {
        Part part = partBox.getValue();
        if (part == null) {
            Ui.error(new BusinessException("Choisissez une pièce."));
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(qtyField.getText().trim());
        } catch (NumberFormatException e) {
            Ui.error(new BusinessException("Quantité invalide : saisissez un nombre entier."));
            return;
        }
        change(() -> service.add(repair.getId(), part.getId(), qty));
        qtyField.setText("1");
    }

    private interface DbAction { void run() throws Exception; }

    /** Execute l'action puis recharge la liste (aussi en cas d'erreur, car le stock a pu changer entre-temps). */
    private void change(DbAction action) {
        linesBox.setDisable(true);
        addRow.setDisable(true);
        Async.run(() -> { action.run(); return null; },
                r -> { linesBox.setDisable(false); addRow.setDisable(false); refresh(); },
                t -> { linesBox.setDisable(false); addRow.setDisable(false); Ui.error(t); refresh(); });
    }
}
