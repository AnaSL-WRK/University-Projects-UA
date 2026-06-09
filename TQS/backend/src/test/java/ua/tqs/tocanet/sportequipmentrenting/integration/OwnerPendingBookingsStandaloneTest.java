package ua.tqs.tocanet.sportequipmentrenting.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ua.tqs.tocanet.sportequipmentrenting.controller.OwnerBookingController;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * User Story 4.1 — Ver pedidos pendentes (TASK 4.1.5)
 * Testes do endpoint /owner/bookings sem Spring Security Test.
 */
@ExtendWith(MockitoExtension.class)
class OwnerPendingBookingsStandaloneTest {

    private MockMvc mockMvc;

    @Mock
    private BookingService bookingService;

    @InjectMocks
    private OwnerBookingController ownerBookingController;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(ownerBookingController)
                .build();
    }

    @Test
    void getOwnerBookings_withPendingStatus_returnsOnlyPending() throws Exception {
        Booking b1 = new Booking();
        b1.setStatus(BookingStatus.PENDING);
        b1.setStartDate(LocalDate.of(2025, 1, 1));
        b1.setEndDate(LocalDate.of(2025, 1, 2));
        b1.setEquipment(new Equipment());
        b1.setRenter(new User());

        Booking b2 = new Booking();
        b2.setStatus(BookingStatus.PENDING);
        b2.setStartDate(LocalDate.of(2025, 1, 3));
        b2.setEndDate(LocalDate.of(2025, 1, 4));
        b2.setEquipment(new Equipment());
        b2.setRenter(new User());

        when(bookingService.getBookingsForOwner(99L, BookingStatus.PENDING))
                .thenReturn(List.of(b1, b2));

        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "99")
                        .param("status", "PENDING")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].status", is("PENDING")))
                .andExpect(jsonPath("$[1].status", is("PENDING")));

        ArgumentCaptor<Long> ownerIdCap = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<BookingStatus> statusCap = ArgumentCaptor.forClass(BookingStatus.class);
        verify(bookingService).getBookingsForOwner(ownerIdCap.capture(), statusCap.capture());
        verifyNoMoreInteractions(bookingService);

        org.junit.jupiter.api.Assertions.assertEquals(99L, ownerIdCap.getValue());
        org.junit.jupiter.api.Assertions.assertEquals(BookingStatus.PENDING, statusCap.getValue());
    }

    @Test
    void getOwnerBookings_withoutStatus_returnsAllOwnerBookings() throws Exception {
        Booking b = new Booking();
        b.setStatus(BookingStatus.CONFIRMED);
        b.setStartDate(LocalDate.of(2025, 2, 1));
        b.setEndDate(LocalDate.of(2025, 2, 2));
        b.setEquipment(new Equipment());
        b.setRenter(new User());

        when(bookingService.getBookingsForOwner(77L, null))
                .thenReturn(List.of(b));

        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "77")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status", is("CONFIRMED")));

        verify(bookingService).getBookingsForOwner(77L, null);
        verifyNoMoreInteractions(bookingService);
    }

    @Test
    void getOwnerBookings_withInvalidStatus_returns400() throws Exception {
        // não deve chamar o service neste cenário
        mockMvc.perform(get("/owner/bookings")
                        .param("ownerId", "55")
                        .param("status", "NOT_A_STATUS")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }
}
