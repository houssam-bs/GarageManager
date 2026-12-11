package com.garagemanager.util;

import com.garagemanager.service.BusinessException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Petits utilitaires d'interface : alertes et confirmations au style du theme. */
public final class Ui {
    private static final Logger LOGGER = Logger.getLogger(Ui.class.getName());
    private Ui() {}

    public static void style(Dialog<?> d) {
        var theme = Ui.class.getResource("/css/theme.css");
        if (theme != null && !d.getDialogPane().getStylesheets().contains(theme.toExternalForm()))
            d.getDialogPane().getStylesheets().add(theme.toExternalForm());
        d.getDialogPane().getStyleClass().removeAll("dialog-dark", "dialog-light");
        d.getDialogPane().getStyleClass().add(ThemeManager.isDark() ? "dialog-dark" : "dialog-light");
    }

    public static void error(Throwable t) {
        Throwable error = t == null ? new IllegalStateException("Erreur inconnue") : t;
        String msg;
        if (error instanceof BusinessException) {
            msg = error.getMessage();
        } else {
            LOGGER.log(Level.SEVERE, "Erreur inattendue pendant une operation de l'application.", error);
            msg = "Une erreur inattendue est survenue. Vérifiez votre saisie ou réessayez. "
                    + "Si le problème persiste, contactez le responsable.";
        }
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
