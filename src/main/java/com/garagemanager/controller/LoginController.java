package com.garagemanager.controller;

import com.garagemanager.model.Role;
import com.garagemanager.model.User;
import com.garagemanager.service.AuthService;
import com.garagemanager.service.BusinessException;
import com.garagemanager.util.Async;
import com.garagemanager.view.Navigator;
import com.garagemanager.util.Session;
import com.garagemanager.util.Ui;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private ToggleGroup roleGroup;
    @FXML private ToggleButton responsableBtn;
    @FXML private ToggleButton employeBtn;
    @FXML private Label errorLabel;
    @FXML private Button loginBtn;

    private final AuthService authService = new AuthService();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        roleGroup.selectedToggleProperty().addListener((obs, oldT, newT) -> {
            if (newT == null && oldT != null) oldT.setSelected(true);
        });
        passwordField.setOnAction(e -> onLogin());
        // Aucun compte en base : installation initiale (creation du premier Responsable)
        Async.run(authService::needsFirstSetup, needed -> {
            if (needed) Platform.runLater(this::firstSetup);
        }, t -> errorLabel.setText("Base de données : " + t.getMessage()));
    }

    private void firstSetup() {
        AuthDialogs.firstResponsable().ifPresent(v ->
            Async.run(() -> authService.createResponsable(v[0], v[1], v[2]), user -> {
                usernameField.setText(user.getEmail());
                responsableBtn.setSelected(true);
                passwordField.clear();
                errorLabel.setText("Compte Responsable créé. Connectez-vous avec votre mot de passe.");
                passwordField.requestFocus();
            }, Ui::error));
    }

    @FXML
    private void onCreateResponsable() {
        AuthDialogs.firstResponsable().ifPresent(v -> {
            loginBtn.setDisable(true);
            Async.run(() -> authService.createResponsable(v[0], v[1], v[2]), user -> {
                loginBtn.setDisable(false);
                enter(user);
            }, t -> {
                loginBtn.setDisable(false);
                Ui.error(t);
            });
        });
    }

    @FXML
    private void onLogin() {
        String email = usernameField.getText();
        String secret = passwordField.getText();
        Role role = responsableBtn.isSelected() ? Role.RESPONSABLE : Role.EMPLOYE;

        if (email == null || email.isBlank() || secret == null || secret.isEmpty()) {
            errorLabel.setText("Veuillez saisir votre email et votre mot de passe (ou code temporaire).");
            return;
        }
        loginBtn.setDisable(true);
        errorLabel.setText("Connexion en cours...");

        Async.run(() -> authService.login(email, secret, role), res -> {
            loginBtn.setDisable(false);
            switch (res.status()) {
                case OK -> enter(res.user());
                case MUST_SET_PASSWORD -> firstLogin(email, secret);
                case INVALID -> errorLabel.setText("Email, mot de passe ou rôle incorrect.");
                case DISABLED -> errorLabel.setText("Ce compte est désactivé. Contactez le Responsable.");
                case LOCKED -> errorLabel.setText("Trop de tentatives. Réessayez dans quelques minutes.");
                case CODE_EXPIRED -> errorLabel.setText("Ce code temporaire a expiré. Demandez-en un nouveau au Responsable.");
            }
        }, t -> {
            loginBtn.setDisable(false);
            errorLabel.setText("Erreur : " + t.getMessage());
        });
    }

    /** Code temporaire valide : l'employe choisit son mot de passe, puis est connecte. */
    private void firstLogin(String email, String tempCode) {
        errorLabel.setText("");
        AuthDialogs.newPassword().ifPresentOrElse(pw -> {
            loginBtn.setDisable(true);
            Async.run(() -> authService.setInitialPassword(email, tempCode, pw[0], pw[1]), user -> {
                loginBtn.setDisable(false);
                enter(user);
            }, t -> {
                loginBtn.setDisable(false);
                errorLabel.setText(t instanceof BusinessException ? t.getMessage() : "Erreur : " + t.getMessage());
            });
        }, () -> {
            passwordField.clear();
            errorLabel.setText("Activation annulée : le code temporaire reste valable.");
        });
    }

    private void enter(User user) {
        Session.login(user);
        Navigator.show("main.fxml", "GarageManager");
    }
}
