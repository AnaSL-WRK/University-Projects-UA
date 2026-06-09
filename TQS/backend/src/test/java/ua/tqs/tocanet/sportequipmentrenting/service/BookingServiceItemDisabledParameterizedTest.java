package ua.tqs.tocanet.sportequipmentrenting.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
class BookingServiceItemDisabledParameterizedTest {

    @Mock private SPEBookingRepository bookingRepository;
    @Mock private SPERepositoryJpa equipmentRepository;
    @Mock private SPEUserRepository userRepository;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private BookingService bookingService;

    @ParameterizedTest
    @EnumSource(value = EquipmentAvailability.class, names = {"AVAILABLE"}, mode = EnumSource.Mode.EXCLUDE)
    void allNonAvailableStatesBlockBooking(EquipmentAvailability status) {
        Equipment eq = new Equipment();
        eq.setId(1L);
        eq.setAvailabilityStatus(status);
        when(equipmentRepository.findById(1L)).thenReturn(Optional.of(eq));

        CreateBookingRequest req = new CreateBookingRequest();
        req.setEquipmentId(1L);
        req.setUserId(10L);
        req.setStartDate(LocalDate.now().toString());
        req.setEndDate(LocalDate.now().plusDays(1).toString());

        assertThrows(IllegalStateException.class, () -> bookingService.createBooking(req));

        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyOwnerBookingCreated(any());
    }
}
