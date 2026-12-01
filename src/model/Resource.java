package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Resource {

    private static int nextId = 1;

    private final int resourceId;
    private final String name;
    private final ResourceType type;
    private final List<ResourceAllocation> allocations = new ArrayList<>();

    public Resource(String name, ResourceType type) {
        this.resourceId = nextId++;
        this.name = name;
        this.type = type;
    }

    // Used by the mappers to rebuild a saved resource from the database.
    public Resource(int resourceId, String name, ResourceType type) {
        this.resourceId = resourceId;
        this.name = name;
        this.type = type;
        nextId = Math.max(nextId, resourceId + 1);
    }

    public boolean isAvailable(LocalDateTime start, LocalDateTime end) {
        for (ResourceAllocation al : allocations) {
            Appointment a = al.getAppointment();
            if (a.getStatus() != AppointmentStatus.CANCELLED
                    && start.isBefore(a.getEndTime())
                    && a.getStartTime().isBefore(end)) {
                return false;
            }
        }
        return true;
    }

    void addAllocation(ResourceAllocation allocation) {
        allocations.add(allocation);
    }

    public int getResourceId() { return resourceId; }
    public String getName() { return name; }
    public ResourceType getType() { return type; }
}