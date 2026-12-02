import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import calendar.CalendarEvent;
import catalog.AppointmentCatalog;
import model.Appointment;
import model.AvailabilitySlot;
import model.MedicalProfessional;
import model.Patient;
import model.Referral;
import model.Resource;
import model.ResourceType;
import model.Specialty;

// one test per OCL constraint in OCLConstraints.txt for Iteration 3.
class OclRulesTest {

    // getting today's date and adding one day to it so that we can use it in the tests.
    private static final LocalDate DAY = LocalDate.now().plusDays(1);

    // variables that the OCL tests will use.
    private Specialty cardiology;
    private MedicalProfessional doctor;
    private Patient patient;
    private AppointmentCatalog catalog;

    // making sure set up runs before each test, so the tests don't affect each other.
    @BeforeEach
    void setUp() {
        cardiology = new Specialty("Cardiology", true);
        doctor = new MedicalProfessional("Elodie", "Martin", "Dr.", "5145550100", "LIC-1", cardiology);
        patient = new Patient("Sam", "Roy", null, "5145550101", null, null);
        catalog = new AppointmentCatalog();
    }

    // reusable method to create a slot and add it to the doctor's availability.
    private AvailabilitySlot slot(String start, String end) {
        AvailabilitySlot s = new AvailabilitySlot(DAY, LocalTime.parse(start), LocalTime.parse(end));
        assertTrue(doctor.addSlot(s));
        return s;
    }

    // OCL 1: startTime < endTime
    // "Every appointment must have a start time earlier than its end time."
    @Test
    void appointmentMustStartBeforeItEnds() {
        AvailabilitySlot bad = slot("10:00", "10:00");
        assertThrows(IllegalArgumentException.class, () -> new Appointment(patient, doctor, bad, "checkup", null));

        Appointment ok = new Appointment(patient, doctor, slot("11:00", "11:30"), "checkup", null);
        assertTrue(ok.getStartTime().isBefore(ok.getEndTime()));
    }

    // OCL 2: referral identifies a referrer.
    // "Every referral must identify a referring professional."
    @Test
    void referralNeedsReferrer() {
        assertThrows(IllegalArgumentException.class,
                () -> new Referral(null, null, cardiology, "chest pain", "HIGH", "details"));
    }

    // OCL 3: referral identifies a requested specialty or professional.
    // "Every referral must identify a requested specialty or professional."
    @Test
    void referralNeedsSpecialtyOrProfessional() {
        assertThrows(IllegalArgumentException.class,
                () -> new Referral(doctor, null, null, "chest pain", "HIGH", "details"));
        assertDoesNotThrow(() -> new Referral(doctor, null, cardiology, "chest pain", "HIGH", "details"));
        assertDoesNotThrow(() -> new Referral(doctor, doctor, null, "chest pain", "HIGH", "details"));
    }

    // OCL 4: booked appointment lies within the professional's availability
    // "A booked appointment must be within the availability period of the professional's schedule."
    @Test
    void appointmentMustUseAProfessionalsOwnSlot() {
        AvailabilitySlot foreign = new AvailabilitySlot(DAY, LocalTime.of(9, 0), LocalTime.of(9, 30)); // never added
        
        // we expect this to be rejected because the slot is not in the doctor's availability.
        assertThrows(IllegalArgumentException.class,
                () -> catalog.makeAppointment(patient, doctor, foreign, "checkup", null));

        // this successfully creates the appointment.
        AvailabilitySlot own = slot("09:00", "09:30");
        Appointment a = catalog.makeAppointment(patient, doctor, own, "checkup", null);
        assertEquals(own.getDate().atTime(own.getStartTime()), a.getStartTime());
        assertEquals(own.getDate().atTime(own.getEndTime()), a.getEndTime());
    }

    // OCL 5: no double booking of a professional.
    // "A professional may not be double booked."
    @Test
    void professionalCannotBeDoubleBooked() {
        // back-to-back appointments are allowed.
        AvailabilitySlot first = slot("09:00", "09:30");
        AvailabilitySlot second = slot("09:30", "10:00");

        Appointment a1 = catalog.makeAppointment(patient, doctor, first, "a", null);
        assertNotNull(a1);
        // second appointment.
        assertDoesNotThrow(() -> catalog.makeAppointment(patient, doctor, second, "b", null)); // 9:30 touches, no overlap

        assertFalse(catalog.isProfessionalFree(doctor, DAY.atTime(9, 15), DAY.atTime(9, 45)));
        assertTrue(catalog.isProfessionalFree(doctor, DAY.atTime(10, 0), DAY.atTime(10, 30)));
    }

    @Test
    void cancelledAppointmentFreesTheProfessional() {
        AvailabilitySlot s = slot("09:00", "09:30");
        Appointment a = catalog.makeAppointment(patient, doctor, s, "a", null);
        a.confirm(); // changes status to confirmed.
        // freeing the professional's schedule.
        catalog.cancel(a.getAppointmentId());
        assertTrue(catalog.isProfessionalFree(doctor, DAY.atTime(9, 0), DAY.atTime(9, 30)));
    }

    // OCL 6: no double booking of a resource
    // "No resources may be double booked."
    @Test
    void resourceCannotBeDoubleBooked() {
        Resource room = new Resource("Room 1", ResourceType.ROOM);
        MedicalProfessional other = new MedicalProfessional("John", "Doe", "Dr.", "5145550102", "LIC-2", cardiology);
        AvailabilitySlot s1 = slot("09:00", "09:30");
        AvailabilitySlot s2 = new AvailabilitySlot(DAY, LocalTime.of(9, 0), LocalTime.of(9, 30));
        other.addSlot(s2); // both doctors are available now.

        Appointment a1 = catalog.makeAppointment(patient, doctor, s1, "a", null);
        Appointment a2 = catalog.makeAppointment(patient, other, s2, "b", null);

        // attempt to allocate the same resource to both appointments, which should fail.
        a1.allocate(room, 1);
        assertThrows(IllegalStateException.class, () -> a2.allocate(room, 1));
    }

    // iCal privacy rules, cannot see patient identity.
    @Test
    void professionalCalendarHidesPatientName() {
        Appointment a = new Appointment(patient, doctor, slot("09:00", "09:30"), "checkup", null);
        CalendarEvent forProfessional = a.toCalendarEvent(false);
        assertFalse(forProfessional.getSummary().contains("Sam")); // checking that the name is hidden.
        assertFalse(forProfessional.getSummary().contains("Roy"));

        CalendarEvent forPatient = a.toCalendarEvent(true);
        assertTrue(forPatient.getSummary().contains("Sam"));
    }

    // confidential information should not be exported.
    @Test
    void exportNeverLeaksConfidentialData() {
        Patient p = new Patient("Sam", "Roy", null, "5145550101", null, "ABCD12345678");
        Appointment a = new Appointment(p, doctor, slot("09:00", "09:30"), "arrhythmia", null);
        for (boolean names : new boolean[] {true, false}) {
            CalendarEvent e = a.toCalendarEvent(names);
            String all = e.getSummary() + e.getDescription() + e.getLocation() + e.getUid();
            assertFalse(all.contains("ABCD12345678"));
            assertFalse(all.contains("arrhythmia"));
        }
    }
}
