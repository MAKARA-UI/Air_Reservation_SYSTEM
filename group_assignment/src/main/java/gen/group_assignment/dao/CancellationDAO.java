package gen.group_assignment.dao;

import gen.group_assignment.model.Cancellation;
import gen.group_assignment.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class CancellationDAO {

    /*---------------------------------------------------------
     * LOAD CUSTOMER LIST FOR COMBOBOX (FROM RESERVATION TABLE)
     *---------------------------------------------------------*/
    public List<String> getActiveReservationsForComboBox() {
        List<String> reservations = new ArrayList<>();

        String sql = "SELECT DISTINCT r.customer_id, c.cust_name " +
                "FROM reservation r " +
                "JOIN customer_details c ON r.customer_id = c.cust_id " +
                "WHERE r.status = 'CONFIRMED' " +
                "ORDER BY r.customer_id ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String customerId = rs.getString("customer_id");
                String customerName = rs.getString("cust_name");
                reservations.add(customerId + " - " + customerName);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return reservations;
    }

    /*---------------------------------------------------------
     * LOAD RESERVATION DETAILS FOR CANCELLATION SCREEN
     *---------------------------------------------------------*/
    public Cancellation getReservationByCustomerId(String customerId) {

        System.out.println("[DEBUG] Loading reservation for customer = " + customerId);

        String sql = "SELECT pnr_number, customer_id, flight_code, travel_date, " +
                "seat_class, seat_number, final_fare " +
                "FROM reservation " +
                "WHERE customer_id = ? AND status = 'CONFIRMED' " +
                "ORDER BY travel_date ASC LIMIT 1";

        Cancellation cancellation = null;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, Integer.parseInt(customerId));

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {

                    cancellation = new Cancellation();
                    cancellation.setCustId(rs.getInt("customer_id"));
                    cancellation.setPnr(rs.getString("pnr_number"));
                    cancellation.setFlightCode(rs.getString("flight_code"));

                    Date travelDate = rs.getDate("travel_date");
                    cancellation.setTravelDate(travelDate.toString());

                    cancellation.setClassName(rs.getString("seat_class"));
                    cancellation.setSeatNumber(rs.getInt("seat_number"));
                    cancellation.setBasicAmount(rs.getBigDecimal("final_fare"));

                    // Calculate time left (no arrival time in DB → assume 12 PM)
                    calculateTimeLeft(cancellation, travelDate, null);

                    System.out.println("[DEBUG] Reservation Loaded → "
                            + "PNR=" + cancellation.getPnr()
                            + ", Flight=" + cancellation.getFlightCode()
                            + ", Date=" + cancellation.getTravelDate()
                            + ", Class=" + cancellation.getClassName()
                            + ", Seat=" + cancellation.getSeatNumber()
                            + ", Fare=" + cancellation.getBasicAmount());
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return cancellation;
    }

    /*---------------------------------------------------------
     * TIME CALCULATION FOR REFUND LOGIC
     *---------------------------------------------------------*/
    private void calculateTimeLeft(Cancellation cancellation, Date travelDate, Time arrivalTime) {

        if (travelDate == null) {
            cancellation.setDaysLeft(0);
            cancellation.setHoursLeft(0);
            return;
        }

        LocalDate travelLocal = travelDate.toLocalDate();
        LocalTime arrivalLocal = (arrivalTime != null) ? arrivalTime.toLocalTime() : LocalTime.of(12, 0);

        LocalDateTime travelDateTime = LocalDateTime.of(travelLocal, arrivalLocal);
        LocalDateTime now = LocalDateTime.now();

        long totalMinutes = ChronoUnit.MINUTES.between(now, travelDateTime);

        if (totalMinutes < 0) {
            cancellation.setDaysLeft(0);
            cancellation.setHoursLeft(0);
            return;
        }

        double totalHours = totalMinutes / 60.0;
        int hoursLeft = (int) Math.ceil(totalHours);
        int daysLeft = (int) (hoursLeft / 24);

        cancellation.setHoursLeft(hoursLeft);
        cancellation.setDaysLeft(daysLeft);
    }


    /*---------------------------------------------------------
     * INSERT NEW CANCELLATION RECORD
     *---------------------------------------------------------*/
    public boolean insertCancellation(Cancellation cancellation) {

        String sql = "INSERT INTO cancellation (cust_id, class, s_no, days_left, hours_left, " +
                "basic_amount, cancel_amount, pnr, flight_code, travel_date) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cancellation.getCustId());
            stmt.setString(2, cancellation.getClassName());
            stmt.setInt(3, cancellation.getSeatNumber());
            stmt.setInt(4, cancellation.getDaysLeft());
            stmt.setInt(5, cancellation.getHoursLeft());
            stmt.setBigDecimal(6, cancellation.getBasicAmount());
            stmt.setBigDecimal(7, cancellation.getCancelAmount());
            stmt.setString(8, cancellation.getPnr());
            stmt.setString(9, cancellation.getFlightCode());
            stmt.setDate(10, java.sql.Date.valueOf(cancellation.getTravelDate()));

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                updateReservationStatus(cancellation.getPnr());
            }

            return rows > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    /*---------------------------------------------------------
     * UPDATE RESERVATION STATUS → CANCELLED
     *---------------------------------------------------------*/
    private void updateReservationStatus(String pnr) {
        String sql = "UPDATE reservation SET status='CANCELLED' WHERE pnr_number=?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, pnr);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }


    /*---------------------------------------------------------
     * UPDATE CANCELLATION RECORD
     *---------------------------------------------------------*/
    public boolean updateCancellation(Cancellation cancellation) {

        String sql = "UPDATE cancellation SET cust_id=?, class=?, s_no=?, days_left=?, hours_left=?, " +
                "basic_amount=?, cancel_amount=?, pnr=?, flight_code=?, travel_date=? " +
                "WHERE cancel_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cancellation.getCustId());
            stmt.setString(2, cancellation.getClassName());
            stmt.setInt(3, cancellation.getSeatNumber());
            stmt.setInt(4, cancellation.getDaysLeft());
            stmt.setInt(5, cancellation.getHoursLeft());
            stmt.setBigDecimal(6, cancellation.getBasicAmount());
            stmt.setBigDecimal(7, cancellation.getCancelAmount());
            stmt.setString(8, cancellation.getPnr());
            stmt.setString(9, cancellation.getFlightCode());
            stmt.setDate(10, java.sql.Date.valueOf(cancellation.getTravelDate()));
            stmt.setInt(11, cancellation.getCancelId());

            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    /*---------------------------------------------------------
     * DELETE CANCELLATION
     *---------------------------------------------------------*/
    public boolean deleteCancellation(int cancelId) {
        String sql = "DELETE FROM cancellation WHERE cancel_id=?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cancelId);
            return stmt.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    /*---------------------------------------------------------
     * GET ALL CANCELLATIONS
     *---------------------------------------------------------*/
    public List<Cancellation> getAllCancellations() {

        List<Cancellation> list = new ArrayList<>();
        String sql = "SELECT * FROM cancellation ORDER BY cancel_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                list.add(extractCancellation(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return list;
    }


    /*---------------------------------------------------------
     * HELPER → MAP RESULTSET TO OBJECT
     *---------------------------------------------------------*/
    private Cancellation extractCancellation(ResultSet rs) throws SQLException {

        Cancellation c = new Cancellation();

        c.setCancelId(rs.getInt("cancel_id"));
        c.setCustId(rs.getInt("cust_id"));
        c.setClassName(rs.getString("class"));
        c.setSeatNumber(rs.getInt("s_no"));
        c.setDaysLeft(rs.getInt("days_left"));
        c.setHoursLeft(rs.getInt("hours_left"));
        c.setBasicAmount(rs.getBigDecimal("basic_amount"));
        c.setCancelAmount(rs.getBigDecimal("cancel_amount"));
        c.setPnr(rs.getString("pnr"));
        c.setFlightCode(rs.getString("flight_code"));
        c.setTravelDate(rs.getDate("travel_date").toString());

        return c;
    }
    // -------------------------------------------------------------
// CALCULATE CANCELLATION AMOUNT (Refund Deduction Logic)
// -------------------------------------------------------------
    public BigDecimal calculateCancellationAmount(BigDecimal basicAmount, int daysLeft, int hoursLeft) {

        if (basicAmount == null) {
            return BigDecimal.ZERO;
        }

        BigDecimal deductionPercentage;

        // Rule: 7+ days → 10% deduction
        if (daysLeft >= 7) {
            deductionPercentage = new BigDecimal("0.10");
        }
        // 3–6 days → 20%
        else if (daysLeft >= 3) {
            deductionPercentage = new BigDecimal("0.20");
        }
        // 24+ hours → 30%
        else if (hoursLeft >= 24) {
            deductionPercentage = new BigDecimal("0.30");
        }
        // 0–23 hours → 50%
        else {
            deductionPercentage = new BigDecimal("0.50");
        }

        BigDecimal deduction = basicAmount.multiply(deductionPercentage);
        return basicAmount.subtract(deduction);   // Refund = after deduction
    }


}
