package com.garagemanager;

import com.garagemanager.database.Database;
import com.garagemanager.view.Navigator;
import javafx.application.Application;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import java.util.logging.Level;
import java.util.logging.Logger;

public class App extends Application {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());

    @Override
    public void start(Stage stage) {
        // Vérifie uniquement la connexion JDBC. Ne crée/supprime aucune table
        // et ne crée plus de comptes locaux de démonstration.
        try (var ignored = Database.getConnection()) {
            // Connection OK.
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Connexion initiale à PostgreSQL impossible.", e);
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Connexion à PostgreSQL impossible. Vérifiez la présence de db.properties, "
                    + "les propriétés db.url, db.user et db.password, ainsi que la disponibilité du serveur.");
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
