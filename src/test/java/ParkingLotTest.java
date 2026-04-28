import org.example.configuration.ParkingLotConfig;
import org.example.enums.PaymentMethod;
import org.example.enums.SpotType;
import org.example.enums.TicketStatus;
import org.example.enums.VehicleType;
import org.example.exception.InvalidTicketException;
import org.example.exception.ParkingLotException;
import org.example.exception.PaymentException;
import org.example.factory.StandardParkingLayoutFactory;
import org.example.model.ParkingSpot;
import org.example.model.Ticket;
import org.example.model.Vehicle;
import org.example.service.ParkingLot;
import org.example.strategy.HourlyPricingStrategy;

import java.util.ArrayList;
import java.util.List;

/**
 * Self-contained unit test suite (no external test framework required).
 * Run via: java com.parkinglot.ParkingLotTest
 *
 * Each test method is isolated with a fresh ParkingLot instance.
 * Output: PASS / FAIL for each test with brief message.
 */
public class ParkingLotTest {

    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> failures = new ArrayList<>();

    public static void main(String[] args) throws Exception {

        // ── ParkingSpot tests ─────────────────────────────────────────────────
        runTest("SpotCompatibility_Motorcycle_InMotorcycleSpot",
                ParkingLotTest::test_motorcycleCanParkInMotorcycleSpot);
        runTest("SpotCompatibility_Car_InMotorcycleSpot_Fails",
                ParkingLotTest::test_carCannotParkInMotorcycleSpot);
        runTest("SpotCompatibility_Car_InCompactSpot",
                ParkingLotTest::test_carCanParkInCompactSpot);
        runTest("SpotCompatibility_Bus_InLargeSpot",
                ParkingLotTest::test_busCanParkInLargeSpot);
        runTest("SpotOccupancy_DoubleParking_Fails",
                ParkingLotTest::test_spotCannotBeDoubleParked);
        runTest("SpotUnpark_SpotBecomesAvailable",
                ParkingLotTest::test_spotBecomesAvailableAfterUnpark);

        // ── ParkingLot entry/exit tests ───────────────────────────────────────
        runTest("Entry_IssuesTicket",
                ParkingLotTest::test_parkIssuesTicket);
        runTest("Entry_AssignsCorrectSpotType_Motorcycle",
                ParkingLotTest::test_motorcycleAssignedCorrectSpot);
        runTest("Entry_DuplicatePlate_ThrowsException",
                ParkingLotTest::test_duplicateEntryThrows);
        runTest("Exit_WithoutPayment_ThrowsException",
                ParkingLotTest::test_exitWithoutPaymentThrows);
        runTest("Exit_AfterPayment_ClosesTicket",
                ParkingLotTest::test_exitAfterPaymentClosesTicket);
        runTest("Exit_SpotReleasedAfterExit",
                ParkingLotTest::test_spotReleasedAfterExit);

        // ── Payment tests ─────────────────────────────────────────────────────
        runTest("Payment_InsufficientAmount_ThrowsException",
                ParkingLotTest::test_insufficientPaymentThrows);
        runTest("Payment_MarksTicketAsPaid",
                ParkingLotTest::test_paymentMarksTicketPaid);
        runTest("Payment_InvalidTicket_ThrowsException",
                ParkingLotTest::test_invalidTicketThrows);
        runTest("PayAndExit_Convenience_Flow",
                ParkingLotTest::test_payAndExitConvenienceFlow);

        // ── Fee calculation tests ─────────────────────────────────────────────
        runTest("Fee_Motorcycle_FirstHour_Flat20",
                ParkingLotTest::test_motorcycleFeeFirstHour);
        runTest("Fee_Car_FirstHour_Flat40",
                ParkingLotTest::test_carFeeFirstHour);

        // ── Summary ───────────────────────────────────────────────────────────
        System.out.println("\n══════════════════════════════════════════════");
        System.out.printf("  TEST RESULTS: %d passed, %d failed%n", passed, failed);
        if (!failures.isEmpty()) {
            System.out.println("  FAILURES:");
            failures.forEach(f -> System.out.println("   ✗ " + f));
        } else {
            System.out.println("  ✅ All tests passed!");
        }
        System.out.println("══════════════════════════════════════════════");
    }

    // ═════════════════════════════════════════════════════════════════════════
    // ParkingSpot Tests
    // ═════════════════════════════════════════════════════════════════════════

    static void test_motorcycleCanParkInMotorcycleSpot() {
        ParkingSpot spot = new ParkingSpot("F0-M001", SpotType.MOTORCYCLE_SPOT, 0, 0, 0);
        Vehicle moto = Vehicle.builder("MOTO-1", VehicleType.MOTORCYCLE).build();
        assertTrue(spot.park(moto), "Motorcycle should park in motorcycle spot");
        assertTrue(spot.isOccupied(), "Spot should be occupied");
    }

    static void test_carCannotParkInMotorcycleSpot() {
        ParkingSpot spot = new ParkingSpot("F0-M001", SpotType.MOTORCYCLE_SPOT, 0, 0, 0);
        Vehicle car = Vehicle.builder("CAR-1", VehicleType.CAR).build();
        assertFalse(spot.park(car), "Car should NOT park in motorcycle spot");
        assertTrue(spot.isAvailable(), "Spot should remain available");
    }

    static void test_carCanParkInCompactSpot() {
        ParkingSpot spot = new ParkingSpot("F0-C001", SpotType.COMPACT, 0, 0, 0);
        Vehicle car = Vehicle.builder("CAR-2", VehicleType.CAR).build();
        assertTrue(spot.park(car), "Car should park in compact spot");
    }

    static void test_busCanParkInLargeSpot() {
        ParkingSpot spot = new ParkingSpot("F0-L001", SpotType.LARGE, 0, 0, 0);
        Vehicle bus = Vehicle.builder("BUS-1", VehicleType.BUS).build();
        assertTrue(spot.park(bus), "Bus should park in large spot");
    }

    static void test_spotCannotBeDoubleParked() {
        ParkingSpot spot = new ParkingSpot("F0-C001", SpotType.COMPACT, 0, 0, 0);
        Vehicle car1 = Vehicle.builder("CAR-A", VehicleType.CAR).build();
        Vehicle car2 = Vehicle.builder("CAR-B", VehicleType.CAR).build();
        assertTrue(spot.park(car1), "First park should succeed");
        assertFalse(spot.park(car2), "Second park should fail (occupied)");
    }

    static void test_spotBecomesAvailableAfterUnpark() {
        ParkingSpot spot = new ParkingSpot("F0-C001", SpotType.COMPACT, 0, 0, 0);
        Vehicle car = Vehicle.builder("CAR-C", VehicleType.CAR).build();
        spot.park(car);
        spot.unpark();
        assertTrue(spot.isAvailable(), "Spot should be available after unpark");
    }

    // ═════════════════════════════════════════════════════════════════════════
    // ParkingLot Integration Tests
    // ═════════════════════════════════════════════════════════════════════════

    static void test_parkIssuesTicket() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle car = Vehicle.builder("TEST-ENTRY-1", VehicleType.CAR).build();
        Ticket ticket = lot.park(car);
        assertNotNull(ticket, "Ticket should not be null");
        assertEquals(TicketStatus.ACTIVE, ticket.getStatus(), "Ticket should be ACTIVE");
    }

    static void test_motorcycleAssignedCorrectSpot() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle moto = Vehicle.builder("TEST-MOTO-1", VehicleType.MOTORCYCLE).build();
        Ticket ticket = lot.park(moto);
        assertEquals(SpotType.MOTORCYCLE_SPOT, ticket.getAssignedSpot().getSpotType(),
                "Motorcycle should be in MOTORCYCLE_SPOT");
    }

    static void test_duplicateEntryThrows() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle car = Vehicle.builder("DUPE-CAR-1", VehicleType.CAR).build();
        lot.park(car);
        assertThrows(ParkingLotException.class, () -> lot.park(car),
                "Duplicate entry should throw ParkingLotException");
    }

    static void test_exitWithoutPaymentThrows() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle car = Vehicle.builder("EXIT-NO-PAY-1", VehicleType.CAR).build();
        Ticket ticket = lot.park(car);
        assertThrows(PaymentException.class, () -> lot.exit(ticket.getTicketNumber()),
                "Exit without payment should throw PaymentException");
    }

    static void test_exitAfterPaymentClosesTicket() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle car = Vehicle.builder("EXIT-PAID-1", VehicleType.CAR).build();
        Ticket ticket = lot.park(car);
        double fee = lot.calculateFee(ticket.getTicketNumber());
        lot.processPayment(ticket.getTicketNumber(), PaymentMethod.CASH, fee + 50);
        Ticket closed = lot.exit(ticket.getTicketNumber());
        assertEquals(TicketStatus.CLOSED, closed.getStatus(), "Ticket should be CLOSED");
    }

    static void test_spotReleasedAfterExit() throws Exception {
        ParkingLot lot = freshLot();
        long availBefore = lot.availableSpotsFor(VehicleType.CAR);
        Vehicle car = Vehicle.builder("SPOT-RELEASE-1", VehicleType.CAR).build();
        Ticket ticket = lot.park(car);
        lot.payAndExit(ticket.getTicketNumber(), PaymentMethod.UPI);
        long availAfter = lot.availableSpotsFor(VehicleType.CAR);
        assertEquals(availBefore, availAfter, "Spot count should be restored after exit");
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Payment Tests
    // ═════════════════════════════════════════════════════════════════════════

    static void test_insufficientPaymentThrows() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle car = Vehicle.builder("INSUF-PAY-1", VehicleType.CAR).build();
        Ticket ticket = lot.park(car);
        assertThrows(PaymentException.class,
                () -> lot.processPayment(ticket.getTicketNumber(), PaymentMethod.CASH, 1.0),
                "Insufficient payment should throw PaymentException");
    }

    static void test_paymentMarksTicketPaid() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle car = Vehicle.builder("PAY-MARK-1", VehicleType.CAR).build();
        Ticket ticket = lot.park(car);
        double fee = lot.calculateFee(ticket.getTicketNumber());
        lot.processPayment(ticket.getTicketNumber(), PaymentMethod.UPI, fee);
        Ticket paid = lot.getTicket(ticket.getTicketNumber()).orElseThrow();
        assertEquals(TicketStatus.PAID, paid.getStatus(), "Ticket should be PAID");
    }

    static void test_invalidTicketThrows() throws Exception {
        ParkingLot lot = freshLot();
        assertThrows(InvalidTicketException.class,
                () -> lot.calculateFee("FAKE-TICKET-0000"),
                "Invalid ticket should throw InvalidTicketException");
    }

    static void test_payAndExitConvenienceFlow() throws Exception {
        ParkingLot lot = freshLot();
        Vehicle car = Vehicle.builder("PAYE-1", VehicleType.CAR).build();
        Ticket ticket = lot.park(car);
        Ticket closed = lot.payAndExit(ticket.getTicketNumber(), PaymentMethod.CREDIT_CARD);
        assertEquals(TicketStatus.CLOSED, closed.getStatus(), "payAndExit should close ticket");
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Fee Calculation Tests
    // ═════════════════════════════════════════════════════════════════════════

    static void test_motorcycleFeeFirstHour() {
        HourlyPricingStrategy strategy = new HourlyPricingStrategy();
        ParkingSpot spot = new ParkingSpot("F0-M001", SpotType.MOTORCYCLE_SPOT, 0, 0, 0);
        Vehicle moto = Vehicle.builder("FEE-MOTO-1", VehicleType.MOTORCYCLE).build();
        spot.park(moto);
        Ticket ticket = new Ticket(moto, spot, "E1");
        double fee = strategy.calculateFee(ticket);
        // Within first hour → should be the flat first-hour rate (₹20)
        assertTrue(fee <= 20.0, "Motorcycle fee within first hour should be ≤ ₹20. Got: " + fee);
    }

    static void test_carFeeFirstHour() {
        HourlyPricingStrategy strategy = new HourlyPricingStrategy();
        ParkingSpot spot = new ParkingSpot("F0-C001", SpotType.COMPACT, 0, 0, 0);
        Vehicle car = Vehicle.builder("FEE-CAR-1", VehicleType.CAR).build();
        spot.park(car);
        Ticket ticket = new Ticket(car, spot, "E1");
        double fee = strategy.calculateFee(ticket);
        assertTrue(fee <= 40.0, "Car fee within first hour should be ≤ ₹40. Got: " + fee);
    }

    // ═════════════════════════════════════════════════════════════════════════
    // Test Infrastructure
    // ═════════════════════════════════════════════════════════════════════════

    @FunctionalInterface interface TestFn { void run() throws Exception; }

    static void runTest(String name, TestFn fn) {
        try {
            fn.run();
            System.out.printf("  PASS  %s%n", name);
            passed++;
        } catch (AssertionError | Exception e) {
            System.out.printf("  FAIL  %s → %s%n", name, e.getMessage());
            failed++;
            failures.add(name + ": " + e.getMessage());
        }
    }

    static ParkingLot freshLot() throws Exception {
        ParkingLot.resetInstance();
        return ParkingLot.getInstance(
                new ParkingLotConfig.Builder()
                        .totalFloors(2)
                        .motorcycleSpotsPerFloor(5)
                        .compactSpotsPerFloor(10)
                        .largeSpotsPerFloor(3)
                        .handicappedSpotsPerFloor(2)
                        .entryGates(1).exitGates(1).build(),
                new HourlyPricingStrategy(),
                new StandardParkingLayoutFactory());
    }

    static void assertTrue(boolean condition, String msg) {
        if (!condition) throw new AssertionError(msg);
    }
    static void assertFalse(boolean condition, String msg) {
        if (condition) throw new AssertionError(msg);
    }
    static void assertNotNull(Object obj, String msg) {
        if (obj == null) throw new AssertionError(msg);
    }
    static void assertEquals(Object expected, Object actual, String msg) {
        if (!expected.equals(actual))
            throw new AssertionError(msg + " | Expected: " + expected + ", Actual: " + actual);
    }
    static void assertThrows(Class<? extends Exception> exType, TestFn fn, String msg) {
        try { fn.run(); throw new AssertionError(msg + " (no exception thrown)"); }
        catch (Exception e) {
            if (!exType.isInstance(e)) throw new AssertionError(msg + " | Got: " + e.getClass().getSimpleName());
        }
    }
}