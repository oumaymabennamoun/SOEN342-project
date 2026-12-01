package model;

public class ResourceAllocation {

    private final Appointment appointment;
    private final Resource resource;
    private final int quantity;

    public ResourceAllocation(Appointment appointment, Resource resource, int quantity) {
        this.appointment = appointment;
        this.resource = resource;
        this.quantity = quantity;
    }

    public Appointment getAppointment() { return appointment; }
    public Resource getResource() { return resource; }
    public int getQuantity() { return quantity; }
}