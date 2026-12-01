package calendar;

import java.time.LocalDate;
import model.Appointment;

public class ExportCriteria {

    private final ExportType exportType;
    private final int professionalId;
    private final int patientId;
    private final String referralType;
    private final LocalDate startDate; // null means today

    public ExportCriteria(ExportType exportType, int professionalId, int patientId, String referralType, LocalDate startDate) {
        if (exportType == null) {
            throw new IllegalArgumentException("An export type is required.");
        }
        this.exportType = exportType;
        this.professionalId = professionalId;
        this.patientId = patientId;
        this.referralType = referralType;
        this.startDate = startDate;
    }

    public static ExportCriteria forProfessional(int professionalId, LocalDate startDate) {
        return new ExportCriteria(ExportType.PROFESSIONAL, professionalId, 0, null, startDate);
    }

    public static ExportCriteria forPatient(int patientId, LocalDate startDate) {
        return new ExportCriteria(ExportType.PATIENT, 0, patientId, null, startDate);
    }

    public static ExportCriteria forReferralType(String referralType, LocalDate startDate) {
        return new ExportCriteria(ExportType.REFERRAL_TYPE, 0, 0, referralType, startDate);
    }

    public LocalDate effectiveStartDate() {
        return (startDate != null) ? startDate : LocalDate.now();
    }

    public boolean includesPatientNames() {
        return exportType != ExportType.PROFESSIONAL;
    }

    public boolean matches(Appointment appointment) {
        if (appointment.getStartTime().toLocalDate().isBefore(effectiveStartDate())) {
            return false;
        }
        switch (exportType) {
            case PROFESSIONAL:
                return appointment.getProfessional().getProfessionalId() == professionalId;
            case PATIENT:
                return appointment.getPatient().getPatientId() == patientId;
            case REFERRAL_TYPE:
                return appointment.getReferral() != null
                        && appointment.getReferral().getType().equalsIgnoreCase(referralType);
            default:
                return false;
        }
    }

    public ExportType getExportType() { return exportType; }
    public int getProfessionalId() { return professionalId; }
    public int getPatientId() { return patientId; }
    public String getReferralType() { return referralType; }
    public LocalDate getStartDate() { return startDate; }
}