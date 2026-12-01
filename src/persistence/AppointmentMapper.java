package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.IntFunction;
import calendar.ExportCriteria;
import model.Appointment;
import model.AppointmentStatus;
import model.AvailabilitySlot;
import model.Consultation;
import model.MedicalProfessional;
import model.Patient;
import model.Referral;
import model.Resource;
import model.ResourceAllocation;

// Saves an appointment together with its slot status, consultation and resource allocations.
public class AppointmentMapper extends AbstractSqliteMapper<Appointment> {

    private final IntFunction<Patient> patients;
    private final IntFunction<MedicalProfessional> professionals;
    private final IntFunction<AvailabilitySlot> slots;
    private final IntFunction<Referral> referrals;
    private final IntFunction<Resource> resources;

    public AppointmentMapper(Connection connection, IntFunction<Patient> patients, IntFunction<MedicalProfessional> professionals,
                             IntFunction<AvailabilitySlot> slots, IntFunction<Referral> referrals, IntFunction<Resource> resources) {
        super(connection);
        this.patients = patients;
        this.professionals = professionals;
        this.slots = slots;
        this.referrals = referrals;
        this.resources = resources;
    }

    // Loads every appointment, then gives the active ones their resources back.
    @Override
    public List<Appointment> findAll() {
        List<Appointment> all = super.findAll();
        try {
            for (Appointment a : all) {
                if (a.getStatus() == AppointmentStatus.CANCELLED) {
                    continue;
                }
                List<int[]> allocations = rows("SELECT resource_id, quantity FROM resource_allocation WHERE appointment_id = ?",
                        r -> new int[] {r.getInt("resource_id"), r.getInt("quantity")}, a.getAppointmentId());
                for (int[] al : allocations) {
                    a.allocate(resources.apply(al[0]), al[1]);
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not read from the database: " + e.getMessage(), e);
        }
        return all;
    }

    public List<Appointment> findByPatient(int patientId) {
        return query("SELECT * FROM appointment WHERE patient_id = ? ORDER BY start_time", patientId);
    }

    // Appointments of this professional (not cancelled) that overlap [start, end).
    public List<Appointment> findOverlapping(int professionalId, LocalDateTime start, LocalDateTime end) {
        return query("SELECT * FROM appointment WHERE professional_id = ? AND status <> 'CANCELLED' "
                + "AND start_time < ? AND ? < end_time ORDER BY start_time", professionalId, end, start);
    }

    // Same rule as AppointmentCatalog.findForExport, done in SQL.
    public List<Appointment> findForExport(ExportCriteria criteria) {
        String sql = "SELECT a.* FROM appointment a LEFT JOIN referral r ON r.referral_id = a.referral_id "
                + "WHERE a.status <> 'CANCELLED' AND a.start_time >= ? AND ";
        LocalDateTime from = criteria.effectiveStartDate().atStartOfDay();
        switch (criteria.getExportType()) {
            case PROFESSIONAL:
                return query(sql + "a.professional_id = ? ORDER BY a.start_time", from, criteria.getProfessionalId());
            case PATIENT:
                return query(sql + "a.patient_id = ? ORDER BY a.start_time", from, criteria.getPatientId());
            default:
                return query(sql + "upper(r.type) = upper(?) ORDER BY a.start_time", from, criteria.getReferralType());
        }
    }

    @Override
    protected String table() { return "appointment"; }

    @Override
    protected String idColumn() { return "appointment_id"; }

    @Override
    protected String[] columns() {
        return new String[] {"appointment_id", "patient_id", "professional_id", "slot_id", "referral_id",
                "start_time", "end_time", "status", "reason", "additional_notes"};
    }

    @Override
    protected int idOf(Appointment a) { return a.getAppointmentId(); }

    @Override
    protected Appointment toObject(ResultSet rs) throws SQLException {
        int id = rs.getInt("appointment_id");
        Patient patient = patients.apply(rs.getInt("patient_id"));

        // The consultation object already lives in the patient's clinical record (loaded by PatientMapper).
        Consultation consultation = null;
        List<Integer> ids = rows("SELECT consultation_id FROM consultation WHERE appointment_id = ?", r -> r.getInt(1), id);
        if (!ids.isEmpty()) {
            for (Consultation c : patient.getClinicalRecord().getConsultations()) {
                if (c.getConsultationId() == ids.get(0)) {
                    consultation = c;
                }
            }
        }

        return new Appointment(id, patient, professionals.apply(rs.getInt("professional_id")), slots.apply(rs.getInt("slot_id")),
                rs.getString("reason"), referrals.apply(intOrZero(rs, "referral_id")),
                AppointmentStatus.valueOf(rs.getString("status")), rs.getString("additional_notes"), consultation);
    }

    @Override
    protected void bind(PreparedStatement ps, Appointment a) throws SQLException {
        set(ps, a.getAppointmentId(), a.getPatient().getPatientId(), a.getProfessional().getProfessionalId(),
                a.getSlot().getSlotId(), a.getReferral() == null ? null : a.getReferral().getReferralId(),
                a.getStartTime(), a.getEndTime(), a.getStatus(), a.getReason(), a.getAdditionalNotes());
    }

    @Override
    protected void saveChildren(Appointment a) throws SQLException {
        // booking and cancelling change the slot, so its status is saved with the appointment
        run("UPDATE availability_slot SET status = ? WHERE slot_id = ?", a.getSlot().getStatus(), a.getSlot().getSlotId());

        Consultation c = a.getConsultation();
        if (c != null) {
            run("INSERT INTO consultation (consultation_id, record_id, professional_id, appointment_id, date_time, "
                    + "observations, diagnosis, treatments, follow_up) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "ON CONFLICT(consultation_id) DO NOTHING",
                    c.getConsultationId(), a.getPatient().getClinicalRecord().getRecordId(),
                    c.getProfessional().getProfessionalId(), a.getAppointmentId(), c.getDateTime(),
                    c.getObservations(), c.getDiagnosis(), c.getTreatments(), c.getFollowUp());
        }

        for (ResourceAllocation al : a.getAllocations()) {
            run("INSERT INTO resource_allocation (appointment_id, resource_id, quantity) VALUES (?, ?, ?) "
                    + "ON CONFLICT(appointment_id, resource_id) DO UPDATE SET quantity = excluded.quantity",
                    a.getAppointmentId(), al.getResource().getResourceId(), al.getQuantity());
        }
    }
}
