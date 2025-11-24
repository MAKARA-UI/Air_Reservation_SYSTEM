package gen.group_assignment.dao;

import gen.group_assignment.model.FlightInformation;
import gen.group_assignment.model.Reservation;
import gen.group_assignment.util.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReservationDAO {

    private final FlightInformationDAO flightInformationDAO = new FlightInformationDAO();

    // -------------------------------------------------------------
    // INSERT RESERVATION (AUTOMATIC CONCESSION HANDLING)
    // -------------------------------------------------------------
    public String insertReservation(Reservation reservation) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            if (conn == null) {
                System.out.println("ERROR: Database connection is null!");
                return "ERROR: No DB connection";
            }

            conn.setAutoCommit(false);

            System.out.println("=== INSERT RESERVATION START ===");

            // Normalize seat class to match DB values
            String seatClass = normalizeSeatClass(reservation.getSeatClass());
            reservation.setSeatClass(seatClass);

            // Load flight info
            FlightInformation flight = flightInformationDAO.getFlightByCode(reservation.getFlightCode());
            if (flight == null) {
                conn.rollback();
                return "ERROR: Flight not found";
            }

            System.out.println("Flight found: " + flight.getFlightCode());

            // AUTOMATICALLY GET CUSTOMER CONCESSION TYPE
            String concessionType = getCustomerConcessionType(reservation.getCustomerId());
            double baseFare = getBaseFare(reservation.getFlightCode(), seatClass);
            double concessionAmount = calculateConcessionAmount(baseFare, concessionType);
            double finalFare = baseFare - concessionAmount;

            // Set calculated values
            reservation.setConcessionType(concessionType);
            reservation.setConcessionAmount(concessionAmount);
            reservation.setFinalFare(finalFare);
            reservation.setFare(baseFare); // Set the base fare

            System.out.println("Customer Concession: " + concessionType);
            System.out.println("Base Fare: " + baseFare);
            System.out.println("Concession Amount: " + concessionAmount);
            System.out.println("Final Fare: " + finalFare);

            // Load counts
            int[] counts = getReservationCounts(reservation.getFlightCode(), reservation.getTravelDate());
            int ecoConfirmed = counts[0];
            int exeConfirmed = counts[1];
            int waitlistedCount = counts[2];

            System.out.println("Counts → Eco: " + ecoConfirmed +
                    ", Exe: " + exeConfirmed +
                    ", WL: " + waitlistedCount);

            int assignedSeat = 0;
            boolean isWaitlisted = false;

            // ------------------------
            // ECONOMY LOGIC
            // ------------------------
            if (seatClass.equals("economy")) {

                if (ecoConfirmed < flight.getTotalEconomicSeats()) {
                    assignedSeat = assignSeat(conn, reservation.getFlightCode(),
                            reservation.getTravelDate(), "economy");

                    reservation.setStatus("CONFIRMED");
                    System.out.println("Assigned ECONOMY seat: " + assignedSeat);

                } else {
                    assignedSeat = 0;
                    isWaitlisted = true;
                    reservation.setStatus("WAITLISTED");
                    System.out.println("ECONOMY FULL → WAITLISTED");
                }
            }

            // ------------------------
            // EXECUTIVE LOGIC
            // ------------------------
            else if (seatClass.equals("executive")) {

                if (exeConfirmed < flight.getTotalExecutiveSeats()) {

                    assignedSeat = assignSeat(conn, reservation.getFlightCode(),
                            reservation.getTravelDate(), "executive");

                    reservation.setStatus("CONFIRMED");
                    System.out.println("Assigned EXECUTIVE seat: " + assignedSeat);

                } else {
                    assignedSeat = 0;
                    isWaitlisted = true;
                    reservation.setStatus("WAITLISTED");
                    System.out.println("EXECUTIVE FULL → WAITLISTED");
                }

            } else {
                conn.rollback();
                System.out.println("Unknown seat class: " + seatClass);
                return "ERROR: Invalid seat class";
            }

            reservation.setSeatNumber(assignedSeat);

            // Generate PNR
            String pnr = generatePNR();
            reservation.setPnrNumber(pnr);
            System.out.println("Generated PNR: " + pnr);

            // INSERT SQL
            String sql = "INSERT INTO reservation (customer_id, flight_code, seat_class, seat_type, " +
                    "seat_number, travel_date, fare, concession_amount, final_fare, concession_type, " +
                    "status, pnr_number, reservation_date) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

                stmt.setInt(1, reservation.getCustomerId());
                stmt.setString(2, reservation.getFlightCode());
                stmt.setString(3, reservation.getSeatClass());
                stmt.setString(4, reservation.getSeatType());
                stmt.setInt(5, reservation.getSeatNumber());
                stmt.setDate(6, Date.valueOf(reservation.getTravelDate()));
                stmt.setDouble(7, reservation.getFare());
                stmt.setDouble(8, reservation.getConcessionAmount());
                stmt.setDouble(9, reservation.getFinalFare());
                stmt.setString(10, reservation.getConcessionType());
                stmt.setString(11, reservation.getStatus());
                stmt.setString(12, pnr);
                stmt.setTimestamp(13, Timestamp.valueOf(LocalDateTime.now()));

                int rows = stmt.executeUpdate();

                if (rows == 0) {
                    conn.rollback();
                    return "ERROR: Insert failed";
                }

                conn.commit();
                System.out.println("=== INSERT SUCCESS ===");

                return (isWaitlisted ? "WAITLISTED:" : "CONFIRMED:") + pnr;

            } catch (SQLException ex) {
                conn.rollback();
                ex.printStackTrace();
                return "ERROR: " + ex.getMessage();
            }

        } catch (Exception e) {
            e.printStackTrace();
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ignore) {}
            return "ERROR: " + e.getMessage();

        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException ignored) {}
        }
    }

    // -------------------------------------------------------------
    // CALCULATE CONCESSION AMOUNT BASED ON CONCESSION TYPE
    // -------------------------------------------------------------
    private double calculateConcessionAmount(double baseFare, String concessionType) {
        if (concessionType == null) return 0.0;

        switch (concessionType.toLowerCase()) {
            case "student":
                return baseFare * 0.50; // 50% discount for students
            case "senior":
                return baseFare * 0.15; // 15% discount for seniors
            case "military":
                return baseFare * 0.25; // 25% discount for military
            case "child":
                return baseFare * 0.40; // 40% discount for children
            case "none":
            default:
                return 0.0; // No discount
        }
    }

    // -------------------------------------------------------------
    // GET CUSTOMER CONCESSION TYPE (ENHANCED WITH ERROR HANDLING)
    // -------------------------------------------------------------
    public String getCustomerConcessionType(int customerId) {
        String sql = "SELECT concession FROM customer_details WHERE cust_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String concession = rs.getString("concession");
                if (concession != null && !concession.trim().isEmpty()) {
                    return concession.trim();
                }
            } else {
                System.out.println("WARNING: Customer not found with ID: " + customerId);
            }

        } catch (SQLException e) {
            System.out.println("ERROR fetching customer concession: " + e.getMessage());
            e.printStackTrace();
        }

        return "None"; // Default if no concession found
    }

    // -------------------------------------------------------------
    // GET BASE FARE (ENHANCED WITH ERROR HANDLING)
    // -------------------------------------------------------------
    public double getBaseFare(String flightCode, String seatClass) {
        String classCode = mapSeatClassToCode(seatClass);
        String sql = "SELECT fare FROM fare WHERE f_code = ? AND c_code = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, flightCode);
            stmt.setString(2, classCode);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                double fare = rs.getDouble("fare");
                System.out.println("Found base fare: " + fare + " for " + flightCode + " " + classCode);
                return fare;
            } else {
                System.out.println("WARNING: No fare found for flight: " + flightCode + ", class: " + classCode);
                // Return default fares based on class
                return seatClass.equalsIgnoreCase("executive") ? 250.00 : 150.00;
            }

        } catch (SQLException e) {
            System.out.println("ERROR fetching base fare: " + e.getMessage());
            e.printStackTrace();
            // Return default fares based on class
            return seatClass.equalsIgnoreCase("executive") ? 250.00 : 150.00;
        }
    }

    // -------------------------------------------------------------
    // NORMALIZE SEAT CLASS → ALWAYS "economy" or "executive"
    // -------------------------------------------------------------
    private String normalizeSeatClass(String seatClass) {
        if (seatClass == null) return "economy";

        seatClass = seatClass.trim().toLowerCase();

        if (seatClass.startsWith("eco")) return "economy";
        if (seatClass.startsWith("exe")) return "executive";

        return "economy";
    }

    // -------------------------------------------------------------
    // ASSIGN SEAT NUMBER
    // -------------------------------------------------------------
    private int assignSeat(Connection conn, String flightCode, LocalDate date, String seatClass)
            throws SQLException {

        String sql = "SELECT COALESCE(MAX(seat_number), 0) + 1 AS next_seat " +
                "FROM reservation " +
                "WHERE flight_code = ? AND travel_date = ? AND seat_class = ? AND status = 'CONFIRMED'";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, flightCode);
            stmt.setDate(2, Date.valueOf(date));
            stmt.setString(3, seatClass);

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) return rs.getInt("next_seat");
        }

        return 1;
    }

    // -------------------------------------------------------------
    // CANCEL RESERVATION WITH SEAT REASSIGNMENT
    // -------------------------------------------------------------
    public boolean cancelReservation(int reservationId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            if (conn == null) {
                System.out.println("ERROR: DB connection null in cancelReservation");
                return false;
            }
            conn.setAutoCommit(false);

            Reservation reservation = getReservationById(reservationId);
            if (reservation == null) {
                System.out.println("Cancellation failed: reservation not found: " + reservationId);
                conn.rollback();
                return false;
            }

            String updateSql = "UPDATE reservation SET status = 'CANCELLED' WHERE reservation_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(updateSql)) {
                stmt.setInt(1, reservationId);
                int rows = stmt.executeUpdate();
                if (rows == 0) {
                    conn.rollback();
                    System.out.println("Cancellation failed: no rows updated");
                    return false;
                }
            }

            if ("CONFIRMED".equalsIgnoreCase(reservation.getStatus())) {
                assignSeatToWaitlisted(conn, reservation);
            }

            conn.commit();
            System.out.println("Cancellation committed for reservation: " + reservationId);
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            try {
                if (conn != null) conn.rollback();
            } catch (SQLException ignore) {}
            return false;
        } finally {
            try {
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException ignore) {}
        }
    }

    // -------------------------------------------------------------
    // ASSIGN SEAT TO WAITLISTED CUSTOMER (called on cancellation)
    // -------------------------------------------------------------
    private void assignSeatToWaitlisted(Connection conn, Reservation cancelledReservation) throws SQLException {
        String findWaitlistSql = "SELECT reservation_id FROM reservation WHERE flight_code = ? " +
                "AND travel_date = ? AND seat_class = ? AND status = 'WAITLISTED' " +
                "ORDER BY reservation_date ASC LIMIT 1";

        try (PreparedStatement stmt = conn.prepareStatement(findWaitlistSql)) {
            stmt.setString(1, cancelledReservation.getFlightCode());
            stmt.setDate(2, Date.valueOf(cancelledReservation.getTravelDate()));
            stmt.setString(3, cancelledReservation.getSeatClass());

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                int waitlistedReservationId = rs.getInt("reservation_id");
                String updateWaitlistSql = "UPDATE reservation SET status = 'CONFIRMED', seat_number = ? WHERE reservation_id = ?";
                try (PreparedStatement updateStmt = conn.prepareStatement(updateWaitlistSql)) {
                    updateStmt.setInt(1, cancelledReservation.getSeatNumber());
                    updateStmt.setInt(2, waitlistedReservationId);
                    updateStmt.executeUpdate();
                    System.out.println("Assigned seat to waitlisted reservation: " + waitlistedReservationId);
                }
            } else {
                System.out.println("No waitlisted reservations found to promote.");
            }
        }
    }

    // -------------------------------------------------------------
    // GET RESERVATION COUNTS BY FLIGHT AND DATE
    // returns int[] {confirmedEco, confirmedExe, waitlisted}
    // -------------------------------------------------------------
    public int[] getReservationCounts(String flightCode, LocalDate travelDate) {
        int[] counts = new int[3];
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
                int c = rs.getInt("count");

                if ("economy".equalsIgnoreCase(seatClass)) {
                    if ("CONFIRMED".equalsIgnoreCase(status)) counts[0] = c;
                    else if ("WAITLISTED".equalsIgnoreCase(status)) counts[2] += c;
                } else if ("executive".equalsIgnoreCase(seatClass)) {
                    if ("CONFIRMED".equalsIgnoreCase(status)) counts[1] = c;
                    else if ("WAITLISTED".equalsIgnoreCase(status)) counts[2] += c;
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return counts;
    }

    // -------------------------------------------------------------
    // CHECK SEAT AVAILABILITY
    // -------------------------------------------------------------
    public String checkSeatAvailability(String flightCode, LocalDate travelDate, String seatClass) {
        try {
            FlightInformation flight = flightInformationDAO.getFlightByCode(flightCode);
            if (flight == null) return "ERROR: Flight not found";

            int[] counts = getReservationCounts(flightCode, travelDate);
            int confirmed = 0;
            int total = 0;

            seatClass = normalizeSeatClass(seatClass);

            if ("economy".equalsIgnoreCase(seatClass)) {
                confirmed = counts[0];
                total = flight.getTotalEconomicSeats();
            } else if ("executive".equalsIgnoreCase(seatClass)) {
                confirmed = counts[1];
                total = flight.getTotalExecutiveSeats();
            }

            if (confirmed < total) {
                return "AVAILABLE:" + (total - confirmed);
            } else {
                return "WAITLIST";
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "ERROR: " + e.getMessage();
        }
    }

    // -------------------------------------------------------------
    // GET FLIGHT CAPACITY INFORMATION
    // -------------------------------------------------------------
    public String getFlightCapacityInfo(String flightCode, LocalDate travelDate) {
        try {
            FlightInformation flight = flightInformationDAO.getFlightByCode(flightCode);
            if (flight == null) return "Flight not found";

            int[] counts = getReservationCounts(flightCode, travelDate);
            int availableEco = flight.getTotalEconomicSeats() - counts[0];
            int availableExe = flight.getTotalExecutiveSeats() - counts[1];

            return String.format("Economic: %d/%d available, Executive: %d/%d available, Waitlisted: %d",
                    availableEco, flight.getTotalEconomicSeats(),
                    availableExe, flight.getTotalExecutiveSeats(),
                    counts[2]);

        } catch (Exception e) {
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }

    // -------------------------------------------------------------
    // GET ALL FLIGHTS WITH CURRENT CAPACITY
    // -------------------------------------------------------------
    public List<String> getAllFlightsWithCapacity() {
        List<String> flightInfo = new ArrayList<>();
        List<FlightInformation> flights = flightInformationDAO.getAllFlights();

        for (FlightInformation flight : flights) {
            int[] counts = getReservationCounts(flight.getFlightCode(), LocalDate.now());
            int availableEco = flight.getTotalEconomicSeats() - counts[0];
            int availableExe = flight.getTotalExecutiveSeats() - counts[1];

            String info = String.format("%s - %s: Eco(%d/%d) Exe(%d/%d) Waitlist(%d)",
                    flight.getFlightCode(), flight.getFlightName(),
                    availableEco, flight.getTotalEconomicSeats(),
                    availableExe, flight.getTotalExecutiveSeats(),
                    counts[2]);
            flightInfo.add(info);
        }

        return flightInfo;
    }

    // -------------------------------------------------------------
    // GET RESERVATION BY ID
    // -------------------------------------------------------------
    public Reservation getReservationById(int reservationId) {
        String sql = "SELECT * FROM reservation WHERE reservation_id=?";
        Reservation reservation = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, reservationId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) reservation = extractReservation(rs);

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return reservation;
    }

    // -------------------------------------------------------------
    // GET RESERVATIONS BY CUSTOMER
    // -------------------------------------------------------------
    public List<Reservation> getReservationsByCustomer(int customerId) {
        List<Reservation> list = new ArrayList<>();
        String sql = "SELECT * FROM reservation WHERE customer_id=? ORDER BY reservation_date DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, customerId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) list.add(extractReservation(rs));

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }

    // -------------------------------------------------------------
    // GET RESERVATIONS BY FLIGHT AND DATE
    // -------------------------------------------------------------
    public List<Reservation> getReservationsByFlightAndDate(String flightCode, LocalDate travelDate) {
        List<Reservation> list = new ArrayList<>();
        String sql = "SELECT * FROM reservation WHERE flight_code=? AND travel_date=? ORDER BY seat_number";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, flightCode);
            stmt.setDate(2, Date.valueOf(travelDate));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) list.add(extractReservation(rs));

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }

    // -------------------------------------------------------------
    // GET ALL RESERVATIONS
    // -------------------------------------------------------------
    public List<Reservation> getAllReservations() {
        List<Reservation> list = new ArrayList<>();
        String sql = "SELECT * FROM reservation ORDER BY reservation_date DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) list.add(extractReservation(rs));

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }

    // -------------------------------------------------------------
    // UPDATE RESERVATION STATUS
    // -------------------------------------------------------------
    public boolean updateReservationStatus(int reservationId, String status) {
        String sql = "UPDATE reservation SET status=? WHERE reservation_id=?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);
            stmt.setInt(2, reservationId);
            int rows = stmt.executeUpdate();
            return rows > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // -------------------------------------------------------------
    // CHECK IF A SPECIFIC SEAT IS AVAILABLE
    // -------------------------------------------------------------
    public boolean isSeatAvailable(String flightCode, LocalDate travelDate, String seatClass, int seatNumber) {
        String sql = "SELECT 1 FROM reservation WHERE flight_code=? AND travel_date=? AND seat_class=? AND seat_number=? AND status='CONFIRMED'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, flightCode);
            stmt.setDate(2, Date.valueOf(travelDate));
            stmt.setString(3, normalizeSeatClass(seatClass));
            stmt.setInt(4, seatNumber);
            ResultSet rs = stmt.executeQuery();
            return !rs.next();

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // -------------------------------------------------------------
    // GET AVAILABLE SEATS LIST
    // -------------------------------------------------------------
    public List<Integer> getAvailableSeats(String flightCode, LocalDate travelDate, String seatClass, int totalSeats) {
        List<Integer> availableSeats = new ArrayList<>();
        for (int i = 1; i <= totalSeats; i++) availableSeats.add(i);

        String sql = "SELECT seat_number FROM reservation WHERE flight_code=? AND travel_date=? AND seat_class=? AND status='CONFIRMED'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, flightCode);
            stmt.setDate(2, Date.valueOf(travelDate));
            stmt.setString(3, normalizeSeatClass(seatClass));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                int occupied = rs.getInt("seat_number");
                availableSeats.remove(Integer.valueOf(occupied));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return availableSeats;
    }

    // -------------------------------------------------------------
    // LIST ALL CUSTOMERS (ID - Name)
    // -------------------------------------------------------------
    public List<String> getAllCustomers() {
        List<String> customers = new ArrayList<>();
        String sql = "SELECT cust_id, cust_name, father_name, concession FROM customer_details ORDER BY cust_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("cust_id");
                String name = rs.getString("cust_name");
                String father = rs.getString("father_name");
                String concession = rs.getString("concession");
                String display = id + " - " + (name == null ? "Unknown" : name) + (father != null ? " (" + father + ")" : "");
                customers.add(display);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return customers;
    }

    // -------------------------------------------------------------
    // MAP seatClass to fare table code
    // -------------------------------------------------------------
    private String mapSeatClassToCode(String seatClass) {
        if (seatClass == null) return "ECO";
        seatClass = seatClass.trim().toLowerCase();
        switch (seatClass) {
            case "economy": return "ECO";
            case "executive": return "EXE";
            case "business": return "BUS";
            case "first": return "FIRST";
            default: return "ECO";
        }
    }

    // -------------------------------------------------------------
    // GENERATE PNR
    // -------------------------------------------------------------
    private String generatePNR() {
        return "PNR" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // -------------------------------------------------------------
    // EXTRACT RESERVATION FROM RESULTSET
    // -------------------------------------------------------------
    private Reservation extractReservation(ResultSet rs) throws SQLException {
        Reservation reservation = new Reservation();
        reservation.setReservationId(rs.getInt("reservation_id"));
        reservation.setCustomerId(rs.getInt("customer_id"));
        reservation.setFlightCode(rs.getString("flight_code"));
        reservation.setSeatClass(rs.getString("seat_class"));
        reservation.setSeatType(rs.getString("seat_type"));
        reservation.setSeatNumber(rs.getInt("seat_number"));

        Date travelDate = rs.getDate("travel_date");
        if (travelDate != null) reservation.setTravelDate(travelDate.toLocalDate());

        reservation.setFare(rs.getDouble("fare"));
        reservation.setConcessionAmount(rs.getDouble("concession_amount"));
        reservation.setFinalFare(rs.getDouble("final_fare"));
        reservation.setConcessionType(rs.getString("concession_type"));
        reservation.setStatus(rs.getString("status"));
        reservation.setPnrNumber(rs.getString("pnr_number"));

        Timestamp reservationDate = rs.getTimestamp("reservation_date");
        if (reservationDate != null) reservation.setReservationDate(reservationDate.toLocalDateTime());

        return reservation;
    }
}