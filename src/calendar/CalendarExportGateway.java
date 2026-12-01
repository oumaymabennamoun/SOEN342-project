package calendar;

import java.util.List;

public interface CalendarExportGateway {

    int export(List<CalendarEvent> events, String filePath);
}