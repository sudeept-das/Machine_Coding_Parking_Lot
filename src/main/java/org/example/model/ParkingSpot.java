package org.example.model;

import org.example.enums.SpotType;
import org.example.enums.VehicleType;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Represents a single physical parking spot.
 * Thread-safe occupancy: each instance has its own {@link ReentrantLock} so only this spot’s
 * state is serialized (clear for machine-coding / interviews).
 *
 * <p>Spot IDs follow the convention: F{floor}-{type_prefix}{sequence}
 * Example: F1-C001 (Floor 1, Compact spot #1)
 */
public class ParkingSpot {

    private final String spotId;
    private final SpotType spotType;
    private final int floor;
    private final int row;
    private final int column;
    private final Set<VehicleType> compatibleVehicleTypes;

    private volatile boolean isOccupied;
    private volatile Vehicle parkedVehicle;

    private final ReentrantLock lock = new ReentrantLock();

    public ParkingSpot(String spotId, SpotType spotType, int floor, int row, int column) {
        this.spotId    = Objects.requireNonNull(spotId);
        this.spotType  = Objects.requireNonNull(spotType);
        this.floor     = floor;
        this.row       = row;
        this.column    = column;
        this.isOccupied = false;
        this.compatibleVehicleTypes = resolveCompatibleTypes(spotType);
    }

    private static Set<VehicleType> resolveCompatibleTypes(SpotType type) {
        switch (type) {
            case MOTORCYCLE_SPOT:
                return EnumSet.of(VehicleType.MOTORCYCLE);
            case COMPACT:
                return EnumSet.of(VehicleType.MOTORCYCLE, VehicleType.CAR);
            case LARGE:
                return EnumSet.of(VehicleType.MOTORCYCLE, VehicleType.CAR,
                        VehicleType.BUS, VehicleType.TRUCK);
            case HANDICAPPED:
                return EnumSet.of(VehicleType.CAR);
            default:
                return EnumSet.noneOf(VehicleType.class);
        }
    }

    /**
     * Attempts to park the given vehicle in this spot.
     *
     * @return true if successfully parked, false if incompatible or already occupied
     */
    public boolean park(Vehicle vehicle) {
        lock.lock();
        try {
            if (isOccupied || !canFit(vehicle)) return false;
            this.parkedVehicle = vehicle;
            this.isOccupied    = true;
            return true;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Removes the parked vehicle from this spot.
     *
     * @return the vehicle that was removed, or null if already empty
     */
    public Vehicle unpark() {
        lock.lock();
        try {
            if (!isOccupied) return null;
            Vehicle v = this.parkedVehicle;
            this.parkedVehicle = null;
            this.isOccupied    = false;
            return v;
        } finally {
            lock.unlock();
        }
    }

    public boolean canFit(Vehicle vehicle) {
        return compatibleVehicleTypes.contains(vehicle.getVehicleType());
    }

    public boolean isAvailable() { return !isOccupied; }

    public String getSpotId()                          { return spotId; }
    public SpotType getSpotType()                      { return spotType; }
    public int getFloor()                              { return floor; }
    public int getRow()                                { return row; }
    public int getColumn()                             { return column; }
    public boolean isOccupied()                        { return isOccupied; }
    public Vehicle getParkedVehicle()                  { return parkedVehicle; }
    public Set<VehicleType> getCompatibleVehicleTypes(){ return EnumSet.copyOf(compatibleVehicleTypes); }

    @Override
    public String toString() {
        return String.format("ParkingSpot{id='%s', type=%s, floor=%d, occupied=%b}",
                spotId, spotType, floor, isOccupied);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ParkingSpot)) return false;
        return spotId.equals(((ParkingSpot) o).spotId);
    }

    @Override
    public int hashCode() { return Objects.hash(spotId); }
}
