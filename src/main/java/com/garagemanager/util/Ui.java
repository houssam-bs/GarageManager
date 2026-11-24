package com.garagemanager.util;

import com.garagemanager.service.BusinessException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;

/** Petits utilitaires d'interface : alertes et confirmations au style du theme. */
public final class Ui {
    private Ui() {}

    public static void style(Dialog<?> d) {
        d.getDialogPane().getStylesheets().add(Ui.class.getResource("/css/theme.css").toExternalForm());
        d.getDialogPane().getStyleClass().removeAll("dialog-dark", "dialog-light");
        d.getDialogPane().getStyleClass().add(ThemeManager.isDark() ? "dialog-dark" : "dialog-light");
    }

    public static void error(Throwable t) {
        String msg = t instanceof BusinessException
                ? t.getMessage()
                : "Une erreur est survenue : " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("Erreur");
        style(a);
        a.showAndWait();
    }

    public static boolean confirm(String message) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        a.setTitle("Confirmation");
        style(a);
        return a.showAndWait().filter(b -> b == ButtonType.YES).isPresent();
    }
}
