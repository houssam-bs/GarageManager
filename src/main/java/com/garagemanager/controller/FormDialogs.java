package com.garagemanager.controller;

import com.garagemanager.model.Client;
import com.garagemanager.model.Vehicle;
import com.garagemanager.util.Ui;
import com.garagemanager.util.Validators;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Optional;

/**
 * Formulaires modaux Client / Vehicule.
 * Le formulaire reste ouvert tant que la saisie est invalide ; il ne fait aucun acces base :
 * il renvoie l'objet rempli et l'ecran appelant l'enregistre.
 */
final class FormDialogs {
    private FormDialogs() {}

    private static TextField field(String prompt, String value) {
        TextField f = new TextField(value == null ? "" : value);
        f.setPromptText(prompt);
        f.getStyleClass().add("input");
        f.setMaxWidth(Double.MAX_VALUE);
        return f;
    }

    private static Label label(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("muted");
        return l;
    }

    private static GridPane grid() {
        GridPane g = new GridPane();
        g.setHgap(14);
        g.setVgap(6);
        g.setPadding(new Insets(10, 6, 0, 6));
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        g.getColumnConstraints().addAll(c1, c2);
        return g;
    }

    /** Ajoute l'etiquette + son champ dans une cellule verticale. */
    private static VBox cell(String caption, Node input) {
        VBox v = new VBox(5, label(caption), input);
        VBox.setVgrow(input, Priority.NEVER);
        return v;
    }

    /** Branche le bouton Enregistrer : validation avant fermeture, message d'erreur sous le formulaire. */
    private static void wireSave(Dialog<?> d, ButtonType save, Label error, java.util.function.Supplier<String> validator) {
        Button ok = (Button) d.getDialogPane().lookupButton(save);
        ok.getStyleClass().add("btn-primary");
        ((Button) d.getDialogPane().lookupButton(ButtonType.CANCEL)).getStyleClass().add("btn-outline");
        ok.addEventFilter(ActionEvent.ACTION, ev -> {
            String err = validator.get();
            if (err != null) {
                error.setText(err);
                ev.consume();
            }
        });
    }

    static Optional<Client> client(Client existing) {
        boolean edit = existing != null;
        Dialog<Client> d = new Dialog<>();
        Ui.style(d);
        d.setTitle(edit ? "Modifier le client" : "Nouveau client");
        d.setHeaderText(null);
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        Label title = new Label(edit ? "Modifier le client" : "Nouveau client");
        title.getStyleClass().add("card-title");
        TextField name = field("Nom complet *", edit ? existing.getFullName() : "");
        TextField phone = field("06 12 34 56 78", edit ? existing.getPhone() : "");
        TextField email = field("nom@exemple.com", edit ? existing.getEmail() : "");
        TextField address = field("Adresse", edit ? existing.getAddress() : "");
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        GridPane g = grid();
        g.add(cell("Nom complet *", name), 0, 0, 2, 1);
        g.add(cell("Téléphone", phone), 0, 1);
        g.add(cell("Email", email), 1, 1);
        g.add(cell("Adresse", address), 0, 2, 2, 1);
        g.setVgap(12);
        VBox box = new VBox(14, title, g, error);
        box.setPadding(new Insets(10, 10, 0, 10));
        box.setPrefWidth(520);
        d.getDialogPane().setContent(box);

        wireSave(d, save, error, () -> Validators.client(name.getText(), phone.getText(), email.getText()));
        javafx.application.Platform.runLater(name::requestFocus);

        d.setResultConverter(bt -> {
            if (bt != save) return null;
            Client c = edit ? existing : new Client();
            c.setFullName(name.getText());
            c.setPhone(phone.getText());
            c.setEmail(email.getText());
            c.setAddress(address.getText());
            return c;
        });
        return d.showAndWait();
    }

    /**
     * @param clients        clients proposes comme proprietaire
     * @param defaultClient  client preselectionne pour un nouveau vehicule (peut etre null)
     */
    static Optional<Vehicle> vehicle(Vehicle existing, List<Client> clients, Client defaultClient) {
        boolean edit = existing != null;
        Dialog<Vehicle> d = new Dialog<>();
        Ui.style(d);
        d.setTitle(edit ? "Modifier le véhicule" : "Nouveau véhicule");
        d.setHeaderText(null);
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        Label title = new Label(edit ? "Modifier le véhicule" : "Nouveau véhicule");
        title.getStyleClass().add("card-title");

        ComboBox<Client> owner = new ComboBox<>();
        owner.getItems().setAll(clients);
        owner.setPromptText("Choisir le client *");
        owner.setMaxWidth(Double.MAX_VALUE);
        owner.setConverter(new StringConverter<>() {
            @Override public String toString(Client c) { return c == null ? "" : c.getFullName(); }
            @Override public Client fromString(String s) { return null; }
        });
        int preselect = edit ? existing.getClientId() : (defaultClient != null ? defaultClient.getId() : 0);
        clients.stream().filter(c -> c.getId() == preselect).findFirst().ifPresent(owner::setValue);

        TextField plate = field("AB-123-CD *", edit ? existing.getPlate() : "");
        TextField brand = field("Renault *", edit ? existing.getBrand() : "");
        TextField model = field("Clio IV *", edit ? existing.getModel() : "");
        TextField mileage = field("125000", edit ? String.valueOf(existing.getMileage()) : "");
        TextArea notes = new TextArea(edit && existing.getNotes() != null ? existing.getNotes() : "");
        notes.setPromptText("Notes (couleur, options, remarques…)");
        notes.setPrefRowCount(3);
        notes.setWrapText(true);
        notes.getStyleClass().add("input-area");
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        GridPane g = grid();
        g.setVgap(12);
        g.add(cell("Client *", owner), 0, 0, 2, 1);
        g.add(cell("Plaque *", plate), 0, 1);
        g.add(cell("Kilométrage", mileage), 1, 1);
        g.add(cell("Marque *", brand), 0, 2);
        g.add(cell("Modèle *", model), 1, 2);
        g.add(cell("Notes", notes), 0, 3, 2, 1);
        VBox box = new VBox(14, title, g, error);
        box.setPadding(new Insets(10, 10, 0, 10));
        box.setPrefWidth(560);
        d.getDialogPane().setContent(box);

        wireSave(d, save, error, () -> Validators.vehicle(
                owner.getValue() == null ? 0 : owner.getValue().getId(),
                plate.getText(), brand.getText(), model.getText(), mileage.getText()));
        javafx.application.Platform.runLater(plate::requestFocus);

        d.setResultConverter(bt -> {
            if (bt != save) return null;
            Vehicle v = edit ? existing : new Vehicle();
            v.setClientId(owner.getValue().getId());
            v.setClientName(owner.getValue().getFullName());
            v.setPlate(plate.getText());
            v.setBrand(brand.getText());
            v.setModel(model.getText());
            v.setNotes(notes.getText());
            // Le kilometrage brut est valide ici ; la conversion finale est faite par VehicleService.
            v.setMileage(parseOrZero(mileage.getText()));
            return v;
        });
        return d.showAndWait();
    }

    /** Formulaire Piece (ajout / modification). La categorie est une liste modifiable : choisir ou taper. */
    static Optional<com.garagemanager.model.Part> part(com.garagemanager.model.Part existing, List<String> categories) {
        boolean edit = existing != null;
        Dialog<com.garagemanager.model.Part> d = new Dialog<>();
        Ui.style(d);
        d.setTitle(edit ? "Modifier la pièce" : "Nouvelle pièce");
        d.setHeaderText(null);
        ButtonType save = new ButtonType("Enregistrer", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);

        Label title = new Label(edit ? "Modifier la pièce" : "Nouvelle pièce");
        title.getStyleClass().add("card-title");
        TextField reference = field("REF-001 *", edit ? existing.getReference() : "");
        TextField name = field("Filtre à huile *", edit ? existing.getName() : "");
        ComboBox<String> category = new ComboBox<>();
        category.getItems().setAll(categories);
        category.setEditable(true);
        category.setPromptText("Freinage, Filtration…");
        category.setMaxWidth(Double.MAX_VALUE);
        if (edit && existing.getCategory() != null) category.setValue(existing.getCategory());
        TextField price = field("45,50 *", edit ? existing.getPrice().toPlainString() : "");
        TextField quantity = field("0", edit ? String.valueOf(existing.getQuantity()) : "");
        TextField threshold = field("5", edit ? String.valueOf(existing.getMinThreshold()) : "");
        Label hint = new Label("Une alerte « Stock bas » apparaît quand la quantité est inférieure au seuil minimal ou nulle, "
                + "et « Au seuil » quand elle l'égale.");
        hint.getStyleClass().add("muted");
        hint.setWrapText(true);
        Label error = new Label();
        error.getStyleClass().add("error");
        error.setWrapText(true);

        GridPane g = grid();
        g.setVgap(12);
        g.add(cell("Référence *", reference), 0, 0);
        g.add(cell("Catégorie", category), 1, 0);
        g.add(cell("Nom *", name), 0, 1, 2, 1);
        g.add(cell("Prix unitaire (DH) *", price), 0, 2);
        g.add(cell("Quantité en stock", quantity), 1, 2);
        g.add(cell("Seuil minimal", threshold), 0, 3);
        VBox box = new VBox(14, title, g, hint, error);
        box.setPadding(new Insets(10, 10, 0, 10));
        box.setPrefWidth(540);
        d.getDialogPane().setContent(box);

        wireSave(d, save, error, () -> Validators.part(reference.getText(), name.getText(),
                price.getText(), quantity.getText(), threshold.getText()));
        javafx.application.Platform.runLater(reference::requestFocus);

        d.setResultConverter(bt -> {
            if (bt != save) return null;
            com.garagemanager.model.Part p = edit ? existing : new com.garagemanager.model.Part();
            p.setReference(reference.getText());
            p.setName(name.getText());
            p.setCategory(category.getEditor().getText());
            p.setPrice(Validators.parsePrice(price.getText()));
            p.setQuantity(parseOrZero(quantity.getText()));
            p.setMinThreshold(parseOrZero(threshold.getText()));
            return p;
        });
        return d.showAndWait();
    }

    static int parseOrZero(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return 0; }
    }
}
