package org.example.service;

import org.example.enums.PaymentMethod;
import org.example.enums.TicketStatus;
import org.example.exception.InvalidTicketException;
import org.example.exception.PaymentException;
import org.example.model.Payment;
import org.example.model.Ticket;
import org.example.repository.PaymentRepository;
import org.example.repository.TicketRepository;
import org.example.strategy.PricingStrategy;

/**
 * Handles fee calculation and payment processing.
 *
 * <p>Uses the injected {@link PricingStrategy} to compute fees,
 * persists the payment record, updates ticket state, and publishes async notifications.
 */
public class PaymentService {

    private final PricingStrategy pricingStrategy;
    private final TicketRepository ticketRepository;
    private final PaymentRepository     paymentRepository;
    private final ParkingEventPublisher eventPublisher;

    public PaymentService(PricingStrategy pricingStrategy,
                          TicketRepository ticketRepository,
                          PaymentRepository paymentRepository,
                          ParkingEventPublisher eventPublisher) {
        this.pricingStrategy   = pricingStrategy;
        this.ticketRepository  = ticketRepository;
        this.paymentRepository = paymentRepository;
        this.eventPublisher    = eventPublisher;
    }

    // ── Public API ───────────────────────────────────────────────────────────

    /**
     * Calculates the fee for the current session without processing payment.
     * Safe to call multiple times (idempotent, does not change ticket state).
     */
    public double calculateFee(String ticketNumber) {
        Ticket ticket = resolveActiveTicket(ticketNumber);
        return pricingStrategy.calculateFee(ticket);
    }

    /**
     * Processes payment for the given ticket.
     *
     * @param ticketNumber  the ticket to pay for
     * @param paymentMethod how the customer is paying
     * @param amountTendered amount tendered by the customer (must cover fee)
     * @return the Payment record (contains change amount if cash)
     * @throws PaymentException if amount is insufficient
     */
    public Payment processPayment(String ticketNumber, PaymentMethod paymentMethod,
                                  double amountTendered) {
        Ticket ticket = resolveActiveTicket(ticketNumber);
        double fee    = pricingStrategy.calculateFee(ticket);

        if (amountTendered < fee) {
            throw new PaymentException(String.format(
                    "Insufficient payment. Required: ₹%.2f, Tendered: ₹%.2f", fee, amountTendered));
        }

        // Mark ticket as paid
        ticket.markPaid(fee, amountTendered, paymentMethod);
        ticketRepository.save(ticket);

        // Persist payment record
        Payment payment = new Payment(ticketNumber, fee, paymentMethod, true);
        paymentRepository.save(payment);

        eventPublisher.publishPaymentProcessed(ticket);

        double change = Math.round((amountTendered - fee) * 100.0) / 100.0;
        System.out.printf("[PAYMENT] ✅ Paid ₹%.2f via %s | Change: ₹%.2f | Txn: %s%n",
                fee, paymentMethod, change, payment.getTransactionId());
        return payment;
    }

    /**
     * Generates a fee estimate receipt string (for display kiosks).
     */
    public String generateFeeEstimate(String ticketNumber) {
        Ticket ticket = resolveActiveTicket(ticketNumber);
        double fee    = pricingStrategy.calculateFee(ticket);
        return String.format(
                "═══════════════════════════════════\n" +
                        "  PARKING FEE ESTIMATE\n" +
                        "  Ticket  : %s\n" +
                        "  Vehicle : %s (%s)\n" +
                        "  Spot    : %s\n" +
                        "  Duration: %d min\n" +
                        "  FEE DUE : ₹%.2f\n" +
                        "  Pricing : %s\n" +
                        "═══════════════════════════════════",
                ticket.getTicketNumber(),
                ticket.getVehicle().getLicensePlate(),
                ticket.getVehicle().getVehicleType().getDisplayName(),
                ticket.getAssignedSpot().getSpotId(),
                ticket.getParkingDurationMinutes(),
                fee,
                pricingStrategy.getDescription()
        );
    }

    public double getTotalRevenue() {
        return paymentRepository.totalRevenue();
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private Ticket resolveActiveTicket(String ticketNumber) {
        Ticket ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new InvalidTicketException(ticketNumber));
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new PaymentException("Ticket already closed: " + ticketNumber);
        }
        return ticket;
    }
}
