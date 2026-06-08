package com.sab.questrooms.controller;

import com.sab.questrooms.persistence.dto.BookingListRow;
import com.sab.questrooms.persistence.dto.SlotPickOption;
import com.sab.questrooms.persistence.entity.ClientProfile;
import com.sab.questrooms.persistence.entity.QuestRoom;
import com.sab.questrooms.persistence.entity.GameSlot;
import com.sab.questrooms.persistence.implementation.ClientProfileRepositoryImpl;
import com.sab.questrooms.persistence.implementation.BookingRepositoryImpl;
import com.sab.questrooms.persistence.implementation.QuestRoomRepositoryImpl;
import com.sab.questrooms.persistence.implementation.GameSlotRepositoryImpl;
import com.sab.questrooms.service.BookingService;
import com.sab.questrooms.service.HintStack;
import com.sab.questrooms.service.PlayService;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ListCell;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

/**
 * Бронювання гостей на сесії туру — аналог «Договори оренди» у практиці AdAgency (зв'язок гість ↔ сесія).
 */
public class BookingManagementController implements Initializable {

    @FXML
    private ComboBox<ClientProfile> guestCombo;

    @FXML
    private ComboBox<SlotPickOption> sessionCombo;

    @FXML
    private Spinner<Integer> partySpinner;

    @FXML
    private Label hintLabel;

    @FXML
    private TableView<BookingListRow> table;

    @FXML
    private TableColumn<BookingListRow, Integer> colId;

    @FXML
    private TableColumn<BookingListRow, String> colGuest;

    @FXML
    private TableColumn<BookingListRow, String> colEmail;

    @FXML
    private TableColumn<BookingListRow, String> colTour;

    @FXML
    private TableColumn<BookingListRow, String> colStart;

    @FXML
    private TableColumn<BookingListRow, Integer> colParty;

    @FXML
    private TableColumn<BookingListRow, String> colStatus;

    @FXML
    private TableColumn<BookingListRow, String> colVisit;

    private final ClientProfileRepositoryImpl guests = new ClientProfileRepositoryImpl();
    private final QuestRoomRepositoryImpl programs = new QuestRoomRepositoryImpl();
    private final GameSlotRepositoryImpl sessionsRepo = new GameSlotRepositoryImpl();
    private final BookingRepositoryImpl bookings = new BookingRepositoryImpl();
    private final BookingService bookingService = new BookingService();
    private final PlayService playService = new PlayService();

    private final ObservableList<BookingListRow> rows = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colId.setCellValueFactory(new PropertyValueFactory<>("bookingId"));
        colGuest.setCellValueFactory(new PropertyValueFactory<>("guestName"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("guestEmail"));
        colTour.setCellValueFactory(new PropertyValueFactory<>("roomTitle"));
        colStart.setCellValueFactory(new PropertyValueFactory<>("slotStart"));
        colParty.setCellValueFactory(new PropertyValueFactory<>("partySize"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("bookingStatus"));
        colVisit.setCellValueFactory(new PropertyValueFactory<>("playInfo"));
        table.setItems(rows);

        partySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 50, 2));

        sessionCombo.valueProperty().addListener((obs, o, n) -> updateSpinnerMax(n));

        guestCombo.setCellFactory(
                lv ->
                        new ListCell<>() {
                            @Override
                            protected void updateItem(ClientProfile item, boolean empty) {
                                super.updateItem(item, empty);
                                if (empty || item == null) {
                                    setText(null);
                                } else {
                                    setText(item.getName() + "  ·  " + item.getEmail());
                                }
                            }
                        });
        guestCombo.setButtonCell(
                new ListCell<>() {
                    @Override
                    protected void updateItem(ClientProfile item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            setText(null);
                        } else {
                            setText(item.getName() + "  ·  " + item.getEmail());
                        }
                    }
                });

        refreshReferenceData();
        reloadTable();
    }

    public void refreshData() {
        refreshReferenceData();
        reloadTable();
    }

    private void refreshReferenceData() {
        guestCombo.setItems(FXCollections.observableArrayList(guests.findAllOrderByName()));
        reloadSessionOptions();
        if (!guestCombo.getItems().isEmpty()) {
            guestCombo.getSelectionModel().selectFirst();
        }
    }

    private void reloadSessionOptions() {
        SlotPickOption sel = sessionCombo.getSelectionModel().getSelectedItem();
        sessionCombo.getItems().setAll(buildSessionOptions());
        if (!sessionCombo.getItems().isEmpty()) {
            if (sel != null) {
                sessionCombo
                        .getItems()
                        .stream()
                        .filter(o -> o.getSlotId() == sel.getSlotId())
                        .findFirst()
                        .ifPresentOrElse(sessionCombo.getSelectionModel()::select, () -> sessionCombo.getSelectionModel().selectFirst());
            } else {
                sessionCombo.getSelectionModel().selectFirst();
            }
        }
        updateSpinnerMax(sessionCombo.getSelectionModel().getSelectedItem());
    }

    private ObservableList<SlotPickOption> buildSessionOptions() {
        ObservableList<SlotPickOption> list = FXCollections.observableArrayList();
        for (QuestRoom p : programs.findAllActive()) {
            for (GameSlot ts : sessionsRepo.findByProgramId(p.getId())) {
                if (!"SCHEDULED".equalsIgnoreCase(ts.getStatus())) {
                    continue;
                }
                int free = bookingService.freePlaces(ts.getId());
                list.add(
                        SlotPickOption.builder()
                                .slotId(ts.getId())
                                .roomTitle(p.getTitle())
                                .startTime(ts.getStartTime())
                                .capacity(ts.getCapacity())
                                .freePlaces(free)
                                .build());
            }
        }
        return list;
    }

    private void updateSpinnerMax(SlotPickOption opt) {
        if (opt == null) {
            hintLabel.setText("Немає доступних слотів — додайте їх у розділі «Кімнати й слоти».");
            partySpinner.setDisable(true);
            return;
        }
        partySpinner.setDisable(false);
        int maxParty = Math.max(1, opt.getFreePlaces());
        int cur = partySpinner.getValue();
        partySpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, maxParty, Math.min(cur, maxParty)));
        hintLabel.setText("Максимум гравців для нового бронювання: " + maxParty + " (місткість слоту " + opt.getCapacity() + ").");
    }

    private void reloadTable() {
        rows.setAll(bookings.findPage("", "Всі", "time", true, 0, 400));
    }

    @FXML
    private void handleBook() {
        ClientProfile g = guestCombo.getSelectionModel().getSelectedItem();
        SlotPickOption opt = sessionCombo.getSelectionModel().getSelectedItem();
        if (g == null) {
            alert(Alert.AlertType.WARNING, "Додайте хоча б одного клієнта у відповідному розділі.");
            return;
        }
        if (opt == null) {
            alert(Alert.AlertType.WARNING, "Немає слоту для бронювання.");
            return;
        }
        int party = partySpinner.getValue();
        try {
            bookingService.bookForGuest(opt.getSlotId(), g.getId(), party);
            alert(Alert.AlertType.INFORMATION, "Бронювання створено.");
            reloadSessionOptions();
            reloadTable();
        } catch (Exception ex) {
            alert(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        BookingListRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            alert(Alert.AlertType.WARNING, "Оберіть бронювання в таблиці.");
            return;
        }
        if ("CANCELLED".equalsIgnoreCase(row.getBookingStatus())) {
            return;
        }
        Alert c = new Alert(Alert.AlertType.CONFIRMATION);
        c.setContentText("Скасувати бронювання #" + row.getBookingId() + "?");
        Optional<ButtonType> r = c.showAndWait();
        if (r.isPresent() && r.get() == ButtonType.OK) {
            try {
                playService.cancelBooking(row.getBookingId());
                reloadSessionOptions();
                reloadTable();
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        }
    }

    @FXML
    private void handleVisit() {
        BookingListRow row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            alert(Alert.AlertType.WARNING, "Оберіть бронювання.");
            return;
        }
        int maxParty = row.getPartySize();

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Фіксація проходження");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(12));

        CheckBox noShow = new CheckBox("No-show (ніхто не прийшов)");
        Spinner<Integer> attended =
                new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, maxParty, maxParty));
        Spinner<Integer> minutes =
                new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 180, 45));
        Spinner<Integer> seconds =
                new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 59, 0));
        TextArea notes = new TextArea();
        notes.setPromptText("Нотатки (відгуки, особливості проходження)…");
        notes.setPrefRowCount(3);

        HintStack hintStack = new HintStack();
        ObservableList<String> hintItems = FXCollections.observableArrayList();
        ListView<String> hintList = new ListView<>(hintItems);
        hintList.setPrefHeight(100);
        TextField hintInput = new TextField();
        hintInput.setPromptText("Текст підказки для push у Stack…");
        Button pushHint = new Button("Push");
        Button popHint = new Button("Pop");
        Label stackInfo = new Label("Стек підказок: 0");

        Runnable refreshHintList = () -> {
            hintItems.setAll(hintStack.toListTopFirst());
            stackInfo.setText("Стек підказок: " + hintStack.size() + " (вершина — перший рядок)");
        };

        pushHint.setOnAction(e -> {
            try {
                hintStack.push(hintInput.getText());
                hintInput.clear();
                refreshHintList.run();
            } catch (Exception ex) {
                alert(Alert.AlertType.WARNING, ex.getMessage());
            }
        });
        popHint.setOnAction(e -> {
            hintStack.pop().ifPresentOrElse(
                    h -> {
                        refreshHintList.run();
                        hintInput.setText(h);
                    },
                    () -> alert(Alert.AlertType.INFORMATION, "Стек підказок порожній."));
        });

        grid.addRow(0, noShow);
        grid.addRow(1, new Label("Час проходження:"), new HBox(8, new Label("хв:"), minutes, new Label("с:"), seconds));
        grid.addRow(2, new Label("Присутніх:"), attended);
        grid.addRow(3, new Label("Підказки (Stack):"), hintInput);
        grid.add(new HBox(8, pushHint, popHint, stackInfo), 1, 4);
        grid.add(hintList, 1, 5);
        grid.addRow(6, new Label("Нотатки:"), notes);

        noShow.selectedProperty().addListener((obs, o, n) -> {
            attended.setDisable(Boolean.TRUE.equals(n));
            minutes.setDisable(Boolean.TRUE.equals(n));
            seconds.setDisable(Boolean.TRUE.equals(n));
            hintInput.setDisable(Boolean.TRUE.equals(n));
            pushHint.setDisable(Boolean.TRUE.equals(n));
            popHint.setDisable(Boolean.TRUE.equals(n));
        });

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> res = dialog.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                int totalSeconds = minutes.getValue() * 60 + seconds.getValue();
                playService.recordPlay(
                        row.getBookingId(),
                        attended.getValue(),
                        notes.getText(),
                        noShow.isSelected(),
                        noShow.isSelected() ? null : totalSeconds,
                        hintStack);
                reloadTable();
            } catch (Exception ex) {
                alert(Alert.AlertType.ERROR, ex.getMessage());
            }
        }
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
