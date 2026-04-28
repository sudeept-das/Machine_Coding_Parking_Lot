package org.example.observer;

import org.example.enums.SpotType;
import org.example.model.ParkingFloor;
import org.example.model.Ticket;
import org.example.repository.ParkingLayoutRepository;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Electronic display board showing real-time availability per floor and spot type.
 * Implements the Observer pattern — updated on every park/exit event.
 */
public class DisplayBoard implements ParkingEventObserver {

    private final String boardId;
    private final ParkingLayoutRepository layout;

    private final AtomicLong totalParkedToday   = new AtomicLong(0);
    private final AtomicLong totalExitedToday   = new AtomicLong(0);
    private final AtomicLong totalRevenueToday  = new AtomicLong(0);

    private final Map<String, String> lastAlerts = new ConcurrentHashMap<>();

    public DisplayBoard(String boardId, ParkingLayoutRepository layout) {
        this.boardId = boardId;
        this.layout  = layout;
    }

    @Override
    public void onVehicleParked(Ticket ticket) {
        totalParkedToday.incrementAndGet();
        System.out.println("[DISPLAY-" + boardId + "] ✅ Vehicle parked: " +
                ticket.getVehicle().getLicensePlate() + " → Spot " + ticket.getAssignedSpot().getSpotId());
        printAvailabilitySummary();
    }

    @Override
    public void onVehicleExited(Ticket ticket) {
        totalExitedToday.incrementAndGet();
        System.out.println("[DISPLAY-" + boardId + "] 🚗 Vehicle exited: " +
                ticket.getVehicle().getLicensePlate() + " | Duration: " +
                ticket.getParkingDurationMinutes() + " min | Fee: ₹" + ticket.getParkingFee());
    }

    @Override
    public void onPaymentProcessed(Ticket ticket) {
        totalRevenueToday.addAndGet((long)(ticket.getParkingFee() * 100));
        System.out.println("[DISPLAY-" + boardId + "] 💳 Payment received: ₹" +
                ticket.getParkingFee() + " via " + ticket.getPaymentMethod());
    }

    @Override
    public void onLotFull(String vehicleType) {
        String alert = "⚠️  NO SPACE for " + vehicleType.toUpperCase();
        lastAlerts.put(vehicleType, alert);
        System.out.println("[DISPLAY-" + boardId + "] " + alert);
    }

    /** Prints a formatted availability summary to stdout (in production → WebSocket/UI push). */
    public void printAvailabilitySummary() {
        System.out.println("\n╔══════════════════════════════════════════════════╗");
        System.out.println("║          PARKING LOT AVAILABILITY BOARD           ║");
        System.out.println("╠══════════════════════════════════════════════════╣");
        for (ParkingFloor floor : layout.getFloors()) {
            int n = floor.getFloorNumber();
            System.out.printf("║  %-20s  Available: %3d / %3d        ║%n",
                    floor.getDisplayName(), layout.totalAvailableOnFloor(n), layout.totalCapacityOnFloor(n));
            Map<SpotType, Long> avail = layout.availabilityByTypeOnFloor(n);
            for (SpotType type : SpotType.values()) {
                long count = avail.getOrDefault(type, 0L);
                System.out.printf("║    ├─ %-18s : %3d available          ║%n",
                        type.getDisplayName(), count);
            }
        }
        System.out.println("╠══════════════════════════════════════════════════╣");
        System.out.printf("║  Today: %4d In  |  %4d Out  |  Rev: ₹%8.2f  ║%n",
                totalParkedToday.get(), totalExitedToday.get(), totalRevenueToday.get() / 100.0);
        System.out.println("╚══════════════════════════════════════════════════╝\n");
    }

    public long getTotalParkedToday()  { return totalParkedToday.get(); }
    public long getTotalExitedToday()  { return totalExitedToday.get(); }
    public double getTotalRevenueToday(){ return totalRevenueToday.get() / 100.0; }
}
