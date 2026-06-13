package com.smartparking.repository;

import com.smartparking.entity.Floor;
import com.smartparking.entity.ParkingSpot;
import com.smartparking.enums.SpotSize;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface ParkingSpotRepository extends JpaRepository<ParkingSpot, Long> {

    /**
     * Find the nearest available spot for a given size, ordered by floor then spotCode.
     * Uses PESSIMISTIC_WRITE lock on the selected row to prevent double-allocation.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM ParkingSpot s
        WHERE s.size = :size AND s.available = true
        ORDER BY s.floor.floorNumber ASC, s.spotCode ASC
        """)
    List<ParkingSpot> findAvailableBySize(@Param("size") SpotSize size);

    /** Availability count per size — used for real-time dashboard */
    @Query("SELECT COUNT(s) FROM ParkingSpot s WHERE s.size = :size AND s.available = true")
    long countAvailableBySize(@Param("size") SpotSize size);

    /** Full availability summary per floor */
    @Query("""
        SELECT s.floor, s.size, COUNT(s), SUM(CASE WHEN s.available = true THEN 1 ELSE 0 END)
        FROM ParkingSpot s
        GROUP BY s.floor, s.size
        ORDER BY s.floor.floorNumber, s.size
        """)
    List<Object[]> availabilitySummary();

    List<ParkingSpot> findByFloor(Floor floor);
}
