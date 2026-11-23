package com.garagemanager.view;

import com.garagemanager.util.ThemeManager;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Couche View MVC : charge les vues FXML et gere la fenetre principale. */
public final class Navigator {
    private static Stage stage;

    private Navigator() {}

    public static void init(Stage s) { stage = s; }

    public static void show(String fxmlFile, String title) {
        try {
            Parent root = FXMLLoader.load(Navigator.class.getResource("/fxml/" + fxmlFile));
            Scene scene = new Scene(root, 1280, 800);
            scene.getStylesheets().add(Navigator.class.getResource("/css/theme.css").toExternalForm());
            ThemeManager.apply(scene);
            stage.setTitle(title);
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de charger " + fxmlFile, e);
        }
    }
}
