package com.garagemanager.controller;

import com.garagemanager.service.UserService;
import com.garagemanager.util.Ui;
import com.garagemanager.util.Validators;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.VBox;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/** Boites de dialogue liees aux comptes : mot de passe, installation initiale, code temporaire. */
final class AuthDialogs {
    private AuthDialogs() {}

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm").withZone(ZoneId.systemDefault());

    private static Label muted(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        l.setWrapText(true);
        return l;
    }

    private static Label error() {
        Label l = new Label();
        l.getStyleClass().add("error");
        l.setWrapText(true);
        return l;
    }

    private static TextField input(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        f.getStyleClass().add("input");
        return f;
    }

    private static PasswordField password(String prompt) {
        PasswordField f = new PasswordField();
        f.setPromptText(prompt);
        f.getStyleClass().add("input");
        return f;
    }

    /** Premiere connexion : choix du mot de passe personnel. Renvoie {mot de passe, confirmation}. */
    static Optional<String[]> newPassword() {
        Dialog<String[]> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Définir votre mot de passe");
        d.setHeaderText(null);
        ButtonType ok = new ButtonType("Enregistrer et me connecter", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        Label title = new Label("Bienvenue ! Choisissez votre mot de passe");
        title.getStyleClass().add("card-title");
        PasswordField pw = password("Nouveau mot de passe");
        PasswordField confirm = password("Confirmer le mot de passe");
        Label err = error();
        VBox box = new VBox(10, title,
                muted("Votre code temporaire n'est valable qu'une fois. Choisissez un mot de passe personnel : "
                        + "8 caractères minimum, avec au moins une lettre et un chiffre."),
                pw, confirm, err);
        box.setPrefWidth(460);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);
        Button okBtn = (Button) d.getDialogPane().lookupButton(ok);
        okBtn.getStyleClass().add("btn-primary");
        okBtn.addEventFilter(ActionEvent.ACTION, ev -> {
            String e = Validators.password(pw.getText(), confirm.getText());
            if (e != null) {
                err.setText(e);
                ev.consume();
            }
        });
        d.setResultConverter(bt -> bt == ok ? new String[]{pw.getText(), confirm.getText()} : null);
        javafx.application.Platform.runLater(pw::requestFocus);
        return d.showAndWait();
    }

    /** Creation d’un compte Responsable. Renvoie {nom, email, mot de passe}. */
    static Optional<String[]> firstResponsable() {
        Dialog<String[]> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Créer un compte Responsable");
        d.setHeaderText(null);
        ButtonType ok = new ButtonType("Créer le compte", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        Label title = new Label("Créer le compte Responsable");
        title.getStyleClass().add("card-title");
        TextField name = input("Nom complet");
        TextField email = input("Email (sert d'identifiant)");
        PasswordField pw = password("Mot de passe");
        PasswordField confirm = password("Confirmer le mot de passe");
        Label err = error();
        VBox box = new VBox(10, title,
                muted("Choisissez un email et un mot de passe pour votre compte Responsable."),
                name, email, pw, confirm, err);
        box.setPrefWidth(480);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);
        Button okBtn = (Button) d.getDialogPane().lookupButton(ok);
        okBtn.getStyleClass().add("btn-primary");
        okBtn.addEventFilter(ActionEvent.ACTION, ev -> {
            String e = Validators.user(name.getText(), email.getText());
            if (e == null) e = Validators.password(pw.getText(), confirm.getText());
            if (e != null) {
                err.setText(e);
                ev.consume();
            }
        });
        d.setResultConverter(bt -> bt == ok ? new String[]{name.getText(), email.getText(), pw.getText()} : null);
        return d.showAndWait();
    }

    /** Affiche UNE fois le code temporaire genere (la base n'en garde que le hachage). */
    static void showCode(UserService.CodeIssued issued) {
        Dialog<Void> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Code d'accès temporaire");
        d.setHeaderText(null);
        d.getDialogPane().getButtonTypes().add(new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE));

        Label title = new Label("Code d'accès de " + issued.user().getFullName());
        title.getStyleClass().add("card-title");
        Label code = new Label(issued.code());
        code.getStyleClass().add("temp-code");
        code.setWrapText(false);
        Button copy = new Button("Copier le code");
        copy.getStyleClass().addAll("btn-outline", "btn-small");
        copy.setOnAction(e -> {
            ClipboardContent c = new ClipboardContent();
            c.putString(issued.code());
            Clipboard.getSystemClipboard().setContent(c);
            copy.setText("Copié ✓");
        });
        VBox box = new VBox(12, title, code, copy,
                muted("Identifiant : " + issued.user().getEmail()),
                muted("Transmettez ce code à l'employé. Il est valable jusqu'au " + WHEN.format(issued.expires())
                        + ", utilisable une seule fois, et ne pourra plus être affiché : "
                        + "en cas de perte, générez-en un nouveau. À sa première connexion, l'employé le saisit à la place "
                        + "du mot de passe puis choisit le sien."));
        box.setPrefWidth(480);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);
        d.showAndWait();
    }
}
