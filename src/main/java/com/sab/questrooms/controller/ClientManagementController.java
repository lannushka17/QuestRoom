package com.sab.questrooms.controller;

import com.sab.questrooms.persistence.entity.ClientProfile;
import com.sab.questrooms.persistence.implementation.ClientProfileRepositoryImpl;
import java.net.URL;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

/** Облік відвідувачів (аналог модуля «Клієнти» у практиці AdAgency). */
public class ClientManagementController implements Initializable {

    @FXML
    private TableView<ClientProfile> table;

    @FXML
    private TableColumn<ClientProfile, Integer> idCol;

    @FXML
    private TableColumn<ClientProfile, String> nameCol;

    @FXML
    private TableColumn<ClientProfile, String> phoneCol;

    @FXML
    private TableColumn<ClientProfile, String> emailCol;

    @FXML
    private TextField nameField;

    @FXML
    private TextField phoneField;

    @FXML
    private TextField emailField;

    private final ClientProfileRepositoryImpl guests = new ClientProfileRepositoryImpl();
    private final ObservableList<ClientProfile> rows = FXCollections.observableArrayList();
    private ClientProfile selected;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        phoneCol.setCellValueFactory(new PropertyValueFactory<>("phone"));
        emailCol.setCellValueFactory(new PropertyValueFactory<>("email"));
        table.setItems(rows);

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (obs, o, n) -> {
                            selected = n;
                            if (n != null) {
                                nameField.setText(n.getName());
                                phoneField.setText(n.getPhone());
                                emailField.setText(n.getEmail());
                            } else {
                                clearFields();
                            }
                        });

        refreshData();
    }

    public void refreshData() {
        rows.setAll(guests.findAllOrderByName());
    }

    @FXML
    private void handleSave() {
        if (!validate()) {
            return;
        }
        ClientProfile g =
                ClientProfile.builder()
                        .id(0)
                        .name(textOf(nameField))
                        .phone(textOf(phoneField))
                        .email(textOf(emailField))
                        .build();
        guests.save(g);
        alert(Alert.AlertType.INFORMATION, "Клієнта збережено.");
        refreshData();
        clearFields();
        table.getSelectionModel().clearSelection();
    }

    @FXML
    private void handleUpdate() {
        if (selected == null) {
            alert(Alert.AlertType.WARNING, "Оберіть клієнта в таблиці.");
            return;
        }
        if (!validate()) {
            return;
        }
        ClientProfile g =
                ClientProfile.builder()
                        .id(selected.getId())
                        .name(textOf(nameField))
                        .phone(textOf(phoneField))
                        .email(textOf(emailField))
                        .build();
        guests.save(g);
        alert(Alert.AlertType.INFORMATION, "Дані оновлено.");
        refreshData();
        table.getSelectionModel().clearSelection();
        selected = null;
        clearFields();
    }

    @FXML
    private void handleDelete() {
        if (selected == null) {
            alert(Alert.AlertType.WARNING, "Оберіть клієнта для видалення.");
            return;
        }
        int n = guests.countActiveBookingsForGuest(selected.getId());
        if (n > 0) {
            alert(
                    Alert.AlertType.WARNING,
                    "Не можна видалити клієнта з активними бронюваннями (" + n + "). Спочатку скасуйте їх.");
            return;
        }
        Alert c = new Alert(Alert.AlertType.CONFIRMATION);
        c.setContentText("Видалити клієнта #" + selected.getId() + "?");
        Optional<ButtonType> r = c.showAndWait();
        if (r.isPresent() && r.get() == ButtonType.OK) {
            guests.deleteById(selected.getId());
            alert(Alert.AlertType.INFORMATION, "Видалено.");
            refreshData();
            table.getSelectionModel().clearSelection();
            selected = null;
            clearFields();
        }
    }

    @FXML
    private void handleClear() {
        table.getSelectionModel().clearSelection();
        selected = null;
        clearFields();
    }

    private boolean validate() {
        String name = textOf(nameField);
        String phone = textOf(phoneField);
        String email = textOf(emailField);

        if (name.isEmpty()) {
            alert(Alert.AlertType.WARNING, "Вкажіть ім'я або назву групи.");
            return false;
        }
        if (phone.isEmpty()) {
            alert(Alert.AlertType.WARNING, "Вкажіть телефон.");
            return false;
        }
        if (!email.isEmpty() && !isValidEmail(email)) {
            alert(Alert.AlertType.WARNING, "Вкажіть коректний e-mail (наприклад, kliient@mail.ua) або залиште поле порожнім.");
            return false;
        }
        return true;
    }

    private static String textOf(TextField field) {
        if (field == null || field.getText() == null) {
            return "";
        }
        return field.getText().trim();
    }

    private static boolean isValidEmail(String email) {
        return email.matches("^[\\w.+-]+@[\\w.-]+\\.[A-Za-z]{2,}$");
    }

    private void clearFields() {
        nameField.clear();
        phoneField.clear();
        emailField.clear();
    }

    private void alert(Alert.AlertType type, String msg) {
        Alert a = new Alert(type);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
