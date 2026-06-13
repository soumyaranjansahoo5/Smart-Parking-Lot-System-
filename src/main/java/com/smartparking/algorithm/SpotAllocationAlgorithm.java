package com.smartparking.algorithm;

import com.smartparking.entity.ParkingSpot;
import com.smartparking.enums.SpotSize;
import com.smartparking.exception.NoSpotAvailableException;
import com.smartparking.repository.ParkingSpotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Spot Allocation Algorithm — Nearest-First Strategy.
 *
 * Priority order:
 *  1. Lowest floor number (Ground Floor preferred)
 *  2. Lowest spot code (lexicographic, which maps to entry-proximity)
 *
 * The database query uses PESSIMISTIC_WRITE lock on the selected rows so that
 * under high concurrency no two threads can allocate the same spot.
 *
 * The interface allows swapping in other strategies (e.g. load-balance across
 * floors, EV-priority, reserved spots) without changing callers.
 */
public interface SpotAllocationAlgorithm {
    ParkingSpot allocate(SpotSize size);
}

@Component
class NearestFirstAllocationStrategy implements SpotAllocationAlgorithm {

    private static final Logger log = LoggerFactory.getLogger(NearestFirstAllocationStrategy.class);

    private final ParkingSpotRepository spotRepository;

    NearestFirstAllocationStrategy(ParkingSpotRepository spotRepository) {
        this.spotRepository = spotRepository;
    }

    @Override
    @Transactional
    public ParkingSpot allocate(SpotSize size) {
        List<ParkingSpot> available = spotRepository.findAvailableBySize(size);

        if (available.isEmpty()) {
            log.warn("No available {} spots", size);
            throw new NoSpotAvailableException("No available parking spot for size: " + size);
        }

        // First result is nearest (ordered by floor ASC, spotCode ASC in the query)
        ParkingSpot spot = available.get(0);
        spot.setAvailable(false);
        spotRepository.save(spot);

        log.info("Allocated spot {} (floor {}) for size {}", spot.getSpotCode(),
                spot.getFloor().getFloorNumber(), size);
        return spot;
    }
}
