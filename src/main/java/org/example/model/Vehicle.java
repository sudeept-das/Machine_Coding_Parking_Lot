package org.example.model;

import org.example.enums.VehicleType;

import java.util.Objects;

/**
 * Immutable domain model representing a vehicle.
 * License plate acts as the natural unique identifier.
 */
public final class Vehicle {

    private final String licensePlate;
    private final VehicleType vehicleType;
    private final String color;
    private final String model;

    private Vehicle(Builder builder) {
        this.licensePlate = Objects.requireNonNull(builder.licensePlate, "License plate must not be null");
        this.vehicleType  = Objects.requireNonNull(builder.vehicleType, "Vehicle type must not be null");
        this.color        = builder.color;
        this.model        = builder.model;
    }

    public String getLicensePlate() { return licensePlate; }
    public VehicleType getVehicleType() { return vehicleType; }
    public String getColor() { return color; }
    public String getModel() { return model; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Vehicle)) return false;
        Vehicle v = (Vehicle) o;
        return licensePlate.equalsIgnoreCase(v.licensePlate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(licensePlate.toUpperCase());
    }

    @Override
    public String toString() {
        return String.format("Vehicle{plate='%s', type=%s, color='%s', model='%s'}",
                licensePlate, vehicleType, color, model);
    }

    // ── Builder ──────────────────────────────────────────────────────────────

    public static Builder builder(String licensePlate, VehicleType vehicleType) {
        return new Builder(licensePlate, vehicleType);
    }

    public static final class Builder {
        private final String licensePlate;
        private final VehicleType vehicleType;
        private String color;
        private String model;

        private Builder(String licensePlate, VehicleType vehicleType) {
            this.licensePlate = licensePlate;
            this.vehicleType  = vehicleType;
        }

        public Builder color(String color)   { this.color = color; return this; }
        public Builder model(String model)   { this.model = model; return this; }
        public Vehicle build()               { return new Vehicle(this); }
    }
}
