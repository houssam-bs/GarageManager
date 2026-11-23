package com.garagemanager.controller;

import com.garagemanager.model.Role;
import com.garagemanager.model.User;
import com.garagemanager.service.UserService;
import com.garagemanager.util.Async;
import com.garagemanager.util.Session;
import com.garagemanager.util.Ui;
import com.garagemanager.util.Validators;
import javafx.beans.property.SimpleStringProperty;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.net.URL;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/** Ecran Utilisateurs (Responsable) : creer, modifier, desactiver, regenerer un code d'acces. */
public class UsersController implements Initializable {
    @FXML private Label countLabel;
    @FXML private TableView<User> table;
    @FXML private TableColumn<User, String> nameCol, emailCol, roleCol, loginCol;
    @FXML private TableColumn<User, Void> statusCol, actionsCol;

    private final UserService service = new UserService();
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private record Form(String name, String email, Role role) {}

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        nameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        roleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRole().getLabel()));
        loginCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getLastLogin() == null ? "—" : WHEN.format(c.getValue().getLastLogin())));

        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) { setGraphic(null); return; }
                User u = getTableView().getItems().get(getIndex());
                Label badge = new Label(u.getStatusLabel());
                badge.getStyleClass().addAll("badge", !u.isActive() ? "badge-danger" : u.isMustSetPassword() ? "badge-attente" : "badge-terminee");
                setGraphic(badge);
            }
        });
        actionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button edit = ClientsController.small("Modifier", false);
            private final Button code = ClientsController.small("Nouveau code", false);
            private final Button toggle = ClientsController.small("Désactiver", true);
            private final HBox box = new HBox(6, edit, code, toggle);
            {
                box.setAlignment(Pos.CENTER_RIGHT);
                edit.setOnAction(e -> onEdit(item()));
                code.setOnAction(e -> onNewCode(item()));
                toggle.setOnAction(e -> onToggle(item()));
            }
            private User item() { return getTableView().getItems().get(getIndex()); }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) { setGraphic(null); return; }
                User u = item();
                boolean self = u.getId() == Session.currentUserId();
                toggle.setText(u.isActive() ? "Désactiver" : "Réactiver");
                toggle.getStyleClass().removeAll("btn-danger", "btn-outline");
                toggle.getStyleClass().add(u.isActive() ? "btn-danger" : "btn-outline");
                toggle.setDisable(self);
                code.setDisable(self || !u.isActive());
                setGraphic(box);
            }
        });
        table.setPlaceholder(new Label("Aucun utilisateur"));
        load();
    }

    private void load() {
        Async.run(service::list, (List<User> list) -> {
            table.getItems().setAll(list);
            countLabel.setText(list.size() + (list.size() > 1 ? " comptes" : " compte"));
        }, Ui::error);
    }

    @FXML
    private void onAdd() {
        userDialog(null).ifPresent(f ->
            Async.run(() -> service.create(f.name(), f.email(), f.role()), issued -> {
                load();
                AuthDialogs.showCode(issued);
            }, t -> { Ui.error(t); load(); }));
    }

    private void onEdit(User u) {
        userDialog(u).ifPresent(f ->
            Async.run(() -> { service.update(u, f.name(), f.role(), u.isActive()); return null; },
                r -> load(), t -> { Ui.error(t); load(); }));
    }

    private void onNewCode(User u) {
        if (!Ui.confirm("Générer un nouveau code d'accès pour « " + u.getFullName() + " » ?\n"
                + "Son mot de passe actuel sera invalidé : il devra en choisir un nouveau à sa prochaine connexion.")) return;
        Async.run(() -> service.resetCode(u), issued -> { load(); AuthDialogs.showCode(issued); }, t -> { Ui.error(t); load(); });
    }

    private void onToggle(User u) {
        boolean disable = u.isActive();
        if (disable && !Ui.confirm("Désactiver le compte de « " + u.getFullName() + " » ?\n"
                + "Il ne pourra plus se connecter (son historique est conservé).")) return;
        Async.run(() -> { service.update(u, u.getFullName(), u.getRole(), !u.isActive()); return null; },
                r -> load(), t -> { Ui.error(t); load(); });
    }

    /** Formulaire de creation (existing = null) ou de modification (l'email n'est pas modifiable : c'est l'identifiant). */
    private Optional<Form> userDialog(User existing) {
        boolean edit = existing != null;
        Dialog<Form> d = new Dialog<>();
        Ui.style(d);
        d.setTitle(edit ? "Modifier l'utilisateur" : "Nouvel utilisateur");
        d.setHeaderText(null);
        ButtonType save = new ButtonType(edit ? "Enregistrer" : "Créer et générer le code", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        Label title = new Label(edit ? "Modifier l'utilisateur" : "Nouvel utilisateur");
        title.getStyleClass().add("card-title");
        TextField name = new TextField(edit ? existing.getFullName() : "");
        name.setPromptText("Nom complet *");
        name.getStyleClass().add("input");
        TextField email = new TextField(edit ? existing.getEmail() : "");
        email.setPromptText("Email (sert d'identifiant) *");
        email.getStyleClass().add("input");
        email.setDisable(edit);
        ComboBox<Role> role = new ComboBox<>();
        role.getItems().setAll(Role.values());
        role.setValue(edit ? existing.getRole() : Role.EMPLOYE);
        role.setMaxWidth(Double.MAX_VALUE);
        role.setConverter(new StringConverter<>() {
            @Override public String toString(Role r) { return r == null ? "" : r.getLabel(); }
            @Override public Role fromString(String s) { return null; }
        });
        Label hint = new Label(edit ? "" : "Un code temporaire (usage unique, 48 h) sera généré. L'employé le saisit à sa "
                + "première connexion puis choisit son mot de passe.");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);
        Label err = new Label();
        err.getStyleClass().add("error");
        err.setWrapText(true);
        Label l1 = new Label("Nom"), l2 = new Label("Email"), l3 = new Label("Rôle");
        for (Label l : List.of(l1, l2, l3)) l.getStyleClass().add("muted");

        VBox box = new VBox(8, title, l1, name, l2, email, l3, role, hint, err);
        box.setPrefWidth(480);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);
        Button ok = (Button) d.getDialogPane().lookupButton(save);
        ok.getStyleClass().add("btn-primary");
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            String e = Validators.user(name.getText(), email.getText());
            if (e != null) { err.setText(e); ev.consume(); }
        });
        d.setResultConverter(bt -> bt == save ? new Form(name.getText(), email.getText(), role.getValue()) : null);
        return d.showAndWait();
    }
}
