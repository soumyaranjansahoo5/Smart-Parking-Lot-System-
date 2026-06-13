package com.smartparking;

import com.smartparking.algorithm.FeeCalculationStrategy;
import com.smartparking.enums.VehicleType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FeeCalculationTest {

    @Autowired
    FeeCalculationStrategy feeStrategy;

    @Test @DisplayName("CAR: 0 min → minimum 1 hour = ₹60")
    void carZeroMinutes() {
        BigDecimal fee = feeStrategy.calculate(VehicleType.CAR, 0);
        assertThat(fee).isEqualByComparingTo("60.00");
    }

    @Test @DisplayName("CAR: 30 min → 1 hour (minimum) = ₹60")
    void carThirtyMinutes() {
        BigDecimal fee = feeStrategy.calculate(VehicleType.CAR, 30);
        assertThat(fee).isEqualByComparingTo("60.00");
    }

    @Test @DisplayName("CAR: 60 min → 1 hour = ₹60")
    void carSixtyMinutes() {
        BigDecimal fee = feeStrategy.calculate(VehicleType.CAR, 60);
        assertThat(fee).isEqualByComparingTo("60.00");
    }

    @Test @DisplayName("CAR: 61 min → 1.5 hours = ₹90")
    void carSixtyOneMinutes() {
        BigDecimal fee = feeStrategy.calculate(VehicleType.CAR, 61);
        assertThat(fee).isEqualByComparingTo("90.00");
    }

    @Test @DisplayName("CAR: 120 min → 2 hours = ₹120")
    void carTwoHours() {
        BigDecimal fee = feeStrategy.calculate(VehicleType.CAR, 120);
        assertThat(fee).isEqualByComparingTo("120.00");
    }

    @Test @DisplayName("MOTORCYCLE: 45 min → 1 hour = ₹20")
    void motorcycleFortyFiveMin() {
        BigDecimal fee = feeStrategy.calculate(VehicleType.MOTORCYCLE, 45);
        assertThat(fee).isEqualByComparingTo("20.00");
    }

    @Test @DisplayName("BUS: 90 min → 1.5 hours = ₹225")
    void busNinetyMinutes() {
        BigDecimal fee = feeStrategy.calculate(VehicleType.BUS, 90);
        assertThat(fee).isEqualByComparingTo("225.00");
    }
}
