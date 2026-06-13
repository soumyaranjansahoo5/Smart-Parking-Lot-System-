package com.smartparking.service;

import com.smartparking.algorithm.FeeCalculationStrategy;
import com.smartparking.algorithm.SpotAllocationAlgorithm;
import com.smartparking.dto.ParkingDtos.*;
import com.smartparking.entity.ParkingSpot;
import com.smartparking.entity.ParkingTicket;
import com.smartparking.entity.Vehicle;
import com.smartparking.enums.SpotSize;
import com.smartparking.enums.TicketStatus;
import com.smartparking.exception.InvalidOperationException;
import com.smartparking.exception.TicketNotFoundException;
import com.smartparking.exception.VehicleAlreadyParkedException;
import com.smartparking.repository.ParkingSpotRepository;
import com.smartparking.repository.ParkingTicketRepository;
import com.smartparking.repository.VehicleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class ParkingService {

    private static final Logger log = LoggerFactory.getLogger(ParkingService.class);

    private final VehicleRepository vehicleRepository;
    private final ParkingTicketRepository ticketRepository;
    private final ParkingSpotRepository spotRepository;
    private final SpotAllocationAlgorithm allocationAlgorithm;
    private final FeeCalculationStrategy feeStrategy;

    private final AtomicLong ticketCounter = new AtomicLong(0);

    public ParkingService(VehicleRepository vehicleRepository,
                          ParkingTicketRepository ticketRepository,
                          ParkingSpotRepository spotRepository,
                          SpotAllocationAlgorithm allocationAlgorithm,
                          FeeCalculationStrategy feeStrategy) {
        this.vehicleRepository = vehicleRepository;
        this.ticketRepository = ticketRepository;
        this.spotRepository = spotRepository;
        this.allocationAlgorithm = allocationAlgorithm;
        this.feeStrategy = feeStrategy;
    }

    // ─── CHECK-IN ────────────────────────────────────────────────────────

    @Transactional
    public CheckInResponse checkIn(CheckInRequest request) {
        String plate = request.getLicensePlate().toUpperCase();

        // Prevent double check-in
        ticketRepository.findByLicensePlateAndStatus(plate, TicketStatus.ACTIVE)
                .ifPresent(t -> {
                    throw new VehicleAlreadyParkedException(
                            "Vehicle " + plate + " is already parked (ticket: " + t.getTicketNumber() + ")");
                });

        // Get or register vehicle
        Vehicle vehicle = vehicleRepository.findByLicensePlate(plate)
                .orElseGet(() -> vehicleRepository.save(Vehicle.builder()
                        .licensePlate(plate)
                        .type(request.getVehicleType())
                        .ownerName(request.getOwnerName())
                        .build()));

        // Allocate spot (algorithm handles locking + availability check)
        SpotSize required = SpotSize.fromVehicleType(request.getVehicleType());
        ParkingSpot spot = allocationAlgorithm.allocate(required);

        // Create ticket
        String ticketNum = generateTicketNumber();
        ParkingTicket ticket = ParkingTicket.builder()
                .ticketNumber(ticketNum)
                .vehicle(vehicle)
                .licensePlate(plate)
                .spot(spot)
                .checkInTime(LocalDateTime.now())
                .status(TicketStatus.ACTIVE)
                .build();
        ticketRepository.save(ticket);

        log.info("Check-in: {} → spot {} (ticket {})", plate, spot.getSpotCode(), ticketNum);

        return CheckInResponse.builder()
                .ticketNumber(ticketNum)
                .licensePlate(plate)
                .vehicleType(request.getVehicleType())
                .spotCode(spot.getSpotCode())
                .floorNumber(spot.getFloor().getFloorNumber())
                .floorName(spot.getFloor().getName())
                .checkInTime(ticket.getCheckInTime())
                .message("Welcome! Your vehicle is parked at spot " + spot.getSpotCode())
                .build();
    }

    // ─── CHECK-OUT ───────────────────────────────────────────────────────

    @Transactional
    public CheckOutResponse checkOut(CheckOutRequest request) {
        ParkingTicket ticket = ticketRepository.findByTicketNumber(request.getTicketNumber())
                .orElseThrow(() -> new TicketNotFoundException(
                        "Ticket not found: " + request.getTicketNumber()));

        if (ticket.getStatus() == TicketStatus.COMPLETED) {
            throw new InvalidOperationException(
                    "Ticket " + request.getTicketNumber() + " has already been checked out.");
        }

        LocalDateTime checkOut = LocalDateTime.now();
        long durationMinutes = ChronoUnit.MINUTES.between(ticket.getCheckInTime(), checkOut);

        BigDecimal fee = feeStrategy.calculate(ticket.getVehicle().getType(), durationMinutes);

        // Update ticket
        ticket.setCheckOutTime(checkOut);
        ticket.setDurationMinutes(durationMinutes);
        ticket.setFee(fee);
        ticket.setStatus(TicketStatus.COMPLETED);
        ticketRepository.save(ticket);

        // Free the spot
        ParkingSpot spot = ticket.getSpot();
        spot.setAvailable(true);
        spotRepository.save(spot);

        log.info("Check-out: {} from spot {} — {} min — ₹{}",
                ticket.getLicensePlate(), spot.getSpotCode(), durationMinutes, fee);

        return CheckOutResponse.builder()
                .ticketNumber(ticket.getTicketNumber())
                .licensePlate(ticket.getLicensePlate())
                .vehicleType(ticket.getVehicle().getType())
                .spotCode(spot.getSpotCode())
                .floorNumber(spot.getFloor().getFloorNumber())
                .checkInTime(ticket.getCheckInTime())
                .checkOutTime(checkOut)
                .durationMinutes(durationMinutes)
                .durationFormatted(formatDuration(durationMinutes))
                .fee(fee)
                .message("Thank you! Please pay ₹" + fee)
                .build();
    }

    // ─── AVAILABILITY ────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability() {
        long motorcycle = spotRepository.countAvailableBySize(SpotSize.MOTORCYCLE);
        long car = spotRepository.countAvailableBySize(SpotSize.CAR);
        long bus = spotRepository.countAvailableBySize(SpotSize.BUS);

        return AvailabilityResponse.builder()
                .availableMotorcycleSpots(motorcycle)
                .availableCarSpots(car)
                .availableBusSpots(bus)
                .totalAvailable(motorcycle + car + bus)
                .build();
    }

    // ─── TICKET DETAILS ──────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public TicketDetailsResponse getTicket(String ticketNumber) {
        ParkingTicket ticket = ticketRepository.findByTicketNumber(ticketNumber)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found: " + ticketNumber));
        return toTicketDetails(ticket);
    }

    // ─── VEHICLE HISTORY ─────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public VehicleHistoryResponse getVehicleHistory(String licensePlate) {
        Vehicle vehicle = vehicleRepository.findByLicensePlate(licensePlate.toUpperCase())
                .orElseThrow(() -> new TicketNotFoundException("No record for vehicle: " + licensePlate));

        List<ParkingTicket> tickets = ticketRepository
                .findByLicensePlateOrderByCheckInTimeDesc(licensePlate.toUpperCase());

        BigDecimal totalFees = tickets.stream()
                .filter(t -> t.getFee() != null)
                .map(ParkingTicket::getFee)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return VehicleHistoryResponse.builder()
                .licensePlate(vehicle.getLicensePlate())
                .vehicleType(vehicle.getType())
                .ownerName(vehicle.getOwnerName())
                .tickets(tickets.stream().map(this::toTicketDetails).collect(Collectors.toList()))
                .totalVisits(tickets.size())
                .totalFeesPaid(totalFees)
                .build();
    }

    // ─── DASHBOARD ───────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        BigDecimal todayRevenue = ticketRepository.totalRevenueBetween(startOfDay, endOfDay);

        return DashboardResponse.builder()
                .activeTickets(ticketRepository.countByStatus(TicketStatus.ACTIVE))
                .completedTickets(ticketRepository.countByStatus(TicketStatus.COMPLETED))
                .todayRevenue(todayRevenue != null ? todayRevenue : BigDecimal.ZERO)
                .availability(getAvailability())
                .build();
    }

    // ─── ACTIVE TICKETS ───────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<TicketDetailsResponse> getActiveTickets() {
        return ticketRepository.findByStatus(TicketStatus.ACTIVE)
                .stream().map(this::toTicketDetails).collect(Collectors.toList());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────

    private TicketDetailsResponse toTicketDetails(ParkingTicket t) {
        return TicketDetailsResponse.builder()
                .ticketNumber(t.getTicketNumber())
                .licensePlate(t.getLicensePlate())
                .vehicleType(t.getVehicle().getType())
                .ownerName(t.getVehicle().getOwnerName())
                .spotCode(t.getSpot().getSpotCode())
                .floorNumber(t.getSpot().getFloor().getFloorNumber())
                .status(t.getStatus().name())
                .checkInTime(t.getCheckInTime())
                .checkOutTime(t.getCheckOutTime())
                .durationMinutes(t.getDurationMinutes())
                .fee(t.getFee())
                .build();
    }

    private String generateTicketNumber() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        return String.format("TKT-%s-%05d", date, ticketCounter.incrementAndGet());
    }

    private String formatDuration(long minutes) {
        long hours = minutes / 60;
        long mins = minutes % 60;
        if (hours == 0) return mins + " min";
        return hours + "h " + mins + "m";
    }
}
