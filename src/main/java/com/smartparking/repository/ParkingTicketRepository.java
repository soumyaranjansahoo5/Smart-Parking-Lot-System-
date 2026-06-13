package com.smartparking.repository;

import com.smartparking.entity.ParkingTicket;
import com.smartparking.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ParkingTicketRepository extends JpaRepository<ParkingTicket, Long> {

    Optional<ParkingTicket> findByTicketNumber(String ticketNumber);

    /** Active ticket for a given plate — to prevent double check-in */
    Optional<ParkingTicket> findByLicensePlateAndStatus(String licensePlate, TicketStatus status);

    List<ParkingTicket> findByLicensePlateOrderByCheckInTimeDesc(String licensePlate);

    List<ParkingTicket> findByStatus(TicketStatus status);

    /** Revenue report between two timestamps */
    @Query("""
        SELECT COALESCE(SUM(t.fee), 0) FROM ParkingTicket t
        WHERE t.status = 'COMPLETED'
          AND t.checkOutTime >= :from
          AND t.checkOutTime <= :to
        """)
    java.math.BigDecimal totalRevenueBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT COUNT(t) FROM ParkingTicket t WHERE t.status = :status")
    long countByStatus(@Param("status") TicketStatus status);
}
