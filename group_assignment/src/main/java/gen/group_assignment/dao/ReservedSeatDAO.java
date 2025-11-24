package gen.group_assignment.dao;

import gen.group_assignment.model.FlightInformation;
import gen.group_assignment.model.ReservedSeat;
import gen.group_assignment.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReservedSeatDAO {

    // GET ALL RESERVED SEATS - Fixed query with actual reservation IDs
    public List<ReservedSeat> getAllReservedSeats() {
        List<ReservedSeat> list = new ArrayList<>();

        // Updated query to get actual reservation IDs for CONFIRMED seats
        String sql = "SELECT " +
                "COALESCE(MIN(CASE WHEN r.status = 'CONFIRMED' THEN r.reservation_id END), " +
                "         MIN(r.reservation_id)) as display_reservation_id, " +
                "r.flight_code, " +
                "r.travel_date, " +
                "SUM(CASE WHEN (r.seat_class = 'economy' OR r.seat_class = 'economic') AND r.status = 'CONFIRMED' THEN 1 ELSE 0 END) as eco_seats, " +
                "SUM(CASE WHEN r.seat_class = 'executive' AND r.status = 'CONFIRMED' THEN 1 ELSE 0 END) as exe_seats, " +
                "SUM(CASE WHEN r.status = 'WAITLISTED' THEN 1 ELSE 0 END) as waitlist_count " +
                "FROM reservation r " +
                "WHERE r.status IN ('CONFIRMED', 'WAITLISTED') " +
                "GROUP BY r.flight_code, r.travel_date " +
                "ORDER BY r.travel_date, r.flight_code";

        System.out.println("DEBUG: Executing reserved seats query...");

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                ReservedSeat reservedSeat = new ReservedSeat();
                // Use actual reservation ID from database, not hardcoded
                reservedSeat.setReservationId(rs.getInt("display_reservation_id"));
                reservedSeat.setFlightCode(rs.getString("flight_code"));

                Date travelDate = rs.getDate("travel_date");
                if (travelDate != null) {
                    reservedSeat.setTravelDate(travelDate.toLocalDate());
                }

                reservedSeat.setTotalReservedEcoSeats(rs.getInt("eco_seats"));
                reservedSeat.setTotalReservedExeSeats(rs.getInt("exe_seats"));
                reservedSeat.setWaitingNumber(rs.getInt("waitlist_count"));
                list.add(reservedSeat);

                System.out.println("DEBUG: Found - Flight: " + reservedSeat.getFlightCode() +
                        ", Date: " + reservedSeat.getTravelDate() +
                        ", Eco: " + reservedSeat.getTotalReservedEcoSeats() +
                        ", Exe: " + reservedSeat.getTotalReservedExeSeats() +
                        ", Waitlist: " + reservedSeat.getWaitingNumber());
            }

            System.out.println("DEBUG: Total reserved seat records found: " + list.size());

        } catch (SQLException e) {
            System.out.println("Error fetching reserved seats: " + e.getMessage());
            e.printStackTrace();
        }

        return list;
    }

    // Alternative method if you want to show individual reservations instead of grouped data
    public List<ReservedSeat> getAllIndividualReservations() {
        List<ReservedSeat> list = new ArrayList<>();

        String sql = "SELECT " +
                "r.reservation_id, " +
                "r.flight_code, " +
                "r.travel_date, " +
                "CASE WHEN (r.seat_class = 'economy' OR r.seat_class = 'economic') AND r.status = 'CONFIRMED' THEN 1 ELSE 0 END as eco_seats, " +
                "CASE WHEN r.seat_class = 'executive' AND r.status = 'CONFIRMED' THEN 1 ELSE 0 END as exe_seats, " +
                "CASE WHEN r.status = 'WAITLISTED' THEN 1 ELSE 0 END as waitlist_count " +
                "FROM reservation r " +
                "WHERE r.status IN ('CONFIRMED', 'WAITLISTED') " +
                "ORDER BY r.travel_date, r.flight_code, r.reservation_id";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                ReservedSeat reservedSeat = new ReservedSeat();
                reservedSeat.setReservationId(rs.getInt("reservation_id")); // Actual reservation ID
                reservedSeat.setFlightCode(rs.getString("flight_code"));

                Date travelDate = rs.getDate("travel_date");
                if (travelDate != null) {
                    reservedSeat.setTravelDate(travelDate.toLocalDate());
                }

                reservedSeat.setTotalReservedEcoSeats(rs.getInt("eco_seats"));
                reservedSeat.setTotalReservedExeSeats(rs.getInt("exe_seats"));
                reservedSeat.setWaitingNumber(rs.getInt("waitlist_count"));
                list.add(reservedSeat);
            }

        } catch (SQLException e) {
            System.out.println("Error fetching individual reservations: " + e.getMessage());
            e.printStackTrace();
        }

        return list;
    }

    // GET FLIGHT CAPACITY INFO
    public String getFlightCapacityInfo(String flightCode, LocalDate travelDate) {
        try {
            FlightInformationDAO flightDAO = new FlightInformationDAO();
            FlightInformation flight = flightDAO.getFlightByCode(flightCode);

            if (flight == null) {
                return "Flight not found: " + flightCode;
            }

            int[] counts = getReservationCounts(flightCode, travelDate);
            int availableEco = flight.getTotalEconomicSeats() - counts[0];
            int availableExe = flight.getTotalExecutiveSeats() - counts[1];

            return String.format("Economic: %d/%d available, Executive: %d/%d available, Waitlisted: %d",
                    availableEco, flight.getTotalEconomicSeats(),
                    availableExe, flight.getTotalExecutiveSeats(),
                    counts[2]);

        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    // GET RESERVATION COUNTS FOR A SPECIFIC FLIGHT AND DATE
    public int[] getReservationCounts(String flightCode, LocalDate travelDate) {
        int[] counts = new int[3]; // [confirmed_eco, confirmed_exe, waitlisted]
        String sql = "SELECT seat_class, status, COUNT(*) as count " +
                "FROM reservation WHERE flight_code = ? AND travel_date = ? " +
                "AND status IN ('CONFIRMED', 'WAITLISTED') " +
                "GROUP BY seat_class, status";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, flightCode);
            stmt.setDate(2, Date.valueOf(travelDate));

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String seatClass = rs.getString("seat_class");
                String status = rs.getString("status");
                int count = rs.getInt("count");

                if ("economy".equalsIgnoreCase(seatClass) || "economic".equalsIgnoreCase(seatClass)) {
                    if ("CONFIRMED".equals(status)) {
                        counts[0] = count;
                    } else if ("WAITLISTED".equals(status)) {
                        counts[2] += count;
                    }
                } else if ("executive".equalsIgnoreCase(seatClass)) {
                    if ("CONFIRMED".equals(status)) {
                        counts[1] = count;
                    } else if ("WAITLISTED".equals(status)) {
                        counts[2] += count;
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Error getting reservation counts: " + e.getMessage());
            e.printStackTrace();
        }

        return counts;
    }

    // DEBUG METHOD TO CHECK RAW RESERVATION DATA
    public void debugReservationData() {
        String sql = "SELECT reservation_id, flight_code, travel_date, seat_class, status " +
                "FROM reservation " +
                "WHERE status IN ('CONFIRMED', 'WAITLISTED') " +
                "ORDER BY flight_code, travel_date, reservation_id";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("=== DEBUG: INDIVIDUAL RESERVATION DATA ===");
            while (rs.next()) {
                int reservationId = rs.getInt("reservation_id");
                String flightCode = rs.getString("flight_code");
                Date travelDate = rs.getDate("travel_date");
                String seatClass = rs.getString("seat_class");
                String status = rs.getString("status");

                System.out.println("Reservation ID: " + reservationId +
                        ", Flight: " + flightCode +
                        ", Date: " + travelDate +
                        ", Class: " + seatClass +
                        ", Status: " + status);
            }
            System.out.println("=== END DEBUG ===");

        } catch (SQLException e) {
            System.out.println("Error debugging reservation data: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // INSERT, UPDATE, DELETE methods remain as read-only (return false)
    public boolean insertReservedSeat(ReservedSeat reservedSeat) {
        System.out.println("Reserved seats are automatically calculated from reservations. Use ReservationDAO to make reservations.");
        return false;
    }

    public boolean updateReservedSeat(ReservedSeat reservedSeat) {
        System.out.println("Reserved seats are automatically calculated from reservations. Use ReservationDAO to update reservations.");
        return false;
    }

    public boolean deleteReservedSeat(int reservationId) {
        System.out.println("Reserved seats are automatically calculated from reservations. Use ReservationDAO to cancel reservations.");
        return false;
    }

    // Updated test method without hardcoded expectations
    public void testCalculation() {
        System.out.println("=== TESTING CALCULATION ===");
        debugReservationData();

        List<ReservedSeat> results = getAllReservedSeats();
        System.out.println("Grouped Results:");
        for (ReservedSeat seat : results) {
            System.out.println("Flight: " + seat.getFlightCode() +
                    ", Date: " + seat.getTravelDate() +
                    ", Eco: " + seat.getTotalReservedEcoSeats() +
                    ", Exe: " + seat.getTotalReservedExeSeats() +
                    ", Wait: " + seat.getWaitingNumber() +
                    ", Reservation ID: " + seat.getReservationId());
        }
        System.out.println("=== END TEST ===");
    }
}