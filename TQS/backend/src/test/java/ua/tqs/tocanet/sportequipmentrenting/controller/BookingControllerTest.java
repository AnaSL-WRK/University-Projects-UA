package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingControllerTest {
    @Mock
    private BookingService bookingService;

    @InjectMocks
    private BookingController bookingController;

    @Test
    void createBooking_returns201_andResponseBody() {
        CreateBookingRequest request = new CreateBookingRequest();
        request.setEquipmentId(1L);
        request.setUserId(5L);
        request.setStartDate("2025-12-01");
        request.setEndDate("2025-12-02");

        Booking booking = new Booking();
        Equipment equipment = new Equipment();
        equipment.setId(1L);
        booking.setEquipment(equipment);
        booking.setStatus(BookingStatus.PENDING);
        booking.setStartDate(LocalDate.parse("2025-12-01"));
        booking.setEndDate(LocalDate.parse("2025-12-02"));

        User renter = new User();
        ReflectionTestUtils.setField(renter, "id", 5L);
        booking.setRenter(renter);

        when(bookingService.createBooking(request)).thenReturn(booking);

        ResponseEntity<BookingResponse> response = bookingController.createBooking(request);

        assertEquals(201, response.getStatusCode().value());
        assertNotNull(response.getBody());
        verify(bookingService).createBooking(request);
    }

    @Test
    void cancelBooking_ShouldReturn204_WhenSuccess() {
        long bookingId = 1;
        long userId = 1;

        doNothing().when(bookingService).cancelBooking(bookingId, userId);
        ResponseEntity<Void> response = bookingController.cancelBooking(bookingId, userId);
        assertEquals(204, response.getStatusCode().value());
    }

    @Test
    void cancelBooking_ShouldReturn400_WhenIdsNull() {
        long bookingId = 1;
        long userId = 1;

        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST)).when(bookingService).cancelBooking(bookingId, null);
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST)).when(bookingService).cancelBooking(null, userId);
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST)).when(bookingService).cancelBooking(null, null);

        ResponseEntity<Void> response1 = bookingController.cancelBooking(bookingId, null);
        ResponseEntity<Void> response2 = bookingController.cancelBooking(null, userId);
        ResponseEntity<Void> response3 = bookingController.cancelBooking(null, null);

        assertEquals(400, response1.getStatusCode().value());
        assertEquals(400, response2.getStatusCode().value());
        assertEquals(400, response3.getStatusCode().value());
    }

    @Test
    void cancelBooking_ShouldReturn403_WhenBookingIsNotFromTheUser() {
        long bookingId = 1;
        long userId = 1;

        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN)).when(bookingService).cancelBooking(bookingId, userId);
        ResponseEntity<Void> response = bookingController.cancelBooking(bookingId, userId);
        assertEquals(403, response.getStatusCode().value());
    }

    @Test
    void cancelBooking_ShouldReturn404_WhenBookingNotFound() {
        long bookingId = 1;
        long userId = 1;

        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND)).when(bookingService).cancelBooking(bookingId, userId);
        ResponseEntity<Void> response = bookingController.cancelBooking(bookingId, userId);
        assertEquals(404, response.getStatusCode().value());
    }

    @Test
    void cancelBooking_ShouldReturn409_WhenBookingAlreadyCancelled() {
        long bookingId = 1;
        long userId = 1;

        doThrow(new ResponseStatusException(HttpStatus.CONFLICT)).when(bookingService).cancelBooking(bookingId, userId);
        ResponseEntity<Void> response = bookingController.cancelBooking(bookingId, userId);
        assertEquals(409, response.getStatusCode().value());
    }
}
