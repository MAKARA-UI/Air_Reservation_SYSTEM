package gen.group_assignment.controller;

import gen.group_assignment.dao.FlightInformationDAO;
import gen.group_assignment.model.FlightInformation;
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

import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FlightInformationController implements Initializable {

    @FXML private TextField flightCodeField;
    @FXML private TextField flightNameField;
    @FXML private ComboBox<String> classCodeField;
    @FXML private TextField execSeatsField;
    @FXML private TextField ecoSeatsField;

    @FXML private Button addButton;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;

    @FXML private TableView<FlightInformation> flightTable;
    @FXML private TableColumn<FlightInformation, String> codeCol;
    @FXML private TableColumn<FlightInformation, String> nameCol;
    @FXML private TableColumn<FlightInformation, String> classCol;
    @FXML private TableColumn<FlightInformation, Integer> execSeatsCol;
    @FXML private TableColumn<FlightInformation, Integer> ecoSeatsCol;

    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private TextField searchField;
    @FXML private Pagination pagination;

    private FlightInformationDAO flightDAO;
    private ObservableList<FlightInformation> flightList;
    private FilteredList<FlightInformation> filteredData;
    private SortedList<FlightInformation> sortedData;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    // Map to convert between display names and database codes
    private final Map<String, String> classCodeMap = new HashMap<>();
    private final Map<String, String> reverseClassCodeMap = new HashMap<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initializeClassCodeMappings();
        flightDAO = new FlightInformationDAO();
        initializeComboBoxes();
        initializeTableColumns();
        setupTableSelection();
        setupVisualEffects();
        testDatabaseConnection();

        // Load data after connection test
        loadFlightData();
    }

    private void initializeClassCodeMappings() {
        // Map display names to database codes
        classCodeMap.put("Economy", "ECO");
        classCodeMap.put("Executive", "EXE");
        classCodeMap.put("Business", "BUS");
        classCodeMap.put("First Class", "FIRST");

        // Reverse mapping for database codes to display names
        reverseClassCodeMap.put("ECO", "Economy");
        reverseClassCodeMap.put("EXE", "Executive");
        reverseClassCodeMap.put("BUS", "Business");
        reverseClassCodeMap.put("FIRST", "First Class");
    }

    private void initializeComboBoxes() {
        // Initialize class code options with full names
        classCodeField.setItems(FXCollections.observableArrayList(
                "Economy", "Executive", "Business", "First Class"
        ));
    }

    private void initializeTableColumns() {
        codeCol.setCellValueFactory(new PropertyValueFactory<>("flightCode"));
        nameCol.setCellValueFactory(new PropertyValueFactory<>("flightName"));
        classCol.setCellValueFactory(new PropertyValueFactory<>("classCode"));
        execSeatsCol.setCellValueFactory(new PropertyValueFactory<>("totalExecutiveSeats"));
        ecoSeatsCol.setCellValueFactory(new PropertyValueFactory<>("totalEconomicSeats"));

        // Set better column widths
        codeCol.setPrefWidth(100);
        nameCol.setPrefWidth(200);
        classCol.setPrefWidth(120);
        execSeatsCol.setPrefWidth(120);
        ecoSeatsCol.setPrefWidth(120);

        // Format class column to show full names
        classCol.setCellFactory(column -> new TableCell<FlightInformation, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(reverseClassCodeMap.getOrDefault(item, item));
                }
            }
        });
    }

    private void loadFlightData() {
        showProgress(true);
        statusLabel.setText("Loading flight data...");

        executor.execute(() -> {
            try {
                flightList = FXCollections.observableArrayList(flightDAO.getAllFlights());
                filteredData = new FilteredList<>(flightList, p -> true);
                sortedData = new SortedList<>(filteredData);
                sortedData.comparatorProperty().bind(flightTable.comparatorProperty());

                Platform.runLater(() -> {
                    // Set table items
                    flightTable.setItems(sortedData);

                    showProgress(false);
                    if (flightList.isEmpty()) {
                        statusLabel.setText("No flights found in database");
                    } else {
                        statusLabel.setText("Loaded " + flightList.size() + " flights");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to load flight data: " + e.getMessage());
                    statusLabel.setText("Error loading data");
                    e.printStackTrace();
                });
            }
        });
    }

    private void setupTableSelection() {
        flightTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    if (newValue != null) {
                        populateForm(newValue);
                        updateButton.setDisable(false);
                        deleteButton.setDisable(false);
                        addButton.setDisable(true);
                    } else {
                        clearForm();
                        updateButton.setDisable(true);
                        deleteButton.setDisable(true);
                        addButton.setDisable(false);
                    }
                });
    }

    private void populateForm(FlightInformation flight) {
        flightCodeField.setText(flight.getFlightCode());
        flightNameField.setText(flight.getFlightName());

        // Convert database code to display name for ComboBox
        String displayName = reverseClassCodeMap.getOrDefault(flight.getClassCode(), flight.getClassCode());
        classCodeField.setValue(displayName);

        execSeatsField.setText(String.valueOf(flight.getTotalExecutiveSeats()));
        ecoSeatsField.setText(String.valueOf(flight.getTotalEconomicSeats()));
    }

    @FXML
    private void handleAddFlight() {
        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Adding new flight...");

        executor.execute(() -> {
            try {
                FlightInformation flight = createFlightFromForm();

                // Check if flight already exists
                if (flightDAO.flightExists(flight.getFlightCode())) {
                    Platform.runLater(() -> {
                        showProgress(false);
                        showAlert("Error", "Flight with code " + flight.getFlightCode() + " already exists!");
                        statusLabel.setText("Flight already exists");
                    });
                    return;
                }

                boolean success = flightDAO.insertFlight(flight);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Flight added successfully!");
                        loadFlightData();
                        clearForm();
                        statusLabel.setText("Flight added successfully");
                    } else {
                        showAlert("Error", "Failed to add flight");
                        statusLabel.setText("Failed to add flight");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to add flight: " + e.getMessage());
                    statusLabel.setText("Error adding flight");
                    e.printStackTrace();
                });
            }
        });
    }

    @FXML
    private void handleUpdateFlight() {
        if (flightCodeField.getText().isEmpty()) {
            showAlert("Error", "Please select a flight to update first.");
            return;
        }

        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Updating flight...");

        executor.execute(() -> {
            try {
                FlightInformation flight = createFlightFromForm();
                flight.setFlightCode(flightCodeField.getText());

                boolean success = flightDAO.updateFlight(flight);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Flight updated successfully!");
                        loadFlightData();
                        clearForm();
                        statusLabel.setText("Flight updated successfully");
                    } else {
                        showAlert("Error", "Failed to update flight");
                        statusLabel.setText("Failed to update flight");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to update flight: " + e.getMessage());
                    statusLabel.setText("Error updating flight");
                    e.printStackTrace();
                });
            }
        });
    }

    @FXML
    private void handleDeleteFlight() {
        if (flightCodeField.getText().isEmpty()) {
            showAlert("Error", "Please select a flight to delete first.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Flight");
        alert.setContentText("Are you sure you want to delete flight: " + flightCodeField.getText() + "?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                deleteFlight();
            }
        });
    }

    private void deleteFlight() {
        showProgress(true);
        statusLabel.setText("Deleting flight...");

        executor.execute(() -> {
            try {
                String flightCode = flightCodeField.getText();
                boolean success = flightDAO.deleteFlight(flightCode);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Flight deleted successfully!");
                        loadFlightData();
                        clearForm();
                        statusLabel.setText("Flight deleted successfully");
                    } else {
                        showAlert("Error", "Failed to delete flight");
                        statusLabel.setText("Failed to delete flight");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to delete flight: " + e.getMessage());
                    statusLabel.setText("Error deleting flight");
                    e.printStackTrace();
                });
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

        // Check if search field is empty
        if (searchText.isEmpty()) {
            showAlert("Search Error", "Please enter something to search for.");
            searchField.requestFocus();
            return;
        }

        if (filteredData != null) {
            String lowerCaseFilter = searchText.toLowerCase();

            filteredData.setPredicate(flight -> {
                if (flight == null) return false;

                // Check all searchable fields
                boolean matchesCode = flight.getFlightCode() != null &&
                        flight.getFlightCode().toLowerCase().contains(lowerCaseFilter);
                boolean matchesName = flight.getFlightName() != null &&
                        flight.getFlightName().toLowerCase().contains(lowerCaseFilter);

                // Search by both code and display name for class
                String classDisplayName = reverseClassCodeMap.getOrDefault(flight.getClassCode(), flight.getClassCode());
                boolean matchesClass = classDisplayName != null &&
                        classDisplayName.toLowerCase().contains(lowerCaseFilter);

                return matchesCode || matchesName || matchesClass;
            });

            // Update status with search results
            int resultCount = filteredData.size();
            if (resultCount == 0) {
                statusLabel.setText("No flights found for: '" + searchText + "'");
                showAlert("No Results", "No flights found matching your search: '" + searchText + "'");
            } else {
                statusLabel.setText("Found " + resultCount + " flights for: '" + searchText + "'");
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadFlightData();
        searchField.clear();
        statusLabel.setText("Data refreshed");
    }

    @FXML
    private void handleExit() {
        executor.shutdown();
        Platform.exit();
    }

    private FlightInformation createFlightFromForm() {
        FlightInformation flight = new FlightInformation();
        flight.setFlightCode(flightCodeField.getText().trim().toUpperCase());
        flight.setFlightName(flightNameField.getText().trim());

        // Convert display name to database code
        String displayName = classCodeField.getValue();
        String dbCode = classCodeMap.getOrDefault(displayName, displayName);
        flight.setClassCode(dbCode);

        flight.setTotalExecutiveSeats(Integer.parseInt(execSeatsField.getText().trim()));
        flight.setTotalEconomicSeats(Integer.parseInt(ecoSeatsField.getText().trim()));
        return flight;
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        // Validate flight code
        String flightCode = flightCodeField.getText().trim();
        if (flightCode.isEmpty()) {
            errors.append("• Flight code is required\n");
        } else if (flightCode.length() > 10) {
            errors.append("• Flight code must be 10 characters or less\n");
        }

        if (flightNameField.getText() == null || flightNameField.getText().trim().isEmpty()) {
            errors.append("• Flight name is required\n");
        }
        if (classCodeField.getValue() == null) {
            errors.append("• Class code is required\n");
        }

        // Validate numeric fields
        try {
            if (execSeatsField.getText() == null || execSeatsField.getText().trim().isEmpty()) {
                errors.append("• Executive seats is required\n");
            } else {
                int execSeats = Integer.parseInt(execSeatsField.getText().trim());
                if (execSeats < 0) {
                    errors.append("• Executive seats must be a positive number\n");
                }
            }
        } catch (NumberFormatException e) {
            errors.append("• Executive seats must be a valid number\n");
        }

        try {
            if (ecoSeatsField.getText() == null || ecoSeatsField.getText().trim().isEmpty()) {
                errors.append("• Economic seats is required\n");
            } else {
                int ecoSeats = Integer.parseInt(ecoSeatsField.getText().trim());
                if (ecoSeats < 0) {
                    errors.append("• Economic seats must be a positive number\n");
                }
            }
        } catch (NumberFormatException e) {
            errors.append("• Economic seats must be a valid number\n");
        }

        if (errors.length() > 0) {
            showAlert("Validation Error", "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }

        return true;
    }

    private void clearForm() {
        flightCodeField.clear();
        flightNameField.clear();
        classCodeField.setValue(null);
        execSeatsField.clear();
        ecoSeatsField.clear();

        flightTable.getSelectionModel().clearSelection();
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
        // Fade transition for add button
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