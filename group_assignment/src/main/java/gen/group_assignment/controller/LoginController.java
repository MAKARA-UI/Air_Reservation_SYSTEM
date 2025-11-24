package gen.group_assignment.controller;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Button cancelButton;
    @FXML private VBox loginBox;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupVisualEffects();
        setupEventHandlers();

        // Set initial focus
        Platform.runLater(() -> usernameField.requestFocus());
    }

    private void setupVisualEffects() {
        // Add shadow effect to login box
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.rgb(0, 0, 0, 0.3));
        shadow.setRadius(20);
        shadow.setOffsetX(0);
        shadow.setOffsetY(5);
        loginBox.setEffect(shadow);

        // Add hover effects to buttons
        loginButton.setOnMouseEntered(e -> {
            loginButton.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold;");
        });
        loginButton.setOnMouseExited(e -> {
            loginButton.setStyle("-fx-background-color: #3b82f6; -fx-text-fill: white; -fx-font-weight: bold;");
        });

        cancelButton.setOnMouseEntered(e -> {
            cancelButton.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: bold;");
        });
        cancelButton.setOnMouseExited(e -> {
            cancelButton.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-weight: bold;");
        });
    }

    private void setupEventHandlers() {
        // Enter key support
        usernameField.setOnKeyPressed(this::handleKeyPress);
        passwordField.setOnKeyPressed(this::handleKeyPress);

        // Login button action
        loginButton.setOnAction(e -> handleLogin());

        // Cancel button action
        cancelButton.setOnAction(e -> handleCancel());
    }

    @FXML
    private void handleKeyPress(KeyEvent event) {
        if (event.getCode() == KeyCode.ENTER) {
            if (event.getSource() == usernameField) {
                passwordField.requestFocus();
            } else if (event.getSource() == passwordField) {
                handleLogin();
            }
        }
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        // Validate inputs
        if (username.isEmpty() || password.isEmpty()) {
            showAlert("Login Error", "Please enter both username and password.");
            shakeLoginBox();
            return;
        }

        // For demo - any non-empty credentials work
        if (!username.isEmpty() && !password.isEmpty()) {
            // Successful login
            showSuccessAndOpenDashboard();
        } else {
            showAlert("Login Failed", "Please enter valid credentials.");
            shakeLoginBox();
            passwordField.clear();
            passwordField.requestFocus();
        }
    }

    private void showSuccessAndOpenDashboard() {
        try {
            // Close login window first
            Stage loginStage = (Stage) loginButton.getScene().getWindow();
            loginStage.close();

            // Open dashboard window
            openDashboard();

        } catch (Exception e) {
            showAlert("Error", "Failed to open dashboard: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void openDashboard() {
        try {
            // Load dashboard FXML
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/gen/group_assignment/dashboard.fxml"));
            Parent root = loader.load();

            // Create new stage for dashboard
            Stage dashboardStage = new Stage();
            dashboardStage.setTitle("MATSEPE Airline Reservation System - Dashboard");

            // Set scene with your preferred dimensions
            Scene scene = new Scene(root, 1000, 700);
            dashboardStage.setScene(scene);

            // Set minimum size
            dashboardStage.setMinWidth(1000);
            dashboardStage.setMinHeight(700);

            // Show the dashboard
            dashboardStage.show();

            // Optional: Center the window on screen
            dashboardStage.centerOnScreen();

        } catch (Exception e) {
            showAlert("Error", "Cannot load dashboard: " + e.getMessage());
            e.printStackTrace();

            // If dashboard fails, reopen login
            try {
                Stage loginStage = new Stage();
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/gen/group_assignment/login.fxml"));
                Parent root = loader.load();
                loginStage.setScene(new Scene(root));
                loginStage.setTitle("MATSEPE Airlines - Login");
                loginStage.show();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    @FXML
    private void handleCancel() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Exit Application");
        alert.setHeaderText("Are you sure you want to exit?");
        alert.setContentText("Any unsaved data will be lost.");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                System.exit(0);
            }
        });
    }

    @FXML
    private void handleForgotPassword() {
        showAlert("Forgot Password",
                "Please contact system administrator for assistance with your login credentials.\n\n" +
                        "For demo purposes, enter any username and password (both fields must not be empty).");
    }

    private void shakeLoginBox() {
        // Create a simple shake animation
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.millis(0), new KeyValue(loginBox.translateXProperty(), 0)),
                new KeyFrame(Duration.millis(100), new KeyValue(loginBox.translateXProperty(), -10)),
                new KeyFrame(Duration.millis(200), new KeyValue(loginBox.translateXProperty(), 10)),
                new KeyFrame(Duration.millis(300), new KeyValue(loginBox.translateXProperty(), -10)),
                new KeyFrame(Duration.millis(400), new KeyValue(loginBox.translateXProperty(), 10)),
                new KeyFrame(Duration.millis(500), new KeyValue(loginBox.translateXProperty(), 0))
        );
        timeline.play();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Method to clear fields (can be called externally if needed)
    public void clearFields() {
        usernameField.clear();
        passwordField.clear();
        usernameField.requestFocus();
    }
}