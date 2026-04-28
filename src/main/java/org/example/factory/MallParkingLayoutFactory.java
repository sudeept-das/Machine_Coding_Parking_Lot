package org.example.factory;

import org.example.configuration.ParkingLotConfig;
import org.example.enums.SpotType;
import org.example.model.ParkingFloor;
import org.example.model.ParkingSpot;
import org.example.repository.ParkingLayoutRepository;

import java.util.*;

public class MallParkingLayoutFactory implements ParkingLayoutFactory {

    @Override
    public ParkingLayoutRepository buildLayout(ParkingLotConfig config) {

        List<ParkingFloor> floors = new ArrayList<>();
        Map<Integer, List<ParkingSpot>> spotsByFloor = new LinkedHashMap<>();

        for (int f = 0; f < config.getTotalFloors(); f++) {
            List<ParkingSpot> spots = new ArrayList<>();
            int row = 0;

            // 🔥 Mall: mostly compact
            row = addSpots(spots, f, SpotType.COMPACT, "C", 50, row);
            row = addSpots(spots, f, SpotType.MOTORCYCLE_SPOT, "M", 30, row);
            row = addSpots(spots, f, SpotType.LARGE, "L", 10, row);

            floors.add(new ParkingFloor(f));
            spotsByFloor.put(f, spots);
        }

        return new ParkingLayoutRepository(floors, spotsByFloor);
    }

    private int addSpots(List<ParkingSpot> out, int floor, SpotType type,
                         String prefix, int count, int startRow) {

        int perRow = 10;
        for (int i = 0; i < count; i++) {
            int row = startRow + i / perRow;
            int col = i % perRow;
            String id = String.format("F%d-%s%03d", floor, prefix, i + 1);

            out.add(new ParkingSpot(id, type, floor, row, col));
        }
        return startRow + (int) Math.ceil(count / (double) perRow);
    }
}
