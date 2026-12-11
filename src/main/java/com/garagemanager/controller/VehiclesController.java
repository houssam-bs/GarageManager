package com.garagemanager.controller;

import com.garagemanager.model.Client;
import com.garagemanager.model.Vehicle;
import com.garagemanager.service.ClientService;
import com.garagemanager.service.VehicleService;
import com.garagemanager.util.Async;
import com.garagemanager.util.Router;
import com.garagemanager.util.Session;
import com.garagemanager.util.Ui;
import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

import java.net.URL;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class VehiclesController implements Initializable {

    @FXML private TextField searchField;
    @FXML private Label countLabel;
    @FXML private Button clearFilterBtn;
    @FXML private TableView<Vehicle> table;
    @FXML private TableColumn<Vehicle, String> plateCol, vehicleCol, clientCol, mileageCol, notesCol;
    @FXML private TableColumn<Vehicle, Void> actionsCol;

    private final VehicleService service = new VehicleService();
    private final ClientService clientService = new ClientService();
    private final PauseTransition debounce = new PauseTransition(Duration.millis(300));
    private final NumberFormat km = NumberFormat.getIntegerInstance(Locale.FRANCE);
    private Client filterClient; // renseigne quand on arrive depuis l'ecran Clients
    private int requestSeq;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        if (Router.takeParam() instanceof Client c) {
            filterClient = c;
        }
        updateFilterChip();

        plateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPlate()));
        vehicleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLabel()));
        clientCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getClientName()));
        mileageCol.setCellValueFactory(c -> new SimpleStringProperty(km.format(c.getValue().getMileage()) + " km"));
        notesCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getNotes() == null ? "" : c.getValue().getNotes().replace('\n', ' ')));
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button edit = ClientsController.small("Modifier", false);
            private final Button delete = ClientsController.small("Supprimer", true);
            private final HBox box = new HBox(6, edit, delete);
            {
                box.setAlignment(Pos.CENTER_RIGHT);
                edit.setOnAction(e -> onEdit(getTableView().getItems().get(getIndex())));
                delete.setOnAction(e -> onDelete(getTableView().getItems().get(getIndex())));
                delete.setVisible(Session.isResponsable());
                delete.setManaged(Session.isResponsable());
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
        table.setPlaceholder(new Label("Aucun véhicule"));
        table.setRowFactory(tv -> {
            TableRow<Vehicle> row = new TableRow<>();
            MenuItem editItem = new MenuItem("Modifier");
            MenuItem deleteItem = new MenuItem("Supprimer");
            editItem.setOnAction(e -> onEdit(row.getItem()));
            deleteItem.setOnAction(e -> onDelete(row.getItem()));
            deleteItem.setVisible(Session.isResponsable());

            ContextMenu menu = new ContextMenu(editItem, new SeparatorMenuItem(), deleteItem);
            row.contextMenuProperty().bind(
                javafx.beans.binding.Bindings.when(row.emptyProperty())
                    .then((ContextMenu) null)
                    .otherwise(menu)
            );
            return row;
        });
        table.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && table.getSelectionModel().getSelectedItem() != null)
                onEdit(table.getSelectionModel().getSelectedItem());
        });

        debounce.setOnFinished(e -> load());
        searchField.textProperty().addListener((o, a, b) -> debounce.playFromStart());
        load();
    }

    private void updateFilterChip() {
        boolean on = filterClient != null;
        clearFilterBtn.setVisible(on);
        clearFilterBtn.setManaged(on);
        if (on) clearFilterBtn.setText("Client : " + filterClient.getFullName() + "  ✕");
    }

    private void load() {
        int seq = ++requestSeq;
        String q = searchField.getText();
        int clientId = filterClient == null ? 0 : filterClient.getId();
        Async.run(() -> service.search(q, clientId), (List<Vehicle> list) -> {
            if (seq != requestSeq) return;
            table.getItems().setAll(list);
            countLabel.setText(list.size() + (list.size() > 1 ? " véhicules" : " véhicule"));
        }, Ui::error);
    }

    @FXML
    private void onClearFilter() {
        filterClient = null;
        updateFilterChip();
        load();
    }

    @FXML
    private void onAdd() {
        openForm(null);
    }

    private void onEdit(Vehicle v) {
        openForm(v);
    }

    /** Charge d'abord la liste des clients (proprietaires possibles), puis ouvre le formulaire. */
    private void openForm(Vehicle existing) {
        Async.run(() -> clientService.search(""), (List<Client> clients) -> {
            if (clients.isEmpty()) {
                Alert a = new Alert(Alert.AlertType.INFORMATION,
                        "Créez d'abord un client : un véhicule doit avoir un propriétaire.", ButtonType.OK);
                a.setHeaderText(null);
                Ui.style(a);
                a.showAndWait();
                return;
            }
            FormDialogs.vehicle(existing, clients, filterClient).ifPresent(v ->
                    Async.run(() -> { service.save(v, String.valueOf(v.getMileage())); return null; },
                            r -> load(), t -> { Ui.error(t); load(); }));
        }, Ui::error);
    }

    private void onDelete(Vehicle v) {
        if (!Ui.confirm("Supprimer le véhicule « " + v.getPlate() + " » (" + v.getLabel() + ") ?")) return;
        Async.run(() -> { service.delete(v); return null; }, r -> load(), Ui::error);
    }
}
