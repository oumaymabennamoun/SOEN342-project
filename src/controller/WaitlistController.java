package controller;

import java.time.LocalDate;
import java.util.List;
import catalog.AppointmentCatalog;
import catalog.MedicalProfessionalCatalog;
import catalog.PatientCatalog;
import catalog.SpecialtyCatalog;
import catalog.WaitlistCatalog;
import model.Appointment;
import model.AvailabilitySlot;
import model.MedicalProfessional;
import model.OfferOutcome;
import model.OfferResult;
import model.Patient;
import model.Specialty;
import model.WaitlistEntry;
import model.WaitlistOffer;
import model.WaitlistStatus;

public class WaitlistController {

    private final WaitlistCatalog waitlistCatalog;
    private final PatientCatalog patientCatalog;
    private final MedicalProfessionalCatalog professionalCatalog;
    private final SpecialtyCatalog specialtyCatalog;
    private final AppointmentCatalog appointmentCatalog;

    public WaitlistController(WaitlistCatalog waitlistCatalog, PatientCatalog patientCatalog, MedicalProfessionalCatalog professionalCatalog, SpecialtyCatalog specialtyCatalog, AppointmentCatalog appointmentCatalog) {
        this.waitlistCatalog = waitlistCatalog;
        this.patientCatalog = patientCatalog;
        this.professionalCatalog = professionalCatalog;
        this.specialtyCatalog = specialtyCatalog;
        this.appointmentCatalog = appointmentCatalog;
    }

    // Puts the patient at the end of the waitlist and returns the entry id.
    // Use 0 for "no professional" / "no specialty" and null for an open date.
    public int addToWaitlist(int patientId, int professionalId, int specialtyId, LocalDate dateFrom, LocalDate dateTo) {
        Patient patient = patientCatalog.getPatient(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("No patient with id " + patientId + ".");
        }

        MedicalProfessional professional = null;
        if (professionalId != 0) {
            professional = professionalCatalog.getProfessional(professionalId);
            if (professional == null) {
                throw new IllegalArgumentException("No professional with id " + professionalId + ".");
            }
        }

        Specialty specialty = null;
        if (specialtyId != 0) {
            specialty = specialtyCatalog.getSpecialty(specialtyId);
            if (specialty == null) {
                throw new IllegalArgumentException("No specialty with id " + specialtyId + ".");
            }
        }

        WaitlistEntry entry = new WaitlistEntry(patient, professional, specialty, dateFrom, dateTo, nextPriority());
        return waitlistCatalog.add(entry);
    }

    public void changeWaitlistPriority(int entryId, int newPriority) {
        WaitlistEntry entry = requireEntry(entryId);
        if (entry.getStatus() == WaitlistStatus.BOOKED || entry.getStatus() == WaitlistStatus.REMOVED) {
            throw new IllegalStateException("Waitlist entry " + entryId + " is no longer on the waitlist.");
        }
        entry.changePriority(newPriority);
        waitlistCatalog.save(entry);
    }

    // Records the patient's answer to the phone offer for the freed slot.
    // Accepted: the appointment is booked and the entry is marked BOOKED.
    // Declined: the entry is removed or put back on the list, and the next
    // eligible patient (if any) is returned so staff can call them.
    public OfferResult recordOfferResponse(int entryId, int slotId, boolean accepted, boolean removeFromWaitlist) {
        WaitlistEntry entry = requireEntry(entryId);

        AvailabilitySlot slot = professionalCatalog.findSlot(slotId);
        if (slot == null) {
            throw new IllegalArgumentException("No slot with id " + slotId + ".");
        }
        if (!slot.isAvailable()) {
            throw new IllegalStateException("Slot " + slotId + " is no longer available.");
        }
        if (!entry.matches(slot)) {
            throw new IllegalArgumentException("Waitlist entry " + entryId + " is not eligible for slot " + slotId + ".");
        }

        WaitlistOffer offer = entry.makeOffer(slot);

        if (accepted) {
            offer.accept();
            Appointment a = appointmentCatalog.makeAppointment(entry.getPatient(), slot.getProfessional(), slot, "Booked from waitlist", null);
            a.confirm();
            entry.markBooked();
            appointmentCatalog.save(a);
            waitlistCatalog.save(entry);
            return new OfferResult(a.getAppointmentId(), null);
        }

        offer.decline();
        if (removeFromWaitlist) {
            waitlistCatalog.remove(entryId);
        } else {
            entry.markWaiting();
            waitlistCatalog.save(entry);
        }
        return new OfferResult(0, nextCandidate(slot));
    }

    public List<MedicalProfessional> listProfessionals() {
        return professionalCatalog.getAll();
    }

    public List<Specialty> listSpecialties() {
        return specialtyCatalog.getAll();
    }

    public List<WaitlistEntry> listWaitlist() {
        return waitlistCatalog.getAll();
    }

    // The best eligible entry that has not already declined this slot, or null.
    private WaitlistEntry nextCandidate(AvailabilitySlot slot) {
        for (WaitlistEntry e : waitlistCatalog.findEligible(slot, slot.getProfessional())) {
            if (!hasDeclined(e, slot)) {
                return e;
            }
        }
        return null;
    }

    private static boolean hasDeclined(WaitlistEntry entry, AvailabilitySlot slot) {
        for (WaitlistOffer o : entry.getOffers()) {
            if (o.getSlot() == slot && o.getOutcome() == OfferOutcome.DECLINED) {
                return true;
            }
        }
        return false;
    }

    // New entries go to the end: one lower than the lowest priority still waiting.
    private int nextPriority() {
        int max = 0;
        for (WaitlistEntry e : waitlistCatalog.getAll()) {
            if (e.getStatus() == WaitlistStatus.WAITING || e.getStatus() == WaitlistStatus.OFFERED) {
                max = Math.max(max, e.getPriority());
            }
        }
        return max + 1;
    }

    // Throws if there is no entry with that id.
    private WaitlistEntry requireEntry(int entryId) {
        WaitlistEntry entry = waitlistCatalog.getEntry(entryId);
        if (entry == null) {
            throw new IllegalArgumentException("No waitlist entry with id " + entryId + ".");
        }
        return entry;
    }
}
