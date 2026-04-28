package org.example.configuration;

import org.example.enums.ParkingLotType;

/**
 * Holds all tunable configuration values for the parking lot.
 * In production these would be loaded from application.properties / environment variables.
 */
public class ParkingLotConfig {

    private final String lotName;
    private final String address;
    private final int totalFloors;

    private final ParkingLotType lotType;

    // Per-floor spot counts
    private final int motorcycleSpotsPerFloor;
    private final int compactSpotsPerFloor;
    private final int largeSpotsPerFloor;
    private final int handicappedSpotsPerFloor;

    // Gate counts
    private final int entryGates;
    private final int exitGates;

    private ParkingLotConfig(Builder b) {
        this.lotName                   = b.lotName;
        this.address                   = b.address;
        this.totalFloors               = b.totalFloors;
        this.motorcycleSpotsPerFloor   = b.motorcycleSpotsPerFloor;
        this.compactSpotsPerFloor      = b.compactSpotsPerFloor;
        this.largeSpotsPerFloor        = b.largeSpotsPerFloor;
        this.handicappedSpotsPerFloor  = b.handicappedSpotsPerFloor;
        this.entryGates                = b.entryGates;
        this.exitGates                 = b.exitGates;
        this.lotType = b.lotType;
    }

    public String getLotName()                   { return lotName; }
    public String getAddress()                   { return address; }
    public int getTotalFloors()                  { return totalFloors; }
    public int getMotorcycleSpotsPerFloor()      { return motorcycleSpotsPerFloor; }
    public int getCompactSpotsPerFloor()         { return compactSpotsPerFloor; }
    public int getLargeSpotsPerFloor()           { return largeSpotsPerFloor; }
    public int getHandicappedSpotsPerFloor()     { return handicappedSpotsPerFloor; }
    public int getEntryGates()                   { return entryGates; }
    public int getExitGates()                    { return exitGates; }
    public ParkingLotType getLotType() {
        return lotType;
    }

    public int totalCapacity() {
        return totalFloors * (motorcycleSpotsPerFloor + compactSpotsPerFloor
                + largeSpotsPerFloor + handicappedSpotsPerFloor);
    }

    /** Default config: 3-floor lot, ~130 spots. */
    public static ParkingLotConfig defaultConfig() {
        return new Builder()
                .lotName("Central Parking Complex")
                .address("MG Road, Bangalore - 560001")
                .totalFloors(3)
                .motorcycleSpotsPerFloor(20)
                .compactSpotsPerFloor(20)
                .largeSpotsPerFloor(5)
                .handicappedSpotsPerFloor(3)
                .entryGates(2)
                .exitGates(2)
                .build();
    }

    // ── Builder ──────────────────────────────────────────────────────────────

    public static class Builder {
        private String lotName = "Parking Lot";
        private String address = "";
        private int totalFloors = 1;
        private int motorcycleSpotsPerFloor = 10;
        private int compactSpotsPerFloor = 20;
        private int largeSpotsPerFloor = 5;
        private int handicappedSpotsPerFloor = 2;
        private int entryGates = 1;
        private int exitGates = 1;
        private ParkingLotType lotType = ParkingLotType.STANDARD;

        public Builder lotName(String v)                  { lotName = v; return this; }
        public Builder address(String v)                  { address = v; return this; }
        public Builder totalFloors(int v)                 { totalFloors = v; return this; }
        public Builder motorcycleSpotsPerFloor(int v)     { motorcycleSpotsPerFloor = v; return this; }
        public Builder compactSpotsPerFloor(int v)        { compactSpotsPerFloor = v; return this; }
        public Builder largeSpotsPerFloor(int v)          { largeSpotsPerFloor = v; return this; }
        public Builder handicappedSpotsPerFloor(int v)    { handicappedSpotsPerFloor = v; return this; }
        public Builder entryGates(int v)                  { entryGates = v; return this; }
        public Builder exitGates(int v)                   { exitGates = v; return this; }
        public Builder type(ParkingLotType v)             {lotType = v; return this;}
        public ParkingLotConfig build()                   { return new ParkingLotConfig(this); }
    }
}