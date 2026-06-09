package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.BookingFeedbackRequest;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {


    @Mock
    private SPEBookingRepository bookingRepo;

    @Mock
    private SPERepositoryJpa equipmentRepo;

    @Mock
    private SPEUserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private BookingService service;

    // helper
    private CreateBookingRequest req(Long eqId, String start, String end, Long userId) {
        CreateBookingRequest r = new CreateBookingRequest();
        r.setEquipmentId(eqId);
        r.setStartDate(start);
        r.setEndDate(end);
        r.setUserId(userId);
        return r;
    }

    @Test
    void whenEquipmentIdNull_throwsBadRequest() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createBooking(req(null, "2025-11-28", "2025-11-29", 1L)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("equipmentId"));
        verifyNoInteractions(equipmentRepo, bookingRepo, userRepository);
    }

    @Test
    void whenDatesNull_throwsBadRequest() {
        ResponseStatusException ex1 = assertThrows(ResponseStatusException.class,
                () -> service.createBooking(req(1L, null, "2025-11-29", 1L)));
        assertEquals(HttpStatus.BAD_REQUEST, ex1.getStatusCode());

        ResponseStatusException ex2 = assertThrows(ResponseStatusException.class,
                () -> service.createBooking(req(1L, "2025-11-29", null, 1L)));
        assertEquals(HttpStatus.BAD_REQUEST, ex2.getStatusCode());

        verifyNoInteractions(equipmentRepo, bookingRepo, userRepository);
    }

    @Test
    void whenUserIdNull_throwsBadRequest() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createBooking(req(1L, "2025-11-28", "2025-11-29", null)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("userId"));
        verifyNoInteractions(equipmentRepo, bookingRepo, userRepository);
    }

    @Test
    void whenEquipmentNotFound_throwNotFound() {
        when(equipmentRepo.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createBooking(req(9L, "2025-12-01", "2025-12-02", 1L)));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Equipment not found"));
        verify(equipmentRepo).findById(9L);
        verifyNoMoreInteractions(bookingRepo);
    }

    @Test
    void whenEndBeforeStart_throwsBadRequest() {
        // apenas este stub é realmente usado
        Equipment eq = new Equipment();
        eq.setId(1L);

        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(eq));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createBooking(req(1L, "2025-12-30", "2025-12-29", 1L)));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertTrue(ex.getReason().contains("End date must be after or equal"));

        verify(equipmentRepo).findById(1L);
        verifyNoMoreInteractions(equipmentRepo);
        verifyNoInteractions(bookingRepo, userRepository, notificationService);
    }

    @Test
    void whenOverlappingBookings_exist_throwConflict() {
        Equipment eq = new Equipment();
        eq.setId(1L);

        when(equipmentRepo.findById(1L)).thenReturn(Optional.of(eq));

        User user = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        when(bookingRepo.existsOverlappingBooking(eq.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.parse("2025-12-01"), LocalDate.parse("2025-12-03")))
                .thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createBooking(req(1L, "2025-12-01", "2025-12-03", 1L)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertTrue(ex.getReason().contains("already booked"));

        verify(bookingRepo).existsOverlappingBooking(eq.getId(),
                List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED),
                LocalDate.parse("2025-12-01"), LocalDate.parse("2025-12-03"));
    }

    @Test
    void whenValid_createsPendingBooking_andNotifiesOwner() {
        Equipment eq = new Equipment();
        eq.setId(2L);

        when(equipmentRepo.findById(2L)).thenReturn(Optional.of(eq));

        User user = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        when(bookingRepo.existsOverlappingBooking(anyLong(), anyList(), any(), any()))
                .thenReturn(false);

        when(bookingRepo.save(any(Booking.class)))
                .thenAnswer(inv -> {
                    Booking b = inv.getArgument(0, Booking.class);
                    b.setId(99L);
                    return b;
                });

        Booking created = service.createBooking(req(2L, "2025-12-03", "2025-12-05", 1L));

        assertSame(eq, created.getEquipment());
        assertSame(user, created.getRenter());
        assertEquals(LocalDate.parse("2025-12-03"), created.getStartDate());
        assertEquals(LocalDate.parse("2025-12-05"), created.getEndDate());
        assertEquals(BookingStatus.PENDING, created.getStatus());

        verify(bookingRepo).save(any());
        verify(notificationService).notifyOwnerBookingCreated(any(Booking.class));
    }

    @Test
    void whenRepoSaveThrows_bubblesUp() {
        Equipment eq = new Equipment();
        eq.setId(5L);

        when(equipmentRepo.findById(5L)).thenReturn(Optional.of(eq));

        User user = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        when(bookingRepo.existsOverlappingBooking(anyLong(), anyList(), any(), any()))
                .thenReturn(false);

        when(bookingRepo.save(any())).thenThrow(new RuntimeException("DB fail"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.createBooking(req(5L, "2025-12-10", "2025-12-11", 1L)));

        assertEquals("DB fail", ex.getMessage());
    }


     // ----------------- TESTES addFeedback -----------------

    @Test
    void addFeedback_success_updatesBookingAndEquipmentAndNotifiesOwner() {
        // booking existente
        User renter = new User();
        renter.setId(10L);

        Equipment eq = new Equipment();
        eq.setId(100L);
        eq.setName("Bola");

        Booking booking = new Booking();
        booking.setId(50L);
        booking.setRenter(renter);
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.PAST);

        when(bookingRepo.findById(50L)).thenReturn(Optional.of(booking));
        when(bookingRepo.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        BookingFeedbackRequest req = new BookingFeedbackRequest();
        req.setRating(4);
        req.setComment("Bom equipamento");

        Booking result = service.addFeedback(50L, renter.getId(), req);

        assertEquals(4, result.getRating());
        assertEquals("Bom equipamento", result.getFeedbackComment());

        // rating agregado do equipamento é atualizado internamente;
        // aqui apenas garantimos que é persistido
        verify(equipmentRepo).save(eq);

        // e que o owner é notificado
        verify(notificationService).notifyOwnerBookingFeedback(result);
    }

    @Test
    void addFeedback_bookingNotFound_throws404() {
        when(bookingRepo.findById(999L)).thenReturn(Optional.empty());

        BookingFeedbackRequest req = new BookingFeedbackRequest();
        req.setRating(3);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.addFeedback(999L, 1L, req)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void addFeedback_wrongUser_throws403() {
        User renter = new User();
        renter.setId(10L);

        Equipment eq = new Equipment();
        eq.setId(100L);

        Booking booking = new Booking();
        booking.setId(50L);
        booking.setRenter(renter);
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.PAST);

        when(bookingRepo.findById(50L)).thenReturn(Optional.of(booking));

        BookingFeedbackRequest req = new BookingFeedbackRequest();
        req.setRating(3);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.addFeedback(50L, 999L, req)
        );

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void addFeedback_statusNotPast_throws409() {
        User renter = new User();
        renter.setId(10L);

        Equipment eq = new Equipment();
        eq.setId(100L);

        Booking booking = new Booking();
        booking.setId(50L);
        booking.setRenter(renter);
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepo.findById(50L)).thenReturn(Optional.of(booking));

        BookingFeedbackRequest req = new BookingFeedbackRequest();
        req.setRating(3);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.addFeedback(50L, renter.getId(), req)
        );

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void addFeedback_invalidRating_throws400() {
        User renter = new User();
        renter.setId(10L);

        Equipment eq = new Equipment();
        eq.setId(100L);

        Booking booking = new Booking();
        booking.setId(50L);
        booking.setRenter(renter);
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.PAST);

        when(bookingRepo.findById(50L)).thenReturn(Optional.of(booking));

        BookingFeedbackRequest req = new BookingFeedbackRequest();
        req.setRating(6); // inválido (>5)

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.addFeedback(50L, renter.getId(), req)
        );

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
