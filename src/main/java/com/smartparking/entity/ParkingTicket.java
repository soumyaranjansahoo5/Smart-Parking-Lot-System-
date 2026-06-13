package com.smartparking.entity;

import com.smartparking.enums.TicketStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "parking_tickets",
       indexes = {
           @Index(name = "idx_ticket_status", columnList = "status"),
           @Index(name = "idx_ticket_plate", columnList = "licensePlate")
       })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ParkingTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String ticketNumber;   // e.g. TKT-20240601-00001

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    /** Denormalised for quick lookup without join */
    @Column(nullable = false)
    private String licensePlate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spot_id", nullable = false)
    private ParkingSpot spot;

    @Column(nullable = false)
    private LocalDateTime checkInTime;

    private LocalDateTime checkOutTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    /** Calculated and stored on checkout */
    private BigDecimal fee;

    /** Duration in minutes, stored on checkout */
    private Long durationMinutes;
}
