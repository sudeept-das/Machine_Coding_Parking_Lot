package org.example.service;

import org.example.model.ParkingEvent;
import org.example.model.Ticket;
import org.example.repository.ParkingEventStore;

/**
 * Bridges domain actions to the async notification pipeline: every park / exit / payment /
 * lot-full signal is recorded as a {@link ParkingEvent} and delivered via
 * {@link NotificationService#notifyAsync}.
 */
public class ParkingEventPublisher {

    private final ParkingEventStore eventStore;
    private final NotificationService notificationService;

    public ParkingEventPublisher(ParkingEventStore eventStore,
                                 NotificationService notificationService) {
        this.eventStore = eventStore;
        this.notificationService = notificationService;
    }

    public void publishVehicleParked(Ticket ticket) {
        ParkingEvent e = new ParkingEvent(ParkingEvent.EventType.VEHICLE_PARKED, ticket);
        notificationService.notifyAsync(e, eventStore);
    }

    public void publishVehicleExited(Ticket ticket) {
        ParkingEvent e = new ParkingEvent(ParkingEvent.EventType.VEHICLE_EXITED, ticket);
        notificationService.notifyAsync(e, eventStore);
    }

    public void publishPaymentProcessed(Ticket ticket) {
        ParkingEvent e = new ParkingEvent(ParkingEvent.EventType.PAYMENT_PROCESSED, ticket);
        notificationService.notifyAsync(e, eventStore);
    }

    public void publishLotFull(String vehicleTypeDisplayName) {
        ParkingEvent e = new ParkingEvent(vehicleTypeDisplayName);
        notificationService.notifyAsync(e, eventStore);
    }
}
