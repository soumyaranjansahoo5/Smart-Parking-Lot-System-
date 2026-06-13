package com.smartparking.config;

import com.smartparking.entity.Floor;
import com.smartparking.entity.ParkingSpot;
import com.smartparking.enums.SpotSize;
import com.smartparking.repository.FloorRepository;
import com.smartparking.repository.ParkingSpotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final FloorRepository floorRepository;
    private final ParkingSpotRepository spotRepository;

    public DataInitializer(FloorRepository floorRepository, ParkingSpotRepository spotRepository) {
        this.floorRepository = floorRepository;
        this.spotRepository = spotRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (floorRepository.count() > 0) return;

        log.info("Seeding parking lot: 3 floors...");

        // Floor 1: Ground — mix of all sizes
        Floor f1 = Floor.builder().floorNumber(1).name("Ground Floor").build();
        f1 = floorRepository.save(f1);
        seedFloor(f1, 10, 20, 5);  // 10 motorcycle, 20 car, 5 bus

        // Floor 2: First — mostly cars
        Floor f2 = Floor.builder().floorNumber(2).name("First Floor").build();
        f2 = floorRepository.save(f2);
        seedFloor(f2, 5, 30, 2);

        // Floor 3: Second — compact bikes and cars
        Floor f3 = Floor.builder().floorNumber(3).name("Second Floor").build();
        f3 = floorRepository.save(f3);
        seedFloor(f3, 20, 15, 0);

        log.info("Parking lot seeded. Total spots: {}", spotRepository.count());
    }

    private void seedFloor(Floor floor, int motorcycleCount, int carCount, int busCount) {
        int spotNum = 1;
        for (int i = 0; i < motorcycleCount; i++) {
            spotRepository.save(ParkingSpot.builder()
                    .spotCode(floor.getFloorNumber() + "-M-" + spotNum++)
                    .size(SpotSize.MOTORCYCLE)
                    .floor(floor)
                    .available(true)
                    .build());
        }
        for (int i = 0; i < carCount; i++) {
            spotRepository.save(ParkingSpot.builder()
                    .spotCode(floor.getFloorNumber() + "-C-" + spotNum++)
                    .size(SpotSize.CAR)
                    .floor(floor)
                    .available(true)
                    .build());
        }
        for (int i = 0; i < busCount; i++) {
            spotRepository.save(ParkingSpot.builder()
                    .spotCode(floor.getFloorNumber() + "-B-" + spotNum++)
                    .size(SpotSize.BUS)
                    .floor(floor)
                    .available(true)
                    .build());
        }
    }
}
