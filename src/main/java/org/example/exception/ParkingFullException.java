package org.example.exception;

/** Thrown when no compatible spot is available for a vehicle. */
public class ParkingFullException extends ParkingLotException {
    public ParkingFullException(String vehicleType) {
        super("Parking lot is full for vehicle type: " + vehicleType);
    }
}
