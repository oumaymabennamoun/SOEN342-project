package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ClinicalRecord {

    private static int nextId = 1;

    private final int recordId;
    private final String recordType;
    private String content;
    private final LocalDateTime createdAt;
    private final List<Consultation> consultations = new ArrayList<>(); // 0..*

    public ClinicalRecord(String recordType, String content) {
        this.recordId = nextId++;
        this.recordType = recordType;
        this.content = content;
        this.createdAt = LocalDateTime.now();
    }

    // Used by the mappers to rebuild a saved clinical record from the database.
    public ClinicalRecord(int recordId, String recordType, String content, LocalDateTime createdAt, List<Consultation> consultations) {
        this.recordId = recordId;
        this.recordType = recordType;
        this.content = content;
        this.createdAt = createdAt;
        this.consultations.addAll(consultations);
        nextId = Math.max(nextId, recordId + 1);
    }

    public void addEntry(Consultation consultation) {
        if (consultation == null) {
            throw new IllegalArgumentException("A consultation is required.");
        }
        consultations.add(consultation);
    }

    public int getRecordId() {
        return recordId;
    }

    public String getRecordType() {
        return recordType;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<Consultation> getConsultations() {
        return new ArrayList<>(consultations);
    }
}
