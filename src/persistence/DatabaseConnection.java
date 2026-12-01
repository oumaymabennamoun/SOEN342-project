package persistence;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Singleton: the whole program shares one SQLite connection.
public class DatabaseConnection {

    private static final String DEFAULT_FILE = "data/clinic.db";

    private static DatabaseConnection instance;

    private final String url;
    private Connection connection;

    private DatabaseConnection(String url) {
        this.url = url;
    }

    public static DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection("jdbc:sqlite:" + DEFAULT_FILE);
        }
        return instance;
    }

    // Opens the connection the first time it is needed.
    public Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                Files.createDirectories(Path.of(DEFAULT_FILE).getParent());
                connection = DriverManager.getConnection(url);
                try (Statement st = connection.createStatement()) {
                    st.execute("PRAGMA foreign_keys = ON");
                }
            }
            return connection;
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Could not open the database " + url + ": " + e.getMessage(), e);
        }
    }

    // Creates the tables from the data model (Iteration3/DataModel) if they do not exist yet.
    public void initSchema() {
        String[] tables = {
            """
            CREATE TABLE IF NOT EXISTS specialty (
                specialty_id      INTEGER PRIMARY KEY,
                name              TEXT    NOT NULL,
                referral_required INTEGER NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS resource (
                resource_id INTEGER PRIMARY KEY,
                name        TEXT NOT NULL,
                type        TEXT NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS medical_professional (
                professional_id INTEGER PRIMARY KEY,
                specialty_id    INTEGER NOT NULL REFERENCES specialty(specialty_id),
                first_name      TEXT    NOT NULL,
                last_name       TEXT    NOT NULL,
                title           TEXT    NOT NULL,
                phone           TEXT    NOT NULL,
                license_number  TEXT    NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS availability_slot (
                slot_id         INTEGER PRIMARY KEY,
                professional_id INTEGER NOT NULL REFERENCES medical_professional(professional_id),
                slot_date       TEXT    NOT NULL,
                start_time      TEXT    NOT NULL,
                end_time        TEXT    NOT NULL,
                status          TEXT    NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS patient (
                patient_id    INTEGER PRIMARY KEY,
                first_name    TEXT NOT NULL,
                last_name     TEXT NOT NULL,
                phone         TEXT NOT NULL,
                date_of_birth TEXT,
                address       TEXT,
                ramq_number   TEXT
            )""",
            """
            CREATE TABLE IF NOT EXISTS insurance (
                insurance_id     INTEGER PRIMARY KEY,
                patient_id       INTEGER NOT NULL REFERENCES patient(patient_id),
                insurance_number TEXT    NOT NULL,
                type             TEXT    NOT NULL,
                provider         TEXT    NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS clinical_record (
                record_id   INTEGER PRIMARY KEY,
                patient_id  INTEGER NOT NULL UNIQUE REFERENCES patient(patient_id),
                record_type TEXT    NOT NULL,
                content     TEXT    NOT NULL,
                created_at  TEXT    NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS referral (
                referral_id               INTEGER PRIMARY KEY,
                patient_id                INTEGER NOT NULL REFERENCES patient(patient_id),
                referrer_id               INTEGER NOT NULL REFERENCES medical_professional(professional_id),
                requested_specialty_id    INTEGER REFERENCES specialty(specialty_id),
                requested_professional_id INTEGER REFERENCES medical_professional(professional_id),
                type                      TEXT    NOT NULL,
                details                   TEXT    NOT NULL,
                clinical_reason           TEXT    NOT NULL,
                priority                  TEXT    NOT NULL,
                status                    TEXT    NOT NULL,
                created_at                TEXT    NOT NULL
            )""",
            """
            CREATE TABLE IF NOT EXISTS appointment (
                appointment_id   INTEGER PRIMARY KEY,
                patient_id       INTEGER NOT NULL REFERENCES patient(patient_id),
                professional_id  INTEGER NOT NULL REFERENCES medical_professional(professional_id),
                slot_id          INTEGER NOT NULL REFERENCES availability_slot(slot_id),
                referral_id      INTEGER REFERENCES referral(referral_id),
                start_time       TEXT    NOT NULL,
                end_time         TEXT    NOT NULL,
                status           TEXT    NOT NULL,
                reason           TEXT    NOT NULL,
                additional_notes TEXT
            )""",
            """
            CREATE TABLE IF NOT EXISTS consultation (
                consultation_id INTEGER PRIMARY KEY,
                record_id       INTEGER NOT NULL REFERENCES clinical_record(record_id),
                professional_id INTEGER NOT NULL REFERENCES medical_professional(professional_id),
                appointment_id  INTEGER REFERENCES appointment(appointment_id),
                date_time       TEXT    NOT NULL,
                observations    TEXT    NOT NULL,
                diagnosis       TEXT    NOT NULL,
                treatments      TEXT    NOT NULL,
                follow_up       TEXT
            )""",
            """
            CREATE TABLE IF NOT EXISTS resource_allocation (
                appointment_id INTEGER NOT NULL REFERENCES appointment(appointment_id),
                resource_id    INTEGER NOT NULL REFERENCES resource(resource_id),
                quantity       INTEGER NOT NULL,
                PRIMARY KEY (appointment_id, resource_id)
            )""",
            """
            CREATE TABLE IF NOT EXISTS waitlist_entry (
                entry_id        INTEGER PRIMARY KEY,
                patient_id      INTEGER NOT NULL REFERENCES patient(patient_id),
                professional_id INTEGER REFERENCES medical_professional(professional_id),
                specialty_id    INTEGER REFERENCES specialty(specialty_id),
                request_date    TEXT    NOT NULL,
                priority        INTEGER NOT NULL,
                status          TEXT    NOT NULL,
                start_date      TEXT,
                end_date        TEXT
            )""",
            """
            CREATE TABLE IF NOT EXISTS waitlist_offer (
                offer_id   INTEGER PRIMARY KEY,
                entry_id   INTEGER NOT NULL REFERENCES waitlist_entry(entry_id),
                slot_id    INTEGER NOT NULL REFERENCES availability_slot(slot_id),
                offer_date TEXT    NOT NULL,
                outcome    TEXT    NOT NULL
            )"""
        };
        try (Statement st = getConnection().createStatement()) {
            for (String sql : tables) {
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not create the database tables: " + e.getMessage(), e);
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not close the database: " + e.getMessage(), e);
        }
    }

    public String getUrl() {
        return url;
    }
}
