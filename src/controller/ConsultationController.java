package controller;

import catalog.AppointmentCatalog;
import catalog.MedicalProfessionalCatalog;
import model.Appointment;
import model.Consultation;
import model.MedicalProfessional;

public class ConsultationController {

    private final AppointmentCatalog appointmentCatalog;
    private final MedicalProfessionalCatalog professionalCatalog;

    private int currentProfessionalId;

    public ConsultationController(AppointmentCatalog appointmentCatalog, MedicalProfessionalCatalog professionalCatalog) {
        this.appointmentCatalog = appointmentCatalog;
        this.professionalCatalog = professionalCatalog;
    }

    public void setCurrentProfessional(int professionalId) {
        if (professionalCatalog.getProfessional(professionalId) == null) {
            throw new IllegalArgumentException("No professional with id " + professionalId + ".");
        }
        this.currentProfessionalId = professionalId;
    }

    // Records the consultation on the appointment and adds it to the patient's clinical record.
    public int recordConsultation(int appointmentId, String observations, String diagnosis, String treatments, String followUp) {
        MedicalProfessional professional = professionalCatalog.getProfessional(currentProfessionalId);
        if (professional == null) {
            throw new IllegalStateException("Select the professional first.");
        }

        Appointment appointment = appointmentCatalog.getAppointment(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("No appointment with id " + appointmentId + ".");
        }

        if (!validate(observations, diagnosis, treatments)) {
            throw new IllegalArgumentException("Observations, diagnosis and treatments are required.");
        }

        String notes = (followUp == null) ? "" : followUp.trim();
        Consultation c = appointment.makeConsultation(observations.trim(), diagnosis.trim(), treatments.trim(), notes, professional);
        appointment.getPatient().updateClinicalRecord(c);
        appointmentCatalog.save(appointment);
        return c.getConsultationId();
    }

    private boolean validate(String observations, String diagnosis, String treatments) {
        return observations != null && !observations.isBlank()
                && diagnosis != null && !diagnosis.isBlank()
                && treatments != null && !treatments.isBlank();
    }
}
