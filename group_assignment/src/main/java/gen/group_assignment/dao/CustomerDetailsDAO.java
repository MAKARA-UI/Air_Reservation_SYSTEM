package gen.group_assignment.dao;

import gen.group_assignment.model.CustomerDetails;
import gen.group_assignment.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDetailsDAO {
    // INSERT CUSTOMER
    public boolean insertCustomer(CustomerDetails customer) {
        String sql = "INSERT INTO customer_details (t_date, cust_name, father_name, gender, dob, " +
                "address, tel_no, profession, security, concession) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for INSERT");
                return false;
            }

            stmt.setDate(1, Date.valueOf(customer.getTravelDate()));
            stmt.setString(2, customer.getCustName());
            stmt.setString(3, customer.getFatherName());
            stmt.setString(4, customer.getGender());
            stmt.setDate(5, Date.valueOf(customer.getDob()));
            stmt.setString(6, customer.getAddress());
            stmt.setString(7, customer.getTelNo());
            stmt.setString(8, customer.getProfession());
            stmt.setString(9, customer.getSecurity());
            stmt.setString(10, customer.getConcession());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("INSERT: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error inserting customer: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    // UPDATE CUSTOMER
    public boolean updateCustomer(CustomerDetails customer) {
        String sql = "UPDATE customer_details SET t_date=?, cust_name=?, father_name=?, gender=?, dob=?, " +
                "address=?, tel_no=?, profession=?, security=?, concession=? WHERE cust_id=?";

        System.out.println("Executing UPDATE for customer ID: " + customer.getCustId());

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for UPDATE");
                return false;
            }

            stmt.setDate(1, Date.valueOf(customer.getTravelDate()));
            stmt.setString(2, customer.getCustName());
            stmt.setString(3, customer.getFatherName());
            stmt.setString(4, customer.getGender());
            stmt.setDate(5, Date.valueOf(customer.getDob()));
            stmt.setString(6, customer.getAddress());
            stmt.setString(7, customer.getTelNo());
            stmt.setString(8, customer.getProfession());
            stmt.setString(9, customer.getSecurity());
            stmt.setString(10, customer.getConcession());
            stmt.setInt(11, customer.getCustId());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("UPDATE: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error updating customer: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    // DELETE CUSTOMER
    public boolean deleteCustomer(int custId) {
        String sql = "DELETE FROM customer_details WHERE cust_id=?";

        System.out.println("Executing DELETE for customer ID: " + custId);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for DELETE");
                return false;
            }
            stmt.setInt(1, custId);
            int rowsAffected = stmt.executeUpdate();
            System.out.println("DELETE: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error deleting customer: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    // GET CUSTOMER BY ID
    public CustomerDetails getCustomerById(int custId) {
        String sql = "SELECT * FROM customer_details WHERE cust_id=?";
        CustomerDetails customer = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET_BY_ID");
                return null;
            }

            stmt.setInt(1, custId);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                customer = extractCustomer(rs);
            }

        } catch (SQLException e) {
            System.out.println("Error fetching customer by ID: " + e.getMessage());
            e.printStackTrace();
        }

        return customer;
    }
    // GET ALL CUSTOMERS
    public List<CustomerDetails> getAllCustomers() {
        List<CustomerDetails> list = new ArrayList<>();
        String sql = "SELECT * FROM customer_details ORDER BY cust_id";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET_ALL");
                return list;
            }

            while (rs.next()) {
                list.add(extractCustomer(rs));
            }

        } catch (SQLException e) {
            System.out.println("Error fetching all customers: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("Retrieved " + list.size() + " customers from database");
        return list;
    }
    // HELPER METHOD TO MAP RESULTSET → OBJECT
    private CustomerDetails extractCustomer(ResultSet rs) throws SQLException {
        CustomerDetails c = new CustomerDetails();

        c.setCustId(rs.getInt("cust_id"));

        // Handle possible null dates
        Date travelDate = rs.getDate("t_date");
        if (travelDate != null) {
            c.setTravelDate(travelDate.toLocalDate());
        }

        c.setCustName(rs.getString("cust_name"));
        c.setFatherName(rs.getString("father_name"));
        c.setGender(rs.getString("gender"));

        Date dob = rs.getDate("dob");
        if (dob != null) {
            c.setDob(dob.toLocalDate());
        }

        c.setAddress(rs.getString("address"));
        c.setTelNo(rs.getString("tel_no"));
        c.setProfession(rs.getString("profession"));
        c.setSecurity(rs.getString("security"));
        c.setConcession(rs.getString("concession"));

        return c;
    }
}