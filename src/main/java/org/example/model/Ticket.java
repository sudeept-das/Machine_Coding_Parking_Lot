package org.example.model;

import org.example.enums.PaymentMethod;
import org.example.enums.TicketStatus;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a parking session from entry to exit.
 *
 * <p>A ticket is created at entry, updated with fee at payment, and closed at exit.
 * Ticket number format: TKT-{date}-{uuid_short}
 */
public class Ticket {

    private final String ticketNumber;
    private final Vehicle vehicle;
    private final ParkingSpot assignedSpot;
    private final String entryGateId;
    private final LocalDateTime entryTime;

    private volatile TicketStatus status;
    private volatile LocalDateTime exitTime;
    private volatile double parkingFee;
    private volatile double amountPaid;
    private volatile PaymentMethod paymentMethod;
    private volatile String exitGateId;

    public Ticket(Vehicle vehicle, ParkingSpot assignedSpot, String entryGateId) {
        this.ticketNumber  = generateTicketNumber();
        this.vehicle       = Objects.requireNonNull(vehicle);
        this.assignedSpot  = Objects.requireNonNull(assignedSpot);
        this.entryGateId   = entryGateId;
        this.entryTime     = LocalDateTime.now();
        this.status        = TicketStatus.ACTIVE;
        this.parkingFee    = 0.0;
    }

    private static String generateTicketNumber() {
        String uuid = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "TKT-" + LocalDate.now().toString().replace("-", "") + "-" + uuid;
    }

    // ── Business Logic ───────────────────────────────────────────────────────

    /**
     * Duration the vehicle has been / was parked.
     */
    public Duration getParkingDuration() {
        LocalDateTime end = (exitTime != null) ? exitTime : LocalDateTime.now();
        return Duration.between(entryTime, end);
    }

    public long getParkingDurationMinutes() {
        return getParkingDuration().toMinutes();
    }

    public boolean isPaid() {
        return status == TicketStatus.PAID || status == TicketStatus.CLOSED;
    }

    /** Called by PaymentService after computing fee. */
    public void markPaid(double fee, double paid, PaymentMethod method) {
        this.parkingFee    = fee;
        this.amountPaid    = paid;
        this.paymentMethod = method;
        this.status        = TicketStatus.PAID;
    }

    /** Called by ExitGate after vehicle physically exits. */
    public void markClosed(String exitGateId) {
        this.exitTime    = LocalDateTime.now();
        this.exitGateId  = exitGateId;
        this.status      = TicketStatus.CLOSED;
    }

    public void markLost() {
        this.status = TicketStatus.LOST;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public String getTicketNumber()      { return ticketNumber; }
    public Vehicle getVehicle()          { return vehicle; }
    public ParkingSpot getAssignedSpot() { return assignedSpot; }
    public String getEntryGateId()       { return entryGateId; }
    public LocalDateTime getEntryTime()  { return entryTime; }
    public TicketStatus getStatus()      { return status; }
    public LocalDateTime getExitTime()   { return exitTime; }
    public double getParkingFee()        { return parkingFee; }
    public double getAmountPaid()        { return amountPaid; }
    public PaymentMethod getPaymentMethod(){ return paymentMethod; }
    public String getExitGateId()        { return exitGateId; }

    @Override
    public String toString() {
        return String.format(
                "Ticket{number='%s', vehicle='%s', spot='%s', entry=%s, status=%s, fee=%.2f}",
                ticketNumber, vehicle.getLicensePlate(),
                assignedSpot.getSpotId(), entryTime, status, parkingFee);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ticket)) return false;
        return ticketNumber.equals(((Ticket) o).ticketNumber);
    }

    @Override
    public int hashCode() { return Objects.hash(ticketNumber); }
}
