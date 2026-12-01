package controller;

import java.util.List;
import catalog.MedicalProfessionalCatalog;
import catalog.PatientCatalog;
import catalog.SpecialtyCatalog;
import model.MedicalProfessional;
import model.Patient;
import model.Referral;
import model.Specialty;

public class ReferralController {

    public static final List<String> PRIORITIES = List.of("LOW", "MEDIUM", "HIGH");

    private final PatientCatalog patientCatalog;
    private final MedicalProfessionalCatalog professionalCatalog;
    private final SpecialtyCatalog specialtyCatalog;

    private int currentProfessionalId;

    public ReferralController(PatientCatalog patientCatalog, MedicalProfessionalCatalog professionalCatalog, SpecialtyCatalog specialtyCatalog) {
        this.patientCatalog = patientCatalog;
        this.professionalCatalog = professionalCatalog;
        this.specialtyCatalog = specialtyCatalog;
    }

    public void setCurrentProfessional(int professionalId) {
        if (professionalCatalog.getProfessional(professionalId) == null) {
            throw new IllegalArgumentException("No professional with id " + professionalId + ".");
        }
        this.currentProfessionalId = professionalId;
    }

    public int createReferral(int patientId, int requestedSpecialtyId, int requestedProfessionalId,
                              String clinicalReason, String priority, String details) {
        MedicalProfessional referrer = professionalCatalog.getProfessional(currentProfessionalId);
        if (referrer == null) {
            throw new IllegalStateException("Select the referring professional first.");
        }

        Patient patient = patientCatalog.getPatient(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("No patient with id " + patientId + ".");
        }

        Specialty specialty = null;
        if (requestedSpecialtyId != 0) {
            specialty = specialtyCatalog.getSpecialty(requestedSpecialtyId);
            if (specialty == null) {
                throw new IllegalArgumentException("No specialty with id " + requestedSpecialtyId + ".");
            }
        }

        MedicalProfessional requested = null;
        if (requestedProfessionalId != 0) {
            requested = professionalCatalog.getProfessional(requestedProfessionalId);
            if (requested == null) {
                throw new IllegalArgumentException("No professional with id " + requestedProfessionalId + ".");
            }
        }

        //a referral must identify a requested specialty or professional
        if (specialty == null && requested == null) {
            throw new IllegalArgumentException("A referral must identify a requested specialty or professional.");
        }

        if (!validate(clinicalReason, priority, details)) {
            throw new IllegalArgumentException("A clinical reason is required and the priority must be one of " + PRIORITIES + ".");
        }

        String cleanDetails = (details == null) ? "" : details.trim();
        Referral referral = patient.makeReferral(referrer, requested, specialty,
                clinicalReason.trim(), priority.trim().toUpperCase(), cleanDetails);
        patientCatalog.save(patient);
        return referral.getReferralId();
    }

    public List<Specialty> listSpecialties() {
        return specialtyCatalog.getAll();
    }

    private boolean validate(String clinicalReason, String priority, String details) {
        if (clinicalReason == null || clinicalReason.isBlank()) {
            return false;
        }
        return priority != null && PRIORITIES.contains(priority.trim().toUpperCase());
    }
}