package org.example.gate;

import org.example.exception.ParkingFullException;
import org.example.exception.ParkingLotException;
import org.example.model.ParkingSpot;
import org.example.model.Ticket;
import org.example.model.Vehicle;
import org.example.repository.TicketRepository;
import org.example.service.ParkingEventPublisher;
import org.example.service.SpotAllocationService;

/**
 * Physical entry gate.
 * Validates the vehicle, allocates a spot, issues a ticket, and raises the barrier.
 *
 * <p>Each gate has its own ID so audit trails can trace which gate issued which ticket.
 *
 * <p>Successful entry and lot-full outcomes are published asynchronously via
 * {@link ParkingEventPublisher} (observers receive events on worker threads).
 */
public class EntryGate {

    private final String gateId;
    private final SpotAllocationService spotAllocationService;
    private final TicketRepository ticketRepository;
    private final ParkingEventPublisher eventPublisher;

    private volatile boolean isOperational = true;

    public EntryGate(String gateId,
                     SpotAllocationService spotAllocationService,
                     TicketRepository ticketRepository,
                     ParkingEventPublisher eventPublisher) {
        this.gateId                = gateId;
        this.spotAllocationService = spotAllocationService;
        this.ticketRepository      = ticketRepository;
        this.eventPublisher        = eventPublisher;
    }

    /**
     * Processes vehicle entry:
     * <ol>
     *   <li>Checks gate is operational</li>
     *   <li>Prevents duplicate entry for same license plate</li>
     *   <li>Allocates the nearest compatible spot</li>
     *   <li>Creates and persists a ticket</li>
     *   <li>Publishes an async {@code VEHICLE_PARKED} notification (or {@code LOT_FULL})</li>
     * </ol>
     *
     * @param vehicle the vehicle requesting entry
     * @return the issued Ticket
     */
    public Ticket processEntry(Vehicle vehicle) {
        if (!isOperational) {
            throw new ParkingLotException("Entry gate " + gateId + " is not operational.");
        }

        if (ticketRepository.isVehicleAlreadyParked(vehicle.getLicensePlate())) {
            throw new ParkingLotException(
                    "Vehicle " + vehicle.getLicensePlate() + " is already parked.");
        }

        ParkingSpot spot;
        try {
            spot = spotAllocationService.allocate(vehicle);
        } catch (ParkingFullException e) {
            eventPublisher.publishLotFull(vehicle.getVehicleType().getDisplayName());
            throw e;
        }

        Ticket ticket = new Ticket(vehicle, spot, gateId);
        ticketRepository.save(ticket);

        eventPublisher.publishVehicleParked(ticket);

        System.out.printf("[ENTRY-%s] 🎫 Ticket issued: %s | Vehicle: %s | Spot: %s | Floor: %d%n",
                gateId, ticket.getTicketNumber(),
                vehicle.getLicensePlate(), spot.getSpotId(), spot.getFloor());

        return ticket;
    }

    // ── Admin ────────────────────────────────────────────────────────────────

    public boolean isOperational()                  { return isOperational; }
}
