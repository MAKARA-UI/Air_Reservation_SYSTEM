package gen.group_assignment.dao;

import gen.group_assignment.model.FlightInformation;
import gen.group_assignment.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FlightInformationDAO {

    // -----------------------------------------------------------
    // INSERT FLIGHT
    // -----------------------------------------------------------
    public boolean insertFlight(FlightInformation flight) {
        String sql = "INSERT INTO flight_information (f_code, f_name, c_code, t_exe_seatno, t_eco_seatno) " +
                "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for INSERT flight");
                return false;
            }

            stmt.setString(1, flight.getFlightCode());
            stmt.setString(2, flight.getFlightName());
            stmt.setString(3, flight.getClassCode());
            stmt.setInt(4, flight.getTotalExecutiveSeats());
            stmt.setInt(5, flight.getTotalEconomicSeats());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("INSERT FLIGHT: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error inserting flight: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // -----------------------------------------------------------
    // UPDATE FLIGHT
    // -----------------------------------------------------------
    public boolean updateFlight(FlightInformation flight) {
        String sql = "UPDATE flight_information SET f_name=?, c_code=?, t_exe_seatno=?, t_eco_seatno=? " +
                "WHERE f_code=?";

        System.out.println("Executing UPDATE for flight code: " + flight.getFlightCode());

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for UPDATE flight");
                return false;
            }

            stmt.setString(1, flight.getFlightName());
            stmt.setString(2, flight.getClassCode());
            stmt.setInt(3, flight.getTotalExecutiveSeats());
            stmt.setInt(4, flight.getTotalEconomicSeats());
            stmt.setString(5, flight.getFlightCode());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("UPDATE FLIGHT: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error updating flight: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // -----------------------------------------------------------
    // DELETE FLIGHT
    // -----------------------------------------------------------
    public boolean deleteFlight(String flightCode) {
        String sql = "DELETE FROM flight_information WHERE f_code=?";

        System.out.println("Executing DELETE for flight code: " + flightCode);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for DELETE flight");
                return false;
            }

            stmt.setString(1, flightCode);

            int rowsAffected = stmt.executeUpdate();
            System.out.println("DELETE FLIGHT: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error deleting flight: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // -----------------------------------------------------------
    // GET FLIGHT BY CODE
    // -----------------------------------------------------------
    public FlightInformation getFlightByCode(String flightCode) {
        String sql = "SELECT * FROM flight_information WHERE f_code=?";
        FlightInformation flight = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET flight by code");
                return null;
            }

            stmt.setString(1, flightCode);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                flight = extractFlight(rs);
            }

        } catch (SQLException e) {
            System.out.println("Error fetching flight by code: " + e.getMessage());
            e.printStackTrace();
        }

        return flight;
    }

    // -----------------------------------------------------------
    // GET ALL FLIGHTS
    // -----------------------------------------------------------
    public List<FlightInformation> getAllFlights() {
        List<FlightInformation> list = new ArrayList<>();
        String sql = "SELECT * FROM flight_information ORDER BY f_code";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET_ALL flights");
                return list;
            }

            while (rs.next()) {
                list.add(extractFlight(rs));
            }

        } catch (SQLException e) {
            System.out.println("Error fetching all flights: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("Retrieved " + list.size() + " flights from database");
        return list;
    }

    // -----------------------------------------------------------
    // CHECK IF FLIGHT EXISTS
    // -----------------------------------------------------------
    public boolean flightExists(String flightCode) {
        String sql = "SELECT 1 FROM flight_information WHERE f_code=?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for flight exists check");
                return false;
            }

            stmt.setString(1, flightCode);

            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.out.println("Error checking if flight exists: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // HELPER METHOD TO MAP RESULTSET → OBJECT
    private FlightInformation extractFlight(ResultSet rs) throws SQLException {
        FlightInformation flight = new FlightInformation();

        flight.setFlightCode(rs.getString("f_code"));
        flight.setFlightName(rs.getString("f_name"));
        flight.setClassCode(rs.getString("c_code"));
        flight.setTotalExecutiveSeats(rs.getInt("t_exe_seatno"));
        flight.setTotalEconomicSeats(rs.getInt("t_eco_seatno"));

        return flight;
    }
}