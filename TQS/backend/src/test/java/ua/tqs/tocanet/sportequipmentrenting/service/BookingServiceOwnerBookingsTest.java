package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.tqs.tocanet.sportequipmentrenting.model.Booking;
import ua.tqs.tocanet.sportequipmentrenting.model.User;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.BookingStatus;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceOwnerBookingsTest {

    @Mock
    private SPEBookingRepository bookingRepo;

    @Mock
    private SPERepositoryJpa equipmentRepo;

    @Mock
    private SPEUserRepository userRepo;

    @InjectMocks
    private BookingService service;

    @Test
    void whenStatusProvided_thenFilterByStatus() {
        Booking b = new Booking();
        b.setStatus(BookingStatus.PENDING);

        when(userRepo.findById(1L)).thenReturn(Optional.of(new User())); // <— mock user exists
        when(bookingRepo.findByEquipment_OwnerIdAndStatusOrderByStartDateAsc(1L, BookingStatus.PENDING))
                .thenReturn(List.of(b));

        List<Booking> result = service.getBookingsForOwner(1L, BookingStatus.PENDING);

        assertEquals(1, result.size());
        assertEquals(BookingStatus.PENDING, result.get(0).getStatus());
    }

    @Test
    void whenStatusIsNull_thenReturnAllOwnerBookings() {
        Booking b = new Booking();

        when(userRepo.findById(2L)).thenReturn(Optional.of(new User())); // <— mock user exists
        when(bookingRepo.findByEquipment_OwnerIdOrderByStartDateAsc(2L))
                .thenReturn(List.of(b));

        List<Booking> result = service.getBookingsForOwner(2L, null);

        assertEquals(1, result.size());
    }
}
