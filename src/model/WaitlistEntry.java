package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class WaitlistEntry {

    private static int nextId = 1;

    private final int entryId;
    private final LocalDate requestDate;
    private int priority;
    private WaitlistStatus status;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Patient patient;                  // 1
    private final MedicalProfessional professional; // 0..1
    private final Specialty specialty;              // 0..1
    private final List<WaitlistOffer> offers = new ArrayList<>(); // 0..*

    public WaitlistEntry(Patient patient, MedicalProfessional professional, Specialty specialty, LocalDate startDate, LocalDate endDate, int priority) {
        this.entryId = nextId++;
        this.requestDate = LocalDate.now();
        this.patient = patient;
        this.professional = professional;
        this.specialty = specialty;
        this.startDate = startDate;
        this.endDate = endDate;
        this.priority = priority;
        this.status = WaitlistStatus.WAITING;
    }

    public int getEntryId() {
        return entryId;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public int getPriority() {
        return priority;
    }

    public WaitlistStatus getStatus() {
        return status;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Patient getPatient() {
        return patient;
    }

    public MedicalProfessional getProfessional() {
        return professional;
    }

    public Specialty getSpecialty() {
        return specialty;
    }

    public List<WaitlistOffer> getOffers() {
        return new ArrayList<>(offers);
    }
}
