package ua.tqs.tocanet.sportequipmentrenting.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingFeedbackRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingResponse;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.service.BookingService;



@RestController
@RequestMapping("/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    //GET bookings por equipment
    @GetMapping
    public ResponseEntity<List<BookingResponse>> getBookingsByEquipment(
            @RequestParam Long equipmentId) {

        List<Booking> bookings = bookingService.getBookingsByEquipment(equipmentId);

        List<BookingResponse> response = bookings.stream()
                .map(BookingResponse::new)
                .toList();

        return ResponseEntity.ok(response);
    }

    //GET bookings by user
    @GetMapping("/user")
    public ResponseEntity<List<Booking>> getBookingsForUser(
            @RequestParam Long userId,
            @RequestParam(required = false) BookingStatus status
    ) {
        List<Booking> list = bookingService.getBookingsForUser(userId, status);
        return ResponseEntity.ok(list);
    }

    //POST create booking
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(
        @RequestBody CreateBookingRequest request) {
        
        Booking booking = bookingService.createBooking(request);
        
        return ResponseEntity.status(HttpStatus.CREATED).body(new BookingResponse(booking));
    }

    
    //DELETE booking
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelBooking(
        @PathVariable Long id,
        @RequestParam Long userId) {

        try {
            bookingService.cancelBooking(id, userId);
        } catch (ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode()).build();
        }

        return ResponseEntity.noContent().build();
    }


    //PATCH approve booking
    @PatchMapping("/{id}/approve")
    public ResponseEntity<Booking> approveBooking(
            @PathVariable Long id,
            @RequestParam Long ownerId
    ) {
        Booking updated = bookingService.approveBooking(id, ownerId);
        return ResponseEntity.ok(updated);
    }


    //PATCH reject booking
    @PatchMapping("/{id}/reject")
    public ResponseEntity<Booking> rejectBooking(
            @PathVariable Long id,
            @RequestParam Long ownerId
    ) {
        Booking updated = bookingService.rejectBooking(id, ownerId);
        return ResponseEntity.ok(updated);
    }

    //POST add feedback to booking
    @PostMapping("/{id}/feedback")
    public ResponseEntity<Booking> addFeedback(
            @PathVariable Long id,
            @RequestParam("userId") Long userId,
            @Valid @RequestBody BookingFeedbackRequest request
    ) {
        Booking updated = bookingService.addFeedback(id, userId, request);
        return ResponseEntity.ok(updated);
    }
}
