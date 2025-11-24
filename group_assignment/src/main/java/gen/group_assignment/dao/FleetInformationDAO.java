package gen.group_assignment.dao;

import gen.group_assignment.model.FleetInformation;
import gen.group_assignment.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class FleetInformationDAO {

    // INSERT FLEET
    public boolean insertFleet(FleetInformation fleet) {
        String sql = "INSERT INTO fleet_information (no_aircraft, club_pre_capacity, eco_capacity, " +
                "engine_type, cruisespeed, air_length, wing_spam) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for INSERT fleet");
                return false;
            }

            stmt.setString(1, fleet.getNoAircraft());
            stmt.setInt(2, fleet.getClubPreCapacity());
            stmt.setInt(3, fleet.getEcoCapacity());
            stmt.setString(4, fleet.getEngineType());
            stmt.setString(5, fleet.getCruiseSpeed());
            stmt.setString(6, fleet.getAirLength());
            stmt.setString(7, fleet.getWingSpan());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("INSERT FLEET: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error inserting fleet: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // UPDATE FLEET
    public boolean updateFleet(FleetInformation fleet) {
        String sql = "UPDATE fleet_information SET no_aircraft=?, club_pre_capacity=?, eco_capacity=?, " +
                "engine_type=?, cruisespeed=?, air_length=?, wing_spam=? " +
                "WHERE aircraft_id=?";

        System.out.println("Executing UPDATE for fleet ID: " + fleet.getAircraftId());

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for UPDATE fleet");
                return false;
            }

            stmt.setString(1, fleet.getNoAircraft());
            stmt.setInt(2, fleet.getClubPreCapacity());
            stmt.setInt(3, fleet.getEcoCapacity());
            stmt.setString(4, fleet.getEngineType());
            stmt.setString(5, fleet.getCruiseSpeed());
            stmt.setString(6, fleet.getAirLength());
            stmt.setString(7, fleet.getWingSpan());
            stmt.setInt(8, fleet.getAircraftId());

            int rowsAffected = stmt.executeUpdate();
            System.out.println("UPDATE FLEET: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error updating fleet: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // DELETE FLEET
    public boolean deleteFleet(int aircraftId) {
        String sql = "DELETE FROM fleet_information WHERE aircraft_id=?";

        System.out.println("Executing DELETE for fleet ID: " + aircraftId);

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for DELETE fleet");
                return false;
            }

            stmt.setInt(1, aircraftId);

            int rowsAffected = stmt.executeUpdate();
            System.out.println("DELETE FLEET: " + rowsAffected + " row(s) affected");
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.out.println("Error deleting fleet: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // GET FLEET BY ID
    public FleetInformation getFleetById(int aircraftId) {
        String sql = "SELECT * FROM fleet_information WHERE aircraft_id=?";
        FleetInformation fleet = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET fleet by ID");
                return null;
            }

            stmt.setInt(1, aircraftId);

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                fleet = extractFleet(rs);
            }

        } catch (SQLException e) {
            System.out.println("Error fetching fleet by ID: " + e.getMessage());
            e.printStackTrace();
        }

        return fleet;
    }

    // GET ALL FLEETS
    public List<FleetInformation> getAllFleets() {
        List<FleetInformation> list = new ArrayList<>();
        String sql = "SELECT * FROM fleet_information ORDER BY aircraft_id";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for GET_ALL fleets");
                return list;
            }

            while (rs.next()) {
                list.add(extractFleet(rs));
            }

        } catch (SQLException e) {
            System.out.println("Error fetching all fleets: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("Retrieved " + list.size() + " fleets from database");
        return list;
    }

    // CHECK IF FLEET EXISTS
    public boolean fleetExists(int aircraftId) {
        String sql = "SELECT 1 FROM fleet_information WHERE aircraft_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (conn == null) {
                System.out.println("Failed to get database connection for fleet exists check");
                return false;
            }

            stmt.setInt(1, aircraftId);

            ResultSet rs = stmt.executeQuery();
            return rs.next();

        } catch (SQLException e) {
            System.out.println("Error checking if fleet exists: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    // HELPER METHOD TO MAP RESULTSET → OBJECT
    private FleetInformation extractFleet(ResultSet rs) throws SQLException {
        FleetInformation fleet = new FleetInformation();

        fleet.setAircraftId(rs.getInt("aircraft_id"));
        fleet.setNoAircraft(rs.getString("no_aircraft"));
        fleet.setClubPreCapacity(rs.getInt("club_pre_capacity"));
        fleet.setEcoCapacity(rs.getInt("eco_capacity"));
        fleet.setEngineType(rs.getString("engine_type"));
        fleet.setCruiseSpeed(rs.getString("cruisespeed"));
        fleet.setAirLength(rs.getString("air_length"));
        fleet.setWingSpan(rs.getString("wing_spam"));

        return fleet;
    }
}