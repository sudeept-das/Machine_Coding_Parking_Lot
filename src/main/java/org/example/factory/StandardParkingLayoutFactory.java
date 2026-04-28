package org.example.factory;

import org.example.configuration.ParkingLotConfig;
import org.example.enums.SpotType;
import org.example.model.ParkingFloor;
import org.example.model.ParkingSpot;
import org.example.repository.ParkingLayoutRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds {@link ParkingFloor} metadata and {@link ParkingSpot} instances, then assembles a
 * {@link ParkingLayoutRepository} that owns all spot data.
 *
 * <p>Spot ID convention: F{floor}-{TYPE_PREFIX}{zero-padded-seq}
 * <ul>
 *   <li>M → Motorcycle spot</li>
 *   <li>C → Compact</li>
 *   <li>L → Large</li>
 *   <li>H → Handicapped</li>
 * </ul>
 */
public class StandardParkingLayoutFactory implements ParkingLayoutFactory {

    /**
     * Creates floor metadata, all spots, and the layout repository for the given configuration.
     */
    public ParkingLayoutRepository buildLayout(ParkingLotConfig config) {
        List<ParkingFloor> floors = new ArrayList<>();
        Map<Integer, List<ParkingSpot>> spotsByFloor = new LinkedHashMap<>();

        for (int f = 0; f < config.getTotalFloors(); f++) {
            List<ParkingSpot> spotList = new ArrayList<>();
            int row = 0;

            row = addSpots(spotList, f, SpotType.MOTORCYCLE_SPOT, "M",
                    config.getMotorcycleSpotsPerFloor(), row);

            row = addSpots(spotList, f, SpotType.COMPACT, "C",
                    config.getCompactSpotsPerFloor(), row);

            row = addSpots(spotList, f, SpotType.LARGE, "L",
                    config.getLargeSpotsPerFloor(), row);

            addSpots(spotList, f, SpotType.HANDICAPPED, "H",
                    config.getHandicappedSpotsPerFloor(), row);

            floors.add(new ParkingFloor(f));
            spotsByFloor.put(f, spotList);
        }

        return new ParkingLayoutRepository(floors, spotsByFloor);
    }

    private static int addSpots(List<ParkingSpot> out, int floorNum,
                                SpotType type, String prefix,
                                int count, int startRow) {
        int spotsPerRow = 10;
        for (int i = 0; i < count; i++) {
            int row = startRow + i / spotsPerRow;
            int col = i % spotsPerRow;
            String spotId = String.format("F%d-%s%03d", floorNum, prefix, i + 1);
            out.add(new ParkingSpot(spotId, type, floorNum, row, col));
        }
        return startRow + (int) Math.ceil(count / (double) spotsPerRow);
    }
}
