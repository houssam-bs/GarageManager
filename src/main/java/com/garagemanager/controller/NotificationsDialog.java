package com.garagemanager.controller;

import com.garagemanager.model.Notification;
import com.garagemanager.service.NotificationService;
import com.garagemanager.util.Async;
import com.garagemanager.util.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** Liste des notifications de l'utilisateur : auteur, date, type de changement et etat de lecture. */
final class NotificationsDialog {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final NotificationService service = new NotificationService();
    private final VBox list = new VBox(8);
    private final Runnable onChange;

    private NotificationsDialog(Runnable onChange) { this.onChange = onChange; }

    /** @param onChange appele quand l'etat de lecture change (pour rafraichir la pastille de la cloche) */
    static void show(Runnable onChange) {
        new NotificationsDialog(onChange).open();
    }

    private void open() {
        Dialog<Void> d = new Dialog<>();
        Ui.style(d);
        d.setTitle("Notifications");
        d.setHeaderText(null);
        d.getDialogPane().getButtonTypes().add(new ButtonType("Fermer", ButtonBar.ButtonData.CANCEL_CLOSE));

        Label title = new Label("Notifications");
        title.getStyleClass().add("card-title");
        Button markAll = new Button("Tout marquer comme lu");
        markAll.getStyleClass().addAll("btn-outline", "btn-small");
        markAll.setOnAction(e -> Async.run(() -> { service.markAllRead(); return null; }, r -> refresh(), Ui::error));
        HBox head = new HBox(12, title, new Region(), markAll);
        HBox.setHgrow(head.getChildren().get(1), Priority.ALWAYS);
        head.setAlignment(Pos.CENTER_LEFT);

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(380);
        scroll.getStyleClass().add("parts-scroll");
        VBox box = new VBox(12, head, scroll);
        box.setPrefWidth(620);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);

        refresh();
        d.showAndWait();
        onChange.run();
    }

    private void refresh() {
        Async.run(service::mine, this::render, Ui::error);
    }

    private void render(List<Notification> items) {
        list.getChildren().clear();
        if (items.isEmpty()) {
            Label empty = new Label("Aucune notification.");
            empty.getStyleClass().add("muted");
            list.getChildren().add(empty);
        }
        for (Notification n : items) list.getChildren().add(row(n));
    }

    private VBox row(Notification n) {
        Label type = new Label(n.getType().getLabel());
        type.getStyleClass().addAll("badge", "badge-diagnostic");
        Label dot = new Label(n.isRead() ? "" : "● Non lue");
        dot.getStyleClass().add("unread-dot");
        Label who = new Label(n.getAuthorName() + " · " + WHEN.format(n.getCreatedAt()));
        who.getStyleClass().add("muted");
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox top = new HBox(10, type, who, grow, dot);
        top.setAlignment(Pos.CENTER_LEFT);
        Label msg = new Label(n.getMessage());
        msg.setWrapText(true);
        VBox row = new VBox(6, top, msg);
        row.getStyleClass().add("parts-row");
        if (!n.isRead()) {
            row.getStyleClass().add("notif-unread");
            row.setOnMouseClicked(e -> Async.run(() -> { service.markRead(n.getId()); return null; }, r -> refresh(), Ui::error));
            Tooltip.install(row, new Tooltip("Cliquer pour marquer comme lue"));
        }
        return row;
    }
}
