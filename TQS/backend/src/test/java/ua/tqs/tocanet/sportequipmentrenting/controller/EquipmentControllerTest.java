package ua.tqs.tocanet.sportequipmentrenting.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.test.web.servlet.MockMvc;

import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;

// Ajusta estes imports para os repositórios reais do teu projeto:
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EquipmentControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SPERepositoryJpa repo;

    @Autowired
    private SPEBookingRepository bookingRepo;

    @Autowired
    private SPEPaymentRepository paymentRepo;

    @Autowired
    private ObjectMapper mapper;

    @BeforeEach
    void setup() {
        if (paymentRepo != null) {
            paymentRepo.deleteAll();
        }
        bookingRepo.deleteAll();
        repo.deleteAll();

        repo.save(new Equipment(
                "Bola Teste",
                "Bola de futebol para teste",
                EquipmentCategory.FOOTBALL,
                new BigDecimal("5.00"),
                "BrandA",
                "ModelA",
                "M",
                1L,
                District.AVEIRO
        ));

        repo.save(new Equipment(
                "Prancha Surf",
                "Surf board azul",
                EquipmentCategory.SURFING,
                new BigDecimal("10.00"),
                "BrandB",
                "ModelB",
                "L",
                2L,
                District.PORTO
        ));
    }

    @Test
    void test_getAllItems() throws Exception {
        mvc.perform(get("/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)));
    }

    @Test
    void test_searchByName() throws Exception {
        mvc.perform(get("/items?search=bola"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name", is("Bola Teste")));
    }

    @Test
    void test_searchByDescription() throws Exception {
        mvc.perform(get("/items?search=futebol"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].description", containsString("futebol")));
    }

    @Test
    void test_searchReturnsEmpty() throws Exception {
        mvc.perform(get("/items?search=inexistente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void test_paginationWorks() throws Exception {
        mvc.perform(get("/items?page=0&size=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalPages", is(2)));
    }

    @Test
    void test_searchAndPaginationTogether() throws Exception {
        mvc.perform(get("/items?search=bola&page=0&size=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name", is("Bola Teste")));
    }
}
