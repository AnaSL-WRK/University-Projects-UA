package ua.tqs.tocanet.sportequipmentrenting.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingFeedbackResponse;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.service.EquipmentService;
import ua.tqs.tocanet.sportequipmentrenting.service.NotificationService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EquipmentControllerExtraCoverageTest {

    private SPERepositoryJpa repo;
    private EquipmentService service;
    private SPEBookingRepository bookingRepository;
    private NotificationService notificationService;

    private EquipmentController controller;

    @BeforeEach
    void setup() {
        repo = mock(SPERepositoryJpa.class);
        service = mock(EquipmentService.class);
        bookingRepository = mock(SPEBookingRepository.class);
        notificationService = mock(NotificationService.class);

        controller = new EquipmentController(
                repo,
                service,
                bookingRepository,
                notificationService
        );
    }

    // -------------------------------------------------
    // GET /{id}/availability
    // -------------------------------------------------

    @Test
    void getEquipmentAvailability_ok() {
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setAvailabilityStatus(EquipmentAvailability.AVAILABLE);

        when(repo.findById(1L)).thenReturn(Optional.of(eq));

        ResponseEntity<?> response = controller.getEquipmentAvailability(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
    }

    @Test
    void getEquipmentAvailability_notFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> controller.getEquipmentAvailability(99L)
        );

        assertTrue(ex.getMessage().contains("Equipment not found"));
    }

    // -------------------------------------------------
    // GET /owner/{ownerId}
    // -------------------------------------------------

    @Test
    void getItemsByOwner_returnsList() {
        when(repo.findByOwnerId(10L))
                .thenReturn(List.of(new Equipment(), new Equipment()));

        List<Equipment> result = controller.getItemsByOwner(10L);

        assertEquals(2, result.size());
        verify(repo).findByOwnerId(10L);
    }

    // -------------------------------------------------
    // POST /items
    // -------------------------------------------------

    @Test
    void createItem_createsEquipment() {
        Equipment input = new Equipment();
        input.setName("Bola");

        Equipment saved = new Equipment();
        saved.setId(5L);
        saved.setName("Bola");

        when(repo.save(any(Equipment.class))).thenReturn(saved);

        ResponseEntity<Equipment> response =
                controller.createItem(
                        input,
                        UriComponentsBuilder.fromUriString("http://localhost")
                );

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(5L, response.getBody().getId());
    }

    // -------------------------------------------------
    // DELETE /items/{id} — ACTIVE BOOKINGS
    // -------------------------------------------------

    @Test
    void deleteItem_withActiveBookings_throwsConflict() {
        Equipment eq = new Equipment();
        eq.setId(3L);

        when(repo.findById(3L)).thenReturn(Optional.of(eq));
        when(bookingRepository.existsByEquipment_IdAndStatusInAndEndDateGreaterThanEqual(
                eq.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.now()
        )).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.deleteItem(3L)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    // -------------------------------------------------
    // DELETE /items/{id} — NO BOOKINGS
    // -------------------------------------------------

    @Test
    void deleteItem_withoutActiveBookings_returns204() {
        Equipment eq = new Equipment();
        eq.setId(4L);

        when(repo.findById(4L)).thenReturn(Optional.of(eq));
        when(bookingRepository.existsByEquipment_IdAndStatusInAndEndDateGreaterThanEqual(
                eq.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.now()
        )).thenReturn(false);

        ResponseEntity<Void> response = controller.deleteItem(4L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(repo).delete(eq);
    }

    // -------------------------------------------------
    // GET /{id}/feedback
    // -------------------------------------------------

    @Test
    void getFeedbackForEquipment_ok() {
        Equipment eq = new Equipment();
        eq.setId(7L);

        Booking booking = new Booking();
        booking.setId(1L);
        booking.setRating(5);
        booking.setFeedbackComment("Excelente");

        User renter = new User();
        renter.setName("João");
        booking.setRenter(renter);

        when(repo.findById(7L)).thenReturn(Optional.of(eq));
        when(bookingRepository
                .findByEquipment_IdAndRatingIsNotNullOrderByEndDateDesc(7L))
                .thenReturn(List.of(booking));

        ResponseEntity<List<BookingFeedbackResponse>> response =
                controller.getFeedbackForEquipment(7L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
    }

    @Test
    void getFeedbackForEquipment_notFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.getFeedbackForEquipment(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
