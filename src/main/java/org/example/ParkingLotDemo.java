package org.example;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.

import org.example.configuration.ParkingLotConfig;
import org.example.enums.PaymentMethod;
import org.example.enums.VehicleType;
import org.example.exception.ParkingLotException;
import org.example.factory.ParkingLayoutFactory;
import org.example.factory.ParkingLayoutFactoryProvider;
import org.example.factory.StandardParkingLayoutFactory;
import org.example.model.Ticket;
import org.example.model.Vehicle;
import org.example.service.ParkingLot;
import org.example.strategy.FlatRatePricingStrategy;
import org.example.strategy.HourlyPricingStrategy;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ═══════════════════════════════════════════════════════════════
 *  ParkingLot System — Machine Coding Demo Driver
 *  Demonstrates all flows: entry, payment, exit, edge cases
 * ═══════════════════════════════════════════════════════════════
 */
public class ParkingLotDemo {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static void main(String[] args) {
        ParkingLot.resetInstance(); // Ensure clean state for demo

        banner("SCENARIO 1: Standard Setup — Hourly Pricing");
        ParkingLotConfig config = ParkingLotConfig.defaultConfig();

        ParkingLayoutFactory factory =
                ParkingLayoutFactoryProvider.getFactory(String.valueOf(config.getLotType()));

        ParkingLot lot = ParkingLot.getInstance(
                config,
                new HourlyPricingStrategy(),
                factory
        );

        lot.printAvailability();

        // ── Entry: Motorcycle ─────────────────────────────────────────────────
        banner("Motorcycle Entry");
        Vehicle moto = Vehicle.builder("KA-01-HH-1234", VehicleType.MOTORCYCLE)
                .color("Red").model("Royal Enfield Classic 350").build();
        Ticket motoTicket = lot.park(moto);
        print("Ticket issued : " + motoTicket.getTicketNumber());
        print("Spot assigned : " + motoTicket.getAssignedSpot().getSpotId());

        // ── Entry: Car ────────────────────────────────────────────────────────
        banner("Car Entry");
        Vehicle car1 = Vehicle.builder("MH-12-AB-5678", VehicleType.CAR)
                .color("White").model("Honda City").build();
        Ticket carTicket1 = lot.park(car1);
        print("Ticket issued : " + carTicket1.getTicketNumber());
        print("Spot assigned : " + carTicket1.getAssignedSpot().getSpotId());

        // ── Entry: Another Car ────────────────────────────────────────────────
        Vehicle car2 = Vehicle.builder("DL-03-CX-9999", VehicleType.CAR)
                .color("Black").model("Tata Nexon").build();
        Ticket carTicket2 = lot.park(car2);
        print("Ticket issued : " + carTicket2.getTicketNumber());

        // ── Entry: Bus ────────────────────────────────────────────────────────
        banner("Bus/Large Vehicle Entry");
        Vehicle bus = Vehicle.builder("TN-09-ZZ-0001", VehicleType.BUS)
                .color("Blue").model("Tata Starbus").build();
        Ticket busTicket = lot.park(bus);
        print("Ticket issued : " + busTicket.getTicketNumber());
        print("Spot assigned : " + busTicket.getAssignedSpot().getSpotId());

        // ── Availability after 4 vehicles ─────────────────────────────────────
        banner("Availability Check");
        print("Motorcycles available : " + lot.availableSpotsFor(VehicleType.MOTORCYCLE));
        print("Cars available        : " + lot.availableSpotsFor(VehicleType.CAR));
        print("Large vehicles avail  : " + lot.availableSpotsFor(VehicleType.BUS));
        print("Current occupancy     : " + lot.currentOccupancy());

        // ── Fee Estimate ──────────────────────────────────────────────────────
        banner("Fee Estimate");
        System.out.println(lot.getFeeEstimate(carTicket1.getTicketNumber()));

        // ── Payment ───────────────────────────────────────────────────────────
        banner("Payment Processing");

        // Motorcycle payment — exact amount
        double motoFee = lot.calculateFee(motoTicket.getTicketNumber());
        print("Motorcycle fee due: ₹" + motoFee);
        lot.processPayment(motoTicket.getTicketNumber(), PaymentMethod.UPI, motoFee);

        // Car 1 payment — overpaid (cash, change returned)
        double car1Fee = lot.calculateFee(carTicket1.getTicketNumber());
        print("Car1 fee due: ₹" + car1Fee);
        lot.processPayment(carTicket1.getTicketNumber(), PaymentMethod.CASH, 200.0);

        // Car 2 — card payment
        double car2Fee = lot.calculateFee(carTicket2.getTicketNumber());
        lot.processPayment(carTicket2.getTicketNumber(), PaymentMethod.CREDIT_CARD, car2Fee);

        // Bus payment
        double busFee = lot.calculateFee(busTicket.getTicketNumber());
        lot.processPayment(busTicket.getTicketNumber(), PaymentMethod.FASTAG, busFee);

        // ── Exit ──────────────────────────────────────────────────────────────
        banner("Vehicle Exit");
        lot.exit(motoTicket.getTicketNumber());
        lot.exit(carTicket1.getTicketNumber());
        lot.exit(busTicket.getTicketNumber());

        // ── Availability AFTER exits ──────────────────────────────────────────
        banner("Availability After Exits");
        lot.printAvailability();
        print("Revenue collected: ₹" + lot.totalRevenue());

        // ═════════════════════════════════════════════════════════════════════
        // EDGE CASE SCENARIOS
        // ═════════════════════════════════════════════════════════════════════
        banner("EDGE CASE 1: Duplicate Entry (same plate)");
        try {
            lot.park(car2); // car2 is still parked
        } catch (ParkingLotException e) {
            print("✅ Caught expected: " + e.getMessage());
        }

        banner("EDGE CASE 2: Exit without Payment");
        Vehicle car3 = Vehicle.builder("GJ-05-BB-1111", VehicleType.CAR).build();
        Ticket car3Ticket = lot.park(car3);
        try {
            lot.exit(car3Ticket.getTicketNumber()); // not yet paid
        } catch (ParkingLotException e) {
            print("✅ Caught expected: " + e.getMessage());
        }
        // Now properly pay and exit
        lot.payAndExit(car3Ticket.getTicketNumber(), PaymentMethod.DEBIT_CARD);
        print("car3 paid and exited cleanly.");

        banner("EDGE CASE 3: Invalid Ticket Number");
        try {
            lot.calculateFee("TKT-INVALID-0000");
        } catch (ParkingLotException e) {
            print("✅ Caught expected: " + e.getMessage());
        }

        banner("EDGE CASE 4: Insufficient Payment");
        Vehicle car4 = Vehicle.builder("RJ-14-XY-4444", VehicleType.CAR).build();
        Ticket car4Ticket = lot.park(car4);
        try {
            lot.processPayment(car4Ticket.getTicketNumber(), PaymentMethod.CASH, 1.0);
        } catch (ParkingLotException e) {
            print("✅ Caught expected: " + e.getMessage());
        }
        lot.payAndExit(car4Ticket.getTicketNumber(), PaymentMethod.UPI);

        // ── Convenience payAndExit flow ───────────────────────────────────────
        banner("SCENARIO 2: Flat Rate Pricing");
        ParkingLot.resetInstance();
        ParkingLot lot2 = ParkingLot.getInstance(
                ParkingLotConfig.defaultConfig(),
                new FlatRatePricingStrategy(20, 80, 200),
                new StandardParkingLayoutFactory());

        Vehicle flatCar = Vehicle.builder("AP-28-QQ-7777", VehicleType.CAR).build();
        Ticket flatTicket = lot2.park(flatCar);
        print("Fee under flat rate: ₹" + lot2.calculateFee(flatTicket.getTicketNumber()));
        lot2.payAndExit(flatTicket.getTicketNumber(), PaymentMethod.CREDIT_CARD);

        // ── Final Summary ─────────────────────────────────────────────────────
        banner("FINAL SUMMARY");
        lot2.printAvailability();
        print("Demo complete. All scenarios passed.");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static void banner(String title) {
        System.out.println("\n" + "─".repeat(58));
        System.out.println("  [" + LocalDateTime.now().format(FMT) + "]  " + title);
        System.out.println("─".repeat(58));
    }

    private static void print(String msg) {
        System.out.println("  » " + msg);
    }

}