package com.garagemanager.controller;

import com.garagemanager.model.Part;
import com.garagemanager.model.StockStats;
import com.garagemanager.service.PartService;
import com.garagemanager.util.Async;
import com.garagemanager.util.Money;
import com.garagemanager.util.Ui;
import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/** Ecran "Pièces de rechange" : cartes de synthese, recherche, filtres, tableau et alertes de stock. */
public class PartsController implements Initializable {

    private static final String ALL_CATEGORIES = "Toutes catégories";

    @FXML private Label referencesLabel, alertsLabel, valueLabel;
    @FXML private ProgressBar alertBar;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryBox;
    @FXML private ToggleButton allBtn, lowBtn;
    @FXML private TableView<Part> table;
    @FXML private TableColumn<Part, String> refCol, nameCol, categoryCol, priceCol, quantityCol, thresholdCol;
    @FXML private TableColumn<Part, Void> stateCol, actionsCol;

    private final PartService service = new PartService();
    private final PauseTransition debounce = new PauseTransition(Duration.millis(300));
    private List<String> categories = new ArrayList<>();
    private boolean updatingCategories;
    private int requestSeq;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        ToggleGroup group = new ToggleGroup();
        allBtn.setToggleGroup(group);
        lowBtn.setToggleGroup(group);
        // Toujours un filtre actif : un clic sur le bouton deja selectionne ne le deselectionne pas.
        group.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) old.setSelected(true); else load();
        });

        categoryBox.getItems().setAll(ALL_CATEGORIES);
        categoryBox.setValue(ALL_CATEGORIES);
        categoryBox.setOnAction(e -> { if (!updatingCategories) load(); });

        refCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getReference()));
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        categoryCol.setCellValueFactory(c -> new SimpleStringProperty(nz(c.getValue().getCategory())));
        priceCol.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getPrice())));
        quantityCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getQuantity())));
        thresholdCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getMinThreshold())));

        stateCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                Part.StockState s = getTableView().getItems().get(getIndex()).getStockState();
                Label badge = new Label(s.getLabel());
                badge.getStyleClass().addAll("badge", s.getStyleClass());
                setGraphic(badge);
            }
        });
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button edit = ClientsController.small("Modifier", false);
            { edit.setOnAction(e -> openForm(getTableView().getItems().get(getIndex()))); }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : edit);
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        table.setPlaceholder(new Label("Aucune pièce"));
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null)
                openForm(table.getSelectionModel().getSelectedItem());
        });

        debounce.setOnFinished(e -> load());
        searchField.textProperty().addListener((o, a, b) -> debounce.playFromStart());
        load();
    }

    private void load() {
        int seq = ++requestSeq;
        String q = searchField.getText();
        String cat = ALL_CATEGORIES.equals(categoryBox.getValue()) ? null : categoryBox.getValue();
        boolean low = lowBtn.isSelected();
        Async.run(() -> service.overview(q, cat, low), ov -> {
            if (seq != requestSeq) return;
            table.getItems().setAll(ov.rows());
            showStats(ov.stats());
            refreshCategories(ov.categories());
        }, Ui::error);
    }

    private void showStats(StockStats s) {
        referencesLabel.setText(String.valueOf(s.references()));
        alertsLabel.setText(String.valueOf(s.alerts()));
        alertBar.setProgress(s.alertRatio());
        valueLabel.setText(Money.format(s.value()));
    }

    /** Met a jour la liste des categories sans perdre la selection ni relancer une recherche. */
    private void refreshCategories(List<String> fresh) {
        if (fresh.equals(categories)) return;
        categories = new ArrayList<>(fresh);
        String selected = categoryBox.getValue();
        updatingCategories = true;
        List<String> items = new ArrayList<>();
        items.add(ALL_CATEGORIES);
        items.addAll(fresh);
        categoryBox.getItems().setAll(items);
        categoryBox.setValue(items.contains(selected) ? selected : ALL_CATEGORIES);
        updatingCategories = false;
    }

    @FXML private void onAdd() { openForm(null); }

    private void openForm(Part existing) {
        FormDialogs.part(existing, categories).ifPresent(p ->
                Async.run(() -> { service.save(p); return null; }, r -> load(), t -> { Ui.error(t); load(); }));
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
