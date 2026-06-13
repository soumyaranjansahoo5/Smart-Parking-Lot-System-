package com.smartparking.enums;

public enum SpotSize {
    MOTORCYCLE,
    CAR,
    BUS;

    /** Map vehicle type to the required spot size */
    public static SpotSize fromVehicleType(VehicleType type) {
        return switch (type) {
            case MOTORCYCLE -> MOTORCYCLE;
            case CAR        -> CAR;
            case BUS        -> BUS;
        };
    }
}
