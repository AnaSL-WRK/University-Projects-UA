package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;

import java.util.List;

@RestController
@RequestMapping("/owner")
public class OwnerBookingController {

    private final BookingService bookingService;

    public OwnerBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    //GET bookings dos equipamentos do owner
    @GetMapping("/bookings")
    public ResponseEntity<List<Booking>> getOwnerBookings(
            @RequestParam Long ownerId,
            @RequestParam(required = false) String status
    ) {

        BookingStatus statusEnum = null;
        if (status != null && !status.isBlank()) {
            try {
                statusEnum = BookingStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid status value. Use PENDING, CONFIRMED, CANCELLED..."
                );
            }
        }

        List<Booking> bookings = bookingService.getBookingsForOwner(ownerId, statusEnum);
        return ResponseEntity.ok(bookings);
    }
}
