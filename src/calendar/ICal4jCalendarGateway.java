package calendar;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.ZoneId;
import java.util.List;

import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.DateTime;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.CalScale;
import net.fortuna.ical4j.model.property.Description;
import net.fortuna.ical4j.model.property.Location;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.Version;
import net.fortuna.ical4j.validate.ValidationException;

//only mention of ICal4j 
public class ICal4jCalendarGateway implements CalendarExportGateway {

    @Override
    public int export(List<CalendarEvent> events, String filePath) {
        Calendar calendar = new Calendar();
        calendar.getProperties().add(new ProdId("-//SOEN342 Clinic//Appointment Export//EN"));
        calendar.getProperties().add(Version.VERSION_2_0);
        calendar.getProperties().add(CalScale.GREGORIAN);

        for (CalendarEvent event : events) {
            calendar.getComponents().add(toVEvent(event));
        }

        try (OutputStream out = new FileOutputStream(filePath)) {
            new CalendarOutputter().output(calendar, out);
        } catch (IOException | ValidationException e) {
            throw new IllegalStateException("File cannot be written: " + e.getMessage());
        }
        return events.size();
    }

    private VEvent toVEvent(CalendarEvent event) {
        DateTime start = toDateTime(event.getStartTime());
        DateTime end = toDateTime(event.getEndTime());

        VEvent vevent = new VEvent(start, end, event.getSummary());
        vevent.getProperties().add(new Uid(event.getUid()));
        if (event.getLocation() != null && !event.getLocation().isBlank()) {
            vevent.getProperties().add(new Location(event.getLocation()));
        }
        if (event.getDescription() != null && !event.getDescription().isBlank()) {
            vevent.getProperties().add(new Description(event.getDescription()));
        }
        return vevent;
    }

    private DateTime toDateTime(java.time.LocalDateTime local) {
        long millis = local.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        DateTime dateTime = new DateTime(millis);
        dateTime.setUtc(true);
        return dateTime;
    }
}