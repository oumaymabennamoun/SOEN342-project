package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Patient {

    private static int nextId = 1;

    private final int patientId;
    private final String firstName;
    private final String lastName;
    private final LocalDate dateOfBirth; 
    private final String phone;
    private final String address;        
    private final String ramqNumber;     
    private final List<Referral> referrals=new ArrayList<>();
    private final List<Insurance> insurances = new ArrayList<>(); // 0..*
    private final ClinicalRecord clinicalRecord;                    // 1

    public Patient(String firstName, String lastName, LocalDate dateOfBirth, String phone, String address, String ramqNumber) {
        this.patientId = nextId++;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone;
        this.address = address;
        this.ramqNumber = ramqNumber;
        this.clinicalRecord = new ClinicalRecord("GENERAL", "");
    }

    // Used by the mappers to rebuild a saved patient from the database.
    public Patient(int patientId, String firstName, String lastName, LocalDate dateOfBirth, String phone, String address, String ramqNumber, ClinicalRecord clinicalRecord) {
        this.patientId = patientId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone;
        this.address = address;
        this.ramqNumber = ramqNumber;
        this.clinicalRecord = clinicalRecord;
        nextId = Math.max(nextId, patientId + 1);
    }

    public Referral makeReferral(MedicalProfessional referrer, MedicalProfessional requestedProfessional,Specialty requestedSpecialty, String clinicalReason, String priority, String details) {
        Referral r = new Referral(referrer, requestedProfessional, requestedSpecialty, clinicalReason, priority, details);
        addReferral(r);
        return r;
    }

    public void addReferral(Referral referral) {
        referrals.add(referral);
    }

    public boolean hasValidReferral(Specialty specialty) {
        for (Referral r : referrals) {
            if ("ACTIVE".equals(r.getStatus()) && r.coversSpecialty(specialty)) {
                return true;
            }
        }
        return false;
    }

    public void addInsurance(Insurance insurance) {
        if (insurance == null) {
            throw new IllegalArgumentException("Insurance details are required.");
        }
        insurances.add(insurance);
    }

    public void updateClinicalRecord(Consultation consultation) {
        clinicalRecord.addEntry(consultation);
    }

    public List<Insurance> getInsurances() {
        return new ArrayList<>(insurances);
    }

    public ClinicalRecord getClinicalRecord() {
        return clinicalRecord;
    }

    public List<Referral> getReferrals() {
        return new ArrayList<>(referrals);
    }

    public int getPatientId() {
        return patientId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public String getRamqNumber() {
        return ramqNumber;
    }
}
