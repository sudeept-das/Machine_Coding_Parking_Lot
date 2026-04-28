package org.example.strategy;

import org.example.model.Ticket;

/**
 * Flat-rate pricing: a fixed fee regardless of duration.
 * Useful for event parking, airport lots, etc.
 */
public class FlatRatePricingStrategy implements PricingStrategy {

    private final double motorcycleFlatRate;
    private final double carFlatRate;
    private final double largeVehicleFlatRate;

    public FlatRatePricingStrategy(double motorcycleRate, double carRate, double largeRate) {
        this.motorcycleFlatRate    = motorcycleRate;
        this.carFlatRate           = carRate;
        this.largeVehicleFlatRate  = largeRate;
    }

    @Override
    public double calculateFee(Ticket ticket) {
        switch (ticket.getVehicle().getVehicleType()) {
            case MOTORCYCLE: return motorcycleFlatRate;
            case BUS:
            case TRUCK:      return largeVehicleFlatRate;
            default:         return carFlatRate;
        }
    }

    @Override
    public String getDescription() {
        return String.format("Flat Rate | Motorcycle: ₹%.0f | Car: ₹%.0f | Large: ₹%.0f",
                motorcycleFlatRate, carFlatRate, largeVehicleFlatRate);
    }
}
