package org.example.factory;

public class ParkingLayoutFactoryProvider {

    public static ParkingLayoutFactory getFactory(String type) {
        switch (type) {
            case "MALL":
                return new MallParkingLayoutFactory();
            case "AIRPORT":
                return new AirportParkingLayoutFactory();
            default:
                return new StandardParkingLayoutFactory();
        }
    }
}