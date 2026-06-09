package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.web.server.ResponseStatusException;

import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class BookingServiceApproveRejectTest {

    @Mock
    private SPEBookingRepository bookingRepo;

    @Mock
    private SPERepositoryJpa equipmentRepo;

    @Mock
    private SPEUserRepository userRepo;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private BookingService bookingService;

    @Test
    void approveBooking_pendingBooking_changesToConfirmed() {
        Equipment eq = new Equipment();
        eq.setOwnerId(10L);

        Booking booking = new Booking();
        booking.setId(1L);
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.PENDING);

        when(bookingRepo.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Booking result = bookingService.approveBooking(1L, 10L);

        assertEquals(BookingStatus.CONFIRMED, result.getStatus());

        verify(bookingRepo).save(booking);
        verify(notificationService)
                .notifyUserBookingStatusChanged(booking);
    }

    @Test
    void rejectBooking_pendingBooking_changesToCancelled() {
        Equipment eq = new Equipment();
        eq.setOwnerId(5L);

        Booking booking = new Booking();
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.PENDING);

        when(bookingRepo.findById(2L)).thenReturn(Optional.of(booking));
        when(bookingRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Booking result = bookingService.rejectBooking(2L, 5L);

        assertEquals(BookingStatus.CANCELLED, result.getStatus());

        verify(bookingRepo).save(booking);
        verify(notificationService)
                .notifyUserBookingStatusChanged(booking);
    }

    @Test
    void approveBooking_notOwner_throwsForbidden() {
        Equipment eq = new Equipment();
        eq.setOwnerId(1L);

        Booking booking = new Booking();
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.PENDING);

        when(bookingRepo.findById(3L)).thenReturn(Optional.of(booking));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.approveBooking(3L, 99L)
        );

        assertEquals(403, ex.getStatusCode().value());

        verify(notificationService, never())
                .notifyUserBookingStatusChanged(any());
    }

    @Test
    void rejectBooking_notPending_throwsConflict() {
        Equipment eq = new Equipment();
        eq.setOwnerId(7L);

        Booking booking = new Booking();
        booking.setEquipment(eq);
        booking.setStatus(BookingStatus.CONFIRMED);

        when(bookingRepo.findById(4L)).thenReturn(Optional.of(booking));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.rejectBooking(4L, 7L)
        );

        assertEquals(409, ex.getStatusCode().value());

        verify(notificationService, never())
                .notifyUserBookingStatusChanged(any());
    }
}
