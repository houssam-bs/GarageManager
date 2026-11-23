package com.garagemanager.controller;

import com.garagemanager.service.NotificationService;
import com.garagemanager.service.PartService;
import com.garagemanager.util.Async;
import com.garagemanager.view.Navigator;
import com.garagemanager.util.Router;
import com.garagemanager.util.Session;
import com.garagemanager.util.ThemeManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

/** Coquille de l'application : barre de navigation + zone de contenu. */
public class MainController implements Initializable {

    @FXML private HBox navBar;
    @FXML private StackPane contentPane;
    @FXML private Button invoicesBtn;
    @FXML private Button financeBtn;
    @FXML private Button avatarBtn;
    @FXML private Button dashboardBtn;
    @FXML private Button partsBtn;
    @FXML private Button clientsBtn, vehiclesBtn, repairsBtn, usersBtn, bellBtn, themeBtn;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        avatarBtn.setText(Session.getUser().getInitials());
        updateThemeButton();

        // Droits (cahier des charges, section 4) : le Responsable voit tout ; l'Employe ne voit que ses reparations.
        if (!Session.isResponsable()) {
            for (Button b : new Button[]{dashboardBtn, clientsBtn, vehiclesBtn, partsBtn, invoicesBtn, financeBtn, usersBtn}) hide(b);
        }
        Router.setHandler(this::navigateTo);
        select(Session.isResponsable() ? dashboardBtn : repairsBtn);

        // Notifications : pastille sur la cloche, rafraichie toutes les 30 secondes
        refreshBell();
        bellPoll = new Timeline(new KeyFrame(Duration.seconds(30), e -> refreshBell()));
        bellPoll.setCycleCount(Timeline.INDEFINITE);
        bellPoll.play();
    }

    private Timeline bellPoll;

    @FXML
    private void onBell() {
        NotificationsDialog.show(this::refreshBell);
    }

    @FXML
    private void onThemeToggle() {
        ThemeManager.toggle(themeBtn.getScene());
        updateThemeButton();
    }

    private void updateThemeButton() {
        themeBtn.setText(ThemeManager.isDark() ? "\u2600" : "\u263E");
        themeBtn.setTooltip(new javafx.scene.control.Tooltip(
                ThemeManager.isDark() ? "Activer le mode clair" : "Activer le mode sombre"));
    }

    private void refreshBell() {
        Async.run(() -> new NotificationService().unreadCount(), n -> {
            bellBtn.setText(n > 0 ? String.valueOf(n) : "");
            if (n > 0) {
                if (!bellBtn.getStyleClass().contains("bell-unread")) bellBtn.getStyleClass().add("bell-unread");
            } else bellBtn.getStyleClass().remove("bell-unread");
        }, t -> { /* non critique */ });
    }

    @FXML
    private void onNav(ActionEvent event) {
        Router.setParam(null);
        select((Button) event.getSource());
    }

    @FXML
    private void onLogout() {
        if (bellPoll != null) bellPoll.stop();
        Session.logout();
        Navigator.show("login.fxml", "GarageManager - Connexion");
    }

    private void select(Button btn) {
        navBar.getChildren().forEach(n -> n.getStyleClass().remove("nav-active"));
        btn.getStyleClass().add("nav-active");
        showPage((String) btn.getUserData(), btn.getText());
        refreshStockAlert();
    }

    /** Pastille d'alerte sur l'onglet Pièces : "Pièces (3)" quand 3 références ont atteint leur seuil. */
    private void refreshStockAlert() {
        Async.run(() -> new PartService().countAlerts(), n -> {
            partsBtn.setText(n > 0 ? "Pièces (" + n + ")" : "Pièces");
            if (n > 0) {
                if (!partsBtn.getStyleClass().contains("nav-alert")) partsBtn.getStyleClass().add("nav-alert");
            } else partsBtn.getStyleClass().remove("nav-alert");
        }, t -> { /* alerte non critique : on ignore (ex. table pieces pas encore creee) */ });
    }

    /** Navigation programmatique (ex. Clients -> Véhicules d'un client). */
    private void navigateTo(String key, Object param) {
        for (var n : navBar.getChildren()) {
            if (n instanceof Button b && key.equals(b.getUserData())) {
                Router.setParam(param);
                select(b);
                return;
            }
        }
    }

    private void showPage(String key, String title) {
        String fxml = switch (key) {
            case "dashboard" -> "dashboard.fxml";
            case "clients" -> "clients.fxml";
            case "vehicles" -> "vehicles.fxml";
            case "repairs" -> "repairs.fxml";
            case "parts" -> "parts.fxml";
            case "users" -> "users.fxml";
            case "invoices" -> "invoices.fxml";
            case "finance" -> "finances.fxml";
            default -> null;
        };
        if (fxml == null) {
            // Placeholder : sera remplace a chaque etape
            Router.takeParam();
            Label l = new Label(title + "  (à construire)");
            l.getStyleClass().add("page-title");
            contentPane.getChildren().setAll(l);
            return;
        }
        try {
            contentPane.getChildren().setAll((javafx.scene.Node) FXMLLoader.load(getClass().getResource("/fxml/" + fxml)));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException("Impossible de charger " + fxml, e);
        }
    }

    private void hide(Button b) {
        b.setVisible(false);
        b.setManaged(false);
    }
}
