package gen.group_assignment.model;

public class FleetInformation {
    private int aircraftId;
    private String noAircraft;
    private int clubPreCapacity;
    private int ecoCapacity;
    private String engineType;
    private String cruiseSpeed;
    private String airLength;
    private String wingSpan;

    // Constructors
    public FleetInformation() {}

    public FleetInformation(int aircraftId, String noAircraft, int clubPreCapacity, int ecoCapacity,
                            String engineType, String cruiseSpeed, String airLength, String wingSpan) {
        this.aircraftId = aircraftId;
        this.noAircraft = noAircraft;
        this.clubPreCapacity = clubPreCapacity;
        this.ecoCapacity = ecoCapacity;
        this.engineType = engineType;
        this.cruiseSpeed = cruiseSpeed;
        this.airLength = airLength;
        this.wingSpan = wingSpan;
    }

    // Getters and Setters
    public int getAircraftId() {
        return aircraftId;
    }

    public void setAircraftId(int aircraftId) {
        this.aircraftId = aircraftId;
    }

    public String getNoAircraft() {
        return noAircraft;
    }

    public void setNoAircraft(String noAircraft) {
        this.noAircraft = noAircraft;
    }

    public int getClubPreCapacity() {
        return clubPreCapacity;
    }

    public void setClubPreCapacity(int clubPreCapacity) {
        this.clubPreCapacity = clubPreCapacity;
    }

    public int getEcoCapacity() {
        return ecoCapacity;
    }

    public void setEcoCapacity(int ecoCapacity) {
        this.ecoCapacity = ecoCapacity;
    }

    public String getEngineType() {
        return engineType;
    }

    public void setEngineType(String engineType) {
        this.engineType = engineType;
    }

    public String getCruiseSpeed() {
        return cruiseSpeed;
    }

    public void setCruiseSpeed(String cruiseSpeed) {
        this.cruiseSpeed = cruiseSpeed;
    }

    public String getAirLength() {
        return airLength;
    }

    public void setAirLength(String airLength) {
        this.airLength = airLength;
    }

    public String getWingSpan() {
        return wingSpan;
    }

    public void setWingSpan(String wingSpan) {
        this.wingSpan = wingSpan;
    }

    @Override
    public String toString() {
        return "FleetInformation{" +
                "aircraftId=" + aircraftId +
                ", noAircraft='" + noAircraft + '\'' +
                ", clubPreCapacity=" + clubPreCapacity +
                ", ecoCapacity=" + ecoCapacity +
                ", engineType='" + engineType + '\'' +
                ", cruiseSpeed='" + cruiseSpeed + '\'' +
                ", airLength='" + airLength + '\'' +
                ", wingSpan='" + wingSpan + '\'' +
                '}';
    }
}