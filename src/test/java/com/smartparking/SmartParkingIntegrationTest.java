package com.smartparking;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartparking.dto.ParkingDtos.*;
import com.smartparking.enums.VehicleType;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SmartParkingIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private static String ticketNumber;
    private static String adminToken;

    // ─── Auth ────────────────────────────────────────────────────────────

    @Test @Order(1)
    @DisplayName("POST /api/auth/login — admin login returns JWT")
    void adminLogin() throws Exception {
        String body = """
                {"username":"admin","password":"admin123"}
                """;
        MvcResult r = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        adminToken = objectMapper.readTree(r.getResponse().getContentAsString())
                .get("token").asText();
    }

    @Test @Order(2)
    @DisplayName("POST /api/auth/login — wrong password returns 401")
    void loginBadCredentials() throws Exception {
        String body = """
                {"username":"admin","password":"wrong"}
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    // ─── Availability (public) ────────────────────────────────────────────

    @Test @Order(3)
    @DisplayName("GET /api/parking/availability — returns spot counts")
    void getAvailability() throws Exception {
        mockMvc.perform(get("/api/parking/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableCarSpots").isNumber())
                .andExpect(jsonPath("$.availableMotorcycleSpots").isNumber())
                .andExpect(jsonPath("$.availableBusSpots").isNumber())
                .andExpect(jsonPath("$.totalAvailable").isNumber());
    }

    // ─── Check-In ─────────────────────────────────────────────────────────

    @Test @Order(4)
    @DisplayName("POST /api/parking/checkin — CAR check-in succeeds")
    void checkIn() throws Exception {
        CheckInRequest req = new CheckInRequest("KA01AB1234", VehicleType.CAR, "Soumya");
        MvcResult r = mockMvc.perform(post("/api/parking/checkin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketNumber").isNotEmpty())
                .andExpect(jsonPath("$.spotCode").isNotEmpty())
                .andExpect(jsonPath("$.floorNumber").value(1))
                .andReturn();

        ticketNumber = objectMapper.readTree(r.getResponse().getContentAsString())
                .get("ticketNumber").asText();
    }

    @Test @Order(5)
    @DisplayName("POST /api/parking/checkin — duplicate plate returns 409")
    void checkInDuplicate() throws Exception {
        CheckInRequest req = new CheckInRequest("KA01AB1234", VehicleType.CAR, null);
        mockMvc.perform(post("/api/parking/checkin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict());
    }

    @Test @Order(6)
    @DisplayName("POST /api/parking/checkin — MOTORCYCLE check-in succeeds")
    void checkInMotorcycle() throws Exception {
        CheckInRequest req = new CheckInRequest("MH12XY5678", VehicleType.MOTORCYCLE, null);
        mockMvc.perform(post("/api/parking/checkin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.spotCode", containsString("-M-")));
    }

    @Test @Order(7)
    @DisplayName("POST /api/parking/checkin — invalid plate returns 400")
    void checkInInvalidPlate() throws Exception {
        CheckInRequest req = new CheckInRequest("invalid plate!", VehicleType.CAR, null);
        mockMvc.perform(post("/api/parking/checkin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").isNotEmpty());
    }

    // ─── Ticket Lookup ────────────────────────────────────────────────────

    @Test @Order(8)
    @DisplayName("GET /api/parking/ticket/{id} — returns ticket details")
    void getTicket() throws Exception {
        mockMvc.perform(get("/api/parking/ticket/" + ticketNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketNumber").value(ticketNumber))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test @Order(9)
    @DisplayName("GET /api/parking/ticket/UNKNOWN — returns 404")
    void getTicketNotFound() throws Exception {
        mockMvc.perform(get("/api/parking/ticket/TKT-UNKNOWN"))
                .andExpect(status().isNotFound());
    }

    // ─── Check-Out ────────────────────────────────────────────────────────

    @Test @Order(10)
    @DisplayName("POST /api/parking/checkout — succeeds and returns fee")
    void checkOut() throws Exception {
        CheckOutRequest req = new CheckOutRequest(ticketNumber);
        mockMvc.perform(post("/api/parking/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fee").isNumber())
                .andExpect(jsonPath("$.durationMinutes").isNumber())
                .andExpect(jsonPath("$.checkOutTime").isNotEmpty());
    }

    @Test @Order(11)
    @DisplayName("POST /api/parking/checkout — already checked out returns 400")
    void checkOutAlreadyDone() throws Exception {
        CheckOutRequest req = new CheckOutRequest(ticketNumber);
        mockMvc.perform(post("/api/parking/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ─── Admin Endpoints ─────────────────────────────────────────────────

    @Test @Order(12)
    @DisplayName("GET /api/parking/dashboard — requires auth")
    void dashboardUnauthorized() throws Exception {
        mockMvc.perform(get("/api/parking/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test @Order(13)
    @DisplayName("GET /api/parking/dashboard — admin returns KPIs")
    void dashboardAuthorized() throws Exception {
        mockMvc.perform(get("/api/parking/dashboard")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTickets").isNumber())
                .andExpect(jsonPath("$.completedTickets").isNumber())
                .andExpect(jsonPath("$.todayRevenue").isNumber());
    }

    @Test @Order(14)
    @DisplayName("GET /api/parking/active — admin sees active tickets")
    void activeTickets() throws Exception {
        mockMvc.perform(get("/api/parking/active")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test @Order(15)
    @DisplayName("GET /api/parking/vehicle/{plate}/history — admin sees history")
    void vehicleHistory() throws Exception {
        mockMvc.perform(get("/api/parking/vehicle/KA01AB1234/history")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVisits").value(greaterThan(0)))
                .andExpect(jsonPath("$.tickets").isArray());
    }
}
