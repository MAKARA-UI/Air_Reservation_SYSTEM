package gen.group_assignment.controller;

import gen.group_assignment.dao.FareDAO;
import gen.group_assignment.model.Fare;
import gen.group_assignment.util.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FareController implements Initializable {

    @FXML private TextField fareIdField;
    @FXML private TextField routeCodeField;
    @FXML private TextField sourcePlaceField;
    @FXML private TextField viaField;
    @FXML private TextField destinationPlaceField;
    @FXML private DatePicker departureDateField;
    @FXML private TextField departureTimeField;
    @FXML private Label arrivalDateLabel;
    @FXML private Label arrivalTimeLabel;
    @FXML private ComboBox<String> flightCodeField;
    @FXML private ComboBox<String> classCodeField;
    @FXML private TextField fareAmountField;

    @FXML private Button addButton;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;

    @FXML private TableView<Fare> fareTable;
    @FXML private TableColumn<Fare, Integer> idCol;
    @FXML private TableColumn<Fare, String> routeCol;
    @FXML private TableColumn<Fare, String> sourceCol;
    @FXML private TableColumn<Fare, String> viaCol;
    @FXML private TableColumn<Fare, String> destinationCol;
    @FXML private TableColumn<Fare, LocalDateTime> departureCol;
    @FXML private TableColumn<Fare, LocalDateTime> arrivalCol;
    @FXML private TableColumn<Fare, String> flightCol;
    @FXML private TableColumn<Fare, String> classCol;
    @FXML private TableColumn<Fare, BigDecimal> fareCol;

    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private TextField searchField;
    @FXML private Pagination pagination;

    private FareDAO fareDAO;
    private ObservableList<Fare> fareList;
    private FilteredList<Fare> filteredData;
    private SortedList<Fare> sortedData;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        fareDAO = new FareDAO();

        // Ensure buttons are enabled initially
        addButton.setDisable(false);
        updateButton.setDisable(true);
        deleteButton.setDisable(true);

        initializeComboBoxes();
        initializeTableColumns();
        setupTableSelection();
        setupVisualEffects();
        setupTimeListeners();
        testDatabaseConnection();

        // Load data after connection test
        loadFlightCodes();
        loadFareData();
    }

    private void initializeComboBoxes() {
        // Initialize class code options
        classCodeField.setItems(FXCollections.observableArrayList("ECO", "EXE", "BUS", "FIRST"));
        classCodeField.setPromptText("Select class");

        flightCodeField.setPromptText("Select flight");
    }

    private void setupTimeListeners() {
        departureDateField.valueProperty().addListener((obs, oldVal, newVal) -> calculateArrivalTime());
        departureTimeField.textProperty().addListener((obs, oldVal, newVal) -> calculateArrivalTime());
    }

    private void calculateArrivalTime() {
        Platform.runLater(() -> {
            arrivalDateLabel.setText("");
            arrivalTimeLabel.setText("");
        });

        if (departureDateField.getValue() == null) return;
        String t = departureTimeField.getText();
        if (t == null || t.trim().isEmpty()) return;

        try {
            LocalDate departureDate = departureDateField.getValue();
            LocalTime departureTime = LocalTime.parse(t.trim(), timeFormatter);
            LocalDateTime departureDateTime = LocalDateTime.of(departureDate, departureTime);
            LocalDateTime arrivalDateTime = calculateArrivalBasedOnDestination(departureDateTime);

            Platform.runLater(() -> {
                arrivalDateLabel.setText(arrivalDateTime.toLocalDate().toString());
                arrivalTimeLabel.setText(arrivalDateTime.toLocalTime().format(timeFormatter));
            });
        } catch (DateTimeParseException ex) {
            Platform.runLater(() -> {
                arrivalDateLabel.setText("Invalid time");
                arrivalTimeLabel.setText("format");
            });
        }
    }

    private LocalDateTime calculateArrivalBasedOnDestination(LocalDateTime departure) {
        String destination = destinationPlaceField.getText();
        int hoursToAdd = 2; // default

        if (destination != null && !destination.trim().isEmpty()) {
            String d = destination.toLowerCase();
            if (d.contains("london") || d.contains("new york") || d.contains("tokyo") || d.contains("dubai")) {
                hoursToAdd = 8;
            } else if (d.contains("mumbai") || d.contains("delhi") || d.contains("bangalore") || d.contains("chennai")) {
                hoursToAdd = 4;
            }
        }

        return departure.plusHours(hoursToAdd);
    }

    private void loadFlightCodes() {
        executor.execute(() -> {
            try {
                List<String> flightCodes = fareDAO.getAllFlightCodes();
                if (flightCodes == null) flightCodes = List.of();

                List<String> finalFlightCodes = flightCodes;
                Platform.runLater(() -> flightCodeField.setItems(FXCollections.observableArrayList(finalFlightCodes)));
            } catch (Exception e) {
                System.err.println("Error loading flight codes: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    private void initializeTableColumns() {
        idCol.setCellValueFactory(new PropertyValueFactory<>("fareId"));
        routeCol.setCellValueFactory(new PropertyValueFactory<>("routeCode"));
        sourceCol.setCellValueFactory(new PropertyValueFactory<>("sourcePlace"));
        viaCol.setCellValueFactory(new PropertyValueFactory<>("via"));
        destinationCol.setCellValueFactory(new PropertyValueFactory<>("destinationPlace"));
        departureCol.setCellValueFactory(new PropertyValueFactory<>("departureTime"));
        arrivalCol.setCellValueFactory(new PropertyValueFactory<>("arrivalTime"));
        flightCol.setCellValueFactory(new PropertyValueFactory<>("flightCode"));
        classCol.setCellValueFactory(new PropertyValueFactory<>("classCode"));
        fareCol.setCellValueFactory(new PropertyValueFactory<>("fareAmount"));

        // Optional: format widths (keeps your original preferences)
        idCol.setPrefWidth(60);
        routeCol.setPrefWidth(100);
        sourceCol.setPrefWidth(100);
        viaCol.setPrefWidth(80);
        destinationCol.setPrefWidth(100);
        departureCol.setPrefWidth(120);
        arrivalCol.setPrefWidth(120);
        flightCol.setPrefWidth(80);
        classCol.setPrefWidth(60);
        fareCol.setPrefWidth(80);

        // For departure/arrival display formatting, you may add cell factories if needed later
    }

    private void loadFareData() {
        showProgress(true);
        statusLabel.setText("Loading fare data...");

        executor.execute(() -> {
            try {
                fareList = FXCollections.observableArrayList(fareDAO.getAllFares());
                filteredData = new FilteredList<>(fareList, p -> true);
                sortedData = new SortedList<>(filteredData);
                sortedData.comparatorProperty().bind(fareTable.comparatorProperty());

                Platform.runLater(() -> {
                    fareTable.setItems(sortedData);
                    showProgress(false);
                    statusLabel.setText(fareList.isEmpty() ? "No fares found" : "Loaded " + fareList.size() + " fares");
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to load fare data: " + e.getMessage());
                    statusLabel.setText("Error loading data");
                });
                e.printStackTrace();
            }
        });
    }

    private void setupTableSelection() {
        fareTable.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                populateForm(newV);
                updateButton.setDisable(false);
                deleteButton.setDisable(false);
                addButton.setDisable(true);
            } else {
                clearForm();
            }
        });
    }

    private void populateForm(Fare fare) {
        fareIdField.setText(String.valueOf(fare.getFareId()));
        routeCodeField.setText(fare.getRouteCode());
        sourcePlaceField.setText(fare.getSourcePlace());
        viaField.setText(fare.getVia());
        destinationPlaceField.setText(fare.getDestinationPlace());

        if (fare.getDepartureTime() != null) {
            departureDateField.setValue(fare.getDepartureTime().toLocalDate());
            departureTimeField.setText(fare.getDepartureTime().toLocalTime().format(timeFormatter));
        } else {
            departureDateField.setValue(null);
            departureTimeField.setText("");
        }

        if (fare.getArrivalTime() != null) {
            arrivalDateLabel.setText(fare.getArrivalTime().toLocalDate().toString());
            arrivalTimeLabel.setText(fare.getArrivalTime().toLocalTime().format(timeFormatter));
        } else {
            arrivalDateLabel.setText("");
            arrivalTimeLabel.setText("");
        }

        flightCodeField.setValue(fare.getFlightCode());
        classCodeField.setValue(fare.getClassCode());
        fareAmountField.setText(fare.getFareAmount() == null ? "" : fare.getFareAmount().toPlainString());
    }

    @FXML
    private void handleAddFare() {
        // Quick guard to prevent accidental double clicks
        addButton.setDisable(true);
        try {
            if (!validateForm()) {
                addButton.setDisable(false);
                return;
            }
        } catch (Exception ex) {
            addButton.setDisable(false);
            showAlert("Validation Error", "Validation failed: " + ex.getMessage());
            return;
        }

        showProgress(true);
        statusLabel.setText("Adding new fare...");

        executor.execute(() -> {
            try {
                Fare fare = createFareFromForm();
                final String routeToCheck = fare.getRouteCode();

                // Check uniqueness (runs in background)
                boolean exists = fareDAO.routeCodeExists(routeToCheck);

                if (exists) {
                    Platform.runLater(() -> {
                        showProgress(false);
                        showAlert("Error", "Route code already exists! Please use a different code.");
                        statusLabel.setText("Route code already exists");
                        addButton.setDisable(false);
                    });
                    return;
                }

                boolean success = fareDAO.insertFare(fare);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Fare added successfully!");
                        loadFareData();
                        clearForm();
                        statusLabel.setText("Fare added successfully");
                    } else {
                        showAlert("Error", "Failed to add fare (database returned false).");
                        statusLabel.setText("Failed to add fare");
                    }
                    addButton.setDisable(false);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to add fare: " + e.getMessage());
                    statusLabel.setText("Error adding fare");
                    addButton.setDisable(false);
                });
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleUpdateFare() {
        if (fareIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a fare to update first.");
            return;
        }
        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Updating fare...");
        executor.execute(() -> {
            try {
                Fare fare = createFareFromForm();
                fare.setFareId(Integer.parseInt(fareIdField.getText()));
                boolean success = fareDAO.updateFare(fare);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Fare updated successfully!");
                        loadFareData();
                        clearForm();
                        statusLabel.setText("Fare updated successfully");
                    } else {
                        showAlert("Error", "Failed to update fare");
                        statusLabel.setText("Failed to update fare");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to update fare: " + e.getMessage());
                    statusLabel.setText("Error updating fare");
                });
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleDeleteFare() {
        if (fareIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a fare to delete first.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Fare");
        alert.setContentText("Are you sure you want to delete fare ID: " + fareIdField.getText() + "?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) deleteFare();
        });
    }

    private void deleteFare() {
        showProgress(true);
        statusLabel.setText("Deleting fare...");
        executor.execute(() -> {
            try {
                int fareId = Integer.parseInt(fareIdField.getText());
                boolean success = fareDAO.deleteFare(fareId);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Fare deleted successfully!");
                        loadFareData();
                        clearForm();
                        statusLabel.setText("Fare deleted successfully");
                    } else {
                        showAlert("Error", "Failed to delete fare");
                        statusLabel.setText("Failed to delete fare");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to delete fare: " + e.getMessage());
                    statusLabel.setText("Error deleting fare");
                });
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleClearForm() {
        clearForm();
        statusLabel.setText("Form cleared");
    }

    @FXML
    private void handleSearch() {
        String searchText = searchField.getText().trim();
        if (searchText.isEmpty()) {
            showAlert("Search Error", "Please enter something to search for.");
            searchField.requestFocus();
            return;
        }

        if (filteredData != null) {
            String lower = searchText.toLowerCase();
            filteredData.setPredicate(f -> {
                if (f == null) return false;
                return (f.getRouteCode() != null && f.getRouteCode().toLowerCase().contains(lower))
                        || (f.getSourcePlace() != null && f.getSourcePlace().toLowerCase().contains(lower))
                        || (f.getDestinationPlace() != null && f.getDestinationPlace().toLowerCase().contains(lower))
                        || (f.getFlightCode() != null && f.getFlightCode().toLowerCase().contains(lower))
                        || (f.getClassCode() != null && f.getClassCode().toLowerCase().contains(lower));
            });

            int results = filteredData.size();
            if (results == 0) {
                statusLabel.setText("No fares found for: '" + searchText + "'");
                showAlert("No Results", "No fares found matching your search: '" + searchText + "'");
            } else {
                statusLabel.setText("Found " + results + " fares for: '" + searchText + "'");
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadFareData();
        loadFlightCodes();
        searchField.clear();
        statusLabel.setText("Data refreshed");
    }

    @FXML
    private void handleExit() {
        executor.shutdown();
        Platform.exit();
    }

    private Fare createFareFromForm() {
        Fare fare = new Fare();

        fare.setRouteCode(routeCodeField.getText() == null ? "" : routeCodeField.getText().trim().toUpperCase());
        fare.setSourcePlace(sourcePlaceField.getText() == null ? "" : sourcePlaceField.getText().trim());
        fare.setVia(viaField.getText() == null ? "" : viaField.getText().trim());
        fare.setDestinationPlace(destinationPlaceField.getText() == null ? "" : destinationPlaceField.getText().trim());

        // departure
        if (departureDateField.getValue() != null && departureTimeField.getText() != null && !departureTimeField.getText().trim().isEmpty()) {
            try {
                LocalDate d = departureDateField.getValue();
                LocalTime t = LocalTime.parse(departureTimeField.getText().trim(), timeFormatter);
                LocalDateTime departureDateTime = LocalDateTime.of(d, t);
                fare.setDepartureTime(departureDateTime);
                fare.setArrivalTime(calculateArrivalBasedOnDestination(departureDateTime));
            } catch (DateTimeParseException ex) {
                // caller should have validated; fallback to now + 1/3 hours
                fare.setDepartureTime(LocalDateTime.now().plusHours(1));
                fare.setArrivalTime(LocalDateTime.now().plusHours(3));
            }
        } else {
            fare.setDepartureTime(LocalDateTime.now().plusHours(1));
            fare.setArrivalTime(LocalDateTime.now().plusHours(3));
        }

        fare.setFlightCode(flightCodeField.getValue());
        fare.setClassCode(classCodeField.getValue());

        try {
            fare.setFareAmount(new BigDecimal(fareAmountField.getText().trim()));
        } catch (Exception e) {
            fare.setFareAmount(BigDecimal.ZERO);
        }

        return fare;
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        if (routeCodeField.getText() == null || routeCodeField.getText().trim().isEmpty()) {
            errors.append("• Route code is required\n");
        }
        if (sourcePlaceField.getText() == null || sourcePlaceField.getText().trim().isEmpty()) {
            errors.append("• Source place is required\n");
        }
        if (destinationPlaceField.getText() == null || destinationPlaceField.getText().trim().isEmpty()) {
            errors.append("• Destination place is required\n");
        }
        if (departureDateField.getValue() == null) {
            errors.append("• Departure date is required\n");
        }
        if (departureTimeField.getText() == null || departureTimeField.getText().trim().isEmpty()) {
            errors.append("• Departure time is required\n");
        } else {
            try {
                LocalTime.parse(departureTimeField.getText().trim(), timeFormatter);
            } catch (DateTimeParseException e) {
                errors.append("• Departure time must be in HH:mm format\n");
            }
        }
        if (flightCodeField.getValue() == null || flightCodeField.getValue().trim().isEmpty()) {
            errors.append("• Flight code is required\n");
        }
        if (classCodeField.getValue() == null || classCodeField.getValue().trim().isEmpty()) {
            errors.append("• Class code is required\n");
        }

        // Validate fare amount
        if (fareAmountField.getText() == null || fareAmountField.getText().trim().isEmpty()) {
            errors.append("• Fare amount is required\n");
        } else {
            try {
                BigDecimal fareAmount = new BigDecimal(fareAmountField.getText().trim());
                if (fareAmount.compareTo(BigDecimal.ZERO) <= 0) {
                    errors.append("• Fare amount must be greater than zero\n");
                }
            } catch (NumberFormatException e) {
                errors.append("• Fare amount must be a valid number\n");
            }
        }

        if (errors.length() > 0) {
            showAlert("Validation Error", "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }
        return true;
    }

    private void clearForm() {
        fareIdField.clear();
        routeCodeField.clear();
        sourcePlaceField.clear();
        viaField.clear();
        destinationPlaceField.clear();
        departureDateField.setValue(null);
        departureTimeField.clear();
        arrivalDateLabel.setText("");
        arrivalTimeLabel.setText("");
        flightCodeField.setValue(null);
        classCodeField.setValue(null);
        fareAmountField.clear();

        fareTable.getSelectionModel().clearSelection();
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
        addButton.setDisable(false);
    }

    private void showProgress(boolean show) {
        Platform.runLater(() -> {
            progressIndicator.setVisible(show);
            progressBar.setVisible(show);
            if (show) {
                progressIndicator.setProgress(-1);
                progressBar.setProgress(-1);
            } else {
                progressIndicator.setProgress(0);
                progressBar.setProgress(0);
            }
        });
    }

    private void setupVisualEffects() {
        FadeTransition fade = new FadeTransition(Duration.seconds(1.5), addButton);
        fade.setFromValue(1.0);
        fade.setToValue(0.3);
        fade.setCycleCount(FadeTransition.INDEFINITE);
        fade.setAutoReverse(true);
        fade.play();
    }

    private void testDatabaseConnection() {
        executor.execute(() -> {
            try {
                boolean isConnected = DatabaseConnection.testConnection();
                Platform.runLater(() -> {
                    if (isConnected) {
                        connectionStatus.setText("Database: Connected ✓");
                        connectionStatus.setStyle("-fx-text-fill: #27ae60;");
                    } else {
                        connectionStatus.setText("Database: Error ✗");
                        connectionStatus.setStyle("-fx-text-fill: #e74c3c;");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    connectionStatus.setText("Database: Error ✗");
                    connectionStatus.setStyle("-fx-text-fill: #e74c3c;");
                });
            }
        });
    }

    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}
