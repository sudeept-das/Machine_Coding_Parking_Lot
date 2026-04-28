package org.example.enums;

/**
 * Represents the physical type/category of a parking spot.
 * Determines which vehicle types are eligible to park in a given spot.
 */
public enum SpotType {
    MOTORCYCLE_SPOT("Motorcycle Spot"),
    COMPACT("Compact"),
    LARGE("Large"),
    HANDICAPPED("Handicapped");

    private final String displayName;

    SpotType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() { return displayName; }
}

