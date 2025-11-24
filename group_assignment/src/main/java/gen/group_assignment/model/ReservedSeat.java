package gen.group_assignment.model;

import java.time.LocalDate;

public class ReservedSeat {
    private int reservationId;
    private String flightCode;
    private int totalReservedEcoSeats;
    private int totalReservedExeSeats;
    private LocalDate travelDate;
    private int waitingNumber;

    // Constructors
    public ReservedSeat() {}

    public ReservedSeat(int reservationId, String flightCode, int totalReservedEcoSeats,
                        int totalReservedExeSeats, LocalDate travelDate, int waitingNumber) {
        this.reservationId = reservationId;
        this.flightCode = flightCode;
        this.totalReservedEcoSeats = totalReservedEcoSeats;
        this.totalReservedExeSeats = totalReservedExeSeats;
        this.travelDate = travelDate;
        this.waitingNumber = waitingNumber;
    }

    // Getters and Setters
    public int getReservationId() {
        return reservationId;
    }

    public void setReservationId(int reservationId) {
        this.reservationId = reservationId;
    }

    public String getFlightCode() {
        return flightCode;
    }

    public void setFlightCode(String flightCode) {
        this.flightCode = flightCode;
    }

    public int getTotalReservedEcoSeats() {
        return totalReservedEcoSeats;
    }

    public void setTotalReservedEcoSeats(int totalReservedEcoSeats) {
        this.totalReservedEcoSeats = totalReservedEcoSeats;
    }

    public int getTotalReservedExeSeats() {
        return totalReservedExeSeats;
    }

    public void setTotalReservedExeSeats(int totalReservedExeSeats) {
        this.totalReservedExeSeats = totalReservedExeSeats;
    }

    public LocalDate getTravelDate() {
        return travelDate;
    }

    public void setTravelDate(LocalDate travelDate) {
        this.travelDate = travelDate;
    }

    public int getWaitingNumber() {
        return waitingNumber;
    }

    public void setWaitingNumber(int waitingNumber) {
        this.waitingNumber = waitingNumber;
    }

    @Override
    public String toString() {
        return "ReservedSeat{" +
                "reservationId=" + reservationId +
                ", flightCode='" + flightCode + '\'' +
                ", totalReservedEcoSeats=" + totalReservedEcoSeats +
                ", totalReservedExeSeats=" + totalReservedExeSeats +
                ", travelDate=" + travelDate +
                ", waitingNumber=" + waitingNumber +
                '}';
    }
}