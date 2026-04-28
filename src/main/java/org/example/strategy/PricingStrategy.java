package org.example.strategy;

import org.example.model.Ticket;

/**
 * Strategy interface for fee calculation.
 * Implement this to support different pricing models
 * (hourly, flat, weekend rates, surge pricing, etc.)
 */
public interface PricingStrategy {

    /**
     * Calculates the total parking fee for the given ticket.
     *
     * @param ticket the active ticket (vehicle, spot, entry time, duration)
     * @return fee in the system's base currency unit (e.g. INR, USD)
     */
    double calculateFee(Ticket ticket);

    /**
     * Human-readable description of this pricing model (for receipts/display).
     */
    String getDescription();
}