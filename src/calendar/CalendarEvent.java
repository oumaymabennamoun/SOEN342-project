package calendar;

import java.time.LocalDateTime;

public class CalendarEvent {

    private final String uid;
    private final String summary;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final String location;
    private final String description;

    public CalendarEvent(String uid, String summary, LocalDateTime startTime, LocalDateTime endTime, String location, String description) {
        this.uid = uid;
        this.summary = summary;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
        this.description = description;
    }

    public String getUid() { return uid; }
    public String getSummary() { return summary; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public String getLocation() { return location; }
    public String getDescription() { return description; }
}