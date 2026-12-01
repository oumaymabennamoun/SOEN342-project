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
        //every waitlist entry must identify a patient
        if (patient == null) {
            throw new IllegalArgumentException("A waitlist entry must identify a patient.");
        }
        //the patient waits for a professional, a specialty, or a date range
        if (professional == null && specialty == null && startDate == null && endDate == null) {
            throw new IllegalArgumentException("Choose a professional, a specialty or a date range.");
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("The end date must not be before the start date.");
        }
        if (priority < 1) {
            throw new IllegalArgumentException("Priority must be 1 or more.");
        }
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

    // Used by the mappers to rebuild a saved waitlist entry from the database.
    public WaitlistEntry(int entryId, LocalDate requestDate, int priority, WaitlistStatus status, LocalDate startDate, LocalDate endDate,
                         Patient patient, MedicalProfessional professional, Specialty specialty, List<WaitlistOffer> offers) {
        this.entryId = entryId;
        this.requestDate = requestDate;
        this.priority = priority;
        this.status = status;
        this.startDate = startDate;
        this.endDate = endDate;
        this.patient = patient;
        this.professional = professional;
        this.specialty = specialty;
        this.offers.addAll(offers);
        nextId = Math.max(nextId, entryId + 1);
    }

    public void changePriority(int newPriority) {
        if (newPriority < 1) {
            throw new IllegalArgumentException("Priority must be 1 or more.");
        }
        priority = newPriority;
    }

    // True if this entry is still waiting and the slot fits its professional,
    // specialty and date range (only the ones that were given are checked).
    public boolean matches(AvailabilitySlot slot) {
        if (status != WaitlistStatus.WAITING) {
            return false;
        }
        MedicalProfessional slotProfessional = slot.getProfessional();
        if (professional != null && professional != slotProfessional) {
            return false;
        }
        if (specialty != null && (slotProfessional == null || !specialty.equals(slotProfessional.getSpecialty()))) {
            return false;
        }
        if (startDate != null && slot.getDate().isBefore(startDate)) {
            return false;
        }
        if (endDate != null && slot.getDate().isAfter(endDate)) {
            return false;
        }
        return true;
    }

    public WaitlistOffer makeOffer(AvailabilitySlot slot) {
        if (status != WaitlistStatus.WAITING) {
            throw new IllegalStateException("Waitlist entry " + entryId + " is not waiting.");
        }
        WaitlistOffer offer = new WaitlistOffer(slot);
        offers.add(offer);
        markOffered();
        return offer;
    }

    public void markOffered() {
        status = WaitlistStatus.OFFERED;
    }

    public void markBooked() {
        status = WaitlistStatus.BOOKED;
    }

    public void remove() {
        status = WaitlistStatus.REMOVED;
    }

    // Back on the list after declining an offer.
    public void markWaiting() {
        status = WaitlistStatus.WAITING;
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
