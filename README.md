# 🚗 Parking Lot — Machine Coding

A clean, extensible **Parking Lot System** implemented in **Java 22**, designed as a Machine Coding / Low-Level Design (LLD) exercise. This project demonstrates core object-oriented design principles, SOLID patterns, and real-world system modelling.

---

## 📌 Problem Statement

Design a Parking Lot system that supports:

- Multiple floors and multiple spots per floor
- Different vehicle types (Motorcycle, Car, Truck/Bus)
- Different parking spot sizes (Small, Medium, Large)
- Entry and exit of vehicles with ticket generation
- Dynamic fee calculation based on parking duration
- Real-time availability tracking

---

## 🗂️ Project Structure

```
src/
└── main/
    └── java/
        └── org/example/
            ├── model/
            │   ├── Vehicle.java          # Abstract base — Motorcycle, Car, Truck
            │   ├── ParkingSpot.java       # Spot with size, floor, and availability
            │   ├── ParkingTicket.java     # Issued on entry; holds entry time & spot ref
            │   └── ParkingFloor.java      # Aggregates spots; tracks availability
            ├── enums/
            │   ├── VehicleType.java       # MOTORCYCLE, CAR, TRUCK
            │   └── SpotSize.java          # SMALL, MEDIUM, LARGE
            ├── strategy/
            │   ├── SpotAllocationStrategy.java       # Interface
            │   └── NearestFirstAllocationStrategy.java
            ├── service/
            │   ├── ParkingLot.java        # Singleton — entry point for all operations
            │   ├── EntryGate.java         # Handles vehicle check-in
            │   └── ExitGate.java          # Handles vehicle check-out + fee
            ├── fee/
            │   ├── FeeStrategy.java       # Interface
            │   └── HourlyFeeStrategy.java # Per-hour billing implementation
            └── Main.java                  # Driver / demo
```

---

## ✅ Features

| Feature | Details |
|---|---|
| Multi-floor support | Each floor independently tracks spot availability |
| Vehicle-to-spot mapping | Motorcycle → Small, Car → Medium, Truck → Large |
| Ticket generation | Unique ticket ID, entry timestamp, assigned spot |
| Fee calculation | Pluggable strategy (hourly by default) |
| Spot allocation strategy | Pluggable (nearest-first by default) |
| Thread-safe design | `synchronized` blocks on critical sections |
| Singleton Parking Lot | Single source of truth for the entire lot |

---

## 🧱 Design Patterns Used

| Pattern | Where |
|---|---|
| **Singleton** | `ParkingLot` — one instance manages the entire lot |
| **Strategy** | `SpotAllocationStrategy`, `FeeStrategy` — swap algorithms without changing core logic |
| **Factory** | Vehicle creation based on `VehicleType` |
| **Template Method** | Base `Vehicle` class with type-specific overrides |

---

## 🔀 Class Diagram (Key Relationships)

```
ParkingLot (Singleton)
  ├── List<ParkingFloor>
  │     └── List<ParkingSpot>
  ├── EntryGate ──uses──> SpotAllocationStrategy
  └── ExitGate  ──uses──> FeeStrategy

Vehicle  <──────────── ParkingTicket ──────> ParkingSpot
  ├── Motorcycle
  ├── Car
  └── Truck
```

---

## 🚀 How to Run

**Prerequisites:** Java 22, Maven 3.8+

```bash
# Clone the repository
git clone https://github.com/<your-username>/Machine_Coding_Parking_Lot.git
cd Machine_Coding_Parking_Lot

# Build
mvn clean compile

# Run the demo
mvn exec:java -Dexec.mainClass="org.example.Main"
```

---

## 💡 Sample Flow

```
[Entry] Car with plate MH-01-AB-1234 arrives
  → Ticket issued: TKT-001 | Floor 1 | Spot M-02 | Entry: 10:00 AM

[Exit]  TKT-001 presented
  → Duration: 2 hrs 30 min
  → Fee: ₹50  (₹20/hr)
  → Spot M-02 is now FREE
```

---

## 🔧 Extending the System

The Strategy pattern makes extensions straightforward:

**Add a new fee model** (e.g., weekend surge pricing):
```java
public class WeekendFeeStrategy implements FeeStrategy {
    @Override
    public double calculate(ParkingTicket ticket) {
        long hours = Duration.between(ticket.getEntryTime(), LocalDateTime.now()).toHours() + 1;
        return hours * 40; // ₹40/hr on weekends
    }
}
```

**Add a new allocation strategy** (e.g., furthest-first for large lots):
```java
public class FurthestFirstStrategy implements SpotAllocationStrategy {
    @Override
    public Optional<ParkingSpot> allocate(List<ParkingFloor> floors, VehicleType type) {
        // reverse iteration logic
    }
}
```

---

## 📐 SOLID Principles Applied

- **S** — Each class has a single responsibility (`EntryGate` only handles check-in, `ExitGate` only handles check-out)
- **O** — Fee and allocation logic are open for extension without modifying existing classes
- **L** — All vehicle subtypes can replace the base `Vehicle` class seamlessly
- **I** — `FeeStrategy` and `SpotAllocationStrategy` are narrow, focused interfaces
- **D** — `EntryGate` and `ExitGate` depend on strategy interfaces, not concrete implementations

---

## 🧪 Test Scenarios to Consider

- [ ] Parking lot is full — no spots available
- [ ] Vehicle type doesn't match any available spot size
- [ ] Invalid ticket presented at exit
- [ ] Concurrent vehicles arriving at the same time (thread safety)
- [ ] Zero-duration parking (entry and immediate exit)
- [ ] Multi-floor availability when floor 1 is full

---

## 📚 Machine Coding Interview Tips

This problem is commonly asked at **Flipkart, Uber, Swiggy, Razorpay, Atlassian** and other product companies. Key areas the interviewer evaluates:

1. **Modelling** — Did you identify the right entities and their relationships?
2. **Extensibility** — Can new vehicle types or fee models be added without breaking existing code?
3. **Edge cases** — Full lot, invalid ticket, concurrent access
4. **Code quality** — Naming, separation of concerns, no God classes

---

## 🛠️ Tech Stack

- **Language:** Java 22
- **Build Tool:** Maven
- **Design:** Pure OOP, no frameworks

---

## 📄 License

This project is open-source and available under the [MIT License](LICENSE).