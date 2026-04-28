package org.example.enums;

/**
 * Represents the type of vehicle attempting to park.
 * Used to determine compatible spot types and applicable pricing tiers.
 */
public enum VehicleType {
    MOTORCYCLE("Motorcycle", 1),
    CAR("Car", 2),
    BUS("Bus", 3),
    TRUCK("Truck", 3);

    private final String displayName;
    private final int sizeRank; // Used for compatibility checks

    VehicleType(String displayName, int sizeRank) {
        this.displayName = displayName;
        this.sizeRank = sizeRank;
    }

    public String getDisplayName() { return displayName; }
    public int getSizeRank() { return sizeRank; }
}
