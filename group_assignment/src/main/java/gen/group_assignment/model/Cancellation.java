package gen.group_assignment.model;

import java.math.BigDecimal;

public class Cancellation {
    private int cancelId;
    private int custId;
    private String className;
    private int seatNumber;
    private int daysLeft;
    private int hoursLeft;
    private BigDecimal basicAmount;
    private BigDecimal cancelAmount;
    private String pnr;
    private String flightCode;
    private String travelDate;

    // Constructors
    public Cancellation() {}

    public Cancellation(int cancelId, int custId, String className, int seatNumber,
                        int daysLeft, int hoursLeft, BigDecimal basicAmount, BigDecimal cancelAmount,
                        String pnr, String flightCode, String travelDate) {
        this.cancelId = cancelId;
        this.custId = custId;
        this.className = className;
        this.seatNumber = seatNumber;
        this.daysLeft = daysLeft;
        this.hoursLeft = hoursLeft;
        this.basicAmount = basicAmount;
        this.cancelAmount = cancelAmount;
        this.pnr = pnr;
        this.flightCode = flightCode;
        this.travelDate = travelDate;
    }

    // Getters and Setters
    public int getCancelId() {
        return cancelId;
    }

    public void setCancelId(int cancelId) {
        this.cancelId = cancelId;
    }

    public int getCustId() {
        return custId;
    }

    public void setCustId(int custId) {
        this.custId = custId;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public int getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(int seatNumber) {
        this.seatNumber = seatNumber;
    }

    public int getDaysLeft() {
        return daysLeft;
    }

    public void setDaysLeft(int daysLeft) {
        this.daysLeft = daysLeft;
    }

    public int getHoursLeft() {
        return hoursLeft;
    }

    public void setHoursLeft(int hoursLeft) {
        this.hoursLeft = hoursLeft;
    }

    public BigDecimal getBasicAmount() {
        return basicAmount;
    }

    public void setBasicAmount(BigDecimal basicAmount) {
        this.basicAmount = basicAmount;
    }

    public BigDecimal getCancelAmount() {
        return cancelAmount;
    }

    public void setCancelAmount(BigDecimal cancelAmount) {
        this.cancelAmount = cancelAmount;
    }

    public String getPnr() {
        return pnr;
    }

    public void setPnr(String pnr) {
        this.pnr = pnr;
    }

    public String getFlightCode() {
        return flightCode;
    }

    public void setFlightCode(String flightCode) {
        this.flightCode = flightCode;
    }

    public String getTravelDate() {
        return travelDate;
    }

    public void setTravelDate(String travelDate) {
        this.travelDate = travelDate;
    }

    @Override
    public String toString() {
        return "Cancellation{" +
                "cancelId=" + cancelId +
                ", custId=" + custId +
                ", className='" + className + '\'' +
                ", seatNumber=" + seatNumber +
                ", daysLeft=" + daysLeft +
                ", hoursLeft=" + hoursLeft +
                ", basicAmount=" + basicAmount +
                ", cancelAmount=" + cancelAmount +
                ", pnr='" + pnr + '\'' +
                ", flightCode='" + flightCode + '\'' +
                ", travelDate='" + travelDate + '\'' +
                '}';
    }
}