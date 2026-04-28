package org.example.observer;

import org.example.model.Ticket;

/**
 * Observer interface for parking lot events.
 * Implement to receive notifications on entry, exit, and payment.
 *
 * <p>Typical implementations: DisplayBoard, Logger, AlertSystem, Analytics.
 */
public interface ParkingEventObserver {

    /** Called when a vehicle successfully parks and a ticket is issued. */
    void onVehicleParked(Ticket ticket);

    /** Called when a vehicle exits the parking lot. */
    void onVehicleExited(Ticket ticket);

    /** Called when a fee payment is processed. */
    void onPaymentProcessed(Ticket ticket);

    /** Called when parking lot reaches capacity for a vehicle type. */
    void onLotFull(String vehicleType);
}
