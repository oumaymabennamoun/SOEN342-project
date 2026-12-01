import java.time.LocalDateTime;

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

    public Appointment(Patient patient, MedicalProfessional professional, AvailabilitySlot slot, String reason) {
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
