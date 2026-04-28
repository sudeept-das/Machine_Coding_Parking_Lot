package org.example.gate;

import org.example.enums.TicketStatus;
import org.example.exception.InvalidTicketException;
import org.example.exception.ParkingLotException;
import org.example.exception.PaymentException;
import org.example.model.Ticket;
import org.example.repository.TicketRepository;
import org.example.service.ParkingEventPublisher;
import org.example.service.SpotAllocationService;

/**
 * Physical exit gate.
 * Validates payment, releases the spot, closes the ticket, and raises the barrier.
 *
 * <p>Exit completion is published asynchronously via {@link ParkingEventPublisher}.
 */
public class ExitGate {

    private final String gateId;
    private final SpotAllocationService spotAllocationService;
    private final TicketRepository       ticketRepository;
    private final ParkingEventPublisher eventPublisher;

    private volatile boolean isOperational = true;

    public ExitGate(String gateId,
                    SpotAllocationService spotAllocationService,
                    TicketRepository ticketRepository,
                    ParkingEventPublisher eventPublisher) {
        this.gateId               = gateId;
        this.spotAllocationService = spotAllocationService;
        this.ticketRepository     = ticketRepository;
        this.eventPublisher       = eventPublisher;
    }

    /**
     * Processes vehicle exit:
     * <ol>
     *   <li>Validates the ticket exists and is paid</li>
     *   <li>Releases the parking spot</li>
     *   <li>Closes the ticket</li>
     *   <li>Publishes an async {@code VEHICLE_EXITED} notification</li>
     * </ol>
     *
     * @param ticketNumber the ticket presented by the driver
     * @return the closed Ticket for receipt printing
     */
    public Ticket processExit(String ticketNumber) {
        if (!isOperational) {
            throw new ParkingLotException("Exit gate " + gateId + " is not operational.");
        }

        Ticket ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new InvalidTicketException(ticketNumber));

        if (ticket.getStatus() == TicketStatus.ACTIVE) {
            throw new PaymentException(
                    "Payment not processed for ticket: " + ticketNumber +
                            ". Please pay at the kiosk before exiting.");
        }

        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new ParkingLotException("Ticket already used for exit: " + ticketNumber);
        }

        spotAllocationService.release(ticket.getAssignedSpot());

        ticket.markClosed(gateId);
        ticketRepository.save(ticket);
        ticketRepository.removeFromActiveIndex(ticket.getVehicle().getLicensePlate());

        eventPublisher.publishVehicleExited(ticket);

        System.out.printf("[EXIT-%s] 🚗 Vehicle departed: %s | Spot %s freed | Fee: ₹%.2f%n",
                gateId, ticket.getVehicle().getLicensePlate(),
                ticket.getAssignedSpot().getSpotId(), ticket.getParkingFee());

        return ticket;
    }

    // ── Admin ────────────────────────────────────────────────────────────────

    public void setOperational(boolean operational) { this.isOperational = operational; }
    public boolean isOperational()                  { return isOperational; }
    public String getGateId()                       { return gateId; }
}
