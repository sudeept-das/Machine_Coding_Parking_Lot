package org.example.factory;

import org.example.configuration.ParkingLotConfig;
import org.example.repository.ParkingLayoutRepository;

// The contract. Client code depends ONLY on this.
public interface ParkingLayoutFactory {
    ParkingLayoutRepository buildLayout(ParkingLotConfig config);
}
