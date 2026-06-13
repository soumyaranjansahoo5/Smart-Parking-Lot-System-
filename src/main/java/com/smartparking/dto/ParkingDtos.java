package com.smartparking.dto;

import com.smartparking.enums.VehicleType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

// ─── Check-In ────────────────────────────────────────────────────────────────

public class ParkingDtos {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CheckInRequest {

        @NotBlank(message = "License plate is required")
        @Pattern(regexp = "^[A-Z0-9\\-]{3,15}$",
                 message = "License plate must be 3-15 alphanumeric characters (uppercase, hyphens allowed)")
        private String licensePlate;

        @NotNull(message = "Vehicle type is required")
        private VehicleType vehicleType;

        private String ownerName;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CheckInResponse {
        private String ticketNumber;
        private String licensePlate;
        private VehicleType vehicleType;
        private String spotCode;
        private int floorNumber;
        private String floorName;
        private LocalDateTime checkInTime;
        private String message;
    }

    // ─── Check-Out ───────────────────────────────────────────────────────

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CheckOutRequest {

        @NotBlank(message = "Ticket number is required")
        private String ticketNumber;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class CheckOutResponse {
        private String ticketNumber;
        private String licensePlate;
        private VehicleType vehicleType;
        private String spotCode;
        private int floorNumber;
        private LocalDateTime checkInTime;
        private LocalDateTime checkOutTime;
        private long durationMinutes;
        private String durationFormatted;
        private BigDecimal fee;
        private String message;
    }

    // ─── Availability ────────────────────────────────────────────────────

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class AvailabilityResponse {
        private long availableMotorcycleSpots;
        private long availableCarSpots;
        private long availableBusSpots;
        private long totalAvailable;
        private List<FloorAvailability> byFloor;
    }

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class FloorAvailability {
        private int floorNumber;
        private String floorName;
        private Map<String, Long> available;   // size -> count
        private Map<String, Long> total;
    }

    // ─── Ticket Details ──────────────────────────────────────────────────

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class TicketDetailsResponse {
        private String ticketNumber;
        private String licensePlate;
        private VehicleType vehicleType;
        private String ownerName;
        private String spotCode;
        private int floorNumber;
        private String status;
        private LocalDateTime checkInTime;
        private LocalDateTime checkOutTime;
        private Long durationMinutes;
        private BigDecimal fee;
    }

    // ─── Vehicle History ─────────────────────────────────────────────────

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class VehicleHistoryResponse {
        private String licensePlate;
        private VehicleType vehicleType;
        private String ownerName;
        private List<TicketDetailsResponse> tickets;
        private int totalVisits;
        private BigDecimal totalFeesPaid;
    }

    // ─── Dashboard / Revenue ─────────────────────────────────────────────

    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    public static class DashboardResponse {
        private long activeTickets;
        private long completedTickets;
        private BigDecimal todayRevenue;
        private AvailabilityResponse availability;
    }
}
