package ua.tqs.tocanet.sportequipmentrenting.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ua.tqs.tocanet.sportequipmentrenting.auth.JwtUtil;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;
import ua.tqs.tocanet.sportequipmentrenting.service.EquipmentService;
import ua.tqs.tocanet.sportequipmentrenting.service.NotificationService;

import java.math.BigDecimal;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
    controllers = EquipmentController.class,
    excludeAutoConfiguration = SecurityAutoConfiguration.class
)
class EquipmentControllerValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    // ===== Controller dependencies =====
    @MockitoBean
    private SPERepositoryJpa repo;

    @MockitoBean
    private EquipmentService equipmentService;

    @MockitoBean
    private SPEBookingRepository bookingRepository;

    @MockitoBean
    private NotificationService notificationService;

    // ===== JWT filter dependencies =====
    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private SPEUserRepository userRepository;

    @Test
    void createItem_missingName_returns400() throws Exception {
        Map<String, Object> body = Map.of(
                "description", "Desc válida",
                "category", EquipmentCategory.FOOTBALL,
                "hourRate", new BigDecimal("5.00"),
                "availabilityStatus", EquipmentAvailability.AVAILABLE,
                "ownerId", 1L,
                "district", District.AVEIRO
        );

        mockMvc.perform(post("/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createItem_missingDescription_returns400() throws Exception {
        Map<String, Object> body = Map.of(
                "name", "Bola",
                "category", EquipmentCategory.FOOTBALL,
                "hourRate", new BigDecimal("5.00"),
                "availabilityStatus", EquipmentAvailability.AVAILABLE,
                "ownerId", 1L,
                "district", District.AVEIRO
        );

        mockMvc.perform(post("/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createItem_missingCategory_returns400() throws Exception {
        Map<String, Object> body = Map.of(
                "name", "Bola",
                "description", "Desc",
                "hourRate", new BigDecimal("5.00"),
                "availabilityStatus", EquipmentAvailability.AVAILABLE,
                "ownerId", 1L,
                "district", District.AVEIRO
        );

        mockMvc.perform(post("/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createItem_missingHourRate_returns400() throws Exception {
        Map<String, Object> body = Map.of(
                "name", "Bola",
                "description", "Desc",
                "category", EquipmentCategory.FOOTBALL,
                "availabilityStatus", EquipmentAvailability.AVAILABLE,
                "ownerId", 1L,
                "district", District.AVEIRO
        );

        mockMvc.perform(post("/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createItem_missingOwnerId_returns400() throws Exception {
        Map<String, Object> body = Map.of(
                "name", "Bola",
                "description", "Desc",
                "category", EquipmentCategory.FOOTBALL,
                "hourRate", new BigDecimal("5.00"),
                "availabilityStatus", EquipmentAvailability.AVAILABLE,
                "district", District.AVEIRO
        );

        mockMvc.perform(post("/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createItem_missingDistrict_returns400() throws Exception {
        Map<String, Object> body = Map.of(
                "name", "Bola",
                "description", "Desc",
                "category", EquipmentCategory.FOOTBALL,
                "hourRate", new BigDecimal("5.00"),
                "availabilityStatus", EquipmentAvailability.AVAILABLE,
                "ownerId", 1L
        );

        mockMvc.perform(post("/items")
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }
}
