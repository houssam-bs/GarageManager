package com.garagemanager;

import com.garagemanager.database.Database;
import com.garagemanager.view.Navigator;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class App extends Application {
    @Override
    public void start(Stage stage) {
        // Vérifie uniquement la connexion JDBC. Ne crée/supprime aucune table
        // et ne crée plus de comptes locaux de démonstration.
        try (var ignored = Database.getConnection()) {
            // Connection OK.
        } catch (Exception e) {
            e.printStackTrace();
            StringBuilder causes = new StringBuilder();
            for (Throwable c = e.getCause(); c != null && causes.length() < 600; c = c.getCause())
                causes.append("\n→ ").append(c.getClass().getSimpleName()).append(": ").append(c.getMessage());
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Connexion à PostgreSQL impossible :\n" + e.getMessage() + causes
                    + "\n\nVérifiez db.url, db.user et db.password dans db.properties.");
            alert.showAndWait();
            return;
        }

        Navigator.init(stage);
        stage.setResizable(true);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        Navigator.show("login.fxml", "GarageManager - Connexion");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
