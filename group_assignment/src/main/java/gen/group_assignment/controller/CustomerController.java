package gen.group_assignment.controller;

import gen.group_assignment.dao.CustomerDetailsDAO;
import gen.group_assignment.model.CustomerDetails;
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
import java.time.LocalDate;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CustomerController implements Initializable {

    @FXML private TextField custIdField;
    @FXML private DatePicker travelDateField;
    @FXML private TextField custNameField;
    @FXML private TextField fatherNameField;
    @FXML private ComboBox<String> genderField;
    @FXML private DatePicker dobField;
    @FXML private TextArea addressField;
    @FXML private TextField telNoField;
    @FXML private TextField professionField;
    @FXML private TextField securityField;
    @FXML private ComboBox<String> concessionField;

    @FXML private Button addButton;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;

    @FXML private TableView<CustomerDetails> customerTable;
    @FXML private TableColumn<CustomerDetails, Integer> idCol;
    @FXML private TableColumn<CustomerDetails, String> nameCol;
    @FXML private TableColumn<CustomerDetails, LocalDate> travelDateCol;
    @FXML private TableColumn<CustomerDetails, String> genderCol;
    @FXML private TableColumn<CustomerDetails, String> phoneCol;
    @FXML private TableColumn<CustomerDetails, String> professionCol;
    @FXML private TableColumn<CustomerDetails, String> concessionCol;

    @FXML private ProgressIndicator progressIndicator;
    @FXML private ProgressBar progressBar;
    @FXML private Label statusLabel;
    @FXML private Label connectionStatus;
    @FXML private TextField searchField;
    @FXML private Pagination pagination;

    private CustomerDetailsDAO customerDAO;
    private ObservableList<CustomerDetails> customerList;
    private FilteredList<CustomerDetails> filteredData;
    private SortedList<CustomerDetails> sortedData;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private static final int ROWS_PER_PAGE = 10;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        customerDAO = new CustomerDetailsDAO();
        initializeComboBoxes();
        initializeTableColumns();
        setupTableSelection();
        setupVisualEffects();
        testDatabaseConnection();

        // Load data after connection test
        loadCustomerData();
    }

    private void initializeComboBoxes() {
        // Initialize gender options
        genderField.setItems(FXCollections.observableArrayList(
                "Male", "Female", "Other"
        ));

        // Initialize concession options
        concessionField.setItems(FXCollections.observableArrayList(
                "None", "Student", "Senior Citizen", "Cancer Patient", "Military"
        ));
    }

    private void initializeTableColumns() {
        idCol.setCellValueFactory(new PropertyValueFactory<>("custId"));
        nameCol.setCellValueFactory(new PropertyValueFactory<>("custName"));
        travelDateCol.setCellValueFactory(new PropertyValueFactory<>("travelDate"));
        genderCol.setCellValueFactory(new PropertyValueFactory<>("gender"));
        phoneCol.setCellValueFactory(new PropertyValueFactory<>("telNo"));
        professionCol.setCellValueFactory(new PropertyValueFactory<>("profession"));
        concessionCol.setCellValueFactory(new PropertyValueFactory<>("concession"));

        // Set better column widths
        idCol.setPrefWidth(60);
        nameCol.setPrefWidth(150);
        travelDateCol.setPrefWidth(100);
        genderCol.setPrefWidth(80);
        phoneCol.setPrefWidth(120);
        professionCol.setPrefWidth(120);
        concessionCol.setPrefWidth(120);
    }

    private void loadCustomerData() {
        showProgress(true);
        statusLabel.setText("Loading customer data...");

        executor.execute(() -> {
            try {
                customerList = FXCollections.observableArrayList(customerDAO.getAllCustomers());
                filteredData = new FilteredList<>(customerList, p -> true);
                sortedData = new SortedList<>(filteredData);
                sortedData.comparatorProperty().bind(customerTable.comparatorProperty());

                Platform.runLater(() -> {
                    // Set table items
                    customerTable.setItems(sortedData);

                    showProgress(false);
                    if (customerList.isEmpty()) {
                        statusLabel.setText("No customers found in database");
                    } else {
                        statusLabel.setText("Loaded " + customerList.size() + " customers");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to load customer data: " + e.getMessage());
                    statusLabel.setText("Error loading data");
                    e.printStackTrace();
                });
            }
        });
    }

    private void setupTableSelection() {
        customerTable.getSelectionModel().selectedItemProperty().addListener(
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

    private void populateForm(CustomerDetails customer) {
        custIdField.setText(String.valueOf(customer.getCustId()));
        travelDateField.setValue(customer.getTravelDate());
        custNameField.setText(customer.getCustName());
        fatherNameField.setText(customer.getFatherName());
        genderField.setValue(customer.getGender());
        dobField.setValue(customer.getDob());
        addressField.setText(customer.getAddress());
        telNoField.setText(customer.getTelNo());
        professionField.setText(customer.getProfession());
        securityField.setText(customer.getSecurity());
        concessionField.setValue(customer.getConcession());
    }

    @FXML
    private void handleAddCustomer() {
        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Adding new customer...");

        executor.execute(() -> {
            try {
                CustomerDetails customer = createCustomerFromForm();
                boolean success = customerDAO.insertCustomer(customer);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Customer added successfully!");
                        loadCustomerData(); // Reload data to show the new customer
                        clearForm();
                        statusLabel.setText("Customer added successfully");
                    } else {
                        showAlert("Error", "Failed to add customer");
                        statusLabel.setText("Failed to add customer");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to add customer: " + e.getMessage());
                    statusLabel.setText("Error adding customer");
                    e.printStackTrace();
                });
            }
        });
    }

    @FXML
    private void handleUpdateCustomer() {
        // Debug: Check if we have a customer ID
        System.out.println("Update button clicked. Customer ID: " + custIdField.getText());

        if (custIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a customer to update first.");
            return;
        }

        if (!validateForm()) return;

        showProgress(true);
        statusLabel.setText("Updating customer...");

        executor.execute(() -> {
            try {
                CustomerDetails customer = createCustomerFromForm();
                customer.setCustId(Integer.parseInt(custIdField.getText()));

                // Debug: Print customer data being updated
                System.out.println("Updating customer with ID: " + customer.getCustId());
                System.out.println("Name: " + customer.getCustName());

                boolean success = customerDAO.updateCustomer(customer);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Customer updated successfully!");
                        loadCustomerData(); // Reload data to reflect changes
                        clearForm();
                        statusLabel.setText("Customer updated successfully");
                    } else {
                        showAlert("Error", "Failed to update customer. Please check the console for errors.");
                        statusLabel.setText("Failed to update customer");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to update customer: " + e.getMessage());
                    statusLabel.setText("Error updating customer");
                    e.printStackTrace();
                });
            }
        });
    }

    @FXML
    private void handleDeleteCustomer() {
        // Debug: Check if we have a customer ID
        System.out.println("Delete button clicked. Customer ID: " + custIdField.getText());

        if (custIdField.getText().isEmpty()) {
            showAlert("Error", "Please select a customer to delete first.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete Customer");
        alert.setContentText("Are you sure you want to delete customer ID: " + custIdField.getText() + "?");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                deleteCustomer();
            }
        });
    }

    private void deleteCustomer() {
        showProgress(true);
        statusLabel.setText("Deleting customer...");

        executor.execute(() -> {
            try {
                int custId = Integer.parseInt(custIdField.getText());

                // Debug: Print customer ID being deleted
                System.out.println("Deleting customer with ID: " + custId);

                boolean success = customerDAO.deleteCustomer(custId);

                Platform.runLater(() -> {
                    showProgress(false);
                    if (success) {
                        showAlert("Success", "Customer deleted successfully!");
                        loadCustomerData(); // Reload data to reflect deletion
                        clearForm();
                        statusLabel.setText("Customer deleted successfully");
                    } else {
                        showAlert("Error", "Failed to delete customer. Please check the console for errors.");
                        statusLabel.setText("Failed to delete customer");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showProgress(false);
                    showAlert("Error", "Failed to delete customer: " + e.getMessage());
                    statusLabel.setText("Error deleting customer");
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

            filteredData.setPredicate(customer -> {
                if (customer == null) return false;

                // Check all searchable fields
                boolean matchesName = customer.getCustName() != null &&
                        customer.getCustName().toLowerCase().contains(lowerCaseFilter);
                boolean matchesTel = customer.getTelNo() != null &&
                        customer.getTelNo().toLowerCase().contains(lowerCaseFilter);
                boolean matchesProfession = customer.getProfession() != null &&
                        customer.getProfession().toLowerCase().contains(lowerCaseFilter);
                boolean matchesConcession = customer.getConcession() != null &&
                        customer.getConcession().toLowerCase().contains(lowerCaseFilter);
                boolean matchesGender = customer.getGender() != null &&
                        customer.getGender().toLowerCase().contains(lowerCaseFilter);
                boolean matchesId = String.valueOf(customer.getCustId()).contains(lowerCaseFilter);

                return matchesName || matchesTel || matchesProfession ||
                        matchesConcession || matchesGender || matchesId;
            });

            // Update status with search results
            int resultCount = filteredData.size();
            if (resultCount == 0) {
                statusLabel.setText("No customers found for: '" + searchText + "'");
                showAlert("No Results", "No customers found matching your search: '" + searchText + "'");
            } else {
                statusLabel.setText("Found " + resultCount + " customers for: '" + searchText + "'");
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadCustomerData();
        searchField.clear();
        statusLabel.setText("Data refreshed");
    }

    @FXML
    private void handleExit() {
        // Just shutdown executor - no need to close connection since we're creating new ones
        executor.shutdown();
        Platform.exit();
    }

    private CustomerDetails createCustomerFromForm() {
        CustomerDetails customer = new CustomerDetails();
        customer.setTravelDate(travelDateField.getValue());
        customer.setCustName(custNameField.getText().trim());
        customer.setFatherName(fatherNameField.getText().trim());
        customer.setGender(genderField.getValue());
        customer.setDob(dobField.getValue());
        customer.setAddress(addressField.getText().trim());
        customer.setTelNo(telNoField.getText().trim());
        customer.setProfession(professionField.getText().trim());
        customer.setSecurity(securityField.getText().trim());
        customer.setConcession(concessionField.getValue());
        return customer;
    }

    private boolean validateForm() {
        StringBuilder errors = new StringBuilder();

        if (travelDateField.getValue() == null) {
            errors.append("• Travel date is required\n");
        }
        if (custNameField.getText() == null || custNameField.getText().trim().isEmpty()) {
            errors.append("• Customer name is required\n");
        }
        if (genderField.getValue() == null) {
            errors.append("• Gender is required\n");
        }
        if (dobField.getValue() == null) {
            errors.append("• Date of birth is required\n");
        }
        if (addressField.getText() == null || addressField.getText().trim().isEmpty()) {
            errors.append("• Address is required\n");
        }
        if (telNoField.getText() == null || telNoField.getText().trim().isEmpty()) {
            errors.append("• Telephone number is required\n");
        }
        if (concessionField.getValue() == null) {
            errors.append("• Concession type is required\n");
        }

        if (errors.length() > 0) {
            showAlert("Validation Error", "Please fix the following errors:\n\n" + errors.toString());
            return false;
        }

        return true;
    }

    private void clearForm() {
        custIdField.clear();
        travelDateField.setValue(null);
        custNameField.clear();
        fatherNameField.clear();
        genderField.setValue(null);
        dobField.setValue(null);
        addressField.clear();
        telNoField.clear();
        professionField.clear();
        securityField.clear();
        concessionField.setValue(null);

        customerTable.getSelectionModel().clearSelection();
        updateButton.setDisable(true);
        deleteButton.setDisable(true);
        addButton.setDisable(false);
    }

    private void showProgress(boolean show) {
        Platform.runLater(() -> {
            progressIndicator.setVisible(show);
            progressBar.setVisible(show);
            if (show) {
                progressIndicator.setProgress(-1); // Indeterminate
                progressBar.setProgress(-1); // Indeterminate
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