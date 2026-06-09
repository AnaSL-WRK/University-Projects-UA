package ua.tqs.tocanet.sportequipmentrenting.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BookingDisabledItemIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SPERepositoryJpa equipmentRepository;

    @Autowired
    private SPEUserRepository userRepository;

    @Test
    void postBookingWithDisabledItem_throwsIllegalStateException() throws Exception {

        // ---------- ARRANGE ----------

        User u = new User();
        u.setName("Test User");
        u.setEmail("test@test.com");
        u.setPassword("secret123");
        u = userRepository.save(u);

        Equipment eq = new Equipment();
        eq.setName("Bike");
        eq.setDescription("Test item");
        eq.setCategory(EquipmentCategory.CYCLING);
        eq.setHourRate(BigDecimal.TEN);
        eq.setAvailabilityStatus(EquipmentAvailability.UNAVAILABLE);
        eq.setOwnerId(99L);
        eq.setDistrict(District.AVEIRO);
        eq = equipmentRepository.save(eq);

        String body = """
            {
              "equipmentId": %d,
              "userId": %d,
              "startDate": "2025-01-01",
              "endDate": "2025-01-02"
            }
            """.formatted(eq.getId(), u.getId());

        // ---------- ACT + ASSERT ----------

        Exception ex = assertThrows(Exception.class, () ->
            mockMvc.perform(post("/bookings")
                    .with(csrf())
                    .with(user("tester").roles("USER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                .andReturn()
        );

        Throwable root = ex.getCause();
        assertNotNull(root);
        assertTrue(root instanceof IllegalStateException);
        assertEquals(
                "Equipment is not available for booking",
                root.getMessage()
        );
    }
}
