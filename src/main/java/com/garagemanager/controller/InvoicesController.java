package com.garagemanager.controller;

import com.garagemanager.model.*;
import com.garagemanager.service.ClientService;
import com.garagemanager.service.InvoiceService;
import com.garagemanager.util.*;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

/** Ecran Factures (maquette) : liste a gauche, detail a droite, filtres, nouvelle facture, paiements, impression. */
public class InvoicesController implements Initializable {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label countLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<Client> clientBox;
    @FXML private ComboBox<String> periodBox;
    @FXML private ToggleButton allBtn, unpaidBtn, partialBtn, paidBtn;
    @FXML private ListView<Invoice> list;
    @FXML private VBox detailBox;

    private record Detail(List<InvoicePart> parts, List<Payment> payments) {}

    private final InvoiceService service = new InvoiceService();
    private final PauseTransition debounce = new PauseTransition(Duration.millis(300));
    private final Client allClients = new Client();
    private List<Invoice> loaded = new ArrayList<>();
    private int selectedId;
    private int requestSeq;
    private boolean updatingList;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        allClients.setFullName("Tous les clients");
        clientBox.getItems().setAll(allClients);
        clientBox.setValue(allClients);
        clientBox.setConverter(new StringConverter<>() {
            @Override public String toString(Client c) { return c == null ? "" : c.getFullName(); }
            @Override public Client fromString(String s) { return null; }
        });
        periodBox.getItems().setAll(Periods.labels());
        periodBox.setValue(Periods.ALL);
        clientBox.setOnAction(e -> load());
        periodBox.setOnAction(e -> load());

        ToggleGroup group = new ToggleGroup();
        for (ToggleButton b : new ToggleButton[]{allBtn, unpaidBtn, partialBtn, paidBtn}) b.setToggleGroup(group);
        group.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) old.setSelected(true); else applyFilter();
        });

        list.setPlaceholder(new Label("Aucune facture"));
        list.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Invoice inv, boolean empty) {
                super.updateItem(inv, empty);
                if (empty || inv == null) { setGraphic(null); setText(null); return; }
                Label number = new Label("N° " + inv.getNumber());
                number.getStyleClass().add("invoice-number");
                Label vehicle = new Label(inv.getVehicleLabel() + " · " + inv.getClientName());
                vehicle.getStyleClass().add("muted");
                VBox left = new VBox(2, number, vehicle);
                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);
                HBox row = new HBox(8, left, spacer, statusBadge(inv.getStatus()));
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
                setText(null);
            }
        });
        list.getSelectionModel().selectedItemProperty().addListener((o, a, inv) -> {
            if (updatingList) return;
            if (inv == null) showEmpty(); else { selectedId = inv.getId(); showDetail(inv); }
        });

        debounce.setOnFinished(e -> load());
        searchField.textProperty().addListener((o, a, b) -> debounce.playFromStart());

        showEmpty();
        Async.run(() -> new ClientService().search(""), clients -> clientBox.getItems().addAll(clients), t -> { });
        load();
    }

    private static Label statusBadge(InvoiceStatus s) {
        Label l = new Label(s.getLabel());
        l.getStyleClass().addAll("badge", s.getStyleClass());
        return l;
    }

    private void load() {
        int seq = ++requestSeq;
        String q = searchField.getText();
        Client c = clientBox.getValue();
        int clientId = c == null ? 0 : c.getId();
        LocalDate[] range = Periods.range(periodBox.getValue(), LocalDate.now());
        Async.run(() -> service.search(q, clientId, range[0], range[1]), result -> {
            if (seq != requestSeq) return;
            loaded = result;
            applyFilter();
        }, Ui::error);
    }

    /** Filtre Toutes / Non payees / Partielles / Payees applique sur la liste deja chargee. */
    private void applyFilter() {
        InvoiceStatus wanted = unpaidBtn.isSelected() ? InvoiceStatus.NON_PAYEE
                : partialBtn.isSelected() ? InvoiceStatus.PARTIELLE
                : paidBtn.isSelected() ? InvoiceStatus.PAYEE : null;
        List<Invoice> shown = loaded.stream().filter(i -> wanted == null || i.getStatus() == wanted).toList();
        updatingList = true;
        list.getItems().setAll(shown);
        updatingList = false;
        countLabel.setText(shown.size() + (shown.size() > 1 ? " factures" : " facture"));
        Invoice keep = shown.stream().filter(i -> i.getId() == selectedId).findFirst().orElse(null);
        if (keep != null) {
            updatingList = true;
            list.getSelectionModel().select(keep);
            updatingList = false;
            showDetail(keep);
        } else {
            selectedId = 0;
            showEmpty();
        }
    }

    private void showEmpty() {
        Label l = new Label("Sélectionnez une facture pour voir son détail.");
        l.getStyleClass().add("muted");
        detailBox.getChildren().setAll(l);
    }

    private void showDetail(Invoice inv) {
        Async.run(() -> new Detail(service.parts(inv.getId()), service.payments(inv.getId())),
                d -> { if (inv.getId() == selectedId) renderDetail(inv, d); }, Ui::error);
    }

    private void renderDetail(Invoice inv, Detail d) {
        Label title = new Label("Facture N° " + inv.getNumber() + " · " + inv.getVehicleLabel());
        title.getStyleClass().add("card-title");
        title.setWrapText(true);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox head = new HBox(10, title, sp, statusBadge(inv.getStatus()));
        head.setAlignment(Pos.CENTER_LEFT);

        Label sub = new Label("Client : " + inv.getClientName() + " · Plaque : " + inv.getPlate()
                + " · Facture du " + inv.getDate().format(DAY));
        sub.getStyleClass().add("muted");
        sub.setWrapText(true);

        HBox cards = new HBox(12, miniCard("Main-d'œuvre", Money.format(inv.getLabour())),
                miniCard("Pièces", Money.format(inv.getPartsTotal())),
                miniCard("Déjà payé", Money.format(inv.getPaidTotal())));
        for (var n : cards.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        VBox lines = new VBox(0);
        if (inv.getLabour().signum() > 0) {
            String desc = inv.getLabourDescription() == null ? "Main-d'œuvre" : "Main-d'œuvre — " + inv.getLabourDescription();
            lines.getChildren().add(line(desc, Money.format(inv.getLabour())));
        }
        for (InvoicePart p : d.parts()) lines.getChildren().add(line(p.label(), Money.format(p.lineTotal())));
        if (lines.getChildren().isEmpty()) lines.getChildren().add(line("Aucune ligne", ""));
        lines.getChildren().add(line("Total", Money.format(inv.getTotal())));
        lines.getChildren().get(lines.getChildren().size() - 1).setStyle("-fx-font-weight: bold;");

        VBox payments = new VBox(0);
        if (!d.payments().isEmpty()) {
            Label h = new Label("Paiements enregistrés");
            h.getStyleClass().add("muted");
            payments.getChildren().add(h);
            for (Payment p : d.payments())
                payments.getChildren().add(line(p.paidAt().format(DAY) + " · " + p.method().getLabel() + " · " + p.authorName(),
                        Money.format(p.amount())));
        }

        Label resteCaption = new Label("Reste à payer");
        resteCaption.getStyleClass().add("muted");
        Label reste = new Label(Money.format(inv.getRemaining()));
        reste.getStyleClass().add("reste-value");
        VBox resteBox = new VBox(2, resteCaption, reste);

        Button print = new Button("Imprimer");
        print.getStyleClass().add("btn-outline");
        print.setOnAction(e -> InvoicePrinter.print(inv, d.parts(), d.payments(), detailBox.getScene().getWindow()));
        Button pay = new Button("Enregistrer un paiement");
        pay.getStyleClass().add("btn-primary");
        pay.setDisable(inv.getRemaining().signum() == 0);
        pay.setOnAction(e -> onPay(inv));
        Region sp2 = new Region();
        HBox.setHgrow(sp2, Priority.ALWAYS);
        HBox bottom = new HBox(12, resteBox, sp2, print, pay);
        bottom.setAlignment(Pos.CENTER_LEFT);

        detailBox.getChildren().setAll(head, sub, cards, lines, payments, bottom);
    }

    private static VBox miniCard(String caption, String value) {
        Label c = new Label(caption);
        c.getStyleClass().add("muted");
        Label v = new Label(value);
        v.getStyleClass().add("mini-value");
        VBox box = new VBox(4, c, v);
        box.getStyleClass().add("mini-card");
        box.setMaxWidth(Double.MAX_VALUE);
        return box;
    }

    private static HBox line(String left, String right) {
        Label l = new Label(left);
        l.getStyleClass().add("invoice-text");
        l.setWrapText(true);
        Label r = new Label(right);
        r.getStyleClass().add("invoice-text");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(10, l, sp, r);
        row.getStyleClass().add("invoice-line");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    @FXML
    private void onAdd() {
        Async.run(service::billableRepairs, repairs -> {
            if (repairs.isEmpty()) {
                Alert a = new Alert(Alert.AlertType.INFORMATION,
                        "Aucune réparation à facturer : une facture se crée pour une réparation Terminée ou Livrée qui n'a pas encore de facture.",
                        ButtonType.OK);
                a.setHeaderText(null);
                Ui.style(a);
                a.showAndWait();
                return;
            }
            InvoiceDialogs.newInvoice(repairs).ifPresent(v ->
                    Async.run(() -> service.create(v.repair(), v.labour(), v.description()), id -> {
                        selectedId = id;
                        load();
                    }, Ui::error));
        }, Ui::error);
    }

    private void onPay(Invoice inv) {
        InvoiceDialogs.payment(inv).ifPresent(v ->
                Async.run(() -> { service.addPayment(inv, v.amount(), v.method(), v.date()); return null; },
                        r -> load(), t -> { Ui.error(t); load(); }));
    }
}
