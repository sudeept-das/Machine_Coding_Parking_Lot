package org.example.service;

import org.example.enums.VehicleType;
import org.example.exception.ParkingFullException;
import org.example.model.ParkingFloor;
import org.example.model.ParkingSpot;
import org.example.model.Vehicle;
import org.example.repository.ParkingLayoutRepository;

import java.util.Optional;

/**
 * Responsible for finding and releasing parking spots across all floors.
 *
 * <p>Allocation strategy: scan floors in order (ground first), take the
 * nearest available compatible spot on the first floor that has one.
 */
public class SpotAllocationService {

    private final ParkingLayoutRepository layout;

    public SpotAllocationService(ParkingLayoutRepository layout) {
        this.layout = layout;
    }

    public ParkingSpot allocate(Vehicle vehicle) {
        for (ParkingFloor floor : layout.getFloors()) {
            int n = floor.getFloorNumber();
            Optional<ParkingSpot> spot = layout.findAvailableSpotOnFloor(n, vehicle.getVehicleType());
            if (spot.isPresent()) {
                ParkingSpot chosen = spot.get();
                boolean parked = chosen.park(vehicle);
                if (parked) return chosen;
            }
        }
        throw new ParkingFullException(vehicle.getVehicleType().getDisplayName());
    }

    public void release(ParkingSpot spot) {
        spot.unpark();
    }

    public long countAvailableSpots(VehicleType vehicleType) {
        Vehicle probe = Vehicle.builder("PROBE-COUNT", vehicleType).build();
        return layout.getFloors().stream()
                .flatMap(f -> layout.getSpotsOnFloor(f.getFloorNumber()).stream())
                .filter(s -> s.isAvailable() && s.canFit(probe))
                .count();
    }
}
