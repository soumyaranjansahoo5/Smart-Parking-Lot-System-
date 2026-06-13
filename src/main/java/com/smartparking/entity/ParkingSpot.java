package com.smartparking.entity;

import com.smartparking.enums.SpotSize;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "parking_spots",
       indexes = {
           @Index(name = "idx_spot_available_size", columnList = "available,size"),
           @Index(name = "idx_spot_code", columnList = "spotCode", unique = true)
       })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ParkingSpot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Human-readable code like "1-C-5" (floor-type-num) */
    @Column(nullable = false, unique = true)
    private String spotCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpotSize size;

    @Column(nullable = false)
    private boolean available;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "floor_id", nullable = false)
    private Floor floor;

    @Version
    private Long version; // optimistic locking for concurrency
}
