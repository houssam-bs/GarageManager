package com.garagemanager.controller;

import com.garagemanager.model.Client;
import com.garagemanager.service.ClientService;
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
import java.util.List;
import java.util.ResourceBundle;

public class ClientsController implements Initializable {

    @FXML private TextField searchField;
    @FXML private Label countLabel;
    @FXML private TableView<Client> table;
    @FXML private TableColumn<Client, String> nameCol, phoneCol, emailCol, addressCol, vehiclesCol;
    @FXML private TableColumn<Client, Void> actionsCol;

    private final ClientService service = new ClientService();
    private final PauseTransition debounce = new PauseTransition(Duration.millis(300));
    private int requestSeq; // ignore les reponses perimees si l'utilisateur tape vite

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        phoneCol.setCellValueFactory(c -> new SimpleStringProperty(nz(c.getValue().getPhone())));
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(nz(c.getValue().getEmail())));
        addressCol.setCellValueFactory(c -> new SimpleStringProperty(nz(c.getValue().getAddress())));
        vehiclesCol.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getVehicleCount())));
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button vehicles = small("Véhicules", false);
            private final Button edit = small("Modifier", false);
            private final Button delete = small("Supprimer", true);
            private final HBox box = new HBox(6, vehicles, edit, delete);
            {
                box.setAlignment(Pos.CENTER_RIGHT);
                vehicles.setOnAction(e -> Router.goTo("vehicles", getTableView().getItems().get(getIndex())));
                edit.setOnAction(e -> onEdit(getTableView().getItems().get(getIndex())));
                delete.setOnAction(e -> onDelete(getTableView().getItems().get(getIndex())));
                // Seul le Responsable supprime
                delete.setVisible(Session.isResponsable());
                delete.setManaged(Session.isResponsable());
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
        table.setPlaceholder(new Label("Aucun client"));
        table.setRowFactory(tv -> {
            TableRow<Client> row = new TableRow<>();
            MenuItem vehiclesItem = new MenuItem("Voir les véhicules");
            MenuItem editItem = new MenuItem("Modifier");
            MenuItem deleteItem = new MenuItem("Supprimer");

            vehiclesItem.setOnAction(e -> Router.goTo("vehicles", row.getItem()));
            editItem.setOnAction(e -> onEdit(row.getItem()));
            deleteItem.setOnAction(e -> onDelete(row.getItem()));
            deleteItem.setVisible(Session.isResponsable());

            ContextMenu menu = new ContextMenu(
                vehiclesItem, editItem, new SeparatorMenuItem(), deleteItem
            );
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

    private void load() {
        int seq = ++requestSeq;
        String q = searchField.getText();
        Async.run(() -> service.search(q), (List<Client> list) -> {
            if (seq != requestSeq) return;
            table.getItems().setAll(list);
            countLabel.setText(list.size() + (list.size() > 1 ? " clients" : " client"));
        }, Ui::error);
    }

    @FXML
    private void onAdd() {
        FormDialogs.client(null).ifPresent(c -> persist(c));
    }

    private void onEdit(Client c) {
        FormDialogs.client(c).ifPresent(this::persist);
    }

    private void persist(Client c) {
        Async.run(() -> { service.save(c); return null; }, v -> load(), t -> { Ui.error(t); load(); });
    }

    private void onDelete(Client c) {
        if (!Ui.confirm("Supprimer le client « " + c.getFullName() + " » ?")) return;
        Async.run(() -> { service.delete(c); return null; }, v -> load(), Ui::error);
    }

    static Button small(String text, boolean danger) {
        Button b = new Button(text);
        b.getStyleClass().addAll("btn-small", danger ? "btn-danger" : "btn-outline");
        return b;
    }

    private static String nz(String s) { return s == null ? "" : s; }
}
