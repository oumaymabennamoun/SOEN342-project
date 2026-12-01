package catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.time.LocalDateTime;
import java.util.Map;
import calendar.ExportCriteria;
import model.Appointment;
import model.AppointmentStatus;
import model.AvailabilitySlot;
import model.MedicalProfessional;
import model.Patient;
import model.Referral;
import persistence.AppointmentMapper;
public class AppointmentCatalog {

    private final Map<Integer, Appointment> appointments = new LinkedHashMap<>();
    private final AppointmentMapper mapper; // null = kept in memory only (nothing is saved)

    public AppointmentCatalog() {
        this(null);
    }

    // Loads everything already saved in the database.
    public AppointmentCatalog(AppointmentMapper mapper) {
        this.mapper = mapper;
        if (mapper != null) {
            for (Appointment x : mapper.findAll()) {
                appointments.put(x.getAppointmentId(), x);
            }
        }
    }

    // SD_UC01c: creates the appointment, marks the slot unavailable, then stores it.
    public Appointment makeAppointment(Patient patient, MedicalProfessional professional, AvailabilitySlot slot, String reason,Referral referral) {
        // a booked appointment must be within the professional's availability
        if (!professional.getSlots().contains(slot)) {
            throw new IllegalArgumentException("That slot is not part of this professional's availability.");
        }
        
        LocalDateTime start = slot.getDate().atTime(slot.getStartTime());
        LocalDateTime end = slot.getDate().atTime(slot.getEndTime());
        
        //a professional may not be double booked
        if (!isProfessionalFree(professional, start, end)) {
            throw new IllegalStateException("The professional is already booked at that time.");
        }
        slot.markUnavailable();
        Appointment a = new Appointment(patient, professional, slot, reason,referral);
        appointments.put(a.getAppointmentId(), a);
        return a;
    }

    // Returns null if there is no appointment with that id.
    public Appointment getAppointment(int appointmentId) {
        return appointments.get(appointmentId);
    }

    // All appointments of this patient, earliest first.
    public List<Appointment> getAppointmentsFor(Patient patient) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments.values()) {
            if (a.getPatient() == patient) {
                result.add(a);
            }
        }
        result.sort(Comparator.comparing(Appointment::getStartTime));
        return result;
    }

    public boolean isProfessionalFree(MedicalProfessional professional, LocalDateTime start, LocalDateTime end) {
        for (Appointment a : appointments.values()) {
            if (a.getProfessional().equals(professional)
                    && a.getStatus() != AppointmentStatus.CANCELLED
                    && start.isBefore(a.getEndTime())
                    && a.getStartTime().isBefore(end)) {
                return false;
            }
        }
        return true;
    }

     public void cancel(int appointmentId) {
        Appointment a = appointments.get(appointmentId);
        if (a == null) {
            throw new IllegalArgumentException("No appointment with id " + appointmentId + ".");
        }
        a.cancel();
        a.getSlot().markAvailable();
        save(a);
    }

    // Saves the appointment, its slot status and its consultation (call after every change).
    public void save(Appointment appointment) {
        if (mapper != null) {
            mapper.update(appointment);
        }
    }
     public List<Appointment> findForExport(ExportCriteria criteria) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments.values()) {
            if (a.getStatus() != AppointmentStatus.CANCELLED && criteria.matches(a)) {
                result.add(a);
            }
        }
        result.sort(Comparator.comparing(Appointment::getStartTime));
        return result;
    }
}
