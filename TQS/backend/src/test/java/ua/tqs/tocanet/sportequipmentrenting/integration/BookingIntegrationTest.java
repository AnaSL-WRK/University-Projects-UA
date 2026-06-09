package ua.tqs.tocanet.sportequipmentrenting.integration;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.District;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentCategory;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEPaymentRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@AutoConfigureTestDatabase(replace = Replace.ANY)
class BookingIntegrationTest {

    @Autowired private MockMvc mvc;

    @Autowired private SPERepositoryJpa equipmentRepo;
    @Autowired private SPEUserRepository userRepo;
    @Autowired private SPEBookingRepository bookingRepo;
    @Autowired private SPEPaymentRepository paymentRepo;

    @Autowired private PasswordEncoder passwordEncoder;

    private Equipment equipment;
    private User renter;
    private User owner;

    private Booking booking;
    private MockHttpServletRequestBuilder cancelBookingPath;

    @BeforeEach
    void setUp() {
        // --- cria owner ---
        owner = new User();
        owner.setName("Owner");
        owner.setEmail("owner+" + UUID.randomUUID() + "@example.com");
        owner.setPassword(passwordEncoder.encode("password"));
        owner.setOwner(true);
        owner.setRenter(false);
        owner.setAdmin(false);
        owner = userRepo.save(owner);

        // --- cria equipment ---
        equipment = new Equipment();
        equipment.setName("Bike");
        equipment.setDescription("Nice bike");
        equipment.setCategory(EquipmentCategory.CYCLING);
        equipment.setDistrict(District.AVEIRO);
        equipment.setOwnerId(owner.getId());
        equipment.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);
        equipment.setHourRate(BigDecimal.valueOf(10));
        equipment = equipmentRepo.save(equipment);

        // --- cria renter ---
        renter = new User();
        renter.setName("Tester");
        renter.setEmail("tester+" + UUID.randomUUID() + "@example.com");
        renter.setPassword(passwordEncoder.encode("password"));
        renter.setOwner(false);
        renter.setRenter(true);
        renter.setAdmin(false);
        renter = userRepo.save(renter);

        booking = null;
        cancelBookingPath = null;
    }

    @AfterEach
    void tearDown() {
        // ORDEM CORRETA DE LIMPEZA (FK-safe)
        paymentRepo.deleteAll();
        bookingRepo.deleteAll();
        equipmentRepo.deleteAll();
        userRepo.deleteAll();
    }

    private Booking seedBooking(LocalDate start, LocalDate end, BookingStatus status) {
        Booking b = new Booking();
        b.setEquipment(equipment);
        b.setRenter(renter);
        b.setStartDate(start);
        b.setEndDate(end);
        b.setStatus(status);

        b = bookingRepo.save(b);

        cancelBookingPath = delete("/bookings/{id}", b.getId())
                .contentType(MediaType.APPLICATION_JSON);

        return b;
    }

    @Test
    void fullFlow_createBooking_returns201() throws Exception {
        String json = """
        {"equipmentId": %d, "userId": %d, "startDate": "2025-12-10", "endDate":"2025-12-12"}
        """.formatted(equipment.getId(), renter.getId());

        mvc.perform(post("/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void cancelBooking_ShouldReturn204_WhenSuccess() throws Exception {
        booking = seedBooking(
                LocalDate.of(2025, 12, 10),
                LocalDate.of(2025, 12, 12),
                BookingStatus.PENDING
        );

        mvc.perform(cancelBookingPath.param("userId", String.valueOf(renter.getId())))
                .andExpect(status().isNoContent());

        Booking cancelledBooking = bookingRepo.findById(booking.getId()).orElseThrow();
        assertEquals(BookingStatus.CANCELLED, cancelledBooking.getStatus());
    }

    @Test
    void cancelBooking_ShouldReturn400_WhenUserIDIsNull() throws Exception {
        booking = seedBooking(
                LocalDate.of(2025, 12, 10),
                LocalDate.of(2025, 12, 12),
                BookingStatus.PENDING
        );

        mvc.perform(cancelBookingPath)
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancelBooking_ShouldReturn403_WhenBookingIsNotFromTheUser() throws Exception {
        booking = seedBooking(
                LocalDate.of(2025, 12, 10),
                LocalDate.of(2025, 12, 12),
                BookingStatus.PENDING
        );

        User anotherRenter = new User();
        anotherRenter.setName("AnotherTester");
        anotherRenter.setEmail("another+" + UUID.randomUUID() + "@example.com");
        anotherRenter.setPassword(passwordEncoder.encode("password"));
        anotherRenter.setOwner(false);
        anotherRenter.setRenter(true);
        anotherRenter.setAdmin(false);
        anotherRenter = userRepo.save(anotherRenter);

        mvc.perform(cancelBookingPath.param("userId", String.valueOf(anotherRenter.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void cancelBooking_ShouldReturn404_WhenBookingNotFound() throws Exception {
        long nonExistentBookingId = Long.MAX_VALUE;

        mvc.perform(delete("/bookings/{id}", nonExistentBookingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .param("userId", String.valueOf(renter.getId())))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelBooking_ShouldReturn409_WhenBookingAlreadyCancelled() throws Exception {
        booking = seedBooking(
                LocalDate.of(2025, 12, 10),
                LocalDate.of(2025, 12, 12),
                BookingStatus.CANCELLED
        );

        mvc.perform(cancelBookingPath.param("userId", String.valueOf(renter.getId())))
                .andExpect(status().isConflict());
    }
}
