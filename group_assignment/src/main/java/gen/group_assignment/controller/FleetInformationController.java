package gen.group_assignment.controller;

import gen.group_assignment.dao.FleetInformationDAO;
import gen.group_assignment.model.FleetInformation;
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
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FleetInformationController implements Initializable {

    @FXML private TextField aircraftIdField;
    @FXML private TextField noAircraftField;
    @FXML private TextField clubPreCapacityField;
    @FXML private TextField ecoCapacityField;
    @FXML private TextField engineTypeField;
    @FXML private TextField cruiseSpeedField;
    @FXML private TextField airLengthField;
    @FXML private TextField wingSpanField;

    @FXML private Button addButton;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;

    @FXML private TableView<FleetInformation> fleetTable;
    @FXML private TableColumn<FleetInformation, Integer> idCol;
    @FXML private TableColumn<FleetInformation, String> noAircraftCol;
    @FXML private TableColumn<FleetInformation, Integer> clubPreCol;
    @FXML private TableColumn<FleetInformation, Integer> ecoCol;
    @FXML private TableColumn<FleetInformation, String> engineCol;
    @FXML private TableColumn<FleetInformation, String> speedCol;
    @FXML private TableColumn<FleetInformation, String> lengthCol;
    @FXML private TableColumn<FleetInformation, String> spanCol;

    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private TextField searchField;
    @FXML private Pagination pagination;

    private FleetInformationDAO fleetDAO;
    private ObservableList<FleetInformation> fleetList;
    private FilteredList<FleetInformation> filteredData;
    private SortedList<FleetInformation> sortedData;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        fleetDAO = new FleetInformationDAO();
        initializeTableColumns();
        setupTableSelection();
        setupVisualEffects();
        testDatabaseConnection();

        // Load data after connection test
        loadFleetData();
    }

    private void initializeTableColumns() {
        idCol.setCellValueFactory(new PropertyValueFactory<>("aircraftId"));
        noAircraftCol.setCellValueFactory(new PropertyValueFactory<>("noAircraft"));
        clubPreCol.setCellValueFactory(new PropertyValueFactory<>("clubPreCapacity"));
        ecoCol.setCellValueFactory(new PropertyValueFactory<>("ecoCapacity"));
        engineCol.setCellValueFactory(new PropertyValueFactory<>("engineType"));
        speedCol.setCellValueFactory(new PropertyValueFactory<>("cruiseSpeed"));
        lengthCol.setCellValueFactory(new PropertyValueFactory<>("airLength"));
        spanCol.setCellValueFactory(new PropertyValueFactory<>("wingSpan"));

        // Set better column widths
        idCol.setPrefWidth(80);
        noAircraftCol.setPrefWidth(120);
        clubPreCol.setPrefWidth(100);
        ecoCol.setPrefWidth(100);
        engineCol.setPrefWidth(120);
        speedCol.setPrefWidth(100);
        lengthCol.setPrefWidth(100);
        spanCol.setPrefWidth(100);
    }

    private void loadFleetData() {
        showProgress(true);
        statusLabel.setText("Loading fleet data...");

        executor.execute(() -> {
            try {
                fleetList = FXCollections.observableArrayList(fleetDAO.getAllFleets());
                filteredData = new FilteredList<>(fleetList, p -> true);
                sortedData = new SortedList<>(filteredData);
                sortedData.comparatorProperty().bind(fleetTable.comparatorProperty());

                Platform.runLater(() -> {
                    // Set table items
                    fleetTable.setItems(sortedData);

                    showProgress(false);
                    if (fleetList.isEmpty()) {
                        statusLabel.setText("No fleet information found in database");
                    } else {
                        statusLabel.setText("Loaded " + fleetList.size() + " fleet records");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to load fleet data: " + e.getMessage());
                    statusLabel.setText("Error loading data");
                    e.printStackTrace();
                });
            }
        });
    }

    private void setupTableSelection() {
        fleetTable.getSelectionModel().selectedItemProperty().addListener(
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

    private void populateForm(FleetInformation fleet) {
        aircraftIdField.setText(String.valueOf(fleet.getAircraftId()));
        noAircraftField.setText(fleet.getNoAircraft());
        clubPreCapacityField.setText(String.valueOf(fleet.getClubPreCapacity()));
        ecoCapacityField.setText(String.valueOf(fleet.getEcoCapacity()));
        engineTypeField.setText(fleet.getEngineType());
        cruiseSpeedField.setText(fleet.getCruiseSpeed());
        airLengthField.setText(fleet.getAirLength());
        wingSpanField.setText(fleet.getWingSpan());
    }

    @FXML
    private void handleAddFleet() {
        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Adding new fleet information...");

        executor.execute(() -> {
            try {
                FleetInformation fleet = createFleetFromForm();
                boolean success = fleetDAO.insertFleet(fleet);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Fleet information added successfully!");
                        loadFleetData();
                        clearForm();
                        statusLabel.setText("Fleet information added successfully");
                    } else {
                        showAlert("Error", "Failed to add fleet information");
                        statusLabel.setText("Failed to add fleet information");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to add fleet information: " + e.getMessage());
                    statusLabel.setText("Error adding fleet information");
                    e.printStackTrace();
                });
            }
        });
    }

    @FXML
    private void handleUpdateFleet() {
        if (aircraftIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a fleet record to update first.");
            return;
        }

        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Updating fleet information...");

        executor.execute(() -> {
            try {
                FleetInformation fleet = createFleetFromForm();
                fleet.setAircraftId(Integer.parseInt(aircraftIdField.getText()));

                boolean success = fleetDAO.updateFleet(fleet);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Fleet information updated successfully!");
                        loadFleetData();
                        clearForm();
                        statusLabel.setText("Fleet information updated successfully");
                    } else {
                        showAlert("Error", "Failed to update fleet information");
                        statusLabel.setText("Failed to update fleet information");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to update fleet information: " + e.getMessage());
                    statusLabel.setText("Error updating fleet information");
                    e.printStackTrace();
                });
            }
        });
    }

    @FXML
    private void handleDeleteFleet() {
        if (aircraftIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a fleet record to delete first.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Fleet Information");
        alert.setContentText("Are you sure you want to delete fleet record ID: " + aircraftIdField.getText() + "?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                deleteFleet();
            }
        });
    }

    private void deleteFleet() {
        showProgress(true);
        statusLabel.setText("Deleting fleet information...");

        executor.execute(() -> {
            try {
                int aircraftId = Integer.parseInt(aircraftIdField.getText());
                boolean success = fleetDAO.deleteFleet(aircraftId);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Fleet information deleted successfully!");
                        loadFleetData();
                        clearForm();
                        statusLabel.setText("Fleet information deleted successfully");
                    } else {
                        showAlert("Error", "Failed to delete fleet information");
                        statusLabel.setText("Failed to delete fleet information");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to delete fleet information: " + e.getMessage());
                    statusLabel.setText("Error deleting fleet information");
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

            filteredData.setPredicate(fleet -> {
                if (fleet == null) return false;

                // Check all searchable fields
                boolean matchesNoAircraft = fleet.getNoAircraft() != null &&
                        fleet.getNoAircraft().toLowerCase().contains(lowerCaseFilter);
                boolean matchesEngineType = fleet.getEngineType() != null &&
                        fleet.getEngineType().toLowerCase().contains(lowerCaseFilter);
                boolean matchesId = String.valueOf(fleet.getAircraftId()).contains(lowerCaseFilter);

                return matchesNoAircraft || matchesEngineType || matchesId;
            });

            // Update status with search results
            int resultCount = filteredData.size();
            if (resultCount == 0) {
                statusLabel.setText("No fleet records found for: '" + searchText + "'");
                showAlert("No Results", "No fleet records found matching your search: '" + searchText + "'");
            } else {
                statusLabel.setText("Found " + resultCount + " fleet records for: '" + searchText + "'");
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadFleetData();
        searchField.clear();
        statusLabel.setText("Data refreshed");
    }

    @FXML
    private void handleExit() {
        executor.shutdown();
        Platform.exit();
    }

    private FleetInformation createFleetFromForm() {
        FleetInformation fleet = new FleetInformation();
        fleet.setNoAircraft(noAircraftField.getText().trim());
        fleet.setClubPreCapacity(Integer.parseInt(clubPreCapacityField.getText().trim()));
        fleet.setEcoCapacity(Integer.parseInt(ecoCapacityField.getText().trim()));
        fleet.setEngineType(engineTypeField.getText().trim());
        fleet.setCruiseSpeed(cruiseSpeedField.getText().trim());
        fleet.setAirLength(airLengthField.getText().trim());
        fleet.setWingSpan(wingSpanField.getText().trim());
        return fleet;
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        if (noAircraftField.getText() == null || noAircraftField.getText().trim().isEmpty()) {
            errors.append("• Aircraft number is required\n");
        }
        if (engineTypeField.getText() == null || engineTypeField.getText().trim().isEmpty()) {
            errors.append("• Engine type is required\n");
        }

        // Validate numeric fields
        try {
            if (clubPreCapacityField.getText() == null || clubPreCapacityField.getText().trim().isEmpty()) {
                errors.append("• Club/Premium capacity is required\n");
            } else {
                int clubPreCapacity = Integer.parseInt(clubPreCapacityField.getText().trim());
                if (clubPreCapacity < 0) {
                    errors.append("• Club/Premium capacity must be a positive number\n");
                }
            }
        } catch (NumberFormatException e) {
            errors.append("• Club/Premium capacity must be a valid number\n");
        }

        try {
            if (ecoCapacityField.getText() == null || ecoCapacityField.getText().trim().isEmpty()) {
                errors.append("• Economy capacity is required\n");
            } else {
                int ecoCapacity = Integer.parseInt(ecoCapacityField.getText().trim());
                if (ecoCapacity < 0) {
                    errors.append("• Economy capacity must be a positive number\n");
                }
            }
        } catch (NumberFormatException e) {
            errors.append("• Economy capacity must be a valid number\n");
        }

        if (cruiseSpeedField.getText() == null || cruiseSpeedField.getText().trim().isEmpty()) {
            errors.append("• Cruise speed is required\n");
        }
        if (airLengthField.getText() == null || airLengthField.getText().trim().isEmpty()) {
            errors.append("• Air length is required\n");
        }
        if (wingSpanField.getText() == null || wingSpanField.getText().trim().isEmpty()) {
            errors.append("• Wing span is required\n");
        }

        if (errors.length() > 0) {
            showAlert("Validation Error", "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }

        return true;
    }

    private void clearForm() {
        aircraftIdField.clear();
        noAircraftField.clear();
        clubPreCapacityField.clear();
        ecoCapacityField.clear();
        engineTypeField.clear();
        cruiseSpeedField.clear();
        airLengthField.clear();
        wingSpanField.clear();

        fleetTable.getSelectionModel().clearSelection();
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