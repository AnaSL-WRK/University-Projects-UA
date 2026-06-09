package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingControllerApproveRejectTest {

    private BookingService bookingService;
    private BookingController controller;

    @BeforeEach
    void setup() {
        bookingService = Mockito.mock(BookingService.class);
        controller = new BookingController(bookingService);
    }

    @Test
    void approveBooking_returnsOk() {
        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingService.approveBooking(1L, 2L)).thenReturn(booking);

        ResponseEntity<Booking> response =
                controller.approveBooking(1L, 2L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(BookingStatus.CONFIRMED, response.getBody().getStatus());
    }

    @Test
    void rejectBooking_returnsOk() {
        Booking booking = new Booking();
        booking.setStatus(BookingStatus.CANCELLED);

        when(bookingService.rejectBooking(5L, 6L)).thenReturn(booking);

        ResponseEntity<Booking> response =
                controller.rejectBooking(5L, 6L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(BookingStatus.CANCELLED, response.getBody().getStatus());
    }
}
