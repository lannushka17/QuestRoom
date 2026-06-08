package com.sab.questrooms.controller;

import com.sab.questrooms.persistence.contract.PlayRecordRepository;
import com.sab.questrooms.persistence.contract.QuestRoomRepository;
import com.sab.questrooms.persistence.dto.PlayRankingRow;
import com.sab.questrooms.persistence.entity.QuestRoom;
import com.sab.questrooms.persistence.implementation.GameSlotRepositoryImpl;
import com.sab.questrooms.persistence.implementation.PlayRecordRepositoryImpl;
import com.sab.questrooms.persistence.implementation.QuestRoomRepositoryImpl;
import com.sab.questrooms.service.BookingService;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import javafx.stage.Window;

/** Контролер модуля звітності: рейтинг команд, підказки (Stack), завантаженість кімнат. */
public class ReportController implements Initializable {

    private static final String REPORT_RANKING = "Рейтинг команд за часом проходження";
    private static final String REPORT_HINTS = "Статистика підказок (Stack)";
    private static final String REPORT_OCCUPANCY = "Завантаженість квест-кімнат";

    @FXML
    private ComboBox<String> reportTypeCombo;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private DatePicker endDatePicker;

    @FXML
    private Button exportButton;

    @FXML
    private TableView<ObservableList<String>> reportTable;

    @FXML
    private Label summaryLabel;

    private final PlayRecordRepository playRecords = new PlayRecordRepositoryImpl();
    private final QuestRoomRepository rooms = new QuestRoomRepositoryImpl();
    private final GameSlotRepositoryImpl slots = new GameSlotRepositoryImpl();
    private final BookingService bookingService = new BookingService();

    private final List<String> currentHeaders = new ArrayList<>();
    private final ObservableList<ObservableList<String>> currentRows = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        reportTypeCombo.getItems().setAll(REPORT_RANKING, REPORT_HINTS, REPORT_OCCUPANCY);
        reportTypeCombo.setValue(REPORT_RANKING);

        var today = java.time.LocalDate.now();
        endDatePicker.setValue(today.plusMonths(1));
        startDatePicker.setValue(today.minusMonths(1));

        reportTable.setItems(currentRows);
        exportButton.setDisable(true);
    }

    public void refreshData() {
        handleGenerate();
    }

    @FXML
    private void handleGenerate() {
        String type = reportTypeCombo.getValue();
        switch (type) {
            case REPORT_RANKING -> teamRankingReport();
            case REPORT_HINTS -> hintsStackReport();
            case REPORT_OCCUPANCY -> roomOccupancyReport();
            default -> {
            }
        }
        exportButton.setDisable(currentRows.isEmpty());
    }

    @FXML
    private void handleExportCsv() {
        if (currentRows.isEmpty()) {
            alert(Alert.AlertType.WARNING, "Спочатку сформуйте звіт.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Зберегти звіт у CSV");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"));
        chooser.setInitialFileName(defaultFileName());
        Window owner = reportTable.getScene() != null ? reportTable.getScene().getWindow() : null;
        File target = chooser.showSaveDialog(owner);
        if (target == null) {
            return;
        }
        try (PrintWriter pw = new PrintWriter(target, StandardCharsets.UTF_8)) {
            pw.write('\ufeff');
            pw.println(joinCsv(currentHeaders));
            for (ObservableList<String> row : currentRows) {
                pw.println(joinCsv(row));
            }
            alert(Alert.AlertType.INFORMATION, "CSV збережено: " + target.getAbsolutePath());
        } catch (IOException ex) {
            alert(Alert.AlertType.ERROR, "Не вдалося зберегти файл: " + ex.getMessage());
        }
    }

    private void teamRankingReport() {
        List<PlayRankingRow> ranking = playRecords.findRankingRows();
        List<List<String>> result = new ArrayList<>();
        int place = 1;
        for (PlayRankingRow row : ranking) {
            result.add(List.of(
                    String.valueOf(place++),
                    row.getTeamName(),
                    row.getRoomTitle(),
                    formatSeconds(row.getCompletionTimeSeconds()),
                    String.valueOf(row.getPartySize()),
                    String.valueOf(row.getHintsCount()),
                    row.getSlotStart()));
        }

        setReportData(
                List.of("Місце", "Команда", "Квест", "Час", "Гравців", "Підказок", "Слот"),
                result);
        if (ranking.isEmpty()) {
            summaryLabel.setText("Немає завершених проходжень з зафіксованим часом");
        } else {
            int best = ranking.get(0).getCompletionTimeSeconds();
            summaryLabel.setText(String.format(
                    "Команд у рейтингу: %d · Найкращий час: %s", ranking.size(), formatSeconds(best)));
        }
    }

    private void hintsStackReport() {
        List<PlayRankingRow> rows = playRecords.findRankingRows();
        Map<String, List<Integer>> hintsByRoom = new HashMap<>();
        int totalHints = 0;
        int sessionsWithHints = 0;

        for (PlayRankingRow row : rows) {
            int count = row.getHintsCount();
            hintsByRoom.computeIfAbsent(row.getRoomTitle(), k -> new ArrayList<>()).add(count);
            totalHints += count;
            if (count > 0) {
                sessionsWithHints++;
            }
        }

        List<List<String>> result = new ArrayList<>();
        for (String room : hintsByRoom.keySet().stream().sorted().toList()) {
            List<Integer> counts = hintsByRoom.get(room);
            double avg = counts.stream().mapToInt(Integer::intValue).average().orElse(0);
            int max = counts.stream().mapToInt(Integer::intValue).max().orElse(0);
            int sum = counts.stream().mapToInt(Integer::intValue).sum();
            result.add(List.of(
                    room,
                    String.valueOf(counts.size()),
                    String.format("%.1f", avg),
                    String.valueOf(max),
                    String.valueOf(sum)));
        }

        setReportData(
                List.of("Квест-кімната", "Сесій", "Сер. підказок", "Макс. підказок", "Усього підказок"),
                result);
        summaryLabel.setText(String.format(
                "Сесій з підказками: %d · Усього видано підказок (Stack): %d", sessionsWithHints, totalHints));
    }

    private void roomOccupancyReport() {
        List<List<String>> result = new ArrayList<>();
        int totalSlots = 0;
        int totalBooked = 0;

        for (QuestRoom room : rooms.findAllActive()) {
            var roomSlots = slots.findByProgramId(room.getId());
            int scheduled = 0;
            int bookedPlaces = 0;
            int capacitySum = 0;
            for (var slot : roomSlots) {
                if (!"SCHEDULED".equalsIgnoreCase(slot.getStatus())) {
                    continue;
                }
                scheduled++;
                capacitySum += slot.getCapacity();
                int free = bookingService.freePlaces(slot.getId());
                bookedPlaces += slot.getCapacity() - free;
            }
            totalSlots += scheduled;
            totalBooked += bookedPlaces;
            double load = capacitySum == 0 ? 0 : bookedPlaces * 100.0 / capacitySum;
            result.add(List.of(
                    room.getTitle(),
                    String.valueOf(scheduled),
                    String.valueOf(capacitySum),
                    String.valueOf(bookedPlaces),
                    String.format("%.1f%%", load)));
        }
        result.sort(Comparator.comparing(r -> r.get(0)));

        setReportData(
                List.of("Квест", "Слотів", "Місткість", "Заброньовано місць", "Завантаженість"),
                result);
        summaryLabel.setText(String.format("Активних слотів: %d · Заброньовано місць: %d", totalSlots, totalBooked));
    }

    private String formatSeconds(int seconds) {
        int m = seconds / 60;
        int s = seconds % 60;
        return String.format("%d:%02d", m, s);
    }

    private void setReportData(List<String> headers, List<List<String>> rows) {
        currentHeaders.clear();
        currentHeaders.addAll(headers);
        reportTable.getColumns().clear();
        for (int i = 0; i < headers.size(); i++) {
            final int columnIndex = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(headers.get(i));
            col.setCellValueFactory(cell -> {
                ObservableList<String> values = cell.getValue();
                return new ReadOnlyStringWrapper(columnIndex < values.size() ? values.get(columnIndex) : "");
            });
            col.setSortable(false);
            reportTable.getColumns().add(col);
        }
        currentRows.clear();
        for (List<String> row : rows) {
            currentRows.add(FXCollections.observableArrayList(row));
        }
    }

    private String defaultFileName() {
        String type = reportTypeCombo.getValue() == null ? "report" : reportTypeCombo.getValue();
        String sanitized = type.toLowerCase().replace(' ', '-').replaceAll("[^a-z0-9а-яіїєґ\\-]", "");
        return sanitized + ".csv";
    }

    private String joinCsv(List<String> values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCsv(values.get(i)));
        }
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }

    private void alert(Alert.AlertType type, String message) {
        Alert a = new Alert(type);
        a.setHeaderText(null);
        a.setContentText(message);
        a.showAndWait();
    }
}
