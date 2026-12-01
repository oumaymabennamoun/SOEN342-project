package model;

import java.time.LocalDateTime;

public class Referral {

    private static int nextId = 1;

    private final int referralId;
    private final String type;
    private final String details;
    private final String clinicalReason;
    private final String priority;
    private String status;
    private final LocalDateTime createdAt;
    private final MedicalProfessional referrer;              
    private final Specialty requestedSpecialty;               
    private final MedicalProfessional requestedProfessional;   

    public Referral(MedicalProfessional referrer, MedicalProfessional requestedProfessional,
                    Specialty requestedSpecialty, String clinicalReason, String priority, String details) {
        //every referral must identify a referring professional
        if (referrer == null) {
            throw new IllegalArgumentException("A referral must identify a referring professional.");
        }
        //every referral must identify a requested specialty or professional
        if (requestedSpecialty == null && requestedProfessional == null) {
            throw new IllegalArgumentException("A referral must identify a requested specialty or professional.");
        }
        this.referralId = nextId++;
        this.referrer = referrer;
        this.requestedProfessional = requestedProfessional;
        this.requestedSpecialty = requestedSpecialty;
        this.clinicalReason = clinicalReason;
        this.priority = priority;
        this.details = details;
        this.type = (requestedProfessional != null) ? "PROFESSIONAL" : "SPECIALTY";
        this.status = "ACTIVE";
        this.createdAt = LocalDateTime.now();
    }

    // Used by the mappers to rebuild a saved referral from the database.
    public Referral(int referralId, MedicalProfessional referrer, MedicalProfessional requestedProfessional, Specialty requestedSpecialty,
                    String clinicalReason, String priority, String details, String type, String status, LocalDateTime createdAt) {
        this.referralId = referralId;
        this.referrer = referrer;
        this.requestedProfessional = requestedProfessional;
        this.requestedSpecialty = requestedSpecialty;
        this.clinicalReason = clinicalReason;
        this.priority = priority;
        this.details = details;
        this.type = type;
        this.status = status;
        this.createdAt = createdAt;
        nextId = Math.max(nextId, referralId + 1);
    }

    public boolean coversSpecialty(Specialty specialty) {
        if (requestedSpecialty != null && requestedSpecialty.equals(specialty)) {
            return true;
        }
        return requestedProfessional != null && requestedProfessional.getSpecialty().equals(specialty);
    }

    public int getReferralId() { return referralId; }
    public String getType() { return type; }
    public String getDetails() { return details; }
    public String getClinicalReason() { return clinicalReason; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public MedicalProfessional getReferrer() { return referrer; }
    public Specialty getRequestedSpecialty() { return requestedSpecialty; }
    public MedicalProfessional getRequestedProfessional() { return requestedProfessional; }
}