package org.example.model;

/**
 * Floor identity in the parking structure (level number and label).
 * <p>
 * All {@link ParkingSpot} instances for each level are stored and queried through
 * {@link org.example.repository.ParkingLayoutRepository}.
 */
public final class ParkingFloor {

    private final int floorNumber;
    private final String displayName;

    public ParkingFloor(int floorNumber) {
        this.floorNumber = floorNumber;
        this.displayName = floorNumber == 0 ? "Ground Floor" : "Floor " + floorNumber;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return String.format("ParkingFloor{floor=%d, name='%s'}", floorNumber, displayName);
    }
}
