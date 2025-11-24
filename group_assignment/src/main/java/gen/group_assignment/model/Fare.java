package gen.group_assignment.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Fare {
    private int fareId;
    private String routeCode;
    private String sourcePlace;
    private String via;
    private String destinationPlace;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;
    private String flightCode;
    private String classCode;
    private BigDecimal fareAmount;

    // Constructors
    public Fare() {}

    public Fare(int fareId, String routeCode, String sourcePlace, String via,
                String destinationPlace, LocalDateTime departureTime, LocalDateTime arrivalTime,
                String flightCode, String classCode, BigDecimal fareAmount) {
        this.fareId = fareId;
        this.routeCode = routeCode;
        this.sourcePlace = sourcePlace;
        this.via = via;
        this.destinationPlace = destinationPlace;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.flightCode = flightCode;
        this.classCode = classCode;
        this.fareAmount = fareAmount;
    }

    // Getters and Setters
    public int getFareId() {
        return fareId;
    }

    public void setFareId(int fareId) {
        this.fareId = fareId;
    }

    public String getRouteCode() {
        return routeCode;
    }

    public void setRouteCode(String routeCode) {
        this.routeCode = routeCode;
    }

    public String getSourcePlace() {
        return sourcePlace;
    }

    public void setSourcePlace(String sourcePlace) {
        this.sourcePlace = sourcePlace;
    }

    public String getVia() {
        return via;
    }

    public void setVia(String via) {
        this.via = via;
    }

    public String getDestinationPlace() {
        return destinationPlace;
    }

    public void setDestinationPlace(String destinationPlace) {
        this.destinationPlace = destinationPlace;
    }

    public LocalDateTime getDepartureTime() {
        return departureTime;
    }

    public void setDepartureTime(LocalDateTime departureTime) {
        this.departureTime = departureTime;
    }

    public LocalDateTime getArrivalTime() {
        return arrivalTime;
    }

    public void setArrivalTime(LocalDateTime arrivalTime) {
        this.arrivalTime = arrivalTime;
    }

    public String getFlightCode() {
        return flightCode;
    }

    public void setFlightCode(String flightCode) {
        this.flightCode = flightCode;
    }

    public String getClassCode() {
        return classCode;
    }

    public void setClassCode(String classCode) {
        this.classCode = classCode;
    }

    public BigDecimal getFareAmount() {
        return fareAmount;
    }

    public void setFareAmount(BigDecimal fareAmount) {
        this.fareAmount = fareAmount;
    }

    @Override
    public String toString() {
        return "Fare{" +
                "fareId=" + fareId +
                ", routeCode='" + routeCode + '\'' +
                ", sourcePlace='" + sourcePlace + '\'' +
                ", via='" + via + '\'' +
                ", destinationPlace='" + destinationPlace + '\'' +
                ", departureTime=" + departureTime +
                ", arrivalTime=" + arrivalTime +
                ", flightCode='" + flightCode + '\'' +
                ", classCode='" + classCode + '\'' +
                ", fareAmount=" + fareAmount +
                '}';
    }
}