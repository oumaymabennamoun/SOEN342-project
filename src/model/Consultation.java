package model;

import java.time.LocalDateTime;

public class Consultation {

    private static int nextId = 1;

    private final int consultationId;
    private final LocalDateTime dateTime;
    private final String observations;
    private final String diagnosis;
    private final String treatments;
    private final String followUp;
    private final MedicalProfessional professional; // 1

    public Consultation(String observations, String diagnosis, String treatments, String followUp, MedicalProfessional professional) {
        //every consultation must identify a professional
        if (professional == null) {
            throw new IllegalArgumentException("A consultation must identify a professional.");
        }
        this.consultationId = nextId++;
        this.dateTime = LocalDateTime.now();
        this.observations = observations;
        this.diagnosis = diagnosis;
        this.treatments = treatments;
        this.followUp = followUp;
        this.professional = professional;
    }

    // Used by the mappers to rebuild a saved consultation from the database.
    public Consultation(int consultationId, LocalDateTime dateTime, String observations, String diagnosis, String treatments, String followUp, MedicalProfessional professional) {
        this.consultationId = consultationId;
        this.dateTime = dateTime;
        this.observations = observations;
        this.diagnosis = diagnosis;
        this.treatments = treatments;
        this.followUp = followUp;
        this.professional = professional;
        nextId = Math.max(nextId, consultationId + 1);
    }

    public int getConsultationId() {
        return consultationId;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public String getObservations() {
        return observations;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getTreatments() {
        return treatments;
    }

    public String getFollowUp() {
        return followUp;
    }

    public MedicalProfessional getProfessional() {
        return professional;
    }
}
