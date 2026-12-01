package controller;

import java.util.ArrayList;
import java.util.List;
import calendar.CalendarEvent;
import calendar.CalendarExportGateway;
import calendar.ExportCriteria;
import catalog.AppointmentCatalog;
import catalog.MedicalProfessionalCatalog;
import catalog.PatientCatalog;
import model.Appointment;
import model.MedicalProfessional;
import model.Patient;

public class CalendarExportController {

    private final AppointmentCatalog appointmentCatalog;
    private final PatientCatalog patientCatalog;
    private final MedicalProfessionalCatalog professionalCatalog;
    private final CalendarExportGateway gateway;

    public CalendarExportController(AppointmentCatalog appointmentCatalog, PatientCatalog patientCatalog,
                                    MedicalProfessionalCatalog professionalCatalog, CalendarExportGateway gateway) {
        this.appointmentCatalog = appointmentCatalog;
        this.patientCatalog = patientCatalog;
        this.professionalCatalog = professionalCatalog;
        this.gateway = gateway;
    }

    public int exportAppointments(ExportCriteria criteria, String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("A file path is required.");
        }
        requireTarget(criteria);

        List<Appointment> appointments = appointmentCatalog.findForExport(criteria);
        List<CalendarEvent> events = toEvents(appointments, criteria.includesPatientNames());
        if (events.isEmpty()) {
            throw new IllegalStateException("No appointments to export.");
        }
        return gateway.export(events, filePath.trim());
    }

    public List<MedicalProfessional> listProfessionals() {
        return professionalCatalog.getAll();
    }

    public List<Patient> findPatients(String query) {
        return patientCatalog.search(query);
    }

    public List<String> listReferralTypes() {
        return List.of("SPECIALTY", "PROFESSIONAL");
    }

    private List<CalendarEvent> toEvents(List<Appointment> appointments, boolean includePatientNames) {
        List<CalendarEvent> events = new ArrayList<>();
        for (Appointment a : appointments) {
            events.add(a.toCalendarEvent(includePatientNames));
        }
        return events;
    }

    private void requireTarget(ExportCriteria criteria) {
        switch (criteria.getExportType()) {
            case PROFESSIONAL:
                if (professionalCatalog.getProfessional(criteria.getProfessionalId()) == null) {
                    throw new IllegalArgumentException("No professional with id " + criteria.getProfessionalId() + ".");
                }
                break;
            case PATIENT:
                if (patientCatalog.getPatient(criteria.getPatientId()) == null) {
                    throw new IllegalArgumentException("No patient with id " + criteria.getPatientId() + ".");
                }
                break;
            case REFERRAL_TYPE:
                String type = criteria.getReferralType();
                boolean known = false;
                for (String t : listReferralTypes()) {
                    if (t.equalsIgnoreCase(type)) {
                        known = true;
                    }
                }
                if (!known) {
                    throw new IllegalArgumentException("Referral type must be one of " + listReferralTypes() + ".");
                }
                break;
        }
    }
}