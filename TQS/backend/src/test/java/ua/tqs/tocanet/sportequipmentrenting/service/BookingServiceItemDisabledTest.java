package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.tqs.tocanet.sportequipmentrenting.controller.DTO.CreateBookingRequest;
import ua.tqs.tocanet.sportequipmentrenting.model.Equipment;
import ua.tqs.tocanet.sportequipmentrenting.model.enums.EquipmentAvailability;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEBookingRepository;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPERepositoryJpa;
import ua.tqs.tocanet.sportequipmentrenting.repository.SPEUserRepository;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceItemDisabledTest {

    @Mock private SPEBookingRepository bookingRepository;
    @Mock private SPERepositoryJpa equipmentRepository;
    @Mock private SPEUserRepository userRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private BookingService bookingService;

    private Equipment disabledEquipment;

    @BeforeEach
    void setup() {
        disabledEquipment = new Equipment();
        disabledEquipment.setId(1L);
        disabledEquipment.setAvailabilityStatus(EquipmentAvailability.MAINTENANCE);
    }

    @Test
    void whenEquipmentIsNotAvailable_thenThrowIllegalStateException_andNoSideEffects() {
        when(equipmentRepository.findById(1L)).thenReturn(Optional.of(disabledEquipment));

        CreateBookingRequest req = new CreateBookingRequest();
        req.setEquipmentId(1L);
        req.setUserId(10L);
        req.setStartDate(LocalDate.now().toString());
        req.setEndDate(LocalDate.now().plusDays(1).toString());

        assertThrows(IllegalStateException.class, () -> bookingService.createBooking(req));

        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyOwnerBookingCreated(any());
        verifyNoMoreInteractions(bookingRepository, notificationService);
    }
}
