package com.garagemanager.controller;

import com.garagemanager.model.*;
import com.garagemanager.service.*;
import com.garagemanager.util.*;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import javafx.util.StringConverter;
import java.net.URL;
import java.time.LocalDate;
import java.util.*;

public class RepairsController implements Initializable {
    @FXML private TextField searchField;
    @FXML private Label countLabel;
    @FXML private HBox board;
    @FXML private Button addBtn;

    private final RepairService service = new RepairService();
    private final VehicleService vehicleService = new VehicleService();
    private final PauseTransition debounce = new PauseTransition(Duration.millis(300));
    private int requestSeq;

    private static final Map<String,String> LABELS = Map.of(
        "RECEPTION","Réception","DIAGNOSTIC","Diagnostic","ATTENTE_PIECES","Attente pièces",
        "EN_COURS","En cours","TERMINEE","Terminée","LIVREE","Livrée");

    @Override public void initialize(URL url, ResourceBundle rb) {
        board.setSpacing(14);
        // Employe : il ne cree pas de dossier (cahier des charges, section 4)
        addBtn.setVisible(Session.isResponsable()); addBtn.setManaged(Session.isResponsable());
        debounce.setOnFinished(e -> load());
        searchField.textProperty().addListener((o,a,b)->debounce.playFromStart());
        load();
    }

    private void load() {
        int seq=++requestSeq; String q=searchField.getText();
        Async.run(() -> service.search(q), list -> {
            if(seq!=requestSeq) return;
            render(list);
            countLabel.setText(list.size()+" réparation(s)");
        }, Ui::error);
    }

    private void render(List<Repair> repairs) {
        board.getChildren().clear();

        for (String status : RepairService.STATUSES) {
            List<Repair> matching = repairs.stream()
                .filter(r -> status.equals(r.getStatus()))
                .toList();

            VBox column = new VBox(10);
            column.setPrefWidth(310);
            column.setMinWidth(290);
            column.setMaxWidth(310);
            column.setMinHeight(0);
            column.getStyleClass().add("repair-column");

            HBox heading = new HBox(8);
            heading.setAlignment(Pos.CENTER_LEFT);
            Label title = new Label(LABELS.get(status));
            title.getStyleClass().add("card-title");
            Label count = new Label(String.valueOf(matching.size()));
            count.getStyleClass().add("muted");
            heading.getChildren().addAll(title, count);

            VBox cards = new VBox(10);
            cards.setFillWidth(true);
            if (matching.isEmpty()) {
                Label empty = new Label("Aucune réparation");
                empty.getStyleClass().add("muted");
                empty.setWrapText(true);
                cards.getChildren().add(empty);
            } else {
                for (Repair repair : matching) {
                    cards.getChildren().add(card(repair));
                }
            }

            ScrollPane listScroll = new ScrollPane(cards);
            listScroll.setFitToWidth(true);
            listScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            listScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            listScroll.getStyleClass().add("repair-list-scroll");
            listScroll.setMinHeight(0);
            VBox.setVgrow(listScroll, Priority.ALWAYS);

            column.getChildren().addAll(heading, listScroll);
            board.getChildren().add(column);
        }
    }

    private VBox card(Repair r) {
        VBox card = new VBox(8);
        card.getStyleClass().add("repair-card");
        card.setMaxWidth(Double.MAX_VALUE);

        Label vehicle = new Label(r.getVehicleDescription());
        vehicle.getStyleClass().add("repair-vehicle");
        vehicle.setWrapText(true);

        Label client = new Label(r.getClientName());
        client.getStyleClass().add("muted");
        client.setWrapText(true);

        Label problem = new Label("Problème : " + Objects.toString(r.getProblem(), "—"));
        problem.getStyleClass().add("repair-summary");
        problem.setWrapText(true);
        problem.setTextOverrun(OverrunStyle.ELLIPSIS);
        problem.setMaxHeight(42);

        String diagnosisText = Objects.toString(r.getDiagnosis(), "").isBlank()
            ? "Diagnostic : À renseigner"
            : "Diagnostic : " + r.getDiagnosis();
        Label diagnosis = new Label(diagnosisText);
        diagnosis.getStyleClass().add("repair-diagnosis");
        diagnosis.setWrapText(true);
        diagnosis.setTextOverrun(OverrunStyle.ELLIPSIS);
        diagnosis.setMaxHeight(42);

        Label date = new Label("Reçue le " + r.getReceivedDate() + " · " + r.getMileage() + " km");
        date.getStyleClass().add("muted");
        date.setWrapText(true);

        Label who = new Label(r.getAssignees() == null
            ? "Non affectée" : "Affectée à : " + r.getAssignees());
        who.getStyleClass().add("muted");
        who.setWrapText(true);

        ComboBox<String> status = new ComboBox<>();
        status.getItems().setAll(RepairService.STATUSES);
        status.setValue(r.getStatus());
        status.setMaxWidth(Double.MAX_VALUE);
        status.setConverter(new StringConverter<>() {
            public String toString(String value) { return LABELS.getOrDefault(value, value); }
            public String fromString(String value) { return value; }
        });
        status.setOnAction(e -> {
            String next = status.getValue();
            if (next != null && !next.equals(r.getStatus())) {
                status.setDisable(true);
                Async.run(() -> { service.changeStatus(r, next); return null; },
                    x -> load(), t -> { Ui.error(t); load(); });
            }
        });

        Button history = new Button("Historique véhicule");
        history.getStyleClass().add("btn-outline");
        history.setMaxWidth(Double.MAX_VALUE);
        history.setOnAction(e -> showHistory(r));

        Button parts = new Button("Pièces utilisées");
        parts.getStyleClass().add("btn-outline");
        parts.setMaxWidth(Double.MAX_VALUE);
        parts.setOnAction(e -> RepairPartsDialog.show(r));

        card.getChildren().addAll(vehicle, client, problem, diagnosis, date, who, status);
        if (Session.isResponsable()) {
            Button edit = new Button("Détails / Modifier");
            edit.getStyleClass().add("btn-outline");
            edit.setMaxWidth(Double.MAX_VALUE);
            edit.setOnAction(e -> openEdit(r));

            Button assign = new Button("Affecter des employés");
            assign.getStyleClass().add("btn-outline");
            assign.setMaxWidth(Double.MAX_VALUE);
            assign.setOnAction(e -> openAssign(r));

            card.getChildren().addAll(assign, parts, edit, history);
        } else {
            Button diag = new Button("Diagnostic");
            diag.getStyleClass().add("btn-outline");
            diag.setMaxWidth(Double.MAX_VALUE);
            diag.setOnAction(e -> openDiagnosis(r));
            card.getChildren().addAll(diag, parts, history);
        }
        MenuItem historyItem = new MenuItem("Historique véhicule");
        historyItem.setOnAction(e -> showHistory(r));
        MenuItem partsItem = new MenuItem("Pièces utilisées");
        partsItem.setOnAction(e -> RepairPartsDialog.show(r));
        MenuItem diagnosisItem = new MenuItem("Diagnostic");
        diagnosisItem.setOnAction(e -> openDiagnosis(r));

        if (Session.isResponsable()) {
            MenuItem editItem = new MenuItem("Détails / Modifier");
            editItem.setOnAction(e -> openEdit(r));
            MenuItem assignItem = new MenuItem("Affecter des employés");
            assignItem.setOnAction(e -> openAssign(r));
            card.setOnContextMenuRequested(e -> new ContextMenu(
                editItem, assignItem, new SeparatorMenuItem(), partsItem, historyItem
            ).show(card, e.getScreenX(), e.getScreenY()));
        } else {
            card.setOnContextMenuRequested(e -> new ContextMenu(
                diagnosisItem, partsItem, historyItem
            ).show(card, e.getScreenX(), e.getScreenY()));
        }
        return card;
    }

    @FXML private void onAdd() { openEdit(null); }

    private void openEdit(Repair existing) {
        Async.run(() -> vehicleService.search("",0), vehicles -> {
            if(vehicles.isEmpty()) {
                Alert a=new Alert(Alert.AlertType.INFORMATION,"Ajoutez d'abord un client et un véhicule.",ButtonType.OK);
                a.setHeaderText(null); Ui.style(a); a.showAndWait(); return;
            }
            repairDialog(existing,vehicles).ifPresent(r ->
                Async.run(() -> { service.save(r); return null; }, x->load(), t->{Ui.error(t);load();}));
        }, Ui::error);
    }

    private Optional<Repair> repairDialog(Repair old,List<Vehicle> vehicles) {
        boolean edit=old!=null;
        Dialog<Repair> d=new Dialog<>(); Ui.style(d);
        d.setTitle(edit?"Modifier la réparation":"Nouvelle réparation"); d.setHeaderText(null);
        ButtonType save=new ButtonType("Enregistrer",ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save,ButtonType.CANCEL);
        ComboBox<Vehicle> vehicle=new ComboBox<>(); vehicle.getItems().setAll(vehicles);
        vehicle.setMaxWidth(Double.MAX_VALUE);
        vehicle.setConverter(new StringConverter<>() {
            public String toString(Vehicle v){return v==null?"":v.getPlate()+" — "+v.getLabel()+" ("+v.getClientName()+")";}
            public Vehicle fromString(String s){return null;}
        });
        if(edit) vehicles.stream().filter(v->v.getId()==old.getVehicleId()).findFirst().ifPresent(vehicle::setValue);
        TextField mileage=new TextField(edit?String.valueOf(old.getMileage()):"");
        mileage.setPromptText("Kilométrage actuel"); mileage.getStyleClass().add("input");
        DatePicker received=new DatePicker(edit?old.getReceivedDate():LocalDate.now());
        TextArea problem=new TextArea(edit?old.getProblem():""); problem.setPromptText("Décrire le problème signalé par le client");
        problem.setWrapText(true); problem.setPrefRowCount(3); problem.getStyleClass().add("input-area");
        TextArea diagnosis=new TextArea(edit?Objects.toString(old.getDiagnosis(),""):"");
        diagnosis.setPromptText("Diagnostic / travaux à effectuer"); diagnosis.setWrapText(true);
        diagnosis.setPrefRowCount(3); diagnosis.getStyleClass().add("input-area");
        ComboBox<String> status=new ComboBox<>(); status.getItems().setAll(RepairService.STATUSES);
        status.setConverter(new StringConverter<>() {
            public String toString(String s){return LABELS.getOrDefault(s,s);}
            public String fromString(String s){return s;}
        });
        status.setValue(edit?old.getStatus():"RECEPTION");
        Label error=new Label(); error.getStyleClass().add("error"); error.setWrapText(true);
        VBox content=new VBox(9,new Label("Véhicule *"),vehicle,new Label("Kilométrage"),mileage,
            new Label("Date de réception *"),received,new Label("Problème signalé *"),problem,
            new Label("Diagnostic"),diagnosis,new Label("Statut"),status,error);
        content.setPadding(new Insets(12)); content.setPrefWidth(540);
        d.getDialogPane().setContent(new ScrollPane(content));
        Button ok=(Button)d.getDialogPane().lookupButton(save);
        ok.getStyleClass().add("btn-primary");
        ok.addEventFilter(javafx.event.ActionEvent.ACTION,e->{
            if(vehicle.getValue()==null){error.setText("Sélectionnez un véhicule.");e.consume();return;}
            if(problem.getText().trim().length()<4){error.setText("Décrivez le problème (4 caractères minimum).");e.consume();return;}
            try { if(!mileage.getText().isBlank() && Integer.parseInt(mileage.getText().trim())<0) throw new NumberFormatException(); }
            catch(Exception ex){error.setText("Kilométrage invalide.");e.consume();}
            if(received.getValue()==null){error.setText("Choisissez la date de réception.");e.consume();}
        });
        d.setResultConverter(bt->{
            if(bt!=save)return null;
            Repair r=edit?old:new Repair();
            r.setVehicleId(vehicle.getValue().getId());
            r.setMileage(mileage.getText().isBlank()?0:Integer.parseInt(mileage.getText().trim()));
            r.setReceivedDate(received.getValue()); r.setProblem(problem.getText());
            r.setDiagnosis(diagnosis.getText()); r.setStatus(status.getValue());
            return r;
        });
        return d.showAndWait();
    }

    private record AssignData(List<User> employees, Set<Integer> assigned) {}

    /** Le Responsable coche les employes (un ou plusieurs) affectes a la reparation. */
    private void openAssign(Repair r) {
        Async.run(() -> new AssignData(new UserService().activeEmployees(), service.assignedEmployeeIds(r.getId())), data -> {
            if(data.employees().isEmpty()) {
                Alert a=new Alert(Alert.AlertType.INFORMATION,
                    "Aucun employé actif : créez d'abord un compte Employé dans Utilisateurs.",ButtonType.OK);
                a.setHeaderText(null); Ui.style(a); a.showAndWait(); return;
            }
            Dialog<Set<Integer>> d=new Dialog<>(); Ui.style(d);
            d.setTitle("Affecter des employés"); d.setHeaderText(null);
            ButtonType save=new ButtonType("Enregistrer",ButtonBar.ButtonData.OK_DONE);
            d.getDialogPane().getButtonTypes().addAll(save,ButtonType.CANCEL);
            Label title=new Label("Affecter des employés"); title.getStyleClass().add("card-title");
            Label sub=new Label(r.getVehicleDescription()+" — "+r.getProblem()); sub.getStyleClass().add("muted"); sub.setWrapText(true);
            VBox boxes=new VBox(8); Map<Integer,CheckBox> checks=new LinkedHashMap<>();
            for(User u:data.employees()) {
                CheckBox cb=new CheckBox(u.getFullName()+"  ("+u.getEmail()+")");
                cb.setSelected(data.assigned().contains(u.getId()));
                cb.setStyle("-fx-text-fill: white;");
                checks.put(u.getId(),cb); boxes.getChildren().add(cb);
            }
            Label hint=new Label("Chaque employé ajouté est notifié. Un employé retiré ne voit plus cette réparation.");
            hint.getStyleClass().add("muted"); hint.setWrapText(true);
            VBox content=new VBox(12,title,sub,boxes,hint); content.setPadding(new Insets(10)); content.setPrefWidth(460);
            d.getDialogPane().setContent(content);
            ((Button)d.getDialogPane().lookupButton(save)).getStyleClass().add("btn-primary");
            d.setResultConverter(bt->{
                if(bt!=save) return null;
                Set<Integer> ids=new LinkedHashSet<>();
                checks.forEach((id,cb)->{ if(cb.isSelected()) ids.add(id); });
                return ids;
            });
            d.showAndWait().ifPresent(ids -> Async.run(() -> service.assign(r.getId(),ids),
                change -> load(), t -> { Ui.error(t); load(); }));
        }, Ui::error);
    }

    /** Employe affecte : diagnostic et statut (le Responsable en est notifie). */
    private void openDiagnosis(Repair r) {
        Dialog<String[]> d=new Dialog<>(); Ui.style(d);
        d.setTitle("Diagnostic"); d.setHeaderText(null);
        ButtonType save=new ButtonType("Enregistrer",ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(save,ButtonType.CANCEL);
        Label title=new Label("Diagnostic"); title.getStyleClass().add("card-title");
        Label sub=new Label(r.getVehicleDescription()+"\nProblème signalé : "+r.getProblem());
        sub.getStyleClass().add("muted"); sub.setWrapText(true);
        TextArea diagnosis=new TextArea(Objects.toString(r.getDiagnosis(),"")); diagnosis.setWrapText(true);
        diagnosis.setPrefRowCount(5); diagnosis.setPromptText("Diagnostic du mécanicien"); diagnosis.getStyleClass().add("input-area");
        ComboBox<String> status=new ComboBox<>(); status.getItems().setAll(RepairService.STATUSES);
        status.setConverter(new StringConverter<>() {
            public String toString(String s){return LABELS.getOrDefault(s,s);}
            public String fromString(String s){return s;}
        });
        status.setValue(r.getStatus()); status.setMaxWidth(Double.MAX_VALUE);
        VBox content=new VBox(9,title,sub,new Label("Diagnostic"),diagnosis,new Label("Statut"),status);
        content.setPadding(new Insets(10)); content.setPrefWidth(500);
        d.getDialogPane().setContent(content);
        ((Button)d.getDialogPane().lookupButton(save)).getStyleClass().add("btn-primary");
        d.setResultConverter(bt->bt==save?new String[]{diagnosis.getText(),status.getValue()}:null);
        d.showAndWait().ifPresent(v -> Async.run(() -> { service.updateDiagnosisAndStatus(r.getId(),v[0],v[1]); return null; },
            x -> load(), t -> { Ui.error(t); load(); }));
    }

    private void showHistory(Repair repair) {
        Async.run(() -> service.historyByVehicle(repair.getVehicleId()), list -> {
            StringBuilder text=new StringBuilder("Historique de "+repair.getVehicleDescription()+"\n\n");
            for(Repair r:list) text.append(r.getReceivedDate()).append(" — ")
                .append(LABELS.getOrDefault(r.getStatus(),r.getStatus())).append("\n")
                .append("Problème : ").append(r.getProblem()).append("\n")
                .append("Diagnostic : ").append(Objects.toString(r.getDiagnosis(),"—")).append("\n\n");
            Alert a=new Alert(Alert.AlertType.INFORMATION,text.toString(),ButtonType.OK);
            a.setTitle("Historique du véhicule"); a.setHeaderText(repair.getVehicleDescription()); Ui.style(a); a.showAndWait();
        },Ui::error);
    }
}
