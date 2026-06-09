package ua.tqs.tocanet.sportequipmentrenting.integration;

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
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EquipmentFilterIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private SPERepositoryJpa repo;

    // Repositórios dependentes (ordem importa)
    @Autowired
    private SPEBookingRepository bookingRepo;

    @Autowired
    private SPEPaymentRepository paymentRepo;

    @Autowired
    private ObjectMapper mapper;

    @BeforeEach
    void setup() {
        // LIMPEZA SEGURA (FK-safe)
        paymentRepo.deleteAll();   // Payment → Booking
        bookingRepo.deleteAll();   // Booking → Equipment
        repo.deleteAll();          // Equipment

        repo.save(new Equipment(
                "Bola Futebol",
                "Bola oficial",
                EquipmentCategory.FOOTBALL,
                new BigDecimal("5.00"),
                "Brand1",
                "Model1",
                "M",
                1L,
                District.AVEIRO
        ));

        repo.save(new Equipment(
                "Chuteiras Pro",
                "Chuteiras relva",
                EquipmentCategory.FOOTBALL,
                new BigDecimal("15.00"),
                "Brand2",
                "Model2",
                "42",
                1L,
                District.PORTO
        ));

        repo.save(new Equipment(
                "Raquete Ténis",
                "Raquete profissional",
                EquipmentCategory.TENNIS,
                new BigDecimal("8.00"),
                "Brand3",
                "Model3",
                "L",
                2L,
                District.LISBOA
        ));

        repo.save(new Equipment(
                "Capacete BTT",
                "Capacete ciclismo",
                EquipmentCategory.CYCLING,
                new BigDecimal("3.00"),
                "Brand4",
                "Model4",
                "S",
                3L,
                District.AVEIRO
        ));
    }

    // FILTER: CATEGORY
    @Test
    void test_filterByCategory() throws Exception {
        mvc.perform(get("/items?category=FOOTBALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].category", everyItem(is("FOOTBALL"))));
    }

    // FILTER: DISTRICT
    @Test
    void test_filterByDistrict() throws Exception {
        mvc.perform(get("/items?district=AVEIRO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].district", is("AVEIRO")))
                .andExpect(jsonPath("$.content[1].district", is("AVEIRO")));
    }

    // FILTER: MAX PRICE
    @Test
    void test_filterByMaxPrice() throws Exception {
        mvc.perform(get("/items?maxPrice=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].hourRate", everyItem(lessThanOrEqualTo(5.0))));
    }

    // FILTER: SEARCH + CATEGORY
    @Test
    void test_searchAndCategoryTogether() throws Exception {
        mvc.perform(get("/items?search=bola&category=FOOTBALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name", is("Bola Futebol")));
    }

    // FILTER: SEARCH + DISTRICT + PRICE (AND logic)
    @Test
    void test_searchDistrictPrice_ANDMode() throws Exception {
        mvc.perform(get("/items?search=capacete&district=AVEIRO&maxPrice=5&match=AND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name", is("Capacete BTT")));
    }

    // FILTER: OR logic (match=OR)
    @Test
    void test_ORModeMultipleFilters() throws Exception {
        mvc.perform(get("/items?search=bola&category=TENNIS&district=LISBOA&match=OR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].name",
                        containsInAnyOrder("Bola Futebol", "Raquete Ténis")));
    }

    // FILTER: NO MATCH
    @Test
    void test_noResultsWithFilters() throws Exception {
        mvc.perform(get("/items?category=CYCLING&district=PORTO&match=AND"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }
}
