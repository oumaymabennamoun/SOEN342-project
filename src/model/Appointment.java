package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import calendar.CalendarEvent;

public class Appointment {

    private static int nextId = 1;

    private final int appointmentId;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private AppointmentStatus status;
    private final String reason;
    private String additionalNotes;
    private final Patient patient;                  // 1
    private final MedicalProfessional professional; // 1
    private final AvailabilitySlot slot;            // 1
    private final Referral referral;                // 0..1
    private final List<ResourceAllocation> allocations = new ArrayList<>();
    private Consultation consultation;              // 0..1
    

    public Appointment(Patient patient, MedicalProfessional professional, AvailabilitySlot slot, String reason, Referral referral) {
        LocalDateTime start = slot.getDate().atTime(slot.getStartTime());
        LocalDateTime end = slot.getDate().atTime(slot.getEndTime());

        //an appointment must start before it ends
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("An appointment must start before it ends.");
        }
        this.appointmentId = nextId++;
        this.patient = patient;
        this.professional = professional;
        this.slot = slot;
        this.startTime = start;
        this.endTime = end;
        this.reason = reason;
        this.referral=referral;
    }

    // Used by the mappers to rebuild a saved appointment from the database.
    public Appointment(int appointmentId, Patient patient, MedicalProfessional professional, AvailabilitySlot slot, String reason,
                       Referral referral, AppointmentStatus status, String additionalNotes, Consultation consultation) {
        this.appointmentId = appointmentId;
        this.patient = patient;
        this.professional = professional;
        this.slot = slot;
        this.startTime = slot.getDate().atTime(slot.getStartTime());
        this.endTime = slot.getDate().atTime(slot.getEndTime());
        this.reason = reason;
        this.referral = referral;
        this.status = status;
        this.additionalNotes = additionalNotes;
        this.consultation = consultation;
        nextId = Math.max(nextId, appointmentId + 1);
    }

    public void confirm() {
        status = AppointmentStatus.CONFIRMED;
    }

    public void cancel() {
        if (status == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException("Appointment " + appointmentId + " is already cancelled.");
        }
        if (status == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("Appointment " + appointmentId + " is completed and cannot be cancelled.");
        }
        status = AppointmentStatus.CANCELLED;
    }

    public void close(String additionalNotes) {
        if (status != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException("Only a confirmed appointment can be closed.");
        }
        this.additionalNotes = (additionalNotes == null) ? "" : additionalNotes.trim();
        status = AppointmentStatus.COMPLETED;
    }

    public boolean overlaps(Appointment other) {
        return startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }

    // A consultation can be recorded once, for a confirmed appointment.
    public boolean isValidForConsultation() {
        return status == AppointmentStatus.CONFIRMED && consultation == null;
    }

    public Consultation makeConsultation(String observations, String diagnosis, String treatments, String followUp, MedicalProfessional professional) {
        if (!isValidForConsultation()) {
            throw new IllegalStateException("Appointment " + appointmentId + " is not open for a consultation.");
        }
        //only the appointment's professional can record its consultation
        if (professional != this.professional) {
            throw new IllegalArgumentException("Only the appointment's professional can record this consultation.");
        }
        consultation = new Consultation(observations, diagnosis, treatments, followUp, professional);
        return consultation;
    }

    public void allocate(Resource resource, int quantity) {
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        //no resource may be double booked
        if (!resource.isAvailable(startTime, endTime)) {
            throw new IllegalStateException(resource.getName() + " is already booked at that time.");
        }
        ResourceAllocation allocation = new ResourceAllocation(this, resource, quantity);
        allocations.add(allocation);
        resource.addAllocation(allocation);
    }

    public Consultation getConsultation() {
        return consultation;
    }

    public Referral getReferral() {
        return referral;
    }

    public List<ResourceAllocation> getAllocations() {
        return new ArrayList<>(allocations);
    }

    public CalendarEvent toCalendarEvent(boolean includePatientName) {
        String professionalName = professional.getTitle() + " " + professional.getFirstName() + " " + professional.getLastName();
        String summary = "Appointment";
        if (includePatientName) {
            summary = "Appointment: " + patient.getFirstName() + " " + patient.getLastName() + " with " + professionalName;
        }
        String description = "Appointment " + appointmentId + " (" + professional.getSpecialty().getName() + ")";
        return new CalendarEvent("appointment-" + appointmentId + "@soen342-clinic", summary, startTime, endTime, null, description);
    }

    public int getAppointmentId() {
        return appointmentId;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }
    public AppointmentStatus getStatus() {
        return status;
    }

    public String getAdditionalNotes() {
        return additionalNotes;
    }

    public String getReason() {
        return reason;
    }

    public Patient getPatient() {
        return patient;
    }

    public MedicalProfessional getProfessional() {
        return professional;
    }

    public AvailabilitySlot getSlot() {
        return slot;
    }
}
