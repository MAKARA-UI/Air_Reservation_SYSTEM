package gen.group_assignment.controller;

import gen.group_assignment.dao.ReservedSeatDAO;
import gen.group_assignment.model.ReservedSeat;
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
import java.util.List;
import java.net.URL;
import java.time.LocalDate;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReservedSeatController implements Initializable {

    @FXML private TextField reservationIdField;
    @FXML private TextField flightCodeField;
    @FXML private TextField ecoSeatsField;
    @FXML private TextField exeSeatsField;
    @FXML private DatePicker travelDateField;
    @FXML private TextField waitingNoField;

    @FXML private Button addButton;
    @FXML private Button clearButton; // Only these two buttons exist in FXML

    @FXML private TableView<ReservedSeat> reservedSeatTable;
    @FXML private TableColumn<ReservedSeat, Integer> idCol;
    @FXML private TableColumn<ReservedSeat, String> flightCodeCol;
    @FXML private TableColumn<ReservedSeat, Integer> ecoSeatsCol;
    @FXML private TableColumn<ReservedSeat, Integer> exeSeatsCol;
    @FXML private TableColumn<ReservedSeat, LocalDate> dateCol;
    @FXML private TableColumn<ReservedSeat, Integer> waitingNoCol;

    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private TextField searchField;
    @FXML private Pagination pagination;

    private ReservedSeatDAO reservedSeatDAO;
    private ObservableList<ReservedSeat> reservedSeatList;
    private FilteredList<ReservedSeat> filteredData;
    private SortedList<ReservedSeat> sortedData;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        System.out.println("=== RESERVED SEAT CONTROLLER INITIALIZING ===");

        reservedSeatDAO = new ReservedSeatDAO();
        initializeTableColumns();
        setupTableSelection();
        setupVisualEffects();
        testDatabaseConnection();

        // Load data after connection test
        loadReservedSeatData();

        // Initialize form operations after UI is loaded
        Platform.runLater(this::initializeFormOperations);

        System.out.println("=== RESERVED SEAT CONTROLLER INITIALIZED ===");
    }

    private void initializeTableColumns() {
        System.out.println("Initializing table columns...");

        try {
            // Set cell value factories with exact property names
            idCol.setCellValueFactory(new PropertyValueFactory<>("reservationId"));
            flightCodeCol.setCellValueFactory(new PropertyValueFactory<>("flightCode"));
            ecoSeatsCol.setCellValueFactory(new PropertyValueFactory<>("totalReservedEcoSeats"));
            exeSeatsCol.setCellValueFactory(new PropertyValueFactory<>("totalReservedExeSeats"));
            dateCol.setCellValueFactory(new PropertyValueFactory<>("travelDate"));
            waitingNoCol.setCellValueFactory(new PropertyValueFactory<>("waitingNumber"));

            System.out.println("Table columns initialized successfully");

        } catch (Exception e) {
            System.out.println("ERROR initializing table columns: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void initializeFormOperations() {
        System.out.println("Initializing form operations...");

        // Only initialize buttons that actually exist in FXML
        if (addButton != null) {
            addButton.setDisable(true);
            addButton.setText("View Only");
            addButton.setStyle("-fx-background-color: #bdc3c7; -fx-text-fill: #666666; -fx-font-weight: bold; -fx-pref-width: 120; -fx-border-radius: 5; -fx-background-radius: 5;");
        }

        if (clearButton != null) {
            clearButton.setDisable(false);
            clearButton.setText("Clear");
            clearButton.setStyle("-fx-background-color: #4a90e2; -fx-text-fill: white; -fx-font-weight: bold; -fx-pref-width: 120; -fx-border-radius: 5; -fx-background-radius: 5;");
        }

        // Make form fields read-only
        if (reservationIdField != null) reservationIdField.setEditable(false);
        if (flightCodeField != null) flightCodeField.setEditable(false);
        if (ecoSeatsField != null) ecoSeatsField.setEditable(false);
        if (exeSeatsField != null) exeSeatsField.setEditable(false);
        if (travelDateField != null) travelDateField.setDisable(true);
        if (waitingNoField != null) waitingNoField.setEditable(false);

        System.out.println("Form operations initialized successfully");
    }

    private void loadReservedSeatData() {
        showProgress(true);
        statusLabel.setText("Loading reserved seat data from reservations...");
        System.out.println("=== STARTING DATA LOAD ===");

        executor.execute(() -> {
            try {
                // Get data from DAO
                List<ReservedSeat> data = reservedSeatDAO.getAllReservedSeats();
                System.out.println("DAO returned " + data.size() + " records");

                // Convert to ObservableList
                reservedSeatList = FXCollections.observableArrayList(data);

                // Setup filtering and sorting
                filteredData = new FilteredList<>(reservedSeatList);
                sortedData = new SortedList<>(filteredData);

                Platform.runLater(() -> {
                    try {
                        // Bind sorted data comparator
                        sortedData.comparatorProperty().bind(reservedSeatTable.comparatorProperty());

                        // Set table items
                        reservedSeatTable.setItems(sortedData);

                        // Debug what's in the table
                        System.out.println("Table now has " + reservedSeatTable.getItems().size() + " items");

                        if (!reservedSeatTable.getItems().isEmpty()) {
                            System.out.println("First item in table: " + reservedSeatTable.getItems().get(0));
                        }

                        showProgress(false);

                        if (reservedSeatList.isEmpty()) {
                            statusLabel.setText("No reserved seats found - make some reservations first");
                        } else {
                            statusLabel.setText("Loaded " + reservedSeatList.size() + " flight-date combinations");
                        }

                    } catch (Exception e) {
                        System.out.println("ERROR setting table items: " + e.getMessage());
                        e.printStackTrace();
                        showProgress(false);
                        statusLabel.setText("Error displaying table");
                        showAlert("Table Error", "Failed to display table data: " + e.getMessage());
                    }
                });

            } catch (Exception e) {
                System.out.println("ERROR loading data: " + e.getMessage());
                e.printStackTrace();
                Platform.runLater(() -> {
                    showProgress(false);
                    statusLabel.setText("Error loading data");
                    showAlert("Data Error", "Failed to load reserved seat data: " + e.getMessage());
                });
            }
        });
    }

    private void setupTableSelection() {
        System.out.println("Setting up table selection listener...");

        reservedSeatTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    System.out.println("Table selection changed - Old: " + oldValue + ", New: " + newValue);

                    if (newValue != null) {
                        populateForm(newValue);
                    } else {
                        clearForm();
                    }
                });
    }

    private void populateForm(ReservedSeat reservedSeat) {
        System.out.println("Populating form with: " + reservedSeat);

        if (reservationIdField != null) reservationIdField.setText(String.valueOf(reservedSeat.getReservationId()));
        if (flightCodeField != null) flightCodeField.setText(reservedSeat.getFlightCode());
        if (ecoSeatsField != null) ecoSeatsField.setText(String.valueOf(reservedSeat.getTotalReservedEcoSeats()));
        if (exeSeatsField != null) exeSeatsField.setText(String.valueOf(reservedSeat.getTotalReservedExeSeats()));
        if (travelDateField != null) travelDateField.setValue(reservedSeat.getTravelDate());
        if (waitingNoField != null) waitingNoField.setText(String.valueOf(reservedSeat.getWaitingNumber()));

        // Show capacity info in status label
        try {
            String capacityInfo = reservedSeatDAO.getFlightCapacityInfo(reservedSeat.getFlightCode(), reservedSeat.getTravelDate());
            statusLabel.setText("Viewing: " + reservedSeat.getFlightCode() + " on " + reservedSeat.getTravelDate() + " | " + capacityInfo);
            System.out.println("Capacity info: " + capacityInfo);
        } catch (Exception e) {
            statusLabel.setText("Viewing: " + reservedSeat.getFlightCode() + " on " + reservedSeat.getTravelDate());
            System.out.println("Error getting capacity info: " + e.getMessage());
        }
    }

    @FXML
    private void handleAddReservedSeat() {
        System.out.println("Add button clicked - showing information message");
        showAlert("Information", "Reserved seats are automatically calculated from reservations.\n\n" +
                "To reserve seats, use the Reservation module to make new reservations.\n" +
                "This view shows the current seat occupancy and waitlist status.");
    }

    // REMOVE THESE METHODS - They don't have corresponding buttons in FXML
    // @FXML
    // private void handleUpdateReservedSeat() { ... }
    //
    // @FXML
    // private void handleDeleteReservedSeat() { ... }

    @FXML
    private void handleClearForm() {
        System.out.println("Clear button clicked");
        clearForm();
        statusLabel.setText("Select a flight from the table to view details");
    }

    @FXML
    private void handleSearch() {
        String searchText = searchField.getText().trim();
        System.out.println("Search triggered with text: '" + searchText + "'");

        if (searchText.isEmpty()) {
            // If search is empty, show all records
            if (filteredData != null) {
                filteredData.setPredicate(reservedSeat -> true);
            }
            statusLabel.setText("Showing all reserved seat records");
            System.out.println("Search cleared - showing all records");
            return;
        }

        if (filteredData != null) {
            String lowerCaseFilter = searchText.toLowerCase();

            filteredData.setPredicate(reservedSeat -> {
                if (reservedSeat == null) return false;

                // Check all searchable fields
                boolean matchesId = String.valueOf(reservedSeat.getReservationId()).contains(lowerCaseFilter);
                boolean matchesFlight = reservedSeat.getFlightCode() != null &&
                        reservedSeat.getFlightCode().toLowerCase().contains(lowerCaseFilter);
                boolean matchesDate = reservedSeat.getTravelDate() != null &&
                        reservedSeat.getTravelDate().toString().contains(lowerCaseFilter);

                return matchesId || matchesFlight || matchesDate;
            });

            // Update status with search results
            int resultCount = filteredData.size();
            if (resultCount == 0) {
                statusLabel.setText("No reserved seats found for: '" + searchText + "'");
                System.out.println("Search found 0 results");
            } else {
                statusLabel.setText("Found " + resultCount + " reserved seats for: '" + searchText + "'");
                System.out.println("Search found " + resultCount + " results");
            }
        } else {
            System.out.println("Filtered data is null - cannot perform search");
        }
    }

    @FXML
    private void handleRefresh() {
        System.out.println("Refresh button clicked");
        loadReservedSeatData();
        if (searchField != null) searchField.clear();
        statusLabel.setText("Data refreshed from reservations");
    }

    @FXML
    private void handleExit() {
        System.out.println("Exit button clicked - shutting down executor");
        executor.shutdown();
        Platform.exit();
    }

    private void clearForm() {
        System.out.println("Clearing form fields");

        if (reservationIdField != null) reservationIdField.clear();
        if (flightCodeField != null) flightCodeField.clear();
        if (ecoSeatsField != null) ecoSeatsField.clear();
        if (exeSeatsField != null) exeSeatsField.clear();
        if (travelDateField != null) travelDateField.setValue(null);
        if (waitingNoField != null) waitingNoField.clear();

        reservedSeatTable.getSelectionModel().clearSelection();
    }

    private void showProgress(boolean show) {
        Platform.runLater(() -> {
            if (progressIndicator != null) {
                progressIndicator.setVisible(show);
                progressIndicator.setProgress(show ? -1 : 0);
            }
            if (progressBar != null) {
                progressBar.setVisible(show);
                progressBar.setProgress(show ? -1 : 0);
            }
        });
    }

    private void setupVisualEffects() {
        System.out.println("Setting up visual effects");

        // Add fade transition to table for better visual effect
        if (reservedSeatTable != null) {
            FadeTransition fade = new FadeTransition(Duration.seconds(2), reservedSeatTable);
            fade.setFromValue(0.3);
            fade.setToValue(1.0);
            fade.play();
            System.out.println("Fade transition applied to table");
        } else {
            System.out.println("Table is null - cannot apply fade transition");
        }
    }

    private void testDatabaseConnection() {
        System.out.println("Testing database connection...");

        executor.execute(() -> {
            try {
                boolean isConnected = DatabaseConnection.testConnection();
                Platform.runLater(() -> {
                    if (connectionStatus != null) {
                        if (isConnected) {
                            connectionStatus.setText("Database: Connected ✓");
                            connectionStatus.setStyle("-fx-text-fill: #27ae60;");
                            System.out.println("Database connection: SUCCESS");
                        } else {
                            connectionStatus.setText("Database: Error ✗");
                            connectionStatus.setStyle("-fx-text-fill: #e74c3c;");
                            System.out.println("Database connection: FAILED");
                        }
                    }
                });
            } catch (Exception e) {
                System.out.println("Database connection test error: " + e.getMessage());
                Platform.runLater(() -> {
                    if (connectionStatus != null) {
                        connectionStatus.setText("Database: Error ✗");
                        connectionStatus.setStyle("-fx-text-fill: #e74c3c;");
                    }
                });
            }
        });
    }

    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            System.out.println("Showing alert: " + title + " - " + message);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}