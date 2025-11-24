package gen.group_assignment.model;

public class FlightInformation {
    private String flightCode;
    private String flightName;
    private String classCode;
    private int totalExecutiveSeats;
    private int totalEconomicSeats;

    // Constructors
    public FlightInformation() {}

    public FlightInformation(String flightCode, String flightName, String classCode,
                             int totalExecutiveSeats, int totalEconomicSeats) {
        this.flightCode = flightCode;
        this.flightName = flightName;
        this.classCode = classCode;
        this.totalExecutiveSeats = totalExecutiveSeats;
        this.totalEconomicSeats = totalEconomicSeats;
    }

    // Getters and Setters
    public String getFlightCode() {
        return flightCode;
    }

    public void setFlightCode(String flightCode) {
        this.flightCode = flightCode;
    }

    public String getFlightName() {
        return flightName;
    }

    public void setFlightName(String flightName) {
        this.flightName = flightName;
    }

    public String getClassCode() {
        return classCode;
    }

    public void setClassCode(String classCode) {
        this.classCode = classCode;
    }

    public int getTotalExecutiveSeats() {
        return totalExecutiveSeats;
    }

    public void setTotalExecutiveSeats(int totalExecutiveSeats) {
        this.totalExecutiveSeats = totalExecutiveSeats;
    }

    public int getTotalEconomicSeats() {
        return totalEconomicSeats;
    }

    public void setTotalEconomicSeats(int totalEconomicSeats) {
        this.totalEconomicSeats = totalEconomicSeats;
    }

    @Override
    public String toString() {
        return "FlightInformation{" +
                "flightCode='" + flightCode + '\'' +
                ", flightName='" + flightName + '\'' +
                ", classCode='" + classCode + '\'' +
                ", totalExecutiveSeats=" + totalExecutiveSeats +
                ", totalEconomicSeats=" + totalEconomicSeats +
                '}';
    }
}