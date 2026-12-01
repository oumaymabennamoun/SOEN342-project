package model;

public class Specialty {

    private static int nextId = 1;

    private final int specialtyId;
    private final String name;
    private final boolean referralRequired;

    public Specialty(String name) {
        this(name, false);
    }

    public Specialty(String name, boolean referralRequired) {
        this.specialtyId = nextId++;
        this.name = name;
        this.referralRequired = referralRequired;
    }

    // Used by the mappers to rebuild a saved specialty from the database.
    public Specialty(int specialtyId, String name, boolean referralRequired) {
        this.specialtyId = specialtyId;
        this.name = name;
        this.referralRequired = referralRequired;
        nextId = Math.max(nextId, specialtyId + 1);
    }

    public boolean requiresReferral() {
        return referralRequired;
    }

    public int getSpecialtyId() {
        return specialtyId;
    }

    public String getName() {
        return name;
    }
}
