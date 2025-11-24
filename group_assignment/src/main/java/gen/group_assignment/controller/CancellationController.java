package gen.group_assignment.controller;

import gen.group_assignment.dao.CancellationDAO;
import gen.group_assignment.model.Cancellation;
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
import java.sql.*;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CancellationController implements Initializable {

    @FXML private TextField cancelIdField;
    @FXML private ComboBox<String> custIdComboBox;
    @FXML private ComboBox<String> classField;
    @FXML private TextField seatNumberField;
    @FXML private TextField daysLeftField;
    @FXML private TextField hoursLeftField;
    @FXML private TextField basicAmountField;
    @FXML private TextField cancelAmountField;
    @FXML private TextField pnrField;
    @FXML private TextField flightCodeField;
    @FXML private TextField travelDateField;

    @FXML private Button addButton;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private Button calculateButton;
    @FXML private Button clearButton;
    @FXML private Button loadReservationButton;

    @FXML private TableView<Cancellation> cancellationTable;
    @FXML private TableColumn<Cancellation, Integer> cancelIdCol;
    @FXML private TableColumn<Cancellation, Integer> custIdCol;
    @FXML private TableColumn<Cancellation, String> classCol;
    @FXML private TableColumn<Cancellation, Integer> seatNumberCol;
    @FXML private TableColumn<Cancellation, Integer> daysLeftCol;
    @FXML private TableColumn<Cancellation, Integer> hoursLeftCol;
    @FXML private TableColumn<Cancellation, BigDecimal> basicAmountCol;
    @FXML private TableColumn<Cancellation, BigDecimal> cancelAmountCol;
    @FXML private TableColumn<Cancellation, String> pnrCol;
    @FXML private TableColumn<Cancellation, String> flightCodeCol;
    @FXML private TableColumn<Cancellation, String> travelDateCol;

    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private TextField searchField;
    @FXML private Pagination pagination;

    private CancellationDAO cancellationDAO;
    private ObservableList<Cancellation> cancellationList;
    private FilteredList<Cancellation> filteredData;
    private SortedList<Cancellation> sortedData;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cancellationDAO = new CancellationDAO();
        initializeComboBoxes();
        initializeTableColumns();
        setupTableSelection();
        setupVisualEffects();
        setupEventHandlers();
        testDatabaseConnection();

        // Create necessary tables
        createCancellationTable();

        // Load data after connection test
        loadCancellationData();
        loadCustomerComboBox();

        // Make time fields non-editable since they're auto-generated
        daysLeftField.setEditable(false);
        hoursLeftField.setEditable(false);
    }

    // ADD THIS METHOD FOR TABLE CREATION
    private void createCancellationTable() {
        executor.execute(() -> {
            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn == null) return;

                String createTableSQL =
                        "CREATE TABLE IF NOT EXISTS cancellation (" +
                                "cancel_id SERIAL PRIMARY KEY, " +
                                "cust_id INTEGER, " +
                                "class VARCHAR(20), " + // Increased size for full class names
                                "s_no INTEGER, " +
                                "days_left INTEGER, " +
                                "hours_left INTEGER, " +
                                "basic_amount NUMERIC(10,2), " +
                                "cancel_amount NUMERIC(10,2), " +
                                "pnr VARCHAR(50), " +
                                "flight_code VARCHAR(10), " +
                                "travel_date DATE, " +
                                "CONSTRAINT cancellation_cust_id_fkey FOREIGN KEY (cust_id) " +
                                "REFERENCES customer_details (cust_id)" +
                                ")";

                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(createTableSQL);
                    System.out.println("[DEBUG] Cancellation table created or already exists");

                    // Check if we need to add the new columns to existing table
                    String[] newColumns = {"pnr", "flight_code", "travel_date"};
                    for (String column : newColumns) {
                        String checkColumnSQL =
                                "SELECT column_name FROM information_schema.columns " +
                                        "WHERE table_name = 'cancellation' AND column_name = '" + column + "'";

                        try (ResultSet rs = stmt.executeQuery(checkColumnSQL)) {
                            if (!rs.next()) {
                                // Column doesn't exist, add it
                                String alterSQL = "ALTER TABLE cancellation ADD COLUMN " + column + " ";
                                switch (column) {
                                    case "pnr":
                                        alterSQL += "VARCHAR(50)";
                                        break;
                                    case "flight_code":
                                        alterSQL += "VARCHAR(10)";
                                        break;
                                    case "travel_date":
                                        alterSQL += "DATE";
                                        break;
                                }
                                stmt.execute(alterSQL);
                                System.out.println("[DEBUG] Added column " + column + " to cancellation table");
                            }
                        }
                    }
                }
            } catch (SQLException e) {
                System.out.println("[DEBUG] Error creating/altering cancellation table: " + e.getMessage());
            }
        });
    }

    private void initializeComboBoxes() {
        // Initialize class options - ONLY FULL NAMES, NO SHORT FORMS
        classField.setItems(FXCollections.observableArrayList(
                "Economy", "Executive", "Business", "First"
        ));
    }

    private void setupEventHandlers() {
        // Load reservation when customer is selected from combo box
        custIdComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                statusLabel.setText("Customer selected: " + newVal);
            }
        });

        // Auto-calculate cancellation amount when basic amount changes
        basicAmountField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty() &&
                    daysLeftField.getText() != null && !daysLeftField.getText().isEmpty() &&
                    hoursLeftField.getText() != null && !hoursLeftField.getText().isEmpty()) {
                handleCalculateAmount();
            }
        });
    }

    private void initializeTableColumns() {
        cancelIdCol.setCellValueFactory(new PropertyValueFactory<>("cancelId"));
        custIdCol.setCellValueFactory(new PropertyValueFactory<>("custId"));
        classCol.setCellValueFactory(new PropertyValueFactory<>("className"));
        seatNumberCol.setCellValueFactory(new PropertyValueFactory<>("seatNumber"));
        daysLeftCol.setCellValueFactory(new PropertyValueFactory<>("daysLeft"));
        hoursLeftCol.setCellValueFactory(new PropertyValueFactory<>("hoursLeft"));
        basicAmountCol.setCellValueFactory(new PropertyValueFactory<>("basicAmount"));
        cancelAmountCol.setCellValueFactory(new PropertyValueFactory<>("cancelAmount"));
        pnrCol.setCellValueFactory(new PropertyValueFactory<>("pnr"));
        flightCodeCol.setCellValueFactory(new PropertyValueFactory<>("flightCode"));
        travelDateCol.setCellValueFactory(new PropertyValueFactory<>("travelDate"));

        // Format currency columns
        basicAmountCol.setCellFactory(column -> new TableCell<Cancellation, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("$%.2f", item));
                }
            }
        });

        cancelAmountCol.setCellFactory(column -> new TableCell<Cancellation, BigDecimal>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("$%.2f", item));
                }
            }
        });
    }

    // LOAD CUSTOMER COMBOBOX WITH ACTIVE RESERVATIONS
    private void loadCustomerComboBox() {
        executor.execute(() -> {
            try {
                var customers = cancellationDAO.getActiveReservationsForComboBox();
                Platform.runLater(() -> {
                    custIdComboBox.setItems(FXCollections.observableArrayList(customers));
                    statusLabel.setText("Loaded " + customers.size() + " customers with active reservations");
                    System.out.println("[DEBUG] Loaded " + customers.size() + " customers into combo box");
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showAlert("Error", "Failed to load customer list: " + e.getMessage());
                    statusLabel.setText("Error loading customers");
                });
            }
        });
    }

    // LOAD RESERVATION DATA WHEN CUSTOMER IS SELECTED
    @FXML
    private void handleLoadReservation() {
        String selectedCustomer = custIdComboBox.getValue();
        if (selectedCustomer == null || selectedCustomer.isEmpty()) {
            showAlert("Selection Error", "Please select a customer from the list first.");
            return;
        }

        // Extract customer ID from combo box (format: "ID - Name")
        String customerId = selectedCustomer.split(" - ")[0].trim();
        System.out.println("[CONTROLLER DEBUG] Loading reservation for customer ID: " + customerId);

        showProgress(true);
        statusLabel.setText("Loading reservation details...");

        executor.execute(() -> {
            try {
                Cancellation reservation = cancellationDAO.getReservationByCustomerId(customerId);

                System.out.println("[CONTROLLER DEBUG] DAO returned: " + (reservation != null ? "Reservation object" : "NULL"));
                if (reservation != null) {
                    System.out.println("[CONTROLLER DEBUG] Reservation details - PNR: " + reservation.getPnr() +
                            ", Flight: " + reservation.getFlightCode() +
                            ", Class: " + reservation.getClassName());
                }

                Platform.runLater(() -> {
                    showProgress(false);

                    if (reservation != null) {
                        populateFormFromReservation(reservation);
                        statusLabel.setText("Reservation loaded successfully for customer: " + customerId);

                        // Auto-calculate cancellation amount
                        handleCalculateAmount();
                    } else {
                        showAlert("Not Found", "No active reservation found for customer: " + customerId);
                        statusLabel.setText("No active reservation found");
                        clearReservationFields();
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to load reservation: " + e.getMessage());
                    statusLabel.setText("Error loading reservation");
                    System.out.println("[CONTROLLER DEBUG] Exception: " + e.getMessage());
                    e.printStackTrace();
                });
            }
        });
    }

    private void populateFormFromReservation(Cancellation reservation) {
        // Map database class to full class name if needed
        String className = mapToFullClassName(reservation.getClassName());
        classField.setValue(className);

        seatNumberField.setText(String.valueOf(reservation.getSeatNumber()));
        daysLeftField.setText(String.valueOf(reservation.getDaysLeft()));
        hoursLeftField.setText(String.valueOf(reservation.getHoursLeft()));
        basicAmountField.setText(reservation.getBasicAmount().toString());
        pnrField.setText(reservation.getPnr());
        flightCodeField.setText(reservation.getFlightCode());
        travelDateField.setText(reservation.getTravelDate());

        // Clear cancel amount to be calculated
        cancelAmountField.clear();
    }

    // MAP SHORT CLASS CODES TO FULL CLASS NAMES
    private String mapToFullClassName(String className) {
        if (className == null) return "Economy";

        switch (className.toUpperCase()) {
            case "ECO":
            case "ECONOMY":
                return "Economy";
            case "EXE":
            case "EXECUTIVE":
                return "Executive";
            case "BUS":
            case "BUSINESS":
                return "Business";
            case "FIRST":
                return "First";
            default:
                return className; // Return as-is if it's already a full name
        }
    }

    private void clearReservationFields() {
        classField.setValue(null);
        seatNumberField.clear();
        daysLeftField.clear();
        hoursLeftField.clear();
        basicAmountField.clear();
        cancelAmountField.clear();
        pnrField.clear();
        flightCodeField.clear();
        travelDateField.clear();
    }

    private void loadCancellationData() {
        showProgress(true);
        statusLabel.setText("Loading cancellation data...");

        executor.execute(() -> {
            try {
                cancellationList = FXCollections.observableArrayList(cancellationDAO.getAllCancellations());
                filteredData = new FilteredList<>(cancellationList, p -> true);
                sortedData = new SortedList<>(filteredData);
                sortedData.comparatorProperty().bind(cancellationTable.comparatorProperty());

                Platform.runLater(() -> {
                    cancellationTable.setItems(sortedData);
                    showProgress(false);

                    if (cancellationList.isEmpty()) {
                        statusLabel.setText("No cancellations found in database");
                    } else {
                        statusLabel.setText("Loaded " + cancellationList.size() + " cancellations");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to load cancellation data: " + e.getMessage());
                    statusLabel.setText("Error loading data");
                });
            }
        });
    }

    private void setupTableSelection() {
        cancellationTable.getSelectionModel().selectedItemProperty().addListener(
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

    private void populateForm(Cancellation cancellation) {
        cancelIdField.setText(String.valueOf(cancellation.getCancelId()));

        // Set customer in combo box
        String customerDisplay = cancellation.getCustId() + " - (From Cancellation Record)";
        custIdComboBox.setValue(customerDisplay);

        // Map class to full name
        String className = mapToFullClassName(cancellation.getClassName());
        classField.setValue(className);

        seatNumberField.setText(String.valueOf(cancellation.getSeatNumber()));
        daysLeftField.setText(String.valueOf(cancellation.getDaysLeft()));
        hoursLeftField.setText(String.valueOf(cancellation.getHoursLeft()));
        basicAmountField.setText(cancellation.getBasicAmount().toString());
        cancelAmountField.setText(cancellation.getCancelAmount().toString());
        pnrField.setText(cancellation.getPnr());
        flightCodeField.setText(cancellation.getFlightCode());
        travelDateField.setText(cancellation.getTravelDate());
    }

    @FXML
    private void handleAddCancellation() {
        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Processing cancellation...");

        executor.execute(() -> {
            try {
                Cancellation cancellation = createCancellationFromForm();
                boolean success = cancellationDAO.insertCancellation(cancellation);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Cancellation processed successfully!\n" +
                                "Refund Amount: $" + cancellation.getCancelAmount() + "\n" +
                                "PNR: " + cancellation.getPnr() + " has been cancelled.");
                        loadCancellationData();
                        clearForm();
                        statusLabel.setText("Cancellation processed successfully");

                        // Refresh customer list to remove cancelled reservation
                        loadCustomerComboBox();
                    } else {
                        showAlert("Error", "Failed to process cancellation");
                        statusLabel.setText("Failed to process cancellation");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to process cancellation: " + e.getMessage());
                    statusLabel.setText("Error processing cancellation");
                });
            }
        });
    }

    @FXML
    private void handleUpdateCancellation() {
        if (cancelIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a cancellation to update first.");
            return;
        }

        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Updating cancellation...");

        executor.execute(() -> {
            try {
                Cancellation cancellation = createCancellationFromForm();
                cancellation.setCancelId(Integer.parseInt(cancelIdField.getText()));

                boolean success = cancellationDAO.updateCancellation(cancellation);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Cancellation updated successfully!");
                        loadCancellationData();
                        clearForm();
                        statusLabel.setText("Cancellation updated successfully");
                    } else {
                        showAlert("Error", "Failed to update cancellation");
                        statusLabel.setText("Failed to update cancellation");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to update cancellation: " + e.getMessage());
                    statusLabel.setText("Error updating cancellation");
                });
            }
        });
    }

    @FXML
    private void handleDeleteCancellation() {
        if (cancelIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a cancellation to delete first.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Cancellation Record");
        alert.setContentText("Are you sure you want to delete cancellation record ID: " + cancelIdField.getText() + "?\nThis action cannot be undone.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                deleteCancellation();
            }
        });
    }

    private void deleteCancellation() {
        showProgress(true);
        statusLabel.setText("Deleting cancellation record...");

        executor.execute(() -> {
            try {
                int cancelId = Integer.parseInt(cancelIdField.getText());
                boolean success = cancellationDAO.deleteCancellation(cancelId);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Cancellation record deleted successfully!");
                        loadCancellationData();
                        clearForm();
                        statusLabel.setText("Cancellation record deleted successfully");
                    } else {
                        showAlert("Error", "Failed to delete cancellation record");
                        statusLabel.setText("Failed to delete cancellation record");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to delete cancellation record: " + e.getMessage());
                    statusLabel.setText("Error deleting cancellation record");
                });
            }
        });
    }

    @FXML
    private void handleCalculateAmount() {
        if (!validateCalculationFields()) return;

        try {
            BigDecimal basicAmount = new BigDecimal(basicAmountField.getText().trim());
            int daysLeft = daysLeftField.getText().isEmpty() ? 0 : Integer.parseInt(daysLeftField.getText().trim());
            int hoursLeft = hoursLeftField.getText().isEmpty() ? 0 : Integer.parseInt(hoursLeftField.getText().trim());

            BigDecimal cancelAmount = cancellationDAO.calculateCancellationAmount(basicAmount, daysLeft, hoursLeft);
            cancelAmountField.setText(cancelAmount.toString());

            // Show refund percentage
            double refundPercentage = cancelAmount.divide(basicAmount, 4, BigDecimal.ROUND_HALF_UP)
                    .multiply(new BigDecimal("100")).doubleValue();
            statusLabel.setText(String.format("Refund calculated: $%.2f (%.1f%% of original fare)",
                    cancelAmount, refundPercentage));
        } catch (Exception e) {
            showAlert("Calculation Error", "Failed to calculate cancellation amount: " + e.getMessage());
        }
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
            String lowerCaseFilter = searchText.toLowerCase();

            filteredData.setPredicate(cancellation -> {
                if (cancellation == null) return false;

                boolean matchesCancelId = String.valueOf(cancellation.getCancelId()).contains(lowerCaseFilter);
                boolean matchesCustId = String.valueOf(cancellation.getCustId()).contains(lowerCaseFilter);
                boolean matchesClass = cancellation.getClassName() != null &&
                        cancellation.getClassName().toLowerCase().contains(lowerCaseFilter);
                boolean matchesPnr = cancellation.getPnr() != null &&
                        cancellation.getPnr().toLowerCase().contains(lowerCaseFilter);
                boolean matchesFlight = cancellation.getFlightCode() != null &&
                        cancellation.getFlightCode().toLowerCase().contains(lowerCaseFilter);

                return matchesCancelId || matchesCustId || matchesClass || matchesPnr || matchesFlight;
            });

            int resultCount = filteredData.size();
            if (resultCount == 0) {
                statusLabel.setText("No cancellations found for: '" + searchText + "'");
            } else {
                statusLabel.setText("Found " + resultCount + " cancellations for: '" + searchText + "'");
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadCancellationData();
        loadCustomerComboBox();
        searchField.clear();
        statusLabel.setText("Data refreshed");
    }

    @FXML
    private void handleExit() {
        executor.shutdown();
        Platform.exit();
    }

    private Cancellation createCancellationFromForm() {
        Cancellation cancellation = new Cancellation();

        // Extract customer ID from combo box
        String customerSelection = custIdComboBox.getValue();
        if (customerSelection != null && customerSelection.contains(" - ")) {
            String customerId = customerSelection.split(" - ")[0].trim();
            cancellation.setCustId(Integer.parseInt(customerId));
        }

        cancellation.setClassName(classField.getValue());
        cancellation.setSeatNumber(Integer.parseInt(seatNumberField.getText().trim()));
        cancellation.setDaysLeft(Integer.parseInt(daysLeftField.getText().trim()));
        cancellation.setHoursLeft(Integer.parseInt(hoursLeftField.getText().trim()));
        cancellation.setBasicAmount(new BigDecimal(basicAmountField.getText().trim()));
        cancellation.setCancelAmount(new BigDecimal(cancelAmountField.getText().trim()));
        cancellation.setPnr(pnrField.getText());
        cancellation.setFlightCode(flightCodeField.getText());
        cancellation.setTravelDate(travelDateField.getText());

        return cancellation;
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        if (custIdComboBox.getValue() == null) {
            errors.append("• Customer selection is required\n");
        }
        if (classField.getValue() == null) {
            errors.append("• Class is required\n");
        }
        if (seatNumberField.getText() == null || seatNumberField.getText().trim().isEmpty()) {
            errors.append("• Seat number is required\n");
        }
        if (daysLeftField.getText() == null || daysLeftField.getText().trim().isEmpty()) {
            errors.append("• Days left is required\n");
        }
        if (hoursLeftField.getText() == null || hoursLeftField.getText().trim().isEmpty()) {
            errors.append("• Hours left is required\n");
        }
        if (basicAmountField.getText() == null || basicAmountField.getText().trim().isEmpty()) {
            errors.append("• Basic amount is required\n");
        }
        if (cancelAmountField.getText() == null || cancelAmountField.getText().trim().isEmpty()) {
            errors.append("• Cancellation amount is required\n");
        }
        if (pnrField.getText() == null || pnrField.getText().trim().isEmpty()) {
            errors.append("• PNR is required\n");
        }

        // Validate numeric fields
        try {
            if (seatNumberField.getText() != null && !seatNumberField.getText().trim().isEmpty()) {
                int seatNumber = Integer.parseInt(seatNumberField.getText().trim());
                if (seatNumber < 0) {
                    errors.append("• Seat number must be a positive number\n");
                }
            }
        } catch (NumberFormatException e) {
            errors.append("• Seat number must be a valid number\n");
        }

        try {
            if (basicAmountField.getText() != null && !basicAmountField.getText().trim().isEmpty()) {
                new BigDecimal(basicAmountField.getText().trim());
            }
        } catch (NumberFormatException e) {
            errors.append("• Basic amount must be a valid decimal number\n");
        }

        try {
            if (cancelAmountField.getText() != null && !cancelAmountField.getText().trim().isEmpty()) {
                new BigDecimal(cancelAmountField.getText().trim());
            }
        } catch (NumberFormatException e) {
            errors.append("• Cancellation amount must be a valid decimal number\n");
        }

        if (errors.length() > 0) {
            showAlert("Validation Error", "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }

        return true;
    }

    private boolean validateCalculationFields() {
        StringBuilder errors = new StringBuilder();

        if (basicAmountField.getText() == null || basicAmountField.getText().trim().isEmpty()) {
            errors.append("• Basic amount is required for calculation\n");
        }

        try {
            if (basicAmountField.getText() != null && !basicAmountField.getText().trim().isEmpty()) {
                new BigDecimal(basicAmountField.getText().trim());
            }
        } catch (NumberFormatException e) {
            errors.append("• Basic amount must be a valid decimal number\n");
        }

        if (errors.length() > 0) {
            showAlert("Calculation Error", "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }

        return true;
    }

    private void clearForm() {
        cancelIdField.clear();
        custIdComboBox.setValue(null);
        classField.setValue(null);
        seatNumberField.clear();
        daysLeftField.clear();
        hoursLeftField.clear();
        basicAmountField.clear();
        cancelAmountField.clear();
        pnrField.clear();
        flightCodeField.clear();
        travelDateField.clear();

        cancellationTable.getSelectionModel().clearSelection();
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