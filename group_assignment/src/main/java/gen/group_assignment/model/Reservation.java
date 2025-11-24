package gen.group_assignment.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Reservation {
    private int reservationId;
    private int customerId;
    private String flightCode;
    private String seatClass;
    private String seatType;
    private int seatNumber;
    private LocalDate travelDate;
    private double fare;
    private double concessionAmount;
    private double finalFare;
    private String concessionType;
    private String status; // CONFIRMED, WAITING, CANCELLED
    private String pnrNumber;
    private LocalDateTime reservationDate;

    // Constructors
    public Reservation() {}

    public Reservation(int reservationId, int customerId, String flightCode, String seatClass,
                       String seatType, int seatNumber, LocalDate travelDate, double fare,
                       double concessionAmount, double finalFare, String concessionType,
                       String status, String pnrNumber, LocalDateTime reservationDate) {
        this.reservationId = reservationId;
        this.customerId = customerId;
        this.flightCode = flightCode;
        this.seatClass = seatClass;
        this.seatType = seatType;
        this.seatNumber = seatNumber;
        this.travelDate = travelDate;
        this.fare = fare;
        this.concessionAmount = concessionAmount;
        this.finalFare = finalFare;
        this.concessionType = concessionType;
        this.status = status;
        this.pnrNumber = pnrNumber;
        this.reservationDate = reservationDate;
    }

    // Getters and Setters
    public int getReservationId() { return reservationId; }
    public void setReservationId(int reservationId) { this.reservationId = reservationId; }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }

    public String getFlightCode() { return flightCode; }
    public void setFlightCode(String flightCode) { this.flightCode = flightCode; }

    public String getSeatClass() { return seatClass; }
    public void setSeatClass(String seatClass) { this.seatClass = seatClass; }

    public String getSeatType() { return seatType; }
    public void setSeatType(String seatType) { this.seatType = seatType; }

    public int getSeatNumber() { return seatNumber; }
    public void setSeatNumber(int seatNumber) { this.seatNumber = seatNumber; }

    public LocalDate getTravelDate() { return travelDate; }
    public void setTravelDate(LocalDate travelDate) { this.travelDate = travelDate; }

    public double getFare() { return fare; }
    public void setFare(double fare) { this.fare = fare; }

    public double getConcessionAmount() { return concessionAmount; }
    public void setConcessionAmount(double concessionAmount) { this.concessionAmount = concessionAmount; }

    public double getFinalFare() { return finalFare; }
    public void setFinalFare(double finalFare) { this.finalFare = finalFare; }

    public String getConcessionType() { return concessionType; }
    public void setConcessionType(String concessionType) { this.concessionType = concessionType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPnrNumber() { return pnrNumber; }
    public void setPnrNumber(String pnrNumber) { this.pnrNumber = pnrNumber; }

    public LocalDateTime getReservationDate() { return reservationDate; }
    public void setReservationDate(LocalDateTime reservationDate) { this.reservationDate = reservationDate; }

    // Helper method to format fare as Maluti
    public String getFormattedFare() {
        return String.format("M%.2f", fare);
    }

    public String getFormattedFinalFare() {
        return String.format("M%.2f", finalFare);
    }

    public String getFormattedConcessionAmount() {
        return String.format("M%.2f", concessionAmount);
    }

    @Override
    public String toString() {
        return "Reservation{" +
                "reservationId=" + reservationId +
                ", customerId=" + customerId +
                ", flightCode='" + flightCode + '\'' +
                ", seatClass='" + seatClass + '\'' +
                ", seatType='" + seatType + '\'' +
                ", seatNumber=" + seatNumber +
                ", travelDate=" + travelDate +
                ", fare=M" + fare +
                ", concessionAmount=M" + concessionAmount +
                ", finalFare=M" + finalFare +
                ", concessionType='" + concessionType + '\'' +
                ", status='" + status + '\'' +
                ", pnrNumber='" + pnrNumber + '\'' +
                ", reservationDate=" + reservationDate +
                '}';
    }
}