package org.example.repository;

import org.example.enums.TicketStatus;
import org.example.model.Ticket;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory store for all parking tickets.
 * In production this would be backed by a DB (Redis + RDBMS).
 *
 * <p>Secondary index on license plate for O(1) "is vehicle already parked?" checks.
 */
public class TicketRepository {

    /** Primary store: ticketNumber → Ticket */
    private final Map<String, Ticket> ticketStore = new ConcurrentHashMap<>();

    /** Secondary index: licensePlate (upper) → active ticketNumber */
    private final Map<String, String> activePlateIndex = new ConcurrentHashMap<>();

    // ── Write Operations ─────────────────────────────────────────────────────

    public void save(Ticket ticket) {
        ticketStore.put(ticket.getTicketNumber(), ticket);
        if (ticket.getStatus() == TicketStatus.ACTIVE) {
            activePlateIndex.put(ticket.getVehicle().getLicensePlate().toUpperCase(),
                    ticket.getTicketNumber());
        }
    }

    public void removeFromActiveIndex(String licensePlate) {
        activePlateIndex.remove(licensePlate.toUpperCase());
    }

    // ── Read Operations ──────────────────────────────────────────────────────

    public Optional<Ticket> findByTicketNumber(String ticketNumber) {
        return Optional.ofNullable(ticketStore.get(ticketNumber));
    }

    public Optional<Ticket> findActiveByLicensePlate(String licensePlate) {
        String ticketNum = activePlateIndex.get(licensePlate.toUpperCase());
        if (ticketNum == null) return Optional.empty();
        return Optional.ofNullable(ticketStore.get(ticketNum));
    }

    public boolean isVehicleAlreadyParked(String licensePlate) {
        return activePlateIndex.containsKey(licensePlate.toUpperCase());
    }

    public List<Ticket> findByStatus(TicketStatus status) {
        return ticketStore.values().stream()
                .filter(t -> t.getStatus() == status)
                .collect(Collectors.toList());
    }

    public List<Ticket> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(ticketStore.values()));
    }

    public long countActive() {
        return activePlateIndex.size();
    }

    public long countTotal() {
        return ticketStore.size();
    }
}
