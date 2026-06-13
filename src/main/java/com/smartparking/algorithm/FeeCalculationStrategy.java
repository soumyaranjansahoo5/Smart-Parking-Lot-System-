package com.smartparking.algorithm;

import com.smartparking.enums.VehicleType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Fee Calculation Strategy.
 *
 * Rates (configurable via application.properties):
 *   MOTORCYCLE : ₹20 / hour
 *   CAR        : ₹60 / hour
 *   BUS        : ₹150 / hour
 *
 * Billing rules:
 *   - First partial hour is always billed as a full hour.
 *   - Beyond the first hour, every started 30-minute block is billed as half an hour.
 *   - Minimum charge = 1 hour rate.
 */
public interface FeeCalculationStrategy {
    BigDecimal calculate(VehicleType vehicleType, long durationMinutes);
}

@Component
class HourlyFeeStrategy implements FeeCalculationStrategy {

    @Value("${parking.fee.motorcycle:20}")
    private int motorcycleRate;

    @Value("${parking.fee.car:60}")
    private int carRate;

    @Value("${parking.fee.bus:150}")
    private int busRate;

    @Override
    public BigDecimal calculate(VehicleType vehicleType, long durationMinutes) {
        BigDecimal hourlyRate = getHourlyRate(vehicleType);

        if (durationMinutes <= 0) {
            return hourlyRate; // minimum charge
        }

        // Convert duration to hours, rounding UP every started 30-min block
        // e.g. 65 min → 1.5 hours → 1.5 * rate
        long thirtyMinBlocks = (durationMinutes + 29) / 30; // ceiling division by 30
        BigDecimal billableHours = BigDecimal.valueOf(thirtyMinBlocks)
                .divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);

        // Minimum 1 hour
        if (billableHours.compareTo(BigDecimal.ONE) < 0) {
            billableHours = BigDecimal.ONE;
        }

        return hourlyRate.multiply(billableHours).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal getHourlyRate(VehicleType type) {
        return switch (type) {
            case MOTORCYCLE -> BigDecimal.valueOf(motorcycleRate);
            case CAR        -> BigDecimal.valueOf(carRate);
            case BUS        -> BigDecimal.valueOf(busRate);
        };
    }
}
