
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;

import calendar.ExportCriteria;
import calendar.ExportType;
import calendar.ICal4jCalendarGateway;
import catalog.AppointmentCatalog;
import catalog.MedicalProfessionalCatalog;
import catalog.PatientCatalog;
import catalog.ResourceCatalog;
import catalog.SpecialtyCatalog;
import catalog.WaitlistCatalog;
import controller.AppointmentController;
import controller.AvailabilityController;
import controller.CalendarExportController;
import controller.ConsultationController;
import controller.ReferralController;
import controller.WaitlistController;
import csv.AvailabilityCsvExporter;
import csv.AvailabilityCsvImporter;
import database.AppointmentMapper;
import database.DatabaseConnection;
import database.MedicalProfessionalMapper;
import database.PatientMapper;
import database.ResourceMapper;
import database.SpecialtyMapper;
import database.WaitlistMapper;
import model.Appointment;
import model.AvailabilitySlot;
import model.MedicalProfessional;
import model.OfferResult;
import model.Patient;
import model.RecurrencePattern;
import model.SearchCriteria;
import model.Specialty;
import model.WaitlistEntry;
import model.WaitlistStatus;

public final class Terminal {

    private static final Scanner input = new Scanner(System.in);

    // Catalogs load everything saved in data/clinic.db and save every change back to it.
    // The order matters: each catalog can only point to objects loaded before it.
    private static final Connection db = openDatabase();
    private static final SpecialtyCatalog specialtyCatalog = new SpecialtyCatalog(new SpecialtyMapper(db));
    private static final MedicalProfessionalCatalog professionalCatalog = new MedicalProfessionalCatalog(
            new MedicalProfessionalMapper(db, specialtyCatalog::getSpecialty));
    private static final PatientCatalog patientCatalog = new PatientCatalog(
            new PatientMapper(db, professionalCatalog::getProfessional, specialtyCatalog::getSpecialty));
    private static final ResourceCatalog resourceCatalog = new ResourceCatalog(new ResourceMapper(db));
    private static final AppointmentCatalog appointmentCatalog = new AppointmentCatalog(
            new AppointmentMapper(db, patientCatalog::getPatient, professionalCatalog::getProfessional,
                    professionalCatalog::findSlot, patientCatalog::findReferral, resourceCatalog::getResource));
    private static final WaitlistCatalog waitlistCatalog = new WaitlistCatalog(
            new WaitlistMapper(db, patientCatalog::getPatient, professionalCatalog::getProfessional,
                    specialtyCatalog::getSpecialty, professionalCatalog::findSlot));

    private static final AppointmentController appointmentController = new AppointmentController(patientCatalog, professionalCatalog, appointmentCatalog, waitlistCatalog);
    private static final AvailabilityController availabilityController = new AvailabilityController(professionalCatalog, specialtyCatalog, new AvailabilityCsvImporter(),new AvailabilityCsvExporter() {
    });
    private static final ReferralController referralController = new ReferralController(patientCatalog, professionalCatalog, specialtyCatalog);
    private static final CalendarExportController calendarExportController = new CalendarExportController(appointmentCatalog, patientCatalog, professionalCatalog, new ICal4jCalendarGateway());
    private static final WaitlistController waitlistController = new WaitlistController(waitlistCatalog, patientCatalog, professionalCatalog, specialtyCatalog, appointmentCatalog);
    private static final ConsultationController consultationController = new ConsultationController(appointmentCatalog, professionalCatalog);


    public static void main(String[] args) {

        while (true) {
            System.out.print("""

                    1. Book an appointment
                    2. Search availability
                    3. Create recurring availability
                    4. Import availability from CSV
                    5. Export availability to CSV
                    6. Create a referral
                    7. Export Calendar
                    8. Cancel an appointment
                    9. Close an appointment
                    10. Record a consultation
                    11. Add a patient to the waitlist
                    12. Change waitlist priority
                    0. Exit
                    Choice:""");

            String choice = input.nextLine().trim();

            switch (choice) {
                case "1":
                    bookAppointment();
                    break;
                case "2":
                    searchAvailability();
                    break;
                case "3":
                    createRecurringAvailability();
                    break;
                case "4":
                    importCsv();
                    break;
                case "5":
                    exportCsv();
                    break;
                case "6":
                    createReferral();
                    break;
                case "7":
                    exportCalendar();
                    break;
                case "8":
                    cancelAppointment();
                    break;
                case "9":
                    closeAppointment();
                    break;
                case "10":
                    recordConsultation();
                    break;
                case "11":
                    addToWaitlist();
                    break;
                case "12":
                    changeWaitlistPriority();
                    break;
                case "0":
                    System.out.println("Goodbye.");
                    DatabaseConnection.getInstance().close();
                    input.close();
                    return;
                default:
                    System.out.println("Invalid choice. Enter a number from 0 to 12.");
                    break;
            }
        }
    }

    // UC-01 Book appointment, for a patient at the front desk or on the phone.
    // Follows SD_UC01a (requestAppointment), SD_UC01b (selectSlot) and SD_UC01c (confirmAppointment).
    private static void bookAppointment() {
        try {
            List<MedicalProfessional> professionals = appointmentController.listProfessionals();
            if (professionals.isEmpty()) {
                showError("There are no professionals yet. Import availability from CSV (option 4) first.");
                return;
            }

            int patientId = identifyPatient();
            showProfessionals(professionals);
            int professionalId = readInt("Professional id: ");
            LocalDate date = readDate("Preferred date (YYYY-MM-DD): ");
            LocalTime time = readTime("Preferred time (HH:MM): ");
            String reason = readLine("Reason for visit: ");
            LocalDateTime preferredTime = date.atTime(time);

            // SD_UC01a: requestAppointment
            List<AvailabilitySlot> slots = appointmentController.requestAppointment(patientId, professionalId, preferredTime, reason);

            if (slots.isEmpty()) {
                showError("No available appointments on " + date + " at or after " + time + ".");
                List<AvailabilitySlot> alternatives = appointmentController.requestAlternatives(professionalId, preferredTime);

                if (alternatives.isEmpty()) {
                    System.out.println("This professional has no later availability. No appointment was made.");
                    return;
                }
                System.out.println("Next available slots with this professional:");
                showAvailableSlots(alternatives);
            } else {
                showAvailableSlots(slots);
            }

            String slotText = readLine("Slot id to book (blank to cancel): ");
            if (slotText.isEmpty()) {
                System.out.println("Booking cancelled. No appointment was made.");
                return;
            }
            int slotId = parseInt(slotText);

            // SD_UC01b: selectSlot
            if (!appointmentController.selectSlot(slotId)) {
                showError("Slot " + slotId + " is already booked. No appointment was made.");
                return;
            }

            // SD_UC01c: confirmAppointment (availability is checked again here)
            Integer referralId = readOptionalInt("Referral id (blank for none): ");
            int appointmentId = appointmentController.confirmAppointment(patientId, professionalId, slotId, reason, referralId);
            showAppointmentConfirmation(appointmentController.getAppointment(appointmentId));

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " No appointment was made.");
        }
    }

    // Search Availability (included in UC-01). Uses the same SearchCriteria rule as booking.
    private static void searchAvailability() {
        try {
            List<MedicalProfessional> professionals = availabilityController.listProfessionals();
            if (professionals.isEmpty()) {
                showError("There are no professionals yet. Import availability from CSV (option 4) first.");
                return;
            }

            showProfessionals(professionals);
            Integer professionalId = readOptionalInt("Professional id (blank for all): ");
            String specialty = readLine("Specialty (blank for any): ");
            LocalDate from = readOptionalDate("From date (YYYY-MM-DD, blank for any): ");
            LocalDate to = readOptionalDate("To date (YYYY-MM-DD, blank for same as from date): ");
            if (to == null) {
                to = from;
            }

            SearchCriteria criteria = new SearchCriteria(professionalId, specialty, from, to, null, null);
            List<AvailabilitySlot> slots = availabilityController.searchAvailability(criteria);

            if (slots.isEmpty()) {
                System.out.println("No available slots match your search.");
            } else {
                showAvailableSlots(slots);
            }

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    // Making Availability: recurring slots for one professional over a date range.
    // Each start-end range is split into 30-minute slots (MedicalProfessional.SLOT_MINUTES).
    private static void createRecurringAvailability() {
        try {
            List<MedicalProfessional> professionals = availabilityController.listProfessionals();
            if (professionals.isEmpty()) {
                showError("There are no professionals yet. Import availability from CSV (option 4) first.");
                return;
            }

            showProfessionals(professionals);
            int professionalId = readInt("Professional id: ");
            if (!professionalExists(professionals, professionalId)) {
                throw new IllegalArgumentException("No professional with id " + professionalId + ".");
            }

            LocalDate startDate = readDate("Start date (YYYY-MM-DD): ");
            LocalDate endDate = readDate("End date (YYYY-MM-DD): ");
            if (endDate.isBefore(startDate)) {
                throw new IllegalArgumentException("End date " + endDate + " is before start date " + startDate + ".");
            }

            RecurrencePattern pattern = readPattern();
            LocalTime startTime = readTime("Start time (HH:MM): ");
            LocalTime endTime = readTime("End time (HH:MM): ");

            int created = availabilityController.makeAvailability(professionalId, startDate, endDate, pattern, startTime, endTime);
            System.out.println("Created " + created + " slots of " + MedicalProfessional.SLOT_MINUTES + " minutes. Use option 2 to see them.");

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " No availability was created.");
        }
    }

    private static void importCsv() {
        try {
            String path = readLine("CSV file path: ");
            int added = availabilityController.importFrom(path);
            System.out.println("Imported " + added + " new availability slot(s). Slots that were already loaded are skipped.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + "\nNothing was imported.");
        }
    }

    private static void exportCsv() {
        try {
            String path = readLine("Destination file path: ");
            if (!path.isEmpty() && Files.isRegularFile(Path.of(path))) {
                String answer = readLine("'" + path + "' already exists. Overwrite? (y/n): ");
                if (!answer.equalsIgnoreCase("y")) {
                    System.out.println("Export cancelled. Nothing was written.");
                    return;
                }
            }

            int count = availabilityController.exportToCSV(path);
            if (count == 0) {
                System.out.println("No availability is loaded. Wrote " + path + " with only the header row.");
            } else {
                System.out.println("Exported " + count + " slot(s) to " + path + ". Booked slots are marked BOOKED.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + "\nNothing was exported.");
        }
    }

      private static void createReferral() {
        try {
            List<MedicalProfessional> professionals = appointmentController.listProfessionals();
            if (professionals.isEmpty()) {
                showError("There are no professionals yet. Import availability from CSV (option 4) first.");
                return;
            }

            showProfessionals(professionals);
            referralController.setCurrentProfessional(readInt("Referring professional id: "));
            int patientId = identifyPatient();

            System.out.println("Request a specialty, a specific professional, or both (at least one).");
            System.out.println("Specialties:");
            for (Specialty s : referralController.listSpecialties()) {
                System.out.println("  [" + s.getSpecialtyId() + "] " + s.getName());
            }
            Integer specialtyId = readOptionalInt("Requested specialty id (blank for none): ");
            Integer requestedProfessionalId = readOptionalInt("Requested professional id (blank for none): ");
            String clinicalReason = readLine("Clinical reason: ");
            String priority = readLine("Priority " + ReferralController.PRIORITIES + ": ");
            String details = readLine("Details (optional): ");

            int referralId = referralController.createReferral(patientId,
                    specialtyId == null ? 0 : specialtyId,
                    requestedProfessionalId == null ? 0 : requestedProfessionalId,
                    clinicalReason, priority, details);
            showReferralConfirmation(referralId);

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " No referral was created.");
        }
    }

    private static void exportCalendar() {
        try {
            ExportCriteria criteria = requestExportCriteria();

            String path = readLine("Destination file path (.ics): ");
            if (!path.isEmpty() && Files.isRegularFile(Path.of(path))) {
                String answer = readLine("'" + path + "' already exists. Overwrite? (y/n): ");
                if (!answer.equalsIgnoreCase("y")) {
                    System.out.println("Export cancelled. Nothing was written.");
                    return;
                }
            }

            int count = calendarExportController.exportAppointments(criteria, path);
            showExportConfirmation(path, count);

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " Nothing was exported.");
        }
    }


    // Cancels an appointment, then offers the freed slot to the waitlist by phone,
    // best priority first, until someone accepts or nobody is left.
    private static void cancelAppointment() {
        try {
            int appointmentId = chooseAppointment();
            String answer = readLine("Cancel appointment " + appointmentId + "? (y/n): ");
            if (!answer.equalsIgnoreCase("y")) {
                System.out.println("Nothing was cancelled.");
                return;
            }

            Appointment cancelled = appointmentController.getAppointment(appointmentId);
            List<WaitlistEntry> eligible = appointmentController.cancelAppointment(appointmentId);
            showCancellationConfirmation(appointmentId);

            if (eligible.isEmpty()) {
                System.out.println("No waitlisted patients match the freed slot. It is available again.");
                return;
            }
            showEligibleWaitlistedPatients(eligible);
            offerSlot(cancelled.getSlot().getSlotId(), eligible.get(0));

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage());
        }
    }

    // Phone offer loop: record each answer and move on to the next candidate after a decline.
    private static void offerSlot(int slotId, WaitlistEntry candidate) {
        while (candidate != null) {
            showNextEligiblePatient(candidate);
            String answer = readLine("Did the patient accept the slot? (y/n, blank to stop offering): ");
            if (answer.isEmpty()) {
                System.out.println("Stopped offering. The slot is available again.");
                return;
            }

            if (answer.equalsIgnoreCase("y")) {
                OfferResult result = waitlistController.recordOfferResponse(candidate.getEntryId(), slotId, true, false);
                showAppointmentConfirmation(appointmentController.getAppointment(result.getAppointmentId()));
                return;
            }

            boolean remove = readLine("Remove the patient from the waitlist? (y/n): ").equalsIgnoreCase("y");
            OfferResult result = waitlistController.recordOfferResponse(candidate.getEntryId(), slotId, false, remove);
            candidate = result.getNextCandidate();
        }
        System.out.println("No more eligible patients. The slot is available again.");
    }

    // Closes a confirmed appointment. Fees, insurance and other details go in the free-text notes.
    private static void closeAppointment() {
        try {
            int appointmentId = chooseAppointment();
            String notes = readLine("Additional notes (optional): ");
            appointmentController.closeAppointment(appointmentId, notes);
            showAppointmentClosed(appointmentId);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " The appointment was not closed.");
        }
    }

    private static void recordConsultation() {
        try {
            List<MedicalProfessional> professionals = appointmentController.listProfessionals();
            if (professionals.isEmpty()) {
                showError("There are no professionals yet. Import availability from CSV (option 4) first.");
                return;
            }

            showProfessionals(professionals);
            consultationController.setCurrentProfessional(readInt("Your professional id: "));
            int appointmentId = chooseAppointment();
            String observations = readLine("Observations: ");
            String diagnosis = readLine("Diagnosis: ");
            String treatments = readLine("Treatments: ");
            String followUp = readLine("Follow-up (optional): ");

            int consultationId = consultationController.recordConsultation(appointmentId, observations, diagnosis, treatments, followUp);
            showSavedConfirmation(consultationId);

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " No consultation was saved.");
        }
    }

    // The patient waits for a professional, a specialty and/or a date range.
    private static void addToWaitlist() {
        try {
            int patientId = identifyPatient();

            System.out.println("Wait for a professional, a specialty, a date range, or a mix (at least one).");
            showProfessionals(waitlistController.listProfessionals());
            Integer professionalId = readOptionalInt("Professional id (blank for any): ");
            System.out.println("Specialties:");
            for (Specialty s : waitlistController.listSpecialties()) {
                System.out.println("  [" + s.getSpecialtyId() + "] " + s.getName());
            }
            Integer specialtyId = readOptionalInt("Specialty id (blank for any): ");
            LocalDate from = readOptionalDate("From date (YYYY-MM-DD, blank for any): ");
            LocalDate to = readOptionalDate("To date (YYYY-MM-DD, blank for any): ");

            int entryId = waitlistController.addToWaitlist(patientId,
                    professionalId == null ? 0 : professionalId,
                    specialtyId == null ? 0 : specialtyId,
                    from, to);
            showWaitlistConfirmation(entryId);

        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " The patient was not added to the waitlist.");
        }
    }

    private static void changeWaitlistPriority() {
        try {
            if (!showWaitlist()) {
                return;
            }
            int entryId = readInt("Entry id: ");
            int newPriority = readInt("New priority (1 = highest): ");
            waitlistController.changeWaitlistPriority(entryId, newPriority);
            showUpdatedWaitlist(entryId, newPriority);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showError(e.getMessage() + " The priority was not changed.");
        }
    }

    // ==================== Helper methods ====================

    // Opens data/clinic.db and creates the tables the first time.
    private static Connection openDatabase() {
        DatabaseConnection database = DatabaseConnection.getInstance();
        database.initSchema();
        return database.getConnection();
    }

    // Finds a patient, lists their appointments, and returns the chosen appointment id.
    private static int chooseAppointment() {
        String query = readLine("Search patient by name, phone or RAMQ: ");
        List<Patient> matches = appointmentController.findPatients(query);
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("No patient matches '" + query + "'.");
        }
        for (Patient p : matches) {
            System.out.println("  [" + p.getPatientId() + "] " + p.getFirstName() + " " + p.getLastName() + "  phone " + p.getPhone());
        }
        int patientId = readInt("Patient id: ");

        List<Appointment> appointments = appointmentController.getAppointmentsFor(patientId);
        if (appointments.isEmpty()) {
            throw new IllegalArgumentException("This patient has no appointments.");
        }
        System.out.println("Appointments:");
        for (Appointment a : appointments) {
            MedicalProfessional mp = a.getProfessional();
            System.out.println("  [" + a.getAppointmentId() + "] " + a.getStartTime().toLocalDate() + " "
                    + a.getStartTime().toLocalTime() + "-" + a.getEndTime().toLocalTime()
                    + " with " + mp.getTitle() + " " + mp.getFirstName() + " " + mp.getLastName() + "  " + a.getStatus());
        }
        return readInt("Appointment id: ");
    }

    // Prints the entries still on the waitlist. Returns false if there are none.
    private static boolean showWaitlist() {
        boolean any = false;
        System.out.println("Waitlist:");
        for (WaitlistEntry e : waitlistController.listWaitlist()) {
            if (e.getStatus() == WaitlistStatus.WAITING || e.getStatus() == WaitlistStatus.OFFERED) {
                System.out.println("  " + describe(e));
                any = true;
            }
        }
        if (!any) {
            System.out.println("  (empty)");
        }
        return any;
    }

    // One line per entry: id, priority, patient, phone, and what they are waiting for.
    private static String describe(WaitlistEntry e) {
        String wants = "";
        if (e.getProfessional() != null) {
            wants += " " + e.getProfessional().getTitle() + " " + e.getProfessional().getLastName();
        }
        if (e.getSpecialty() != null) {
            wants += " " + e.getSpecialty().getName();
        }
        if (e.getStartDate() != null || e.getEndDate() != null) {
            wants += " from " + (e.getStartDate() == null ? "any" : e.getStartDate())
                    + " to " + (e.getEndDate() == null ? "any" : e.getEndDate());
        }
        return "[" + e.getEntryId() + "] priority " + e.getPriority() + "  "
                + e.getPatient().getFirstName() + " " + e.getPatient().getLastName()
                + "  phone " + e.getPatient().getPhone() + "  waiting for:" + wants;
    }

    // Finds an existing patient by name, phone or RAMQ, or registers a new one. Returns the patient id.
    private static int identifyPatient() {
        String query = readLine("Search patient by name, phone or RAMQ (blank to register a new patient): ");

        if (!query.isEmpty()) {
            List<Patient> matches = appointmentController.findPatients(query);

            if (matches.isEmpty()) {
                System.out.println("No patient matches '" + query + "'.");
            } else {
                for (Patient p : matches) {
                    String ramq = "-";
                    if (p.getRamqNumber() != null) {
                        ramq = p.getRamqNumber();
                    }
                    System.out.println("  [" + p.getPatientId() + "] " + p.getFirstName() + " " + p.getLastName()
                            + "  phone " + p.getPhone() + "  RAMQ " + ramq);
                }
                String idText = readLine("Patient id (blank to register a new patient): ");
                if (!idText.isEmpty()) {
                    return parseInt(idText);
                }
            }
        }

        System.out.println("Register a new patient:");
        String first = readLine("  First name: ");
        String last = readLine("  Last name: ");
        String phone = readLine("  Phone: ");
        String ramq = readLine("  RAMQ number (optional): ");
        int id = appointmentController.registerPatient(first, last, phone, ramq);
        System.out.println("Patient registered with id " + id + ".");
        return id;
    }

    private static void showProfessionals(List<MedicalProfessional> professionals) {
        System.out.println("Professionals:");
        for (MedicalProfessional mp : professionals) {
            System.out.println("  [" + mp.getProfessionalId() + "] " + mp.getTitle() + " " + mp.getFirstName() + " "
                    + mp.getLastName() + " (" + mp.getSpecialty().getName() + ")");
        }
    }

    // Shows each slot with its professional and specialty. Used by both search and booking.
    private static void showAvailableSlots(List<AvailabilitySlot> slots) {
        System.out.println("Available slots (" + slots.size() + "):");
        for (AvailabilitySlot s : slots) {
            MedicalProfessional mp = s.getProfessional();
            System.out.println("  [" + s.getSlotId() + "] " + mp.getTitle() + " " + mp.getFirstName() + " " + mp.getLastName()
                    + " (" + mp.getSpecialty().getName() + ")  " + s.getDate() + "  " + s.getStartTime() + "-" + s.getEndTime());
        }
    }

    private static void showAppointmentConfirmation(Appointment a) {
        MedicalProfessional mp = a.getProfessional();
        AvailabilitySlot s = a.getSlot();
        System.out.println("Appointment " + a.getAppointmentId() + " " + a.getStatus() + ": "
                + a.getPatient().getFirstName() + " " + a.getPatient().getLastName()
                + " with " + mp.getTitle() + " " + mp.getFirstName() + " " + mp.getLastName()
                + " on " + s.getDate() + " " + s.getStartTime() + "-" + s.getEndTime()
                + " (" + a.getReason() + ")"
                                + (a.getReferral() == null ? "" : " [referral " + a.getReferral().getReferralId()
                        + ": " + a.getReferral().getClinicalReason() + "]"));
    }

    private static void showError(String message) {
        System.out.println("Error: " + message);
    }

    // Input helpers. Each one throws IllegalArgumentException with a clear message on bad input.

    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (!input.hasNextLine()) {
            throw new IllegalStateException("Input ended.");
        }
        return input.nextLine().trim();
    }

    private static boolean professionalExists(List<MedicalProfessional> professionals, int professionalId) {
        for (MedicalProfessional mp : professionals) {
            if (mp.getProfessionalId() == professionalId) {
                return true;
            }
        }
        return false;
    }

    // Asks for WEEKLY (with days), MONTHLY (with a day of the month) or DAILY.
    private static RecurrencePattern readPattern() {
        String type = readLine("Repeat (WEEKLY, MONTHLY or DAILY): ").toUpperCase();
        switch (type) {
            case "WEEKLY":
                return RecurrencePattern.weekly(readDays("Days of the week (e.g. MON or MON,WED,FRI): "));
            case "MONTHLY":
                return RecurrencePattern.monthly(readInt("Day of the month (1-31): "));
            case "DAILY":
                return RecurrencePattern.daily();
            default:
                throw new IllegalArgumentException("Repeat must be WEEKLY, MONTHLY or DAILY.");
        }
    }

    // Reads a comma-separated list like MON,WED or Monday,Wednesday.
    private static Set<DayOfWeek> readDays(String prompt) {
        String text = readLine(prompt);
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);

        for (String part : text.split(",")) {
            String name = part.trim().toUpperCase();
            if (name.isEmpty()) {
                continue;
            }
            DayOfWeek match = null;
            for (DayOfWeek d : DayOfWeek.values()) {
                if (name.length() >= 3 && d.name().startsWith(name)) {
                    match = d;
                }
            }
            if (match == null) {
                throw new IllegalArgumentException("'" + part.trim() + "' is not a day. Use MON, TUE, WED, THU, FRI, SAT or SUN.");
            }
            days.add(match);
        }
        return days;
    }

    private static int readInt(String prompt) {
        return parseInt(readLine(prompt));
    }

    private static int parseInt(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + text + "' is not a whole number.");
        }
    }

    // Returns null if the user leaves it blank.
    private static Integer readOptionalInt(String prompt) {
        String text = readLine(prompt);
        if (text.isEmpty()) {
            return null;
        }
        return parseInt(text);
    }

    // Returns null if the user leaves it blank.
    private static LocalDate readOptionalDate(String prompt) {
        String text = readLine(prompt);
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("'" + text + "' is not a valid date. Use YYYY-MM-DD.");
        }
    }

    private static LocalDate readDate(String prompt) {
        LocalDate date = readOptionalDate(prompt);
        if (date == null) {
            throw new IllegalArgumentException("A date is required.");
        }
        return date;
    }

    private static LocalTime readTime(String prompt) {
        String text = readLine(prompt);
        if (text.length() == 4) {
            text = "0" + text; // accept 9:00 as 09:00
        }
        try {
            return LocalTime.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("'" + text + "' is not a valid time. Use HH:MM (24-hour).");
        }
    }

        private static void showReferralConfirmation(int referralId) {
        System.out.println("Referral " + referralId + " created.");
    }

    private static ExportCriteria requestExportCriteria() {
        String choice = readLine("Export appointments by: 1) professional  2) patient  3) referral type: ");
        ExportType type;
        int professionalId = 0;
        int patientId = 0;
        String referralType = null;

        switch (choice) {
            case "1":
                List<MedicalProfessional> professionals = calendarExportController.listProfessionals();
                if (professionals.isEmpty()) {
                    throw new IllegalStateException("There are no professionals yet. Import availability from CSV (option 4) first.");
                }
                showProfessionals(professionals);
                professionalId = readInt("Professional id: ");
                type = ExportType.PROFESSIONAL;
                break;
            case "2":
                String query = readLine("Search patient by name, phone or RAMQ: ");
                List<Patient> matches = calendarExportController.findPatients(query);
                if (matches.isEmpty()) {
                    throw new IllegalArgumentException("No patient matches '" + query + "'.");
                }
                for (Patient p : matches) {
                    System.out.println("  [" + p.getPatientId() + "] " + p.getFirstName() + " " + p.getLastName() + "  phone " + p.getPhone());
                }
                patientId = readInt("Patient id: ");
                type = ExportType.PATIENT;
                break;
            case "3":
                referralType = readLine("Referral type " + calendarExportController.listReferralTypes() + ": ").toUpperCase();
                type = ExportType.REFERRAL_TYPE;
                break;
            default:
                throw new IllegalArgumentException("Choose 1, 2 or 3.");
        }

        LocalDate from = readOptionalDate("From date (YYYY-MM-DD, blank for today): ");
        return new ExportCriteria(type, professionalId, patientId, referralType, from);
    }

        private static void showExportConfirmation(String filePath, int count) {
        System.out.println("Exported " + count + " appointment(s) to " + filePath + ".");
    }

    private static void showCancellationConfirmation(int appointmentId) {
        System.out.println("Appointment " + appointmentId + " cancelled. Its slot is free.");
    }

    private static void showEligibleWaitlistedPatients(List<WaitlistEntry> eligiblePatients) {
        System.out.println("Eligible waitlisted patients (" + eligiblePatients.size() + "), best priority first:");
        for (WaitlistEntry e : eligiblePatients) {
            System.out.println("  " + describe(e));
        }
    }

    private static void showNextEligiblePatient(WaitlistEntry candidate) {
        System.out.println("Call this patient and offer the slot:");
        System.out.println("  " + describe(candidate));
    }

    private static void showAppointmentClosed(int appointmentId) {
        System.out.println("Appointment " + appointmentId + " closed.");
    }

    private static void showSavedConfirmation(int consultationId) {
        System.out.println("Consultation " + consultationId + " saved to the patient's clinical record.");
    }

    private static void showWaitlistConfirmation(int waitlistEntryId) {
        System.out.println("Added to the waitlist as entry " + waitlistEntryId + ".");
    }

    private static void showUpdatedWaitlist(int entryId, int newPriority) {
        System.out.println("Entry " + entryId + " now has priority " + newPriority + ".");
        showWaitlist();
    }

    
}
