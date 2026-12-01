package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.function.IntFunction;
import model.AvailabilitySlot;
import model.AvailabilityStatus;
import model.MedicalProfessional;
import model.Specialty;

// Saves a professional together with all of its availability slots.
public class MedicalProfessionalMapper extends AbstractSqliteMapper<MedicalProfessional> {

    private final IntFunction<Specialty> specialties; // finds an already loaded specialty by id

    public MedicalProfessionalMapper(Connection connection, IntFunction<Specialty> specialties) {
        super(connection);
        this.specialties = specialties;
    }

    public List<MedicalProfessional> findBySpecialty(int specialtyId) {
        return query("SELECT * FROM medical_professional WHERE specialty_id = ? ORDER BY professional_id", specialtyId);
    }

    @Override
    protected String table() { return "medical_professional"; }

    @Override
    protected String idColumn() { return "professional_id"; }

    @Override
    protected String[] columns() {
        return new String[] {"professional_id", "specialty_id", "first_name", "last_name", "title", "phone", "license_number"};
    }

    @Override
    protected int idOf(MedicalProfessional mp) { return mp.getProfessionalId(); }

    @Override
    protected MedicalProfessional toObject(ResultSet rs) throws SQLException {
        int id = rs.getInt("professional_id");
        MedicalProfessional mp = new MedicalProfessional(id, rs.getString("first_name"), rs.getString("last_name"),
                rs.getString("title"), rs.getString("phone"), rs.getString("license_number"),
                specialties.apply(rs.getInt("specialty_id")));

        List<AvailabilitySlot> slots = rows(
                "SELECT * FROM availability_slot WHERE professional_id = ? ORDER BY slot_date, start_time",
                r -> new AvailabilitySlot(r.getInt("slot_id"), date(r, "slot_date"), time(r, "start_time"),
                        time(r, "end_time"), AvailabilityStatus.valueOf(r.getString("status"))),
                id);
        for (AvailabilitySlot s : slots) {
            mp.addSlot(s);
        }
        return mp;
    }

    @Override
    protected void bind(PreparedStatement ps, MedicalProfessional mp) throws SQLException {
        set(ps, mp.getProfessionalId(), mp.getSpecialty().getSpecialtyId(), mp.getFirstName(), mp.getLastName(),
                mp.getTitle(), mp.getPhone(), mp.getLicenseNumber());
    }

    @Override
    protected void saveChildren(MedicalProfessional mp) throws SQLException {
        for (AvailabilitySlot s : mp.getSlots()) {
            run("INSERT INTO availability_slot (slot_id, professional_id, slot_date, start_time, end_time, status) "
                    + "VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT(slot_id) DO UPDATE SET status = excluded.status",
                    s.getSlotId(), mp.getProfessionalId(), s.getDate(), s.getStartTime(), s.getEndTime(), s.getStatus());
        }
    }
}
