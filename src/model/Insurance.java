package model;

public class Insurance {

    private static int nextId = 1;

    private final int insuranceId;
    private final String insuranceNumber;
    private final String type;
    private final String provider;

    public Insurance(String insuranceNumber, String type, String provider) {
        this.insuranceId = nextId++;
        this.insuranceNumber = insuranceNumber;
        this.type = type;
        this.provider = provider;
    }

    // Used by the mappers to rebuild a saved insurance from the database.
    public Insurance(int insuranceId, String insuranceNumber, String type, String provider) {
        this.insuranceId = insuranceId;
        this.insuranceNumber = insuranceNumber;
        this.type = type;
        this.provider = provider;
        nextId = Math.max(nextId, insuranceId + 1);
    }

    public int getInsuranceId() {
        return insuranceId;
    }

    public String getInsuranceNumber() {
        return insuranceNumber;
    }

    public String getType() {
        return type;
    }

    public String getProvider() {
        return provider;
    }
}
