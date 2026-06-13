🚗 Smart Parking Lot System — Spring Boot


A fully-featured Smart Parking Lot backend implementing low-level design principles: automatic spot allocation, concurrent check-in/check-out, real-time availability, and dynamic fee calculation.

---

## Architecture

```
┌─────────────────────────────────────────────────────┐
│                  REST Controllers                    │
│   AuthController   │      ParkingController          │
└────────────────────┼─────────────────────────────────┘
                     │
┌────────────────────▼─────────────────────────────────┐
│                  ParkingService                       │
│  checkIn() │ checkOut() │ availability() │ dashboard()│
└──────┬─────────────┬────────────────────┬────────────┘
       │             │                    │
┌──────▼──────┐ ┌────▼──────────┐ ┌──────▼─────────┐
│  Allocation │ │  Fee Strategy │ │  Repositories  │
│  Algorithm  │ │  (Hourly)     │ │  JPA / H2 DB   │
│ (Nearest-1st│ │               │ │                │
└─────────────┘ └───────────────┘ └────────────────┘
```

### Design Patterns Used
- **Strategy Pattern** — `SpotAllocationAlgorithm` and `FeeCalculationStrategy` interfaces allow swapping algorithms without changing callers
- **Optimistic Locking** — `@Version` on `ParkingSpot` prevents double-allocation under concurrency
- **Pessimistic Locking** — `PESSIMISTIC_WRITE` on the spot-query query adds DB-level row lock during allocation
- **Template Method** — `DataInitializer` seeds floors/spots on startup

---

## Data Model

```
Floor (1) ──< ParkingSpot (N)
                    │
                    └── ParkingTicket (N) >── Vehicle (1)
```

| Table | Key columns |
|---|---|
| `floors` | id, floor_number, name |
| `parking_spots` | id, spot_code, size (MOTORCYCLE/CAR/BUS), available, floor_id, **version** |
| `vehicles` | id, license_plate (unique), type, owner_name |
| `parking_tickets` | id, ticket_number, vehicle_id, spot_id, check_in_time, check_out_time, status, fee, duration_minutes |

---

## Spot Allocation Algorithm

**Strategy: Nearest-First**

1. Query available spots filtered by required `SpotSize`, ordered by `floor_number ASC, spot_code ASC`
2. Take the first result (ground floor, nearest entry)
3. Mark `available = false` within the same transaction (pessimistic write lock)

Vehicle → Required Spot Size mapping:
- `MOTORCYCLE` → `MOTORCYCLE` spot
- `CAR` → `CAR` spot
- `BUS` → `BUS` spot

---

## Fee Calculation

| Vehicle | Rate |
|---|---|
| Motorcycle | ₹20 / hour |
| Car | ₹60 / hour |
| Bus | ₹150 / hour |

**Billing rules:**
- Every started 30-minute block is billed as half an hour
- Minimum charge = 1 full hour
- Examples: 45 min → 1h → ₹60 (car) | 61 min → 1.5h → ₹90 (car) | 90 min → 1.5h → ₹90 (car)

---

## Concurrency Handling

Two mechanisms protect against race conditions when multiple vehicles arrive simultaneously:

1. **Pessimistic Write Lock** (`@Lock(PESSIMISTIC_WRITE)`) on the spot-selection query — no two transactions can read the same available spot at the same time
2. **Optimistic Locking** (`@Version` field on `ParkingSpot`) — if two transactions somehow both read and try to update the same spot, one will get `ObjectOptimisticLockingFailureException` (returned as HTTP 409, client should retry)

---

## Getting Started

```bash
mvn clean install
mvn spring-boot:run
```

Server starts at `http://localhost:8080`

**H2 Console (dev):** `http://localhost:8080/h2-console`
- JDBC URL: `jdbc:h2:mem:parkingdb`
- Username: `sa` / Password: *(blank)*

**Default admin:** `admin` / `admin123`

---

## API Reference

### Authentication

```
POST /api/auth/login
{ "username": "admin", "password": "admin123" }
→ { "token": "eyJ...", "type": "Bearer" }
```

Use `Authorization: Bearer <token>` for protected endpoints.

---

### Parking (Public — no auth needed)

#### Vehicle Check-In
```
POST /api/parking/checkin
{
  "licensePlate": "KA01AB1234",
  "vehicleType": "CAR",
  "ownerName": "John Doe"
}
→ 201 { ticketNumber, spotCode, floorNumber, checkInTime, ... }
```

#### Vehicle Check-Out
```
POST /api/parking/checkout
{ "ticketNumber": "TKT-20240601-00001" }
→ 200 { fee, durationMinutes, durationFormatted, checkOutTime, ... }
```

#### Real-Time Availability
```
GET /api/parking/availability
→ 200 { availableMotorcycleSpots, availableCarSpots, availableBusSpots, totalAvailable }
```

#### Ticket Status
```
GET /api/parking/ticket/{ticketNumber}
→ 200 { ticketNumber, status, spotCode, checkInTime, fee, ... }
```

---

### Admin Endpoints (Require JWT)

```
GET  /api/parking/dashboard                    → KPIs: active vehicles, today's revenue, availability
GET  /api/parking/active                       → List of all currently parked vehicles
GET  /api/parking/vehicle/{licensePlate}/history → Full visit history + total fees for a vehicle
```

---

## Error Responses

| HTTP | Scenario |
|---|---|
| 400 | Validation error / already checked out |
| 401 | Wrong credentials |
| 403 | Missing/invalid JWT |
| 404 | Ticket or vehicle not found |
| 409 | Vehicle already parked / No spot available / Concurrency conflict |

---

## Project Structure

```
src/main/java/com/smartparking/
├── SmartParkingApplication.java
├── algorithm/
│   ├── SpotAllocationAlgorithm.java   # Interface + NearestFirstAllocationStrategy
│   └── FeeCalculationStrategy.java    # Interface + HourlyFeeStrategy
├── config/
│   ├── DataInitializer.java           # Seeds 3 floors + 107 spots on startup
│   └── SecurityConfig.java
├── controller/
│   ├── AuthController.java
│   └── ParkingController.java
├── dto/
│   └── ParkingDtos.java
├── entity/
│   ├── Floor.java
│   ├── ParkingSpot.java              # @Version for optimistic locking
│   ├── Vehicle.java
│   └── ParkingTicket.java
├── enums/
│   ├── VehicleType.java
│   ├── SpotSize.java
│   └── TicketStatus.java
├── exception/
│   ├── GlobalExceptionHandler.java
│   └── (5 custom exception classes)
├── repository/
│   ├── FloorRepository.java
│   ├── ParkingSpotRepository.java    # PESSIMISTIC_WRITE lock query
│   ├── VehicleRepository.java
│   └── ParkingTicketRepository.java
├── security/
│   ├── JwtUtils.java
│   ├── JwtAuthenticationFilter.java
│   └── AdminUserDetailsService.java
└── service/
    └── ParkingService.java
```

---

## Sample Postman Flow

1. `POST /api/auth/login` → copy token
2. `GET /api/parking/availability` → check open spots
3. `POST /api/parking/checkin` with plate + vehicle type → save ticket number
4. `GET /api/parking/ticket/{ticketNumber}` → confirm ACTIVE status
5. `POST /api/parking/checkout` with ticket number → get fee
6. `GET /api/parking/dashboard` (with Bearer token) → see today's revenue

---

## License
MIT
