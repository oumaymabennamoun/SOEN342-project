package model;

// What happened after a waitlist offer was answered.
public class OfferResult {

    private final int appointmentId;           // 0 if the offer was declined
    private final WaitlistEntry nextCandidate; // 0..1, the next patient to call if declined

    public OfferResult(int appointmentId, WaitlistEntry nextCandidate) {
        this.appointmentId = appointmentId;
        this.nextCandidate = nextCandidate;
    }

    public boolean isBooked() {
        return appointmentId != 0;
    }

    public int getAppointmentId() {
        return appointmentId;
    }

    public WaitlistEntry getNextCandidate() {
        return nextCandidate;
    }
}
