package com.smartparking.controller;

import com.smartparking.dto.ParkingDtos.*;
import com.smartparking.service.ParkingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    private final ParkingService parkingService;

    public ParkingController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    /**
     * POST /api/parking/checkin
     * Public — called by gate terminal when a vehicle enters.
     */
    @PostMapping("/checkin")
    public ResponseEntity<CheckInResponse> checkIn(@Valid @RequestBody CheckInRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parkingService.checkIn(request));
    }

    /**
     * POST /api/parking/checkout
     * Public — called by gate terminal when a vehicle exits.
     */
    @PostMapping("/checkout")
    public ResponseEntity<CheckOutResponse> checkOut(@Valid @RequestBody CheckOutRequest request) {
        return ResponseEntity.ok(parkingService.checkOut(request));
    }

    /**
     * GET /api/parking/availability
     * Public — real-time spot availability (can be shown on entry signage).
     */
    @GetMapping("/availability")
    public ResponseEntity<AvailabilityResponse> availability() {
        return ResponseEntity.ok(parkingService.getAvailability());
    }

    /**
     * GET /api/parking/ticket/{ticketNumber}
     * Public — allows drivers to check their ticket status.
     */
    @GetMapping("/ticket/{ticketNumber}")
    public ResponseEntity<TicketDetailsResponse> getTicket(@PathVariable String ticketNumber) {
        return ResponseEntity.ok(parkingService.getTicket(ticketNumber));
    }

    /**
     * GET /api/parking/vehicle/{licensePlate}/history
     * Protected (ADMIN) — full visit history for a vehicle.
     */
    @GetMapping("/vehicle/{licensePlate}/history")
    public ResponseEntity<VehicleHistoryResponse> vehicleHistory(
            @PathVariable String licensePlate) {
        return ResponseEntity.ok(parkingService.getVehicleHistory(licensePlate));
    }

    /**
     * GET /api/parking/active
     * Protected (ADMIN) — all currently parked vehicles.
     */
    @GetMapping("/active")
    public ResponseEntity<List<TicketDetailsResponse>> activeTickets() {
        return ResponseEntity.ok(parkingService.getActiveTickets());
    }

    /**
     * GET /api/parking/dashboard
     * Protected (ADMIN) — KPIs: active vehicles, revenue, availability.
     */
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> dashboard() {
        return ResponseEntity.ok(parkingService.getDashboard());
    }
}
