package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class OwnerBookingControllerTest {

    private MockMvc mockMvc;

    @Mock
    private BookingService bookingService;

    @InjectMocks
    private OwnerBookingController controller;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    @Test
    void getPendingBookings_ok() throws Exception {
        Booking b = new Booking();
        b.setStatus(BookingStatus.PENDING);

        when(bookingService.getBookingsForOwner(1L, BookingStatus.PENDING))
                .thenReturn(List.of(b));

        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "1")
                        .param("status", "PENDING")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        verify(bookingService).getBookingsForOwner(1L, BookingStatus.PENDING);
    }

    @Test
    void invalidStatus_returns400() throws Exception {
        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "1")
                        .param("status", "INVALID"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void missingOwnerId_returns400() throws Exception {
        mockMvc.perform(get("/owner/bookings"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }
}
