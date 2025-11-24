package gen.group_assignment.dao;

import gen.group_assignment.model.Fare;
import gen.group_assignment.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FareDAO {

    // INSERT FARE
    public boolean insertFare(Fare fare) {
        String sql = "INSERT INTO fare (route_code, s_place, via, d_place, d_time, a_time, f_code, c_code, fare) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for INSERT fare");
                return false;
            }

            stmt.setString(1, fare.getRouteCode());
            stmt.setString(2, fare.getSourcePlace());
            stmt.setString(3, fare.getVia());
            stmt.setString(4, fare.getDestinationPlace());
            stmt.setTimestamp(5, Timestamp.valueOf(fare.getDepartureTime()));
            stmt.setTimestamp(6, Timestamp.valueOf(fare.getArrivalTime()));
            stmt.setString(7, fare.getFlightCode());
            stmt.setString(8, fare.getClassCode());
            stmt.setBigDecimal(9, fare.getFareAmount());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("INSERT FARE: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error inserting fare: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // UPDATE FARE
    public boolean updateFare(Fare fare) {
        String sql = "UPDATE fare SET route_code=?, s_place=?, via=?, d_place=?, d_time=?, " +
                "a_time=?, f_code=?, c_code=?, fare=? WHERE fare_id=?";

        System.out.println("Executing UPDATE for fare ID: " + fare.getFareId());

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for UPDATE fare");
                return false;
            }

            stmt.setString(1, fare.getRouteCode());
            stmt.setString(2, fare.getSourcePlace());
            stmt.setString(3, fare.getVia());
            stmt.setString(4, fare.getDestinationPlace());
            stmt.setTimestamp(5, Timestamp.valueOf(fare.getDepartureTime()));
            stmt.setTimestamp(6, Timestamp.valueOf(fare.getArrivalTime()));
            stmt.setString(7, fare.getFlightCode());
            stmt.setString(8, fare.getClassCode());
            stmt.setBigDecimal(9, fare.getFareAmount());
            stmt.setInt(10, fare.getFareId());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("UPDATE FARE: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error updating fare: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // DELETE FARE
    public boolean deleteFare(int fareId) {
        String sql = "DELETE FROM fare WHERE fare_id=?";

        System.out.println("Executing DELETE for fare ID: " + fareId);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for DELETE fare");
                return false;
            }

            stmt.setInt(1, fareId);

            int rowsAffected = stmt.executeUpdate();
            System.out.println("DELETE FARE: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error deleting fare: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // GET FARE BY ID
    public Fare getFareById(int fareId) {
        String sql = "SELECT * FROM fare WHERE fare_id=?";
        Fare fare = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET fare by ID");
                return null;
            }

            stmt.setInt(1, fareId);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                fare = extractFare(rs);
            }

        } catch (SQLException e) {
            System.out.println("Error fetching fare by ID: " + e.getMessage());
            e.printStackTrace();
        }

        return fare;
    }

    // GET ALL FARES
    public List<Fare> getAllFares() {
        List<Fare> list = new ArrayList<>();
        String sql = "SELECT * FROM fare ORDER BY fare_id";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET_ALL fares");
                return list;
            }

            while (rs.next()) {
                list.add(extractFare(rs));
            }

        } catch (SQLException e) {
            System.out.println("Error fetching all fares: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("Retrieved " + list.size() + " fares from database");
        return list;
    }

    // GET FARES BY FLIGHT CODE
    public List<Fare> getFaresByFlightCode(String flightCode) {
        List<Fare> list = new ArrayList<>();
        String sql = "SELECT * FROM fare WHERE f_code=? ORDER BY fare_id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET fares by flight code");
                return list;
            }

            stmt.setString(1, flightCode);

            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                list.add(extractFare(rs));
            }

        } catch (SQLException e) {
            System.out.println("Error fetching fares by flight code: " + e.getMessage());
            e.printStackTrace();
        }

        return list;
    }

    // CHECK IF ROUTE CODE EXISTS
    public boolean routeCodeExists(String routeCode) {
        String sql = "SELECT 1 FROM fare WHERE route_code=?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for route code exists check");
                return false;
            }

            stmt.setString(1, routeCode);

            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.out.println("Error checking if route code exists: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // GET DISTINCT FLIGHT CODES (for ComboBox)
    public List<String> getAllFlightCodes() {
        List<String> flightCodes = new ArrayList<>();
        String sql = "SELECT DISTINCT f_code FROM flight_information ORDER BY f_code";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET flight codes");
                return flightCodes;
            }

            while (rs.next()) {
                flightCodes.add(rs.getString("f_code"));
            }

        } catch (SQLException e) {
            System.out.println("Error fetching flight codes: " + e.getMessage());
            e.printStackTrace();
        }

        return flightCodes;
    }

    // HELPER METHOD TO MAP RESULTSET → OBJECT
    private Fare extractFare(ResultSet rs) throws SQLException {
        Fare fare = new Fare();

        fare.setFareId(rs.getInt("fare_id"));
        fare.setRouteCode(rs.getString("route_code"));
        fare.setSourcePlace(rs.getString("s_place"));
        fare.setVia(rs.getString("via"));
        fare.setDestinationPlace(rs.getString("d_place"));

        // Handle timestamp conversion
        Timestamp dTime = rs.getTimestamp("d_time");
        if (dTime != null) {
            fare.setDepartureTime(dTime.toLocalDateTime());
        }

        Timestamp aTime = rs.getTimestamp("a_time");
        if (aTime != null) {
            fare.setArrivalTime(aTime.toLocalDateTime());
        }

        fare.setFlightCode(rs.getString("f_code"));
        fare.setClassCode(rs.getString("c_code"));
        fare.setFareAmount(rs.getBigDecimal("fare"));

        return fare;
    }
}