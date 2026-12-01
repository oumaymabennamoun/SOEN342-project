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
