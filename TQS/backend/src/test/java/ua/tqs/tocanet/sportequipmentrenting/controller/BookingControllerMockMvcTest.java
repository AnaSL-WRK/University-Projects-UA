package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BookingControllerMockMvcTest {

    private MockMvc mvc;
    private BookingService service;

    @BeforeEach
    void setup() {
        service = mock(BookingService.class);
        mvc = MockMvcBuilders.standaloneSetup(new BookingController(service)).build();
    }

    @Test
    void postBookings_success_returns201Json() throws Exception {
        Booking booking = new Booking();
        Equipment equipment = new Equipment();
        equipment.setId(10L);
        booking.setEquipment(equipment);
        booking.setStatus(BookingStatus.PENDING);
        booking.setStartDate(LocalDate.parse("2025-12-01"));
        booking.setEndDate(LocalDate.parse("2025-12-02"));

        User renter = new User();
        // User não tem setId, usamos reflection
        ReflectionTestUtils.setField(renter, "id", 5L);
        booking.setRenter(renter);

        when(service.createBooking(any(CreateBookingRequest.class))).thenReturn(booking);

        String json = """
        {"equipmentId":10, "userId":5, "startDate":"2025-12-01", "endDate":"2025-12-02"}
        """;

        mvc.perform(post("/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void postBookings_validationError_returns400() throws Exception {
        when(service.createBooking(any(CreateBookingRequest.class)))
                .thenThrow(new org.springframework.web.server.ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "bad data"));

        String json = """
                {"equipmentId":10, "userId":5, "startDate":"2025-12-05", "endDate":"2025-12-01"}
                """;

        mvc.perform(post("/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cancelBooking_ShouldHandleHttpDeleteRequest() throws Exception {
        long bookingId = 1;
        long userId = 1;

        // DELETE /bookings/1?userId=1
        MockHttpServletRequestBuilder path = delete("/bookings/{id}", bookingId)
                                                .param("userId", String.valueOf(userId));

        mvc.perform(path.contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());
    }

    @Test
    void cancelBooking_Returns400_WhenInvalidIds() throws Exception {
        long bookingId = 1;
        long userId = 1;

        String invalidBookingId = "abc";
        String invalidUserId = "abc";

        // DELETE /bookings/abc?userId=1
        MockHttpServletRequestBuilder path = delete("/bookings/{id}", invalidBookingId)
                .param("userId", String.valueOf(userId))
                .contentType(MediaType.APPLICATION_JSON);

        mvc.perform(path)
                .andExpect(status().isBadRequest());

        path = delete("/bookings/{id}", bookingId)
                .param("userId", invalidUserId)
                .contentType(MediaType.APPLICATION_JSON);

        mvc.perform(path)
                .andExpect(status().isBadRequest());
    }
}
