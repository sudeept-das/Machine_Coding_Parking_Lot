package org.example.strategy;

import org.example.model.Ticket;

/**
 * Hourly tiered pricing strategy.
 *
 * <p>Rate structure (configurable):
 * <ul>
 *   <li>First 1 hour  → flat entry fee</li>
 *   <li>Hours 2–4     → per-hour rate × hours</li>
 *   <li>Beyond 4 hrs  → daily cap applies</li>
 * </ul>
 *
 * Rates vary by vehicle size category.
 */
public class HourlyPricingStrategy implements PricingStrategy {

    // ── Per-vehicle-size rates (INR) ─────────────────────────────────────────
    private final double motorcycleFirstHourRate;
    private final double motorcyclePerHourRate;
    private final double motorcycleDailyCap;

    private final double carFirstHourRate;
    private final double carPerHourRate;
    private final double carDailyCap;

    private final double largeVehicleFirstHourRate;
    private final double largeVehiclePerHourRate;
    private final double largeVehicleDailyCap;

    /** Default constructor with sensible INR rates. */
    public HourlyPricingStrategy() {
        this(20, 20, 200,   // motorcycle
                40, 40, 400,   // car
                80, 80, 800);  // large (bus/truck)
    }

    public HourlyPricingStrategy(
            double mFirst, double mPerHour, double mDaily,
            double cFirst, double cPerHour, double cDaily,
            double lFirst, double lPerHour, double lDaily) {
        this.motorcycleFirstHourRate   = mFirst;
        this.motorcyclePerHourRate     = mPerHour;
        this.motorcycleDailyCap        = mDaily;
        this.carFirstHourRate          = cFirst;
        this.carPerHourRate            = cPerHour;
        this.carDailyCap               = cDaily;
        this.largeVehicleFirstHourRate = lFirst;
        this.largeVehiclePerHourRate   = lPerHour;
        this.largeVehicleDailyCap      = lDaily;
    }

    @Override
    public double calculateFee(Ticket ticket) {
        long minutes = ticket.getParkingDurationMinutes();
        if (minutes < 0) return 0;

        // Ceiling division: partial hour counts as full hour (minimum = 1 hour charged)
        long hours = Math.max(1L, (long) Math.ceil(minutes / 60.0));

        double firstHourRate, perHourRate, dailyCap;
        switch (ticket.getVehicle().getVehicleType()) {
            case MOTORCYCLE:
                firstHourRate = motorcycleFirstHourRate;
                perHourRate   = motorcyclePerHourRate;
                dailyCap      = motorcycleDailyCap;
                break;
            case BUS:
            case TRUCK:
                firstHourRate = largeVehicleFirstHourRate;
                perHourRate   = largeVehiclePerHourRate;
                dailyCap      = largeVehicleDailyCap;
                break;
            default: // CAR
                firstHourRate = carFirstHourRate;
                perHourRate   = carPerHourRate;
                dailyCap      = carDailyCap;
        }

        // Minimum charge: always at least first-hour flat rate (even for 0-minute stays)
        double fee;
        if (hours <= 1) {
            fee = firstHourRate;
        } else {
            fee = firstHourRate + (hours - 1) * perHourRate;
        }

        // Apply daily cap (per 24-hour period); at minimum 1 day's cap applies
        long days = Math.max(1L, (long) Math.ceil(minutes / (24.0 * 60.0)));
        fee = Math.min(fee, days * dailyCap);

        return Math.round(fee * 100.0) / 100.0; // Round to 2 decimal places
    }

    @Override
    public String getDescription() {
        return String.format(
                "Hourly Pricing | Motorcycle: ₹%.0f/first hr + ₹%.0f/hr (cap ₹%.0f/day) | " +
                        "Car: ₹%.0f/first hr + ₹%.0f/hr (cap ₹%.0f/day) | " +
                        "Large: ₹%.0f/first hr + ₹%.0f/hr (cap ₹%.0f/day)",
                motorcycleFirstHourRate, motorcyclePerHourRate, motorcycleDailyCap,
                carFirstHourRate, carPerHourRate, carDailyCap,
                largeVehicleFirstHourRate, largeVehiclePerHourRate, largeVehicleDailyCap);
    }
}
