package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.function.IntFunction;
import model.ClinicalRecord;
import model.Consultation;
import model.Insurance;
import model.MedicalProfessional;
import model.Patient;
import model.Referral;
import model.Specialty;

// Saves a patient together with their clinical record, insurances and referrals.
// Consultations are saved by AppointmentMapper, because each one belongs to an appointment.
public class PatientMapper extends AbstractSqliteMapper<Patient> {

    private final IntFunction<MedicalProfessional> professionals;
    private final IntFunction<Specialty> specialties;

    public PatientMapper(Connection connection, IntFunction<MedicalProfessional> professionals, IntFunction<Specialty> specialties) {
        super(connection);
        this.professionals = professionals;
        this.specialties = specialties;
    }

    // Case-insensitive match on full name, phone or RAMQ number.
    public List<Patient> search(String query) {
        String like = "%" + (query == null ? "" : query.trim().toLowerCase()) + "%";
        return query("SELECT * FROM patient WHERE lower(first_name || ' ' || last_name) LIKE ? "
                + "OR phone LIKE ? OR lower(ifnull(ramq_number, '')) LIKE ? ORDER BY patient_id", like, like, like);
    }

    @Override
    protected String table() { return "patient"; }

    @Override
    protected String idColumn() { return "patient_id"; }

    @Override
    protected String[] columns() {
        return new String[] {"patient_id", "first_name", "last_name", "phone", "date_of_birth", "address", "ramq_number"};
    }

    @Override
    protected int idOf(Patient p) { return p.getPatientId(); }

    @Override
    protected Patient toObject(ResultSet rs) throws SQLException {
        int id = rs.getInt("patient_id");

        List<Consultation> consultations = rows(
                "SELECT c.* FROM consultation c JOIN clinical_record r ON r.record_id = c.record_id "
                        + "WHERE r.patient_id = ? ORDER BY c.consultation_id",
                r -> new Consultation(r.getInt("consultation_id"), dateTime(r, "date_time"), r.getString("observations"),
                        r.getString("diagnosis"), r.getString("treatments"), r.getString("follow_up"),
                        professionals.apply(r.getInt("professional_id"))),
                id);
        List<ClinicalRecord> records = rows(
                "SELECT * FROM clinical_record WHERE patient_id = ?",
                r -> new ClinicalRecord(r.getInt("record_id"), r.getString("record_type"), r.getString("content"),
                        dateTime(r, "created_at"), consultations),
                id);
        if (records.isEmpty()) {
            throw new SQLException("Patient " + id + " has no clinical record.");
        }

        Patient p = new Patient(id, rs.getString("first_name"), rs.getString("last_name"), date(rs, "date_of_birth"),
                rs.getString("phone"), rs.getString("address"), rs.getString("ramq_number"), records.get(0));

        for (Insurance i : rows("SELECT * FROM insurance WHERE patient_id = ? ORDER BY insurance_id",
                r -> new Insurance(r.getInt("insurance_id"), r.getString("insurance_number"), r.getString("type"), r.getString("provider")),
                id)) {
            p.addInsurance(i);
        }

        for (Referral ref : rows("SELECT * FROM referral WHERE patient_id = ? ORDER BY referral_id",
                r -> new Referral(r.getInt("referral_id"), professionals.apply(r.getInt("referrer_id")),
                        professionals.apply(intOrZero(r, "requested_professional_id")),
                        specialties.apply(intOrZero(r, "requested_specialty_id")),
                        r.getString("clinical_reason"), r.getString("priority"), r.getString("details"),
                        r.getString("type"), r.getString("status"), dateTime(r, "created_at")),
                id)) {
            p.addReferral(ref);
        }
        return p;
    }

    @Override
    protected void bind(PreparedStatement ps, Patient p) throws SQLException {
        set(ps, p.getPatientId(), p.getFirstName(), p.getLastName(), p.getPhone(), p.getDateOfBirth(), p.getAddress(), p.getRamqNumber());
    }

    @Override
    protected void saveChildren(Patient p) throws SQLException {
        ClinicalRecord record = p.getClinicalRecord();
        run("INSERT INTO clinical_record (record_id, patient_id, record_type, content, created_at) VALUES (?, ?, ?, ?, ?) "
                + "ON CONFLICT(record_id) DO UPDATE SET content = excluded.content",
                record.getRecordId(), p.getPatientId(), record.getRecordType(), record.getContent(), record.getCreatedAt());

        for (Insurance i : p.getInsurances()) {
            run("INSERT INTO insurance (insurance_id, patient_id, insurance_number, type, provider) VALUES (?, ?, ?, ?, ?) "
                    + "ON CONFLICT(insurance_id) DO NOTHING",
                    i.getInsuranceId(), p.getPatientId(), i.getInsuranceNumber(), i.getType(), i.getProvider());
        }

        for (Referral r : p.getReferrals()) {
            run("INSERT INTO referral (referral_id, patient_id, referrer_id, requested_specialty_id, requested_professional_id, "
                    + "type, details, clinical_reason, priority, status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "ON CONFLICT(referral_id) DO UPDATE SET status = excluded.status",
                    r.getReferralId(), p.getPatientId(), r.getReferrer().getProfessionalId(),
                    r.getRequestedSpecialty() == null ? null : r.getRequestedSpecialty().getSpecialtyId(),
                    r.getRequestedProfessional() == null ? null : r.getRequestedProfessional().getProfessionalId(),
                    r.getType(), r.getDetails(), r.getClinicalReason(), r.getPriority(), r.getStatus(), r.getCreatedAt());
        }
    }
}
