package gen.group_assignment;

import gen.group_assignment.dao.CustomerDetailsDAO;
import gen.group_assignment.model.CustomerDetails;
import gen.group_assignment.util.DatabaseConnection;

import java.time.LocalDate;

public class TestDatabase {
    public static void main(String[] args) {
        // Test connection
        if (DatabaseConnection.testConnection()) {
            System.out.println("Database connection successful!");
        } else {
            System.out.println("Database connection failed!");
            return;
        }
        // Test DAO operations
        CustomerDetailsDAO dao = new CustomerDetailsDAO();
        // Get all customers
        System.out.println("All customers:");
        dao.getAllCustomers().forEach(System.out::println);
    }
}