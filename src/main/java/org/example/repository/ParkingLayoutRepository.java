package org.example.repository;

import org.example.enums.SpotType;
import org.example.enums.VehicleType;
import org.example.model.ParkingFloor;
import org.example.model.ParkingSpot;
import org.example.model.Vehicle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory layout: floor metadata, all spots grouped by floor, and a global spot-id index.
 */
public class ParkingLayoutRepository {

    private final List<ParkingFloor> floors;
    private final Map<Integer, List<ParkingSpot>> spotsByFloor;
    private final Map<String, ParkingSpot> spotById;

    public ParkingLayoutRepository(List<ParkingFloor> floors,
                                   Map<Integer, List<ParkingSpot>> spotsByFloorInput) {
        List<ParkingFloor> copy = new ArrayList<>(floors);
        this.floors = Collections.unmodifiableList(copy);
        this.spotsByFloor = new ConcurrentHashMap<>();
        for (ParkingFloor fl : this.floors) {
            int n = fl.getFloorNumber();
            List<ParkingSpot> raw = spotsByFloorInput.get(n);
            if (raw == null) {
                throw new IllegalStateException("No spots registered for floor " + n);
            }
            this.spotsByFloor.put(n, Collections.unmodifiableList(new ArrayList<>(raw)));
        }
        this.spotById = new ConcurrentHashMap<>();
        for (List<ParkingSpot> spots : this.spotsByFloor.values()) {
            for (ParkingSpot spot : spots) {
                String id = spot.getSpotId();
                if (spotById.containsKey(id)) {
                    throw new IllegalStateException("Duplicate spot id: " + id);
                }
                spotById.put(id, spot);
            }
        }
    }

    public List<ParkingFloor> getFloors() {
        return floors;
    }

    public List<ParkingSpot> getSpotsOnFloor(int floorNumber) {
        return spotsByFloor.getOrDefault(floorNumber, List.of());
    }

    /**
     * First available compatible spot on that floor, row/column order (closest to entry).
     */
    public Optional<ParkingSpot> findAvailableSpotOnFloor(int floorNumber, VehicleType vehicleType) {
        Vehicle probe = Vehicle.builder("PROBE", vehicleType).build();
        return getSpotsOnFloor(floorNumber).stream()
                .filter(s -> s.isAvailable() && s.canFit(probe))
                .min(Comparator.comparingInt(ParkingSpot::getRow)
                        .thenComparingInt(ParkingSpot::getColumn));
    }

    public Map<SpotType, Long> availabilityByTypeOnFloor(int floorNumber) {
        return getSpotsOnFloor(floorNumber).stream()
                .filter(ParkingSpot::isAvailable)
                .collect(Collectors.groupingBy(ParkingSpot::getSpotType, Collectors.counting()));
    }

    public long totalAvailableOnFloor(int floorNumber) {
        return getSpotsOnFloor(floorNumber).stream().filter(ParkingSpot::isAvailable).count();
    }

    public long totalCapacityOnFloor(int floorNumber) {
        return getSpotsOnFloor(floorNumber).size();
    }

    public Optional<ParkingSpot> findSpotById(String spotId) {
        return Optional.ofNullable(spotById.get(spotId));
    }

    public int totalSpots() {
        return spotById.size();
    }
}
