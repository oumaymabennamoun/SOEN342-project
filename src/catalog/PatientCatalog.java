package catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import model.Patient;
import model.Referral;
import persistence.PatientMapper;

public class PatientCatalog {

    private final Map<Integer, Patient> patients = new LinkedHashMap<>();
    private final PatientMapper mapper; // null = kept in memory only (nothing is saved)

    public PatientCatalog() {
        this(null);
    }

    // Loads everything already saved in the database.
    public PatientCatalog(PatientMapper mapper) {
        this.mapper = mapper;
        if (mapper != null) {
            for (Patient x : mapper.findAll()) {
                patients.put(x.getPatientId(), x);
            }
        }
    }

    public void add(Patient patient) {
        if (mapper != null) {
            mapper.insert(patient);
        }
        patients.put(patient.getPatientId(), patient);
    }

    // Saves the patient with their referrals and insurances (call after changing them).
    public void save(Patient patient) {
        if (mapper != null) {
            mapper.update(patient);
        }
    }

    // Returns null if no patient has a referral with that id.
    public Referral findReferral(int referralId) {
        for (Patient p : patients.values()) {
            for (Referral r : p.getReferrals()) {
                if (r.getReferralId() == referralId) {
                    return r;
                }
            }
        }
        return null;
    }

    // Returns null if there is no patient with that id.
    public Patient getPatient(int patientId) {
        return patients.get(patientId);
    }

    // Case-insensitive match on full name, phone or RAMQ number.
    public List<Patient> search(String query) {
        String q = "";
        List<Patient> result = new ArrayList<>();

        if (query != null) {
            q = query.trim().toLowerCase();
        }
        
        for (Patient p : patients.values()) {
            
            String firstName = p.getFirstName().toLowerCase();
            String lastName = p.getLastName().toLowerCase();
            String fullName = firstName + " " + lastName;
            String ramq = "";
            
            if (p.getRamqNumber() != null) {
                ramq = p.getRamqNumber().toLowerCase();
            }

            if (fullName.contains(q) || p.getPhone().contains(q) || ramq.contains(q)) {
                result.add(p);
            }
        }

        return result;
    }
}
