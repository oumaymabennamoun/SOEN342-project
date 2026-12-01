package persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.function.IntFunction;
import model.AvailabilitySlot;
import model.MedicalProfessional;
import model.OfferOutcome;
import model.Patient;
import model.Specialty;
import model.WaitlistEntry;
import model.WaitlistOffer;
import model.WaitlistStatus;

// Saves a waitlist entry together with the offers made to it.
public class WaitlistMapper extends AbstractSqliteMapper<WaitlistEntry> {

    private final IntFunction<Patient> patients;
    private final IntFunction<MedicalProfessional> professionals;
    private final IntFunction<Specialty> specialties;
    private final IntFunction<AvailabilitySlot> slots;

    public WaitlistMapper(Connection connection, IntFunction<Patient> patients, IntFunction<MedicalProfessional> professionals,
                          IntFunction<Specialty> specialties, IntFunction<AvailabilitySlot> slots) {
        super(connection);
        this.patients = patients;
        this.professionals = professionals;
        this.specialties = specialties;
        this.slots = slots;
    }

    // Same rule as WaitlistEntry.matches(slot), done in SQL. Best priority first.
    public List<WaitlistEntry> findEligible(int slotId) {
        return query("SELECT w.* FROM waitlist_entry w, availability_slot s "
                + "JOIN medical_professional m ON m.professional_id = s.professional_id "
                + "WHERE s.slot_id = ? AND w.status = 'WAITING' "
                + "AND (w.professional_id IS NULL OR w.professional_id = s.professional_id) "
                + "AND (w.specialty_id IS NULL OR w.specialty_id = m.specialty_id) "
                + "AND (w.start_date IS NULL OR w.start_date <= s.slot_date) "
                + "AND (w.end_date IS NULL OR s.slot_date <= w.end_date) "
                + "ORDER BY w.priority, w.request_date, w.entry_id", slotId);
    }

    @Override
    protected String table() { return "waitlist_entry"; }

    @Override
    protected String idColumn() { return "entry_id"; }

    @Override
    protected String[] columns() {
        return new String[] {"entry_id", "patient_id", "professional_id", "specialty_id", "request_date",
                "priority", "status", "start_date", "end_date"};
    }

    @Override
    protected int idOf(WaitlistEntry e) { return e.getEntryId(); }

    @Override
    protected WaitlistEntry toObject(ResultSet rs) throws SQLException {
        int id = rs.getInt("entry_id");
        List<WaitlistOffer> offers = rows("SELECT * FROM waitlist_offer WHERE entry_id = ? ORDER BY offer_id",
                r -> new WaitlistOffer(r.getInt("offer_id"), dateTime(r, "offer_date"),
                        OfferOutcome.valueOf(r.getString("outcome")), slots.apply(r.getInt("slot_id"))),
                id);
        return new WaitlistEntry(id, date(rs, "request_date"), rs.getInt("priority"), WaitlistStatus.valueOf(rs.getString("status")),
                date(rs, "start_date"), date(rs, "end_date"), patients.apply(rs.getInt("patient_id")),
                professionals.apply(intOrZero(rs, "professional_id")), specialties.apply(intOrZero(rs, "specialty_id")), offers);
    }

    @Override
    protected void bind(PreparedStatement ps, WaitlistEntry e) throws SQLException {
        set(ps, e.getEntryId(), e.getPatient().getPatientId(),
                e.getProfessional() == null ? null : e.getProfessional().getProfessionalId(),
                e.getSpecialty() == null ? null : e.getSpecialty().getSpecialtyId(),
                e.getRequestDate(), e.getPriority(), e.getStatus(), e.getStartDate(), e.getEndDate());
    }

    @Override
    protected void saveChildren(WaitlistEntry e) throws SQLException {
        for (WaitlistOffer o : e.getOffers()) {
            run("INSERT INTO waitlist_offer (offer_id, entry_id, slot_id, offer_date, outcome) VALUES (?, ?, ?, ?, ?) "
                    + "ON CONFLICT(offer_id) DO UPDATE SET outcome = excluded.outcome",
                    o.getOfferId(), e.getEntryId(), o.getSlot().getSlotId(), o.getOfferDate(), o.getOutcome());
        }
    }
}
