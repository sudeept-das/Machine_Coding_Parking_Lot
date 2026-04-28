package org.example.service;

import org.example.configuration.ParkingLotConfig;
import org.example.enums.PaymentMethod;
import org.example.enums.VehicleType;
import org.example.exception.ParkingLotException;
import org.example.factory.ParkingLayoutFactory;
import org.example.factory.StandardParkingLayoutFactory;
import org.example.gate.EntryGate;
import org.example.gate.ExitGate;
import org.example.model.ParkingFloor;
import org.example.model.Payment;
import org.example.model.Ticket;
import org.example.model.Vehicle;
import org.example.observer.DisplayBoard;
import org.example.observer.ParkingEventObserver;
import org.example.repository.ParkingEventStore;
import org.example.repository.ParkingLayoutRepository;
import org.example.repository.PaymentRepository;
import org.example.repository.TicketRepository;
import org.example.scheduler.ParkingEventFallbackScheduler;
import org.example.strategy.HourlyPricingStrategy;
import org.example.strategy.PricingStrategy;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * <b>ParkingLot</b> — the central facade and composition root.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Assembles and wires all subsystems (floors, gates, services, async notifications)</li>
 *   <li>Exposes a clean API for client code (CLI, REST controller, test harness)</li>
 *   <li>Enforces the Singleton pattern (one instance per physical lot)</li>
 * </ul>
 *
 * <p>Design patterns in use:
 * <ul>
 *   <li><b>Singleton</b>   — one ParkingLot per JVM (thread-safe double-checked locking)</li>
 *   <li><b>Facade</b>      — single entry-point hiding internal complexity</li>
 *   <li><b>Factory</b>     — ParkingLotFactory builds floors/spots from config</li>
 *   <li><b>Strategy</b>    — PricingStrategy is injectable/swappable</li>
 *   <li><b>Observer</b>    — DisplayBoard (and others) notified asynchronously via {@link NotificationService}</li>
 *   <li><b>Builder</b>     — ParkingLotConfig & Vehicle use builders</li>
 *   <li><b>Repository</b>  — ParkingLayoutRepository / TicketRepository / PaymentRepository / ParkingEventStore</li>
 * </ul>
 */
public class ParkingLot {

    private static volatile ParkingLot instance;

    public static ParkingLot getInstance(ParkingLotConfig config, PricingStrategy pricingStrategy, ParkingLayoutFactory layoutFactory) {
        if (instance == null) {
            synchronized (ParkingLot.class) {
                if (instance == null) {
                    instance = new ParkingLot(config, pricingStrategy, layoutFactory);
                }
            }
        }
        return instance;
    }

    /**
     * Tears down background threads (notification pool, fallback scheduler) and clears the singleton.
     * Use between tests or when replacing the lot in the same JVM.
     */
    public static void resetInstance() {
        synchronized (ParkingLot.class) {
            if (instance != null) {
                instance.shutdown();
                instance = null;
            }
        }
    }

    private final ParkingLotConfig config;
    private final ParkingLayoutRepository layoutRepository;
    private final List<EntryGate> entryGates;
    private final List<ExitGate>  exitGates;

    private final SpotAllocationService spotAllocationService;
    private final PaymentService        paymentService;
    private final TicketRepository ticketRepository;
    private final PaymentRepository paymentRepository;
    private final DisplayBoard displayBoard;

    private final ParkingEventStore parkingEventStore;
    private final NotificationService notificationService;
    private final ParkingEventPublisher eventPublisher;
    private final ParkingEventFallbackScheduler fallbackScheduler;

    private ParkingLot(ParkingLotConfig config, PricingStrategy pricingStrategy, ParkingLayoutFactory layoutFactory) {
        this.config = config;

        this.layoutRepository = layoutFactory.buildLayout(config);

        this.ticketRepository  = new TicketRepository();
        this.paymentRepository = new PaymentRepository();

        this.spotAllocationService = new SpotAllocationService(layoutRepository);

        this.displayBoard = new DisplayBoard("MAIN", layoutRepository);

        this.notificationService = new NotificationService();
        this.notificationService.registerObserver(displayBoard);

        this.parkingEventStore = new ParkingEventStore();
        this.eventPublisher = new ParkingEventPublisher(parkingEventStore, notificationService);

        this.paymentService = new PaymentService(
                pricingStrategy, ticketRepository, paymentRepository, eventPublisher);

        this.entryGates = buildEntryGates(config.getEntryGates());
        this.exitGates  = buildExitGates(config.getExitGates());

        this.fallbackScheduler = new ParkingEventFallbackScheduler(parkingEventStore, notificationService);
        this.fallbackScheduler.start();

        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║      PARKING LOT MANAGEMENT SYSTEM STARTED        ║");
        System.out.printf( "║  Lot   : %-39s ║%n", config.getLotName());
        System.out.printf( "║  Floors: %-2d  |  Total Spots: %-20d ║%n",
                config.getTotalFloors(), config.totalCapacity());
        System.out.printf( "║  Gates : %d entry / %d exit                        ║%n",
                config.getEntryGates(), config.getExitGates());
        System.out.printf( "║  %s ║%n", padToWidth("Pricing: " + pricingStrategy.getDescription(), 46));
        System.out.println("╚══════════════════════════════════════════════════╝");
    }

    private static String padToWidth(String s, int width) {
        if (s.length() >= width) return s.substring(0, width);
        return s + " ".repeat(width - s.length());
    }

    /** Stops the fallback scheduler and notification executor. */
    public void shutdown() {
        fallbackScheduler.shutdown();
        notificationService.shutdown();
    }

    public Ticket park(Vehicle vehicle) {
        EntryGate gate = entryGates.stream()
                .filter(EntryGate::isOperational)
                .findFirst()
                .orElseThrow(() -> new ParkingLotException(
                        "All entry gates are closed."));
        return gate.processEntry(vehicle);
    }

    public double calculateFee(String ticketNumber) {
        return paymentService.calculateFee(ticketNumber);
    }

    public Payment processPayment(String ticketNumber,
                                  PaymentMethod paymentMethod,
                                  double amountTendered) {
        return paymentService.processPayment(ticketNumber, paymentMethod, amountTendered);
    }

    public Ticket exit(String ticketNumber) {
        ExitGate gate = exitGates.stream()
                .filter(ExitGate::isOperational)
                .findFirst()
                .orElseThrow(() -> new ParkingLotException(
                        "All exit gates are closed."));
        return gate.processExit(ticketNumber);
    }

    public Ticket payAndExit(String ticketNumber, PaymentMethod paymentMethod) {
        double fee = calculateFee(ticketNumber);
        processPayment(ticketNumber, paymentMethod, fee);
        return exit(ticketNumber);
    }

    public Optional<Ticket> getTicket(String ticketNumber) {
        return ticketRepository.findByTicketNumber(ticketNumber);
    }

    public long availableSpotsFor(VehicleType vehicleType) {
        return spotAllocationService.countAvailableSpots(vehicleType);
    }

    public void printAvailability() {
        displayBoard.printAvailabilitySummary();
    }

    public String getFeeEstimate(String ticketNumber) {
        return paymentService.generateFeeEstimate(ticketNumber);
    }

    public double totalRevenue() { return paymentRepository.totalRevenue(); }

    public long currentOccupancy() { return ticketRepository.countActive(); }

    private List<EntryGate> buildEntryGates(int count) {
        List<EntryGate> gates = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            gates.add(new EntryGate("E" + i, spotAllocationService, ticketRepository, eventPublisher));
        }
        return gates;
    }

    private List<ExitGate> buildExitGates(int count) {
        List<ExitGate> gates = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            gates.add(new ExitGate("X" + i, spotAllocationService, ticketRepository, eventPublisher));
        }
        return gates;
    }
}
