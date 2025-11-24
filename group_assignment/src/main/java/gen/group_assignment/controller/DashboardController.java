package gen.group_assignment.controller;

import gen.group_assignment.util.DatabaseConnection;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.concurrent.*;

public class DashboardController {

    // FXML Injected UI Elements
    @FXML private Label totalCustomersLabel;
    @FXML private Label flightsTodayLabel;
    @FXML private Label revenueLabel;
    @FXML private Label waitingListLabel;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private Label currentTimeLabel;
    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;

    // Buttons - Added reservedSeatBtn
    @FXML private Button customerBtn, flightBtn, fleetBtn, fareBtn, reservationBtn, cancelBtn, reservedSeatBtn;

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy • HH:mm:ss");

    @FXML
    public void initialize() {
        startLiveClock();
        testDatabaseConnection();
        loadDashboardStats();
        startAutoRefresh();
        setupButtonHoverEffects();
    }

    // Load stats from database with safe queries
    private void loadDashboardStats() {
        showProgress(true);
        statusLabel.setText("Loading statistics...");

        scheduler.submit(() -> {
            try (Connection conn = DatabaseConnection.getConnection()) {
                if (conn == null) {
                    Platform.runLater(() -> {
                        showProgress(false);
                        statusLabel.setText("Database connection failed");
                        statusLabel.setStyle("-fx-text-fill: #dc2626;");
                        setDemoData(); // Show demo data if no connection
                    });
                    return;
                }

                // Get total customers - from customer_details table
                int totalCust = safeCountQuery(conn, "SELECT COUNT(*) FROM customer_details");

                // Get flights count - from flight_information table
                int flightsCount = safeCountQuery(conn, "SELECT COUNT(*) FROM flight_information");

                // Get revenue - from ticket table (sum of fares)
                double revenue = safeSumQuery(conn, "SELECT COALESCE(SUM(fare), 0) FROM ticket WHERE ticket_status = 'CONFIRMED'");

                // Get waiting list - from reservation table (WAITLISTED status)
                int waiting = safeCountQuery(conn, "SELECT COUNT(*) FROM reservation WHERE status = 'WAITLISTED'");

                Platform.runLater(() -> {
                    animateValue(totalCustomersLabel, totalCust);
                    animateValue(flightsTodayLabel, flightsCount);
                    animateRevenue(revenueLabel, revenue);
                    animateValue(waitingListLabel, waiting);

                    showProgress(false);
                    statusLabel.setText("Dashboard updated • " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
                    statusLabel.setStyle("-fx-text-fill: #16a34a;");
                });

            } catch (Exception e) {
                System.out.println("Error loading dashboard stats: " + e.getMessage());
                e.printStackTrace();

                Platform.runLater(() -> {
                    showProgress(false);
                    statusLabel.setText("Using demo data - Check console for errors");
                    statusLabel.setStyle("-fx-text-fill: #f59e0b;");

                    // Set demo data when there's an error
                    setDemoData();
                });
            }
        });
    }

    // Safe count query that handles missing tables
    private int safeCountQuery(Connection conn, String sql) {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            System.out.println("Query failed: " + sql + " - " + e.getMessage());
            return 0; // Return 0 if table doesn't exist or query fails
        }
    }

    // Safe sum query that handles missing tables
    private double safeSumQuery(Connection conn, String sql) {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() ? rs.getDouble(1) : 0.0;
        } catch (SQLException e) {
            System.out.println("Query failed: " + sql + " - " + e.getMessage());
            return 0.0; // Return 0.0 if table doesn't exist or query fails
        }
    }

    // Set demo data when database tables don't exist
    private void setDemoData() {
        totalCustomersLabel.setText("12");
        flightsTodayLabel.setText("8");
        revenueLabel.setText("45,620.00");
        waitingListLabel.setText("3");
    }

    // Generic number animation
    private void animateValue(Label label, int newValue) {
        try {
            String currentText = label.getText().replace(",", "").replace(".00", "").trim();
            int oldValue;

            if (currentText.isEmpty() || !currentText.matches("\\d+")) {
                oldValue = 0;
            } else {
                oldValue = Integer.parseInt(currentText);
            }

            if (oldValue == newValue) return;

            FadeTransition fadeOut = new FadeTransition(Duration.millis(250), label);
            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.3);
            fadeOut.setOnFinished(event -> {
                label.setText(String.valueOf(newValue));

                FadeTransition fadeIn = new FadeTransition(Duration.millis(350), label);
                fadeIn.setFromValue(0.3);
                fadeIn.setToValue(1.0);
                fadeIn.play();
            });
            fadeOut.play();
        } catch (Exception e) {
            // Fallback: just set the value
            label.setText(String.valueOf(newValue));
        }
    }

    // Revenue animation with formatting
    private void animateRevenue(Label label, double newValue) {
        try {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(250), label);
            fadeOut.setFromValue(1.0);
            fadeOut.setToValue(0.3);
            fadeOut.setOnFinished(event -> {
                label.setText(String.format("%,.2f", newValue));

                FadeTransition fadeIn = new FadeTransition(Duration.millis(350), label);
                fadeIn.setFromValue(0.3);
                fadeIn.setToValue(1.0);
                fadeIn.play();
            });
            fadeOut.play();
        } catch (Exception e) {
            // Fallback: just set the value
            label.setText(String.format("%,.2f", newValue));
        }
    }

    // Hover effects for buttons - Updated to include reservedSeatBtn
    private void setupButtonHoverEffects() {
        Button[] buttons = {customerBtn, flightBtn, fleetBtn, fareBtn, reservationBtn, cancelBtn, reservedSeatBtn};

        for (Button btn : buttons) {
            if (btn != null) {
                btn.setOnMouseEntered(e -> {
                    btn.setScaleX(1.05);
                    btn.setScaleY(1.05);
                    btn.setStyle(btn.getStyle() + "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.4), 20, 0.4, 0, 8);");
                });
                btn.setOnMouseExited(e -> {
                    btn.setScaleX(1.0);
                    btn.setScaleY(1.0);
                    // Reset to original style without the enhanced shadow
                    resetButtonStyle(btn);
                });
            }
        }
    }

    // Reset button styles to their original state - Updated for reservedSeatBtn
    private void resetButtonStyle(Button btn) {
        if (btn == customerBtn) {
            btn.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 18; -fx-pref-width: 320; -fx-pref-height: 110; -fx-effect: dropshadow(gaussian, #1e40af, 18, 0.3, 0, 8);");
        } else if (btn == flightBtn) {
            btn.setStyle("-fx-background-color: #14b8a6; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 18; -fx-pref-width: 320; -fx-pref-height: 110; -fx-effect: dropshadow(gaussian, #0d9488, 18, 0.3, 0, 8);");
        } else if (btn == fleetBtn) {
            btn.setStyle("-fx-background-color: linear-gradient(to bottom, #1e3a8a, #1e40af, #2563eb); -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 18; -fx-pref-width: 320; -fx-pref-height: 110; -fx-effect: dropshadow(gaussian, #172554, 20, 0.35, 0, 10);");
        } else if (btn == fareBtn) {
            btn.setStyle("-fx-background-color: #f97316; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 18; -fx-pref-width: 320; -fx-pref-height: 110; -fx-effect: dropshadow(gaussian, #ea580c, 18, 0.3, 0, 8);");
        } else if (btn == reservationBtn) {
            btn.setStyle("-fx-background-color: #a855f7; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 18; -fx-pref-width: 320; -fx-pref-height: 110; -fx-effect: dropshadow(gaussian, #9333ea, 18, 0.3, 0, 8);");
        } else if (btn == cancelBtn) {
            btn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 18; -fx-pref-width: 320; -fx-pref-height: 110; -fx-effect: dropshadow(gaussian, #b91c1c, 20, 0.35, 0, 10);");
        } else if (btn == reservedSeatBtn) {
            btn.setStyle("-fx-background-color: #10b981; -fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold; -fx-background-radius: 18; -fx-pref-width: 320; -fx-pref-height: 110; -fx-effect: dropshadow(gaussian, #059669, 18, 0.3, 0, 8);");
        }
    }

    // Live clock
    private void startLiveClock() {
        scheduler.scheduleAtFixedRate(() -> {
            String time = LocalDateTime.now().format(timeFormatter);
            Platform.runLater(() -> {
                if (currentTimeLabel != null) {
                    currentTimeLabel.setText(time);
                }
            });
        }, 0, 1, TimeUnit.SECONDS);
    }

    // Database connection status
    private void testDatabaseConnection() {
        scheduler.submit(() -> {
            try {
                boolean isConnected = DatabaseConnection.testConnection();
                Platform.runLater(() -> {
                    if (isConnected) {
                        connectionStatus.setText("DATABASE CONNECTED");
                        connectionStatus.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: bold;");
                    } else {
                        connectionStatus.setText("DATABASE OFFLINE");
                        connectionStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    connectionStatus.setText("DATABASE OFFLINE");
                    connectionStatus.setStyle("-fx-text-fill: #dc2626; -fx-font-weight: bold;");
                });
            }
        });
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

    private void startAutoRefresh() {
        scheduler.scheduleAtFixedRate(this::loadDashboardStats, 60, 60, TimeUnit.SECONDS);
    }

    // Navigation Methods - Updated with your actual FXML files
    @FXML private void openCustomerForm()   { openForm("customer_form.fxml", "Customer Management"); }
    @FXML private void openFlightForm()     { openForm("flight_information.fxml", "Flight Information"); }
    @FXML private void openFleetForm()      { openForm("fleet_information.fxml", "Fleet Management"); }
    @FXML private void openFareForm()       { openForm("fare_management.fxml", "Fare & Routes"); }
    @FXML private void openReservation()    { openForm("reservation_form.fxml", "Make Reservation"); }
    @FXML private void openCancellation()   { openForm("cancellation_form.fxml", "Cancellation"); }

    // Add these new navigation methods for Seat and Ticket management
    @FXML private void openSeatManagement() { openForm("seat_management.fxml", "Seat Management"); }
    @FXML private void openTicketManagement() { openForm("ticket_management.fxml", "Ticket Management"); }

    // NEW: Add Reserved Seat Management
    @FXML private void openReservedSeat()   { openForm("reserved_seat.fxml", "Reserved Seat Management"); }

    @FXML private void refreshDashboard() {
        statusLabel.setText("Refreshing...");
        statusLabel.setStyle("-fx-text-fill: #3b82f6;");
        loadDashboardStats();
    }

    private void openForm(String fxmlFile, String title) {
        try {
            statusLabel.setText("Opening " + title + "...");
            statusLabel.setStyle("-fx-text-fill: #3b82f6;");

            // Try to load the FXML file
            Parent root = FXMLLoader.load(
                    Objects.requireNonNull(
                            getClass().getResource("/gen/group_assignment/" + fxmlFile),
                            "FXML file not found: " + fxmlFile
                    )
            );

            Stage stage = new Stage();
            stage.setTitle("MATSEPE Airlines - " + title);
            stage.setScene(new Scene(root));
            stage.setMaximized(true);
            stage.show();

            PauseTransition delay = new PauseTransition(Duration.seconds(1.5));
            delay.setOnFinished(e -> {
                statusLabel.setText(title + " opened successfully");
                statusLabel.setStyle("-fx-text-fill: #16a34a;");
            });
            delay.play();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Navigation Error",
                    "Could not open: " + title + "\n\n" +
                            "Error: " + e.getMessage() + "\n\n" +
                            "Please make sure the file exists:\n" +
                            "src/main/resources/gen/group_assignment/" + fxmlFile);

            statusLabel.setText("Failed to open " + title);
            statusLabel.setStyle("-fx-text-fill: #dc2626;");
        }
    }

    @FXML
    private void handleExit() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Exit System");
        alert.setHeaderText("Confirm Exit");
        alert.setContentText("Are you sure you want to exit MATSEPE Airlines System?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                statusLabel.setText("Shutting down system...");
                statusLabel.setStyle("-fx-text-fill: #dc2626;");

                scheduler.shutdown();
                PauseTransition pause = new PauseTransition(Duration.seconds(1));
                pause.setOnFinished(e -> Platform.exit());
                pause.play();
            }
        });
    }

    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    // Cleanup on close
    public void shutdown() {
        if (!scheduler.isShutdown()) {
            scheduler.shutdownNow();
        }
    }
}