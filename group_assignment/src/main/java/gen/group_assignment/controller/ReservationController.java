package gen.group_assignment.controller;

import gen.group_assignment.util.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.util.Duration;

import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReservationController implements Initializable {

    // Reservation data class for table
    public static class ReservationData {
        private final SimpleStringProperty pnr;
        private final SimpleStringProperty customer;
        private final SimpleStringProperty flight;
        private final SimpleStringProperty seatClass;
        private final SimpleStringProperty seat;
        private final SimpleStringProperty date;
        private final SimpleDoubleProperty fare;
        private final SimpleStringProperty status;

        public ReservationData(String pnr, String customer, String flight, String seatClass,
                               String seat, String date, double fare, String status) {
            this.pnr = new SimpleStringProperty(pnr);
            this.customer = new SimpleStringProperty(customer);
            this.flight = new SimpleStringProperty(flight);
            this.seatClass = new SimpleStringProperty(seatClass);
            this.seat = new SimpleStringProperty(seat);
            this.date = new SimpleStringProperty(date);
            this.fare = new SimpleDoubleProperty(fare);
            this.status = new SimpleStringProperty(status);
        }

        // Getters
        public String getPnr() { return pnr.get(); }
        public String getCustomer() { return customer.get(); }
        public String getFlight() { return flight.get(); }
        public String getSeatClass() { return seatClass.get(); }
        public String getSeat() { return seat.get(); }
        public String getDate() { return date.get(); }
        public double getFare() { return fare.get(); }
        public String getStatus() { return status.get(); }

        // Property getters for table
        public SimpleStringProperty pnrProperty() { return pnr; }
        public SimpleStringProperty customerProperty() { return customer; }
        public SimpleStringProperty flightProperty() { return flight; }
        public SimpleStringProperty seatClassProperty() { return seatClass; }
        public SimpleStringProperty seatProperty() { return seat; }
        public SimpleStringProperty dateProperty() { return date; }
        public SimpleDoubleProperty fareProperty() { return fare; }
        public SimpleStringProperty statusProperty() { return status; }
    }

    @FXML private ComboBox<String> customerComboBox;
    @FXML private ComboBox<String> flightComboBox;
    @FXML private DatePicker travelDateField;
    @FXML private ComboBox<String> seatClassComboBox;
    @FXML private ComboBox<String> seatTypeComboBox;
    @FXML private ComboBox<String> seatNumberComboBox;
    @FXML private Label availableSeatsLabel;
    @FXML private Label concessionTypeLabel;
    @FXML private Label baseFareLabel;
    @FXML private Label concessionAmountLabel;
    @FXML private Label finalFareLabel;
    @FXML private Button calculateFareButton;
    @FXML private Button makeReservationButton;
    @FXML private Button clearButton;

    // TABLE COMPONENTS
    @FXML private TableView<ReservationData> reservationTable;
    @FXML private TableColumn<ReservationData, String> pnrCol;
    @FXML private TableColumn<ReservationData, String> customerCol;
    @FXML private TableColumn<ReservationData, String> flightCol;
    @FXML private TableColumn<ReservationData, String> classCol;
    @FXML private TableColumn<ReservationData, String> seatCol;
    @FXML private TableColumn<ReservationData, String> dateCol;
    @FXML private TableColumn<ReservationData, Double> fareCol;
    @FXML private TableColumn<ReservationData, String> statusCol;

    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private TextField searchField;

    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final ObservableList<ReservationData> reservationData = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // populate static combo options
        seatClassComboBox.setItems(FXCollections.observableArrayList("Economy", "Executive", "Business", "First"));
        seatTypeComboBox.setItems(FXCollections.observableArrayList("Window", "Aisle", "Middle"));

        // set initial labels & visuals
        updateFareLabels(0.0, 0.0, 0.0);
        concessionTypeLabel.setText("None");
        setupVisualEffects();
        setupEventHandlers();
        testDatabaseConnection();

        // Initialize the table
        initializeTable();

        // Create necessary tables
        createReservationsTable();

        // load dynamic data
        loadCustomersFromDatabase();
        loadFlightsFromDatabase();

        // Load existing reservations into table
        loadReservationsIntoTable();
    }

    // --------------------------
    // TABLE INITIALIZATION
    // --------------------------

    private void initializeTable() {
        // Set up table columns with proper data binding
        pnrCol.setCellValueFactory(new PropertyValueFactory<>("pnr"));
        customerCol.setCellValueFactory(new PropertyValueFactory<>("customer"));
        flightCol.setCellValueFactory(new PropertyValueFactory<>("flight"));
        classCol.setCellValueFactory(new PropertyValueFactory<>("seatClass"));
        seatCol.setCellValueFactory(new PropertyValueFactory<>("seat"));
        dateCol.setCellValueFactory(new PropertyValueFactory<>("date"));
        fareCol.setCellValueFactory(new PropertyValueFactory<>("fare"));
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Format fare column to show currency in Maluti
        fareCol.setCellFactory(column -> new TableCell<ReservationData, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format("M%.2f", item));
                }
            }
        });

        // Set the data to table
        reservationTable.setItems(reservationData);

        // Add table selection listener
        reservationTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                System.out.println("[DEBUG] Selected reservation: " + newSelection.getPnr());
            }
        });
    }

    private void loadReservationsIntoTable() {
        executor.execute(() -> {
            final String sql = "SELECT pnr, customer_id, flight_number, seat_class, seat_number, travel_date, final_fare, status FROM reservations ORDER BY travel_date DESC";

            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn == null) throw new SQLException("Database connection is null");

                try (PreparedStatement stmt = conn.prepareStatement(sql);
                     ResultSet rs = stmt.executeQuery()) {

                    ObservableList<ReservationData> data = FXCollections.observableArrayList();
                    int count = 0;

                    while (rs.next()) {
                        String pnr = rs.getString("pnr");
                        String customerId = rs.getString("customer_id");
                        String flight = rs.getString("flight_number");
                        String seatClass = rs.getString("seat_class");
                        String seat = rs.getString("seat_number");
                        Date travelDate = rs.getDate("travel_date");
                        double fare = rs.getDouble("final_fare");
                        String status = rs.getString("status");

                        ReservationData reservation = new ReservationData(
                                pnr,
                                customerId,
                                flight,
                                seatClass,
                                seat,
                                travelDate.toString(),
                                fare,
                                status
                        );
                        data.add(reservation);
                        count++;
                    }

                    int finalCount = count;
                    Platform.runLater(() -> {
                        reservationData.clear();
                        reservationData.addAll(data);
                        statusLabel.setText("Loaded " + finalCount + " reservations");
                        System.out.println("[DEBUG] Loaded " + finalCount + " reservations into table");
                    });
                }
            } catch (SQLException e) {
                System.out.println("[DEBUG] Error loading reservations into table: " + e.getMessage());
                Platform.runLater(() -> {
                    statusLabel.setText("Error loading reservations table");
                });
            }
        });
    }

    // --------------------------
    // Database Table Creation
    // --------------------------

    private void createReservationsTable() {
        executor.execute(() -> {
            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn == null) return;

                String createTableSQL =
                        "CREATE TABLE IF NOT EXISTS reservations (" +
                                "pnr VARCHAR(50) PRIMARY KEY, " +
                                "customer_id VARCHAR(20), " +
                                "flight_number VARCHAR(10), " +
                                "travel_date DATE, " +
                                "seat_class VARCHAR(20), " +
                                "seat_type VARCHAR(20), " +
                                "seat_number VARCHAR(10), " +
                                "concession_type VARCHAR(30), " +
                                "base_fare DECIMAL(10,2), " +
                                "concession_amount DECIMAL(10,2), " +
                                "final_fare DECIMAL(10,2), " +
                                "status VARCHAR(20), " +
                                "reservation_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                                ")";

                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(createTableSQL);
                    System.out.println("[DEBUG] Reservations table created or already exists");
                }
            } catch (SQLException e) {
                System.out.println("[DEBUG] Error creating reservations table: " + e.getMessage());
            }
        });
    }

    // --------------------------
    // Database-loading methods
    // --------------------------

    private void loadCustomersFromDatabase() {
        executor.execute(() -> {
            final String sql = "SELECT cust_id, cust_name, father_name, concession FROM customer_details ORDER BY cust_name";
            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn == null) {
                    System.out.println("[DEBUG] Database connection is null in loadCustomersFromDatabase");
                    throw new SQLException("Database connection is null");
                }

                System.out.println("[DEBUG] Loading customers from database...");

                try (PreparedStatement stmt = conn.prepareStatement(sql);
                     ResultSet rs = stmt.executeQuery()) {

                    ObservableList<String> customers = FXCollections.observableArrayList();
                    int count = 0;

                    while (rs.next()) {
                        count++;
                        int id = rs.getInt("cust_id");
                        String name = rs.getString("cust_name");
                        String father = rs.getString("father_name");
                        String concession = rs.getString("concession");

                        String display = id + " - " + (name == null ? "Unknown" : name) + (father != null ? " (" + father + ")" : "");
                        System.out.println("[DEBUG] Loaded customer => " + display + ", Concession: '" + concession + "'");
                        customers.add(display);
                    }

                    System.out.println("[DEBUG] Total customers loaded: " + count);

                    Platform.runLater(() -> {
                        customerComboBox.setItems(customers);
                        if (customers.isEmpty()) {
                            statusLabel.setText("No customers found in database");
                            System.out.println("[DEBUG] No customers found in database");
                        } else {
                            statusLabel.setText("Customers loaded: " + customers.size());
                            System.out.println("[DEBUG] Successfully loaded " + customers.size() + " customers into combo box");
                        }
                    });
                }
            } catch (SQLException e) {
                System.out.println("[DEBUG] SQL Error loading customers: " + e.getMessage());
                e.printStackTrace();
                Platform.runLater(() -> {
                    customerComboBox.setItems(FXCollections.observableArrayList());
                    showAlert("Database Error", "Failed to load customers: " + e.getMessage());
                    statusLabel.setText("Error loading customers");
                });
            } catch (Exception e) {
                System.out.println("[DEBUG] General Error loading customers: " + e.getMessage());
                e.printStackTrace();
                Platform.runLater(() -> {
                    customerComboBox.setItems(FXCollections.observableArrayList());
                    statusLabel.setText("Error loading customers");
                });
            }
        });
    }

    private void loadFlightsFromDatabase() {
        executor.execute(() -> {
            final String sql = "SELECT f_code, f_name FROM flight_information ORDER BY f_code";
            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn == null) throw new SQLException("Database connection is null");
                try (PreparedStatement stmt = conn.prepareStatement(sql);
                     ResultSet rs = stmt.executeQuery()) {
                    ObservableList<String> flights = FXCollections.observableArrayList();
                    while (rs.next()) {
                        String code = rs.getString("f_code");
                        String name = rs.getString("f_name");
                        String display = (code == null ? "UNKNOWN" : code) + " - " + (name == null ? "Unnamed" : name);
                        System.out.println("[DEBUG] Loaded flight => " + display);
                        flights.add(display);
                    }
                    Platform.runLater(() -> {
                        flightComboBox.setItems(flights);
                        if (flights.isEmpty()) {
                            statusLabel.setText("No flights found");
                        } else {
                            statusLabel.setText("Flights loaded: " + flights.size());
                        }
                    });
                }
            } catch (SQLException e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    flightComboBox.setItems(FXCollections.observableArrayList());
                    showAlert("Database Error", "Failed to load flights: " + e.getMessage());
                    statusLabel.setText("Error loading flights");
                });
            }
        });
    }

    // --------------------------
    // Database Fare Methods
    // --------------------------

    private double getBaseFareFromDatabase(String flightCode, String seatClass) {
        String classCode = mapSeatClassToCode(seatClass);

        final String sql = "SELECT fare FROM fare WHERE f_code = ? AND c_code = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) throw new SQLException("Database connection is null");

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, flightCode);
                stmt.setString(2, classCode);

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        double fare = rs.getDouble("fare");
                        System.out.println("[DEBUG] Found fare in database: " + fare + " for flight: " + flightCode + ", class: " + classCode);
                        return fare;
                    } else {
                        System.out.println("[DEBUG] No fare found in database for: " + flightCode + ", class: " + classCode);
                        Platform.runLater(() -> {
                            statusLabel.setText("Error: No fare found for selected flight and class");
                            showAlert("Fare Error", "No fare information found for flight " + flightCode + " and class " + seatClass +
                                    ". Please contact administrator to set up fare information in the fare table.");
                        });
                        return 0.0;
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("[DEBUG] Database error fetching fare: " + e.getMessage());
            e.printStackTrace();
            Platform.runLater(() -> {
                statusLabel.setText("Error fetching fare from database");
            });
            return 0.0;
        }
    }

    private String mapSeatClassToCode(String seatClass) {
        if (seatClass == null) return "ECO";

        switch (seatClass.toLowerCase()) {
            case "economy": return "ECO";
            case "executive": return "EXE";
            case "business": return "BUS";
            case "first": return "FIRST";
            default: return "ECO";
        }
    }

    private double calculateBaseFare(String seatClass) {
        String flightSelection = flightComboBox.getValue();
        if (flightSelection == null) {
            System.out.println("[DEBUG] No flight selected");
            Platform.runLater(() -> {
                statusLabel.setText("Please select a flight first");
            });
            return 0.0;
        }

        String flightCode = extractFlightCode(flightSelection);
        return getBaseFareFromDatabase(flightCode, seatClass);
    }

    // --------------------------
    // CUSTOMER CONCESSION HANDLING - AUTOMATIC
    // --------------------------

    private String getCustomerConcessionType(String customerSelection) {
        if (customerSelection == null) {
            System.out.println("[DEBUG] No customer selected");
            return "None";
        }

        String customerId = extractCustomerId(customerSelection);
        System.out.println("[DEBUG] Getting concession for customer ID: '" + customerId + "'");

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) {
                System.out.println("[DEBUG] Database connection is null");
                return "None";
            }

            final String sql = "SELECT concession FROM customer_details WHERE cust_id = ?";
            System.out.println("[DEBUG] Executing SQL: " + sql + " with customer ID: " + customerId);

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                try {
                    int custIdInt = Integer.parseInt(customerId);
                    stmt.setInt(1, custIdInt);
                    System.out.println("[DEBUG] Using integer parameter: " + custIdInt);
                } catch (NumberFormatException e) {
                    stmt.setString(1, customerId);
                    System.out.println("[DEBUG] Using string parameter: " + customerId);
                }

                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        String concessionType = rs.getString("concession");
                        System.out.println("[DEBUG] Found concession type in database: '" + concessionType + "' for customer: " + customerId);

                        if (concessionType != null && !concessionType.trim().isEmpty()) {
                            return concessionType.trim();
                        } else {
                            System.out.println("[DEBUG] Concession type is null or empty in database");
                            return "None";
                        }
                    } else {
                        System.out.println("[DEBUG] No customer found in database with ID: " + customerId);
                        return "None";
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("[DEBUG] SQL Error fetching customer concession: " + e.getMessage());
            e.printStackTrace();
            return "None";
        } catch (Exception e) {
            System.out.println("[DEBUG] General Error fetching customer concession: " + e.getMessage());
            e.printStackTrace();
            return "None";
        }
    }

    private String extractCustomerId(String customerSelection) {
        if (customerSelection == null) {
            System.out.println("[DEBUG] Customer selection is null");
            return null;
        }

        System.out.println("[DEBUG] Extracting customer ID from: '" + customerSelection + "'");

        try {
            String[] parts = customerSelection.split(" - ");
            if (parts.length > 0) {
                String idPart = parts[0].trim();
                System.out.println("[DEBUG] Extracted ID part: '" + idPart + "'");

                try {
                    int customerId = Integer.parseInt(idPart);
                    System.out.println("[DEBUG] Successfully parsed customer ID: " + customerId);
                    return String.valueOf(customerId);
                } catch (NumberFormatException e) {
                    System.out.println("[DEBUG] Failed to parse customer ID as number: '" + idPart + "'");
                    return idPart;
                }
            } else {
                System.out.println("[DEBUG] Could not split customer selection by ' - '");
                return customerSelection;
            }
        } catch (Exception e) {
            System.out.println("[DEBUG] Error extracting customer ID: " + e.getMessage());
            return customerSelection;
        }
    }

    // --------------------------
    // SEAT MANAGEMENT - DYNAMIC GENERATION
    // --------------------------

    private void setupEventHandlers() {
        // Auto-populate concession when customer is selected
        customerComboBox.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                System.out.println("[DEBUG] ==========================================");
                System.out.println("[DEBUG] CUSTOMER SELECTION EVENT TRIGGERED");
                System.out.println("[DEBUG] Selected customer: '" + newValue + "'");

                String customerId = extractCustomerId(newValue);
                System.out.println("[DEBUG] Extracted customer ID: '" + customerId + "'");

                if (customerId != null) {
                    String concessionType = getCustomerConcessionType(newValue);
                    System.out.println("[DEBUG] Retrieved concession type: '" + concessionType + "'");

                    Platform.runLater(() -> {
                        concessionTypeLabel.setText(concessionType);
                        System.out.println("[DEBUG] Concession label set to: '" + concessionType + "'");
                    });

                    if (flightComboBox.getValue() != null && seatClassComboBox.getValue() != null) {
                        System.out.println("[DEBUG] Auto-calculating fare after customer selection");
                        handleCalculateFare();
                    }
                } else {
                    System.out.println("[DEBUG] Could not extract customer ID, setting concession to 'None'");
                    Platform.runLater(() -> concessionTypeLabel.setText("None"));
                }

                System.out.println("[DEBUG] ==========================================");
            } else {
                System.out.println("[DEBUG] Customer selection cleared, resetting concession to 'None'");
                Platform.runLater(() -> concessionTypeLabel.setText("None"));
            }
        });

        // Auto-calculate base fare when flight is selected
        flightComboBox.valueProperty().addListener((obs, o, n) -> {
            System.out.println("[DEBUG] Flight changed to: " + n);
            if (n != null && seatClassComboBox.getValue() != null) {
                double baseFare = calculateBaseFare(seatClassComboBox.getValue());

                Platform.runLater(() -> {
                    if (baseFare > 0) {
                        baseFareLabel.setText(String.format("M%.2f", baseFare));
                        statusLabel.setText("Base fare updated for selected flight");

                        if (concessionTypeLabel.getText() != null && !concessionTypeLabel.getText().equals("None")) {
                            handleCalculateFare();
                        }
                    } else {
                        baseFareLabel.setText("M0.00");
                        statusLabel.setText("No fare data for selected flight and class");
                    }
                });
            }
            updateAvailableSeats();
            updateSeatNumbers();
        });

        // Auto-calculate base fare when seat class is selected
        seatClassComboBox.valueProperty().addListener((obs, o, n) -> {
            System.out.println("[DEBUG] Seat class changed to: " + n);
            if (n != null && flightComboBox.getValue() != null) {
                double baseFare = calculateBaseFare(n);

                Platform.runLater(() -> {
                    if (baseFare > 0) {
                        baseFareLabel.setText(String.format("M%.2f", baseFare));
                        statusLabel.setText("Base fare updated for selected class");

                        if (concessionTypeLabel.getText() != null && !concessionTypeLabel.getText().equals("None")) {
                            handleCalculateFare();
                        }
                    } else {
                        baseFareLabel.setText("M0.00");
                        statusLabel.setText("No fare data for selected flight and class");
                    }
                });
            }
            updateSeatNumbers();
        });

        seatTypeComboBox.valueProperty().addListener((obs, o, n) -> {
            System.out.println("[DEBUG] Seat type changed to: " + n);
            updateSeatNumbers();
        });

        travelDateField.valueProperty().addListener((obs, o, n) -> {
            System.out.println("[DEBUG] Travel date changed to: " + n);
            updateAvailableSeats();
            updateSeatNumbers();
        });
    }

    private void updateSeatNumbers() {
        String seatClass = seatClassComboBox.getValue();
        String seatType = seatTypeComboBox.getValue();
        String flight = flightComboBox.getValue();
        LocalDate travelDate = travelDateField.getValue();

        if (seatClass != null && seatType != null && flight != null && travelDate != null) {
            System.out.println("[DEBUG] All conditions met, loading seats...");
            loadAvailableSeatsFromDatabase(seatClass, seatType);
        } else {
            Platform.runLater(() -> {
                seatNumberComboBox.setItems(FXCollections.observableArrayList());
                if (seatClass == null) statusLabel.setText("Select seat class");
                else if (seatType == null) statusLabel.setText("Select seat type");
                else if (flight == null) statusLabel.setText("Select flight");
                else if (travelDate == null) statusLabel.setText("Select travel date");
            });
        }
    }

    private void loadAvailableSeatsFromDatabase(String seatClass, String seatType) {
        String flightSelection = flightComboBox.getValue();
        if (flightSelection == null || travelDateField.getValue() == null) {
            Platform.runLater(() -> {
                seatNumberComboBox.setItems(FXCollections.observableArrayList());
                statusLabel.setText("Select flight and date first");
            });
            return;
        }

        final String flightCode = extractFlightCode(flightSelection);

        System.out.println("[DEBUG] Generating seats for: " + flightCode + ", " + seatClass + ", " + seatType);

        executor.execute(() -> {
            try {
                ObservableList<String> allSeats = generateSeats(seatClass, seatType);
                ObservableList<String> availableSeats = checkReservedSeats(flightCode, travelDateField.getValue(), allSeats);

                Platform.runLater(() -> {
                    seatNumberComboBox.setItems(availableSeats);
                    if (availableSeats.isEmpty()) {
                        statusLabel.setText("No " + seatClass + " " + seatType + " seats available");
                        System.out.println("[DEBUG] No available seats found");
                    } else {
                        statusLabel.setText("Available " + seatClass + " " + seatType + " seats: " + availableSeats.size());
                        System.out.println("[DEBUG] Loaded " + availableSeats.size() + " available seats");
                    }
                });
            } catch (Exception e) {
                System.out.println("[DEBUG] Error in seat generation: " + e.getMessage());
                e.printStackTrace();
                Platform.runLater(() -> {
                    seatNumberComboBox.setItems(FXCollections.observableArrayList());
                    statusLabel.setText("Error loading seats");
                });
            }
        });
    }

    private ObservableList<String> generateSeats(String seatClass, String seatType) {
        ObservableList<String> seats = FXCollections.observableArrayList();

        int startSeat, endSeat;
        String seatPrefix = "";

        switch (seatClass.toLowerCase()) {
            case "economy":
                startSeat = 1;
                endSeat = 30;
                seatPrefix = "E";
                break;
            case "executive":
                startSeat = 31;
                endSeat = 40;
                seatPrefix = "X";
                break;
            case "business":
                startSeat = 41;
                endSeat = 48;
                seatPrefix = "B";
                break;
            case "first":
                startSeat = 49;
                endSeat = 52;
                seatPrefix = "F";
                break;
            default:
                startSeat = 1;
                endSeat = 10;
                seatPrefix = "G";
        }

        for (int i = startSeat; i <= endSeat; i++) {
            String seatNumber;
            switch (seatType.toLowerCase()) {
                case "window":
                    seatNumber = seatPrefix + i + "A";
                    break;
                case "aisle":
                    seatNumber = seatPrefix + i + "B";
                    break;
                case "middle":
                    seatNumber = seatPrefix + i + "C";
                    break;
                default:
                    seatNumber = seatPrefix + i + "A";
            }
            seats.add(seatNumber);
        }

        System.out.println("[DEBUG] Generated " + seats.size() + " seats for " + seatClass + " " + seatType);
        return seats;
    }

    private ObservableList<String> checkReservedSeats(String flightCode, LocalDate travelDate, ObservableList<String> allSeats) {
        ObservableList<String> availableSeats = FXCollections.observableArrayList(allSeats);

        final String sql = "SELECT seat_number FROM reservations WHERE flight_number = ? AND travel_date = ? AND status = 'CONFIRMED'";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) {
                System.out.println("[DEBUG] No database connection, returning all seats as available");
                return availableSeats;
            }

            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, flightCode);
                stmt.setDate(2, java.sql.Date.valueOf(travelDate));

                try (ResultSet rs = stmt.executeQuery()) {
                    int reservedCount = 0;
                    while (rs.next()) {
                        String reservedSeat = rs.getString("seat_number");
                        if (availableSeats.remove(reservedSeat)) {
                            reservedCount++;
                            System.out.println("[DEBUG] Seat " + reservedSeat + " is already reserved");
                        }
                    }
                    System.out.println("[DEBUG] Found " + reservedCount + " reserved seats, " + availableSeats.size() + " seats available");
                }
            }
        } catch (SQLException e) {
            System.out.println("[DEBUG] Error checking reserved seats: " + e.getMessage());
            return FXCollections.observableArrayList(allSeats);
        }

        return availableSeats;
    }

    private void updateAvailableSeats() {
        String flightSelection = flightComboBox.getValue();
        if (flightSelection == null || travelDateField.getValue() == null) {
            Platform.runLater(() -> availableSeatsLabel.setText("Select flight and date"));
            return;
        }

        final String flightCode = extractFlightCode(flightSelection);

        executor.execute(() -> {
            try {
                int totalAvailable = calculateTotalAvailableSeats(flightCode, travelDateField.getValue());

                Platform.runLater(() -> {
                    if (totalAvailable > 0) {
                        availableSeatsLabel.setText(totalAvailable + " total seats available");
                    } else {
                        availableSeatsLabel.setText("No seats available");
                    }
                });
            } catch (Exception e) {
                System.out.println("[DEBUG] Error counting available seats: " + e.getMessage());
                Platform.runLater(() -> availableSeatsLabel.setText("Seats available"));
            }
        });
    }

    private int calculateTotalAvailableSeats(String flightCode, LocalDate travelDate) {
        try {
            ObservableList<String> allEconomySeats = generateSeats("Economy", "Window");
            allEconomySeats.addAll(generateSeats("Economy", "Aisle"));
            allEconomySeats.addAll(generateSeats("Economy", "Middle"));

            ObservableList<String> allExecutiveSeats = generateSeats("Executive", "Window");
            allExecutiveSeats.addAll(generateSeats("Executive", "Aisle"));
            allExecutiveSeats.addAll(generateSeats("Executive", "Middle"));

            ObservableList<String> allBusinessSeats = generateSeats("Business", "Window");
            allBusinessSeats.addAll(generateSeats("Business", "Aisle"));
            allBusinessSeats.addAll(generateSeats("Business", "Middle"));

            ObservableList<String> allFirstSeats = generateSeats("First", "Window");
            allFirstSeats.addAll(generateSeats("First", "Aisle"));

            ObservableList<String> allSeats = FXCollections.observableArrayList();
            allSeats.addAll(allEconomySeats);
            allSeats.addAll(allExecutiveSeats);
            allSeats.addAll(allBusinessSeats);
            allSeats.addAll(allFirstSeats);

            ObservableList<String> availableSeats = checkReservedSeats(flightCode, travelDate, allSeats);

            System.out.println("[DEBUG] Total available seats: " + availableSeats.size());
            return availableSeats.size();

        } catch (Exception e) {
            System.out.println("[DEBUG] Error in total seat calculation: " + e.getMessage());
            return 50;
        }
    }

    // --------------------------
    // Actions: Calculate, Make Reservation
    // --------------------------

    @FXML
    private void handleCalculateFare() {
        if (!validateFormForFareCalculation()) {
            showAlert("Validation Error", "Please select flight and class.");
            return;
        }

        showProgress(true);
        executor.execute(() -> {
            try {
                String flightCode = extractFlightCode(flightComboBox.getValue());
                String seatClass = seatClassComboBox.getValue();
                String classCode = mapSeatClassToCode(seatClass);

                System.out.println("[DEBUG] Calculating fare for flight: " + flightCode + ", class: " + classCode);

                double baseFare = calculateBaseFare(seatClass);

                if (baseFare <= 0) {
                    Platform.runLater(() -> {
                        showProgress(false);
                        showAlert("Fare Error", "Unable to calculate fare. No fare information found for the selected flight and class.");
                        statusLabel.setText("Fare calculation failed - no fare data");
                    });
                    return;
                }

                String concessionType = concessionTypeLabel.getText();
                double concession = calculateConcessionDiscount(concessionType, baseFare);
                double finalFare = baseFare - concession;

                Platform.runLater(() -> {
                    updateFareLabels(baseFare, concession, finalFare);
                    showProgress(false);
                    statusLabel.setText("Fare calculated from database");
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Fare calculation failed: " + e.getMessage());
                });
            }
        });
    }

    @FXML
    private void handleMakeReservation() {
        if (!validateForm()) {
            return;
        }

        double baseFare = parseCurrency(baseFareLabel.getText());
        if (baseFare <= 0) {
            showAlert("Fare Error", "Cannot make reservation. Invalid fare amount. Please calculate fare first.");
            return;
        }

        showProgress(true);
        statusLabel.setText("Creating reservation...");
        executor.execute(() -> {
            try {
                String pnr = saveReservationToDatabase();
                final String p = pnr;
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Success", "Reservation created successfully!\nPNR: " + p +
                            "\nFlight: " + extractFlightCode(flightComboBox.getValue()) +
                            "\nSeat: " + seatNumberComboBox.getValue() +
                            "\nTotal Fare: " + finalFareLabel.getText());
                    clearForm();
                    statusLabel.setText("Reservation created successfully");

                    loadReservationsIntoTable();
                });
            } catch (SQLException e) {
                System.out.println("[DEBUG] Error creating reservation: " + e.getMessage());
                e.printStackTrace();
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Database Error", "Failed to save reservation: " + e.getMessage() +
                            "\n\nPlease make sure the reservations table exists in the database.");
                    statusLabel.setText("Error creating reservation");
                });
            }
        });
    }

    private String saveReservationToDatabase() throws SQLException {
        String pnr = "PNR" + System.currentTimeMillis();
        final String insertSql =
                "INSERT INTO reservations (pnr, customer_id, flight_number, travel_date, seat_class, seat_type, seat_number, concession_type, base_fare, concession_amount, final_fare, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn == null) throw new SQLException("Database connection is null");

            try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
                stmt.setString(1, pnr);
                stmt.setString(2, extractCustomerId(customerComboBox.getValue()));
                stmt.setString(3, extractFlightCode(flightComboBox.getValue()));
                stmt.setDate(4, java.sql.Date.valueOf(travelDateField.getValue()));
                stmt.setString(5, seatClassComboBox.getValue());
                stmt.setString(6, seatTypeComboBox.getValue());
                stmt.setString(7, seatNumberComboBox.getValue());
                stmt.setString(8, concessionTypeLabel.getText());
                stmt.setDouble(9, parseCurrency(baseFareLabel.getText()));
                stmt.setDouble(10, parseCurrency(concessionAmountLabel.getText()));
                stmt.setDouble(11, parseCurrency(finalFareLabel.getText()));
                stmt.setString(12, "CONFIRMED");

                int rows = stmt.executeUpdate();
                if (rows <= 0) throw new SQLException("No rows inserted for reservation");

                System.out.println("[DEBUG] Reservation created with PNR: " + pnr + " and seat: " + seatNumberComboBox.getValue());
            }
        }

        return pnr;
    }

    // --------------------------
    // Search & Refresh
    // --------------------------

    @FXML
    private void handleSearch() {
        String txt = searchField.getText() != null ? searchField.getText().trim() : "";
        if (txt.isEmpty()) {
            showAlert("Search Error", "Please enter PNR or customer id to search.");
            searchField.requestFocus();
            return;
        }
        searchReservations(txt);
    }

    private void searchReservations(String searchText) {
        executor.execute(() -> {
            final String sql =
                    "SELECT r.pnr, r.customer_id, r.flight_number, r.travel_date, r.seat_number, r.final_fare, r.status " +
                            "FROM reservations r WHERE r.pnr = ? OR r.customer_id = ? ORDER BY r.travel_date DESC";
            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn == null) throw new SQLException("Database connection is null");
                try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                    stmt.setString(1, searchText);
                    stmt.setString(2, searchText);
                    try (ResultSet rs = stmt.executeQuery()) {
                        StringBuilder sb = new StringBuilder();
                        int found = 0;
                        while (rs.next()) {
                            found++;
                            sb.append("PNR: ").append(rs.getString("pnr")).append("\n")
                                    .append("Customer ID: ").append(rs.getString("customer_id")).append("\n")
                                    .append("Flight: ").append(rs.getString("flight_number")).append("\n")
                                    .append("Date: ").append(rs.getDate("travel_date")).append("\n")
                                    .append("Seat: ").append(rs.getString("seat_number")).append("\n")
                                    .append("Fare: M").append(String.format("%.2f", rs.getDouble("final_fare"))).append("\n")
                                    .append("Status: ").append(rs.getString("status")).append("\n\n");
                        }
                        final int fcount = found;
                        final String resultText = sb.toString();
                        Platform.runLater(() -> {
                            if (fcount > 0) {
                                showAlert("Search Results", "Found " + fcount + " reservation(s):\n\n" + resultText);
                            } else {
                                showAlert("Search Results", "No reservations found for: " + searchText);
                            }
                            statusLabel.setText("Search finished");
                        });
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    showAlert("Search Error", "Failed to search reservations: " + e.getMessage());
                    statusLabel.setText("Search failed");
                });
            }
        });
    }

    @FXML
    private void handleRefresh() {
        loadCustomersFromDatabase();
        loadFlightsFromDatabase();
        updateAvailableSeats();
        loadReservationsIntoTable();
        statusLabel.setText("Refreshed");
    }

    // --------------------------
    // Utilities & helpers
    // --------------------------

    private String extractFlightCode(String flightSelection) {
        if (flightSelection != null && flightSelection.contains(" - ")) {
            return flightSelection.split(" - ")[0].trim();
        }
        return flightSelection;
    }

    private double parseCurrency(String text) {
        if (text == null) return 0.0;
        String cleaned = text.replace("M", "").replace("$", "").replace(",", "").replace("(", "").replace(")", "").trim();
        cleaned = cleaned.replaceFirst("^-\\s*", "-");
        cleaned = cleaned.replaceFirst("^-\\$", "-");
        cleaned = cleaned.replaceFirst("^-\\R", "-");
        cleaned = cleaned.replaceFirst("^-", "");
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            try {
                String digits = text.replaceAll("[^0-9.\\-]", "");
                return digits.isEmpty() ? 0.0 : Double.parseDouble(digits);
            } catch (Exception ex) {
                return 0.0;
            }
        }
    }

    private double calculateConcessionDiscount(String concession, double baseFare) {
        if (concession == null) return 0.0;
        switch (concession) {
            case "Student": return baseFare * 0.50;
            case "Senior Citizen": return baseFare * 0.15;
            case "Cancer Patient": return baseFare * 0.20;
            case "Military": return baseFare * 0.25;
            default: return 0.0;
        }
    }

    private void updateFareLabels(double baseFare, double concession, double finalFare) {
        baseFareLabel.setText(String.format("M%.2f", baseFare));
        concessionAmountLabel.setText(String.format("-M%.2f", concession));
        finalFareLabel.setText(String.format("M%.2f", finalFare));
    }

    private boolean validateFormForFareCalculation() {
        return flightComboBox.getValue() != null &&
                seatClassComboBox.getValue() != null;
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();
        if (customerComboBox.getValue() == null) errors.append("• Customer selection is required\n");
        if (flightComboBox.getValue() == null) errors.append("• Flight selection is required\n");
        if (travelDateField.getValue() == null) errors.append("• Travel date is required\n");
        if (seatClassComboBox.getValue() == null) errors.append("• Seat class is required\n");
        if (seatTypeComboBox.getValue() == null) errors.append("• Seat type is required\n");
        if (seatNumberComboBox.getValue() == null) errors.append("• Seat number is required\n");

        double baseFare = parseCurrency(baseFareLabel.getText());
        if (baseFare <= 0) {
            errors.append("• Valid fare calculation is required\n");
        }

        if (errors.length() > 0) {
            showAlert("Validation Error", "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }
        return true;
    }

    private void clearForm() {
        customerComboBox.setValue(null);
        flightComboBox.setValue(null);
        travelDateField.setValue(null);
        seatClassComboBox.setValue(null);
        seatTypeComboBox.setValue(null);
        seatNumberComboBox.setValue(null);
        concessionTypeLabel.setText("None");
        updateFareLabels(0.0, 0.0, 0.0);
        availableSeatsLabel.setText("Select flight and date");
        searchField.clear();
    }

    private void showProgress(boolean show) {
        Platform.runLater(() -> {
            progressIndicator.setVisible(show);
            progressBar.setVisible(show);
            progressIndicator.setProgress(show ? -1 : 0);
            progressBar.setProgress(show ? -1 : 0);
        });
    }

    private void setupVisualEffects() {
        try {
            FadeTransition fade = new FadeTransition(Duration.seconds(1.5), makeReservationButton);
            fade.setFromValue(1.0);
            fade.setToValue(0.3);
            fade.setCycleCount(FadeTransition.INDEFINITE);
            fade.setAutoReverse(true);
            fade.play();
        } catch (Exception e) {
            // ignore if UI control not ready yet
        }
    }

    private void testDatabaseConnection() {
        executor.execute(() -> {
            try {
                boolean connected = DatabaseConnection.testConnection();
                Platform.runLater(() -> connectionStatus.setText(connected ? "Database: Connected ✓" : "Database: Error ✗"));
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> connectionStatus.setText("Database: Error ✗"));
            }
        });
    }

    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.setTitle(title);
            a.setHeaderText(null);
            a.setContentText(message);
            a.showAndWait();
        });
    }

    @FXML
    private void handleClearForm() {
        clearForm();
        statusLabel.setText("Form cleared");
    }

    @FXML
    private void handleExit() {
        executor.shutdownNow();
        Platform.exit();
    }
}